import { Zap, ShieldCheck, WifiOff, Package, Phone, BadgeCheck } from "lucide-react";
import { LogoMark } from "./ui";

const COLS = [
  {
    title: "Producto",
    links: [
      { label: "Centro de mando", href: "#panel" },
      { label: "Game Space", href: "#gamespace" },
      { label: "Free Fire Lab", href: "#freefire" },
      { label: "AR-IA asistente", href: "#aria" },
      { label: "Conectar el motor", href: "#conectar" },
      { label: "Compilar el APK", href: "#compilar" },
      { label: "20 Superpoderes", href: "#superpoderes" },
    ],
  },
  {
    title: "Recursos",
    links: [
      { label: "FAQ honesta", href: "#faq" },
      { label: "README del proyecto", href: "#compilar" },
      { label: "Workflow CI (android.yml)", href: "#compilar" },
    ],
  },
];

const CONTACTS = [
  { role: "Creador", name: "PatoModzX", phone: "+52 1 (33) 2609-6546", href: "https://wa.me/523326096546" },
  { role: "Administrador", name: "DacenaModzX", phone: "+52 (744) 358-1230", href: "https://wa.me/527443581230" },
];

export default function Footer() {
  return (
    <footer className="relative overflow-hidden border-t border-white/5 bg-carbon-950">
      <div className="mx-auto max-w-7xl px-4 pb-8 pt-14 sm:px-6">
        {/* banda de creadores */}
        <div className="mb-10 flex flex-col items-center justify-between gap-5 rounded-2xl border border-mint/20 bg-mint/[.05] px-6 py-5 sm:flex-row">
          <div className="flex items-center gap-4">
            <span className="flex h-12 w-12 items-center justify-center rounded-xl bg-silver-100"><LogoMark size={28} /></span>
            <div>
              <p className="font-display text-[13px] font-bold text-silver-100">ARGENTUM <span className="text-mint">by PatoModzX · Team ModzX</span></p>
              <p className="font-mono text-[8px] uppercase tracking-[0.28em] text-silver-500">Todos los derechos reservados · © 2026</p>
            </div>
          </div>
          <div className="flex flex-col gap-2 sm:flex-row">
            {CONTACTS.map(c => (
              <a key={c.phone} href={c.href} target="_blank" rel="noreferrer" className="group flex items-center gap-2.5 rounded-xl border border-mint/30 bg-carbon-900 px-4 py-2.5 transition-all hover:border-mint/60 hover:bg-mint/10">
                <Phone size={15} className="text-mint" />
                <span className="leading-tight">
                  <span className="block font-mono text-[7.5px] uppercase tracking-[0.24em] text-silver-500">{c.role} · <span className="text-silver-300">{c.name}</span></span>
                  <span className="block text-[11px] font-semibold text-silver-100 group-hover:text-mint">{c.phone}</span>
                </span>
              </a>
            ))}
          </div>
        </div>

        <div className="grid grid-cols-1 gap-10 md:grid-cols-12">
          <div className="md:col-span-5">
            <a href="#top" className="flex items-center gap-3">
              <LogoMark size={36} />
              <span className="leading-none">
                <span className="block font-display text-[15px] font-bold tracking-[0.18em] text-silver-100">ARGENTUM</span>
                <span className="mt-1 block font-mono text-[8px] uppercase tracking-[0.34em] text-silver-500">System Tuner para Android</span>
              </span>
            </a>
            <p className="mt-4 max-w-sm text-[12.5px] leading-relaxed text-silver-400">
              El tuner de rendimiento y Game Space que no esconde nada: cada ajuste documenta su comando real,
              sensibilidades Free Fire por dispositivo y un asistente experto local (AR-IA) que trabaja offline.
            </p>
            <div className="mt-5 flex flex-wrap gap-2">
              {[{ icon: ShieldCheck, t: "Android 6.0+" }, { icon: WifiOff, t: "Sin cuentas ni nube" }, { icon: Package, t: "5 MB" }, { icon: BadgeCheck, t: "Firma R8 ofuscada" }].map(({ icon: I, t }) => (
                <span key={t} className="chip flex items-center gap-1.5 px-3 py-1.5 font-mono text-[9.5px] uppercase tracking-wider text-silver-400">
                  <I size={11} className="text-mint" />{t}
                </span>
              ))}
            </div>
          </div>

          {COLS.map(col => (
            <nav key={col.title} className="md:col-span-2" aria-label={col.title}>
              <h3 className="font-mono text-[9px] uppercase tracking-[0.28em] text-silver-600">{col.title}</h3>
              <ul className="mt-3 space-y-2.5">
                {col.links.map(l => (
                  <li key={l.label}><a href={l.href} className="text-[12px] text-silver-400 transition-colors hover:text-silver-100">{l.label}</a></li>
                ))}
              </ul>
            </nav>
          ))}

          <div className="md:col-span-3">
            <h3 className="font-mono text-[9px] uppercase tracking-[0.28em] text-silver-600">El manifiesto</h3>
            <p className="mt-3 text-[11px] leading-relaxed text-silver-500">
              «Un teléfono viejo no es un teléfono muerto. Solo necesita alguien que le quite
              el freno de mano.»
            </p>
            <a href="#panel" className="group mt-4 inline-flex items-center gap-1.5 font-mono text-[10px] font-bold uppercase tracking-[0.24em] text-mint">
              <Zap size={12} /> Quitar el freno de mano
            </a>
          </div>
        </div>

        {/* watermark gigante */}
        <div aria-hidden="true" className="pointer-events-none mt-14 select-none overflow-hidden">
          <div className="whitespace-nowrap text-center font-display text-[clamp(3.4rem,13vw,10rem)] font-extrabold leading-none text-silver-100/[.045]">ARGENTUM</div>
        </div>

        <div className="flex flex-col items-center justify-between gap-3 border-t border-white/5 pt-6 text-[9.5px] leading-relaxed text-silver-600 sm:flex-row">
          <span>© 2026 PatoModzX · Team ModzX — Todos los derechos reservados. Prohibida la redistribución modificada del APK.</span>
          <span className="text-center sm:text-right">Android y Free Fire son marcas de Google LLC y Garena respectivamente. ARGENTUM no está afiliado a ninguna de ellas.</span>
        </div>
      </div>
    </footer>
  );
}
