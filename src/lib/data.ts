import { desc, eq, sql } from "drizzle-orm";
import { db } from "@/db";
import { aiMemory, deviceState, gameConfigs, games, modules, notifications, sessions } from "@/db/schema";
import { GAMES, MODULES, PROFILE_PACK } from "./catalog";
import type {
  DeviceData,
  GameCardData,
  GameConfigData,
  MemoryData,
  NotifData,
  SessionData,
} from "./types";

export async function ensureSeeded() {
  const rows = await db.select({ id: games.id }).from(games);
  const have = new Set(rows.map((r) => r.id));
  const missing = GAMES.filter((g) => !have.has(g.id));
  if (missing.length) {
    await db
      .insert(games)
      .values(
        missing.map((g) => ({
          id: g.id,
          name: g.name,
          packageName: g.pkg,
          genre: g.genre,
          color: g.color,
          image: g.image,
        })),
      )
      .onConflictDoNothing();
  }

  const cfgRows = await db.select({ gameId: gameConfigs.gameId }).from(gameConfigs);
  const haveCfg = new Set(cfgRows.map((c) => c.gameId));
  const missingCfg = GAMES.filter((g) => !haveCfg.has(g.id));
  if (missingCfg.length) {
    await db
      .insert(gameConfigs)
      .values(missingCfg.map((g) => ({ gameId: g.id, profilePack: PROFILE_PACK })))
      .onConflictDoNothing();
  }

  const modRows = await db.select({ id: modules.id }).from(modules);
  const haveMod = new Set(modRows.map((m) => m.id));
  const missingMod = MODULES.filter((m) => !haveMod.has(m.id));
  if (missingMod.length) {
    await db
      .insert(modules)
      .values(missingMod.map((m) => ({ id: m.id, enabled: Boolean(m.defaultOn) })))
      .onConflictDoNothing();
  }

  const dev = await db.select({ id: deviceState.id }).from(deviceState).where(eq(deviceState.id, "main"));
  if (!dev.length) {
    await db.insert(deviceState).values({ id: "main" }).onConflictDoNothing();
  }
}

export async function getDevice() {
  await ensureSeeded();
  const [d] = await db.select().from(deviceState).where(eq(deviceState.id, "main"));
  // Normaliza por si la BD tiene JSON antiguo o malformado.
  return {
    ...d,
    tweaks: d.tweaks && typeof d.tweaks === "object" && !Array.isArray(d.tweaks) ? d.tweaks : {},
    favorites: Array.isArray(d.favorites) ? d.favorites.filter((x) => typeof x === "string") : [],
  };
}

export async function getConfig(gameId: string) {
  const [c] = await db.select().from(gameConfigs).where(eq(gameConfigs.gameId, gameId));
  if (c) return c;
  const [inserted] = await db.insert(gameConfigs).values({ gameId, profilePack: PROFILE_PACK }).returning();
  return inserted;
}

export async function getGame(gameId: string) {
  const [g] = await db.select().from(games).where(eq(games.id, gameId));
  return g ?? null;
}

export async function getGameList() {
  await ensureSeeded();
  const rows = await db
    .select({ game: games, config: gameConfigs })
    .from(games)
    .leftJoin(gameConfigs, eq(games.id, gameConfigs.gameId));
  const stats = await db
    .select({
      gameId: sessions.gameId,
      avg: sql<number>`avg(${sessions.avgFps})`,
      n: sql<number>`count(*)`,
    })
    .from(sessions)
    .groupBy(sessions.gameId);
  const statMap = new Map(stats.map((s) => [s.gameId, { avg: Number(s.avg), n: Number(s.n) }]));
  const mem = await db.select().from(aiMemory);
  const memMap = new Map(mem.map((m) => [m.gameId, m]));
  return rows.map((r) => ({
    ...r.game,
    config: r.config,
    stats: statMap.get(r.game.id) ?? null,
    memory: memMap.get(r.game.id) ?? null,
  }));
}

export async function getNotifications() {
  await ensureSeeded();
  return db.select().from(notifications).orderBy(desc(notifications.createdAt)).limit(30);
}

export async function getModulesState() {
  await ensureSeeded();
  return db.select().from(modules);
}

export async function getAi(gameId: string) {
  const [m] = await db.select().from(aiMemory).where(eq(aiMemory.gameId, gameId));
  return m ?? null;
}

export async function getSessionStats(gameId: string) {
  const [s] = await db
    .select({
      avg: sql<number>`avg(${sessions.avgFps})`,
      low: sql<number>`avg(${sessions.low1})`,
      jank: sql<number>`sum(${sessions.jank})`,
      n: sql<number>`count(*)`,
    })
    .from(sessions)
    .where(eq(sessions.gameId, gameId));
  if (!s || !Number(s.n)) return null;
  return { avgFps: Number(s.avg), low1: Number(s.low), jank: Number(s.jank), count: Number(s.n) };
}

export async function getRecentSessions(gameId: string) {
  return db.select().from(sessions).where(eq(sessions.gameId, gameId)).orderBy(desc(sessions.createdAt)).limit(5);
}

export function toConfigData(c: typeof gameConfigs.$inferSelect): GameConfigData {
  const { updatedAt, ...rest } = c;
  return { ...rest, updatedAt: updatedAt.toISOString() };
}

export function toDeviceData(d: typeof deviceState.$inferSelect): DeviceData {
  const { updatedAt, ...rest } = d;
  return {
    ...rest,
    tweaks: rest.tweaks && typeof rest.tweaks === "object" && !Array.isArray(rest.tweaks) ? rest.tweaks : {},
    favorites: Array.isArray(rest.favorites) ? rest.favorites.filter((x) => typeof x === "string") : [],
    updatedAt: updatedAt.toISOString(),
  };
}

export function toNotifData(n: typeof notifications.$inferSelect): NotifData {
  const { createdAt, ...rest } = n;
  return { ...rest, createdAt: createdAt.toISOString() };
}

export function toMemoryData(m: typeof aiMemory.$inferSelect): MemoryData {
  const { updatedAt, ...rest } = m;
  return { ...rest, updatedAt: updatedAt.toISOString() };
}

export function toSessionData(s: typeof sessions.$inferSelect): SessionData {
  const { createdAt, ...rest } = s;
  return { ...rest, createdAt: createdAt.toISOString() };
}

export function toGameCards(rows: Awaited<ReturnType<typeof getGameList>>): GameCardData[] {
  return rows.map((r) => ({
    id: r.id,
    name: r.name,
    packageName: r.packageName,
    genre: r.genre,
    color: r.color,
    image: r.image,
    custom: r.custom,
    config: r.config ? toConfigData(r.config) : null,
    stats: r.stats,
    memory: r.memory ? toMemoryData(r.memory) : null,
  }));
}
