import { useEffect, useMemo, useRef, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import {
  Check, ChevronDown, Cpu, ListFilter, MemoryStick, MonitorSmartphone,
  MousePointerClick, Play, RotateCcw, Scan, ShieldCheck, TerminalSquare, Trash2, Wind, Wifi, Zap, Cog,
} from "lucide-react";
import { CATEGORIES, RISK_STYLE, TWEAKS, type Tweak } from "../data/catalog";
import { useSystem } from "../system/SystemContext";
import { ArcGauge, SectionHeader, Switch } from "./ui";
import type { LucideIcon } from "lucide-react";

const CAT_ICON: Record<string, LucideIcon> = {
  all: ListFilter, animaciones: Wind, pantalla: MonitorSmartphone, puntero: MousePointerClick,
  red: Wifi, cpu: Cpu, memoria: MemoryStick, sistema: Cog,
};

function useCountUp(target: number, duration = 750) {
  const [value, setValue] = useState(target);
  const prev = useRef(target);
  useEffect(() => {
    const from = prev.current;
    if (from === target) return;
    const start = performance.now();
    let raf = 0;
    const tick = (now: number) => {
      const t = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(2, -9 * t);
      setValue(Math.round(from + (target - from) * (t >= 1 ? 1 : eased)));
      if (t < 1) raf = requestAnimationFrame(tick);
      else prev.current = target;
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [target, duration]);
  return value;
}

function FpsGraph() {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const sys = useSystem();
  const cfg = useRef({ cap: sys.fpsCap, lag: sys.lagReduction });
  cfg.current = { cap: sys.fpsCap, lag: sys.lagReduction };

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d")!;
    let raf = 0;
    const resize = () => {
      const rect = canvas.getBoundingClientRect();
      const dpr = Math.min(2, window.devicePixelRatio || 1);
      canvas.width = rect.width * dpr; canvas.height = rect.height * dpr;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };
    resize();
    window.addEventListener("resize", resize);

    const samples: number[] = Array.from({ length: 140 }, () => 58);
    let current = 58, tick = 0;
    const step = () => {
      tick++;
      const { cap, lag } = cfg.current;
      const jitter = 60 * (1 - lag) * 0.16 + 1.1;
      const target = cap - Math.random() * jitter + Math.sin(tick / 9) * (1 - lag) * 3;
      current += (target - current) * 0.06 + (Math.random() - 0.5) * jitter * 0.22;
      current = Math.max(24, Math.min(cap, current));
      if (tick % 2 === 0) { samples.push(current); if (samples.length > 140) samples.shift(); }

      const rect = canvas.getBoundingClientRect();
      const w = rect.width, h = rect.height;
      ctx.clearRect(0, 0, w, h);
      // retícula
      ctx.strokeStyle = "rgba(231,232,236,.06)";
      ctx.lineWidth = 1;
      for (let i = 1; i < 4; i++) {
        const y = (h / 4) * i;
        ctx.beginPath(); ctx.moveTo(0, y); ctx.lineTo(w, y); ctx.stroke();
      }
      const maxV = Math.max(150, cap + 10);
      // área
      ctx.beginPath();
      ctx.moveTo(0, h);
      samples.forEach((v, i) => {
        const x = (i / (samples.length - 1)) * w;
        const y = h - (v / maxV) * (h - 8) - 2;
        if (i === 0) ctx.lineTo(x, y); else ctx.lineTo(x, y);
      });
      ctx.lineTo(w, h);
      ctx.closePath();
      ctx.fillStyle = "rgba(61,220,132,.075)";
      ctx.fill();
      // línea
      ctx.beginPath();
      samples.forEach((v, i) => {
        const x = (i / (samples.length - 1)) * w;
        const y = h - (v / maxV) * (h - 8) - 2;
        if (i === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
      });
      ctx.strokeStyle = "#3ddc84";
      ctx.lineWidth = 1.8;
      ctx.shadowColor = "#3ddc84";
      ctx.shadowBlur = 7;
      ctx.stroke();
      ctx.shadowBlur = 0;
      // texto FPS
      ctx.font = "700 21px 'JetBrains Mono', monospace";
      ctx.fillStyle = "#e7e8ec";
      ctx.textAlign = "left";
      ctx.fillText(String(Math.round(current)).padStart(3, " "), 10, 27);
      ctx.font = "600 8px 'JetBrains Mono', monospace";
      ctx.fillStyle = "#7d7f8d";
      ctx.fillText("FPS", 10, 38);

      raf = requestAnimationFrame(step);
    };
    raf = requestAnimationFrame(step);
    return () => { cancelAnimationFrame(raf); window.removeEventListener("resize", resize); };
  }, []);

  return (
    <div className="panel-inset relative overflow-hidden">
      <div className="flex items-center justify-between px-3.5 pt-3">
        <span className="font-mono text-[9px] uppercase tracking-[0.24em] text-silver-500">Render en vivo · gfxinfo</span>
        <span className="flex items-center gap-1.5 font-mono text-[9px] text-mint"><span className="h-1.5 w-1.5 animate-pulse-dot rounded-full bg-mint" />LIVE</span>
      </div>
      <canvas ref={canvasRef} className="h-[118px] w-full" aria-label="Gráfica de FPS en vivo" />
    </div>
  );
}

function TweakCard({ tweak }: { tweak: Tweak }) {
  const sys = useSystem();
  const isOn = !!sys.enabled[tweak.id];
  const risk = RISK_STYLE[tweak.risk];
  const isAction = tweak.kind === "action";
  const cmd = tweak.command.split("{HZ}").join(`${sys.device.hz}.0`);
  const active = isAction ? false : isOn;

  return (
    <div
      className={`group flex flex-col justify-between gap-3 rounded-2xl border p-3.5 transition-all duration-300 ${
        active
          ? "border-mint/35 bg-mint/[.045] shadow-[0_0_30px_rgba(61,220,132,.07),inset_0_1px_0_rgba(61,220,132,.12)]"
          : "border-carbon-700 bg-carbon-800 hover:border-carbon-600"
      }`}
    >
      <div className="flex items-start justify-between gap-3">
        <button
          type="button"
          onClick={() => { if (!isAction) sys.toggleTweak(tweak.id); }}
          disabled={isAction}
          className="flex items-start gap-2.5 rounded-lg text-left transition-opacity enabled:hover:opacity-85 disabled:cursor-default"
          aria-label={isAction ? tweak.title : `Alternar ${tweak.title}`}
        >
          <span className={`mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border transition-colors ${active ? "border-mint/30 bg-mint/10 text-mint" : "border-carbon-600 bg-carbon-750 text-silver-400"}`}>
            {isAction ? <Play size={15} /> : (() => { const I = CAT_ICON[tweak.category] ?? Zap; return <I size={15} />; })()}
          </span>
          <span className="min-w-0">
            <span className="block text-[12.5px] font-semibold leading-snug text-silver-100">{tweak.title}</span>
            <span className="mt-1 block text-[10.5px] leading-snug text-silver-500">{tweak.desc}</span>
          </span>
        </button>
        {isAction ? (
          <button onClick={() => sys.runAction(tweak.id)} className="shrink-0 rounded-lg border border-mint/40 bg-mint/10 px-2.5 py-1.5 font-mono text-[9px] font-bold uppercase tracking-widest text-mint transition-all hover:bg-mint hover:text-[#05281a]">
            Ejecutar
          </button>
        ) : (
          <Switch on={isOn} onToggle={() => sys.toggleTweak(tweak.id)} />
        )}
      </div>

      <div className="flex items-center justify-between gap-2 border-t border-white/5 pt-2.5">
        <code className="nice-scroll max-w-[58%] overflow-x-auto whitespace-nowrap font-mono text-[9px] text-silver-500 group-hover:text-silver-400">
          {cmd}
        </code>
        <div className="flex shrink-0 items-center gap-1.5">
          <span className={`flex items-center gap-1 rounded-full border px-1.5 py-0.5 font-mono text-[7.5px] font-bold tracking-wider ${risk.cls}`}>
            <span className="h-1 w-1 rounded-full" style={{ backgroundColor: risk.dot }} />{risk.label}
          </span>
          <span className="rounded-full border border-carbon-600 px-1.5 py-0.5 font-mono text-[7.5px] text-silver-500">{tweak.compat}</span>
        </div>
      </div>
    </div>
  );
}

export default function ControlCenter() {
  const sys = useSystem();
  const [cat, setCat] = useState("all");
  const [deviceOpen, setDeviceOpen] = useState(false);
  const logRef = useRef<HTMLDivElement>(null);
  const indexScore = useCountUp(sys.indexScore);

  const filtered = useMemo(() => TWEAKS.filter((t) => cat === "all" || t.category === cat), [cat]);
  const activeCount = useMemo(() => TWEAKS.filter((t) => t.kind === "toggle" && sys.enabled[t.id]).length, [sys.enabled]);

  useEffect(() => {
    if (logRef.current) logRef.current.scrollTop = logRef.current.scrollHeight;
  }, [sys.log]);

  const logColor = (type: string) =>
    type === "cmd" ? "text-silver-200" : type === "ok" ? "text-mint/90" : type === "warn" ? "text-amberx" : type === "err" ? "text-coral" : "text-silver-500";

  return (
    <section id="panel" className="relative border-y border-white/5 bg-carbon-900/60 py-20">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <SectionHeader
          index="// 01"
          eyebrow="CENTRO DE MANDO"
          title={<>Pulsa un interruptor.<br /><span className="text-mint">Siente la diferencia.</span></>}
          sub="Cada interruptor ejecuta el comando shell real en tu dispositivo (root o ADB). Este panel es una maqueta funcional idéntica a la app: telemetría, perfiles y registro en vivo."
        />

        <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
          {/* ══════════ IZQUIERDA · dispositivo + telemetría ══════════ */}
          <div className="panel relative flex flex-col gap-4 overflow-hidden p-5 lg:col-span-4">
            {/* halo optimize */}
            {sys.optimizing && <div aria-hidden="true" className="pointer-events-none absolute inset-0 z-10 bg-mint/[.06]" />}
            <div className="flex items-center justify-between">
              <span className="font-mono text-[9px] uppercase tracking-[0.28em] text-silver-500">Dispositivo objetivo</span>
              <span className="flex items-center gap-1.5 rounded-full border border-mint/30 bg-mint/10 px-2 py-0.5 font-mono text-[8.5px] font-bold tracking-widest text-mint">
                <ShieldCheck size={10} /> ROOT OK
              </span>
            </div>

            {/* selector de dispositivo */}
            <div className="relative">
              <button onClick={() => setDeviceOpen(v => !v)} className="flex w-full items-center justify-between gap-3 rounded-xl border border-carbon-600 bg-carbon-800 px-3.5 py-3 text-left transition-colors hover:border-silver-500/40" aria-haspopup="listbox" aria-expanded={deviceOpen}>
                <span className="flex items-center gap-3">
                  <span className="flex h-10 w-10 items-center justify-center rounded-lg bg-carbon-750"><Scan size={18} className="text-silver-300" /></span>
                  <span className="leading-tight">
                    <span className="block text-[13px] font-semibold text-silver-100">{sys.device.name} <span className="font-normal text-silver-500">· {sys.device.year}</span></span>
                    <span className="mt-0.5 block font-mono text-[8.5px] uppercase tracking-wider text-silver-500">{sys.device.chip} · {sys.device.ramGb} GB RAM · Android {sys.device.android}</span>
                  </span>
                </span>
                <ChevronDown size={16} className={`shrink-0 text-silver-500 transition-transform duration-300 ${deviceOpen ? "rotate-180" : ""}`} />
              </button>
              <AnimatePresence>
                {deviceOpen && (
                  <>
                    <button className="fixed inset-0 z-10 cursor-default" onClick={() => setDeviceOpen(false)} aria-label="Cerrar selector" />
                    <motion.ul
                      initial={{ opacity: 0, y: -6, scale: .98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: -6, scale: .98 }} transition={{ duration: .18 }}
                      className="absolute z-20 mt-2 w-full overflow-hidden rounded-xl border border-carbon-600 bg-carbon-850 shadow-[0_24px_60px_rgba(0,0,0,.6)]" role="listbox"
                    >
                      {sys.devices.map(d => (
                        <li key={d.id}>
                          <button onClick={() => { sys.setDeviceId(d.id); setDeviceOpen(false); }} className="flex w-full items-center justify-between gap-2 px-3 py-2.5 text-left transition-colors hover:bg-carbon-750" role="option" aria-selected={d.id === sys.device.id}>
                            <span className="leading-tight">
                              <span className="block text-[11.5px] font-semibold text-silver-200">{d.name}</span>
                              <span className="block font-mono text-[8px] uppercase tracking-wider text-silver-500">{d.chip} · {d.ramGb}GB · {d.hz}Hz</span>
                            </span>
                            <span className="flex items-center gap-2">
                              <span className="chip px-1.5 py-0.5 font-mono text-[7px] uppercase text-silver-500">{d.tag}</span>
                              {d.id === sys.device.id && <Check size={14} className="text-mint" />}
                            </span>
                          </button>
                        </li>
                      ))}
                    </motion.ul>
                  </>
                )}
              </AnimatePresence>
            </div>

            {/* Índice de rendimiento */}
            <div className="panel-inset relative overflow-hidden px-4 py-4 text-center">
              <div className="font-mono text-[9px] uppercase tracking-[0.3em] text-silver-500">Índice Argentum</div>
              <div className="mt-1 font-display text-[2.6rem] font-extrabold leading-none text-silver-100 tabular-nums">{indexScore.toLocaleString("es-ES")}</div>
              <div className="mt-2 flex items-center justify-center gap-2">
                <span className="rounded-full border border-mint/30 bg-mint/10 px-2 py-0.5 font-mono text-[9px] font-bold text-mint">▲ +{sys.boostPct}%</span>
                <span className="font-mono text-[8.5px] uppercase tracking-widest text-silver-500">vs fábrica · base {sys.device.baseScore.toLocaleString("es-ES")}</span>
              </div>
            </div>

            <FpsGraph />

            {/* gauges */}
            <div className="grid grid-cols-3 gap-2">
              <ArcGauge value={sys.cpuGhz} min={0.8} max={3.2} unit="GHz" label="CPU" accent="#3ddc84" size={118} />
              <ArcGauge value={sys.tempC} min={24} max={48} unit="°C" label="SoC" accent={sys.tempC > 38 ? "#ff6b57" : "#f5c542"} size={118} />
              <ArcGauge value={sys.ramFreeGb} min={0} max={sys.device.ramGb} unit="GB" label="RAM libre" accent="#cbccd4" size={118} />
            </div>

            {/* CTA principal */}
            <div className="mt-auto">
              <button
                onClick={sys.applyOptimize}
                disabled={sys.optimizing}
                className="group relative flex w-full items-center justify-center gap-2 overflow-hidden rounded-2xl bg-mint py-4 font-sans text-[14px] font-extrabold uppercase tracking-wide text-[#05281a] transition-all enabled:hover:-translate-y-0.5 enabled:hover:shadow-[0_18px_44px_rgba(61,220,132,.35)] disabled:cursor-wait"
              >
                {sys.optimizing && <span aria-hidden="true" className="pointer-events-none absolute inset-y-0 w-16 bg-white/50 blur-md animate-sweep" />}
                <Zap size={17} strokeWidth={2.8} fill="currentColor" fillOpacity={0.2} />
                {sys.optimizing ? "Optimizando…" : "Optimizar ahora"}
              </button>
              {sys.optimizing && (
                <p className="mt-2 h-4 text-center font-mono text-[9.5px] text-mint/80">{sys.optimizeStage}<span className="animate-blink">▌</span></p>
              )}
              <button onClick={sys.restoreDefaults} className="mt-2 flex w-full items-center justify-center gap-1.5 rounded-xl border border-carbon-600 py-2 font-mono text-[9px] uppercase tracking-[0.22em] text-silver-500 transition-colors hover:border-coral/40 hover:text-coral">
                <RotateCcw size={11} /> Restaurar valores de fábrica
              </button>
            </div>
          </div>

          {/* ══════════ DERECHA · biblioteca de ajustes ══════════ */}
          <div className="flex flex-col gap-3 lg:col-span-8">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-3">
                <h3 className="font-mono text-[10px] uppercase tracking-[0.28em] text-silver-500">Ajustes del sistema</h3>
                <span className="rounded-full border border-mint/25 bg-mint/10 px-2 py-0.5 font-mono text-[9px] font-bold text-mint">{activeCount} activos</span>
              </div>
              <span className="font-mono text-[8.5px] uppercase tracking-widest text-silver-600">root o via ADB · sin root no escribe</span>
            </div>

            {/* chips de categoría */}
            <div className="nice-scroll -mx-1 flex gap-2 overflow-x-auto px-1 pb-1">
              {CATEGORIES.map(c => {
                const Icon = CAT_ICON[c.id] ?? Zap;
                const selected = cat === c.id;
                return (
                  <button
                    key={c.id}
                    onClick={() => setCat(c.id)}
                    className={`flex shrink-0 items-center gap-1.5 rounded-full border px-3 py-1.5 text-[11px] font-medium transition-all ${
                      selected ? "border-silver-200/70 bg-silver-100 text-carbon-950" : "border-carbon-600 bg-carbon-800 text-silver-400 hover:text-silver-100"
                    }`}
                    aria-pressed={selected}
                  >
                    <Icon size={12} />{c.label}
                  </button>
                );
              })}
            </div>

            {/* tarjetas */}
            <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
              <AnimatePresence mode="popLayout">
                {filtered.map(t => (
                  <motion.div key={t.id} layout initial={{ opacity: 0, scale: .96 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: .96 }} transition={{ duration: .22 }}>
                    <TweakCard tweak={t} />
                  </motion.div>
                ))}
              </AnimatePresence>
            </div>

            {/* registro del sistema */}
            <div className="panel-inset flex min-h-0 flex-1 flex-col overflow-hidden">
              <div className="flex items-center justify-between border-b border-white/5 bg-carbon-850 px-4 py-2.5">
                <div className="flex items-center gap-2">
                  <TerminalSquare size={13} className="text-mint" />
                  <span className="font-mono text-[9px] uppercase tracking-[0.26em] text-silver-400">Registro del sistema</span>
                  <span className="flex h-1.5 w-1.5 animate-pulse-dot rounded-full bg-mint" />
                </div>
                <button onClick={sys.clearLog} className="flex items-center gap-1.5 font-mono text-[8.5px] uppercase tracking-widest text-silver-600 transition-colors hover:text-coral" aria-label="Vaciar registro">
                  <Trash2 size={11} /> Vaciar
                </button>
              </div>
              <div ref={logRef} className="nice-scroll h-36 overflow-y-auto px-4 py-2.5 font-mono text-[10px] leading-[1.7] lg:h-40" aria-live="polite">
                {sys.log.map(entry => (
                  <div key={entry.id} className={`flex gap-2 ${logColor(entry.type)}`}>
                    <span className="shrink-0 text-silver-600">{entry.time}</span>
                    <span className="break-all">{entry.text}</span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>

        {/* banda de compatibilidad */}
        <div className="mt-10 flex flex-wrap items-center justify-center gap-2 border-t border-white/5 pt-8 text-silver-500">
          <span className="mr-2 font-mono text-[9px] uppercase tracking-[0.28em] text-silver-600">Corre en:</span>
          {["Android 6.0 → 15", "Go Edition", "Android One", "MIUI", "One UI", "ColorOS", "LineageOS", "2 GB RAM o menos", "ARM 32/64", "sin Play Services"].map(t => (
            <span key={t} className="chip px-3 py-1.5 text-[10.5px] font-medium text-silver-400">{t}</span>
          ))}
        </div>
      </div>
    </section>
  );
}
