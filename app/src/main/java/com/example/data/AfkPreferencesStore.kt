package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
        val STAY_AWAKE = booleanPreferencesKey("stay_awake_during_macro")
    }

    val preferences: Flow<AfkPreferences> = context.afkDataStore.data.map { prefs ->
        AfkPreferences(
            floatingTapEnabled = prefs[Keys.FLOATING_TAP] ?: true,
            systemOverlayEnabled = prefs[Keys.SYSTEM_OVERLAY] ?: false,
            oledNightDimmer = prefs[Keys.OLED_DIMMER] ?: false,
            thermalGuardEnabled = prefs[Keys.THERMAL_GUARD] ?: true,
            maxTempCelsius = prefs[Keys.MAX_TEMP] ?: 42f,
            autoSaveSessionOnStop = prefs[Keys.AUTO_SAVE_SESSION] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTICS] ?: true,
            stayAwakeDuringMacro = prefs[Keys.STAY_AWAKE] ?: true
        )
    }

    suspend fun update(transform: (AfkPreferences) -> AfkPreferences) {
        context.afkDataStore.edit { prefs ->
            val current = AfkPreferences(
                floatingTapEnabled = prefs[Keys.FLOATING_TAP] ?: true,
                systemOverlayEnabled = prefs[Keys.SYSTEM_OVERLAY] ?: false,
                oledNightDimmer = prefs[Keys.OLED_DIMMER] ?: false,
                thermalGuardEnabled = prefs[Keys.THERMAL_GUARD] ?: true,
                maxTempCelsius = prefs[Keys.MAX_TEMP] ?: 42f,
                autoSaveSessionOnStop = prefs[Keys.AUTO_SAVE_SESSION] ?: true,
                hapticFeedbackEnabled = prefs[Keys.HAPTICS] ?: true,
                stayAwakeDuringMacro = prefs[Keys.STAY_AWAKE] ?: true
            )
            val updated = transform(current)
            prefs[Keys.FLOATING_TAP] = updated.floatingTapEnabled
            prefs[Keys.SYSTEM_OVERLAY] = updated.systemOverlayEnabled
            prefs[Keys.OLED_DIMMER] = updated.oledNightDimmer
            prefs[Keys.THERMAL_GUARD] = updated.thermalGuardEnabled
            prefs[Keys.MAX_TEMP] = updated.maxTempCelsius
            prefs[Keys.AUTO_SAVE_SESSION] = updated.autoSaveSessionOnStop
            prefs[Keys.HAPTICS] = updated.hapticFeedbackEnabled
            prefs[Keys.STAY_AWAKE] = updated.stayAwakeDuringMacro
        }
    }
}
