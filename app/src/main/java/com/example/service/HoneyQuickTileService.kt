package com.example.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.engine.MacroEngine
import com.example.model.MacroStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class HoneyQuickTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        syncTileUi()
        collectorJob?.cancel()
        collectorJob = scope.launch {
            MacroEngine.state.collect {
                syncTileUi()
            }
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        collectorJob?.cancel()
        collectorJob = null
    }

    override fun onClick() {
        super.onClick()
        MacroEngine.togglePauseResume(this)
        syncTileUi()
    }

    override fun onDestroy() {
        super.onDestroy()
        collectorJob?.cancel()
        scope.cancel()
    }

    private fun syncTileUi() {
        val tile = qsTile ?: return
        val runtime = MacroEngine.state.value
        val active = runtime.status != MacroStatus.IDLE && runtime.status != MacroStatus.PAUSED
        tile.state = when (runtime.status) {
            MacroStatus.IDLE -> Tile.STATE_INACTIVE
            MacroStatus.PAUSED -> Tile.STATE_INACTIVE
            else -> Tile.STATE_ACTIVE
        }
        tile.label = if (active) "Macro On" else if (runtime.status == MacroStatus.PAUSED) "Paused" else "Honey Macro"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "${runtime.activeField} • ${runtime.bagFillPercent}%"
        }
        tile.updateTile()
    }
}
