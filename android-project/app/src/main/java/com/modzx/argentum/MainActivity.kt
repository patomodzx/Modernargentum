package com.modzx.argentum

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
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
            Engine.exec(normalized).out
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

    /** Devuelve los paquetes de juegos conocidos que están instalados. */
    @JavascriptInterface
    fun installedGames(): String {
        val known = listOf(
            "com.dts.freefireth",
            "com.dts.freefiremax",
            "com.activision.callofduty.shooter",
            "com.tencent.ig",
            "com.mobile.legends",
            "com.HoYoverse.genshinimpact",
            "jp.konami.pesam",
            "com.scopely.stumble"
        )
        val pm = activity.packageManager
        val found = JSONArray()
        for (pkg in known) {
            try {
                pm.getPackageInfo(pkg, 0)
                found.put(pkg)
            } catch (e: Exception) {
                // no instalado
            }
        }
        return found.toString()
    }

    /** Datos reales del dispositivo. */
    @JavascriptInterface
    fun deviceInfo(): String {
        val obj = JSONObject()
        obj.put("gpu", Build.HARDWARE + " " + Build.MANUFACTURER)
        obj.put("model", Build.MODEL)
        obj.put("android", "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}")
        obj.put("cores", Runtime.getRuntime().availableProcessors())
        obj.put("ram", "—")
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
