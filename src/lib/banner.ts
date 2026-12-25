// The three original video slots are independent of game packages.
export type Section = 'inicio' | 'juegos' | 'sistema' | 'perfil';
export const labels: Record<Section,string> = {inicio:'Inicio',juegos:'Juegos',sistema:'Sistema',perfil:'Perfil'};
export function videoKey(section:Section) { return section === 'perfil' ? 'sistema' : section; }
export function bannerKey(section:Section) { return 'arg13.banner.'+section; }
export function loadBanner(section:Section) {
  try {
    const source = localStorage.getItem(bannerKey(section)) ?? localStorage.getItem('hgBanCustom');
    return source && /^data:image\/(?:png|webp|jpeg);base64,[a-zA-Z0-9+/=]+$/.test(source) ? source : '';
  } catch { return ''; }
}
export function saveBanner(section:Section, source:string) {
  try { localStorage.setItem(bannerKey(section),source); }
  catch { throw new Error('No hay espacio para este fondo. Elige otra imagen.'); }
}
export async function picture(file:File) {
  if (file.size > 8*1024*1024 || !['image/png','image/jpeg','image/webp'].includes(file.type)) throw new Error('Usa una imagen JPG, PNG o WebP de hasta 8 MB.');
  const url=URL.createObjectURL(file);
  try {
    const img=new Image(); img.src=url; await img.decode();
    const w=img.naturalWidth,h=img.naturalHeight;
    if (w<1 || h<1 || w*h>30000000) throw Error();
    const scale=Math.min(1440/w,800/h,1);
    const canvas=document.createElement('canvas');canvas.width=Math.round(scale*w);canvas.height=Math.round(scale*h);
    canvas.getContext('2d')!.drawImage(img,0,0,canvas.width,canvas.height);
    return canvas.toDataURL('image/jpeg',.9);
  } catch { throw new Error('No se pudo leer la imagen. Prueba con otro archivo.'); }
  finally { URL.revokeObjectURL(url); }
}
