import { useEffect, useRef } from "react";

/** Gráfico de FPS en vivo (canvas). Recibe el historial de frames. */
export function FpsChart({ history, max = 144, height = 44 }: { history: number[]; max?: number; height?: number }) {
  const ref = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = ref.current;
    if (!canvas) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = canvas.clientWidth;
    const h = height;
    if (canvas.width !== w * dpr) {
      canvas.width = w * dpr;
      canvas.height = h * dpr;
    }
    const ctx = canvas.getContext("2d");
    if (!ctx) return;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);

    // grid
    ctx.strokeStyle = "rgba(255,255,255,0.06)";
    ctx.lineWidth = 1;
    for (let i = 1; i <= 3; i++) {
      const y = (h / 4) * i;
      ctx.beginPath();
      ctx.moveTo(0, y);
      ctx.lineTo(w, y);
      ctx.stroke();
    }

    if (history.length < 2) return;
    const step = w / (history.length - 1);
    // área
    ctx.beginPath();
    history.forEach((v, i) => {
      const x = i * step;
      const y = h - (Math.min(v, max) / max) * (h - 4) - 2;
      if (i === 0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    });
    ctx.strokeStyle = "#a855f7";
    ctx.lineWidth = 1.8;
    ctx.stroke();
    ctx.lineTo(w, h);
    ctx.lineTo(0, h);
    ctx.closePath();
    const grad = ctx.createLinearGradient(0, 0, 0, h);
    grad.addColorStop(0, "rgba(168,85,247,0.35)");
    grad.addColorStop(1, "rgba(168,85,247,0)");
    ctx.fillStyle = grad;
    ctx.fill();
  }, [history, max, height]);

  return <canvas ref={ref} style={{ width: "100%", height }} className="block" />;
}
