"use client";

import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { Heart, Pause, Play, RotateCcw, Settings2, Sparkles, Volume2, VolumeX, X } from "lucide-react";
import { GameEngine, engineConfigFrom, type LiveStats, type RoundResult } from "@/lib/engine";
import { applyBest, applyTweak, describeFluidity, type RuntimeConfig } from "@/lib/ai";
import { GAME_MODES } from "@/lib/catalog";
import { AnimatedNumber, Badge, Btn } from "./ui";
import { useToast } from "./toast";
import { browserNotify, notifyChanged } from "@/lib/client-notify";
import type { GameConfigData, MemoryData } from "@/lib/types";

type Phase = "loading" | "intro" | "playing" | "done";
type Meta = { id: string; name: string; color: string; image: string | null };

function Stat({ label, value, unit }: { label: string; value: ReactNode; unit?: string }) {
  return (
    <div className="animate-pop rounded-2xl bg-black/30 px-4 py-3">
      <p className="text-[12px] text-ink-3">{label}</p>
      <p className="tabular text-[24px] font-bold leading-tight">
        {value}
        {unit && <span className="ml-1 text-[12px] font-medium text-ink-3">{unit}</span>}
      </p>
    </div>
  );
}

function Overlay({ children }: { children: ReactNode }) {
  return (
    <div className="absolute inset-0 flex animate-fade-in items-end justify-center bg-black/55 p-4 backdrop-blur-sm sm:items-center">
      <div className="w-full max-w-md animate-sheet-in rounded-[1.75rem] bg-surface p-5 shadow-[0_20px_60px_rgba(0,0,0,0.6)]">{children}</div>
    </div>
  );
}

function Sparkline({ data }: { data: number[] }) {
  if (data.length < 2) return <div className="h-8" />;
  const max = Math.max(90, ...data);
  const pts = data.map((v, i) => `${(i / (data.length - 1)) * 100},${34 - (v / max) * 30}`).join(" ");
  return (
    <svg viewBox="0 0 100 36" preserveAspectRatio="none" className="h-8 w-full">
      <defs>
        <linearGradient id="spark" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#d8b4fe" stopOpacity="0.38" />
          <stop offset="100%" stopColor="#d8b4fe" stopOpacity="0" />
        </linearGradient>
      </defs>
      <polygon points={`0,36 ${pts} 100,36`} fill="url(#spark)" />
      <polyline points={pts} fill="none" stroke="#d8b4fe" strokeWidth="1.6" vectorEffect="non-scaling-stroke" strokeLinejoin="round" />
    </svg>
  );
}

