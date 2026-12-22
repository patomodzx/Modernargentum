import { useEffect, useMemo, useState } from "react";
import { motion } from "framer-motion";
import {
  BellOff, Brain, Camera, ChevronDown, Crosshair, Cpu, Gauge, MemoryStick, MousePointerClick,
  Rocket, Thermometer, Video, X, Zap,
} from "lucide-react";
import { useStore, targetFps } from "../lib/store";
import { MACROS } from "../data/data";
import { FpsChart } from "./FpsChart";
import { CountUp } from "./ui";
import { cn } from "../utils/cn";

const SIZES = { S: 62, M: 76, L: 90 } as const;

export function FloatingPanel({ containerRef }: { containerRef: React.RefObject<HTMLDivElement | null> }) {
  const { game, scale, profile, fpsTarget, setInGame, setGame, log, showToast, toggles, toggle, bubbleSize, heatRing, lockPos, hideEdge, aiEvents, macrosOn, toggleMacro } = useStore();
  const [open, setOpen] = useState(false);
  const [fps, setFps] = useState(0);
  const [history, setHistory] = useState<number[]>([]);
  const [stats, setStats] = useState({ cpu: 62, gpu: 78, temp: 38, ram: 54 });
  const [idle, setIdle] = useState(false);
  const [dragging, setDragging] = useState(false);
  const [nearX, setNearX] = useState(false);
  const target = game ? Math.min(targetFps(game, scale, profile), fpsTarget) : 60;
  const size = SIZES[bubbleSize];

  useEffect(() => {
    const id = setInterval(() => {
      const noise = (Math.random() - 0.5) * 7;
      const dip = Math.random() > 0.93 ? -14 : 0;
      const v = Math.max(12, Math.round(target + noise + dip));
      setFps(v);
      setHistory((h) => [...h.slice(-59), v]);
    }, 1000);
    return () => clearInterval(id);
  }, [target]);

  useEffect(() => {
    const id = setInterval(() => {
      setStats((s) => ({
        cpu: Math.min(98, Math.max(30, s.cpu + (Math.random() - 0.5) * 8)),
        gpu: Math.min(99, Math.max(40, s.gpu + (Math.random() - 0.5) * 7)),
        temp: Math.min(47, Math.max(34, s.temp + (Math.random() - 0.5) * 1.2)),
        ram: Math.min(92, Math.max(40, s.ram + (Math.random() - 0.5) * 3)),
      }));
    }, 2500);
    return () => clearInterval(id);
  }, []);

  useEffect(() => {
    if (!hideEdge || open) {
      setIdle(false);
      return;
    }
    const t = setTimeout(() => setIdle(true), 4000);
    return () => clearTimeout(t);
  }, [hideEdge, open, fps]);

  const low1 = useMemo(() => {
    if (history.length < 10) return target;
    const sorted = [...history].sort((a, b) => a - b);
    return sorted[Math.floor(sorted.length * 0.01)] ?? target;
  }, [history, target]);

  const exit = () => {
    log("cmd", "argentum session --end");
    log("info", "Sesión de juego terminada · ajustes restaurados");
    setInGame(false);
    setGame(null);
  };

  const freeRam = () => {
    setStats((s) => ({ ...s, ram: Math.max(32, s.ram - 18) }));
    log("cmd", "argentum ram --free --now");
    log("ok", "RAM liberada · apps en segundo plano detenidas");
    showToast("RAM liberada");
  };

  const heatColor = stats.temp >= 44 ? "#fb7185" : stats.temp >= 40 ? "#fbbf24" : "#a855f7";
  const stable = fps >= fpsTarget * 0.9;

  const quick = [
    { id: "perf-mode", icon: Rocket, label: "Boost" },
    { id: "mute-notif", icon: BellOff, label: "DND" },
    { id: "screen-rec", icon: Video, label: "Grabar" },
    { id: "crosshair", icon: Crosshair, label: "Mira" },
    { id: "ram-clean", icon: MemoryStick, label: "RAM" },
    { id: "touch-360", icon: Zap, label: "Touch" },
  ];

  return (
    <>
      {dragging && (
        <motion.div
          initial={{ opacity: 0, scale: 0.7 }}
          animate={{ opacity: 1, scale: nearX ? 1.25 : 1 }}
          className={cn(
            "absolute bottom-24 left-1/2 z-30 flex h-16 w-16 -translate-x-1/2 items-center justify-center rounded-full border-2 backdrop-blur",
            nearX ? "border-rose bg-rose/25 text-rose" : "border-white/25 bg-black/40 text-white/70"
          )}
        >
          <X size={26} />
        </motion.div>
      )}

      <motion.div
        drag={!lockPos}
        dragConstraints={containerRef}
        dragElastic={0.08}
        dragMomentum={false}
        onDragStart={() => {
          setDragging(true);
          setIdle(false);
        }}
        onDrag={(_e, info) => {
          const rect = containerRef.current?.getBoundingClientRect();
          if (rect) setNearX(info.point.y > rect.bottom - 190);
        }}
        onDragEnd={() => {
          setDragging(false);
          if (nearX) {
            setOpen(false);
            setNearX(false);
            showToast("Burbuja oculta");
          }
        }}
        initial={{ x: 24, y: 120, opacity: 0, scale: 0.6 }}
        animate={{
          x: 0,
          y: 0,
          opacity: idle && !open ? 0.45 : 1,
          scale: 1,
          width: open ? 280 : size,
          height: open ? "auto" : size,
        }}
        transition={{
          type: "spring",
          stiffness: 300,
          damping: 22,
          width: { type: "spring", stiffness: 260, damping: 20 },
          height: { type: "spring", stiffness: 260, damping: 20 },
          opacity: { duration: 0.4 },
        }}
        className="absolute right-3 top-24 z-30 touch-none select-none"
      >
        {open ? (
          /* ============ PANEL GAMER PREMIUM ============ */
          <div className="rgb-border clip-gamer overflow-hidden rounded-[20px] shadow-[0_28px_70px_-12px_rgba(0,0,0,0.9)]">
            {/* header */}
            <div className="relative flex items-center justify-between overflow-hidden px-4 py-3">
              <div className="absolute inset-0 bg-gradient-to-r from-violet/35 via-violet/10 to-transparent" />
              <div className="relative flex items-center gap-2">
                <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-gradient-to-br from-violet to-violet2">
                  <Gauge size={14} className="text-white" />
                </span>
                <div>
                  <div className="font-display text-[11px] font-700 tracking-[0.22em] text-white">ARGENTUM</div>
                  <div className="flex items-center gap-1 text-[8.5px] font-600 tracking-wider text-mint">
                    <span className="h-1 w-1 animate-pulse rounded-full bg-mint" /> EN VIVO
                  </div>
                </div>
              </div>
              <div className="relative flex items-center gap-1">
                <button onClick={() => setOpen(false)} className="rounded-md p-1.5 text-zinc-400 hover:bg-white/10 hover:text-white" aria-label="Minimizar">
                  <ChevronDown size={16} />
                </button>
                <button onClick={exit} className="rounded-md p-1.5 text-zinc-400 hover:bg-rose/20 hover:text-rose" aria-label="Salir">
                  <X size={16} />
                </button>
              </div>
            </div>

            {/* FPS hero */}
            <div className="px-4 pt-1">
              <div className="flex items-end justify-between">
                <div>
                  <div className="bg-gradient-to-br from-white via-violet-100 to-violet2 bg-clip-text font-display text-[52px] font-700 leading-none text-transparent">
                    <CountUp value={fps} />
                  </div>
                  <div className="mt-1 flex items-center gap-2 font-mono text-[10px] text-zinc-500">
                    <span>FPS</span>
                    <span className="text-zinc-600">·</span>
                    <span>obj {fpsTarget}</span>
                    <span className="text-zinc-600">·</span>
                    <span>1% low <span className="text-violet2">{low1}</span></span>
                  </div>
                </div>
                <div className={cn(
                  "rounded-lg px-2.5 py-1.5 font-mono text-[10px] font-700 tracking-wider",
                  stable ? "bg-mint/15 text-mint shadow-[0_0_16px_rgba(52,211,153,0.25)]" : "bg-amber/15 text-amber"
                )}>
                  {stable ? "ESTABLE" : "BAJANDO"}
                </div>
              </div>
              <div className="mt-2.5">
                <FpsChart history={history} max={Math.max(144, fpsTarget)} height={46} />
              </div>
            </div>

            {/* stats */}
            <div className="grid grid-cols-4 gap-1.5 px-4 py-3">
              {[
                { icon: Cpu, label: "CPU", v: `${Math.round(stats.cpu)}%`, c: "text-sky-400" },
                { icon: Gauge, label: "GPU", v: `${Math.round(stats.gpu)}%`, c: "text-violet2" },
                { icon: Thermometer, label: "TEMP", v: `${stats.temp.toFixed(0)}°`, c: "text-amber" },
                { icon: MemoryStick, label: "RAM", v: `${Math.round(stats.ram)}%`, c: "text-mint" },
              ].map((s) => (
                <div key={s.label} className="rounded-xl border border-white/[0.05] bg-white/[0.03] px-1.5 py-2 text-center">
                  <s.icon size={12} className={cn("mx-auto", s.c)} />
                  <div className={cn("tnum mt-1 font-display text-[13px] font-700", s.c)}>{s.v}</div>
                  <div className="text-[8px] font-600 tracking-wider text-zinc-500">{s.label}</div>
                </div>
              ))}
            </div>

            {/* quick actions */}
            <div className="grid grid-cols-6 gap-1.5 px-4 pb-3">
              {quick.map((q) => {
                const on = !!toggles[q.id];
                return (
                  <button
                    key={q.id}
                    onClick={() => {
                      toggle(q.id);
                      showToast(`${q.label} ${on ? "apagado" : "activado"}`);
                    }}
                    className={cn(
                      "flex flex-col items-center gap-1 rounded-xl py-2.5 text-[8.5px] font-600 transition active:scale-90",
                      on
                        ? "bg-violet/25 text-violet2 shadow-[inset_0_0_0_1px_rgba(168,85,247,0.45),0_0_14px_rgba(124,58,237,0.25)]"
                        : "bg-white/[0.04] text-zinc-500"
                    )}
                  >
                    <q.icon size={16} />
                    {q.label}
                  </button>
                );
              })}
            </div>

            {/* macros en el panel */}
            <div className="px-4 pb-3">
              <div className="mb-1.5 flex items-center gap-1.5 text-[9px] font-700 tracking-[0.18em] text-zinc-500">
                <MousePointerClick size={10} className="text-violet2" /> MACROS
              </div>
              <div className="grid grid-cols-4 gap-1.5">
                {MACROS.map((m) => {
                  const on = !!macrosOn[m.id];
                  return (
                    <button
                      key={m.id}
                      onClick={() => {
                        toggleMacro(m.id);
                        showToast(`${m.name} ${on ? "off" : "on"}`);
                      }}
                      className={cn(
                        "rounded-xl py-2.5 text-[8.5px] font-600 transition active:scale-90",
                        on
                          ? "bg-gradient-to-br from-violet to-violet2 text-white shadow-[0_0_16px_rgba(124,58,237,0.5)]"
                          : "bg-white/[0.04] text-zinc-500"
                      )}
                    >
                      {m.name.replace("Macro de ", "").replace("Macro ", "")}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* rec / captura */}
            <div className="grid grid-cols-2 gap-1.5 px-4 pb-3">
              <button
                onClick={() => {
                  log("cmd", "argentum record --start --quality 1080p60");
                  showToast("Grabando en 1080p60");
                }}
                className="flex items-center justify-center gap-1.5 rounded-xl bg-rose/15 py-2.5 text-[10px] font-700 text-rose transition active:scale-95"
              >
                <span className="h-2 w-2 animate-pulse rounded-full bg-rose" /> REC
              </button>
              <button
                onClick={() => {
                  log("cmd", "screencap -p /sdcard/argentum/captura.png");
                  log("ok", "Captura guardada en /sdcard/argentum/");
                  showToast("Captura guardada");
                }}
                className="flex items-center justify-center gap-1.5 rounded-xl bg-white/[0.05] py-2.5 text-[10px] font-700 text-zinc-300 transition active:scale-95"
              >
                <Camera size={12} /> Captura
              </button>
            </div>

            {/* IA en vivo */}
            {aiEvents.length > 0 && (
              <div className="mx-4 mb-3 rounded-xl border border-violet/25 bg-violet/10 px-3 py-2.5">
                <div className="flex items-center gap-1.5 text-[9px] font-700 tracking-[0.18em] text-violet2">
                  <Brain size={10} /> IA EN VIVO
                </div>
                <div className="mt-1 space-y-0.5">
                  {aiEvents.slice(0, 2).map((e, i) => (
                    <motion.div
                      key={`${e}-${i}`}
                      initial={{ opacity: 0, x: -8 }}
                      animate={{ opacity: 1, x: 0 }}
                      className="text-[10px] leading-snug text-zinc-400"
                    >
                      {e}
                    </motion.div>
                  ))}
                </div>
              </div>
            )}

            <div className="flex items-center justify-between px-4 pb-3.5 text-[10px] text-zinc-500">
              <span className="flex items-center gap-1.5">
                <Thermometer size={11} style={{ color: heatColor }} />
                {game?.name} · {Math.round(scale * 100)}% · {profile}
              </span>
              <button onClick={freeRam} className="font-700 text-violet2 transition hover:text-pink">LIBERAR RAM</button>
            </div>
          </div>
        ) : (
          /* ============ BURBUJA ============ */
          <motion.button
            whileTap={{ scale: 0.88 }}
            onClick={() => setOpen(true)}
            className="relative flex items-center justify-center"
            style={{ width: size, height: size }}
            aria-label="Abrir panel ARGENTUM"
          >
            {heatRing && (
              <>
                <svg className="ring-spin absolute inset-0 h-full w-full" viewBox="0 0 100 100">
                  <circle cx="50" cy="50" r="48" fill="none" stroke={heatColor} strokeWidth="2.4" strokeDasharray="46 255" strokeLinecap="round" opacity="0.85" />
                </svg>
                <svg className="absolute inset-[5%] h-[90%] w-[90%] -rotate-90" viewBox="0 0 100 100">
                  <circle cx="50" cy="50" r="46" fill="none" stroke="rgba(255,255,255,0.08)" strokeWidth="3.4" />
                  <circle
                    cx="50" cy="50" r="46" fill="none"
                    stroke={stable ? "#34d399" : "#fbbf24"}
                    strokeWidth="3.4" strokeLinecap="round"
                    strokeDasharray={`${Math.min(1, fps / Math.max(1, fpsTarget)) * 289} 289`}
                    style={{ transition: "stroke-dasharray 0.5s ease, stroke 0.3s ease" }}
                  />
                </svg>
                <motion.span
                  animate={{ opacity: [0.5, 1, 0.5], scale: [1, 1.04, 1] }}
                  transition={{ duration: 2.4, repeat: Infinity, ease: "easeInOut" }}
                  className="pointer-events-none absolute inset-0 rounded-full"
                  style={{ boxShadow: `0 0 26px -4px ${heatColor}66` }}
                />
              </>
            )}
            <span className="clip-gamer-sm relative flex h-[76%] w-[76%] flex-col items-center justify-center bg-gradient-to-br from-violet to-violet2 shadow-[0_16px_40px_-8px_rgba(124,58,237,0.7)]">
              <span className="font-display text-[24px] font-700 leading-none text-white">
                <CountUp value={fps} />
              </span>
              <span className="text-[8px] font-700 tracking-[0.2em] text-white/80">FPS</span>
            </span>
          </motion.button>
        )}
      </motion.div>
    </>
  );
}
