package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Modo automático: detecta qué juego está abierto y aplica (y luego revierte) su configuración.
// Aquí viven también el ping, el ecualizador y el filtro de color.

import android.app.AppOpsManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.widget.Toast
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Socket

/** Ping real (conexión TCP a 1.1.1.1:443). Se activa solo mientras alguien lo mira. */
object Ping {
    @Volatile var ms = -1
    private var refs = 0
    private var th: Thread? = null
    @Synchronized fun acquire() {
        refs++
        if (th == null) th = Thread {
            try { while (refs > 0) { ms = measure(); Thread.sleep(2500) } } catch (_: InterruptedException) { }
            th = null
        }.also { it.isDaemon = true; it.start() }
    }
    @Synchronized fun release() { refs = (refs - 1).coerceAtLeast(0); if (refs == 0) { th?.interrupt(); ms = -1 } }
    fun measure(): Int = try {
        val t = System.nanoTime(); Socket().use { it.connect(InetSocketAddress("1.1.1.1", 443), 1500) }; ((System.nanoTime() - t) / 1_000_000).toInt()
    } catch (_: Exception) { -1 }
}

/** Ecualizador global (sesión 0): realza pasos y disparos. Depende del teléfono: algunos ignoran los efectos globales. */
object AudioFx {
    private var eq: Equalizer? = null
    private var loud: LoudnessEnhancer? = null
    val names = listOf("Apagado", "Pasos y disparos", "Graves potentes", "Voces claras")
    private val curves = arrayOf(floatArrayOf(), floatArrayOf(-0.7f, -0.4f, 0f, 0.8f, 0.6f), floatArrayOf(0.9f, 0.6f, 0f, -0.2f, -0.3f), floatArrayOf(-0.5f, -0.1f, 0.6f, 0.6f, 0f))

    @Synchronized fun apply(preset: Int, gainMb: Int): String {
        release()
        if (preset <= 0 && gainMb <= 0) return "Sonido normal"
        return try {
            if (preset > 0) {
                val e = Equalizer(0, 0); eq = e
                val r = e.bandLevelRange; val bands = e.numberOfBands.toInt()
                val curve = curves[preset.coerceIn(0, 3)]
                for (b in 0 until bands) {
                    val f = curve[(b * (curve.size - 1)) / (bands - 1).coerceAtLeast(1)]
                    e.setBandLevel(b.toShort(), (if (f < 0) -f * r[0] else f * r[1]).toInt().toShort())
                }
                e.enabled = true
            }
            if (gainMb > 0) { val l = LoudnessEnhancer(0); l.setTargetGain(gainMb); l.enabled = true; loud = l }
            "Sonido aplicado"
        } catch (e: Throwable) { release(); "Este teléfono no permite efectos de audio globales" }
    }
    @Synchronized fun release() { try { eq?.release() } catch (_: Exception) { }; try { loud?.release() } catch (_: Exception) { }; eq = null; loud = null }
}

