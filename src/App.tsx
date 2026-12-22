import { useEffect, useRef } from "react";
import { AnimatePresence, motion } from "framer-motion";
import {
  Brain, Check, Gamepad2, GitBranch, House, Loader2, Power, Puzzle, SlidersHorizontal, TerminalSquare,
} from "lucide-react";
import { StoreProvider, useStore, Tab } from "./lib/store";
import { StatusBar } from "./components/StatusBar";
import { HomeScreen } from "./components/screens/Home";
import { GameScreen, GameDetail } from "./components/screens/Game";
import { SystemScreen } from "./components/screens/System";
import { ModulesScreen } from "./components/screens/Modules";
import { FloatingPanel } from "./components/FloatingPanel";
import { GamePreview } from "./components/GamePreview";
import { TerminalPanel, TerminalSheet } from "./components/Terminal";
import { ShizukuModal } from "./components/ShizukuModal";
import { SearchOverlay } from "./components/SearchOverlay";
import { AiAssistant } from "./components/AiAssistant";
import { Splash } from "./components/Splash";
import { PlanetLogo } from "./components/ui";
import { cn } from "./utils/cn";

const NAV: { id: Tab; label: string; icon: typeof House }[] = [
  { id: "home", label: "Home", icon: House },
  { id: "game", label: "Game", icon: Gamepad2 },
  { id: "system", label: "System", icon: SlidersHorizontal },
  { id: "modules", label: "Modules", icon: Puzzle },
];

function ShizukuButton() {
  const { shizuku, setShizuku } = useStore();
  return (
    <motion.button
      whileTap={{ scale: 0.97 }}
      onClick={() => shizuku === "off" && setShizuku("connecting")}
      className={cn(
        "shimmer flex w-full items-center gap-3.5 rounded-full p-3 text-left transition",
        shizuku === "on"
          ? "bg-gradient-to-r from-emerald-600 to-teal-500 shadow-[0_10px_30px_-8px_rgba(16,185,129,0.5)]"
          : "void-pulse bg-gradient-to-r from-violet to-violet2"
      )}
    >
      <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full border-2 border-white/40 bg-white/10">
        {shizuku === "connecting" ? (
          <Loader2 size={22} className="animate-spin text-white" />
        ) : shizuku === "on" ? (
          <Check size={22} strokeWidth={3} className="text-white" />
        ) : (
          <Power size={22} className="text-white" />
        )}
      </span>
      <span className="min-w-0 flex-1">
        <span className="block font-display text-[16px] font-700 leading-tight text-white">
          {shizuku === "on" ? "Shizuku conectado" : shizuku === "connecting" ? "Conectando…" : "Conectar Shizuku"}
        </span>
        <span className="block truncate text-[11.5px] leading-tight text-white/75">
          {shizuku === "on"
            ? "Sesión activa · todo listo para optimizar"
            : "Conecta Shizuku para activar · TOCA PARA AUTORIZAR"}
        </span>
      </span>
      <span className="text-white/80">›</span>
    </motion.button>
  );
}

function BottomNav() {
  const { tab, setTab } = useStore();
  return (
    <div className="mt-2.5 grid grid-cols-4">
      {NAV.map((n) => {
        const on = tab === n.id;
        return (
          <button key={n.id} onClick={() => setTab(n.id)} className="flex flex-col items-center gap-1 py-1" aria-label={n.label}>
            <motion.span
              layout
              transition={{ type: "spring", stiffness: 500, damping: 32 }}
              className={cn(
                "flex h-9 w-14 items-center justify-center rounded-full transition-colors duration-300",
                on ? "bg-violet/25 shadow-[0_0_18px_rgba(124,58,237,0.35)]" : "bg-transparent"
              )}
            >
              <n.icon size={20} className={on ? "text-violet2" : "text-zinc-500"} strokeWidth={on ? 2.4 : 2} />
            </motion.span>
            <span className={cn("text-[11px] font-600", on ? "text-white" : "text-zinc-500")}>{n.label}</span>
          </button>
        );
      })}
    </div>
  );
}

function GameSession({ containerRef }: { containerRef: React.RefObject<HTMLDivElement | null> }) {
  const { game, scale, setInGame, setGame, log } = useStore();
  if (!game) return null;
  const exit = () => {
    log("cmd", "argentum session --end");
    log("info", "Sesión terminada · ajustes restaurados");
    setInGame(false);
    setGame(null);
  };
  return (
    <motion.div
      initial={{ opacity: 0, scale: 1.04 }}
      animate={{ opacity: 1, scale: 1 }}
      exit={{ opacity: 0, scale: 1.02 }}
      transition={{ duration: 0.4, ease: [0.22, 1, 0.36, 1] }}
      className="absolute inset-0 z-40 overflow-hidden bg-black"
    >
      <GamePreview scale={scale} seed={game.id.length * 3} />
      <div className="scanline pointer-events-none absolute inset-x-0 top-0 h-1/4 bg-gradient-to-b from-transparent via-white/[0.05] to-transparent" />
      <div className="absolute inset-x-0 top-0 flex items-start justify-between bg-gradient-to-b from-black/75 to-transparent px-4 pb-8 pt-11">
        <div>
          <div className="font-display text-[16px] font-700 text-white">{game.name}</div>
          <div className="mt-0.5 flex items-center gap-1.5 text-[11px] font-600 text-mint">
            <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-mint" /> ARGENTUM activo · optimización aplicada
          </div>
        </div>
        <button onClick={exit} className="rounded-full bg-white/10 px-4 py-2 text-[12px] font-700 text-white backdrop-blur transition active:scale-95">
          Salir
        </button>
      </div>
      <FloatingPanel containerRef={containerRef} />
    </motion.div>
  );
}

