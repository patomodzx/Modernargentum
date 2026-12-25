import { useEffect, useRef, useState, type PointerEvent as ReactPointer } from 'react';
import { Activity, ArrowLeft, ArrowRight, Check, ChevronRight, CircleDot, Crosshair, Fingerprint, Hand, Monitor, MoveHorizontal, RotateCcw, Scan, Sparkles, Target, Trash2 } from 'lucide-react';
import { applyPreset, limit, presetLabels, region, suggestedRate, transform, zones, type Profile } from '../lib/profile';
import { Dialog, Field, Heading, IconButton, Segments, Switch } from './controls';
import type { Metrics } from './platform';
import type { Store } from './use-profiles';
import { ZonePreview } from './panel';
import { TouchHealth } from './touch-health';

function samples(e: PointerEvent) {
  const batch = e.getCoalescedEvents?.();
  return batch?.length ? batch : [e];
}
function xy(e: PointerEvent, b: DOMRect) { return [e.clientX - b.left, e.clientY - b.top] as const; }
type Line = { raw: [number,number]; adjusted: [number,number]; last: [number,number]; time: number; active: boolean; rawLength: number; length: number };

export function TestPad({ profile, metrics, close }: { profile: Profile; metrics: Metrics; close: () => void }) {
  const canvas = useRef<HTMLCanvasElement>(null);
  const lines = useRef(new Map<number, Line>());
  const [distance, setDistance] = useState([0,0]);
  const [axis,lock]=useState<'Libre'|'Solo X'|'Solo Y'>('Libre');
  const [partition, setPartition] = useState(false);
  const regionBox = region(profile);
  const clear = () => {
    const c = canvas.current;
    lines.current.clear();
    c?.getContext('2d')?.clearRect(0,0,c.width,c.height);
    setDistance([0,0]);
  };
  useEffect(() => {
    const c = canvas.current!;
    function resize() {
      const dpr = Math.min(3, window.devicePixelRatio || 1);
      c.width = c.clientWidth * dpr; c.height = c.clientHeight * dpr;
      c.getContext('2d')?.scale(dpr, dpr);
    }
    resize();
    const ro = new ResizeObserver(resize); ro.observe(c);
    return () => ro.disconnect();
  }, []);
  function begin(e: ReactPointer<HTMLCanvasElement>) {
    const c = e.currentTarget; const box = c.getBoundingClientRect();
    const [x,y] = xy(e.nativeEvent, box);
    if (!lines.current.size) clear();
    const inside = !partition || (x >= box.width*regionBox.x0 && x <= box.width*regionBox.x1 && y >= box.height*regionBox.y0 && y <= box.height*regionBox.y1);
    lines.current.set(e.pointerId, { raw: [x,y], adjusted: [x,y], time: e.timeStamp, last: [0,0], active: inside, rawLength: 0, length: 0 });
    c.setPointerCapture(e.pointerId);
  }
  function move(e: ReactPointer<HTMLCanvasElement>) {
    const line = lines.current.get(e.pointerId);
    if (!line) return;
    const c = e.currentTarget; const b = c.getBoundingClientRect(); const ctx = c.getContext('2d')!;
    ctx.lineCap = 'round';
    for (const event of samples(e.nativeEvent)) {
      const [x,y] = xy(event, b);
      const dx = x-line.raw[0], dy = y-line.raw[1];
      const [tx,ty] = line.active ? transform(profile, dx, dy, event.timeStamp-line.time, b.height, metrics.display || 60, line.last) : [dx,dy];
      const vx=axis==='Solo Y'?0:tx, vy=axis==='Solo X'?0:ty;
      function stroke(a: [number,number], x: number, y: number, color: string, size: number) {
        ctx.strokeStyle = color; ctx.lineWidth = size; ctx.beginPath(); ctx.moveTo(...a); ctx.lineTo(x, y); ctx.stroke();
      }
      const ax = line.adjusted[0]+vx, ay = line.adjusted[1]+vy;
      stroke(line.adjusted, ax, ay, '#ad84ff', 5);
      stroke(line.raw, x, y, '#f7f4ff', 2.5);
      line.adjusted = [ax,ay]; line.raw = [x,y]; line.time = event.timeStamp;
      line.rawLength += Math.hypot(dx,dy); line.length += Math.hypot(vx,vy);
    }
    setDistance([Math.round(line.rawLength), Math.round(line.length)]);
  }
  const up = (e: ReactPointer) => lines.current.delete(e.pointerId);
  return <Dialog title="Prueba de sensibilidad" icon={Fingerprint} onClose={close} className="test-dialog">
    <div className="dialog-body">
      <p>Arrastra desde el centro. Compara el recorrido de tu dedo con la respuesta del perfil, sin salir de ARGENTUM.</p>
      <div className="pad-axis"><Segments label="Eje de prueba" options={['Libre','Solo X','Solo Y'] as const} value={axis} onChange={v=>{clear();lock(v);}}/></div>
      <div className="pad-surface grid-bg">
        {partition && <i className="area-box" style={{ left:regionBox.x0*100+'%', top:regionBox.y0*100+'%', width:(regionBox.x1-regionBox.x0)*100+'%', height:(regionBox.y1-regionBox.y0)*100+'%' }} />}
        {!distance[0] && <Crosshair size={38} />}
        <canvas ref={canvas} aria-label="Área de prueba, arrastra aquí" onPointerDown={begin} onPointerMove={move} onPointerUp={up} onPointerCancel={up} onLostPointerCapture={up} />
      </div>
      <div className="test-stats"><span>Original <b>{distance[0]} px</b></span><span>Ajustado <b>{distance[1]} px</b></span><IconButton icon={Trash2} label="Limpiar prueba" onClick={clear} /></div>
      <Field title="Usar zona de detección" note={partition ? 'Solo se ajustan trazos iniciados en la zona violeta.' : 'Prueba libre en toda el área.'}><Switch label="Usar zona de detección" on={partition} set={v => { clear(); setPartition(v); }} /></Field>
      <div className="note">{profile.enabled ? `X ${profile.mx.toFixed(2)}× · Y ${profile.my.toFixed(2)}× · Elevación ${profile.lift}% · ${profile.curve}` : 'Motor del perfil apagado · 1:1'}</div>
    </div>
  </Dialog>;
}

