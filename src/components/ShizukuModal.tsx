import { useEffect, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { Check, ExternalLink, Plug, Settings, Usb, X } from "lucide-react";
import { useStore } from "../lib/store";
import { native } from "../lib/bridge";
import { PlanetLogo } from "./ui";

/** Conexión real: no inventa códigos ni muestra conectado hasta que Android lo confirme. */
export function ShizukuModal() {
  const { shizuku, setShizuku, log, showToast } = useStore();
  const [checking, setChecking] = useState(false);
  const [error, setError] = useState("");
  const open = shizuku === "connecting";

  useEffect(() => {
    if (!open) return;
    setChecking(false);
    setError("");
  }, [open]);

  const checkConnection = () => {
    setChecking(true);
    setError("");
    if (!native.available) {
      setError("Esta función solo está disponible dentro de la APK.");
      setChecking(false);
      return;
    }
    native.requestShizuku();
    let tries = 0;
    const timer = window.setInterval(() => {
      tries += 1;
      if (native.isReady()) {
        window.clearInterval(timer);
        setChecking(false);
        setShizuku("on");
        log("ok", "Conexión verificada: " + (native.connectionMode() || "Shizuku/ADB"));
        showToast("Conexión verificada");
      } else if (tries >= 12) {
        window.clearInterval(timer);
        setChecking(false);
        setError("No hay una sesión autorizada. Abre Shizuku, inicia su servicio y luego vuelve aquí para verificar.");
        log("warn", "Verificación fallida: no hay Shizuku ni ADB autorizados");
      }
    }, 500);
  };

  return <AnimatePresence>{open && <>
    <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => setShizuku("off")} className="absolute inset-0 z-50 bg-black/70 backdrop-blur-[3px]" />
    <motion.div initial={{ opacity: 0, scale: .94, y: 20 }} animate={{ opacity: 1, scale: 1, y: 0 }} exit={{ opacity: 0, scale: .96 }} className="scroll-slim absolute inset-x-5 top-1/2 z-50 max-h-[86%] -translate-y-1/2 overflow-y-auto rounded-[28px] border border-line bg-card p-5 shadow-2xl">
      <button onClick={() => setShizuku("off")} className="absolute right-4 top-4 rounded-full bg-white/5 p-1.5 text-zinc-500" aria-label="Cerrar"><X size={15} /></button>
      <div className="flex flex-col items-center text-center"><PlanetLogo size={56} /><h2 className="mt-2 font-display text-[20px] font-700 text-white">Conectar ARGENTUM</h2><p className="mt-1 text-[12.5px] leading-snug text-zinc-500">La app solo mostrará conectado después de comprobar una sesión real.</p></div>

      <div className="mt-4 rounded-[20px] border border-line bg-void2 p-4 text-[12px] leading-relaxed text-zinc-400">
        <div className="font-700 text-white">Shizuku recomendado</div>
        <div className="mt-1">Shizuku no usa un código fijo aquí. Para ADB inalámbrico, ARGENTUM abrirá una notificación: ahí aparece el campo donde debes escribir el código de 6 dígitos que muestra Android.</div>
      </div>

      <div className="mt-4 grid gap-2">
        <button onClick={() => native.available ? native.openShizuku() : showToast("Abre Shizuku manualmente en el teléfono")} className="flex items-center justify-center gap-2 rounded-2xl border border-violet/40 bg-violet/10 py-3 text-[12px] font-700 text-violet2"><ExternalLink size={14} /> Abrir Shizuku</button>
        <button onClick={() => native.available ? native.openDevOptions() : showToast("Abre Ajustes → Sistema → Opciones de desarrollador")} className="flex items-center justify-center gap-2 rounded-2xl border border-line bg-white/5 py-3 text-[12px] font-700 text-zinc-300"><Settings size={14} /> Abrir opciones de desarrollador</button>
        <button onClick={() => native.available ? native.startPairing() : showToast("Disponible dentro de la APK")} className="flex items-center justify-center gap-2 rounded-2xl border border-mint/30 bg-mint/10 py-3 text-[12px] font-700 text-mint"><Usb size={14} /> Iniciar emparejamiento ADB</button>
      </div>

      <div className="mt-4 rounded-2xl border border-amber-400/20 bg-amber-400/5 p-3 text-[11px] leading-relaxed text-amber-200/80"><Usb size={13} className="mr-1 inline" />ADB por USB requiere un ordenador con Android SDK/ADB y depuración USB activa. No es una conexión que la APK pueda crear por sí sola desde el mismo teléfono.</div>
      {error && <div className="mt-3 rounded-2xl border border-rose/40 bg-rose/10 px-4 py-3 text-[12px] leading-snug text-rose">{error}</div>}
      <motion.button whileTap={{ scale: .97 }} disabled={checking} onClick={checkConnection} className="mt-4 flex w-full items-center justify-center gap-2 rounded-full bg-gradient-to-r from-violet to-violet2 py-4 font-display text-[15px] font-700 text-white disabled:opacity-60">{checking ? <><span className="animate-spin">◌</span> Verificando conexión real…</> : <><Check size={17} /> Ya inicié Shizuku · Verificar</>}</motion.button>
      <div className="mt-3 flex items-center justify-center gap-2 text-[10.5px] text-zinc-600"><Plug size={12} /> Estado actual: {native.available ? (native.connectionMode() || "Sin conexión") : "Modo web"}</div>
    </motion.div>
  </>}</AnimatePresence>;
}
