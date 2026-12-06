package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.MacroEngine
import com.example.model.MacroRuntimeState
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.BronzeDark
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.CyanDrift
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EspressoDeepest
import com.example.ui.theme.EspressoElevated
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VioletScript

enum class HomeGraphTab(val label: String) {
    HONEY_RATE("Honey/Hr"),
    TOTAL_HONEY("Total Made"),
    BAG_WAVE("Bag % Wave"),
    TOKENS("Tokens")
}

@Composable
fun HomePerformanceGraphsCard(
    runtimeState: MacroRuntimeState,
    bagThresholdPercent: Int,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(HomeGraphTab.HONEY_RATE) }

    val primarySeries: List<Long> = when (selectedTab) {
        HomeGraphTab.HONEY_RATE -> runtimeState.sparklineRates
        HomeGraphTab.TOTAL_HONEY -> runtimeState.honeyEarnedHistory
        HomeGraphTab.BAG_WAVE -> runtimeState.bagFillHistory.map { it.toLong() }
        HomeGraphTab.TOKENS -> runtimeState.tokensHistory
    }

    val accentColor = when (selectedTab) {
        HomeGraphTab.HONEY_RATE -> HoneyGlow
        HomeGraphTab.TOTAL_HONEY -> EmeraldSafe
        HomeGraphTab.BAG_WAVE -> CyanDrift
        HomeGraphTab.TOKENS -> HoneyGold
    }

    val peakValue = primarySeries.maxOrNull() ?: 0L
    val currentValue = primarySeries.lastOrNull() ?: 0L
    val avgValue = if (primarySeries.isNotEmpty()) primarySeries.sum() / primarySeries.size else 0L

    fun formatMetric(v: Long): String = when (selectedTab) {
        HomeGraphTab.BAG_WAVE -> "$v%"
        HomeGraphTab.TOKENS -> v.toString()
        else -> MacroEngine.formatCompactNumber(v)
    }

    BronzePanelCard(
        highlighted = true,
        modifier = modifier.testTag("home_graphs_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShowChart,
                    contentDescription = "Live performance graphs",
                    tint = HoneyGlow
                )
                Column {
                    Text(
                        text = "LIVE FARM & HONEY GRAPHS",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright
                    )
                    Text(
                        text = when (selectedTab) {
                            HomeGraphTab.HONEY_RATE -> "${formatMetric(currentValue)}/hr pace"
                            HomeGraphTab.TOTAL_HONEY -> "${formatMetric(currentValue)} total honey"
                            HomeGraphTab.BAG_WAVE -> "$currentValue% bag (convert @ $bagThresholdPercent%)"
                            HomeGraphTab.TOKENS -> "$currentValue tokens collected"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = CreamPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BronzeOutlinedButton(
                onClick = onOpenAnalytics,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("home_open_analytics_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Analytics,
                    contentDescription = "Open full analytics",
                    tint = HoneyGlow,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("History", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Graph Selector Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            HomeGraphTab.entries.forEach { tab ->
                BronzeChipButton(
                    label = tab.label,
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    testTag = "home_graph_tab_${tab.name.lowercase()}"
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Main Interactive Area Chart
        MetricAreaChartCanvas(
            values = primarySeries,
            lineColor = accentColor,
            fixedMax = if (selectedTab == HomeGraphTab.BAG_WAVE) 100L else null,
            thresholdLineValue = if (selectedTab == HomeGraphTab.BAG_WAVE) bagThresholdPercent.toLong() else null,
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
        )

        Spacer(Modifier.height(8.dp))

        // Current / Peak / Avg Readouts
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MonoStatChip(
                label = "Now",
                value = formatMetric(currentValue),
                accent = accentColor,
                modifier = Modifier.weight(1f)
            )
            MonoStatChip(
                label = "Peak",
                value = formatMetric(peakValue),
                accent = HoneyGlow,
                modifier = Modifier.weight(1f)
            )
            MonoStatChip(
                label = "Avg",
                value = formatMetric(avgValue),
                accent = CreamSecondary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        // Dual Mini Charts Row (Total Honey vs Bag Wave)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MiniChartTile(
                title = "Total Honey",
                valueText = MacroEngine.formatCompactNumber(runtimeState.honeyEarned),
                values = runtimeState.honeyEarnedHistory,
                color = EmeraldSafe,
                fixedMax = null,
                modifier = Modifier.weight(1f)
            )
            MiniChartTile(
                title = "Backpack Wave",
                valueText = "${runtimeState.bagFillPercent}% (${runtimeState.conversionsCompleted}x)",
                values = runtimeState.bagFillHistory.map { it.toLong() },
                color = CyanDrift,
                fixedMax = 100L,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        // Multi-Stat Breakdown Bar Graph
        Text(
            text = "SESSION ACTIVITY BREAKDOWN",
            style = MaterialTheme.typography.labelSmall,
            color = BronzeBright
        )
        Spacer(Modifier.height(6.dp))
        SessionBreakdownBarGraph(runtimeState = runtimeState)
    }
}

@Composable
fun MetricAreaChartCanvas(
    values: List<Long>,
    lineColor: Color,
    fixedMax: Long? = null,
    thresholdLineValue: Long? = null,
    modifier: Modifier = Modifier
) {
    val safeValues = if (values.size < 2) listOf(0L, 0L) else values
    val maxVal = (fixedMax ?: (safeValues.maxOrNull() ?: 1L)).coerceAtLeast(1L).toFloat()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(EspressoDeepest)
            .border(1.dp, BronzeDark.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val stepX = w / (safeValues.size - 1).coerceAtLeast(1)

            // Reference horizontal gridlines
            listOf(0.25f, 0.5f, 0.75f).forEach { ratio ->
                drawLine(
                    color = BronzeDark.copy(alpha = 0.35f),
                    start = Offset(0f, h * ratio),
                    end = Offset(w, h * ratio),
                    strokeWidth = 1f
                )
            }

            // Optional convert threshold dashed line
            if (thresholdLineValue != null) {
                val normT = (thresholdLineValue.toFloat() / maxVal).coerceIn(0f, 1f)
                val yT = h - (normT * h * 0.84f) - h * 0.08f
                drawLine(
                    color = CoralAlert.copy(alpha = 0.75f),
                    start = Offset(0f, yT),
                    end = Offset(w, yT),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }

            val linePath = Path()
            val fillPath = Path()
            safeValues.forEachIndexed { index, v ->
                val x = index * stepX
                val normalized = (v.toFloat() / maxVal).coerceIn(0f, 1f)
                val y = h - (normalized * h * 0.84f) - h * 0.08f
                if (index == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (index == safeValues.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.38f),
                        lineColor.copy(alpha = 0.03f)
                    )
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Plot subtle point markers
            safeValues.forEachIndexed { index, v ->
                if (index % 3 == 0 || index == safeValues.lastIndex) {
                    val x = index * stepX
                    val norm = (v.toFloat() / maxVal).coerceIn(0f, 1f)
                    val y = h - (norm * h * 0.84f) - h * 0.08f
                    drawCircle(
                        color = lineColor.copy(alpha = if (index == safeValues.lastIndex) 0.35f else 0.7f),
                        radius = if (index == safeValues.lastIndex) 8.dp.toPx() else 2.5.dp.toPx(),
                        center = Offset(x, y)
                    )
                    if (index == safeValues.lastIndex) {
                        drawCircle(
                            color = lineColor,
                            radius = 4.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniChartTile(
    title: String,
    valueText: String,
    values: List<Long>,
    color: Color,
    fixedMax: Long?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EspressoDeepest.copy(alpha = 0.75f))
            .border(1.dp, BronzeDark.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = CreamMuted,
            maxLines = 1
        )
        Text(
            text = valueText,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MetricAreaChartCanvas(
            values = values,
            lineColor = color,
            fixedMax = fixedMax,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        )
    }
}

private data class BreakdownBarStat(
    val label: String,
    val count: Long,
    val color: Color
)

@Composable
private fun SessionBreakdownBarGraph(runtimeState: MacroRuntimeState) {
    val stats = listOf(
        BreakdownBarStat("Tokens", runtimeState.tokensCollected, HoneyGold),
        BreakdownBarStat("Converts", runtimeState.conversionsCompleted, HoneyGlow),
        BreakdownBarStat("Quests", runtimeState.questsCompleted, VioletScript),
        BreakdownBarStat("Upgrades", runtimeState.upgradesPerformed, EmeraldSafe),
        BreakdownBarStat("Drift Fixes", runtimeState.driftCorrections, CyanDrift),
        BreakdownBarStat("Reconnects", runtimeState.reconnectCount, CoralAlert)
    )
    val maxCount = (stats.maxOfOrNull { it.count } ?: 1L).coerceAtLeast(1L).toFloat()

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(EspressoDeepest.copy(alpha = 0.72f))
            .border(1.dp, BronzeDark.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        stats.forEach { item ->
            val fraction = (item.count.toFloat() / maxCount).coerceIn(0.03f, 1f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = CreamSecondary,
                    modifier = Modifier.width(68.dp),
                    maxLines = 1
                )
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                ) {
                    drawRoundRect(
                        color = EspressoElevated,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    drawRoundRect(
                        color = item.color,
                        topLeft = Offset.Zero,
                        size = Size(width = size.width * fraction, height = size.height),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
                Text(
                    text = item.count.toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                    color = item.color,
                    modifier = Modifier.width(34.dp)
                )
            }
        }
    }
}
