package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.example.MainActivity
import com.example.R

/**
 * Receiver para capturar o código e a porta de pareamento diretamente da Barra de Notificações.
 * Permite ao usuário emparelhar sem que o pop-up de Configurações do Desenvolvedor seja cancelado ao minimizar!
 */
class PairingNotificationReceiver : BroadcastReceiver() {

    companion object {
        const val TAG = "PairingReceiver"
        const val ACTION_PAIRING_INPUT = "com.example.ACTION_PAIRING_INPUT"
        const val ACTION_DISMISS = "com.example.ACTION_DISMISS_PAIRING"
        const val KEY_PAIRING_TEXT = "key_pairing_text"
        const val NOTIFICATION_ID = 9001
        const val CHANNEL_ID = "channel_wireless_adb_pairing"

        var lastPairedPort: String? = null
        var lastPairedCode: String? = null
        var statusListener: ((String) -> Unit)? = null
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DISMISS) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(NOTIFICATION_ID)
            return
        }

        if (intent.action == ACTION_PAIRING_INPUT) {
            val results = RemoteInput.getResultsFromIntent(intent)
            val inputText = results?.getCharSequence(KEY_PAIRING_TEXT)?.toString()?.trim()

            if (!inputText.isNullOrBlank()) {
                Log.i(TAG, "Entrada recebida da notificação: $inputText")
                
                // Trata formatos: "37123 123456" ou "37123, 123456" ou "37123-123456" ou apenas "123456"
                val tokens = inputText.split(Regex("[\\s,;:-]+")).filter { it.isNotBlank() }
                
                val (port, code) = when {
                    tokens.size >= 2 -> Pair(tokens[0], tokens[1])
                    tokens.size == 1 && tokens[0].length == 6 -> Pair("", tokens[0])
                    tokens.size == 1 && tokens[0].length == 5 -> Pair(tokens[0], "")
                    else -> Pair("", "")
                }

                if (port.isNotBlank()) lastPairedPort = port
                if (code.isNotBlank()) lastPairedCode = code

                val message = "✅ Código recebido: Porta=${lastPairedPort ?: "?"} | PIN=${lastPairedCode ?: "?"}"
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                statusListener?.invoke(message)

                // Atualiza a notificação informando o sucesso
                updateNotificationWithSuccess(context, lastPairedPort, lastPairedCode)
            }
        }
    }

    private fun updateNotificationWithSuccess(context: Context, port: String?, code: String?) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("✅ Código de Pareamento Capturado!")
            .setContentText("Porta: ${port ?: "N/A"} | Código: ${code ?: "N/A"}. Toque para abrir o CoreExec.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
