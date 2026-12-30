package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.EditorUiState
import com.example.ui.theme.TerminalAmber
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCodeBg
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen
import com.example.ui.theme.TerminalSurface

/**
 * Diálogo de criação e edição de scripts do CoreExec.
 * Possui campos para nome, editor multiline de script shell,
 * switches para privilégio root e gatilho no boot.
 */
@Composable
fun ScriptEditorDialog(
    editorState: EditorUiState,
    onNameChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onRequiresRootChange: (Boolean) -> Unit,
    onRunOnBootChange: (Boolean) -> Unit,
    onApplyTemplate: (String, String, Boolean) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!editorState.isOpen) return

    val isEditing = editorState.scriptId != 0L
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .heightIn(max = 700.dp)
            .imePadding()
            .clip(RoundedCornerShape(16.dp)),
        containerColor = TerminalSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = null,
                        tint = TerminalGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (isEditing) "Editar Script" else stringResource(R.string.btn_create_script),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
            ) {
                // Campo Nome do Script
                OutlinedTextField(
                    value = editorState.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.label_name)) },
                    placeholder = { Text(stringResource(R.string.label_name_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Title,
                            contentDescription = null,
                            tint = TerminalCyan
                        )
                    },
                    isError = editorState.nameError != null,
                    supportingText = {
                        if (editorState.nameError != null) {
                            Text(editorState.nameError, color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("script_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalGreen,
                        unfocusedBorderColor = TerminalBorder,
                        focusedLabelColor = TerminalGreen
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Modelos rápidos de scripts (templates)
                Text(
                    text = "Modelos Rápidos:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            val sm8750Script = """
# Nubia NP05J - SM8750 Fused Thermal & Max Performance
# Requer Superusuário ROOT (Magisk/KernelSU)
LOG="/data/local/tmp/sm8750_fused.log"
log() { echo "${'$'}*"; echo "${'$'}*" >> "${'$'}LOG"; }
warn() { echo "[!!] ${'$'}*"; echo "[!!] ${'$'}*" >> "${'$'}LOG"; }
ws() { [ -e "${'$'}1" ] || return 1; echo "${'$'}2" > "${'$'}1" 2>/dev/null; }
ws_lock() {
    [ -e "${'$'}1" ] || return 1
    chmod 666 "${'$'}1" 2>/dev/null
    echo "${'$'}2" > "${'$'}1" 2>/dev/null
    local r=${'$'}?
    chmod 444 "${'$'}1" 2>/dev/null
    return ${'$'}r
}

date > "${'$'}LOG"
log "=== NP05J SM8750 FUSED v1.0 ==="

# 1. Daemon Kill
for pkg in com.zte.thermald com.zte.thermalbridge com.zte.powersavemode; do
    am force-stop "${'$'}pkg" 2>/dev/null
    pkill -f "${'$'}pkg" 2>/dev/null
done
for d in android.hardware.thermal-service.qti android.hardware.thermal-service thermal-engine-v2 thermal-engine thermal-hal thermald; do
    pkill -f "${'$'}d" 2>/dev/null
done
for svc in thermal-engine vendor.thermal-engine thermal-hal vendor.thermal-hal thermal thermald; do
    stop "${'$'}svc" 2>/dev/null
done

# 2. Kernel Module Disable
ws "/sys/module/qcom_cpufreq_thermal/parameters/enabled" "0" && log "qcom_cpufreq_thermal desativado"

# 3. Trip points 130000
for base in /sys/class/thermal /sys/devices/virtual/thermal; do
    for zone in "${'$'}base"/thermal_zone*/; do
        [ -d "${'$'}zone" ] || continue
        ws_lock "${'$'}{zone}mode" "disabled"
        for tp in "${'$'}{zone}"trip_point_*_temp; do
            [ -f "${'$'}tp" ] && ws_lock "${'$'}tp" "130000"
        done
    done
done

# 4. GPU Adreno 830
KGSL="/sys/class/kgsl/kgsl-3d0"
if [ -d "${'$'}KGSL" ]; then
    ws_lock "${'$'}{KGSL}/thermal_pwrlevel" "0"
    ws_lock "${'$'}{KGSL}/max_pwrlevel" "0"
    ws_lock "${'$'}{KGSL}/max_gpuclk" "1100000000"
    ws_lock "${'$'}{KGSL}/throttling" "0"
    ws_lock "${'$'}{KGSL}/lm" "0"
    ws_lock "${'$'}{KGSL}/bcl" "0"
    ws_lock "${'$'}{KGSL}/acd" "0"
    log "GPU Adreno 830 destravada para 1.1GHz"
fi

# 5. Setprop
setprop persist.sys.game.super.enable 1
setprop debug.thermal.throttle.disable true
setprop vendor.thermal.gpu_cooling_index 0
setprop vendor.thermal.mode_cur 0

echo "Otimização Térmica Aplicada com Sucesso!"
""".trimIndent()
                            onApplyTemplate(
                                "Nubia SM8750 Thermal & Perf",
                                sm8750Script,
                                true
                            )
                        },
                        label = { Text("Nubia SM8750 (Thermal & Perf)") },
                        leadingIcon = {
                            Icon(Icons.Default.ElectricBolt, contentDescription = null, modifier = Modifier.size(14.dp), tint = TerminalAmber)
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    AssistChip(
                        onClick = {
                            onApplyTemplate(
                                "Tela Esticada MC5",
                                "# Esticar resolução para campo de visão amplo (4:3)\n# Requer Depuração Wi-Fi (Shizuku/ADB) ou Root\nwm size 1080x1440\nwm density 400\necho \"Resolução aplicada: $(wm size)\"\necho \"Densidade aplicada: $(wm density)\"",
                                false
                            )
                        },
                        label = { Text("Tela Esticada (MC5)") },
                        leadingIcon = {
                            Icon(Icons.Default.ElectricBolt, contentDescription = null, modifier = Modifier.size(14.dp), tint = TerminalGreen)
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    AssistChip(
                        onClick = {
                            onApplyTemplate(
                                "Restaurar Resolução Padrão",
                                "# Restaurar tamanho e densidade para os padrões de fábrica\nwm size reset\nwm density reset\necho \"Resolução restaurada: $(wm size)\"\necho \"Densidade restaurada: $(wm density)\"",
                                false
                            )
                        },
                        label = { Text("Resetar Resolução") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    AssistChip(
                        onClick = {
                            onApplyTemplate(
                                "Ping de Rede",
                                "ping -c 4 8.8.8.8\nip route",
                                false
                            )
                        },
                        label = { Text("Ping DNS") },
                        leadingIcon = {
                            Icon(Icons.Default.ElectricBolt, contentDescription = null, modifier = Modifier.size(14.dp), tint = TerminalCyan)
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    AssistChip(
                        onClick = {
                            onApplyTemplate(
                                "Informações de Hardware",
                                "cat /proc/cpuinfo | grep 'model name' | head -n 1\ncat /proc/meminfo | head -n 4\ndf -h /data",
                                false
                            )
                        },
                        label = { Text("Hardware Info") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    AssistChip(
                        onClick = {
                            onApplyTemplate(
                                "Otimizar RAM (Root)",
                                "echo \"Sincronizando disco e liberando buffers...\"\nsync\necho 3 > /proc/sys/vm/drop_caches\nfree -m",
                                true
                            )
                        },
                        label = { Text("Drop Caches (Root)") },
                        leadingIcon = {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(14.dp), tint = TerminalAmber)
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    AssistChip(
                        onClick = {
                            onApplyTemplate(
                                "Bateria & Temperatura",
                                "dumpsys battery | grep -E 'level|temperature|status'\ngetprop ro.hardware",
                                false
                            )
                        },
                        label = { Text("Status Bateria") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Campo Código do Script
                Text(
                    text = stringResource(R.string.label_script_code),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = editorState.content,
                    onValueChange = onContentChange,
                    placeholder = {
                        Text(
                            "#!/system/bin/sh\n# Digite seus comandos shell aqui...\necho \"Executando comando\"",
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    isError = editorState.contentError != null,
                    supportingText = {
                        if (editorState.contentError != null) {
                            Text(editorState.contentError, color = MaterialTheme.colorScheme.error)
                        } else {
                            Text(
                                "Suporta comandos nativos do Android e binários /system/bin",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    minLines = 7,
                    maxLines = 14,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("script_content_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TerminalCodeBg,
                        unfocusedContainerColor = TerminalCodeBg,
                        focusedBorderColor = TerminalGreen,
                        unfocusedBorderColor = TerminalBorder
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = TerminalBorder.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Switch 1: Privilégio Root (libsu)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = if (editorState.requiresRoot) TerminalAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.switch_root),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.switch_root_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = editorState.requiresRoot,
                        onCheckedChange = onRequiresRootChange,
                        modifier = Modifier.testTag("switch_root"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.surface,
                            checkedTrackColor = TerminalAmber
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Switch 2: Executar no Boot
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (editorState.runOnBoot) TerminalGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.switch_boot),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.switch_boot_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = editorState.runOnBoot,
                        onCheckedChange = onRunOnBootChange,
                        modifier = Modifier.testTag("switch_boot"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.surface,
                            checkedTrackColor = TerminalGreen
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                modifier = Modifier.testTag("save_script_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerminalGreen,
                    contentColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Text(stringResource(R.string.btn_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_script_button")
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}
