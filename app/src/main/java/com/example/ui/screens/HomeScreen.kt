package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
import com.example.model.MacroCatalog
import com.example.ui.components.HomePerformanceGraphsCard
import com.example.ui.components.MonoStatChip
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

@OptIn(ExperimentalLayoutApi::class)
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
    onSkipQueuedObjective: () -> Unit = {},
    onClearQueuedObjectives: () -> Unit = {},
    isCalibrationConfigured: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val triggerHaptic: () -> Unit = {
        if (afkPreferences.hapticFeedbackEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    val overlayArmed = systemOverlayActive || afkPreferences.floatingTapEnabled
    val allSystemsArmed = runtimeState.accessibilityConnected &&
        runtimeState.visionProjectionActive &&
        overlayArmed &&
        isCalibrationConfigured
    var checklistExpanded by remember(allSystemsArmed) { mutableStateOf(!allSystemsArmed) }
    var graphsExpanded by remember(runtimeState.status) {
        mutableStateOf(runtimeState.status != MacroStatus.IDLE || runtimeState.honeyEarned > 0L)
    }
    var showLogViewerDialog by remember { mutableStateOf(false) }
    var showHiveAdvisorDialog by remember { mutableStateOf(false) }
    var showBatteryEstimatorDialog by remember { mutableStateOf(false) }
    var showSetupInstructionsDialog by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var commandPaletteQuery by remember { mutableStateOf("") }

    val buildGuide = MacroCatalog.hiveBuildGuide(activeProfile)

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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Sleek Hero Control Card with Subtle Honeycomb Circuit Backdrop
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = EspressoCard,
                border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.82f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.img_honey_hero_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.15f,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        EspressoCard.copy(alpha = 0.62f),
                                        EspressoCard.copy(alpha = 0.94f),
                                        EspressoCard
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                color = BronzeSubtleBg.copy(alpha = 0.9f),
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

                        // Live Active Event & Boost Signal Strip
                        val hasLiveSignals = runtimeState.boostRotationActive ||
                            runtimeState.activeBoostOcrLabel.isNotBlank() ||
                            runtimeState.windyBeeDetected ||
                            runtimeState.sproutOrPuffDetected ||
                            runtimeState.stickerSpottedLabel.isNotBlank() ||
                            runtimeState.nightHuntActive ||
                            runtimeState.stumpSnailActive
                        if (hasLiveSignals) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                if (runtimeState.boostRotationActive) {
                                    StatusPillBadge(
                                        text = "4x BOOST ${MacroEngine.formatDuration(runtimeState.boostRemainingSeconds)}",
                                        accentColor = HoneyGlow
                                    )
                                }
                                if (runtimeState.activeBoostOcrLabel.isNotBlank()) {
                                    StatusPillBadge(
                                        text = runtimeState.activeBoostOcrLabel.uppercase(),
                                        accentColor = EmeraldSafe
                                    )
                                }
                                if (runtimeState.windyBeeDetected) {
                                    StatusPillBadge(text = "WINDY BEE", accentColor = CyanDrift)
                                }
                                if (runtimeState.sproutOrPuffDetected) {
                                    StatusPillBadge(
                                        text = runtimeState.rareEventLabel.ifBlank { "RARE SPAWN" }.uppercase(),
                                        accentColor = VioletScript
                                    )
                                }
                                if (runtimeState.stickerSpottedLabel.isNotBlank()) {
                                    StatusPillBadge(text = runtimeState.stickerSpottedLabel, accentColor = HoneyGold)
                                }
                                if (runtimeState.nightHuntActive) {
                                    StatusPillBadge(text = "NIGHT HUNT", accentColor = VioletScript)
                                }
                                if (runtimeState.stumpSnailActive) {
                                    StatusPillBadge(text = "STUMP SNAIL", accentColor = EmeraldSafe)
                                }
                            }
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
                                color = EspressoDeepest.copy(alpha = 0.9f),
                                border = BorderStroke(
                                    1.dp,
                                    if (accReady) EmeraldSafe.copy(alpha = 0.6f) else CoralAlert.copy(alpha = 0.8f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_readiness_touch")
                            ) {
                                Text(
                                    text = if (accReady) "Touch: Ready" else "Enable Touch",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (accReady) EmeraldSafe else CoralAlert,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                )
                            }

                            Surface(
                                onClick = onToggleVision,
                                shape = RoundedCornerShape(10.dp),
                                color = EspressoDeepest.copy(alpha = 0.9f),
                                border = BorderStroke(
                                    1.dp,
                                    if (runtimeState.visionProjectionActive) CyanDrift.copy(alpha = 0.7f) else BronzeDark
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_readiness_vision")
                            ) {
                                Text(
                                    text = if (runtimeState.visionProjectionActive) "OCR: Live" else "OCR: Standby",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (runtimeState.visionProjectionActive) CyanDrift else CreamMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                )
                            }

                            Surface(
                                onClick = onNavigateToAutomation,
                                shape = RoundedCornerShape(10.dp),
                                color = EspressoDeepest.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, BronzeDark),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_readiness_shield")
                            ) {
                                Text(
                                    text = "Shield ${runtimeState.antiBanSafetyScore}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = HoneyGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                )
                            }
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

        if (afkPreferences.dashboardShowChecklist) {
        // 2b. Interactive Pre-Flight Setup Checklist Card
        item {
            val readyCount = listOf(
                runtimeState.accessibilityConnected,
                runtimeState.visionProjectionActive,
                overlayArmed,
                isCalibrationConfigured
            ).count { it }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EspressoSurface,
                border = BorderStroke(
                    1.dp,
                    if (allSystemsArmed) EmeraldSafe.copy(alpha = 0.45f) else HoneyGold.copy(alpha = 0.65f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { checklistExpanded = !checklistExpanded }
                            .testTag("home_preflight_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = "Pre-flight setup checklist",
                                tint = if (allSystemsArmed) EmeraldSafe else HoneyGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "PRE-FLIGHT CHECKLIST",
                                style = MaterialTheme.typography.labelSmall,
                                color = BronzeBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPillBadge(
                                text = if (allSystemsArmed) "ALL ARMED ($readyCount/4)" else "$readyCount/4 READY",
                                accentColor = if (allSystemsArmed) EmeraldSafe else HoneyGold
                            )
                            Icon(
                                imageVector = if (checklistExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (checklistExpanded) "Collapse checklist" else "Expand checklist",
                                tint = CreamMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = checklistExpanded,
                        enter = expandVertically(spring()) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PreflightCheckRow(
                                label = "Accessibility Touch Service",
                                ready = runtimeState.accessibilityConnected,
                                actionLabel = "Enable",
                                onAction = onOpenAccessibilitySettings,
                                testTag = "preflight_accessibility_action"
                            )
                            PreflightCheckRow(
                                label = "Screen Vision OCR Reader",
                                ready = runtimeState.visionProjectionActive,
                                actionLabel = "Activate",
                                onAction = onToggleVision,
                                testTag = "preflight_vision_action"
                            )
                            PreflightCheckRow(
                                label = "Roblox Floating Control HUD",
                                ready = overlayArmed,
                                actionLabel = "Enable HUD",
                                onAction = onToggleSystemOverlay,
                                testTag = "preflight_overlay_action"
                            )
                            PreflightCheckRow(
                                label = "Touch & HUD Calibration",
                                ready = isCalibrationConfigured,
                                actionLabel = "Calibrate",
                                onAction = onOpenCalibration,
                                testTag = "preflight_calibration_action"
                            )
                            Spacer(Modifier.height(2.dp))
                            BronzeOutlinedButton(
                                onClick = { showSetupInstructionsDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_setup_instructions_button")
                            ) {
                                Text("How to Activate Settings & Setup Guide", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 2bb. AI Hive Advisor & Battery Endurance Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EspressoSurface,
                border = BorderStroke(1.dp, CyanDrift.copy(alpha = 0.45f)),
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
                                text = "HIVE OPTIMIZER & BATTERY ENDURANCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanDrift,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildGuide.buildLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = CreamPrimary
                            )
                        }
                        StatusPillBadge(
                            text = "SHIELD ${runtimeState.antiBanSafetyScore}%",
                            accentColor = EmeraldSafe
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BronzeOutlinedButton(
                            onClick = { showHiveAdvisorDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_hive_advisor_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Tune, contentDescription = null, tint = HoneyGlow, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bee Loadout Advisor", style = MaterialTheme.typography.labelSmall)
                        }
                        BronzeOutlinedButton(
                            onClick = { showBatteryEstimatorDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_battery_estimator_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null, tint = CyanDrift, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AFK Battery Est.", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 2c. Up Next Queued Objectives Strip
        if (runtimeState.queuedObjectives.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EspressoCard,
                    border = BorderStroke(1.dp, CyanDrift.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "UP NEXT (${runtimeState.queuedObjectives.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanDrift,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BronzeOutlinedButton(
                                    onClick = {
                                        triggerHaptic()
                                        onSkipQueuedObjective()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("home_queue_skip_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Skip next queued objective",
                                        tint = HoneyGlow,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text("Skip", style = MaterialTheme.typography.labelSmall)
                                }
                                BronzeOutlinedButton(
                                    onClick = {
                                        triggerHaptic()
                                        onClearQueuedObjectives()
                                    },
                                    contentColor = CoralAlert,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("home_queue_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ClearAll,
                                        contentDescription = "Clear queued objectives",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text("Clear", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            runtimeState.queuedObjectives.forEachIndexed { idx, objectiveId ->
                                StatusPillBadge(
                                    text = "#${idx + 1} ${MacroEngine.friendlyObjectiveLabel(objectiveId)}",
                                    accentColor = if (idx == 0) HoneyGlow else CyanDrift
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        item {
            BronzePanelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("COMMAND PALETTE", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Find and run a quick app action", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    BronzeOutlinedButton(onClick = { commandPaletteQuery = ""; showCommandPalette = true }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Open command palette")
                        Spacer(Modifier.width(6.dp))
                        Text("Search actions")
                    }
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

        if (afkPreferences.dashboardShowGraphs) {
        // 4b. Live Telemetry & Performance Graphs (Collapsible)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { graphsExpanded = !graphsExpanded },
                    shape = RoundedCornerShape(14.dp),
                    color = EspressoSurface,
                    border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("home_graphs_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShowChart,
                                contentDescription = "Toggle live honey and bag graphs",
                                tint = HoneyGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "LIVE TELEMETRY & GRAPHS",
                                style = MaterialTheme.typography.labelSmall,
                                color = BronzeBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPillBadge(
                                text = "${MacroEngine.formatCompactNumber(runtimeState.honeyPerHour)}/h",
                                accentColor = HoneyGlow
                            )
                            Icon(
                                imageVector = if (graphsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (graphsExpanded) "Hide live graphs" else "Show live graphs",
                                tint = CreamMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = graphsExpanded,
                    enter = expandVertically(spring()) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    HomePerformanceGraphsCard(
                        runtimeState = runtimeState,
                        bagThresholdPercent = bagConvertThresholdPercent,
                        onOpenAnalytics = onNavigateToAnalytics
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

        if (afkPreferences.dashboardShowRecentActivity) {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BronzeOutlinedButton(
                            onClick = { showLogViewerDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("home_view_all_logs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "View searchable activity logs",
                                tint = CyanDrift,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("View All (${runtimeState.logs.size})", style = MaterialTheme.typography.labelSmall)
                        }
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
                                .background(logCategoryColor(entry.category))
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

    if (showCommandPalette) {
        val actions = listOf(
            Triple("Start / Pause macro", "start pause resume run", onStartOrTogglePause),
            Triple("Stop macro safely", "stop end halt", onStopMacro),
            Triple("Join Roblox", "join roblox game", onJoinBss),
            Triple("Open Automation settings", "automation profile settings", onNavigateToAutomation),
            Triple("Open Analytics", "analytics stats honey rate", onNavigateToAnalytics),
            Triple("Open Calibration", "calibration screen setup", onOpenCalibration),
            Triple("Show floating controls", "floating overlay controls", onShowFloatingTab),
            Triple("Toggle Screen Vision", "vision screen capture", onToggleVision),
            Triple("Open Accessibility settings", "accessibility permission", onOpenAccessibilitySettings)
        )
        val filtered = actions.filter { (label, keywords, _) ->
            commandPaletteQuery.isBlank() ||
                label.contains(commandPaletteQuery, ignoreCase = true) ||
                keywords.contains(commandPaletteQuery, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showCommandPalette = false },
            title = { Text("Command Palette", color = CreamPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commandPaletteQuery,
                        onValueChange = { commandPaletteQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Search actions…") }
                    )
                    if (filtered.isEmpty()) {
                        Text("No matching actions. Try another search.", color = CreamSecondary)
                    } else {
                        filtered.forEach { (label, _, action) ->
                            BronzeOutlinedButton(
                                onClick = {
                                    showCommandPalette = false
                                    action()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(label) }
                        }
                    }
                }
            },
            confirmButton = {
                BronzeOutlinedButton(onClick = { showCommandPalette = false }) { Text("Close") }
            }
        )
    }

    if (showLogViewerDialog) {
        ActivityLogViewerDialog(
            logs = runtimeState.logs,
            onClearLogs = onClearLogs,
            onDismiss = { showLogViewerDialog = false }
        )
    }

    if (showHiveAdvisorDialog) {
        HiveAdvisorDialog(
            buildGuide = buildGuide,
            activeProfile = activeProfile,
            onDismiss = { showHiveAdvisorDialog = false }
        )
    }

    if (showBatteryEstimatorDialog) {
        BatteryEstimatorDialog(
            runtimeState = runtimeState,
            afkPreferences = afkPreferences,
            onDismiss = { showBatteryEstimatorDialog = false }
        )
    }

    if (showSetupInstructionsDialog) {
        SetupInstructionsDialog(
            onOpenAccessibility = onOpenAccessibilitySettings,
            onOpenVision = onToggleVision,
            onOpenOverlay = onToggleSystemOverlay,
            onOpenCalibration = onOpenCalibration,
            onDismiss = { showSetupInstructionsDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HiveAdvisorDialog(
    buildGuide: MacroCatalog.HiveBuildGuide,
    activeProfile: MacroProfile,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = {
            Text(text = buildGuide.buildLabel, color = HoneyGlow, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(text = buildGuide.summary, style = MaterialTheme.typography.bodyMedium, color = CreamPrimary)
                Text(text = "Key Keepers & Mythics:", style = MaterialTheme.typography.labelSmall, color = BronzeBright, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    buildGuide.keyKeepers.take(16).forEach { bee ->
                        StatusPillBadge(text = bee, accentColor = HoneyGlow)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(text = "Strategy Tip:", style = MaterialTheme.typography.labelSmall, color = CyanDrift, fontWeight = FontWeight.Bold)
                Text(text = buildGuide.avoidTips, style = MaterialTheme.typography.bodySmall, color = CreamSecondary)
            }
        },
        confirmButton = {
            BronzePrimaryButton(onClick = onDismiss) {
                Text("Got It")
            }
        }
    )
}

@Composable
private fun BatteryEstimatorDialog(
    runtimeState: MacroRuntimeState,
    afkPreferences: AfkPreferences,
    onDismiss: () -> Unit
) {
    val goal = afkPreferences.honeyGoalAmount.coerceAtLeast(1L)
    val remainingHoney = (goal - runtimeState.honeyEarned).coerceAtLeast(0L)
    val rate = runtimeState.honeyPerHour.coerceAtLeast(1L)
    val hoursToGoal = remainingHoney.toDouble() / rate.toDouble()
    val batteryPct = runtimeState.batteryPercent.coerceIn(1, 100)
    val estBatteryHours = (batteryPct * 0.12).coerceAtLeast(0.5)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = {
            Text(text = "AFK Battery & Goal Estimator", color = CyanDrift, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                MonoStatChip(
                    label = "Time to Honey Goal (${MacroEngine.formatCompactNumber(goal)})",
                    value = if (runtimeState.honeyEarned >= goal) "Goal Reached!" else String.format(Locale.US, "%.1f hours", hoursToGoal),
                    accent = HoneyGlow
                )
                MonoStatChip(
                    label = "Estimated Battery Endurance",
                    value = String.format(Locale.US, "%.1f hours remaining (%d%% bat)", estBatteryHours, batteryPct),
                    accent = if (batteryPct <= 20) CoralAlert else EmeraldSafe
                )
                Text(
                    text = "Tip: Enable Low Battery Guard & Thermal Protector in Settings to automatically pause the macro when battery drops below ${afkPreferences.minBatteryPercent}% or temp exceeds ${afkPreferences.maxTempCelsius.toInt()}°C.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamSecondary
                )
            }
        },
        confirmButton = {
            BronzePrimaryButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

private fun logCategoryColor(category: LogCategory): Color = when (category) {
    LogCategory.FARM -> HoneyGold
    LogCategory.TOKEN -> HoneyGlow
    LogCategory.QUEST -> VioletScript
    LogCategory.DRIFT -> CyanDrift
    LogCategory.RECONNECT -> CoralAlert
    LogCategory.HIVE, LogCategory.GEAR -> EmeraldSafe
    LogCategory.ANTIBAN -> BronzeBright
    LogCategory.SCRIPT -> VioletScript
    LogCategory.VISION -> CyanDrift
    LogCategory.BOOST -> HoneyGlow
    LogCategory.WEBHOOK -> EmeraldSafe
}

@Composable
private fun PreflightCheckRow(
    label: String,
    ready: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(EspressoDeepest.copy(alpha = 0.7f))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (ready) "$label ready" else "$label needs setup",
                tint = if (ready) EmeraldSafe else CoralAlert,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (ready) CreamPrimary else CreamSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (ready) {
            Text(
                text = "OK",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldSafe
            )
        } else {
            BronzeOutlinedButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag(testTag)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelSmall, color = HoneyGlow)
            }
        }
    }
}

@Composable
private fun ActivityLogViewerDialog(
    logs: List<com.example.model.MacroLogEntry>,
    onClearLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<LogCategory?>(null) }

    val filtered = remember(logs, searchQuery, selectedCategory) {
        logs.filter { entry ->
            val catOk = selectedCategory == null || entry.category == selectedCategory
            val queryOk = searchQuery.isBlank() ||
                entry.message.contains(searchQuery.trim(), ignoreCase = true) ||
                entry.category.label.contains(searchQuery.trim(), ignoreCase = true)
            catOk && queryOk
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Activity Log (${filtered.size}/${logs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = HoneyGlow
                )
                if (logs.isNotEmpty()) {
                    BronzeOutlinedButton(
                        onClick = onClearLogs,
                        contentColor = CoralAlert,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(60) },
                    label = { Text("Search logs (e.g. Mondo, Robo, Quest)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search activity logs",
                            tint = HoneyGold
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HoneyGold,
                        unfocusedBorderColor = BronzePrimary,
                        focusedLabelColor = HoneyGlow,
                        unfocusedLabelColor = CreamSecondary,
                        focusedTextColor = CreamPrimary,
                        unfocusedTextColor = CreamPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_log_search_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    BronzeChipButton(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null }
                    )
                    LogCategory.entries.forEach { category ->
                        BronzeChipButton(
                            label = category.label.lowercase().replaceFirstChar { it.uppercase() },
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = if (selectedCategory == category) null else category }
                        )
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = "No matching events.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EspressoDeepest,
                                border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = entry.timestampLabel,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CreamMuted
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.category.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = logCategoryColor(entry.category),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = entry.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreamPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            BronzeAccentButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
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

@Composable
private fun SetupInstructionsDialog(
    onOpenAccessibility: () -> Unit,
    onOpenVision: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenCalibration: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = {
            Text(text = "Macro Setup & Activation Guide", color = HoneyGlow, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Follow these simple steps to activate the required system settings for seamless automated AFK macroing in Roblox:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamPrimary
                )
                SetupStepItem(
                    stepNumber = "1",
                    title = "Accessibility Touch Service",
                    description = "Required for automatic joystick walking, jumping, and harvesting clicks. Tap 'Open Accessibility', find 'Honey Macro' in Downloaded Services, and toggle it ON.",
                    actionLabel = "Open Accessibility",
                    onClick = { onDismiss(); onOpenAccessibility() }
                )
                SetupStepItem(
                    stepNumber = "2",
                    title = "Screen Vision OCR Reader",
                    description = "Required to read live honey counters, backpack fill percentage, quest texts, and detect rare spawns/sprouts. Tap 'Activate OCR' and grant screen capture permission when prompted.",
                    actionLabel = "Activate OCR",
                    onClick = { onDismiss(); onOpenVision() }
                )
                SetupStepItem(
                    stepNumber = "3",
                    title = "Roblox Floating Control HUD",
                    description = "Enables the floating macro pill on top of Roblox so you can start, pause, or stop anytime. Grant 'Display over other apps' permission when prompted.",
                    actionLabel = "Enable HUD",
                    onClick = { onDismiss(); onOpenOverlay() }
                )
                SetupStepItem(
                    stepNumber = "4",
                    title = "Touch & HUD Calibration",
                    description = "Calibrates joystick touch boundaries and button regions to match your device screen resolution for perfect accuracy.",
                    actionLabel = "Calibrate",
                    onClick = { onDismiss(); onOpenCalibration() }
                )
            }
        },
        confirmButton = {
            BronzePrimaryButton(onClick = onDismiss) {
                Text("Got It")
            }
        }
    )
}

@Composable
private fun SetupStepItem(
    stepNumber: String,
    title: String,
    description: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = EspressoDeepest.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, BronzeDark)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPillBadge(text = "STEP $stepNumber", accentColor = HoneyGold)
                    Text(text = title, style = MaterialTheme.typography.titleSmall, color = CreamPrimary)
                }
                BronzeOutlinedButton(
                    onClick = onClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = CreamSecondary)
        }
    }
}
