package com.example.execution

import android.content.pm.PackageManager
import android.util.Log
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Utilitário responsável pela execução de comandos Shell com privilégios de ADB (UID 2000)
 * através do Shizuku / Depuração por Wi-Fi do Android.
 */
object ShizukuExecutor {

    private const val TAG = "ShizukuExecutor"
    private const val PROCESS_TIMEOUT_SECONDS = 60L

    /**
     * Verifica se o serviço do Shizuku está em execução no sistema.
     */
    fun isShizukuRunning(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (e: Throwable) {
            Log.w(TAG, "Shizuku não disponível: ${e.message}")
            false
        }
    }

    /**
     * Verifica se nosso aplicativo tem a permissão concedida no Shizuku.
     */
    fun hasShizukuPermission(): Boolean {
        return try {
            if (!isShizukuRunning()) return false
            if (Shizuku.isPreV11()) return false
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Throwable) {
            Log.w(TAG, "Erro verificando permissão Shizuku: ${e.message}")
            false
        }
    }

    /**
     * Solicita permissão ao usuário caso o Shizuku esteja ativo mas sem permissão.
     */
    fun requestShizukuPermission(requestCode: Int = 1001) {
        try {
            if (isShizukuRunning() && !hasShizukuPermission()) {
                Shizuku.requestPermission(requestCode)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Falha ao solicitar permissão no Shizuku: ${e.message}")
        }
    }

    /**
     * Executa comandos através do processo elevado do Shizuku (UID 2000 - Shell / ADB).
     */
    fun execute(
        scriptName: String,
        content: String,
        startTime: Long,
        modeName: String = "DEPURAÇÃO WI-FI (Shizuku ADB - UID 2000)"
    ): ExecutionResult {
        var process: Process? = null
        val stdoutList = mutableListOf<String>()
        val stderrList = mutableListOf<String>()

        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            process = method.invoke(null, arrayOf("sh", "-c", content), null, null) as Process

            val stdoutThread = Thread {
                try {
                    BufferedReader(InputStreamReader(process.inputStream)).useLines { lines ->
                        lines.forEach { synchronized(stdoutList) { stdoutList.add(it) } }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Erro lendo stdout Shizuku: ${e.message}")
                }
            }

            val stderrThread = Thread {
                try {
                    BufferedReader(InputStreamReader(process.errorStream)).useLines { lines ->
                        lines.forEach { synchronized(stderrList) { stderrList.add(it) } }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Erro lendo stderr Shizuku: ${e.message}")
                }
            }

            stdoutThread.start()
            stderrThread.start()

            val finished = process.waitFor(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                synchronized(stderrList) {
                    stderrList.add("Timeout: o script ultrapassou o limite de ${PROCESS_TIMEOUT_SECONDS}s no Shizuku e foi interrompido.")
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
                isRoot = false, // Executa como ADB (UID 2000)
                executionModeName = modeName
            )
        } catch (e: Throwable) {
            Log.e(TAG, "Erro fatal executando script via Shizuku", e)
            val duration = System.currentTimeMillis() - startTime
            ExecutionResult(
                scriptName = scriptName,
                exitCode = -1,
                stdout = emptyList(),
                stderr = listOf("Erro ao executar via Shizuku: ${e.localizedMessage ?: e.toString()}"),
                isSuccess = false,
                executionTimeMs = duration,
                isRoot = false,
                executionModeName = modeName
            )
        } finally {
            try {
                process?.destroy()
            } catch (ignored: Exception) {}
        }
    }
}
