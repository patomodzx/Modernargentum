import { describeFluidity, type RuntimeConfig } from "./ai";

export type EngineConfig = {
  cap: number;
  renderScale: number;
  particles: number;
  aimRadius: number;
  enemyRate: number;
  dim: boolean;
  color: string;
  angle: boolean;
  roundSec: number;
};

export type LiveStats = {
  fps: number;
  low1: number;
  jank: number;
  score: number;
  lives: number;
  timeLeft: number;
  combo: number;
  heat: number;
};

export type RoundResult = {
  avgFps: number;
  low1: number;
  jank: number;
  durationSec: number;
  score: number;
  heat: number;
};

export function engineConfigFrom(c: RuntimeConfig, color: string): EngineConfig {
  const f = describeFluidity(c.fluidity);
  const cap = c.fpsCap > 0 ? c.fpsCap : f.cap;
  const modeRate = c.mode === "performance" ? 0.7 : c.mode === "battery" ? 0.6 : 1;
  return {
    cap,
    renderScale: f.scale,
    particles: f.particles,
    aimRadius: 60 + c.dpi * 0.3,
    enemyRate: modeRate,
    dim: c.mode === "battery",
    color,
    angle: c.renderer === "angle",
    roundSec: 60,
  };
}

function hexRgb(hex: string): [number, number, number] {
  const m = hex.replace("#", "");
  const full = m.length === 3 ? m.split("").map((c) => c + c).join("") : m;
  const n = parseInt(full, 16);
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

function rgba(hex: string, a: number) {
  const [r, g, b] = hexRgb(hex);
  return `rgba(${r},${g},${b},${a})`;
}

function hueOf(hex: string) {
  const [r, g, b] = hexRgb(hex).map((v) => v / 255);
  const max = Math.max(r, g, b);
  const min = Math.min(r, g, b);
  if (max === min) return 0;
  if (max === r) return (60 * ((g - b) / (max - min)) + 360) % 360;
  if (max === g) return 60 * ((b - r) / (max - min)) + 120;
  return 60 * ((r - g) / (max - min)) + 240;
}

type Bullet = { x: number; y: number; vx: number; vy: number };
type Enemy = { x: number; y: number; r: number; vy: number; phase: number; hue: number; hp: number };
type Particle = { x: number; y: number; vx: number; vy: number; life: number; max: number; color: string };
type Star = { x: number; y: number; z: number };

export class GameEngine {
  cfg: EngineConfig;
  onStats: ((s: LiveStats) => void) | null = null;
  onEnd: ((r: RoundResult) => void) | null = null;
  onAdjust: ((label: string) => void) | null = null;
  onUndo: ((label: string) => void) | null = null;
  onEvent: ((type: "hit" | "miss" | "shot") => void) | null = null;

  private ctx: CanvasRenderingContext2D | null;
  private raf = 0;
  private running = false;
  private w = 1;
  private h = 1;
  private lastUpdate = 0;
  private lastRender = 0;
  private lastEmit = 0;
  private dts: number[] = [];
  private bullets: Bullet[] = [];
  private enemies: Enemy[] = [];
  private particles: Particle[] = [];
  private stars: Star[] = [];
  private playerX = 0.5;
  private targetX = 0.5;
  private fireAcc = 0;
  private spawnAcc = 0;
  private score = 0;
  private lives = 3;
  private combo = 0;
  private comboTimer = 0;
  private elapsed = 0;
  private heat = 34;
  private flash = 0;
  private keys = new Set<string>();
  private slowFor = 0;
  private goodFor = 0;
  private adjustLevel = 0;
  private undone = false;
  private paused = false;
  private baselineFps = 0;
  private originalCfg: { particles: number; enemyRate: number; renderScale: number };
  private enemyHue: number;
  private canvas: HTMLCanvasElement;
  private aiGuard: boolean;
  private aiLearn: boolean;

  constructor(canvas: HTMLCanvasElement, cfg: EngineConfig, aiGuard: boolean, aiLearn = false) {
    this.canvas = canvas;
    this.aiGuard = aiGuard;
    this.aiLearn = aiLearn;
    this.originalCfg = { particles: cfg.particles, enemyRate: cfg.enemyRate, renderScale: cfg.renderScale };
    this.cfg = { ...cfg };
    this.ctx = canvas.getContext("2d");
    this.enemyHue = (hueOf(cfg.color) + 165) % 360;
    for (let i = 0; i < 90; i++) {
      this.stars.push({ x: Math.random(), y: Math.random(), z: 0.3 + Math.random() * 0.7 });
    }
    window.addEventListener("resize", this.resize);
    window.addEventListener("keydown", this.onKeyDown);
    window.addEventListener("keyup", this.onKeyUp);
    canvas.addEventListener("pointermove", this.onPointer);
    canvas.addEventListener("pointerdown", this.onPointer);
    this.resize();
  }

  setConfig(patch: Partial<EngineConfig>) {
    const scaleChanged = patch.renderScale !== undefined && patch.renderScale !== this.cfg.renderScale;
    this.cfg = { ...this.cfg, ...patch };
    if (scaleChanged) this.resize();
  }

  start() {
    if (this.running) return;
    this.running = true;
    this.paused = false;
    this.lastUpdate = performance.now();
    this.lastRender = 0;
    this.raf = requestAnimationFrame(this.loop);
  }

  pause() {
    this.paused = true;
  }

  resume() {
    if (!this.paused) return;
    this.paused = false;
    this.lastUpdate = performance.now();
    this.lastRender = 0;
    this.dts = [];
  }

  get isPaused() {
    return this.paused;
  }

  stop() {
    this.running = false;
    cancelAnimationFrame(this.raf);
  }

  destroy() {
    this.stop();
    window.removeEventListener("resize", this.resize);
    window.removeEventListener("keydown", this.onKeyDown);
    window.removeEventListener("keyup", this.onKeyUp);
    this.canvas.removeEventListener("pointermove", this.onPointer);
    this.canvas.removeEventListener("pointerdown", this.onPointer);
  }

  private resize = () => {
    const rect = this.canvas.getBoundingClientRect();
    const dpr = Math.min(2, window.devicePixelRatio || 1) * this.cfg.renderScale;
    this.w = Math.max(1, rect.width);
    this.h = Math.max(1, rect.height);
    this.canvas.width = Math.max(1, Math.floor(this.w * dpr));
    this.canvas.height = Math.max(1, Math.floor(this.h * dpr));
    this.ctx?.setTransform(dpr, 0, 0, dpr, 0, 0);
  };

  private onPointer = (e: PointerEvent) => {
    const rect = this.canvas.getBoundingClientRect();
    this.targetX = Math.min(0.97, Math.max(0.03, (e.clientX - rect.left) / rect.width));
  };

  private onKeyDown = (e: KeyboardEvent) => {
    if (["ArrowLeft", "ArrowRight", "ArrowUp", "ArrowDown", " "].includes(e.key)) e.preventDefault();
    this.keys.add(e.key);
  };

  private onKeyUp = (e: KeyboardEvent) => {
    this.keys.delete(e.key);
  };

  private loop = (t: number) => {
    if (!this.running) return;
    this.raf = requestAnimationFrame(this.loop);
    if (this.cfg.cap > 0 && this.lastRender && t - this.lastRender < 1000 / this.cfg.cap - 0.5) return;
    const dt = Math.min(0.05, Math.max(0.001, (t - this.lastUpdate) / 1000));
    this.lastUpdate = t;
    const rdt = this.lastRender ? t - this.lastRender : 16.7;
    this.lastRender = t;
    if (!this.paused) {
      this.dts.push(rdt);
      this.update(dt);
    }
    this.draw();
    if (t - this.lastEmit > 250) {
      this.lastEmit = t;
      this.onStats?.(this.live());
    }
  };

  private update(dt: number) {
    this.elapsed += dt;
    this.heat = Math.min(44, this.heat + dt * (0.04 + (1 - this.cfg.renderScale) * 0.12 + this.cfg.particles * 0.03));
    this.flash = Math.max(0, this.flash - dt);
    if (this.comboTimer > 0) {
      this.comboTimer -= dt;
      if (this.comboTimer <= 0) this.combo = 0;
    }
    if (this.keys.has("ArrowLeft") || this.keys.has("a")) this.targetX = Math.max(0.03, this.targetX - dt * 1.3);
    if (this.keys.has("ArrowRight") || this.keys.has("d")) this.targetX = Math.min(0.97, this.targetX + dt * 1.3);
    this.playerX += (this.targetX - this.playerX) * Math.min(1, dt * 14);
    for (const s of this.stars) {
      s.y += dt * 0.08 * s.z;
      if (s.y > 1) {
        s.y = 0;
        s.x = Math.random();
      }
    }

    const py = this.h - 56;
    const px = this.playerX * this.w;

    this.fireAcc += dt;
    if (this.fireAcc >= 0.16) {
      this.fireAcc = 0;
      let vx = 0;
      let best = Infinity;
      for (const e of this.enemies) {
        const dx = e.x - px;
        if (e.y < py && Math.abs(dx) < this.cfg.aimRadius && Math.abs(dx) < best) {
          best = Math.abs(dx);
          vx = dx;
        }
      }
      this.bullets.push({ x: px, y: py - 18, vx: Math.max(-240, Math.min(240, vx * 2.4)), vy: -720 });
      this.onEvent?.("shot");
    }

    for (const b of this.bullets) {
      b.x += b.vx * dt;
      b.y += b.vy * dt;
    }

    this.spawnAcc += dt;
    const interval = 0.75 / this.cfg.enemyRate;
    if (this.spawnAcc >= interval) {
      this.spawnAcc = 0;
      this.enemies.push({
        x: 24 + Math.random() * (this.w - 48),
        y: -20,
        r: 11 + Math.random() * 8,
        vy: 70 + Math.random() * 60 + this.elapsed * 0.6,
        phase: Math.random() * 6,
        hue: this.enemyHue + Math.random() * 40 - 20,
        hp: 1,
      });
    }

    for (const e of this.enemies) {
      e.y += e.vy * dt;
      e.x += Math.sin(this.elapsed * 2 + e.phase) * 30 * dt;
    }
    const gone = this.enemies.filter((e) => e.y > py - 10);
    if (gone.length) {
      this.lives -= gone.length;
      this.flash = 0.35;
      this.onEvent?.("miss");
      this.enemies = this.enemies.filter((e) => e.y <= py - 10);
    }

    for (const b of this.bullets) {
      for (const e of this.enemies) {
        const dx = b.x - e.x;
        const dy = b.y - e.y;
        if (dx * dx + dy * dy < (e.r + 5) * (e.r + 5)) {
          e.hp -= 1;
          b.y = -999;
          if (e.hp <= 0) {
            this.explode(e);
            this.onEvent?.("hit");
            this.score += Math.round(10 * (1 + this.combo * 0.1));
            this.combo += 1;
            this.comboTimer = 2.5;
          }
          break;
        }
      }
    }
    this.enemies = this.enemies.filter((e) => e.hp > 0);
    this.bullets = this.bullets.filter((b) => b.y > -900 && b.y < this.h + 20 && b.x > -20 && b.x < this.w + 20);

    for (const p of this.particles) {
      p.life -= dt;
      p.x += p.vx * dt;
      p.y += p.vy * dt;
      p.vy += 120 * dt;
    }
    this.particles = this.particles.filter((p) => p.life > 0);
    if (this.particles.length > 400) this.particles.splice(0, this.particles.length - 400);

    const fps = this.rollingFps();
    const target = Math.min(60, this.cfg.cap || 60);

    // "Aprender": si los FPS caen más de 8 % respecto a la línea base, deshacer el cambio al instante.
    if (this.aiLearn && !this.undone) {
      if (!this.baselineFps && this.elapsed > 3) this.baselineFps = fps;
      if (this.baselineFps && fps < this.baselineFps * 0.92) this.slowFor += dt;
      else this.slowFor = Math.max(0, this.slowFor - dt * 2);
      if (this.slowFor > 1.5) {
        this.undone = true;
        this.cfg.particles = this.originalCfg.particles;
        this.cfg.enemyRate = this.originalCfg.enemyRate;
        this.cfg.renderScale = this.originalCfg.renderScale;
        this.onUndo?.("FPS cayeron más de 8 %: cambio deshecho");
      }
    }

    if (this.aiGuard && !this.undone) {
      if (fps < target * 0.92) this.goodFor = 0;
      else this.goodFor += dt;
      if (this.slowFor > 2 && this.adjustLevel < 3) {
        this.adjustLevel += 1;
        this.slowFor = 0;
        this.cfg.particles = Math.max(0.3, this.cfg.particles * 0.6);
        this.cfg.enemyRate = Math.max(0.5, this.cfg.enemyRate * 0.75);
        this.onAdjust?.(`Efectos al ${Math.round(this.cfg.particles * 100)} % · menos enemigos`);
      } else if (fps < target * 0.85 && this.adjustLevel < 3) {
        this.slowFor += dt * 0.5;
      }
      if (this.goodFor > 5 && this.adjustLevel > 0) {
        this.adjustLevel -= 1;
        this.goodFor = 0;
        this.cfg.particles = Math.min(this.originalCfg.particles, this.cfg.particles * 1.4);
        this.onAdjust?.("Rendimiento recuperado: efectos restaurados");
      }
    }

    if (this.lives <= 0 || this.elapsed >= this.cfg.roundSec) {
      this.stop();
      this.onEnd?.(this.result());
    }
  }

  private explode(e: Enemy) {
    const n = Math.round(18 * this.cfg.particles);
    for (let i = 0; i < n; i++) {
      const a = Math.random() * Math.PI * 2;
      const sp = 60 + Math.random() * 200;
      this.particles.push({
        x: e.x,
        y: e.y,
        vx: Math.cos(a) * sp,
        vy: Math.sin(a) * sp,
        life: 0.4 + Math.random() * 0.4,
        max: 0.8,
        color: `hsl(${e.hue}, 95%, 70%)`,
      });
    }
  }

  private draw() {
    const ctx = this.ctx;
    if (!ctx) return;
    const { w, h } = this;
    const bg = ctx.createLinearGradient(0, 0, 0, h);
    bg.addColorStop(0, "#0a0a12");
    bg.addColorStop(1, rgba(this.cfg.color, 0.22));
    ctx.fillStyle = bg;
    ctx.fillRect(0, 0, w, h);

    for (const s of this.stars) {
      ctx.fillStyle = `rgba(255,255,255,${0.25 + s.z * 0.5})`;
      const r = s.z * 1.4;
      ctx.fillRect(s.x * w, s.y * h, r, r);
    }

    for (const p of this.particles) {
      ctx.globalAlpha = Math.max(0, p.life / p.max);
      ctx.fillStyle = p.color;
      ctx.fillRect(p.x - 1.5, p.y - 1.5, 3, 3);
    }
    ctx.globalAlpha = 1;

    ctx.globalCompositeOperation = this.cfg.angle ? "lighter" : "source-over";
    for (const e of this.enemies) {
      const g = ctx.createRadialGradient(e.x, e.y, e.r * 0.2, e.x, e.y, e.r);
      g.addColorStop(0, `hsla(${e.hue},95%,72%,1)`);
      g.addColorStop(1, `hsla(${e.hue},90%,45%,0.15)`);
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.arc(e.x, e.y, e.r, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.globalCompositeOperation = "source-over";

    ctx.fillStyle = "#f5f3ff";
    for (const b of this.bullets) ctx.fillRect(b.x - 1.5, b.y - 8, 3, 14);

    const px = this.playerX * w;
    const py = h - 56;
    if (this.cfg.aimRadius > 0) {
      ctx.save();
      ctx.strokeStyle = "rgba(216,180,254,0.35)";
      ctx.setLineDash([4, 7]);
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.arc(px, py, Math.min(130, this.cfg.aimRadius), 0, Math.PI * 2);
      ctx.stroke();
      ctx.restore();
    }
    ctx.save();
    ctx.shadowColor = this.cfg.color;
    ctx.shadowBlur = 18;
    ctx.fillStyle = "#ffffff";
    ctx.beginPath();
    ctx.moveTo(px, py - 18);
    ctx.lineTo(px - 14, py + 12);
    ctx.lineTo(px, py + 5);
    ctx.lineTo(px + 14, py + 12);
    ctx.closePath();
    ctx.fill();
    ctx.restore();

    if (this.cfg.dim) {
      ctx.fillStyle = "rgba(0,0,0,0.2)";
      ctx.fillRect(0, 0, w, h);
    }
    if (this.flash > 0) {
      ctx.fillStyle = `rgba(251,113,133,${this.flash})`;
      ctx.fillRect(0, 0, w, h);
    }
  }

  private rollingFps() {
    const n = Math.min(30, this.dts.length);
    if (!n) return 60;
    let s = 0;
    for (let i = this.dts.length - n; i < this.dts.length; i++) s += this.dts[i];
    return 1000 / (s / n);
  }

  private low1Of(dts: number[]) {
    const n = dts.length;
    if (n < 5) return 0;
    const sorted = [...dts].sort((a, b) => b - a);
    const k = Math.min(sorted.length, Math.max(5, Math.floor(n * 0.01)));
    let s = 0;
    for (let i = 0; i < k; i++) s += sorted[i];
    return 1000 / (s / k);
  }

  private countJank(dts: number[]) {
    if (dts.length < 10) return 0;
    const sorted = [...dts].sort((a, b) => a - b);
    const med = sorted[Math.floor(sorted.length / 2)];
    return dts.filter((d) => d > med * 1.8).length;
  }

  private live(): LiveStats {
    const recent = this.dts.slice(-120);
    return {
      fps: Math.round(this.rollingFps()),
      low1: Math.round(this.low1Of(recent)),
      jank: this.countJank(recent),
      score: this.score,
      lives: Math.max(0, this.lives),
      timeLeft: Math.max(0, Math.ceil(this.cfg.roundSec - this.elapsed)),
      combo: this.combo,
      heat: this.heat,
    };
  }

  private result(): RoundResult {
    const n = this.dts.length;
    const durationSec = Math.round(this.elapsed);
    if (!n) return { avgFps: 0, low1: 0, jank: 0, durationSec, score: this.score, heat: this.heat };
    let s = 0;
    for (const d of this.dts) s += d;
    return {
      avgFps: 1000 / (s / n),
      low1: this.low1Of(this.dts),
      jank: this.countJank(this.dts),
      durationSec,
      score: this.score,
      heat: this.heat,
    };
  }
}
