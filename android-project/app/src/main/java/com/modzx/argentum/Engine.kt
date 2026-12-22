package com.modzx.argentum

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Motor de ejecución: Shizuku → ADB inalámbrico → Root → API de ajustes (limitada).

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors

data class Cmd(val ok: Boolean, val out: String)

enum class Mode(val label: String) {
    NONE("Sin conexión"), SHIZUKU("Shizuku"), ADB("Depuración inalámbrica"), ROOT("Root")
}

object Engine {
    lateinit var app: Context
    val io = Executors.newFixedThreadPool(3)

    @Volatile var rootOk = false
    @Volatile var listener: (() -> Unit)? = null

    private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    fun init(ctx: Context) {
        app = ctx.applicationContext
        try {
            Shizuku.addBinderReceivedListenerSticky(Shizuku.OnBinderReceivedListener { onShizukuChange() })
            Shizuku.addBinderDeadListener(Shizuku.OnBinderDeadListener { listener?.invoke() })
            Shizuku.addRequestPermissionResultListener(Shizuku.OnRequestPermissionResultListener { _, _ -> onShizukuChange() })
        } catch (_: Throwable) { }
        io.execute { checkRoot() }
    }

    private fun onShizukuChange() {
        if (shizukuRunning() && shizukuGranted()) afterConnected()
        listener?.invoke()
    }