function Toast() {
  const { toast } = useStore();
  return (
    <AnimatePresence>
      {toast && (
        <motion.div
          initial={{ opacity: 0, y: 16, scale: 0.95 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: 8, scale: 0.97 }}
          transition={{ type: "spring", stiffness: 400, damping: 26 }}
          className="absolute bottom-[168px] left-1/2 z-[60] -translate-x-1/2 whitespace-nowrap rounded-full border border-violet/40 bg-card px-4 py-2 text-[12.5px] font-600 text-white shadow-xl"
        >
          {toast}
        </motion.div>
      )}
    </AnimatePresence>
  );
}

const AI_LIVE_EVENTS = [
  "IA: FPS estable, mantengo la configuración",
  "IA: detecté micro-caída, bajé resolución 5%",
  "IA: temperatura bajo control, sin cambios",
  "IA: 1% low mejoró +4 FPS con el ajuste actual",
  "IA: red estable, ping óptimo",
  "IA: aprendí de esta partida, guardaré el ajuste",
];

function Phone() {
  const { tab, game, inGame, bumpAi, setTerminalOpen, setAiOpen, shizuku, setShizuku, pushAiEvent } = useStore();
  const phoneRef = useRef<HTMLDivElement>(null);

  // Al entrar: si no hay conexión Shizuku/ADB, pedir emparejamiento (código 5555)
  useEffect(() => {
    const t = setTimeout(() => {
      if (shizuku === "off") setShizuku("connecting");
    }, 4300); // tras el splash
    return () => clearTimeout(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (!inGame) return;
    const id = setInterval(bumpAi, 9000);
    const id2 = setInterval(() => {
      pushAiEvent(AI_LIVE_EVENTS[Math.floor(Math.random() * AI_LIVE_EVENTS.length)]);
    }, 7000);
    return () => {
      clearInterval(id);
      clearInterval(id2);
    };
  }, [inGame, bumpAi, pushAiEvent]);

  return (
    <div ref={phoneRef} className="relative flex h-full flex-col overflow-hidden bg-void">
      <StatusBar />

      <div className="scroll-slim relative flex-1 overflow-y-auto">
        <AnimatePresence mode="wait">
          <motion.div
            key={tab}
            initial={{ opacity: 0, x: 34, scale: 0.985 }}
            animate={{ opacity: 1, x: 0, scale: 1 }}
            exit={{ opacity: 0, x: -34, scale: 0.985 }}
            transition={{ type: "spring", stiffness: 340, damping: 30 }}
          >
            {tab === "home" && <HomeScreen />}
            {tab === "game" && <GameScreen />}
            {tab === "system" && <SystemScreen />}
            {tab === "modules" && <ModulesScreen />}
          </motion.div>
        </AnimatePresence>
      </div>

      {/* Detalle del juego */}
      <AnimatePresence>{game && !inGame && <GameDetail />}</AnimatePresence>

      {/* Sesión de juego */}
      <AnimatePresence>{inGame && <GameSession containerRef={phoneRef} />}</AnimatePresence>

      {/* Botón flotante IA */}
      {!inGame && (
        <motion.button
          initial={{ scale: 0, rotate: -30 }}
          animate={{ scale: 1, rotate: 0 }}
          transition={{ type: "spring", stiffness: 320, damping: 18, delay: 0.5 }}
          whileTap={{ scale: 0.88 }}
          onClick={() => setAiOpen(true)}
          className="absolute bottom-[196px] right-4 z-30 flex h-13 w-13 items-center justify-center rounded-full bg-gradient-to-br from-violet to-violet2 p-3.5 shadow-[0_14px_36px_-8px_rgba(124,58,237,0.8)]"
          aria-label="Abrir IA ARGENTUM"
        >
          <Brain size={22} className="text-white" />
        </motion.button>
      )}

      {/* Barra inferior */}
      <div className="relative z-10 border-t border-line bg-void2/95 px-4 pb-3 pt-2.5 backdrop-blur">
        <ShizukuButton />
        <div className="mt-2 flex items-center justify-between px-1">
          <span className="text-[11.5px] font-500 text-zinc-500">
            {inGame ? "En partida · optimización activa" : shizuku === "on" ? "Listo · Shizuku activo" : "Listo · nada aplicado"}
          </span>
          <button
            onClick={() => setTerminalOpen(true)}
            className="flex items-center gap-1.5 rounded-full bg-white/5 px-2.5 py-1 text-[10.5px] font-600 text-zinc-400 transition hover:text-violet2"
          >
            <TerminalSquare size={12} /> ADB
          </button>
        </div>
        <BottomNav />
      </div>

      <TerminalSheet />
      <SearchOverlay />
      <ShizukuModal />
      <AiAssistant />
      <Toast />
    </div>
  );
}

function BrandPanel() {
  const { setShizuku } = useStore();
  return (
    <div className="hidden w-[330px] shrink-0 lg:block">
      <div className="flex items-center gap-3">
        <PlanetLogo size={58} />
        <div>
          <h1 className="font-display text-[30px] font-700 leading-none text-white">
            ARGEN<span className="text-violet2">TUM</span>
          </h1>
          <p className="mt-1 font-mono text-[11px] text-zinc-500">v1.0 · Juegos y rendimiento</p>
        </div>
      </div>

      <p className="mt-5 text-[14px] leading-relaxed text-zinc-400">
        Prototipo web interactivo de tu app. Todo funciona de verdad en esta demo: conecta Shizuku, elige un juego,
        baja la resolución para ganar FPS, ajusta la sensibilidad X/Y del dispositivo y mira los comandos ADB en la terminal.
      </p>

      <ul className="mt-5 space-y-2.5 text-[13px] text-zinc-300">
        {[
          "Burbuja ARGENTUM estilo Red Magic, con anillo de calor",
          "Especial Free Fire: ANGLE + rendimiento con un toque",
          "Macros flotantes estilo GG Mouse Pro",
          "Grabación y captura desde el panel gamer",
          "IA que sigue tu partida y ajusta sola",
          "FPS Unlocker hasta 1000 + expertos FF, COD y PUBG",
        ].map((t) => (
          <li key={t} className="flex items-start gap-2.5">
            <Check size={15} className="mt-0.5 shrink-0 text-mint" strokeWidth={3} />
            {t}
          </li>
        ))}
      </ul>

      <div className="mt-5 rounded-2xl border border-line bg-card px-4 py-3.5 text-[12px]">
        <div className="flex items-center justify-between">
          <span className="text-zinc-500">Equipo</span>
          <span className="font-display font-700 text-white">ModzX</span>
        </div>
        <div className="mt-1.5 flex items-center justify-between">
          <span className="text-zinc-500">Creador</span>
          <span className="font-600 text-white">PatoModzX</span>
        </div>
        <div className="mt-1.5 flex items-center justify-between">
          <span className="text-zinc-500">Admin</span>
          <span className="font-600 text-white">DacenaModzX</span>
        </div>
      </div>

      <button
        onClick={() => setShizuku("connecting")}
        className="shimmer void-pulse mt-6 flex w-full items-center justify-center gap-2 rounded-full bg-gradient-to-r from-violet to-violet2 py-3.5 font-display text-[14px] font-700 text-white"
      >
        <Power size={16} /> Conectar Shizuku
      </button>

      <div className="mt-6 flex flex-wrap gap-2">
        {[
          { icon: GitBranch, label: "GitHub Actions" },
          { icon: TerminalSquare, label: "AIDE+" },
          { icon: Gamepad2, label: "Windows" },
          { icon: SlidersHorizontal, label: "Android 8–15" },
        ].map((b) => (
          <span key={b.label} className="flex items-center gap-1.5 rounded-full border border-line bg-card px-3 py-1.5 text-[11px] font-600 text-zinc-400">
            <b.icon size={12} className="text-violet2" /> {b.label}
          </span>
        ))}
      </div>
    </div>
  );
}

export default function App() {
  return (
    <StoreProvider>
      <Splash />
      <div className="relative min-h-[100dvh] overflow-hidden bg-[#07070b]">
        {/* fondo */}
        <div className="dot-grid absolute inset-0 opacity-70" />
        <div className="absolute -left-44 top-1/4 h-[500px] w-[500px] rounded-full bg-violet/20 blur-[150px]" />
        <div className="absolute -right-44 bottom-0 h-[440px] w-[440px] rounded-full bg-cyan-500/10 blur-[150px]" />
        <div className="pointer-events-none absolute -right-24 top-10 hidden opacity-[0.07] xl:block">
          <PlanetLogo size={520} />
        </div>

        <div className="relative z-10 mx-auto flex min-h-[100dvh] max-w-[1440px] items-center justify-center gap-10 md:px-6 md:py-5">
          <BrandPanel />

          {/* Teléfono */}
          <div className="relative h-[100dvh] w-full shrink-0 md:h-[min(920px,94vh)] md:w-[402px] md:rounded-[48px] md:border md:border-line md:bg-black md:p-[10px] md:shadow-[0_40px_120px_-20px_rgba(124,58,237,0.35)]">
            <div className="h-full overflow-hidden md:rounded-[40px]">
              <Phone />
            </div>
            <div className="absolute left-1/2 top-[19px] hidden h-[24px] w-[112px] -translate-x-1/2 rounded-full bg-black md:block" />
          </div>

          {/* Terminal lateral (desktop) */}
          <div className="hidden h-[min(720px,82vh)] w-[380px] shrink-0 xl:block">
            <TerminalPanel />
          </div>
        </div>
      </div>
    </StoreProvider>
  );
}
