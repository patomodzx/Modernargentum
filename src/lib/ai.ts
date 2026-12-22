import { AI_MODES, FLUIDITY, type AiMode, type Fluidity } from "./catalog";

export type RuntimeConfig = {
  fluidity: Fluidity;
  aiMode: AiMode;
  dpi: number;
  renderer: string;
  fpsCap: number;
  mode: string;
  plugins: string[];
};

export const LEARN_TWEAKS: { id: string; label: string; apply: (c: RuntimeConfig) => RuntimeConfig }[] = [
  { id: "fluidity:balanced", label: "Fluidez Equilibrado", apply: (c) => ({ ...c, fluidity: "balanced" }) },
  { id: "dpi:200", label: "Mira 200 DPI", apply: (c) => ({ ...c, dpi: 200 }) },
  { id: "fluidity:smooth", label: "Fluidez Fluido", apply: (c) => ({ ...c, fluidity: "smooth" }) },
  { id: "mode:performance", label: "Modo Rendimiento", apply: (c) => ({ ...c, mode: "performance" }) },
  { id: "dpi:300", label: "Mira 300 DPI", apply: (c) => ({ ...c, dpi: 300 }) },
  { id: "renderer:angle", label: "Renderizador ANGLE", apply: (c) => ({ ...c, renderer: "angle" }) },
  { id: "fluidity:max", label: "Fluidez Máximo", apply: (c) => ({ ...c, fluidity: "max" }) },
];

export function nextTweak(attempts: number) {
  return LEARN_TWEAKS[Math.abs(attempts) % LEARN_TWEAKS.length];
}

export function applyTweak(c: RuntimeConfig, id: string | null): { cfg: RuntimeConfig; label: string | null } {
  if (!id) return { cfg: c, label: null };
  const t = LEARN_TWEAKS.find((x) => x.id === id);
  return t ? { cfg: t.apply(c), label: t.label } : { cfg: c, label: null };
}

export function applyBest(c: RuntimeConfig, best: Record<string, string | number> | null | undefined): RuntimeConfig {
  if (!best) return c;
  const out: RuntimeConfig = { ...c };
  if (typeof best.fluidity === "string" && best.fluidity !== "off") out.fluidity = best.fluidity as Fluidity;
  if (typeof best.dpi === "number") out.dpi = best.dpi;
  if (typeof best.mode === "string") out.mode = best.mode;
  if (typeof best.renderer === "string") out.renderer = best.renderer;
  return out;
}

export function bestFromTweak(id: string): Record<string, string | number> {
  const [k, v] = id.split(":");
  if (k === "dpi") return { dpi: Number(v) };
  return { [k]: v };
}

export function sessionScore(s: { avgFps: number; low1: number; jank: number }) {
  return s.avgFps * 0.6 + s.low1 * 0.4 - s.jank * 0.15;
}

export function describeFluidity(id: string) {
  return FLUIDITY.find((f) => f.id === id) ?? FLUIDITY[0];
}

export function describeAi(id: string) {
  return AI_MODES.find((m) => m.id === id) ?? AI_MODES[0];
}

export function recommend(stats: { avgFps: number; low1: number } | null) {
  if (!stats) {
    return {
      title: "Aún no hay partidas medidas",
      lines: ["Juega una partida con Fluidez activada para que la IA tenga datos reales de este juego."],
    };
  }
  const avg = Math.round(stats.avgFps);
  const low = Math.round(stats.low1);
  if (avg >= 85 && low >= 70) {
    return { title: "Va sobrado", lines: [`Promedio ${avg} FPS · 1% low ${low}. Puedes subir a Fluidez Máximo para elevar el techo.`] };
  }
  if (avg >= 55 && low >= 45) {
    return { title: "Estable", lines: [`Promedio ${avg} FPS · 1% low ${low}. Prueba Fluidez Fluido o deja que la IA aprenda un ajuste más.`] };
  }
  return { title: "Le cuesta", lines: [`Promedio ${avg} FPS con 1% low ${low}. Prueba Fluidez Equilibrado y Mira 200 DPI; deshazlo si baja.`] };
}
