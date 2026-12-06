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
    val estimatedTimeToGoalSec: Long = 0L,
    val remainingSessionLimitSec: Long = 0L,
    val discordMessagesSent: Int = 0,
    val cameraAlignmentsDone: Long = 0L,
    val liveHoneyOcrText: String = "",
    val sparklineRates: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L),
    val honeyEarnedHistory: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L),
    val bagFillHistory: List<Int> = listOf(0, 0, 0, 0, 0, 0),
    val tokensHistory: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L),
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
    val scheduleStopHour: Int = 7
)

data class ScriptTemplateItem(
    val title: String,
    val category: String,
    val description: String,
    val scriptBody: String
)

object MacroCatalog {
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

    val scriptCategories = listOf(
        "GATHER_LOOP",
        "QUEST_RUNNER",
        "HIVE_UPGRADE",
        "BOSS_TIMER",
        "CUSTOM"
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
