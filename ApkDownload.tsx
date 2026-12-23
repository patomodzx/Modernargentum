import { useState } from "react";
import { Download, Check, ShieldCheck, FileArchive, BadgeCheck, Smartphone } from "lucide-react";
import { APK_B64, APK_BYTES, APK_SHA256 } from "../data/apk";

const FILENAME = "ARGENTUM-v2.3-R8-ofuscada-PatoModzX-TeamModzX.apk";

export function downloadApk() {
  try {
    const binary = atob(APK_B64);
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
    const blob = new Blob([bytes], { type: "application/vnd.android.package-archive" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = FILENAME;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    return true;
  } catch {
    return false;
  }
}

const KB = (APK_BYTES / 1048576).toFixed(1) + " MB";

/* ── Banner compacto (justo bajo el héroe) ─────────────────── */
export function ApkBanner() {
  const [done, setDone] = useState(false);
  return (
    <div className="relative border-b border-mint/15 bg-mint/[.055]">
      <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 py-3 sm:px-6">
        <div className="flex items-center gap-3">
          <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-mint/30 bg-mint/10">
            <FileArchive size={17} className="text-mint" />
          </span>
          <p className="leading-tight">
            <span className="block font-mono text-[8.5px] uppercase tracking-[0.26em] text-mint">Descarga directa · sin PC</span>
            <span className="mt-0.5 block text-[11.5px] font-semibold text-silver-100">ARGENTUM v2.3 · el APK real, dentro de esta página</span>
          </p>
        </div>
        <button
          onClick={() => { if (downloadApk()) { setDone(true); window.setTimeout(() => setDone(false), 2400); } }}
          className="group flex items-center gap-2 rounded-xl bg-mint px-4 py-2.5 font-mono text-[10px] font-bold uppercase tracking-[0.18em] text-[#05281a] transition-all hover:bg-[#55e696]"
        >
          {done ? <Check size={14} strokeWidth={3} /> : <Download size={14} className="transition-transform group-hover:translate-y-0.5" />}
          {done ? "¡Descargada!" : `Descargar APK · ${KB}`}
        </button>
      </div>
    </div>
  );
}

/* ── Tarjeta completa (sección Compilar) ───────────────────── */
export function ApkCard() {
  const [done, setDone] = useState(false);
  return (
    <div className="relative overflow-hidden rounded-2xl border border-mint/30 bg-mint/[.06] p-6">
      <div aria-hidden="true" className="pointer-events-none absolute -right-8 -top-8 h-40 w-40 rounded-full bg-mint/10 blur-3xl" />
      <div className="flex flex-wrap items-center justify-between gap-5">
        <div className="max-w-md">
          <div className="flex items-center gap-2 font-mono text-[9px] uppercase tracking-[0.28em] text-mint"><ShieldCheck size={12} /> Descarga directa · sin compilar</div>
          <h3 className="mt-2 font-display text-[18px] font-bold leading-snug text-silver-100">El APK ya compilado y ofuscado con R8, aquí</h3>
          <ul className="mt-3 space-y-1.5 text-[11px] text-silver-400">
            <li className="flex items-center gap-2"><BadgeCheck size={12} className="text-mint" /> {KB} · release minificada + recursos reducidos</li>
            <li className="flex items-center gap-2"><BadgeCheck size={12} className="text-mint" /> Android 6.0+ · INTERNET solo para tu ADB local (127.0.0.1), sin enviar datos</li>
            <li className="flex items-center gap-2"><BadgeCheck size={12} className="text-mint" /> © PatoModzX · Team ModzX — todos los derechos reservados</li>
            <li className="flex items-center gap-2"><Smartphone size={12} className="text-mint" /> Instala activando «Instalar apps desconocidas»</li>
          </ul>
          <p className="mt-3 break-all font-mono text-[7.5px] leading-relaxed text-silver-600">SHA-256: {APK_SHA256}</p>
        </div>
        <div className="flex flex-col items-stretch gap-2">
          <button
            onClick={() => { if (downloadApk()) { setDone(true); window.setTimeout(() => setDone(false), 2400); } }}
            className="group relative flex items-center justify-center gap-3 overflow-hidden rounded-2xl bg-mint px-8 py-6 font-display text-[15px] font-extrabold uppercase tracking-wide text-[#05281a] shadow-[0_18px_50px_rgba(61,220,132,.35)] transition-all hover:-translate-y-0.5"
          >
            <span aria-hidden="true" className="pointer-events-none absolute inset-y-0 w-16 bg-white/50 blur-md animate-sweep" />
            {done ? <Check size={22} strokeWidth={3} /> : <Download size={22} className="transition-transform group-hover:translate-y-0.5" />}
            {done ? "¡ARGENTUM descargada!" : `Descargar APK · ${KB}`}
          </button>
          <p className="text-center font-mono text-[8px] uppercase tracking-[0.22em] text-silver-600">Firma ad-hoc · instalable directo · también en /apks/ del repo</p>
        </div>
      </div>
    </div>
  );
}

export default ApkBanner;
