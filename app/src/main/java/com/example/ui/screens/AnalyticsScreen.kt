package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.engine.MacroEngine
import com.example.model.MacroRuntimeState
import com.example.model.MacroSession
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.BronzePrimaryButton
import com.example.ui.components.HoneyRateSparkline
import com.example.ui.components.MonoStatChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.CyanDrift
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EspressoDeepest
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VioletScript
import java.text.SimpleDateFormat
import java.util.Locale

private data class FieldPerformanceStat(
    val field: String,
    val sessionCount: Int,
    val totalHoney: Long,
    val avgRate: Long,
    val bestRate: Long
)

@Composable
fun AnalyticsScreen(
    runtimeState: MacroRuntimeState,
    sessions: List<MacroSession>,
    onSaveSnapshot: () -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = SimpleDateFormat("MMM d • HH:mm", Locale.US)
    val clipboard = LocalClipboardManager.current

    val lifetimeHoney = sessions.sumOf { it.honeyEarned } + runtimeState.honeyEarned
    val lifetimeSeconds = sessions.sumOf { it.durationSeconds } + runtimeState.elapsedSeconds
    val peakHourly = maxOf(
        sessions.maxOfOrNull { it.honeyPerHour } ?: 0L,
        runtimeState.bestHoneyPerHour,
        runtimeState.honeyPerHour
    )
    val avgHourly = if (sessions.isNotEmpty()) sessions.sumOf { it.honeyPerHour } / sessions.size else runtimeState.honeyPerHour

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Real-Time Performance Sparkline Card
        item {
            BronzePanelCard(highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "REAL-TIME PERFORMANCE ANALYTICS",
                            style = MaterialTheme.typography.labelSmall,
                            color = BronzeBright
                        )
                        Text(
                            text = "${MacroEngine.formatCompactNumber(runtimeState.honeyPerHour)} / hr",
                            style = MaterialTheme.typography.headlineMedium,
                            color = HoneyGlow
                        )
                    }
                    StatusPillBadge(
                        text = runtimeState.status.label.uppercase(),
                        accentColor = EmeraldSafe
                    )
                }

                Spacer(Modifier.height(10.dp))
                HoneyRateSparkline(
                    rates = runtimeState.sparklineRates,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MonoStatChip(
                        label = "Tokens",
                        value = runtimeState.tokensCollected.toString(),
                        accent = HoneyGold,
                        modifier = Modifier.weight(1f)
                    )
                    MonoStatChip(
                        label = "Quests",
                        value = runtimeState.questsCompleted.toString(),
                        accent = VioletScript,
                        modifier = Modifier.weight(1f)
                    )
                    MonoStatChip(
                        label = "Upgrades",
                        value = runtimeState.upgradesPerformed.toString(),
                        accent = EmeraldSafe,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MonoStatChip(
                        label = "Drift Fixes",
                        value = runtimeState.driftCorrections.toString(),
                        accent = CyanDrift,
                        modifier = Modifier.weight(1f)
                    )
                    MonoStatChip(
                        label = "Reconnects",
                        value = runtimeState.reconnectCount.toString(),
                        accent = BronzeBright,
                        modifier = Modifier.weight(1f)
                    )
                    MonoStatChip(
                        label = "Peak/hr",
                        value = MacroEngine.formatCompactNumber(runtimeState.bestHoneyPerHour),
                        accent = EmeraldSafe,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))
                BronzePrimaryButton(
                    onClick = onSaveSnapshot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_save_snapshot_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Save session snapshot",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Save Performance Snapshot to Cloud")
                }
            }
        }

        // Lifetime Personal Records Strip
        item {
            BronzePanelCard {
                Text(
                    text = "LIFETIME BENCHMARKS & TOTALS",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MonoStatChip(
                        label = "Total Honey",
                        value = MacroEngine.formatCompactNumber(lifetimeHoney),
                        accent = HoneyGlow,
                        modifier = Modifier.weight(1f)
                    )
                    MonoStatChip(
                        label = "Best Rate",
                        value = "${MacroEngine.formatCompactNumber(peakHourly)}/h",
                        accent = EmeraldSafe,
                        modifier = Modifier.weight(1f)
                    )
                    MonoStatChip(
                        label = "Avg Rate",
                        value = "${MacroEngine.formatCompactNumber(avgHourly)}/h",
                        accent = CyanDrift,
                        modifier = Modifier.weight(1f)
                    )
                    MonoStatChip(
                        label = "AFK Time",
                        value = MacroEngine.formatDuration(lifetimeSeconds),
                        accent = HoneyGold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                val avgPerConv = if (runtimeState.conversionsCompleted > 0L) {
                    runtimeState.honeyEarned / runtimeState.conversionsCompleted
                } else {
                    0L
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MonoStatChip(
                        label = "Converts",
                        value = runtimeState.conversionsCompleted.toString(),
                        accent = HoneyGlow,
                        modifier = Modifier.weight(1f)
                    )
                    MonoStatChip(
                        label = "Avg / Conv",
                        value = MacroEngine.formatCompactNumber(avgPerConv),
                        accent = CyanDrift,
                        modifier = Modifier.weight(1f)
                    )
                    MonoStatChip(
                        label = "Shield Score",
                        value = "${runtimeState.antiBanSafetyScore}%",
                        accent = EmeraldSafe,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Per-Field Honey/Hr Comparison
        val comparisonFields = if (sessions.isNotEmpty()) {
            sessions
                .groupBy { it.targetField.ifBlank { "Unknown Field" } }
                .map { (field, list) ->
                    FieldPerformanceStat(
                        field = field,
                        sessionCount = list.size,
                        totalHoney = list.sumOf { it.honeyEarned },
                        avgRate = list.sumOf { it.honeyPerHour } / list.size.coerceAtLeast(1),
                        bestRate = list.maxOfOrNull { it.honeyPerHour } ?: 0L
                    )
                }
                .sortedByDescending { it.avgRate }
                .take(6)
        } else if (runtimeState.honeyEarned > 0L && runtimeState.activeField.isNotBlank()) {
            listOf(
                FieldPerformanceStat(
                    field = runtimeState.activeField,
                    sessionCount = 1,
                    totalHoney = runtimeState.honeyEarned,
                    avgRate = runtimeState.honeyPerHour,
                    bestRate = maxOf(runtimeState.bestHoneyPerHour, runtimeState.honeyPerHour)
                )
            )
        } else {
            emptyList()
        }

        if (comparisonFields.isNotEmpty()) {
            val maxAvgRate = (comparisonFields.maxOfOrNull { it.avgRate } ?: 1L).coerceAtLeast(1L)

            item {
                BronzePanelCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PER-FIELD HONEY/HR COMPARISON",
                            style = MaterialTheme.typography.labelSmall,
                            color = BronzeBright
                        )
                        StatusPillBadge(
                            text = "${comparisonFields.size} FIELDS",
                            accentColor = CyanDrift
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        comparisonFields.forEachIndexed { idx, stat ->
                            val frac = (stat.avgRate.toFloat() / maxAvgRate.toFloat()).coerceIn(0.05f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "#${idx + 1} ${stat.field} (${stat.sessionCount}x)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CreamPrimary
                                    )
                                    Text(
                                        text = "Avg ${MacroEngine.formatCompactNumber(stat.avgRate)}/h",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (idx == 0) EmeraldSafe else HoneyGlow
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { frac },
                                    color = if (idx == 0) EmeraldSafe else HoneyGold,
                                    trackColor = EspressoDeepest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                                Text(
                                    text = "Peak ${MacroEngine.formatCompactNumber(stat.bestRate)}/h • Total ${MacroEngine.formatCompactNumber(stat.totalHoney)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CreamMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "RECORDED AFK SESSIONS (${sessions.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                if (sessions.isNotEmpty()) {
                    BronzeOutlinedButton(
                        onClick = {
                            val csv = buildString {
                                appendLine("Profile,Field,DurationSec,HoneyEarned,HoneyPerHour,Tokens,Quests")
                                sessions.forEach { s ->
                                    appendLine("\"${s.profileName}\",\"${s.targetField}\",${s.durationSeconds},${s.honeyEarned},${s.honeyPerHour},${s.tokensCollected},${s.questsCompleted}")
                                }
                            }
                            clipboard.setText(AnnotatedString(csv))
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("analytics_export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy sessions CSV",
                            tint = HoneyGlow,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Copy CSV", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (sessions.isEmpty()) {
            item {
                BronzePanelCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Analytics,
                            contentDescription = "No recorded sessions",
                            tint = BronzeBright
                        )
                        Text(
                            text = "Completed AFK macro runs and manual snapshots will appear here with Honey/hr benchmarks.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamSecondary
                        )
                    }
                }
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                BronzePanelCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.profileName,
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamPrimary
                            )
                            Text(
                                text = "${session.targetField} • ${MacroEngine.formatDuration(session.durationSeconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BronzeBright
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val ts = session.createdAt?.toDate()
                            if (ts != null) {
                                Text(
                                    text = dateFormat.format(ts),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CreamMuted
                                )
                            }
                            if (session.id.isNotBlank()) {
                                BronzeOutlinedButton(
                                    onClick = { onDeleteSession(session.id) },
                                    contentColor = CoralAlert,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("analytics_delete_${session.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete session",
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MonoStatChip(
                            label = "Honey",
                            value = MacroEngine.formatCompactNumber(session.honeyEarned),
                            accent = HoneyGlow,
                            modifier = Modifier.weight(1f)
                        )
                        MonoStatChip(
                            label = "Rate/hr",
                            value = MacroEngine.formatCompactNumber(session.honeyPerHour),
                            accent = EmeraldSafe,
                            modifier = Modifier.weight(1f)
                        )
                        MonoStatChip(
                            label = "Drift/Net",
                            value = "${session.driftCorrections}/${session.reconnectCount}",
                            accent = CyanDrift,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
