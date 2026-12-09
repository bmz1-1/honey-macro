package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CalibrationPreset
import com.example.model.DeviceCalibration
import com.example.model.HotbarItemRule
import com.example.model.HotbarTriggerMode
import com.example.model.PlanterSlot
import com.example.model.ScreenPoint
import com.example.model.ScreenRegion
import com.example.model.WorldAutomationState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.calibrationDataStore: DataStore<Preferences> by preferencesDataStore(name = "honey_macro_calibration")

class CalibrationStore(private val context: Context) {

    private object Keys {
        val PRESET = stringPreferencesKey("cal_preset")
        val JOY_X = floatPreferencesKey("cal_joy_x")
        val JOY_Y = floatPreferencesKey("cal_joy_y")
        val JOY_R = floatPreferencesKey("cal_joy_r")
        val DIG_X = floatPreferencesKey("cal_dig_x")
        val DIG_Y = floatPreferencesKey("cal_dig_y")
        val JUMP_X = floatPreferencesKey("cal_jump_x")
        val JUMP_Y = floatPreferencesKey("cal_jump_y")
        val SPRINKLER_X = floatPreferencesKey("cal_sprinkler_x")
        val SPRINKLER_Y = floatPreferencesKey("cal_sprinkler_y")
        val HOTBAR_START_X = floatPreferencesKey("cal_hotbar_start_x")
        val HOTBAR_START_Y = floatPreferencesKey("cal_hotbar_start_y")
        val HOTBAR_END_X = floatPreferencesKey("cal_hotbar_end_x")
        val HOTBAR_END_Y = floatPreferencesKey("cal_hotbar_end_y")
        val CONVERT_X = floatPreferencesKey("cal_convert_x")
        val CONVERT_Y = floatPreferencesKey("cal_convert_y")
        val MENU_X = floatPreferencesKey("cal_menu_x")
        val MENU_Y = floatPreferencesKey("cal_menu_y")
        val RESET_X = floatPreferencesKey("cal_reset_x")
        val RESET_Y = floatPreferencesKey("cal_reset_y")
        val RECONNECT_X = floatPreferencesKey("cal_reconnect_x")
        val RECONNECT_Y = floatPreferencesKey("cal_reconnect_y")
        val BAG_X = floatPreferencesKey("cal_bag_x")
        val BAG_Y = floatPreferencesKey("cal_bag_y")
        val BAG_W = floatPreferencesKey("cal_bag_w")
        val BAG_H = floatPreferencesKey("cal_bag_h")
        val QUEST_X = floatPreferencesKey("cal_quest_x")
        val QUEST_Y = floatPreferencesKey("cal_quest_y")
        val QUEST_W = floatPreferencesKey("cal_quest_w")
        val QUEST_H = floatPreferencesKey("cal_quest_h")
        val PROMPT_X = floatPreferencesKey("cal_prompt_x")
        val PROMPT_Y = floatPreferencesKey("cal_prompt_y")
        val PROMPT_W = floatPreferencesKey("cal_prompt_w")
        val PROMPT_H = floatPreferencesKey("cal_prompt_h")
        val RECONN_BOX_X = floatPreferencesKey("cal_reconn_box_x")
        val RECONN_BOX_Y = floatPreferencesKey("cal_reconn_box_y")
        val RECONN_BOX_W = floatPreferencesKey("cal_reconn_box_w")
        val RECONN_BOX_H = floatPreferencesKey("cal_reconn_box_h")
        val HONEY_X = floatPreferencesKey("cal_honey_x")
        val HONEY_Y = floatPreferencesKey("cal_honey_y")
        val HONEY_W = floatPreferencesKey("cal_honey_w")
        val HONEY_H = floatPreferencesKey("cal_honey_h")
        val PLAY_X = floatPreferencesKey("cal_play_x")
        val PLAY_Y = floatPreferencesKey("cal_play_y")
        val PLAY_W = floatPreferencesKey("cal_play_w")
        val PLAY_H = floatPreferencesKey("cal_play_h")

