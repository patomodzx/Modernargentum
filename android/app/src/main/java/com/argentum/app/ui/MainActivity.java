package com.argentum.app.ui;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.core.AiCopilot;
import com.argentum.app.core.AutoDetectService;
import com.argentum.app.core.AxManager;
import com.argentum.app.core.HugoService;
import com.argentum.app.core.Lang;
import com.argentum.app.core.Launcher;
import com.argentum.app.core.Notify;
import com.argentum.app.core.Optimizer;
import com.argentum.app.core.PrivilegeEngine;
import com.argentum.app.core.ShizukuBridge;
import com.argentum.app.core.ThemeEngine;
import com.argentum.app.db.ArgentumDb;

import java.util.List;

public class MainActivity extends Activity {
    private LinearLayout content;
    private String renderedTheme = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ShizukuBridge.init(() -> runOnUiThread(this::rebuild));
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
        }
        if (!OnboardingActivity.done(this)) { Ui.open(this, OnboardingActivity.class); }
        renderedTheme = ThemeEngine.themeId(this);
        content = Ui.screen(this, "Home");
        rebuild();
    }

    @Override protected void onResume() {
        super.onResume();
        PrivilegeEngine.refresh();
        if (!renderedTheme.equals(ThemeEngine.themeId(this))) {
            renderedTheme = ThemeEngine.themeId(this);
            content = Ui.screen(this, "Home");
        }
        rebuild();
    }

    private void rebuild() {
        if (content == null) return;
        content.removeAllViews();
        int idx = 0;
        ThemeEngine.Theme th = ThemeEngine.current(this);

        android.view.View heroSpace = Ui.heroSpace(this);
        content.addView(heroSpace);
        Ui.animateIn(heroSpace, idx++);

        TextView sub = Ui.text(this, "Game · " + Lang.t(this, "Juegos y rendimiento") + " · " + Lang.label(this), 13.5f, Ui.INK2, true);
        content.addView(sub);
        Ui.animateIn(sub, idx++);

        // Tarjeta hero del dispositivo con medidores circulares animados
        LinearLayout device = Ui.card(this);
        device.addView(Ui.text(this, Build.MODEL + " · Android " + Build.VERSION.RELEASE, 16, Ui.INK, true));

        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        float availGb = mi.availMem / 1073741824f;
        float totalGb = Math.max(1f, mi.totalMem / 1073741824f);
        float hz = getDisplay() != null && getDisplay().getMode() != null ? getDisplay().getMode().getRefreshRate() : 60f;
        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        float temp = bat == null ? 35f : bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 350) / 10f;

        LinearLayout gauges = Ui.row(this);
        android.view.View g1 = Ui.ringGauge(this, "Pantalla", Math.round(hz) + " Hz", hz / 144f, th.accent2);
        android.view.View g2 = Ui.ringGauge(this, "RAM libre", String.format("%.1fG", availGb), availGb / totalGb, Ui.OK);
        android.view.View g3 = Ui.ringGauge(this, Lang.t(this, "Temperatura"), Math.round(temp) + "°C", Math.min(1f, (temp - 20f) / 30f), temp > 42 ? Ui.BAD : Ui.WARN);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        g1.setLayoutParams(gp); g2.setLayoutParams(gp); g3.setLayoutParams(gp);
        gauges.addView(g1); gauges.addView(g2); gauges.addView(g3);
        device.addView(gauges);

        for (String line : Optimizer.deviceInfo(this).split("\n")) device.addView(Ui.text(this, line, 12.5f, Ui.INK2, false));
        content.addView(device);
        Ui.animateIn(device, idx++);

        // Tarjeta glow: Shizuku / Alternativa AX Manager / ADB
        LinearLayout conn = Ui.glowCard(this);
        boolean priv = PrivilegeEngine.isPrivileged();
        conn.addView(Ui.text(this, Lang.t(this, "Conexion") + " · AX Manager", 17, th.soft, true));
        conn.addView(Ui.text(this, PrivilegeEngine.backendLabel(this), 14.5f, priv ? Ui.OK : Ui.WARN, true));
        conn.addView(Ui.text(this, "Shizuku / Root / ARGENTUM ADB · Canal argentum_pairing", 12.5f, Ui.INK2, false));
        LinearLayout connBtns = Ui.row(this);
        android.widget.Button b1 = Ui.button(this, priv ? "AX Manager" : "Conectar / Emparejar", true, v -> Ui.open(this, priv ? AxManagerActivity.class : PairingActivity.class));
        android.widget.Button b2 = Ui.button(this, Lang.t(this, "Detalles de conexion"), false, v -> Ui.open(this, PairingActivity.class));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        bp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
        b1.setLayoutParams(bp); b2.setLayoutParams(bp);
        connBtns.addView(b1); connBtns.addView(b2);
        conn.addView(connBtns);
        if (priv) {
            conn.addView(Ui.button(this, "Auto-desbloquear permisos (AX)", false, v -> new Thread(() -> {
                String res = AxManager.selfUnlockAll(this);
                runOnUiThread(() -> show("AX Self-Unlock", res));
            }).start()));
        }
        content.addView(conn);
        Ui.animateIn(conn, idx++);

        // Tarjeta Personalizacion Glass / Iconos / Fondos + Album / Plantillas
        LinearLayout studio = Ui.card(this, th.accent2);
        studio.addView(Ui.text(this, "Glass Studio · Personaliza tu telefono", 16.5f, th.soft, true));
        studio.addView(Ui.text(this, "Tema: " + th.name + " · Iconos: " + ThemeEngine.iconStyle(this) + " · FX: " + ThemeEngine.launchFx(this), 12.5f, Ui.INK2, false));
        LinearLayout stRow = Ui.row(this);
        android.widget.Button sb1 = Ui.button(this, "Glass · Iconos · Fondos", true, v -> Ui.open(this, PersonalizeActivity.class));
        android.widget.Button sb2 = Ui.button(this, "Album & Plantillas", false, v -> Ui.open(this, AlbumActivity.class));
        sb1.setLayoutParams(bp); sb2.setLayoutParams(bp);
        stRow.addView(sb1); stRow.addView(sb2);
        studio.addView(stRow);
        content.addView(studio);
        Ui.animateIn(studio, idx++);

        // Panel de borde + Pildora FPS + Hugo en vivo
        LinearLayout hugoCard = Ui.card(this, th.accent);
        hugoCard.addView(Ui.text(this, "Hugo · " + Lang.t(this, "Panel de borde"), 16.5f, th.soft, true));
        hugoCard.addView(Ui.switchLine(this, Lang.t(this, "Panel de borde"), Lang.t(this, "Desliza desde el borde"), HugoService.enabled(this), (btn, on) -> {
            HugoService.setEnabled(this, on);
            if (on) {
                if (HugoService.canDraw(this)) {
                    HugoService.start(this);
                    Ui.toast(this, "Panel de borde activado");
                } else {
                    Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
                    i.setData(android.net.Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                }
            } else {
                HugoService.stop(this);
            }
        }));
        hugoCard.addView(Ui.switchLine(this, "Pildora FPS flotante", "Contador arrastrable con temp y tiempo de partida", HugoService.pillEnabled(this), (btn, on) -> {
            HugoService.setPillEnabled(this, on);
            if (HugoService.enabled(this) && HugoService.canDraw(this)) HugoService.start(this);
        }));
        hugoCard.addView(Ui.switchLine(this, Lang.t(this, "Vigilancia en vivo"), Lang.t(this, "Hugo ajusta tu juego en vivo"), HugoService.monitoring(this), (btn, on) -> {
            HugoService.setMonitoring(this, on);
            if (on && HugoService.canDraw(this)) HugoService.start(this);
        }));
        content.addView(hugoCard);
        Ui.animateIn(hugoCard, idx++);

        content.addView(Ui.section(this, Lang.t(this, "Mis juegos")));
        ArgentumDb db = ArgentumDb.get(this);
        List<ArgentumDb.Game> games = db.games();
        LinearLayout row = null;
        int n = 0;
        for (ArgentumDb.Game g : games) {
            if (n % 2 == 0) { row = Ui.row(this); content.addView(row); }
            LinearLayout card = Ui.card(this);
            LinearLayout topRow = Ui.row(this);
            android.view.View iconView = Ui.gameIcon(this, g.pkg, g.name, g.color);
            LinearLayout titleCol = Ui.column(this, 0);
            titleCol.setPadding(Ui.dp(this, 8), 0, 0, 0);
            titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView gTitle = Ui.text(this, g.name, 14.5f, Ui.INK, true);
            gTitle.setMaxLines(1);
            gTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
            titleCol.addView(gTitle);
            ArgentumDb.Config cfg = db.config(g.id);
            titleCol.addView(Ui.text(this, Lang.t(this, "Fluidez") + " " + cfg.fluidity + " · " + (db.launchable(this, g.pkg) ? "APK" : "arena"), 11.5f, Ui.INK2, false));
            topRow.addView(iconView);
            topRow.addView(titleCol);
            card.addView(topRow);
            card.addView(Ui.button(this, Lang.t(this, "Jugar"), true, v -> Launcher.launch(this, g.id)));
            card.addView(Ui.button(this, Lang.t(this, "Configurar"), false, v -> Ui.openGame(this, g.id)));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            p.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            card.setLayoutParams(p);
            if (row != null) row.addView(card);
            Ui.animateIn(card, idx++);
            n++;
        }
        content.addView(Ui.button(this, Lang.t(this, "Biblioteca") + " / " + Lang.t(this, "Escanear instalados"), false, v -> Ui.open(this, GameListActivity.class)));

        content.addView(Ui.section(this, Lang.t(this, "Motor inteligente")));
        LinearLayout auto = Ui.card(this);
        auto.addView(Ui.text(this, Lang.t(this, "Deteccion Automatica"), 16.5f, Ui.INK, true));
        auto.addView(Ui.body(this, "Potencia juegos abiertos desde cualquier lugar, aplica su perfil y lo restaura al salir."));
        auto.addView(Ui.switchLine(this, Lang.t(this, "Activo"), Optimizer.usageAccess(this) ? "Acceso a estadisticas de uso concedido" : "Falta acceso a estadisticas de uso", AutoDetectService.enabled(this), (btn, on) -> {
            AutoDetectService.setEnabled(this, on);
            if (on) { AutoDetectService.start(this); Ui.toast(this, "Deteccion automatica activa"); }
            else { AutoDetectService.stop(this); Ui.toast(this, "Deteccion automatica apagada"); }
        }));
        auto.addView(Ui.button(this, Lang.t(this, "Acceso a estadisticas de uso"), false, v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        content.addView(auto);

        content.addView(Ui.section(this, Lang.t(this, "Perfiles listos")));
        String[] names = {"Battery", "Balance", "Maximum"};
        String[][] sets = {
            {"hz_lock", "anim"}, {"cpu_boost", "anim"}, {"cpu_boost", "hz_lock", "standby", "anim"}
        };
        LinearLayout pr = Ui.row(this);
        for (int i = 0; i < names.length; i++) {
            final int pIdx = i;
            TextView t = Ui.text(this, names[i], 14, th.soft, true);
            t.setGravity(android.view.Gravity.CENTER);
            t.setBackground(Ui.round(th.surfaceGlass, 8));
            t.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            pp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
            t.setLayoutParams(pp);
            t.setOnClickListener(v -> {
                Ui.pulse(v);
                new Thread(() -> {
                    for (String id : sets[pIdx]) Optimizer.applyTweak(MainActivity.this, id, true);
                    runOnUiThread(() -> { Ui.toast(MainActivity.this, Lang.t(this, "Perfil aplicado") + ": " + names[pIdx]); rebuild(); });
                }).start();
            });
            pr.addView(t);
        }
        content.addView(pr);

        content.addView(Ui.section(this, Lang.t(this, "Acciones")));
        content.addView(Ui.button(this, Lang.t(this, "Optimizar ya"), true, v -> new Thread(() -> {
            String log = Optimizer.optimize(MainActivity.this);
            runOnUiThread(() -> show("Optimizacion completa", log));
        }).start()));
        content.addView(Ui.button(this, Lang.t(this, "Restaurar sistema"), false, v -> new Thread(() -> {
            String log = Optimizer.restore(MainActivity.this);
            runOnUiThread(() -> show("Sistema restaurado", log));
        }).start()));
        content.addView(Ui.button(this, "Modulos e IA Hugo", false, v -> Ui.open(this, ModulesActivity.class)));
        content.addView(Ui.button(this, Lang.t(this, "Ajustes y copia de seguridad"), false, v -> Ui.open(this, SettingsActivity.class)));
        content.addView(Ui.button(this, "Hugo · " + Lang.t(this, "Hablar con Hugo"), false, v -> show("Hugo", AiCopilot.recommend(this, games.isEmpty() ? "" : games.get(0).id))));
        content.addView(Ui.text(this, "ARGENTUM 19.0.0 · Liquid Glass · AX Manager · Hugo", 12, Ui.INK3, false));
    }

    private void show(String title, String msg) {
        new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show();
    }
}
