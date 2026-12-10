package com.example.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.engine.ScreenVisionEngine

class HoneyVisionProjectionService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null

    @Volatile
    private var lastAnalyzedAtMs = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            cleanupProjection()
            stopSelf()
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width > 0 && height > 0) {
                setupImageReaderAndDisplay(width, height, resources.displayMetrics.densityDpi)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        captureThread = HandlerThread("HoneyVisionCapture").apply { start() }
        captureHandler = Handler(captureThread!!.looper)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            cleanupProjection()
            stopSelf()
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            intent?.getParcelableExtra(EXTRA_DATA)
        }

        if (resultCode != Activity.RESULT_OK || data == null) {
            ScreenVisionEngine.setProjectionActive(false)
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }

            val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = mgr.getMediaProjection(resultCode, data)
            if (projection == null) {
                ScreenVisionEngine.setProjectionActive(false)
                stopSelf()
                return START_NOT_STICKY
            }

            mediaProjection = projection
            projection.registerCallback(projectionCallback, captureHandler)

            val (width, height, dpi) = resolveDisplayBounds()
            if (!setupImageReaderAndDisplay(width, height, dpi)) {
                cleanupProjection()
                stopSelf()
                return START_NOT_STICKY
            }
            ScreenVisionEngine.setProjectionActive(true)
            return START_STICKY
        } catch (_: Throwable) {
            cleanupProjection()
            stopSelf()
            return START_NOT_STICKY
        }
    }

    private fun resolveDisplayBounds(): Triple<Int, Int, Int> {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val dpi = resources.displayMetrics.densityDpi
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.maximumWindowMetrics.bounds
            // Downscale by 2x for low-CPU/battery real-time vision analysis
            Triple((bounds.width() / 2).coerceAtLeast(360), (bounds.height() / 2).coerceAtLeast(360), dpi)
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getMetrics(dm)
            Triple((dm.widthPixels / 2).coerceAtLeast(360), (dm.heightPixels / 2).coerceAtLeast(360), dpi)
        }
    }

    private fun setupImageReaderAndDisplay(width: Int, height: Int, dpi: Int): Boolean {
        try {
            virtualDisplay?.release()
            imageReader?.close()

            val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            reader.setOnImageAvailableListener({ r ->
                val image = try {
                    r.acquireLatestImage()
                } catch (_: Throwable) {
                    null
                } ?: return@setOnImageAvailableListener
                var rawBitmap: Bitmap? = null
                var cropped: Bitmap? = null
                try {
                    val now = System.currentTimeMillis()
                    if (now - lastAnalyzedAtMs < ScreenVisionEngine.visionFrameIntervalMs) {
                        return@setOnImageAvailableListener
                    }
                    lastAnalyzedAtMs = now
                    val plane = image.planes.firstOrNull() ?: return@setOnImageAvailableListener
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride.coerceAtLeast(4)
                    val rowStride = plane.rowStride
                    val rowPadding = (rowStride - pixelStride * width).coerceAtLeast(0)
                    val bitmapWidth = width + rowPadding / pixelStride
                    val neededBytes = bitmapWidth * height * pixelStride
                    if (buffer.remaining() < width * height * pixelStride) {
                        return@setOnImageAvailableListener
                    }
                    if (buffer.remaining() >= neededBytes) {
                        rawBitmap = Bitmap.createBitmap(bitmapWidth, height, Bitmap.Config.ARGB_8888)
                        rawBitmap.copyPixelsFromBuffer(buffer)
                        cropped = if (bitmapWidth != width) {
                            Bitmap.createBitmap(rawBitmap, 0, 0, width, height)
                        } else {
                            rawBitmap
                        }
                    } else {
                        cropped = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val rowBytes = width * pixelStride
                        val rowData = ByteArray(rowBytes)
                        val targetBuf = java.nio.ByteBuffer.allocate(width * height * pixelStride)
                        for (row in 0 until height) {
                            val rowPos = row * rowStride
                            if (rowPos + rowBytes <= buffer.limit()) {
                                buffer.position(rowPos)
                                buffer.get(rowData, 0, rowBytes)
                                targetBuf.put(rowData, 0, rowBytes)
                            }
                        }
                        targetBuf.rewind()
                        cropped.copyPixelsFromBuffer(targetBuf)
                    }
                    ScreenVisionEngine.processCapturedBitmap(cropped)
                } catch (_: Throwable) {
                } finally {
                    if (cropped != null && cropped !== rawBitmap && !cropped.isRecycled) {
                        cropped.recycle()
                    }
                    if (rawBitmap != null && !rawBitmap.isRecycled) {
                        rawBitmap.recycle()
                    }
                    try {
                        image.close()
                    } catch (_: Throwable) {
                    }
                }
            }, captureHandler)

            imageReader = reader
            virtualDisplay = mediaProjection?.createVirtualDisplay(
                "HoneyMacroVision",
                width,
                height,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                captureHandler
            )
            return virtualDisplay != null
        } catch (_: Throwable) {
            cleanupProjection()
            stopSelf()
            return false
        }
    }

    private fun cleanupProjection() {
        ScreenVisionEngine.setProjectionActive(false)
        try {
            virtualDisplay?.release()
            imageReader?.close()
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        } catch (_: Exception) {
        }
        virtualDisplay = null
        imageReader = null
        mediaProjection = null
    }

    override fun onDestroy() {
        super.onDestroy()
        cleanupProjection()
        captureThread?.quitSafely()
        captureThread = null
        captureHandler = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Honey Macro Screen Vision",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, HoneyVisionProjectionService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Honey Vision OCR Active")
            .setContentText("Monitoring backpack %, tokens, quests & disconnects")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop Vision", stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "honey_vision_channel"
        private const val NOTIFICATION_ID = 4202
        private const val ACTION_STOP = "com.example.action.STOP_VISION"
        private const val EXTRA_RESULT_CODE = "extra_result_code"
        private const val EXTRA_DATA = "extra_data"

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, HoneyVisionProjectionService::class.java).apply {
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_DATA, data)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, HoneyVisionProjectionService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
