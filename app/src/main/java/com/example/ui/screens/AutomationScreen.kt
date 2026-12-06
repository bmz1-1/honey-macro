package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.AfkPreferences
import com.example.model.MacroCatalog
import com.example.model.MacroProfile
import com.example.model.MacroRuntimeState
import com.example.ui.FloatingCorner
import com.example.ui.FloatingTabState
import com.example.ui.components.AntiDriftRadarCanvas
import com.example.ui.components.BronzeAccentButton
import com.example.ui.components.BronzeChipButton
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.BronzePrimaryButton
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.BronzeBright
import com.example.ui.theme.BronzeDark
import com.example.ui.theme.BronzePrimary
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
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationScreen(
    activeProfile: MacroProfile,
    canDeleteProfile: Boolean,
    runtimeState: MacroRuntimeState,
    afkPreferences: AfkPreferences,
    floatingTabState: FloatingTabState,
    onSaveProfile: (MacroProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onUpdatePreferences: ((AfkPreferences) -> AfkPreferences) -> Unit,
    onSelectFloatingCorner: (FloatingCorner) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var draft by remember(activeProfile.id, activeProfile.updatedAt) { mutableStateOf(activeProfile) }

    LaunchedEffect(activeProfile) {
        draft = activeProfile
    }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasNotifPermission = granted }
    )

    val questGiverOptions = listOf("Black Bear", "Polar Bear", "Bucko Bee", "Riley Bee", "Spirit Bear")
    val selectedGivers = remember(draft.questGivers) {
        draft.questGivers.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Profile Identity & Save Bar
        item {
            BronzePanelCard(highlighted = true) {
                Text(
                    text = "REVOLUTION PROFILE CONFIG",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it.take(50)) },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HoneyGold,
                        unfocusedBorderColor = BronzePrimary,
                        focusedLabelColor = HoneyGlow,
                        unfocusedLabelColor = CreamSecondary,
                        focusedTextColor = CreamPrimary,
                        unfocusedTextColor = CreamPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("automation_profile_name_input")
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BronzeAccentButton(
                        onClick = { onSaveProfile(draft) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("automation_save_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = "Save profile",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Save Profile")
                    }
                    if (canDeleteProfile && draft.id.isNotBlank()) {
                        BronzeOutlinedButton(
                            onClick = { onDeleteProfile(draft.id) },
                            contentColor = CoralAlert,
                            modifier = Modifier.testTag("automation_delete_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete profile",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Field & Gather Pattern
        item {
            BronzePanelCard {
                Text(
                    text = "TARGET FIELD & GATHER PATTERN",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroCatalog.fields.forEach { field ->
                        BronzeChipButton(
                            label = field,
                            selected = draft.targetField == field,
                            onClick = { draft = draft.copy(targetField = field) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Movement Pattern",
                    style = MaterialTheme.typography.titleSmall,
                    color = CreamPrimary
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroCatalog.patterns.forEach { (key, label) ->
                        BronzeChipButton(
                            label = label,
                            selected = draft.gatherPattern == key,
                            onClick = { draft = draft.copy(gatherPattern = key) }
                        )
                    }
                }
            }
        }

        // 3. Auto Quests, Tokens, Hive & Gear
        item {
            BronzePanelCard {
                Text(
                    text = "AUTO QUESTS & TOKEN MAGNET",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                SettingSwitchRow(
                    title = "Auto Quests",
                    subtitle = "Automatically accept, farm objectives, and turn in bear quests",
                    checked = draft.autoQuestsEnabled,
                    onCheckedChange = { draft = draft.copy(autoQuestsEnabled = it) }
                )
                if (draft.autoQuestsEnabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        questGiverOptions.forEach { giver ->
                            val isSelected = giver in selectedGivers
                            BronzeChipButton(
                                label = giver,
                                selected = isSelected,
                                onClick = {
                                    val updated = if (isSelected) selectedGivers - giver else selectedGivers + giver
                                    draft = draft.copy(questGivers = updated.joinToString(","))
                                }
                            )
                        }
                    }
                }

                SettingSwitchRow(
                    title = "Auto Token Pickup",
                    subtitle = "Prioritize ability, link, and mythic tokens while gathering",
                    checked = draft.autoTokenPickupEnabled,
                    onCheckedChange = { draft = draft.copy(autoTokenPickupEnabled = it) }
                )
                if (draft.autoTokenPickupEnabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MacroCatalog.tokenPriorities.forEach { (key, label) ->
                            BronzeChipButton(
                                label = label,
                                selected = draft.tokenPriority == key,
                                onClick = { draft = draft.copy(tokenPriority = key) }
                            )
                        }
                    }
                }
            }
        }

        item {
            BronzePanelCard {
                Text(
                    text = "AUTO HIVE & GEAR PROGRESSION",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                SettingSwitchRow(
                    title = "Auto Hive Upgrade",
                    subtitle = "Buy new hive slots, feed treats, and apply royal jelly rules",
                    checked = draft.autoHiveUpgradeEnabled,
                    onCheckedChange = { draft = draft.copy(autoHiveUpgradeEnabled = it) }
                )
                if (draft.autoHiveUpgradeEnabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        MacroCatalog.hiveStrategies.forEach { (key, label) ->
                            BronzeChipButton(
                                label = label,
                                selected = draft.hiveUpgradeStrategy == key,
                                onClick = { draft = draft.copy(hiveUpgradeStrategy = key) }
                            )
                        }
                    }
                }

                SettingSwitchRow(
                    title = "Auto Gear Buy / Upgrade",
                    subtitle = "Auto-purchase target tools, guards, backpacks, and belts",
                    checked = draft.autoGearUpgradeEnabled,
                    onCheckedChange = { draft = draft.copy(autoGearUpgradeEnabled = it) }
                )
                if (draft.autoGearUpgradeEnabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MacroCatalog.gearTiers.forEach { (key, label) ->
                            BronzeChipButton(
                                label = label,
                                selected = draft.gearTargetTier == key,
                                onClick = { draft = draft.copy(gearTargetTier = key) }
                            )
                        }
                    }
                }
            }
        }

        // 4. Integrated Anti-Ban & Advanced Anti-Field Drift
        item {
            BronzePanelCard(highlighted = true) {
                Text(
                    text = "ANTI-BAN & ANTI-FIELD DRIFT ENGINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSafe
                )
                SettingSwitchRow(
                    title = "Integrated Anti-Ban Shield",
                    subtitle = "Gaussian tap timing variance + organic Bezier swipe curves",
                    checked = draft.antiBanEnabled,
                    onCheckedChange = { draft = draft.copy(antiBanEnabled = it) }
                )
                SettingSwitchRow(
                    title = "Bezier Curve Paths",
                    subtitle = "Replaces robotic straight lines with curved human arcs",
                    checked = draft.bezierCurvePaths,
                    onCheckedChange = { draft = draft.copy(bezierCurvePaths = it) }
                )
                BronzeSliderRow(
                    label = "Gaussian Jitter Variance",
                    valueText = "${draft.jitterPercent}%",
                    value = draft.jitterPercent.toFloat(),
                    range = 0f..40f,
                    onValueChange = { draft = draft.copy(jitterPercent = it.roundToLong()) }
                )
                BronzeSliderRow(
                    label = "Human Micro-Break Interval",
                    valueText = "${draft.microBreakMinutes}m",
                    value = draft.microBreakMinutes.toFloat(),
                    range = 0f..120f,
                    onValueChange = { draft = draft.copy(microBreakMinutes = it.roundToLong()) }
                )

                Spacer(Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "Advanced Anti-Field Drift",
                    subtitle = "Optical corner anchor lock + drift vector compensation",
                    checked = draft.antiFieldDriftEnabled,
                    onCheckedChange = { draft = draft.copy(antiFieldDriftEnabled = it) }
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AntiDriftRadarCanvas(
                        driftOffsetX = runtimeState.driftOffsetX,
                        driftOffsetY = runtimeState.driftOffsetY,
                        sensitivity = draft.driftSensitivity,
                        antiDriftEnabled = draft.antiFieldDriftEnabled,
                        modifier = Modifier.size(96.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        BronzeSliderRow(
                            label = "Drift Sensitivity",
                            valueText = "${draft.driftSensitivity}%",
                            value = draft.driftSensitivity.toFloat(),
                            range = 1f..100f,
                            onValueChange = { draft = draft.copy(driftSensitivity = it.roundToLong()) }
                        )
                        BronzeSliderRow(
                            label = "Anchor Reset Loops",
                            valueText = "${draft.recalibrateEveryLoops}L",
                            value = draft.recalibrateEveryLoops.toFloat(),
                            range = 1f..50f,
                            onValueChange = { draft = draft.copy(recalibrateEveryLoops = it.roundToLong()) }
                        )
                    }
                }
            }
        }

        // 5. Auto-Reconnect, System Bridges & Long-Term AFK QoL
        item {
            BronzePanelCard {
                Text(
                    text = "AUTO-RECONNECT & LONG-TERM AFK QOL",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanDrift
                )
                SettingSwitchRow(
                    title = "Auto-Reconnect Watchdog",
                    subtitle = "Detects server drops and auto-rejoins target field",
                    checked = draft.autoReconnectEnabled,
                    onCheckedChange = { draft = draft.copy(autoReconnectEnabled = it) }
                )
                BronzeSliderRow(
                    label = "Reconnect Cooldown",
                    valueText = "${draft.reconnectCooldownSec}s",
                    value = draft.reconnectCooldownSec.toFloat(),
                    range = 5f..300f,
                    onValueChange = { draft = draft.copy(reconnectCooldownSec = it.roundToLong()) }
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Floating Tab Corner Dock",
                    style = MaterialTheme.typography.titleSmall,
                    color = CreamPrimary
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FloatingCorner.entries.forEach { corner ->
                        BronzeChipButton(
                            label = corner.label.replace(" ", "\n").split("\n").joinToString(" ") { it.take(3) },
                            selected = floatingTabState.corner == corner,
                            onClick = { onSelectFloatingCorner(corner) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                SettingSwitchRow(
                    title = "Show Floating Tab In-App",
                    subtitle = "Keep corner Pause & Settings tab visible on Homepage",
                    checked = afkPreferences.floatingTapEnabled,
                    onCheckedChange = { enabled ->
                        onUpdatePreferences { it.copy(floatingTapEnabled = enabled) }
                    }
                )
                SettingSwitchRow(
                    title = "OLED Night Dimmer",
                    subtitle = "Dims screen brightness during overnight AFK runs",
                    checked = afkPreferences.oledNightDimmer,
                    onCheckedChange = { enabled ->
                        onUpdatePreferences { it.copy(oledNightDimmer = enabled) }
                    }
                )
                SettingSwitchRow(
                    title = "Thermal Guard",
                    subtitle = "Monitors battery temp (${String.format("%.1f", runtimeState.batteryTempC)}°C / ${afkPreferences.maxTempCelsius.toInt()}°C limit)",
                    checked = afkPreferences.thermalGuardEnabled,
                    onCheckedChange = { enabled ->
                        onUpdatePreferences { it.copy(thermalGuardEnabled = enabled) }
                    }
                )
                SettingSwitchRow(
                    title = "Keep Screen Awake During Macro",
                    subtitle = "Prevents sleep lock while farming",
                    checked = afkPreferences.stayAwakeDuringMacro,
                    onCheckedChange = { enabled ->
                        onUpdatePreferences { it.copy(stayAwakeDuringMacro = enabled) }
                    }
                )
                SettingSwitchRow(
                    title = "Auto-Save Session Analytics",
                    subtitle = "Logs completed AFK runs to Firestore on Stop",
                    checked = afkPreferences.autoSaveSessionOnStop,
                    onCheckedChange = { enabled ->
                        onUpdatePreferences { it.copy(autoSaveSessionOnStop = enabled) }
                    }
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatusPillBadge(
                        text = if (runtimeState.accessibilityConnected) "ACCESSIBILITY CONNECTED" else "ACCESSIBILITY OFF",
                        accentColor = if (runtimeState.accessibilityConnected) EmeraldSafe else HoneyGold
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BronzePrimaryButton(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("automation_accessibility_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessibilityNew,
                            contentDescription = "Open Accessibility settings",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Accessibility")
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        BronzeOutlinedButton(
                            onClick = {
                                if (!hasNotifPermission) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.testTag("automation_notification_permission_button")
                        ) {
                            Icon(
                                imageVector = if (hasNotifPermission) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                contentDescription = "Notification permission",
                                tint = if (hasNotifPermission) EmeraldSafe else HoneyGlow,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (hasNotifPermission) "Alerts On" else "Enable Alerts")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                BronzeOutlinedButton(
                    onClick = onSignOut,
                    contentColor = CoralAlert,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("automation_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = CreamPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CreamMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EspressoDeepest,
                checkedTrackColor = HoneyGold,
                checkedBorderColor = BronzePrimary,
                uncheckedThumbColor = CreamMuted,
                uncheckedTrackColor = EspressoDeepest,
                uncheckedBorderColor = BronzeDark
            )
        )
    }
}

@Composable
private fun BronzeSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = CreamSecondary
            )
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = HoneyGlow
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = HoneyGlow,
                activeTrackColor = BronzePrimary,
                inactiveTrackColor = BronzeDark.copy(alpha = 0.5f)
            )
        )
    }
}
