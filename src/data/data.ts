export interface Game {
  id: string;
  name: string;
  pkg: string;
  baseFps: number;
  resGain: number;
  grad: string;
  icon: string;
  tag: string;
  expert?: boolean;
  nativeRes: [number, number];
}

export const GAMES: Game[] = [
  { id: "ff", name: "Free Fire", pkg: "com.dts.freefireth", baseFps: 42, resGain: 1.35, grad: "from-orange-500 via-rose-500 to-purple-600", icon: "flame", tag: "Disparos", expert: true, nativeRes: [1080, 2400] },
  { id: "ffmax", name: "Free Fire MAX", pkg: "com.dts.freefiremax", baseFps: 45, resGain: 1.3, grad: "from-amber-500 via-orange-600 to-red-600", icon: "flame", tag: "Disparos", expert: true, nativeRes: [1080, 2400] },
  { id: "cod", name: "COD Mobile", pkg: "com.activision.callofduty.shooter", baseFps: 38, resGain: 1.45, grad: "from-emerald-500 via-teal-600 to-cyan-700", icon: "crosshair", tag: "Disparos", expert: true, nativeRes: [1080, 2400] },
  { id: "pubg", name: "PUBG Mobile", pkg: "com.tencent.ig", baseFps: 35, resGain: 1.5, grad: "from-yellow-500 via-amber-600 to-orange-700", icon: "target", tag: "Disparos", expert: true, nativeRes: [1080, 2400] },
  { id: "ml", name: "Mobile Legends", pkg: "com.mobile.legends", baseFps: 55, resGain: 1.1, grad: "from-sky-500 via-blue-600 to-indigo-700", icon: "swords", tag: "MOBA", nativeRes: [1080, 2400] },
  { id: "genshin", name: "Genshin Impact", pkg: "com.HoYoverse.genshinimpact", baseFps: 28, resGain: 1.6, grad: "from-fuchsia-500 via-purple-600 to-indigo-700", icon: "sparkles", tag: "RPG", nativeRes: [1080, 2400] },
  { id: "efootball", name: "eFootball", pkg: "jp.konami.pesam", baseFps: 50, resGain: 1.15, grad: "from-lime-500 via-green-600 to-emerald-700", icon: "trophy", tag: "Fútbol", nativeRes: [1080, 2400] },
  { id: "stumble", name: "Stumble Guys", pkg: "com.scopely.stumble", baseFps: 60, resGain: 0.9, grad: "from-pink-500 via-rose-500 to-red-500", icon: "party", tag: "Party", nativeRes: [1080, 2400] },
];

export interface Feature {
  id: string;
  title: string;
  desc: string;
  icon: string;
  section: string;
  cmd: string;
  on?: boolean;
  isNew?: boolean;
}