        val AUTO_CONVERT = booleanPreferencesKey("world_auto_convert")
        val BAG_THRESHOLD = intPreferencesKey("world_bag_threshold")
        val BACKPACK_OCR_MODE = booleanPreferencesKey("world_backpack_ocr_mode")
        val AUTO_SPRINKLER = booleanPreferencesKey("world_auto_sprinkler")
        val SPRINKLER_TYPE = stringPreferencesKey("world_sprinkler_type")
        val SPRINKLER_ANCHOR_LOCK = booleanPreferencesKey("world_sprinkler_anchor_lock")
        val DYNAMIC_HEATMAP = booleanPreferencesKey("world_dynamic_heatmap")
        val AUTO_PATHING = booleanPreferencesKey("world_auto_pathing")
        val FOLLOW_QUEST_OCR = booleanPreferencesKey("world_follow_quest_ocr")
        val AUTO_ITEMS = booleanPreferencesKey("world_auto_items")
        val SMART_BUFF_SYNC = booleanPreferencesKey("world_smart_buff_sync")
        val MEGA_BOOST = booleanPreferencesKey("world_mega_boost")
        val HOLD_SPROUT_PUFF = booleanPreferencesKey("world_hold_sprout_puff")
        val PUFFSHROOM_CHAIN = booleanPreferencesKey("world_puffshroom_chain")
        val VICIOUS_NIGHT_HUNT = booleanPreferencesKey("world_vicious_night_hunt")
        val MEMORY_MATCH = booleanPreferencesKey("world_memory_match")
        val STUMP_SNAIL = booleanPreferencesKey("world_stump_snail")
        val BALLOON_BLESSING = booleanPreferencesKey("world_balloon_blessing")
        val BALLOON_DECAY_GUARD = booleanPreferencesKey("world_balloon_decay_guard")
        val WIND_SHRINE = booleanPreferencesKey("world_wind_shrine")
        val WIND_SHRINE_ITEM = stringPreferencesKey("world_wind_shrine_item")
        val STICKER_STACK = booleanPreferencesKey("world_sticker_stack")
        val AUTO_BLENDER = booleanPreferencesKey("world_auto_blender")
        val BLENDER_RECIPE = stringPreferencesKey("world_blender_recipe")
        val ANT_CHALLENGE = booleanPreferencesKey("world_ant_challenge")
        val BEESMAS_ENABLED = booleanPreferencesKey("world_beesmas_enabled")
        val NECTAR_BALANCER = booleanPreferencesKey("world_nectar_balancer")
        val CANNON_SHORTCUTS = booleanPreferencesKey("world_cannon_shortcuts")
        val STUCK_WATCHDOG = booleanPreferencesKey("world_stuck_watchdog")
        val STUCK_TIMEOUT = intPreferencesKey("world_stuck_timeout")
        val BLACKLISTED_FIELDS = stringPreferencesKey("world_blacklisted_fields")
        val QUEST_DIALOG_TAPPER = booleanPreferencesKey("world_quest_dialog_tapper")
        val WINDY_BEE_CHASE = booleanPreferencesKey("world_windy_bee_chase")
        val STICK_BUG_AUTO = booleanPreferencesKey("world_stick_bug_auto")
        val FIREFLY_NIGHT = booleanPreferencesKey("world_firefly_night")
        val NECTAR_CONDENSER = booleanPreferencesKey("world_nectar_condenser")
        val STICKER_ALERT = booleanPreferencesKey("world_sticker_alert")
        val MONDO_HOURLY_DROP = booleanPreferencesKey("world_mondo_hourly_drop")
        val BOOST_ONLY_MICRO = booleanPreferencesKey("world_boost_only_micro")
        val INSTANT_QUEST_TURNIN = booleanPreferencesKey("world_instant_quest_turnin")
        val ROBO_BEAR_AUTO = booleanPreferencesKey("world_robo_bear_auto")
        val ROBO_BEAR_MAX_ROUNDS = intPreferencesKey("world_robo_bear_max_rounds")
        val HOTBAR_RULES = stringPreferencesKey("world_hotbar_rules")
        val PLANTERS = stringPreferencesKey("world_planters")
        val DISABLED_MATERIALS = stringPreferencesKey("world_disabled_materials")
    }

