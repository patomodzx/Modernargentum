package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Monitor en vivo, benchmark, ficha técnica y lectura de ajustes del teléfono.

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object PhoneTools {

    fun cpuTempC(): Float? {
        return try {
            for (i in 0..14) {
                val dir = File("/sys/class/thermal/thermal_zone$i")
                val type = File(dir, "type").takeIf { it.canRead() }?.readText()?.trim()?.lowercase() ?: continue
                if (type.contains("cpu") || type.contains("soc") || type.contains("tsens") || type.contains("big") || type.contains("mtktscpu")) {
                    val raw = File(dir, "temp").takeIf { it.canRead() }?.readText()?.trim()?.toFloatOrNull() ?: continue
                    val v = if (raw > 1000f) raw / 1000f else raw
                    if (v in 10f..110f) return v
                }
            }
            null
        } catch (_: Exception) { null }
    }

    fun monitor(ctx: Context): JSONObject {
        val o = JSONObject()
        val b = try { ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) } catch (_: Exception) { null }
        val level = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = (b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)
        if (b != null && b.hasExtra(BatteryManager.EXTRA_LEVEL)) o.put("batt", (level * 100 / scale).coerceIn(0,100))
        o.put("temp", (b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f)
        o.put("charging", (b?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) > 0)
        cpuTempC()?.let { o.put("cpu", it) }
        val mi = ActivityManager.MemoryInfo()
        (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        o.put("ramFreeMb", mi.availMem / 1048576L); o.put("ramTotalMb", mi.totalMem / 1048576L)
        try {
            val st = StatFs(Environment.getDataDirectory().path)
            o.put("storFreeGb", st.availableBytes / 1073741824.0); o.put("storTotalGb", st.totalBytes / 1073741824.0)
        } catch (_: Exception) { }
        return o
    }

    private fun spin(ms: Long): Long {
        val end = System.nanoTime() + ms * 1_000_000L
        var x = 1.000001; var s = 88172645463325252L; var n = 0L
        while (System.nanoTime() < end) {
            for (k in 0 until 2000) { x = x * 1.0000001 + 0.0000001; s = s xor (s shl 13); s = s xor (s ushr 7); s = s xor (s shl 17) }
            n += 2000
        }
        if (x == 0.0 && s == 0L) System.out.print("")
        return n
    }

    /** ~1.5 s: un hilo y todos los núcleos. Sirve para comparar ANTES/DESPUÉS en el mismo teléfono. */
    fun bench(): JSONObject {
        val single = spin(600)
        val cores = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val sums = LongArray(cores)
        val th = (0 until cores).map { i -> Thread { sums[i] = spin(600) } }
        th.forEach { it.start() }; th.forEach { it.join() }
        return JSONObject().put("single", single / 1000).put("multi", sums.sum() / 1000).put("cores", cores)
    }

    fun tech(ctx: Context): JSONArray {
        val a = JSONArray()
        fun add(k: String, v: String) { a.put(JSONArray().put(k).put(v)) }
        val m = monitor(ctx)
        val dm = ctx.resources.displayMetrics
        val dev = Dev(ctx)
        add("Modelo", dev.name)
        add("Procesador (SoC)", dev.soc)
        add("Núcleos", "${Runtime.getRuntime().availableProcessors()}")
        add("Arquitectura", Build.SUPPORTED_ABIS.joinToString(", "))
        add("Memoria RAM", "${dev.ramGb} GB (${m.optLong("ramFreeMb")} MB libres)")
        add("Almacenamiento", String.format("%.0f GB (%.0f GB libres)", m.optDouble("storTotalGb"), m.optDouble("storFreeGb")))
        add("Pantalla", "${dm.widthPixels}×${dm.heightPixels} · ${dm.densityDpi} dpi · ${dev.hz} Hz")
        add("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        if (Build.VERSION.SDK_INT >= 23) add("Parche de seguridad", Build.VERSION.SECURITY_PATCH)
        add("Kernel", System.getProperty("os.version") ?: "—")
        add("Versión de compilación", Build.DISPLAY)
        add("Batería", "${m.optInt("batt")}% · ${"%.1f".format(m.optDouble("temp"))} °C")
        add("Nivel de rendimiento", "Tier ${dev.tier}")
        return a
    }

    fun phone(ctx: Context): JSONObject {
        val cr = ctx.contentResolver
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxV = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val o = JSONObject()
        o.put("bright", Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128))
        o.put("brightAuto", Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1)
        o.put("timeout", Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 60000))
        o.put("font", Settings.System.getFloat(cr, Settings.System.FONT_SCALE, 1f).toDouble())
        o.put("rotate", Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1) == 1)
        o.put("haptic", Settings.System.getInt(cr, "haptic_feedback_enabled", 1) == 1)
        o.put("vol", am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / maxV)
        o.put("dpi", ctx.resources.displayMetrics.densityDpi)
        o.put("night", (ctx.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager).nightMode)
        o.put("dns", Settings.Global.getString(cr, "private_dns_mode") ?: "off")
        return o
    }

    fun setVolume(ctx: Context, pct: Int) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxV = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, (pct.coerceIn(0, 100) * maxV / 100), 0)
    }
}
