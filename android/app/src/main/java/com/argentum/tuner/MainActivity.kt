package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Prohibida la redistribución, re-empaquetado o modificación del APK.
// Creador: PatoModzX (+52 1 33 2609 6546) · Admin: DacenaModzX (+52 744 358 1230)

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.media.ToneGenerator
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * ARGENTUM · System Tuner — Edition PatoModzX · Team ModzX
 * Diseño plata/carbono · navegación por pestañas · motor real.
 * Cero dependencias externas: solo android.* framework.
 */
class MainActivity : Activity() {

    // ─────────────────────────────────────────────────────────────
    // Modelo de ajuste
    // ─────────────────────────────────────────────────────────────
    private class Tweak(
        val id: String, val title: String, val desc: String, val risk: String, val boost: Int,
        val onCmds: (hz: Int) -> List<String>, val offCmds: (hz: Int) -> List<String>,
    )

    private val TWEAKS: List<Tweak> = listOf(
        Tweak("anim_fast", "Animaciones a 0.5×", "La mitad de duración en toda la interfaz.", "SEGURO", 8,
            { listOf("settings put global window_animation_scale 0.5", "settings put global transition_animation_scale 0.5", "settings put global animator_duration_scale 0.5") },
            { listOf("settings put global window_animation_scale 1.0", "settings put global transition_animation_scale 1.0", "settings put global animator_duration_scale 1.0") }),
        Tweak("anim_off", "Animaciones desactivadas", "Cero animaciones. Respuesta instantánea total.", "EXTREMO", 12,
            { listOf("settings put global window_animation_scale 0.0", "settings put global transition_animation_scale 0.0", "settings put global animator_duration_scale 0.0") },
            { listOf("settings put global window_animation_scale 1.0", "settings put global transition_animation_scale 1.0", "settings put global animator_duration_scale 1.0") }),
        Tweak("force_gpu", "Forzar rasterización GPU", "Todo el dibujado corre por la GPU.", "MODERADO", 10,
            { listOf("setprop debug.hwui.force_gpu 1") },
            { listOf("setprop debug.hwui.force_gpu 0") }),
        Tweak("show_touches", "Mostrar toques", "Punto visual donde tocas la pantalla.", "SEGURO", 0,
            { listOf("settings put system show_touches 1") },
            { listOf("settings put system show_touches 0") }),
        Tweak("fast_longpress", "Pulsación larga en 300 ms", "Umbral de click largo reducido.", "SEGURO", 2,
            { listOf("settings put secure long_press_timeout 300") },
            { listOf("settings put secure long_press_timeout 500") }),

        Tweak("hz_max", "Forzar refresco máximo", "peak_refresh_rate al tope de tu panel.", "MODERADO", 14,
            { hz -> listOf("settings put system peak_refresh_rate $hz.0", "settings put system min_refresh_rate $hz.0") },
            { listOf("settings delete system peak_refresh_rate", "settings delete system min_refresh_rate") }),
        Tweak("adaptive_off", "Refresco adaptativo OFF", "El panel no baja los Hz jamás.", "MODERADO", 6,
            { hz -> listOf("settings put system min_refresh_rate $hz.0") },
            { listOf("settings delete system min_refresh_rate") }),

        Tweak("pointer_fast", "Puntero a velocidad máxima", "pointer_speed=7, el tope de Android.", "SEGURO", 3,
            { listOf("settings put system pointer_speed 7") },
            { listOf("settings put system pointer_speed 0") }),
        Tweak("sound_fx_off", "Sonidos de interfaz OFF", "Sin clics táctiles: menos latencia de entrada.", "SEGURO", 1,
            { listOf("settings put system sound_effects_enabled 0") },
            { listOf("settings put system sound_effects_enabled 1") }),

        Tweak("wifi_scan_off", "Escaneo WiFi OFF", "Radio en silencio con pantalla apagada.", "SEGURO", 4,
            { listOf("settings put global wifi_scan_always_enabled 0") },
            { listOf("settings put global wifi_scan_always_enabled 1") }),
        Tweak("captive_portal_off", "Sin sondeo de portal cautivo", "Cero peticiones HTTP de comprobación.", "SEGURO", 3,
            { listOf("settings put global captive_portal_mode 0") },
            { listOf("settings put global captive_portal_mode 1") }),

        Tweak("perf_mode", "Modo rendimiento fijo", "El SoC no recorta por ahorro de energía.", "MODERADO", 16,
            { listOf("cmd power set-fixed-performance-mode-enabled true") },
            { listOf("cmd power set-fixed-performance-mode-enabled false") }),
        Tweak("low_power_off", "Ahorro de energía desactivado", "low_power=0, siempre.", "SEGURO", 5,
            { listOf("settings put global low_power 0") },
            { listOf("settings put global low_power 1") }),

        Tweak("dev_settings", "Opciones de desarrollador ON", "Panel de desarrollador para inspección.", "SEGURO", 1,
            { listOf("settings put global development_settings_enabled 1") },
            { listOf("settings put global development_settings_enabled 0") }),
        Tweak("stay_awake", "Pantalla siempre activa al cargar", "Para paneles y tablets fijos.", "SEGURO", 0,
            { listOf("settings put global stay_on_while_plugged_in 3") },
            { listOf("settings put global stay_on_while_plugged_in 0") }),
        Tweak("max_cached", "64 procesos en caché", "Menos recargas al saltar entre apps.", "MODERADO", 7,
            { listOf("settings put global activity_manager_constants max_cached_processes=64") },
            { listOf("settings delete global activity_manager_constants") }),
    )

    private val GROUPS = listOf(
        Triple("ANIMACIONES", "#3DDC84", listOf("anim_fast", "anim_off", "force_gpu", "show_touches", "fast_longpress")),
        Triple("PANTALLA · HERTZIOS", "#F5C542", listOf("hz_max", "adaptive_off")),
        Triple("PUNTERO · ENTRADA", "#3DDC84", listOf("pointer_fast", "sound_fx_off")),
        Triple("RED · RADIOS", "#7CC7FF", listOf("wifi_scan_off", "captive_portal_off")),
        Triple("CPU · RENDIMIENTO", "#FF6B57", listOf("perf_mode", "low_power_off", "max_cached")),
        Triple("SISTEMA", "#CBCCD4", listOf("dev_settings", "stay_awake")),
    )

    private val REVERT_ALL = listOf(
        "settings put global window_animation_scale 1.0",
        "settings put global transition_animation_scale 1.0",
        "settings put global animator_duration_scale 1.0",
        "settings delete system peak_refresh_rate",
        "settings delete system min_refresh_rate",
        "settings put system pointer_speed 0",
        "settings put system show_touches 0",
        "settings put secure long_press_timeout 500",
        "settings put global wifi_scan_always_enabled 1",
        "settings put global captive_portal_mode 1",
        "settings put global low_power 0",
        "cmd power set-fixed-performance-mode-enabled false",
        "setprop debug.hwui.force_gpu 0",
        "settings delete global activity_manager_constants",
        "wm size reset",
    )

    private val OPTIMIZE_IDS = listOf("anim_fast", "hz_max", "pointer_fast", "perf_mode", "low_power_off", "wifi_scan_off")

    private val GAMES = listOf(
        "Garena Free Fire" to "com.dts.freefireth",
        "Garena Free Fire MAX" to "com.dts.freefiremax",
        "Call of Duty: Mobile" to "com.activision.callofduty.shooter",
        "PUBG Mobile" to "com.tencent.ig",
        "Mobile Legends" to "com.mobile.legends",
        "LoL: Wild Rift" to "com.riotgames.wildrift",
        "Genshin Impact" to "com.miHoYo.GenshinImpact",
        "Roblox" to "com.roblox.client",
    )

    private val KILLABLE = listOf(
        "com.android.chrome", "com.google.android.youtube", "com.google.android.gm",
        "com.google.android.apps.maps", "com.whatsapp", "com.facebook.orca",
        "com.instagram.android", "com.facebook.katana", "com.spotify.music",
        "com.zhiliaoapp.musically", "com.twitter.android", "com.snapchat.android",
    )

    // ─────────────────────────────────────────────────────────────
    // Estado
    // ─────────────────────────────────────────────────────────────
    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private lateinit var scrollView: ScrollView
    private lateinit var logView: TextView
    private lateinit var indexView: TextView
    private lateinit var boostView: TextView
    private lateinit var indexBar: LinearLayout
    private lateinit var rootPill: TextView
    private lateinit var answerView: TextView
    private lateinit var btnGameSpace: Button
    private lateinit var btnFps: Button
    private lateinit var btnDnd: Button
    private lateinit var permStatus: TextView
    private lateinit var permActivate: Button
    private lateinit var permVerify: Button
    private lateinit var pages: List<View>
    private lateinit var tabButtons: List<TextView>
    private lateinit var tabBars: List<View>

