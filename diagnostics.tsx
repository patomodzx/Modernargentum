import { useEffect, useRef, useState } from 'react';
import { Activity, ArrowRight, ChartSpline, Check, CircleAlert, CloudDownload, FileDown, Gauge, Grid3X3, Laptop, Play, PlugZap, RefreshCw, RotateCcw, Router, ScanLine, SendHorizontal, Share2, ShieldCheck, Smartphone, SquareTerminal, StopCircle, Timer, Trash2, Wifi, Zap } from 'lucide-react';
import { activePower, changes, graphicsOf, labels, pacing, presetCode, performanceDefaults, presetNames, type Effect, type Pace } from '../lib/performance';
import { Field, Heading, IconButton } from './controls';
import { isAndroid, native, recall, remember, routeTest, type NetworkReport, type Review } from './platform';
import { type BaseProps, PreviewRows } from './performance';
import type { Hardware } from './telemetry';
import type { Appearance } from './appearance';
import { exportCard } from './bench-card';
import { ResultBook } from './result-book';

function Graph({series}:{series:number[]}) {
  const peak=Math.max(33,...series);
  return <div className="pace-graph grid-bg">
    {series.length>1?<>
      <svg viewBox="0 0 500 105" preserveAspectRatio="none" aria-label="Gráfica de tiempos de cuadro">
        <defs><linearGradient id="pace-fill" x1="0" y1="0" x2="0" y2="1"><stop stopColor="currentColor" stopOpacity=".45" offset="0"/><stop stopColor="currentColor" stopOpacity=".02" offset="1"/></linearGradient></defs>
        <path d={'M0 105 '+series.map((v,i)=>`L${i*500/(series.length-1)} ${102-95*v/peak}`).join(' ')+' L500 105Z'} fill="url(#pace-fill)"/>
        <polyline points={series.map((v,i)=>`${i*500/(series.length-1)},${102-95*v/peak}`).join(' ')} strokeWidth={2} stroke="currentColor" fill="none" strokeLinejoin="round" vectorEffect="non-scaling-stroke"/>
      </svg><small>{Math.ceil(peak)} ms</small></>:<span><ChartSpline/>Esperando una medición</span>}
  </div>;
}
export function NetworkTest({metrics,reload}:Pick<BaseProps,'metrics'|'reload'>) {
  const [net,show]=useState<NetworkReport>();
  const [busy,set]=useState(false);const [error,fail]=useState('');
  const data=net||metrics.network;
  async function run(){set(true);fail('');try{show(await routeTest());if(isAndroid())reload();}catch {fail('Prueba interrumpida. Inténtalo de nuevo.');}finally{set(false);}}
  return <section className="card grouped network-card"><Heading icon={Wifi}>Estabilidad de red</Heading>
    <p className="note">Siete conexiones a {isAndroid()?'1.1.1.1:443 (TCP)':'este servidor por HTTP'}. Los fallos de conexión no equivalen a pérdida de paquetes del juego.</p>
    {data && <><div className="ping-bars" aria-label="Resultados de conexión">{data.values.map((v,i)=><span key={i}><small>{v<0?'×':v}</small><b className={v<0?'bad':''} style={{height:`${v<0?4:Math.max(4,48*v/Math.max(1,data.peak||1))}px`}}/></span>)}</div>
      <div className="metric-summary"><span>Media<b>{data.mean??'—'} ms</b></span><span>Jitter<b>{data.jitter??'—'} ms</b></span><span>Pico<b>{data.peak??'—'} ms</b></span><span>Fallos<b>{data.failed}/{data.total}</b></span></div></>}
    <button className="button secondary full" disabled={busy} onClick={()=>void run()}><Router/>{busy?'Midiendo…':data?'Repetir prueba de red':'Probar conexión'}</button>
    {error && <p role="alert" className="warning">{error}</p>}
  </section>;
}
export function PerformanceDiagnostics({store,metrics,go,reload,hardware,appearance,notice}:BaseProps & {hardware:Hardware|null;appearance:Appearance}) {
  const {game,config}=store.row;
  const android=isAndroid();
  const key='frame14.'+game.pkg;
  const [web,set]=useState<Pace[]>(()=>{try{const value: Pace[]=JSON.parse(recall(key)||'[]');return value.filter(r=>Number.isFinite(r.fps)&&Array.isArray(r.series)).slice(-2);}catch{return [];}});
  const reports=android?(metrics.reports||[]):web;
  const [chosen,select]=useState(-1);
  const current=reports[chosen]||reports.at(-1);
  const [progress,tick]=useState(0);const [running,start]=useState(false);
  const [series,chart]=useState<number[]>([]);
  const stop=useRef<()=>void>(()=>{});
  const [error,fail]=useState('');
  const [saving,save]=useState(false);
  const [book,openBook]=useState(false);
  const [double,compare]=useState(false);
  useEffect(()=>()=>stop.current(),[]);
  function measure(ab:boolean){
    const t0=performance.now();let prior=0,id=0,second=false;
    const first:number[]=[],after:number[]=[];
    const before=document.documentElement.classList.contains('calm');
    start(true);compare(ab);fail('');tick(0);chart([]);
    function reset(){cancelAnimationFrame(id);document.documentElement.classList.toggle('calm',before);document.removeEventListener('visibilitychange',hidden);}
    function hidden(){if(document.hidden){reset();start(false);fail('Prueba cancelada al ocultarse la ventana. Preferencias restauradas.');}}
    document.addEventListener('visibilitychange',hidden);
    stop.current=reset;
    function frame(now:number){
      const elapsed=now-t0;
      if(ab && !second && elapsed>=5000){second=true;document.documentElement.classList.add('calm');prior=0;}
      const data=second?after:first;
      if(prior && now>prior)data.push(now-prior);prior=now;
      if(data.length%5===0){tick(Math.floor(Math.min(100,elapsed/100)));chart(data.slice(-64));}
      if(elapsed<10000){id=requestAnimationFrame(frame);return;}
      reset();start(false);select(-1);
      const a=pacing(first,ab?'Antes':appearance.prefs.calm?'Movimiento reducido':'Normal');
      const b=ab?pacing(after,'Después · movimiento reducido'):null;
      if(!a || (ab&&!b))return fail('No hay suficientes muestras para comparar.');
      const measured=(b?[a,b]:[a]).map(row=>({...row,graphics:graphicsOf(config.performance),device:`${hardware?.os||'Web'} · ${hardware?.browser||'Navegador'}`,ram:hardware?.ram||0,hz:metrics.display||0,pkg:game.pkg,title:game.name}));
      const result=[...web,...measured].slice(-2);
      let archive:Pace[]=[];
      try{const saved=JSON.parse(recall('archive14')||'[]');if(Array.isArray(saved))archive=saved;}catch{}
      remember('archive14',JSON.stringify([...archive,...measured].slice(-32)));
      set(result);remember(key,JSON.stringify(result));
    }
    id=requestAnimationFrame(frame);
  }
  async function share(result:Pace) {
    save(true);fail('');
    try {
      const device=result.device ? [result.device,result.chip].filter(Boolean).join(' · ') : (android?metrics.model||'Android':hardware?.os||'Web');
      await exportCard(result,result.title||game.name,device,result.hz||metrics.display||0,result.graphics||graphicsOf(performanceDefaults));
      notice('Tarjeta guardada');
    }
    catch{fail('No se pudo guardar la imagen. Inténtalo de nuevo.');}finally{save(false);}
  }
  return <div className="section-grid perf-grid diagnostics-page">
    <section className="card grouped">
      <Heading icon={Activity} action={<span className="badge">{android?'Juego':'Interfaz'}</span>}>Tiempo de cuadro</Heading>
      <p className="note">{android?'Abre el juego vinculado. En el panel de borde entra en Diagnóstico → Comparar. Si Android no expone su superficie no se inventan resultados.':'Este ensayo mide cuadros del navegador, no de un juego de Android. Compara 5 s normales y 5 s con movimiento reducido. Al terminar o cancelar se restaura la vista.'}</p>
      {reports.length>1 && !running && <div className="segments report-tabs">{reports.map((r,i)=><button key={r.date} aria-pressed={current===r} onClick={()=>select(i)}>{i?'Después':'Antes'} · {r.fps} FPS</button>)}</div>}
      <Graph series={running?series:current?.series||[]}/>
      {running?<div className="measure-progress"><span>{double?(progress<50?'Antes':'Después'):'Medición'} · {progress}%</span><progress value={progress} max={100}/></div>:current?<>
        <div className="report-meta"><span>{current.source} · {current.mode}</span><span>{current.count} cuadros</span></div>
        <div className="pace-summary">{[['FPS medios',current.fps],['1 % low',current.low??'—'],['0,1 % low',current.rare??'—'],['Mediana',`${current.median} ms`],['Pico',`${current.peak} ms`],['Tirones',current.stutters]].map(([label,value])=><div key={label}><small>{label}</small><strong>{value}</strong></div>)}</div>
        <p className="note">Mínimos: promedio de los tiempos más lentos convertido a FPS. Se necesitan 100 o 1.000 intervalos. Tirón: más de 1,5 veces la mediana.</p>
      </>:<p className="note">{android?'Aún no hay una comparación para este paquete.':'Las mediciones de esta vista se guardan en este dispositivo.'}</p>}
      {!android && <div className="session-buttons">{running?<button className="button secondary" onClick={()=>{stop.current();start(false);fail('Medición cancelada. Se restauró la vista.');}}><StopCircle/>Cancelar</button>:<>
        <button className="button primary" onClick={()=>measure(true)}><Play/>Comparar · 10 s</button>
        <button className="button secondary" onClick={()=>measure(false)}>Medir · 10 s</button>
      </>}</div>}
      {current && !running && <><button className="list-action" disabled={saving} onClick={()=>void share(current)}><Share2/>{saving?'Generando…':'Tarjeta PNG con QR del perfil'}</button>
        {current.graphics && <details className="qr-copy"><summary>Código del preset</summary><p className="note">Copia este JSON o el texto del QR. Pégalo en Perfiles → Importar perfil.</p><textarea readOnly className="text-input" aria-label="Código del preset" rows={4} onFocus={e=>e.currentTarget.select()} value={presetCode(current.graphics)} /></details>}
        {!android&&<button className="list-action" onClick={()=>{set([]);select(-1);remember(key,'[]');}}><Trash2/>Limpiar mediciones</button>}</>}
      <button className="list-action" disabled={running} onClick={()=>openBook(true)}><CloudDownload/>Banco de pruebas<ArrowRight/></button>
      {book && <ResultBook store={store} go={go} close={()=>openBook(false)} cleared={()=>{set([]);select(-1);reload();}}/>}
      {error && <p role="status" className="note">{error}</p>}
    </section>
    <div className="section-stack"><NetworkTest metrics={metrics} reload={reload}/>
      <section className="card grouped"><Heading icon={SquareTerminal}>Conexión del motor</Heading>
        <Field title={android?(metrics.mode||'Leyendo…'):'Navegador'} note={android?metrics.health:'La conexión del sistema se verifica en la APK.'}><b>{metrics.bridgeMs!=null && metrics.bridgeMs>=0?`${metrics.bridgeMs} ms`:'—'}</b></Field>
        <button className="list-action" onClick={()=>go('console')}><PlugZap/>Abrir consola segura<ArrowRight/></button>
        <button className="list-action" onClick={()=>go('calibration')}><ScanLine/>Diagnóstico táctil<ArrowRight/></button>
      </section>
    </div>
  </div>;
}

