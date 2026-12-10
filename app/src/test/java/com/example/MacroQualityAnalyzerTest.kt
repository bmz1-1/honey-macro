package com.example

import com.example.engine.FindingSeverity
import com.example.engine.MacroQualityAnalyzer
import com.example.model.MacroRuntimeState
import com.example.model.MacroSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroQualityAnalyzerTest {
    @Test fun criticalRuntimeProblemsAreSurfaced() {
        val findings = MacroQualityAnalyzer.inspect(
            MacroRuntimeState(status = com.example.model.MacroStatus.RUNNING, thermalPaused = true, accessibilityConnected = false)
        )
        assertTrue(findings.any { it.code == "thermal" && it.severity == FindingSeverity.CRITICAL })
        assertTrue(findings.any { it.code == "accessibility" && it.severity == FindingSeverity.CRITICAL })
    }

    @Test fun healthyIdleStateHasInformationalFinding() {
        val findings = MacroQualityAnalyzer.inspect(MacroRuntimeState())
        assertEquals("healthy", findings.single().code)
    }

    @Test fun fieldPerformanceUsesCompletedRunsOnly() {
        val sessions = listOf(
            MacroSession(targetField = "Pine Tree Forest", durationSeconds = 600, honeyPerHour = 1200),
            MacroSession(targetField = "Pine Tree Forest", durationSeconds = 900, honeyPerHour = 1800),
            MacroSession(targetField = "Rose Field", durationSeconds = 0, honeyPerHour = 9000)
        )
        val result = MacroQualityAnalyzer.fieldPerformance(sessions)
        assertEquals(1, result.size)
        assertEquals(2, result.single().runs)
        assertEquals(1500L, result.single().averageHoneyPerHour)
    }
}
