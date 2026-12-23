import { useState } from "react";
import { Workflow, Smartphone, Monitor, SquareTerminal, Info, FileCode2, CheckCircle2 } from "lucide-react";
import { CodeBlock, SectionHeader } from "./ui";
import { ApkCard } from "./ApkDownload";
import type { LucideIcon } from "lucide-react";

type TabId = "github" | "aide" | "studio" | "windows";

const TABS: { id: TabId; label: string; icon: LucideIcon }[] = [
  { id: "github", label: "GitHub Actions", icon: Workflow },
  { id: "aide", label: "AIDE Plus", icon: Smartphone },
  { id: "studio", label: "Android Studio", icon: Monitor },
  { id: "windows", label: "Windows", icon: SquareTerminal },
];

const WORKFLOW_YAML = `name: Build Android APK

on:
  push:
    branches: [main, master]
    tags: ['v*']
  pull_request:
  workflow_dispatch:        # botón "Run workflow" manual

jobs:
  build:
    name: Compilar APKs (debug + release R8)
    runs-on: ubuntu-latest
    steps:
      - name: Descargar el repositorio
        uses: actions/checkout@v4

      - name: JDK 17 (Temurin)
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Instalar Gradle 8.9 (determinista)
        run: |
          cd "$RUNNER_TEMP"
          curl -sSL -o gradle.zip https://services.gradle.org/distributions/gradle-8.9-bin.zip
          unzip -q gradle.zip && echo "$RUNNER_TEMP/gradle-8.9/bin" >> "$GITHUB_PATH"

      - name: Compilar APK debug (instalable directo)
        working-directory: android
        run: gradle :app:assembleDebug --no-daemon --stacktrace

      - name: Compilar APK release (OFUSCADA con R8)
        working-directory: android
        run: gradle :app:assembleRelease --no-daemon --stacktrace

      - name: Subir ambos APK como artefactos
        uses: actions/upload-artifact@v4
        with:
          name: argentum-apks
          path: android/app/build/outputs/apk/*/*.apk
          retention-days: 90

      # Al crear un tag vX.Y: adjunta los dos APK a la Release
      - name: Adjuntar a Release (solo tags)
        if: startsWith(github.ref, 'refs/tags/v')
        uses: softprops/action-gh-release@v2
        with:
          files: android/app/build/outputs/apk/*/*.apk`;

const APP_GRADLE = `plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.argentum.tuner"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.argentum.tuner"
        minSdk = 23          // Android 6.0+ (requisito de Shizuku)
        targetSdk = 34
        versionCode = 1000
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Dependencias: libadb-android (JitPack), Shizuku API, Conscrypt`;

const WINDOWS_CMD = `:: 1. Clona el repositorio
git clone https://github.com/tu-usuario/argentum.git
cd argentum\\android

:: 2a. Con Gradle instalado en el PATH (gradle -v)
gradle :app:assembleDebug --no-daemon

:: 2b. O abre en Android Studio y usa el botón Build
::     Build > Build App Bundle(s) / APK(s) > Build APK(s)

:: 3. El APK queda en:
::    app\\build\\outputs\\apk\\debug\\app-debug.apk`;

const TREE = `argentum/
├── android/                  ← PROYECTO GRADLE (este repo)
│   ├── settings.gradle.kts
│   ├── build.gradle.kts
│   ├── gradle.properties
│   └── app/
│       ├── build.gradle.kts
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── java/com/argentum/tuner/MainActivity.kt
│           └── res/values/{strings,colors,themes}.xml
├── src/                      ← web (esta página, React + Vite)
├── index.html
└── .github/workflows/android.yml`;

const STEPS: Record<TabId, { title: string; steps: string[]; note?: string }> = {
  github: {
    title: "Sube el repo, descarga los APK",
    steps: [
      "Haz un fork o push del repositorio a tu cuenta de GitHub.",
      "El workflow «Build Android APK» se dispara solo en cada push a main — o a mano con «Run workflow».",
      "Compila DOS APKs: debug (instalable directo) y release (OFUSCADA con R8, ~5 MB).",
      "En la pestaña Actions → Artifacts descarga argentum-debug-apk y argentum-release-r8-apk.",
      "Habilita «Instalar apps desconocidas» e instala. Listo — no necesitas PC.",
      "Bonus: crea un tag v1.0 y ambos APK se adjuntan solos a la Release.",
    ],
    note: "GitHub te regala minutos de CI: el build tarda ~3-4 min y no necesitas instalar nada en tu PC. Los APK ya compilados también viajan en /apks del repo.",
  },
  aide: {
    title: "Compilar en el propio teléfono",
    steps: [
      "Instala AIDE Plus (de pago único) desde Google Play.",
      "Copia la carpeta android/ del repo al teléfono o clónalo con git.",
      "AIDE Plus → Abrir → «proyecto Gradle» → selecciona android/.",
      "Espera la sincronización (la primera descarga su Gradle wrapper).",
      "Pulsa ▶ Run. Instala desde Android 6.0 en adelante.",
    ],
    note: "AIDE Plus puede tardar o fallar con las dependencias de JitPack (libadb) y R8. Si te da problemas, usa GitHub Actions: el workflow ya compila todo.",
  },
  studio: {
    title: "La vía profesional",
    steps: [
      "Android Studio (o IntelliJ IDEA con el plugin de Android).",
      "File → Open → selecciona la carpeta android/ del repo.",
      "Deja que Gradle sincronice (JDK 17 viene embebido).",
      "Run ▶ en un dispositivo/emulador, o Build → Build APK(s).",
      "El APK queda en app/build/outputs/apk/debug/.",
    ],
    note: "Recomendado si quieres depurar con breakpoints: el código son ~400 líneas de Kotlin comentadas en español.",
  },
  windows: {
    title: "Desde cualquier PC con Windows",
    steps: [
      "Requisitos: JDK 17 (Temurin) y Git. Opcional: Gradle 8+.",
      "Abre cmd o PowerShell y ejecuta los comandos de la derecha.",
      "Si no tienes Gradle en el PATH, instala Android Studio y úsalo como wrapper, o descarga gradle-8.10-bin.zip.",
      "Instala el APK resultante por cable, Quick Share o ADB: adb install -r app-debug.apk.",
    ],
    note: "Compilar no requiere permisos especiales; ejecutar los ajustes sí usa root o ADB en el dispositivo destino.",
  },
};

