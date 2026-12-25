import { useEffect, useRef, useState, type PointerEvent as ReactPointer } from 'react';
import { Check, Crosshair, ImagePlus, ImageOff, Keyboard, LayoutGrid, Maximize, MousePointerClick, Pencil, Play, Plus, RotateCcw, Trash2, X } from 'lucide-react';
import { bindingSchema, defaultKeys, inputKey, limit, type Binding } from '../lib/profile';
import { Dialog, Heading, IconButton, RadioMark, Slider } from './controls';
import type { Store } from './use-profiles';

import { layouts } from '../lib/key-layouts';

const templates = layouts(defaultKeys);
const options = [...'ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789', 'Space', 'Enter', 'Shift', 'Tab', 'Alt', 'Ctrl', '↑', '→', '↓', '←'];
const names: Record<string,string> = { ' ': 'Space', Control: 'Ctrl', ArrowUp:'↑', ArrowDown:'↓', ArrowLeft:'←', ArrowRight:'→' };
function identify(e: KeyboardEvent) { return names[e.key] || (e.key.length === 1 ? e.key.toUpperCase() : e.key); }
const create = { key: '', label: '', x: .5, y: .35 };
export function Keymap({ store, notice }: { store: Store; notice: (s: string) => void }) {
  const { keys } = store.row.config;
  const [editing, setEditing] = useState<null | { index: number; value: Binding }>(null);
  const [chosen, select] = useState(0);
  const [pressed, press] = useState<string[]>([]);
  const [testing, test] = useState(false);
  const [expanded, expand] = useState(false);
  const [reference, setReference] = useState<{ url: string; aspect: number } | null>(null);
  const chooser = useRef<HTMLInputElement>(null);
  useEffect(() => () => { if (reference) URL.revokeObjectURL(reference.url); }, [reference]);
  async function loadReference(file?: File) {
    if (!file) return;
    if (!['image/jpeg','image/png','image/webp'].includes(file.type) || file.size > 6 * 1024 * 1024) {
      return notice('Elige una captura JPG, PNG o WebP de hasta 6 MB.');
    }
    const url = URL.createObjectURL(file);
    try {
      const image = new Image(); image.src = url;
      await image.decode();
      if (!image.naturalHeight || image.naturalWidth*image.naturalHeight > 16777216) throw Error();
      const aspect = image.naturalWidth / image.naturalHeight;
      if (aspect < 1 || aspect > 3.2) { URL.revokeObjectURL(url); return notice('Usa una captura en horizontal para alinear las teclas.'); }
      setReference({ url, aspect });
    } catch { URL.revokeObjectURL(url); notice('No se pudo cargar la imagen. Elige otra captura.'); }
  }
  const [last, setLast] = useState('');
  const [preset, setPreset] = useState(-1);
  const [restore, reset] = useState(false);
  const [listen, setListen] = useState(false);
  const [error, setError] = useState('');
  const dragging = useRef<{ pointer: number; index: number } | null>(null);
  const board = useRef<HTMLDivElement>(null);
  const selected = keys[chosen];
  useEffect(() => {
    if (!testing && !listen) return;
    const down = (e: KeyboardEvent) => {
      if (document.querySelector('dialog[open]:not(.map-expanded)') && !listen) return;
      if (e.key === 'Escape') { test(false); setListen(false); return; }
      const key = identify(e);
      if (!inputKey.safeParse(key).success || e.metaKey) return;
      if (listen) {
        e.preventDefault(); setEditing(old => old && { ...old, value: { ...old.value, key } });
        setListen(false); setError('');
      } else {
        const action = keys.find(b => b.key === key);
        if (!action || e.altKey || e.ctrlKey) return;
        e.preventDefault(); press(p => [...new Set([...p, key])]); setLast(action.label);
      }
    };
    const up = (e: KeyboardEvent) => press(p => p.filter(k => k !== identify(e)));
    const clear = () => press([]);
    window.addEventListener('keydown', down); window.addEventListener('keyup', up); window.addEventListener('blur', clear);
    return () => { window.removeEventListener('keydown', down); window.removeEventListener('keyup', up); window.removeEventListener('blur', clear); };
  }, [listen, testing, keys]);
  const close = () => { setEditing(null); setListen(false); setError(''); };
  const update = (index: number, patch: Partial<Binding>) => store.edit({ keys: keys.map((b,i) => index === i ? { ...b, ...patch } : b) });
  const remove = (index: number) => { store.edit({ keys: keys.filter((_,i) => index !== i) }); select(0); };
  const move = (e: ReactPointer) => {
    const d = dragging.current;
    if (!d || d.pointer !== e.pointerId) return;
    const rect = board.current!.getBoundingClientRect();
    update(d.index, { x: +limit((e.clientX-rect.left)/rect.width, .065,.935).toFixed(3), y: +limit((e.clientY-rect.top)/rect.height, .1,.9).toFixed(3) });
  };
  const release = (e: ReactPointer) => {
    if (dragging.current?.pointer === e.pointerId) dragging.current = null;
    if (testing) { const name = e.currentTarget.textContent; press(old => old.filter(k => k !== name)); }
  };
  const submit = () => {
    if (!editing) return;
    const valid = bindingSchema.safeParse(editing.value);
    if (!valid.success) return setError('Elige una tecla y escribe una acción de 1 a 24 caracteres.');
    if (keys.some((b,i) => b.key === valid.data.key && editing.index !== i)) return setError('Esta tecla ya está asignada. Elige otra.');
    if (editing.index === -1) { store.edit({ keys: [...keys, valid.data] }); select(keys.length); }
    else { update(editing.index, valid.data); select(editing.index); }
    close();
  };
  const aspect = reference?.aspect ?? 16/9;
  const diagram = <>
        <div className={'key-board grid-bg' + (reference ? ' with-cover' : '')} ref={board}
          style={{aspectRatio: String(aspect)}} role="group" aria-label="Posiciones de teclas">
          {reference && <div className="map-reference" style={{backgroundImage:`url("${reference.url}")`}} />}
          <Crosshair className="map-focus" />
          {keys.map((b, i) => <button key={b.key} className={'key' + (chosen === i && !testing ? ' chosen' : '') + (pressed.includes(b.key) ? ' pressed' : '')} style={{ left: (b.x*100)+'%', top: (b.y*100)+'%' }} aria-label={b.key+' '+b.label}
            onPointerDown={e => {
              e.preventDefault(); e.currentTarget.setPointerCapture(e.pointerId);
              if (testing) { press(old => [...old, b.key]); setLast(b.label); }
              else { select(i); dragging.current = { pointer:e.pointerId, index:i }; }
            }} onPointerMove={move} onPointerUp={release} onPointerCancel={release} onLostPointerCapture={release}
            onClick={() => { if (!testing) select(i); }} onDoubleClick={() => { if (!testing) setEditing({ index:i, value:b }); }}>{b.key}</button>)}
          {!keys.length && <div className="empty-hint">Añade una tecla para empezar</div>}
        </div>
        {testing ? <div className="map-feedback" aria-live="polite">{last ? <><Check size={18} /> {last}</> : 'Pulsa una tecla o toca su marcador.'}</div>
        : <><p className="copy">Arrastra los controles o selecciona uno para afinar su posición.</p>
        {selected && <div className="map-coords"><Slider plain min={6} max={94} label="Posición X" value={Math.round(selected.x*100)} onChange={v => update(chosen,{x:v/100})}/><Slider plain min={10} max={90} label="Posición Y" value={Math.round(selected.y*100)} onChange={v => update(chosen,{y:v/100})}/></div>}</>}
  </>;
  return <div className="subpage">
    <div className="section-title"><div><div className="kicker">{store.row.game.name}</div><h1>Editor de keymap</h1></div>
      <div className="action-row"><IconButton label="Restaurar teclas" disabled={testing} icon={RotateCcw} onClick={() => reset(true)} />
        <button className="button secondary" onClick={() => { test(!testing); setLast(''); press([]); }}>{testing ? <><X />Salir de prueba</> : <><Play />Probar</>}</button>
        {!testing && <button className="button primary" disabled={keys.length >= 12} onClick={() => setEditing({ index:-1, value: { ...create, key: options.find(o => !keys.some(k => k.key === o)) || '', x: .4 + (keys.length%5)*.06 } })}><Plus />Añadir tecla</button>}
      </div>
    </div>
    <div className="dashboard key-grid">
      <section className="card map-card">
        <Heading icon={MousePointerClick} action={<><span className="badge">{testing ? 'Prueba' : 'Edición'}</span><IconButton icon={Maximize} label="Ampliar distribución" onClick={() => expand(true)} /></>}>Distribución</Heading>
        <input type="file" ref={chooser} hidden accept="image/jpeg,image/png,image/webp" aria-label="Captura de referencia" onChange={e => { const f = e.target.files?.[0]; e.target.value=''; void loadReference(f); }} />
        {!expanded && diagram}
        <div className="key-buttons">
        <button className="text-button reference-button" disabled={testing} onClick={() => setPreset(0)}><LayoutGrid size={16}/>Plantillas</button>
        <button className="text-button reference-button" onClick={() => { if (reference) setReference(null); else chooser.current?.click(); }}>
          {reference ? <><ImageOff size={16}/>Quitar captura</> : <><ImagePlus size={16}/>Usar captura de referencia</>}
        </button>
        </div>
        {reference && <p className="note">La imagen es temporal. No se guarda ni se envía al servidor.</p>}
        <p className="note">El mapa se guarda para este juego. La prueba responde al teclado y al tacto dentro de ARGENTUM. No intercepta ni inyecta pulsaciones en otras apps.</p>
      </section>
      <section className="card bindings"><Heading icon={Keyboard} action={<small>{keys.length} / 12</small>}>Asignaciones</Heading>
        {keys.map((b,i) => <div key={b.key} className={'binding' + (i === chosen && !testing ? ' chosen' : '') + (pressed.includes(b.key) ? ' pressed' : '')}>
          <button disabled={testing} onClick={() => select(i)}><kbd>{b.key}</kbd><strong>{b.label}</strong></button>
          <IconButton icon={Pencil} disabled={testing} label={`Editar ${b.label}`} onClick={() => setEditing({ index:i, value:b })} />
          <IconButton icon={Trash2} disabled={testing} label={`Eliminar ${b.label}`} onClick={() => remove(i)} />
        </div>)}
        {!keys.length && <p className="copy">No hay asignaciones.</p>}
      </section>
    </div>
    {preset >= 0 && <Dialog title="Plantillas de keymap" onClose={()=>setPreset(-1)} icon={LayoutGrid}>
      <div className="dialog-body form-stack">
        <div className="template-map grid-bg" aria-label="Vista previa de plantilla">{templates[preset].keys.map(k=><kbd key={k.key} style={{left:k.x*100+'%',top:k.y*100+'%'}}>{k.key}</kbd>)}</div>
        <div className="template-list">{templates.map((layout,idx)=><button type="button" className="game-option" key={layout.title} aria-pressed={preset===idx} onClick={()=>setPreset(idx)}>
          <span className="template-name"><strong>{layout.title}</strong><small>{layout.note}</small></span><RadioMark on={preset===idx}/>
        </button>)}</div>
        <p className="note">Solo se reemplazarán las teclas de «{store.row.game.name}». Los otros ajustes no cambian.</p>
        <button className="button primary" onClick={()=>{store.edit({keys:templates[preset].keys});select(0);setPreset(-1);notice('Plantilla aplicada: '+templates[preset].title);}}>Usar plantilla</button>
      </div>
    </Dialog>}
    {expanded && <Dialog title={testing ? 'Prueba de teclas' : 'Ajustar posiciones'} onClose={() => expand(false)} className="map-expanded" icon={Keyboard}>
      <div className="dialog-body" style={{maxWidth:`calc((100dvh - ${testing ? 145 : 208}px) * ${aspect} + 48px)`}}>{diagram}</div>
    </Dialog>}
    {editing && <Dialog title={editing.index < 0 ? 'Añadir tecla' : 'Editar asignación'} icon={Keyboard} onClose={close}>
      <form className="dialog-body form-stack" onSubmit={e => { e.preventDefault(); submit(); }}>
        <label>Acción<input className="text-input" autoFocus maxLength={24} value={editing.value.label} placeholder="Ej. Saltar" onChange={e => { setError(''); setEditing({ ...editing, value: { ...editing.value, label:e.target.value } }); }} /></label>
        <label>Tecla<select className="text-input" value={editing.value.key} onChange={e => { setError(''); setEditing({ ...editing, value:{ ...editing.value, key:e.target.value } }); }}>{options.map(k => <option key={k}>{k}</option>)}</select></label>
        <button type="button" className="button secondary" onClick={() => setListen(!listen)}><Keyboard />{listen ? 'Pulsa una tecla…' : 'Detectar desde teclado'}</button>
        {error && <span className="warning" role="alert">{error}</span>}
        <button className="button primary" type="submit" disabled={listen}><Check />Guardar asignación</button>
      </form>
    </Dialog>}
    {restore && <Dialog title="Restaurar teclas" onClose={() => reset(false)}><div className="dialog-body form-stack"><p>Se reemplazarán las asignaciones de {store.row.game.name} por las predeterminadas.</p><button className="button primary" onClick={() => { store.edit({ keys: defaultKeys }); select(0); reset(false); notice('Keymap restaurado'); }}>Restaurar</button></div></Dialog>}
  </div>;
}
