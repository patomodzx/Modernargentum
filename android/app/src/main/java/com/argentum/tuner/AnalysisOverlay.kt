package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Animación de análisis de dispositivo: anillo giratorio con orbes orbitando.

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/** Anillo animado: dos arcos contrarrotantes + rayo central pulsante. */
class AnalysisRingView(context: android.content.Context) : View(context) {

    private var startNs = 0L
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#26272F")
        strokeWidth = dp(10f)
    }
    private val arcMint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#3DDC84")
        strokeWidth = dp(10f)
    }
    private val arcSilver = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#CBCCD4")
        strokeWidth = dp(5f)
    }
    private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E7E8EC") }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3DDC84") }
    private val boltPath = Path().apply {
        moveTo(10f, -34f); lineTo(-14f, 6f); lineTo(2f, 6f); lineTo(-8f, 34f)
        lineTo(18f, -6f); lineTo(2f, -6f); close()
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        if (startNs == 0L) startNs = System.nanoTime()
        val t = (System.nanoTime() - startNs) / 1_000_000_000.0

        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f - dp(16f)

        // anillo base
        canvas.drawCircle(cx, cy, r, ringPaint)

        // arco menta contrarrotando
        val sweepM = 115f + 55f * Math.sin(t * 2.1).toFloat()
        val startM = ((t * 210f) % 360f).toFloat()
        canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), startM, sweepM, false, arcMint)

        // arco plata rápido
        val startS = (360f - (t * 320f) % 360f).toFloat()
        canvas.drawArc(RectF(cx - r * 0.72f, cy - r * 0.72f, cx + r * 0.72f, cy + r * 0.72f), startS, 70f, false, arcSilver)

        // rayo central pulsante
        val pulse = 1f + 0.08f * Math.sin(t * 3.4).toFloat()
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(pulse, pulse)
        canvas.drawPath(boltPath, boltPaint)
        canvas.restore()

        // orbes orbitando
        for (i in 0 until 3) {
            val ang = Math.toRadians(t * 140.0 + i * 120.0)
            val ox = cx + (r * Math.cos(ang)).toFloat()
            val oy = cy + (r * Math.sin(ang)).toFloat()
            canvas.drawCircle(ox, oy, dp(3.6f), dotPaint)
        }

        postInvalidateOnAnimation()
    }
}

/** Muestra el overlay de análisis mientras se aplica el perfil; al terminar llama onComplete. */
object AnalysisOverlay {

    private val STAGES = listOf(
        "ANALIZANDO TU DISPOSITIVO…",
        "MIDIENDO EL REFRESCO DEL PANEL…",
        "LEYENDO MANIFEST DEL HARDWARE…",
        "AJUSTANDO PROCESOS EN CACHÉ…",
        "ESCRIBIENDO AJUSTES DEL SISTEMA…",
        "RECALIBRANDO EL PLANIFICADOR…",
        "APLICANDO EL PERFIL…",
    )

    fun show(activity: Activity, onComplete: () -> Unit) {
        val ctx = activity
        val dialog = AlertDialog.Builder(ctx).create()

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.analysis_bg)
            setPadding(dp(ctx, 26), dp(ctx, 28), dp(ctx, 26), dp(ctx, 24))
        }

        val ring = AnalysisRingView(ctx)
        root.addView(ring, LinearLayout.LayoutParams(dp(ctx, 168), dp(ctx, 168)))

        val title = TextView(ctx).apply {
            text = "OPTIMIZANDO"
            setTextColor(Color.parseColor("#3DDC84"))
            textSize = 11f
            typeface = android.graphics.Typeface.MONOSPACE
            letterSpacing = 0.3f
            gravity = Gravity.CENTER
            setPadding(0, dp(ctx, 14), 0, 0)
        }
        root.addView(title)

        val caption = TextView(ctx).apply {
            text = STAGES[0]
            setTextColor(Color.parseColor("#E7E8EC"))
            textSize = 12.5f
            typeface = android.graphics.Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(0, dp(ctx, 6), 0, dp(ctx, 2))
        }
        root.addView(caption)

        dialog.setView(root)
        dialog.setCancelable(false)
        dialog.window?.let { w ->
            w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            w.setDimAmount(0.86f)
        }

        val handler = Handler(Looper.getMainLooper())
        val stageMs = 380L
        var idx = 0
        val tick = object : Runnable {
            override fun run() {
                idx++
                if (idx < STAGES.size) {
                    caption.text = STAGES[idx]
                    handler.postDelayed(this, stageMs)
                } else {
                    dialog.dismiss()
                    onComplete()
                }
            }
        }
        dialog.setOnShowListener { handler.postDelayed(tick, stageMs) }
        dialog.show()
    }

    private fun dp(ctx: android.content.Context, v: Int): Int =
        (v * ctx.resources.displayMetrics.density).toInt()
}
