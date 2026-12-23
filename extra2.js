"use strict";
/* ═══════════ ARGENTUM 2.3 · táctil ×100, modo automático, pantalla y sonido ═══════════ */
const m2s=m=>Math.max(0,Math.min(1000,Math.round(1000*Math.log10(Math.max(.1,Math.min(100,m))/.1)/3))),s2m=v=>{const m=.1*Math.pow(1000,v/1000);return m<10?Math.round(m*10)/10:Math.round(m)};
const fm=m=>"×"+(m<10?(+m).toFixed(1).replace(/\.0$/,""):Math.round(m));
let gsub="juegos";
const TC=()=>S.touch.cfg;
function touchSave(){clearTimeout(window.__tt);window.__tt=setTimeout(()=>call("touchSet",JSON.stringify(TC())),150)}
function slm(k,l,v,attr){return `<div class="sl"><div class="row"><span class="grow sub" style="margin:0">${l}</span><b id="${attr}-${k}">${fm(v)}</b></div><input type="range" data-${attr}="${k}" min="0" max="1000" value="${m2s(v)}" style="--p:${m2s(v)/10}%"></div>`}
function zoneSvg(c){const z=c.zone,r=z==="left"?[0,.5,0,1]:z==="all"?[0,1,0,1]:z==="custom"?[c.zx0,c.zx1,c.zy0,c.zy1]:[.5,1,0,1],W=220,H=100;
 return `<svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block"><rect x="1" y="1" width="${W-2}" height="${H-2}" rx="16" fill="#090A0D" stroke="var(--line)" stroke-width="2"/><rect x="${r[0]*W+4}" y="${r[2]*H+4}" width="${Math.max(6,(r[1]-r[0])*W-8)}" height="${Math.max(6,(r[3]-r[2])*H-8)}" rx="10" fill="var(--ac)" opacity=".28" stroke="var(--ac)" stroke-width="2" stroke-dasharray="5 4"/><text x="${W/2}" y="${H/2+4}" fill="#7D8090" font-size="11" text-anchor="middle" font-family="Inter">pantalla en horizontal</text></svg>`}
