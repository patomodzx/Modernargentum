/**
 * Sonidos de interfaz estilo gamer (WebAudio) + vibración háptica.
 * Se activan en toggles, botones y conexiones.
 */

let ctx: AudioContext | null = null;
// Silenciado por defecto: la interfaz no debe reproducir tonos inesperados
// dentro de un WebView ni competir con el audio del juego.
let muted = true;

export function setMuted(v: boolean) {
  muted = v;
}
export function isMuted() {
  return muted;
}

function ac(): AudioContext | null {
  if (typeof window === "undefined") return null;
  if (!ctx) {
    try {
      ctx = new (window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext)();
    } catch {
      return null;
    }
  }
  if (ctx.state === "suspended") ctx.resume().catch(() => {});
  return ctx;
}

function tone(freq: number, dur: number, type: OscillatorType = "sine", gain = 0.06, when = 0) {
  if (muted) return;
  const c = ac();
  if (!c) return;
  const t = c.currentTime + when;
  const osc = c.createOscillator();
  const g = c.createGain();
  osc.type = type;
  osc.frequency.setValueAtTime(freq, t);
  g.gain.setValueAtTime(gain, t);
  g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
  osc.connect(g).connect(c.destination);
  osc.start(t);
  osc.stop(t + dur);
}

function buzz(pattern: number | number[]) {
  try {
    navigator.vibrate?.(pattern);
  } catch {
    /* noop */
  }
}

export const sfx = {
  /** clic de toggle */
  toggle(on: boolean) {
    tone(on ? 880 : 440, 0.07, "square", 0.04);
    tone(on ? 1320 : 660, 0.05, "sine", 0.03, 0.03);
    buzz(on ? 12 : 8);
  },
  /** éxito / conectado */
  success() {
    tone(523, 0.09, "sine", 0.06);
    tone(784, 0.09, "sine", 0.06, 0.08);
    tone(1046, 0.14, "sine", 0.06, 0.16);
    buzz([15, 40, 15]);
  },
  /** error / advertencia */
  error() {
    tone(220, 0.12, "sawtooth", 0.05);
    tone(180, 0.14, "sawtooth", 0.05, 0.1);
    buzz(60);
  },
  /** clic general */
  click() {
    tone(1200, 0.04, "sine", 0.03);
    buzz(6);
  },
  /** lanzar juego */
  launch() {
    tone(392, 0.08, "square", 0.05);
    tone(587, 0.08, "square", 0.05, 0.07);
    tone(880, 0.12, "square", 0.05, 0.14);
    buzz([20, 30, 20]);
  },
};
