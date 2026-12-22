import { db } from "@/db";
import { notifications } from "@/db/schema";
import { getNotifications, toNotifData } from "@/lib/data";
import { pushNotification, type NotifKind } from "@/lib/notify";

export const dynamic = "force-dynamic";

export async function GET() {
  const list = await getNotifications();
  return Response.json({ ok: true, notifications: list.map(toNotifData) });
}

export async function POST(req: Request) {
  const body = await req.json().catch(() => ({}) as Record<string, unknown>);
  const title = String(body.title ?? "").trim();
  const bodyText = String(body.body ?? "").trim();
  if (!title) return Response.json({ ok: false, error: "Falta el título" }, { status: 400 });
  const kind = (["info", "success", "warning", "ai"].includes(String(body.kind)) ? String(body.kind) : "info") as NotifKind;
  await pushNotification(title, bodyText, kind);
  const list = await getNotifications();
  return Response.json({ ok: true, notifications: list.map(toNotifData) });
}

export async function DELETE() {
  await db.update(notifications).set({ read: true });
  return Response.json({ ok: true });
}
