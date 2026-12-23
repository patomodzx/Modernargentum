"use strict";
/* ═══════════ ARGENTUM 2.2 · funciones nuevas de la interfaz ═══════════ */
const LS=k=>localStorage.getItem(k),SV=(k,v)=>localStorage.setItem(k,v);
const J=(m,...a)=>{try{return JSON.parse(call(m,...a))}catch(e){return null}};
function applyLook(){const b=document.body;b.classList.toggle("oled",LS("oled")==="1");b.classList.toggle("bigtext",LS("bigtext")==="1");b.classList.toggle("calm",LS("calm")==="1")}
applyLook();
const vibe=()=>{if(LS("vibe")!=="0"&&navigator.vibrate)navigator.vibrate(9)};
function ripple(el,e){if(LS("calm")==="1"||el.classList.contains("ai-btn")||el.classList.contains("tg")||el.classList.contains("sw"))return;
 const r=el.getBoundingClientRect(),d=Math.max(r.width,r.height)*1.7,s=document.createElement("span");s.className="rp";
 s.style.cssText=`width:${d}px;height:${d}px;left:${e.clientX-r.left-d/2}px;top:${e.clientY-r.top-d/2}px`;
 if(getComputedStyle(el).position==="static")el.style.position="relative";el.style.overflow="hidden";el.appendChild(s);setTimeout(()=>s.remove(),520)}
document.addEventListener("pointerdown",e=>{const b=e.target.closest("button,.act,.game");if(b){vibe();ripple(b,e)}},{passive:true});
const saveCfg=pkg=>call("setGameCfg",pkg,JSON.stringify(S.gameCfg[pkg]));
const pct=(v,min,max)=>Math.round((v-min)/(max-min)*100);
function openTool(html){closeTool();const t=document.createElement("div");t.id="tool";t.innerHTML=html;document.body.appendChild(t);return t}
function closeTool(){const t=$("#tool");if(t){t.remove();clearInterval(window.__ft)}}

/* ─────────── nivel, XP y logros ─────────── */
const TITLES=["Novato","Aprendiz","Mecánico","Piloto","Ingeniero","Maestro","Leyenda"];
function lvl(){const s=S.stats||{},xp=(s.opt||0)*40+(s.applied||0)*5+(s.killed||0)+(s.games||0)*10+(s.bench||0)*15+Math.min(60,+LS("chat")||0)*2;
 const L=Math.floor(Math.sqrt(xp/25))+1,lo=(L-1)*(L-1)*25,hi=L*L*25;return{xp,L,title:TITLES[Math.min(TITLES.length-1,Math.floor((L-1)/2))],p:Math.round((xp-lo)/(hi-lo)*100),next:hi-xp}}
function badges(){const s=S.stats||{};return[["⚡","Primera optimización",s.opt>=1],["🧹","Limpiador (50 apps)",s.killed>=50],["🎮","Gamer (5 partidas)",s.games>=5],["🛠️","Cirujano (20 ajustes)",s.applied>=20],
 ["📊","Medidor",s.bench>=2],["🔌","Motor conectado",S.mode!=="NONE"],["🎯","Con mira",S.cross&&S.cross.on],["💬","Conversador",(+LS("chat")||0)>=5]]}

/* ─────────── INICIO: monitor, benchmark y herramientas ─────────── */
const _pInicio=pInicio;
function monitorCard(){const r=(id,l)=>`<div class="mon"><div class="row"><span class="grow">${l}</span><b id="m-${id}">--</b></div><div class="bar"><i id="mb-${id}" style="width:0"></i></div></div>`;
 return `<div class="card"><div class="row" style="margin-bottom:12px"><div class="grow h3">Monitor en vivo</div><span class="muted" id="m-chg"></span></div>${r("batt","Batería")}${r("temp","Temperatura")}${r("ram","Memoria RAM en uso")}${r("stor","Almacenamiento en uso")}</div>`}
function benchCard(){const b=S.bench||{},pa=(b.a||"").split("|").map(Number),pb=(b.b||"").split("|").map(Number),has=b.a,has2=b.b;
 const d=i=>has2&&pa[i]?Math.round((pb[i]-pa[i])/pa[i]*100):null,fmt=v=>v==null?"":`<span style="color:${v>=0?"var(--ok)":"var(--bad)"};font-weight:700"> ${v>=0?"+":""}${v}%</span>`;
 return `<div class="card"><div class="h3">Prueba de rendimiento</div><div class="sub">Mide ANTES de optimizar, optimiza, y mide DESPUÉS: así ves la diferencia en números.</div>
 ${has?`<div class="tiles"><div class="tile"><small>1.ª medición · 1 hilo</small><b>${pa[0]}</b></div><div class="tile"><small>1.ª · ${pa[2]} núcleos</small><b>${pa[1]}</b></div>
 ${has2?`<div class="tile"><small>2.ª medición · 1 hilo</small><b>${pb[0]}${fmt(d(0))}</b></div><div class="tile"><small>2.ª · ${pb[2]} núcleos</small><b>${pb[1]}${fmt(d(1))}</b></div>`:""}</div>`:""}
 <div class="row" style="margin-top:14px;gap:10px"><button class="btn f" id="benchBtn" data-act="bench">${has2?"Medir otra vez":has?"Medir DESPUÉS":"Medir ANTES"}</button>${has?`<button class="btn g s" data-act="benchReset" style="flex:none">Reiniciar</button>`:""}</div>
 <div class="muted" style="margin-top:10px">La medición dura 2 segundos y varía un poco (calor, apps abiertas). Compara siempre en las mismas condiciones.</div></div>`}
