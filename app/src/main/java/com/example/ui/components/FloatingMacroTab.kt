package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.engine.MacroEngine
import com.example.model.AfkPreferences
import com.example.model.MacroCatalog
import com.example.model.MacroProfile
import com.example.model.MacroRuntimeState
import com.example.model.MacroStatus
import com.example.ui.FloatingCorner
import com.example.ui.FloatingTabState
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
import kotlin.math.roundToInt

@Composable
fun BoxScope.FloatingMacroTabOverlay(
    tabState: FloatingTabState,
    runtimeState: MacroRuntimeState,
    activeProfile: MacroProfile,
    afkPreferences: AfkPreferences,
    onTogglePauseResume: () -> Unit,
    onStopMacro: () -> Unit,
    onToggleExpanded: (Boolean) -> Unit,
    onSelectCorner: (FloatingCorner) -> Unit,
    onUpdateProfile: (MacroProfile) -> Unit,
    onSelectField: (String) -> Unit,
    onTriggerMegaBoost: () -> Unit,
    onResetDrift: () -> Unit,
    onTestReconnect: () -> Unit,
    onTriggerConvert: () -> Unit,
    onOpenCalibration: () -> Unit,
    onToggleOledDimmer: (Boolean) -> Unit,
    onOpenFullSettings: () -> Unit,
    onHideTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!tabState.visible) return

    val haptics = LocalHapticFeedback.current
    val performHaptic: () -> Unit = {
        if (afkPreferences.hapticFeedbackEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    if (tabState.expanded) {
        BackHandler {
            onToggleExpanded(false)
        }
    }

    var dragX by remember(tabState.corner) { mutableFloatStateOf(0f) }
    var dragY by remember(tabState.corner) { mutableFloatStateOf(0f) }
    var containerWidth by remember { mutableFloatStateOf(1080f) }
    var containerHeight by remember { mutableFloatStateOf(1920f) }

    val alignment = when (tabState.corner) {
        FloatingCorner.TOP_LEFT -> Alignment.TopStart
        FloatingCorner.TOP_RIGHT -> Alignment.TopEnd
        FloatingCorner.BOTTOM_LEFT -> Alignment.BottomStart
        FloatingCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
    }

    val statusColor by animateColorAsState(
        targetValue = when (runtimeState.status) {
            MacroStatus.RUNNING -> EmeraldSafe
            MacroStatus.WALKING_TO_FIELD -> CyanDrift
            MacroStatus.CONVERTING -> HoneyGlow
            MacroStatus.PAUSED -> HoneyGold
            MacroStatus.RECALIBRATING -> CyanDrift
            MacroStatus.MICRO_BREAK -> BronzeBright
            MacroStatus.RECONNECTING -> CoralAlert
            MacroStatus.IDLE -> CreamMuted
        },
        label = "floating_status_color"
    )

    val pulseTransition = rememberInfiniteTransition(label = "floating_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = Modifier
            .matchParentSize()
            .onSizeChanged {
                containerWidth = it.width.toFloat().coerceAtLeast(1f)
                containerHeight = it.height.toFloat().coerceAtLeast(1f)
            }
    ) {
        Box(
            modifier = modifier
                .align(alignment)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                .pointerInput(tabState.corner, tabState.expanded) {
                    if (!tabState.expanded) {
                        detectDragGestures(
                            onDragEnd = {
                                val isLeft = when (tabState.corner) {
                                    FloatingCorner.TOP_LEFT, FloatingCorner.BOTTOM_LEFT -> dragX < containerWidth * 0.28f
                                    FloatingCorner.TOP_RIGHT, FloatingCorner.BOTTOM_RIGHT -> dragX < -containerWidth * 0.28f
                                }
                                val isTop = when (tabState.corner) {
                                    FloatingCorner.TOP_LEFT, FloatingCorner.TOP_RIGHT -> dragY < containerHeight * 0.28f
                                    FloatingCorner.BOTTOM_LEFT, FloatingCorner.BOTTOM_RIGHT -> dragY < -containerHeight * 0.28f
                                }
                                val snapped = when {
                                    isTop && isLeft -> FloatingCorner.TOP_LEFT
                                    isTop && !isLeft -> FloatingCorner.TOP_RIGHT
                                    !isTop && isLeft -> FloatingCorner.BOTTOM_LEFT
                                    else -> FloatingCorner.BOTTOM_RIGHT
                                }
                                dragX = 0f
                                dragY = 0f
                                onSelectCorner(snapped)
                            },
                            onDragCancel = {
                                dragX = 0f
                                dragY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragX += dragAmount.x
                                dragY += dragAmount.y
                            }
                        )
                    }
                }
        ) {
            AnimatedContent(
                targetState = tabState.expanded,
                label = "floating_tab_expand"
            ) { isExpanded ->
                if (!isExpanded) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EspressoSurface.copy(alpha = 0.96f),
                        shadowElevation = 10.dp,
                        border = BorderStroke(1.75.dp, BronzeOutlineBrush),
                        modifier = Modifier.testTag("floating_tab_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .alpha(if (runtimeState.status == MacroStatus.IDLE) 1f else pulseAlpha)
                                    .background(statusColor)
                            )
                            Column(
                                modifier = Modifier
                                    .clickable { onToggleExpanded(true) }
                                    .padding(horizontal = 2.dp)
                            ) {
                                Text(
                                    text = if (runtimeState.status == MacroStatus.PAUSED) "PAUSED"
                                    else if (runtimeState.status == MacroStatus.IDLE) "TAB READY"
                                    else "${MacroEngine.formatDuration(runtimeState.elapsedSeconds)} • ${runtimeState.bagFillPercent}%",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HoneyGlow
                                )
                                Text(
                                    text = if (runtimeState.status == MacroStatus.IDLE) {
                                        if (runtimeState.visionProjectionActive) "Vision Live" else "Honey Tab"
                                    } else {
                                        "${MacroEngine.formatCompactNumber(runtimeState.honeyPerHour)}/h"
                                    },
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (runtimeState.visionProjectionActive) CyanDrift else CreamSecondary
                                )
                            }

                            val isPausedOrIdle = runtimeState.status == MacroStatus.PAUSED || runtimeState.status == MacroStatus.IDLE
                            BronzeOutlinedButton(
                                onClick = {
                                    performHaptic()
                                    onTogglePauseResume()
                                },
                                containerColor = if (isPausedOrIdle) BronzeSubtleBg else EspressoElevated,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("floating_pause_resume_button")
                            ) {
                                Icon(
                                    imageVector = if (isPausedOrIdle) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isPausedOrIdle) "Resume or start macro" else "Pause macro",
                                    tint = HoneyGlow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = when (runtimeState.status) {
                                        MacroStatus.PAUSED -> "Resume"
                                        MacroStatus.IDLE -> "Start"
                                        else -> "Pause"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HoneyGlow
                                )
                            }

                            BronzeIconActionButton(
                                icon = Icons.Rounded.Tune,
                                contentDescription = "Open floating tab settings",
                                onClick = { onToggleExpanded(true) },
                                size = 38.dp,
                                modifier = Modifier.testTag("floating_expand_settings_button")
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = EspressoSurface.copy(alpha = 0.98f),
                        shadowElevation = 16.dp,
                        border = BorderStroke(2.dp, BronzeOutlineBrush),
                        modifier = Modifier
                            .widthIn(min = 290.dp, max = 336.dp)
                            .testTag("floating_tab_expanded_panel")
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    Column {
                                        Text(
                                            text = "Floating Control Tab",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = HoneyGlow
                                        )
                                        Text(
                                            text = "${runtimeState.status.label} • Bag ${runtimeState.bagFillPercent}% • Bat ${runtimeState.batteryPercent}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreamSecondary
                                        )
                                    }
                                }
                                BronzeIconActionButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = "Collapse floating tab",
                                    onClick = { onToggleExpanded(false) },
                                    size = 36.dp,
                                    modifier = Modifier.testTag("floating_collapse_button")
                                )
                            }

                            // Quick Pause / Resume & Stop Controls
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val isPausedOrIdle = runtimeState.status == MacroStatus.PAUSED || runtimeState.status == MacroStatus.IDLE
                                BronzeAccentButton(
                                    onClick = {
                                        performHaptic()
                                        onTogglePauseResume()
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("floating_panel_pause_resume_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPausedOrIdle) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = "Toggle pause or resume",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = when (runtimeState.status) {
                                            MacroStatus.IDLE -> "Start"
                                            MacroStatus.PAUSED -> "Resume"
                                            else -> "Pause"
                                        }
                                    )
                                }
                                BronzeOutlinedButton(
                                    onClick = {
                                        performHaptic()
                                        onStopMacro()
                                    },
                                    enabled = runtimeState.status != MacroStatus.IDLE,
                                    contentColor = CoralAlert,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("floating_panel_stop_button")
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

                            // Utility Quick Actions
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                BronzeOutlinedButton(
                                    onClick = {
                                        performHaptic()
                                        onTriggerConvert()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("floating_convert_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoMode,
                                        contentDescription = "Convert bag at hive",
                                        tint = HoneyGlow,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text("Conv", style = MaterialTheme.typography.labelSmall)
                                }
                                BronzeOutlinedButton(
                                    onClick = {
                                        performHaptic()
                                        onTriggerMegaBoost()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("floating_boost_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = "Fire Mega Boost rotation",
                                        tint = HoneyGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text("Boost", style = MaterialTheme.typography.labelSmall)
                                }
                                BronzeOutlinedButton(
                                    onClick = {
                                        performHaptic()
                                        onResetDrift()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("floating_reset_drift_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = "Reset field drift",
                                        tint = CyanDrift,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text("Anchor", style = MaterialTheme.typography.labelSmall)
                                }
                                BronzeOutlinedButton(
                                    onClick = {
                                        performHaptic()
                                        onTestReconnect()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("floating_reconnect_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Reconnect watchdog",
                                        tint = EmeraldSafe,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text("Reconn", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            // Quick Field Switcher Strip
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = "QUICK FIELD SWITCH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BronzeBright
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    MacroCatalog.fields.forEach { field ->
                                        BronzeChipButton(
                                            label = field.substringBefore(" Field").substringBefore(" Forest").substringBefore(" Patch"),
                                            selected = runtimeState.activeField == field || activeProfile.targetField == field,
                                            onClick = {
                                                performHaptic()
                                                onSelectField(field)
                                            },
                                            testTag = "floating_field_${field.lowercase().replace(' ', '_')}"
                                        )
                                    }
                                }
                            }

                            // Quick Settings Inside Floating Tab
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(EspressoDeepest.copy(alpha = 0.7f))
                                    .border(1.dp, BronzeDark, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "LIVE MACRO SETTINGS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BronzeBright
                                )
                                FloatingQuickToggle(
                                    label = "Auto Quests",
                                    checked = activeProfile.autoQuestsEnabled,
                                    onCheckedChange = { onUpdateProfile(activeProfile.copy(autoQuestsEnabled = it)) }
                                )
                                FloatingQuickToggle(
                                    label = "Auto Token Pickup",
                                    checked = activeProfile.autoTokenPickupEnabled,
                                    onCheckedChange = { onUpdateProfile(activeProfile.copy(autoTokenPickupEnabled = it)) }
                                )
                                FloatingQuickToggle(
                                    label = "Auto Hive Upgrade",
                                    checked = activeProfile.autoHiveUpgradeEnabled,
                                    onCheckedChange = { onUpdateProfile(activeProfile.copy(autoHiveUpgradeEnabled = it)) }
                                )
                                FloatingQuickToggle(
                                    label = "Auto Gear Upgrade",
                                    checked = activeProfile.autoGearUpgradeEnabled,
                                    onCheckedChange = { onUpdateProfile(activeProfile.copy(autoGearUpgradeEnabled = it)) }
                                )
                                FloatingQuickToggle(
                                    label = "Anti-Ban Jitter",
                                    checked = activeProfile.antiBanEnabled,
                                    onCheckedChange = { onUpdateProfile(activeProfile.copy(antiBanEnabled = it)) }
                                )
                                FloatingQuickToggle(
                                    label = "Anti-Field Drift",
                                    checked = activeProfile.antiFieldDriftEnabled,
                                    onCheckedChange = { onUpdateProfile(activeProfile.copy(antiFieldDriftEnabled = it)) }
                                )
                                FloatingQuickToggle(
                                    label = "Auto-Reconnect",
                                    checked = activeProfile.autoReconnectEnabled,
                                    onCheckedChange = { onUpdateProfile(activeProfile.copy(autoReconnectEnabled = it)) }
                                )
                                FloatingQuickToggle(
                                    label = "OLED Night Dimmer",
                                    checked = afkPreferences.oledNightDimmer,
                                    onCheckedChange = onToggleOledDimmer
                                )
                            }

                            // Corner Dock Selector
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "DOCK CORNER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BronzeBright
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf(
                                        FloatingCorner.TOP_LEFT to "TL",
                                        FloatingCorner.TOP_RIGHT to "TR",
                                        FloatingCorner.BOTTOM_LEFT to "BL",
                                        FloatingCorner.BOTTOM_RIGHT to "BR"
                                    ).forEach { (corner, shortLabel) ->
                                        BronzeChipButton(
                                            label = shortLabel,
                                            selected = tabState.corner == corner,
                                            onClick = { onSelectCorner(corner) },
                                            modifier = Modifier.weight(1f),
                                            testTag = "floating_corner_${shortLabel.lowercase()}"
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                BronzePrimaryButton(
                                    onClick = {
                                        onToggleExpanded(false)
                                        onOpenFullSettings()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("floating_full_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Full settings",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Config", style = MaterialTheme.typography.labelMedium)
                                }
                                BronzeOutlinedButton(
                                    onClick = {
                                        onToggleExpanded(false)
                                        onOpenCalibration()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("floating_calibration_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CenterFocusStrong,
                                        contentDescription = "Calibrate controls",
                                        tint = CyanDrift,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Calibrate", style = MaterialTheme.typography.labelMedium)
                                }
                                BronzeOutlinedButton(
                                    onClick = onHideTab,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("floating_hide_tab_button")
                                ) {
                                    Text("Hide", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingQuickToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .padding(vertical = 1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = CreamPrimary
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EspressoDeepest,
                checkedTrackColor = HoneyGold,
                checkedBorderColor = BronzePrimary,
                uncheckedThumbColor = CreamMuted,
                uncheckedTrackColor = EspressoCard,
                uncheckedBorderColor = BronzeDark
            )
        )
    }
}
