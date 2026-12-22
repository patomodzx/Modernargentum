package com.argentum.app.core;

import android.content.Context;
import android.content.SharedPreferences;

import com.argentum.app.db.ArgentumDb;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Plantillas de Apps (inspirado en ZKMNEXT GameSpace):
 * - Whitelist: apps protegidas que NUNCA se cierran (ej. VPN, Discord, Shizuku, Spotify)
 * - Blacklist: apps pesadas que se detienen automaticamente al abrir un juego
 */
public final class AppTemplates {
    private static final String PREF = "argentum_templates";

    private AppTemplates() {}

    private static SharedPreferences p(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    public static Set<String> whitelist(Context c) {
        Set<String> def = new HashSet<>(Arrays.asList("moe.shizuku.privileged.api", "com.discord"));
        return new HashSet<>(p(c).getStringSet("white", def));
    }

    public static Set<String> blacklist(Context c) {
        return new HashSet<>(p(c).getStringSet("black", new HashSet<>()));
    }

    public static void toggleWhitelist(Context c, String pkg) {
        Set<String> w = whitelist(c);
        if (w.contains(pkg)) w.remove(pkg);
        else { w.add(pkg); Set<String> b = blacklist(c); b.remove(pkg); p(c).edit().putStringSet("black", b).apply(); }
        p(c).edit().putStringSet("white", w).apply();
    }

    public static void toggleBlacklist(Context c, String pkg) {
        Set<String> b = blacklist(c);
        if (b.contains(pkg)) b.remove(pkg);
        else { b.add(pkg); Set<String> w = whitelist(c); w.remove(pkg); p(c).edit().putStringSet("white", w).apply(); }
        p(c).edit().putStringSet("black", b).apply();
    }

    /** Detiene las apps de la lista negra (respetando siempre la whitelist y el propio juego). */
    public static String applyBeforeGame(Context c, String gamePkg) {
        if (!PrivilegeEngine.isPrivileged()) return "Plantillas: requiere Shizuku/ADB/Root.";
        Set<String> white = whitelist(c);
        Set<String> black = blacklist(c);
        int stopped = 0;
        for (String pkg : black) {
            if (pkg.equals(gamePkg) || pkg.equals(c.getPackageName()) || white.contains(pkg)) continue;
            ShizukuBridge.exec("am force-stop " + pkg);
            stopped++;
        }
        if (stopped > 0) ArgentumDb.get(c).addEvent("Plantilla aplicada", stopped + " apps en segundo plano detenidas");
        return stopped + " apps detenidas (protegidas: " + white.size() + ")";
    }
}