function toolsCard(){return `<div class="eyebrow">Herramientas</div><div class="tools">
 <button class="act" data-act="tFlu"><div class="ic">${ico("speed")}</div><b>Prueba de fluidez</b><small>FPS reales y tirones</small></button>
 <button class="act" data-act="tTouch"><div class="ic">${ico("game")}</div><b>Prueba táctil</b><small>Multitoque y muestreo</small></button>
 <button class="act" data-act="tTech"><div class="ic">${ico("tune")}</div><b>Ficha técnica</b><small>CPU, RAM, pantalla…</small></button>
 <button class="act" data-act="tProt"><div class="ic">${ico("trash")}</div><b>Apps protegidas</b><small>${S.protCount||0} no se cierran</small></button></div>`}
pInicio=function(){return _pInicio().replace('<button class="btn f xl" data-act="optimize">',monitorCard()+'<button class="btn f xl" data-act="optimize">')+benchCard()+toolsCard()};
function monUpdate(){const m=J("monitor");if(!m||!$("#m-batt"))return;
 const set=(id,t,p,warn)=>{$("#m-"+id).textContent=t;const b=$("#mb-"+id);b.style.width=Math.min(100,p)+"%";b.style.background=warn?"var(--bad)":""};
 set("batt",m.batt+"%",m.batt,m.batt<15);const tc=m.cpu!=null?m.cpu:m.temp;set("temp",tc.toFixed(0)+" °C"+(m.cpu!=null?" (CPU)":""),pct(tc,20,60),tc>=42);
 const used=m.ramTotalMb-m.ramFreeMb;set("ram",(used/1024).toFixed(1)+" / "+(m.ramTotalMb/1024).toFixed(1)+" GB",used/m.ramTotalMb*100,used/m.ramTotalMb>.9);
 const su=m.storTotalGb-m.storFreeGb;set("stor",su.toFixed(0)+" / "+m.storTotalGb.toFixed(0)+" GB",su/m.storTotalGb*100,su/m.storTotalGb>.92);
 $("#m-chg").textContent=m.charging?"⚡ cargando":""}
setInterval(()=>{if(tab==="inicio"&&!document.hidden)monUpdate()},2000);
const _render=render;render=function(){_render();if(tab==="inicio")monUpdate();if(tab==="perfil"&&psub==="tel")phoneFill()};

/* ─────────── JUEGOS: mira (crosshair) ─────────── */
const _pJuegos=pJuegos;
const CST=["Cruz","Punto","Círculo","Cruz + punto","En T","Esquinas"],CCOL=["#3DDC84","#FF3B3B","#FFFFFF","#FFE14D","#00E5FF","#FF4DFF","#FF9F1C","#B38CFF"];
function crossParts(c,extra){const cx=130,cy=130,s=c.size+extra,g=Math.max(c.gap-extra,0),th=c.thick,L=(a,b,x,y)=>`<line x1="${a}" y1="${b}" x2="${x}" y2="${y}"/>`;let o="";
 switch(c.style){case 0:o=L(cx-s,cy,cx-g,cy)+L(cx+g,cy,cx+s,cy)+L(cx,cy-s,cx,cy-g)+L(cx,cy+g,cx,cy+s);break;
 case 1:o=`<circle cx="${cx}" cy="${cy}" r="${th*1.6+extra}" class="fl"/>`;break;
 case 2:o=`<circle cx="${cx}" cy="${cy}" r="${s*.6}" fill="none"/>`;break;
 case 3:o=L(cx-s,cy,cx-g-th,cy)+L(cx+g+th,cy,cx+s,cy)+L(cx,cy-s,cx,cy-g-th)+L(cx,cy+g+th,cx,cy+s)+`<circle cx="${cx}" cy="${cy}" r="${th*1.1+extra}" class="fl"/>`;break;
 case 4:o=L(cx-s,cy,cx-g,cy)+L(cx+g,cy,cx+s,cy)+L(cx,cy+g,cx,cy+s);break;
 default:{const a=s*.55,b=s;for(const sx of[-1,1])for(const sy of[-1,1])o+=L(cx+sx*b,cy+sy*b,cx+sx*a,cy+sy*b)+L(cx+sx*b,cy+sy*b,cx+sx*b,cy+sy*a)}}return o}
function crossSvg(c){const a=c.alpha/100,K=`stroke-linecap="round"`;
 return `<svg class="cv" viewBox="0 0 260 260" style="background-image:linear-gradient(rgba(255,255,255,.04) 1px,transparent 1px),linear-gradient(90deg,rgba(255,255,255,.04) 1px,transparent 1px);background-size:26px 26px">
 <g transform="translate(${c.ox},${c.oy})" opacity="${a}">${c.outline?`<g stroke="#000" stroke-width="${c.thick+2.4}" ${K} fill="#000" class="o">${crossParts(c,.8)}</g>`:""}<g stroke="${c.color}" stroke-width="${c.thick}" ${K} fill="${c.color}" class="m">${crossParts(c,0)}</g></g></svg>`}
