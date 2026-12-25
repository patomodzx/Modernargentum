import { useEffect, useState } from 'react';
import { ArrowRight, BatteryCharging, BatteryMedium, Check, ChevronRight, CircleAlert, ClipboardCheck, Cpu, Gauge, Gamepad2, Headphones, Layers3, Monitor, PlugZap, Puzzle, Rocket, RotateCcw, ShieldCheck, SlidersHorizontal, Smartphone, SquareTerminal, Timer, Volume2, Wifi, Zap } from 'lucide-react';
import { activePower, audioNames, changes, descriptions, frameCaps, gameModes, labels, modeNames, performanceDefaults, presetFor, presetNames, profiles, ratesHz, scales, type Effect, type Power, type Preset } from '../lib/performance';
import { general } from '../lib/profile';
import type { Store } from './use-profiles';
import { Dialog, Field, Heading, Select, Slider, Switch } from './controls';
import { WriteLabel } from './profiles';
import { downloadProfile, isAndroid, native, type Metrics, type Review } from './platform';
import type { Go } from './home';

export type BaseProps={store:Store;go:Go;metrics:Metrics;notice:(s:string)=>void;reload:()=>void};
const icons={eco:BatteryMedium,balanced:Gauge,speed:Zap,max:Rocket};
export function Modes({store,mini=false,after}:{store:Store;mini?:boolean;after?:(name:Preset)=>void}) {
  const p=store.row.config.performance;
  return <div className={'mode-set'+(mini?' mini':'')} role="group" aria-label="Modos de rendimiento">
    {profiles.map(key=>{
      const Icon=icons[key];
      return <button key={key} className={'mode-select mode-'+key} aria-label={presetNames[key]} title={descriptions[key]} aria-pressed={key===p.preset}
        onClick={()=>{store.edit({performance:presetFor(p,key)});after?.(key);}}>
        <Icon size={19} /><span>{presetNames[key]}</span>
      </button>;
    })}
  </div>;
}
export function PowerStrip({store,go}:{store:Store;go:Go}) {
  return <section className="power-strip">
    <button className="power-name" onClick={()=>go('performance')} aria-label="Abrir centro de rendimiento"><Gauge size={22}/><span>Modo de juego</span></button>
    <Modes store={store}/>
    <button className="power-edit" aria-label="Configurar rendimiento" title="Configurar rendimiento" onClick={()=>go('performance')}><SlidersHorizontal size={18} /></button>
  </section>;
}
function FormatSelect<T extends string|number>({title,value,list,label,set,disabled=false,disabledValue}:{title:string;value:T;list:readonly T[];label:(v:T)=>string;set:(v:T)=>void;disabled?:boolean;disabledValue?:(v:T)=>boolean}) {
  return <div className="select"><select aria-label={title} disabled={disabled} value={value} onChange={e=>{const found=list.find(v=>String(v)===e.target.value);if(found!==undefined)set(found);}}>{list.map(v=><option key={v} value={v} disabled={disabledValue?.(v)}>{label(v)}</option>)}</select><ChevronRight size={15} style={{transform:'rotate(90deg)'}}/></div>;
}
export function FrameControls({store,metrics,compact=false}:{store:Store;metrics:Metrics;compact?:boolean}) {
  const p=store.row.config.performance;
  const active=activePower(p);
  const patch=(v:Partial<Power>)=>store.edit({performance:{...p,...v}});
  const supported=metrics.availableHz || [];
  const max=Math.max(0,...supported);
  const overridden=(key:keyof Effect)=>p.modules.find(m=>m.enabled&&m.file.settings[key]!==undefined);
  const note=(key:keyof Effect,copy:string)=>{const mod=overridden(key);return mod?`Plugin: ${mod.file.name}`:compact?undefined:copy;};
  const custom=!!(active.cap||active.scale);
  return <div className="frame-controls">
    <Field title="Refresco de pantalla" note={note('refresh',supported.length?'Modos: '+supported.join(' / ')+' Hz':'Se comprueba al usarlo en Android.')}>
      <FormatSelect title="Refresco de pantalla" list={ratesHz} value={active.refresh} disabled={!!overridden('refresh')} disabledValue={v=>v>0&&!!max&&!supported.includes(v)} label={v=>v===-1?'Máximo':v===0?'Automático':v+' Hz'} set={refresh=>patch({refresh})}/>
    </Field>
    <Field title="Límite de FPS" note={note('cap','Un límite solo puede reducir la tasa, no desbloquearla.')}>
      <FormatSelect title="Límite de FPS" value={active.cap} list={frameCaps} disabled={!!overridden('cap')} disabledValue={v=>!!max&&v>max} label={v=>v===-1?'Sin límite añadido':v===0?'Automático':v+' FPS'} set={cap=>patch({cap})}/>
    </Field>
    <Field title="Escala del juego" note={note('scale','Una escala menor reduce la carga de píxeles y la nitidez.')}>
      <FormatSelect title="Escala del juego" list={scales} value={active.scale} disabled={!!overridden('scale')} label={v=>v===0?'Original':v===100?'Nativa':v+' %'} set={scale=>patch({scale})}/>
    </Field>
    {!compact && <Field title="Game Mode" note={custom?'Escala o límite manual requieren el modo personalizado de Android.':note('mode','Solo en títulos y teléfonos compatibles.')}>
      {custom?<button className="text-button" disabled={!!overridden('cap') || !!overridden('scale')} onClick={()=>patch({scale:0,cap:0})}>Volver a automático</button>:<FormatSelect title="Game Mode" list={gameModes} value={active.mode} disabled={!!overridden('mode')} label={v=>modeNames[v]} set={mode=>patch({mode})}/>}
    </Field>}
  </div>;
}
export function PowerFlags({store,items}:{store:Store;items:('power'|'panel'|'quiet'|'meter'|'guard'|'light')[]}) {
  const p=store.row.config.performance;const profile=activePower(p);
  const tips={power:'Retira el ahorro de energía durante la partida.',quiet:'No molestar en modo prioridad y transiciones reducidas.',light:'Reduce el sondeo y las animaciones de ARGENTUM.',meter:'Solo presenta datos de la superficie del juego.',panel:'Muestra TURBO CORE al entrar en el juego.',guard:'El tirador requiere deslizar hacia dentro para abrir.'};
  return <>{items.map(k=>{
    const plugin=p.modules.find(m=>m.enabled && m.file.settings[k]!==undefined);
    return <Field key={k} title={labels[k]} note={plugin?`Controlado por ${plugin.file.name}`:tips[k]}><Switch label={labels[k]} disabled={!!plugin} on={profile[k]} set={value=>store.edit({performance:{...p,[k]:value}})}/></Field>;
  })}</>;
}
export function PreviewRows({plan}:{plan:Power}) {
  const effective=activePower(plan);
  return <div className="review-list">{changes(Object.fromEntries(Object.keys(labels).map(k=>[k,effective[k as keyof Effect]]))).map(([label,value])=><div key={label}><span>{label}</span><b>{value}</b></div>)}</div>;
}
export function SessionActions({store,metrics,notice,reload,go}:BaseProps) {
  const [review,show]=useState<Review[]|null>(null);
  const [busy,start]=useState(false);const [error,setError]=useState('');
  const android=isAndroid();const {row,state}=store;
  const generalProfile=row.game.pkg===general.pkg;
  async function dry(){
    setError('');start(true);
    try{const result=android?await native<Review[]>('dryRun',{pkg:row.game.pkg,plan:row.config.performance}):[];show(result);}
    catch{setError('No se pudo completar la revisión. Comprueba el motor.');}finally{start(false);}
  }
  async function bind(value:boolean){
    start(true);setError('');
    try{const msg=await native<string>('perfBind',{pkg:row.game.pkg,value});reload();show(null);notice(msg);}
    catch(e){setError(e instanceof Error?e.message:'No se pudo vincular.');}finally{start(false);}
  }
  return <section className="card grouped session-actions">
    <Heading icon={ShieldCheck}>Aplicación y reversión</Heading>
    <Field title={row.game.name}><WriteLabel row={row} state={state}/></Field>
    <p className="note">{android?generalProfile?'El perfil general es una plantilla. Para aplicar elige un juego instalado.':metrics.performanceBound?'Vinculado. Abre el juego desde ARGENTUM para preparar la escala antes de que arranque. Al salir se intentará restaurar la configuración anterior.':'Activa el perfil para aplicarlo al detectar el paquete. Guardar no equivale a aplicar.':'Aquí se guarda el perfil. Para aplicarlo, exporta el JSON, impórtalo en Android y vincúlalo a un juego instalado.'}</p>
    {android && <><Field title="Controlador" note={metrics.health || 'Sin prueba'}><span className="badge">{metrics.mode==='NONE'?'Desconectado':metrics.mode||'—'}</span></Field>
      <p className="note">{metrics.sessionStatus}</p>
      {metrics.mode==='NONE' && <button className="list-action" onClick={()=>go('connect')}><PlugZap/>Conectar motor<ChevronRight/></button>}
      {(['access','popup','policy'] as const).map((item,i)=>metrics[item]===false && (i!==2 || activePower(row.config.performance).quiet) && <button key={item} className="list-action" onClick={()=>void native('permission',{kind:['usage','overlay','quiet'][i]}).catch(()=>notice('Revisa los permisos de Android.'))}><CircleAlert/>{['Acceso de uso','Mostrar sobre otras apps','Permitir No molestar'][i]}<ChevronRight/></button>)}
      {metrics.performanceBound && <button className="list-action" disabled={busy} onClick={()=>void bind(false)}><RotateCcw/>Desvincular del modo automático</button>}
      {metrics.pendingRestore && <button className="list-action" disabled={busy} onClick={async()=>{try{const ok=await native<boolean>('recover');reload();notice(ok?'Sesión restaurada':'Revisa los permisos. Restauración pendiente.');}catch{setError('No se pudo restaurar.');}}}><RotateCcw/>Restaurar sesión</button>}
    </>}
    {error && !review && <p className="warning" role="alert">{error}</p>}
    <div className="session-buttons">
      <button className="button primary" disabled={busy || state.phase==='pending'} onClick={()=>void dry()}><ClipboardCheck/>{busy?'Revisando…':'Revisar perfil'}</button>
      {android && generalProfile?<button className="button secondary" onClick={()=>go('choose')}><Gamepad2/>Seleccionar juego</button>:<button className="button secondary" onClick={()=>void downloadProfile(row).then(()=>notice('Perfil exportado')).catch(e=>setError(e.message))}>Exportar JSON</button>}
    </div>
    {!android && <button className="list-action" onClick={()=>go('optimize')}><Zap/>Modo ligero para esta vista<ChevronRight/></button>}
    <button className="list-action" disabled={!row.canRollback || state.phase==='pending'} onClick={()=>void store.undo()}><RotateCcw/>Deshacer último guardado</button>
    {review && <Dialog title="Revisión del perfil" icon={ClipboardCheck} onClose={()=>show(null)}>
      <div className="dialog-body form-stack"><p>Vista previa de «{row.game.name}». No se ha cambiado el dispositivo.</p>
        {review.map(r=><div className="check-row" key={r.label}>{r.ok?<Check/>:<CircleAlert/>}<span><strong>{r.label}</strong><small>{r.reason}</small></span></div>)}
        <PreviewRows plan={row.config.performance}/>
        <p className="note">{android?'La app omitirá los ajustes sin permiso o sin lectura previa. La protección térmica puede reducir el perfil.':'El navegador no puede verificar los permisos ni los modos del juego. Las comprobaciones se hacen en el teléfono.'}</p>
        {error && <p role="alert" className="warning">{error}</p>}
        {android && !generalProfile && !metrics.performanceBound?<button className="button primary full" disabled={busy||state.phase==='failed'} onClick={()=>void bind(true)}><Check/>Aplicar al jugar</button>:<button className="button primary" onClick={()=>show(null)}>Entendido</button>}
      </div>
    </Dialog>}
  </section>;
}
type OtherGame={name:string;pkg:string;selected:boolean};
function BackgroundPicker({pkg,notice}:{pkg:string;notice:(text:string)=>void}){
  const [games,list]=useState<OtherGame[]|null>(null);
  const [error,fail]=useState('');const [busy,set]=useState(false);
  const selected=games?.filter(g=>g.selected).map(g=>g.pkg) || [];
  async function load(){
    set(true);fail('');try{list(await native<OtherGame[]>('standbyOptions',{pkg}));}
    catch{fail('No se pudieron revisar los juegos instalados.');}finally{set(false);}
  }
  async function save(){
    set(true);fail('');try{await native('standbySave',{pkg,games:selected});list(null);notice('Selección guardada en el dispositivo');}
    catch{fail('No se pudo guardar. Revisa Apps protegidas.');}finally{set(false);}
  }
  return <>
    <button className="list-action" disabled={busy} onClick={()=>void load()}><BatteryMedium/>Otros juegos en segundo plano<ChevronRight/></button>
    {error && !games && <p className="warning">{error}</p>}
    {games && <Dialog title="Otros juegos" icon={BatteryMedium} onClose={()=>list(null)}><div className="dialog-body form-stack">
      <p>Selecciona hasta tres juegos para moderar sus tareas diferidas durante esta partida. Android puede retrasar sus actualizaciones. No se cierran procesos.</p>
      <p className="note">Lista local, no se comparte ni se importa. Requiere el perfil vinculado y el modo ligero. El sistema debe permitir leer y restaurar la prioridad anterior.</p>
      {games.map(g=><Field key={g.pkg} title={g.name}><Switch label={g.name} disabled={busy||(!g.selected&&selected.length>=3)} on={g.selected} set={v=>list(games.map(x=>x.pkg===g.pkg?{...x,selected:v}:x))}/></Field>)}
      {!games.length && <p className="note">No hay otros juegos compatibles. Las apps protegidas nunca se incluyen.</p>}
      {error && <p className="warning">{error}</p>}
      <button className="button primary" disabled={busy} onClick={()=>void save()}>Guardar selección · {selected.length}/3</button>
    </div></Dialog>}
  </>;
}
export function PerformanceCenter(props:BaseProps) {
  const {store,metrics,go,notice,reload}=props;
  const plan=store.row.config.performance;
  const current=activePower(plan);
  const patch=(v:Partial<Power>)=>store.edit({performance:{...plan,...v}});
  const [reset,ask]=useState(false);
  const [driverBusy,switching]=useState(false);
  async function driver(key:string){
    switching(true);
    try{await native('driver',{pkg:store.row.game.pkg,key});reload();notice('Preferencia guardada para el siguiente inicio desde ARGENTUM');}
    catch(e){notice(e instanceof Error?e.message:'No se pudo guardar.');}finally{switching(false);}
  }
  const active=plan.modules.filter(m=>m.enabled).length;
  return <div className="perf-page">
    <section className="card power-head">
      <Heading icon={Gauge} action={<button className="text-button" onClick={()=>ask(true)}><RotateCcw size={15}/>Restablecer</button>}>Rendimiento</Heading>
      <Modes store={store}/>
      <p className="note">{descriptions[plan.preset]} {active?(active===1?'Un plugin modifica este perfil.':`${active} plugins modifican este perfil.`):''} La tasa final la determinan el juego, la pantalla y el hardware.</p>
    </section>
    <div className="section-grid perf-grid">
      <div className="section-stack">
        <section className="card grouped"><Heading icon={Monitor}>Gráficos y FPS</Heading><FrameControls store={store} metrics={metrics}/>
          {metrics.angleAvailable && store.row.game.pkg!==general.pkg && <Field title="Controlador GLES" note={metrics.performanceBound?'Experimental · abre el juego desde ARGENTUM después de cerrarlo. Si Android lo rechaza se intenta revertir.':'Vincula el perfil primero. Solo Android 15+ con ANGLE del sistema.'}>
            <FormatSelect title="Controlador GLES" list={['default','native','angle'] as const} value={metrics.driver || 'default'} label={v=>({default:'Predeterminado',native:'Nativo',angle:'ANGLE'})[v]} set={v=>void driver(v)} disabled={driverBusy || !metrics.performanceBound}/>
          </Field>}
          {metrics.driverNote && <p className="note">{metrics.driverNote}</p>}
          <div className="perf-caption"><Cpu size={17}/><span>{metrics.hardware? `${metrics.hardware} · Android API ${metrics.sdk}`:'Ajustes de Android'} · No se modifican archivos del juego. Para cambiar la escala, cierra el juego y ábrelo desde ARGENTUM.</span></div>
        </section>
        <section className="card grouped"><Heading icon={BatteryCharging}>Energía y temperatura</Heading>
          <PowerFlags store={store} items={['power','light']}/>
          {isAndroid() && (metrics.sdk||0)>=28 && current.light && store.row.game.pkg!==general.pkg && <BackgroundPicker pkg={store.row.game.pkg} notice={notice}/>}
          <Field title="Reglas de batería" note="Cambia el perfil según la carga disponible."><Switch label="Reglas de batería" on={plan.byBattery} set={byBattery=>patch({byBattery})}/></Field>
          {plan.byBattery && <><Slider plain label="Activar ahorro por debajo de" value={plan.lowAt} min={10} max={40} onChange={lowAt=>patch({lowAt})}/><Field title="Al conectar el cargador"><FormatSelect title="Al conectar el cargador" list={['same','speed','max'] as const} value={plan.charging} set={charging=>patch({charging})} label={v=>v==='same'?'Mantener':presetNames[v]}/></Field></>}
          <div className="perf-caption"><ShieldCheck size={17}/><span>{metrics.cooldown?`Pausa térmica · ${metrics.cooldown} s`:'Protección gradual: a 38 °C se modera el máximo, a 40 °C se prioriza estabilidad y a 42 °C o calor severo se activa el enfriamiento.'}</span></div>
        </section>
        <section className="card grouped"><Heading icon={Volume2}>Sonido de partida</Heading>
          <Field title="Ecualizador"><FormatSelect title="Ecualizador" value={current.audio} list={[0,1,2,3] as const} label={v=>audioNames[v]} set={audio=>patch({audio})} disabled={plan.modules.some(m=>m.enabled&&m.file.settings.audio!==undefined)}/></Field>
          <Field title="Atenuar multimedia" note="Solo reduce el volumen. Se restaura al salir."><Switch label="Atenuar multimedia" disabled={plan.modules.some(m=>m.enabled && m.file.settings.volume!==undefined)} on={current.volume>=0} set={on=>patch({volume:on?60:-1})}/></Field>
          {current.volume>=0 && <Slider plain label="Tope de volumen" value={current.volume} onChange={volume=>patch({volume})} disabled={plan.modules.some(m=>m.enabled && m.file.settings.volume!==undefined)}/>}
        </section>
      </div>
      <div className="section-stack">
        <SessionActions {...props}/>
        <section className="card grouped"><Heading icon={Smartphone}>Durante la partida</Heading>
          <Field title="Orientación"><FormatSelect title="Orientación" value={plan.orientation} list={['any','landscape','portrait'] as const} label={v=>({any:'Cualquiera',landscape:'Horizontal',portrait:'Vertical'})[v]} set={orientation=>patch({orientation})}/></Field>
          <Field title="Animaciones del sistema"><FormatSelect title="Animaciones del sistema" value={current.animation} list={['native','half','off'] as const} label={v=>({native:'Sin cambios',half:'0.5×',off:'Apagadas'})[v]} set={animation=>patch({animation})} disabled={plan.modules.some(m=>m.enabled&&m.file.settings.animation!==undefined)}/></Field>
          <PowerFlags store={store} items={['panel','guard','meter','quiet']}/>
          <button className="list-action" onClick={()=>go('hud')}><SlidersHorizontal/>Configurar borde<ChevronRight/></button>
        </section>
        <section className="card grouped"><Heading icon={Layers3}>Herramientas</Heading>
          <button className="list-action" onClick={()=>go('plugins')}><Puzzle/>Plugins · {active} activos<ChevronRight/></button>
          <button className="list-action" onClick={()=>go('diagnostics')}><Timer/>FPS y prueba de red<ChevronRight/></button>
          <button className="list-action" onClick={()=>go('console')}><SquareTerminal/>Consola segura<ChevronRight/></button>
        </section>
      </div>
    </div>
    {reset && <Dialog title="Restablecer rendimiento" onClose={()=>ask(false)}><div className="dialog-body form-stack"><p>Se restablecerá el perfil de rendimiento. Los plugins se conservarán desactivados. No afecta al keymap ni a los ejes.</p><div className="action-row end"><button className="button secondary" onClick={()=>ask(false)}>Cancelar</button><button className="button primary" onClick={()=>{patch({...performanceDefaults,modules:plan.modules.map(m=>({...m,enabled:false}))});ask(false);}}>Restablecer</button></div></div></Dialog>}
  </div>;
}
