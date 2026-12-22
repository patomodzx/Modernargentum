package com.modzx.argentum

import android.annotation.SuppressLint
import android.content.Intent
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.app.ActivityManager
import android.view.Display
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject

/**
 * ARGENTUM v1.0 — Equipo ModzX
 * Creador: PatoModzX · Admin: DacenaModzX
 *
 * La UI es la misma vista previa web (assets/index.html) dentro de un WebView,
 * con puente JS nativo para ejecutar comandos Shizuku/ADB de verdad.
 */
class MainActivity : android.app.Activity() {

    internal val notificationRequestCode = 4131
    internal var pairingPending = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Engine.init(this)

        val webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = true
        webView.webViewClient = WebViewClient()
        webView.addJavascriptInterface(Bridge(this), "Argentum")
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
        if (ArgAdb.paired(this) && !ArgAdb.connected() && Engine.mode() == Mode.NONE) {
            Engine.io.execute { PairFlow.connectNow(applicationContext, 12000) }
        }
    }

    override fun onResume() {
        super.onResume()
        Engine.io.execute { if (ArgAdb.paired(this) && !ArgAdb.connected()) PairFlow.connectNow(applicationContext, 6000) }
    }

    internal fun launchPairingService() {
        try {
            val notifications = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (Build.VERSION.SDK_INT >= 33 && !notifications.areNotificationsEnabled()) {
                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                return
            }
            PairFlow.channel(this)
            val intent = Intent(this, PairService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
            startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        } catch (_: Exception) { }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == notificationRequestCode && pairingPending) {
            pairingPending = false
            launchPairingService()
        }
    }
}

/** Puente JS → Kotlin: ejecuta ADB de verdad vía Shizuku. */
class Bridge(private val activity: MainActivity) {

    @JavascriptInterface
    fun exec(cmd: String): String {
        return try {
            val normalized = cmd.trim().removePrefix("adb shell ")
            val result = Engine.exec(normalized)
            if (result.ok) result.out else "ERR: ${result.out.ifBlank { "Android rechazó el comando" }}"
        } catch (e: Exception) {
            "ERR: ${e.message}"
        }
    }

    @JavascriptInterface
    fun isReady(): Boolean = Engine.mode() != Mode.NONE

    @JavascriptInterface
    fun connectionMode(): String = Engine.mode().label

    @JavascriptInterface
    fun requestShizuku() {
        Engine.shizukuRequest()
    }

    @JavascriptInterface
    fun openShizuku() {
        try {
            val intent = activity.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/"))
            activity.startActivity(intent)
        } catch (_: Exception) {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")))
        }
    }

    @JavascriptInterface
    fun openDevOptions() {
        try { activity.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
        catch (_: Exception) { activity.startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    @JavascriptInterface
    fun startPairing() {
        activity.runOnUiThread {
            if (Build.VERSION.SDK_INT >= 33 && activity.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                activity.pairingPending = true
                activity.requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), activity.notificationRequestCode)
            } else {
                activity.launchPairingService()
            }
        }
    }

    @JavascriptInterface
    fun reconnectAdb() {
        Engine.io.execute { PairFlow.connectNow(activity.applicationContext, 12000) }
    }

    /** Aplica únicamente funciones con implementación Android real y devuelve el resultado verificado. */
    @JavascriptInterface
    fun applyFeature(id: String, enabled: Boolean): String {
        if (Engine.mode() == Mode.NONE) return "ERR: conecta Shizuku o ADB primero"
        val catalogId = when (id) {
            "anim-half", "light-system" -> "anim_fast"
            "force-hz" -> "hz_max"
            "no-auto-wifi" -> "wifi_scan_off"
            "no-conn-test" -> null
            "ram-clean" -> null
            "clear-cache" -> null
            "perf-mode", "low-power-off" -> id.replace("-", "_")
            else -> id.takeIf { Catalog.tweaks.any { t -> t.id == it } }
        }
        val commands = when {
            id == "no-conn-test" -> listOf("settings put global wifi_suspend_optimizations ${if (enabled) 0 else 1}")
            id == "ram-clean" && enabled -> listOf("am kill-all")
            id == "clear-cache" && enabled -> listOf("pm trim-caches 4G")
            catalogId != null -> {
                val tweak = Catalog.byId(catalogId)
                if (enabled) tweak.on(Engine.displayHz()) else tweak.off(Engine.displayHz())
            }
            else -> return "ERR: esta función no tiene una implementación Android segura"
        }
        val output = ArrayList<String>()
        for (command in commands) {
            val result = Engine.exec(command)
            if (!result.ok) return "ERR: $command → ${result.out.ifBlank { "Android rechazó el comando" }}"
            output += result.out.ifBlank { "ok" }
        }
        return output.joinToString("; ")
    }

    /** Devuelve los paquetes de juegos conocidos que están instalados. */
    @JavascriptInterface
    fun installedGames(): String {
        val pm = activity.packageManager
        val found = JSONArray()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchable = pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != activity.packageName && it.packageName != "moe.shizuku.privileged.api" }
        for (ai in launchable) found.put(ai.packageName)
        return found.toString()
    }