function sld(k,l,min,max,v,suf=""){return `<div class="sl"><div class="row"><span class="grow sub" style="margin:0">${l}</span><b id="v-${k}">${v}${suf}</b></div><input type="range" data-sl="${k}" min="${min}" max="${max}" value="${v}" style="--p:${pct(v,min,max)}%"></div>`}
function crossCard(){const c=S.cross.cfg;
 return `<div class="eyebrow">Mira (crosshair)</div><div class="card"><div class="trow" style="padding-top:0"><div class="grow"><b>Mostrar la mira</b><small>Se dibuja encima del juego y no estorba el toque</small></div><button class="tg ${S.cross.on?"on":""}" role="switch" data-act="crossTg"></button></div><div class="hr"></div><div style="height:14px"></div>
 <div id="crossPrev">${crossSvg(c)}</div><div style="height:14px"></div>
 <div class="chips c3">${CST.map((n,i)=>`<button class="chip ${c.style===i?"on":""}" data-act="cst" data-i="${i}">${n}</button>`).join("")}</div>
 <div class="eyebrow" style="padding-left:2px">Color</div><div class="sw2">${CCOL.map(h=>`<button class="${c.color.toLowerCase()===h.toLowerCase()?"on":""}" style="background:${h}" data-act="ccol" data-h="${h}" aria-label="${h}"></button>`).join("")}</div>
 ${sld("size","Tamaño",8,70,c.size)}${sld("thick","Grosor",1,8,c.thick)}${sld("gap","Hueco central",0,24,c.gap)}${sld("alpha","Opacidad",20,100,c.alpha,"%")}${sld("ox","Mover horizontal",-90,90,c.ox)}${sld("oy","Mover vertical",-90,90,c.oy)}
 <div class="trow"><div class="grow"><b>Contorno negro</b><small>Se ve mejor sobre fondos claros</small></div><button class="tg ${c.outline?"on":""}" role="switch" data-act="cout"></button></div>
 <div class="note">Usa la mira solo donde el juego lo permita: algunos títulos competitivos prohíben miras externas y pueden sancionar tu cuenta. Tú decides y tú respondes.</div></div>`}
pJuegos=function(){return _pJuegos()+crossCard()};
let crossT=0;function crossSave(){const e=$("#crossPrev");if(e)e.innerHTML=crossSvg(S.cross.cfg);clearTimeout(crossT);crossT=setTimeout(()=>call("crossSet",JSON.stringify(S.cross.cfg)),160)}
document.addEventListener("input",e=>{const r=e.target;if(r.dataset.sl&&S.cross){const k=r.dataset.sl,v=+r.value;S.cross.cfg[k]=v;r.style.setProperty("--p",pct(v,+r.min,+r.max)+"%");$("#v-"+k).textContent=v+(k==="alpha"?"%":"");crossSave()}
 else if(r.dataset.ph){const k=r.dataset.ph,v=+r.value;r.style.setProperty("--p",pct(v,+r.min,+r.max)+"%");$("#pv-"+k).textContent=k==="bright"?Math.round(v/2.55)+"%":v+"%";}
 else if(r.dataset.gx){const c=S.gameCfg[r.dataset.pkg],k=r.dataset.gx;c[k]=+r.value;if(c.link&&k==="sx"){c.sy=c.sx}else if(c.link&&k==="sy"){c.sx=c.sy}sxyUpdate(r.dataset.pkg)}});
document.addEventListener("change",e=>{const r=e.target;if(r.dataset.ph){const k=r.dataset.ph,v=r.value;call("setPhone",k,String(v))}else if(r.dataset.gx)saveCfg(r.dataset.pkg)});

/* ─────────── Sensibilidad X/Y por juego (laboratorio) + hoja del juego ─────────── */
function sxyUpdate(pkg){const c=S.gameCfg[pkg];["sx","sy"].forEach(k=>{const r=$(`[data-gx="${k}"]`);if(r){r.value=c[k];r.style.setProperty("--p",pct(c[k],0,200)+"%")}const v=$("#gv-"+k);if(v)v.textContent=c[k]});const t=$("#gTxt");if(t)t.textContent=`X = ${c.sx} · Y = ${c.sy}`}
function padInit(pkg){const p=$("#pad");if(!p)return;const cv=document.createElement("canvas");p.appendChild(cv);const dpr=2,W=p.clientWidth,H=p.clientHeight;cv.width=W*dpr;cv.height=H*dpr;const x=cv.getContext("2d");x.scale(dpr,dpr);
 let px=W/2,py=H/2,last=null,trail=[];const draw=()=>{x.clearRect(0,0,W,H);x.lineCap="round";x.lineWidth=5;trail.forEach((t,i)=>{x.strokeStyle=`rgba(61,220,132,${i/trail.length*.8})`;if(i){x.beginPath();x.moveTo(trail[i-1][0],trail[i-1][1]);x.lineTo(t[0],t[1]);x.stroke()}});
  x.fillStyle=getComputedStyle(document.documentElement).getPropertyValue("--ac");x.beginPath();x.arc(px,py,11,0,7);x.fill()};draw();
 p.addEventListener("pointerdown",e=>{last=[e.clientX,e.clientY];trail=[];p.setPointerCapture(e.pointerId)});
 p.addEventListener("pointermove",e=>{if(!last)return;const c=S.gameCfg[pkg];px=Math.max(11,Math.min(W-11,px+(e.clientX-last[0])*c.sx/100));py=Math.max(11,Math.min(H-11,py+(e.clientY-last[1])*c.sy/100));last=[e.clientX,e.clientY];trail.push([px,py]);if(trail.length>26)trail.shift();draw()});
 ["pointerup","pointercancel"].forEach(t=>p.addEventListener(t,()=>{last=null}))}
