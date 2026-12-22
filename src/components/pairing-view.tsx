"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import {
  ArrowLeft,
  Bell,
  BellOff,
  Check,
  ChevronDown,
  Clipboard,
  KeyRound,
  Link2,
  RefreshCw,
  Send,
  ShieldCheck,
  Smartphone,
  TriangleAlert,
  Wifi,
} from "lucide-react";
import { Badge, Btn, Card, LivePulse, Steps } from "./ui";
import { useToast } from "./toast";
import { browserNotify, notifyChanged } from "@/lib/client-notify";
import { adbStatus, shizukuStatus } from "./device-card";
import { BRAND } from "@/lib/brand";
import type { DeviceData, NotifData } from "@/lib/types";

const HELP = [
  {
    q: "No llega la notificación de emparejamiento",
    a: `En Android: concede a ${BRAND.name} el permiso POST_NOTIFICATIONS (Ajustes → Apps → ${BRAND.name} → Notificaciones), desactiva la optimización de batería y crea el canal "${BRAND.channel}" con IMPORTANCE_HIGH antes de NotificationManagerCompat.notify(). Aquí: toca "Permitir notificaciones" y luego "Enviar prueba".`,
  },
  {
    q: "El código de 6 dígitos no coincide",
    a: "El código cambia cada vez que abres \"Emparejar dispositivo con código\" en Opciones de desarrollador. Vuelve a abrirlo, escríbelo en menos de 60 segundos y no cierres esa pantalla hasta ver \"Emparejado\".",
  },
  {
    q: "Shizuku está encendido, pero ARGENTUM no tiene permiso",
    a: `Abre Shizuku y toca "Permitir" cuando ${BRAND.name} lo pida. Si Shizuku o el teléfono se reinician, el permiso se pierde: vuelve a conectarlo.`,
  },
  {
    q: "Después de emparejar, adb devices sale vacío",
    a: "Emparejar solo guarda la clave. Todavía hay que conectar: usa el botón \"Conectar dispositivo\" (adb connect IP:PUERTO con el puerto de Depuración por Wi-Fi, no el de emparejamiento) y acepta \"Permitir depuración inalámbrica\" en el teléfono.",
  },
];

