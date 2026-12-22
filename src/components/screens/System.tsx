import { useState } from "react";
import { motion } from "framer-motion";
import { Brain, ChevronRight, Gamepad2, Gauge, Search, Shield, SlidersHorizontal } from "lucide-react";
import { useStore } from "../../lib/store";
import { FEATURES, SECTIONS } from "../../data/data";
import { Icon, Pill, SectionTitle, Segmented, Toggle } from "../ui";
import { cn } from "../../utils/cn";

export function SystemScreen() {
  const { setSearchOpen, aiStats, shizuku, setShizuku, log, showToast, bubbleSize, setBubbleSize, heatRing, setHeatRing, lockPos, setLockPos, hideEdge, setHideEdge, toggles, toggle } = useStore();
  const [gameViewMode, setGameViewMode] = useState("auto");

  return (
    <div className="px-4 pb-6">
      <div className="mt-2 flex items-start justify-between">
        <div>
          <h1 className="font-display text-[30px] font-700 leading-none text-white">
            ARGENTUM
          </h1>
          <p className="mt-1 text-[13px] font-600 text-violet2">System</p>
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

      {/* Shizuku Center */}
      <motion.div initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.35 }} className="mt-4 rounded-[26px] border border-line bg-card p-4">
        <div className="flex items-start gap-3.5">
          <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-full bg-violet/20">
            <Shield size={24} className="text-violet2" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="font-display text-[17px] font-700 text-white">Shizuku Center</div>
            <div className="mt-1">
              <span className={cn("rounded-full px-2.5 py-1 text-[11px] font-600", shizuku === "on" ? "bg-mint/15 text-mint" : "bg-white/5 text-zinc-500")}>
                {shizuku === "on" ? "Conectado" : "Apagado"}
              </span>
            </div>
            <p className="mt-1.5 text-[12.5px] leading-snug text-zinc-500">Conexión, protección, Editor de Ajustes y plugins</p>
            <button
              onClick={() => {
                if (shizuku === "on") {
                  log("cmd", "argentum center --open");
                  showToast("Shizuku Center abierto");
                } else {
                  setShizuku("connecting");
                }
              }}
              className="mt-1.5 flex items-center gap-0.5 text-[12px] font-600 text-violet2 transition hover:gap-1.5"
            >
              {shizuku === "on" ? "Abrir centro" : "Conectar ahora"} <ChevronRight size={13} />
            </button>
          </div>
        </div>
      </motion.div>

      {/* Game View */}
      <motion.div initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.35, delay: 0.05 }} className="mt-4 rounded-[26px] border border-line bg-card p-4">
        <div className="flex items-start gap-3.5">
          <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-full bg-violet/20">
            <Gamepad2 size={24} className="text-violet2" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="font-display text-[17px] font-700 text-white">Game View</div>
            <div className="mt-1">
              <Pill on={!!toggles["game-view"]}>{toggles["game-view"] ? "Activo" : "Apagado"}</Pill>
            </div>
            <p className="mt-1.5 text-[12.5px] leading-snug text-zinc-500">6 modos de pantalla, solo en la partida · sin cambiar el DPI</p>
          </div>
          <Toggle on={!!toggles["game-view"]} onClick={() => toggle("game-view")} />
        </div>
        <div className="mt-3">
          <Segmented
            value={gameViewMode}
            onChange={(v) => {
              setGameViewMode(v);
              log("cmd", `argentum view --mode ${v}`);
            }}
            options={[
              { id: "auto", label: "Auto" },
              { id: "full", label: "Pantalla" },
              { id: "compact", label: "Compacto" },
              { id: "wide", label: "Ancho" },
            ]}
          />
        </div>
      </motion.div>

      {/* Contador en pantalla */}
      <motion.div initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.35, delay: 0.1 }} className="mt-4 rounded-[26px] border border-line bg-card p-4">
        <div className="flex items-start gap-3.5">
          <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-full bg-violet/20">
            <Gauge size={24} className="text-violet2" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="font-display text-[17px] font-700 text-white">Contador en pantalla</div>
            <div className="mt-1">
              <Pill on={!!toggles["on-screen-counter"]}>{toggles["on-screen-counter"] ? "Activo" : "Apagado"}</Pill>
            </div>
            <p className="mt-1.5 text-[12.5px] leading-snug text-zinc-500">FPS, temperatura y batería mientras juegas</p>
          </div>
          <Toggle on={!!toggles["on-screen-counter"]} onClick={() => toggle("on-screen-counter")} />
        </div>
      </motion.div>

      {/* Burbuja ARGENTUM */}
      <motion.div initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.35, delay: 0.15 }} className="mt-4 rounded-[26px] border border-line bg-card p-4">
        <div className="flex items-start gap-3.5">
          <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-[18px] bg-violet/20">
            <SlidersHorizontal size={24} className="text-violet2" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="font-display text-[17px] font-700 text-white">Burbuja ARGENTUM</div>
            <p className="mt-1 text-[12.5px] leading-snug text-zinc-500">Herramientas sobre el juego</p>
          </div>
          <Toggle on={!!toggles["bubble"]} onClick={() => toggle("bubble")} />
        </div>
        <p className="mt-3 text-[12.5px] leading-snug text-zinc-500">
          Toque: panel con FPS en vivo, temperatura, batería, RAM, prueba en curso e informe. Mantén: libera RAM. Arrastra a la X: oculta.
        </p>
        <p className="mt-2 flex items-start gap-1.5 text-[12px] leading-snug text-zinc-500">
          <span className="text-mint">✓</span> Mismo tamaño con cualquier DPI: la burbuja y el panel mantienen su tamaño cuando cambia el DPI o la resolución.
        </p>

        <h4 className="mt-4 text-[13px] font-600 text-zinc-300">Tamaño</h4>
        <div className="mt-2">
          <Segmented
            value={bubbleSize}
            onChange={(v) => {
              setBubbleSize(v as "S" | "M" | "L");
              log("cmd", `argentum bubble --size ${v.toLowerCase()}`);
            }}
            options={[
              { id: "S", label: "Pequeña" },
              { id: "M", label: "Mediana" },
              { id: "L", label: "Grande" },
            ]}
          />
        </div>

        <div className="mt-3 space-y-2.5">
          {[
            { title: "Calor en el anillo", desc: "El anillo se pone ámbar cerca de tu límite y rojo en el límite.", on: heatRing, fn: setHeatRing },
            { title: "Fijar posición", desc: "Posición fijada", on: lockPos, fn: setLockPos },
            { title: "Ocultar en el borde", desc: "Tras 4 s la burbuja se atenúa en el borde", on: hideEdge, fn: setHideEdge },
          ].map((r) => (
            <div key={r.title} className="flex items-center justify-between gap-3 rounded-2xl bg-void2 px-4 py-3.5">
              <div>
                <div className="text-[13.5px] font-600 text-white">{r.title}</div>
                <div className="mt-0.5 text-[11.5px] text-zinc-500">{r.desc}</div>
              </div>
              <Toggle on={r.on} onClick={() => r.fn(!r.on)} />
            </div>
          ))}
        </div>
      </motion.div>

      {/* Secciones de funciones */}
      {SECTIONS.map((sec) => {
        const feats = FEATURES.filter((f) => f.section === sec);
        if (!feats.length) return null;
        return (
          <div key={sec} className="mt-5">
            <SectionTitle
              right={
                sec === "Novedades v1.0" ? (
                  <span className="rounded-full bg-pink/15 px-2.5 py-1 text-[10px] font-800 tracking-wider text-pink">25 IDEAS</span>
                ) : undefined
              }
            >
              {sec}
            </SectionTitle>
            <div className="overflow-hidden rounded-[26px] border border-line bg-card">
              {feats.map((f, i) => (
                <SystemRow key={f.id} f={f} last={i === feats.length - 1} />
              ))}
            </div>
          </div>
        );
      })}

      {/* IA ARGENTUM detalle */}
      <div className="mt-5">
        <SectionTitle>IA ARGENTUM · un solo cerebro</SectionTitle>
        <div className="rounded-[26px] border border-line bg-card p-4">
          <ul className="space-y-2.5 text-[13px] leading-snug text-zinc-300">
            <li>• Por juego: {aiStats.games} juegos, {aiStats.matches} partidas aprendidas</li>
            <li>• Piloto en vivo: encendido, actúa cada 2 minutos antes del calor</li>
            <li>• Predicción de caída: aprendió de {aiStats.drops} momentos de este teléfono</li>
            <li>• Eficiencia de funciones: {aiStats.cuts} funciones cortadas por no ayudar aquí</li>
            <li>• Juegos offline: {aiStats.games} juegos aprendieron a jugar sin internet</li>
            <li>• Cambios de juego detectados (ADWIN): evidencia antigua reducida a la mitad</li>
            <li>• Red neuronal (GRU): aprendiendo, {aiStats.matches} entrenamientos</li>
            <li>• Toque: calibrado con sensibilidad X 3.14 · Y 2.20</li>
          </ul>
        </div>
      </div>
    </div>
  );
}

function SystemRow({ f, last }: { f: (typeof FEATURES)[0]; last: boolean }) {
  const { toggles, toggle, log } = useStore();
  const on = !!toggles[f.id];
  return (
    <motion.div
      initial={{ opacity: 0 }}
      whileInView={{ opacity: 1 }}
      viewport={{ once: true, margin: "-20px" }}
      transition={{ duration: 0.3 }}
      className={cn("flex items-start gap-3.5 px-4 py-4", !last && "border-b border-line")}
    >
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
          Learn more <ChevronRight size={13} />
        </button>
      </div>
      <Toggle on={on} onClick={() => toggle(f.id)} />
    </motion.div>
  );
}

export function IaBrainIcon() {
  return <Brain size={20} className="text-violet2" />;
}