sGame=function(pkg){
 const g=S.games.find(x=>x.pkg===pkg);if(!g)return;
 const c=S.gameCfg[pkg]=Object.assign({res:0,mode:0,fps:0,sx:100,sy:100,prof:0,cross:false,link:true},S.gameCfg[pkg]||{});
 const chips=(arr,sel,key,cols)=>`<div class="chips ${cols}">${arr.map((l,i)=>`<button class="chip ${i===sel?"on":""}" data-act="gcfg" data-k="${key}" data-i="${i}" data-pkg="${esc(pkg)}">${l}</button>`).join("")}</div>`;
 const ff=/dts\.freefire/.test(pkg),v=S.sens[0],X=v[0],Y=Math.round(X*.9),h=t=>`<div class="eyebrow" style="color:var(--ac)">${t}</div>`;
 openSheet("game:"+pkg,esc(g.name),"Ajustes solo para este juego",
 `<div class="card soft"><div class="row"><div class="gico" style="margin:0;width:64px;height:64px;${g.icon?`background-image:url(data:image/png;base64,${g.icon})`:""}">${g.icon?"":esc(g.name[0])}</div><div class="grow"><div class="h3">${esc(g.name)}</div><div class="sub">${S.dev.sdk>=31?"Game Mode de Android disponible":"Android "+esc(S.dev.android)+": usa la resolución global"}</div></div></div></div>
  ${h("Sensibilidad X / Y")}<div class="card soft" style="padding:14px 18px">
  <div class="sl"><div class="row"><span class="grow sub" style="margin:0">Horizontal (X)</span><b id="gv-sx">${c.sx}</b></div><input type="range" data-gx="sx" data-pkg="${esc(pkg)}" min="0" max="200" value="${c.sx}" style="--p:${pct(c.sx,0,200)}%"></div>
  <div class="sl"><div class="row"><span class="grow sub" style="margin:0">Vertical (Y)</span><b id="gv-sy">${c.sy}</b></div><input type="range" data-gx="sy" data-pkg="${esc(pkg)}" min="0" max="200" value="${c.sy}" style="--p:${pct(c.sy,0,200)}%"></div>
  <div class="chips c3" style="margin-top:6px">${[["1 : 1",1],["Y 85%",.85],["Y 70%",.7]].map(([n,r])=>`<button class="chip" data-act="sxyR" data-r="${r}" data-pkg="${esc(pkg)}">${n}</button>`).join("")}</div>
  <div class="trow" style="padding:6px 0"><div class="grow"><b style="font-size:14px">Vincular X con Y</b></div><button class="tg ${c.link?"on":""}" role="switch" data-act="sxyL" data-pkg="${esc(pkg)}"></button></div>
  <div class="sub" style="margin:4px 0 8px">Zona de prueba: arrastra el dedo y siente cómo se mueve con esos valores.</div><div class="pad" id="pad"></div>
  <div class="row" style="margin-top:12px"><div class="grow"><div class="muted">En el juego pon:</div><b class="disp" id="gTxt" style="font-size:15px">X = ${c.sx} · Y = ${c.sy}</b></div><button class="btn t s" data-act="sxyCopy" data-pkg="${esc(pkg)}">Copiar</button></div>
  <div class="muted" style="margin-top:10px">Sugerido para tu ${esc(S.dev.name)}: X ${X} · Y ${Y}. Android no permite cambiar la sensibilidad táctil de un juego desde fuera: ARGENTUM la guarda por juego, la prueba aquí y te da los números para ponerlos en el ajuste del propio juego.</div></div>
  ${h("Resolución y escala")}<div class="sub" style="margin:-4px 6px 10px">Menos píxeles = más FPS y menos calor.</div>${chips(["Predet.","Nativa","90%","80%","70%","60%"],c.res,"res","c3")}
  ${h("Modo de juego")}${chips(["Auto","Rendimiento","Estándar","Batería"],c.mode,"mode","c2")}
  ${h("FPS de este juego")}<div class="sub" style="margin:-4px 6px 10px">Es un objetivo: el panel, el calor y el juego deciden.</div>${chips(["Predet.","30","45","60","90","120"],c.fps,"fps","c3")}
  ${h("Perfil del sistema al jugar")}${chips(["Ninguno","Equilibrado","Rendimiento","Extremo"],c.prof,"prof","c2")}
  <div class="card soft" style="padding:4px 18px"><div class="trow"><div class="grow"><b>Activar la mira en este juego</b><small>Se enciende sola al pulsar Jugar</small></div><button class="tg ${c.cross?"on":""}" role="switch" data-act="gcross" data-pkg="${esc(pkg)}"></button></div></div>
  ${ff?`${h("Sensibilidad Free Fire para tu equipo")}<div class="card soft" style="padding:10px 18px">${S.sensLabels.map((l,i)=>`<div class="row" style="padding:8px 0"><span class="grow sub" style="margin:0">${l}</span><b class="disp" style="font-size:14px">${v[i]}</b></div>`).join("")}</div>`:""}
  <button class="btn t" data-act="verifyGame" data-pkg="${esc(pkg)}" style="margin:6px 0 10px">Verificar ahora</button><button class="btn o" data-act="restartGame" data-pkg="${esc(pkg)}">Reiniciar juego para aplicar</button>`,
 `<button class="btn g" data-act="close" style="flex:1">Cancelar</button><button class="btn f" data-act="playGame" data-pkg="${esc(pkg)}" style="flex:1.6">▶ Jugar</button>`);
 setTimeout(()=>padInit(pkg),340)};

