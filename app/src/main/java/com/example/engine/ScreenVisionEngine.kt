package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.DeviceCalibration
import com.example.model.MacroCatalog
import com.example.model.MacroProfile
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
    private var activeProfileForOcr = MacroProfile()

    @Volatile
    private var chatWatchKeyword: String = ""

    @Volatile
    private var lastOcrTimestampMs = 0L

    @Volatile
    var visionFrameIntervalMs: Long = 480L

    internal fun nextAdaptiveVisionInterval(currentIntervalMs: Long, processingMs: Long): Long {
        val next = when {
            processingMs > 350L -> currentIntervalMs + 120L
            processingMs > 220L -> currentIntervalMs + 60L
            processingMs < 90L -> currentIntervalMs - 20L
            else -> currentIntervalMs
        }
        return next.coerceIn(350L, 1_200L)
    }

    private var previousFingerprint: FloatArray? = null
    private var frozenSinceMs: Long = 0L
    private var nightConsecutiveFrames: Int = 0
    private val quadrantHeat = FloatArray(4) // 0=NW, 1=NE, 2=SE, 3=SW

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    fun updateCalibration(calibration: DeviceCalibration) {
        currentCalibration = calibration
    }

    fun updateActiveProfile(profile: MacroProfile) {
        activeProfileForOcr = profile
    }

    fun updateChatWatchKeyword(keyword: String) {
        chatWatchKeyword = keyword.trim()
    }

    fun setProjectionActive(active: Boolean) {
        if (!active) {
            previousFingerprint = null
            frozenSinceMs = 0L
            nightConsecutiveFrames = 0
            quadrantHeat.fill(0f)
        }
        _visionState.update {
            if (active) {
                it.copy(projectionActive = true)
            } else {
                VisionTelemetryState(projectionActive = false)
            }
        }
    }

    fun processCapturedBitmap(bitmap: Bitmap) {
        // ImageReader can deliver a frame while projection is being torn down.
        // Ignore invalid/recycled frames rather than allowing a vision crash.
        if (bitmap.isRecycled || bitmap.width < 2 || bitmap.height < 2) return
        val startMs = System.currentTimeMillis()
        val cal = currentCalibration

        val bagPercent = analyzeBackpackFillPercent(bitmap, cal.backpackBarRegion)
        val (tokenCount, nearestToken, tokenType, hottestQuad) = detectPriorityTokensAndHeatmap(bitmap, cal.playAreaRegion)
        val heatTotal = quadrantHeat.sum().coerceAtLeast(1f)
        val quadrantActivity = quadrantHeat.map { (it / heatTotal).coerceIn(0f, 1f) }
        val (driftX, driftY) = estimateOpticalPerimeterDrift(bitmap, cal.playAreaRegion)
        val (hsvRareDetected, hsvRareLabel) = detectSproutOrPuffshroomAura(bitmap, cal.playAreaRegion)
        val nightNow = detectNightSky(bitmap)
        val sprinklerPos = detectSprinklerAnchor(bitmap, cal.playAreaRegion)
        val frozenSec = updateFrozenWatchdog(bitmap, cal.playAreaRegion, startMs)

        val processingMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        visionFrameIntervalMs = nextAdaptiveVisionInterval(visionFrameIntervalMs, processingMs)

        _visionState.update {
            val ocrRareActive = it.rareEventLabel.startsWith("OCR:", ignoreCase = true)
            val ocrOrHsvRare = hsvRareDetected || ocrRareActive
            val resolvedLabel = when {
                hsvRareDetected -> hsvRareLabel
                ocrRareActive -> it.rareEventLabel
                else -> ""
            }
            it.copy(
                projectionActive = true,
                lastFrameCapturedAtMs = startMs,
                screenWidthPx = bitmap.width,
                screenHeightPx = bitmap.height,
                backpackFillPercent = bagPercent,
                detectedTokenCount = tokenCount,
                nearestTokenNormalized = nearestToken,
                nearestTokenType = tokenType,
                opticalDriftVectorX = driftX,
                opticalDriftVectorY = driftY,
                sproutOrPuffDetected = ocrOrHsvRare,
                rareEventLabel = resolvedLabel,
                nightDetected = nightNow,
                sprinklerAnchorNormalized = sprinklerPos,
                hottestPlayQuadrant = hottestQuad,
                quadrantActivity = quadrantActivity,
                screenFrozenSeconds = frozenSec,
                screenFrozenDetected = frozenSec >= 45,
                lastFrameProcessedMs = processingMs
            )
        }

        // Run on-device ML Kit OCR every ~1.4 seconds for Reconnect, Quest, Honey, Bag, Prompt, Chat, Upgrades
        val now = System.currentTimeMillis()
        if (now - lastOcrTimestampMs >= 1400L) {
            lastOcrTimestampMs = now
            runOcrChecks(bitmap, cal)
        }
    }

    private fun updateFrozenWatchdog(bitmap: Bitmap, playArea: ScreenRegion, nowMs: Long): Int {
        val fp = FloatArray(16)
        var idx = 0
        for (ry in 0 until 4) {
            val ny = (playArea.y + playArea.height * (0.15f + ry * 0.23f)).coerceIn(0.05f, 0.95f)
            val py = (ny * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
            for (rx in 0 until 4) {
                val nx = (playArea.x + playArea.width * (0.15f + rx * 0.23f)).coerceIn(0.05f, 0.95f)
                val px = (nx * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                fp[idx++] = Color.luminance(bitmap.getPixel(px, py))
            }
        }
        val prev = previousFingerprint
        previousFingerprint = fp
        if (prev == null) {
            frozenSinceMs = nowMs
            return 0
        }
        var maxDiff = 0f
        for (i in 0 until 16) {
            val d = abs(fp[i] - prev[i])
            if (d > maxDiff) maxDiff = d
        }
        if (maxDiff < 0.014f) {
            if (frozenSinceMs == 0L) frozenSinceMs = nowMs
            return ((nowMs - frozenSinceMs) / 1000L).toInt().coerceAtLeast(0)
        } else {
            frozenSinceMs = nowMs
            return 0
        }
    }

    private fun detectNightSky(bitmap: Bitmap): Boolean {
        val topY = (bitmap.height * 0.03f).toInt().coerceIn(0, (bitmap.height - 2).coerceAtLeast(0))
        val lowY = (bitmap.height * 0.14f).toInt().coerceIn(topY + 1, bitmap.height - 1)
        val startX = (bitmap.width * 0.22f).toInt().coerceIn(0, (bitmap.width - 2).coerceAtLeast(0))
        val endX = (bitmap.width * 0.78f).toInt().coerceIn(startX + 1, bitmap.width - 1)
        val stepX = ((endX - startX) / 10).coerceAtLeast(6)
        val stepY = ((lowY - topY) / 3).coerceAtLeast(4)

        var darkBlueHits = 0
        var samples = 0
        var y = topY
        while (y <= lowY) {
            var x = startX
            while (x <= endX) {
                val px = bitmap.getPixel(x, y)
                val luma = Color.luminance(px)
                val r = Color.red(px)
                val b = Color.blue(px)
                samples++
                if (luma < 0.27f && b >= r + 6) {
                    darkBlueHits++
                }
                x += stepX
            }
            y += stepY
        }
        val isNightFrame = samples > 0 && darkBlueHits * 100 >= samples * 58
        nightConsecutiveFrames = if (isNightFrame) (nightConsecutiveFrames + 1).coerceAtMost(5) else 0
        return nightConsecutiveFrames >= 3
    }

    private fun detectSprinklerAnchor(bitmap: Bitmap, playArea: ScreenRegion): ScreenPoint? {
        val startX = ((playArea.x + playArea.width * 0.15f) * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val endX = ((playArea.x + playArea.width * 0.85f) * bitmap.width).toInt().coerceIn(startX + 1, bitmap.width)
        val startY = ((playArea.y + playArea.height * 0.15f) * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val endY = ((playArea.y + playArea.height * 0.85f) * bitmap.height).toInt().coerceIn(startY + 1, bitmap.height)
        val stepX = ((endX - startX) / 20).coerceAtLeast(5)
        val stepY = ((endY - startY) / 16).coerceAtLeast(5)
        val hsv = FloatArray(3)
        var sumX = 0f
        var sumY = 0f
        var hits = 0

        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                Color.colorToHSV(bitmap.getPixel(x, y), hsv)
                val hue = hsv[0]
                val sat = hsv[1]
                val v = hsv[2]
                val isSprinklerSpray = (v > 0.90f && sat < 0.22f) || (v > 0.86f && sat in 0.15f..0.52f && hue in 175f..212f)
                if (isSprinklerSpray) {
                    sumX += x.toFloat() / bitmap.width
                    sumY += y.toFloat() / bitmap.height
                    hits++
                }
                x += stepX
            }
            y += stepY
        }
        if (hits < 5) return null
        return ScreenPoint((sumX / hits).coerceIn(0.05f, 0.95f), (sumY / hits).coerceIn(0.05f, 0.95f))
    }

    private fun analyzeBackpackFillPercent(bitmap: Bitmap, region: ScreenRegion): Int {
        val left = (region.x * bitmap.width).toInt().coerceIn(0, (bitmap.width - 2).coerceAtLeast(0))
        val top = (region.y * bitmap.height).toInt().coerceIn(0, (bitmap.height - 2).coerceAtLeast(0))
        val right = ((region.x + region.width) * bitmap.width).toInt().coerceIn(left + 1, bitmap.width)
        val bottom = ((region.y + region.height) * bitmap.height).toInt().coerceIn(top + 1, bitmap.height)

        val rowFractions = listOf(0.28f, 0.50f, 0.72f)
        val sampleCols = 40
        var lastFilledIndex = -1
        var contiguousCount = 0
        val hsv = FloatArray(3)

        for (i in 0 until sampleCols) {
            val px = (left + ((right - left) * i) / sampleCols).coerceIn(0, bitmap.width - 1)
            var colFilled = false
            for (rf in rowFractions) {
                val py = (top + ((bottom - top) * rf).toInt()).coerceIn(top, (bottom - 1).coerceAtLeast(top))
                Color.colorToHSV(bitmap.getPixel(px, py), hsv)
                val sat = hsv[1]
                val valBright = hsv[2]
                if (valBright > 0.46f && sat > 0.34f) {
                    colFilled = true
                    break
                }
            }
            if (colFilled) {
                contiguousCount++
                if (contiguousCount >= 2 || i <= 2) {
                    lastFilledIndex = i
                }
            } else if (i - lastFilledIndex > 4) {
                break
            }
        }
        if (lastFilledIndex < 0) return 0
        return (((lastFilledIndex + 1) * 100f) / sampleCols).toInt().coerceIn(0, 100)
    }

    private data class TokenHeatmapResult(
        val count: Int,
        val nearest: ScreenPoint?,
        val nearestType: String,
        val hottestQuadrant: String
    )

    private fun detectPriorityTokensAndHeatmap(
        bitmap: Bitmap,
        playArea: ScreenRegion
    ): TokenHeatmapResult {
        val startX = (playArea.x * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val endX = ((playArea.x + playArea.width) * bitmap.width).toInt().coerceIn(startX + 1, bitmap.width)
        val startY = (playArea.y * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val endY = ((playArea.y + playArea.height) * bitmap.height).toInt().coerceIn(startY + 1, bitmap.height)

        val stepX = ((endX - startX) / 28).coerceAtLeast(4)
        val stepY = ((endY - startY) / 20).coerceAtLeast(4)
        val hsv = FloatArray(3)

        var count = 0
        var bestScore = Float.NEGATIVE_INFINITY
        var bestPoint: ScreenPoint? = null
        var bestType = "NONE"

        val centerX = (startX + endX) * 0.5f
        val centerY = (startY + endY) * 0.5f

        for (i in 0 until 4) quadrantHeat[i] *= 0.80f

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
                        hue in 175f..242f -> "LINK"
                        hue in 285f..355f || hue in 0f..14f -> "MYTHIC"
                        hue in 38f..62f -> "ABILITY"
                        hue in 95f..150f -> "HASTE"
                        else -> "NONE"
                    }
                    if (tokenType != "NONE") {
                        count++
                        val qIdx = when {
                            x < centerX && y < centerY -> 0 // NW
                            x >= centerX && y < centerY -> 1 // NE
                            x >= centerX && y >= centerY -> 2 // SE
                            else -> 3 // SW
                        }
                        quadrantHeat[qIdx] += 1f

                        val distNorm = (abs(x - bitmap.width * 0.5f) + abs(y - bitmap.height * 0.5f)) / bitmap.width.toFloat()
                        // Keep the heatmap broad, but only nominate pickup targets allowed by the active profile.
                        if (isTokenAllowedByProfile(tokenType, activeProfileForOcr.tokenPriority)) {
                            // Nearest-to-screen-centre allowed target wins; type is no longer given a hidden fixed bias.
                            val score = -distNorm
                            if (score > bestScore) {
                                bestScore = score
                                bestPoint = ScreenPoint(x.toFloat() / bitmap.width, y.toFloat() / bitmap.height)
                                bestType = tokenType
                            }
                        }
                    }
                }
                x += stepX
            }
            y += stepY
        }

        var maxHeatIdx = 0
        var maxHeatVal = 0f
        var totalHeat = 0f
        for (i in 0 until 4) {
            totalHeat += quadrantHeat[i]
            if (quadrantHeat[i] > maxHeatVal) {
                maxHeatVal = quadrantHeat[i]
                maxHeatIdx = i
            }
        }
        val hottestQuad = if (totalHeat < 6f) {
            "CENTER"
        } else {
            when (maxHeatIdx) {
                0 -> "NW"
                1 -> "NE"
                2 -> "SE"
                else -> "SW"
            }
        }

        return TokenHeatmapResult(
            count = (count / 4).coerceAtMost(24),
            nearest = bestPoint,
            nearestType = bestType,
            hottestQuadrant = hottestQuad
        )
    }

    private fun isTokenAllowedByProfile(tokenType: String, priority: String): Boolean {
        return when (priority.uppercase()) {
            "ALL_TOKENS" -> tokenType in setOf("LINK", "MYTHIC", "ABILITY", "HASTE")
            "MYTHIC_PRIORITY" -> tokenType == "MYTHIC"
            "LINK_AND_ABILITY" -> tokenType == "LINK" || tokenType == "ABILITY"
            else -> tokenType == "LINK" || tokenType == "ABILITY"
        }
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

    private val knownBssBeeNames = listOf(
        "Buoyant", "Tadpole", "Fuzzy", "Spicy", "Precise", "Vector",
        "Diamond", "Frosty", "Bubble", "Ninja", "Music", "Commander",
        "Looker", "Bumble", "Cool", "Shocked", "Hasty", "Carpenter",
        "Baby", "Shy", "Riley", "Demon", "Rage", "Rad", "Brave",
        "Lion", "Honey", "Basic", "Tabby", "Gummy", "Festive",
        "Vicious", "Cobalt", "Crimson", "Photon", "Windy", "Bear", "Digital"
    )

    private fun runOcrChecks(bitmap: Bitmap, cal: DeviceCalibration) {
        val profileSnapshot = activeProfileForOcr
        val watchKeywordLower = chatWatchKeyword.lowercase()

        // 1. Center Dialog OCR: Disconnect / Hive Roll / Gifted / Mutation / Amulet / Robo Cards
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

                    val isRollBanner = lower.contains("transformed") ||
                        lower.contains("royal jelly") ||
                        lower.contains("hatched") ||
                        lower.contains("gifted") ||
                        lower.contains("mythic")
                    val matchedBee = if (isRollBanner) {
                        knownBssBeeNames.firstOrNull { lower.contains(it.lowercase()) }
                            ?: if (lower.contains("mythic")) "Mythic" else ""
                    } else {
                        ""
                    }
                    val gifted = isRollBanner && lower.contains("gifted")
                    val becameGifted = lower.contains("became gifted") || lower.contains("now gifted")

                    val mutMatch = if (lower.contains("mutat") || lower.contains("bar") || lower.contains("ability") ||
                        lower.contains("convert") || lower.contains("attack") || lower.contains("gather")
                    ) {
                        when {
                            lower.contains("convert") -> "convert"
                            lower.contains("bar") -> "bar"
                            lower.contains("ability") -> "ability"
                            lower.contains("gather") -> "gather"
                            lower.contains("attack") -> "attack"
                            else -> ""
                        }
                    } else {
                        ""
                    }

                    val amuletRec = MacroCatalog.evaluateAmuletText(raw, profileSnapshot)
                    val roboRec = if (lower.contains("robo") || lower.contains("upgrade") ||
                        lower.contains("challenge") || lower.contains("round ")
                    ) {
                        MacroCatalog.recommendRoboCard(raw, profileSnapshot)
                    } else {
                        ""
                    }

                    _visionState.update {
                        it.copy(
                            disconnectDetected = disconnected,
                            hiveRollBeeDetected = if (matchedBee.isNotEmpty()) matchedBee else "",
                            hiveRollIsGifted = gifted,
                            becameGiftedDetected = becameGifted,
                            mutationDetected = mutMatch,
                            amuletRollRecommendation = amuletRec,
                            roboUpgradeRecommendation = roboRec
                        )
                    }
                }
                .addOnCompleteListener {
                    if (!reconnCrop.isRecycled) reconnCrop.recycle()
                }
        }

        // 2. Quest Tracker + Rare Event Banner + Boost + Puffshroom Chain + Chat Mention OCR
        val questCrop = safeCrop(bitmap, cal.questTrackerRegion)
        if (questCrop != null) {
            textRecognizer.process(InputImage.fromBitmap(questCrop, 0))
                .addOnSuccessListener { visionText ->
                    val raw = visionText.text.trim()
                    val lower = raw.lowercase()
                    val complete = lower.contains("complete") || lower.contains("claim") || lower.contains("talk to")
                    val detectedField = MacroCatalog.fields.firstOrNull { field ->
                        val shortName = field.substringBefore(" ").lowercase()
                        lower.contains(shortName)
                    }
                    val rareKeyword = listOf("sprout", "puffshroom", "gummy", "mythic", "legendary", "festive", "windy", "stick bug")
                        .firstOrNull { lower.contains(it) }
                    val puffField = if (lower.contains("puffshroom")) detectedField else null
                    val windyField = if (lower.contains("windy") || lower.contains("cloud")) {
                        detectedField ?: "Mountain Top Field"
                    } else {
                        null
                    }
                    val stickerText = if (lower.contains("sticker") || lower.contains("found a sticker")) {
                        raw.lines().firstOrNull()?.take(48) ?: "Field Sticker Spotted"
                    } else {
                        ""
                    }
                    val nectarSummary = when {
                        lower.contains("comforting") -> "Comforting"
                        lower.contains("refreshing") -> "Refreshing"
                        lower.contains("satisfying") -> "Satisfying"
                        lower.contains("motivating") -> "Motivating"
                        lower.contains("invigorating") -> "Invigorating"
                        else -> ""
                    }

                    val boostLabel = when {
                        lower.contains("field boost") || lower.contains("x2") || lower.contains("x3") || lower.contains("x4") ->
                            "Field Boost"
                        lower.contains("cloud") || lower.contains("winds") -> "Cloud Winds"
                        lower.contains("super smoothie") -> "Super Smoothie"
                        lower.contains("baby love") -> "Baby Love"
                        lower.contains("festive") -> "Festive Blessing"
                        else -> ""
                    }

                    val hasDefaultChatCue = lower.contains("whisper") ||
                        lower.contains("macro?") ||
                        lower.contains("bot?") ||
                        lower.contains("are you there") ||
                        lower.contains("[team]") ||
                        lower.contains("trade?")
                    val hasCustomCue = watchKeywordLower.isNotBlank() && lower.contains(watchKeywordLower)
                    val chatMention = hasDefaultChatCue || hasCustomCue
                    val chatSnippet = if (chatMention) raw.lines().take(2).joinToString(" ").take(64) else ""

                    _visionState.update {
                        val ocrLabel = rareKeyword?.let { kw -> "OCR: ${kw.replaceFirstChar { c -> c.uppercase() }}" } ?: ""
                        val keepExistingHsv = it.rareEventLabel.isNotEmpty() && !it.rareEventLabel.startsWith("OCR:", ignoreCase = true)
                        val nextRareLabel = when {
                            ocrLabel.isNotEmpty() -> ocrLabel
                            keepExistingHsv -> it.rareEventLabel
                            else -> ""
                        }
                        val nextSproutOrPuff = ocrLabel.isNotEmpty() || keepExistingHsv
                        it.copy(
                            questTextDetected = if (raw.isNotEmpty()) raw.lines().take(2).joinToString(" • ").take(80) else it.questTextDetected,
                            questCompleteDetected = if (raw.isNotEmpty()) complete else it.questCompleteDetected,
                            detectedFieldFromOcr = detectedField ?: it.detectedFieldFromOcr,
                            puffshroomNextField = puffField,
                            windyFieldDetected = windyField,
                            stickerSpottedText = stickerText,
                            nectarOcrSummary = if (nectarSummary.isNotEmpty()) nectarSummary else it.nectarOcrSummary,
                            sproutOrPuffDetected = nextSproutOrPuff,
                            rareEventLabel = nextRareLabel,
                            activeBoostDetected = boostLabel.isNotEmpty(),
                            activeBoostLabel = boostLabel,
                            chatMentionDetected = chatMention,
                            chatAlertSnippet = chatSnippet
                        )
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

        // 4. Calibrated Prompt Button OCR ([E] Talk / Make Honey / Claim / Donate / Blend)
        val promptCrop = safeCrop(bitmap, cal.promptButtonRegion)
        if (promptCrop != null) {
            textRecognizer.process(InputImage.fromBitmap(promptCrop, 0))
                .addOnSuccessListener { visionText ->
                    val lower = visionText.text.lowercase()
                    val prompt = when {
                        lower.contains("make honey") -> "MAKE_HONEY"
                        lower.contains("talk") -> "TALK"
                        lower.contains("claim") || lower.contains("collect") -> "CLAIM"
                        lower.contains("donate") -> "DONATE"
                        lower.contains("blend") || lower.contains("craft") -> "BLEND"
                        else -> ""
                    }
                    _visionState.update { it.copy(promptActionDetected = prompt) }
                }
                .addOnCompleteListener {
                    if (!promptCrop.isRecycled) promptCrop.recycle()
                }
        }

        // 5. Backpack Text Fraction OCR Fallback (Future-Proof UI Mode)
        val bagCrop = safeCrop(bitmap, cal.backpackBarRegion)
        if (bagCrop != null) {
            textRecognizer.process(InputImage.fromBitmap(bagCrop, 0))
                .addOnSuccessListener { visionText ->
                    val frac = parseBackpackFraction(visionText.text)
                    if (frac != null) {
                        _visionState.update {
                            it.copy(
                                backpackOcrFractionText = frac.first,
                                backpackOcrFillPercent = frac.second
                            )
                        }
                    } else {
                        _visionState.update {
                            it.copy(backpackOcrFractionText = "", backpackOcrFillPercent = null)
                        }
                    }
                }
                .addOnCompleteListener {
                    if (!bagCrop.isRecycled) bagCrop.recycle()
                }
        }
    }

    internal fun parseBackpackFraction(raw: String): Pair<String, Int>? {
        val cleaned = raw
            .replace("O", "0")
            .replace("o", "0")
            .replace("l", "1")
            .replace("I", "1")
        val match = Regex("""(\d[\d,.]*\s*(?:Qa|[KMBT])?)\s*/\s*(\d[\d,.]*\s*(?:Qa|[KMBT])?)""", RegexOption.IGNORE_CASE)
            .find(cleaned) ?: return null
        val cur = parseCompactToken(match.groupValues[1]) ?: return null
        val max = parseCompactToken(match.groupValues[2]) ?: return null
        if (max <= 0.0) return null
        val pct = ((cur / max) * 100.0).toInt().coerceIn(0, 100)
        val label = "${match.groupValues[1].trim()}/${match.groupValues[2].trim()}".take(24)
        return label to pct
    }

    private fun parseCompactToken(rawToken: String): Double? {
        val compact = rawToken.replace(" ", "").trim()
        val match = Regex("""(\d+(?:[.,]\d+)?)(Qa|[KMBT])?""", RegexOption.IGNORE_CASE).find(compact)
            ?: return null
        val numStr = match.groupValues[1]
        val suffix = match.groupValues[2].uppercase()
        val normalizedNum = if (suffix.isEmpty()) numStr.replace(",", "") else numStr.replace(",", ".")
        val base = normalizedNum.toDoubleOrNull() ?: return null
        val mult = when (suffix) {
            "K" -> 1_000.0
            "M" -> 1_000_000.0
            "B" -> 1_000_000_000.0
            "T" -> 1_000_000_000_000.0
            "QA" -> 1_000_000_000_000_000.0
            else -> 1.0
        }
        return base * mult
    }

    internal fun parseBssHoneyCounter(raw: String): Long? {
        for (line in raw.lines()) {
            val trimmed = line.trim()
            if (!trimmed.any(Char::isDigit)) continue
            val parsed = parseSingleHoneyLine(trimmed)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseSingleHoneyLine(line: String): Long? {
        val cleaned = line
            .replace("O", "0")
            .replace("o", "0")
            .replace("l", "1")
            .replace("I", "1")
            .replace(" ", "")

        val compactMatch = Regex("""(\d+(?:[.,]\d+)?)(Qa|[KMBT])""", RegexOption.IGNORE_CASE).find(cleaned)
        if (compactMatch != null) {
            val numberStr = compactMatch.groupValues[1]
            val suffix = compactMatch.groupValues[2].uppercase()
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

        val integerMatch = Regex("""\d[\d,]*""").find(cleaned) ?: return null
        val digitsOnly = integerMatch.value.replace(",", "")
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

