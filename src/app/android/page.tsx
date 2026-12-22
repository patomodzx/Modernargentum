import Link from "next/link";
import { AppShell } from "@/components/shell";
import { Badge, Card } from "@/components/ui";
import { BRAND } from "@/lib/brand";

export const metadata = { title: "ARGENTUM · APK Android" };

const FEATURES = [
  ["Shizuku real", "Provider, binder, permiso y comandos con identidad shell/root"],
  ["Notificación que llega", "Canal argentum_pairing de alta importancia antes de notificar"],
  ["ADB inalámbrico", "adb pair con código, adb connect, adb devices y bitácora"],
  ["Abre el juego real", "LaunchIntent del paquete instalado, nunca un HTML"],
  ["Optimizador reversible", "Hz, animaciones, CPU Boost, DPI y resolución por juego"],
  ["Detección automática", "UsageStatsManager aplica perfiles desde cualquier lugar"],
  ["Hugo en vivo", "FPS reales desde SurfaceFlinger/gfxinfo y escalera de ajustes sin salir del juego"],
  ["Panel de borde", "Barra fina en el extremo: deslizas hacia adentro y se abre con animaciones"],
  ["15 idiomas", "Detecta el idioma del dispositivo al entrar, con cambio manual"],
  ["SQLite + JSON", "Perfiles, partidas, memoria de Hugo y copia de seguridad"],
];

const IDEAS = [
  "Escalera de ajustes con verificación de lectura (settings get) en vez de falsos éxitos",
  "Cero fabricación de métricas: N/A cuando el compositor no expone datos",
  "Benchmark A/B antes/después del perfil con jank y percentil 50",
  "Captura con screencap desde el panel de borde",
  "Ping real medido cada 10 s y RTT del servidor en la web",
  "Guardia térmica que restaura todo a 44 °C",
  "Ahorro inteligente con batería por debajo del 20 %",
  "Reporte de sesión: minutos jugados, temperatura máxima y FPS medios",
  "Wizard de primeros pasos con estado real de cada permiso",
  "Barra de borde con posición vertical arrastrable y lado izquierdo/derecho",
  "Panel con accesos a los 3 primeros juegos y cambio de idioma al vuelo",
  "Overshoot/spring en la apertura del panel y entrada escalonada de controles",
  "Tile de ajustes rápidos para optimizar o restaurar",
  "Detección de juegos instalados por CATEGORY_GAME",
  "Bitácora de decisiones de Hugo con notificaciones de baja prioridad",
];

const SOURCES = [
  "HyperEngine-Game-turbo-Pro: edge trigger, Wild Boost, watchdog de Hz y HyperLab",
  "FpsMAXXING: SurfaceFlinger --latency de solo lectura y monitor opt-in",
  "gamebooster-shizuku: Apply & Verify Engine, A/B con gfxinfo y multi-idioma",
  "SnapBoost / Thermal HUD / DroidPerf: overlay honesto, N/A y guardia térmica",
  "Game Space / Game Turbo / Game Booster: sidebar deslizable, DND, ping y reportes",
];

export default function AndroidPage() {
  return (
    <AppShell>
      <header className="animate-rise pt-2">
        <h1 className="text-[32px] font-extrabold leading-none tracking-tight">{BRAND.name}</h1>
        <p className="mt-2 text-[17px] text-ink-2">APK Android nativo · no es un HTML</p>
        <Badge tone="ok">Compilable con Gradle</Badge>
      </header>

      <Card className="animate-rise stagger-1 mt-5 p-4">
        <p className="text-[17px] font-bold">Dos formas de compilar</p>
        <p className="mt-2 text-[14px] leading-relaxed text-ink-2">
          <b className="text-ink">GitHub:</b> Actions → <span className="font-mono text-accent-soft">Build ARGENTUM APK</span> → artefacto <span className="font-mono">app-debug.apk</span>. JDK 17, Android SDK, Gradle 8.7 y AGP 8.5.2; además adjunta el APK a cada release.
        </p>
        <p className="mt-2 text-[14px] leading-relaxed text-ink-2">
          <b className="text-ink">AIDE PLUS:</b> importa <span className="font-mono">android/</span> como proyecto Gradle o copia <span className="font-mono">app/src/main/</span>; para modo offline ejecuta <span className="font-mono">fetch-shizuku-aars.sh</span> y coloca los AAR en <span className="font-mono">app/libs/</span>.
        </p>
      </Card>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Lo que hace el APK</h2>
      <div className="grid gap-2">
        {FEATURES.map(([title, desc], i) => (
          <Card key={title} className={`animate-rise stagger-${(i % 6) + 1} p-4`}>
            <p className="text-[16px] font-semibold">{title}</p>
            <p className="mt-1 text-[13px] text-ink-2">{desc}</p>
          </Card>
        ))}
      </div>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Primeros pasos (wizard)</h2>
      <Card className="animate-rise p-4">
        {["Shizuku activo y con permiso", "Notificaciones POST_NOTIFICATIONS", "Mostrar sobre otras apps (panel de borde)", "Acceso a estadísticas de uso", "Hugo vigilando"].map((s, i) => (
          <p key={s} className="flex animate-rise items-center gap-2 py-1.5 text-[14px] text-ink-2" style={{ animationDelay: `${i * 60}ms` }}>
            <span className="grid h-6 w-6 place-items-center rounded-full bg-accent-faint text-[12px] font-bold text-accent-soft">{i + 1}</span> {s}
          </p>
        ))}
      </Card>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">15 ideas propias integradas</h2>
      <Card className="animate-rise p-4">
        <ol className="list-decimal space-y-1.5 pl-5 text-[13px] leading-snug text-ink-2">
          {IDEAS.map((i) => <li key={i}>{i}</li>)}
        </ol>
      </Card>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Ideas asimiladas y mejoradas</h2>
      <Card className="animate-rise p-4">
        <ul className="list-disc space-y-1.5 pl-5 text-[13px] leading-snug text-ink-2">
          {SOURCES.map((s) => <li key={s}>{s}</li>)}
        </ul>
      </Card>

      <Card className="animate-rise mt-5 p-4">
        <p className="text-[15px] font-semibold">Idioma y requisitos</p>
        <p className="mt-1 text-[13px] leading-relaxed text-ink-2">
          Al entrar se lee la lista de idiomas del sistema (es, en, in, hi, pt, fr, de, ja, ko, zh, ru, ar, tr, vi, th) con fallback automático y selector manual. Requiere Android 11+, Shizuku, permiso de notificaciones, overlay y acceso de uso. Sin permisos, lo dice en vez de fingir.
        </p>
      </Card>

      <div className="mt-5 flex gap-2">
        <Link href="/hugo" className="flex-1 rounded-full bg-accent py-3.5 text-center font-semibold text-white">Ver a Hugo ›</Link>
        <Link href="/pairing" className="flex-1 rounded-full bg-surface-2 py-3.5 text-center font-semibold text-ink">Emparejar ›</Link>
      </div>
      <p className="mt-6 text-center text-[12px] text-ink-3">Código nativo en android/ · workflow en .github/workflows/ · guía en ANDROID.md</p>
    </AppShell>
  );
}
