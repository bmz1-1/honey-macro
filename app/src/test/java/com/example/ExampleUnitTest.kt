package com.example

import com.example.engine.MacroScriptParser
import com.example.engine.MacroEngine
import com.example.model.MacroStatus
import com.example.model.CalibrationPreset
import com.example.model.DeviceCalibration
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun autoCalibration_detectsPortraitLayout() {
    assertEquals(CalibrationPreset.PORTRAIT_MOBILE, DeviceCalibration.presetForAspectRatio(0.56f))
  }

  @Test
  fun autoCalibration_detectsWideTabletLayout() {
    assertEquals(CalibrationPreset.TABLET_WIDE, DeviceCalibration.presetForAspectRatio(2.0f))
  }

  @Test
  fun autoCalibration_usesLandscapeForStandardWideScreen() {
    assertEquals(CalibrationPreset.LANDSCAPE_GAMING, DeviceCalibration.presetForAspectRatio(1.78f))
  }

  @Test
  fun autoCalibration_handlesInvalidAspectRatioSafely() {
    assertEquals(CalibrationPreset.LANDSCAPE_GAMING, DeviceCalibration.presetForAspectRatio(0f))
  }

  @Test
  fun visionFrameFreshness_rejectsInactiveMissingAndOldFrames() {
    val now = 10_000L
    val fresh = com.example.model.VisionTelemetryState(
      projectionActive = true,
      lastFrameCapturedAtMs = 8_000L
    )
    val stale = fresh.copy(lastFrameCapturedAtMs = 7_000L)
    val inactive = fresh.copy(projectionActive = false)

    assertTrue(fresh.isFrameFresh(now, 2_500L))
    assertFalse(stale.isFrameFresh(now, 2_500L))
    assertFalse(inactive.isFrameFresh(now, 2_500L))
    assertFalse(fresh.copy(lastFrameCapturedAtMs = 0L).isFrameFresh(now, 2_500L))
  }

  @Test
  fun adaptiveVisionInterval_slowsDownUnderLoadAndSpeedsUpWhenIdle() {
    val current = 480L
    assertEquals(600L, com.example.engine.ScreenVisionEngine.nextAdaptiveVisionInterval(current, 400L))
    assertEquals(540L, com.example.engine.ScreenVisionEngine.nextAdaptiveVisionInterval(current, 250L))
    assertEquals(460L, com.example.engine.ScreenVisionEngine.nextAdaptiveVisionInterval(current, 60L))
    assertEquals(350L, com.example.engine.ScreenVisionEngine.nextAdaptiveVisionInterval(350L, 20L))
    assertEquals(1_200L, com.example.engine.ScreenVisionEngine.nextAdaptiveVisionInterval(1_200L, 900L))
  }

  @Test
  fun visionHealth_reportsOffWaitingHealthyAndStaleStates() {
    val now = 10_000L
    assertEquals("OFF", com.example.model.VisionTelemetryState().visionHealthLabel(now))
    val active = com.example.model.VisionTelemetryState(projectionActive = true)
    assertEquals("WAITING FOR FIRST FRAME", active.visionHealthLabel(now))
    assertEquals("HEALTHY", active.copy(lastFrameCapturedAtMs = 8_000L).visionHealthLabel(now))
    assertEquals("STALE FRAME", active.copy(lastFrameCapturedAtMs = 7_000L).visionHealthLabel(now))
    assertEquals("CLOCK MISMATCH", active.copy(lastFrameCapturedAtMs = 10_001L).visionHealthLabel(now))
  }

  @Test
  fun macroRunner_waitsWhilePausedOrReconnecting() {
    assertTrue(MacroEngine.isRunnerTemporarilyBlocked(MacroStatus.PAUSED))
    assertTrue(MacroEngine.isRunnerTemporarilyBlocked(MacroStatus.RECONNECTING))
    assertFalse(MacroEngine.isRunnerTemporarilyBlocked(MacroStatus.RUNNING))
    assertFalse(MacroEngine.isRunnerTemporarilyBlocked(MacroStatus.IDLE))
  }

  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun parser_ignoresCommentsAndTrailingSemicolons() {
    val result = MacroScriptParser.parse(
      """
      # setup comment
      MOVE_TO FIELD=Pine; // inline comment
      WAIT SECONDS=3
      """.trimIndent()
    )

    assertTrue(result.isValid)
    assertEquals(2, result.steps.size)
    assertEquals("MOVE_TO", result.steps[0].command)
    assertEquals("Pine", result.steps[0].args["FIELD"])
  }

  @Test
  fun parser_rejectsUnknownInstruction() {
    val result = MacroScriptParser.parse("FLY_TO FIELD=Pine")

    assertFalse(result.isValid)
    assertTrue(result.errors.any { it.contains("Unknown instruction") })
  }

  @Test
  fun parser_waitDurationIsClamped() {
    val result = MacroScriptParser.parse("WAIT SECONDS=900")

    assertTrue(result.isValid)
    assertEquals(30_000L, result.steps.single().estimatedMillis)
  }

  @Test
  fun hivePresets_referenceValidCatalogValues() {
    val validFields = com.example.model.MacroCatalog.fields.toSet()
    val validPatterns = com.example.model.MacroCatalog.patterns.map { it.first }.toSet()
    val validPriorities = com.example.model.MacroCatalog.tokenPriorities.map { it.first }.toSet()
    val validStrategies = com.example.model.MacroCatalog.hiveStrategies.map { it.first }.toSet()
    val validGear = com.example.model.MacroCatalog.gearTiers.map { it.first }.toSet()

    assertTrue(com.example.model.MacroCatalog.hivePresets.isNotEmpty())
    com.example.model.MacroCatalog.hivePresets.forEach { preset ->
      assertTrue("Invalid targetField in ${preset.id}", preset.targetField in validFields)
      preset.rotationFields.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { rf ->
        assertTrue("Invalid rotation field '$rf' in ${preset.id}", rf in validFields)
      }
      assertTrue("Invalid gatherPattern in ${preset.id}", preset.gatherPattern in validPatterns)
      assertTrue("Invalid tokenPriority in ${preset.id}", preset.tokenPriority in validPriorities)
      assertTrue("Invalid hiveUpgradeStrategy in ${preset.id}", preset.hiveUpgradeStrategy in validStrategies)
      assertTrue("Invalid gearTargetTier in ${preset.id}", preset.gearTargetTier in validGear)
      assertTrue(preset.bagConvertThresholdPercent in 60..99)
    }
  }

  @Test
  fun scriptTemplates_allParseCleanly() {
    assertTrue(com.example.model.MacroCatalog.scriptTemplates.any { it.title == "Mid-Early Blue Full Auto" })
    com.example.model.MacroCatalog.scriptTemplates.forEach { tpl ->
      val parsed = MacroScriptParser.parse(tpl.scriptBody)
      assertTrue("Template ${tpl.title} failed parse: ${parsed.errors}", parsed.isValid)
    }
  }

  @Test
  fun resolveFieldName_mapsShorthandDslNames() {
    assertEquals("Pine Tree Forest", com.example.engine.BssPathEngine.resolveFieldName("PineTree"))
    assertEquals("Pepper Patch", com.example.engine.BssPathEngine.resolveFieldName("PepperPatch"))
    assertEquals("Mountain Top Field", com.example.engine.BssPathEngine.resolveFieldName("MountainTop"))
    assertEquals("Blue Flower Field", com.example.engine.BssPathEngine.resolveFieldName("BlueFlower"))
    assertEquals("Bamboo Field", com.example.engine.BssPathEngine.resolveFieldName("Bamboo"))
  }

  @Test
  fun questGivers_allHavePathsAndFitFirestoreLimit() {
    val givers = com.example.model.MacroCatalog.questGivers
    assertTrue(givers.size >= 16)
    assertTrue(givers.joinToString(",").length <= 200)
    givers.forEach { giver ->
      val path = com.example.engine.BssPathEngine.hiveToQuestGiverPath(giver)
      assertTrue("Missing quest path for $giver", path.isNotEmpty())
    }
  }

  @Test
  fun applyHiveSlotOffset_centersLeftAndRightHivePads() {
    val base = listOf(com.example.engine.PathStep(-90f, 1000L, label = "Exit hive"))
    val slot1 = com.example.engine.BssPathEngine.applyHiveSlotOffset(1, base)
    val slot3 = com.example.engine.BssPathEngine.applyHiveSlotOffset(3, base)
    val slot6 = com.example.engine.BssPathEngine.applyHiveSlotOffset(6, base)

    assertEquals(2, slot1.size)
    assertEquals(0f, slot1.first().angleDeg)
    assertEquals(base.size, slot3.size)
    assertEquals(2, slot6.size)
    assertEquals(180f, slot6.first().angleDeg)
  }

  @Test
  fun hiveBuildDetection_mapsBlueRedMixedAndMythicKeepers() {
    val blueProfile = com.example.model.MacroProfile(
      name = "Mid-Early Blue",
      targetField = "Pine Tree Forest",
      gearTargetTier = "PETAL_WAND",
      hiveUpgradeStrategy = "BALANCED_SLOTS"
    )
    val redProfile = com.example.model.MacroProfile(
      name = "Red Scorching",
      targetField = "Pepper Patch",
      gearTargetTier = "DARK_SCYTHE",
      hiveUpgradeStrategy = "MYTHIC_HUNT"
    )
    val mixedProfile = com.example.model.MacroProfile(
      name = "Quest Grinder",
      targetField = "Mountain Top Field",
      gearTargetTier = "PETAL_WAND"
    )

    assertEquals("BLUE", com.example.model.MacroCatalog.detectHiveBuildType(blueProfile))
    assertEquals("RED", com.example.model.MacroCatalog.detectHiveBuildType(redProfile))
    assertEquals("MIXED", com.example.model.MacroCatalog.detectHiveBuildType(mixedProfile))

    val blueKeepers = com.example.model.MacroCatalog.targetKeepersForStrategy(blueProfile)
    assertTrue("Buoyant" in blueKeepers)
    assertTrue("Tadpole" in blueKeepers)
    assertTrue("Frosty" in blueKeepers)

    val mythicKeepers = com.example.model.MacroCatalog.targetKeepersForStrategy(redProfile)
    assertTrue("Precise" in mythicKeepers)
    assertTrue("Gifted" in mythicKeepers)
    assertFalse("Frosty" in mythicKeepers)
  }

  @Test
  fun parseBackpackFraction_extractsPercentageAndHandlesSuffixes() {
    val half = com.example.engine.ScreenVisionEngine.parseBackpackFraction("12.5M / 25.0M")
    assertNotNull(half)
    assertEquals(50, half!!.second)

    val nearlyFull = com.example.engine.ScreenVisionEngine.parseBackpackFraction("800K / 1.0M")
    assertNotNull(nearlyFull)
    assertEquals(80, nearlyFull!!.second)

    assertNull(com.example.engine.ScreenVisionEngine.parseBackpackFraction("Pollen Buff Active"))
  }

  @Test
  fun amuletAndRoboEvaluators_matchHiveBuild() {
    val blueProfile = com.example.model.MacroProfile(
      name = "Blue Meta",
      targetField = "Pine Tree Forest",
      gearTargetTier = "TIDE_POPPER"
    )
    val redProfile = com.example.model.MacroProfile(
      name = "Red Scorch",
      targetField = "Pepper Patch",
      gearTargetTier = "DARK_SCYTHE"
    )

    val ssaDouble = com.example.model.MacroCatalog.evaluateAmuletText(
      "Supreme Star Amulet +Pop Star +Star Shower",
      blueProfile
    )
    assertTrue(ssaDouble.contains("Double Passive", ignoreCase = true))

    val roboRed = com.example.model.MacroCatalog.recommendRoboCard(
      "Card 1: Red Pollen +20% | Card 2: Honey",
      redProfile
    )
    assertTrue(roboRed.contains("RED", ignoreCase = true))

    assertTrue("convert" in com.example.model.MacroCatalog.targetMutationsForBuild(blueProfile))
    assertTrue("attack" in com.example.model.MacroCatalog.targetMutationsForBuild(redProfile))
  }

  @Test
  fun resolveRoute_prefersCustomRouteAndAppliesHiveOffset() {
    val previous = com.example.engine.BssPathEngine.customRoutes
    try {
      val customLeg = com.example.engine.PathStep(-45f, 950L, jump = true, label = "Custom shortcut")
      com.example.engine.BssPathEngine.customRoutes = mapOf("Pine Tree Forest" to listOf(customLeg))

      val resolved = com.example.engine.BssPathEngine.resolveRoute(
        targetKey = "Pine Tree Forest",
        defaultRoute = listOf(com.example.engine.PathStep(-90f, 1200L, label = "Default")),
        hiveSlot = 1
      )
      assertEquals(2, resolved.size)
      assertEquals(customLeg, resolved[1])
      assertEquals(-135f, com.example.engine.BssPathEngine.quadrantBiasAngle("NW") ?: 0f, 0.01f)
      assertNull(com.example.engine.BssPathEngine.quadrantBiasAngle("CENTER"))
    } finally {
      com.example.engine.BssPathEngine.customRoutes = previous
    }
  }

  @Test
  fun adaptiveHeatAngle_usesFreshNormalizedQuadrantActivityAndRejectsWeakSignals() {
    val northWest = com.example.engine.BssPathEngine.adaptiveHeatAngle(listOf(0.70f, 0.10f, 0.10f, 0.10f))
    assertNotNull(northWest)
    assertEquals(-135f, northWest!!, 0.5f)

    val southEast = com.example.engine.BssPathEngine.adaptiveHeatAngle(listOf(0.05f, 0.05f, 0.85f, 0.05f))
    assertNotNull(southEast)
    assertEquals(45f, southEast!!, 0.5f)

    assertNull(com.example.engine.BssPathEngine.adaptiveHeatAngle(listOf(0.25f, 0.25f, 0.25f, 0.25f)))
    assertNull(com.example.engine.BssPathEngine.adaptiveHeatAngle(listOf(0f, 0f, 0f)))
    assertNull(com.example.engine.BssPathEngine.adaptiveHeatAngle(listOf(0.2f, Float.NaN, 0.3f, 0.5f)))
  }

  @Test
  fun perFieldOverrides_roundtripsPatternAndMinutes() {
    val input = mapOf(
      "Pine Tree Forest" to com.example.model.FieldGatherOverride(
        field = "Pine Tree Forest",
        pattern = "BOWTIE_DRIFT",
        minutes = 20L
      ),
      "Pepper Patch" to com.example.model.FieldGatherOverride(
        field = "Pepper Patch",
        pattern = "DIAMOND_SWEEP",
        minutes = null
      )
    )
    val encoded = com.example.model.MacroCatalog.formatPerFieldOverrides(input)
    val decoded = com.example.model.MacroCatalog.parsePerFieldOverrides(encoded)

    assertEquals(2, decoded.size)
    assertEquals("BOWTIE_DRIFT", decoded["Pine Tree Forest"]?.pattern)
    assertEquals(20L, decoded["Pine Tree Forest"]?.minutes)
    assertEquals("DIAMOND_SWEEP", decoded["Pepper Patch"]?.pattern)
    assertNull(decoded["Pepper Patch"]?.minutes)
  }

  @Test
  fun roboChallengeScriptCommand_parsesRoundsArgument() {
    val parsed = MacroScriptParser.parse(
      """
      MOVE_TO FIELD=RoboBear
      ROBO_CHALLENGE ROUNDS=12
      """.trimIndent()
    )
    assertTrue("Expected valid script, errors=${parsed.errors}", parsed.isValid)
    assertEquals(2, parsed.steps.size)
    assertEquals("ROBO_CHALLENGE", parsed.steps[1].command)
    assertEquals("12", parsed.steps[1].args["ROUNDS"])
  }

  @Test
  fun roboChallengePath_andObjectiveLabelsAreDefined() {
    val path = com.example.engine.BssPathEngine.hiveToObjectivePath("robo_challenge")
    assertTrue("Expected Robo Bear path steps", path.isNotEmpty())
    val combat = com.example.engine.BssPathEngine.roboBearCombatSteps()
    assertTrue("Expected Robo Bear combat steps", combat.isNotEmpty())
    assertEquals("Robo Challenge", com.example.engine.MacroEngine.friendlyObjectiveLabel("robo_challenge"))
    assertEquals("Mondo Chick", com.example.engine.MacroEngine.friendlyObjectiveLabel("mondo"))
  }

  @Test
  fun parseBssHoneyCounter_handlesMultilineCommaAndCompactSuffixes() {
    assertEquals(
      12_450_890L,
      com.example.engine.ScreenVisionEngine.parseBssHoneyCounter("12,450,890\n+5.2K")
    )
    assertEquals(
      12_450_890L,
      com.example.engine.ScreenVisionEngine.parseBssHoneyCounter("x2\n12,450,890")
    )
    assertEquals(
      1_450_000_000_000_000L,
      com.example.engine.ScreenVisionEngine.parseBssHoneyCounter("1.45 Qa")
    )
    assertEquals(
      48_200_000_000L,
      com.example.engine.ScreenVisionEngine.parseBssHoneyCounter("48.2B")
    )
    val qaFrac = com.example.engine.ScreenVisionEngine.parseBackpackFraction("1.2Qa / 2.4Qa")
    assertNotNull(qaFrac)
    assertEquals(50, qaFrac!!.second)
  }

  @Test
  fun worldPersistedSettings_encodesAndDecodesHotbarAndPlanters() {
    val rules = listOf(
      com.example.model.HotbarItemRule(
        slot = 2,
        itemName = "Micro-Converter",
        triggerMode = com.example.model.HotbarTriggerMode.ON_BAG_THRESHOLD,
        intervalSeconds = 120,
        remainingSeconds = 120L,
        enabled = true
      ),
      com.example.model.HotbarItemRule(
        slot = 4,
        itemName = "Super Smoothie",
        triggerMode = com.example.model.HotbarTriggerMode.ON_TIMER,
        intervalSeconds = 900,
        remainingSeconds = 900L,
        enabled = false
      )
    )
    val planters = listOf(
      com.example.model.PlanterSlot(
        slotIndex = 1,
        planterType = "Petal Planter",
        field = "Pepper Patch",
        nectarType = "Invigorating",
        growthMinutesTotal = 180,
        remainingSeconds = 10_800L,
        autoHarvestAndReplant = false
      )
    )

    val encodedHotbar = com.example.data.WorldPersistedSettings.encodeHotbarRules(rules)
    val decodedHotbar = com.example.data.WorldPersistedSettings.decodeHotbarRules(encodedHotbar)
    assertNotNull(decodedHotbar)
    assertEquals("Super Smoothie", decodedHotbar!!.first { it.slot == 4 }.itemName)
    assertEquals(900, decodedHotbar.first { it.slot == 4 }.intervalSeconds)
    assertFalse(decodedHotbar.first { it.slot == 4 }.enabled)

    val encodedPlanters = com.example.data.WorldPersistedSettings.encodePlanters(planters)
    val decodedPlanters = com.example.data.WorldPersistedSettings.decodePlanters(encodedPlanters)
    assertNotNull(decodedPlanters)
    assertEquals("Petal Planter", decodedPlanters!!.first { it.slotIndex == 1 }.planterType)
    assertEquals("Pepper Patch", decodedPlanters.first { it.slotIndex == 1 }.field)
    assertFalse(decodedPlanters.first { it.slotIndex == 1 }.autoHarvestAndReplant)
  }
}
