"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Battery, Cpu, Gauge, Moon, Rocket, Scale, Star, Thermometer, Zap, type LucideIcon } from "lucide-react";
import { IconFor } from "./icons";
import { AnimatedNumber, Badge, Btn, Card, SectionTitle, Steps, Toggle } from "./ui";
import { BRAND } from "@/lib/brand";
import { NotificationBell } from "./notification-bell";
import { useToast } from "./toast";
import { browserNotify, notifyChanged } from "@/lib/client-notify";
import { MODULES, PROFILES, PROFILE_TWEAKS, TWEAKS, type TweakDef, type TweakGroup } from "@/lib/catalog";
import type { DeviceData, ModuleData } from "@/lib/types";

const GROUPS: { id: string; label: string; group: TweakGroup }[] = [
  { id: "rendimiento", label: "Rendimiento", group: "Rendimiento" },
  { id: "pantalla", label: "Pantalla e imagen", group: "Pantalla" },
  { id: "tactil", label: "Táctil y mira", group: "Táctil" },
  { id: "sonido", label: "Sonido", group: "Sonido" },
  { id: "bateria", label: "Batería y temperatura", group: "Batería" },
];

const STEPS = ["Cerrando apps en segundo plano", "Aplicando CPU Boost", "Fijando Hz del juego", "Estabilizando pantalla", "Limpiando memoria", "Termal Guard listo"];

function Meter({ value, max, color }: { value: number; max: number; color: string }) {
  return (
    <div className="h-1.5 w-full overflow-hidden rounded-full bg-white/5">
      <div className="h-full rounded-full transition-all duration-700" style={{ width: `${Math.min(100, (value / max) * 100)}%`, background: color }} />
    </div>
  );
}

