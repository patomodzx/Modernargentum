package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.

import android.app.ActivityManager
import android.content.Context
import android.os.Build

class Tweak(
    val id: String, val title: String, val desc: String,
    val risk: Int,            // 0 seguro · 1 moderado · 2 extremo
    val boost: Int,
    val on: (Int) -> List<String>, val off: (Int) -> List<String>,
)

class Group(val title: String, val sub: String, val ids: List<String>)
class Profile(val name: String, val desc: String, val ids: Set<String>)
class Game(val name: String, val pkg: String)

object Catalog {
    val tweaks: List<Tweak> = listOf(
        Tweak("anim_fast", "Animaciones a 0.5×", "Toda la interfaz se mueve el doble de rápido.", 0, 8,
            { listOf("settings put global window_animation_scale 0.5", "settings put global transition_animation_scale 0.5", "settings put global animator_duration_scale 0.5") },
            { listOf("settings put global window_animation_scale 1.0", "settings put global transition_animation_scale 1.0", "settings put global animator_duration_scale 1.0") }),
        Tweak("anim_off", "Animaciones desactivadas", "Cero animaciones: respuesta instantánea.", 2, 12,
            { listOf("settings put global window_animation_scale 0.0", "settings put global transition_animation_scale 0.0", "settings put global animator_duration_scale 0.0") },
            { listOf("settings put global window_animation_scale 1.0", "settings put global transition_animation_scale 1.0", "settings put global animator_duration_scale 1.0") }),
        Tweak("hz_max", "Refresco máximo fijo", "Pide el refresco máximo. El sistema puede limitarlo.", 1, 14,
            { hz -> listOf("settings put system peak_refresh_rate $hz.0", "settings put system min_refresh_rate $hz.0") },
            { listOf("settings delete system peak_refresh_rate", "settings delete system min_refresh_rate") }),
        Tweak("pointer_fast", "Puntero a velocidad máxima", "Ratón, stylus y trackpad al tope (7).", 0, 3,
            { listOf("settings put system pointer_speed 7") },
            { listOf("settings put system pointer_speed 0") }),
        Tweak("fast_longpress", "Pulsación larga en 300 ms", "Los toques largos responden antes.", 0, 2,
            { listOf("settings put secure long_press_timeout 300") },
            { listOf("settings put secure long_press_timeout 500") }),
        Tweak("show_touches", "Mostrar toques", "Punto visual donde tocas la pantalla.", 0, 0,
            { listOf("settings put system show_touches 1") },
            { listOf("settings put system show_touches 0") }),
        Tweak("sound_fx_off", "Sonidos del sistema OFF", "Sin clics táctiles: menos latencia de entrada.", 0, 1,
            { listOf("settings put system sound_effects_enabled 0") },
            { listOf("settings put system sound_effects_enabled 1") }),
        Tweak("wifi_scan_off", "Escaneo WiFi en reposo OFF", "Radios en silencio con la pantalla apagada.", 0, 4,
            { listOf("settings put global wifi_scan_always_enabled 0") },
            { listOf("settings put global wifi_scan_always_enabled 1") }),
        Tweak("captive_portal_off", "Sin sondeo de portal cautivo", "Menos peticiones de red en segundo plano.", 0, 3,
            { listOf("settings put global captive_portal_mode 0") },
            { listOf("settings put global captive_portal_mode 1") }),
        Tweak("perf_mode", "Frecuencia fija de prueba", "Para benchmarks. No es el máximo y puede reducir los FPS.", 1, 16,
            { listOf("cmd power set-fixed-performance-mode-enabled true") },
            { listOf("cmd power set-fixed-performance-mode-enabled false") }),
        Tweak("low_power_off", "Ahorro de energía desactivado", "Evita que el modo ahorro limite la CPU.", 0, 5,
            { listOf("settings put global low_power 0") },
            { listOf("settings put global low_power 1") }),
        Tweak("force_gpu", "Aceleración gráfica de la interfaz", "Opción heredada de HWUI. No cambia el motor gráfico del juego.", 1, 10,
            { listOf("setprop debug.hwui.force_gpu 1") },
            { listOf("setprop debug.hwui.force_gpu 0") }),
        Tweak("max_cached", "64 procesos en caché", "Menos recargas al cambiar entre apps.", 1, 7,
            { listOf("settings put global activity_manager_constants max_cached_processes=64") },
            { listOf("settings delete global activity_manager_constants") }),
        Tweak("stay_awake", "Pantalla encendida al cargar", "Útil para tablets y paneles fijos.", 0, 0,
            { listOf("settings put global stay_on_while_plugged_in 3") },
            { listOf("settings put global stay_on_while_plugged_in 0") }),
    )

