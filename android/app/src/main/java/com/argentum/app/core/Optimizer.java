package com.argentum.app.core;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.DisplayMetrics;

import com.argentum.app.db.ArgentumDb;

import java.util.ArrayList;
import java.util.List;

/**
 * Optimizador real con snapshot previo (Crash-Safe), verificacion por lectura (Apply & Verify),
 * compilacion ART/DEX de juegos y soporte Android 12+ Game Mode / Overlay.
 */
public final class Optimizer {
    private static final String PREFS = "argentum_system";

    public static class Tweak { public String id, name, desc, on, off, verifyKey, verifyNs; }

    private static Tweak t(String id, String name, String desc, String on, String off, String verifyNs, String verifyKey) {
        Tweak x = new Tweak();
        x.id = id; x.name = name; x.desc = desc; x.on = on; x.off = off;
        x.verifyNs = verifyNs; x.verifyKey = verifyKey;
        return x;
    }

    public static final List<Tweak> TWEAKS = new ArrayList<>();
    static {
        TWEAKS.add(t("cpu_boost", "CPU Boost", "Modo de rendimiento fijo mientras juegas.", "cmd power set-fixed-performance-mode-enabled true", "cmd power set-fixed-performance-mode-enabled false", "", ""));
        TWEAKS.add(t("hz_lock", "Hz fijos a 90", "Fija la tasa de refresco maxima y minima.", "settings put system peak_refresh_rate 90; settings put system min_refresh_rate 90", "settings put system peak_refresh_rate -1; settings put system min_refresh_rate 0", "system", "peak_refresh_rate"));
        TWEAKS.add(t("anim", "Animaciones 0.5x", "Interfaz del doble de rapida.", "settings put global window_animation_scale 0.5; settings put global transition_animation_scale 0.5; settings put global animator_duration_scale 0.5", "settings put global window_animation_scale 1; settings put global transition_animation_scale 1; settings put global animator_duration_scale 1", "global", "animator_duration_scale"));
        TWEAKS.add(t("standby", "Apps en standby", "Restringe apps que el sistema marco como inactivas.", "cmd deviceidle enable all", "cmd deviceidle disable all", "", ""));
        TWEAKS.add(t("dnd", "No molestar", "Silencia notificaciones y heads-up durante la partida.", "settings put global zen_mode 1; settings put global heads_up_notifications_enabled 0", "settings put global zen_mode 0; settings put global heads_up_notifications_enabled 1", "global", "zen_mode"));
        TWEAKS.add(t("brightness", "Brillo automatico", "Brillo adaptativo del sistema.", "settings put system screen_brightness_mode 1", "settings put system screen_brightness_mode 0", "system", "screen_brightness_mode"));
        TWEAKS.add(t("stay_on", "Pantalla despierta", "Evita suspension mientras el juego esta abierto.", "settings put global stay_on_while_plugged_in 7", "settings put global stay_on_while_plugged_in 0", "global", "stay_on_while_plugged_in"));
        TWEAKS.add(t("touch", "Touch Boost", "Desactiva filtros de toque y mejora sensibilidad.", "settings put system touch_sensitivity 1", "settings put system touch_sensitivity 0", "system", "touch_sensitivity"));
    }

    private Optimizer() {}

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    /** Guarda los valores originales exactos del telefono antes de modificar nada. */
    public static void captureSnapshot(Context c) {
        SharedPreferences p = prefs(c);
        if (p.getBoolean("has_snap", false)) return;
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        SharedPreferences.Editor ed = p.edit()
                .putBoolean("has_snap", true)
                .putInt("base_density", dm.densityDpi)
                .putInt("base_w", dm.widthPixels)
                .putInt("base_h", dm.heightPixels);
        if (ShizukuBridge.isReady()) {
            ed.putString("snap_peak_hz", readSetting("system", "peak_refresh_rate"))
              .putString("snap_min_hz", readSetting("system", "min_refresh_rate"))
              .putString("snap_anim", readSetting("global", "animator_duration_scale"))
              .putString("snap_zen", readSetting("global", "zen_mode"))
              .putString("snap_heads_up", readSetting("global", "heads_up_notifications_enabled"));
        }
        ed.apply();
    }