export const FEATURES: Feature[] = [
  // ---- Motor de juego ----
  { id: "smart-detect", title: "Detección Inteligente", desc: "Encuentra juegos que no agregaste y los potencia solos", icon: "radar", section: "Motor de juego", cmd: "argentum detect --auto --scan /data/app", on: true },
  { id: "only-game", title: "Solo en el Juego", desc: "Las funciones se apagan solas al salir del juego", icon: "minus", section: "Motor de juego", cmd: "argentum lifecycle --only-game --auto-off", on: true },
  { id: "app-support", title: "Apoyo a las Apps", desc: "Ayuda a las apps que usas cada día", icon: "grid", section: "Motor de juego", cmd: "argentum apps --support daily", on: true },
  { id: "ia-arg", title: "IA ARGENTUM", desc: "Un solo cerebro: aprende cada juego, pilota en vivo y predice caídas", icon: "brain", section: "Motor de juego", cmd: "argentum ai --brain on --pilot live", on: true },
  { id: "fps-adaptive", title: "FPS Adaptativo", desc: "Aprende la mejor escala de resolución por juego", icon: "sliders", section: "Motor de juego", cmd: "argentum fps --adaptive --learn-scale", on: true },
  { id: "perf-mode", title: "Modo Rendimiento", desc: "Modo de juego de rendimiento de Android", icon: "gauge", section: "Motor de juego", cmd: "settings put global game_mode 1", on: true },
  { id: "game-check", title: "Game Mode check", desc: "Comprueba si Android lo mantuvo y lo reaplica una vez", icon: "check", section: "Motor de juego", cmd: "argentum gamemode --verify --reapply 1", on: true },
  { id: "stutter", title: "Stutter detector", desc: "Cuenta cada tirón y dice por qué pasó", icon: "activity", section: "Motor de juego", cmd: "argentum stutter --watch --report", on: true },

  // ---- Sistema (originales) ----
  { id: "night-opt", title: "Optimización Nocturna", desc: "Optimiza apps mientras cargas el teléfono", icon: "moon", section: "Sistema", cmd: "argentum night --schedule 02:00 --optimize" },
  { id: "fast-storage", title: "Almacenamiento Rápido", desc: "Carga más rápido, aun con el almacenamiento lleno", icon: "folder", section: "Sistema", cmd: "settings put global pm_cache 1", on: true },
  { id: "clear-cache", title: "Limpiar Caché", desc: "Cuando el almacenamiento está casi lleno", icon: "trash", section: "Sistema", cmd: "pm trim-caches 4G" },
  { id: "light-system", title: "Sistema Más Ligero", desc: "Barra e inicio sin tirones", icon: "feather", section: "Sistema", cmd: "settings put global window_animation_scale 0.5", on: true },
  { id: "cache-freezer", title: "Congelador de Caché", desc: "Apps minimizadas se detienen", icon: "snow", section: "Sistema", cmd: "argentum freezer --background freeze", on: true },
  { id: "google-fast", title: "App de Google Rápida", desc: "Una de las apps más pesadas, más ligera", icon: "search", section: "Sistema", cmd: "pm disable-user --user 0 com.google.android.googlequicksearchbox" },
  { id: "chrome-fast", title: "Chrome Rápido", desc: "Abre y se desplaza más fluido", icon: "rocket", section: "Sistema", cmd: "argentum apps --tune com.android.chrome --priority high" },
  { id: "yt-fast", title: "YouTube Rápido", desc: "Abre y cambia de video más rápido", icon: "play", section: "Sistema", cmd: "argentum apps --tune com.google.android.youtube --priority high" },
  { id: "google-ai", title: "IA de Google Compilada", desc: "Servicios de IA ocultos más ligeros", icon: "brain", section: "Sistema", cmd: "argentum debloat --ai-services light" },

  // ---- Novedades v1.0 ----
  { id: "gpu-priority", title: "GPU Render Priority", desc: "El juego dibuja primero, el sistema espera", icon: "gpu", section: "Novedades v1.0", cmd: "setprop debug.graphics.game_default 1", on: true, isNew: true },
  { id: "touch-360", title: "Touch Sampling 360 Hz", desc: "La pantalla responde al doble de rápido", icon: "finger", section: "Novedades v1.0", cmd: "settings put system touch_sampling 360", on: true, isNew: true },
  { id: "thermal-guard", title: "Thermal Guard", desc: "Evita que el teléfono baje el rendimiento por calor", icon: "thermo", section: "Novedades v1.0", cmd: "argentum thermal --guard --cap 42C", on: true, isNew: true },
  { id: "ping-opt", title: "Ping Optimizer", desc: "DNS gaming 1.1.1.1 y ruta más corta al servidor", icon: "wifi", section: "Novedades v1.0", cmd: "settings put global private_dns_specifier one.one.one.one", on: true, isNew: true },
  { id: "zram", title: "Z-RAM 8 GB", desc: "Más memoria virtual sin cerrar el juego", icon: "memory", section: "Novedades v1.0", cmd: "swapoff /dev/zram0 && mkswap /dev/zram0 8388608", isNew: true },
  { id: "governor", title: "Governor Performance", desc: "CPU siempre lista, sin esperas al subir", icon: "cpu", section: "Novedades v1.0", cmd: "echo performance > /sys/.../scaling_governor", isNew: true },
  { id: "anim-half", title: "Animaciones 0.5x", desc: "Todo se siente instantáneo", icon: "zap", section: "Novedades v1.0", cmd: "settings put global transition_animation_scale 0.5", on: true, isNew: true },
  { id: "force-hz", title: "Forzar Hz Máximo", desc: "Siempre al máximo de tu pantalla, sin bajar", icon: "monitor", section: "Novedades v1.0", cmd: "settings put global peak_refresh_rate 90", on: true, isNew: true },
  { id: "crosshair", title: "Crosshair Overlay", desc: "Mira central para juegos sin mira", icon: "crosshair", section: "Novedades v1.0", cmd: "argentum overlay --crosshair --size 18", isNew: true },
  { id: "screen-rec", title: "Grabación en 1 toque", desc: "Graba tu partida sin salir del juego", icon: "video", section: "Novedades v1.0", cmd: "argentum record --start --quality 1080p60", isNew: true },
  { id: "mute-notif", title: "Silencio en partida", desc: "Nada te interrumpe mientras juegas", icon: "bell", section: "Novedades v1.0", cmd: "argentum dnd --game --allow none", on: true, isNew: true },
  { id: "ram-clean", title: "Limpiador RAM", desc: "Libera memoria antes de entrar al juego", icon: "sparkles", section: "Novedades v1.0", cmd: "am kill-all --background && argentum ram --free", isNew: true },
  { id: "io-bfq", title: "IO Scheduler BFQ", desc: "El juego lee primero, el resto espera", icon: "disk", section: "Novedades v1.0", cmd: "echo bfq > /sys/block/*/queue/scheduler", isNew: true },
  { id: "debloat", title: "Desactivar Bloatware", desc: "Quita apps que vienen de fábrica y no usas", icon: "shield", section: "Novedades v1.0", cmd: "argentum debloat --factory --safe", isNew: true },
  { id: "game-space", title: "Game Space", desc: "Tus juegos separados, sin distracciones", icon: "box", section: "Novedades v1.0", cmd: "argentum space --create --games-only", isNew: true },
  { id: "fps-unlock", title: "FPS Unlocker", desc: "Quita el límite de FPS del juego: 30, 60, 90, 120, 240… hasta 1000", icon: "unlock", section: "Novedades v1.0", cmd: "argentum fps --unlock --max 1000", on: true, isNew: true },
  { id: "surface-tune", title: "SurfaceFlinger Tune", desc: "Menos espera al dibujar cada frame", icon: "layers", section: "Novedades v1.0", cmd: "setprop debug.sf.latch_unsignaled 1", isNew: true },
  { id: "net-buffer", title: "Buffer de Red Gaming", desc: "Paquetes del juego con prioridad máxima", icon: "network", section: "Novedades v1.0", cmd: "argentum net --qos --priority game", isNew: true },
  { id: "battery-health", title: "Salud de Batería", desc: "Cuida la batería mientras juegas", icon: "battery", section: "Novedades v1.0", cmd: "argentum battery --health --limit 85", isNew: true },
  { id: "touch-calib", title: "Calibración de Toque", desc: "Prueba y calibra tu dedo antes de jugar", icon: "finger", section: "Novedades v1.0", cmd: "argentum touch --calibrate --test", isNew: true },
  { id: "auto-res", title: "Resolución Automática", desc: "Baja la resolución solo cuando el FPS cae", icon: "monitor", section: "Novedades v1.0", cmd: "argentum res --auto --target 60", on: true, isNew: true },
  { id: "cool-fan", title: "Modo Ventilador", desc: "Avisa si el teléfono se calienta demasiado", icon: "fan", section: "Novedades v1.0", cmd: "argentum thermal --fan --alert 45C", isNew: true },
  { id: "quick-launch", title: "Lanzamiento Rápido", desc: "Abre el juego con todo aplicado en 1 toque", icon: "rocket", section: "Novedades v1.0", cmd: "argentum launch --fast --apply-all", on: true, isNew: true },
  { id: "cloud-sync", title: "Respaldo en la Nube", desc: "Guarda tus ajustes y sensibilidades", icon: "cloud", section: "Novedades v1.0", cmd: "argentum sync --cloud --sens --profiles", isNew: true },
  { id: "widget", title: "Widget ARGENTUM", desc: "FPS y temperatura en tu pantalla de inicio", icon: "grid", section: "Novedades v1.0", cmd: "argentum widget --install --fps --temp", isNew: true },
  { id: "universal-sens", title: "Sensibilidad Universal", desc: "Tu X/Y del dispositivo vale para TODOS los juegos, aunque no los controles", icon: "finger", section: "Novedades v1.0", cmd: "argentum touch --universal --all-games", on: true, isNew: true },
  { id: "game-view", title: "Game View", desc: "6 modos de pantalla, solo en la partida, sin cambiar el DPI", icon: "monitor", section: "Novedades v1.0", cmd: "argentum view --mode 6 --in-game", isNew: true },
  { id: "on-screen-counter", title: "Contador en pantalla", desc: "FPS, temperatura y batería mientras juegas", icon: "gauge", section: "Novedades v1.0", cmd: "argentum overlay --counter --fps --temp --bat", on: true, isNew: true },
  { id: "bubble", title: "Burbuja ARGENTUM", desc: "Herramientas sobre el juego: FPS, calor, RAM y prueba en curso", icon: "sliders", section: "Novedades v1.0", cmd: "argentum bubble --on --size grande", isNew: true },
  { id: "shizuku-center", title: "Shizuku Center", desc: "Conexión, protección, Editor de Ajustes y plugins", icon: "shield", section: "Novedades v1.0", cmd: "argentum center --shizuku", isNew: true },
  { id: "ai-copilot", title: "Copiloto IA", desc: "Prueba un cambio seguro por partida y mide 1% low, tirones y calor", icon: "brain", section: "Novedades v1.0", cmd: "argentum ai --copilot learn", isNew: true },
  { id: "adaptive-aim", title: "Mira Adaptativa", desc: "DPI pequeño 100/200/300: ves más y apuntas con más precisión", icon: "crosshair", section: "Novedades v1.0", cmd: "argentum aim --dpi 200 --fine 10", isNew: true },
  { id: "fluidity", title: "Fluidez", desc: "Quita lo que estorba y mide cada partida (nota, 1% low, tirones)", icon: "zap", section: "Novedades v1.0", cmd: "argentum fluid --mode max", isNew: true },
  { id: "genre-profile", title: "Perfil por género", desc: "Paquete de 20 ajustes según el género del juego", icon: "gamepad", section: "Novedades v1.0", cmd: "argentum genre --auto --pack 20", isNew: true },
  { id: "renderer", title: "Renderizador del juego", desc: "Predet., ANGLE (OpenGL sobre Vulkan) o driver de juego actualizado", icon: "gpu", section: "Novedades v1.0", cmd: "argentum gpu --renderer angle", isNew: true },
  { id: "fix-res", title: "Fijar resolución", desc: "ARGENTUM aplica exactamente tu valor cada vez que abres el juego", icon: "monitor", section: "Novedades v1.0", cmd: "argentum res --fix --scale 80", on: true, isNew: true },
  { id: "self-repair", title: "Autorreparación", desc: "Corrige Hz fijos, No molestar y animaciones que quedaron atrás", icon: "check", section: "Novedades v1.0", cmd: "argentum repair --check hz dnd anim", isNew: true },

  // ---- Sonido ----
  { id: "audio-gaming", title: "Audio Gaming", desc: "Ecualizador para oír pasos y disparos", icon: "play", section: "Sonido", cmd: "argentum audio --eq gaming --bass +4", on: true },
  { id: "mic-fast", title: "Micrófono Rápido", desc: "Tu voz llega sin retraso al equipo", icon: "mic", section: "Sonido", cmd: "argentum mic --latency low --noise off", isNew: true },

  // ---- Mientras juegas (red) ----
  { id: "no-conn-test", title: "Sin Prueba de Conexión", desc: "El Wi-Fi no se corta por error", icon: "gauge", section: "Mientras juegas", cmd: "settings put global wifi_suspend_optimizations 0", on: true },
  { id: "fix-wifi", title: "Fijar en Wi-Fi", desc: "Datos móviles apagados en Wi-Fi", icon: "wifi", section: "Mientras juegas", cmd: "argentum net --fix wifi --mobile off" },
  { id: "no-net-change", title: "Sin Cambio de Red", desc: "Se queda en Wi-Fi si oscila", icon: "network", section: "Mientras juegas", cmd: "argentum net --sticky wifi", on: true },
  { id: "net-for-game", title: "Internet para el Juego", desc: "Corta datos de apps pesadas", icon: "wifi", section: "Mientras juegas", cmd: "argentum net --priority game --cut heavy", on: true },
  { id: "saving-game", title: "Ahorro Solo para el Juego", desc: "Todas esperan, menos el juego", icon: "battery", section: "Mientras juegas", cmd: "argentum net --saving --only game" },

  // ---- Antes de jugar ----
  { id: "anti-stutter", title: "Anti-Tirones", desc: "Precompila juegos, menos tirones", icon: "zap", section: "Antes de jugar", cmd: "argentum precompile --games --dex2oat", on: true },
  { id: "instant-tune", title: "Ajuste Instantáneo", desc: "Escala correcta para tu GPU", icon: "sliders", section: "Antes de jugar", cmd: "argentum tune --instant --gpu-scale", on: true },
  { id: "hz-sync", title: "Hz Sincronizado", desc: "Hz de pantalla igual a tu FPS", icon: "monitor", section: "Antes de jugar", cmd: "argentum hz --sync --fps" },
  { id: "anti-stutter-auto", title: "Anti-Tirones Automático", desc: "¿Se actualizó? Se optimiza solo", icon: "grid", section: "Antes de jugar", cmd: "argentum precompile --auto --on-update", on: true },
  { id: "squeeze-ram", title: "Exprimir RAM", desc: "Libera todo lo que no es el juego", icon: "memory", section: "Antes de jugar", cmd: "argentum ram --squeeze --before-game", on: true },

  // ---- Play Services ----
  { id: "ps-turbo", title: "Play Services Turbo", desc: "Más ligero en la CPU todo el día", icon: "zap", section: "Play Services", cmd: "argentum ps --turbo --cpu light" },
  { id: "ps-modules", title: "Módulos de Play Services", desc: "Inicio de sesión, ubicación y pagos optimizados", icon: "grid", section: "Play Services", cmd: "argentum ps --modules optimized" },
  { id: "ps-light", title: "Play Services Ligero", desc: "Caché inflada limpiada", icon: "trash", section: "Play Services", cmd: "pm trim-caches 2G --user 0 com.google.android.gms" },
  { id: "gboard-fast", title: "Gboard Instantáneo", desc: "El teclado abre sin retraso", icon: "finger", section: "Play Services", cmd: "argentum apps --tune com.google.android.inputmethod.latin" },
  { id: "playstore-fast", title: "Play Store Rápida", desc: "Abre e instala más rápido", icon: "folder", section: "Play Services", cmd: "argentum apps --tune com.android.vending --priority high" },

  // ---- Siempre activo ----
  { id: "data-idle-wifi", title: "Datos en Reposo en Wi-Fi", desc: "La radio móvil duerme", icon: "moon", section: "Siempre activo", cmd: "argentum net --idle wifi --radio sleep" },
  { id: "no-auto-update", title: "Sin Actualización Automática", desc: "Descarga solo cuando pidas", icon: "download", section: "Siempre activo", cmd: "argentum updates --auto off --manual only" },
  { id: "no-auto-wifi", title: "Sin Wi-Fi Automático", desc: "No se conecta solo a redes abiertas", icon: "wifi", section: "Siempre activo", cmd: "settings put global wifi_scan_always_enabled 0" },
  { id: "pause-cloud", title: "Pausar la Nube", desc: "Sin copia de fotos en el juego", icon: "cloud", section: "Siempre activo", cmd: "argentum cloud --pause --photos", on: true },

  // ---- Radios off ----
  { id: "bt-off", title: "Bluetooth Off en Juego", desc: "Solo sin auriculares conectados", icon: "bluetooth", section: "Radios off", cmd: "argentum radio --bt off --if no-headset" },
  { id: "nfc-off", title: "NFC Off en Juego", desc: "Apaga el NFC mientras juegas", icon: "nfc", section: "Radios off", cmd: "argentum radio --nfc off --in-game" },
  { id: "5g-off", title: "5G Off en Juegos", desc: "Se queda en 4G en la partida", icon: "signal", section: "Radios off", cmd: "argentum radio --5g off --force 4g" },
  { id: "hotspot-off", title: "Punto de Acceso Off en Juegos", desc: "Sin hotspot mientras juegas", icon: "wifi", section: "Radios off", cmd: "argentum radio --hotspot off --in-game" },
];

