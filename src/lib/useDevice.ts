import { useEffect, useState } from "react";
import { native } from "./bridge";

export interface DeviceInfo {
  cores: number;
  ram: string;
  gpu: string;
  res: string;
  hz: number;
  platform: string;
}

/** Detecta datos reales del dispositivo desde el navegador. */
export function useDevice(): DeviceInfo {
  const [info, setInfo] = useState<DeviceInfo>({
    cores: 8,
    ram: "—",
    gpu: "—",
    res: "—",
    hz: 60,
    platform: "Android",
  });

  useEffect(() => {
    const android = native.deviceInfo();
    if (android) {
      setInfo({
        cores: android.cores,
        ram: android.ram,
        gpu: android.gpu,
        res: android.res || "—",
        hz: android.hz || 60,
        platform: android.model || android.android || "Android",
      });
      return;
    }
    const nav = navigator as Navigator & { deviceMemory?: number; userAgentData?: { platform?: string } };
    const cores = nav.hardwareConcurrency || 8;
    const ram = nav.deviceMemory ? `${nav.deviceMemory} GB` : "—";

    let gpu = "—";
    try {
      const gl = document.createElement("canvas").getContext("webgl");
      const ext = gl?.getExtension("WEBGL_debug_renderer_info");
      const raw = ext ? (gl?.getParameter(ext.UNMASKED_RENDERER_WEBGL) as string) : "";
      gpu = raw
        ? raw.replace(/ANGLE \(|\)/g, "").split(",")[0].replace(/\(TM\)|\(R\)/g, "").trim() || raw
        : "GPU";
      if (gpu.length > 26) gpu = gpu.slice(0, 26) + "…";
    } catch {
      gpu = "GPU";
    }

    const res = `${window.screen.width}×${window.screen.height}`;
    const platform = nav.userAgentData?.platform || (/Android/i.test(navigator.userAgent) ? "Android" : /iPhone|iPad/i.test(navigator.userAgent) ? "iOS" : "Web");

    // Medir Hz reales con rAF
    let frames = 0;
    let last = performance.now();
    let hz = 60;
    const measure = (t: number) => {
      frames++;
      if (t - last >= 1000) {
        hz = Math.round((frames * 1000) / (t - last));
        frames = 0;
        last = t;
        setInfo({ cores, ram, gpu, res, hz, platform });
      }
      requestAnimationFrame(measure);
    };
    const raf = requestAnimationFrame(measure);
    setInfo({ cores, ram, gpu, res, hz, platform });
    return () => cancelAnimationFrame(raf);
  }, []);

  return info;
}
