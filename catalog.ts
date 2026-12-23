// ─────────────────────────────────────────────────────────────
//  ARGENTUM · Catálogo de dispositivos, ajustes y perfiles
//  Comandos reales de `settings`, `cmd`, `pm` y `am` de Android.
// ─────────────────────────────────────────────────────────────

export type Risk = "seguro" | "moderado" | "extremo";
export type TweakKind = "toggle" | "action";
export type Needs = "root" | "adb" | "ninguno";

export interface DeviceSpec {
  id: string;
  name: string;
  chip: string;
  ramGb: number;
  android: string;
  hz: number;
  year: number;
  baseScore: number;
  tag: string;
  size: string;
  density: number;
}

export const DEVICES: DeviceSpec[] = [
  { id: "xperia-z5", name: "Xperia Z5",   chip: "Snapdragon 810", ramGb: 3, android: "7.1.1", hz: 60,  year: 2015, baseScore: 132400, tag: "Clásico",     size: "1080x1920", density: 441 },
  { id: "nexus-5x",  name: "Nexus 5X",    chip: "Snapdragon 808", ramGb: 2, android: "8.1",   hz: 60,  year: 2015, baseScore: 96800,  tag: "Clásico",     size: "1080x1920", density: 420 },
  { id: "a10e",      name: "Galaxy A10e", chip: "Exynos 7884",    ramGb: 2, android: "11",    hz: 60,  year: 2019, baseScore: 88400,  tag: "Gama básica", size: "720x1280",  density: 280 },
  { id: "redmi-9a",  name: "Redmi 9A",    chip: "Helio G25",      ramGb: 2, android: "12 Go", hz: 60,  year: 2020, baseScore: 74100,  tag: "Gama básica", size: "720x1600",  density: 320 },
  { id: "moto-g7",   name: "Moto G7",     chip: "Snapdragon 632", ramGb: 4, android: "10",    hz: 60,  year: 2019, baseScore: 141200, tag: "Gama media",  size: "1080x2270", density: 409 },
  { id: "pixel-7a",  name: "Pixel 7a",    chip: "Tensor G2",      ramGb: 8, android: "14",    hz: 90,  year: 2023, baseScore: 795300, tag: "Moderno",     size: "1080x2400", density: 429 },
];

export interface TweakCategory { id: string; label: string }
export const CATEGORIES: TweakCategory[] = [
  { id: "all",        label: "Todos" },
  { id: "animaciones", label: "Animaciones" },
  { id: "pantalla",   label: "Pantalla" },
  { id: "puntero",    label: "Puntero" },
  { id: "red",        label: "Red" },
  { id: "cpu",        label: "CPU" },
  { id: "memoria",    label: "Memoria" },
  { id: "sistema",    label: "Sistema" },
];

export interface Tweak {
  id: string;
  category: string;
  title: string;
  desc: string;
  command: string;
  subCommands?: string[];
  kind: TweakKind;
  risk: Risk;
  needs: Needs;
  compat: string;
  boost: number; // % de índice de rendimiento
}