export const SECTIONS = ["Motor de juego", "Sistema", "Novedades v1.0", "Sonido", "Mientras juegas", "Antes de jugar", "Play Services", "Siempre activo", "Radios off"];

/* ================= Comandos especiales Free Fire (ANGLE) ================= */

export const FF_SPECIAL: Record<string, { on: string[]; off: string[] }> = {
  "com.dts.freefireth": {
    on: [
      "settings put global angle_gl_driver_selection_pkgs com.dts.freefireth",
      "settings put global angle_gl_driver_selection_values angle",
      "settings put global angle_debug_gable_apps com.dts.freefireth",
      "cmd game set --mode performance --package com.dts.freefireth",
    ],
    off: [
      'settings put global angle_gl_driver_selection_pkgs ""',
      'settings put global angle_gl_driver_selection_values ""',
      'settings put global angle_debug_gable_apps ""',
      "cmd game set --mode standard --package com.dts.freefireth",
    ],
  },
  "com.dts.freefiremax": {
    on: [
      "settings put global angle_gl_driver_selection_pkgs com.dts.freefiremax",
      "settings put global angle_gl_driver_selection_values angle",
      "settings put global angle_debug_gable_apps com.dts.freefiremax",
      "cmd game set --mode performance --package com.dts.freefiremax",
    ],
    off: [
      'settings put global angle_gl_driver_selection_pkgs ""',
      'settings put global angle_gl_driver_selection_values ""',
      'settings put global angle_debug_gable_apps ""',
      "cmd game set --mode standard --package com.dts.freefiremax",
    ],
  },
};

