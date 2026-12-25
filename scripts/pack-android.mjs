import { build } from 'esbuild';
import { mkdir, writeFile, readFile, cp, rm } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { performanceChoices } from '../src/lib/performance.ts';
import { defaultProfile } from '../src/lib/profile.ts';

process.chdir(fileURLToPath(new URL('../',import.meta.url)));
const out = 'android/app/src/main/assets/lab';
await mkdir(out, {recursive:true});
await rm(`${out}/art`, {recursive:true,force:true});
const options = { bundle:true, minify:true, legalComments:'eof', platform:'browser', target:'chrome93', jsx:'automatic', define:{'process.env.NODE_ENV':'"production"'} };
await build({...options,entryPoints:['src/studio/entry.tsx'],outfile:`${out}/editor.js`});
await build({...options,entryPoints:['src/lib/hugo.ts'],globalName:'HugoLocal',outfile:`${out}/../app/hugo-local.js`});
await build({...options,entryPoints:['src/lib/banner.ts'],globalName:'BannerTools',outfile:`${out}/../app/banner-tools.js`});
const css = await Promise.all(['studio','views','responsive','home','sections','performance'].map(name => readFile(`src/studio/${name}.css`,'utf8')));
await writeFile(`${out}/editor.css`,css.join('\n').replaceAll("url('/", "url('./"));
await writeFile(`${out}/default.json`, JSON.stringify(defaultProfile));
await writeFile(`${out}/presets.json`, JSON.stringify(performanceChoices));
for (const folder of ['fonts']) await cp(`public/${folder}`,`${out}/${folder}`,{recursive:true});
await writeFile(`${out}/index.html`,`<!doctype html><html lang="es"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' blob:; font-src 'self'; base-uri 'none'; form-action 'none'; frame-src 'none'">
<title>ARGENTUM · Calibración</title><link rel="stylesheet" href="editor.css"><script src="editor.js" defer></script>
</head><body><div id="argentum-root"></div></body></html>`);
console.log('ARGENTUM · editor local preparado en',out);
