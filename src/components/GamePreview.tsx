import { useEffect, useRef } from "react";

/**
 * Escena de "juego" dibujada en canvas a resolución reducida y escalada
 * con pixelado real — así se ve el efecto de bajar la resolución.
 */
export function GamePreview({
  scale,
  className,
  seed = 1,
  landscape = false,
}: {
  scale: number;
  className?: string;
  seed?: number;
  landscape?: boolean;
}) {
  const ref = useRef<HTMLCanvasElement>(null);
  const scaleRef = useRef(scale);
  scaleRef.current = scale;

  useEffect(() => {
    const canvas = ref.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;
    let raf = 0;
    let t = seed * 1000;

    const BASE_W = landscape ? 640 : 360;
    const BASE_H = landscape ? 360 : 640;

    const draw = () => {
      t += 16;
      const s = scaleRef.current;
      const w = Math.max(48, Math.round(BASE_W * s));
      const h = Math.max(84, Math.round(BASE_H * s));
      if (canvas.width !== w || canvas.height !== h) {
        canvas.width = w;
        canvas.height = h;
      }
      const W = canvas.width;
      const H = canvas.height;
      const u = W / BASE_W; // unidad de escala

      // cielo atardecer
      const sky = ctx.createLinearGradient(0, 0, 0, H * 0.62);
      sky.addColorStop(0, "#1b1035");
      sky.addColorStop(0.55, "#5b21b6");
      sky.addColorStop(1, "#f472b6");
      ctx.fillStyle = sky;
      ctx.fillRect(0, 0, W, H * 0.62);

      // sol
      const sunX = W * 0.68 + Math.sin(t / 3000) * W * 0.02;
      const sunY = H * 0.34;
      const sunR = 34 * u;
      const sun = ctx.createRadialGradient(sunX, sunY, 2 * u, sunX, sunY, sunR * 1.6);
      sun.addColorStop(0, "#fde68a");
      sun.addColorStop(0.5, "#fb923c");
      sun.addColorStop(1, "rgba(251,146,60,0)");
      ctx.fillStyle = sun;
      ctx.beginPath();
      ctx.arc(sunX, sunY, sunR * 1.6, 0, Math.PI * 2);
      ctx.fill();

      // estrellas
      ctx.fillStyle = "rgba(255,255,255,0.8)";
      for (let i = 0; i < 26; i++) {
        const sx = ((i * 137.5 + seed * 61) % 100) / 100 * W;
        const sy = ((i * 89.3 + seed * 23) % 100) / 100 * H * 0.3;
        ctx.fillRect(sx, sy, 1.4 * u, 1.4 * u);
      }

      // montañas lejanas
      ctx.fillStyle = "#3b0764";
      ctx.beginPath();
      ctx.moveTo(0, H * 0.62);
      for (let i = 0; i <= 8; i++) {
        const x = (i / 8) * W;
        const y = H * (0.42 + 0.1 * Math.abs(Math.sin(i * 1.7 + seed)));
        ctx.lineTo(x, y);
      }
      ctx.lineTo(W, H * 0.62);
      ctx.closePath();
      ctx.fill();

      // montañas cercanas
      ctx.fillStyle = "#1e0a3c";
      ctx.beginPath();
      ctx.moveTo(0, H * 0.62);
      for (let i = 0; i <= 6; i++) {
        const x = (i / 6) * W;
        const y = H * (0.5 + 0.08 * Math.abs(Math.cos(i * 2.3 + seed)));
        ctx.lineTo(x, y);
      }
      ctx.lineTo(W, H * 0.62);
      ctx.closePath();
      ctx.fill();

      // suelo
      const gnd = ctx.createLinearGradient(0, H * 0.62, 0, H);
      gnd.addColorStop(0, "#2a0a4a");
      gnd.addColorStop(1, "#0d0518");
      ctx.fillStyle = gnd;
      ctx.fillRect(0, H * 0.62, W, H * 0.38);

      // camino con perspectiva
      ctx.fillStyle = "#4c1d95";
      ctx.beginPath();
      ctx.moveTo(W * 0.44, H * 0.62);
      ctx.lineTo(W * 0.56, H * 0.62);
      ctx.lineTo(W * 0.92, H);
      ctx.lineTo(W * 0.08, H);
      ctx.closePath();
      ctx.fill();

      // personaje (silueta con capa)
      const px = W * 0.5 + Math.sin(t / 900) * W * 0.05;
      const py = H * 0.78 + Math.abs(Math.sin(t / 280)) * 4 * u;
      const bob = Math.sin(t / 280) * 2 * u;
      ctx.fillStyle = "#0f0f16";
      // capa
      ctx.beginPath();
      ctx.moveTo(px - 14 * u, py - 30 * u + bob);
      ctx.quadraticCurveTo(px - 20 * u, py + 6 * u, px - 8 * u, py + 10 * u);
      ctx.lineTo(px + 8 * u, py + 10 * u);
      ctx.quadraticCurveTo(px + 20 * u, py + 6 * u, px + 14 * u, py - 30 * u + bob);
      ctx.closePath();
      ctx.fill();
      // cabeza
      ctx.beginPath();
      ctx.arc(px, py - 38 * u + bob, 8 * u, 0, Math.PI * 2);
      ctx.fill();
      // arma
      ctx.fillRect(px + 10 * u, py - 26 * u + bob, 22 * u, 3 * u);
      // brillo capa
      ctx.fillStyle = "#a855f7";
      ctx.fillRect(px - 14 * u, py - 30 * u + bob, 3 * u, 34 * u);

      // HUD: minimapa
      ctx.fillStyle = "rgba(10,10,20,0.65)";
      ctx.fillRect(10 * u, 10 * u, 52 * u, 52 * u);
      ctx.strokeStyle = "rgba(168,85,247,0.8)";
      ctx.lineWidth = 1.2 * u;
      ctx.strokeRect(10 * u, 10 * u, 52 * u, 52 * u);
      ctx.fillStyle = "#e879f9";
      ctx.fillRect(28 * u, 28 * u, 5 * u, 5 * u);
      ctx.fillStyle = "#34d399";
      ctx.fillRect(44 * u, 20 * u, 4 * u, 4 * u);

      // HUD: barra de vida
      ctx.fillStyle = "rgba(10,10,20,0.65)";
      ctx.fillRect(W - 130 * u, 12 * u, 118 * u, 10 * u);
      ctx.fillStyle = "#34d399";
      ctx.fillRect(W - 128 * u, 14 * u, 88 * u, 6 * u);

      // mira central
      ctx.strokeStyle = "rgba(255,255,255,0.9)";
      ctx.lineWidth = 1.4 * u;
      const cx = W / 2;
      const cy = H * 0.46;
      ctx.beginPath();
      ctx.moveTo(cx - 12 * u, cy);
      ctx.lineTo(cx - 4 * u, cy);
      ctx.moveTo(cx + 4 * u, cy);
      ctx.lineTo(cx + 12 * u, cy);
      ctx.moveTo(cx, cy - 12 * u);
      ctx.lineTo(cx, cy - 4 * u);
      ctx.moveTo(cx, cy + 4 * u);
      ctx.lineTo(cx, cy + 12 * u);
      ctx.stroke();

      raf = requestAnimationFrame(draw);
    };
    raf = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(raf);
  }, [seed, landscape]);

  return <canvas ref={ref} className={`pixelated block h-full w-full ${className ?? ""}`} />;
}
