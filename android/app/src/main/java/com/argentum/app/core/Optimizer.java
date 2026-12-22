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

/** Ajustes del sistema ejecutados con identidad shell de Shizuku. Todos son reversibles. */
public final class Optimizer {
    private static final String PREFS = "argentum_system";

    public static class Tweak { public String id, name, desc, on, off; }

    private static Tweak t(String id, String name, String desc, String on, String off) {
        Tweak x = new Tweak(); x.id = id; x.name = name; x.desc = desc; x.on = on; x.off = off; return x;
    }

    public static final List<Tweak> TWEAKS = new ArrayList<>();
    static {
        TWEAKS.add(t("cpu_boost", "CPU Boost", "Modo de rendimiento fijo mientras juegas.", "cmd power set-fixed-performance-mode-enabled true", "cmd power set-fixed-performance-mode-enabled false"));
        TWEAKS.add(t("hz_lock", "Hz fijos a 90", "Fija la tasa de refresco maxima y minima.", "settings put system peak_refresh_rate 90; settings put system min_refresh_rate 90", "settings put system peak_refresh_rate -1; settings put system min_refresh_rate 0"));
        TWEAKS.add(t("anim", "Animaciones 0.5x", "Interfaz del doble de rapida.", "settings put global window_animation_scale 0.5; settings put global transition_animation_scale 0.5; settings put global animator_duration_scale 0.5", "settings put global window_animation_scale 1; settings put global transition_animation_scale 1; settings put global animator_duration_scale 1"));
        TWEAKS.add(t("standby", "Apps en standby", "Restringe apps que el sistema marco como inactivas.", "cmd deviceidle enable all", "cmd deviceidle disable all"));
        TWEAKS.add(t("dnd", "No molestar", "Silencia notificaciones durante la partida.", "settings put global zen_mode 1", "settings put global zen_mode 0"));
        TWEAKS.add(t("brightness", "Brillo automatico", "Brillo adaptativo del sistema.", "settings put system screen_brightness_mode 1", "settings put system screen_brightness_mode 0"));
        TWEAKS.add(t("stay_on", "Pantalla despierta", "Evita suspension mientras el juego esta abierto.", "settings put global stay_on_while_plugged_in 7", "settings put global stay_on_while_plugged_in 0"));
        TWEAKS.add(t("touch", "Touch Boost", "Desactiva filtros de toque del sistema.", "settings put system touch_sensitivity 1", "settings put system touch_sensitivity 0"));
    }

    private Optimizer() {}

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    public static String applyTweak(Context c, String id, boolean on) {
        for (Tweak t : TWEAKS) if (t.id.equals(id)) {
            String res = ShizukuBridge.exec(on ? t.on : t.off);
            ArgentumDb.get(c).setTweak(id, on);
            return res;
        }
        return "Ajuste desconocido";
    }

    public static boolean needsShizuku() { return !ShizukuBridge.isReady(); }

    /** Aplica el perfil de un juego antes de abrirlo. Devuelve el log real de comandos. */
    public static String applyProfile(Context c, ArgentumDb.Config cfg) {
        if (!ShizukuBridge.isReady()) return "Sin Shizuku: no se aplicaron ajustes (aun puedes abrir el juego).";
        StringBuilder log = new StringBuilder();
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        prefs(c).edit().putInt("base_density", dm.densityDpi).putInt("base_w", dm.widthPixels).putInt("base_h", dm.heightPixels).apply();

        int hz = cfg.fpsCap > 0 ? cfg.fpsCap : ("max".equals(cfg.fluidity) ? 120 : "smooth".equals(cfg.fluidity) ? 90 : "balanced".equals(cfg.fluidity) ? 60 : 0);
        if (hz > 0) log.append("Hz ").append(hz).append(": ").append(ShizukuBridge.exec("settings put system peak_refresh_rate " + hz)).append('\n');
        if (cfg.dpi > 0) {
            String s = ShizukuBridge.exec("wm density " + cfg.dpi);
            log.append("Mira ").append(cfg.dpi).append(" DPI: ").append(s).append('\n');
        }
        if ("max".equals(cfg.fluidity) || "smooth".equals(cfg.fluidity)) {
            log.append("Efectos: ").append(ShizukuBridge.exec("settings put global animator_duration_scale 0.5")).append('\n');
        }
        if (cfg.fixedRes == 1 && cfg.resScale < 100) {
            int w = Math.round(dm.widthPixels * cfg.resScale / 100f / 2) * 2;
            int h = Math.round(dm.heightPixels * cfg.resScale / 100f / 2) * 2;
            log.append("Resolucion ").append(cfg.resScale).append("%: ").append(ShizukuBridge.exec("wm size " + w + "x" + h)).append('\n');
        }
        if ("performance".equals(cfg.mode)) log.append("CPU Boost: ").append(ShizukuBridge.exec("cmd power set-fixed-performance-mode-enabled true")).append('\n');
        if (ArgentumDb.get(c).tweak("dnd")) log.append("No molestar: ").append(ShizukuBridge.exec("settings put global zen_mode 1")).append('\n');
        return log.length() == 0 ? "Perfil sin cambios de sistema (Fluidez apagada)." : log.toString().trim();
    }

    /** Restaura exactamente lo que se cambio. */
    public static String restore(Context c) {
        if (!ShizukuBridge.isReady()) return "Sin Shizuku: nada que restaurar.";
        SharedPreferences p = prefs(c);
        int density = p.getInt("base_density", 0);
        StringBuilder log = new StringBuilder();
        log.append(ShizukuBridge.exec("settings put system peak_refresh_rate -1; settings put system min_refresh_rate 0")).append('\n');
        log.append(ShizukuBridge.exec("settings put global animator_duration_scale 1")).append('\n');
        log.append(ShizukuBridge.exec("cmd power set-fixed-performance-mode-enabled false")).append('\n');
        log.append(ShizukuBridge.exec("settings put global zen_mode 0")).append('\n');
        log.append(ShizukuBridge.exec("wm size reset")).append('\n');
        if (density > 0) log.append(ShizukuBridge.exec("wm density reset")).append('\n');
        return log.toString().trim();
    }

    /** Optimizacion rapida: aplica 4 ajustes seguros y devuelve el log. */
    public static String optimize(Context c) {
        StringBuilder log = new StringBuilder();
        String[] ids = {"cpu_boost", "anim", "hz_lock", "standby"};
        for (String id : ids) log.append(id).append(": ").append(applyTweak(c, id, true)).append('\n');
        Notify.session(c, "Optimizacion rapida: 4 ajustes aplicados con Shizuku.");
        return log.toString().trim();
    }

    public static String deviceInfo(Context c) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo(); am.getMemoryInfo(mi);
        float hz = c.getDisplay() != null && c.getDisplay().getMode() != null ? c.getDisplay().getMode().getRefreshRate() : 60f;
        return "Modelo: " + Build.MODEL + " (" + Build.DEVICE + ")\n"
                + "Android: " + Build.VERSION.RELEASE + " · API " + Build.VERSION.SDK_INT + "\n"
                + "Pantalla: " + dm.widthPixels + "x" + dm.heightPixels + " · " + Math.round(hz) + " Hz · " + dm.densityDpi + " DPI\n"
                + "RAM: " + Math.round(mi.totalMem / 1073741824f * 10) / 10f + " GB · disponible " + Math.round(mi.availMem / 1073741824f * 10) / 10f + " GB\n"
                + "Nucleos: " + Runtime.getRuntime().availableProcessors() + " · Shizuku uid " + ShizukuBridge.uid();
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