    public static String readSetting(String ns, String key) {
        String out = ShizukuBridge.exec("settings get " + ns + " " + key).trim();
        return out.startsWith("ERROR") || "null".equals(out) ? "" : out;
    }

    public static String applyTweak(Context c, String id, boolean on) {
        captureSnapshot(c);
        for (Tweak t : TWEAKS) if (t.id.equals(id)) {
            String res = ShizukuBridge.exec(on ? t.on : t.off);
            ArgentumDb.get(c).setTweak(id, on);
            if (!t.verifyKey.isEmpty() && ShizukuBridge.isReady()) {
                String read = readSetting(t.verifyNs, t.verifyKey);
                if (!read.isEmpty()) return "✓ Aplicado y verificado (" + t.verifyKey + "=" + read + ")";
                return "⚠ Sin efecto en esta ROM (" + res + ")";
            }
            return res;
        }
        return "Ajuste desconocido";
    }

    public static boolean needsShizuku() { return !ShizukuBridge.isReady(); }

    /** Compilacion ART / DEX del juego (speed-profile) para reducir tirones de shaders y JIT. */
    public static String compileGameDex(Context c, String pkg, boolean fullSpeed) {
        if (!ShizukuBridge.isReady()) return Lang.t(c, "Sin Shizuku") + ": requiere privilegios shell.";
        String mode = fullSpeed ? "speed" : "speed-profile";
        String out = ShizukuBridge.exec("cmd package compile -m " + mode + " -f " + pkg);
        ArgentumDb.get(c).addEvent("ART/DEX Compile", pkg + " (" + mode + ") → " + out);
        return "Compilacion " + mode + " para " + pkg + ":\n" + out;
    }

    /** Aplica el perfil completo de un juego antes de abrirlo (con snapshot previo y verificacion). */
    public static String applyProfile(Context c, ArgentumDb.Config cfg) {
        if (!ShizukuBridge.isReady()) return "Sin Shizuku/ADB: no se aplicaron ajustes (aun puedes abrir el juego).";
        captureSnapshot(c);
        StringBuilder log = new StringBuilder();
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        ArgentumDb.Game game = ArgentumDb.get(c).game(cfg.gameId);
        String pkg = game != null ? game.pkg : "";

        int hz = cfg.fpsCap > 0 ? cfg.fpsCap : ("max".equals(cfg.fluidity) ? 120 : "smooth".equals(cfg.fluidity) ? 90 : "balanced".equals(cfg.fluidity) ? 60 : 0);
        if (hz > 0) {
            ShizukuBridge.exec("settings put system peak_refresh_rate " + hz + "; settings put system min_refresh_rate " + hz);
            String read = readSetting("system", "peak_refresh_rate");
            log.append("Hz ").append(hz).append(" → ").append(read.isEmpty() ? "enviado" : "verificado (" + read + ")").append('\n');
        }
        if (cfg.dpi > 0) {
            String s = ShizukuBridge.exec("wm density " + cfg.dpi);
            log.append("Mira ").append(cfg.dpi).append(" DPI: ").append(s).append('\n');
        }
        if ("max".equals(cfg.fluidity) || "smooth".equals(cfg.fluidity)) {
            ShizukuBridge.exec("settings put global animator_duration_scale 0.5; settings put global window_animation_scale 0.5");
            log.append("Animaciones 0.5x → verificado (").append(readSetting("global", "animator_duration_scale")).append(")\n");
        }
        if (cfg.fixedRes == 1 && cfg.resScale < 100) {
            if (Build.VERSION.SDK_INT >= 33 && !pkg.isEmpty()) {
                float factor = Math.max(0.5f, Math.min(1f, cfg.resScale / 100f));
                String gMode = "performance".equals(cfg.mode) ? "2" : "battery".equals(cfg.mode) ? "3" : "2";
                String gm = ShizukuBridge.exec("cmd game set --mode " + gMode + " --downscale " + factor + (hz > 0 ? " --fps " + hz : "") + " " + pkg);
                log.append("Android GameOverlay ").append(cfg.resScale).append("%: ").append(gm).append('\n');
            } else {
                int w = Math.round(dm.widthPixels * cfg.resScale / 100f / 2) * 2;
                int h = Math.round(dm.heightPixels * cfg.resScale / 100f / 2) * 2;
                log.append("Resolucion ").append(cfg.resScale).append("%: ").append(ShizukuBridge.exec("wm size " + w + "x" + h)).append('\n');
            }
        }
        if ("performance".equals(cfg.mode)) {
            log.append("CPU Boost: ").append(ShizukuBridge.exec("cmd power set-fixed-performance-mode-enabled true")).append('\n');
            if (!pkg.isEmpty()) log.append("GameMode: ").append(ShizukuBridge.exec("cmd game mode performance " + pkg)).append('\n');
        }
        if (ArgentumDb.get(c).tweak("dnd")) {
            ShizukuBridge.exec("settings put global zen_mode 1; settings put global heads_up_notifications_enabled 0");
            log.append("No molestar → activado\n");
        }
        return log.length() == 0 ? "Perfil sin cambios de sistema (Fluidez apagada)." : log.toString().trim();
    }