    @JavascriptInterface
    fun launchPackage(pkg: String): Boolean {
        return try {
            val launch = activity.packageManager.getLaunchIntentForPackage(pkg) ?: return false
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            activity.startActivity(launch)
            true
        } catch (_: Exception) { false }
    }

    @JavascriptInterface
    fun restoreDisplay(): String {
        val r = Engine.exec("wm size reset; wm density reset")
        return r.out
    }

    @Suppress("DEPRECATION")
    private fun displayHz(): Int {
        return try {
            val display = if (Build.VERSION.SDK_INT >= 30) activity.display else activity.windowManager.defaultDisplay
            if (Build.VERSION.SDK_INT >= 23) display?.supportedModes?.maxByOrNull { it.refreshRate }?.refreshRate?.toInt() ?: 60 else display?.refreshRate?.toInt() ?: 60
        } catch (_: Exception) { 60 }
    }

    @Suppress("DEPRECATION")
    private fun displayResolution(): String {
        return try {
            val metrics = android.util.DisplayMetrics()
            @Suppress("DEPRECATION") activity.windowManager.defaultDisplay.getRealMetrics(metrics)
            "${metrics.widthPixels}×${metrics.heightPixels}"
        } catch (_: Exception) { "—" }
    }

    private fun ramInfo(): String {
        return try {
            val mi = ActivityManager.MemoryInfo()
            (activity.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            "${mi.totalMem / (1024 * 1024 * 1024)} GB"
        } catch (_: Exception) { "—" }
    }

    /** Datos reales del dispositivo. */
    @JavascriptInterface
    fun deviceInfo(): String {
        val obj = JSONObject()
        obj.put("gpu", Build.HARDWARE + " " + Build.MANUFACTURER)
        obj.put("model", Build.MODEL)
        obj.put("android", "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}")
        obj.put("cores", Runtime.getRuntime().availableProcessors())
        obj.put("ram", ramInfo())
        obj.put("res", displayResolution())
        obj.put("hz", displayHz())
        obj.put("connection", Engine.mode().label)
        return obj.toString()
    }

    /** Abre el permiso de "mostrar sobre otras apps" y arranca la burbuja. */
    @JavascriptInterface
    fun startBubble() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(activity)) {
            activity.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${activity.packageName}"))
            )
        } else {
            val intent = Intent(activity, BubbleService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activity.startForegroundService(intent)
            } else {
                activity.startService(intent)
            }
        }
    }

    @JavascriptInterface
    fun record() {
        Engine.exec("screenrecord --help")
    }

    @JavascriptInterface
    fun screenshot() {
        Engine.exec("screencap -p /sdcard/argentum-screen.png")
    }
}
