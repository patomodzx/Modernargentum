/* ARGENTUM 1.4 · adiciones a la interfaz original de la APK. */
(() => {
  'use strict';
  let icons=null;
  window.lazyIcons = root => {
    icons?.disconnect();
    if (!window.Argentum?.listIcons) return;
    icons=new IntersectionObserver(entries=>{
      const pkgs=[];
      for (const entry of entries) if (entry.isIntersecting) {pkgs.push(entry.target.dataset.iconFor);icons.unobserve(entry.target);}
      while(pkgs.length)call('listIcons',JSON.stringify(pkgs.splice(0,18)));
    },{root:$('#sheet .bd'),rootMargin:'120px'});
    root.querySelectorAll('[data-icon-for]').forEach(item=>icons.observe(item));
  };
  const syncStyle=()=>{
    if (window.Argentum?.shareStyle) call('shareStyle',LS('oled')==='1',LS('bigtext')==='1',LS('calm')==='1');
  };
  document.addEventListener('click',e=>{if(e.target.closest('[data-act=lkCalm],[data-act=lkOled],[data-act=lkBig]'))syncStyle();});
  syncStyle();
  const previousNative = window.__native;
  const previousAsk = ask;
  const previousOpen = openChat;
  const history = [];
  let mode = { available:false, allowed:true, chosen:false }, pending = null, serial = 0;
  let checking = false;
  const cloud = () => mode.available && mode.allowed;
  const chat = $('#chat');
  const choose = document.createElement('button'); choose.id = 'hugoMode';
  const label = chat.querySelector('.hd .h3');
  const notice = document.createElement('div'); notice.id = 'hugoDisclosure';
  const clear = document.createElement('button'); clear.textContent = 'Borrar chat';
  clear.onclick = () => {
    if (pending) return;
    history.length = 0; $('#msgs').textContent=''; bubble('Listo. ¿Qué quieres saber?',false);
  };
  chat.querySelector('.hd .x').before(choose); $('#sug').before(notice);
  function refreshMode(data) {
    mode = data || J('hugoInfo') || mode;
    label.textContent = cloud() ? 'Hugo2.0X' : 'Hugo';
    $('#chatSub').textContent = cloud() ? 'En línea' : checking ? 'Conectando…' : 'En tu dispositivo';
    choose.textContent = cloud() ? 'Hugo' : 'Hugo2.0X';
    choose.setAttribute('aria-label', 'Cambiar a '+choose.textContent);
    choose.disabled = !!pending || checking;
    notice.textContent = cloud() && !mode.chosen ? 'Al enviar, tu consulta y los ajustes X/Y se procesan en línea con Google. Para quedarte en local, toca Hugo.' : '';
    notice.hidden = !notice.textContent;
  }
  function check(force) {
    if (checking || !window.Argentum?.hugoCheck) return;
    checking = true; refreshMode(); call('hugoCheck',force);
  }
  choose.onclick = () => {
    if (pending || checking) return;
    if (cloud()) { call('hugoConsent',false); refreshMode(); return; }
    if (!mode.available) { check(true); return; }
    const question = $('#cloudQuestion');
    if (question) { question.remove(); return; }
    const prompt = document.createElement('div'); prompt.id='cloudQuestion'; prompt.className='note'; prompt.style.cssText='margin:4px 14px 8px;padding:12px;flex:none';
    prompt.textContent='Hugo2.0X procesa hasta nueve mensajes en línea y los ajustes X/Y con Google. Tus mensajes locales no se envían.';
    for (const allow of [true,false]) {
      const b=document.createElement('button'); b.className='btn t s'; b.style.cssText='margin-top:8px;display:inline-flex;margin-right:6px';
      b.textContent=allow?'Usar Hugo2.0X':'Cancelar';
      b.onclick=()=>{if(allow)call('hugoConsent',true);prompt.remove();refreshMode()};prompt.append(b);
    }
    $('#sug').before(prompt);
  };
  openChat = function() {
    const fresh=!chatBooted;
    previousOpen();
    if (fresh) $('#sug').append(clear);
    refreshMode();
    if (mode.allowed || !mode.chosen) check(false);
  };
  function openEditor(screen, pkg) {
    flushTouch();
    if (sheetKey) closeSheet();
    call('openLab',screen,pkg||'');
  }
  document.addEventListener('click', e => {
    const button = e.target.closest('[data-lab]');
    if (button) openEditor(button.dataset.lab,button.dataset.pkg);
    const hide = e.target.closest('[data-hide-game]');
    if (hide) { closeSheet(); call('hideGame',hide.dataset.hideGame); }
    const copy = e.target.closest('[data-to-mult]');
    if (!copy) return;
    const pkg = copy.dataset.toMult, c = S.gameCfg[pkg];
    if (c.lab) return toast('Perfil avanzado vinculado. Cambia X/Y en el panel gamer.');
    c.tx = Math.max(.5, Math.min(2,c.sx/100)); c.ty = Math.max(.5, Math.min(2,c.sy/100)); c.tLink = c.tx === c.ty;
    saveCfg(pkg); sGame(pkg);
    toast(`Copiado: X ${fm(c.tx)} · Y ${fm(c.ty)}${c.tOn ? '' : ' · activa el multiplicador propio'}`);
  });
  function local(q,facts,prev) {
    const result = HugoLocal.localReply(q,facts,prev);
    if (result.startsWith('En modo local no tengo')) {
      const reply = _ans(q);
      return /^(Te leo|Va\. Cuéntame|Anotado|Cuéntame un poco|No te cacho|Buena pregunta|Eso se sale)/.test(reply) ? result : reply;
    }
    return result;
  }
  function finish(id,text,problem) {
    if (!pending || pending.id !== id) return;
    const { marker,timer,fallback,online,question } = pending;
    pending = null; marker.remove(); clearTimeout(timer);
    $('#chatForm button').disabled = false; $('#chatIn').disabled = false; clear.disabled=false;
    const reply = text || fallback;
    bubble((problem ? problem + ' Respuesta de Hugo local:\n\n' : '') + reply,false);
    const step=HugoLocal.nextStep(question);
    if(step){
      const action=document.createElement('button');action.className='btn t s';action.style.marginBottom='10px';action.textContent=step.label+' ›';
      action.onclick=()=>{
        closeChat();
        if(step.id==='info'){sConnect();return;}
        if(step.id==='juegos'||step.id==='mira'){gsub=step.id;go('juegos');return;}
        if(step.id==='live'){go('inicio');return;}
        if(['keymap','profiles','calibration','test','performance','plugins','diagnostics','console','hud'].includes(step.id))openEditor(step.id,'');
      };
      $('#msgs').append(action);$('#msgs').scrollTop=1e9;
    }
    const sent=!!text && online;
    history.push({role:'user',text:question,online:sent},{role:'model',text:reply.slice(0,2200),online:sent});
    if(history.length>18) history.splice(0,history.length-18);
    refreshMode();
  }
  ask = function(raw) {
    const q=raw.trim().slice(0,1800); if (!q || pending) return;
    const n=norm(q).trim();
    if (n==='mis juegos') {closeChat();gsub='juegos';go('juegos');return;}
    if (n==='abrir keymap' || n==='calibrar pantalla') {closeChat(); openEditor(n==='abrir keymap'?'keymap':'calibration','');return;}
    // Only direct commands from the user take the legacy action path. A server response is always text.
    if (!/[?¿]/.test(q) && /^(?:voy a jugar|modo hugo|optimiza(?: mi (?:celular|telefono))?|limpia (?:la )?ram|abre [\w ]{1,60}|(?:activa|apaga|enciende|desactiva) (?:la mira|el game space|el contador|los fps)|(?:resolucion|brillo|volumen) \d{1,3}|modo (?:extremo|rendimiento|equilibrado|ahorro))$/.test(n)) {previousAsk(q);return;}
    const c=TC(); const facts={native:true,hz:S.dev.hz,x:c.mx,y:c.link?c.mx:c.my,enabled:S.touch.running};
    const prev=history.length>1?history[history.length-2].text:'';
    const diagnostics=window.Argentum?.offlineData ? J('offlineData') : undefined;
    const fallback=local(q,{...facts,diagnostics},prev);
    bubble(q,true);
    const marker=document.createElement('div');marker.className='m ai typing';marker.innerHTML='<i></i><i></i><i></i>';
    $('#msgs').append(marker);$('#msgs').scrollTop=1e9;
    const id=++serial, online=cloud();
    pending={id,marker,fallback,online,question:q,timer:setTimeout(()=>finish(id,'','Hugo2.0X tardó demasiado.'),25000)};
    $('#chatForm button').disabled=true;$('#chatIn').disabled=true;clear.disabled=true;choose.disabled=true;
    if (online) {
      if(!mode.chosen) call('hugoConsent',true);
      const messages=history.filter(m=>m.online).slice(-8).map(({role,text})=>({role,text}));
      messages.push({role:'user',text:q});
      call('hugoAsk',id,JSON.stringify({messages,context:facts}));
    } else finish(id,'','');
  };
  window.__native = function(event,data) {
    if(event==='action' && data==='connect'){if(sheetKey)closeSheet();sConnect();return;}
    if(event==='action' && data==='touch'){gsub='tactil';go('juegos');return;}
    if(event==='action' && data==='hugo'){if(sheetKey)closeSheet();openChat();return;}
    if(event==='icons') {
      if(sheetKey!=='add')return;
      const images=JSON.parse(data);
      document.querySelectorAll('#appList [data-icon-for]').forEach(el=>{
        const value=images[el.dataset.iconFor];if(!value)return;
        el.textContent='';el.style.backgroundImage='url(data:image/png;base64,'+value+')';
      });return;
    }
    if(event==='hugoStatus') {
      checking=false;
      try {const result=JSON.parse(data);refreshMode(result);if(!result.available && result.force)bubble('Hugo2.0X no está disponible ahora. Sigo aquí en modo local.',false);else if(result.available && result.force && !result.allowed)choose.click();}catch{refreshMode();}
      return;
    }
    if(event==='hugo12') {
      try{const d=JSON.parse(data);finish(d.id,d.text,d.error);}catch{if(pending)finish(pending.id,'','Respuesta incompleta.');}
      return;
    }
    if(event==='state'){flushTouch();refreshMode();}
    if(event==='back') {
      for(const id of ['#wG']) {const el=$(id);if(el && el.style.display && el.style.display!=='none'){el.style.display='none';return;}}
    }
    previousNative(event,data);
  };
  setInterval(()=>{
    if(document.hidden || tab!=='juegos' || gsub!=='tactil')return;
    const box=$('#driverStatus');if(!box)return;
    const driver=J('driverState');if(!driver)return;
    box.textContent=driver.status;
    if(S.touch.running!==driver.running){S.touch.running=driver.running;S.touch.status=driver.status;render();}
  },1800);
  refreshMode();
})();

