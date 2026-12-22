import { eq } from "drizzle-orm";
import { db } from "@/db";
import { deviceState } from "@/db/schema";
import { getDevice, getNotifications, toDeviceData } from "@/lib/data";
import { pushNotification } from "@/lib/notify";

export const dynamic = "force-dynamic";

export async function GET() {
  const device = await getDevice();
  const notifs = await getNotifications();
  return Response.json({
    ok: true,
    device: toDeviceData(device),
    unread: notifs.filter((n) => !n.read).length,
  });
}

export async function POST(req: Request) {
  const body = await req.json().catch(() => ({}) as Record<string, unknown>);
  const current = await getDevice();
  const patch: Partial<typeof deviceState.$inferInsert> = {};

  if (body.shizuku === "off" || body.shizuku === "waiting" || body.shizuku === "on") {
    patch.shizuku = body.shizuku;
    if (body.shizuku === "on") {
      patch.shizukuAllowed = true;
      await pushNotification(
        "Shizuku conectado",
        "ARGENTUM ya puede ejecutar comandos con permisos elevados.",
        "success",
      );
    }
  }
  if (typeof body.shizukuAllowed === "boolean") patch.shizukuAllowed = body.shizukuAllowed;
  if (typeof body.profile === "string") patch.profile = body.profile;
  if (typeof body.autoDetect === "boolean") patch.autoDetect = body.autoDetect;
  if (body.tweaks && typeof body.tweaks === "object") {
    patch.tweaks = { ...current.tweaks, ...(body.tweaks as Record<string, boolean>) };
  }
  if (Array.isArray(body.favorites)) {
    patch.favorites = body.favorites.filter((x: unknown): x is string => typeof x === "string");
  }

  if (Object.keys(patch).length) {
    await db
      .update(deviceState)
      .set({ ...patch, updatedAt: new Date() })
      .where(eq(deviceState.id, "main"));
  }
  const device = await getDevice();
  return Response.json({ ok: true, device: toDeviceData(device) });
}
