package com.example.service

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.engine.MacroEngine
import com.example.model.MacroStatus

class HoneyMacroWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetId ->
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_PAUSE -> {
                MacroEngine.togglePauseResume(context.applicationContext)
                refreshAll(context)
            }
            ACTION_STOP -> {
                MacroEngine.stop(context.applicationContext)
                refreshAll(context)
            }
        }
    }

    companion object {
        private const val ACTION_TOGGLE_PAUSE = "com.example.action.WIDGET_TOGGLE_PAUSE"
        private const val ACTION_STOP = "com.example.action.WIDGET_STOP"

        fun refreshAll(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, HoneyMacroWidgetProvider::class.java))
                ids.forEach { id ->
                    updateSingleWidget(context, mgr, id)
                }
            } catch (_: Exception) {
            }
        }

        private fun updateSingleWidget(context: Context, mgr: AppWidgetManager, appWidgetId: Int) {
            val state = MacroEngine.state.value
            val views = RemoteViews(context.packageName, R.layout.widget_honey_macro)
            val statusStr = state.status.label.uppercase()
            val rateStr = MacroEngine.formatCompactNumber(state.honeyPerHour)
            val shortField = state.activeField.substringBefore(" ")
            views.setTextViewText(R.id.widget_title, "HONEY MACRO • $statusStr")
            views.setTextViewText(R.id.widget_metrics, "$rateStr/h • Bag ${state.bagFillPercent}% • $shortField")
            views.setTextViewText(
                R.id.widget_btn_pause,
                when (state.status) {
                    MacroStatus.PAUSED -> "Resume"
                    MacroStatus.IDLE -> "Start"
                    else -> "Pause"
                }
            )

            val launchIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            val toggleIntent = Intent(context, HoneyMacroWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_PAUSE
            }
            val togglePending = PendingIntent.getBroadcast(
                context,
                1,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_pause, togglePending)

            val stopIntent = Intent(context, HoneyMacroWidgetProvider::class.java).apply {
                action = ACTION_STOP
            }
            val stopPending = PendingIntent.getBroadcast(
                context,
                2,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_stop, stopPending)

            mgr.updateAppWidget(appWidgetId, views)
        }
    }
}
