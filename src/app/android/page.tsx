import Link from "next/link";
import { AppShell } from "@/components/shell";
import { Badge, Card } from "@/components/ui";
import { BRAND } from "@/lib/brand";

export const metadata = { title: "ARGENTUM · APK Android v19.0.0" };

const FEATURES = [
  ["Glass & Style Studio (Liquid Glass / Cristal)", "6 temas (Liquid Glass, Crystal Aurora, Neon Cyber, Cryo Ice, Diablo Crimson, AMOLED Obsidian) con transparencia ajustable y fondo cristalizado en Canvas."],
  ["Iconos y Fondos de Pantalla del Teléfono", "5 estilos de iconos (Crystal Glass, Neon Ring, Cyber Hex, Minimal Pill, Original) + generador de fondos cristalizados aplicados con WallpaperManager + acento Material You vía Shizuku."],
  ["Animaciones Gamer al Abrir Juegos (60 FPS)", "4 animaciones nativas (Energy Cube, X-Neo Tunnel, Cryo Wave, Diablo Pulse) que corren fluidas antes de lanzar tu juego instalado."],
  ["Flotantes Gamer X-Neo + Píldora FPS + Hunt Mode", "Barra de borde deslizable, Píldora FPS arrastrable con cronómetro, Mira flotante personalizable, controles de Música (Prev/Play/Next), modos Eco/Balance/Cryo/Diablo y filtro visual Hunt Mode."],
  ["Álbum de Capturas + Plantillas (White/Black)", "Galería de capturas screencap + Whitelist (protege Discord/VPN) y Blacklist (cierra apps pesadas al jugar)."],
  ["Alternativa a Shizuku + AX Manager + Hail", "Motor Triple (Shizuku/Root/ADB mDNS), RemoteInput para emparejar ADB desde la notificación, explorador /Android/data, AppOps, suspensión Hail, ART/DEX compile y Terminal Shell."],
  ["Hugo en vivo + Termales + 15 Idiomas", "Lee SurfaceFlinger/gfxinfo y zonas térmicas reales, ajusta sin salir de la partida, y detecta automáticamente el idioma del teléfono."],
];

export default function AndroidPage() {
  return (
    <AppShell>
      <header className="animate-rise pt-2">
        <h1 className="text-[32px] font-extrabold leading-none tracking-tight">{BRAND.name} v19.0.0</h1>
        <p className="mt-2 text-[17px] text-ink-2">APK Android nativo · Liquid Glass + Flotantes X-Neo + AX Manager</p>
        <div className="mt-2 flex flex-wrap gap-2">
          <Badge tone="ok">6/6 JUnit · 0 errores Lint</Badge>
          <Badge tone="accent">GitHub Actions v4 · SDK 35</Badge>
        </div>
      </header>

      <Card className="animate-rise stagger-1 mt-5 border border-accent-soft/40 bg-accent-faint/40 p-4">
        <p className="text-[18px] font-bold text-ink">Descargar APK compilado o proyecto ZIP</p>
        <p className="mt-1 text-[13px] leading-relaxed text-ink-2">
          El ZIP ahora incluye <span className="font-mono text-ink">ARGENTUM-v19.0.0.apk</span> y <span className="font-mono text-ink">ARGENTUM-v19.0.0-release.apk</span> directamente en la raíz, además del proyecto Gradle completo (<span className="font-mono">android/</span>) y el workflow corregido para GitHub Actions (<span className="font-mono">setup-android@v4</span>).
        </p>
        <div className="mt-4 flex flex-col gap-2">
          <a
            href="/downloads/ARGENTUM-v19.0.0.apk"
            download="ARGENTUM-v19.0.0.apk"
            className="pressable block rounded-full bg-accent py-3.5 text-center text-[15px] font-bold text-white shadow-[0_10px_30px_rgba(124,58,237,0.4)]"
          >
            ⬇ Descargar ARGENTUM-v19.0.0.apk (Debug firmado · 443 KB)
          </a>
          <a
            href="/downloads/ARGENTUM-v19.0.0-release.apk"
            download="ARGENTUM-v19.0.0-release.apk"
            className="pressable block rounded-full bg-surface-2 py-3 text-center text-[14px] font-semibold text-ink"
          >
            ⬇ Descargar ARGENTUM-v19.0.0-release.apk (Release · 359 KB)
          </a>
          <a
            href="/downloads/ARGENTUM-android-project.zip"
            download="ARGENTUM-android-project.zip"
            className="pressable block rounded-full border border-accent-soft/50 py-3 text-center text-[14px] font-semibold text-accent-soft"
          >
            ⬇ Descargar ZIP Android + APKs adentro (716 KB)
          </a>
        </div>
      </Card>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Novedades de calibre superior en v19.0.0</h2>
      <div className="grid gap-2">
        {FEATURES.map(([title, desc], i) => (
          <Card key={title} className={`animate-rise stagger-${(i % 6) + 1} p-4`}>
            <p className="text-[16px] font-semibold">{title}</p>
            <p className="mt-1 text-[13px] leading-relaxed text-ink-2">{desc}</p>
          </Card>
        ))}
      </div>

      <div className="mt-5 flex gap-2">
        <Link href="/hugo" className="flex-1 rounded-full bg-accent py-3.5 text-center font-semibold text-white">Ver a Hugo ›</Link>
        <Link href="/pairing" className="flex-1 rounded-full bg-surface-2 py-3.5 text-center font-semibold text-ink">Emparejar ›</Link>
      </div>
      <p className="mt-6 text-center text-[12px] text-ink-3">Código nativo en android/ · workflow en .github/workflows/build-apk.yml · guía en ANDROID.md</p>
    </AppShell>
  );
}
