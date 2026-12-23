package com.argentum.app.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Cinemática de arranque en Canvas (sin vídeos ni assets): carga del núcleo → implosión →
 * onda de choque → logo cromado con glitch + icono del juego y telemetría real.
 */
public final class CinematicView extends View {
    public static final int NOVA = 0, HYPER = 1, MATRIX = 2, INFERNO = 3;
    public static final float FLASH_AT = 0.56f;

    private static final int[][] PALETTE = {
            // principal, secundario, claro, fondo
            {0xFFFF1F4B, 0xFFB0B7C6, 0xFFFFE5EA, 0xFF0A0306},
            {0xFF22D3EE, 0xFF8B5CF6, 0xFFE0F7FF, 0xFF03050F},
            {0xFF34FF8E, 0xFF0EA5E9, 0xFFE5FFEF, 0xFF010805},
            {0xFFFF7A18, 0xFFEF2D2D, 0xFFFFF0DC, 0xFF0C0302},
    };

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Random rnd = new Random(7);
    private final float[][] particles = new float[140][4];
    private final int style;
    private final long duration;
    private final String title, subtitle;
    private final List<String> telemetry = new ArrayList<>();
    private final Drawable icon;
    private final Runnable onDone;
    private long start = 0;
    private boolean done = false;
    private float fixedT = -1f;

    public CinematicView(Context c, int style, long durationMs, String title, String subtitle,
                         List<String> lines, Drawable icon, Runnable onDone) {
        super(c);
        this.style = Math.max(0, Math.min(3, style));
        this.duration = Math.max(600, durationMs);
        this.title = title == null || title.isEmpty() ? "ARGENTUM" : title;
        this.subtitle = subtitle == null ? "" : subtitle;
        if (lines != null) telemetry.addAll(lines);
        this.icon = icon;
        this.onDone = onDone;
        for (float[] q : particles) {
            q[0] = rnd.nextFloat();                      // ángulo
            q[1] = 0.2f + rnd.nextFloat() * 0.8f;        // radio
            q[2] = rnd.nextFloat();                      // fase
            q[3] = 0.4f + rnd.nextFloat();               // tamaño
        }
        text.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
    }

    /** Congela la animación en un instante (vista previa estática y pruebas). */
    public void freeze(float t) { fixedT = t; invalidate(); }

    public void skip() {
        if (done) return;
        done = true;
        if (onDone != null) post(onDone);
    }

    private static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static float phase(float t, float a, float b) { return clamp((t - a) / (b - a)); }
    private static float easeOut(float x) { return 1 - (1 - x) * (1 - x) * (1 - x); }
    private static float easeIn(float x) { return x * x * x; }
    private static float overshoot(float x) { float s = 2.2f; x -= 1; return x * x * ((s + 1) * x + s) + 1; }
    private static int alpha(int color, float a) { return (color & 0x00FFFFFF) | (Math.round(clamp(a) * 255) << 24); }

    @Override protected void onDraw(Canvas cv) {
        float t;
        if (fixedT >= 0) t = fixedT;
        else {
            if (start == 0) start = SystemClock.uptimeMillis();
            t = clamp((SystemClock.uptimeMillis() - start) / (float) duration);
        }
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        float cx = w / 2f, cy = h / 2f, unit = Math.min(w, h);
        int[] c = PALETTE[style];
        float time = t * duration / 1000f;

        float out = phase(t, 0.92f, 1f);
        int save = cv.save();
        cv.scale(1 + easeIn(out) * 0.5f, 1 + easeIn(out) * 0.5f, cx, cy);

        cv.drawColor(c[3]);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, unit * 0.9f, alpha(c[0], 0.22f * phase(t, 0f, 0.3f)), 0, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);

        switch (style) {
            case HYPER: warp(cv, w, h, t, time, c); break;
            case MATRIX: matrix(cv, w, h, t, time, c); break;
            case INFERNO: embers(cv, w, h, t, time, c); break;
            default: hexGrid(cv, w, h, t, time, c);
        }