/* ─────────── PERFIL con secciones ─────────── */
let psub="cuenta",PH=null;
const pT=(t,s,on,act)=>`<div class="trow"><div class="grow"><b>${t}</b><small>${s}</small></div><button class="tg ${on?"on":""}" role="switch" data-act="${act}"></button></div>`;
function phoneCard(){return `<div class="card" id="phoneBox"><div class="muted">Leyendo tu teléfono…</div></div>`}
function phoneFill(){const b=$("#phoneBox");if(!b)return;const p=J("phone");if(!p){b.innerHTML='<div class="muted">No pude leer los ajustes.</div>';return}PH=p;
 const ch=(arr,sel,key)=>`<div class="chips c3">${arr.map(([l,v])=>`<button class="chip ${String(v)===String(sel)?"on":""}" data-act="ph" data-k="${key}" data-v="${v}">${l}</button>`).join("")}</div>`;
 const near=(arr,v)=>arr.reduce((a,b)=>Math.abs(b-v)<Math.abs(a-v)?b:a);
 b.innerHTML=`${S.mode==="NONE"?'<div class="note" style="margin-top:0">Casi todo esto necesita el motor conectado (Shizuku o depuración inalámbrica).</div>':""}
 <div class="sl"><div class="row"><span class="grow sub" style="margin:0">Brillo</span><b id="pv-bright">${Math.round(p.bright/2.55)}%</b></div><input type="range" data-ph="bright" min="1" max="255" value="${p.bright}" style="--p:${pct(p.bright,1,255)}%"></div>
 <div class="sl"><div class="row"><span class="grow sub" style="margin:0">Volumen multimedia</span><b id="pv-vol">${p.vol}%</b></div><input type="range" data-ph="vol" min="0" max="100" value="${p.vol}" style="--p:${p.vol}%"></div>
 <div class="eyebrow" style="padding-left:2px">Apagar pantalla a los…</div>${ch([["15 s",15000],["30 s",30000],["1 min",60000],["2 min",120000],["5 min",300000],["30 min",1800000]],near([15000,30000,60000,120000,300000,1800000],p.timeout),"timeout")}
 <div class="eyebrow" style="padding-left:2px">Tamaño de letra</div>${ch([["Pequeña",.9],["Normal",1],["Grande",1.15],["Enorme",1.3]].map(x=>x),near([.9,1,1.15,1.3],p.font),"font").replace("c3","c2")}
 <div class="eyebrow" style="padding-left:2px">Densidad (DPI): ${p.dpi}</div><div class="row" style="gap:10px"><button class="btn o s" data-act="dpi" data-d="-20" style="flex:1">− Más grande</button><button class="btn o s" data-act="dpi" data-d="20" style="flex:1">Más pequeño +</button><button class="btn g s" data-act="dpiR" style="flex:none">Reset</button></div>
 <div class="eyebrow" style="padding-left:2px">Tema del sistema</div>${ch([["Auto",0],["Claro",1],["Oscuro",2]],p.night,"night")}
 ${pT("Rotación automática","La pantalla gira sola",p.rotate,"phRot")}<div class="hr"></div>${pT("Vibración al tocar","Respuesta háptica del sistema",p.haptic,"phHap")}<div class="hr"></div>${pT("DNS rápido (menos ping)","DNS privado 1.1.1.1 para juegos online",p.dns==="hostname","phDns")}`}
function pPerfil(){const u=S.user,L=lvl();
 const seg=`<div class="seg">${[["cuenta","Cuenta"],["tel","Teléfono"],["look","Estilo"],["mas","Más"]].map(([k,l])=>`<button class="${psub===k?"on":""}" data-act="psub" data-k="${k}">${l}</button>`).join("")}</div>`;
 if(psub==="cuenta")return seg+`<div class="card"><div class="row"><div class="avl">${esc((u||"A")[0].toUpperCase())}</div><div class="grow"><div class="h3" style="font-size:17px">${esc(u||"Tu nombre de usuario")}</div><div class="sub">Nivel ${L.L} · ${L.title}</div></div></div>
  <div class="xpbar"><i style="width:${L.p}%"></i></div><div class="muted" style="margin-top:6px">${L.xp} XP · faltan ${L.next} para el nivel ${L.L+1}</div>
  <div class="stg"><div><b>${S.stats.applied}</b><small>ajustes</small></div><div><b>${S.stats.killed}</b><small>apps limpias</small></div><div><b>${S.stats.games}</b><small>partidas</small></div><div><b>${S.stats.opt}</b><small>optimiz.</small></div></div>
  <div style="height:14px"></div><button class="btn t" data-act="name">${u?"Cambiar nombre":"Poner mi nombre"}</button></div>
  <div class="eyebrow">Logros</div><div class="card"><div class="badges">${badges().map(([i,n,on])=>`<div class="bdg ${on?"on":""}"><i>${i}</i><small>${n}</small></div>`).join("")}</div></div>`;
 if(psub==="tel")return seg+phoneCard();
 if(psub==="look")return seg+`<div class="eyebrow">Color de la app</div><div class="card"><div class="swatches">${THEMES.map(([n,h])=>`<button class="sw ${h.toLowerCase()===S.accent.toLowerCase()?"on":""}" style="background:${h}" data-act="accent" data-h="${h}" aria-label="${n}">${h.toLowerCase()===S.accent.toLowerCase()?ico("check"):""}</button>`).join("")}</div></div>
  <div class="card" style="padding:6px 18px">${pT("Negro puro (OLED)","Fondo 100% negro: ahorra batería en pantallas AMOLED",LS("oled")==="1","lkOled")}<div class="hr"></div>${pT("Texto grande","Letras más grandes en toda la app",LS("bigtext")==="1","lkBig")}<div class="hr"></div>${pT("Reducir animaciones","Menos movimiento, más batería",LS("calm")==="1","lkCalm")}<div class="hr"></div>${pT("Vibración en la app","Un toque suave al pulsar",LS("vibe")!=="0","lkVibe")}</div>`;
 return seg+`<div class="eyebrow">Conexión</div><div class="card" style="padding:6px 18px">
  ${conn("Shizuku",!S.shizuku.installed?"No instalado":!S.shizuku.running?"Instalado · sin iniciar":!S.shizuku.granted?"En marcha · falta autorizar":"Conectado",S.mode==="SHIZUKU")}<div class="hr"></div>
  ${conn("Depuración inalámbrica",S.adb.connected?"Conectada":S.adb.paired?"Emparejada · sin conexión":"Sin emparejar",S.adb.connected)}<div class="hr"></div>${conn("Root",S.root?"Disponible":"No detectado",S.root)}</div>
  <button class="btn t" data-act="connect" style="margin-bottom:12px">Guía paso a paso</button>
  <div class="eyebrow">Perfil de ajustes</div><div class="acts"><button class="btn o" data-act="export">Exportar</button><button class="btn o" data-act="import">Importar</button></div>
  <button class="btn t" data-act="novs" style="margin-bottom:12px">✨ Novedades de la versión 2.2</button>
  <div class="eyebrow">Registro</div><div class="card"><div class="log">${S.log.length?esc(S.log.slice(-40).join("\n")):"Aún no hay actividad."}</div></div>
  <div class="acts"><button class="btn o" data-act="copyLog">Copiar registro</button><button class="btn o" data-act="clearLog">Borrar</button></div>
  <div class="eyebrow">Contacto del equipo</div>
  <button class="contact" data-act="wa" data-n="523326096546"><div class="grow"><b class="disp" style="font-size:14px">PatoModzX</b><div class="sub">Creador · +52 1 33 2609 6546</div></div><span style="color:var(--ac);font-weight:600">WhatsApp</span></button>
  <button class="contact" data-act="wa" data-n="527443581230"><div class="grow"><b class="disp" style="font-size:14px">DacenaModzX</b><div class="sub">Administrador · +52 744 358 1230</div></div><span style="color:var(--ac);font-weight:600">WhatsApp</span></button>
  <div class="foot">ARGENTUM 2.2 · © 2026 PatoModzX · Team ModzX<br>Todos los derechos reservados. Free Fire es marca de Garena; Android, de Google.<br>INTERNET solo para tu ADB local (127.0.0.1): no se envían datos.</div>`}

