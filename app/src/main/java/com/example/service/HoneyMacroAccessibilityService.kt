package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.engine.BssPathEngine
import com.example.engine.MacroEngine
import com.example.engine.PathStep
import com.example.engine.ScreenVisionEngine
import com.example.model.CalibrationTarget
import com.example.model.DeviceCalibration
import com.example.model.MacroStatus
import com.example.model.ScreenPoint
import com.example.model.ScreenRegion
import com.example.ui.FloatingCorner
import com.example.ui.FloatingTabState
import com.example.ui.components.FloatingMacroTabContent
import com.example.ui.theme.BronzeOutlineBrush
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.EspressoCard
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyMacroTheme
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
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class ServiceOverlayLifecycleOwner :
    LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val viewModelStore = ViewModelStore()

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    fun start() {
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun destroy() {
        try {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        } catch (_: Throwable) {
        }
        viewModelStore.clear()
    }
}

class HoneyMacroAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var visionLoopJob: Job? = null
    private var windowManager: WindowManager? = null
    private var overlayRoot: View? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var overlayLifecycleOwner: ServiceOverlayLifecycleOwner? = null
    private val overlayCornerState = MutableStateFlow(FloatingCorner.TOP_RIGHT)
    private val overlayExpandedState = MutableStateFlow(false)
    private var calibrationGuideOverlayView: View? = null

    private var recorderOverlayRoot: LinearLayout? = null
    private var recorderTitleView: TextView? = null
    private var recorderHoldJob: Job? = null
    private val recordedLegs = mutableListOf<PathStep>()
    private var recordingTargetName: String = ""
    private var recordingCallback: ((String, List<PathStep>, Boolean) -> Unit)? = null
    private var oledBlackoutView: View? = null
    private var oledWakePillView: View? = null
    private var oledWakeLifecycleOwner: ServiceOverlayLifecycleOwner? = null
    private var oledObserverJob: Job? = null

    @Volatile
    private var calibration: DeviceCalibration = DeviceCalibration()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        MacroEngine.syncAccessibilityStatus(true)
        if (MacroEngine.afkPrefsFlow.value.floatingTapEnabled) {
            showFloatingTab(overlayCornerState.value.gravity)
        }
        oledObserverJob?.cancel()
        oledObserverJob = serviceScope.launch {
            MacroEngine.afkPrefsFlow.collect { prefs ->
                if (prefs.oledNightDimmer) {
                    showOledDimmerOverRoblox()
                } else {
                    removeOledDimmerOverRoblox()
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Window change monitoring for anti-reconnect
    }

    override fun onInterrupt() {
        MacroEngine.syncAccessibilityStatus(false)
        stopAccessibilityVisionLoop()
        removeOledDimmerOverRoblox()
        removeFloatingOverlay()
        removeCalibrationGuidesOverlay()
        stopPathRecorderOverlay(save = false)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAccessibilityVisionLoop()
        oledObserverJob?.cancel()
        removeOledDimmerOverRoblox()
        removeFloatingOverlay()
        removeCalibrationGuidesOverlay()
        stopPathRecorderOverlay(save = false)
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

    fun isAccessibilityVisionRunning(): Boolean = visionLoopJob?.isActive == true

    fun startAccessibilityVisionLoop(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        if (visionLoopJob?.isActive == true) {
            ScreenVisionEngine.setProjectionActive(true)
            return true
        }
        ScreenVisionEngine.setProjectionActive(true)
        val snap = MacroEngine.state.value
        HoneyMacroForegroundService.startOrUpdate(
            this,
            isRunning = true,
            isPaused = snap.status == MacroStatus.PAUSED || snap.status == MacroStatus.IDLE,
            summary = if (snap.status == MacroStatus.IDLE) {
                "Screen OCR Watching (Tap Stop anytime)"
            } else {
                snap.activeField
            }
        )
        visionLoopJob = serviceScope.launch(Dispatchers.Default) {
            var backoffMs = 1050L
            while (true) {
                val took = captureAndProcessAccessibilityFrame()
                backoffMs = if (took) 1050L else 1350L
                delay(backoffMs)
            }
        }
        return true
    }

    fun stopAccessibilityVisionLoop() {
        visionLoopJob?.cancel()
        visionLoopJob = null
        ScreenVisionEngine.setProjectionActive(false)
        val snap = MacroEngine.state.value
        if (snap.status == MacroStatus.IDLE) {
            HoneyMacroForegroundService.stop(this)
        } else {
            HoneyMacroForegroundService.startOrUpdate(
                this,
                isRunning = true,
                isPaused = snap.status == MacroStatus.PAUSED,
                summary = snap.activeField
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private suspend fun captureAndProcessAccessibilityFrame(): Boolean {
        val executor = ContextCompat.getMainExecutor(this)
        return suspendCancellableCoroutine { cont ->
            try {
                takeScreenshot(
                    Display.DEFAULT_DISPLAY,
                    executor,
                    object : TakeScreenshotCallback {
                        override fun onSuccess(screenshot: ScreenshotResult) {
                            val hwBuffer = screenshot.hardwareBuffer
                            val colorSpace = screenshot.colorSpace
                            serviceScope.launch(Dispatchers.Default) {
                                var hwBitmap: Bitmap? = null
                                var softBitmap: Bitmap? = null
                                var scaledBitmap: Bitmap? = null
                                var processed = false
                                try {
                                    hwBitmap = Bitmap.wrapHardwareBuffer(hwBuffer, colorSpace)
                                    if (hwBitmap != null) {
                                        softBitmap = hwBitmap.copy(Bitmap.Config.ARGB_8888, false)
                                        if (softBitmap != null) {
                                            val targetW = (softBitmap.width / 2).coerceAtLeast(360)
                                            val targetH = (softBitmap.height / 2).coerceAtLeast(360)
                                            scaledBitmap = if (softBitmap.width > targetW * 1.4f) {
                                                Bitmap.createScaledBitmap(softBitmap, targetW, targetH, false)
                                            } else {
                                                softBitmap
                                            }
                                            ScreenVisionEngine.processCapturedBitmap(scaledBitmap)
                                            processed = true
                                        }
                                    }
                                } catch (_: Throwable) {
                                } finally {
                                    if (scaledBitmap != null && scaledBitmap !== softBitmap && !scaledBitmap.isRecycled) {
                                        scaledBitmap.recycle()
                                    }
                                    if (softBitmap != null && !softBitmap.isRecycled) {
                                        softBitmap.recycle()
                                    }
                                    if (hwBitmap != null && !hwBitmap.isRecycled) {
                                        hwBitmap.recycle()
                                    }
                                    try {
                                        hwBuffer.close()
                                    } catch (_: Throwable) {
                                    }
                                    if (cont.isActive) cont.resume(processed)
                                }
                            }
                        }

                        override fun onFailure(errorCode: Int) {
                            if (cont.isActive) cont.resume(false)
                        }
                    }
                )
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(false)
            }
        }
    }

    fun showFloatingTab(cornerGravity: Int = Gravity.TOP or Gravity.END) {
        serviceScope.launch {
            val resolvedCorner = FloatingCorner.entries.firstOrNull { it.gravity == cornerGravity }
                ?: FloatingCorner.TOP_RIGHT
            overlayCornerState.value = resolvedCorner

            if (overlayRoot != null) {
                overlayParams?.let { params ->
                    params.gravity = cornerGravity
                    try {
                        windowManager?.updateViewLayout(overlayRoot, params)
                    } catch (_: Exception) {
                    }
                }
                _overlayShowingFlow.value = true
                return@launch
            }
            val wm = windowManager ?: return@launch

            val lifecycleOwner = ServiceOverlayLifecycleOwner().apply { start() }
            overlayLifecycleOwner = lifecycleOwner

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

            val composeView = ComposeView(this@HoneyMacroAccessibilityService).apply {
                setViewTreeLifecycleOwner(lifecycleOwner)
                setViewTreeViewModelStoreOwner(lifecycleOwner)
                setViewTreeSavedStateRegistryOwner(lifecycleOwner)
                setContent {
                    HoneyMacroTheme {
                        val runtimeState by MacroEngine.state.collectAsState()
                        val activeProfile by MacroEngine.activeProfileFlow.collectAsState()
                        val afkPreferences by MacroEngine.afkPrefsFlow.collectAsState()
                        val corner by overlayCornerState.collectAsState()
                        val expanded by overlayExpandedState.collectAsState()

                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .pointerInput(corner, expanded) {
                                    if (!expanded) {
                                        detectDragGestures(
                                            onDragEnd = {
                                                val curParams = overlayParams ?: return@detectDragGestures
                                                val dm = resources.displayMetrics
                                                val isEnd = (curParams.gravity and Gravity.END) == Gravity.END
                                                val isBottom = (curParams.gravity and Gravity.BOTTOM) == Gravity.BOTTOM
                                                val viewW = this@apply.width.coerceAtLeast(120)
                                                val viewH = this@apply.height.coerceAtLeast(64)
                                                val centerX = if (isEnd) dm.widthPixels - curParams.x - viewW / 2f else curParams.x + viewW / 2f
                                                val centerY = if (isBottom) dm.heightPixels - curParams.y - viewH / 2f else curParams.y + viewH / 2f
                                                val snapLeft = centerX < dm.widthPixels * 0.5f
                                                val snapTop = centerY < dm.heightPixels * 0.5f
                                                val snappedCorner = when {
                                                    snapTop && snapLeft -> FloatingCorner.TOP_LEFT
                                                    snapTop && !snapLeft -> FloatingCorner.TOP_RIGHT
                                                    !snapTop && snapLeft -> FloatingCorner.BOTTOM_LEFT
                                                    else -> FloatingCorner.BOTTOM_RIGHT
                                                }
                                                overlayCornerState.value = snappedCorner
                                                curParams.gravity = snappedCorner.gravity
                                                curParams.x = 24
                                                curParams.y = 96
                                                try {
                                                    windowManager?.updateViewLayout(this@apply, curParams)
                                                } catch (_: Exception) {
                                                }
                                                MacroEngine.onOverlaySelectCornerGravity?.invoke(snappedCorner.gravity)
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val curParams = overlayParams ?: return@detectDragGestures
                                                val isEnd = (curParams.gravity and Gravity.END) == Gravity.END
                                                val isBottom = (curParams.gravity and Gravity.BOTTOM) == Gravity.BOTTOM
                                                curParams.x = (if (isEnd) curParams.x - dragAmount.x.toInt() else curParams.x + dragAmount.x.toInt()).coerceAtLeast(0)
                                                curParams.y = (if (isBottom) curParams.y - dragAmount.y.toInt() else curParams.y + dragAmount.y.toInt()).coerceAtLeast(0)
                                                try {
                                                    windowManager?.updateViewLayout(this@apply, curParams)
                                                } catch (_: Exception) {
                                                }
                                            }
                                        )
                                    }
                                }
                        ) {
                            FloatingMacroTabContent(
                                tabState = FloatingTabState(
                                    visible = true,
                                    expanded = expanded,
                                    corner = corner
                                ),
                                runtimeState = runtimeState,
                                activeProfile = activeProfile,
                                afkPreferences = afkPreferences,
                                onTogglePauseResume = {
                                    MacroEngine.toggleStartOrPause(this@HoneyMacroAccessibilityService)
                                },
                                onStopMacro = {
                                    MacroEngine.stop(
                                        this@HoneyMacroAccessibilityService,
                                        saveSession = afkPreferences.autoSaveSessionOnStop
                                    )
                                },
                                onToggleExpanded = { nextExpanded ->
                                    overlayExpandedState.value = nextExpanded
                                },
                                onSelectCorner = { nextCorner ->
                                    overlayCornerState.value = nextCorner
                                    overlayParams?.let { curParams ->
                                        curParams.gravity = nextCorner.gravity
                                        curParams.x = 24
                                        curParams.y = 96
                                        try {
                                            windowManager?.updateViewLayout(this@apply, curParams)
                                        } catch (_: Exception) {
                                        }
                                    }
                                    MacroEngine.onOverlaySelectCornerGravity?.invoke(nextCorner.gravity)
                                },
                                onUpdateProfile = { updated ->
                                    MacroEngine.updateProfileFromOverlay(updated)
                                },
                                onSelectField = { field ->
                                    MacroEngine.updateProfileFromOverlay(activeProfile.copy(targetField = field))
                                },
                                onTriggerMegaBoost = { MacroEngine.triggerMegaBoostRotation() },
                                onResetDrift = { MacroEngine.triggerManualDriftReset() },
                                onTestReconnect = {
                                    MacroEngine.simulateDisconnectAndRecover(this@HoneyMacroAccessibilityService)
                                },
                                onTriggerConvert = {
                                    MacroEngine.triggerManualConvert(this@HoneyMacroAccessibilityService)
                                },
                                onOpenCalibration = {
                                    overlayExpandedState.value = false
                                    MacroEngine.pendingOpenRoute.value = "calibration"
                                    val intent = Intent(this@HoneyMacroAccessibilityService, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    }
                                    startActivity(intent)
                                },
                                onToggleOledDimmer = { enabled ->
                                    MacroEngine.updatePreferencesFromOverlay { it.copy(oledNightDimmer = enabled) }
                                },
                                onOpenFullSettings = {
                                    overlayExpandedState.value = false
                                    MacroEngine.pendingOpenRoute.value = "automation"
                                    val intent = Intent(this@HoneyMacroAccessibilityService, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    }
                                    startActivity(intent)
                                },
                                onHideTab = {
                                    overlayExpandedState.value = false
                                    removeFloatingOverlay()
                                    MacroEngine.onOverlayHideTab?.invoke()
                                },
                                onToggleVision = {
                                    if (runtimeState.visionProjectionActive) {
                                        stopAccessibilityVisionLoop()
                                        HoneyVisionProjectionService.stop(this@HoneyMacroAccessibilityService)
                                    } else {
                                        startAccessibilityVisionLoop()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            try {
                wm.addView(composeView, params)
                overlayRoot = composeView
                overlayParams = params
                _overlayShowingFlow.value = true
            } catch (_: Throwable) {
                lifecycleOwner.destroy()
                overlayLifecycleOwner = null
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
        overlayLifecycleOwner?.destroy()
        overlayLifecycleOwner = null
        overlayRoot = null
        overlayParams = null
        overlayExpandedState.value = false
        _overlayShowingFlow.value = false
    }

    private fun showOledDimmerOverRoblox() {
        val wm = windowManager ?: return
        if (oledBlackoutView != null) return

        val blackout = View(this).apply {
            setBackgroundColor(Color.argb(236, 6, 4, 3))
        }
        val blackoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        val owner = ServiceOverlayLifecycleOwner().apply { start() }
        val wakeCompose = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                HoneyMacroTheme {
                    val runtime by MacroEngine.state.collectAsState()
                    androidx.compose.material3.Surface(
                        onClick = {
                            MacroEngine.updatePreferencesFromOverlay { it.copy(oledNightDimmer = false) }
                        },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                        color = EspressoCard.copy(alpha = 0.86f),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, BronzeOutlineBrush)
                    ) {
                        androidx.compose.foundation.layout.Column(
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
                        ) {
                            androidx.compose.material3.Text(
                                text = "OLED AFK DIMMER OVER ROBLOX",
                                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                                color = HoneyGlow
                            )
                            androidx.compose.material3.Text(
                                text = "${MacroEngine.formatDuration(runtime.elapsedSeconds)} • ${runtime.activeField} • Bag ${runtime.bagFillPercent}% • Tap to Wake",
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = CreamSecondary
                            )
                        }
                    }
                }
            }
        }
        val wakeParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        try {
            wm.addView(blackout, blackoutParams)
            oledBlackoutView = blackout
            wm.addView(wakeCompose, wakeParams)
            oledWakePillView = wakeCompose
            oledWakeLifecycleOwner = owner
            // Keep Floating Tab accessible above the blackout shield if active
            if (overlayRoot != null) {
                val savedCorner = overlayCornerState.value.gravity
                removeFloatingOverlay()
                showFloatingTab(savedCorner)
            }
        } catch (_: Throwable) {
            owner.destroy()
            removeOledDimmerOverRoblox()
        }
    }

    private fun removeOledDimmerOverRoblox() {
        oledBlackoutView?.let { v ->
            try { windowManager?.removeView(v) } catch (_: Exception) {}
        }
        oledBlackoutView = null
        oledWakePillView?.let { v ->
            try { windowManager?.removeView(v) } catch (_: Exception) {}
        }
        oledWakePillView = null
        oledWakeLifecycleOwner?.destroy()
        oledWakeLifecycleOwner = null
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

    fun dispatchDoubleJumpGlider() {
        serviceScope.launch {
            tapCalibratedPoint(calibration.jumpButton, jitterPx = 6f)
            delay(175L)
            tapCalibratedPoint(calibration.jumpButton, jitterPx = 6f)
        }
    }

    fun dispatchQuestDialogAdvance(taps: Int = 5) {
        serviceScope.launch {
            val play = calibration.playAreaRegion
            val dialogPt = ScreenPoint(
                x = (play.x + play.width * 0.5f).coerceIn(0.20f, 0.80f),
                y = (play.y + play.height * 0.62f).coerceIn(0.25f, 0.85f)
            )
            tapCalibratedPoint(calibration.convertButton, jitterPx = 6f)
            delay(280L)
            repeat(taps.coerceIn(1, 8)) {
                tapCalibratedPoint(dialogPt, jitterPx = 10f)
                delay(240L)
            }
        }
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

    fun dispatchCoconutCatchStep(stepIndex: Int, speedScale: Float = 1.0f) {
        val steps = BssPathEngine.coconutCatchSteps()
        val step = steps[stepIndex % steps.size]
        val dur = (step.durationMs * speedScale).toLong().coerceIn(200L, 800L)
        holdJoystickWalk(angleDeg = step.angleDeg, durationMs = dur, useBezier = true, includeDigTap = true)
    }

    suspend fun dispatchWalkToHiveSlot(slot: Int) {
        val clamped = slot.coerceIn(1, 6)
        val delta = 3.5f - clamped
        if (kotlin.math.abs(delta) > 0.2f) {
            val angle = if (delta > 0f) 180f else 0f
            val dur = (kotlin.math.abs(delta) * 260f).toLong().coerceIn(150L, 700L)
            holdJoystickWalk(angleDeg = angle, durationMs = dur, useBezier = true)
            delay(180L)
        }
        holdJoystickWalk(angleDeg = -90f, durationMs = 680L, useBezier = true)
        delay(260L)
        dispatchConvertAtHive()
        delay(250L)
        dispatchConfirmCenterTap()
        delay(350L)
    }

    suspend fun dispatchMoveToAdjacentHiveSlot(fromSlot: Int, toSlot: Int) {
        val diff = toSlot.coerceIn(1, 6) - fromSlot.coerceIn(1, 6)
        if (diff == 0) return
        val angle = if (diff > 0) 0f else 180f
        val dur = (kotlin.math.abs(diff) * 260f).toLong().coerceIn(150L, 1400L)
        holdJoystickWalk(angleDeg = 90f, durationMs = 180L, useBezier = false)
        delay(120L)
        holdJoystickWalk(angleDeg = angle, durationMs = dur, useBezier = true)
        delay(180L)
        holdJoystickWalk(angleDeg = -90f, durationMs = 380L, useBezier = true)
        delay(250L)
        dispatchConvertAtHive()
        delay(250L)
        dispatchConfirmCenterTap()
        delay(350L)
    }

    suspend fun dispatchClaimHivePad(slot: Int) {
        dispatchResetCharacterAndWait()
        delay(550L)
        dispatchWalkToHiveSlot(slot)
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
