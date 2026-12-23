import {
  createContext, useCallback, useContext, useMemo, useRef, useState,
  type ReactNode,
} from "react";
import { DEVICES, PROFILES, RESET_COMMANDS, TWEAKS, type DeviceSpec, type Profile } from "../data/catalog";

export type LogType = "cmd" | "ok" | "warn" | "err" | "info";
export interface LogEntry { id: number; time: string; type: LogType; text: string }

interface Toast { id: number; text: string }

interface SystemContextValue {
  device: DeviceSpec;
  setDeviceId: (id: string) => void;
  devices: DeviceSpec[];
  enabled: Record<string, boolean>;
  settingsStore: Record<string, string>;
  log: LogEntry[];
  toast: Toast | null;
  optimizing: boolean;
  optimizeStage: string;
  actionBoost: number;
  indexScore: number;
  boostPct: number;
  fpsCap: number;
  lagReduction: number;
  cpuGhz: number;
  tempC: number;
  ramFreeGb: number;
  toggleTweak: (id: string) => void;
  runAction: (id: string) => void;
  applyProfile: (profile: Profile) => void;
  applyOptimize: () => void;
  restoreDefaults: () => void;
  clearLog: () => void;
  pushTerminalCommand: (cmd: string, response: (string | { type: LogType; text: string })[]) => void;
  setSettingRaw: (ns: string, key: string, value: string) => void;
}

const SystemContext = createContext<SystemContextValue | null>(null);

const NOW = () => new Date().toLocaleTimeString("es-ES", { hour12: false });
const sleep = (ms: number) => new Promise<void>((r) => setTimeout(r, ms));

