package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.DeviceCalibration
import com.example.model.MacroCatalog
import com.example.model.ScreenPoint
import com.example.model.ScreenRegion
import com.example.model.VisionTelemetryState
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

object ScreenVisionEngine {

    private val _visionState = MutableStateFlow(VisionTelemetryState())
    val visionState: StateFlow<VisionTelemetryState> = _visionState.asStateFlow()

    @Volatile
    private var currentCalibration = DeviceCalibration()

    @Volatile
    private var lastOcrTimestampMs = 0L

    @Volatile
    var visionFrameIntervalMs: Long = 480L

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    fun updateCalibration(calibration: DeviceCalibration) {
        currentCalibration = calibration
    }

    fun setProjectionActive(active: Boolean) {
        _visionState.update {
            if (active) {
                it.copy(projectionActive = true)
            } else {
                VisionTelemetryState(projectionActive = false)
            }
        }
    }

    fun processCapturedBitmap(bitmap: Bitmap) {
        val startMs = System.currentTimeMillis()
        val cal = currentCalibration

        val bagPercent = analyzeBackpackFillPercent(bitmap, cal.backpackBarRegion)
        val (tokenCount, nearestToken, tokenType) = detectPriorityTokens(bitmap, cal.playAreaRegion)
        val (driftX, driftY) = estimateOpticalPerimeterDrift(bitmap, cal.playAreaRegion)
        val (hsvRareDetected, hsvRareLabel) = detectSproutOrPuffshroomAura(bitmap, cal.playAreaRegion)

        _visionState.update {
            val ocrOrHsvRare = hsvRareDetected || it.rareEventLabel.contains("OCR:", ignoreCase = true)
            val resolvedLabel = when {
                hsvRareDetected -> hsvRareLabel
                it.rareEventLabel.contains("OCR:", ignoreCase = true) -> it.rareEventLabel
                else -> ""
            }
            it.copy(
                projectionActive = true,
                backpackFillPercent = bagPercent,
                detectedTokenCount = tokenCount,
                nearestTokenNormalized = nearestToken,
                nearestTokenType = tokenType,
                opticalDriftVectorX = driftX,
                opticalDriftVectorY = driftY,
                sproutOrPuffDetected = ocrOrHsvRare,
                rareEventLabel = resolvedLabel,
                lastFrameProcessedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            )
        }

        // Run on-device ML Kit OCR every ~1.4 seconds for Reconnect dialogs & Quest tracker
        val now = System.currentTimeMillis()
        if (now - lastOcrTimestampMs >= 1400L) {
            lastOcrTimestampMs = now
            runOcrChecks(bitmap, cal)
        }
    }

    private fun analyzeBackpackFillPercent(bitmap: Bitmap, region: ScreenRegion): Int {
        val left = (region.x * bitmap.width).toInt().coerceIn(0, (bitmap.width - 2).coerceAtLeast(0))
        val top = (region.y * bitmap.height).toInt().coerceIn(0, (bitmap.height - 2).coerceAtLeast(0))
        val right = ((region.x + region.width) * bitmap.width).toInt().coerceIn(left + 1, bitmap.width)
        val bottom = ((region.y + region.height) * bitmap.height).toInt().coerceIn(top + 1, bitmap.height)

        val midY = (top + bottom) / 2
        val sampleCols = 32
        var filledCols = 0
        val hsv = FloatArray(3)

        for (i in 0 until sampleCols) {
            val px = (left + ((right - left) * i) / sampleCols).coerceIn(0, bitmap.width - 1)
            val color = bitmap.getPixel(px, midY)
            Color.colorToHSV(color, hsv)
            val sat = hsv[1]
            val valBright = hsv[2]
            // BSS capacity bar fills with warm yellow/orange/red/green/white-bright saturation vs dark empty background
            if (valBright > 0.48f && sat > 0.35f) {
                filledCols++
            } else {
                break
            }
        }
        return ((filledCols * 100f) / sampleCols).toInt().coerceIn(0, 100)
    }

