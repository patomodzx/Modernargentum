import { useEffect, useState } from 'react';
import { Activity, ArrowLeft, BookOpen, ChevronRight, Copy, Search, ShieldCheck, Trash2 } from 'lucide-react';
import { graphicsFields, changes, presetNames, type Pace } from '../lib/performance';
import { Dialog } from './controls';
import type { Go } from './home';
import type { Store } from './use-profiles';
import { isAndroid, native, recall, remember } from './platform';

export function ResultBook({store,close,go,cleared}:{store:Store;close:()=>void;go:Go;cleared:()=>void}) {
  const [rows,show]=useState<Pace[]>([]);
  const [query,search]=useState('');const [ram,memory]=useState('');const [hz,rate]=useState('');
  const [chosen,select]=useState<Pace|null>(null);
  const [clear,confirm]=useState(false);const [error,fail]=useState('');
  useEffect(()=>{
    const run=async()=>{
      try{
        const data:Pace[]=isAndroid()?await native('measurements'):JSON.parse(recall('archive14')||'[]');
        show(data.filter(r=>r && typeof r.device==='string' && typeof r.title==='string' && Number.isFinite(r.fps)&&Number.isFinite(r.date)).reverse().slice(0,32));
      }catch{fail('No se pudo leer el historial.');}
    };void run();
  },[]);
  const filtered=rows.filter(r=>(!hz||String(r.hz)===hz)&&(!ram||String(r.ram)===ram)&&[r.title,r.device,r.chip].join(' ').toLowerCase().includes(query.trim().toLowerCase()));
  const values=(key:'hz'|'ram')=>Array.from(new Set(rows.map(r=>r[key]).filter(Boolean))).sort((a,b)=>(a||0)-(b||0));
  const graphics=chosen && graphicsFields.safeParse(chosen.graphics).data;
  async function remove(){
    try{
      if(isAndroid()){if(!await native('clearMeasurements'))throw Error();}
      else {for(const r of rows) remember('frame14.'+r.pkg,'[]'); remember('archive14','[]');}
      cleared();close();
    }catch{fail('No se pudo borrar el historial.');}
  }
  return <Dialog title="Banco de pruebas" onClose={close} icon={BookOpen} className="book-dialog">
    <div className="dialog-body form-stack">
      {clear?<><p>Se eliminarán los resultados de todos los perfiles en este dispositivo, no su configuración.</p><div className="action-row end"><button className="button secondary" onClick={()=>confirm(false)}>Cancelar</button><button className="button primary" onClick={()=>void remove()}>Eliminar resultados</button></div></>:chosen?<>
        <button className="text-button" onClick={()=>select(null)}><ArrowLeft size={16}/>Volver a mis pruebas</button>
        <div className="module-info"><strong>{chosen.title} · {chosen.fps} FPS</strong><small>{chosen.device} · {chosen.ram||'—'} GB · {chosen.hz||'—'} Hz</small></div>
        <p className="note">{chosen.source} · {chosen.count} intervalos · {chosen.stutters} tirones. {chosen.confirmed?'El sistema confirmó las escrituras del perfil.':'Sin verificación de los ajustes del juego.'}</p>
        {graphics && <><div className="review-list">{changes({mode:graphics.mode,cap:graphics.cap,refresh:graphics.refresh,scale:graphics.scale,animation:graphics.animation}).map(([k,v])=><div key={k}><span>{k}</span><b>{v}</b></div>)}</div>
          <p className="note">Copia los gráficos de «{presetNames[graphics.preset]}» al perfil «{store.row.game.name}». Los plugins activos conservan su prioridad.</p>
          <button className="button primary" onClick={()=>{store.edit({performance:{...store.row.config.performance,...graphics}});close();go('performance');}}><Copy/>Copiar ajustes</button></>}
      </>:<>
        <p className="note">Las últimas 32 mediciones privadas de este dispositivo. Los resultados de la interfaz no certifican el rendimiento de un juego.</p>
        <div className="book-filter"><label className="library-search"><Search size={15}/><input value={query} placeholder="Modelo o juego" onChange={e=>search(e.target.value)} aria-label="Modelo o juego"/></label>
          <select value={ram} onChange={e=>memory(e.target.value)} aria-label="RAM"><option value="">RAM</option>{values('ram').map(n=><option key={n} value={n}>{n} GB</option>)}</select>
          <select value={hz} onChange={e=>rate(e.target.value)} aria-label="Hz"><option value="">Hz</option>{values('hz').map(n=><option key={n} value={n}>{n} Hz</option>)}</select>
        </div>
        <div>{filtered.map((r,i)=><button key={i} className="catalog-item" onClick={()=>select(r)}><span className="module-icon">{r.confirmed?<ShieldCheck size={17}/>:<Activity size={17}/>}</span><span><strong>{r.title} · {r.fps} FPS</strong><small>{r.mode} · {r.device} · {r.hz||'—'} Hz</small><small>{new Date(r.date).toLocaleString('es')} · {r.source}</small></span><ChevronRight size={15}/></button>)}
          {!filtered.length&&<p className="note">{rows.length?'No hay resultados con estos filtros.':'Aún no hay mediciones. Ejecuta una prueba para guardarla aquí.'}</p>}
        </div>
        {!!rows.length && <button className="text-button" onClick={()=>confirm(true)}><Trash2 size={15}/>Borrar historial</button>}
      </>}
      {error&&<p className="warning">{error}</p>}
    </div>
  </Dialog>;
}
