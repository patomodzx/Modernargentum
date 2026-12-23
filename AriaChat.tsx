import { useEffect, useRef, useState } from "react";
import { Bot, SendHorizonal, Trash2, Sparkles, WifiOff, Cpu, MessageCircle, Zap } from "lucide-react";
import { askAria, ARIA_SUGGESTIONS } from "../utils/aria";
import { LogoMark, SectionHeader } from "./ui";

interface Msg { id: number; who: "user" | "aria"; text: string }

export default function AriaChat() {
  const [msgs, setMsgs] = useState<Msg[]>([
    { id: 0, who: "aria", text: "Buenas. Soy AR-IA 1.0, la asistente experta de ARGENTUM y de Free Fire. Pregúntame por sensibilidades de tu dispositivo («sens para Redmi Note 12»), anti-lag, Shizuku o los contactos del creador." },
  ]);
  const [input, setInput] = useState("");
  const [typing, setTyping] = useState(false);
  const idRef = useRef(1);
  const scrollRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (scrollRef.current) scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
  }, [msgs, typing]);

  const send = (raw?: string) => {
    const q = (raw ?? input).trim();
    if (!q || typing) return;
    setMsgs(m => [...m, { id: idRef.current++, who: "user", text: q }]);
    setInput("");
    setTyping(true);
    const answer = askAria(q);
    window.setTimeout(() => {
      setMsgs(m => [...m, { id: idRef.current++, who: "aria", text: answer }]);
      setTyping(false);
    }, 420 + Math.min(900, answer.length * 2));
  };

  return (
    <section id="aria" className="relative overflow-hidden bg-carbon-900/60 py-20">
      <div aria-hidden="true" className="pointer-events-none absolute -left-32 top-1/3 h-80 w-80 rounded-full bg-mint/[.06] blur-3xl" />
      <div className="relative mx-auto max-w-7xl px-4 sm:px-6">
        <SectionHeader
          index="// 04"
          eyebrow="AR-IA · ASISTENTE EXPERTO LOCAL"
          title={<>Una IA que solo sabe<br /><span className="text-mint">de lo que importa</span></>}
          sub="AR-IA 1.0 está entrenada exclusivamente para ARGENTUM y Free Fire: sensibilidades 0-200 por dispositivo, anti-lag, controles, Shizuku/ADB y soporte del creador. Sin nube, sin suscripciones, sin recopilar nada."
        />

        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          {/* ── Presentación ─────────────────────────────── */}
          <div className="flex flex-col gap-4 lg:col-span-4">
            <div className="panel flex items-center gap-4 p-5">
              <span className="relative flex h-16 w-16 items-center justify-center rounded-2xl bg-silver-100 shadow-[0_0_36px_rgba(61,220,132,.18)]">
                <LogoMark size={40} />
                <span className="absolute -right-1 -top-1 h-4 w-4 rounded-full border-2 border-carbon-850 bg-mint animate-pulse-dot" />
              </span>
              <div>
                <h3 className="font-display text-[14px] font-bold text-silver-100">AR-IA 1.0</h3>
                <p className="font-mono text-[8px] uppercase tracking-[0.26em] text-mint">en línea · local</p>
                <p className="mt-1 font-mono text-[8px] uppercase tracking-[0.2em] text-silver-600">by PatoModzX · Team ModzX</p>
              </div>
            </div>

            <ul className="space-y-3">
              {[
                { icon: Cpu, t: "Motor propio", d: "Conocimiento curado por el equipo, no un modelo externo genérico." },
                { icon: WifiOff, t: "Cero red", d: "Funciona en modo avión. Nada sale de tu teléfono. Jamás." },
                { icon: Sparkles, t: "Especialista", d: "ARGENTUM al 100%: cada ajuste, cada comando, cada error típico." },
                { icon: MessageCircle, t: "Free Fire", d: "Sensibilidades por dispositivo, gyro, botón de disparo, controles, meta." },
              ].map(({ icon: I, t, d }) => (
                <li key={t} className="flex items-start gap-3">
                  <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-carbon-600 bg-carbon-800"><I size={15} className="text-mint" /></span>
                  <span><span className="block text-[12px] font-semibold text-silver-100">{t}</span><span className="mt-0.5 block text-[10.5px] leading-snug text-silver-500">{d}</span></span>
                </li>
              ))}
            </ul>

            <div className="panel-inset p-4">
              <span className="font-mono text-[9px] uppercase tracking-[0.26em] text-silver-500">Pregunta ahora</span>
              <div className="mt-2 flex flex-wrap gap-1.5">
                {ARIA_SUGGESTIONS.map(s => (
                  <button key={s} onClick={() => send(s)} className="rounded-lg border border-carbon-600 bg-carbon-800 px-2.5 py-1.5 text-[10px] text-silver-300 transition-all hover:border-mint/40 hover:text-mint">{s}</button>
                ))}
              </div>
            </div>

            <a href="https://wa.me/523326096546" target="_blank" rel="noreferrer" className="flex items-center justify-center gap-2 rounded-xl border border-mint/30 bg-mint/5 py-3 font-mono text-[10px] font-bold uppercase tracking-[0.2em] text-mint transition-all hover:bg-mint hover:text-[#05281a]">
              <Zap size={13} /> ¿Atascado? Creador directo · PatoModzX
            </a>
          </div>

          {/* ── Chat ─────────────────────────────────────── */}
          <div className="flex h-[560px] flex-col overflow-hidden rounded-3xl border border-carbon-600 bg-[#0a0c10] shadow-[0_30px_80px_rgba(0,0,0,.55)] lg:col-span-8">
            {/* barra del chat */}
            <div className="flex items-center gap-3 border-b border-white/5 bg-carbon-900 px-5 py-3">
              <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-mint/15"><Bot size={16} className="text-mint" /></span>
              <div className="leading-tight">
                <p className="text-[12px] font-bold text-silver-100">AR-IA · Asistente de ARGENTUM</p>
                <p className="font-mono text-[8px] uppercase tracking-[0.22em] text-mint/80">escribiendo conocimiento, no alucinando</p>
              </div>
              <button onClick={() => setMsgs([])} className="ml-auto rounded-lg p-2 text-silver-600 transition-colors hover:text-coral" aria-label="Borrar conversación"><Trash2 size={15} /></button>
            </div>

            {/* mensajes */}
            <div ref={scrollRef} className="nice-scroll flex-1 space-y-3 overflow-y-auto px-4 py-4 sm:px-6" aria-live="polite">
              {msgs.map(m => (
                <div key={m.id} className={`flex items-end gap-2 ${m.who === "user" ? "flex-row-reverse" : ""}`}>
                  {m.who === "aria" && <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-carbon-750"><LogoMark size={18} /></span>}
                  <div className={`max-w-[82%] whitespace-pre-wrap rounded-2xl px-4 py-2.5 text-[12px] leading-relaxed ${
                    m.who === "user"
                      ? "rounded-br-md bg-mint text-[#05281a] font-medium"
                      : "rounded-bl-md border border-carbon-700 bg-carbon-850 text-silver-200"
                  }`}>{m.text}</div>
                </div>
              ))}
              {typing && (
                <div className="flex items-end gap-2">
                  <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-carbon-750"><LogoMark size={18} /></span>
                  <div className="flex items-center gap-1 rounded-2xl rounded-bl-md border border-carbon-700 bg-carbon-850 px-4 py-3">
                    {[0, 1, 2].map(i => (
                      <span key={i} className="h-1.5 w-1.5 animate-bounce rounded-full bg-silver-500" style={{ animationDelay: `${i * 140}ms` }} />
                    ))}
                  </div>
                </div>
              )}
            </div>

            {/* entrada */}
            <form onSubmit={e => { e.preventDefault(); send(); }} className="flex items-center gap-2 border-t border-white/5 bg-carbon-900 p-3">
              <input
                value={input}
                onChange={e => setInput(e.target.value)}
                placeholder="Pregúntame por sens, lag, root, Free Fire…"
                className="h-11 w-full rounded-xl border border-carbon-700 bg-carbon-850 px-4 text-[13px] text-silver-100 placeholder-silver-600 outline-none transition-colors focus:border-mint/40"
                aria-label="Pregunta para AR-IA"
                autoComplete="off"
              />
              <button type="submit" disabled={!input.trim() || typing} className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-mint text-[#05281a] transition-all hover:bg-[#55e696] disabled:cursor-not-allowed disabled:opacity-30" aria-label="Enviar">
                <SendHorizonal size={18} />
              </button>
            </form>
          </div>
        </div>
      </div>
    </section>
  );
}
