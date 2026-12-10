package com.example.engine

import com.example.model.MacroRuntimeState
import com.example.model.MacroSession

enum class FindingSeverity { INFO, WARNING, CRITICAL }

data class HealthFinding(
    val code: String,
    val title: String,
    val detail: String,
    val severity: FindingSeverity
)

data class FieldPerformance(
    val field: String,
    val runs: Int,
    val averageHoneyPerHour: Long,
    val bestHoneyPerHour: Long
)

object MacroQualityAnalyzer {
    fun inspect(state: MacroRuntimeState): List<HealthFinding> = buildList {
        if (state.thermalPaused) {
            add(HealthFinding("thermal", "Thermal protection active", "The macro is paused by its temperature guard. Let the device cool before resuming.", FindingSeverity.CRITICAL))
        }
        if (state.batteryPercent <= 15 && !state.batteryCharging) {
            add(HealthFinding("battery", "Battery is low", "Connect power or stop the session before the device shuts down.", FindingSeverity.WARNING))
        }
        if (state.status.name != "IDLE" && !state.accessibilityConnected) {
            add(HealthFinding("accessibility", "Accessibility disconnected", "Input controls may not be available. Reconnect the approved Android accessibility service.", FindingSeverity.CRITICAL))
        }
        if (state.status.name != "IDLE" && !state.visionProjectionActive) {
            add(HealthFinding("vision", "Screen vision unavailable", "Screen-based checks cannot run until the screen capture permission is active.", FindingSeverity.WARNING))
        }
        if (state.stuckSeconds >= 20) {
            add(HealthFinding("movement", "Movement may be stalled", "Pause the run, check the game view and recalibrate before continuing.", FindingSeverity.WARNING))
        }
        if (state.bagFillPercent >= 90) {
            add(HealthFinding("backpack", "Backpack nearly full", "Check the conversion threshold and return-to-hive route.", FindingSeverity.WARNING))
        }
        if (isEmpty()) {
            add(HealthFinding("healthy", "No current issues detected", "The available runtime checks look healthy. Keep monitoring during the session.", FindingSeverity.INFO))
        }
    }

    fun fieldPerformance(sessions: List<MacroSession>): List<FieldPerformance> =
        sessions.asSequence()
            .filter { it.durationSeconds > 0L && it.targetField.isNotBlank() }
            .groupBy { it.targetField.trim() }
            .map { (field, runs) ->
                FieldPerformance(
                    field = field,
                    runs = runs.size,
                    averageHoneyPerHour = runs.map { it.honeyPerHour }.average().toLong(),
                    bestHoneyPerHour = runs.maxOf { it.honeyPerHour }
                )
            }
            .sortedWith(compareByDescending<FieldPerformance> { it.averageHoneyPerHour }.thenBy { it.field })
}
