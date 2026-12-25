import { useEffect, useState } from 'react';
import { Activity, Bot, Check, ChevronRight, CircleUserRound, Cpu, Download, Expand, Gamepad2, Gauge, Image as Picture, Keyboard, Layers3, LockKeyhole, Monitor, MonitorSmartphone, Palette, PencilLine, Puzzle, SquareTerminal, RotateCcw, ShieldCheck, SlidersHorizontal, Smartphone, Zap } from 'lucide-react';
import { labels, videoKey, type Section } from '../lib/banner';
import { general } from '../lib/profile';
import { colors, defaults, type Appearance, type Preferences } from './appearance';
import { Dialog, Field, Heading, IconButton, Slider, Switch } from './controls';
import { DownloadBlock } from './dialogs';
import { DeviceFacts, type Go } from './home';
import type { Hardware } from './telemetry';
import type { Metrics } from './platform';
import type { Store } from './use-profiles';

type Props = {appearance:Appearance;metrics:Metrics;go:Go;hardware:Hardware|null;store:Store;notice:(s:string)=>void};
export function Pages({pages,tab,go,label}:{pages:readonly (readonly [string,string])[]; tab:string; go:Go; label:string}) {
  return <div className="page-selector" role="group" aria-label={label}>{pages.map(([id,text])=><button key={id} aria-pressed={id===tab} onClick={()=>go(id)}>{text}</button>)}</div>;
}
function Look({appearance}:{appearance:Appearance}) {
  const {prefs,update}=appearance;
  return <>
    <Field title="Negro puro" note="Fondo OLED en las cuatro secciones."><Switch label="Negro puro" on={prefs.oled} set={oled=>update({oled})}/></Field>
    <Field title="Texto grande" note="Aumenta el tamaño de los controles."><Switch label="Texto grande" on={prefs.large} set={large=>update({large})}/></Field>
    <Field title="Reducir animaciones" note={appearance.reduced?'Activado por el sistema.':'Desactiva las transiciones y el movimiento de los banners.'}><Switch label="Reducir animaciones" disabled={appearance.reduced} on={prefs.calm || appearance.reduced} set={calm=>update({calm,enhanced:false})}/></Field>
    <Field title="Videos en los banners" note="Reproduce tus fondos originales en bucle."><Switch label="Videos en los banners" disabled={prefs.calm || appearance.reduced} on={!prefs.pause && !prefs.calm && !appearance.reduced} set={v=>update({pause:!v})}/></Field>
  </>;
}
function ScreenSize({notice}:{notice:(s:string)=>void}) {
  const [enabled,set]=useState(false);
  const [supported,support]=useState(true);
  useEffect(()=>{
    const read=()=>{set(!!document.fullscreenElement);support(document.fullscreenEnabled);};
    const id=setTimeout(read,0);document.addEventListener('fullscreenchange',read);
    return ()=>{clearTimeout(id);document.removeEventListener('fullscreenchange',read);};
  },[]);
  if (!supported) return null;
  return <Field title="Pantalla completa" note="Oculta los controles del navegador."><Switch on={enabled} label="Pantalla completa" set={async v=>{try { if(v) await document.documentElement.requestFullscreen();else await document.exitFullscreen(); } catch {notice('El navegador impidió el modo de pantalla completa.');}}}/></Field>;
}
export function SystemPage({appearance,metrics,go,hardware,store,notice}:Props) {
  const [ask,setAsk]=useState(false);
  const {prefs,update}=appearance;
  const reset=()=>{const base: Partial<Preferences>={...defaults,username:prefs.username,tint:prefs.tint};update(base);notice('Preferencias de la interfaz restauradas');setAsk(false);};
  return <div className="section-grid">
    <div className="section-stack">
      <section className="card grouped"><Heading icon={Zap}>Rendimiento por juego</Heading>
        <button className="list-action" onClick={()=>go('performance')}><Gauge/>Gráficos y rendimiento<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('plugins')}><Puzzle/>Plugins<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('diagnostics')}><Activity/>FPS y red<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('console')}><SquareTerminal/>Consola segura<ChevronRight/></button>
      </section>
      <section className="card grouped"><Heading icon={SlidersHorizontal}>Interfaz</Heading><Look appearance={appearance}/><ScreenSize notice={notice}/></section>
      <section className="card grouped"><Heading icon={Activity}>Monitor y rendimiento</Heading>
        <Field title="Monitor en vivo" note="Mide los cuadros de esta ventana en Inicio."><Switch label="Monitor en vivo" on={prefs.monitor} set={monitor=>update({monitor})}/></Field>
        <Field title="Medir latencia" note="Sondeo ligero al servidor solo mientras se ve el monitor."><Switch label="Medir latencia" on={prefs.network} set={network=>update({network,enhanced:false})}/></Field>
        <Field title="Protección térmica" note={'Para el perfil «'+store.row.game.name+'» al usarlo en Android.'}><Switch label="Protección térmica" on={store.row.config.thermal} set={thermal=>store.edit({thermal})}/></Field>
        <button className="list-action" onClick={()=>go('optimize')}><Zap/>Modo ligero<ChevronRight/></button>
      </section>
    </div>
    <div className="section-stack">
      <section className="card grouped"><Heading icon={Cpu}>Diagnóstico</Heading><DeviceFacts hardware={hardware} metrics={metrics} />
        <button className="list-action" onClick={()=>go('bench')}><Gauge/>Prueba de fluidez<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('test')}><Activity/>Prueba táctil<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('calibration')}><Expand/>Calibración guiada<ChevronRight/></button>
      </section>
      <section className="card grouped"><Heading icon={ShieldCheck}>Control y seguridad</Heading>
        <p className="note">La web configura perfiles. Los permisos, el modo automático y los cambios del dispositivo se gestionan en la app de Android.</p>
        <button className="list-action" onClick={()=>go('info')}><SlidersHorizontal/>Cómo funciona el motor<ChevronRight/></button>
        <button className="list-action" onClick={()=>setAsk(true)}><RotateCcw/>Restaurar preferencias</button>
      </section>
    </div>
    {ask && <Dialog title="Restaurar preferencias" onClose={()=>setAsk(false)}><div className="dialog-body form-stack"><p>Se reiniciarán la apariencia de pantalla, los videos y la monitorización. Tus perfiles, imágenes, nombre y color se conservan.</p><div className="action-row end"><button className="button secondary" onClick={()=>setAsk(false)}>Cancelar</button><button className="button primary" onClick={reset}>Restaurar</button></div></div></Dialog>}
  </div>;
}

