import { useState, type ReactNode } from "react";
import { Check, Copy } from "lucide-react";

/* ── Logotipo ARGENTUM ─────────────────────────────────────── */
export function LogoMark({ size = 34 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 64 64" aria-hidden="true">
      <rect width="64" height="64" rx="15" fill="#e7e8ec" />
      <path d="M35.5 6 15 36h12.5L27 58l22-31H35L40.5 6Z" fill="#0a0b0e" />
    </svg>
  );
}

/* ── Encabezado de sección ─────────────────────────────────── */
export function SectionHeader({ index, eyebrow, title, sub }: { index: string; eyebrow: string; title: ReactNode; sub?: string }) {
  return (
    <div className="mb-10 md:mb-14">
      <div className="flex items-center gap-3 font-mono text-[11px] tracking-[0.28em] text-mint/90">
        <span className="text-silver-500">{index}</span>
        <span className="h-px w-10 bg-carbon-600" />
        <span>{eyebrow}</span>
      </div>
      <h2 className="mt-4 font-display text-[clamp(1.55rem,4.6vw,2.9rem)] font-bold leading-[1.12] text-silver-100">{title}</h2>
      {sub && <p className="mt-4 max-w-2xl text-[15px] leading-relaxed text-silver-400">{sub}</p>}
    </div>
  );
}

/* ── Interruptor estilo iOS/Material con glow ────────────────── */
export function Switch({ on, onToggle, disabled }: { on: boolean; onToggle: () => void; disabled?: boolean }) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={on}
      disabled={disabled}
      onClick={onToggle}
      className={`group relative h-[26px] w-[46px] shrink-0 rounded-full border transition-all duration-300 ${
        on
          ? "border-mint/50 bg-mint/90 shadow-[0_0_16px_rgba(61,220,132,0.45),inset_0_1px_2px_rgba(255,255,255,.5)]"
          : "border-carbon-600 bg-carbon-700 shadow-[inset_0_2px_4px_rgba(0,0,0,.55)]"
      } ${disabled ? "opacity-40" : "cursor-pointer"}`}
    >
      <span
        className={`absolute top-[2px] h-[20px] w-[20px] rounded-full transition-all duration-300 ease-[cubic-bezier(.34,1.56,.64,1)] ${
          on ? "left-[22px] bg-[#05281a]" : "left-[2px] bg-silver-300 group-hover:bg-silver-200"
        } shadow-[0_2px_4px_rgba(0,0,0,.45),inset_0_1px_1px_rgba(255,255,255,.6)]`}
      />
    </button>
  );
}

/* ── Gauge de arco SVG ─────────────────────────────────────── */
export function ArcGauge({
  value, min, max, unit, label, size = 132, accent = "#3ddc84",
}: {
  value: number; min: number; max: number; unit: string; label: string; size?: number; accent?: string;
}) {
  const cx = size / 2;
  const cy = size / 2;
  const r = size / 2 - 12;
  const start = -210;      // grados
  const sweep = 240;
  const pct = Math.max(0, Math.min(1, (value - min) / (max - min)));
  const angle = (start + sweep * pct) * (Math.PI / 180);

  const polar = (deg: number, radius: number) => {
    const a = (deg * Math.PI) / 180;
    return { x: cx + radius * Math.cos(a - 0 * Math.PI) , y: cy + radius * Math.sin(a) };
  };
  // Arco desde 150° hasta 30° (barrido inferior)
  const arc = (fromDeg: number, toDeg: number, radius: number, stroke: string, width: number, opacity = 1) => {
    const p0 = polar(fromDeg, radius);
    const p1 = polar(toDeg, radius);
    const large = Math.abs(toDeg - fromDeg) > 180 ? 1 : 0;
    return (
      <path
        d={`M ${p0.x.toFixed(2)} ${p0.y.toFixed(2)} A ${radius} ${radius} 0 ${large} 1 ${p1.x.toFixed(2)} ${p1.y.toFixed(2)}`}
        fill="none" stroke={stroke} strokeWidth={width} strokeLinecap="round" opacity={opacity}
      />
    );
  };

  const needleLen = r - 16;
  const nx = cx + needleLen * Math.cos(angle);
  const ny = cy + needleLen * Math.sin(angle);

  return (
    <div className="flex flex-col items-center">
      <svg width={size} height={size * 0.78} viewBox={`0 0 ${size} ${size * 0.8}`} role="img" aria-label={`${label}: ${value}${unit}`}>
        {arc(150, 390, r, "#26272f", 9)}
        {arc(150, 150 + sweep * pct, r, accent, 9)}
        {/* marcas */}
        {[0, 0.25, 0.5, 0.75, 1].map((t) => {
          const a = ((150 + sweep * t) * Math.PI) / 180;
          const x1 = cx + (r - 16) * Math.cos(a), y1 = cy + (r - 16) * Math.sin(a);
          const x2 = cx + (r - 11) * Math.cos(a), y2 = cy + (r - 11) * Math.sin(a);
          return <line key={t} x1={x1} y1={y1} x2={x2} y2={y2} stroke="#555764" strokeWidth="1.6" strokeLinecap="round" />;
        })}
        {/* aguja */}
        <line x1={cx} y1={cy} x2={nx} y2={ny} stroke="#e7e8ec" strokeWidth="2.4" strokeLinecap="round"
          style={{ transition: "all .9s cubic-bezier(.34,1.4,.44,1)" }} />
        <circle cx={cx} cy={cy} r="4.6" fill="#e7e8ec" />
        <circle cx={cx} cy={cy} r="2" fill="#0a0b0e" />
      </svg>
      <div className="-mt-4 text-center">
        <div className="font-mono text-lg font-semibold leading-none text-silver-100 tabular-nums">
          {value}<span className="ml-0.5 text-[10px] font-medium text-silver-500">{unit}</span>
        </div>
        <div className="mt-1.5 font-mono text-[9px] uppercase tracking-[0.22em] text-silver-500">{label}</div>
      </div>
    </div>
  );
}

/* ── Botón copiar ──────────────────────────────────────────── */
export function CopyButton({ text }: { text: string }) {
  const [copied, setCopied] = useState(false);
  const copy = async () => {
    try { await navigator.clipboard.writeText(text); } catch {
      const ta = document.createElement("textarea");
      ta.value = text; document.body.appendChild(ta); ta.select();
      try { document.execCommand("copy"); } catch { /* noop */ }
      document.body.removeChild(ta);
    }
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1600);
  };
  return (
    <button onClick={copy} aria-label="Copiar" className="rounded-md p-1.5 text-silver-500 transition-colors hover:bg-carbon-750 hover:text-silver-200">
      {copied ? <Check size={14} className="text-mint" /> : <Copy size={14} />}
    </button>
  );
}

/* ── Bloque de código con copia ────────────────────────────── */
export function CodeBlock({ title, code }: { title: string; code: string }) {
  return (
    <div className="overflow-hidden rounded-xl border border-carbon-700 bg-carbon-900">
      <div className="flex items-center justify-between border-b border-carbon-700 bg-carbon-850 px-4 py-2">
        <span className="font-mono text-[10px] uppercase tracking-[0.2em] text-silver-500">{title}</span>
        <CopyButton text={code} />
      </div>
      <pre className="nice-scroll overflow-x-auto p-4 font-mono text-[11.5px] leading-relaxed text-silver-300">{code}</pre>
    </div>
  );
}

/* ── Chip de riesgo ────────────────────────────────────────── */
export function RiskDot({ color }: { color: string }) {
  return <span className="inline-block h-1.5 w-1.5 rounded-full" style={{ backgroundColor: color }} />;
}