export function SystemProvider({ children }: { children: ReactNode }) {
  const [deviceId, setDeviceId] = useState(DEVICES[0].id);
  const device = useMemo(() => DEVICES.find((d) => d.id === deviceId) ?? DEVICES[0], [deviceId]);

  const [enabled, setEnabled] = useState<Record<string, boolean>>({});
  const [settingsStore, setSettingsStore] = useState<Record<string, string>>({
    "global.window_animation_scale": "1.0",
    "global.transition_animation_scale": "1.0",
    "global.animator_duration_scale": "1.0",
    "global.wifi_scan_always_enabled": "1",
    "global.captive_portal_mode": "1",
    "global.low_power": "0",
    "global.development_settings_enabled": "0",
    "global.stay_on_while_plugged_in": "0",
    "global.activity_manager_constants": "max_cached_processes=32",
    "system.pointer_speed": "0",
    "system.show_touches": "0",
    "system.sound_effects_enabled": "1",
    "system.peak_refresh_rate": "auto",
    "system.min_refresh_rate": "auto",
    "secure.long_press_timeout": "500",
  });

  const [log, setLog] = useState<LogEntry[]>([
    { id: 0, time: NOW(), type: "info", text: "argentumd listo · motor de ajustes v2.4 cargado" },
    { id: 1, time: NOW(), type: "info", text: "root: concedido (uid=0) · adb: disponible · sepolicy: enforcing" },
  ]);
  const [toast, setToast] = useState<Toast | null>(null);
  const [optimizing, setOptimizing] = useState(false);
  const [optimizeStage, setOptimizeStage] = useState("");
  const [actionBoost, setActionBoost] = useState(0);
  const logId = useRef(2);
  const toastId = useRef(0);

  const pushLog = useCallback((type: LogType, text: string) => {
    setLog((prev) => [...prev.slice(-180), { id: logId.current++, time: NOW(), type, text }]);
  }, []);

  const showToast = useCallback((text: string) => {
    const id = ++toastId.current;
    setToast({ id, text });
    window.setTimeout(() => setToast((t) => (t?.id === id ? null : t)), 2600);
  }, []);

  const resolveCommand = useCallback((cmd: string) => cmd.split("{HZ}").join(`${device.hz}.0`), [device.hz]);

  const toggleTweak = useCallback((id: string) => {
    const tweak = TWEAKS.find((t) => t.id === id);
    if (!tweak || tweak.kind !== "toggle") return;
    const turningOn = !enabled[id];

    setEnabled((prev) => {
      const next = { ...prev, [id]: turningOn };
      if (id === "anim_fast" && turningOn) next["anim_off"] = false;
      if (id === "anim_off" && turningOn) next["anim_fast"] = false;
      return next;
    });

    const commands = [tweak.command, ...(tweak.subCommands ?? [])];
    const offCommands = tuningOffCommands(id);
    void (async () => {
      for (const raw of turningOn ? commands : offCommands) {
        pushLog("cmd", `$ ${resolveCommand(raw)}`);
        await sleep(80 + Math.random() * 130);
        pushLog("ok", "OK · aplicado (exit 0)");
      }
    })();

    // Sincroniza el almacén `settings` para el simulador de shell
    syncStore(id, turningOn, setSettingsStore, device.hz);
    showToast(turningOn ? `${tweak.title} · activado` : `${tweak.title} · restaurado`);
  }, [enabled, device.hz, pushLog, resolveCommand, showToast]);

  const runAction = useCallback((id: string) => {
    const tweak = TWEAKS.find((t) => t.id === id);
    if (!tweak) return;
    void (async () => {
      const cmd = resolveCommand(tweak.command);
      pushLog("cmd", `$ ${cmd}`);
      await sleep(160 + Math.random() * 220);
      if (id === "kill_bg") {
        const killed = 180 + Math.floor(Math.random() * 220);
        pushLog("ok", `$ ${killed} procesos terminados · ${(0.4 + Math.random() * 0.9).toFixed(1)} GB liberados`);
        showToast(`${killed} procesos eliminados de la RAM`);
      } else if (id === "trim_caches") {
        pushLog("ok", "trim-caches 9999999999 → Success");
        showToast("Caché del sistema liberada");
      } else if (id === "restart_sysui") {
        pushLog("ok", "SystemUI detenido · reiniciando en 400 ms…");
        showToast("SystemUI se está reiniciando");
      } else {
        pushLog("ok", "OK · exit 0");
      }
      setActionBoost((b) => Math.min(40, b + tweak.boost));
    })();
  }, [pushLog, resolveCommand, showToast]);

  const applyProfile = useCallback((profile: Profile) => {
    setEnabled((prev) => {
      const next = { ...prev };
      for (const id of profile.on) next[id] = true;
      for (const id of profile.off) next[id] = false;
      return next;
    });
    if (profile.on.includes("hz_max")) {
      setSettingsStore((s) => ({ ...s, "system.peak_refresh_rate": `${device.hz}.0`, "system.min_refresh_rate": `${device.hz}.0` }));
    }
    const anim = profile.on.includes("anim_off") ? "0.0" : profile.on.includes("anim_fast") ? "0.5" : undefined;
    if (anim) setSettingsStore((s) => ({
      ...s,
      "global.window_animation_scale": anim,
      "global.transition_animation_scale": anim,
      "global.animator_duration_scale": anim,
    }));
    pushLog("cmd", `$ argentum apply --profile ${profile.id}`);
    window.setTimeout(() => pushLog("ok", `Perfil «${profile.name}» aplicado · ${profile.on.length} ajustes activos`), 420);
    showToast(`Perfil «${profile.name}» aplicado`);
  }, [device.hz, pushLog, showToast]);

  const applyOptimize = useCallback(() => {
    if (optimizing) return;
    setOptimizing(true);
    const base = PROFILES.find((p) => p.id === "rendimiento")!;
    const stages = [
      "Leyendo build.prop y capacidades del panel…",
      "Aplicando escalas de animación 0.5×…",
      `Forzando ${device.hz} Hz en peak/min refresh…`,
      "Elevando pun_tero y prioridad de entrada…",
      "Matando procesos cacheados (am kill-all)…",
      "Recortando cachés (pm trim-caches)…",
      "Recalibrando planificador de CPU…",
      "Perfil de rendimiento activo",
    ];
    stages.forEach((s, i) => {
      window.setTimeout(() => setOptimizeStage(s), i * 430);
    });
    window.setTimeout(() => {
      setEnabled((prev) => {
        const next = { ...prev };
        for (const id of base.on) next[id] = true;
        for (const id of base.off) next[id] = false;
        next["adaptive_off"] = true;
        return next;
      });
      setSettingsStore((s) => ({
        ...s,
        "global.window_animation_scale": "0.5",
        "global.transition_animation_scale": "0.5",
        "global.animator_duration_scale": "0.5",
        "system.peak_refresh_rate": `${device.hz}.0`,
        "system.min_refresh_rate": `${device.hz}.0`,
        "system.pointer_speed": "7",
        "global.wifi_scan_always_enabled": "0",
        "global.low_power": "0",
      }));
      setActionBoost((b) => Math.min(40, b + 12));
      pushLog("cmd", "$ argentum optimize --full");
      pushLog("ok", "Optimización completa · exit 0 · 7 bloques aplicados");
      setOptimizing(false);
      setOptimizeStage("");
      showToast("Android optimizado · siente la diferencia");
    }, stages.length * 430 + 350);
  }, [device.hz, optimizing, pushLog, showToast]);

  const restoreDefaults = useCallback(() => {
    setEnabled({});
    setActionBoost(0);
    void (async () => {
      for (const cmd of RESET_COMMANDS) {
        pushLog("cmd", `$ ${cmd}`);
        await sleep(60 + Math.random() * 90);
      }
      pushLog("ok", "Valores de fábrica restaurados · exit 0");
    })();
    setSettingsStore((s) => ({
      ...s,
      "global.window_animation_scale": "1.0", "global.transition_animation_scale": "1.0", "global.animator_duration_scale": "1.0",
      "system.pointer_speed": "0", "system.show_touches": "0", "system.sound_effects_enabled": "1",
      "system.peak_refresh_rate": "auto", "system.min_refresh_rate": "auto", "secure.long_press_timeout": "500",
      "global.low_power": "0", "global.activity_manager_constants": "max_cached_processes=32",
    }));
    showToast("Ajustes restaurados a valores de fábrica");
  }, [pushLog, showToast]);

  const clearLog = useCallback(() => setLog([]), []);

  const setSettingRaw = useCallback((ns: string, key: string, value: string) => {
    setSettingsStore((s) => ({ ...s, [`${ns}.${key}`]: value }));
  }, []);

  const pushTerminalCommand = useCallback((cmd: string, response: (string | { type: LogType; text: string })[]) => {
    pushLog("cmd", `$ ${cmd}`);
    window.setTimeout(() => {
      for (const line of response) {
        const item = typeof line === "string" ? { type: "info" as LogType, text: line } : line;
        pushLog(item.type, item.text);
      }
    }, 120);
  }, [pushLog]);

  // ── Telemetría derivada ─────────────────────────────────────
  const boostPct = useMemo(() => {
    let sum = actionBoost;
    for (const t of TWEAKS) if (t.kind === "toggle" && enabled[t.id]) sum += t.boost;
    return sum;
  }, [enabled, actionBoost]);

  const fpsCap = useMemo(() => {
    const wantsMax = enabled["hz_max"] || enabled["adaptive_off"];
    return wantsMax ? device.hz : Math.min(device.hz, 60);
  }, [enabled, device.hz]);

  const lagReduction = Math.min(1, boostPct / 45);
  const cpuGhz = useMemo(() => {
    const base = 1.28 + (device.ramGb >= 6 ? 0.6 : 0);
    return +(base + (enabled["perf_mode"] ? 1.42 : 0) + lagReduction * 0.42).toFixed(2);
  }, [device.ramGb, enabled, lagReduction]);
  const tempC = Math.round(29 + lagReduction * 8 + (enabled["perf_mode"] ? 3 : 0) + (enabled["anim_off"] ? 1 : 0));
  const ramFreeGb = useMemo(() => {
    const base = device.ramGb * 0.42;
    const freed = (enabled["max_cached"] ? 0.28 : 0) + actionBoost * 0.012;
    return Math.min(device.ramGb - 0.35, +(base + freed).toFixed(2));
  }, [device.ramGb, enabled, actionBoost]);
  const indexScore = useMemo(
    () => Math.round(device.baseScore * (1 + boostPct / 100)),
    [device.baseScore, boostPct],
  );

  const value: SystemContextValue = {
    device, setDeviceId, devices: DEVICES,
    enabled, settingsStore, log, toast,
    optimizing, optimizeStage, actionBoost,
    indexScore, boostPct, fpsCap, lagReduction, cpuGhz, tempC, ramFreeGb,
    toggleTweak, runAction, applyProfile, applyOptimize, restoreDefaults,
    clearLog, pushTerminalCommand, setSettingRaw,
  };

  return <SystemContext.Provider value={value}>{children}</SystemContext.Provider>;
}

