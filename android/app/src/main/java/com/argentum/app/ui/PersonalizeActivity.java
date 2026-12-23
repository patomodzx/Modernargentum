package com.argentum.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.argentum.app.core.HugoService;
import com.argentum.app.core.ThemeEngine;

/**
 * Estudio de Personalizacion ARGENTUM:
 * - Temas Liquid Glass / Cristal / Cryo / Diablo / Cyber / Obsidian
 * - Estilos de Iconos (Crystal Glass, Neon Ring, Cyber Hex, Minimal Pill, Original)
 * - Generador y aplicador de Fondos de Pantalla Cristalizados (Home / Bloqueo)
 * - Personalizacion de Acento Material You del sistema via Shizuku/ADB
 * - Animacion de arranque de juegos (Energy Cube, X-Neo Tunnel, Cryo Wave, Diablo Pulse)
 * - Mira flotante (forma, color, tamano) y Filtro Hunt Mode
 */
public class PersonalizeActivity extends Activity {
    private LinearLayout content;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        content = Ui.screen(this, "Style");
        build();
    }

    private void build() {
        if (content == null) return;
        content.removeAllViews();
        int idx = 0;
        ThemeEngine.Theme cur = ThemeEngine.current(this);

        TextView h = Ui.text(this, "Glass & Style Studio", 28, Ui.INK, true);
        content.addView(h);
        Ui.animateIn(h, idx++);
        TextView sub = Ui.text(this, "Temas cristalizados · Iconos · Fondos · Animaciones gamer", 13.5f, cur.soft, true);
        content.addView(sub);
        Ui.animateIn(sub, idx++);

        // 1. Temas Liquid Glass / Cristal
        content.addView(Ui.section(this, "Tema visual (Liquid Glass & Cristal)"));
        LinearLayout themeCard = Ui.glowCard(this);
        for (int i = 0; i < ThemeEngine.THEMES.length; i += 2) {
            LinearLayout row = Ui.row(this);
            for (int j = 0; j < 2 && i + j < ThemeEngine.THEMES.length; j++) {
                final ThemeEngine.Theme th = ThemeEngine.THEMES[i + j];
                boolean on = th.id.equals(cur.id);
                TextView chip = Ui.text(this, (on ? "✦ " : "") + th.name, 13, on ? Ui.INK : Ui.INK2, true);
                chip.setGravity(android.view.Gravity.CENTER);
                android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                        new int[]{th.accent, th.surface});
                gd.setCornerRadius(Ui.dp(this, 14));
                gd.setStroke(Ui.dp(this, on ? 2 : 1), on ? th.soft : th.stroke);
                chip.setBackground(gd);
                chip.setPadding(Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
                chip.setLayoutParams(lp);
                chip.setOnClickListener(v -> {
                    ThemeEngine.setTheme(this, th.id);
                    Ui.toast(this, "Tema: " + th.name);
                    recreate();
                });
                row.addView(chip);
            }
            themeCard.addView(row);
        }

        themeCard.addView(Ui.text(this, "Transparencia Glass: " + ThemeEngine.glassAlpha(this) + "%", 13, Ui.INK2, false));
        SeekBar alphaBar = new SeekBar(this);
        alphaBar.setMax(60);
        alphaBar.setProgress(ThemeEngine.glassAlpha(this) - 40);
        alphaBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) {}
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                ThemeEngine.setGlassAlpha(PersonalizeActivity.this, 40 + s.getProgress());
                recreate();
            }
        });
        themeCard.addView(alphaBar);
        content.addView(themeCard);
        Ui.animateIn(themeCard, idx++);

        // 2. Estilos de Iconos
        content.addView(Ui.section(this, "Estilo de Iconos"));
        LinearLayout iconCard = Ui.card(this);
        String curIcon = ThemeEngine.iconStyle(this);
        LinearLayout previewRow = Ui.row(this);
        for (String[] st : ThemeEngine.ICON_STYLES) {
            final String sId = st[0];
            final String sName = st[1];
            boolean on = sId.equals(curIcon);
            LinearLayout col = Ui.column(this, 4);
            col.setGravity(android.view.Gravity.CENTER);
            col.addView(Ui.gameIconWithStyle(this, "com.dts.freefireth", "A", "#7C3AED", sId));
            TextView lbl = Ui.text(this, sName.split(" ")[0], 11, on ? cur.soft : Ui.INK3, on);
            lbl.setPadding(0, Ui.dp(this, 4), 0, 0);
            col.addView(lbl);
            if (on) col.setBackground(Ui.round(cur.surfaceGlass, 8));
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            col.setOnClickListener(v -> {
                ThemeEngine.setIconStyle(this, sId);
                Ui.toast(this, "Iconos: " + sName);
                build();
            });
            previewRow.addView(col);
        }
        iconCard.addView(previewRow);
        content.addView(iconCard);
        Ui.animateIn(iconCard, idx++);

        // 3. Estudio de Fondos Cristalizados (WallpaperManager)
        content.addView(Ui.section(this, "Fondo de Pantalla Cristalizado"));
        LinearLayout wallCard = Ui.card(this);
        ImageView preview = new ImageView(this);
        Bitmap sample = ThemeEngine.generateCrystalWallpaper(this, 540, 260);
        preview.setImageBitmap(sample);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 130));
        wp.setMargins(0, 0, 0, Ui.dp(this, 8));
        preview.setLayoutParams(wp);
        wallCard.addView(preview);

        LinearLayout wallBtns = Ui.row(this);
        wallBtns.addView(wrap(Ui.button(this, "Aplicar en Inicio", true, v -> setWall(WallpaperManager.FLAG_SYSTEM))));
        wallBtns.addView(wrap(Ui.button(this, "En Bloqueo", false, v -> setWall(WallpaperManager.FLAG_LOCK))));
        wallCard.addView(wallBtns);
        wallCard.addView(Ui.button(this, "Aplicar en Ambos (Inicio + Bloqueo)", false, v -> setWall(WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK)));
        wallCard.addView(Ui.button(this, "Personalizar acento Android (Material You / Shizuku)", false, v -> {
            String hex = String.format("#%06X", (0xFFFFFF & cur.accent));
            new Thread(() -> {
                String res = ThemeEngine.applySystemThemeAccent(this, hex, "com.android.theme.icon.squircle");
                runOnUiThread(() -> show("Acento del sistema", res));
            }).start();
        }));
        content.addView(wallCard);
        Ui.animateIn(wallCard, idx++);

        // 4. Animacion de arranque gamer
        content.addView(Ui.section(this, "Animación al abrir juegos"));
        LinearLayout fxCard = Ui.card(this);
        String curFx = ThemeEngine.launchFx(this);
        for (String[] fx : ThemeEngine.LAUNCH_FX) {
            final String fId = fx[0];
            final String fName = fx[1];
            boolean on = fId.equals(curFx);
            fxCard.addView(Ui.button(this, (on ? "✓ " : "") + fName, on, v -> {
                ThemeEngine.setLaunchFx(this, fId);
                Ui.toast(this, "Animación: " + fName);
                build();
            }));
        }
        fxCard.addView(Ui.button(this, "▶ Previsualizar animación ahora", false, v -> {
            android.content.Intent i = new android.content.Intent(this, LaunchFxActivity.class);
            i.putExtra("preview", true);
            startActivity(i);
        }));
        fxCard.addView(fxSwitch("Cinemática larga (épica)", "3,2 s; apagado = versión corta de 1,5 s", "epic"));
        fxCard.addView(fxSwitch("Sonido", "Efectos sintetizados al abrir", "sound"));
        fxCard.addView(fxSwitch("Vibración", "Sincronizada con la carga y el impacto", "haptics"));
        fxCard.addView(fxSwitch("Intro al abrir ARGENTUM", "Toca para saltarla", "intro"));
        content.addView(fxCard);
        Ui.animateIn(fxCard, idx++);

        // 5. Mira flotante + Hunt Mode
        content.addView(Ui.section(this, "Mira Flotante y Hunt Mode"));
        LinearLayout hudCard = Ui.card(this);
        String[] chNames = {"Cruz + Circulo", "Punto tactico", "Cruz limpia", "Chevron"};
        hudCard.addView(Ui.text(this, "Forma: " + chNames[ThemeEngine.crosshairStyle(this) % chNames.length], 14, Ui.INK, true));
        LinearLayout chRow = Ui.row(this);
        for (int i = 0; i < chNames.length; i++) {
            final int ci = i;
            boolean on = ThemeEngine.crosshairStyle(this) == ci;
            TextView c = Ui.text(this, chNames[ci].split(" ")[0], 12, on ? Ui.INK : Ui.INK2, true);
            c.setGravity(android.view.Gravity.CENTER);
            c.setBackground(Ui.round(on ? cur.accent : Ui.SURFACE3, 7));
            c.setPadding(Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8));
            c.setLayoutParams(rowLp());
            c.setOnClickListener(v -> { ThemeEngine.setCrosshairStyle(this, ci); build(); });
            chRow.addView(c);
        }
        hudCard.addView(chRow);

        hudCard.addView(Ui.text(this, "Color de mira y Tamano (" + ThemeEngine.crosshairSizeDp(this) + " dp)", 13, Ui.INK2, false));
        LinearLayout colRow = Ui.row(this);
        for (int i = 0; i < ThemeEngine.CROSSHAIR_COLORS.length; i++) {
            final int ci = i;
            android.view.View dot = new android.view.View(this);
            android.graphics.drawable.GradientDrawable gd = Ui.round(ThemeEngine.CROSSHAIR_COLORS[i], 20);
            if (ThemeEngine.crosshairColorIdx(this) == i) gd.setStroke(Ui.dp(this, 2), Color.WHITE);
            dot.setBackground(gd);
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32));
            dLp.setMargins(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4));
            dot.setLayoutParams(dLp);
            dot.setOnClickListener(v -> { ThemeEngine.setCrosshairColorIdx(this, ci); build(); });
            colRow.addView(dot);
        }
        hudCard.addView(colRow);

        hudCard.addView(Ui.text(this, "Filtro Hunt Mode (sobre el juego)", 14, cur.soft, true));
        String curLens = ThemeEngine.lensFilter(this);
        for (String[] lf : ThemeEngine.LENS_FILTERS) {
            final String lid = lf[0];
            boolean on = lid.equals(curLens);
            hudCard.addView(Ui.button(this, (on ? "✓ " : "") + lf[1], on, v -> {
                ThemeEngine.setLensFilter(this, lid);
                if (HugoService.enabled(this) && HugoService.canDraw(this)) HugoService.start(this);
                Ui.toast(this, "Hunt Mode: " + lf[1]);
                build();
            }));
        }
        content.addView(hudCard);
        Ui.animateIn(hudCard, idx++);
    }

    private void setWall(int flags) {
        Ui.toast(this, "Generando cristal…");
        new Thread(() -> {
            String res = ThemeEngine.applyCrystalWallpaper(this, flags);
            runOnUiThread(() -> show("Fondo de Pantalla", res));
        }).start();
    }

    private LinearLayout.LayoutParams rowLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
        return p;
    }

    private android.view.View wrap(android.view.View v) { v.setLayoutParams(rowLp()); return v; }

    private void show(String t, String m) {
        new AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton("OK", null).show();
    }

    private android.view.View fxSwitch(String title, String desc, String key) {
        return Ui.switchLine(this, title, desc, LaunchFxActivity.prefs(this).getBoolean(key, true),
                (b, v) -> LaunchFxActivity.prefs(this).edit().putBoolean(key, v).apply());
    }
}
