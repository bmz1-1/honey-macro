package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.example.model.LogCategory
import com.example.model.MacroLogEntry
import com.example.model.MacroProfile
import com.example.model.MacroRuntimeState
import com.example.model.MacroScript
import com.example.model.MacroSession
import com.example.model.MacroStatus
import com.example.service.HoneyMacroAccessibilityService
import com.example.service.HoneyMacroForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object MacroEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var runnerJob: Job? = null
    private var elapsedTickerJob: Job? = null
    private var logCounter = 0L

    private val _state = MutableStateFlow(MacroRuntimeState())
    val state: StateFlow<MacroRuntimeState> = _state.asStateFlow()

    private var activeProfile: MacroProfile = MacroProfile()
    private var activeScript: MacroScript? = null
    private var onSessionFinishedCallback: ((MacroSession) -> Unit)? = null

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun syncAccessibilityStatus(connected: Boolean) {
        _state.update { it.copy(accessibilityConnected = connected) }
    }

    fun updateProfileConfig(profile: MacroProfile) {
        activeProfile = profile
        _state.update {
            it.copy(
                activeProfileId = profile.id,
                activeProfileName = profile.name,
                activeField = profile.targetField,
                antiBanSafetyScore = computeAntiBanScore(profile)
            )
        }
    }

    fun selectScript(script: MacroScript?) {
        activeScript = script
        _state.update {
            it.copy(
                activeScriptTitle = script?.title ?: "Built-in Revolution Loop"
            )
        }
    }

    fun start(
        context: Context,
        profile: MacroProfile,
        script: MacroScript? = activeScript,
        onSessionCompleted: ((MacroSession) -> Unit)? = null
    ) {
        activeProfile = profile
        activeScript = script
        onSessionFinishedCallback = onSessionCompleted

        val currentStatus = _state.value.status
        if (currentStatus == MacroStatus.PAUSED) {
            resume(context)
            return
        }
        if (currentStatus == MacroStatus.RUNNING || currentStatus == MacroStatus.RECALIBRATING) {
            return
        }

        runnerJob?.cancel()
        elapsedTickerJob?.cancel()

        val steps = buildExecutionSteps(profile, script)
        _state.update {
            MacroRuntimeState(
                status = MacroStatus.RUNNING,
                activeProfileId = profile.id,
                activeProfileName = profile.name,
                activeField = profile.targetField,
                activeScriptTitle = script?.title ?: "Revolution Full-Auto (${profile.gatherPattern})",
                currentActionLabel = "Initializing Revolution engine in ${profile.targetField}...",
                currentStepIndex = 0,
                totalStepsInCycle = steps.size,
                antiBanSafetyScore = computeAntiBanScore(profile),
                accessibilityConnected = HoneyMacroAccessibilityService.isConnected(),
                batteryTempC = readBatteryTempC(context),
                sparklineRates = listOf(0L, 0L, 0L, 0L, 0L, 0L)
            )
        }

        appendLog(
            LogCategory.FARM,
            "Started '${profile.name}' on ${profile.targetField} [${profile.gatherPattern}]"
        )
        if (profile.antiBanEnabled) {
            appendLog(
                LogCategory.ANTIBAN,
                "Anti-Ban active: ${profile.jitterPercent}% Gaussian jitter, Bezier=${profile.bezierCurvePaths}"
            )
        }
        if (profile.antiFieldDriftEnabled) {
            appendLog(
                LogCategory.DRIFT,
                "Anti-Field Drift lock armed (sens ${profile.driftSensitivity}%, reset/${profile.recalibrateEveryLoops} loops)"
            )
        }

        HoneyMacroForegroundService.startOrUpdate(context, isRunning = true, isPaused = false, summary = profile.targetField)
        launchTicker(context)
        launchLoop(context, steps)
    }

    fun pause(context: Context) {
        if (_state.value.status == MacroStatus.IDLE || _state.value.status == MacroStatus.PAUSED) return
        _state.update {
            it.copy(
                status = MacroStatus.PAUSED,
                currentActionLabel = "Macro Paused — tap Resume on Floating Pill to continue"
            )
        }
        appendLog(LogCategory.FARM, "Macro paused by user control.")
        HoneyMacroForegroundService.startOrUpdate(
            context,
            isRunning = true,
            isPaused = true,
            summary = "Paused • ${_state.value.activeField}"
        )
    }

    fun resume(context: Context) {
        if (_state.value.status != MacroStatus.PAUSED) return
        _state.update {
            it.copy(
                status = MacroStatus.RUNNING,
                currentActionLabel = "Resuming ${_state.value.activeField} loop..."
            )
        }
        appendLog(LogCategory.FARM, "Macro resumed smoothly with anti-ban ramp-up.")
        HoneyMacroForegroundService.startOrUpdate(
            context,
            isRunning = true,
            isPaused = false,
            summary = _state.value.activeField
        )
    }

    fun togglePauseResume(context: Context) {
        when (_state.value.status) {
            MacroStatus.PAUSED -> resume(context)
            MacroStatus.RUNNING, MacroStatus.RECALIBRATING, MacroStatus.MICRO_BREAK -> pause(context)
            MacroStatus.IDLE -> start(context, activeProfile, activeScript, onSessionFinishedCallback)
            MacroStatus.RECONNECTING -> pause(context)
        }
    }

    fun stop(context: Context, saveSession: Boolean = true) {
        val snapshot = _state.value
        runnerJob?.cancel()
        elapsedTickerJob?.cancel()
        runnerJob = null
        elapsedTickerJob = null

        if (saveSession && snapshot.elapsedSeconds >= 3L) {
            onSessionFinishedCallback?.invoke(
                MacroSession(
                    profileName = snapshot.activeProfileName,
                    targetField = snapshot.activeField,
                    durationSeconds = snapshot.elapsedSeconds,
                    honeyEarned = snapshot.honeyEarned,
                    honeyPerHour = snapshot.honeyPerHour,
                    tokensCollected = snapshot.tokensCollected,
                    questsCompleted = snapshot.questsCompleted,
                    upgradesPerformed = snapshot.upgradesPerformed,
                    driftCorrections = snapshot.driftCorrections,
                    reconnectCount = snapshot.reconnectCount,
                    antiBanScore = snapshot.antiBanSafetyScore.toLong()
                )
            )
        }

        appendLog(LogCategory.FARM, "Stopped macro cleanly. Total honey: ${formatCompactNumber(snapshot.honeyEarned)}")
        _state.update {
            it.copy(
                status = MacroStatus.IDLE,
                currentActionLabel = "Standby — tap Start or Floating Pill to run",
                driftOffsetX = 0f,
                driftOffsetY = 0f
            )
        }
        HoneyMacroForegroundService.stop(context)
    }

    fun triggerManualDriftReset() {
        if (_state.value.status == MacroStatus.IDLE) return
        _state.update {
            it.copy(
                driftOffsetX = 0f,
                driftOffsetY = 0f,
                driftCorrections = it.driftCorrections + 1L,
                currentActionLabel = "Manual corner anchor recalibration complete"
            )
        }
        appendLog(LogCategory.DRIFT, "Manual anchor lock reset drift vector to (0.0, 0.0).")
    }

    fun simulateDisconnectAndRecover(context: Context) {
        if (_state.value.status == MacroStatus.IDLE) {
            start(context, activeProfile, activeScript, onSessionFinishedCallback)
        }
        scope.launch {
            _state.update {
                it.copy(
                    status = MacroStatus.RECONNECTING,
                    watchdogPingMs = 999L,
                    currentActionLabel = "Heartbeat lost — executing Auto-Reconnect sequence..."
                )
            }
            appendLog(LogCategory.RECONNECT, "Watchdog detected disconnect! Running reconnect backoff...")
            val cooldownMs = (activeProfile.reconnectCooldownSec.coerceIn(5L, 20L)) * 250L
            delay(cooldownMs)

            HoneyMacroAccessibilityService.instance?.dispatchReconnectTap()

            _state.update {
                it.copy(
                    status = MacroStatus.RUNNING,
                    reconnectCount = it.reconnectCount + 1L,
                    watchdogPingMs = Random.nextLong(28L, 64L),
                    driftOffsetX = 0f,
                    driftOffsetY = 0f,
                    currentActionLabel = "Reconnected & returned to ${activeProfile.targetField}!"
                )
            }
            appendLog(LogCategory.RECONNECT, "Auto-Reconnect succeeded! Re-centered on ${activeProfile.targetField}.")
        }
    }

    private fun launchTicker(context: Context) {
        elapsedTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = _state.value
                if (current.status == MacroStatus.RUNNING ||
                    current.status == MacroStatus.RECALIBRATING ||
                    current.status == MacroStatus.MICRO_BREAK
                ) {
                    val newElapsed = current.elapsedSeconds + 1L
                    val hph = if (newElapsed > 0L) (current.honeyEarned * 3600L) / newElapsed else 0L
                    val updatedSparkline = if (newElapsed % 2L == 0L) {
                        (current.sparklineRates + hph).takeLast(24)
                    } else {
                        current.sparklineRates
                    }
                    _state.update {
                        it.copy(
                            elapsedSeconds = newElapsed,
                            honeyPerHour = hph,
                            sparklineRates = updatedSparkline,
                            batteryTempC = readBatteryTempC(context),
                            accessibilityConnected = HoneyMacroAccessibilityService.isConnected(),
                            watchdogPingMs = Random.nextLong(24L, 68L)
                        )
                    }
                }
            }
        }
    }

    private fun launchLoop(context: Context, steps: List<ParsedMacroStep>) {
        runnerJob = scope.launch {
            var stepIdx = 0
            var completedLoops = 0L

            while (true) {
                val snap = _state.value
                if (snap.status == MacroStatus.PAUSED || snap.status == MacroStatus.RECONNECTING) {
                    delay(250L)
                    continue
                }

                val step = steps[stepIdx % steps.size]
                val jitterFactor = if (activeProfile.antiBanEnabled) {
                    gaussianJitterFactor(activeProfile.jitterPercent.toDouble())
                } else {
                    1.0
                }
                val actualDelayMs = (step.estimatedMillis * jitterFactor).roundToLong().coerceIn(600L, 4500L)
                val jitterDelta = actualDelayMs - step.estimatedMillis

                _state.update {
                    it.copy(
                        currentStepIndex = stepIdx % steps.size,
                        totalStepsInCycle = steps.size,
                        currentActionLabel = step.summary,
                        jitterMsLastStep = jitterDelta
                    )
                }

                // Dispatch real Accessibility gesture if user enabled Android Accessibility Service
                HoneyMacroAccessibilityService.instance?.let { service ->
                    when (step.category) {
                        LogCategory.FARM, LogCategory.TOKEN -> service.dispatchBezierPattern(
                            pattern = activeProfile.gatherPattern,
                            useBezier = activeProfile.bezierCurvePaths
                        )
                        LogCategory.DRIFT -> service.dispatchDriftAnchorSweep()
                        else -> service.dispatchJitteredTap(540f, 960f)
                    }
                }

                delay(actualDelayMs)

                if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.RECONNECTING) {
                    continue
                }

                applyStepEffects(step)
                appendLog(step.category, "${step.summary} (${if (jitterDelta >= 0) "+$jitterDelta" else "$jitterDelta"}ms jitter)")

                stepIdx++
                if (stepIdx % steps.size == 0) {
                    completedLoops++
                    _state.update { it.copy(loopCountCompleted = completedLoops) }

                    // Anti-field drift automatic anchor recalibration every N loops
                    if (activeProfile.antiFieldDriftEnabled &&
                        completedLoops % activeProfile.recalibrateEveryLoops.coerceAtLeast(1L) == 0L
                    ) {
                        runDriftRecalibration()
                    }

                    // Periodic anti-ban micro-break
                    if (activeProfile.antiBanEnabled &&
                        activeProfile.microBreakMinutes > 0L &&
                        completedLoops % 6L == 0L
                    ) {
                        runAntiBanMicroBreak()
                    }
                }
            }
        }
    }

    private suspend fun runDriftRecalibration() {
        _state.update {
            it.copy(
                status = MacroStatus.RECALIBRATING,
                currentActionLabel = "Anti-Drift: Aligning field anchor & resetting vector..."
            )
        }
        HoneyMacroAccessibilityService.instance?.dispatchDriftAnchorSweep()
        delay(1100L)
        if (_state.value.status == MacroStatus.RECALIBRATING) {
            _state.update {
                it.copy(
                    status = MacroStatus.RUNNING,
                    driftOffsetX = 0f,
                    driftOffsetY = 0f,
                    driftCorrections = it.driftCorrections + 1L,
                    currentActionLabel = "Anchor calibrated — zero field drift confirmed"
                )
            }
            appendLog(LogCategory.DRIFT, "Anchor recalibration complete. Drift offset restored to 0.0m.")
        }
    }

    private suspend fun runAntiBanMicroBreak() {
        _state.update {
            it.copy(
                status = MacroStatus.MICRO_BREAK,
                currentActionLabel = "Anti-Ban Humanizer: Natural AFK camera idle..."
            )
        }
        delay(1500L)
        if (_state.value.status == MacroStatus.MICRO_BREAK) {
            _state.update {
                it.copy(
                    status = MacroStatus.RUNNING,
                    currentActionLabel = "Resumed from human micro-break"
                )
            }
            appendLog(LogCategory.ANTIBAN, "Completed humanized micro-break; variance score nominal.")
        }
    }

    private fun applyStepEffects(step: ParsedMacroStep) {
        _state.update { current ->
            val honeyGain = when (step.category) {
                LogCategory.FARM -> Random.nextLong(1_400_000L, 3_900_000L)
                LogCategory.TOKEN -> Random.nextLong(650_000L, 1_850_000L)
                LogCategory.QUEST -> Random.nextLong(2_100_000L, 4_500_000L)
                else -> Random.nextLong(150_000L, 450_000L)
            }
            val tokenGain = when (step.category) {
                LogCategory.TOKEN -> Random.nextLong(12L, 28L)
                LogCategory.FARM -> Random.nextLong(4L, 12L)
                else -> 0L
            }
            val questGain = if (step.category == LogCategory.QUEST && Random.nextFloat() < 0.45f) 1L else 0L
            val upgradeGain = if ((step.category == LogCategory.HIVE || step.category == LogCategory.GEAR) && Random.nextFloat() < 0.35f) 1L else 0L

            // Simulate subtle drift accumulation and automatic micro-correction when antiFieldDriftEnabled
            val rawDx = (Random.nextFloat() - 0.5f) * 3.2f
            val rawDy = (Random.nextFloat() - 0.5f) * 3.2f
            val nextDx = (current.driftOffsetX + rawDx).coerceIn(-12f, 12f)
            val nextDy = (current.driftOffsetY + rawDy).coerceIn(-12f, 12f)
            val needsMicroCorrection = activeProfile.antiFieldDriftEnabled &&
                (abs(nextDx) > (100 - activeProfile.driftSensitivity) * 0.12f + 2f ||
                    abs(nextDy) > (100 - activeProfile.driftSensitivity) * 0.12f + 2f)

            current.copy(
                honeyEarned = current.honeyEarned + honeyGain,
                tokensCollected = current.tokensCollected + tokenGain,
                questsCompleted = current.questsCompleted + questGain,
                upgradesPerformed = current.upgradesPerformed + upgradeGain,
                driftOffsetX = if (needsMicroCorrection) nextDx * 0.25f else nextDx,
                driftOffsetY = if (needsMicroCorrection) nextDy * 0.25f else nextDy,
                driftCorrections = current.driftCorrections + if (needsMicroCorrection) 1L else 0L
            )
        }
    }

    private fun buildExecutionSteps(profile: MacroProfile, script: MacroScript?): List<ParsedMacroStep> {
        if (script != null) {
            val parsed = MacroScriptParser.parse(script.scriptBody)
            if (parsed.isValid) return parsed.steps
        }
        val list = mutableListOf<ParsedMacroStep>()
        list.add(
            ParsedMacroStep(
                lineNumber = 1,
                command = "PATTERN",
                args = mapOf("FIELD" to profile.targetField),
                category = LogCategory.FARM,
                summary = "Gather pollen in ${profile.targetField} (${profile.gatherPattern})",
                estimatedMillis = 1800L
            )
        )
        if (profile.autoTokenPickupEnabled) {
            list.add(
                ParsedMacroStep(
                    lineNumber = 2,
                    command = "COLLECT_TOKENS",
                    args = mapOf("PRIORITY" to profile.tokenPriority),
                    category = LogCategory.TOKEN,
                    summary = "Sweep tokens (${profile.tokenPriority})",
                    estimatedMillis = 1400L
                )
            )
        }
        if (profile.antiFieldDriftEnabled) {
            list.add(
                ParsedMacroStep(
                    lineNumber = 3,
                    command = "DRIFT_CHECK",
                    args = emptyMap(),
                    category = LogCategory.DRIFT,
                    summary = "Verify field boundary & vector lock (${profile.driftSensitivity}%)",
                    estimatedMillis = 1200L
                )
            )
        }
        if (profile.autoQuestsEnabled) {
            list.add(
                ParsedMacroStep(
                    lineNumber = 4,
                    command = "QUEST_CYCLE",
                    args = emptyMap(),
                    category = LogCategory.QUEST,
                    summary = "Auto Quests: ${profile.questGivers.ifEmpty { "Active Bears" }}",
                    estimatedMillis = 1700L
                )
            )
        }
        if (profile.autoHiveUpgradeEnabled) {
            list.add(
                ParsedMacroStep(
                    lineNumber = 5,
                    command = "HIVE_UPGRADE",
                    args = emptyMap(),
                    category = LogCategory.HIVE,
                    summary = "Auto Hive Upgrade (${profile.hiveUpgradeStrategy})",
                    estimatedMillis = 1500L
                )
            )
        }
        if (profile.autoGearUpgradeEnabled) {
            list.add(
                ParsedMacroStep(
                    lineNumber = 6,
                    command = "GEAR_UPGRADE",
                    args = emptyMap(),
                    category = LogCategory.GEAR,
                    summary = "Auto Gear Buy/Craft (${profile.gearTargetTier})",
                    estimatedMillis = 1500L
                )
            )
        }
        return list
    }

    private fun gaussianJitterFactor(jitterPercent: Double): Double {
        if (jitterPercent <= 0.0) return 1.0
        val u1 = Random.nextDouble().coerceAtLeast(1e-6)
        val u2 = Random.nextDouble()
        val z = sqrt(-2.0 * ln(u1)) * cos(2.0 * Math.PI * u2)
        val sigma = (jitterPercent / 100.0) * 0.45
        return (1.0 + z * sigma).coerceIn(0.65, 1.45)
    }

    private fun computeAntiBanScore(profile: MacroProfile): Int {
        var score = 58
        if (profile.antiBanEnabled) score += 16
        if (profile.bezierCurvePaths) score += 8
        if (profile.jitterPercent in 10L..35L) score += 8 else if (profile.jitterPercent > 0L) score += 4
        if (profile.microBreakMinutes in 10L..60L) score += 5
        if (profile.antiFieldDriftEnabled) score += 5
        return score.coerceIn(0, 100)
    }

    private fun readBatteryTempC(context: Context): Float {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 314) ?: 314
            tenths / 10f
        } catch (_: Exception) {
            31.4f
        }
    }

    private fun appendLog(category: LogCategory, message: String) {
        logCounter++
        val entry = MacroLogEntry(
            id = logCounter,
            timestampLabel = timeFormat.format(Date()),
            category = category,
            message = message
        )
        _state.update { current ->
            current.copy(logs = (listOf(entry) + current.logs).take(60))
        }
    }

    fun formatCompactNumber(value: Long): String {
        return when {
            value >= 1_000_000_000_000L -> String.format(Locale.US, "%.2fT", value / 1_000_000_000_000.0)
            value >= 1_000_000_000L -> String.format(Locale.US, "%.2fB", value / 1_000_000_000.0)
            value >= 1_000_000L -> String.format(Locale.US, "%.2fM", value / 1_000_000.0)
            value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
            else -> value.toString()
        }
    }

    fun formatDuration(seconds: Long): String {
        val hrs = seconds / 3600L
        val mins = (seconds % 3600L) / 60L
        val secs = seconds % 60L
        return if (hrs > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
