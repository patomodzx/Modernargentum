import { useEffect, useRef, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { Brain, Send, X } from "lucide-react";
import { useStore } from "../lib/store";
import { AI_SUGGESTIONS } from "../data/data";
import { PlanetLogo } from "./ui";
import { cn } from "../utils/cn";

export function AiAssistant() {
  const { aiOpen, setAiOpen, chat, askAi } = useStore();
  const [input, setInput] = useState("");
  const bodyRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const el = bodyRef.current;
    if (el) el.scrollTop = el.scrollHeight;
  }, [chat, aiOpen]);

  const send = () => {
    if (!input.trim()) return;
    askAi(input);
    setInput("");
  };

  return (
    <AnimatePresence>
      {aiOpen && (
        <>
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => setAiOpen(false)}
            className="absolute inset-0 z-50 bg-black/70 backdrop-blur-[3px]"
          />
          <motion.div
            initial={{ y: "104%" }}
            animate={{ y: 0 }}
            exit={{ y: "104%" }}
            transition={{ type: "spring", stiffness: 300, damping: 34 }}
            className="absolute inset-x-0 bottom-0 z-50 flex h-[78%] flex-col rounded-t-[28px] border-t border-line bg-void2"
          >
            {/* header */}
            <div className="flex items-center gap-3 border-b border-line px-4 py-3.5">
              <div className="relative">
                <PlanetLogo size={40} />
                <span className="absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-void2 bg-mint" />
              </div>
              <div className="flex-1">
                <div className="font-display text-[15px] font-700 text-white">IA ARGENTUM</div>
                <div className="text-[11px] text-mint">en línea · conoce todos tus juegos</div>
              </div>
              <button onClick={() => setAiOpen(false)} className="rounded-full bg-white/5 p-2 text-zinc-400" aria-label="Cerrar IA">
                <X size={16} />
              </button>
            </div>

            {/* mensajes */}
            <div ref={bodyRef} className="scroll-slim flex-1 overflow-y-auto px-4 py-4">
              <div className="space-y-3">
                {chat.map((m) => (
                  <motion.div
                    key={m.id}
                    initial={{ opacity: 0, y: 10, scale: 0.97 }}
                    animate={{ opacity: 1, y: 0, scale: 1 }}
                    transition={{ type: "spring", stiffness: 380, damping: 26 }}
                    className={cn("flex", m.from === "user" ? "justify-end" : "justify-start")}
                  >
                    <div
                      className={cn(
                        "max-w-[85%] whitespace-pre-line rounded-[20px] px-4 py-3 text-[13px] leading-relaxed",
                        m.from === "user"
                          ? "rounded-br-md bg-gradient-to-r from-violet to-violet2 text-white"
                          : "rounded-bl-md border border-line bg-card text-zinc-200"
                      )}
                    >
                      {m.text === "…" ? (
                        <span className="flex gap-1.5 py-1">
                          <span className="typing-dot h-2 w-2 rounded-full bg-violet2" />
                          <span className="typing-dot h-2 w-2 rounded-full bg-violet2" />
                          <span className="typing-dot h-2 w-2 rounded-full bg-violet2" />
                        </span>
                      ) : (
                        m.text
                      )}
                    </div>
                  </motion.div>
                ))}
              </div>

              {/* sugerencias */}
              <div className="mt-4 flex flex-wrap gap-2">
                {AI_SUGGESTIONS.map((s) => (
                  <button
                    key={s}
                    onClick={() => askAi(s)}
                    className="rounded-full border border-violet/40 bg-violet/10 px-3.5 py-2 text-[12px] font-600 text-violet2 transition hover:bg-violet/20 active:scale-95"
                  >
                    {s}
                  </button>
                ))}
              </div>
            </div>

            {/* input */}
            <div className="flex items-center gap-2.5 border-t border-line px-4 py-3.5">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-violet/15">
                <Brain size={17} className="text-violet2" />
              </div>
              <input
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => e.key === "Enter" && send()}
                placeholder="Pregunta por un juego o tu teléfono…"
                className="flex-1 rounded-full border border-line bg-card px-4 py-3 text-[13.5px] text-white outline-none placeholder:text-zinc-600 focus:border-violet"
              />
              <motion.button
                whileTap={{ scale: 0.88 }}
                onClick={send}
                className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-gradient-to-r from-violet to-violet2 text-white shadow-[0_8px_24px_-6px_rgba(124,58,237,0.7)]"
                aria-label="Enviar"
              >
                <Send size={17} />
              </motion.button>
            </div>
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
