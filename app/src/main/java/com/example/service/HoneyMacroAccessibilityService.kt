package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import com.example.engine.BssPathEngine
import com.example.engine.MacroEngine
import com.example.engine.PathStep
import com.example.model.CalibrationTarget
import com.example.model.DeviceCalibration
import com.example.model.MacroStatus
import com.example.model.ScreenPoint
import com.example.model.ScreenRegion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class HoneyMacroAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var overlayCollectorJob: Job? = null
    private var windowManager: WindowManager? = null
    private var overlayRoot: LinearLayout? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var statusText: TextView? = null
    private var bagText: TextView? = null
    private var pauseBtn: Button? = null
    private var settingsDrawer: LinearLayout? = null
    private var isExpanded = false
    private var calibrationGuideOverlayView: View? = null

    private var recorderOverlayRoot: LinearLayout? = null
    private var recorderTitleView: TextView? = null
    private var recorderHoldJob: Job? = null
    private val recordedLegs = mutableListOf<PathStep>()
    private var recordingTargetName: String = ""
    private var recordingCallback: ((String, List<PathStep>, Boolean) -> Unit)? = null

    @Volatile
    private var calibration: DeviceCalibration = DeviceCalibration()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        MacroEngine.syncAccessibilityStatus(true)
        observeEngineForOverlay()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Window change monitoring for anti-reconnect
    }

    override fun onInterrupt() {
        MacroEngine.syncAccessibilityStatus(false)
        removeFloatingOverlay()
        removeCalibrationGuidesOverlay()
        stopPathRecorderOverlay(save = false)
    }

    override fun onDestroy() {
        super.onDestroy()
        removeFloatingOverlay()
        removeCalibrationGuidesOverlay()
        stopPathRecorderOverlay(save = false)
        overlayCollectorJob?.cancel()
        serviceScope.cancel()
        if (instance === this) {
            instance = null
        }
        MacroEngine.syncAccessibilityStatus(false)
    }

    fun updateCalibration(newCalibration: DeviceCalibration) {
        calibration = newCalibration
        calibrationGuideOverlayView?.postInvalidate()
    }

    private fun observeEngineForOverlay() {
        overlayCollectorJob?.cancel()
        overlayCollectorJob = serviceScope.launch {
            MacroEngine.state.collect { state ->
                statusText?.text = if (state.status == MacroStatus.PAUSED) "PAUSED" else state.status.label.uppercase()
                val shortField = state.activeField.substringBefore(" ").uppercase()
                val rateStr = MacroEngine.formatCompactNumber(state.honeyPerHour)
                bagText?.text = "BAG ${state.bagFillPercent}% • $rateStr/h • $shortField"
                pauseBtn?.text = if (state.status == MacroStatus.PAUSED) "RESUME" else "PAUSE"
            }
        }
    }

    fun showFloatingTab(cornerGravity: Int = Gravity.TOP or Gravity.END) {
        serviceScope.launch {
            if (overlayRoot != null) {
                overlayParams?.let { params ->
                    params.gravity = cornerGravity
                    try {
                        windowManager?.updateViewLayout(overlayRoot, params)
                    } catch (_: Exception) {
                    }
                }
                return@launch
            }
            val wm = windowManager ?: return@launch
            val bronzeStroke = Color.parseColor("#CD7F32")
            val darkSurface = Color.parseColor("#EE1A140E")
            val honeyText = Color.parseColor("#FFE4B857")
            val mutedText = Color.parseColor("#FFD9C3A3")
            val cyanText = Color.parseColor("#FF6AD6E6")

            val container = LinearLayout(this@HoneyMacroAccessibilityService).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 18, 24, 18)
                background = GradientDrawable().apply {
                    setColor(darkSurface)
                    cornerRadius = 36f
                    setStroke(4, bronzeStroke)
                }
            }

            val topRow = LinearLayout(this@HoneyMacroAccessibilityService).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val infoCol = LinearLayout(this@HoneyMacroAccessibilityService).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 0, 14, 0)
            }

            val label = TextView(this@HoneyMacroAccessibilityService).apply {
                text = "HONEY"
                setTextColor(honeyText)
                textSize = 11f
            }
            statusText = label

            val bagLabel = TextView(this@HoneyMacroAccessibilityService).apply {
                val initField = MacroEngine.state.value.activeField.substringBefore(" ").uppercase()
                text = "BAG ${MacroEngine.state.value.bagFillPercent}% • $initField"
                setTextColor(cyanText)
                textSize = 10f
            }
            bagText = bagLabel

            infoCol.addView(label)
            infoCol.addView(bagLabel)

            // Drag handle on status/field info column so user can move the pill anywhere over Roblox
            var dragStartX = 0
            var dragStartY = 0
            var touchStartX = 0f
            var touchStartY = 0f
            infoCol.setOnTouchListener { _, event ->
                val params = overlayParams ?: return@setOnTouchListener false
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        dragStartX = params.x
                        dragStartY = params.y
                        touchStartX = event.rawX
                        touchStartY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchStartX).toInt()
                        val dy = (event.rawY - touchStartY).toInt()
                        val isEnd = (params.gravity and Gravity.END) == Gravity.END
                        val isBottom = (params.gravity and Gravity.BOTTOM) == Gravity.BOTTOM
                        params.x = (if (isEnd) dragStartX - dx else dragStartX + dx).coerceAtLeast(0)
                        params.y = (if (isBottom) dragStartY - dy else dragStartY + dy).coerceAtLeast(0)
                        try {
                            windowManager?.updateViewLayout(overlayRoot, params)
                        } catch (_: Exception) {
                        }
                        true
                    }
                    else -> false
                }
            }

            val toggleBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = if (MacroEngine.state.value.status == MacroStatus.PAUSED) "RESUME" else "PAUSE"
                setTextColor(honeyText)
                textSize = 11f
                setPadding(20, 8, 20, 8)
                minimumHeight = 0
                minimumWidth = 0
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#33CD7F32"))
                    cornerRadius = 24f
                    setStroke(3, bronzeStroke)
                }
                setOnClickListener {
                    MacroEngine.togglePauseResume(this@HoneyMacroAccessibilityService)
                }
            }
            pauseBtn = toggleBtn

            val gearBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = "CFG"
                setTextColor(mutedText)
                textSize = 11f
                setPadding(18, 8, 18, 8)
                minimumHeight = 0
                minimumWidth = 0
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#22CD7F32"))
                    cornerRadius = 24f
                    setStroke(3, bronzeStroke)
                }
                setOnClickListener {
                    isExpanded = !isExpanded
                    settingsDrawer?.visibility = if (isExpanded) View.VISIBLE else View.GONE
                }
            }

            val closeBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = "✕"
                setTextColor(Color.parseColor("#FFFFB4A2"))
                textSize = 11f
                setPadding(12, 6, 12, 6)
                minimumHeight = 0
                minimumWidth = 0
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#18B0422E"))
                    cornerRadius = 24f
                    setStroke(2, Color.parseColor("#44B0422E"))
                }
                setOnClickListener {
                    removeFloatingOverlay()
                }
            }

            topRow.addView(infoCol)
            topRow.addView(toggleBtn)
            topRow.addView(gearBtn)
            topRow.addView(closeBtn)
            container.addView(topRow)

            val drawer = LinearLayout(this@HoneyMacroAccessibilityService).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
                setPadding(0, 14, 0, 0)
            }

            fun makeDrawerBtn(title: String, textColor: Int, bgHex: String, onClick: () -> Unit): Button {
                return Button(this@HoneyMacroAccessibilityService).apply {
                    text = title
                    setTextColor(textColor)
                    textSize = 11f
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor(bgHex))
                        cornerRadius = 20f
                        setStroke(2, bronzeStroke)
                    }
                    setOnClickListener { onClick() }
                }
            }

            drawer.addView(makeDrawerBtn("Convert at Hive", honeyText, "#22CD7F32") {
                MacroEngine.triggerManualConvert(this@HoneyMacroAccessibilityService)
            })
            drawer.addView(makeDrawerBtn("4x Mega Boost", honeyText, "#22CD7F32") {
                MacroEngine.triggerMegaBoostRotation()
            })
            drawer.addView(makeDrawerBtn("Cycle Field", cyanText, "#18CD7F32") {
                MacroEngine.cycleActiveField()
            })
            drawer.addView(makeDrawerBtn("Reset Field Drift", mutedText, "#18CD7F32") {
                MacroEngine.triggerManualDriftReset()
            })
            drawer.addView(makeDrawerBtn("Stop Macro", Color.parseColor("#FFFFB4A2"), "#26B0422E") {
                MacroEngine.stop(this@HoneyMacroAccessibilityService)
                removeFloatingOverlay()
            })
            drawer.addView(makeDrawerBtn("Open Honey Macro", honeyText, "#24CD7F32") {
                val intent = Intent(this@HoneyMacroAccessibilityService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(intent)
            })

            container.addView(drawer)
            settingsDrawer = drawer

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = cornerGravity
                x = 24
                y = 96
            }

            try {
                wm.addView(container, params)
                overlayRoot = container
                overlayParams = params
                _overlayShowingFlow.value = true
            } catch (_: Exception) {
                // Ignore if window manager rejects overlay in headless environment
            }
        }
    }

    fun isFloatingOverlayShowing(): Boolean = overlayRoot != null

    fun removeFloatingOverlay() {
        val root = overlayRoot
        if (root != null) {
            try {
                windowManager?.removeView(root)
            } catch (_: Exception) {
            }
        }
        overlayRoot = null
        overlayParams = null
        statusText = null
        bagText = null
        pauseBtn = null
        settingsDrawer = null
        _overlayShowingFlow.value = false
    }

    fun tapCalibratedPoint(point: ScreenPoint, jitterPx: Float = 12f) {
        val dm = resources.displayMetrics
        val baseX = point.x * dm.widthPixels.toFloat()
        val baseY = point.y * dm.heightPixels.toFloat()
        dispatchJitteredTap(baseX, baseY, jitterPx)
    }

    fun dispatchJitteredTap(baseX: Float, baseY: Float, jitterPx: Float = 14f) {
        val jitterX = baseX + (Random.nextFloat() - 0.5f) * jitterPx
        val jitterY = baseY + (Random.nextFloat() - 0.5f) * jitterPx
        val path = Path().apply {
            moveTo(jitterX.coerceAtLeast(10f), jitterY.coerceAtLeast(10f))
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, Random.nextLong(45L, 95L))
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    /**
     * Holds and drags the Roblox virtual thumbstick along [angleDeg] for [durationMs].
     * Uses multi-stroke GestureDescription so simultaneous Dig and Jump taps do NOT cancel the walk gesture.
     */
    fun holdJoystickWalk(
        angleDeg: Float,
        durationMs: Long,
        useBezier: Boolean,
        includeDigTap: Boolean = false,
        includeJump: Boolean = false
    ) {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()
        val cal = calibration
        val cx = cal.joystickCenter.x * w
        val cy = cal.joystickCenter.y * h
        val radius = (minOf(w, h) * cal.joystickRadiusFraction).coerceIn(48f, 220f)
        val rad = Math.toRadians(angleDeg.toDouble())
        val targetX = (cx + cos(rad).toFloat() * radius).coerceIn(16f, w - 16f)
        val targetY = (cy + sin(rad).toFloat() * radius).coerceIn(16f, h - 16f)

        val path = Path().apply {
            moveTo(cx, cy)
            if (useBezier) {
                val midX = (cx + targetX) * 0.5f + (Random.nextFloat() - 0.5f) * 18f
                val midY = (cy + targetY) * 0.5f + (Random.nextFloat() - 0.5f) * 18f
                quadTo(midX, midY, targetX, targetY)
            } else {
                lineTo(targetX, targetY)
            }
            // Hold slightly near rim so Roblox maintains constant walk velocity
            lineTo((targetX + 2f).coerceIn(16f, w - 16f), (targetY + 2f).coerceIn(16f, h - 16f))
        }
        val clampedDuration = durationMs.coerceIn(180L, 3200L)
        val builder = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, clampedDuration))

        if (includeDigTap) {
            val digX = (cal.digButton.x * w + (Random.nextFloat() - 0.5f) * 10f).coerceIn(10f, w - 10f)
            val digY = (cal.digButton.y * h + (Random.nextFloat() - 0.5f) * 10f).coerceIn(10f, h - 10f)
            val digPath = Path().apply { moveTo(digX, digY) }
            builder.addStroke(GestureDescription.StrokeDescription(digPath, 24L, 65L))
        }

        if (includeJump) {
            val jumpX = (cal.jumpButton.x * w + (Random.nextFloat() - 0.5f) * 8f).coerceIn(10f, w - 10f)
            val jumpY = (cal.jumpButton.y * h + (Random.nextFloat() - 0.5f) * 8f).coerceIn(10f, h - 10f)
            val jumpPath = Path().apply { moveTo(jumpX, jumpY) }
            val jumpStart = (clampedDuration * 0.35f).toLong().coerceIn(40L, 450L)
            builder.addStroke(GestureDescription.StrokeDescription(jumpPath, jumpStart, 65L))
        }

        dispatchGesture(builder.build(), null, null)
    }

    fun dispatchDigTap() {
        tapCalibratedPoint(calibration.digButton, jitterPx = 10f)
    }

    fun dispatchJumpTap() {
        tapCalibratedPoint(calibration.jumpButton, jitterPx = 8f)
    }

    fun dispatchSprinklerPlace() {
        tapCalibratedPoint(calibration.sprinklerButton, jitterPx = 8f)
    }

    fun dispatchHotbarSlot(slot: Int) {
        tapCalibratedPoint(calibration.hotbarSlotPoint(slot), jitterPx = 6f)
    }

    fun testCalibrationTarget(target: CalibrationTarget) {
        val cal = calibration
        when (target) {
            CalibrationTarget.JOYSTICK -> holdJoystickWalk(angleDeg = -90f, durationMs = 550L, useBezier = true)
            CalibrationTarget.DIG -> tapCalibratedPoint(cal.digButton, jitterPx = 4f)
            CalibrationTarget.JUMP -> tapCalibratedPoint(cal.jumpButton, jitterPx = 4f)
            CalibrationTarget.SPRINKLER -> tapCalibratedPoint(cal.sprinklerButton, jitterPx = 4f)
            CalibrationTarget.HOTBAR_START -> tapCalibratedPoint(cal.hotbarSlotPoint(1), jitterPx = 4f)
            CalibrationTarget.HOTBAR_END -> tapCalibratedPoint(cal.hotbarSlotPoint(7), jitterPx = 4f)
            CalibrationTarget.CONVERT -> tapCalibratedPoint(cal.convertButton, jitterPx = 4f)
            CalibrationTarget.MENU -> tapCalibratedPoint(cal.menuButton, jitterPx = 4f)
            CalibrationTarget.RESET_CONFIRM -> tapCalibratedPoint(cal.resetConfirmButton, jitterPx = 4f)
            CalibrationTarget.RECONNECT -> tapCalibratedPoint(cal.reconnectButton, jitterPx = 4f)
            CalibrationTarget.BACKPACK_BAR -> {
                val r = cal.backpackBarRegion
                tapCalibratedPoint(ScreenPoint(r.x + r.width * 0.5f, r.y + r.height * 0.5f), jitterPx = 2f)
            }
            CalibrationTarget.HONEY_OCR -> {
                val r = cal.honeyCounterRegion
                tapCalibratedPoint(ScreenPoint(r.x + r.width * 0.5f, r.y + r.height * 0.5f), jitterPx = 2f)
            }
            CalibrationTarget.QUEST_OCR -> {
                val r = cal.questTrackerRegion
                tapCalibratedPoint(ScreenPoint(r.x + r.width * 0.5f, r.y + r.height * 0.5f), jitterPx = 2f)
            }
            CalibrationTarget.PROMPT_OCR -> {
                val r = cal.promptButtonRegion
                tapCalibratedPoint(ScreenPoint(r.x + r.width * 0.5f, r.y + r.height * 0.5f), jitterPx = 2f)
            }
            CalibrationTarget.RECONNECT_OCR -> {
                val r = cal.reconnectDialogRegion
                tapCalibratedPoint(ScreenPoint(r.x + r.width * 0.5f, r.y + r.height * 0.5f), jitterPx = 2f)
            }
            CalibrationTarget.PLAY_AREA -> {
                val r = cal.playAreaRegion
                tapCalibratedPoint(ScreenPoint(r.x + r.width * 0.5f, r.y + r.height * 0.5f), jitterPx = 2f)
            }
        }
    }

    fun dispatchConvertAtHive() {
        tapCalibratedPoint(calibration.convertButton, jitterPx = 8f)
    }

    fun dispatchResetCharacter() {
        serviceScope.launch {
            dispatchResetCharacterAndWait()
        }
    }

    suspend fun dispatchResetCharacterAndWait() {
        val cal = calibration
        tapCalibratedPoint(cal.menuButton, jitterPx = 6f)
        delay(340L)
        tapCalibratedPoint(cal.resetConfirmButton, jitterPx = 8f)
        delay(360L)
    }

    fun steerTowardToken(tokenNormalized: ScreenPoint, useBezier: Boolean, speedScale: Float = 1.0f) {
        val angle = BssPathEngine.angleTowardScreenPoint(tokenNormalized)
        val dur = (Random.nextLong(420L, 680L) * speedScale).toLong().coerceIn(220L, 1200L)
        holdJoystickWalk(angleDeg = angle, durationMs = dur, useBezier = useBezier, includeDigTap = true)
    }

    fun dispatchBezierPattern(
        pattern: String,
        useBezier: Boolean,
        stepIndex: Int = 0,
        speedScale: Float = 1.0f
    ) {
        val steps = BssPathEngine.gatherPatternSteps(pattern)
        val step = steps[stepIndex % steps.size]
        val scaledDur = (step.durationMs * speedScale).toLong().coerceIn(220L, 2400L)
        holdJoystickWalk(angleDeg = step.angleDeg, durationMs = scaledDur, useBezier = useBezier, includeDigTap = true)
    }

    fun dispatchDriftAnchorSweep(speedScale: Float = 1.0f) {
        // Walk northwest toward field corner anchor wall
        val dur = (780L * speedScale).toLong().coerceIn(300L, 1500L)
        holdJoystickWalk(angleDeg = -135f, durationMs = dur, useBezier = true)
    }

    fun dispatchOpticalDriftCorrection(driftX: Float, driftY: Float, useBezier: Boolean = true, speedScale: Float = 1.0f) {
        val counterAngle = Math.toDegrees(kotlin.math.atan2((-driftY).toDouble(), (-driftX).toDouble())).toFloat()
        val mag = kotlin.math.hypot(driftX.toDouble(), driftY.toDouble()).toFloat()
        val dur = ((260f + mag * 38f) * speedScale).toLong().coerceIn(240L, 950L)
        holdJoystickWalk(angleDeg = counterAngle, durationMs = dur, useBezier = useBezier)
    }

    fun dispatchSproutOrbitalStep(stepIndex: Int, speedScale: Float = 1.0f) {
        val steps = BssPathEngine.sproutOrbitalSweepSteps()
        val step = steps[stepIndex % steps.size]
        val dur = (step.durationMs * speedScale).toLong().coerceIn(220L, 1200L)
        holdJoystickWalk(angleDeg = step.angleDeg, durationMs = dur, useBezier = true, includeDigTap = true)
    }

    fun dispatchSnailMicroNudge(stepIndex: Int) {
        val steps = BssPathEngine.snailMicroNudgeSteps()
        val step = steps[stepIndex % steps.size]
        holdJoystickWalk(
            angleDeg = step.angleDeg,
            durationMs = step.durationMs,
            useBezier = true,
            includeDigTap = true,
            includeJump = step.jump
        )
    }

    fun dispatchAntChallengeStrafe(stepIndex: Int) {
        val steps = BssPathEngine.antChallengeStrafeSteps()
        val step = steps[stepIndex % steps.size]
        holdJoystickWalk(
            angleDeg = step.angleDeg,
            durationMs = step.durationMs,
            useBezier = true,
            includeDigTap = true,
            includeJump = step.jump
        )
    }

    /**
     * Multi-finger pinch inward in center-right play area to zoom camera out on mobile Roblox.
     */
    fun dispatchCameraZoomOut(pinchCount: Int = 2) {
        val count = pinchCount.coerceIn(0, 4)
        if (count == 0) return
        serviceScope.launch {
            val dm = resources.displayMetrics
            val cx = dm.widthPixels * 0.56f
            val cy = dm.heightPixels * 0.44f
            val spread = minOf(dm.widthPixels, dm.heightPixels) * 0.20f
            repeat(count) {
                val path1 = Path().apply {
                    moveTo((cx - spread).coerceAtLeast(20f), (cy - spread * 0.5f).coerceAtLeast(20f))
                    lineTo(cx - 24f, cy - 12f)
                }
                val path2 = Path().apply {
                    moveTo((cx + spread).coerceAtMost(dm.widthPixels - 20f), (cy + spread * 0.5f).coerceAtMost(dm.heightPixels - 20f))
                    lineTo(cx + 24f, cy + 12f)
                }
                val gesture = GestureDescription.Builder()
                    .addStroke(GestureDescription.StrokeDescription(path1, 0L, 240L))
                    .addStroke(GestureDescription.StrokeDescription(path2, 0L, 240L))
                    .build()
                dispatchGesture(gesture, null, null)
                delay(290L)
            }
        }
    }

    /**
     * Gentle downward camera drag in upper-right viewport to establish elevated top-down field angle.
     */
    fun dispatchCameraPitchAlign() {
        val dm = resources.displayMetrics
        val startX = dm.widthPixels * 0.65f
        val startY = dm.heightPixels * 0.24f
        val endY = (startY + dm.heightPixels * 0.14f).coerceAtMost(dm.heightPixels * 0.65f)
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(startX + 4f, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 260L)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    fun dispatchMemoryMatchGridSweep() {
        serviceScope.launch {
            val cols = listOf(0.32f, 0.41f, 0.50f, 0.59f, 0.68f)
            val rows = listOf(0.38f, 0.56f)
            for (r in rows) {
                for (c in cols) {
                    tapCalibratedPoint(ScreenPoint(c, r), jitterPx = 6f)
                    delay(360L)
                }
            }
        }
    }

    fun dispatchReconnectTap() {
        tapCalibratedPoint(calibration.reconnectButton, jitterPx = 10f)
    }

    fun dispatchConfirmCenterTap() {
        val play = calibration.playAreaRegion
        val center = ScreenPoint(
            x = (play.x + play.width * 0.5f).coerceIn(0.15f, 0.85f),
            y = (play.y + play.height * 0.5f).coerceIn(0.15f, 0.85f)
        )
        tapCalibratedPoint(center, jitterPx = 8f)
    }

    fun isCalibrationOverlayActive(): Boolean = calibrationGuideOverlayView != null

    fun toggleLiveCalibrationOverlay(): Boolean {
        return if (calibrationGuideOverlayView != null) {
            removeCalibrationGuidesOverlay()
            false
        } else {
            showCalibrationGuidesOverlay()
            true
        }
    }

    fun showCalibrationGuidesOverlay() {
        serviceScope.launch {
            val wm = windowManager ?: return@launch
            if (calibrationGuideOverlayView != null) {
                calibrationGuideOverlayView?.invalidate()
                return@launch
            }
            val guideView = object : View(this@HoneyMacroAccessibilityService) {
                private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                }
                private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                }
                private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 26f
                    isFakeBoldText = true
                    color = Color.WHITE
                }
                private val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.parseColor("#B814100C")
                }

                override fun onDraw(canvas: Canvas) {
                    super.onDraw(canvas)
                    val w = width.toFloat()
                    val h = height.toFloat()
                    if (w <= 0f || h <= 0f) return
                    val cal = calibration

                    fun drawBox(region: ScreenRegion, colorHex: String, label: String) {
                        val colorInt = Color.parseColor(colorHex)
                        val left = region.x * w
                        val top = region.y * h
                        val right = left + region.width * w
                        val bottom = top + region.height * h
                        fillPaint.color = Color.argb(30, Color.red(colorInt), Color.green(colorInt), Color.blue(colorInt))
                        strokePaint.color = colorInt
                        strokePaint.strokeWidth = 3.5f
                        canvas.drawRect(left, top, right, bottom, fillPaint)
                        canvas.drawRect(left, top, right, bottom, strokePaint)
                        textPaint.color = colorInt
                        val labelW = textPaint.measureText(label)
                        canvas.drawRoundRect(
                            RectF(left + 6f, top + 6f, left + labelW + 22f, top + 38f),
                            10f,
                            10f,
                            pillBgPaint
                        )
                        canvas.drawText(label, left + 14f, top + 30f, textPaint)
                    }

                    drawBox(cal.playAreaRegion, "#FF6AD6E6", "PLAY AREA")
                    drawBox(cal.backpackBarRegion, "#FFE4B857", "BAG OCR")
                    drawBox(cal.honeyCounterRegion, "#FF52D68A", "HONEY OCR")
                    drawBox(cal.questTrackerRegion, "#FFB388FF", "QUEST OCR")
                    drawBox(cal.promptButtonRegion, "#FFF5B942", "PROMPT [E]")
                    drawBox(cal.reconnectDialogRegion, "#FFFF7B63", "RECON / BEE OCR")

                    // Joystick ring
                    val jx = cal.joystickCenter.x * w
                    val jy = cal.joystickCenter.y * h
                    val jr = minOf(w, h) * cal.joystickRadiusFraction
                    fillPaint.color = Color.argb(38, 106, 214, 230)
                    strokePaint.color = Color.parseColor("#FF6AD6E6")
                    strokePaint.strokeWidth = 4f
                    canvas.drawCircle(jx, jy, jr, fillPaint)
                    canvas.drawCircle(jx, jy, jr, strokePaint)
                    textPaint.color = Color.parseColor("#FF6AD6E6")
                    canvas.drawText("JOY", jx - 24f, jy + 10f, textPaint)

                    fun drawControlPoint(pt: ScreenPoint, colorHex: String, label: String) {
                        val cx = pt.x * w
                        val cy = pt.y * h
                        val colorInt = Color.parseColor(colorHex)
                        fillPaint.color = colorInt
                        strokePaint.color = Color.WHITE
                        strokePaint.strokeWidth = 3f
                        canvas.drawCircle(cx, cy, 18f, fillPaint)
                        canvas.drawCircle(cx, cy, 18f, strokePaint)
                        textPaint.color = colorInt
                        val tw = textPaint.measureText(label)
                        canvas.drawRoundRect(
                            RectF(cx - tw * 0.5f - 8f, cy - 48f, cx + tw * 0.5f + 8f, cy - 20f),
                            8f,
                            8f,
                            pillBgPaint
                        )
                        canvas.drawText(label, cx - tw * 0.5f, cy - 26f, textPaint)
                    }

                    // Hotbar slots 1..7
                    for (slot in 1..7) {
                        drawControlPoint(cal.hotbarSlotPoint(slot), "#FFD49B54", "H$slot")
                    }
                    drawControlPoint(cal.digButton, "#FFE4B857", "DIG")
                    drawControlPoint(cal.jumpButton, "#FF52D68A", "JUMP")
                    drawControlPoint(cal.sprinklerButton, "#FF6AD6E6", "SPRK")
                    drawControlPoint(cal.convertButton, "#FFF5B942", "CONV")
                    drawControlPoint(cal.menuButton, "#FFE5D4BE", "MENU")
                    drawControlPoint(cal.resetConfirmButton, "#FFFF7B63", "RESET")
                    drawControlPoint(cal.reconnectButton, "#FF52D68A", "RECON")
                }
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )

            try {
                wm.addView(guideView, params)
                calibrationGuideOverlayView = guideView
            } catch (_: Exception) {
            }
        }
    }

    fun removeCalibrationGuidesOverlay() {
        serviceScope.launch {
            calibrationGuideOverlayView?.let { view ->
                try {
                    windowManager?.removeView(view)
                } catch (_: Exception) {
                }
            }
            calibrationGuideOverlayView = null
        }
    }

    fun startPathRecorderOverlay(
        targetName: String,
        onFinished: (target: String, steps: List<PathStep>, saved: Boolean) -> Unit
    ) {
        serviceScope.launch {
            stopRecorderViewOnly()
            val wm = windowManager ?: return@launch
            recordedLegs.clear()
            recordingTargetName = targetName
            recordingCallback = onFinished
            MacroEngine.updatePathRecorderStatus(targetName, 0)

            val bronzeStroke = Color.parseColor("#CD7F32")
            val darkSurface = Color.parseColor("#F01A140E")
            val honeyText = Color.parseColor("#FFE4B857")
            val cyanText = Color.parseColor("#FF6AD6E6")
            val mintText = Color.parseColor("#FF52D68A")
            val coralText = Color.parseColor("#FFFF7B63")

            val root = LinearLayout(this@HoneyMacroAccessibilityService).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(22, 16, 22, 16)
                background = GradientDrawable().apply {
                    setColor(darkSurface)
                    cornerRadius = 32f
                    setStroke(4, bronzeStroke)
                }
            }

            val titleTv = TextView(this@HoneyMacroAccessibilityService).apply {
                text = "REC: $targetName • 0 legs"
                setTextColor(honeyText)
                textSize = 12f
                setPadding(4, 0, 4, 10)
            }
            recorderTitleView = titleTv
            root.addView(titleTv)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.START
                x = 28
                y = 140
            }

            // Draggable header
            var dragX = 0
            var dragY = 0
            var rawStartX = 0f
            var rawStartY = 0f
            titleTv.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        dragX = params.x
                        dragY = params.y
                        rawStartX = event.rawX
                        rawStartY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = (dragX + (event.rawX - rawStartX).toInt()).coerceAtLeast(0)
                        params.y = (dragY - (event.rawY - rawStartY).toInt()).coerceAtLeast(0)
                        try {
                            windowManager?.updateViewLayout(root, params)
                        } catch (_: Exception) {
                        }
                        true
                    }
                    else -> false
                }
            }

            fun makeDirButton(label: String, angleDeg: Float): Button {
                var downMs = 0L
                return Button(this@HoneyMacroAccessibilityService).apply {
                    text = label
                    setTextColor(cyanText)
                    textSize = 11f
                    minimumHeight = 0
                    minimumWidth = 0
                    setPadding(18, 12, 18, 12)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#2A6AD6E6"))
                        cornerRadius = 20f
                        setStroke(2, bronzeStroke)
                    }
                    setOnTouchListener { v, event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                v.isPressed = true
                                downMs = System.currentTimeMillis()
                                recorderHoldJob?.cancel()
                                recorderHoldJob = serviceScope.launch {
                                    while (true) {
                                        holdJoystickWalk(angleDeg, 360L, useBezier = false)
                                        delay(300L)
                                    }
                                }
                                true
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                v.isPressed = false
                                recorderHoldJob?.cancel()
                                recorderHoldJob = null
                                val dur = (System.currentTimeMillis() - downMs).coerceIn(240L, 3800L)
                                recordedLegs.add(
                                    PathStep(
                                        angleDeg = angleDeg,
                                        durationMs = dur,
                                        jump = false,
                                        label = "Walk $label (${dur}ms)"
                                    )
                                )
                                titleTv.text = "REC: $targetName • ${recordedLegs.size} legs"
                                MacroEngine.updatePathRecorderStatus(targetName, recordedLegs.size)
                                true
                            }
                            else -> false
                        }
                    }
                }
            }

            val dirRow = LinearLayout(this@HoneyMacroAccessibilityService).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            dirRow.addView(makeDirButton("W", 180f))
            dirRow.addView(makeDirButton("N", -90f))
            dirRow.addView(makeDirButton("S", 90f))
            dirRow.addView(makeDirButton("E", 0f))
            root.addView(dirRow)

            val actionRow = LinearLayout(this@HoneyMacroAccessibilityService).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 10, 0, 0)
            }
            val jumpBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = "JUMP"
                setTextColor(honeyText)
                textSize = 11f
                minimumHeight = 0
                minimumWidth = 0
                setPadding(16, 10, 16, 10)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2EE4B857"))
                    cornerRadius = 20f
                    setStroke(2, bronzeStroke)
                }
                setOnClickListener {
                    dispatchJumpTap()
                    val last = recordedLegs.lastOrNull()
                    if (last != null && !last.jump) {
                        recordedLegs[recordedLegs.lastIndex] = last.copy(jump = true, label = "${last.label} + Jump")
                    } else {
                        recordedLegs.add(PathStep(-90f, 340L, jump = true, label = "Recorded Jump"))
                    }
                    titleTv.text = "REC: $targetName • ${recordedLegs.size} legs"
                    MacroEngine.updatePathRecorderStatus(targetName, recordedLegs.size)
                }
            }
            val saveBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = "SAVE"
                setTextColor(mintText)
                textSize = 11f
                minimumHeight = 0
                minimumWidth = 0
                setPadding(16, 10, 16, 10)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2E52D68A"))
                    cornerRadius = 20f
                    setStroke(2, bronzeStroke)
                }
                setOnClickListener { stopPathRecorderOverlay(save = true) }
            }
            val cancelBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = "CANCEL"
                setTextColor(coralText)
                textSize = 11f
                minimumHeight = 0
                minimumWidth = 0
                setPadding(16, 10, 16, 10)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2EB0422E"))
                    cornerRadius = 20f
                    setStroke(2, bronzeStroke)
                }
                setOnClickListener { stopPathRecorderOverlay(save = false) }
            }
            actionRow.addView(jumpBtn)
            actionRow.addView(saveBtn)
            actionRow.addView(cancelBtn)
            root.addView(actionRow)

            try {
                wm.addView(root, params)
                recorderOverlayRoot = root
            } catch (_: Exception) {
            }
        }
    }

    fun stopPathRecorderOverlay(save: Boolean) {
        serviceScope.launch {
            val target = recordingTargetName
            val snapshot = recordedLegs.toList()
            val cb = recordingCallback
            stopRecorderViewOnly()
            recordedLegs.clear()
            recordingTargetName = ""
            recordingCallback = null
            MacroEngine.updatePathRecorderStatus("", 0)
            if (target.isNotEmpty()) {
                cb?.invoke(target, snapshot, save)
            }
        }
    }

    private fun stopRecorderViewOnly() {
        recorderHoldJob?.cancel()
        recorderHoldJob = null
        recorderOverlayRoot?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
            }
        }
        recorderOverlayRoot = null
        recorderTitleView = null
    }

    companion object {
        @Volatile
        var instance: HoneyMacroAccessibilityService? = null
            private set

        private val _overlayShowingFlow = MutableStateFlow(false)
        val overlayShowingFlow: StateFlow<Boolean> = _overlayShowingFlow.asStateFlow()

        fun isConnected(): Boolean = instance != null
        fun isOverlayShowing(): Boolean = instance?.isFloatingOverlayShowing() == true
    }
}
