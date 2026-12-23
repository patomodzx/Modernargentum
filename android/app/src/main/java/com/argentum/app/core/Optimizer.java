package com.argentum.app.core;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.DisplayMetrics;

import com.argentum.app.db.ArgentumDb;

/** Acciones rápidas (un toque) sobre el Arsenal y utilidades del dispositivo. */
public final class Optimizer {
    public static final String[] QUICK = {"cpu_boost", "hz_lock", "anim", "net_bg", "wifi_scan"};

    private Optimizer() {}

    public static String applyTweak(Context c, String id, boolean on) {
        Arsenal.Fn f = Arsenal.find(id);
        if (f == null) return "Función desconocida";
        if (!ShizukuBridge.isReady()) return Arsenal.describe(Arsenal.Status.NO_ACCESS);
        if (!on) { Arsenal.disable(c, id, ""); return f.title + ": apagada"; }
        return f.title + ": " + Arsenal.describe(Arsenal.enable(c, id, "")).toLowerCase(java.util.Locale.ROOT);
    }

    public static String optimize(Context c) {
        if (!ShizukuBridge.isReady()) return Arsenal.describe(Arsenal.Status.NO_ACCESS);
        int ok = 0;
        StringBuilder log = new StringBuilder();
        for (String id : QUICK) {
            Arsenal.Status st = Arsenal.enable(c, id, "");
            if (st == Arsenal.Status.OK || st == Arsenal.Status.ALREADY) ok++;
            log.append(Arsenal.find(id).title).append(": ").append(Arsenal.describe(st)).append('\n');
        }
        return ok + " de " + QUICK.length + " ajustes activos\n" + log + Arsenal.freeRam(c);
    }

    /** Termina la partida y apaga lo que el Arsenal tenga encendido. */
    public static String restore(Context c) {
        if (!ShizukuBridge.isReady()) return Arsenal.describe(Arsenal.Status.NO_ACCESS);
        String s = GameSession.end(c);
        int n = 0;
        for (String id : Arsenal.active(c)) { Arsenal.disable(c, id, ""); n++; }
        return s + (n > 0 ? "\n" + n + " funciones apagadas" : "");
    }

    public static String applyProfile(Context c, ArgentumDb.Config cfg) { return GameSession.start(c, cfg.gameId); }

    /** Compila el juego por adelantado (ART) para que no lo haga en plena partida. */
    public static String compileGameDex(Context c, String pkg, boolean fullSpeed) {
        if (!ShizukuBridge.isReady()) return Arsenal.describe(Arsenal.Status.NO_ACCESS);
        if (!GraphicsEngine.validPackage(pkg)) return "Paquete no válido";
        PrivilegeEngine.Result r = PrivilegeEngine.run("cmd package compile -m " + (fullSpeed ? "speed" : "speed-profile") + " -f " + pkg);
        boolean ok = r.out.contains("Success");
        ArgentumDb.get(c).addEvent("Compilación", pkg + ": " + r.text());
        return ok ? "Juego compilado. Los primeros minutos irán más fluidos." : "Android no pudo compilarlo:\n" + r.text();
    }

    public static String deviceInfo(Context c) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
        android.view.Display screen = c.getSystemService(android.hardware.display.DisplayManager.class).getDisplay(android.view.Display.DEFAULT_DISPLAY);
        float hz = screen != null && screen.getMode() != null ? screen.getMode().getRefreshRate() : 60f;
        return "Modelo: " + Build.MODEL + " (" + Build.DEVICE + " · " + Build.HARDWARE + ")\n"
                + "Android: " + Build.VERSION.RELEASE + " · API " + Build.VERSION.SDK_INT + "\n"
                + "Pantalla: " + dm.widthPixels + "×" + dm.heightPixels + " · " + Math.round(hz) + " de " + Arsenal.maxHz(c) + " Hz · " + dm.densityDpi + " DPI\n"
                + "RAM: " + Math.round(mi.totalMem / 1073741824f * 10) / 10f + " GB · libre " + Math.round(mi.availMem / 1073741824f * 10) / 10f + " GB\n"
                + "Acceso: " + PrivilegeEngine.backendLabel(c);
    }

    public static boolean usageAccess(Context c) {
        try {
            android.app.AppOpsManager ops = (android.app.AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            return ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.getPackageName())
                    == android.app.AppOpsManager.MODE_ALLOWED;
        } catch (Throwable t) { return false; }
    }

    public static boolean hasPermission(Context c, String perm) {
        return c.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }
}
