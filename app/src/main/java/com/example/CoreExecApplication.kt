package com.example

import android.app.Application
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.ScriptEntity
import com.example.data.repository.ScriptRepository
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Classe Application principal do CoreExec.
 * Configura o libsu globalmente e inicializa o repositório de dados.
 */
class CoreExecApplication : Application() {

    companion object {
        private const val TAG = "CoreExecApp"
        private const val PREFS_NAME = "coreexec_prefs"
        private const val PREF_KEY_INITIAL_SEEDED = "has_seeded_initial_scripts_v2"
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy {
        AppDatabase.getDatabase(this)
    }

    val repository: ScriptRepository by lazy {
        ScriptRepository(database.scriptDao())
    }

    override fun onCreate() {
        super.onCreate()

        // Configuração recomendada da biblioteca libsu
        Shell.enableVerboseLogging = BuildConfig.DEBUG
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(30)
        )

        // Limpa possíveis scripts duplicados e inicializa exemplos apenas na 1ª instalação
        applicationScope.launch {
            try {
                // 1. Remove quaisquer scripts duplicados acumulados por versões anteriores
                val removedDuplicates = database.scriptDao().deduplicateScripts()
                if (removedDuplicates > 0) {
                    Log.i(TAG, "Removidos $removedDuplicates scripts duplicados com sucesso.")
                }

                // 2. Controla o seeding inicial via SharedPreferences para nunca re-inserir após saídas/reboots
                val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                val alreadySeeded = prefs.getBoolean(PREF_KEY_INITIAL_SEEDED, false)

                if (!alreadySeeded) {
                    val count = database.scriptDao().getScriptsCount()
                    if (count == 0) {
                        populateInitialScripts()
                    }
                    prefs.edit().putBoolean(PREF_KEY_INITIAL_SEEDED, true).apply()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Falha na sincronização inicial de scripts: ${e.message}")
            }
        }
    }

    private suspend fun populateInitialScripts() {
        val sample1 = ScriptEntity(
            name = "Informações do Sistema",
            content = """
                uname -a
                getprop ro.build.version.release
                getprop ro.product.model
                uptime
            """.trimIndent(),
            requiresRoot = false,
            runOnBoot = false
        )

        val sample2 = ScriptEntity(
            name = "Teste de Conectividade",
            content = """
                ping -c 3 8.8.8.8
                ip addr show wlan0 2>/dev/null || ip addr show
            """.trimIndent(),
            requiresRoot = false,
            runOnBoot = false
        )

        val sample3 = ScriptEntity(
            name = "Limpeza de Cache (Root)",
            content = """
                echo "Limpando caches do sistema de arquivos..."
                sync
                echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || echo "Requer permissão de root total"
                free -m 2>/dev/null || cat /proc/meminfo | head -n 5
            """.trimIndent(),
            requiresRoot = true,
            runOnBoot = false
        )

        val sample4 = ScriptEntity(
            name = "Log de Inicialização (Boot)",
            content = """
                echo "Dispositivo iniciado em: $(date)" >> /data/local/tmp/coreexec_boot.log 2>/dev/null || echo "Boot concluído com sucesso!"
                echo "Uptime: $(uptime)"
            """.trimIndent(),
            requiresRoot = false,
            runOnBoot = true
        )

        database.scriptDao().insertScript(sample1)
        database.scriptDao().insertScript(sample2)
        database.scriptDao().insertScript(sample3)
        database.scriptDao().insertScript(sample4)
        Log.i(TAG, "Scripts de exemplo adicionados com sucesso ao banco Room.")
    }
}
