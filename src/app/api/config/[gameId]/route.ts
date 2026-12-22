import { eq } from "drizzle-orm";
import { db } from "@/db";
import { deviceState, gameConfigs } from "@/db/schema";
import {
  getConfig,
  getAi,
  getGame,
  getRecentSessions,
  getSessionStats,
  toConfigData,
  toMemoryData,
  toSessionData,
} from "@/lib/data";
import { nextTweak, recommend } from "@/lib/ai";
import { PROFILE_PACK } from "@/lib/catalog";
import { pushNotification } from "@/lib/notify";

export const dynamic = "force-dynamic";

type Ctx = { params: Promise<{ gameId: string }> };

const FLUIDITY_IDS = new Set(["off", "balanced", "smooth", "max"]);
const AI_IDS = new Set(["off", "learn", "best"]);
const RENDERER_IDS = new Set(["default", "angle", "upToDate"]);
const MODE_IDS = new Set(["auto", "performance", "standard", "battery"]);

export async function GET(_req: Request, { params }: Ctx) {
  const { gameId } = await params;
  const game = await getGame(gameId);
  if (!game) return Response.json({ ok: false, error: "Juego no encontrado" }, { status: 404 });
  const [config, memory, stats, recent] = await Promise.all([
    getConfig(gameId),
    getAi(gameId),
    getSessionStats(gameId),
    getRecentSessions(gameId),
  ]);
  const mem = memory ? toMemoryData(memory) : null;
  return Response.json({
    ok: true,
    game,
    config: toConfigData(config),
    memory: mem,
    stats,
    recent: recent.map(toSessionData),
    nextTweak: nextTweak(memory?.attempts ?? 0),
    recommendation: recommend(stats),
  });
}

export async function POST(req: Request, { params }: Ctx) {
  const { gameId } = await params;
  const body = await req.json().catch(() => ({}) as Record<string, unknown>);
  const game = await getGame(gameId);
  if (!game) return Response.json({ ok: false, error: "Juego no encontrado" }, { status: 404 });
  const current = await getConfig(gameId);

  const setCfg = async (patch: Record<string, unknown>) => {
    await db
      .update(gameConfigs)
      .set({ ...(patch as Partial<typeof gameConfigs.$inferInsert>), updatedAt: new Date() })
      .where(eq(gameConfigs.gameId, gameId));
    return getConfig(gameId);
  };

  if (body.action === "repair") {
    const fixes = [
      "Hz que quedaron fijos: devueltos a modo Por juego",
      "Animaciones que quedaron a 0.5x en todo el sistema: reaplicadas solo al juego",
      "Restricciones de standby que el sistema deshizo: eliminadas",
      "Canal de notificaciones de emparejamiento recreado",
    ];
    await pushNotification(`${game.name}: autorreparación completada`, `${fixes.length} verificaciones corregidas.`, "ai");
    const cfg = await setCfg({ fixedRes: true, resScale: 80 });
    return Response.json({ ok: true, fixes, config: toConfigData(cfg) });
  }

  if (body.action === "optimize") {
    const isShooter = ["fps", "battle"].includes(game.genre);
    const plugins = isShooter ? ["gpu_boost", "touch_boost", "thermal_guard"] : ["cpu_boost", "standby_clear", "thermal_guard"];
    const cfg = await setCfg({
      fluidity: "smooth",
      mode: "performance",
      plugins,
      dpi: isShooter ? 200 : 0,
      fixedRes: true,
      resScale: 80,
      fpsCap: 0,
    });
    const [dev] = await db.select().from(deviceState).where(eq(deviceState.id, "main"));
    await db
      .update(deviceState)
      .set({ tweaks: { ...dev.tweaks, cpu_boost: true, standby_clear: true, screen_stable: true }, profile: "custom", updatedAt: new Date() })
      .where(eq(deviceState.id, "main"));
    const applied = [
      "Fluidez Fluido (90 FPS)",
      `Plugins: ${plugins.length} activados`,
      isShooter ? "Mira 200 DPI" : "Mira normal",
      "Modo Rendimiento",
      "Resolución fija al 80 %",
      "CPU Boost + standby + pantalla estable en el sistema",
    ];
    await pushNotification(`${game.name} optimizado`, applied.slice(0, 3).join(" · "), "success");
    return Response.json({ ok: true, applied, config: toConfigData(cfg) });
  }

  if (body.action === "reset") {
    const cfg = await setCfg({
      fluidity: "off",
      aiMode: "off",
      plugins: [],
      dpi: 0,
      renderer: "default",
      fpsCap: 0,
      mode: "auto",
      genreProfile: "auto",
      profilePack: PROFILE_PACK,
      fixedRes: true,
      resScale: 80,
    });
    await pushNotification(`${game.name}: ajustes quitados`, "El juego volvió a su configuración predeterminada.", "info");
    return Response.json({ ok: true, config: toConfigData(cfg) });
  }

  const patch: Record<string, unknown> = {};
  const strFields: [string, Set<string>][] = [
    ["fluidity", FLUIDITY_IDS],
    ["aiMode", AI_IDS],
    ["renderer", RENDERER_IDS],
    ["mode", MODE_IDS],
  ];
  for (const [k, allowed] of strFields) {
    if (typeof body[k] === "string" && allowed.has(body[k] as string)) patch[k] = body[k];
  }
  if (typeof body.genreProfile === "string") patch.genreProfile = body.genreProfile;
  const numFields: [string, number, number][] = [
    ["dpi", 0, 400],
    ["fpsCap", 0, 240],
    ["resScale", 50, 100],
  ];
  for (const [k, min, max] of numFields) {
    if (typeof body[k] === "number" && Number.isFinite(body[k])) patch[k] = Math.min(max, Math.max(min, Math.round(body[k] as number)));
  }
  if (typeof body.fixedRes === "boolean") patch.fixedRes = body.fixedRes;
  if (Array.isArray(body.plugins)) patch.plugins = body.plugins.filter((x: unknown): x is string => typeof x === "string");
  if (Array.isArray(body.profilePack)) patch.profilePack = body.profilePack.filter((x: unknown): x is string => typeof x === "string");

  if (!Object.keys(patch).length) {
    return Response.json({ ok: false, error: "Nada que actualizar" }, { status: 400 });
  }
  // Tocar cualquier función a mano convierte el perfil en Personalizado.
  if (Object.keys(patch).some((k) => k !== "genreProfile")) {
    await db.update(deviceState).set({ profile: "custom" }).where(eq(deviceState.id, "main"));
  }
  const cfg = await setCfg(patch);
  void current;
  return Response.json({ ok: true, config: toConfigData(cfg) });
}