// Keep the original three MP4s, the original positions and the previous personal image if one exists.
(() => {
  const banner=$('#hgBan'), video=banner.querySelector('video'), picker=$('#hgBanFile'), button=$('#hgBanPick');
  const videos=window.argBanners;
  const active=()=>document.querySelector('.page.on')?.id.slice(2)||'inicio';
  const lessMotion=matchMedia('(prefers-reduced-motion: reduce)');
  let edited='inicio', cur=-1;
  const update=()=>{
    const section=active(), index=section==='juegos'?1:section==='inicio'?0:2;
    const custom=BannerTools.loadBanner(section);
    const pause=lessMotion.matches||LS('calm')==='1'||LS('bannerPause')==='1';
    banner.style.backgroundSize='cover';banner.style.backgroundPosition='center';
    banner.style.backgroundImage=custom?`url("${custom}")`:'none';video.style.display=custom?'none':'';
    if (index!==cur) {cur=index;video.src=videos[index];video.muted=true;}
    if(custom||pause||document.hidden||$('#chat').classList.contains('on'))video.pause();
    else video.play().catch(()=>{});
  };
  document.querySelectorAll('.page,#chat').forEach(p=>new MutationObserver(update).observe(p,{attributes:true,attributeFilter:['class']}));
  document.addEventListener('visibilitychange',update);
  document.addEventListener('click',e=>{if(e.target.closest('[data-act=lkCalm]'))update();});
  button.onclick=()=>{
    edited=active();
    openSheet('banner','Banner de '+BannerTools.labels[edited],'Solo cambia el fondo de esta sección.',`<button class="btn f" id="bnChoose">Elegir imagen</button><button class="btn t" style="margin:10px 0" id="bnOriginal">Restaurar video original</button><button class="btn g" id="bnPause">${LS('bannerPause')==='1'?'Reanudar videos':'Pausar videos'}</button>`,`<button class="btn o" data-act="close">Cerrar</button>`);
    $('#bnChoose').onclick=()=>picker.click();
    $('#bnOriginal').onclick=()=>{try{BannerTools.saveBanner(edited,'');closeSheet();update();toast('Banner original restaurado');}catch(e){toast(e.message)}};
    $('#bnPause').onclick=()=>{SV('bannerPause',LS('bannerPause')==='1'?'0':'1');closeSheet();update();};
  };
  picker.onchange=async()=>{
    const file=picker.files[0]; if(!file)return;
    picker.value='';
    try{const picture=await BannerTools.picture(file);BannerTools.saveBanner(edited,picture);closeSheet();update();toast('Banner guardado');}
    catch(e){toast(e.message);}
  };
  video.removeAttribute('autoplay'); update();
})();
