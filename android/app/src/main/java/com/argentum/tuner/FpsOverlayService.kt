package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Lectura pasiva de los cuadros presentados por el juego. Comparte el monitor con el panel.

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
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class FpsOverlayService : Service() {
    companion object { @Volatile var running = false }

    private lateinit var wm: WindowManager
    private var pill: LinearLayout? = null
    private var label: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            val fps = GameFrames.latest()?.optInt("current") ?: 0
            val temp = try {
                val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10
            } catch (_: Exception) { 0 }
            label?.text = (if (fps > 0) "$fps FPS" else "— FPS") + (if (Ping.ms >= 0) "  ·  ${Ping.ms} ms" else "") + (if (temp > 0) "  ·  $temp°" else "")
            handler.postDelayed(this, 920)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        Engine.init(this)
        GameFrames.acquire(); Ping.acquire()
        startFg(4120, "argentum_overlay", "ARGENTUM FPS", "ARGENTUM · Contador FPS", "Cuadros de la superficie del juego activo")
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 0; y = dp(22); alpha=passiveOpacity(.75f) }

        val p = hbox().apply {
            background = shape(Color.argb(245, 12, 13, 17), 6f, Pal.soft(110), 1f)
            setPadding(dp(12), dp(7), dp(14), dp(7))
        }
        p.addView(android.view.View(this).apply {
            background = shape(Pal.accent, 8f)
            layoutParams = lp(dp(8), dp(8), r = dp(8))
        })
        val t = text("— FPS", 13f, Pal.text, 2)
        label = t
        p.addView(t)
        pill = p

        try { wm.addView(p, params) } catch (_: Exception) { stopSelf(); return }
        handler.post(tick)
    }

    override fun onDestroy() {
        running = false
        Ping.release(); GameFrames.release()
        handler.removeCallbacksAndMessages(null)
        try { pill?.let { wm.removeView(it) } } catch (_: Exception) { }
        pill = null
        super.onDestroy()
    }
}
