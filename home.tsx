import { useEffect, useId, useState } from 'react';
import { Activity, ArrowDown, ArrowUp, ArrowUpRight, Box, Check, ChevronRight, CircleGauge, Cpu, Crosshair, Fingerprint, Gauge, Keyboard, Layers3, MemoryStick, Monitor, MonitorSmartphone, PencilLine, Puzzle, ScanLine, Settings2, Timer, Touchpad, Wifi, Zap } from 'lucide-react';
import { Dialog, Field, Heading, IconButton } from './controls';
import { recall, remember, type Metrics } from './platform';
import { useLive, type Hardware } from './telemetry';
import type { Appearance } from './appearance';

export type Go = (where:string)=>void;
const tools = [
  {id:'panel',name:'Sensibilidad',description:'Ejes X e Y',icon:Fingerprint,tint:'lilac'},
  {id:'calibration',name:'Calibración',description:'Asistente guiado',icon:ScanLine,tint:'green'},
  {id:'keymap',name:'Keymap',description:'Mapeo de teclas',icon:Keyboard,tint:'blue'},
  {id:'mira',name:'Mira',description:'Estilo y posición',icon:Crosshair,tint:'peach'},
  {id:'test',name:'Prueba táctil',description:'Compara recorridos',icon:Touchpad,tint:'green'},
  {id:'profiles',name:'Perfiles',description:'Ajustes por juego',icon:Layers3,tint:'lilac'},
  {id:'pantalla',name:'Pantalla',description:'Color y fluidez',icon:Monitor,tint:'blue'},
  {id:'hud',name:'HUD',description:'Panel rápido',icon:Gauge,tint:'peach'},
  {id:'performance',name:'Rendimiento',description:'Perfiles de energía',icon:Gauge,tint:'lilac'},
  {id:'plugins',name:'Plugins',description:'Gestionar módulos',icon:Puzzle,tint:'peach'},
  {id:'bench',name:'FPS y red',description:'Comparar mediciones',icon:Activity,tint:'green'},
];
const defaults = ['panel','calibration','keymap','plugins'];
function Shortcuts({go}:{go:Go}) {
  const [items,set]=useState(defaults);
  const [draft,edit]=useState<string[]|null>(null);
  useEffect(()=>{
    try {
      const saved:unknown=JSON.parse(recall('tools13') || '[]');
      if (Array.isArray(saved) && saved.length===4 && new Set(saved).size===4 && saved.every(n=>tools.some(t=>t.id===n))) {
        const t=setTimeout(()=>set(saved),0);return ()=>clearTimeout(t);
      }
    } catch { /* Defaults are functional offline. */ }
  },[]);
  const reorder=(i:number,to:number)=>{
    if (!draft) return;
    const next=[...draft]; [next[i],next[to]]=[next[to],next[i]];edit(next);
  };
  return <section className="shortcuts">
    <div className="shortcuts-head"><h2>Accesos rápidos</h2><button className="text-button" onClick={()=>edit(items)}><PencilLine size={15} />Personalizar</button></div>
    <div className="tools-grid">{items.map(key=>{
      const {icon:Icon,name,description,tint}=tools.find(t=>t.id===key)!;
      return <button key={key} className={'jump '+tint} onClick={()=>go(key)}>
        <span className="tool-symbol"><Icon size={25} /></span><span><strong>{name}</strong><small>{description}</small></span><ChevronRight className="tool-go" size={17} />
      </button>;
    })}</div>
    {draft && <Dialog title="Accesos rápidos" icon={Settings2} onClose={()=>edit(null)}>
      <div className="dialog-body edit-jumps">
        <p className="note">Elige cuatro accesos. Desmarca uno para cambiarlo o usa las flechas para ordenarlos.</p>
        {[...draft,...tools.filter(t=>!draft.includes(t.id)).map(t=>t.id)].map((key,i)=>{
          const {icon:Icon,name}=tools.find(t=>t.id===key)!;const chosen=draft.includes(key);
          return <div key={key} className="edit-jump">
            <button aria-pressed={chosen} disabled={!chosen && draft.length===4} onClick={()=>edit(chosen?draft.filter(id=>id!==key):[...draft,key])}>
              <span className={'radio-mark'+(chosen?' on':'')}>{chosen && <Check size={13}/>}</span><Icon size={18}/>{name}
            </button>
            {chosen && <><IconButton icon={ArrowUp} label={'Subir '+name} disabled={!i} onClick={()=>reorder(i,i-1)}/><IconButton icon={ArrowDown} label={'Bajar '+name} disabled={i===draft.length-1} onClick={()=>reorder(i,i+1)}/></>}
          </div>;
        })}
        <div className="action-row end"><button className="text-button" onClick={()=>edit(defaults)}>Restaurar</button><button className="button primary" disabled={draft.length!==4} onClick={()=>{set(draft);remember('tools13',JSON.stringify(draft));edit(null);}}>Guardar ({draft.length}/4)</button></div>
      </div>
    </Dialog>}
  </section>;
}

