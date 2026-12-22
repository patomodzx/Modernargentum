import React from "react";
import {
  Activity, Battery, Bell, Bluetooth, Box, Brain, Check, Cloud, Crosshair, Cpu, HardDrive, Download,
  Fan, Feather, Fingerprint, Flame, Folder, Gamepad2, Gauge, Grid3X3, Layers, MemoryStick, Minus,
  Monitor, Moon, Mic, Network, Nfc, Play, Radar, Rocket, Search, Shield, Signal, SlidersHorizontal,
  Snowflake, Sparkles, Swords, Target, Thermometer, Trash2, Trophy, Unlock, Video, Wifi, Zap, PartyPopper, LucideIcon,
} from "lucide-react";
import { cn } from "../utils/cn";

export const ICONS: Record<string, LucideIcon> = {
  activity: Activity, battery: Battery, bell: Bell, box: Box, brain: Brain, check: Check,
  cloud: Cloud, crosshair: Crosshair, cpu: Cpu, disk: HardDrive, fan: Fan, feather: Feather,
  finger: Fingerprint, flame: Flame, folder: Folder, gauge: Gauge, grid: Grid3X3,
  layers: Layers, memory: MemoryStick, minus: Minus, monitor: Monitor, moon: Moon,
  network: Network, play: Play, radar: Radar, rocket: Rocket, search: Search, shield: Shield,
  sliders: SlidersHorizontal, snow: Snowflake, sparkles: Sparkles, swords: Swords, target: Target,
  thermo: Thermometer, trash: Trash2, trophy: Trophy, unlock: Unlock, video: Video,
  wifi: Wifi, zap: Zap, party: PartyPopper, gpu: Cpu, mic: Mic,
  download: Download, bluetooth: Bluetooth, nfc: Nfc, signal: Signal, gamepad: Gamepad2,
};

export function Icon({ name, className }: { name: string; className?: string }) {
  const C = ICONS[name] ?? Sparkles;
  return <C className={className} strokeWidth={2} />;
}

/* ---------------- Toggle ---------------- */
export function Toggle({ on, onClick, small }: { on: boolean; onClick: () => void; small?: boolean }) {
  return (
    <button
      onClick={(e) => {
        e.stopPropagation();
        onClick();
      }}
      aria-pressed={on}
      className={cn(
        "relative shrink-0 rounded-full transition-all duration-300 ease-out active:scale-90",
        small ? "h-7 w-12" : "h-8 w-14",
        on ? "bg-gradient-to-r from-violet to-violet2 shadow-[0_0_18px_rgba(124,58,237,0.45)]" : "bg-card3"
      )}
    >
      <span
        className={cn(
          "absolute top-1/2 -translate-y-1/2 rounded-full bg-white shadow transition-all duration-300 ease-[cubic-bezier(.34,1.56,.64,1)]",
          small ? "h-5 w-5" : "h-6 w-6",
          on ? (small ? "left-[26px]" : "left-[30px]") : "left-1"
        )}
      />
    </button>
  );
}

/* ---------------- Slider ---------------- */
export function Slider({
  value, min, max, step = 0.01, onChange, format,
}: {
  value: number; min: number; max: number; step?: number;
  onChange: (v: number) => void; format?: (v: number) => string;
}) {
  const pct = ((value - min) / (max - min)) * 100;
  return (
    <input
      type="range"
      className="void-range"
      style={{ "--fill": `${pct}%` } as React.CSSProperties}
      value={value}
      min={min}
      max={max}
      step={step}
      onChange={(e) => onChange(parseFloat(e.target.value))}
      aria-label={format ? format(value) : String(value)}
    />
  );
}

/* ---------------- Planet logo (SVG, estilo VOID) ---------------- */
export function PlanetLogo({ size = 56, className }: { size?: number; className?: string }) {
  return (
    <svg width={size} height={size} viewBox="0 0 100 100" className={className} aria-hidden>
      <defs>
        <radialGradient id="pl" cx="38%" cy="34%" r="75%">
          <stop offset="0%" stopColor="#ffffff" />
          <stop offset="40%" stopColor="#d8b4fe" />
          <stop offset="75%" stopColor="#7c3aed" />
          <stop offset="100%" stopColor="#2e1065" />
        </radialGradient>
        <filter id="plg" x="-40%" y="-40%" width="180%" height="180%">
          <feGaussianBlur stdDeviation="2.2" result="b" />
          <feMerge>
            <feMergeNode in="b" />
            <feMergeNode in="SourceGraphic" />
          </feMerge>
        </filter>
      </defs>
      <circle cx="50" cy="50" r="26" fill="url(#pl)" filter="url(#plg)" />
      <circle cx="42" cy="42" r="5" fill="#3b0764" opacity="0.5" />
      <circle cx="58" cy="56" r="3.4" fill="#3b0764" opacity="0.45" />
      <circle cx="54" cy="38" r="2.2" fill="#3b0764" opacity="0.4" />
      <ellipse cx="50" cy="50" rx="44" ry="13" fill="none" stroke="#e9d5ff" strokeWidth="3" transform="rotate(-18 50 50)" filter="url(#plg)" />
      <ellipse cx="50" cy="50" rx="44" ry="13" fill="none" stroke="#a855f7" strokeWidth="1.2" transform="rotate(-18 50 50)" opacity="0.7" />
    </svg>
  );
}

