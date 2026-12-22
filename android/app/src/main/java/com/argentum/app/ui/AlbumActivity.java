package com.argentum.app.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.core.AppTemplates;
import com.argentum.app.core.AxManager;
import com.argentum.app.core.Capture;

import java.io.File;
import java.util.List;
import java.util.Set;

/**
 * Album de Capturas + Plantillas de Apps (Whitelist / Blacklist estilo ZKMNEXT GameSpace).
 */
public class AlbumActivity extends Activity {
    private LinearLayout content;
    private int tab = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        content = Ui.screen(this, "Game");
        build();
    }

    private void build() {
        content.removeAllViews();
        content.addView(Ui.text(this, "Album & Plantillas", 28, Ui.INK, true));
        content.addView(Ui.text(this, "Capturas gamer + Whitelist/Blacklist al lanzar juegos", 13.5f, Ui.SOFT, true));

        LinearLayout tabs = Ui.row(this);
        String[] names = {"Album de Capturas", "Plantillas (White/Black)"};
        for (int i = 0; i < 2; i++) {
            final int ti = i;
            boolean on = tab == i;
            TextView t = Ui.text(this, names[i], 13, on ? Ui.INK : Ui.INK2, true);
            t.setGravity(android.view.Gravity.CENTER);
            t.setBackground(Ui.round(on ? Ui.ACCENT : Ui.SURFACE2, 8));
            t.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
            t.setLayoutParams(lp);
            t.setOnClickListener(v -> { tab = ti; build(); });
            tabs.addView(t);
        }
        content.addView(tabs);

        if (tab == 0) buildAlbum();
        else buildTemplates();
    }

    private void buildAlbum() {
        content.addView(Ui.button(this, "Tomar captura ahora (Shizuku)", true, v -> new Thread(() -> {
            String r = Capture.take(this);
            runOnUiThread(() -> { Ui.toast(this, r); build(); });
        }).start()));

        File dir = new File("/sdcard/Pictures/ARGENTUM");
        File[] files = dir.exists() ? dir.listFiles((d, name) -> name.endsWith(".png") || name.endsWith(".jpg")) : null;
        if (files == null || files.length == 0) {
            LinearLayout empty = Ui.card(this);
            empty.addView(Ui.body(this, "Aun no hay capturas en /sdcard/Pictures/ARGENTUM. Usa el boton de arriba o el Panel de Borde dentro de un juego."));
            content.addView(empty);
            return;
        }
        for (final File f : files) {
            LinearLayout c = Ui.card(this);
            c.addView(Ui.text(this, f.getName(), 14, Ui.INK, true));
            try {
                BitmapFactory.Options opt = new BitmapFactory.Options();
                opt.inSampleSize = 4;
                Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), opt);
                if (bmp != null) {
                    ImageView iv = new ImageView(this);
                    iv.setImageBitmap(bmp);
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    iv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 160)));
                    c.addView(iv);
                }
            } catch (Throwable ignored) {}
            c.addView(Ui.button(this, "Compartir", false, v -> {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("image/*");
                i.putExtra(Intent.EXTRA_TEXT, f.getAbsolutePath());
                startActivity(Intent.createChooser(i, "Compartir captura"));
            }));
            content.addView(c);
        }
    }

    private void buildTemplates() {
        LinearLayout info = Ui.card(this);
        info.addView(Ui.body(this, "Whitelist = apps que NUNCA se detienen al jugar (VPN, Discord).\nBlacklist = apps que se cierran automaticamente al iniciar un juego."));
        content.addView(info);

        Set<String> white = AppTemplates.whitelist(this);
        Set<String> black = AppTemplates.blacklist(this);
        List<AxManager.AppItem> apps = AxManager.userApps(this);
        int shown = 0;
        for (final AxManager.AppItem a : apps) {
            if (shown++ >= 35) break;
            boolean isW = white.contains(a.pkg);
            boolean isB = black.contains(a.pkg);
            LinearLayout c = Ui.card(this);
            c.addView(Ui.text(this, a.name, 15, Ui.INK, true));
            c.addView(Ui.text(this, a.pkg, 11.5f, Ui.INK3, false));
            LinearLayout r = Ui.row(this);
            android.widget.Button bw = Ui.button(this, isW ? "✓ Protegida" : "Proteger (White)", isW, v -> {
                AppTemplates.toggleWhitelist(this, a.pkg);
                build();
            });
            android.widget.Button bb = Ui.button(this, isB ? "✓ Cerrar al jugar" : "Auto-cerrar (Black)", isB, v -> {
                AppTemplates.toggleBlacklist(this, a.pkg);
                build();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
            bw.setLayoutParams(lp);
            bb.setLayoutParams(lp);
            r.addView(bw);
            r.addView(bb);
            c.addView(r);
            content.addView(c);
        }
    }
}