const steps = [
  { title: 'Estabilidad del toque', icon: Fingerprint, text: 'Mantén un dedo o el ratón quieto sobre el área durante 2 segundos. Mediremos la variación de posición.' },
  { title: 'Frecuencia de entrada', icon: MoveHorizontal, text: 'Traza círculos sin levantar el dedo durante un segundo. El conteo incluye las muestras agrupadas que entrega el navegador.' },
  { title: 'Prueba multitáctil', icon: Hand, text: 'Apoya dos o más dedos al mismo tiempo. Si usas ratón o no tienes pantalla táctil, omite este paso.' },
  { title: 'Ancla en pantalla', icon: Target, text: 'Toca en el diagrama el punto desde el que sueles arrastrar. La posición se guarda dentro de la partición elegida.' },
  { title: 'Calibración lista', icon: Check, text: 'Revisa tus mediciones antes de cambiar el perfil. Los resultados corresponden a esta prueba, no a la frecuencia máxima del hardware.' },
];
type Mark = { x: number; y: number };
export function Calibration({ store, metrics, done }: { store: Store; metrics: Metrics; done: () => void }) {
  const p = store.row.config;
  const [heatmap, map] = useState<number[]>([]);
  const heat=useRef<number[]>([]);
  const [health, showHealth] = useState(false);
  const [step, setStep] = useState(0);
  const [progress, setProgress] = useState(0);
  const [jitter, setJitter] = useState<number | null>(null);
  const [frequency, setFrequency] = useState<number | null>(null);
  const [multi, setMulti] = useState(0);
  const [marks, setMarks] = useState<Mark[]>([]);
  const [note, setNote] = useState('');
  const [anchor, setAnchor] = useState<Partial<Profile>>({});
  const touches = useRef(new Map<number, Mark>());
  const primary = useRef<number | null>(null);
  const start = useRef<Mark>({x:0, y:0});
  const measurement = useRef({ time: 0, samples: 0, squared: 0, length: 0, lastX: 0, lastY: 0, lastTime: 0 });
  const ticker = useRef<ReturnType<typeof setInterval> | undefined>(undefined);
  useEffect(() => () => clearInterval(ticker.current), []);
  const complete = [jitter !== null, frequency !== null, multi >= 2, true, true][step];
  const hz = metrics.display || 0;
  const pick = (jitter ?? 0) > 3 ? 0 : hz >= 132 && (frequency ?? 0) > 95 ? 2 : (jitter ?? 0) < .8 && hz >= 105 ? 3 : 1;
  const next = (idx: number) => {
    clearInterval(ticker.current); primary.current = null; touches.current.clear(); setMarks([]); setProgress(0); setNote(''); setStep(idx);
  };
  const restart = () => { map([]); setFrequency(null); setJitter(null); setMulti(0); setAnchor({}); next(0); };
  function onDown(e: ReactPointer<HTMLDivElement>) {
    e.preventDefault();
    if (complete && step !== 2) return;
    e.currentTarget.setPointerCapture(e.pointerId);
    const [x,y] = xy(e.nativeEvent, e.currentTarget.getBoundingClientRect());
    const t = touches.current;
    t.set(e.pointerId, {x,y}); setMarks([...t.values()]); setNote('');
    if (step === 2) { setMulti(old => Math.max(old, t.size)); return; }
    if (t.size !== 1) return;
    primary.current = e.pointerId; start.current = { x, y };
    measurement.current = { time: e.timeStamp, samples: 0, squared: 0, length: 0, lastX: x, lastY: y, lastTime: e.timeStamp };
    if (step === 0) {
      heat.current=Array(225).fill(0);heat.current[112]=1;
      const t0 = performance.now();
      ticker.current = setInterval(() => {
        const elapsed = performance.now() - t0;
        setProgress(limit(elapsed / 2000));
        if (elapsed >= 2000) {
          clearInterval(ticker.current); const d = measurement.current;
          map([...heat.current]);setJitter(Math.sqrt(d.squared/Math.max(1,d.samples))); primary.current = null;
        }
      }, 40);
    }
  }
  function move(e: ReactPointer<HTMLDivElement>) {
    if (!touches.current.has(e.pointerId)) return;
    const b = e.currentTarget.getBoundingClientRect();
    const d = measurement.current;
    for (const pt of samples(e.nativeEvent)) {
      const [x,y] = xy(pt,b);
      touches.current.set(e.pointerId, {x,y});
      if (primary.current === e.pointerId && pt.timeStamp > d.lastTime) {
        if(step===0){
          const px=limit(Math.round(x-start.current.x)+7,0,14);
          const py=limit(Math.round(y-start.current.y)+7,0,14);
          heat.current[py*15+px]++;
        }
        d.samples++; d.squared += (x - start.current.x)**2 + (y - start.current.y)**2;
        d.length += Math.hypot(x-d.lastX, y-d.lastY); d.lastX = x; d.lastY = y; d.lastTime = pt.timeStamp;
      }
    }
    setMarks([...touches.current.values()]);
    if (step === 1 && primary.current === e.pointerId) {
      const dt = d.lastTime - d.time;
      setProgress(Math.min(1, dt / 1000, d.length / 160));
      if (dt >= 1000 && d.length >= 160 && d.samples >= 8) {
        setFrequency(Math.round(d.samples * 1000 / dt)); primary.current = null;
      }
    }
  }
  function up(e: ReactPointer) {
    touches.current.delete(e.pointerId); setMarks([...touches.current.values()]);
    if (primary.current !== e.pointerId) return;
    clearInterval(ticker.current); primary.current = null;
    setNote(step === 0 ? 'Soltaste antes de tiempo. Vuelve a mantener el toque.' : 'Continúa moviendo el dedo al menos un segundo antes de soltar.'); setProgress(0);
  }
  const Meta = steps[step].icon;
  const effective = { ...p, ...anchor };
  return <div className="subpage">
    <div className="section-title"><div><div className="kicker">{store.row.game.name}</div><h1>Calibración guiada</h1></div><button className="button secondary" onClick={restart}><RotateCcw />Reiniciar</button></div>
    <div className="dashboard calibration-grid">
      <section className="card guide">
        <div className="progress-row">{steps.map((s,i) => <span className={i <= step ? 'filled' : ''} key={s.title} />)}</div>
        <p className="kicker">Paso {step+1} de {steps.length}</p>
        <h2>{steps[step].title}</h2><p className="copy">{steps[step].text}</p>
        {step < 3 && <div className="pad-surface grid-bg calib-pad" onPointerDown={onDown} onPointerMove={move} onPointerUp={up} onPointerCancel={up} aria-label="Área de calibración">
          <div className="calib-center">
            <div className="test-ring" style={{ background: `conic-gradient(var(--violet) ${(complete?1:progress)*360}deg,#38334a 0)` }}><div>{complete ? <Check /> : <Meta />}</div></div>
            <strong>{complete ? (step === 2 ? `${multi} toques simultáneos` : 'Medición completada') : [progress ? `${(2-progress*2).toFixed(1)} s` : 'Mantén pulsado', 'Desliza en círculos', 'Usa dos dedos'][step]}</strong>
          </div>
          {marks.map((m, i) => <i className="touch-mark" key={i} style={{left:m.x,top:m.y}} />)}
        </div>}
        {step === 3 && <div className="calib-anchor">
          <ZonePreview p={{ ...effective, focus: true }} set={value => setAnchor(old => ({ ...old, ...value, focus: true }))} />
          <Field title={p.locked ? 'Zona bloqueada' : anchor.focus ? 'Ancla establecida' : 'Ancla opcional'} note={effective.zone}><button className="text-button" disabled={p.locked} onClick={() => setAnchor({ zone: zones[0] })}>Toda la pantalla</button></Field>
        </div>}
        {step === 4 && <div className="recommendation"><Sparkles /><div><span className="kicker">Perfil sugerido</span><h3>{presetLabels[pick][0]}</h3><p className="copy">{presetLabels[pick][1]}. {pick === 0 ? 'Tu pulsación se desplazó más de 3 px; conviene suavizar el trazo.' : pick === 2 ? 'El refresco alto y la lectura rápida admiten una curva más ágil.' : pick === 3 ? 'La baja variación favorece una curva de precisión.' : 'Una opción moderada para tu pantalla.'} Se usará el filtro adaptativo {hz ? `a ${suggestedRate(hz)} Hz` : ''}.</p></div></div>}
        {note && <p className="warning">{note}</p>}
        <div className="action-row end">
          {step > 0 && <button className="button secondary" onClick={() => next(step-1)}><ArrowLeft />Atrás</button>}
          {step === 2 && !complete && <button className="text-button" onClick={() => next(3)}>Omitir</button>}
          {step < 4 ? <button className="button primary" disabled={!complete} onClick={() => next(step+1)}>{step === 3 ? 'Ver resultado' : 'Continuar'}<ChevronRight /></button>
          : p.locked ? <p className="warning">Desbloquea las coordenadas en Game Space para aplicar.</p> : <button className="button primary" onClick={() => { store.edit({ ...applyPreset(p, pick), ...anchor, adaptive: true, rate: suggestedRate(hz) }); done(); }}>Usar perfil<ArrowRight /></button>}
        </div>
      </section>
      <section className="card diagnostics"><Heading icon={Activity}>Diagnóstico</Heading>
        <Field title={<><Monitor />Pantalla</>} note={metrics.mode ? 'Frecuencia informada por Android' : 'Estimación por cuadros del navegador'}><strong>{hz ? `${hz} Hz` : '—'}</strong></Field>
        <Field title={<><CircleDot />Jitter</>} note="Desplazamiento RMS observado"><strong>{jitter === null ? '—' : jitter.toFixed(2)+' px'}</strong></Field>
        {!!heatmap.length && <div className="pulse-map"><svg viewBox="0 0 90 90" role="img" aria-label="Mapa de calor del pulso"><path d="M45 0V90M0 45H90" stroke="#403859" strokeDasharray="2 2"/>{heatmap.map((v,i)=>v>0?<rect key={i} x={(i%15)*6} y={Math.floor(i/15)*6} width="6" height="6" fill="var(--purple)" opacity={.3+.7*Math.sqrt(v/Math.max(...heatmap))} rx="1"/>:null)}</svg><div><b>Mapa de pulso</b><small>Desplazamiento desde el contacto inicial. Un cuadro por píxel; extremos agrupados.</small></div></div>}
        <Field title={<><Scan />Entrada</>} note="Muestras de movimiento por segundo"><strong>{frequency === null ? '—' : `~${frequency} Hz`}</strong></Field>
        <Field title={<><Hand />Multitáctil</>} note="Máximo de contactos observados"><strong>{multi || '—'}</strong></Field>
        <button className="list-action" disabled={marks.length>0} onClick={()=>showHealth(true)}><Scan/>Mapa de contacto y cortes<ChevronRight/></button>
        <p className="note">Cada medición usa eventos de este dispositivo. El navegador puede agruparlos o limitar su frecuencia. No se guardan las trayectorias.</p>
      </section>
    </div>
    {health && <TouchHealth close={()=>showHealth(false)}/>}
  </div>;
}