    // ── estado ──────────────────────────────────────────────────────
    fun shizukuInstalled(): Boolean = try { app.packageManager.getPackageInfo(SHIZUKU_PKG, 0); true } catch (_: Exception) { false }
    fun shizukuRunning(): Boolean = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
    fun shizukuGranted(): Boolean = try { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (_: Throwable) { false }
    fun shizukuRequest() { try { Shizuku.requestPermission(4242) } catch (_: Throwable) { } }

    fun mode(): Mode = when {
        shizukuRunning() && shizukuGranted() -> Mode.SHIZUKU
        ArgAdb.connected() -> Mode.ADB
        rootOk -> Mode.ROOT
        else -> Mode.NONE
    }

    fun hasSecure(): Boolean =
        app.packageManager.checkPermission("android.permission.WRITE_SECURE_SETTINGS", app.packageName) == PackageManager.PERMISSION_GRANTED

    fun notificationsOk(): Boolean = try {
        (app.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).areNotificationsEnabled()
    } catch (_: Throwable) { true }

    fun overlayOk(): Boolean = Settings.canDrawOverlays(app)

    fun checkRoot() {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/system/sd/xbin/su", "/data/adb/magisk")
        var ok = paths.any { java.io.File(it).exists() }
        if (ok) {
            val r = runProc(ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start(), 5000)
            ok = r.ok && r.out.contains("uid=0")
        }
        rootOk = ok
        listener?.invoke()
    }

    fun displayHz(): Int = try {
        @Suppress("DEPRECATION")
        val d = (app.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay
        if (Build.VERSION.SDK_INT >= 23) d.supportedModes.maxOf { it.refreshRate }.toInt().coerceIn(60, 360) else d.refreshRate.toInt()
    } catch (_: Exception) { 60 }

    // ── ejecución ───────────────────────────────────────────────────
    fun exec(cmd: String, timeoutMs: Long = 9000): Cmd = try {
        when (mode()) {
            Mode.SHIZUKU -> runProc(Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null), timeoutMs)
            Mode.ADB -> ArgAdb.shell(cmd, timeoutMs)
            Mode.ROOT -> runProc(ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start(), timeoutMs)
            Mode.NONE -> viaApi(cmd)
        }
    } catch (t: Throwable) {
        Cmd(false, t.message ?: t.javaClass.simpleName)
    }

    /** ¿Se puede ejecutar este comando sin shell? (solo `settings` y kill-all) */
    fun canViaApi(cmd: String): Boolean = cmd.startsWith("settings put ") || cmd.startsWith("settings delete ") || cmd == "am kill-all"

    private fun viaApi(cmd: String): Cmd {
        if (cmd == "am kill-all") return Cmd(true, "${killAll()} paquetes")
        if (!cmd.startsWith("settings ")) return Cmd(false, "necesita Shizuku, depuración inalámbrica o root")
        val t = cmd.trim().split(Regex("\\s+"), limit = 5)
        if (t.size < 4) return Cmd(false, "comando inválido")
        val ns = t[2]; val key = t[3]
        val value: String? = when (t[1]) { "put" -> t.getOrNull(4) ?: return Cmd(false, "falta el valor"); "delete" -> null; else -> return Cmd(false, "no soportado") }
        if (!hasSecure()) return Cmd(false, "falta el permiso WRITE_SECURE_SETTINGS (conecta Shizuku o ADB)")
        return try {
            val cr = app.contentResolver
            val ok = when (ns) {
                "global" -> Settings.Global.putString(cr, key, value)
                "system" -> Settings.System.putString(cr, key, value)
                "secure" -> Settings.Secure.putString(cr, key, value)
                else -> false
            }
            Cmd(ok, if (ok) "ok" else "Android rechazó el ajuste")
        } catch (e: Exception) { Cmd(false, e.message ?: "sin permiso") }
    }

    fun readSetting(ns: String, key: String): String? = try {
        val cr = app.contentResolver
        when (ns) { "global" -> Settings.Global.getString(cr, key); "system" -> Settings.System.getString(cr, key); "secure" -> Settings.Secure.getString(cr, key); else -> null }
    } catch (_: Exception) { null }

    /** Lee de vuelta un `settings put` para comprobar que Android lo aceptó. */
    fun verifyPut(cmd: String): String? {
        val t = cmd.trim().split(Regex("\\s+"), limit = 5)
        if (t.size < 5 || t[0] != "settings" || t[1] != "put") return null
        val now = readSetting(t[2], t[3])
        return if (now == t[4]) "verificado ${t[3]}=$now" else "no coincide ${t[3]}=${now ?: "null"} (esperado ${t[4]})"
    }

    fun killAll(except: Set<String> = emptySet()): Int {
        val pm = app.packageManager
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val home = try {
            pm.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName
        } catch (_: Exception) { null }
        var n = 0
        for (ai in pm.getInstalledApplications(0)) {
            val p = ai.packageName
            if (p == app.packageName || p == home || p in except) continue
            val system = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0 && ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0
            if (system) continue
            try { am.killBackgroundProcesses(p); n++ } catch (_: Exception) { }
        }
        return n
    }

    /** Al obtener shell: concede a ARGENTUM los permisos que necesita para trabajar sola. */
    fun afterConnected() {
        io.execute {
            val pkg = app.packageName
            exec("pm grant $pkg android.permission.WRITE_SECURE_SETTINGS")
            if (Build.VERSION.SDK_INT >= 33) exec("pm grant $pkg android.permission.POST_NOTIFICATIONS")
            exec("appops set $pkg SYSTEM_ALERT_WINDOW allow")
            exec("appops set $pkg WRITE_SETTINGS allow")
            listener?.invoke()
        }
    }


    // ── estado persistente + aplicación por lotes ────────────────────
    val prefs get() = app.getSharedPreferences("argentum_state", Context.MODE_PRIVATE)
    fun currentSet(): Set<String> = Catalog.tweaks.filter { prefs.getBoolean("tw_${it.id}", false) }.map { it.id }.toSet()

    class ApplyResult(val ok: Boolean, val needShell: Boolean, val changed: List<Pair<String, Boolean>>, val lines: List<String>)

    /** Lleva el sistema al conjunto deseado de ajustes. Solo cambia lo que difiere y verifica cada uno. */
    fun applyDesired(desired0: Set<String>, hz: Int): ApplyResult {
        var desired = desired0
        if ("anim_fast" in desired && "anim_off" in desired) desired = desired - "anim_fast"
        val cur = currentSet()
        val todo = ArrayList<Pair<String, Boolean>>()
        for (t in Catalog.tweaks) {
            val want = t.id in desired; val have = t.id in cur
            if (want != have) todo += t.id to want
        }
        if (todo.isEmpty()) return ApplyResult(true, false, emptyList(), listOf("Nada que cambiar: ya estaba aplicado"))
        val lines = ArrayList<String>(); val done = ArrayList<Pair<String, Boolean>>()
        var allOk = true; var needShell = false
        for ((id, on) in todo) {
            val t = Catalog.byId(id)
            val cs = if (on) t.on(hz) else t.off(hz)
            var ok = true
            for (c in cs) {
                if (mode() == Mode.NONE && !canViaApi(c)) { ok = false; needShell = true; lines += "✗ ${t.title}: necesita Shizuku o depuración inalámbrica"; break }
                val r = exec(c)
                if (!r.ok) { ok = false; lines += "✗ ${t.title}: ${r.out.take(90)}"; break }
            }
            if (ok) {
                prefs.edit().putBoolean("tw_$id", on).apply()
                done += id to on
                val v = if (on) cs.firstOrNull { it.startsWith("settings put") }?.let { verifyPut(it) } else null
                lines += "✓ ${t.title}" + (v?.let { " · $it" } ?: "")
            } else allOk = false
        }
        return ApplyResult(allOk, needShell, done, lines)
    }

    // ── resolución global (reversible), calculada sobre el tamaño físico real ──
    private fun parseDims(out: String, label: String): Pair<Int, Int>? {
        val m = Regex("$label[^\\d]*(\\d+)x(\\d+)").find(out) ?: return null
        return m.groupValues[1].toInt() to m.groupValues[2].toInt()
    }

    fun setResolutionScale(pct: Int): Cmd {
        if (pct >= 100) { val a = exec("wm size reset"); exec("wm density reset"); return a }
        val size = exec("wm size")
        val ps = parseDims(size.out, "Physical size") ?: return Cmd(false, "no pude leer el tamaño físico (${size.out.take(50)})")
        val dens = Regex("Physical density: (\\d+)").find(exec("wm density").out)?.groupValues?.get(1)?.toIntOrNull()
        val w = (ps.first * pct / 100) / 2 * 2
        val h = (ps.second * pct / 100) / 2 * 2
        val r = exec("wm size ${w}x$h")
        if (r.ok && dens != null) exec("wm density ${dens * pct / 100}")
        return r
    }

    fun runProc(p: Process, timeoutMs: Long): Cmd {
        val o1 = StringBuilder(); val o2 = StringBuilder()
        val t1 = Thread { try { p.inputStream.bufferedReader().forEachLine { o1.append(it).append('\n') } } catch (_: Exception) { } }
        val t2 = Thread { try { p.errorStream.bufferedReader().forEachLine { o2.append(it).append('\n') } } catch (_: Exception) { } }
        t1.start(); t2.start()
        var code = -1
        val w = Thread { try { code = p.waitFor() } catch (_: Exception) { } }
        w.start(); w.join(timeoutMs)
        if (w.isAlive) { try { p.destroy() } catch (_: Exception) { }; return Cmd(false, "tiempo agotado") }
        t1.join(600); t2.join(600)
        val out = (o1.toString() + o2.toString()).trim()
        return Cmd(code == 0, out)
    }
}
