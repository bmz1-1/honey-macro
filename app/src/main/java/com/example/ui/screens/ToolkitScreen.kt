package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AfkPreferences
import com.example.model.MacroRuntimeState
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.*

private data class ToolkitFeature(val title: String, val detail: String, val status: String, val route: String? = null)

@Composable
fun ToolkitScreen(
    runtimeState: MacroRuntimeState,
    afkPreferences: AfkPreferences,
    onUpdateDashboardPreferences: (AfkPreferences) -> Unit,
    calibrationConfigured: Boolean,
    profileCount: Int,
    sessionCount: Int,
    scriptCount: Int,
    onOpenCommand: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenWorld: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenScripts: () -> Unit,
    onOpenIntelligence: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenFieldMapper: () -> Unit,
    onOpenRecovery: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: (String) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var backupJson by remember { mutableStateOf("") }
    val checks = listOf(
        Triple("Accessibility service", runtimeState.accessibilityConnected, "Supported Android accessibility connection."),
        Triple("Screen vision", runtimeState.visionProjectionActive, "Screen observation is currently active."),
        Triple("Calibration", calibrationConfigured, "A calibration profile is configured."),
        Triple("Saved profile", profileCount > 0, "At least one profile is available."),
        Triple("Saved routine", scriptCount > 0, "At least one script is available.")
    )
    val ready = checks.count { it.second }
    val warnings = buildList {
        if (!runtimeState.accessibilityConnected) add("Accessibility service is not connected.")
        if (!runtimeState.visionProjectionActive) add("Screen vision is inactive.")
        if (!calibrationConfigured) add("Calibration is not configured.")
        if (runtimeState.thermalPaused) add("Thermal protection has paused activity.")
        if (runtimeState.batteryPercent in 1..20) add("Battery is low: ${runtimeState.batteryPercent}%.")
        if (runtimeState.stuckSeconds >= 20) add("Movement watchdog reports a possible stall.")
    }
    val features = listOf(
        ToolkitFeature("Command Centre", "Live runtime controls, session metrics and recent events.", "Working", "command"),
        ToolkitFeature("Intelligence Lab", "Runtime diagnostics and measured session insights.", "Partially implemented", "lab"),
        ToolkitFeature("Calibration & Vision", "Calibration controls and screen vision status.", "Partially implemented", "calibration"),
        ToolkitFeature("Profiles & Configuration", "Profile settings and JSON configuration tools.", "Working", "config"),
        ToolkitFeature("Session Analytics", "Recorded session history and performance metrics.", "Working", "analytics"),
        ToolkitFeature("Scripts & Routines", "Manage saved scripts and routine validation.", "Working", "scripts"),
        ToolkitFeature("Guided Setup & Diagnostics", "Permission checklist, live runtime diagnostics and privacy-conscious report export.", "Partially implemented", "setup"),
        ToolkitFeature("Visual Field Mapper", "Live quadrant activity estimates from calibrated screen recognition; world-position mapping remains in development.", "Partially implemented", "field_mapper"),
        ToolkitFeature("Automation Studio", "Edit routines and validate DSL instructions with a live preview.", "Partially implemented", "studio"),
        ToolkitFeature("Session Timeline", "Chronological saved session history with honey, tokens and performance summaries.", "Working", "timeline"),
        ToolkitFeature("Notification & Recovery Centre", "Live device/runtime warnings, pause and stop controls, recent event feed and shareable recovery report.", "Partially implemented", "recovery"),
        ToolkitFeature("Profile Backups", "Copy a portable JSON backup of the active profile and settings.", "Working", "backup"),
        ToolkitFeature("Diagnostics Recorder", "Searchable, consent-based diagnostic reports.", "Planned"),
        ToolkitFeature("Update & Help Centre", "Release notes, tutorials and troubleshooting.", "Planned"),
        ToolkitFeature("Custom Dashboard & Command Palette", "Personal shortcuts and searchable navigation.", "Planned")
    )
    val filtered = features.filter { search.isBlank() || it.title.contains(search, true) || it.detail.contains(search, true) || it.status.contains(search, true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("HONEY MACRO TOOLKIT", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("Setup, health & features", color = CreamPrimary, style = MaterialTheme.typography.headlineSmall)
                Text("A central place to check readiness, find tools and see what is genuinely available.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            BronzePanelCard(highlighted = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SETUP READINESS", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("$ready of ${checks.size} checks ready", color = CreamPrimary, style = MaterialTheme.typography.titleLarge)
                    }
                    StatusPillBadge(if (ready == checks.size) "READY" else "ACTION NEEDED", if (ready == checks.size) EmeraldSafe else HoneyGold)
                }
                Spacer(Modifier.height(8.dp))
                checks.forEach { (label, ok, detail) ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                        Text(if (ok) "✓" else "•", color = if (ok) EmeraldSafe else HoneyGold, fontWeight = FontWeight.Bold)
                        Column(Modifier.weight(1f).padding(start = 9.dp)) {
                            Text(label, color = CreamPrimary, style = MaterialTheme.typography.bodyMedium)
                            Text(detail, color = CreamMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(if (ok) "READY" else "CHECK", color = if (ok) EmeraldSafe else HoneyGold, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BronzeOutlinedButton(onClick = onOpenCalibration, modifier = Modifier.weight(1f)) { Text("Calibration") }
                    BronzeOutlinedButton(onClick = onOpenAccessibilitySettings, modifier = Modifier.weight(1f)) { Text("Permissions") }
                }
            }
        }
        item {
            BronzePanelCard {
                Text("ONE-TAP HEALTH CHECK", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                if (warnings.isEmpty()) Text("No issues detected by the available checks.", color = EmeraldSafe, style = MaterialTheme.typography.bodyMedium)
                else {
                    Text("${warnings.size} item(s) need attention", color = HoneyGold, style = MaterialTheme.typography.labelLarge)
                    warnings.forEach { Text("• $it", color = CreamSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }
                }
                Spacer(Modifier.height(5.dp))
                Text("Only signals currently available to the app are checked; this is not a complete Android device audit.", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(8.dp))
                BronzeOutlinedButton(onClick = onOpenCommand, modifier = Modifier.fillMaxWidth()) { Text("Open live Command Centre") }
            }
        }
        item {
            BronzePanelCard {
                Text("YOUR MACRO ACTIVITY", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Metric("Profiles", profileCount.toString(), Modifier.weight(1f))
                    Metric("Sessions", sessionCount.toString(), Modifier.weight(1f))
                    Metric("Scripts", scriptCount.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                BronzeOutlinedButton(onClick = onOpenAnalytics, modifier = Modifier.fillMaxWidth()) { Text("View session analytics") }
            }
        }
        item {
            Text("FEATURE READINESS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Search the catalogue. Planned features are not presented as working tools.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(),
                singleLine = true, label = { Text("Search features") }, shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CreamPrimary, unfocusedTextColor = CreamPrimary,
                    focusedBorderColor = HoneyGold, unfocusedBorderColor = CreamMuted,
                    focusedLabelColor = HoneyGlow, unfocusedLabelColor = CreamMuted, cursorColor = HoneyGold
                )
            )
        }
        items(filtered, key = { it.title }) { feature ->
            val tint = when (feature.status) { "Working" -> EmeraldSafe; "Partially implemented" -> HoneyGold; else -> CreamMuted }
            BronzePanelCard(modifier = if (feature.route != null) Modifier.clickable {
                when (feature.route) {
                    "command" -> onOpenCommand()
                    "lab" -> onOpenIntelligence()
                    "scripts" -> onOpenScripts()
                    "calibration" -> onOpenCalibration()
                    "config" -> onOpenAutomation()
                    "analytics" -> onOpenAnalytics()
                    "studio" -> onOpenStudio()
                    "setup" -> onOpenSetup()
                    "timeline" -> onOpenTimeline()
                    "field_mapper" -> onOpenFieldMapper()
                    "recovery" -> onOpenRecovery()
                    "backup" -> onExportBackup()
                }
            } else Modifier) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(feature.title, color = CreamPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    StatusPillBadge(feature.status.uppercase(), tint)
                }
                Spacer(Modifier.height(5.dp))
                Text(feature.detail, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                if (feature.route != null) Text("OPEN FEATURE  →", color = HoneyGlow, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (filtered.isEmpty()) item { Text("No matching features. Try another search.", color = CreamMuted) }
        item {
            BronzePanelCard {
                Text("CUSTOM HOME DASHBOARD", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Choose which Home sections stay visible. Changes are saved on this device.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                BronzeOutlinedButton(
                    onClick = { onUpdateDashboardPreferences(afkPreferences.copy(dashboardShowChecklist = !afkPreferences.dashboardShowChecklist)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (afkPreferences.dashboardShowChecklist) "Hide setup checklist" else "Show setup checklist") }
                BronzeOutlinedButton(
                    onClick = { onUpdateDashboardPreferences(afkPreferences.copy(dashboardShowGraphs = !afkPreferences.dashboardShowGraphs)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (afkPreferences.dashboardShowGraphs) "Hide performance graphs" else "Show performance graphs") }
                BronzeOutlinedButton(
                    onClick = { onUpdateDashboardPreferences(afkPreferences.copy(dashboardShowRecentActivity = !afkPreferences.dashboardShowRecentActivity)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (afkPreferences.dashboardShowRecentActivity) "Hide recent activity" else "Show recent activity") }
                BronzeOutlinedButton(
                    onClick = { onUpdateDashboardPreferences(afkPreferences.copy(dashboardShowChecklist = true, dashboardShowGraphs = true, dashboardShowRecentActivity = true)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Restore default dashboard") }
            }
        }
        item {
            BronzePanelCard {
                Text("QUICK DESTINATIONS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                BronzeOutlinedButton(onClick = onOpenWorld, modifier = Modifier.fillMaxWidth()) { Text("World & field settings") }
                BronzeOutlinedButton(onClick = onOpenAutomation, modifier = Modifier.fillMaxWidth()) { Text("Configuration & profiles") }
                BronzeOutlinedButton(onClick = onOpenScripts, modifier = Modifier.fillMaxWidth()) { Text("Scripts & routines") }
                BronzeOutlinedButton(onClick = onOpenStudio, modifier = Modifier.fillMaxWidth()) { Text("Automation Studio") }
                BronzeOutlinedButton(onClick = onOpenSetup, modifier = Modifier.fillMaxWidth()) { Text("Setup & Diagnostics") }
                BronzeOutlinedButton(onClick = onOpenRecovery, modifier = Modifier.fillMaxWidth()) { Text("Notification & Recovery Centre") }
                BronzeOutlinedButton(onClick = onOpenTimeline, modifier = Modifier.fillMaxWidth()) { Text("Session Timeline") }
                BronzeOutlinedButton(onClick = onOpenFieldMapper, modifier = Modifier.fillMaxWidth()) { Text("Live Field Mapper") }
                BronzeOutlinedButton(onClick = onExportBackup, modifier = Modifier.fillMaxWidth()) { Text("Copy active profile backup") }
                Text("RESTORE A BACKUP", color = HoneyGlow, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Paste a Honey Macro JSON backup below. The app validates it before applying the saved settings.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = backupJson,
                    onValueChange = { backupJson = it.take(100000) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    label = { Text("Backup JSON") },
                    minLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CreamPrimary, unfocusedTextColor = CreamPrimary,
                        focusedBorderColor = HoneyGold, unfocusedBorderColor = CreamMuted,
                        focusedLabelColor = HoneyGlow, unfocusedLabelColor = CreamMuted,
                        cursorColor = HoneyGold
                    )
                )
                BronzeOutlinedButton(
                    onClick = { if (backupJson.isNotBlank()) onImportBackup(backupJson.trim()) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Validate & restore backup") }
                BronzeOutlinedButton(onClick = { backupJson = "" }, modifier = Modifier.fillMaxWidth()) { Text("Clear pasted backup") }
                BronzeOutlinedButton(onClick = onOpenIntelligence, modifier = Modifier.fillMaxWidth()) { Text("Intelligence Lab") }
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(EspressoDeepest, RoundedCornerShape(12.dp)).padding(10.dp)) {
        Text(label, color = CreamMuted, style = MaterialTheme.typography.labelSmall)
        Text(value, color = HoneyGlow, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}
