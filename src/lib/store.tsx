import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from "react";
import { AI_KB, FEATURES, Game, ProfileId } from "../data/data";
import { native } from "./bridge";
import { sfx } from "./sound";

export type Tab = "home" | "game" | "system" | "modules";
export type ShizukuState = "off" | "connecting" | "on";
export type LogKind = "cmd" | "ok" | "info" | "warn";
export type BubbleSize = "S" | "M" | "L";

export interface LogEntry {
  id: number;
  kind: LogKind;
  text: string;
  time: string;
}

export interface ChatMsg {
  id: number;
  from: "user" | "ai";
  text: string;
}

interface Store {
  tab: Tab;
  setTab: (t: Tab) => void;
  shizuku: ShizukuState;
  setShizuku: (s: ShizukuState) => void;
  toggles: Record<string, boolean>;
  toggle: (id: string) => void;
  setToggle: (id: string, v: boolean) => void;
  profile: ProfileId | "custom";
  applyProfile: (p: ProfileId) => void;
  game: Game | null;
  setGame: (g: Game | null) => void;
  inGame: boolean;
  setInGame: (v: boolean) => void;
  scale: number;
  setScale: (v: number) => void;
  fpsTarget: number;
  setFpsTarget: (v: number) => void;
  sensX: number;
  sensY: number;
  setSens: (x: number, y: number) => void;
  logs: LogEntry[];
  log: (kind: LogKind, text: string) => void;
  clearLogs: () => void;
  toast: string | null;
  showToast: (msg: string) => void;
  searchOpen: boolean;
  setSearchOpen: (v: boolean) => void;
  terminalOpen: boolean;
  setTerminalOpen: (v: boolean) => void;
  aiOpen: boolean;
  setAiOpen: (v: boolean) => void;
  chat: ChatMsg[];
  askAi: (q: string) => void;
  bubbleSize: BubbleSize;
  setBubbleSize: (s: BubbleSize) => void;
  heatRing: boolean;
  setHeatRing: (v: boolean) => void;
  lockPos: boolean;
  setLockPos: (v: boolean) => void;
  hideEdge: boolean;
  setHideEdge: (v: boolean) => void;
  macrosOn: Record<string, boolean>;
  toggleMacro: (id: string) => void;
  aiEvents: string[];
  pushAiEvent: (e: string) => void;
  installedPkgs: string[];
  isNative: boolean;
  applyGame: () => void;
  aiStats: { games: number; matches: number; drops: number; cuts: number };
  bumpAi: () => void;
}

const Ctx = createContext<Store | null>(null);

const now = () => {
  const d = new Date();
  return `${String(d.getHours()).padStart(2, "0")}:${String(d.getMinutes()).padStart(2, "0")}:${String(d.getSeconds()).padStart(2, "0")}`;
};

