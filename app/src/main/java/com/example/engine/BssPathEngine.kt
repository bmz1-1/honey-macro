package com.example.engine

import com.example.model.ScreenPoint
import kotlin.math.atan2

data class PathStep(
    val angleDeg: Float,
    val durationMs: Long,
    val jump: Boolean = false,
    val label: String,
    val gliderDoubleTap: Boolean = false
)

object BssPathEngine {

    @Volatile
    var customRoutes: Map<String, List<PathStep>> = emptyMap()

    val viciousFieldOrder = listOf(
        "Pepper Patch",
        "Mountain Top Field",
        "Cactus Field",
        "Rose Field",
        "Spider Field",
        "Clover Field"
    )

    val windyFieldOrder = listOf(
        "Mountain Top Field",
        "Pine Tree Forest",
        "Pumpkin Patch",
        "Cactus Field",
        "Dandelion Field"
    )

    val stickBugTotemOrder = listOf(
        "Sunflower Field",
        "Dandelion Field",
        "Clover Field",
        "Spider Field",
        "Strawberry Field",
        "Bamboo Field",
        "Pineapple Patch"
    )

    val fireflyNightFieldOrder = listOf(
        "Pine Tree Forest",
        "Bamboo Field",
        "Mushroom Field",
        "Dandelion Field"
    )

    fun resolveRoute(targetKey: String, defaultRoute: List<PathStep>, hiveSlot: Int): List<PathStep> {
        val custom = customRoutes[targetKey]?.takeIf { it.isNotEmpty() }
        return applyHiveSlotOffset(hiveSlot, custom ?: defaultRoute)
    }

    fun hiveToFieldPreferredPath(fieldName: String, useCannonShortcuts: Boolean): List<PathStep> {
        val custom = customRoutes[fieldName]?.takeIf { it.isNotEmpty() }
        if (custom != null) return custom
        if (useCannonShortcuts) {
            hiveToFieldCannonPath(fieldName)?.let { return it }
        }
        return hiveToFieldPath(fieldName)
    }

    /**
     * Fast Red/Blue/Yellow Cannon + double-tap Glider launches for upper BSS fields.
     */
    fun hiveToFieldCannonPath(fieldName: String): List<PathStep>? = when (fieldName) {
        "Pine Tree Forest" -> listOf(
            PathStep(-90f, 920L, label = "Exit hive toward Red Cannon pad"),
            PathStep(-34f, 1180L, jump = true, label = "Board Red Cannon -> Launch + Glider to Pine Tree", gliderDoubleTap = true),
            PathStep(-118f, 900L, label = "Land & lock Pine Tree NW anchor")
        )
        "Mountain Top Field" -> listOf(
            PathStep(-90f, 920L, label = "Exit hive toward Red Cannon pad"),
            PathStep(-34f, 1180L, jump = true, label = "Launch Red Cannon straight to Mountain Top", gliderDoubleTap = true)
        )
        "Pumpkin Patch" -> listOf(
            PathStep(-90f, 920L, label = "Exit hive toward Red Cannon pad"),
            PathStep(-26f, 1120L, jump = true, label = "Launch Red Cannon -> Glide into Pumpkin Patch", gliderDoubleTap = true),
            PathStep(-90f, 700L, label = "Anchor in Pumpkin Patch")
        )
        "Cactus Field" -> listOf(
            PathStep(-90f, 920L, label = "Exit hive toward Red Cannon pad"),
            PathStep(18f, 1100L, jump = true, label = "Launch Red Cannon -> Glide to Cactus plateau", gliderDoubleTap = true)
        )
        "Rose Field" -> listOf(
            PathStep(-90f, 920L, label = "Exit hive toward Red Cannon pad"),
            PathStep(36f, 1080L, jump = true, label = "Launch Red Cannon -> Glide to Rose Field", gliderDoubleTap = true)
        )
        "Pineapple Patch" -> listOf(
            PathStep(-90f, 920L, label = "Exit hive toward Blue Cannon pad"),
            PathStep(-132f, 1150L, jump = true, label = "Launch Blue Cannon -> Glide to Pineapple", gliderDoubleTap = true)
        )
        "Pepper Patch" -> listOf(
            PathStep(-90f, 920L, label = "Exit hive toward Red Cannon pad"),
            PathStep(-34f, 1180L, jump = true, label = "Red Cannon -> Glide toward 35-Bee Pepper ridge", gliderDoubleTap = true),
            PathStep(24f, 1250L, jump = true, label = "Drop into Pepper Patch")
        )
        "Coconut Field" -> listOf(
            PathStep(-90f, 920L, label = "Exit hive toward Red Cannon pad"),
            PathStep(-34f, 1180L, jump = true, label = "Red Cannon -> Glide over 35-Bee Coconut ledge", gliderDoubleTap = true),
            PathStep(12f, 1150L, label = "Enter Coconut Field safe zone")
        )
        "Stump Field" -> listOf(
            PathStep(-90f, 920L, label = "Exit hive toward Blue/Red Cannon"),
            PathStep(-115f, 1180L, jump = true, label = "Cannon launch -> Glide straight onto Stump", gliderDoubleTap = true)
        )
        else -> null
    }

