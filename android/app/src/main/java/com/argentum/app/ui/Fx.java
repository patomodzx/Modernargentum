package com.argentum.app.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;

import com.argentum.app.core.ThemeEngine;

import java.util.Random;

/** Efectos de interfaz: fondo vivo, reactor de encendido, iconos vectoriales, brillo y gráficas. */
final class Fx {
    private Fx() {}

    static int alpha(int color, float a) { return (color & 0x00FFFFFF) | (Math.round(Math.max(0, Math.min(1, a)) * 255) << 24); }

    static boolean motion() { return ValueAnimator.areAnimatorsEnabled(); }

    /** Fondo de todas las pantallas: conserva los cristales del tema y añade deriva, brasas y barrido. 30 cuadros/s. */
    static final class Backdrop extends View {
        private static final int N = 26;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ThemeEngine.Theme th;
        private final Path shard = new Path();
        private final float[][] ember = new float[N][4];
        private final Matrix m = new Matrix();
        private Shader base, orbA, orbB, scan;
        private int w, h;

        Backdrop(Context c) {
            super(c);
            th = ThemeEngine.current(c);
            Random r = new Random(11);
            for (float[] e : ember) { e[0] = r.nextFloat(); e[1] = r.nextFloat(); e[2] = 0.35f + r.nextFloat() * 0.65f; e[3] = r.nextFloat() * 6.28f; }
        }

        @Override protected void onSizeChanged(int nw, int nh, int ow, int oh) {
            w = nw; h = nh;
            if (w == 0 || h == 0) return;
            float s = Math.min(w, h);
            base = new LinearGradient(0, 0, w, h, th.bgTop, th.bgBottom, Shader.TileMode.CLAMP);
            orbA = new RadialGradient(0, 0, s * 0.55f, new int[]{alpha(th.accent, 0.30f), alpha(th.accent, 0.12f), 0}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP);
            orbB = new RadialGradient(0, 0, s * 0.62f, new int[]{alpha(th.accent2, 0.22f), alpha(th.accent2, 0.08f), 0}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP);
            scan = new LinearGradient(0, 0, 0, h * 0.16f, new int[]{0, alpha(th.accent2, 0.05f), alpha(th.accent2, 0.16f)}, new float[]{0, 0.9f, 1}, Shader.TileMode.CLAMP);
            shard.reset();
            shard.moveTo(w * 0.6f, 0); shard.lineTo(w, h * 0.25f); shard.lineTo(w * 0.72f, h * 0.42f); shard.close();
        }

        private void at(Shader s, float x, float y) { m.setTranslate(x, y); s.setLocalMatrix(m); p.setShader(s); }

        @Override protected void onDraw(Canvas cv) {
            if (base == null) return;
            boolean live = motion();
            float t = live ? SystemClock.uptimeMillis() / 1000f : 0;
            float dp = getResources().getDisplayMetrics().density;
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(255);
            p.setShader(base);
            cv.drawRect(0, 0, w, h, p);
            float s = Math.min(w, h);
            at(orbA, w * 0.85f + (float) Math.sin(t * 0.21) * s * 0.09f, h * 0.14f + (float) Math.cos(t * 0.17) * s * 0.07f);
            cv.drawRect(0, 0, w, h, p);
            at(orbB, w * 0.12f + (float) Math.cos(t * 0.15) * s * 0.10f, h * 0.72f + (float) Math.sin(t * 0.19) * s * 0.08f);
            cv.drawRect(0, 0, w, h, p);
            p.setShader(null);
            p.setColor(0x0CFFFFFF);
            cv.drawPath(shard, p);
            for (float[] e : ember) {
                float life = (e[1] + t * 0.035f * e[2]) % 1f;
                float x = e[0] * w + (float) Math.sin(t * 0.6 + e[3]) * 10 * dp;
                float a = (float) Math.sin(life * Math.PI) * 0.55f * e[2];
                p.setColor(alpha(e[2] > 0.75f ? th.soft : th.accent2, a));
                cv.drawCircle(x, h - life * h, (0.7f + e[2]) * dp, p);
            }
            if (live) {
                float cycle = (t % 9f) / 3.2f;
                if (cycle < 1f) {
                    float y = cycle * h * 1.2f - h * 0.16f;
                    at(scan, 0, y);
                    cv.drawRect(0, y, w, y + h * 0.16f, p);
                    p.setShader(null);
                }
                postInvalidateDelayed(33);
            }
        }
    }

    /** Botón de encendido de toda la app. Apagado respira; al encender carga, golpea y gira. */
    static final class Reactor extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final ThemeEngine.Theme th;
        private boolean on, busy;
        private String label = "ACTIVAR", sub = "";
        private float level = 0, shock = 1;
        private long last = SystemClock.uptimeMillis();
        private float spin = 0;
        private Shader glow;
        private float glowR = 0;

