import { useState } from "react";
import { ChevronDown, ShieldAlert } from "lucide-react";
import { SectionHeader } from "./ui";

const ITEMS = [
  {
    q: "¿Necesito root para usarlo?",
    a: "No. ARGENTUM se conecta de dos formas sin root: con Shizuku, o con la depuración inalámbrica de Android 11+ (emparejas con un código que escribes en una notificación, sin PC). Con root también funciona. Sin ninguna de las tres, la app aplica por API solo lo que Android permite y te avisa de lo demás.",
  },
  {
    q: "¿Puedo romper el teléfono?",
    a: "No de forma permanente. Ningún ajuste toca particiones, bootloader ni modem: son claves del SettingsProvider, el modo juego del sistema y límites del ActivityManager. «Restaurar valores de fábrica» deshace todo, incluida la resolución.",
  },
  {
    q: "¿Qué hace exactamente «Optimizar ahora»?",
    a: "Muestra la animación de análisis, limpia procesos en segundo plano y aplica el perfil Rendimiento: animaciones 0.5×, refresco al máximo de tu panel, puntero rápido, CPU en modo rendimiento y radios en silencio. Cada ajuste se verifica leyéndolo de vuelta y queda en el Registro.",
  },
  {
    q: "¿Funciona en mi celular viejo de verdad?",
    a: "Sí, desde Android 6.0. La interfaz es ligera (sin librerías de UI pesadas). Lo que no depende del sistema no se puede forzar: un panel de 60 Hz no pasa de 60 FPS. Para gama baja lo que más ayuda es bajar la resolución por juego.",
  },
  {
    q: "¿Pide permisos de Internet?",
    a: "Sí, uno, y con una razón concreta: hablar con el ADB de tu propio teléfono por 127.0.0.1 tras emparejar. ARGENTUM no tiene cuentas, analítica ni anuncios y no envía datos a ningún servidor. Se eliminaron los permisos de almacenamiento y de teléfono que las librerías traían.",
  },
  {
    q: "¿Cómo conecto la depuración inalámbrica?",
    a: "Activa Opciones de desarrollador → Depuración inalámbrica. En ARGENTUM toca «Conectar», luego «Iniciar emparejamiento». En Depuración inalámbrica pulsa «Emparejar dispositivo con código de vinculación» y escribe los 6 dígitos desde la notificación de ARGENTUM. Solo se hace una vez; después reconecta sola.",
  },
  {
    q: "¿Por qué veo los comandos en la web y no solo un botón?",
    a: "Porque la magia no debería ser secreta: cada interruptor documenta el comando real que ejecuta, y el Registro de la app muestra el resultado de cada uno.",
  },
];

export default function Faq() {
  const [open, setOpen] = useState(0);

  return (
    <section id="faq" className="bg-carbon-950 py-20">
      <div className="mx-auto max-w-4xl px-4 sm:px-6">
        <SectionHeader
          index="// 10"
          eyebrow="PREGUNTAS HONESTAS"
          title={<>Sin letra pequeña</>}
          sub="Todo lo que querrías saber antes de tocar tu primer `settings put`."
        />
        <div className="divide-y divide-white/5 overflow-hidden rounded-2xl border border-carbon-700 bg-carbon-850">
          {ITEMS.map((item, i) => {
            const isOpen = open === i;
            return (
              <div key={i}>
                <button
                  onClick={() => setOpen(isOpen ? -1 : i)}
                  aria-expanded={isOpen}
                  className="flex w-full items-center justify-between gap-4 px-5 py-5 text-left transition-colors hover:bg-carbon-800"
                >
                  <span className="flex items-center gap-3">
                    <span className="font-mono text-[10px] font-bold text-silver-600">0{i + 1}</span>
                    <span className={`text-[14px] font-semibold transition-colors ${isOpen ? "text-mint" : "text-silver-100"}`}>{item.q}</span>
                  </span>
                  <ChevronDown size={17} className={`shrink-0 text-silver-500 transition-transform duration-300 ${isOpen ? "rotate-180 text-mint" : ""}`} />
                </button>
                {isOpen && (
                  <div className="px-5 pb-5 pl-12 text-[12px] leading-relaxed text-silver-400">
                    {item.a}
                  </div>
                )}
              </div>
            );
          })}
        </div>

        <div className="mt-6 flex items-start gap-3 rounded-2xl border border-coral/20 bg-coral/5 p-4 text-[11px] leading-relaxed text-coral/90">
          <ShieldAlert size={16} className="mt-0.5 shrink-0" />
          <p><strong>Aviso honesto:</strong> ARGENTUM modifica ajustes del sistema Android. Aunque todo es reversible, tú eres responsable de lo que aplicas en tu dispositivo. Empieza por el perfil Equilibrado, observa, y escala a Extremo cuando confíes en el resultado.</p>
        </div>
      </div>
    </section>
  );
}
