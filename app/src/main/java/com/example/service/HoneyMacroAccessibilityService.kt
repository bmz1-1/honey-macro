package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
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
import com.example.model.CalibrationTarget
import com.example.model.DeviceCalibration
import com.example.model.MacroStatus
import com.example.model.ScreenPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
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
    }

    override fun onDestroy() {
        super.onDestroy()
        removeFloatingOverlay()
        overlayCollectorJob?.cancel()
        serviceScope.cancel()
        if (instance === this) {
            instance = null
        }
        MacroEngine.syncAccessibilityStatus(false)
    }

    fun updateCalibration(newCalibration: DeviceCalibration) {
        calibration = newCalibration
    }

    private fun observeEngineForOverlay() {
        overlayCollectorJob?.cancel()
        overlayCollectorJob = serviceScope.launch {
            MacroEngine.state.collect { state ->
                statusText?.text = if (state.status == MacroStatus.PAUSED) "PAUSED" else state.status.label.uppercase()
                val shortField = state.activeField.substringBefore(" ").uppercase()
                bagText?.text = "BAG ${state.bagFillPercent}% • $shortField"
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

            topRow.addView(infoCol)
            topRow.addView(toggleBtn)
            topRow.addView(gearBtn)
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
            } catch (_: Exception) {
                // Ignore if window manager rejects overlay in headless environment
            }
        }
    }

    fun removeFloatingOverlay() {
        serviceScope.launch {
            overlayRoot?.let { root ->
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
        }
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
     * Uses calibrated joystick center and radius, optionally curving via Bezier control points.
     */
    fun holdJoystickWalk(angleDeg: Float, durationMs: Long, useBezier: Boolean) {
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
        val stroke = GestureDescription.StrokeDescription(path, 0L, clampedDuration)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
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
            val cal = calibration
            tapCalibratedPoint(cal.menuButton, jitterPx = 6f)
            delay(320L)
            tapCalibratedPoint(cal.resetConfirmButton, jitterPx = 8f)
        }
    }

    fun steerTowardToken(tokenNormalized: ScreenPoint, useBezier: Boolean) {
        val angle = BssPathEngine.angleTowardScreenPoint(tokenNormalized)
        holdJoystickWalk(angleDeg = angle, durationMs = Random.nextLong(420L, 680L), useBezier = useBezier)
    }

    fun dispatchBezierPattern(pattern: String, useBezier: Boolean, stepIndex: Int = 0) {
        val steps = BssPathEngine.gatherPatternSteps(pattern)
        val step = steps[stepIndex % steps.size]
        holdJoystickWalk(angleDeg = step.angleDeg, durationMs = step.durationMs, useBezier = useBezier)
        dispatchDigTap()
    }

    fun dispatchDriftAnchorSweep() {
        // Walk northwest toward field corner anchor wall
        holdJoystickWalk(angleDeg = -135f, durationMs = 780L, useBezier = true)
    }

    fun dispatchSproutOrbitalStep(stepIndex: Int) {
        val steps = BssPathEngine.sproutOrbitalSweepSteps()
        val step = steps[stepIndex % steps.size]
        holdJoystickWalk(angleDeg = step.angleDeg, durationMs = step.durationMs, useBezier = true)
        dispatchDigTap()
    }

    fun dispatchSnailMicroNudge(stepIndex: Int) {
        val steps = BssPathEngine.snailMicroNudgeSteps()
        val step = steps[stepIndex % steps.size]
        holdJoystickWalk(angleDeg = step.angleDeg, durationMs = step.durationMs, useBezier = true)
        if (step.jump) {
            dispatchJumpTap()
        }
        dispatchDigTap()
    }

    fun dispatchAntChallengeStrafe(stepIndex: Int) {
        val steps = BssPathEngine.antChallengeStrafeSteps()
        val step = steps[stepIndex % steps.size]
        holdJoystickWalk(angleDeg = step.angleDeg, durationMs = step.durationMs, useBezier = true)
        if (step.jump) {
            dispatchJumpTap()
        }
        dispatchDigTap()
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

    companion object {
        @Volatile
        var instance: HoneyMacroAccessibilityService? = null
            private set

        fun isConnected(): Boolean = instance != null
    }
}
