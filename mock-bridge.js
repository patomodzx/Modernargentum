// Puente de PRUEBA: solo para previsualizar la interfaz en un navegador (no se incluye en el APK).
(function(){
  const T=(id,title,desc,risk,boost,on)=>({id,title,desc,risk,boost,on});
  const tweaks=[T("anim_fast","Animaciones a 0.5×","Toda la interfaz se mueve el doble de rápido.",0,8,true),T("anim_off","Animaciones desactivadas","Cero animaciones: respuesta instantánea.",2,12,false),
   T("fast_longpress","Pulsación larga en 300 ms","Los toques largos responden antes.",0,2,false),T("show_touches","Mostrar toques","Punto visual donde tocas la pantalla.",0,0,false),
   T("hz_max","Refresco máximo fijo","El panel se queda siempre en sus Hz más altos.",1,14,true),T("force_gpu","Dibujado por GPU forzado","La interfaz se renderiza con la GPU.",1,10,false),
   T("pointer_fast","Puntero a velocidad máxima","Ratón, stylus y trackpad al tope (7).",0,3,true),T("sound_fx_off","Sonidos del sistema OFF","Sin clics táctiles: menos latencia de entrada.",0,1,false),
   T("wifi_scan_off","Escaneo WiFi en reposo OFF","Radios en silencio con la pantalla apagada.",0,4,true),T("captive_portal_off","Sin sondeo de portal cautivo","Menos peticiones de red en segundo plano.",0,3,false),
   T("perf_mode","Modo rendimiento fijo","El SoC deja de recortar frecuencia por ahorro.",1,16,true),T("low_power_off","Ahorro de energía desactivado","Evita que el modo ahorro limite la CPU.",0,5,true),
   T("max_cached","64 procesos en caché","Menos recargas al cambiar entre apps.",1,7,false),T("stay_awake","Pantalla encendida al cargar","Útil para tablets y paneles fijos.",0,0,false)];
  const groups=[{title:"Animaciones",ids:["anim_fast","anim_off","fast_longpress","show_touches"]},{title:"Pantalla",ids:["hz_max","force_gpu"]},{title:"Entrada",ids:["pointer_fast","sound_fx_off"]},{title:"Red",ids:["wifi_scan_off","captive_portal_off"]},{title:"CPU y memoria",ids:["perf_mode","low_power_off","max_cached"]},{title:"Sistema",ids:["stay_awake"]}];
  const sens=[[178,166,152,128,76,100,36],[190,180,158,124,70,100,32],[170,160,156,142,86,100,40],[160,152,146,136,98,108,42]];
  const st={accent:"#3DDC84",lowEnd:false,user:"",hintSeen:false,mode:"NONE",modeLabel:"Sin conexión",
   dev:{name:"Oppo CPH2363",soc:"Dimensity 900",hz:90,ramGb:6,sdk:34,android:"14",tier:"A"},
   shizuku:{installed:true,running:false,granted:false},adb:{paired:false,connected:false},root:false,perms:{notif:true,overlay:false},
   active:["anim_fast","hz_max","pointer_fast","wifi_scan_off","perf_mode","low_power_off"],tweaks,groups,
   profiles:[{name:"Equilibrado",desc:"Día a día"},{name:"Rendimiento",desc:"El punto dulce"},{name:"Extremo",desc:"Modo torneo"},{name:"Ahorro",desc:"Autonomía"}],
   games:[{name:"Free Fire",pkg:"com.dts.freefireth",icon:null},{name:"Call of Duty Mobile",pkg:"com.activision.callofduty.shooter",icon:null},{name:"Genshin Impact",pkg:"com.miHoYo.GenshinImpact",icon:null}],
   gameCfg:{},cross:{on:false,cfg:{style:0,color:"#3DDC84",size:28,thick:2,gap:5,alpha:90,ox:0,oy:0,outline:true}},stats:{opt:3,killed:64,games:6,applied:27,bench:1},protCount:2,seen22:true,bench:{a:"5120|21400|8",b:""},touch:{cfg:{mx:6,my:6,link:true,zone:"right",zx0:.5,zx1:1,zy0:0,zy1:1,auto:true},running:false,status:"Detenido",available:true,global:false},auto:{on:false,usage:false,gs:false,game:""},sat:100,audio:{preset:0,gain:0,names:["Apagado","Pasos y disparos","Graves potentes","Voces claras"]},seen23:true,pingMs:-1,gs:false,fps:false,dnd:false,pairStatus:"Sin iniciar",
   sensLabels:["General","Punto rojo","Mira 2×","Mira 4×","Francotirador (AWM)","Mira libre","Botón de disparo"],sens,sensText:["a","b","c","d"],
   log:["14:02:11  ARGENTUM 2.1 · Oppo CPH2363 · 90 Hz · 6 GB","14:02:30  ── Optimización completa","14:02:31  ✓ Animaciones a 0.5× · verificado animator_duration_scale=0.5"]};
  const ev=(n,p)=>setTimeout(()=>window.__native&&window.__native(n,p),30);
  const noop=n=>(...a)=>{console.log("[bridge]",n,a);};
  window.Argentum={touchSet:(j)=>{st.touch.cfg=JSON.parse(j)},touchStart:()=>{st.touch.running=true;ev("toast","Sensibilidad táctil activa");ev("state")},touchStop:()=>{st.touch.running=false;ev("state")},autoSet:(on)=>{st.auto.on=on;ev("state")},autoGs:(on)=>{st.auto.gs=on;ev("state")},usageSettings:noop("usage"),satSet:noop("sat"),audioSet:(p,g)=>{st.audio.preset=p;st.audio.gain=g;ev("state")},pingNow:()=>setTimeout(()=>ev("ping","34"),400),seen23:noop("seen23"),touchPause:noop("tp"),getState:()=>JSON.stringify(st),monitor:()=>JSON.stringify({batt:76,temp:33.4,cpu:39.2,charging:true,ramFreeMb:2100,ramTotalMb:5600,storFreeGb:48,storTotalGb:128}),tech:()=>JSON.stringify([["Modelo","Oppo CPH2363"],["Procesador (SoC)","Dimensity 900"],["Núcleos","8"],["Memoria RAM","6 GB (2100 MB libres)"],["Pantalla","1080×2400 · 420 dpi · 90 Hz"],["Android","14 (API 34)"]]),phone:()=>JSON.stringify({bright:140,brightAuto:false,timeout:60000,font:1,rotate:true,haptic:true,vol:55,dpi:420,night:0,dns:"off"}),bench:()=>setTimeout(()=>{st.bench.b="6240|25100|8";ev("bench","{}");ev("state")},500),benchReset:()=>{st.bench={a:"",b:""};ev("state")},setPhone:noop("setPhone"),crossSet:(j)=>{st.cross.cfg=JSON.parse(j)},protList:()=>JSON.stringify([{pkg:"com.whatsapp",name:"WhatsApp",on:true,icon:null},{pkg:"com.spotify",name:"Spotify",on:false,icon:null}]),protSet:noop("protSet"),seen22:noop("seen22"),ready:noop("ready"),seen:()=>{st.hintSeen=true},
   optimize:()=>{st.mode="ADB";st.modeLabel="Depuración inalámbrica";ev("toast","Listo: 6 ajustes aplicados");ev("state")},
   setTweak:(id,on)=>{const t=st.tweaks.find(x=>x.id===id);t.on=on;st.active=st.tweaks.filter(x=>x.on).map(x=>x.id);ev("state")},
   setAccent:h=>{st.accent=h;ev("state")},setName:n=>{st.user=n;ev("state")},
   listApps:()=>JSON.stringify(["WhatsApp","Chrome","Spotify","Roblox","Brawl Stars","Minecraft"].map((n,i)=>({name:n,pkg:"com.app"+i,icon:null}))),
   pair:()=>{ev("pair","Buscando el servicio de emparejamiento…")},
   kill:()=>ev("toast","RAM liberada (42 apps)"),trim:noop("trim"),fixNotif:noop("fixNotif"),fixOverlay:noop("fixOverlay"),toggle:noop("toggle"),
   applyProfile:noop("applyProfile"),restore:noop("restore"),setRes:noop("setRes"),copy:(t,m)=>ev("toast",m),launch:noop("launch"),addGame:noop("addGame"),
   setGameCfg:(pkg,j)=>{st.gameCfg[pkg]=JSON.parse(j)},verifyGame:noop("verifyGame"),playGame:noop("playGame"),shizuku:noop("shizuku"),devSettings:noop("devSettings"),reconnect:noop("reconnect"),
   exportProfile:noop("export"),importProfile:noop("import"),clearLog:noop("clearLog"),whatsapp:noop("wa"),exit:noop("exit")};
})();
