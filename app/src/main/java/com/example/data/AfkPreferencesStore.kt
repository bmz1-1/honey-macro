package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AfkPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.afkDataStore: DataStore<Preferences> by preferencesDataStore(name = "honey_macro_afk_prefs")

class AfkPreferencesStore(private val context: Context) {

    private object Keys {
        val FLOATING_TAP = booleanPreferencesKey("floating_tap_enabled")
        val SYSTEM_OVERLAY = booleanPreferencesKey("system_overlay_enabled")
        val OLED_DIMMER = booleanPreferencesKey("oled_night_dimmer")
        val THERMAL_GUARD = booleanPreferencesKey("thermal_guard_enabled")
        val MAX_TEMP = floatPreferencesKey("max_temp_celsius")
        val AUTO_SAVE_SESSION = booleanPreferencesKey("auto_save_session_on_stop")
        val HAPTICS = booleanPreferencesKey("haptic_feedback_enabled")
        val AUDIO_ALERTS = booleanPreferencesKey("audio_alerts_enabled")
        val STAY_AWAKE = booleanPreferencesKey("stay_awake_during_macro")
        val FIELD_CYCLE_RESET = booleanPreferencesKey("field_cycle_reset_to_hive")
        val VIP_SERVER_URL = stringPreferencesKey("vip_server_url")
        val DISCORD_WEBHOOK_URL = stringPreferencesKey("discord_webhook_url")
        val DISCORD_HOURLY = booleanPreferencesKey("discord_hourly_report")
        val DISCORD_ALERTS = booleanPreferencesKey("discord_alerts_enabled")
        val LOW_BATTERY_GUARD = booleanPreferencesKey("low_battery_guard_enabled")
        val MIN_BATTERY_PCT = intPreferencesKey("min_battery_percent")
        val HONEY_GOAL = longPreferencesKey("honey_goal_amount")
        val MAX_SESSION_MIN = intPreferencesKey("max_session_minutes")
        val CAMERA_ALIGN = booleanPreferencesKey("camera_align_on_reset")
        val CAMERA_PINCHES = intPreferencesKey("camera_zoom_pinches")
        val WALK_SPEED_MULT = floatPreferencesKey("walk_speed_multiplier")
        val SCHEDULE_ENABLED = booleanPreferencesKey("schedule_enabled")
        val SCHEDULE_START_HOUR = intPreferencesKey("schedule_start_hour")
        val SCHEDULE_STOP_HOUR = intPreferencesKey("schedule_stop_hour")
        val HIVE_SLOT = intPreferencesKey("hive_slot")
        val AUTO_CLAIM_ANY_HIVE = booleanPreferencesKey("auto_claim_any_available_hive")
        val SAFE_JELLY_ROLL = booleanPreferencesKey("safe_jelly_roll_enabled")
        val JELLY_HOTBAR_SLOT = intPreferencesKey("jelly_hotbar_slot")
        val MAX_JELLY_PER_PASS = intPreferencesKey("max_jelly_per_pass")
        val FROZEN_WATCHDOG = booleanPreferencesKey("frozen_watchdog_enabled")
        val CHAT_ALERT = booleanPreferencesKey("chat_alert_enabled")
        val PAUSE_CHAT_MENTION = booleanPreferencesKey("pause_on_chat_mention")
        val CHAT_WATCH_KEYWORD = stringPreferencesKey("chat_watch_keyword")
        val AMULET_OCR_GUARD = booleanPreferencesKey("amulet_ocr_guard_enabled")
        val ROBO_CARD_SCANNER = booleanPreferencesKey("robo_card_scanner_enabled")
        val FEED_TREAT_SLOT = intPreferencesKey("feed_treat_hotbar_slot")
        val NEONBERRY_SLOT = intPreferencesKey("neonberry_hotbar_slot")
        val BITTERBERRY_SLOT = intPreferencesKey("bitterberry_hotbar_slot")
        val ANTI_IDLE_JUMP = booleanPreferencesKey("anti_idle_jump_enabled")
        val DAY_NIGHT_PROFILE_SWITCH = booleanPreferencesKey("day_night_profile_switch_enabled")
        val OVERNIGHT_PROFILE_NAME = stringPreferencesKey("overnight_profile_name")
        val FLOATING_MINI_MODE = booleanPreferencesKey("floating_mini_mode")
        val FLOATING_OPACITY = floatPreferencesKey("floating_opacity")
        val DASHBOARD_SHOW_CHECKLIST = booleanPreferencesKey("dashboard_show_checklist")
        val DASHBOARD_SHOW_GRAPHS = booleanPreferencesKey("dashboard_show_graphs")
        val DASHBOARD_SHOW_RECENT_ACTIVITY = booleanPreferencesKey("dashboard_show_recent_activity")
    }

