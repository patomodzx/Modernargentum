import { useEffect, useRef } from "react";
import { ArrowRight, ChevronRight, Cpu, Gauge, Rocket, ShieldCheck, Wind, Zap, Binary, Download } from "lucide-react";
import { downloadApk } from "./ApkDownload";

const TICKER = [
  "settings put global window_animation_scale 0.5",
  "settings put system peak_refresh_rate 144.0",
  "cmd power set-fixed-performance-mode-enabled true",
  "am kill-all",
  "settings put system pointer_speed 7",
  "pm trim-caches 9999999999",
  "settings put global animator_duration_scale 0.0",
  "settings put global wifi_scan_always_enabled 0",
  "setprop debug.hwui.force_gpu 1",
  "settings put global low_power 0",
];

function useParticles(ref: React.RefObject<HTMLCanvasElement | null>) {
  useEffect(() => {
    const canvas = ref.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    let w = 0, h = 0, dpr = Math.min(2, window.devicePixelRatio || 1);
    const resize = () => {
      const rect = canvas.parentElement!.getBoundingClientRect();
      w = rect.width; h = rect.height;
      canvas.width = w * dpr; canvas.height = h * dpr;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };
    resize();
    window.addEventListener("resize", resize);

    const N = 66;
    const nodes = Array.from({ length: N }, (_, i) => ({
      x: Math.random(), y: Math.random(),
      vx: (Math.random() - 0.5) * 0.00045,
      vy: (Math.random() - 0.5) * 0.00045,
      r: i % 9 === 0 ? 2.3 : 1.15 + Math.random() * 1.1,
      mint: i % 9 === 0,
    }));

    let raf = 0;
    const step = () => {
      ctx.clearRect(0, 0, w, h);
      for (const n of nodes) {
        n.x += n.vx; n.y += n.vy;
        if (n.x < 0 || n.x > 1) n.vx *= -1;
        if (n.y < 0 || n.y > 1) n.vy *= -1;
      }
      for (let i = 0; i < N; i++) {
        for (let j = i + 1; j < N; j++) {
          const a = nodes[i], b = nodes[j];
          const dx = (a.x - b.x) * w, dy = (a.y - b.y) * h;
          const dist = Math.hypot(dx, dy);
          if (dist < 110) {
            ctx.strokeStyle = `rgba(203,204,212,${(1 - dist / 110) * 0.16})`;
            ctx.lineWidth = 1;
            ctx.beginPath(); ctx.moveTo(a.x * w, a.y * h); ctx.lineTo(b.x * w, b.y * h); ctx.stroke();
          }
        }
      }
      for (const n of nodes) {
        ctx.fillStyle = n.mint ? "#3ddc84" : "rgba(231,232,236,.55)";
        ctx.beginPath(); ctx.arc(n.x * w, n.y * h, n.r, 0, Math.PI * 2); ctx.fill();
      }
      raf = requestAnimationFrame(step);
    };
    raf = requestAnimationFrame(step);

    return () => { cancelAnimationFrame(raf); window.removeEventListener("resize", resize); };
  }, [ref]);
}

