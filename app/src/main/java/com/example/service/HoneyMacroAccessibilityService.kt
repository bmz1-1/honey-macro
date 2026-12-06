package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import com.example.engine.MacroEngine
import com.example.model.MacroStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.random.Random

class HoneyMacroAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var overlayCollectorJob: Job? = null
    private var windowManager: WindowManager? = null
    private var overlayRoot: LinearLayout? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var statusText: TextView? = null
    private var pauseBtn: Button? = null
    private var settingsDrawer: LinearLayout? = null
    private var isExpanded = false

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

    private fun observeEngineForOverlay() {
        overlayCollectorJob?.cancel()
        overlayCollectorJob = serviceScope.launch {
            MacroEngine.state.collect { state ->
                statusText?.text = if (state.status == MacroStatus.PAUSED) "PAUSED" else state.status.label.uppercase()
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

            val label = TextView(this@HoneyMacroAccessibilityService).apply {
                text = "HONEY"
                setTextColor(honeyText)
                textSize = 12f
                setPadding(0, 0, 16, 0)
            }
            statusText = label

            val toggleBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = if (MacroEngine.state.value.status == MacroStatus.PAUSED) "RESUME" else "PAUSE"
                setTextColor(honeyText)
                textSize = 11f
                setPadding(22, 8, 22, 8)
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

            topRow.addView(label)
            topRow.addView(toggleBtn)
            topRow.addView(gearBtn)
            container.addView(topRow)

            val drawer = LinearLayout(this@HoneyMacroAccessibilityService).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
                setPadding(0, 14, 0, 0)
            }

            val driftBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = "Reset Field Drift"
                setTextColor(mutedText)
                textSize = 11f
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#18CD7F32"))
                    cornerRadius = 20f
                    setStroke(2, bronzeStroke)
                }
                setOnClickListener { MacroEngine.triggerManualDriftReset() }
            }

            val stopBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = "Stop Macro"
                setTextColor(Color.parseColor("#FFFFB4A2"))
                textSize = 11f
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#26B0422E"))
                    cornerRadius = 20f
                    setStroke(2, bronzeStroke)
                }
                setOnClickListener {
                    MacroEngine.stop(this@HoneyMacroAccessibilityService)
                    removeFloatingOverlay()
                }
            }

            val openAppBtn = Button(this@HoneyMacroAccessibilityService).apply {
                text = "Open Honey Macro"
                setTextColor(honeyText)
                textSize = 11f
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#24CD7F32"))
                    cornerRadius = 20f
                    setStroke(2, bronzeStroke)
                }
                setOnClickListener {
                    val intent = Intent(this@HoneyMacroAccessibilityService, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    startActivity(intent)
                }
            }

            drawer.addView(driftBtn)
            drawer.addView(stopBtn)
            drawer.addView(openAppBtn)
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
            pauseBtn = null
            settingsDrawer = null
        }
    }

    fun dispatchJitteredTap(baseX: Float, baseY: Float) {
        val jitterX = baseX + (Random.nextFloat() - 0.5f) * 14f
        val jitterY = baseY + (Random.nextFloat() - 0.5f) * 14f
        val path = Path().apply {
            moveTo(jitterX.coerceAtLeast(10f), jitterY.coerceAtLeast(10f))
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, Random.nextLong(45L, 95L))
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    fun dispatchBezierPattern(pattern: String, useBezier: Boolean) {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()
        val cx = w * 0.5f
        val cy = h * 0.55f
        val span = w * 0.18f

        val path = Path().apply {
            moveTo(cx - span, cy)
            if (useBezier) {
                val ctrlX = cx + (Random.nextFloat() - 0.5f) * 60f
                val ctrlY = when (pattern) {
                    "SPIRAL_HIVE" -> cy - span * 0.8f
                    "BOWTIE_DRIFT" -> cy + span * 0.7f
                    else -> cy - span * 0.45f
                }
                quadTo(ctrlX, ctrlY, cx + span, cy + (Random.nextFloat() - 0.5f) * 36f)
            } else {
                lineTo(cx + span, cy)
            }
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, Random.nextLong(220L, 380L))
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    fun dispatchDriftAnchorSweep() {
        val dm = resources.displayMetrics
        val cx = dm.widthPixels * 0.5f
        val cy = dm.heightPixels * 0.5f
        val path = Path().apply {
            moveTo(cx, cy)
            quadTo(cx - 120f, cy - 80f, cx - 200f, cy - 160f)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 320L)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    fun dispatchReconnectTap() {
        val dm = resources.displayMetrics
        dispatchJitteredTap(dm.widthPixels * 0.5f, dm.heightPixels * 0.62f)
    }

    companion object {
        @Volatile
        var instance: HoneyMacroAccessibilityService? = null
            private set

        fun isConnected(): Boolean = instance != null
    }
}