    private fun readPrefs(prefs: Preferences): AfkPreferences = AfkPreferences(
        floatingTapEnabled = prefs[Keys.FLOATING_TAP] ?: true,
        systemOverlayEnabled = prefs[Keys.SYSTEM_OVERLAY] ?: false,
        oledNightDimmer = prefs[Keys.OLED_DIMMER] ?: false,
        thermalGuardEnabled = prefs[Keys.THERMAL_GUARD] ?: true,
        maxTempCelsius = prefs[Keys.MAX_TEMP] ?: 42f,
        autoSaveSessionOnStop = prefs[Keys.AUTO_SAVE_SESSION] ?: true,
        hapticFeedbackEnabled = prefs[Keys.HAPTICS] ?: true,
        audioAlertsEnabled = prefs[Keys.AUDIO_ALERTS] ?: false,
        stayAwakeDuringMacro = prefs[Keys.STAY_AWAKE] ?: true,
        fieldCycleResetToHive = prefs[Keys.FIELD_CYCLE_RESET] ?: true,
        vipServerUrl = prefs[Keys.VIP_SERVER_URL] ?: "",
        discordWebhookUrl = prefs[Keys.DISCORD_WEBHOOK_URL] ?: "",
        discordHourlyReportEnabled = prefs[Keys.DISCORD_HOURLY] ?: true,
        discordAlertsEnabled = prefs[Keys.DISCORD_ALERTS] ?: true,
        lowBatteryGuardEnabled = prefs[Keys.LOW_BATTERY_GUARD] ?: true,
        minBatteryPercent = prefs[Keys.MIN_BATTERY_PCT] ?: 15,
        honeyGoalAmount = prefs[Keys.HONEY_GOAL] ?: 100_000_000_000L,
        maxSessionMinutes = prefs[Keys.MAX_SESSION_MIN] ?: 0,
        cameraAlignOnReset = prefs[Keys.CAMERA_ALIGN] ?: true,
        cameraZoomPinches = prefs[Keys.CAMERA_PINCHES] ?: 2,
        walkSpeedMultiplier = prefs[Keys.WALK_SPEED_MULT] ?: 1.0f,
        scheduleEnabled = prefs[Keys.SCHEDULE_ENABLED] ?: false,
        scheduleStartHour = prefs[Keys.SCHEDULE_START_HOUR] ?: 22,
        scheduleStopHour = prefs[Keys.SCHEDULE_STOP_HOUR] ?: 7,
        hiveSlot = (prefs[Keys.HIVE_SLOT] ?: 3).coerceIn(1, 6),
        autoClaimAnyAvailableHive = prefs[Keys.AUTO_CLAIM_ANY_HIVE] ?: true,
        safeJellyRollEnabled = prefs[Keys.SAFE_JELLY_ROLL] ?: false,
        jellyHotbarSlot = (prefs[Keys.JELLY_HOTBAR_SLOT] ?: 1).coerceIn(1, 7),
        maxJellyPerPass = (prefs[Keys.MAX_JELLY_PER_PASS] ?: 35).coerceIn(5, 150),
        frozenWatchdogEnabled = prefs[Keys.FROZEN_WATCHDOG] ?: true,
        chatAlertEnabled = prefs[Keys.CHAT_ALERT] ?: true,
        pauseOnChatMention = prefs[Keys.PAUSE_CHAT_MENTION] ?: false,
        chatWatchKeyword = prefs[Keys.CHAT_WATCH_KEYWORD] ?: "",
        amuletOcrGuardEnabled = prefs[Keys.AMULET_OCR_GUARD] ?: true,
        roboCardScannerEnabled = prefs[Keys.ROBO_CARD_SCANNER] ?: true,
        feedTreatHotbarSlot = (prefs[Keys.FEED_TREAT_SLOT] ?: 3).coerceIn(1, 7),
        neonberryHotbarSlot = (prefs[Keys.NEONBERRY_SLOT] ?: 4).coerceIn(1, 7),
        bitterberryHotbarSlot = (prefs[Keys.BITTERBERRY_SLOT] ?: 5).coerceIn(1, 7),
        antiIdleJumpEnabled = prefs[Keys.ANTI_IDLE_JUMP] ?: true,
        dayNightProfileSwitchEnabled = prefs[Keys.DAY_NIGHT_PROFILE_SWITCH] ?: false,
        overnightProfileName = prefs[Keys.OVERNIGHT_PROFILE_NAME] ?: "",
        floatingMiniMode = prefs[Keys.FLOATING_MINI_MODE] ?: false,
        floatingOpacity = (prefs[Keys.FLOATING_OPACITY] ?: 0.95f).coerceIn(0.35f, 1.0f),
        dashboardShowChecklist = prefs[Keys.DASHBOARD_SHOW_CHECKLIST] ?: true,
        dashboardShowGraphs = prefs[Keys.DASHBOARD_SHOW_GRAPHS] ?: true,
        dashboardShowRecentActivity = prefs[Keys.DASHBOARD_SHOW_RECENT_ACTIVITY] ?: true
    )