export default function Hero() {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  useParticles(canvasRef);

  return (
    <section id="top" className="relative overflow-hidden dot-grid">
      <canvas ref={canvasRef} className="pointer-events-none absolute inset-0 h-full w-full" aria-hidden="true" />
      {/* halos sólidos desenfocados */}
      <div aria-hidden="true" className="pointer-events-none absolute -left-40 top-24 h-96 w-96 rounded-full bg-mint/10 blur-3xl" />
      <div aria-hidden="true" className="pointer-events-none absolute -right-40 bottom-40 h-96 w-96 rounded-full bg-silver-400/10 blur-3xl" />

      <div className="relative mx-auto grid max-w-7xl grid-cols-1 items-center gap-10 px-4 pb-16 pt-24 sm:px-6 lg:grid-cols-12 lg:gap-6 lg:pb-24 lg:pt-32">
        {/* ── Columna de texto ─────────────────────────────── */}
        <div className="lg:col-span-6">
          <div className="animate-rise inline-flex items-center gap-2 rounded-full border border-mint/25 bg-mint/8 py-1.5 pl-2 pr-3" style={{ animationDelay: ".05s" }}>
            <span className="h-2 w-2 rounded-full bg-mint animate-pulse-dot" />
            <span className="font-mono text-[10px] font-medium uppercase tracking-[0.22em] text-mint">Android 6.0+ · Shizuku o depuración inalámbrica</span>
          </div>

          <h1 className="mt-6 font-display font-extrabold leading-[1.02]">
            <span className="block text-[clamp(2.35rem,7.2vw,4.35rem)] text-silver-100 animate-rise" style={{ animationDelay: ".12s" }}>TU ANDROID,</span>
            <span className="mt-1 block text-[clamp(2.35rem,7.2vw,4.35rem)] text-outline animate-rise" style={{ animationDelay: ".2s" }}>A TODA</span>
            <span className="mt-1 flex items-center gap-4 text-[clamp(2.35rem,7.2vw,4.35rem)] text-silver-100 animate-rise" style={{ animationDelay: ".28s" }}>
              VELOCIDAD
              <Zap className="h-[0.85em] w-[0.85em] text-mint" strokeWidth={2.4} fill="#3ddc84" fillOpacity={0.25} />
            </span>
          </h1>

          <p className="mt-6 max-w-xl text-[16px] leading-relaxed text-silver-400 animate-rise" style={{ animationDelay: ".36s" }}>
            ARGENTUM activa optimizaciones <strong className="font-semibold text-silver-200">reales</strong> del sistema con un interruptor:
            animaciones instantáneas, tasa de refresco al máximo, puntero veloz, procesos bajo control.
            Funciona <strong className="font-semibold text-silver-200">incluso en celulares viejos</strong> — y sin root si usas ADB.
          </p>

          <div className="mt-8 flex flex-wrap items-center gap-3 animate-rise" style={{ animationDelay: ".44s" }}>
            <a href="#panel" className="group relative inline-flex items-center gap-2 overflow-hidden rounded-2xl bg-mint px-6 py-4 font-sans text-[15px] font-bold text-[#05281a] shadow-[0_14px_40px_rgba(61,220,132,.3)] transition-transform hover:-translate-y-0.5">
              <span aria-hidden="true" className="pointer-events-none absolute inset-y-0 w-16 bg-white/50 blur-md animate-sweep" />
              <Rocket size={18} strokeWidth={2.4} />
              Optimizar mi Android
              <ArrowRight size={17} className="transition-transform group-hover:translate-x-1" />
            </a>
            <a href="#compilar" className="inline-flex items-center gap-2 rounded-2xl border border-carbon-600 bg-carbon-850 px-6 py-4 font-sans text-[15px] font-semibold text-silver-200 transition-colors hover:border-silver-500/40 hover:text-silver-100">
              <Binary size={18} />
              Ver cómo compilar
              <ChevronRight size={16} />
            </a>
          </div>
          <button onClick={() => downloadApk()} className="mt-3 inline-flex items-center gap-1.5 font-mono text-[10px] uppercase tracking-[0.22em] text-silver-500 transition-colors hover:text-mint">
            <Download size={12} /> ↓ descargar APK directa · 5 MB · ofuscada R8
          </button>

          <p className="mt-7 animate-rise border-l-2 border-mint/40 pl-3 font-mono text-[9px] uppercase leading-relaxed tracking-[0.24em] text-silver-500" style={{ animationDelay: ".48s" }}>
            Creado por <span className="text-silver-200">PatoModzX</span> · <span className="text-mint">Team ModzX</span>
          </p>
          <div className="mt-5 flex flex-wrap items-center gap-x-7 gap-y-4 animate-rise" style={{ animationDelay: ".52s" }}>
            {[
              { n: "24", d: "ajustes reales", icon: Cpu },
              { n: "100%", d: "offline · sin cuenta", icon: ShieldCheck },
              { n: "0", d: "anuncios · 0 rastreo", icon: Wind },
            ].map(({ n, d, icon: Icon }) => (
              <div key={d} className="flex items-center gap-2.5">
                <Icon size={16} className="text-mint" />
                <div className="leading-tight">
                  <div className="font-display text-[15px] font-bold text-silver-100">{n}</div>
                  <div className="text-[10.5px] text-silver-500">{d}</div>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* ── Teléfono flotante ────────────────────────────── */}
        <div className="relative mx-auto w-full max-w-[460px] lg:col-span-6">
          <div aria-hidden="true" className="absolute left-1/2 top-1/2 -z-0 h-[420px] w-[420px] -translate-x-1/2 -translate-y-1/2 rounded-full border border-mint/10 animate-spin-slow" style={{ borderStyle: "dashed" }} />
          <div aria-hidden="true" className="absolute left-1/2 top-1/2 -z-0 h-[300px] w-[300px] -translate-x-1/2 -translate-y-1/2 rounded-full border border-silver-400/10" />

          <div className="relative animate-floaty">
            <img
              src="/images/hero-phone.jpg"
              alt="Smartphone mostrando el panel de rendimiento de ARGENTUM: FPS alto, medidores en arco y registro de comandos"
              className="mx-auto w-full max-w-[380px] rounded-[2rem] border border-silver-500/20 object-cover shadow-[0_40px_120px_rgba(0,0,0,.65),0_0_0_1px_rgba(255,255,255,.04)_inset]"
            />
            {/* chip flotante Hz */}
            <div className="absolute -right-1 top-8 animate-floaty-late rounded-2xl border border-mint/30 bg-carbon-900/90 py-2 pl-2 pr-4 shadow-[0_12px_32px_rgba(0,0,0,.5)] backdrop-blur-md sm:-right-6">
              <div className="flex items-center gap-2.5">
                <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-mint/15"><Gauge size={19} className="text-mint" /></span>
                <span className="leading-tight">
                  <span className="block font-mono text-[13px] font-bold text-silver-100">144 Hz</span>
                  <span className="block text-[9px] uppercase tracking-wider text-silver-500">Refresco fijo</span>
                </span>
              </div>
            </div>
            {/* chip animado a 0.5x */}
            <div className="absolute -left-1 top-1/3 animate-floaty rounded-2xl border border-silver-400/20 bg-carbon-900/90 px-3 py-2 shadow-[0_12px_32px_rgba(0,0,0,.5)] backdrop-blur-md sm:-left-8" style={{ animationDelay: ".8s" }}>
              <div className="flex items-center gap-2">
                <Wind size={16} className="text-silver-300" />
                <span className="font-mono text-[11px] font-semibold text-silver-200">0.5× animaciones</span>
              </div>
            </div>
            {/* mini termianl */}
            <div className="absolute -bottom-2 left-1/2 w-[92%] -translate-x-1/2 rounded-xl border border-carbon-700 bg-carbon-950/95 p-3 font-mono text-[10px] leading-relaxed shadow-[0_16px_40px_rgba(0,0,0,.6)] backdrop-blur-md">
              <div className="mb-1.5 flex items-center gap-1.5 border-b border-white/5 pb-1.5">
                <span className="h-2 w-2 rounded-full bg-coral/80" /><span className="h-2 w-2 rounded-full bg-amberx/80" /><span className="h-2 w-2 rounded-full bg-mint/80" />
                <span className="ml-1 text-[9px] uppercase tracking-widest text-silver-500">argentum — sh</span>
              </div>
              <div className="text-silver-500">root@argentum:/ <span className="text-mint">#</span> am kill-all<span className="animate-blink">▌</span></div>
              <div className="text-mint/80">214 procesos terminados · exit 0</div>
            </div>
          </div>
        </div>
      </div>

      {/* ── Ticker de comandos ─────────────────────────────── */}
      <div className="relative border-y border-white/5 bg-carbon-900/70 py-2.5 backdrop-blur-sm marquee-paused overflow-hidden" aria-hidden="true">
        <div className="animate-marquee flex w-max items-center gap-8 whitespace-nowrap pr-8">
          {[...TICKER, ...TICKER].map((cmd, i) => (
            <span key={i} className="flex items-center gap-2.5 font-mono text-[11px] text-silver-500">
              <Zap size={11} className="text-mint" />
              {cmd}
            </span>
          ))}
        </div>
      </div>
    </section>
  );
}
