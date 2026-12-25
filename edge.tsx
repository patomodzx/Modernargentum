import { useEffect, useRef, useState, type PointerEvent as ReactPointer } from 'react';
import { Activity, ArrowLeftRight, BatteryCharging, ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight, CircleGauge, Crosshair, Fingerprint, Gamepad2, Gauge, Keyboard, Layers3, Maximize, Minimize, Monitor, Moon, PanelLeft, PanelRight, Puzzle, RotateCcw, ScanLine, Settings2, ShieldCheck, SlidersHorizontal, SquareTerminal, Timer, Volume2, Wifi, X, Zap } from 'lucide-react';
import { presetNames } from '../lib/performance';
import { limit } from '../lib/profile';
import { Dialog, Field, IconButton, Slider, Switch } from './controls';
import { FrameControls, Modes, PowerFlags, type BaseProps } from './performance';
import { isAndroid, native, recall, remember, routeTest, type Metrics, type NetworkReport } from './platform';
import type { Appearance } from './appearance';

export type Dock = {side:'left'|'right';y:number;swipe:boolean};
const original:Dock={side:'right',y:36,swipe:true};
export function useEdge(metrics:Metrics,notify:(text:string)=>void) {
  const [dock,set]=useState<Dock>(original);
  const user=useRef(false);
  const sync=useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  useEffect(()=>{
    if(user.current)return;
    const id=setTimeout(()=>{
      if(user.current)return;
      let v:Partial<Dock>={};
      if (isAndroid())v={side:metrics.side,y:metrics.edgeY,swipe:metrics.swipe};
      else try{v=JSON.parse(recall('edge14')||'{}') || {};}catch{return;}
      set({side:v.side==='left'?'left':'right',y:typeof v.y==='number'?limit(v.y,5,95):36,swipe:v.swipe!==false});
    },0);
    return ()=>clearTimeout(id);
  },[metrics.side,metrics.edgeY,metrics.swipe]);
  const update=(v:Partial<Dock>)=>{
    user.current=true;
    const next={...dock,...v};set(next);
    if(isAndroid()) {
      clearTimeout(sync.current);sync.current=setTimeout(()=>void native('position',next).catch(()=>notify('No se guardó la posición.')),220);
    } else remember('edge14',JSON.stringify(next));
  };
  return {dock,update};
}
export type SideProps=ReturnType<typeof useEdge>;
export function EdgeTab({side,open}:{side:SideProps;open:()=>void}) {
  const {dock,update}=side;
  const pos=useRef<{x:number;y:number;start:number;dragged:boolean;opened:boolean;pointer:number}|null>(null);
  const prevent=useRef(false);
  function move(e:ReactPointer<HTMLButtonElement>) {
    const p=pos.current;
    if(!p||e.pointerId!==p.pointer||p.opened)return;
    const dx=(e.clientX-p.x)*(dock.side==='right'?-1:1),dy=e.clientY-p.y;
    if(!p.dragged&&dx>19&&dx>Math.abs(dy)){p.opened=true;prevent.current=true;open();return;}
    if(Math.abs(dy)>6){p.dragged=true;prevent.current=true;update({y:limit(Math.round(p.start+100*dy/Math.max(innerHeight-90,1)),5,95)});}
  }
  return <button className={'edge-tab edge-'+dock.side} style={{top:`clamp(86px,${dock.y}dvh,calc(100dvh - 169px))`}}
    aria-label="Abrir panel de borde" title="Abrir panel gamer · Arrastra para cambiar la altura"
    onPointerDown={e=>{prevent.current=false;pos.current={x:e.clientX,y:e.clientY,start:dock.y,dragged:false,opened:false,pointer:e.pointerId};e.currentTarget.setPointerCapture(e.pointerId);}}
    onPointerMove={move} onPointerUp={e=>{pos.current=null;if(e.pointerType==='touch'&&dock.swipe)prevent.current=true;}}
    onPointerCancel={()=>{pos.current=null;prevent.current=true;}} onClick={e=>{if(!prevent.current||e.detail===0)open();prevent.current=false;}}>
    <span/>{dock.side==='right'?<ChevronsLeft size={16}/>:<ChevronsRight size={16}/>}<span/>
  </button>;
}
export function EdgeSettings({side,metrics,reload}:{side:SideProps;metrics:Metrics;reload:()=>void}) {
  const {dock,update}=side;
  const [issue,error]=useState('');
  async function toggle(on:boolean){
    try {error('');if(on && !metrics.popup) await native('permission',{kind:'overlay'});else await native('overlay',{on});setTimeout(reload,400);}
    catch(e){error(e instanceof Error?e.message:'No se pudo cambiar la superposición.');}
  }
  return <div className="edge-settings">
    {isAndroid() && <Field title="Panel en otras apps" note={!metrics.popup?'Requiere permiso de superposición.':'Abre TURBO CORE desde el borde.'}><Switch label="Panel en otras apps" on={!!metrics.edgeRunning} set={v=>void toggle(v)}/></Field>}
    <Field title="Lado del panel"><div className="segments edge-sides">
      <button aria-label="Borde izquierdo" aria-pressed={dock.side==='left'} onClick={()=>update({side:'left'})}><PanelLeft size={16}/> Izq.</button>
      <button aria-label="Borde derecho" aria-pressed={dock.side==='right'} onClick={()=>update({side:'right'})}><PanelRight size={16}/> Der.</button>
    </div></Field>
    <Slider plain min={5} max={95} value={dock.y} label="Altura de la pestaña" onChange={y=>update({y})}/>
    <Field title="Solo deslizar al tocar" note="Evita aperturas accidentales en pantalla táctil."><Switch label="Solo deslizar al tocar" on={dock.swipe} set={swipe=>update({swipe})}/></Field>
    {issue && <p className="warning">{issue}</p>}
  </div>;
}
const shortcuts=[
  ['panel','Táctil',Fingerprint],['keymap','Keymap',Keyboard],['calibration','Calibrar',ScanLine],['mira','Mira',Crosshair],
  ['plugins','Plugins',Puzzle],['profiles','Perfiles',Layers3],['diagnostics','FPS y red',Activity],['console','Consola',SquareTerminal],
] as const;
export function GameDrawer({store,metrics,go,side,close,reload,appearance}:BaseProps & {side:SideProps;close:()=>void;appearance:Appearance}) {
  const [page,pick]=useState(isAndroid()?3:0);
  const screen=useRef<HTMLDivElement>(null);
  const [full,fullscreen]=useState(false);
  const [status,setStatus]=useState('');
  const [net,setNet]=useState<NetworkReport>();
  const [busy,check]=useState(false);
  const {dock,update}=side;
  const {prefs}=appearance;
  const config=store.row.config;const plan=config.performance;
  const read=metrics.gameReading;
  const android=isAndroid();
  useEffect(()=>{
    const target=screen.current?.closest('.dialog-inner')?.querySelector<HTMLElement>('.dialog-head');
    if (!target)return;
    let x=0,y=0,pointer=-1;
    const begin=(e:PointerEvent)=>{
      if((e.target as HTMLElement).closest('button'))return;
      x=e.clientX;y=e.clientY;pointer=e.pointerId;target.setPointerCapture(pointer);
    };
    const finish=(e:PointerEvent)=>{
      if(pointer!==e.pointerId)return;
      pointer=-1;
      const dx=(dock.side==='right'?1:-1)*(e.clientX-x);
      if(dx>50 && dx>Math.abs(e.clientY-y))close();
    };
    target.addEventListener('pointerdown',begin);target.addEventListener('pointerup',finish);
    return ()=>{target.removeEventListener('pointerdown',begin);target.removeEventListener('pointerup',finish);};
  },[dock.side,close]);
  const swap=()=>update({side:dock.side==='right'?'left':'right'});
  useEffect(()=>{
    const onFull=()=>fullscreen(!!document.fullscreenElement);
    document.addEventListener('fullscreenchange',onFull);
    return ()=>document.removeEventListener('fullscreenchange',onFull);
  },[]);
  const list=android?shortcuts.filter(([id])=>id!=='mira'):shortcuts;
  const values=android?[[read?.current||'—','FPS juego'],[metrics.display ||'—','Hz'],[metrics.temp?`${metrics.temp.toFixed(0)}°`:'—','Batería'],[metrics.ram==null?'—':metrics.ram+'%','RAM']]:[[metrics.render||'—','FPS UI'],[metrics.display||'—','Hz est.'],[metrics.ping??'—','Ping ms'],[metrics.render?(1000/metrics.render).toFixed(1):'—','ms/cuadro']];
  async function probe(){
    check(true);setStatus('');
    try{if(android){const result=await native<{message:string}>('health',{reconnect:true});setStatus(result.message);reload();}
      else setNet(await routeTest());
    }catch {setStatus('Sin respuesta. Revisa la conexión.');}finally{check(false);}
  }
  async function expand(){try{if(document.fullscreenElement)await document.exitFullscreen();else await document.documentElement.requestFullscreen();}catch{setStatus('El navegador no permite pantalla completa.');}}
  return <Dialog className={'edge-drawer on-'+dock.side} title="Game Space" icon={Zap} onClose={close}>
    <div className="edge-tools"><IconButton label="Cambiar de borde" icon={ArrowLeftRight} onClick={swap}/><IconButton label="Ajustes del borde" icon={Settings2} active={page===3} onClick={()=>pick(page===3?0:3)}/></div>
    <div className="drawer-content" ref={screen}>
      <button className="drawer-game" onClick={()=>go('choose')}><Gamepad2 size={16}/><span>{store.row.game.name}</span><ChevronRight size={15}/></button>
      <div className="metrics game-stats">{values.map(([v,title])=><div key={title}><strong>{v}</strong><small>{title}</small></div>)}</div>
      <div className="drawer-nav">{['Atajos','Rendimiento','Diagnóstico'].map((title,i)=><button key={i} aria-pressed={page===i} onClick={()=>{pick(i);setStatus('');}}>{title}</button>)}</div>
      {page===0 && <>
        <div className="edge-tiles">{list.map(([id,name,Icon])=><button key={id} onClick={()=>go(id)}><Icon size={21}/>{name}</button>)}</div>
        <div className="drawer-divider"/>
        <div className="drawer-title">Ajustes rápidos<button onClick={()=>go('panel')}>Ver todos<ChevronRight size={14}/></button></div>
        <div className="edge-sliders">{(['mx','my'] as const).map((k,i)=><Slider plain label={'Eje '+(i?'Y':'X')} key={k} value={config[k]} min={.5} max={8} step={.05} suffix="×" disabled={config.locked||!config.enabled} onChange={n=>store.edit(config.linked?{mx:n,my:n}:{[k]:n})}/>)}</div>
        {!android && <>
          <Field title={<><Moon/>Sin distracciones</>} note="Pausa los fondos y reduce animaciones."><Switch label="Sin distracciones" on={prefs.calm || appearance.reduced} disabled={appearance.reduced} set={v=>appearance.update({calm:v,enhanced:false})}/></Field>
          {document.fullscreenEnabled && <button className="list-action" onClick={()=>void expand()}>{full?<Minimize/>:<Maximize/>}{full?'Salir de pantalla completa':'Pantalla completa'}<ChevronRight/></button>}
        </>}
        <button className="button primary full" onClick={()=>pick(1)}><Gauge size={18}/>{presetNames[plan.preset]}<ChevronRight/></button>
      </>}
      {page===1 && <>
        <Modes mini store={store}/><FrameControls store={store} metrics={metrics} compact/>
        <PowerFlags items={['quiet','meter']} store={store}/>
        <Field title="Protección térmica" note={metrics.cooldown?`Enfriando ${metrics.cooldown} s`:'Pausa táctil en Android'}><Switch label="Protección térmica" on={config.thermal} set={thermal=>store.edit({thermal})}/></Field>
        <button className="button primary full" onClick={()=>go('performance')}><SlidersHorizontal/>Configurar rendimiento</button>
      </>}
      {page===2 && <>
        <div className="drawer-title">{android?'Estado del motor':'Red y fluidez'}</div>
        <p className="note">{android?metrics.health || 'Sin prueba': 'Las lecturas corresponden a esta interfaz. La APK mide cuadros del juego cuando Android lo permite.'}</p>
        {net && <div className="review-list"><div><span>Promedio</span><b>{net.mean??'—'} ms</b></div><div><span>Jitter</span><b>{net.jitter??'—'} ms</b></div><div><span>Fallos</span><b>{net.failed} / {net.total}</b></div></div>}
        <button className="list-action" disabled={busy} onClick={()=>void probe()}><Wifi/>{busy?'Midiendo…':android?'Probar / reconectar':'Probar conexión'}<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('diagnostics')}><Timer/>FPS y tiempos de cuadro<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('console')}><SquareTerminal/>Consola segura<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('plugins')}><Puzzle/>Plugins del perfil<ChevronRight/></button>
      </>}
      {page===3 && <><div className="drawer-title">Pestaña lateral</div><EdgeSettings side={side} metrics={metrics} reload={reload}/><button className="button secondary full" onClick={()=>pick(0)}>Volver a los atajos</button></>}
      {status && <p className="note" role="status">{status}</p>}
      <div className="edge-foot"><ShieldCheck size={14}/>{store.state.phase==='pending'?'Guardando…':store.state.phase==='failed'?'No se guardó':android?metrics.sessionStatus||'En el dispositivo':'Solo perfil · los ajustes de juego requieren Android'}</div>
    </div>
  </Dialog>;
}
