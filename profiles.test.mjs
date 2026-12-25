import test from 'node:test';
import assert from 'node:assert/strict';
import { applyPreset, baseline, catalog, filterCatalog, general, curves, defaultProfile, fresh, games, portable, profileSchema, region, selectedPreset, suggestedRate, transform } from '../src/lib/profile.ts';
import { localReply, nextStep } from '../src/lib/hugo.ts';

import { layouts } from '../src/lib/key-layouts.ts';
import { videoKey } from '../src/lib/banner.ts';
import { readFileSync, readdirSync } from 'node:fs';

test('default library is neutral, optional games are searchable by name or package', () => {
  assert.deepEqual(games,[general]);
  assert.equal(general.name,'Perfil general');
  assert.ok(catalog.length >= 14);
  assert.equal(new Set(catalog.map(g=>g.pkg)).size,catalog.length);
  assert.equal(filterCatalog('free fire').length,2);
  assert.equal(filterCatalog('pokemon')[0].name,'Pokémon GO');
  assert.equal(filterCatalog('codm')[0].pkg,'com.activision.callofduty.shooter');
  assert.equal(filterCatalog('com.roblox.client')[0].name,'Roblox');
});
test('all three original video banners match the Android assets byte-for-byte',()=>{
  const html=readFileSync('android/app/src/main/assets/app/index.html','utf8');
  const videos=[...html.matchAll(/data:video\/mp4;base64,([a-zA-Z0-9+/=]+)/g)].map(m=>Buffer.from(m[1],'base64'));
  assert.equal(videos.length,3);
  for(const [i,k] of ['inicio','juegos','sistema'].entries()) assert.ok(readFileSync(`public/banners/${k}.mp4`).equals(videos[i]));
  assert.equal(videoKey('perfil'),'sistema');
  assert.equal(readdirSync('public/banners').length,6);
});
test('preset key layouts are unique, valid and independent of package',()=>{
  const choices=layouts(defaultProfile.keys);
  assert.equal(choices.length,4);
  for (const {keys} of choices) assert.equal(profileSchema.safeParse({...defaultProfile,keys}).success,true);
  assert.equal(nextStep('¿Dónde cambio el keymap?').id,'keymap');
  assert.match(nextStep('¿dónde se calibra?').path,/Juegos/);
  assert.equal(nextStep('un tema general'),null);
});

test('JSON round-trip and four deterministic profiles', () => {
  for (const game of [...games,...catalog]) {
    const row = fresh(game);
    for (let i = 0; i < 4; i++) {
      const config = applyPreset(row.config,i);
      const data = {format: 'argentum/1', game, config};
      assert.deepEqual(portable.parse(JSON.parse(JSON.stringify(data))), data);
      assert.equal(selectedPreset(config), i);
    }
  }
});
test('invalid profiles are rejected, not coerced into device commands', () => {
  for (const invalid of [{mx: 8.1}, {mx: NaN}, {my: -1}, {rate: 144}, {lift: 122}, {zone:'otro'}, {zx0: .98}, {linked:true}, {keys: [...defaultProfile.keys,defaultProfile.keys[0]]}, {cmd: 'unexpected'}]) {
    assert.equal(profileSchema.safeParse({...defaultProfile,...invalid}).success,false);
  }
  assert.equal(portable.safeParse({format:'argentum/1',game:{pkg:'abc',name:'bad'},config:defaultProfile}).success,false);
});
test('native line and upward lift are independent of horizontal motion', () => {
  const run = (p,x,y) => transform(p,x,y,4,1080,120,[0,0]);
  assert.deepEqual(run({...defaultProfile,enabled:false},5,10),[5,10]);
  assert.deepEqual(run({...baseline,enabled:true},4,7),[4,7]);
  const p = {...baseline,enabled:true,mx:1.25,my:2,lift:50};
  assert.deepEqual(run(p,4,-5),[5,-15]);
  assert.deepEqual(run(p,4,5),[5,10]);
  assert.deepEqual(run({...p, my:8},4,-5),[5,-40]);
  assert.ok(run({...p,curve:curves[2]},1,0)[0]<1);
});
test('filter time base follows refresh, does not fabricate extra samples', () => {
  assert.deepEqual([60,90,120,144].map(suggestedRate),[240,360,480,720]);
  const p={...defaultProfile,adaptive:true};
  assert.ok(transform(p,3,1,4,1080,144,[0,0])[0] > transform(p,3,1,4,1080,60,[0,0])[0]);
});
test('anchor coordinates match the Android encoding', () => {
  const r=region({...defaultProfile,focus:true,width:'Medio',anchor:'Manual',fx:.6,fy:.4});
  assert.deepEqual(Object.values(r).map(x=>+x.toFixed(5)),[.6625,.9375,.09,.71,.8,.4]);
  for (const zone of ['Derecha','Izquierda']) for (const width of ['Angosto','Medio','Ancho','Zona']) {
    const b=region({...defaultProfile,zone,width,focus:true,anchor:'Apex'});
    assert.ok(b.x0>=0 && b.y0>=0 && b.x1<=1 && b.y1<=1 && b.x1>b.x0 && b.y1>b.y0);
    assert.ok(zone==='Derecha' ? b.x0>=.5 : b.x1<=.5);
  }
});
test('Hugo prioritizes the connection problem even if sensitivity is mentioned', () => {
  const q='No me deja activar la sensibilidad Y y X por algo de stream closed';
  assert.match(localReply(q,{native:true}),/Reconectar/);
  assert.match(localReply('Sigue sin funcionar',{native:true},q),/canal/);
  assert.match(localReply('¿Cómo edito el keymap?',{native:false}),/Añadir tecla/);
});

test('offline Hugo separates a follow-up from a new device problem',()=>{
  const f={native:true,hz:120,diagnostics:{ping:46,battery:38,failed:0,jitter:6}};
  assert.match(localReply('¿Por qué tengo ping alto?',f,'error stream closed'),/46 ms/);
  assert.match(localReply('¿Puedo subir de 30 a 100 FPS en ultra?',f,'¿Por qué tengo ping alto?'),/Hz y FPS/);
  assert.match(localReply('Sigue sin funcionar',f,'Error stream closed'),/Reconectar/);
  assert.equal(nextStep('No puedo instalar el plugin en ZIP').id,'plugins');
  assert.equal(nextStep('¿Dónde abro la pestaña lateral?').id,'hud');
});