    val calibration: Flow<DeviceCalibration> = context.calibrationDataStore.data.map { p ->
        val preset = CalibrationPreset.entries.firstOrNull { it.name == p[Keys.PRESET] }
            ?: CalibrationPreset.LANDSCAPE_GAMING
        val base = DeviceCalibration.forPreset(preset)
        DeviceCalibration(
            preset = preset,
            joystickCenter = ScreenPoint(p[Keys.JOY_X] ?: base.joystickCenter.x, p[Keys.JOY_Y] ?: base.joystickCenter.y),
            joystickRadiusFraction = p[Keys.JOY_R] ?: base.joystickRadiusFraction,
            digButton = ScreenPoint(p[Keys.DIG_X] ?: base.digButton.x, p[Keys.DIG_Y] ?: base.digButton.y),
            jumpButton = ScreenPoint(p[Keys.JUMP_X] ?: base.jumpButton.x, p[Keys.JUMP_Y] ?: base.jumpButton.y),
            sprinklerButton = ScreenPoint(p[Keys.SPRINKLER_X] ?: base.sprinklerButton.x, p[Keys.SPRINKLER_Y] ?: base.sprinklerButton.y),
            hotbarStart = ScreenPoint(p[Keys.HOTBAR_START_X] ?: base.hotbarStart.x, p[Keys.HOTBAR_START_Y] ?: base.hotbarStart.y),
            hotbarEnd = ScreenPoint(p[Keys.HOTBAR_END_X] ?: base.hotbarEnd.x, p[Keys.HOTBAR_END_Y] ?: base.hotbarEnd.y),
            convertButton = ScreenPoint(p[Keys.CONVERT_X] ?: base.convertButton.x, p[Keys.CONVERT_Y] ?: base.convertButton.y),
            menuButton = ScreenPoint(p[Keys.MENU_X] ?: base.menuButton.x, p[Keys.MENU_Y] ?: base.menuButton.y),
            resetConfirmButton = ScreenPoint(p[Keys.RESET_X] ?: base.resetConfirmButton.x, p[Keys.RESET_Y] ?: base.resetConfirmButton.y),
            reconnectButton = ScreenPoint(p[Keys.RECONNECT_X] ?: base.reconnectButton.x, p[Keys.RECONNECT_Y] ?: base.reconnectButton.y),
            backpackBarRegion = ScreenRegion(
                p[Keys.BAG_X] ?: base.backpackBarRegion.x,
                p[Keys.BAG_Y] ?: base.backpackBarRegion.y,
                p[Keys.BAG_W] ?: base.backpackBarRegion.width,
                p[Keys.BAG_H] ?: base.backpackBarRegion.height
            ),
            honeyCounterRegion = ScreenRegion(
                p[Keys.HONEY_X] ?: base.honeyCounterRegion.x,
                p[Keys.HONEY_Y] ?: base.honeyCounterRegion.y,
                p[Keys.HONEY_W] ?: base.honeyCounterRegion.width,
                p[Keys.HONEY_H] ?: base.honeyCounterRegion.height
            ),
            questTrackerRegion = ScreenRegion(
                p[Keys.QUEST_X] ?: base.questTrackerRegion.x,
                p[Keys.QUEST_Y] ?: base.questTrackerRegion.y,
                p[Keys.QUEST_W] ?: base.questTrackerRegion.width,
                p[Keys.QUEST_H] ?: base.questTrackerRegion.height
            ),
            promptButtonRegion = ScreenRegion(
                p[Keys.PROMPT_X] ?: base.promptButtonRegion.x,
                p[Keys.PROMPT_Y] ?: base.promptButtonRegion.y,
                p[Keys.PROMPT_W] ?: base.promptButtonRegion.width,
                p[Keys.PROMPT_H] ?: base.promptButtonRegion.height
            ),
            reconnectDialogRegion = ScreenRegion(
                p[Keys.RECONN_BOX_X] ?: base.reconnectDialogRegion.x,
                p[Keys.RECONN_BOX_Y] ?: base.reconnectDialogRegion.y,
                p[Keys.RECONN_BOX_W] ?: base.reconnectDialogRegion.width,
                p[Keys.RECONN_BOX_H] ?: base.reconnectDialogRegion.height
            ),
            playAreaRegion = ScreenRegion(
                p[Keys.PLAY_X] ?: base.playAreaRegion.x,
                p[Keys.PLAY_Y] ?: base.playAreaRegion.y,
                p[Keys.PLAY_W] ?: base.playAreaRegion.width,
                p[Keys.PLAY_H] ?: base.playAreaRegion.height
            )
        )
    }