    private fun detectPriorityTokens(
        bitmap: Bitmap,
        playArea: ScreenRegion
    ): Triple<Int, ScreenPoint?, String> {
        val startX = (playArea.x * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val endX = ((playArea.x + playArea.width) * bitmap.width).toInt().coerceIn(startX + 1, bitmap.width)
        val startY = (playArea.y * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val endY = ((playArea.y + playArea.height) * bitmap.height).toInt().coerceIn(startY + 1, bitmap.height)

        val stepX = ((endX - startX) / 28).coerceAtLeast(4)
        val stepY = ((endY - startY) / 20).coerceAtLeast(4)
        val hsv = FloatArray(3)

        var count = 0
        var bestScore = -1f
        var bestPoint: ScreenPoint? = null
        var bestType = "NONE"

        val centerX = bitmap.width * 0.5f
        val centerY = bitmap.height * 0.5f

        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                val pixel = bitmap.getPixel(x, y)
                Color.colorToHSV(pixel, hsv)
                val hue = hsv[0]
                val sat = hsv[1]
                val v = hsv[2]

                if (sat > 0.72f && v > 0.80f) {
                    val tokenType = when {
                        hue in 175f..215f -> "LINK"
                        hue in 285f..355f || hue in 0f..14f -> "MYTHIC"
                        hue in 38f..62f -> "ABILITY"
                        hue in 95f..150f -> "HASTE"
                        else -> "NONE"
                    }
                    if (tokenType != "NONE") {
                        count++
                        val distNorm = (abs(x - centerX) + abs(y - centerY)) / bitmap.width.toFloat()
                        val priorityBonus = when (tokenType) {
                            "LINK" -> 2.4f
                            "MYTHIC" -> 2.2f
                            "ABILITY" -> 1.5f
                            else -> 1.0f
                        }
                        val score = priorityBonus - distNorm
                        if (score > bestScore) {
                            bestScore = score
                            bestPoint = ScreenPoint(x.toFloat() / bitmap.width, y.toFloat() / bitmap.height)
                            bestType = tokenType
                        }
                    }
                }
                x += stepX
            }
            y += stepY
        }

        return Triple((count / 4).coerceAtMost(24), bestPoint, bestType)
    }