export function ConsoleView({store,metrics,reload,go}:BaseProps){
  const [output,set]=useState<string[]>([]);const [loading,busy]=useState(false);
  const [line,input]=useState('');const [details,show]=useState<Review[]>([]);
  const plan=store.row.config.performance;
  const android=isAndroid();
  const commands=['plan','estado','fps','red','registro'];
  async function run(value:string){
    if(loading)return;
    const cmd=value.trim().toLowerCase();input('');busy(true);
    const rows=['› '+cmd.slice(0,50)];
    try {
      if(cmd==='plan') {
        rows.push(`Vista previa · ${store.row.game.name} · sin escrituras`);
        if(android){const result=await native<Review[]>('dryRun',{pkg:store.row.game.pkg,plan});show(result);rows.push(...result.map(r=>`${r.ok?'✓':'—'} ${r.label}: ${r.reason}`));}
        else rows.push('Los permisos y el soporte del fabricante se validan en Android.');
        const merged=activePower(plan);rows.push(...changes(Object.fromEntries(Object.keys(labels).map(k=>[k,merged[k as keyof Effect]]))).map(pair=>pair.join(': ')));
      } else if(cmd==='estado' || cmd==='reconectar'){
        if(android){const r=await native<{message:string}>('health',{reconnect:cmd==='reconectar'});rows.push(r.message);reload();}
        else rows.push('Modo web · sin transporte de Android.');
      } else if(cmd==='fps')rows.push(android?metrics.gameReading?`SurfaceFlinger · ${metrics.gameReading.current} FPS`:metrics.frameSource||'Sin lectura del juego':`Interfaz ${metrics.render||'—'} FPS · No es el juego.`);
      else if(cmd==='red'){const r=await routeTest();rows.push(r.target,`Promedio: ${r.mean??'—'} ms · variación ${r.jitter??'—'} ms · ${r.failed}/${r.total} fallos`);}
      else if(cmd==='registro'){
        if(metrics.records?.length)rows.push(...metrics.records.map(r=>`${new Date(r.at).toLocaleTimeString()} ${r.message}`));
        else rows.push(`Perfil: ${store.row.game.name} · revisión ${store.row.revision}`, `Guardado: ${store.state.ms??'—'} ms`, 'Sin más operaciones registradas.');
      }else rows.push('No admitido. Usa plan, estado, fps, red o registro.');
    }catch {rows.push('Sin respuesta. Revisa el motor o la conexión.');}
    finally {set(old=>[...rows,'',...old].slice(0,85));busy(false);}
  }
  return <div className="section-grid console-view">
    <section className="card grouped"><Heading icon={SquareTerminal}>Consola segura</Heading>
      <p className="note">Diagnóstico de solo lectura. Usa «plan» para revisar el perfil sin aplicarlo. Los comandos externos no se ejecutan.</p>
      <div className="command-row">{commands.map(c=><button key={c} disabled={loading} onClick={()=>void run(c)}>{c}</button>)}</div>
      <pre className="terminal" aria-live="polite">{loading?'Consultando…\n':''}{output.length?output.join('\n'):'› Listo para revisar el dispositivo.'}</pre>
      <form onSubmit={e=>{e.preventDefault();void run(line);}}><input className="text-input" maxLength={64} value={line} onChange={e=>input(e.target.value)} placeholder="plan, estado, fps, red, registro" aria-label="Acción de diagnóstico" autoCorrect="off" autoCapitalize="none"/><button type="submit" className="button primary" disabled={loading || !line.trim()} aria-label="Consultar"><SendHorizontal/></button></form>
      {output.length>0 && <button className="text-button" onClick={()=>set([])}>Limpiar vista</button>}
    </section>
    <div className="section-stack"><section className="card grouped"><Heading icon={ShieldCheck}>Estado del dispositivo</Heading>
      <Field title="Controlador" note={android?metrics.health:'Solo disponible en Android'}><span className="badge">{metrics.mode||'Web'}</span></Field>
      {android && <button className="list-action" disabled={loading} onClick={()=>void run('reconectar')}><RefreshCw/>Probar y reconectar ADB</button>}
      {details.map(r=><p key={r.label} className="check-row">{r.ok?<Check/>:<CircleAlert/>}<span><strong>{r.label}</strong><small>{r.reason}</small></span></p>)}
      <button className="list-action" onClick={()=>go('performance')}><Gauge/>Gestionar rendimiento<ArrowRight/></button>
    </section><section className="card grouped"><Heading icon={ChartSpline}>Perfil efectivo</Heading><PreviewRows plan={plan}/></section></div>
  </div>;
}
