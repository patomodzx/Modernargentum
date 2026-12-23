import {
  Gamepad2, Gauge, Bot, Share2, BellOff, Thermometer, MonitorPlay, Layers,
  Crosshair, Vibrate, Zap, Wifi, AppWindow, Rocket, BatteryCharging, QrCode,
  Video, Activity, Moon, ScanEye, Sparkles,
} from "lucide-react";
import { SectionHeader } from "./ui";
import type { LucideIcon } from "lucide-react";

type Status = "APP" | "WEB" | "AMBOS" | "PRÓX";
interface Power { n: number; icon: LucideIcon; title: string; desc: string; status: Status }

const POWERS: Power[] = [
  { n: 1,  icon: Gamepad2,        title: "Game Space flotante real",      desc: "Rail gamer arrastrable sobre cualquier título: perfil en vivo, KILL y resolución. No un mock: WindowManager real.", status: "AMBOS" },
  { n: 2,  icon: Gauge,           title: "Overlay FPS por Choreographer", desc: "El mismo reloj que el compositor mide tus frames. Contador pequeño, arrastrable e independiente.", status: "AMBOS" },
  { n: 3,  icon: Bot,             title: "AR-IA: experta offline",        desc: "Asistente local (cero red, cero nube) entrenada para ARGENTUM y Free Fire. Sensibilidades por dispositivo incluidas.", status: "AMBOS" },
  { n: 4,  icon: Share2,          title: "Exportar / Importar perfil",    desc: "Tu configuración viaja en un texto base64: pégalo en otro celular y listo. Como pasar una partida guardada.", status: "APP" },
  { n: 5,  icon: BellOff,         title: "DND en juego",                  desc: "Un toque silencia absolutamente todo con el modo No molestar del sistema. Cero notificaciones a mitad de clutch.", status: "APP" },
  { n: 6,  icon: Thermometer,     title: "Thermal Guard",                 desc: "Vigila la batería cada 60 s: al pasar de 38 °C baja 0.0→0.5× sola para aliviar el panel y evitar el cierre térmico.", status: "APP" },
  { n: 7,  icon: MonitorPlay,     title: "Resolución por juego con memoria", desc: "Cada juego recuerda su 720p/900p/1080p. Se aplica solo al lanzarlo y no toca tu resolución de escritorio.", status: "APP" },
  { n: 8,  icon: Layers,          title: "RAM tier automático",           desc: "32 procesos en caché si tienes 2-3 GB; 64 si tienes 4 GB o más. ActivityManager sin adivinar.", status: "APP" },
  { n: 9,  icon: Crosshair,       title: "Sensibilidades 0-200 por chip", desc: "14 dispositivos, tiers S→D, 4 estilos (Rush/Preciso/Francotirador). Valores honestos de partida, no magia.", status: "WEB" },
  { n: 10, icon: Vibrate,         title: "Háptica + tono de confirmación",desc: "Vibración corta al aplicar cada ajuste y acorde al optimizar todo. Se siente premium, no como un script.", status: "APP" },
    { n: 11, icon: Zap,             title: "Multiplicador táctil ×0.1 a ×100", desc: "Motor nativo que escala el movimiento de tus dedos en X e Y por separado, solo en la zona que elijas. Se suelta solo si algo falla.", status: "APP" },
  { n: 12, icon: Wifi,            title: "Emparejamiento por notificación", desc: "Android 11+: escribes el código de 6 dígitos en una notificación y ARGENTUM se conecta sola. Sin PC. También Shizuku.", status: "APP" },
  { n: 13, icon: AppWindow,       title: "Ajustes por juego",            desc: "Resolución, FPS y modo de juego propios de cada título (cmd game): se aplican al pulsar Jugar sin tocar el resto del sistema.", status: "APP" },
    { n: 14, icon: Rocket,          title: "Perfil del sistema al jugar",    desc: "Eliges Extremo para un juego y Equilibrado para otro: se aplica solo al pulsar Jugar, junto con la mira si la quieres.", status: "APP" },
    { n: 15, icon: BatteryCharging, title: "Monitor en vivo",                desc: "Batería, temperatura, RAM y almacenamiento en Inicio, y FPS, temperatura y RAM libre dentro del panel de juego.", status: "APP" },
    { n: 16, icon: QrCode,          title: "Modo automático",                desc: "Detecta el juego que abres y aplica, y al salir revierte, tu perfil, multiplicador, color y mira.", status: "APP" },
    { n: 17, icon: Video,           title: "Mira (crosshair) y sensibilidad X/Y", desc: "Mira con 6 estilos y vista previa, y laboratorio X/Y con zona de prueba por juego.", status: "APP" },
    { n: 18, icon: Activity,        title: "Prueba de fluidez",              desc: "6 segundos que miden tus FPS reales, el 1% peor y los cuadros lentos: ves si tu pantalla da tirones.", status: "APP" },
    { n: 19, icon: ScanEye,         title: "Hz y toques fantasma",           desc: "Mide el muestreo real de tu pantalla táctil y detecta si se toca sola (por ejemplo, cargando).", status: "APP" },
    { n: 20, icon: Moon,            title: "Color y sonido para jugar",      desc: "Saturación de pantalla de 0 a 200% y ecualizador que realza pasos y disparos.", status: "APP" },
];