export function useSystem() {
  const ctx = useContext(SystemContext);
  if (!ctx) throw new Error("useSystem debe usarse dentro de <SystemProvider>");
  return ctx;
}

// ── helpers internos ───────────────────────────────────────────
function tuningOffCommands(id: string): string[] {
  switch (id) {
    case "anim_fast":
    case "anim_off":
      return [
        "settings put global window_animation_scale 1.0",
        "settings put global transition_animation_scale 1.0",
        "settings put global animator_duration_scale 1.0",
      ];
    case "hz_max": return ["settings delete system peak_refresh_rate"];
    case "adaptive_off": return ["settings delete system min_refresh_rate"];
    case "pointer_fast": return ["settings put system pointer_speed 0"];
    case "sound_fx_off": return ["settings put system sound_effects_enabled 1"];
    case "wifi_scan_off": return ["settings put global wifi_scan_always_enabled 1"];
    case "captive_portal_off": return ["settings put global captive_portal_mode 1"];
    case "perf_mode": return ["cmd power set-fixed-performance-mode-enabled false"];
    case "low_power_off": return ["settings put global low_power 1"];
    case "max_cached": return ["settings delete global activity_manager_constants"];
    case "dev_settings": return ["settings put global development_settings_enabled 0"];
    case "stay_awake": return ["settings put global stay_on_while_plugged_in 0"];
    case "force_gpu": return ["setprop debug.hwui.force_gpu 0"];
    case "show_touches": return ["settings put system show_touches 0"];
    case "fast_longpress": return ["settings put secure long_press_timeout 500"];
    default: return [`# ${id} → valor por defecto`];
  }
}