        if (t < FLASH_AT + 0.04f) core(cv, cx, cy, unit, h > w, t, time, c);

        float shock = phase(t, FLASH_AT, FLASH_AT + 0.22f);
        if (shock > 0 && shock < 1) {
            p.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 3; i++) {
                float r = easeOut(clamp(shock * (1.15f - i * 0.18f))) * unit * (1.1f - i * 0.2f);
                p.setStrokeWidth(unit * 0.03f * (1 - shock) + 1);
                p.setColor(alpha(i == 1 ? c[1] : c[0], 1 - shock));
                cv.drawCircle(cx, cy, r, p);
            }
            p.setStyle(Paint.Style.FILL);
        }

        if (t > FLASH_AT) reveal(cv, w, h, cx, cy, unit, t, time, c);

        float flash = t < FLASH_AT ? phase(t, FLASH_AT - 0.03f, FLASH_AT) : 1 - phase(t, FLASH_AT, FLASH_AT + 0.1f);
        if (flash > 0) {
            p.setColor(alpha(c[2], flash * 0.92f));
            cv.drawRect(-w, -h, 2 * w, 2 * h, p);
        }
        scanlines(cv, w, h);
        cv.restoreToCount(save);

        if (out > 0) cv.drawColor(alpha(0xFF000000, easeIn(out)));

        if (fixedT < 0) {
            if (t >= 1f) skip();
            else postInvalidateOnAnimation();
        }
    }

    private void hexPath(float x, float y, float r, float rot) {
        path.reset();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + rot;
            float px = x + (float) Math.cos(a) * r, py = y + (float) Math.sin(a) * r;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close();
    }

    private void hexGrid(Canvas cv, int w, int h, float t, float time, int[] c) {
        float r = Math.min(w, h) / 14f, dx = r * 1.5f, dy = r * 1.732f;
        float cx = w / 2f, cy = h / 2f, far = (float) Math.hypot(cx, cy);
        float wave = easeOut(phase(t, 0f, 0.35f)) * far * 1.2f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f);
        for (int col = -1; col * dx < w + dx; col++) {
            for (int row = -1; row * dy < h + dy; row++) {
                float x = col * dx, y = row * dy + ((col & 1) == 0 ? 0 : dy / 2);
                float d = (float) Math.hypot(x - cx, y - cy);
                if (d > wave) continue;
                float edge = clamp(1 - Math.abs(d - wave) / (r * 3));
                float pulse = (float) (0.5 + 0.5 * Math.sin(time * 6 - d / r));
                p.setColor(alpha(c[0], 0.06f + edge * 0.7f + pulse * 0.06f));
                hexPath(x, y, r * 0.92f, 0);
                cv.drawPath(path, p);
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void warp(Canvas cv, int w, int h, float t, float time, int[] c) {
        float cx = w / 2f, cy = h / 2f, far = (float) Math.hypot(cx, cy);
        float speed = 0.35f + 2.4f * easeIn(phase(t, 0.05f, FLASH_AT));
        p.setStrokeCap(Paint.Cap.ROUND);
        for (float[] q : particles) {
            float a = q[0] * 6.2832f;
            float z = (q[2] + time * speed * q[1]) % 1f;
            float r1 = z * z * far, r0 = Math.max(0, r1 - far * 0.14f * speed * z);
            p.setStrokeWidth(1 + z * 4 * q[3]);
            p.setColor(alpha(q[3] > 0.9f ? c[2] : (q[0] > 0.5f ? c[0] : c[1]), z));
            cv.drawLine(cx + (float) Math.cos(a) * r0, cy + (float) Math.sin(a) * r0,
                    cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1, p);
        }
        p.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 6; i++) {
            float z = (i / 6f + time * speed * 0.45f) % 1f;
            p.setStrokeWidth(1 + z * 6);
            p.setColor(alpha(c[1], z * 0.55f));
            hexPath(cx, cy, z * z * far * 1.3f, time + i * 0.2f);
            cv.drawPath(path, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    private void matrix(Canvas cv, int w, int h, float t, float time, int[] c) {
        float size = Math.min(w, h) / 26f;
        text.setTextSize(size);
        text.setTextAlign(Paint.Align.CENTER);
        String glyphs = "01ARGENTUMｱｲｳｴｵｶｷｸ<>/=+*";
        int cols = (int) (w / size) + 1;
        float fade = 1 - 0.6f * phase(t, FLASH_AT, 0.75f);
        for (int i = 0; i < cols; i++) {
            float[] q = particles[i % particles.length];
            float head = ((q[2] + time * (0.35f + q[1] * 0.6f)) % 1.3f) * h * 1.2f;
            for (int k = 0; k < 14; k++) {
                float y = head - k * size;
                if (y < -size || y > h + size) continue;
                int g = (int) ((i * 31 + k * 17 + (int) (time * 12)) % glyphs.length());
                text.setColor(alpha(k == 0 ? c[2] : c[0], (1 - k / 14f) * 0.85f * fade));
                cv.drawText(glyphs, g, g + 1, i * size + size / 2, y, text);
            }
        }
    }

    private void embers(Canvas cv, int w, int h, float t, float time, int[] c) {
        for (float[] q : particles) {
            float life = (q[2] + time * (0.3f + q[1] * 0.5f)) % 1f;
            float x = q[0] * w + (float) Math.sin(time * 3 + q[2] * 20) * 18;
            float y = h - life * h * 1.05f;
            p.setColor(alpha(q[3] > 1f ? c[2] : (q[1] > 0.6f ? c[0] : c[1]), (1 - life) * 0.9f));
            cv.drawCircle(x, y, q[3] * 3.2f * (1 - life * 0.5f) * getResources().getDisplayMetrics().density / 1.5f, p);
        }
        float crack = phase(t, 0.3f, FLASH_AT);
        if (crack > 0 && t < FLASH_AT + 0.05f) {
            Random r = new Random((long) (time * 18));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3);
            for (int b = 0; b < 3; b++) {
                double a = r.nextDouble() * Math.PI * 2;
                float x = w / 2f, y = h / 2f;
                path.reset();
                path.moveTo(x, y);
                for (int s = 1; s <= 8; s++) {
                    float step = Math.min(w, h) * 0.07f * crack;
                    x += (float) Math.cos(a) * step + (r.nextFloat() - 0.5f) * step * 1.6f;
                    y += (float) Math.sin(a) * step + (r.nextFloat() - 0.5f) * step * 1.6f;
                    path.lineTo(x, y);
                }
                p.setColor(alpha(c[2], 0.75f * crack));
                cv.drawPath(path, p);
            }
            p.setStyle(Paint.Style.FILL);
        }
    }

    private void core(Canvas cv, float cx, float cy, float unit, boolean portrait, float t, float time, int[] c) {
        float in = easeOut(phase(t, 0.04f, 0.2f));
        float charge = phase(t, 0.1f, FLASH_AT - 0.04f);
        float implode = easeIn(phase(t, FLASH_AT - 0.06f, FLASH_AT));
        float base = unit * (portrait ? 0.17f : 0.15f) * in * (1 - implode * 0.85f);
        if (base <= 1) return;

        for (float[] q : particles) {
            float k = (q[2] + time * (0.6f + charge)) % 1f;
            double a = q[0] * 6.2832 + k * 3.2;
            float r = base + (1 - k) * unit * 0.45f * q[1];
            p.setColor(alpha(q[3] > 0.9f ? c[2] : c[0], k * charge));
            cv.drawCircle(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, q[3] * 3 * k + 0.5f, p);
        }

        p.setShader(new RadialGradient(cx, cy, base * (1.4f + charge), new int[]{alpha(c[2], in), alpha(c[0], 0.75f * in), 0},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, base * (1.4f + charge), p);
        p.setShader(null);

        p.setStyle(Paint.Style.STROKE);
        float[] speed = {110, -170, 70};
        int[] segments = {3, 8, 24};
        for (int ring = 0; ring < 3; ring++) {
            float r = base * (1.25f + ring * 0.36f);
            rect.set(cx - r, cy - r, cx + r, cy + r);
            p.setStrokeWidth(unit * (ring == 0 ? 0.016f : ring == 1 ? 0.008f : 0.022f));
            p.setColor(alpha(ring == 1 ? c[1] : c[0], ring == 2 ? 0.45f : 0.95f));
            float rot = time * speed[ring] * (1 + charge * 2.5f);
            float sweep = 360f / segments[ring];
            for (int s = 0; s < segments[ring]; s++) cv.drawArc(rect, rot + s * sweep, sweep * (ring == 2 ? 0.25f : 0.6f), false, p);
        }
        float r = base * 2.55f;
        rect.set(cx - r, cy - r, cx + r, cy + r);
        p.setStrokeWidth(unit * 0.009f);
        p.setColor(alpha(c[2], 0.15f));
        cv.drawArc(rect, 0, 360, false, p);
        p.setColor(alpha(c[2], in));
        p.setStrokeCap(Paint.Cap.ROUND);
        cv.drawArc(rect, -90, 360 * charge, false, p);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);

        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(unit * 0.05f);
        text.setColor(alpha(c[2], in * (1 - implode)));
        cv.drawText("CARGANDO " + Math.round(charge * 100) + "%", cx, cy + r + unit * 0.075f, text);
    }

    private void reveal(Canvas cv, int w, int h, float cx, float cy, float unit, float t, float time, int[] c) {
        float a = phase(t, FLASH_AT, FLASH_AT + 0.08f);
        boolean portrait = h > w;
        // Distribución propia para horizontal (la altura manda) y vertical.
        float logoY = portrait ? cy - unit * 0.34f : h * 0.18f;
        float iconY = portrait ? cy + unit * 0.01f : h * 0.41f;
        float iconSize = portrait ? unit * 0.26f : h * 0.2f;
        float nameY = portrait ? cy + unit * 0.34f : h * 0.675f;
        float lineY = portrait ? nameY + unit * 0.13f : h * 0.8f;
        float lineGap = portrait ? unit * 0.048f : h * 0.062f;

        if (icon != null) {
            float size = iconSize * overshoot(phase(t, FLASH_AT + 0.02f, FLASH_AT + 0.2f));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(unit * 0.008f);
            p.setColor(alpha(c[0], a));
            hexPath(cx, iconY, size * 0.86f, (float) Math.PI / 6 + time);
            cv.drawPath(path, p);
            p.setColor(alpha(c[1], a * 0.6f));
            hexPath(cx, iconY, size * 0.98f, -time * 0.7f);
            cv.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
            icon.setBounds(Math.round(cx - size / 2), Math.round(iconY - size / 2), Math.round(cx + size / 2), Math.round(iconY + size / 2));
            icon.setAlpha(Math.round(a * 255));
            icon.draw(cv);
        } else {
            logoY = portrait ? cy - unit * 0.05f : h * 0.4f;
            nameY = logoY + unit * 0.12f;
            lineY = nameY + unit * 0.14f;
        }

        // Logo cromado con glitch
        text.setTextAlign(Paint.Align.CENTER);
        text.setLetterSpacing(0.22f);
        float ts = unit * 0.13f;
        text.setTextSize(ts);
        while (text.measureText("ARGENTUM") > w * 0.9f) text.setTextSize(ts *= 0.92f);
        float glitch = 1 - phase(t, FLASH_AT, FLASH_AT + 0.14f);
        float gx = glitch * unit * 0.025f * (float) Math.sin(time * 90);
        text.setColor(alpha(0xFF00E5FF, a * glitch));
        cv.drawText("ARGENTUM", cx - gx - 4 * glitch, logoY, text);
        text.setColor(alpha(0xFFFF0050, a * glitch));
        cv.drawText("ARGENTUM", cx + gx + 4 * glitch, logoY, text);
        float shine = -w + 3 * w * phase(t, FLASH_AT + 0.08f, 0.9f);
        text.setShader(new LinearGradient(shine - w * 0.3f, 0, shine + w * 0.3f, 0,
                new int[]{0xFFB8C0D0, 0xFFFFFFFF, c[0], 0xFFB8C0D0}, null, Shader.TileMode.CLAMP));
        text.setAlpha(Math.round(a * 255));
        cv.drawText("ARGENTUM", cx, logoY, text);
        text.setShader(null);
        text.setLetterSpacing(0f);

        text.setTextSize(unit * 0.062f);
        while (text.measureText(title) > w * 0.9f && text.getTextSize() > 12) text.setTextSize(text.getTextSize() * 0.92f);
        text.setColor(alpha(c[2], phase(t, FLASH_AT + 0.08f, FLASH_AT + 0.16f)));
        cv.drawText(title, cx, nameY, text);
        text.setTextSize(unit * 0.034f);
        text.setColor(alpha(c[1], phase(t, FLASH_AT + 0.1f, FLASH_AT + 0.18f)));
        cv.drawText(subtitle, cx, nameY + unit * 0.055f, text);

        // Telemetría real escrita a máquina
        float type = phase(t, FLASH_AT + 0.1f, 0.88f);
        int total = 0;
        for (String s : telemetry) total += s.length();
        int budget = Math.round(type * total);
        text.setTextSize(unit * 0.033f);
        float y = lineY;
        for (String s : telemetry) {
            if (budget <= 0) break;
            String shown = s.substring(0, Math.min(budget, s.length()));
            budget -= s.length();
            text.setColor(alpha(0xFFFFFFFF, 0.82f));
            cv.drawText("▸ " + shown, cx, y, text);
            y += lineGap;
        }

        // Barras de esquina HUD
        p.setColor(alpha(c[0], a));
        float m = unit * 0.05f, len = unit * 0.16f * easeOut(a), th = unit * 0.008f;
        cv.drawRect(m, m, m + len, m + th, p);
        cv.drawRect(m, m, m + th, m + len, p);
        cv.drawRect(w - m - len, m, w - m, m + th, p);
        cv.drawRect(w - m - th, m, w - m, m + len, p);
        cv.drawRect(m, h - m - th, m + len, h - m, p);
        cv.drawRect(m, h - m - len, m + th, h - m, p);
        cv.drawRect(w - m - len, h - m - th, w - m, h - m, p);
        cv.drawRect(w - m - th, h - m - len, w - m, h - m, p);
    }

    private Bitmap scan;
    private Paint scanPaint;

    private void scanlines(Canvas cv, int w, int h) {
        if (scan == null) {
            scan = Bitmap.createBitmap(1, 4, Bitmap.Config.ARGB_8888);
            scan.setPixel(0, 0, 0x30000000);
            scanPaint = new Paint();
            scanPaint.setShader(new android.graphics.BitmapShader(scan, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        }
        cv.drawRect(0, 0, w, h, scanPaint);
    }

    public static int styleFor(String fx) {
        if ("hyper".equals(fx) || "tunnel".equals(fx)) return HYPER;
        if ("matrix".equals(fx) || "cryo".equals(fx)) return MATRIX;
        if ("inferno".equals(fx) || "diablo".equals(fx)) return INFERNO;
        return NOVA;
    }

    public static int accent(int style) { return PALETTE[Math.max(0, Math.min(3, style))][0]; }
    public static int black() { return Color.BLACK; }
}
