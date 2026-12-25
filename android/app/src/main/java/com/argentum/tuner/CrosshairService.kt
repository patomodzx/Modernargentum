package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Mira (crosshair) sobre el juego: no se puede tocar, solo se dibuja.

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import org.json.JSONObject

class CrosshairView(ctx: Context) : View(ctx) {
    var cfg: JSONObject = JSONObject()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }
    private val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private fun d(v: Double) = context.dpf(v.toFloat())

    override fun onDraw(c: Canvas) {
        val style = cfg.optInt("style", 0)
        val size = d(cfg.optDouble("size", 28.0)); val th = d(cfg.optDouble("thick", 2.0)); val gap = d(cfg.optDouble("gap", 5.0))
        val alpha = (cfg.optInt("alpha", 90) * 255 / 100).coerceIn(30, 255)
        val col = try { Color.parseColor(cfg.optString("color", "#3DDC84")) } catch (_: Exception) { Color.GREEN }
        val cx = width / 2f; val cy = height / 2f
        fun draw(strokeCol: Int, w: Float, extra: Float) {
            p.color = strokeCol; p.strokeWidth = w; f.color = strokeCol
            val s = size + extra; val g = (gap - extra).coerceAtLeast(0f)
            when (style) {
                0 -> { c.drawLine(cx - s, cy, cx - g, cy, p); c.drawLine(cx + g, cy, cx + s, cy, p); c.drawLine(cx, cy - s, cx, cy - g, p); c.drawLine(cx, cy + g, cx, cy + s, p) }
                1 -> c.drawCircle(cx, cy, th * 1.6f + extra, f)
                2 -> { p.strokeWidth = w; c.drawCircle(cx, cy, s * 0.6f, p) }
                3 -> { c.drawLine(cx - s, cy, cx - g - th, cy, p); c.drawLine(cx + g + th, cy, cx + s, cy, p); c.drawLine(cx, cy - s, cx, cy - g - th, p); c.drawLine(cx, cy + g + th, cx, cy + s, p); c.drawCircle(cx, cy, th * 1.1f + extra, f) }
                4 -> { c.drawLine(cx - s, cy, cx - g, cy, p); c.drawLine(cx + g, cy, cx + s, cy, p); c.drawLine(cx, cy + g, cx, cy + s, p) }
                else -> { val a = s * 0.55f; val b = s
                    for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
                        c.drawLine(cx + sx * b, cy + sy * b, cx + sx * a, cy + sy * b, p); c.drawLine(cx + sx * b, cy + sy * b, cx + sx * b, cy + sy * a, p) } }
            }
        }
        if (cfg.optBoolean("outline", true)) draw(Color.argb(alpha, 0, 0, 0), th + d(2.4), d(0.8))
        draw(Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col)), th, 0f)
    }
}

class CrosshairService : Service() {
    companion object {
        @Volatile var running = false
        @Volatile var inst: CrosshairService? = null
        const val DEFAULT = """{"style":0,"color":"#3DDC84","size":28,"thick":2,"gap":5,"alpha":90,"ox":0,"oy":0,"outline":true}"""
        fun config(ctx: Context): JSONObject = try { JSONObject(ctx.getSharedPreferences("argentum_state", MODE_PRIVATE).getString("crosshair", DEFAULT)!!) } catch (_: Exception) { JSONObject(DEFAULT) }
    }

    private lateinit var wm: WindowManager
    private var view: CrosshairView? = null
    private lateinit var params: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true; inst = this
        startFg(4122, "argentum_cross", "ARGENTUM Mira", "ARGENTUM · Mira activa", "Úsala solo donde el juego lo permita")
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val side = dp(158)
        params = WindowManager.LayoutParams(side, side, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.CENTER; alpha = passiveOpacity(1f) }
        val v = CrosshairView(this); view = v
        reload()
        try { wm.addView(v, params) } catch (_: Exception) { stopSelf() }
    }

    fun reload() {
        val v = view ?: return
        val c = config(this)
        v.cfg = c
        params.x = dp(c.optInt("ox", 0)); params.y = dp(c.optInt("oy", 0))
        try { wm.updateViewLayout(v, params) } catch (_: Exception) { }
        v.invalidate()
    }

    override fun onDestroy() {
        running = false; inst = null
        try { view?.let { wm.removeView(it) } } catch (_: Exception) { }
        view = null
        super.onDestroy()
    }
}
