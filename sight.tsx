import { useState } from 'react';
import { Crosshair, Expand, RotateCcw, Settings2 } from 'lucide-react';
import { z } from 'zod';
import { Dialog, Field, Heading, IconButton, Slider, Switch } from './controls';
import { recall, remember } from './platform';

const styles = ['Cruz','Punto','Círculo','Cruz + punto','En T','Esquinas'];
const palette = ['#54efa4','#fb6269','#ffffff','#ad78ff','#57d5ff','#ffca54'];
const styleSchema=z.strictObject({
  shape:z.number().int().min(0).max(5),color:z.enum(['#54efa4','#fb6269','#ffffff','#ad78ff','#57d5ff','#ffca54']),
  size:z.number().min(8).max(70),thickness:z.number().min(1).max(8),gap:z.number().min(0).max(22),opacity:z.number().min(20).max(100),
  x:z.number().min(-90).max(90),y:z.number().min(-90).max(90),outline:z.boolean(),
});
type Sight=z.infer<typeof styleSchema>;
const base:Sight={shape:0,color:'#54efa4',size:30,thickness:3,gap:6,opacity:95,x:0,y:0,outline:true};
function Mark({s}:{s:Sight}) {
  function parts(extra:number) {
    const {shape:i,thickness:w,gap:g,size:n}=s;
    const gap=Math.min(n-1,g+(i===3?w:0));
    return <g stroke={extra?'black':s.color} strokeWidth={w+extra} fill="none" strokeLinecap="round" strokeLinejoin="round">
      {(i===0||i===3||i===4) && <path d={`M-${n} 0H-${gap}M${n} 0H${gap}M0 ${n}V${gap}${i!==4?'M0 -'+n+'V-'+gap:''}`}/>}
      {(i===1||i===3) && <circle r={w*(i===1?1.6:1.1)+extra*.5} fill={extra?'black':s.color} stroke="none"/>}
      {i===2 && <circle r={n*.6}/>}
      {i===5 && [0,90,180,270].map(a=><path key={a} transform={`rotate(${a})`} d={`M${n*.5} ${n}H${n}V${n*.5}`}/>)}
    </g>;
  }
  return <div className="sight-surface grid-bg"><svg style={{opacity:s.opacity/100,left:(50+s.x*.32)+'%',top:(50+s.y*.32)+'%'}} viewBox="-80 -80 160 160" aria-label="Vista previa de la mira">{s.outline && parts(2.5)}{parts(0)}</svg></div>;
}
export function SightPage({pkg}:{pkg:string}) {
  const key='sight.'+pkg;
  const [s,set]=useState<Sight>(()=>{try{return styleSchema.parse(JSON.parse(recall(key)||'null'));}catch{return base;}});
  const [full,expand]=useState(false);
  function change(patch:Partial<Sight>) { const next={...s,...patch};set(next);remember(key,JSON.stringify(next)); }
  return <div className="section-grid">
    <section className="card grouped">
      <Heading icon={Crosshair} action={<IconButton icon={Expand} label="Ampliar mira" onClick={()=>expand(true)}/>}>Mira</Heading>
      <Mark s={s}/>
      <div className="sight-styles">{styles.map((text,shape)=><button key={text} aria-pressed={s.shape===shape} onClick={()=>change({shape})}>{text}</button>)}</div>
      <p className="note">Vista previa local para este perfil. No se superpone a otras apps ni se incluye en el JSON táctil. En Android, usa la mira original en Juegos → Mira.</p>
    </section>
    <section className="card sight-controls"><Heading icon={Settings2} action={<IconButton label="Restablecer mira" icon={RotateCcw} onClick={()=>change(base)}/>}>Estilo y posición</Heading>
      <div className="sight-colors">{palette.map((c,i)=><button key={c} style={{background:c}} aria-pressed={s.color===c} aria-label={['Verde','Rojo','Blanco','Violeta','Cian','Amarillo'][i]} onClick={()=>change({color:c as Sight['color']})}/>)}</div>
      {([['size','Tamaño',8,70],['thickness','Grosor',1,8],['gap','Hueco central',0,22],['opacity','Opacidad',20,100],['x','Horizontal',-90,90],['y','Vertical',-90,90]] as const).map(([k,name,min,max])=><Slider plain key={k} label={name} value={s[k]} min={min} max={max} suffix={k==='opacity'?'%':' px'} onChange={v=>change({[k]:v})}/>)}
      <Field title="Contorno negro"><Switch label="Contorno negro" on={s.outline} set={outline=>change({outline})}/></Field>
    </section>
    {full && <Dialog title="Vista previa" icon={Crosshair} onClose={()=>expand(false)} className="map-expanded"><Mark s={s}/></Dialog>}
  </div>;
}
