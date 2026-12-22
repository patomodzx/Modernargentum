import { randomUUID } from "node:crypto";
import { sql } from "drizzle-orm";
import { db } from "@/db";
import { aiMemory, sessions } from "@/db/schema";
import { getAi, getGame, toMemoryData } from "@/lib/data";
import { bestFromTweak, LEARN_TWEAKS, sessionScore } from "@/lib/ai";
import { pushNotification } from "@/lib/notify";

export const dynamic = "force-dynamic";

export async function POST(req: Request) {
  const body = await req.json().catch(() => ({}) as Record<string, unknown>);
  const gameId = String(body.gameId ?? "");
  const game = await getGame(gameId);
  if (!game) return Response.json({ ok: false, error: "Juego no encontrado" }, { status: 404 });

  const avgFps = Number(body.avgFps);
  const low1 = Number(body.low1);
  const jank = Number(body.jank);
  const durationSec = Number(body.durationSec);
  const score = Number(body.score);
  const heat = Number(body.heat);
  if (![avgFps, low1, jank, durationSec, score, heat].every((v) => Number.isFinite(v)) || durationSec < 5) {
    return Response.json({ ok: false, error: "Medición inválida" }, { status: 400 });
  }
  const fluidity = typeof body.fluidity === "string" ? body.fluidity : "off";
  const aiMode = typeof body.aiMode === "string" ? body.aiMode : "off";
  const tweak = typeof body.tweak === "string" && body.tweak ? body.tweak : null;

  await db.insert(sessions).values({
    id: randomUUID(),
    gameId,
    fluidity,
    aiMode,
    tweak,
    avgFps,
    low1,
    jank,
    durationSec,
    score,
    heat,
  });

  let learned = false;
  let note = "";
  if (aiMode === "learn" && tweak) {
    const mem = await getAi(gameId);
    const value = sessionScore({ avgFps, low1, jank });
    if (!mem || value > mem.bestScore) {
      const label = LEARN_TWEAKS.find((t) => t.id === tweak)?.label ?? tweak;
      note = `${label} → ${Math.round(avgFps)} FPS · 1% low ${Math.round(low1)}`;
      const best = bestFromTweak(tweak);
      await db
        .insert(aiMemory)
        .values({ gameId, best, bestScore: value, attempts: 1, note })
        .onConflictDoUpdate({
          target: aiMemory.gameId,
          set: { best, bestScore: value, attempts: sql`${aiMemory.attempts} + 1`, note, updatedAt: new Date() },
        });
      learned = true;
      await pushNotification("Hugo aprendió algo nuevo", `${game.name}: ${note}`, "ai");
    } else {
      await db
        .insert(aiMemory)
        .values({ gameId, attempts: 1 })
        .onConflictDoUpdate({
          target: aiMemory.gameId,
          set: { attempts: sql`${aiMemory.attempts} + 1`, updatedAt: new Date() },
        });
    }
  }

  const memory = await getAi(gameId);
  return Response.json({ ok: true, learned, note, memory: memory ? toMemoryData(memory) : null });
}
