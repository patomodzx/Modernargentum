import QRCode from 'qrcode';
import { type Pace, type Graphics, presetNames, presetCode } from '../lib/performance';
import { deliver } from './platform';

export async function exportCard(result:Pace, title:string, device:string, hz:number, config:Graphics) {
  const canvas=document.createElement('canvas');canvas.width=1008;canvas.height=639;
  const ctx=canvas.getContext('2d');if(!ctx)throw Error('El dispositivo no permite crear la imagen.');
  ctx.scale(.9,.9);
  const bg=ctx.createLinearGradient(0,0,1120,710);bg.addColorStop(0,'#221737');bg.addColorStop(.68,'#111117');bg.addColorStop(1,'#221932');
  ctx.fillStyle=bg;ctx.fillRect(0,0,1120,710);
  const print=(text:string,x:number,y:number,color:string,size:number,weight=520,width=980)=>{
    ctx.fillStyle=color;ctx.font=`${weight} ${size}px Inter, sans-serif`;ctx.fillText(text,x,y,width);
  };
  print('ARGENTUM',62,75,'#b190ff',32,800);
  print(new Date(result.date).toLocaleString('es'),798,74,'#c1b9d3',20,420,265);
  print(title,60,159,'white',50,710,956);
  print(`${device}  ·  ${hz||'—'} Hz`,62,206,'#b7b5c4',24);
  print(`${result.source}  /  ${result.mode}  /  ${result.count} muestras`,62,246,'#cfbafa',22);
  const line=ctx.createLinearGradient(57,0,1070,0);line.addColorStop(0,'#925cfb');line.addColorStop(1,'#64dfcf');ctx.strokeStyle=line;ctx.lineWidth=4;ctx.beginPath();
  for(const [i,ms] of result.series.entries()) {const x=64+994*i/Math.max(1,result.series.length-1);const y=400-110*ms/Math.max(24,result.peak);if(i===0)ctx.moveTo(x,y);else ctx.lineTo(x,y);}
  ctx.stroke();
  const items=[['FPS',result.fps],['MEDIANA',`${result.median} ms`],['PICO',`${result.peak} ms`],['1% LOW',result.low??'—'],['0,1% LOW',result.rare??'—'],['TIRONES',result.stutters]];
  items.forEach(([key,value],i)=>{const x=62+246*(i%3),y=461+104*Math.floor(i/3);print(String(key),x,y,'#aaa8bb',17,600);print(String(value),x,y+48,'#f9f8ff',37,720,230);});
  const qr=document.createElement('canvas');ctx.imageSmoothingEnabled=false;
  const code=presetCode(config);
  await QRCode.toCanvas(qr,code,{width:211,margin:3,errorCorrectionLevel:'M'});
  ctx.drawImage(qr,841,438,211,211);
  print(`Ajuste del QR: ${result.mode==='Original'?'Valores base':presetNames[config.preset]} · ${config.scale || 'Auto'}${config.scale?' %':''} · ${config.cap>0?config.cap+' FPS':'Sin tope añadido'}`,62,665,'#b6a8d8',18,490,740);
  const blob=await new Promise<Blob|null>(r=>canvas.toBlob(r,'image/png'));
  if(!blob)throw Error('No se pudo crear la tarjeta.');
  await deliver('card',new Uint8Array(await blob.arrayBuffer()),'Argentum-Benchmark.png');
}
