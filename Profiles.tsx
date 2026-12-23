import { useState } from "react";
import { Check, Flame, Leaf, Scale, Zap, ChevronRight } from "lucide-react";
import { PROFILES } from "../data/catalog";
import { useSystem } from "../system/SystemContext";
import { SectionHeader } from "./ui";
import type { LucideIcon } from "lucide-react";

const PROFILE_ICON: Record<string, LucideIcon> = {
  equilibrado: Scale,
  rendimiento: Zap,
  extremo: Flame,
  ahorro: Leaf,
};

export default function Profiles() {
  const sys = useSystem();
  const [applied, setApplied] = useState<string | null>(null);

  return (
    <section id="perfiles" className="relative bg-carbon-950 py-20 dot-grid">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <SectionHeader
          index="// 05"
          eyebrow="PERFILES DE POTENCIA"
          title={<>Cuatro formas de<br /><span className="text-mint">exprimir el SoC</span></>}
          sub="Un toque y se aplican de golpe todos los ajustes del perfil. Puedes combinarlos con los interruptores del centro de mando: son acumulativos."
        />

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {PROFILES.map((p) => {
            const Icon = PROFILE_ICON[p.id] ?? Zap;
            const isApplied = applied === p.id;
            return (
              <article
                key={p.id}
                className="group relative flex flex-col overflow-hidden rounded-2xl border border-carbon-700 bg-carbon-850 p-5 transition-all duration-300 hover:-translate-y-1.5 hover:border-silver-500/30"
              >
                {/* acento lateral */}
                <div aria-hidden="true" className="absolute inset-y-0 left-0 w-[3px]" style={{ backgroundColor: p.accent }} />
                <div className="flex items-center justify-between">
                  <span className="flex h-11 w-11 items-center justify-center rounded-xl border border-carbon-600 bg-carbon-800 transition-transform duration-300 group-hover:scale-110">
                    <Icon size={20} style={{ color: p.accent }} />
                  </span>
                  <span className="rounded-full border border-carbon-600 px-2 py-1 font-mono text-[7.5px] font-bold uppercase tracking-[0.22em] text-silver-500">{p.badge}</span>
                </div>
                <h3 className="mt-4 font-display text-[1.15rem] font-bold text-silver-100">{p.name}</h3>
                <p className="font-mono text-[9px] uppercase tracking-[0.2em] text-silver-500">{p.tagline}</p>
                <p className="mt-3 flex-1 text-[11.5px] leading-relaxed text-silver-400">{p.desc}</p>
                <button
                  onClick={() => { sys.applyProfile(p); setApplied(p.id); window.setTimeout(() => setApplied(null), 1800); }}
                  className="mt-4 flex w-full items-center justify-center gap-1.5 rounded-xl border py-2.5 text-[11px] font-bold uppercase tracking-widest transition-all duration-300"
                  style={
                    isApplied
                      ? { borderColor: p.accent, backgroundColor: p.accent, color: "#0a0b0e" }
                      : { borderColor: "rgba(231,232,236,.14)", color: "#cbccd4" }
                  }
                >
                  {isApplied ? <><Check size={13} strokeWidth={3} /> Aplicado</> : <>Aplicar perfil <ChevronRight size={13} /></>}
                </button>
              </article>
            );
          })}
        </div>
      </div>
    </section>
  );
}
