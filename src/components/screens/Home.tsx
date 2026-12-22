import { motion } from "framer-motion";
import { Brain, ChevronRight, Cpu, MessageCircle, Monitor, Search, Shield, Smartphone } from "lucide-react";
import { useStore } from "../../lib/store";
import { useDevice } from "../../lib/useDevice";
import { PROFILES } from "../../data/data";
import { Dots, HzGauge, PlanetLogo, SectionTitle } from "../ui";
import { cn } from "../../utils/cn";

const fade = {
  initial: { opacity: 0, y: 18 },
  animate: { opacity: 1, y: 0 },
};

export function HomeScreen() {
  const { setSearchOpen, profile, applyProfile, shizuku, setShizuku, aiStats, setTab, setAiOpen, log, showToast } = useStore();
  const dev = useDevice();

  return (
    <div className="px-4 pb-6">
      {/* Header */}
      <motion.div {...fade} transition={{ duration: 0.4 }} className="relative mt-2">
        <div className="dot-grid pointer-events-none absolute -right-2 -top-4 h-40 w-40 opacity-60 [mask-image:radial-gradient(circle,black,transparent_70%)]" />
        <div className="flex items-start justify-between">
          <div>
            <h1 className="font-display text-[34px] font-700 leading-none tracking-tight text-white">
              ARGEN<span className="text-violet2">TUM</span>
            </h1>
            <p className="mt-1.5 text-[13px] font-500 text-zinc-400">Juegos y rendimiento</p>
          </div>
          <div className="floaty">
            <PlanetLogo size={72} />
          </div>
        </div>
        <div className="mt-1 flex items-center gap-2">
          <span className="rounded-full bg-violet/20 px-2.5 py-1 font-mono text-[10px] font-700 text-violet2">v1.0</span>
          <span className="rounded-full bg-white/5 px-2.5 py-1 font-mono text-[10px] text-zinc-500">Shizuku · ADB</span>
        </div>
      </motion.div>

      {/* Buscador */}
      <motion.button
        {...fade}
        transition={{ duration: 0.4, delay: 0.06 }}
        onClick={() => setSearchOpen(true)}
        className="mt-4 flex w-full items-center gap-3 rounded-full bg-card px-4 py-3.5 text-left transition hover:bg-card2 active:scale-[0.99]"
      >
        <Search size={17} className="text-zinc-500" />
        <span className="flex-1 text-[14px] text-zinc-500">Search: lag, heat, aim…</span>
        <span className="rounded-full bg-violet/25 px-3 py-1 text-[12px] font-700 text-violet2">All</span>
      </motion.button>

      {/* Tarjeta dispositivo */}
      <motion.div {...fade} transition={{ duration: 0.4, delay: 0.12 }} className="mt-4 rounded-[26px] border border-line bg-card p-4">
        <div className="flex items-start justify-between">
          <div className="flex items-center gap-3">
            <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-violet/20">
              <Smartphone size={22} className="text-violet2" />
            </div>
            <div>
              <div className="font-display text-[17px] font-700 text-white">{dev.platform} · {dev.cores} cores</div>
              <div className="font-mono text-[11px] text-zinc-500">{dev.res} · detectado en vivo</div>
            </div>
          </div>
          <HzGauge hz={dev.hz} />
        </div>

        <div className="mt-3 grid grid-cols-2 gap-2.5">
          {[
            { label: "GPU", value: dev.gpu },
            { label: "Pantalla", value: `${dev.hz} Hz` },
            { label: "Plataforma", value: dev.platform },
            { label: "RAM", value: dev.ram },
          ].map((c) => (
            <div key={c.label} className="rounded-2xl bg-void2 px-3.5 py-3">
              <div className="text-[11px] font-500 text-zinc-500">{c.label}</div>
              <div className="mt-0.5 truncate font-display text-[14.5px] font-600 text-white">{c.value}</div>
            </div>
          ))}
        </div>

        <div className="mt-3 flex items-center justify-between border-t border-line pt-3">
          <div className="flex items-center gap-3">
            <div className={cn("flex h-10 w-10 items-center justify-center rounded-full", shizuku === "on" ? "bg-mint/15" : "bg-violet/20")}>
              <Shield size={18} className={shizuku === "on" ? "text-mint" : "text-violet2"} />
            </div>
            <div>
              <div className="text-[11px] text-zinc-500">Connection</div>
              <div className="text-[14px] font-600 text-white">{shizuku === "on" ? "Shizuku conectado" : "Toca para autorizar"}</div>
            </div>
          </div>
          <button
            onClick={() => (shizuku === "on" ? setTab("game") : setShizuku("connecting"))}
            className={cn(
              "rounded-full px-3.5 py-1.5 text-[12px] font-700 transition active:scale-95",
              shizuku === "on" ? "bg-mint/15 text-mint" : "bg-amber/15 text-amber"
            )}
          >
            {shizuku === "on" ? "Activo" : "Esperando"}
          </button>
        </div>
      </motion.div>

      {/* Perfiles listos */}
      <motion.div {...fade} transition={{ duration: 0.4, delay: 0.18 }} className="mt-5">
        <SectionTitle>Ready profiles</SectionTitle>
        <div className="grid grid-cols-3 gap-2.5">
          {PROFILES.map((p) => {
            const active = profile === p.id;
            return (
              <motion.button
                key={p.id}
                whileTap={{ scale: 0.96 }}
                onClick={() => applyProfile(p.id)}
                className={cn(
                  "rounded-[22px] border p-3.5 text-left transition",
                  active ? "border-violet/60 bg-violet/15 shadow-[0_0_24px_rgba(124,58,237,0.25)]" : "border-line bg-card hover:bg-card2"
                )}
              >
                <Cpu size={18} className={active ? "text-violet2" : "text-zinc-500"} />
                <div className="mt-2 font-display text-[15px] font-700 text-white">{p.name}</div>
                <div className="mt-0.5 min-h-[28px] text-[11px] leading-tight text-zinc-500">{p.desc}</div>
                <div className="mt-2 space-y-1.5">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] text-zinc-500">FPS</span>
                    <Dots n={p.fps} />
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] text-zinc-500">Batería</span>
                    <Dots n={p.bat} />
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] text-zinc-500">Frío</span>
                    <Dots n={p.cold} />
                  </div>
                </div>
              </motion.button>
            );
          })}
        </div>
        {profile === "custom" && (
          <p className="mt-2.5 rounded-2xl bg-card px-4 py-3 text-[12.5px] leading-snug text-zinc-400">
            Personalizado: ajustaste funciones tú mismo. Toca un perfil arriba para volver a uno listo.
          </p>
        )}
      </motion.div>

      {/* IA ARGENTUM */}
      <motion.div {...fade} transition={{ duration: 0.4, delay: 0.24 }} className="mt-5">
        <SectionTitle right={<Monitor size={14} className="text-zinc-600" />}>IA ARGENTUM · un solo cerebro</SectionTitle>
        <button onClick={() => setTab("system")} className="w-full rounded-[26px] border border-line bg-card p-4 text-left transition hover:bg-card2 active:scale-[0.99]">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-violet/20">
                <Brain size={20} className="text-violet2" />
              </div>
              <div>
                <div className="font-display text-[15px] font-700 text-white">Piloto en vivo</div>
                <div className="text-[12px] text-zinc-500">Actúa cada 2 min antes del calor</div>
              </div>
            </div>
            <ChevronRight size={18} className="text-zinc-600" />
          </div>
          <div className="mt-3 grid grid-cols-3 gap-2">
            {[
              { k: "Juegos", v: aiStats.games },
              { k: "Partidas", v: aiStats.matches },
              { k: "Caídas evitadas", v: aiStats.drops },
            ].map((s) => (
              <div key={s.k} className="rounded-xl bg-void2 px-3 py-2.5 text-center">
                <div className="tnum font-display text-[18px] font-700 text-violet2">{s.v}</div>
                <div className="text-[10px] text-zinc-500">{s.k}</div>
              </div>
            ))}
          </div>
        </button>
      </motion.div>

      {/* Asistente IA */}
      <motion.button
        {...fade}
        transition={{ duration: 0.4, delay: 0.28 }}
        onClick={() => setAiOpen(true)}
        className="shimmer mt-4 flex w-full items-center gap-3.5 rounded-[26px] border border-violet/40 bg-gradient-to-r from-violet/20 to-transparent p-4 text-left transition hover:from-violet/30 active:scale-[0.99]"
      >
        <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-gradient-to-br from-violet to-violet2 shadow-[0_10px_28px_-8px_rgba(124,58,237,0.7)]">
          <MessageCircle size={22} className="text-white" />
        </div>
        <div className="min-w-0 flex-1">
          <div className="font-display text-[15px] font-700 text-white">Pregúntale a la IA</div>
          <div className="truncate text-[12px] text-zinc-400">Cualquier juego y tu teléfono: FPS, lag, calor, sensibilidad…</div>
        </div>
        <ChevronRight size={18} className="shrink-0 text-violet2" />
      </motion.button>

      {/* Créditos ModzX */}
      <motion.div {...fade} transition={{ duration: 0.4, delay: 0.32 }} className="mt-4 rounded-[26px] border border-line bg-card p-4">
        <div className="flex items-center gap-3">
          <PlanetLogo size={44} />
          <div className="flex-1">
            <div className="font-display text-[15px] font-700 text-white">ARGENTUM <span className="text-violet2">v1.0</span></div>
            <div className="text-[11px] text-zinc-500">Fase de desarrollo · Equipo ModzX</div>
          </div>
          <span className="rounded-full bg-amber/15 px-2.5 py-1 text-[10px] font-700 text-amber">BETA</span>
        </div>
        <div className="mt-3 space-y-2 border-t border-line pt-3 text-[12.5px]">
          <div className="flex items-center justify-between">
            <span className="text-zinc-500">Creador</span>
            <span className="font-600 text-white">PatoModzX</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-zinc-500">Admin</span>
            <span className="font-600 text-white">DacenaModzX</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-zinc-500">Contacto</span>
            <span className="font-mono text-[11px] text-zinc-400">+52 332 609 6546</span>
          </div>
        </div>
        <button
          onClick={() => {
            log("cmd", "argentum report --open");
            showToast("Reporte de error enviado al equipo ModzX");
          }}
          className="mt-3.5 w-full rounded-full bg-violet/15 py-3 font-display text-[13px] font-700 text-violet2 transition active:scale-[0.98]"
        >
          Reportar un error
        </button>
        <p className="mt-2 text-center text-[10.5px] text-zinc-600">Tu reporte llega directo al equipo ModzX</p>
      </motion.div>

      <p className="mt-5 text-center font-mono text-[10.5px] text-zinc-600">
        ARGENTUM v1.0 · Equipo ModzX
      </p>
    </div>
  );
}
