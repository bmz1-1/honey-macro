package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.PestControl
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.example.engine.MacroEngine
import com.example.model.HotbarItemRule
import com.example.model.HotbarTriggerMode
import com.example.model.MacroCatalog
import com.example.model.MacroRuntimeState
import com.example.model.PlanterSlot
import com.example.model.VisionTelemetryState
import com.example.model.WorldAutomationState
import com.example.ui.components.BronzeAccentButton
import com.example.ui.components.BronzeChipButton
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.BronzePrimaryButton
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.BronzeDark
import com.example.ui.theme.BronzePrimary
import com.example.ui.theme.BronzeSubtleBg
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.CyanDrift
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EspressoCard
import com.example.ui.theme.EspressoDeepest
import com.example.ui.theme.EspressoElevated
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

private enum class WorldSection(val label: String) {
    CORE("Core"),
    PLANTERS("Planters"),
    EVENTS("Events"),
    HOTBAR("Hotbar")
}

private enum class PlanterPickKind { TYPE, FIELD, NECTAR }

private data class PlanterPickerRequest(
    val slot: PlanterSlot,
    val kind: PlanterPickKind
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorldScreen(
    runtimeState: MacroRuntimeState,
    worldState: WorldAutomationState,
    visionState: VisionTelemetryState = VisionTelemetryState(),
    onUpdateWorldSettings: ((WorldAutomationState) -> WorldAutomationState) -> Unit,
    onForceConvertNow: () -> Unit,
    onTriggerMegaBoost: () -> Unit,
    onRunMemoryMatch: () -> Unit,
    onToggleHotbarItem: (Int, Boolean) -> Unit,
    onTriggerHotbarItem: (Int) -> Unit,
    onUpdateHotbarItem: (Int, String, HotbarTriggerMode, Int) -> Unit = { _, _, _, _ -> },
    onConfigurePlanter: (Int, String, String, String) -> Unit,
    onTogglePlanterAuto: (Int, Boolean) -> Unit,
    onHarvestPlanterNow: (Int) -> Unit,
    onToggleDispenserAuto: (String, Boolean) -> Unit,
    onClaimDispenserNow: (String) -> Unit,
    onToggleBossAutoHunt: (String, Boolean) -> Unit,
    onResetBossTimer: (String) -> Unit,
    onTriggerWindShrine: () -> Unit,
    onTriggerStickerStack: () -> Unit,
    onTriggerBlender: () -> Unit,
    onRunAntChallenge: () -> Unit,
    onToggleBeesmasTimer: (String, Boolean) -> Unit,
    onClaimBeesmasNow: (String) -> Unit,
    onRebalanceNectars: () -> Unit,
    onTriggerViciousNightHunt: () -> Unit = {},
    onTriggerWindyChase: () -> Unit = {},
    onTriggerStickBug: () -> Unit = {},
    onTriggerFireflySweep: () -> Unit = {},
    onTriggerNectarCondenser: () -> Unit = {},
    onTriggerRoboChallenge: () -> Unit = {},
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableStateOf(WorldSection.CORE) }
    var planterPicker by remember { mutableStateOf<PlanterPickerRequest?>(null) }
    var hotbarPicker by remember { mutableStateOf<HotbarItemRule?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Clean Top Header Card
        item {
            BronzePanelCard(highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "World & Hive Automation",
                            style = MaterialTheme.typography.titleLarge,
                            color = HoneyGlow
                        )
                        Text(
                            text = if (runtimeState.visionProjectionActive) {
                                "Vision OCR Live • Bag ${runtimeState.bagFillPercent}%"
                            } else {
                                "Calibrate controls & OCR boxes for Roblox"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamSecondary
                        )
                    }
                    BronzeOutlinedButton(
                        onClick = onOpenCalibration,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("world_open_calibration_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Open touch and OCR calibration",
                            tint = CyanDrift,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Calibrate")
                    }
                }
            }
        }

        // 2. Category Switcher Bar
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                WorldSection.entries.forEach { section ->
                    BronzeChipButton(
                        label = section.label,
                        selected = selectedSection == section,
                        onClick = { selectedSection = section },
                        modifier = Modifier.weight(1f),
                        testTag = "world_tab_${section.name.lowercase()}"
                    )
                }
            }
        }

        when (selectedSection) {
            WorldSection.CORE -> {
                // Auto Bag-Full Convert & Hive Pathing
                item {
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = "Auto bag convert",
                                    tint = HoneyGlow
                                )
                                Column {
                                    Text(
                                        text = "Auto Bag-Full Convert",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CreamPrimary
                                    )
                                    Text(
                                        text = "Bag: ${runtimeState.bagFillPercent}% • Converted: ${runtimeState.conversionsCompleted}x",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanDrift
                                    )
                                }
                            }
                            Switch(
                                checked = worldState.autoConvertEnabled,
                                onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(autoConvertEnabled = enabled) } },
                                colors = worldSwitchColors()
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (runtimeState.bagFillPercent / 100f).coerceIn(0f, 1f) },
                            color = if (runtimeState.bagFillPercent >= worldState.bagConvertThresholdPercent) CoralAlert else HoneyGold,
                            trackColor = EspressoDeepest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Convert Trigger Threshold",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamSecondary
                            )
                            Text(
                                text = "${worldState.bagConvertThresholdPercent}%",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = HoneyGlow
                            )
                        }
                        Slider(
                            value = worldState.bagConvertThresholdPercent.toFloat(),
                            onValueChange = { valPct ->
                                onUpdateWorldSettings { it.copy(bagConvertThresholdPercent = valPct.roundToInt()) }
                            },
                            valueRange = 60f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = HoneyGlow,
                                activeTrackColor = BronzePrimary,
                                inactiveTrackColor = EspressoDeepest
                            )
                        )

                        WorldSwitchRow(
                            title = "Hive-to-Field Pathing",
                            subtitle = "Walks back to field after resetting to hive",
                            checked = worldState.autoPathingEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(autoPathingEnabled = enabled) } }
                        )
                        WorldSwitchRow(
                            title = "Cannon + Glider Shortcuts",
                            subtitle = "Launches Red/Blue Cannons & double-taps Glider to upper fields",
                            checked = worldState.autoCannonShortcutsEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(autoCannonShortcutsEnabled = enabled) } },
                            switchTestTag = "world_cannon_shortcuts_switch"
                        )
                        WorldSwitchRow(
                            title = "Follow Quest Tracker Field (OCR)",
                            subtitle = if (runtimeState.activeQuestFieldOverride != null) {
                                "OCR routed: ${runtimeState.activeQuestFieldOverride}"
                            } else {
                                "Auto-walks to fields read from Quest Tracker"
                            },
                            checked = worldState.followQuestOcrField,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(followQuestOcrField = enabled) } }
                        )
                        WorldSwitchRow(
                            title = "Instant Quest Turn-In (OCR)",
                            subtitle = "Walks straight to Quest Bear when OCR reads Ready / Complete",
                            checked = worldState.instantQuestTurnInEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(instantQuestTurnInEnabled = enabled) } },
                            switchTestTag = "world_instant_quest_turnin_switch"
                        )
                        WorldSwitchRow(
                            title = "Boost-Only Micro-Converter Saver",
                            subtitle = "Saves Micro-Converters for Field Boosts & Mega Boost (walks to hive otherwise)",
                            checked = worldState.boostOnlyMicroConverterEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(boostOnlyMicroConverterEnabled = enabled) } },
                            switchTestTag = "world_boost_only_micro_switch"
                        )
                        WorldSwitchRow(
                            title = "Auto Quest Dialog Tapper",
                            subtitle = "Rapidly advances Bear NPC dialog & turns in completed quests",
                            checked = worldState.autoQuestDialogTapper,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(autoQuestDialogTapper = enabled) } },
                            switchTestTag = "world_quest_dialog_tapper_switch"
                        )
                        WorldSwitchRow(
                            title = "Backpack Text OCR Mode (Future-Proof UI)",
                            subtitle = "Reads '14.2M / 25.0M' text fractions if Roblox bar colors change",
                            checked = worldState.backpackOcrTextMode,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(backpackOcrTextMode = enabled) } }
                        )
                        WorldSwitchRow(
                            title = "Zero-Pollen Stuck Watchdog",
                            subtitle = if (worldState.stuckWatchdogEnabled) {
                                "Resets & re-paths after ${worldState.stuckTimeoutSeconds}s stuck (now ${runtimeState.stuckSeconds}s)"
                            } else {
                                "Detects zero pollen/honey gain and auto-recovers"
                            },
                            checked = worldState.stuckWatchdogEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(stuckWatchdogEnabled = enabled) } },
                            switchTestTag = "world_stuck_watchdog_switch"
                        )
                        if (worldState.stuckWatchdogEnabled) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Stuck Reset Timeout",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamSecondary
                                )
                                Text(
                                    text = "${worldState.stuckTimeoutSeconds}s",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanDrift
                                )
                            }
                            Slider(
                                value = worldState.stuckTimeoutSeconds.toFloat().coerceIn(30f, 180f),
                                onValueChange = { sec ->
                                    onUpdateWorldSettings { it.copy(stuckTimeoutSeconds = sec.roundToInt().coerceIn(30, 180)) }
                                },
                                valueRange = 30f..180f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CyanDrift,
                                    activeTrackColor = BronzePrimary,
                                    inactiveTrackColor = EspressoDeepest
                                )
                            )
                        }
                        WorldSwitchRow(
                            title = "Field Sticker Spawn Alerts",
                            subtitle = if (runtimeState.stickerSpottedLabel.isNotBlank()) {
                                "Spotted: ${runtimeState.stickerSpottedLabel}"
                            } else {
                                "Pings Discord & chime when hidden Stickers/Cub spawns appear"
                            },
                            checked = worldState.stickerAlertEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(stickerAlertEnabled = enabled) } },
                            switchTestTag = "world_sticker_alert_switch"
                        )

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Boss & Field Blacklist (Skipped by Quests, Puffs & Rotations)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BronzeBright
                        )
                        Spacer(Modifier.height(6.dp))
                        val blacklistedSet = remember(worldState.blacklistedFields) {
                            worldState.blacklistedFields.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Stump Field", "Coconut Field", "Pepper Patch", "Mountain Top Field", "Spider Field").forEach { field ->
                                val isBlocked = field in blacklistedSet
                                BronzeChipButton(
                                    label = if (isBlocked) "Skip: ${field.substringBefore(" Field").substringBefore(" Patch")}" else field.substringBefore(" Field").substringBefore(" Patch"),
                                    selected = isBlocked,
                                    onClick = {
                                        val nextSet = if (isBlocked) blacklistedSet - field else blacklistedSet + field
                                        onUpdateWorldSettings { it.copy(blacklistedFields = nextSet.joinToString(",")) }
                                    },
                                    testTag = "world_blacklist_${field.lowercase().replace(" ", "_")}"
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        BronzeAccentButton(
                            onClick = onForceConvertNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("world_force_convert_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoMode,
                                contentDescription = "Reset and convert at hive now",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Reset & Convert at Hive Now")
                        }
                    }
                }

                // Auto Sprinkler
                item {
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = "Auto sprinkler",
                                    tint = CyanDrift
                                )
                                Column {
                                    Text(
                                        text = "Auto Sprinkler Placement",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CreamPrimary
                                    )
                                    Text(
                                        text = "Places sprinkler upon arriving at field",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CreamMuted
                                    )
                                }
                            }
                            Switch(
                                checked = worldState.autoSprinklerEnabled,
                                onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(autoSprinklerEnabled = enabled) } },
                                colors = worldSwitchColors()
                            )
                        }
                        if (worldState.autoSprinklerEnabled) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                WorldAutomationState.sprinklerTypes.forEach { sprinkler ->
                                    BronzeChipButton(
                                        label = sprinkler,
                                        selected = worldState.sprinklerType == sprinkler,
                                        onClick = { onUpdateWorldSettings { it.copy(sprinklerType = sprinkler) } }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        WorldSwitchRow(
                            title = "Sprinkler Visual Anchor Lock",
                            subtitle = "Centers gathers over your placed sprinkler/saturator",
                            checked = worldState.sprinklerAnchorLockEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(sprinklerAnchorLockEnabled = enabled) } }
                        )
                        WorldSwitchRow(
                            title = "Dynamic Token-Heatmap Patterning",
                            subtitle = "Steers sweeps toward hottest quadrant (${runtimeState.hottestQuadrant})",
                            checked = worldState.dynamicHeatmapEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(dynamicHeatmapEnabled = enabled) } }
                        )
                    }
                }

                // Mega Boost + Stump Snail & Balloon Blessing
                item {
                    BronzePanelCard(highlighted = runtimeState.boostRotationActive || worldState.stumpSnailParkMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Mega Boost rotation",
                                    tint = HoneyGold
                                )
                                Column {
                                    Text(
                                        text = "Mega Boost 4x Rotation",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HoneyGlow
                                    )
                                    Text(
                                        text = if (runtimeState.boostRotationActive) {
                                            "Active • ${MacroEngine.formatDuration(runtimeState.boostRemainingSeconds)} remaining"
                                        } else {
                                            "Glitter + Loaded Dice + Drink + Booster"
                                        },
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (runtimeState.boostRotationActive) EmeraldSafe else CreamMuted
                                    )
                                }
                            }
                            Switch(
                                checked = worldState.megaBoostEnabled,
                                onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(megaBoostEnabled = enabled) } },
                                colors = worldSwitchColors()
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        BronzeAccentButton(
                            onClick = onTriggerMegaBoost,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("world_launch_mega_boost_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Launch 15m Mega Boost",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Launch 15m Mega Boost Now")
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Stump Snail Park Mode",
                                    tint = HoneyGold
                                )
                                Column {
                                    Text(
                                        text = "Stump Snail AFK Park Mode",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CreamPrimary
                                    )
                                    Text(
                                        text = "Centers in Stump Field & pauses hive converts",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (worldState.stumpSnailParkMode) EmeraldSafe else CreamMuted
                                    )
                                }
                            }
                            Switch(
                                checked = worldState.stumpSnailParkMode,
                                onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(stumpSnailParkMode = enabled) } },
                                colors = worldSwitchColors(),
                                modifier = Modifier.testTag("world_stump_snail_switch")
                            )
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hive Balloon Blessing Check",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CreamPrimary
                                )
                                Text(
                                    text = "Deflates floating balloons at hive before field return",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamMuted
                                )
                            }
                            Switch(
                                checked = worldState.balloonBlessingCheckEnabled,
                                onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(balloonBlessingCheckEnabled = enabled) } },
                                colors = worldSwitchColors(),
                                modifier = Modifier.testTag("world_balloon_blessing_switch")
                            )
                        }
                        WorldSwitchRow(
                            title = "Balloon Blessing Decay Guard (>42m)",
                            subtitle = "Queues hive convert & balloon deflate before blessing expires",
                            checked = worldState.balloonBlessingDecayGuardEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(balloonBlessingDecayGuardEnabled = enabled) } }
                        )
                    }
                }
            }

            WorldSection.PLANTERS -> {
                item {
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Eco,
                                    contentDescription = "Planter manager",
                                    tint = EmeraldSafe
                                )
                                Text(
                                    text = "Nectar Balance & Planters",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HoneyGlow
                                )
                            }
                            BronzeOutlinedButton(
                                onClick = onRebalanceNectars,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("world_optimize_planters_button")
                            ) {
                                Text("Optimize", style = MaterialTheme.typography.labelSmall, color = EmeraldSafe)
                            }
                        }

                        WorldSwitchRow(
                            title = "Auto-Balance Lowest Nectars",
                            subtitle = "Targets lowest nectar vials on auto-harvest",
                            checked = worldState.nectarPriorityBalancer,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(nectarPriorityBalancer = enabled) } }
                        )
                        ActionToggleRow(
                            title = "Auto-Nectar Condenser",
                            subtitle = if (visionState.nectarOcrSummary.isNotBlank()) {
                                "${visionState.nectarOcrSummary} • CD ${MacroEngine.formatDuration(worldState.nectarCondenserCooldownRemainingSec)}"
                            } else {
                                "Bottles nectar >= 96% • CD ${MacroEngine.formatDuration(worldState.nectarCondenserCooldownRemainingSec)}"
                            },
                            actionLabel = "Bottle Now",
                            checked = worldState.autoNectarCondenserEnabled,
                            onAction = onTriggerNectarCondenser,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(autoNectarCondenserEnabled = enabled) } },
                            actionTestTag = "world_nectar_condenser_button",
                            switchTestTag = "world_nectar_condenser_switch"
                        )

                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            worldState.nectarLevels.forEach { nectar ->
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${nectar.nectarType} (${nectar.targetField.substringBefore(" Field").substringBefore(" Forest").substringBefore(" Patch")})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CreamSecondary
                                        )
                                        Text(
                                            text = "${nectar.percent}%",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (nectar.percent < 50) CoralAlert else EmeraldSafe
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (nectar.percent / 100f).coerceIn(0f, 1f) },
                                        color = if (nectar.percent < 50) HoneyGold else CyanDrift,
                                        trackColor = EspressoDeepest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }
                }

                items(worldState.planters.size, key = { worldState.planters[it].slotIndex }) { idx ->
                    val slot = worldState.planters[idx]
                    val isReady = slot.remainingSeconds <= 0L
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Slot #${slot.slotIndex} • ${slot.planterType}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CreamPrimary
                                )
                                Text(
                                    text = "${slot.field} • ${slot.nectarType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BronzeBright
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPillBadge(
                                    text = if (isReady) "READY" else MacroEngine.formatDuration(slot.remainingSeconds),
                                    accentColor = if (isReady) EmeraldSafe else HoneyGlow
                                )
                                Switch(
                                    checked = slot.autoHarvestAndReplant,
                                    onCheckedChange = { onTogglePlanterAuto(slot.slotIndex, it) },
                                    colors = worldSwitchColors()
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { slot.progressFraction },
                            color = if (isReady) EmeraldSafe else HoneyGold,
                            trackColor = EspressoDeepest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BronzeOutlinedButton(
                                onClick = { planterPicker = PlanterPickerRequest(slot, PlanterPickKind.TYPE) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Planter", style = MaterialTheme.typography.labelSmall) }
                            BronzeOutlinedButton(
                                onClick = { planterPicker = PlanterPickerRequest(slot, PlanterPickKind.FIELD) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Field", style = MaterialTheme.typography.labelSmall) }
                            BronzeOutlinedButton(
                                onClick = { planterPicker = PlanterPickerRequest(slot, PlanterPickKind.NECTAR) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Nectar", style = MaterialTheme.typography.labelSmall) }
                            BronzeOutlinedButton(
                                onClick = { onHarvestPlanterNow(slot.slotIndex) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Harvest", style = MaterialTheme.typography.labelSmall, color = EmeraldSafe) }
                        }
                    }
                }
            }

            WorldSection.EVENTS -> {
                // Rare Events, Shrine, Stacker, Blender & Ant Challenge
                item {
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Science,
                                contentDescription = "Special events and stations",
                                tint = CyanDrift
                            )
                            Text(
                                text = "Field Events & Stations",
                                style = MaterialTheme.typography.titleMedium,
                                color = HoneyGlow
                            )
                        }
                        Spacer(Modifier.height(8.dp))

                        WorldSwitchRow(
                            title = "Sprout & Puffshroom Hold",
                            subtitle = if (runtimeState.sproutHoldActive) {
                                "Holding (${runtimeState.rareEventLabel})!"
                            } else {
                                "Delays hive reset & orbits rare spawns"
                            },
                            checked = worldState.holdOnSproutOrPuff,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(holdOnSproutOrPuff = enabled) } }
                        )
                        WorldSwitchRow(
                            title = "Puffshroom Chain Follow",
                            subtitle = "Auto-follows next Puffshroom field announcements via OCR",
                            checked = worldState.puffshroomChainEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(puffshroomChainEnabled = enabled) } }
                        )
                        ActionToggleRow(
                            title = "Vicious Bee Night Hunter",
                            subtitle = if (runtimeState.nightHuntActive) "Night sky hunt in progress!" else "Scans night spawns with Stinger ready",
                            actionLabel = "Hunt Now",
                            checked = worldState.viciousNightHuntEnabled,
                            onAction = onTriggerViciousNightHunt,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(viciousNightHuntEnabled = enabled) } },
                            actionTestTag = "world_vicious_hunt_button",
                            switchTestTag = "world_vicious_hunt_switch"
                        )
                        ActionToggleRow(
                            title = "Wild Windy Bee Chase",
                            subtitle = if (runtimeState.windyBeeDetected) {
                                "Windy cloud spotted! Auto-chasing..."
                            } else {
                                "Chases Windy Bee clouds spotted via OCR"
                            },
                            actionLabel = "Chase",
                            checked = worldState.windyBeeChaseEnabled,
                            onAction = onTriggerWindyChase,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(windyBeeChaseEnabled = enabled) } },
                            actionTestTag = "world_windy_chase_button",
                            switchTestTag = "world_windy_chase_switch"
                        )
                        ActionToggleRow(
                            title = "Stick Bug Totem Sweep",
                            subtitle = "CD ${MacroEngine.formatDuration(worldState.stickBugCooldownRemainingSec)}",
                            actionLabel = "Sweep",
                            checked = worldState.stickBugAutoRunEnabled,
                            onAction = onTriggerStickBug,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(stickBugAutoRunEnabled = enabled) } },
                            actionTestTag = "world_stick_bug_button",
                            switchTestTag = "world_stick_bug_switch"
                        )
                        ActionToggleRow(
                            title = "Firefly Night Collector",
                            subtitle = "Sweeps night fields for Moon Charms & Glitter",
                            actionLabel = "Collect",
                            checked = worldState.fireflyNightCollectEnabled,
                            onAction = onTriggerFireflySweep,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(fireflyNightCollectEnabled = enabled) } },
                            actionTestTag = "world_firefly_button",
                            switchTestTag = "world_firefly_switch"
                        )

                        // Memory Match
                        ActionToggleRow(
                            title = "Memory Match Solver",
                            subtitle = "CD ${MacroEngine.formatDuration(worldState.memoryMatchCooldownRemainingSec)}",
                            actionLabel = "Play",
                            checked = worldState.memoryMatchEnabled,
                            onAction = onRunMemoryMatch,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(memoryMatchEnabled = enabled) } },
                            actionTestTag = "world_run_memory_match_button"
                        )

                        // Mondo Chick Hourly Auto-Drop
                        WorldSwitchRow(
                            title = "Mondo Chick Hourly (:00) Auto-Drop",
                            subtitle = "Auto-walks to Mountain Top at :00 every hour for Mondo Chick loot & blessing",
                            checked = worldState.mondoHourlyAutoDropEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(mondoHourlyAutoDropEnabled = enabled) } },
                            switchTestTag = "world_mondo_hourly_switch"
                        )

                        // Ant Challenge
                        ActionToggleRow(
                            title = "Ant Challenge Runner",
                            subtitle = "CD ${MacroEngine.formatDuration(worldState.antChallengeCooldownRemainingSec)}",
                            actionLabel = "Run Pass",
                            checked = worldState.antChallengeEnabled,
                            onAction = onRunAntChallenge,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(antChallengeEnabled = enabled) } },
                            actionTestTag = "world_run_ant_challenge_button",
                            switchTestTag = "world_ant_challenge_switch"
                        )

                        // Robo Bear Challenge Runner
                        ActionToggleRow(
                            title = "Robo Bear Challenge Runner",
                            subtitle = "Max ${worldState.roboBearMaxRounds} rounds • CD ${MacroEngine.formatDuration(worldState.roboBearCooldownRemainingSec)}",
                            actionLabel = "Run RBC",
                            checked = worldState.roboBearAutoEnabled,
                            onAction = onTriggerRoboChallenge,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(roboBearAutoEnabled = enabled) } },
                            actionTestTag = "world_robo_challenge_button",
                            switchTestTag = "world_robo_challenge_switch"
                        )
                        if (worldState.roboBearAutoEnabled) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Max Robo Challenge Rounds",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamSecondary
                                )
                                Text(
                                    text = "${worldState.roboBearMaxRounds} rounds",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HoneyGlow
                                )
                            }
                            Slider(
                                value = worldState.roboBearMaxRounds.toFloat().coerceIn(3f, 15f),
                                onValueChange = { rounds ->
                                    onUpdateWorldSettings { it.copy(roboBearMaxRounds = rounds.roundToInt().coerceIn(3, 15)) }
                                },
                                valueRange = 3f..15f,
                                colors = SliderDefaults.colors(
                                    thumbColor = HoneyGlow,
                                    activeTrackColor = BronzePrimary,
                                    inactiveTrackColor = EspressoDeepest
                                )
                            )
                        }

                        // Wind Shrine
                        ActionToggleRow(
                            title = "Wind Shrine (${worldState.windShrineItem})",
                            subtitle = "CD ${MacroEngine.formatDuration(worldState.windShrineCooldownRemainingSec)}",
                            actionLabel = "Donate",
                            checked = worldState.windShrineEnabled,
                            onAction = onTriggerWindShrine,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(windShrineEnabled = enabled) } },
                            actionTestTag = "world_wind_shrine_donate_button"
                        )
                        if (worldState.windShrineEnabled) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(bottom = 8.dp)
                            ) {
                                WorldAutomationState.windShrineItems.forEach { item ->
                                    BronzeChipButton(
                                        label = item,
                                        selected = worldState.windShrineItem == item,
                                        onClick = { onUpdateWorldSettings { it.copy(windShrineItem = item) } }
                                    )
                                }
                            }
                        }

                        // Sticker Stacker
                        ActionToggleRow(
                            title = "Sticker Stacker Loop",
                            subtitle = "CD ${MacroEngine.formatDuration(worldState.stickerStackCooldownRemainingSec)}",
                            actionLabel = "Stack Now",
                            checked = worldState.stickerStackEnabled,
                            onAction = onTriggerStickerStack,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(stickerStackEnabled = enabled) } },
                            actionTestTag = "world_sticker_stack_now_button"
                        )

                        // Auto-Blender
                        ActionToggleRow(
                            title = "Auto-Blender (${worldState.blenderRecipe})",
                            subtitle = "CD ${MacroEngine.formatDuration(worldState.blenderCooldownRemainingSec)}",
                            actionLabel = "Craft",
                            checked = worldState.autoBlenderEnabled,
                            onAction = onTriggerBlender,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(autoBlenderEnabled = enabled) } },
                            actionTestTag = "world_blender_craft_now_button"
                        )
                        if (worldState.autoBlenderEnabled) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                WorldAutomationState.blenderRecipes.forEach { recipe ->
                                    BronzeChipButton(
                                        label = recipe,
                                        selected = worldState.blenderRecipe == recipe,
                                        onClick = { onUpdateWorldSettings { it.copy(blenderRecipe = recipe) } }
                                    )
                                }
                            }
                        }
                    }
                }

                // Dispensers & Field Boosters
                item {
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalDrink,
                                contentDescription = "Dispensers and boosters",
                                tint = HoneyGold
                            )
                            Text(
                                text = "Dispensers & Field Boosters",
                                style = MaterialTheme.typography.titleMedium,
                                color = HoneyGlow
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            worldState.dispensers.forEach { dispenser ->
                                val ready = dispenser.remainingSeconds <= 0L
                                TimerActionRow(
                                    name = dispenser.name,
                                    statusText = if (ready) "Ready to claim" else "CD ${MacroEngine.formatDuration(dispenser.remainingSeconds)}",
                                    statusColor = if (ready) EmeraldSafe else CreamSecondary,
                                    buttonLabel = if (ready) "Claim" else "Reset",
                                    checked = dispenser.autoClaimEnabled,
                                    onAction = { onClaimDispenserNow(dispenser.id) },
                                    onCheckedChange = { onToggleDispenserAuto(dispenser.id, it) }
                                )
                            }
                        }
                    }
                }

                // Boss Respawn Watch
                item {
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PestControl,
                                contentDescription = "Boss timers",
                                tint = CoralAlert
                            )
                            Text(
                                text = "Boss & Mob Respawn Watch",
                                style = MaterialTheme.typography.titleMedium,
                                color = HoneyGlow
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            worldState.bosses.forEach { boss ->
                                val spawned = boss.remainingSeconds <= 0L
                                TimerActionRow(
                                    name = boss.name,
                                    statusText = if (spawned) "ACTIVE / SPAWNED" else "Respawn ${MacroEngine.formatDuration(boss.remainingSeconds)}",
                                    statusColor = if (spawned) CoralAlert else CyanDrift,
                                    buttonLabel = "Cleared",
                                    checked = boss.autoHuntEnabled,
                                    onAction = { onResetBossTimer(boss.id) },
                                    onCheckedChange = { onToggleBossAutoHunt(boss.id, it) }
                                )
                            }
                        }
                    }
                }

                // Beesmas Timers (collapsed cleanly when disabled)
                item {
                    BronzePanelCard(highlighted = worldState.beesmasEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = "Beesmas seasonal event timers",
                                    tint = CyanDrift
                                )
                                Column {
                                    Text(
                                        text = "Beesmas Event Timers",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HoneyGlow
                                    )
                                    Text(
                                        text = if (worldState.beesmasEnabled) "6 seasonal stations tracked" else "Enable during Beesmas season",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CreamMuted
                                    )
                                }
                            }
                            Switch(
                                checked = worldState.beesmasEnabled,
                                onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(beesmasEnabled = enabled) } },
                                colors = worldSwitchColors(),
                                modifier = Modifier.testTag("world_beesmas_master_switch")
                            )
                        }

                        if (worldState.beesmasEnabled) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                worldState.beesmasTimers.forEach { timer ->
                                    val ready = timer.remainingSeconds <= 0L
                                    TimerActionRow(
                                        name = timer.name,
                                        statusText = if (ready) "Ready to claim" else "CD ${MacroEngine.formatDuration(timer.remainingSeconds)}",
                                        statusColor = if (ready) EmeraldSafe else CreamSecondary,
                                        buttonLabel = if (ready) "Claim" else "Reset",
                                        checked = timer.autoClaimEnabled,
                                        onAction = { onClaimBeesmasNow(timer.id) },
                                        onCheckedChange = { onToggleBeesmasTimer(timer.id, it) },
                                        actionTestTag = "world_beesmas_claim_${timer.id}",
                                        switchTestTag = "world_beesmas_switch_${timer.id}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            WorldSection.HOTBAR -> {
                item {
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Auto hotbar buffs and items",
                                    tint = HoneyGlow
                                )
                                Column {
                                    Text(
                                        text = "Hotbar Buffs & Auto-Items",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CreamPrimary
                                    )
                                    Text(
                                        text = "Automates Slots 2-7 (Micro-Converters, Twirlygigs, Honeysuckles, Buffs)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CreamMuted
                                    )
                                }
                            }
                            Switch(
                                checked = worldState.autoItemsEnabled,
                                onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(autoItemsEnabled = enabled) } },
                                colors = worldSwitchColors()
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        WorldSwitchRow(
                            title = "Smart Buff-Sync Item Saver",
                            subtitle = if (runtimeState.activeBoostOcrLabel.isNotBlank()) {
                                "Active boost: ${runtimeState.activeBoostOcrLabel}"
                            } else {
                                "Holds Glitter / Drink / Dice / Extracts until Field Boost or Winds"
                            },
                            checked = worldState.smartBuffSyncEnabled,
                            onCheckedChange = { enabled -> onUpdateWorldSettings { it.copy(smartBuffSyncEnabled = enabled) } }
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            worldState.hotbarItems.forEach { rule ->
                                TimerActionRow(
                                    name = "Slot #${rule.slot} • ${rule.itemName}",
                                    statusText = when (rule.triggerMode) {
                                        HotbarTriggerMode.ON_TIMER -> "Every ${rule.intervalSeconds}s (${MacroEngine.formatDuration(rule.remainingSeconds)})"
                                        else -> rule.triggerMode.label
                                    },
                                    statusColor = CyanDrift,
                                    buttonLabel = "Use",
                                    checked = rule.enabled,
                                    onAction = { onTriggerHotbarItem(rule.slot) },
                                    onCheckedChange = { onToggleHotbarItem(rule.slot, it) },
                                    onEdit = { hotbarPicker = rule }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    planterPicker?.let { req ->
        val options = when (req.kind) {
            PlanterPickKind.TYPE -> WorldAutomationState.planterTypes
            PlanterPickKind.FIELD -> MacroCatalog.fields
            PlanterPickKind.NECTAR -> WorldAutomationState.nectarTypes
        }
        val currentVal = when (req.kind) {
            PlanterPickKind.TYPE -> req.slot.planterType
            PlanterPickKind.FIELD -> req.slot.field
            PlanterPickKind.NECTAR -> req.slot.nectarType
        }
        val title = when (req.kind) {
            PlanterPickKind.TYPE -> "Planter #${req.slot.slotIndex} Type"
            PlanterPickKind.FIELD -> "Planter #${req.slot.slotIndex} Field"
            PlanterPickKind.NECTAR -> "Planter #${req.slot.slotIndex} Nectar"
        }
        AlertDialog(
            onDismissRequest = { planterPicker = null },
            containerColor = EspressoCard,
            title = { Text(title, color = HoneyGlow, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    options.forEach { opt ->
                        val isSelected = opt == currentVal
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) BronzeSubtleBg else EspressoDeepest,
                            border = BorderStroke(1.dp, if (isSelected) HoneyGold else BronzeDark.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when (req.kind) {
                                        PlanterPickKind.TYPE -> onConfigurePlanter(req.slot.slotIndex, opt, req.slot.field, req.slot.nectarType)
                                        PlanterPickKind.FIELD -> onConfigurePlanter(req.slot.slotIndex, req.slot.planterType, opt, req.slot.nectarType)
                                        PlanterPickKind.NECTAR -> onConfigurePlanter(req.slot.slotIndex, req.slot.planterType, req.slot.field, opt)
                                    }
                                    planterPicker = null
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) HoneyGlow else CreamPrimary
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = HoneyGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                BronzeOutlinedButton(onClick = { planterPicker = null }) { Text("Close") }
            }
        )
    }

    hotbarPicker?.let { rule ->
        var draftItemName by remember(rule.slot) { mutableStateOf(rule.itemName) }
        var draftMode by remember(rule.slot) { mutableStateOf(rule.triggerMode) }
        var draftInterval by remember(rule.slot) { mutableStateOf(rule.intervalSeconds) }

        AlertDialog(
            onDismissRequest = { hotbarPicker = null },
            containerColor = EspressoCard,
            title = {
                Text(
                    text = "Configure Hotbar #${rule.slot}",
                    color = HoneyGlow,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "ITEM / MATERIAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WorldAutomationState.popularHotbarItems.forEach { item ->
                            BronzeChipButton(
                                label = item,
                                selected = draftItemName == item,
                                onClick = {
                                    draftItemName = item
                                    if (item.contains("Micro-Converter", ignoreCase = true)) {
                                        draftMode = HotbarTriggerMode.ON_BAG_THRESHOLD
                                    } else if (item.contains("Whirligig", ignoreCase = true) || item.contains("Twirlygig", ignoreCase = true)) {
                                        draftMode = HotbarTriggerMode.ON_DRIFT
                                    } else if (item.contains("Stinger", ignoreCase = true)) {
                                        draftMode = HotbarTriggerMode.ON_BOSS
                                    }
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "TRIGGER STRATEGY",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HotbarTriggerMode.entries.forEach { mode ->
                            BronzeChipButton(
                                label = mode.label,
                                selected = draftMode == mode,
                                onClick = { draftMode = mode }
                            )
                        }
                    }

                    if (draftMode == HotbarTriggerMode.ON_TIMER) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "TIMER INTERVAL: ${draftInterval}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = BronzeBright,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(60, 120, 180, 300, 600, 900).forEach { sec ->
                                BronzeChipButton(
                                    label = "${sec}s",
                                    selected = draftInterval == sec,
                                    onClick = { draftInterval = sec },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                BronzePrimaryButton(
                    onClick = {
                        onUpdateHotbarItem(rule.slot, draftItemName, draftMode, draftInterval)
                        hotbarPicker = null
                    }
                ) {
                    Text("Save Slot #${rule.slot}")
                }
            },
            dismissButton = {
                BronzeOutlinedButton(onClick = { hotbarPicker = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WorldSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = CreamPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = CreamMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = worldSwitchColors(),
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}

@Composable
private fun ActionToggleRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    checked: Boolean,
    onAction: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    actionTestTag: String? = null,
    switchTestTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = CreamPrimary)
            Text(
                text = subtitle,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = CyanDrift
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BronzeOutlinedButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelSmall)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = worldSwitchColors(),
                modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
            )
        }
    }
}

@Composable
private fun TimerActionRow(
    name: String,
    statusText: String,
    statusColor: androidx.compose.ui.graphics.Color,
    buttonLabel: String,
    checked: Boolean,
    onAction: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    onEdit: (() -> Unit)? = null,
    actionTestTag: String? = null,
    switchTestTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EspressoDeepest.copy(alpha = 0.72f))
            .border(1.dp, BronzeDark, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = CreamPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = statusText,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onEdit != null) {
                BronzeOutlinedButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Tune", style = MaterialTheme.typography.labelSmall)
                }
            }
            BronzeOutlinedButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
            ) {
                Text(buttonLabel, style = MaterialTheme.typography.labelSmall)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = worldSwitchColors(),
                modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
            )
        }
    }
}

@Composable
private fun worldSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = EspressoDeepest,
    checkedTrackColor = HoneyGold,
    checkedBorderColor = BronzePrimary,
    uncheckedThumbColor = CreamMuted,
    uncheckedTrackColor = EspressoElevated,
    uncheckedBorderColor = BronzeDark
)
