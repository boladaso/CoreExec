package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.execution.LadbConnector
import com.example.receiver.PairingNotificationHelper
import com.example.receiver.PairingNotificationReceiver
import com.example.ui.theme.TerminalAmber
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen
import com.example.ui.theme.TerminalRed
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceVariant
import kotlinx.coroutines.launch

/**
 * Diálogo ultra responsivo estilo LADB Connect.
 * Projetado para funcionar com perfeição em Janela Flutuante (Floating Window)
 * e Tela Dividida sem nunca cortar os campos de texto.
 */
@Composable
fun WirelessAdbDialog(
    isShizukuRunning: Boolean,
    hasShizukuPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var pairingPort by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }
    var connectPort by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isConnecting by remember { mutableStateOf(false) }

    val isLadbActive = LadbConnector.isConnected()

    LaunchedEffect(Unit) {
        // Inicializa com a última porta salva se houver
        val saved = LadbConnector.getSavedPort(context)
        if (saved > 0 && connectPort.isBlank()) {
            connectPort = saved.toString()
        }

        PairingNotificationReceiver.statusListener = { msg ->
            PairingNotificationReceiver.lastPairedPort?.let { if (it.isNotBlank()) pairingPort = it }
            PairingNotificationReceiver.lastPairedCode?.let { if (it.isNotBlank()) pairingCode = it }
            statusMessage = msg
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = TerminalSurface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(16.dp)
            ) {
                // 1. CABEÇALHO COMPACTO COM BOTÃO FECHAR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0C2A44)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                tint = TerminalCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "LADB Connect (ADB Local)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pareamento sem Root (UID 2000)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2. BADGE DE STATUS DA CONEXÃO
                val isAnyAdbActive = isLadbActive || hasShizukuPermission
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isAnyAdbActive) Color(0xFF0F3820) else Color(0xFF332005))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isAnyAdbActive) TerminalGreen else TerminalAmber)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isLadbActive -> "● LADB Conectado na porta ${LadbConnector.connectedPort} (UID 2000)"
                            hasShizukuPermission -> "● Shizuku Ativo (UID 2000)"
                            else -> "Aguardando pareamento com as Configurações"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAnyAdbActive) TerminalGreen else TerminalAmber
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3. CAMPOS DE ENTRADA (VISÍVEIS E ACESSÍVEIS EM QUALQUER JANELA FLUTUANTE)
                Text(
                    text = "Campos de Pareamento (Copie das Configurações):",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = pairingPort,
                        onValueChange = { if (it.length <= 5 && it.all { c -> c.isDigit() }) pairingPort = it },
                        label = { Text("Porta Parear", fontSize = 11.sp) },
                        placeholder = { Text("ex: 42425", fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pairing_port_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TerminalCyan,
                            unfocusedBorderColor = TerminalBorder
                        )
                    )

                    OutlinedTextField(
                        value = pairingCode,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pairingCode = it },
                        label = { Text("Código (6 dígitos)", fontSize = 11.sp) },
                        placeholder = { Text("ex: 679941", fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pairing_code_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TerminalCyan,
                            unfocusedBorderColor = TerminalBorder
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = connectPort,
                    onValueChange = { if (it.length <= 5 && it.all { c -> c.isDigit() }) connectPort = it },
                    label = { Text("Porta Conexão Principal (ou porta do IP)", fontSize = 11.sp) },
                    placeholder = { Text("ex: 42425 ou porta mostrada na tela de Depuração", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connect_port_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        unfocusedBorderColor = TerminalBorder
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 4. BOTÃO PRINCIPAL DE ATIVAÇÃO / CONEXÃO LADB
                Button(
                    onClick = {
                        isConnecting = true
                        coroutineScope.launch {
                            val pPort = pairingPort.toIntOrNull()
                            val cPort = connectPort.toIntOrNull()

                            if (pPort != null && pairingCode.isNotBlank()) {
                                statusMessage = "Iniciando pareamento local nativo (adb pair localhost:$pPort)..."
                                val result = LadbConnector.autoPairAndConnect(context, pPort, pairingCode, cPort)
                                result.onSuccess { msg ->
                                    statusMessage = msg
                                    onRefresh()
                                    Toast.makeText(context, "Ativado com sucesso via LADB!", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    statusMessage = "Erro no pareamento: ${err.message}"
                                }
                            } else {
                                val targetPort = cPort ?: pPort ?: 5555
                                statusMessage = "Conectando ao daemon ADB na porta $targetPort..."
                                val result = LadbConnector.connect(context, targetPort)
                                result.onSuccess { msg ->
                                    statusMessage = msg
                                    onRefresh()
                                    Toast.makeText(context, "Conectado ao LADB!", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    statusMessage = "Falha na conexão (porta $targetPort): ${err.message}. Se o dispositivo ainda não foi pareado, informe a Porta e o Código de 6 dígitos acima."
                                }
                            }
                            isConnecting = false
                        }
                    },
                    enabled = !isConnecting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("ladb_connect_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TerminalCyan,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isConnecting -> "Processando..."
                            pairingCode.isNotBlank() && pairingPort.isNotBlank() -> "⚡ PAREAR E ATIVAR VIA LADB"
                            else -> "⚡ CONECTAR VIA LADB"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                // 5. MENSAGEM DE STATUS
                statusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = TerminalSurfaceVariant),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = msg,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = if (msg.contains("Sucesso", true) || msg.contains("Conectado", true) || msg.startsWith("✅")) TerminalGreen else TerminalAmber,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 6. BOTÕES AUXILIARES (Opções do Desenvolvedor, Notificação e Shizuku)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Abra Opções do Desenvolvedor manualmente", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Abrir Opções Dev", fontSize = 10.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            PairingNotificationHelper.showPairingNotification(context)
                            statusMessage = "🔔 Notificação enviada! Puxe a barra de notificações para digitar sem sair da tela."
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Notificação", fontSize = 10.sp)
                    }
                }

                if (isShizukuRunning && !hasShizukuPermission) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = TerminalGreen, contentColor = Color.Black)
                    ) {
                        Text("Autorizar Shizuku no App", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Botão de Root se disponível
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            statusMessage = "Ativando ADB via Root..."
                            val res = com.topjohnwu.superuser.Shell.cmd("setprop service.adb.tcp.port 5555 && stop adbd && start adbd").exec()
                            if (res.isSuccess) {
                                statusMessage = "⚡ Sucesso! ADB TCP ativado na porta 5555 via Root."
                                onRefresh()
                            } else {
                                statusMessage = "Falha ao ativar via root: conceda permissão no Magisk/KernelSU."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TerminalGreen)
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(14.dp), tint = TerminalGreen)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tem Root? Ativar ADB com 1 Toque (Porta 5555)", fontSize = 10.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Atualizar", fontSize = 11.sp)
                    }

                    TextButton(onClick = onDismiss) {
                        Text("Fechar", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
