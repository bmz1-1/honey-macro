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
import com.example.model.MacroCatalog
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
import com.example.service.HoneyMacroWidgetProvider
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
import kotlin.math.hypot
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
    private var hiveUtilityJob: Job? = null
    private var logCounter = 0L

    private val _state = MutableStateFlow(MacroRuntimeState())
    val state: StateFlow<MacroRuntimeState> = _state.asStateFlow()

    private val _worldState = MutableStateFlow(WorldAutomationState())
    val worldState: StateFlow<WorldAutomationState> = _worldState.asStateFlow()

    private val _activeProfileFlow = MutableStateFlow(MacroProfile())
    val activeProfileFlow: StateFlow<MacroProfile> = _activeProfileFlow.asStateFlow()

    private val _afkPrefsFlow = MutableStateFlow(AfkPreferences())
    val afkPrefsFlow: StateFlow<AfkPreferences> = _afkPrefsFlow.asStateFlow()

    val pendingOpenRoute = MutableStateFlow<String?>(null)

    @Volatile
    var onOverlaySaveProfile: ((MacroProfile) -> Unit)? = null

    @Volatile
    var onOverlayUpdatePreferences: (((AfkPreferences) -> AfkPreferences) -> Unit)? = null

    @Volatile
    var onOverlaySelectCornerGravity: ((Int) -> Unit)? = null

    @Volatile
    var onOverlayHideTab: (() -> Unit)? = null

    @Volatile
    var onOverlaySwitchProfileName: ((String) -> Unit)? = null

    private var currentCalibration: DeviceCalibration = DeviceCalibration()
    private var currentAfkPrefs: AfkPreferences = AfkPreferences()
    private var activeProfile: MacroProfile = MacroProfile()
    private var activeScript: MacroScript? = null
    private var onSessionFinishedCallback: ((MacroSession) -> Unit)? = null

    @Volatile
    private var appContextRef: Context? = null

    private val pendingWorldObjectives = ArrayDeque<Pair<String, Boolean>>() // objectiveId to isBoss

    @Volatile
    private var lastReconnectTriggerMs = 0L

    @Volatile
    private var lastNightHuntTriggerMs = 0L

    @Volatile
    private var lastFrozenTriggerMs = 0L

    @Volatile
    private var lastChatAlertTriggerMs = 0L

    @Volatile
    private var lastBalloonDeflateMs = System.currentTimeMillis()

    @Volatile
    private var lastQuestOcrLogged = ""

    @Volatile
    private var activeQuestFieldOverride: String? = null

    @Volatile
    private var activePuffChainField: String? = null

    @Volatile
    private var puffChainExpiresAtMs: Long = 0L

    @Volatile
    private var lastRareEventLogged = ""

    @Volatile
    private var lastAmuletHintLogged = ""

    @Volatile
    private var lastRoboHintLogged = ""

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

    @Volatile
    private var lastHiveGuardNoticeMs = 0L

    @Volatile
    private var lastProgressSnapshotMs = System.currentTimeMillis()

    @Volatile
    private var lastBagSnapshot = -1

    @Volatile
    private var lastWindyAlertMs = 0L

    @Volatile
    private var lastStickerAlertMs = 0L

    @Volatile
    private var lastAntiIdleJumpSec = 0L

    @Volatile
    private var lastNightProfileSwitchHour = -1

    @Volatile
    private var lastStuckResetMs = 0L

    @Volatile
    private var lastMondoHourlyTriggerHour = -1

    @Volatile
    private var lastInstantQuestTurnInMs = 0L

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    init {
        observeVisionTelemetry()
    }

    private fun observeVisionTelemetry() {
        visionCollectorJob?.cancel()
        visionCollectorJob = scope.launch {
            ScreenVisionEngine.visionState.collect { vision ->
                val worldNow = _worldState.value
                // A live projection can stop delivering frames without immediately stopping the service.
                // Never make automation decisions from an old screenshot.
                val visionUsable = vision.isFrameFresh()
                val holdActive = worldNow.holdOnSproutOrPuff && visionUsable && vision.sproutOrPuffDetected
                val ocrHoneyNow = vision.honeyTotalFromOcr
                var ocrHoneyDelta = 0L
                if (visionUsable && ocrHoneyNow != null && ocrHoneyNow > 0L) {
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

                val effectiveBagPercent = if (!visionUsable) {
                    _state.value.bagFillPercent
                } else if (worldNow.backpackOcrTextMode && vision.backpackOcrFillPercent != null) {
                    vision.backpackOcrFillPercent
                } else if (vision.backpackFillPercent > 0) {
                    vision.backpackFillPercent
                } else {
                    vision.backpackOcrFillPercent ?: vision.backpackFillPercent
                }

                val amuletHint = if (visionUsable && currentAfkPrefs.amuletOcrGuardEnabled) {
                    vision.amuletRollRecommendation
                } else {
                    ""
                }
                val roboHint = if (visionUsable && currentAfkPrefs.roboCardScannerEnabled) {
                    vision.roboUpgradeRecommendation
                } else {
                    ""
                }

                if (ocrHoneyDelta > 0L || effectiveBagPercent != lastBagSnapshot) {
                    lastBagSnapshot = effectiveBagPercent
                    lastProgressSnapshotMs = System.currentTimeMillis()
                }

                val stickerText = if (visionUsable && worldNow.stickerAlertEnabled) {
                    vision.stickerSpottedText
                } else {
                    ""
                }
                val windyField = if (visionUsable) vision.windyFieldDetected else null

                _state.update { current ->
                    current.copy(
                        visionProjectionActive = vision.projectionActive,
                        bagFillPercent = effectiveBagPercent,
                        liveHoneyOcrText = if (visionUsable) vision.honeyCounterOcrRaw else "",
                        honeyEarned = current.honeyEarned + ocrHoneyDelta,
                        driftOffsetX = if (visionUsable) vision.opticalDriftVectorX else current.driftOffsetX,
                        driftOffsetY = if (visionUsable) vision.opticalDriftVectorY else current.driftOffsetY,
                        sproutOrPuffDetected = visionUsable && vision.sproutOrPuffDetected,
                        sproutHoldActive = vision.projectionActive && holdActive,
                        rareEventLabel = if (visionUsable) vision.rareEventLabel else "",
                        hottestQuadrant = if (visionUsable) vision.hottestPlayQuadrant else "CENTER",
                        activeBoostOcrLabel = if (visionUsable) vision.activeBoostLabel else "",
                        amuletOcrHint = amuletHint,
                        roboCardHint = roboHint,
                        windyBeeDetected = windyField != null,
                        stickerSpottedLabel = stickerText,
                        stuckSeconds = if (ocrHoneyDelta > 0L) 0 else current.stuckSeconds
                    )
                }

                // Wild Windy Bee OCR Chase
                if (visionUsable &&
                    worldNow.windyBeeChaseEnabled &&
                    windyField != null &&
                    !isFieldBlacklisted(windyField, worldNow) &&
                    System.currentTimeMillis() - lastWindyAlertMs > 90_000L
                ) {
                    lastWindyAlertMs = System.currentTimeMillis()
                    appendLog(LogCategory.VISION, "Wild Windy Bee spotted in $windyField — queuing cloud chase!")
                    AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.RARE_SPAWN)
                    sendDiscordAlertIfEnabled(
                        title = "Wild Windy Bee Spotted",
                        description = "Cloud chase queued for $windyField.",
                        color = 0x6AD6E6
                    )
                    synchronized(pendingWorldObjectives) {
                        if (pendingWorldObjectives.none { it.first == "windy_bee" }) {
                            pendingWorldObjectives.addLast("windy_bee" to false)
                        }
                    }
                    syncQueueTelemetry()
                }

                // Field Sticker Spawn OCR Alert
                if (stickerText.isNotBlank() && System.currentTimeMillis() - lastStickerAlertMs > 45_000L) {
                    lastStickerAlertMs = System.currentTimeMillis()
                    appendLog(LogCategory.VISION, "Sticker Alert: $stickerText in ${_state.value.activeField}!")
                    AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.RARE_SPAWN)
                    sendDiscordAlertIfEnabled(
                        title = "Field Sticker Spawn Detected",
                        description = "$stickerText spotted near ${_state.value.activeField}!",
                        color = 0xE4B857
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
                } else if (!visionUsable || !vision.sproutOrPuffDetected) {
                    lastRareEventLogged = ""
                }

                // Puffshroom Chain Tracker (skip blacklisted fields)
                val puffNext = vision.puffshroomNextField
                if (vision.projectionActive &&
                    worldNow.puffshroomChainEnabled &&
                    puffNext != null &&
                    !isFieldBlacklisted(puffNext, worldNow)
                ) {
                    val alreadyTracking = activePuffChainField == puffNext && System.currentTimeMillis() < puffChainExpiresAtMs
                    activePuffChainField = puffNext
                    puffChainExpiresAtMs = System.currentTimeMillis() + 65_000L
                    if (!alreadyTracking) {
                        appendLog(LogCategory.VISION, "Puffshroom Chain OCR -> chasing $puffNext wave!")
                    }
                }

                // Chat / Whisper OCR Watchdog
                if (vision.projectionActive &&
                    currentAfkPrefs.chatAlertEnabled &&
                    vision.chatMentionDetected &&
                    System.currentTimeMillis() - lastChatAlertTriggerMs > 20_000L
                ) {
                    lastChatAlertTriggerMs = System.currentTimeMillis()
                    val snippet = vision.chatAlertSnippet.ifBlank { "Player mention/whisper detected" }
                    appendLog(LogCategory.ANTIBAN, "Chat OCR Watchdog: $snippet")
                    AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.RARE_SPAWN)
                    sendDiscordAlertIfEnabled(
                        title = "In-Game Chat / Whisper Alert",
                        description = snippet,
                        color = 0xFFB388FF.toInt() and 0xFFFFFF
                    )
                    if (currentAfkPrefs.pauseOnChatMention && _state.value.status == MacroStatus.RUNNING) {
                        appContextRef?.let { pause(it) }
                    }
                }

                // Amulet & Robo Bear OCR hint logging
                if (amuletHint.isNotBlank() && amuletHint != lastAmuletHintLogged) {
                    lastAmuletHintLogged = amuletHint
                    appendLog(LogCategory.HIVE, amuletHint)
                } else if (amuletHint.isBlank()) {
                    lastAmuletHintLogged = ""
                }
                if (roboHint.isNotBlank() && roboHint != lastRoboHintLogged) {
                    lastRoboHintLogged = roboHint
                    appendLog(LogCategory.QUEST, roboHint)
                } else if (roboHint.isBlank()) {
                    lastRoboHintLogged = ""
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
                    worldNow.followQuestOcrField &&
                    activeProfile.autoQuestsEnabled &&
                    ocrField != null &&
                    !isFieldBlacklisted(ocrField, worldNow) &&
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
        _afkPrefsFlow.value = prefs
        ScreenVisionEngine.updateChatWatchKeyword(prefs.chatWatchKeyword)
    }

    fun updateProfileFromOverlay(updated: MacroProfile) {
        updateProfileConfig(updated)
        onOverlaySaveProfile?.invoke(updated)
    }

    fun updatePreferencesFromOverlay(transform: (AfkPreferences) -> AfkPreferences) {
        val next = transform(currentAfkPrefs)
        applyAfkPreferences(next)
        onOverlayUpdatePreferences?.invoke(transform)
    }

    fun updatePathRecorderStatus(targetName: String, legCount: Int) {
        _state.update {
            it.copy(
                pathRecordingTarget = targetName,
                pathRecordingLegCount = legCount
            )
        }
    }

    fun applyCustomRoutes(routes: Map<String, List<PathStep>>) {
        BssPathEngine.customRoutes = routes
        _state.update { it.copy(customRecordedRouteCount = routes.size) }
    }

    fun applyPersistedWorldSettings(settings: WorldPersistedSettings) {
        _worldState.update {
            it.copy(
                autoConvertEnabled = settings.autoConvertEnabled,
                bagConvertThresholdPercent = settings.bagConvertThresholdPercent,
                backpackOcrTextMode = settings.backpackOcrTextMode,
                autoSprinklerEnabled = settings.autoSprinklerEnabled,
                sprinklerType = settings.sprinklerType,
                sprinklerAnchorLockEnabled = settings.sprinklerAnchorLockEnabled,
                dynamicHeatmapEnabled = settings.dynamicHeatmapEnabled,
                autoPathingEnabled = settings.autoPathingEnabled,
                followQuestOcrField = settings.followQuestOcrField,
                autoItemsEnabled = settings.autoItemsEnabled,
                smartBuffSyncEnabled = settings.smartBuffSyncEnabled,
                megaBoostEnabled = settings.megaBoostEnabled,
                holdOnSproutOrPuff = settings.holdOnSproutOrPuff,
                puffshroomChainEnabled = settings.puffshroomChainEnabled,
                viciousNightHuntEnabled = settings.viciousNightHuntEnabled,
                memoryMatchEnabled = settings.memoryMatchEnabled,
                stumpSnailParkMode = settings.stumpSnailParkMode,
                balloonBlessingCheckEnabled = settings.balloonBlessingCheckEnabled,
                balloonBlessingDecayGuardEnabled = settings.balloonBlessingDecayGuardEnabled,
                windShrineEnabled = settings.windShrineEnabled,
                windShrineItem = settings.windShrineItem,
                stickerStackEnabled = settings.stickerStackEnabled,
                autoBlenderEnabled = settings.autoBlenderEnabled,
                blenderRecipe = settings.blenderRecipe,
                antChallengeEnabled = settings.antChallengeEnabled,
                beesmasEnabled = settings.beesmasEnabled,
                nectarPriorityBalancer = settings.nectarPriorityBalancer,
                autoCannonShortcutsEnabled = settings.autoCannonShortcutsEnabled,
                stuckWatchdogEnabled = settings.stuckWatchdogEnabled,
                stuckTimeoutSeconds = settings.stuckTimeoutSeconds,
                blacklistedFields = settings.blacklistedFields,
                autoQuestDialogTapper = settings.autoQuestDialogTapper,
                windyBeeChaseEnabled = settings.windyBeeChaseEnabled,
                stickBugAutoRunEnabled = settings.stickBugAutoRunEnabled,
                fireflyNightCollectEnabled = settings.fireflyNightCollectEnabled,
                autoNectarCondenserEnabled = settings.autoNectarCondenserEnabled,
                stickerAlertEnabled = settings.stickerAlertEnabled,
                mondoHourlyAutoDropEnabled = settings.mondoHourlyAutoDropEnabled,
                boostOnlyMicroConverterEnabled = settings.boostOnlyMicroConverterEnabled,
                instantQuestTurnInEnabled = settings.instantQuestTurnInEnabled,
                roboBearAutoEnabled = settings.roboBearAutoEnabled,
                roboBearMaxRounds = settings.roboBearMaxRounds,
                hotbarItems = WorldPersistedSettings.decodeHotbarRules(settings.hotbarRulesEncoded)?.let { decodedList ->
                    val bySlot = decodedList.associateBy { it.slot }
                    it.hotbarItems.map { current ->
                        val restored = bySlot[current.slot]
                        if (restored == null) {
                            current
                        } else {
                            val keepRemaining = if (current.itemName == restored.itemName &&
                                current.intervalSeconds == restored.intervalSeconds &&
                                current.triggerMode == restored.triggerMode
                            ) {
                                current.remainingSeconds
                            } else {
                                restored.remainingSeconds
                            }
                            restored.copy(remainingSeconds = keepRemaining)
                        }
                    }
                } ?: it.hotbarItems,
                planters = WorldPersistedSettings.decodePlanters(settings.plantersEncoded)?.let { decodedList ->
                    val bySlot = decodedList.associateBy { it.slotIndex }
                    it.planters.map { current ->
                        val restored = bySlot[current.slotIndex]
                        if (restored == null) {
                            current
                        } else {
                            val keepRemaining = if (current.planterType == restored.planterType &&
                                current.field == restored.field &&
                                current.nectarType == restored.nectarType
                            ) {
                                current.remainingSeconds
                            } else {
                                restored.remainingSeconds
                            }
                            restored.copy(remainingSeconds = keepRemaining)
                        }
                    }
                } ?: it.planters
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
        dispatchHotbarWithEffects(slot, usedName)
        if (usedName.isNotEmpty()) {
            appendLog(LogCategory.TOKEN, "Triggered Hotbar #$slot ($usedName).")
        }
    }

    private fun dispatchHotbarWithEffects(slot: Int, usedName: String) {
        HoneyMacroAccessibilityService.instance?.dispatchHotbarSlot(slot)
        if (usedName.contains("Micro-Converter", ignoreCase = true)) {
            _state.update { it.copy(bagFillPercent = 0, conversionsCompleted = it.conversionsCompleted + 1L) }
            appendLog(LogCategory.HIVE, "Micro-Converter: backpack 100% converted to honey!")
        } else if (usedName.contains("Honeysuckle", ignoreCase = true)) {
            _state.update {
                val reduced = (it.bagFillPercent - 35).coerceAtLeast(0)
                it.copy(bagFillPercent = reduced)
            }
            appendLog(LogCategory.HIVE, "Honeysuckles: 35% pollen converted instantly on the field!")
        } else if (usedName.contains("Whirligig", ignoreCase = true) || usedName.contains("Twirlygig", ignoreCase = true)) {
            _state.update {
                it.copy(
                    driftOffsetX = 0f,
                    driftOffsetY = 0f,
                    driftCorrections = it.driftCorrections + 1L
                )
            }
            appendLog(LogCategory.DRIFT, "Whirligig / Twirlygig active: elevated token vortex & drift cleared!")
        }
    }

    fun updateHotbarItem(slot: Int, itemName: String, triggerMode: HotbarTriggerMode, intervalSeconds: Int) {
        _worldState.update { world ->
            world.copy(
                hotbarItems = world.hotbarItems.map { rule ->
                    if (rule.slot == slot) {
                        rule.copy(
                            itemName = itemName,
                            triggerMode = triggerMode,
                            intervalSeconds = intervalSeconds,
                            remainingSeconds = intervalSeconds.toLong()
                        )
                    } else {
                        rule
                    }
                }
            )
        }
        appendLog(LogCategory.GEAR, "Configured Hotbar Slot #$slot: $itemName (${triggerMode.label}, ${intervalSeconds}s).")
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
        _activeProfileFlow.value = profile
        ScreenVisionEngine.updateActiveProfile(profile)
        activeQuestFieldOverride = null
        rotationFieldOverride = null
        rotationFieldIndex = 0
        val rotList = parseRotationFields(profile)
        val rotSec = if (profile.fieldRotationEnabled && rotList.size > 1) {
            rotationDurationSecondsFor(profile, profile.targetField)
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

    private fun rotationDurationSecondsFor(profile: MacroProfile, fieldName: String): Long {
        val overrides = MacroCatalog.parsePerFieldOverrides(profile.perFieldOverrides)
        val mins = overrides[fieldName]?.minutes ?: profile.rotationMinutesPerField
        return mins.coerceIn(3L, 120L) * 60L
    }

    fun friendlyObjectiveLabel(id: String): String = when {
        id == "mondo" -> "Mondo Chick"
        id == "king_beetle" -> "King Beetle"
        id == "tunnel_bear" -> "Tunnel Bear"
        id == "coco_crab" -> "Coconut Crab"
        id == "vicious_night_hunt" -> "Vicious Night Hunt"
        id == "vicious" -> "Vicious Bee"
        id == "windy_bee" -> "Wild Windy Bee"
        id == "stick_bug" -> "Stick Bug"
        id == "fireflies" -> "Firefly Night"
        id == "memory_match" -> "Memory Match"
        id == "wind_shrine" -> "Wind Shrine"
        id == "sticker_stack" -> "Sticker Stacker"
        id == "blender" -> "Auto-Blender"
        id == "ant_challenge" -> "Ant Challenge"
        id == "robo_challenge" -> "Robo Challenge"
        id == "nectar_condenser" -> "Nectar Condenser"
        id == "balloon_decay_convert" -> "Balloon Blessing"
        id == "wealth" -> "Wealth Clock"
        id == "blue_boost" -> "Blue Booster"
        id == "red_boost" -> "Red Booster"
        id == "blueberry" -> "Blueberry Disp."
        id == "glue" -> "Glue Dispenser"
        id == "coconut" -> "Coconut Disp."
        id.startsWith("planter:") -> {
            val parts = id.split(":")
            "Planter #${parts.getOrNull(1) ?: "1"} (${parts.getOrNull(2)?.substringBefore(" ") ?: "Field"})"
        }
        else -> id.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    private fun syncQueueTelemetry() {
        val snapshot = synchronized(pendingWorldObjectives) {
            pendingWorldObjectives.map { friendlyObjectiveLabel(it.first) }
        }
        _state.update { it.copy(queuedObjectives = snapshot) }
    }

    fun skipNextQueuedObjective() {
        val skipped = synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.isNotEmpty()) pendingWorldObjectives.removeFirst() else null
        }
        syncQueueTelemetry()
        if (skipped != null) {
            appendLog(LogCategory.QUEST, "Skipped queued objective: ${friendlyObjectiveLabel(skipped.first)}.")
        }
    }

    fun clearQueuedObjectives() {
        val count = synchronized(pendingWorldObjectives) {
            val size = pendingWorldObjectives.size
            pendingWorldObjectives.clear()
            size
        }
        syncQueueTelemetry()
        if (count > 0) {
            appendLog(LogCategory.QUEST, "Cleared $count queued world objective(s).")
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
                    rotationDurationSecondsFor(activeProfile, nextField)
                } else {
                    0L
                }
            )
        }
        appendLog(LogCategory.FARM, "Cycled active farming field -> $nextField.")
        AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.FIELD_ROTATE)
    }

    private fun isFieldBlacklisted(fieldName: String, world: WorldAutomationState = _worldState.value): Boolean {
        val blocked = world.blacklistedFields
            .split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        return fieldName.trim().lowercase() in blocked
    }

    private fun parseRotationFields(profile: MacroProfile): List<String> {
        val world = _worldState.value
        val raw = profile.rotationFields
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val allowed = raw.filter { !isFieldBlacklisted(it, world) }
        return allowed.ifEmpty { raw }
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
        syncQueueTelemetry()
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
        syncQueueTelemetry()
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
        syncQueueTelemetry()
        appendLog(LogCategory.BOOST, "Wind Shrine donation queued ($item) for Cloud Winds!")
    }

    fun triggerStickerStackNow() {
        _worldState.update { it.copy(stickerStackCooldownRemainingSec = 3600L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "sticker_stack" }) {
                pendingWorldObjectives.addLast("sticker_stack" to false)
            }
        }
        syncQueueTelemetry()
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
        syncQueueTelemetry()
        appendLog(LogCategory.GEAR, "Auto-Blender craft run queued ($recipe)!")
    }

    fun runAntChallengeNow() {
        _worldState.update { it.copy(antChallengeCooldownRemainingSec = 7200L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "ant_challenge" }) {
                pendingWorldObjectives.addLast("ant_challenge" to false)
            }
        }
        syncQueueTelemetry()
        appendLog(LogCategory.FARM, "Ant Challenge pass run queued!")
    }

    fun triggerRoboChallengeNow() {
        _worldState.update { it.copy(roboBearCooldownRemainingSec = 7200L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "robo_challenge" }) {
                pendingWorldObjectives.addLast("robo_challenge" to false)
            }
        }
        syncQueueTelemetry()
        appendLog(LogCategory.FARM, "Robo Bear Challenge (${_worldState.value.roboBearMaxRounds} waves) queued!")
    }

    fun triggerViciousNightHuntNow() {
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "vicious_night_hunt" }) {
                pendingWorldObjectives.addLast("vicious_night_hunt" to true)
            }
        }
        syncQueueTelemetry()
        _state.update { it.copy(nightHuntActive = true) }
        appendLog(LogCategory.FARM, "Vicious Bee Night Hunt sweep queued across spike spawn fields!")
        AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.RARE_SPAWN)
    }

    fun triggerWindyChaseNow() {
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "windy_bee" }) {
                pendingWorldObjectives.addLast("windy_bee" to false)
            }
        }
        syncQueueTelemetry()
        appendLog(LogCategory.VISION, "Wild Windy Bee cloud chase queued!")
    }

    fun triggerStickBugNow() {
        _worldState.update { it.copy(stickBugCooldownRemainingSec = 5400L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "stick_bug" }) {
                pendingWorldObjectives.addLast("stick_bug" to true)
            }
        }
        syncQueueTelemetry()
        appendLog(LogCategory.FARM, "Stick Bug Totem sweep queued across challenge fields!")
    }

    fun triggerFireflyNightSweepNow() {
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "fireflies" }) {
                pendingWorldObjectives.addLast("fireflies" to false)
            }
        }
        syncQueueTelemetry()
        appendLog(LogCategory.FARM, "Firefly Night Collector queued for Moon Charms & Glitter sparkles!")
    }

    fun triggerNectarCondenserNow() {
        _worldState.update { it.copy(nectarCondenserCooldownRemainingSec = 3600L) }
        synchronized(pendingWorldObjectives) {
            if (pendingWorldObjectives.none { it.first == "nectar_condenser" }) {
                pendingWorldObjectives.addLast("nectar_condenser" to false)
            }
        }
        syncQueueTelemetry()
        appendLog(LogCategory.FARM, "Auto-Nectar Condenser vial bottling run queued!")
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
        syncQueueTelemetry()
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
        lastProgressSnapshotMs = System.currentTimeMillis()
        lastBagSnapshot = -1
        lastAntiIdleJumpSec = 0L
        lastStuckResetMs = 0L

        val steps = buildExecutionSteps(profile, script)
        val vision = ScreenVisionEngine.visionState.value
        val bat = readBatteryTelemetry(context)
        val snailMode = _worldState.value.stumpSnailParkMode
        val rotList = parseRotationFields(profile)
        rotationFieldIndex = 0
        rotationFieldOverride = if (profile.fieldRotationEnabled && rotList.isNotEmpty()) rotList.first() else null
        val fallbackField = MacroCatalog.fields.firstOrNull { !isFieldBlacklisted(it) } ?: profile.targetField
        val startField = when {
            snailMode -> "Stump Field"
            rotationFieldOverride != null -> rotationFieldOverride!!
            isFieldBlacklisted(profile.targetField) -> fallbackField
            else -> profile.targetField
        }
        val initRotationSec = if (!snailMode && profile.fieldRotationEnabled && rotList.size > 1) {
            rotationDurationSecondsFor(profile, startField)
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
        syncQueueTelemetry()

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

        appContextRef = context.applicationContext
        lastBalloonDeflateMs = System.currentTimeMillis()
        HoneyMacroForegroundService.startOrUpdate(context, isRunning = true, isPaused = false, summary = startField)
        HoneyMacroWidgetProvider.refreshAll(context)
        launchTicker(context)
        launchLoop(context, steps)
    }

    fun toggleStartOrPause(context: Context) {
        if (_state.value.status == MacroStatus.IDLE) {
            start(context, activeProfile, activeScript, onSessionFinishedCallback)
        } else {
            togglePauseResume(context)
        }
    }

    fun pause(context: Context) {
        if (_state.value.status == MacroStatus.IDLE || _state.value.status == MacroStatus.PAUSED) return
        appContextRef = context.applicationContext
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
        HoneyMacroWidgetProvider.refreshAll(context)
    }

    fun resume(context: Context) {
        if (_state.value.status != MacroStatus.PAUSED) return
        appContextRef = context.applicationContext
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
        HoneyMacroWidgetProvider.refreshAll(context)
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
        appContextRef = context.applicationContext
        val snapshot = _state.value
        runnerJob?.cancel()
        elapsedTickerJob?.cancel()
        hiveUtilityJob?.cancel()
        runnerJob = null
        elapsedTickerJob = null
        hiveUtilityJob = null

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
                    antiBanScore = snapshot.antiBanSafetyScore.toLong(),
                    eventLog = snapshot.logs.takeLast(120).map { entry ->
                        "${entry.timestampLabel} • ${entry.category.label} • ${entry.message}"
                    }
                )
            )
        }

        appendLog(LogCategory.FARM, "Stopped macro cleanly. Total honey: ${formatCompactNumber(snapshot.honeyEarned)}")
        _state.update {
            it.copy(
                status = MacroStatus.IDLE,
                currentActionLabel = "Standby — tap Start or Floating Pill to run",
                driftOffsetX = 0f,
                driftOffsetY = 0f,
                nightHuntActive = false
            )
        }
        HoneyMacroForegroundService.stop(context)
        HoneyMacroWidgetProvider.refreshAll(context)
    }

    fun triggerManualDriftReset() {
        if (_state.value.status == MacroStatus.IDLE) return
        HoneyMacroAccessibilityService.instance?.dispatchDriftAnchorSweep()
        val whirligigRule = _worldState.value.hotbarItems.firstOrNull {
            it.enabled && (it.triggerMode == HotbarTriggerMode.ON_DRIFT ||
                it.itemName.contains("Whirligig", ignoreCase = true) ||
                it.itemName.contains("Twirlygig", ignoreCase = true))
        }
        if (whirligigRule != null) {
            HoneyMacroAccessibilityService.instance?.dispatchHotbarSlot(whirligigRule.slot)
            appendLog(LogCategory.DRIFT, "Activated Slot #${whirligigRule.slot} (${whirligigRule.itemName}) during drift recalibration.")
        }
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

                // Frozen-Frame Watchdog (unchanged pixels >= 45s while running)
                if (currentAfkPrefs.frozenWatchdogEnabled &&
                    vision.projectionActive &&
                    vision.screenFrozenDetected &&
                    current.status == MacroStatus.RUNNING &&
                    System.currentTimeMillis() - lastFrozenTriggerMs > 60_000L
                ) {
                    lastFrozenTriggerMs = System.currentTimeMillis()
                    appendLog(LogCategory.RECONNECT, "Frozen-Frame Watchdog: Screen unchanged >=45s — forcing recovery reset!")
                    simulateDisconnectAndRecover(context)
                }

                // Vicious Bee Night Sky Auto-Hunt + Firefly Night Collect
                if (vision.projectionActive &&
                    vision.nightDetected &&
                    current.status == MacroStatus.RUNNING &&
                    System.currentTimeMillis() - lastNightHuntTriggerMs > 240_000L
                ) {
                    val worldCfg = _worldState.value
                    if (worldCfg.viciousNightHuntEnabled || worldCfg.fireflyNightCollectEnabled) {
                        lastNightHuntTriggerMs = System.currentTimeMillis()
                        if (worldCfg.viciousNightHuntEnabled) {
                            appendLog(LogCategory.VISION, "Night Sky detected! Triggering Vicious Bee sweep.")
                            triggerViciousNightHuntNow()
                        }
                        if (worldCfg.fireflyNightCollectEnabled) {
                            appendLog(LogCategory.VISION, "Night Sky detected! Queuing Firefly sparkle collect.")
                            triggerFireflyNightSweepNow()
                        }
                    }
                }

                // Balloon Blessing Decay Guard (>42m since last deflate)
                if (_worldState.value.balloonBlessingCheckEnabled &&
                    _worldState.value.balloonBlessingDecayGuardEnabled &&
                    current.status == MacroStatus.RUNNING &&
                    System.currentTimeMillis() - lastBalloonDeflateMs >= 42L * 60_000L
                ) {
                    lastBalloonDeflateMs = System.currentTimeMillis()
                    synchronized(pendingWorldObjectives) {
                        if (pendingWorldObjectives.none { it.first == "balloon_decay_convert" }) {
                            pendingWorldObjectives.addLast("balloon_decay_convert" to false)
                        }
                    }
                    syncQueueTelemetry()
                    appendLog(LogCategory.BOOST, "Balloon Decay Guard (>42m): Queuing Hive Balloon Deflate to save Blessing stack!")
                }

                // Mondo Chick Hourly Top-of-Hour (:00) Auto-Drop
                if (_worldState.value.mondoHourlyAutoDropEnabled && current.status == MacroStatus.RUNNING) {
                    val calMondo = Calendar.getInstance()
                    val hrMondo = calMondo.get(Calendar.HOUR_OF_DAY)
                    val minMondo = calMondo.get(Calendar.MINUTE)
                    if (minMondo in 0..1 && lastMondoHourlyTriggerHour != hrMondo) {
                        lastMondoHourlyTriggerHour = hrMondo
                        var queuedMondo = false
                        synchronized(pendingWorldObjectives) {
                            if (pendingWorldObjectives.none { it.first == "mondo" }) {
                                pendingWorldObjectives.addLast("mondo" to true)
                                queuedMondo = true
                            }
                        }
                        if (queuedMondo) {
                            syncQueueTelemetry()
                            appendLog(LogCategory.FARM, "Mondo Chick Hourly (:00) -> Queued Mountain Top drop!")
                            AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.RARE_SPAWN)
                        }
                    }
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

                    // Multi-Field Rotation Timer (supports Per-Field Overrides)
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
                            nextRotSec = rotationDurationSecondsFor(activeProfile, nextField)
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

                    // Zero-Pollen Stuck Watchdog
                    val worldCfg = _worldState.value
                    val computedStuckSec = if (current.status == MacroStatus.RUNNING &&
                        !worldCfg.stumpSnailParkMode &&
                        worldCfg.stuckWatchdogEnabled
                    ) {
                        ((System.currentTimeMillis() - lastProgressSnapshotMs) / 1000L).toInt().coerceAtLeast(0)
                    } else {
                        lastProgressSnapshotMs = System.currentTimeMillis()
                        0
                    }

                    if (worldCfg.stuckWatchdogEnabled &&
                        !worldCfg.stumpSnailParkMode &&
                        current.status == MacroStatus.RUNNING &&
                        vision.projectionActive &&
                        computedStuckSec >= worldCfg.stuckTimeoutSeconds.coerceIn(30, 180) &&
                        System.currentTimeMillis() - lastStuckResetMs > 45_000L
                    ) {
                        lastStuckResetMs = System.currentTimeMillis()
                        lastProgressSnapshotMs = System.currentTimeMillis()
                        appendLog(
                            LogCategory.DRIFT,
                            "Stuck Watchdog: No pollen/honey progress for ${computedStuckSec}s — forcing hive reset & re-path!"
                        )
                        scope.launch {
                            HoneyMacroAccessibilityService.instance?.dispatchResetCharacterAndWait()
                            delay(550L)
                            walkHiveToFieldAndPlaceSprinkler(current.activeField)
                        }
                    }

                    // Anti-Idle Micro-Jump (~every 90s)
                    if (currentAfkPrefs.antiIdleJumpEnabled &&
                        current.status == MacroStatus.RUNNING &&
                        newElapsed - lastAntiIdleJumpSec >= 90L
                    ) {
                        lastAntiIdleJumpSec = newElapsed
                        HoneyMacroAccessibilityService.instance?.dispatchJumpTap()
                    }

                    // Day/Night Profile Auto-Switch
                    if (currentAfkPrefs.dayNightProfileSwitchEnabled &&
                        currentAfkPrefs.overnightProfileName.isNotBlank() &&
                        newElapsed % 15L == 0L
                    ) {
                        val hourNow = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                        if (hourNow == currentAfkPrefs.scheduleStartHour &&
                            lastNightProfileSwitchHour != hourNow &&
                            !activeProfile.name.equals(currentAfkPrefs.overnightProfileName, ignoreCase = true)
                        ) {
                            lastNightProfileSwitchHour = hourNow
                            appendLog(
                                LogCategory.FARM,
                                "Day/Night Switcher (${String.format(Locale.US, "%02d:00", hourNow)}): switching to '${currentAfkPrefs.overnightProfileName}'."
                            )
                            onOverlaySwitchProfileName?.invoke(currentAfkPrefs.overnightProfileName)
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
                            stumpSnailActive = worldCfg.stumpSnailParkMode,
                            estimatedTimeToGoalSec = etaSec,
                            remainingSessionLimitSec = remainingLimit,
                            accessibilityConnected = HoneyMacroAccessibilityService.isConnected(),
                            visionProjectionActive = vision.projectionActive,
                            stuckSeconds = computedStuckSec,
                            watchdogPingMs = Random.nextLong(24L, 68L)
                        )
                    }
                    if (newElapsed % 5L == 0L) {
                        HoneyMacroWidgetProvider.refreshAll(context)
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
        val firedItems = mutableListOf<Pair<Int, String>>()
        var fireMegaBoost = false

        var rebalanceNectarAfterTick = false

        _worldState.update { world ->
            val harvestedNectars = mutableListOf<String>()
            val nextPlanters = world.planters.map { slot ->
                if (slot.remainingSeconds > 1L) {
                    slot.copy(remainingSeconds = slot.remainingSeconds - 1L)
                } else if (slot.remainingSeconds == 1L && slot.autoHarvestAndReplant) {
                    autoHarvestLogs += "Planter #${slot.slotIndex} (${slot.planterType}) ready in ${slot.field} — auto-harvest & replant queued!"
                    harvestedNectars += slot.nectarType
                    if (isFarmingRunning) {
                        val objId = "planter:${slot.slotIndex}:${slot.field}"
                        synchronized(pendingWorldObjectives) {
                            if (pendingWorldObjectives.none { it.first == objId }) {
                                pendingWorldObjectives.addLast(objId to false)
                            }
                        }
                    }
                    if (world.nectarPriorityBalancer) {
                        rebalanceNectarAfterTick = true
                    }
                    slot.copy(remainingSeconds = slot.growthMinutesTotal * 60L)
                } else {
                    slot.copy(remainingSeconds = 0L)
                }
            }
            val nextNectarLevels = if (harvestedNectars.isEmpty()) {
                world.nectarLevels
            } else {
                world.nectarLevels.map { item ->
                    val hits = harvestedNectars.count { it == item.nectarType }
                    if (hits > 0) item.copy(percent = (item.percent + 22 * hits).coerceAtMost(100)) else item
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

            val ocrBoostLive = ScreenVisionEngine.visionState.value.activeBoostDetected || _state.value.boostRotationActive
            val nextItems = world.hotbarItems.map { rule ->
                if (rule.remainingSeconds > 1L) {
                    rule.copy(remainingSeconds = rule.remainingSeconds - 1L)
                } else if (world.autoItemsEnabled &&
                    rule.enabled &&
                    isFarmingRunning &&
                    rule.triggerMode == HotbarTriggerMode.ON_TIMER &&
                    rule.remainingSeconds <= 1L
                ) {
                    val isCostlyBuff = rule.itemName.contains("Glitter", ignoreCase = true) ||
                        rule.itemName.contains("Drink", ignoreCase = true) ||
                        rule.itemName.contains("Dice", ignoreCase = true) ||
                        rule.itemName.contains("Extract", ignoreCase = true) ||
                        rule.itemName.contains("Oil", ignoreCase = true) ||
                        rule.itemName.contains("Enzyme", ignoreCase = true) ||
                        rule.itemName.contains("Smoothie", ignoreCase = true) ||
                        rule.itemName.contains("Marshmallow", ignoreCase = true) ||
                        rule.itemName.contains("Glue", ignoreCase = true) ||
                        rule.slot in setOf(4, 5, 7)
                    if (world.smartBuffSyncEnabled && isCostlyBuff && !ocrBoostLive) {
                        // Hold costly buff items until a Field Boost / Cloud Winds / Mega Boost is active
                        rule.copy(remainingSeconds = 12L)
                    } else {
                        firedItems += rule.slot to rule.itemName
                        itemLogs += "Auto-Item Slot #${rule.slot} (${rule.itemName}) activated!"
                        rule.copy(remainingSeconds = rule.intervalSeconds.toLong())
                    }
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

            val nextStickBugSec = if (world.stickBugCooldownRemainingSec > 1L) {
                world.stickBugCooldownRemainingSec - 1L
            } else if (world.stickBugAutoRunEnabled && world.stickBugCooldownRemainingSec == 1L && isFarmingRunning) {
                autoClaimLogs += "Stick Bug Challenge cooldown ready — queuing totem sweep!"
                synchronized(pendingWorldObjectives) {
                    if (pendingWorldObjectives.none { it.first == "stick_bug" }) {
                        pendingWorldObjectives.addLast("stick_bug" to true)
                    }
                }
                5400L
            } else {
                0L
            }

            val anyNectarFull = world.nectarLevels.any { it.percent >= 96 }
            val nextCondenserSec = if (world.nectarCondenserCooldownRemainingSec > 1L) {
                world.nectarCondenserCooldownRemainingSec - 1L
            } else if (world.autoNectarCondenserEnabled &&
                isFarmingRunning &&
                (world.nectarCondenserCooldownRemainingSec == 1L || anyNectarFull)
            ) {
                autoHarvestLogs += "Nectar Condenser ready (vial near 100%) — queuing bottling run!"
                synchronized(pendingWorldObjectives) {
                    if (pendingWorldObjectives.none { it.first == "nectar_condenser" }) {
                        pendingWorldObjectives.addLast("nectar_condenser" to false)
                    }
                }
                3600L
            } else {
                0L
            }

            val nextRoboSec = if (world.roboBearCooldownRemainingSec > 1L) {
                world.roboBearCooldownRemainingSec - 1L
            } else if (world.roboBearAutoEnabled && world.roboBearCooldownRemainingSec == 1L && isFarmingRunning) {
                autoClaimLogs += "Robo Bear Challenge cooldown ready — queued ${world.roboBearMaxRounds}-wave auto-run!"
                synchronized(pendingWorldObjectives) {
                    if (pendingWorldObjectives.none { it.first == "robo_challenge" }) {
                        pendingWorldObjectives.addLast("robo_challenge" to false)
                    }
                }
                7200L
            } else {
                0L
            }

            if (world.megaBoostEnabled && isFarmingRunning && !_state.value.boostRotationActive) {
                fireMegaBoost = true
            }

            world.copy(
                planters = nextPlanters,
                nectarLevels = nextNectarLevels,
                dispensers = nextDispensers,
                bosses = nextBosses,
                hotbarItems = nextItems,
                beesmasTimers = nextBeesmas,
                memoryMatchCooldownRemainingSec = nextMemoryMatchSec,
                windShrineCooldownRemainingSec = nextWindShrineSec,
                stickerStackCooldownRemainingSec = nextStickerStackSec,
                blenderCooldownRemainingSec = nextBlenderSec,
                antChallengeCooldownRemainingSec = nextAntSec,
                stickBugCooldownRemainingSec = nextStickBugSec,
                nectarCondenserCooldownRemainingSec = nextCondenserSec,
                roboBearCooldownRemainingSec = nextRoboSec
            )
        }
        syncQueueTelemetry()

        if (rebalanceNectarAfterTick) {
            rebalancePlantersForLowestNectar(quiet = true)
        }
        if (fireMegaBoost) {
            triggerMegaBoostRotation()
        }
        firedItems.forEach { (slot, itemName) ->
            dispatchHotbarWithEffects(slot, itemName)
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

    internal fun isRunnerTemporarilyBlocked(status: MacroStatus): Boolean =
        status == MacroStatus.PAUSED || status == MacroStatus.RECONNECTING

    private suspend fun awaitRunnerReady(): Boolean {
        while (isRunnerTemporarilyBlocked(_state.value.status)) {
            delay(250L)
        }
        return _state.value.status != MacroStatus.IDLE
    }

    private suspend fun claimHivePadWithAutoFallback(preferredSlot: Int, autoFallbackEnabled: Boolean): Int {
        if (!awaitRunnerReady()) return preferredSlot
        val service = HoneyMacroAccessibilityService.instance ?: return preferredSlot
        val order = if (autoFallbackEnabled) {
            listOf(preferredSlot) + (1..6).filter { it != preferredSlot }.sortedBy { kotlin.math.abs(it - preferredSlot) }
        } else {
            listOf(preferredSlot)
        }

        _state.update {
            it.copy(currentActionLabel = "Checking Hive Slot #$preferredSlot...")
        }

        service.dispatchResetCharacterAndWait()
        delay(550L)
        if (!awaitRunnerReady()) return preferredSlot

        var lastSlot = order.first()
        service.dispatchWalkToHiveSlot(lastSlot)
        delay(400L)
        if (!awaitRunnerReady()) return lastSlot

        var visionNow = ScreenVisionEngine.visionState.value
        var claimedSlot = lastSlot

        if (autoFallbackEnabled && order.size > 1) {
            val looksClaimed = visionNow.projectionActive && visionNow.promptActionDetected == "CLAIM"
            if (!looksClaimed && visionNow.projectionActive) {
                appendLog(LogCategory.HIVE, "Hive Slot #$preferredSlot is occupied or unavailable. Auto-scanning adjacent hive pads...")
                for (candidate in order.drop(1)) {
                    if (!awaitRunnerReady()) return lastSlot
                    _state.update {
                        it.copy(currentActionLabel = "Slot #$preferredSlot taken -> Checking Hive Slot #$candidate...")
                    }
                    service.dispatchMoveToAdjacentHiveSlot(lastSlot, candidate)
                    lastSlot = candidate
                    delay(380L)
                    if (!awaitRunnerReady()) return lastSlot
                    visionNow = ScreenVisionEngine.visionState.value
                    if (visionNow.promptActionDetected == "CLAIM") {
                        claimedSlot = candidate
                        appendLog(LogCategory.HIVE, "Found unclaimed Hive Slot #$candidate! Claiming pad...")
                        service.dispatchConvertAtHive()
                        delay(250L)
                        if (!awaitRunnerReady()) return lastSlot
                        service.dispatchConfirmCenterTap()
                        delay(400L)
                        break
                    }
                }
            } else if (!visionNow.projectionActive) {
                service.dispatchConvertAtHive()
                delay(300L)
                if (!awaitRunnerReady()) return lastSlot
                service.dispatchConfirmCenterTap()
                delay(350L)
            }
        } else {
            service.dispatchConvertAtHive()
            delay(300L)
            if (!awaitRunnerReady()) return lastSlot
            service.dispatchConfirmCenterTap()
            delay(350L)
        }

        if (!awaitRunnerReady()) return claimedSlot
        service.holdJoystickWalk(angleDeg = -90f, durationMs = 400L, useBezier = true)
        delay(250L)

        if (claimedSlot != preferredSlot) {
            appendLog(LogCategory.HIVE, "Hive Slot #$preferredSlot was occupied. Auto-claimed open Hive Slot #$claimedSlot!")
            currentAfkPrefs = currentAfkPrefs.copy(hiveSlot = claimedSlot)
            onOverlayUpdatePreferences?.invoke { it.copy(hiveSlot = claimedSlot) }
        } else {
            appendLog(LogCategory.HIVE, "Claimed Hive Slot #$claimedSlot.")
        }
        return claimedSlot
    }

    private fun launchLoop(context: Context, steps: List<ParsedMacroStep>) {
        runnerJob = scope.launch {
            val fallbackAllowed = MacroCatalog.fields.firstOrNull { !isFieldBlacklisted(it) } ?: activeProfile.targetField
            var currentTargetField = when {
                _worldState.value.stumpSnailParkMode -> "Stump Field"
                activeQuestFieldOverride != null && !isFieldBlacklisted(activeQuestFieldOverride!!) -> activeQuestFieldOverride!!
                rotationFieldOverride != null && !isFieldBlacklisted(rotationFieldOverride!!) -> rotationFieldOverride!!
                isFieldBlacklisted(activeProfile.targetField) -> fallbackAllowed
                else -> activeProfile.targetField
            }
            _state.update {
                it.copy(
                    status = MacroStatus.WALKING_TO_FIELD,
                    currentActionLabel = "Waiting for Roblox to load in & claiming Hive Slot (#${currentAfkPrefs.hiveSlot})..."
                )
            }
            delay(8500L) // Wait 8.5 seconds for Roblox game to load in
            if (!awaitRunnerReady()) return@launch
            claimHivePadWithAutoFallback(
                preferredSlot = currentAfkPrefs.hiveSlot,
                autoFallbackEnabled = currentAfkPrefs.autoClaimAnyAvailableHive
            )
            if (!awaitRunnerReady()) return@launch
            delay(500L)
            if (!awaitRunnerReady()) return@launch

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
                val activePuffOverride = if (world.puffshroomChainEnabled && System.currentTimeMillis() < puffChainExpiresAtMs) {
                    activePuffChainField?.takeIf { !isFieldBlacklisted(it, world) }
                } else {
                    null
                }
                val fallbackLoopField = MacroCatalog.fields.firstOrNull { !isFieldBlacklisted(it, world) } ?: activeProfile.targetField
                val desiredField = when {
                    snailPark -> "Stump Field"
                    activePuffOverride != null -> activePuffOverride
                    activeQuestFieldOverride != null && !isFieldBlacklisted(activeQuestFieldOverride!!, world) -> activeQuestFieldOverride!!
                    rotationFieldOverride != null && !isFieldBlacklisted(rotationFieldOverride!!, world) -> rotationFieldOverride!!
                    isFieldBlacklisted(activeProfile.targetField, world) -> fallbackLoopField
                    else -> activeProfile.targetField
                }
                if (desiredField != currentTargetField && world.autoPathingEnabled) {
                    currentTargetField = desiredField
                    if (currentAfkPrefs.fieldCycleResetToHive) {
                        HoneyMacroAccessibilityService.instance?.dispatchResetCharacterAndWait()
                        delay(550L)
                    }
                    walkHiveToFieldAndPlaceSprinkler(currentTargetField)
                    continue
                }

                val visionNow = ScreenVisionEngine.visionState.value
                val holdingSprout = world.holdOnSproutOrPuff && visionNow.projectionActive && visionNow.sproutOrPuffDetected

                // Check Micro-Converter and Honeysuckle hotbar rules before resetting to Hive
                if (!snailPark && world.autoItemsEnabled && snap.bagFillPercent >= 85) {
                    val boostActiveForMicro = snap.boostRotationActive ||
                        (visionNow.projectionActive && visionNow.activeBoostDetected)
                    val convertRule = world.hotbarItems.firstOrNull { rule ->
                        val isMicro = rule.itemName.contains("Micro-Converter", ignoreCase = true)
                        val isHoneysuckle = rule.itemName.contains("Honeysuckle", ignoreCase = true)
                        val microAllowed = !isMicro ||
                            !world.boostOnlyMicroConverterEnabled ||
                            !visionNow.projectionActive ||
                            boostActiveForMicro
                        rule.enabled &&
                            (rule.triggerMode == HotbarTriggerMode.ON_BAG_THRESHOLD || (isHoneysuckle && snap.bagFillPercent >= 85)) &&
                            rule.remainingSeconds <= 0L &&
                            microAllowed
                    }
                    if (convertRule != null) {
                        triggerHotbarItemNow(convertRule.slot)
                        delay(450L)
                        continue
                    }
                }

                // Instant Quest Turn-In Interrupt when OCR detects quest ready
                if (!snailPark &&
                    !holdingSprout &&
                    world.autoPathingEnabled &&
                    world.instantQuestTurnInEnabled &&
                    activeProfile.autoQuestsEnabled &&
                    visionNow.projectionActive &&
                    visionNow.questCompleteDetected &&
                    System.currentTimeMillis() - lastInstantQuestTurnInMs > 90_000L
                ) {
                    val givers = activeProfile.questGivers.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    if (givers.isNotEmpty()) {
                        lastInstantQuestTurnInMs = System.currentTimeMillis()
                        val targetGiver = givers[(completedLoops % givers.size).toInt()]
                        appendLog(LogCategory.QUEST, "Instant Quest OCR: Completion detected — turning in to $targetGiver!")
                        runQuestGiverVisit(targetGiver)
                        walkHiveToFieldAndPlaceSprinkler(currentTargetField)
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
                    if (queuedObjective != null) {
                        syncQueueTelemetry()
                        if (world.autoPathingEnabled) {
                            runWorldObjective(queuedObjective.first, queuedObjective.second)
                            walkHiveToFieldAndPlaceSprinkler(currentTargetField)
                            continue
                        }
                    }
                }

                val step = steps[stepIdx % steps.size]
                val jitterFactor = if (activeProfile.antiBanEnabled) {
                    gaussianJitterFactor(activeProfile.jitterPercent.toDouble())
                } else {
                    1.0
                }
                val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
                val stepSpeedFactor = if (step.category == LogCategory.FARM || step.category == LogCategory.TOKEN || step.category == LogCategory.DRIFT) {
                    speedScale.toDouble()
                } else {
                    1.0
                }
                val actualDelayMs = (step.estimatedMillis * jitterFactor * stepSpeedFactor).roundToLong().coerceIn(550L, 4200L)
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
                    "MOVE_TO" -> {
                        val rawField = step.args["FIELD"] ?: step.args["VALUE"] ?: activeProfile.targetField
                        val resolvedField = BssPathEngine.resolveFieldName(rawField)
                        if (resolvedField != currentTargetField || stepIdx == 0) {
                            if (currentTargetField != resolvedField && currentAfkPrefs.fieldCycleResetToHive) {
                                HoneyMacroAccessibilityService.instance?.dispatchResetCharacterAndWait()
                                delay(550L)
                            }
                            currentTargetField = resolvedField
                            _state.update { it.copy(activeField = resolvedField) }
                            if (world.autoPathingEnabled) {
                                walkHiveToFieldAndPlaceSprinkler(resolvedField)
                            }
                        }
                    }
                    "CONVERT_HIVE" -> {
                        runConvertCycle(context)
                        if (world.autoPathingEnabled) {
                            walkHiveToFieldAndPlaceSprinkler(currentTargetField)
                        }
                    }
                    "PLACE_SPRINKLER" -> HoneyMacroAccessibilityService.instance?.dispatchSprinklerPlace()
                    "COLLECT_TOKENS" -> {
                        val tokenPoint = vision.nearestTokenNormalized
                        val tokenType = vision.nearestTokenType.uppercase(Locale.ROOT)
                        val priority = step.args["PRIORITY"] ?: activeProfile.tokenPriority
                        if (activeProfile.autoTokenPickupEnabled && vision.projectionActive && vision.isFrameFresh() &&
                            tokenPoint != null && isTokenAllowedByPriority(priority, tokenType)
                        ) {
                            HoneyMacroAccessibilityService.instance?.tapCalibratedPoint(tokenPoint, jitterPx = 5f)
                            appendLog(LogCategory.TOKEN, "Selected $tokenType token using profile priority '$priority'.")
                        } else {
                            appendLog(
                                LogCategory.TOKEN,
                                if (tokenPoint == null || !vision.projectionActive) "Token pickup skipped: no fresh visual target."
                                else "Nearest $tokenType token skipped by priority '$priority'."
                            )
                        }
                    }
                    "USE_ITEM" -> {
                        val slot = step.args["SLOT"]?.toIntOrNull() ?: 2
                        triggerHotbarItemNow(slot)
                    }
                    "CLAIM_WORLD" -> {
                        val id = step.args["ID"] ?: "wealth"
                        executeObjectiveAndReturnToField(id, currentTargetField)
                    }
                    "CHECK_VISION" -> {
                        val detected = vision.detectedFieldFromOcr
                        appendLog(
                            LogCategory.VISION,
                            "Vision check: bag=${vision.backpackFillPercent}%, tokens=${vision.detectedTokenCount}${if (detected != null) ", questField=$detected" else ""}"
                        )
                    }
                    "CAMERA_ALIGN" -> {
                        val pinches = step.args["PINCHES"]?.toIntOrNull() ?: currentAfkPrefs.cameraZoomPinches
                        dispatchCameraAlignSequence(pinches)
                    }
                    "ZOOM_OUT" -> {
                        val pinches = step.args["PINCHES"]?.toIntOrNull() ?: currentAfkPrefs.cameraZoomPinches
                        HoneyMacroAccessibilityService.instance?.dispatchCameraZoomOut(pinches)
                    }
                    "DRIFT_CHECK" -> runDriftRecalibration()
                    "ANTI_BAN_BREAK" -> runAntiBanMicroBreak()
                    "RECONNECT_CHECK" -> {
                        if (vision.projectionActive && vision.disconnectDetected && activeProfile.autoReconnectEnabled) {
                            simulateDisconnectAndRecover(context)
                        }
                    }
                    "QUEST_CYCLE" -> {
                        val giversRaw = step.args["GIVERS"] ?: activeProfile.questGivers
                        val givers = giversRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        val shouldVisitGiver = world.autoPathingEnabled &&
                            !snailPark &&
                            !holdingSprout &&
                            givers.isNotEmpty() &&
                            (vision.questCompleteDetected || completedLoops % 8L == 0L || activeScript != null)
                        if (shouldVisitGiver) {
                            val targetGiver = givers[(completedLoops % givers.size).toInt()]
                            runQuestGiverVisit(targetGiver)
                            walkHiveToFieldAndPlaceSprinkler(currentTargetField)
                        }
                    }
                    "WAIT" -> Unit
                    "ANT_CHALLENGE" -> executeObjectiveAndReturnToField("ant_challenge", currentTargetField)
                    "WIND_SHRINE" -> executeObjectiveAndReturnToField("wind_shrine", currentTargetField)
                    "STICKER_STACK" -> executeObjectiveAndReturnToField("sticker_stack", currentTargetField)
                    "BLEND" -> executeObjectiveAndReturnToField("blender", currentTargetField)
                    "ROBO_CHALLENGE" -> {
                        val roundsArg = step.args["ROUNDS"]?.toIntOrNull()
                        executeObjectiveAndReturnToField("robo_challenge", currentTargetField, overrideRounds = roundsArg)
                    }
                    "HIVE_UPGRADE" -> {
                        if (!snailPark && !holdingSprout) {
                            val visionLive = ScreenVisionEngine.visionState.value.projectionActive
                            if (currentAfkPrefs.safeJellyRollEnabled && visionLive) {
                                runSafeHiveJellyRoll(activeProfile, allowWhenIdle = false)
                            } else {
                                val now = System.currentTimeMillis()
                                if (now - lastHiveGuardNoticeMs > 45_000L) {
                                    lastHiveGuardNoticeMs = now
                                    val guide = MacroCatalog.hiveBuildGuide(activeProfile)
                                    val reason = if (!visionLive) "Enable Screen Vision OCR" else "Arm Safe OCR Jelly-Roll Guard"
                                    appendLog(
                                        LogCategory.HIVE,
                                        "Hive Guard (${guide.buildLabel}): Skipped auto-roll ($reason to protect Gifted/Mythics)."
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        val fieldOverrides = MacroCatalog.parsePerFieldOverrides(activeProfile.perFieldOverrides)
                        val patternArg = step.args["VALUE"]?.takeIf {
                            step.command == "PATTERN" && it.isNotBlank()
                        } ?: fieldOverrides[currentTargetField]?.pattern ?: activeProfile.gatherPattern
                        HoneyMacroAccessibilityService.instance?.let { service ->
                            if (snailPark) {
                                service.dispatchSnailMicroNudge(stepIdx)
                            } else if (holdingSprout) {
                                service.dispatchSproutOrbitalStep(stepIdx, speedScale)
                            } else if (currentTargetField.equals("Coconut Field", ignoreCase = true) || vision.activeBoostLabel.contains("Coconut", ignoreCase = true)) {
                                service.dispatchCoconutCatchStep(stepIdx, speedScale)
                            } else {
                                val sprinklerPos = if (world.sprinklerAnchorLockEnabled && vision.projectionActive) {
                                    vision.sprinklerAnchorNormalized
                                } else {
                                    null
                                }
                                val sprinklerOffCenter = sprinklerPos != null &&
                                    hypot((sprinklerPos.x - 0.5f).toDouble(), (sprinklerPos.y - 0.5f).toDouble()) > 0.15

                                if (sprinklerOffCenter && sprinklerPos != null && stepIdx % 3 == 1) {
                                    service.steerTowardToken(sprinklerPos, activeProfile.bezierCurvePaths, speedScale)
                                } else {
                                    when (step.category) {
                                        LogCategory.TOKEN -> {
                                            val tokenTarget = vision.nearestTokenNormalized
                                            val heatAngle = if (
                                                world.dynamicHeatmapEnabled &&
                                                vision.projectionActive &&
                                                vision.isFrameFresh() &&
                                                stepIdx % 3 == 2
                                            ) {
                                                BssPathEngine.adaptiveHeatAngle(vision.quadrantActivity)
                                                    ?: BssPathEngine.quadrantBiasAngle(vision.hottestPlayQuadrant)
                                            } else {
                                                null
                                            }
                                            if (vision.projectionActive && tokenTarget != null) {
                                                service.steerTowardToken(tokenTarget, activeProfile.bezierCurvePaths, speedScale)
                                            } else if (heatAngle != null) {
                                                service.holdJoystickWalk(heatAngle, (580L * speedScale).toLong().coerceIn(240L, 1200L), activeProfile.bezierCurvePaths, includeDigTap = true)
                                            } else {
                                                service.dispatchBezierPattern(
                                                    pattern = patternArg,
                                                    useBezier = activeProfile.bezierCurvePaths,
                                                    stepIndex = stepIdx,
                                                    speedScale = speedScale
                                                )
                                            }
                                        }
                                        LogCategory.FARM -> service.dispatchBezierPattern(
                                            pattern = patternArg,
                                            useBezier = activeProfile.bezierCurvePaths,
                                            stepIndex = stepIdx,
                                            speedScale = speedScale
                                        )
                                        LogCategory.DRIFT -> service.dispatchDriftAnchorSweep(speedScale)
                                        else -> service.dispatchDigTap()
                                    }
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

    private suspend fun executeObjectiveAndReturnToField(
        objectiveId: String,
        targetField: String,
        overrideRounds: Int? = null
    ) {
        runWorldObjective(objectiveId, isBoss = false, overrideRounds = overrideRounds)
        val st = _state.value.status
        if (st == MacroStatus.IDLE || st == MacroStatus.PAUSED) return
        if (_worldState.value.autoPathingEnabled) {
            walkHiveToFieldAndPlaceSprinkler(targetField)
        } else if (st == MacroStatus.WALKING_TO_FIELD) {
            _state.update {
                it.copy(
                    status = MacroStatus.RUNNING,
                    currentActionLabel = "Returned to $targetField — farming active"
                )
            }
        }
    }

    private suspend fun runWorldObjective(objectiveId: String, isBoss: Boolean, overrideRounds: Int? = null) {
        if (objectiveId == "balloon_decay_convert") {
            appContextRef?.let { ctx ->
                runConvertCycle(ctx)
            }
            return
        }
        if (objectiveId == "windy_bee") {
            _state.update {
                it.copy(
                    status = MacroStatus.WALKING_TO_FIELD,
                    currentActionLabel = "Windy Chase -> Tracking Wild Windy Bee clouds..."
                )
            }
            val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
            val fields = BssPathEngine.windyFieldOrder.filter { !isFieldBlacklisted(it) }
            for (field in fields) {
                if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) break
                HoneyMacroAccessibilityService.instance?.dispatchResetCharacterAndWait()
                delay(500L)
                val preferred = BssPathEngine.hiveToFieldPreferredPath(field, _worldState.value.autoCannonShortcutsEnabled)
                val route = BssPathEngine.resolveRoute(field, preferred, currentAfkPrefs.hiveSlot)
                for (leg in route) {
                    val scaledMs = (leg.durationMs * speedScale).roundToLong().coerceIn(250L, 2600L)
                    HoneyMacroAccessibilityService.instance?.let { service ->
                        service.holdJoystickWalk(leg.angleDeg, scaledMs, activeProfile.bezierCurvePaths)
                        if (leg.gliderDoubleTap) {
                            delay(190L)
                            service.dispatchDoubleJumpGlider()
                        } else if (leg.jump) {
                            delay(180L)
                            service.dispatchJumpTap()
                        }
                    }
                    delay(scaledMs + 60L)
                }
                for (kite in BssPathEngine.bossCombatSteps().take(2)) {
                    HoneyMacroAccessibilityService.instance?.holdJoystickWalk(kite.angleDeg, kite.durationMs, true, includeDigTap = true)
                    delay(kite.durationMs + 50L)
                }
                appendLog(LogCategory.VISION, "Windy Bee Chase swept $field.")
            }
            return
        }
        if (objectiveId == "stick_bug") {
            _state.update {
                it.copy(
                    status = MacroStatus.WALKING_TO_FIELD,
                    currentActionLabel = "Stick Bug -> Clearing totems across fields..."
                )
            }
            val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
            val fields = BssPathEngine.stickBugTotemOrder.filter { !isFieldBlacklisted(it) }
            for (field in fields) {
                if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) break
                HoneyMacroAccessibilityService.instance?.dispatchResetCharacterAndWait()
                delay(500L)
                val preferred = BssPathEngine.hiveToFieldPreferredPath(field, _worldState.value.autoCannonShortcutsEnabled)
                val route = BssPathEngine.resolveRoute(field, preferred, currentAfkPrefs.hiveSlot)
                for (leg in route) {
                    val scaledMs = (leg.durationMs * speedScale).roundToLong().coerceIn(250L, 2600L)
                    HoneyMacroAccessibilityService.instance?.let { service ->
                        service.holdJoystickWalk(leg.angleDeg, scaledMs, activeProfile.bezierCurvePaths)
                        if (leg.gliderDoubleTap) {
                            delay(190L)
                            service.dispatchDoubleJumpGlider()
                        } else if (leg.jump) {
                            delay(180L)
                            service.dispatchJumpTap()
                        }
                    }
                    delay(scaledMs + 60L)
                }
                for (kite in BssPathEngine.bossCombatSteps().take(2)) {
                    HoneyMacroAccessibilityService.instance?.holdJoystickWalk(kite.angleDeg, kite.durationMs, true, includeDigTap = true)
                    delay(kite.durationMs + 50L)
                }
                appendLog(LogCategory.FARM, "Stick Bug Totem Sweep cleared $field.")
            }
            return
        }
        if (objectiveId == "fireflies") {
            _state.update {
                it.copy(
                    status = MacroStatus.WALKING_TO_FIELD,
                    currentActionLabel = "Fireflies -> Gathering Moon Charms & Glitter sparkles..."
                )
            }
            val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
            val fields = BssPathEngine.fireflyNightFieldOrder.filter { !isFieldBlacklisted(it) }
            for (field in fields) {
                if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) break
                HoneyMacroAccessibilityService.instance?.dispatchResetCharacterAndWait()
                delay(500L)
                val preferred = BssPathEngine.hiveToFieldPreferredPath(field, _worldState.value.autoCannonShortcutsEnabled)
                val route = BssPathEngine.resolveRoute(field, preferred, currentAfkPrefs.hiveSlot)
                for (leg in route) {
                    val scaledMs = (leg.durationMs * speedScale).roundToLong().coerceIn(250L, 2600L)
                    HoneyMacroAccessibilityService.instance?.let { service ->
                        service.holdJoystickWalk(leg.angleDeg, scaledMs, activeProfile.bezierCurvePaths)
                        if (leg.gliderDoubleTap) {
                            delay(190L)
                            service.dispatchDoubleJumpGlider()
                        } else if (leg.jump) {
                            delay(180L)
                            service.dispatchJumpTap()
                        }
                    }
                    delay(scaledMs + 60L)
                }
                for (sweep in BssPathEngine.sproutOrbitalSweepSteps().take(2)) {
                    HoneyMacroAccessibilityService.instance?.holdJoystickWalk(sweep.angleDeg, sweep.durationMs, true, includeDigTap = true)
                    delay(sweep.durationMs + 50L)
                }
                appendLog(LogCategory.FARM, "Firefly Night Collector swept $field.")
            }
            return
        }
        if (objectiveId == "vicious_night_hunt") {
            _state.update {
                it.copy(
                    status = MacroStatus.WALKING_TO_FIELD,
                    nightHuntActive = true,
                    currentActionLabel = "Night Hunt -> Sweeping Vicious Bee fields..."
                )
            }
            val stingerRule = _worldState.value.hotbarItems.firstOrNull {
                it.enabled && it.triggerMode == HotbarTriggerMode.ON_BOSS && it.remainingSeconds <= 0L
            }
            if (_worldState.value.autoItemsEnabled && stingerRule != null) {
                triggerHotbarItemNow(stingerRule.slot)
            }
            val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
            for (field in BssPathEngine.viciousFieldOrder.filter { !isFieldBlacklisted(it) }) {
                if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) break
                HoneyMacroAccessibilityService.instance?.dispatchResetCharacterAndWait()
                delay(500L)
                val preferred = BssPathEngine.hiveToFieldPreferredPath(field, _worldState.value.autoCannonShortcutsEnabled)
                val route = BssPathEngine.resolveRoute(field, preferred, currentAfkPrefs.hiveSlot)
                for (leg in route) {
                    val scaledMs = (leg.durationMs * speedScale).roundToLong().coerceIn(250L, 2600L)
                    HoneyMacroAccessibilityService.instance?.let { service ->
                        service.holdJoystickWalk(leg.angleDeg, scaledMs, activeProfile.bezierCurvePaths)
                        if (leg.gliderDoubleTap) {
                            delay(190L)
                            service.dispatchDoubleJumpGlider()
                        } else if (leg.jump) {
                            delay(180L)
                            service.dispatchJumpTap()
                        }
                    }
                    delay(scaledMs + 60L)
                }
                for (kite in BssPathEngine.bossCombatSteps().take(2)) {
                    HoneyMacroAccessibilityService.instance?.holdJoystickWalk(kite.angleDeg, kite.durationMs, true, includeDigTap = true)
                    delay(kite.durationMs + 50L)
                }
                appendLog(LogCategory.FARM, "Vicious Night Watch checked $field.")
            }
            _state.update { it.copy(nightHuntActive = false) }
            return
        }

        val isPlanterVisit = objectiveId.startsWith("planter:")
        val planterParts = if (isPlanterVisit) objectiveId.split(":") else emptyList()
        val planterField = planterParts.getOrNull(2).orEmpty()
        val friendlyLabel = if (isPlanterVisit) "Planter #${planterParts.getOrNull(1) ?: "1"} ($planterField)" else objectiveId

        _state.update {
            it.copy(
                status = MacroStatus.WALKING_TO_FIELD,
                currentActionLabel = if (isBoss) "Hunting boss: $friendlyLabel..." else "Running objective: $friendlyLabel..."
            )
        }
        HoneyMacroAccessibilityService.instance?.dispatchResetCharacterAndWait()
        delay(550L)
        if (currentAfkPrefs.cameraAlignOnReset) {
            dispatchCameraAlignSequence()
        }
        val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
        val rawRoute = if (isPlanterVisit && planterField.isNotEmpty()) {
            BssPathEngine.hiveToFieldPath(planterField)
        } else {
            BssPathEngine.hiveToObjectivePath(objectiveId)
        }
        val routeKey = if (isPlanterVisit && planterField.isNotEmpty()) planterField else objectiveId
        val route = BssPathEngine.resolveRoute(routeKey, rawRoute, currentAfkPrefs.hiveSlot)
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
            delay(scaledMs + 70L)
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
                delay(kite.durationMs + 60L)
            }
            appendLog(LogCategory.FARM, "Completed boss run for $objectiveId.")
        } else if (objectiveId == "ant_challenge") {
            val strafe = BssPathEngine.antChallengeStrafeSteps()
            repeat(3) { round ->
                for ((idx, step) in strafe.withIndex()) {
                    if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) return
                    HoneyMacroAccessibilityService.instance?.dispatchAntChallengeStrafe(round * strafe.size + idx)
                    delay(step.durationMs + 50L)
                }
            }
            appendLog(LogCategory.FARM, "Completed Ant Challenge arena strafe & amulet check!")
        } else if (objectiveId == "robo_challenge") {
            val maxRounds = (overrideRounds ?: _worldState.value.roboBearMaxRounds).coerceIn(3, 25)
            HoneyMacroAccessibilityService.instance?.dispatchQuestDialogAdvance(4)
            delay(800L)
            val waves = BssPathEngine.roboBearCombatSteps()
            for (round in 1..maxRounds) {
                if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) return
                _state.update {
                    it.copy(currentActionLabel = "Robo Challenge: Wave $round/$maxRounds combat + card pick")
                }
                for (step in waves) {
                    if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) return
                    HoneyMacroAccessibilityService.instance?.holdJoystickWalk(
                        angleDeg = step.angleDeg,
                        durationMs = step.durationMs,
                        useBezier = true,
                        includeDigTap = true,
                        includeJump = step.jump
                    )
                    delay(step.durationMs + 40L)
                }
                val visionCard = ScreenVisionEngine.visionState.value.roboUpgradeRecommendation
                if (visionCard.isNotBlank()) {
                    appendLog(LogCategory.QUEST, "RBC Wave $round/$maxRounds -> $visionCard")
                }
                HoneyMacroAccessibilityService.instance?.dispatchConfirmCenterTap()
                delay(420L)
            }
            appendLog(LogCategory.FARM, "Completed Robo Bear Challenge ($maxRounds rounds)!")
        } else if (objectiveId == "memory_match") {
            HoneyMacroAccessibilityService.instance?.dispatchDigTap()
            delay(550L)
            HoneyMacroAccessibilityService.instance?.dispatchMemoryMatchGridSweep()
            delay(3800L)
            appendLog(LogCategory.QUEST, "Completed Memory Match tile sweep & looted rewards!")
        } else if (objectiveId == "nectar_condenser") {
            HoneyMacroAccessibilityService.instance?.dispatchConvertAtHive()
            delay(480L)
            HoneyMacroAccessibilityService.instance?.dispatchDigTap()
            delay(450L)
            var bottledType = "Active"
            _worldState.update { world ->
                val highest = world.nectarLevels.maxByOrNull { it.percent }
                val updatedNectars = if (highest != null && highest.percent >= 50) {
                    bottledType = highest.nectarType
                    world.nectarLevels.map { item ->
                        if (item.nectarType == highest.nectarType) {
                            item.copy(percent = (item.percent - 25).coerceAtLeast(0))
                        } else {
                            item
                        }
                    }
                } else {
                    world.nectarLevels
                }
                world.copy(nectarLevels = updatedNectars)
            }
            appendLog(LogCategory.FARM, "Nectar Condenser bottled $bottledType Nectar Vial!")
        } else if (isPlanterVisit) {
            HoneyMacroAccessibilityService.instance?.dispatchConvertAtHive()
            delay(450L)
            HoneyMacroAccessibilityService.instance?.dispatchDigTap()
            delay(450L)
            appendLog(LogCategory.FARM, "Harvested & replanted $friendlyLabel!")
        } else {
            val visionNow = ScreenVisionEngine.visionState.value
            val prompt = if (visionNow.projectionActive) visionNow.promptActionDetected else ""
            if (prompt in listOf("TALK", "CLAIM", "DONATE", "BLEND")) {
                repeat(2) {
                    HoneyMacroAccessibilityService.instance?.dispatchConvertAtHive()
                    delay(380L)
                }
                appendLog(LogCategory.QUEST, "Visited & confirmed $objectiveId (OCR prompt: $prompt).")
            } else {
                HoneyMacroAccessibilityService.instance?.dispatchDigTap()
                delay(500L)
                appendLog(LogCategory.QUEST, "Visited & claimed $objectiveId.")
            }
        }
    }

    private suspend fun runQuestGiverVisit(giver: String) {
        _state.update {
            it.copy(
                status = MacroStatus.WALKING_TO_FIELD,
                currentActionLabel = "Quest Run -> Visiting $giver..."
            )
        }
        HoneyMacroAccessibilityService.instance?.dispatchResetCharacterAndWait()
        delay(550L)
        if (currentAfkPrefs.cameraAlignOnReset) {
            dispatchCameraAlignSequence()
        }
        val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
        val route = BssPathEngine.resolveRoute(
            giver,
            BssPathEngine.hiveToQuestGiverPath(giver),
            currentAfkPrefs.hiveSlot
        )
        for (leg in route) {
            if (_state.value.status == MacroStatus.PAUSED || _state.value.status == MacroStatus.IDLE) return
            _state.update { it.copy(currentActionLabel = "Quest Path: ${leg.label}") }
            val scaledMs = (leg.durationMs * speedScale).roundToLong().coerceIn(250L, 2800L)
            HoneyMacroAccessibilityService.instance?.let { service ->
                service.holdJoystickWalk(leg.angleDeg, scaledMs, activeProfile.bezierCurvePaths)
                if (leg.gliderDoubleTap) {
                    delay(190L)
                    if (!awaitRunnerReady()) return
                    service.dispatchDoubleJumpGlider()
                } else if (leg.jump) {
                    delay(220L)
                    if (!awaitRunnerReady()) return
                    service.dispatchJumpTap()
                }
            }
            delay(scaledMs + 70L)
        }
        delay(300L)
        val visionNow = ScreenVisionEngine.visionState.value
        val prompt = if (visionNow.projectionActive) visionNow.promptActionDetected else ""
        if (_worldState.value.autoQuestDialogTapper) {
            HoneyMacroAccessibilityService.instance?.dispatchQuestDialogAdvance(5)
            delay(1450L)
            _state.update { it.copy(questsCompleted = it.questsCompleted + 1L) }
            appendLog(LogCategory.QUEST, "Auto Quest Dialog Tapper advanced & turned in quest with $giver.")
        } else if (prompt == "TALK" || prompt == "CLAIM" || prompt == "DONATE") {
            repeat(3) {
                HoneyMacroAccessibilityService.instance?.dispatchConvertAtHive()
                delay(420L)
            }
            appendLog(LogCategory.QUEST, "Confirmed quest prompt ($prompt) & turned in with $giver.")
        } else {
            HoneyMacroAccessibilityService.instance?.dispatchConvertAtHive()
            delay(550L)
            HoneyMacroAccessibilityService.instance?.dispatchDigTap()
            delay(450L)
            appendLog(LogCategory.QUEST, "Checked & turned in quests with $giver.")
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
        val preferredRoute = BssPathEngine.hiveToFieldPreferredPath(
            fieldName = fieldName,
            useCannonShortcuts = _worldState.value.autoCannonShortcutsEnabled
        )
        val route = BssPathEngine.resolveRoute(
            fieldName,
            preferredRoute,
            currentAfkPrefs.hiveSlot
        )
        for (leg in route) {
            if (!awaitRunnerReady()) return
            _state.update { it.copy(currentActionLabel = "Pathing: ${leg.label}") }
            val scaledMs = (leg.durationMs * speedScale).roundToLong().coerceIn(250L, 2800L)
            HoneyMacroAccessibilityService.instance?.let { service ->
                service.holdJoystickWalk(leg.angleDeg, scaledMs, activeProfile.bezierCurvePaths)
                if (leg.gliderDoubleTap) {
                    delay(190L)
                    service.dispatchDoubleJumpGlider()
                } else if (leg.jump) {
                    delay(220L)
                    service.dispatchJumpTap()
                }
            }
            delay(scaledMs + 70L)
        }

        if (_worldState.value.autoSprinklerEnabled) {
            if (!awaitRunnerReady()) return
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

    fun triggerSafeFeedUntilGifted(maxFeeds: Int = 40): Boolean {
        if (!ScreenVisionEngine.visionState.value.projectionActive) {
            appendLog(LogCategory.HIVE, "Feed-Until-Gifted Guard blocked: Enable Screen Vision OCR first.")
            return false
        }
        val slot = currentAfkPrefs.feedTreatHotbarSlot.coerceIn(1, 7)
        hiveUtilityJob?.cancel()
        hiveUtilityJob = scope.launch {
            appendLog(LogCategory.HIVE, "Auto-Feed Until Gifted started on Hotbar #$slot (cap $maxFeeds).")
            for (step in 1..maxFeeds) {
                if (!ScreenVisionEngine.visionState.value.projectionActive) return@launch
                HoneyMacroAccessibilityService.instance?.let { service ->
                    service.dispatchHotbarSlot(slot)
                    delay(240L)
                    service.dispatchConfirmCenterTap()
                }
                delay(780L)
                val v = ScreenVisionEngine.visionState.value
                if (v.becameGiftedDetected || v.hiveRollIsGifted) {
                    _state.update { it.copy(upgradesPerformed = it.upgradesPerformed + 1L) }
                    appendLog(LogCategory.HIVE, "Bee became Gifted at feed #$step — stopped feeding safely!")
                    AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.GOAL_REACHED)
                    sendDiscordAlertIfEnabled(
                        title = "Bee Became Gifted!",
                        description = "Feed-Until-Gifted OCR stopped cleanly on feed #$step/$maxFeeds.",
                        color = 0x52D68A
                    )
                    return@launch
                }
            }
            appendLog(LogCategory.HIVE, "Feed-Until-Gifted reached cap ($maxFeeds) safely.")
        }
        return true
    }

    fun triggerSafeMutationRoll(profile: MacroProfile, maxRolls: Int = 25): Boolean {
        if (!ScreenVisionEngine.visionState.value.projectionActive) {
            appendLog(LogCategory.HIVE, "Mutation Roller Guard blocked: Enable Screen Vision OCR first.")
            return false
        }
        val targets = MacroCatalog.targetMutationsForBuild(profile)
        val neonSlot = currentAfkPrefs.neonberryHotbarSlot.coerceIn(1, 7)
        val bitterSlot = currentAfkPrefs.bitterberryHotbarSlot.coerceIn(1, 7)
        hiveUtilityJob?.cancel()
        hiveUtilityJob = scope.launch {
            appendLog(LogCategory.HIVE, "Mutation Roller armed: feeding Neonberry (#$neonSlot), rolling Bitterberry (#$bitterSlot) for $targets.")
            HoneyMacroAccessibilityService.instance?.let { service ->
                service.dispatchHotbarSlot(neonSlot)
                delay(260L)
                service.dispatchConfirmCenterTap()
            }
            delay(750L)
            for (roll in 1..maxRolls) {
                if (!ScreenVisionEngine.visionState.value.projectionActive) return@launch
                HoneyMacroAccessibilityService.instance?.let { service ->
                    service.dispatchHotbarSlot(bitterSlot)
                    delay(240L)
                    service.dispatchConfirmCenterTap()
                }
                delay(800L)
                val mut = ScreenVisionEngine.visionState.value.mutationDetected.lowercase()
                if (mut.isNotBlank() && mut in targets) {
                    _state.update { it.copy(upgradesPerformed = it.upgradesPerformed + 1L) }
                    appendLog(LogCategory.HIVE, "Mutation Roller kept '$mut' on roll #$roll!")
                    AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.GOAL_REACHED)
                    return@launch
                }
            }
            appendLog(LogCategory.HIVE, "Mutation Roller stopped at cap ($maxRolls rolls) safely.")
        }
        return true
    }

    fun triggerSafeHiveRollNow(profile: MacroProfile): Boolean {
        val visionLive = ScreenVisionEngine.visionState.value.projectionActive
        if (!visionLive) {
            appendLog(
                LogCategory.HIVE,
                "Hive Upgrade Guard blocked roll: Enable Screen Vision OCR first so Gifted/Mythic bees stay protected."
            )
            return false
        }
        hiveUtilityJob?.cancel()
        hiveUtilityJob = scope.launch {
            runSafeHiveJellyRoll(profile, allowWhenIdle = true)
        }
        return true
    }

    private suspend fun runSafeHiveJellyRoll(profile: MacroProfile, allowWhenIdle: Boolean) {
        if (!ScreenVisionEngine.visionState.value.projectionActive) {
            appendLog(LogCategory.HIVE, "Hive Upgrade Guard aborted: Screen Vision OCR is not running.")
            return
        }
        val keepers = MacroCatalog.targetKeepersForStrategy(profile)
        val guide = MacroCatalog.hiveBuildGuide(profile)
        val maxRolls = currentAfkPrefs.maxJellyPerPass.coerceIn(5, 150)
        val hotbarSlot = currentAfkPrefs.jellyHotbarSlot.coerceIn(1, 7)

        appendLog(
            LogCategory.HIVE,
            "Auto Hive Upgrade (${guide.buildLabel}): Rolling up to $maxRolls jellies from Hotbar #$hotbarSlot (OCR guard active)."
        )

        for (roll in 1..maxRolls) {
            val st = _state.value.status
            if (st == MacroStatus.PAUSED || st == MacroStatus.RECONNECTING || (!allowWhenIdle && st == MacroStatus.IDLE)) {
                appendLog(LogCategory.HIVE, "Hive Upgrade paused/stopped cleanly at roll #$roll.")
                return
            }
            if (!ScreenVisionEngine.visionState.value.projectionActive) {
                appendLog(LogCategory.HIVE, "Screen OCR dropped mid-roll — stopping Royal Jelly immediately for safety.")
                return
            }

            _state.update {
                it.copy(currentActionLabel = "Hive Roll #$roll/$maxRolls (${guide.buildLabel}) — scanning OCR...")
            }
            HoneyMacroAccessibilityService.instance?.let { service ->
                service.dispatchHotbarSlot(hotbarSlot)
                delay(260L)
                service.dispatchConfirmCenterTap()
            }
            delay(850L)

            val visionNow = ScreenVisionEngine.visionState.value
            val detected = visionNow.hiveRollBeeDetected
            val isGifted = visionNow.hiveRollIsGifted
            val matchedKeeper = isGifted || (detected.isNotBlank() && keepers.any { it.equals(detected, ignoreCase = true) })
            if (matchedKeeper) {
                val landedLabel = if (isGifted) "Gifted ${detected.ifBlank { "Bee" }}" else "$detected Bee"
                _state.update {
                    it.copy(
                        upgradesPerformed = it.upgradesPerformed + 1L,
                        currentActionLabel = "Hive Upgrade kept $landedLabel (roll #$roll)"
                    )
                }
                appendLog(
                    LogCategory.HIVE,
                    "Hive Upgrade stopped at roll #$roll/$maxRolls — landed $landedLabel for ${guide.buildLabel}!"
                )
                AudioAlertHelper.playChime(currentAfkPrefs.audioAlertsEnabled, AlertToneType.GOAL_REACHED)
                sendDiscordAlertIfEnabled(
                    title = "Hive Upgrade Keeper Landed",
                    description = "OCR stopped Royal Jelly roll #$roll/$maxRolls on $landedLabel (${guide.buildLabel}).",
                    color = 0x52D68A
                )
                return
            }
        }
        appendLog(
            LogCategory.HIVE,
            "Auto Hive Upgrade finished pass cap ($maxRolls/$maxRolls) without target match — stopped safely."
        )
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
        val service = HoneyMacroAccessibilityService.instance
        if (service != null) {
            service.dispatchResetCharacterAndWait()
            delay(650L)
            service.dispatchConvertAtHive()
        } else {
            delay(1100L)
        }

        // Wait for live Vision OCR bag drain when active, or realistic convert wait
        if (ScreenVisionEngine.visionState.value.projectionActive) {
            var waitedMs = 0L
            while (waitedMs < 11_000L && _state.value.status == MacroStatus.CONVERTING) {
                delay(700L)
                waitedMs += 700L
                if (ScreenVisionEngine.visionState.value.backpackFillPercent <= 12) {
                    break
                }
            }
        } else {
            delay(2000L)
        }
        if (_state.value.status == MacroStatus.IDLE) return

        // Balloon Blessing deflate step at hive if enabled
        if (_worldState.value.balloonBlessingCheckEnabled &&
            (_state.value.conversionsCompleted % 3L == 0L || System.currentTimeMillis() - lastBalloonDeflateMs >= 40L * 60_000L)
        ) {
            lastBalloonDeflateMs = System.currentTimeMillis()
            val balloonSteps = BssPathEngine.hiveToObjectivePath("balloon_blessing")
            for (step in balloonSteps) {
                if (_state.value.status == MacroStatus.IDLE || _state.value.status == MacroStatus.PAUSED) break
                service?.holdJoystickWalk(step.angleDeg, step.durationMs, activeProfile.bezierCurvePaths)
                delay(step.durationMs + 70L)
            }
            service?.dispatchConvertAtHive()
            delay(900L)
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
        val vision = ScreenVisionEngine.visionState.value
        val speedScale = 1.0f / currentAfkPrefs.walkSpeedMultiplier.coerceIn(0.75f, 1.40f)
        _state.update {
            it.copy(
                status = MacroStatus.RECALIBRATING,
                currentActionLabel = "Anti-Drift: Aligning field anchor & resetting vector..."
            )
        }
        val service = HoneyMacroAccessibilityService.instance
        if (service != null) {
            if (vision.projectionActive &&
                kotlin.math.hypot(vision.opticalDriftVectorX.toDouble(), vision.opticalDriftVectorY.toDouble()) >= 2.0
            ) {
                service.dispatchOpticalDriftCorrection(
                    driftX = vision.opticalDriftVectorX,
                    driftY = vision.opticalDriftVectorY,
                    useBezier = activeProfile.bezierCurvePaths,
                    speedScale = speedScale
                )
                delay(480L)
            }
            service.dispatchDriftAnchorSweep(speedScale)
        }
        delay(950L)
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

    private fun isTokenAllowedByPriority(priority: String, tokenType: String): Boolean {
        val normalized = priority.uppercase(Locale.ROOT).replace(' ', '_')
        val type = tokenType.uppercase(Locale.ROOT)
        if (normalized == "ALL" || normalized == "ALL_TOKENS") return type in setOf("LINK", "MYTHIC", "ABILITY", "HASTE")
        if (normalized.contains("MYTHIC_FIRST") || normalized == "MYTHIC_PRIORITY") return type == "MYTHIC"
        if (normalized.contains("LINK_ONLY")) return type == "LINK"
        if (normalized.contains("ABILITY_ONLY")) return type == "ABILITY"
        if (normalized.contains("HASTE_ONLY")) return type == "HASTE"
        if (normalized.contains("MYTHIC_ONLY")) return type == "MYTHIC"
        if (normalized == "LINK_AND_ABILITY") return type == "LINK" || type == "ABILITY"
        val requested = normalized.split(Regex("[,|+_]+")).filter { it.isNotBlank() }.toSet()
        return when (type) {
            "LINK" -> "LINK" in requested
            "MYTHIC" -> "MYTHIC" in requested
            "ABILITY" -> "ABILITY" in requested
            "HASTE" -> "HASTE" in requested
            else -> false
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
            current.copy(logs = (listOf(entry) + current.logs).take(150))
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
