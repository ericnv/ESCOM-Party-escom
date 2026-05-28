package com.escom.party.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

/**
 * Gestor de notificaciones del juego.
 * Crea notificaciones persistentes cuando Bluetooth está activo.
 */
object NotificationManager {

    private const val CHANNEL_ID = "escom_party_channel"
    private const val PERSISTENT_NOTIFICATION_ID = 1001

    /**
     * Crea el canal de notificación (requerido para Android 8+).
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ESCOM Party",
                android.app.NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notificaciones del juego"
                enableVibration(false)
                setShowBadge(false)
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) 
                as? android.app.NotificationManager
            notificationManager?.createNotificationChannel(channel)
        }
    }

    /**
     * Muestra una notificación persistente indicando que Bluetooth está activo.
     */
    fun showBluetoothActiveNotification(context: Context, playerCount: Int = 0) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as? android.app.NotificationManager ?: return

        val message = if (playerCount > 0) {
            "Bluetooth activo - $playerCount jugador${if (playerCount > 1) "es" else ""} conectado${if (playerCount > 1) "s" else ""}"
        } else {
            "Bluetooth activo - esperando conexiones"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("ESCOM Party")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)  // Persistente
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        notificationManager.notify(PERSISTENT_NOTIFICATION_ID, notification)
    }

    /**
     * Cancela la notificación persistente.
     */
    fun cancelBluetoothNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as? android.app.NotificationManager
        notificationManager?.cancel(PERSISTENT_NOTIFICATION_ID)
    }
}
