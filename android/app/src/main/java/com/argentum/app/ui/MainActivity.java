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
        if (b == null && OnboardingActivity.done(this) && LaunchFxActivity.introEnabled(this)) {
            startActivity(new Intent(this, LaunchFxActivity.class).putExtra("intro", true));
        }
    }

    @Override protected void onResume() {
        super.onResume();
        PrivilegeEngine.refresh();
        new Thread(() -> Launcher.restoreIfNeeded(getApplicationContext())).start();
        if (!renderedTheme.equals(ThemeEngine.themeId(this))) {
            renderedTheme = ThemeEngine.themeId(this);
            content = Ui.screen(this, "Home");
        }
        rebuild();
    }

    private Fx.Reactor reactor;
    private boolean switching = false;

    private boolean powered() { return AutoDetectService.enabled(this) && HugoService.enabled(this); }

    private void paintReactor() {
        if (reactor == null) return;
        boolean on = powered() && ShizukuBridge.isReady();
        int n = com.argentum.app.core.Arsenal.active(this).size();
        reactor.set(on, switching, switching ? "UN MOMENTO" : on ? "ACTIVO" : "ACTIVAR",
                switching ? "Preparando el teléfono" : on ? (n > 0 ? n + " funciones fijas · Hugo listo" : "Abre un juego") : ShizukuBridge.isReady() ? "Toca para empezar" : "Falta conectar");
    }

    /** Un toque: da los permisos, arranca la detección y Hugo. Otro: lo apaga y devuelve el teléfono a como estaba. */
    private void togglePower() {
        if (switching) return;
        if (!ShizukuBridge.isReady()) { Ui.open(this, PairingActivity.class); return; }
        boolean turnOn = !powered();
        switching = true;
        paintReactor();
        if (turnOn && LaunchFxActivity.haptics(this)) FxSynth.haptics(this, 1400);
        Gamer.bg(this, () -> {
            if (!turnOn) return Optimizer.restore(this);
            AxManager.selfUnlockAll(this);
            PrivilegeEngine.run("cmd deviceidle whitelist +" + getPackageName()); // que Android no cierre a Hugo
            return Optimizer.usageAccess(this) && HugoService.canDraw(this) ? "" : "Falta un permiso: acceso de uso o ventana flotante";
        }, r -> {
            switching = false;
            AutoDetectService.setEnabled(this, turnOn);
            HugoService.setEnabled(this, turnOn);
            HugoService.setMonitoring(this, turnOn);
            if (turnOn) { AutoDetectService.start(this); HugoService.start(this); }
            else { AutoDetectService.stop(this); HugoService.stop(this); }
            if (!r.isEmpty()) Ui.toast(this, r.split("\n")[0]);
            paintReactor();
            content.postDelayed(this::rebuild, 900);
        });
    }

    private android.view.View combatCenter() {
        LinearLayout box = Ui.column(this, 0);
        reactor = new Fx.Reactor(this, powered() && ShizukuBridge.isReady());
        reactor.setOnClickListener(v -> togglePower());
        paintReactor();
        box.addView(reactor, new LinearLayout.LayoutParams(-1, -2));
        boolean engine = com.argentum.app.core.TouchEngine.running();
        int on = com.argentum.app.core.Arsenal.active(this).size();
        int pending = com.argentum.app.core.Journal.entries(this).size();
        box.addView(Gamer.pair(this,
                Gamer.tile(this, "bolt", "Arsenal", on == 0 ? com.argentum.app.core.Arsenal.all().size() + " funciones" : on + " encendidas", Gamer.VIOLET, () -> Ui.open(this, ArsenalActivity.class)),
                Gamer.tile(this, "aim", "Sensi X/Y", engine ? "Activa" : "Ejes, ultra y estable", Gamer.CRIMSON, () -> Ui.open(this, SensiActivity.class))));
        box.addView(Gamer.pair(this,
                Gamer.tile(this, "combo", "Macros y combos", "Graba o arma pasos", Gamer.AMBER, () -> Ui.open(this, MacroActivity.class)),
                Gamer.tile(this, "pixels", "Gráficos patata", "Free Fire y otros", Gamer.LIME, () -> Ui.open(this, GraphicsActivity.class))));
        box.addView(Gamer.pair(this,
                Gamer.tile(this, "screen", "Resolución", "Pantalla, DPI y Hz", Gamer.CYAN, () -> Ui.open(this, ScreenActivity.class)),
                Gamer.tile(this, "pulse", "Estado", "Calor, carga y red", Gamer.LIME, () -> Ui.open(this, StatusActivity.class))));
        box.addView(Gamer.pair(this,
                Gamer.tile(this, "finger", "Laboratorio", "Prueba tu pantalla", Gamer.CYAN, () -> Ui.open(this, TouchLabActivity.class)),
                Gamer.tile(this, "undo", "Revertir", pending == 0 ? "Todo original" : pending + " cambios", Gamer.STEEL, () -> Ui.open(this, RevertActivity.class))));
        return box;
    }

    private void rebuild() {
        if (content == null) return;
        content.removeAllViews();
        int idx = 0;
        ThemeEngine.Theme th = ThemeEngine.current(this);

        android.view.View heroSpace = Ui.heroSpace(this);
        content.addView(heroSpace);
        Ui.animateIn(heroSpace, idx++);


        android.view.View combat = combatCenter();
        content.addView(combat);
        Ui.animateIn(combat, idx++);

        // Tarjeta hero del dispositivo con medidores circulares animados
        LinearLayout device = Ui.card(this);
        device.addView(Ui.text(this, Build.MODEL + " · Android " + Build.VERSION.RELEASE, 16, Ui.INK, true));

        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        float availGb = mi.availMem / 1073741824f;
        float totalGb = Math.max(1f, mi.totalMem / 1073741824f);
        android.view.Display screen = getSystemService(android.hardware.display.DisplayManager.class).getDisplay(android.view.Display.DEFAULT_DISPLAY);
        float hz = screen != null && screen.getMode() != null ? screen.getMode().getRefreshRate() : 60f;
        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        float temp = bat == null ? 0f : bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;

        LinearLayout gauges = Ui.row(this);
        android.view.View g1 = Ui.ringGauge(this, "Pantalla", Math.round(hz) + " Hz", hz / 144f, th.accent2);
        android.view.View g2 = Ui.ringGauge(this, "RAM libre", String.format("%.1fG", availGb), availGb / totalGb, Ui.OK);
        android.view.View g3 = Ui.ringGauge(this, Lang.t(this, "Temperatura"), (temp <= 0 ? "—" : Math.round(temp) + "°C"), Math.min(1f, (temp - 20f) / 30f), temp > 42 ? Ui.BAD : Ui.WARN);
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
        conn.addView(Ui.text(this, Lang.t(this, "Conexión") + " · AX Manager", 17, th.soft, true));
        conn.addView(Ui.text(this, PrivilegeEngine.backendLabel(this), 14.5f, priv ? Ui.OK : Ui.WARN, true));
        LinearLayout connBtns = Ui.row(this);
        android.widget.Button b1 = Ui.button(this, priv ? "AX Manager" : "Conectar / Emparejar", true, v -> Ui.open(this, priv ? AxManagerActivity.class : PairingActivity.class));
        android.widget.Button b2 = Ui.button(this, Lang.t(this, "Detalles de conexión"), false, v -> Ui.open(this, PairingActivity.class));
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
        studio.addView(Ui.text(this, "Glass Studio · Personaliza tu teléfono", 16.5f, th.soft, true));
        studio.addView(Ui.text(this, "Tema: " + th.name + " · Iconos: " + ThemeEngine.iconStyle(this) + " · FX: " + ThemeEngine.launchFx(this), 12.5f, Ui.INK2, false));
        LinearLayout stRow = Ui.row(this);
        android.widget.Button sb1 = Ui.button(this, "Glass · Iconos · Fondos", true, v -> Ui.open(this, PersonalizeActivity.class));
        android.widget.Button sb2 = Ui.button(this, "Álbum & Plantillas", false, v -> Ui.open(this, AlbumActivity.class));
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
        hugoCard.addView(Ui.switchLine(this, "Píldora FPS flotante", "Contador arrastrable con temp y tiempo de partida", HugoService.pillEnabled(this), (btn, on) -> {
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
        java.util.Collections.sort(games, (x, y) -> Boolean.compare(db.launchable(this, y.pkg), db.launchable(this, x.pkg)));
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
            ArgentumDb.Stats gs = db.stats(g.id);
            titleCol.addView(Ui.text(this, !db.launchable(this, g.pkg) ? "No instalado" : gs.count == 0 ? "Sin partidas" : Math.round(gs.avgFps) + " FPS de media", 11.5f, Ui.INK2, false));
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
        auto.addView(Ui.text(this, Lang.t(this, "Detección Automática"), 16.5f, Ui.INK, true));
        auto.addView(Ui.body(this, "Potencia juegos abiertos desde cualquier lugar, aplica su perfil y lo restaura al salir."));
        auto.addView(Ui.switchLine(this, Lang.t(this, "Activo"), Optimizer.usageAccess(this) ? "Acceso a estadísticas de uso concedido" : "Falta acceso a estadísticas de uso", AutoDetectService.enabled(this), (btn, on) -> {
            AutoDetectService.setEnabled(this, on);
            if (on) { AutoDetectService.start(this); Ui.toast(this, "Detección automática activa"); }
            else { AutoDetectService.stop(this); Ui.toast(this, "Detección automática apagada"); }
        }));
        auto.addView(Ui.button(this, Lang.t(this, "Acceso a estadísticas de uso"), false, v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        content.addView(auto);

        content.addView(Ui.section(this, Lang.t(this, "Perfiles listos")));
        String[] names = {"Batería", "Equilibrio", "Máximo"};
        String[][] sets = {
            {"hz_60", "standby", "mobile_idle"}, {"anim", "wifi_scan", "standby"}, {"cpu_boost", "hz_lock", "anim", "net_bg", "wifi_scan"}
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
            runOnUiThread(() -> show("Optimización completa", log));
        }).start()));
        content.addView(Ui.button(this, Lang.t(this, "Restaurar sistema"), false, v -> new Thread(() -> {
            String log = Optimizer.restore(MainActivity.this);
            runOnUiThread(() -> show("Sistema restaurado", log));
        }).start()));
        content.addView(Ui.button(this, Lang.t(this, "Ajustes y copia de seguridad"), false, v -> Ui.open(this, SettingsActivity.class)));
        content.addView(Ui.button(this, "Hugo · " + Lang.t(this, "Hablar con Hugo"), false, v -> show("Hugo", AiCopilot.recommend(this, games.isEmpty() ? "" : games.get(0).id))));
        content.addView(Ui.text(this, "ARGENTUM " + Ui.version(this), 12, Ui.INK3, false));
    }

    private void show(String title, String msg) {
        new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show();
    }
}
