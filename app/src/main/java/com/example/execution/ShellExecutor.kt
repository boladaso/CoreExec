package com.example.execution

import android.util.Log
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Utilitário responsável pela execução segura e real de scripts Shell.
 * - Suporta execução com Root (via libsu / Shell.cmd).
 * - Suporta execução padrão de Usuário (via ProcessBuilder).
 * - Captura rigorosamente stdout, stderr e código de retorno.
 */
object ShellExecutor {

    private const val TAG = "ShellExecutor"
    private const val PROCESS_TIMEOUT_SECONDS = 60L

    /**
     * Verifica se o aplicativo atualmente possui acesso root concedido pelo Magisk/KernelSU/APatch.
     */
    suspend fun isRootAvailable(): Boolean = withContext(Dispatchers.IO) {
        try {
            val isGranted = Shell.isAppGrantedRoot()
            if (isGranted == true) return@withContext true
            if (isGranted == false) return@withContext false
            // Tenta obter uma instância de shell root para checagem ativa
            val shell = Shell.getShell()
            shell.isRoot
        } catch (e: Throwable) {
            Log.w(TAG, "Falha ao verificar status de root: ${e.message}")
            false
        }
    }

    /**
     * Identifica scripts que exigem estritamente privilégios de Kernel / Superusuário (UID 0 - ROOT),
     * como manipulação de /sys, /proc, thermal-engine, frequências de CPU e clocks de GPU Adreno.
     * ADB (UID 2000) e modo usuário comum NÃO têm permissão do SELinux para gravar nesses nós.
     */
    fun strictlyRequiresRoot(content: String): Boolean {
        val lower = content.lowercase()
        val kernelKeywords = listOf(
            "/sys/class/thermal",
            "/sys/devices/virtual/thermal",
            "/sys/class/kgsl",
            "/sys/devices/system/cpu",
            "/proc/sys/kernel",
            "/data/vendor/thermal",
            "thermal_zone",
            "cooling_device",
            "thermal-engine",
            "qcom_cpufreq_thermal",
            "scaling_max_freq",
            "scaling_governor",
            "kgsl-3d0"
        )
        return kernelKeywords.any { lower.contains(it) }
    }

    /**
     * Identifica comandos shell que necessitam de privilégios de sistema (UID 2000/Shell ou UID 0/Root),
     * como manipulação de resolução/DPI ('wm size', 'wm density') ou permissões restritas.
     */
    fun requiresElevatedPrivileges(content: String): Boolean {
        val trimmed = content.lowercase()
        val privilegedKeywords = listOf(
            "wm size", "wm density", "wm overscan", "wm scaling",
            "settings put", "settings delete",
            "pm grant", "pm revoke", "pm disable", "pm enable",
            "cmd window", "cmd statusbar", "service call",
            "input keyevent", "input tap", "input text", "input swipe",
            "setprop", "setenforce"
        )
        return privilegedKeywords.any { trimmed.contains(it) } || strictlyRequiresRoot(content)
    }

    /**
     * Prepara e sanitiza scripts para execução em ambiente Android root.
     * Trata comandos específicos como 'su -c adt -S' para não falharem se o binário não existir.
     */
    fun sanitizeScriptForExecution(content: String): String {
        var result = content
        if (result.contains("su -c adt -S")) {
            result = result.replace(
                "su -c adt -S",
                "if command -v adt >/dev/null 2>&1; then adt -S; else echo '[Info] Comando opcional adt não presente no sistema (ignorado com segurança)'; fi"
            )
        } else if (result.contains("adt -S")) {
            result = result.replace(
                "adt -S",
                "if command -v adt >/dev/null 2>&1; then adt -S; else echo '[Info] Comando opcional adt não presente no sistema (ignorado com segurança)'; fi"
            )
        }
        return result
    }

    /**
     * Executa o conteúdo do script conforme as permissões solicitadas.
     * Suporta transparentemente:
     * - ROOT (via libsu / Shell.cmd - UID 0)
     * - DEPURAÇÃO WI-FI / ADB (via Shizuku - UID 2000)
     * - USUÁRIO PADRÃO (via ProcessBuilder nativo)
     */
    suspend fun execute(
        scriptName: String,
        content: String,
        requiresRoot: Boolean
    ): ExecutionResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val mustHaveRoot = strictlyRequiresRoot(content)

