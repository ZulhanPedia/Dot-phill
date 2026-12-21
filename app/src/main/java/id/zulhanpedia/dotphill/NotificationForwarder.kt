package id.zulhanpedia.dotphill

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object NotificationForwarder {
    private const val TAG = "DotPhillForwarder"

    private fun renderTemplate(template: String, payload: RelayPayload): String {
        return template
            .replace("{app}", payload.appName)
            .replace("{package}", payload.packageName)
            .replace("{category}", payload.category)
            .replace("{title}", payload.title)
            .replace("{text}", payload.text)
            .replace("{time}", payload.timeLabel)
    }

    suspend fun send(destination: DestinationTarget, payload: RelayPayload): Boolean {
        if (destination.type == "local_only") {
            Log.i(TAG, "[LOKAL] ${payload.appName}: ${payload.title} — ${payload.text}")
            return true
        }
        val urlString = destination.endpointUrl.trim()
        if (urlString.isEmpty() || urlString.contains("<TOKEN_BOT>") || urlString.contains("contoh-server-anda")) {
            return false
        }
        return withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val formatted = renderTemplate(destination.template, payload)
                val body = JSONObject().apply {
                    when (destination.type) {
                        "telegram" -> {
                            put("chat_id", destination.telegramChatId)
                            put("text", formatted)
                            put("parse_mode", "Markdown")
                        }
                        "discord" -> {
                            put("username", "Dot-phill")
                            put("content", formatted)
                        }
                        else -> {
                            put("app", payload.appName)
                            put("package", payload.packageName)
                            put("category", payload.category)
                            put("title", payload.title)
                            put("text", payload.text)
                            put("ongoing", payload.isOngoing)
                            put("timestamp", payload.timestampIso)
                            put("message", formatted)
                        }
                    }
                }
                conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 8000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    if (destination.authHeader.isNotBlank()) {
                        setRequestProperty("Authorization", destination.authHeader)
                    }
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                    writer.flush()
                }
                conn.responseCode in 200..299
            } catch (e: Exception) {
                Log.e(TAG, "Gagal meneruskan: ${e.message}")
                false
            } finally {
                conn?.disconnect()
            }
        }
    }
}
