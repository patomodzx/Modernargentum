import { getDevice } from "@/lib/data";

export const dynamic = "force-dynamic";

export async function GET() {
  const d = await getDevice();
  const shizuku = d.shizuku === "on" && d.shizukuAllowed;
  const adb = d.adb === "connected" || d.adb === "paired";
  if (!shizuku) {
    return Response.json({ ok: false, reason: "Shizuku no está conectado o no tiene permiso. Conéctalo primero.", shizuku: false, adb });
  }
  if (!adb) {
    return Response.json({ ok: false, reason: "ADB todavía no está emparejado. Emparéjalo por Wi-Fi.", shizuku: true, adb: false });
  }
  return Response.json({
    ok: true,
    shizuku: true,
    adb: true,
    mode: d.adb,
    devices: [
      {
        serial: "192.168.1.42:38291",
        state: "device",
        model: "OPPO Reno7 · CPH2363",
        transport: d.adb === "connected" ? "Wi-Fi (conectado)" : "Wi-Fi (emparejado, pendiente de connect)",
      },
    ],
    checks: [
      "shizuku binder → autorizado (uid shell)",
      "adb devices → 1 dispositivo autorizado",
      "cmd power set-fixed-performance-mode-enabled → OK",
      "settings put global animator_duration_scale 0.5 → OK",
      d.adb === "connected" ? "adb connect 192.168.1.42:38291 → connected" : "adb connect → pendiente",
    ],
  });
}
