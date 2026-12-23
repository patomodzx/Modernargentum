package com.argentum.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Componentes gamer compartidos por las pantallas del Centro de Combate. */
final class Gamer {
    static final int CRIMSON = 0xFFFF2D55;
    static final int CYAN = 0xFF22D3EE;
    static final int LIME = 0xFF7CFF6B;
    static final int AMBER = 0xFFFFB020;
    static final int VIOLET = 0xFFA855F7;
    static final int STEEL = 0xFFB0B7C6;

    private Gamer() {}

    interface ValueChange { void on(float v); }
    interface Format { String of(float v); }

    static View header(Context c, String kicker, String title, String desc, int accent) {
        LinearLayout box = Ui.column(c, 0);
        TextView k = Ui.text(c, kicker, 11.5f, accent, true);
        k.setLetterSpacing(0.32f);
        box.addView(k);
        TextView t = Ui.text(c, title, 30, Ui.INK, true);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC));
        box.addView(t);
        box.addView(new Slash(c, accent), new LinearLayout.LayoutParams(Ui.dp(c, 96), Ui.dp(c, 6)));
        if (desc != null) {
            TextView d = Ui.body(c, desc);
            d.setPadding(0, Ui.dp(c, 8), 0, Ui.dp(c, 4));
            box.addView(d);
        }
        return box;
    }

    /** Barra diagonal tipo HUD bajo los títulos. */
    static final class Slash extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final int color;
        Slash(Context c, int color) { super(c); this.color = color; }
        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            p.setShader(new LinearGradient(0, 0, w, 0, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
            path.reset();
            path.moveTo(h, 0);
            path.lineTo(w, 0);
            path.lineTo(w - h, h);
            path.lineTo(0, h);
            path.close();
            cv.drawPath(path, p);
        }
    }

    static LinearLayout card(Context c, int accent) {
        LinearLayout l = Ui.column(c, 16);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xF214121C, 0xF20B0A11});
        d.setCornerRadii(new float[]{Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 22), Ui.dp(c, 22), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 22), Ui.dp(c, 22)});
        d.setStroke(Ui.dp(c, 1), (accent & 0x00FFFFFF) | 0x66000000);
        l.setBackground(d);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, Ui.dp(c, 8), 0, Ui.dp(c, 6));
        l.setLayoutParams(p);
        return l;
    }

    static TextView label(Context c, String s, int color) {
        TextView t = Ui.text(c, s, 12, color, true);
        t.setLetterSpacing(0.14f);
        t.setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 6));
        return t;
    }

    static View slider(Context c, String name, float min, float max, float step, float value, int accent, Format f, ValueChange cb) {
        LinearLayout box = Ui.column(c, 0);
        LinearLayout row = Ui.row(c);
        TextView n = Ui.text(c, name, 14, Ui.INK2, true);
        TextView v = Ui.text(c, f.of(value), 18, accent, true);
        v.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        row.addView(n, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(v);
        box.addView(row);
        SeekBar s = new SeekBar(c);
        int steps = Math.round((max - min) / step);
        s.setMax(steps);
        s.setProgress(Math.round((value - min) / step));
        s.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
        s.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        s.setContentDescription(name);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                float val = Math.round((min + progress * step) * 1000f) / 1000f;
                v.setText(f.of(val));
                if (fromUser) bar.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                if (fromUser) cb.on(val);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        box.addView(s);
        return box;
    }

    /** Chips en filas de hasta perRow elementos. */
    static View chips(Context c, String[] labels, int selected, int accent, int perRow, IntConsumer pick) {
        LinearLayout box = Ui.column(c, 0);
        LinearLayout row = null;
        for (int i = 0; i < labels.length; i++) {
            if (i % perRow == 0) {
                row = Ui.row(c);
                row.setPadding(0, Ui.dp(c, 3), 0, Ui.dp(c, 3));
                box.addView(row);
            }
            boolean on = i == selected;
            TextView t = Ui.text(c, labels[i], 12.5f, on ? 0xFFFFFFFF : Ui.INK2, on);
            t.setGravity(Gravity.CENTER);
            GradientDrawable d = new GradientDrawable();
            d.setColor(on ? (accent & 0x00FFFFFF) | 0x55000000 : 0xFF1A1823);
            d.setCornerRadius(Ui.dp(c, 10));
            d.setStroke(Ui.dp(c, 1), on ? accent : 0xFF2C2938);
            t.setBackground(d);
            t.setPadding(Ui.dp(c, 6), Ui.dp(c, 10), Ui.dp(c, 6), Ui.dp(c, 10));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            p.setMargins(Ui.dp(c, 3), 0, Ui.dp(c, 3), 0);
            final int idx = i;
            t.setOnClickListener(v -> { Ui.pulse(v); pick.accept(idx); });
            row.addView(t, p);
        }
        // completar la última fila para que los chips tengan el mismo ancho
        if (row != null && labels.length % perRow != 0) {
            for (int i = labels.length % perRow; i < perRow; i++) row.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1));
        }
        return box;
    }

    static View pair(Context c, View a, View b) {
        LinearLayout row = Ui.row(c);
        LinearLayout.LayoutParams pa = new LinearLayout.LayoutParams(0, -2, 1), pb = new LinearLayout.LayoutParams(0, -2, 1);
        pa.setMargins(0, 0, Ui.dp(c, 4), 0);
        pb.setMargins(Ui.dp(c, 4), 0, 0, 0);
        row.addView(a, pa);
        row.addView(b, pb);
        return row;
    }

    static <T> void bg(Activity a, Supplier<T> work, Consumer<T> done) {
        new Thread(() -> {
            T result = work.get();
            a.runOnUiThread(() -> {
                if (!a.isFinishing() && !a.isDestroyed()) done.accept(result);
            });
        }).start();
    }

    static void report(Activity a, String title, String text) {
        new AlertDialog.Builder(a).setTitle(title).setMessage(text).setPositiveButton("Entendido", null).show();
    }

    /** "¿Mantener cambios?" Si no se responde a tiempo, se revierte. */
    static AlertDialog countdown(Activity a, String title, String message, int seconds, Runnable keep, Runnable revert) {
        final boolean[] answered = {false};
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(title)
                .setMessage(message + "\n\n" + seconds + " s")
                .setCancelable(false)
                .setPositiveButton("Mantener", (x, w) -> { answered[0] = true; keep.run(); })
                .setNegativeButton("Revertir", (x, w) -> { answered[0] = true; revert.run(); })
                .create();
        d.show();
        new CountDownTimer(seconds * 1000L, 250) {
            @Override public void onTick(long left) {
                if (answered[0] || !d.isShowing()) { cancel(); return; }
                d.setMessage(message + "\n\nSe revierte solo en " + (left / 1000 + 1) + " s");
            }
            @Override public void onFinish() {
                if (!answered[0]) {
                    answered[0] = true;
                    if (d.isShowing()) d.dismiss();
                    revert.run();
                }
            }
        }.start();
        return d;
    }

    static View tile(Context c, String glyph, String title, String sub, int accent, Runnable onClick) {
        LinearLayout l = card(c, accent);
        l.addView(new Fx.Glyph(c, glyph, accent), new LinearLayout.LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30)));
        TextView t = Ui.text(c, title, 15.5f, Ui.INK, true);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC));
        t.setPadding(0, Ui.dp(c, 8), 0, Ui.dp(c, 2));
        l.addView(t);
        l.addView(Ui.text(c, sub, 11.5f, Ui.INK3, false));
        l.setClickable(true);
        l.setContentDescription(title + ". " + sub);
        l.setOnClickListener(v -> { Ui.pulse(v); v.postDelayed(onClick, 90); });
        return l;
    }
}
