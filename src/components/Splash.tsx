import { useEffect, useMemo, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { PlanetLogo } from "./ui";

const BOOT_LINES = [
  "> cargando núcleo ARGENTUM…",
  "> shizuku: esperando emparejamiento",
  "> adb: sesión lista",
  "> burbuja gamer: armada",
  "> IA: cerebro despierto",
];

export function Splash() {
  const [show, setShow] = useState(true);
  const [gone, setGone] = useState(false);
  const [lines, setLines] = useState(0);

  useEffect(() => {
    const timers = BOOT_LINES.map((_, i) => setTimeout(() => setLines(i + 1), 560 * (i + 1)));
    const t1 = setTimeout(() => setShow(false), 3800);
    const t2 = setTimeout(() => setGone(true), 4300);
    return () => {
      timers.forEach(clearTimeout);
      clearTimeout(t1);
      clearTimeout(t2);
    };
  }, []);

  const particles = useMemo(
    () =>
      Array.from({ length: 30 }).map((_, i) => ({
        id: i,
        x: Math.random() * 100,
        y: Math.random() * 100,
        s: 1.5 + Math.random() * 2.5,
        d: 2.4 + Math.random() * 3,
        delay: Math.random() * 2,
      })),
    []
  );

  if (gone) return null;

  const word = "ARGENTUM".split("");

  return (
    <AnimatePresence>
      {show && (
        <motion.div
          exit={{ opacity: 0, scale: 1.08, filter: "blur(6px)" }}
          transition={{ duration: 0.5, ease: "easeInOut" }}
          className="fixed inset-0 z-[100] flex flex-col items-center justify-center overflow-hidden bg-[#07070b]"
        >
          <div className="dot-grid absolute inset-0 opacity-50 [mask-image:radial-gradient(circle_at_center,black,transparent_75%)]" />
          <div className="absolute h-[460px] w-[460px] rounded-full bg-violet/25 blur-[130px]" />
          <div className="absolute h-[260px] w-[260px] rounded-full bg-cyan-500/10 blur-[100px]" />

          {particles.map((p) => (
            <motion.span
              key={p.id}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: [0, 0.9, 0.3], y: -30 }}
              transition={{ duration: p.d, delay: p.delay, repeat: Infinity, ease: "easeInOut" }}
              className="absolute rounded-full bg-violet2"
              style={{ left: `${p.x}%`, top: `${p.y}%`, width: p.s, height: p.s }}
            />
          ))}

          <div className="relative">
            <motion.div
              initial={{ scale: 0.4, opacity: 0, rotate: -12 }}
              animate={{ scale: 1, opacity: 1, rotate: 0 }}
              transition={{ type: "spring", stiffness: 150, damping: 15 }}
              className="logo-breathe relative"
            >
              <PlanetLogo size={128} />
            </motion.div>
            <motion.div
              initial={{ opacity: 0, scale: 0.7 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ delay: 0.35, type: "spring", stiffness: 200, damping: 18 }}
              className="ring-spin pointer-events-none absolute -inset-5 rounded-full border border-dashed border-violet2/40"
            />
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ delay: 0.6 }}
              className="pointer-events-none absolute -inset-11 rounded-full border border-white/5"
            />
          </div>

          <div className="relative mt-7 font-display text-[36px] font-700 tracking-[0.32em] text-white">
            {word.map((l, i) => (
              <span key={i} className="letter-in" style={{ animationDelay: `${0.3 + i * 0.07}s` }}>
                {l}
              </span>
            ))}
          </div>
          <motion.p
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 1 }}
            className="relative mt-2 font-mono text-[11px] tracking-[0.34em] text-zinc-500"
          >
            JUEGOS Y RENDIMIENTO
          </motion.p>

          {/* Secuencia de arranque */}
          <div className="relative mt-7 h-[92px] w-64 font-mono text-[10.5px] leading-[1.9] text-zinc-500">
            {BOOT_LINES.slice(0, lines).map((l, i) => (
              <motion.div
                key={l}
                initial={{ opacity: 0, x: -8 }}
                animate={{ opacity: 1, x: 0 }}
                className={i === lines - 1 ? "text-violet2" : ""}
              >
                {l}
              </motion.div>
            ))}
            {lines < BOOT_LINES.length && (
              <span className="term-cursor inline-block h-[12px] w-[7px] bg-violet2" />
            )}
          </div>

          <div className="relative mt-4 h-[5px] w-56 overflow-hidden rounded-full bg-white/8">
            <div className="boot-bar h-full w-1/3 rounded-full bg-gradient-to-r from-violet via-pink to-cyan-400" />
          </div>

          <motion.p
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 1.8 }}
            className="absolute bottom-10 font-mono text-[10px] tracking-[0.25em] text-zinc-600"
          >
            MODZX · v1.0
          </motion.p>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