export const TWEAKS: Tweak[] = [
  // ── ANIMACIONES ──────────────────────────────────────────────
  { id: "anim_fast", category: "animaciones", title: "Animaciones a 0.5×",
    desc: "Reduce a la mitad las escalas de ventana, transición y animador. La interfaz se siente el doble de ágil.",
    command: "settings put global window_animation_scale 0.5",
    subCommands: ["settings put global transition_animation_scale 0.5", "settings put global animator_duration_scale 0.5"],
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 8 },
  { id: "anim_off", category: "animaciones", title: "Animaciones desactivadas",
    desc: "Elimina por completo las animaciones del sistema. Respuesta visual instantánea. Modo extremo.",
    command: "settings put global window_animation_scale 0.0",
    subCommands: ["settings put global transition_animation_scale 0.0", "settings put global animator_duration_scale 0.0"],
    kind: "toggle", risk: "extremo", needs: "adb", compat: "Android 6.0+", boost: 12 },
  { id: "force_gpu", category: "animaciones", title: "Forzar rasterización GPU",
    desc: "Libera la CPU del dibujado de la interfaz forzando la rasterización por hardware.",
    command: "setprop debug.hwui.force_gpu 1",
    kind: "toggle", risk: "moderado", needs: "root", compat: "Android 4.x+", boost: 10 },
  { id: "show_touches", category: "animaciones", title: "Mostrar toques en pantalla",
    desc: "Punto visual donde tocas. Ideal para grabar pantalla o comprobar la precisión del panel táctil.",
    command: "settings put system show_touches 1",
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 0 },
  { id: "fast_longpress", category: "animaciones", title: "Pulsación larga en 300 ms",
    desc: "Baja el umbral de click largo de 500 ms a 300 ms. Todo responde antes.",
    command: "settings put secure long_press_timeout 300",
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 2 },

  // ── PANTALLA / HERTZIOS ──────────────────────────────────────
  { id: "hz_max", category: "pantalla", title: "Forzar refresco máximo",
    desc: "Fija la tasa de refresco al tope de tu panel (60/90/120/144 Hz). Animaciones y scroll, fluidos.",
    command: "settings put system peak_refresh_rate {HZ}",
    kind: "toggle", risk: "moderado", needs: "adb", compat: "Android 6.0+", boost: 14 },
  { id: "adaptive_off", category: "pantalla", title: "Refresco adaptativo OFF",
    desc: "Impide que el panel baje los Hz cuando el contenido está quieto: siempre en lo más alto.",
    command: "settings put system min_refresh_rate {HZ}",
    kind: "toggle", risk: "moderado", needs: "adb", compat: "Android 10+", boost: 6 },

  // ── PUNTERO / ENTRADA ────────────────────────────────────────
  { id: "pointer_fast", category: "puntero", title: "Puntero a velocidad máxima",
    desc: "pointer_speed=7 — la aceleración más alta permitida por Android para ratón, stylus y trackpad.",
    command: "settings put system pointer_speed 7",
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 3 },
  { id: "sound_fx_off", category: "puntero", title: "Sonidos de interfaz OFF",
    desc: "Desactiva clics táctiles y sonidos del sistema. Menos IPC, menos latencia de entrada.",
    command: "settings put system sound_effects_enabled 0",
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 1 },

  // ── RED ──────────────────────────────────────────────────────
  { id: "wifi_scan_off", category: "red", title: "Escaneo WiFi adaptativo OFF",
    desc: "Evita que Android rastree redes con la pantalla apagada. Ahorra batería y ciclos de CPU y radio.",
    command: "settings put global wifi_scan_always_enabled 0",
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 8.0+", boost: 4 },
  { id: "captive_portal_off", category: "red", title: "Sin sondeo de portal cautivo",
    desc: "Corta las peticiones HTTP de comprobación que lanzan todas las apps y redes, todo el tiempo.",
    command: "settings put global captive_portal_mode 0",
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 3 },

  // ── CPU / RENDIMIENTO ────────────────────────────────────────
  { id: "perf_mode", category: "cpu", title: "Modo rendimiento fijo",
    desc: "Fija la política de rendimiento del SoC: el planificador deja de castigar la frecuencia por ahorro.",
    command: "cmd power set-fixed-performance-mode-enabled true",
    kind: "toggle", risk: "moderado", needs: "root", compat: "Android 11+", boost: 16 },
  { id: "low_power_off", category: "cpu", title: "Ahorro de energía desactivado",
    desc: "Garantiza que el modo ahorro no recorte la CPU ni la red (low_power=0).",
    command: "settings put global low_power 0",
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 5 },
  { id: "kill_bg", category: "cpu", title: "Matar procesos en segundo plano",
    desc: "Termina de golpe todos los procesos cacheados y en segundo plano. Efecto inmediato.",
    command: "am kill-all",
    kind: "action", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 8 },
  { id: "trim_caches", category: "cpu", title: "Liberar caché del sistema",
    desc: "Recorta al máximo las cachés de todos los paquetes (pm trim-caches). Menos presión de I/O.",
    command: "pm trim-caches 9999999999",
    kind: "action", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 4 },

  // ── MEMORIA ──────────────────────────────────────────────────
  { id: "max_cached", category: "memoria", title: "64 procesos en caché",
    desc: "Amplía la ventana del ActivityManager: menos recargas al saltar entre apps.",
    command: "settings put global activity_manager_constants max_cached_processes=64",
    kind: "toggle", risk: "moderado", needs: "root", compat: "Android 7.0+", boost: 7 },

  // ── SISTEMA ──────────────────────────────────────────────────
  { id: "dev_settings", category: "sistema", title: "Opciones de desarrollador ON",
    desc: "Activa el panel de desarrollador para inspeccionar GPU, layouts y procesos en vivo.",
    command: "settings put global development_settings_enabled 1",
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 1 },
  { id: "stay_awake", category: "sistema", title: "Pantalla siempre activa al cargar",
    desc: "stay_on_while_plugged_in=3 (CA + USB + inalámbrica). Útil para paneles y tablets fijos.",
    command: "settings put global stay_on_while_plugged_in 3",
    kind: "toggle", risk: "seguro", needs: "adb", compat: "Android 6.0+", boost: 0 },
  { id: "restart_sysui", category: "sistema", title: "Reiniciar SystemUI",
    desc: "Reinicia la interfaz del sistema para aplicar densidad, tema y ajustes gráficos.",
    command: "pkill -f com.android.systemui",
    kind: "action", risk: "moderado", needs: "root", compat: "Android 6.0+", boost: 0 },
];

export interface Profile {
  id: string;
  name: string;
  tagline: string;
  desc: string;
  on: string[];
  off: string[];
  accent: string;      // clase de color
  badge: string;
}

export const PROFILES: Profile[] = [
  { id: "equilibrado", name: "Equilibrado", tagline: "El día a día, sin dramas",
    desc: "Animaciones más snappy, ahorro desactivado sólo cuando hace falta y nada de tocar el límite térmico.",
    on: ["anim_fast", "low_power_off"], off: ["anim_off", "perf_mode", "hz_max", "adaptive_off", "max_cached"],
    accent: "#a7abb8", badge: "RECOMENDADO" },
  { id: "rendimiento", name: "Rendimiento", tagline: "El punto dulce",
    desc: "Refresco máximo, animaciones a la mitad, CPU sin recortes y radios en silencio. Tu Android vuelve a ser nuevo.",
    on: ["anim_fast", "hz_max", "perf_mode", "pointer_fast", "wifi_scan_off", "low_power_off"], off: ["anim_off"],
    accent: "#3ddc84", badge: "TOP PICK" },
  { id: "extremo", name: "Extremo", tagline: "Modo torneo · esports",
    desc: "Cero animaciones, 144 Hz fijos, CPU a tope, 64 procesos cacheados y ni una comprobación de fondo. Sólo velocidad.",
    on: ["anim_off", "hz_max", "adaptive_off", "perf_mode", "pointer_fast", "max_cached", "wifi_scan_off", "captive_portal_off"],
    off: ["anim_fast"],
    accent: "#ff6b57", badge: "EXTREMO" },
  { id: "ahorro", name: "Ahorro", tagline: "Autonomía sobre todo",
    desc: "Pantalla tranquila, radios silenciosas, cero animaciones y nada de sondeos: la batería manda.",
    on: ["anim_off", "wifi_scan_off", "captive_portal_off"], off: ["perf_mode", "hz_max", "adaptive_off", "anim_fast"],
    accent: "#f5c542", badge: "BATERÍA" },
];

export const RISK_STYLE: Record<Risk, { label: string; cls: string; dot: string }> = {
  seguro:   { label: "SEGURO",   cls: "text-emerald-300 border-emerald-400/25 bg-emerald-400/10", dot: "#3ddc84" },
  moderado: { label: "MODERADO", cls: "text-amber-200 border-amber-300/25 bg-amber-300/10",       dot: "#f5c542" },
  extremo:  { label: "EXTREMO",  cls: "text-red-300 border-red-400/25 bg-red-400/10",             dot: "#ff6b57" },
};

export const RESET_COMMANDS = [
  "settings put global window_animation_scale 1.0",
  "settings put global transition_animation_scale 1.0",
  "settings put global animator_duration_scale 1.0",
  "settings put system pointer_speed 0",
  "settings put system show_touches 0",
  "settings put system sound_effects_enabled 1",
  "settings delete system peak_refresh_rate",
  "settings delete system min_refresh_rate",
  "settings delete global activity_manager_constants",
  "cmd power set-fixed-performance-mode-enabled false",
  "settings put global wifi_scan_always_enabled 1",
  "settings put global captive_portal_mode 1",
];
