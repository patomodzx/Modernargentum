"use client";

import { useRef, useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { Boxes, Flag, Gamepad2, Play, Plus, Rocket, Search, Swords, Target, type LucideIcon } from "lucide-react";
import { Badge, Card, Sheet } from "./ui";
import { NotificationBell } from "./notification-bell";
import { useToast } from "./toast";
import { notifyChanged } from "@/lib/client-notify";
import { FLUIDITY, GENRES, TWEAKS } from "@/lib/catalog";
import type { GameCardData } from "@/lib/types";

const GENRE_ICON: Record<string, LucideIcon> = { fps: Target, battle: Rocket, sandbox: Boxes, moba: Swords, racing: Flag };

export function GameListView({ games, initialQ, openAdd }: { games: GameCardData[]; initialQ: string; openAdd: boolean }) {
  const router = useRouter();
  const toast = useToast();
  const [q, setQ] = useState(initialQ);
  const [genre, setGenre] = useState("all");
  const [addOpen, setAddOpen] = useState(openAdd);
  const [details, setDetails] = useState<GameCardData | null>(null);
  const [form, setForm] = useState({ name: "", package: "", genre: "fps" });
  const [saving, setSaving] = useState(false);
  const pressTimer = useRef<number | null>(null);

  const list = games.filter(
    (g) =>
      (genre === "all" || g.genre === genre) &&
      (q.trim() === "" || g.name.toLowerCase().includes(q.trim().toLowerCase()) || g.packageName.includes(q.trim())),
  );

  const add = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const r = await fetch("/api/games", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(form),
      });
      const j = await r.json();
      if (j.ok) {
        toast.push(`${j.game.name} añadido a mis juegos`, "success");
        setAddOpen(false);
        setForm({ name: "", package: "", genre: "fps" });
        notifyChanged();
        router.refresh();
      } else {
        toast.push(j.error ?? "No se pudo añadir", "warning");
      }
    } finally {
      setSaving(false);
    }
  };

  const remove = async (g: GameCardData) => {
    await fetch(`/api/games?id=${g.id}`, { method: "DELETE" });
    setDetails(null);
    notifyChanged();
    router.refresh();
    toast.push(`${g.name} quitado`, "info");
  };

  return (
    <>
      <header className="relative flex items-start justify-between gap-3 pt-2">
        <div>
          <h1 className="text-[32px] font-extrabold leading-none tracking-tight">Biblioteca</h1>
          <p className="mt-2 text-[17px] text-ink-2">Mis juegos y catálogo</p>
        </div>
        <NotificationBell initial={[]} />
      </header>

      <label className="mt-5 flex items-center gap-3 rounded-full bg-surface-2 px-4 py-3">
        <Search size={18} className="shrink-0 text-ink-3" />
        <input
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder="Search: lag, heat, aim…"
          className="w-full bg-transparent text-[15px] text-ink outline-none placeholder:text-ink-3"
        />
      </label>

      <div className="mt-3 flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => setGenre("all")}
          className={`rounded-full px-4 py-2 text-[15px] font-semibold ${genre === "all" ? "bg-accent text-white" : "bg-surface-2 text-ink-2"}`}
        >
          Todos
        </button>
        {GENRES.map((g) => (
          <button
            key={g.id}
            type="button"
            onClick={() => setGenre(g.id)}
            className={`rounded-full px-4 py-2 text-[15px] font-semibold ${genre === g.id ? "bg-accent text-white" : "bg-surface-2 text-ink-2"}`}
          >
            {g.label}
          </button>
        ))}
      </div>

      <div className="mt-5 flex items-center justify-between">
        <p className="text-[14px] text-ink-3">
          {list.length} juego{list.length === 1 ? "" : "s"} · toca para configurar · mantén para detalles
        </p>
        <button
          type="button"
          onClick={() => setAddOpen(true)}
          className="flex items-center gap-1 rounded-full border border-accent-soft/60 px-4 py-2 text-[14px] font-semibold text-accent-soft hover:bg-accent-faint"
        >
          <Plus size={14} /> Añadir
        </button>
      </div>

      <div className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-3">
        {list.map((g) => {
          const Icon = GENRE_ICON[g.genre] ?? Gamepad2;
          const f = g.config?.fluidity;
          const learned = g.memory && Object.keys(g.memory.best).length > 0;
          return (
            <button
              key={g.id}
              type="button"
              onClick={() => router.push(`/game/${g.id}`)}
              onPointerDown={() => {
                pressTimer.current = window.setTimeout(() => setDetails(g), 550);
              }}
              onPointerUp={() => pressTimer.current && window.clearTimeout(pressTimer.current)}
              onPointerLeave={() => pressTimer.current && window.clearTimeout(pressTimer.current)}
              onContextMenu={(e) => e.preventDefault()}
              className="rounded-3xl border border-white/[0.04] bg-surface p-2 text-left transition-transform duration-150 hover:border-accent-soft/50 active:scale-[0.97]"
            >
              <div className="relative aspect-[4/5] overflow-hidden rounded-2xl" style={{ background: g.color }}>
                {g.image ? (
                  <img src={g.image} alt="" className="h-full w-full object-cover" />
                ) : (
                  <div className="grid h-full w-full place-items-center text-5xl font-black text-white/80">{g.name[0]}</div>
                )}
                <span className="absolute bottom-2 right-2 grid h-9 w-9 place-items-center rounded-full bg-black/60 text-white">
                  <Play size={15} />
                </span>
              </div>
              <p className="mt-2 truncate px-1 text-[15px] font-semibold">{g.name}</p>
              <div className="mt-1 flex items-center gap-1.5 px-1 text-[12px] text-ink-3">
                <Icon size={12} className="text-accent-soft" />
                <span className="truncate">{f && f !== "off" ? FLUIDITY.find((x) => x.id === f)?.label : "sin ajustes"}</span>
                {learned && <Badge tone="ok">IA</Badge>}
                {g.stats && <span className="tabular ml-auto">{Math.round(g.stats.avg)} FPS</span>}
              </div>
            </button>
          );
        })}
      </div>

      <Sheet open={addOpen} onClose={() => setAddOpen(false)} title="Añadir juego">
        <form onSubmit={add} className="flex flex-col gap-3">
          <label className="text-[13px] text-ink-3">
            Nombre
            <input
              required
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              placeholder="Ej. Real Racing 3"
              className="mt-1 w-full rounded-2xl bg-black/30 px-4 py-3 text-[15px] text-ink outline-none placeholder:text-ink-3"
            />
          </label>
          <label className="text-[13px] text-ink-3">
            Paquete (opcional)
            <input
              value={form.package}
              onChange={(e) => setForm({ ...form, package: e.target.value })}
              placeholder="com.ejemplo.juego"
              className="mt-1 w-full rounded-2xl bg-black/30 px-4 py-3 text-[15px] text-ink outline-none placeholder:text-ink-3"
            />
          </label>
          <p className="text-[13px] text-ink-3">Género</p>
          <div className="flex flex-wrap gap-2">
            {GENRES.map((g) => (
              <button
                key={g.id}
                type="button"
                onClick={() => setForm({ ...form, genre: g.id })}
                className={`rounded-full px-3 py-1.5 text-[13px] font-semibold ${form.genre === g.id ? "bg-accent text-white" : "bg-surface-2 text-ink-2"}`}
              >
                {g.label}
              </button>
            ))}
          </div>
          <button type="submit" disabled={saving} className="mt-2 rounded-full bg-accent py-3 font-semibold text-white disabled:opacity-50">
            {saving ? "Añadiendo…" : "Añadir a mis juegos"}
          </button>
        </form>
      </Sheet>

      <Sheet open={details !== null} onClose={() => setDetails(null)} title={details?.name ?? "Juego"}>
        {details && (
          <>
            <p className="text-[14px] text-ink-2">{details.packageName}</p>
            <div className="mt-3 rounded-2xl bg-black/25 p-3 text-[13px] leading-relaxed text-ink-2">
              <p>
                Fluidez: <b className="text-ink">{details.config?.fluidity && details.config.fluidity !== "off" ? FLUIDITY.find((f) => f.id === details.config?.fluidity)?.label : "Apagada"}</b>
              </p>
              <p>
                Copiloto IA: <b className="text-ink">{details.config?.aiMode === "learn" ? "Aprender" : details.config?.aiMode === "best" ? "Usar lo mejor" : "Apagado"}</b>
              </p>
              <p>
                Plugins de la partida: <b className="text-ink">{details.config?.plugins.length ?? 0}</b>
              </p>
              {details.stats && (
                <p>
                  Partidas medidas: <b className="text-ink">{details.stats.n}</b> · media <b className="text-ink">{Math.round(details.stats.avg)} FPS</b>
                </p>
              )}
            </div>
            <div className="mt-4 flex flex-col gap-2">
              <button type="button" onClick={() => router.push(`/play/${details.id}`)} className="rounded-full bg-accent py-3 text-center font-semibold text-white">
                ▶ Jugar ahora
              </button>
              <button type="button" onClick={() => router.push(`/game/${details.id}`)} className="rounded-full bg-surface-2 py-3 text-center font-semibold text-ink">
                Configurar antes de jugar
              </button>
              {details.custom && (
                <button type="button" onClick={() => remove(details)} className="rounded-full bg-bad/15 py-3 text-center font-semibold text-bad">
                  Quitar
                </button>
              )}
            </div>
            <p className="mt-3 text-[12px] text-ink-3">Sugerencia: para disparos activa {TWEAKS[0].name} y Termal Guard.</p>
          </>
        )}
      </Sheet>
    </>
  );
}
