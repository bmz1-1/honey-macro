package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.PathStep
import com.example.model.CalibrationPreset
import com.example.model.CalibrationTarget
import com.example.model.DeviceCalibration
import com.example.model.MacroCatalog
import com.example.model.ScreenPoint
import com.example.model.ScreenRegion
import com.example.model.VisionTelemetryState
import com.example.ui.components.BronzeAccentButton
import com.example.ui.components.BronzeChipButton
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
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
import com.example.ui.theme.EspressoDeepest
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VioletScript
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalibrationScreen(
    calibration: DeviceCalibration,
    visionState: VisionTelemetryState,
    liveOverlayActive: Boolean = false,
    customRoutes: Map<String, List<PathStep>> = emptyMap(),
    onUpdateCalibration: (DeviceCalibration) -> Unit,
    onApplyPreset: (CalibrationPreset) -> Unit,
    onAutoCalibrate: () -> Unit = {},
    onToggleVisionProjection: () -> Unit,
    onToggleLiveOverlay: () -> Unit = {},
    onTestTarget: (CalibrationTarget) -> Unit,
    onStartPathRecording: (String) -> Unit = {},
    onClearCustomRoute: (String) -> Unit = {},
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTarget by remember { mutableStateOf(CalibrationTarget.JOYSTICK) }
    var showRegionTargets by remember { mutableStateOf(false) }
    var selectedRecordTarget by remember { mutableStateOf(MacroCatalog.fields.first()) }
    val context = LocalContext.current
    val calibrationPreferences = remember(context) {
        context.getSharedPreferences("honey_macro_calibration", android.content.Context.MODE_PRIVATE)
    }
    var automaticUiCentering by remember {
        mutableStateOf(calibrationPreferences.getBoolean("automatic_ui_centering", false))
    }
    // Re-run once per observed display size, never on every captured frame. Manual coordinate edits
    // remain untouched until the screen dimensions actually change.
    LaunchedEffect(automaticUiCentering, visionState.projectionActive, visionState.screenWidthPx, visionState.screenHeightPx) {
        if (automaticUiCentering && visionState.projectionActive &&
            visionState.screenWidthPx > 0 && visionState.screenHeightPx > 0) {
            val key = "${visionState.screenWidthPx}x${visionState.screenHeightPx}"
            if (calibrationPreferences.getString("last_auto_centered_size", "") != key) {
                onAutoCalibrate()
                calibrationPreferences.edit().putString("last_auto_centered_size", key).apply()
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header Row
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BronzeOutlinedButton(
                    onClick = onNavigateBack,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("calibration_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = HoneyGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vision & Touch Calibration",
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamPrimary
                    )
                    Text(
                        text = "Map Roblox controls & OCR boxes for ${calibration.preset.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BronzeBright
                    )
                }
            }
        }

        // 1. Real-Time Screen Vision & ML Kit OCR Card
        item {
            BronzePanelCard(highlighted = visionState.projectionActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Real-Time Screen Vision & ML Kit OCR",
                            style = MaterialTheme.typography.titleMedium,
                            color = HoneyGlow
                        )
                        Text(
                            text = if (visionState.projectionActive) {
                                "Live capture active (${visionState.lastFrameProcessedMs}ms/frame)"
                            } else {
                                "Reads Backpack %, Tokens, Quests & Disconnect popups"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamSecondary
                        )
                    }
                    StatusPillBadge(
                        text = if (visionState.projectionActive) "LIVE OCR" else "STANDBY",
                        accentColor = if (visionState.projectionActive) EmeraldSafe else CreamMuted
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MonoStatChip(
                        label = "Bag OCR",
                        value = "${visionState.backpackFillPercent}%",
                        accent = if (visionState.backpackFillPercent >= 90) CoralAlert else HoneyGlow,
                        modifier = Modifier.weight(0.85f)
                    )
                    MonoStatChip(
                        label = "Honey OCR",
                        value = visionState.honeyCounterOcrRaw.ifBlank { "--" },
                        accent = if (visionState.honeyOcrRateActive) EmeraldSafe else CreamSecondary,
                        modifier = Modifier.weight(1.1f)
                    )
                    MonoStatChip(
                        label = "Tokens",
                        value = "${visionState.detectedTokenCount} (${visionState.nearestTokenType})",
                        accent = CyanDrift,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Quest OCR: ${visionState.questTextDetected}",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (visionState.questCompleteDetected) EmeraldSafe else CreamSecondary
                )

                Text(
                    text = "Vision health: ${visionState.visionHealthLabel()} • Last frame: ${visionState.frameAgeMs()?.let { "${it.coerceAtLeast(0L)}ms ago" } ?: "not received"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = when (visionState.visionHealthLabel()) {
                        "HEALTHY" -> EmeraldSafe
                        "STALE FRAME", "CLOCK MISMATCH" -> CoralAlert
                        else -> CreamSecondary
                    }
                )

                if (visionState.projectionActive) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPillBadge(
                            text = if (visionState.nightDetected) "NIGHT SKY" else "DAY SKY",
                            accentColor = if (visionState.nightDetected) VioletScript else HoneyGold
                        )
                        StatusPillBadge(
                            text = "HEAT ${visionState.hottestPlayQuadrant}",
                            accentColor = CyanDrift
                        )
                        if (visionState.backpackOcrFractionText.isNotBlank()) {
                            StatusPillBadge(
                                text = visionState.backpackOcrFractionText,
                                accentColor = HoneyGlow
                            )
                        }
                        if (visionState.activeBoostDetected && visionState.activeBoostLabel.isNotBlank()) {
                            StatusPillBadge(
                                text = visionState.activeBoostLabel,
                                accentColor = EmeraldSafe
                            )
                        }
                        if (visionState.screenFrozenSeconds >= 10) {
                            StatusPillBadge(
                                text = "STILL ${visionState.screenFrozenSeconds}s",
                                accentColor = if (visionState.screenFrozenDetected) CoralAlert else HoneyGold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                BronzeAccentButton(
                    onClick = onToggleVisionProjection,
                    accentColor = if (visionState.projectionActive) CoralAlert else HoneyGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calibration_toggle_vision_button")
                ) {
                    Icon(
                        imageVector = if (visionState.projectionActive) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle screen vision projection",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (visionState.projectionActive) "Stop Screen Vision" else "Enable Screen Vision OCR"
                    )
                }

                Spacer(Modifier.height(8.dp))

                BronzeOutlinedButton(
                    onClick = onToggleLiveOverlay,
                    contentColor = if (liveOverlayActive) CyanDrift else CreamPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calibration_live_overlay_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Toggle live calibration HUD overlay over Roblox",
                        tint = if (liveOverlayActive) CyanDrift else HoneyGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (liveOverlayActive) "Hide Live HUD Overlay Over Roblox" else "Show Live HUD Overlay Over Roblox"
                    )
                }
            }
        }

        // 2. Device Presets
        item {
            BronzePanelCard {
                Text(
                    text = "DEVICE SCREEN PRESETS",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AUTOMATIC UI CENTERING", color = CreamPrimary, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Automatically select the best screen-layout preset when a new display size is detected. It won't move controls or tap the game.",
                            color = CreamSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = automaticUiCentering,
                        onCheckedChange = { enabled ->
                            automaticUiCentering = enabled
                            calibrationPreferences.edit().putBoolean("automatic_ui_centering", enabled).apply()
                            if (enabled && visionState.projectionActive &&
                                visionState.screenWidthPx > 0 && visionState.screenHeightPx > 0) {
                                onAutoCalibrate()
                                calibrationPreferences.edit()
                                    .putString("last_auto_centered_size", "${visionState.screenWidthPx}x${visionState.screenHeightPx}")
                                    .apply()
                            }
                        },
                        modifier = Modifier.testTag("automatic_ui_centering_switch")
                    )
                }
                BronzeAccentButton(
                    onClick = onAutoCalibrate,
                    accentColor = HoneyGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calibration_auto_detect_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Automatically detect screen layout",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Auto Detect Screen Layout")
                }
                if (visionState.screenWidthPx > 0 && visionState.screenHeightPx > 0) {
                    Text(
                        text = "Live capture: ${visionState.screenWidthPx} × ${visionState.screenHeightPx}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CreamSecondary
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    CalibrationPreset.entries.forEach { preset ->
                        BronzeChipButton(
                            label = preset.label,
                            selected = calibration.preset == preset,
                            onClick = { onApplyPreset(preset) },
                            testTag = "preset_${preset.name.lowercase()}"
                        )
                    }
                }
            }
        }

        // 3. Interactive Coordinate Mapper
        item {
            BronzePanelCard(highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Coordinate mapper",
                        tint = CyanDrift
                    )
                    Text(
                        text = "Interactive Viewport Coordinate Mapper",
                        style = MaterialTheme.typography.titleMedium,
                        color = HoneyGlow
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Select a target below, then tap anywhere on the Roblox game viewport preview to reposition it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamSecondary
                )
                Spacer(Modifier.height(10.dp))

                // Category switch: Touch Controls vs OCR & Vision Boxes
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BronzeChipButton(
                        label = "Touch Controls",
                        selected = !showRegionTargets,
                        onClick = {
                            showRegionTargets = false
                            if (selectedTarget.isRegion) {
                                selectedTarget = CalibrationTarget.JOYSTICK
                            }
                        },
                        testTag = "cal_group_touch",
                        modifier = Modifier.weight(1f)
                    )
                    BronzeChipButton(
                        label = "OCR & Vision Boxes",
                        selected = showRegionTargets,
                        onClick = {
                            showRegionTargets = true
                            if (!selectedTarget.isRegion) {
                                selectedTarget = CalibrationTarget.BACKPACK_BAR
                            }
                        },
                        testTag = "cal_group_ocr",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Filtered target selector chips
                val visibleTargets = CalibrationTarget.entries.filter { it.isRegion == showRegionTargets }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    visibleTargets.forEach { target ->
                        BronzeChipButton(
                            label = target.label,
                            selected = selectedTarget == target,
                            onClick = { selectedTarget = target },
                            testTag = "cal_target_${target.name.lowercase()}"
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Simulated Roblox viewport canvas (16:9 landscape aspect or portrait aspect matching preset)
                val aspect = if (calibration.preset == CalibrationPreset.PORTRAIT_MOBILE) 0.72f else 1.78f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(16.dp))
                        .background(EspressoDeepest)
                        .border(1.5.dp, BronzeOutlineBrush, RoundedCornerShape(16.dp))
                        .pointerInput(selectedTarget, calibration) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.toFloat()).coerceIn(0.03f, 0.97f)
                                val ny = (offset.y / size.height.toFloat()).coerceIn(0.03f, 0.97f)
                                onUpdateCalibration(applyTapToTarget(calibration, selectedTarget, nx, ny))
                            }
                        }
                        .testTag("calibration_viewport_canvas")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Grid
                        listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                            drawLine(
                                color = BronzeDark.copy(alpha = 0.35f),
                                start = Offset(w * f, 0f),
                                end = Offset(w * f, h),
                                strokeWidth = 1f
                            )
                            drawLine(
                                color = BronzeDark.copy(alpha = 0.35f),
                                start = Offset(0f, h * f),
                                end = Offset(w, h * f),
                                strokeWidth = 1f
                            )
                        }

                        // OCR / Vision Regions
                        fun drawRegionBox(region: ScreenRegion, color: androidx.compose.ui.graphics.Color, active: Boolean) {
                            drawRect(
                                color = color.copy(alpha = if (active) 0.25f else 0.10f),
                                topLeft = Offset(region.x * w, region.y * h),
                                size = Size(region.width * w, region.height * h)
                            )
                            drawRect(
                                color = color,
                                topLeft = Offset(region.x * w, region.y * h),
                                size = Size(region.width * w, region.height * h),
                                style = Stroke(width = if (active) 4f else 2f)
                            )
                        }

                        drawRegionBox(calibration.playAreaRegion, CyanDrift, selectedTarget == CalibrationTarget.PLAY_AREA)
                        drawRegionBox(calibration.backpackBarRegion, HoneyGold, selectedTarget == CalibrationTarget.BACKPACK_BAR)
                        drawRegionBox(calibration.honeyCounterRegion, EmeraldSafe, selectedTarget == CalibrationTarget.HONEY_OCR)
                        drawRegionBox(calibration.questTrackerRegion, VioletScript, selectedTarget == CalibrationTarget.QUEST_OCR)
                        drawRegionBox(calibration.promptButtonRegion, HoneyGlow, selectedTarget == CalibrationTarget.PROMPT_OCR)
                        drawRegionBox(calibration.reconnectDialogRegion, CoralAlert, selectedTarget == CalibrationTarget.RECONNECT_OCR)

                        // Joystick Ring
                        val jx = calibration.joystickCenter.x * w
                        val jy = calibration.joystickCenter.y * h
                        val jr = size.minDimension * calibration.joystickRadiusFraction
                        drawCircle(
                            color = CyanDrift.copy(alpha = if (selectedTarget == CalibrationTarget.JOYSTICK) 0.28f else 0.12f),
                            radius = jr,
                            center = Offset(jx, jy)
                        )
                        drawCircle(
                            color = CyanDrift,
                            radius = jr,
                            center = Offset(jx, jy),
                            style = Stroke(width = if (selectedTarget == CalibrationTarget.JOYSTICK) 4f else 2f)
                        )

                        // Touch Control Points
                        fun drawPoint(pt: ScreenPoint, color: androidx.compose.ui.graphics.Color, active: Boolean) {
                            val center = Offset(pt.x * w, pt.y * h)
                            if (active) {
                                drawCircle(color = color.copy(alpha = 0.32f), radius = 16.dp.toPx(), center = center)
                            }
                            drawCircle(color = color, radius = 7.dp.toPx(), center = center)
                        }

                        // Hotbar Slots 1-7 rail
                        drawLine(
                            color = BronzeBright.copy(alpha = 0.55f),
                            start = Offset(calibration.hotbarStart.x * w, calibration.hotbarStart.y * h),
                            end = Offset(calibration.hotbarEnd.x * w, calibration.hotbarEnd.y * h),
                            strokeWidth = 3f
                        )
                        for (slot in 2..6) {
                            val slotPt = calibration.hotbarSlotPoint(slot)
                            drawCircle(
                                color = BronzeBright.copy(alpha = 0.65f),
                                radius = 4.dp.toPx(),
                                center = Offset(slotPt.x * w, slotPt.y * h)
                            )
                        }

                        drawPoint(calibration.digButton, HoneyGlow, selectedTarget == CalibrationTarget.DIG)
                        drawPoint(calibration.jumpButton, EmeraldSafe, selectedTarget == CalibrationTarget.JUMP)
                        drawPoint(calibration.sprinklerButton, CyanDrift, selectedTarget == CalibrationTarget.SPRINKLER)
                        drawPoint(calibration.hotbarStart, BronzeBright, selectedTarget == CalibrationTarget.HOTBAR_START)
                        drawPoint(calibration.hotbarEnd, BronzeBright, selectedTarget == CalibrationTarget.HOTBAR_END)
                        drawPoint(calibration.convertButton, HoneyGold, selectedTarget == CalibrationTarget.CONVERT)
                        drawPoint(calibration.menuButton, CreamSecondary, selectedTarget == CalibrationTarget.MENU)
                        drawPoint(calibration.resetConfirmButton, CoralAlert, selectedTarget == CalibrationTarget.RESET_CONFIRM)
                        drawPoint(calibration.reconnectButton, EmeraldSafe, selectedTarget == CalibrationTarget.RECONNECT)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Readout + Test Touch button
                val readout = describeTarget(calibration, selectedTarget)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Selected [${selectedTarget.label}]: $readout",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanDrift,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    BronzeOutlinedButton(
                        onClick = { onTestTarget(selectedTarget) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("calibration_test_touch_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = "Test accessibility touch at target",
                            tint = HoneyGlow,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Test Touch", style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (selectedTarget == CalibrationTarget.JOYSTICK) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Joystick Throw Radius: ${(calibration.joystickRadiusFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamSecondary
                    )
                    Slider(
                        value = calibration.joystickRadiusFraction,
                        onValueChange = { nextR ->
                            onUpdateCalibration(calibration.copy(joystickRadiusFraction = nextR.coerceIn(0.05f, 0.22f)))
                        },
                        valueRange = 0.05f..0.22f,
                        colors = SliderDefaults.colors(
                            thumbColor = HoneyGlow,
                            activeTrackColor = BronzePrimary,
                            inactiveTrackColor = EspressoDeepest
                        )
                    )
                }

                // Micro-Nudge D-Pad (±1% fine-tuning) + Reset Selected Target
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Fine-Tune Position (±1% Nudge)",
                        style = MaterialTheme.typography.labelMedium,
                        color = BronzeBright
                    )
                    BronzeOutlinedButton(
                        onClick = { onUpdateCalibration(resetTargetToPreset(calibration, selectedTarget)) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("calibration_reset_target_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset selected target to preset default",
                            tint = HoneyGlow,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Reset Target", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BronzeOutlinedButton(
                        onClick = { onUpdateCalibration(nudgeTarget(calibration, selectedTarget, -0.01f, 0f)) },
                        contentPadding = PaddingValues(vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calibration_nudge_left")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Nudge left", tint = CyanDrift)
                    }
                    BronzeOutlinedButton(
                        onClick = { onUpdateCalibration(nudgeTarget(calibration, selectedTarget, 0f, -0.01f)) },
                        contentPadding = PaddingValues(vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calibration_nudge_up")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Nudge up", tint = CyanDrift)
                    }
                    BronzeOutlinedButton(
                        onClick = { onUpdateCalibration(nudgeTarget(calibration, selectedTarget, 0f, 0.01f)) },
                        contentPadding = PaddingValues(vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calibration_nudge_down")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Nudge down", tint = CyanDrift)
                    }
                    BronzeOutlinedButton(
                        onClick = { onUpdateCalibration(nudgeTarget(calibration, selectedTarget, 0.01f, 0f)) },
                        contentPadding = PaddingValues(vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calibration_nudge_right")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Nudge right", tint = CyanDrift)
                    }
                }

                // OCR Box Width & Height Sliders when a region target is selected
                if (selectedTarget.isRegion) {
                    val activeRegion = when (selectedTarget) {
                        CalibrationTarget.BACKPACK_BAR -> calibration.backpackBarRegion
                        CalibrationTarget.HONEY_OCR -> calibration.honeyCounterRegion
                        CalibrationTarget.QUEST_OCR -> calibration.questTrackerRegion
                        CalibrationTarget.PROMPT_OCR -> calibration.promptButtonRegion
                        CalibrationTarget.RECONNECT_OCR -> calibration.reconnectDialogRegion
                        else -> calibration.playAreaRegion
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Box Width: ${(activeRegion.width * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamSecondary
                    )
                    Slider(
                        value = activeRegion.width,
                        onValueChange = { nextW ->
                            onUpdateCalibration(updateRegionSize(calibration, selectedTarget, nextW, activeRegion.height))
                        },
                        valueRange = 0.08f..0.85f,
                        colors = SliderDefaults.colors(
                            thumbColor = HoneyGlow,
                            activeTrackColor = BronzePrimary,
                            inactiveTrackColor = EspressoDeepest
                        )
                    )
                    Text(
                        text = "Box Height: ${(activeRegion.height * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamSecondary
                    )
                    Slider(
                        value = activeRegion.height,
                        onValueChange = { nextH ->
                            onUpdateCalibration(updateRegionSize(calibration, selectedTarget, activeRegion.width, nextH))
                        },
                        valueRange = 0.03f..0.60f,
                        colors = SliderDefaults.colors(
                            thumbColor = HoneyGlow,
                            activeTrackColor = BronzePrimary,
                            inactiveTrackColor = EspressoDeepest
                        )
                    )
                }
            }
        }

        // 4. Live Path Recorder (Walk Once Over Roblox)
        item {
            val allRecordTargets = remember {
                MacroCatalog.fields + MacroCatalog.questGivers
            }
            val savedSteps = customRoutes[selectedRecordTarget]
            BronzePanelCard(highlighted = !savedSteps.isNullOrEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Path Recorder (Walk Once)",
                            style = MaterialTheme.typography.titleMedium,
                            color = HoneyGlow
                        )
                        Text(
                            text = "Records real joystick legs over Roblox & overrides built-in routes (${customRoutes.size} saved)",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamSecondary
                        )
                    }
                    StatusPillBadge(
                        text = if (savedSteps != null) "${savedSteps.size} LEGS" else "DEFAULT",
                        accentColor = if (savedSteps != null) EmeraldSafe else CreamMuted
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    allRecordTargets.forEach { target ->
                        val hasCustom = !customRoutes[target].isNullOrEmpty()
                        BronzeChipButton(
                            label = if (hasCustom) "★ $target" else target,
                            selected = selectedRecordTarget == target,
                            onClick = { selectedRecordTarget = target },
                            testTag = "recorder_target_${target.lowercase().replace(" ", "_")}"
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BronzeAccentButton(
                        onClick = { onStartPathRecording(selectedRecordTarget) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calibration_record_path_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Launch path recorder overlay over Roblox",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Record Over Roblox")
                    }
                    if (!savedSteps.isNullOrEmpty()) {
                        BronzeOutlinedButton(
                            onClick = { onClearCustomRoute(selectedRecordTarget) },
                            contentColor = CoralAlert,
                            modifier = Modifier.testTag("calibration_clear_route_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Clear recorded custom route",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
            }
        }
    }
}

private fun nudgeTarget(
    cal: DeviceCalibration,
    target: CalibrationTarget,
    dx: Float,
    dy: Float
): DeviceCalibration {
    fun moveRegion(r: ScreenRegion) = r.copy(
        x = (r.x + dx).coerceIn(0f, (1f - r.width).coerceAtLeast(0.02f)),
        y = (r.y + dy).coerceIn(0f, (1f - r.height).coerceAtLeast(0.02f))
    )
    return when (target) {
        CalibrationTarget.JOYSTICK -> cal.copy(joystickCenter = ScreenPoint(cal.joystickCenter.x + dx, cal.joystickCenter.y + dy).clamped())
        CalibrationTarget.DIG -> cal.copy(digButton = ScreenPoint(cal.digButton.x + dx, cal.digButton.y + dy).clamped())
        CalibrationTarget.JUMP -> cal.copy(jumpButton = ScreenPoint(cal.jumpButton.x + dx, cal.jumpButton.y + dy).clamped())
        CalibrationTarget.SPRINKLER -> cal.copy(sprinklerButton = ScreenPoint(cal.sprinklerButton.x + dx, cal.sprinklerButton.y + dy).clamped())
        CalibrationTarget.HOTBAR_START -> cal.copy(hotbarStart = ScreenPoint(cal.hotbarStart.x + dx, cal.hotbarStart.y + dy).clamped())
        CalibrationTarget.HOTBAR_END -> cal.copy(hotbarEnd = ScreenPoint(cal.hotbarEnd.x + dx, cal.hotbarEnd.y + dy).clamped())
        CalibrationTarget.CONVERT -> cal.copy(convertButton = ScreenPoint(cal.convertButton.x + dx, cal.convertButton.y + dy).clamped())
        CalibrationTarget.MENU -> cal.copy(menuButton = ScreenPoint(cal.menuButton.x + dx, cal.menuButton.y + dy).clamped())
        CalibrationTarget.RESET_CONFIRM -> cal.copy(resetConfirmButton = ScreenPoint(cal.resetConfirmButton.x + dx, cal.resetConfirmButton.y + dy).clamped())
        CalibrationTarget.RECONNECT -> cal.copy(reconnectButton = ScreenPoint(cal.reconnectButton.x + dx, cal.reconnectButton.y + dy).clamped())
        CalibrationTarget.BACKPACK_BAR -> cal.copy(backpackBarRegion = moveRegion(cal.backpackBarRegion))
        CalibrationTarget.HONEY_OCR -> cal.copy(honeyCounterRegion = moveRegion(cal.honeyCounterRegion))
        CalibrationTarget.QUEST_OCR -> cal.copy(questTrackerRegion = moveRegion(cal.questTrackerRegion))
        CalibrationTarget.PROMPT_OCR -> cal.copy(promptButtonRegion = moveRegion(cal.promptButtonRegion))
        CalibrationTarget.RECONNECT_OCR -> cal.copy(reconnectDialogRegion = moveRegion(cal.reconnectDialogRegion))
        CalibrationTarget.PLAY_AREA -> cal.copy(playAreaRegion = moveRegion(cal.playAreaRegion))
    }
}

private fun updateRegionSize(
    cal: DeviceCalibration,
    target: CalibrationTarget,
    newW: Float,
    newH: Float
): DeviceCalibration {
    fun resize(r: ScreenRegion): ScreenRegion {
        val w = newW.coerceIn(0.08f, 0.85f)
        val h = newH.coerceIn(0.03f, 0.60f)
        return r.copy(
            x = r.x.coerceIn(0f, (1f - w).coerceAtLeast(0.01f)),
            y = r.y.coerceIn(0f, (1f - h).coerceAtLeast(0.01f)),
            width = w,
            height = h
        )
    }
    return when (target) {
        CalibrationTarget.BACKPACK_BAR -> cal.copy(backpackBarRegion = resize(cal.backpackBarRegion))
        CalibrationTarget.HONEY_OCR -> cal.copy(honeyCounterRegion = resize(cal.honeyCounterRegion))
        CalibrationTarget.QUEST_OCR -> cal.copy(questTrackerRegion = resize(cal.questTrackerRegion))
        CalibrationTarget.PROMPT_OCR -> cal.copy(promptButtonRegion = resize(cal.promptButtonRegion))
        CalibrationTarget.RECONNECT_OCR -> cal.copy(reconnectDialogRegion = resize(cal.reconnectDialogRegion))
        CalibrationTarget.PLAY_AREA -> cal.copy(playAreaRegion = resize(cal.playAreaRegion))
        else -> cal
    }
}

private fun resetTargetToPreset(cal: DeviceCalibration, target: CalibrationTarget): DeviceCalibration {
    val def = DeviceCalibration.forPreset(cal.preset)
    return when (target) {
        CalibrationTarget.JOYSTICK -> cal.copy(joystickCenter = def.joystickCenter, joystickRadiusFraction = def.joystickRadiusFraction)
        CalibrationTarget.DIG -> cal.copy(digButton = def.digButton)
        CalibrationTarget.JUMP -> cal.copy(jumpButton = def.jumpButton)
        CalibrationTarget.SPRINKLER -> cal.copy(sprinklerButton = def.sprinklerButton)
        CalibrationTarget.HOTBAR_START -> cal.copy(hotbarStart = def.hotbarStart)
        CalibrationTarget.HOTBAR_END -> cal.copy(hotbarEnd = def.hotbarEnd)
        CalibrationTarget.CONVERT -> cal.copy(convertButton = def.convertButton)
        CalibrationTarget.MENU -> cal.copy(menuButton = def.menuButton)
        CalibrationTarget.RESET_CONFIRM -> cal.copy(resetConfirmButton = def.resetConfirmButton)
        CalibrationTarget.RECONNECT -> cal.copy(reconnectButton = def.reconnectButton)
        CalibrationTarget.BACKPACK_BAR -> cal.copy(backpackBarRegion = def.backpackBarRegion)
        CalibrationTarget.HONEY_OCR -> cal.copy(honeyCounterRegion = def.honeyCounterRegion)
        CalibrationTarget.QUEST_OCR -> cal.copy(questTrackerRegion = def.questTrackerRegion)
        CalibrationTarget.PROMPT_OCR -> cal.copy(promptButtonRegion = def.promptButtonRegion)
        CalibrationTarget.RECONNECT_OCR -> cal.copy(reconnectDialogRegion = def.reconnectDialogRegion)
        CalibrationTarget.PLAY_AREA -> cal.copy(playAreaRegion = def.playAreaRegion)
    }
}

private fun applyTapToTarget(
    cal: DeviceCalibration,
    target: CalibrationTarget,
    nx: Float,
    ny: Float
): DeviceCalibration {
    val pt = ScreenPoint(nx, ny).clamped()
    fun centerRegion(region: ScreenRegion): ScreenRegion {
        val x = (nx - region.width * 0.5f).coerceIn(0f, (1f - region.width).coerceAtLeast(0.02f))
        val y = (ny - region.height * 0.5f).coerceIn(0f, (1f - region.height).coerceAtLeast(0.02f))
        return region.copy(x = x, y = y)
    }
    return when (target) {
        CalibrationTarget.JOYSTICK -> cal.copy(joystickCenter = pt)
        CalibrationTarget.DIG -> cal.copy(digButton = pt)
        CalibrationTarget.JUMP -> cal.copy(jumpButton = pt)
        CalibrationTarget.SPRINKLER -> cal.copy(sprinklerButton = pt)
        CalibrationTarget.HOTBAR_START -> cal.copy(hotbarStart = pt)
        CalibrationTarget.HOTBAR_END -> cal.copy(hotbarEnd = pt)
        CalibrationTarget.CONVERT -> cal.copy(convertButton = pt)
        CalibrationTarget.MENU -> cal.copy(menuButton = pt)
        CalibrationTarget.RESET_CONFIRM -> cal.copy(resetConfirmButton = pt)
        CalibrationTarget.RECONNECT -> cal.copy(reconnectButton = pt)
        CalibrationTarget.BACKPACK_BAR -> cal.copy(backpackBarRegion = centerRegion(cal.backpackBarRegion))
        CalibrationTarget.HONEY_OCR -> cal.copy(honeyCounterRegion = centerRegion(cal.honeyCounterRegion))
        CalibrationTarget.QUEST_OCR -> cal.copy(questTrackerRegion = centerRegion(cal.questTrackerRegion))
        CalibrationTarget.PROMPT_OCR -> cal.copy(promptButtonRegion = centerRegion(cal.promptButtonRegion))
        CalibrationTarget.RECONNECT_OCR -> cal.copy(reconnectDialogRegion = centerRegion(cal.reconnectDialogRegion))
        CalibrationTarget.PLAY_AREA -> cal.copy(playAreaRegion = centerRegion(cal.playAreaRegion))
    }
}

private fun describeTarget(cal: DeviceCalibration, target: CalibrationTarget): String {
    fun fmtPt(pt: ScreenPoint) = "X=${String.format(Locale.US, "%.2f", pt.x)}, Y=${String.format(Locale.US, "%.2f", pt.y)}"
    fun fmtReg(r: ScreenRegion) = "X=${String.format(Locale.US, "%.2f", r.x)}, Y=${String.format(Locale.US, "%.2f", r.y)} (${(r.width * 100).roundToInt()}%x${(r.height * 100).roundToInt()}%)"
    return when (target) {
        CalibrationTarget.JOYSTICK -> fmtPt(cal.joystickCenter)
        CalibrationTarget.DIG -> fmtPt(cal.digButton)
        CalibrationTarget.JUMP -> fmtPt(cal.jumpButton)
        CalibrationTarget.SPRINKLER -> fmtPt(cal.sprinklerButton)
        CalibrationTarget.HOTBAR_START -> fmtPt(cal.hotbarStart)
        CalibrationTarget.HOTBAR_END -> fmtPt(cal.hotbarEnd)
        CalibrationTarget.CONVERT -> fmtPt(cal.convertButton)
        CalibrationTarget.MENU -> fmtPt(cal.menuButton)
        CalibrationTarget.RESET_CONFIRM -> fmtPt(cal.resetConfirmButton)
        CalibrationTarget.RECONNECT -> fmtPt(cal.reconnectButton)
        CalibrationTarget.BACKPACK_BAR -> fmtReg(cal.backpackBarRegion)
        CalibrationTarget.HONEY_OCR -> fmtReg(cal.honeyCounterRegion)
        CalibrationTarget.QUEST_OCR -> fmtReg(cal.questTrackerRegion)
        CalibrationTarget.PROMPT_OCR -> fmtReg(cal.promptButtonRegion)
        CalibrationTarget.RECONNECT_OCR -> fmtReg(cal.reconnectDialogRegion)
        CalibrationTarget.PLAY_AREA -> fmtReg(cal.playAreaRegion)
    }
}
