import { useRef, useState } from 'react';
import { ArrowDownToLine, Check, ChevronRight, CircleAlert, Download, FileArchive, FileJson, Plus, Puzzle, ShieldCheck, Trash2, Upload } from 'lucide-react';
import { bundles, changes, type ModuleFile, type Plugin } from '../lib/performance';
import { inspectPlugin, makeZip } from '../lib/plugin';
import { deliver, isAndroid, native } from './platform';
import { Dialog, Field, Heading, IconButton, Switch } from './controls';
import { type BaseProps } from './performance';
import { WriteLabel } from './profiles';

export function PluginManager({store,go,notice}:BaseProps) {
  const input=useRef<HTMLInputElement>(null);
  const [preview,select]=useState<ModuleFile|null>(null);
  const [error,fail]=useState('');
  const [busy,reading]=useState(false);
  const [remove,ask]=useState<ModuleFile|null>(null);
  const [replace,reset]=useState(false);
  const profile=store.row.config.performance;
  const plugins=profile.modules;
  const active=plugins.filter(m=>m.enabled).length;
  const existing=plugins.find(m=>m.file.id===preview?.id);
  const patch=(modules:Plugin[])=>store.edit({performance:{...profile,modules}});
  function load(file:ModuleFile,update=false){fail('');reset(update);select(file);}
  async function read(file?:File){
    reading(true);fail('');
    try{
      if(file && file.size>65536)throw Error('El archivo supera 64 KB.');
      const raw=file?new Uint8Array(await file.arrayBuffer()):Uint8Array.from(atob(await native<string>('moduleFile')),s=>s.charCodeAt(0));
      const plugin=inspectPlugin(raw);
      load(plugin,true);
    }catch(e){fail(e instanceof Error?e.message:'No se pudo leer el plugin.');}
    finally{reading(false);}
  }
  function install(file:ModuleFile){
    if(!existing && plugins.length>=8)return fail('Hay un máximo de ocho plugins por perfil.');
    const entry={enabled:false,file};
    patch(existing?plugins.map(m=>m.file.id===file.id?entry:m):[...plugins,entry]);
    select(null);notice('Plugin instalado · actívalo cuando quieras');
  }
  async function download(file:ModuleFile) {
    try {await deliver('plugin',makeZip(file),file.id+'.zip');select(null);notice('Plugin exportado');}
    catch(e){fail(e instanceof Error?e.message:'No se pudo exportar.');}
  }
  return <div className="section-grid modules">
    <section className="card grouped">
      <Heading icon={Puzzle} action={<span className="badge">{active} / {plugins.length}</span>}>Mis plugins</Heading>
      <p className="note">Perfil: {store.row.game.name}. Las opciones activas se combinan en orden. Si dos módulos cambian el mismo ajuste, se usa el último.</p>
      <input type="file" ref={input} hidden accept=".zip,.json,application/zip,application/json" aria-label="Archivo de plugin" onChange={e=>{const file=e.target.files?.[0];e.target.value='';if(file)void read(file);}}/>
      <button className="button primary full" disabled={busy} onClick={()=>isAndroid()?void read():input.current?.click()}><Upload/>{busy?'Revisando…':'Importar ZIP o JSON'}</button>
      {error && !preview && <p className="warning" role="alert">{error}</p>}
      {!plugins.length && <div className="module-empty"><FileArchive/><strong>No hay plugins instalados</strong><p className="note">Usa una plantilla o elige un archivo de hasta 64 KB.</p></div>}
      {plugins.map((m,i)=><div className="module-item" key={m.file.id}>
        <button onClick={()=>load(m.file)}><strong>{m.file.name}</strong><small>{m.file.author} · v{m.file.version}</small></button>
        <IconButton icon={Trash2} label={`Eliminar ${m.file.name}`} onClick={()=>ask(m.file)}/>
        <Switch label={`Activar ${m.file.name}`} on={m.enabled} set={v=>{patch(plugins.map((item,j)=>i===j?{...item,enabled:v}:item));notice(v?'Añadido al perfil':'Plugin desactivado');}}/>
      </div>)}
      <div className="module-status"><WriteLabel row={store.row} state={store.state}/></div>
      <button className="list-action" onClick={()=>go('performance')}><ShieldCheck/>Revisar perfil combinado<ChevronRight/></button>
    </section>
    <div className="section-stack">
      <section className="card grouped"><Heading icon={ArrowDownToLine}>Catálogo de módulos</Heading>
        {bundles.map(file=>{
          const installed=plugins.find(m=>m.file.id===file.id);
          return <button className="catalog-item" key={file.id} onClick={()=>load(file,!!installed && JSON.stringify(installed.file)!==JSON.stringify(file))}>
            <span className="module-icon"><Puzzle size={18}/></span><span><strong>{file.name}</strong><small>{file.description}</small></span>{installed?<Check size={17}/>:<Plus size={17}/>}
          </button>;
        })}
      </section>
      <section className="card grouped"><Heading icon={FileJson}>Formato compatible</Heading><p className="note">JSON de ARGENTUM o ZIP con <b>argentum.json</b> y metadatos opcionales <b>module.prop</b>. No se ejecutan scripts, binarios, comandos ni páginas externas de AxManager.</p><p className="note">Abre un módulo del catálogo y exporta el ZIP como ejemplo. Instalarlo no cambia Android. Los ajustes se aplican al jugar solo si vinculas el perfil en la APK.</p></section>
    </div>
    {preview && <Dialog title={preview.name} icon={Puzzle} onClose={()=>select(null)}><div className="dialog-body form-stack">
      <div className="module-info"><strong>{preview.author} · v{preview.version}</strong><small>{preview.id}</small></div>
      <p>{preview.description}</p><div className="review-list">{changes(preview.settings).map(([k,v])=><div key={k}><span>{k}</span><b>{v}</b></div>)}</div>
      <p className="note">{existing && replace?'Se reemplazará el módulo del mismo identificador y quedará desactivado.':'Solo se admiten ajustes validados. No se ha ejecutado ningún cambio.'}</p>
      {error && <p className="warning" role="alert">{error}</p>}
      <button className="button secondary" onClick={()=>void download(preview)}><Download/>Exportar ZIP</button>
      {(!existing || replace)?<button className="button primary" onClick={()=>install(preview)}><Check/>{existing?'Reemplazar plugin':'Instalar plugin'}</button>:<button className="button primary" onClick={()=>select(null)}>Listo</button>}
    </div></Dialog>}
    {remove && <Dialog title="Eliminar plugin" onClose={()=>ask(null)} icon={CircleAlert}><div className="dialog-body form-stack"><p>Se quitará «{remove.name}» de este perfil y se volverán a usar los ajustes anteriores.</p><div className="action-row end"><button className="button secondary" onClick={()=>ask(null)}>Cancelar</button><button className="button primary" onClick={()=>{patch(plugins.filter(m=>m.file.id!==remove.id));ask(null);notice('Plugin eliminado');}}>Eliminar</button></div></div></Dialog>}
  </div>;
}
