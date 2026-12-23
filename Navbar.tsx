import { useEffect, useState } from "react";
import { ChevronRight, Menu, X, Zap } from "lucide-react";
import { LogoMark } from "./ui";
import { downloadApk } from "./ApkDownload";

const LINKS = [
  { label: "Centro de mando", href: "#panel" },
  { label: "Game Space", href: "#gamespace" },
  { label: "Free Fire", href: "#freefire" },
  { label: "AR-IA", href: "#aria" },
  { label: "Conectar", href: "#conectar" },
  { label: "Compilar", href: "#compilar" },
];

export default function Navbar() {
  const [open, setOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 24);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  return (
    <header className={`fixed inset-x-0 top-0 z-50 transition-all duration-300 ${scrolled || open ? "border-b border-white/5 bg-carbon-950/85 backdrop-blur-xl" : "bg-transparent"}`}>
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6">
        <a href="#top" className="flex items-center gap-3" aria-label="ARGENTUM — inicio">
          <LogoMark size={32} />
          <span className="leading-none">
            <span className="block font-display text-[13px] font-bold tracking-[0.18em] text-silver-100">ARGENTUM</span>
            <span className="mt-1 block font-mono text-[8px] uppercase tracking-[0.34em] text-silver-500">System Tuner</span>
          </span>
        </a>

        <nav className="hidden items-center gap-7 lg:flex" aria-label="Navegación principal">
          {LINKS.map((l) => (
            <a key={l.href} href={l.href} className="text-[13px] font-medium text-silver-400 transition-colors hover:text-silver-100">
              {l.label}
            </a>
          ))}
        </nav>

        <div className="flex items-center gap-2">
          <button onClick={() => downloadApk()} className="group hidden items-center gap-1.5 rounded-full bg-mint py-2 pl-4 pr-3 text-[12.5px] font-semibold text-[#05281a] shadow-[0_8px_24px_rgba(61,220,132,.28)] transition-all hover:bg-[#55e696] sm:flex" aria-label="Descargar ARGENTUM APK">
            <Zap size={14} strokeWidth={2.6} />
            Descargar APK
            <ChevronRight size={15} className="transition-transform group-hover:translate-x-0.5" />
          </button>
          <button className="rounded-lg p-2 text-silver-300 hover:bg-carbon-800 lg:hidden" onClick={() => setOpen(v => !v)} aria-label={open ? "Cerrar menú" : "Abrir menú"} aria-expanded={open}>
            {open ? <X size={20} /> : <Menu size={20} />}
          </button>
        </div>
      </div>

      {open && (
        <div className="border-t border-white/5 bg-carbon-950/95 px-4 pb-5 pt-3 backdrop-blur-xl lg:hidden">
          {LINKS.map((l) => (
            <a key={l.href} href={l.href} onClick={() => setOpen(false)} className="flex items-center justify-between border-b border-white/5 py-3.5 text-[15px] font-medium text-silver-300">
              {l.label}
              <ChevronRight size={16} className="text-silver-600" />
            </a>
          ))}
          <button onClick={() => { downloadApk(); setOpen(false); }} className="mt-4 flex w-full items-center justify-center gap-2 rounded-xl bg-mint py-3 font-semibold text-[#05281a]">
            <Zap size={16} strokeWidth={2.6} /> Descargar APK
          </button>
        </div>
      )}
    </header>
  );
}
