import { useState } from "react";
import { motion } from "framer-motion";
import { Code2, Play, Puzzle, Search, Shield, Terminal } from "lucide-react";
import { useStore } from "../../lib/store";
import { SCRIPT_SAMPLE } from "../../data/data";
import { SectionTitle } from "../ui";
import { cn } from "../../utils/cn";

export function ModulesScreen() {
  const { setSearchOpen, log, showToast, shizuku } = useStore();
  const [running, setRunning] = useState(false);
  const [pluginsOn, setPluginsOn] = useState(false);

  const runScript = () => {
    if (shizuku !== "on") {
      log("warn", "Sin conexión Shizuku — el script no puede ejecutarse");
      showToast("Conecta Shizuku primero");
      return;
    }
    setRunning(true);
    log("cmd", "argentum script --run /sdcard/argentum/scripts/ejemplo.sh");
    setTimeout(() => log("info", "Leyendo script… 7 líneas"), 350);
    setTimeout(() => log("cmd", "argentum profile --set maximum"), 700);
    setTimeout(() => log("cmd", "adb shell wm size 756x1680"), 1050);
    setTimeout(() => log("cmd", "argentum touch --x 3.14 --y 2.20"), 1400);
    setTimeout(() => {
      log("ok", "Script ejecutado · juego listo");
      setRunning(false);
      showToast("Script ejecutado");
    }, 1750);
  };

  return (
    <div className="px-4 pb-6">
      <div className="mt-2 flex items-start justify-between">
        <div>
          <h1 className="font-display text-[30px] font-700 leading-none text-white">
            ARGENTUM
          </h1>
          <p className="mt-1 text-[13px] font-600 text-violet2">Modules</p>
        </div>
        <button onClick={() => setSearchOpen(true)} className="flex h-11 w-11 items-center justify-center rounded-full bg-card transition hover:bg-card2 active:scale-95" aria-label="Buscar">
          <Search size={18} className="text-zinc-300" />
        </button>
      </div>

      <button
        onClick={() => setSearchOpen(true)}
        className="mt-4 flex w-full items-center gap-3 rounded-full bg-card px-4 py-3.5 text-left transition hover:bg-card2 active:scale-[0.99]"
      >
        <Search size={17} className="text-zinc-500" />
        <span className="flex-1 text-[14px] text-zinc-500">Search: lag, heat, aim…</span>
        <span className="rounded-full bg-violet/25 px-3 py-1 text-[12px] font-700 text-violet2">All</span>
      </button>

      <h3 className="mb-3 mt-5 px-1 font-display text-[13px] font-600 uppercase tracking-[0.14em] text-zinc-400">Modules and scripts</h3>

      {/* Plugins */}
      <motion.div initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.35 }} className="rounded-[26px] border border-line bg-card p-4">
        <div className="flex items-start gap-3.5">
          <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-[18px] bg-violet/20">
            <Puzzle size={26} className="text-violet2" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="font-display text-[17px] font-700 text-white">Plugins</div>
            <div className="mt-1">
              <span className={cn("rounded-full px-2.5 py-1 text-[11px] font-600", pluginsOn ? "bg-mint/15 text-mint" : "bg-white/5 text-zinc-500")}>
                {pluginsOn ? "Activo" : "Apagado"}
              </span>
            </div>
            <div className="mt-1.5 font-mono text-[11.5px] text-mint">0 instalados · 0 activos</div>
          </div>
        </div>
        <p className="mt-3 text-[13px] leading-snug text-zinc-400">
          ARGENTUM corre tus plugins (formato AxManager), con banners, WebUI y el Vigía de plugins. AxManager queda solo como conexión.
        </p>
        <div className="mt-2.5 flex items-center gap-2 text-[12.5px] font-600 text-mint">
          <Shield size={14} /> Vigía de plugins vigilando
        </div>
        <motion.button
          whileTap={{ scale: 0.98 }}
          onClick={() => {
            setPluginsOn((v) => !v);
            log("cmd", "argentum plugins --watch on");
            showToast(pluginsOn ? "Plugins apagados" : "Vigía de plugins activo");
          }}
          className="mt-3.5 w-full rounded-full bg-gradient-to-r from-violet to-violet2 py-3.5 font-display text-[14px] font-700 text-white"
        >
          {pluginsOn ? "Apagar Plugins" : "Abrir Plugins"}
        </motion.button>
      </motion.div>

      {/* Scripts */}
      <motion.div initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.35, delay: 0.08 }} className="mt-4 rounded-[26px] border border-line bg-card p-4">
        <div className="flex items-start gap-3.5">
          <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-[18px] bg-violet/20">
            <Terminal size={26} className="text-violet2" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="font-display text-[17px] font-700 text-white">Scripts ARGENTUM</div>
            <div className="mt-1">
              <span className="rounded-full bg-white/5 px-2.5 py-1 text-[11px] font-600 text-zinc-500">Apagado</span>
            </div>
            <div className="mt-1.5 font-mono text-[11.5px] font-700 text-amber">off in ARGENTUM</div>
          </div>
        </div>
        <p className="mt-3 text-[13px] leading-snug text-zinc-400">
          Scripts de la comunidad (compatible con Brevent), ejecutados por ARGENTUM con Shizuku o AxManager. Revisados por el Escudo ARGENTUM, con vista previa.
        </p>

        {/* Editor */}
        <div className="mt-3.5 overflow-hidden rounded-2xl border border-line bg-void2">
          <div className="flex items-center justify-between border-b border-line px-3.5 py-2">
            <span className="flex items-center gap-2 font-mono text-[11px] text-zinc-400">
              <Code2 size={13} className="text-violet2" /> ejemplo.sh
            </span>
            <span className="font-mono text-[10px] text-zinc-600">shell · UTF-8</span>
          </div>
          <pre className="scroll-slim overflow-x-auto p-3.5 font-mono text-[11px] leading-[1.65] text-zinc-300">
            {SCRIPT_SAMPLE.split("\n").map((line, i) => (
              <div key={i} className="flex gap-3">
                <span className="w-4 shrink-0 select-none text-right text-zinc-700">{i + 1}</span>
                <span className={line.trim().startsWith("#") ? "text-zinc-600" : line.startsWith("void") ? "text-violet2" : ""}>
                  {line || " "}
                </span>
              </div>
            ))}
          </pre>
        </div>

        <motion.button
          whileTap={{ scale: 0.98 }}
          onClick={runScript}
          disabled={running}
          className={cn(
            "mt-3.5 flex w-full items-center justify-center gap-2 rounded-full py-3.5 font-display text-[14px] font-700 text-white transition",
            running ? "bg-card3" : "bg-gradient-to-r from-violet to-violet2"
          )}
        >
          <Play size={15} className={running ? "animate-pulse" : ""} />
          {running ? "Ejecutando…" : "Ejecutar script"}
        </motion.button>
      </motion.div>

      <div className="mt-5">
        <SectionTitle>Escudo ARGENTUM</SectionTitle>
        <div className="rounded-[26px] border border-line bg-card p-4 text-[13px] leading-snug text-zinc-400">
          Todo script pasa por el Escudo: bloquea comandos peligrosos (borrado de datos, cambios de sistema irreversibles) y muestra qué va a hacer antes de ejecutarse.
        </div>
      </div>
    </div>
  );
}
