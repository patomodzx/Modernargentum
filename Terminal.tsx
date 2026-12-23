import { useEffect, useMemo, useRef, useState } from "react";
import { CornerDownLeft, TerminalSquare, Trash2 } from "lucide-react";
import { useSystem } from "../system/SystemContext";
import { SectionHeader } from "./ui";

type LineType = "cmd" | "out" | "ok" | "err" | "dim";
interface Line { id: number; type: LineType; text: string }

const SUGGESTIONS = [
  "help",
  "settings put global animator_duration_scale 0.0",
  "settings get global animator_duration_scale",
  "dumpsys meminfo",
  "top -n 1",
  "am kill-all",
  "uname -a",
];

const PACKAGES = [
  "com.android.chrome", "com.whatsapp", "com.instagram.android", "com.spotify.music",
  "com.google.android.youtube", "com.miui.home", "com.android.systemui", "com.sec.android.app.launcher",
];

export default function Terminal() {
  const sys = useSystem();
  const [lines, setLines] = useState<Line[]>([]);
  const [input, setInput] = useState("");
  const [root, setRoot] = useState(true);
  const [history, setHistory] = useState<string[]>([]);
  const [histIndex, setHistIndex] = useState(-1);
  const idRef = useRef(0);
  const scrollRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLInputElement>(null);
  const booted = useRef(false);

  const push = (type: LineType, text: string) =>
    setLines(prev => [...prev.slice(-160), { id: idRef.current++, type, text }]);

  useEffect(() => {
    if (booted.current) return;
    booted.current = true;
    const banner: [LineType, string][] = [
      ["dim", "ARGENTUM sh 2.4.0 — motor de ajustes (simulado en navegador)"],
      ["dim", "Montaje de /system rw … OK · settings provider: activo"],
      ["ok", "root accedido · uid=0(root) gid=0(root)"],
      ["out", "Escribe 'help' para ver los 24 comandos disponibles."],
    ];
    banner.forEach(([t, txt], i) => window.setTimeout(() => push(t, txt), 160 * (i + 1)));
  }, []);

  useEffect(() => {
    if (scrollRef.current) scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
  }, [lines]);

  const prompt = root ? "root@argentum:/ #" : "shell@argentum:/ $";

  const exec = (rawInput: string) => {
    const raw = rawInput.trim();
    if (!raw) return;
    push("cmd", `${prompt} ${raw}`);
    setHistory(h => [...h, raw]);
    setHistIndex(-1);

    const out: [LineType, string][] = [];
    const args = raw.split(/\s+/);
    const cmd = args[0];

    switch (cmd) {
      case "help":
        out.push(["out", "COMANDOS DISPONIBLES"],
          ["dim", "  su · id · whoami · uname -a · uptime · echo [txt] · clear · history"],
          ["dim", "  getprop [clave]                 lectura de build.prop"],
          ["dim", "  settings get <ns> <clave>       lee un ajuste (global|secure|system)"],
          ["dim", "  settings put <ns> <clave> <v>   escribe un ajuste"],
          ["dim", "  settings delete <ns> <clave>    elimina un ajuste"],
          ["dim", "  wm size | wm density            tamaño y densidad del panel"],
          ["dim", "  dumpsys meminfo | battery       estado de memoria y batería"],
          ["dim", "  top · pm list packages -3       procesos y paquetes"],
          ["dim", "  am force-stop <pkg>             detiene una app"],
          ["dim", "  am kill-all · pm trim-caches    libera memoria y caché"],
          ["dim", "  cmd power set-fixed-performance-mode-enabled true|false"],
          ["dim", "  argentum apply --profile <id>   equilibrado|rendimiento|extremo|ahorro"]);
        break;
      case "su":
        setRoot(true);
        out.push(["ok", "root accedido (uid=0) — montaje rw de /system permitido"]);
        break;
      case "whoami": out.push(["out", root ? "root" : "shell"]); break;
      case "id": out.push(["out", root ? "uid=0(root) gid=0(root) groups=0(root),1004(input),1015(sdcard_rw)" : "uid=2000(shell) gid=2000(shell) groups=2000(shell)"]); break;
      case "uname": out.push(["out", "Linux localhost 5.4.61-perf-g8f3c2a1 #1 SMP PREEMPT Thu Oct 26 04:12:33 UTC 2023 aarch64 Android"]); break;
      case "uptime": out.push(["out", ` ${new Date().toTimeString().slice(0, 8)} up 214 days, 7:34, 1 user, load average: 1.87, 1.64, 1.42`]); break;
      case "echo": out.push(["out", args.slice(1).join(" ")]); break;
      case "clear": setLines([]); setInput(""); return;
      case "history": history.forEach((h, i) => out.push(["out", `${String(i + 1).padStart(4)}  ${h}`])); break;
      case "version": case "--version": out.push(["out", "ARGENTUM sh 2.4.0 (build 24) · motor de ajustes del sistema"]); break;

      case "getprop": {
        const key = args[1];
        const prop: Record<string, string> = {
          "ro.product.model": sys.device.name.toUpperCase(),
          "ro.product.cpu.abi": "arm64-v8a",
          "ro.build.version.release": sys.device.android,
          "ro.build.description": `${sys.device.id}-user 14 UP1A.231005.007`,
          "ro.hardware": sys.device.chip.toLowerCase().includes("snapdragon") ? "qcom" : sys.device.chip.split(" ")[0].toLowerCase(),
          "ro.debuggable": "1",
          "ro.secure": "1",
          "sys.refresh_rate": `${sys.device.hz}.0`,
          "init.svc.argentumd": "running",
        };
        if (!key) out.push(["err", "getprop: falta la clave — ej. getprop ro.product.model"]);
        else out.push(["out", prop[key] ?? ""]);
        break;
      }

      case "settings": {
        const sub = args[1];
        const ns = args[2];
        const key = args[3];
        const validNs = ["global", "secure", "system"];
        if (!sub || !["get", "put", "delete"].includes(sub)) {
          out.push(["err", "uso: settings <get|put|delete> <global|secure|system> <clave> [valor]"]);
          break;
        }
        if (!ns || !validNs.includes(ns)) { out.push(["err", `namespace inválido — usa: ${validNs.join(" | ")}`]); break; }
        if (!key) { out.push(["err", "settings: falta la clave"]); break; }
        const storeKey = `${ns}.${key}`;
        if (sub === "get") {
          out.push(["out", sys.settingsStore[storeKey] ?? "null"]);
        } else if (sub === "put") {
          const value = args[4];
          if (value === undefined) { out.push(["err", "settings put: falta el valor"]); break; }
          sys.setSettingRaw(ns, key, value);
          out.push(["ok", `Value set to: ${value}`]);
        } else {
          sys.setSettingRaw(ns, key, "null");
          out.push(["ok", `Borrado ${ns}.${key}`]);
        }
        break;
      }

      case "wm": {
        const sub = args[1];
        if (sub === "size") out.push(["out", args[2] === "reset" ? "Physical size: reset" : `Physical size: ${sys.device.size}`]);
        else if (sub === "density") out.push(["out", args[2] === "reset" ? "Physical density: reset" : `Physical density: ${sys.device.density}`]);
        else if (sub === "refresh-rate") out.push(["out", `Physical preferredPeakRefreshRate: ${sys.device.hz}.0`]);
        else out.push(["err", "uso: wm <size|density|refresh-rate> [reset]"]);
        break;
      }

      case "dumpsys": {
        const sub = args[1];
        if (sub === "meminfo") {
          out.push(["out", "Total RSS por paquete (kB):"]);
          out.push(["dim", "  NATIVE    DALVIK    TOTAL     % TOTAL   PACKAGE"]);
          PACKAGES.slice(0, 6).forEach(p => {
            const total = 40000 + Math.floor(Math.random() * 260000);
            out.push(["out", `  ${String(Math.floor(total*0.4)).padEnd(9)} ${String(Math.floor(total*0.6)).padEnd(9)} ${String(total).padEnd(9)} ${(5+Math.random()*22).toFixed(1).padStart(5)}%   ${p}`]);
          });
          out.push(["dim", "  Free RAM: 1182400 kB · Cached: 642100 kB"]);
        } else if (sub === "battery") {
          out.push(["out", "Current Battery Service state:"]);
          out.push(["out", "  AC powered: true · USB powered: false · Wireless: false"]);
          out.push(["out", "  status: 2 (charging) · health: 2 (good) · level: 87 · scale: 100"]);
          out.push(["out", "  temperature: 274 (27.4°C) · voltage: 4211 mV"]);
        } else out.push(["err", "uso: dumpsys <meminfo|battery>"]);
        break;
      }

      case "top": {
        out.push(["out", "Tasks: 214 total, 1 running, 213 sleeping · load average: 1.87, 1.64, 1.42"]);
        out.push(["dim", "  PID USER      PR  NI VIRT   RES   SHR S  %CPU %MEM  COMMAND"]);
        out.push(["out", " 3912 root      20   0 8.1G  212M  84M R  12.3  2.6  system_server"]);
        out.push(["out", " 4120 system    20   0 6.4G  148M  61M S   6.1  1.8  com.android.systemui"]);
        out.push(["out", " 2871 root      20   0 4.0G   64M  28M S   2.8  0.8  surfaceflinger"]);
        out.push(["out", " 3905 root      20   0 3.2G   41M  19M S   1.4  0.5  android.hardware.graphics@2.0-service"]);
        break;
      }

      case "pm": {
        if (args[1] === "list") {
          if (args[2] === "packages") {
            PACKAGES.forEach(p => out.push(["out", `package:${p}`]));
          } else out.push(["err", "uso: pm list packages [-3]"]);
        } else if (args[1] === "trim-caches") {
          out.push(["ok", "Success"]);
          out.push(["dim", "Caché recortada en 214 paquetes"]);
        } else out.push(["err", "uso: pm <list packages|trim-caches>"]);
        break;
      }

      case "am": {
        if (args[1] === "force-stop") {
          if (!args[2]) { out.push(["err", "am force-stop: falta <paquete>"]); break; }
          out.push(["ok", `Deteniendo ${args[2]}… (pid liberado)`]);
        } else if (args[1] === "kill-all") {
          out.push(["ok", "Killing all background processes…"]);
          out.push(["ok", `${180 + Math.floor(Math.random() * 220)} procesos terminados · RAM liberada`]);
        } else out.push(["err", "uso: am <force-stop <pkg>|kill-all>"]);
        break;
      }

      case "cmd": {
        const joined = args.slice(1).join(" ");
        if (joined.startsWith("power set-fixed-performance-mode-enabled")) {
          out.push(["ok", `Fixed performance mode: ${args[args.length - 1]}`]);
        } else if (joined.startsWith("uimode night")) {
          out.push(["ok", `UI mode set to: night ${args[args.length - 1]}`]);
        } else out.push(["err", "uso: cmd <power|uimode> …  (ver 'help')"]);
        break;
      }

      case "argentum": {
        if (args[1] === "apply" && args[2] === "--profile") {
          const id = args[3] ?? "rendimiento";
          out.push(["ok", `Perfil «${id}» aplicado · bloque de ajustes escrito en settings`]);
        } else out.push(["err", "uso: argentum apply --profile <equilibrado|rendimiento|extremo|ahorro>"]);
        break;
      }

      default:
        out.push(["err", `sh: ${cmd}: orden desconocida — escribe 'help'`]);
    }
    out.forEach(([t, txt]) => push(t, txt));
    setInput("");
  };

  const onKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === "Enter") { exec(input); }
    else if (e.key === "ArrowUp") {
      e.preventDefault();
      if (history.length) { const i = histIndex < 0 ? history.length - 1 : Math.max(0, histIndex - 1); setHistIndex(i); setInput(history[i]); }
    } else if (e.key === "ArrowDown") {
      e.preventDefault();
      if (histIndex >= 0) { const i = histIndex + 1; if (i >= history.length) { setHistIndex(-1); setInput(""); } else { setHistIndex(i); setInput(history[i]); } }
    }
  };

  const lineColor: Record<LineType, string> = {
    cmd: "text-silver-100", out: "text-silver-300", ok: "text-mint", err: "text-coral", dim: "text-silver-500",
  };

  const suggestionSet = useMemo(() => SUGGESTIONS, []);

  return (
    <section id="terminal" className="relative border-y border-white/5 bg-carbon-900/60 py-20">
      <div className="mx-auto max-w-7xl px-4 sm:px-6">
        <SectionHeader
          index="// 06"
          eyebrow="TERMINAL INTERACTIVA"
          title={<>Un shell de verdad,<br /><span className="text-mint">sin instalar nada</span></>}
          sub="El mismo intérprete que usa la app: settings, cmd, dumpsys, am, pm, wm… Todo lo que escribas aquí se sincroniza con el almacén de ajustes del centro de mando."
        />

        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          {/* descripción + sugerencias */}
          <div className="flex flex-col gap-5 lg:col-span-4">
            <div className="panel-inset p-5">
              <h3 className="font-mono text-[10px] uppercase tracking-[0.26em] text-silver-500">Pruébalo en vivo</h3>
              <p className="mt-2 text-[12px] leading-relaxed text-silver-400">Haz clic en un comando y se ejecutará en la terminal:</p>
              <div className="mt-3 flex flex-wrap gap-2">
                {suggestionSet.map(s => (
                  <button key={s} onClick={() => exec(s)} className="rounded-lg border border-carbon-600 bg-carbon-800 px-2.5 py-1.5 text-left font-mono text-[9.5px] text-silver-300 transition-all hover:border-mint/40 hover:text-mint">
                    {s}
                  </button>
                ))}
              </div>
            </div>
            <div className="panel-inset p-5">
              <h3 className="font-mono text-[10px] uppercase tracking-[0.26em] text-silver-500">¿Sabías que…?</h3>
              <ul className="mt-3 space-y-2.5 text-[11.5px] leading-relaxed text-silver-400">
                <li className="flex gap-2"><CornerDownLeft size={13} className="mt-0.5 shrink-0 text-mint" /><span><code className="font-mono text-mint">settings put system pointer_speed 7</code> acelera el ratón/stylus por encima de lo que permite el ajuste rápido de Android.</span></li>
                <li className="flex gap-2"><CornerDownLeft size={13} className="mt-0.5 shrink-0 text-mint" /><span><code className="font-mono text-mint">am kill-all</code> no cierra apps abiertas: barre procesos <em>cacheados</em>, la RAM que tu celular «pierde» solo.</span></li>
                <li className="flex gap-2"><CornerDownLeft size={13} className="mt-0.5 shrink-0 text-mint" /><span>Los ajustes de <code className="font-mono text-mint">global</code> y <code className="font-mono text-mint">secure</code> sobreviven al reinicio. Los de <code className="font-mono text-mint">system</code>, también — con <code className="font-mono text-mint">settings delete</code> vuelven a null.</span></li>
              </ul>
            </div>
          </div>

          {/* ventana de terminal */}
          <div className="overflow-hidden rounded-2xl border border-carbon-600 bg-[#070809] shadow-[0_30px_80px_rgba(0,0,0,.55)] lg:col-span-8">
            <div className="flex items-center gap-2 border-b border-white/5 bg-carbon-900 px-4 py-2.5">
              <span className="h-3 w-3 rounded-full bg-coral/80" />
              <span className="h-3 w-3 rounded-full bg-amberx/80" />
              <span className="h-3 w-3 rounded-full bg-mint/80" />
              <span className="ml-3 flex items-center gap-1.5 font-mono text-[10px] uppercase tracking-[0.22em] text-silver-500"><TerminalSquare size={12} /> argentum — /system/bin/sh</span>
              <button onClick={() => setLines([])} className="ml-auto rounded p-1 text-silver-600 transition-colors hover:text-coral" aria-label="Limpiar terminal"><Trash2 size={13} /></button>
            </div>

            <div ref={scrollRef} onClick={() => inputRef.current?.focus()} className="nice-scroll scanlines h-[420px] cursor-text overflow-y-auto px-4 py-3 font-mono text-[11px] leading-[1.72]" role="log" aria-label="Salida de la terminal">
              {lines.map(l => (
                <div key={l.id} className={`whitespace-pre-wrap break-all ${lineColor[l.type]}`}>{l.text}</div>
              ))}
              {/* prompt activo */}
              <div className="flex items-center">
                <span className="shrink-0 text-mint">{prompt}&nbsp;</span>
                <input
                  ref={inputRef}
                  value={input}
                  onChange={e => setInput(e.target.value)}
                  onKeyDown={onKeyDown}
                  className="w-full bg-transparent text-silver-100 caret-[#3ddc84] outline-none"
                  autoCapitalize="off" autoCorrect="off" autoComplete="off" spellCheck={false}
                  aria-label="Entrada de comandos"
                />
              </div>
            </div>

            <div className="flex items-center justify-between border-t border-white/5 bg-carbon-900 px-4 py-2 font-mono text-[8.5px] uppercase tracking-[0.2em] text-silver-600">
              <span>su: concedido · sh: mksh · utf-8</span>
              <span className="tabular-nums">{lines.length} líneas · dispositivo: {sys.device.name}</span>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