class AutoService : Service() {
    companion object {
        @Volatile var running = false
        @Volatile var current = ""
        @Volatile var activeGame = ""; private set
        @Volatile var discardBaseline = false
        fun hasUsage(ctx: Context): Boolean = try {
            val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val m = if (Build.VERSION.SDK_INT >= 29) ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
                    else @Suppress("DEPRECATION") ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
            m == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) { false }
        fun start(ctx: Context) { try { val i = Intent(ctx, AutoService::class.java); if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i) } catch (_: Exception) { } }
        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, AutoService::class.java)) }
    }

    private val main = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("argentum_state", MODE_PRIVATE) }
    private var inGame: String? = null
    private var enterAt: Long = 0
    private var prevSet: Set<String>? = null
    private var startedCross = false
    private var satApplied = false
    private var returnToManual = false
    private var backedOff = false

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true; discardBaseline = false
        Engine.init(this)
        startFg(4123, "argentum_auto", "ARGENTUM Automático", "ARGENTUM · Modo automático", "Aplico tu configuración al abrir cada juego")
        AudioFx.apply(prefs.getInt("audio_preset", 0), prefs.getInt("audio_gain", 0))
        main.postDelayed(tick, 550)
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            Engine.io.execute {
                try {
                    if (running && prefs.getBoolean("auto_on",false)) {
                        val pkg = ForegroundGame.read(this@AutoService)
                        if (pkg != current) { current = pkg; onChange(pkg) }
                        val active = inGame
                        if (active!=null) SessionPower.tick(this@AutoService,active)
                        if (active != null && !SessionPower.bound(active) && !backedOff && cfgOf(active).optInt("prof",0) in 2..3 &&
                            LabProfiles.profile(this@AutoService,active)?.optBoolean("thermal",true) != false && ThermalGuard.cooling(this@AutoService)) {
                            backedOff = true
                            val result = Engine.applyDesired(Catalog.profiles.first().ids,prefs.getInt("hz",60))
                            toast(if (result.ok) "Enfriamiento · Equilibrio" else "Enfriamiento · revisa el perfil del sistema")
                        }
                    }
                } catch (_:Exception) {
                    SessionPower.audit("Modo automático · lectura interrumpida, se intentará restaurar")
                    if(inGame!=null)runCatching { revert() }
                    current=""
                } finally { if (running) main.postDelayed(this,1500) }
            }
        }
    }

    private fun cfgOf(pkg: String): JSONObject = try { JSONObject(prefs.getString("gjson_$pkg", "{}")!!) } catch (_: Exception) { JSONObject() }
    private fun toast(s: String) = main.post { Toast.makeText(applicationContext, s, Toast.LENGTH_SHORT).show() }

    @Synchronized private fun onChange(pkg: String) {
        val isGame = pkg.isNotEmpty()
        if (isGame && inGame != pkg) { if (inGame != null) revert(); enter(pkg) }
        else if (!isGame && inGame != null) revert()
    }

    private fun enter(pkg: String) {
        activeGame = pkg; inGame = pkg; enterAt = System.currentTimeMillis(); prefs.edit().putInt("psess_$pkg", prefs.getInt("psess_$pkg", 0) + 1).apply()
        val c = cfgOf(pkg); val t = TouchEngine.config(this)
        val hz = prefs.getInt("hz", 60)
        prevSet = Engine.currentSet()
        backedOff = false
        val lab = LabProfiles.profile(this,pkg)
        val prof = if (SessionPower.bound(pkg)) 0 else if (lab?.optBoolean("thermal",true) != false && ThermalGuard.cooling(this)) c.optInt("prof",0).coerceIn(0,1) else c.optInt("prof", 0)
        if (prof in 1..3 && Engine.mode() != Mode.NONE || prof in 1..3 && Catalog.profiles[prof - 1].ids.all { id -> Catalog.byId(id).on(hz).all { Engine.canViaApi(it) } }) {
            Engine.applyDesired(Catalog.profiles[prof - 1].ids, hz)
        }
        // multiplicador táctil
        if (t.optBoolean("auto", true) && Engine.mode() != Mode.NONE && TouchEngine.available(this)) {
            val own = c.optBoolean("tOn", false)
            val globalOn = prefs.getBoolean("touch_global", false)
            returnToManual = TouchEngine.running && !TouchEngine.startedByAuto
            if (lab != null && !lab.optBoolean("enabled",false)) {
                if (returnToManual) TouchEngine.retune(this,enabled=false)
            } else if (lab != null || own || globalOn) {
                val mx = if (own) c.optDouble("tx", 3.0) else null; val my = if (own) (if (c.optBoolean("tLink", true)) c.optDouble("tx", 3.0) else c.optDouble("ty", 3.0)) else null
                val r = TouchEngine.start(this, mx, my, auto = true, pkg = pkg)
                toast("Táctil · ${r.out.take(115)}")
            }
        }
        val sat = c.optInt("sat", -1)
        if (sat >= 0 && sat != 100 && Engine.mode() != Mode.NONE) { Engine.setSaturation(sat / 100f); satApplied = true }
        if (c.optBoolean("cross", false) && !CrosshairService.running && Engine.overlayOk()) { main.post { try { val i = Intent(this, CrosshairService::class.java); if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i) } catch (_: Exception) { }; startedCross = true } }
        if (!SessionPower.bound(pkg) && prefs.getBoolean("auto_gs", false) && !GameSpaceService.running && Engine.overlayOk()) { main.post { try { val i = Intent(this, GameSpaceService::class.java); if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i) } catch (_: Exception) { } } }
        prefs.edit().putInt("st_games", prefs.getInt("st_games", 0) + 1).apply()
    }

    private fun saveTime(pkg: String) {
        if (enterAt <= 0) return
        val d = (System.currentTimeMillis() - enterAt).coerceIn(0, 6 * 3600_000L)
        prefs.edit().putLong("ptime_$pkg", prefs.getLong("ptime_$pkg", 0L) + d).apply(); enterAt = 0
    }

    @Synchronized private fun revert() {
        inGame?.let { saveTime(it); DriverChoice.restore(it) }
        SessionPower.leave(this)
        val before = prevSet
        if (returnToManual && TouchEngine.running && prefs.getBoolean("touch_global",false)) TouchEngine.start(this)
        else if (TouchEngine.running && TouchEngine.startedByAuto) TouchEngine.stop(this)
        returnToManual = false
        if (satApplied) { Engine.setSaturation(prefs.getInt("sat_global",100).coerceIn(0,200)/100f); satApplied = false }
        if (startedCross) { stopService(Intent(this, CrosshairService::class.java)); startedCross = false }
        if (!discardBaseline && before != null && Engine.currentSet() != before) Engine.applyDesired(before, prefs.getInt("hz", 60))
        inGame = null; prevSet = null; activeGame = ""
    }

    override fun onDestroy() {
        running = false; current = ""; activeGame = ""
        main.removeCallbacksAndMessages(null)
        Engine.io.execute { if (inGame != null) revert(); AudioFx.release() }
        super.onDestroy()
    }
}