    suspend fun saveCalibration(cal: DeviceCalibration) {
        context.calibrationDataStore.edit { p ->
            p[Keys.PRESET] = cal.preset.name
            p[Keys.JOY_X] = cal.joystickCenter.x
            p[Keys.JOY_Y] = cal.joystickCenter.y
            p[Keys.JOY_R] = cal.joystickRadiusFraction
            p[Keys.DIG_X] = cal.digButton.x
            p[Keys.DIG_Y] = cal.digButton.y
            p[Keys.JUMP_X] = cal.jumpButton.x
            p[Keys.JUMP_Y] = cal.jumpButton.y
            p[Keys.SPRINKLER_X] = cal.sprinklerButton.x
            p[Keys.SPRINKLER_Y] = cal.sprinklerButton.y
            p[Keys.HOTBAR_START_X] = cal.hotbarStart.x
            p[Keys.HOTBAR_START_Y] = cal.hotbarStart.y
            p[Keys.HOTBAR_END_X] = cal.hotbarEnd.x
            p[Keys.HOTBAR_END_Y] = cal.hotbarEnd.y
            p[Keys.CONVERT_X] = cal.convertButton.x
            p[Keys.CONVERT_Y] = cal.convertButton.y
            p[Keys.MENU_X] = cal.menuButton.x
            p[Keys.MENU_Y] = cal.menuButton.y
            p[Keys.RESET_X] = cal.resetConfirmButton.x
            p[Keys.RESET_Y] = cal.resetConfirmButton.y
            p[Keys.RECONNECT_X] = cal.reconnectButton.x
            p[Keys.RECONNECT_Y] = cal.reconnectButton.y
            p[Keys.BAG_X] = cal.backpackBarRegion.x
            p[Keys.BAG_Y] = cal.backpackBarRegion.y
            p[Keys.BAG_W] = cal.backpackBarRegion.width
            p[Keys.BAG_H] = cal.backpackBarRegion.height
            p[Keys.QUEST_X] = cal.questTrackerRegion.x
            p[Keys.QUEST_Y] = cal.questTrackerRegion.y
            p[Keys.QUEST_W] = cal.questTrackerRegion.width
            p[Keys.QUEST_H] = cal.questTrackerRegion.height
            p[Keys.PROMPT_X] = cal.promptButtonRegion.x
            p[Keys.PROMPT_Y] = cal.promptButtonRegion.y
            p[Keys.PROMPT_W] = cal.promptButtonRegion.width
            p[Keys.PROMPT_H] = cal.promptButtonRegion.height
            p[Keys.RECONN_BOX_X] = cal.reconnectDialogRegion.x
            p[Keys.RECONN_BOX_Y] = cal.reconnectDialogRegion.y
            p[Keys.RECONN_BOX_W] = cal.reconnectDialogRegion.width
            p[Keys.RECONN_BOX_H] = cal.reconnectDialogRegion.height
            p[Keys.HONEY_X] = cal.honeyCounterRegion.x
            p[Keys.HONEY_Y] = cal.honeyCounterRegion.y
            p[Keys.HONEY_W] = cal.honeyCounterRegion.width
            p[Keys.HONEY_H] = cal.honeyCounterRegion.height
            p[Keys.PLAY_X] = cal.playAreaRegion.x
            p[Keys.PLAY_Y] = cal.playAreaRegion.y
            p[Keys.PLAY_W] = cal.playAreaRegion.width
            p[Keys.PLAY_H] = cal.playAreaRegion.height
        }
    }

