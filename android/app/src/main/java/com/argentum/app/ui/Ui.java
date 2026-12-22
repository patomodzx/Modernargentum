package com.argentum.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** UI programatica: cero layouts XML, cero dependencias de AndroidX. Compila igual en AIDE PLUS y GitHub Actions. */
public final class Ui {
    public static final int BG = Color.parseColor("#08080B");
    public static final int SURFACE = Color.parseColor("#141419");
    public static final int SURFACE2 = Color.parseColor("#1C1C24");
    public static final int SURFACE3 = Color.parseColor("#282831");
    public static final int ACCENT = Color.parseColor("#7C3AED");
    public static final int ACCENT2 = Color.parseColor("#A855F7");
    public static final int SOFT = Color.parseColor("#D8B4FE");
    public static final int FAINT = Color.parseColor("#2B2145");
    public static final int INK = Color.parseColor("#F4F2F8");
    public static final int INK2 = Color.parseColor("#B6B1C2");
    public static final int INK3 = Color.parseColor("#7F7A90");
    public static final int OK = Color.parseColor("#34D399");
    public static final int WARN = Color.parseColor("#F5B63C");
    public static final int BAD = Color.parseColor("#FB7185");

    private Ui() {}

    public static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static GradientDrawable round(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radiusDp * 3f); return d;
    }

    public static LinearLayout column(Context c, int pad) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, pad), dp(c, pad), dp(c, pad), dp(c, pad)); return l;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = column(c, 16);
        l.setBackground(round(SURFACE, 8));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(c, 6), 0, dp(c, 6)); l.setLayoutParams(p);
        return l;
    }

    public static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    public static TextView section(Context c, String s) {
        TextView t = text(c, s, 17, SOFT, true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(c, 22), 0, dp(c, 8)); t.setLayoutParams(p); return t;
    }

    public static TextView body(Context c, String s) {
        TextView t = text(c, s, 14, INK2, false);
        t.setPadding(0, dp(c, 6), 0, dp(c, 6)); return t;
    }

    public static Button button(Context c, String label, boolean primary, View.OnClickListener click) {
        Button b = new Button(c); b.setText(label); b.setTextColor(INK); b.setAllCaps(false); b.setTextSize(15);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, primary ? new int[]{ACCENT, ACCENT2} : new int[]{SURFACE2, SURFACE2});
        d.setCornerRadius(dp(c, 28)); b.setBackground(d);
        b.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        b.setOnClickListener(click); return b;
    }

    public static TextView badge(Context c, String label, int color) {
        TextView t = text(c, label, 12, color, true);
        t.setBackground(round(SURFACE3, 6)); t.setPadding(dp(c, 10), dp(c, 4), dp(c, 10), dp(c, 4)); return t;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(c, 6), 0, dp(c, 6)); return l;
    }

    public static LinearLayout switchLine(Context c, String title, String desc, boolean checked, android.widget.CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout l = row(c);
        LinearLayout texts = column(c, 0);
        texts.addView(text(c, title, 15, INK, true));
        texts.addView(text(c, desc, 12, INK2, false));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        texts.setLayoutParams(tp);
        Switch s = new Switch(c); s.setChecked(checked); s.setOnCheckedChangeListener(listener);
        l.addView(texts); l.addView(s); return l;
    }

    public static LinearLayout kv(Context c, String k, String v) {
        LinearLayout l = row(c);
        TextView a = text(c, k, 15, INK3, false);
        TextView b = text(c, v, 15, INK, true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        a.setLayoutParams(p); b.setGravity(Gravity.END); l.addView(a); l.addView(b); return l;
    }

    public static void space(LinearLayout parent, Context c, int dp) {
        View v = new View(c); v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, dp))); parent.addView(v);
    }

    public static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }

    public static void open(Activity a, Class<?> cls) { a.startActivity(new Intent(a, cls)); }

    public static void openGame(Activity a, String id) {
        Intent i = new Intent(a, GameConfigActivity.class); i.putExtra("game", id); a.startActivity(i);
    }

    public static void confirm(Context c, String title, String msg, Runnable yes) {
        new AlertDialog.Builder(c).setTitle(title).setMessage(msg)
                .setPositiveButton("Aceptar", (d, w) -> yes.run())
                .setNegativeButton("Cancelar", null).show();
    }

    /** Estructura comun: ScrollView con contenido + barra inferior de 4 pestanas. */
    public static LinearLayout screen(Activity a, String current) {
        LinearLayout root = new LinearLayout(a); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG);
        ScrollView scroll = new ScrollView(a); scroll.setFillViewport(true);
        LinearLayout content = column(a, 16);
        scroll.addView(content, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(scroll, sp);
        root.addView(nav(a, current));
        a.setContentView(root);
        return content;
    }

    public static LinearLayout nav(Activity a, String current) {
        LinearLayout bar = row(a); bar.setBackgroundColor(SURFACE);
        bar.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 12));
        String[] labels = {"Home", "Game", "System", "Modules"};
        Class<?>[] targets = {MainActivity.class, GameListActivity.class, SystemActivity.class, ModulesActivity.class};
        for (int i = 0; i < labels.length; i++) {
            final Class<?> target = targets[i];
            final int idx = i;
            TextView t = text(a, labels[idx], 13, labels[idx].equals(current) ? SOFT : INK3, labels[idx].equals(current));
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(a, 4), dp(a, 8), dp(a, 4), dp(a, 4));
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            t.setOnClickListener(v -> { if (!labels[idx].equals(current)) open(a, target); });
            bar.addView(t);
        }
        return bar;
    }
}
