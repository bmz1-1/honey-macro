package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MacroRuntimeState
import com.example.model.MacroStatus
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.*

@Composable
fun RecoveryCentreScreen(
    runtimeState: MacroRuntimeState,
    onTogglePauseResume: () -> Unit,
    onStopSafely: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onCopyReport: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val warnings = buildList {
        if (!runtimeState.accessibilityConnected) add("Accessibility connection is unavailable. Macro input may not be delivered.")
        if (!runtimeState.visionProjectionActive) add("Screen vision is inactive. Visual recognition and calibration feedback may be limited.")
        if (runtimeState.thermalPaused) add("Thermal guard has paused automation.")
        if (runtimeState.batteryPercent in 1..20) add("Battery is low at ${runtimeState.batteryPercent}%.")
        if (runtimeState.stuckSeconds >= 20) add("Movement watchdog reports ${runtimeState.stuckSeconds}s without expected progress.")
        if (runtimeState.screenFrozenNotice()) add("Screen appears frozen. Check Roblox and the screen-capture permission.")
        if (runtimeState.watchdogPingMs >= 800) add("Runtime watchdog latency is high (${runtimeState.watchdogPingMs}ms).")
    }
    val active = runtimeState.status != MacroStatus.IDLE
    val report = buildString {
        appendLine("HONEY MACRO RECOVERY REPORT")
        appendLine("Status: ${runtimeState.status.label}")
        appendLine("Profile: ${runtimeState.activeProfileName}")
        appendLine("Field: ${runtimeState.activeField}")
        appendLine("Action: ${runtimeState.currentActionLabel}")
        appendLine("Elapsed seconds: ${runtimeState.elapsedSeconds}")
        appendLine("Battery: ${runtimeState.batteryPercent}%")
        appendLine("Temperature: ${runtimeState.batteryTempC} C")
        appendLine("Watchdog latency: ${runtimeState.watchdogPingMs}ms")
        appendLine("Warnings:")
        if (warnings.isEmpty()) appendLine("None detected") else warnings.forEach { appendLine("- $it") }
        appendLine("Recent events:")
        runtimeState.logs.takeLast(40).forEach { appendLine("${it.timestampLabel} [${it.category.label}] ${it.message}") }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("RECOVERY CENTRE", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("Runtime health & recovery", color = CreamPrimary, style = MaterialTheme.typography.headlineSmall)
                Text("Live warnings, safe controls and a shareable text report. No automatic recovery action is taken without your control.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            BronzePanelCard(highlighted = warnings.isEmpty()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("CURRENT STATUS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusPillBadge(if (warnings.isEmpty()) "HEALTHY" else "CHECK REQUIRED", if (warnings.isEmpty()) EmeraldSafe else HoneyGold)
                }
                Text(runtimeState.status.label, color = CreamPrimary, style = MaterialTheme.typography.titleLarge)
                Text(runtimeState.currentActionLabel, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                Text("Profile: ${runtimeState.activeProfileName}  •  Field: ${runtimeState.activeField}", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                Text("Battery ${runtimeState.batteryPercent}%  •  ${runtimeState.batteryTempC}°C  •  Watchdog ${runtimeState.watchdogPingMs}ms", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
        item {
            BronzePanelCard {
                Text("WARNINGS & CHECKS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (warnings.isEmpty()) {
                    Text("No current runtime warnings were detected. Keep checking device conditions during long sessions.", color = EmeraldSafe, style = MaterialTheme.typography.bodySmall)
                } else {
                    warnings.forEach { warning ->
                        Text("• $warning", color = HoneyGold, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        }
        item {
            BronzePanelCard {
                Text("SAFE RECOVERY CONTROLS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (active) {
                    BronzeOutlinedButton(onClick = onTogglePauseResume, modifier = Modifier.fillMaxWidth()) {
                        Text(if (runtimeState.status == MacroStatus.PAUSED) "Resume macro" else "Pause macro")
                    }
                    BronzeOutlinedButton(onClick = onStopSafely, modifier = Modifier.fillMaxWidth()) { Text("Stop & save session") }
                } else {
                    Text("The macro is idle. Start it from the Command Centre when setup checks are ready.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                }
                BronzeOutlinedButton(onClick = onOpenDiagnostics, modifier = Modifier.fillMaxWidth()) { Text("Open setup diagnostics") }
                BronzeOutlinedButton(onClick = onOpenNotificationSettings, modifier = Modifier.fillMaxWidth()) { Text("Notification permissions & settings") }
                BronzeOutlinedButton(onClick = { onCopyReport(report) }, modifier = Modifier.fillMaxWidth()) { Text("Copy recovery report") }
            }
        }
        item {
            Text("RECENT RUNTIME EVENTS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (runtimeState.logs.isEmpty()) {
            item { Text("No runtime events have been recorded yet.", color = CreamMuted, style = MaterialTheme.typography.bodySmall) }
        } else {
            items(runtimeState.logs.takeLast(30).asReversed(), key = { it.id }) { event ->
                BronzePanelCard {
                    Text("${event.category.label}  •  ${event.timestampLabel}", color = HoneyGlow, style = MaterialTheme.typography.labelSmall)
                    Text(event.message, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun MacroRuntimeState.screenFrozenNotice(): Boolean =
    stuckSeconds >= 45 || currentActionLabel.contains("frozen", ignoreCase = true)
