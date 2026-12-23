package com.argentum.app.ui;

import com.argentum.app.core.Lang;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.argentum.app.core.AdbWifi;
import com.argentum.app.core.Notify;
import com.argentum.app.core.ShizukuBridge;
import com.argentum.app.db.ArgentumDb;

public class PairingActivity extends Activity {
    private LinearLayout content;
    private EditText code;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ShizukuBridge.init(() -> runOnUiThread(this::build));
        content = Ui.screen(this, "Home");
        build();
    }

    @Override protected void onResume() { super.onResume(); build(); }

    private void build() {
        content.removeAllViews();
        content.addView(Ui.text(this, "ARGENTUM", 28, Ui.INK, true));
        content.addView(Ui.text(this, "Conexión · Puente Shizuku + ADB", 16, Ui.SOFT, true));

        LinearLayout s = Ui.card(this);
        s.addView(Ui.text(this, "1 · Shizuku", 18, Ui.SOFT, true));
        String st = ShizukuBridge.status();
        s.addView(Ui.text(this, "Estado: " + st + " · uid " + ShizukuBridge.uid() + " · API " + ShizukuBridge.version(), 14, "LISTO".equals(st) ? Ui.OK : Ui.WARN, true));
        if (!"LISTO".equals(st)) s.addView(Ui.button(this, "Conectar / Permitir", true, v -> ShizukuBridge.request(this)));
        s.addView(Ui.button(this, Lang.t(this,"Abrir Shizuku"), false, v -> {
            Intent i = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if (i != null) startActivity(i); else Ui.toast(this, "Shizuku no esta instalado");
        }));
        content.addView(s);

        LinearLayout n = Ui.card(this);
        n.addView(Ui.text(this, "2 · Notificaciones", 18, Ui.SOFT, true));
        boolean granted = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED;
        n.addView(Ui.text(this, granted ? "Canal argentum_pairing · IMPORTANCE_HIGH · permitido" : "Falta el permiso POST_NOTIFICATIONS", 13, granted ? Ui.OK : Ui.WARN, true));
        if (!granted && Build.VERSION.SDK_INT >= 33) n.addView(Ui.button(this, Lang.t(this,"Permitir notificaciones"), true, v -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7)));
        n.addView(Ui.button(this, "Enviar notificación de prueba", false, v -> { Notify.test(this); build(); }));
        content.addView(n);

        LinearLayout p = Ui.card(this);
        p.addView(Ui.text(this, "3 · Emparejamiento ADB", 18, Ui.SOFT, true));
        p.addView(Ui.body(this, "Opciones de desarrollador → Depuracion por Wi-Fi → Emparejar dispositivo con código. Escribe el código de 6 dígitos."));
        code = new EditText(this); code.setHint(Lang.t(this,"Código de 6 dígitos")); code.setInputType(InputType.TYPE_CLASS_NUMBER);
        code.setMaxEms(6); code.setTextColor(Ui.INK); code.setHintTextColor(Ui.INK3); code.setBackground(Ui.round(Ui.SURFACE2, 8));
        code.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        p.addView(code);
        p.addView(Ui.button(this, Lang.t(this,"Emparejar"), true, v -> run("Emparejamiento", () -> AdbWifi.pair(this, code.getText().toString().trim()))));
        p.addView(Ui.button(this, "Notificación interactiva (responder código)", false, v -> {
            Notify.startPairingReplyPrompt(this);
            Ui.toast(this, "Baja la barra de notificaciones cuando abras 'Emparejar con código'");
            build();
        }));
        p.addView(Ui.button(this, "Activar depuracion Wi-Fi", false, v -> run("Depuracion Wi-Fi", () -> AdbWifi.enable(this))));
        content.addView(p);

        LinearLayout c = Ui.card(this);
        c.addView(Ui.text(this, "4 · Conectar dispositivo", 18, Ui.SOFT, true));
        c.addView(Ui.body(this, "Equivale a adb connect IP:PUERTO con el puerto de Depuracion por Wi-Fi (no el de emparejamiento)."));
        c.addView(Ui.button(this, Lang.t(this,"Conectar dispositivo"), true, v -> run("Conexión ADB", () -> AdbWifi.connect(this))));
        c.addView(Ui.button(this, "Verificar (adb devices)", false, v -> run(Lang.t(this,"Verificación"), () -> AdbWifi.verify(this))));
        c.addView(Ui.button(this, "Estado completo", false, v -> run("Estado ADB", () -> AdbWifi.status(this))));
        c.addView(Ui.button(this, "Abrir opciones de desarrollador", false, v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))));
        content.addView(c);

        content.addView(Ui.section(this, Lang.t(this,"Bitácora de eventos")));
        LinearLayout log = Ui.card(this);
        for (ArgentumDb.Event e : ArgentumDb.get(this).events()) {
            log.addView(Ui.text(this, e.title, 14, Ui.INK, true));
            log.addView(Ui.text(this, e.body, 12, Ui.INK2, false));
        }
        content.addView(log);
        content.addView(Ui.body(this, "Si el código no coincide: abre de nuevo 'Emparejar dispositivo con código', el código cambia cada vez. Si adb devices sale vacio, toca 'Conectar dispositivo'."));
    }

    private interface Work { String run(); }

    private void run(String title, Work w) {
        Ui.toast(this, title + ": ejecutando…");
        new Thread(() -> {
            String r;
            try { r = w.run(); } catch (Throwable t) { r = "ERROR: " + t; }
            final String out = r;
            runOnUiThread(() -> {
                new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(out).setPositiveButton("OK", null).show();
                build();
            });
        }).start();
    }
}
