package com.example.ui

import android.content.Context
import android.content.Intent
import android.view.Gravity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AfkPreferencesStore
import com.example.data.CalibrationStore
import com.example.data.CustomPathStore
import com.example.data.MacroRepository
import com.example.data.WorldPersistedSettings
import com.example.engine.ConfigBackupCodec
import com.example.engine.MacroEngine
import com.example.engine.MacroScriptParser
import com.example.engine.PathStep
import com.example.engine.ScreenVisionEngine
import com.example.engine.ScriptParseResult
import com.example.model.AfkPreferences
import com.example.model.CalibrationPreset
import com.example.model.CalibrationTarget
import com.example.model.DeviceCalibration
import com.example.model.HotbarTriggerMode
import com.example.model.MacroCatalog
import com.example.model.MacroProfile
import com.example.model.MacroRuntimeState
import com.example.model.MacroScript
import com.example.model.MacroSession
import com.example.model.MacroStatus
import com.example.model.VisionTelemetryState
import com.example.model.WorldAutomationState
import com.example.service.HoneyMacroAccessibilityService
import com.example.service.HoneyVisionProjectionService
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class FloatingCorner(val label: String, val gravity: Int) {
    TOP_LEFT("Top Left", Gravity.TOP or Gravity.START),
    TOP_RIGHT("Top Right", Gravity.TOP or Gravity.END),
    BOTTOM_LEFT("Bottom Left", Gravity.BOTTOM or Gravity.START),
    BOTTOM_RIGHT("Bottom Right", Gravity.BOTTOM or Gravity.END)
}

data class FloatingTabState(
    val visible: Boolean = true,
    val expanded: Boolean = false,
    val corner: FloatingCorner = FloatingCorner.TOP_RIGHT,
    val joinedBssOnce: Boolean = false
)

