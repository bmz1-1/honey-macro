package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Honey & Bronze Luxury Gaming Palette
val EspressoObsidian = Color(0xFF100B06)
val EspressoSurface = Color(0xFF1A130B)
val EspressoCard = Color(0xFF23190E)
val EspressoElevated = Color(0xFF2E2113)
val EspressoDeepest = Color(0xFF0A0704)

val BronzeBright = Color(0xFFE5A663)
val BronzePrimary = Color(0xFFCD7F32)
val BronzeRich = Color(0xFFA66121)
val BronzeDark = Color(0xFF703E12)
val BronzeSubtleBg = Color(0xFF2B1D10)

val HoneyGold = Color(0xFFF5B82E)
val HoneyGlow = Color(0xFFFFD86B)
val HoneyDark = Color(0xFF9E6B0B)

val CreamPrimary = Color(0xFFF9EFE2)
val CreamSecondary = Color(0xFFD5C1A8)
val CreamMuted = Color(0xFF9C876E)

val EmeraldSafe = Color(0xFF4ADE80)
val CyanDrift = Color(0xFF38BDF8)
val CoralAlert = Color(0xFFFF6B57)
val VioletScript = Color(0xFFC084FC)

val BronzeOutlineBrush = Brush.linearGradient(
    colors = listOf(
        BronzeBright,
        HoneyGold,
        HoneyGlow,
        BronzePrimary,
        HoneyGold
    )
)

val HoneyShimmerBrush = Brush.linearGradient(
    colors = listOf(
        HoneyGlow,
        HoneyGold,
        BronzePrimary
    )
)
