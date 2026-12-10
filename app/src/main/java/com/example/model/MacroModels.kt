package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class MacroProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Pine Tree AFK",
    val targetField: String = "Pine Tree Forest",
    val fieldRotationEnabled: Boolean = false,
    val rotationFields: String = "Pine Tree Forest,Blue Flower Field,Bamboo Field",
    val rotationMinutesPerField: Long = 15L,
    val gatherPattern: String = "CORNER_SNAKE",
    val autoQuestsEnabled: Boolean = true,
    val questGivers: String = "Black Bear,Polar Bear,Bucko Bee,Riley Bee",
    val autoTokenPickupEnabled: Boolean = true,
    val tokenPriority: String = "LINK_AND_ABILITY",
    val autoHiveUpgradeEnabled: Boolean = true,
    val hiveUpgradeStrategy: String = "BALANCED_SLOTS",
    val autoGearUpgradeEnabled: Boolean = true,
    val gearTargetTier: String = "PETAL_WAND",
    val antiBanEnabled: Boolean = true,
    val jitterPercent: Long = 18L,
    val bezierCurvePaths: Boolean = true,
    val microBreakMinutes: Long = 25L,
    val antiFieldDriftEnabled: Boolean = true,
    val driftSensitivity: Long = 82L,
    val recalibrateEveryLoops: Long = 8L,
    val autoReconnectEnabled: Boolean = true,
    val reconnectCooldownSec: Long = 15L,
    val perFieldOverrides: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MacroScript(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "GATHER_LOOP",
    val loopCount: Long = 0L,
    val estimatedCycleSec: Long = 90L,
    val scriptBody: String = "",
    val antiBanWrapped: Boolean = true,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MacroSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileName: String = "",
    val targetField: String = "",
    val durationSeconds: Long = 0L,
    val honeyEarned: Long = 0L,
    val honeyPerHour: Long = 0L,
    val tokensCollected: Long = 0L,
    val questsCompleted: Long = 0L,
    val upgradesPerformed: Long = 0L,
    val driftCorrections: Long = 0L,
    val reconnectCount: Long = 0L,
    val antiBanScore: Long = 98L,
    // Text-only runtime event snapshot captured at stop; no screenshots or game inputs are stored.
    val eventLog: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class MacroStatus(val label: String) {
    IDLE("Standby"),
    WALKING_TO_FIELD("Pathing to Field"),
    RUNNING("Farming Active"),
    CONVERTING("Converting at Hive"),
    PAUSED("Paused"),
    RECALIBRATING("Drift Anchor Reset"),
    MICRO_BREAK("Anti-Ban Break"),
    RECONNECTING("Auto-Reconnecting")
}

enum class LogCategory(val label: String) {
    FARM("FARM"),
    QUEST("QUEST"),
    TOKEN("TOKEN"),
    HIVE("HIVE"),
    GEAR("GEAR"),
    ANTIBAN("SHIELD"),
    DRIFT("DRIFT"),
    RECONNECT("NET"),
    SCRIPT("SCRIPT"),
    VISION("VISION"),
    BOOST("BOOST"),
    WEBHOOK("HOOK")
}

data class MacroLogEntry(
    val id: Long,
    val timestampLabel: String,
    val category: LogCategory,
    val message: String
)

data class MacroRuntimeState(
    val status: MacroStatus = MacroStatus.IDLE,
    val activeProfileId: String = "",
    val activeProfileName: String = "Pine Tree Revolution",
    val activeField: String = "Pine Tree Forest",
    val activeScriptTitle: String = "Built-in Revolution Loop",
    val currentActionLabel: String = "Ready — tap Start or use Floating Tap Pill",
    val currentStepIndex: Int = 0,
    val totalStepsInCycle: Int = 6,
    val loopCountCompleted: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val honeyEarned: Long = 0L,
    val honeyPerHour: Long = 0L,
    val bestHoneyPerHour: Long = 0L,
    val tokensCollected: Long = 0L,
    val questsCompleted: Long = 0L,
    val upgradesPerformed: Long = 0L,
    val driftCorrections: Long = 0L,
    val reconnectCount: Long = 0L,
    val bagFillPercent: Int = 0,
    val conversionsCompleted: Long = 0L,
    val driftOffsetX: Float = 0f,
    val driftOffsetY: Float = 0f,
    val antiBanSafetyScore: Int = 98,
    val jitterMsLastStep: Long = 0L,
    val accessibilityConnected: Boolean = false,
    val visionProjectionActive: Boolean = false,
    val watchdogPingMs: Long = 42L,
    val batteryTempC: Float = 31.4f,
    val batteryPercent: Int = 100,
    val batteryCharging: Boolean = false,
    val thermalPaused: Boolean = false,
    val activeQuestFieldOverride: String? = null,
    val sproutOrPuffDetected: Boolean = false,
    val sproutHoldActive: Boolean = false,
    val rareEventLabel: String = "",
    val boostRotationActive: Boolean = false,
    val boostRemainingSeconds: Long = 0L,
    val rotationRemainingSeconds: Long = 0L,
    val stumpSnailActive: Boolean = false,
    val nightHuntActive: Boolean = false,
    val pathRecordingTarget: String = "",
    val pathRecordingLegCount: Int = 0,
    val customRecordedRouteCount: Int = 0,
    val hottestQuadrant: String = "CENTER",
    val activeBoostOcrLabel: String = "",
    val amuletOcrHint: String = "",
    val roboCardHint: String = "",
    val estimatedTimeToGoalSec: Long = 0L,
    val remainingSessionLimitSec: Long = 0L,
    val discordMessagesSent: Int = 0,
    val cameraAlignmentsDone: Long = 0L,
    val liveHoneyOcrText: String = "",
    val stuckSeconds: Int = 0,
    val windyBeeDetected: Boolean = false,
    val stickerSpottedLabel: String = "",
    val sparklineRates: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L),
    val honeyEarnedHistory: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L),
    val bagFillHistory: List<Int> = listOf(0, 0, 0, 0, 0, 0),
    val tokensHistory: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L),
    val queuedObjectives: List<String> = emptyList(),
    val logs: List<MacroLogEntry> = emptyList()
)

