import { useMemo, useRef, useState } from "react";
import { motion } from "framer-motion";
import {
  ArrowLeft, Brain, Check, ChevronRight, Crosshair, Fingerprint, Gamepad2, Monitor, MousePointerClick, Play, Plus,
  Rocket, Search, Volume2, Zap,
} from "lucide-react";
import { useStore, targetFps } from "../../lib/store";
import { EXPERT_PRESETS, FEATURES, FF_SPECIAL, GAMES, MACROS } from "../../data/data";
import { Icon, Pill, Segmented, Slider, Toggle } from "../ui";
import { cn } from "../../utils/cn";
import { native } from "../../lib/bridge";

const CATS = [
  { id: "engine", name: "Games & engine", icon: Gamepad2, filter: (f: (typeof FEATURES)[0]) => f.section === "Motor de juego" },
  { id: "perf", name: "Performance", icon: Zap, filter: (f: (typeof FEATURES)[0]) => ["gpu-priority", "governor", "zram", "fps-unlock", "surface-tune", "thermal-guard", "io-bfq", "perf-mode", "fps-adaptive", "stutter", "game-check", "ram-clean", "net-buffer", "cool-fan", "fluidity", "renderer"].includes(f.id) },
  { id: "screen", name: "Screen & image", icon: Monitor, filter: (f: (typeof FEATURES)[0]) => ["force-hz", "anim-half", "auto-res", "light-system", "crosshair", "fast-storage", "clear-cache", "game-view", "fix-res", "on-screen-counter"].includes(f.id) },
  { id: "touch", name: "Touch & aim", icon: Fingerprint, filter: (f: (typeof FEATURES)[0]) => ["touch-360", "touch-calib", "smart-detect", "only-game", "app-support", "ia-arg", "quick-launch", "universal-sens", "adaptive-aim", "genre-profile"].includes(f.id) },
  { id: "sound", name: "Sound", icon: Volume2, filter: (f: (typeof FEATURES)[0]) => f.section === "Sonido" },
];

