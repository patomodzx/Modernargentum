import { useId, useState } from 'react';
import { Activity, ArrowUpFromLine, ChartSpline, Check, ChevronRight, CircleHelp, Cpu, Crosshair, Fingerprint, Focus, Gauge, Layers3, Link2, LockKeyhole, LockKeyholeOpen, MoveHorizontal, MoveVertical, RotateCcw, Scan, ShieldCheck, Wind, Zap } from 'lucide-react';
import { anchors, applyPreset, curves, filters, gestures, limit, presetLabels, rates, region, selectedPreset, suggestedRate, widths, zones, type Profile } from '../lib/profile';
import { Field, Heading, IconButton, RadioMark, Segments, Select, Slider, Switch } from './controls';
import { type Metrics } from './platform';
import { WriteLabel } from './profiles';
import { grips } from '../lib/performance';
import type { Store } from './use-profiles';

const profileIcons = [Wind, Layers3, Zap, Crosshair];
export function QuickProfiles({ store, notice }: { store: Store; notice: (s: string) => void }) {
  const p = store.row.config;
  const selected = selectedPreset(p);
  return <div className="presets" role="group" aria-label="Perfiles rápidos">
    {presetLabels.map(([title, note], i) => {
      const Icon = profileIcons[i];
      return <button key={title} className={'preset preset-' + i} aria-pressed={selected === i} onClick={() => {
        if (p.locked) return notice('Desbloquea los ejes para cambiar de perfil.');
        store.edit(applyPreset(p, i));
        notice(`${title} · ${store.row.game.name}`);
      }}>
        <span className="preset-icon"><Icon size={22} /></span><span className="preset-copy"><strong>{title}</strong><small>{note}</small></span><RadioMark on={selected === i} />
      </button>;
    })}
  </div>;
}

const paths = ['M3 41 L86 4', 'M3 41 C40 40 63 32 86 4', 'M3 41 C9 20 33 7 86 4', 'M3 41 C30 41 39 38 48 24 S60 5 86 4'];
function Curve({ index, selected }: { index: number; selected: boolean }) {
  const id = useId().replace(/:/g, '');
  return <svg className="chart" viewBox="0 0 90 46" aria-hidden="true" preserveAspectRatio="none">
    <defs><linearGradient id={id} x1="0" x2="0" y1="0" y2="1"><stop offset="0" stopColor="currentColor" stopOpacity={selected ? .42 : .23} /><stop offset="1" stopColor="currentColor" stopOpacity=".01" /></linearGradient></defs>
    <path d="M3 5V42H87M24 5V42M45 5V42M66 5V42M3 17H87M3 29H87" fill="none" stroke="currentColor" strokeOpacity=".14" strokeWidth=".75" strokeDasharray="2 2" />
    <path d={paths[index]+' L86 42 L3 42Z'} fill={`url(#${id})`} />
    <path d={paths[index]} fill="none" stroke="currentColor" vectorEffect="non-scaling-stroke" strokeWidth="2.25" strokeLinecap="round" />
    <circle cx="86" cy="4" r="2.7" fill="currentColor" />
  </svg>;
}
export function ZonePreview({ p, set }: { p: Profile; set?: (next: Partial<Profile>) => void }) {
  const r = region(p);
  const unlocked = !!set && p.focus && !p.locked;
  const zone = zones.indexOf(p.zone);
  const [x0, x1, y0, y1] = zone === 1 ? [.5, 1, 0, 1] : zone === 2 ? [0, .5, 0, 1] : zone === 3 ? [p.zx0, p.zx1, p.zy0, p.zy1] : [0, 1, 0, 1];
  return <button className="zone-preview grid-bg" aria-label="Fijar punto de anclaje en pantalla" disabled={!unlocked}
    onClick={e => {
      const b = e.currentTarget.getBoundingClientRect();
      const fx = limit(((e.clientX - b.left) / b.width - x0) / (x1 - x0), .12, .88);
      const fy = limit(((e.clientY - b.top) / b.height - y0) / (y1 - y0), .12, .88);
      set?.({ anchor: anchors[3], fx, fy });
    }}>
    <span style={{ left: r.x0 * 100 + '%', top: r.y0 * 100 + '%', width: (r.x1 - r.x0) * 100 + '%', height: (r.y1 - r.y0) * 100 + '%' }} />
    <Focus size={26} style={{ left: r.x * 100 + '%', top: r.y * 100 + '%' }} />
  </button>;
}