data class AfkPreferences(
    val floatingTapEnabled: Boolean = true,
    val systemOverlayEnabled: Boolean = false,
    val oledNightDimmer: Boolean = false,
    val thermalGuardEnabled: Boolean = true,
    val maxTempCelsius: Float = 42f,
    val autoSaveSessionOnStop: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val audioAlertsEnabled: Boolean = false,
    val stayAwakeDuringMacro: Boolean = true,
    val fieldCycleResetToHive: Boolean = true,
    val vipServerUrl: String = "",
    val discordWebhookUrl: String = "",
    val discordHourlyReportEnabled: Boolean = true,
    val discordAlertsEnabled: Boolean = true,
    val lowBatteryGuardEnabled: Boolean = true,
    val minBatteryPercent: Int = 15,
    val honeyGoalAmount: Long = 100_000_000_000L,
    val maxSessionMinutes: Int = 0,
    val cameraAlignOnReset: Boolean = true,
    val cameraZoomPinches: Int = 2,
    val walkSpeedMultiplier: Float = 1.0f,
    val scheduleEnabled: Boolean = false,
    val scheduleStartHour: Int = 22,
    val scheduleStopHour: Int = 7,
    val hiveSlot: Int = 3,
    val autoClaimAnyAvailableHive: Boolean = true,
    val safeJellyRollEnabled: Boolean = false,
    val jellyHotbarSlot: Int = 1,
    val maxJellyPerPass: Int = 35,
    val frozenWatchdogEnabled: Boolean = true,
    val chatAlertEnabled: Boolean = true,
    val pauseOnChatMention: Boolean = false,
    val chatWatchKeyword: String = "",
    val amuletOcrGuardEnabled: Boolean = true,
    val roboCardScannerEnabled: Boolean = true,
    val feedTreatHotbarSlot: Int = 3,
    val neonberryHotbarSlot: Int = 4,
    val bitterberryHotbarSlot: Int = 5,
    val antiIdleJumpEnabled: Boolean = true,
    val dayNightProfileSwitchEnabled: Boolean = false,
    val overnightProfileName: String = "",
    val floatingMiniMode: Boolean = false,
    val floatingOpacity: Float = 0.95f,
    val dashboardShowChecklist: Boolean = true,
    val dashboardShowGraphs: Boolean = true,
    val dashboardShowRecentActivity: Boolean = true
)

