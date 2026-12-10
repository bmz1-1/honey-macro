package com.example

import com.example.engine.MacroConfigurationValidator
import com.example.model.MacroProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroConfigurationValidatorTest {
    @Test fun defaultProfilePassesValidation() {
        assertFalse(MacroConfigurationValidator.validate(MacroProfile()).any { it.isError })
    }

    @Test fun invalidPatternAndRotationAreReported() {
        val findings = MacroConfigurationValidator.validate(
            MacroProfile(gatherPattern = "NOT_A_PATTERN", fieldRotationEnabled = true, rotationFields = "Unknown Field")
        )
        assertTrue(findings.any { it.field == "Gather pattern" && it.isError })
        assertTrue(findings.any { it.field == "Field rotation" && it.isError })
    }

    @Test fun outOfRangeMovementSettingsAreReported() {
        val findings = MacroConfigurationValidator.validate(
            MacroProfile(jitterPercent = 90, driftSensitivity = 120, recalibrateEveryLoops = 0)
        )
        assertTrue(findings.count { it.isError } >= 3)
    }
}
