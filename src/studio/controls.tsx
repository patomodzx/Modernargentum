import { useEffect, useId, useRef, useState, type CSSProperties, type ReactNode } from 'react';
import { Check, ChevronDown, Minus, Plus, X, type LucideIcon } from 'lucide-react';
import { limit } from '../lib/profile';

export function Switch({ on, set, label, disabled }: { on: boolean; set: (v: boolean) => void; label: string; disabled?: boolean }) {
  return <button className="switch" aria-label={label} role="switch" aria-checked={on} title={label} disabled={disabled} onClick={() => set(!on)}><i /></button>;
}
export function IconButton({ icon: Icon, label, active, onClick, disabled, className = '' }: { icon: LucideIcon; label: string; active?: boolean; onClick: () => void; disabled?: boolean; className?: string }) {
  return <button type="button" title={label} aria-label={label} aria-pressed={active} onClick={onClick} disabled={disabled} className={`icon-button ${className}`}><Icon size={18} /></button>;
}
export function Heading({ icon: Icon, children, action }: { icon: LucideIcon; children: ReactNode; action?: ReactNode }) {
  return <header className="card-head"><Icon className="head-icon" size={23} /><h2>{children}</h2>{action && <div className="head-tail">{action}</div>}</header>;
}
export function Field({ title, note, children }: { title: ReactNode; note?: ReactNode; children: ReactNode }) {
  return <div className="field"><div><div className="field-name">{title}</div>{note && <div className="note">{note}</div>}</div>{children}</div>;
}
export function Select<T extends string>({ label, options, value, onChange, disabled }: { label: string; options: readonly T[]; value: T; onChange: (v: T) => void; disabled?: boolean }) {
  return <div className="select"><select disabled={disabled} aria-label={label} value={value} onChange={e => onChange(e.target.value as T)}>{options.map(opt => <option key={opt} value={opt}>{opt}</option>)}</select><ChevronDown size={15} /></div>;
}
export function Segments<T extends number | string>({ label, options, value, onChange, suffix, disabled }: { label: string; options: readonly T[]; value: T; onChange: (v: T) => void; suffix?: string; disabled?: boolean }) {
  return <div className="segments" role="group" aria-label={label}>{options.map(o => <button key={o} type="button" disabled={disabled} aria-pressed={o === value} onClick={() => onChange(o)}>{o}{suffix && <small>{suffix}</small>}</button>)}</div>;
}
export function Slider({ label, detail, icon: Icon, value, onChange, min = 0, max = 100, step = 1, disabled, axis = false, plain = false, suffix = '%' }: {
  label: string; detail?: string; icon?: LucideIcon; value: number; onChange: (n: number) => void;
  min?: number; max?: number; step?: number; disabled?: boolean; axis?: boolean; plain?: boolean; suffix?: string;
}) {
  const id = useId();
  const [text, setText] = useState<string | null>(null);
  // A wide, fine-grained 0.5–2.25 region; 2.25–8 remains reachable at the far end.
  const pos = axis ? (value <= 2.25 ? (value - .5) * 40 : 70 + (value - 2.25) * 30 / 5.75) : (value - min) / (max - min) * 100;
  const fmt = axis ? value.toFixed(2) : String(value);
  const commit = (n: number) => {
    if (Number.isFinite(n)) onChange(+limit(Math.round(n / step) * step, min, max).toFixed(2));
  };
  return <div className={`slider${plain ? ' plain' : ''}${disabled ? ' disabled' : ''}`}>
    <div className="slider-cap">
      <label htmlFor={id}>{Icon && <Icon size={18} />}{label}{detail && <span className="slider-detail">{detail}</span>}</label>
      {plain ? <output htmlFor={id}>{fmt}{suffix}</output> : <div className="stepper">
        <button aria-label={'Bajar ' + label} disabled={disabled || value <= min} onClick={() => commit(value - step)}><Minus size={14} /></button>
        <span><input aria-label={'Valor de ' + label} disabled={disabled} inputMode="decimal" value={text ?? fmt} onFocus={e => e.target.select()}
          size={4} maxLength={6} onChange={e => setText(e.target.value)} onBlur={() => { if (text?.trim()) commit(Number(text.replace(',', '.'))); setText(null); }}
          onKeyDown={e => { if (e.key === 'Enter') e.currentTarget.blur(); if (e.key === 'Escape') setText(null); }} />{axis ? '×' : suffix}</span>
        <button aria-label={'Subir ' + label} disabled={disabled || value >= max} onClick={() => commit(value + step)}><Plus size={14} /></button>
      </div>}
    </div>
    <input type="range" className="track" id={id} disabled={disabled} aria-label={label} aria-valuetext={fmt + (axis ? '×' : suffix)}
      style={{ '--percent': `${limit(pos, 0, 100)}%` } as CSSProperties} min={axis ? 0 : min} max={axis ? 100 : max} value={axis ? pos : value} step={axis ? .01 : step}
      onKeyDown={e => {
        if (!axis) return;
        if (['ArrowDown', 'ArrowLeft', 'ArrowRight', 'ArrowUp'].includes(e.key)) {
          e.preventDefault(); commit(value + (['ArrowDown', 'ArrowLeft'].includes(e.key) ? -step : step));
        }
      }}
      onChange={e => { const n = Number(e.target.value); commit(!axis ? n : n <= 70 ? .5 + n / 40 : 2.25 + (n - 70) * 5.75 / 30); }} />
  </div>;
}
export function RadioMark({ on }: { on: boolean }) {
  return <span className={'radio-mark' + (on ? ' on' : '')}>{on && <Check size={13} strokeWidth={3} />}</span>;
}
export function Dialog({ children, title, onClose, className = '', icon: Icon }: {
  children: ReactNode; title: string; onClose: () => void; className?: string; icon?: LucideIcon;
}) {
  const root = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const d = root.current!;
    if (d.showModal) d.showModal(); else d.setAttribute('open', '');
    const prev = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => { d.close?.(); document.body.style.overflow = prev; };
  }, []);
  return <dialog ref={root} aria-label={title} className={'dialog ' + className} onClick={e => { if (e.currentTarget === e.target) onClose(); }} onCancel={e => { e.preventDefault(); onClose(); }}>
    <div className="dialog-inner">
      <div className="dialog-head">{Icon && <span className="dialog-icon"><Icon size={22} /></span>}<h2>{title}</h2><IconButton icon={X} label="Cerrar" onClick={onClose} /></div>
      {children}
    </div>
  </dialog>;
}
