package com.argentum.app.ui;

import android.animation.LayoutTransition;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.argentum.app.core.Lang;

/** UI programatica nativa con animaciones reales, ripple tactil, tarjetas con borde neón y cero XML. */
public final class Ui {
    public static final int BG = Color.parseColor("#08080D");
    public static final int SURFACE = Color.parseColor("#14141C");
    public static final int SURFACE2 = Color.parseColor("#1D1D28");
    public static final int SURFACE3 = Color.parseColor("#2A2A38");
    public static final int ACCENT = Color.parseColor("#7C3AED");
    public static final int ACCENT2 = Color.parseColor("#A855F7");
    public static final int SOFT = Color.parseColor("#D8B4FE");
    public static final int FAINT = Color.parseColor("#2A1E47");
    public static final int LINE = Color.parseColor("#292938");
    public static final int INK = Color.parseColor("#F4F2F8");
    public static final int INK2 = Color.parseColor("#B6B1C2");
    public static final int INK3 = Color.parseColor("#7F7A90");
    public static final int OK = Color.parseColor("#34D399");
    public static final int WARN = Color.parseColor("#F5B63C");
    public static final int BAD = Color.parseColor("#FB7185");

    private Ui() {}

    public static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static GradientDrawable round(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusDp * 3f);
        return d;
    }

    public static GradientDrawable cardDrawable(Context c, int bgColor, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(bgColor);
        d.setCornerRadius(dp(c, 18));
        d.setStroke(dp(c, 1), strokeColor);
        return d;
    }

    public static Drawable ripple(int rippleColor, Drawable content) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    public static void animateIn(View v, int index) {
        v.setAlpha(0f);
        v.setTranslationY(28f);
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(Math.min(index, 8) * 38L)
                .setDuration(320L)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .start();
    }

    public static void pulse(View v) {
        v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(new OvershootInterpolator(1.5f)).start())
                .start();
    }

    public static LinearLayout column(Context c, int pad) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, pad), dp(c, pad), dp(c, pad), dp(c, pad));
        return l;
    }

    public static LinearLayout card(Context c) {
        return card(c, LINE);
    }

    public static LinearLayout card(Context c, int borderColor) {
        LinearLayout l = column(c, 16);
        l.setBackground(cardDrawable(c, SURFACE, borderColor));
        l.setElevation(dp(c, 2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(c, 6), 0, dp(c, 6));
        l.setLayoutParams(p);
        return l;
    }

    public static LinearLayout glowCard(Context c) {
        LinearLayout l = column(c, 16);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#2A1B4B"), Color.parseColor("#161422")});
        d.setCornerRadius(dp(c, 20));
        d.setStroke(dp(c, 1), ACCENT2);
        l.setBackground(d);
        l.setElevation(dp(c, 5));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(c, 6), 0, dp(c, 8));
        l.setLayoutParams(p);
        return l;
    }

    public static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    public static TextView section(Context c, String s) {
        TextView t = text(c, s, 17, SOFT, true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(c, 20), 0, dp(c, 8));
        t.setLayoutParams(p);
        return t;
    }

    public static TextView body(Context c, String s) {
        TextView t = text(c, s, 14, INK2, false);
        t.setPadding(0, dp(c, 4), 0, dp(c, 6));
        return t;
    }

    public static Button button(Context c, String label, boolean primary, View.OnClickListener click) {
        Button b = new Button(c);
        b.setText(label);
        b.setTextColor(INK);
        b.setAllCaps(false);
        b.setTextSize(14.5f);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                primary ? new int[]{ACCENT, ACCENT2} : new int[]{SURFACE2, SURFACE2});
        d.setCornerRadius(dp(c, 26));
        if (!primary) d.setStroke(dp(c, 1), LINE);
        b.setBackground(ripple(Color.parseColor("#44FFFFFF"), d));
        b.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(c, 4), 0, dp(c, 4));
        b.setLayoutParams(p);
        b.setOnClickListener(v -> {
            pulse(v);
            if (click != null) click.onClick(v);
        });
        return b;
    }

    public static TextView badge(Context c, String label, int color) {
        TextView t = text(c, label, 12, color, true);
        t.setBackground(round(SURFACE3, 6));
        t.setPadding(dp(c, 10), dp(c, 4), dp(c, 10), dp(c, 4));
        return t;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(c, 4), 0, dp(c, 4));
        return l;
    }

    public static LinearLayout switchLine(Context c, String title, String desc, boolean checked, android.widget.CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout l = row(c);
        LinearLayout texts = column(c, 0);
        texts.addView(text(c, title, 15, INK, true));
        texts.addView(text(c, desc, 12, INK2, false));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        texts.setLayoutParams(tp);
        Switch s = new Switch(c);
        s.setChecked(checked);
        s.setOnCheckedChangeListener(listener);
        l.addView(texts);
        l.addView(s);
        return l;
    }

    public static LinearLayout kv(Context c, String k, String v) {
        LinearLayout l = row(c);
        TextView a = text(c, k, 14.5f, INK3, false);
        TextView b = text(c, v, 14.5f, INK, true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        a.setLayoutParams(p);
        b.setGravity(Gravity.END);
        l.addView(a);
        l.addView(b);
        return l;
    }

    /** Medidor circular animado de Canvas (Hz, FPS, RAM, Temp). */
    public static View ringGauge(Context c, String label, String value, float pct, int color) {
        return new RingGaugeView(c, label, value, pct, color);
    }

    /** Planeta purpura animado en Canvas nativo (estilo espacial ARGENTUM, 0 imagenes). */
    public static View heroSpace(Context c) {
        return new HeroSpaceView(c);
    }

    /** Icono real del juego instalado (PackageManager) o insignia con inicial. */
    public static View gameIcon(Context c, String pkg, String name, String colorHex) {
        int size = dp(c, 42);
        try {
            Drawable icon = c.getPackageManager().getApplicationIcon(pkg);
            android.widget.ImageView iv = new android.widget.ImageView(c);
            iv.setImageDrawable(icon);
            iv.setLayoutParams(new LinearLayout.LayoutParams(size, size));
            return iv;
        } catch (Throwable ignored) {}
        TextView badge = text(c, name != null && !name.isEmpty() ? name.substring(0, 1).toUpperCase() : "G", 18, INK, true);
        badge.setGravity(Gravity.CENTER);
        int bg = ACCENT;
        try { if (colorHex != null && !colorHex.isEmpty()) bg = Color.parseColor(colorHex); } catch (Throwable ignored) {}
        badge.setBackground(round(bg, 10));
        badge.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        return badge;
    }

    private static final class HeroSpaceView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float phase = 0f;
        HeroSpaceView(Context c) {
            super(c);
            setMinimumHeight(dp(c, 88));
            android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            va.setDuration(4200);
            va.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            va.addUpdateListener(a -> { phase = (float) a.getAnimatedValue(); invalidate(); });
            va.start();
        }
        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            float cx = w - dp(getContext(), 48), cy = h / 2f + (float) Math.sin(phase) * dp(getContext(), 4);
            float r = dp(getContext(), 24);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 16; i++) {
                float sx = ((i * 89 + 17) % Math.max(1, w));
                float sy = ((i * 53 + 11) % Math.max(1, h));
                p.setColor(INK);
                p.setAlpha(60 + (int) (130 * Math.abs(Math.sin(phase + i))));
                cv.drawCircle(sx, sy, dp(getContext(), 1) + (i % 2), p);
            }
            p.setAlpha(70); p.setColor(ACCENT2); cv.drawCircle(cx, cy, r * 1.45f, p);
            p.setAlpha(255); p.setColor(ACCENT); cv.drawCircle(cx, cy, r, p);
            p.setAlpha(90); p.setColor(SOFT); cv.drawCircle(cx - r * 0.25f, cy - r * 0.25f, r * 0.55f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(getContext(), 2));
            p.setAlpha(220); p.setColor(SOFT);
            RectF ring = new RectF(cx - r * 1.65f, cy - r * 0.38f, cx + r * 1.65f, cy + r * 0.38f);
            cv.save(); cv.rotate(-18, cx, cy); cv.drawOval(ring, p); cv.restore();
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(255);
            p.setColor(INK);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(dp(getContext(), 26));
            cv.drawText("ARGENTUM", dp(getContext(), 2), h / 2f + dp(getContext(), 4), p);
            p.setColor(SOFT);
            p.setTextSize(dp(getContext(), 13));
            cv.drawText("v18.0.0 · GameSpace & AX Engine", dp(getContext(), 2), h / 2f + dp(getContext(), 23), p);
        }
    }

    private static final class RingGaugeView extends View {
        private final String label, value;
        private final float targetPct;
        private float currentPct = 0f;
        private final int color;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();

        RingGaugeView(Context c, String label, String value, float pct, int color) {
            super(c);
            this.label = label;
            this.value = value;
            this.targetPct = Math.max(0f, Math.min(1f, pct));
            this.color = color;
            setMinimumHeight(dp(c, 84));
            android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, this.targetPct);
            va.setDuration(750);
            va.setInterpolator(new DecelerateInterpolator());
            va.addUpdateListener(a -> {
                currentPct = (float) a.getAnimatedValue();
                invalidate();
            });
            va.start();
        }

        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            float size = Math.min(w, h) - dp(getContext(), 14);
            float cx = w / 2f, cy = h / 2f - dp(getContext(), 6);
            oval.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(dp(getContext(), 6));
            p.setColor(SURFACE3);
            cv.drawArc(oval, 135, 270, false, p);
            p.setColor(color);
            cv.drawArc(oval, 135, 270 * currentPct, false, p);

            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(INK);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(dp(getContext(), 14));
            cv.drawText(value, cx, cy + dp(getContext(), 5), p);

            p.setColor(INK3);
            p.setTypeface(Typeface.DEFAULT);
            p.setTextSize(dp(getContext(), 11));
            cv.drawText(label, cx, h - dp(getContext(), 2), p);
        }
    }

    public static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }

    public static void open(Activity a, Class<?> cls) {
        Intent i = new Intent(a, cls);
        a.startActivity(i);
        a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    public static void openGame(Activity a, String id) {
        Intent i = new Intent(a, GameConfigActivity.class);
        i.putExtra("game", id);
        a.startActivity(i);
        a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    public static void confirm(Context c, String title, String msg, Runnable yes) {
        new AlertDialog.Builder(c).setTitle(title).setMessage(msg)
                .setPositiveButton("OK", (d, w) -> yes.run())
                .setNegativeButton(Lang.t(c, "Cancelar"), null).show();
    }

    /** Estructura comun: ScrollView con LayoutTransition + barra inferior de 5 pestañas. */
    public static LinearLayout screen(Activity a, String current) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout content = column(a, 16);
        content.setLayoutTransition(new LayoutTransition());
        scroll.addView(content, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(scroll, sp);
        root.addView(nav(a, current));
        a.setContentView(root);
        return content;
    }

    public static LinearLayout nav(Activity a, String current) {
        LinearLayout bar = row(a);
        bar.setBackgroundColor(SURFACE);
        bar.setElevation(dp(a, 8));
        bar.setPadding(dp(a, 6), dp(a, 8), dp(a, 6), dp(a, 12));
        String[] keys = {"Home", "Game", "AX", "System", "Modules"};
        String[] labels = {"Home", Lang.t(a, "Juegos"), "AX", "System", "Modules"};
        Class<?>[] targets = {MainActivity.class, GameListActivity.class, AxManagerActivity.class, SystemActivity.class, ModulesActivity.class};
        for (int i = 0; i < keys.length; i++) {
            final Class<?> target = targets[i];
            final int idx = i;
            boolean active = keys[idx].equals(current);
            LinearLayout tab = column(a, 0);
            tab.setGravity(Gravity.CENTER);
            TextView t = text(a, labels[idx], 12.5f, active ? SOFT : INK3, active);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(a, 4), dp(a, 6), dp(a, 4), dp(a, 4));
            if (active) t.setBackground(round(FAINT, 10));
            tab.addView(t);
            tab.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tab.setOnClickListener(v -> {
                if (!keys[idx].equals(current)) open(a, target);
            });
            bar.addView(tab);
        }
        return bar;
    }
}