/* ================= Macros (estilo GG Mouse Pro) ================= */

export interface Macro {
  id: string;
  name: string;
  kind: "touch" | "swipe" | "emote" | "repeat";
  desc: string;
  cmd: string;
}

export const MACROS: Macro[] = [
  { id: "m-touch", name: "Macro de toque", kind: "touch", desc: "Clics rápidos repetidos en un punto", cmd: "argentum macro --touch --repeat 12 --delay 40ms" },
  { id: "m-swipe", name: "Macro de deslizamiento", kind: "swipe", desc: "Desliza y gira la mira solo", cmd: "argentum macro --swipe --angle 360 --speed fast" },
  { id: "m-emote", name: "Macro de emotes", kind: "emote", desc: "Emotes en cadena con un toque", cmd: "argentum macro --emote --chain --delay 120ms" },
  { id: "m-repeat", name: "Macro de repetir", kind: "repeat", desc: "Repite tu última acción sin parar", cmd: "argentum macro --repeat --last --loop" },
];

export const PROFILES = [
  { id: "battery", name: "Battery", desc: "Cooler, lower Hz", fps: 2, bat: 5, cold: 5 },
  { id: "balance", name: "Balance", desc: "FPS and battery", fps: 4, bat: 3, cold: 4 },
  { id: "maximum", name: "Maximum", desc: "Most FPS, heat guarded", fps: 5, bat: 1, cold: 1 },
] as const;