export function SystemView({ device, modules: initialModules }: { device: DeviceData; modules: ModuleData[] }) {
  const toast = useToast();
  const [tweaks, setTweaks] = useState<Record<string, boolean>>(device.tweaks ?? {});
  const [favorites, setFavorites] = useState<string[]>(Array.isArray(device.favorites) ? device.favorites : []);
  const [profile, setProfile] = useState(device.profile);
  const [step, setStep] = useState(-1);
  const [fps, setFps] = useState(0);
  const [mem, setMem] = useState("—");
  const [temp, setTemp] = useState(36);
  const [cpu, setCpu] = useState(24);
  const [enabled, setEnabled] = useState<Record<string, boolean>>(Object.fromEntries(initialModules.map((m) => [m.id, m.enabled])));

  useEffect(() => {
    let frames = 0;
    let last = performance.now();
    let raf = 0;
    const loop = (t: number) => {
      frames++;
      if (t - last >= 1000) {
        setFps(Math.round((frames * 1000) / (t - last)));
        frames = 0;
        last = t;
      }
      raf = requestAnimationFrame(loop);
    };
    raf = requestAnimationFrame(loop);
    const pm = (performance as Performance & { memory?: { usedJSHeapSize: number } }).memory;
    if (pm?.usedJSHeapSize) setMem(`${Math.round(pm.usedJSHeapSize / 1048576)} MB`);
    const id = window.setInterval(() => {
      setTemp((v) => Math.min(41, Math.max(34, v + (Math.random() - 0.5))));
      setCpu((v) => Math.min(70, Math.max(10, v + (Math.random() - 0.5) * 8)));
    }, 1500);
    return () => {
      cancelAnimationFrame(raf);
      window.clearInterval(id);
    };
  }, []);

  const saveDevice = async (body: Record<string, unknown>) => {
    await fetch("/api/device", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
    notifyChanged();
  };

  const toggle = async (t: TweakDef, v: boolean) => {
    setTweaks((s) => ({ ...s, [t.id]: v }));
    setProfile("custom");
    await saveDevice({ tweaks: { [t.id]: v }, profile: "custom" });
    if (v) {
      toast.push(t.notify, "success");
      void browserNotify(t.name, t.notify);
    } else {
      toast.push(`${t.name} desactivado`, "info");
    }
  };

  const toggleFav = async (id: string) => {
    const next = favorites.includes(id) ? favorites.filter((f) => f !== id) : [...favorites, id];
    setFavorites(next);
    await saveDevice({ favorites: next });
  };

  const chooseProfile = async (id: string) => {
    const p = PROFILES.find((x) => x.id === id);
    setProfile(id);
    const tw = PROFILE_TWEAKS[id] ?? {};
    setTweaks((s) => ({ ...s, ...tw }));
    await saveDevice({ profile: id, tweaks: tw });
    toast.push(`Perfil ${p?.label ?? "Personalizado"} aplicado`, "success");
  };

  const optimize = async () => {
    for (let i = 0; i < STEPS.length; i++) {
      setStep(i);
      await new Promise((r) => setTimeout(r, 500));
    }
    const on = { cpu_boost: true, standby_clear: true, hz_lock: true, screen_stable: true };
    setTweaks((s) => ({ ...s, ...on }));
    setProfile("custom");
    await saveDevice({ tweaks: on, profile: "custom" });
    setStep(-1);
    toast.push("Optimización completa: 4 ajustes aplicados", "success");
    void browserNotify("Optimización completa", "CPU Boost, apps en standby, Hz fijos y pantalla estable activos.");
    await fetch("/api/notifications", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ title: "Optimización completa", body: "4 ajustes aplicados al sistema.", kind: "success" }),
    });
    notifyChanged();
  };

  const toggleModule = async (id: string, name: string, desc: string, v: boolean) => {
    setEnabled((s) => ({ ...s, [id]: v }));
    await fetch("/api/modules", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ id, enabled: v }),
    });
    notifyChanged();
    toast.push(`${name} ${v ? "activado" : "apagado"}`, v ? "success" : "info");
    if (v) void browserNotify(`${name} activado`, desc);
  };

  return (
    <>
      <header className="relative flex items-start justify-between gap-3 pt-2">
        <div>
          <h1 className="text-[32px] font-extrabold leading-none tracking-tight">System</h1>
          <p className="mt-2 text-[17px] text-ink-2">Rendimiento, pantalla, táctil y batería</p>
        </div>
        <NotificationBell initial={[]} />
      </header>

      <Card className="animate-rise stagger-1 mt-5 p-4">
        <div className="grid grid-cols-2 gap-3">
          {[
            { label: "FPS medido", num: fps, unit: "FPS", v: fps, max: 120, color: "#a855f7", icon: Gauge },
            { label: "Memoria JS", num: 0, text: mem, unit: "", v: 0, max: 1, color: "#60a5fa", icon: Cpu },
            { label: "Temperatura", num: temp, unit: "°C", v: temp - 30, max: 15, color: "#f5b63c", icon: Thermometer },
            { label: "Carga simulada", num: cpu, unit: "%", v: cpu, max: 100, color: "#34d399", icon: Zap },
          ].map((m) => {
            const Icon = m.icon as LucideIcon;
            return (
              <div key={m.label} className="rounded-2xl bg-black/25 p-3">
                <div className="flex items-center justify-between text-[12px] text-ink-3">
                  <span>{m.label}</span>
                  <Icon size={14} className="text-accent-soft" />
                </div>
                <p className="tabular mt-1 text-[20px] font-bold">
                  {"text" in m && m.text ? m.text : <AnimatedNumber value={m.num} />}
                  {m.unit && <span className="ml-1 text-[11px] font-medium text-ink-3">{m.unit}</span>}
                </p>
                <div className="mt-2">
                  <Meter value={m.v} max={m.max} color={m.color} />
                </div>
              </div>
            );
          })}
        </div>
        <Btn variant="primary" className="mt-4 w-full py-4 text-[17px]" onClick={optimize} disabled={step >= 0}>
          <Rocket size={18} /> {step >= 0 ? `${STEPS[step]}…` : "Optimizar ya"}
        </Btn>
        {step >= 0 && (
          <div className="mt-2 animate-rise">
            <p className="mb-2 text-[12px] text-accent-soft">{STEPS[step]}</p>
            <Steps total={STEPS.length} current={step} />
          </div>
        )}
      </Card>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Perfiles</h2>
      <div className="flex flex-wrap gap-2">
        {PROFILES.map((p) => {
          const Icon = p.id === "battery" ? Battery : p.id === "balance" ? Scale : Moon;
          const active = profile === p.id;
          return (
            <button
              key={p.id}
              type="button"
              onClick={() => chooseProfile(p.id)}
              className={`flex items-center gap-2 rounded-full px-4 py-2.5 text-[15px] font-semibold transition-colors ${active ? "bg-accent text-white" : "bg-surface-2 text-ink-2"}`}
            >
              <Icon size={16} /> {p.label}
            </button>
          );
        })}
        <Badge tone={profile === "custom" ? "warn" : "muted"}>Personalizado</Badge>
      </div>

      {GROUPS.map((g) => (
        <section key={g.id} id={g.id} className="scroll-mt-4">
          <SectionTitle icon={<Zap size={18} />}>{g.label}</SectionTitle>
          <Card className="animate-rise stagger-2 divide-y divide-white/5 p-2">
            {TWEAKS.filter((t) => t.group === g.group).map((t) => {
              const Icon = IconFor(t.icon);
              const on = Boolean(tweaks[t.id]);
              const fav = favorites.includes(t.id);
              return (
                <div key={t.id} className="flex items-center gap-3 p-3">
                  <span className={`grid h-11 w-11 shrink-0 place-items-center rounded-full ${on ? "bg-accent text-white" : "bg-surface-2 text-accent-soft"}`}>
                    <Icon size={20} />
                  </span>
                  <div className="min-w-0 flex-1">
                    <p className="text-[15px] font-semibold">{t.name}</p>
                    <p className="text-[12px] leading-snug text-ink-2">{t.desc}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => toggleFav(t.id)}
                    aria-label={`${fav ? "Quitar" : "Fijar"} ${t.name} en favoritos`}
                    className={`p-1 ${fav ? "text-accent-soft" : "text-ink-3 hover:text-ink-2"}`}
                  >
                    <Star size={16} fill={fav ? "currentColor" : "none"} />
                  </button>
                  <Toggle checked={on} onChange={(v) => toggle(t, v)} label={t.name} />
                </div>
              );
            })}
          </Card>
        </section>
      ))}

      <SectionTitle icon={<Zap size={18} />} right={<Link href="/modules" className="text-[13px] font-semibold text-accent-soft">Ver módulos ›</Link>}>
        Módulos del sistema
      </SectionTitle>
      <Card className="animate-rise stagger-3 p-2">
        {MODULES.filter((m) => m.group === "sistema").map((m) => {
          const on = Boolean(enabled[m.id]);
          return (
            <div key={m.id} className="flex items-center gap-3 p-3">
              <span className="min-w-0 flex-1">
                <span className="block text-[15px] font-semibold">{m.name}</span>
                <span className="block text-[12px] text-ink-2">{on ? m.desc : "Apagado"}</span>
              </span>
              <Toggle checked={on} onChange={(v) => toggleModule(m.id, m.name, m.desc, v)} label={m.name} />
            </div>
          );
        })}
      </Card>

      <p className="mt-8 text-center text-[13px] text-ink-3">{BRAND.name} {BRAND.version} · Todo se guarda y se aplica al abrir cada juego.</p>
    </>
  );
}
