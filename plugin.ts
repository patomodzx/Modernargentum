import { strToU8, unzipSync, zipSync } from 'fflate';
import { pluginFile, type ModuleFile } from './performance.ts';

const max=65536;
const message='Solo se admiten ajustes declarativos de ARGENTUM. Los scripts, binarios y comandos externos no se ejecutan.';
function plain(bytes:Uint8Array) {
  if (bytes.length>8192) throw Error('El manifiesto supera los 8 KB.');
  return new TextDecoder('utf-8',{fatal:true}).decode(bytes).trim();
}
function readZip(bytes:Uint8Array) {
  const names = new Set<string>();
  const allowed = new Set(['argentum.json','manifest.json','module.prop']);
  let rejected = false;
  const files = unzipSync(bytes,{filter(info){
    if(names.has(info.name) || !allowed.has(info.name) || info.originalSize>8192 || ![0,8].includes(info.compression)) {
      rejected=true;return false;
    }
    names.add(info.name); return true;
  }});
  if (rejected || names.has('manifest.json') && names.has('argentum.json')) throw Error(message);
  const manifest = files['argentum.json'] ?? files['manifest.json'];
  if (!manifest) throw Error('Falta argentum.json. Un módulo de AxManager con scripts no es un plugin declarativo.');
  const meta=files['module.prop'];
  const props:Record<string,string>=Object.create(null);
  if(meta) for (const line of plain(meta).split(/\r?\n/)) {
    if (!line || line.startsWith('#')) continue;
    const i=line.indexOf('=');const key=line.slice(0,i);
    if (i<1 || !['id','name','author','version','versionCode','description','axeronPlugin'].includes(key) || key in props) throw Error('Metadatos de módulo no válidos.');
    props[key]=line.slice(i+1).trim();
  }
  const data=JSON.parse(plain(manifest));
  for(const key of ['id','name','author','version','description']) {
    if(!props[key])continue;
    if(data[key] && data[key]!==props[key])throw Error('El manifiesto y module.prop no coinciden.');
    data[key]=props[key];
  }
  return data;
}
export function inspectPlugin(bytes:Uint8Array):ModuleFile {
  if (!bytes.length || bytes.length>max) throw Error('Selecciona un JSON o ZIP de hasta 64 KB.');
  let parsed:unknown;
  try { parsed=bytes[0]===80 && bytes[1]===75?readZip(bytes):JSON.parse(plain(bytes)); }
  catch(e){
    if (e instanceof Error && /^(Solo |El |Falta |Metadatos )/.test(e.message)) throw e;
    throw Error('Archivo dañado o en un formato no reconocido.');
  }
  const result=pluginFile.safeParse(parsed);
  if(!result.success)throw Error(message);
  return result.data;
}
export function makeZip(plugin:ModuleFile) {
  const data=pluginFile.parse(plugin);
  const descriptor=['id','name','author','version','description'].map(k=>`${k}=${data[k as keyof ModuleFile]}`).join('\n')+'\nversionCode=1\n';
  return zipSync({'module.prop':strToU8(descriptor),'argentum.json':strToU8(JSON.stringify(data,null,2))});
}
