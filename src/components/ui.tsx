"use client";

import { useEffect, useRef, useState, type ButtonHTMLAttributes, type HTMLAttributes, type ReactNode } from "react";
import { X } from "lucide-react";

export function Card({ className = "", ...rest }: HTMLAttributes<HTMLDivElement>) {
  return <div className={`rounded-[1.5rem] border border-white/[0.04] bg-surface transition-colors duration-300 ${className}`} {...rest} />;
}

export function SectionTitle({ icon, children, right }: { icon: ReactNode; children: ReactNode; right?: ReactNode }) {
  return (
    <div className="mb-3 mt-7 flex items-center justify-between gap-3">
      <h2 className="flex items-center gap-2 text-[17px] font-semibold text-accent-soft">
        <span className="text-accent-soft">{icon}</span>
        {children}
      </h2>
      {right}
    </div>
  );
}

export function Chip({ active, onClick, children, className = "" }: { active?: boolean; onClick?: () => void; children: ReactNode; className?: string }) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={active}
      className={`pressable rounded-full px-4 py-2 text-[15px] font-medium ${
        active ? "bg-accent text-white shadow-[0_6px_20px_rgba(124,58,237,0.35)]" : "bg-surface-2 text-ink-2 hover:bg-surface-3 hover:text-ink"
      } ${className}`}
    >
      {children}
    </button>
  );
}

export function Segmented({
  options,
  value,
  onChange,
  className = "",
}: {
  options: { id: string; label: string }[];
  value: string;
  onChange: (id: string) => void;
  className?: string;
}) {
  const long = options.some((o) => o.label.length > 8);
  const cols = long ? 2 : Math.max(1, Math.min(5, options.length));
  const grid: Record<number, string> = { 1: "grid-cols-1", 2: "grid-cols-2", 3: "grid-cols-3", 4: "grid-cols-4", 5: "grid-cols-5" };
  return (
    <div className={`relative grid ${grid[cols] ?? "grid-cols-3"} gap-1 overflow-hidden rounded-2xl bg-black/30 p-1.5 ${className}`}>
      {options.map((o) => (
        <button
          key={o.id}
          type="button"
          onClick={() => onChange(o.id)}
          aria-pressed={value === o.id}
          className={`pressable truncate rounded-xl px-2 py-2.5 text-[14px] font-semibold ${
            value === o.id ? "bg-accent text-white shadow-[0_6px_18px_rgba(124,58,237,0.35)]" : "text-ink-2 hover:text-ink"
          }`}
        >
          {o.label}
        </button>
      ))}
    </div>
  );
}

export function Toggle({ checked, onChange, label }: { checked: boolean; onChange: (v: boolean) => void; label?: string }) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={label}
      onClick={() => onChange(!checked)}
      className={`pressable relative h-8 w-14 shrink-0 rounded-full ${checked ? "bg-accent shadow-[0_0_18px_rgba(124,58,237,0.45)]" : "bg-surface-3"}`}
    >
      <span className={`absolute top-1 h-6 w-6 rounded-full bg-white shadow transition-all duration-300 ease-[cubic-bezier(0.34,1.56,0.64,1)] ${checked ? "left-7 scale-105" : "left-1"}`} />
    </button>
  );
}

type BtnProps = ButtonHTMLAttributes<HTMLButtonElement> & { variant?: "primary" | "soft" | "outline" | "ghost" | "warn" };

export function Btn({ variant = "ghost", className = "", ...rest }: BtnProps) {
  const base = "pressable inline-flex items-center justify-center gap-2 rounded-full px-5 py-3 text-[15px] font-semibold disabled:pointer-events-none disabled:opacity-50";
  const styles: Record<string, string> = {
    primary: "bg-accent text-white shadow-[0_10px_30px_rgba(124,58,237,0.35)] hover:bg-accent-2 hover:shadow-[0_12px_34px_rgba(124,58,237,0.5)]",
    soft: "bg-accent-faint text-accent-soft hover:bg-accent/30",
    outline: "border border-accent-soft/60 text-accent-soft hover:bg-accent-faint",
    ghost: "bg-surface-2 text-ink hover:bg-surface-3",
    warn: "bg-warn/15 text-warn border border-warn/40 hover:bg-warn/25",
  };
  return <button type="button" className={`${base} ${styles[variant]} ${className}`} {...rest} />;
}

export function Badge({ tone = "accent", children }: { tone?: "accent" | "ok" | "warn" | "bad" | "muted"; children: ReactNode }) {
  const s: Record<string, string> = {
    accent: "bg-accent-faint text-accent-soft",
    ok: "bg-ok/15 text-ok",
    warn: "bg-warn/15 text-warn",
    bad: "bg-bad/15 text-bad",
    muted: "bg-surface-3 text-ink-2",
  };
  return <span className={`inline-flex items-center whitespace-nowrap rounded-full px-2.5 py-1 text-xs font-semibold transition-colors duration-300 ${s[tone]}`}>{children}</span>;
}

