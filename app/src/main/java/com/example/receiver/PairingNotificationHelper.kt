package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.example.MainActivity
import com.example.R

/**
 * Utilitário para exibir notificação interativa com campo de texto.
 * Permite ao usuário digitar o código de pareamento do Wi-Fi diretamente pela barra de notificações,
 * evitando que a tela de configurações feche o pop-up por minimização!
 */
object PairingNotificationHelper {

    fun showPairingNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Cria o canal de notificação para Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                PairingNotificationReceiver.CHANNEL_ID,
                "Pareamento Wi-Fi ADB (CoreExec)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Permite inserir o código de pareamento sem fechar as Configurações do Desenvolvedor"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // PendingIntent para o RemoteInput (Digitar Código)
        val replyIntent = Intent(context, PairingNotificationReceiver::class.java).apply {
            action = PairingNotificationReceiver.ACTION_PAIRING_INPUT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            101,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        )

        val remoteInput = RemoteInput.Builder(PairingNotificationReceiver.KEY_PAIRING_TEXT)
            .setLabel("Digite: Porta Código (ex: 37123 123456)")
            .build()

        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            "Digitar Porta e Código",
            replyPendingIntent
        ).addRemoteInput(remoteInput).build()

        // PendingIntent para Fechar
        val dismissIntent = Intent(context, PairingNotificationReceiver::class.java).apply {
            action = PairingNotificationReceiver.ACTION_DISMISS
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            102,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            "Fechar",
            dismissPendingIntent
        ).build()

        // Toque na notificação abre o app
        val contentIntent = PendingIntent.getActivity(
            context,
            103,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PairingNotificationReceiver.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("🔑 Pareamento Wi-Fi Ativo (Sem Minimizar)")
            .setContentText("Puxe a barra de notificações e toque em 'Digitar Porta e Código' para não perder o pop-up.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "Abra as Configurações > Opções do Desenvolvedor > Depuração Wi-Fi > 'Parear com código'.\n" +
                "Enquanto o pop-up estiver na tela, puxe esta notificação e toque em 'Digitar Porta e Código' abaixo!"
            ))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(contentIntent)
            .addAction(replyAction)
            .addAction(dismissAction)
            .build()

        notificationManager.notify(PairingNotificationReceiver.NOTIFICATION_ID, notification)
    }

    fun dismissPairingNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(PairingNotificationReceiver.NOTIFICATION_ID)
    }
}
