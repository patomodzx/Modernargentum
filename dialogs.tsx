import { useState } from 'react';
import { Activity, Battery, Check, ChevronRight, Code2, Cpu, Download, Fingerprint, Gamepad2, Gauge, Keyboard, Layers3, Monitor, RotateCcw, ScanLine, Settings, ShieldCheck, Smartphone, Sparkles, Thermometer, Timer, Wifi, Zap } from 'lucide-react';
import { Dialog, Field, Switch } from './controls';
import { general } from '../lib/profile';
import { EdgeSettings, type SideProps } from './edge';
import { isAndroid, native, remember, recall, type Metrics } from './platform';
import type { Store } from './use-profiles';

export function MotorInfo({ close }: { close: () => void }) {
  return <Dialog title="Motor de calibración" icon={Fingerprint} onClose={close}><div className="dialog-body info-stack">
    <h3>Perfil y controlador</h3><p>El interruptor activa la respuesta del perfil. En la web solo afecta al área de prueba. Los cambios se guardan después de una breve pausa. «Guardado» confirma la escritura, no el acceso al hardware.</p>
    <h3>Sensibilidad</h3><p>X controla el barrido horizontal e Y el vertical. La elevación solo amplifica los movimientos hacia arriba. El intervalo es de 0.50× a 8× por eje. Usa el candado para proteger las coordenadas.</p>
    <h3>Muestreo y filtro</h3><p>Los 240, 360, 480 y 720 Hz son referencias para calcular el suavizado. Una frecuencia más alta introduce menos retardo con el mismo filtro. Sin suavizado no se aplica esa etapa. El ajuste adaptativo elige una referencia según la pantalla.</p>
    <h3>En Android</h3><p>En la APK, vincula el perfil en Ajustes y activa el modo automático desde Juegos → Táctil. Requiere un controlador compatible y autorizado. La ganancia táctil solo actúa en horizontal. Respeta las reglas de cada juego.</p>
  </div></Dialog>;
}
export function DownloadBlock() {
  return <div className="download-block">
    <a className="button primary full" href="/downloads/ARGENTUM-1.4.apk" download><Download />Descargar APK</a>
    <p className="note">Android 6 o superior · ARM de 32 y 64 bits. Se instala junto a la versión 1.1 sin reemplazarla.</p>
    <a className="text-button" href="/downloads/ARGENTUM-1.4-fuentes.zip" download><Code2 size={16} />Código fuente y guía</a>
  </div>;
}
export function DownloadDialog({ close }: { close: () => void }) {
  return <Dialog title="ARGENTUM 1.4" icon={Smartphone} onClose={close}><div className="dialog-body settings">
    <p>Instala la app ya compilada. Exporta tus perfiles en Juegos para llevarlos al teléfono.</p>
    <DownloadBlock />
    <a className="text-button" href="/downloads/ARGENTUM-1.4-GitHub.zip" download><Code2 size={16}/>Actualización para App completa</a>
    <small className="credit">Versión de prueba · PatoModzX · Team ModzX</small>
  </div></Dialog>;
}
export function SettingsDialog({ store, metrics, close, reload, notice, open, side }: {
  store:Store; metrics:Metrics; close:()=>void; reload:()=>void; notice:(s:string)=>void; open?:(v:string)=>void; side:SideProps;
}) {
  const [calm,setCalm] = useState(recall('calm') === '1');
  const [busy, setBusy] = useState(false);
  const [error,setError] = useState('');
  const { row, state } = store;
  async function bind(value:boolean) {
    setBusy(true); setError('');
    try {
      await native('bind',{pkg:row.game.pkg, value});
      reload(); notice(value ? 'Perfil vinculado' : 'Perfil desvinculado');
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudo guardar.'); }
    finally { setBusy(false); }
  }
  return <Dialog title="Ajustes" icon={Settings} onClose={close}><div className="dialog-body settings">
    {!isAndroid() && <Field title="Reducir animaciones" note="Pausa los fondos y limita las transiciones."><Switch label="Reducir animaciones" on={calm} set={v => { setCalm(v); remember('calm', v?'1':'0'); document.documentElement.classList.toggle('calm', v); window.dispatchEvent(new Event('argentum:look')); }} /></Field>}
    <h3><Gauge/>Panel de borde</h3><EdgeSettings side={side} metrics={metrics} reload={reload}/>
    <Field title="Protección térmica" note="En Android pausa la ganancia al detectar calor severo o batería a 42 °C."><Switch label="Protección térmica" on={row.config.thermal} set={thermal => store.edit({ thermal })} /></Field>
    <hr/>
    {isAndroid() ? <>
      <h3><Smartphone />Controlador de Android</h3>
      {row.game.pkg !== general.pkg ? <Field title={`Vincular a ${row.game.name}`} note="Usa el perfil con el modo automático al detectar este juego.">
        <Switch label="Vincular al modo automático" on={!!metrics.bound} disabled={busy || state.phase === 'pending' || state.phase === 'failed'} set={v => void bind(v)} />
      </Field> : <button className="text-button" onClick={() => open?.('choose')}>Seleccionar un juego para vincularlo<ChevronRight size={16} /></button>}
      <p className="note">{metrics.status || 'Leyendo controlador…'} · {metrics.mode === 'NONE' ? 'Sin conexión' : metrics.mode} · Automático {metrics.auto ? 'activo' : 'apagado'}. Los ajustes no tocan los archivos ni la memoria del juego. Comprueba que sus reglas permitan un multiplicador externo.</p>
      <button className="text-button" onClick={() => void native('openTouch')}>Abrir controles de Android<ChevronRight size={16} /></button>
    </> : <>
      <h3><Smartphone />ARGENTUM para Android</h3><DownloadBlock />
    </>}
    <hr/>
    <h3><Sparkles />Hugo</h3>
    <p className="note">Hugo funciona sin conexión. Elige Hugo2.0X en el mismo chat para consultas en línea. Cambia de modo cuando quieras.</p>
    {open && <button className="text-button" onClick={() => open('hugo')}>Abrir chat<ChevronRight size={15} /></button>}
    {error && <p className="warning">{error}</p>}
    <small className="credit">ARGENTUM 1.4 · PatoModzX · Team ModzX</small>
  </div></Dialog>;
}
