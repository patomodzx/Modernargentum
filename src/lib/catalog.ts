export type Genre = "fps" | "battle" | "sandbox" | "moba" | "racing";
export type Fluidity = "off" | "balanced" | "smooth" | "max";
export type AiMode = "off" | "learn" | "best";

export const GENRES: { id: Genre; label: string }[] = [
  { id: "fps", label: "Disparos" },
  { id: "battle", label: "Battle Royale" },
  { id: "sandbox", label: "Mundo abierto" },
  { id: "moba", label: "MOBA" },
  { id: "racing", label: "Carreras" },
];

export const FLUIDITY: {
  id: Fluidity;
  label: string;
  desc: string;
  cap: number;
  particles: number;
  scale: number;
}[] = [
  {
    id: "off",
    label: "Apagado",
    desc: "No cambia nada: no se toca ningún ajuste y la partida no se mide.",
    cap: 0,
    particles: 1,
    scale: 1,
  },
  {
    id: "balanced",
    label: "Equilibrado",
    desc: "Límite de 60 FPS y efectos al 80 %. Menos calor, misma respuesta.",
    cap: 60,
    particles: 0.8,
    scale: 1,
  },
  {
    id: "smooth",
    label: "Fluido",
    desc: "Límite de 90 FPS. Quita lo que estorba (cambios de tasa, animaciones, apps en segundo plano) y mide cada partida.",
    cap: 90,
    particles: 0.6,
    scale: 0.9,
  },
  {
    id: "max",
    label: "Máximo",
    desc: "Render al 75 % y efectos al 40 %. La Fluidez nunca da más FPS de los que el juego renderiza.",
    cap: 120,
    particles: 0.4,
    scale: 0.75,
  },
];

export const AI_MODES: { id: AiMode; label: string; desc: string }[] = [
  { id: "off", label: "Apagado", desc: "Nada cambia en este juego." },
  {
    id: "learn",
    label: "Aprender",
    desc: "El Copiloto prueba un cambio seguro a la vez (Hz, límite de FPS, CPU Boost, Estabilizar Pantalla), mide 1% low, estabilidad, tirones y calentamiento, y lo deshace al instante si los FPS caen más de 8 %.",
  },
  {
    id: "best",
    label: "Usar lo mejor",
    desc: "Aplica el mejor perfil aprendido en este juego y vigila la partida: si los FPS caen, baja efectos al vuelo.",
  },
];

export const RENDERERS = [
  { id: "default", label: "Predet.", detail: "el sistema (o la ruta gráfica que Android elija)" },
  { id: "angle", label: "ANGLE (OpenGL sobre Vulkan)", detail: "OpenGL sobre Vulkan" },
  { id: "upToDate", label: "Driver de juego actualizado", detail: "driver gráfico más reciente del fabricante" },
];

export const FPS_OPTIONS = [0, 30, 45, 60, 90];

export const GAME_MODES = [
  { id: "auto", label: "Auto" },
  { id: "performance", label: "Rendimiento" },
  { id: "standard", label: "Estándar" },
  { id: "battery", label: "Batería" },
];

export const DPI_OPTIONS = [0, 100, 200, 300];

export const PROFILE_PACK = [
  "GPU Boost",
  "CPU Boost",
  "Touch Boost",
  "Red neutra",
  "Termal Guard",
  "Audio adrenalina",
  "Ping estable",
  "Animaciones 0.5x",
  "Sin cambios de tasa",
  "Apps en standby",
  "Brillo adaptativo",
  "Estabilizador de pantalla",
  "Deshizo restricciones",
  "Hz fijo del juego",
  "Sonido sin latencia",
  "Vibración reducida",
  "Fondo limpio",
  "Memoria comprimida",
  "Sin calentamiento",
  "Prioridad de red",
];

export type ModuleIcon = "zap" | "cpu" | "hand" | "wifi" | "thermometer" | "volume" | "gauge" | "activity";

export type ModuleDef = {
  id: string;
  name: string;
  desc: string;
  icon: ModuleIcon;
  group: "partida" | "sistema";
  defaultOn?: boolean;
};

export const MODULES: ModuleDef[] = [
  { id: "gpu_boost", name: "GPU Boost", desc: "Sube la frecuencia gráfica mientras el juego está en pantalla.", icon: "zap", group: "partida" },
  { id: "cpu_boost", name: "CPU Boost", desc: "Afinidad a los núcleos grandes y gobernador de rendimiento.", icon: "cpu", group: "partida" },
  { id: "touch_boost", name: "Touch Boost", desc: "Tasa de muestreo táctil al máximo mientras juegas.", icon: "hand", group: "partida" },
  { id: "net_neutral", name: "Red neutra", desc: "Tráfico del juego por la ruta más limpia, sin inspección.", icon: "wifi", group: "partida" },
  { id: "thermal_guard", name: "Termal Guard", desc: "Baja efectos antes de que el teléfono se caliente.", icon: "thermometer", group: "partida", defaultOn: true },
  { id: "audio_adrenaline", name: "Audio adrenalina", desc: "Ecualización de juego y sin latencia de sonido.", icon: "volume", group: "sistema" },
  { id: "ping_stable", name: "Ping estable", desc: "Mantiene el socket del juego vivo y evita cambios de red.", icon: "gauge", group: "sistema" },
  { id: "anim_half", name: "Animaciones 0.5x", desc: "Interfaz el doble de rápida en todo el sistema.", icon: "activity", group: "sistema", defaultOn: true },
];