    val groups = listOf(
        Group("Animaciones", "Fluidez visual del sistema", listOf("anim_fast", "anim_off", "fast_longpress", "show_touches")),
        Group("Pantalla", "Hertzios del panel", listOf("hz_max", "force_gpu")),
        Group("Entrada", "Respuesta al tacto y puntero", listOf("pointer_fast", "sound_fx_off")),
        Group("Red", "Menos tráfico en segundo plano", listOf("wifi_scan_off", "captive_portal_off")),
        Group("CPU y memoria", "Rendimiento sostenido", listOf("perf_mode", "low_power_off", "max_cached")),
        Group("Sistema", "Comodidad", listOf("stay_awake")),
    )

    val profiles = listOf(
        Profile("Equilibrado", "Día a día", setOf("anim_fast", "low_power_off")),
        Profile("Rendimiento", "Refresco máximo sin fijar el reloj", setOf("anim_fast", "hz_max", "low_power_off")),
        Profile("Extremo", "Máximo refresco y menos efectos", setOf("anim_off", "hz_max", "low_power_off", "fast_longpress", "sound_fx_off")),
        Profile("Ahorro", "Autonomía", setOf("anim_fast", "wifi_scan_off", "sound_fx_off")),
    )

    // Names only for recognized installed titles. Nothing is pinned or preselected.
    val games = listOf(
        Game("Brawl Stars", "com.supercell.brawlstars"),
        Game("Call of Duty Mobile", "com.activision.callofduty.shooter"),
        Game("Clash of Clans", "com.supercell.clashofclans"),
        Game("Clash Royale", "com.supercell.clashroyale"),
        Game("Genshin Impact", "com.miHoYo.GenshinImpact"),
        Game("Minecraft", "com.mojang.minecraftpe"),
        Game("Mobile Legends", "com.mobile.legends"),
        Game("Pokémon GO", "com.nianticlabs.pokemongo"),
        Game("PUBG Mobile", "com.tencent.ig"),
        Game("Roblox", "com.roblox.client"),
        Game("Stumble Guys", "com.kitkagames.fallbuddies"),
        Game("Subway Surfers", "com.kiloo.subwaysurf"),
        Game("Wild Rift", "com.riotgames.wildrift"),
        Game("Free Fire", "com.dts.freefireth"),
        Game("Free Fire MAX", "com.dts.freefiremax"),
    )

    fun byId(id: String): Tweak = tweaks.first { it.id == id }
    fun isFreeFire(pkg: String) = pkg == "com.dts.freefireth" || pkg == "com.dts.freefiremax"
}