export function ScreenPage({appearance,go,metrics,notice}:Props) {
  const {prefs,update}=appearance;
  return <div className="section-grid">
    <section className="card grouped"><Heading icon={Palette}>Color de pantalla</Heading>
      <div className="color-preview" style={{filter:`saturate(${prefs.saturation}%)`}}/>
      <Slider plain label="Saturación de los banners" max={160} value={prefs.saturation} onChange={saturation=>update({saturation})}/>
      <div className="segments color-buttons">{([[0,'Sin color'],[100,'Natural'],[140,'Intenso']] as const).map(([value,name])=><button key={name} aria-pressed={prefs.saturation===value} onClick={()=>update({saturation:value})}>{name}</button>)}</div>
      <p className="note">Aquí solo se ajustan los fondos de ARGENTUM. La APK mantiene los controles de pantalla y sonido del teléfono.</p>
    </section>
    <section className="card grouped"><Heading icon={Monitor}>Pantalla y fluidez</Heading>
      <Field title="Frecuencia estimada" note="Según los cuadros de esta vista."><strong>{metrics.display ? `${metrics.display} Hz` : '—'}</strong></Field>
      <ScreenSize notice={notice}/>
      <Field title="Reducir animaciones"><Switch label="Reducir animaciones" disabled={appearance.reduced} on={prefs.calm || appearance.reduced} set={calm=>update({calm,enhanced:false})}/></Field>
      <button className="list-action" onClick={()=>go('bench')}><Gauge/>Prueba de fluidez<ChevronRight/></button>
      <button className="list-action" onClick={()=>go('hud')}><Activity/>Abrir panel rápido<ChevronRight/></button>
    </section>
  </div>;
}