function syncStore(
  id: string,
  on: boolean,
  setSettingsStore: React.Dispatch<React.SetStateAction<Record<string, string>>>,
  hz?: number,
) {
  const patch = (key: string, value: string) => setSettingsStore((s) => ({ ...s, [key]: value }));
  const hzVal = `${hz ?? 60}.0`;
  switch (id) {
    case "anim_fast":
      patch("global.window_animation_scale", on ? "0.5" : "1.0");
      patch("global.transition_animation_scale", on ? "0.5" : "1.0");
      patch("global.animator_duration_scale", on ? "0.5" : "1.0");
      if (on) patch("global.animator_duration_scale", "0.5");
      break;
    case "anim_off":
      patch("global.window_animation_scale", on ? "0.0" : "1.0");
      patch("global.transition_animation_scale", on ? "0.0" : "1.0");
      patch("global.animator_duration_scale", on ? "0.0" : "1.0");
      break;
    case "hz_max": patch("system.peak_refresh_rate", on ? hzVal : "auto"); break;
    case "adaptive_off": patch("system.min_refresh_rate", on ? hzVal : "auto"); break;
    case "pointer_fast": patch("system.pointer_speed", on ? "7" : "0"); break;
    case "sound_fx_off": patch("system.sound_effects_enabled", on ? "0" : "1"); break;
    case "wifi_scan_off": patch("global.wifi_scan_always_enabled", on ? "0" : "1"); break;
    case "captive_portal_off": patch("global.captive_portal_mode", on ? "0" : "1"); break;
    case "low_power_off": patch("global.low_power", on ? "0" : "1"); break;
    case "max_cached": patch("global.activity_manager_constants", on ? "max_cached_processes=64" : "max_cached_processes=32"); break;
    case "dev_settings": patch("global.development_settings_enabled", on ? "1" : "0"); break;
    case "stay_awake": patch("global.stay_on_while_plugged_in", on ? "3" : "0"); break;
    case "show_touches": patch("system.show_touches", on ? "1" : "0"); break;
    case "fast_longpress": patch("secure.long_press_timeout", on ? "300" : "500"); break;
    default: break;
  }
}
