import type { Pace } from '../lib/performance';
import { z } from 'zod';
import { gameSchema, stored, type Mutation, type Saved } from '../lib/profile';

const bootSchema = z.object({
  rows: z.array(stored), games: z.array(gameSchema).default([]), pkg: z.string().default(''),
  screen: z.string().default('panel'),
  appearance: z.object({tint:z.number().int().min(0).max(5),oled:z.boolean(),large:z.boolean(),calm:z.boolean()}).optional(),
});
export type Boot = z.infer<typeof bootSchema>;
export type NetworkReport = {target:string; values:number[]; total:number; failed:number; mean?:number; jitter?:number; peak?:number};
export type Review = {label:string; ok:boolean; reason:string};
export type Metrics = {
  angleAvailable?:boolean;driver?:'default'|'native'|'angle';driverNote?:string;
  hardware?:string; model?:string; ramGb?:number; sdk?:number; availableHz?:number[];
  access?:boolean; popup?:boolean; policy?:boolean; level?:number; performanceBound?:boolean;
  activePkg?:string; activePreset?:string; sessionStatus?:string;pendingRestore?:boolean; edgeRunning?:boolean;
  side?:'left'|'right'; edgeY?:number; swipe?:boolean; bridgeMs?:number;health?:string;
  reports?:Pace[]; gameReading?:Pace & {current:number};frameSource?:string;
  records?: {at:number;message:string}[];network?:NetworkReport;
  display?: number; render?: number; ping?: number; temp?: number; battery?: number;
  ram?: number; cooldown?: number; mode?: string; running?: boolean; status?: string;
  writeMs?: number; bound?: boolean; auto?: boolean; supported?: boolean;
};
export type Message = { role: 'user' | 'model'; text: string; online?: boolean }; 
interface NativePort { post(id: number, action: string, json: string): void }
declare global {
  interface Window { AndroidLab?: NativePort; argentumBack?: () => void; }
}
let serial = 0;
export function isAndroid() { return typeof window !== 'undefined' && !!window.AndroidLab; }
export function native<T>(action: string, data: unknown = {}): Promise<T> {
  return new Promise<T>((resolve, reject) => {
    if (!window.AndroidLab) { reject(new Error('Solo disponible en Android')); return; }
    const id = ++serial;
    const name = `argentum:${id}`;
    function done(e: Event) {
      clearTimeout(timer);
      const { result, error } = (e as CustomEvent).detail;
      if (error) reject(new Error(error)); else resolve(result);
    }
    const timer = setTimeout(() => { window.removeEventListener(name, done); reject(new Error('Android no respondió.')); }, ['export', 'import','moduleFile','binary'].includes(action) ? 120000 : 25000);
    window.addEventListener(name, done, { once: true });
    window.AndroidLab.post(id, action, JSON.stringify(data));
  });
}
async function api<T>(path: string, data?: unknown, method?: string): Promise<T> {
  const res = await fetch(`/api/${path}`, {
    method: method || (data ? 'POST' : 'GET'), cache: 'no-store', keepalive: path === 'profiles' && !!data, headers: { 'Content-Type': 'application/json' },
    signal: AbortSignal.timeout(path === 'hugo' ? 23500 : 9000),
    ...(data ? { body: JSON.stringify(data) } : {}),
  });
  const body = await res.json().catch(() => null);
  if (!body) throw new Error('El servidor no respondió.');
  if (!res.ok) throw new Error(body?.error || 'El servidor no pudo completar la operación.');
  return body;
}
export async function boot(): Promise<Boot> {
  const data = isAndroid() ? await native('load') : { rows: await api('profiles') };
  return bootSchema.parse(data);
}
export async function persist(data: Mutation): Promise<Saved> {
  return stored.parse(isAndroid() ? await native('mutate', data) : await api('profiles', data));
}
export async function removeProfile(row: Saved) {
  const payload = { pkg:row.game.pkg, revision:row.revision };
  if (isAndroid()) return native('remove',payload);
  if (row.revision) return api('profiles', payload, 'DELETE');
}
// The native editor opens the existing chat. Only the web front end calls this HTTP path.
export async function checkAI() {
  return (await api<{ available:boolean }>('hugo')).available;
}
export async function consentAI(allow:boolean) { remember('online',allow?'yes':'no'); }
export async function askAI(messages: Message[], context: object) {
  const data = { messages: messages.filter(m => m.online).slice(-9).map(({role,text}) => ({role, text: text.slice(0, 2200) })), context };
  const answer = await api<{ text: string }>('hugo', data);
  if (typeof answer.text !== 'string') throw new Error('Respuesta incompleta');
  return answer.text;
}
export function remember(key: string, value: string) {
  try { localStorage.setItem('ar12.' + key, value); } catch { /* storage can be disabled */ }
}
export function recall(key: string) {
  try { return localStorage.getItem('ar12.' + key); } catch { return null; }
}
export async function downloadProfile(row: Saved) {
  const file = { format: 'argentum/1', game: row.game, config: row.config };
  if (isAndroid()) return native('export', file);
  const url = URL.createObjectURL(new Blob([JSON.stringify(file, null, 2)], { type: 'application/json' }));
  const a = document.createElement('a'); a.href = url; a.download = `Argentum-${row.game.pkg}.json`; a.click();
  setTimeout(() => URL.revokeObjectURL(url), 2000);
}

export async function deliver(kind:'plugin'|'card',bytes:Uint8Array,name:string) {
  if(isAndroid()) {
    let data='';
    for(let i=0;i<bytes.length;i+=4096)data+=String.fromCharCode(...bytes.slice(i,i+4096));
    await native('binary',{kind,file:btoa(data)});return;
  }
  const link=document.createElement('a');
  link.download=name;
  link.href=URL.createObjectURL(new Blob([new Uint8Array(bytes)],{type:kind==='card'?'image/png':'application/zip'}));
  link.click();setTimeout(()=>URL.revokeObjectURL(link.href),2000);
}
export async function routeTest():Promise<NetworkReport> {
  if (isAndroid()) return native<NetworkReport>('network');
  const times:number[]=[];
  for(let i=0;i<7;i++) {
    const start=performance.now();
    try {
      const response=await fetch('/api/pulse',{cache:'no-store',signal:AbortSignal.timeout(1500)});
      times.push(response.ok?Math.round(performance.now()-start):-1);
    }catch{times.push(-1);}
    if(i<6)await new Promise(r=>setTimeout(r,200));
  }
  const good=times.filter(t=>t>=0);
  const mean=(values:number[])=>values.length?Math.round(values.reduce((a,b)=>a+b,0)/values.length):undefined;
  return {values:times,target:'Servidor ARGENTUM · HTTP',failed:times.length-good.length,total:times.length,mean:mean(good),peak:good.length?Math.max(...good):undefined,jitter:mean(good.slice(1).map((v,i)=>Math.abs(v-good[i])))};
}
