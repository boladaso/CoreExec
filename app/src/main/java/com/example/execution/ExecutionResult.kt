package com.example.execution

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Modelo com o resultado completo da execução de um script shell,
 * contendo código de saída, stdout, stderr, tempo e contexto.
 */
data class ExecutionResult(
    val scriptName: String,
    val exitCode: Int,
    val stdout: List<String>,
    val stderr: List<String>,
    val isSuccess: Boolean,
    val executionTimeMs: Long,
    val isRoot: Boolean,
    val executionModeName: String = if (isRoot) "ROOT (libsu)" else "USER (ProcessBuilder)",
    val timestamp: Long = System.currentTimeMillis()
) {
    val fullLog: String
        get() = buildString {
            val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
            appendLine("[$dateStr] Modo: $executionModeName")
            appendLine("Script: $scriptName")
            appendLine("Status: ${if (isSuccess) "SUCESSO" else "FALHA"} (Código de Saída: $exitCode) | Tempo: ${executionTimeMs}ms")
            appendLine("----------------------------------------")
            if (stdout.isNotEmpty()) {
                appendLine("[STDOUT]")
                stdout.forEach { appendLine(it) }
            } else {
                appendLine("[STDOUT vazio]")
            }
            if (stderr.isNotEmpty()) {
                appendLine("----------------------------------------")
                appendLine("[STDERR]")
                stderr.forEach { appendLine(it) }
            }
            appendLine("----------------------------------------")
            appendLine("Fim da execução.")
        }
}
