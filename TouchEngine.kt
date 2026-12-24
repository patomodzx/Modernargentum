package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Controla el motor táctil nativo (libargtouch.so): multiplicador de sensibilidad X/Y de x0.1 a x100.

import android.content.Context
import android.view.WindowManager
import org.json.JSONObject
import java.io.File

object TouchEngine {
    private const val DIR = "/data/local/tmp"
    private const val BIN = "$DIR/argtouch"
    private const val CONF = "$DIR/argtouch.conf"
    private const val HB = "$DIR/argtouch.hb"
    private const val ST = "$DIR/argtouch.status"
    const val DEFAULT = """{"mx":3.0,"my":3.0,"link":true,"zone":"right","zx0":0.5,"zx1":1.0,"zy0":0.0,"zy1":1.0,"auto":true}"""

    @Volatile var running = false
    @Volatile var status = "Detenido"
    @Volatile var startedByAuto = false
    private var hb: Thread? = null

    fun config(ctx: Context): JSONObject = try { JSONObject(ctx.getSharedPreferences("argentum_state", Context.MODE_PRIVATE).getString("touch_cfg", DEFAULT)!!) } catch (_: Exception) { JSONObject(DEFAULT) }
    fun save(ctx: Context, c: JSONObject) { ctx.getSharedPreferences("argentum_state", Context.MODE_PRIVATE).edit().putString("touch_cfg", c.toString()).apply() }
    fun libFile(ctx: Context) = File(ctx.applicationInfo.nativeLibraryDir, "libargtouch.so")
    fun available(ctx: Context) = libFile(ctx).exists()

    @Suppress("DEPRECATION")
    private fun rotation(ctx: Context): Int = try { (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation } catch (_: Exception) { 0 }

    private var lastMx: Double? = null
    private var lastMy: Double? = null
    private var lastOn = true
    private var lastRot = -1

    /** Texto del archivo de configuración. `over` = multiplicadores propios de un juego (o null). */
    fun confText(ctx: Context, base: JSONObject, mx: Double?, my: Double?, enabled: Boolean = true): String {
        val zone = base.optString("zone", "right")
        val (a, b, c, d) = when (zone) {
            "left" -> listOf(0.0, 0.5, 0.0, 1.0)
            "all" -> listOf(0.0, 1.0, 0.0, 1.0)
            "custom" -> listOf(base.optDouble("zx0", 0.5), base.optDouble("zx1", 1.0), base.optDouble("zy0", 0.0), base.optDouble("zy1", 1.0))
            else -> listOf(0.5, 1.0, 0.0, 1.0)
        }
        val x = (mx ?: base.optDouble("mx", 3.0)).coerceIn(0.5, 8.0)
        val y = (my ?: if (base.optBoolean("link", true)) x else base.optDouble("my", 3.0)).coerceIn(0.5, 8.0)
        lastMx = mx; lastMy = my; lastOn = enabled
        val rot = rotation(ctx); lastRot = rot
        val on = enabled && (rot == 1 || rot == 3)   // solo en horizontal: fuera del juego no toca nada
        return "enabled=${if (on) 1 else 0}\nmx=$x\nmy=$y\nrot=$rot\nzx0=$a\nzx1=$b\nzy0=$c\nzy1=$d\n"
    }

    private fun write(ctx: Context, text: String): Cmd = Engine.exec("printf '${text.replace("\n", "\\n")}' > $CONF && chmod 666 $CONF")

    /** Bloqueante: llamar desde un hilo (Engine.io). */
    fun start(ctx: Context, mx: Double? = null, my: Double? = null, auto: Boolean = false): Cmd {
        if (Engine.mode() == Mode.NONE) return Cmd(false, "necesita el motor conectado (Shizuku o depuración inalámbrica)")
        if (!available(ctx)) return Cmd(false, "este dispositivo no tiene el motor táctil (arquitectura no soportada)")
        if (running) { retune(ctx, mx, my); return Cmd(true, "ya estaba activo") }
        val cfg = config(ctx)
        var r = Engine.exec("cp '${libFile(ctx).absolutePath}' $BIN && chmod 755 $BIN")
        if (!r.ok) return Cmd(false, "no pude copiar el motor: ${r.out.take(80)}")
        r = write(ctx, confText(ctx, cfg, mx, my)); if (!r.ok) return Cmd(false, "no pude escribir la configuración: ${r.out.take(80)}")
        Engine.exec("rm -f $CONF.stop $ST; touch $HB; chmod 666 $HB")
        Engine.exec("setsid nohup $BIN $CONF $HB $ST >$DIR/argtouch.log 2>&1 &")
        var st = ""
        for (i in 0 until 14) {
            Thread.sleep(250)
            st = Engine.exec("cat $ST 2>/dev/null").out
            if (st.startsWith("running") || st.startsWith("error")) break
        }
        return if (st.startsWith("running")) {
            running = true; startedByAuto = auto; status = "Activo"; beat(ctx); Cmd(true, st)
        } else { status = if (st.isBlank()) "No respondió" else st; Cmd(false, if (st.isBlank()) "el motor no respondió (mira $DIR/argtouch.log)" else st.removePrefix("error:").trim()) }
    }

    fun retune(ctx: Context, mx: Double? = null, my: Double? = null, enabled: Boolean = true) {
        if (!running) return
        write(ctx, confText(ctx, config(ctx), mx, my, enabled))
    }

    fun stop(ctx: Context) {
        Engine.exec("touch $CONF.stop")
        running = false; startedByAuto = false; status = "Detenido"
        hb?.interrupt(); hb = null
    }

    private fun beat(ctx: Context) {
        hb?.interrupt()
        hb = Thread {
            try {
                var n = 0
                while (running) {
                    if (n++ % 4 == 0) Engine.exec("touch $HB")
                    if (rotation(ctx) != lastRot) write(ctx, confText(ctx, config(ctx), lastMx, lastMy, lastOn))
                    Thread.sleep(700)
                }
            } catch (_: InterruptedException) { }
        }.also { it.isDaemon = true; it.start() }
    }

    /** ¿Sigue vivo el proceso? (por si lo cerró el sistema) */
    fun refresh(): Boolean {
        if (!running) return false
        if (Engine.mode() == Mode.NONE) return true
        val st = Engine.exec("cat $ST 2>/dev/null").out
        if (!st.startsWith("running")) { running = false; status = "Detenido" }
        return running
    }
}