        // 1. Script que necessita de ROOT (por configuração ou por modificar nós do Kernel /sys e /proc)
        if (requiresRoot || mustHaveRoot) {
            val rootAvailable = isRootAvailable()
            if (rootAvailable) {
                return@withContext executeWithLibsu(scriptName, content, startTime)
            }

            // Se exige estritamente root (/sys /proc), avisa especificamente que ADB não tem acesso a nós do kernel
            if (mustHaveRoot) {
                val duration = System.currentTimeMillis() - startTime
                return@withContext ExecutionResult(
                    scriptName = scriptName,
                    exitCode = -1,
                    stdout = emptyList(),
                    stderr = listOf(
                        "Falha de Permissão: Este script modifica parâmetros de baixo nível do Kernel (/sys, /proc, CPU/GPU, thermal-engine).",
                        "Nós do kernel do Android exigem estritamente permissão ROOT (UID 0 - Magisk/KernelSU).",
                        "A Depuração por Wi-Fi / ADB (UID 2000) não tem permissão do SELinux para alterar o kernel.",
                        "Para executar este script com sucesso, conceda acesso ROOT no Magisk/KernelSU ao CoreExec."
                    ),
                    isSuccess = false,
                    executionTimeMs = duration,
                    isRoot = true,
                    executionModeName = "EXIGE ROOT (UID 0)"
                )
            }

            // Fallback inteligente A: se o LADB Connect nativo estiver conectado, executa via LADB!
            if (LadbConnector.isConnected()) {
                return@withContext LadbConnector.execute(content)
            }

            // Fallback inteligente B: se a Depuração por Wi-Fi (Shizuku) está ativa, executa via Shizuku!
            if (ShizukuExecutor.hasShizukuPermission()) {
                return@withContext ShizukuExecutor.execute(
                    scriptName = scriptName,
                    content = content,
                    startTime = startTime,
                    modeName = "DEPURAÇÃO WI-FI (Shizuku ADB - UID 2000)"
                )
            }

            val duration = System.currentTimeMillis() - startTime
            val shizukuRunning = ShizukuExecutor.isShizukuRunning()
            val errorMsg = if (shizukuRunning) {
                "O serviço de Depuração Wi-Fi está ativo, mas a permissão ainda não foi autorizada. Toque no botão 'WI-FI ADB' no topo para autorizar."
            } else {
                "Nenhum privilégio elevado encontrado. Conecte o LADB no botão 'WI-FI ADB' ou conceda acesso ROOT no Magisk/KernelSU."
            }

            return@withContext ExecutionResult(
                scriptName = scriptName,
                exitCode = -1,
                stdout = emptyList(),
                stderr = listOf("Falha de Permissão: $errorMsg"),
                isSuccess = false,
                executionTimeMs = duration,
                isRoot = true,
                executionModeName = "NENHUM PRIVILÉGIO"
            )
        }

        // 2. Script configurado em modo normal, mas contém comandos de sistema (como 'wm size' / 'wm density')
        val needsElevated = requiresElevatedPrivileges(content)
        if (needsElevated) {
            if (ShizukuExecutor.hasShizukuPermission()) {
                return@withContext ShizukuExecutor.execute(
                    scriptName = scriptName,
                    content = content,
                    startTime = startTime,
                    modeName = "DEPURAÇÃO WI-FI (Shizuku ADB - UID 2000)"
                )
            } else if (isRootAvailable()) {
                return@withContext executeWithLibsu(scriptName, content, startTime)
            }
        }

        // 3. Tenta execução padrão de usuário via ProcessBuilder
        val normalResult = executeWithProcessBuilder(scriptName, content, startTime)

        // Se falhou com SecurityException (ex: WRITE_SECURE_SETTINGS)
        val isSecurityDenied = normalResult.stderr.any {
            it.contains("SecurityException", ignoreCase = true) ||
            it.contains("WRITE_SECURE_SETTINGS", ignoreCase = true) ||
            it.contains("Access denied", ignoreCase = true)
        }

        if (!normalResult.isSuccess && isSecurityDenied) {
            // Se Shizuku tiver permissão, recupera executando via Shizuku imediatamente
            if (ShizukuExecutor.hasShizukuPermission()) {
                return@withContext ShizukuExecutor.execute(
                    scriptName = scriptName,
                    content = content,
                    startTime = startTime,
                    modeName = "DEPURAÇÃO WI-FI (Shizuku ADB - Recuperado)"
                )
            }

            val duration = System.currentTimeMillis() - startTime
            val helpfulStderr = normalResult.stderr.toMutableList().apply {
                add("")
                add("----------------------------------------")
                add("💡 DICA COREEXEC (Permissão de Sistema Necessária):")
                add("O comando executado ('wm size', 'density' ou 'settings') exige a permissão:")
                add("android.permission.WRITE_SECURE_SETTINGS (UID 2000/Shell).")
                add("")
                add("Como resolver no CoreExec:")
                add("Opção A: Ative a Depuração por Wi-Fi (Shizuku) tocando no ícone Wi-Fi no topo;")
                add("Opção B: Edite este script e ative a chave 'Requer Root' (se tiver Magisk/KernelSU).")
            }

            return@withContext normalResult.copy(
                stderr = helpfulStderr,
                executionTimeMs = duration
            )
        }