/* ---------------- Hz gauge (arco segmentado) ---------------- */
export function HzGauge({ hz }: { hz: number }) {
  const segs = 28;
  const active = Math.round((hz / 144) * segs);
  return (
    <div className="relative h-[74px] w-[74px]">
      <svg viewBox="0 0 80 80" className="h-full w-full -rotate-[225deg]">
        {Array.from({ length: segs }).map((_, i) => {
          const a = (i / segs) * Math.PI * 1.5;
          const r = 34;
          const x1 = 40 + Math.cos(a) * r;
          const y1 = 40 + Math.sin(a) * r;
          const x2 = 40 + Math.cos(a) * (r + 5);
          const y2 = 40 + Math.sin(a) * (r + 5);
          return (
            <line
              key={i}
              x1={x1} y1={y1} x2={x2} y2={y2}
              stroke={i < active ? "#a855f7" : "#2e2e3e"}
              strokeWidth="3.4"
              strokeLinecap="round"
            />
          );
        })}
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <span className="tnum font-display text-[22px] font-700 leading-none text-white">{hz}</span>
        <span className="text-[10px] font-medium text-zinc-500">Hz</span>
      </div>
    </div>
  );
}

/* ---------------- Section title ---------------- */
export function SectionTitle({ children, right }: { children: React.ReactNode; right?: React.ReactNode }) {
  return (
    <div className="mb-3 flex items-center justify-between px-1">
      <h3 className="font-display text-[13px] font-600 uppercase tracking-[0.14em] text-zinc-400">{children}</h3>
      {right}
    </div>
  );
}

/* ---------------- Status pill ---------------- */
export function Pill({ on, children }: { on: boolean; children: React.ReactNode }) {
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-[11px] font-600",
        on ? "bg-mint/15 text-mint" : "bg-white/5 text-zinc-500"
      )}
    >
      <span className={cn("h-1.5 w-1.5 rounded-full", on ? "bg-mint" : "bg-zinc-600")} />
      {children}
    </span>
  );
}

/* ---------------- CountUp (números animados) ---------------- */
export function CountUp({ value, className }: { value: number; className?: string }) {
  const [display, setDisplay] = React.useState(value);
  const prev = React.useRef(value);
  React.useEffect(() => {
    const from = prev.current;
    const to = value;
    if (from === to) return;
    const start = performance.now();
    const dur = 600;
    let raf = 0;
    const tick = (t: number) => {
      const p = Math.min(1, (t - start) / dur);
      const eased = 1 - Math.pow(1 - p, 3);
      setDisplay(Math.round(from + (to - from) * eased));
      if (p < 1) raf = requestAnimationFrame(tick);
      else prev.current = to;
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [value]);
  return <span className={cn("tnum", className)}>{display}</span>;
}

/* ---------------- Segmented control ---------------- */
export function Segmented<T extends string>({
  options, value, onChange,
}: {
  options: { id: T; label: string }[];
  value: T;
  onChange: (v: T) => void;
}) {
  return (
    <div className="flex rounded-2xl bg-void2 p-1">
      {options.map((o) => (
        <button
          key={o.id}
          onClick={() => onChange(o.id)}
          className={cn(
            "flex-1 rounded-xl px-2 py-2.5 text-[12px] font-600 transition-all duration-200 active:scale-95",
            value === o.id ? "bg-violet/25 text-violet2 shadow-[inset_0_0_0_1px_rgba(168,85,247,0.45)]" : "text-zinc-500 hover:text-zinc-300"
          )}
        >
          {o.label}
        </button>
      ))}
    </div>
  );
}

/* ---------------- Dots indicator (perfiles) ---------------- */
export function Dots({ n, total = 5 }: { n: number; total?: number }) {
  return (
    <div className="flex gap-1">
      {Array.from({ length: total }).map((_, i) => (
        <span key={i} className={cn("h-[5px] w-[14px] rounded-full", i < n ? "bg-violet2" : "bg-card3")} />
      ))}
    </div>
  );
}