    val preferences: Flow<AfkPreferences> = context.afkDataStore.data.map(::readPrefs)

    suspend fun update(transform: (AfkPreferences) -> AfkPreferences) {
        context.afkDataStore.edit { prefs ->
            val current = readPrefs(prefs)
            val updated = transform(current)
            prefs[Keys.FLOATING_TAP] = updated.floatingTapEnabled
            prefs[Keys.SYSTEM_OVERLAY] = updated.systemOverlayEnabled
            prefs[Keys.OLED_DIMMER] = updated.oledNightDimmer
            prefs[Keys.THERMAL_GUARD] = updated.thermalGuardEnabled
            prefs[Keys.MAX_TEMP] = updated.maxTempCelsius
            prefs[Keys.AUTO_SAVE_SESSION] = updated.autoSaveSessionOnStop
            prefs[Keys.HAPTICS] = updated.hapticFeedbackEnabled
            prefs[Keys.AUDIO_ALERTS] = updated.audioAlertsEnabled
            prefs[Keys.STAY_AWAKE] = updated.stayAwakeDuringMacro
            prefs[Keys.FIELD_CYCLE_RESET] = updated.fieldCycleResetToHive
            prefs[Keys.VIP_SERVER_URL] = updated.vipServerUrl
            prefs[Keys.DISCORD_WEBHOOK_URL] = updated.discordWebhookUrl
            prefs[Keys.DISCORD_HOURLY] = updated.discordHourlyReportEnabled
            prefs[Keys.DISCORD_ALERTS] = updated.discordAlertsEnabled
            prefs[Keys.LOW_BATTERY_GUARD] = updated.lowBatteryGuardEnabled
            prefs[Keys.MIN_BATTERY_PCT] = updated.minBatteryPercent
            prefs[Keys.HONEY_GOAL] = updated.honeyGoalAmount
            prefs[Keys.MAX_SESSION_MIN] = updated.maxSessionMinutes
            prefs[Keys.CAMERA_ALIGN] = updated.cameraAlignOnReset
            prefs[Keys.CAMERA_PINCHES] = updated.cameraZoomPinches
            prefs[Keys.WALK_SPEED_MULT] = updated.walkSpeedMultiplier
            prefs[Keys.SCHEDULE_ENABLED] = updated.scheduleEnabled
            prefs[Keys.SCHEDULE_START_HOUR] = updated.scheduleStartHour
            prefs[Keys.SCHEDULE_STOP_HOUR] = updated.scheduleStopHour
            prefs[Keys.HIVE_SLOT] = updated.hiveSlot.coerceIn(1, 6)
            prefs[Keys.AUTO_CLAIM_ANY_HIVE] = updated.autoClaimAnyAvailableHive
            prefs[Keys.SAFE_JELLY_ROLL] = updated.safeJellyRollEnabled
            prefs[Keys.JELLY_HOTBAR_SLOT] = updated.jellyHotbarSlot.coerceIn(1, 7)
            prefs[Keys.MAX_JELLY_PER_PASS] = updated.maxJellyPerPass.coerceIn(5, 150)
            prefs[Keys.FROZEN_WATCHDOG] = updated.frozenWatchdogEnabled
            prefs[Keys.CHAT_ALERT] = updated.chatAlertEnabled
            prefs[Keys.PAUSE_CHAT_MENTION] = updated.pauseOnChatMention
            prefs[Keys.CHAT_WATCH_KEYWORD] = updated.chatWatchKeyword
            prefs[Keys.AMULET_OCR_GUARD] = updated.amuletOcrGuardEnabled
            prefs[Keys.ROBO_CARD_SCANNER] = updated.roboCardScannerEnabled
            prefs[Keys.FEED_TREAT_SLOT] = updated.feedTreatHotbarSlot.coerceIn(1, 7)
            prefs[Keys.NEONBERRY_SLOT] = updated.neonberryHotbarSlot.coerceIn(1, 7)
            prefs[Keys.BITTERBERRY_SLOT] = updated.bitterberryHotbarSlot.coerceIn(1, 7)
            prefs[Keys.ANTI_IDLE_JUMP] = updated.antiIdleJumpEnabled
            prefs[Keys.DAY_NIGHT_PROFILE_SWITCH] = updated.dayNightProfileSwitchEnabled
            prefs[Keys.OVERNIGHT_PROFILE_NAME] = updated.overnightProfileName
            prefs[Keys.FLOATING_MINI_MODE] = updated.floatingMiniMode
            prefs[Keys.FLOATING_OPACITY] = updated.floatingOpacity.coerceIn(0.35f, 1.0f)
            prefs[Keys.DASHBOARD_SHOW_CHECKLIST] = updated.dashboardShowChecklist
            prefs[Keys.DASHBOARD_SHOW_GRAPHS] = updated.dashboardShowGraphs
            prefs[Keys.DASHBOARD_SHOW_RECENT_ACTIVITY] = updated.dashboardShowRecentActivity
        }
    }
}
