"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import {
  Box,
  Boxes,
  Brain,
  ChevronDown,
  Crosshair,
  Flag,
  Gamepad2,
  Play,
  Puzzle,
  RefreshCw,
  Rocket,
  Sparkles,
  Swords,
  Target,
  Trash2,
  Wrench,
  Zap,
  type LucideIcon,
} from "lucide-react";
import { BRAND } from "@/lib/brand";
import { AI_MODES, DPI_OPTIONS, FLUIDITY, FPS_OPTIONS, GAME_MODES, GENRES, MODULES, PROFILE_PACK, RENDERERS } from "@/lib/catalog";
import { describeAi, describeFluidity } from "@/lib/ai";
import type { GameConfigData, GameMeta, MemoryData, SessionData, StatsData } from "@/lib/types";
import { AnimatedNumber, Badge, Btn, Card, Kv, Reveal, SectionTitle, Segmented, Sheet, Toggle } from "./ui";
import { AiSheet, type AiPatch } from "./ai-sheet";
import { useToast } from "./toast";
import { browserNotify, notifyChanged } from "@/lib/client-notify";

const GENRE_ICON: Record<string, LucideIcon> = { fps: Target, battle: Rocket, sandbox: Boxes, moba: Swords, racing: Flag };

export function GameConfigView({
  game,
  config: initial,
  memory,
  stats,
  recent,
}: {
  game: GameMeta;
  config: GameConfigData;
  memory: MemoryData | null;
  stats: StatsData;
  recent: SessionData[];
}) {
  const router = useRouter();
  const toast = useToast();
  const [config, setConfig] = useState(initial);
  const [genreOpen, setGenreOpen] = useState(false);
  const [packOpen, setPackOpen] = useState(false);
  const [pluginsOpen, setPluginsOpen] = useState(false);
  const [aiOpen, setAiOpen] = useState(false);
  const [aiSection, setAiSection] = useState(true);
  const [busy, setBusy] = useState<string | null>(null);

  const save = async (patch: Partial<GameConfigData>) => {
    setConfig((c) => ({ ...c, ...patch }));
    const r = await fetch(`/api/config/${game.id}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(patch),
    });
    const j = await r.json();
    if (j.ok) setConfig(j.config);
    else toast.push(j.error ?? "No se pudo guardar", "warning");
    notifyChanged();
    return Boolean(j.ok);
  };

  const setFluidity = async (id: string) => {
    if (await save({ fluidity: id })) toast.push(`Fluidez: ${describeFluidity(id).label}`, "success");
  };
  const setAi = async (id: string) => {
    if (await save({ aiMode: id })) toast.push(`Copiloto IA: ${describeAi(id).label}`, "success");
  };
  const setDpi = (v: number) => void save({ dpi: Math.max(0, Math.min(400, Math.round(v / 10) * 10)) });
  const action = async (name: string, label: string, onDone?: (data: { applied?: string[]; fixes?: string[] }) => void) => {
    setBusy(name);
    try {
      const r = await fetch(`/api/config/${game.id}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ action: name }),
      });
      const j = await r.json();
      if (j.ok) {
        if (j.config) setConfig(j.config);
        const count = j.applied?.length ?? j.fixes?.length ?? 0;
        toast.push(count ? `${label}: ${count} cambios aplicados` : label, "success");
        await browserNotify(label, j.applied ? j.applied.slice(0, 3).join(" · ") : j.fixes ? "Verificaciones de autorreparación ejecutadas." : "Listo.");
        notifyChanged();
        onDone?.(j);
      } else {
        toast.push(j.error ?? `No se pudo: ${label}`, "warning");
      }
    } finally {
      setBusy(null);
    }
  };

  const resetLearning = async () => {
    setBusy("learning");
    const r = await fetch(`/api/ai/${game.id}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ action: "reset" }),
    });
    const j = await r.json();
    setBusy(null);
    if (j.ok) {
      toast.push("Aprendizaje reiniciado", "success");
      notifyChanged();
      router.refresh();
    }
  };

  const repair = async () => {
    setBusy("repair");
    const r = await fetch(`/api/config/${game.id}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ action: "repair" }),
    });
    const j = await r.json();
    setBusy(null);
    if (j.ok) {
      toast.push(`Autorreparación: ${j.fixes.length} ajustes corregidos`, "success");
      notifyChanged();
      void browserNotify("Autorreparación completada", j.fixes.join(". "));
    }
  };
  const verify = async () => {
    setBusy("verify");
    const r = await fetch("/api/verify");
    const j = await r.json();
    setBusy(null);
    toast.push(j.ok ? `Verificación OK · ${j.devices.length} dispositivo(s) por ADB` : j.reason, j.ok ? "success" : "warning");
  };
  const restart = () => {
    setBusy("restart");
    window.setTimeout(() => {
      setBusy(null);
      toast.push(`${game.name} reiniciado con Fluidez ${describeFluidity(config.fluidity).label}`, "success");
    }, 900);
  };
  const applyAi = async (patch: AiPatch) => {
    await save({ fluidity: patch.fluidity, dpi: patch.dpi, mode: patch.mode, renderer: patch.renderer } as Partial<GameConfigData>);
    setAiOpen(false);
    toast.push("Sugerencia de la IA aplicada", "success");
  };

  const learned = memory && Object.keys(memory.best).length > 0;
  const GenreIcon = GENRE_ICON[game.genre] ?? Gamepad2;
  const pack = config.profilePack ?? [];
  const fluid = describeFluidity(config.fluidity);
  const plugins = config.plugins ?? [];

  return (
    <div className="relative min-h-dvh pb-32">
      <div aria-hidden className="bg-dots pointer-events-none absolute inset-x-0 top-0 h-44 opacity-70" />
      <header className="relative mx-auto w-full max-w-[560px] px-4 pt-4">
        <h1 className="text-[32px] font-extrabold leading-none tracking-tight text-white/35">ARGENTUM</h1>
        <p className="mt-1 flex items-center gap-2 text-[16px] font-semibold text-accent-soft">
          <GenreIcon size={16} /> {game.name} <span className="text-ink-3">· {game.packageName}</span>
        </p>
      </header>

      <main className="relative mx-auto mt-4 w-full max-w-[560px] rounded-t-[1.75rem] bg-surface px-4 pt-6">
        <SectionTitle icon={<Gamepad2 size={18} />}>Perfil por género</SectionTitle>
        <Card className="animate-rise stagger-1 p-4">
          <Kv
            label="Género"
            value={
              <span className="flex items-center gap-2">
                <GenreIcon size={16} className="text-accent-soft" />
                {GENRES.find((g) => g.id === (config.genreProfile === "auto" ? game.genre : config.genreProfile))?.label ?? game.genre} ·{" "}
                {config.genreProfile === "auto" ? "Auto" : "Manual"}
              </span>
            }
          />
          <Kv label="Paquete" value={`${pack.length} de ${PROFILE_PACK.length} activos`} />
          <div className="mt-3 flex gap-2">
            <Btn variant="outline" className="flex-1" onClick={() => setGenreOpen(true)}>
              Cambiar género
            </Btn>
            <Btn variant="outline" className="flex-1" onClick={() => setPackOpen(true)}>
              Editar paquete
            </Btn>
          </div>
        </Card>

        <SectionTitle icon={<Zap size={18} />}>Fluidez</SectionTitle>
        <Card className="animate-rise stagger-2 p-4">
          <p className="text-[17px] font-bold">{fluid.label} en este juego</p>
          <Segmented className="mt-3" options={FLUIDITY.map((f) => ({ id: f.id, label: f.label }))} value={config.fluidity} onChange={setFluidity} />
          <p className="mt-3 text-[16px] leading-relaxed text-ink-2">{fluid.desc}</p>
          <p className="mt-2 text-[15px] text-ink-3">
            {stats
              ? `${stats.count} partidas medidas: ${Math.round(stats.avgFps)} FPS · 1% low ${Math.round(stats.low1)} · ${Math.round(stats.jank / stats.count)} tirones por partida`
              : "Ninguna partida medida aún."}
          </p>
        </Card>

        <SectionTitle icon={<Puzzle size={18} />}>Plugins de la partida</SectionTitle>
        <Card className="animate-rise stagger-3 p-4">
          <p className="text-[15px] leading-relaxed text-ink-2">
            Elige plugins de ARGENTUM para este juego: los apagados se activan al empezar la partida y se apagan al terminar.
          </p>
          <p className="mt-3 text-[16px] text-ink-2">
            {plugins.length ? plugins.map((id) => MODULES.find((m) => m.id === id)?.name).join(" · ") : "Ningún plugin elegido"}
          </p>
          <Btn variant="primary" className="mt-3 w-full" onClick={() => setPluginsOpen(true)}>
            Elegir plugins
          </Btn>
        </Card>

        <button
          type="button"
          onClick={() => setAiSection((v) => !v)}
          aria-expanded={aiSection}
          className="mt-5 flex w-full items-center gap-3 rounded-[1.5rem] bg-black/30 px-4 py-4 text-left transition-colors hover:bg-black/40"
        >
          <Brain className="text-accent-soft" size={20} />
          <span className="flex-1 text-[17px] font-semibold text-accent-soft">Hugo en este juego</span>
          <ChevronDown className={`text-ink-2 transition-transform duration-200 ${aiSection ? "" : "-rotate-90"}`} />
        </button>
        {aiSection && (
          <div className="mt-3 rounded-[1.5rem] bg-black/20 p-4">
            <p className="text-[16px] font-semibold text-accent-soft">Copiloto IA</p>
            <Segmented className="mt-3" options={AI_MODES.map((m) => ({ id: m.id, label: m.label }))} value={config.aiMode} onChange={setAi} />
            <p className="mt-3 text-[15px] leading-relaxed text-ink-2">{describeAi(config.aiMode).desc}</p>
            <p className="mt-2 text-[15px] leading-relaxed">
              {learned && memory ? (
                <>
                  Aprendido hasta ahora: <span className="text-ok">{memory.note}</span> ({memory.attempts} intentos).
                </>
              ) : (
                "Aún no aprendió nada en este juego. Elige Aprender y juega algunas partidas."
              )}
            </p>
            <Btn variant="soft" className="mt-3 w-full" onClick={repair} disabled={busy === "repair"}>
              <Wrench size={16} /> {busy === "repair" ? "Corrigiendo…" : "Corregir"}
            </Btn>
            <p className="mt-2 text-[14px] leading-relaxed text-ink-3">
              Ejecuta las verificaciones de Autorreparación que ARGENTUM conoce: Hz que quedaron fijos, No molestar y animaciones que quedaron atrás, restricciones de apps (standby) que el sistema deshizo. Nada más.
            </p>
            <Btn variant="ghost" className="mt-2 w-full" onClick={() => setAiOpen(true)}>
              <Sparkles size={16} /> Hablar con la IA
            </Btn>
          </div>
        )}

        <Reveal>
          <SectionTitle icon={<Zap size={18} />}>Acciones rápidas</SectionTitle>
          <div className="grid grid-cols-3 gap-2">
            <Btn variant="soft" className="flex-col !rounded-3xl py-4 text-[13px]" onClick={() => action("optimize", `${game.name} optimizado`)} disabled={busy === "optimize"}>
              <Zap size={18} className="text-accent-soft" /> {busy === "optimize" ? "Optimizando…" : "Optimizar ya"}
            </Btn>
            <Btn variant="ghost" className="flex-col !rounded-3xl py-4 text-[13px]" onClick={resetLearning} disabled={busy === "learning"}>
              <RefreshCw size={18} /> {busy === "learning" ? "Reiniciando…" : "Reiniciar aprendizaje"}
            </Btn>
            <Btn variant="ghost" className="flex-col !rounded-3xl py-4 text-[13px]" onClick={() => action("reset", "Ajustes quitados")} disabled={busy === "reset"}>
              <Trash2 size={18} /> Quitar
            </Btn>
          </div>
          <p className="mt-2 text-[13px] leading-snug text-ink-3">Optimizar aplica Fluidez Fluido, plugins por género, Modo Rendimiento y ajustes del sistema. Quitar devuelve el juego a sus valores predeterminados.</p>
        </Reveal>

        <SectionTitle icon={<Crosshair size={18} />}>Mira Adaptativa</SectionTitle>
        <Card className="animate-rise stagger-4 p-4">
          <p className="text-[15px] leading-relaxed text-ink-2">
            DPI pequeño solo mientras este juego está en pantalla: 100, 200 o 300. Todo en el juego se achica, ves más y el mismo deslizamiento apunta con más precisión. Vuelve al salir.
          </p>
          <p className="mt-3 text-[16px] font-semibold text-accent-soft">{config.dpi ? `Mira ${config.dpi} DPI` : "Mira normal"} en este juego</p>
          <Segmented
            className="mt-3"
            options={DPI_OPTIONS.map((d) => ({ id: String(d), label: d === 0 ? "Apagada" : String(d) }))}
            value={config.dpi === 0 ? "0" : config.dpi >= 300 ? "300" : config.dpi >= 200 ? "200" : "100"}
            onChange={(id) => setDpi(Number(id))}
          />
          <div className="mt-3 flex items-center justify-between rounded-2xl bg-black/30 px-5 py-3">
            <button type="button" onClick={() => setDpi(config.dpi <= 100 ? 0 : config.dpi - 10)} className="text-[18px] font-bold text-accent-soft">
              −10
            </button>
            <span className="text-[16px] font-semibold">Ajuste fino</span>
            <button type="button" onClick={() => setDpi(config.dpi === 0 ? 100 : config.dpi + 10)} className="text-[18px] font-bold text-accent-soft">
              +10
            </button>
          </div>
          <p className="mt-2 text-[14px] leading-relaxed text-ink-3">
            Pasos de 10 DPI entre 100 y 400. Menor = interfaz más pequeña y mira más fina. El juego ya abre con él si lo inicias desde ARGENTUM, así no se traba.
          </p>
        </Card>

        <SectionTitle icon={<Box size={18} />}>Renderizador del juego</SectionTitle>
        <Card className="animate-rise stagger-5 p-4">
          <p className="text-[15px] leading-relaxed text-ink-2">Qué driver gráfico carga Android para este juego, definido antes de abrirlo.</p>
          <div className="mt-3 rounded-2xl bg-black/30 p-4">
            <div className="flex items-center justify-between">
              <span className="text-ink-3">Renderizador</span>
              <Badge tone="ok">{RENDERERS.find((r) => r.id === config.renderer)?.label.split(" ")[0] ?? "Predet."}</Badge>
            </div>
            <p className="mt-1 text-[17px] font-semibold">{RENDERERS.find((r) => r.id === config.renderer)?.detail}</p>
          </div>
          <div className="mt-3 flex flex-col gap-2">
            {RENDERERS.map((r) => (
              <button
                key={r.id}
                type="button"
                onClick={() => void save({ renderer: r.id })}
                aria-pressed={config.renderer === r.id}
                className={`rounded-2xl border px-4 py-3 text-left text-[15px] font-semibold transition-colors ${
                  config.renderer === r.id ? "border-accent-soft bg-accent-faint text-accent-soft" : "border-white/5 bg-black/20 text-ink-2 hover:bg-black/30"
                }`}
              >
                {r.label}
              </button>
            ))}
          </div>
          <p className="mt-2 text-[13px] leading-relaxed text-ink-3">
            ANGLE y Driver actualizado se verifican con Shizuku / ADB conectados. Si no están disponibles en tu teléfono, ARGENTUM se queda con Predet.
          </p>
        </Card>

        <SectionTitle icon={<Target size={18} />}>Resolución y FPS</SectionTitle>
        <Card className="animate-rise stagger-6 p-4">
          <button
            type="button"
            onClick={() => void save({ fixedRes: !config.fixedRes })}
            className={`w-full rounded-2xl border px-4 py-3 text-center text-[16px] font-semibold transition-colors ${
              config.fixedRes ? "border-accent-soft bg-accent-faint text-accent-soft" : "border-white/10 bg-black/20 text-ink-2"
            }`}
          >
            Fijar resolución: {config.fixedRes ? "Activado" : "Desactivado"}
          </button>
          <p className="mt-2 text-[14px] leading-relaxed text-ink-2">
            {config.fixedRes
              ? `Activado: nada automático (calor, batería baja, Hugo, guardia de tirones) cambia la resolución de este juego. ARGENTUM aplica exactamente tu valor cada vez que abre el juego, así la sensibilidad no cambia.`
              : "Desactivado: la resolución cambia sola según calor y batería."}
          </p>
          {config.fixedRes && (
            <div className="mt-3">
              <div className="flex items-center justify-between text-[14px] text-ink-2">
                <span>Render al {config.resScale} % de los píxeles por lado</span>
                <span className="tabular font-semibold text-ink"><AnimatedNumber value={config.resScale} /> %</span>
              </div>
              <input
                type="range"
                min={50}
                max={100}
                step={5}
                value={config.resScale}
                onChange={(e) => setConfig((c) => ({ ...c, resScale: Number(e.target.value) }))}
                onMouseUp={() => void save({ resScale: config.resScale })}
                onTouchEnd={() => void save({ resScale: config.resScale })}
                className="mt-2 w-full accent-[#a855f7]"
              />
            </div>
          )}

          <p className="mt-4 text-[16px] font-semibold text-accent-soft">Modo de juego</p>
          <Segmented className="mt-2" options={GAME_MODES} value={config.mode} onChange={(id) => void save({ mode: id })} />

          <p className="mt-4 text-[16px] font-semibold text-accent-soft">FPS de este juego</p>
          <Segmented
            className="mt-2"
            options={FPS_OPTIONS.map((f) => ({ id: String(f), label: f === 0 ? "Predet." : String(f) }))}
            value={String(config.fpsCap)}
            onChange={(id) => void save({ fpsCap: Number(id) })}
          />
          <p className="mt-2 text-[13px] text-ink-3">Predet. usa el límite de la Fluidez ({fluid.cap || "sin límite"} FPS). Juega una partida en Nativa y otra en el valor elegido para ver la diferencia.</p>

          <Btn variant="soft" className="mt-3 w-full" onClick={verify} disabled={busy === "verify"}>
            <RefreshCw size={16} /> {busy === "verify" ? "Verificando…" : "Verificar ahora"}
          </Btn>
          <Btn variant="primary" className="mt-2 w-full" onClick={restart} disabled={busy === "restart"}>
            {busy === "restart" ? "Reiniciando…" : "Reiniciar juego para aplicar"}
          </Btn>
        </Card>

        {recent.length > 0 && (
          <>
            <SectionTitle icon={<Sparkles size={18} />}>Últimas partidas</SectionTitle>
            <Card className="animate-rise stagger-1 p-4">
              {recent.map((s) => (
                <div key={s.id} className="flex items-center justify-between border-b border-white/5 py-2 text-[14px] last:border-0">
                  <span className="text-ink-2">
                    {describeFluidity(s.fluidity).label}
                    {s.tweak ? ` · prueba ${s.tweak}` : ""}
                  </span>
                  <span className="tabular text-ink">
                    {Math.round(s.avgFps)} FPS · 1% {Math.round(s.low1)}
                  </span>
                </div>
              ))}
            </Card>
          </>
        )}

        <p className="mt-6 text-center text-[13px] text-ink-3">Juega una partida y verás aquí todo lo que ARGENTUM ajustó.</p>
      </main>

      <div className="fixed inset-x-0 bottom-0 z-40 border-t border-white/5 bg-bg/90 backdrop-blur">
        <div className="mx-auto flex max-w-[560px] gap-3 px-4 py-4 pb-[calc(1rem+env(safe-area-inset-bottom))]">
          <Btn variant="ghost" className="flex-1 py-4 text-[17px]" onClick={() => router.push("/game")}>
            Cancelar
          </Btn>
          <Btn variant="primary" className="flex-[1.4] py-4 text-[17px]" onClick={() => router.push(`/play/${game.id}`)}>
            <Play size={18} fill="currentColor" /> Jugar
          </Btn>
        </div>
      </div>

      <Sheet open={genreOpen} onClose={() => setGenreOpen(false)} title="Género del perfil">
        <div className="flex flex-col gap-2">
          <button
            type="button"
            onClick={() => {
              void save({ genreProfile: "auto" });
              setGenreOpen(false);
            }}
            className={`rounded-2xl px-4 py-3 text-left text-[15px] font-semibold ${config.genreProfile === "auto" ? "bg-accent text-white" : "bg-surface-2 text-ink-2"}`}
          >
            Auto · {GENRES.find((g) => g.id === game.genre)?.label}
          </button>
          {GENRES.map((g) => {
            const Icon = GENRE_ICON[g.id] ?? Gamepad2;
            return (
              <button
                key={g.id}
                type="button"
                onClick={() => {
                  void save({ genreProfile: g.id });
                  setGenreOpen(false);
                }}
                className={`flex items-center gap-2 rounded-2xl px-4 py-3 text-left text-[15px] font-semibold ${config.genreProfile === g.id ? "bg-accent text-white" : "bg-surface-2 text-ink-2"}`}
              >
                <Icon size={16} /> {g.label}
              </button>
            );
          })}
        </div>
      </Sheet>

      <Sheet open={packOpen} onClose={() => setPackOpen(false)} title={`Paquete · ${pack.length} de ${PROFILE_PACK.length} activos`}>
        <div className="flex gap-2">
          <Btn variant="soft" className="flex-1 py-2 text-[13px]" onClick={() => void save({ profilePack: [...PROFILE_PACK] })}>
            Activar todos
          </Btn>
          <Btn variant="ghost" className="flex-1 py-2 text-[13px]" onClick={() => void save({ profilePack: [] })}>
            Ninguno
          </Btn>
        </div>
        <ul className="mt-3 flex flex-col gap-1">
          {PROFILE_PACK.map((p) => {
            const on = pack.includes(p);
            return (
              <li key={p}>
                <button
                  type="button"
                  onClick={() => void save({ profilePack: on ? pack.filter((x) => x !== p) : [...pack, p] })}
                  className="flex w-full items-center justify-between rounded-xl px-3 py-2 text-left text-[14px] hover:bg-surface-2"
                >
                  <span className={on ? "text-ink" : "text-ink-3"}>{p}</span>
                  <Toggle checked={on} onChange={() => void save({ profilePack: on ? pack.filter((x) => x !== p) : [...pack, p] })} label={p} />
                </button>
              </li>
            );
          })}
        </ul>
      </Sheet>

      <Sheet open={pluginsOpen} onClose={() => setPluginsOpen(false)} title="Plugins de la partida">
        <p className="mb-3 text-[14px] text-ink-2">Se activan al empezar la partida y se apagan al terminar.</p>
        <ul className="flex flex-col gap-2">
          {MODULES.filter((m) => m.group === "partida").map((m) => {
            const on = plugins.includes(m.id);
            return (
              <li key={m.id}>
                <button
                  type="button"
                  onClick={() => void save({ plugins: on ? plugins.filter((x) => x !== m.id) : [...plugins, m.id] })}
                  className={`flex w-full items-center gap-3 rounded-2xl p-3 text-left transition-colors ${on ? "bg-accent-faint" : "bg-surface-2"}`}
                >
                  <span className="min-w-0 flex-1">
                    <span className="block text-[15px] font-semibold">{m.name}</span>
                    <span className="block text-[12px] text-ink-2">{m.desc}</span>
                  </span>
                  <Toggle checked={on} onChange={() => void save({ plugins: on ? plugins.filter((x) => x !== m.id) : [...plugins, m.id] })} label={m.name} />
                </button>
              </li>
            );
          })}
        </ul>
      </Sheet>

      <AiSheet open={aiOpen} onClose={() => setAiOpen(false)} gameName={game.name} memory={memory} stats={stats} onApply={applyAi} />
    </div>
  );
}
