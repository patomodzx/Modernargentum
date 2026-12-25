import { useEffect, useRef, useState, type PointerEvent as Pointer } from 'react';
import { Hand, ScanLine, StopCircle, Waypoints } from 'lucide-react';
import { Dialog, Field, Switch } from './controls';

type Test='idle'|'still'|'burst';
const initial={events:0,interruptions:0,releases:0,wide:0,contacts:0,peak:0};
export function TouchHealth({close}:{close:()=>void}) {
  const [mode,set]=useState<Test>('idle');
  const [guard,reject]=useState(true);
  const [remaining,tick]=useState(0);
  const [counts,display]=useState(initial);
  const [message,note]=useState('');
  const stats=useRef({...initial});
  const layer=useRef<HTMLCanvasElement>(null);
  const contacts=useRef(new Map<number,number>());
  const blocked=useRef(new Set<number>());
  const timeout=useRef<ReturnType<typeof setInterval>|null>(null);
  useEffect(()=>()=>{if(timeout.current)clearInterval(timeout.current);},[]);
  function stop(why:string){
    if(timeout.current)clearInterval(timeout.current);
    display({...stats.current});set('idle');tick(0);note(why);contacts.current.clear();blocked.current.clear();
  }
  function run(next:Test){
    const canvas=layer.current!;
    const dpr=Math.min(devicePixelRatio||1,2);
    canvas.width=canvas.clientWidth*dpr;canvas.height=canvas.clientHeight*dpr;
    canvas.getContext('2d')?.scale(dpr,dpr);
    stats.current={...initial};display(initial);
    set(next);tick(10);note('');
    const start=performance.now();
    timeout.current=setInterval(()=>{
      if(document.hidden){stop('La prueba se interrumpió al cambiar de ventana.');return;}
      const left=10000-(performance.now()-start);
      display({...stats.current});tick(Math.max(0,Math.ceil(left/1000)));
      if(left<=0){
        const s=stats.current;
        stop(next==='still'?s.contacts?`Se registraron ${s.contacts} pulsaciones. Si no tocaste el área, limpia la pantalla y repite.`:'No se registraron pulsaciones.':s.events<15?'Faltan muestras. Dibuja sin levantar el dedo durante la prueba.':`Se observaron ${s.interruptions} pausas y ${s.releases} finales de contacto. También pueden deberse al navegador o a que detuviste el dedo.`);
      }
    },100);
  }
  function point(e:Pointer<HTMLCanvasElement>){
    if(mode==='idle')return;
    const s=stats.current;
    const id=e.pointerId;
    if(e.type==='pointerdown') {
      e.currentTarget.setPointerCapture(id);
      if(e.pointerType==='touch' && Math.max(e.width,e.height)>=42){s.wide++;if(guard){blocked.current.add(id);return;}}
      contacts.current.set(id,e.timeStamp);s.contacts++;
    }
    if(blocked.current.has(id)||!contacts.current.has(id))return;
    const b=e.currentTarget.getBoundingClientRect();
    const context=e.currentTarget.getContext('2d')!;
    const events=e.nativeEvent.getCoalescedEvents?.();
    for(const pt of events?.length ? events : [e.nativeEvent]){
      const dt=pt.timeStamp-(contacts.current.get(id)||pt.timeStamp);
      if(dt>80 && mode==='burst')s.interruptions++;
      s.peak=Math.max(s.peak,Math.round(dt));s.events++;
      contacts.current.set(id,pt.timeStamp);
      const x=pt.clientX-b.left,y=pt.clientY-b.top;
      const radius=mode==='still'?23:13;
      const g=context.createRadialGradient(x,y,0,x,y,radius);
      g.addColorStop(0,mode==='still'?'#ff977ec7':'#9f77ff86');g.addColorStop(1,'#6236f400');
      context.globalCompositeOperation='lighter';context.fillStyle=g;context.fillRect(x-radius,y-radius,radius*2,radius*2);
    }
  }
  function up(e:Pointer){if(contacts.current.delete(e.pointerId))stats.current.releases++;blocked.current.delete(e.pointerId);}
  return <Dialog title="Mapa de contacto" icon={ScanLine} onClose={close} className="test-dialog">
    <div className="dialog-body">
      <p>{mode==='idle'?'Prueba la continuidad dibujando círculos o detecta contactos sin tocar la zona. Cada prueba dura 10 segundos.':mode==='burst'?'Dibuja sin parar ni levantar el dedo.':'No toques el área durante la medición.'}</p>
      <div className="pad-surface grid-bg heat-zone"><canvas aria-label="Zona de mapa de contacto" ref={layer} onPointerDown={point} onPointerMove={point} onPointerUp={up} onPointerCancel={up} onLostPointerCapture={up}/>{!!remaining && <small>{remaining} s</small>}</div>
      <div className="metric-summary">{[['Muestras',counts.events],['Pausas',counts.interruptions],['Pico',`${counts.peak} ms`],['Amplios',counts.wide]].map(([name,value])=><span key={name}>{name}<b>{value}</b></span>)}</div>
      {message && <p className="copy" role="status">{message}</p>}
      <Field title="Rechazo de palma en la prueba" note="Ignora contactos de 42 px o más. Los huecos de más de 80 ms son indicios, no un diagnóstico físico."><Switch on={guard} label="Rechazo de palma" disabled={mode!=='idle'} set={reject}/></Field>
      <div className="session-buttons">{mode==='idle'?<><button className="button primary" onClick={()=>run('burst')}><Waypoints/>Trazo continuo</button><button className="button secondary" onClick={()=>run('still')}><Hand/>Sin tocar</button></>:<button className="button secondary" onClick={()=>stop('Medición cancelada.')}><StopCircle/>Cancelar</button>}</div>
    </div>
  </Dialog>;
}
