package com.argentum.app.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.media.AudioTrack;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

import com.argentum.app.core.GraphicsEngine;
import com.argentum.app.core.Launcher;
import com.argentum.app.core.PrivilegeEngine;
import com.argentum.app.core.ThemeEngine;
import com.argentum.app.core.TouchEngine;
import com.argentum.app.db.ArgentumDb;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Cinemática épica antes de abrir un juego (o intro de la app). Toca para saltar. */
public class LaunchFxActivity extends Activity {
    private AudioTrack audio;
    private CinematicView view;

    public static SharedPreferences prefs(Context c) { return c.getSharedPreferences("argentum_fx", Context.MODE_PRIVATE); }
    public static boolean sound(Context c) { return prefs(c).getBoolean("sound", true); }
    public static boolean haptics(Context c) { return prefs(c).getBoolean("haptics", true); }
    public static boolean epicLength(Context c) { return prefs(c).getBoolean("epic", true); }
    public static boolean introEnabled(Context c) { return prefs(c).getBoolean("intro", true); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;

        final String gameId = getIntent().getStringExtra("game");
        final boolean preview = getIntent().getBooleanExtra("preview", false);
        final boolean intro = getIntent().getBooleanExtra("intro", false);
        String fx = getIntent().getStringExtra("fx");
        if (fx == null) fx = ThemeEngine.launchFx(this);
        int style = CinematicView.styleFor(fx);
        int duration = intro ? 1800 : epicLength(this) ? 3200 : 1500;

        ArgentumDb.Game game = gameId == null || gameId.isEmpty() ? null : ArgentumDb.get(this).game(gameId);
        Drawable icon = null;
        String title, subtitle;
        List<String> lines = new ArrayList<>();
        if (game != null) {
            try { icon = getPackageManager().getApplicationIcon(game.pkg); } catch (Throwable ignored) {}
            title = game.name.toUpperCase(Locale.ROOT);
            subtitle = "MODO COMBATE";
            lines.addAll(telemetry(this, game.pkg));
        } else {
            title = intro ? "CENTRO DE COMBATE" : "VISTA PREVIA";
            subtitle = Build.MODEL == null ? "" : Build.MODEL.toUpperCase(Locale.ROOT);
            if (!intro) lines.addAll(telemetry(this, null));
        }

        view = new CinematicView(this, style, duration, title, subtitle, lines, icon, () -> {
            if (!preview && !intro && game != null) Launcher.launchDirect(this, gameId);
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
        view.setOnClickListener(v -> view.skip());
        setContentView(view);
        immersive();

        if (sound(this)) audio = FxSynth.play(style, duration);
        if (haptics(this)) FxSynth.haptics(this, duration);
    }

    /** Solo datos reales del teléfono; nada inventado. */
    static List<String> telemetry(Context c, String pkg) {
        List<String> lines = new ArrayList<>();
        switch (PrivilegeEngine.activeBackend()) {
            case SHIZUKU: lines.add("Motor: Shizuku"); break;
            case ROOT: lines.add("Motor: Root"); break;
            case ADB_LOCAL: lines.add("Motor: ADB"); break;
            default: lines.add("Motor: sin privilegios");
        }
        if (TouchEngine.running()) lines.add("Sensi " + TouchEngine.summary(TouchEngine.load(c)));
        if (pkg != null && GraphicsEngine.active(c, pkg)) {
            GraphicsEngine.Options o = GraphicsEngine.load(c, pkg);
            lines.add("Gráficos: " + GraphicsEngine.LEVELS[o.level] + " · " + o.scalePct + "%");
        }
        float hz = c.getSystemService(android.hardware.display.DisplayManager.class).getDisplay(0).getRefreshRate();
        Intent bat = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int temp = bat == null ? 0 : bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10;
        lines.add("Pantalla " + Math.round(hz) + " Hz" + (temp > 0 ? " · Batería " + temp + "°C" : ""));
        return lines;
    }

    private void immersive() {
        WindowInsetsController ic = getWindow().getDecorView().getWindowInsetsController();
        if (ic == null) return;
        ic.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        ic.hide(WindowInsets.Type.systemBars());
    }

    @Override protected void onDestroy() {
        if (audio != null) {
            try { audio.release(); } catch (Throwable ignored) {}
        }
        super.onDestroy();
    }
}
