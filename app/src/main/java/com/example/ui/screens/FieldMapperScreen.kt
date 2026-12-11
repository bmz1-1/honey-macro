package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.VisionTelemetryState
import com.example.ui.components.BronzePanelCard
import com.example.ui.theme.*

@Composable
fun FieldMapperScreen(
    visionState: VisionTelemetryState,
    activeField: String,
    modifier: Modifier = Modifier
) {
    val fresh = visionState.isFrameFresh()
    val activity = visionState.quadrantActivity
    val labels = listOf("North West", "North East", "South East", "South West")
    val abbreviations = listOf("NW", "NE", "SE", "SW")

    Column(
        modifier = modifier.fillMaxSize().padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("FIELD INTELLIGENCE", color = HoneyGlow, style = MaterialTheme.typography.labelLarge)
            Text("Live activity mapper", color = CreamPrimary, style = MaterialTheme.typography.headlineSmall)
            Text(activeField, color = CreamSecondary, style = MaterialTheme.typography.bodyMedium)
        }
        BronzePanelCard(highlighted = fresh) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("SCREEN VISION", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
                Text(if (fresh) "LIVE" else "WAITING", color = if (fresh) EmeraldSafe else HoneyGold, style = MaterialTheme.typography.labelLarge)
            }
            Text(
                if (fresh) "Activity estimates are being updated from recent captured frames."
                else "Start screen vision and wait for a fresh frame. Stale or missing frames are never presented as live field data.",
                color = CreamSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Text("Vision health: ${visionState.visionHealthLabel()}", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
            Text("Detected token candidates: ${if (fresh) visionState.detectedTokenCount else 0}", color = CreamPrimary, style = MaterialTheme.typography.bodyMedium)
            Text("Nearest candidate: ${if (fresh) visionState.nearestTokenType else "Unavailable"}", color = CreamPrimary, style = MaterialTheme.typography.bodyMedium)
            Text("Highest activity quadrant: ${if (fresh) visionState.hottestPlayQuadrant else "Unavailable"}", color = CreamPrimary, style = MaterialTheme.typography.bodyMedium)
        }
        BronzePanelCard {
            Text("QUADRANT ACTIVITY", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
            Text("Relative share of detected bright token-colour samples. This is a screen-activity estimate, not a world-coordinate player map or a guaranteed token count.", color = CreamMuted, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                QuadrantActivityCard(labels[0], abbreviations[0], activity.getOrElse(0) { 0f }, fresh, Modifier.weight(1f))
                QuadrantActivityCard(labels[1], abbreviations[1], activity.getOrElse(1) { 0f }, fresh, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                QuadrantActivityCard(labels[3], abbreviations[3], activity.getOrElse(3) { 0f }, fresh, Modifier.weight(1f))
                QuadrantActivityCard(labels[2], abbreviations[2], activity.getOrElse(2) { 0f }, fresh, Modifier.weight(1f))
            }
        }
        BronzePanelCard {
            Text("MAPPER LIMITS & NEXT STEPS", color = HoneyGlow, style = MaterialTheme.typography.titleMedium)
            Text("The current mapper uses the calibrated play-area scan and the existing colour-based token detector. It does not yet know the avatar's world position, field boundaries, or exact walking route.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            Text("Keep the play-area calibration accurate and use this view to compare where visual token activity is appearing during a session.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun QuadrantActivityCard(
    label: String,
    shortLabel: String,
    fraction: Float,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val safeFraction = if (enabled) fraction.coerceIn(0f, 1f) else 0f
    Column(
        modifier = modifier.background(EspressoDeepest, RoundedCornerShape(12.dp)).padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(shortLabel, color = HoneyGlow, style = MaterialTheme.typography.titleLarge)
        Text(label, color = CreamSecondary, style = MaterialTheme.typography.labelSmall)
        Box(Modifier.fillMaxWidth().height(8.dp).background(EspressoElevated, RoundedCornerShape(8.dp))) {
            Box(Modifier.fillMaxWidth(safeFraction).fillMaxHeight().background(HoneyGold, RoundedCornerShape(8.dp)))
        }
        Text(if (enabled) "${(safeFraction * 100f).toInt()}% relative activity" else "No live data", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
    }
}
