import type { Binding } from './profile';

// Relative positions only: visual reference and tests inside the editor.
type Point = [string,string,number,number];
export function layouts(original:Binding[]):{title:string; note:string; keys:Binding[]}[] {
  const keys=(points:Point[])=>points.map(([key,label,x,y])=>({key,label,x,y}));
  return [
    {title:'Acción',note:'Movimiento, interacción y salto',keys:original},
    {title:'Carreras',note:'Dirección, acelerador, freno y nitro',keys:keys([
      ['A','Girar izquierda',.105,.76],['D','Girar derecha',.245,.76],['W','Acelerar',.89,.68],
      ['S','Frenar',.73,.76],['Space','Freno de mano',.82,.44],['F','Nitro',.32,.48],['C','Vista',.85,.17],
    ])},
    {title:'Plataformas',note:'Cruceta, salto y habilidad',keys:keys([
      ['←','Izquierda',.10,.71],['→','Derecha',.27,.71],['↑','Subir',.185,.54],['↓','Bajar',.185,.87],
      ['Space','Saltar',.85,.68],['F','Acción',.68,.78],['E','Habilidad',.76,.41],
    ])},
    {title:'Estrategia',note:'Selección rápida, mapa y cámara',keys:keys([
      ['1','Grupo 1',.50,.83],['2','Grupo 2',.63,.83],['3','Grupo 3',.76,.83],['4','Grupo 4',.89,.83],
      ['M','Mapa',.135,.17],['Space','Centrar cámara',.18,.74],['X','Cancelar',.90,.16],['E','Seleccionar',.84,.56],
    ])},
  ];
}