export function GameScreen() {
  const { setSearchOpen, setGame, installedPkgs, isNative, log, showToast } = useStore();
  const [cat, setCat] = useState("engine");
  const active = CATS.find((c) => c.id === cat)!;
  const feats = useMemo(() => FEATURES.filter(active.filter), [active]);
  const [showCatalog, setShowCatalog] = useState(false);
  // En la APK: solo juegos instalados. En web: tus juegos por defecto + catálogo.
  const visibleGames = useMemo(() => {
    if (isNative) {
      const installed = GAMES.filter((g) => installedPkgs.includes(g.pkg));
      const known = new Set(installed.map((g) => g.pkg));
      const otherInstalled = installedPkgs
        .filter((pkg) => !known.has(pkg))
        .map((pkg) => ({
          id: pkg,
          name: pkg.split(".").pop()?.replace(/[-_]/g, " ") || pkg,
          pkg,
          baseFps: 60,
          resGain: 1,
          grad: "from-zinc-600 via-zinc-700 to-zinc-900",
          icon: "gamepad",
          tag: "Aplicación instalada",
          nativeRes: [1080, 2400] as [number, number],
        }));
      return [...installed, ...otherInstalled];
    }
    if (showCatalog) return GAMES;
    return GAMES.filter((g) => g.id === "ff" || g.id === "ffmax");
  }, [isNative, installedPkgs, showCatalog]);

  return (
    <div className="px-4 pb-6">
      <div className="mt-2 flex items-start justify-between">
        <div>
          <h1 className="font-display text-[30px] font-700 leading-none text-white">
            ARGENTUM
          </h1>
          <p className="mt-1 text-[13px] font-600 text-violet2">Game</p>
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

      {/* Categorías */}
      <div className="mt-4 grid grid-cols-2 gap-2.5">
        {CATS.map((c, i) => {
          const on = cat === c.id;
          return (
            <motion.button
              key={c.id}
              initial={{ opacity: 0, y: 14 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: i * 0.05, type: "spring", stiffness: 320, damping: 24 }}
              whileTap={{ scale: 0.96 }}
              onClick={() => setCat(c.id)}
              className={cn(
                "flex items-center gap-2.5 rounded-[20px] border px-4 py-3.5 text-left transition",
                on
                  ? "shimmer border-violet bg-gradient-to-r from-violet to-violet2 text-white shadow-[0_10px_28px_-8px_rgba(124,58,237,0.6)]"
                  : "border-line bg-card text-zinc-400 hover:bg-card2"
              )}
            >
              <c.icon size={18} className={on ? "text-white" : "text-violet2"} />
              <span className="font-display text-[13.5px] font-600">{c.name}</span>
            </motion.button>
          );
        })}
      </div>

      {/* Mis juegos */}
      <h3 className="mb-3 mt-5 px-1 font-display text-[13px] font-600 uppercase tracking-[0.14em] text-zinc-400">Mis juegos</h3>
      <div className="rounded-[26px] border border-line bg-card p-4">
        <div className="flex items-start justify-between gap-3">
          <p className="text-[13.5px] font-600 leading-snug text-zinc-300">
            Toca para jugar · mantén para detalles
          </p>
            <button onClick={() => setShowCatalog(true)} className="flex shrink-0 items-center gap-1.5 rounded-full border-2 border-violet2/60 bg-violet/15 px-4 py-2 text-[13px] font-700 text-violet2 transition active:scale-95">
            <Plus size={15} /> Añadir
          </button>
        </div>
        {isNative && installedPkgs.length > 0 && (
          <p className="mt-2 flex items-center gap-1.5 text-[11px] text-mint">
            <Check size={12} /> {installedPkgs.length} juegos detectados en tu teléfono
          </p>
        )}
        {!isNative && (
          <button
            onClick={() => setShowCatalog(!showCatalog)}
            className="mt-2 flex items-center gap-1.5 text-[11.5px] font-600 text-violet2 transition hover:gap-2.5"
          >
            {showCatalog ? "Ver solo mis juegos" : "Ver catálogo completo"} <ChevronRight size={13} className={cn("transition-transform", showCatalog && "rotate-90")} />
          </button>
        )}
        {isNative && (
          <button
            onClick={() => {
              if (!native.isReady()) {
                showToast("Conecta Shizuku o ADB primero");
                log("warn", "No se puede restaurar la pantalla sin una conexión autorizada");
                return;
              }
              const out = native.restoreDisplay();
              log("cmd", "wm size reset; wm density reset");
              log("ok", out || "Resolución y DPI restaurados a los valores físicos del dispositivo");
              showToast("Resolución y DPI restaurados");
            }}
            className="mt-3 flex w-full items-center justify-center gap-2 rounded-2xl border border-amber/40 bg-amber/10 px-3 py-3 text-[12px] font-700 text-amber transition active:scale-[0.99]"
          >
            <Monitor size={15} /> Restaurar resolución y DPI
          </button>
        )}
        <div className="mt-4 grid grid-cols-3 gap-3">
          {visibleGames.map((g, i) => (
            <motion.button
              key={g.id}
              initial={{ opacity: 0, scale: 0.85 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ delay: 0.15 + i * 0.04, type: "spring", stiffness: 320, damping: 22 }}
              whileTap={{ scale: 0.93 }}
              onClick={() => setGame(g)}
              className="group rounded-[20px] border border-line bg-void2 p-2.5 text-center transition hover:border-violet/50"
            >
              <div className={cn("relative mx-auto flex h-16 w-16 items-center justify-center rounded-[18px] bg-gradient-to-br shadow-lg", g.grad)}>
                <Icon name={g.icon} className="h-8 w-8 text-white drop-shadow" />
                <span className="absolute -bottom-1.5 -right-1.5 flex h-6 w-6 items-center justify-center rounded-full bg-card3 shadow">
                  <Play size={11} className="ml-0.5 fill-white text-white" />
                </span>
              </div>
              <div className="mt-2.5 truncate text-[12px] font-600 text-white">{g.name}</div>
              <div className="mt-0.5 flex items-center justify-center gap-1 text-[10px] text-zinc-500">
                <Crosshair size={10} className="text-rose" />
                {g.baseFps} FPS base
              </div>
            </motion.button>
          ))}
        </div>
      </div>

      {/* Funciones de la categoría */}
      <h3 className="mb-3 mt-5 px-1 font-display text-[13px] font-600 uppercase tracking-[0.14em] text-zinc-400">{active.name}</h3>
      <div className="overflow-hidden rounded-[26px] border border-line bg-card">
        {feats.map((f, i) => (
          <FeatureRow key={f.id} f={f} last={i === feats.length - 1} />
        ))}
      </div>
    </div>
  );
}

function FeatureRow({ f, last }: { f: (typeof FEATURES)[0]; last: boolean }) {
  const { toggles, toggle, log } = useStore();
  const on = !!toggles[f.id];
  return (
    <div className={cn("flex items-start gap-3.5 px-4 py-4", !last && "border-b border-line")}>
      <div className={cn("flex h-11 w-11 shrink-0 items-center justify-center rounded-full", on ? "bg-violet/20" : "bg-white/5")}>
        <Icon name={f.icon} className={cn("h-5 w-5", on ? "text-violet2" : "text-zinc-600")} />
      </div>
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <span className="font-display text-[14.5px] font-600 text-white">{f.title}</span>
          {f.isNew && <span className="rounded-full bg-pink/15 px-2 py-0.5 text-[9px] font-800 tracking-wider text-pink">NUEVO</span>}
        </div>
        <div className="mt-1.5">
          <Pill on={on}>{on ? "Activo" : "Apagado"}</Pill>
        </div>
        <p className="mt-1.5 text-[12.5px] leading-snug text-zinc-500">{f.desc}</p>
        <button
          onClick={() => log("cmd", f.cmd)}
          className="mt-1.5 flex items-center gap-0.5 text-[12px] font-600 text-violet2 transition hover:gap-1.5"
        >
          Ver comando <ChevronRight size={13} />
        </button>
      </div>
      <Toggle on={on} onClick={() => toggle(f.id)} />
    </div>
  );
}

