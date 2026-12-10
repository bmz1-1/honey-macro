package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import com.example.model.MacroRuntimeState
import com.example.model.MacroStatus
import com.example.model.VisionTelemetryState
import com.example.ui.components.BronzeAccentButton
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.MonoStatChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold

@Composable
fun CommandCentreScreen(
    runtimeState: MacroRuntimeState,
    visionState: VisionTelemetryState,
    isCalibrationConfigured: Boolean,
    onTogglePauseResume: () -> Unit,
    onStop: () -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val running = runtimeState.status != MacroStatus.IDLE && runtimeState.status != MacroStatus.PAUSED
    val paused = runtimeState.status == MacroStatus.PAUSED
    val statusColor = when {
        running -> EmeraldSafe
        paused -> HoneyGold
        else -> CreamMuted
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("COMMAND CENTRE", style = MaterialTheme.typography.labelLarge, color = HoneyGold, fontWeight = FontWeight.Bold)
                Text("Live automation overview", style = MaterialTheme.typography.headlineSmall, color = CreamPrimary)
                Text("Live values from Honey Macro runtime — no simulated dashboard data.", style = MaterialTheme.typography.bodySmall, color = CreamSecondary)
            }
        }
        item {
            BronzePanelCard(highlighted = running) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(runtimeState.status.label, style = MaterialTheme.typography.titleLarge, color = statusColor, fontWeight = FontWeight.Bold)
                        Text(runtimeState.currentActionLabel, style = MaterialTheme.typography.bodySmall, color = CreamSecondary)
                    }
                    StatusPillBadge(text = if (running) "ACTIVE" else if (paused) "PAUSED" else "STANDBY", accentColor = statusColor)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BronzeAccentButton(onClick = onTogglePauseResume, modifier = Modifier.weight(1f)) {
                        Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Text(if (running) "Pause" else if (paused) "Resume" else "Start")
                    }
                    BronzeOutlinedButton(onClick = onStop, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Stop, contentDescription = null)
                        Text("Stop")
                    }
                }
            }
        }
        item {
            Text("SESSION METRICS", style = MaterialTheme.typography.labelLarge, color = HoneyGlow, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MonoStatChip("Elapsed", formatDuration(runtimeState.elapsedSeconds), modifier = Modifier.weight(1f))
                MonoStatChip("Loops", runtimeState.loopCountCompleted.toString(), modifier = Modifier.weight(1f))
                MonoStatChip("Bag", "${runtimeState.bagFillPercent}%", modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MonoStatChip("Honey", compact(runtimeState.honeyEarned), modifier = Modifier.weight(1f))
                MonoStatChip("Honey/hr", compact(runtimeState.honeyPerHour), modifier = Modifier.weight(1f))
                MonoStatChip("Tokens", runtimeState.tokensCollected.toString(), modifier = Modifier.weight(1f))
            }
        }
        item {
            BronzePanelCard {
                Text("CURRENT ROUTE", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Text(runtimeState.activeField.ifBlank { "No active field reported" }, color = CreamPrimary, style = MaterialTheme.typography.titleLarge)
                Text("Profile: ${runtimeState.activeProfileName}", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                Text("Action: ${runtimeState.currentActionLabel}", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            Text("DEVICE & READINESS", style = MaterialTheme.typography.labelLarge, color = HoneyGlow, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MonoStatChip("Battery", "${runtimeState.batteryPercent}%", modifier = Modifier.weight(1f))
                MonoStatChip("Temperature", "${"%.1f".format(runtimeState.batteryTempC)}°C", modifier = Modifier.weight(1f))
                MonoStatChip("Ping", "${runtimeState.watchdogPingMs}ms", modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            BronzePanelCard {
                ReadinessLine("Accessibility service", runtimeState.accessibilityConnected)
                ReadinessLine("Screen vision", runtimeState.visionProjectionActive && visionState.projectionActive)
                ReadinessLine("Calibration configured", isCalibrationConfigured)
                ReadinessLine("Thermal guard", !runtimeState.thermalPaused)
                BronzeOutlinedButton(onClick = onOpenCalibration, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Tune, contentDescription = null)
                    Text("Open calibration")
                }
            }
        }
        item {
            Text("RECENT ACTIVITY", style = MaterialTheme.typography.labelLarge, color = HoneyGlow, fontWeight = FontWeight.Bold)
        }
        if (runtimeState.logs.isEmpty()) {
            item { Text("No runtime events have been recorded yet.", color = CreamMuted, style = MaterialTheme.typography.bodySmall) }
        } else {
            items(runtimeState.logs.takeLast(12).asReversed()) { entry ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.timestampLabel, color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.category.label, color = HoneyGold, style = MaterialTheme.typography.labelSmall)
                        Text(entry.message, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessLine(label: String, ready: Boolean) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = if (ready) EmeraldSafe else CoralAlert)
        Text(label, modifier = Modifier.weight(1f).padding(start = 8.dp), color = CreamSecondary, style = MaterialTheme.typography.bodyMedium)
        StatusPillBadge(text = if (ready) "READY" else "CHECK", accentColor = if (ready) EmeraldSafe else CoralAlert)
    }
}

private fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    return "${safe / 3600}h ${(safe % 3600) / 60}m"
}

private fun compact(value: Long): String = when {
    value >= 1_000_000_000L -> "${"%.1f".format(value / 1_000_000_000.0)}B"
    value >= 1_000_000L -> "${"%.1f".format(value / 1_000_000.0)}M"
    value >= 1_000L -> "${"%.1f".format(value / 1_000.0)}K"
    else -> value.toString()
}