export function PlayView({ gameId }: { gameId: string }) {
  const router = useRouter();
  const toast = useToast();
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const engineRef = useRef<GameEngine | null>(null);
  const runtimeRef = useRef<RuntimeConfig | null>(null);
  const trialRef = useRef<{ id: string; label: string } | null>(null);
  const undoneRef = useRef(false);
  const audioRef = useRef<AudioContext | null>(null);
  const lastSound = useRef(0);

  const [phase, setPhase] = useState<Phase>("loading");
  const [meta, setMeta] = useState<Meta | null>(null);
  const [runtime, setRuntime] = useState<RuntimeConfig | null>(null);
  const [trial, setTrial] = useState<{ id: string; label: string } | null>(null);
  const [stats, setStats] = useState<LiveStats | null>(null);
  const [result, setResult] = useState<RoundResult | null>(null);
  const [adjusts, setAdjusts] = useState<string[]>([]);
  const [saved, setSaved] = useState<"idle" | "saving" | "done" | "skipped" | "failed">("idle");
  const [error, setError] = useState<string | null>(null);
  const [paused, setPaused] = useState(false);
  const [sound, setSound] = useState(true);
  const [fpsHistory, setFpsHistory] = useState<number[]>([]);

  useEffect(() => {
    let alive = true;
    (async () => {
      try {
        const r = await fetch(`/api/config/${gameId}`, { cache: "no-store" });
        const j = await r.json();
        if (!alive) return;
        if (!j.ok) {
          setError(j.error ?? "No encontré este juego.");
          setPhase("done");
          return;
        }
        const c: GameConfigData = j.config;
        const cfg: RuntimeConfig = {
          fluidity: c.fluidity as RuntimeConfig["fluidity"],
          aiMode: c.aiMode as RuntimeConfig["aiMode"],
          dpi: c.dpi,
          renderer: c.renderer,
          fpsCap: c.fpsCap,
          mode: c.mode,
          plugins: c.plugins,
        };
        const g = j.game;
        let rt = cfg;
        let tr: { id: string; label: string } | null = null;
        if (cfg.aiMode === "learn") {
          const t = applyTweak(cfg, j.nextTweak as string);
          rt = t.cfg;
          tr = t.label ? { id: j.nextTweak, label: t.label } : null;
        } else if (cfg.aiMode === "best") {
          rt = applyBest(cfg, (j.memory as MemoryData | null)?.best);
        }
        setMeta({ id: g.id, name: g.name, color: g.color, image: g.image });
        setRuntime(rt);
        setTrial(tr);
        setPhase("intro");
      } catch {
        if (alive) {
          setError("No pude cargar la configuración del juego.");
          setPhase("done");
        }
      }
    })();
    return () => {
      alive = false;
      engineRef.current?.destroy();
      engineRef.current = null;
      void audioRef.current?.close();
    };
  }, [gameId]);

  const beep = useCallback(
    (type: "hit" | "miss" | "shot") => {
      if (!sound) return;
      const now = performance.now();
      if (type === "shot" || now - lastSound.current < 55) return;
      lastSound.current = now;
      try {
        if (!audioRef.current) audioRef.current = new AudioContext();
        const ctx = audioRef.current;
        if (ctx.state === "suspended") void ctx.resume();
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = type === "hit" ? "triangle" : "sawtooth";
        osc.frequency.setValueAtTime(type === "hit" ? 620 : 140, ctx.currentTime);
        osc.frequency.exponentialRampToValueAtTime(type === "hit" ? 980 : 80, ctx.currentTime + 0.09);
        gain.gain.setValueAtTime(0.045, ctx.currentTime);
        gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.11);
        osc.connect(gain).connect(ctx.destination);
        osc.start();
        osc.stop(ctx.currentTime + 0.12);
      } catch { /* audio no disponible */ }
      if (type === "miss" && typeof navigator !== "undefined" && "vibrate" in navigator) navigator.vibrate?.(30);
    },
    [sound],
  );

  const handleEnd = useCallback(
    async (r: RoundResult) => {
      setResult(r);
      setPhase("done");
      const cfg = runtimeRef.current;
      if (!cfg) return;
      if (cfg.fluidity === "off" && cfg.aiMode === "off") {
        setSaved("skipped");
        return;
      }
      setSaved("saving");
      try {
        const res = await fetch("/api/sessions", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            gameId,
            fluidity: cfg.fluidity,
            aiMode: cfg.aiMode,
            tweak: undoneRef.current ? null : trialRef.current?.id ?? null,
            avgFps: r.avgFps,
            low1: r.low1,
            jank: r.jank,
            durationSec: r.durationSec,
            score: r.score,
            heat: r.heat,
          }),
        });
        const j = await res.json();
        if (j.ok) {
          setSaved("done");
          notifyChanged();
          if (j.learned) {
            toast.push(`Hugo aprendió: ${j.note}`, "success");
            void browserNotify("Hugo aprendió algo nuevo", j.note);
          }
        } else {
          setSaved("failed");
        }
      } catch {
        setSaved("failed");
      }
    },
    [gameId, toast],
  );

  const start = () => {
    if (!canvasRef.current || !runtime || !meta) return;
    engineRef.current?.destroy();
    runtimeRef.current = runtime;
    trialRef.current = trial;
    undoneRef.current = false;
    const eng = new GameEngine(canvasRef.current, engineConfigFrom(runtime, meta.color), runtime.aiMode === "best", runtime.aiMode === "learn");
    eng.onStats = (s) => {
      setStats(s);
      setFpsHistory((h) => [...h.slice(-39), s.fps]);
    };
    eng.onAdjust = (label) => {
      setAdjusts((a) => [...a.slice(-4), label]);
      toast.push(`Hugo ajustó: ${label}`, "info");
    };
    eng.onUndo = (label) => {
      undoneRef.current = true;
      setAdjusts((a) => [...a.slice(-4), label]);
      toast.push(label, "warning");
    };
    eng.onEvent = beep;
    eng.onEnd = (r) => void handleEnd(r);
    engineRef.current = eng;
    setAdjusts([]);
    setResult(null);
    setSaved("idle");
    setPaused(false);
    setFpsHistory([]);
    setStats({ fps: 0, low1: 0, jank: 0, score: 0, lives: 3, timeLeft: 60, combo: 0, heat: 34 });
    eng.start();
    setPhase("playing");
  };

  const togglePause = () => {
    const eng = engineRef.current;
    if (!eng) return;
    if (eng.isPaused) eng.resume();
    else eng.pause();
    setPaused(eng.isPaused);
  };

  const quit = () => {
    engineRef.current?.stop();
    router.push(`/game/${gameId}`);
  };

  if (phase === "loading") {
    return (
      <div className="grid min-h-dvh place-items-center bg-black text-ink">
        <div className="text-center">
          <Sparkles size={28} className="mx-auto animate-float text-accent-soft" />
          <p className="mt-3 flex items-center gap-2 text-ink-2">Cargando configuración…</p>
        </div>
      </div>
    );
  }

  if (phase === "done" && !result) {
    return (
      <div className="grid min-h-dvh place-items-center bg-black p-6 text-ink">
        <div className="w-full max-w-sm animate-pop rounded-3xl bg-surface p-6 text-center">
          <p className="text-lg font-bold">{error ?? "Algo salió mal"}</p>
          <Btn variant="primary" className="mt-4 w-full" onClick={() => router.push("/game")}>Volver a la biblioteca</Btn>
        </div>
      </div>
    );
  }

  const measured = runtime && (runtime.fluidity !== "off" || runtime.aiMode !== "off");

  return (
    <div className="fixed inset-0 z-50 select-none bg-black text-ink">
      <canvas ref={canvasRef} className="absolute inset-0 h-full w-full touch-none" />

      {phase === "playing" && stats && (
        <>
          <div className="pointer-events-none absolute left-4 top-4 w-44 animate-rise rounded-2xl bg-black/40 px-3 py-2 backdrop-blur">
            <p className="tabular text-[28px] font-bold leading-none">
              <AnimatedNumber value={stats.fps} />
              <span className="ml-1 text-[12px] font-medium text-ink-3">FPS</span>
            </p>
            <p className="tabular mt-1 text-[12px] text-ink-2">1% low {stats.low1} · tirones {stats.jank}</p>
            <Sparkline data={fpsHistory} />
          </div>
          <div className="pointer-events-none absolute right-4 top-4 animate-rise text-right">
            <p className="tabular text-[24px] font-bold leading-none">{stats.timeLeft}s</p>
            <div className="mt-1 flex justify-end gap-1">
              {[0, 1, 2].map((i) => (
                <Heart key={i} size={14} fill="currentColor" className={`transition-all duration-300 ${i < stats.lives ? "scale-110 text-bad" : "text-white/20"}`} />
              ))}
            </div>
          </div>
          <div className="absolute left-4 top-32 flex flex-col gap-2">
            <button type="button" onClick={quit} aria-label="Salir" className="pressable grid h-10 w-10 place-items-center rounded-full bg-black/40 text-ink backdrop-blur hover:bg-black/60">
              <X size={18} />
            </button>
            <button type="button" onClick={togglePause} aria-label={paused ? "Reanudar" : "Pausar"} className="pressable grid h-10 w-10 place-items-center rounded-full bg-black/40 text-ink backdrop-blur hover:bg-black/60">
              {paused ? <Play size={17} /> : <Pause size={17} />}
            </button>
            <button type="button" onClick={() => setSound((v) => !v)} aria-label="Sonido" className="pressable grid h-10 w-10 place-items-center rounded-full bg-black/40 text-ink backdrop-blur hover:bg-black/60">
              {sound ? <Volume2 size={17} /> : <VolumeX size={17} />}
            </button>
          </div>
          {adjusts.length > 0 && (
            <div className="absolute right-4 top-24 max-w-[200px] animate-pop rounded-2xl bg-black/45 p-2 text-[11px] text-ink-2 backdrop-blur">
              <p className="mb-1 font-semibold text-accent-soft">IA en vivo</p>
              {adjusts.slice(-2).map((a, i) => <p key={i} className="animate-rise truncate">{a}</p>)}
            </div>
          )}
          <div className="pointer-events-none absolute inset-x-4 bottom-5 flex items-end justify-between">
            <div>
              <p className="tabular text-[34px] font-extrabold leading-none"><AnimatedNumber value={stats.score} /></p>
              <p className="mt-1 text-[12px] text-ink-2">
                {stats.combo > 1 ? `Combo ×${stats.combo}` : runtime?.aiMode === "learn" ? `IA prueba: ${trial?.label ?? "—"}` : runtime?.aiMode === "best" ? "Hugo vigilando" : "Midiendo partida"}
              </p>
            </div>
            <div className="rounded-full bg-black/40 px-3 py-1.5 text-[12px] text-ink-2 backdrop-blur">
              <AnimatedNumber value={stats.heat} /> °C
              {adjusts.length > 0 && <span className="ml-2 text-accent-soft">IA ✓</span>}
            </div>
          </div>
          {paused && (
            <Overlay>
              <p className="text-center text-[20px] font-bold">Partida en pausa</p>
              <p className="mt-1 text-center text-[13px] text-ink-2">La medición de FPS también está detenida.</p>
              <div className="mt-4 flex gap-2">
                <Btn variant="ghost" className="flex-1" onClick={quit}>Salir</Btn>
                <Btn variant="primary" className="flex-[2]" onClick={togglePause}><Play size={16} /> Reanudar</Btn>
              </div>
            </Overlay>
          )}
        </>
      )}

      {phase === "intro" && meta && runtime && (
        <Overlay>
          <div className="flex items-center gap-4">
            <div className="h-16 w-16 shrink-0 animate-pop overflow-hidden rounded-2xl" style={{ background: meta.color }}>
              {meta.image ? <img src={meta.image} alt="" className="h-full w-full object-cover" /> : null}
            </div>
            <div className="min-w-0">
              <p className="text-[20px] font-bold leading-tight">{meta.name}</p>
              <p className="text-[13px] text-ink-2">Arena de práctica · 60 s · {runtime.plugins.length} plugins activos</p>
            </div>
          </div>
          <div className="mt-4 flex flex-wrap gap-2">
            <Badge tone="accent">Fluidez {describeFluidity(runtime.fluidity).label}</Badge>
            <Badge tone="accent">Mira {runtime.dpi ? `${runtime.dpi} DPI` : "normal"}</Badge>
            <Badge tone="accent">{GAME_MODES.find((m) => m.id === runtime.mode)?.label ?? "Auto"}</Badge>
            {runtime.renderer !== "default" && <Badge tone="accent">{runtime.renderer === "angle" ? "ANGLE" : "Driver actualizado"}</Badge>}
          </div>
          {trial && (
            <p className="mt-3 animate-rise flex items-center gap-2 rounded-2xl bg-accent-faint p-3 text-[13px] text-accent-soft">
              <Sparkles size={16} /> Hugo prueba: <b>{trial.label}</b>. Si los FPS caen más de 8 %, lo deshace.
            </p>
          )}
          <p className="mt-3 text-[14px] leading-relaxed text-ink-2">
            Arrastra el dedo o usa ← → para mover la nave. Disparas sola: derriba orbes y no dejes que pasen. La partida se mide de verdad: FPS, 1% low, tirones y calor. Pausa y sonido están en el HUD.
          </p>
          <div className="mt-4 flex gap-2">
            <Btn variant="ghost" className="flex-1" onClick={quit}>Volver</Btn>
            <Btn variant="primary" className="flex-[2]" onClick={start}><Play size={16} fill="currentColor" /> Comenzar partida</Btn>
          </div>
        </Overlay>
      )}

      {phase === "done" && result && (
        <Overlay>
          <p className="flex items-center gap-2 text-[12px] font-semibold uppercase tracking-wide text-accent-soft">
            <Sparkles size={14} /> {measured ? "Partida medida" : "Partida sin medir"}
          </p>
          <h2 className="mt-1 text-[24px] font-extrabold"><AnimatedNumber value={result.score} /> puntos</h2>
          <div className="mt-4 grid grid-cols-2 gap-2">
            <Stat label="FPS promedio" value={<AnimatedNumber value={Math.round(result.avgFps)} />} />
            <Stat label="1% low" value={<AnimatedNumber value={Math.round(result.low1)} />} />
            <Stat label="Tirones" value={result.jank} />
            <Stat label="Duración" value={result.durationSec} unit="s" />
            <Stat label="Temperatura" value={Math.round(result.heat)} unit="°C" />
            <Stat label="IA ajustó" value={adjusts.length} unit={adjusts.length === 1 ? "vez" : "veces"} />
          </div>
          {adjusts.length > 0 && <p className="mt-3 text-[13px] leading-snug text-ink-2">Guardia de la IA: {adjusts.join(" · ")}</p>}
          <p className="mt-3 rounded-2xl bg-black/30 px-3 py-2 text-[13px] text-ink-2">
            {saved === "skipped" && "Fluidez y Copiloto están apagados: no se guardó ninguna medición. Actívalos en la configuración para que la IA aprenda."}
            {saved === "saving" && "Guardando la medición…"}
            {saved === "done" && (undoneRef.current ? "Medición guardada. La IA deshizo el cambio que bajó los FPS: no lo guardó como aprendido." : "Medición guardada. La IA ya la está usando para recomendarte ajustes.")}
            {saved === "failed" && "No se pudo guardar la medición. Revisa la conexión e inténtalo de nuevo."}
          </p>
          <div className="mt-4 flex flex-wrap gap-2">
            <Btn variant="primary" className="flex-1" onClick={start}><RotateCcw size={16} /> Jugar de nuevo</Btn>
            <Btn variant="ghost" className="flex-1" onClick={() => router.push(`/game/${gameId}`)}><Settings2 size={16} /> Configuración</Btn>
            <Btn variant="ghost" className="w-full" onClick={() => router.push("/")}>Volver al inicio</Btn>
          </div>
        </Overlay>
      )}
    </div>
  );
}