    val worldSettings: Flow<WorldPersistedSettings> = context.calibrationDataStore.data.map { p ->
        WorldPersistedSettings(
            autoConvertEnabled = p[Keys.AUTO_CONVERT] ?: true,
            bagConvertThresholdPercent = p[Keys.BAG_THRESHOLD] ?: 95,
            backpackOcrTextMode = p[Keys.BACKPACK_OCR_MODE] ?: false,
            autoSprinklerEnabled = p[Keys.AUTO_SPRINKLER] ?: true,
            sprinklerType = p[Keys.SPRINKLER_TYPE] ?: "Supreme Saturator",
            sprinklerAnchorLockEnabled = p[Keys.SPRINKLER_ANCHOR_LOCK] ?: true,
            dynamicHeatmapEnabled = p[Keys.DYNAMIC_HEATMAP] ?: true,
            autoPathingEnabled = p[Keys.AUTO_PATHING] ?: true,
            followQuestOcrField = p[Keys.FOLLOW_QUEST_OCR] ?: true,
            autoItemsEnabled = p[Keys.AUTO_ITEMS] ?: true,
            smartBuffSyncEnabled = p[Keys.SMART_BUFF_SYNC] ?: true,
            megaBoostEnabled = p[Keys.MEGA_BOOST] ?: false,
            holdOnSproutOrPuff = p[Keys.HOLD_SPROUT_PUFF] ?: true,
            puffshroomChainEnabled = p[Keys.PUFFSHROOM_CHAIN] ?: true,
            viciousNightHuntEnabled = p[Keys.VICIOUS_NIGHT_HUNT] ?: true,
            memoryMatchEnabled = p[Keys.MEMORY_MATCH] ?: true,
            stumpSnailParkMode = p[Keys.STUMP_SNAIL] ?: false,
            balloonBlessingCheckEnabled = p[Keys.BALLOON_BLESSING] ?: true,
            balloonBlessingDecayGuardEnabled = p[Keys.BALLOON_DECAY_GUARD] ?: true,
            windShrineEnabled = p[Keys.WIND_SHRINE] ?: false,
            windShrineItem = p[Keys.WIND_SHRINE_ITEM] ?: "Cloud Vial",
            stickerStackEnabled = p[Keys.STICKER_STACK] ?: false,
            autoBlenderEnabled = p[Keys.AUTO_BLENDER] ?: false,
            blenderRecipe = p[Keys.BLENDER_RECIPE] ?: "Enzymes",
            antChallengeEnabled = p[Keys.ANT_CHALLENGE] ?: false,
            beesmasEnabled = p[Keys.BEESMAS_ENABLED] ?: false,
            nectarPriorityBalancer = p[Keys.NECTAR_BALANCER] ?: true,
            autoCannonShortcutsEnabled = p[Keys.CANNON_SHORTCUTS] ?: true,
            stuckWatchdogEnabled = p[Keys.STUCK_WATCHDOG] ?: true,
            stuckTimeoutSeconds = (p[Keys.STUCK_TIMEOUT] ?: 65).coerceIn(30, 180),
            blacklistedFields = p[Keys.BLACKLISTED_FIELDS] ?: "",
            autoQuestDialogTapper = p[Keys.QUEST_DIALOG_TAPPER] ?: true,
            windyBeeChaseEnabled = p[Keys.WINDY_BEE_CHASE] ?: false,
            stickBugAutoRunEnabled = p[Keys.STICK_BUG_AUTO] ?: false,
            fireflyNightCollectEnabled = p[Keys.FIREFLY_NIGHT] ?: true,
            autoNectarCondenserEnabled = p[Keys.NECTAR_CONDENSER] ?: false,
            stickerAlertEnabled = p[Keys.STICKER_ALERT] ?: true,
            mondoHourlyAutoDropEnabled = p[Keys.MONDO_HOURLY_DROP] ?: true,
            boostOnlyMicroConverterEnabled = p[Keys.BOOST_ONLY_MICRO] ?: true,
            instantQuestTurnInEnabled = p[Keys.INSTANT_QUEST_TURNIN] ?: true,
            roboBearAutoEnabled = p[Keys.ROBO_BEAR_AUTO] ?: false,
            roboBearMaxRounds = (p[Keys.ROBO_BEAR_MAX_ROUNDS] ?: 10).coerceIn(3, 25),
            hotbarRulesEncoded = p[Keys.HOTBAR_RULES] ?: "",
            plantersEncoded = p[Keys.PLANTERS] ?: "",
            disabledMaterials = p[Keys.DISABLED_MATERIALS] ?: ""
        )
    }

