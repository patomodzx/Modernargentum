"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import { ChevronRight, Gamepad2, Home, Power, Puzzle, SlidersHorizontal } from "lucide-react";
import { BRAND } from "@/lib/brand";
import { LangProvider, useLang } from "./lang";
import { EdgePanel } from "./edge-panel";

type DeviceLite = { shizuku: string; adb: string; shizukuAllowed: boolean };

export function AppShell({ children }: { children: ReactNode }) {
  return (
    <LangProvider>
      <ShellInner>{children}</ShellInner>
    </LangProvider>
  );
}

function ShellInner({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const { t } = useLang();
  const [device, setDevice] = useState<DeviceLite | null>(null);

  useEffect(() => {
    let alive = true;
    const load = async () => {
      try {
        const r = await fetch("/api/device", { cache: "no-store" });
        const j = await r.json();
        if (alive && j?.device) setDevice(j.device);
      } catch { /* sin conexión */ }
    };
    void load();
    window.addEventListener("ma:refresh", load);
    window.addEventListener("focus", load);
    return () => {
      alive = false;
      window.removeEventListener("ma:refresh", load);
      window.removeEventListener("focus", load);
    };
  }, [pathname]);

  const connected = device?.shizuku === "on" && device.shizukuAllowed && device?.adb === "connected";
  const tabs = [
    { href: "/", label: t("home"), icon: Home },
    { href: "/game", label: t("game"), icon: Gamepad2 },
    { href: "/system", label: t("system"), icon: SlidersHorizontal },
    { href: "/modules", label: t("modules"), icon: Puzzle },
  ];
  const hideEdge = pathname.startsWith("/play/");

  return (
    <div className="relative min-h-dvh pb-28">
      <div aria-hidden className="pointer-events-none fixed inset-x-0 top-0 h-72 bg-[radial-gradient(60%_60%_at_80%_0%,rgba(124,58,237,0.22),transparent_70%)]" />
      <div key={pathname} className="page-enter relative mx-auto w-full max-w-[560px] px-4 pt-4">
        {children}
      </div>

      {!hideEdge && <EdgePanel />}

      {device && !connected && pathname !== "/pairing" && (
        <Link href="/pairing" className="animate-glow fixed inset-x-3 bottom-[4.75rem] z-40 mx-auto flex max-w-[536px] items-center gap-4 rounded-[1.5rem] bg-gradient-to-r from-accent to-accent-2 p-3 pr-4 text-white transition-transform duration-200 hover:brightness-110 active:scale-[0.98]">
          <span className="grid h-14 w-14 shrink-0 place-items-center rounded-full border border-white/40 bg-white/10">
            <Power size={26} className="animate-float" />
          </span>
          <span className="min-w-0 flex-1">
            <span className="block text-[18px] font-bold">Conectar Shizuku</span>
            <span className="block text-[13px] leading-snug text-white/85">
              {device.shizuku === "on" && device.adb === "paired"
                ? `${BRAND.name}: falta conectar ADB · TOCA PARA CONTINUAR`
                : device.shizuku === "on"
                  ? "Shizuku activo · falta emparejar ADB · TOCA PARA CONTINUAR"
                  : "Conecta Shizuku para activar · TOCA PARA AUTORIZAR"}
            </span>
          </span>
          <ChevronRight size={22} />
        </Link>
      )}

      <nav className="fixed inset-x-0 bottom-0 z-40 border-t border-white/5 bg-bg/85 backdrop-blur-xl">
        <div className="mx-auto grid max-w-[560px] grid-cols-4 px-2 pt-2 pb-[calc(0.5rem+env(safe-area-inset-bottom))]">
          {tabs.map((tab) => {
            const active = pathname === tab.href || (tab.href !== "/" && pathname.startsWith(tab.href));
            const Icon = tab.icon;
            return (
              <Link key={tab.href} href={tab.href} className={`flex flex-col items-center gap-1 rounded-2xl py-1 text-[13px] font-medium transition-colors duration-300 ${active ? "text-ink" : "text-ink-3 hover:text-ink-2"}`}>
                <span className={`grid h-10 w-16 place-items-center rounded-full transition-all duration-300 ${active ? "bg-accent-faint shadow-[inset_0_0_0_1px_rgba(168,85,247,0.25)]" : ""}`}>
                  <Icon size={22} className={`transition-transform duration-300 ${active ? "scale-110 text-accent-soft" : ""}`} />
                </span>
                <span className={`h-0.5 w-5 rounded-full bg-accent-soft transition-all duration-300 ${active ? "opacity-100" : "opacity-0"}`} />
                {tab.label}
              </Link>
            );
          })}
        </div>
      </nav>
    </div>
  );
}
