"""Production web smoke test: use an isolated database. Gemini requests are mocked here."""
import os
import math
from playwright.sync_api import sync_playwright

with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path=os.getenv('CHROMIUM', '/usr/bin/chromium'), args=['--disable-dev-shm-usage'])
    ctx = browser.new_context(viewport={'width':1366,'height':940}, locale='es-MX', has_touch=True)
    p = ctx.new_page()
    p.set_default_timeout(6000)
    errors=[]
    p.on('pageerror',lambda err:errors.append(str(err)))
    calls=[]
    def hugo(route):
        if route.request.method=='GET':
            route.fulfill(json={'available':True,'service':'argentum-hugo-1'})
        else:
            calls.append(route.request.post_data_json)
            route.fulfill(json={'text':'Respuesta de prueba. <b>Solo texto.</b>'})
    p.route('**/api/hugo',hugo)
    p.goto(os.getenv('APP_ORIGIN','http://127.0.0.1:3000'))
    def ready():
        p.locator('main[aria-busy=false]').wait_for()
    def btn(s):
        return p.get_by_role('button', name=s, exact=True)
    def saved():
        p.locator('footer .save-state').filter(has_text='Guardado').wait_for()
    def close():
        p.locator('dialog[open]').last.get_by_role('button',name='Cerrar',exact=True).click()
    def value(n):
        return p.get_by_label('Valor de '+n,exact=True)
    def hold(page, t):
        r=page.bounding_box();x,y=r['x']+r['width']/2,r['y']+r['height']/2
        p.mouse.move(x,y);p.mouse.down();p.wait_for_timeout(t);p.mouse.up()
    ready()
    assert 'Free Fire' not in p.locator('body').inner_text()
    assert p.locator('nav button').all_inner_texts()==['Inicio','Juegos','Sistema','Perfil']
    assert '/inicio.mp4' in p.locator('video').get_attribute('src')
    btn('Cambiar banner').click();p.get_by_label('Imagen del banner').set_input_files('public/banners/sistema.jpg');p.locator('.banner-preview[style*="base64"]').wait_for();btn('Guardar banner').click();p.locator('.personal').wait_for()
    btn('Juegos').click();assert '/juegos.mp4' in p.locator('video').get_attribute('src');assert 'Free Fire' not in p.locator('body').inner_text()
    btn('Sistema').click();assert '/sistema.mp4' in p.locator('video').get_attribute('src');btn('Perfil').click();assert '/sistema.mp4' in p.locator('video').get_attribute('src')
    btn('Inicio').click();p.locator('.personal').wait_for();btn('Cambiar banner').click();btn('Restaurar video original').click();btn('Guardar banner').click();p.locator('video').wait_for()
    btn('Personalizar').click();btn('Subir Keymap').click();btn('Guardar (4/4)').click();assert 'Keymap' in p.locator('.jump').nth(1).inner_text()
    btn('Abrir Hugo').click();p.locator('dialog[aria-label="Hugo2.0X"]').wait_for();assert 'Gemini' not in p.locator('dialog').inner_text()
    btn('Cambiar modo de Hugo').click();p.locator('dialog .segments button').first.click();p.locator('dialog[aria-label="Hugo"]').wait_for()
    p.get_by_label('Mensaje para Hugo').fill('No me deja activar X por stream closed');btn('Enviar').click();p.locator('.model').filter(has_text='canal de comunicación').wait_for();assert len(calls)==0
    btn('Cambiar modo de Hugo').click();p.locator('dialog .segments button').last.click();p.locator('dialog[aria-label="Hugo2.0X"]').wait_for()
    p.get_by_label('Mensaje para Hugo').fill('¿Dónde está el keymap?');btn('Enviar').click();p.locator('.model').filter(has_text='<b>Solo texto.</b>').wait_for();assert len(calls)==1 and len(calls[0]['messages'])==1;btn('Editar keymap').click();btn('Táctil').click()
    print('Original navigation, banners, custom shortcuts, private local turns and cloud response: OK')
    assert value('Eje X').input_value()=='1.65'
    btn('Vincular X e Y').click();btn('Subir Eje X').click();assert value('Eje Y').input_value()=='1.70'
    btn('Bloquear coordenadas').click();assert value('Eje Y').is_disabled()
    btn('Desbloquear coordenadas').click();btn('Desvincular X e Y').click()
    value('Eje X').fill('32');value('Eje X').press('Enter');assert value('Eje X').input_value()=='8.00'
    btn('Restablecer X e Y a 1:1').click();assert value('Eje Y').input_value()=='1.00'
    p.get_by_text('Precision Vertical',exact=True).click();saved()
    btn('Probar ajustes').click();p.locator('dialog').evaluate('async el=>await Promise.all(el.getAnimations().map(a=>a.finished))');r=p.locator('canvas').bounding_box();p.mouse.move(r['x']+50,r['y']+100);p.mouse.down();p.mouse.move(r['x']+150,r['y']+95,steps=12);p.mouse.up();assert '100 px' in p.locator('.test-stats').inner_text();close()
    p.get_by_role('switch',name='Anclaje focal').click();p.locator('.zone-preview').click();assert p.get_by_label('Ancla de toque focal').input_value()=='Manual';saved()
    btn('Perfiles').click()
    with p.expect_download() as response:btn('Exportar JSON').click()
    path=response.value.path();btn('Importar perfil').click();p.get_by_label('Datos del perfil').fill('{}');btn('Revisar JSON').click();p.locator('dialog').get_by_role('alert').wait_for()
    p.locator('input[type=file]').set_input_files(path);p.locator('dialog').get_by_role('button',name='Importar perfil').click();saved();btn('Deshacer último guardado').click();btn('Deshacer').click();saved();assert btn('Deshacer último guardado').is_disabled()
    btn('Añadir juego').click();p.get_by_label('Buscar juego o paquete').fill('mine');btn('Añadir Minecraft').click();saved();assert value('Eje X').input_value()=='1.65';btn('Cambiar perfil: Minecraft').click();p.locator('dialog .game-option').first.click();assert value('Eje X').input_value()=='1.20'
    btn('Perfiles').click();btn('Añadir juego').click();p.get_by_role('switch',name='Copiar mis ajustes').click();btn('Otro juego').click();p.get_by_label('Nombre del juego').fill('Mi juego');p.get_by_label('Paquete de Android').fill('com.example.game');btn('Crear perfil').click();saved();assert value('Eje X').input_value()=='1.20'
    btn('Perfiles').click();btn('Eliminar perfil').click();btn('Eliminar').click();btn('Cambiar perfil: Perfil general').wait_for();assert not p.get_by_text('Mi juego',exact=True).count();btn('Editar perfil').click()
    print('Search, profiles, JSON, copy, removal and atomic rollback: OK')
    btn('Keymap').click();btn('Plantillas').click();p.get_by_text('Carreras',exact=True).click();btn('Usar plantilla').click();p.locator('.bindings').filter(has_text='Girar izquierda').wait_for();btn('Restaurar teclas').click();btn('Restaurar').click()
    p.get_by_label('Captura de referencia').set_input_files('public/banners/inicio.jpg');p.locator('.map-reference').wait_for();btn('Ampliar distribución').click();p.locator('dialog .map-reference').wait_for();close();btn('Quitar captura').click();assert not p.locator('.map-reference').count()
    btn('Añadir tecla').click();p.get_by_label('Acción',exact=True).fill('Cambiar arma');p.locator('dialog').get_by_role('combobox').select_option('W');btn('Guardar asignación').click();p.locator('dialog').get_by_role('alert').wait_for()
    p.locator('dialog').get_by_role('combobox').select_option('G');btn('Guardar asignación').click();assert p.locator('.key').count()==8
    r=p.locator('.key').last.bounding_box();p.mouse.move(r['x']+12,r['y']+12);p.mouse.down();p.mouse.move(r['x']-50,r['y']+55,steps=8);p.mouse.up();saved()
    btn('Probar').click();p.keyboard.press('g');assert 'Cambiar arma' in p.locator('.map-feedback').inner_text();btn('Salir de prueba').click();p.reload();ready();assert p.locator('.key').count()==8
    print('Layouts, keyboard conflicts, positioning and persistence: OK')
    btn('Calibración').click();hold(p.locator('.calib-pad'),2200);btn('Continuar').click();r=p.locator('.calib-pad').bounding_box();x,y=r['x']+r['width']/2,r['y']+r['height']/2
    p.mouse.move(x+55,y);p.mouse.down()
    for k in range(40):
        p.mouse.move(x+55*math.cos(k/3),y+55*math.sin(k/3));p.wait_for_timeout(28)
    p.mouse.up();btn('Continuar').click();r=p.locator('.calib-pad').bounding_box();cdp=ctx.new_cdp_session(p)
    cdp.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':[{'x':r['x']+120,'y':r['y']+100,'id':1},{'x':r['x']+180,'y':r['y']+130,'id':2}]})
    cdp.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]});btn('Continuar').click();p.locator('.zone-preview').click();btn('Ver resultado').click();btn('Usar perfil').click();saved();assert p.get_by_role('switch',name='Ajuste adaptativo').is_checked()
    print('Hold, drag, two simultaneous touches, anchor and suggestions: OK')
    btn('Abrir HUD y telemetría').click();p.locator('.metrics').wait_for();close();btn('Inicio').click()
    for width in (320,360,390,530,600,744,820,1024,1280,1510):
        p.set_viewport_size({'width':width,'height':800})
        assert p.evaluate('document.body.scrollWidth') <= width, width
    assert not errors,errors
    print('HUD, widths and console errors: OK')
    browser.close()