/** Datos del equipo leídos en vivo. */
class Dev(ctx: Context) {
    val name: String = (Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + Build.MODEL).trim()
    val ramMb: Long = try {
        val mi = ActivityManager.MemoryInfo()
        (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        mi.totalMem / (1024L * 1024L)
    } catch (_: Exception) { 2048L }
    val hz: Int = try {
        @Suppress("DEPRECATION")
        val d = (ctx.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay
        if (Build.VERSION.SDK_INT >= 23) d.supportedModes.maxOf { it.refreshRate }.toInt().coerceIn(60, 360) else d.refreshRate.toInt()
    } catch (_: Exception) { 60 }
    val sdk = Build.VERSION.SDK_INT
    val soc: String = if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL.isNotBlank() && Build.SOC_MODEL != "unknown") Build.SOC_MODEL else Build.HARDWARE
    val ramGb: Int get() = Math.round(ramMb / 1024.0).toInt().coerceAtLeast(1)

    val tier: Char = when {
        ramMb >= 7000 && hz >= 90 -> 'S'
        ramMb >= 5200 -> 'A'
        ramMb >= 3300 -> 'B'
        ramMb >= 2400 -> 'C'
        else -> 'D'
    }
}

object Sens {
    val labels = listOf("General", "Punto rojo", "Mira 2×", "Mira 4×", "Francotirador (AWM)", "Mira libre", "Botón de disparo")

    private val base = mapOf(
        'S' to intArrayOf(190, 178, 162, 140, 84, 105, 32),
        'A' to intArrayOf(178, 166, 152, 128, 76, 100, 36),
        'B' to intArrayOf(165, 155, 140, 116, 70, 100, 40),
        'C' to intArrayOf(152, 142, 130, 108, 65, 100, 44),
        'D' to intArrayOf(148, 138, 128, 106, 62, 100, 46),
    )

    /** style: 0 equilibrado · 1 agresivo · 2 preciso · 3 francotirador */
    fun compute(d: Dev, style: Int = 0): IntArray {
        val b = base.getValue(d.tier).copyOf()
        val delta = when (style) {
            1 -> intArrayOf(12, 14, 6, -4, -6, 0, -4)
            2 -> intArrayOf(-8, -6, 4, 14, 10, 0, 4)
            3 -> intArrayOf(-18, -14, -6, 8, 22, 8, 6)
            else -> IntArray(7)
        }
        for (i in b.indices) b[i] = (b[i] + delta[i]).coerceIn(0, 200)
        return b
    }

    fun asText(d: Dev, style: String, v: IntArray): String =
        "ARGENTUM · Sensibilidad ${d.name} (tier ${d.tier})\nEstilo: $style · rango 0-200 · by PatoModzX · Team ModzX\n\n" +
            labels.indices.joinToString("\n") { "${labels[it].padEnd(22, '.')} ${v[it]}" } +
            "\n\nFree Fire → Ajustes → Sensibilidad. Afina en Entrenamiento: es un punto de partida, no una garantía."
}

/** AR-IA: asistente local y gratuito — teléfono en general, juegos y ARGENTUM. */
object Aria {
    val suggestions = listOf(
        "Mi celular se laguea", "Sensibilidad para mi equipo", "Ahorrar batería",
        "WhatsApp pesa mucho", "Apps que se cierran", "Se calienta mucho",
        "¿Cómo conecto Shizuku?", "Depuración inalámbrica",
    )

    private fun has(q: String, vararg w: String) = w.any { q.contains(it) }