    suspend fun saveWorldSettings(settings: WorldPersistedSettings) {
        context.calibrationDataStore.edit { p ->
            p[Keys.AUTO_CONVERT] = settings.autoConvertEnabled
            p[Keys.BAG_THRESHOLD] = settings.bagConvertThresholdPercent
            p[Keys.BACKPACK_OCR_MODE] = settings.backpackOcrTextMode
            p[Keys.AUTO_SPRINKLER] = settings.autoSprinklerEnabled
            p[Keys.SPRINKLER_TYPE] = settings.sprinklerType
            p[Keys.SPRINKLER_ANCHOR_LOCK] = settings.sprinklerAnchorLockEnabled
            p[Keys.DYNAMIC_HEATMAP] = settings.dynamicHeatmapEnabled
            p[Keys.AUTO_PATHING] = settings.autoPathingEnabled
            p[Keys.FOLLOW_QUEST_OCR] = settings.followQuestOcrField
            p[Keys.AUTO_ITEMS] = settings.autoItemsEnabled
            p[Keys.SMART_BUFF_SYNC] = settings.smartBuffSyncEnabled
            p[Keys.MEGA_BOOST] = settings.megaBoostEnabled
            p[Keys.HOLD_SPROUT_PUFF] = settings.holdOnSproutOrPuff
            p[Keys.PUFFSHROOM_CHAIN] = settings.puffshroomChainEnabled
            p[Keys.VICIOUS_NIGHT_HUNT] = settings.viciousNightHuntEnabled
            p[Keys.MEMORY_MATCH] = settings.memoryMatchEnabled
            p[Keys.STUMP_SNAIL] = settings.stumpSnailParkMode
            p[Keys.BALLOON_BLESSING] = settings.balloonBlessingCheckEnabled
            p[Keys.BALLOON_DECAY_GUARD] = settings.balloonBlessingDecayGuardEnabled
            p[Keys.WIND_SHRINE] = settings.windShrineEnabled
            p[Keys.WIND_SHRINE_ITEM] = settings.windShrineItem
            p[Keys.STICKER_STACK] = settings.stickerStackEnabled
            p[Keys.AUTO_BLENDER] = settings.autoBlenderEnabled
            p[Keys.BLENDER_RECIPE] = settings.blenderRecipe
            p[Keys.ANT_CHALLENGE] = settings.antChallengeEnabled
            p[Keys.BEESMAS_ENABLED] = settings.beesmasEnabled
            p[Keys.NECTAR_BALANCER] = settings.nectarPriorityBalancer
            p[Keys.CANNON_SHORTCUTS] = settings.autoCannonShortcutsEnabled
            p[Keys.STUCK_WATCHDOG] = settings.stuckWatchdogEnabled
            p[Keys.STUCK_TIMEOUT] = settings.stuckTimeoutSeconds.coerceIn(30, 180)
            p[Keys.BLACKLISTED_FIELDS] = settings.blacklistedFields
            p[Keys.QUEST_DIALOG_TAPPER] = settings.autoQuestDialogTapper
            p[Keys.WINDY_BEE_CHASE] = settings.windyBeeChaseEnabled
            p[Keys.STICK_BUG_AUTO] = settings.stickBugAutoRunEnabled
            p[Keys.FIREFLY_NIGHT] = settings.fireflyNightCollectEnabled
            p[Keys.NECTAR_CONDENSER] = settings.autoNectarCondenserEnabled
            p[Keys.STICKER_ALERT] = settings.stickerAlertEnabled
            p[Keys.MONDO_HOURLY_DROP] = settings.mondoHourlyAutoDropEnabled
            p[Keys.BOOST_ONLY_MICRO] = settings.boostOnlyMicroConverterEnabled
            p[Keys.INSTANT_QUEST_TURNIN] = settings.instantQuestTurnInEnabled
            p[Keys.ROBO_BEAR_AUTO] = settings.roboBearAutoEnabled
            p[Keys.ROBO_BEAR_MAX_ROUNDS] = settings.roboBearMaxRounds.coerceIn(3, 25)
            p[Keys.HOTBAR_RULES] = settings.hotbarRulesEncoded
            p[Keys.PLANTERS] = settings.plantersEncoded
            p[Keys.DISABLED_MATERIALS] = settings.disabledMaterials
        }
    }
}

