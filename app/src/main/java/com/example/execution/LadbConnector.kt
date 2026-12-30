package com.example.execution

import android.content.Context
import android.os.Build
import android.util.Log
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Conector nativo ADB idêntico ao LADB (tytydraco/LADB).
 * Executa o binário nativo compilado do ADB (libadb.so) diretamente do pacote do app
 * para realizar tanto o PAREAMENTO (adb pair localhost:port code)
 * quanto a CONEXÃO (adb connect localhost:port) e execução de comandos (adb shell).
 */
object LadbConnector {
    private const val TAG = "LadbConnector"
    private const val PREFS_NAME = "ladb_connector_prefs"
    private const val PREF_PORT = "saved_adb_port"

    var connectedPort: Int? = null
        private set

    private var dadbInstance: Dadb? = null

    fun isConnected(): Boolean = connectedPort != null

    /**
     * Localiza o executável libadb.so extraído pelo Android na pasta nativa do app.
     */
    fun getAdbExecutable(context: Context): File {
        val nativeDir = File(context.applicationInfo.nativeLibraryDir)
        val nativeLib = File(nativeDir, "libadb.so")

        if (nativeLib.exists() && nativeLib.canExecute()) {
            return nativeLib
        }

        // Fallback: se o sistema não marcou como executável, copia para filesDir e seta +x
        val localAdb = File(context.filesDir, "libadb")
        if (!localAdb.exists() || localAdb.length() != nativeLib.length()) {
            if (nativeLib.exists()) {
                try {
                    nativeLib.copyTo(localAdb, overwrite = true)
                    localAdb.setExecutable(true, false)
                } catch (e: Exception) {
                    Log.w(TAG, "Falha ao copiar libadb.so: ${e.message}")
                }
            }
        }

        if (localAdb.exists()) {
            localAdb.setExecutable(true, false)
            return localAdb
        }

        return nativeLib
    }

