import { useRef, useState } from 'react';
import { ArrowRight, Check, ChevronRight, CircleAlert, ClipboardPaste, CloudCheck, Copy, Download, FileJson, FolderOpen, Gamepad2, History, Layers3, Plus, RefreshCw, RotateCcw, Save, Search, SlidersHorizontal, Trash2, Upload } from 'lucide-react';
import { baseline, catalog, defaultProfile, filterCatalog, gameSchema, general, portable, presetLabels, selectedPreset, type Game, type Profile, type Saved } from '../lib/profile';
import { graphicsCode, presetNames, type Graphics } from '../lib/performance';
import { Dialog, Field, Heading, RadioMark, Switch } from './controls';
import { downloadProfile, isAndroid, native } from './platform';
import type { Store, WriteState } from './use-profiles';

export function GameIcon({ game }: { game: Game }) {
  const first = game.name.split(/\s+/).slice(0,2).map(s=>s[0]).join('').toUpperCase();
  const tint = Array.from(game.pkg).reduce((v,c) => (v * 31 + c.charCodeAt(0)) % 6, 0);
  return <span aria-hidden="true" className={'game-icon tint-' + (game.pkg === general.pkg ? 0 : tint)}>{game.pkg === general.pkg ? <Gamepad2 /> : first}</span>;
}
export function WriteLabel({ state, row }: { state: WriteState; row: Saved }) {
  if (state.phase === 'failed') return <span className="save-state error"><CircleAlert />Sin guardar</span>;
  if (state.phase === 'pending') return <span className="save-state"><RefreshCw className="spinning" />Guardando…</span>;
  return <span className="save-state">{row.revision ? <><CloudCheck />Guardado{state.ms !== undefined ? ` · ${state.ms} ms` : ''}</> : <><Layers3 />Perfil base</>}</span>;
}
export function NewGame({ store, close, onAdded }: { store: Store; close: () => void; onAdded: () => void }) {
  const [name,setName] = useState(''); const [pkg,setPkg] = useState(''); const [error,setError] = useState('');
  const [query, search] = useState(''); const [manual, setManual] = useState(false);
  const [copy, useCopy] = useState(false);
  const seen = new Set(store.list.map(r => r.game.pkg));
  const available = filterCatalog(query, catalog.filter(g => !seen.has(g.pkg)));
  function add(input: Game) {
    const parsed = gameSchema.safeParse(input);
    if (!parsed.success) return setError('Usa un nombre y un paquete válido, por ejemplo com.estudio.juego.');
    if (seen.has(parsed.data.pkg)) return setError('Ya hay un perfil para este paquete.');
    if (store.list.filter(r => r.revision).length >= 48) return setError('Alcanzaste el límite de 48 perfiles.');
    store.edit(copy ? store.row.config : defaultProfile, parsed.data, true); onAdded();
  }
  return <Dialog title="Añadir juego" icon={Gamepad2} onClose={close} className="library-dialog">
    <div className="dialog-body">
      <div className="segments library-tabs"><button aria-pressed={!manual} onClick={() => { setManual(false); setError(''); }}>Catálogo</button><button aria-pressed={manual} onClick={() => { setManual(true); setError(''); }}>Otro juego</button></div>
      <Field title="Copiar mis ajustes" note={copy ? `Desde ${store.row.game.name}` : 'Empezar con los valores base'}><Switch on={copy} label="Copiar mis ajustes" set={useCopy} /></Field>
      {error && <p className="warning" role="alert">{error}</p>}
      {manual ? <form className="form-stack" onSubmit={e => { e.preventDefault(); add({ name, pkg:pkg.trim() }); }}>
        <label>Nombre del juego<input className="text-input" autoFocus required placeholder="Mi juego" maxLength={44} value={name} onChange={e => setName(e.target.value)} /></label>
        <label>Paquete de Android<input className="text-input" required autoCapitalize="off" autoCorrect="off" placeholder="com.estudio.juego" maxLength={142} value={pkg} onChange={e => setPkg(e.target.value)} /></label>
        <p className="note">Está en el enlace de Google Play, después de «id=». Añadir un perfil no instala el juego.</p>
        <button className="button primary" type="submit"><Plus />Crear perfil</button>
      </form> : <>
        <label className="library-search"><Search size={17}/><input placeholder="Buscar juego o paquete" aria-label="Buscar juego o paquete" value={query} onChange={e => search(e.target.value)} /></label>
        <div className="library-catalog">{available.map(g => <button key={g.pkg} type="button" className="game-option" aria-label={`Añadir ${g.name}`} onClick={() => add(g)}>
          <GameIcon game={g} /><span><strong>{g.name}</strong><small>{g.pkg}</small></span><Plus size={18} />
        </button>)}
        {!available.length && <p className="note">No hay coincidencias nuevas. Comprueba tu biblioteca o <button className="text-button" onClick={() => { setName(query); setManual(true); }}>añade otro juego</button>.</p>}
        </div>
      </>}
    </div>
  </Dialog>;
}
export function ChooseGame({ store, close, add }: { store: Store; close: () => void; add: () => void }) {
  return <Dialog title="Seleccionar perfil" icon={Gamepad2} onClose={close}>
    <div className="dialog-body games-list">
      {store.list.map(({ game }) => <button className="game-option" aria-pressed={store.row.game.pkg === game.pkg} key={game.pkg} onClick={() => { store.select(game.pkg); close(); }}>
        <GameIcon game={game} /><span><strong>{game.name}</strong><small>{game.pkg === general.pkg ? 'Para probar o usar como plantilla' : game.pkg}</small></span><RadioMark on={store.row.game.pkg === game.pkg} />
      </button>)}
      <button className="button secondary" onClick={add}><Plus />Añadir juego</button>
    </div>
  </Dialog>;
}
export function ResetDialog({ store, close }: { store: Store; close: () => void }) {
  return <Dialog title="Restablecer perfil" icon={RotateCcw} onClose={close}><div className="dialog-body form-stack">
    <p>Se desactivará el motor de «{store.row.game.name}». X e Y volverán a 1:1, sin aceleración ni filtro. Se conservarán las teclas y los demás juegos.</p>
    <div className="action-row end"><button className="button secondary" onClick={close}>Cancelar</button><button className="button primary" onClick={() => { store.edit({ ...baseline, keys:store.row.config.keys, performance:store.row.config.performance }, undefined, true); close(); }}>Restablecer</button></div>
  </div></Dialog>;
}
function details(p: Profile) {
  const name = presetLabels[selectedPreset(p)]?.[0] || 'Personalizado';
  return `${p.enabled ? name : 'Motor apagado'} · X ${p.mx.toFixed(2)}× · Y ${p.my.toFixed(2)}×`;
}
function ImportDialog({ store, close }: { store: Store; close: () => void }) {
  const [text, set] = useState(''); const [error, setError] = useState('');
  const [scanned, showCode] = useState<Graphics|null>(null);
  const [parsed, setParsed] = useState<{ game: Game; config: Profile } | null>(null);
  const file = useRef<HTMLInputElement>(null);
  const parse = (source: string) => {
    try {
      if (new TextEncoder().encode(source).length > 32768) throw new Error();
      const raw=JSON.parse(source);
      if(raw.format==='argentum.preset/1') {
        const data=graphicsCode.parse(raw);
        const {preset,refresh,cap,mode,scale,animation}=data;
        showCode({preset,refresh,cap,mode,scale,animation});setError('');return;
      }
      const valid = portable.parse(raw);
      const old = store.list.find(r => r.game.pkg === valid.game.pkg);
      if (!old && store.list.filter(r => r.revision).length >= 48) return setError('Alcanzaste el límite de perfiles.');
      setParsed({ ...valid, game: old?.game || valid.game }); setError('');
    } catch { setError('JSON no válido. Revisa el formato argentum/1, los rangos y que no haya teclas repetidas.'); }
  };
  return <Dialog title="Importar perfil" icon={Upload} onClose={close}>
    <div className="dialog-body form-stack">
      {scanned ? <>
        <h3>{presetNames[scanned.preset]} · Código de rendimiento</h3>
        <p>Se copiarán los gráficos a «{store.row.game.name}». No se cambiarán los plugins, vínculos ni teclas.</p>
        <p className="note">Escala {scanned.scale>0?scanned.scale+' %':'original'} · {scanned.cap>0?scanned.cap+' FPS':'Sin tope añadido'} · Refresco {scanned.refresh>0?scanned.refresh+' Hz':scanned.refresh<0?'máximo':'automático'}.</p>
        <div className="action-row end"><button className="button secondary" onClick={()=>showCode(null)}>Volver</button><button className="button primary" onClick={()=>{store.edit({performance:{...store.row.config.performance,...scanned}});close();}}><Check/>Copiar gráficos</button></div>
      </> : !parsed ? <>
        <p>Selecciona un perfil o pega el texto de un QR de rendimiento. Se admite JSON de hasta 32 KB.</p>
        <input type="file" hidden accept=".json,application/json" ref={file} onChange={async e => {
          const f = e.target.files?.[0]; if (!f) return;
          e.target.value = '';
          if (f.size > 32768) return setError('El archivo supera los 32 KB.');
          try { parse(await f.text()); } catch { setError('No se pudo leer el archivo.'); }
        }} />
        <button className="button secondary" onClick={() => {
          if (isAndroid()) void native<string>('import').then(parse).catch(e => setError(e.message));
          else file.current?.click();
        }}><FolderOpen />Elegir archivo JSON</button>
        <textarea aria-label="Datos del perfil" placeholder="Pega aquí el JSON del perfil…" className="text-input" rows={5} value={text} maxLength={32768} onChange={e => set(e.target.value)} />
        {error && <p className="warning" role="alert">{error}</p>}
        <button className="button primary" disabled={!text.trim()} onClick={() => parse(text)}><ClipboardPaste />Revisar JSON</button>
      </> : <>
        <div className="game-option"><GameIcon game={parsed.game} /><span><strong>{parsed.game.name}</strong><small>{parsed.game.pkg === general.pkg ? 'Sin paquete asociado' : parsed.game.pkg}</small></span></div>
        <p>{details(parsed.config)}<br />{parsed.config.curve} · {parsed.config.keys.length} teclas · {parsed.config.performance.modules.length} plugins</p>
        {parsed.config.performance.modules.length>0 && <p className="note">Los plugins importados quedarán desactivados hasta que los revises.</p>}
        <p className="note">Se guardará en el perfil indicado. Si ya tenía ajustes, la versión previa estará disponible en «Deshacer».</p>
        <div className="action-row end"><button className="button secondary" onClick={() => setParsed(null)}>Volver</button><button className="button primary" onClick={() => { store.edit({...parsed.config,performance:{...parsed.config.performance,modules:parsed.config.performance.modules.map(module=>({...module,enabled:false}))}},parsed.game,true); close(); }}><Check />Importar perfil</button></div>
      </>}
    </div>
  </Dialog>;
}
export function Profiles({ store, manage, add, reset, notice, inline = false }: { store: Store; manage: () => void; add: () => void; reset: () => void; notice: (s:string) => void; inline?: boolean }) {
  const [dialog, show] = useState('');
  const [query, search] = useState('');
  const [removing, setRemoving] = useState(false);
  const { row, state } = store;
  const active = row.game.pkg;
  const matches = new Set(filterCatalog(query,store.list.map(r => r.game)).map(g => g.pkg));
  const detected = store.installed.some(g => g.pkg === active);
  const waiting = state.phase === 'pending';
  return <div className={inline ? 'library' : 'subpage library'}>
    {!inline && <div className="section-title"><div><div className="kicker">Biblioteca</div><h1>Perfiles por juego</h1></div></div>}
    <div className="dashboard profiles-grid">
      <section className="card profile-list"><Heading icon={Gamepad2} action={<button className="text-button" onClick={add}><Plus size={16}/>Añadir juego</button>}>Mis perfiles</Heading>
        {store.list.length > 4 && <label className="library-search"><Search size={17}/><input placeholder="Filtrar por nombre o paquete" aria-label="Filtrar biblioteca" value={query} onChange={e => search(e.target.value)} /></label>}
        <div className="games-list">{store.list.filter(r => matches.has(r.game.pkg)).map(record => {
          const on = record.game.pkg === active;
          return <button key={record.game.pkg} className="game-option" aria-pressed={on} onClick={() => store.select(record.game.pkg)}><GameIcon game={record.game} />
            <span><strong>{record.game.name}</strong><small>{record.game.pkg === general.pkg ? 'Para cualquier juego' : record.game.pkg}</small><small>{details(record.config)}</small></span><RadioMark on={on} /></button>;
        })}</div>
        {!matches.size && <p className="note">No hay perfiles con ese nombre.</p>}
        <button className="button primary full" onClick={manage}>Editar perfil<ArrowRight /></button>
        {store.list.length === 1 && <div className="library-hint"><Copy size={17} /><p>Usa el perfil general o <button className="text-button" onClick={add}>añade un juego</button> para guardar ajustes y teclas por separado.</p></div>}
      </section>
      <section className="card profile-tools"><Heading icon={FileJson}>Perfil seleccionado</Heading>
        <h3>{row.game.name}</h3>
        <Field title={row.revision ? `Versión ${row.revision}` : 'Sin cambios'}><WriteLabel row={row} state={state} /></Field>
        <p className="note">{isAndroid() ? 'Guardado local en este teléfono.' : 'Tus perfiles se guardan en tu sesión de navegador.'} Usa el JSON para llevarlos a otro dispositivo.</p>
        {(!row.revision || state.phase === 'failed') && <button className="list-action" disabled={waiting} onClick={() => { if (state.phase === 'failed') void store.retry(); else store.edit(row.config, row.game, true); }}><Save />Guardar perfil</button>}
        <button className="list-action" onClick={() => show('import')}><Upload />Importar perfil<ChevronRight /></button>
        <button className="list-action" onClick={() => void downloadProfile(row).then(() => notice('Perfil exportado')).catch(e => notice(e.message))}><Download />Exportar JSON</button>
        <button className="list-action" disabled={!row.canRollback || ['pending','failed'].includes(state.phase)} onClick={() => show('undo')}><History />Deshacer último guardado</button>
        <button className="list-action" disabled={waiting} onClick={reset}><RotateCcw />Restablecer perfil</button>
        {active !== general.pkg && !detected && <button className="list-action danger" disabled={waiting} onClick={() => show('remove')}><Trash2 />Eliminar perfil</button>}
        {detected && <button className="list-action" onClick={manage}><SlidersHorizontal />Calibrar este juego</button>}
      </section>
    </div>
    {dialog === 'import' && <ImportDialog store={store} close={() => show('')} />}
    {dialog === 'undo' && <Dialog title="Deshacer último guardado" icon={History} onClose={() => show('')}><div className="dialog-body form-stack"><p>¿Restaurar los valores y las teclas anteriores de «{row.game.name}»? No se cambiarán los demás juegos.</p><div className="action-row end"><button className="button secondary" onClick={() => show('')}>Cancelar</button><button className="button primary" onClick={() => { void store.undo(); show(''); }}>Deshacer</button></div></div></Dialog>}
    {dialog === 'remove' && <Dialog title="Eliminar perfil" icon={Trash2} onClose={() => show('')}><div className="dialog-body form-stack"><p>¿Eliminar la configuración y las teclas de «{row.game.name}»? No se desinstalará el juego. Esta acción no se puede deshacer.</p><div className="action-row end"><button className="button secondary" disabled={removing} onClick={() => show('')}>Cancelar</button><button className="button primary" disabled={removing} onClick={async () => { setRemoving(true); const ok = await store.remove(row); setRemoving(false); show(''); if (ok) { search(''); notice('Perfil eliminado'); } }}>Eliminar</button></div></div></Dialog>}
  </div>;
}
