package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.execution.ShellExecutor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver real para inicialização do sistema (BOOT_COMPLETED).
 * Recupera os scripts marcados com `runOnBoot == true` do Room
 * e executa cada um de forma assíncrona com goAsync().
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CoreExecBootReceiver"
    }

    private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.i(TAG, "BootReceiver acionado com a ação: $action")

        if (Intent.ACTION_BOOT_COMPLETED == action ||
            "android.intent.action.QUICKBOOT_POWERON" == action ||
            "com.htc.intent.action.QUICKBOOT_POWERON" == action
        ) {
            val pendingResult = goAsync()

            receiverScope.launch {
                try {
                    val database = AppDatabase.getDatabase(context)
                    val bootScripts = database.scriptDao().getBootScripts()

                    Log.i(TAG, "Encontrados ${bootScripts.size} scripts configurados para execução no boot.")

                    for (script in bootScripts) {
                        Log.i(TAG, "Iniciando script de boot: '${script.name}' (Root: ${script.requiresRoot})")
                        val result = ShellExecutor.execute(
                            scriptName = script.name,
                            content = script.content,
                            requiresRoot = script.requiresRoot
                        )

                        if (result.isSuccess) {
                            Log.i(TAG, "Script '${script.name}' finalizado com sucesso em ${result.executionTimeMs}ms.")
                            if (result.stdout.isNotEmpty()) {
                                Log.i(TAG, "STDOUT: ${result.stdout.joinToString("\n")}")
                            }
                        } else {
                            Log.e(TAG, "Script '${script.name}' falhou (Exit: ${result.exitCode}): ${result.stderr.joinToString("\n")}")
                        }
                    }
                } catch (e: Throwable) {
                    Log.e(TAG, "Erro crítico ao processar scripts no boot", e)
                } finally {
                    Log.i(TAG, "Execução dos scripts de boot concluída.")
                    pendingResult.finish()
                }
            }
        }
    }
}
