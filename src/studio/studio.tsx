'use client';

import { useEffect, useRef, useState, type ReactNode } from 'react';
import { ArrowLeft, Bot, Check, ChevronDown, CircleAlert, Cpu, Download, Gamepad2, House, Layers3, MonitorSmartphone, PanelRightOpen, Play, Plus, Settings, SlidersHorizontal, UserRound, X, Zap } from 'lucide-react';
import { general } from '../lib/profile';
import { labels, type Section } from '../lib/banner';
import { Banner, EditBanner } from './banner';
import { Calibration, TestPad } from './calibration';
import { Dialog } from './controls';
import { DownloadDialog, MotorInfo, SettingsDialog } from './dialogs';
import { DeviceFacts, Home, LiveDetails, TestPerformance } from './home';
import { EdgeTab, GameDrawer, useEdge } from './edge';
import { PerformanceCenter, PowerStrip } from './performance';
import { PluginManager } from './modules';
import { ConsoleView, PerformanceDiagnostics } from './diagnostics';
import { HugoChat } from './hugo-chat';
import { Keymap } from './keymap';
import { Panel } from './panel';
import { isAndroid, native, type Message } from './platform';
import { ChooseGame, NewGame, Profiles, ResetDialog, WriteLabel } from './profiles';
import { Pages, ScreenPage, SystemPage, UserPage } from './sections';
import { SightPage } from './sight';
import { useHardware } from './telemetry';
import { useAppearance } from './appearance';
import { useMetrics, useProfiles } from './use-profiles';

const navigation = [
  { id:'inicio', icon:House },{ id:'juegos', icon:Gamepad2 },{ id:'sistema', icon:SlidersHorizontal },{ id:'perfil', icon:UserRound },
] as const;
const tools = [['performance','Rendimiento'],['panel','Táctil'],['calibration','Calibración'],['keymap','Keymap'],['profiles','Perfiles'],['plugins','Plugins'],['diagnostics','FPS y red'],['console','Consola']] as const;
const gamesMenu = [['juegos','Juegos'],['panel','Táctil'],['pantalla','Pantalla'],['mira','Mira']] as const;
const supported = new Set<string>([...Object.keys(labels), ...tools.map(([id])=>id),'pantalla','mira']);
function Brand() {
  return <span className="brand-13"><span className="brand-mark"><svg viewBox="0 0 64 64" aria-hidden="true"><path d="M35.5 6 15 36h12.5L27 58l22-31H35L40.5 6Z"/></svg></span>
    <span className="wordmark">ARGENT<span>UM</span><small>by PatoModzX · Team ModzX</small></span></span>;
}
function Header({section,go,android,exit}:{section:Section;go:(id:string)=>void;android:boolean;exit:()=>void}) {
  return <header className="topbar"><div className="shell topbar-in">
    {android ? <button className="brand-btn native-home" onClick={exit} aria-label="Volver a ARGENTUM"><ArrowLeft size={20} />Panel gamer</button> : <button className="brand-btn" onClick={()=>go('inicio')} aria-label="ARGENTUM · Inicio"><Brand /></button>}
    {!android && <nav className="navigation" aria-label="Secciones">{navigation.map(({id,icon:Icon}) => <button key={id} aria-current={section===id?'page':undefined} onClick={()=>go(id)}><span><Icon size={19}/></span>{labels[id]}</button>)}</nav>}
    <div className="actions">
      <button className="hugo-btn" aria-label="Abrir Hugo" onClick={()=>go('hugo')}><Bot size={20}/>Hugo</button><span className="vline"/>
      {!android && <button className="settings-btn" title="Descargar APK" aria-label="Descargar APK" onClick={()=>go('downloads')}><Download size={20}/></button>}
      <button className="settings-btn" aria-label="Ajustes" title="Ajustes" onClick={()=>go('settings')}><Settings size={21}/></button>
    </div>
  </div></header>;
}