function tactilCard(){const T=S.touch,c=T.cfg,on=T.running,motor=S.mode!=="NONE";
 return `<div class="card"><div class="row"><div class="grow"><div class="h3">Multiplicador de sensibilidad</div><div class="sub">De ×0.1 a ×100, en X e Y por separado</div></div><span class="chip s" style="min-height:34px;padding:0 14px;font-size:12px;${on?"background:var(--ac-soft);border-color:var(--ac);color:var(--ac)":""}">${on?"Activo":"Detenido"}</span></div><div style="height:6px"></div>
 ${!T.available?`<div class="note">Este teléfono no tiene el motor táctil (procesador no soportado).</div>`:!motor?`<div class="note">Necesita el motor conectado (Shizuku, depuración inalámbrica o root). <button class="btn t s" data-act="connect" style="margin-top:8px">Conectar ahora</button></div>`:""}
 <div class="trow"><div class="grow"><b>Activar ahora</b><small>Toma la pantalla táctil y escala el movimiento de los dedos de la zona</small></div><button class="tg ${on?"on":""}" role="switch" data-act="touchTg"></button></div><div class="hr"></div>
 ${slm("mx","Horizontal (X)",c.mx,"tm")}${slm("my","Vertical (Y)",c.link?c.mx:c.my,"tm")}
 <div class="trow" style="padding:4px 0"><div class="grow"><b style="font-size:14px">Vincular X con Y</b></div><button class="tg ${c.link?"on":""}" role="switch" data-act="tlink"></button></div>
 <div class="chips c4" style="grid-template-columns:repeat(4,1fr)">${[1,2,3,6,10,25,50,100].map(m=>`<button class="chip ${Math.abs(c.mx-m)<.01?"on":""}" data-act="tpre" data-m="${m}">×${m}</button>`).join("")}</div>
 <div class="eyebrow" style="padding-left:2px">Zona donde se aplica</div><div style="margin-bottom:10px">${zoneSvg(c)}</div>
 <div class="chips c2">${[["right","Mitad derecha"],["left","Mitad izquierda"],["all","Toda la pantalla"],["custom","Personalizada"]].map(([k,n])=>`<button class="chip ${c.zone===k?"on":""}" data-act="tz" data-z="${k}">${n}</button>`).join("")}</div>
 ${c.zone==="custom"?`${[["zx0","Desde la izquierda"],["zx1","Hasta la derecha"],["zy0","Desde arriba"],["zy1","Hasta abajo"]].map(([k,n])=>`<div class="sl"><div class="row"><span class="grow sub" style="margin:0">${n}</span><b id="tz-${k}">${Math.round(c[k]*100)}%</b></div><input type="range" data-tz="${k}" min="0" max="100" value="${Math.round(c[k]*100)}" style="--p:${Math.round(c[k]*100)}%"></div>`).join("")}`:""}
 <div class="sub" style="margin:4px 0 8px">Zona de prueba con tu multiplicador (se mueve ${fm(c.mx)} más rápido):</div><div class="pad" id="tpad"></div>
 <div class="note">El resto de la pantalla (joystick y botones) pasa sin tocarse. Si pasa algo raro, el motor suelta la pantalla solo en menos de 12 segundos. Algunos juegos competitivos consideran esto una ventaja: úsalo bajo tu responsabilidad.</div></div>
 <div class="card"><div class="h3">Modo automático</div><div class="sub">Detecta qué juego abres y aplica (y al salir, revierte) su perfil, el multiplicador, el color y la mira</div><div style="height:8px"></div>
 ${togRow("Modo automático","Se queda vigilando en segundo plano",S.auto.on,"autoTg")}<div class="hr"></div>
 ${togRow("Multiplicador solo en mis juegos","No se activa fuera de ellos",!!c.auto,"tauto")}<div class="hr"></div>
 ${togRow("Abrir el Game Space al entrar","El panel lateral aparece solo",S.auto.gs,"autoGs")}
 ${!S.auto.usage?`<div class="note">Falta el permiso «Acceso de uso» para saber qué juego está abierto. <button class="btn t s" data-act="usage" style="margin-top:8px">Conceder permiso</button></div>`:S.auto.game?`<div class="muted" style="margin-top:8px">Último detectado: ${esc(S.auto.game)}</div>`:""}</div>`}
function pantallaCard(){const a=S.audio;
 return `<div class="card"><div class="h3">Color de pantalla</div><div class="sub">Más saturación hace que enemigos y objetos resalten</div><div style="height:6px"></div>
 <div class="sl"><div class="row"><span class="grow sub" style="margin:0">Saturación</span><b id="sv-sat">${S.sat}%</b></div><input type="range" data-sat="1" min="0" max="200" value="${S.sat}" style="--p:${S.sat/2}%"></div>
 <div class="row" style="gap:10px"><button class="btn g s" data-act="satR" style="flex:none">Normal</button><button class="btn t s" data-act="satP" data-v="140" style="flex:1">Resaltar</button><button class="btn t s" data-act="satP" data-v="0" style="flex:1">Blanco y negro</button></div>
 <div class="muted" style="margin-top:10px">Necesita el motor conectado. Algunos fabricantes ignoran este filtro.</div></div>
 <div class="card"><div class="h3">Sonido para jugar</div><div class="sub">Ecualizador global: realza pasos y disparos</div><div style="height:10px"></div>
 <div class="chips c2">${a.names.map((n,i)=>`<button class="chip ${a.preset===i?"on":""}" data-act="aud" data-i="${i}">${n}</button>`).join("")}</div>
 <div class="sl"><div class="row"><span class="grow sub" style="margin:0">Volumen extra</span><b id="sv-aud">+${(a.gain/100).toFixed(0)} dB</b></div><input type="range" data-aud="1" min="0" max="15" value="${Math.round(a.gain/100)}" style="--p:${a.gain/15}%"></div>
 <div class="muted">Funciona sin motor, pero depende del teléfono: algunos ignoran los efectos de audio globales.</div></div>
 <div class="card"><div class="h3">Ping</div><div class="sub">Tiempo de respuesta de tu conexión</div><div style="height:10px"></div><div class="row"><b class="disp" id="pingV" style="font-size:26px">-- ms</b><div class="grow"></div><button class="btn f s" data-act="pingT">Medir ahora</button></div>
 <div class="muted" style="margin-top:10px">Dentro del juego lo ves en vivo en el Game Space y en el contador de FPS.</div></div>`}
