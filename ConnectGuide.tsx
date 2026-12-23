import { useState } from "react";
import { BellRing, CheckCircle2, KeyRound, Plug, Settings2, Smartphone, Wifi } from "lucide-react";
import { SectionHeader } from "./ui";

const WIRELESS = [
  { icon: Wifi, t: "Conéctate a una red WiFi", d: "La depuración inalámbrica solo funciona con WiFi." },
  { icon: Settings2, t: "Activa Opciones de desarrollador", d: "Ajustes → Acerca del teléfono → toca 7 veces «Número de compilación»." },
  { icon: Smartphone, t: "Activa «Depuración inalámbrica»", d: "Dentro de Opciones de desarrollador. La app abre esa pantalla por ti." },
  { icon: BellRing, t: "Toca «Iniciar emparejamiento» en ARGENTUM", d: "Pide el permiso de notificaciones y deja una notificación esperando." },
  { icon: KeyRound, t: "Toca «Emparejar con código de vinculación»", d: "Android muestra un código de 6 dígitos." },
  { icon: Plug, t: "Escribe el código en la notificación", d: "Baja la barra, toca «Introducir código» y escríbelo. ARGENTUM empareja y se conecta sola." },
];

export default function ConnectGuide() {
  const [tab, setTab] = useState<"wireless" | "shizuku">("wireless");
  return (
    <section id="conectar" className="relative border-y border-white/5 bg-carbon-900/40 py-20">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <SectionHeader
          index="// 07"
          eyebrow="CONECTAR EL MOTOR"
          title={<>Por qué los ajustes <span className="text-mint">sí se aplican</span></>}
          sub="Android no deja que una app normal cambie ajustes del sistema. ARGENTUM necesita permiso de shell una sola vez: con Shizuku o con la depuración inalámbrica de tu propio teléfono. Sin PC y sin root."
        />

        <div className="mb-5 flex gap-2" role="tablist">
          {([["wireless", "Depuración inalámbrica"], ["shizuku", "Shizuku"]] as const).map(([id, label]) => (
            <button key={id} role="tab" aria-selected={tab === id} onClick={() => setTab(id)}
              className={`rounded-full border px-5 py-2.5 text-[13px] font-semibold transition-all ${tab === id ? "border-mint bg-mint text-[#05281a]" : "border-carbon-600 bg-carbon-850 text-silver-300 hover:text-silver-100"}`}>
              {label}
            </button>
          ))}
        </div>

        {tab === "wireless" ? (
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-3">
            {WIRELESS.map(({ icon: I, t, d }, i) => (
              <article key={t} className="flex gap-4 rounded-3xl border border-carbon-700 bg-carbon-850 p-5">
                <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-mint/12 text-mint"><I size={22} /></span>
                <div>
                  <p className="font-mono text-[10px] font-bold uppercase tracking-[0.2em] text-mint">Paso {i + 1}</p>
                  <h3 className="mt-1 text-[14.5px] font-semibold text-silver-100">{t}</h3>
                  <p className="mt-1 text-[12.5px] leading-snug text-silver-500">{d}</p>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
            {[
              ["1", "Instala Shizuku", "Play Store o su GitHub oficial (RikkaApps/Shizuku)."],
              ["2", "Inícialo", "Ábrelo y toca «Iniciar» (por depuración inalámbrica o con root)."],
              ["3", "Autoriza a ARGENTUM", "En ARGENTUM toca la barra «Conectar» → «Autorizar ARGENTUM»."],
            ].map(([n, t, d]) => (
              <article key={n} className="rounded-3xl border border-carbon-700 bg-carbon-850 p-5">
                <span className="flex h-10 w-10 items-center justify-center rounded-full bg-mint/12 font-display text-[15px] font-bold text-mint">{n}</span>
                <h3 className="mt-3 text-[14.5px] font-semibold text-silver-100">{t}</h3>
                <p className="mt-1 text-[12.5px] leading-snug text-silver-500">{d}</p>
              </article>
            ))}
          </div>
        )}

        <div className="mt-6 flex items-start gap-3 rounded-3xl border border-mint/20 bg-mint/[.05] p-5 text-[12.5px] leading-relaxed text-silver-300">
          <CheckCircle2 size={18} className="mt-0.5 shrink-0 text-mint" />
          <p>
            Cuando el motor está conectado, ARGENTUM se concede sola los permisos de ventana flotante y de ajustes seguros, aplica cada ajuste, <strong>lo lee de vuelta para verificar que Android lo aceptó</strong> y deja el resultado en el Registro. Si no hay motor, la app te lo dice con claridad en vez de fingir que lo aplicó.
          </p>
        </div>
      </div>
    </section>
  );
}