export default function Studio() {
  const [android] = useState(isAndroid);
  const [tab,setTab] = useState<string>(android?'panel':'inicio');
  const [modal,show] = useState('');
  const [editingBanner,edit] = useState<Section>('inicio');
  const [version, refreshBanner] = useState(0);
  const [dismissed,dismiss] = useState('');
  const [toast,setToast] = useState('');
  const [messages,setMessages] = useState<Message[]>([]);
  const [reload,refresh] = useState(0);
  const timeout=useRef<ReturnType<typeof setTimeout>|undefined>(undefined);
  const appearance=useAppearance();
  const hardware=useHardware();
  const store=useProfiles(boot=>{
    if (android && boot.appearance) appearance.update(boot.appearance);
    const page=android ? boot.screen : window.location.hash.slice(1);
    if (supported.has(page) && (!android || tools.some(([key])=>key===page))) setTab(page);
    else if (['settings','hud','test'].includes(page) || (!android && ['downloads','hugo'].includes(page))) show(page);
  });
  const {row,state}=store;
  const p=row.config;
  const tool=tools.some(([id])=>id===tab);
  const section:Section=tab==='inicio'||tab==='sistema'||tab==='perfil'?tab:'juegos';
  const metrics=useMetrics(row.game.pkg,tab==='calibration'||modal==='hud'||tab==='diagnostics'||(android && (modal==='settings'||tab==='performance'||tab==='console')),reload,appearance.prefs.network);
  function notify(message:string) {
    clearTimeout(timeout.current);setToast(message);
    timeout.current=setTimeout(()=>setToast(''),2700);
  }
  function exit(target='exit') {
    if(store.pending()) return notify('Espera a que termine el guardado.');
    void native(target).catch(()=>{});
  }
  function go(id:string) {
    if(id==='bench')id='diagnostics';
    if(android && id==='connect')return exit('connect');
    if(android && id==='hugo') return exit('openHugo');
    if(!supported.has(id)){show(id);return;}
    if(android && !tools.some(([value])=>id===value)) return exit();
    show('');setTab(id);setToast('');
    if(!android && id!==tab) window.history.pushState(null,'',id==='inicio' ? location.pathname+location.search : '#'+id);
    window.scrollTo({top:0,behavior:'instant'});
  }
  useEffect(()=>{
    const pop=()=>{
      const page=window.location.hash.slice(1);
      if(!android){show('');setTab(supported.has(page)?page:'inicio');}
    };
    window.addEventListener('popstate',pop);
    return ()=>{clearTimeout(timeout.current);window.removeEventListener('popstate',pop);};
  },[android]);
  useEffect(()=>{
    window.argentumBack=()=>{
      const d=Array.from(document.querySelectorAll('dialog[open]')).at(-1);
      if (d) d.dispatchEvent(new Event('cancel',{bubbles:true,cancelable:true}));
      else if(tab!=='panel') go('panel');
      else exit();
    };
    return ()=>{delete window.argentumBack;};
  });
  const close=()=>show('');
  const editBanner=(section:Section)=>{edit(section);show('banner');};
  const failed=state.phase==='failed'?state.error:'';
  const statusError=store.error || (failed!==dismissed && failed);
  const edge=useEdge(metrics,notify);
  const props={appearance,hardware,store,metrics,notice:notify,go,reload:()=>refresh(n=>n+1)};
  const profile=<button className="active-profile" onClick={()=>show('choose')} aria-haspopup="dialog" aria-label={'Cambiar perfil: '+row.game.name}><Layers3 size={15}/><span>{row.game.name}</span><ChevronDown size={14}/></button>;
  const pages:Record<Section,{title:ReactNode;buttons:ReactNode}>={
    inicio:{title:<>Game <span>Space</span></>,buttons:<><button className="button primary" onClick={()=>go('juegos')}><Gamepad2/>Mis juegos</button><button className="button glass" onClick={()=>go('hud')}><SlidersHorizontal/>Panel gamer</button></>},
    juegos:{title:'Mis juegos',buttons:<><button className="button primary" onClick={()=>show('add')}><Plus/>Añadir juego</button><button className="button glass" onClick={()=>go('hud')}><SlidersHorizontal/>Panel gamer</button></>},
    sistema:{title:'Sistema',buttons:<><button className="button primary" onClick={()=>go('performance')}><Zap/>Optimización</button><button className="button glass" onClick={()=>show('device')}><MonitorSmartphone/>Ficha técnica</button></>},
    perfil:{title:appearance.prefs.username || 'Mi perfil',buttons:<><button className="button primary" onClick={()=>go('profiles')}><Layers3/>Mis perfiles</button><button className="button glass" onClick={()=>show('downloads')}><Download/>Descargar APK</button></>},
  };
  return <div className={'studio'+(android?' android-studio':'')}>
    <Header android={android} section={section} go={go} exit={()=>exit()}/>
    {!android && <EdgeTab side={edge} open={()=>show('hud')}/>}
    <main className="shell workspace" aria-busy={!store.ready} inert={!store.ready}>
      {statusError && <div className="status-error" role="alert"><CircleAlert size={19}/><span>{statusError}</span>{state.phase==='failed' && <button onClick={()=>{store.setError('');dismiss('');void store.retry();}}>Reintentar</button>}<button aria-label="Cerrar aviso" onClick={()=>{dismiss(failed || '');store.setError('');}}><X size={16}/></button></div>}
      {!android && !tool && <Banner key={section} section={section} appearance={appearance} updated={version} openModal={!!modal} edit={()=>editBanner(section)}>
        {profile}<h1>{pages[section].title}</h1><div className="action-row">{pages[section].buttons}</div>
      </Banner>}
      {tool && <div className="tool-bar">
        <div className="tool-line">
          {!android && <button className="go-games" onClick={()=>go('juegos')}><ArrowLeft size={17}/>Mis juegos</button>}
          {!android && <i/>}{profile}
          <div className="tool-actions">
            <button className="button secondary" title="Panel rápido y telemetría" aria-label="Abrir HUD y telemetría" onClick={()=>show('hud')}><PanelRightOpen/>HUD</button>
            <button className="button primary" title="Probar ajustes" aria-label="Probar ajustes" onClick={()=>show('test')}><Play size={15} fill="currentColor"/><span>Probar ajustes</span></button>
          </div>
        </div>
        <div className="tool-subline">{!android && <h1>Panel gamer</h1>}<Pages pages={tools} tab={tab} go={go} label="Panel gamer"/></div>
      </div>}
      {!tool && section==='juegos' && <Pages pages={gamesMenu} tab={tab} go={go} label="Ajustes de juegos"/>}
      {tab==='inicio' && <><PowerStrip store={store} go={go}/><Home {...props}/></>}
      {tab==='performance' && <PerformanceCenter key={row.game.pkg} {...props}/>}
      {tab==='plugins' && <PluginManager key={row.game.pkg} {...props}/>}
      {tab==='diagnostics' && <PerformanceDiagnostics key={row.game.pkg} {...props}/>}
      {tab==='console' && <ConsoleView key={row.game.pkg} {...props}/>}
      {tab==='panel' && <Panel store={store} metrics={metrics} notice={notify} settings={()=>show('settings')} test={()=>show('test')} hud={()=>show('hud')} info={()=>show('info')} reset={()=>show('reset')}/>}
      {tab==='calibration' && <Calibration key={row.game.pkg} store={store} metrics={metrics} done={()=>{go('panel');notify('Calibración incorporada al perfil');}}/>}
      {tab==='keymap' && <Keymap key={row.game.pkg} store={store} notice={notify}/>}
      {(tab==='profiles'||tab==='juegos') && <Profiles inline={tab==='juegos'} store={store} manage={()=>go('panel')} add={()=>show('add')} reset={()=>show('reset')} notice={notify}/>}
      {tab==='sistema' && <SystemPage {...props}/>}
      {tab==='perfil' && <UserPage {...props} editBanner={editBanner}/>}
      {tab==='pantalla' && <ScreenPage {...props}/>}
      {tab==='mira' && <SightPage key={row.game.pkg} pkg={row.game.pkg}/>}
      <footer className="footer"><span>ARGENTUM 1.4 <b>·</b> PatoModzX</span>{tool && <WriteLabel row={row} state={state}/>}{android ? <button className="text-button" onClick={()=>exit()}><ArrowLeft size={15}/>Volver a la app</button> : <button className="text-button" onClick={()=>show('downloads')}><Download size={15}/>APK y código</button>}</footer>
    </main>
    {modal==='choose' && <ChooseGame store={store} close={close} add={()=>show('add')}/>}
    {modal==='add' && <NewGame store={store} close={close} onAdded={()=>{go('panel');notify('Juego añadido a tu biblioteca');}}/>}
    {modal==='test' && <TestPad profile={p} metrics={metrics} close={close}/>}
    {modal==='info' && <MotorInfo close={close}/>}
    {modal==='reset' && <ResetDialog store={store} close={close}/>}
    {modal==='settings' && <SettingsDialog side={edge} store={store} metrics={metrics} close={close} notice={notify} reload={()=>refresh(n=>n+1)} open={go}/>}
    {modal==='hud' && <GameDrawer side={edge} {...props} close={close}/>}
    {modal==='hugo' && !android && <HugoChat open={go} name={appearance.prefs.username} messages={messages} setMessages={setMessages} facts={{ game:row.game.pkg===general.pkg?undefined:row.game.name,hz:metrics.display || null,native:false,enabled:p.enabled,x:p.mx,y:p.my,lift:p.lift,diagnostics:{modules:p.performance.modules.filter(m=>m.enabled).length} }} close={close}/>}
    {modal==='live' && <LiveDetails appearance={appearance} go={go} close={close}/>}
    {modal==='device' && <Dialog title="Ficha técnica" onClose={close} icon={Cpu}><div className="dialog-body"><DeviceFacts hardware={hardware} metrics={metrics}/></div></Dialog>}
    {modal==='optimize' && <TestPerformance go={go} appearance={appearance} notice={notify} close={close}/>}
    {modal==='downloads' && <DownloadDialog close={close}/>}
    {modal==='banner' && <EditBanner section={editingBanner} close={close} done={()=>{refreshBanner(n=>n+1);notify('Banner guardado');close();}}/>}
    {toast && !modal && <div className="toast" role="status"><Check size={16}/>{toast}</div>}
  </div>;
}