export type GameDef = { id: string; name: string; pkg: string; genre: Genre; color: string; image: string | null };

export const GAMES: GameDef[] = [
  { id: "freefire", name: "Free Fire", pkg: "com.dts.freefireth", genre: "fps", color: "#ff7a18", image: "/images/games/freefire.jpg" },
  { id: "codm", name: "Call of Duty: Mobile", pkg: "com.activision.callofduty.shooter", genre: "fps", color: "#4ade80", image: "/images/games/codm.jpg" },
  { id: "pubg", name: "PUBG Mobile", pkg: "com.tencent.ig", genre: "battle", color: "#f2c14e", image: "/images/games/pubg.jpg" },
  { id: "minecraft", name: "Minecraft", pkg: "com.mojang.minecraftpe", genre: "sandbox", color: "#84cc16", image: "/images/games/minecraft.jpg" },
  { id: "roblox", name: "Roblox", pkg: "com.roblox.client", genre: "sandbox", color: "#f87171", image: "/images/games/roblox.jpg" },
  { id: "genshin", name: "Genshin Impact", pkg: "com.miHoYo.GenshinImpact", genre: "sandbox", color: "#a78bfa", image: "/images/games/genshin.jpg" },
  { id: "brawl", name: "Brawl Stars", pkg: "com.supercell.brawlstars", genre: "moba", color: "#22d3ee", image: null },
  { id: "asphalt", name: "Asphalt 9", pkg: "com.gameloft.android.ANMP.GloftA9HM", genre: "racing", color: "#06b6d4", image: "/images/games/asphalt.jpg" },
];

export type TweakGroup = "Rendimiento" | "Pantalla" | "Táctil" | "Sonido" | "Batería";

export type TweakDef = {
  id: string;
  name: string;
  desc: string;
  group: TweakGroup;
  icon: string;
  notify: string;
};

export const TWEAKS: TweakDef[] = [
  { id: "cpu_boost", name: "CPU Boost", desc: "Gobernador de rendimiento solo mientras el juego está en pantalla.", group: "Rendimiento", icon: "cpu", notify: "CPU Boost activado: núcleos grandes en marcha." },
  { id: "hz_lock", name: "Hz fijos en el sistema", desc: "Fija 90 Hz mientras juegas; vuelve al modo Por juego al salir.", group: "Rendimiento", icon: "gauge", notify: "Tasa de refresco fijada en 90 Hz." },
  { id: "standby_clear", name: "Apps en standby", desc: "Pone en espera las apps en segundo plano al iniciar la partida.", group: "Rendimiento", icon: "layers", notify: "Apps en segundo plano puestas en standby." },
  { id: "screen_stable", name: "Estabilizador de pantalla", desc: "Evita cambios de tasa en medio de la partida.", group: "Pantalla", icon: "monitor", notify: "Estabilizador de pantalla activo." },
  { id: "dpi_small", name: "DPI pequeño global", desc: "Interfaz más pequeña, ves más. Se aplica al abrir el juego.", group: "Pantalla", icon: "scan", notify: "DPI pequeño aplicado al juego." },
  { id: "brightness", name: "Brillo adaptativo", desc: "Baja brillo en menús y lo sube en la partida.", group: "Pantalla", icon: "sun", notify: "Brillo adaptativo activo." },
  { id: "touch_boost", name: "Touch Boost", desc: "Muestreo táctil alto y sin toques fantasma.", group: "Táctil", icon: "hand", notify: "Touch Boost activo." },
  { id: "adaptive_aim", name: "Mira adaptativa", desc: "DPI pequeño solo mientras el juego está en pantalla.", group: "Táctil", icon: "crosshair", notify: "Mira adaptativa lista." },
  { id: "dnd", name: "No molestar", desc: "Silencia notificaciones mientras juegas.", group: "Sonido", icon: "bell-off", notify: "No molestar activo durante la partida." },
  { id: "audio_adrenaline", name: "Audio adrenalina", desc: "Ecualización de juego y baja latencia.", group: "Sonido", icon: "volume", notify: "Audio adrenalina activo." },
  { id: "battery_saver", name: "Ahorro inteligente", desc: "Limita a 60 FPS cuando la batería está por debajo del 20 %.", group: "Batería", icon: "battery", notify: "Ahorro inteligente activo." },
  { id: "cool_down", name: "Enfriamiento", desc: "Baja la temperatura cerrando procesos calientes.", group: "Batería", icon: "thermometer", notify: "Enfriamiento aplicado." },
];

export const PROFILES = [
  { id: "battery", label: "Battery", desc: "Más frío, menos Hz", fps: 2, batt: 5, cool: 5 },
  { id: "balance", label: "Balance", desc: "FPS y batería", fps: 4, batt: 3, cool: 3 },
  { id: "maximum", label: "Maximum", desc: "Más FPS, con guarda de calor", fps: 5, batt: 1, cool: 2 },
] as const;

export const PROFILE_TWEAKS: Record<string, Record<string, boolean>> = {
  battery: { cpu_boost: false, hz_lock: false, battery_saver: true, brightness: true },
  balance: { cpu_boost: true, hz_lock: false, battery_saver: false, brightness: true },
  maximum: { cpu_boost: true, hz_lock: true, battery_saver: false, brightness: false },
};
