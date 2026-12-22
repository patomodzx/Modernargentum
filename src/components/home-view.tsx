"use client";

import { useRef, useState, type ReactNode } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  Battery,
  Boxes,
  Crosshair,
  Flag,
  Gamepad2,
  Monitor,
  Moon,
  Rocket,
  Play,
  Plus,
  Scale,
  Search,
  ShieldCheck,
  Sparkles,
  Star,
  Swords,
  Target,
  Volume2,
  Zap,
  type LucideIcon,
} from "lucide-react";
import { Badge, Card, Dots, Sheet, Toggle } from "./ui";
import { ConnectionCard, DeviceCard } from "./device-card";
import { NotificationBell } from "./notification-bell";
import { useToast } from "./toast";
import { browserNotify, notifyChanged } from "@/lib/client-notify";
import { FLUIDITY, PROFILES, PROFILE_TWEAKS, TWEAKS } from "@/lib/catalog";
import { BRAND } from "@/lib/brand";
import type { DeviceData, GameCardData, NotifData } from "@/lib/types";

const GENRE_ICON: Record<string, LucideIcon> = { fps: Target, battle: Rocket, sandbox: Boxes, moba: Swords, racing: Flag };
const GENRE_LABEL: Record<string, string> = {
  fps: "Disparos",
  battle: "Battle Royale",
  sandbox: "Mundo abierto",
  moba: "MOBA",
  racing: "Carreras",
};

function NavChip({ href, active, icon, children }: { href: string; active?: boolean; icon: ReactNode; children: ReactNode }) {
  return (
    <Link
      href={href}
      className={`flex items-center gap-2 rounded-full px-4 py-2.5 text-[15px] font-semibold transition-colors duration-200 ${
        active ? "bg-accent text-white" : "bg-surface-2 text-ink-2 hover:bg-surface-3 hover:text-ink"
      }`}
    >
      {icon}
      {children}
    </Link>
  );
}

function fluidityLabel(g: GameCardData) {
  const f = g.config?.fluidity;
  if (!f || f === "off") return "sin ajustes";
  return FLUIDITY.find((x) => x.id === f)?.label.toLowerCase() ?? "sin ajustes";
}