        normalResult
    }

    /**
     * Executa comandos com privilégio Superusuário (root) utilizando a biblioteca libsu.
     * Grava scripts complexos temporariamente em /data/local/tmp para que $0, heredocs (cat << EOF)
     * e subfunções funcionem exatamente como se fossem executados no terminal de arquivo.
     */
    private fun executeWithLibsu(
        scriptName: String,
        content: String,
        startTime: Long
    ): ExecutionResult {
        return try {
            val sanitized = sanitizeScriptForExecution(content)
            val tempFileName = "coreexec_run_${System.currentTimeMillis()}.sh"
            val targetPath = "/data/local/tmp/$tempFileName"

            // Codifica em Base64 para transferir scripts multilinhas com heredocs 'cat << EOF' de forma 100% segura
            val base64Content = android.util.Base64.encodeToString(
                sanitized.toByteArray(Charsets.UTF_8),
                android.util.Base64.NO_WRAP
            )

            // Escreve o arquivo no sistema de arquivos temporário e define permissão de execução
            val writeCmd = "echo '$base64Content' | base64 -d > '$targetPath' && chmod 755 '$targetPath'"
            val writeResult = Shell.cmd(writeCmd).exec()

            val execCmd = if (writeResult.isSuccess) {
                // Executa a partir do caminho físico para que $0, basename e subshells funcionem perfeitamente
                "sh '$targetPath'; RET=\$?; rm -f '$targetPath'; exit \$RET"
            } else {
                sanitized
            }

            val result = Shell.cmd(execCmd).exec()
            val duration = System.currentTimeMillis() - startTime

            val stdoutList = result.out ?: emptyList()
            val stderrList = result.err ?: emptyList()
            val exitCode = result.code

            ExecutionResult(
                scriptName = scriptName,
                exitCode = exitCode,
                stdout = stdoutList,
                stderr = stderrList,
                isSuccess = result.isSuccess && exitCode == 0,
                executionTimeMs = duration,
                isRoot = true,
                executionModeName = "ROOT (libsu / Superusuário)"
            )
        } catch (e: Throwable) {
            Log.e(TAG, "Erro fatal executando script root via libsu", e)
            val duration = System.currentTimeMillis() - startTime
            ExecutionResult(
                scriptName = scriptName,
                exitCode = -1,
                stdout = emptyList(),
                stderr = listOf("Erro de execução libsu: ${e.localizedMessage ?: e.toString()}"),
                isSuccess = false,
                executionTimeMs = duration,
                isRoot = true,
                executionModeName = "ROOT (libsu)"
            )
        }
    }

    /**
     * Executa comandos em ambiente de usuário padrão (sem root) utilizando o ProcessBuilder nativo.
     */
    private fun executeWithProcessBuilder(
        scriptName: String,
        content: String,
        startTime: Long
    ): ExecutionResult {
        var process: Process? = null
        val stdoutList = mutableListOf<String>()
        val stderrList = mutableListOf<String>()

        return try {
            val processBuilder = ProcessBuilder("sh", "-c", content)
            val currentEnvPath = System.getenv("PATH") ?: "/system/bin:/system/xbin"
            processBuilder.environment().apply {
                put("PATH", "$currentEnvPath:/system/bin:/system/xbin:/sbin:/vendor/bin")
            }
            process = processBuilder.start()

            // Leitura assíncrona das streams para evitar bloqueios de buffer no sistema operacional
            val stdoutThread = Thread {
                try {
                    BufferedReader(InputStreamReader(process.inputStream)).useLines { lines ->
                        lines.forEach { synchronized(stdoutList) { stdoutList.add(it) } }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Erro lendo stdout: ${e.message}")
                }
            }

            val stderrThread = Thread {
                try {
                    BufferedReader(InputStreamReader(process.errorStream)).useLines { lines ->
                        lines.forEach { synchronized(stderrList) { stderrList.add(it) } }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Erro lendo stderr: ${e.message}")
                }
            }

            stdoutThread.start()
            stderrThread.start()

            val finished = process.waitFor(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                synchronized(stderrList) {
                    stderrList.add("Timeout: o script ultrapassou o limite de ${PROCESS_TIMEOUT_SECONDS}s e foi interrompido.")
                }
            }

            stdoutThread.join(2000)
            stderrThread.join(2000)

            val exitCode = if (finished) process.exitValue() else -1
            val duration = System.currentTimeMillis() - startTime

            val finalStdout = synchronized(stdoutList) { stdoutList.toList() }
            val finalStderr = synchronized(stderrList) { stderrList.toList() }

            ExecutionResult(
                scriptName = scriptName,
                exitCode = exitCode,
                stdout = finalStdout,
                stderr = finalStderr,
                isSuccess = exitCode == 0,
                executionTimeMs = duration,
                isRoot = false
            )
        } catch (e: Throwable) {
            Log.e(TAG, "Erro fatal executando script padrão via ProcessBuilder", e)
            val duration = System.currentTimeMillis() - startTime
            ExecutionResult(
                scriptName = scriptName,
                exitCode = -1,
                stdout = emptyList(),
                stderr = listOf("Erro ao iniciar processo: ${e.localizedMessage ?: e.toString()}"),
                isSuccess = false,
                executionTimeMs = duration,
                isRoot = false
            )
        } finally {
            try {
                process?.destroy()
            } catch (ignored: Exception) {}
        }
    }
}
