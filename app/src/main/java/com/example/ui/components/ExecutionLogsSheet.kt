package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ExecutionUiState
import com.example.ui.theme.TerminalAmber
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCodeBg
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen
import com.example.ui.theme.TerminalRed
import com.example.ui.theme.TerminalSurface

private enum class LogFilter {
    ALL, STDOUT, STDERR
}

/**
 * ModalBottomSheet que exibe em tempo real ou após a execução
 * os logs de stdout, stderr, código de saída e tempo de resposta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutionLogsSheet(
    executionState: ExecutionUiState,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onReRun: () -> Unit
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(LogFilter.ALL) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(TerminalBorder)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            // Header do Console
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = null,
                            tint = TerminalGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = executionState.script?.name ?: stringResource(R.string.title_execution_logs),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (executionState.script?.requiresRoot == true) "Modo Root (libsu)" else "Modo Usuário (ProcessBuilder)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (executionState.script?.requiresRoot == true) TerminalAmber else TerminalCyan
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_logs_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.btn_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Status Badge Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (executionState.isRunning) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = TerminalCyan
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.status_running),
                                style = MaterialTheme.typography.labelMedium,
                                color = TerminalCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (executionState.result != null) {
                        val result = executionState.result
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (result.isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (result.isSuccess) TerminalGreen else TerminalRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (result.isSuccess) {
                                    stringResource(R.string.status_success)
                                } else {
                                    stringResource(R.string.status_error, result.exitCode)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (result.isSuccess) TerminalGreen else TerminalRed,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "${result.executionTimeMs} ms",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Aguardando execução...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filtros de saída (Todos, STDOUT, STDERR)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == LogFilter.ALL,
                    onClick = { selectedFilter = LogFilter.ALL },
                    label = { Text("Tudo") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = TerminalGreen
                    )
                )
                FilterChip(
                    selected = selectedFilter == LogFilter.STDOUT,
                    onClick = { selectedFilter = LogFilter.STDOUT },
                    label = {
                        Text("STDOUT (${executionState.result?.stdout?.size ?: 0})")
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = TerminalGreen
                    )
                )
                FilterChip(
                    selected = selectedFilter == LogFilter.STDERR,
                    onClick = { selectedFilter = LogFilter.STDERR },
                    label = {
                        Text("STDERR (${executionState.result?.stderr?.size ?: 0})")
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF450A0A),
                        selectedLabelColor = TerminalRed
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Janela do Terminal Escura
            val scrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 340.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(TerminalCodeBg)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
                    .padding(12.dp)
                    .verticalScroll(scrollState)
            ) {
                if (executionState.isRunning) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = TerminalGreen
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Executando processo no shell...",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = TerminalCyan
                        )
                    }
                } else if (executionState.result == null) {
                    Text(
                        text = "$ sh script.sh\n[Aguardando início...]",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val result = executionState.result
                    val stdoutLines = result.stdout
                    val stderrLines = result.stderr

                    Column {
                        // Linha de comando simulada
                        Text(
                            text = "$ ${if (result.isRoot) "su -c" else "sh -c"} \"${result.scriptName}\"",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TerminalCyan
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 6.dp),
                            color = TerminalBorder.copy(alpha = 0.5f)
                        )

                        // Conteúdo STDOUT
                        if (selectedFilter != LogFilter.STDERR) {
                            if (stdoutLines.isNotEmpty()) {
                                stdoutLines.forEach { line ->
                                    Text(
                                        text = line,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = Color(0xFFE2E8F0),
                                        modifier = Modifier.padding(vertical = 1.dp)
                                    )
                                }
                            } else if (selectedFilter == LogFilter.STDOUT) {
                                Text(
                                    text = "[Nenhuma saída em STDOUT]",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Conteúdo STDERR
                        if (selectedFilter != LogFilter.STDOUT) {
                            if (stderrLines.isNotEmpty()) {
                                if (selectedFilter == LogFilter.ALL && stdoutLines.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                stderrLines.forEach { errLine ->
                                    Text(
                                        text = errLine,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = TerminalRed,
                                        modifier = Modifier.padding(vertical = 1.dp)
                                    )
                                }
                            } else if (selectedFilter == LogFilter.STDERR) {
                                Text(
                                    text = "[Nenhum erro registrado em STDERR]",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = TerminalGreen
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "[Processo finalizado com código ${result.exitCode}]",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = if (result.isSuccess) TerminalGreen else TerminalAmber
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Botões de Ação na barra inferior do Modal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val textToCopy = executionState.result?.fullLog
                            ?: executionState.script?.content
                            ?: ""
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Logs CoreExec", textToCopy)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, context.getString(R.string.toast_logs_copied), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("copy_logs_button"),
                    enabled = executionState.result != null
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.copy_output))
                }

                Button(
                    onClick = onReRun,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rerun_script_button"),
                    enabled = !executionState.isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (executionState.isRunning) "Executando..." else "Executar Novamente")
                }
            }
        }
    }
}
