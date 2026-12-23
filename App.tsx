import apk from "./data/apk";
import project from "./data/project";

function save(base64: string, name: string, type: string) {
  const bin = atob(base64.trim());
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  const url = URL.createObjectURL(new Blob([bytes], { type }));
  const a = document.createElement("a");
  a.href = url;
  a.download = name;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 10000);
}

const kb = (b64: string) => `${Math.round((b64.length * 0.75) / 1024)} KB`;

export default function App() {
  return (
    <main className="mx-auto flex min-h-screen max-w-xl flex-col justify-center px-6 py-16 text-zinc-100">
      <p className="text-sm text-violet-300">Versión 21.0.0 · Android 11 o superior</p>
      <h1 className="mt-2 text-5xl font-black tracking-tight">ARGENTUM</h1>
      <p className="mt-4 text-zinc-400">La app compilada y el proyecto Android completo, listo para GitHub, Android Studio y AIDE Plus.</p>

      <div className="mt-8 grid gap-3">
        <button
          onClick={() => save(apk, "ARGENTUM-21.0.0.apk", "application/vnd.android.package-archive")}
          className="flex items-center justify-between rounded-xl bg-violet-600 px-5 py-4 text-left font-bold hover:bg-violet-500"
        >
          Descargar APK <span className="text-sm font-normal text-violet-200">{kb(apk)}</span>
        </button>
        <button
          onClick={() => save(project, "ARGENTUM-21-proyecto.zip", "application/zip")}
          className="flex items-center justify-between rounded-xl border border-zinc-700 px-5 py-4 text-left font-bold hover:border-zinc-500"
        >
          Descargar proyecto (ZIP) <span className="text-sm font-normal text-zinc-400">{kb(project)}</span>
        </button>
      </div>

      <h2 className="mt-12 text-lg font-bold">Instalar</h2>
      <ol className="mt-3 list-decimal space-y-2 pl-5 text-zinc-300">
        <li>Desinstala la versión anterior de ARGENTUM: la firma es distinta.</li>
        <li>Inicia Shizuku con la depuración inalámbrica, o usa root.</li>
        <li>Instala la APK, ábrela, toca ACTIVAR y acepta el permiso.</li>
      </ol>

      <h2 className="mt-8 text-lg font-bold">Compilar</h2>
      <ul className="mt-3 list-disc space-y-2 pl-5 text-zinc-300">
        <li>GitHub: sube las carpetas <code>android</code> y <code>.github</code>, y ejecuta el workflow en Actions.</li>
        <li>Windows: abre <code>android</code> en Android Studio, o doble clic en <code>compilar.bat</code>.</li>
        <li>AIDE Plus: importa <code>android</code> como proyecto Gradle.</li>
      </ul>
    </main>
  );
}
