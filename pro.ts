// ─────────────────────────────────────────────────────────────
//  ARGENTUM · by PatoModzX · Team ModzX
//  Base de datos Pro: sensibilidades Free Fire por dispositivo,
//  tiers de panel, juegos soportados y presets de comunidad.
// ─────────────────────────────────────────────────────────────

export type Tier = "S" | "A" | "B" | "C" | "D";

export interface FireDevice {
  id: string;
  name: string;
  chip: string;
  ramGb: number;
  panel: string;   // panel / Hz
  tier: Tier;
  gyro: boolean;
}

export const FIRE_DEVICES: FireDevice[] = [
  { id: "iqoo-neo9",   name: "iQOO Neo 9",          chip: "Snapdragon 8 Gen 2", ramGb: 12, panel: "144 Hz AMOLED",  tier: "S", gyro: true  },
  { id: "pixel-7a",    name: "Pixel 7a",             chip: "Tensor G2",          ramGb: 8,  panel: "90 Hz OLED",     tier: "A", gyro: true  },
  { id: "poco-f5",     name: "POCO F5",              chip: "Snapdragon 7+ Gen 2",ramGb: 8,  panel: "120 Hz AMOLED",  tier: "A", gyro: true  },
  { id: "moto-g84",    name: "Moto G84",             chip: "Snapdragon 695",     ramGb: 8,  panel: "120 Hz pOLED",   tier: "A", gyro: true  },
  { id: "moto-g7",     name: "Moto G7",              chip: "Snapdragon 632",     ramGb: 4,  panel: "60 Hz LCD",      tier: "B", gyro: false },
  { id: "redmi-note12",name: "Redmi Note 12",        chip: "Snapdragon 685",     ramGb: 6,  panel: "120 Hz AMOLED",  tier: "B", gyro: true  },
  { id: "redmi-note10",name: "Redmi Note 10",        chip: "Snapdragon 678",     ramGb: 4,  panel: "60 Hz AMOLED",   tier: "B", gyro: true  },
  { id: "galaxy-a14",  name: "Galaxy A14",           chip: "Helio G80",          ramGb: 4,  panel: "60 Hz LCD",      tier: "C", gyro: false },
  { id: "redmi-9a",    name: "Redmi 9A",             chip: "Helio G25",          ramGb: 2,  panel: "60 Hz LCD",      tier: "C", gyro: false },
  { id: "galaxy-a10e", name: "Galaxy A10e",          chip: "Exynos 7884",        ramGb: 2,  panel: "60 Hz LCD",      tier: "C", gyro: false },
  { id: "xperia-z5",   name: "Xperia Z5",            chip: "Snapdragon 810",     ramGb: 3,  panel: "60 Hz IPS",      tier: "D", gyro: false },
  { id: "nexus-5x",    name: "Nexus 5X",             chip: "Snapdragon 808",     ramGb: 2,  panel: "60 Hz LCD",      tier: "D", gyro: false },
  { id: "honor-x8a",   name: "Honor X8a",            chip: "Helio G88",          ramGb: 6,  panel: "90 Hz LCD",      tier: "B", gyro: true  },
  { id: "infinix-hot12",name:"Infinix Hot 12",       chip: "Helio G85",          ramGb: 6,  panel: "90 Hz IPS",      tier: "B", gyro: true  },
];

export interface SensProfile {
  general: number; reddot: number; mira2x: number; mira4x: number; awm: number; camara: number; disparo: number;
}

const TIER_BASE: Record<Tier, SensProfile> = {
  S: { general: 190, reddot: 178, mira2x: 162, mira4x: 140, awm: 84, camara: 105, disparo: 32 },
  A: { general: 178, reddot: 166, mira2x: 152, mira4x: 128, awm: 76, camara: 100, disparo: 36 },
  B: { general: 165, reddot: 155, mira2x: 140, mira4x: 116, awm: 70, camara: 100, disparo: 40 },
  C: { general: 152, reddot: 142, mira2x: 130, mira4x: 108, awm: 65, camara: 100, disparo: 44 },
  D: { general: 148, reddot: 138, mira2x: 128, mira4x: 106, awm: 62, camara: 100, disparo: 46 },
};

export type SensStyle = "equilibrado" | "agresivo" | "preciso" | "francotirador";

export const SENS_STYLES: { id: SensStyle; label: string; desc: string }[] = [
  { id: "equilibrado",   label: "Equilibrado",   desc: "Punto de partida ideal para la mayoría." },
  { id: "agresivo",      label: "Rush Agresivo", desc: "Peleas cortas, giros rápidos, más Generale/Punto rojo." },
  { id: "preciso",       label: "Preciso 4x",    desc: "Mid-range estable: mira 4x más alta, AWM controlada." },
  { id: "francotirador", label: "Francotirador", desc: "Generale contenida, AWM y mira fija al tope." },
];

