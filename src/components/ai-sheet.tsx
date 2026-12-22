"use client";

import { useState } from "react";
import { Send, Sparkles, Wand2 } from "lucide-react";
import { Badge, Btn, Sheet } from "./ui";
import { describeFluidity, recommend } from "@/lib/ai";
import { BRAND } from "@/lib/brand";
import type { MemoryData } from "@/lib/types";

export type AiPatch = { fluidity?: string; dpi?: number; mode?: string; renderer?: string };

type Msg = { role: "ai" | "user"; text: string; apply?: AiPatch };

export function AiSheet({
  open,
  onClose,
  gameName,
  memory,
  stats,
  onApply,
}: {
  open: boolean;
  onClose: () => void;
  gameName: string;
  memory: MemoryData | null;
  stats: { avgFps: number; low1: number; jank: number; count: number } | null;
  onApply: (patch: AiPatch) => void;
}) {
  const [messages, setMessages] = useState<Msg[]>([]);
  const [input, setInput] = useState("");
  const [thinking, setThinking] = useState(false);

  const answer = (q: string): Msg => {
    const l = q.toLowerCase();
    const rec = recommend(stats);
    if (/aprend|learn|memor|reinici/.test(l)) {
      if (memory && Object.keys(memory.best).length) {
        return {
          role: "ai",
          text: `En ${gameName} ya probé ${memory.attempts} cambio(s). Lo mejor hasta ahora: ${memory.note}. Con "Usar lo mejor" lo aplico en cada partida; con "Reiniciar aprendizaje" borro la memoria.`,
          apply: memory.best as AiPatch,
        };
      }
      return { role: "ai", text: `Todavía no aprendí nada en ${gameName}. Elige "Aprender" y juega algunas partidas: probaré un cambio seguro a la vez y mido 1% low, tirones y calor.` };
    }
    if (/tiron|jank|estabil|1%|low/.test(l)) {
      return {
        role: "ai",
        text: stats
          ? `Tus partidas: ${Math.round(stats.jank / Math.max(1, stats.count))} tirones por partida y 1% low de ${Math.round(stats.low1)} FPS. ${stats.low1 < 50 ? "Estabilizar Pantalla y Fluidez Equilibrado suelen subir el 1% low." : "El 1% low está sano: el problema no es la estabilidad."}`
          : "Sin lectura todavía: juega una partida con Fluidez activada y te diré dónde están los tirones.",
        apply: stats && stats.low1 < 50 ? { fluidity: "balanced" } : undefined,
      };
    }
    if (/calor|temper|bateria|calient/.test(l)) {
      return { role: "ai", text: `Para bajar calor sin perder respuesta: Fluidez Equilibrado (60 FPS) y Termal Guard activo. El juego se mide con temperatura estimada en cada partida; si la IA ve caídas, baja efectos al vuelo.`, apply: { fluidity: "balanced", mode: "battery" } };
    }
    if (/resol|dpi|mira|pantalla|hz/.test(l)) {
      return { role: "ai", text: "La Mira Adaptativa usa 100/200/300 DPI solo mientras el juego está en pantalla y vuelve al salir. Fijar resolución evita que el calor, la batería o la IA cambien la sensibilidad.", apply: { dpi: 200 } };
    }
    if (/recommend|recomien|mejor|perfil|fps|lag|caen|rinde|optimiza/.test(l)) {
      const f = stats && stats.avgFps < 55 ? "balanced" : stats && stats.avgFps >= 85 ? "max" : "smooth";
      return {
        role: "ai",
        text: `${rec.title}: ${rec.lines[0]} Mi sugerencia para ${gameName}: Fluidez ${describeFluidity(f).label}${stats && stats.low1 < 50 ? " y Mira 200 DPI" : ""}. También puedes tocar "Optimizar ya" para aplicar un paquete completo.`,
        apply: { fluidity: f, ...(stats && stats.low1 < 50 ? { dpi: 200 } : {}) },
      };
    }
    if (/shizuku|adb|notif|conect|permiso|emparej/.test(l)) {
      return { role: "ai", text: `Para que todo funcione: 1) Conecta Shizuku y toca Permitir. 2) Permite notificaciones (canal ${BRAND.channel}). 3) En Depuración por Wi-Fi introduce el código de 6 dígitos. 4) Toca "Conectar dispositivo" para el adb connect. 5) Verifica que adb devices muestre 1 dispositivo.` };
    }
    if (/plugin|m[oó]dulo|modulo/.test(l)) {
      return { role: "ai", text: "Los plugins de la partida se activan al empezar y se apagan al terminar. Para disparos: GPU Boost, Touch Boost y Termal Guard. Para mundos abiertos: CPU Boost y Apps en standby." };
    }
    return { role: "ai", text: `Puedo ayudarte con el rendimiento de ${gameName}. Pregúntame qué recomiendo, qué aprendí, por qué hay tirones, cómo va el calor o cómo conectar Shizuku y ADB.` };
  };

  const send = (text: string) => {
    const q = text.trim();
    if (!q || thinking) return;
    setMessages((m) => [...m, { role: "user", text: q }]);
    setInput("");
    setThinking(true);
    window.setTimeout(() => {
      setMessages((m) => [...m, answer(q)]);
      setThinking(false);
    }, 480);
  };

  const suggestions = ["¿Qué me recomiendas?", "¿Qué aprendiste?", "¿Por qué hay tirones?", "¿Cómo conecto Shizuku y ADB?"];

  return (
    <Sheet open={open} onClose={onClose} title={`${BRAND.ai} · ${gameName}`}>
      <div className="animate-rise mb-3 flex items-center gap-2 rounded-2xl bg-accent-faint p-3 text-[13px] text-accent-soft">
        <Sparkles size={16} className="animate-float" />
        {memory && Object.keys(memory.best).length ? `Aprendido: ${memory.note}` : "Sin lectura todavía: juega una partida con Aprender o Fluidez activada."}
      </div>
      <div className="flex flex-col gap-2">
        {messages.length === 0 && (
          <div className="grid grid-cols-2 gap-2">
            {suggestions.map((s, i) => (
              <button
                key={s}
                type="button"
                onClick={() => send(s)}
                className={`animate-rise stagger-${i + 1} pressable rounded-2xl bg-surface-2 px-3 py-2.5 text-left text-[13px] text-ink-2 hover:bg-surface-3 hover:text-ink`}
              >
                {s}
              </button>
            ))}
          </div>
        )}
        {messages.map((m, i) => (
          <div key={i} className={`animate-rise flex ${m.role === "user" ? "justify-end" : "justify-start"}`}>
            <div className={`max-w-[88%] rounded-2xl p-3 text-[14px] leading-relaxed ${m.role === "user" ? "bg-accent text-white" : "bg-surface-2 text-ink"}`}>
              {m.text}
              {m.apply && (
                <Btn variant="soft" className="mt-2 w-full py-2 text-[13px]" onClick={() => onApply(m.apply as AiPatch)}>
                  <Wand2 size={14} /> Aplicar sugerencia
                </Btn>
              )}
            </div>
          </div>
        ))}
        {thinking && (
          <div className="animate-pop flex w-fit items-end gap-1 rounded-2xl bg-surface-2 px-4 py-3">
            {[0, 1, 2].map((i) => (
              <span key={i} className="wave-bar h-3 w-1 rounded-full bg-accent-soft" style={{ animationDelay: `${i * 140}ms` }} />
            ))}
          </div>
        )}
      </div>
      <form
        className="mt-3 flex gap-2"
        onSubmit={(e) => { e.preventDefault(); send(input); }}
      >
        <input
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Pregúntale a la IA…"
          className="min-w-0 flex-1 rounded-full bg-black/30 px-4 py-3 text-[15px] text-ink outline-none transition-shadow placeholder:text-ink-3 focus:ring-2 focus:ring-accent-soft/40"
        />
        <button type="submit" aria-label="Enviar" className="pressable grid w-12 place-items-center rounded-full bg-accent text-white">
          <Send size={18} />
        </button>
      </form>
      <div className="mt-2">
        <Badge tone="muted">{BRAND.copilot} local · usa tus partidas reales</Badge>
      </div>
    </Sheet>
  );
}