    /**
     * Calibrated virtual-thumbstick walk recipes from Hive -> Target Field.
     * Angles follow standard screen coordinates: 0° = Right, -90° = Forward/Up, 90° = Back/Down, 180° = Left.
     */
    fun hiveToFieldPath(fieldName: String): List<PathStep> = when (fieldName) {
        "Dandelion Field" -> listOf(
            PathStep(-90f, 1050L, label = "Exit hive toward starter plaza"),
            PathStep(-25f, 1150L, label = "Enter Dandelion Field")
        )
        "Sunflower Field" -> listOf(
            PathStep(-90f, 1100L, label = "Exit hive pad toward Sunflower"),
            PathStep(180f, 1300L, label = "Cross starter plaza left"),
            PathStep(-75f, 1500L, jump = true, label = "Enter Sunflower Field")
        )
        "Mushroom Field" -> listOf(
            PathStep(-90f, 1050L, label = "Leave hive toward 5-Bee starter ramp"),
            PathStep(20f, 1250L, label = "Enter Mushroom Field")
        )
        "Blue Flower Field" -> listOf(
            PathStep(-90f, 1150L, label = "Walk past starter plaza"),
            PathStep(-160f, 1350L, label = "Enter Blue Flower Field")
        )
        "Clover Field" -> listOf(
            PathStep(-90f, 1100L, label = "Leave hive toward Clover incline"),
            PathStep(30f, 1500L, jump = true, label = "Ascend Clover Field terrace")
        )
        "Spider Field" -> listOf(
            PathStep(-90f, 1150L, label = "Walk up toward 5-Bee gate"),
            PathStep(-90f, 1350L, jump = true, label = "Enter Spider Field")
        )
        "Strawberry Field" -> listOf(
            PathStep(-90f, 1000L, label = "Leave hive toward Blue/Red split"),
            PathStep(15f, 1400L, jump = true, label = "Ascend 10-Bee Strawberry ledge"),
            PathStep(-90f, 1100L, label = "Anchor inside Strawberry Field")
        )
        "Bamboo Field" -> listOf(
            PathStep(-90f, 1100L, label = "Walk past Black Bear"),
            PathStep(-140f, 1400L, jump = true, label = "Cross 15-Bee Bamboo bridge"),
            PathStep(-90f, 1050L, label = "Center in Bamboo Field")
        )
        "Pineapple Patch" -> listOf(
            PathStep(-90f, 1050L, label = "Leave hive toward 10-Bee staircase"),
            PathStep(-120f, 1550L, jump = true, label = "Climb into Pineapple Patch")
        )
        "Cactus Field" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Red Cannon"),
            PathStep(40f, 1500L, jump = true, label = "Cross into 15-Bee Cactus plateau"),
            PathStep(-90f, 950L, label = "Center in Cactus Field")
        )
        "Pumpkin Patch" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Red Cannon"),
            PathStep(-25f, 1550L, jump = true, label = "Climb 15-Bee Pumpkin ramp"),
            PathStep(-90f, 1000L, label = "Anchor in Pumpkin Patch")
        )
        "Pine Tree Forest" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Red Cannon"),
            PathStep(-35f, 1450L, jump = true, label = "Jump onto Red Cannon ramp"),
            PathStep(-90f, 1800L, jump = true, label = "Glide toward Pine Tree Forest"),
            PathStep(-125f, 1100L, label = "Center on Pine Tree NW anchor")
        )
        "Rose Field" -> listOf(
            PathStep(-90f, 1000L, label = "Leave hive toward Red HQ"),
            PathStep(35f, 1500L, jump = true, label = "Cross into 15-Bee Rose path"),
            PathStep(-85f, 1250L, label = "Position in Rose Field center")
        )
        "Mountain Top Field" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Red Cannon"),
            PathStep(-35f, 1450L, jump = true, label = "Ride Red Cannon to 25-Bee Mountain Top"),
            PathStep(-90f, 950L, label = "Center on Mountain Top plateau")
        )
        "Pepper Patch" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Red Cannon"),
            PathStep(18f, 1650L, jump = true, label = "Climb 35-Bee Red zone ramp"),
            PathStep(-55f, 1900L, jump = true, label = "Traverse to Pepper Patch"),
            PathStep(-90f, 900L, label = "Lock Pepper Patch center")
        )
        "Coconut Field" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 35-Bee gate"),
            PathStep(25f, 1750L, jump = true, label = "Ascend Coconut ramp"),
            PathStep(0f, 1600L, jump = true, label = "Enter Coconut Field safe zone")
        )
        "Stump Field" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Pineapple/Stump"),
            PathStep(-110f, 1700L, jump = true, label = "Climb toward Mountain / Stump"),
            PathStep(150f, 1200L, jump = true, label = "Drop onto Stump Field")
        )
        else -> listOf(
            PathStep(-90f, 1200L, label = "Walk forward from hive"),
            PathStep(-45f, 1400L, jump = true, label = "Navigate to $fieldName")
        )
    }

    /**
     * Pattern walking segments inside a BSS field using virtual joystick headings.
     */
    fun gatherPatternSteps(pattern: String): List<PathStep> = when (pattern) {
        "SPIRAL_HIVE" -> listOf(
            PathStep(-90f, 650L, label = "Spiral North"),
            PathStep(0f, 650L, label = "Spiral East"),
            PathStep(90f, 750L, label = "Spiral South"),
            PathStep(180f, 750L, label = "Spiral West")
        )
        "BOWTIE_DRIFT" -> listOf(
            PathStep(-45f, 700L, label = "Bowtie NE"),
            PathStep(90f, 620L, label = "Bowtie Drop E"),
            PathStep(-135f, 700L, label = "Bowtie NW"),
            PathStep(90f, 620L, label = "Bowtie Drop W")
        )
        "E_FIGURE" -> listOf(
            PathStep(0f, 780L, label = "E-Sweep Top Right"),
            PathStep(180f, 780L, label = "E-Sweep Mid Return"),
            PathStep(90f, 480L, label = "E-Sweep Step Down"),
            PathStep(0f, 780L, label = "E-Sweep Bottom Right")
        )
        "DIAMOND_SWEEP" -> listOf(
            PathStep(-45f, 660L, label = "Diamond NE"),
            PathStep(45f, 660L, label = "Diamond SE"),
            PathStep(135f, 660L, label = "Diamond SW"),
            PathStep(-135f, 660L, label = "Diamond NW")
        )
        else -> listOf( // CORNER_SNAKE
            PathStep(-90f, 680L, label = "Snake North Wall"),
            PathStep(0f, 720L, label = "Snake East Strafe"),
            PathStep(90f, 680L, label = "Snake South Return"),
            PathStep(180f, 720L, label = "Snake West Corner Anchor")
        )
    }

    /**
     * Hive -> Dispenser / Booster / Boss / Shrine / Blender walk recipes.
     */
    fun hiveToObjectivePath(objectiveId: String): List<PathStep> = when (objectiveId) {
        "wealth" -> listOf(
            PathStep(-90f, 950L, label = "Exit hive toward Red Cannon"),
            PathStep(-20f, 1500L, jump = true, label = "Climb onto Ticket/Wealth Clock ledge")
        )
        "blue_boost" -> listOf(
            PathStep(-90f, 1000L, label = "Walk toward Blue HQ"),
            PathStep(-145f, 1450L, jump = true, label = "Enter Blue HQ Booster pad")
        )
        "red_boost" -> listOf(
            PathStep(-90f, 1000L, label = "Walk toward Red HQ"),
            PathStep(35f, 1450L, jump = true, label = "Enter Red HQ Booster pad")
        )
        "blueberry" -> listOf(
            PathStep(-90f, 1000L, label = "Walk to Blue HQ"),
            PathStep(-160f, 1600L, jump = true, label = "Approach Blueberry Dispenser")
        )
        "glue" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Gummy Lair ramp"),
            PathStep(15f, 1400L, jump = true, label = "Enter Gummy Lair for Glue Dispenser")
        )
        "coconut" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 35-Bee gate"),
            PathStep(25f, 1750L, jump = true, label = "Approach Coconut Dispenser")
        )
        "wind_shrine" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 35-Bee Wind Shrine gate"),
            PathStep(18f, 1650L, jump = true, label = "Ascend Wind Shrine staircase"),
            PathStep(-90f, 1250L, jump = true, label = "Stand at Wind Shrine pedestal")
        )
        "sticker_stack" -> listOf(
            PathStep(-90f, 1000L, label = "Walk toward 15-Bee Badge Bearer plaza"),
            PathStep(140f, 1300L, jump = true, label = "Approach Sticker Stacker machine")
        )
        "blender" -> listOf(
            PathStep(-90f, 1050L, label = "Walk past Pro Bear shop toward Badge Guild"),
            PathStep(-30f, 1350L, jump = true, label = "Open Blender crafting station")
        )
        "balloon_blessing" -> listOf(
            PathStep(90f, 450L, label = "Step back toward Hive Balloon anchor"),
            PathStep(-90f, 450L, label = "Deflate Hive Balloon for Blessing stack")
        )
        "mondo" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Mountain Top"),
            PathStep(-35f, 1450L, jump = true, label = "Ride Red Cannon to Mountain Top"),
            PathStep(-90f, 1200L, label = "Engage Mondo Chick")
        )
        "king_beetle" -> listOf(
            PathStep(-90f, 1050L, label = "Walk past Blue Flower Field"),
            PathStep(-165f, 1650L, jump = true, label = "Enter King Beetle Lair")
        )
        "tunnel_bear" -> listOf(
            PathStep(-90f, 900L, label = "Leave hive toward Instant Converter"),
            PathStep(90f, 1500L, label = "Descend Tunnel Bear corridor")
        )
        "coco_crab" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 35-Bee gate"),
            PathStep(25f, 1800L, jump = true, label = "Enter Coconut Crab arena")
        )
        "memory_match" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Mountain Top"),
            PathStep(-35f, 1450L, jump = true, label = "Ride Red Cannon to Memory Match tower"),
            PathStep(-165f, 1100L, jump = true, label = "Stand on Night/Extreme Memory Match pad")
        )
        "ant_challenge" -> listOf(
            PathStep(-90f, 950L, label = "Exit hive toward 20-Bee Ant Field gate"),
            PathStep(30f, 1650L, jump = true, label = "Climb onto Ant Challenge pass pad"),
            PathStep(-90f, 900L, label = "Step inside Ant Challenge arena")
        )
        "stockings" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 5-Bee gate"),
            PathStep(-115f, 1400L, jump = true, label = "Approach Beesmas Stockings above shop")
        )
        "honey_wreath" -> listOf(
            PathStep(-90f, 800L, label = "Walk across starter plaza to Honey Wreath")
        )
        "samovar" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Red Cannon"),
            PathStep(42f, 1600L, jump = true, label = "Collect Gingerbread Samovar near Rose/Red")
        )
        "beesmas_feast" -> listOf(
            PathStep(-90f, 950L, label = "Climb 10-Bee staircase"),
            PathStep(18f, 1500L, jump = true, label = "Approach Beesmas Feast table")
        )
        "lid_art" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 30-Bee Onett area"),
            PathStep(-40f, 1850L, jump = true, label = "Activate Onett's Lid Art")
        )
        "snow_machine" -> listOf(
            PathStep(-90f, 1050L, label = "Walk toward Ticket Tent & Snow Machine"),
            PathStep(-135f, 1300L, jump = true, label = "Trigger Snow Machine")
        )
        "nectar_condenser" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 30-Bee Nectar Pot / Condenser"),
            PathStep(22f, 1650L, jump = true, label = "Climb 30-Bee stairs to Nectar Condenser"),
            PathStep(-65f, 1050L, label = "Bottle full nectar into Nectar Vial")
        )
        "robo_challenge" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 30-Bee Robo Challenge zone"),
            PathStep(-35f, 1450L, jump = true, label = "Ride Red Cannon to 30-Bee Robo Bear ridge"),
            PathStep(28f, 1550L, jump = true, label = "Approach Robo Bear Challenge terminal")
        )
        else -> listOf(
            PathStep(-90f, 1200L, label = "Navigate from Hive toward $objectiveId")
        )
    }

    fun bossCombatSteps(): List<PathStep> = listOf(
        PathStep(0f, 550L, jump = true, label = "Kite East"),
        PathStep(-90f, 550L, label = "Kite North"),
        PathStep(180f, 550L, jump = true, label = "Kite West"),
        PathStep(90f, 550L, label = "Kite South")
    )

    fun antChallengeStrafeSteps(): List<PathStep> = listOf(
        PathStep(0f, 700L, jump = true, label = "Ant Strafe East + Dodge"),
        PathStep(180f, 700L, jump = true, label = "Ant Strafe West + Dodge"),
        PathStep(-45f, 550L, jump = false, label = "Ant Sweep North-East"),
        PathStep(135f, 550L, jump = false, label = "Ant Sweep South-West")
    )

    fun roboBearCombatSteps(): List<PathStep> = listOf(
        PathStep(0f, 640L, jump = true, label = "RBC Strafe East + Dodge Cogmowers"),
        PathStep(-90f, 600L, jump = false, label = "RBC Push North Tokens"),
        PathStep(180f, 640L, jump = true, label = "RBC Strafe West + Clear Mosquitos"),
        PathStep(90f, 600L, jump = false, label = "RBC Drop South Anchor")
    )

    fun sproutOrbitalSweepSteps(): List<PathStep> = listOf(
        PathStep(-45f, 440L, label = "Sprout Perimeter NE"),
        PathStep(45f, 440L, label = "Sprout Perimeter SE"),
        PathStep(135f, 440L, label = "Sprout Perimeter SW"),
        PathStep(-135f, 440L, label = "Sprout Perimeter NW")
    )

    fun coconutCatchSteps(): List<PathStep> = listOf(
        PathStep(0f, 350L, jump = false, label = "Coconut Catcher East"),
        PathStep(90f, 350L, jump = false, label = "Coconut Catcher South"),
        PathStep(180f, 350L, jump = false, label = "Coconut Catcher West"),
        PathStep(-90f, 350L, jump = false, label = "Coconut Catcher North")
    )

    fun snailMicroNudgeSteps(): List<PathStep> = listOf(
        PathStep(0f, 240L, jump = false, label = "Snail center nudge E"),
        PathStep(180f, 240L, jump = true, label = "Snail center jump-nudge W"),
        PathStep(-90f, 220L, jump = false, label = "Snail center nudge N"),
        PathStep(90f, 220L, jump = false, label = "Snail center nudge S")
    )

    /**
     * Adjusts the first hive exit step based on claimed Hive Slot (1 = left end .. 6 = right end)
     * so Red Cannon, 10-Bee stairs, and HQ paths align consistently regardless of spawn pad.
     */
    fun applyHiveSlotOffset(hiveSlot: Int, route: List<PathStep>): List<PathStep> {
        if (route.isEmpty()) return route
        val clamped = hiveSlot.coerceIn(1, 6)
        val deltaFromCenter = 3.5f - clamped
        val offsetMs = (kotlin.math.abs(deltaFromCenter) * 260f).toLong().coerceIn(0L, 700L)
        if (offsetMs < 150L) return route
        val angle = if (deltaFromCenter > 0f) 0f else 180f // East if left of center, West if right
        val offsetStep = PathStep(
            angleDeg = angle,
            durationMs = offsetMs,
            jump = false,
            label = "Center from Hive Slot #$clamped"
        )
        return listOf(offsetStep) + route
    }

    fun hiveToQuestGiverPath(giver: String): List<PathStep> = when (giver.trim().lowercase()) {
        "black bear" -> listOf(
            PathStep(-90f, 1050L, label = "Walk across starter plaza toward Black Bear"),
            PathStep(-120f, 650L, label = "Stand on Black Bear quest pad")
        )
        "brown bear" -> listOf(
            PathStep(-90f, 1050L, label = "Exit hive toward Clover incline"),
            PathStep(28f, 1300L, jump = true, label = "Approach Brown Bear near Clover Field")
        )
        "mother bear" -> listOf(
            PathStep(-90f, 1050L, label = "Walk toward Sunflower / Starter Shop"),
            PathStep(165f, 1200L, label = "Stand by Mother Bear near Sunflower")
        )
        "panda bear" -> listOf(
            PathStep(-90f, 1100L, label = "Walk toward 5-Bee Brave Bee gate"),
            PathStep(25f, 1450L, jump = true, label = "Climb onto Panda Bear platform")
        )
        "science bear" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Red Cannon / 10-Bee ramp"),
            PathStep(-115f, 1550L, jump = true, label = "Climb to Science Bear deck above Pineapple")
        )
        "polar bear" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Red Cannon"),
            PathStep(-35f, 1450L, jump = true, label = "Ride Red Cannon toward 15-Bee zone"),
            PathStep(-55f, 1250L, jump = true, label = "Climb up to Polar Bear pot")
        )
        "bucko bee", "bucko" -> listOf(
            PathStep(-90f, 1000L, label = "Walk toward Blue HQ"),
            PathStep(-150f, 1650L, jump = true, label = "Enter Blue HQ to talk to Bucko Bee")
        )
        "riley bee", "riley" -> listOf(
            PathStep(-90f, 1000L, label = "Walk toward Red HQ"),
            PathStep(38f, 1650L, jump = true, label = "Enter Red HQ to talk to Riley Bee")
        )
        "dapper bear" -> listOf(
            PathStep(-90f, 1050L, label = "Leave hive toward Stump / 10-Bee shop"),
            PathStep(125f, 1550L, jump = true, label = "Enter Dapper Bear shop near Stump")
        )
        "spirit bear" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 35-Bee Wind zone"),
            PathStep(18f, 1650L, jump = true, label = "Ascend 35-Bee ramp to Spirit Bear")
        )
        "onett" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 30-Bee Onett area"),
            PathStep(-40f, 1850L, jump = true, label = "Climb onto Onett's Star Journey pad")
        )
        "gummy bear" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward Gummy Lair ramp"),
            PathStep(15f, 1500L, jump = true, label = "Approach Gummy Bear inside Gummy Lair")
        )
        "robo bear" -> listOf(
            PathStep(-90f, 950L, label = "Leave hive toward 30-Bee Robo Challenge area"),
            PathStep(28f, 1750L, jump = true, label = "Walk to Robo Bear terminal")
        )
        "bee bear" -> listOf(
            PathStep(-90f, 900L, label = "Walk out of hive pad toward Beesmas Bee Bear")
        )
        "stick bug" -> listOf(
            PathStep(-90f, 950L, label = "Walk past Mushroom toward Clover giant mushroom"),
            PathStep(35f, 1650L, jump = true, label = "Climb giant mushroom to Stick Bug")
        )
        "bubble bee man", "bbm" -> listOf(
            PathStep(-90f, 950L, label = "Climb 30-Bee Onett / BBM chimney route"),
            PathStep(-42f, 1950L, jump = true, label = "Approach Bubble Bee Man")
        )
        else -> listOf(
            PathStep(-90f, 1050L, label = "Walk from Hive toward $giver")
        )
    }

    fun matchingBoosterIdForField(fieldName: String): String = when (fieldName) {
        "Pine Tree Forest", "Bamboo Field", "Blue Flower Field", "Stump Field" -> "blue_boost"
        "Pepper Patch", "Rose Field", "Strawberry Field", "Mushroom Field" -> "red_boost"
        else -> "wealth"
    }

    /**
     * Resolves DSL shorthand names like "PineTree", "PepperPatch", "MountainTop" to canonical field names.
     */
    fun resolveFieldName(raw: String): String {
        val cleaned = raw.trim().replace("_", "").replace(" ", "").lowercase()
        if (cleaned.isEmpty()) return "Pine Tree Forest"
        return when (cleaned) {
            "pinetree", "pinetreeforest", "pine" -> "Pine Tree Forest"
            "pepper", "pepperpatch" -> "Pepper Patch"
            "coconut", "coconutfield", "coco" -> "Coconut Field"
            "rose", "rosefield" -> "Rose Field"
            "mountaintop", "mountaintopfield", "mtop" -> "Mountain Top Field"
            "pumpkin", "pumpkinpatch" -> "Pumpkin Patch"
            "pineapple", "pineapplepatch" -> "Pineapple Patch"
            "cactus", "cactusfield" -> "Cactus Field"
            "spider", "spiderfield" -> "Spider Field"
            "bamboo", "bamboofield" -> "Bamboo Field"
            "strawberry", "strawberryfield", "straw" -> "Strawberry Field"
            "blueflower", "blueflowerfield", "blue" -> "Blue Flower Field"
            "clover", "cloverfield" -> "Clover Field"
            "mushroom", "mushroomfield", "shroom" -> "Mushroom Field"
            "sunflower", "sunflowerfield", "sun" -> "Sunflower Field"
            "dandelion", "dandelionfield", "dand" -> "Dandelion Field"
            "stump", "stumpfield" -> "Stump Field"
            else -> com.example.model.MacroCatalog.fields.firstOrNull {
                it.replace(" ", "").lowercase().contains(cleaned)
            } ?: raw.trim()
        }
    }

    /**
     * Computes joystick angle in degrees to steer the player toward a detected token on screen.
     */
    fun angleTowardScreenPoint(point: ScreenPoint): Float {
        val dx = point.x - 0.5f
        val dy = point.y - 0.5f
        return Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    }

    /**
     * Converts the current calibrated play-area quadrant activity into a gentle
     * direction bias. This is screen-region activity, not avatar/world position.
     * Values are expected in NW, NE, SE, SW order and normalized to a total of 1.
     */
    fun adaptiveHeatAngle(activity: List<Float>, minimumSpread: Float = 0.10f): Float? {
        if (activity.size != 4 || activity.any { !it.isFinite() || it < 0f }) return null
        val total = activity.sum()
        if (total <= 0.001f) return null
        val normalized = activity.map { it / total }
        val spread = (normalized.maxOrNull() ?: 0f) - (normalized.minOrNull() ?: 0f)
        if (spread < minimumSpread) return null
        val northWest = normalized[0]
        val northEast = normalized[1]
        val southEast = normalized[2]
        val southWest = normalized[3]
        val x = (northEast + southEast) - (northWest + southWest)
        val y = (southEast + southWest) - (northWest + northEast)
        if (kotlin.math.hypot(x.toDouble(), y.toDouble()) < 0.12) return null
        return Math.toDegrees(atan2(y.toDouble(), x.toDouble())).toFloat()
    }

    fun quadrantBiasAngle(quadrant: String): Float? = when (quadrant) {
        "NW" -> -135f
        "NE" -> -45f
        "SE" -> 45f
        "SW" -> 135f
        else -> null
    }
}
