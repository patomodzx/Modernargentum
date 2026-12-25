"""Test the edge game panel, validated plugin archive, frame card, and database isolation."""
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZipFile
from playwright.sync_api import sync_playwright
import os

with sync_playwright() as pw, TemporaryDirectory() as tmp:
    b=pw.chromium.launch(executable_path=os.getenv('CHROMIUM','/usr/bin/chromium'),args=['--disable-dev-shm-usage'])
    p=b.new_page(viewport={'width':1340,'height':880},locale='es-MX',has_touch=True)
    p.set_default_timeout(5200);errors=[];p.on('pageerror',lambda e:errors.append(str(e)))
    def button(text,root=p):return root.get_by_role('button',name=text,exact=True)
    def ready():p.locator('main[aria-busy=false]').wait_for()
    def saved():p.locator('footer .save-state').filter(has_text='Guardado').wait_for()
    def close():button('Cerrar',p.locator('dialog[open]').last).click()
    app=os.getenv('APP_ORIGIN','http://127.0.0.1:3000')
    p.goto(app);ready()
    tab=p.locator('.edge-tab');r=tab.bounding_box();assert abs(r['x']+r['width']-1340)<1
    x=r['x']+9;y=r['y']+24;p.mouse.move(x,y);p.mouse.down();p.mouse.move(x,y+100,steps=12);p.mouse.up();assert tab.bounding_box()['y']>r['y']+40
    tab.click();drawer=p.locator('dialog.edge-drawer');drawer.wait_for();drawer.evaluate('async el=>await Promise.all(el.getAnimations().map(a=>a.finished))')
    r=drawer.bounding_box();assert abs(r['x']+r['width']-1340)<1
    button('Cambiar de borde').click();p.locator('dialog.on-left').wait_for();drawer.evaluate('async el=>await Promise.all(el.getAnimations().map(a=>a.finished))');assert drawer.bounding_box()['x']==0
    p.locator('.drawer-nav button').nth(1).click();button('Máx. FPS',drawer).click();p.wait_for_timeout(680);assert drawer.locator('select').nth(2).input_value()=='60';close()
    p.reload();ready();p.locator('.edge-left').wait_for();assert abs(p.locator('.edge-tab').bounding_box()['x'])<1
    assert p.locator('.mode-select[aria-pressed=true]').inner_text()=='Máx. FPS'
    button('Optimizar ahora').click();p.get_by_role('switch',name='Reglas de batería').click();p.get_by_label('Al conectar el cargador',exact=True).select_option('speed');saved()
    button('Revisar perfil').click();assert '60 %' in p.locator('dialog').inner_text();close()
    print('Dock, vertical position, live configuration, per-game save: OK')
    button('Plugins').click();p.locator('.catalog-item').first.click()
    with p.expect_download() as package:button('Exportar ZIP').click()
    plugin=package.value.path();assert set(ZipFile(plugin).namelist())=={'module.prop','argentum.json'}
    file=p.get_by_label('Archivo de plugin')
    bad=Path(tmp)/'ignored.zip'
    with ZipFile(bad,'w') as z:z.writestr('service.sh','not supported');z.writestr('argentum.json','{}')
    file.set_input_files(bad);p.locator('.modules .warning').wait_for();assert p.locator('.module-item').count()==0
    file.set_input_files(plugin);button('Instalar plugin').click();switch=p.locator('.module-item .switch').first;assert switch.get_attribute('aria-checked')=='false';switch.click();saved();p.reload();ready();assert switch.get_attribute('aria-checked')=='true'
    button('Consola').click();button('plan').click();assert 'Sin distracciones: Sí' in p.locator('.terminal').inner_text();p.locator('form input').fill('unrecognized');button('Consultar').click();assert 'No admitido' in p.locator('.terminal').inner_text()
    button('Plugins').click();button('Eliminar Concentración').click();button('Eliminar').click();saved();assert not p.locator('.module-item').count()
    print('Plugin validation, installation, toggle, console, uninstall: OK')
    button('FPS y red').click();button('Probar conexión').click();p.locator('.ping-bars').wait_for(timeout=14500);assert p.locator('.ping-bars>span').count()==7
    button('Comparar · 10 s').click();p.locator('.pace-summary').wait_for(timeout=15500);assert not p.locator('html.calm').count()
    assert p.locator('.report-tabs button').count()==2
    with p.expect_download() as card:button('Tarjeta PNG con QR del perfil').click()
    assert card.value.path().read_bytes().startswith(b'\x89PNG')
    code=p.get_by_label('Código del preset').input_value();assert 'argentum.preset/1' in code
    button('Perfiles').click();button('Importar perfil').click();p.get_by_label('Datos del perfil').fill(code);button('Revisar JSON').click();button('Copiar gráficos').click();saved();button('FPS y red').click()
    button('Banco de pruebas').click();p.get_by_label('Modelo o juego').fill('sincoincidencia');assert not p.locator('.book-dialog .catalog-item').count();p.get_by_label('Modelo o juego').fill('');p.locator('.book-dialog .catalog-item').first.click();button('Copiar ajustes').click();p.locator('.power-head').wait_for()
    button('Calibración').click();button('Mapa de contacto y cortes').click();button('Trazo continuo').click();r=p.locator('canvas').bounding_box();p.mouse.move(r['x']+30,r['y']+30);p.mouse.down();p.mouse.move(r['x']+160,r['y']+85,steps=14);p.mouse.up();button('Cancelar').click();close()
    other=b.new_page();other.goto(app);other.locator('main[aria-busy=false]').wait_for();assert other.locator('.mode-select[aria-pressed=true]').inner_text()=='Equilibrado'
    assert not errors,errors
    print('Frame-time comparison, graph, QR image, network, contact heatmap, browser isolation: OK')
    b.close()
