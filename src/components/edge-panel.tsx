"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { Activity, Bell, ChevronLeft, ChevronRight, Gamepad2, Globe, Play, Power, RotateCcw, Sparkles, X, Zap } from "lucide-react";
import { GAMES } from "@/lib/catalog";
import { browserNotify, notifyChanged } from "@/lib/client-notify";
import { LOCALES, useLang } from "./lang";
import { useToast } from "./toast";

type HugoState = { monitoring: boolean; lastFps: number; lastAction: string };

export function EdgePanel() {
  const { t, lang, setLang } = useLang();
  const toast = useToast();
  const [open, setOpen] = useState(false);
  const [fps, setFps] = useState(0);
  const [hugo, setHugo] = useState<HugoState>({ monitoring: true, lastFps: 0, lastAction: "" });
  const [ping, setPing] = useState<number | null>(null);
  const [busy, setBusy] = useState("");
  const downX = useRef<number | null>(null);
  const [drag, setDrag] = useState(0);

  useEffect(() => {
    let frames = 0;
    let last = performance.now();
    let raf = 0;
    const loop = (now: number) => {
      frames++;
      if (now - last >= 700) {
        setFps(Math.round((frames * 1000) / (now - last)));
        frames = 0; last = now;
      }
      raf = requestAnimationFrame(loop);
    };
    raf = requestAnimationFrame(loop);
    return () => cancelAnimationFrame(raf);
  }, []);

  useEffect(() => {
    const load = async () => {
      try {
        const r = await fetch("/api/hugo", { cache: "no-store" });
        const j = await r.json();
        setHugo({ monitoring: Boolean(j.monitoring), lastFps: Number(j.lastFps ?? 0), lastAction: String(j.lastAction ?? "") });
      } catch { /* offline */ }
    };
    void load();
    const onKey = (e: KeyboardEvent) => { if (e.key === "Escape") setOpen(false); };
    window.addEventListener("keydown", onKey);
    window.addEventListener("ma:refresh", load);
    return () => { window.removeEventListener("keydown", onKey); window.removeEventListener("ma:refresh", load); };
  }, []);

  const post = async (url: string, body: Record<string, unknown>) => {
    const r = await fetch(url, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
    return r.json();
  };

  const logHugo = (title: string, body: string) => {
    void post("/api/hugo", { action: "tune", title, body });
    setHugo((h) => ({ ...h, lastAction: title }));
    notifyChanged();
  };

  const optimize = async () => {
    setBusy("optimize");
    await post("/api/device", { tweaks: { cpu_boost: true, standby_clear: true, hz_lock: true, screen_stable: true }, profile: "custom" });
    logHugo("Hugo aplicó 4 mejoras", "CPU Boost, apps en standby, Hz fijos y pantalla estable.");
    void browserNotify("Hugo ajustó tu juego en vivo", "4 mejoras aplicadas sin salir de la partida.");
    toast.push("Optimización aplicada por Hugo", "success");
    setBusy("");
  };

  const restore = async () => {
    setBusy("restore");
    await post("/api/device", { tweaks: { cpu_boost: false, standby_clear: false, hz_lock: false, screen_stable: false, dnd: false }, profile: "custom" });
    logHugo("Hugo restauró el sistema", "Ajustes devueltos a su estado original.");
    toast.push("Ajustes restaurados", "info");
    setBusy("");
  };

  const dnd = async () => {
    await post("/api/device", { tweaks: { dnd: true }, profile: "custom" });
    logHugo("Escudo No molestar activo", "Notificaciones silenciadas mientras juegas.");
    toast.push("No molestar activado", "success");
  };

  const test = async () => {
    await post("/api/pair", { action: "notify" });
    const sent = await browserNotify("ARGENTUM", "Notificación de prueba del canal argentum_pairing.");
    toast.push(sent ? "Notificación enviada" : "Aviso guardado en la campana", "success");
    notifyChanged();
  };

  const measurePing = async () => {
    const t0 = performance.now();
    await fetch("/api/health", { cache: "no-store" }).catch(() => null);
    setPing(Math.round(performance.now() - t0));
  };

  const toggleHugo = async () => {
    const next = !hugo.monitoring;
    setHugo((h) => ({ ...h, monitoring: next }));
    await post("/api/hugo", { action: next ? "start" : "stop" });
    notifyChanged();
    toast.push(next ? "Hugo está vigilando" : "Hugo en pausa", next ? "success" : "info");
  };

  const onDown = (e: React.PointerEvent) => { downX.current = e.clientX; (e.target as HTMLElement).setPointerCapture(e.pointerId); };
  const onMove = (e: React.PointerEvent) => {
    if (downX.current === null) return;
    const dx = e.clientX - downX.current;
    setDrag(Math.max(-44, Math.min(44, dx)));
  };
  const onUp = () => {
    if (drag < -24) setOpen(true);
    else if (drag > 24) setOpen(false);
    downX.current = null; setDrag(0);
  };

  return (
    <>
      {open && <div className="fixed inset-0 z-[55] animate-fade-in bg-black/40 backdrop-blur-[2px]" onClick={() => setOpen(false)} />}
      <div
        onPointerDown={onDown}
        onPointerMove={onMove}
        onPointerUp={onUp}
        onPointerCancel={onUp}
        onClick={() => { if (Math.abs(drag) < 6) setOpen((v) => !v); }}
        className="animate-glow fixed right-0 top-[34%] z-[56] flex h-32 w-3 cursor-ew-resize items-center justify-center rounded-l-full bg-gradient-to-b from-accent via-accent-2 to-accent shadow-[0_0_20px_rgba(168,85,247,0.6)]"
        style={{ transform: `translateX(${drag * 0.4}px)`, transition: downX.current === null ? "transform 220ms cubic-bezier(0.34,1.56,0.64,1)" : "none" }}
        title={t("edgeHint")}
        aria-label={t("edge")}
      >
        <ChevronLeft size={12} className="text-white/80" />
      </div>

      <aside
        className={`fixed right-0 top-0 z-[57] flex h-dvh w-[min(88vw,340px)] flex-col overflow-y-auto border-l border-accent-soft/20 bg-surface/95 p-4 shadow-[-20px_0_60px_rgba(0,0,0,0.6)] backdrop-blur-xl transition-all duration-[380ms] [transition-timing-function:cubic-bezier(0.22,1,0.36,1)] ${open ? "translate-x-0 opacity-100" : "pointer-events-none translate-x-full opacity-0"}`}
      >
        <div className="flex items-center gap-2">
          <span className="grid h-10 w-10 place-items-center rounded-full bg-accent-faint text-accent-soft">
            <Sparkles size={20} className="animate-float" />
          </span>
          <div className="flex-1">
            <p className="text-[17px] font-bold">{t("hugo")}</p>
            <p className="text-[12px] text-ink-2">{hugo.monitoring ? t("watching") : t("stop")}</p>
          </div>
          <button type="button" onClick={() => setOpen(false)} aria-label={t("close")} className="pressable grid h-9 w-9 place-items-center rounded-full bg-surface-2 text-ink-2">
            <X size={17} />
          </button>
        </div>

        <div className="animate-rise mt-4 rounded-3xl bg-black/30 p-4">
          <div className="flex items-center justify-between">
            <p className="text-[13px] font-semibold text-accent-soft">{t("monitor")}</p>
            <span className={`live-dot h-1.5 w-1.5 rounded-full ${hugo.monitoring ? "bg-ok text-ok" : "bg-warn text-warn"}`} />
          </div>
          <p className="tabular mt-2 text-[34px] font-extrabold leading-none">{fps}<span className="ml-1 text-[12px] font-medium text-ink-3">{t("fps")}</span></p>
          <p className="mt-1 text-[12px] text-ink-2">Hugo · {t("low1")} / {t("jank")} · {t("ping")}: {ping === null ? "—" : `${ping} ms`}</p>
          {hugo.lastAction && <p className="mt-2 truncate text-[12px] text-ok">{hugo.lastAction}</p>}
          <div className="mt-3 flex gap-1">
            {Array.from({ length: 24 }).map((_, i) => (
              <span key={i} className="wave-bar h-4 flex-1 rounded-full bg-accent-soft/70" style={{ animationDelay: `${i * 55}ms`, opacity: i > fps / 5 ? 0.18 : 0.9 }} />
            ))}
          </div>
        </div>

        <div className="mt-4 grid grid-cols-2 gap-2">
          {[
            { label: t("optimize"), icon: Zap, fn: optimize, busy: busy === "optimize" },
            { label: t("restore"), icon: RotateCcw, fn: restore, busy: busy === "restore" },
            { label: t("dnd"), icon: Bell, fn: dnd, busy: false },
            { label: t("ping"), icon: Activity, fn: measurePing, busy: false },
            { label: t("test"), icon: Bell, fn: test, busy: false },
            { label: t("screenshot"), icon: Gamepad2, fn: () => toast.push("Captura disponible en el APK con screencap", "info"), busy: false },
          ].map((b, i) => {
            const Icon = b.icon;
            return (
              <button key={b.label} type="button" onClick={b.fn} className={`animate-rise stagger-${(i % 6) + 1} pressable flex items-center gap-2 rounded-2xl bg-surface-2 px-3 py-3 text-left text-[13px] font-semibold text-ink hover:bg-accent-faint`}>
                <Icon size={15} className="text-accent-soft" />
                <span className="truncate">{b.busy ? "…" : b.label}</span>
              </button>
            );
          })}
        </div>

        <p className="mb-2 mt-5 text-[13px] font-semibold text-accent-soft">{t("games")}</p>
        <div className="flex flex-col gap-2">
          {GAMES.slice(0, 3).map((g, i) => (
            <Link key={g.id} href={`/play/${g.id}`} className={`animate-rise stagger-${i + 1} pressable flex items-center gap-3 rounded-2xl bg-black/25 px-3 py-2.5`}>
              <span className="grid h-8 w-8 place-items-center rounded-xl" style={{ background: g.color }}>
                <Play size={14} fill="currentColor" className="text-white" />
              </span>
              <span className="flex-1 truncate text-[14px] font-semibold">{g.name}</span>
              <ChevronRight size={15} className="text-ink-3" />
            </Link>
          ))}
        </div>

        <div className="mt-5 rounded-2xl bg-surface-2 p-3">
          <div className="flex items-center justify-between">
            <span className="flex items-center gap-2 text-[13px] font-semibold"><Globe size={14} className="text-accent-soft" /> {t("language")}</span>
            <span className="text-[11px] text-ink-3">{t("languages")}</span>
          </div>
          <select
            value={lang}
            onChange={(e) => setLang(e.target.value)}
            className="mt-2 w-full rounded-xl bg-black/35 px-3 py-2 text-[13px] text-ink outline-none"
          >
            {LOCALES.map((l) => <option key={l.code} value={l.code}>{l.label}</option>)}
          </select>
          <p className="mt-1 text-[11px] text-ink-3">{t("auto")} → {lang === "auto" ? t("languages") : lang}</p>
        </div>

        <button type="button" onClick={toggleHugo} className={`pressable mt-3 flex items-center justify-center gap-2 rounded-full py-3 text-[14px] font-semibold ${hugo.monitoring ? "bg-ok/15 text-ok" : "bg-accent text-white"}`}>
          <Power size={15} /> {hugo.monitoring ? t("stop") : t("start")}
        </button>
        <Link href="/hugo" onClick={() => setOpen(false)} className="mt-2 rounded-full bg-surface-2 py-3 text-center text-[14px] font-semibold text-ink">
          {t("insights")} ›
        </Link>
        <p className="mt-auto pt-5 text-center text-[11px] text-ink-3">{t("edgeHint")}</p>
      </aside>
    </>
  );
}
