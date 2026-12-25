import { z } from 'zod';

// The only operations a manifest can declare. No commands, file paths or executable payloads.
export const ratesHz = [0,60,90,120,144,165,240,-1] as const;
export const frameCaps = [0,30,40,45,60,90,120,144,-1] as const;
export const scales = [0,100,90,80,75,70,65,60,55,50] as const;
export const gameModes = ['auto','standard','performance','battery'] as const;
export const profiles = ['eco','balanced','speed','max'] as const;
export type Preset = typeof profiles[number];
export const presetNames:Record<Preset,string>={eco:'Ahorro',balanced:'Equilibrado',speed:'Rendimiento',max:'Máx. FPS'};
export const descriptions:Record<Preset,string>={eco:'Prioriza autonomía y el límite de 30 FPS.',balanced:'Respeta la resolución y el ritmo nativos.',speed:'Pide el máximo refresco y Game Mode de rendimiento.',max:'Modo patata: reduce la escala al 60 %, sin límite añadido.'};
export const labels={mode:'Game Mode',refresh:'Refresco',cap:'Límite de FPS',scale:'Escala de renderizado',power:'Desactivar ahorro',animation:'Animaciones',quiet:'Sin distracciones',light:'Segundo plano ligero',audio:'Ecualizador',volume:'Volumen multimedia',guard:'Evitar toques accidentales',meter:'Contador del juego',panel:'Panel de borde'};
export const audioNames=['Sin cambios','Pasos y disparos','Graves','Voces'] as const;
export const modeNames: Record<typeof gameModes[number],string> = {auto:'Sin cambios',standard:'Estándar',performance:'Rendimiento',battery:'Batería'};
const effect = z.strictObject({
  mode:z.enum(gameModes), refresh:z.literal(ratesHz), cap:z.literal(frameCaps), scale:z.literal(scales),
  power:z.boolean(),animation:z.enum(['native','half','off']), quiet:z.boolean(),light:z.boolean(),
  audio:z.literal([0,1,2,3]),volume:z.number().int().min(-1).max(100),guard:z.boolean(),meter:z.boolean(),panel:z.boolean(),
});
export type Effect=z.infer<typeof effect>;
const line=(n:number)=>z.string().trim().min(1).max(n).regex(/^[^\u0000-\u001f<>]+$/u);
export const pluginFile=z.strictObject({
  format:z.literal('argentum.plugin/1'), id:z.string().regex(/^[a-zA-Z][a-zA-Z0-9_.-]{1,50}$/),
  name:line(42), author:line(38), version:line(20), description:line(160),
  settings:effect.partial().refine(s=>Object.keys(s).length>0),
});
export type ModuleFile=z.infer<typeof pluginFile>;
export const pluginEntry = z.strictObject({enabled:z.boolean(), file:pluginFile});
export type Plugin=z.infer<typeof pluginEntry>;
export const powerSchema=effect.extend({
  preset:z.enum(profiles),orientation:z.enum(['any','landscape','portrait']),
  byBattery:z.boolean(),lowAt:z.number().int().min(10).max(40),charging:z.enum(['same','speed','max']),
  modules:z.array(pluginEntry).max(8).refine(v=>new Set(v.map(x=>x.file.id)).size===v.length),
});
export type Power=z.infer<typeof powerSchema>;
export const performanceDefaults:Power={preset:'balanced',mode:'auto',refresh:0,cap:0,scale:0,power:false,animation:'native',quiet:false,light:true,audio:0,volume:-1,guard:true,meter:false,panel:true,orientation:'any',byBattery:false,lowAt:20,charging:'same',modules:[]};
export const performanceChoices:Record<Preset,Partial<Effect>>={
  eco:{mode:'battery',refresh:60,cap:30,scale:0,power:false,animation:'half',light:true},
  balanced:{mode:'auto',refresh:0,cap:0,scale:0,power:false,animation:'native',light:true},
  speed:{mode:'performance',refresh:-1,cap:0,scale:0,power:true,animation:'half',light:true},
  max:{mode:'performance',refresh:-1,cap:-1,scale:60,power:true,animation:'off',light:true},
};
export function presetFor(current:Power,preset:Preset):Power {
  return {...current, ...performanceChoices[preset],preset};
}
export function activePower(current:Power):Power {
  return current.modules.reduce((p,plugin)=> plugin.enabled ? {...p,...plugin.file.settings} : p,current);
}
export function changes(settings:Partial<Effect>) {
  return Object.entries(settings).map(([k,v])=>{
    let value = String(v);
    if(typeof v==='boolean')value=v?'Sí':'No';
    if(k==='refresh') value=v===-1?'Máximo compatible':v===0?'Automático':`${v} Hz`;
    if(k==='cap') value=v===-1?'Sin límite añadido':v===0?'Automático':`${v} FPS`;
    if(k==='scale') value=v?`${v} %`:'Original';
    if(k==='volume') value=v===-1?'Sin cambios':`${v} %`;
    if(k==='audio') value=audioNames[Number(v)];
    if(k==='mode') value=modeNames[v as Effect['mode']];
    if(k==='animation') value=v==='off'?'Apagadas':v==='half'?'0.5×':'Sin cambios';
    return [labels[k as keyof Effect],value];
  });
}
export const bundles: ModuleFile[] = [
  {format:'argentum.plugin/1',id:'arg.focus',name:'Concentración',author:'Team ModzX',version:'1.0',description:'Silencia interrupciones con permiso, simplifica el panel y evita aperturas por toque.', settings:{quiet:true,guard:true,light:true}},
  {format:'argentum.plugin/1',id:'arg.audio',name:'Audio competitivo',author:'Team ModzX',version:'1.0',description:'Prioriza pasos y disparos sin subir el volumen por encima de tu ajuste.',settings:{audio:1,quiet:true}},
  {format:'argentum.plugin/1',id:'arg.frame',name:'Ritmo estable',author:'Team ModzX',version:'1.0',description:'Solicita 60 Hz y limita a 60 FPS si el juego lo permite. Activa el contador.',settings:{refresh:60,cap:60,meter:true}},
  {format:'argentum.plugin/1',id:'arg.light',name:'Carga mínima',author:'Team ModzX',version:'1.0',description:'Solicita una escala del 70 % y reduce las animaciones y el trabajo de ARGENTUM.',settings:{scale:70,animation:'off',light:true}},
];
export const grips = [
  { name:'2 dedos',mx:1.3,my:1.5,lift:20,corner:10,gesture:'Equilibrado',curve:'Lineal 1:1' },
  { name:'3–4 dedos',mx:1.65,my:2.05,lift:35,corner:25,gesture:'Quick Swipe',curve:'Rampa cinética' },
  { name:'Arrastre largo',mx:1.05,my:1.45,lift:30,corner:0,gesture:'Equilibrado',curve:'Precisión' },
  { name:'Giroscopio',mx:.8,my:.9,lift:5,corner:0,gesture:'Equilibrado',curve:'Precisión' },
] as const;
export const graphicsFields=powerSchema.pick({preset:true,mode:true,refresh:true,cap:true,scale:true,animation:true});
export type Graphics=z.infer<typeof graphicsFields>;
export const graphicsCode=graphicsFields.extend({format:z.literal('argentum.preset/1')});
export function presetCode(config:Graphics){return JSON.stringify(graphicsCode.parse({...config,format:'argentum.preset/1'}));}
export function graphicsOf(plan:Power):Graphics {
  const {preset,mode,refresh,cap,scale,animation}=activePower(plan);
  return {preset,mode,refresh,cap,scale,animation};
}
export type Pace={device?:string;title?:string;ram?:number;hz?:number;chip?:string;graphics?:Graphics;confirmed?:boolean;fps:number;median:number; low:number|null; rare:number|null; peak:number;stutters:number;count:number;series:number[];time:number;source:string;mode:string; date:number; pkg?:string};
export function pacing(frames:number[],mode:string,source='Interfaz web'):Pace|null {
  const dt=frames.filter(t=>Number.isFinite(t)&&t>0);
  if(dt.length<4)return null;
  const ordered=[...dt].sort((a,b)=>a-b);
  const mean=(data:number[])=>data.reduce((n,x)=>n+x,0)/data.length;
  const low=(min:number)=>dt.length<min?null:Math.round(1000/mean(ordered.slice(-Math.ceil(ordered.length/min))));
  const median=ordered[Math.floor(dt.length/2)];
  const stride=Math.ceil(dt.length/72);
  const series:number[]=[];
  for(let i=0;i<dt.length;i+=stride) series.push(+Math.max(...dt.slice(i,i+stride)).toFixed(2));
  return {fps:Math.round(1000/mean(dt)),median:+median.toFixed(2),low:low(100),rare:low(1000),peak:+ordered[ordered.length-1].toFixed(2),stutters:dt.filter(t=>t>median*1.5).length,count:dt.length,series,time:Math.round(mean(dt)*dt.length),source,mode,date:Date.now()};
}
