import { test } from 'node:test';
import assert from 'node:assert/strict';
import { zipSync,strToU8 } from 'fflate';
import { activePower, bundles, changes, pacing, performanceDefaults as base, powerSchema, presetFor } from '../src/lib/performance.ts';
import { inspectPlugin,makeZip } from '../src/lib/plugin.ts';
import { defaultProfile,profileSchema } from '../src/lib/profile.ts';

test('existing 1.3 profiles migrate to neutral settings with no modules',()=>{
  const cfg={...defaultProfile};delete cfg.performance;
  assert.deepEqual(profileSchema.parse(cfg).performance,base);
  assert.equal(presetFor(base,'max').cap,-1);
  assert.equal(presetFor(base,'max').scale,60);
  assert.equal(presetFor(base,'speed').scale,0);
});
test('compressed ZIP and JSON plugins preserve metadata and changes only',()=>{
  for(const item of bundles){
    assert.deepEqual(inspectPlugin(makeZip(item)),item);
    assert.deepEqual(inspectPlugin(strToU8(JSON.stringify(item))),item);
    const plan=powerSchema.parse({...base,modules:[{file:item,enabled:true}]});
    for(const [k,v] of Object.entries(item.settings))assert.equal(activePower(plan)[k],v);
    assert.ok(changes(item.settings).length>0);
  }
});
test('unrecognized keys, archived scripts, duplicates, bad sizes and traversal are rejected',()=>{
  const m=bundles[0];const manifest=strToU8(JSON.stringify(m));
  for(const key of ['folder/action.sh','../module.prop','plugin.html','binary.so']) {
    assert.throws(()=>inspectPlugin(zipSync({'argentum.json':manifest,[key]:strToU8('blocked')})));
  }
  assert.throws(()=>inspectPlugin(strToU8(JSON.stringify({...m,commands:[]}))));
  assert.throws(()=>inspectPlugin(strToU8(JSON.stringify({...m,settings:{volume:200}}))));
  assert.throws(()=>inspectPlugin(zipSync({'argentum.json':new Uint8Array(9000)})));
  assert.throws(()=>inspectPlugin(new Uint8Array(67000)));
  assert.equal(powerSchema.safeParse({...base,modules:[1,2].map(()=>({file:m,enabled:true}))}).success,false);
});
test('pacing reports frame intervals, not refresh, with sample-aware lows',()=>{
  assert.equal(pacing([1,2],'neutral'),null);
  const steady=pacing(Array(600).fill(1000/60),'balanced');
  assert.equal(steady.fps,60);assert.equal(steady.low,60);assert.equal(steady.rare,null);
  const spike=pacing([...Array(999).fill(10),100],'max');
  assert.equal(spike.rare,10);assert.equal(spike.low,53);assert.equal(spike.stutters,1);
  assert.equal(spike.peak,100);assert.ok(spike.series.length<=72);
});
test('measured settings can be copied without importing plugins or changing controls',async()=>{
  const {graphicsFields,graphicsOf}=await import('../src/lib/performance.ts');
  const selected={...presetFor(base,'speed'),modules:[{file:bundles[3],enabled:true}]};
  const receipt=graphicsFields.parse(graphicsOf(selected));
  assert.equal(receipt.scale,70);assert.equal('modules' in receipt,false);
  assert.equal(powerSchema.parse({...base,...receipt}).preset,'speed');
});