const _pJ=pJuegos;
pJuegos=function(){
 const seg=`<div class="seg">${[["juegos","Juegos"],["tactil","Táctil"],["pantalla","Pantalla"],["mira","Mira"]].map(([k,l])=>`<button class="${gsub===k?"on":""}" data-act="gsub" data-k="${k}">${l}</button>`).join("")}</div>`;
 if(gsub==="tactil")return seg+tactilCard();if(gsub==="pantalla")return seg+pantallaCard();if(gsub==="mira")return seg+crossCard();
 return seg+_pJuegos()};
const _render2=render;render=function(){_render2();if(tab==="juegos"&&gsub==="tactil")tpadInit()};
function tpadInit(){const p=$("#tpad");if(!p||p.firstChild)return;const cv=document.createElement("canvas");p.appendChild(cv);const W=p.clientWidth,H=p.clientHeight;cv.width=W*2;cv.height=H*2;const x=cv.getContext("2d");x.scale(2,2);
 let px=W/2,py=H/2,last=null,tr=[];const d=()=>{x.clearRect(0,0,W,H);x.lineCap="round";x.lineWidth=5;tr.forEach((t,i)=>{if(i){x.strokeStyle=`rgba(61,220,132,${i/tr.length*.8})`;x.beginPath();x.moveTo(tr[i-1][0],tr[i-1][1]);x.lineTo(t[0],t[1]);x.stroke()}});x.fillStyle=getComputedStyle(document.documentElement).getPropertyValue("--ac");x.beginPath();x.arc(px,py,11,0,7);x.fill()};d();
 p.addEventListener("pointerdown",e=>{last=[e.clientX,e.clientY];tr=[];p.setPointerCapture(e.pointerId)});
 p.addEventListener("pointermove",e=>{if(!last)return;const c=TC();px=Math.max(11,Math.min(W-11,px+(e.clientX-last[0])*c.mx));py=Math.max(11,Math.min(H-11,py+(e.clientY-last[1])*(c.link?c.mx:c.my)));last=[e.clientX,e.clientY];tr.push([px,py]);if(tr.length>26)tr.shift();d()});
 ["pointerup","pointercancel"].forEach(t=>p.addEventListener(t,()=>{last=null}))}

/* ── herramientas táctiles nuevas ── */
toolsCard=function(){return `<div class="eyebrow">Herramientas</div><div class="tools">
 <button class="act" data-act="tFlu"><div class="ic">${ico("speed")}</div><b>Prueba de fluidez</b><small>FPS reales y tirones</small></button>
 <button class="act" data-act="tTouch"><div class="ic">${ico("game")}</div><b>Prueba táctil</b><small>Multitoque</small></button>
 <button class="act" data-act="tHz"><div class="ic">${ico("bolt")}</div><b>Hz de la pantalla táctil</b><small>Mide el muestreo</small></button>
 <button class="act" data-act="tGhost"><div class="ic">${ico("close")}</div><b>Toques fantasma</b><small>Detecta toques solos</small></button>
 <button class="act" data-act="tTech"><div class="ic">${ico("tune")}</div><b>Ficha técnica</b><small>CPU, RAM, pantalla…</small></button>
 <button class="act" data-act="tProt"><div class="ic">${ico("trash")}</div><b>Apps protegidas</b><small>${S.protCount||0} no se cierran</small></button></div>`};