    private val switches = HashMap<String, Switch>()
    private val tweakCards = HashMap<String, LinearLayout>()

    @Volatile private var rootGranted: Boolean = false
    private var sessionBoost: Int = 0
    private var uiReady = false
    private var suppressListeners = false
    private var gameSpaceActive = false
    private var fpsActive = false
    private var dndActive = false
    private var thermalGuard = true
    private var lastThermalWarn = 0L
    private var currentTab = 0

    private val hz: Int by lazy { detectMaxHz() }
    private val prefs by lazy { getSharedPreferences("argentum_state", MODE_PRIVATE) }

    companion object {
        private const val C_950 = "#0A0B0E"
        private const val C_850 = "#14151B"
        private const val C_800 = "#191A21"
        private const val C_750 = "#1F2028"
        private const val C_700 = "#26272F"
        private const val C_600 = "#33343D"
        private const val S_100 = "#F4F5F8"
        private const val S_200 = "#E7E8EC"
        private const val S_300 = "#CBCCD4"
        private const val S_400 = "#A8AAB6"
        private const val S_500 = "#7D7F8D"
        private const val MINT  = "#3DDC84"
        private const val AMBER = "#F5C542"
        private const val CORAL = "#FF6B57"
        private const val SKY   = "#7CC7FF"
    }

