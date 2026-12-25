package com.argentum.tuner

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URL
import java.util.concurrent.Executors
import javax.net.ssl.HttpsURLConnection

internal fun InputStream.limitedText(limit: Int): String = use { stream ->
    val output = ByteArrayOutputStream(); val bytes = ByteArray(4096)
    while (true) {
        val count = stream.read(bytes); if (count < 0) break
        require(output.size() + count <= limit) { "Archivo o respuesta demasiado grande." }
        output.write(bytes, 0, count)
    }
    output.toString("UTF-8")
}

/** The AI server can only return plain text. No intent, shell or engine reference here. */
object HugoCloud {
    val worker = Executors.newFixedThreadPool(2)
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("argentum_state", Context.MODE_PRIVATE)
    fun info(ctx: Context) = JSONObject().put("available",HugoDiscovery.ready())
        .put("allowed", prefs(ctx).getBoolean("hugo_allowed",true))
        .put("chosen", prefs(ctx).contains("hugo_allowed"))
    fun consented(ctx: Context) = prefs(ctx).getBoolean("hugo_allowed",false)
    fun consent(ctx: Context, value: Boolean) = prefs(ctx).edit().putBoolean("hugo_allowed",value).apply()
    fun check(ctx: Context, force: Boolean = false): JSONObject {
        HugoDiscovery.resolve(force)
        return info(ctx)
    }
    private fun payload(request: JSONObject): JSONObject {
        val messages = request.getJSONArray("messages")
        require(messages.length() in 1..9)
        val history = JSONArray()
        for (i in 0 until messages.length()) {
            val m = messages.getJSONObject(i)
            val role = m.getString("role"); require(role == "user" || role == "model")
            history.put(JSONObject().put("role",role).put("text",m.getString("text").take(2200)))
        }
        val context = JSONObject().put("native", true)
        val data = request.getJSONObject("context")
        for (key in listOf("game","hz","x","y","lift","enabled")) if (data.has(key)) context.put(key,data.get(key))
        return JSONObject().put("messages",history).put("context",context)
    }
    fun request(ctx: Context, body: JSONObject): JSONObject {
        require(consented(ctx)) { "El modo local está seleccionado." }
        val url = HugoDiscovery.resolve() ?: error("Hugo2.0X no está disponible ahora.")
        val conn = URL("$url/api/hugo").openConnection() as HttpsURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 4500; conn.readTimeout = 20000
            conn.instanceFollowRedirects = false; conn.useCaches = false
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.doOutput = true
            val data = payload(body).toString().toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(data.size)
            conn.outputStream.use { it.write(data) }
            if (conn.responseCode == 429) error("Cuota temporal agotada. Espera un minuto.")
            if (conn.responseCode != 200) error("Hugo2.0X no está disponible en este momento.")
            val reply = JSONObject(conn.inputStream.limitedText(49152))
            val text = reply.optString("text").trim().take(6000)
            require(text.isNotEmpty()) { "La respuesta de Hugo2.0X está vacía." }
            return JSONObject().put("text",text)
        } finally { conn.disconnect() }
    }
}