function tHz(){openTool(`<canvas id="hc"></canvas><div class="tl"><b>Hz de la pantalla táctil</b><span>Desliza el dedo en círculos durante unos segundos</span></div><div class="res"><div class="card"><div class="row"><div class="grow"><div class="muted">Muestreo medido</div><b class="disp" id="hv" style="font-size:30px">-- Hz</b></div><div class="grow"><div class="muted">Máximo</div><b class="disp" id="hm" style="font-size:22px">-- Hz</b></div></div><div class="muted" style="margin-top:8px">El navegador agrupa eventos: el valor es una estimación mínima fiable.</div></div></div><button class="btn g s tx" data-act="toolx">Cerrar</button>`);
 const c=$("#hc"),x=c.getContext("2d");c.width=innerWidth;c.height=innerHeight;let last=null,max=0;const dts=[];
 c.addEventListener("pointerdown",e=>{last=null;x.fillStyle="#0E0F13";x.fillRect(0,0,c.width,c.height)});
 c.addEventListener("pointermove",e=>{const ev=e.getCoalescedEvents?e.getCoalescedEvents():[e];x.fillStyle="#3DDC84";for(const q of ev){x.fillRect(q.clientX-2,q.clientY-2,4,4);if(last!==null){const dt=q.timeStamp-last;if(dt>0.5&&dt<60)dts.push(dt)}last=q.timeStamp}
  if(dts.length>6){const a=dts.slice(-80).sort((p,q)=>p-q),med=a[Math.floor(a.length/2)],hz=1000/med;max=Math.max(max,1000/a[Math.floor(a.length*.1)]);$("#hv").textContent=Math.round(hz)+" Hz";$("#hm").textContent=Math.round(max)+" Hz"}});
 c.addEventListener("pointerup",()=>{last=null})}
function tGhost(){openTool(`<div class="tl"><b>Toques fantasma</b><span>No toques la pantalla durante 15 segundos. Puedes probarlo con el cargador puesto.</span></div><div style="position:relative;flex:1;display:grid;place-items:center;text-align:center"><div><b class="disp" id="gT" style="font-size:64px">15</b><div class="muted">segundos</div></div></div><div class="res" id="gR"></div><button class="btn g s tx" data-act="toolx">Cerrar</button>`);
 let n=0,t=15;const c=$("#tool"),h=()=>{n++};c.addEventListener("pointerdown",h);c.addEventListener("touchstart",h,{passive:true});
 window.__ft=setInterval(()=>{t--;const e=$("#gT");if(!e){clearInterval(window.__ft);return}e.textContent=Math.max(0,t);if(t<=0){clearInterval(window.__ft);const bad=n>0;$("#gR").innerHTML=`<div class="card"><div class="h3">${bad?"Detecté "+n+" toque"+(n>1?"s":"")+" solo"+(n>1?"s":"")+" ⚠️":"Sin toques fantasma ✅"}</div><div class="muted" style="margin-top:8px">${bad?"Si ocurre con el cargador puesto, prueba otro cargador o cable, quita la funda y limpia la pantalla. Si ocurre siempre, puede ser hardware.":"Tu pantalla no se tocó sola en 15 segundos."}</div></div>`}},1000)}

/* ── hoja del juego: bloque táctil y color por juego ── */
const _sGame2=sGame;
sGame=function(pkg){_sGame2(pkg);const c=S.gameCfg[pkg];if(c.tx==null)c.tx=3;if(c.ty==null)c.ty=3;if(c.tLink==null)c.tLink=true;if(c.sat==null)c.sat=-1;
 const anchor=[...document.querySelectorAll("#sheet .eyebrow")].find(e=>e.textContent==="Resolución y escala");if(!anchor)return;
 anchor.insertAdjacentHTML("beforebegin",`<div class="eyebrow" style="color:var(--ac)">Multiplicador táctil propio</div><div class="card soft" style="padding:4px 18px">
  <div class="trow"><div class="grow"><b>Usar uno solo para este juego</b><small>Se activa solo al abrirlo (con el modo automático)</small></div><button class="tg ${c.tOn?"on":""}" role="switch" data-act="gtOn" data-pkg="${esc(pkg)}"></button></div>
  <div id="gtBox" style="${c.tOn?"":"display:none"}">${slm("tx","Horizontal (X)",c.tx,"gt")}${slm("ty","Vertical (Y)",c.tLink?c.tx:c.ty,"gt")}<div class="trow" style="padding:4px 0"><div class="grow"><b style="font-size:14px">Vincular X con Y</b></div><button class="tg ${c.tLink?"on":""}" role="switch" data-act="gtLink" data-pkg="${esc(pkg)}"></button></div></div>
  <div class="hr"></div><div class="trow"><div class="grow"><b>Color de pantalla propio</b><small>Saturación solo en este juego</small></div><button class="tg ${c.sat>=0?"on":""}" role="switch" data-act="gSatOn" data-pkg="${esc(pkg)}"></button></div>
  <div id="gsBox" style="${c.sat>=0?"":"display:none"}"><div class="sl"><div class="row"><span class="grow sub" style="margin:0">Saturación</span><b id="gs-v">${c.sat<0?100:c.sat}%</b></div><input type="range" data-gsat="1" data-pkg="${esc(pkg)}" min="0" max="200" value="${c.sat<0?100:c.sat}" style="--p:${(c.sat<0?100:c.sat)/2}%"></div></div></div>`)};

