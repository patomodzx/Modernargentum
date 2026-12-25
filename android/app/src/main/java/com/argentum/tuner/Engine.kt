package com.argentum.tuner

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

    @Synchronized fun init(ctx: Context) {
        if (::app.isInitialized) return
        app = ctx.applicationContext
        try {
            Shizuku.addBinderReceivedListenerSticky(Shizuku.OnBinderReceivedListener { onShizukuChange() })
            Shizuku.addBinderDeadListener(Shizuku.OnBinderDeadListener { listener?.invoke() })
            Shizuku.addRequestPermissionResultListener(Shizuku.OnRequestPermissionResultListener { _, _ -> onShizukuChange() })
        } catch (_: Throwable) { }
        io.execute { checkRoot() }
    }

    private fun onShizukuChange() {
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
        Build.VERSION.SDK_INT < 24 || (app.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).areNotificationsEnabled()
    } catch (_: Throwable) { true }

    fun overlayOk(): Boolean = Settings.canDrawOverlays(app)

    fun checkRoot() {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/system/sd/xbin/su", "/data/adb/magisk")
        var ok = paths.any { java.io.File(it).exists() }
        if (ok) {
            ok = runCatching {
                val r = runProc(ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start(), 5000)
                r.ok && r.out.contains("uid=0")
            }.getOrDefault(false)
        }
        rootOk = ok
        listener?.invoke()
    }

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

    /** Saturación de color de toda la pantalla (1.0 = normal). Necesita shell; algunos fabricantes la ignoran. */
    fun setSaturation(v: Float): Cmd = exec("service call SurfaceFlinger 1022 f ${v.coerceIn(0f, 3f)}")

    fun killAll(except: Set<String> = emptySet()): Int {
        if(Build.VERSION.SDK_INT >= 34) return 0
        val pm = app.packageManager
        val exclusions=runCatching { BackgroundBudget.protect(app).toMutableSet() }.getOrElse { return 0 }
        exclusions.addAll(except)
        exclusions.addAll(GameLibrary.games(app).map { it.pkg })
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        var n = 0
        for (ai in pm.getInstalledApplications(0)) {
            val p = ai.packageName
            if(BackgroundBudget.excluded(p,exclusions))continue
            if(ai.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)!=0)continue
            try { am.killBackgroundProcesses(p); n++ } catch (_: Exception) { }
        }
        return n
    }

    // Conectar el transporte no otorga permisos de notificaciones, superposición ni uso.
    // Cada módulo pide al usuario el acceso necesario con la interfaz de Android.

    // ── estado persistente + aplicación por lotes ────────────────────
    val prefs get() = app.getSharedPreferences("argentum_state", Context.MODE_PRIVATE)
    fun currentSet(): Set<String> = Catalog.tweaks.filter { prefs.getBoolean("tw_${it.id}", false) }.map { it.id }.toSet()

    class ApplyResult(val ok: Boolean, val needShell: Boolean, val changed: List<Pair<String, Boolean>>, val lines: List<String>)

    private val systemLock = Any()
    /** Desactiva primero el perfil anterior (anim_off y anim_fast comparten claves). */
    fun applyDesired(desired0: Set<String>, hz: Int): ApplyResult = synchronized(systemLock) {
        val desired = if ("anim_fast" in desired0 && "anim_off" in desired0) desired0 - "anim_fast" else desired0
        val current = currentSet()
        val todo = Catalog.tweaks.filter { (it.id in desired) != (it.id in current) || it.id !in desired && SettingJournal.pending(it.id) }
            .sortedBy { it.id in desired }
        val lines = ArrayList<String>(); val done = ArrayList<Pair<String, Boolean>>()
        var allOk = true; var needShell = false
        for (t in todo) {
            val id = t.id; val on = id in desired
            val commands = if (on) t.on(hz) else t.off(hz)
            val start = android.os.SystemClock.elapsedRealtime()
            val result = when {
                mode() == Mode.NONE && commands.any { !canViaApi(it) || !hasSecure() } -> {
                    needShell = true; Cmd(false, "Conecta Shizuku o la depuración inalámbrica")
                }
                commands.all { it.startsWith("settings ") } -> SettingJournal.change(id, on, commands)
                else -> {
                    // Certain device commands expose no readback: distinguish acceptance from verification.
                    var status = Cmd(true, "comando aceptado, sin lectura disponible")
                    for (cmd in commands) {
                        val result = exec(cmd)
                        if (!result.ok) { status = result; break }
                    }
                    if (status.ok) prefs.edit().putBoolean("tw_$id",on).apply()
                    status
                }
            }
            if (result.ok) done += id to on else allOk = false
            val duration = android.os.SystemClock.elapsedRealtime() - start
            lines += "${if (result.ok) "✓" else "✗"} ${t.title}: ${result.out.take(128)} · $duration ms"
        }
        if (lines.isEmpty()) lines += "Nada que cambiar: ya estaba aplicado"
        ApplyResult(allOk, needShell, done, lines)
    }

    // ── resolución global (reversible), calculada sobre el tamaño físico real ──
    private fun parseDims(out: String, label: String): Pair<Int, Int>? {
        val m = Regex("$label[^\\d]*(\\d+)x(\\d+)").find(out) ?: return null
        return m.groupValues[1].toInt() to m.groupValues[2].toInt()
    }

    fun setResolutionScale(pct: Int): Cmd = synchronized(systemLock) {
        if (pct !in 60..100) return@synchronized Cmd(false,"Escala fuera de rango")
        val size = exec("wm size"); val density = exec("wm density")
        val physical = parseDims(size.out,"Physical size")
        val native = Regex("Physical density: ([0-9]+)").find(density.out)?.groupValues?.get(1)?.toIntOrNull()
        if (!size.ok || !density.ok || physical == null || native == null) return@synchronized Cmd(false,"No se pudo leer la pantalla")
        val oldSize = parseDims(size.out,"Override size")?.let { "${it.first}x${it.second}" } ?: "reset"
        val oldDensity = Regex("Override density: ([0-9]+)").find(density.out)?.groupValues?.get(1) ?: "reset"
        val target = if (pct < 100) "${physical.first*pct/200*2}x${physical.second*pct/200*2}" else prefs.getString("res_base", "reset").orEmpty()
        val dpi = if (pct < 100) (native*pct/100).toString() else prefs.getString("dpi_base", "reset").orEmpty()
        if (!target.matches(Regex("reset|[0-9]+x[0-9]+")) || !dpi.matches(Regex("reset|[0-9]+"))) return@synchronized Cmd(false,"Línea base inválida")
        if (pct < 100 && !prefs.getBoolean("res_changed",false) && !prefs.edit().putString("res_base",oldSize).putString("dpi_base",oldDensity).putBoolean("res_changed",true).commit())
            return@synchronized Cmd(false,"Falló la copia de la pantalla")
        if (!exec("wm size $target").ok || !exec("wm density $dpi").ok) {
            val a = exec("wm size $oldSize"); val b = exec("wm density $oldDensity")
            return@synchronized Cmd(false, if (a.ok && b.ok) "Cambio rechazado; se repuso el ajuste anterior" else "Error, revisa la resolución")
        }
        if (pct >= 100) prefs.edit().remove("res_base").remove("dpi_base").remove("res_changed").commit()
        Cmd(true,"Cambio de pantalla aceptado")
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