const tabs=[['cuenta','Cuenta'],['tel','Teléfono'],['estilo','Estilo'],['mas','Más']] as const;
export function UserPage({appearance,store,go,metrics,hardware,notice,editBanner}:Props & {editBanner:(where:Section)=>void}) {
  const {prefs,update}=appearance;
  const [sub,choose]=useState('cuenta');
  const [editing,edit]=useState(false);
  const [name,change]=useState(prefs.username);
  function editName(){change(prefs.username);edit(true);}
  return <>
    <Pages pages={tabs} tab={sub} go={choose} label="Secciones del perfil"/>
    {sub==='cuenta' && <div className="section-grid">
      <section className="card user-card">
        <div className="account-row"><div className="user-avatar">{prefs.username?Array.from(prefs.username)[0].toUpperCase():<CircleUserRound size={36}/>}</div>
          <div><h2>{prefs.username || 'Mi cuenta'}</h2><p className="note">Perfil de este dispositivo</p></div><IconButton icon={PencilLine} label="Editar nombre" onClick={editName}/></div>
        <div className="user-counts"><div><b>{store.list.filter(r=>r.game.pkg!==general.pkg).length}</b><small>Juegos</small></div><div><b>{store.list.filter(r=>r.revision>0).length}</b><small>Perfiles guardados</small></div><div><b>{store.list.reduce((n,r)=>n+r.config.keys.length,0)}</b><small>Teclas</small></div></div>
        <button className="button primary full" onClick={editName}><PencilLine/>{prefs.username?'Cambiar nombre':'Poner mi nombre'}</button>
      </section>
      <section className="card grouped"><Heading icon={Layers3}>Tu configuración</Heading>
        <Field title="Perfil activo"><b className="selected-game">{store.row.game.name}</b></Field>
        <button className="list-action" onClick={()=>go('juegos')}><Gamepad2/>Mis juegos<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('keymap')}><Keyboard/>Mis teclas<ChevronRight/></button>
        <button className="list-action" onClick={()=>go('profiles')}><Download/>Importar o exportar perfiles<ChevronRight/></button>
      </section>
    </div>}
    {sub==='tel' && <div className="section-grid">
      <section className="card grouped"><Heading icon={MonitorSmartphone}>Ficha técnica</Heading><DeviceFacts metrics={metrics} hardware={hardware}/></section>
      <section className="card grouped"><Heading icon={Smartphone}>En Android</Heading><p className="copy">La APK usa lecturas del teléfono para mostrar la batería, la memoria y la temperatura cuando están disponibles. Mantiene los controles de brillo, volumen y rotación en Perfil → Teléfono.</p><DownloadBlock/></section>
    </div>}
    {sub==='estilo' && <div className="section-grid">
      <section className="card grouped"><Heading icon={Palette}>Color de la app</Heading>
        <div className="swatches">{colors.map(([name,value],index)=><button type="button" aria-pressed={prefs.tint===index} key={name} onClick={()=>update({tint:index})}><span style={{background:value}}>{prefs.tint===index && <Check size={18}/>}</span>{name}</button>)}</div>
        <Look appearance={appearance}/>
      </section>
      <section className="card grouped"><Heading icon={Picture}>Mis banners</Heading><p className="note">Cambia la imagen de una sección sin afectar a las demás. Siempre puedes recuperar los videos originales.</p>
        {(Object.keys(labels) as Section[]).map(section=><button className="list-action banner-row" aria-label={`Editar banner de ${labels[section]}`} key={section} onClick={()=>editBanner(section)}><span style={{backgroundImage:`url(/banners/${videoKey(section)}.jpg)`}}/>{labels[section]}<PencilLine/></button>)}
      </section>
    </div>}
    {sub==='mas' && <div className="section-grid">
      <section className="card grouped"><Heading icon={Smartphone}>ARGENTUM 1.4</Heading><p className="copy">Por PatoModzX · Team ModzX</p><DownloadBlock/></section>
      <section className="card grouped"><Heading icon={LockKeyhole}>Privacidad</Heading><p className="copy">Los perfiles se asocian a este navegador. Tus fondos y las capturas de referencia no se envían al servidor. El chat local de Hugo se queda en el dispositivo. En Hugo2.0X las consultas y datos básicos del perfil se procesan en línea con Google.</p><button className="list-action" onClick={()=>go('hugo')}><Bot/>Abrir Hugo<ChevronRight/></button><button className="list-action" onClick={()=>go('settings')}><SlidersHorizontal/>Ajustes<ChevronRight/></button></section>
    </div>}
    {editing && <Dialog title="Nombre de usuario" onClose={()=>edit(false)} icon={CircleUserRound}><form className="dialog-body form-stack" onSubmit={e=>{e.preventDefault();update({username:name.trim()});edit(false);notice('Nombre actualizado');}}><label>Tu nombre<input className="text-input" autoFocus value={name} maxLength={24} onChange={e=>change(e.target.value)} placeholder="Ej. PatoModzX"/></label><button className="button primary" type="submit">Guardar</button></form></Dialog>}
  </>;
}
