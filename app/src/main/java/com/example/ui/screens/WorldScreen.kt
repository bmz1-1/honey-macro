package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.PestControl
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.MacroEngine
import com.example.model.HotbarTriggerMode
import com.example.model.MacroCatalog
import com.example.model.MacroRuntimeState
import com.example.model.WorldAutomationState
import com.example.ui.components.BronzeAccentButton
import com.example.ui.components.BronzeChipButton
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.BronzeDark
import com.example.ui.theme.BronzePrimary
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.CyanDrift
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EspressoDeepest
import com.example.ui.theme.EspressoElevated
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@Composable
fun WorldScreen(
    runtimeState: MacroRuntimeState,
    worldState: WorldAutomationState,
    onUpdateWorldSettings: ((WorldAutomationState) -> WorldAutomationState) -> Unit,
    onForceConvertNow: () -> Unit,
    onTriggerMegaBoost: () -> Unit,
    onRunMemoryMatch: () -> Unit,
    onToggleHotbarItem: (Int, Boolean) -> Unit,
    onTriggerHotbarItem: (Int) -> Unit,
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
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Calibration & Vision Shortcut Banner
        item {
            BronzePanelCard(highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BSS World & Hive Automation",
                            style = MaterialTheme.typography.titleLarge,
                            color = HoneyGlow
                        )
                        Text(
                            text = if (runtimeState.visionProjectionActive) {
                                "Live Vision OCR connected • Bag ${runtimeState.bagFillPercent}%"
                            } else {
                                "Calibrate joystick, backpack bar & OCR zones for Roblox"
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

        // 2. Auto Bag-Full Convert & Hive Pathing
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
                                text = "Current Bag: ${runtimeState.bagFillPercent}% • Converted: ${runtimeState.conversionsCompleted}x",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanDrift
                            )
                        }
                    }
                    Switch(
                        checked = worldState.autoConvertEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(autoConvertEnabled = enabled) }
                        },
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
                Text(
                    text = "Convert Trigger Threshold: ${worldState.bagConvertThresholdPercent}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamSecondary
                )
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hive-to-Field Pathing",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamPrimary
                        )
                        Text(
                            text = "Walks back to field after resetting to hive",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamMuted
                        )
                    }
                    Switch(
                        checked = worldState.autoPathingEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(autoPathingEnabled = enabled) }
                        },
                        colors = worldSwitchColors()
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
                            text = "Follow Quest Tracker Field (OCR)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamPrimary
                        )
                        Text(
                            text = if (runtimeState.activeQuestFieldOverride != null) {
                                "OCR routed field: ${runtimeState.activeQuestFieldOverride}"
                            } else {
                                "Auto-walks to fields read from Quest Tracker"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (runtimeState.activeQuestFieldOverride != null) EmeraldSafe else CreamMuted
                        )
                    }
                    Switch(
                        checked = worldState.followQuestOcrField,
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(followQuestOcrField = enabled) }
                        },
                        colors = worldSwitchColors()
                    )
                }

                Spacer(Modifier.height(10.dp))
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

        // 3. Auto Sprinkler Card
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
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(autoSprinklerEnabled = enabled) }
                        },
                        colors = worldSwitchColors()
                    )
                }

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
                            onClick = {
                                onUpdateWorldSettings { it.copy(sprinklerType = sprinkler) }
                            }
                        )
                    }
                }
            }
        }

        // 3a. Mega Boost Rotation, Sprout Hold & Memory Match Auto-Solver
        item {
            BronzePanelCard(highlighted = runtimeState.boostRotationActive || runtimeState.sproutHoldActive) {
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
                                    "Stacks Glitter + Loaded Dice + Tropical Drink + Booster"
                                },
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (runtimeState.boostRotationActive) EmeraldSafe else CreamMuted
                            )
                        }
                    }
                    Switch(
                        checked = worldState.megaBoostEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(megaBoostEnabled = enabled) }
                        },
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

                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sprout & Puffshroom Hold Mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamPrimary
                        )
                        Text(
                            text = if (runtimeState.sproutHoldActive) {
                                "Holding field (${runtimeState.rareEventLabel})!"
                            } else {
                                "Vision delays hive reset & orbits rare spawns"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (runtimeState.sproutHoldActive) EmeraldSafe else CreamMuted
                        )
                    }
                    Switch(
                        checked = worldState.holdOnSproutOrPuff,
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(holdOnSproutOrPuff = enabled) }
                        },
                        colors = worldSwitchColors()
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Memory Match Auto-Solver",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamPrimary
                        )
                        Text(
                            text = "Cooldown: ${MacroEngine.formatDuration(worldState.memoryMatchCooldownRemainingSec)}",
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
                            onClick = onRunMemoryMatch,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("world_run_memory_match_button")
                        ) {
                            Text("Play", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = worldState.memoryMatchEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateWorldSettings { it.copy(memoryMatchEnabled = enabled) }
                            },
                            colors = worldSwitchColors()
                        )
                    }
                }
            }
        }

        // 3a2. Stump Snail Park Mode & Hive Balloon Blessing
        item {
            BronzePanelCard(highlighted = worldState.stumpSnailParkMode) {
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
                                style = MaterialTheme.typography.titleMedium,
                                color = HoneyGlow
                            )
                            Text(
                                text = "Centers in Stump Field, micro-nudges & pauses hive converts",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (worldState.stumpSnailParkMode) EmeraldSafe else CreamMuted
                            )
                        }
                    }
                    Switch(
                        checked = worldState.stumpSnailParkMode,
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(stumpSnailParkMode = enabled) }
                        },
                        colors = worldSwitchColors(),
                        modifier = Modifier.testTag("world_stump_snail_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))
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
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(balloonBlessingCheckEnabled = enabled) }
                        },
                        colors = worldSwitchColors(),
                        modifier = Modifier.testTag("world_balloon_blessing_switch")
                    )
                }
            }
        }

        // 3a3. Wind Shrine, Sticker Stacker & Auto-Blender
        item {
            BronzePanelCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = "Shrine, Stacker and Blender",
                        tint = CyanDrift
                    )
                    Text(
                        text = "Wind Shrine, Sticker Stack & Blender",
                        style = MaterialTheme.typography.titleMedium,
                        color = HoneyGlow
                    )
                }
                Spacer(Modifier.height(10.dp))

                // Wind Shrine
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wind Shrine Donation",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamPrimary
                        )
                        Text(
                            text = "Item: ${worldState.windShrineItem} • CD ${MacroEngine.formatDuration(worldState.windShrineCooldownRemainingSec)}",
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
                            onClick = onTriggerWindShrine,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("world_wind_shrine_donate_button")
                        ) {
                            Text("Donate", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = worldState.windShrineEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateWorldSettings { it.copy(windShrineEnabled = enabled) }
                            },
                            colors = worldSwitchColors()
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    WorldAutomationState.windShrineItems.forEach { item ->
                        BronzeChipButton(
                            label = item,
                            selected = worldState.windShrineItem == item,
                            onClick = { onUpdateWorldSettings { it.copy(windShrineItem = item) } }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                // Sticker Stacker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sticker Stacker Loop",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamPrimary
                        )
                        Text(
                            text = "Boost Refresh • CD ${MacroEngine.formatDuration(worldState.stickerStackCooldownRemainingSec)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = HoneyGold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BronzeOutlinedButton(
                            onClick = onTriggerStickerStack,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("world_sticker_stack_now_button")
                        ) {
                            Text("Stack Now", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = worldState.stickerStackEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateWorldSettings { it.copy(stickerStackEnabled = enabled) }
                            },
                            colors = worldSwitchColors()
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                // Auto-Blender
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Blender Crafting",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamPrimary
                        )
                        Text(
                            text = "Recipe: ${worldState.blenderRecipe} • CD ${MacroEngine.formatDuration(worldState.blenderCooldownRemainingSec)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSafe
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BronzeOutlinedButton(
                            onClick = onTriggerBlender,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("world_blender_craft_now_button")
                        ) {
                            Text("Craft", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = worldState.autoBlenderEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateWorldSettings { it.copy(autoBlenderEnabled = enabled) }
                            },
                            colors = worldSwitchColors()
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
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
                Spacer(Modifier.height(12.dp))
                // Ant Challenge Arena Runner
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ant Challenge Arena Runner",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamPrimary
                        )
                        Text(
                            text = "Auto-strafes Ant Challenge waves • CD ${MacroEngine.formatDuration(worldState.antChallengeCooldownRemainingSec)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = HoneyGlow
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BronzeOutlinedButton(
                            onClick = onRunAntChallenge,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("world_run_ant_challenge_button")
                        ) {
                            Text("Run Ant Pass", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = worldState.antChallengeEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateWorldSettings { it.copy(antChallengeEnabled = enabled) }
                            },
                            colors = worldSwitchColors(),
                            modifier = Modifier.testTag("world_ant_challenge_switch")
                        )
                    }
                }
            }
        }

        // 3b. Auto Hotbar Buffs & Converters (Slots 2-7)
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
                                text = "Uses Slots 2-7 (Micro-Converter, Gumdrops, Stinger...)",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamMuted
                            )
                        }
                    }
                    Switch(
                        checked = worldState.autoItemsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(autoItemsEnabled = enabled) }
                        },
                        colors = worldSwitchColors()
                    )
                }

                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    worldState.hotbarItems.forEach { rule ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Slot #${rule.slot} • ${rule.itemName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreamPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = when (rule.triggerMode) {
                                        HotbarTriggerMode.ON_TIMER -> "Every ${rule.intervalSeconds}s (${MacroEngine.formatDuration(rule.remainingSeconds)})"
                                        else -> rule.triggerMode.label
                                    },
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
                                    onClick = { onTriggerHotbarItem(rule.slot) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Use", style = MaterialTheme.typography.labelSmall)
                                }
                                Switch(
                                    checked = rule.enabled,
                                    onCheckedChange = { onToggleHotbarItem(rule.slot, it) },
                                    colors = worldSwitchColors()
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. 3-Slot Planter & Nectar Manager + 5-Nectar Priority Balancer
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
                            text = "3-Slot Planter & Nectar Cycle",
                            style = MaterialTheme.typography.titleMedium,
                            color = HoneyGlow
                        )
                    }
                    BronzeOutlinedButton(
                        onClick = onRebalanceNectars,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("world_optimize_planters_button")
                    ) {
                        Text("Optimize Planters", style = MaterialTheme.typography.labelSmall, color = EmeraldSafe)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Balance Lowest Nectars",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamPrimary
                        )
                        Text(
                            text = "Prioritizes planting toward lowest nectar vials on harvest",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamMuted
                        )
                    }
                    Switch(
                        checked = worldState.nectarPriorityBalancer,
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(nectarPriorityBalancer = enabled) }
                        },
                        colors = worldSwitchColors()
                    )
                }

                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    worldState.nectarLevels.forEach { nectar ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${nectar.nectarType} (${nectar.targetField})",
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
                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    worldState.planters.forEach { slot ->
                        val isReady = slot.remainingSeconds <= 0L
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(EspressoDeepest.copy(alpha = 0.72f))
                                .border(1.dp, BronzeDark, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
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
                                        text = "${slot.field} • ${slot.nectarType} Nectar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BronzeBright
                                    )
                                }
                                StatusPillBadge(
                                    text = if (isReady) "READY" else MacroEngine.formatDuration(slot.remainingSeconds),
                                    accentColor = if (isReady) EmeraldSafe else HoneyGlow
                                )
                            }

                            LinearProgressIndicator(
                                progress = { slot.progressFraction },
                                color = if (isReady) EmeraldSafe else HoneyGold,
                                trackColor = EspressoElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    BronzeOutlinedButton(
                                        onClick = {
                                            val types = WorldAutomationState.planterTypes
                                            val nextType = types[(types.indexOf(slot.planterType) + 1) % types.size]
                                            onConfigurePlanter(slot.slotIndex, nextType, slot.field, slot.nectarType)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Type", style = MaterialTheme.typography.labelSmall)
                                    }
                                    BronzeOutlinedButton(
                                        onClick = {
                                            val fields = MacroCatalog.fields
                                            val nextField = fields[(fields.indexOf(slot.field) + 1) % fields.size]
                                            onConfigurePlanter(slot.slotIndex, slot.planterType, nextField, slot.nectarType)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Field", style = MaterialTheme.typography.labelSmall)
                                    }
                                    BronzeOutlinedButton(
                                        onClick = {
                                            val nectars = WorldAutomationState.nectarTypes
                                            val nextNectar = nectars[(nectars.indexOf(slot.nectarType) + 1) % nectars.size]
                                            onConfigurePlanter(slot.slotIndex, slot.planterType, slot.field, nextNectar)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Nectar", style = MaterialTheme.typography.labelSmall)
                                    }
                                    BronzeOutlinedButton(
                                        onClick = { onHarvestPlanterNow(slot.slotIndex) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Harvest", style = MaterialTheme.typography.labelSmall, color = EmeraldSafe)
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Switch(
                                    checked = slot.autoHarvestAndReplant,
                                    onCheckedChange = { onTogglePlanterAuto(slot.slotIndex, it) },
                                    colors = worldSwitchColors()
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Dispensers & Field Boosters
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dispenser.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreamPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (ready) "Ready to claim" else "Cooldown ${MacroEngine.formatDuration(dispenser.remainingSeconds)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ready) EmeraldSafe else CreamSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BronzeOutlinedButton(
                                    onClick = { onClaimDispenserNow(dispenser.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(if (ready) "Claim" else "Reset", style = MaterialTheme.typography.labelSmall)
                                }
                                Switch(
                                    checked = dispenser.autoClaimEnabled,
                                    onCheckedChange = { onToggleDispenserAuto(dispenser.id, it) },
                                    colors = worldSwitchColors()
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5b. Beesmas Seasonal Event Timers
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
                                text = "Stockings, Honey Wreath, Samovar, Feast, Lid Art & Snow",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamMuted
                            )
                        }
                    }
                    Switch(
                        checked = worldState.beesmasEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateWorldSettings { it.copy(beesmasEnabled = enabled) }
                        },
                        colors = worldSwitchColors(),
                        modifier = Modifier.testTag("world_beesmas_master_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    worldState.beesmasTimers.forEach { timer ->
                        val ready = timer.remainingSeconds <= 0L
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = timer.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreamPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (ready) "Ready to claim" else "Cooldown ${MacroEngine.formatDuration(timer.remainingSeconds)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ready) EmeraldSafe else CreamSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BronzeOutlinedButton(
                                    onClick = { onClaimBeesmasNow(timer.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("world_beesmas_claim_${timer.id}")
                                ) {
                                    Text(if (ready) "Claim" else "Reset", style = MaterialTheme.typography.labelSmall)
                                }
                                Switch(
                                    checked = timer.autoClaimEnabled,
                                    onCheckedChange = { onToggleBeesmasTimer(timer.id, it) },
                                    colors = worldSwitchColors(),
                                    modifier = Modifier.testTag("world_beesmas_switch_${timer.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Boss & Event Watch Timers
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = boss.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreamPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (spawned) "ACTIVE / SPAWNED" else "Respawn ${MacroEngine.formatDuration(boss.remainingSeconds)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (spawned) CoralAlert else CyanDrift
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BronzeOutlinedButton(
                                    onClick = { onResetBossTimer(boss.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = "Reset boss cooldown",
                                        tint = HoneyGlow,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text("Cleared", style = MaterialTheme.typography.labelSmall)
                                }
                                Switch(
                                    checked = boss.autoHuntEnabled,
                                    onCheckedChange = { onToggleBossAutoHunt(boss.id, it) },
                                    colors = worldSwitchColors()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun worldSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = EspressoDeepest,
    checkedTrackColor = HoneyGold,
    checkedBorderColor = BronzePrimary,
    uncheckedThumbColor = CreamMuted,
    uncheckedTrackColor = EspressoDeepest,
    uncheckedBorderColor = BronzeDark
)
