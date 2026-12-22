import { useEffect, useRef } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { TerminalSquare, Trash2, X } from "lucide-react";
import { useStore } from "../lib/store";
import { cn } from "../utils/cn";

const KIND_COLOR: Record<string, string> = {
  cmd: "text-pink",
  ok: "text-mint",
  info: "text-zinc-400",
  warn: "text-amber",
};

export function TerminalBody() {
  const { logs, clearLogs, shizuku } = useStore();
  const bodyRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const el = bodyRef.current;
    if (el) el.scrollTop = el.scrollHeight;
  }, [logs]);

  return (
    <div className="flex h-full flex-col">
      <div className="flex items-center justify-between border-b border-line px-4 py-3">
        <div className="flex items-center gap-2.5">
          <span className="flex gap-1.5">
            <span className="h-2.5 w-2.5 rounded-full bg-rose/80" />
            <span className="h-2.5 w-2.5 rounded-full bg-amber/80" />
            <span className="h-2.5 w-2.5 rounded-full bg-mint/80" />
          </span>
          <span className="font-mono text-[12px] font-500 text-zinc-300">adb shell — Shizuku</span>
        </div>
        <div className="flex items-center gap-2">
          <span className={cn("rounded-full px-2 py-0.5 font-mono text-[10px]", shizuku === "on" ? "bg-mint/15 text-mint" : "bg-white/5 text-zinc-500")}>
            {shizuku === "on" ? "● conectado" : "○ sin conexión"}
          </span>
          <button onClick={clearLogs} className="rounded-lg p-1.5 text-zinc-500 transition hover:bg-white/5 hover:text-zinc-300" aria-label="Limpiar terminal">
            <Trash2 size={14} />
          </button>
        </div>
      </div>

      <div ref={bodyRef} className="scroll-slim flex-1 overflow-y-auto px-4 py-3 font-mono text-[11.5px] leading-[1.7]">
        {logs.map((l) => (
          <div key={l.id} className="flex gap-2">
            <span className="shrink-0 text-zinc-600">{l.time}</span>
            <span className={cn("break-all", KIND_COLOR[l.kind])}>
              {l.kind === "cmd" && <span className="mr-1.5 text-violet2">$</span>}
              {l.text}
            </span>
          </div>
        ))}
        <div className="mt-1 flex items-center gap-2 text-zinc-500">
          <span className="text-violet2">$</span>
          <span className="term-cursor inline-block h-[14px] w-[8px] bg-violet2" />
        </div>
      </div>
    </div>
  );
}

/** Terminal como panel lateral (desktop) */
export function TerminalPanel() {
  return (
    <div className="flex h-full w-full flex-col overflow-hidden rounded-3xl border border-line bg-void2/90 backdrop-blur">
      <TerminalBody />
    </div>
  );
}

/** Terminal como sheet inferior dentro del teléfono (móvil) */
export function TerminalSheet() {
  const { terminalOpen, setTerminalOpen } = useStore();
  return (
    <AnimatePresence>
      {terminalOpen && (
        <>
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => setTerminalOpen(false)}
            className="absolute inset-0 z-40 bg-black/60 backdrop-blur-[2px]"
          />
          <motion.div
            initial={{ y: "105%" }}
            animate={{ y: 0 }}
            exit={{ y: "105%" }}
            transition={{ type: "spring", stiffness: 320, damping: 32 }}
            className="absolute inset-x-0 bottom-0 z-50 flex h-[62%] flex-col rounded-t-[28px] border-t border-line bg-void2"
          >
            <div className="flex items-center justify-between px-4 pt-2.5">
              <span className="flex items-center gap-2 text-[12px] font-600 text-zinc-400">
                <TerminalSquare size={14} className="text-violet2" /> Terminal ADB
              </span>
              <button onClick={() => setTerminalOpen(false)} className="rounded-full bg-white/5 p-1.5 text-zinc-400" aria-label="Cerrar terminal">
                <X size={15} />
              </button>
            </div>
            <TerminalBody />
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
