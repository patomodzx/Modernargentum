package com.argentum.tuner

// ARGENTUM · PatoModzX / Team ModzX. Serializes settings for the existing local driver.
// All blocking calls run on Engine.io or on the heartbeat, never the main looper.
import android.content.Context
import android.os.SystemClock
import org.json.JSONObject
import java.io.File

object TouchEngine {
    private val dir = "/data/local/tmp/argentum-${android.os.Process.myUid()}"
    private val bin = "$dir/argtouch"
    private val conf = "$dir/touch.conf"
    private val hb = "$dir/touch.hb"
    private val st = "$dir/touch.status"
    const val DEFAULT = """{"mx":3.0,"my":3.0,"link":true,"zone":"right","zx0":0.5,"zx1":1.0,"zy0":0.0,"zy1":1.0,"auto":true}"""
    @Volatile var running = false; private set
    @Volatile var status = "Detenido"; private set
    @Volatile var lastMs = -1L; private set
    @Volatile var startedByAuto = false; private set
    @Volatile var controlsVisible = false
    @Volatile var activePackage = ""; private set
    private var beatThread: Thread? = null
    private var overrides: Pair<Double?, Double?> = null to null
    private var paused = false
    private var revision = 0L
    private var acknowledged = ""

    fun config(ctx: Context): JSONObject = runCatching {
        TouchParams.legacy(JSONObject(ctx.getSharedPreferences("argentum_state", Context.MODE_PRIVATE).getString("touch_cfg", DEFAULT)!!))
    }.getOrElse { JSONObject(DEFAULT) }
    fun save(ctx: Context, c: JSONObject) {
        ctx.getSharedPreferences("argentum_state", Context.MODE_PRIVATE).edit()
            .putString("touch_cfg", TouchParams.legacy(c).toString()).apply()
    }
    private fun libFile(ctx: Context) = File(ctx.applicationInfo.nativeLibraryDir, "libargtouch.so")
    fun available(ctx: Context) = libFile(ctx).exists()
    private fun stopMessage(reason: String): Cmd {
        running = false; startedByAuto = false; activePackage = ""; acknowledged = ""
        val thread = beatThread; beatThread = null
        if (thread != Thread.currentThread()) thread?.interrupt()
        status = reason
        return Cmd(false, reason)
    }
    private fun fail(reason: String): Cmd {
        if (Engine.mode() != Mode.NONE) Engine.exec("touch $conf.stop", 1800)
        return stopMessage("Error: ${reason.removePrefix("error: ").take(165)}")
    }
    private fun params(ctx: Context): Pair<String,String> {
        val profile = LabProfiles.profile(ctx, activePackage)
        val chosen = profile ?: config(ctx)
        val display = screen(ctx)
        val cooling = chosen.optBoolean("thermal", true) && ThermalGuard.cooling(ctx)
        val belongs = !startedByAuto || (activePackage.isNotEmpty() && AutoService.current == activePackage && AutoService.running)
        val reason = when {
            !belongs || paused || !chosen.optBoolean("enabled", true) -> "En pausa"
            cooling -> "Pausa térmica"
            !display.horizontal -> "En espera · solo horizontal"
            GameSpaceService.panelVisible -> "En pausa · panel abierto"
            controlsVisible -> "En pausa · estás en ARGENTUM"
            else -> "Aplicado"
        }
        val (x,y) = if (profile != null) null to null else overrides
        return TouchParams.encode(chosen, display, reason == "Aplicado", x, y) to reason
    }

