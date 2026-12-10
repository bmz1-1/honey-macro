package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.AfkPreferences
import com.example.model.FieldGatherOverride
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
import com.example.ui.theme.BronzeSubtleBg
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.CyanDrift
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EspressoCard
import com.example.ui.theme.EspressoDeepest
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private enum class ConfigSection(val label: String) {
    FIELD("Field"),
    LOOPS("Loops"),
    SHIELD("Shield"),
    SYSTEM("System")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationScreen(
    activeProfile: MacroProfile,
    profiles: List<MacroProfile> = emptyList(),
    canDeleteProfile: Boolean,
    runtimeState: MacroRuntimeState,
    afkPreferences: AfkPreferences,
    floatingTabState: FloatingTabState,
    onSaveProfile: (MacroProfile) -> Unit,
    onRestorePreviousProfileVersion: (String) -> Unit = {},
    onDeleteProfile: (String) -> Unit,
    onApplyHivePreset: (MacroCatalog.HivePreset) -> Unit,
    onUpdatePreferences: ((AfkPreferences) -> AfkPreferences) -> Unit,
    onTestWebhook: (String) -> Unit,
    onSelectFloatingCorner: (FloatingCorner) -> Unit,
    onExportConfigJson: () -> String,
    onImportConfigJson: (String) -> Unit,
    onCheckForCloudUpdates: () -> Unit,
    onTriggerSafeHiveRoll: () -> Unit = {},
    onTriggerSafeFeedUntilGifted: () -> Unit = {},
    onTriggerSafeMutationRoll: () -> Unit = {},
    systemOverlayActive: Boolean = false,
    onToggleSystemOverlay: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var draft by remember(activeProfile.id, activeProfile.updatedAt) { mutableStateOf(activeProfile) }
    var selectedSection by remember { mutableStateOf(ConfigSection.FIELD) }
    var settingsSearch by remember { mutableStateOf("") }
    var showFieldPicker by remember { mutableStateOf(false) }
    var showRotationPicker by remember { mutableStateOf(false) }
    var showPerFieldOverrideDialog by remember { mutableStateOf(false) }
    var showQuestBearPicker by remember { mutableStateOf(false) }
    var showHiveGuideDialog by remember { mutableStateOf(false) }
    var backupStatusText by remember { mutableStateOf<String?>(null) }
    var vipUrlDraft by remember(afkPreferences.vipServerUrl) { mutableStateOf(afkPreferences.vipServerUrl) }
    var webhookUrlDraft by remember(afkPreferences.discordWebhookUrl) { mutableStateOf(afkPreferences.discordWebhookUrl) }
    var chatWatchDraft by remember(afkPreferences.chatWatchKeyword) { mutableStateOf(afkPreferences.chatWatchKeyword) }
    val buildGuide = remember(draft.name, draft.targetField, draft.gearTargetTier) {
        MacroCatalog.hiveBuildGuide(draft)
    }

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

    val hasUnsavedChanges = draft != activeProfile
    val selectedGivers = remember(draft.questGivers) {
        draft.questGivers.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val rotationSet = remember(draft.rotationFields) {
        draft.rotationFields.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val perFieldOverrides = remember(draft.perFieldOverrides) {
        MacroCatalog.parsePerFieldOverrides(draft.perFieldOverrides)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                Text("SETTINGS", style = MaterialTheme.typography.headlineSmall, color = CreamPrimary, fontWeight = FontWeight.Bold)
                Text("Tune your field strategy, automation and device behaviour.", style = MaterialTheme.typography.bodySmall, color = CreamSecondary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = settingsSearch,
                    onValueChange = { settingsSearch = it.take(40) },
                    modifier = Modifier.fillMaxWidth().testTag("automation_settings_search"),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search settings", tint = HoneyGold) },
                    placeholder = { Text("Find a settings section…") },
                    label = { Text("Quick settings search") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HoneyGold,
                        unfocusedBorderColor = BronzePrimary,
                        focusedLabelColor = HoneyGlow,
                        unfocusedLabelColor = CreamSecondary,
                        focusedTextColor = CreamPrimary,
                        unfocusedTextColor = CreamPrimary,
                        cursorColor = HoneyGold
                    )
                )
                val search = settingsSearch.trim().lowercase(Locale.ROOT)
                val quickMatches = if (search.isBlank()) emptyList() else ConfigSection.entries.filter { section ->
                    val terms = when (section) {
                        ConfigSection.FIELD -> listOf("field", "flower", "token", "pollen", "nectar", "gather")
                        ConfigSection.LOOPS -> listOf("loop", "pattern", "rotation", "movement", "drift", "path")
                        ConfigSection.SHIELD -> listOf("shield", "safety", "battery", "thermal", "guard", "notification", "alert")
                        ConfigSection.SYSTEM -> listOf("system", "device", "overlay", "discord", "backup", "profile", "accessibility", "webhook")
                    }
                    section.label.lowercase(Locale.ROOT).contains(search) || terms.any { it.contains(search) || search.contains(it) }
                }
                if (search.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    if (quickMatches.isEmpty()) {
                        Text("No matching section. Try field, movement, safety or device.", style = MaterialTheme.typography.bodySmall, color = CreamSecondary)
                    } else {
                        Text("JUMP TO", style = MaterialTheme.typography.labelSmall, color = BronzeBright)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            quickMatches.forEach { section ->
                                BronzeChipButton(
                                    label = section.label,
                                    selected = selectedSection == section,
                                    onClick = { selectedSection = section; settingsSearch = "" },
                                    testTag = "settings_search_jump_" + section.name.lowercase(Locale.ROOT)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1. Clean Profile Header & Save Bar
        item {
            BronzePanelCard(highlighted = hasUnsavedChanges) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "PROFILE CONFIGURATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright
                    )
                    if (hasUnsavedChanges) {
                        StatusPillBadge(text = "UNSAVED", accentColor = HoneyGold)
                    }
                }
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
                Spacer(Modifier.height(10.dp))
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
                        Text(if (hasUnsavedChanges) "Save Changes" else "Save Profile")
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

                if (draft.id.isNotBlank()) {
                    BronzeOutlinedButton(
                        onClick = { onRestorePreviousProfileVersion(draft.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Rounded.History, contentDescription = "Restore profile version", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore previous saved version")
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "One-tap presets",
                        tint = HoneyGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "1-TAP HIVE PRESETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    MacroCatalog.hivePresets.forEach { preset ->
                        BronzeChipButton(
                            label = preset.title,
                            selected = draft.name == preset.profileName && draft.targetField == preset.targetField,
                            onClick = { onApplyHivePreset(preset) },
                            testTag = "automation_preset_${preset.id}"
                        )
                    }
                }
            }
        }

        // 2. Category Switcher Bar
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ConfigSection.entries.forEach { section ->
                    BronzeChipButton(
                        label = section.label,
                        selected = selectedSection == section,
                        onClick = { selectedSection = section },
                        modifier = Modifier.weight(1f),
                        testTag = "config_tab_${section.name.lowercase()}"
                    )
                }
            }
        }

        item {
            val sectionDescription = when (selectedSection) {
                ConfigSection.FIELD -> "Choose where to farm and how movement is organised."
                ConfigSection.LOOPS -> "Control gathering cycles, conversion timing and repeat behaviour."
                ConfigSection.SHIELD -> "Configure drift protection and safeguards that keep runs stable."
                ConfigSection.SYSTEM -> "Manage overlays, notifications, backups and connected services."
            }
            Text(sectionDescription, style = MaterialTheme.typography.bodySmall, color = CreamSecondary, modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 1.dp))
        }

        // 3. Section Content
        when (selectedSection) {
            ConfigSection.FIELD -> {
                item {
                    BronzePanelCard {
                        Text(
                            text = "TARGET FIELD & PATTERN",
                            style = MaterialTheme.typography.labelSmall,
                            color = BronzeBright
                        )
                        Spacer(Modifier.height(8.dp))

                        // Clean single-row field selector trigger instead of 17 chips
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EspressoDeepest.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showFieldPicker = true }
                                .testTag("automation_choose_field_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Target Field",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CreamMuted
                                    )
                                    Text(
                                        text = draft.targetField,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HoneyGlow,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Change",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CyanDrift
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Choose field",
                                        tint = CyanDrift,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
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
                                    label = label.substringBefore(" ("),
                                    selected = draft.gatherPattern == key,
                                    onClick = { draft = draft.copy(gatherPattern = key) }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        SettingSwitchRow(
                            title = "Multi-Field Rotation",
                            subtitle = if (draft.fieldRotationEnabled) {
                                "${rotationSet.size} fields • every ${draft.rotationMinutesPerField}m"
                            } else {
                                "Automatically rotate across chosen fields on a timer"
                            },
                            checked = draft.fieldRotationEnabled,
                            onCheckedChange = { draft = draft.copy(fieldRotationEnabled = it) }
                        )
                        if (draft.fieldRotationEnabled) {
                            BronzeOutlinedButton(
                                onClick = { showRotationPicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("automation_edit_rotation_fields_button")
                            ) {
                                Text(
                                    text = "Edit Rotation Fields (${rotationSet.size} selected)",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            BronzeSliderRow(
                                label = "Rotation Interval",
                                valueText = "${draft.rotationMinutesPerField}m / field",
                                value = draft.rotationMinutesPerField.toFloat().coerceIn(3f, 60f),
                                range = 3f..60f,
                                onValueChange = { draft = draft.copy(rotationMinutesPerField = it.roundToLong()) }
                            )
                            SettingSwitchRow(
                                title = "Reset to Hive Between Rotations",
                                subtitle = "Returns to hive before walking to the next field",
                                checked = afkPreferences.fieldCycleResetToHive,
                                onCheckedChange = { enabled ->
                                    onUpdatePreferences { it.copy(fieldCycleResetToHive = enabled) }
                                }
                            )
                            Spacer(Modifier.height(6.dp))
                            BronzeOutlinedButton(
                                onClick = { showPerFieldOverrideDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("automation_per_field_overrides_button")
                            ) {
                                Text(
                                    text = "Per-Field Pattern & Timer Overrides (${perFieldOverrides.size})",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            if (perFieldOverrides.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    perFieldOverrides.values.forEach { ov ->
                                        val shortField = ov.field
                                            .substringBefore(" Field")
                                            .substringBefore(" Forest")
                                            .substringBefore(" Patch")
                                        val patternShort = ov.pattern?.substringBefore("_") ?: "Def"
                                        val minsShort = ov.minutes?.let { "${it}m" } ?: "Def"
                                        StatusPillBadge(
                                            text = "$shortField: $patternShort • $minsShort",
                                            accentColor = CyanDrift
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Claimed Hive Slot (1-6)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CreamPrimary
                                )
                                Text(
                                    text = "Centers exit paths from your pad (#1 Left -> #6 Right)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamMuted
                                )
                            }
                            StatusPillBadge(text = "SLOT #${afkPreferences.hiveSlot}", accentColor = CyanDrift)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            (1..6).forEach { slot ->
                                BronzeChipButton(
                                    label = "#$slot",
                                    selected = afkPreferences.hiveSlot == slot,
                                    onClick = { onUpdatePreferences { it.copy(hiveSlot = slot) } },
                                    modifier = Modifier.weight(1f),
                                    testTag = "automation_hive_slot_$slot"
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        SettingSwitchRow(
                            title = "Auto-Claim Fallback if Slot is Taken",
                            subtitle = "If your chosen slot is occupied, automatically sweeps adjacent pads (1-6) to claim an open hive and realigns all walking paths",
                            checked = afkPreferences.autoClaimAnyAvailableHive,
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(autoClaimAnyAvailableHive = enabled) }
                            }
                        )
                    }
                }

                item {
                    BronzePanelCard {
                        Text(
                            text = "MOVEMENT & CAMERA CALIBRATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanDrift
                        )
                        SettingSwitchRow(
                            title = "Camera Align on Hive Reset",
                            subtitle = "Normalizes overhead camera angle & zoom after resetting",
                            checked = afkPreferences.cameraAlignOnReset,
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(cameraAlignOnReset = enabled) }
                            }
                        )
                        BronzeSliderRow(
                            label = "Zoom-Out Pinches",
                            valueText = "${afkPreferences.cameraZoomPinches}x",
                            value = afkPreferences.cameraZoomPinches.toFloat().coerceIn(0f, 4f),
                            range = 0f..4f,
                            onValueChange = { pinches ->
                                onUpdatePreferences { it.copy(cameraZoomPinches = pinches.roundToInt().coerceIn(0, 4)) }
                            }
                        )
                        BronzeSliderRow(
                            label = "Walk Speed Multiplier",
                            valueText = "${String.format(Locale.US, "%.2f", afkPreferences.walkSpeedMultiplier)}x",
                            value = afkPreferences.walkSpeedMultiplier.coerceIn(0.75f, 1.40f),
                            range = 0.75f..1.40f,
                            onValueChange = { mult ->
                                val snapped = (mult * 20f).roundToInt() / 20f
                                onUpdatePreferences { it.copy(walkSpeedMultiplier = snapped.coerceIn(0.75f, 1.40f)) }
                            }
                        )
                    }
                }
            }

            ConfigSection.LOOPS -> {
                item {
                    BronzePanelCard {
                        Text(
                            text = "AUTO QUESTS & TOKEN MAGNET",
                            style = MaterialTheme.typography.labelSmall,
                            color = BronzeBright
                        )
                        SettingSwitchRow(
                            title = "Auto Quests",
                            subtitle = "Accept, farm objectives, and turn in bear quests",
                            checked = draft.autoQuestsEnabled,
                            onCheckedChange = { draft = draft.copy(autoQuestsEnabled = it) }
                        )
                        if (draft.autoQuestsEnabled) {
                            BronzeOutlinedButton(
                                onClick = { showQuestBearPicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .testTag("automation_quest_bears_button")
                            ) {
                                Text(
                                    text = "Quest Bears (${selectedGivers.size}/${MacroCatalog.questGivers.size}): ${
                                        selectedGivers.take(3).joinToString(", ").ifBlank { "None selected" }
                                    }${if (selectedGivers.size > 3) " +${selectedGivers.size - 3}" else ""}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                            text = "HIVE & GEAR PROGRESSION",
                            style = MaterialTheme.typography.labelSmall,
                            color = BronzeBright
                        )
                        SettingSwitchRow(
                            title = "Auto Hive Upgrade",
                            subtitle = "Build-aware keeper detection + OCR-guarded Royal Jelly safety",
                            checked = draft.autoHiveUpgradeEnabled,
                            onCheckedChange = { draft = draft.copy(autoHiveUpgradeEnabled = it) }
                        )
                        if (draft.autoHiveUpgradeEnabled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                StatusPillBadge(text = buildGuide.buildLabel, accentColor = CyanDrift)
                                BronzeOutlinedButton(
                                    onClick = { showHiveGuideDialog = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("automation_hive_guide_button")
                                ) {
                                    Text("View Build Guide", style = MaterialTheme.typography.labelMedium)
                                }
                            }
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
                            SettingSwitchRow(
                                title = "Safe OCR Jelly-Roll Guard",
                                subtitle = "Only rolls when Screen Vision OCR is active; stops immediately on Gifted/Mythic/Keeper",
                                checked = afkPreferences.safeJellyRollEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePreferences { it.copy(safeJellyRollEnabled = enabled) }
                                }
                            )
                            Text(
                                text = "Royal Jelly Hotbar Slot",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                (1..7).forEach { slot ->
                                    BronzeChipButton(
                                        label = "#$slot",
                                        selected = afkPreferences.jellyHotbarSlot == slot,
                                        onClick = { onUpdatePreferences { it.copy(jellyHotbarSlot = slot) } },
                                        modifier = Modifier.weight(1f),
                                        testTag = "automation_jelly_slot_$slot"
                                    )
                                }
                            }
                            BronzeSliderRow(
                                label = "Max Royal Jellies / Pass",
                                valueText = "${afkPreferences.maxJellyPerPass} RJ",
                                value = afkPreferences.maxJellyPerPass.toFloat().coerceIn(5f, 150f),
                                range = 5f..150f,
                                onValueChange = { cap ->
                                    onUpdatePreferences { it.copy(maxJellyPerPass = cap.roundToInt().coerceIn(5, 150)) }
                                }
                            )
                            BronzeAccentButton(
                                onClick = onTriggerSafeHiveRoll,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .testTag("automation_safe_roll_button")
                            ) {
                                Text("Safe Auto-Roll Now (${buildGuide.buildLabel})")
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "FEED UNTIL GIFTED (TREAT SLOT #${afkPreferences.feedTreatHotbarSlot})",
                                style = MaterialTheme.typography.labelSmall,
                                color = HoneyGlow
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                (1..7).forEach { slot ->
                                    BronzeChipButton(
                                        label = "#$slot",
                                        selected = afkPreferences.feedTreatHotbarSlot == slot,
                                        onClick = { onUpdatePreferences { it.copy(feedTreatHotbarSlot = slot) } },
                                        modifier = Modifier.weight(1f),
                                        testTag = "automation_treat_slot_$slot"
                                    )
                                }
                            }
                            BronzeOutlinedButton(
                                onClick = onTriggerSafeFeedUntilGifted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .testTag("automation_feed_gifted_button")
                            ) {
                                Text("Auto-Feed Until Gifted (OCR Guard)")
                            }

                            Text(
                                text = "MUTATION ROLLER (NEON #${afkPreferences.neonberryHotbarSlot} + BITTER #${afkPreferences.bitterberryHotbarSlot})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanDrift
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                            ) {
                                (1..7).forEach { slot ->
                                    BronzeChipButton(
                                        label = "N$slot",
                                        selected = afkPreferences.neonberryHotbarSlot == slot,
                                        onClick = { onUpdatePreferences { it.copy(neonberryHotbarSlot = slot) } },
                                        modifier = Modifier.weight(1f),
                                        testTag = "automation_neon_slot_$slot"
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                (1..7).forEach { slot ->
                                    BronzeChipButton(
                                        label = "B$slot",
                                        selected = afkPreferences.bitterberryHotbarSlot == slot,
                                        onClick = { onUpdatePreferences { it.copy(bitterberryHotbarSlot = slot) } },
                                        modifier = Modifier.weight(1f),
                                        testTag = "automation_bitter_slot_$slot"
                                    )
                                }
                            }
                            BronzeOutlinedButton(
                                onClick = onTriggerSafeMutationRoll,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .testTag("automation_mutation_roll_button")
                            ) {
                                Text("Roll Build Mutation (${buildGuide.buildLabel})")
                            }

                            SettingSwitchRow(
                                title = "SSA & Amulet OCR Guard",
                                subtitle = runtimeState.amuletOcrHint.ifBlank {
                                    "Evaluates Supreme Star / Ant Amulet rolls against your hive color"
                                },
                                checked = afkPreferences.amuletOcrGuardEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePreferences { it.copy(amuletOcrGuardEnabled = enabled) }
                                }
                            )
                            SettingSwitchRow(
                                title = "Robo Bear Card Scanner",
                                subtitle = runtimeState.roboCardHint.ifBlank {
                                    "Picks best of 3 upgrade cards for your active hive build"
                                },
                                checked = afkPreferences.roboCardScannerEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePreferences { it.copy(roboCardScannerEnabled = enabled) }
                                }
                            )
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
                                        label = label.substringBefore(" /"),
                                        selected = draft.gearTargetTier == key,
                                        onClick = { draft = draft.copy(gearTargetTier = key) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ConfigSection.SHIELD -> {
                item {
                    BronzePanelCard(highlighted = true) {
                        Text(
                            text = "ANTI-BAN & ANTI-FIELD DRIFT",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSafe
                        )
                        SettingSwitchRow(
                            title = "Integrated Anti-Ban Shield",
                            subtitle = "Gaussian tap timing variance + organic Bezier arcs",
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
                                modifier = Modifier.size(92.dp)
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

                item {
                    BronzePanelCard {
                        Text(
                            text = "AUTO-RECONNECT WATCHDOG",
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
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = vipUrlDraft,
                            onValueChange = {
                                vipUrlDraft = it.take(260)
                                onUpdatePreferences { prefs -> prefs.copy(vipServerUrl = vipUrlDraft) }
                            },
                            label = { Text("VIP Private Server Link (Optional)") },
                            placeholder = { Text("https://www.roblox.com/games/1537690962?privateServerLinkCode=...") },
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
                                .testTag("automation_vip_server_input")
                        )
                        Spacer(Modifier.height(6.dp))
                        SettingSwitchRow(
                            title = "Frozen-Frame Watchdog (45s+)",
                            subtitle = "Forces recovery/rejoin if Roblox display freezes while macro runs",
                            checked = afkPreferences.frozenWatchdogEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(frozenWatchdogEnabled = enabled) } }
                        )
                        SettingSwitchRow(
                            title = "Chat & Whisper OCR Alert",
                            subtitle = "Watches in-game chat for whispers, trades & mentions",
                            checked = afkPreferences.chatAlertEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(chatAlertEnabled = enabled) } }
                        )
                        if (afkPreferences.chatAlertEnabled) {
                            SettingSwitchRow(
                                title = "Auto-Pause Macro on Chat Mention",
                                subtitle = "Immediately pauses movement when someone whispers/pings you",
                                checked = afkPreferences.pauseOnChatMention,
                                onCheckedChange = { enabled -> onUpdatePreferences { it.copy(pauseOnChatMention = enabled) } }
                            )
                            Spacer(Modifier.height(4.dp))
                            OutlinedTextField(
                                value = chatWatchDraft,
                                onValueChange = {
                                    chatWatchDraft = it.take(40)
                                    onUpdatePreferences { prefs -> prefs.copy(chatWatchKeyword = chatWatchDraft) }
                                },
                                label = { Text("Custom Chat Keyword / Roblox Username") },
                                placeholder = { Text("e.g., your username or 'sprout'") },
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
                                    .testTag("automation_chat_keyword_input")
                            )
                        }
                    }
                }
            }

            ConfigSection.SYSTEM -> {
                item {
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "PERMISSIONS & OVERLAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = BronzeBright
                            )
                            StatusPillBadge(
                                text = if (runtimeState.accessibilityConnected) "ACCESSIBILITY ON" else "ACCESSIBILITY OFF",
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

                        Spacer(Modifier.height(10.dp))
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
                                    label = corner.label.split(" ").joinToString(" ") { it.take(3) },
                                    selected = floatingTabState.corner == corner,
                                    onClick = { onSelectFloatingCorner(corner) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        SettingSwitchRow(
                            title = "Floating Window Over Roblox",
                            subtitle = "Displays draggable live HUD directly over Roblox game window",
                            checked = systemOverlayActive,
                            onCheckedChange = { onToggleSystemOverlay() }
                        )
                        SettingSwitchRow(
                            title = "Show Floating Tab In-App",
                            subtitle = "Keep corner Pause & Settings tab visible",
                            checked = afkPreferences.floatingTapEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(floatingTapEnabled = enabled) } }
                        )
                        SettingSwitchRow(
                            title = "OLED Night Dimmer",
                            subtitle = "Dims screen directly over Roblox during overnight AFK (tap pill to wake)",
                            checked = afkPreferences.oledNightDimmer,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(oledNightDimmer = enabled) } }
                        )
                        SettingSwitchRow(
                            title = "Anti-Idle Micro-Jump (~90s)",
                            subtitle = "Periodic micro-jump prevents 20m Roblox idle disconnect",
                            checked = afkPreferences.antiIdleJumpEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(antiIdleJumpEnabled = enabled) } },
                            switchTestTag = "automation_anti_idle_jump_switch"
                        )
                        SettingSwitchRow(
                            title = "Keep Screen Awake",
                            subtitle = "Prevents sleep lock while macro is running",
                            checked = afkPreferences.stayAwakeDuringMacro,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(stayAwakeDuringMacro = enabled) } }
                        )
                        SettingSwitchRow(
                            title = "Haptic & Audio Feedback",
                            subtitle = "Vibrate on pill taps & chime on milestones",
                            checked = afkPreferences.hapticFeedbackEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(hapticFeedbackEnabled = enabled) } }
                        )
                        SettingSwitchRow(
                            title = "Audio Chime Alerts",
                            subtitle = "Play soft tones on goal reached, rare spawns & rotation",
                            checked = afkPreferences.audioAlertsEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(audioAlertsEnabled = enabled) } }
                        )
                        SettingSwitchRow(
                            title = "Thermal Guard",
                            subtitle = "Auto-pauses at ${afkPreferences.maxTempCelsius.toInt()}°C (now ${String.format(Locale.US, "%.1f", runtimeState.batteryTempC)}°C)",
                            checked = afkPreferences.thermalGuardEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(thermalGuardEnabled = enabled) } }
                        )
                        SettingSwitchRow(
                            title = "Low-Battery Auto-Stop",
                            subtitle = "Throttles vision <=30% and stops unplugged at ${afkPreferences.minBatteryPercent}%",
                            checked = afkPreferences.lowBatteryGuardEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(lowBatteryGuardEnabled = enabled) } }
                        )
                        if (afkPreferences.lowBatteryGuardEnabled) {
                            BronzeSliderRow(
                                label = "Min Battery Cutoff",
                                valueText = "${afkPreferences.minBatteryPercent}%",
                                value = afkPreferences.minBatteryPercent.toFloat(),
                                range = 5f..40f,
                                onValueChange = { valPct -> onUpdatePreferences { it.copy(minBatteryPercent = valPct.roundToInt()) } }
                            )
                        }
                        SettingSwitchRow(
                            title = "Auto-Save Session Analytics",
                            subtitle = "Logs completed AFK runs to Firestore on Stop",
                            checked = afkPreferences.autoSaveSessionOnStop,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(autoSaveSessionOnStop = enabled) } }
                        )
                    }
                }

                item {
                    BronzePanelCard {
                        Text(
                            text = "HONEY GOAL & AFK SCHEDULE",
                            style = MaterialTheme.typography.labelSmall,
                            color = BronzeBright
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MacroCatalog.honeyGoalPresets.forEach { (amount, label) ->
                                BronzeChipButton(
                                    label = label,
                                    selected = afkPreferences.honeyGoalAmount == amount,
                                    onClick = { onUpdatePreferences { it.copy(honeyGoalAmount = amount) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Max AFK Duration",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MacroCatalog.sessionLimitOptions.forEach { (mins, label) ->
                                BronzeChipButton(
                                    label = label,
                                    selected = afkPreferences.maxSessionMinutes == mins,
                                    onClick = { onUpdatePreferences { it.copy(maxSessionMinutes = mins) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        SettingSwitchRow(
                            title = "Time-of-Day Stop Schedule",
                            subtitle = "Auto-stops macro when local clock hits Stop Hour",
                            checked = afkPreferences.scheduleEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(scheduleEnabled = enabled) } }
                        )
                        if (afkPreferences.scheduleEnabled) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Start: ${String.format(Locale.US, "%02d:00", afkPreferences.scheduleStartHour)}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HoneyGlow
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BronzeOutlinedButton(
                                            onClick = {
                                                onUpdatePreferences { it.copy(scheduleStartHour = (it.scheduleStartHour + 23) % 24) }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f).testTag("automation_schedule_start_minus")
                                        ) { Text("-1h", style = MaterialTheme.typography.labelSmall) }
                                        BronzeOutlinedButton(
                                            onClick = {
                                                onUpdatePreferences { it.copy(scheduleStartHour = (it.scheduleStartHour + 1) % 24) }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f).testTag("automation_schedule_start_plus")
                                        ) { Text("+1h", style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Stop: ${String.format(Locale.US, "%02d:00", afkPreferences.scheduleStopHour)}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CyanDrift
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BronzeOutlinedButton(
                                            onClick = {
                                                onUpdatePreferences { it.copy(scheduleStopHour = (it.scheduleStopHour + 23) % 24) }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f).testTag("automation_schedule_stop_minus")
                                        ) { Text("-1h", style = MaterialTheme.typography.labelSmall) }
                                        BronzeOutlinedButton(
                                            onClick = {
                                                onUpdatePreferences { it.copy(scheduleStopHour = (it.scheduleStopHour + 1) % 24) }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f).testTag("automation_schedule_stop_plus")
                                        ) { Text("+1h", style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        SettingSwitchRow(
                            title = "Overnight Profile Auto-Switch",
                            subtitle = if (afkPreferences.dayNightProfileSwitchEnabled && afkPreferences.overnightProfileName.isNotBlank()) {
                                "Switches to '${afkPreferences.overnightProfileName}' at ${String.format(Locale.US, "%02d:00", afkPreferences.scheduleStartHour)}"
                            } else {
                                "Automatically activates your chosen overnight profile at Start Hour"
                            },
                            checked = afkPreferences.dayNightProfileSwitchEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(dayNightProfileSwitchEnabled = enabled) } },
                            switchTestTag = "automation_day_night_switch"
                        )
                        if (afkPreferences.dayNightProfileSwitchEnabled && profiles.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                profiles.forEach { profileItem ->
                                    BronzeChipButton(
                                        label = profileItem.name,
                                        selected = afkPreferences.overnightProfileName.equals(profileItem.name, ignoreCase = true),
                                        onClick = {
                                            onUpdatePreferences { it.copy(overnightProfileName = profileItem.name) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    BronzePanelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "DISCORD WEBHOOK ALERTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = BronzeBright
                            )
                            if (runtimeState.discordMessagesSent > 0) {
                                StatusPillBadge(text = "SENT ${runtimeState.discordMessagesSent}", accentColor = EmeraldSafe)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = webhookUrlDraft,
                            onValueChange = {
                                webhookUrlDraft = it.take(320)
                                onUpdatePreferences { prefs -> prefs.copy(discordWebhookUrl = webhookUrlDraft) }
                            },
                            label = { Text("Discord Webhook URL") },
                            placeholder = { Text("https://discord.com/api/webhooks/...") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HoneyGold,
                                unfocusedBorderColor = BronzePrimary,
                                focusedLabelColor = HoneyGlow,
                                unfocusedLabelColor = CreamSecondary,
                                focusedTextColor = CreamPrimary,
                                unfocusedTextColor = CreamPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("automation_discord_webhook_input")
                        )
                        SettingSwitchRow(
                            title = "Hourly Honey Report Embed",
                            subtitle = "Honey/hr, tokens, conversions & temp every 60m",
                            checked = afkPreferences.discordHourlyReportEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(discordHourlyReportEnabled = enabled) } }
                        )
                        SettingSwitchRow(
                            title = "Instant Event & Disconnect Alerts",
                            subtitle = "Disconnects, bosses, sprouts, goals & battery guard",
                            checked = afkPreferences.discordAlertsEnabled,
                            onCheckedChange = { enabled -> onUpdatePreferences { it.copy(discordAlertsEnabled = enabled) } }
                        )
                        Spacer(Modifier.height(6.dp))
                        BronzeOutlinedButton(
                            onClick = { onTestWebhook(webhookUrlDraft) },
                            modifier = Modifier.fillMaxWidth().testTag("automation_test_webhook_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send test Discord webhook",
                                tint = HoneyGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Send Test Webhook Ping")
                        }
                    }
                }

                item {
                    BronzePanelCard {
                        Text(
                            text = "CLOUD SYNC, BACKUP & ACCOUNT",
                            style = MaterialTheme.typography.labelSmall,
                            color = BronzeBright
                        )
                        Spacer(Modifier.height(8.dp))
                        BronzeAccentButton(
                            onClick = onCheckForCloudUpdates,
                            modifier = Modifier.fillMaxWidth().testTag("automation_cloud_update_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = "Sync latest cloud scripts and files",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Cloud Scripts & Templates")
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BronzeOutlinedButton(
                                onClick = {
                                    val json = onExportConfigJson()
                                    clipboardManager.setText(AnnotatedString(json))
                                    backupStatusText = "Copied JSON backup (${json.length} chars)"
                                },
                                modifier = Modifier.weight(1f).testTag("automation_export_json_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy config JSON",
                                    tint = HoneyGlow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("Copy JSON", style = MaterialTheme.typography.labelMedium)
                            }
                            BronzePrimaryButton(
                                onClick = {
                                    val raw = clipboardManager.getText()?.text.orEmpty()
                                    if (raw.isBlank()) {
                                        backupStatusText = "Clipboard empty — copy a config JSON first"
                                    } else {
                                        onImportConfigJson(raw)
                                        backupStatusText = "Processed JSON import from clipboard"
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("automation_import_json_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = "Paste and import config JSON",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("Paste & Import", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        backupStatusText?.let { status ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = status,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanDrift
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        BronzeOutlinedButton(
                            onClick = onSignOut,
                            contentColor = CoralAlert,
                            modifier = Modifier.fillMaxWidth().testTag("automation_sign_out_button")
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
    }

    if (showFieldPicker) {
        FieldPickerDialog(
            title = "Select Target Field",
            selectedField = draft.targetField,
            onSelect = { field ->
                draft = draft.copy(targetField = field)
                showFieldPicker = false
            },
            onDismiss = { showFieldPicker = false }
        )
    }

    if (showRotationPicker) {
        RotationFieldsDialog(
            selectedFields = rotationSet,
            onSave = { updated ->
                draft = draft.copy(rotationFields = updated.joinToString(","))
                showRotationPicker = false
            },
            onDismiss = { showRotationPicker = false }
        )
    }

    if (showPerFieldOverrideDialog) {
        val candidateFields = (rotationSet + draft.targetField).filter { it.isNotBlank() }.distinct()
        PerFieldOverridesDialog(
            fields = candidateFields,
            initialOverrides = perFieldOverrides,
            defaultPattern = draft.gatherPattern,
            defaultMinutes = draft.rotationMinutesPerField,
            onSave = { updatedMap ->
                draft = draft.copy(perFieldOverrides = MacroCatalog.formatPerFieldOverrides(updatedMap))
                showPerFieldOverrideDialog = false
            },
            onDismiss = { showPerFieldOverrideDialog = false }
        )
    }

    if (showQuestBearPicker) {
        QuestGiversDialog(
            selectedGivers = selectedGivers,
            onSave = { updated ->
                draft = draft.copy(questGivers = updated.joinToString(","))
                showQuestBearPicker = false
            },
            onDismiss = { showQuestBearPicker = false }
        )
    }

    if (showHiveGuideDialog) {
        HiveBuildGuideDialog(
            guide = buildGuide,
            strategyName = MacroCatalog.hiveStrategies.firstOrNull { it.first == draft.hiveUpgradeStrategy }?.second
                ?: draft.hiveUpgradeStrategy,
            activeKeepers = MacroCatalog.targetKeepersForStrategy(draft).sorted(),
            onDismiss = { showHiveGuideDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PerFieldOverridesDialog(
    fields: List<String>,
    initialOverrides: Map<String, FieldGatherOverride>,
    defaultPattern: String,
    defaultMinutes: Long,
    onSave: (Map<String, FieldGatherOverride>) -> Unit,
    onDismiss: () -> Unit
) {
    var working by remember { mutableStateOf(initialOverrides) }
    var activeField by remember { mutableStateOf(fields.firstOrNull().orEmpty()) }
    val currentOverride = working[activeField] ?: FieldGatherOverride(field = activeField)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = {
            Text(
                text = "Per-Field Gather Overrides",
                color = HoneyGlow,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Select Field to Customize",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fields.forEach { fieldName ->
                        val shortName = fieldName
                            .substringBefore(" Field")
                            .substringBefore(" Forest")
                            .substringBefore(" Patch")
                        val hasCustom = working.containsKey(fieldName)
                        BronzeChipButton(
                            label = if (hasCustom) "$shortName*" else shortName,
                            selected = activeField == fieldName,
                            onClick = { activeField = fieldName }
                        )
                    }
                }

                if (activeField.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EspressoDeepest,
                        border = BorderStroke(1.dp, BronzeDark)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = activeField,
                                style = MaterialTheme.typography.titleSmall,
                                color = HoneyGlow
                            )
                            Text(
                                text = "Pattern Override (Default: ${defaultPattern.substringBefore("_")})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BronzeChipButton(
                                    label = "Default",
                                    selected = currentOverride.pattern == null,
                                    onClick = {
                                        val next = currentOverride.copy(pattern = null)
                                        working = if (next.pattern == null && next.minutes == null) {
                                            working - activeField
                                        } else {
                                            working + (activeField to next)
                                        }
                                    }
                                )
                                MacroCatalog.patterns.forEach { (key, label) ->
                                    BronzeChipButton(
                                        label = label.substringBefore(" ("),
                                        selected = currentOverride.pattern == key,
                                        onClick = {
                                            working = working + (activeField to currentOverride.copy(pattern = key))
                                        }
                                    )
                                }
                            }

                            Text(
                                text = "Timer Override (Default: ${defaultMinutes}m)",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BronzeChipButton(
                                    label = "Default",
                                    selected = currentOverride.minutes == null,
                                    onClick = {
                                        val next = currentOverride.copy(minutes = null)
                                        working = if (next.pattern == null && next.minutes == null) {
                                            working - activeField
                                        } else {
                                            working + (activeField to next)
                                        }
                                    }
                                )
                                listOf(5L, 10L, 15L, 20L, 30L, 45L).forEach { mins ->
                                    BronzeChipButton(
                                        label = "${mins}m",
                                        selected = currentOverride.minutes == mins,
                                        onClick = {
                                            working = working + (activeField to currentOverride.copy(minutes = mins))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            BronzeAccentButton(
                onClick = { onSave(working) },
                modifier = Modifier.testTag("automation_per_field_save_button")
            ) {
                Text("Save Overrides")
            }
        },
        dismissButton = {
            BronzeOutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun FieldPickerDialog(
    title: String,
    selectedField: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = { Text(title, color = HoneyGlow, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                MacroCatalog.fields.forEach { field ->
                    val isSelected = field == selectedField
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) BronzeSubtleBg else EspressoDeepest,
                        border = BorderStroke(1.dp, if (isSelected) HoneyGold else BronzeDark.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(field) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = field,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) HoneyGlow else CreamPrimary,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = HoneyGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            BronzeOutlinedButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun QuestGiversDialog(
    selectedGivers: Set<String>,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var working by remember { mutableStateOf(selectedGivers) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = {
            Text(
                text = "Quest Bears & Bees (${working.size}/${MacroCatalog.questGivers.size})",
                color = HoneyGlow,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    BronzeOutlinedButton(
                        onClick = { working = MacroCatalog.questGivers.toSet() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Select All", style = MaterialTheme.typography.labelSmall)
                    }
                    BronzeOutlinedButton(
                        onClick = { working = setOf("Polar Bear", "Bucko Bee") },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Blue Default", style = MaterialTheme.typography.labelSmall)
                    }
                }
                MacroCatalog.questGivers.forEach { giver ->
                    val checked = giver in working
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                working = if (checked) working - giver else working + giver
                            }
                            .padding(vertical = 3.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                working = if (checked) working - giver else working + giver
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = HoneyGold,
                                checkmarkColor = EspressoDeepest,
                                uncheckedColor = CreamMuted
                            )
                        )
                        Text(
                            text = giver,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (checked) HoneyGlow else CreamPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            BronzeAccentButton(onClick = { onSave(working) }) { Text("Apply") }
        },
        dismissButton = {
            BronzeOutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RotationFieldsDialog(
    selectedFields: Set<String>,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var working by remember { mutableStateOf(selectedFields) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = { Text("Rotation Fields (${working.size})", color = HoneyGlow, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                MacroCatalog.fields.forEach { field ->
                    val checked = field in working
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                working = if (checked) {
                                    (working - field).ifEmpty { setOf(field) }
                                } else {
                                    working + field
                                }
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                working = if (checked) {
                                    (working - field).ifEmpty { setOf(field) }
                                } else {
                                    working + field
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = HoneyGold,
                                checkmarkColor = EspressoDeepest,
                                uncheckedColor = CreamMuted
                            )
                        )
                        Text(
                            text = field,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (checked) HoneyGlow else CreamPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            BronzeAccentButton(onClick = { onSave(working) }) { Text("Apply") }
        },
        dismissButton = {
            BronzeOutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun HiveBuildGuideDialog(
    guide: MacroCatalog.HiveBuildGuide,
    strategyName: String,
    activeKeepers: List<String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoCard,
        title = {
            Text(
                text = guide.buildLabel,
                color = HoneyGlow,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                StatusPillBadge(text = strategyName, accentColor = CyanDrift)
                Text(
                    text = guide.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamPrimary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EspressoDeepest,
                    border = BorderStroke(1.dp, BronzeDark)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "OCR AUTO-STOP KEEPER LIST",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSafe
                        )
                        Text(
                            text = activeKeepers.joinToString(", "),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamSecondary
                        )
                    }
                }
                Text(
                    text = "Tip: ${guide.avoidTips}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HoneyGlow
                )
            }
        },
        confirmButton = {
            BronzeAccentButton(onClick = onDismiss) { Text("Got It") }
        }
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String? = null
) {
    Surface(
        color = EspressoDeepest.copy(alpha = 0.42f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BronzeDark.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp)
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
            ),
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
      }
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