export type ProfileId = (typeof PROFILES)[number]["id"];

// Presets expertos por juego (sensibilidad del juego -> multiplicador de dispositivo)
export const EXPERT_PRESETS: Record<string, { name: string; value: number; dev: number }[]> = {
  ff: [
    { name: "General", value: 100, dev: 1.0 },
    { name: "Punto rojo", value: 95, dev: 0.95 },
    { name: "Mira 2x", value: 88, dev: 0.88 },
    { name: "Mira 4x", value: 75, dev: 0.75 },
    { name: "Francotirador", value: 60, dev: 0.6 },
    { name: "Cabeza rápida", value: 110, dev: 1.1 },
  ],
  cod: [
    { name: "General", value: 100, dev: 1.0 },
    { name: "Cadera", value: 120, dev: 1.2 },
    { name: "Mira 3x", value: 85, dev: 0.85 },
    { name: "Mira 6x", value: 65, dev: 0.65 },
    { name: "Francotirador", value: 50, dev: 0.5 },
    { name: "Giro rápido", value: 130, dev: 1.3 },
  ],
  pubg: [
    { name: "General", value: 100, dev: 1.0 },
    { name: "Cadera", value: 115, dev: 1.15 },
    { name: "Mira 2x", value: 90, dev: 0.9 },
    { name: "Mira 4x", value: 70, dev: 0.7 },
    { name: "Mira 8x", value: 55, dev: 0.55 },
    { name: "Giro rápido", value: 125, dev: 1.25 },
  ],
};

