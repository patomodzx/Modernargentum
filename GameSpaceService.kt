package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Game Space: pestaña lateral que se despliega en un panel (inspirado en las barras de juego de los móviles gamer).

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

fun Service.startFg(id: Int, channelId: String, channelName: String, title: String, text: String) {
    if (Build.VERSION.SDK_INT >= 26) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_LOW))
    }
    @Suppress("DEPRECATION")
    val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId) else Notification.Builder(this)
    val n = b.setSmallIcon(R.drawable.ic_bolt).setContentTitle(title).setContentText(text).setOngoing(true).build()
    if (Build.VERSION.SDK_INT >= 34) startForeground(id, n, 0x40000000) else startForeground(id, n)
}

fun overlayType(): Int =
    if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

class GameSpaceService : Service() {
    companion object { @Volatile var running = false }

    private lateinit var wm: WindowManager
    private val main = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("argentum_state", MODE_PRIVATE) }

    private var handle: View? = null
    private lateinit var hp: WindowManager.LayoutParams
    private var panel: View? = null
    private lateinit var pp: WindowManager.LayoutParams
    private var open = false
    private val right get() = prefs.getInt("gs_side", 1) == 1
    private val startMs = SystemClock.elapsedRealtime()

    // vivo
    private var fpsNow = 0; private var frames = 0; private var lastFpsMs = 0L
    private val choreo = object : Choreographer.FrameCallback {
        override fun doFrame(t: Long) { if (!open) return; frames++; Choreographer.getInstance().postFrameCallback(this) }
    }
    private lateinit var tPing: TextView; private lateinit var tFps: TextView; private lateinit var tTemp: TextView; private lateinit var tRam: TextView; private lateinit var tBat: TextView; private lateinit var tTime: TextView
    private val perfSeg = ArrayList<TextView>()
    private val tileLabels = HashMap<String, TextView>()
    private val tileBoxes = HashMap<String, View>()

    // estados de mosaicos
    private var timerLeft = 0; private var timerIdx = 0; private val timerSteps = intArrayOf(0, 30, 45, 60, 90)
    private var hzList: List<Int> = emptyList(); private var hzIdx = 0
    private val resSteps = intArrayOf(100, 90, 80, 70, 60); private var resIdx = 0
    private var restReminded = false
    private val multSteps = doubleArrayOf(1.0, 1.5, 2.0, 3.0, 6.0, 10.0, 25.0, 50.0, 100.0); private var multIdx = 3
    private val satSteps = intArrayOf(100, 130, 160, 190); private var satIdx = 0
    private var audioIdx = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        Engine.init(this)
        startFg(4121, "argentum_gamespace", "ARGENTUM Game Space", "ARGENTUM · Game Space", "Desliza desde el borde para abrir el panel")
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        hzList = try {
            @Suppress("DEPRECATION") wm.defaultDisplay.supportedModes.map { it.refreshRate.toInt() }.distinct().sorted()
        } catch (_: Exception) { listOf(60) }
        hzIdx = (hzList.size - 1).coerceAtLeast(0)
        buildHandle()
        main.postDelayed(tick, 1000)
    }

    // ── pestaña lateral ────────────────────────────────────────────
    // ── estilo gamer ───────────────────────────────────────────────
    private val NEON = Color.parseColor("#FF2A45")
    private fun soft(a: Int) = Color.argb(a, 255, 42, 69)
    private fun cut(c: Int, stroke: Int, top: Int = Color.argb(240, 34, 30, 38), bottom: Int = Color.argb(240, 16, 15, 20)) =
        CutDrawable(dp(c).toFloat(), top, bottom, stroke, dp(1).toFloat())
    private fun neonTile(on: Boolean) = android.graphics.drawable.RippleDrawable(
        ColorStateList.valueOf(soft(110)),
        if (on) cut(14, NEON, Color.argb(255, 120, 12, 32), Color.argb(255, 50, 6, 16)) else cut(14, soft(60)), null)

    private var watching = false
    private val watch = object : Runnable {
        override fun run() {
            if (!watching || !running) return
            val bat = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if ((bat?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) >= 420) { applyPerf(0); toast("Hugo: mucho calor, bajo a Equilibrio") ; watching = false; return }
            main.postDelayed(this, 10000)
        }
    }

    private fun localize(v: View) {
        val lang = java.util.Locale.getDefault().language
        if (lang == "es") return
        if (v is TextView) WORDS[v.text.toString()]?.let { v.text = if (lang == "pt") it.second else it.first }
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) localize(v.getChildAt(i))
    }

    private fun hugo() {
        val bat = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp = (bat?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10
        val mode = if (temp >= 42) 0 else if (temp >= 38) 1 else 2
        applyPerf(mode); cleanRam(); watching = true; main.removeCallbacks(watch); main.postDelayed(watch, 10000)
        toast("Hugo: $temp° → " + listOf("Equilibrio (enfriando)", "Rendimiento", "Extremo")[mode])
    }

    private fun buildHandle() {
        val v = View(this).apply {
            background = shape(Color.argb(210, Color.red(NEON), Color.green(NEON), Color.blue(NEON)), 6f)
            alpha = 0.85f
        }
        hp = WindowManager.LayoutParams(dp(9), dp(86), overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or (if (right) Gravity.END else Gravity.START); x = 0; y = prefs.getInt("gs_y", dp(140))
        }
        var sy = 0; var ry = 0f; var rx = 0f; var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sy = hp.y; ry = e.rawY; rx = e.rawX; moved = false; v.animate().alpha(1f).scaleX(1.5f).setDuration(120).start() }
                MotionEvent.ACTION_MOVE -> {
                    val dx = if (right) rx - e.rawX else e.rawX - rx
                    if (dx > dp(26)) { openPanel(); return@setOnTouchListener true }
                    if (Math.abs(e.rawY - ry) > dp(8)) { moved = true; hp.y = (sy + (e.rawY - ry)).toInt().coerceAtLeast(0); try { wm.updateViewLayout(v, hp) } catch (_: Exception) { } }
                }
                MotionEvent.ACTION_UP -> {
                    v.animate().alpha(0.85f).scaleX(1f).setDuration(120).start()
                    if (moved) prefs.edit().putInt("gs_y", hp.y).apply() else openPanel()
                }
            }
            true
        }
        handle = v
        try { wm.addView(v, hp) } catch (_: Exception) { stopSelf() }
    }

    // ── panel ──────────────────────────────────────────────────────
    private fun chipStat(label: String): Pair<LinearLayout, TextView> {
        val box = vbox().apply { background = HexDrawable(dp(1).toFloat()); setPadding(dp(8), dp(7), dp(8), dp(7)); gravity = Gravity.CENTER_HORIZONTAL }
        val v = text("--", 15f, Pal.text, 2)
        box.addView(v); box.addView(text(label, 10f, Pal.text3))
        return box to v
    }

    private fun tile(key: String, iconRes: Int, label: String, on: Boolean = false, onClick: () -> Unit): View {
        val box = vbox().apply {
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(10), dp(4), dp(8))
            background = neonTile(on)
            isClickable = true
            setOnClickListener { onClick() }
        }
        box.addView(icon(iconRes, 24, if (on) NEON else Pal.text))
        val l = text(label, 10.5f, if (on) NEON else Pal.text2, 1).apply { gravity = Gravity.CENTER; setPadding(0, dp(5), 0, 0); maxLines = 1 }
        box.addView(l)
        tileLabels[key] = l; tileBoxes[key] = box
        return box
    }

    private fun setTileOn(key: String, on: Boolean, label: String? = null) {
        val box = tileBoxes[key] ?: return; val l = tileLabels[key] ?: return
        box.background = neonTile(on)
        l.setTextColor(if (on) NEON else Pal.text2)
        (box as LinearLayout).getChildAt(0).let { (it as android.widget.ImageView).setColorFilter(if (on) NEON else Pal.text) }
        if (label != null) l.text = label
    }

    private fun slider(iconRes: Int, max: Int, start: Int, onChange: (Int, Boolean) -> Unit): View {
        val row = hbox().apply { setPadding(0, dp(4), 0, dp(4)) }
        row.addView(icon(iconRes, 20, Pal.text2).apply { layoutParams = lp(dp(20), dp(20), r = dp(10)) })
        val sb = SeekBar(this).apply {
            this.max = max; progress = start
            progressTintList = ColorStateList.valueOf(NEON); thumbTintList = ColorStateList.valueOf(NEON)
            progressBackgroundTintList = ColorStateList.valueOf(Pal.outline)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { if (user) onChange(p, false) }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { onChange(s?.progress ?: 0, true) }
            })
        }
        row.addView(sb, lp(0, WRAP, 1f))
        return row
    }

    private fun buildPanel(): View {
        perfSeg.clear(); tileLabels.clear(); tileBoxes.clear()
        val root = vbox().apply { background = MagicDrawable(dp(1).toFloat()); setPadding(dp(16), dp(14), dp(16), dp(14)) }

        // cabecera
        val head = hbox().apply { layoutParams = lp(b = dp(10)) }
        head.addView(icon(R.drawable.ic_bolt, 20, NEON).apply { layoutParams = lp(dp(20), dp(20), r = dp(8)) })
        val ht = vbox(); ht.addView(text("⟨ TURBO CORE ⟩", 14f, Pal.text, 2))
        tTime = text("Jugando 00:00", 11f, Pal.text3); ht.addView(tTime)
        head.addView(ht, lp(0, WRAP, 1f))
        head.addView(text("⇄", 17f, Pal.text, 2).apply {
            gravity = Gravity.CENTER; background = rippled(Pal.surface2, 18f); layoutParams = lp(dp(36), dp(36), r = dp(8)); isClickable = true
            setOnClickListener {
                prefs.edit().putInt("gs_side", if (this@GameSpaceService.right) 0 else 1).apply()
                val g = if (this@GameSpaceService.right) Gravity.END else Gravity.START
                pp.gravity = Gravity.CENTER_VERTICAL or g; hp.gravity = Gravity.TOP or g
                try { panel?.let { wm.updateViewLayout(it, pp) }; handle?.let { wm.updateViewLayout(it, hp) } } catch (_: Exception) { }
            }
        })
        head.addView(FrameLayout(this).apply {
            background = rippled(Pal.surface2, 18f); layoutParams = lp(dp(36), dp(36)); isClickable = true
            setOnClickListener { closePanel() }
            addView(icon(R.drawable.ic_close, 18, Pal.text2).apply { layoutParams = FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER) })
        })
        root.addView(head)

        // monitor
        val stats = hbox(false).apply { layoutParams = lp(b = dp(10)) }
        val a = chipStat("FPS"); val b = chipStat("TEMP"); val c = chipStat("RAM"); val d = chipStat("BATERÍA"); val pg = chipStat("PING")
        tFps = a.second; tTemp = b.second; tRam = c.second; tBat = d.second; tPing = pg.second
        listOf(a, b, pg, c, d).forEachIndexed { i, p -> stats.addView(p.first, lp(0, WRAP, 1f, r = if (i < 4) dp(5) else 0)) }
        root.addView(stats)

        root.addView(text("⚡ HUGO: OPTIMIZAR PARTIDA\nLimpia RAM y elige perfil según el calor", 12f, Color.WHITE, 2).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(11), 0, dp(11)); isClickable = true
            background = cut(12, NEON, Color.argb(255, 190, 16, 44), Color.argb(255, 90, 6, 22))
            layoutParams = lp(b = dp(10)); setOnClickListener { hugo() }
        })

        // rendimiento
        root.addView(text("Rendimiento", 11.5f, Pal.text3, 1).apply { setPadding(dp(4), 0, 0, dp(5)) })
        val seg = hbox().apply { background = shape(Pal.surface2, 24f); setPadding(dp(4), dp(4), dp(4), dp(4)); layoutParams = lp(b = dp(10)) }
        listOf("Equilibrio", "Rendimiento", "Extremo").forEachIndexed { i, name ->
            val t = text(name, 12.5f, Pal.text2, 1).apply {
                gravity = Gravity.CENTER; isClickable = true; setPadding(0, dp(9), 0, dp(9))
                setOnClickListener { applyPerf(i) }
            }
            perfSeg += t; seg.addView(t, lp(0, WRAP, 1f))
        }
        root.addView(seg)
        refreshPerf()

        // mosaicos 4×2
        val grid = vbox(); var row: LinearLayout? = null
        val tiles = listOf(
            tile("ram", R.drawable.ic_trash, "Limpiar") { cleanRam() },
            tile("shot", R.drawable.ic_camera, "Captura") { screenshot() },
            tile("cross", R.drawable.ic_cross, "Mira", CrosshairService.running) { toggleSvc("cross") },
            tile("dnd", R.drawable.ic_dnd, "No molestar", isDnd()) { toggleDnd() },
            tile("hz", R.drawable.ic_hz, "${hzList.getOrNull(hzIdx) ?: 60} Hz") { cycleHz() },
            tile("res", R.drawable.ic_screen, "Resolución") { cycleRes() },
            tile("timer", R.drawable.ic_timer, "Cronómetro") { cycleTimer() },
            tile("fps", R.drawable.ic_speed, "FPS", FpsOverlayService.running) { toggleSvc("fps") },
            tile("touch", R.drawable.ic_game, "Táctil", TouchEngine.running) { toggleTouch() },
            tile("mult", R.drawable.ic_tune, "Sens ×${fmtMult(multSteps[multIdx])}") { cycleMult() },
            tile("sat", R.drawable.ic_brightness, "Color") { cycleSat() },
            tile("audio", R.drawable.ic_volume, "Sonido") { cycleAudio() },
        )
        multIdx = multSteps.indexOfFirst { it >= TouchEngine.config(this).optDouble("mx", 3.0) - 0.01 }.let { if (it < 0) multSteps.size - 1 else it }
        tiles.forEachIndexed { i, v ->
            if (i % 4 == 0) { row = hbox(false).apply { layoutParams = lp(b = dp(8)) }; grid.addView(row) }
            row!!.addView(v, lp(0, WRAP, 1f, r = if (i % 4 < 3) dp(8) else 0))
        }
        root.addView(grid)

        // brillo y volumen
        val cr = contentResolver
        val br = try { Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128) } catch (_: Exception) { 128 }
        root.addView(slider(R.drawable.ic_brightness, 255, br) { v, done ->
            if (done) Engine.io.execute { Engine.exec("settings put system screen_brightness_mode 0"); Engine.exec("settings put system screen_brightness ${v.coerceAtLeast(1)}") }
        })
        val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
        root.addView(slider(R.drawable.ic_volume, 100, am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) * 100 / am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)) { v, _ -> PhoneTools.setVolume(this, v) })

        val sc = MaxHeightScroll(this, resources.displayMetrics.heightPixels - dp(24)).apply { isVerticalScrollBarEnabled = false; addView(root) }
        return sc
    }

    private fun openPanel() {
        if (open) return
        open = true
        handle?.visibility = View.INVISIBLE
        val v: View = android.widget.ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(buildPanel().also { localize(it) }) }; panel = v
        pp = WindowManager.LayoutParams(dp(330), WindowManager.LayoutParams.WRAP_CONTENT, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.CENTER_VERTICAL or (if (right) Gravity.END else Gravity.START); x = dp(10)
        }
        v.setOnTouchListener { _, e -> if (e.action == MotionEvent.ACTION_OUTSIDE) { closePanel(); true } else false }
        v.translationX = (if (right) 1 else -1) * dp(360).toFloat(); v.alpha = 0f
        try { wm.addView(v, pp) } catch (_: Exception) { open = false; handle?.visibility = View.VISIBLE; return }
        v.animate().translationX(0f).alpha(1f).setDuration(320).setInterpolator(OvershootInterpolator(0.9f)).start()
        tileBoxes.values.forEachIndexed { i, t ->
            t.alpha = 0f; t.scaleX = 0.6f; t.scaleY = 0.6f
            t.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(120L + i * 28L).setDuration(220).start()
        }
        Ping.acquire(); frames = 0; lastFpsMs = SystemClock.elapsedRealtime()
        Choreographer.getInstance().postFrameCallback(choreo)
        updateStats()
    }

    private fun closePanel() {
        if (!open) return
        open = false
        Ping.release()
        val v = panel ?: return
        v.animate().translationX((if (right) 1 else -1) * dp(360).toFloat()).alpha(0f).setDuration(220).withEndAction {
            try { wm.removeView(v) } catch (_: Exception) { }
            panel = null; handle?.visibility = View.VISIBLE
        }.start()
    }

    // ── bucle de 1 s ───────────────────────────────────────────────
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            if (open) updateStats()
            if (timerLeft > 0) {
                timerLeft--
                if (open) tileLabels["timer"]?.text = fmt(timerLeft)
                if (timerLeft == 0) { buzz(); Toast.makeText(applicationContext, "⏱ ¡Cronómetro listo!", Toast.LENGTH_SHORT).show(); if (open) setTileOn("timer", false, "Cronómetro"); timerIdx = 0 }
            }
            val mins = (SystemClock.elapsedRealtime() - startMs) / 60000
            if (!restReminded && mins >= 45) { restReminded = true; Toast.makeText(applicationContext, "Llevas 45 min jugando · descansa 2 minutos 👀", Toast.LENGTH_LONG).show() }
            main.postDelayed(this, 1000)
        }
    }

    private fun fmt(s: Int) = String.format("%d:%02d", s / 60, s % 60)

    private fun updateStats() {
        val now = SystemClock.elapsedRealtime()
        val dt = (now - lastFpsMs).coerceAtLeast(1)
        fpsNow = (frames * 1000L / dt).toInt(); frames = 0; lastFpsMs = now
        val m = PhoneTools.monitor(this)
        val t = if (m.has("cpu")) m.getDouble("cpu") else m.optDouble("temp")
        tFps.text = "$fpsNow"
        tPing.text = if (Ping.ms >= 0) "${Ping.ms}" else "--"; tPing.setTextColor(if (Ping.ms > 120) Pal.bad else if (Ping.ms > 60) Pal.warn else Pal.text)
        tTemp.text = "${t.toInt()}°"; tTemp.setTextColor(if (t >= 42) Pal.bad else if (t >= 38) Pal.warn else Pal.text)
        tRam.text = String.format("%.1fG", m.optLong("ramFreeMb") / 1024.0)
        tBat.text = "${m.optInt("batt")}%"
        val sec = (now - startMs) / 1000
        tTime.text = String.format("Jugando %02d:%02d", sec / 60, sec % 60)
    }

    // ── acciones ───────────────────────────────────────────────────
    private fun toast(s: String) { main.post { Toast.makeText(applicationContext, s, Toast.LENGTH_SHORT).show() } }
    private fun buzz() { try { (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(longArrayOf(0, 120, 80, 120), -1) } catch (_: Exception) { } }

    private fun refreshPerf() {
        val cur = Engine.currentSet()
        val sel = Catalog.profiles.take(3).indexOfFirst { it.ids == cur }
        perfSeg.forEachIndexed { i, t ->
            val on = i == sel
            t.background = if (on) shape(NEON, 20f) else null
            t.setTextColor(if (on) Color.WHITE else Pal.text2)
        }
    }

    private fun applyPerf(i: Int) {
        val p = Catalog.profiles[i]
        toast("Perfil ${p.name}…")
        Engine.io.execute {
            val r = Engine.applyDesired(p.ids, Engine.prefs.getInt("hz", 60))
            toast(if (r.ok) "Perfil ${p.name} aplicado" else if (r.needShell) "Conecta el motor en ARGENTUM" else "Perfil ${p.name}: parcial")
            main.post { refreshPerf() }
        }
    }

    private fun cleanRam() {
        Engine.io.execute {
            val n = Engine.killAll(); if (Engine.mode() != Mode.NONE) Engine.exec("am kill-all")
            toast("RAM liberada ($n apps)")
        }
    }

    private fun screenshot() {
        if (Engine.mode() == Mode.NONE) { toast("La captura necesita el motor conectado"); return }
        closePanel()
        Engine.io.execute {
            val f = "/sdcard/Pictures/ARGENTUM/shot_${System.currentTimeMillis()}.png"
            Thread.sleep(450)
            Engine.exec("mkdir -p /sdcard/Pictures/ARGENTUM")
            val r = Engine.exec("screencap -p $f")
            toast(if (r.ok) "Captura guardada en Imágenes/ARGENTUM" else "No se pudo: ${r.out.take(50)}")
        }
    }

    private fun toggleSvc(which: String) {
        val cls = if (which == "cross") CrosshairService::class.java else FpsOverlayService::class.java
        val on = if (which == "cross") CrosshairService.running else FpsOverlayService.running
        val i = Intent(this, cls)
        try {
            if (on) stopService(i) else { if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i) }
        } catch (_: Exception) { toast("No se pudo cambiar"); return }
        main.postDelayed({ setTileOn(which, if (which == "cross") CrosshairService.running else FpsOverlayService.running) }, 350)
    }

    private fun isDnd() = try { (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE } catch (_: Exception) { false }

    private fun toggleDnd() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) { toast("Concede «No molestar» a ARGENTUM desde la app"); return }
        val on = !isDnd()
        nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_NONE else NotificationManager.INTERRUPTION_FILTER_ALL)
        setTileOn("dnd", on)
    }

    private fun cycleHz() {
        if (hzList.size < 2) { toast("Tu panel solo tiene ${hzList.firstOrNull() ?: 60} Hz"); return }
        hzIdx = (hzIdx + 1) % hzList.size
        val hz = hzList[hzIdx]
        setTileOn("hz", false, "$hz Hz")
        Engine.io.execute {
            val a = Engine.exec("settings put system peak_refresh_rate $hz.0"); Engine.exec("settings put system min_refresh_rate $hz.0")
            toast(if (a.ok) "Panel a $hz Hz" else "No se pudo: ${a.out.take(40)}")
        }
    }

    private fun cycleRes() {
        if (Engine.mode() == Mode.NONE) { toast("La resolución necesita el motor conectado"); return }
        resIdx = (resIdx + 1) % resSteps.size
        val p = resSteps[resIdx]
        setTileOn("res", p < 100, if (p == 100) "Resolución" else "$p%")
        Engine.io.execute { val r = Engine.setResolutionScale(p); toast(if (r.ok) "Resolución $p%" else "No se pudo: ${r.out.take(40)}") }
    }

    private fun fmtMult(v: Double) = if (v == Math.floor(v)) v.toInt().toString() else v.toString()

    private fun toggleTouch() {
        if (Engine.mode() == Mode.NONE) { toast("El multiplicador táctil necesita el motor conectado"); return }
        Engine.io.execute {
            if (TouchEngine.running) { TouchEngine.stop(this); prefs.edit().putBoolean("touch_global", false).apply(); main.post { setTileOn("touch", false) }; toast("Sensibilidad táctil apagada") }
            else { val r = TouchEngine.start(this); if (r.ok) prefs.edit().putBoolean("touch_global", true).apply(); main.post { setTileOn("touch", r.ok) }; toast(if (r.ok) "Sensibilidad táctil activa" else "No se pudo: ${r.out.take(60)}") }
        }
    }

    private fun cycleMult() {
        multIdx = (multIdx + 1) % multSteps.size
        val m = multSteps[multIdx]
        val c = TouchEngine.config(this); c.put("mx", m); if (c.optBoolean("link", true)) c.put("my", m)
        TouchEngine.save(this, c)
        setTileOn("mult", m != 1.0, "Sens ×${fmtMult(m)}")
        if (TouchEngine.running) Engine.io.execute { TouchEngine.retune(this) } else toast("×${fmtMult(m)} guardado · activa «Táctil» para usarlo")
    }

    private fun cycleSat() {
        if (Engine.mode() == Mode.NONE) { toast("El color necesita el motor conectado"); return }
        satIdx = (satIdx + 1) % satSteps.size
        val p = satSteps[satIdx]
        setTileOn("sat", p != 100, if (p == 100) "Color" else "Color $p%")
        Engine.io.execute { val r = Engine.setSaturation(p / 100f); if (!r.ok) toast("Tu teléfono no aceptó el filtro de color") }
    }

    private fun cycleAudio() {
        audioIdx = (audioIdx + 1) % AudioFx.names.size
        setTileOn("audio", audioIdx != 0, if (audioIdx == 0) "Sonido" else AudioFx.names[audioIdx].split(" ").first())
        prefs.edit().putInt("audio_preset", audioIdx).apply()
        Engine.io.execute { toast(AudioFx.names[audioIdx] + " · " + AudioFx.apply(audioIdx, prefs.getInt("audio_gain", 0))) }
    }

    private fun cycleTimer() {
        timerIdx = (timerIdx + 1) % timerSteps.size
        timerLeft = timerSteps[timerIdx]
        setTileOn("timer", timerLeft > 0, if (timerLeft > 0) fmt(timerLeft) else "Cronómetro")
    }

    override fun onDestroy() {
        running = false
        main.removeCallbacksAndMessages(null)
        try { panel?.let { wm.removeView(it) } } catch (_: Exception) { }
        try { handle?.let { wm.removeView(it) } } catch (_: Exception) { }
        panel = null; handle = null
        super.onDestroy()
    }
}

