package com.argentum.app.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;

import com.argentum.app.core.AutoDetectService;
import com.argentum.app.core.HugoService;
import com.argentum.app.core.Lang;
import com.argentum.app.core.Notify;
import com.argentum.app.core.Optimizer;
import com.argentum.app.core.ShizukuBridge;

/** Primeros pasos: comprueba y pide exactamente los permisos que cada funcion necesita. */
public class OnboardingActivity extends Activity {
    private static final String PREF = "argentum_onboarding";
    private LinearLayout content;
    private int step = 0;

    public static boolean done(android.content.Context c) { return c.getSharedPreferences(PREF, android.content.Context.MODE_PRIVATE).getBoolean("done", false); }
    public static void setDone(android.content.Context c, boolean v) { c.getSharedPreferences(PREF, android.content.Context.MODE_PRIVATE).edit().putBoolean("done", v).apply(); }

    @Override protected void onCreate(Bundle b) { super.onCreate(b); content = Ui.screen(this, "Home"); build(); }
    @Override protected void onResume() { super.onResume(); build(); }

    private void build() {
        content.removeAllViews();
        content.addView(Ui.text(this, "ARGENTUM", 30, Ui.INK, true));
        content.addView(Ui.text(this, Lang.t(this, "Primeros pasos") + " · " + Lang.t(this, "Idioma") + ": " + Lang.label(this), 15, Ui.SOFT, true));
        content.addView(Ui.body(this, "Detectamos el idioma de tu teléfono al entrar. Puedes cambiarlo cuando quieras en Ajustes → Idioma."));

        String[] titles = {"Shizuku", Lang.t(this, "Notificaciones"), Lang.t(this, "Panel de borde"), Lang.t(this, "Acceso a estadísticas de uso"), "Hugo"};
        String[] descs = {
            "Conecta Shizuku y concede el permiso para que los ajustes de sistema funcionen.",
            "Permite POST_NOTIFICATIONS para recibir los avisos de emparejamiento y de Hugo.",
            "Concede 'Mostrar sobre otras apps' para la barra de borde deslizable y el HUD.",
            "Necesario para detectar que abriste Free Fire, Clash Royale o cualquier juego.",
            "Hugo vigilara los FPS en vivo y aplicara mejoras sin que salgas de la partida."
        };
        boolean[] ok = {
            ShizukuBridge.isReady(),
            Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED,
            HugoService.canDraw(this),
            Optimizer.usageAccess(this),
            true
        };
        for (int i = 0; i < titles.length; i++) {
            LinearLayout c = Ui.card(this);
            c.addView(Ui.text(this, (i + 1) + ". " + titles[i], 16, Ui.INK, true));
            c.addView(Ui.text(this, descs[i], 13, Ui.INK2, false));
            c.addView(Ui.text(this, ok[i] ? "✓ " + Lang.t(this, "Listo") : "· " + Lang.t(this, "Permisos"), 13, ok[i] ? Ui.OK : Ui.WARN, true));
            content.addView(c);
        }
        content.addView(Ui.button(this, "1 · Shizuku", true, v -> ShizukuBridge.request(this)));
        content.addView(Ui.button(this, "2 · " + Lang.t(this, "Permitir notificaciones"), false, v -> {
            if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
            else Notify.test(this);
        }));
        content.addView(Ui.button(this, "3 · " + Lang.t(this, "Panel de borde"), false, v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
            i.setData(android.net.Uri.parse("package:" + getPackageName())); startActivity(i);
        }));
        content.addView(Ui.button(this, "4 · " + Lang.t(this, "Acceso a estadísticas de uso"), false, v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        content.addView(Ui.button(this, Lang.t(this, "Listo") + " · " + Lang.t(this, "Siguiente"), true, v -> {
            HugoService.setEnabled(this, true);
            HugoService.setMonitoring(this, true);
            AutoDetectService.setEnabled(this, true);
            if (HugoService.canDraw(this)) HugoService.start(this);
            AutoDetectService.start(this);
            setDone(this, true);
            Ui.open(this, MainActivity.class);
            finish();
        }));
    }
}
