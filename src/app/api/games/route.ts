import { eq } from "drizzle-orm";
import { db } from "@/db";
import { aiMemory, gameConfigs, games, sessions } from "@/db/schema";
import { GENRES, GAMES, PROFILE_PACK } from "@/lib/catalog";

export const dynamic = "force-dynamic";

const PALETTE = ["#f472b6", "#60a5fa", "#fbbf24", "#4ade80", "#fb7185", "#a78bfa"];

export async function POST(req: Request) {
  const body = await req.json().catch(() => ({}) as Record<string, unknown>);
  const name = String(body.name ?? "").trim();
  const pkg = String(body.package ?? "").trim();
  const genre = String(body.genre ?? "fps");
  if (name.length < 2) return Response.json({ ok: false, error: "Escribe el nombre del juego" }, { status: 400 });
  if (!GENRES.some((g) => g.id === genre)) return Response.json({ ok: false, error: "Género inválido" }, { status: 400 });

  const id = `custom-${Date.now().toString(36)}`;
  const count = await db.select({ id: games.id }).from(games);
  const color = PALETTE[count.length % PALETTE.length];
  await db.insert(games).values({
    id,
    name,
    packageName: pkg || `com.example.${id}`,
    genre,
    color,
    image: null,
    custom: true,
  });
  await db.insert(gameConfigs).values({ gameId: id, profilePack: PROFILE_PACK }).onConflictDoNothing();
  const [game] = await db.select().from(games).where(eq(games.id, id));
  return Response.json({ ok: true, game });
}

export async function DELETE(req: Request) {
  const url = new URL(req.url);
  const id = url.searchParams.get("id") ?? "";
  if (!id.startsWith("custom-")) {
    return Response.json({ ok: false, error: "Solo se pueden quitar juegos añadidos a mano" }, { status: 400 });
  }
  if (GAMES.some((g) => g.id === id)) {
    return Response.json({ ok: false, error: "Los juegos del catálogo no se pueden quitar" }, { status: 400 });
  }
  await db.delete(gameConfigs).where(eq(gameConfigs.gameId, id));
  await db.delete(aiMemory).where(eq(aiMemory.gameId, id));
  await db.delete(sessions).where(eq(sessions.gameId, id));
  await db.delete(games).where(eq(games.id, id));
  return Response.json({ ok: true });
}