/** Fondo con esquinas cortadas y borde neón. */
class CutDrawable(private val c: Float, private val top: Int, private val bottom: Int, private val line: Int, private val w: Float) : android.graphics.drawable.Drawable() {
    private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas: android.graphics.Canvas) {
        val l = bounds.left + w; val t = bounds.top + w; val r = bounds.right - w; val b = bounds.bottom - w
        val path = android.graphics.Path().apply {
            moveTo(l + c, t); lineTo(r, t); lineTo(r, b - c); lineTo(r - c, b); lineTo(l, b); lineTo(l, t + c); close()
        }
        p.style = android.graphics.Paint.Style.FILL; p.color = Color.WHITE
        p.shader = android.graphics.LinearGradient(0f, t, 0f, b, top, bottom, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawPath(path, p)
        p.shader = null; p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = w; p.color = line
        canvas.drawPath(path, p)
    }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: android.graphics.ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

private val WORDS = mapOf(
    "Táctil" to Pair("Touch", "Toque"),
    "Libera RAM al instante" to Pair("Free RAM instantly", "Libera RAM na hora"),
    "Liberar caché" to Pair("Clear cache", "Limpar cache"),
    "Todas las apps" to Pair("All apps", "Todos os apps"),
    "Limpiar" to Pair("Clean", "Limpar"),
    "Captura" to Pair("Screenshot", "Captura"),
    "Mira" to Pair("Crosshair", "Mira"),
    "No molestar" to Pair("Do not disturb", "Não perturbe"),
    "Resolución" to Pair("Resolution", "Resolução"),
    "Cronómetro" to Pair("Stopwatch", "Cronômetro"),
    "Sonido" to Pair("Sound", "Som"),
    "Rendimiento" to Pair("Performance", "Desempenho"),
    "Equilibrio" to Pair("Balanced", "Equilíbrio"),
    "Extremo" to Pair("Extreme", "Extremo"),
    "BATERÍA" to Pair("BATTERY", "BATERIA"),
)

/** Fondo estilo teléfono gamer: rieles rojos, franjas y una luz que recorre el panel. */
class MagicDrawable(private val u: Float) : android.graphics.drawable.Drawable() {
    private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val next = Runnable { invalidateSelf() }
    override fun draw(canvas: android.graphics.Canvas) {
        val w = bounds.width().toFloat(); val h = bounds.height().toFloat(); val c = 28 * u
        val shape = android.graphics.Path().apply {
            moveTo(c, 0f); lineTo(w - c, 0f); lineTo(w, c); lineTo(w, h - c); lineTo(w - c, h); lineTo(c, h); lineTo(0f, h - c); lineTo(0f, c); close()
        }
        canvas.save(); canvas.clipPath(shape)
        canvas.drawColor(Color.argb(248, 10, 8, 12))
        p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = 7 * u; p.color = Color.argb(22, 255, 42, 69)
        var x = -h
        while (x < w) { canvas.drawLine(x, h, x + h, 0f, p); x += 26 * u }
        val y = (SystemClock.uptimeMillis() % 2400L) / 2400f * h
        p.style = android.graphics.Paint.Style.FILL; p.color = Color.argb(45, 255, 42, 69)
        canvas.drawRect(0f, y, w, y + 3 * u, p)
        p.color = Color.parseColor("#FF2A45")
        canvas.drawRect(0f, h * 0.2f, 4 * u, h * 0.8f, p); canvas.drawRect(w - 4 * u, h * 0.2f, w, h * 0.8f, p)
        canvas.drawRect(w * 0.3f, 0f, w * 0.7f, 4 * u, p)
        canvas.restore()
        p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = 2 * u
        canvas.drawPath(shape, p)
        unscheduleSelf(next); scheduleSelf(next, SystemClock.uptimeMillis() + 80)
    }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: android.graphics.ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Hexágono para los medidores. */
class HexDrawable(private val u: Float) : android.graphics.drawable.Drawable() {
    private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas: android.graphics.Canvas) {
        val w = bounds.width().toFloat(); val h = bounds.height().toFloat(); val c = h * 0.22f
        val path = android.graphics.Path().apply {
            moveTo(w / 2, u); lineTo(w - u, c); lineTo(w - u, h - c); lineTo(w / 2, h - u); lineTo(u, h - c); lineTo(u, c); close()
        }
        p.style = android.graphics.Paint.Style.FILL; p.color = Color.argb(220, 38, 8, 16); canvas.drawPath(path, p)
        p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = 1.5f * u; p.color = Color.parseColor("#FF2A45"); canvas.drawPath(path, p)
    }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: android.graphics.ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
