package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ScriptEntity
import com.example.execution.LadbConnector
import com.example.ui.CoreExecViewModel
import com.example.ui.components.AboutDialog
import com.example.ui.components.ExecutionLogsSheet
import com.example.ui.components.ScriptCard
import com.example.ui.components.ScriptEditorDialog
import com.example.ui.components.WirelessAdbDialog
import com.example.ui.theme.TerminalAmber
import com.example.ui.theme.TerminalBackground
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCodeBg
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen
import com.example.ui.theme.TerminalSurface

private enum class ScriptFilterType {
    ALL, ROOT_ONLY, BOOT_ONLY
}

/**
 * Tela Inicial (Home) do aplicativo CoreExec.
 * Exibe lista de scripts, barra de busca, status do root e botão de novo script.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: CoreExecViewModel,
    modifier: Modifier = Modifier
) {
    val scripts by viewModel.scripts.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val executionState by viewModel.executionState.collectAsStateWithLifecycle()
    val isRootAvailable by viewModel.isRootAvailable.collectAsStateWithLifecycle()
    val isShizukuRunning by viewModel.isShizukuRunning.collectAsStateWithLifecycle()
    val hasShizukuPermission by viewModel.hasShizukuPermission.collectAsStateWithLifecycle()
    val showWirelessDialog by viewModel.showWirelessDialog.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    var activeFilter by remember { mutableStateOf(ScriptFilterType.ALL) }
    var showAboutDialog by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Filtra scripts conforme pesquisa e tipo
    val filteredScripts = remember(scripts, searchQuery, activeFilter) {
        scripts.filter { script ->
            val matchesSearch = script.name.contains(searchQuery, ignoreCase = true) ||
                    script.content.contains(searchQuery, ignoreCase = true)
            val matchesType = when (activeFilter) {
                ScriptFilterType.ALL -> true
                ScriptFilterType.ROOT_ONLY -> script.requiresRoot
                ScriptFilterType.BOOT_ONLY -> script.runOnBoot
            }
            matchesSearch && matchesType
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = TerminalBackground,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0F172A))
                                .border(1.dp, TerminalGreen.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ">_",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TerminalGreen
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "CoreExec",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    // Status Badge do Wi-Fi ADB (LADB / Shizuku)
                    val isLadbConnected = LadbConnector.isConnected()
                    Surface(
                        modifier = Modifier
                            .clickable { viewModel.openWirelessDialog() }
                            .padding(end = 4.dp)
                            .testTag("wireless_adb_badge"),
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            isLadbConnected || hasShizukuPermission -> Color(0xFF064E3B)
                            isShizukuRunning -> Color(0xFF451A03)
                            else -> Color(0xFF1E293B)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                tint = when {
                                    isLadbConnected || hasShizukuPermission -> TerminalGreen
                                    isShizukuRunning -> TerminalAmber
                                    else -> Color.Gray
                                },
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when {
                                    isLadbConnected -> "LADB ON"
                                    hasShizukuPermission -> "WI-FI ADB"
                                    isShizukuRunning -> "AUTORIZAR"
                                    else -> "WI-FI OFF"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = when {
                                    isLadbConnected || hasShizukuPermission -> TerminalGreen
                                    isShizukuRunning -> TerminalAmber
                                    else -> Color(0xFF94A3B8)
                                }
                            )
                        }
                    }

                    // Status Badge do Root
                    Surface(
                        modifier = Modifier
                            .clickable { viewModel.checkRootAccess() }
                            .padding(end = 4.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isRootAvailable) Color(0xFF451A03) else Color(0xFF0C2A44)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isRootAvailable) Icons.Default.AdminPanelSettings else Icons.Default.Security,
                                contentDescription = null,
                                tint = if (isRootAvailable) TerminalAmber else TerminalCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isRootAvailable) "ROOT" else "USER",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = if (isRootAvailable) TerminalAmber else TerminalCyan
                            )
                        }
                    }

                    IconButton(onClick = { viewModel.checkRootAccess() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Atualizar status de root",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.testTag("about_app_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = stringResource(R.string.btn_about),
                            tint = TerminalGreen
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = TerminalSurface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.openNewScriptDialog() },
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp)
                    .testTag("fab_create_script"),
                containerColor = TerminalGreen,
                contentColor = MaterialTheme.colorScheme.surface,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.btn_create_script)
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.btn_create_script),
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Barra de Busca
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalSurface)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.onSearchQueryChanged(it) },
                    placeholder = {
                        Text(
                            text = "Pesquisar scripts...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Limpar busca",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_script_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TerminalCodeBg,
                        unfocusedContainerColor = TerminalCodeBg,
                        focusedBorderColor = TerminalGreen,
                        unfocusedBorderColor = TerminalBorder
                    )
                )
            }

            // Barra de Filtros (Todos, Root, Boot)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeFilter == ScriptFilterType.ALL,
                    onClick = { activeFilter = ScriptFilterType.ALL },
                    label = { Text("Todos (${scripts.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = TerminalGreen
                    )
                )

                FilterChip(
                    selected = activeFilter == ScriptFilterType.ROOT_ONLY,
                    onClick = { activeFilter = ScriptFilterType.ROOT_ONLY },
                    label = { Text("Root") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = if (activeFilter == ScriptFilterType.ROOT_ONLY) TerminalAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF451A03),
                        selectedLabelColor = TerminalAmber
                    )
                )

                FilterChip(
                    selected = activeFilter == ScriptFilterType.BOOT_ONLY,
                    onClick = { activeFilter = ScriptFilterType.BOOT_ONLY },
                    label = { Text("No Boot") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (activeFilter == ScriptFilterType.BOOT_ONLY) TerminalGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = TerminalGreen
                    )
                )
            }

            // Lista de Scripts (LazyColumn) ou Empty State
            if (filteredScripts.isEmpty()) {
                EmptyStateView(
                    isSearch = searchQuery.isNotBlank(),
                    onCreateFirst = { viewModel.openNewScriptDialog() }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("scripts_lazy_column"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = filteredScripts,
                        key = { it.id }
                    ) { script ->
                        ScriptCard(
                            script = script,
                            onRun = { viewModel.executeScript(it) },
                            onEdit = { viewModel.openEditScriptDialog(it) },
                            onDelete = { viewModel.deleteScript(it) }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(96.dp))
                    }
                }
            }
        }
    }

    // Diálogo Sobre o CoreExec
    if (showAboutDialog) {
        AboutDialog(
            onDismiss = { showAboutDialog = false }
        )
    }

    // Diálogo de Depuração Wi-Fi (Shizuku / ADB)
    if (showWirelessDialog) {
        WirelessAdbDialog(
            isShizukuRunning = isShizukuRunning,
            hasShizukuPermission = hasShizukuPermission,
            onRequestPermission = { viewModel.requestShizukuPermission() },
            onRefresh = { viewModel.checkPrivileges() },
            onDismiss = { viewModel.closeWirelessDialog() }
        )
    }

    // Diálogo de Edição / Criação
    ScriptEditorDialog(
        editorState = editorState,
        onNameChange = { viewModel.updateEditorName(it) },
        onContentChange = { viewModel.updateEditorContent(it) },
        onRequiresRootChange = { viewModel.updateEditorRequiresRoot(it) },
        onRunOnBootChange = { viewModel.updateEditorRunOnBoot(it) },
        onApplyTemplate = { name, code, isRoot -> viewModel.applyTemplate(name, code, isRoot) },
        onSave = { viewModel.saveScript() },
        onDismiss = { viewModel.closeEditor() }
    )

    // Modal BottomSheet de Logs em Tempo Real
    if (executionState.isSheetVisible) {
        ExecutionLogsSheet(
            executionState = executionState,
            sheetState = sheetState,
            onDismiss = { viewModel.closeLogSheet() },
            onReRun = {
                executionState.script?.let { viewModel.executeScript(it) }
            }
        )
    }
}

@Composable
private fun EmptyStateView(
    isSearch: Boolean,
    onCreateFirst: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color(0xFF0F172A))
                .border(1.5.dp, TerminalBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Terminal,
                contentDescription = null,
                tint = TerminalGreen,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isSearch) "Nenhum script encontrado" else stringResource(R.string.no_scripts_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isSearch) "Tente outros termos de busca." else stringResource(R.string.no_scripts_desc),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
