import { useEffect, useRef, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import {
  Gamepad2, Zap, Flame, Leaf, Skull, Gauge, MonitorPlay, Play, X,
  Fingerprint, ShieldCheck, Wifi, Info, Check,
} from "lucide-react";
import { GAMES, FPS_TARGETS, RESOLUTIONS } from "../data/pro";
import { useSystem } from "../system/SystemContext";
import { SectionHeader } from "./ui";

type Perf = "EQUILIBRADO" | "RENDIMIENTO" | "EXTREMO";
const PERF_FLOW: Perf[] = ["EQUILIBRADO", "RENDIMIENTO", "EXTREMO"];
const PERF_META: Record<Perf, { color: string; icon: typeof Flame }> = {
  EQUILIBRADO: { color: "#a7abb8", icon: Leaf },
  RENDIMIENTO: { color: "#3ddc84", icon: Zap },
  EXTREMO:     { color: "#ff6b57", icon: Flame },
};

export default function GameSpace() {
  const sys = useSystem();
  const [spaceOn, setSpaceOn] = useState(true);
  const [fpsOn, setFpsOn] = useState(true);
  const [bubbleOpen, setBubbleOpen] = useState(true);
  const [resIdx, setResIdx] = useState(0);
  const [perf, setPerf] = useState<Perf>("RENDIMIENTO");
  const [fps, setFps] = useState(60);
  const [, setKills] = useState(214);
  const [held, setHeld] = useState<string | null>(null);      // juego en config por long-press
  const [targetFps, setTargetFps] = useState<number>(90);
  const [launching, setLaunching] = useState<string | null>(null);
  const holdTimer = useRef<number | null>(null);

  // FPS animado según resolución + perfil
  useEffect(() => {
    const base = resIdx === 1 ? 132 : resIdx === 2 ? 108 : resIdx === 3 ? 84 : 60;
    const cap = perf === "EXTREMO" ? base : perf === "RENDIMIENTO" ? Math.min(base, 90) : 60;
    const t = window.setInterval(() => {
      setFps(Math.round(cap - Math.random() * 7 + Math.sin(Date.now() / 420) * 2));
    }, 140);
    return () => window.clearInterval(t);
  }, [resIdx, perf]);

  const startHold = (id: string) => {
    holdTimer.current = window.setTimeout(() => setHeld(id), 550);
  };
  const cancelHold = (fire: boolean, id: string) => {
    if (holdTimer.current) { window.clearTimeout(holdTimer.current); holdTimer.current = null; }
    if (fire) {
      setLaunching(id);
      window.setTimeout(() => setLaunching(null), 2100);
    }
  };

  const killNow = () => {
    setKills(k => k + Math.floor(Math.random() * 30) + 12);
    sys.runAction("kill_bg");
  };

  const cyclePerf = () => setPerf(p => PERF_FLOW[(PERF_FLOW.indexOf(p) + 1) % PERF_FLOW.length]);
  const cycleRes = () => setResIdx(i => (i + 1) % RESOLUTIONS.length);

  return (
    <section id="gamespace" className="relative overflow-hidden border-y border-white/5 bg-carbon-900/60 py-20">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <SectionHeader
          index="// 02"
          eyebrow="MODO JUEGO · GAME SPACE"
          title={<>Tu flotante gamer,<br /><span className="text-mint">profesional, no cutre</span></>}
          sub="ARGENTUM dibuja su propio Game Space encima de cualquier juego (una pestaña lateral que se despliega en un panel con monitor en vivo, modos de rendimiento, mira, captura, cronómetro, brillo y volumen): limpiar procesos, perfil EXTREMO en vivo, resolución global reversible y un contador FPS independiente. No es un mock: en el APK es una Window real con permiso SYSTEM_ALERT_WINDOW."
        />

        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          {/* ── Columna de texto ─────────────────────────── */}
          <div className="flex flex-col gap-5 lg:col-span-4">
            <ul className="space-y-4">
              {[
                { icon: Gamepad2, t: "Un toque abre el juego", d: "La lista detecta los juegos instalados. Mantén pulsado para configurar antes de lanzar." },
                { icon: Flame, t: "Perfil EXTREMO en vivo", d: "Cambia Equilibrado → Rendimiento → Extremo sin salir del juego, desde el flotante." },
                { icon: Skull, t: "Kill de procesos en 1 toque", d: "am kill-all instantáneo: libera la RAM cacheada que tu celular «pierde» solo." },
                { icon: MonitorPlay, t: "Resolución global reversible", d: "wm size: 720p/900p/1080p mientras juegas. Un toque en Reset y vuelve todo." },
                { icon: Gauge, t: "Overlay FPS independiente", d: "Contador pequeno y arrastrable (Choreographer mide frames reales, no mentira)." },
              ].map(({ icon: I, t, d }) => (
                <li key={t} className="flex items-start gap-3">
                  <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-mint/25 bg-mint/10"><I size={17} className="text-mint" /></span>
                  <span>
                    <span className="block text-[13px] font-semibold text-silver-100">{t}</span>
                    <span className="mt-0.5 block text-[11px] leading-snug text-silver-500">{d}</span>
                  </span>
                </li>
              ))}
            </ul>

            <div className="panel-inset p-4 text-[10.5px] leading-relaxed text-silver-500">
              <div className="flex items-center gap-2 font-mono text-[9px] uppercase tracking-[0.24em] text-amberx"><Info size={12} /> Honesto</div>
              <p className="mt-1.5">El FPS objetivo de 90/120/144 Hz es <em>estimado</em>: el panel y el thermal throttling deciden. Nunca prometemos un número exacto; eliminamos los cuellos de botella que sí dependen del sistema.</p>
            </div>

            <div className="flex flex-wrap gap-2">
              {[{ icon: Wifi, t: "ADB inalámbrico" }, { icon: ShieldCheck, t: "Shizuku ready" }, { icon: Fingerprint, t: "ROOT opcional" }].map(({ icon: I, t }) => (
                <span key={t} className="chip flex items-center gap-1.5 px-3 py-1.5 font-mono text-[9.5px] uppercase tracking-wider text-silver-400"><I size={11} className="text-mint" />{t}</span>
              ))}
            </div>
          </div>

          {/* ── Arena / teléfono gaming ──────────────────── */}
          <div className="lg:col-span-8">
            <div className="relative overflow-hidden rounded-3xl border border-carbon-600 shadow-[0_35px_90px_rgba(0,0,0,.6)]">
              <img src="/images/chip.jpg" alt="Escena de videojuego renderizada por el chip: partida competitiva en curso" className="absolute inset-0 h-full w-full object-cover" />
              <div aria-hidden="true" className="absolute inset-0 bg-[#05070a]/68" />

              {/* HUD superior del juego */}
              <div className="relative flex items-center justify-between border-b border-white/10 bg-black/45 px-4 py-2 backdrop-blur-sm">
                <span className="font-mono text-[9px] uppercase tracking-[0.3em] text-orange-300/90">Garena Free Fire · rankeada</span>
                <span className="font-mono text-[9px] text-silver-400">Ping: <span className="text-mint">28 ms</span></span>
              </div>

              {/* escenario */}
              <div className="relative flex h-[300px] items-center justify-center sm:h-[330px]">
                <p className="font-mono text-[10px] uppercase tracking-[0.4em] text-white/25">— zona de juego —</p>

                {/* overlay FPS (flotante independiente) */}
                {fpsOn && (
                  <div className="absolute left-3 top-3 rounded-md border border-mint/40 bg-black/75 px-2 py-1 font-mono text-[11px] font-bold text-mint shadow-[0_0_18px_rgba(61,220,132,.25)] backdrop-blur-sm select-none">
                    {fps} <span className="text-[7px] text-mint/70">FPS</span>
                  </div>
                )}

                {/* Game Space: burbuja redonda que se expande en un panel de botones circulares */}
                <AnimatePresence>
                  {spaceOn && (
                    <motion.div
                      initial={{ scale: 0.6, opacity: 0 }}
                      animate={{ scale: 1, opacity: 1 }}
                      exit={{ scale: 0.6, opacity: 0 }}
                      transition={{ type: "spring", stiffness: 300, damping: 24 }}
                      className="absolute right-3 top-1/2 flex -translate-y-1/2 items-center gap-2"
                      role="toolbar" aria-label="Game Space"
                    >
                      <AnimatePresence>
                        {bubbleOpen && (
                          <motion.div
                            initial={{ opacity: 0, x: 16 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: 16 }}
                            className="flex items-start gap-0.5 rounded-[28px] border border-mint/25 bg-[#171920]/95 p-2 shadow-[0_18px_50px_rgba(0,0,0,.6)] backdrop-blur-md"
                          >
                            {(() => { const M = PERF_META[perf]; const I = M.icon; return (
                              <button onClick={cyclePerf} className="flex w-[54px] flex-col items-center gap-1 rounded-2xl py-1 transition-transform active:scale-95" aria-label="Cambiar perfil">
                                <span className="flex h-10 w-10 items-center justify-center rounded-full bg-carbon-750"><I size={18} style={{ color: M.color }} /></span>
                                <span className="text-[9px] font-medium text-silver-400">{perf === "RENDIMIENTO" ? "Rend." : perf === "EQUILIBRADO" ? "Equil." : "Extremo"}</span>
                              </button>
                            ); })()}
                            <button onClick={killNow} className="flex w-[54px] flex-col items-center gap-1 rounded-2xl py-1 transition-transform active:scale-95" aria-label="Limpiar procesos">
                              <span className="flex h-10 w-10 items-center justify-center rounded-full bg-carbon-750"><Skull size={18} className="text-mint" /></span>
                              <span className="text-[9px] font-medium text-silver-400 tabular-nums">Limpiar</span>
                            </button>
                            <button onClick={cycleRes} className="flex w-[54px] flex-col items-center gap-1 rounded-2xl py-1 transition-transform active:scale-95" aria-label="Cambiar resolución">
                              <span className="flex h-10 w-10 items-center justify-center rounded-full bg-carbon-750"><MonitorPlay size={18} className="text-mint" /></span>
                              <span className="text-[9px] font-medium text-silver-400">{RESOLUTIONS[resIdx].label}</span>
                            </button>
                            <button onClick={() => setFpsOn(v => !v)} className="flex w-[54px] flex-col items-center gap-1 rounded-2xl py-1 transition-transform active:scale-95" aria-label="Contador FPS">
                              <span className={`flex h-10 w-10 items-center justify-center rounded-full ${fpsOn ? "bg-mint/20" : "bg-carbon-750"}`}><Gauge size={18} className="text-mint" /></span>
                              <span className="text-[9px] font-medium text-silver-400">FPS {fpsOn ? "on" : "off"}</span>
                            </button>
                            <button onClick={() => setSpaceOn(false)} className="flex w-[54px] flex-col items-center gap-1 rounded-2xl py-1 transition-transform active:scale-95" aria-label="Cerrar Game Space">
                              <span className="flex h-10 w-10 items-center justify-center rounded-full bg-carbon-750"><X size={18} className="text-coral" /></span>
                              <span className="text-[9px] font-medium text-silver-400">Cerrar</span>
                            </button>
                          </motion.div>
                        )}
                      </AnimatePresence>
                      <button
                        onClick={() => setBubbleOpen(v => !v)}
                        className="flex h-[54px] w-[54px] shrink-0 items-center justify-center rounded-full bg-mint text-[#05281a] shadow-[0_10px_28px_rgba(61,220,132,.45)] transition-transform active:scale-90"
                        aria-label="Abrir o cerrar la burbuja de Game Space" aria-expanded={bubbleOpen}
                      >
                        <Zap size={26} strokeWidth={2.4} fill="currentColor" fillOpacity={0.25} />
                      </button>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>

              {/* controles de la demo */}
              <div className="relative flex flex-wrap items-center justify-between gap-2 border-t border-white/10 bg-black/55 px-4 py-2.5 backdrop-blur-sm">
                <span className="font-mono text-[8.5px] uppercase tracking-[0.24em] text-silver-500">Demo en vivo · en el APK es un overlay real</span>
                <button onClick={() => setSpaceOn(v => !v)} className="rounded-lg border border-mint/40 bg-mint/10 px-3 py-1.5 font-mono text-[9px] font-bold uppercase tracking-widest text-mint transition-colors hover:bg-mint hover:text-[#05281a]">
                  {spaceOn ? "Ocultar flotante" : "Mostrar Game Space"}
                </button>
              </div>
            </div>

            {/* resolución actual + nota */}
            <div className="mt-3 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-carbon-700 bg-carbon-850 px-4 py-2.5">
              <span className="font-mono text-[10px] text-silver-400">wm size → <span className="text-mint">{RESOLUTIONS[resIdx].cmd}</span></span>
              <span className="font-mono text-[8px] uppercase tracking-widest text-silver-600">global · reversible con «wm size reset»</span>
            </div>

            {/* ── Launcher de juegos (toque = abrir · mantener = configurar) ── */}
            <h3 className="mt-5 font-mono text-[10px] uppercase tracking-[0.28em] text-silver-500">Tus juegos instalados <span className="text-mint">(mantén pulsado para configurar)</span></h3>
            <div className="mt-2 grid grid-cols-2 gap-2 sm:grid-cols-4">
              {GAMES.map(g => (
                <button
                  key={g.id}
                  onPointerDown={() => startHold(g.id)}
                  onPointerUp={() => cancelHold(true, g.id)}
                  onPointerLeave={() => cancelHold(false, g.id)}
                  onContextMenu={e => e.preventDefault()}
                  className="group relative flex touch-none select-none flex-col items-center gap-1.5 rounded-2xl border border-carbon-700 bg-carbon-850 p-3 text-center transition-all hover:border-mint/30"
                  aria-label={`${g.name} — mantener pulsado para configurar`}
                >
                  <span className="flex h-12 w-12 items-center justify-center rounded-xl border border-white/8 bg-carbon-800">
                    <Gamepad2 size={22} style={{ color: g.hue }} strokeWidth={1.8} />
                  </span>
                  <span className="text-[9px] font-semibold leading-tight text-silver-300">{g.name}</span>
                  <span className="font-mono text-[6.5px] uppercase tracking-widest text-silver-600">{g.genre}</span>
                  <Play size={10} className="absolute right-2 top-2 text-silver-600 transition-colors group-hover:text-mint" />
                </button>
              ))}
            </div>

            {/* banner de lanzamiento simulado */}
            <AnimatePresence>
              {launching && (
                <motion.div initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }} className="mt-2 flex items-center gap-2 rounded-xl border border-mint/30 bg-mint/10 px-4 py-2 text-[11px] font-medium text-mint">
                  <Zap size={13} /> En tu teléfono esto abriría {GAMES.find(g => g.id === launching)?.name} con el perfil {perf} ya aplicado…
                  <Check size={13} className="ml-auto" />
                </motion.div>
              )}
            </AnimatePresence>

            {/* ── Popover de configuración por pulsación larga ── */}
            <AnimatePresence>
              {held && (
                <>
                  <button className="fixed inset-0 z-30 cursor-default bg-black/50" onClick={() => setHeld(null)} aria-label="Cerrar configuración" />
                  <motion.div
                    initial={{ opacity: 0, scale: .92, y: 10 }}
                    animate={{ opacity: 1, scale: 1, y: 0 }}
                    exit={{ opacity: 0, scale: .94, y: 6 }}
                    className="fixed left-1/2 top-1/2 z-40 w-[min(430px,92vw)] -translate-x-1/2 -translate-y-1/2 rounded-2xl border border-carbon-600 bg-carbon-850 p-5 shadow-[0_30px_80px_rgba(0,0,0,.7)]"
                    role="dialog" aria-modal="true" aria-label={`Configurar ${GAMES.find(g => g.id === held)?.name}`}
                  >
                    <div className="flex items-center justify-between">
                      <h4 className="font-display text-[13px] font-bold text-silver-100">{GAMES.find(g => g.id === held)?.name}</h4>
                      <button onClick={() => setHeld(null)} className="rounded-lg p-1.5 text-silver-500 hover:text-silver-100"><X size={15} /></button>
                    </div>
                    <p className="mt-1 font-mono text-[8px] uppercase tracking-[0.24em] text-silver-600">{GAMES.find(g => g.id === held)?.pkg}</p>

                    <div className="mt-4">
                      <span className="font-mono text-[9px] uppercase tracking-[0.24em] text-silver-500">FPS objetivo (estimado)</span>
                      <div className="mt-1.5 flex gap-1.5">
                        {FPS_TARGETS.map(t => (
                          <button key={t} onClick={() => setTargetFps(t)} className={`flex-1 rounded-lg border py-2 font-mono text-[11px] font-bold transition-all ${targetFps === t ? "border-mint/50 bg-mint text-[#05281a]" : "border-carbon-600 bg-carbon-800 text-silver-400"}`}>{t}</button>
                        ))}
                      </div>
                      <p className="mt-1.5 text-[9.5px] leading-snug text-silver-600">Sin garantía del valor exacto: depende del panel, el thermal y el juego.</p>
                    </div>

                    <div className="mt-4">
                      <span className="font-mono text-[9px] uppercase tracking-[0.24em] text-silver-500">Resolución al lanzar</span>
                      <div className="mt-1.5 grid grid-cols-4 gap-1.5">
                        {RESOLUTIONS.map((r, i) => (
                          <button key={r.label} onClick={() => setResIdx(i)} className={`rounded-lg border py-2 font-mono text-[9.5px] font-bold transition-all ${resIdx === i ? "border-mint/50 bg-mint text-[#05281a]" : "border-carbon-600 bg-carbon-800 text-silver-400"}`}>{r.label}</button>
                        ))}
                      </div>
                    </div>

                    <button
                      onClick={() => { setHeld(null); setLaunching(held); window.setTimeout(() => setLaunching(null), 2100); }}
                      className="mt-5 flex w-full items-center justify-center gap-2 rounded-xl bg-mint py-3.5 text-[12px] font-extrabold uppercase tracking-wider text-[#05281a] transition-all hover:-translate-y-0.5"
                    >
                      <Flame size={15} /> Aplicar EXTREMO y jugar
                    </button>
                    <p className="mt-2 text-center font-mono text-[7.5px] uppercase tracking-[0.3em] text-silver-600">PatoModzX · Team ModzX</p>
                  </motion.div>
                </>
              )}
            </AnimatePresence>
          </div>
        </div>
      </div>
    </section>
  );
}