data class ScriptTemplateItem(
    val title: String,
    val category: String,
    val description: String,
    val scriptBody: String
)

data class FieldGatherOverride(
    val field: String,
    val pattern: String? = null,
    val minutes: Long? = null
)

object MacroCatalog {
    fun parsePerFieldOverrides(raw: String): Map<String, FieldGatherOverride> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(";")
            .mapNotNull { entry ->
                val parts = entry.split("|")
                val fieldName = parts.getOrNull(0)?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val patternVal = parts.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
                val minutesVal = parts.getOrNull(2)?.trim()?.toLongOrNull()?.coerceIn(3L, 120L)
                if (patternVal == null && minutesVal == null) null
                else fieldName to FieldGatherOverride(fieldName, patternVal, minutesVal)
            }
            .toMap()
    }

    fun formatPerFieldOverrides(overrides: Map<String, FieldGatherOverride>): String {
        return overrides.values
            .filter { it.field.isNotBlank() && (it.pattern != null || it.minutes != null) }
            .joinToString(";") { ov ->
                "${ov.field}|${ov.pattern.orEmpty()}|${ov.minutes?.toString().orEmpty()}"
            }
    }

    val fields = listOf(
        "Pine Tree Forest",
        "Pepper Patch",
        "Coconut Field",
        "Rose Field",
        "Mountain Top Field",
        "Pumpkin Patch",
        "Pineapple Patch",
        "Cactus Field",
        "Spider Field",
        "Bamboo Field",
        "Strawberry Field",
        "Blue Flower Field",
        "Clover Field",
        "Mushroom Field",
        "Sunflower Field",
        "Dandelion Field",
        "Stump Field"
    )

    val patterns = listOf(
        "CORNER_SNAKE" to "Corner Snake (Best Anti-Drift)",
        "SPIRAL_HIVE" to "Spiral Hive Sweep",
        "BOWTIE_DRIFT" to "Bowtie Vector Lock",
        "E_FIGURE" to "E-Pattern Wide Sweep",
        "DIAMOND_SWEEP" to "Diamond Token Sweep"
    )

    val tokenPriorities = listOf(
        "LINK_AND_ABILITY" to "Link + Ability Tokens",
        "ALL_TOKENS" to "Sweep All Tokens",
        "MYTHIC_PRIORITY" to "Mythic & Festive Priority"
    )

    val hiveStrategies = listOf(
        "BALANCED_SLOTS" to "Balanced Slots + Gifted",
        "EVENT_BEES_FIRST" to "Event & Mythic Bees First",
        "MYTHIC_HUNT" to "Save Jelly for Mythics"
    )

    val gearTiers = listOf(
        "PORCELAIN_DIPPER" to "Porcelain Dipper & Port-O-Hive",
        "PETAL_WAND" to "Petal Wand & Petal Belt",
        "DARK_SCYTHE" to "Dark Scythe / Endgame Red",
        "TIDE_POPPER" to "Tide Popper / Endgame Blue",
        "GUMMY_BALLER" to "Gummy Baller / Endgame White"
    )

    val questGivers = listOf(
        "Black Bear",
        "Brown Bear",
        "Mother Bear",
        "Panda Bear",
        "Science Bear",
        "Polar Bear",
        "Bucko Bee",
        "Riley Bee",
        "Dapper Bear",
        "Spirit Bear",
        "Onett",
        "Gummy Bear",
        "Robo Bear",
        "Bee Bear",
        "Stick Bug",
        "Bubble Bee Man"
    )

    val scriptCategories = listOf(
        "GATHER_LOOP",
        "QUEST_RUNNER",
        "HIVE_UPGRADE",
        "BOSS_TIMER",
        "CUSTOM"
    )

    data class HiveBuildGuide(
        val buildLabel: String,
        val summary: String,
        val keyKeepers: List<String>,
        val avoidTips: String
    )

    private val blueKeepers = listOf(
        "Buoyant", "Tadpole", "Fuzzy", "Diamond", "Frosty", "Bubble", "Ninja",
        "Music", "Commander", "Looker", "Bumble", "Cool", "Shocked", "Hasty",
        "Tabby", "Gummy", "Festive", "Vicious", "Cobalt", "Bear", "Digital"
    )

    private val redKeepers = listOf(
        "Spicy", "Precise", "Vector", "Fuzzy", "Shy", "Riley", "Demon",
        "Rage", "Carpenter", "Music", "Commander", "Rad", "Brave",
        "Tabby", "Gummy", "Festive", "Vicious", "Crimson", "Digital"
    )

    private val mixedKeepers = listOf(
        "Buoyant", "Tadpole", "Spicy", "Precise", "Vector", "Fuzzy",
        "Carpenter", "Music", "Baby", "Commander", "Looker", "Hasty",
        "Tabby", "Gummy", "Festive", "Photon", "Windy", "Digital"
    )

    private val mythicOnlyKeepers = listOf(
        "Buoyant", "Tadpole", "Spicy", "Precise", "Vector", "Fuzzy", "Mythic"
    )

    fun detectHiveBuildType(profile: MacroProfile): String {
        val nameLower = profile.name.lowercase()
        val field = profile.targetField
        val blueFields = setOf("Pine Tree Forest", "Blue Flower Field", "Bamboo Field", "Stump Field")
        val redFields = setOf("Pepper Patch", "Rose Field", "Strawberry Field", "Mushroom Field")
        return when {
            profile.gearTargetTier == "TIDE_POPPER" || nameLower.contains("blue") || field in blueFields -> "BLUE"
            profile.gearTargetTier == "DARK_SCYTHE" || nameLower.contains("red") || field in redFields -> "RED"
            else -> "MIXED"
        }
    }

    fun hiveBuildGuide(profile: MacroProfile): HiveBuildGuide = when (detectHiveBuildType(profile)) {
        "BLUE" -> HiveBuildGuide(
            buildLabel = "Blue Hive Build",
            summary = "Target 16-18 Buoyant + 10-12 Tadpole, plus 1 Gifted each of Frosty, Bubble, Ninja, Diamond, Music, Commander, Looker, Bumble, Cool, and Event bees (Tabby, Gummy, Festive, Vicious, Bear).",
            keyKeepers = blueKeepers,
            avoidTips = "Until Supreme Star Amulet (Pop Star), keep 1x Gifted Frosty & Bubble for blue bomb/bubble synergy and never roll over Gifted Events."
        )
        "RED" -> HiveBuildGuide(
            buildLabel = "Red Hive Build",
            summary = "Target 10-12 Precise + 9-11 Spicy + 3-4 Vector + 1-2 Fuzzy, plus Gifted Shy, Riley, Rage, Carpenter, Music, Commander, and Red Events.",
            keyKeepers = redKeepers,
            avoidTips = "Prioritize Gifted Spicy/Precise/Vector synergy (Scorching + Saw SSA) before cutting mixed utility bees."
        )
        else -> HiveBuildGuide(
            buildLabel = "Mixed / Quest Build",
            summary = "Keep 1 of every Gifted bee type for Star Amulet progress (35-40 Gifted types), plus balanced Carpenters, Music, Baby, and Event bees.",
            keyKeepers = mixedKeepers,
            avoidTips = "Do not go single-color until you finish Spirit Bear / Black Bear / Science Bear main questlines and unlock SSA."
        )
    }

    fun targetKeepersForStrategy(profile: MacroProfile): Set<String> {
        val guide = hiveBuildGuide(profile)
        return when (profile.hiveUpgradeStrategy) {
            "MYTHIC_HUNT" -> (mythicOnlyKeepers + "Gifted").toSet()
            "EVENT_BEES_FIRST" -> (guide.keyKeepers + listOf("Gifted", "Mythic")).toSet()
            else -> (guide.keyKeepers + listOf("Gifted", "Mythic")).toSet()
        }
    }

    fun targetMutationsForBuild(profile: MacroProfile): Set<String> = when (detectHiveBuildType(profile)) {
        "BLUE" -> setOf("convert", "bar", "ability", "gather")
        "RED" -> setOf("attack", "bar", "ability", "gather", "convert")
        else -> setOf("convert", "ability", "gather", "bar", "attack")
    }

    fun recommendRoboCard(rawText: String, profile: MacroProfile): String {
        val lower = rawText.lowercase()
        val build = detectHiveBuildType(profile)
        return when {
            build == "BLUE" && (lower.contains("blue") || lower.contains("bubble") || lower.contains("capacity")) ->
                "Robo OCR: Pick BLUE / Capacity card"
            build == "RED" && (lower.contains("red") || lower.contains("flame") || lower.contains("attack") || lower.contains("crit")) ->
                "Robo OCR: Pick RED / Attack / Crit card"
            lower.contains("ability") || lower.contains("pollen") || lower.contains("convert") ->
                "Robo OCR: Pick Bee Ability / Convert card"
            else -> "Robo OCR: Upgrade cards visible ($build priority)"
        }
    }

    fun evaluateAmuletText(rawText: String, profile: MacroProfile): String {
        val lower = rawText.lowercase()
        val build = detectHiveBuildType(profile)
        val hasPop = lower.contains("pop star")
        val hasShower = lower.contains("star shower") || lower.contains("guiding")
        val hasScorch = lower.contains("scorching")
        val hasSaw = lower.contains("star saw")
        return when {
            build == "BLUE" && hasPop && hasShower -> "SSA KEEP: Double Passive (Pop + Shower)!"
            build == "BLUE" && hasPop -> "SSA Blue Match: Pop Star detected"
            build == "RED" && hasScorch && hasSaw -> "SSA KEEP: Double Passive (Scorch + Saw)!"
            build == "RED" && (hasScorch || hasSaw) -> "SSA Red Match detected"
            lower.contains("pop star") || lower.contains("scorching") || lower.contains("gummy star") ->
                "Amulet Passive Spotted — verify stats before Keep/Replace"
            else -> ""
        }
    }

    data class HivePreset(
        val id: String,
        val title: String,
        val subtitle: String,
        val profileName: String,
        val targetField: String,
        val fieldRotationEnabled: Boolean,
        val rotationFields: String,
        val rotationMinutesPerField: Long,
        val gatherPattern: String,
        val autoQuestsEnabled: Boolean,
        val questGivers: String,
        val autoTokenPickupEnabled: Boolean,
        val tokenPriority: String,
        val autoHiveUpgradeEnabled: Boolean,
        val hiveUpgradeStrategy: String,
        val autoGearUpgradeEnabled: Boolean,
        val gearTargetTier: String,
        val jitterPercent: Long,
        val microBreakMinutes: Long,
        val driftSensitivity: Long,
        val recalibrateEveryLoops: Long,
        val bagConvertThresholdPercent: Int,
        val sprinklerType: String,
        val balloonBlessingCheckEnabled: Boolean,
        val windShrineItem: String,
        val blenderRecipe: String,
        val walkSpeedMultiplier: Float
    )

    val hivePresets = listOf(
        HivePreset(
            id = "mid_early_blue",
            title = "Mid-Early Blue",
            subtitle = "Pine Tree • Diamond Drencher • Bucko/Polar",
            profileName = "Mid-Early Blue Hive",
            targetField = "Pine Tree Forest",
            fieldRotationEnabled = false,
            rotationFields = "Pine Tree Forest,Blue Flower Field,Bamboo Field",
            rotationMinutesPerField = 20L,
            gatherPattern = "CORNER_SNAKE",
            autoQuestsEnabled = true,
            questGivers = "Black Bear,Polar Bear,Bucko Bee,Spirit Bear",
            autoTokenPickupEnabled = true,
            tokenPriority = "LINK_AND_ABILITY",
            autoHiveUpgradeEnabled = true,
            hiveUpgradeStrategy = "BALANCED_SLOTS",
            autoGearUpgradeEnabled = true,
            gearTargetTier = "PETAL_WAND",
            jitterPercent = 18L,
            microBreakMinutes = 25L,
            driftSensitivity = 86L,
            recalibrateEveryLoops = 6L,
            bagConvertThresholdPercent = 95,
            sprinklerType = "Diamond Drencher",
            balloonBlessingCheckEnabled = true,
            windShrineItem = "Field Dice",
            blenderRecipe = "Blue Extract",
            walkSpeedMultiplier = 1.0f
        ),
        HivePreset(
            id = "endgame_blue",
            title = "Endgame Blue",
            subtitle = "Pine Tree • Supreme Saturator • Tide Popper",
            profileName = "Endgame Blue Hive",
            targetField = "Pine Tree Forest",
            fieldRotationEnabled = false,
            rotationFields = "Pine Tree Forest,Stump Field,Bamboo Field",
            rotationMinutesPerField = 30L,
            gatherPattern = "CORNER_SNAKE",
            autoQuestsEnabled = false,
            questGivers = "Bucko Bee,Polar Bear",
            autoTokenPickupEnabled = true,
            tokenPriority = "LINK_AND_ABILITY",
            autoHiveUpgradeEnabled = false,
            hiveUpgradeStrategy = "MYTHIC_HUNT",
            autoGearUpgradeEnabled = false,
            gearTargetTier = "TIDE_POPPER",
            jitterPercent = 16L,
            microBreakMinutes = 30L,
            driftSensitivity = 90L,
            recalibrateEveryLoops = 5L,
            bagConvertThresholdPercent = 96,
            sprinklerType = "Supreme Saturator",
            balloonBlessingCheckEnabled = true,
            windShrineItem = "Cloud Vial",
            blenderRecipe = "Blue Extract",
            walkSpeedMultiplier = 1.15f
        ),
        HivePreset(
            id = "red_pepper",
            title = "Red Hive",
            subtitle = "Pepper Patch • Bowtie • Dark Scythe",
            profileName = "Red Pepper Hive",
            targetField = "Pepper Patch",
            fieldRotationEnabled = false,
            rotationFields = "Pepper Patch,Rose Field,Strawberry Field",
            rotationMinutesPerField = 20L,
            gatherPattern = "BOWTIE_DRIFT",
            autoQuestsEnabled = true,
            questGivers = "Riley Bee,Polar Bear,Black Bear",
            autoTokenPickupEnabled = true,
            tokenPriority = "MYTHIC_PRIORITY",
            autoHiveUpgradeEnabled = false,
            hiveUpgradeStrategy = "EVENT_BEES_FIRST",
            autoGearUpgradeEnabled = true,
            gearTargetTier = "DARK_SCYTHE",
            jitterPercent = 20L,
            microBreakMinutes = 20L,
            driftSensitivity = 88L,
            recalibrateEveryLoops = 5L,
            bagConvertThresholdPercent = 94,
            sprinklerType = "Supreme Saturator",
            balloonBlessingCheckEnabled = false,
            windShrineItem = "Field Dice",
            blenderRecipe = "Red Extract",
            walkSpeedMultiplier = 1.1f
        ),
        HivePreset(
            id = "quest_mixed",
            title = "Quest Grinder",
            subtitle = "Field Rotation • All Tokens • Bear Quests",
            profileName = "Quest & Nectar Mixed",
            targetField = "Mountain Top Field",
            fieldRotationEnabled = true,
            rotationFields = "Mountain Top Field,Pine Tree Forest,Pineapple Patch,Rose Field",
            rotationMinutesPerField = 12L,
            gatherPattern = "DIAMOND_SWEEP",
            autoQuestsEnabled = true,
            questGivers = "Black Bear,Polar Bear,Bucko Bee,Riley Bee,Spirit Bear",
            autoTokenPickupEnabled = true,
            tokenPriority = "ALL_TOKENS",
            autoHiveUpgradeEnabled = true,
            hiveUpgradeStrategy = "BALANCED_SLOTS",
            autoGearUpgradeEnabled = true,
            gearTargetTier = "PETAL_WAND",
            jitterPercent = 18L,
            microBreakMinutes = 25L,
            driftSensitivity = 82L,
            recalibrateEveryLoops = 6L,
            bagConvertThresholdPercent = 92,
            sprinklerType = "Diamond Drencher",
            balloonBlessingCheckEnabled = true,
            windShrineItem = "Cloud Vial",
            blenderRecipe = "Enzymes",
            walkSpeedMultiplier = 1.0f
        )
    )

    fun starterProfiles(userId: String): List<MacroProfile> = listOf(
        MacroProfile(
            userId = userId,
            name = "Revolution Pine AFK",
            targetField = "Pine Tree Forest",
            gatherPattern = "CORNER_SNAKE",
            autoQuestsEnabled = true,
            questGivers = "Bucko Bee,Polar Bear,Black Bear,Spirit Bear",
            autoTokenPickupEnabled = true,
            tokenPriority = "LINK_AND_ABILITY",
            autoHiveUpgradeEnabled = true,
            hiveUpgradeStrategy = "BALANCED_SLOTS",
            autoGearUpgradeEnabled = true,
            gearTargetTier = "TIDE_POPPER",
            antiBanEnabled = true,
            jitterPercent = 18L,
            bezierCurvePaths = true,
            microBreakMinutes = 25L,
            antiFieldDriftEnabled = true,
            driftSensitivity = 86L,
            recalibrateEveryLoops = 6L,
            autoReconnectEnabled = true,
            reconnectCooldownSec = 15L,
            active = true
        ),
        MacroProfile(
            userId = userId,
            name = "Pepper Quest Speedrun",
            targetField = "Pepper Patch",
            gatherPattern = "BOWTIE_DRIFT",
            autoQuestsEnabled = true,
            questGivers = "Riley Bee,Black Bear,Polar Bear",
            autoTokenPickupEnabled = true,
            tokenPriority = "MYTHIC_PRIORITY",
            autoHiveUpgradeEnabled = false,
            hiveUpgradeStrategy = "EVENT_BEES_FIRST",
            autoGearUpgradeEnabled = true,
            gearTargetTier = "DARK_SCYTHE",
            antiBanEnabled = true,
            jitterPercent = 22L,
            bezierCurvePaths = true,
            microBreakMinutes = 20L,
            antiFieldDriftEnabled = true,
            driftSensitivity = 90L,
            recalibrateEveryLoops = 5L,
            autoReconnectEnabled = true,
            reconnectCooldownSec = 12L,
            active = false
        )
    )

    fun starterScripts(userId: String): List<MacroScript> = listOf(
        MacroScript(
            userId = userId,
            title = "Revolution Full-Auto Pine",
            description = "Corner-locked Pine Tree farm with link token sweep, hive convert, and anchor reset.",
            category = "GATHER_LOOP",
            loopCount = 0L,
            estimatedCycleSec = 95L,
            scriptBody = """
                # Honey Macro Revolution DSL v2
                RECONNECT_CHECK COOLDOWN=15s
                MOVE_TO FIELD=PineTree BEZIER=true
                DRIFT_CHECK SENSITIVITY=86 ANCHOR=CORNER_NW
                PATTERN CORNER_SNAKE JITTER=18%
                COLLECT_TOKENS PRIORITY=LINK_AND_ABILITY
                QUEST_CYCLE GIVERS=Bucko,Polar,BlackBear
                HIVE_UPGRADE STRATEGY=BALANCED_SLOTS
                GEAR_UPGRADE TARGET=TIDE_POPPER
                ANTI_BAN_BREAK EVERY=25m
            """.trimIndent(),
            antiBanWrapped = true,
            pinned = true
        ),
        MacroScript(
            userId = userId,
            title = "Polar + Bucko Quest Chain",
            description = "Rotates between quest givers, checks field objectives, and turns in automatically.",
            category = "QUEST_RUNNER",
            loopCount = 12L,
            estimatedCycleSec = 140L,
            scriptBody = """
                QUEST_CYCLE GIVERS=Polar,Bucko,Riley
                MOVE_TO FIELD=Bamboo BEZIER=true
                PATTERN SPIRAL_HIVE JITTER=20%
                COLLECT_TOKENS PRIORITY=ALL_TOKENS
                DRIFT_CHECK SENSITIVITY=80 ANCHOR=HIVE_PAD
                WAIT SECONDS=4
            """.trimIndent(),
            antiBanWrapped = true,
            pinned = false
        )
    )

    val honeyGoalPresets = listOf(
        10_000_000_000L to "10B",
        100_000_000_000L to "100B",
        1_000_000_000_000L to "1T",
        10_000_000_000_000L to "10T"
    )

    val sessionLimitOptions = listOf(
        0 to "Infinite",
        120 to "2h",
        240 to "4h",
        480 to "8h",
        720 to "12h"
    )

    val scriptTemplates = listOf(
        ScriptTemplateItem(
            title = "Mid-Early Blue Full Auto",
            category = "GATHER_LOOP",
            description = "Pine Tree Diamond Drencher loop with Camera Align, Vision convert, Wealth Clock, Field Dice shrine, and Blue Extract blend.",
            scriptBody = """
                RECONNECT_CHECK COOLDOWN=15s;
                CAMERA_ALIGN PINCHES=2;
                CLAIM_WORLD ID=wealth;
                CLAIM_WORLD ID=blue_boost;
                MOVE_TO FIELD=PineTree BEZIER=true;
                PLACE_SPRINKLER TYPE=DiamondDrencher;
                PATTERN CORNER_SNAKE JITTER=18%;
                COLLECT_TOKENS PRIORITY=LINK_AND_ABILITY;
                CHECK_VISION;
                CONVERT_HIVE;
                WIND_SHRINE ITEM=FieldDice;
                BLEND RECIPE=BlueExtract;
                DRIFT_CHECK SENSITIVITY=86 ANCHOR=CORNER_NW;
                ANTI_BAN_BREAK EVERY=25m;
            """.trimIndent()
        ),
        ScriptTemplateItem(
            title = "Pine 4x Mega Boost",
            category = "GATHER_LOOP",
            description = "Blue field boost + Glitter + Loaded Dice + Tropical Drink rotation.",
            scriptBody = """
                RECONNECT_CHECK COOLDOWN=12s;
                CLAIM_WORLD ID=blue_boost;
                USE_ITEM SLOT=4 ITEM=Glitter;
                USE_ITEM SLOT=7 ITEM=LoadedDice;
                USE_ITEM SLOT=5 ITEM=TropicalDrink;
                MOVE_TO FIELD=PineTree BEZIER=true;
                PLACE_SPRINKLER TYPE=SupremeSaturator;
                PATTERN CORNER_SNAKE JITTER=16%;
                COLLECT_TOKENS PRIORITY=LINK_AND_ABILITY;
                CHECK_VISION;
                DRIFT_CHECK SENSITIVITY=90 ANCHOR=CORNER_NW;
            """.trimIndent()
        ),
        ScriptTemplateItem(
            title = "Blue Hive + Mondo",
            category = "BOSS_TIMER",
            description = "Pine Tree farming synced with Wealth Clock and Mondo Chick timer.",
            scriptBody = """
                RECONNECT_CHECK COOLDOWN=15s;
                CLAIM_WORLD ID=wealth;
                MOVE_TO FIELD=PineTree BEZIER=true;
                PLACE_SPRINKLER TYPE=SupremeSaturator;
                PATTERN CORNER_SNAKE JITTER=18%;
                COLLECT_TOKENS PRIORITY=LINK_AND_ABILITY;
                DRIFT_CHECK SENSITIVITY=86 ANCHOR=CORNER_NW;
                ANTI_BAN_BREAK EVERY=25m;
            """.trimIndent()
        ),
        ScriptTemplateItem(
            title = "Sprout & Quest Chaser",
            category = "QUEST_RUNNER",
            description = "Follows Quest OCR field auto-routing & holds sprouts with diamond sweeps.",
            scriptBody = """
                CHECK_VISION;
                QUEST_CYCLE GIVERS=Polar,Bucko,BlackBear,Riley;
                PATTERN DIAMOND_SWEEP JITTER=20%;
                COLLECT_TOKENS PRIORITY=MYTHIC_PRIORITY;
                DRIFT_CHECK SENSITIVITY=84 ANCHOR=HIVE_PAD;
                WAIT SECONDS=2;
            """.trimIndent()
        ),
        ScriptTemplateItem(
            title = "Vicious Night Hunter",
            category = "BOSS_TIMER",
            description = "High-speed Pepper/Coconut token farm with Stinger & Hive Progression.",
            scriptBody = """
                RECONNECT_CHECK COOLDOWN=10s;
                MOVE_TO FIELD=PepperPatch BEZIER=true;
                USE_ITEM SLOT=6 ITEM=Stinger;
                PATTERN BOWTIE_DRIFT JITTER=22%;
                COLLECT_TOKENS PRIORITY=MYTHIC_PRIORITY;
                HIVE_UPGRADE STRATEGY=MYTHIC_HUNT;
                GEAR_UPGRADE TARGET=DARK_SCYTHE;
                DRIFT_CHECK SENSITIVITY=88 ANCHOR=CORNER_NW;
            """.trimIndent()
        )
    )
}
