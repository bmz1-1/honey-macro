package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationCentreFilterTest {
    @Test
    fun warningAndRecoveryEventsAreClassifiedAsPotentialAlerts() {
        assertTrue(isPotentialRuntimeAlert("Safety", "Thermal protection paused the session"))
        assertTrue(isPotentialRuntimeAlert("Runtime", "Recovery could not reconnect"))
        assertTrue(isPotentialRuntimeAlert("Service", "Accessibility disconnected"))
    }

    @Test
    fun ordinaryInformationEventsAreNotClassifiedAsAlerts() {
        assertFalse(isPotentialRuntimeAlert("Session", "Started a new session"))
        assertFalse(isPotentialRuntimeAlert("Profile", "Loaded Blue Hive profile"))
    }

    @Test
    fun alertMatchingIgnoresCase() {
        assertTrue(isPotentialRuntimeAlert("runtime", "ERROR: vision frame is stale"))
    }
}