export default function BuildGuide() {
  const [tab, setTab] = useState<TabId>("github");
  const active = STEPS[tab];

  return (
    <section id="compilar" className="relative overflow-hidden py-20">
      {/* fondo: chip macro */}
      <img src="/images/chip.jpg" alt="" aria-hidden="true" className="absolute inset-0 h-full w-full object-cover opacity-[.16]" />
      <div aria-hidden="true" className="absolute inset-0 bg-carbon-950/78" />

      <div className="relative mx-auto max-w-7xl px-4 sm:px-6">
        <SectionHeader
          index="// 08"
          eyebrow="FUENTE ABIERTA · © PATOMODZX"
          title={<>Compila tu propio APK.<br /><span className="text-mint">Sin pedir permiso.</span></>}
          sub="Nada de binarios misteriosos: el proyecto Android completo viaja dentro de este mismo repositorio. Tú decides cómo compilarlo — en la nube, en el propio teléfono o en tu PC."
        />

        {/* descarga directa del APK ya compilado */}
        <ApkCard />

        {/* tabs */}
        <div className="nice-scroll -mx-1 flex gap-2 overflow-x-auto px-1 pb-1" role="tablist" aria-label="Métodos de compilación">
          {TABS.map(({ id, label, icon: Icon }) => {
            const selected = tab === id;
            return (
              <button
                key={id}
                role="tab"
                aria-selected={selected}
                onClick={() => setTab(id)}
                className={`flex shrink-0 items-center gap-2 rounded-xl border px-4 py-2.5 text-[12.5px] font-semibold transition-all ${
                  selected ? "border-mint/50 bg-mint text-[#05281a] shadow-[0_10px_30px_rgba(61,220,132,.25)]" : "border-white/10 bg-carbon-900/80 text-silver-300 backdrop-blur-sm hover:text-silver-100"
                }`}
              >
                <Icon size={15} />{label}
              </button>
            );
          })}
        </div>

        <div className="mt-5 grid grid-cols-1 gap-5 lg:grid-cols-12">
          {/* pasos */}
          <div className="rounded-2xl border border-white/10 bg-carbon-950/85 p-6 backdrop-blur-md lg:col-span-5">
            <div className="flex items-center gap-3">
              <FileCode2 size={17} className="text-mint" />
              <h3 className="font-display text-[15px] font-bold text-silver-100">{active.title}</h3>
            </div>
            <ol className="mt-5 space-y-4">
              {active.steps.map((step, i) => (
                <li key={i} className="flex items-start gap-3">
                  <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-md border border-mint/30 bg-mint/10 font-mono text-[10px] font-bold text-mint">{i + 1}</span>
                  <span className="text-[12.5px] leading-relaxed text-silver-300">{step}</span>
                </li>
              ))}
            </ol>
            {active.note && (
              <div className="mt-5 flex items-start gap-2 rounded-xl border border-amberx/20 bg-amberx/5 p-3 text-[11px] leading-relaxed text-amberx/90">
                <Info size={13} className="mt-0.5 shrink-0" />
                <span>{active.note}</span>
              </div>
            )}
            <div className="mt-5 flex items-center gap-2 font-mono text-[9px] uppercase tracking-[0.22em] text-mint/80">
              <CheckCircle2 size={12} /> APK de depuración instalable al instante
            </div>
          </div>

          {/* código */}
          <div className="flex flex-col gap-4 lg:col-span-7">
            {tab === "github" && <CodeBlock title=".github/workflows/android.yml" code={WORKFLOW_YAML} />}
            {tab === "aide" && <CodeBlock title="app/build.gradle.kts — lo que compila (y lo que NO necesita)" code={APP_GRADLE} />}
            {tab === "studio" && <CodeBlock title="Estructura del proyecto android/" code={TREE} />}
            {tab === "windows" && <CodeBlock title="cmd — PowerShell clásico" code={WINDOWS_CMD} />}
            {tab !== "studio" && <CodeBlock title="Estructura del proyecto android/" code={TREE} />}
          </div>
        </div>
      </div>
    </section>
  );
}
