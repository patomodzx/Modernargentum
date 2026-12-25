import { useEffect, useState } from 'react';

export type Hardware = { os:string; browser:string; ram:number|null; cores:number|null; size:string; density:number; points:number };
export function useHardware() {
  const [hardware,set] = useState<Hardware|null>(null);
  useEffect(()=>{
    const update=()=>{
      const agent=navigator.userAgent;
      const os=/Android/.test(agent)?'Android':/iPhone|iPad/.test(agent)?'iOS':/Windows/.test(agent)?'Windows':/CrOS/.test(agent)?'ChromeOS':/Macintosh|Mac OS X/.test(agent)?(navigator.maxTouchPoints>1?'iPadOS':'macOS'):/Linux/.test(agent)?'Linux':'Web';
      const browser=/Edg/.test(agent)?'Edge':/Firefox|FxiOS/.test(agent)?'Firefox':/Chrome|CriOS/.test(agent)?'Chrome':/Safari/.test(agent)?'Safari':'Navegador';
      const memory=(navigator as Navigator & {deviceMemory?:number}).deviceMemory;
      const dpr=window.devicePixelRatio || 1;
      set({os,browser,ram:memory || null,cores:navigator.hardwareConcurrency || null,points:navigator.maxTouchPoints || 0,
        size:`${Math.round(screen.width*dpr)} × ${Math.round(screen.height*dpr)}`, density:+dpr.toFixed(2)});
    };
    update();window.addEventListener('resize',update);
    return ()=>window.removeEventListener('resize',update);
  },[]);
  return hardware;
}

export type LiveData = { cadence:number[]; times:number[]; ping:number[]; frames:number|null; frameTime:number|null; latency:number|null };
const empty: LiveData = { cadence:[], times:[], ping:[], frames:null, frameTime:null, latency:null };
/** Keep traces short and in memory. Samples are from this page only, never synthesized. */
export function useLive(active:boolean,network:boolean) {
  const [data,set]=useState<LiveData>(empty);
  useEffect(()=>{
    if (!active) return;
    let gone=false, last=0, id=0, time=0, count=0, firstBatch=0;
    let pending: ReturnType<typeof setTimeout> | undefined;
    let controller:AbortController|undefined;
    const samples:number[]=[];
    const frames=(current:number)=>{
      if (document.hidden || gone) return;
      if (last && current>last && current-last<1000) {
        const dt=current-last;
        samples.push(dt);count++;time+=dt;
        if(samples.length>96) samples.shift();
        if(time>=520 || (count===6 && samples.length===6)) {
          const fps=Math.round(1000*count/time);
          const cadence = samples.slice(-56).map((_,i,arr)=>{
            const part=arr.slice(Math.max(0,i-2),i+1);return 1000*part.length/part.reduce((s,v)=>s+v,0);
          });
          const times=samples.slice(-56);
          const frameTime=+(time/count).toFixed(1);
          set(old=>({...old,cadence,times,frames:fps,frameTime}));
          time=0;count=0;
        }
      }
      last=current;
      id=requestAnimationFrame(frames);
    };
    const roundTrip=async()=>{
      if(gone || !network || document.hidden) return;
      const started=performance.now();
      const request=new AbortController();controller=request;
      const cancel=setTimeout(()=>request.abort(),3600);
      try{
        const r=await fetch('/api/pulse',{cache:'no-store',signal:request.signal});
        if(!r.ok) throw Error();
        const t=+(performance.now()-started).toFixed(2);
        if(!gone && !document.hidden) set(old=>({...old,latency:Math.round(t),ping:[...old.ping,t].slice(-28)}));
      } catch { if(!gone && !document.hidden) set(old=>({...old,latency:null})); }
      finally {clearTimeout(cancel);}
      if(!gone && !document.hidden && controller===request) pending=setTimeout(roundTrip,++firstBatch<4?520:3600);
    };
    const run=()=>{
      clearTimeout(pending);controller?.abort();cancelAnimationFrame(id);time=0;count=0;last=0;
      if(!document.hidden && !gone){id=requestAnimationFrame(frames);void roundTrip();}
    };
    run();document.addEventListener('visibilitychange',run);
    return ()=>{gone=true;clearTimeout(pending);controller?.abort();cancelAnimationFrame(id);document.removeEventListener('visibilitychange',run);};
  },[active,network]);
  return !active ? empty : network ? data : {...data,latency:null,ping:[]};
}

