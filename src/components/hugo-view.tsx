"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { Activity, Brain, Pause, Play, ShieldCheck, Sparkles, Thermometer, Zap } from "lucide-react";
import { Badge, Card, Steps } from "./ui";
import { useLang } from "./lang";
import { useToast } from "./toast";
import { notifyChanged } from "@/lib/client-notify";

type Ev = { id: string; kind: string; title: string; body: string; createdAt: string };
type State = { monitoring: boolean; lastFps: number; lastAction: string; events: Ev[] };

const LADDER = [
  "CPU Boost (cmd power set-fixed-performance-mode-enabled true)",
  "Animaciones 0.5x (settings put global animator_duration_scale 0.5)",
  "Game Mode Rendimiento (cmd game mode performance <pkg>)",
  "Escudo No molestar (zen_mode 1)",
  "Apps en standby (cmd deviceidle enable all)",
];

export function HugoView() {
  const { t } = useLang();
  const toast = useToast();
  const [state, setState] = useState<State>({ monitoring: true, lastFps: 0, lastAction: "", events: [] });
  const [live, setLive] = useState({ fps: 0, low1: 0, jank: 0 });
  const [history, setHistory] = useState<number[]>([]);
  const [step, setStep] = useState(0);
  const badRef = useRef(0);
  const lastAction = useRef(0);
  const monitoringRef = useRef(true);

  useEffect(() => { monitoringRef.current = state.monitoring; }, [state.monitoring]);

  useEffect(() => {
    let alive = true;
    const load = async () => {
      try {
        const r = await fetch("/api/hugo", { cache: "no-store" });
        const j = await r.json();
        if (alive) setState({ monitoring: Boolean(j.monitoring), lastFps: Number(j.lastFps ?? 0), lastAction: String(j.lastAction ?? ""), events: j.events ?? [] });
      } catch { /* offline */ }
    };
    void load();
    window.addEventListener("ma:refresh", load);
    return () => { alive = false; window.removeEventListener("ma:refresh", load); };
  }, []);

  useEffect(() => {
    const frames: number[] = [];
    let last = performance.now();
    let raf = 0;
    const onFrame = (now: number) => {
      frames.push(now - last);
      last = now;
      if (frames.length > 120) frames.shift();
      raf = requestAnimationFrame(onFrame);
    };
    raf = requestAnimationFrame(onFrame);
    const timer = window.setInterval(() => {
      if (frames.length < 8) return;
      const recent = frames.slice(-60);
      const avg = recent.reduce((a, b) => a + b, 0) / recent.length;
      const fps = 1000 / avg;
      const sorted = [...recent].sort((a, b) => b - a);
      const k = Math.max(3, Math.ceil(recent.length * 0.01));
      const low1 = 1000 / (sorted.slice(0, k).reduce((a, b) => a + b, 0) / k);
      const med = [...recent].sort((a, b) => a - b)[Math.floor(recent.length / 2)];
      const jank = recent.filter((d) => d > med * 1.8).length;
      setLive({ fps: Math.round(fps), low1: Math.round(low1), jank });
      setHistory((h) => [...h.slice(-39), Math.round(fps)]);
      void fetch("/api/hugo", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ action: "status", fps }) }).catch(() => null);

      if (!monitoringRef.current) return;
      if (fps < 60) badRef.current += 1;
      else badRef.current = 0;
      if (badRef.current >= 3 && Date.now() - lastAction.current > 12000 && step < LADDER.length) {
        const title = `Hugo aplicó: ${LADDER[step].split(" (")[0]}`;
        lastAction.current = Date.now();
        badRef.current = 0;
        setStep((s) => s + 1);
        void fetch("/api/hugo", {
          method: "POST", headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ action: "tune", title, body: `${Math.round(fps)} FPS · 1% low ${Math.round(low1)} · ${LADDER[step]}` }),
        }).then(() => { notifyChanged(); setState((s) => ({ ...s, lastAction: title })); });
        toast.push(title, "info");
      }
    }, 1000);
    return () => { cancelAnimationFrame(raf); window.clearInterval(timer); };
  }, [step, toast]);

  const toggle = async () => {
    const next = !state.monitoring;
    setState((s) => ({ ...s, monitoring: next }));
    const r = await fetch("/api/hugo", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ action: next ? "start" : "stop" }) });
    const j = await r.json();
    setState((s) => ({ ...s, events: j.events ?? s.events }));
    notifyChanged();
    toast.push(next ? "Hugo está vigilando" : "Hugo en pausa", next ? "success" : "info");
  };

  const max = Math.max(100, ...history);
  const pts = history.length > 1 ? history.map((v, i) => `${(i / (history.length - 1)) * 100},${40 - (v / max) * 36}`).join(" ") : "";

  return (
    <>
      <header className="animate-rise flex items-center gap-3 pt-2">
        <span className="grid h-12 w-12 place-items-center rounded-2xl bg-accent-faint text-accent-soft">
          <Brain size={24} className="animate-float" />
        </span>
        <div>
          <h1 className="text-[30px] font-extrabold leading-none tracking-tight">Hugo</h1>
          <p className="mt-1 text-[15px] text-ink-2">{t("watching")} · {t("monitor")}</p>
        </div>
      </header>

      <Card className="animate-rise stagger-1 mt-5 p-4">
        <div className="flex items-center justify-between">
          <Badge tone={state.monitoring ? "ok" : "warn"}>{state.monitoring ? t("watching") : t("stop")}</Badge>
          <button type="button" onClick={toggle} className="pressable flex items-center gap-2 rounded-full bg-surface-2 px-4 py-2 text-[13px] font-semibold">
            {state.monitoring ? <Pause size={14} /> : <Play size={14} />} {state.monitoring ? t("stop") : t("start")}
          </button>
        </div>
        <div className="mt-4 grid grid-cols-3 gap-2 text-center">
          {[
            { l: t("fps"), v: live.fps, c: "text-ink" },
            { l: t("low1"), v: live.low1, c: "text-accent-soft" },
            { l: t("jank"), v: live.jank, c: "text-warn" },
          ].map((x) => (
            <div key={x.l} className="rounded-2xl bg-black/30 py-3">
              <p className="tabular text-[26px] font-bold leading-none">{x.v || "—"}</p>
              <p className="mt-1 text-[11px] text-ink-3">{x.l}</p>
            </div>
          ))}
        </div>
        <svg viewBox="0 0 100 40" preserveAspectRatio="none" className="mt-4 h-16 w-full">
          {pts && <polyline points={pts} fill="none" stroke="#d8b4fe" strokeWidth="1.6" vectorEffect="non-scaling-stroke" />}
        </svg>
        <div className="mt-2 flex items-center justify-between text-[12px] text-ink-3">
          <span>{t("applied")}: {step} / {LADDER.length}</span>
          <span>{t("ping")} · {t("temp")}</span>
        </div>
        <div className="mt-2"><Steps total={LADDER.length} current={step - 1} /></div>
      </Card>

      <Card className="animate-rise stagger-2 mt-3 p-4">
        <p className="flex items-center gap-2 text-[16px] font-semibold"><Zap size={17} className="text-accent-soft" /> Escalera de decisiones de Hugo</p>
        <p className="mt-1 text-[13px] leading-relaxed text-ink-2">
          Si los FPS bajan de 60 o el jank supera 8 %, Hugo sube un escalón cada 8 s, verifica el cambio con <span className="font-mono">settings get</span> y avisa. Si se recupera 30 s, baja un escalón; a 44 °C restaura todo.
        </p>
        <ul className="mt-3 flex flex-col gap-2">
          {LADDER.map((l, i) => (
            <li key={l} className={`animate-rise stagger-${(i % 6) + 1} flex items-center gap-3 rounded-2xl px-3 py-2 text-[13px] ${i < step ? "bg-ok/10 text-ok" : "bg-black/25 text-ink-2"}`}>
              <ShieldCheck size={15} /> <span className="truncate">{i + 1}. {l}</span>
            </li>
          ))}
        </ul>
      </Card>

      <Card className="animate-rise stagger-3 mt-3 p-4">
        <p className="flex items-center gap-2 text-[16px] font-semibold"><Activity size={17} className="text-accent-soft" /> {t("events")}</p>
        {state.events.length === 0 ? (
          <p className="mt-2 text-[13px] text-ink-3">Sin eventos todavía. Deja a Hugo vigilando y juega una partida.</p>
        ) : (
          <ul className="mt-2 flex flex-col gap-2">
            {state.events.slice(0, 8).map((e) => (
              <li key={e.id} className="animate-rise rounded-2xl bg-black/25 p-3">
                <p className="text-[14px] font-semibold">{e.title}</p>
                <p className="text-[12px] text-ink-2">{e.body}</p>
                <p className="mt-1 text-[11px] text-ink-3">{new Date(e.createdAt).toLocaleString("es")}</p>
              </li>
            ))}
          </ul>
        )}
      </Card>

      <Card className="animate-rise stagger-4 mt-3 p-4">
        <p className="flex items-center gap-2 text-[16px] font-semibold"><Thermometer size={17} className="text-accent-soft" /> En el APK</p>
        <p className="mt-1 text-[13px] leading-relaxed text-ink-2">
          Hugo lee FPS reales con <span className="font-mono">dumpsys SurfaceFlinger --latency</span> y <span className="font-mono">dumpsys gfxinfo</span> (muestra N/A si no hay datos, nunca inventa), mide temperatura y ping, y aplica los cambios con Shizuku **sin que salgas de Free Fire o Clash Royale**. El panel de borde deslizable muestra su estado encima del juego.
        </p>
        <Link href="/android" className="mt-3 block rounded-full bg-accent-faint py-3 text-center text-[14px] font-semibold text-accent-soft">
          Ver el APK y sus funciones ›
        </Link>
      </Card>
    </>
  );
}