export function Panel({ store, metrics, notice, info, test, reset, hud, settings }: {
  store: Store; metrics: Metrics; notice: (s: string) => void; info: () => void; test: () => void; reset: () => void; hud: () => void; settings: () => void;
}) {
  const { row: { config: p }, edit: set } = store;
  const [more, showMore] = useState(false);
  const axis = !p.enabled || p.locked;
  const rate = p.adaptive ? suggestedRate(metrics.display || 60) : p.rate;
  return <div className="dashboard">
    <section className="card sensitivity">
      <Heading icon={Fingerprint} action={<>
        <IconButton label={p.linked ? 'Desvincular X e Y' : 'Vincular X e Y'} icon={Link2} active={p.linked} disabled={axis} onClick={() => { set({ linked: !p.linked, ...(!p.linked && { my: p.mx }) }); notice(p.linked ? 'Ejes independientes' : 'Ejes vinculados al valor de X'); }} />
        <IconButton label={p.locked ? 'Desbloquear coordenadas' : 'Bloquear coordenadas'} icon={p.locked ? LockKeyhole : LockKeyholeOpen} active={p.locked} onClick={() => { set({ locked: !p.locked }); notice(!p.locked ? 'Ejes y zona bloqueados' : 'Coordenadas desbloqueadas'); }} />
        <span className="vline" />
        <IconButton label="Restablecer X e Y a 1:1" icon={RotateCcw} disabled={axis} onClick={() => { set({ mx: 1, my: 1, lift: 0, curve: curves[0], filter: filters[0], gesture: gestures[0], corner: 0 }); notice('Respuesta nativa · X e Y 1:1'); }} />
      </>}>Sensibilidad táctil</Heading>
      <div className="sliders">
        <Slider label="Eje X" detail="Horizontal" icon={MoveHorizontal} value={p.mx} axis min={.5} max={8} step={.05} disabled={axis} onChange={mx => set(p.linked ? { mx, my: mx } : { mx })} />
        <Slider label="Eje Y" detail="Vertical" icon={MoveVertical} value={p.my} axis min={.5} max={8} step={.05} disabled={axis} onChange={my => set(p.linked ? { mx: my, my } : { my })} />
        <Slider label="Elevación de arrastre" icon={ArrowUpFromLine} value={p.lift} disabled={axis} onChange={lift => set({ lift })} />
      </div>
      <div className="motor-row"><div className="motor-title"><Activity size={18} />Motor de calibración<IconButton className="bare" label="Cómo funciona el motor" icon={CircleHelp} onClick={info} /></div>
        {store.state.phase !== 'ready' && <span className="inline-status" role="status"><WriteLabel row={store.row} state={store.state} /></span>}
        <Switch label="Motor de calibración" on={p.enabled} set={enabled => { set({ enabled }); notice(enabled ? 'Calibración del perfil activada' : 'Motor del perfil apagado · respuesta 1:1'); }} /></div>
    </section>
    <section className="card quick">
      <Heading icon={Zap}>Perfiles rápidos</Heading><QuickProfiles store={store} notice={notice} />
    </section>
    <section className="card response">
      <Heading icon={ChartSpline}>Curva de respuesta</Heading>
      <div className="curves" role="group" aria-label="Curva de velocidad">
        {curves.map((c, i) => <button className="curve" key={c} aria-pressed={c === p.curve} disabled={!p.enabled} onClick={() => set({ curve: c })}>
          {c === p.curve && <span className="curve-check"><Check size={11} strokeWidth={3} /></span>}
          <Curve index={i} selected={c === p.curve} /><span>{c}</span>
        </button>)}
      </div>
      <div className="grip-select"><span>Estilo de agarre</span><div role="group" aria-label="Estilo de agarre">{grips.map(({name,...values})=><button key={name} disabled={axis} aria-pressed={Object.entries(values).every(([k,v])=>p[k as keyof Profile]===v)} onClick={()=>{set({...values,linked:false});notice(`${name} · ajustado al perfil`);}}>{name}</button>)}</div><small className="note">Ajusta ejes y curva. El preset Giroscopio no activa sensores.</small></div>
      <Field title="Gesto de arrastre"><Select label="Perfil de gesto de arrastre" options={gestures} value={p.gesture} onChange={gesture => set({ gesture })} disabled={!p.enabled} /></Field>
      <Slider label="Dinámica de esquina" value={p.corner} onChange={corner => set({ corner })} plain disabled={!p.enabled} />
    </section>
    <section className="card hardware">
      <Heading icon={Cpu} action={<IconButton className="bare" icon={CircleHelp} label="Acerca del muestreo" onClick={info} />}>Hardware táctil</Heading>
      <div className="field-name">Muestreo del filtro</div>
      <Segments label="Muestreo del digitalizador" options={rates} value={rate} suffix=" Hz" onChange={v => set({ rate: v, adaptive: false })} />
      <Field title="Ajuste adaptativo" note={metrics.display ? `Pantalla: ${metrics.display} Hz${metrics.mode ? '' : ' estimados'}` : 'Midiendo frecuencia…'}><Switch label="Ajuste adaptativo" on={p.adaptive} set={v => set({ adaptive: v, rate })} /></Field>
      <Field title="Filtro de jitter"><Select label="Filtro de jitter" options={filters} value={p.filter} onChange={filter => set({ filter })} /></Field>
      <p className="note">Referencia de software. No cambia los Hz físicos del digitalizador.</p>
    </section>
    <section className="card zone-card">
      <Heading icon={Scan}>Zona de detección</Heading>
      <Field title="Partición de pantalla"><Select label="Partición de pantalla" options={zones} value={p.zone} onChange={zone => set({ zone })} disabled={p.locked} /></Field>
      {p.zone === zones[3] && <div className="custom-sliders">{(['zx0','zx1','zy0','zy1'] as const).map((k, i) => <Slider key={k} label={['Izquierda', 'Derecha', 'Arriba', 'Abajo'][i]} value={Math.round(p[k]*100)} plain disabled={p.locked} onChange={n => {
        const v = n / 100;
        set({ [k]: i === 0 ? Math.min(v, p.zx1 - .1) : i === 1 ? Math.max(v, p.zx0 + .1) : i === 2 ? Math.min(v, p.zy1 - .1) : Math.max(v, p.zy0 + .1) });
      }} />)}</div>}
      <ZonePreview p={p} set={set} />
      <Field title="Anclaje focal" note={p.locked ? 'Coordenadas bloqueadas' : p.focus ? 'Toca el diagrama para colocar el ancla.' : 'Delimita el área de respuesta.'}><Switch label="Anclaje focal" on={p.focus} set={focus => set({ focus })} disabled={p.locked} /></Field>
      {p.focus && <>
        <Field title="Punto focal"><Select label="Ancla de toque focal" value={p.anchor} options={anchors} onChange={anchor => set({ anchor })} disabled={p.locked} /></Field>
        <Segments label="Anchura de anclaje" value={p.width} options={widths} onChange={width => set({ width })} disabled={p.locked} />
        <Slider label="Dispersión vertical" value={p.spread} onChange={spread => set({ spread })} plain disabled={p.locked} />
      </>}
    </section>
    <section className="card health-card">
      <Heading icon={Gauge}>Estado del motor</Heading>
      <Field title="Controlador" note={metrics.mode ? metrics.status || 'Configuración de Android' : 'Solo dentro del panel'}><span className="badge">{metrics.mode === 'NONE' ? 'Sin conectar' : metrics.mode || 'Web'}</span></Field>
      {metrics.mode && <button className="list-action" onClick={settings}><Link2 />{metrics.bound ? 'Vinculado a ' + store.row.game.name : 'Vincular al juego'}<ChevronRight /></button>}
      <Field title="Protección térmica" note={metrics.cooldown ? `En pausa · ${metrics.cooldown} s` : 'Pausa de seguridad en Android'}><Switch label="Protección térmica" on={p.thermal} set={thermal => set({ thermal })} /></Field>
      <button className="list-action" onClick={hud}><Gauge />Panel rápido y telemetría<ChevronRight /></button>
      <button className="list-action" onClick={test}><Fingerprint />Probar respuesta<ChevronRight /></button>
      <button className="list-action" onClick={() => showMore(!more)} aria-expanded={more}><ShieldCheck />Seguridad y restauración<ChevronRight className={more ? 'rotated' : ''} /></button>
      {more && <div className="more-reset"><p className="note">Vuelve al tacto 1:1 y desactiva el motor del perfil sin modificar el juego. Conserva tu keymap.</p><button className="button secondary" onClick={reset}><RotateCcw />Restablecer perfil</button></div>}
    </section>
  </div>;
}
