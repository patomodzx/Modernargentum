package com.argentum.app.ui;

import com.argentum.app.core.Lang;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.core.AutoDetectService;
import com.argentum.app.core.Notify;
import com.argentum.app.core.Optimizer;
import com.argentum.app.core.SessionMeter;
import com.argentum.app.db.ArgentumDb;

public class SystemActivity extends Activity {
    private LinearLayout content;
    private TextView live;
    private SessionMeter meter;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (meter != null && live != null) live.setText("FPS en vivo: " + Math.round(meter.currentFps()));
            h.postDelayed(this, 600);
        }
    };

    @Override protected void onCreate(Bundle b) { super.onCreate(b); content = Ui.screen(this, "System"); build(); }
    @Override protected void onResume() { super.onResume(); meter = new SessionMeter(this); h.post(tick); build(); }
    @Override protected void onPause() { if (meter != null) meter.stop(); meter = null; h.removeCallbacks(tick); super.onPause(); }

    private void build() {
        content.removeAllViews();
        content.addView(Ui.text(this, "System", 30, Ui.INK, true));
        content.addView(Ui.text(this, "Rendimiento, pantalla, tactil y bateria", 15, Ui.INK2, false));

        LinearLayout d = Ui.card(this);
        d.addView(Ui.text(this, Lang.t(this,"Dispositivo"), 17, Ui.SOFT, true));
        for (String line : Optimizer.deviceInfo(this).split("\n")) d.addView(Ui.text(this, line, 13, Ui.INK2, false));
        live = Ui.text(this, "FPS en vivo: midiendo…", 15, Ui.OK, true); d.addView(live);
        content.addView(d);

        content.addView(Ui.button(this, "Optimizar ya", true, v -> run("Optimizacion", () -> Optimizer.optimize(this))));
        content.addView(Ui.button(this, "Restaurar sistema", false, v -> run("Restaurar", () -> Optimizer.restore(this))));

        content.addView(Ui.section(this, "Ajustes del sistema (comandos reales)"));
        ArgentumDb db = ArgentumDb.get(this);
        for (Optimizer.Tweak t : Optimizer.TWEAKS) {
            final String id = t.id;
            LinearLayout box = Ui.card(this);
            box.addView(Ui.switchLine(this, t.name, t.desc, db.tweak(id), (b, on) -> new Thread(() -> {
                String res = Optimizer.applyTweak(this, id, on);
                runOnUiThread(() -> Ui.toast(this, t.name + (on ? " activado" : " apagado") + ": " + res.split("\n")[0]));
            }).start()));
            content.addView(box);
        }

        content.addView(Ui.section(this, "Permisos y utilidades"));
        LinearLayout u = Ui.card(this);
        u.addView(Ui.switchLine(this, "Deteccion automatica", "Aplica el perfil del juego al abrirlo desde cualquier lugar", AutoDetectService.enabled(this), (b, on) -> {
            AutoDetectService.setEnabled(this, on);
            if (on) AutoDetectService.start(this); else AutoDetectService.stop(this);
        }));
        u.addView(Ui.button(this, "Acceso a estadisticas de uso", false, v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        u.addView(Ui.button(this, "Acceso a No molestar", false, v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))));
        u.addView(Ui.button(this, "Diagnostico termico y CPU", false, v -> run("Termales y CPU", com.argentum.app.core.HugoBrain::thermalsReport)));
        u.addView(Ui.button(this, "Notificacion de prueba", false, v -> Notify.test(this)));
        u.addView(Ui.button(this, "Ajustes y copia de seguridad", false, v -> Ui.open(this, SettingsActivity.class)));
        content.addView(u);
    }

    private interface Work { String run(); }
    private void run(String title, Work w) {
        new Thread(() -> {
            String r;
            try { r = w.run(); } catch (Throwable t) { r = "ERROR: " + t; }
            final String out = r;
            runOnUiThread(() -> new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(out).setPositiveButton("OK", null).show());
        }).start();
    }
}