/* ─────────── hojas y herramientas ─────────── */
function sTech(){const t=J("tech")||[];openSheet("tech","Ficha técnica","Lo que dice tu teléfono de sí mismo",t.map(([k,v])=>`<div class="krow"><span>${esc(k)}</span><b>${esc(v)}</b></div>`).join(""),`<button class="btn t" data-act="close">Cerrar</button>`)}
function sProt(){const a=J("protList")||[];openSheet("prot","Apps protegidas","Estas apps NO se cierran al limpiar procesos",a.map(x=>`<div class="lrow"><div class="gico" style="margin:0;width:42px;height:42px;border-radius:13px;font-size:16px;${x.icon?`background-image:url(data:image/png;base64,${x.icon})`:""}">${x.icon?"":esc(x.name[0])}</div><b class="grow" style="font-weight:600">${esc(x.name)}</b><button class="tg ${x.on?"on":""}" role="switch" data-act="protTog" data-pkg="${esc(x.pkg)}"></button></div>`).join("")||'<div class="muted">No encontré apps.</div>',`<button class="btn t" data-act="close">Listo</button>`)}
function sNovs(){const L=[["🎮","Game Space nuevo","Pestaña lateral que se despliega con monitor en vivo, modos, captura, cronómetro, brillo y volumen."],["🎯","Mira (crosshair)","6 estilos, color, tamaño, grosor, hueco, opacidad y posición. Por juego o global."],["🖐️","Sensibilidad X / Y","Laboratorio por juego con zona de prueba y valores para copiar."],
 ["🤖","AR-IA con acciones","Dile «optimiza», «abre Free Fire», «activa la mira»… y lo hace."],["📱","Mi teléfono","Brillo, volumen, pantalla, letra, DPI, tema, rotación, vibración y DNS."],["📈","Monitor en vivo","Batería, temperatura, RAM y almacenamiento."],["⏱️","Prueba de rendimiento","Mide antes y después de optimizar."],["🌊","Prueba de fluidez","FPS reales y tirones de tu pantalla."],
 ["👆","Prueba táctil","Multitoque y velocidad de muestreo."],["📋","Ficha técnica","Todos los datos del equipo."],["🛡️","Apps protegidas","Las que eliges no se cierran al limpiar."],["🏆","Nivel, XP y logros","Sube de nivel usando la app."],["🎚️","Perfil por juego","Extremo para un juego, Equilibrado para otro."],["📸","Captura rápida","Desde el panel de juego."],["🌐","DNS rápido","Menos ping en juegos online."],
 ["⚡","Atajos y mosaicos","Mantén pulsado el icono, o añade mosaicos en la barra de ajustes rápidos."],["⚫","Negro puro (OLED)","Ahorra batería en pantallas AMOLED."],["🔠","Texto grande","Más legible."],["🧘","Reducir animaciones","Más batería, menos movimiento."],["📳","Vibración en la app","Toque suave, se puede apagar."],["🔔","Recordatorio de descanso","Te avisa a los 45 minutos jugando."],["⏲️","Cronómetro en partida","Para cooldowns y tiempos."],["🔄","Hz del panel al vuelo","Cambia de 60 a 120 Hz en partida."],["🖼️","Resolución al vuelo","Baja píxeles sin salir del juego."],["🌗","Tema del sistema","Claro, oscuro o automático."]];
 openSheet("novs","Novedades 2.2","24 mejoras nuevas",L.map(([i,t,d])=>`<div class="nv"><i>${i}</i><div><b>${t}</b>${d}</div></div>`).join(""),`<button class="btn f" data-act="close">¡A probar!</button>`);call("seen22")}
