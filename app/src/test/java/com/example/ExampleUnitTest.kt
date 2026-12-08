package com.example

import com.example.engine.MacroScriptParser
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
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
}