    private fun estimateOpticalPerimeterDrift(
        bitmap: Bitmap,
        playArea: ScreenRegion
    ): Pair<Float, Float> {
        val leftX = (playArea.x * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val rightX = ((playArea.x + playArea.width) * bitmap.width).toInt().coerceIn(leftX + 1, bitmap.width - 1)
        val topY = (playArea.y * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val bottomY = ((playArea.y + playArea.height) * bitmap.height).toInt().coerceIn(topY + 1, bitmap.height - 1)
        val midX = (leftX + rightX) / 2
        val midY = (topY + bottomY) / 2

        val leftLuma = Color.luminance(bitmap.getPixel(leftX, midY))
        val rightLuma = Color.luminance(bitmap.getPixel(rightX, midY))
        val topLuma = Color.luminance(bitmap.getPixel(midX, topY))
        val bottomLuma = Color.luminance(bitmap.getPixel(midX, bottomY))

        val dx = ((rightLuma - leftLuma) * 14f).coerceIn(-12f, 12f)
        val dy = ((bottomLuma - topLuma) * 14f).coerceIn(-12f, 12f)
        return dx to dy
    }

    private fun detectSproutOrPuffshroomAura(
        bitmap: Bitmap,
        playArea: ScreenRegion
    ): Pair<Boolean, String> {
        val startX = (playArea.x * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val endX = ((playArea.x + playArea.width) * bitmap.width).toInt().coerceIn(startX + 1, bitmap.width)
        val startY = (playArea.y * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val endY = ((playArea.y + playArea.height) * bitmap.height).toInt().coerceIn(startY + 1, bitmap.height)

        val stepX = ((endX - startX) / 22).coerceAtLeast(5)
        val stepY = ((endY - startY) / 16).coerceAtLeast(5)
        val hsv = FloatArray(3)
        var sproutGoldGreenHits = 0
        var puffshroomVioletHits = 0

        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                Color.colorToHSV(bitmap.getPixel(x, y), hsv)
                val hue = hsv[0]
                val sat = hsv[1]
                val v = hsv[2]
                if (sat > 0.68f && v > 0.72f) {
                    if (hue in 68f..96f) {
                        sproutGoldGreenHits++
                    } else if (hue in 262f..292f) {
                        puffshroomVioletHits++
                    }
                }
                x += stepX
            }
            y += stepY
        }

        return when {
            puffshroomVioletHits >= 7 -> true to "HSV: Puffshroom Spores"
            sproutGoldGreenHits >= 8 -> true to "HSV: Sprout Aura"
            else -> false to ""
        }
    }

    private fun runOcrChecks(bitmap: Bitmap, cal: DeviceCalibration) {
        // 1. Reconnect / Disconnect Dialog Region OCR
        val reconnCrop = safeCrop(bitmap, cal.reconnectDialogRegion)
        if (reconnCrop != null) {
            textRecognizer.process(InputImage.fromBitmap(reconnCrop, 0))
                .addOnSuccessListener { visionText ->
                    val raw = visionText.text
                    val lower = raw.lowercase()
                    val disconnected = lower.contains("disconnected") ||
                        lower.contains("reconnect") ||
                        lower.contains("error code") ||
                        lower.contains("lost connection")
                    _visionState.update { it.copy(disconnectDetected = disconnected) }
                }
                .addOnCompleteListener {
                    if (!reconnCrop.isRecycled) reconnCrop.recycle()
                }
        }

        // 2. Quest Tracker + Rare Event Banner OCR
        val questCrop = safeCrop(bitmap, cal.questTrackerRegion)
        if (questCrop != null) {
            textRecognizer.process(InputImage.fromBitmap(questCrop, 0))
                .addOnSuccessListener { visionText ->
                    val raw = visionText.text.trim()
                    if (raw.isNotEmpty()) {
                        val lower = raw.lowercase()
                        val complete = lower.contains("complete") || lower.contains("claim") || lower.contains("talk to")
                        val detectedField = MacroCatalog.fields.firstOrNull { field ->
                            val shortName = field.substringBefore(" ").lowercase()
                            lower.contains(shortName)
                        }
                        val rareKeyword = listOf("sprout", "puffshroom", "gummy", "mythic", "legendary", "festive")
                            .firstOrNull { lower.contains(it) }
                        _visionState.update {
                            val ocrLabel = rareKeyword?.let { kw -> "OCR: ${kw.replaceFirstChar { c -> c.uppercase() }}" } ?: ""
                            it.copy(
                                questTextDetected = raw.lines().take(2).joinToString(" • ").take(80),
                                questCompleteDetected = complete,
                                detectedFieldFromOcr = detectedField,
                                sproutOrPuffDetected = rareKeyword != null || it.sproutOrPuffDetected,
                                rareEventLabel = if (ocrLabel.isNotEmpty()) ocrLabel else it.rareEventLabel
                            )
                        }
                    }
                }
                .addOnCompleteListener {
                    if (!questCrop.isRecycled) questCrop.recycle()
                }
        }

        // 3. Direct Top-Left Honey Counter OCR Reader
        val honeyCrop = safeCrop(bitmap, cal.honeyCounterRegion)
        if (honeyCrop != null) {
            textRecognizer.process(InputImage.fromBitmap(honeyCrop, 0))
                .addOnSuccessListener { visionText ->
                    val raw = visionText.text.trim()
                    if (raw.isNotEmpty()) {
                        val parsed = parseBssHoneyCounter(raw)
                        if (parsed != null) {
                            _visionState.update {
                                it.copy(
                                    honeyCounterOcrRaw = raw.lines().firstOrNull()?.take(24) ?: raw.take(24),
                                    honeyTotalFromOcr = parsed,
                                    honeyOcrRateActive = true
                                )
                            }
                        }
                    }
                }
                .addOnCompleteListener {
                    if (!honeyCrop.isRecycled) honeyCrop.recycle()
                }
        }
    }

    internal fun parseBssHoneyCounter(raw: String): Long? {
        val cleaned = raw
            .replace("O", "0")
            .replace("o", "0")
            .replace("l", "1")
            .replace("I", "1")
            .replace(" ", "")
        val suffixMatch = Regex("""(\d+(?:[.,]\d+)?)\s*([KMBT]|Qa)?""", RegexOption.IGNORE_CASE).find(cleaned)
            ?: return null
        val numberStr = suffixMatch.groupValues[1]
        val suffix = suffixMatch.groupValues[2].uppercase()

        if (suffix.isNotEmpty()) {
            val valDouble = numberStr.replace(",", ".").toDoubleOrNull() ?: return null
            val mult = when (suffix) {
                "K" -> 1_000.0
                "M" -> 1_000_000.0
                "B" -> 1_000_000_000.0
                "T" -> 1_000_000_000_000.0
                "QA" -> 1_000_000_000_000_000.0
                else -> 1.0
            }
            return (valDouble * mult).toLong().takeIf { it > 0L }
        }
        val digitsOnly = cleaned.filter { it.isDigit() }
        return digitsOnly.toLongOrNull()?.takeIf { it >= 100L }
    }

    private fun safeCrop(source: Bitmap, region: ScreenRegion): Bitmap? {
        return try {
            val x = (region.x * source.width).toInt().coerceIn(0, (source.width - 4).coerceAtLeast(0))
            val y = (region.y * source.height).toInt().coerceIn(0, (source.height - 4).coerceAtLeast(0))
            val w = (region.width * source.width).toInt().coerceIn(2, (source.width - x).coerceAtLeast(2))
            val h = (region.height * source.height).toInt().coerceIn(2, (source.height - y).coerceAtLeast(2))
            if (x + w <= source.width && y + h <= source.height) {
                Bitmap.createBitmap(source, x, y, w, h)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
