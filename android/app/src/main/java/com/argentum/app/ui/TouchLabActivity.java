package com.argentum.app.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

/** Pruebas del panel táctil: zonas muertas, dedos, muestreo, pulso y toques fantasma. No necesita permisos. */
public class TouchLabActivity extends Activity {
    private static final String[] NAMES = {"Zonas muertas", "Dedos a la vez", "Velocidad de lectura", "Pulso", "Toques fantasma"};
    private static final String[] HELP = {
        "Pasa el dedo por toda la pantalla. Lo que no se encienda no responde.",
        "Apoya todos los dedos que puedas.",
        "Desliza sin levantar el dedo. Cuantos más Hz, antes responde el juego.",
        "Traza una línea sobre la guía, de izquierda a derecha.",
        "Deja el teléfono en la mesa 15 segundos sin tocarlo. Prueba también cargando."};
    private static final int[] COLORS = {Gamer.CRIMSON, Gamer.VIOLET, Gamer.CYAN, Gamer.LIME, Gamer.AMBER};
    private final String[] results = new String[NAMES.length];
    private boolean testing = false;

    @Override protected void onCreate(Bundle b) { super.onCreate(b); menu(); }

    @Override public void onBackPressed() { if (testing) menu(); else super.onBackPressed(); }

    private void menu() {
        testing = false;
        WindowInsetsController ic = getWindow().getDecorView().getWindowInsetsController();
        if (ic != null) ic.show(WindowInsets.Type.systemBars());
        LinearLayout c = Ui.screen(this, "Combat");
        c.addView(Gamer.header(this, "PANEL TÁCTIL", "LABORATORIO", "Comprueba si el problema es tu pantalla o el juego.", Gamer.CYAN));
        for (int i = 0; i < NAMES.length; i++) {
            final int k = i;
            LinearLayout card = Gamer.card(this, COLORS[i]);
            card.addView(Ui.text(this, NAMES[i], 16.5f, Ui.INK, true));
            card.addView(Ui.text(this, HELP[i], 12.5f, Ui.INK2, false));
            if (results[i] != null) card.addView(Ui.text(this, results[i], 14, COLORS[i], true));
            card.addView(Ui.button(this, results[i] == null ? "Empezar" : "Repetir", results[i] == null, v -> run(k)));
            c.addView(card);
            Ui.animateIn(card, i);
        }
        c.addView(Ui.button(this, "Ajustar respuesta táctil", false, v -> Ui.open(this, SensiActivity.class)));
    }

    private void run(int kind) {
        testing = true;
        FrameLayout f = new FrameLayout(this);
        f.addView(new Lab(this, kind));
        setContentView(f);
        WindowInsetsController ic = getWindow().getDecorView().getWindowInsetsController();
        if (ic != null) {
            ic.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            ic.hide(WindowInsets.Type.systemBars());
        }
    }

    private void finishTest(int kind, String result) {
        if (!testing) return;
        results[kind] = result;
        menu();
    }

    /** Hz a partir de los tiempos de cada muestra (ms); se quitan pausas y agrupaciones. */
    static int samplingHz(List<Long> ms) {
        if (ms.size() < 20) return 0;
        long span = 0;
        int n = 0;
        for (int i = 1; i < ms.size(); i++) {
            long d = ms.get(i) - ms.get(i - 1);
            if (d >= 0 && d < 40) { span += d; n++; }
        }
        return span <= 0 ? 0 : Math.round(n * 1000f / span);
    }

    private final class Lab extends View {
        private static final int COLS = 8, ROWS = 16;
        private final int kind, color;
        private final boolean[][] lit = new boolean[COLS][ROWS];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path trace = new Path();
        private final List<Long> times = new ArrayList<>();
        private final List<float[]> ghosts = new ArrayList<>();
        private final float[][] fingers = new float[16][2];
        private final long start = SystemClock.uptimeMillis();
        private int litCount = 0, now = 0, max = 0, hz = 0, best = 0;
        private float deviation = 0;

