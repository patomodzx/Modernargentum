package com.argentum.tuner

import org.json.JSONObject
import java.net.URI
import java.net.URL
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

/** Public owner metadata, never an API credential. Only validated ARGENTUM endpoints receive chat. */
object HugoDiscovery {
    private const val CONFIG = "https://raw.githubusercontent.com/patomodzx/Modernargentum/HEAD/argentum-hugo.json"
    private const val SERVICE = "argentum-hugo-1"
    private const val APP_PANEL = "https://argentum-panel.skinpato.workers.dev"
    @Volatile private var cached: String? = null
    private var nextCheck = 0L

    fun validOrigin(origin: String): String? {
        return runCatching {
            val value = origin.trim().trimEnd('/')
            val url = URI(value)
            val host = url.host?.lowercase(Locale.ROOT) ?: return null
            if (url.scheme != "https" || url.userInfo != null || !url.path.isNullOrEmpty() || url.query != null || url.fragment != null ||
                url.port !in listOf(-1,443) || host.length !in 4..220 || !host.matches(Regex("[a-z0-9-]+(?:\\.[a-z0-9-]+)*\\.[a-z]{2,}")) ||
                host.endsWith(".local") || host.endsWith(".localhost") || host.endsWith(".internal") || host.endsWith(".e2b.app")) null
            else "https://$host"
        }.getOrNull()
    }
    fun decode(config: JSONObject): String? {
        if (config.optString("service") != SERVICE) return null
        return validOrigin(config.optString("origin"))
    }
    private fun read(url: String): JSONObject? = runCatching {
        val c = URL(url).openConnection() as HttpsURLConnection
        try {
            c.instanceFollowRedirects = false; c.connectTimeout = 2700; c.readTimeout = 3200
            c.setRequestProperty("Accept", "application/json")
            c.useCaches = false
            if (c.responseCode == 200) JSONObject(c.inputStream.limitedText(4096)) else null
        } finally { c.disconnect() }
    }.getOrNull()
    @Synchronized fun resolve(force: Boolean = false): String? {
        val now = System.currentTimeMillis()
        if (!force && now < nextCheck) return cached
        val configured = validOrigin(BuildConfig.HUGO_ORIGIN) ?: read(CONFIG)?.let(::decode)
        // Support the same owner panel used by the 1.1 updater, only if it advertises the new protocol.
        val origin = configured ?: APP_PANEL
        val reply = read("$origin/api/hugo")
        cached = if (reply?.optString("service") == SERVICE && reply.optBoolean("available",false)) origin else null
        nextCheck = now + if (cached != null) 15 * 60_000 else 60_000
        return cached
    }
    fun ready() = cached != null
}
