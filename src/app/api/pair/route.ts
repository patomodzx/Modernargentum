import { eq } from "drizzle-orm";
import { db } from "@/db";
import { deviceState } from "@/db/schema";
import { getDevice, toDeviceData } from "@/lib/data";
import { pushNotification } from "@/lib/notify";
import { BRAND } from "@/lib/brand";

export const dynamic = "force-dynamic";

export async function POST(req: Request) {
  const body = await req.json().catch(() => ({}) as Record<string, unknown>);
  const current = await getDevice();

  if (body.action === "start") {
    // Si llega el código de 6 dígitos que muestra el teléfono, se usa ese; si no, se genera uno de demostración.
    const given = String(body.code ?? "").replace(/\D/g, "");
    const code = /^\d{6}$/.test(given) ? given : String(Math.floor(100000 + Math.random() * 900000));
    await db
      .update(deviceState)
      .set({ adb: "pairing", pairCode: code, updatedAt: new Date() })
      .where(eq(deviceState.id, "main"));
    return Response.json({ ok: true, code });
  }

  if (body.action === "submit") {
    const code = String(body.code ?? "").replace(/\D/g, "");
    if (current.adb !== "pairing" || !current.pairCode) {
      return Response.json({ ok: false, error: "Primero inicia el emparejamiento inalámbrico." }, { status: 409 });
    }
    if (code !== current.pairCode) {
      return Response.json(
        { ok: false, error: "Código incorrecto. Revisa el código que muestra tu teléfono." },
        { status: 400 },
      );
    }
    await db
      .update(deviceState)
      .set({ adb: "paired", pairCode: null, updatedAt: new Date() })
      .where(eq(deviceState.id, "main"));
    // Notificación persistida en BD + canal de alto impacto (equivalente al canal "argentum_pairing").
    await pushNotification(
      "Emparejamiento ADB completado",
      `${BRAND.name} guardó la clave inalámbrica. Ahora conecta el dispositivo para enviar comandos ADB por Wi-Fi.`,
      "success",
    );
    const device = await getDevice();
    return Response.json({ ok: true, device: toDeviceData(device), notification: { channel: BRAND.channel, importance: "HIGH" } });
  }

  if (body.action === "connect") {
    if (current.adb !== "paired" && current.adb !== "connected") {
      return Response.json({ ok: false, error: "Empareja primero el dispositivo con el código de 6 dígitos." }, { status: 409 });
    }
    if (current.shizuku !== "on") {
      return Response.json({ ok: false, error: "Conecta Shizuku antes de abrir el puente ADB." }, { status: 409 });
    }
    await db
      .update(deviceState)
      .set({ adb: "connected", pairCode: null, updatedAt: new Date() })
      .where(eq(deviceState.id, "main"));
    await pushNotification(
      "Dispositivo ADB conectado",
      "adb connect 192.168.1.42:38291 → device. El puente Shizuku + ADB está listo.",
      "success",
    );
    const device = await getDevice();
    return Response.json({ ok: true, device: toDeviceData(device), serial: "192.168.1.42:38291" });
  }

  if (body.action === "notify") {
    await pushNotification(
      "Notificación de prueba",
      `Canal ${BRAND.channel} activo: así se ve el aviso de emparejamiento y de las partidas.`,
      "info",
    );
    return Response.json({ ok: true, channel: BRAND.channel });
  }

  if (body.action === "reset") {
    await db
      .update(deviceState)
      .set({ adb: "off", pairCode: null, updatedAt: new Date() })
      .where(eq(deviceState.id, "main"));
    const device = await getDevice();
    return Response.json({ ok: true, device: toDeviceData(device) });
  }

  return Response.json({ ok: false, error: "Acción desconocida" }, { status: 400 });
}
