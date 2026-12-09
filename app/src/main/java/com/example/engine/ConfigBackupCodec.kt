package com.example.engine

import com.example.data.WorldPersistedSettings
import com.example.model.AfkPreferences
import com.example.model.CalibrationPreset
import com.example.model.DeviceCalibration
import com.example.model.MacroProfile
import com.example.model.ScreenPoint
import com.example.model.ScreenRegion
import org.json.JSONObject

data class DecodedMacroBackup(
    val calibration: DeviceCalibration,
    val profilePatch: MacroProfile,
    val worldSettings: WorldPersistedSettings,
    val safePrefs: AfkPreferences
)

object ConfigBackupCodec {

    private const val BACKUP_VERSION = 2

    fun exportToJson(
        calibration: DeviceCalibration,
        profile: MacroProfile,
        world: WorldPersistedSettings,
        prefs: AfkPreferences
    ): String {
        val root = JSONObject()
        root.put("version", BACKUP_VERSION)

        root.put("calibration", JSONObject().apply {
            put("preset", calibration.preset.name)
            put("joy", pointJson(calibration.joystickCenter))
            put("joyRadius", calibration.joystickRadiusFraction.toDouble())
            put("dig", pointJson(calibration.digButton))
            put("jump", pointJson(calibration.jumpButton))
            put("sprinkler", pointJson(calibration.sprinklerButton))
            put("hotbarStart", pointJson(calibration.hotbarStart))
            put("hotbarEnd", pointJson(calibration.hotbarEnd))
            put("convert", pointJson(calibration.convertButton))
            put("menu", pointJson(calibration.menuButton))
            put("resetConfirm", pointJson(calibration.resetConfirmButton))
            put("reconnect", pointJson(calibration.reconnectButton))
            put("bagRegion", regionJson(calibration.backpackBarRegion))
            put("honeyRegion", regionJson(calibration.honeyCounterRegion))
            put("questRegion", regionJson(calibration.questTrackerRegion))
            put("promptRegion", regionJson(calibration.promptButtonRegion))
            put("reconnRegion", regionJson(calibration.reconnectDialogRegion))
            put("playRegion", regionJson(calibration.playAreaRegion))
        })

        root.put("profile", JSONObject().apply {
            put("name", profile.name)
            put("targetField", profile.targetField)
            put("fieldRotationEnabled", profile.fieldRotationEnabled)
            put("rotationFields", profile.rotationFields)
            put("rotationMinutesPerField", profile.rotationMinutesPerField)
            put("gatherPattern", profile.gatherPattern)
            put("autoQuestsEnabled", profile.autoQuestsEnabled)
            put("questGivers", profile.questGivers)
            put("autoTokenPickupEnabled", profile.autoTokenPickupEnabled)
            put("tokenPriority", profile.tokenPriority)
            put("autoHiveUpgradeEnabled", profile.autoHiveUpgradeEnabled)
            put("hiveUpgradeStrategy", profile.hiveUpgradeStrategy)
            put("autoGearUpgradeEnabled", profile.autoGearUpgradeEnabled)
            put("gearTargetTier", profile.gearTargetTier)
            put("antiBanEnabled", profile.antiBanEnabled)
            put("jitterPercent", profile.jitterPercent)
            put("bezierCurvePaths", profile.bezierCurvePaths)
            put("microBreakMinutes", profile.microBreakMinutes)
            put("antiFieldDriftEnabled", profile.antiFieldDriftEnabled)
            put("driftSensitivity", profile.driftSensitivity)
            put("recalibrateEveryLoops", profile.recalibrateEveryLoops)
            put("autoReconnectEnabled", profile.autoReconnectEnabled)
            put("reconnectCooldownSec", profile.reconnectCooldownSec)
            put("perFieldOverrides", profile.perFieldOverrides)
        })

        root.put("world", JSONObject().apply {
            put("autoConvertEnabled", world.autoConvertEnabled)
            put("bagConvertThresholdPercent", world.bagConvertThresholdPercent)
            put("backpackOcrTextMode", world.backpackOcrTextMode)
            put("autoSprinklerEnabled", world.autoSprinklerEnabled)
            put("sprinklerType", world.sprinklerType)
            put("sprinklerAnchorLockEnabled", world.sprinklerAnchorLockEnabled)
            put("dynamicHeatmapEnabled", world.dynamicHeatmapEnabled)
            put("autoPathingEnabled", world.autoPathingEnabled)
            put("followQuestOcrField", world.followQuestOcrField)
            put("autoItemsEnabled", world.autoItemsEnabled)
            put("smartBuffSyncEnabled", world.smartBuffSyncEnabled)
            put("megaBoostEnabled", world.megaBoostEnabled)
            put("holdOnSproutOrPuff", world.holdOnSproutOrPuff)
            put("puffshroomChainEnabled", world.puffshroomChainEnabled)
            put("viciousNightHuntEnabled", world.viciousNightHuntEnabled)
            put("memoryMatchEnabled", world.memoryMatchEnabled)
            put("stumpSnailParkMode", world.stumpSnailParkMode)
            put("balloonBlessingCheckEnabled", world.balloonBlessingCheckEnabled)
            put("balloonBlessingDecayGuardEnabled", world.balloonBlessingDecayGuardEnabled)
            put("windShrineEnabled", world.windShrineEnabled)
            put("windShrineItem", world.windShrineItem)
            put("stickerStackEnabled", world.stickerStackEnabled)
            put("autoBlenderEnabled", world.autoBlenderEnabled)
            put("blenderRecipe", world.blenderRecipe)
            put("antChallengeEnabled", world.antChallengeEnabled)
            put("beesmasEnabled", world.beesmasEnabled)
            put("nectarPriorityBalancer", world.nectarPriorityBalancer)
            put("autoCannonShortcutsEnabled", world.autoCannonShortcutsEnabled)
            put("stuckWatchdogEnabled", world.stuckWatchdogEnabled)
            put("stuckTimeoutSeconds", world.stuckTimeoutSeconds)
            put("blacklistedFields", world.blacklistedFields)
            put("autoQuestDialogTapper", world.autoQuestDialogTapper)
            put("windyBeeChaseEnabled", world.windyBeeChaseEnabled)
            put("stickBugAutoRunEnabled", world.stickBugAutoRunEnabled)
            put("fireflyNightCollectEnabled", world.fireflyNightCollectEnabled)
            put("autoNectarCondenserEnabled", world.autoNectarCondenserEnabled)
            put("stickerAlertEnabled", world.stickerAlertEnabled)
            put("mondoHourlyAutoDropEnabled", world.mondoHourlyAutoDropEnabled)
            put("boostOnlyMicroConverterEnabled", world.boostOnlyMicroConverterEnabled)
            put("instantQuestTurnInEnabled", world.instantQuestTurnInEnabled)
            put("roboBearAutoEnabled", world.roboBearAutoEnabled)
            put("roboBearMaxRounds", world.roboBearMaxRounds)
            put("hotbarRulesEncoded", world.hotbarRulesEncoded)
            put("plantersEncoded", world.plantersEncoded)
            put("disabledMaterials", world.disabledMaterials)
        })

        // Never export sensitive discordWebhookUrl or vipServerUrl to keep shared configs safe
        root.put("prefs", JSONObject().apply {
            put("floatingTapEnabled", prefs.floatingTapEnabled)
            put("oledNightDimmer", prefs.oledNightDimmer)
            put("thermalGuardEnabled", prefs.thermalGuardEnabled)
            put("maxTempCelsius", prefs.maxTempCelsius.toDouble())
            put("autoSaveSessionOnStop", prefs.autoSaveSessionOnStop)
            put("hapticFeedbackEnabled", prefs.hapticFeedbackEnabled)
            put("audioAlertsEnabled", prefs.audioAlertsEnabled)
            put("stayAwakeDuringMacro", prefs.stayAwakeDuringMacro)
            put("fieldCycleResetToHive", prefs.fieldCycleResetToHive)
            put("lowBatteryGuardEnabled", prefs.lowBatteryGuardEnabled)
            put("minBatteryPercent", prefs.minBatteryPercent)
            put("honeyGoalAmount", prefs.honeyGoalAmount)
            put("maxSessionMinutes", prefs.maxSessionMinutes)
            put("cameraAlignOnReset", prefs.cameraAlignOnReset)
            put("cameraZoomPinches", prefs.cameraZoomPinches)
            put("walkSpeedMultiplier", prefs.walkSpeedMultiplier.toDouble())
            put("scheduleEnabled", prefs.scheduleEnabled)
            put("scheduleStartHour", prefs.scheduleStartHour)
            put("scheduleStopHour", prefs.scheduleStopHour)
            put("hiveSlot", prefs.hiveSlot)
            put("safeJellyRollEnabled", prefs.safeJellyRollEnabled)
            put("jellyHotbarSlot", prefs.jellyHotbarSlot)
            put("maxJellyPerPass", prefs.maxJellyPerPass)
            put("frozenWatchdogEnabled", prefs.frozenWatchdogEnabled)
            put("chatAlertEnabled", prefs.chatAlertEnabled)
            put("pauseOnChatMention", prefs.pauseOnChatMention)
            put("chatWatchKeyword", prefs.chatWatchKeyword)
            put("amuletOcrGuardEnabled", prefs.amuletOcrGuardEnabled)
            put("roboCardScannerEnabled", prefs.roboCardScannerEnabled)
            put("feedTreatHotbarSlot", prefs.feedTreatHotbarSlot)
            put("neonberryHotbarSlot", prefs.neonberryHotbarSlot)
            put("bitterberryHotbarSlot", prefs.bitterberryHotbarSlot)
            put("antiIdleJumpEnabled", prefs.antiIdleJumpEnabled)
            put("dayNightProfileSwitchEnabled", prefs.dayNightProfileSwitchEnabled)
            put("overnightProfileName", prefs.overnightProfileName)
            put("floatingMiniMode", prefs.floatingMiniMode)
            put("floatingOpacity", prefs.floatingOpacity.toDouble())
        })

        return root.toString(2)
    }