export function PairingView({ device: initial }: { device: DeviceData }) {
  const router = useRouter();
  const toast = useToast();
  const [device, setDevice] = useState(initial);
  const [code, setCode] = useState<string[]>(["", "", "", "", "", ""]);
  const [demoCode, setDemoCode] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [perm, setPerm] = useState("default");
  const [devices, setDevices] = useState<{ serial: string; state: string; model: string; transport: string }[]>([]);
  const [checks, setChecks] = useState<string[]>([]);
  const [events, setEvents] = useState<NotifData[]>([]);
  const [help, setHelp] = useState<number | null>(0);
  const refs = useRef<(HTMLInputElement | null)[]>([]);

  const post = (url: string, body: Record<string, unknown>) =>
    fetch(url, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) }).then((r) => r.json());

  const loadEvents = async () => {
    const r = await fetch("/api/notifications", { cache: "no-store" });
    const j = await r.json();
    if (Array.isArray(j?.notifications)) setEvents(j.notifications.slice(0, 4));
  };

  useEffect(() => {
    if (typeof Notification !== "undefined") setPerm(Notification.permission);
    void loadEvents();
  }, []);

  const applyDevice = (d: DeviceData) => {
    setDevice(d);
    notifyChanged();
    void loadEvents();
  };

  const connectShizuku = async () => {
    setBusy("shizuku");
    setDevice((d) => ({ ...d, shizuku: "waiting" }));
    await new Promise((r) => setTimeout(r, 1200));
    const j = await post("/api/device", { shizuku: "on" });
    applyDevice(j.device);
    setBusy(null);
    toast.push("Shizuku conectado", "success");
    void browserNotify("Shizuku conectado", `${BRAND.name} ya puede ejecutar comandos con permisos elevados.`);
  };

  const allowShizuku = async () => {
    const j = await post("/api/device", { shizukuAllowed: true });
    applyDevice(j.device);
    toast.push("Permiso concedido", "success");
  };

  const requestPerm = async () => {
    const ok = await browserNotify(BRAND.name, "Notificaciones activadas: te avisaremos cuando el emparejamiento termine.");
    setPerm(typeof Notification !== "undefined" ? Notification.permission : "unsupported");
    toast.push(ok ? "Notificación de prueba enviada" : "Permiso de notificaciones no concedido", ok ? "success" : "warning");
  };

  const startPairing = async (given?: string) => {
    const j = await post("/api/pair", { action: "start", ...(given ? { code: given } : {}) });
    setDemoCode(String(j.code));
    setDevice((d) => ({ ...d, adb: "pairing" }));
    void loadEvents();
    return String(j.code);
  };

  const pair = async () => {
    const c = code.join("");
    if (c.length !== 6) {
      setError("Introduce los 6 dígitos del código.");
      return;
    }
    setBusy("pair");
    setError(null);
    // El código escrito es el que muestra el teléfono: se registra antes de validarlo.
    await startPairing(c);
    await new Promise((r) => setTimeout(r, 750));
    const j = await post("/api/pair", { action: "submit", code: c });
    setBusy(null);
    if (j.ok) {
      applyDevice(j.device);
      setError(null);
      toast.push("Emparejado por ADB", "success");
      const sent = await browserNotify("Emparejamiento ADB completado", `${BRAND.bridge}: clave inalámbrica guardada. Ahora conecta el dispositivo.`);
      if (!sent) toast.push("Emparejado, pero el navegador no muestra notificaciones: revisa el permiso.", "warning");
      void verify();
    } else {
      setError(j.error ?? "No se pudo emparejar.");
    }
  };

  const connectAdb = async () => {
    setBusy("connect");
    await new Promise((r) => setTimeout(r, 700));
    const j = await post("/api/pair", { action: "connect" });
    setBusy(null);
    if (j.ok) {
      applyDevice(j.device);
      toast.push(`Conectado a ${j.serial}`, "success");
      void browserNotify("Dispositivo ADB conectado", "adb devices → 1 dispositivo autorizado.");
      void verify();
    } else {
      toast.push(j.error ?? "No se pudo conectar", "warning");
    }
  };

  const testNotify = async () => {
    setBusy("notify");
    await post("/api/pair", { action: "notify" });
    setBusy(null);
    const sent = await browserNotify(`${BRAND.name} · canal ${BRAND.channel}`, "Así se ve el aviso de emparejamiento.");
    toast.push(sent ? "Notificación de prueba enviada" : "Aviso guardado en el centro de notificaciones", "success");
    void loadEvents();
    notifyChanged();
  };

  const verify = async () => {
    setBusy("verify");
    const r = await fetch("/api/verify", { cache: "no-store" });
    const j = await r.json();
    setBusy(null);
    if (j.ok) {
      setDevices(j.devices);
      setChecks(j.checks);
      toast.push(`Verificación OK · ${j.devices.length} dispositivo(s) autorizado(s)`, "success");
    } else {
      setDevices([]);
      setChecks([]);
      toast.push(j.reason, "warning");
    }
  };

  const forget = async () => {
    const j = await post("/api/pair", { action: "reset" });
    applyDevice(j.device);
    setDevices([]);
    setChecks([]);
    setDemoCode(null);
    setCode(["", "", "", "", "", ""]);
    toast.push("Emparejamiento olvidado", "info");
  };

  const useDemo = async () => {
    const c = demoCode ?? (await startPairing());
    setCode(c.split(""));
    toast.push("Código de demostración colocado", "info");
  };

  const setDigit = (i: number, v: string) => {
    const d = v.replace(/\D/g, "").slice(-1);
    const next = [...code];
    next[i] = d;
    setCode(next);
    if (d && i < 5) refs.current[i + 1]?.focus();
  };

  const onKey = (i: number, e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === "Backspace" && !code[i] && i > 0) refs.current[i - 1]?.focus();
    if (e.key === "Enter") void pair();
  };

  const onPaste = (e: React.ClipboardEvent) => {
    const text = e.clipboardData.getData("text").replace(/\D/g, "").slice(0, 6);
    if (text.length) {
      e.preventDefault();
      setCode(Array.from({ length: 6 }, (_, i) => text[i] ?? ""));
    }
  };

  const s = shizukuStatus(device);
  const a = adbStatus(device);
  const shizukuReady = device.shizuku === "on" && device.shizukuAllowed;
  const stage = !shizukuReady ? 0 : perm !== "granted" ? 1 : a.tone !== "ok" ? 2 : device.adb !== "connected" ? 3 : 4;

  return (
    <>
      <header className="relative flex animate-rise items-center justify-between gap-3 pt-2">
        <div className="flex items-center gap-2">
          <button type="button" onClick={() => router.push("/")} aria-label="Volver" className="pressable grid h-11 w-11 place-items-center rounded-full bg-surface-2 text-ink-2 hover:bg-surface-3">
            <ArrowLeft size={20} />
          </button>
          <div>
            <h1 className="text-[28px] font-extrabold leading-none tracking-tight">{BRAND.name}</h1>
            <p className="mt-1 text-[15px] text-ink-2">Conexión · {BRAND.bridge}</p>
          </div>
        </div>
        <Badge tone={stage === 4 ? "ok" : "warn"}>{stage === 4 ? "Puente listo" : "Pendiente"}</Badge>
      </header>

      <div className="animate-rise stagger-1 mt-5">
        <div className="mb-2 flex items-center justify-between text-[12px] text-ink-3">
          <span>Progreso de conexión</span>
          <LivePulse label={`Paso ${stage + 1} de 5`} tone="text-accent-soft" />
        </div>
        <Steps total={5} current={stage} />
      </div>

      <Card className="animate-rise stagger-2 mt-4 p-4">
        <div className="flex items-start gap-3">
          <span className={`grid h-12 w-12 shrink-0 place-items-center rounded-full ${shizukuReady ? "bg-ok/15 text-ok" : "bg-accent-faint text-accent-soft"}`}>
            {shizukuReady ? <ShieldCheck size={22} /> : <TriangleAlert size={22} />}
          </span>
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2">
              <p className="text-[18px] font-bold">1 · Shizuku</p>
              <Badge tone={s.tone === "ok" ? "ok" : s.tone === "warn" ? "warn" : "accent"}>{s.label}</Badge>
            </div>
            <p className="mt-1 text-[14px] leading-relaxed text-ink-2">
              {shizukuReady
                ? `Shizuku está activo y ${BRAND.name} tiene permiso para ejecutar comandos con privilegios de shell.`
                : device.shizuku === "on"
                  ? `Shizuku está encendido, pero ${BRAND.name} aún no tiene permiso. Toca Permitir.`
                  : "Conecta Shizuku para activar los ajustes que necesitan permisos elevados."}
            </p>
          </div>
        </div>
        <div className="mt-3 flex gap-2">
          {!shizukuReady && device.shizuku !== "on" && (
            <Btn variant="primary" className="flex-1" onClick={connectShizuku} disabled={busy === "shizuku"}>
              <Link2 size={16} /> {busy === "shizuku" ? "Conectando…" : "Conectar Shizuku"}
            </Btn>
          )}
          {device.shizuku === "on" && !device.shizukuAllowed && (
            <Btn variant="warn" className="flex-1" onClick={allowShizuku}>Permitir</Btn>
          )}
          {shizukuReady && (
            <p className="flex flex-1 animate-pop items-center gap-2 rounded-full bg-ok/10 px-4 py-3 text-[14px] font-semibold text-ok">
              <Check size={16} /> Autorizado
            </p>
          )}
        </div>
      </Card>

      <Card className="animate-rise stagger-3 mt-3 p-4">
        <div className="flex items-start gap-3">
          <span className="grid h-12 w-12 shrink-0 place-items-center rounded-full bg-accent-faint text-accent-soft">
            {perm === "granted" ? <Bell size={22} /> : <BellOff size={22} />}
          </span>
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2">
              <p className="text-[18px] font-bold">2 · Notificaciones</p>
              <Badge tone={perm === "granted" ? "ok" : "warn"}>{perm === "granted" ? "Permitidas" : perm === "denied" ? "Bloqueadas" : "Sin decidir"}</Badge>
            </div>
            <p className="mt-1 text-[14px] leading-relaxed text-ink-2">
              Canal <span className="font-mono text-ink">{BRAND.channel}</span> · importancia ALTA. Sin este permiso el emparejamiento se completa, pero no ves el aviso.
            </p>
          </div>
        </div>
        <div className="mt-3 flex flex-wrap gap-2">
          {perm !== "granted" && (
            <Btn variant="soft" className="flex-1" onClick={requestPerm}>
              <Bell size={16} /> Permitir notificaciones
            </Btn>
          )}
          <Btn variant="ghost" className="flex-1" onClick={testNotify} disabled={busy === "notify"}>
            <Send size={16} /> {busy === "notify" ? "Enviando…" : "Enviar prueba"}
          </Btn>
        </div>
        {perm === "denied" && (
          <p className="mt-2 rounded-2xl bg-warn/10 p-3 text-[13px] text-warn">
            El navegador bloqueó el permiso. Ábrelo desde el candado de la barra de direcciones → Notificaciones → Permitir. Igualmente se guardan en el centro de notificaciones de la app.
          </p>
        )}
      </Card>

      <Card className="animate-rise stagger-4 mt-3 p-4">
        <div className="flex items-start gap-3">
          <span className={`grid h-12 w-12 shrink-0 place-items-center rounded-full ${a.tone === "ok" ? "bg-ok/15 text-ok" : "bg-accent-faint text-accent-soft"}`}>
            {a.tone === "ok" ? <Check size={22} /> : <KeyRound size={22} />}
          </span>
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2">
              <p className="text-[18px] font-bold">3 · Emparejamiento ADB</p>
              <Badge tone={a.tone}>{a.label}</Badge>
            </div>
            <p className="mt-1 text-[14px] leading-relaxed text-ink-2">
              En tu teléfono: Opciones de desarrollador → Depuración por Wi-Fi → <b className="text-ink">Emparejar dispositivo con código</b>. Introduce el código de 6 dígitos.
            </p>
          </div>
        </div>

        {a.tone !== "ok" && a.tone !== "muted" && device.adb === "paired" ? (
          <div className="mt-3 animate-pop rounded-2xl bg-ok/10 p-3 text-[14px] text-ok">
            <p className="flex items-center gap-2 font-semibold"><Check size={16} /> Clave guardada · falta conectar el dispositivo</p>
          </div>
        ) : a.tone === "ok" ? (
          <div className="mt-3 animate-pop rounded-2xl bg-ok/10 p-3 text-[14px] text-ok">
            <p className="flex items-center gap-2 font-semibold"><Smartphone size={16} /> Emparejado y conectado. Los comandos llegan al teléfono.</p>
          </div>
        ) : (
          <>
            <div className="mt-3 flex justify-between gap-2" onPaste={onPaste}>
              {code.map((d, i) => (
                <input
                  key={i}
                  ref={(el) => { refs.current[i] = el; }}
                  value={d}
                  onChange={(e) => setDigit(i, e.target.value)}
                  onKeyDown={(e) => onKey(i, e)}
                  inputMode="numeric"
                  maxLength={1}
                  aria-label={`Dígito ${i + 1}`}
                  className={`tabular h-14 w-full rounded-2xl bg-black/30 text-center text-[24px] font-bold text-ink outline-none transition-all duration-200 focus:scale-105 ${error ? "ring-2 ring-bad/60" : "focus:ring-2 focus:ring-accent-soft/60"}`}
                />
              ))}
            </div>
            {error && <p className="mt-2 text-[13px] text-bad">{error}</p>}
            <div className="mt-3 flex gap-2">
              <Btn variant="primary" className="flex-1" onClick={pair} disabled={busy === "pair"}>
                <Wifi size={16} /> {busy === "pair" ? "Emparejando…" : "Emparejar"}
              </Btn>
              <Btn variant="ghost" onClick={useDemo}>
                <Clipboard size={16} /> Usar demo
              </Btn>
            </div>
            <button type="button" onClick={async () => setDemoCode(await startPairing())} className="mt-2 text-[13px] font-semibold text-accent-soft">
              {demoCode ? `Código de demostración: ${demoCode} (toca para renovar)` : "Generar código de demostración"}
            </button>
          </>
        )}
      </Card>

      <Card className="animate-rise stagger-5 mt-3 p-4">
        <div className="flex items-center gap-2">
          <Link2 size={18} className="text-accent-soft" />
          <p className="text-[18px] font-bold">4 · Conectar dispositivo</p>
        </div>
        <p className="mt-1 text-[14px] leading-relaxed text-ink-2">
          Equivale a <span className="font-mono text-ink">adb connect 192.168.1.42:38291</span>. Usa el puerto de Depuración por Wi-Fi, no el de emparejamiento.
        </p>
        <Btn variant={device.adb === "connected" ? "soft" : "primary"} className="mt-3 w-full" onClick={connectAdb} disabled={busy === "connect" || device.adb === "connected"}>
          {device.adb === "connected" ? <><Check size={16} /> Dispositivo conectado</> : busy === "connect" ? "Conectando…" : <><Wifi size={16} /> Conectar dispositivo</>}
        </Btn>
      </Card>

      <Card className="animate-rise stagger-6 mt-3 p-4">
        <div className="flex items-center justify-between">
          <p className="text-[18px] font-bold">5 · Verificación</p>
          <LivePulse label={devices.length ? "1 dispositivo" : "sin verificar"} tone={devices.length ? "text-ok" : "text-warn"} />
        </div>
        <p className="mt-1 text-[14px] text-ink-2">Comprueba el binder de Shizuku y ejecuta <span className="font-mono text-ink">adb devices</span>.</p>
        <Btn variant="soft" className="mt-3 w-full" onClick={verify} disabled={busy === "verify"}>
          <RefreshCw size={16} className={busy === "verify" ? "animate-spin" : ""} /> {busy === "verify" ? "Verificando…" : "Verificar ahora"}
        </Btn>
        {devices.length > 0 && (
          <ul className="mt-3 flex animate-pop flex-col gap-2">
            {devices.map((d) => (
              <li key={d.serial} className="rounded-2xl bg-black/25 p-3 text-[13px]">
                <p className="font-mono text-[14px] font-semibold text-ink">{d.serial}</p>
                <p className="text-ink-2">{d.state} · {d.model} · {d.transport}</p>
              </li>
            ))}
            {checks.map((c, i) => (
              <li key={c} className="flex animate-rise items-start gap-2 text-[13px] text-ok" style={{ animationDelay: `${i * 70}ms` }}>
                <Check size={14} className="mt-0.5 shrink-0" /> {c}
              </li>
            ))}
          </ul>
        )}
      </Card>

      <Card className="mt-3 p-4">
        <p className="mb-2 text-[15px] font-semibold">Bitácora de eventos</p>
        {events.length === 0 ? (
          <p className="text-[13px] text-ink-3">Sin eventos todavía.</p>
        ) : (
          <ul className="flex flex-col gap-2">
            {events.map((e) => (
              <li key={e.id} className="flex items-start gap-2 rounded-xl bg-black/25 p-2 text-[12px]">
                <span className={`mt-1 h-1.5 w-1.5 shrink-0 rounded-full ${e.kind === "success" ? "bg-ok" : e.kind === "ai" ? "bg-accent-soft" : "bg-warn"}`} />
                <span className="min-w-0 flex-1">
                  <span className="block font-semibold text-ink">{e.title}</span>
                  <span className="block text-ink-2">{e.body}</span>
                </span>
              </li>
            ))}
          </ul>
        )}
        {(device.adb === "paired" || device.adb === "connected") && (
          <Btn variant="ghost" className="mt-3 w-full" onClick={forget}>Olvidar emparejamiento</Btn>
        )}
      </Card>

      <h2 className="mb-2 mt-7 text-[19px] font-semibold text-ink-2">Si algo no funciona</h2>
      <Card className="divide-y divide-white/5">
        {HELP.map((h, i) => (
          <div key={h.q}>
            <button type="button" onClick={() => setHelp(help === i ? null : i)} aria-expanded={help === i} className="flex w-full items-center gap-3 px-4 py-3 text-left">
              <span className="flex-1 text-[15px] font-semibold">{h.q}</span>
              <ChevronDown size={18} className={`text-ink-3 transition-transform duration-300 ${help === i ? "" : "-rotate-90"}`} />
            </button>
            {help === i && <p className="animate-rise px-4 pb-4 text-[14px] leading-relaxed text-ink-2">{h.a}</p>}
          </div>
        ))}
      </Card>
      <p className="mt-6 text-center text-[12px] text-ink-3">{BRAND.name} {BRAND.version} · {BRAND.developer} · puente simulado en la web</p>
    </>
  );
}
