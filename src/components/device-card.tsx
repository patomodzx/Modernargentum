"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ChevronRight, ShieldCheck, Smartphone, TriangleAlert } from "lucide-react";
import { Badge, Card } from "./ui";
import type { DeviceData } from "@/lib/types";

type Info = { model: string; gpu: string; ram: string; cores: number; hz: number; android: string; api: string };

function androidApi(v: string) {
  const major = Number(v.split(".")[0]);
  const map: Record<number, number> = { 10: 29, 11: 30, 12: 31, 13: 33, 14: 34, 15: 35, 16: 36 };
  return map[major] ? `API ${map[major]}` : "";
}

export function DeviceCard() {
  const [info, setInfo] = useState<Info>({
    model: "Detectando dispositivo…",
    gpu: "—",
    ram: "—",
    cores: 0,
    hz: 0,
    android: "—",
    api: "",
  });

  useEffect(() => {
    const ua = navigator.userAgent;
    const m = ua.match(/Android[^;]*;\s*([^;)]+?)(?:\s+Build|\))/);
    const and = ua.match(/Android\s([\d.]+)/);
    const model = m
      ? m[1].trim()
      : /iPhone|iPad/.test(ua)
        ? "iPhone"
        : /Windows/.test(ua)
          ? "PC · Windows"
          : /Macintosh/.test(ua)
            ? "Mac"
            : "Navegador web";
    let gpu = "—";
    try {
      const c = document.createElement("canvas");
      const gl = (c.getContext("webgl2") || c.getContext("webgl")) as WebGLRenderingContext | null;
      if (gl) {
        const ext = gl.getExtension("WEBGL_debug_renderer_info");
        const raw = ext ? String(gl.getParameter(ext.UNMASKED_RENDERER_WEBGL)) : String(gl.getParameter(gl.RENDERER));
        gpu = raw
          .replace(/ANGLE \((.+)\)/, "$1")
          .split(",")
          .map((s) => s.trim())
          .filter((s) => s && !/^Direct3D|^D3D/i.test(s))
          .slice(0, 2)
          .join(" · ");
        if (gpu.length > 34) gpu = gpu.slice(0, 31) + "…";
      }
    } catch {
      gpu = "—";
    }
    const nav = navigator as Navigator & { deviceMemory?: number };
    const ram = nav.deviceMemory ? `${nav.deviceMemory} GB` : "—";
    setInfo((s) => ({
      ...s,
      model,
      gpu,
      ram,
      cores: navigator.hardwareConcurrency || 0,
      android: and ? `Android ${and[1].split(".").slice(0, 2).join(".")}` : "Web",
      api: and ? androidApi(and[1]) : "",
    }));

    let frames = 0;
    const start = performance.now();
    const tick = () => {
      frames++;
      if (performance.now() - start < 700) {
        raf = requestAnimationFrame(tick);
      } else {
        const hz = Math.min(144, Math.round(frames / ((performance.now() - start) / 1000)));
        setInfo((s) => ({ ...s, hz }));
      }
    };
    let raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, []);

  const pct = Math.min(1, info.hz / 120);
  const r = 30;
  const circ = 2 * Math.PI * r;

  return (
    <Card className="p-4">
      <div className="flex items-center gap-4">
        <span className="grid h-14 w-14 shrink-0 place-items-center rounded-full bg-accent-faint text-accent-soft">
          <Smartphone size={24} />
        </span>
        <div className="min-w-0 flex-1">
          <p className="truncate text-[22px] font-bold leading-tight">{info.model}</p>
          <p className="truncate text-[14px] text-ink-3">
            {info.android}
            {info.api ? ` · ${info.api}` : ""}
          </p>
        </div>
        <div className="relative h-[72px] w-[72px] shrink-0">
          <svg viewBox="0 0 72 72" className="h-full w-full -rotate-90">
            <circle cx="36" cy="36" r={r} stroke="rgba(255,255,255,0.08)" strokeWidth="6" fill="none" />
            <circle
              cx="36"
              cy="36"
              r={r}
              stroke="#c084fc"
              strokeWidth="6"
              fill="none"
              strokeLinecap="round"
              strokeDasharray={circ}
              strokeDashoffset={circ * (1 - pct)}
              className="transition-[stroke-dashoffset] duration-700"
            />
          </svg>
          <div className="absolute inset-0 grid place-items-center">
            <div className="text-center leading-none">
              <span className="tabular text-[22px] font-bold">{info.hz || "—"}</span>
              <span className="block text-[10px] text-ink-3">Hz</span>
            </div>
          </div>
        </div>
      </div>
      <div className="mt-4 grid grid-cols-2 gap-3">
        {[
          ["GPU", info.gpu],
          ["Pantalla", info.hz ? `${info.hz} Hz` : "midiendo…"],
          ["CPU", info.cores ? `${info.cores} núcleos` : "—"],
          ["RAM", info.ram],
        ].map(([label, value]) => (
          <div key={label} className="rounded-2xl bg-black/25 px-4 py-3">
            <p className="text-[13px] text-ink-3">{label}</p>
            <p className="truncate text-[17px] font-semibold">{value}</p>
          </div>
        ))}
      </div>
    </Card>
  );
}

export function shizukuStatus(d: DeviceData): { label: string; tone: "ok" | "warn" | "muted" | "accent" } {
  if (d.shizuku === "on") return d.shizukuAllowed ? { label: "Activo", tone: "ok" } : { label: "Permitir", tone: "warn" };
  if (d.shizuku === "waiting") return { label: "Conectando…", tone: "accent" };
  return { label: "Esperando", tone: "warn" };
}

export function adbStatus(d: DeviceData): { label: string; tone: "ok" | "warn" | "muted" } {
  if (d.adb === "connected") return { label: "Conectado", tone: "ok" };
  if (d.adb === "paired") return { label: "Emparejado", tone: "warn" };
  if (d.adb === "pairing") return { label: "Esperando código", tone: "warn" };
  return { label: "Sin emparejar", tone: "muted" };
}

export function ConnectionCard({ device }: { device: DeviceData }) {
  const s = shizukuStatus(device);
  const a = adbStatus(device);
  const ok = s.tone === "ok" && device.adb === "connected";
  return (
    <Card className="mt-3 p-4">
      <p className="text-[15px] text-ink-3">Conexión</p>
      <Link href="/pairing" className="flex items-center gap-3 py-3">
        <span
          className={`grid h-11 w-11 shrink-0 place-items-center rounded-full ${ok ? "bg-ok/15 text-ok" : "bg-accent-faint text-accent-soft"}`}
        >
          {ok ? <ShieldCheck size={22} /> : <TriangleAlert size={22} />}
        </span>
        <span className="min-w-0 flex-1">
          <span className="block text-[17px] font-semibold">{ok ? "Puente listo" : "Toca para autorizar"}</span>
          <span className="block truncate text-[13px] text-ink-3">
            Shizuku {s.label} · ADB {a.label}
          </span>
        </span>
        <Badge tone={ok ? "ok" : "warn"}>{ok ? "Conectado" : "Esperando"}</Badge>
        <ChevronRight size={18} className="text-ink-3" />
      </Link>
    </Card>
  );
}
