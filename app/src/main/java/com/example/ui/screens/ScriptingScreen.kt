package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ScriptParseResult
import com.example.model.MacroCatalog
import com.example.model.MacroScript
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScriptingScreen(
    scripts: List<MacroScript>,
    selectedScriptId: String?,
    validateScript: (String) -> ScriptParseResult,
    onSelectScript: (MacroScript?) -> Unit,
    onRunScript: (MacroScript) -> Unit,
    onSaveScript: (MacroScript) -> Unit,
    onDeleteScript: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var editingScript by remember {
        mutableStateOf(
            MacroScript(
                title = "New AFK Loop",
                description = "Custom Revolution script",
                category = "CUSTOM",
                loopCount = 0L,
                estimatedCycleSec = 90L,
                scriptBody = "MOVE_TO FIELD=PineTree BEZIER=true;\nPATTERN CORNER_SNAKE JITTER=18%;\nCOLLECT_TOKENS PRIORITY=LINK_AND_ABILITY;\nDRIFT_CHECK SENSITIVITY=85;",
                antiBanWrapped = true,
                pinned = false
            )
        )
    }

    val parseResult = remember(editingScript.scriptBody) {
        validateScript(editingScript.scriptBody)
    }

    val snippetTokens = listOf(
        "MOVE_TO FIELD=PepperPatch BEZIER=true;" to "+ MOVE_TO",
        "PATTERN BOWTIE_DRIFT JITTER=20%;" to "+ PATTERN",
        "COLLECT_TOKENS PRIORITY=MYTHIC_PRIORITY;" to "+ TOKENS",
        "CONVERT_HIVE;" to "+ CONVERT",
        "CAMERA_ALIGN PINCHES=2;" to "+ CAMERA",
        "ZOOM_OUT PINCHES=2;" to "+ ZOOM_OUT",
        "PLACE_SPRINKLER TYPE=SupremeSaturator;" to "+ SPRINKLER",
        "USE_ITEM SLOT=2 ITEM=MicroConverter;" to "+ USE_ITEM",
        "ANT_CHALLENGE;" to "+ ANT",
        "ROBO_CHALLENGE ROUNDS=10;" to "+ ROBO",
        "WIND_SHRINE ITEM=CloudVial;" to "+ SHRINE",
        "STICKER_STACK;" to "+ STICKER",
        "BLEND RECIPE=Enzymes;" to "+ BLEND",
        "CLAIM_WORLD ID=wealth;" to "+ CLAIM_WORLD",
        "CHECK_VISION;" to "+ CHECK_VISION",
        "QUEST_CYCLE GIVERS=Polar,Bucko;" to "+ QUESTS",
        "HIVE_UPGRADE STRATEGY=BALANCED_SLOTS;" to "+ HIVE",
        "GEAR_UPGRADE TARGET=TIDE_POPPER;" to "+ GEAR",
        "DRIFT_CHECK SENSITIVITY=88 ANCHOR=CORNER_NW;" to "+ DRIFT",
        "ANTI_BAN_BREAK EVERY=25m;" to "+ ANTI-BAN",
        "RECONNECT_CHECK COOLDOWN=15s;" to "+ RECONNECT",
        "WAIT SECONDS=3;" to "+ WAIT"
    )

    var showCommands by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean Compact Header
        item {
            BronzePanelCard(highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Script Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = HoneyGlow
                        )
                        Text(
                            text = "Create or run custom AFK routines with anti-ban jitter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamSecondary
                        )
                    }
                    if (selectedScriptId != null) {
                        StatusPillBadge(text = "CUSTOM ACTIVE", accentColor = EmeraldSafe)
                    }
                }
            }
        }

        // Script Templates Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ONE-TAP BSS TEMPLATES",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    MacroCatalog.scriptTemplates.forEach { tpl ->
                        BronzeChipButton(
                            label = tpl.title,
                            selected = editingScript.title == tpl.title,
                            onClick = {
                                editingScript = MacroScript(
                                    title = tpl.title,
                                    description = tpl.description,
                                    category = tpl.category,
                                    scriptBody = tpl.scriptBody,
                                    antiBanWrapped = true
                                )
                            },
                            testTag = "script_template_${tpl.title.lowercase().replace(' ', '_')}"
                        )
                    }
                }
            }
        }

        // Script Editor Card
        item {
            BronzePanelCard(highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (editingScript.id.isBlank()) "NEW SCRIPT" else "EDITING SCRIPT",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BronzeOutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(editingScript.scriptBody)) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("script_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy script DSL", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Copy", style = MaterialTheme.typography.labelSmall)
                        }
                        BronzeOutlinedButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text
                                if (!pasted.isNullOrBlank()) {
                                    editingScript = editingScript.copy(scriptBody = pasted.take(4000))
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("script_paste_button")
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste script DSL", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Paste", style = MaterialTheme.typography.labelSmall)
                        }
                        BronzeOutlinedButton(
                            onClick = {
                                editingScript = MacroScript(
                                    title = "Custom AFK Script",
                                    description = "User-authored loop",
                                    category = "CUSTOM",
                                    loopCount = 0L,
                                    estimatedCycleSec = 60L,
                                    scriptBody = "RECONNECT_CHECK COOLDOWN=15s;\nMOVE_TO FIELD=PineTree BEZIER=true;\nPATTERN CORNER_SNAKE JITTER=18%;\nDRIFT_CHECK SENSITIVITY=85;",
                                    antiBanWrapped = true
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("script_new_draft_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "New script", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Blank", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = editingScript.title,
                    onValueChange = { editingScript = editingScript.copy(title = it.take(60)) },
                    label = { Text("Script Title") },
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
                        .testTag("script_title_input")
                )

                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroCatalog.scriptCategories.forEach { cat ->
                        BronzeChipButton(
                            label = cat.replace('_', ' '),
                            selected = editingScript.category == cat,
                            onClick = { editingScript = editingScript.copy(category = cat) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "DSL COMMAND SNIPPETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = BronzeBright
                    )
                    BronzeOutlinedButton(
                        onClick = { showCommands = !showCommands },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("script_toggle_snippets_button")
                    ) {
                        Text(
                            text = if (showCommands) "Hide Commands" else "+ Insert Command",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                AnimatedVisibility(
                    visible = showCommands,
                    enter = expandVertically(spring()) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            snippetTokens.forEach { (line, label) ->
                                BronzeChipButton(
                                    label = label,
                                    selected = false,
                                    onClick = {
                                        val updated = if (editingScript.scriptBody.isBlank()) line
                                        else "${editingScript.scriptBody.trimEnd()}\n$line"
                                        editingScript = editingScript.copy(scriptBody = updated.take(4000))
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = editingScript.scriptBody,
                    onValueChange = { editingScript = editingScript.copy(scriptBody = it.take(4000)) },
                    label = { Text("Revolution Script DSL") },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = HoneyGlow
                    ),
                    minLines = 6,
                    maxLines = 12,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HoneyGold,
                        unfocusedBorderColor = BronzePrimary,
                        focusedLabelColor = HoneyGlow,
                        unfocusedLabelColor = CreamSecondary,
                        focusedContainerColor = EspressoDeepest,
                        unfocusedContainerColor = EspressoDeepest
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("script_body_input")
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (parseResult.isValid) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = "Script syntax status",
                        tint = if (parseResult.isValid) EmeraldSafe else CoralAlert,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (parseResult.isValid) {
                            "${parseResult.steps.size} steps compiled • ~${(parseResult.steps.sumOf { it.estimatedMillis } / 1000L).coerceAtLeast(1L)}s/cycle"
                        } else {
                            parseResult.errors.firstOrNull() ?: "Invalid script"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (parseResult.isValid) EmeraldSafe else CoralAlert
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Wrap With Anti-Ban Jitter",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamPrimary
                        )
                        Text(
                            text = "Applies Gaussian timing variance to every script line",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamMuted
                        )
                    }
                    Switch(
                        checked = editingScript.antiBanWrapped,
                        onCheckedChange = { editingScript = editingScript.copy(antiBanWrapped = it) },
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

                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BronzeAccentButton(
                        onClick = {
                            val estSec = (parseResult.steps.sumOf { it.estimatedMillis } / 1000L).coerceIn(1L, 3600L)
                            onSaveScript(editingScript.copy(estimatedCycleSec = estSec))
                        },
                        enabled = parseResult.isValid && editingScript.title.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("script_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save script", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save to Cloud")
                    }

                    BronzePrimaryButton(
                        onClick = { onRunScript(editingScript) },
                        enabled = parseResult.isValid,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("script_run_draft_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Run script", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Run Now")
                    }
                }
            }
        }

        // Saved Scripts Library
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "SAVED CUSTOM SCRIPTS (${scripts.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = BronzeBright
                )
                if (selectedScriptId != null) {
                    BronzeOutlinedButton(
                        onClick = { onSelectScript(null) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Use Built-in Loop", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (scripts.isEmpty()) {
            item {
                BronzePanelCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = "No saved scripts", tint = BronzeBright)
                        Text(
                            text = "No custom scripts yet. Use the Script Studio above to save your first AFK routine.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamSecondary
                        )
                    }
                }
            }
        } else {
            items(scripts, key = { it.id }) { script ->
                val isSelected = script.id == selectedScriptId
                BronzePanelCard(highlighted = isSelected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = script.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) HoneyGlow else CreamPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${script.category} • ~${script.estimatedCycleSec}s/loop • ${if (script.loopCount == 0L) "Infinite AFK" else "${script.loopCount} loops"}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanDrift
                            )
                        }
                        if (isSelected) {
                            StatusPillBadge(text = "ACTIVE", accentColor = EmeraldSafe)
                        }
                    }

                    if (script.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = script.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BronzePrimaryButton(
                            onClick = { onRunScript(script) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Run script", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Run Script", style = MaterialTheme.typography.labelMedium)
                        }
                        BronzeOutlinedButton(
                            onClick = { editingScript = script },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Edit", style = MaterialTheme.typography.labelMedium)
                        }
                        BronzeOutlinedButton(
                            onClick = { onDeleteScript(script.id) },
                            contentColor = CoralAlert,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete script", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
