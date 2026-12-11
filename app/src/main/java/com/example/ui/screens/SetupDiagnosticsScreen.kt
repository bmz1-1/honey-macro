package com.example.ui.screens

import android.os.Build
import com.example.BuildConfig
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MacroRuntimeState
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.theme.*

@Composable
fun SetupDiagnosticsScreen(
    runtimeState: MacroRuntimeState,
    calibrationConfigured: Boolean,
    profileCount: Int,
    scriptCount: Int,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenCommand: () -> Unit,
    onCopyDiagnostics: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val checks = listOf(
        "Accessibility service" to runtimeState.accessibilityConnected,
        "Screen vision" to runtimeState.visionProjectionActive,
        "Calibration profile" to calibrationConfigured,
        "Saved macro profile" to (profileCount > 0),
        "Saved routine" to (scriptCount > 0)
    )
    val warnings = buildList {
        if (!runtimeState.accessibilityConnected) add("Accessibility is disconnected; touch automation controls may be unavailable.")
        if (!runtimeState.visionProjectionActive) add("Screen vision is inactive; OCR-dependent features may be unavailable.")
        if (!calibrationConfigured) add("No non-default calibration has been detected.")
        if (runtimeState.thermalPaused) add("Thermal protection currently reports a pause.")
        if (runtimeState.batteryPercent in 1..20) add("Battery is low (${runtimeState.batteryPercent}%).")
        if (runtimeState.stuckSeconds >= 20) add("Movement watchdog reports a possible stall (${runtimeState.stuckSeconds}s).")
        if (runtimeState.watchdogPingMs > 500) add("Runtime watchdog latency is elevated (${runtimeState.watchdogPingMs}ms).")
    }
    val report = buildString {
        appendLine("HONEY MACRO DIAGNOSTIC SNAPSHOT")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Status: ${runtimeState.status}")
        appendLine("Profile: ${runtimeState.activeProfileName}")
        appendLine("Field: ${runtimeState.activeField}")
        appendLine("Action: ${runtimeState.currentActionLabel}")
        appendLine("Accessibility: ${runtimeState.accessibilityConnected}")
        appendLine("Vision: ${runtimeState.visionProjectionActive}")
        appendLine("Battery: ${runtimeState.batteryPercent}%")
        appendLine("Temperature: ${runtimeState.batteryTempC} C")
        appendLine("Thermal paused: ${runtimeState.thermalPaused}")
        appendLine("Watchdog ping: ${runtimeState.watchdogPingMs}ms")
        appendLine("Stuck timer: ${runtimeState.stuckSeconds}s")
        appendLine("Bag fill: ${runtimeState.bagFillPercent}%")
        appendLine("Loops: ${runtimeState.loopCountCompleted}")
        appendLine("Elapsed: ${runtimeState.elapsedSeconds}s")
        appendLine("Warnings:")
        warnings.forEach { appendLine("- $it") }
        appendLine("Generated locally by Honey Macro. Review before sharing.")
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("SETUP & DIAGNOSTICS", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("Get ready. Stay informed.", color = CreamPrimary, style = MaterialTheme.typography.headlineSmall)
            Text("A guided checklist and a transparent snapshot of the signals the app can currently observe.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
        }
        BronzePanelCard(highlighted = warnings.isEmpty()) {
            Text("GUIDED SETUP", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            checks.forEachIndexed { index, item ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (item.second) "✓" else "${index + 1}.", color = if (item.second) EmeraldSafe else HoneyGold, fontWeight = FontWeight.Bold)
                    Column(Modifier.weight(1f)) {
                        Text(item.first, color = CreamPrimary, style = MaterialTheme.typography.bodyMedium)
                        Text(if (item.second) "Detected and ready" else "Needs attention or configuration", color = CreamMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            BronzeOutlinedButton(onClick = onOpenAccessibilitySettings, modifier = Modifier.fillMaxWidth()) { Text("Open Android Accessibility Settings") }
            BronzeOutlinedButton(onClick = onOpenCalibration, modifier = Modifier.fillMaxWidth()) { Text("Open calibration") }
            BronzeOutlinedButton(onClick = onOpenCommand, modifier = Modifier.fillMaxWidth()) { Text("Open Command Centre") }
        }
        BronzePanelCard {
            Text("DEVICE & APP", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            val deviceMetrics = listOf(
                "Device" to "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                "App version" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                "Package" to BuildConfig.APPLICATION_ID
            )
            deviceMetrics.forEach { (label, value) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, color = CreamMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(value, color = CreamPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        BronzePanelCard {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("LIVE DIAGNOSTICS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${warnings.size} warnings", color = if (warnings.isEmpty()) EmeraldSafe else HoneyGold, style = MaterialTheme.typography.labelMedium)
            }
            val metrics = listOf(
                "Runtime" to runtimeState.status.name,
                "Current action" to runtimeState.currentActionLabel,
                "Active field" to runtimeState.activeField,
                "Battery" to "${runtimeState.batteryPercent}%",
                "Device temperature" to "${runtimeState.batteryTempC}°C",
                "Watchdog latency" to "${runtimeState.watchdogPingMs} ms",
                "Bag fill" to "${runtimeState.bagFillPercent}%",
                "Session duration" to "${runtimeState.elapsedSeconds}s",
                "Completed loops" to runtimeState.loopCountCompleted.toString(),
                "Collected tokens" to runtimeState.tokensCollected.toString(),
                "Drift corrections" to runtimeState.driftCorrections.toString(),
                "Reconnects" to runtimeState.reconnectCount.toString()
            )
            metrics.forEach { (label, value) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, color = CreamMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(value, color = CreamPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (warnings.isEmpty()) Text("No issues detected by the available runtime checks.", color = EmeraldSafe, style = MaterialTheme.typography.bodySmall)
            else warnings.forEach { Text("• $it", color = HoneyGold, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 3.dp)) }
            Text("This is an app-level snapshot, not a full device security or hardware diagnostic.", color = CreamMuted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
            BronzeOutlinedButton(onClick = { onCopyDiagnostics(report) }, modifier = Modifier.fillMaxWidth()) { Text("Copy diagnostic report") }
        }
        BronzePanelCard {
            Text("RECENT RUNTIME EVENTS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            val recent = runtimeState.logs.takeLast(12).asReversed()
            if (recent.isEmpty()) {
                Text("No runtime events have been recorded in the current buffer.", color = CreamMuted, style = MaterialTheme.typography.bodySmall)
            } else {
                recent.forEach { entry ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        Text("${entry.category.label}  •  ${entry.timestampLabel}", color = HoneyGlow, style = MaterialTheme.typography.labelSmall)
                        Text(entry.message, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        BronzePanelCard {
            Text("PRIVACY", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("The report is generated on-device from runtime values and basic device/app version details. It is copied only when you tap the button; review it and remove anything you do not want to share.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}