function tFlu(){const t=openTool(`<canvas id="fc"></canvas><div class="tl"><b>Prueba de fluidez</b><span id="fS">Mide los cuadros reales que dibuja tu pantalla</span></div><div class="res" id="fR"></div><button class="btn g s tx" data-act="toolx">Cerrar</button>`);
 const c=$("#fc"),x=c.getContext("2d");c.width=innerWidth;c.height=innerHeight;const ft=[];let last=performance.now(),t0=last,raf;
 const f=now=>{ft.push(now-last);last=now;const p=(now-t0)/1000;x.fillStyle="#0E0F13";x.fillRect(0,0,c.width,c.height);
  for(let i=0;i<16;i++){const a=p*2.1+i*.42;x.fillStyle=`hsl(${(i*24+p*70)%360} 80% 60%)`;x.beginPath();x.arc(c.width/2+Math.cos(a)*(70+i*13),c.height/2+Math.sin(a*1.25)*(70+i*13),17,0,7);x.fill()}
  $("#fS")&&($("#fS").textContent=Math.max(0,6-p).toFixed(1)+" s…");if(p<6)raf=requestAnimationFrame(f);else done()};
 const done=()=>{const a=ft.slice(6).sort((u,v)=>u-v),avg=1000/(a.reduce((s,v)=>s+v,0)/a.length),low=1000/a[Math.floor(a.length*.99)],jank=a.filter(v=>v>25).length,ok=low>=avg*.8;
  $("#fR").innerHTML=`<div class="card"><div class="h3">${ok?"Muy fluido ✅":low>=avg*.6?"Algunos tirones ⚠️":"Con tirones ❌"}</div><div class="tiles"><div class="tile"><small>FPS promedio</small><b>${avg.toFixed(0)}</b></div><div class="tile"><small>1% peor (mínimo)</small><b>${low.toFixed(0)}</b></div><div class="tile"><small>Cuadros lentos</small><b>${jank}</b></div><div class="tile"><small>Panel</small><b>${S.dev.hz} Hz</b></div></div>
  <div class="muted" style="margin-top:10px">${ok?"Los cuadros llegan parejos.":"La diferencia entre promedio y mínimo es lo que sientes como tirón. Prueba el perfil Rendimiento y baja la resolución."}</div></div>`};
 raf=requestAnimationFrame(f)}
function tTouch(){const t=openTool(`<canvas id="tc"></canvas><div class="tl"><b>Prueba táctil</b><span id="tS">Toca con varios dedos y arrastra</span></div><div class="res"><div class="card"><div class="tiles"><div class="tile"><small>Dedos a la vez</small><b id="t1">0</b></div><div class="tile"><small>Máximo detectado</small><b id="t2">0</b></div><div class="tile"><small>Muestreo (eventos/s)</small><b id="t3">0</b></div><div class="tile"><small>Cuadros/s</small><b id="t4">0</b></div></div></div></div><button class="btn g s tx" data-act="toolx">Cerrar</button>`);
 const c=$("#tc"),x=c.getContext("2d");c.width=innerWidth;c.height=innerHeight;const P=new Map();let mx=0,ev=0,fr=0,lastT=performance.now();
 const draw=()=>{x.fillStyle="rgba(14,15,19,.28)";x.fillRect(0,0,c.width,c.height);let i=0;P.forEach(p=>{x.fillStyle=`hsl(${i++*70+120} 85% 60%)`;x.beginPath();x.arc(p[0],p[1],34,0,7);x.fill()})};
 c.addEventListener("pointerdown",e=>{P.set(e.pointerId,[e.clientX,e.clientY]);mx=Math.max(mx,P.size);$("#t1").textContent=P.size;$("#t2").textContent=mx});
 c.addEventListener("pointermove",e=>{if(!P.has(e.pointerId))return;P.set(e.pointerId,[e.clientX,e.clientY]);ev+=(e.getCoalescedEvents?e.getCoalescedEvents().length:1)||1});
 const up=e=>{P.delete(e.pointerId);$("#t1").textContent=P.size};c.addEventListener("pointerup",up);c.addEventListener("pointercancel",up);
 window.__ft=setInterval(()=>{const n=performance.now(),s=(n-lastT)/1000;$("#t3")&&($("#t3").textContent=Math.round(ev/s));$("#t4")&&($("#t4").textContent=Math.round(fr/s));ev=0;fr=0;lastT=n},1000);
 const loop=()=>{if(!$("#tc"))return;fr++;draw();requestAnimationFrame(loop)};loop()}

/* ─────────── AR-IA con acciones ─────────── */
const _answer=answer;
function tryAction(raw){const q=norm(raw),on=/(activa|enciende|prende|pon|muestra)/.test(q),off=/(apaga|quita|desactiva|oculta)/.test(q);
 if(/(optimiza|optimizar|acelera|mejora mi (cel|telefono|equipo|movil))/.test(q)){setTimeout(()=>{closeChat();scan(()=>call("optimize"))},650);return"¡Va! Cierro el chat y optimizo tu "+S.dev.name+" ✨"}
 if(/(mata|limpia|cierra|libera).*(proceso|app|ram|memoria)/.test(q)){call("kill");return"Listo, limpiando lo que está en segundo plano (respeto tus apps protegidas) ✅"}
 if(/(mide|medir|benchmark|prueba de rendimiento)/.test(q)){call("bench");return"Midiendo tu rendimiento 2 segundos… el resultado aparece en Inicio 📊"}
 const m=q.match(/(abre|abrir|lanza|inicia|juega)\s+(?:el |la )?(.+)/);if(m){const w=m[2].trim(),g=S.games.find(g=>{const n=norm(g.name);return n.includes(w)||w.includes(n)});if(g){setTimeout(()=>call("launch",g.pkg),700);return"Abriendo "+g.name+" con tu configuración 🎮"}}
 const r=q.match(/resolucion.*?(\d{2,3})/);if(r&&[100,90,80,70,60].includes(+r[1])){call("setRes",+r[1]);return`Resolución global al ${r[1]}%… ${S.mode==="NONE"?"(necesito el motor conectado)":""}`}
 const pr=q.match(/modo (extremo|rendimiento|ahorro|equilibrado)/);if(pr){call("applyProfile",pr[1][0].toUpperCase()+pr[1].slice(1));return"Perfil "+pr[1]+" en marcha 🚀"}
 if(/(game space|panel gamer|panel de juego|barra de juego)/.test(q)&&(on||off)){call("toggle","gs",!off);return off?"Game Space apagado.":"Game Space encendido: desliza desde el borde para abrirlo 🎮"}
 if(/(mira|crosshair)/.test(q)&&(on||off)){call("toggle","cross",!off);return off?"Mira apagada.":"Mira encendida 🎯 (úsala solo donde el juego lo permita)"}
 if(/(contador|fps)/.test(q)&&(on||off)){call("toggle","fps",!off);return off?"Contador de FPS apagado.":"Contador de FPS encendido."}
 const b=q.match(/brillo.*?(\d{1,3})/);if(b){call("setPhone","bright",String(Math.round(Math.min(100,+b[1])*2.55)));return`Brillo al ${Math.min(100,+b[1])}% 🔆`}
 const v=q.match(/volumen.*?(\d{1,3})/);if(v){call("setPhone","vol",String(Math.min(100,+v[1])));return`Volumen al ${Math.min(100,+v[1])}% 🔊`}
 return null}
