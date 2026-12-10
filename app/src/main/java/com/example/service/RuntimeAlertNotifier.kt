package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Posts concise device/runtime warnings only when notification permission is available.
 * Cooldowns prevent repeated alerts while a warning remains active.
 */
object RuntimeAlertNotifier {
    private const val CHANNEL_ID = "honey_macro_runtime_alerts"
    private val lastPostedAt = ConcurrentHashMap<String, Long>()

    fun show(context: Context, key: String, title: String, message: String): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false

        val now = System.currentTimeMillis()
        val previous = lastPostedAt[key] ?: 0L
        if (now - previous < 15 * 60 * 1000L) return false

        return try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Honey Macro alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "Important runtime and device warnings from Honey Macro."
                    }
                )
            }
            val openApp = PendingIntent.getActivity(
                context, key.hashCode(),
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(openApp)
                .build()
            manager.notify(key.hashCode(), notification)
            lastPostedAt[key] = now
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}
