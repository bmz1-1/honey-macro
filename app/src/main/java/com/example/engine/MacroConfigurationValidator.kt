package com.example.engine

import com.example.model.MacroCatalog
import com.example.model.MacroProfile

data class ConfigurationFinding(
    val field: String,
    val message: String,
    val isError: Boolean
)

object MacroConfigurationValidator {
    fun validate(profile: MacroProfile): List<ConfigurationFinding> = buildList {
        if (profile.targetField !in MacroCatalog.fields) {
            add(ConfigurationFinding("Target field", "Choose a field from the supported field list.", true))
        }
        if (MacroCatalog.patterns.none { it.first == profile.gatherPattern }) {
            add(ConfigurationFinding("Gather pattern", "This pattern is not recognised by the current macro version.", true))
        }
        if (profile.fieldRotationEnabled) {
            val fields = profile.rotationFields.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (fields.isEmpty()) {
                add(ConfigurationFinding("Field rotation", "Add at least one field or turn rotation off.", true))
            } else if (fields.any { it !in MacroCatalog.fields }) {
                add(ConfigurationFinding("Field rotation", "One or more rotation fields are not in the supported field list.", true))
            }
            if (profile.rotationMinutesPerField !in 3L..120L) {
                add(ConfigurationFinding("Rotation duration", "Use a duration between 3 and 120 minutes per field.", true))
            }
        }
        if (profile.jitterPercent !in 0L..35L) {
            add(ConfigurationFinding("Movement variation", "Keep this setting between 0% and 35% for predictable movement.", true))
        }
        if (profile.driftSensitivity !in 0L..100L) {
            add(ConfigurationFinding("Drift sensitivity", "Use a value between 0 and 100.", true))
        }
        if (profile.recalibrateEveryLoops !in 1L..50L) {
            add(ConfigurationFinding("Recalibration interval", "Use an interval between 1 and 50 loops.", true))
        }
        if (profile.microBreakMinutes !in 5L..120L) {
            add(ConfigurationFinding("Break interval", "Use an interval between 5 and 120 minutes.", true))
        }
        if (isEmpty()) {
            add(ConfigurationFinding("Configuration", "No configuration conflicts found in the fields checked.", false))
        }
    }
}