data class WorldPersistedSettings(
    val autoConvertEnabled: Boolean = true,
    val bagConvertThresholdPercent: Int = 95,
    val backpackOcrTextMode: Boolean = false,
    val autoSprinklerEnabled: Boolean = true,
    val sprinklerType: String = "Supreme Saturator",
    val sprinklerAnchorLockEnabled: Boolean = true,
    val dynamicHeatmapEnabled: Boolean = true,
    val autoPathingEnabled: Boolean = true,
    val followQuestOcrField: Boolean = true,
    val autoItemsEnabled: Boolean = true,
    val smartBuffSyncEnabled: Boolean = true,
    val megaBoostEnabled: Boolean = false,
    val holdOnSproutOrPuff: Boolean = true,
    val puffshroomChainEnabled: Boolean = true,
    val viciousNightHuntEnabled: Boolean = true,
    val memoryMatchEnabled: Boolean = true,
    val stumpSnailParkMode: Boolean = false,
    val balloonBlessingCheckEnabled: Boolean = true,
    val balloonBlessingDecayGuardEnabled: Boolean = true,
    val windShrineEnabled: Boolean = false,
    val windShrineItem: String = "Cloud Vial",
    val stickerStackEnabled: Boolean = false,
    val autoBlenderEnabled: Boolean = false,
    val blenderRecipe: String = "Enzymes",
    val antChallengeEnabled: Boolean = false,
    val beesmasEnabled: Boolean = false,
    val nectarPriorityBalancer: Boolean = true,
    val autoCannonShortcutsEnabled: Boolean = true,
    val stuckWatchdogEnabled: Boolean = true,
    val stuckTimeoutSeconds: Int = 65,
    val blacklistedFields: String = "",
    val autoQuestDialogTapper: Boolean = true,
    val windyBeeChaseEnabled: Boolean = false,
    val stickBugAutoRunEnabled: Boolean = false,
    val fireflyNightCollectEnabled: Boolean = true,
    val autoNectarCondenserEnabled: Boolean = false,
    val stickerAlertEnabled: Boolean = true,
    val mondoHourlyAutoDropEnabled: Boolean = true,
    val boostOnlyMicroConverterEnabled: Boolean = true,
    val instantQuestTurnInEnabled: Boolean = true,
    val roboBearAutoEnabled: Boolean = false,
    val roboBearMaxRounds: Int = 10,
    val hotbarRulesEncoded: String = "",
    val plantersEncoded: String = "",
    val disabledMaterials: String = ""
) {
    companion object {
        fun encodeHotbarRules(rules: List<HotbarItemRule>): String =
            rules.joinToString(";") { r ->
                val safeName = r.itemName.replace("|", "").replace(";", "").trim().ifBlank { "Item" }
                "${r.slot}|$safeName|${r.triggerMode.name}|${r.intervalSeconds.coerceIn(10, 7200)}|${r.enabled}"
            }

        fun decodeHotbarRules(encoded: String): List<HotbarItemRule>? {
            if (encoded.isBlank()) return null
            val parsedMap = encoded.split(";")
                .mapNotNull { entry ->
                    val parts = entry.split("|")
                    if (parts.size < 5) return@mapNotNull null
                    val slot = parts[0].toIntOrNull()?.coerceIn(1, 7) ?: return@mapNotNull null
                    val name = parts[1].trim().ifBlank { return@mapNotNull null }
                    val mode = HotbarTriggerMode.entries.firstOrNull { it.name == parts[2] }
                        ?: HotbarTriggerMode.ON_TIMER
                    val interval = (parts[3].toIntOrNull() ?: 120).coerceIn(10, 7200)
                    val enabled = parts[4].toBooleanStrictOrNull() ?: true
                    slot to HotbarItemRule(
                        slot = slot,
                        itemName = name,
                        triggerMode = mode,
                        intervalSeconds = interval,
                        remainingSeconds = if (mode == HotbarTriggerMode.ON_TIMER) interval.toLong() else 0L,
                        enabled = enabled
                    )
                }
                .toMap()
            if (parsedMap.isEmpty()) return null
            return WorldAutomationState.defaultHotbarItems().map { fallback ->
                parsedMap[fallback.slot] ?: fallback
            }
        }

        fun encodePlanters(planters: List<PlanterSlot>): String =
            planters.joinToString(";") { slot ->
                val safeType = slot.planterType.replace("|", "").replace(";", "").trim()
                val safeField = slot.field.replace("|", "").replace(";", "").trim()
                val safeNectar = slot.nectarType.replace("|", "").replace(";", "").trim()
                "${slot.slotIndex}|$safeType|$safeField|$safeNectar|${slot.growthMinutesTotal}|${slot.autoHarvestAndReplant}"
            }

        fun decodePlanters(encoded: String): List<PlanterSlot>? {
            if (encoded.isBlank()) return null
            val parsedMap = encoded.split(";")
                .mapNotNull { entry ->
                    val parts = entry.split("|")
                    if (parts.size < 6) return@mapNotNull null
                    val idx = parts[0].toIntOrNull() ?: return@mapNotNull null
                    val pType = parts[1].trim().ifBlank { return@mapNotNull null }
                    val field = parts[2].trim().ifBlank { return@mapNotNull null }
                    val nectar = parts[3].trim().ifBlank { return@mapNotNull null }
                    val growthMin = (parts[4].toIntOrNull() ?: 60).coerceIn(10, 1440)
                    val auto = parts[5].toBooleanStrictOrNull() ?: true
                    idx to PlanterSlot(
                        slotIndex = idx,
                        planterType = pType,
                        field = field,
                        nectarType = nectar,
                        growthMinutesTotal = growthMin,
                        remainingSeconds = growthMin * 60L,
                        autoHarvestAndReplant = auto
                    )
                }
                .toMap()
            if (parsedMap.isEmpty()) return null
            return WorldAutomationState.defaultPlanters().map { fallback ->
                parsedMap[fallback.slotIndex] ?: fallback
            }
        }
    }
}