    fun importFromJson(
        rawJson: String,
        currentProfile: MacroProfile,
        currentPrefs: AfkPreferences,
        currentCal: DeviceCalibration,
        currentWorld: WorldPersistedSettings
    ): Result<DecodedMacroBackup> {
        return try {
            val root = JSONObject(rawJson.trim())
            val calObj = root.optJSONObject("calibration")
            val cal = if (calObj != null) {
                val preset = CalibrationPreset.entries.firstOrNull {
                    it.name == calObj.optString("preset", currentCal.preset.name)
                } ?: currentCal.preset
                currentCal.copy(
                    preset = preset,
                    joystickCenter = readPoint(calObj.optJSONObject("joy"), currentCal.joystickCenter),
                    joystickRadiusFraction = finiteFloat(
                        calObj.optDouble("joyRadius", currentCal.joystickRadiusFraction.toDouble()),
                        currentCal.joystickRadiusFraction
                    ).coerceIn(0.05f, 0.22f),
                    digButton = readPoint(calObj.optJSONObject("dig"), currentCal.digButton),
                    jumpButton = readPoint(calObj.optJSONObject("jump"), currentCal.jumpButton),
                    sprinklerButton = readPoint(calObj.optJSONObject("sprinkler"), currentCal.sprinklerButton),
                    hotbarStart = readPoint(calObj.optJSONObject("hotbarStart"), currentCal.hotbarStart),
                    hotbarEnd = readPoint(calObj.optJSONObject("hotbarEnd"), currentCal.hotbarEnd),
                    convertButton = readPoint(calObj.optJSONObject("convert"), currentCal.convertButton),
                    menuButton = readPoint(calObj.optJSONObject("menu"), currentCal.menuButton),
                    resetConfirmButton = readPoint(calObj.optJSONObject("resetConfirm"), currentCal.resetConfirmButton),
                    reconnectButton = readPoint(calObj.optJSONObject("reconnect"), currentCal.reconnectButton),
                    backpackBarRegion = readRegion(calObj.optJSONObject("bagRegion"), currentCal.backpackBarRegion),
                    honeyCounterRegion = readRegion(calObj.optJSONObject("honeyRegion"), currentCal.honeyCounterRegion),
                    questTrackerRegion = readRegion(calObj.optJSONObject("questRegion"), currentCal.questTrackerRegion),
                    promptButtonRegion = readRegion(calObj.optJSONObject("promptRegion"), currentCal.promptButtonRegion),
                    reconnectDialogRegion = readRegion(calObj.optJSONObject("reconnRegion"), currentCal.reconnectDialogRegion),
                    playAreaRegion = readRegion(calObj.optJSONObject("playRegion"), currentCal.playAreaRegion)
                )
            } else {
                currentCal
            }

            val pObj = root.optJSONObject("profile")
            val profile = if (pObj != null) {
                currentProfile.copy(
                    name = pObj.optString("name", currentProfile.name).take(50),
                    targetField = pObj.optString("targetField", currentProfile.targetField).take(40).ifBlank { currentProfile.targetField },
                    fieldRotationEnabled = pObj.optBoolean("fieldRotationEnabled", currentProfile.fieldRotationEnabled),
                    rotationFields = pObj.optString("rotationFields", currentProfile.rotationFields).take(280),
                    rotationMinutesPerField = pObj.optLong("rotationMinutesPerField", currentProfile.rotationMinutesPerField).coerceIn(3L, 120L),
                    gatherPattern = pObj.optString("gatherPattern", currentProfile.gatherPattern).take(24).ifBlank { "CORNER_SNAKE" },
                    autoQuestsEnabled = pObj.optBoolean("autoQuestsEnabled", currentProfile.autoQuestsEnabled),
                    questGivers = pObj.optString("questGivers", currentProfile.questGivers).take(200),
                    autoTokenPickupEnabled = pObj.optBoolean("autoTokenPickupEnabled", currentProfile.autoTokenPickupEnabled),
                    tokenPriority = pObj.optString("tokenPriority", currentProfile.tokenPriority).take(30).ifBlank { "LINK_AND_ABILITY" },
                    autoHiveUpgradeEnabled = pObj.optBoolean("autoHiveUpgradeEnabled", currentProfile.autoHiveUpgradeEnabled),
                    hiveUpgradeStrategy = pObj.optString("hiveUpgradeStrategy", currentProfile.hiveUpgradeStrategy).take(30).ifBlank { "BALANCED_SLOTS" },
                    autoGearUpgradeEnabled = pObj.optBoolean("autoGearUpgradeEnabled", currentProfile.autoGearUpgradeEnabled),
                    gearTargetTier = pObj.optString("gearTargetTier", currentProfile.gearTargetTier).take(40).ifBlank { "PETAL_WAND" },
                    antiBanEnabled = pObj.optBoolean("antiBanEnabled", currentProfile.antiBanEnabled),
                    jitterPercent = pObj.optLong("jitterPercent", currentProfile.jitterPercent).coerceIn(0L, 40L),
                    bezierCurvePaths = pObj.optBoolean("bezierCurvePaths", currentProfile.bezierCurvePaths),
                    microBreakMinutes = pObj.optLong("microBreakMinutes", currentProfile.microBreakMinutes).coerceIn(0L, 120L),
                    antiFieldDriftEnabled = pObj.optBoolean("antiFieldDriftEnabled", currentProfile.antiFieldDriftEnabled),
                    driftSensitivity = pObj.optLong("driftSensitivity", currentProfile.driftSensitivity).coerceIn(1L, 100L),
                    recalibrateEveryLoops = pObj.optLong("recalibrateEveryLoops", currentProfile.recalibrateEveryLoops).coerceIn(1L, 50L),
                    autoReconnectEnabled = pObj.optBoolean("autoReconnectEnabled", currentProfile.autoReconnectEnabled),
                    reconnectCooldownSec = pObj.optLong("reconnectCooldownSec", currentProfile.reconnectCooldownSec).coerceIn(5L, 300L),
                    perFieldOverrides = pObj.optString("perFieldOverrides", currentProfile.perFieldOverrides).take(500)
                )
            } else {
                currentProfile
            }

            val wObj = root.optJSONObject("world")
            val world = if (wObj != null) {
                currentWorld.copy(
                    autoConvertEnabled = wObj.optBoolean("autoConvertEnabled", currentWorld.autoConvertEnabled),
                    bagConvertThresholdPercent = wObj.optInt("bagConvertThresholdPercent", currentWorld.bagConvertThresholdPercent).coerceIn(60, 100),
                    backpackOcrTextMode = wObj.optBoolean("backpackOcrTextMode", currentWorld.backpackOcrTextMode),
                    autoSprinklerEnabled = wObj.optBoolean("autoSprinklerEnabled", currentWorld.autoSprinklerEnabled),
                    sprinklerType = wObj.optString("sprinklerType", currentWorld.sprinklerType),
                    sprinklerAnchorLockEnabled = wObj.optBoolean("sprinklerAnchorLockEnabled", currentWorld.sprinklerAnchorLockEnabled),
                    dynamicHeatmapEnabled = wObj.optBoolean("dynamicHeatmapEnabled", currentWorld.dynamicHeatmapEnabled),
                    autoPathingEnabled = wObj.optBoolean("autoPathingEnabled", currentWorld.autoPathingEnabled),
                    followQuestOcrField = wObj.optBoolean("followQuestOcrField", currentWorld.followQuestOcrField),
                    autoItemsEnabled = wObj.optBoolean("autoItemsEnabled", currentWorld.autoItemsEnabled),
                    smartBuffSyncEnabled = wObj.optBoolean("smartBuffSyncEnabled", currentWorld.smartBuffSyncEnabled),
                    megaBoostEnabled = wObj.optBoolean("megaBoostEnabled", currentWorld.megaBoostEnabled),
                    holdOnSproutOrPuff = wObj.optBoolean("holdOnSproutOrPuff", currentWorld.holdOnSproutOrPuff),
                    puffshroomChainEnabled = wObj.optBoolean("puffshroomChainEnabled", currentWorld.puffshroomChainEnabled),
                    viciousNightHuntEnabled = wObj.optBoolean("viciousNightHuntEnabled", currentWorld.viciousNightHuntEnabled),
                    memoryMatchEnabled = wObj.optBoolean("memoryMatchEnabled", currentWorld.memoryMatchEnabled),
                    stumpSnailParkMode = wObj.optBoolean("stumpSnailParkMode", currentWorld.stumpSnailParkMode),
                    balloonBlessingCheckEnabled = wObj.optBoolean("balloonBlessingCheckEnabled", currentWorld.balloonBlessingCheckEnabled),
                    balloonBlessingDecayGuardEnabled = wObj.optBoolean("balloonBlessingDecayGuardEnabled", currentWorld.balloonBlessingDecayGuardEnabled),
                    windShrineEnabled = wObj.optBoolean("windShrineEnabled", currentWorld.windShrineEnabled),
                    windShrineItem = wObj.optString("windShrineItem", currentWorld.windShrineItem),
                    stickerStackEnabled = wObj.optBoolean("stickerStackEnabled", currentWorld.stickerStackEnabled),
                    autoBlenderEnabled = wObj.optBoolean("autoBlenderEnabled", currentWorld.autoBlenderEnabled),
                    blenderRecipe = wObj.optString("blenderRecipe", currentWorld.blenderRecipe),
                    antChallengeEnabled = wObj.optBoolean("antChallengeEnabled", currentWorld.antChallengeEnabled),
                    beesmasEnabled = wObj.optBoolean("beesmasEnabled", currentWorld.beesmasEnabled),
                    nectarPriorityBalancer = wObj.optBoolean("nectarPriorityBalancer", currentWorld.nectarPriorityBalancer),
                    autoCannonShortcutsEnabled = wObj.optBoolean("autoCannonShortcutsEnabled", currentWorld.autoCannonShortcutsEnabled),
                    stuckWatchdogEnabled = wObj.optBoolean("stuckWatchdogEnabled", currentWorld.stuckWatchdogEnabled),
                    stuckTimeoutSeconds = wObj.optInt("stuckTimeoutSeconds", currentWorld.stuckTimeoutSeconds).coerceIn(30, 180),
                    blacklistedFields = wObj.optString("blacklistedFields", currentWorld.blacklistedFields).take(260),
                    autoQuestDialogTapper = wObj.optBoolean("autoQuestDialogTapper", currentWorld.autoQuestDialogTapper),
                    windyBeeChaseEnabled = wObj.optBoolean("windyBeeChaseEnabled", currentWorld.windyBeeChaseEnabled),
                    stickBugAutoRunEnabled = wObj.optBoolean("stickBugAutoRunEnabled", currentWorld.stickBugAutoRunEnabled),
                    fireflyNightCollectEnabled = wObj.optBoolean("fireflyNightCollectEnabled", currentWorld.fireflyNightCollectEnabled),
                    autoNectarCondenserEnabled = wObj.optBoolean("autoNectarCondenserEnabled", currentWorld.autoNectarCondenserEnabled),
                    stickerAlertEnabled = wObj.optBoolean("stickerAlertEnabled", currentWorld.stickerAlertEnabled),
                    mondoHourlyAutoDropEnabled = wObj.optBoolean("mondoHourlyAutoDropEnabled", currentWorld.mondoHourlyAutoDropEnabled),
                    boostOnlyMicroConverterEnabled = wObj.optBoolean("boostOnlyMicroConverterEnabled", currentWorld.boostOnlyMicroConverterEnabled),
                    instantQuestTurnInEnabled = wObj.optBoolean("instantQuestTurnInEnabled", currentWorld.instantQuestTurnInEnabled),
                    roboBearAutoEnabled = wObj.optBoolean("roboBearAutoEnabled", currentWorld.roboBearAutoEnabled),
                    roboBearMaxRounds = wObj.optInt("roboBearMaxRounds", currentWorld.roboBearMaxRounds).coerceIn(3, 25),
                    hotbarRulesEncoded = wObj.optString("hotbarRulesEncoded", currentWorld.hotbarRulesEncoded).take(800),
                    plantersEncoded = wObj.optString("plantersEncoded", currentWorld.plantersEncoded).take(800),
                    disabledMaterials = wObj.optString("disabledMaterials", currentWorld.disabledMaterials).take(600)
                )
            } else {
                currentWorld
            }

            val prefObj = root.optJSONObject("prefs")
            val prefs = if (prefObj != null) {
                currentPrefs.copy(
                    floatingTapEnabled = prefObj.optBoolean("floatingTapEnabled", currentPrefs.floatingTapEnabled),
                    oledNightDimmer = prefObj.optBoolean("oledNightDimmer", currentPrefs.oledNightDimmer),
                    thermalGuardEnabled = prefObj.optBoolean("thermalGuardEnabled", currentPrefs.thermalGuardEnabled),
                    maxTempCelsius = finiteFloat(prefObj.optDouble("maxTempCelsius", currentPrefs.maxTempCelsius.toDouble()), currentPrefs.maxTempCelsius).coerceIn(35f, 50f),
                    autoSaveSessionOnStop = prefObj.optBoolean("autoSaveSessionOnStop", currentPrefs.autoSaveSessionOnStop),
                    hapticFeedbackEnabled = prefObj.optBoolean("hapticFeedbackEnabled", currentPrefs.hapticFeedbackEnabled),
                    audioAlertsEnabled = prefObj.optBoolean("audioAlertsEnabled", currentPrefs.audioAlertsEnabled),
                    stayAwakeDuringMacro = prefObj.optBoolean("stayAwakeDuringMacro", currentPrefs.stayAwakeDuringMacro),
                    fieldCycleResetToHive = prefObj.optBoolean("fieldCycleResetToHive", currentPrefs.fieldCycleResetToHive),
                    lowBatteryGuardEnabled = prefObj.optBoolean("lowBatteryGuardEnabled", currentPrefs.lowBatteryGuardEnabled),
                    minBatteryPercent = prefObj.optInt("minBatteryPercent", currentPrefs.minBatteryPercent).coerceIn(5, 40),
                    honeyGoalAmount = prefObj.optLong("honeyGoalAmount", currentPrefs.honeyGoalAmount).coerceAtLeast(1L),
                    maxSessionMinutes = prefObj.optInt("maxSessionMinutes", currentPrefs.maxSessionMinutes).coerceIn(0, 1440),
                    cameraAlignOnReset = prefObj.optBoolean("cameraAlignOnReset", currentPrefs.cameraAlignOnReset),
                    cameraZoomPinches = prefObj.optInt("cameraZoomPinches", currentPrefs.cameraZoomPinches).coerceIn(0, 4),
                    walkSpeedMultiplier = finiteFloat(prefObj.optDouble("walkSpeedMultiplier", currentPrefs.walkSpeedMultiplier.toDouble()), currentPrefs.walkSpeedMultiplier).coerceIn(0.75f, 1.40f),
                    scheduleEnabled = prefObj.optBoolean("scheduleEnabled", currentPrefs.scheduleEnabled),
                    scheduleStartHour = prefObj.optInt("scheduleStartHour", currentPrefs.scheduleStartHour).coerceIn(0, 23),
                    scheduleStopHour = prefObj.optInt("scheduleStopHour", currentPrefs.scheduleStopHour).coerceIn(0, 23),
                    hiveSlot = prefObj.optInt("hiveSlot", currentPrefs.hiveSlot).coerceIn(1, 6),
                    safeJellyRollEnabled = prefObj.optBoolean("safeJellyRollEnabled", currentPrefs.safeJellyRollEnabled),
                    jellyHotbarSlot = prefObj.optInt("jellyHotbarSlot", currentPrefs.jellyHotbarSlot).coerceIn(1, 7),
                    maxJellyPerPass = prefObj.optInt("maxJellyPerPass", currentPrefs.maxJellyPerPass).coerceIn(5, 150),
                    frozenWatchdogEnabled = prefObj.optBoolean("frozenWatchdogEnabled", currentPrefs.frozenWatchdogEnabled),
                    chatAlertEnabled = prefObj.optBoolean("chatAlertEnabled", currentPrefs.chatAlertEnabled),
                    pauseOnChatMention = prefObj.optBoolean("pauseOnChatMention", currentPrefs.pauseOnChatMention),
                    chatWatchKeyword = prefObj.optString("chatWatchKeyword", currentPrefs.chatWatchKeyword).take(40),
                    amuletOcrGuardEnabled = prefObj.optBoolean("amuletOcrGuardEnabled", currentPrefs.amuletOcrGuardEnabled),
                    roboCardScannerEnabled = prefObj.optBoolean("roboCardScannerEnabled", currentPrefs.roboCardScannerEnabled),
                    feedTreatHotbarSlot = prefObj.optInt("feedTreatHotbarSlot", currentPrefs.feedTreatHotbarSlot).coerceIn(1, 7),
                    neonberryHotbarSlot = prefObj.optInt("neonberryHotbarSlot", currentPrefs.neonberryHotbarSlot).coerceIn(1, 7),
                    bitterberryHotbarSlot = prefObj.optInt("bitterberryHotbarSlot", currentPrefs.bitterberryHotbarSlot).coerceIn(1, 7),
                    antiIdleJumpEnabled = prefObj.optBoolean("antiIdleJumpEnabled", currentPrefs.antiIdleJumpEnabled),
                    dayNightProfileSwitchEnabled = prefObj.optBoolean("dayNightProfileSwitchEnabled", currentPrefs.dayNightProfileSwitchEnabled),
                    overnightProfileName = prefObj.optString("overnightProfileName", currentPrefs.overnightProfileName).take(50),
                    floatingMiniMode = prefObj.optBoolean("floatingMiniMode", currentPrefs.floatingMiniMode),
                    floatingOpacity = finiteFloat(prefObj.optDouble("floatingOpacity", currentPrefs.floatingOpacity.toDouble()), currentPrefs.floatingOpacity).coerceIn(0.35f, 1.0f)
                )
            } else {
                currentPrefs
            }

            Result.success(DecodedMacroBackup(cal, profile, world, prefs))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun pointJson(p: ScreenPoint) = JSONObject().apply {
        put("x", p.x.toDouble())
        put("y", p.y.toDouble())
    }

    private fun regionJson(r: ScreenRegion) = JSONObject().apply {
        put("x", r.x.toDouble())
        put("y", r.y.toDouble())
        put("w", r.width.toDouble())
        put("h", r.height.toDouble())
    }

    private fun readPoint(obj: JSONObject?, fallback: ScreenPoint): ScreenPoint {
        if (obj == null) return fallback
        return ScreenPoint(
            x = finiteFloat(obj.optDouble("x", fallback.x.toDouble()), fallback.x),
            y = finiteFloat(obj.optDouble("y", fallback.y.toDouble()), fallback.y)
        ).clamped()
    }

    private fun readRegion(obj: JSONObject?, fallback: ScreenRegion): ScreenRegion {
        if (obj == null) return fallback
        return ScreenRegion(
            x = finiteFloat(obj.optDouble("x", fallback.x.toDouble()), fallback.x).coerceIn(0f, 0.95f),
            y = finiteFloat(obj.optDouble("y", fallback.y.toDouble()), fallback.y).coerceIn(0f, 0.95f),
            width = finiteFloat(obj.optDouble("w", fallback.width.toDouble()), fallback.width).coerceIn(0.05f, 0.90f),
            height = finiteFloat(obj.optDouble("h", fallback.height.toDouble()), fallback.height).coerceIn(0.03f, 0.90f)
        )
    }

    private fun finiteFloat(value: Double, fallback: Float): Float =
        value.takeIf { it.isFinite() }?.toFloat() ?: fallback
}
