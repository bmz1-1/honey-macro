package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.FindingSeverity
import com.example.engine.MacroConfigurationValidator
import com.example.engine.MacroQualityAnalyzer
import com.example.model.MacroProfile
import com.example.model.MacroRuntimeState
import com.example.model.MacroSession
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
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

@Composable
fun IntelligenceScreen(
    activeProfile: MacroProfile,
    runtimeState: MacroRuntimeState,
    sessions: List<MacroSession>,
    onOpenWorld: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedSessions = sessions.filter { it.durationSeconds > 0L }
    val bestSession = completedSessions.maxByOrNull { it.honeyPerHour }
    val averageRate = if (completedSessions.isNotEmpty()) {
        completedSessions.sumOf { it.honeyPerHour } / completedSessions.size
    } else runtimeState.honeyPerHour
    val configurationFindings = MacroConfigurationValidator.validate(activeProfile)
    val healthFindings = MacroQualityAnalyzer.inspect(runtimeState)
    val fieldPerformance = MacroQualityAnalyzer.fieldPerformance(completedSessions)
    val recommendation = when {
        !runtimeState.visionProjectionActive ->
            "Enable Screen Vision and check calibration before relying on screen-based automation."
        runtimeState.bagFillPercent >= 85 ->
            "Your backpack is nearly full. Check the convert threshold and hive route in World settings."
        runtimeState.stuckSeconds >= 20 ->
            "Movement may be stalled. Pause the macro, inspect the field position and recalibrate if needed."
        completedSessions.size >= 2 && bestSession != null && bestSession.honeyPerHour > averageRate ->
            "Your best recorded session outperformed your average. Compare its field and profile with your current setup."
        else ->
            "Collect a few more complete sessions. Honey Macro can then compare measured results instead of guessing."
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BronzePanelCard(highlighted = true) {
                Text("HONEY MACRO INTELLIGENCE", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Understand your run. Improve with evidence.", color = CreamPrimary, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Text("A live diagnostics and learning hub built from real runtime telemetry and saved sessions.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            BronzePanelCard {
                Text("FARMING INSIGHT", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(recommendation, color = CreamPrimary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BronzeOutlinedButton(onClick = onOpenWorld, modifier = Modifier.weight(1f)) { Text("World settings") }
                    BronzeOutlinedButton(onClick = onOpenAnalytics, modifier = Modifier.weight(1f)) { Text("Compare runs") }
                }
            }
        }
        item {
            BronzePanelCard {
                Text("LIVE DIAGNOSTICS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                DiagnosticLine("Macro status", runtimeState.status.label, runtimeState.status.name != "IDLE")
                DiagnosticLine("Screen vision", if (runtimeState.visionProjectionActive) "Active" else "Standby", runtimeState.visionProjectionActive)
                DiagnosticLine("Accessibility", if (runtimeState.accessibilityConnected) "Connected" else "Not connected", runtimeState.accessibilityConnected)
                DiagnosticLine("Movement watchdog", if (runtimeState.stuckSeconds >= 20) "Possible stall" else "Monitoring", runtimeState.stuckSeconds < 20)
                DiagnosticLine("Thermal guard", if (runtimeState.thermalPaused) "Paused for temperature" else "${runtimeState.batteryTempC}°C", !runtimeState.thermalPaused)
                DiagnosticLine("Battery", "${runtimeState.batteryPercent}%", runtimeState.batteryPercent > 20)
                Spacer(Modifier.height(10.dp))
                Text("Backpack", color = CreamSecondary, style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(
                    progress = { (runtimeState.bagFillPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp),
                    color = if (runtimeState.bagFillPercent >= 85) CoralAlert else HoneyGold,
                    trackColor = EspressoDeepest
                )
                Text("${runtimeState.bagFillPercent}% full", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(10.dp))
                BronzeOutlinedButton(onClick = onOpenCalibration, modifier = Modifier.fillMaxWidth()) {
                    Text("Open calibration & vision checks")
                }
            }
        }
        item {
            BronzePanelCard {
                Text("HEALTH CHECK & SMART RECOVERY", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Checks are based on signals the app currently receives. Suggestions are advisory; the app will not silently change your settings.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                healthFindings.forEach { finding ->
                    val color = when (finding.severity) {
                        FindingSeverity.CRITICAL -> CoralAlert
                        FindingSeverity.WARNING -> HoneyGlow
                        FindingSeverity.INFO -> EmeraldSafe
                    }
                    Text(finding.title, color = color, style = MaterialTheme.typography.labelLarge)
                    Text(finding.detail, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        item {
            BronzePanelCard {
                Text("PRE-RUN CONFIGURATION CHECK", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Checks your active profile for unsupported values and conflicting settings before you start.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                configurationFindings.forEach { finding ->
                    Text(
                        if (finding.isError) "Check needed • ${finding.field}" else "Ready • ${finding.field}",
                        color = if (finding.isError) CoralAlert else EmeraldSafe,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(finding.message, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(7.dp))
                }
            }
        }
        item {
            BronzePanelCard {
                Text("FIELD PERFORMANCE", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                if (fieldPerformance.isEmpty()) {
                    Text("Completed sessions will appear here, grouped by field. Incomplete runs are excluded.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                } else {
                    fieldPerformance.take(5).forEach { field ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(field.field, color = CreamPrimary, style = MaterialTheme.typography.labelLarge)
                                Text("${field.runs} completed runs • best ${formatHoney(field.bestHoneyPerHour)}/h", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            Text("${formatHoney(field.averageHoneyPerHour)}/h", color = HoneyGlow, style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
        item {
            BronzePanelCard {
                Text("SESSION LEARNING", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    MiniMetric("Saved runs", completedSessions.size.toString())
                    MiniMetric("Average / hour", formatHoney(averageRate))
                    MiniMetric("Best / hour", formatHoney(bestSession?.honeyPerHour ?: runtimeState.bestHoneyPerHour))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (completedSessions.size < 2) "Need at least two completed sessions for a useful comparison." else "Recommendations are rule-based comparisons of saved session results; no model training is claimed.",
                    color = CreamSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                if (bestSession != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Best recorded field: ${bestSession.targetField.ifBlank { "Unknown" }}", color = BronzeBright, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        item {
            BronzePanelCard {
                Text("LABORATORY", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("A safe workspace for reviewing route performance, vision quality and session outcomes.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                LabRow("Route analysis", "Use saved session field and rate comparisons")
                LabRow("Vision inspection", "Check projection, accessibility and calibration")
                LabRow("Session replay", "Foundation: session logs and telemetry are available; timeline playback is not yet implemented")
                LabRow("Pattern simulator", "Planned: preview-only testing before any live run")
            }
        }
        item {
            Text("Intelligence currently uses transparent rules and recorded telemetry. It does not claim to train an AI model or control the game independently.", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun DiagnosticLine(label: String, value: String, healthy: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
        Text(value, color = if (healthy) EmeraldSafe else CoralAlert, style = MaterialTheme.typography.labelMedium)
    }
    Spacer(Modifier.height(7.dp))
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(value, color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, color = CreamMuted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun LabRow(title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = CreamPrimary, style = MaterialTheme.typography.labelLarge)
        Text(detail, color = CreamMuted, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(8.dp))
}

private fun formatHoney(value: Long): String = when {
    value >= 1_000_000_000L -> "${"%.1f".format(value / 1_000_000_000.0)}B"
    value >= 1_000_000L -> "${"%.1f".format(value / 1_000_000.0)}M"
    value >= 1_000L -> "${"%.1f".format(value / 1_000.0)}K"
    else -> value.toString()
}
