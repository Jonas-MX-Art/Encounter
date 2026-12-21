package com.example.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

object NotificationHelper {
    const val CHANNEL_MESSAGES = "pulso_messages"
    const val CHANNEL_NEARBY = "pulso_nearby"
    const val CHANNEL_CALLS = "pulso_calls"
    const val CHANNEL_SECURITY = "pulso_security"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(CHANNEL_MESSAGES, "Encrypted Messages", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_NEARBY, "Nearby Activity", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_CALLS, "Video Room Invites", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_SECURITY, "Security & 2FA Alerts", NotificationManager.IMPORTANCE_HIGH),
        )
        mgr.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postLocalAlert(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        notificationId: Int = (System.currentTimeMillis() % 100000).toInt(),
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        return try {
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