class MacroViewModel(
    private val repository: MacroRepository,
    private val preferencesStore: AfkPreferencesStore,
    private val calibrationStore: CalibrationStore,
    private val customPathStore: CustomPathStore,
    private val currentUserId: String
) : ViewModel() {

    val runtimeState: StateFlow<MacroRuntimeState> = MacroEngine.state
    val worldState: StateFlow<WorldAutomationState> = MacroEngine.worldState
    val visionState: StateFlow<VisionTelemetryState> = ScreenVisionEngine.visionState

    val calibration: StateFlow<DeviceCalibration> = calibrationStore.calibration
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = DeviceCalibration()
        )

    val customRoutes: StateFlow<Map<String, List<PathStep>>> = customPathStore.routes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap()
        )

    @Volatile
    private var latestProfilesList: List<MacroProfile> = emptyList()

    val profilesState: StateFlow<UiState<List<MacroProfile>>> = repository.observeProfiles(currentUserId)
        .map<List<MacroProfile>, UiState<List<MacroProfile>>> { list ->
            latestProfilesList = list
            val active = list.firstOrNull { it.active } ?: list.firstOrNull()
            if (active != null) {
                MacroEngine.updateProfileConfig(active)
            }
            UiState.Success(list)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Failed to load profiles"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val scriptsState: StateFlow<UiState<List<MacroScript>>> = repository.observeScripts(currentUserId)
        .map<List<MacroScript>, UiState<List<MacroScript>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Failed to load scripts"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val sessionsState: StateFlow<UiState<List<MacroSession>>> = repository.observeSessions(currentUserId)
        .map<List<MacroSession>, UiState<List<MacroSession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Failed to load sessions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val afkPreferences: StateFlow<AfkPreferences> = preferencesStore.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AfkPreferences()
        )

    private val _floatingTab = MutableStateFlow(FloatingTabState())
    val floatingTab: StateFlow<FloatingTabState> = _floatingTab.asStateFlow()

    private val _selectedScriptId = MutableStateFlow<String?>(null)
    val selectedScriptId: StateFlow<String?> = _selectedScriptId.asStateFlow()

    private val _liveCalibrationOverlayActive = MutableStateFlow(
        HoneyMacroAccessibilityService.instance?.isCalibrationOverlayActive() == true
    )
    val liveCalibrationOverlayActive: StateFlow<Boolean> = _liveCalibrationOverlayActive.asStateFlow()

    private val _systemOverlayActive = MutableStateFlow(
        HoneyMacroAccessibilityService.isOverlayShowing()
    )
    val systemOverlayActive: StateFlow<Boolean> = _systemOverlayActive.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedStarterDataIfEmpty(currentUserId)
        }
        viewModelScope.launch {
            calibrationStore.calibration.collect { cal ->
                MacroEngine.updateCalibration(cal)
            }
        }
        viewModelScope.launch {
            calibrationStore.worldSettings.collect { settings ->
                MacroEngine.applyPersistedWorldSettings(settings)
            }
        }
        viewModelScope.launch {
            preferencesStore.preferences.collect { prefs ->
                MacroEngine.applyAfkPreferences(prefs)
            }
        }
        viewModelScope.launch {
            customPathStore.routes.collect { routes ->
                MacroEngine.applyCustomRoutes(routes)
            }
        }
        viewModelScope.launch {
            HoneyMacroAccessibilityService.overlayShowingFlow.collect { showing ->
                _systemOverlayActive.value = showing
            }
        }
        MacroEngine.onOverlaySaveProfile = { updated ->
            saveProfile(updated)
        }
        MacroEngine.onOverlayUpdatePreferences = { transform ->
            updatePreferences(transform)
        }
        MacroEngine.onOverlaySelectCornerGravity = { gravity ->
            val matched = FloatingCorner.entries.firstOrNull { it.gravity == gravity }
            if (matched != null) {
                _floatingTab.update { it.copy(corner = matched) }
            }
        }
        MacroEngine.onOverlayHideTab = {
            _floatingTab.update { it.copy(visible = false, expanded = false) }
        }
        MacroEngine.onOverlaySwitchProfileName = { targetName ->
            val matched = latestProfilesList.firstOrNull { it.name.equals(targetName, ignoreCase = true) }
            if (matched != null) {
                activateProfile(matched, latestProfilesList)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        MacroEngine.onOverlaySaveProfile = null
        MacroEngine.onOverlayUpdatePreferences = null
        MacroEngine.onOverlaySelectCornerGravity = null
        MacroEngine.onOverlayHideTab = null
        MacroEngine.onOverlaySwitchProfileName = null
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun startMacro(context: Context, profile: MacroProfile, script: MacroScript? = null) {
        MacroEngine.start(context, profile, script) { completedSession ->
            if (afkPreferences.value.autoSaveSessionOnStop) {
                viewModelScope.launch {
                    repository.logSession(completedSession)
                }
            }
        }
        if (afkPreferences.value.floatingTapEnabled) {
            _floatingTab.update { it.copy(visible = true) }
            HoneyMacroAccessibilityService.instance?.let { service ->
                service.showFloatingTab(_floatingTab.value.corner.gravity)
                _systemOverlayActive.value = true
            }
        }
    }

    fun toggleSystemFloatingOverlay(context: Context) {
        val service = HoneyMacroAccessibilityService.instance
        if (service == null) {
            _systemOverlayActive.value = false
            _bannerMessage.value = "Enable Honey Macro Accessibility Service in Settings so the same floating tab works over Roblox"
            return
        }
        if (service.isFloatingOverlayShowing()) {
            service.removeFloatingOverlay()
            _systemOverlayActive.value = false
            _floatingTab.update { it.copy(visible = false, expanded = false) }
            _bannerMessage.value = "Floating tab hidden"
        } else {
            _floatingTab.update { it.copy(visible = true) }
            service.showFloatingTab(_floatingTab.value.corner.gravity)
            _systemOverlayActive.value = true
            _bannerMessage.value = "Floating tab active over Roblox! Drag to move, tap Expand for controls."
        }
    }

    fun togglePauseResume(context: Context) {
        MacroEngine.togglePauseResume(context)
    }

    fun stopMacro(context: Context) {
        MacroEngine.stop(context, saveSession = afkPreferences.value.autoSaveSessionOnStop)
    }

    fun triggerManualConvert(context: Context) {
        MacroEngine.triggerManualConvert(context)
    }

    fun startAccessibilityVision(): Boolean {
        val started = HoneyMacroAccessibilityService.instance?.startAccessibilityVisionLoop() == true
        if (started) {
            _bannerMessage.value = "Screen OCR active via Accessibility (no permission popup, watches in background)"
        }
        return started
    }

    fun startVisionProjection(context: Context, resultCode: Int, data: Intent) {
        HoneyVisionProjectionService.start(context, resultCode, data)
        _bannerMessage.value = "Screen Vision OCR & Backpack Meter enabled"
    }

    fun stopVisionProjection(context: Context) {
        HoneyMacroAccessibilityService.instance?.stopAccessibilityVisionLoop()
        HoneyVisionProjectionService.stop(context)
        _bannerMessage.value = "Screen Vision stopped"
    }

    fun updateCalibration(updated: DeviceCalibration) {
        viewModelScope.launch {
            calibrationStore.saveCalibration(updated)
            MacroEngine.updateCalibration(updated)
        }
    }

    fun applyCalibrationPreset(preset: CalibrationPreset) {
        val next = DeviceCalibration.forPreset(preset)
        updateCalibration(next)
        _bannerMessage.value = "Applied '${preset.label}' coordinates"
    }

    fun autoCalibrateFromScreenVision() {
        val vision = ScreenVisionEngine.visionState.value
        if (!vision.projectionActive || vision.screenWidthPx <= 0 || vision.screenHeightPx <= 0) {
            _bannerMessage.value = "Enable Screen Vision first so Honey Macro can inspect your screen layout."
            return
        }
        val aspectRatio = vision.screenWidthPx.toFloat() / vision.screenHeightPx.toFloat()
        val detectedPreset = DeviceCalibration.presetForAspectRatio(aspectRatio)
        applyCalibrationPreset(detectedPreset)
        _bannerMessage.value = "Auto calibration selected ${detectedPreset.label} for ${vision.screenWidthPx}×${vision.screenHeightPx}. Check the preview before starting."
    }

    private fun WorldAutomationState.toPersistedSettings(): WorldPersistedSettings = WorldPersistedSettings(
        autoConvertEnabled = autoConvertEnabled,
        bagConvertThresholdPercent = bagConvertThresholdPercent,
        backpackOcrTextMode = backpackOcrTextMode,
        autoSprinklerEnabled = autoSprinklerEnabled,
        sprinklerType = sprinklerType,
        sprinklerAnchorLockEnabled = sprinklerAnchorLockEnabled,
        dynamicHeatmapEnabled = dynamicHeatmapEnabled,
        autoPathingEnabled = autoPathingEnabled,
        followQuestOcrField = followQuestOcrField,
        autoItemsEnabled = autoItemsEnabled,
        smartBuffSyncEnabled = smartBuffSyncEnabled,
        megaBoostEnabled = megaBoostEnabled,
        holdOnSproutOrPuff = holdOnSproutOrPuff,
        puffshroomChainEnabled = puffshroomChainEnabled,
        viciousNightHuntEnabled = viciousNightHuntEnabled,
        memoryMatchEnabled = memoryMatchEnabled,
        stumpSnailParkMode = stumpSnailParkMode,
        balloonBlessingCheckEnabled = balloonBlessingCheckEnabled,
        balloonBlessingDecayGuardEnabled = balloonBlessingDecayGuardEnabled,
        windShrineEnabled = windShrineEnabled,
        windShrineItem = windShrineItem,
        stickerStackEnabled = stickerStackEnabled,
        autoBlenderEnabled = autoBlenderEnabled,
        blenderRecipe = blenderRecipe,
        antChallengeEnabled = antChallengeEnabled,
        beesmasEnabled = beesmasEnabled,
        nectarPriorityBalancer = nectarPriorityBalancer,
        autoCannonShortcutsEnabled = autoCannonShortcutsEnabled,
        stuckWatchdogEnabled = stuckWatchdogEnabled,
        stuckTimeoutSeconds = stuckTimeoutSeconds,
        blacklistedFields = blacklistedFields,
        autoQuestDialogTapper = autoQuestDialogTapper,
        windyBeeChaseEnabled = windyBeeChaseEnabled,
        stickBugAutoRunEnabled = stickBugAutoRunEnabled,
        fireflyNightCollectEnabled = fireflyNightCollectEnabled,
        autoNectarCondenserEnabled = autoNectarCondenserEnabled,
        stickerAlertEnabled = stickerAlertEnabled,
        mondoHourlyAutoDropEnabled = mondoHourlyAutoDropEnabled,
        boostOnlyMicroConverterEnabled = boostOnlyMicroConverterEnabled,
        instantQuestTurnInEnabled = instantQuestTurnInEnabled,
        roboBearAutoEnabled = roboBearAutoEnabled,
        roboBearMaxRounds = roboBearMaxRounds,
        hotbarRulesEncoded = WorldPersistedSettings.encodeHotbarRules(hotbarItems),
        plantersEncoded = WorldPersistedSettings.encodePlanters(planters)
    )

    fun updateWorldSettings(transform: (WorldAutomationState) -> WorldAutomationState) {
        MacroEngine.updateWorldState(transform)
        val persisted = MacroEngine.worldState.value.toPersistedSettings()
        viewModelScope.launch {
            calibrationStore.saveWorldSettings(persisted)
        }
    }

    fun triggerMegaBoostRotation() {
        MacroEngine.triggerMegaBoostRotation()
        _bannerMessage.value = "Mega Boost 4x Rotation activated!"
    }

    fun runMemoryMatchNow() {
        MacroEngine.runMemoryMatchNow()
        _bannerMessage.value = "Memory Match Auto-Solver queued!"
    }

    fun triggerWindShrineNow() {
        MacroEngine.triggerWindShrineNow()
        _bannerMessage.value = "Wind Shrine donation queued!"
    }

    fun triggerStickerStackNow() {
        MacroEngine.triggerStickerStackNow()
        _bannerMessage.value = "Sticker Stacker run queued!"
    }

    fun triggerBlenderNow() {
        MacroEngine.triggerBlenderNow()
        _bannerMessage.value = "Auto-Blender craft run queued!"
    }

    fun runAntChallengeNow() {
        MacroEngine.runAntChallengeNow()
        _bannerMessage.value = "Ant Challenge arena pass queued!"
    }

    fun triggerRoboChallengeNow() {
        MacroEngine.triggerRoboChallengeNow()
        _bannerMessage.value = "Robo Bear Challenge queued!"
    }

    fun skipNextQueuedObjective() {
        MacroEngine.skipNextQueuedObjective()
        _bannerMessage.value = "Skipped next queued objective"
    }

    fun clearQueuedObjectives() {
        MacroEngine.clearQueuedObjectives()
        _bannerMessage.value = "Cleared queued world objectives"
    }

    fun toggleBeesmasTimer(id: String, enabled: Boolean) {
        MacroEngine.toggleBeesmasTimer(id, enabled)
    }

    fun claimBeesmasNow(id: String) {
        MacroEngine.claimBeesmasNow(id)
        _bannerMessage.value = "Beesmas claim queued!"
    }

    fun rebalancePlantersForLowestNectar() {
        MacroEngine.rebalancePlantersForLowestNectar()
        persistWorldSnapshot()
        _bannerMessage.value = "Planters assigned to your 3 lowest nectars!"
    }

    private fun persistWorldSnapshot() {
        val persisted = MacroEngine.worldState.value.toPersistedSettings()
        viewModelScope.launch {
            calibrationStore.saveWorldSettings(persisted)
        }
    }

    fun clearLogs() {
        MacroEngine.clearLogs()
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId).onSuccess {
                _bannerMessage.value = "Deleted session record"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to delete session"
            }
        }
    }

    fun exportConfigJson(profile: MacroProfile): String {
        val worldSettings = worldState.value.toPersistedSettings()
        return ConfigBackupCodec.exportToJson(
            calibration = calibration.value,
            profile = profile,
            world = worldSettings,
            prefs = afkPreferences.value
        )
    }

    fun importConfigJson(rawJson: String, currentProfile: MacroProfile) {
        val curWorld = worldState.value.toPersistedSettings()
        val result = ConfigBackupCodec.importFromJson(
            rawJson = rawJson,
            currentProfile = currentProfile,
            currentPrefs = afkPreferences.value,
            currentCal = calibration.value,
            currentWorld = curWorld
        )
        result.onSuccess { decoded ->
            updateCalibration(decoded.calibration)
            updateWorldSettings { world ->
                world.copy(
                    autoConvertEnabled = decoded.worldSettings.autoConvertEnabled,
                    bagConvertThresholdPercent = decoded.worldSettings.bagConvertThresholdPercent,
                    backpackOcrTextMode = decoded.worldSettings.backpackOcrTextMode,
                    autoSprinklerEnabled = decoded.worldSettings.autoSprinklerEnabled,
                    sprinklerType = decoded.worldSettings.sprinklerType,
                    sprinklerAnchorLockEnabled = decoded.worldSettings.sprinklerAnchorLockEnabled,
                    dynamicHeatmapEnabled = decoded.worldSettings.dynamicHeatmapEnabled,
                    autoPathingEnabled = decoded.worldSettings.autoPathingEnabled,
                    followQuestOcrField = decoded.worldSettings.followQuestOcrField,
                    autoItemsEnabled = decoded.worldSettings.autoItemsEnabled,
                    smartBuffSyncEnabled = decoded.worldSettings.smartBuffSyncEnabled,
                    megaBoostEnabled = decoded.worldSettings.megaBoostEnabled,
                    holdOnSproutOrPuff = decoded.worldSettings.holdOnSproutOrPuff,
                    puffshroomChainEnabled = decoded.worldSettings.puffshroomChainEnabled,
                    viciousNightHuntEnabled = decoded.worldSettings.viciousNightHuntEnabled,
                    memoryMatchEnabled = decoded.worldSettings.memoryMatchEnabled,
                    stumpSnailParkMode = decoded.worldSettings.stumpSnailParkMode,
                    balloonBlessingCheckEnabled = decoded.worldSettings.balloonBlessingCheckEnabled,
                    balloonBlessingDecayGuardEnabled = decoded.worldSettings.balloonBlessingDecayGuardEnabled,
                    windShrineEnabled = decoded.worldSettings.windShrineEnabled,
                    windShrineItem = decoded.worldSettings.windShrineItem,
                    stickerStackEnabled = decoded.worldSettings.stickerStackEnabled,
                    autoBlenderEnabled = decoded.worldSettings.autoBlenderEnabled,
                    blenderRecipe = decoded.worldSettings.blenderRecipe,
                    antChallengeEnabled = decoded.worldSettings.antChallengeEnabled,
                    beesmasEnabled = decoded.worldSettings.beesmasEnabled,
                    nectarPriorityBalancer = decoded.worldSettings.nectarPriorityBalancer,
                    autoCannonShortcutsEnabled = decoded.worldSettings.autoCannonShortcutsEnabled,
                    stuckWatchdogEnabled = decoded.worldSettings.stuckWatchdogEnabled,
                    stuckTimeoutSeconds = decoded.worldSettings.stuckTimeoutSeconds,
                    blacklistedFields = decoded.worldSettings.blacklistedFields,
                    autoQuestDialogTapper = decoded.worldSettings.autoQuestDialogTapper,
                    windyBeeChaseEnabled = decoded.worldSettings.windyBeeChaseEnabled,
                    stickBugAutoRunEnabled = decoded.worldSettings.stickBugAutoRunEnabled,
                    fireflyNightCollectEnabled = decoded.worldSettings.fireflyNightCollectEnabled,
                    autoNectarCondenserEnabled = decoded.worldSettings.autoNectarCondenserEnabled,
                    stickerAlertEnabled = decoded.worldSettings.stickerAlertEnabled,
                    mondoHourlyAutoDropEnabled = decoded.worldSettings.mondoHourlyAutoDropEnabled,
                    boostOnlyMicroConverterEnabled = decoded.worldSettings.boostOnlyMicroConverterEnabled,
                    instantQuestTurnInEnabled = decoded.worldSettings.instantQuestTurnInEnabled,
                    roboBearAutoEnabled = decoded.worldSettings.roboBearAutoEnabled,
                    roboBearMaxRounds = decoded.worldSettings.roboBearMaxRounds
                )
            }
            MacroEngine.applyPersistedWorldSettings(decoded.worldSettings)
            persistWorldSnapshot()
            updatePreferences { decoded.safePrefs }
            MacroEngine.updateProfileConfig(decoded.profilePatch)
            saveProfile(decoded.profilePatch)
            _bannerMessage.value = "Imported '${decoded.profilePatch.name}' settings!"
        }.onFailure { err ->
            _bannerMessage.value = "Invalid config JSON: ${err.message ?: "Parse error"}"
        }
    }

    fun applyHivePreset(preset: MacroCatalog.HivePreset, currentProfile: MacroProfile) {
        val patchedProfile = currentProfile.copy(
            name = preset.profileName,
            targetField = preset.targetField,
            fieldRotationEnabled = preset.fieldRotationEnabled,
            rotationFields = preset.rotationFields,
            rotationMinutesPerField = preset.rotationMinutesPerField,
            gatherPattern = preset.gatherPattern,
            autoQuestsEnabled = preset.autoQuestsEnabled,
            questGivers = preset.questGivers,
            autoTokenPickupEnabled = preset.autoTokenPickupEnabled,
            tokenPriority = preset.tokenPriority,
            autoHiveUpgradeEnabled = preset.autoHiveUpgradeEnabled,
            hiveUpgradeStrategy = preset.hiveUpgradeStrategy,
            autoGearUpgradeEnabled = preset.autoGearUpgradeEnabled,
            gearTargetTier = preset.gearTargetTier,
            antiBanEnabled = true,
            jitterPercent = preset.jitterPercent,
            bezierCurvePaths = true,
            microBreakMinutes = preset.microBreakMinutes,
            antiFieldDriftEnabled = true,
            driftSensitivity = preset.driftSensitivity,
            recalibrateEveryLoops = preset.recalibrateEveryLoops,
            autoReconnectEnabled = true
        )
        updateWorldSettings { world ->
            world.copy(
                autoConvertEnabled = true,
                bagConvertThresholdPercent = preset.bagConvertThresholdPercent,
                autoSprinklerEnabled = true,
                sprinklerType = preset.sprinklerType,
                autoPathingEnabled = true,
                balloonBlessingCheckEnabled = preset.balloonBlessingCheckEnabled,
                windShrineItem = preset.windShrineItem,
                blenderRecipe = preset.blenderRecipe,
                nectarPriorityBalancer = true
            )
        }
        updatePreferences { prefs ->
            prefs.copy(
                walkSpeedMultiplier = preset.walkSpeedMultiplier,
                cameraAlignOnReset = true
            )
        }
        MacroEngine.updateProfileConfig(patchedProfile)
        saveProfile(patchedProfile)
        _bannerMessage.value = "Applied '${preset.title}' preset!"
    }

    fun testDiscordWebhook(url: String) {
        viewModelScope.launch {
            val res = MacroEngine.testDiscordWebhook(url)
            _bannerMessage.value = if (res.isSuccess) {
                "Discord test ping sent!"
            } else {
                res.exceptionOrNull()?.message ?: "Webhook test failed"
            }
        }
    }

    fun switchTargetFieldQuick(profile: MacroProfile, fieldName: String) {
        val updated = profile.copy(targetField = fieldName)
        saveProfile(updated)
        _bannerMessage.value = "Switched target field -> $fieldName"
    }

    fun toggleHotbarItem(slot: Int, enabled: Boolean) {
        MacroEngine.toggleHotbarItem(slot, enabled)
        persistWorldSnapshot()
    }

    fun updateHotbarItem(slot: Int, itemName: String, triggerMode: HotbarTriggerMode, intervalSeconds: Int) {
        MacroEngine.updateHotbarItem(slot, itemName, triggerMode, intervalSeconds)
        persistWorldSnapshot()
    }

    fun triggerHotbarItemNow(slot: Int) {
        MacroEngine.triggerHotbarItemNow(slot)
    }

    fun testCalibrationTarget(target: CalibrationTarget) {
        val service = HoneyMacroAccessibilityService.instance
        if (service != null) {
            service.updateCalibration(calibration.value)
            service.testCalibrationTarget(target)
            _bannerMessage.value = "Dispatched test touch at ${target.label}"
        } else {
            _bannerMessage.value = "Enable Honey Macro Accessibility Service in Config to test live touches"
        }
    }

    fun toggleLiveCalibrationOverlay() {
        val service = HoneyMacroAccessibilityService.instance
        if (service == null) {
            _liveCalibrationOverlayActive.value = false
            _bannerMessage.value = "Enable Honey Macro Accessibility Service in Config to show the live HUD overlay"
            return
        }
        service.updateCalibration(calibration.value)
        val activeNow = service.toggleLiveCalibrationOverlay()
        _liveCalibrationOverlayActive.value = activeNow
        _bannerMessage.value = if (activeNow) {
            "Live Calibration HUD shown over Roblox (tap-through enabled)"
        } else {
            "Live Calibration HUD hidden"
        }
    }

    fun triggerSafeHiveRoll(profile: MacroProfile) {
        val started = MacroEngine.triggerSafeHiveRollNow(profile)
        val guide = MacroCatalog.hiveBuildGuide(profile)
        _bannerMessage.value = if (started) {
            "Safe Royal Jelly OCR roll started (${guide.buildLabel})"
        } else {
            "Enable Screen Vision OCR first so Gifted/Mythic bees stay protected"
        }
    }

    fun triggerSafeFeedUntilGifted() {
        val started = MacroEngine.triggerSafeFeedUntilGifted()
        _bannerMessage.value = if (started) {
            "Auto-Feed Until Gifted started on Slot #${afkPreferences.value.feedTreatHotbarSlot}"
        } else {
            "Enable Screen Vision OCR & Accessibility first to watch for 'became gifted'"
        }
    }

    fun triggerSafeMutationRoll(profile: MacroProfile) {
        val started = MacroEngine.triggerSafeMutationRoll(profile)
        val guide = MacroCatalog.hiveBuildGuide(profile)
        _bannerMessage.value = if (started) {
            "Mutation Auto-Roller started (${guide.buildLabel} targets)"
        } else {
            "Enable Screen Vision OCR & Accessibility first to guard mutation rolls"
        }
    }

    fun triggerViciousNightHuntNow() {
        MacroEngine.triggerViciousNightHuntNow()
        _bannerMessage.value = "Vicious Bee Night Hunt sweep queued!"
    }

    fun triggerWindyChaseNow() {
        MacroEngine.triggerWindyChaseNow()
        _bannerMessage.value = "Wild Windy Bee cloud chase queued!"
    }

    fun triggerStickBugNow() {
        MacroEngine.triggerStickBugNow()
        _bannerMessage.value = "Stick Bug Totem sweep queued!"
    }

    fun triggerFireflyNightSweepNow() {
        MacroEngine.triggerFireflyNightSweepNow()
        _bannerMessage.value = "Firefly Night Collector sweep queued!"
    }

    fun triggerNectarCondenserNow() {
        MacroEngine.triggerNectarCondenserNow()
        _bannerMessage.value = "Nectar Condenser vial bottling queued!"
    }

    fun startPathRecording(targetName: String) {
        val service = HoneyMacroAccessibilityService.instance
        if (service == null) {
            _bannerMessage.value = "Enable Honey Macro Accessibility Service in Config to launch Live Path Recorder"
            return
        }
        service.updateCalibration(calibration.value)
        service.startPathRecorderOverlay(targetName) { target, steps, saved ->
            if (saved && steps.isNotEmpty()) {
                viewModelScope.launch {
                    customPathStore.saveRoute(target, steps)
                    _bannerMessage.value = "Saved ${steps.size} custom legs for $target"
                }
            } else if (!saved) {
                _bannerMessage.value = "Cancelled path recording for $target"
            }
        }
        _bannerMessage.value = "Live Path Recorder opened over Roblox for $targetName"
    }

    fun clearCustomRoute(targetName: String) {
        viewModelScope.launch {
            customPathStore.clearRoute(targetName)
            _bannerMessage.value = "Cleared custom route for $targetName (reverted to built-in)"
        }
    }

    fun configurePlanter(slotIndex: Int, planterType: String, field: String, nectarType: String) {
        MacroEngine.configurePlanter(slotIndex, planterType, field, nectarType)
        persistWorldSnapshot()
    }

    fun togglePlanterAuto(slotIndex: Int, enabled: Boolean) {
        MacroEngine.togglePlanterAuto(slotIndex, enabled)
        persistWorldSnapshot()
    }

    fun harvestPlanterNow(slotIndex: Int) {
        MacroEngine.harvestPlanterNow(slotIndex)
        persistWorldSnapshot()
    }

    fun toggleDispenserAutoClaim(id: String, enabled: Boolean) {
        MacroEngine.toggleDispenserAutoClaim(id, enabled)
    }

    fun claimDispenserNow(id: String) {
        MacroEngine.claimDispenserNow(id)
    }

    fun toggleBossAutoHunt(id: String, enabled: Boolean) {
        MacroEngine.toggleBossAutoHunt(id, enabled)
    }

    fun resetBossTimer(id: String) {
        MacroEngine.resetBossTimer(id)
    }

    fun joinBssAndDockFloatingTab(context: Context, activeProfile: MacroProfile, script: MacroScript? = null) {
        if (runtimeState.value.status == MacroStatus.IDLE) {
            startMacro(context, activeProfile, script)
        }
        _floatingTab.update {
            it.copy(
                visible = true,
                expanded = false,
                joinedBssOnce = true
            )
        }
        HoneyMacroAccessibilityService.instance?.let { service ->
            service.showFloatingTab(_floatingTab.value.corner.gravity)
            _systemOverlayActive.value = true
        }

        val launchIntent = MacroEngine.buildBssLaunchIntent(context, afkPreferences.value.vipServerUrl)
        val launched = try {
            if (launchIntent != null) {
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }

        val serverMode = if (afkPreferences.value.vipServerUrl.isNotBlank()) "VIP Server" else "BSS"
        _bannerMessage.value = if (launched) {
            "Joined $serverMode — Floating Tab docked at ${_floatingTab.value.corner.label}"
        } else {
            "BSS Bridge armed & Floating Tab docked at ${_floatingTab.value.corner.label} (Roblox not installed on this device)"
        }
    }

    fun setFloatingTabVisible(visible: Boolean) {
        _floatingTab.update { it.copy(visible = visible) }
        val service = HoneyMacroAccessibilityService.instance
        if (service != null) {
            if (visible) {
                service.showFloatingTab(_floatingTab.value.corner.gravity)
                _systemOverlayActive.value = true
            } else {
                service.removeFloatingOverlay()
                _systemOverlayActive.value = false
            }
        }
    }

    fun setFloatingTabExpanded(expanded: Boolean) {
        _floatingTab.update { it.copy(expanded = expanded) }
    }

    fun setFloatingCorner(corner: FloatingCorner) {
        _floatingTab.update { it.copy(corner = corner) }
        HoneyMacroAccessibilityService.instance?.let { service ->
            service.showFloatingTab(corner.gravity)
            _systemOverlayActive.value = true
        }
    }

    fun selectScript(script: MacroScript?) {
        _selectedScriptId.value = script?.id
        MacroEngine.selectScript(script)
    }

    fun saveProfile(profile: MacroProfile) {
        viewModelScope.launch {
            val result = repository.saveProfile(profile.copy(userId = currentUserId))
            result.onSuccess {
                MacroEngine.updateProfileConfig(profile)
                _bannerMessage.value = "Saved profile '${profile.name}'"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun restoreLatestProfileVersion(profileId: String) {
        viewModelScope.launch {
            val snapshot = repository.restoreLatestProfileVersion(profileId)
            snapshot.onSuccess { previous ->
                val restored = repository.saveProfile(previous)
                restored.onSuccess {
                    MacroEngine.updateProfileConfig(previous)
                    _bannerMessage.value = "Restored previous version of '${previous.name}'. The current version was retained as a new restore point."
                }.onFailure { error ->
                    _bannerMessage.value = error.localizedMessage ?: "Could not restore profile version"
                }
            }.onFailure { error ->
                _bannerMessage.value = error.localizedMessage ?: "No previous profile version is available"
            }
        }
    }

    fun activateProfile(profile: MacroProfile, allProfiles: List<MacroProfile>) {
        viewModelScope.launch {
            MacroEngine.updateProfileConfig(profile)
            val result = repository.activateProfile(profile.id, allProfiles.map { it.id })
            result.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to switch profile"
            }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteProfile(profileId).onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to delete profile"
            }
        }
    }

    fun validateScript(body: String): ScriptParseResult = MacroScriptParser.parse(body)

    fun saveScript(script: MacroScript) {
        viewModelScope.launch {
            val result = repository.saveScript(script.copy(userId = currentUserId))
            result.onSuccess {
                _bannerMessage.value = "Saved script '${script.title}'"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to save script"
            }
        }
    }

    fun deleteScript(scriptId: String) {
        viewModelScope.launch {
            if (_selectedScriptId.value == scriptId) {
                selectScript(null)
            }
            repository.deleteScript(scriptId).onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to delete script"
            }
        }
    }

    fun logCurrentSnapshotNow() {
        val snap = runtimeState.value
        viewModelScope.launch {
            val session = MacroSession(
                userId = currentUserId,
                profileName = snap.activeProfileName,
                targetField = snap.activeField,
                durationSeconds = snap.elapsedSeconds.coerceAtLeast(1L),
                honeyEarned = snap.honeyEarned,
                honeyPerHour = snap.honeyPerHour,
                tokensCollected = snap.tokensCollected,
                questsCompleted = snap.questsCompleted,
                upgradesPerformed = snap.upgradesPerformed,
                driftCorrections = snap.driftCorrections,
                reconnectCount = snap.reconnectCount,
                antiBanScore = snap.antiBanSafetyScore.toLong()
            )
            repository.logSession(session)
                .onSuccess { _bannerMessage.value = "Session snapshot saved to Analytics" }
                .onFailure { err -> _bannerMessage.value = err.localizedMessage ?: "Failed to save session" }
        }
    }

    fun updatePreferences(transform: (AfkPreferences) -> AfkPreferences) {
        viewModelScope.launch {
            val prevEnabled = afkPreferences.value.floatingTapEnabled
            preferencesStore.update(transform)
            val updated = transform(afkPreferences.value)
            if (updated.floatingTapEnabled != prevEnabled) {
                setFloatingTabVisible(updated.floatingTapEnabled)
            }
        }
    }

    fun checkForCloudScriptUpdates() {
        viewModelScope.launch {
            try {
                val templates = MacroCatalog.starterScripts(currentUserId)
                for (tpl in templates) {
                    repository.saveScript(tpl)
                }
                _bannerMessage.value = "Cloud script templates synchronized successfully"
            } catch (e: Exception) {
                _bannerMessage.value = "Cloud update check: ${e.localizedMessage ?: "Up to date"}"
            }
        }
    }
}
