import { eq } from "drizzle-orm";
import { db } from "@/db";
import { aiMemory, sessions } from "@/db/schema";
import { getAi, getGame, getSessionStats, toMemoryData } from "@/lib/data";
import { nextTweak, recommend } from "@/lib/ai";
import { pushNotification } from "@/lib/notify";

export const dynamic = "force-dynamic";

type Ctx = { params: Promise<{ gameId: string }> };

export async function GET(_req: Request, { params }: Ctx) {
  const { gameId } = await params;
  const game = await getGame(gameId);
  if (!game) return Response.json({ ok: false, error: "Juego no encontrado" }, { status: 404 });
  const [memory, stats] = await Promise.all([getAi(gameId), getSessionStats(gameId)]);
  const mem = memory ? toMemoryData(memory) : null;
  const t = nextTweak(memory?.attempts ?? 0);
  return Response.json({
    ok: true,
    game,
    memory: mem,
    stats,
    nextTweak: t.id,
    nextTweakLabel: t.label,
    attempts: memory?.attempts ?? 0,
    recommendation: recommend(stats),
  });
}

/** Reinicia el aprendizaje y el historial de partidas de un juego. */
export async function POST(req: Request, { params }: Ctx) {
  const { gameId } = await params;
  const body = await req.json().catch(() => ({}) as Record<string, unknown>);
  if (body.action !== "reset") return Response.json({ ok: false, error: "Acción desconocida" }, { status: 400 });
  const game = await getGame(gameId);
  if (!game) return Response.json({ ok: false, error: "Juego no encontrado" }, { status: 404 });
  await db.delete(aiMemory).where(eq(aiMemory.gameId, gameId));
  await db.delete(sessions).where(eq(sessions.gameId, gameId));
  await pushNotification("Aprendizaje reiniciado", `${game.name}: se borró lo aprendido y las partidas medidas.`, "ai");
  return Response.json({ ok: true });
}
