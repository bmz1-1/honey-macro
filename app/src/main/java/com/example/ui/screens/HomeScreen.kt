package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.MacroEngine
import com.example.model.AfkPreferences
import com.example.ui.FloatingTabState
import com.example.model.LogCategory
import com.example.model.MacroProfile
import com.example.model.MacroRuntimeState
import com.example.model.MacroStatus
import com.example.ui.components.BronzeAccentButton
import com.example.ui.components.BronzeChipButton
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.BronzePrimaryButton
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.BronzeDark
import com.example.ui.theme.BronzeOutlineBrush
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
import com.example.ui.theme.EspressoSurface
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VioletScript
import java.util.Locale

@Composable
fun HomeScreen(
    runtimeState: MacroRuntimeState,
    profiles: List<MacroProfile>,
    activeProfile: MacroProfile,
    floatingTabState: FloatingTabState,
    afkPreferences: AfkPreferences,
    bagConvertThresholdPercent: Int,
    onStartOrTogglePause: () -> Unit,
    onStopMacro: () -> Unit,
    onJoinBss: () -> Unit,
    onShowFloatingTab: () -> Unit,
    systemOverlayActive: Boolean = false,
    onToggleSystemOverlay: () -> Unit = {},
    onSelectProfile: (MacroProfile) -> Unit,
    onUpdateProfile: (MacroProfile) -> Unit,
    onCreateQuickProfile: () -> Unit,
    onTriggerMegaBoost: () -> Unit,
    onResetDrift: () -> Unit,
    onTestReconnect: () -> Unit,
    onToggleVision: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenCalibration: () -> Unit,
    onNavigateToAutomation: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val triggerHaptic: () -> Unit = {
        if (afkPreferences.hapticFeedbackEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    val isPausedOrIdle = runtimeState.status == MacroStatus.PAUSED || runtimeState.status == MacroStatus.IDLE
    val statusAccent = when (runtimeState.status) {
        MacroStatus.RUNNING -> EmeraldSafe
        MacroStatus.WALKING_TO_FIELD -> CyanDrift
        MacroStatus.CONVERTING -> HoneyGlow
        MacroStatus.PAUSED -> HoneyGold
        MacroStatus.RECALIBRATING -> CyanDrift
        MacroStatus.MICRO_BREAK -> BronzeBright
        MacroStatus.RECONNECTING -> CoralAlert
        MacroStatus.IDLE -> CreamMuted
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Sleek Hero Control Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = EspressoCard,
                border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Header Status & Field
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatusPillBadge(
                            text = runtimeState.status.label.uppercase(),
                            accentColor = statusAccent
                        )

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BronzeSubtleBg,
                            border = BorderStroke(1.dp, BronzeDark)
                        ) {
                            Text(
                                text = runtimeState.activeField.ifBlank { activeProfile.targetField },
                                style = MaterialTheme.typography.labelSmall,
                                color = HoneyGlow,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Profile Title & Action Status
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = activeProfile.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = CreamPrimary
                        )
                        Text(
                            text = runtimeState.currentActionLabel.ifBlank { "Ready to run" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Primary Start / Stop Controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BronzeAccentButton(
                            onClick = {
                                triggerHaptic()
                                onStartOrTogglePause()
                            },
                            accentColor = if (isPausedOrIdle) HoneyGlow else HoneyGold,
                            contentColor = EspressoDeepest,
                            modifier = Modifier
                                .weight(1.5f)
                                .height(54.dp)
                                .testTag("home_start_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPausedOrIdle) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (isPausedOrIdle) "Start macro" else "Pause macro",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (runtimeState.status) {
                                    MacroStatus.IDLE -> "Start Macro"
                                    MacroStatus.PAUSED -> "Resume"
                                    else -> "Pause"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        BronzeOutlinedButton(
                            onClick = {
                                triggerHaptic()
                                onStopMacro()
                            },
                            enabled = runtimeState.status != MacroStatus.IDLE,
                            contentColor = CoralAlert,
                            modifier = Modifier
                                .weight(0.9f)
                                .height(54.dp)
                                .testTag("home_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop macro",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Stop", fontWeight = FontWeight.Bold)
                        }
                    }

                    // 3 Metric Badges in a clean horizontal row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MetricTile(
                            label = "Honey / hr",
                            value = MacroEngine.formatCompactNumber(runtimeState.honeyPerHour),
                            accent = HoneyGlow,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Bag Fill",
                            value = "${runtimeState.bagFillPercent}%",
                            accent = if (runtimeState.bagFillPercent >= 90) CoralAlert else HoneyGold,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Session Uptime",
                            value = MacroEngine.formatDuration(runtimeState.elapsedSeconds),
                            accent = CyanDrift,
                            modifier = Modifier.weight(1.1f)
                        )
                    }

                    // Compact Pre-Flight Readiness Row (Touch Service, Screen Vision, Safety Score)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val accReady = runtimeState.accessibilityConnected
                        Surface(
                            onClick = { if (!accReady) onOpenAccessibilitySettings() },
                            shape = RoundedCornerShape(10.dp),
                            color = EspressoDeepest,
                            border = BorderStroke(
                                1.dp,
                                if (accReady) EmeraldSafe.copy(alpha = 0.6f) else CoralAlert.copy(alpha = 0.8f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_readiness_touch")
                        ) {
                            Text(
                                text = if (accReady) "Touch: Ready" else "Enable Touch",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (accReady) EmeraldSafe else CoralAlert,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        Surface(
                            onClick = onToggleVision,
                            shape = RoundedCornerShape(10.dp),
                            color = EspressoDeepest,
                            border = BorderStroke(
                                1.dp,
                                if (runtimeState.visionProjectionActive) CyanDrift.copy(alpha = 0.7f) else BronzeDark
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_readiness_vision")
                        ) {
                            Text(
                                text = if (runtimeState.visionProjectionActive) "OCR: Live" else "OCR: Standby",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (runtimeState.visionProjectionActive) CyanDrift else CreamMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EspressoDeepest,
                            border = BorderStroke(1.dp, BronzeDark),
                            modifier = Modifier.weight(0.95f)
                        ) {
                            Text(
                                text = "Shield ${runtimeState.antiBanSafetyScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = HoneyGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Honey Goal & Boost Progress Card
        item {
            val goal = afkPreferences.honeyGoalAmount.coerceAtLeast(1L)
            val progress = (runtimeState.honeyEarned.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EspressoSurface,
                border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "Goal: ${MacroEngine.formatCompactNumber(runtimeState.honeyEarned)} / ${MacroEngine.formatCompactNumber(goal)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = CreamPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            val etaText = when {
                                runtimeState.honeyEarned >= goal -> "Goal reached!"
                                runtimeState.estimatedTimeToGoalSec > 0L -> "ETA ${MacroEngine.formatDuration(runtimeState.estimatedTimeToGoalSec)}"
                                else -> "Start macro for ETA"
                            }
                            Text(
                                text = "$etaText • Bat ${runtimeState.batteryPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamMuted
                            )
                        }

                        BronzeOutlinedButton(
                            onClick = {
                                triggerHaptic()
                                onTriggerMegaBoost()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("home_mega_boost_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Launch boost",
                                tint = HoneyGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (runtimeState.boostRotationActive) {
                                    "Boost ${MacroEngine.formatDuration(runtimeState.boostRemainingSeconds)}"
                                } else {
                                    "4x Boost"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (progress >= 1f) EmeraldSafe else HoneyGlow,
                        trackColor = EspressoDeepest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        // 3. Quick Tools Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "QUICK TOOLS",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BronzePrimaryButton(
                        onClick = {
                            triggerHaptic()
                            onJoinBss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_join_bss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = "Launch game",
                            tint = HoneyGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Join BSS", fontWeight = FontWeight.SemiBold)
                    }

                    BronzeOutlinedButton(
                        onClick = onOpenCalibration,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_calibration_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Calibrate",
                            tint = HoneyGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Calibrate UI", fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BronzeOutlinedButton(
                        onClick = onToggleVision,
                        containerColor = if (runtimeState.visionProjectionActive) BronzeBright.copy(alpha = 0.15f) else EspressoCard,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_toggle_vision_button")
                    ) {
                        Icon(
                            imageVector = if (runtimeState.visionProjectionActive) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Screen Vision",
                            tint = if (runtimeState.visionProjectionActive) EmeraldSafe else CyanDrift,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (runtimeState.visionProjectionActive) "Vision Active" else "Screen OCR",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    BronzeOutlinedButton(
                        onClick = onToggleSystemOverlay,
                        containerColor = if (systemOverlayActive) BronzeBright.copy(alpha = 0.15f) else EspressoCard,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_restore_tab_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Roblox Floating HUD overlay controls",
                            tint = if (systemOverlayActive) EmeraldSafe else HoneyGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (systemOverlayActive) "Roblox HUD: ON" else "Float on Roblox",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 4. Macro Profiles Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "MACRO PROFILES",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BronzeOutlinedButton(
                            onClick = onNavigateToAutomation,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.testTag("home_tune_all_button")
                        ) {
                            Text("Tune Settings", style = MaterialTheme.typography.labelSmall)
                        }
                        BronzeOutlinedButton(
                            onClick = onCreateQuickProfile,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.testTag("home_new_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add",
                                tint = HoneyGlow,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text("New", style = MaterialTheme.typography.labelSmall)
                        }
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

        // 5. Diagnostics Quick Actions (Anchor & Reconnect test)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BronzeOutlinedButton(
                    onClick = onResetDrift,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_reset_drift_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Anchor drift",
                        tint = CyanDrift,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Re-Anchor Field", style = MaterialTheme.typography.labelSmall)
                }

                BronzeOutlinedButton(
                    onClick = onTestReconnect,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_test_reconnect_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Test reconnect",
                        tint = EmeraldSafe,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Test Reconnect", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // 6. Recent Activity Log (Clean & Compact)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "RECENT ACTIVITY",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright,
                    fontWeight = FontWeight.Bold
                )

                if (runtimeState.logs.isNotEmpty()) {
                    BronzeOutlinedButton(
                        onClick = onClearLogs,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("home_clear_logs_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear logs",
                            tint = CreamMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (runtimeState.logs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EspressoSurface,
                    border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Macro is idle. Tap Start Macro to begin harvesting and view live events.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(runtimeState.logs.take(5), key = { it.id }) { entry ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EspressoSurface,
                    border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = entry.timestampLabel,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = CreamMuted
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(HoneyGold)
                        )
                        Text(
                            text = entry.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = EspressoElevated,
        border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CreamMuted,
                fontSize = 10.sp
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