    private fun update(ctx: Context, starting: Boolean): Cmd {
        val (text,label) = params(ctx)
        if (!starting && text == acknowledged) {
            status = "$label · $lastMs ms"
            return Cmd(true, status)
        }
        val begin = SystemClock.elapsedRealtime()
        revision = maxOf(begin, revision + 1)
        // Numeric fields and fixed keys only. A partially written profile is never read.
        check(text.all { it.isLetterOrDigit() || it in "=-+.\n" })
        val payload = text.replace("\n", "\\n") + "revision=$revision\\n"
        val write = Engine.exec("umask 077; printf '$payload' > $conf.next && mv $conf.next $conf", 2600)
        if (!write.ok) return fail("No se escribió el perfil: ${write.out}")
        if (starting) {
            val start = Engine.exec("umask 077; setsid nohup $bin $conf $hb $st </dev/null >$dir/touch.log 2>&1 &", 2800)
            if (!start.ok) return fail(start.out.ifBlank { "No arrancó el controlador" })
        }
        val expected = "running rev=$revision enabled=${if (label == "Aplicado") 1 else 0} "
        val deadline = SystemClock.elapsedRealtime() + if (starting) 3700L else 1600L
        do {
            Thread.sleep(if (starting) 180 else 100)
            val read = Engine.exec("cat $st 2>/dev/null", 1600)
            val value = read.out.trim()
            if (read.ok && value.startsWith(expected)) {
                acknowledged = text; lastMs = SystemClock.elapsedRealtime() - begin
                status = "$label · $lastMs ms"
                return Cmd(true, status)
            }
            if (value.startsWith("error:") || value.contains("stream closed", true)) return fail(value)
        } while (SystemClock.elapsedRealtime() < deadline)
        return fail("El controlador no confirmó la configuración. Revisa la conexión y los permisos.")
    }

    @Synchronized fun start(ctx: Context, mx: Double? = null, my: Double? = null, auto: Boolean = false, pkg: String = ""): Cmd {
        if (Engine.mode() == Mode.NONE) return stopMessage("Conecta Shizuku o la depuración inalámbrica")
        if (!available(ctx)) return stopMessage("Controlador no disponible para esta arquitectura")
        if (auto && (!LabProfiles.validPackage(pkg) || pkg != AutoService.current)) return Cmd(false, "El juego ya no está activo")
        val starting = !running
        if (starting) {
            val path = libFile(ctx).absolutePath
            if ('\'' in path) return stopMessage("Ruta no compatible")
            val setup = Engine.exec("umask 077; mkdir -p $dir && chmod 700 $dir && cp '$path' $bin && chmod 700 $bin && rm -f $conf.stop $st && touch $hb")
            if (!setup.ok) return stopMessage("Error al preparar el motor: ${setup.out.take(115)}")
        }
        activePackage = pkg; overrides = mx to my; startedByAuto = auto; paused = false
        return try {
            val result = update(ctx, starting)
            if (result.ok && starting) { running = true; beat(ctx.applicationContext) }
            result
        } catch (_: Exception) { fail("No se pudo confirmar el arranque") }
    }
    @Synchronized fun retune(ctx: Context, enabled: Boolean? = null): Cmd {
        if (!running) return Cmd(false, status)
        if (enabled != null) paused = !enabled
        return try { update(ctx, false) } catch (_: Exception) { fail("No se pudo actualizar el perfil") }
    }
    @Synchronized fun stop(@Suppress("UNUSED_PARAMETER") ctx: Context) {
        if (!running) return
        val stop = Engine.exec("touch $conf.stop", 2000)
        if (stop.ok) {
            for (n in 1..5) {
                Thread.sleep(120)
                if (Engine.exec("cat $st", 1400).out.trim() == "stopped") { stopMessage("Detenido"); return }
            }
        }
        stopMessage("Sin confirmación de parada · vence la protección de 12 s")
    }
    private fun beat(ctx: Context) {
        beatThread = Thread({
            var n = 0
            try {
                while (running && beatThread === Thread.currentThread()) {
                    Thread.sleep(720)
                    synchronized(this) {
                        if (running && beatThread === Thread.currentThread()) {
                            if (n++ % 4 == 0) {
                                val read = Engine.exec("touch $hb && cat $st", 2300)
                                if (!read.ok || !read.out.trim().startsWith("running rev=$revision ")) {
                                    fail(read.out.ifBlank { "Se perdió el contacto con el controlador" })
                                }
                            }
                            if (running) {
                                if (startedByAuto && (!AutoService.running || activePackage != AutoService.current)) stop(ctx)
                                else retune(ctx)
                            }
                        }
                    }
                }
            } catch (_: InterruptedException) { /* stopped */ }
            catch (_: Throwable) { synchronized(this) { if (beatThread === Thread.currentThread()) fail("Se interrumpió el controlador") } }
        }, "argentum-touch").also { it.isDaemon = true }
        beatThread?.start()
    }
}
