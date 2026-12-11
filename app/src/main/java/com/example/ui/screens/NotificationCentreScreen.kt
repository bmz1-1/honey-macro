package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MacroRuntimeState
import com.example.model.MacroLogEntry
import com.example.model.LogCategory
import org.json.JSONArray
import org.json.JSONObject
import com.example.ui.components.BronzePanelCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPrimary
import com.example.ui.theme.CreamSecondary
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.HoneyGold

@Composable
fun NotificationCentreScreen(
    runtimeState: MacroRuntimeState,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var alertsOnly by remember { mutableStateOf(false) }
    var unreadOnly by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val readPreferences = remember(context) { context.getSharedPreferences("honey_macro_notification_state", Context.MODE_PRIVATE) }
    val readEventIds = remember(readPreferences) {
        mutableStateSetOf<Long>().apply {
            addAll(readPreferences.getStringSet("read_event_ids", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() })
        }
    }
    // Keep a bounded local archive so the inbox survives runtime-log buffer resets and app restarts.
    val archivedEvents = remember(readPreferences) {
        mutableStateListOf<MacroLogEntry>().apply {
            val stored = readPreferences.getString("event_archive_v1", null)
            if (!stored.isNullOrBlank()) {
                runCatching {
                    val array = JSONArray(stored)
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        val category = runCatching { LogCategory.valueOf(item.optString("category")) }.getOrNull() ?: continue
                        add(MacroLogEntry(
                            id = item.optLong("id"),
                            timestampLabel = item.optString("timestamp"),
                            category = category,
                            message = item.optString("message")
                        ))
                    }
                }
            }
        }
    }
    LaunchedEffect(runtimeState.logs) {
        val merged = LinkedHashMap<Long, MacroLogEntry>()
        archivedEvents.forEach { merged[it.id] = it }
        runtimeState.logs.forEach { merged[it.id] = it }
        val bounded = merged.values.toList().takeLast(500)
        archivedEvents.clear()
        archivedEvents.addAll(bounded)
        val json = JSONArray()
        bounded.forEach { event ->
            json.put(JSONObject().put("id", event.id).put("timestamp", event.timestampLabel)
                .put("category", event.category.name).put("message", event.message))
        }
        readPreferences.edit().putString("event_archive_v1", json.toString()).apply()
        val retainedReadIds = readEventIds.filter { id -> bounded.any { it.id == id } }.map { it.toString() }.toSet()
        readEventIds.retainAll(retainedReadIds.mapNotNull { it.toLongOrNull() }.toSet())
        readPreferences.edit().putStringSet("read_event_ids", retainedReadIds).apply()
    }
    val events = archivedEvents.asReversed()
    val alertCount = events.count { isPotentialRuntimeAlert(it.category.label, it.message) }
    val unreadCount = events.count { it.id !in readEventIds }
    fun persistReadState() {
        val retainedIds = events.filter { it.id in readEventIds }.map { it.id.toString() }.takeLast(500).toSet()
        readPreferences.edit().putStringSet("read_event_ids", retainedIds).apply()
    }
    val filtered = events.filter { event ->
        val matchesSearch = search.isBlank() ||
            event.category.label.contains(search, ignoreCase = true) ||
            event.message.contains(search, ignoreCase = true)
        matchesSearch && (!alertsOnly || isPotentialRuntimeAlert(event.category.label, event.message)) &&
            (!unreadOnly || event.id !in readEventIds)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("NOTIFICATION CENTRE", color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("Runtime event inbox", color = CreamPrimary, style = MaterialTheme.typography.headlineSmall)
                Text("Search and filter your locally archived runtime events.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            BronzePanelCard(highlighted = alertCount > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("RECORDED EVENTS", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                        Text(events.size.toString(), color = HoneyGlow, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("POTENTIAL ALERTS", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                        Text(alertCount.toString(), color = if (alertCount > 0) HoneyGold else EmeraldSafe, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("UNREAD", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                        Text(unreadCount.toString(), color = if (unreadCount > 0) HoneyGold else EmeraldSafe, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search runtime events") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CreamPrimary,
                    unfocusedTextColor = CreamPrimary,
                    focusedBorderColor = HoneyGold,
                    unfocusedBorderColor = CreamMuted,
                    focusedLabelColor = HoneyGlow,
                    unfocusedLabelColor = CreamMuted
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !alertsOnly, onClick = { alertsOnly = false }, label = { Text("All events") })
                FilterChip(selected = alertsOnly, onClick = { alertsOnly = true; unreadOnly = false }, label = { Text("Potential alerts") })
                FilterChip(selected = unreadOnly, onClick = { unreadOnly = !unreadOnly; alertsOnly = false }, label = { Text("Unread ($unreadCount)") })
                if (unreadCount > 0) TextButton(onClick = { readEventIds.addAll(events.map { it.id }); persistReadState() }) { Text("Mark all read") }
            }
        }
        if (filtered.isEmpty()) {
            item {
                BronzePanelCard {
                    Text(if (events.isEmpty()) "No runtime events yet" else "No matching events", color = CreamPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(if (events.isEmpty()) "Events will appear here as the runtime records activity." else "Try a different search or switch the event filter.", color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(filtered) { event ->
            val alert = isPotentialRuntimeAlert(event.category.label, event.message)
            BronzePanelCard {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(event.category.label, color = HoneyGlow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    StatusPillBadge(if (alert) "REVIEW" else "INFO", if (alert) HoneyGold else EmeraldSafe)
                }
                Text(event.timestampLabel, color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text(event.message, color = CreamSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            Text(
                "The latest 500 runtime events are archived locally on this device. Read/unread status is saved locally. Custom alert rules and quiet hours are not implemented yet.",
                color = CreamMuted,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

internal fun isPotentialRuntimeAlert(categoryLabel: String, message: String): Boolean {
    val text = "$categoryLabel $message".lowercase()
    return listOf("warn", "error", "fail", "recover", "thermal", "battery", "stuck", "disconnect")
        .any { text.contains(it) }
}
