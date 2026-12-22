package com.argentum.tuner

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.IBinder
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * Overlay de FPS REAL (flotante, independiente del Game Space).
 * Mide frames con Choreographer — el mismo reloj que usa el compositor.
 * Arrastrable con el dedo. Requiere permiso SYSTEM_ALERT_WINDOW.
 */
class FpsOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlay: TextView? = null
    private val handler = Handler(Looper.getMainLooper())

    @Volatile private var running = false
    private var frameCount = 0
    private var lastFrameNs = 0L
    private var fpsSum = 0.0
    private var fpsSamples = 0

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (lastFrameNs != 0L) {
                val deltaMs = (frameTimeNanos - lastFrameNs) / 1_000_000.0
                if (deltaMs > 0.01) {
                    fpsSum += 1000.0 / deltaMs
                    fpsSamples++
                    frameCount++
                }
            }
            lastFrameNs = frameTimeNanos
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val updater = object : Runnable {
        override fun run() {
            if (!running) return
            overlay?.text = if (fpsSamples > 0) {
                val avg = fpsSum / fpsSamples
                fpsSum = 0.0; fpsSamples = 0
                "  %d FPS  ".format(avg.toInt())
            } else "  -- FPS  "
            frameCount = 0
            handler.postDelayed(this, 500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24; y = 96
        }

        val view = TextView(this).apply {
            setTextColor(Color.parseColor("#3DDC84"))
            setBackgroundResource(R.drawable.overlay_pill_bg)
            textSize = 13f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(14, 8, 14, 8)
            text = "  -- FPS  "
        }

        // Arrastre libre
        var startX = 0; var startY = 0; var rawX = 0f; var rawY = 0f
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { startX = params.x; startY = params.y; rawX = event.rawX; rawY = event.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - rawX).toInt()
                    params.y = startY + (event.rawY - rawY).toInt()
                    try { windowManager.updateViewLayout(v, params) } catch (_: Exception) {}
                    true
                }
                else -> true
            }
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager.addView(view, params)
        overlay = view

        running = true
        lastFrameNs = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
        handler.post(updater)
        startAsForeground()
    }

    private fun startAsForeground() {
        val channelId = "argentum_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "ARGENTUM Overlay", NotificationManager.IMPORTANCE_LOW)
            channel.description = "Contador FPS y Game Space activos"
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
        val notification: Notification = Notification.Builder(this, channelId)
            .setContentTitle("ARGENTUM · FPS activo")
            .setContentText("Overlay del contador de frames en ejecución")
            .setSmallIcon(R.drawable.ic_launcher)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(4120, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(4120, notification)
        }
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        try { overlay?.let { windowManager.removeView(it) } } catch (_: Exception) {}
        overlay = null
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Si el usuario cierra la app desde recientes, el overlay se detiene limpiamente.
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }
}
