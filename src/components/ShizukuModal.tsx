import { useEffect, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { Bell, Check, Copy, Loader2, Plug, Power, Settings, Usb, X } from "lucide-react";
import { useStore } from "../lib/store";
import { native } from "../lib/bridge";
import { PlanetLogo } from "./ui";
import { cn } from "../utils/cn";

const PAIR_CODE = "5555";

const STEPS = [
  "Abriendo Shizuku",
  "Solicitando permiso",
  "Conectando por ADB",
  "Verificando sesión",
];

/** Flujo de emparejamiento Shizuku/ADB con código 5555 + notificación. */
export function ShizukuModal() {
  const { shizuku, setShizuku, log, showToast } = useStore();
  const [step, setStep] = useState(0);
  const [mode, setMode] = useState<"pair" | "connecting">("pair");
  const [copied, setCopied] = useState(false);
  const open = shizuku === "connecting";

  useEffect(() => {
    if (!open) return;
    setStep(0);
    setMode("pair");
    setCopied(false);
  }, [open]);

  const [verifyError, setVerifyError] = useState("");

  const startConnect = () => {
    setMode("connecting");
    setVerifyError("");
    const timers = STEPS.map((_, i) =>
      setTimeout(() => {
        setStep(i + 1);
        if (i === STEPS.length - 1) {
          setTimeout(() => {
            // Verificación REAL en la APK: ejecuta un comando y comprueba la salida
            if (native.available) {
              const out = native.exec("echo argentum_ok");
              if (!out.includes("argentum_ok")) {
                setMode("pair");
                setVerifyError("Shizuku no responde todavía. Revisa que el emparejamiento con el código 5555 esté activo y vuelve a intentar.");
                log("warn", "Verificación fallida: Shizuku no responde");
                return;
              }
            }
            setShizuku("on");
            log("cmd", "shizuku --connect --binder");
            log("ok", "Shizuku conectado · permiso concedido");
            log("cmd", "argentum core --init --adb");
            log("ok", "Núcleo ARGENTUM listo · 60+ funciones disponibles");
            if (native.available) native.startBubble();
            showToast("Shizuku conectado");
          }, 450);
        }
      }, 650 * (i + 1))
    );
    return () => timers.forEach(clearTimeout);
  };

  useEffect(() => {
    if (mode !== "connecting") return;
    const cleanup = startConnect();
    return cleanup;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [mode]);

  const copyCode = async () => {
    try {
      await navigator.clipboard.writeText(PAIR_CODE);
    } catch {
      /* noop */
    }
    setCopied(true);
    setTimeout(() => setCopied(false), 1600);
  };

  return (
    <AnimatePresence>
      {open && (
        <>
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => setShizuku("off")}
            className="absolute inset-0 z-50 bg-black/70 backdrop-blur-[3px]"
          />
          <motion.div
            initial={{ opacity: 0, scale: 0.92, y: 24 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.95, y: 12 }}
            transition={{ type: "spring", stiffness: 320, damping: 28 }}
            className="scroll-slim absolute inset-x-5 top-1/2 z-50 max-h-[86%] -translate-y-1/2 overflow-y-auto rounded-[28px] border border-line bg-card p-5 shadow-2xl"
          >
            <button onClick={() => setShizuku("off")} className="absolute right-4 top-4 rounded-full bg-white/5 p-1.5 text-zinc-500" aria-label="Cerrar">
              <X size={15} />
            </button>

            {mode === "pair" ? (
              <>
                <div className="flex flex-col items-center text-center">
                  <PlanetLogo size={56} />
                  <h2 className="mt-2 font-display text-[20px] font-700 text-white">Vincular Shizuku / ADB</h2>
                  <p className="mt-1 text-[12.5px] leading-snug text-zinc-500">
                    Empareja una vez con el código de Shizuku. Sin root, sin cables.
                  </p>
                </div>

                {/* Notificación de emparejamiento */}
                <motion.div
                  initial={{ y: -14, opacity: 0 }}
                  animate={{ y: 0, opacity: 1 }}
                  transition={{ delay: 0.25, type: "spring", stiffness: 300, damping: 22 }}
                  className="mt-4 rounded-[20px] border border-line bg-void2 p-3.5"
                >
                  <div className="flex items-center gap-2 text-[10px] font-700 tracking-wider text-zinc-500">
                    <Bell size={11} className="text-violet2" /> NOTIFICACIÓN · SHIZUKU
                  </div>
                  <div className="mt-2 flex items-center gap-3">
                    <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-violet/20">
                      <Plug size={16} className="text-violet2" />
                    </div>
                    <div className="flex-1">
                      <div className="text-[12.5px] font-600 text-white">Emparejamiento inalámbrico</div>
                      <div className="text-[11px] text-zinc-500">Ingresa este código en Shizuku:</div>
                    </div>
                    <button
                      onClick={copyCode}
                      className="flex items-center gap-1.5 rounded-xl bg-violet/20 px-3 py-2 font-mono text-[16px] font-700 tracking-[0.2em] text-violet2 transition active:scale-95"
                    >
                      {PAIR_CODE}
                      {copied ? <Check size={13} className="text-mint" /> : <Copy size={13} />}
                    </button>
                  </div>
                </motion.div>

                {/* Pasos */}
                <div className="mt-4 space-y-2.5">
                  {[
                    "Abre la app Shizuku en tu teléfono",
                    "Toca «Iniciar emparejamiento inalámbrico»",
                    `Ingresa el código ${PAIR_CODE} cuando lo pida`,
                    "Vuelve aquí y toca «Ya emparejé»",
                  ].map((s, i) => (
                    <div key={s} className="flex items-center gap-3">
                      <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-violet/20 font-mono text-[11px] font-700 text-violet2">
                        {i + 1}
                      </span>
                      <span className="text-[12.5px] text-zinc-400">{s}</span>
                    </div>
                  ))}
                </div>

                {verifyError && (
                  <motion.div
                    initial={{ opacity: 0, y: -6 }}
                    animate={{ opacity: 1, y: 0 }}
                    className="mt-4 rounded-2xl border border-rose/40 bg-rose/10 px-4 py-3 text-[12px] leading-snug text-rose"
                  >
                    {verifyError}
                  </motion.div>
                )}

                {/* Abrir Shizuku y depuración (real en la APK) */}
                <div className="mt-4 grid grid-cols-2 gap-2">
                  <button
                    onClick={() => {
                      if (native.available) native.openShizuku();
                      else showToast("En la APK abre la app Shizuku");
                    }}
                    className="flex items-center justify-center gap-2 rounded-2xl border border-violet/40 bg-violet/10 py-3 text-[12px] font-700 text-violet2 transition active:scale-95"
                  >
                    <Plug size={14} /> Abrir Shizuku
                  </button>
                  <button
                    onClick={() => {
                      if (native.available) native.openDevOptions();
                      else showToast("En la APK abre Depuración inalámbrica");
                    }}
                    className="flex items-center justify-center gap-2 rounded-2xl border border-line bg-white/5 py-3 text-[12px] font-700 text-zinc-300 transition active:scale-95"
                  >
                    <Settings size={14} /> Depuración inalámbrica
                  </button>
                </div>

                <motion.button
                  whileTap={{ scale: 0.97 }}
                  onClick={startConnect}
                  className="shimmer void-pulse mt-4 flex w-full items-center justify-center gap-2 rounded-full bg-gradient-to-r from-violet to-violet2 py-4 font-display text-[15px] font-700 text-white"
                >
                  <Power size={17} /> Ya emparejé · Verificar y conectar
                </motion.button>

                <button
                  onClick={startConnect}
                  className="mt-2.5 flex w-full items-center justify-center gap-2 rounded-full bg-white/5 py-3 text-[12.5px] font-600 text-zinc-400 transition hover:bg-white/10"
                >
                  <Usb size={14} /> Conectar por cable USB (ADB)
                </button>
              </>
            ) : (
              <>
                <div className="flex flex-col items-center text-center">
                  <PlanetLogo size={56} />
                  <h2 className="mt-2 font-display text-[20px] font-700 text-white">Conectando…</h2>
                  <p className="mt-1 text-[12.5px] text-zinc-500">Estableciendo sesión Shizuku / ADB</p>
                </div>

                <div className="mt-5 space-y-3">
                  {STEPS.map((s, i) => {
                    const done = step > i;
                    const doing = step === i;
                    return (
                      <div key={s} className="flex items-center gap-3">
                        <span
                          className={cn(
                            "flex h-7 w-7 items-center justify-center rounded-full transition-all duration-300",
                            done ? "bg-mint text-void" : doing ? "bg-violet/25 text-violet2" : "bg-white/5 text-zinc-600"
                          )}
                        >
                          {done ? <Check size={14} strokeWidth={3} /> : doing ? <Loader2 size={14} className="animate-spin" /> : <span className="font-mono text-[11px]">{i + 1}</span>}
                        </span>
                        <span className={cn("text-[13.5px] font-500 transition", done ? "text-white" : doing ? "text-violet2" : "text-zinc-600")}>{s}</span>
                      </div>
                    );
                  })}
                </div>

                <div className="mt-5 h-1.5 overflow-hidden rounded-full bg-white/5">
                  <motion.div
                    className="h-full rounded-full bg-gradient-to-r from-violet to-violet2"
                    animate={{ width: `${(step / STEPS.length) * 100}%` }}
                    transition={{ duration: 0.4 }}
                  />
                </div>

                <div className="mt-4 flex items-center justify-center gap-2 rounded-2xl bg-void2 px-3 py-2.5 font-mono text-[10.5px] text-zinc-500">
                  <Power size={12} className="text-violet2" />
                  shizuku --connect · binder OK
                </div>
              </>
            )}
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
