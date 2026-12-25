"""Test the built APK WebViews without accessing a real phone or any cloud service.
Requires Chromium and Python Playwright. Device-specific hardware still needs a physical test.
"""
import os
from pathlib import Path
from zipfile import ZipFile
from tempfile import TemporaryDirectory
from playwright.sync_api import sync_playwright

# Deliberately a local fixture, not a production dependency.
bridge = r'''
window.events=[];
window.up=false;window.chosen=false;window.allow=true;
const state={accent:'#8B5CF6',mode:'NONE',modeLabel:'Sin conexión',dev:{name:'Prueba Android',soc:'Prueba',ramGb:6,hz:90,android:'14',sdk:34,tier:'A'},
  active:[],tweaks:[],groups:[],profiles:[],hintSeen:true,firstRun:false,seen22:true,seen23:true,log:[],stats:{games:0,killed:0,opt:0,applied:0},
  perms:{notif:false,overlay:false},shizuku:{},adb:{},user:'',root:false,auto:{on:false,usage:false},audio:{names:[],preset:0,gain:0},
  games:[{pkg:'com.example.car',name:'Racing'},{pkg:'com.example.garden',name:'Garden'}],gameCfg:{},
  touch:{running:false,cfg:{mx:1.6,my:1.5,link:false,zone:'right',auto:true},status:'Detenido',available:true},
  cross:{on:false,cfg:{style:0,color:'#3DDC84',size:28,thick:2,gap:5,alpha:90,ox:0,oy:0,outline:true}},
  sens:[[175,170,148,134,91,85,35]],sensLabels:['General','Punto rojo','2x','4x','AWM','Libre','Botón'],sensText:['prueba']};
window.Argentum={getState:()=>JSON.stringify(state),ready(){},seen(){},shareStyle(){},
  offlineData(){return JSON.stringify({connected:false,battery:38,temp:32,ping:46,failed:0,jitter:6})},
  monitor(){return JSON.stringify({batt:66,temp:34,ramFreeMb:2010,ramTotalMb:6000,storTotalGb:128,storFreeGb:87})},
  driverState(){return JSON.stringify(state.touch)},hugoInfo(){return JSON.stringify({available:up,allowed:allow,chosen})},
  hugoCheck(force){window.__native('hugoStatus',JSON.stringify({...JSON.parse(this.hugoInfo()),force}))},
  hugoConsent(value){window.chosen=true;window.allow=value},
  hugoAsk(id,body){window.events.push(JSON.parse(body));window.__native('hugo12',JSON.stringify({id,text:'activa la mira <strong>texto</strong>'}))},
  toggle(){window.events.push('UNEXPECTED ACTION')},openLab(page,pkg){window.called=[page,pkg]},
  listApps(){return JSON.stringify([{pkg:'com.example.car2',name:'Racing 2'},{pkg:'com.example.garden2',name:'Garden 2'}])},
  listIcons(){},setGameCfg(pkg,json){state.gameCfg[pkg]=JSON.parse(json)}};
'''
port = r'''
window.writes=0;window.AndroidLab={post(id,action,raw){const args=JSON.parse(raw);let result=true;
 if(action==='load')result={screen:'panel',pkg:'com.example.car',games:[{name:'Racing',pkg:'com.example.car'}],rows:[],appearance:{tint:1,oled:true,large:false,calm:true}};
 if(action==='mutate'){window.writes++;result={game:args.game,config:args.config,revision:args.revision+1,canRollback:true}}
 if(action==='metrics')result={display:90,mode:'NONE',status:'Detenido'};
 if(action==='openHugo')window.openHugo=true;
 setTimeout(()=>window.dispatchEvent(new CustomEvent('argentum:'+id,{detail:{result}})),10)}};
'''
with TemporaryDirectory() as temp, sync_playwright() as pw:
    with ZipFile('public/downloads/ARGENTUM-1.4.apk') as apk:
        assert {'lib/arm64-v8a/libargtouch.so','lib/armeabi-v7a/libargtouch.so'}.issubset(apk.namelist())
        assert not any(path.endswith('freefire.webp') or path.endswith('max.webp') for path in apk.namelist())
        for path in apk.namelist():
            if path.startswith('assets/app/') or path.startswith('assets/lab/'):
                assert Path('android/app/src/main',path).read_bytes()==apk.read(path)
                apk.extract(path,temp)
    browser=pw.chromium.launch(executable_path=os.getenv('CHROMIUM','/usr/bin/chromium'),args=['--disable-dev-shm-usage'])
    errors=[]
    def page(folder,script):
        p=browser.new_page(viewport={'width':394,'height':858},locale='es-MX')
        p.set_default_timeout(4500);p.on('pageerror',lambda e:errors.append(str(e)))
        p.route('https://**/*',lambda r:r.abort());p.add_init_script(script=script)
        p.goto((Path(temp)/'assets'/folder/'index.html').as_uri());return p
    p=page('app',bridge)
    p.evaluate('document.querySelector("#hgIntro")?.remove()')
    assert p.locator('.tab').all_inner_texts()==['Inicio','Juegos','Sistema','Perfil']
    for section,key in [('inicio',0),('juegos',1),('sistema',2),('perfil',2),('juegos',1)]:
        p.locator('[data-act=tab][data-id='+section+']').click()
        assert p.evaluate('document.querySelector("video").src===window.argBanners['+str(key)+']')
        assert 'Free Fire' not in p.locator('body').inner_text()
    p.locator('[data-act=tab][data-id=inicio]').click()
    assert p.locator('#p-inicio [data-lab=plugins]').count()==1
    p.locator('#p-inicio [data-lab=plugins]').click();assert p.evaluate('window.called')==['plugins','']
    p.locator('[data-act=tab][data-id=sistema]').click();assert p.locator('#p-sistema [data-lab=console]').count()==1
    p.locator('[data-act=tab][data-id=juegos]').click()
    p.locator('#hgBanPick').click();p.locator('#hgBanFile').set_input_files('public/banners/inicio.jpg');p.locator('#hgBan video').wait_for(state='hidden');assert 'base64' in p.locator('#hgBan').get_attribute('style')
    p.locator('#hgBanPick').click();p.locator('#bnOriginal').click();p.locator('#hgBan video').wait_for(state='visible');assert 'base64' not in p.locator('#hgBan').get_attribute('style')
    p.locator('[data-act=addGame]').first.click();p.locator('#gameSearch').fill('garden');p.locator('#appList [data-act=pickApp]').first.wait_for();assert 'Racing' not in p.locator('#appList').inner_text();p.evaluate('closeSheet()')
    p.locator('[data-k=tactil]').first.click();p.locator('#p-juegos [data-lab=panel]').first.click();assert p.evaluate('window.called')==['panel','']
    p.evaluate('sGame("com.example.car")');assert not p.locator('#ffOptions').count();p.locator('#sheet [data-lab=keymap]').click();assert p.evaluate('window.called')==['keymap','com.example.car']
    p.locator('[data-act=chat]').first.click();p.locator('#chatIn').fill('No noto la sensibilidad, error stream closed');p.locator('#chatIn').press('Enter');p.locator('.m.ai').filter(has_text='canal de comunicación').wait_for();assert not p.evaluate('events.length')
    p.locator('#chatIn').fill('¿Por qué tengo ping alto?');p.locator('#chatIn').press('Enter');p.locator('.m.ai').filter(has_text='46 ms').wait_for()
    p.locator('#chatIn').fill('¿Puedo subir de 30 a 100 FPS en ultra?');p.locator('#chatIn').press('Enter');p.locator('.m.ai').filter(has_text='Hz y FPS').wait_for()
    assert not p.evaluate('events.length')
    p.evaluate('window.up=true');p.locator('#hugoMode').click();p.locator('#chat .h3').filter(has_text='Hugo2.0X').wait_for()
    p.locator('#chatIn').fill('¿Cómo abro el keymap?');p.locator('#chatIn').press('Enter');p.locator('.m.ai').filter(has_text='<strong>texto</strong>').wait_for()
    assert len(p.evaluate('events'))==1 and p.evaluate('events[0].messages.length')==1
    assert 'Gemini' not in p.locator('#chat').inner_text()
    assert not p.evaluate('events[0].context.diagnostics')
    p.close();print('APK: sections, three original videos, chooser, per-game editor, local and remote chats: OK')
    p=page('lab',port);p.locator('main[aria-busy=false]').wait_for()
    p.get_by_label('Cambiar perfil: Racing').wait_for();p.locator('html.black[data-tint="1"]').wait_for()
    p.get_by_label('Subir Eje X',exact=True).click(click_count=3);p.locator('footer .save-state').filter(has_text='Guardado').wait_for();p.wait_for_timeout(520);assert p.evaluate('writes')==1
    p.get_by_label('Abrir Hugo',exact=True).click();p.wait_for_timeout(120);assert p.evaluate('Boolean(window.openHugo)')
    assert not errors,errors
    print('APK: editor assets, selected game, inherited style, debounce and routing to the same chat: OK')
    browser.close()
