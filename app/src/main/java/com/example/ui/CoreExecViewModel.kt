package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ScriptEntity
import com.example.data.repository.ScriptRepository
import com.example.execution.ExecutionResult
import com.example.execution.ShellExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado da interface do console de logs de execução.
 */
data class ExecutionUiState(
    val isRunning: Boolean = false,
    val isSheetVisible: Boolean = false,
    val script: ScriptEntity? = null,
    val result: ExecutionResult? = null
)

/**
 * Estado da tela de edição/criação de scripts.
 */
data class EditorUiState(
    val isOpen: Boolean = false,
    val scriptId: Long = 0,
    val name: String = "",
    val content: String = "",
    val requiresRoot: Boolean = false,
    val runOnBoot: Boolean = false,
    val nameError: String? = null,
    val contentError: String? = null
)

/**
 * ViewModel central da arquitetura MVVM do CoreExec.
 */
class CoreExecViewModel(
    private val repository: ScriptRepository
) : ViewModel() {

    // Lista de scripts reativa vinda do Room
    val scripts: StateFlow<List<ScriptEntity>> = repository.allScripts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _editorState = MutableStateFlow(EditorUiState())
    val editorState: StateFlow<EditorUiState> = _editorState.asStateFlow()

    private val _executionState = MutableStateFlow(ExecutionUiState())
    val executionState: StateFlow<ExecutionUiState> = _executionState.asStateFlow()

    private val _isRootAvailable = MutableStateFlow(false)
    val isRootAvailable: StateFlow<Boolean> = _isRootAvailable.asStateFlow()

    private val _isShizukuRunning = MutableStateFlow(false)
    val isShizukuRunning: StateFlow<Boolean> = _isShizukuRunning.asStateFlow()

    private val _hasShizukuPermission = MutableStateFlow(false)
    val hasShizukuPermission: StateFlow<Boolean> = _hasShizukuPermission.asStateFlow()

    private val _showWirelessDialog = MutableStateFlow(false)
    val showWirelessDialog: StateFlow<Boolean> = _showWirelessDialog.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        checkPrivileges()
    }

    fun checkPrivileges() {
        viewModelScope.launch {
            _isRootAvailable.value = ShellExecutor.isRootAvailable()
            _isShizukuRunning.value = com.example.execution.ShizukuExecutor.isShizukuRunning()
            _hasShizukuPermission.value = com.example.execution.ShizukuExecutor.hasShizukuPermission()
        }
    }

    fun checkRootAccess() {
        checkPrivileges()
    }

    fun openWirelessDialog() {
        checkPrivileges()
        _showWirelessDialog.value = true
    }

    fun closeWirelessDialog() {
        _showWirelessDialog.value = false
    }

    fun requestShizukuPermission() {
        com.example.execution.ShizukuExecutor.requestShizukuPermission()
        checkPrivileges()
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun openNewScriptDialog() {
        _editorState.value = EditorUiState(
            isOpen = true,
            scriptId = 0,
            name = "",
            content = "#!/system/bin/sh\n\n",
            requiresRoot = false,
            runOnBoot = false
        )
    }

    fun openEditScriptDialog(script: ScriptEntity) {
        _editorState.value = EditorUiState(
            isOpen = true,
            scriptId = script.id,
            name = script.name,
            content = script.content,
            requiresRoot = script.requiresRoot,
            runOnBoot = script.runOnBoot
        )
    }

    fun updateEditorName(name: String) {
        _editorState.update { it.copy(name = name, nameError = null) }
    }

    fun updateEditorContent(content: String) {
        _editorState.update { it.copy(content = content, contentError = null) }
    }

    fun updateEditorRequiresRoot(requiresRoot: Boolean) {
        _editorState.update { it.copy(requiresRoot = requiresRoot) }
    }

    fun updateEditorRunOnBoot(runOnBoot: Boolean) {
        _editorState.update { it.copy(runOnBoot = runOnBoot) }
    }

    fun applyTemplate(templateName: String, templateCode: String, isRoot: Boolean) {
        _editorState.update {
            it.copy(
                name = if (it.name.isBlank()) templateName else it.name,
                content = templateCode,
                requiresRoot = isRoot
            )
        }
    }

    fun closeEditor() {
        _editorState.value = EditorUiState(isOpen = false)
    }

    fun saveScript(): Boolean {
        val current = _editorState.value
        val trimmedName = current.name.trim()
        val trimmedContent = current.content.trim()

        var hasError = false
        if (trimmedName.isEmpty()) {
            _editorState.update { it.copy(nameError = "O nome é obrigatório") }
            hasError = true
        }
        if (trimmedContent.isEmpty()) {
            _editorState.update { it.copy(contentError = "O código do script não pode estar vazio") }
            hasError = true
        }

        if (hasError) return false

        viewModelScope.launch {
            if (current.scriptId == 0L) {
                // Inserir novo
                val newScript = ScriptEntity(
                    name = trimmedName,
                    content = trimmedContent,
                    requiresRoot = current.requiresRoot,
                    runOnBoot = current.runOnBoot
                )
                repository.insertScript(newScript)
            } else {
                // Atualizar existente
                val updatedScript = ScriptEntity(
                    id = current.scriptId,
                    name = trimmedName,
                    content = trimmedContent,
                    requiresRoot = current.requiresRoot,
                    runOnBoot = current.runOnBoot
                )
                repository.updateScript(updatedScript)
            }
            closeEditor()
        }
        return true
    }

    fun deleteScript(script: ScriptEntity) {
        viewModelScope.launch {
            repository.deleteScript(script)
        }
    }

    fun executeScript(script: ScriptEntity) {
        viewModelScope.launch {
            // Abre o painel e sinaliza início de execução
            _executionState.value = ExecutionUiState(
                isRunning = true,
                isSheetVisible = true,
                script = script,
                result = null
            )

            val result = ShellExecutor.execute(
                scriptName = script.name,
                content = script.content,
                requiresRoot = script.requiresRoot
            )

            _executionState.update {
                it.copy(
                    isRunning = false,
                    result = result
                )
            }
        }
    }

    fun closeLogSheet() {
        _executionState.update { it.copy(isSheetVisible = false) }
    }

    fun clearLogs() {
        _executionState.update { it.copy(result = null) }
    }
}

class CoreExecViewModelFactory(
    private val repository: ScriptRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CoreExecViewModel::class.java)) {
            return CoreExecViewModel(repository) as T
        }
        throw IllegalArgumentException("Classe ViewModel desconhecida")
    }
}
