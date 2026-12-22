import { useMemo, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { ChevronRight, Search, X } from "lucide-react";
import { useStore } from "../lib/store";
import { FEATURES, GAMES } from "../data/data";
import { Icon } from "./ui";
import { cn } from "../utils/cn";

export function SearchOverlay() {
  const { searchOpen, setSearchOpen, setGame, setTab } = useStore();
  const [q, setQ] = useState("");

  const results = useMemo(() => {
    const needle = q.trim().toLowerCase();
    if (!needle) return null;
    const games = GAMES.filter((g) => g.name.toLowerCase().includes(needle) || g.tag.toLowerCase().includes(needle));
    const feats = FEATURES.filter(
      (f) => f.title.toLowerCase().includes(needle) || f.desc.toLowerCase().includes(needle) || f.section.toLowerCase().includes(needle)
    ).slice(0, 8);
    return { games, feats };
  }, [q]);

  return (
    <AnimatePresence>
      {searchOpen && (
        <>
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => setSearchOpen(false)}
            className="absolute inset-0 z-50 bg-black/70 backdrop-blur-[3px]"
          />
          <motion.div
            initial={{ opacity: 0, y: -16 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -12 }}
            transition={{ type: "spring", stiffness: 340, damping: 30 }}
            className="absolute inset-x-4 top-4 z-50 overflow-hidden rounded-[24px] border border-line bg-card shadow-2xl"
          >
            <div className="flex items-center gap-3 border-b border-line px-4 py-3.5">
              <Search size={17} className="text-violet2" />
              <input
                autoFocus
                value={q}
                onChange={(e) => setQ(e.target.value)}
                placeholder="Search: lag, heat, aim…"
                className="flex-1 bg-transparent text-[14px] text-white outline-none placeholder:text-zinc-600"
              />
              <button onClick={() => setSearchOpen(false)} className="rounded-full bg-white/5 p-1.5 text-zinc-400" aria-label="Cerrar buscador">
                <X size={15} />
              </button>
            </div>

            <div className="scroll-slim max-h-[52vh] overflow-y-auto p-3">
              {!results && (
                <div className="px-2 py-6 text-center">
                  <p className="text-[13px] text-zinc-500">Escribe para buscar juegos, funciones y comandos</p>
                  <div className="mt-3 flex flex-wrap justify-center gap-2">
                    {["fps", "sensibilidad", "free fire", "resolución", "caché", "ia"].map((s) => (
                      <button
                        key={s}
                        onClick={() => setQ(s)}
                        className="rounded-full bg-white/5 px-3 py-1.5 text-[12px] font-600 text-zinc-400 transition hover:bg-violet/20 hover:text-violet2"
                      >
                        {s}
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {results && results.games.length === 0 && results.feats.length === 0 && (
                <p className="px-2 py-6 text-center text-[13px] text-zinc-500">Nada encontrado para “{q}”</p>
              )}

              {results && results.games.length > 0 && (
                <>
                  <p className="px-2 pb-1.5 pt-1 text-[11px] font-700 uppercase tracking-wider text-zinc-600">Juegos</p>
                  {results.games.map((g) => (
                    <button
                      key={g.id}
                      onClick={() => {
                        setGame(g);
                        setSearchOpen(false);
                        setQ("");
                      }}
                      className="flex w-full items-center gap-3 rounded-2xl px-2.5 py-2.5 text-left transition hover:bg-white/5"
                    >
                      <span className={cn("flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br", g.grad)}>
                        <Icon name={g.icon} className="h-4.5 w-4.5 text-white" />
                      </span>
                      <span className="flex-1">
                        <span className="block text-[13.5px] font-600 text-white">{g.name}</span>
                        <span className="block font-mono text-[10px] text-zinc-500">{g.pkg}</span>
                      </span>
                      <ChevronRight size={15} className="text-zinc-600" />
                    </button>
                  ))}
                </>
              )}

              {results && results.feats.length > 0 && (
                <>
                  <p className="px-2 pb-1.5 pt-3 text-[11px] font-700 uppercase tracking-wider text-zinc-600">Funciones</p>
                  {results.feats.map((f) => (
                    <button
                      key={f.id}
                      onClick={() => {
                        setTab(f.section === "Motor de juego" || f.section === "Sonido" ? "game" : f.section === "Sistema" ? "system" : "system");
                        setSearchOpen(false);
                        setQ("");
                      }}
                      className="flex w-full items-center gap-3 rounded-2xl px-2.5 py-2.5 text-left transition hover:bg-white/5"
                    >
                      <span className="flex h-9 w-9 items-center justify-center rounded-full bg-violet/15">
                        <Icon name={f.icon} className="h-4 w-4 text-violet2" />
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="block truncate text-[13.5px] font-600 text-white">{f.title}</span>
                        <span className="block truncate text-[11px] text-zinc-500">{f.section}</span>
                      </span>
                      <ChevronRight size={15} className="text-zinc-600" />
                    </button>
                  ))}
                </>
              )}
            </div>
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
