import { useEffect, useMemo, useState } from "react";
import { motion } from "framer-motion";
import { Check, Copy, Crosshair, Flame, Smartphone, ShieldCheck, TriangleAlert } from "lucide-react";
import { FIRE_DEVICES, SENS_LABELS, SENS_STYLES, computeSens, sensToText, type FireDevice, type SensStyle } from "../data/pro";
import { SectionHeader } from "./ui";

const TIER_STYLE: Record<string, { label: string; cls: string }> = {
  S: { label: "TIER S", cls: "text-mint border-mint/40 bg-mint/10" },
  A: { label: "TIER A", cls: "text-emerald-200 border-emerald-300/30 bg-emerald-400/10" },
  B: { label: "TIER B", cls: "text-amberx border-amberx/30 bg-amberx/10" },
  C: { label: "TIER C", cls: "text-orange-300 border-orange-400/25 bg-orange-400/10" },
  D: { label: "TIER D", cls: "text-coral border-coral/30 bg-coral/10" },
};

export default function FireFreeLab() {
  const [deviceId, setDeviceId] = useState("redmi-note12");
  const [style, setStyle] = useState<SensStyle>("equilibrado");
  const [copied, setCopied] = useState(false);
  const [saved, setSaved] = useState(false);
  const device: FireDevice = useMemo(() => FIRE_DEVICES.find(d => d.id === deviceId)!, [deviceId]);
  const sens = useMemo(() => computeSens(device, style), [device, style]);

  useEffect(() => { setSaved(false); }, [deviceId, style]);

  const copy = async () => {
    try { await navigator.clipboard.writeText(sensToText(device, style, sens)); } catch { /* noop */ }
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1800);
  };
  const saveProfile = () => {
    try { localStorage.setItem("argentum_sens_profile", sensToText(device, style, sens)); } catch { /* noop */ }
    setSaved(true);
    window.setTimeout(() => setSaved(false), 1800);
  };

  const tier = TIER_STYLE[device.tier];

  return (
    <section id="freefire" className="relative border-b border-white/5 bg-carbon-950 py-20">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <SectionHeader
          index="// 03"
          eyebrow="FREE FIRE LAB · SENSIBILIDADES"
          title={<>Sensibilidades <span className="text-mint">0–200</span><br />calibradas a tu chip</>}
          sub="Elige tu dispositivo y tu estilo: el motor recalcula las 7 zonas de sensibilidad (General, Punto rojo, 2×, 4×, AWM, Cámara y Botón de disparo) usando su panel, su chip y su tier. Valores de partida para afinar en Entrenamiento — sin magia negra."
        />

        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          {/* ── Selector de dispositivo ─────────────────────── */}
          <div className="lg:col-span-4">
            <div className="panel p-5">
              <div className="flex items-center justify-between">
                <h3 className="font-mono text-[10px] uppercase tracking-[0.28em] text-silver-500">Tu dispositivo</h3>
                <span className="font-mono text-[8px] uppercase tracking-widest text-silver-600">14 modelos · tier S→D</span>
              </div>
              <div className="nice-scroll relative mt-3 max-h-[340px] overflow-y-auto pr-1">
                {FIRE_DEVICES.map(d => {
                  const selected = d.id === deviceId;
                  return (
                    <button
                      key={d.id}
                      onClick={() => setDeviceId(d.id)}
                      className={`mb-1.5 flex w-full items-center justify-between gap-2 rounded-xl border px-3 py-2 text-left transition-all ${
                        selected ? "border-mint/45 bg-mint/[.07]" : "border-carbon-700 bg-carbon-800 hover:border-carbon-600"
                      }`}
                      aria-pressed={selected}
                    >
                      <span className="flex items-center gap-2.5">
                        <Smartphone size={15} className={selected ? "text-mint" : "text-silver-500"} />
                        <span>
                          <span className="block text-[11.5px] font-semibold leading-tight text-silver-100">{d.name}</span>
                          <span className="block font-mono text-[7.5px] uppercase tracking-wider text-silver-500">{d.chip} · {d.ramGb}GB · {d.panel}{d.gyro ? " · GYRO" : ""}</span>
                        </span>
                      </span>
                      <span className={`shrink-0 rounded-md border px-1.5 py-0.5 font-mono text-[8px] font-bold ${TIER_STYLE[d.tier].cls}`}>{d.tier}</span>
                    </button>
                  );
                })}
              </div>

              <h3 className="mt-5 font-mono text-[10px] uppercase tracking-[0.28em] text-silver-500">Estilo de juego</h3>
              <div className="mt-2 grid grid-cols-2 gap-1.5">
                {SENS_STYLES.map(s => (
                  <button key={s.id} onClick={() => setStyle(s.id)} className={`rounded-xl border px-2.5 py-2 text-left transition-all ${style === s.id ? "border-mint/45 bg-mint/[.07]" : "border-carbon-700 bg-carbon-800 hover:border-carbon-600"}`} aria-pressed={style === s.id}>
                    <span className="block text-[10.5px] font-bold text-silver-100">{s.label}</span>
                    <span className="mt-0.5 block text-[8.5px] leading-snug text-silver-500">{s.desc}</span>
                  </button>
                ))}
              </div>
            </div>
          </div>

          {/* ── Resultado de sensibilidad ───────────────────── */}
          <div className="lg:col-span-8">
            <div className="panel relative overflow-hidden p-6">
              <div aria-hidden="true" className="pointer-events-none absolute -right-10 -top-10 h-48 w-48 rounded-full bg-mint/[.05] blur-3xl" />
              {/* cabecera dispositivo */}
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/5 pb-4">
                <div>
                  <div className="flex items-center gap-3">
                    <Crosshair size={18} className="text-mint" />
                    <h3 className="font-display text-[17px] font-bold text-silver-100">{device.name}</h3>
                    <span className={`rounded-md border px-2 py-0.5 font-mono text-[9px] font-bold ${tier.cls}`}>{tier.label}</span>
                    {device.gyro && <span className="rounded-md border border-sky-300/25 bg-sky-300/10 px-2 py-0.5 font-mono text-[8px] font-bold text-sky-200">GYRO ✓</span>}
                  </div>
                  <p className="mt-1.5 font-mono text-[9px] uppercase tracking-[0.2em] text-silver-500">{device.chip} · {device.ramGb} GB RAM · {device.panel}</p>
                </div>
                <div className="flex items-center gap-2">
                  <button onClick={copy} className="flex items-center gap-1.5 rounded-lg border border-carbon-600 px-3 py-2 font-mono text-[9px] font-bold uppercase tracking-widest text-silver-300 transition-all hover:border-mint/40 hover:text-mint">
                    {copied ? <Check size={12} className="text-mint" /> : <Copy size={12} />}{copied ? "¡Copiado!" : "Copiar"}
                  </button>
                  <button onClick={saveProfile} className="flex items-center gap-1.5 rounded-lg bg-mint px-3 py-2 font-mono text-[9px] font-bold uppercase tracking-widest text-[#05281a] transition-all hover:bg-[#55e696]">
                    {saved ? <Check size={12} strokeWidth={3} /> : <Flame size={12} />}{saved ? "Guardado" : "Guardar"}
                  </button>
                </div>
              </div>

              {/* barras de sensibilidad */}
              <div className="mt-5 space-y-3.5">
                {SENS_LABELS.map(({ key, label, hint }) => {
                  const value = sens[key];
                  const pct = (value / 200) * 100;
                  return (
                    <div key={key}>
                      <div className="flex items-baseline justify-between gap-2">
                        <span className="text-[11.5px] font-semibold text-silver-200">{label} <span className="ml-1 hidden font-normal text-[9px] text-silver-600 sm:inline">{hint}</span></span>
                        <span className="font-mono text-[13px] font-bold tabular-nums text-silver-100">{value}<span className="text-[9px] text-silver-600">/200</span></span>
                      </div>
                      <div className="mt-1 h-[7px] overflow-hidden rounded-full bg-carbon-700">
                        <motion.div
                          key={`${deviceId}-${style}-${key}`}
                          className="h-full rounded-full"
                          style={{ backgroundColor: value > 150 ? "#3ddc84" : value > 100 ? "#f5c542" : "#a8aab6" }}
                          initial={{ width: 0 }}
                          animate={{ width: `${pct}%` }}
                          transition={{ type: "spring", stiffness: 120, damping: 22 }}
                        />
                      </div>
                    </div>
                  );
                })}
              </div>

              <div className="mt-5 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-amberx/20 bg-amberx/5 px-4 py-3">
                <div className="flex items-start gap-2 text-[9.5px] leading-snug text-amberx/90">
                  <TriangleAlert size={13} className="mt-0.5 shrink-0" />
                  <span>Punto de partida, no garantía de rango: configúralo en Free Fire → Ajustes → Sensibilidad y afina en el modo Entrenamiento. Free Fire es marca de Garena; sin afiliación.</span>
                </div>
                <span className="flex items-center gap-1.5 font-mono text-[8px] uppercase tracking-[0.22em] text-silver-600"><ShieldCheck size={11} className="text-mint" /> PatoModzX · Team ModzX</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
