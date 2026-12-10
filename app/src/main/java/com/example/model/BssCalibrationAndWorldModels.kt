package com.example.model

data class ScreenPoint(
    val x: Float,
    val y: Float
) {
    fun clamped(): ScreenPoint = ScreenPoint(x.coerceIn(0.02f, 0.98f), y.coerceIn(0.02f, 0.98f))
}

data class ScreenRegion(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

enum class CalibrationPreset(val label: String) {
    LANDSCAPE_GAMING("Landscape Gaming"),
    PORTRAIT_MOBILE("Portrait Phone"),
    TABLET_WIDE("Tablet Wide")
}

enum class CalibrationTarget(val label: String, val isRegion: Boolean = false) {
    JOYSTICK("Joystick Center"),
    DIG("Dig / Tool Tap"),
    JUMP("Jump Button"),
    SPRINKLER("Sprinkler Slot"),
    HOTBAR_START("Hotbar Slot 1"),
    HOTBAR_END("Hotbar Slot 7"),
    CONVERT("Hive Convert"),
    MENU("Roblox Menu"),
    RESET_CONFIRM("Reset Char"),
    RECONNECT("Reconnect Tap"),
    BACKPACK_BAR("Backpack Meter", isRegion = true),
    HONEY_OCR("Honey Counter OCR", isRegion = true),
    QUEST_OCR("Quest OCR Box", isRegion = true),
    PROMPT_OCR("Prompt [E] Box", isRegion = true),
    RECONNECT_OCR("Reconnect OCR Box", isRegion = true),
    PLAY_AREA("Play Scan Area", isRegion = true)
}

data class DeviceCalibration(
    val preset: CalibrationPreset = CalibrationPreset.LANDSCAPE_GAMING,
    val joystickCenter: ScreenPoint = ScreenPoint(0.14f, 0.72f),
    val joystickRadiusFraction: Float = 0.09f,
    val digButton: ScreenPoint = ScreenPoint(0.87f, 0.74f),
    val jumpButton: ScreenPoint = ScreenPoint(0.90f, 0.56f),
    val sprinklerButton: ScreenPoint = ScreenPoint(0.50f, 0.89f),
    val hotbarStart: ScreenPoint = ScreenPoint(0.28f, 0.90f),
    val hotbarEnd: ScreenPoint = ScreenPoint(0.72f, 0.90f),
    val convertButton: ScreenPoint = ScreenPoint(0.50f, 0.16f),
    val menuButton: ScreenPoint = ScreenPoint(0.05f, 0.06f),
    val resetConfirmButton: ScreenPoint = ScreenPoint(0.50f, 0.55f),
    val reconnectButton: ScreenPoint = ScreenPoint(0.50f, 0.58f),
    val backpackBarRegion: ScreenRegion = ScreenRegion(0.38f, 0.03f, 0.24f, 0.05f),
    val honeyCounterRegion: ScreenRegion = ScreenRegion(0.24f, 0.008f, 0.22f, 0.045f),
    val questTrackerRegion: ScreenRegion = ScreenRegion(0.02f, 0.14f, 0.28f, 0.28f),
    val promptButtonRegion: ScreenRegion = ScreenRegion(0.32f, 0.08f, 0.36f, 0.16f),
    val reconnectDialogRegion: ScreenRegion = ScreenRegion(0.28f, 0.30f, 0.44f, 0.38f),
    val playAreaRegion: ScreenRegion = ScreenRegion(0.18f, 0.20f, 0.64f, 0.58f)
) {
    fun hotbarSlotPoint(slot: Int): ScreenPoint {
        val clampedSlot = slot.coerceIn(1, 7)
        val t = (clampedSlot - 1) / 6f
        return ScreenPoint(
            x = hotbarStart.x + (hotbarEnd.x - hotbarStart.x) * t,
            y = hotbarStart.y + (hotbarEnd.y - hotbarStart.y) * t
        ).clamped()
    }

    companion object {
        fun presetForAspectRatio(aspectRatio: Float): CalibrationPreset = when {
            !aspectRatio.isFinite() || aspectRatio <= 0f -> CalibrationPreset.LANDSCAPE_GAMING
            aspectRatio < 1.0f -> CalibrationPreset.PORTRAIT_MOBILE
            aspectRatio >= 1.85f -> CalibrationPreset.TABLET_WIDE
            else -> CalibrationPreset.LANDSCAPE_GAMING
        }

        fun forPreset(preset: CalibrationPreset): DeviceCalibration = when (preset) {
            CalibrationPreset.LANDSCAPE_GAMING -> DeviceCalibration(preset = preset)
            CalibrationPreset.PORTRAIT_MOBILE -> DeviceCalibration(
                preset = preset,
                joystickCenter = ScreenPoint(0.22f, 0.78f),
                joystickRadiusFraction = 0.12f,
                digButton = ScreenPoint(0.82f, 0.78f),
                jumpButton = ScreenPoint(0.86f, 0.66f),
                sprinklerButton = ScreenPoint(0.50f, 0.91f),
                hotbarStart = ScreenPoint(0.14f, 0.91f),
                hotbarEnd = ScreenPoint(0.86f, 0.91f),
                convertButton = ScreenPoint(0.50f, 0.14f),
                menuButton = ScreenPoint(0.08f, 0.05f),
                resetConfirmButton = ScreenPoint(0.50f, 0.54f),
                reconnectButton = ScreenPoint(0.50f, 0.56f),
                backpackBarRegion = ScreenRegion(0.30f, 0.03f, 0.40f, 0.04f),
                honeyCounterRegion = ScreenRegion(0.16f, 0.01f, 0.36f, 0.045f),
                questTrackerRegion = ScreenRegion(0.03f, 0.12f, 0.42f, 0.22f),
                promptButtonRegion = ScreenRegion(0.26f, 0.09f, 0.48f, 0.14f),
                reconnectDialogRegion = ScreenRegion(0.14f, 0.34f, 0.72f, 0.32f),
                playAreaRegion = ScreenRegion(0.10f, 0.22f, 0.80f, 0.48f)
            )
            CalibrationPreset.TABLET_WIDE -> DeviceCalibration(
                preset = preset,
                joystickCenter = ScreenPoint(0.11f, 0.75f),
                joystickRadiusFraction = 0.08f,
                digButton = ScreenPoint(0.89f, 0.75f),
                jumpButton = ScreenPoint(0.91f, 0.59f),
                sprinklerButton = ScreenPoint(0.50f, 0.91f),
                hotbarStart = ScreenPoint(0.33f, 0.91f),
                hotbarEnd = ScreenPoint(0.67f, 0.91f),
                convertButton = ScreenPoint(0.50f, 0.13f),
                menuButton = ScreenPoint(0.04f, 0.05f),
                resetConfirmButton = ScreenPoint(0.50f, 0.54f),
                reconnectButton = ScreenPoint(0.50f, 0.57f),
                backpackBarRegion = ScreenRegion(0.40f, 0.025f, 0.20f, 0.04f),
                honeyCounterRegion = ScreenRegion(0.26f, 0.008f, 0.18f, 0.04f),
                questTrackerRegion = ScreenRegion(0.02f, 0.12f, 0.24f, 0.24f),
                promptButtonRegion = ScreenRegion(0.35f, 0.07f, 0.30f, 0.14f),
                reconnectDialogRegion = ScreenRegion(0.32f, 0.32f, 0.36f, 0.34f),
                playAreaRegion = ScreenRegion(0.16f, 0.18f, 0.68f, 0.60f)
            )
        }
    }
}

data class VisionTelemetryState(
    val projectionActive: Boolean = false,
    val screenWidthPx: Int = 0,
    val screenHeightPx: Int = 0,
    val backpackFillPercent: Int = 0,
    val backpackOcrFractionText: String = "",
    val backpackOcrFillPercent: Int? = null,
    val honeyCounterOcrRaw: String = "",
    val honeyTotalFromOcr: Long? = null,
    val honeyOcrRateActive: Boolean = false,
    val disconnectDetected: Boolean = false,
    val questTextDetected: String = "Awaiting Screen Vision",
    val questCompleteDetected: Boolean = false,
    val detectedFieldFromOcr: String? = null,
    val detectedTokenCount: Int = 0,
    val nearestTokenNormalized: ScreenPoint? = null,
    val nearestTokenType: String = "NONE",
    val opticalDriftVectorX: Float = 0f,
    val opticalDriftVectorY: Float = 0f,
    val sproutOrPuffDetected: Boolean = false,
    val rareEventLabel: String = "",
    val puffshroomNextField: String? = null,
    val hiveRollBeeDetected: String = "",
    val hiveRollIsGifted: Boolean = false,
    val promptActionDetected: String = "",
    val nightDetected: Boolean = false,
    val sprinklerAnchorNormalized: ScreenPoint? = null,
    val hottestPlayQuadrant: String = "CENTER",
    val quadrantActivity: List<Float> = listOf(0f, 0f, 0f, 0f),
    val screenFrozenSeconds: Int = 0,
    val screenFrozenDetected: Boolean = false,
    val activeBoostDetected: Boolean = false,
    val activeBoostLabel: String = "",
    val chatMentionDetected: Boolean = false,
    val chatAlertSnippet: String = "",
    val becameGiftedDetected: Boolean = false,
    val mutationDetected: String = "",
    val amuletRollRecommendation: String = "",
    val roboUpgradeRecommendation: String = "",
    val windyFieldDetected: String? = null,
    val stickerSpottedText: String = "",
    val nectarOcrSummary: String = "",
    val lastFrameProcessedMs: Long = 0L,
    val lastFrameCapturedAtMs: Long = 0L
) {
    fun frameAgeMs(nowMs: Long = System.currentTimeMillis()): Long? {
        if (lastFrameCapturedAtMs <= 0L) return null
        return nowMs - lastFrameCapturedAtMs
    }

    fun isFrameFresh(nowMs: Long = System.currentTimeMillis(), maxAgeMs: Long = 2_500L): Boolean {
        val ageMs = frameAgeMs(nowMs) ?: return false
        return projectionActive && ageMs in 0L..maxAgeMs
    }

    fun visionHealthLabel(nowMs: Long = System.currentTimeMillis()): String {
        if (!projectionActive) return "OFF"
        val ageMs = frameAgeMs(nowMs) ?: return "WAITING FOR FIRST FRAME"
        return when {
            ageMs < 0L -> "CLOCK MISMATCH"
            ageMs <= 2_500L -> "HEALTHY"
            else -> "STALE FRAME"
        }
    }
}

data class PlanterSlot(
    val slotIndex: Int,
    val planterType: String,
    val field: String,
    val nectarType: String,
    val growthMinutesTotal: Int,
    val remainingSeconds: Long,
    val autoHarvestAndReplant: Boolean = true
) {
    val progressFraction: Float
        get() {
            val total = (growthMinutesTotal * 60L).coerceAtLeast(1L)
            return (1f - remainingSeconds.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

data class DispenserTimerItem(
    val id: String,
    val name: String,
    val cooldownMinutes: Int,
    val remainingSeconds: Long,
    val autoClaimEnabled: Boolean
)

data class BossTimerItem(
    val id: String,
    val name: String,
    val respawnMinutes: Int,
    val remainingSeconds: Long,
    val autoHuntEnabled: Boolean
)

enum class HotbarTriggerMode(val label: String) {
    ON_TIMER("Timed Loop"),
    ON_BAG_THRESHOLD("Bag >= 90%"),
    ON_BOSS("Boss Active"),
    ON_DRIFT("Anti-Drift / Whirligig")
}

data class HotbarItemRule(
    val slot: Int,
    val itemName: String,
    val triggerMode: HotbarTriggerMode,
    val intervalSeconds: Int,
    val remainingSeconds: Long,
    val enabled: Boolean
)

data class MaterialItemInfo(
    val id: String,
    val name: String,
    val category: String,
    val description: String
)

data class NectarLevelItem(
    val nectarType: String,
    val percent: Int,
    val targetField: String
)

data class WorldAutomationState(
    val autoConvertEnabled: Boolean = true,
    val bagConvertThresholdPercent: Int = 95,
    val backpackOcrTextMode: Boolean = false,
    val autoSprinklerEnabled: Boolean = true,
    val sprinklerType: String = "Supreme Saturator",
    val sprinklerAnchorLockEnabled: Boolean = true,
    val dynamicHeatmapEnabled: Boolean = true,
    val autoPathingEnabled: Boolean = true,
    val followQuestOcrField: Boolean = true,
    val autoItemsEnabled: Boolean = true,
    val smartBuffSyncEnabled: Boolean = true,
    val megaBoostEnabled: Boolean = false,
    val holdOnSproutOrPuff: Boolean = true,
    val puffshroomChainEnabled: Boolean = true,
    val viciousNightHuntEnabled: Boolean = true,
    val memoryMatchEnabled: Boolean = true,
    val memoryMatchCooldownRemainingSec: Long = 3600L,
    val stumpSnailParkMode: Boolean = false,
    val balloonBlessingCheckEnabled: Boolean = true,
    val balloonBlessingDecayGuardEnabled: Boolean = true,
    val windShrineEnabled: Boolean = false,
    val windShrineItem: String = "Cloud Vial",
    val windShrineCooldownRemainingSec: Long = 3600L,
    val stickerStackEnabled: Boolean = false,
    val stickerStackCooldownRemainingSec: Long = 3600L,
    val autoBlenderEnabled: Boolean = false,
    val blenderRecipe: String = "Enzymes",
    val blenderCooldownRemainingSec: Long = 1800L,
    val antChallengeEnabled: Boolean = false,
    val antChallengeCooldownRemainingSec: Long = 7200L,
    val beesmasEnabled: Boolean = false,
    val beesmasTimers: List<DispenserTimerItem> = defaultBeesmasTimers(),
    val nectarPriorityBalancer: Boolean = true,
    val autoCannonShortcutsEnabled: Boolean = true,
    val stuckWatchdogEnabled: Boolean = true,
    val stuckTimeoutSeconds: Int = 65,
    val blacklistedFields: String = "",
    val disabledMaterials: String = "",
    val autoQuestDialogTapper: Boolean = true,
    val windyBeeChaseEnabled: Boolean = false,
    val stickBugAutoRunEnabled: Boolean = false,
    val stickBugCooldownRemainingSec: Long = 5400L,
    val fireflyNightCollectEnabled: Boolean = true,
    val autoNectarCondenserEnabled: Boolean = false,
    val nectarCondenserCooldownRemainingSec: Long = 3600L,
    val stickerAlertEnabled: Boolean = true,
    val mondoHourlyAutoDropEnabled: Boolean = true,
    val boostOnlyMicroConverterEnabled: Boolean = true,
    val instantQuestTurnInEnabled: Boolean = true,
    val roboBearAutoEnabled: Boolean = false,
    val roboBearMaxRounds: Int = 10,
    val roboBearCooldownRemainingSec: Long = 7200L,
    val nectarLevels: List<NectarLevelItem> = defaultNectarLevels(),
    val hotbarItems: List<HotbarItemRule> = defaultHotbarItems(),
    val planters: List<PlanterSlot> = defaultPlanters(),
    val dispensers: List<DispenserTimerItem> = defaultDispensers(),
    val bosses: List<BossTimerItem> = defaultBosses()
) {
    fun isMaterialAllowed(materialName: String): Boolean {
        if (!autoItemsEnabled) return false
        val blocked = disabledMaterials
            .split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        if (blocked.isEmpty()) return true
        val nameLower = materialName.trim().lowercase()
        return blocked.none { dis -> nameLower.contains(dis) || dis.contains(nameLower) }
    }

    companion object {
        val planterTypes = listOf(
            "Petal Planter",
            "Hydroponic Planter",
            "Heat-Treated Planter",
            "Pesticide Planter",
            "Candy Planter",
            "Plastic Planter"
        )

        val nectarTypes = listOf(
            "Comforting",
            "Refreshing",
            "Satisfying",
            "Motivating",
            "Invigorating"
        )

        val windShrineItems = listOf(
            "Cloud Vial",
            "Field Dice",
            "Purple Potion",
            "Gold Egg",
            "Diamond Egg"
        )

        val blenderRecipes = listOf(
            "Enzymes",
            "Oil",
            "Red Extract",
            "Blue Extract",
            "Glue",
            "Tropical Drink",
            "Super Smoothie"
        )

        val sprinklerTypes = listOf(
            "Supreme Saturator",
            "Diamond Drencher",
            "Golden Gushers",
            "Silver Soakers"
        )

        val popularHotbarItems = listOf(
            "Micro-Converter",
            "Honeysuckles",
            "Whirligig (Twirlygig)",
            "Gumdrops",
            "Glitter",
            "Tropical Drink",
            "Stinger",
            "Loaded Dice",
            "Red Extract",
            "Blue Extract",
            "Oil",
            "Enzymes",
            "Marshmallow Bee"
        )

        val allBssMaterials = listOf(
            MaterialItemInfo("micro_converter", "Micro-Converter", "Bag & Conversion", "Instant 100% backpack conversion in field without walking to hive"),
            MaterialItemInfo("honeysuckles", "Honeysuckles", "Bag & Conversion", "Continuous convert rate buff to prevent backpack overflow"),
            MaterialItemInfo("stinger", "Stinger", "Combat & Bosses", "+Attack damage against Vicious Bee, Mondo Chick, and field bosses"),
            MaterialItemInfo("gumdrops", "Gumdrops", "Combat & Bosses", "Drops goo puddles on flowers for honey bonuses and goo quest goals"),
            MaterialItemInfo("glitter", "Glitter", "Buffs & Boosts", "+50% field pollen boost and sparkle flower multipliers"),
            MaterialItemInfo("tropical_drink", "Tropical Drink", "Buffs & Boosts", "+Pollen from tools and critical attack multipliers"),
            MaterialItemInfo("loaded_dice", "Loaded Dice", "Buffs & Boosts", "Rolls 3x field boost on your current field"),
            MaterialItemInfo("super_smoothie", "Super Smoothie", "Buffs & Boosts", "Endgame multi-stat boost stacking all juice and extract buffs"),
            MaterialItemInfo("red_extract", "Red Extract", "Buffs & Boosts", "+Red field pollen and red flower conversion rate"),
            MaterialItemInfo("blue_extract", "Blue Extract", "Buffs & Boosts", "+Blue field pollen and blue bubble collection rate"),
            MaterialItemInfo("oil", "Oil", "Buffs & Boosts", "+Player walk speed and tool collection efficiency"),
            MaterialItemInfo("enzymes", "Enzymes", "Buffs & Boosts", "+Honey per pollen and critical power"),
            MaterialItemInfo("marshmallow_bee", "Marshmallow Bee", "Buffs & Boosts", "+25% capacity and convert rate blessing"),
            MaterialItemInfo("whirligig", "Whirligig (Twirlygig)", "Crafting & Utility", "Spins you out of corners to recover from optical field drift"),
            MaterialItemInfo("field_dice", "Field Dice", "Crafting & Utility", "Rolls random 1x-3x field boosts or Wind Shrine donations"),
            MaterialItemInfo("cloud_vial", "Cloud Vial", "Crafting & Utility", "Summons windy clouds or Wind Shrine donation"),
            MaterialItemInfo("royal_jelly", "Royal Jelly", "Crafting & Utility", "Auto-rolling bees at the hive for gifted/mythic bees"),
            MaterialItemInfo("neonberry", "Neonberry", "Crafting & Utility", "Makes bees radioactive for mutation rolling"),
            MaterialItemInfo("bitterberry", "Bitterberry", "Crafting & Utility", "Rolls mutations on radioactive bees")
        )

        fun bestFieldForNectar(nectar: String): String = when (nectar) {
            "Comforting" -> "Pine Tree Forest"
            "Refreshing" -> "Blue Flower Field"
            "Satisfying" -> "Pineapple Patch"
            "Motivating" -> "Spider Field"
            "Invigorating" -> "Pepper Patch"
            else -> "Pine Tree Forest"
        }

        fun defaultNectarLevels(): List<NectarLevelItem> = listOf(
            NectarLevelItem("Comforting", 82, "Pine Tree Forest"),
            NectarLevelItem("Refreshing", 64, "Blue Flower Field"),
            NectarLevelItem("Satisfying", 48, "Pineapple Patch"),
            NectarLevelItem("Motivating", 36, "Spider Field"),
            NectarLevelItem("Invigorating", 71, "Pepper Patch")
        )

        fun defaultHotbarItems(): List<HotbarItemRule> = listOf(
            HotbarItemRule(2, "Micro-Converter", HotbarTriggerMode.ON_BAG_THRESHOLD, 120, 0L, true),
            HotbarItemRule(3, "Honeysuckles", HotbarTriggerMode.ON_TIMER, 180, 180L, true),
            HotbarItemRule(4, "Whirligig (Twirlygig)", HotbarTriggerMode.ON_DRIFT, 300, 300L, true),
            HotbarItemRule(5, "Tropical Drink", HotbarTriggerMode.ON_TIMER, 600, 600L, true),
            HotbarItemRule(6, "Stinger", HotbarTriggerMode.ON_BOSS, 45, 0L, true),
            HotbarItemRule(7, "Loaded Dice", HotbarTriggerMode.ON_TIMER, 900, 900L, false)
        )

        fun defaultPlanters(): List<PlanterSlot> = listOf(
            PlanterSlot(1, "Hydroponic Planter", "Pine Tree Forest", "Comforting", 240, 5400L, true),
            PlanterSlot(2, "Petal Planter", "Coconut Field", "Refreshing", 240, 2700L, true),
            PlanterSlot(3, "Heat-Treated Planter", "Pepper Patch", "Invigorating", 240, 0L, true)
        )

        fun defaultDispensers(): List<DispenserTimerItem> = listOf(
            DispenserTimerItem("wealth", "Wealth Clock", 60, 0L, true),
            DispenserTimerItem("blue_boost", "Blue Field Booster", 45, 920L, true),
            DispenserTimerItem("red_boost", "Red Field Booster", 45, 1650L, false),
            DispenserTimerItem("blueberry", "Blueberry Dispenser", 240, 0L, true),
            DispenserTimerItem("glue", "Glue Dispenser", 1320, 4200L, true),
            DispenserTimerItem("coconut", "Coconut Dispenser", 240, 3100L, false)
        )

        fun defaultBosses(): List<BossTimerItem> = listOf(
            BossTimerItem("mondo", "Mondo Chick", 60, 1200L, true),
            BossTimerItem("king_beetle", "King Beetle", 1440, 0L, true),
            BossTimerItem("tunnel_bear", "Tunnel Bear", 2880, 18400L, true),
            BossTimerItem("coco_crab", "Coconut Crab", 2160, 43200L, false),
            BossTimerItem("vicious", "Vicious Bee (Night Watch)", 18, 420L, true)
        )

        fun defaultBeesmasTimers(): List<DispenserTimerItem> = listOf(
            DispenserTimerItem("stockings", "Beesmas Stockings", 60, 0L, true),
            DispenserTimerItem("honey_wreath", "Honey Wreath", 30, 0L, true),
            DispenserTimerItem("samovar", "Gingerbread Samovar", 360, 5400L, true),
            DispenserTimerItem("beesmas_feast", "Beesmas Feast", 90, 1200L, true),
            DispenserTimerItem("lid_art", "Onett's Lid Art", 480, 7200L, false),
            DispenserTimerItem("snow_machine", "Snow Machine", 120, 0L, false)
        )
    }
}
