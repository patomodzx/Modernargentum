"use client";

import { useState } from "react";
import Link from "next/link";
import { Brain, CheckCircle2, Puzzle, ShieldCheck, Sparkles } from "lucide-react";
import { IconFor } from "./icons";
import { Badge, Btn, Card, SectionTitle, Toggle } from "./ui";
import { NotificationBell } from "./notification-bell";
import { useToast } from "./toast";
import { browserNotify, notifyChanged } from "@/lib/client-notify";
import { MODULES, type ModuleDef } from "@/lib/catalog";
import { BRAND } from "@/lib/brand";
import type { GameCardData, ModuleData } from "@/lib/types";

export function ModulesView({ modules: initial, games }: { modules: ModuleData[]; games: GameCardData[] }) {
  const toast = useToast();
  const [state, setState] = useState<Record<string, boolean>>(Object.fromEntries(initial.map((m) => [m.id, m.enabled])));
  const toggle = async (m: ModuleDef, v: boolean) => {
    setState((s) => ({ ...s, [m.id]: v }));
    await fetch("/api/modules", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ id: m.id, enabled: v }),
    });
    notifyChanged();
    toast.push(`${m.name} ${v ? "activado" : "apagado"}`, v ? "success" : "info");
    if (v) void browserNotify(`${m.name} activado`, m.desc);
  };

  const learned = games.filter((g) => g.memory && Object.keys(g.memory.best).length > 0);
  const render = (group: "partida" | "sistema") =>
    MODULES.filter((m) => m.group === group).map((m) => {
      const Icon = IconFor(m.icon);
      const on = Boolean(state[m.id]);
      return (
        <div key={m.id} id={m.id === "audio_adrenaline" ? "sonido" : undefined} className="animate-rise pressable flex items-center gap-3 rounded-3xl border border-white/[0.04] bg-surface p-4 scroll-mt-4">
          <span className={`grid h-12 w-12 shrink-0 place-items-center rounded-full ${on ? "bg-accent text-white" : "bg-accent-faint text-accent-soft"}`}>
            <Icon size={22} />
          </span>
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2">
              <p className="text-[16px] font-semibold">{m.name}</p>
              <Badge tone={on ? "ok" : "muted"}>{on ? "Activo" : "Apagado"}</Badge>
            </div>
            <p className="text-[13px] leading-snug text-ink-2">{m.desc}</p>
          </div>
          <Toggle checked={on} onChange={(v) => toggle(m, v)} label={m.name} />
        </div>
      );
    });

  return (
    <>
      <header className="relative flex items-start justify-between gap-3 pt-2">
        <div>
          <h1 className="text-[32px] font-extrabold leading-none tracking-tight">Modules</h1>
          <p className="mt-2 text-[17px] text-ink-2">Plugins y motor inteligente</p>
        </div>
        <NotificationBell initial={[]} />
      </header>

      <SectionTitle icon={<Brain size={18} />} right={<Badge tone={learned.length ? "ok" : "muted"}>{learned.length} juegos aprendidos</Badge>}>{BRAND.ai}</SectionTitle>
      <Card id="ia" className="scroll-mt-4 p-4">
        <div className="flex items-center gap-3">
          <span className="grid h-12 w-12 shrink-0 place-items-center rounded-full bg-accent-faint text-accent-soft">
            <Sparkles size={22} />
          </span>
          <div className="min-w-0 flex-1">
            <p className="text-[17px] font-bold">Copiloto que aprende de tus partidas</p>
            <p className="text-[13px] text-ink-2">Con "Aprender" prueba un cambio seguro a la vez, mide 1% low, tirones y calor, y se queda con lo mejor.</p>
          </div>
        </div>
        <div className="mt-3 flex flex-col gap-2">
          {learned.length === 0 ? (
            <p className="rounded-2xl bg-black/25 p-3 text-[14px] text-ink-2">Ningún juego ha aprendido todavía. Abre un juego, elige "Aprender" y juega dos o tres partidas.</p>
          ) : (
            learned.map((g) => (
              <Link key={g.id} href={`/game/${g.id}`} className="flex items-center gap-3 rounded-2xl bg-black/25 p-3 hover:bg-black/40">
                <CheckCircle2 size={18} className="shrink-0 text-ok" />
                <span className="min-w-0 flex-1">
                  <span className="block text-[14px] font-semibold">{g.name}</span>
                  <span className="block truncate text-[12px] text-ink-2">{g.memory?.note}</span>
                </span>
              </Link>
            ))
          )}
        </div>
      </Card>

      <SectionTitle icon={<Puzzle size={18} />}>Plugins de la partida</SectionTitle>
      <p className="mb-3 text-[14px] leading-relaxed text-ink-2">
        Se activan al empezar la partida y se apagan al terminar. Elige cuáles lleva cada juego desde su configuración.
      </p>
      <div className="flex flex-col gap-3">{render("partida")}</div>

      <SectionTitle icon={<ShieldCheck size={18} />}>Sistema</SectionTitle>
      <div className="flex flex-col gap-3">{render("sistema")}</div>

      <Card className="animate-rise stagger-1 mt-6 p-4">
        <p className="text-[15px] font-semibold">Puente de comandos</p>
        <p className="mt-1 text-[13px] text-ink-2">Los plugins usan Shizuku y, si está emparejado, ADB por Wi-Fi. Verifica la conexión para asegurarte de que los comandos llegan.</p>
        <Link href="/pairing" className="mt-3 block rounded-full bg-accent-faint py-3 text-center text-[15px] font-semibold text-accent-soft">
          Conectar Shizuku / ADB ›
        </Link>
      </Card>
    </>
  );
}
