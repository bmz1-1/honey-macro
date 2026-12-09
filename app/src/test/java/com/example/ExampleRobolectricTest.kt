package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Honey Macro", appName)
  }

  @Test
  fun `config backup codec roundtrips new macro settings`() {
    val cal = com.example.model.DeviceCalibration(preset = com.example.model.CalibrationPreset.TABLET_WIDE)
    val profile = com.example.model.MacroProfile(
      name = "Endgame Blue",
      targetField = "Pine Tree Forest",
      perFieldOverrides = "Pine Tree Forest|CORNER_SNAKE|25;Bamboo Field|E_FIGURE|10"
    )
    val encodedRules = com.example.data.WorldPersistedSettings.encodeHotbarRules(
      com.example.model.WorldAutomationState.defaultHotbarItems()
    )
    val encodedPlanters = com.example.data.WorldPersistedSettings.encodePlanters(
      com.example.model.WorldAutomationState.defaultPlanters()
    )
    val world = com.example.data.WorldPersistedSettings(
      mondoHourlyAutoDropEnabled = false,
      boostOnlyMicroConverterEnabled = true,
      instantQuestTurnInEnabled = false,
      roboBearAutoEnabled = true,
      roboBearMaxRounds = 14,
      hotbarRulesEncoded = encodedRules,
      plantersEncoded = encodedPlanters
    )
    val prefs = com.example.model.AfkPreferences(
      floatingMiniMode = true,
      floatingOpacity = 0.5f
    )

    val json = com.example.engine.ConfigBackupCodec.exportToJson(cal, profile, world, prefs)
    val imported = com.example.engine.ConfigBackupCodec.importFromJson(
      rawJson = json,
      currentProfile = com.example.model.MacroProfile(),
      currentPrefs = com.example.model.AfkPreferences(),
      currentCal = com.example.model.DeviceCalibration(),
      currentWorld = com.example.data.WorldPersistedSettings()
    ).getOrThrow()

    assertEquals(profile.perFieldOverrides, imported.profilePatch.perFieldOverrides)
    assertFalse(imported.worldSettings.mondoHourlyAutoDropEnabled)
    assertTrue(imported.worldSettings.boostOnlyMicroConverterEnabled)
    assertFalse(imported.worldSettings.instantQuestTurnInEnabled)
    assertTrue(imported.worldSettings.roboBearAutoEnabled)
    assertEquals(14, imported.worldSettings.roboBearMaxRounds)
    assertEquals(encodedRules, imported.worldSettings.hotbarRulesEncoded)
    assertEquals(encodedPlanters, imported.worldSettings.plantersEncoded)
    assertTrue(imported.safePrefs.floatingMiniMode)
    assertEquals(0.5f, imported.safePrefs.floatingOpacity, 0.01f)
  }
}
