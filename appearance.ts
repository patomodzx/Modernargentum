import { useCallback, useEffect, useState } from 'react';
import { recall, remember } from './platform';

export const colors = [
  ['Violeta', '#9761ff'], ['Menta', '#39d9a8'], ['Plata', '#b2b9cb'],
  ['Azul', '#5da2ff'], ['Coral', '#ff7b80'], ['Ámbar', '#feb657'],
] as const;
export type Preferences = {
  username:string; tint:number; oled:boolean; large:boolean; calm:boolean; pause:boolean;
  monitor:boolean; network:boolean; enhanced:boolean; saturation:number;
};
export const defaults:Preferences = {
  username:'',tint:0,oled:false,large:false,calm:false,pause:false,monitor:true,network:true,enhanced:false,saturation:100,
};
function read():Preferences {
  const result = {...defaults};
  try {
    const raw = JSON.parse(recall('style13') || '{}');
    if (typeof raw?.username === 'string') result.username = raw.username.slice(0,24);
    if (Number.isInteger(raw?.tint) && colors[raw.tint]) result.tint=raw.tint;
    if (Number.isFinite(raw?.saturation)) result.saturation = Math.min(160,Math.max(0,raw.saturation));
    for (const k of ['oled','large','pause','monitor','network','enhanced'] as const) if (typeof raw?.[k] === 'boolean') result[k] = raw[k];
  } catch { /* use valid defaults */ }
  result.calm=recall('calm') === '1';
  return result;
}
export function useAppearance() {
  const [prefs, set] = useState<Preferences>(defaults);
  const [reduced,reduce] = useState(false);
  const update = useCallback((patch:Partial<Preferences>)=>{
    const next = {...read(), ...patch};
    remember('style13',JSON.stringify(next));
    if (patch.calm !== undefined) remember('calm',patch.calm?'1':'0');
    set(next);
  },[]);
  useEffect(()=>{
    const query=window.matchMedia('(prefers-reduced-motion:reduce)');
    const refresh=()=>{set(read());reduce(query.matches);};
    const id=setTimeout(refresh,0);
    query.addEventListener('change',refresh);
    window.addEventListener('argentum:look',refresh);
    window.addEventListener('storage',refresh);
    return ()=>{clearTimeout(id);query.removeEventListener('change',refresh);window.removeEventListener('argentum:look',refresh);window.removeEventListener('storage',refresh);};
  },[]);
  useEffect(()=>{
    const r=document.documentElement;
    r.dataset.tint=String(prefs.tint);
    r.classList.toggle('calm',prefs.calm || reduced);
    r.classList.toggle('black',prefs.oled);
    r.classList.toggle('large-type',prefs.large);
  },[prefs,reduced]);
  return {prefs,update,reduced};
}
export type Appearance = ReturnType<typeof useAppearance>;