export function computeSens(device: FireDevice, style: SensStyle): SensProfile {
  const b = TIER_BASE[device.tier];
  const clamp = (v: number) => Math.max(0, Math.min(200, Math.round(v)));
  switch (style) {
    case "agresivo":
      return { general: clamp(b.general + 12), reddot: clamp(b.reddot + 14), mira2x: clamp(b.mira2x + 6), mira4x: clamp(b.mira4x - 4), awm: clamp(b.awm - 6), camara: clamp(b.camara), disparo: clamp(b.disparo - 4) };
    case "preciso":
      return { general: clamp(b.general - 8), reddot: clamp(b.reddot - 6), mira2x: clamp(b.mira2x + 4), mira4x: clamp(b.mira4x + 14), awm: clamp(b.awm + 10), camara: clamp(b.camara), disparo: clamp(b.disparo + 4) };
    case "francotirador":
      return { general: clamp(b.general - 18), reddot: clamp(b.reddot - 14), mira2x: clamp(b.mira2x - 6), mira4x: clamp(b.mira4x + 8), awm: clamp(b.awm + 22), camara: clamp(b.camara + 8), disparo: clamp(b.disparo + 6) };
    default:
      return { ...b };
  }
}

export const SENS_LABELS: { key: keyof SensProfile; label: string; hint: string }[] = [
  { key: "general", label: "General",              hint: "Sensibilidad de cámara base" },
  { key: "reddot",  label: "Punto rojo",           hint: "Mira de punto rojo / holo" },
  { key: "mira2x",  label: "Mira 2×",              hint: "Miras cortas del MP40/SCAR" },
  { key: "mira4x",  label: "Mira 4×",              hint: "Mid-range y snipers leves" },
  { key: "awm",     label: "Francotirador (AWM)",  hint: "Mira fija de largo alcance" },
  { key: "camara",  label: "Mira libre (cámara)",  hint: "Arrastre de cámara sin disparar" },
  { key: "disparo", label: "Botón de disparo",     hint: "Tamaño recomendado del botón (30–50)" },
];

export function sensToText(device: FireDevice, style: string, s: SensProfile): string {
  return [
    `ARGENTUM SENS · ${device.name} (${device.chip})`,
    `Estilo: ${style} · Rango 0-200 · by PatoModzX / Team ModzX`,
    ``,
    `General ......... ${s.general}`,
    `Punto rojo ...... ${s.reddot}`,
    `Mira 2x ......... ${s.mira2x}`,
    `Mira 4x ......... ${s.mira4x}`,
    `Francotirador ... ${s.awm}`,
    `Mira libre ...... ${s.camara}`,
    `Botón disparo ... ${s.disparo}`,
    ``,
    `Configúralo en: Ajustes → Sensibilidad dentro de Free Fire.`,
    `Afina en Entrenamiento. Sin garantías de resultado: el panel manda.`,
  ].join("\n");
}

// ── Juegos soportados por Game Space ─────────────────────────
export interface GameEntry { id: string; name: string; pkg: string | null; genre: string; hue: string }

export const GAMES: GameEntry[] = [
  { id: "ff",     name: "Garena Free Fire",     pkg: "com.dts.freefireth",   genre: "Battle Royale", hue: "#ff9d2e" },
  { id: "ffmax",  name: "Garena Free Fire MAX", pkg: "com.dts.freefiremax",  genre: "Battle Royale", hue: "#ff5d3a" },
  { id: "codm",   name: "Call of Duty Mobile",  pkg: "com.activision.callofduty.shooter", genre: "FPS", hue: "#8f9aa8" },
  { id: "pubg",   name: "PUBG Mobile",          pkg: "com.tencent.ig",       genre: "Battle Royale", hue: "#d3b25f" },
  { id: "mlbb",   name: "Mobile Legends",       pkg: "com.mobile.legends",   genre: "MOBA",          hue: "#6fb7ff" },
  { id: "wildrift", name: "Wild Rift",          pkg: "com.riotgames.wildrift", genre: "MOBA",        hue: "#c58bff" },
  { id: "genshin", name: "Genshin Impact",      pkg: "com.miHoYo.GenshinImpact", genre: "RPG",       hue: "#8fd8e6" },
  { id: "roblox", name: "Roblox",               pkg: "com.roblox.client",    genre: "UGC",           hue: "#e7e8ec" },
];

// ── Altas velocidades de FPS que el panel declara ────────────
export const FPS_TARGETS = [60, 90, 120, 144] as const;

// ── Resoluciones (wm size global, reversible) ────────────────
export const RESOLUTIONS = [
  { label: "Nativa",  cmd: "wm size reset",       scale: 1.0 },
  { label: "720p",    cmd: "wm size 720x1600",    scale: 0.72 },
  { label: "900p",    cmd: "wm size 900x2000",    scale: 0.9 },
  { label: "1080p",   cmd: "wm size 1080x2400",   scale: 1.0 },
];