export function HomeView({ games, device, notifs }: { games: GameCardData[]; device: DeviceData; notifs: NotifData[] }) {
  const toast = useToast();
  const router = useRouter();
  const [profile, setProfile] = useState(device.profile);
  const [autoDetect, setAutoDetect] = useState(device.autoDetect);
  const [favorites, setFavorites] = useState<string[]>(Array.isArray(device.favorites) ? device.favorites : []);
  const [q, setQ] = useState("");
  const [details, setDetails] = useState<GameCardData | null>(null);
  const pressTimer = useRef<number | null>(null);

  const saveDevice = async (body: Record<string, unknown>) => {
    const r = await fetch("/api/device", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });
    notifyChanged();
    return r.json();
  };

  const chooseProfile = async (id: string) => {
    const p = PROFILES.find((x) => x.id === id);
    setProfile(id);
    await saveDevice({ profile: id, tweaks: PROFILE_TWEAKS[id] ?? {} });
    toast.push(`Perfil ${p?.label ?? id} aplicado`, "success");
    void browserNotify(`Perfil ${p?.label ?? id} aplicado`, p ? p.desc : "");
  };

  const toggleAuto = async (v: boolean) => {
    setAutoDetect(v);
    await saveDevice({ autoDetect: v });
    toast.push(v ? "Detección automática activa" : "Detección automática apagada", v ? "success" : "info");
  };

  const toggleFav = async (id: string) => {
    const next = favorites.includes(id) ? favorites.filter((f) => f !== id) : [...favorites, id];
    setFavorites(next);
    await saveDevice({ favorites: next });
  };

  const startPress = (g: GameCardData) => {
    pressTimer.current = window.setTimeout(() => setDetails(g), 550);
  };
  const cancelPress = () => {
    if (pressTimer.current) {
      window.clearTimeout(pressTimer.current);
      pressTimer.current = null;
    }
  };
  const openGame = (g: GameCardData) => {
    cancelPress();
    router.push(`/game/${g.id}`);
  };

  const favTweaks = TWEAKS.filter((t) => favorites.includes(t.id));

  return (
    <>
      <header className="relative pt-2">
        <img
          src="/images/hero-planet.jpg"
          alt=""
          className="animate-float pointer-events-none absolute -right-8 -top-4 h-44 w-44 rounded-full object-cover opacity-90 mix-blend-screen"
        />
        <div className="relative flex items-start justify-between gap-3">
          <div>
            <h1 className="glow-text text-[32px] font-extrabold leading-none tracking-tight sm:text-[36px]">
              {BRAND.name}
            </h1>
            <p className="mt-1 text-[16px] font-semibold text-accent-soft">{BRAND.subtitle}</p>
            <div className="mt-2 flex items-center gap-3">
              <p className="text-[17px] text-ink-2">{BRAND.tagline}</p>
              <Link href="/pairing" className="rounded-full bg-accent-faint px-3 py-1 text-[14px] font-semibold text-accent-soft hover:bg-accent/30">
                Detalles ›
              </Link>
              <Link href="/android" className="rounded-full bg-ok/15 px-3 py-1 text-[14px] font-semibold text-ok hover:bg-ok/25">
                APK Android ›
              </Link>
            </div>
          </div>
          <NotificationBell initial={notifs} />
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            router.push(q.trim() ? `/game?q=${encodeURIComponent(q.trim())}` : "/game");
          }}
          className="relative mt-5 flex gap-2"
        >
          <label className="flex min-w-0 flex-1 items-center gap-3 rounded-full bg-surface-2 px-4 py-3">
            <Search size={18} className="shrink-0 text-ink-3" />
            <input
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Search: lag, heat, aim…"
              className="w-full bg-transparent text-[15px] text-ink outline-none placeholder:text-ink-3"
            />
          </label>
          <button type="submit" className="rounded-full bg-accent-faint px-5 text-[15px] font-semibold text-accent-soft hover:bg-accent/30">
            All
          </button>
        </form>

        <div className="relative mt-3 flex flex-wrap gap-2">
          <NavChip href="/game" active icon={<Gamepad2 size={16} />}>Games &amp; engine</NavChip>
          <NavChip href="/system#rendimiento" icon={<Zap size={16} />}>Performance</NavChip>
          <NavChip href="/system#pantalla" icon={<Monitor size={16} />}>Screen &amp; image</NavChip>
          <NavChip href="/system#tactil" icon={<Crosshair size={16} />}>Touch &amp; aim</NavChip>
          <NavChip href="/modules#sonido" icon={<Volume2 size={16} />}>Sound</NavChip>
          <NavChip href="/hugo" icon={<Sparkles size={16} />}>Hugo</NavChip>
        </div>
      </header>

      <div className="mt-5">
        <DeviceCard />
        <ConnectionCard device={device} />
      </div>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Mis juegos</h2>
      <Card className="animate-rise stagger-1 p-4">
        <div className="flex items-start justify-between gap-3">
          <p className="text-[17px] font-bold leading-snug">Toca para jugar · mantén para detalles</p>
          <Link
            href="/game?add=1"
            className="flex shrink-0 items-center gap-1 rounded-full border border-accent-soft/60 px-4 py-2 text-[15px] font-semibold text-accent-soft hover:bg-accent-faint"
          >
            <Plus size={16} /> Añadir
          </Link>
        </div>
        <div className="mt-4 grid grid-cols-3 gap-3">
          {games.slice(0, 6).map((g) => {
            const Icon = GENRE_ICON[g.genre] ?? Target;
            return (
              <button
                key={g.id}
                type="button"
                onClick={() => openGame(g)}
                onPointerDown={() => startPress(g)}
                onPointerUp={cancelPress}
                onPointerLeave={cancelPress}
                onContextMenu={(e) => e.preventDefault()}
                className="rounded-3xl border border-accent-soft/30 bg-black/20 p-2 text-left transition-transform duration-150 hover:border-accent-soft/60 active:scale-[0.97]"
              >
                <div className="relative aspect-square overflow-hidden rounded-2xl" style={{ background: g.color }}>
                  {g.image ? (
                    <img src={g.image} alt="" className="h-full w-full object-cover" />
                  ) : (
                    <div className="grid h-full w-full place-items-center text-4xl font-black text-white/80">{g.name[0]}</div>
                  )}
                  <span className="absolute bottom-1.5 right-1.5 grid h-8 w-8 place-items-center rounded-full bg-black/60 text-white">
                    <Play size={14} />
                  </span>
                </div>
                <p className="mt-2 truncate px-1 text-[15px] font-semibold">{g.name}</p>
                <div className="mt-1 flex items-center gap-1.5 px-1 text-[11px] text-ink-3">
                  <Icon size={12} className="text-accent-soft" />
                  <span className="truncate">{GENRE_LABEL[g.genre] ?? g.genre}</span>
                  <span>·</span>
                  <span className="truncate">{fluidityLabel(g)}</span>
                </div>
              </button>
            );
          })}
        </div>
      </Card>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Motor inteligente</h2>
      <Card className="animate-rise stagger-2 p-4">
        <div className="flex items-center gap-4">
          <span className="grid h-14 w-14 shrink-0 place-items-center rounded-full bg-accent-faint text-accent-soft">
            <Target size={24} />
          </span>
          <div className="min-w-0 flex-1">
            <p className="text-[18px] font-bold">Detección Automática</p>
            <Badge tone={autoDetect ? "ok" : "muted"}>{autoDetect ? "Activo" : "Inactivo"}</Badge>
            <p className="mt-1 text-[14px] leading-snug text-ink-2">Potencia juegos abiertos desde cualquier lugar</p>
            <Link href="/modules#ia" className="mt-1 inline-block text-[14px] font-semibold text-accent-soft">
              Learn more ›
            </Link>
          </div>
          <Toggle checked={autoDetect} onChange={toggleAuto} label="Detección automática" />
        </div>
      </Card>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Ready profiles</h2>
      <div className="grid grid-cols-3 gap-3">
        {PROFILES.map((p) => {
          const Icon = p.id === "battery" ? Battery : p.id === "balance" ? Scale : Moon;
          const active = profile === p.id;
          return (
            <button
              key={p.id}
              type="button"
              onClick={() => chooseProfile(p.id)}
              aria-pressed={active}
              className={`rounded-3xl border p-4 text-left transition-all duration-200 ${
                active ? "border-accent-soft bg-accent-faint" : "border-white/[0.04] bg-surface hover:bg-surface-2"
              }`}
            >
              <Icon size={22} className="text-accent-soft" />
              <p className="mt-3 text-[19px] font-bold">{p.label}</p>
              <p className="min-h-[40px] text-[13px] leading-snug text-ink-2">{p.desc}</p>
              <div className="mt-3 flex flex-col gap-2 text-[12px] text-ink-3">
                <span className="flex items-center justify-between gap-2">
                  FPS <Dots level={p.fps} />
                </span>
                <span className="flex items-center justify-between gap-2">
                  Batería <Dots level={p.batt} />
                </span>
                <span className="flex items-center justify-between gap-2">
                  Frío <Dots level={p.cool} />
                </span>
              </div>
            </button>
          );
        })}
      </div>
      <Card className="animate-rise stagger-3 mt-3 p-4 text-[15px] font-semibold leading-snug">
        {profile === "custom"
          ? "Personalizado: ajustaste funciones tú mismo. Toca un perfil arriba para volver a uno listo."
          : `Perfil activo: ${PROFILES.find((p) => p.id === profile)?.label ?? profile}. Cambia cualquier función y pasará a Personalizado.`}
      </Card>

      <h2 className="mb-3 mt-7 text-[19px] font-semibold text-ink-2">Favoritos</h2>
      <Card className="animate-rise stagger-4 p-4">
        {favTweaks.length === 0 ? (
          <p className="flex items-start gap-3 text-[16px] leading-snug text-ink-3">
            <Star size={18} className="mt-0.5 shrink-0" />
            Mantén pulsada una tarjeta y toca ☆ para fijarla aquí.
          </p>
        ) : (
          <ul className="flex flex-col gap-2">
            {favTweaks.map((t) => (
              <li key={t.id} className="flex items-center gap-3 rounded-2xl bg-black/25 px-3 py-2">
                <ShieldCheck size={18} className="text-accent-soft" />
                <span className="flex-1 text-[15px] font-medium">{t.name}</span>
                <button type="button" onClick={() => toggleFav(t.id)} aria-label={`Quitar ${t.name} de favoritos`} className="text-accent-soft">
                  <Star size={16} fill="currentColor" />
                </button>
              </li>
            ))}
          </ul>
        )}
      </Card>

      <p className="mt-8 text-center text-[13px] text-ink-3">{BRAND.name} {BRAND.version} · {BRAND.bridge} · {BRAND.copilot} local</p>

      <Sheet open={details !== null} onClose={() => setDetails(null)} title={details?.name ?? "Juego"}>
        {details && (
          <>
            <p className="text-[14px] text-ink-2">
              {GENRE_LABEL[details.genre] ?? details.genre} · {details.packageName}
            </p>
            <div className="mt-3 flex flex-wrap gap-2">
              <Badge tone="accent">Fluidez: {details.config && details.config.fluidity !== "off" ? FLUIDITY.find((f) => f.id === details.config?.fluidity)?.label : "Apagada"}</Badge>
              <Badge tone={details.memory && Object.keys(details.memory.best).length ? "ok" : "muted"}>
                {details.memory && Object.keys(details.memory.best).length ? "IA aprendió" : "IA sin datos"}
              </Badge>
              {details.stats && <Badge tone="muted">{Math.round(details.stats.avg)} FPS media</Badge>}
            </div>
            <div className="mt-4 flex flex-col gap-2">
              <Link href={`/play/${details.id}`} className="rounded-full bg-accent py-3 text-center font-semibold text-white">
                ▶ Jugar ahora
              </Link>
              <Link href={`/game/${details.id}`} className="rounded-full bg-surface-2 py-3 text-center font-semibold text-ink">
                Abrir configuración
              </Link>
              {details.custom && (
                <button
                  type="button"
                  onClick={async () => {
                    await fetch(`/api/games?id=${details.id}`, { method: "DELETE" });
                    setDetails(null);
                    notifyChanged();
                    router.refresh();
                    toast.push(`${details.name} quitado`, "info");
                  }}
                  className="rounded-full bg-bad/15 py-3 text-center font-semibold text-bad"
                >
                  Quitar de mis juegos
                </button>
              )}
            </div>
          </>
        )}
      </Sheet>
    </>
  );
}