function Ring({hz}:{hz?:number}) {
  const size = 56;
  const angle = 268;
  const ticks = Math.round(size*Math.min(1,(hz || 0)/Math.max(144,hz || 0)));
  return <div className="hz-gauge" aria-label={hz ? `${hz} Hz estimados` : 'Midiendo frecuencia'}>
    <svg viewBox="0 0 160 160" aria-hidden="true">
      <circle cx="80" cy="80" r="54" stroke="currentColor" opacity=".15" fill="none" strokeWidth="1"/>
      {Array.from({length:size},(_,i)=> <path key={i} className={i<ticks?'tick-on':'tick-off'} d="M80 5.5V17.5" transform={`rotate(${(-angle/2+angle*i/(size-1)).toFixed(3)} 80 80)`} strokeLinecap="round" strokeWidth="3.4"/>)}
    </svg>
    <span className="gauge-value"><b>{hz || '—'}</b><small>Hz</small></span>
    <span className="gauge-title">Pantalla</span>
  </div>;
}

function Trace({samples}:{samples:number[]}) {
  const id='trace'+useId().replace(/:/g,'');
  const points=samples.map((v,i)=>{
    // Blend adjacent measured intervals. The ordinate scales to the observed range.
    const area = samples.slice(Math.max(i-1,0),i+2);
    return area.reduce((a,b)=>a+b,0)/area.length;
  });
  if(points.length<2) return <span className="trace-start"/>;
  const ordered = [...points].sort((a,b)=>a-b);
  const floor=ordered[Math.floor(points.length*.06)];
  const ceil=ordered[Math.min(points.length-1, Math.floor(points.length*.94))];
  const spread=Math.max(ceil-floor,.01);
  const xy=points.map((n,i)=>[+(i/(points.length-1)*174).toFixed(2),+(ceil===floor?20:32-25*Math.min(1.1,Math.max(-.14,(n-floor)/spread))).toFixed(2)]);
  let path=`M0 ${xy[0][1]}`;
  for (let i=1;i<xy.length;i++) {
    const [x,y]=xy[i]; const [x0,y0]=xy[i-1];const mid=(x+x0)/2;
    path+=` C${mid} ${y0} ${mid} ${y} ${x} ${y}`;
  }
  return <svg className="trace" viewBox="0 0 180 44" preserveAspectRatio="none" aria-hidden="true">
    <defs><linearGradient id={id} x1="0" x2="0" y1="0" y2="1"><stop offset="0" stopColor="currentColor" stopOpacity=".38"/><stop offset="1" stopColor="currentColor" stopOpacity="0"/></linearGradient></defs>
    <path d={path+'L174 44H0Z'} fill={`url(#${id})`} />
    <path d={path} stroke="currentColor" strokeWidth="1.8" vectorEffect="non-scaling-stroke" fill="none" strokeLinecap="round" strokeLinejoin="round"/>
    <circle cx="174" cy={xy[xy.length-1][1]} r="2.7" fill="currentColor" />
  </svg>;
}
function MonitorCard({appearance,go}:{appearance:Appearance;go:Go}) {
  const {prefs}=appearance;
  const data=useLive(prefs.monitor,prefs.network);
  const items=[
    {name:'Fluidez',detail:'Interfaz',value:data.frames,unit:'FPS',samples:data.cadence, icon:CircleGauge,tint:'lilac'},
    {name:'Latencia',detail:'Al servidor',value:data.latency,unit:'ms',samples:data.ping, icon:Wifi,tint:'green'},
    {name:'Tiempo de cuadro',detail:'Promedio',value:data.frameTime,unit:'ms',samples:data.times,icon:Timer,tint:'peach'},
  ];
  return <section className="card live-card">
    <Heading icon={Activity} action={<button className={'live-flag'+(prefs.monitor?'':' paused')} title={prefs.monitor?'Pausar mediciones':'Reanudar mediciones'} onClick={()=>appearance.update({monitor:!prefs.monitor})}><i/>{prefs.monitor?'Activo':'En pausa'}</button>}>Monitor en vivo</Heading>
    <div className="live-rows">{items.map(({name,detail,value,unit,samples,icon:Icon,tint},i)=>
      <button className={'live-row '+tint} key={name} title={detail + ' · Ver detalles'} onClick={()=>go('live')}>
        <span className="stat-icon"><Icon size={21}/></span>
        <span className="live-label">{name}</span>
        <Trace samples={samples}/><span className="live-value"><strong>{i===1 && !prefs.network?'—':value ?? '—'}</strong> <small>{unit}</small></span>
      </button>)}
    </div>
  </section>;
}
export function Home({hardware,metrics,appearance,go}:{hardware:Hardware|null;metrics:Metrics;appearance:Appearance;go:Go}) {
  const d=hardware;
  const facts=[
    [Cpu,'Procesador',d?.cores ? `${d.cores} ${d.cores===1?'núcleo':'núcleos'}` : '—'],
    [MemoryStick,'Memoria',d?.ram?`~${d.ram} GB`:'N/D'],
    [Monitor,'Resolución',d?.size || '—'],
    [Box,'Sistema',d?.os || '—'],
  ] as const;
  return <div className="home">
    <div className="home-grid">
      <section className="card device-card">
        <Heading icon={MonitorSmartphone} action={<button className="text-button" onClick={()=>go('device')}>Ficha técnica<ArrowUpRight size={16}/></button>}>Mi dispositivo</Heading>
        <div className="device-content">
          <Ring hz={metrics.display}/>
          <div className="device-matrix">{facts.map(([Icon,label,value])=><div key={label}><span><Icon size={15}/>{label}</span><strong>{value}</strong></div>)}</div>
        </div>
        <button className="button primary full optimize" onClick={()=>go('performance')}><Zap size={18} fill="currentColor"/>Optimizar ahora</button>
      </section>
      <MonitorCard appearance={appearance} go={go}/>
    </div>
    <Shortcuts go={go}/>
  </div>;
}
export function DeviceFacts({hardware:h,metrics:m}:{hardware:Hardware|null;metrics:Metrics}) {
  const facts=[['Sistema operativo',h?.os],['Navegador',h?.browser],['Núcleos lógicos',h?.cores],['Memoria aproximada',h?.ram?`${h.ram} GB`:null],['Resolución estimada',h?.size],['Escala de píxel',h?.density?`${h.density}×`:null],['Refresco de la vista',m.display?`≈ ${m.display} Hz`:null],['Contactos admitidos',h?.points?`${h.points}`:'Sin datos']];
  return <div className="hardware-facts">{facts.map(([k,v])=><Field key={k} title={k}><strong>{v??'Sin datos'}</strong></Field>)}<p className="note">El navegador puede limitar los datos de memoria y pantalla. El refresco es una estimación a partir de los cuadros de esta vista, no la tasa del digitalizador.</p></div>;
}
export function LiveDetails({appearance,close,go}:{appearance:Appearance;close:()=>void;go:Go}) {
  return <Dialog title="Monitor en vivo" icon={Activity} onClose={close}><div className="dialog-body info-stack">
    <h3>Fluidez de la interfaz</h3><p>Cuadros por segundo que recibe esta página. No es una medida de los FPS de otro juego.</p>
    <h3>Latencia al servidor</h3><p>Tiempo de ida y vuelta a ARGENTUM. No mide la conexión al servidor de un juego. {appearance.prefs.network?'':'El sondeo está desactivado en Sistema.'}</p>
    <h3>Tiempo de cuadro</h3><p>Promedio del intervalo entre cuadros. Cada gráfica se ajusta al rango de sus muestras recientes. Un trazo estable significa poca variación.</p>
    <button className="button primary full" onClick={()=>go('bench')}><Activity/>Prueba de fluidez</button>
  </div></Dialog>;
}
export function TestPerformance({close,appearance,notice,go}:{close:()=>void;appearance:Appearance;notice:(s:string)=>void;go:Go}) {
  const enhanced=appearance.prefs.enhanced;
  function adjust() {
    if(enhanced) {
      let before:Record<string,unknown>={};
      try{before=JSON.parse(recall('beforeOptimize') || '{}');}catch{ /* defaults */ }
      appearance.update({enhanced:false,calm:before.calm===true,network:before.network!==false});
      notice('Preferencias anteriores restauradas');
    } else {
      const {calm,network}=appearance.prefs;
      remember('beforeOptimize',JSON.stringify({calm,network}));
      appearance.update({calm:true,network:false,enhanced:true});
      notice('Se pausaron los videos y el sondeo de red');
    }
    close();
  }
  return <Dialog title="Modo ligero" icon={Zap} onClose={close}><div className="dialog-body form-stack">
    <p>{enhanced?'El modo ligero está activo.':'Pausa los videos, reduce las animaciones y detiene las pruebas de red en reposo para ahorrar recursos en esta página.'}</p>
    <p className="note">Para ajustar la sesión del teléfono usa el centro de rendimiento en Android.</p>
    <button className="button secondary" onClick={()=>go('diagnostics')}><Activity/>Medir fluidez</button>
    <button className="button primary" onClick={adjust}><Zap/>{enhanced?'Restaurar preferencias':'Activar modo ligero'}</button>
  </div></Dialog>;
}