    // ═════════════════════════════════════════════════════════════
    // onCreate — estructura: header / scroll con páginas / bottom nav
    // ═════════════════════════════════════════════════════════════
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShizukuBridge.init { post { refreshPermState() } }
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.parseColor(C_950)
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.parseColor(C_950)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(C_950))
        }

        root.addView(buildHeader())
        root.addView(hairline())

        scrollView = ScrollView(this).apply { isFillViewport = true }
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scrollView.addView(container)

        pages = listOf(
            buildPageInicio(),
            buildPageJuegos(),
            buildPageAria(),
            buildPageAjustes(),
            buildPageRegistro(),
        )
        for ((i, page) in pages.withIndex()) {
            page.visibility = if (i == 0) View.VISIBLE else View.GONE
            container.addView(page)
        }
        root.addView(scrollView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        root.addView(hairline())
        root.addView(buildBottomNav())
        setContentView(root)

        uiReady = true
        restorePersistedState()
        executor.execute { checkRootInternal() }
        log("dim", "argentum 1.2 · edición PatoModzX · hz=$hz · sdk=${Build.VERSION.SDK_INT}")
        main.postDelayed(object : Runnable {
            override fun run() { thermalTick(); main.postDelayed(this, 60_000) }
        }, 3_000)
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdownNow()
    }

    // ═════════════════════════════════════════════════════════════
    // CABECERA — logo + nombre + estado root
    // ═════════════════════════════════════════════════════════════
    private fun buildHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(10))
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher)
            val size = dp(42)
            layoutParams = LinearLayout.LayoutParams(size, size)
        }
        row.addView(logo)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        col.addView(text("ARGENTUM", 17f, S_100, bold = true, tracking = 5f))
        col.addView(mono("BY PATOMODZX · TEAM MODZX", 6.5f, MINT).apply { letterSpacing = 0.18f; setPadding(0, dp(2), 0, 0) })
        row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        rootPill = pill(getString(R.string.root_checking), C_800, S_400)
        row.addView(rootPill)
        return row
    }

    private fun hairline(): View = View(this).apply {
        setBackgroundColor(Color.parseColor(C_700))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
    }

    // ═════════════════════════════════════════════════════════════
    // BOTTOM NAV — 5 pestañas con indicador
    // ═════════════════════════════════════════════════════════════
    private fun buildBottomNav(): View {
        val tabs = listOf("INICIO", "JUEGOS", "AR-IA", "AJUSTES", "REGISTRO")
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(6), dp(4), dp(6), dp(10))
            setBackgroundColor(Color.parseColor(C_850))
        }
        tabButtons = mutableListOf()
        tabBars = mutableListOf()
        for ((i, label) in tabs.withIndex()) {
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isClickable = true
                isFocusable = true
                setPadding(0, dp(6), 0, dp(2))
                setOnClickListener { selectTab(i) }
            }
            val t = mono(label, 8f, if (i == 0) MINT else S_500).apply { letterSpacing = 0.22f }
            val indicator = View(this).apply {
                setBackgroundColor(if (i == 0) Color.parseColor(MINT) else Color.TRANSPARENT)
                layoutParams = LinearLayout.LayoutParams(dp(26), dp(3)).apply { topMargin = dp(5) }
            }
            cell.addView(t)
            cell.addView(indicator)
            tabButtons += t
            tabBars += indicator
            bar.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        return bar
    }

    private fun selectTab(index: Int) {
        currentTab = index
        for ((i, page) in pages.withIndex()) page.visibility = if (i == index) View.VISIBLE else View.GONE
        for ((i, b) in tabButtons.withIndex()) b.setTextColor(Color.parseColor(if (i == index) MINT else S_500))
        for ((i, bar) in tabBars.withIndex()) bar.setBackgroundColor(if (i == index) Color.parseColor(MINT) else Color.TRANSPARENT)
        scrollView.scrollTo(0, 0)
        haptic()
    }

    // ═════════════════════════════════════════════════════════════
    // PÁGINA 1 · INICIO
    // ═════════════════════════════════════════════════════════════
    private fun buildPageInicio(): LinearLayout {
        val page = page()

        // Dispositivo
        val devCard = card()
        devCard.addView(eyebrow("TU DISPOSITIVO"))
        devCard.addView(text("${Build.MANUFACTURER} ${Build.MODEL}", 17f, S_100, bold = true).apply { setPadding(0, dp(2), 0, 0) })
        val ramMb = ramTotalMb()
        devCard.addView(mono("SoC ${Build.BOARD}  ·  Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})  ·  ${ramMb} MB RAM  ·  panel ${hz} Hz", 8f, S_400).apply { setPadding(0, dp(4), 0, dp(10)) })
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        chips.addView(chip("${hz} Hz detectados", MINT))
        chips.addView(chip("Android ${Build.VERSION.RELEASE}", S_400))
        chips.addView(chip("${ramMb / 1024} GB RAM", S_400))
        devCard.addView(chips)
        page.addView(devCard)

        // Índice Argentum
        val scoreCard = card()
        scoreCard.addView(eyebrow("ÍNDICE ARGENTUM"))
        indexView = text("96 400", 32f, S_100, bold = true).apply { setPadding(0, dp(4), 0, 0) }
        scoreCard.addView(indexView)
        boostView = mono("+0% vs fábrica", 9f, MINT).apply { setPadding(0, dp(2), 0, dp(10)) }
        scoreCard.addView(boostView)
        // barra de progreso slim
        val track = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor(C_700))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6))
        }
        indexBar = LinearLayout(this).apply { setBackgroundColor(Color.parseColor(MINT)) }
        track.addView(indexBar, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 8f))
        track.addView(View(this), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 120f))
        scoreCard.addView(track)
        page.addView(scoreCard)

        // CTA principal con animación de análisis
        val optimize = bigButton("⚡  OPTIMIZAR AHORA") { startOptimizeWithAnalysis() }
        page.addView(optimize)

        // Acciones rápidas
        val quick = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        quick.addView(outlineButton("MATAR PROCESOS") { killBackgroundNow() }, weightRow())
        quick.addView(spacer(dp(8), horizontal = true))
        quick.addView(outlineButton("LIBERAR CACHÉ") { quickShell("pm trim-caches 9999999999", "Caches liberadas") }, weightRow())
        page.addView(spacer(dp(10)))
        page.addView(quick)

        // Estado del motor — permiso WRITE_SECURE_SETTINGS
        val engineCard = card()
        engineCard.addView(eyebrow("ESTADO DEL MOTOR DE AJUSTES"))
        permStatus = mono(engineStatusText(), 8.5f, if (hasWriteSecureSettings()) MINT else AMBER).apply {
            setPadding(0, dp(6), 0, dp(10))
        }
        engineCard.addView(permStatus)
        if (!hasWriteSecureSettings()) {
            permActivate = outlineButton("ACTIVAR SIN ROOT — COPIAR 1 COMANDO ADB") { copyActivationCommand() }.apply {
                setTextColor(Color.parseColor(AMBER))
            }
            engineCard.addView(permActivate)
            permVerify = outlineButton("YA LO ACTIVÉ — VERIFICAR DE NUEVO") { refreshPermState() }.apply {
                setPadding(0, dp(6), 0, 0)
            }
            engineCard.addView(permVerify)
        } else {
            permActivate = outlineButton("MOTOR ACTIVADO ✓") {}.apply {
                isEnabled = false
                setTextColor(Color.parseColor(MINT))
            }
            engineCard.addView(permActivate)
        }
        page.addView(spacer(dp(2)))
        page.addView(engineCard)

        // Créditos + novedades
        val creditsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        creditsRow.addView(ghostButton("© PATOMODZX · TEAM MODZX") { showCredits() }, weightRow())
        creditsRow.addView(spacer(dp(8), horizontal = true))
        creditsRow.addView(ghostButton("NOVEDADES v1.2") { showChangelog() }, weightRow())
        page.addView(creditsRow)
        return page
    }

    // ═════════════════════════════════════════════════════════════
    // PÁGINA 2 · JUEGOS (Game Space)
    // ═════════════════════════════════════════════════════════════
    private fun buildPageJuegos(): LinearLayout {
        val page = page()

        val tip = card().apply { setBackgroundColor(Color.parseColor(C_800)) }
        tip.addView(eyebrow("CÓMO FUNCIONA"))
        tip.addView(text("Toca JUGAR para abrir el juego con tu perfil ya aplicado. Mantén pulsado un juego para configurar su resolución, FPS objetivo y resguardarlo antes de competir.", 10.5f, S_300).apply { setPadding(0, dp(4), 0, 0) })
        page.addView(tip)

        // Game Space + FPS + DND
        val spaceCard = card()
        spaceCard.addView(eyebrow("GAME SPACE · FLOTANTE"))
        spaceCard.addView(text("Rail lateral arrastrable sobre cualquier juego con perfil en vivo, kill instantáneo y resolución global. El overlay FPS es otra ventana, independiente.", 9.5f, S_400).apply { setPadding(0, dp(4), 0, dp(10)) })
        val overlayRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnGameSpace = outlineButton("GAME SPACE · OFF") { toggleGameSpace() }
        btnFps = outlineButton("FPS · OFF") { toggleFps() }
        overlayRow.addView(btnGameSpace, weightRow())
        overlayRow.addView(spacer(dp(8), horizontal = true))
        overlayRow.addView(btnFps, weightRow())
        spaceCard.addView(overlayRow)
        btnDnd = outlineButton("DND EN JUEGO · OFF — SILENCIO TOTAL") { toggleDndGame() }.apply {
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        spaceCard.addView(btnDnd.apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        })
        page.addView(spaceCard)

        // Resolución global con memoria por juego se aplica al lanzar (long-press)
        val resCard = card()
        resCard.addView(eyebrow("RESOLUCIÓN GLOBAL (wm size)"))
        resCard.addView(text("Más píxeles = menos FPS. En gama baja, 720p es la diferencia entre laguear y dominar. Reversible siempre.", 9.5f, S_400).apply { setPadding(0, dp(4), 0, dp(10)) })
        val resRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        resRow.addView(outlineButton("720p") { applyResolution("wm size 720x1600", "720p") }, weightRow())
        resRow.addView(spacer(dp(6), horizontal = true))
        resRow.addView(outlineButton("900p") { applyResolution("wm size 900x2000", "900p") }, weightRow())
        resRow.addView(spacer(dp(6), horizontal = true))
        resRow.addView(outlineButton("1080p") { applyResolution("wm size 1080x2400", "1080p") }, weightRow())
        resRow.addView(spacer(dp(6), horizontal = true))
        resRow.addView(outlineButton("RESET") { applyResolution("wm size reset", "nativa") }.apply {
            setTextColor(Color.parseColor(AMBER))
        }, weightRow())
        resCard.addView(resRow)
        page.addView(resCard)

        // Perfil: exportar/importar
        val shareRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        shareRow.addView(outlineButton("EXPORTAR PERFIL") { exportProfile() }, weightRow())
        shareRow.addView(spacer(dp(8), horizontal = true))
        shareRow.addView(outlineButton("IMPORTAR PERFIL") { importProfileDialog() }, weightRow())
        page.addView(shareRow)
        page.addView(spacer(dp(12)))

        // Juegos detectados
        page.addView(eyebrow("TUS JUEGOS INSTALADOS").apply { setPadding(dp(2), 0, 0, dp(6)) })
        var detected = 0
        for ((name, pkg) in GAMES) {
            if (!isPackageInstalled(pkg)) continue
            detected++
            page.addView(buildGameRow(name, pkg))
            page.addView(spacer(dp(8)))
        }
        if (detected == 0) {
            val empty = card()
            empty.addView(text("Ningún juego de la lista está instalado todavía. Instala Free Fire y vuelve: aparecerá aquí con su icono y podrás lanzarlo con un toque.", 10f, S_400))
            page.addView(empty)
        }
        return page
    }

    // ═════════════════════════════════════════════════════════════
    // PÁGINA 3 · AR-IA
    // ═════════════════════════════════════════════════════════════
    private fun buildPageAria(): LinearLayout {
        val page = page()

        val cardV = card()
        val persona = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher)
            val size = dp(46)
            layoutParams = LinearLayout.LayoutParams(size, size)
        }
        persona.addView(logo)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        col.addView(text("AR-IA 1.2", 15f, S_100, bold = true))
        col.addView(mono("EN LÍNEA · LOCAL · GRATIS", 7f, MINT).apply { letterSpacing = 0.2f })
        col.addView(mono("experta en tu teléfono · Free Fire · todo", 7.5f, S_500).apply { setPadding(0, dp(2), 0, 0) })
        persona.addView(col)
        cardV.addView(persona)
        cardV.addView(text("Soy tu asistente de bolsillo: batería que dura, almacenamiento lleno, apps que se cierran, Free Fire, CODM, PUBG… Pregúntame como le hablarías a un compa.", 10f, S_400).apply { setPadding(0, dp(10), 0, 0) })
        page.addView(cardV)

        // Temas sugeridos
        page.addView(eyebrow("TOCA UN TEMA").apply { setPadding(dp(2), dp(2), 0, dp(6)) })
        val grid = GridLayout(this).apply {
            columnCount = 2
            useDefaultMargins = false
        }
        val suggestions = listOf(
            "¿por qué se laguea?", "sens para mi celular", "ahorro de batería",
            "WhatsApp pesa mucho", "apps se cierran solas", "Free Fire vs MAX",
            "Do Not Disturb en juego", "¿cómo activo adb inalámbrico?",
            "mi teléfono se calienta", "contacto del creador",
        )
        for ((i, s) in suggestions.withIndex()) {
            val chipView = outlineButton(s.uppercase()) { askAria(s) }.apply { textSize = 7.5f; isAllCaps = false }
            grid.addView(chipView, GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(i % 2, 1, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        page.addView(grid)

        // Entrada + botón
        val inputRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val input = EditText(this).apply {
            setTextColor(Color.parseColor(S_200))
            setHintTextColor(Color.parseColor(S_500))
            hint = "Escribe tu pregunta…"
            textSize = 12f
            setBackgroundColor(Color.parseColor(C_800))
            setPadding(dp(14), dp(12), dp(14), dp(12))
            imeOptions = EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) { askAria(text.toString()); true } else false
            }
        }
        inputRow.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        inputRow.addView(spacer(dp(8), horizontal = true))
        val send = Button(this).apply {
            text = "➜"
            textSize = 17f
            setTextColor(Color.parseColor("#05281A"))
            setBackgroundResource(R.drawable.btn_mint)
            minWidth = dp(52); minHeight = dp(50)
            setOnClickListener { askAria(input.text.toString()) }
        }
        inputRow.addView(send)
        page.addView(inputRow.apply { setPadding(0, dp(2), 0, 0) })

        // Respuesta
        val answerCard = card().apply { setBackgroundColor(Color.parseColor("#0D1A13")) }
        answerCard.addView(eyebrow("AR-IA RESPONDE"))
        answerView = mono("…aquí verás la respuesta.", 9f, MINT).apply {
            setLineSpacing(4f, 1f)
            setPadding(0, dp(6), 0, 0)
        }
        val answerScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220))
        }
        answerScroll.addView(answerView)
        answerCard.addView(answerScroll)
        page.addView(answerCard)

        val talkRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        talkRow.addView(ghostButton("¿NO ES SUFICIENTE? HABLA CON PATOMODZX") { openWhatsApp() }, weightRow())
        page.addView(talkRow)
        return page
    }

    // ═════════════════════════════════════════════════════════════
    // PÁGINA 4 · AJUSTES
    // ═════════════════════════════════════════════════════════════
    private fun buildPageAjustes(): LinearLayout {
        val page = page()

        // Banner de permiso (el más importante de la app)
        val permCard = card().apply { setBackgroundResource(R.drawable.analysis_bg) }
        permCard.addView(eyebrow("SI LOS AJUSTES NO SE APLICAN, LEE ESTO"))
        permCard.addView(text(if (hasWriteSecureSettings())
            "Motor de ajustes ACTIVO ✓ — la app escribe directamente en SettingsProvider como lo haría adb. Sin root."
        else
            "Motor SIN ACTIVAR — la app guarda tus toques pero no puede escribir en Android todavía. Un único comando ADB lo arregla para siempre:", 10.5f, S_300).apply { setPadding(0, dp(6), 0, dp(10)) })
        if (!hasWriteSecureSettings()) {
            permCard.addView(mono("adb shell pm grant com.argentum.tuner android.permission.WRITE_SECURE_SETTINGS", 8f, AMBER).apply {
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(Color.parseColor("#1A1607"))
            })
            permCard.addView(spacer(dp(10)))
            permCard.addView(outlineButton("COPIAR EL COMANDO DE ACTIVACIÓN") { copyActivationCommand() }.apply {
                setTextColor(Color.parseColor(AMBER))
            })
            permCard.addView(spacer(dp(8)))
            permCard.addView(outlineButton("YA LO ACTIVÉ — VERIFICAR AHORA") { refreshPermState() })
        }
        page.addView(permCard)

        // Grupos de ajustes
        for ((groupTitle, dotColor, ids) in GROUPS) {
            page.addView(groupHeader(groupTitle, dotColor))
            for (id in ids) {
                val tweak = TWEAKS.first { it.id == id }
                page.addView(buildTweakRow(tweak))
                page.addView(spacer(dp(8)))
            }
        }

        // Acciones finales
        page.addView(spacer(dp(2)))
        val restore = outlineButton("RESTAURAR VALORES DE FÁBRICA", coral = true) { confirmRestore() }
        page.addView(restore)
        page.addView(mono("Todos los ajustes son reversibles. Nada toca particiones, bootloader ni módem.", 7.5f, S_500).apply { setPadding(dp(2), dp(10), dp(2), dp(4)) })
        return page
    }

    // ═════════════════════════════════════════════════════════════
    // PÁGINA 5 · REGISTRO
    // ═════════════════════════════════════════════════════════════
    private fun buildPageRegistro(): LinearLayout {
        val page = page()
        val cardV = card()
        cardV.addView(eyebrow("REGISTRO DEL SISTEMA"))
        logView = mono("", 8.5f, MINT).apply { setLineSpacing(3f, 1f) }
        val logScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(360))
        }
        logScroll.addView(logView)
        cardV.addView(logScroll)
        page.addView(cardV)

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(outlineButton("COPIAR REGISTRO") { copyLog() }, weightRow())
        row.addView(spacer(dp(8), horizontal = true))
        row.addView(outlineButton("BORRAR") { logView.text = ""; log("dim", "registro borrado") }, weightRow())
        page.addView(row)
        page.addView(spacer(dp(8)))
        page.addView(outlineButton("RESTAURAR VALORES DE FÁBRICA", coral = true) { confirmRestore() })
        page.addView(spacer(dp(12)))
        page.addView(mono("ARGENTUM 1.2 · © PatoModzX · Team ModzX\nProcesos ejecutados: su / settings (tu activación) · codename appapply.", 7f, S_500).apply { setPadding(dp(2), 0, dp(2), dp(8)) })
        return page
    }

    // ═════════════════════════════════════════════════════════════
    // Tarjeta de ajuste con interruptor estilo ARGENTUM
    // ═════════════════════════════════════════════════════════════
    private fun buildTweakRow(tweak: Tweak): LinearLayout {
        val cardV = card()
        tweakCards[tweak.id] = cardV
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }

        val textCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(text(tweak.title, 11.5f, S_100, bold = true))
        textCol.addView(text(tweak.desc, 8.5f, S_400).apply { setPadding(0, dp(2), 0, dp(5)) })
        textCol.addView(mono(tweak.onCmds(hz).first(), 6.5f, S_500).apply { maxLines = 2 })
        val metaRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        metaRow.addView(dot(riskColor(tweak.risk)))
        metaRow.addView(mono(" ${tweak.risk} · +${tweak.boost}% índice", 6.5f, riskColor(tweak.risk)).apply { setPadding(dp(3), 0, 0, 0) })
        textCol.addView(metaRow)
        row.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val sw = Switch(this)
        styleSwitch(sw)
        sw.isChecked = prefs.getBoolean("tw_${tweak.id}", false)
        switches[tweak.id] = sw
        sw.setOnCheckedChangeListener { _, isChecked ->
            if (suppressListeners || !uiReady) return@setOnCheckedChangeListener
            onToggle(tweak, isChecked)
        }
        row.addView(sw)
        cardV.addView(row)
        refreshTweakCardState(tweak.id, sw.isChecked)
        return cardV
    }

    private fun refreshTweakCardState(id: String, on: Boolean) {
        tweakCards[id]?.setBackgroundResource(if (on) R.drawable.card_active else R.drawable.card)
    }

    private fun styleSwitch(sw: Switch) {
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        sw.thumbTintList = ColorStateList(states, intArrayOf(Color.parseColor(MINT), Color.parseColor(S_400)))
        sw.trackTintList = ColorStateList(states, intArrayOf(Color.parseColor("#3A5F4C"), Color.parseColor(C_600)))
    }

    // ═════════════════════════════════════════════════════════════
    // Motor de aplicación de ajustes — con permiso o root o staging
    // ═════════════════════════════════════════════════════════════
    private fun hasWriteSecureSettings(): Boolean =
        checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun engineStatusText(): String = if (hasWriteSecureSettings())
        "WRITE_SECURE_SETTINGS ✓  ·  motor ACTIVO (escribe como adb)\nROOT: ${if (rootGranted) "concedido (uid=0)" else "sin root — innecesario"}"
    else
        "WRITE_SECURE_SETTINGS ✗  ·  motor INACTIVO\nROOT: ${if (rootGranted) "concedido (uid=0)" else "no disponible — activa el 1 comando ADB"}"

    private fun refreshPermState() {
        permStatus.text = engineStatusText()
        permStatus.setTextColor(Color.parseColor(if (hasWriteSecureSettings()) MINT else AMBER))
        log(if (hasWriteSecureSettings()) "ok" else "warn",
            if (hasWriteSecureSettings()) "Motor verificado: WRITE_SECURE_SETTINGS concedido ✓" else "Motor sigue inactivo — ¿corriste el comando adb?")
        haptic()
    }

    private fun copyActivationCommand() {
        copyToClipboard(
            "adb shell pm grant com.argentum.tuner android.permission.WRITE_SECURE_SETTINGS",
            "COMANDO ADB copiado — pégalo en tu PC o Termux con adb"
        )
        haptic()
    }

    private fun showActivationHintOnce() {
        prefs.edit().putBoolean("activation_dialog_seen", true).apply()
        AlertDialog.Builder(this)
            .setTitle("FALTA 1 COMANDO ADB")
            .setMessage("Android no deja que una app escriba ajustes sin permiso o sin root. Activa el motor UNA sola vez:\n\n" +
                "adb shell pm grant com.argentum.tuner android.permission.WRITE_SECURE_SETTINGS\n\n" +
                "Conéctalo por cable o usa depuración inalámbrica, pégalo y pulsa VERIFICAR. Después la app aplica TODO de verdad, para siempre.")
            .setPositiveButton("COPIAR COMANDO") { d, _ -> d.dismiss(); copyActivationCommand() }
            .setNegativeButton("ENTENDIDO") { d, _ -> d.dismiss() }
            .show()
    }

    private fun runOrStash(cmds: List<String>, label: String) {
        log("cmd", "── $label")
        executor.execute {
            val root = rootGranted
            val perm = hasWriteSecureSettings()
            var ok = 0
            for (c in cmds) {
                val result = when {
                    root -> runSu(c)
                    ShizukuBridge.isReady() -> runShellDirect(c)
                    else -> runShellDirect(c) // fallback explícito: solo funciona si Android ya concedió el permiso
                }
                if (result.first) ok++ else log("err", "  ↳ ${result.second.take(130)}")
            }
            post {
                log(if (ok == cmds.size) "ok" else "warn", "$label · $ok/${cmds.size} comandos OK")
                if (ok == 0 && !perm && !root && !prefs.getBoolean("activation_dialog_seen", false)) {
                    showActivationHintOnce()
                }
            }
        }
    }

    private fun runShellDirect(cmd: String): Pair<Boolean, String> {
        if (ShizukuBridge.isReady()) {
            val out = ShizukuBridge.exec(cmd)
            return Pair(!out.startsWith("ERROR:") && !out.contains("Permission denied", ignoreCase = true), out)
        }
        return try {
            val proc = ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start()
            val out = BufferedReader(InputStreamReader(proc.inputStream)).readText()
            val done = proc.waitFor(4, TimeUnit.SECONDS)
            if (!done) { proc.destroy(); Pair(false, "timeout (4s)") }
            else Pair(proc.exitValue() == 0, out.trim())
        } catch (e: Exception) {
            Pair(false, e.message ?: "excepción")
        }
    }

    private fun runSu(cmd: String): Pair<Boolean, String> {
        return try {
            val proc = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
            val out = BufferedReader(InputStreamReader(proc.inputStream)).readText()
            val done = proc.waitFor(4, TimeUnit.SECONDS)
            if (!done) { proc.destroy(); Pair(false, "timeout (4s)") }
            else Pair(proc.exitValue() == 0, out.trim())
        } catch (e: Exception) {
            Pair(false, e.message ?: "excepción")
        }
    }

    private fun killBackgroundNow() {
        haptic()
        log("cmd", "killBackgroundProcesses (${KILLABLE.size} paquetes frecuentes)")
        executor.execute {
            var n = 0
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            for (pkg in KILLABLE) {
                try { am.killBackgroundProcesses(pkg); n++ } catch (_: Exception) {}
            }
            // además: barrido real si hay root
            val su = if (rootGranted) runSu("am kill-all").first else false
            post {
                log("ok", "Procesos terminados en $n paquetes (+ am kill-all ${if (su) "OK" else "sin root: omitido"})")
                sessionBoost = (sessionBoost + 8).coerceAtMost(48)
                updateIndex()
                haptic(true)
            }
        }
    }

    private fun checkRootInternal() {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/system/sd/xbin/su")
        var granted = paths.any { java.io.File(it).exists() }
        if (granted) {
            val r = runSu("id")
            granted = r.first && r.second.contains("uid=0")
        }
        rootGranted = granted
        post {
            rootPill.text = if (granted) getString(R.string.root_granted) else getString(R.string.root_absent)
            rootPill.setTextColor(Color.parseColor(if (granted) MINT else S_400))
            log(if (granted) "ok" else "warn",
                if (granted) "root: concedido (uid=0)" else "root: no disponible — el motor usa WRITE_SECURE_SETTINGS si lo activaste")
            refreshPermState()
        }
    }

    // ═════════════════════════════════════════════════════════════
    // Análisis animado + aplicación del perfil
    // ═════════════════════════════════════════════════════════════
    private fun startOptimizeWithAnalysis() {
        haptic()
        AnalysisOverlay.show(this) {
            applyOptimizeNow()
        }
    }

    private fun applyOptimizeNow() {
        log("cmd", "argentum optimize --full")
        suppressListeners = true
        for (id in OPTIMIZE_IDS) {
            switches[id]?.isChecked = true
            prefs.edit().putBoolean("tw_$id", true).apply()
        }
        suppressListeners = false
        updateAllTweakCards()
        val cmds = OPTIMIZE_IDS.flatMap { id -> TWEAKS.first { it.id == id }.onCmds(hz) }.toMutableList()
        cmds += if (ramTotalMb() >= 4096) "settings put global activity_manager_constants max_cached_processes=64"
                else "settings put global activity_manager_constants max_cached_processes=32"
        runOrStash(cmds, "Optimización completa (${cmds.size} comandos)")
        updateIndex()
        haptic(true)
        chime()
    }

    private fun confirmRestore() {
        AlertDialog.Builder(this)
            .setTitle("RESTAURAR VALORES DE FÁBRICA")
            .setMessage("Todo vuelve a los valores originales de Android, incluido wm size reset.")
            .setPositiveButton("RESTAURAR") { d, _ ->
                d.dismiss()
                suppressListeners = true
                for ((id, sw) in switches) { sw.isChecked = false; prefs.edit().putBoolean("tw_$id", false).apply() }
                suppressListeners = false
                updateAllTweakCards()
                sessionBoost = 0
                runOrStash(REVERT_ALL, "Valores de fábrica restaurados")
                updateIndex()
                haptic(true)
            }
            .setNegativeButton("CANCELAR") { d, _ -> d.dismiss() }
            .show()
    }

    private fun onToggle(tweak: Tweak, isChecked: Boolean) {
        if (tweak.id == "anim_fast" && isChecked) uncheckSilently("anim_off")
        if (tweak.id == "anim_off" && isChecked) uncheckSilently("anim_fast")
        prefs.edit().putBoolean("tw_${tweak.id}", isChecked).apply()
        refreshTweakCardState(tweak.id, isChecked)
        val cmds = if (isChecked) tweak.onCmds(hz) else tweak.offCmds(hz)
        runOrStash(cmds, if (isChecked) "${tweak.title} → ACTIVADO" else "${tweak.title} → restaurado")
        updateIndex()
        haptic()
    }

    private fun uncheckSilently(id: String) {
        suppressListeners = true
        switches[id]?.isChecked = false
        prefs.edit().putBoolean("tw_$id", false).apply()
        suppressListeners = false
        refreshTweakCardState(id, false)
    }

    private fun updateAllTweakCards() {
        for ((id, sw) in switches) refreshTweakCardState(id, sw.isChecked)
    }

    private fun quickShell(cmd: String, okLabel: String) {
        log("cmd", "$ $cmd")
        executor.execute {
            val result = if (rootGranted) runSu(cmd) else runShellDirect(cmd)
            post {
                if (result.first) {
                    log("ok", "$okLabel · exit 0")
                    sessionBoost = (sessionBoost + 4).coerceAtMost(48)
                    updateIndex()
                    haptic()
                } else {
                    log("err", "$okLabel · ${result.second.take(100)}")
                }
            }
        }
    }

    private fun updateIndex() {
        val base = 96_400L
        val pct = boostPct().coerceAtMost(150)
        val index = base + (base * pct / 100)
        indexView.text = String.format("%,d", index).replace(',', ' ')
        boostView.text = "+$pct% vs fábrica"
        // ajusta la barra (128 = tope visual)
        val w = pct.coerceAtMost(128).toFloat()
        indexBar.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, w)
        indexBar.requestLayout()
    }

    private fun restorePersistedState() {
        updateIndex()
        updateAllTweakCards()
    }

    private fun boostPct(): Int {
        var sum = sessionBoost
        for ((id, sw) in switches) if (sw.isChecked) sum += TWEAKS.firstOrNull { it.id == id }?.boost ?: 0
        return sum
    }

    private fun ramTotalMb(): Long {
        return try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            mi.totalMem / (1024L * 1024L)
        } catch (e: Exception) { 2048L }
    }

    private fun detectMaxHz(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= 23) {
                @Suppress("DEPRECATION")
                val modes = windowManager.defaultDisplay.supportedModes
                (modes?.maxOfOrNull { it.refreshRate } ?: 60f).toInt().coerceIn(60, 360)
            } else 60
        } catch (e: Exception) { 60 }
    }

    // ═════════════════════════════════════════════════════════════
    // Juegos — instalar, lanzar, configurar
    // ═════════════════════════════════════════════════════════════
    private fun isPackageInstalled(pkg: String): Boolean = try {
        packageManager.getPackageInfo(pkg, 0); true
    } catch (e: Exception) { false }

    private fun buildGameRow(name: String, pkg: String): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.card)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val icon = ImageView(this).apply {
            try { setImageDrawable(packageManager.getApplicationIcon(pkg)) } catch (_: Exception) {}
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
        }
        row.addView(icon)
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, dp(8), 0)
        }
        info.addView(text(name, 11.5f, S_100, bold = true))
        info.addView(mono("tocar = jugar · mantener = configurar", 6.5f, S_500).apply { setPadding(0, dp(2), 0, 0) })
        row.addView(info, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val play = Button(this).apply {
            text = "JUGAR"
            textSize = 8.5f
            isAllCaps = true
            setTextColor(Color.parseColor("#05281A"))
            typeface = Typeface.create(typeface, Typeface.BOLD)
            setBackgroundResource(R.drawable.btn_mint)
            setOnClickListener { launchGame(pkg, name) }
        }
        row.addView(play)
        row.setOnLongClickListener { gameConfigDialog(name, pkg); true }
        return row
    }

    private fun launchGame(pkg: String, name: String) {
        haptic()
        try {
            prefs.getString("res_$pkg", null)?.let { saved ->
                if (saved != "wm size reset") runOrStash(listOf(saved), "Resolución guardada para $name")
            }
            val intent = packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                log("ok", "Abrindo $name (perfil: ${perfSummary()})")
                startActivity(intent)
            } else {
                log("err", "$name: no se pudo lanzar")
            }
        } catch (e: Exception) {
            log("err", "$name: ${e.message}")
        }
    }

    private fun perfSummary(): String = when {
        switches["anim_off"]?.isChecked == true -> "EXTREMO"
        switches["perf_mode"]?.isChecked == true -> "RENDIMIENTO"
        else -> "EQUILIBRADO"
    }

    private fun applyResolution(cmd: String, label: String) {
        haptic()
        runOrStash(listOf(cmd), "Resolución global → $label (wm size)")
    }

    private fun gameConfigDialog(name: String, pkg: String) {
        haptic(true)
        val options = arrayOf(
            "720p — máxima fluidez en gama baja",
            "900p — equilibrio perfecto",
            "1080p — máxima claridad",
            "Resolución nativa (reset)",
            "Aplicar EXTREMO y jugar",
        )
        AlertDialog.Builder(this)
            .setTitle(name)
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> { prefs.edit().putString("res_$pkg", "wm size 720x1600").apply(); applyResolution("wm size 720x1600", "720p") }
                    1 -> { prefs.edit().putString("res_$pkg", "wm size 900x2000").apply(); applyResolution("wm size 900x2000", "900p") }
                    2 -> { prefs.edit().putString("res_$pkg", "wm size 1080x2400").apply(); applyResolution("wm size 1080x2400", "1080p") }
                    3 -> { prefs.edit().remove("res_$pkg").apply(); applyResolution("wm size reset", "nativa") }
                    4 -> { startOptimizeWithAnalysis(); launchGame(pkg, name) }
                }
                dialog.dismiss()
            }
            .setNegativeButton("CERRAR") { d, _ -> d.dismiss() }
            .show()
    }

    private fun toggleGameSpace() {
        if (!ensureOverlayPermission("Game Space")) return
        val intent = Intent(this, GameSpaceService::class.java)
        gameSpaceActive = !gameSpaceActive
        if (gameSpaceActive) {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
            btnGameSpace.text = "GAME SPACE · ON"
            btnGameSpace.setTextColor(Color.parseColor(MINT))
            log("ok", "Game Space activo — rail arrastrable sobre tus juegos")
        } else {
            stopService(intent)
            btnGameSpace.text = "GAME SPACE · OFF"
            btnGameSpace.setTextColor(Color.parseColor(S_200))
            log("dim", "Game Space desactivado")
        }
        haptic()
    }

    private fun toggleFps() {
        if (!ensureOverlayPermission("Overlay FPS")) return
        val intent = Intent(this, FpsOverlayService::class.java)
        fpsActive = !fpsActive
        if (fpsActive) {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
            btnFps.text = "FPS · ON"
            btnFps.setTextColor(Color.parseColor(MINT))
            log("ok", "Overlay FPS activo (Choreographer)")
        } else {
            stopService(intent)
            btnFps.text = "FPS · OFF"
            btnFps.setTextColor(Color.parseColor(S_200))
            log("dim", "Overlay FPS detenido")
        }
        haptic()
    }

    private fun ensureOverlayPermission(what: String): Boolean {
        if (Settings.canDrawOverlays(this)) return true
        log("warn", "$what: falta permiso de superposición — redirigiendo a Ajustes…")
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } catch (e: Exception) {
            log("err", "No se pudo abrir Ajustes de superposición")
        }
        return false
    }

    private fun toggleDndGame() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            log("warn", "DND: concede acceso a «No molestar» y vuelve a tocar")
            try { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
            catch (e: Exception) { log("err", "No se pudo abrir Ajustes de No molestar") }
            return
        }
        dndActive = !dndActive
        nm.setInterruptionFilter(
            if (dndActive) NotificationManager.INTERRUPTION_FILTER_NONE
            else NotificationManager.INTERRUPTION_FILTER_ALL
        )
        btnDnd.text = if (dndActive) "DND EN JUEGO · ON — SILENCIO TOTAL" else "DND EN JUEGO · OFF"
        btnDnd.setTextColor(Color.parseColor(if (dndActive) MINT else S_200))
        log(if (dndActive) "ok" else "dim",
            if (dndActive) "DND activo — cero notificaciones hasta que lo apagues" else "DND desactivado")
        haptic()
    }

    private fun exportProfile() {
        haptic()
        val obj = org.json.JSONObject()
        for (t in TWEAKS) obj.put(t.id, prefs.getBoolean("tw_${t.id}", false))
        obj.put("_v", 1)
        val b64 = android.util.Base64.encodeToString(obj.toString().toByteArray(), android.util.Base64.NO_WRAP)
        copyToClipboard(b64, "PERFIL EXPORTADO — pégalo en IMPORTAR de otro celular")
    }

    private fun importProfileDialog() {
        val input = EditText(this).apply {
            setTextColor(Color.parseColor(S_200))
            setHintTextColor(Color.parseColor(S_500))
            hint = "pega aquí el perfil base64"
            setBackgroundColor(Color.parseColor(C_800))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            isSingleLine = true
        }
        AlertDialog.Builder(this)
            .setTitle("IMPORTAR PERFIL")
            .setView(input)
            .setPositiveButton("IMPORTAR") { d, _ ->
                d.dismiss()
                try {
                    val raw = String(android.util.Base64.decode(input.text.toString().trim(), android.util.Base64.DEFAULT))
                    val obj = org.json.JSONObject(raw)
                    suppressListeners = true
                    var applied = 0
                    for (t in TWEAKS) {
                        if (!obj.has(t.id)) continue
                        val on = obj.getBoolean(t.id)
                        switches[t.id]?.isChecked = on
                        prefs.edit().putBoolean("tw_${t.id}", on).apply()
                        if (on) applied++
                    }
                    suppressListeners = false
                    updateAllTweakCards()
                    updateIndex()
                    log("ok", "Perfil importado · $applied ajustes activos")
                    haptic(true)
                } catch (e: Exception) {
                    log("err", "Perfil inválido — ¿copiaste el texto completo?")
                }
            }
            .setNegativeButton("CANCELAR") { d, _ -> d.dismiss() }
            .show()
    }

    // ═════════════════════════════════════════════════════════════
    // AR-IA local — experta más abierta: teléfono, juegos, vida digital
    // ═════════════════════════════════════════════════════════════
    private fun askAria(raw: String) {
        val q = raw.trim().lowercase()
        if (q.isEmpty()) return
        answerView.text = ariaAnswer(q)
        log("cmd", "ar-ia › $raw")
        haptic()
    }

    private fun ariaAnswer(q: String): String = when {
        q.contains("lag") || q.contains("laguea") || q.contains("lento") || q.contains("se queda") ->
            "PLAN ANTI-LAG (en orden):\n1. Perfil EXTREMO antes de jugar.\n2. JUEGOS → MATAR PROCESOS.\n3. 720p global mientras juegas (wm size reset al salir).\n4. Free Fire en calidad NORMAL/SUAVE + 60 FPS.\n5. WiFi 5 GHz mejor que datos. Cierra Discord/Spotify.\n6. Si pasa de 42 °C → thermal throttling: quita la funda, baja brillo, descansa 10 min."
        q.contains("sens") || q.contains("mira") || q.contains("apunt") ->
            "BASE 0-200 PARA PARTIR (ajusta en Entrenamiento):\nGeneral 165 · Punto rojo 155 · Mira 2x 140 · Mira 4x 116 · AWM 70 · Cámara 100 · Botón disparo 40.\nGama baja (2 GB): sube Punto rojo a 155-160 y baja General 10.\nGama alta (8 GB+): General 178-190 y aprieta la 4x a 128-140.\nConfig: Free Fire → Ajustes → Sensibilidad."
        q.contains("botón") || q.contains("boton") || q.contains("disparo") || q.contains("fire button") ->
            "BOTÓN DE DISPARO:\n· 2 GB / 60 Hz → 44-46\n· 4-6 GB / 60-90 Hz → 36-40\n· 8 GB+ / 90-144 Hz → 30-34\nBotón FIJO, nunca adaptativo. Pulgar derecho siempre sobre él en combate cercano."
        q.contains("max") && q.contains("free") ->
            "FREE FIRE vs MAX:\nMismo juego, misma cuenta, mismo matchmaking.\nGama baja: juega FF normal (menos RAM y GPU, más FPS estables).\nGama alta: MAX, pero con los filtros HD DESACTIVADOS (cuestan más que los gráficos del juego)."
        q.contains("codm") || q.contains("call of duty") ->
            "CODM:\n· Multijugador: 90 FPS si tu panel lo da; si no, 60 estables > 90 inestables.\n· BR: calidad Baja + FPS Alto es el punto competitivo.\n· Sensitividad: empieza en 6 de 10; subes 1 punto por semana hasta que se sienta tu mira.\n· Aquí ARGENTUM también ayuda: perfil RENDIMIENTO + 720p."
        q.contains("pubg") ->
            "PUBG MOBILE:\n· Suave + Ultra HDR no existe: usa Suave + Extremo/Ultra FPS.\n· Si tu Android cierra el juego solo: es thermal/RAM. Perfil EQUILIBRADO + cierra apps + 720p.\n· Anti-aliasing OFF siempre en gama baja/media."
        q.contains("mobile legends") || q.contains("mlbb") || q.contains("moba") ->
            "MOBILE LEGENDS / WILD RIFT:\n· Prioriza FPS y latencia, no gráficos: HFR mode ON.\n· Game Space con KILL antes de entrar a clasificatoria.\n· No juegues con batería <20%: el ahorro de energía recorta la CPU justo donde duele."
        q.contains("bater") || q.contains("descarga") || q.contains("duración") || q.contains("ahorra") ->
            "AHORRO DE BATERÍA REAL:\n1. Brillo automático o al 50-60% — el panel es el mayor culpable.\n2. wifi_scan_always_enabled=0 (ya lo pone el perfil).\n3. Cierra apps de red en segundo plano (WhatsApp/Facebook drenan).\n4. Ahorro de energía SÍ cuando no juegues; NO en partida (recorta CPU).\n5. Si la batería se hincha o llega a 100 °C: a servicio, no la fuerces."
        q.contains("whatsapp") || q.contains("mensaje") ->
            "¿WHATSAPP PESA?\nAjustes → Almacenamiento → WhatsApp → Borrar caché (jamás 'Borrar datos' o pierdes chats sin backup).\nLos videos reenviados son el 80% del peso. En la app: Menú → Almacenamiento y datos → Administrar almacenamiento → Orden por tamaño + Borrar todo."
        q.contains("cerrando") || q.contains("crash") || q.contains("se cierra") || q.contains("detenido") ->
            "APPS QUE SE CIERRAN SOLAS:\n1. Borra la caché de esa app (Ajustes → Apps → la app → Almacenamiento → Borrar caché).\n2. Libera RAM: JUEGOS → MATAR PROCESOS o cierra desde recientes.\n3. Actualiza la app y reinicia el teléfono (sí, de verdad funciona).\n4. Si es tras una actualización del sistema: borra caché de Sistema WebView en Ajustes → Apps."
        q.contains("almacen") || q.contains("espacio") || q.contains("llena") || q.contains("llena el") ->
            "ALMACENAMIENTO LLENO:\n1. Ajustes → Almacenamiento → REVISAR: fotos duplicadas y memes de grupos.\n2. WhatsApp: arma el 80% del problema — ver mi respuesta sobre WhatsApp.\n3. pm trim-caches (LIBERAR CACHÉ en CPU) recorta el caché de TODAS las apps de golpe.\n4. Archivos grandes sin usar: videos 4K del 2023, descargas, APKs instalados ya.\n5. SD: mueve fotos/videos, no apps (lento y se corrompe)."
        q.contains("calienta") || q.contains("temperatura") || q.contains("caliente") ->
            "CALOR = ENEMIGO #1:\n· Funda fuera mientras juegas.\n· Brillo al 50-60%.\n· Carga mientras juegas = doble calor. Si puedes, no lo hagas.\n· Thermal Guard ya te avisa a 38 °C; a 42+ tu SoC se protege solo y pierdes más FPS de los que ganaste.\n· Si se calienta en REPOSO: revisa qué app está despierta (Ajustes → Batería → uso por app)."
        q.contains("wifi") && q.contains("laguea") ->
            "PING ALTO PERO TU NET ESTÁ BIEN:\n· Es thermal o RAM, no red. Plan anti-lag primero.\n· Si el ping salta a 300+: WiFi 2.4 GHz saturado. Cambia a 5 GHz o datos.\n· Router lejos/paredes: el ping se condena."
        q.contains("bluetooth") -> 
            "BLUETOOTH:\n· Se desconecta solo = batería del accesorio baja o interferencia 2.4 GHz (WiFi + microondas + bluetooth juntos).\n· Borra el dispositivo emparejado y vuelve a emparejar: arregla el 90% de los fantasmas.\n· Sonido entrecortado: prioriza el códec AAC/aptX si tu audífono lo soporta (Ajustes → Bluetooth → engrane → códec)."
        q.contains("cámara") || q.contains("foto") ->
            "CÁMARA:\n· Fotos borrosas en movimiento: toca para enfocar y baja la exposición un punto (desliza el sol).\n· Fotos oscuras de noche: activa Night mode, no el flash (ciega al sujeto).\n· Videos temblosos: usa estabilización 1080p60, no 4K (pesa el doble y tiembla igual sin gimbal)."
        q.contains("actuali") && (q.contains("android") || q.contains("sistema")) ->
            "ACTUALIZAR ANDROID:\n· Hazlo SIEMPRE con >50% batería y WiFi: un corte a la mitad = teléfono brickeado.\n· Antes: backup de fotos/contactos.\n· Después de actualizar: apps extrañas → borra caché del WebView + reinicia.\n· ¿Tu modelo ya no recibe updates? Considera una ROM comunitaria SOLO si sabes lo que haces — hay riesgo real de perder IMEI/cámara."
        q.contains("privacid") || q.contains("permisos") ->
            "PERMISOS SIN MIEDO:\n· Ajustes → Privacidad → Gestor de permisos → toca cualquier permiso (micrófono/ubicación) y revoca apps que no lo necesitan.\n· Fotos de ubicación fuera de foto: deshabilita 'Etiquetado de ubicación' en la cámara.\n· Publicidad: Ajustes → Google → Anuncios → inhabilitar personalización."
        q.contains("root") || q.contains("shizuku") || q.contains("adb") ->
            "MODOS DE ELEVAR ARGENTUM:\n1) SIN ROOT (recomendado): 1 comando → adb shell pm grant com.argentum.tuner android.permission.WRITE_SECURE_SETTINGS (copia desde ESTADO DEL MOTOR).\n2) SHIZUKU: puente gratuito, ejecuta con permiso de shell sin root.\n3) ROOT: acceso total vía su — ARGENTUM lo detecta solo.\nNada de aquí desbloquea bootloader ni toca particiones."
        q.contains("shizuku") ->
            "SHIZUKU:\nApp gratuita (Play Store / F-Droid) que da permisos de shell sin root. Ábrela, sigue los 3 pasos (inalámbrico o cable) y ARGENTUM lo detecta solo. https://shizuku.rikka.app"
        q.contains("contacto") || q.contains("creador") || q.contains("soporte") ->
            "EQUIPO DIRECTO:\nPatoModzX (creador): wa.me/523326096546\nDacenaModzX (admin): wa.me/527443581230\nReporta bugs con una captura del REGISTRO + modelo del teléfono."
        q.contains("hola") || q.contains("buenas") ->
            "¡Buenas! Soy AR-IA 1.2, la asistente de ARGENTUM. Pregúntame por lag, sensibilidades, batería, almacenamiento, Free Fire, CODM, WhatsApp… o toca un tema de arriba."
        q.contains("gracias") ->
            "Para eso estoy. Y si ARGENTUM te cambió el juego, comparte el APK original con tus cuates — sin re-empaquetar, ¿va?"
        q.contains("quien eres") || q.contains("eres una ia") ->
            "Soy AR-IA 1.2: asistente experta de ARGENTUM, creada por PatoModzX y Team ModzX. Corro 100% en tu teléfono — sin nube, sin suscripción, sin espiarte. Sé de teléfonos en general y de Free Fire/CODM/PUBG en particular."
        else ->
            "Eso no es de mi materia exacta, pero intento: te pasa por apps que se cierran (borra caché), teléfono lento (plan anti-lag), WhatsApp pesado, batería corta, o Free Fire. Toca un tema arriba o escribe: «lag», «sens», «almacenamiento», «calienta», «CODM»… Si prefieres un humano: wa.me/523326096546"
    }

    // ═════════════════════════════════════════════════════════════
    // Utilidades varios: créditos, novedades, thermal, chime, hápticos
    // ═════════════════════════════════════════════════════════════
    private fun showCredits() {
        AlertDialog.Builder(this)
            .setTitle("ARGENTUM 1.2 · PatoModzX Edition")
            .setMessage(
                "© 2026 PatoModzX · Team ModzX\nTodos los derechos reservados.\n\n" +
                "Creador: PatoModzX\n  wa.me/523326096546\n" +
                "Administrador: DacenaModzX\n  wa.me/527443581230\n\n" +
                "Free Fire es marca de Garena. ARGENTUM no está afiliado a Garena ni a Google LLC."
            )
            .setPositiveButton("ABRIR WHATSAPP") { d, _ -> d.dismiss(); openWhatsApp() }
            .setNegativeButton("CERRAR") { d, _ -> d.dismiss() }
            .show()
    }

    private fun openWhatsApp() {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/523326096546"))) }
        catch (e: Exception) { log("err", "No se pudo abrir WhatsApp") }
    }

    private fun showChangelog() {
        AlertDialog.Builder(this)
            .setTitle("NOVEDADES · v1.2")
            .setMessage(
                "v1.2 — La app por fin se ve como la web\n\n" +
                "• Navegación por pestañas: INICIO · JUEGOS · AR-IA · AJUSTES · REGISTRO\n" +
                "• Paleta plata/carbono + menta, tarjetas activas iluminadas\n" +
                "• Motor REAL: WRITE_SECURE_SETTINGS (sin root, 1 comando ADB)\n" +
                "• Animación «optimizando tu dispositivo» con anillo giratorio\n" +
                "• Switches tintados, overlay Game Space redondeado gamer\n" +
                "• AR-IA 1.2: más temas (batería, almacenamiento, WhatsApp, CODM, PUBG…)\n" +
                "• Matar procesos vía API del sistema sin root\n" +
                "v1.1 — DND en juego · Export/Import perfil · Thermal Guard\n" +
                "v1.0 — Game Space · overlay FPS real · AR-IA local"
            )
            .setPositiveButton("A JUGAR") { d, _ -> d.dismiss() }
            .show()
    }

    private fun thermalTick() {
        if (!thermalGuard || !uiReady) return
        val sticky = try {
            @Suppress("DEPRECATION")
            registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (e: Exception) { null }
        val tempC = ((sticky?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f)
        val now = System.currentTimeMillis()
        if (tempC >= 38.0f && now - lastThermalWarn > 5 * 60_000L) {
            lastThermalWarn = now
            log("warn", "Thermal Guard: ${"%.1f".format(tempC)}°C — baja EXTREMO si el juego se cierra solo")
            if (switches["anim_off"]?.isChecked == true) {
                switches["anim_fast"]?.let { it.isChecked = true }
                log("ok", "Thermal Guard: 0.0 → 0.5× aplicado")
            }
        }
    }

    private fun haptic(heavy: Boolean = false) {
        try {
            val v = getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(android.os.VibrationEffect.createOneShot(if (heavy) 45L else 20L, if (heavy) 180 else 90))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(if (heavy) 45L else 20L)
            }
        } catch (_: Exception) { }
    }

    private fun chime() {
        try {
            ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 70)
                .startTone(ToneGenerator.TONE_PROP_ACK, 160)
        } catch (_: Exception) { }
    }

    private fun copyLog() {
        val text = if (::logView.isInitialized) logView.text?.toString() ?: "" else ""
        copyToClipboard(text, "Registro copiado al portapapeles")
    }

    private fun copyToClipboard(text: String, label: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("argentum", text))
        log("ok", label)
    }

    // ═════════════════════════════════════════════════════════════
    // Helpers de UI
    // ═════════════════════════════════════════════════════════════
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun page(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(14), dp(10))
    }

    private fun eyebrow(s: String): TextView = mono(s, 8f, S_500).apply {
        letterSpacing = 0.26f
        setPadding(dp(2), 0, 0, dp(2))
    }

    private fun groupHeader(title: String, dotColor: String): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(dot(dotColor))
        row.addView(eyebrow(title).apply { setPadding(dp(6), dp(6), 0, dp(6)) })
        return row
    }

    private fun dot(color: String): View = View(this).apply {
        background = oval(color)
        layoutParams = LinearLayout.LayoutParams(dp(7), dp(7))
    }

    private fun oval(color: String): android.graphics.drawable.Drawable {
        val d = android.graphics.drawable.GradientDrawable()
        d.shape = android.graphics.drawable.GradientDrawable.OVAL
        d.setColor(Color.parseColor(color))
        return d
    }

    private fun chip(label: String, color: String): TextView = mono(" $label ", 7f, color).apply {
        setPadding(dp(9), dp(5), dp(9), dp(5))
        background = pillDrawable(C_750)
        setPadding(dp(10), dp(5), dp(10), dp(5))
        // chips separados
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
        layoutParams = lp
    }

    private fun pillDrawable(color: String): android.graphics.drawable.Drawable {
        val d = android.graphics.drawable.GradientDrawable()
        d.cornerRadius = dp(999).toFloat()
        d.setColor(Color.parseColor(color))
        return d
    }

    private fun pill(s: String, bg: String, fg: String): TextView {
        return mono(" $s ", 7.5f, fg).apply {
            setPadding(dp(11), dp(6), dp(11), dp(6))
            background = pillDrawable(bg)
        }
    }

    private fun text(s: String, sp: Float, color: String, bold: Boolean = false, tracking: Float = 0f): TextView {
        return TextView(this).apply {
            text = s
            textSize = sp
            setTextColor(Color.parseColor(color))
            if (bold) setTypeface(typeface, Typeface.BOLD)
            if (tracking > 0f) letterSpacing = tracking / 100f
        }
    }

    private fun mono(s: String, sp: Float, color: String): TextView {
        return TextView(this).apply {
            text = s
            textSize = sp
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor(color))
        }
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.card)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
    }

    private fun bigButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.parseColor("#05281A"))
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setBackgroundResource(R.drawable.btn_mint)
            setOnClickListener { onClick() }
            minHeight = dp(60)
        }
    }

    private fun outlineButton(label: String, coral: Boolean = false, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 8.5f
            isAllCaps = true
            setTextColor(Color.parseColor(if (coral) CORAL else S_200))
            typeface = Typeface.create(typeface, Typeface.BOLD)
            setBackgroundResource(R.drawable.btn_outline)
            setOnClickListener { onClick() }
            minHeight = dp(46)
        }
    }

    private fun ghostButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 7.5f
            isAllCaps = true
            setTextColor(Color.parseColor(S_500))
            setBackgroundColor(Color.TRANSPARENT)
            setTextColor(Color.parseColor(S_400))
            setOnClickListener { onClick() }
            minHeight = dp(36)
        }
    }

    private fun weightRow() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)

    private fun spacer(size: Int, horizontal: Boolean = false): View {
        return View(this).apply {
            layoutParams = if (horizontal) LinearLayout.LayoutParams(size, 1) else LinearLayout.LayoutParams(1, size)
        }
    }

    private fun riskColor(risk: String): String = when (risk) {
        "EXTREMO" -> CORAL
        "MODERADO" -> AMBER
        else -> MINT
    }

    private fun post(block: () -> Unit) = main.post(block)

    @Synchronized
    private fun log(tag: String, msg: String) {
        post {
            val stamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val prefix = when (tag) { "cmd" -> "$"; "ok" -> "✓"; "err" -> "✗"; "warn" -> "!"; else -> "·" }
            if (::logView.isInitialized) {
                val current = logView.text?.toString() ?: ""
                val lines = current.split('\n').filter { it.isNotEmpty() }.takeLast(110)
                logView.text = (lines + "$stamp $prefix $msg").joinToString("\n")
                (logView.parent as? ScrollView)?.post { (logView.parent as ScrollView).fullScroll(View.FOCUS_DOWN) }
            }
        }
    }
}
