package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// La interfaz es HTML (assets/app/index.html) dentro de un WebView; este archivo es el anfitrión y el puente al motor.

import android.app.Activity
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Base64
import android.webkit.JavascriptInterface
import android.app.UiModeManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class MainActivity : Activity() {

    private lateinit var web: WebView
    private val images = ReferencePicker(this)
    private var tts: android.speech.tts.TextToSpeech? = null
    private var ttsReady = false
    private lateinit var dev: Dev
    private val prefs by lazy { getSharedPreferences("argentum_state", MODE_PRIVATE) }
    private val logs = ArrayList<String>()
    private val iconCache = object: LinkedHashMap<String, String>(100,.75f,true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String,String>?): Boolean = size > 128
    }
    private var pendingPair = false
    private var pendingAction: String? = null
    private var pageReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Pal.accent = try { Color.parseColor(prefs.getString("accent", "#8B5CF6")) } catch (_: Exception) { Color.parseColor("#8B5CF6") }
        dev = Dev(this)
        prefs.edit().putInt("hz", dev.hz).apply()
        Engine.init(this)
        Engine.io.execute { if (SessionPower.pending()) SessionPower.recover(applicationContext); if (DriverChoice.pending() && AutoService.activeGame.isEmpty()) DriverChoice.restore() }
        Engine.listener = { push("state") }
        PairFlow.onStatus = { s ->
            push("pair", s)
            if (s.contains("Conectado ✓")) { toast("Motor conectado ✓"); push("state") }
        }
        @Suppress("DEPRECATION") run {
            window.statusBarColor = Pal.bg
            window.navigationBarColor = Pal.bg
        }
        web = WebView(this).apply {
            setBackgroundColor(Pal.bg)
            overScrollMode = android.view.View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowContentAccess = false
                allowFileAccess = false
                setSupportZoom(false)
                builtInZoomControls = false
                textZoom = 100
                cacheMode = WebSettings.LOAD_NO_CACHE
                mediaPlaybackRequiresUserGesture = false
            }
            webChromeClient = images
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    if (url != null && url.startsWith("https://")) try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) { }
                    return true
                }
            }
            addJavascriptInterface(Bridge(), "Argentum")
            tts = android.speech.tts.TextToSpeech(this@MainActivity) { st -> ttsReady = st == android.speech.tts.TextToSpeech.SUCCESS }
        }
        setContentView(web)
        web.loadUrl("file:///android_asset/app/index.html")
        pendingAction = actionOf(intent)
        log("ARGENTUM 1.4 · ${dev.name} · ${dev.hz} Hz · ${dev.ramGb} GB · Android ${Build.VERSION.RELEASE}")
        if (prefs.getBoolean("auto_on", false) && AutoService.hasUsage(this)) AutoService.start(this)
        if (ArgAdb.paired(this) && !ArgAdb.connected() && Engine.mode() == Mode.NONE) {
            Engine.io.execute { PairFlow.connectNow(applicationContext, 6000); push("state") }
        }
    }

    private fun actionOf(i: Intent?): String? = when (i?.action) {
        "com.argentum.tuner.TOUCH_SETTINGS" -> "touch"
        "com.argentum.tuner.HUGO" -> "hugo"
        "com.argentum.tuner.CONNECT" -> "connect"
        "com.argentum.tuner.OPTIMIZE" -> "optimize"; "com.argentum.tuner.GAMESPACE" -> "gs"; "com.argentum.tuner.CROSSHAIR" -> "cross"; else -> null }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        actionOf(intent)?.let { if (pageReady) push("action", it) else pendingAction = it }
    }

    override fun onResume() {
        super.onResume(); TouchEngine.controlsVisible = true; GameLibrary.invalidate()
        if (prefs.getBoolean("auto_on",false) && !AutoService.running && AutoService.hasUsage(this)) AutoService.start(this)
        push("state")
    }
    override fun onPause() { TouchEngine.controlsVisible = false; super.onPause() }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        images.deliver(requestCode,resultCode,data)
    }
    override fun onDestroy() {
        images.clear()
        tts?.shutdown(); tts = null
        PairFlow.onStatus = null
        Engine.listener = null
        super.onDestroy()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() { js("window.__native&&window.__native('back','')") }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        push("state")
        if (requestCode == 77 && pendingPair && !needsNotif()) { pendingPair = false; startPairing() }
    }

    // ── utilidades ─────────────────────────────────────────────────
    private fun js(code: String) { runOnUiThread { try { web.evaluateJavascript(code, null) } catch (_: Exception) { } } }
    private fun push(ev: String, payload: String = "") = js("window.__native&&window.__native(${JSONObject.quote(ev)},${JSONObject.quote(payload)})")
    private fun toast(s: String) = runOnUiThread { Toast.makeText(this, s, Toast.LENGTH_SHORT).show() }
    private fun toastJs(s: String) = push("toast", s)

    private fun log(s: String) {
        val stamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        synchronized(logs) { logs += "$stamp  $s"; while (logs.size > 160) logs.removeAt(0) }
        push("state")
    }

    private fun needsNotif() = Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED
    private fun requestNotif() { if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 77) }

    @Synchronized private fun iconOf(pkg: String, px: Int): String = iconCache.getOrPut("$pkg@$px") {
        try {
            val d = packageManager.getApplicationIcon(pkg)
            val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp); d.setBounds(0, 0, px, px); d.draw(c)
            val out = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) { "" }
    }

    private fun prot(): Set<String> = prefs.getStringSet("protected", emptySet()) ?: emptySet()
    private fun bump(k: String, by: Int = 1) { prefs.edit().putInt("st_$k", prefs.getInt("st_$k", 0) + by).apply() }

    private fun installed(pkg: String) = try { packageManager.getPackageInfo(pkg, 0); true } catch (_: Exception) { false }

    private fun allGames(): List<Game> = GameLibrary.games(this)

    private fun startPairing() {
        if (needsNotif()) { pendingPair = true; requestNotif(); return }
        if (!Engine.notificationsOk()) { toastJs("Activa las notificaciones de ARGENTUM"); fixNotif(); return }
        PairFlow.status = "Buscando el servicio de emparejamiento…"
        push("pair", PairFlow.status)
        runOnUiThread {
            val i = Intent(this, PairService::class.java)
            try { if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i) } catch (e: Exception) { toast("No se pudo iniciar: ${e.message}"); return@runOnUiThread }
            toast("Abre «Depuración inalámbrica» y toca «Emparejar con código»")
            try { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } catch (_: Exception) { }
        }
    }

    private fun fixNotif() = runOnUiThread {
        if (needsNotif()) { requestNotif(); return@runOnUiThread }
        try {
            startActivity(if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        } catch (_: Exception) { toast("Ajustes → Apps → ARGENTUM → Notificaciones") }
    }

    private fun fixOverlay() = runOnUiThread {
        toast("Activa «Mostrar sobre otras apps» para ARGENTUM")
        try { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) } catch (_: Exception) { }
    }

    private fun runDesired(desired: Set<String>, label: String, after: (() -> Unit)? = null) {
        log("── $label")
        Engine.io.execute {
            val r = Engine.applyDesired(desired, dev.hz)
            bump("applied", r.changed.size)
            r.lines.forEach { log(it) }
            toastJs(if (r.needShell) "Falta conectar el motor" else if (r.ok) (if (r.changed.isEmpty()) "Ya estaba aplicado" else "${r.changed.size} ajustes aplicados") else "Aplicado parcialmente · mira el Registro")
            after?.invoke()
            push("state")
        }
    }

    private fun applyGame(pkg: String, force: Boolean) {
        if (!LabProfiles.validPackage(pkg) || !installed(pkg) || allGames().none { it.pkg == pkg }) return
        bump("games")
        Engine.io.execute {
            val prof = prefs.getInt("g_${pkg}_prof", 0)
            if (!prefs.getBoolean("auto_on",false) && !SessionPower.bound(pkg) && prof in 1..3) { val r = Engine.applyDesired(Catalog.profiles[prof - 1].ids, dev.hz); r.lines.forEach { log(it) } }
            if (!prefs.getBoolean("auto_on",false) && prefs.getBoolean("g_${pkg}_cross", false) && Engine.overlayOk() && !CrosshairService.running) {
                runOnUiThread { try { val i = Intent(this, CrosshairService::class.java); if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i) } catch (_: Exception) { } }
            }
            if (SessionPower.bound(pkg)) {
                if (AutoService.hasUsage(this) && prefs.getBoolean("auto_on",false)) AutoService.start(this)
                else toastJs("El perfil requiere Modo automático y Acceso de uso")
            }
            if (force && Engine.mode() != Mode.NONE) log("Reinicio del juego: " + Engine.exec("am force-stop $pkg").let { if(it.ok) "aceptado" else it.out.take(55) })
            if(SessionPower.bound(pkg))SessionPower.stage(applicationContext,pkg)
            if(SessionPower.bound(pkg) && DriverChoice.selection(pkg)!="default" && !DriverChoice.prepare(applicationContext,pkg)) log("Controlador: ${DriverChoice.status}")
            runOnUiThread {
                val i = packageManager.getLaunchIntentForPackage(pkg)
                if (i==null || runCatching {startActivity(i)}.isFailure) {
                    toast("No pude abrir el juego")
                    Engine.io.execute { DriverChoice.restore(pkg);SessionPower.leave(applicationContext) }
                }
            }
        }
    }

    private fun stateJson(): String {
        val o = JSONObject()
        val mode = Engine.mode()
        val cur = Engine.currentSet()
        o.put("accent", String.format("#%06X", 0xFFFFFF and Pal.accent))
        o.put("lowEnd", dev.ramMb < 3300)
        o.put("user", prefs.getString("user_name", "") ?: "")
        o.put("hintSeen", prefs.getBoolean("hint_seen", false))
        o.put("firstRun", !prefs.getBoolean("setup_seen", false))
        o.put("mode", mode.name); o.put("modeLabel", mode.label)
        o.put("dev", JSONObject().put("name", dev.name).put("soc", dev.soc).put("hz", dev.hz).put("ramGb", dev.ramGb).put("sdk", dev.sdk).put("android", Build.VERSION.RELEASE).put("tier", dev.tier.toString()))
        o.put("shizuku", JSONObject().put("installed", Engine.shizukuInstalled()).put("running", Engine.shizukuRunning()).put("granted", Engine.shizukuGranted()))
        o.put("adb", JSONObject().put("paired", ArgAdb.paired(this)).put("connected", ArgAdb.connected()))
        o.put("root", Engine.rootOk)
        o.put("perms", JSONObject().put("notif", Engine.notificationsOk() && !needsNotif()).put("overlay", Engine.overlayOk()))
        o.put("active", JSONArray(cur.toList()))
        o.put("tweaks", JSONArray().also { a -> Catalog.tweaks.forEach { t ->
            a.put(JSONObject().put("id", t.id).put("title", t.title).put("desc", t.desc).put("risk", t.risk).put("boost", t.boost).put("on", t.id in cur).put("cmd", t.on(dev.hz).first())) } })
        o.put("groups", JSONArray().also { a -> Catalog.groups.forEach { g -> a.put(JSONObject().put("title", g.title).put("ids", JSONArray(g.ids))) } })
        o.put("profiles", JSONArray().also { a -> Catalog.profiles.forEach { p -> a.put(JSONObject().put("name", p.name).put("desc", p.desc)) } })
        val cfg = JSONObject()
        o.put("games", JSONArray().also { a -> allGames().forEach { g ->
            a.put(JSONObject().put("name", g.name).put("pkg", g.pkg).put("icon", iconOf(g.pkg, 96)))
            cfg.put(g.pkg, JSONObject().put("res", prefs.getInt("g_${g.pkg}_res", 0)).put("mode", prefs.getInt("g_${g.pkg}_mode", 0)).put("fps", prefs.getInt("g_${g.pkg}_fps", 0))
                .put("sx", prefs.getInt("g_${g.pkg}_sx", 100)).put("sy", prefs.getInt("g_${g.pkg}_sy", 100)).put("prof", prefs.getInt("g_${g.pkg}_prof", 0)).put("cross", prefs.getBoolean("g_${g.pkg}_cross", false)))
        } })
        for (k in cfg.keys()) { try { val ex = JSONObject(prefs.getString("gjson_$k", "{}")!!); for (key in listOf("tOn", "tx", "ty", "sat", "tLink", "link", "dnd")) if (ex.has(key)) cfg.getJSONObject(k).put(key, ex.get(key)) } catch (_: Exception) { } }
        for (pkg in cfg.keys()) {
            val game = cfg.getJSONObject(pkg)
            game.put("lab", LabProfiles.bound(this, pkg))
            for (k in listOf("tx", "ty")) if (game.has(k)) game.put(k, TouchParams.axis(game.optDouble(k, 1.0)))
        }
        o.put("gameCfg", cfg)
        o.put("gs", GameSpaceService.running); o.put("fps", FpsOverlayService.running); o.put("dnd", isDnd())
        o.put("pairStatus", PairFlow.status)
        o.put("touch", JSONObject().put("cfg", TouchEngine.config(this)).put("running", TouchEngine.running).put("status", TouchEngine.status).put("available", TouchEngine.available(this)).put("global", prefs.getBoolean("touch_global", false)))
        o.put("auto", JSONObject().put("on", AutoService.running && prefs.getBoolean("auto_on", false) && AutoService.hasUsage(this)).put("usage", AutoService.hasUsage(this)).put("gs", prefs.getBoolean("auto_gs", false)).put("game", AutoService.current))
        o.put("sat", prefs.getInt("sat_global", 100))
        o.put("audio", JSONObject().put("preset", prefs.getInt("audio_preset", 0)).put("gain", prefs.getInt("audio_gain", 0)).put("names", JSONArray(AudioFx.names)))
        o.put("pingMs", Ping.ms)
        o.put("cross", JSONObject().put("on", CrosshairService.running).put("cfg", CrosshairService.config(this)))
        o.put("stats", JSONObject().put("opt", prefs.getInt("st_opt", 0)).put("killed", prefs.getInt("st_killed", 0)).put("games", prefs.getInt("st_games", 0)).put("applied", prefs.getInt("st_applied", 0)).put("bench", prefs.getInt("st_bench", 0)))
        o.put("protCount", prot().size)
        o.put("seen22", prefs.getBoolean("seen_22", false))
        o.put("seen23", prefs.getBoolean("seen_23", false))
        o.put("bench", JSONObject().put("a", prefs.getString("bench_a", "")).put("b", prefs.getString("bench_b", "")))
        o.put("sensLabels", JSONArray(Sens.labels))
        val styles = listOf("Equilibrado", "Rush", "Preciso", "Francotirador")
        o.put("sens", JSONArray().also { a -> for (i in 0..3) a.put(JSONArray(Sens.compute(dev, i).toList())) })
        o.put("sensText", JSONArray().also { a -> for (i in 0..3) a.put(Sens.asText(dev, styles[i], Sens.compute(dev, i))) })
        o.put("log", JSONArray().also { a -> synchronized(logs) { logs.forEach { a.put(it) } } })
        return o.toString()
    }

    private fun isDnd(): Boolean = try {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE
    } catch (_: Exception) { false }

    // ═════════════════════════════════════════════════════════════
    // Puente JS ⇄ Kotlin (los métodos llegan en un hilo de WebView)
    // ═════════════════════════════════════════════════════════════
    inner class Bridge {
        @JavascriptInterface fun getState(): String = stateJson()
        @JavascriptInterface fun shareStyle(oled: Boolean, large: Boolean, calm: Boolean) {
            prefs.edit().putBoolean("look_oled",oled).putBoolean("look_large",large).putBoolean("look_calm",calm).apply()
        }
        @JavascriptInterface fun openLab(screen: String, pkg: String) = runOnUiThread {
            if (screen in listOf("panel", "calibration", "keymap", "profiles", "settings", "test", "performance", "plugins", "diagnostics", "console", "hud")) {
                LabActivity.open(this@MainActivity,screen,pkg)
            }
        }
        @JavascriptInterface fun driverState(): String = JSONObject().put("running",TouchEngine.running).put("status",TouchEngine.status).toString()
        @JavascriptInterface fun offlineData():String {
            val row=GameFrames.latest()
            val route=Diagnostics.lastNet
            val battery=runCatching { registerReceiver(null,android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
            val result=JSONObject().put("usage", AutoService.hasUsage(this@MainActivity)).put("connected",Engine.mode()!=Mode.NONE)
                .put("cooldown",ThermalGuard.remaining).put("session",SessionPower.summary)
            if(battery!=null) {
                val t=battery.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE,0)
                if(t>0)result.put("temp",t/10.0)
                val level=battery.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL,-1)
                val max=battery.getIntExtra(android.os.BatteryManager.EXTRA_SCALE,100)
                if(level>=0 && max>0)result.put("battery",level*100/max)
            }
            if(row!=null)result.put("fps",row.opt("current")).put("low",row.opt("low")).put("peak",row.opt("peak"))
            if(route!=null)result.put("ping",route.opt("mean")).put("jitter",route.opt("jitter")).put("failed",route.opt("failed"))
            return result.toString()
        }
        @JavascriptInterface fun hugoInfo(): String = HugoCloud.info(this@MainActivity).toString()
        @JavascriptInterface fun hugoCheck(force: Boolean) {
            HugoCloud.worker.execute { push("hugoStatus", HugoCloud.check(this@MainActivity,force).put("force",force).toString()) }
        }
        @JavascriptInterface fun hugoConsent(enabled: Boolean) { HugoCloud.consent(this@MainActivity,enabled) }
        @JavascriptInterface fun hugoAsk(id: Int, json: String) {
            if (json.length > 48000) return
            HugoCloud.worker.execute {
                val reply = try {
                    check(HugoCloud.consented(this@MainActivity))
                    HugoCloud.request(this@MainActivity,JSONObject(json))
                } catch (_: Exception) { JSONObject().put("error","Hugo2.0X no respondió.") }
                push("hugo12",reply.put("id",id).toString())
            }
        }

        @JavascriptInterface fun ready() {
            pageReady = true
            pendingAction?.let { a -> pendingAction = null; web.postDelayed({ push("action", a) }, 600) }
            if (!prefs.getBoolean("setup_seen", false)) {
                prefs.edit().putBoolean("setup_seen", true).apply()
                if (needsNotif()) runOnUiThread { requestNotif() }
            }
        }
        @JavascriptInterface fun seen(what: String) { prefs.edit().putBoolean("hint_seen", true).apply() }
        @JavascriptInterface fun exit() { runOnUiThread { finish() } }

        @JavascriptInterface fun optimize() {
            bump("opt")
            if (ThermalGuard.cooling(this@MainActivity)) {
                toastJs("Protección térmica: enfriando"); return
            }
            runDesired(Catalog.profiles[1].ids,"Rendimiento · máximo refresco compatible")
        }
        @JavascriptInterface fun setTweak(id: String, on: Boolean) {
            if (Catalog.tweaks.none { it.id == id }) return
            val d = Engine.currentSet().toMutableSet()
            if (on) { d.add(id); if (id == "anim_fast") d.remove("anim_off"); if (id == "anim_off") d.remove("anim_fast") } else d.remove(id)
            runDesired(d, Catalog.byId(id).title)
        }
        @JavascriptInterface fun applyProfile(name: String) {
            Catalog.profiles.firstOrNull { it.name == name }?.let { runDesired(it.ids, "Perfil ${it.name}") }
        }
        @JavascriptInterface fun restore() {
            AutoService.discardBaseline = true
            prefs.edit().putBoolean("touch_global",false).putBoolean("auto_on",false).apply()
            AutoService.stop(this@MainActivity)
            runDesired(emptySet(), "Restaurar ajustes") {
                SessionPower.stop(this@MainActivity)
                DriverChoice.restore()
                if (TouchEngine.running) TouchEngine.stop(this@MainActivity)
                if (prefs.getBoolean("res_changed",false)) {
                    val result = Engine.setResolutionScale(100)
                    log("Resolución · ${result.out}")
                    if (!result.ok) toastJs("No se pudo restaurar la resolución. Revisa la conexión.")
                }
            }
        }
        @JavascriptInterface fun kill() {
            Engine.io.execute {
                val n = Engine.killAll(prot()); bump("killed", n)
                log("Limpieza · $n solicitudes. Se respetan las apps protegidas.")
                toastJs(if (Build.VERSION.SDK_INT >= 34) "Android gestiona la RAM; no se cerraron apps" else "$n solicitudes de limpieza")
            }
        }
        @JavascriptInterface fun trim() {
            if (Engine.mode() == Mode.NONE) { toastJs("Liberar caché necesita Shizuku o depuración inalámbrica"); return }
            Engine.io.execute {
                val r = Engine.exec("pm trim-caches 9999999999")
                log("pm trim-caches → ${if (r.ok) "ok" else r.out.take(80)}")
                toastJs(if (r.ok) "Caché liberada" else "No se pudo: ${r.out.take(50)}")
            }
        }
        @JavascriptInterface fun setRes(pct: Int) {
            if (Engine.mode() == Mode.NONE) { toastJs("La resolución necesita Shizuku o depuración inalámbrica"); return }
            Engine.io.execute {
                val r = Engine.setResolutionScale(pct)
                log("Resolución $pct% → ${if (r.ok) "aplicada" else r.out.take(100)}")
                toastJs(if (r.ok) "Resolución $pct%" else "No se pudo: ${r.out.take(60)}")
            }
        }
        @JavascriptInterface fun toggle(kind: String, on: Boolean) {
            when (kind) {
                "gs", "fps", "cross" -> {
                    if (on && !Engine.overlayOk()) { fixOverlay(); push("state"); return }
                    val cls = when (kind) { "gs" -> GameSpaceService::class.java; "cross" -> CrosshairService::class.java; else -> FpsOverlayService::class.java }
                    runOnUiThread {
                        val i = Intent(this@MainActivity, cls)
                        try { if (on) { if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i); if (kind == "gs") toast("Desliza la pestaña del borde para abrir Game Space") } else stopService(i) }
                        catch (e: Exception) { toast("No se pudo iniciar: ${e.message}") }
                    }
                    web.postDelayed({ push("state") }, 500)
                }
                "dnd" -> runOnUiThread {
                    val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                    if (!nm.isNotificationPolicyAccessGranted) {
                        toast("Concede el acceso a «No molestar» a ARGENTUM")
                        try { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) } catch (_: Exception) { }
                        push("state")
                    } else nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_NONE else NotificationManager.INTERRUPTION_FILTER_ALL)
                }
            }
        }
        @JavascriptInterface fun fixNotif() = this@MainActivity.fixNotif()
        @JavascriptInterface fun fixOverlay() = this@MainActivity.fixOverlay()

        @JavascriptInterface fun launch(pkg: String) = applyGame(pkg, false)
        @JavascriptInterface fun playGame(pkg: String, force: Boolean) = applyGame(pkg, force)
        @JavascriptInterface fun setGameCfg(pkg: String, json: String) {
            if (!LabProfiles.validPackage(pkg) || json.length > 4096) return
            try {
                val c = JSONObject(json)
                for (k in listOf("tx", "ty")) if (c.has(k)) c.put(k, TouchParams.axis(c.optDouble(k, 1.0)))
                c.put("prof", c.optInt("prof").coerceIn(0, 3))
                for (k in listOf("sx", "sy")) c.put(k, c.optInt(k, 100).coerceIn(0,200))
                if (c.has("sat")) c.put("sat", c.optInt("sat",-1).coerceIn(-1,200))
                prefs.edit().putInt("g_${pkg}_res", c.optInt("res").coerceIn(0,5)).putInt("g_${pkg}_mode", c.optInt("mode").coerceIn(0,3)).putInt("g_${pkg}_fps", c.optInt("fps").coerceIn(0,5))
                    .putInt("g_${pkg}_sx", c.optInt("sx", 100)).putInt("g_${pkg}_sy", c.optInt("sy", 100)).putInt("g_${pkg}_prof", c.optInt("prof"))
                    .putBoolean("g_${pkg}_cross", c.optBoolean("cross")).putString("gjson_$pkg", c.toString()).apply()
            } catch (_: Exception) { }
        }

        // ── herramientas nuevas ──
        @JavascriptInterface fun monitor(): String = PhoneTools.monitor(this@MainActivity).toString()
        @JavascriptInterface fun tech(): String = PhoneTools.tech(this@MainActivity).toString()
        @JavascriptInterface fun phone(): String = PhoneTools.phone(this@MainActivity).toString()
        @JavascriptInterface fun bench() {
            Engine.io.execute {
                val r = PhoneTools.bench()
                val txt = "${r.getLong("single")}|${r.getLong("multi")}|${r.getInt("cores")}"
                val a = prefs.getString("bench_a", "") ?: ""
                if (a.isEmpty()) prefs.edit().putString("bench_a", txt).apply() else prefs.edit().putString("bench_b", txt).apply()
                bump("bench"); log("Benchmark: 1 hilo ${r.getLong("single")} · ${r.getInt("cores")} núcleos ${r.getLong("multi")}")
                push("bench", r.toString()); push("state")
            }
        }
        @JavascriptInterface fun benchReset() { prefs.edit().remove("bench_a").remove("bench_b").apply(); push("state") }
        @JavascriptInterface fun setPhone(key: String, v: String) {
            val cmds: List<String> = when (key) {
                "bright" -> listOf("settings put system screen_brightness_mode 0", "settings put system screen_brightness ${v.toIntOrNull()?.coerceIn(1, 255) ?: 128}")
                "brightAuto" -> listOf("settings put system screen_brightness_mode ${if (v == "1") 1 else 0}")
                "timeout" -> listOf("settings put system screen_off_timeout ${v.toIntOrNull()?.coerceIn(15000,1800000) ?: 60000}")
                "font" -> listOf("settings put system font_scale ${v.toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(0.8f, 1.5f) ?: 1.0f}")
                "rotate" -> listOf("settings put system accelerometer_rotation ${if (v == "1") 1 else 0}")
                "haptic" -> listOf("settings put system haptic_feedback_enabled ${if (v == "1") 1 else 0}")
                "dpi" -> listOf("wm density ${v.toIntOrNull()?.coerceIn(240,720) ?: 420}")
                "dpiReset" -> listOf("wm density reset")
                "night" -> listOf("cmd uimode night ${when (v) { "2" -> "yes"; "1" -> "no"; else -> "auto" }}")
                "dns" -> if (v == "1") listOf("settings put global private_dns_mode hostname", "settings put global private_dns_specifier one.one.one.one") else listOf("settings put global private_dns_mode opportunistic")
                "vol" -> { PhoneTools.setVolume(this@MainActivity, v.toIntOrNull() ?: 50); return }
                else -> return
            }
            if (Engine.mode() == Mode.NONE && cmds.any { !Engine.canViaApi(it) }) { toastJs("Esto necesita el motor conectado (Shizuku o depuración inalámbrica)"); push("state"); return }
            Engine.io.execute {
                var ok = true
                for (c in cmds) { val r = Engine.exec(c); if (!r.ok) { ok = false; log("✗ $c → ${r.out.take(80)}") } }
                if (ok) log("✓ ${cmds.last()}")
                toastJs(if (ok) "Listo" else "No se pudo aplicar (mira el Registro)")
                push("state")
            }
        }
        @JavascriptInterface fun crossSet(json: String) {
            try { JSONObject(json); prefs.edit().putString("crosshair", json).apply(); CrosshairService.inst?.let { runOnUiThread { it.reload() } } } catch (_: Exception) { }
        }
        @JavascriptInterface fun protList(): String {
            val p = prot(); val arr = JSONArray()
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            (try { packageManager.queryIntentActivities(i, 0) } catch (_: Exception) { emptyList() })
                .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
                .filter { it.first != packageName }.distinctBy { it.first }.sortedBy { it.second.lowercase() }.take(160)
                .forEach { arr.put(JSONObject().put("pkg", it.first).put("name", it.second).put("on", it.first in p).put("icon", iconOf(it.first, 72))) }
            return arr.toString()
        }
        @JavascriptInterface fun protSet(pkg: String, on: Boolean) {
            val set = HashSet(prot()); if (on) set.add(pkg) else set.remove(pkg)
            prefs.edit().putStringSet("protected", set).apply(); push("state")
        }
        @JavascriptInterface fun seen22() { prefs.edit().putBoolean("seen_22", true).apply() }
        @JavascriptInterface fun seen23() { prefs.edit().putBoolean("seen_23", true).apply() }

        // ── multiplicador táctil (×0.50 – ×8) ──
        @JavascriptInterface fun touchSet(json: String) {
            try { TouchEngine.save(this@MainActivity, JSONObject(json)) } catch (_: Exception) { return }
            if (TouchEngine.running) Engine.io.execute { TouchEngine.retune(this@MainActivity) }
        }
        @JavascriptInterface fun touchStart() {
            Engine.io.execute {
                val r = TouchEngine.start(this@MainActivity)
                if (r.ok) prefs.edit().putBoolean("touch_global", true).apply()
                log("Motor táctil → ${if (r.ok) "activo (${r.out})" else r.out}")
                toastJs(r.out.take(130))
                push("state")
            }
        }
        @JavascriptInterface fun touchStop() {
            Engine.io.execute { TouchEngine.stop(this@MainActivity); prefs.edit().putBoolean("touch_global", false).apply(); log(TouchEngine.status); toastJs(TouchEngine.status); push("state") }
        }
        @JavascriptInterface fun touchPause(on: Boolean) { Engine.io.execute { TouchEngine.retune(this@MainActivity, enabled = !on) } }

        // ── modo automático ──
        @JavascriptInterface fun autoSet(on: Boolean) {
            prefs.edit().putBoolean("auto_on", on).apply()
            if (!on) AutoService.stop(this@MainActivity)
            else if (AutoService.hasUsage(this@MainActivity)) AutoService.start(this@MainActivity)
            else runOnUiThread {
                toast("Concede «Acceso de uso» a ARGENTUM para detectar tus juegos")
                try { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } catch (_: Exception) { }
            }
            web.postDelayed({ push("state") }, 600)
        }
        @JavascriptInterface fun speak(text: String, rate: Float, pitch: Float) {
            if (!ttsReady) return
            tts?.setLanguage(java.util.Locale.getDefault()); tts?.setSpeechRate(rate); tts?.setPitch(pitch)
            tts?.speak(text.take(600), android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "hugo")
        }
        @JavascriptInterface fun playTime(pkg: String): String {
            val p = prefs
            return JSONObject().put("total", p.getLong("ptime_$pkg", 0L)).put("sessions", p.getInt("psess_$pkg", 0)).toString()
        }
        @JavascriptInterface fun exitInfo(pkg:String) {
            if(!LabProfiles.validPackage(pkg) || allGames().none { it.pkg==pkg })return
            Engine.io.execute {
                val r=Engine.exec("dumpsys activity exit-info $pkg",3200)
                val cause=Regex("reason=[0-9]+ \\(([A-Z_]+)\\)").find(r.out)?.groupValues?.getOrNull(1)
                val text=when(cause) {
                    "LOW_MEMORY"->"Faltó memoria"
                    "USER_REQUESTED"->"Cierre solicitado por el usuario o el sistema"
                    "CRASH","CRASH_NATIVE"->"Fallo de la aplicación"
                    "ANR"->"La aplicación dejó de responder"
                    else -> cause?:"Sin motivo legible · comprueba el motor"
                }
                runOnUiThread { android.app.AlertDialog.Builder(this@MainActivity).setTitle("Último cierre").setMessage(text).setPositiveButton("Cerrar",null).show() }
            }
        }
        @JavascriptInterface fun autoGs(on: Boolean) { prefs.edit().putBoolean("auto_gs", on).apply(); push("state") }
        @JavascriptInterface fun usageSettings() { runOnUiThread { try { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } catch (_: Exception) { toast("Ajustes → Apps → Acceso especial → Acceso de uso") } } }

        // ── pantalla y sonido ──
        @JavascriptInterface fun satSet(pct: Int) {
            if (pct !in 0..200) { toastJs("Saturación inválida"); return }
            prefs.edit().putInt("sat_global", pct).apply()
            if (Engine.mode() == Mode.NONE) { toastJs("El color necesita el motor conectado"); push("state"); return }
            Engine.io.execute { val r = Engine.setSaturation(pct / 100f); log("Saturación $pct% → ${if (r.ok) "ok" else r.out.take(70)}"); if (!r.ok) toastJs("Tu teléfono no aceptó el filtro de color") }
        }
        @JavascriptInterface fun audioSet(preset: Int, gain: Int) {
            prefs.edit().putInt("audio_preset", preset).putInt("audio_gain", gain).apply()
            Engine.io.execute {
                val msg = AudioFx.apply(preset, gain)
                if ((preset > 0 || gain > 0) && !AutoService.running) AutoService.start(this@MainActivity)
                toastJs(msg); push("state")
            }
        }
        @JavascriptInterface fun pingNow() { Engine.io.execute { val m = Ping.measure(); push("ping", m.toString()) } }
        @JavascriptInterface fun verifyGame(pkg: String) {
            if (!LabProfiles.validPackage(pkg)) return
            Engine.io.execute {
                val r = Engine.exec("cmd game list-configs $pkg")
                log("list-configs $pkg → ${r.out.take(300)}")
                toastJs(if (r.ok) "Configuración leída: mira el Registro (Perfil)" else "No se pudo leer: ${r.out.take(60)}")
            }
        }
        @JavascriptInterface fun addGame(pkg: String, name: String) {
            if (!LabProfiles.validPackage(pkg) || !installed(pkg)) return
            val added = GameLibrary.setVisible(this@MainActivity,pkg,true) ?: return
            toastJs("${added.name} añadido"); push("state")
        }
        @JavascriptInterface fun hideGame(pkg: String) {
            if (!LabProfiles.validPackage(pkg)) return
            val game = GameLibrary.setVisible(this@MainActivity,pkg,false) ?: return
            toastJs("${game.name} oculto · tus ajustes se conservan"); push("state")
        }
        @JavascriptInterface fun listIcons(packages: String) {
            if (packages.length > 5200) return
            Engine.io.execute {
                val array = runCatching { JSONArray(packages) }.getOrNull() ?: return@execute
                val allowed = GameLibrary.selectable(this@MainActivity).map { it.pkg }.toSet()
                val icons = JSONObject()
                for (i in 0 until minOf(18,array.length())) {
                    val key = array.optString(i)
                    if (key in allowed) icons.put(key,iconOf(key,64))
                }
                push("icons",icons.toString())
            }
        }
        @JavascriptInterface fun listApps(): String {
            val arr = JSONArray()
            GameLibrary.selectable(this@MainActivity).forEach { game ->
                arr.put(JSONObject().put("pkg",game.pkg).put("name",game.name))
            }
            return arr.toString()
        }
        @JavascriptInterface fun shizuku() {
            runOnUiThread {
                when {
                    Engine.mode() == Mode.SHIZUKU -> toast("Shizuku ya está conectado")
                    !Engine.shizukuInstalled() -> try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=moe.shizuku.privileged.api"))) }
                        catch (_: Exception) { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/RikkaApps/Shizuku/releases"))) } catch (_: Exception) { } }
                    !Engine.shizukuRunning() -> packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")?.let { startActivity(it) } ?: toast("No pude abrir Shizuku")
                    else -> Engine.shizukuRequest()
                }
            }
        }
        @JavascriptInterface fun devSettings() {
            runOnUiThread { try { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } catch (_: Exception) { try { startActivity(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)) } catch (_: Exception) { toast("Abre Ajustes manualmente") } } }
        }
        @JavascriptInterface fun pair() = startPairing()
        @JavascriptInterface fun reconnect() {
            toastJs("Conectando…")
            Engine.io.execute {
                val ok = PairFlow.connectNow(applicationContext, 12000)
                toastJs(if (ok) "Conectado ✓" else "No pude conectar: activa la Depuración inalámbrica")
                push("state")
            }
        }

        @JavascriptInterface fun setName(n: String) { prefs.edit().putString("user_name", n.take(24)).apply(); push("state") }
        @JavascriptInterface fun setAccent(hex: String) {
            try { Pal.accent = Color.parseColor(hex); prefs.edit().putString("accent", hex).apply() } catch (_: Exception) { }
            push("state")
        }
        @JavascriptInterface fun exportProfile() {
            val o = JSONObject(); Catalog.tweaks.forEach { o.put(it.id, prefs.getBoolean("tw_${it.id}", false)) }
            copy(Base64.encodeToString(o.toString().toByteArray(), Base64.NO_WRAP), "Perfil copiado: pégalo en Importar de otro celular")
        }
        @JavascriptInterface fun importProfile(b64: String) {
            try {
                val o = JSONObject(String(Base64.decode(b64, Base64.DEFAULT)))
                runDesired(Catalog.tweaks.filter { o.optBoolean(it.id, false) }.map { it.id }.toSet(), "Perfil importado")
            } catch (_: Exception) { toastJs("Perfil inválido") }
        }
        @JavascriptInterface fun copy(text: String, msg: String) {
            runOnUiThread { (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("argentum", text)) }
            toastJs(msg)
        }
        @JavascriptInterface fun clearLog() { synchronized(logs) { logs.clear() }; push("state") }
        @JavascriptInterface fun whatsapp(n: String) {
            runOnUiThread { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$n"))) } catch (_: Exception) { toast("No pude abrir WhatsApp") } }
        }
    }
}
