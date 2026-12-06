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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.MacroEngine
import com.example.model.MacroRuntimeState
import com.example.model.MacroSession
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.BronzePrimaryButton
import com.example.ui.components.HoneyRateSparkline
import com.example.ui.components.MonoStatChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.CyanDrift
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VioletScript
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AnalyticsScreen(
    runtimeState: MacroRuntimeState,
    sessions: List<MacroSession>,
    onSaveSnapshot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = SimpleDateFormat("MMM d • HH:mm", Locale.US)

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
                        label = "Anti-Ban",
                        value = "${runtimeState.antiBanSafetyScore}%",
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

        item {
            Text(
                text = "RECORDED AFK SESSIONS (${sessions.size})",
                style = MaterialTheme.typography.labelSmall,
                color = BronzeBright
            )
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
                        val ts = session.createdAt?.toDate()
                        if (ts != null) {
                            Text(
                                text = dateFormat.format(ts),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamMuted
                            )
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