export function StoreProvider({ children }: { children: React.ReactNode }) {
  const [tab, setTab] = useState<Tab>("home");
  const [shizuku, setShizuku] = useState<ShizukuState>("off");
  const [toggles, setToggles] = useState<Record<string, boolean>>(() => {
    const init: Record<string, boolean> = {};
    FEATURES.forEach((f) => (init[f.id] = !!f.on));
    return init;
  });
  const [profile, setProfile] = useState<ProfileId | "custom">("balance");
  const [game, setGame] = useState<Game | null>(null);
  const [inGame, setInGame] = useState(false);
  const [scale, setScale] = useState(1);
  const [fpsTarget, setFpsTarget] = useState(90);
  const [sensX, setSensX] = useState(3.14);
  const [sensY, setSensY] = useState(2.2);
  const [logs, setLogs] = useState<LogEntry[]>([
    { id: 0, kind: "info", text: "ARGENTUM v1.0 — núcleo listo · Equipo ModzX", time: now() },
    { id: 1, kind: "info", text: "Esperando conexión Shizuku / ADB…", time: now() },
  ]);
  const [toast, setToast] = useState<string | null>(null);
  const [searchOpen, setSearchOpen] = useState(false);
  const [terminalOpen, setTerminalOpen] = useState(false);
  const [aiOpen, setAiOpen] = useState(false);
  const [chat, setChat] = useState<ChatMsg[]>([
    { id: 0, from: "ai", text: "Hola, soy la IA de ARGENTUM. Pregúntame por cualquier juego (Free Fire, COD, PUBG, Genshin…) o por tu teléfono: FPS, lag, calor, batería, sensibilidad, resolución o ping." },
  ]);
  const [bubbleSize, setBubbleSize] = useState<BubbleSize>("L");
  const [heatRing, setHeatRing] = useState(true);
  const [lockPos, setLockPos] = useState(false);
  const [hideEdge, setHideEdge] = useState(true);
  const [macrosOn, setMacrosOn] = useState<Record<string, boolean>>({});
  const [aiEvents, setAiEvents] = useState<string[]>([]);
  const [installedPkgs, setInstalledPkgs] = useState<string[]>([]);
  const isNative = native.available;

  // En la APK: detecta los juegos realmente instalados
  useEffect(() => {
    if (native.available) {
      const pkgs = native.installedGames();
      setInstalledPkgs(pkgs);
      if (native.isReady()) setShizuku("on");
      const timer = setInterval(() => {
        setShizuku(native.isReady() ? "on" : "off");
      }, 1500);
      return () => clearInterval(timer);
    }
  }, []);
  const [aiStats, setAiStats] = useState({ games: 3, matches: 12, drops: 4, cuts: 2 });
  const logId = useRef(2);
  const chatId = useRef(1);
  const toastTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  const log = useCallback((kind: LogKind, text: string) => {
    setLogs((prev) => [...prev.slice(-140), { id: logId.current++, kind, text, time: now() }]);
    // En la APK: ejecuta el comando de verdad vía Shizuku y muestra la salida real
    if (kind === "cmd" && native.available && native.isReady()) {
      const out = native.exec(text);
      if (out) {
        setLogs((prev) => [
          ...prev.slice(-140),
          { id: logId.current++, kind: out.startsWith("ERR") ? "warn" : "ok", text: out.slice(0, 120), time: now() },
        ]);
      }
    }
  }, []);

  const clearLogs = useCallback(() => setLogs([]), []);

  const toggleMacro = useCallback(
    (id: string) => {
      setMacrosOn((prev) => {
        const next = !prev[id];
        log("cmd", `argentum macro --${next ? "on" : "off"} ${id}`);
        log(next ? "ok" : "info", `Macro ${id} ${next ? "activada en pantalla" : "desactivada"}`);
        return { ...prev, [id]: next };
      });
    },
    [log]
  );

  const pushAiEvent = useCallback((e: string) => {
    setAiEvents((prev) => [e, ...prev].slice(0, 4));
  }, []);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
    if (toastTimer.current) clearTimeout(toastTimer.current);
    toastTimer.current = setTimeout(() => setToast(null), 2600);
  }, []);

  const setToggle = useCallback(
    (id: string, v: boolean) => {
      const f = FEATURES.find((x) => x.id === id);
      if (!f) return;
      const unsupported = /^(argentum\b)|\/sys\/\.\.\./.test(f.cmd);
      if (unsupported) {
        setToggles((prev) => ({ ...prev, [id]: false }));
        log("warn", `${f.title}: esta función todavía no tiene una implementación Android segura`);
        return;
      }
      if (native.available) {
        const result = native.applyFeature(id, v);
        if (result.startsWith("ERR:")) {
          setToggles((prev) => ({ ...prev, [id]: false }));
          log("warn", `${f.title}: ${result.slice(5).trim()}`);
          return;
        }
        log("ok", `${f.title} → ${v ? "activado" : "desactivado"} · ${result.slice(0, 100)}`);
        setToggles((prev) => ({ ...prev, [id]: v }));
        return;
      }
      setToggles((prev) => ({ ...prev, [id]: v }));
      if (v) {
        log("cmd", f.cmd);
        log("ok", `${f.title} → activado`);
      } else {
        log("cmd", `argentum off ${id}`);
        log("info", `${f.title} → desactivado`);
      }
    },
    [log]
  );

  const toggle = useCallback(
    (id: string) => {
      const next = !toggles[id];
      const f = FEATURES.find((x) => x.id === id);
      const unsupported = !!f && /^(argentum\b)|\/sys\/\.\.\./.test(f.cmd);
      if (unsupported) {
        log("warn", `${f.title}: no se activó porque el comando no existe en Android`);
        return;
      }
      if (native.available) {
        const result = native.applyFeature(id, next);
        if (result.startsWith("ERR:")) {
          log("warn", `${f.title}: ${result.slice(5).trim()}`);
          return;
        }
        sfx.toggle(next);
        setToggles((prev) => ({ ...prev, [id]: next }));
        log("ok", `${f.title} → ${next ? "activado" : "desactivado"} · ${result.slice(0, 100)}`);
        setProfile("custom");
        return;
      }
      sfx.toggle(next);
      setToggles((prev) => ({ ...prev, [id]: next }));
      if (f) {
        if (next) {
          log("cmd", f.cmd);
          log("ok", `${f.title} → activado`);
        } else {
          log("cmd", `argentum off ${id}`);
          log("info", `${f.title} → desactivado`);
        }
      }
      setProfile("custom");
    },
    [log, toggles]
  );

  const applyProfile = useCallback(
    (p: ProfileId) => {
      setProfile(p);
      const map: Record<ProfileId, { scale: number; fps: number; ids: string[] }> = {
        battery: { scale: 0.55, fps: 60, ids: ["thermal-guard", "battery-health", "anim-half", "force-hz"] },
        balance: { scale: 0.7, fps: 90, ids: ["fps-adaptive", "auto-res", "thermal-guard", "force-hz", "ping-opt"] },
        maximum: { scale: 0.85, fps: 120, ids: ["gpu-priority", "touch-360", "fps-unlock", "surface-tune", "governor", "zram", "io-bfq", "net-buffer"] },
      };
      const cfg = map[p];
      setScale(cfg.scale);
      setFpsTarget(cfg.fps);
      setToggles((prev) => {
        const next = { ...prev };
        cfg.ids.forEach((id) => (next[id] = true));
        return next;
      });
      if (native.available) {
        if (!native.isReady()) {
          log("warn", `Perfil ${p}: conecta Shizuku o ADB antes de aplicarlo`);
          showToast("Conecta Shizuku o ADB primero");
          return;
        }
        const results = cfg.ids.map((id) => native.applyFeature(id, true));
        const failed = results.find((r) => r.startsWith("ERR:"));
        if (failed) log("warn", `Perfil ${p}: ${failed.slice(5).trim()}`);
        else log("ok", `Perfil ${p} aplicado con ajustes Android reales`);
      } else {
        log("warn", "Los perfiles solo se pueden aplicar dentro de la APK Android");
      }
      showToast(`Perfil ${p === "battery" ? "Battery" : p === "balance" ? "Balance" : "Maximum"} aplicado`);
    },
    [log, showToast]
  );

  const sensTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const setSens = useCallback(
    (x: number, y: number) => {
      setSensX(x);
      setSensY(y);
      if (sensTimer.current) clearTimeout(sensTimer.current);
      sensTimer.current = setTimeout(() => {
        log("cmd", `argentum touch --x ${x.toFixed(2)} --y ${y.toFixed(2)} --device --universal`);
        log("ok", `Sensibilidad del dispositivo → X ${x.toFixed(2)} · Y ${y.toFixed(2)} (todos los juegos)`);
      }, 700);
    },
    [log]
  );

  const applyGame = useCallback(() => {
    if (!game) return;
    if (shizuku !== "on") {
      log("warn", "Sin conexión Shizuku — no se puede aplicar la optimización");
      showToast("Conecta Shizuku primero");
      setShizuku("connecting");
      return;
    }
    if (native.available && scale !== 1) {
      const [nw, nh] = game.nativeRes;
      const w = Math.round(nw * scale);
      const h = Math.round(nh * scale);
      const result = native.exec(`wm size ${w}x${h}`);
      log("cmd", `wm size ${w}x${h}`);
      if (result.startsWith("ERR")) log("warn", result);
    }
    if (native.available) {
      const hz = Math.max(60, fpsTarget);
      const result = native.exec(`settings put system peak_refresh_rate ${hz}.0; settings put system min_refresh_rate ${hz}.0`);
      if (result.startsWith("ERR")) log("warn", result);
    }
    const launched = native.available ? native.launchPackage(game.pkg) : false;
    if (!launched && native.available) {
      log("warn", `No se pudo abrir ${game.pkg}; verifica que esté instalado`);
      showToast("El juego no está instalado o no tiene lanzador");
      return;
    }
    log("ok", `${game.name} preparado · objetivo ${fpsTarget} FPS`);
    showToast(`${game.name} listo para jugar`);
    sfx.launch();
    // El juego real se abrió con su Activity Android; no mostrar una partida HTML simulada.
    setInGame(false);
    setGame(null);
  }, [game, scale, fpsTarget, sensX, sensY, shizuku, log, showToast]);

  const bumpAi = useCallback(() => {
    setAiStats((s) => ({ ...s, matches: s.matches + 1, drops: s.drops + (Math.random() > 0.6 ? 1 : 0) }));
  }, []);

  const askAi = useCallback(
    (q: string) => {
      const text = q.trim();
      if (!text) return;
      setChat((c) => [...c, { id: chatId.current++, from: "user", text }]);
      // Respuesta con "pensando" simulado
      setTimeout(() => {
        setChat((c) => [...c, { id: chatId.current++, from: "ai", text: "…" }]);
      }, 250);
      setTimeout(
        () => {
          const lower = text.toLowerCase();
          const topic = AI_KB.find((t) => t.keys.some((k) => lower.includes(k)));
          const answer = topic
            ? `${topic.title}:\n${topic.body.map((b) => `• ${b}`).join("\n")}`
            : "Puedo ayudarte con FPS, lag, calor, batería, sensibilidad, resolución, ping, Shizuku y con juegos como Free Fire, COD Mobile, PUBG, Genshin, Mobile Legends, eFootball y Stumble Guys. Prueba con una de las sugerencias.";
          setChat((c) => {
            const next = c.filter((m) => m.text !== "…");
            return [...next, { id: chatId.current++, from: "ai", text: answer }];
          });
          log("cmd", `argentum ai --ask "${text.slice(0, 40)}"`);
        },
        1100 + Math.random() * 500
      );
    },
    [log]
  );

  const value = useMemo<Store>(
    () => ({
      tab, setTab, shizuku, setShizuku, toggles, toggle, setToggle, profile, applyProfile,
      game, setGame, inGame, setInGame, scale, setScale, fpsTarget, setFpsTarget,
      sensX, sensY, setSens, logs, log, clearLogs, toast, showToast, searchOpen, setSearchOpen,
      terminalOpen, setTerminalOpen, aiOpen, setAiOpen, chat, askAi,
      bubbleSize, setBubbleSize, heatRing, setHeatRing, lockPos, setLockPos, hideEdge, setHideEdge,
      macrosOn, toggleMacro, aiEvents, pushAiEvent, installedPkgs, isNative,
      applyGame, aiStats, bumpAi,
    }),
    [tab, shizuku, toggles, toggle, setToggle, profile, applyProfile, game, inGame, scale, fpsTarget, sensX, sensY, setSens, logs, log, clearLogs, toast, showToast, searchOpen, terminalOpen, aiOpen, chat, askAi, bubbleSize, heatRing, lockPos, hideEdge, macrosOn, toggleMacro, aiEvents, pushAiEvent, installedPkgs, isNative, applyGame, aiStats, bumpAi]
  );

  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useStore() {
  const ctx = useContext(Ctx);
  if (!ctx) throw new Error("useStore fuera de StoreProvider");
  return ctx;
}

/** FPS objetivo simulado según juego + escala + perfil */
export function targetFps(game: Game, scale: number, profile: string): number {
  const resBoost = 1 + (1 - scale) * game.resGain;
  const prof = profile === "battery" ? 0.82 : profile === "maximum" ? 1.14 : 1;
  return Math.round(game.baseFps * resBoost * prof);
}
