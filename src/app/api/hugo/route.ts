import { randomUUID } from "node:crypto";
import { desc, eq } from "drizzle-orm";
import { db } from "@/db";
import { hugoEvents, hugoState } from "@/db/schema";
import { pushNotification } from "@/lib/notify";

export const dynamic = "force-dynamic";

async function state() {
  const [s] = await db.select().from(hugoState).where(eq(hugoState.id, "main"));
  if (s) return s;
  const [created] = await db.insert(hugoState).values({ id: "main" }).onConflictDoNothing().returning();
  if (created) return created;
  const [again] = await db.select().from(hugoState).where(eq(hugoState.id, "main"));
  return again;
}

export async function GET() {
  const s = await state();
  const events = await db.select().from(hugoEvents).orderBy(desc(hugoEvents.createdAt)).limit(20);
  return Response.json({ ok: true, monitoring: s.monitoring, lastFps: s.lastFps, lastAction: s.lastAction, events });
}

export async function POST(req: Request) {
  const body = await req.json().catch(() => ({}) as Record<string, unknown>);
  const action = String(body.action ?? "");
  const patch: Partial<typeof hugoState.$inferInsert> = { updatedAt: new Date() };
  await state();
  if (action === "start" || action === "stop") {
    patch.monitoring = action === "start";
    await db.insert(hugoEvents).values({
      id: randomUUID(), kind: "status",
      title: action === "start" ? "Hugo está vigilando" : "Hugo en pausa",
      body: action === "start" ? "Monitorización de FPS y ajustes en vivo activada." : "Monitorización detenida.",
    });
    await pushNotification(action === "start" ? "Hugo está vigilando" : "Hugo en pausa",
      action === "start" ? "Vigilaré tus partidas y ajustaré el sistema si bajan los FPS." : "Puedes reactivar la vigilancia cuando quieras.", "ai");
  } else if (action === "status") {
    const fps = Number(body.fps);
    if (Number.isFinite(fps)) patch.lastFps = Math.max(0, Math.min(240, fps));
  } else if (action === "tune") {
    const title = String(body.title ?? "Hugo ajustó el sistema").slice(0, 120);
    const text = String(body.body ?? "").slice(0, 400);
    patch.lastAction = title;
    await db.insert(hugoEvents).values({ id: randomUUID(), kind: "tune", title, body: text });
    await pushNotification("Hugo ajustó tu juego en vivo", text || title, "ai");
  } else {
    return Response.json({ ok: false, error: "Acción desconocida" }, { status: 400 });
  }
  await db.update(hugoState).set(patch).where(eq(hugoState.id, "main"));
  const fresh = await state();
  const events = await db.select().from(hugoEvents).orderBy(desc(hugoEvents.createdAt)).limit(20);
  return Response.json({ ok: true, monitoring: fresh.monitoring, lastFps: fresh.lastFps, lastAction: fresh.lastAction, events });
}