    /**
     * Executa o comando de PAREAMENTO do ADB (adb pair localhost:port code).
     * Esse é o núcleo que autentica com as Opções do Desenvolvedor no Android 11+.
     */
    suspend fun pair(context: Context, port: Int, code: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val adbBin = getAdbExecutable(context)
            if (!adbBin.exists()) {
                return@withContext Result.failure(Exception("Binário libadb.so não encontrado no aparelho."))
            }

            val homeDir = context.filesDir
            val tmpDir = context.cacheDir

            val cmd = listOf(adbBin.absolutePath, "pair", "localhost:$port", code.trim())
            Log.i(TAG, "Executando pareamento LADB: ${cmd.joinToString(" ")}")

            val process = ProcessBuilder(cmd)
                .redirectErrorStream(true)
                .apply {
                    environment()["HOME"] = homeDir.absolutePath
                    environment()["TMPDIR"] = tmpDir.absolutePath
                }
                .start()

            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()

            Log.i(TAG, "Resultado do adb pair (exit $exitCode): $output")

            if (exitCode == 0 || output.contains("Successfully paired", ignoreCase = true)) {
                Result.success(output.ifBlank { "Pareado com sucesso na porta $port!" })
            } else {
                Result.failure(Exception(output.ifBlank { "Falha no pareamento. Verifique o código e a porta." }))
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Erro na execução do adb pair: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Conecta ao daemon ADB na porta indicada (adb connect localhost:port).
     */
    suspend fun connect(context: Context, port: Int): Result<String> = withContext(Dispatchers.IO) {
        try {
            val adbBin = getAdbExecutable(context)
            val homeDir = context.filesDir
            val tmpDir = context.cacheDir

            val cmd = listOf(adbBin.absolutePath, "connect", "localhost:$port")
            Log.i(TAG, "Executando conexão LADB: ${cmd.joinToString(" ")}")

            val process = ProcessBuilder(cmd)
                .redirectErrorStream(true)
                .apply {
                    environment()["HOME"] = homeDir.absolutePath
                    environment()["TMPDIR"] = tmpDir.absolutePath
                }
                .start()

            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()

            Log.i(TAG, "Resultado do adb connect (exit $exitCode): $output")

            val isSuccess = output.contains("connected to", ignoreCase = true) ||
                    output.contains("already connected", ignoreCase = true) ||
                    exitCode == 0

            if (isSuccess) {
                connectedPort = port
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(PREF_PORT, port)
                    .apply()

                // Inicializa também dadb para chamadas em memória ultrarrápidas
                try {
                    dadbInstance = Dadb.create("127.0.0.1", port)
                } catch (ignored: Throwable) {}

                Result.success("✅ Conectado com sucesso ao ADB na porta $port! ($output)")
            } else {
                Result.failure(Exception(output.ifBlank { "Não foi possível conectar na porta $port." }))
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Erro na conexão ADB: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Realiza o fluxo completo automático: PAREAR + CONECTAR.
     */
    suspend fun autoPairAndConnect(
        context: Context,
        pairingPort: Int,
        pairingCode: String,
        connectPort: Int?
    ): Result<String> = withContext(Dispatchers.IO) {
        val pairResult = pair(context, pairingPort, pairingCode)
        if (pairResult.isFailure) {
            return@withContext pairResult
        }

        // Porta para conectar após o pareamento: usa a informada ou a própria de pareamento
        val targetConnectPort = connectPort ?: pairingPort
        val connectResult = connect(context, targetConnectPort)
        
        if (connectResult.isSuccess) {
            Result.success("🎉 Pareado e Conectado com Sucesso! (Porta $targetConnectPort)")
        } else {
            // Se falhou ao conectar na porta principal, tenta na própria porta de pareamento
            if (targetConnectPort != pairingPort) {
                val fallbackConnect = connect(context, pairingPort)
                if (fallbackConnect.isSuccess) {
                    return@withContext Result.success("🎉 Pareado e Conectado com Sucesso! (Porta $pairingPort)")
                }
            }
            Result.success("✅ Pareamento concluído com sucesso! Agora toque em Conectar informando a porta principal do IP.")
        }
    }

    /**
     * Executa comandos shell através do binário nativo ou do dadb.
     */
    suspend fun execute(command: String, context: Context? = null): ExecutionResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()

        // 1. Tenta via Dadb em memória
        dadbInstance?.let { dadb ->
            try {
                val response = dadb.shell(command)
                val duration = System.currentTimeMillis() - startTime
                val stdoutList = if (response.output.isNotBlank()) response.output.lines() else emptyList()
                val stderrList = if (response.errorOutput.isNotBlank()) response.errorOutput.lines() else emptyList()

                return@withContext ExecutionResult(
                    scriptName = "ADB Shell",
                    exitCode = response.exitCode,
                    stdout = stdoutList,
                    stderr = stderrList,
                    isSuccess = response.exitCode == 0,
                    executionTimeMs = duration,
                    isRoot = false,
                    executionModeName = "LADB CLONE (UID 2000)"
                )
            } catch (e: Exception) {
                Log.w(TAG, "Dadb shell falhou, tentando fallback via libadb: ${e.message}")
            }
        }

        // 2. Fallback via binário libadb direto
        if (context != null) {
            try {
                val adbBin = getAdbExecutable(context)
                val targetPort = connectedPort ?: 5555
                val cmd = listOf(adbBin.absolutePath, "-s", "localhost:$targetPort", "shell", command)

                val process = ProcessBuilder(cmd)
                    .apply {
                        environment()["HOME"] = context.filesDir.absolutePath
                        environment()["TMPDIR"] = context.cacheDir.absolutePath
                    }
                    .start()

                val stdout = process.inputStream.bufferedReader().readLines()
                val stderr = process.errorStream.bufferedReader().readLines()
                val exitCode = process.waitFor()
                val duration = System.currentTimeMillis() - startTime

                return@withContext ExecutionResult(
                    scriptName = "ADB Shell",
                    exitCode = exitCode,
                    stdout = stdout,
                    stderr = stderr,
                    isSuccess = exitCode == 0,
                    executionTimeMs = duration,
                    isRoot = false,
                    executionModeName = "LADB BINÁRIO (UID 2000)"
                )
            } catch (e: Exception) {
                val duration = System.currentTimeMillis() - startTime
                return@withContext ExecutionResult(
                    scriptName = "ADB Shell",
                    exitCode = -1,
                    stdout = emptyList(),
                    stderr = listOf("Erro ao executar via LADB: ${e.message}"),
                    isSuccess = false,
                    executionTimeMs = duration,
                    isRoot = false,
                    executionModeName = "LADB ERRO"
                )
            }
        }

        val duration = System.currentTimeMillis() - startTime
        ExecutionResult(
            scriptName = "ADB Shell",
            exitCode = -1,
            stdout = emptyList(),
            stderr = listOf("Erro: LADB não está conectado. Conecte nas opções de Depuração Wi-Fi."),
            isSuccess = false,
            executionTimeMs = duration,
            isRoot = false,
            executionModeName = "LADB (Desconectado)"
        )
    }

    fun disconnect() {
        try {
            dadbInstance?.close()
        } catch (ignored: Throwable) {}
        dadbInstance = null
        connectedPort = null
    }

    fun getSavedPort(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(PREF_PORT, 5555)
    }
}
