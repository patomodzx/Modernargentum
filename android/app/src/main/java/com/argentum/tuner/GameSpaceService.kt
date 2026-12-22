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
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * GAME SPACE — flotante gamer real, independiente del overlay de FPS.
 * Rail lateral arrastrable con: perfil de rendimiento en vivo, kill de
 * procesos, ciclo de resolución global (wm size) y toggle del FPS counter.
 * Requiere permiso SYSTEM_ALERT_WINDOW. Acciones vía `su -c` o ADB local.
 */
class GameSpaceService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlay: LinearLayout? = null
    private var resIndex = 0
    private var perfIndex = 1 // 0 EQUIL · 1 REND · 2 EXTREMO

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private val RESOLUTIONS = listOf(
        "wm size reset",
        "wm size 720x1600",
        "wm size 900x2000",
        "wm size 1080x2400"
    )
    private val RES_LABELS = listOf("NATIVA", "720p", "900P", "1080P")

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
            gravity = Gravity.TOP or Gravity.END
            x = 14; y = 180
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(10, 12, 10, 12)
            setBackgroundResource(R.drawable.overlay_rail_bg)
        }

        val title = TextView(this).apply {
            text = "◆ GAME SPACE"
            setTextColor(Color.parseColor("#3DDC84"))
            textSize = 8f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(0, 0, 0, 8)
        }
        root.addView(title)

        val perfBtn = railButton("REND", "#3DDC84")
        val killBtn = railButton("KILL", "#E7E8EC")
        val resBtn  = railButton("NATIVA", "#F5C542")
        val fpsBtn  = railButton("FPS", "#3DDC84")
        val closeBtn = railButton("×", "#FF6B57")

        val perfs = listOf(
            Triple("EQUIL", "#A8AAB6", listOf("settings put global window_animation_scale 1.0", "cmd power set-fixed-performance-mode-enabled false")),
            Triple("REND",  "#3DDC84", listOf("settings put global window_animation_scale 0.5", "cmd power set-fixed-performance-mode-enabled true")),
            Triple("EXTREMO", "#FF6B57", listOf("settings put global window_animation_scale 0.0", "settings put global transition_animation_scale 0.0", "settings put global animator_duration_scale 0.0", "cmd power set-fixed-performance-mode-enabled true")),
        )

        perfBtn.setOnClickListener {
            perfIndex = (perfIndex + 1) % perfs.size
            val (label, color) = perfs[perfIndex].let { it.first to it.second }
            perfBtn.text = label
            perfBtn.setTextColor(Color.parseColor(color))
            val cmds = perfs[perfIndex].third
            executor.execute { cmds.forEach { runSu(it) } }
            toast("Perfil $label aplicado")
        }

        killBtn.setOnClickListener {
            executor.execute {
                val r = runSu("am kill-all")
                main.post { toast(if (r) "Procesos en segundo plano: eliminados" else "am kill-all enviado (sin root: vía shell)") }
            }
        }

        resBtn.setOnClickListener {
            resIndex = (resIndex + 1) % RESOLUTIONS.size
            resBtn.text = RES_LABELS[resIndex]
            val cmd = RESOLUTIONS[resIndex]
            executor.execute { runSu(cmd) }
            toast("$cmd  ·  global y reversible")
        }

        fpsBtn.setOnClickListener {
            val intent = Intent(this, FpsOverlayService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= 26) startService(intent) else startService(intent)
                toast("Overlay FPS: activo")
            } catch (e: Exception) {
                toast("Activa el permiso de superposición para el FPS")
            }
        }

        closeBtn.setOnClickListener { stopSelf() }

        root.addView(perfBtn, railParams())
        root.addView(killBtn, railParams())
        root.addView(resBtn, railParams())
        root.addView(fpsBtn, railParams())
        root.addView(closeBtn, railParams())

        // Arrastre del rail
        var startX = 0; var startY = 0; var rawX = 0f; var rawY = 0f
        root.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { startX = params.x; startY = params.y; rawX = event.rawX; rawY = event.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX - (event.rawX - rawX).toInt() // gravity END
                    params.y = startY + (event.rawY - rawY).toInt()
                    try { windowManager.updateViewLayout(v, params) } catch (_: Exception) {}
                    true
                }
                else -> true
            }
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager.addView(root, params)
        overlay = root
        startAsForeground()
    }

    private fun railButton(label: String, color: String): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.parseColor(color))
            textSize = 9f
            isAllCaps = true
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setBackgroundColor(Color.parseColor("#14FFFFFF"))
            minWidth = 0; minHeight = 0
            setPadding(6, 14, 6, 14)
        }
    }

    private fun railParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            dp(64),
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(6) }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun toast(msg: String) {
        main.post { Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show() }
    }

    private fun runSu(cmd: String): Boolean {
        return try {
            val proc = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
            val done = proc.waitFor(4, TimeUnit.SECONDS)
            if (!done) { proc.destroy(); false } else proc.exitValue() == 0
        } catch (e: Exception) {
            // Sin root: intenta vía shell (contexto ADB) como segundo camino
            try {
                val proc = ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start()
                val done = proc.waitFor(4, TimeUnit.SECONDS)
                done && proc.exitValue() == 0
            } catch (_: Exception) { false }
        }
    }

    private fun startAsForeground() {
        val channelId = "argentum_gamespace"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "ARGENTUM Game Space", NotificationManager.IMPORTANCE_LOW)
            channel.description = "Flotante gamer de ARGENTUM en ejecución"
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
        val notification: Notification = Notification.Builder(this, channelId)
            .setContentTitle("ARGENTUM · Game Space")
            .setContentText("Rail de rendimiento activo sobre tu juego")
            .setSmallIcon(R.drawable.ic_launcher)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(4121, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(4121, notification)
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        try { overlay?.let { windowManager.removeView(it) } } catch (_: Exception) {}
        overlay = null
        super.onDestroy()
    }
}
