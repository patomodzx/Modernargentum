import Link from "next/link";
import { AppShell } from "@/components/shell";
import { Badge, Card } from "@/components/ui";
import { BRAND } from "@/lib/brand";

export const metadata = { title: "ARGENTUM · APK Android v18.0.0" };

const FEATURES = [
  ["Notificación interactiva ADB (RemoteInput)", "Igual que Shizuku: bajas la barra de notificaciones, escribes los 6 dígitos ahí mismo sin salir del diálogo de Android, y empareja + conecta al instante."],
  ["Alternativa a Shizuku (Motor Triple)", "Funciona con Shizuku/Sui, con Root (su) o con el puente ADB inalámbrico propio de ARGENTUM (descubrimiento mDNS nativo con NsdManager)."],
  ["AX Manager + Hail + aShell", "Auto-desbloqueo de permisos en 1 toque, AppOps (RUN_IN_BACKGROUND, WAKE_LOCK), suspensión estilo Hail (pm suspend), congelador, terminal shell y guardado de logs."],
  ["Explorador /Android/data y /obb", "Lista carpetas protegidas, ve tamaños (du -sh), limpia caché por juego y hace backups en /sdcard/ARGENTUM/backups."],
  ["Snapshot Crash-Safe + Apply & Verify", "Guarda los valores originales antes de tocar nada, verifica cada ajuste con settings get y restaura el estado exacto al salir."],
  ["Compilación ART/DEX + Android 12+ GameOverlay", "Compila shaders/DEX con cmd package compile -m speed-profile -f y aplica downscale/FPS nativos con cmd game set."],
  ["Panel de Borde Turbo + Mira", "Barra fina deslizable con 4 modos (Eco/Balance/Turbo/Extremo), mira flotante para shooters, captura screencap, limpieza y cambio de idioma."],
  ["Hugo + Termales CPU/SoC", "Lee FPS reales desde SurfaceFlinger/gfxinfo y zonas térmicas de /sys/class/thermal + dumpsys thermalservice; protege a 44 °C."],
  ["Canvas Espacial + Iconos reales + 15 idiomas", "Planeta púrpura animado en Canvas nativo, medidores circulares, iconos reales de tus juegos instalados y detección automática del idioma del teléfono."],
];

export default function AndroidPage() {
  return (
    <AppShell>
      <header className="animate-rise pt-2">
        <h1 className="text-[32px] font-extrabold leading-none tracking-tight">{BRAND.name} v18.0.0</h1>
        <p className="mt-2 text-[17px] text-ink-2">APK Android nativo verificado (JUnit + Lint + Gradle 8.7)</p>
        <div className="mt-2 flex flex-wrap gap-2">
          <Badge tone="ok">5/5 JUnit · 0 errores Lint</Badge>
          <Badge tone="accent">SDK 35 · minSdk 30</Badge>
        </div>
      </header>

      <Card className="animate-rise stagger-1 mt-5 border border-accent-soft/40 bg-accent-faint/40 p-4">
        <p className="text-[18px] font-bold text-ink">Descargar APK compilado o proyecto ZIP</p>
        <p className="mt-1 text-[13px] leading-relaxed text-ink-2">
          Compilado y verificado con <span className="font-mono text-ink">apksigner</span>, <span className="font-mono text-ink">lintDebug</span> y <span className="font-mono text-ink">testDebugUnitTest</span>. El ZIP contiene únicamente el proyecto Android nativo (<span className="font-mono">android/</span>) + el APK compilado dentro, sin archivos web.
        </p>
        <div className="mt-4 flex flex-col gap-2">
          <a
            href="/downloads/ARGENTUM-v18.0.0.apk"
            download="ARGENTUM-v18.0.0.apk"
            className="pressable block rounded-full bg-accent py-3.5 text-center text-[15px] font-bold text-white shadow-[0_10px_30px_rgba(124,58,237,0.4)]"
          >
            ⬇ Descargar ARGENTUM-v18.0.0.apk (Debug firmado · 396 KB)
          </a>
          <a
            href="/downloads/ARGENTUM-v18.0.0-release.apk"
            download="ARGENTUM-v18.0.0-release.apk"
            className="pressable block rounded-full bg-surface-2 py-3 text-center text-[14px] font-semibold text-ink"
          >
            ⬇ Descargar ARGENTUM-v18.0.0-release.apk (Release · 323 KB)
          </a>
          <a
            href="/downloads/ARGENTUM-android-project.zip"
            download="ARGENTUM-android-project.zip"
            className="pressable block rounded-full border border-accent-soft/50 py-3 text-center text-[14px] font-semibold text-accent-soft"
          >
            ⬇ Descargar ZIP Android + APK adentro (325 KB)
          </a>
        </div>
      </Card>

      <Card className="animate-rise stagger-2 mt-4 p-4">
        <p className="text-[17px] font-bold">Compilar por tu cuenta (GitHub o AIDE PLUS)</p>
        <p className="mt-2 text-[14px] leading-relaxed text-ink-2">
          <b className="text-ink">GitHub Actions:</b> Actions → <span className="font-mono text-accent-soft">Build ARGENTUM APK</span> → genera debug y release APK automáticamente. Incluye <span className="font-mono">gradlew</span> listo.
        </p>
        <p className="mt-2 text-[14px] leading-relaxed text-ink-2">
          <b className="text-ink">AIDE PLUS:</b> descomprime el ZIP, importa la carpeta <span className="font-mono">android/</span> como proyecto Gradle (Java 11, cero XML de layouts, cero AndroidX pesado).
        </p>
      </Card>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Lo que hace el APK nativo</h2>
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
