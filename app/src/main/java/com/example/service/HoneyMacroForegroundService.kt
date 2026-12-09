package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.engine.MacroEngine

class HoneyMacroForegroundService : Service() {

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE_RESUME -> {
                MacroEngine.togglePauseResume(this)
                return START_STICKY
            }
            ACTION_STOP -> {
                MacroEngine.stop(this, saveSession = true)
                HoneyMacroAccessibilityService.instance?.stopAccessibilityVisionLoop()
                HoneyVisionProjectionService.stop(this)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val isPaused = intent?.getBooleanExtra(EXTRA_PAUSED, false) ?: false
        val summary = intent?.getStringExtra(EXTRA_SUMMARY) ?: "Pine Tree Forest"
        val notification = buildNotification(isPaused, summary)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Throwable) {
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(isPaused: Boolean, summary: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val pauseResumeIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, HoneyMacroForegroundService::class.java).apply {
                action = ACTION_PAUSE_RESUME
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, HoneyMacroForegroundService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val visionActive = HoneyMacroAccessibilityService.instance?.isAccessibilityVisionRunning() == true
        val toggleLabel = if (isPaused) getString(R.string.floating_pill_resume) else getString(R.string.floating_pill_pause)
        val title = when {
            isPaused && visionActive -> "Honey Macro • Paused (OCR Watching)"
            isPaused -> "Honey Macro • Paused"
            visionActive -> "Honey Macro • Active + Screen OCR"
            else -> "Honey Macro • Farming Active"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(summary)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, toggleLabel, pauseResumeIntent)
            .addAction(0, getString(R.string.floating_pill_stop), stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "honey_macro_engine_channel"
        private const val NOTIFICATION_ID = 4201
        private const val ACTION_PAUSE_RESUME = "com.example.action.PAUSE_RESUME"
        private const val ACTION_STOP = "com.example.action.STOP"
        private const val EXTRA_PAUSED = "extra_paused"
        private const val EXTRA_SUMMARY = "extra_summary"

        fun startOrUpdate(context: Context, isRunning: Boolean, isPaused: Boolean, summary: String) {
            if (!isRunning) {
                stop(context)
                return
            }
            val intent = Intent(context, HoneyMacroForegroundService::class.java).apply {
                putExtra(EXTRA_PAUSED, isPaused)
                putExtra(EXTRA_SUMMARY, summary)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Safe fallback when background launch restrictions apply
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, HoneyMacroForegroundService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