const STATUS_STYLE: Record<Status, { label: string; cls: string }> = {
  APP:   { label: "YA · APK",     cls: "border-mint/35 bg-mint/10 text-mint" },
  WEB:   { label: "YA · WEB",     cls: "border-mint/35 bg-mint/10 text-mint" },
  AMBOS: { label: "YA · WEB+APK", cls: "border-mint/35 bg-mint/10 text-mint" },
  PRÓX:  { label: "EN DESARROLLO", cls: "border-amberx/25 bg-amberx/10 text-amberx/90" },
};

export default function Superpoderes() {
  const done = POWERS.filter(p => p.status !== "PRÓX").length;
  return (
    <section id="superpoderes" className="relative border-y border-white/5 bg-carbon-900/40 py-20">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <SectionHeader
          index="// 09"
          eyebrow="20 SUPERPODERES"
          title={<>Lo que ninguna<br /><span className="text-mint">otra app tiene junto</span></>}
          sub={`${done} de 20 ya son reales en esta versión. Los marcados EN DESARROLLO están en el horno de PatoModzX · Team ModzX para la siguiente app de la serie — sin humo, sin fechas inventadas.`}
        />

        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-4">
          {POWERS.map(p => {
            const Icon = p.icon;
            const s = STATUS_STYLE[p.status];
            const isDone = p.status !== "PRÓX";
            return (
              <article
                key={p.n}
                className={`group flex flex-col gap-2.5 rounded-2xl border p-4 transition-all duration-300 ${
                  isDone
                    ? "border-carbon-700 bg-carbon-850 hover:border-mint/30"
                    : "border-carbon-700/60 bg-carbon-850/60 hover:border-amberx/25"
                }`}
              >
                <div className="flex items-center justify-between">
                  <span className={`flex h-9 w-9 items-center justify-center rounded-lg border ${isDone ? "border-mint/25 bg-mint/10 text-mint" : "border-carbon-600 bg-carbon-800 text-silver-500"}`}>
                    <Icon size={16} />
                  </span>
                  <span className="font-mono text-[10px] font-bold text-silver-600">#{String(p.n).padStart(2, "0")}</span>
                </div>
                <h3 className="text-[12px] font-bold leading-snug text-silver-100">{p.title}</h3>
                <p className="flex-1 text-[10px] leading-snug text-silver-500">{p.desc}</p>
                <span className={`w-fit rounded-full border px-2 py-0.5 font-mono text-[7px] font-bold uppercase tracking-[0.18em] ${s.cls}`}>{s.label}</span>
              </article>
            );
          })}
        </div>

        <div className="mt-8 flex items-center justify-center gap-2 text-center font-mono text-[9px] uppercase tracking-[0.3em] text-silver-600">
          <Sparkles size={12} className="text-mint" />
          Ninguna de estas funciones existe junta en otra app gratuita para Android
          <Sparkles size={12} className="text-mint" />
        </div>
      </div>
    </section>
  );
}
