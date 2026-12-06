package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HoneyMacroColorScheme = darkColorScheme(
    primary = HoneyGold,
    onPrimary = EspressoDeepest,
    primaryContainer = BronzeSubtleBg,
    onPrimaryContainer = HoneyGlow,
    secondary = BronzePrimary,
    onSecondary = EspressoDeepest,
    secondaryContainer = EspressoElevated,
    onSecondaryContainer = BronzeBright,
    tertiary = CyanDrift,
    onTertiary = EspressoDeepest,
    background = EspressoObsidian,
    onBackground = CreamPrimary,
    surface = EspressoSurface,
    onSurface = CreamPrimary,
    surfaceVariant = EspressoCard,
    onSurfaceVariant = CreamSecondary,
    outline = BronzePrimary,
    outlineVariant = BronzeDark,
    error = CoralAlert,
    onError = EspressoDeepest
)

val HoneyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HoneyMacroTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HoneyMacroColorScheme,
        typography = HoneyTypography,
        shapes = HoneyShapes,
        content = content
    )
}
