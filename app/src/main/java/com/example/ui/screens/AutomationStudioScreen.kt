package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.MacroScriptParser
import com.example.model.MacroScript
import com.example.ui.components.BronzeOutlinedButton
import com.example.ui.components.BronzePanelCard
import com.example.ui.theme.*

private val studioTemplates = listOf(
    "Simple field loop" to """MOVE_TO FIELD=PineTree
PATTERN CORNER_SNAKE JITTER=18%
COLLECT_TOKENS PRIORITY=LINK_AND_ABILITY
DRIFT_CHECK SENSITIVITY=86 ANCHOR=CORNER_NW
WAIT SECONDS=3""",
    "Vision check routine" to """CHECK_VISION
MOVE_TO FIELD=Bamboo
PATTERN DIAMOND_SWEEP JITTER=16%
COLLECT_TOKENS PRIORITY=ALL_TOKENS
CONVERT_HIVE"""
)

@Composable
fun AutomationStudioScreen(
    userId: String,
    onSaveScript: (MacroScript) -> Unit,
    modifier: Modifier = Modifier
) {
    var script by remember { mutableStateOf(studioTemplates.first().second) }
    var title by remember { mutableStateOf("My Automation Routine") }
    var showDryRun by remember { mutableStateOf(false) }
    val parsed = remember(script) { MacroScriptParser.parse(script) }
    val totalMillis = parsed.steps.sumOf { it.estimatedMillis }
    val minutes = totalMillis / 60_000
    val seconds = (totalMillis % 60_000) / 1_000

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("AUTOMATION STUDIO", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("Build and validate routines", color = CreamPrimary, style = MaterialTheme.typography.headlineSmall)
            Text("Edit a routine and get instant syntax feedback before saving it in Scripts.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
        }
        BronzePanelCard {
            Text("START FROM A TEMPLATE", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            studioTemplates.forEach { (title, body) ->
                BronzeOutlinedButton(onClick = { script = body }, modifier = Modifier.fillMaxWidth()) { Text(title) }
            }
        }
        BronzePanelCard {
            Text("ROUTINE EDITOR", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(60) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Routine name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CreamPrimary, unfocusedTextColor = CreamPrimary,
                    focusedBorderColor = HoneyGold, unfocusedBorderColor = CreamMuted,
                    focusedLabelColor = HoneyGlow, unfocusedLabelColor = CreamMuted,
                    cursorColor = HoneyGold
                )
            )
            OutlinedTextField(
                value = script,
                onValueChange = { script = it.take(12000) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp),
                label = { Text("Macro DSL") },
                minLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CreamPrimary,
                    unfocusedTextColor = CreamPrimary,
                    focusedBorderColor = HoneyGold,
                    unfocusedBorderColor = CreamMuted,
                    focusedLabelColor = HoneyGlow,
                    unfocusedLabelColor = CreamMuted,
                    cursorColor = HoneyGold
                )
            )
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${script.lines().size} lines", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                Text("${script.length}/12000 characters", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
        BronzePanelCard(highlighted = parsed.isValid) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("VALIDATION", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(if (parsed.isValid) "VALID" else "NEEDS FIXES", color = if (parsed.isValid) EmeraldSafe else CoralAlert, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            if (parsed.errors.isNotEmpty()) {
                parsed.errors.forEach { issue ->
                    Text("• $issue", color = CoralAlert, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 5.dp))
                }
            } else {
                Text("${parsed.steps.size} recognised instructions", color = EmeraldSafe, style = MaterialTheme.typography.bodyMedium)
                Text("Estimated pass time: ${minutes}m ${seconds}s", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                parsed.steps.forEach { step ->
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 9.dp)
                            .background(EspressoDeepest, RoundedCornerShape(10.dp)).padding(10.dp)
                    ) {
                        Text("${step.lineNumber}. ${step.command}", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(step.summary, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                        Text("${step.estimatedMillis} ms estimate", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        BronzePanelCard {
            Text("DRY-RUN SIMULATOR", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Preview the parsed instruction order and estimated timing without controlling the game or sending any input.",
                color = CreamSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            BronzeOutlinedButton(
                onClick = { showDryRun = parsed.isValid },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (showDryRun) "Refresh dry-run preview" else "Generate dry-run preview") }
            if (showDryRun && parsed.isValid) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("SIMULATED STEPS", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                    Text("${parsed.steps.size} steps • ${minutes}m ${seconds}s", color = HoneyGlow, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                parsed.steps.forEachIndexed { index, step ->
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .background(EspressoDeepest, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text("${index + 1}. ${step.command}", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text("Source line ${step.lineNumber} • ${step.estimatedMillis} ms estimate", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                        Text(step.summary, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(
                    "Preview only — timings are estimates. No Roblox controls, taps, movement or game actions are executed.",
                    color = HoneyGold,
                    style = MaterialTheme.typography.labelSmall
                )
            } else if (!parsed.isValid) {
                Text("Fix validation errors before generating a dry-run preview.", color = CoralAlert, style = MaterialTheme.typography.bodySmall)
            }
        }
        BronzePanelCard {
            Text("SAFETY & STATUS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("The Studio validates the DSL and offers a non-executing dry-run preview. It never sends game inputs. Use the Scripts screen to manage saved routines.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            BronzeOutlinedButton(
                onClick = {
                    if (parsed.isValid && title.isNotBlank()) {
                        onSaveScript(
                            MacroScript(
                                userId = userId,
                                title = title.trim(),
                                description = "Created in Automation Studio",
                                category = "CUSTOM",
                                estimatedCycleSec = (totalMillis / 1000L).coerceAtLeast(1L),
                                scriptBody = script.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save validated routine") }
            BronzeOutlinedButton(onClick = { script = "" }, modifier = Modifier.fillMaxWidth()) { Text("Clear editor") }
        }
    }
}
