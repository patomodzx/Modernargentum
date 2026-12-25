package com.argentum.tuner

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Point
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.WindowManager
import org.json.JSONObject
import kotlin.math.roundToInt

object ThermalGuard {
    @Volatile private var until = 0L
    @Volatile private var checkedAt = -10000L
    val remaining: Int get() = ((until - SystemClock.elapsedRealtime() + 999).coerceAtLeast(0L) / 1000).toInt()
    @Synchronized fun cooling(ctx: Context): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - checkedAt >= 3000) {
            checkedAt = now
            val severe = Build.VERSION.SDK_INT >= 29 && runCatching {
                (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE
            }.getOrDefault(false)
            val battery = runCatching {
                ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            }.getOrDefault(-1)
            if (severe || battery >= 420 || (until > now && battery >= 400)) until = now + 60000
        }
        return now < until
    }
}

data class DisplayState(val rotation: Int, val horizontal: Boolean, val hz: Int)
@Suppress("DEPRECATION")
fun screen(ctx: Context): DisplayState {
    val d = (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay
    val size = Point(); d.getRealSize(size)
    return DisplayState(d.rotation, size.x > size.y, d.refreshRate.roundToInt())
}

/** Only numbers from validated fields enter the motor file; never names, keys or chat messages. */
object TouchParams {
    fun axis(v: Double) = if (v.isFinite()) v.coerceIn(.5, 8.0) else 1.0
    private fun coord(c: JSONObject, key: String, def: Double) = c.optDouble(key, def).let { if (it.isFinite()) it.coerceIn(0.0,1.0) else def }
    fun legacy(c: JSONObject): JSONObject {
        val linked = c.optBoolean("link", true); val x = axis(c.optDouble("mx", 3.0))
        val zone = c.optString("zone").takeIf { it in listOf("custom", "left", "right", "all") } ?: "right"
        val a = coord(c, "zx0", .5).coerceAtMost(.9); val b = coord(c, "zy0", .0).coerceAtMost(.9)
        return JSONObject().put("link", linked).put("zone", zone).put("auto", c.optBoolean("auto",true))
            .put("mx", x).put("my", if (linked) x else axis(c.optDouble("my", 3.0)))
            .put("zx0",a).put("zx1",coord(c,"zx1",1.0).coerceAtLeast(a+.1))
            .put("zy0",b).put("zy1",coord(c,"zy1",1.0).coerceAtLeast(b+.1))
    }
    fun encode(c: JSONObject, display: DisplayState, enabled: Boolean, mx: Double?, my: Double?): String {
        val (a,b,u,v) = when (c.optString("zone")) {
            "left", "Izquierda" -> listOf(.0,.5,.0,1.0)
            "all", "Toda la pantalla" -> listOf(.0,1.0,.0,1.0)
            "custom", "Personalizada" -> listOf(coord(c,"zx0",.5),coord(c,"zx1",1.0),coord(c,"zy0",.0),coord(c,"zy1",1.0))
            else -> listOf(.5,1.0,.0,1.0)
        }
        val focus = c.optBoolean("focus")
        val anchor = LabProfiles.anchor.indexOf(c.optString("anchor")).coerceAtLeast(0)
        val fx = if (focus && anchor == 3) coord(c,"fx",.5).coerceIn(.12,.88) else .5
        val fy = if (focus) listOf(.25,.37,.5,coord(c,"fy",.5).coerceIn(.12,.88))[anchor] else .5
        val w = if (focus) listOf(1.0,.3,.55,.8)[LabProfiles.widths.indexOf(c.optString("width")).coerceAtLeast(0)] / 2 else .5
        val h = if (focus) .12 + .38 * c.optInt("spread",50).coerceIn(0,100)/100 else .5
        val rate = if (c.optBoolean("adaptive")) when {
            display.hz < 75 -> 240; display.hz < 105 -> 360; display.hz < 132 -> 480; else -> 720
        } else c.optInt("rate", 240)
        val x = axis(mx ?: c.optDouble("mx",1.0))
        val y = axis(my ?: if (c.optBoolean("linked",c.optBoolean("link"))) x else c.optDouble("my",1.0))
        val on = enabled && c.optBoolean("enabled",true) && display.horizontal
        return buildString {
            appendLine("enabled=${if (on) 1 else 0}")
            appendLine("mx=$x"); appendLine("my=$y"); appendLine("rot=${display.rotation}")
            appendLine("zx0=${a + (fx-w).coerceAtLeast(.0)*(b-a)}"); appendLine("zx1=${a + (fx+w).coerceAtMost(1.0)*(b-a)}")
            appendLine("zy0=${u + (fy-h).coerceAtLeast(.0)*(v-u)}"); appendLine("zy1=${u + (fy+h).coerceAtMost(1.0)*(v-u)}")
            appendLine("focus=${if (focus) 1 else 0}"); appendLine("fx=${a+fx*(b-a)}"); appendLine("fy=${u+fy*(v-u)}")
            appendLine("lift=${c.optInt("lift").coerceIn(0,100)}"); appendLine("corner=${c.optInt("corner").coerceIn(0,100)}")
            appendLine("curve=${LabProfiles.curves.indexOf(c.optString("curve")).coerceAtLeast(0)}")
            appendLine("gesture=${LabProfiles.gestures.indexOf(c.optString("gesture")).coerceAtLeast(0)}")
            appendLine("smooth=${listOf(.0,3.6,1.8,1.0,2.6)[LabProfiles.filters.indexOf(c.optString("filter")).coerceAtLeast(0)]}")
            appendLine("rate=${rate.takeIf { it in listOf(240,360,480,720) } ?: 240}")
        }
    }
}