export function Dots({ level, max = 5 }: { level: number; max?: number }) {
  return (
    <span className="inline-flex gap-1">
      {Array.from({ length: max }).map((_, i) => (
        <span key={i} className={`h-1.5 w-3 rounded-full transition-all duration-500 ${i < level ? "bg-accent-soft" : "bg-surface-3"}`} style={{ transitionDelay: `${i * 45}ms` }} />
      ))}
    </span>
  );
}

export function Sheet({ open, onClose, title, children }: { open: boolean; onClose: () => void; title: string; children: ReactNode }) {
  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [open, onClose]);
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center sm:items-center" role="dialog" aria-modal="true">
      <div className="absolute inset-0 animate-fade-in bg-black/75 backdrop-blur-[3px]" onClick={onClose} />
      <div className="relative max-h-[88vh] w-full max-w-md animate-sheet-in overflow-y-auto rounded-t-[1.75rem] bg-surface p-5 pb-[calc(1.25rem+env(safe-area-inset-bottom))] shadow-[0_-10px_40px_rgba(0,0,0,0.5)] sm:rounded-[1.75rem]">
        <div className="mx-auto mb-4 h-1 w-10 rounded-full bg-surface-3 sm:hidden" />
        <div className="mb-4 flex items-center justify-between">
          <h3 className="animate-rise text-lg font-bold">{title}</h3>
          <button type="button" onClick={onClose} aria-label="Cerrar" className="pressable rounded-full p-2 text-ink-2 hover:bg-surface-2">
            <X size={18} />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}

export function Kv({ label, value }: { label: string; value: ReactNode }) {
  return (
    <div className="flex items-center justify-between gap-3 border-b border-white/5 py-2.5 text-[15px] last:border-0">
      <span className="text-ink-3">{label}</span>
      <span className="text-right font-medium text-ink">{value}</span>
    </div>
  );
}

/** Animación de entrada al hacer scroll, con IntersectionObserver. */
export function Reveal({ children, delay = 0, className = "" }: { children: ReactNode; delay?: number; className?: string }) {
  const ref = useRef<HTMLDivElement | null>(null);
  const [visible, setVisible] = useState(false);
  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    if (typeof IntersectionObserver === "undefined") {
      setVisible(true);
      return;
    }
    const io = new IntersectionObserver(
      (entries) => {
        if (entries[0]?.isIntersecting) {
          setVisible(true);
          io.disconnect();
        }
      },
      { rootMargin: "0px 0px -30px 0px", threshold: 0.06 },
    );
    io.observe(el);
    return () => io.disconnect();
  }, []);
  return (
    <div ref={ref} className={`reveal ${visible ? "is-visible" : ""} ${className}`} style={{ transitionDelay: `${delay}ms` }}>
      {children}
    </div>
  );
}

/** Contador que interpola suavemente hasta el valor objetivo. */
export function AnimatedNumber({ value, decimals = 0 }: { value: number; decimals?: number }) {
  const [shown, setShown] = useState(value);
  const prev = useRef(value);
  useEffect(() => {
    const from = prev.current;
    const start = performance.now();
    const dur = 480;
    let raf = 0;
    const tick = (t: number) => {
      const p = Math.min(1, (t - start) / dur);
      const e = 1 - Math.pow(1 - p, 3);
      setShown(from + (value - from) * e);
      if (p < 1) raf = requestAnimationFrame(tick);
      else prev.current = value;
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [value]);
  return <span className="tabular">{shown.toFixed(decimals)}</span>;
}

export function Skeleton({ className = "" }: { className?: string }) {
  return <div className={`shimmer animate-shimmer rounded-2xl ${className}`} />;
}

export function LivePulse({ tone = "text-ok", label }: { tone?: string; label?: string }) {
  return (
    <span className="inline-flex items-center gap-2 text-[12px] font-semibold text-ink-2">
      <span className={`live-dot h-1.5 w-1.5 rounded-full ${tone} bg-current`} />
      {label ?? "En vivo"}
    </span>
  );
}

export function Steps({ total, current }: { total: number; current: number }) {
  return (
    <div className="flex gap-1">
      {Array.from({ length: total }).map((_, i) => (
        <span key={i} className={`h-1.5 flex-1 rounded-full transition-all duration-500 ${i <= current ? "bg-accent-soft" : "bg-white/10"}`} />
      ))}
    </div>
  );
}