export const SCRIPT_SAMPLE = `# ARGENTUM Script — ejemplo
# Compatible con Brevent / Shizuku

argentum.profile "maximum"
argentum.resolution --scale 0.7
argentum.fps --target 90 --unlock
argentum.touch --x 3.14 --y 2.20
argentum.thermal --guard --cap 42C
argentum.net --qos --priority game

# listo: entra al juego
argentum.launch --fast`;

/* ================= IA ARGENTUM — base de conocimiento ================= */

export interface AiTopic {
  keys: string[];
  title: string;
  body: string[];
}

export const AI_KB: AiTopic[] = [
  {
    keys: ["free fire", "ff", "garena"],
    title: "Free Fire",
    body: [
      "En Free Fire, baja la resolución al 70% y fija 90 FPS: en un gama media eso sube de ~40 a 60+ FPS estables.",
      "Usa el Experto Free Fire de ARGENTUM: General 100, Punto rojo 95, 4x en 75. La sensibilidad X/Y del dispositivo (3.14 / 2.20) se aplica antes de que el juego lea tu dedo.",
      "Activa Mira Adaptativa con DPI 200: ves más campo y el deslizamiento apunta más fino. Vuelve al salir.",
      "Si el FPS cae en zonas con muchos jugadores, activa Resolución Automática: ARGENTUM baja la escala solo en esos momentos.",
    ],
  },
  {
    keys: ["cod", "call of duty", "warzone"],
    title: "COD Mobile",
    body: [
      "COD Mobile es el más exigente: usa el perfil Maximum, resolución 60–70% y renderizador ANGLE si tu GPU lo soporta.",
      "Presets expertos COD: Cadera 120 para girar rápido, Francotirador 50 para precisión a larga distancia.",
      "El modo Multijugador con gráficos en Ultra + 90 FPS solo es estable si bajas la resolución: el juego dibuja menos píxeles y la GPU respira.",
      "Activa Fluidez en Máximo: quita animaciones y apps en segundo plano, y mide el 1% low de cada partida.",
    ],
  },
  {
    keys: ["pubg", "battlegrounds"],
    title: "PUBG Mobile",
    body: [
      "PUBG Mobile: resolución 60% + 90 FPS fijos. El mapa grande castiga la GPU, así que el downscale es obligatorio.",
      "Presets PUBG: Mira 8x en 55 para francotiradores, Giro rápido 125 para pelear de cerca.",
      "Si notas tirones al abrir puertas o en hot drops, el Stutter detector te dirá si fue CPU, GPU o red.",
    ],
  },
  {
    keys: ["genshin", "impact", "hoyoverse"],
    title: "Genshin Impact",
    body: [
      "Genshin es el juego más pesado de la lista: 50% de resolución y 60 FPS es el punto dulce en gama media.",
      "El mundo abierto con muchos efectos es donde más cae el FPS: Resolución Automática baja la escala en combate y la sube al explorar.",
      "Thermal Guard evita que el teléfono baje los Hz a mitad de la partida.",
    ],
  },
  {
    keys: ["mobile legends", "mlbb", "ml", "moonton"],
    title: "Mobile Legends",
    body: [
      "MLBB ya va bien en gama media: 80% de resolución y 90 FPS. No necesitas bajar más.",
      "Activa Ping Optimizer (DNS 1.1.1.1): en MOBA el ping manda más que los FPS.",
      "Sensibilidad Universal X/Y también funciona aquí: más giro de cámara sin tocar ajustes del juego.",
    ],
  },
  {
    keys: ["efootball", "pes", "fútbol", "futbol", "konami"],
    title: "eFootball",
    body: [
      "eFootball: 80% de resolución y 60 FPS fijos. El césped y el público son lo que más GPU consume.",
      "Si el balón se teletransporta, es red, no FPS: activa Buffer de Red Gaming y Ping Optimizer.",
    ],
  },
  {
    keys: ["stumble", "guys"],
    title: "Stumble Guys",
    body: [
      "Stumble Guys es ligero: 90% de resolución y 120 FPS. Casi cualquier teléfono lo mueve.",
      "Si va a tirones en rondas finales, es calor: Thermal Guard + Modo Ventilador.",
    ],
  },
  {
    keys: ["fps", "lag", "tirones", "lento", "fluidez", "1000"],
    title: "FPS y lag",
    body: [
      "Regla de oro: primero baja resolución (ahí está el 70% de la mejora), luego fija FPS, luego quita animaciones.",
      "El FPS Unlocker de ARGENTUM quita el límite del juego: puedes pedir 120, 240 o hasta 1000 FPS. Ojo: el juego nunca dará más FPS de los que su motor renderiza; ARGENTUM quita lo que estorba y mide cada partida.",
      "Si el lag es de red (ping alto), no es FPS: usa Ping Optimizer y Buffer de Red Gaming.",
      "El Copiloto IA prueba un cambio seguro por partida y lo deshace si los FPS caen más de 8%.",
    ],
  },
  {
    keys: ["calor", "caliente", "temperatura", "throttle", "se calienta"],
    title: "Calor",
    body: [
      "Si el teléfono se calienta, Android baja los Hz y el FPS se desploma (thermal throttling).",
      "Activa Thermal Guard (límite 42°C) y Modo Ventilador: ARGENTUM actúa cada 2 minutos antes del calor.",
      "Jugar con funda gruesa y brillo al máximo sube la temperatura 3–5°C. Baja el brillo un 20% y gana FPS.",
      "El anillo de la Burbuja ARGENTUM se pone ámbar cerca de tu límite y rojo en el límite.",
    ],
  },
  {
    keys: ["batería", "bateria", "battery", "dura poco"],
    title: "Batería",
    body: [
      "Perfil Battery: resolución 55%, 60 FPS y Hz bajos. Es el que más dura sin calentarse.",
      "Salud de Batería limita la carga al 85%: alarga la vida útil si juegas enchufado.",
      "Congelador de Caché detiene apps minimizadas: menos consumo en segundo plano.",
    ],
  },
  {
    keys: ["sensibilidad", "sens", "aim", "mira", "dpi", "apuntar"],
    title: "Sensibilidad",
    body: [
      "ARGENTUM modifica la sensibilidad del DISPOSITIVO (X/Y), no la del juego: funciona en cualquier juego, aunque no puedas tocar sus ajustes.",
      "Ejemplo: X 3.14 y Y 2.20. El dedo se siente más rápido en horizontal que en vertical.",
      "Usa la Prueba de Toque para calibrar: arrastra y mira cuánto se mueve el punto.",
      "Mira Adaptativa: DPI pequeño (100/200/300) achica todo en el juego, ves más y apuntas más fino. Vuelve al salir.",
    ],
  },
  {
    keys: ["resolución", "resolucion", "pixel", "pixelado", "pantalla"],
    title: "Resolución",
    body: [
      "Bajar la resolución = el juego dibuja menos píxeles = más FPS. La pantalla sigue del mismo tamaño, solo se ve un poco más pixelada.",
      "ARGENTUM elige el mejor método de tu teléfono: cmd game --downscale, game_overlay o wm size, y comprueba que funcionó de verdad.",
      "Fijar resolución hace que ARGENTUM aplique exactamente tu valor cada vez que abres el juego.",
      "Punto dulce general: 70–80%. 50% solo si el juego va muy mal.",
    ],
  },
  {
    keys: ["ping", "red", "conexion", "conexión", "wifi"],
    title: "Red y ping",
    body: [
      "Ping Optimizer pone el DNS gaming 1.1.1.1 y busca la ruta más corta al servidor.",
      "Buffer de Red Gaming da prioridad máxima a los paquetes del juego (QoS).",
      "Si el ping sube solo en ciertas horas, es tu red, no el teléfono: prueba 5 GHz o acerca el router.",
    ],
  },
  {
    keys: ["shizuku", "adb", "conectar", "permiso", "autorizar"],
    title: "Shizuku / ADB",
    body: [
      "Shizuku permite a ARGENTUM ejecutar comandos ADB sin root. Ábrelo, toca Autorizar y acepta el permiso.",
      "Sin Shizuku, ARGENTUM no puede aplicar resolución, FPS ni sensibilidad: por eso el botón morado está siempre abajo.",
      "El Shizuku Center tiene conexión, protección, Editor de Ajustes y plugins.",
    ],
  },
  {
    keys: ["hola", "buenas", "hey", "que tal", "qué tal"],
    title: "Saludo",
    body: [
      "Hola, soy la IA de ARGENTUM. Puedo ayudarte con cualquier juego (Free Fire, COD, PUBG, Genshin…) y con tu teléfono.",
      "Pregúntame por FPS, lag, calor, batería, sensibilidad, resolución o ping. También puedes tocar una sugerencia abajo.",
    ],
  },
];

export const AI_SUGGESTIONS = [
  "¿Cómo saco más FPS en Free Fire?",
  "Mi teléfono se calienta mucho",
  "Sensibilidad para COD Mobile",
  "¿Qué es el FPS Unlocker?",
  "El ping está muy alto",
  "¿Cómo bajo la resolución sin que se vea mal?",
];