        Reactor(Context c, boolean on) {
            super(c);
            this.on = on;
            level = on ? 1 : 0;
            th = ThemeEngine.current(c);
            setClickable(true);
            setFocusable(true);
        }

        void set(boolean on, boolean busy, String label, String sub) {
            if (on && !this.on) { shock = 0; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); }
            this.on = on;
            this.busy = busy;
            this.label = label;
            this.sub = sub;
            setContentDescription(label + ". " + sub);
            invalidate();
        }

        @Override protected void onMeasure(int ws, int hs) {
            int w = MeasureSpec.getSize(ws);
            setMeasuredDimension(w, Math.min(w, Math.round(228 * getResources().getDisplayMetrics().density)));
        }

        @Override protected void onDraw(Canvas cv) {
            float dp = getResources().getDisplayMetrics().density;
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(0.1f, (now - last) / 1000f);
            last = now;
            boolean live = motion();
            float goal = busy ? 0.75f : on ? 1 : 0;
            level = live ? level + (goal - level) * Math.min(1, dt * 3.5f) : goal;
            spin += dt * (14 + level * (busy ? 420 : 70));
            if (shock < 1) shock = Math.min(1, shock + dt * 1.6f);

            float cx = getWidth() / 2f, cy = getHeight() / 2f, R = getHeight() * 0.36f;
            float breath = live ? (float) (0.5 + 0.5 * Math.sin(now / 900.0)) : 0.5f;
            int hot = blend(0xFF6B6880, th.accent2, level), core = blend(0xFF2A2838, th.accent, level);
            if (isPressed()) R *= 0.965f;

            if (glow == null || glowR != R) {
                glowR = R;
                glow = new RadialGradient(cx, cy, R * 1.45f, new int[]{alpha(th.accent, 0.75f), alpha(th.accent2, 0.22f), 0}, new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP);
            }
            p.setStyle(Paint.Style.FILL);
            p.setShader(glow);
            p.setAlpha(Math.round(255 * (0.14f + 0.12f * breath + 0.55f * level)));
            cv.drawCircle(cx, cy, R * 1.45f, p);
            p.setShader(null);

            // Líneas de potencia hacia los lados
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.4f * dp);
            for (int side = -1; side <= 1; side += 2) for (int i = -2; i <= 2; i++) {
                float y = cy + i * R * 0.24f, x0 = cx + side * (float) Math.sqrt(Math.max(0, R * R * 1.32f - (y - cy) * (y - cy)));
                float x1 = side < 0 ? 0 : getWidth();
                p.setColor(alpha(hot, 0.10f + 0.14f * level));
                cv.drawLine(x0, y, x1, y, p);
                if (level > 0.2f && live) {
                    float k = (now / 1400f + i * 0.23f + 5) % 1f;
                    float x = x1 + (x0 - x1) * k;
                    p.setColor(alpha(th.soft, 0.8f * level * (float) Math.sin(k * Math.PI)));
                    cv.drawLine(x, y, x - side * -18 * dp, y, p);
                }
            }

            p.setStrokeWidth(7 * dp);
            r.set(cx - R, cy - R, cx + R, cy + R);
            for (int i = 0; i < 36; i++) {
                float lit = i / 36f <= level ? 1 : 0.18f;
                p.setColor(alpha(hot, lit * 0.95f));
                cv.drawArc(r, -90 + i * 10 + 1.5f, 7, false, p);
            }
            float r2 = R * 0.84f;
            r.set(cx - r2, cy - r2, cx + r2, cy + r2);
            p.setStrokeWidth(2.4f * dp);
            p.setColor(alpha(th.soft, 0.35f + 0.6f * level));
            for (int i = 0; i < 3; i++) cv.drawArc(r, spin + i * 120, 64, false, p);
            float r3 = R * 0.74f;
            r.set(cx - r3, cy - r3, cx + r3, cy + r3);
            p.setStrokeWidth(1.4f * dp);
            p.setColor(alpha(hot, 0.55f));
            for (int i = 0; i < 6; i++) cv.drawArc(r, -spin * 0.6f + i * 60, 34, false, p);

            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(cx, cy - R * 0.2f, R * 0.72f, blend(core, 0xFFFFFFFF, 0.16f * level), blend(core, 0xFF07060B, 0.72f), Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, R * 0.64f, p);
            p.setShader(null);

            // Símbolo de encendido
            float s = R * 0.17f, py = cy - R * 0.2f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(3.4f * dp);
            p.setColor(blend(0xFFB6B1C2, 0xFFFFFFFF, level));
            r.set(cx - s, py - s, cx + s, py + s);
            cv.drawArc(r, -58, 296, false, p);
            cv.drawLine(cx, py - s * 1.3f, cx, py - s * 0.15f, p);
            p.setStrokeCap(Paint.Cap.BUTT);

            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            p.setLetterSpacing(0.08f);
            p.setTextSize(R * 0.2f);
            p.setColor(0xFFFFFFFF);
            cv.drawText(label, cx, cy + R * 0.2f, p);
            p.setLetterSpacing(0);
            p.setTypeface(Typeface.DEFAULT);
            p.setTextSize(Math.max(9.5f * dp, R * 0.115f));
            p.setColor(alpha(0xFFFFFFFF, 0.72f));
            cv.drawText(sub, cx, cy + R * 0.38f, p);

            if (shock < 1) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(5 * dp * (1 - shock));
                p.setColor(alpha(th.soft, 1 - shock));
                cv.drawCircle(cx, cy, R * (0.7f + shock * 1.5f), p);
                p.setStyle(Paint.Style.FILL);
            }
            if (live) postInvalidateDelayed(busy || shock < 1 || Math.abs(goal - level) > 0.02f ? 16 : 33);
        }
    }

    static int blend(int a, int b, float k) {
        k = Math.max(0, Math.min(1, k));
        return Color.rgb(Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * k),
                Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * k),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k));
    }

    /** Destello que cruza los botones principales de vez en cuando. */
    static final class Shine extends Drawable implements Runnable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final float radius;
        private final long offset = Math.round(Math.random() * 1500);
        Shine(float radius) { this.radius = radius; }

        @Override protected void onBoundsChange(android.graphics.Rect b) {
            clip.reset();
            clip.addRoundRect(new RectF(b), radius, radius, Path.Direction.CW);
            p.setShader(new LinearGradient(0, 0, b.height(), 0, new int[]{0, 0x3DFFFFFF, 0}, null, Shader.TileMode.CLAMP));
        }

        @Override public void draw(Canvas cv) {
            if (!motion()) return;
            android.graphics.Rect b = getBounds();
            float k = ((SystemClock.uptimeMillis() + offset) % 4200) / 900f;
            if (k < 1) {
                cv.save();
                cv.clipPath(clip);
                cv.translate(b.left - b.height() * 1.5f + k * (b.width() + b.height() * 3f), b.top);
                cv.skew(-0.35f, 0);
                cv.drawRect(0, 0, b.height(), b.height(), p);
                cv.restore();
                scheduleSelf(this, SystemClock.uptimeMillis() + 16);
            } else scheduleSelf(this, SystemClock.uptimeMillis() + Math.max(16, Math.round((4200 / 900f - k) * 900)));
        }

        @Override public void run() { invalidateSelf(); }
        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Iconos propios de trazo, para no depender de símbolos de la fuente del teléfono. */
    static final class Glyph extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();
        private final String kind;

        Glyph(Context c, String kind, int color) {
            super(c);
            this.kind = kind;
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        private void line(Canvas cv, float x0, float y0, float x1, float y1) { cv.drawLine(x0, y0, x1, y1, p); }

        private void poly(Canvas cv, boolean close, float... v) {
            path.reset();
            path.moveTo(v[0], v[1]);
            for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]);
            if (close) path.close();
            cv.drawPath(path, p);
        }

        @Override protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth(), getHeight()) / 24f;
            cv.translate((getWidth() - 24 * s) / 2, (getHeight() - 24 * s) / 2);
            cv.scale(s, s);
            p.setStrokeWidth(1.8f);
            switch (kind) {
                case "home": poly(cv, false, 3, 11, 12, 4, 21, 11); poly(cv, false, 6, 10, 6, 20, 18, 20, 18, 10); break;
                case "pad": r.set(3, 7, 21, 18); cv.drawRoundRect(r, 5.5f, 5.5f, p); line(cv, 8, 10.5f, 8, 14.5f); line(cv, 6, 12.5f, 10, 12.5f); cv.drawPoint(15, 14, p); cv.drawPoint(17.5f, 11, p); break;
                case "terminal": r.set(3, 5, 21, 19); cv.drawRoundRect(r, 3, 3, p); poly(cv, false, 7, 9.5f, 10, 12, 7, 14.5f); line(cv, 12.5f, 14.5f, 16.5f, 14.5f); break;
                case "layers": poly(cv, true, 12, 3.5f, 21, 8.5f, 12, 13.5f, 3, 8.5f); poly(cv, false, 3, 12.5f, 12, 17.5f, 21, 12.5f); poly(cv, false, 3, 16, 12, 21, 21, 16); break;
                case "gear": cv.drawCircle(12, 12, 3.2f, p); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; line(cv, 12 + 6 * (float) Math.cos(a), 12 + 6 * (float) Math.sin(a), 12 + 8.6f * (float) Math.cos(a), 12 + 8.6f * (float) Math.sin(a)); } cv.drawCircle(12, 12, 6, p); break;
                case "aim": cv.drawCircle(12, 12, 6.5f, p); line(cv, 12, 2.5f, 12, 7.5f); line(cv, 12, 16.5f, 12, 21.5f); line(cv, 2.5f, 12, 7.5f, 12); line(cv, 16.5f, 12, 21.5f, 12); cv.drawPoint(12, 12, p); break;
                case "combo": cv.drawCircle(6, 17, 2.6f, p); cv.drawCircle(18, 7, 2.6f, p); path.reset(); path.moveTo(8.5f, 16); path.cubicTo(15, 15, 9, 9, 15.5f, 8); cv.drawPath(path, p); poly(cv, false, 16, 15, 20, 17.5f, 16, 20); break;
                case "pixels": r.set(3.5f, 3.5f, 20.5f, 20.5f); cv.drawRect(r, p); line(cv, 12, 3.5f, 12, 20.5f); line(cv, 3.5f, 12, 20.5f, 12); p.setStyle(Paint.Style.FILL); cv.drawRect(12.8f, 4.4f, 19.6f, 11.2f, p); cv.drawRect(4.4f, 12.8f, 11.2f, 19.6f, p); p.setStyle(Paint.Style.STROKE); break;
                case "screen": r.set(3, 4, 21, 17); cv.drawRoundRect(r, 2, 2, p); line(cv, 8, 20.5f, 16, 20.5f); poly(cv, false, 7, 10, 7, 8, 9, 8); poly(cv, false, 15, 13, 17, 13, 17, 11); break;
                case "undo": r.set(5, 6, 19, 20); cv.drawArc(r, -140, 280, false, p); poly(cv, false, 5, 3.5f, 5.4f, 8.8f, 10.6f, 8.6f); break;
                case "film": r.set(3, 5, 21, 19); cv.drawRoundRect(r, 2, 2, p); poly(cv, true, 10, 9, 15, 12, 10, 15); break;
                case "bolt": poly(cv, true, 13, 2.5f, 5, 13.5f, 11, 13.5f, 10, 21.5f, 19, 10, 13, 10); break;
                case "pulse": poly(cv, false, 2.5f, 12, 7, 12, 9.5f, 5, 14, 19, 16.5f, 12, 21.5f, 12); break;
                case "finger": cv.drawCircle(12, 8, 2.4f, p); r.set(6.5f, 2.5f, 17.5f, 13.5f); cv.drawArc(r, 150, 240, false, p); line(cv, 12, 11, 12, 21); poly(cv, false, 8.5f, 17, 12, 21, 15.5f, 17); break;
                default: cv.drawCircle(12, 12, 7, p);
            }
        }
    }

    /** Línea de tiempo con los últimos valores. */
    static final class Graph extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float[] v = new float[60];
        private int n = 0;
        private final int color;
        private final float minSpan;

        Graph(Context c, int color, float minSpan) { super(c); this.color = color; this.minSpan = minSpan; }

        void add(float x) {
            if (Float.isNaN(x)) return;
            if (n == v.length) System.arraycopy(v, 1, v, 0, --n);
            v[n++] = x;
            invalidate();
        }

        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            p.setStyle(Paint.Style.STROKE);
            p.setShader(null);
            p.setStrokeWidth(1);
            p.setColor(0x18FFFFFF);
            for (int i = 1; i < 4; i++) cv.drawLine(0, h * i / 4f, w, h * i / 4f, p);
            if (n < 2) return;
            float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
            for (int i = 0; i < n; i++) { lo = Math.min(lo, v[i]); hi = Math.max(hi, v[i]); }
            float mid = (lo + hi) / 2, span = Math.max(minSpan, hi - lo) * 1.2f;
            path.reset();
            for (int i = 0; i < n; i++) {
                float x = w * i / (float) (v.length - 1), y = h / 2f - (v[i] - mid) / span * h;
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            float d = getResources().getDisplayMetrics().density;
            p.setStrokeWidth(2.2f * d);
            p.setColor(color);
            cv.drawPath(path, p);
            float ex = w * (n - 1) / (float) (v.length - 1), ey = h / 2f - (v[n - 1] - mid) / span * h;
            path.lineTo(ex, h);
            path.lineTo(0, h);
            path.close();
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, 0, 0, h, alpha(color, 0.35f), 0, Shader.TileMode.CLAMP));
            cv.drawPath(path, p);
            p.setShader(null);
            p.setColor(0xFFFFFFFF);
            cv.drawCircle(ex, ey, 3 * d, p);
        }
    }

    static SweepGradient sweep(float cx, float cy, int a, int b) { return new SweepGradient(cx, cy, new int[]{a, b, a}, null); }
}
