package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.PathStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.customPathDataStore: DataStore<Preferences> by preferencesDataStore(name = "honey_macro_custom_paths")

class CustomPathStore(private val context: Context) {

    private object Keys {
        val ROUTES_JSON = stringPreferencesKey("recorded_routes_json")
    }

    val routes: Flow<Map<String, List<PathStep>>> = context.customPathDataStore.data.map { prefs ->
        decodeRoutes(prefs[Keys.ROUTES_JSON].orEmpty())
    }

    suspend fun saveRoute(targetName: String, steps: List<PathStep>) {
        context.customPathDataStore.edit { prefs ->
            val current = decodeRoutes(prefs[Keys.ROUTES_JSON].orEmpty()).toMutableMap()
            if (steps.isEmpty()) {
                current.remove(targetName)
            } else {
                current[targetName] = steps
            }
            prefs[Keys.ROUTES_JSON] = encodeRoutes(current)
        }
    }

    suspend fun clearRoute(targetName: String) {
        context.customPathDataStore.edit { prefs ->
            val current = decodeRoutes(prefs[Keys.ROUTES_JSON].orEmpty()).toMutableMap()
            current.remove(targetName)
            prefs[Keys.ROUTES_JSON] = encodeRoutes(current)
        }
    }

    companion object {
        fun encodeRoutes(routes: Map<String, List<PathStep>>): String {
            val root = JSONObject()
            routes.forEach { (key, steps) ->
                val arr = JSONArray()
                steps.forEach { step ->
                    arr.put(
                        JSONObject().apply {
                            put("a", step.angleDeg.toDouble())
                            put("d", step.durationMs)
                            put("j", step.jump)
                            put("l", step.label)
                        }
                    )
                }
                root.put(key, arr)
            }
            return root.toString()
        }

        fun decodeRoutes(raw: String): Map<String, List<PathStep>> {
            if (raw.isBlank()) return emptyMap()
            return try {
                val root = JSONObject(raw)
                val out = mutableMapOf<String, List<PathStep>>()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = root.optJSONArray(key) ?: continue
                    val list = mutableListOf<PathStep>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        list.add(
                            PathStep(
                                angleDeg = obj.optDouble("a", -90.0).toFloat(),
                                durationMs = obj.optLong("d", 700L).coerceIn(180L, 4000L),
                                jump = obj.optBoolean("j", false),
                                label = obj.optString("l", "Recorded step")
                            )
                        )
                    }
                    if (list.isNotEmpty()) {
                        out[key] = list
                    }
                }
                out
            } catch (_: Exception) {
                emptyMap()
            }
        }
    }
}
