package com.argentum.app.ui;

import com.argentum.app.core.Lang;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.argentum.app.core.AdbWifi;
import com.argentum.app.core.Notify;
import com.argentum.app.core.Optimizer;
import com.argentum.app.core.ShizukuBridge;
import com.argentum.app.db.ArgentumDb;

public class SettingsActivity extends Activity {
    private LinearLayout content;

    @Override protected void onCreate(Bundle b) { super.onCreate(b); content = Ui.screen(this, "Home"); build(); }

    private void build() {
        content.removeAllViews();
        content.addView(Ui.text(this, Lang.t(this,"Ajustes"), 30, Ui.INK, true));
        content.addView(Ui.text(this, "Copia de seguridad, permisos y diagnóstico", 15, Ui.INK2, false));

        content.addView(Ui.section(this, Lang.t(this,"Copia de seguridad")));
        LinearLayout bk = Ui.card(this);
        bk.addView(Ui.button(this, Lang.t(this,"Exportar configuración (JSON)"), true, v -> {
            String json = ArgentumDb.get(this).exportJson();
            EditText e = new EditText(this); e.setText(json); e.setTextColor(Ui.INK); e.setTextSize(12f);
            new android.app.AlertDialog.Builder(this).setTitle("Copia de seguridad (selecciona y copia)").setView(e)
                .setPositiveButton("Compartir", (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_TEXT, e.getText().toString()); startActivity(Intent.createChooser(i, "Compartir copia"));
                }).setNegativeButton(Lang.t(this,"Cerrar"), null).show();
        }));
        bk.addView(Ui.button(this, Lang.t(this,"Importar configuración (JSON)"), false, v -> {
            EditText e = new EditText(this); e.setHint("Pega aquí el JSON exportado"); e.setTextColor(Ui.INK);
            new android.app.AlertDialog.Builder(this).setTitle("Importar").setView(e)
                .setPositiveButton("Importar", (d, w) -> {
                    int n = ArgentumDb.get(this).importJson(e.getText().toString());
                    Ui.toast(this, n > 0 ? n + " juegos importados" : "JSON no valido"); build();
                }).setNegativeButton(Lang.t(this,"Cancelar"), null).show();
        }));
        content.addView(bk);

        content.addView(Ui.section(this, Lang.t(this,"Idioma")));
        LinearLayout lang = Ui.card(this);
        lang.addView(Ui.text(this, Lang.t(this,"Automático (dispositivo)") + ": " + Lang.detect(this) + " · " + Lang.t(this,"Idioma") + ": " + Lang.label(this), 13, Ui.INK2, false));
        lang.addView(Ui.button(this, Lang.t(this,"Idioma") + ": " + Lang.label(this), true, v -> {
            String[][] l = Lang.LOCALES;
            String[] names = new String[l.length];
            for (int i = 0; i < l.length; i++) names[i] = l[i][1];
            new android.app.AlertDialog.Builder(this).setTitle(Lang.t(this,"Idioma")).setItems(names, (d, w) -> {
                Lang.set(this, l[w][0]);
                Ui.toast(this, Lang.t(this,"Idioma") + ": " + Lang.label(this));
                build();
            }).show();
        }));
        content.addView(lang);

        content.addView(Ui.section(this, Lang.t(this,"Panel de borde") + " · Hugo"));
        LinearLayout edge = Ui.card(this);
        edge.addView(Ui.body(this, Lang.t(this,"Desliza desde el borde") + " · " + Lang.t(this,"Hugo está vigilando")));
        edge.addView(Ui.switchLine(this, Lang.t(this,"Panel de borde"), "Barra fina en el extremo de la pantalla", com.argentum.app.core.HugoService.enabled(this), (b, on) -> {
            com.argentum.app.core.HugoService.setEnabled(this, on);
            if (on && com.argentum.app.core.HugoService.canDraw(this)) com.argentum.app.core.HugoService.start(this);
            else if (!on) com.argentum.app.core.HugoService.stop(this);
        }));
        edge.addView(Ui.switchLine(this, Lang.t(this,"Vigilancia en vivo"), "Hugo ajusta el juego sin salir de la partida", com.argentum.app.core.HugoService.monitoring(this), (b, on) -> com.argentum.app.core.HugoService.setMonitoring(this, on)));
        edge.addView(Ui.switchLine(this, "Auto-iniciar al encender", "Restaura Hugo, Detección y ADB Wi-Fi tras reiniciar", com.argentum.app.core.BootReceiver.enabled(this), (b, on) -> com.argentum.app.core.BootReceiver.setEnabled(this, on)));
        edge.addView(Ui.button(this, Lang.t(this,"Permisos") + ": overlay", false, v -> {
            android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
            i.setData(android.net.Uri.parse("package:" + getPackageName())); startActivity(i);
        }));
        edge.addView(Ui.button(this, Lang.t(this,"Primeros pasos"), false, v -> Ui.open(this, OnboardingActivity.class)));
        for (String line : ArgentumDb.get(this).hugoLog(6)) edge.addView(Ui.text(this, line, 12, Ui.OK, false));
        content.addView(edge);

        content.addView(Ui.section(this, Lang.t(this,"Permisos")));
        LinearLayout p = Ui.card(this);
        p.addView(Ui.button(this, Lang.t(this,"Acceso a estadísticas de uso"), false, v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        p.addView(Ui.button(this, "Acceso a No molestar", false, v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))));
        p.addView(Ui.button(this, Lang.t(this,"Opciones de desarrollador"), false, v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))));
        p.addView(Ui.button(this, "Ajustes de la app (notificaciones)", false, v -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(android.net.Uri.parse("package:" + getPackageName())); startActivity(i);
        }));
        p.addView(Ui.button(this, Lang.t(this,"Notificación de prueba"), false, v -> Notify.test(this)));
        content.addView(p);

        content.addView(Ui.section(this, Lang.t(this,"Diagnóstico")));
        LinearLayout d = Ui.card(this);
        d.addView(Ui.button(this, "Verificar Shizuku + ADB", true, v -> run(Lang.t(this,"Diagnóstico"), () -> AdbWifi.verify(this) + "\n" + AdbWifi.status(this))));
        d.addView(Ui.button(this, "Estado de permisos", false, v -> show("Estado",
                "Shizuku: " + ShizukuBridge.status() + "\n" +
                "Acceso de uso: " + (Optimizer.usageAccess(this) ? "concedido" : "falta") + "\n" +
                "Notificaciones: " + (Optimizer.hasPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) ? "permitidas" : "sin decidir"))));
        d.addView(Ui.button(this, "Restaurar todos los ajustes", false, v -> run("Restaurar", () -> Optimizer.restore(this))));
        content.addView(d);

        content.addView(Ui.section(this, "Acerca de"));
        LinearLayout a = Ui.card(this);
        a.addView(Ui.text(this, "ARGENTUM " + Ui.version(this), 17, Ui.SOFT, true));
        a.addView(Ui.body(this, "GameSpace con Shizuku + ADB, perfiles por juego, plugins, copiloto IA local y detección automática. Compilable en AIDE PLUS o GitHub Actions."));
        content.addView(a);
    }

    private void show(String t, String m) { new android.app.AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton("OK", null).show(); }
    private interface Work { String run(); }
    private void run(String title, Work w) {
        new Thread(() -> {
            String r; try { r = w.run(); } catch (Throwable t) { r = "ERROR: " + t; }
            final String out = r; runOnUiThread(() -> show(title, out));
        }).start();
    }
}
