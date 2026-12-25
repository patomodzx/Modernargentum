// No network calls or real keys. Exercise the route exactly as an HTTP client would.
import { build } from 'esbuild';
import { randomUUID } from 'node:crypto';
import { test, after } from 'node:test';
import assert from 'node:assert/strict';
const api = await build({entryPoints:['src/lib/assistant-server.ts'],platform:'node',format:'esm',bundle:true,write:false});
const { available: GET, answer } = await import(`data:application/javascript;base64,${Buffer.from(api.outputFiles[0].contents).toString('base64')}`);
const POST = req => answer(req, async () => true);
const oldFetch = globalThis.fetch;
const initial = process.env.GEMINI_API_KEY;
const model = process.env.GEMINI_MODEL;
after(() => {
  globalThis.fetch = oldFetch;
  if (initial === undefined) delete process.env.GEMINI_API_KEY; else process.env.GEMINI_API_KEY = initial;
  if (model === undefined) delete process.env.GEMINI_MODEL; else process.env.GEMINI_MODEL = model;
});
const talk = messages => POST(new Request('https://example.test/api/hugo',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({messages,context:{native:true,hz:120,game:'Mi juego',x:1.8,y:2}})}));
const history = [{role:'user',text:'¿Qué es un pulso?'},{role:'model',text:'Un movimiento.'},{role:'user',text:'¿Cómo lo mido?'}];
test('unconfigured server advertises offline capability without an API call', async () => {
  delete process.env.GEMINI_API_KEY;
  globalThis.fetch = () => { throw Error('Unexpected request'); };
  assert.deepEqual(await (await GET()).json(), {available:false, service:'argentum-hugo-1'});
  assert.equal((await talk(history)).status,503);
});
test('REST contract keeps the key on the server and retains conversation order',async () => {
  const secret = randomUUID(); process.env.GEMINI_API_KEY = secret; process.env.GEMINI_MODEL = 'gemini-3.1-flash-lite';
  let observed;
  globalThis.fetch = async (url,options) => {
    observed={url,headers:options.headers,request:JSON.parse(options.body)};
    return Response.json({candidates:[{content:{parts:[{thought:true,text:'hidden'},{text:'Prueba el '},{text:'panel.'}]}}]});
  };
  assert.equal((await talk([{role:'model',text:'No user input'}])).status,422);
  const response=await talk(history);
  assert.equal(observed.url,'https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent');
  assert.equal(observed.headers['x-goog-api-key'],secret);
  assert.deepEqual(observed.request.contents.map(m=>m.role),['user','model','user']);
  assert.ok(observed.request.system_instruction.parts.length>0);
  assert.deepEqual(await response.json(),{text:'Prueba el panel.'});
});
test('quota exhaustion and connection failure return clear recoverable statuses',async () => {
  process.env.GEMINI_API_KEY = randomUUID();
  globalThis.fetch = async () => new Response(null,{status:429});
  assert.equal((await talk(history)).status,429);
  globalThis.fetch = async () => {throw Error('offline');};
  assert.equal((await talk(history)).status,503);
});

test('aggregate budget fails closed before an external call',async () => {
  process.env.GEMINI_API_KEY = randomUUID();
  let count = 0;
  globalThis.fetch = async () => { count++; throw Error('must not leave server'); };
  const request = new Request('https://example.test/api/hugo',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({messages:history,context:{native:false}})});
  assert.equal((await answer(request,async()=>false)).status,429);
  assert.equal(count,0);
});
