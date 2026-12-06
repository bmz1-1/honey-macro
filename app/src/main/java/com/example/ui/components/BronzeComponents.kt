package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.BronzeDark
import com.example.ui.theme.BronzeOutlineBrush
import com.example.ui.theme.BronzePrimary
import com.example.ui.theme.BronzeSubtleBg
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.CyanDrift
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EspressoCard
import com.example.ui.theme.EspressoDeepest
import com.example.ui.theme.EspressoElevated
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily

val HoneycombShape: Shape = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply {
            moveTo(size.width * 0.20f, 0f)
            lineTo(size.width * 0.80f, 0f)
            lineTo(size.width, size.height * 0.50f)
            lineTo(size.width * 0.80f, size.height)
            lineTo(size.width * 0.20f, size.height)
            lineTo(0f, size.height * 0.50f)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun BronzePrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = BronzeSubtleBg,
    contentColor: Color = HoneyGlow,
    borderWidth: Dp = 1.75.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = HoneycombShape,
        border = BorderStroke(borderWidth, BronzeOutlineBrush),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = EspressoCard.copy(alpha = 0.55f),
            disabledContentColor = CreamMuted
        ),
        contentPadding = contentPadding,
        modifier = modifier.minimumInteractiveComponentSize(),
        content = content
    )
}

@Composable
fun BronzeAccentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = HoneyGold,
    contentColor: Color = EspressoDeepest,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = HoneycombShape,
        border = BorderStroke(2.dp, BronzeOutlineBrush),
        colors = ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = contentColor,
            disabledContainerColor = BronzeDark.copy(alpha = 0.4f),
            disabledContentColor = CreamMuted
        ),
        contentPadding = contentPadding,
        modifier = modifier.minimumInteractiveComponentSize(),
        content = content
    )
}

@Composable
fun BronzeOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = EspressoCard,
    contentColor: Color = CreamPrimary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = HoneycombShape,
        border = BorderStroke(1.5.dp, BronzeOutlineBrush),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = contentPadding,
        modifier = modifier.minimumInteractiveComponentSize(),
        content = content
    )
}

@Composable
fun BronzeChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val shape = HoneycombShape
    val bg = if (selected) BronzeSubtleBg else EspressoCard
    val borderColor = if (selected) BronzeOutlineBrush else Brush.linearGradient(listOf(BronzeDark, BronzePrimary.copy(alpha = 0.55f)))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.75.dp else 1.dp, borderColor, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) HoneyGlow else BronzeBright,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) HoneyGlow else CreamSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BronzeIconActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = HoneyGlow,
    containerColor: Color = EspressoElevated,
    size: Dp = 44.dp
) {
    Surface(
        onClick = onClick,
        shape = HoneycombShape,
        color = containerColor,
        border = BorderStroke(1.5.dp, BronzeOutlineBrush),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun BronzePanelCard(
    modifier: Modifier = Modifier,
    containerColor: Color = EspressoCard,
    highlighted: Boolean = false,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        tonalElevation = if (highlighted) 4.dp else 1.dp,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            brush = if (highlighted) {
                BronzeOutlineBrush
            } else {
                Brush.linearGradient(listOf(BronzeDark.copy(alpha = 0.85f), BronzePrimary.copy(alpha = 0.45f)))
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content
        )
    }
}

@Composable
fun StatusPillBadge(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, BronzePrimary.copy(alpha = 0.7f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AntiDriftRadarCanvas(
    driftOffsetX: Float,
    driftOffsetY: Float,
    sensitivity: Long,
    antiDriftEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(EspressoDeepest)
            .border(1.25.dp, BronzeOutlineBrush, RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension * 0.44f

            // Concentric bronze radar rings
            listOf(1f, 0.66f, 0.33f).forEach { factor ->
                drawCircle(
                    color = BronzePrimary.copy(alpha = 0.28f),
                    radius = maxR * factor,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5f)
                )
            }

            // Crosshair axes
            drawLine(
                color = BronzeDark.copy(alpha = 0.55f),
                start = Offset(cx - maxR, cy),
                end = Offset(cx + maxR, cy),
                strokeWidth = 1.2f
            )
            drawLine(
                color = BronzeDark.copy(alpha = 0.55f),
                start = Offset(cx, cy - maxR),
                end = Offset(cx, cy + maxR),
                strokeWidth = 1.2f
            )

            // Safe lock zone ring based on sensitivity
            val lockFraction = (1f - (sensitivity.coerceIn(1L, 100L) / 130f)).coerceIn(0.2f, 0.85f)
            drawCircle(
                color = if (antiDriftEnabled) CyanDrift.copy(alpha = 0.22f) else CreamMuted.copy(alpha = 0.1f),
                radius = maxR * lockFraction,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = if (antiDriftEnabled) CyanDrift else CreamMuted,
                radius = maxR * lockFraction,
                center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )

            // Drift vector line and marker
            val normX = (driftOffsetX / 12f).coerceIn(-1f, 1f) * maxR * 0.85f
            val normY = (driftOffsetY / 12f).coerceIn(-1f, 1f) * maxR * 0.85f
            val dotPos = Offset(cx + normX, cy + normY)

            drawLine(
                color = HoneyGold,
                start = Offset(cx, cy),
                end = dotPos,
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = EmeraldSafe,
                radius = 5.dp.toPx(),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = HoneyGlow,
                radius = 6.dp.toPx(),
                center = dotPos
            )
        }
    }
}

@Composable
fun HoneyRateSparkline(
    rates: List<Long>,
    modifier: Modifier = Modifier
) {
    val safeRates = if (rates.size < 2) listOf(0L, 0L) else rates
    val maxVal = (safeRates.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(EspressoDeepest)
            .border(1.dp, BronzeDark.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val stepX = w / (safeRates.size - 1).coerceAtLeast(1)

            // Subtle horizontal gridlines
            listOf(0.25f, 0.5f, 0.75f).forEach { ratio ->
                drawLine(
                    color = BronzeDark.copy(alpha = 0.35f),
                    start = Offset(0f, h * ratio),
                    end = Offset(w, h * ratio),
                    strokeWidth = 1f
                )
            }

            val linePath = Path()
            val fillPath = Path()
            safeRates.forEachIndexed { index, rate ->
                val x = index * stepX
                val normalized = (rate.toFloat() / maxVal).coerceIn(0f, 1f)
                val y = h - (normalized * h * 0.84f) - h * 0.08f
                if (index == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (index == safeRates.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        HoneyGold.copy(alpha = 0.38f),
                        BronzePrimary.copy(alpha = 0.04f)
                    )
                )
            )
            drawPath(
                path = linePath,
                color = HoneyGlow,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Latest point beacon
            val lastNorm = (safeRates.last().toFloat() / maxVal).coerceIn(0f, 1f)
            val lastY = h - (lastNorm * h * 0.84f) - h * 0.08f
            drawCircle(
                color = HoneyGold.copy(alpha = 0.35f),
                radius = 9.dp.toPx(),
                center = Offset(w, lastY)
            )
            drawCircle(
                color = HoneyGlow,
                radius = 4.dp.toPx(),
                center = Offset(w, lastY)
            )
        }
    }
}

@Composable
fun MonoStatChip(
    label: String,
    value: String,
    accent: Color = HoneyGlow,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EspressoDeepest.copy(alpha = 0.72f))
            .border(1.dp, BronzeDark.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = CreamMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