answer=function(raw){SV("chat",(+LS("chat")||0)+1);return tryAction(raw)||_answer(raw)};
INTENTS.push({id:"acciones",k:["que puedes hacer","que haces","ayuda","comandos","que sabes hacer","como funcionas"],w:4,r:()=>"Además de platicar, puedo hacer cosas por ti. Prueba escribir:\n• «optimiza mi celular»\n• «abre Free Fire»\n• «activa la mira» / «apaga la mira»\n• «activa el game space»\n• «resolución 80»\n• «modo extremo»\n• «brillo 60» · «volumen 40»\n• «limpia la RAM» · «mide mi rendimiento»"});
SUG.splice(0,SUG.length,"Optimiza mi celular","Abre Free Fire","Activa la mira","Mi cel se traba","Sensibilidad para mi equipo","Ahorrar batería","¿Qué puedes hacer?","Cuéntame un chiste");

/* ─────────── eventos de las funciones nuevas ─────────── */
const _nat=window.__native;
window.__native=function(ev,p){
 if(ev==="bench"){const b=$("#benchBtn");if(b){b.disabled=false}toast("Medición lista ✓");}
 else if(ev==="action"){if(p==="optimize")scan(()=>call("optimize"));else if(p==="gs")call("toggle","gs",true);else if(p==="cross")call("toggle","cross",true)}
 else _nat(ev,p)};
document.addEventListener("click",e=>{const b=e.target.closest("[data-act]");if(!b)return;const a=b.dataset.act,d=b.dataset;
 switch(a){
  case"bench":b.disabled=true;b.textContent="Midiendo… (2 s)";call("bench");break;case"benchReset":call("benchReset");break;
  case"tFlu":tFlu();break;case"tTouch":tTouch();break;case"tTech":sTech();break;case"tProt":sProt();break;case"toolx":closeTool();break;
  case"protTog":{const on=!b.classList.contains("on");b.classList.toggle("on",on);call("protSet",d.pkg,on);break}
  case"novs":sNovs();break;
  case"crossTg":{const on=!b.classList.contains("on");b.classList.toggle("on",on);S.cross.on=on;call("toggle","cross",on);break}
  case"cst":S.cross.cfg.style=+d.i;document.querySelectorAll('[data-act="cst"]').forEach(c=>c.classList.toggle("on",c===b));crossSave();break;
  case"ccol":S.cross.cfg.color=d.h;document.querySelectorAll('[data-act="ccol"]').forEach(c=>c.classList.toggle("on",c===b));crossSave();break;
  case"cout":{const on=!b.classList.contains("on");b.classList.toggle("on",on);S.cross.cfg.outline=on;crossSave();break}
  case"psub":psub=d.k;render();break;
  case"lkOled":case"lkBig":case"lkCalm":case"lkVibe":{const k={lkOled:"oled",lkBig:"bigtext",lkCalm:"calm",lkVibe:"vibe"}[a],on=!b.classList.contains("on");b.classList.toggle("on",on);SV(k,on?"1":"0");applyLook();break}
  case"ph":{b.parentElement.querySelectorAll(".chip").forEach(c=>c.classList.toggle("on",c===b));call("setPhone",d.k,d.v);break}
  case"phRot":case"phHap":case"phDns":{const on=!b.classList.contains("on");b.classList.toggle("on",on);call("setPhone",{phRot:"rotate",phHap:"haptic",phDns:"dns"}[a],on?"1":"0");break}
  case"dpi":call("setPhone","dpi",String(Math.max(240,Math.min(640,(PH?PH.dpi:420)+(+d.d)))));setTimeout(()=>{if(psub==="tel")phoneFill()},900);break;
  case"dpiR":call("setPhone","dpiReset","1");setTimeout(()=>{if(psub==="tel")phoneFill()},900);break;
  case"sxyR":{const c=S.gameCfg[d.pkg];c.sy=Math.round(c.sx*(+d.r));sxyUpdate(d.pkg);saveCfg(d.pkg);break}
  case"sxyL":{const c=S.gameCfg[d.pkg];c.link=!c.link;b.classList.toggle("on",c.link);if(c.link){c.sy=c.sx;sxyUpdate(d.pkg);saveCfg(d.pkg)}break}
  case"sxyCopy":{const c=S.gameCfg[d.pkg];call("copy",`Sensibilidad ${S.games.find(g=>g.pkg===d.pkg).name}: X=${c.sx} · Y=${c.sy}`,"Valores copiados");break}
  case"gcross":{const c=S.gameCfg[d.pkg],on=!b.classList.contains("on");b.classList.toggle("on",on);c.cross=on;saveCfg(d.pkg);break}
 }});
/* arranque de lo nuevo */
if(!S.cross)S.cross={on:false,cfg:JSON.parse('{"style":0,"color":"#3DDC84","size":28,"thick":2,"gap":5,"alpha":90,"ox":0,"oy":0,"outline":true}')};
render();

