package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MacroSession
import com.example.ui.components.BronzePanelCard
import com.example.ui.theme.*
import java.text.DateFormat
import java.util.Date

@Composable
fun SessionTimelineScreen(
    sessions: List<MacroSession>,
    modifier: Modifier = Modifier
) {
    val ordered = sessions.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    val totalHoney = sessions.sumOf { it.honeyEarned }
    val totalTokens = sessions.sumOf { it.tokensCollected }
    val totalDuration = sessions.sumOf { it.durationSeconds }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("SESSION TIMELINE", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("Your farming history", color = CreamPrimary, style = MaterialTheme.typography.headlineSmall)
                Text("Review saved session summaries and the text-only event trail captured during each run. This does not replay past game inputs or screen recordings.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            BronzePanelCard(highlighted = true) {
                Text("ALL SAVED SESSIONS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryMetric("Sessions", sessions.size.toString(), Modifier.weight(1f))
                    SummaryMetric("Honey", formatHoney(totalHoney), Modifier.weight(1f))
                    SummaryMetric("Tokens", totalTokens.toString(), Modifier.weight(1f))
                }
                Text("Combined recorded time: ${totalDuration / 3600}h ${(totalDuration % 3600) / 60}m", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (ordered.isEmpty()) {
            item {
                BronzePanelCard {
                    Text("No saved sessions yet", color = CreamPrimary, style = MaterialTheme.typography.titleMedium)
                    Text("When a session is saved from Analytics, it will appear here.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(ordered, key = { it.id }) { session ->
            BronzePanelCard {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(session.profileName.ifBlank { "Unnamed profile" }, color = CreamPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(session.targetField.ifBlank { "Unknown field" }, color = HoneyGlow, style = MaterialTheme.typography.labelMedium)
                    }
                    Text(session.createdAt?.toDate()?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(it) } ?: "Date unavailable", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryMetric("Honey", formatHoney(session.honeyEarned), Modifier.weight(1f))
                    SummaryMetric("Honey/hr", formatHoney(session.honeyPerHour), Modifier.weight(1f))
                    SummaryMetric("Tokens", session.tokensCollected.toString(), Modifier.weight(1f))
                }
                Text("Duration: ${session.durationSeconds / 3600}h ${(session.durationSeconds % 3600) / 60}m  •  Quests: ${session.questsCompleted}  •  Upgrades: ${session.upgradesPerformed}", color = CreamSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 7.dp))
                Text("Drift fixes: ${session.driftCorrections}  •  Reconnects: ${session.reconnectCount}  •  Safety score: ${session.antiBanScore}", color = CreamMuted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 3.dp))
                var replayExpanded by remember(session.id) { mutableStateOf(false) }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (replayExpanded) "Hide event replay ( ${session.eventLog.size} events )" else "View event replay ( ${session.eventLog.size} events )",
                    color = HoneyGlow,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.fillMaxWidth().clickable { replayExpanded = !replayExpanded }.padding(vertical = 6.dp)
                )
                if (replayExpanded) {
                    if (session.eventLog.isEmpty()) {
                        Text("No event trail was saved for this session. New sessions will capture the recent runtime log.", color = CreamMuted, style = MaterialTheme.typography.bodySmall)
                    } else {
                        session.eventLog.forEachIndexed { index, event ->
                            Text("${index + 1}. $event", color = CreamSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(8.dp)) {
        Text(label, color = CreamMuted, style = MaterialTheme.typography.labelSmall)
        Text(value, color = HoneyGlow, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

private fun formatHoney(value: Long): String = when {
    value >= 1_000_000_000_000L -> "${"%.2f".format(value / 1_000_000_000_000.0)}T"
    value >= 1_000_000_000L -> "${"%.2f".format(value / 1_000_000_000.0)}B"
    value >= 1_000_000L -> "${"%.2f".format(value / 1_000_000.0)}M"
    value >= 1_000L -> "${"%.1f".format(value / 1_000.0)}K"
    else -> value.toString()
}