/* ================= Sheet del juego ================= */

function SheetSection({ icon, title, children }: { icon: React.ReactNode; title: string; children: React.ReactNode }) {
  return (
    <div className="mt-5">
      <h3 className="mb-2.5 flex items-center gap-2 px-1 font-display text-[13px] font-600 uppercase tracking-[0.14em] text-violet2">
        {icon} {title}
      </h3>
      {children}
    </div>
  );
}

function ChipRow({ options, value, onChange }: { options: { id: string; label: string }[]; value: string; onChange: (v: string) => void }) {
  return (
    <div className="flex flex-wrap gap-2">
      {options.map((o) => (
        <button
          key={o.id}
          onClick={() => onChange(o.id)}
          className={cn(
            "rounded-full border px-4 py-2.5 text-[12.5px] font-600 transition active:scale-95",
            value === o.id ? "border-violet2 bg-violet/20 text-violet2" : "border-line bg-void2 text-zinc-500"
          )}
        >
          {o.label}
        </button>
      ))}
    </div>
  );
}

export function GameDetail() {
  const { game, setGame, scale, setScale, fpsTarget, setFpsTarget, sensX, sensY, setSens, profile, applyGame, log, showToast, toggles, shizuku, macrosOn, toggleMacro } = useStore();
  const [dpi, setDpi] = useState(480);
  const [aimDpi, setAimDpi] = useState("off");
  const [renderer, setRenderer] = useState("predet");
  const [gameMode, setGameMode] = useState("auto");
  const [fluid, setFluid] = useState("off");
  const [copilot, setCopilot] = useState("off");
  const [fixRes, setFixRes] = useState(true);
  const [pad, setPad] = useState({ x: 50, y: 50 });
  const padRef = useRef<HTMLDivElement>(null);
  const last = useRef<{ x: number; y: number } | null>(null);

  if (!game) return null;
  const [nw, nh] = game.nativeRes;
  const w = Math.round(nw * scale);
  const h = Math.round(nh * scale);
  const est = Math.min(targetFps(game, scale, profile), fpsTarget);
  const gain = Math.round(((est - game.baseFps) / game.baseFps) * 100);
  const presets = EXPERT_PRESETS[game.id];

  const onPadMove = (e: React.PointerEvent) => {
    const rect = padRef.current?.getBoundingClientRect();
    if (!rect) return;
    const px = ((e.clientX - rect.left) / rect.width) * 100;
    const py = ((e.clientY - rect.top) / rect.height) * 100;
    if (last.current) {
      const dx = px - last.current.x;
      const dy = py - last.current.y;
      setPad((p) => ({
        x: Math.min(96, Math.max(4, p.x + dx * sensX)),
        y: Math.min(92, Math.max(8, p.y + dy * sensY)),
      }));
    }
    last.current = { x: px, y: py };
  };

  return (
    <motion.div
      initial={{ y: "100%" }}
      animate={{ y: 0 }}
      exit={{ y: "100%" }}
      transition={{ type: "spring", stiffness: 300, damping: 34 }}
      className="scroll-slim absolute inset-0 z-20 overflow-y-auto bg-void"
    >
      {/* header */}
      <div className="sticky top-0 z-10 flex items-center gap-3 border-b border-line bg-void/90 px-4 py-3 backdrop-blur">
        <button onClick={() => setGame(null)} className="flex h-9 w-9 items-center justify-center rounded-full bg-card transition active:scale-90" aria-label="Volver">
          <ArrowLeft size={17} className="text-zinc-300" />
        </button>
        <div className={cn("flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br", game.grad)}>
          <Icon name={game.icon} className="h-5 w-5 text-white" />
        </div>
        <div className="min-w-0 flex-1">
          <div className="truncate font-display text-[16px] font-700 text-white">{game.name}</div>
          <div className="truncate font-mono text-[10px] text-zinc-500">{game.pkg}</div>
        </div>
        <span className="rounded-full bg-mint/15 px-2.5 py-1 text-[10px] font-700 text-mint">+{gain}% FPS</span>
      </div>

      <div className="px-4 pb-8">
        {/* stats */}
        <div className="mt-4 grid grid-cols-3 divide-x divide-line rounded-[24px] border border-line bg-card py-4 text-center">
          {[
            { v: "—", l: "Tiempo total" },
            { v: "0", l: "Partidas" },
            { v: "—", l: "Última" },
          ].map((s) => (
            <div key={s.l}>
              <div className="font-display text-[20px] font-700 text-violet2">{s.v}</div>
              <div className="mt-0.5 text-[11px] text-zinc-500">{s.l}</div>
            </div>
          ))}
        </div>

        {/* Lo que ARGENTUM hará */}
        <SheetSection icon={<Check size={14} />} title="Lo que ARGENTUM hará">
          <div className="rounded-[24px] border border-line bg-card px-4 py-1">
            {[
              { l: "Resolución", v: `${Math.round(scale * 100)}%` },
              { l: "FPS objetivo", v: String(fpsTarget) },
              { l: "Anti-Tirones", v: toggles["stutter"] ? "Activo" : "pendiente, con el juego cerrado" },
            ].map((r, i, arr) => (
              <div key={r.l} className={cn("flex items-center justify-between py-3.5", i < arr.length - 1 && "border-b border-line")}>
                <span className="text-[13.5px] text-zinc-400">{r.l}</span>
                <span className="font-display text-[15px] font-700 text-white">{r.v}</span>
              </div>
            ))}
          </div>
        </SheetSection>

        {/* Resolución y escala */}
        <SheetSection icon={<Monitor size={14} />} title="Resolución y escala">
            <div className="overflow-hidden rounded-[24px] border border-line bg-card">
            <div className="border-b border-line bg-gradient-to-br from-violet/20 via-card to-card2 px-4 py-5">
              <div className="flex items-center justify-between">
                <div>
                  <div className="font-display text-[16px] font-700 text-white">Configuración del juego</div>
                  <div className="mt-1 font-mono text-[11px] text-zinc-500">{game.pkg}</div>
                </div>
                <div className="rounded-2xl bg-mint/10 px-3 py-2 text-right">
                  <div className="font-display text-[18px] font-700 text-mint">{w}×{h}</div>
                  <div className="text-[10px] text-zinc-500">objetivo {est} FPS</div>
                </div>
              </div>
            </div>
            <div className="p-4">
              <p className="text-[12px] leading-snug text-zinc-500">
                Cuántos píxeles dibuja este juego. ARGENTUM elige el mejor método de este teléfono y comprueba que funcionó de verdad.
              </p>
              <div className="mt-3 rounded-2xl bg-void2 px-3.5 py-3">
                <div className="flex items-center justify-between">
                  <span className="text-[12px] text-zinc-500">Método</span>
                  <span className="rounded-full bg-amber/15 px-2.5 py-1 text-[10px] font-700 text-amber">Pendiente</span>
                </div>
                <div className="mt-1 font-display text-[15px] font-700 text-white">Servicio de juegos de Android</div>
                <div className="font-mono text-[10px] text-zinc-500">cmd game --downscale · elegido automáticamente</div>
              </div>
              <div className="mt-3.5 flex items-center justify-between text-[12px]">
                <span className="font-600 text-zinc-400">Escala de render</span>
                <span className="tnum font-display text-[15px] font-700 text-violet2">{Math.round(scale * 100)}%</span>
              </div>
              <Slider value={scale} min={0.5} max={1} step={0.01} onChange={setScale} />
              <div className="mt-1">
                <ChipRow
                  value={String(Math.round(scale * 100))}
                  onChange={(v) => setScale(parseInt(v) / 100)}
                  options={[
                    { id: "100", label: "Nativa" },
                    { id: "90", label: "90%" },
                    { id: "80", label: "80%" },
                    { id: "70", label: "70%" },
                    { id: "60", label: "60%" },
                    { id: "50", label: "50%" },
                  ]}
                />
              </div>
              <div className="mt-3.5 flex items-center justify-between rounded-2xl bg-void2 px-3.5 py-3">
                <div>
                  <div className="text-[13px] font-600 text-white">Fijar resolución</div>
                  <div className="text-[11px] text-zinc-500">Aplica exactamente tu valor cada vez</div>
                </div>
                <Toggle
                  on={fixRes}
                  onClick={() => {
                    setFixRes(!fixRes);
                    log("cmd", `argentum res --fix ${!fixRes ? "on" : "off"}`);
                  }}
                />
              </div>
            </div>
          </div>
        </SheetSection>

        {/* Renderizador */}
        <SheetSection icon={<Icon name="gpu" className="h-3.5 w-3.5" />} title="Renderizador del juego">
          <div className="rounded-[24px] border border-line bg-card p-4">
            <p className="text-[12px] leading-snug text-zinc-500">Qué driver gráfico carga Android para este juego, definido antes de abrirlo.</p>
            <div className="mt-3">
              <ChipRow
                value={renderer}
                onChange={(v) => {
                  setRenderer(v);
                  log("cmd", `argentum gpu --renderer ${v}`);
                }}
                options={[
                  { id: "predet", label: "Predet." },
                  { id: "angle", label: "ANGLE (OpenGL/Vulkan)" },
                  { id: "driver", label: "Driver actualizado" },
                ]}
              />
            </div>
            <div className="mt-3 space-y-1.5 font-mono text-[10.5px] leading-relaxed text-zinc-500">
              <p>ANGLE: {renderer === "angle" ? "activo en este juego" : "no verificado: toca Verificar con Shizuku conectado"}</p>
              <p>GPU: detectada en vivo · Vulkan: disponible</p>
            </div>
          </div>
        </SheetSection>

        {/* Modo de juego + FPS */}
        <SheetSection icon={<Rocket size={14} />} title="Modo de juego">
          <div className="grid grid-cols-2 gap-2">
            {[
              { id: "auto", label: "Auto" },
              { id: "rendimiento", label: "Rendimiento" },
              { id: "estandar", label: "Estándar" },
              { id: "bateria", label: "Batería" },
            ].map((m) => (
              <button
                key={m.id}
                onClick={() => setGameMode(m.id)}
                className={cn(
                  "rounded-2xl border py-3 text-[13px] font-600 transition active:scale-95",
                  gameMode === m.id ? "border-violet2 bg-violet/20 text-violet2" : "border-line bg-card text-zinc-500"
                )}
              >
                {m.label}
              </button>
            ))}
          </div>
        </SheetSection>

        <SheetSection icon={<Zap size={14} />} title="FPS de este juego">
          <div className="grid grid-cols-4 gap-2">
            {[30, 45, 60, 90, 120, 240, 1000].map((f) => (
              <button
                key={f}
                onClick={() => {
                  setFpsTarget(f);
                  log("cmd", `argentum fps --target ${f} --unlock`);
                }}
                className={cn(
                  "tnum rounded-2xl border py-3 font-display text-[14px] font-700 transition active:scale-95",
                  fpsTarget === f ? "border-violet bg-violet/20 text-violet2" : "border-line bg-card text-zinc-500",
                  f === 1000 && "col-span-2 border-pink/40 text-pink"
                )}
              >
                {f === 1000 ? "1000 · UNLOCK" : f}
              </button>
            ))}
          </div>
          <p className="mt-2 text-[11px] text-zinc-600">FPS Unlocker quita el límite del juego. El juego nunca dará más FPS de los que su motor renderiza.</p>
        </SheetSection>

        {/* Sensibilidad del dispositivo */}
        <SheetSection icon={<Fingerprint size={14} />} title="Sensibilidad del dispositivo">
          <div className="rounded-[24px] border border-line bg-card p-4">
            <p className="text-[11.5px] leading-snug text-zinc-500">
              Modifica el toque del teléfono, no el del juego. Vale para TODOS los juegos (Sensibilidad Universal). X = horizontal, Y = vertical.
            </p>
            {[
              { label: "Eje X", val: sensX, set: (v: number) => setSens(v, sensY) },
              { label: "Eje Y", val: sensY, set: (v: number) => setSens(sensX, v) },
            ].map((row) => (
              <div key={row.label} className="mt-3.5">
                <div className="flex items-center justify-between">
                  <span className="text-[12.5px] font-600 text-zinc-300">{row.label}</span>
                  <input
                    type="number"
                    step={0.01}
                    min={0.5}
                    max={5}
                    value={row.val.toFixed(2)}
                    onChange={(e) => {
                      const v = parseFloat(e.target.value);
                      if (!isNaN(v)) row.set(Math.min(5, Math.max(0.5, v)));
                    }}
                    className="tnum w-20 rounded-lg border border-line bg-void2 px-2 py-1 text-right font-mono text-[13px] font-700 text-violet2 outline-none focus:border-violet"
                  />
                </div>
                <Slider value={row.val} min={0.5} max={5} step={0.01} onChange={row.set} />
              </div>
            ))}
            <div
              ref={padRef}
              onPointerDown={(e) => {
                (e.target as HTMLElement).setPointerCapture(e.pointerId);
                last.current = null;
                onPadMove(e);
              }}
              onPointerMove={(e) => last.current && onPadMove(e)}
              onPointerUp={() => (last.current = null)}
              className="dot-grid-faint relative mt-4 h-32 touch-none overflow-hidden rounded-2xl border border-line bg-void2"
            >
              <span className="absolute left-2.5 top-2 font-mono text-[9.5px] text-zinc-600">PRUEBA DE TOQUE · arrastra el dedo</span>
              <span
                className="absolute h-4 w-4 -translate-x-1/2 -translate-y-1/2 rounded-full bg-violet2 shadow-[0_0_16px_rgba(168,85,247,0.8)]"
                style={{ left: `${pad.x}%`, top: `${pad.y}%` }}
              />
              <span className="absolute bottom-2 right-2.5 font-mono text-[9.5px] text-zinc-600">
                ×{sensX.toFixed(2)} · ×{sensY.toFixed(2)}
              </span>
            </div>
          </div>
        </SheetSection>

        {/* Experto */}
        {presets && (
          <SheetSection icon={<Crosshair size={14} />} title={`Experto ${game.name}`}>
            <div className="rounded-[24px] border border-line bg-card p-4">
              <div className="grid grid-cols-3 gap-2">
                {presets.map((p) => (
                  <button
                    key={p.name}
                    onClick={() => {
                      setSens(p.dev * 3.14, p.dev * 2.2);
                      log("cmd", `argentum expert --preset "${p.name}" --sens ${p.value}`);
                    }}
                    className="rounded-xl border border-line bg-void2 px-2 py-2.5 text-center transition hover:border-violet/50 active:scale-95"
                  >
                    <div className="text-[11.5px] font-600 text-white">{p.name}</div>
                    <div className="tnum font-mono text-[10px] text-violet2">{p.value}</div>
                  </button>
                ))}
              </div>
              <div className="mt-4 flex items-center justify-between">
                <span className="text-[12.5px] font-600 text-zinc-300">DPI del dispositivo</span>
                <span className="tnum font-display text-[15px] font-700 text-violet2">{dpi}</span>
              </div>
              <Slider value={dpi} min={200} max={800} step={1} onChange={setDpi} />
              <button
                onClick={() => log("cmd", `argentum expert --dpi ${dpi} --apply`)}
                className="mt-2 w-full rounded-xl bg-white/5 py-2 text-[12px] font-600 text-zinc-300 transition hover:bg-white/10 active:scale-[0.98]"
              >
                Aplicar DPI {dpi}
              </button>
            </div>
          </SheetSection>
        )}

        {/* Mira Adaptativa */}
        <SheetSection icon={<Crosshair size={14} />} title="Mira Adaptativa">
          <div className="rounded-[24px] border border-line bg-card p-4">
            <p className="text-[12px] leading-snug text-zinc-500">
              DPI pequeño solo mientras este juego está en pantalla: 100, 200 o 300. Todo se achica, ves más y el mismo deslizamiento apunta con más precisión. Vuelve al salir.
            </p>
            <div className="mt-3">
              <Segmented
                value={aimDpi}
                onChange={(v) => {
                  setAimDpi(v);
                  log("cmd", `argentum aim --dpi ${v === "off" ? "off" : v}`);
                }}
                options={[
                  { id: "off", label: "Apagada" },
                  { id: "100", label: "100 pequeño" },
                  { id: "200", label: "200 pequeño" },
                  { id: "300", label: "300 pequeño" },
                ]}
              />
            </div>
            <div className="mt-3 flex items-center justify-between rounded-2xl bg-void2 px-4 py-3">
              <button onClick={() => log("cmd", "argentum aim --fine -10")} className="font-display text-[16px] font-700 text-violet2 active:scale-90">−10</button>
              <span className="text-[13px] font-600 text-zinc-300">Ajuste fino</span>
              <button onClick={() => log("cmd", "argentum aim --fine +10")} className="font-display text-[16px] font-700 text-violet2 active:scale-90">+10</button>
            </div>
            <p className="mt-2.5 text-[11px] text-zinc-600">Pasos de 10 DPI entre 100 y 400. Menor = interfaz más pequeña y mira más fina.</p>
          </div>
        </SheetSection>

        {/* Perfil por género */}
        <SheetSection icon={<Gamepad2 size={14} />} title="Perfil por género">
          <div className="rounded-[24px] border border-line bg-card p-4">
            <div className="flex items-center justify-between py-1">
              <span className="text-[13px] text-zinc-400">Género</span>
              <span className="flex items-center gap-2 font-display text-[14px] font-700 text-white">
                <Crosshair size={15} className="text-rose" /> {game.tag} · Auto
              </span>
            </div>
            <div className="flex items-center justify-between border-t border-line py-3">
              <span className="text-[13px] text-zinc-400">Paquete</span>
              <span className="font-display text-[14px] font-700 text-white">20 de 20 activos</span>
            </div>
            <div className="grid grid-cols-2 gap-2">
              <button onClick={() => log("cmd", "argentum genre --change")} className="rounded-2xl border border-violet/40 bg-violet/10 py-3 text-[12.5px] font-600 text-violet2 transition active:scale-95">Cambiar género</button>
              <button onClick={() => log("cmd", "argentum genre --edit-pack")} className="rounded-2xl border border-violet/40 bg-violet/10 py-3 text-[12.5px] font-600 text-violet2 transition active:scale-95">Editar paquete</button>
            </div>
          </div>
        </SheetSection>

        {/* Fluidez */}
        <SheetSection icon={<Zap size={14} />} title="Fluidez">
          <div className="rounded-[24px] border border-line bg-card p-4">
            <div className="flex items-center justify-between">
              <span className="text-[13px] font-600 text-zinc-300">{fluid === "off" ? "Apagada en este juego" : "Activa en este juego"}</span>
            </div>
            <div className="mt-3">
              <Segmented
                value={fluid}
                onChange={(v) => {
                  setFluid(v);
                  log("cmd", `argentum fluid --mode ${v}`);
                }}
                options={[
                  { id: "off", label: "Apagado" },
                  { id: "equilibrado", label: "Equilibrado" },
                  { id: "fluido", label: "Fluido" },
                  { id: "maximo", label: "Máximo" },
                ]}
              />
            </div>
            <p className="mt-3 text-[12px] leading-snug text-zinc-500">
              {fluid === "off"
                ? "No cambia nada: no se toca ningún ajuste y la partida no se mide."
                : "Quita lo que estorba (cambios de tasa, animaciones, apps en segundo plano) y mide cada partida (nota, 1% low, tirones)."}
            </p>
            <p className="mt-1.5 text-[11px] text-zinc-600">Ninguna partida medida aún.</p>
          </div>
        </SheetSection>

        {/* Plugins de la partida */}
        <SheetSection icon={<Icon name="grid" className="h-3.5 w-3.5" />} title="Plugins de la partida">
          <div className="rounded-[24px] border border-line bg-card p-4">
            <p className="text-[12px] leading-snug text-zinc-500">
              Elige plugins de ARGENTUM para este juego: los apagados se activan al empezar la partida y se apagan al terminar.
            </p>
            <p className="mt-2 text-[12px] text-zinc-600">Ningún plugin elegido</p>
            <button
              onClick={() => log("cmd", "argentum plugins --choose")}
              className="shimmer mt-3 w-full rounded-full bg-gradient-to-r from-violet to-violet2 py-3.5 font-display text-[14px] font-700 text-white"
            >
              Elegir plugins
            </button>
          </div>
        </SheetSection>

        {/* IA ARGENTUM */}
        <SheetSection icon={<Brain size={14} />} title="IA ARGENTUM en este juego">
          <div className="rounded-[24px] border border-line bg-card p-4">
            <p className="text-[12px] leading-snug text-zinc-500">Copiloto IA: prueba un cambio seguro a la vez en las partidas, mide 1% low, estabilidad, tirones y calentamiento, y lo deshace si los FPS caen más de 8%.</p>
            <div className="mt-3 space-y-2">
              {[
                { id: "off", label: "Apagado" },
                { id: "aprender", label: "Aprender" },
                { id: "mejor", label: "Usar lo mejor" },
              ].map((o) => (
                <button
                  key={o.id}
                  onClick={() => {
                    setCopilot(o.id);
                    log("cmd", `argentum ai --copilot ${o.id}`);
                  }}
                  className={cn(
                    "w-full rounded-full py-3.5 font-display text-[14px] font-700 transition active:scale-[0.98]",
                    copilot === o.id ? "bg-gradient-to-r from-violet to-violet2 text-white" : "bg-violet/15 text-violet2"
                  )}
                >
                  {o.label}
                </button>
              ))}
            </div>
            <p className="mt-3 text-[12px] text-zinc-500">
              {copilot === "off" ? "Aún no aprendió nada en este juego. Elige Aprender y juega algunas partidas." : "Copiloto activo: midiendo cada partida."}
            </p>
            <button
              onClick={() => {
                log("cmd", "argentum repair --check hz dnd anim standby");
                log("ok", "Autorreparación: Hz, No molestar, animaciones y standby verificados");
                showToast("Autorreparación completada");
              }}
              className="mt-3 w-full rounded-full bg-violet/15 py-3.5 font-display text-[14px] font-700 text-violet2 transition active:scale-[0.98]"
            >
              Corregir
            </button>
            <p className="mt-2 text-[11px] text-zinc-600">Ejecuta las verificaciones que ARGENTUM conoce. Nada más.</p>
          </div>
        </SheetSection>

        {/* Especial Free Fire: ANGLE */}
        {FF_SPECIAL[game.pkg] && (
          <SheetSection icon={<Icon name="gpu" className="h-3.5 w-3.5" />} title="Especial Free Fire · ANGLE">
            <div className="rounded-[24px] border border-line bg-card p-4">
              <p className="text-[12px] leading-snug text-zinc-500">
                Fuerza el driver ANGLE (OpenGL sobre Vulkan) y el modo rendimiento de Android para este juego, con un toque. Al desactivar, vuelve todo a estándar.
              </p>
              <div className="mt-3 space-y-2">
                <button
                  onClick={() => {
                    FF_SPECIAL[game.pkg].on.forEach((c) => log("cmd", c));
                    log("ok", `ANGLE + rendimiento activados para ${game.name}`);
                    showToast("ANGLE activado");
                  }}
                  className="shimmer w-full rounded-full bg-gradient-to-r from-violet to-violet2 py-3.5 font-display text-[13.5px] font-700 text-white transition active:scale-[0.98]"
                >
                  Activar ANGLE + Rendimiento
                </button>
                <button
                  onClick={() => {
                    FF_SPECIAL[game.pkg].off.forEach((c) => log("cmd", c));
                    log("info", `ANGLE desactivado · ${game.name} en estándar`);
                    showToast("ANGLE desactivado");
                  }}
                  className="w-full rounded-full bg-white/5 py-3.5 font-display text-[13.5px] font-700 text-zinc-300 transition hover:bg-white/10 active:scale-[0.98]"
                >
                  Desactivar (volver a estándar)
                </button>
              </div>
              <div className="mt-3 rounded-2xl bg-void2 px-3.5 py-3 font-mono text-[9.5px] leading-relaxed text-zinc-500">
                <p>settings put global angle_gl_driver_selection_pkgs {game.pkg}</p>
                <p>settings put global angle_gl_driver_selection_values angle</p>
                <p>cmd game set --mode performance --package {game.pkg}</p>
              </div>
            </div>
          </SheetSection>
        )}

        {/* Camino gráfico */}
        <SheetSection icon={<Icon name="gpu" className="h-3.5 w-3.5" />} title="Camino gráfico">
          <div className="rounded-[24px] border border-line bg-card p-4">
            <div className="flex items-center justify-between">
              <span className="text-[12.5px] text-zinc-400">Chip {shizuku === "on" ? "leído" : "aún no leído (necesita Shizuku)"}</span>
              <span className={cn("rounded-full px-2.5 py-1 text-[10px] font-700", shizuku === "on" ? "bg-mint/15 text-mint" : "bg-amber/15 text-amber")}>
                {shizuku === "on" ? "Leído" : "Pendiente"}
              </span>
            </div>
            <div className="mt-3">
              <ChipRow
                value={renderer}
                onChange={(v) => {
                  setRenderer(v);
                  log("cmd", `argentum gpu --path ${v}`);
                }}
                options={[
                  { id: "auto", label: "Auto" },
                  { id: "original", label: "Original" },
                  { id: "driver", label: "Driver" },
                  { id: "prueba", label: "Prueba" },
                  { id: "angle", label: "ANGLE" },
                  { id: "modo", label: "Modo Juego" },
                ]}
              />
            </div>
            <button
              onClick={() => log("cmd", "argentum gpu --per-game --list")}
              className="mt-3 w-full rounded-full bg-violet/15 py-3 font-display text-[13px] font-700 text-violet2 transition active:scale-[0.98]"
            >
              Ver gráficos de cada juego
            </button>
          </div>
        </SheetSection>

        {/* Macros */}
        <SheetSection icon={<MousePointerClick size={14} />} title="Macros en pantalla">
          <div className="rounded-[24px] border border-line bg-card p-4">
            <p className="text-[12px] leading-snug text-zinc-500">
              Botones flotantes estilo GG Mouse Pro: toque repetido, deslizamiento, emotes y repetir acción. Se activan con un toque, sin códigos.
            </p>
            <div className="mt-3 space-y-2">
              {MACROS.map((m) => {
                const on = !!macrosOn[m.id];
                return (
                  <div key={m.id} className="flex items-center gap-3 rounded-2xl bg-void2 px-3.5 py-3">
                    <div className={cn("flex h-9 w-9 shrink-0 items-center justify-center rounded-xl", on ? "bg-violet/25" : "bg-white/5")}>
                      <MousePointerClick size={16} className={on ? "text-violet2" : "text-zinc-600"} />
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="text-[13px] font-600 text-white">{m.name}</div>
                      <div className="truncate text-[11px] text-zinc-500">{m.desc}</div>
                    </div>
                    <Toggle on={on} onClick={() => toggleMacro(m.id)} />
                  </div>
                );
              })}
            </div>
          </div>
        </SheetSection>

        {/* Acciones rápidas */}
        <div className="mt-5 grid grid-cols-3 gap-2.5">
          {[
            { icon: Zap, label: "Optimizar ya", fn: () => applyGame() },
            { icon: Brain, label: "Reiniciar aprendizaje", fn: () => { log("cmd", "argentum ai --reset-learning"); showToast("Aprendizaje reiniciado"); } },
            { icon: Crosshair, label: "Quitar", fn: () => { log("cmd", `argentum remove ${game.pkg}`); setGame(null); } },
          ].map((a) => (
            <button
              key={a.label}
              onClick={a.fn}
              className="flex flex-col items-center gap-2 rounded-[22px] border border-line bg-card py-4 text-[12px] font-600 text-zinc-300 transition hover:bg-card2 active:scale-95"
            >
              <a.icon size={18} className="text-violet2" />
              {a.label}
            </button>
          ))}
        </div>

        {/* Cancelar / Jugar */}
        <div className="mt-5 grid grid-cols-2 gap-3">
          <button onClick={() => setGame(null)} className="rounded-full bg-card py-4 font-display text-[15px] font-700 text-white transition hover:bg-card2 active:scale-[0.98]">
            Cancelar
          </button>
          <motion.button
            whileTap={{ scale: 0.97 }}
            onClick={applyGame}
            className="shimmer void-pulse flex items-center justify-center gap-2 rounded-full bg-gradient-to-r from-violet to-violet2 py-4 font-display text-[15px] font-700 text-white"
          >
            <Play size={16} className="fill-white" /> Jugar
          </motion.button>
        </div>
        <p className="mt-2.5 text-center text-[11px] text-zinc-600">
          Reinicia el juego para aplicar los cambios
        </p>
      </div>
    </motion.div>
  );
}
