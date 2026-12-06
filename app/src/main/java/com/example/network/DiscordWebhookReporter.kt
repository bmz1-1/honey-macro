package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object DiscordWebhookReporter {

    fun isValidWebhookUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        return (trimmed.startsWith("https://discord.com/api/webhooks/") ||
            trimmed.startsWith("https://discordapp.com/api/webhooks/")) &&
            trimmed.length > 48
    }

    suspend fun sendEmbed(
        webhookUrl: String,
        title: String,
        description: String,
        colorDecimal: Int = 0xF5B942,
        fields: List<Pair<String, String>> = emptyList()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleaned = webhookUrl.trim()
        if (!isValidWebhookUrl(cleaned)) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid Discord webhook URL (https://discord.com/api/webhooks/...)"))
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL(cleaned)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 7000
                readTimeout = 7000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("User-Agent", "HoneyMacro-Android/2.00")
            }

            val embedFields = JSONArray().apply {
                fields.take(8).forEach { (name, value) ->
                    put(
                        JSONObject().apply {
                            put("name", name)
                            put("value", value)
                            put("inline", true)
                        }
                    )
                }
            }

            val embed = JSONObject().apply {
                put("title", title)
                put("description", description)
                put("color", colorDecimal)
                put("fields", embedFields)
                put("footer", JSONObject().apply {
                    put("text", "Honey Macro • Bee Swarm Simulator")
                })
            }

            val payload = JSONObject().apply {
                put("username", "Honey Macro Watchdog")
                put("embeds", JSONArray().put(embed))
            }.toString()

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            val code = conn.responseCode
            if (code in 200..299) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Discord returned HTTP $code"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun sendTestPing(webhookUrl: String): Result<Unit> = sendEmbed(
        webhookUrl = webhookUrl,
        title = "Honey Macro Webhook Connected",
        description = "Your Android BSS macro will now deliver hourly honey stats, reconnect notices, and rare sprout/boss alerts here.",
        colorDecimal = 0x52D68A,
        fields = listOf(
            "Status" to "Armed & Ready",
            "Mode" to "Revolution AFK"
        )
    )
}
