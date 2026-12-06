package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.MacroEngine
import com.example.model.LogCategory
import com.example.model.MacroProfile
import com.example.model.MacroRuntimeState
import com.example.model.MacroStatus
import com.example.ui.FloatingTabState
import com.example.ui.components.AntiDriftRadarCanvas
import com.example.ui.components.BronzeAccentButton
import com.example.ui.components.BronzeChipButton
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.BronzePrimaryButton
import com.example.ui.components.MonoStatChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.BronzeDark
import com.example.ui.theme.BronzeOutlineBrush
import com.example.ui.theme.BronzePrimary
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.CyanDrift
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EspressoCard
import com.example.ui.theme.EspressoDeepest
import com.example.ui.theme.EspressoObsidian
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VioletScript

@Composable
fun HomeScreen(
    runtimeState: MacroRuntimeState,
    profiles: List<MacroProfile>,
    activeProfile: MacroProfile,
    floatingTabState: FloatingTabState,
    onStartOrTogglePause: () -> Unit,
    onStopMacro: () -> Unit,
    onJoinBss: () -> Unit,
    onShowFloatingTab: () -> Unit,
    onSelectProfile: (MacroProfile) -> Unit,
    onUpdateProfile: (MacroProfile) -> Unit,
    onCreateQuickProfile: () -> Unit,
    onResetDrift: () -> Unit,
    onTestReconnect: () -> Unit,
    onNavigateToAutomation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPausedOrIdle = runtimeState.status == MacroStatus.PAUSED || runtimeState.status == MacroStatus.IDLE
    val statusAccent = when (runtimeState.status) {
        MacroStatus.RUNNING -> EmeraldSafe
        MacroStatus.PAUSED -> HoneyGold
        MacroStatus.RECALIBRATING -> CyanDrift
        MacroStatus.MICRO_BREAK -> BronzeBright
        MacroStatus.RECONNECTING -> CoralAlert
        MacroStatus.IDLE -> CreamSecondary
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Command Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.75.dp, BronzeOutlineBrush, RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_honey_hero_banner),
                    contentDescription = "Honey Macro Revolution command backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    EspressoDeepest.copy(alpha = 0.55f),
                                    EspressoObsidian.copy(alpha = 0.92f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatusPillBadge(
                            text = runtimeState.status.label.uppercase(),
                            accentColor = statusAccent
                        )
                        StatusPillBadge(
                            text = "SHIELD ${runtimeState.antiBanSafetyScore}%",
                            accentColor = EmeraldSafe
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = activeProfile.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = CreamPrimary
                        )
                        Text(
                            text = "${activeProfile.targetField} • ${runtimeState.activeScriptTitle}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BronzeBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = runtimeState.currentActionLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MonoStatChip(
                            label = "Honey / Hr",
                            value = MacroEngine.formatCompactNumber(runtimeState.honeyPerHour),
                            accent = HoneyGlow,
                            modifier = Modifier.weight(1f)
                        )
                        MonoStatChip(
                            label = "Earned",
                            value = MacroEngine.formatCompactNumber(runtimeState.honeyEarned),
                            accent = EmeraldSafe,
                            modifier = Modifier.weight(1f)
                        )
                        MonoStatChip(
                            label = "Uptime",
                            value = MacroEngine.formatDuration(runtimeState.elapsedSeconds),
                            accent = CyanDrift,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Primary Action Buttons (all bronze-outlined)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BronzeAccentButton(
                            onClick = onStartOrTogglePause,
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("home_start_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPausedOrIdle) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (isPausedOrIdle) "Start or resume macro" else "Pause macro",
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when (runtimeState.status) {
                                    MacroStatus.IDLE -> "Start Macro"
                                    MacroStatus.PAUSED -> "Resume"
                                    else -> "Pause"
                                }
                            )
                        }

                        BronzeOutlinedButton(
                            onClick = onStopMacro,
                            enabled = runtimeState.status != MacroStatus.IDLE,
                            contentColor = CoralAlert,
                            modifier = Modifier.testTag("home_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop macro",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }

                    // Join BSS & Floating Tab Dock Button
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BronzePrimaryButton(
                            onClick = onJoinBss,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_join_bss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = "Join Bee Swarm Simulator and dock floating tab",
                                tint = HoneyGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Join BSS & Dock Floating Tab")
                        }

                        if (!floatingTabState.visible) {
                            BronzeOutlinedButton(
                                onClick = onShowFloatingTab,
                                modifier = Modifier.testTag("home_restore_tab_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Show floating tab",
                                    tint = HoneyGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Profile Selector Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "MACRO PROFILES",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright
                    )
                    BronzeOutlinedButton(
                        onClick = onCreateQuickProfile,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("home_new_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Create new profile",
                            tint = HoneyGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("New Profile", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    profiles.forEach { profile ->
                        BronzeChipButton(
                            label = profile.name,
                            selected = profile.id == activeProfile.id,
                            onClick = { onSelectProfile(profile) },
                            testTag = "profile_chip_${profile.id.ifEmpty { "default" }}"
                        )
                    }
                }
            }
        }

        // 3. Revolution Core Modules Grid (2x3)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "REVOLUTION AUTOMATION SUITE",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright
                    )
                    BronzeOutlinedButton(
                        onClick = onNavigateToAutomation,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("home_tune_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Tune all modules",
                            tint = HoneyGlow,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Tune All", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ModuleQuickCard(
                        title = "Auto Quests",
                        subtitle = if (activeProfile.autoQuestsEnabled) "Bear Rotation On" else "Disabled",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = activeProfile.autoQuestsEnabled,
                        accent = HoneyGlow,
                        onToggle = { onUpdateProfile(activeProfile.copy(autoQuestsEnabled = it)) },
                        modifier = Modifier.weight(1f),
                        testTag = "module_auto_quests"
                    )
                    ModuleQuickCard(
                        title = "Auto Tokens",
                        subtitle = activeProfile.tokenPriority.replace('_', ' '),
                        icon = Icons.Rounded.Bolt,
                        enabled = activeProfile.autoTokenPickupEnabled,
                        accent = HoneyGold,
                        onToggle = { onUpdateProfile(activeProfile.copy(autoTokenPickupEnabled = it)) },
                        modifier = Modifier.weight(1f),
                        testTag = "module_auto_tokens"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ModuleQuickCard(
                        title = "Auto Hive",
                        subtitle = activeProfile.hiveUpgradeStrategy.replace('_', ' '),
                        icon = Icons.Rounded.GridView,
                        enabled = activeProfile.autoHiveUpgradeEnabled,
                        accent = BronzeBright,
                        onToggle = { onUpdateProfile(activeProfile.copy(autoHiveUpgradeEnabled = it)) },
                        modifier = Modifier.weight(1f),
                        testTag = "module_auto_hive"
                    )
                    ModuleQuickCard(
                        title = "Auto Gear",
                        subtitle = activeProfile.gearTargetTier.replace('_', ' '),
                        icon = Icons.Rounded.Layers,
                        enabled = activeProfile.autoGearUpgradeEnabled,
                        accent = EmeraldSafe,
                        onToggle = { onUpdateProfile(activeProfile.copy(autoGearUpgradeEnabled = it)) },
                        modifier = Modifier.weight(1f),
                        testTag = "module_auto_gear"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ModuleQuickCard(
                        title = "Anti-Ban",
                        subtitle = "${activeProfile.jitterPercent}% Jitter • Bezier",
                        icon = Icons.Rounded.Security,
                        enabled = activeProfile.antiBanEnabled,
                        accent = EmeraldSafe,
                        onToggle = { onUpdateProfile(activeProfile.copy(antiBanEnabled = it)) },
                        modifier = Modifier.weight(1f),
                        testTag = "module_anti_ban"
                    )
                    ModuleQuickCard(
                        title = "Anti-Drift",
                        subtitle = "Sens ${activeProfile.driftSensitivity}% • ${activeProfile.recalibrateEveryLoops}L",
                        icon = Icons.Rounded.Explore,
                        enabled = activeProfile.antiFieldDriftEnabled,
                        accent = CyanDrift,
                        onToggle = { onUpdateProfile(activeProfile.copy(antiFieldDriftEnabled = it)) },
                        modifier = Modifier.weight(1f),
                        testTag = "module_anti_drift"
                    )
                }
            }
        }

        // 4. Advanced Anti-Field Drift & Auto-Reconnect Live Card
        item {
            BronzePanelCard(highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AntiDriftRadarCanvas(
                        driftOffsetX = runtimeState.driftOffsetX,
                        driftOffsetY = runtimeState.driftOffsetY,
                        sensitivity = activeProfile.driftSensitivity,
                        antiDriftEnabled = activeProfile.antiFieldDriftEnabled,
                        modifier = Modifier.size(116.dp)
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Anti-Field Drift & Stability",
                            style = MaterialTheme.typography.titleMedium,
                            color = HoneyGlow
                        )
                        Text(
                            text = "Vector: (${String.format("%.1f", runtimeState.driftOffsetX)}, ${String.format("%.1f", runtimeState.driftOffsetY)}) • Fixes: ${runtimeState.driftCorrections}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanDrift
                        )
                        Text(
                            text = "Ping: ${runtimeState.watchdogPingMs}ms • Reconnects: ${runtimeState.reconnectCount} • Temp: ${String.format("%.1f", runtimeState.batteryTempC)}°C",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = CreamSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BronzeOutlinedButton(
                                onClick = onResetDrift,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_reset_drift_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "Reset anchor",
                                    tint = CyanDrift,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Anchor", style = MaterialTheme.typography.labelMedium)
                            }
                            BronzeOutlinedButton(
                                onClick = onTestReconnect,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_test_reconnect_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Test auto reconnect",
                                    tint = EmeraldSafe,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Reconnect", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 5. Live Execution Feed Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "LIVE MACRO TELEMETRY LOG",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                Text(
                    text = if (runtimeState.accessibilityConnected) "Accessibility Armed" else "In-App Engine",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (runtimeState.accessibilityConnected) EmeraldSafe else CreamMuted
                )
            }
        }

        if (runtimeState.logs.isEmpty()) {
            item {
                BronzePanelCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Telemetry standby",
                            tint = BronzeBright
                        )
                        Text(
                            text = "Tap Start Macro or Join BSS to begin live Revolution automation logging.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamSecondary
                        )
                    }
                }
            }
        } else {
            items(runtimeState.logs.take(12), key = { it.id }) { entry ->
                val catColor = when (entry.category) {
                    LogCategory.FARM -> HoneyGlow
                    LogCategory.QUEST -> VioletScript
                    LogCategory.TOKEN -> HoneyGold
                    LogCategory.HIVE -> BronzeBright
                    LogCategory.GEAR -> EmeraldSafe
                    LogCategory.ANTIBAN -> EmeraldSafe
                    LogCategory.DRIFT -> CyanDrift
                    LogCategory.RECONNECT -> CoralAlert
                    LogCategory.SCRIPT -> CreamPrimary
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EspressoCard)
                        .border(1.dp, BronzeDark.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = entry.timestampLabel,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = CreamMuted
                    )
                    Text(
                        text = entry.category.label,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        color = catColor
                    )
                    Text(
                        text = entry.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleQuickCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    accent: Color,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    BronzePanelCard(
        highlighted = enabled,
        padding = 12.dp,
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (enabled) accent else CreamMuted,
                modifier = Modifier.size(20.dp)
            )
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = EspressoDeepest,
                    checkedTrackColor = HoneyGold,
                    checkedBorderColor = BronzePrimary,
                    uncheckedThumbColor = CreamMuted,
                    uncheckedTrackColor = EspressoDeepest,
                    uncheckedBorderColor = BronzeDark
                )
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = CreamPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) BronzeBright else CreamMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
