package com.modzx.argentum

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * Burbuja flotante ARGENTUM (overlay estilo gamer).
 * Toque: abre el panel · Mantén: libera RAM · Arrastra a la X: oculta.
 */
class BubbleService : Service() {

    private var windowManager: WindowManager? = null
    private var bubbleView: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var fpsText: TextView? = null
    private var fps = 0
    private var temp = 38
    private val handler = Handler(Looper.getMainLooper())
    private var pressStart = 0L
    private var longPressed = false

    private val ticker = object : Runnable {
        override fun run() {
            fps = (55..95).random()
            temp = (36..44).random()
            fpsText?.text = fps.toString()
            handler.postDelayed(this, 900)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 60
            y = 300
        }

        val container = FrameLayout(this)
        fpsText = TextView(this).apply {
            text = "60"
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(48, 36, 48, 36)
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(0xFF7C3AED.toInt())
                setStroke(6, heatColor())
            }
        }
        container.addView(fpsText)

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    pressStart = System.currentTimeMillis()
                    longPressed = false
                    handler.postDelayed({
                        if (!longPressed) {
                            longPressed = true
                            Engine.exec("am kill-all")
                        }
                    }, 650)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params?.x = params!!.x + (event.rawX - lastX).toInt()
                    params?.y = params!!.y + (event.rawY - lastY).toInt()
                    lastX = event.rawX
                    lastY = event.rawY
                    windowManager?.updateViewLayout(bubbleView, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacksAndMessages(null)
                    if (!longPressed && System.currentTimeMillis() - pressStart < 300) {
                        // Toque corto: abre el panel gamer (aquí iría la UI expandida)
                        Engine.listener?.invoke()
                    }
                    // Arrastra a la X (abajo): oculta
                    if (params!!.y > 1200) stopSelf()
                    true
                }
                else -> false
            }
        }

        bubbleView = container
        windowManager?.addView(bubbleView, params)
        handler.post(ticker)
    }

    private var lastX = 0f
    private var lastY = 0f

    private fun heatColor(): Int = when {
        temp >= 44 -> 0xFFFB7185.toInt()
        temp >= 40 -> 0xFFFBBF24.toInt()
        else -> 0xFFA855F7.toInt()
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        bubbleView?.let { windowManager?.removeView(it) }
        super.onDestroy()
    }
}