/* ── entrada de sliders y clics ── */
document.addEventListener("input",e=>{const r=e.target,v=+r.value;
 if(r.dataset.tm){const c=TC(),k=r.dataset.tm,m=s2m(v);c[k]=m;if(c.link){c.mx=m;c.my=m;const o=$(`[data-tm="${k==="mx"?"my":"mx"}"]`);if(o){o.value=v;o.style.setProperty("--p",v/10+"%");$("#tm-"+(k==="mx"?"my":"mx")).textContent=fm(m)}}r.style.setProperty("--p",v/10+"%");$("#tm-"+k).textContent=fm(m);touchSave()}
 else if(r.dataset.tz){const c=TC(),k=r.dataset.tz;c[k]=v/100;r.style.setProperty("--p",v+"%");$("#tz-"+k).textContent=v+"%";touchSave()}
 else if(r.dataset.gt){const c=S.gameCfg[document.querySelector("[data-act=gtOn]").dataset.pkg],k=r.dataset.gt,m=s2m(v);c[k]=m;if(c.tLink){c.tx=m;c.ty=m;const o=$(`[data-gt="${k==="tx"?"ty":"tx"}"]`);if(o){o.value=v;o.style.setProperty("--p",v/10+"%");$("#gt-"+(k==="tx"?"ty":"tx")).textContent=fm(m)}}r.style.setProperty("--p",v/10+"%");$("#gt-"+k).textContent=fm(m)}
 else if(r.dataset.gsat){const c=S.gameCfg[r.dataset.pkg];c.sat=v;r.style.setProperty("--p",v/2+"%");$("#gs-v").textContent=v+"%"}
 else if(r.dataset.sat){r.style.setProperty("--p",v/2+"%");$("#sv-sat").textContent=v+"%";S.sat=v}
 else if(r.dataset.aud){r.style.setProperty("--p",v/15*100+"%");$("#sv-aud").textContent="+"+v+" dB"}});
document.addEventListener("change",e=>{const r=e.target;if(r.dataset.gt)saveCfg(document.querySelector("[data-act=gtOn]").dataset.pkg);else if(r.dataset.gsat)saveCfg(r.dataset.pkg);else if(r.dataset.sat)call("satSet",+r.value);else if(r.dataset.aud)call("audioSet",S.audio.preset,+r.value*100)});
document.addEventListener("click",e=>{const b=e.target.closest("[data-act]");if(!b)return;const a=b.dataset.act,d=b.dataset;
 switch(a){
  case"gsub":gsub=d.k;render();break;
  case"touchTg":{const on=!b.classList.contains("on");b.classList.toggle("on",on);call(on?"touchStart":"touchStop");break}
  case"tlink":{const c=TC();c.link=!c.link;if(c.link)c.my=c.mx;touchSave();render();break}
  case"tauto":{const on=!b.classList.contains("on");b.classList.toggle("on",on);TC().auto=on;touchSave();break}
  case"tpre":{const c=TC();c.mx=+d.m;c.my=+d.m;touchSave();render();break}
  case"tz":{const c=TC();c.zone=d.z;if(d.z==="custom"&&c.zx0==null){c.zx0=.5;c.zx1=1;c.zy0=0;c.zy1=1}touchSave();render();break}
  case"autoTg":{const on=!b.classList.contains("on");b.classList.toggle("on",on);call("autoSet",on);break}
  case"autoGs":{const on=!b.classList.contains("on");b.classList.toggle("on",on);call("autoGs",on);break}
  case"usage":call("usageSettings");break;
  case"satR":S.sat=100;call("satSet",100);render();break;
  case"satP":S.sat=+d.v;call("satSet",+d.v);render();break;
  case"aud":S.audio.preset=+d.i;call("audioSet",+d.i,S.audio.gain);render();break;
  case"pingT":$("#pingV").textContent="midiendo…";call("pingNow");break;
  case"tHz":tHz();break;case"tGhost":tGhost();break;
  case"gtOn":{const c=S.gameCfg[d.pkg],on=!b.classList.contains("on");b.classList.toggle("on",on);c.tOn=on;$("#gtBox").style.display=on?"":"none";saveCfg(d.pkg);break}
  case"gtLink":{const c=S.gameCfg[d.pkg];c.tLink=!c.tLink;b.classList.toggle("on",c.tLink);if(c.tLink)c.ty=c.tx;saveCfg(d.pkg);break}
  case"gSatOn":{const c=S.gameCfg[d.pkg],on=!b.classList.contains("on");b.classList.toggle("on",on);c.sat=on?140:-1;$("#gsBox").style.display=on?"":"none";const r=$("[data-gsat]");if(r){r.value=Math.max(0,c.sat);r.style.setProperty("--p",Math.max(0,c.sat)/2+"%");$("#gs-v").textContent=Math.max(0,c.sat)+"%"}saveCfg(d.pkg);break}
 }});
