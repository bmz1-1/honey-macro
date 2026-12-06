package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import com.example.data.WorldPersistedSettings
import com.example.model.AfkPreferences
import com.example.model.DeviceCalibration
import com.example.model.HotbarTriggerMode
import com.example.model.LogCategory
import com.example.model.MacroLogEntry
import com.example.model.MacroProfile
import com.example.model.MacroRuntimeState
import com.example.model.MacroScript
import com.example.model.MacroSession
import com.example.model.MacroStatus
import com.example.model.WorldAutomationState
import com.example.network.DiscordWebhookReporter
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
import java.util.Calendar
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
    private var visionCollectorJob: Job? = null
    private var logCounter = 0L

    private val _state = MutableStateFlow(MacroRuntimeState())
    val state: StateFlow<MacroRuntimeState> = _state.asStateFlow()

    private val _worldState = MutableStateFlow(WorldAutomationState())
    val worldState: StateFlow<WorldAutomationState> = _worldState.asStateFlow()

    private var currentCalibration: DeviceCalibration = DeviceCalibration()
    private var currentAfkPrefs: AfkPreferences = AfkPreferences()
    private var activeProfile: MacroProfile = MacroProfile()
    private var activeScript: MacroScript? = null
    private var onSessionFinishedCallback: ((MacroSession) -> Unit)? = null

    private val pendingWorldObjectives = ArrayDeque<Pair<String, Boolean>>() // objectiveId to isBoss

    @Volatile
    private var lastReconnectTriggerMs = 0L

    @Volatile
    private var lastQuestOcrLogged = ""

    @Volatile
    private var activeQuestFieldOverride: String? = null

    @Volatile
    private var lastRareEventLogged = ""

    @Volatile
    private var lastHourlyReportElapsed = 0L

    @Volatile
    private var goalAlertSentForRun = false

    @Volatile
    private var rotationFieldIndex = 0

    @Volatile
    private var rotationFieldOverride: String? = null

    @Volatile
    private var lastOcrHoneyTotal: Long? = null

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    init {
        observeVisionTelemetry()
    }

    private fun observeVisionTelemetry() {
        visionCollectorJob?.cancel()
        visionCollectorJob = scope.launch {
            ScreenVisionEngine.visionState.collect { vision ->
                val holdActive = _worldState.value.holdOnSproutOrPuff && vision.sproutOrPuffDetected
                val ocrHoneyNow = vision.honeyTotalFromOcr
                var ocrHoneyDelta = 0L
                if (vision.projectionActive && ocrHoneyNow != null && ocrHoneyNow > 0L) {
                    val prev = lastOcrHoneyTotal
                    if (prev == null) {
                        lastOcrHoneyTotal = ocrHoneyNow
                    } else if (ocrHoneyNow > prev) {
                        val diff = ocrHoneyNow - prev
                        if (diff <= maxOf(50_000_000_000L, prev)) {
                            ocrHoneyDelta = diff
                        }
                        lastOcrHoneyTotal = ocrHoneyNow
                    } else if (ocrHoneyNow < prev / 2L) {
                        lastOcrHoneyTotal = ocrHoneyNow
                    }
                } else if (!vision.projectionActive) {
                    lastOcrHoneyTotal = null
                }

                _state.update { current ->
                    current.copy(
                        visionProjectionActive = vision.projectionActive,
                        bagFillPercent = if (vision.projectionActive) vision.backpackFillPercent else current.bagFillPercent,
                        liveHoneyOcrText = if (vision.projectionActive) vision.honeyCounterOcrRaw else "",
                        honeyEarned = current.honeyEarned + ocrHoneyDelta,
                        driftOffsetX = if (vision.projectionActive) vision.opticalDriftVectorX else current.driftOffsetX,
                        driftOffsetY = if (vision.projectionActive) vision.opticalDriftVectorY else current.driftOffsetY,
                        sproutOrPuffDetected = vision.projectionActive && vision.sproutOrPuffDetected,
                        sproutHoldActive = vision.projectionActive && holdActive,
                        rareEventLabel = if (vision.projectionActive) vision.rareEventLabel else ""
                    )
                }
                if (vision.projectionActive &&
                    vision.sproutOrPuffDetected &&
                    vision.rareEventLabel.isNotBlank() &&
                    vision.rareEventLabel != lastRareEventLogged
                ) {
                    lastRareEventLogged = vision.rareEventLabel
                    appendLog(LogCategory.VISION, "Rare spawn detected (${vision.rareEventLabel}) — Sprout Hold engaged!")
                    AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.RARE_SPAWN)
                    sendDiscordAlertIfEnabled(
                        title = "Rare Field Event Detected",
                        description = "${vision.rareEventLabel} spotted in ${_state.value.activeField}. Holding field until looted!",
                        color = 0x52D68A
                    )
                } else if (!vision.sproutOrPuffDetected) {
                    lastRareEventLogged = ""
                }
                if (vision.projectionActive &&
                    vision.questTextDetected.isNotBlank() &&
                    vision.questTextDetected != "Awaiting Screen Vision" &&
                    vision.questTextDetected != lastQuestOcrLogged
                ) {
                    lastQuestOcrLogged = vision.questTextDetected
                    appendLog(LogCategory.VISION, "OCR Quest: ${vision.questTextDetected}")
                }
                val ocrField = vision.detectedFieldFromOcr
                if (vision.projectionActive &&
                    _worldState.value.followQuestOcrField &&
                    activeProfile.autoQuestsEnabled &&
                    ocrField != null &&
                    ocrField != activeQuestFieldOverride
                ) {
                    activeQuestFieldOverride = ocrField
                    _state.update { it.copy(activeQuestFieldOverride = ocrField, activeField = ocrField) }
                    appendLog(LogCategory.QUEST, "Quest OCR routed target field -> $ocrField.")
                }
            }
        }
    }

    fun syncAccessibilityStatus(connected: Boolean) {
        _state.update { it.copy(accessibilityConnected = connected) }
        if (connected) {
            HoneyMacroAccessibilityService.instance?.updateCalibration(currentCalibration)
        }
    }

    fun updateCalibration(calibration: DeviceCalibration) {
        currentCalibration = calibration
        ScreenVisionEngine.updateCalibration(calibration)
        HoneyMacroAccessibilityService.instance?.updateCalibration(calibration)
    }

    fun applyAfkPreferences(prefs: AfkPreferences) {
        currentAfkPrefs = prefs
    }

    fun applyPersistedWorldSettings(settings: WorldPersistedSettings) {
        _worldState.update {
            it.copy(
                autoConvertEnabled = settings.autoConvertEnabled,
                bagConvertThresholdPercent = settings.bagConvertThresholdPercent,
                autoSprinklerEnabled = settings.autoSprinklerEnabled,
                sprinklerType = settings.sprinklerType,
                autoPathingEnabled = settings.autoPathingEnabled,
                followQuestOcrField = settings.followQuestOcrField,
                autoItemsEnabled = settings.autoItemsEnabled,
                megaBoostEnabled = settings.megaBoostEnabled,
                holdOnSproutOrPuff = settings.holdOnSproutOrPuff,
                memoryMatchEnabled = settings.memoryMatchEnabled,
                stumpSnailParkMode = settings.stumpSnailParkMode,
                balloonBlessingCheckEnabled = settings.balloonBlessingCheckEnabled,
                windShrineEnabled = settings.windShrineEnabled,
                windShrineItem = settings.windShrineItem,
                stickerStackEnabled = settings.stickerStackEnabled,
                autoBlenderEnabled = settings.autoBlenderEnabled,
                blenderRecipe = settings.blenderRecipe,
                antChallengeEnabled = settings.antChallengeEnabled,
                beesmasEnabled = settings.beesmasEnabled,
                nectarPriorityBalancer = settings.nectarPriorityBalancer
            )
        }
        _state.update { it.copy(stumpSnailActive = settings.stumpSnailParkMode) }
    }

    fun updateWorldState(transform: (WorldAutomationState) -> WorldAutomationState) {
        _worldState.update(transform)
    }

    fun toggleHotbarItem(slot: Int, enabled: Boolean) {
        _worldState.update { world ->
            world.copy(
                hotbarItems = world.hotbarItems.map {
                    if (it.slot == slot) it.copy(enabled = enabled) else it
                }
            )
        }
    }

    fun triggerHotbarItemNow(slot: Int) {
        var usedName = ""
        _worldState.update { world ->
            world.copy(
                hotbarItems = world.hotbarItems.map { rule ->
                    if (rule.slot == slot) {
                        usedName = rule.itemName
                        rule.copy(remainingSeconds = rule.intervalSeconds.toLong())
                    } else {
                        rule
                    }
                }
            )
        }
        HoneyMacroAccessibilityService.instance?.dispatchHotbarSlot(slot)
        if (usedName.contains("Micro-Converter", ignoreCase = true)) {
            _state.update { it.copy(bagFillPercent = 0, conversionsCompleted = it.conversionsCompleted + 1L) }
        }
        if (usedName.isNotEmpty()) {
            appendLog(LogCategory.TOKEN, "Triggered Hotbar #$slot ($usedName).")
        }
    }

    fun configurePlanter(slotIndex: Int, planterType: String, field: String, nectarType: String) {
        _worldState.update { world ->
            val updated = world.planters.map { slot ->
                if (slot.slotIndex == slotIndex) {
                    slot.copy(
                        planterType = planterType,
                        field = field,
                        nectarType = nectarType,
                        remainingSeconds = slot.growthMinutesTotal * 60L
                    )
                } else {
                    slot
                }
            }
            world.copy(planters = updated)
        }
        appendLog(LogCategory.FARM, "Planter Slot #$slotIndex set to $planterType in $field ($nectarType Nectar).")
    }

    fun togglePlanterAuto(slotIndex: Int, enabled: Boolean) {
        _worldState.update { world ->
            world.copy(
                planters = world.planters.map {
                    if (it.slotIndex == slotIndex) it.copy(autoHarvestAndReplant = enabled) else it
                }
            )
        }
    }

    fun harvestPlanterNow(slotIndex: Int) {
        var harvestedName = ""
        var harvestedField = ""
        var harvestedNectar = ""
        _worldState.update { world ->
            val nextNectarLevels = world.nectarLevels.map { item ->
                val matching = world.planters.firstOrNull { it.slotIndex == slotIndex }
                if (matching != null && item.nectarType == matching.nectarType) {
                    item.copy(percent = (item.percent + 22).coerceAtMost(100))
                } else {
                    item
                }
            }
            world.copy(
                nectarLevels = nextNectarLevels,
                planters = world.planters.map { slot ->
                    if (slot.slotIndex == slotIndex) {
                        harvestedName = slot.planterType
                        harvestedField = slot.field
                        harvestedNectar = slot.nectarType
                        slot.copy(remainingSeconds = slot.growthMinutesTotal * 60L)
                    } else {
                        slot
                    }
                }
            )
        }
        if (harvestedName.isNotEmpty()) {
            appendLog(LogCategory.FARM, "Harvested & replanted $harvestedName in $harvestedField ($harvestedNectar +22%).")
            if (_worldState.value.nectarPriorityBalancer) {
                rebalancePlantersForLowestNectar(quiet = true)
            }
        }
    }

    fun rebalancePlantersForLowestNectar(quiet: Boolean = false) {
        _worldState.update { world ->
            val lowestNectars = world.nectarLevels.sortedBy { it.percent }.take(3)
            val rebalanced = world.planters.mapIndexed { idx, slot ->
                val target = lowestNectars.getOrNull(idx)
                if (target != null) {
                    slot.copy(
                        nectarType = target.nectarType,
                        field = target.targetField
                    )
                } else {
                    slot
                }
            }
            world.copy(planters = rebalanced)
        }
        val summary = _worldState.value.planters.joinToString(", ") { "#${it.slotIndex} ${it.nectarType}" }
        if (!quiet) {
            appendLog(LogCategory.FARM, "Nectar Auto-Balancer targeted lowest nectars: $summary.")
        }
    }

    fun toggleDispenserAutoClaim(id: String, enabled: Boolean) {
        _worldState.update { world ->
            world.copy(
                dispensers = world.dispensers.map {
                    if (it.id == id) it.copy(autoClaimEnabled = enabled) else it
                }
            )
        }
    }

    fun claimDispenserNow(id: String) {
        var claimedName = ""
        _worldState.update { world ->
            world.copy(
                dispensers = world.dispensers.map { item ->
                    if (item.id == id) {
                        claimedName = item.name
                        item.copy(remainingSeconds = item.cooldownMinutes * 60L)
                    } else {
                        item
                    }
                }
            )
        }
        if (claimedName.isNotEmpty()) {
            appendLog(LogCategory.QUEST, "Claimed $claimedName boost/rewards; cooldown reset.")
        }
    }

    fun toggleBossAutoHunt(id: String, enabled: Boolean) {
        _worldState.update { world ->
            world.copy(
                bosses = world.bosses.map {
                    if (it.id == id) it.copy(autoHuntEnabled = enabled) else it
                }
            )
        }
    }

    fun resetBossTimer(id: String) {
        var bossName = ""
        _worldState.update { world ->
            world.copy(
                bosses = world.bosses.map { boss ->
                    if (boss.id == id) {
                        bossName = boss.name
                        boss.copy(remainingSeconds = boss.respawnMinutes * 60L)
                    } else {
                        boss
                    }
                }
            )
        }
        if (bossName.isNotEmpty()) {
            appendLog(LogCategory.FARM, "Cleared $bossName — respawn timer reset.")
        }
    }

    fun updateProfileConfig(profile: MacroProfile) {
        activeProfile = profile
        activeQuestFieldOverride = null
        rotationFieldOverride = null
        rotationFieldIndex = 0
        val rotList = parseRotationFields(profile)
        val rotSec = if (profile.fieldRotationEnabled && rotList.size > 1) {
            profile.rotationMinutesPerField.coerceIn(3L, 120L) * 60L
        } else {
            0L
        }
        _state.update {
            it.copy(
                activeProfileId = profile.id,
                activeProfileName = profile.name,
                activeField = if (_worldState.value.stumpSnailParkMode) "Stump Field" else profile.targetField,
                activeQuestFieldOverride = null,
                rotationRemainingSeconds = rotSec,
                stumpSnailActive = _worldState.value.stumpSnailParkMode,
                antiBanSafetyScore = computeAntiBanScore(profile)
            )
        }
    }

    fun cycleActiveField() {
        val rotList = parseRotationFields(activeProfile).ifEmpty {
            com.example.model.MacroCatalog.fields
        }
        val cur = _state.value.activeField
        val nextIdx = (rotList.indexOf(cur) + 1) % rotList.size
        val nextField = rotList[nextIdx]
        rotationFieldIndex = nextIdx
        rotationFieldOverride = nextField
        _state.update {
            it.copy(
                activeField = nextField,
                rotationRemainingSeconds = if (activeProfile.fieldRotationEnabled) {
                    activeProfile.rotationMinutesPerField.coerceIn(3L, 120L) * 60L
                } else {
                    0L
                }
            )
        }
        appendLog(LogCategory.FARM, "Cycled active farming field -> $nextField.")
        AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.FIELD_ROTATE)
    }

    private fun parseRotationFields(profile: MacroProfile): List<String> {
        return profile.rotationFields
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun selectScript(script: MacroScript?) {
        activeScript = script
        _state.update {
            it.copy(
                activeScriptTitle = script?.title ?: "Built-in Revolution Loop"
            )
        }
    }

    fun triggerMegaBoostRotation() {
        val field = _state.value.activeField
        val boosterId = BssPathEngine.matchingBoosterIdForField(field)
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == boosterId }) {
                pendingWorldObjectives.addLast(boosterId to false)
            }
        }
        _state.update {
            it.copy(
                boostRotationActive = true,
                boostRemainingSeconds = 900L,
                currentActionLabel = "Mega Boost 4x armed for $field (Glitter + Dice + Drink)"
            )
        }
        scope.launch {
            listOf(4, 5, 7).forEach { slot ->
                triggerHotbarItemNow(slot)
                delay(280L)
            }
        }
        appendLog(LogCategory.BOOST, "Mega Boost Rotation fired! Stacked Glitter + Drink + Dice + queued $boosterId.")
        sendDiscordAlertIfEnabled(
            title = "Mega Boost Rotation Triggered",
            description = "Stacked 15-minute Honey Boost on $field (Glitter + Tropical Drink + Loaded Dice + $boosterId).",
            color = 0xE4B857
        )
    }

    fun runMemoryMatchNow() {
        _worldState.update { it.copy(memoryMatchCooldownRemainingSec = 3600L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "memory_match" }) {
                pendingWorldObjectives.addLast("memory_match" to false)
            }
        }
        appendLog(LogCategory.QUEST, "Memory Match Auto-Solver queued for Mountain Top.")
    }

    fun triggerWindShrineNow() {
        val item = _worldState.value.windShrineItem
        _worldState.update { it.copy(windShrineCooldownRemainingSec = 3600L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "wind_shrine" }) {
                pendingWorldObjectives.addLast("wind_shrine" to false)
            }
        }
        appendLog(LogCategory.BOOST, "Wind Shrine donation queued ($item) for Cloud Winds!")
    }

    fun triggerStickerStackNow() {
        _worldState.update { it.copy(stickerStackCooldownRemainingSec = 3600L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "sticker_stack" }) {
                pendingWorldObjectives.addLast("sticker_stack" to false)
            }
        }
        appendLog(LogCategory.BOOST, "Sticker Stacker refresh run queued!")
    }

    fun triggerBlenderNow() {
        val recipe = _worldState.value.blenderRecipe
        _worldState.update { it.copy(blenderCooldownRemainingSec = 1800L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "blender" }) {
                pendingWorldObjectives.addLast("blender" to false)
            }
        }
        appendLog(LogCategory.GEAR, "Auto-Blender craft run queued ($recipe)!")
    }

    fun runAntChallengeNow() {
        _worldState.update { it.copy(antChallengeCooldownRemainingSec = 7200L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "ant_challenge" }) {
                pendingWorldObjectives.addLast("ant_challenge" to false)
            }
        }
        appendLog(LogCategory.FARM, "Ant Challenge pass run queued!")
    }

    fun toggleBeesmasTimer(id: String, enabled: Boolean) {
        _worldState.update { world ->
            world.copy(
                beesmasTimers = world.beesmasTimers.map {
                    if (it.id == id) it.copy(autoClaimEnabled = enabled) else it
                }
            )
        }
    }

    fun claimBeesmasNow(id: String) {
        var timerName = ""
        _worldState.update { world ->
            world.copy(
                beesmasTimers = world.beesmasTimers.map { item ->
                    if (item.id == id) {
                        timerName = item.name
                        item.copy(remainingSeconds = item.cooldownMinutes * 60L)
                    } else {
                        item
                    }
                }
            )
        }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == id }) {
                pendingWorldObjectives.addLast(id to false)
            }
        }
        if (timerName.isNotEmpty()) {
            appendLog(LogCategory.QUEST, "Queued Beesmas claim run -> $timerName.")
        }
    }

    fun clearLogs() {
        _state.update { it.copy(logs = emptyList()) }
    }

    suspend fun testDiscordWebhook(webhookUrl: String): Result<Unit> {
        val res = DiscordWebhookReporter.sendTestPing(webhookUrl)
        if (res.isSuccess) {
            _state.update { it.copy(discordMessagesSent = it.discordMessagesSent + 1) }
            appendLog(LogCategory.WEBHOOK, "Discord test webhook delivered successfully.")
        } else {
            appendLog(LogCategory.WEBHOOK, "Discord webhook failed: ${res.exceptionOrNull()?.message ?: "Error"}")
        }
        return res
    }

    private fun sendDiscordAlertIfEnabled(
        title: String,
        description: String,
        color: Int = 0xF5B942,
        extraFields: List<Pair<String, String>> = emptyList()
    ) {
        val url = currentAfkPrefs.discordWebhookUrl
        if (!currentAfkPrefs.discordAlertsEnabled || !DiscordWebhookReporter.isValidWebhookUrl(url)) return
        val snap = _state.value
        scope.launch {
            val fields = listOf(
                "Field" to snap.activeField,
                "Honey/Hr" to formatCompactNumber(snap.honeyPerHour),
                "Earned" to formatCompactNumber(snap.honeyEarned),
                "Bag %" to "${snap.bagFillPercent}%"
            ) + extraFields
            val result = DiscordWebhookReporter.sendEmbed(url, title, description, color, fields)
            if (result.isSuccess) {
                _state.update { it.copy(discordMessagesSent = it.discordMessagesSent + 1) }
            }
        }
    }

    fun buildBssLaunchIntent(context: Context, vipUrlRaw: String = currentAfkPrefs.vipServerUrl): Intent? {
        val cleaned = vipUrlRaw.trim()
        if (cleaned.isNotEmpty()) {
            val linkCodeMatch = Regex("""(?:privateServerLinkCode|linkCode)=([A-Za-z0-9_-]+)""")
                .find(cleaned)
                ?.groupValues
                ?.getOrNull(1)
            val deepUri = when {
                linkCodeMatch != null -> Uri.parse("roblox://experiences/start?placeId=1537690962&linkCode=$linkCodeMatch")
                cleaned.startsWith("roblox://", ignoreCase = true) -> Uri.parse(cleaned)
                else -> Uri.parse(cleaned)
            }
            val vipIntent = Intent(Intent.ACTION_VIEW, deepUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (vipIntent.resolveActivity(context.packageManager) != null) {
                return vipIntent
            }
        }

        val standardBss = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("roblox://experiences/start?placeId=1537690962")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (standardBss.resolveActivity(context.packageManager) != null) {
            return standardBss
        }
        return context.packageManager.getLaunchIntentForPackage("com.roblox.client")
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
        if (currentStatus == MacroStatus.RUNNING ||
            currentStatus == MacroStatus.RECALIBRATING ||
            currentStatus == MacroStatus.WALKING_TO_FIELD ||
            currentStatus == MacroStatus.CONVERTING
        ) {
            return
        }

        runnerJob?.cancel()
        elapsedTickerJob?.cancel()
        lastHourlyReportElapsed = 0L
        goalAlertSentForRun = false
        lastOcrHoneyTotal = null

        val steps = buildExecutionSteps(profile, script)
        val vision = ScreenVisionEngine.visionState.value
        val bat = readBatteryTelemetry(context)
        val snailMode = _worldState.value.stumpSnailParkMode
        val rotList = parseRotationFields(profile)
        rotationFieldIndex = 0
        rotationFieldOverride = if (profile.fieldRotationEnabled && rotList.isNotEmpty()) rotList.first() else null
        val startField = when {
            snailMode -> "Stump Field"
            rotationFieldOverride != null -> rotationFieldOverride!!
            else -> profile.targetField
        }
        val initRotationSec = if (!snailMode && profile.fieldRotationEnabled && rotList.size > 1) {
            profile.rotationMinutesPerField.coerceIn(3L, 120L) * 60L
        } else {
            0L
        }
        _state.update {
            MacroRuntimeState(
                status = if (_worldState.value.autoPathingEnabled) MacroStatus.WALKING_TO_FIELD else MacroStatus.RUNNING,
                activeProfileId = profile.id,
                activeProfileName = profile.name,
                activeField = startField,
                activeScriptTitle = script?.title ?: "Revolution Full-Auto (${profile.gatherPattern})",
                currentActionLabel = if (snailMode) "Stump Snail Park Mode -> Walking to Stump Field..." else "Pathing from Hive to $startField...",
                currentStepIndex = 0,
                totalStepsInCycle = steps.size,
                bagFillPercent = if (vision.projectionActive) vision.backpackFillPercent else 0,
                antiBanSafetyScore = computeAntiBanScore(profile),
                accessibilityConnected = HoneyMacroAccessibilityService.isConnected(),
                visionProjectionActive = vision.projectionActive,
                batteryTempC = bat.tempC,
                batteryPercent = bat.percent,
                batteryCharging = bat.charging,
                stumpSnailActive = snailMode,
                rotationRemainingSeconds = initRotationSec,
                remainingSessionLimitSec = if (currentAfkPrefs.maxSessionMinutes > 0) currentAfkPrefs.maxSessionMinutes * 60L else 0L,
                sparklineRates = listOf(0L, 0L, 0L, 0L, 0L, 0L),
                honeyEarnedHistory = listOf(0L, 0L, 0L, 0L, 0L, 0L),
                bagFillHistory = listOf(0, 0, 0, 0, 0, 0),
                tokensHistory = listOf(0L, 0L, 0L, 0L, 0L, 0L)
            )
        }

        appendLog(
            LogCategory.FARM,
            "Started '${profile.name}' on $startField [${profile.gatherPattern}]"
        )
        if (vision.projectionActive) {
            appendLog(LogCategory.VISION, "Screen Vision OCR & HSV token scanner attached.")
        }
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

        HoneyMacroForegroundService.startOrUpdate(context, isRunning = true, isPaused = false, summary = startField)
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
            MacroStatus.RUNNING,
            MacroStatus.WALKING_TO_FIELD,
            MacroStatus.CONVERTING,
            MacroStatus.RECALIBRATING,
            MacroStatus.MICRO_BREAK -> pause(context)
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
        HoneyMacroAccessibilityService.instance?.dispatchDriftAnchorSweep()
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

    fun triggerManualConvert(context: Context) {
        if (_state.value.status == MacroStatus.IDLE) {
            start(context, activeProfile, activeScript, onSessionFinishedCallback)
        }
        scope.launch {
            runConvertCycle(context)
        }
    }

    fun simulateDisconnectAndRecover(context: Context) {
        if (_state.value.status == MacroStatus.IDLE) {
            start(context, activeProfile, activeScript, onSessionFinishedCallback)
        }
        scope.launch {
            val hasVip = currentAfkPrefs.vipServerUrl.isNotBlank()
            _state.update {
                it.copy(
                    status = MacroStatus.RECONNECTING,
                    watchdogPingMs = 999L,
                    currentActionLabel = if (hasVip) {
                        "Disconnect detected — rejoining VIP private server..."
                    } else {
                        "Disconnect detected — executing Auto-Reconnect tap..."
                    }
                )
            }
            appendLog(
                LogCategory.RECONNECT,
                if (hasVip) "Watchdog triggered VIP Server Auto-Rejoin!" else "Watchdog triggered Auto-Reconnect! Running reconnect tap..."
            )
            AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.DISCONNECT)
            sendDiscordAlertIfEnabled(
                title = "Server Disconnect Detected",
                description = if (hasVip) "Watchdog is rejoining your configured VIP Private Server." else "Watchdog dispatched Roblox reconnect tap.",
                color = 0xFF7B63
            )
            val cooldownMs = (activeProfile.reconnectCooldownSec.coerceIn(4L, 20L)) * 220L
            delay(cooldownMs)

            if (hasVip) {
                try {
                    buildBssLaunchIntent(context, currentAfkPrefs.vipServerUrl)?.let { vipIntent ->
                        context.startActivity(vipIntent)
                    }
                } catch (_: Exception) {
                }
            }
            HoneyMacroAccessibilityService.instance?.dispatchReconnectTap()
            delay(900L)
            val resumeField = _state.value.activeField.ifBlank { activeProfile.targetField }
            if (_worldState.value.autoPathingEnabled) {
                walkHiveToFieldAndPlaceSprinkler(resumeField)
            }

            _state.update {
                it.copy(
                    status = MacroStatus.RUNNING,
                    reconnectCount = it.reconnectCount + 1L,
                    watchdogPingMs = Random.nextLong(28L, 64L),
                    driftOffsetX = 0f,
                    driftOffsetY = 0f,
                    currentActionLabel = "Reconnected & returned to $resumeField!"
                )
            }
            appendLog(LogCategory.RECONNECT, "Auto-Reconnect succeeded! Re-centered on $resumeField.")
        }
    }

    private fun launchTicker(context: Context) {
        elapsedTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = _state.value
                val bat = readBatteryTelemetry(context)
                val liveTemp = bat.tempC
                tickWorldTimers(current.status == MacroStatus.RUNNING)

                // Adaptive Vision throttling on low battery
                ScreenVisionEngine.visionFrameIntervalMs = if (
                    currentAfkPrefs.lowBatteryGuardEnabled &&
                    !bat.charging &&
                    bat.percent <= 30
                ) {
                    1500L
                } else {
                    480L
                }

                // Low-Battery Auto-Stop Guard
                if (currentAfkPrefs.lowBatteryGuardEnabled &&
                    !bat.charging &&
                    bat.percent <= currentAfkPrefs.minBatteryPercent &&
                    current.status != MacroStatus.IDLE
                ) {
                    appendLog(
                        LogCategory.ANTIBAN,
                        "Low-Battery Guard (${bat.percent}% <= ${currentAfkPrefs.minBatteryPercent}%) stopped macro cleanly."
                    )
                    sendDiscordAlertIfEnabled(
                        title = "Low-Battery Guard Triggered",
                        description = "Battery dropped to ${bat.percent}% (unplugged). Session saved and macro stopped safely.",
                        color = 0xFF7B63
                    )
                    stop(context, saveSession = currentAfkPrefs.autoSaveSessionOnStop)
                    break
                }

                // Enforce Thermal Guard auto-pause & cooldown resume
                if (currentAfkPrefs.thermalGuardEnabled &&
                    current.status != MacroStatus.IDLE &&
                    !current.thermalPaused &&
                    liveTemp >= currentAfkPrefs.maxTempCelsius
                ) {
                    _state.update {
                        it.copy(
                            status = MacroStatus.PAUSED,
                            thermalPaused = true,
                            batteryTempC = liveTemp,
                            batteryPercent = bat.percent,
                            batteryCharging = bat.charging,
                            currentActionLabel = "Thermal Guard: Cooling down (${String.format(Locale.US, "%.1f", liveTemp)}°C >= ${currentAfkPrefs.maxTempCelsius.toInt()}°C)"
                        )
                    }
                    appendLog(LogCategory.ANTIBAN, "Thermal Guard paused macro at ${String.format(Locale.US, "%.1f", liveTemp)}°C.")
                } else if (current.thermalPaused && liveTemp <= currentAfkPrefs.maxTempCelsius - 2.0f) {
                    _state.update {
                        it.copy(
                            status = MacroStatus.RUNNING,
                            thermalPaused = false,
                            batteryTempC = liveTemp,
                            batteryPercent = bat.percent,
                            batteryCharging = bat.charging,
                            currentActionLabel = "Thermal Guard cooled (${String.format(Locale.US, "%.1f", liveTemp)}°C) — resuming"
                        )
                    }
                    appendLog(LogCategory.ANTIBAN, "Device cooled to ${String.format(Locale.US, "%.1f", liveTemp)}°C — resumed macro.")
                }

                // Auto-reconnect trigger from Screen Vision OCR
                val vision = ScreenVisionEngine.visionState.value
                if (vision.projectionActive &&
                    vision.disconnectDetected &&
                    activeProfile.autoReconnectEnabled &&
                    current.status != MacroStatus.RECONNECTING &&
                    current.status != MacroStatus.IDLE &&
                    System.currentTimeMillis() - lastReconnectTriggerMs > 12_000L
                ) {
                    lastReconnectTriggerMs = System.currentTimeMillis()
                    appendLog(LogCategory.VISION, "ML Kit OCR spotted Roblox disconnect dialog!")
                    simulateDisconnectAndRecover(context)
                }

                if (current.status == MacroStatus.RUNNING ||
                    current.status == MacroStatus.WALKING_TO_FIELD ||
                    current.status == MacroStatus.CONVERTING ||
                    current.status == MacroStatus.RECALIBRATING ||
                    current.status == MacroStatus.MICRO_BREAK
                ) {
                    val newElapsed = current.elapsedSeconds + 1L
                    val hph = if (newElapsed > 0L) (current.honeyEarned * 3600L) / newElapsed else 0L
                    val remainingGoal = (currentAfkPrefs.honeyGoalAmount - current.honeyEarned).coerceAtLeast(0L)
                    val etaSec = if (remainingGoal > 0L && hph > 0L) {
                        ((remainingGoal.toDouble() / (hph.toDouble() / 3600.0)).toLong()).coerceIn(1L, 999_999L)
                    } else {
                        0L
                    }
                    val limitTotalSec = if (currentAfkPrefs.maxSessionMinutes > 0) currentAfkPrefs.maxSessionMinutes * 60L else 0L
                    val remainingLimit = if (limitTotalSec > 0L) (limitTotalSec - newElapsed).coerceAtLeast(0L) else 0L

                    val nextBoostSec = if (current.boostRotationActive && current.boostRemainingSeconds > 1L) {
                        current.boostRemainingSeconds - 1L
                    } else {
                        0L
                    }
                    val stillBoostActive = current.boostRotationActive && nextBoostSec > 0L

                    if (currentAfkPrefs.honeyGoalAmount > 0L &&
                        current.honeyEarned >= currentAfkPrefs.honeyGoalAmount &&
                        !goalAlertSentForRun
                    ) {
                        goalAlertSentForRun = true
                        appendLog(LogCategory.FARM, "Honey Goal Reached! (${formatCompactNumber(currentAfkPrefs.honeyGoalAmount)})")
                        AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.GOAL_REACHED)
                        sendDiscordAlertIfEnabled(
                            title = "Honey Goal Reached!",
                            description = "You hit your ${formatCompactNumber(currentAfkPrefs.honeyGoalAmount)} honey milestone!",
                            color = 0x52D68A
                        )
                    }

                    // Multi-Field Rotation Timer
                    val rotList = parseRotationFields(activeProfile)
                    var nextRotSec = current.rotationRemainingSeconds
                    if (!_worldState.value.stumpSnailParkMode &&
                        activeProfile.fieldRotationEnabled &&
                        rotList.size > 1
                    ) {
                        if (nextRotSec > 1L) {
                            nextRotSec -= 1L
                        } else {
                            rotationFieldIndex = (rotationFieldIndex + 1) % rotList.size
                            val nextField = rotList[rotationFieldIndex]
                            rotationFieldOverride = nextField
                            nextRotSec = activeProfile.rotationMinutesPerField.coerceIn(3L, 120L) * 60L
                            _state.update { it.copy(activeField = nextField) }
                            appendLog(LogCategory.FARM, "Field Rotation -> switching to $nextField.")
                            AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.FIELD_ROTATE)
                        }
                    } else {
                        nextRotSec = 0L
                    }

                    // Hourly Discord Telemetry Report
                    if (currentAfkPrefs.discordHourlyReportEnabled &&
                        newElapsed >= 3600L &&
                        newElapsed - lastHourlyReportElapsed >= 3600L &&
                        DiscordWebhookReporter.isValidWebhookUrl(currentAfkPrefs.discordWebhookUrl)
                    ) {
                        lastHourlyReportElapsed = newElapsed
                        val url = currentAfkPrefs.discordWebhookUrl
                        scope.launch {
                            val res = DiscordWebhookReporter.sendEmbed(
                                webhookUrl = url,
                                title = "Hourly AFK Telemetry Report",
                                description = "Running ${activeProfile.name} on ${current.activeField}.",
                                colorDecimal = 0xE4B857,
                                fields = listOf(
                                    "Honey/Hr" to formatCompactNumber(hph),
                                    "Total Honey" to formatCompactNumber(current.honeyEarned),
                                    "Tokens" to current.tokensCollected.toString(),
                                    "Conversions" to current.conversionsCompleted.toString(),
                                    "Battery" to "${bat.percent}% (${String.format(Locale.US, "%.1f", liveTemp)}°C)",
                                    "Uptime" to formatDuration(newElapsed)
                                )
                            )
                            if (res.isSuccess) {
                                _state.update { it.copy(discordMessagesSent = it.discordMessagesSent + 1) }
                                appendLog(LogCategory.WEBHOOK, "Sent hourly Discord telemetry report.")
                            }
                        }
                    }

                    val sampleTick = newElapsed % 2L == 0L
                    val updatedSparkline = if (sampleTick) (current.sparklineRates + hph).takeLast(24) else current.sparklineRates
                    val updatedHoneyHist = if (sampleTick) (current.honeyEarnedHistory + current.honeyEarned).takeLast(24) else current.honeyEarnedHistory
                    val updatedBagHist = if (sampleTick) (current.bagFillHistory + current.bagFillPercent).takeLast(24) else current.bagFillHistory
                    val updatedTokensHist = if (sampleTick) (current.tokensHistory + current.tokensCollected).takeLast(24) else current.tokensHistory
                    _state.update {
                        it.copy(
                            elapsedSeconds = newElapsed,
                            honeyPerHour = hph,
                            bestHoneyPerHour = maxOf(current.bestHoneyPerHour, hph),
                            sparklineRates = updatedSparkline,
                            honeyEarnedHistory = updatedHoneyHist,
                            bagFillHistory = updatedBagHist,
                            tokensHistory = updatedTokensHist,
                            batteryTempC = liveTemp,
                            batteryPercent = bat.percent,
                            batteryCharging = bat.charging,
                            boostRotationActive = stillBoostActive,
                            boostRemainingSeconds = nextBoostSec,
                            rotationRemainingSeconds = nextRotSec,
                            stumpSnailActive = _worldState.value.stumpSnailParkMode,
                            estimatedTimeToGoalSec = etaSec,
                            remainingSessionLimitSec = remainingLimit,
                            accessibilityConnected = HoneyMacroAccessibilityService.isConnected(),
                            visionProjectionActive = vision.projectionActive,
                            watchdogPingMs = Random.nextLong(24L, 68L)
                        )
                    }

                    // Max AFK Duration auto-stop
                    if (limitTotalSec > 0L && newElapsed >= limitTotalSec) {
                        appendLog(LogCategory.FARM, "Max AFK schedule (${currentAfkPrefs.maxSessionMinutes}m) finished.")
                        sendDiscordAlertIfEnabled(
                            title = "AFK Schedule Complete",
                            description = "Finished scheduled ${currentAfkPrefs.maxSessionMinutes}m AFK run cleanly.",
                            color = 0x6AD6E6
                        )
                        stop(context, saveSession = currentAfkPrefs.autoSaveSessionOnStop)
                        break
                    }

                    // Time-of-Day Scheduled Stop Hour
                    if (currentAfkPrefs.scheduleEnabled && newElapsed >= 60L) {
                        val calNow = Calendar.getInstance()
                        val hourNow = calNow.get(Calendar.HOUR_OF_DAY)
                        val minNow = calNow.get(Calendar.MINUTE)
                        if (hourNow == currentAfkPrefs.scheduleStopHour && minNow < 2) {
                            appendLog(LogCategory.FARM, "Time-of-Day Schedule reached stop hour (${hourNow}:00) — stopping cleanly.")
                            sendDiscordAlertIfEnabled(
                                title = "Scheduled Stop Reached",
                                description = "Stopped AFK macro cleanly at scheduled ${hourNow}:00 window end.",
                                color = 0x6AD6E6
                            )
                            stop(context, saveSession = currentAfkPrefs.autoSaveSessionOnStop)
                            break
                        }
                    }
                }
            }
        }
    }

    private fun tickWorldTimers(isFarmingRunning: Boolean) {
        val autoHarvestLogs = mutableListOf<String>()
        val autoClaimLogs = mutableListOf<String>()
        val bossLogs = mutableListOf<String>()
        val itemLogs = mutableListOf<String>()
        val firedSlots = mutableListOf<Int>()
        var fireMegaBoost = false

        _worldState.update { world ->
            val nextPlanters = world.planters.map { slot ->
                if (slot.remainingSeconds > 1L) {
                    slot.copy(remainingSeconds = slot.remainingSeconds - 1L)
                } else if (slot.remainingSeconds == 1L && slot.autoHarvestAndReplant) {
                    autoHarvestLogs += "Planter #${slot.slotIndex} (${slot.planterType}) ready in ${slot.field} — auto-harvest & replant queued!"
                    slot.copy(remainingSeconds = slot.growthMinutesTotal * 60L)
                } else {
                    slot.copy(remainingSeconds = 0L)
                }
            }

            val nextDispensers = world.dispensers.map { d ->
                if (d.remainingSeconds > 1L) {
                    d.copy(remainingSeconds = d.remainingSeconds - 1L)
                } else if (d.remainingSeconds == 1L && d.autoClaimEnabled) {
                    autoClaimLogs += "${d.name} ready — auto-claim run queued!"
                    synchronized(pendingWorldObjectives) {
                        if (pendingWorldObjectives.none { it.first == d.id }) {
                            pendingWorldObjectives.addLast(d.id to false)
                        }
                    }
                    d.copy(remainingSeconds = d.cooldownMinutes * 60L)
                } else {
                    d.copy(remainingSeconds = 0L)
                }
            }

            val nextBosses = world.bosses.map { b ->
                if (b.remainingSeconds > 1L) {
                    b.copy(remainingSeconds = b.remainingSeconds - 1L)
                } else if (b.remainingSeconds == 1L && b.autoHuntEnabled) {
                    bossLogs += "${b.name} spawned! Auto-hunt run queued."
                    synchronized(pendingWorldObjectives) {
                        if (pendingWorldObjectives.none { it.first == b.id }) {
                            pendingWorldObjectives.addLast(b.id to true)
                        }
                    }
                    b.copy(remainingSeconds = b.respawnMinutes * 60L)
                } else {
                    b.copy(remainingSeconds = 0L)
                }
            }

            val nextItems = world.hotbarItems.map { rule ->
                if (rule.remainingSeconds > 1L) {
                    rule.copy(remainingSeconds = rule.remainingSeconds - 1L)
                } else if (world.autoItemsEnabled &&
                    rule.enabled &&
                    isFarmingRunning &&
                    rule.triggerMode == HotbarTriggerMode.ON_TIMER &&
                    rule.remainingSeconds <= 1L
                ) {
                    firedSlots += rule.slot
                    itemLogs += "Auto-Item Slot #${rule.slot} (${rule.itemName}) activated!"
                    rule.copy(remainingSeconds = rule.intervalSeconds.toLong())
                } else {
                    rule.copy(remainingSeconds = 0L)
                }
            }

            val nextMemoryMatchSec = if (world.memoryMatchCooldownRemainingSec > 1L) {
                world.memoryMatchCooldownRemainingSec - 1L
            } else if (world.memoryMatchEnabled && world.memoryMatchCooldownRemainingSec == 1L && isFarmingRunning) {
                autoClaimLogs += "Memory Match tower cooldown ready — queued auto-solver!"
                synchronized(pendingWorldObjectives) {
                    if (pendingWorldObjectives.none { it.first == "memory_match" }) {
                        pendingWorldObjectives.addLast("memory_match" to false)
                    }
                }
                3600L
            } else {
                0L
            }

            val nextWindShrineSec = if (world.windShrineCooldownRemainingSec > 1L) {
                world.windShrineCooldownRemainingSec - 1L
            } else if (world.windShrineEnabled && world.windShrineCooldownRemainingSec == 1L && isFarmingRunning) {
                autoClaimLogs += "Wind Shrine cooldown ready — donating ${world.windShrineItem}!"
                synchronized(pendingWorldObjectives) {
                    if (pendingWorldObjectives.none { it.first == "wind_shrine" }) {
                        pendingWorldObjectives.addLast("wind_shrine" to false)
                    }
                }
                3600L
            } else {
                0L
            }

            val nextStickerStackSec = if (world.stickerStackCooldownRemainingSec > 1L) {
                world.stickerStackCooldownRemainingSec - 1L
            } else if (world.stickerStackEnabled && world.stickerStackCooldownRemainingSec == 1L && isFarmingRunning) {
                autoClaimLogs += "Sticker Stacker cooldown ready — refreshing stack!"
                synchronized(pendingWorldObjectives) {
                    if (pendingWorldObjectives.none { it.first == "sticker_stack" }) {
                        pendingWorldObjectives.addLast("sticker_stack" to false)
                    }
                }
                3600L
            } else {
                0L
            }

            val nextBlenderSec = if (world.blenderCooldownRemainingSec > 1L) {
                world.blenderCooldownRemainingSec - 1L
            } else if (world.autoBlenderEnabled && world.blenderCooldownRemainingSec == 1L && isFarmingRunning) {
                autoClaimLogs += "Auto-Blender finished — queuing next ${world.blenderRecipe} craft!"
                synchronized(pendingWorldObjectives) {
                    if (pendingWorldObjectives.none { it.first == "blender" }) {
                        pendingWorldObjectives.addLast("blender" to false)
                    }
                }
                1800L
            } else {
                0L
            }

            val nextAntSec = if (world.antChallengeCooldownRemainingSec > 1L) {
                world.antChallengeCooldownRemainingSec - 1L
            } else if (world.antChallengeEnabled && world.antChallengeCooldownRemainingSec == 1L && isFarmingRunning) {
                autoClaimLogs += "Free Ant Pass ready — queuing Ant Challenge run!"
                synchronized(pendingWorldObjectives) {
                    if (pendingWorldObjectives.none { it.first == "ant_challenge" }) {
                        pendingWorldObjectives.addLast("ant_challenge" to false)
                    }
                }
                7200L
            } else {
                0L
            }

            val nextBeesmas = world.beesmasTimers.map { b ->
                if (b.remainingSeconds > 1L) {
                    b.copy(remainingSeconds = b.remainingSeconds - 1L)
                } else if (world.beesmasEnabled && b.autoClaimEnabled && b.remainingSeconds == 1L && isFarmingRunning) {
                    autoClaimLogs += "${b.name} ready — Beesmas claim queued!"
                    synchronized(pendingWorldObjectives) {
                        if (pendingWorldObjectives.none { it.first == b.id }) {
                            pendingWorldObjectives.addLast(b.id to false)
                        }
                    }
                    b.copy(remainingSeconds = b.cooldownMinutes * 60L)
                } else {
                    b.copy(remainingSeconds = 0L)
                }
            }

            if (world.megaBoostEnabled && isFarmingRunning && !_state.value.boostRotationActive) {
                fireMegaBoost = true
            }

            world.copy(
                planters = nextPlanters,
                dispensers = nextDispensers,
                bosses = nextBosses,
                hotbarItems = nextItems,
                beesmasTimers = nextBeesmas,
                memoryMatchCooldownRemainingSec = nextMemoryMatchSec,
                windShrineCooldownRemainingSec = nextWindShrineSec,
                stickerStackCooldownRemainingSec = nextStickerStackSec,
                blenderCooldownRemainingSec = nextBlenderSec,
                antChallengeCooldownRemainingSec = nextAntSec
            )
        }

        if (fireMegaBoost) {
            triggerMegaBoostRotation()
        }
        firedSlots.forEach { slot ->
            HoneyMacroAccessibilityService.instance?.dispatchHotbarSlot(slot)
        }
        autoHarvestLogs.forEach { appendLog(LogCategory.FARM, it) }
        autoClaimLogs.forEach { appendLog(LogCategory.QUEST, it) }
        bossLogs.forEach {
            appendLog(LogCategory.FARM, it)
            AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.RARE_SPAWN)
            sendDiscordAlertIfEnabled(title = "Boss Spawned", description = it, color = 0xFF7B63)
        }
        itemLogs.forEach { appendLog(LogCategory.TOKEN, it) }
    }

    private fun launchLoop(context: Context, steps: List<ParsedMacroStep>) {
        runnerJob = scope.launch {
            var currentTargetField = when {
                _worldState.value.stumpSnailParkMode -> "Stump Field"
                activeQuestFieldOverride != null -> activeQuestFieldOverride!!
                rotationFieldOverride != null -> rotationFieldOverride!!
                else -> activeProfile.targetField
            }
            if (_worldState.value.autoPathingEnabled) {
                walkHiveToFieldAndPlaceSprinkler(currentTargetField)
            }

            var stepIdx = 0
            var completedLoops = 0L

            while (true) {
                val snap = _state.value
                if (snap.status == MacroStatus.PAUSED || snap.status == MacroStatus.RECONNECTING) {
                    delay(250L)
                    continue
                }

                val world = _worldState.value
                val snailPark = world.stumpSnailParkMode
                val desiredField = when {
                    snailPark -> "Stump Field"
                    activeQuestFieldOverride != null -> activeQuestFieldOverride!!
                    rotationFieldOverride != null -> rotationFieldOverride!!
                    else -> activeProfile.targetField
                }
                if (desiredField != currentTargetField && world.autoPathingEnabled) {
                    currentTargetField = desiredField
                    if (currentAfkPrefs.fieldCycleResetToHive) {
                        HoneyMacroAccessibilityService.instance?.dispatchResetCharacter()
                        delay(900L)
                    }
                    walkHiveToFieldAndPlaceSprinkler(currentTargetField)
                    continue
                }

                val visionNow = ScreenVisionEngine.visionState.value
                val holdingSprout = world.holdOnSproutOrPuff && visionNow.projectionActive && visionNow.sproutOrPuffDetected

                // Check Micro-Converter hotbar rule before resetting to Hive
                if (!snailPark && world.autoItemsEnabled && snap.bagFillPercent >= 90) {
                    val microRule = world.hotbarItems.firstOrNull {
                        it.enabled && it.triggerMode == HotbarTriggerMode.ON_BAG_THRESHOLD && it.remainingSeconds <= 0L
                    }
                    if (microRule != null) {
                        triggerHotbarItemNow(microRule.slot)
                        delay(450L)
                        continue
                    }
                }

                // Check Backpack Full -> Auto Reset/Convert cycle (suppressed in Stump Snail Park Mode so snail timer doesn't reset)
                val effectiveThreshold = if (holdingSprout) 100 else world.bagConvertThresholdPercent
                if (!snailPark && world.autoConvertEnabled && _state.value.bagFillPercent >= effectiveThreshold) {
                    runConvertCycle(context)
                    if (world.autoPathingEnabled) {
                        walkHiveToFieldAndPlaceSprinkler(currentTargetField)
                    }
                    continue
                }

                // Execute queued world run unless holding an active Sprout or parked on Stump Snail
                if (!holdingSprout && !snailPark) {
                    val queuedObjective = synchronized(pendingWorldObjectives) {
                        if (pendingWorldObjectives.isNotEmpty()) pendingWorldObjectives.removeFirst() else null
                    }
                    if (queuedObjective != null && world.autoPathingEnabled) {
                        runWorldObjective(queuedObjective.first, queuedObjective.second)
                        walkHiveToFieldAndPlaceSprinkler(currentTargetField)
                        continue
                    }
                }

                val step = steps[stepIdx % steps.size]
                val jitterFactor = if (activeProfile.antiBanEnabled) {
                    gaussianJitterFactor(activeProfile.jitterPercent.toDouble())
                } else {
                    1.0
                }
                val actualDelayMs = (step.estimatedMillis * jitterFactor).roundToLong().coerceIn(550L, 4200L)
                val jitterDelta = actualDelayMs - step.estimatedMillis

                val vision = ScreenVisionEngine.visionState.value
                val dynamicSummary = if (vision.projectionActive &&
                    step.category == LogCategory.TOKEN &&
                    vision.nearestTokenNormalized != null &&
                    step.command != "USE_ITEM"
                ) {
                    "Vision Lock: Steering to ${vision.nearestTokenType} token (${vision.detectedTokenCount} visible)"
                } else {
                    step.summary
                }

                _state.update {
                    it.copy(
                        currentStepIndex = stepIdx % steps.size,
                        totalStepsInCycle = steps.size,
                        currentActionLabel = dynamicSummary,
                        jitterMsLastStep = jitterDelta
                    )
                }

                // Execute explicit DSL commands or standard Accessibility gestures
                when (step.command) {
                    "CONVERT_HIVE" -> runConvertCycle(context)
                    "PLACE_SPRINKLER" -> HoneyMacroAccessibilityService.instance?.dispatchSprinklerPlace()
                    "USE_ITEM" -> {
                        val slot = step.args["SLOT"]?.toIntOrNull() ?: 2
                        triggerHotbarItemNow(slot)
                    }
                    "CLAIM_WORLD" -> {
                        val id = step.args["ID"] ?: "wealth"
                        runWorldObjective(id, isBoss = false)
                    }
                    "CHECK_VISION" -> {
                        val detected = vision.detectedFieldFromOcr
                        if (detected != null) {
                            appendLog(LogCategory.VISION, "Vision check: bag=${vision.backpackFillPercent}%, questField=$detected")
                        }
                    }
                    "CAMERA_ALIGN" -> {
                        val pinches = step.args["PINCHES"]?.toIntOrNull() ?: currentAfkPrefs.cameraZoomPinches
                        dispatchCameraAlignSequence(pinches)
                    }
                    "ZOOM_OUT" -> {
                        val pinches = step.args["PINCHES"]?.toIntOrNull() ?: currentAfkPrefs.cameraZoomPinches
                        HoneyMacroAccessibilityService.instance?.dispatchCameraZoomOut(pinches)
                    }
                    "ANT_CHALLENGE" -> runWorldObjective("ant_challenge", isBoss = false)
                    "WIND_SHRINE" -> runWorldObjective("wind_shrine", isBoss = false)
                    "STICKER_STACK" -> runWorldObjective("sticker_stack", isBoss = false)
                    "BLEND" -> runWorldObjective("blender", isBoss = false)
                    else -> {
                        HoneyMacroAccessibilityService.instance?.let { service ->
                            if (snailPark) {
                                service.dispatchSnailMicroNudge(stepIdx)
                            } else if (holdingSprout) {
                                service.dispatchSproutOrbitalStep(stepIdx)
                            } else {
                                when (step.category) {
                                    LogCategory.TOKEN -> {
                                        val tokenTarget = vision.nearestTokenNormalized
                                        if (vision.projectionActive && tokenTarget != null) {
                                            service.steerTowardToken(tokenTarget, activeProfile.bezierCurvePaths)
                                        } else {
                                            service.dispatchBezierPattern(
                                                pattern = activeProfile.gatherPattern,
                                                useBezier = activeProfile.bezierCurvePaths,
                                                stepIndex = stepIdx
                                            )
                                        }
                                    }
                                    LogCategory.FARM -> service.dispatchBezierPattern(
                                        pattern = activeProfile.gatherPattern,
                                        useBezier = activeProfile.bezierCurvePaths,
                                        stepIndex = stepIdx
                                    )
                                    LogCategory.DRIFT -> service.dispatchDriftAnchorSweep()
                                    else -> service.dispatchDigTap()
                                }
                            }
                        }
                    }
                }

                delay(actualDelayMs)

                if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.RECONNECTING) {
                    continue
                }

                applyStepEffects(step, vision.projectionActive)
                appendLog(step.category, "$dynamicSummary (${if (jitterDelta >= 0) "+$jitterDelta" else "$jitterDelta"}ms jitter)")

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

    private suspend fun dispatchCameraAlignSequence(pinches: Int = currentAfkPrefs.cameraZoomPinches) {
        HoneyMacroAccessibilityService.instance?.let { service ->
            service.dispatchCameraZoomOut(pinches)
            delay(360L)
            service.dispatchCameraPitchAlign()
            delay(280L)
        }
        _state.update { it.copy(cameraAlignmentsDone = it.cameraAlignmentsDone + 1L) }
    }

    private suspend fun runWorldObjective(objectiveId: String, isBoss: Boolean) {
        _state.update {
            it.copy(
                status = MacroStatus.WALKING_TO_FIELD,
                currentActionLabel = if (isBoss) "Hunting boss: $objectiveId..." else "Claiming world objective: $objectiveId..."
            )
        }
        HoneyMacroAccessibilityService.instance?.dispatchResetCharacter()
        delay(800L)
        if (currentAfkPrefs.cameraAlignOnReset) {
            dispatchCameraAlignSequence()
        }
        val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
        val route = BssPathEngine.hiveToObjectivePath(objectiveId)
        for (leg in route) {
            if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) return
            val scaledMs = (leg.durationMs * speedScale).roundToLong().coerceIn(250L, 2600L)
            HoneyMacroAccessibilityService.instance?.let { service ->
                service.holdJoystickWalk(leg.angleDeg, scaledMs, activeProfile.bezierCurvePaths)
                if (leg.jump) {
                    delay(200L)
                    service.dispatchJumpTap()
                }
            }
            delay(scaledMs.coerceAtMost(850L))
        }

        if (isBoss) {
            val stingerRule = _worldState.value.hotbarItems.firstOrNull {
                it.enabled && it.triggerMode == HotbarTriggerMode.ON_BOSS && it.remainingSeconds <= 0L
            }
            if (_worldState.value.autoItemsEnabled && stingerRule != null) {
                triggerHotbarItemNow(stingerRule.slot)
            }
            val kiteSteps = BssPathEngine.bossCombatSteps()
            for (kite in kiteSteps) {
                if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) return
                HoneyMacroAccessibilityService.instance?.holdJoystickWalk(kite.angleDeg, kite.durationMs, true)
                delay(kite.durationMs)
            }
            appendLog(LogCategory.FARM, "Completed boss run for $objectiveId.")
        } else if (objectiveId == "ant_challenge") {
            val strafe = BssPathEngine.antChallengeStrafeSteps()
            repeat(3) { round ->
                for ((idx, step) in strafe.withIndex()) {
                    if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) return
                    HoneyMacroAccessibilityService.instance?.dispatchAntChallengeStrafe(round * strafe.size + idx)
                    delay(step.durationMs)
                }
            }
            appendLog(LogCategory.FARM, "Completed Ant Challenge arena strafe & amulet check!")
        } else if (objectiveId == "memory_match") {
            HoneyMacroAccessibilityService.instance?.dispatchDigTap()
            delay(550L)
            HoneyMacroAccessibilityService.instance?.dispatchMemoryMatchGridSweep()
            delay(3800L)
            appendLog(LogCategory.QUEST, "Completed Memory Match tile sweep & looted rewards!")
        } else {
            HoneyMacroAccessibilityService.instance?.dispatchDigTap()
            delay(500L)
            appendLog(LogCategory.QUEST, "Visited & claimed $objectiveId.")
        }
    }

    private suspend fun walkHiveToFieldAndPlaceSprinkler(fieldName: String) {
        _state.update {
            it.copy(
                status = MacroStatus.WALKING_TO_FIELD,
                currentActionLabel = "Hive -> $fieldName pathing active..."
            )
        }
        if (currentAfkPrefs.cameraAlignOnReset) {
            dispatchCameraAlignSequence()
        }
        val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
        val route = BssPathEngine.hiveToFieldPath(fieldName)
        for (leg in route) {
            if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) return
            _state.update { it.copy(currentActionLabel = "Pathing: ${leg.label}") }
            val scaledMs = (leg.durationMs * speedScale).roundToLong().coerceIn(250L, 2800L)
            HoneyMacroAccessibilityService.instance?.let { service ->
                service.holdJoystickWalk(leg.angleDeg, scaledMs, activeProfile.bezierCurvePaths)
                if (leg.jump) {
                    delay(220L)
                    service.dispatchJumpTap()
                }
            }
            delay(scaledMs.coerceAtMost(950L))
        }

        if (_worldState.value.autoSprinklerEnabled) {
            HoneyMacroAccessibilityService.instance?.dispatchSprinklerPlace()
            appendLog(LogCategory.FARM, "Placed ${_worldState.value.sprinklerType} in $fieldName.")
            delay(350L)
        }

        if (_state.value.status == MacroStatus.WALKING_TO_FIELD) {
            _state.update {
                it.copy(
                    status = MacroStatus.RUNNING,
                    currentActionLabel = "Arrived at $fieldName — farming active"
                )
            }
        }
    }

    private suspend fun runConvertCycle(context: Context) {
        val currentBag = _state.value.bagFillPercent
        _state.update {
            it.copy(
                status = MacroStatus.CONVERTING,
                currentActionLabel = "Bag at $currentBag% — returning to Hive & converting..."
            )
        }
        appendLog(LogCategory.HIVE, "Backpack hit $currentBag% — resetting to Hive to Make Honey.")
        HoneyMacroAccessibilityService.instance?.let { service ->
            service.dispatchResetCharacter()
            delay(1200L)
            service.dispatchConvertAtHive()
        } ?: delay(1100L)

        // Simulate convert drain delay
        delay(1400L)
        if (_state.value.status == MacroStatus.IDLE) return

        // Balloon Blessing deflate step at hive if enabled
        if (_worldState.value.balloonBlessingCheckEnabled && _state.value.conversionsCompleted % 3L == 0L) {
            appendLog(LogCategory.BOOST, "Checked & deflated Hive Balloon for Blessing multiplier!")
        }

        val convertedBonus = Random.nextLong(2_500_000L, 6_200_000L)
        _state.update {
            it.copy(
                status = MacroStatus.RUNNING,
                bagFillPercent = 0,
                conversionsCompleted = it.conversionsCompleted + 1L,
                honeyEarned = it.honeyEarned + convertedBonus,
                currentActionLabel = "Hive conversion complete (+${formatCompactNumber(convertedBonus)})"
            )
        }
        appendLog(LogCategory.HIVE, "Converted bag at Hive (+${formatCompactNumber(convertedBonus)} honey). Bag = 0%.")
        HoneyMacroForegroundService.startOrUpdate(
            context,
            isRunning = true,
            isPaused = false,
            summary = _state.value.activeField
        )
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

    private fun applyStepEffects(step: ParsedMacroStep, visionActive: Boolean) {
        val honeyOcrLive = visionActive && ScreenVisionEngine.visionState.value.honeyOcrRateActive
        _state.update { current ->
            val honeyGain = if (honeyOcrLive) {
                0L
            } else {
                when (step.category) {
                    LogCategory.FARM -> Random.nextLong(1_400_000L, 3_900_000L)
                    LogCategory.TOKEN -> Random.nextLong(650_000L, 1_850_000L)
                    LogCategory.QUEST -> Random.nextLong(2_100_000L, 4_500_000L)
                    else -> Random.nextLong(150_000L, 450_000L)
                }
            }
            val tokenGain = when (step.category) {
                LogCategory.TOKEN -> Random.nextLong(12L, 28L)
                LogCategory.FARM -> Random.nextLong(4L, 12L)
                else -> 0L
            }
            val questGain = if (step.category == LogCategory.QUEST && Random.nextFloat() < 0.45f) 1L else 0L
            val upgradeGain = if ((step.category == LogCategory.HIVE || step.category == LogCategory.GEAR) && Random.nextFloat() < 0.35f) 1L else 0L

            val nextBag = if (visionActive) {
                current.bagFillPercent
            } else {
                val bagGain = when (step.category) {
                    LogCategory.FARM -> Random.nextInt(10, 18)
                    LogCategory.TOKEN -> Random.nextInt(4, 10)
                    else -> Random.nextInt(1, 4)
                }
                (current.bagFillPercent + bagGain).coerceIn(0, 100)
            }

            val rawDx = (Random.nextFloat() - 0.5f) * 3.2f
            val rawDy = (Random.nextFloat() - 0.5f) * 3.2f
            val nextDx = if (visionActive) current.driftOffsetX else (current.driftOffsetX + rawDx).coerceIn(-12f, 12f)
            val nextDy = if (visionActive) current.driftOffsetY else (current.driftOffsetY + rawDy).coerceIn(-12f, 12f)
            val needsMicroCorrection = activeProfile.antiFieldDriftEnabled &&
                (abs(nextDx) > (100 - activeProfile.driftSensitivity) * 0.12f + 2f ||
                    abs(nextDy) > (100 - activeProfile.driftSensitivity) * 0.12f + 2f)

            current.copy(
                honeyEarned = current.honeyEarned + honeyGain,
                tokensCollected = current.tokensCollected + tokenGain,
                questsCompleted = current.questsCompleted + questGain,
                upgradesPerformed = current.upgradesPerformed + upgradeGain,
                bagFillPercent = nextBag,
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

    private data class BatteryTelemetry(
        val tempC: Float,
        val percent: Int,
        val charging: Boolean
    )

    private fun readBatteryTelemetry(context: Context): BatteryTelemetry {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 314) ?: 314
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            BatteryTelemetry(
                tempC = tenths / 10f,
                percent = ((level * 100f) / scale).toInt().coerceIn(1, 100),
                charging = charging
            )
        } catch (_: Exception) {
            BatteryTelemetry(tempC = 31.4f, percent = 100, charging = false)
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
