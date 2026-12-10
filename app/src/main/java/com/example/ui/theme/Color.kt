package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Refined espresso + champagne palette: dark surfaces, restrained warm accents.
val EspressoObsidian = Color(0xFF0C0906)
val EspressoSurface = Color(0xFF15100B)
val EspressoCard = Color(0xFF1D160F)
val EspressoElevated = Color(0xFF282016)
val EspressoDeepest = Color(0xFF080604)

val BronzeBright = Color(0xFFD9A66A)
val BronzePrimary = Color(0xFFB77A3C)
val BronzeRich = Color(0xFF8F5928)
val BronzeDark = Color(0xFF59402A)
val BronzeSubtleBg = Color(0xFF2A2118)

val HoneyGold = Color(0xFFEAB94F)
val HoneyGlow = Color(0xFFFFD987)
val HoneyDark = Color(0xFF91651D)

val CreamPrimary = Color(0xFFF5EEE4)
val CreamSecondary = Color(0xFFCBBBA7)
val CreamMuted = Color(0xFF8F806F)

val EmeraldSafe = Color(0xFF56C98A)
val CyanDrift = Color(0xFF55B8D8)
val CoralAlert = Color(0xFFE77965)
val VioletScript = Color(0xFFB18ADB)

val BronzeOutlineBrush = Brush.linearGradient(
    colors = listOf(
        BronzeDark.copy(alpha = 0.72f),
        BronzePrimary.copy(alpha = 0.62f)
    )
)

val HoneyShimmerBrush = Brush.linearGradient(
    colors = listOf(
        HoneyGlow,
        HoneyGold,
        BronzePrimary
    )
)
