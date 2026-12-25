package com.argentum.tuner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.view.View
import android.view.WindowManager
import org.json.JSONArray

/** Read-only visual reference for the current package. No input listeners or game access. */
class KeyGuide(ctx: Context, data: JSONArray) : View(ctx) {
    private data class Mark(val x: Float, val y: Float, val key: String, val label: String)
    private val marks = List(data.length()) { i ->
        val k = data.getJSONObject(i)
        Mark(k.getDouble("x").toFloat(), k.getDouble("y").toFloat(), k.getString("key"), k.getString("label"))
    }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    override fun onDraw(canvas: Canvas) {
        val small = context.dpf(10f); val big = context.dpf(15f)
        for (m in marks) {
            val x = m.x * width; val y = m.y * height
            p.textSize = big
            val r = maxOf(context.dpf(16f), p.measureText(m.key)/2 + context.dpf(6f))
            p.color = Color.rgb(48,19,94); p.style = Paint.Style.FILL
            canvas.drawRoundRect(x-r, y-big, x+r, y+big, small, small, p)
            p.color = Color.WHITE; p.strokeWidth = context.dpf(1.5f); p.style = Paint.Style.STROKE
            canvas.drawRoundRect(x-r, y-big, x+r, y+big, small, small, p)
            p.style = Paint.Style.FILL; canvas.drawText(m.key,x,y+big/3,p)
            p.textSize = small; p.setShadowLayer(3f,1f,1f,Color.BLACK); canvas.drawText(m.label, x, y+big+small*1.2f, p); p.clearShadowLayer()
        }
    }
}

/** Android 12+ limits obscuring opacity even for a non-touchable overlay. */
fun Context.passiveOpacity(target: Float): Float {
    if (Build.VERSION.SDK_INT < 31) return target
    val system = getSystemService(android.hardware.input.InputManager::class.java)
    return minOf(target, system.maximumObscuringOpacityForTouch.coerceAtLeast(0f) * .97f)
}
fun Context.guideParams() = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
    overlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
    PixelFormat.TRANSLUCENT).also { it.alpha = passiveOpacity(.64f) }
