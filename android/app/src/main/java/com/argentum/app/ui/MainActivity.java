package com.argentum.app.ui;

import com.argentum.app.core.Lang;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.core.AiCopilot;
import com.argentum.app.core.AutoDetectService;
import com.argentum.app.core.Launcher;
import com.argentum.app.core.Notify;
import com.argentum.app.core.Optimizer;
import com.argentum.app.core.ShizukuBridge;
import com.argentum.app.db.ArgentumDb;

import java.util.List;

public class MainActivity extends Activity {
    private LinearLayout content;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ShizukuBridge.init(() -> runOnUiThread(this::rebuild));
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
        }
        if (!OnboardingActivity.done(this)) { Ui.open(this, OnboardingActivity.class); }
        content = Ui.screen(this, "Home");
        rebuild();
    }

    @Override protected void onResume() { super.onResume(); rebuild(); }

    private void rebuild() {
        if (content == null) return;
        content.removeAllViews();
        content.addView(Ui.text(this, "ARGENTUM", 32, Ui.INK, true));
        content.addView(Ui.text(this, "Game · Juegos y rendimiento", 17, Ui.SOFT, true));
        content.addView(Ui.button(this, "Detalles de conexion ›", false, v -> Ui.open(this, PairingActivity.class)));

        LinearLayout device = Ui.card(this);
        device.addView(Ui.text(this, Lang.t(this,"Dispositivo"), 17, Ui.SOFT, true));
        for (String line : Optimizer.deviceInfo(this).split("\n")) device.addView(Ui.text(this, line, 13, Ui.INK2, false));
        content.addView(device);

        LinearLayout conn = Ui.card(this);
        conn.addView(Ui.text(this, "Conexion", 17, Ui.SOFT, true));
        String st = ShizukuBridge.status();
        conn.addView(Ui.text(this, "Shizuku: " + st + " · uid " + ShizukuBridge.uid() + " · API " + ShizukuBridge.version(), 14, "LISTO".equals(st) ? Ui.OK : Ui.WARN, true));
        conn.addView(Ui.text(this, "Canal de notificaciones: argentum_pairing (ALTA)", 13, Ui.INK2, false));
        if (!"LISTO".equals(st)) conn.addView(Ui.button(this, "Conectar / Permitir Shizuku", true, v -> { ShizukuBridge.request(this); rebuild(); }));
        conn.addView(Ui.button(this, "Emparejar ADB por Wi-Fi", false, v -> Ui.open(this, PairingActivity.class)));
        content.addView(conn);

        content.addView(Ui.section(this, "Mis juegos"));
        ArgentumDb db = ArgentumDb.get(this);
        List<ArgentumDb.Game> games = db.games();
        LinearLayout row = null;
        int n = 0;
        for (ArgentumDb.Game g : games) {
            if (n % 2 == 0) { row = Ui.row(this); content.addView(row); }
            LinearLayout card = Ui.card(this);
            card.addView(Ui.text(this, g.name, 16, Ui.INK, true));
            ArgentumDb.Config cfg = db.config(g.id);
            card.addView(Ui.text(this, "Fluidez " + cfg.fluidity + " · " + (db.launchable(this, g.pkg) ? "instalado" : "no instalado"), 12, Ui.INK2, false));
            card.addView(Ui.button(this, "Jugar", true, v -> Launcher.launch(this, g.id)));
            card.addView(Ui.button(this, "Configurar", false, v -> Ui.openGame(this, g.id)));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            p.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            card.setLayoutParams(p);
            if (row != null) row.addView(card);
            n++;
        }
        content.addView(Ui.button(this, "Ver todos / anadir / escanear", false, v -> Ui.open(this, GameListActivity.class)));

        content.addView(Ui.section(this, "Motor inteligente"));
        LinearLayout auto = Ui.card(this);
        auto.addView(Ui.text(this, "Deteccion Automatica", 17, Ui.INK, true));
        auto.addView(Ui.body(this, "Potencia juegos abiertos desde cualquier lugar, aplica su perfil y lo restaura al salir."));
        auto.addView(Ui.switchLine(this, "Activa", Optimizer.usageAccess(this) ? "Acceso a estadisticas de uso concedido" : "Falta acceso a estadisticas de uso", AutoDetectService.enabled(this), (btn, on) -> {
            AutoDetectService.setEnabled(this, on);
            if (on) { AutoDetectService.start(this); Ui.toast(this, "Deteccion automatica activa"); }
            else { AutoDetectService.stop(this); Ui.toast(this, "Deteccion automatica apagada"); }
        }));
        auto.addView(Ui.button(this, "Conceder acceso a estadisticas de uso", false, v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        content.addView(auto);

        content.addView(Ui.section(this, "Perfiles listos"));
        String[] names = {"Battery", "Balance", "Maximum"};
        String[][] sets = {
            {"hz_lock", "anim"}, {"cpu_boost", "anim"}, {"cpu_boost", "hz_lock", "standby", "anim"}
        };
        LinearLayout pr = Ui.row(this);
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView t = Ui.text(this, names[i], 14, Ui.SOFT, true);
            t.setBackground(Ui.round(Ui.FAINT, 8));
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            t.setOnClickListener(v -> new Thread(() -> {
                for (String id : sets[idx]) Optimizer.applyTweak(MainActivity.this, id, true);
                runOnUiThread(() -> { Ui.toast(MainActivity.this, "Perfil " + names[idx] + " aplicado"); rebuild(); });
            }).start());
            pr.addView(t);
        }
        content.addView(pr);

        content.addView(Ui.section(this, "Acciones"));
        content.addView(Ui.button(this, "Optimizar ya", true, v -> new Thread(() -> {
            String log = Optimizer.optimize(MainActivity.this);
            runOnUiThread(() -> show("Optimizacion completa", log));
        }).start()));
        content.addView(Ui.button(this, "Restaurar sistema", false, v -> new Thread(() -> {
            String log = Optimizer.restore(MainActivity.this);
            runOnUiThread(() -> show("Sistema restaurado", log));
        }).start()));
        content.addView(Ui.button(this, "Notificacion de prueba", false, v -> Notify.test(this)));
        content.addView(Ui.button(this, "Ajustes y copia de seguridad", false, v -> Ui.open(this, SettingsActivity.class)));
        content.addView(Ui.button(this, "Recomendacion de IA", false, v -> show("Hugo", AiCopilot.recommend(this, games.isEmpty() ? "" : games.get(0).id))));
        content.addView(Ui.text(this, "ARGENTUM 16.4.2 · Shizuku + ADB · Copiloto IA local", 12, Ui.INK3, false));
    }

    private void show(String title, String msg) {
        new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show();
    }
}