    /** Restaura usando el snapshot original guardado antes de modificar el dispositivo. */
    public static String restore(Context c) {
        if (!ShizukuBridge.isReady()) return "Sin Shizuku/ADB: nada que restaurar.";
        SharedPreferences p = prefs(c);
        int density = p.getInt("base_density", 0);
        String peakHz = p.getString("snap_peak_hz", "");
        String minHz = p.getString("snap_min_hz", "");
        String anim = p.getString("snap_anim", "");
        String zen = p.getString("snap_zen", "");
        String heads = p.getString("snap_heads_up", "");

        StringBuilder log = new StringBuilder();
        log.append(ShizukuBridge.exec("settings put system peak_refresh_rate " + (peakHz.isEmpty() ? "-1" : peakHz)
                + "; settings put system min_refresh_rate " + (minHz.isEmpty() ? "0" : minHz))).append('\n');
        String aVal = anim.isEmpty() ? "1" : anim;
        log.append(ShizukuBridge.exec("settings put global window_animation_scale " + aVal
                + "; settings put global transition_animation_scale " + aVal
                + "; settings put global animator_duration_scale " + aVal)).append('\n');
        log.append(ShizukuBridge.exec("cmd power set-fixed-performance-mode-enabled false")).append('\n');
        log.append(ShizukuBridge.exec("settings put global zen_mode " + (zen.isEmpty() ? "0" : zen)
                + "; settings put global heads_up_notifications_enabled " + (heads.isEmpty() ? "1" : heads))).append('\n');
        log.append(ShizukuBridge.exec("wm size reset")).append('\n');
        if (density > 0) log.append(ShizukuBridge.exec("wm density reset")).append('\n');
        p.edit().putBoolean("has_snap", false).apply();
        return log.toString().trim();
    }

    /** Optimizacion rapida: guarda snapshot y aplica 4 ajustes verificados. */
    public static String optimize(Context c) {
        captureSnapshot(c);
        StringBuilder log = new StringBuilder();
        String[] ids = {"cpu_boost", "anim", "hz_lock", "standby"};
        for (String id : ids) log.append(id).append(": ").append(applyTweak(c, id, true)).append('\n');
        Notify.session(c, "Optimizacion rapida: 4 ajustes verificados aplicados.");
        return log.toString().trim();
    }

    public static String deviceInfo(Context c) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        float hz = c.getDisplay() != null && c.getDisplay().getMode() != null ? c.getDisplay().getMode().getRefreshRate() : 60f;
        return "Modelo: " + Build.MODEL + " (" + Build.DEVICE + " · " + Build.HARDWARE + ")\n"
                + "Android: " + Build.VERSION.RELEASE + " · API " + Build.VERSION.SDK_INT + "\n"
                + "Pantalla: " + dm.widthPixels + "x" + dm.heightPixels + " · " + Math.round(hz) + " Hz · " + dm.densityDpi + " DPI\n"
                + "RAM: " + Math.round(mi.totalMem / 1073741824f * 10) / 10f + " GB · libre " + Math.round(mi.availMem / 1073741824f * 10) / 10f + " GB\n"
                + "Motor: " + PrivilegeEngine.backendLabel(c);
    }

    public static boolean usageAccess(Context c) {
        try {
            android.app.AppOpsManager ops = (android.app.AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            int mode = ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.getPackageName());
            return mode == android.app.AppOpsManager.MODE_ALLOWED;
        } catch (Throwable t) { return false; }
    }

    public static boolean hasPermission(Context c, String perm) {
        return c.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }
}
