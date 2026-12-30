package com.example.data.repository

import com.example.data.local.ScriptDao
import com.example.data.local.ScriptEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/**
 * Repositório que abstrai a fonte de dados local (Room)
 * para a camada de visualização (ViewModel) e componentes do sistema (BroadcastReceiver).
 */
class ScriptRepository(private val scriptDao: ScriptDao) {

    val allScripts: Flow<List<ScriptEntity>> = scriptDao.getAllScripts()
        .flowOn(Dispatchers.IO)

    suspend fun getBootScripts(): List<ScriptEntity> = withContext(Dispatchers.IO) {
        scriptDao.getBootScripts()
    }

    suspend fun getScriptById(id: Long): ScriptEntity? = withContext(Dispatchers.IO) {
        scriptDao.getScriptById(id)
    }

    suspend fun insertScript(script: ScriptEntity): Long = withContext(Dispatchers.IO) {
        scriptDao.insertScript(script)
    }

    suspend fun updateScript(script: ScriptEntity) = withContext(Dispatchers.IO) {
        scriptDao.updateScript(script)
    }

    suspend fun deleteScript(script: ScriptEntity) = withContext(Dispatchers.IO) {
        scriptDao.deleteScript(script)
    }

    suspend fun deleteScriptById(id: Long) = withContext(Dispatchers.IO) {
        scriptDao.deleteScriptById(id)
    }

    suspend fun getScriptsCount(): Int = withContext(Dispatchers.IO) {
        scriptDao.getScriptsCount()
    }

    suspend fun deduplicateScripts(): Int = withContext(Dispatchers.IO) {
        scriptDao.deduplicateScripts()
    }
}
