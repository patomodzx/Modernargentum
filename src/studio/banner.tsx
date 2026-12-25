import { useEffect, useRef, useState, type ReactNode } from 'react';
import { Check, ImagePlus, Image as Photo, Pause, Play, RotateCcw } from 'lucide-react';
import { labels, loadBanner, picture, saveBanner, videoKey, type Section } from '../lib/banner';
import type { Appearance } from './appearance';
import { Dialog } from './controls';

export function Banner({section,appearance,children,edit,openModal,updated}: {
  section:Section; appearance:Appearance; children:ReactNode; edit:()=>void; openModal:boolean; updated:number;
}) {
  const [custom,setCustom] = useState('');
  const video=useRef<HTMLVideoElement>(null);
  const { prefs, update, reduced }=appearance;
  const paused=prefs.pause || reduced || prefs.calm;
  const key=videoKey(section);
  useEffect(()=>{
    const t=setTimeout(()=>setCustom(loadBanner(section)),0);
    return ()=>clearTimeout(t);
  },[section,updated]);
  useEffect(()=>{
    const el=video.current;
    if (!el || custom) return;
    let visible=true;
    const run=()=>{
      if (paused || openModal || document.hidden || !visible) el.pause();
      else {el.muted=true;void el.play().catch(()=>{});}
    };
    const watch=new IntersectionObserver(([entry])=>{visible=entry.isIntersecting;run();});
    watch.observe(el);run();document.addEventListener('visibilitychange',run);
    return ()=>{el.pause();watch.disconnect();document.removeEventListener('visibilitychange',run);};
  },[key,custom,paused,openModal]);
  return <section className={'banner banner-'+section+(custom?' personal':'')} aria-label={'Banner de '+labels[section]}>
    <div className="banner-media" aria-hidden="true" style={{backgroundImage:`url("${custom || '/banners/'+key+'.jpg'}")`,filter:`saturate(${prefs.saturation}%)`}}>
      {!custom && !paused && <video ref={video} key={key} playsInline loop muted autoPlay disablePictureInPicture preload="auto" poster={`/banners/${key}.jpg`} src={`/banners/${key}.mp4`} />}
    </div>
    <div className="banner-content">{children}</div>
    <div className="banner-controls">
      {!custom && !reduced && !prefs.calm && <button title={paused?'Reproducir videos':'Pausar videos'} aria-label={paused?'Reproducir videos':'Pausar videos'} onClick={()=>update({pause:!prefs.pause})}>{paused?<Play size={15} fill="currentColor"/>:<Pause size={15} fill="currentColor"/>}</button>}
      <button title="Cambiar banner" aria-label="Cambiar banner" onClick={edit}><Photo size={17}/></button>
    </div>
  </section>;
}

export function EditBanner({ section, close, done }: {section:Section; close:()=>void; done:()=>void}) {
  const [draft,change]=useState(()=>loadBanner(section));
  const input=useRef<HTMLInputElement>(null);
  const [error,issue]=useState('');
  const [busy,wait]=useState(false);
  return <Dialog title={'Banner de '+labels[section]} icon={Photo} onClose={close}>
    <div className="dialog-body form-stack">
      <div className="banner-preview" style={{backgroundImage:`url("${draft || '/banners/'+ videoKey(section)+'.jpg'}")`}} />
      <p className="note">El cambio solo afecta a esta sección en este dispositivo. Puedes restaurar tu video original cuando quieras.</p>
      <input ref={input} hidden type="file" accept="image/jpeg,image/png,image/webp" aria-label="Imagen del banner" onChange={async e=>{
        const f=e.target.files?.[0]; if (!f) return;
        e.target.value='';wait(true);issue('');
        try { change(await picture(f)); } catch(e) {issue(e instanceof Error?e.message:'No se pudo leer esa imagen.');}
        finally {wait(false);}
      }}/>
      <button className="button secondary" disabled={busy} onClick={()=>input.current?.click()}><ImagePlus />Elegir imagen</button>
      <button className="button secondary" disabled={busy || !draft} onClick={()=>{change('');issue('');}}><RotateCcw />Restaurar video original</button>
      {error && <p className="warning" role="alert">{error}</p>}
      <button className="button primary" disabled={busy} onClick={()=>{try {saveBanner(section,draft);done();}catch(e){issue(e instanceof Error?e.message:'No se pudo guardar');}}}><Check/>Guardar banner</button>
    </div>
  </Dialog>;
}