const _nat2=window.__native;
window.__native=function(ev,p){if(ev==="ping"){const m=+p,e=$("#pingV");if(e)e.textContent=m>=0?m+" ms":"sin conexión";toast(m>=0?"Ping "+m+" ms":"No pude medir el ping")}else _nat2(ev,p)};

/* ── novedades 2.3 ── */
sNovs=function(){const L=[["🖐️","Multiplicador táctil ×0.1 a ×100","Motor nativo que escala el movimiento de tus dedos, en X e Y por separado, solo en la zona que elijas."],["🎯","Zona a tu medida","Mitad derecha, izquierda, toda la pantalla o un recuadro personalizado."],
 ["🤖","Modo automático","Detecta el juego que abres y aplica (y al salir revierte) perfil, multiplicador, color y mira."],["🎮","Ajustes propios por juego","Multiplicador y color de pantalla distintos para cada juego."],["🎨","Color de pantalla","Saturación de 0 a 200% para resaltar enemigos."],["🔊","Sonido para jugar","Ecualizador de pasos y disparos y volumen extra."],
 ["📶","Ping en vivo","En el Game Space y en el contador de FPS."],["👆","Hz de la pantalla táctil","Mide el muestreo real de tu pantalla."],["👻","Toques fantasma","Detecta si tu pantalla se toca sola."],["⚡","Panel de juego ampliado","Táctil, multiplicador, color y sonido a un toque, sin salir del juego."],
 ["🧭","Juegos en secciones","Juegos · Táctil · Pantalla · Mira."],["🛡️","Seguridad del motor","Se suelta solo si la app se cierra o falla."]];
 openSheet("novs","Novedades 2.3","Lo nuevo de esta versión",L.map(([i,t,d])=>`<div class="nv"><i>${i}</i><div><b>${t}</b>${d}</div></div>`).join("")+`<div class="muted" style="margin-top:10px">Las anteriores (Game Space, mira, X/Y, Mi teléfono, AR-IA con acciones…) siguen ahí.</div>`,`<button class="btn f" data-act="close">¡A probar!</button>`);call("seen23")};
const _nov=setInterval(()=>{},1e9);clearInterval(_nov);
if(S&&!S.firstRun&&!S.seen23&&S.seen22!==undefined)setTimeout(()=>{if(!sheetKey)sNovs()},1800);
if(!S.touch)S.touch={cfg:{mx:3,my:3,link:true,zone:"right",zx0:.5,zx1:1,zy0:0,zy1:1,auto:true},running:false,available:true,global:false,status:""};
if(!S.auto)S.auto={on:false,usage:false,gs:false,game:""};if(S.sat==null)S.sat=100;if(!S.audio)S.audio={preset:0,gain:0,names:["Apagado","Pasos y disparos","Graves potentes","Voces claras"]};
render();
