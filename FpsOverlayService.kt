package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Contador de FPS reales (Choreographer) en una píldora arrastrable.

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class FpsOverlayService : Service() {
    companion object { @Volatile var running = false }

    private lateinit var wm: WindowManager
    private var pill: LinearLayout? = null
    private var label: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastNs = 0L
    private var sum = 0.0
    private var n = 0

    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(t: Long) {
            if (!running) return
            if (lastNs != 0L) {
                val ms = (t - lastNs) / 1_000_000.0
                if (ms > 0.5) { sum += 1000.0 / ms; n++ }
            }
            lastNs = t
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            val fps = if (n > 0) (sum / n).toInt() else 0
            sum = 0.0; n = 0
            val temp = try {
                val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10
            } catch (_: Exception) { 0 }
            label?.text = "$fps FPS" + (if (Ping.ms >= 0) "  ·  ${Ping.ms} ms" else "") + (if (temp > 0) "  ·  $temp°" else "")
            handler.postDelayed(this, 500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        Ping.acquire()
        startFg(4120, "argentum_overlay", "ARGENTUM FPS", "ARGENTUM · Contador FPS", "Midiendo frames reales")
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(16); y = dp(40) }

        val p = hbox().apply {
            background = shape(Color.argb(200, 12, 13, 17), 20f, Pal.soft(110), 1f)
            setPadding(dp(12), dp(7), dp(14), dp(7))
        }
        p.addView(android.view.View(this).apply {
            background = shape(Pal.accent, 8f)
            layoutParams = lp(dp(8), dp(8), r = dp(8))
        })
        val t = text("-- FPS", 13f, Pal.text, 2)
        label = t
        p.addView(t)
        pill = p

        var sx = 0; var sy = 0; var rx = 0f; var ry = 0f
        p.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = params.x; sy = params.y; rx = e.rawX; ry = e.rawY }
                MotionEvent.ACTION_MOVE -> {
                    params.x = sx + (e.rawX - rx).toInt(); params.y = sy + (e.rawY - ry).toInt()
                    try { wm.updateViewLayout(v, params) } catch (_: Exception) { }
                }
            }
            true
        }
        try { wm.addView(p, params) } catch (_: Exception) { stopSelf(); return }
        Choreographer.getInstance().postFrameCallback(frame)
        handler.post(tick)
    }

    override fun onDestroy() {
        running = false
        Ping.release()
        handler.removeCallbacksAndMessages(null)
        try { pill?.let { wm.removeView(it) } } catch (_: Exception) { }
        pill = null
        super.onDestroy()
    }
}