        Lab(Context c, int kind) {
            super(c);
            this.kind = kind;
            this.color = COLORS[kind];
            setContentDescription(HELP[kind]);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int w = getWidth(), h = getHeight(), a = e.getActionMasked();
            now = a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL ? 0 : e.getPointerCount();
            max = Math.max(max, now);
            for (int i = 0; i < Math.min(16, e.getPointerCount()); i++) { fingers[i][0] = e.getX(i); fingers[i][1] = e.getY(i); }
            if (kind == 0) {
                for (int i = 0; i < e.getPointerCount(); i++) {
                    for (int k = 0; k < e.getHistorySize(); k++) light(e.getHistoricalX(i, k), e.getHistoricalY(i, k), w, h);
                    light(e.getX(i), e.getY(i), w, h);
                }
                if (litCount == COLS * ROWS) finishTest(0, "Toda la pantalla responde");
            } else if (kind == 1) {
                if (a == MotionEvent.ACTION_UP) finishTest(1, "Detecta " + max + (max == 1 ? " dedo" : " dedos") + (max >= 10 ? ": perfecto" : max >= 5 ? ": de sobra para jugar" : ""));
            } else if (kind == 2) {
                if (a == MotionEvent.ACTION_DOWN) times.clear();
                for (int k = 0; k < e.getHistorySize(); k++) times.add(e.getHistoricalEventTime(k));
                times.add(e.getEventTime());
                while (times.size() > 120) times.remove(0);
                hz = samplingHz(times);
                best = Math.max(best, hz);
                if (a == MotionEvent.ACTION_UP && best > 0) finishTest(2, best + " Hz" + (best >= 230 ? ": nivel gamer" : best >= 110 ? ": buena" : ": básica"));
            } else if (kind == 3) {
                if (a == MotionEvent.ACTION_DOWN) { trace.reset(); trace.moveTo(e.getX(), e.getY()); deviation = 0; }
                else trace.lineTo(e.getX(), e.getY());
                deviation = Math.max(deviation, Math.abs(e.getY() - h / 2f));
                if (a == MotionEvent.ACTION_UP) finishTest(3, "Desvío máximo: " + Math.round(deviation / getResources().getDisplayMetrics().density) + " dp");
            } else if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                if (SystemClock.uptimeMillis() - start > 1500) ghosts.add(new float[]{e.getX(e.getActionIndex()), e.getY(e.getActionIndex())});
            }
            invalidate();
            return true;
        }

        private void light(float x, float y, int w, int h) {
            int c = (int) (x / w * COLS), r = (int) (y / h * ROWS);
            if (c < 0 || r < 0 || c >= COLS || r >= ROWS || lit[c][r]) return;
            lit[c][r] = true;
            litCount++;
        }

        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            cv.drawColor(0xFF07060B);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1);
            if (kind == 0) {
                float cw = w / (float) COLS, ch = h / (float) ROWS;
                for (int c = 0; c < COLS; c++) for (int r = 0; r < ROWS; r++) {
                    p.setStyle(lit[c][r] ? Paint.Style.FILL : Paint.Style.STROKE);
                    p.setColor(lit[c][r] ? Fx.alpha(color, 0.75f) : 0x33FFFFFF);
                    cv.drawRect(c * cw + 2, r * ch + 2, (c + 1) * cw - 2, (r + 1) * ch - 2, p);
                }
            } else if (kind == 3) {
                p.setColor(0x66FFFFFF);
                p.setStrokeWidth(2 * d);
                p.setPathEffect(new android.graphics.DashPathEffect(new float[]{12 * d, 8 * d}, 0));
                cv.drawLine(w * 0.06f, h / 2f, w * 0.94f, h / 2f, p);
                p.setPathEffect(null);
                p.setColor(color);
                p.setStrokeWidth(3 * d);
                cv.drawPath(trace, p);
            } else if (kind == 4) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Ui.BAD);
                for (float[] g : ghosts) cv.drawCircle(g[0], g[1], 12 * d, p);
            } else {
                p.setStrokeWidth(2.5f * d);
                p.setColor(color);
                for (int i = 0; i < Math.min(16, now); i++) {
                    cv.drawCircle(fingers[i][0], fingers[i][1], 44 * d, p);
                    cv.drawLine(fingers[i][0], 0, fingers[i][0], h, p);
                    cv.drawLine(0, fingers[i][1], w, fingers[i][1], p);
                }
            }
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(0xFFFFFFFF);
            p.setTypeface(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD));
            long left = Math.max(0, 15 - (SystemClock.uptimeMillis() - start) / 1000);
            String big = kind == 0 ? litCount * 100 / (COLS * ROWS) + " %" : kind == 1 ? String.valueOf(now) : kind == 2 ? hz + " Hz" : kind == 4 ? left + " s" : "";
            p.setTextSize(64 * d);
            cv.drawText(big, w / 2f, h * 0.32f, p);
            p.setTextSize(14 * d);
            p.setTypeface(android.graphics.Typeface.DEFAULT);
            p.setColor(0xCCFFFFFF);
            float y = h * 0.32f + 30 * d;
            for (String line : HELP[kind].split("\\. ")) { cv.drawText(line, w / 2f, y, p); y += 20 * d; }
            cv.drawText("Atrás para salir", w / 2f, h - 28 * d, p);
            if (kind == 4) {
                if (left == 0) post(() -> finishTest(4, ghosts.isEmpty() ? "Sin toques fantasma" : ghosts.size() + " toques sin tocar: prueba otro cargador o revisa el protector"));
                else postInvalidateDelayed(250);
            }
        }
    }
}