    fun answer(d: Dev, raw: String): String {
        val q = raw.lowercase().trim()
        return when {
            q.isEmpty() -> "Escríbeme algo y te respondo."
            has(q, "hola", "buenas", "hey") && q.length < 18 -> "¡Buenas! Soy AR-IA, la asistente de ARGENTUM. Sé de rendimiento, batería, almacenamiento, apps, Free Fire, CODM, PUBG y de cómo usar esta app. ¿Qué necesitas?"
            has(q, "gracias") -> "Para eso estoy. Si ARGENTUM te ayudó, comparte el APK original con tus cuates."
            has(q, "quién eres", "quien eres", "eres una ia", "qué eres") -> "Soy AR-IA 2.0, asistente gratuita y local de ARGENTUM. Trabajo en tu teléfono, sin nube ni cuentas. Me crearon PatoModzX y Team ModzX."
            has(q, "sens", "mira", "apunt", "sensibilidad") -> {
                val st = when { has(q, "agres", "rush") -> 1; has(q, "preci") -> 2; has(q, "franco", "awm", "sniper") -> 3; else -> 0 }
                val v = Sens.compute(d, st)
                "Sensibilidades 0-200 para tu ${d.name}\n(tier ${d.tier} · ${d.ramGb} GB · ${d.hz} Hz):\n\n" +
                    Sens.labels.indices.joinToString("\n") { "• ${Sens.labels[it]}: ${v[it]}" } +
                    "\n\nFree Fire → Ajustes → Sensibilidad. Afínalo en Entrenamiento. También puedes decir «agresiva», «precisa» o «francotirador»."
            }
            has(q, "botón de disparo", "boton de disparo", "disparo") -> {
                val v = Sens.compute(d)[6]
                "Para tu ${d.name} (tier ${d.tier}) el botón de disparo recomendado es ~$v.\nGama baja: 44-46 · media: 36-40 · alta: 30-34.\nUsa tamaño FIJO, no adaptativo."
            }
            has(q, "lag", "laguea", "lento", "tirones", "fps") ->
                "Plan anti-lag para tu ${d.name}:\n1. Conecta el motor (Shizuku o depuración inalámbrica) y usa el perfil Rendimiento.\n2. En JUEGOS, abre el juego mantenido y baja la resolución al 80% o 70%.\n3. Fija FPS a 60 si tu panel sube y baja.\n4. Mata procesos antes de jugar.\n5. WiFi 5 GHz mejor que datos.\n6. Si pasa de 42 °C, el SoC se protege solo: quita la funda y baja el brillo."
            has(q, "bater", "descarga", "dura poco") ->
                "Ahorro de batería real:\n• Brillo al 50-60%: el panel es el mayor consumidor.\n• Perfil Ahorro de ARGENTUM (radios en silencio, sin sondeos).\n• Cierra apps de red en segundo plano (Facebook, WhatsApp Web).\n• El modo ahorro SÍ de día a día, NO mientras juegas (recorta la CPU).\n• Si la batería se hincha: a servicio, no la fuerces."
            has(q, "whatsapp", "mensaje") ->
                "WhatsApp pesado: Ajustes → Apps → WhatsApp → Almacenamiento → Borrar CACHÉ (nunca «Borrar datos» sin copia). Dentro de WhatsApp: Almacenamiento y datos → Administrar almacenamiento → ordena por tamaño y borra los videos reenviados."
            has(q, "se cierra", "cierran", "crash", "detenido") ->
                "Apps que se cierran solas:\n1. Borra la caché de esa app.\n2. Libera RAM: en INICIO toca «Matar procesos».\n3. Actualiza la app y reinicia el teléfono.\n4. Si empezó tras una actualización: borra la caché de «Android System WebView»."
            has(q, "almacen", "espacio", "memoria llena", "llena") ->
                "Almacenamiento lleno:\n• Ajustes → Almacenamiento → Archivos: ordena por tamaño.\n• WhatsApp suele ser el 80% (mira mi respuesta de WhatsApp).\n• En INICIO toca «Liberar caché» (recorta la caché de todas las apps).\n• Videos 4K viejos, descargas y APKs ya instalados.\n• Pasa fotos/videos a la nube o a una SD; no apps."
            has(q, "calienta", "temperatura", "caliente") ->
                "Calor:\n• Quita la funda al jugar.\n• Brillo al 50-60%.\n• No juegues cargando si puedes evitarlo.\n• Perfil Rendimiento antes que Extremo en sesiones largas.\n• En reposo caliente: Ajustes → Batería → uso por app, algo está robando CPU."
            has(q, "shizuku") ->
                "Shizuku (recomendado):\n1. Instala Shizuku desde Play Store o su GitHub.\n2. Ábrelo y sigue «Iniciar vía depuración inalámbrica» (o root).\n3. Vuelve a ARGENTUM → barra «Conectar» → «Autorizar ARGENTUM».\nDespués los ajustes se aplican de verdad, sin PC."
            has(q, "depuración", "depuracion", "inalámbric", "inalambric", "adb", "pairing", "emparej", "pareja") ->
                "Depuración inalámbrica sin PC:\n1. Conéctate a WiFi.\n2. Ajustes → Acerca del teléfono → toca 7 veces «Número de compilación» (activa Opciones de desarrollador).\n3. Opciones de desarrollador → activa «Depuración inalámbrica».\n4. En ARGENTUM: barra «Conectar» → «Iniciar emparejamiento».\n5. En Depuración inalámbrica toca «Emparejar dispositivo con código de vinculación».\n6. Baja las notificaciones, toca «Introducir código» en la de ARGENTUM y escribe los 6 dígitos.\nSolo se hace una vez."
            has(q, "root") ->
                "Con root ARGENTUM lo detecta solo (permiso su). Sin root usa Shizuku o depuración inalámbrica: son equivalentes para estos ajustes."
            has(q, "codm", "call of duty") ->
                "CODM: multijugador a 60 FPS estables (mejor que 90 inestables). BR competitivo: calidad Baja + FPS Alto. Sube la sensibilidad 1 punto por semana. Perfil Rendimiento + resolución 80% en JUEGOS."
            has(q, "pubg") ->
                "PUBG Mobile: Suave + Extremo FPS es el punto competitivo. Anti-aliasing OFF en gama baja y media. Si se cierra solo: thermal/RAM, baja resolución y mata procesos."
            has(q, "mobile legends", "mlbb", "wild rift", "moba") ->
                "MOBA: prioriza FPS y latencia, no gráficos. Modo de alta tasa de frames ON. No juegues con menos del 20% de batería: el ahorro recorta la CPU."
            has(q, "free fire") && has(q, "max") ->
                "Free Fire vs MAX: misma cuenta y mismo matchmaking. En gama baja juega «Free Fire» normal (más FPS, menos RAM). En gama alta MAX, con filtros HD desactivados."
            has(q, "free fire", "garena") ->
                "Free Fire en tu ${d.name}: abre JUEGOS → mantén pulsado Free Fire y elige resolución 80%, FPS ${if (d.hz >= 90) "90" else "60"} y modo Rendimiento. Las sensibilidades para tu equipo te las doy si me dices «sens»."
            has(q, "cámara", "camara", "foto") ->
                "Cámara: toca para enfocar y baja un punto la exposición. De noche usa modo Noche en lugar del flash. Video estable: 1080p60 con estabilización."
            has(q, "bluetooth") ->
                "Bluetooth: borra el emparejamiento y vuelve a emparejar (arregla el 90%). Cortes de audio: interferencia 2.4 GHz o batería baja del accesorio."
            has(q, "actualiz") ->
                "Actualizar Android: con más del 50% de batería y WiFi, y copia de tus fotos antes. Si después fallan apps: borra la caché del WebView y reinicia."
            has(q, "privacidad", "permisos", "rastre") ->
                "Privacidad: Ajustes → Privacidad → Gestor de permisos, y revoca micrófono/ubicación a apps que no lo necesitan. ARGENTUM solo usa INTERNET para hablar con tu propio ADB local (127.0.0.1)."
            has(q, "contacto", "creador", "soporte", "ayuda humana", "patomod", "dacena") ->
                "Equipo ARGENTUM:\n• PatoModzX (creador): +52 1 33 2609 6546\n• DacenaModzX (admin): +52 744 358 1230\nTambién tienes los botones de WhatsApp en la pestaña Perfil."
            has(q, "ajustes no", "no se aplica", "no funciona", "no activa", "no cambia") ->
                "Si un ajuste no se aplica casi siempre falta el motor: abre la barra «Conectar» y elige Shizuku o depuración inalámbrica. Mira la pestaña Perfil → Registro: ahí sale cada comando y su resultado."
            else -> "No es mi tema exacto, pero te oriento: prueba preguntarme por lag, batería, almacenamiento, calor, WhatsApp, apps que se cierran, sensibilidades de Free Fire, CODM, PUBG, Shizuku o depuración inalámbrica. Para un humano: wa.me/523326096546"
        }
    }
}
