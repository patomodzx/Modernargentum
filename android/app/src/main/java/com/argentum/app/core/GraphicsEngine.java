package com.argentum.app.core;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * "Gráficos patata" y calidad de imagen por juego:
 *  - ANGLE (ajustes globales angle_gl_driver_selection_* y angle_egl_features): baja el nivel de
 *    detalle de las texturas (forceTextureLodOffsetN) y/o usa filtrado sin suavizado.
 *  - Game Mode de Android 12+: resolución interna (--downscale), FPS y modo rendimiento.
 * Las listas ANGLE se editan quitando/añadiendo solo este juego: lo de otras apps se respeta.
 */
public final class GraphicsEngine {
    public static final String FF = "com.dts.freefireth";
    public static final String FF_MAX = "com.dts.freefiremax";
    public static final String PKGS = "angle_gl_driver_selection_pkgs";
    public static final String VALUES = "angle_gl_driver_selection_values";
    public static final String FEATURES = "angle_egl_features";
    public static final String[] LEVELS = {"Original", "Ligeras", "Patata", "Patata extrema"};
    public static final int[] DOWNSCALE_PCT = {100, 90, 80, 75, 70, 60, 50, 40, 30};
    private static final Pattern PKG = Pattern.compile("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+");

    public static final class Options {
        public int level = 2;          // 0..3
        public boolean sharp = false;  // píxeles nítidos (sin suavizado)
        public int scalePct = 80;      // resolución interna del juego
        public int fps = 0;            // 0 = sin cambios
        public boolean performance = true;
    }

    /** Las tres listas alineadas de ANGLE. */
    public static final class Lists {
        public final String pkgs, values, features;
        Lists(String p, String v, String f) { pkgs = p; values = v; features = f; }
    }

    private GraphicsEngine() {}

    public static boolean validPackage(String pkg) { return pkg != null && PKG.matcher(pkg).matches(); }

    public static List<String> featuresFor(int level, boolean sharp) {
        Set<String> f = new LinkedHashSet<>();
        if (level == 1) f.add("forceTextureLodOffset1");
        if (level == 2) { f.add("forceTextureLodOffset2"); f.add("forceNearestMipFiltering"); }
        if (level >= 3) { f.add("forceTextureLodOffset4"); f.add("forceNearestMipFiltering"); f.add("forceNearestFiltering"); }
        if (sharp) { f.add("forceNearestFiltering"); f.add("forceNearestMipFiltering"); }
        return new ArrayList<>(f);
    }

    private static List<String> split(String s) {
        return s == null || s.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(s.split(",", -1)));
    }

    /** Quita pkg de las listas y, si driver != null, lo vuelve a añadir al final. */
    public static Lists upsert(String pkgs, String values, String features, String pkg, String driver, String pkgFeatures) {
        List<String> p = split(pkgs), v = split(values), f = split(features);
        while (v.size() < p.size()) v.add("default");
        while (f.size() < p.size()) f.add("");
        List<String> np = new ArrayList<>(), nv = new ArrayList<>(), nf = new ArrayList<>();
        for (int i = 0; i < p.size(); i++) {
            if (p.get(i).isEmpty() || p.get(i).equals(pkg)) continue;
            np.add(p.get(i));
            nv.add(v.get(i));
            nf.add(f.get(i));
        }
        if (driver != null) {
            np.add(pkg);
            nv.add(driver);
            nf.add(pkgFeatures == null ? "" : pkgFeatures);
        }
        boolean anyFeature = false;
        for (String s : nf) if (!s.isEmpty()) { anyFeature = true; break; }
        return new Lists(String.join(",", np), String.join(",", nv), anyFeature ? String.join(",", nf) : "");
    }

    /** Entrada actual {driver, features} de un paquete, o null. */
    public static String[] entryOf(String pkgs, String values, String features, String pkg) {
        List<String> p = split(pkgs), v = split(values), f = split(features);
        int i = p.indexOf(pkg);
        if (i < 0) return null;
        return new String[]{i < v.size() ? v.get(i) : "default", i < f.size() ? f.get(i) : ""};
    }

    private static Lists readLists() {
        String p = Journal.getSetting("global", PKGS), v = Journal.getSetting("global", VALUES), f = Journal.getSetting("global", FEATURES);
        return new Lists(p == null ? "" : p, v == null ? "" : v, f == null ? "" : f);
    }

    private static boolean writeLists(Lists l) {
        boolean ok = PrivilegeEngine.run(Journal.putCommand("global", PKGS, l.pkgs.isEmpty() ? null : l.pkgs)).ok();
        ok &= PrivilegeEngine.run(Journal.putCommand("global", VALUES, l.values.isEmpty() ? null : l.values)).ok();
        ok &= PrivilegeEngine.run(Journal.putCommand("global", FEATURES, l.features.isEmpty() ? null : l.features)).ok();
        return ok;
    }

    /** data = "pkg" o "pkg\tdriver\tfeatures" (lo que había antes para ese juego). */
    public static boolean restoreAngle(String data) {
        String[] parts = data.split("\t", -1);
        Lists l = readLists();
        String driver = parts.length > 1 ? parts[1] : null;
        String feats = parts.length > 2 ? parts[2] : "";
        return writeLists(upsert(l.pkgs, l.values, l.features, parts[0], driver, feats));
    }

    private static final String UPDATED = "updatable_driver_production_opt_in_apps";

    /** Driver que usará el juego la próxima vez que se abra: default, angle o upToDate. */
    public static String setDriver(Context c, String pkg, String driver) {
        if (!validPackage(pkg)) return "Paquete no válido";
        if (!ShizukuBridge.isReady()) return Arsenal.describe(Arsenal.Status.NO_ACCESS);
        Lists l = readLists();
        String[] prev = entryOf(l.pkgs, l.values, l.features, pkg);
        String up = Journal.getSetting("global", UPDATED);
        List<String> opt = split(up);
        if ("angle".equals(driver)) {
            if (!angleAvailable(c)) return "Tu teléfono no trae ANGLE";
            Journal.record(c, "angle:" + pkg, "Driver de " + shortName(pkg), "angle", prev == null ? pkg : pkg + "\t" + prev[0] + "\t" + prev[1], new ArrayList<>());
            writeLists(upsert(l.pkgs, l.values, l.features, pkg, "angle", prev == null ? "" : prev[1]));
        } else if (prev != null) {
            restoreAngle(pkg);
            Journal.forget(c, "angle:" + pkg);
        }
        if ("upToDate".equals(driver)) {
            if (PrivilegeEngine.run("getprop ro.gfx.driver.0").out.trim().isEmpty()) return "Tu teléfono no recibe drivers de GPU actualizables";
            if (!opt.contains(pkg)) opt.add(pkg);
            Journal.setting(c, "global", UPDATED, String.join(",", opt), "Driver actualizado");
        } else if (opt.remove(pkg)) {
            PrivilegeEngine.run(Journal.putCommand("global", UPDATED, opt.isEmpty() ? null : String.join(",", opt)));
        }
        PrivilegeEngine.run("am force-stop " + pkg);
        return "Listo. Se nota al volver a abrir el juego.";
    }

    public static boolean angleAvailable(Context c) {
        try {
            return c.getPackageManager().queryIntentActivities(
                    new Intent("android.app.action.ANGLE_FOR_ANDROID"), PackageManager.MATCH_SYSTEM_ONLY).size() == 1;
        } catch (Throwable t) { return false; }
    }

    public static boolean installed(Context c, String pkg) {
        return c.getPackageManager().getLaunchIntentForPackage(pkg) != null;
    }

    public static String ratio(int pct) {
        if (pct >= 100) return "disable";
        int p = Math.max(30, Math.min(90, Math.round(pct / 5f) * 5));
        String s = String.format(Locale.US, "%.2f", p / 100f);
        return s.endsWith("0") ? s.substring(0, s.length() - 1) : s;
    }

    /** Comandos de Game Mode según la versión de Android (sintaxis real de AOSP). */
    public static List<String> gameCommands(int sdk, String pkg, int scalePct, int fps, boolean performance) {
        List<String> cmds = new ArrayList<>();
        if (sdk < 31) return cmds; // Android 11 no tiene Game Mode
        boolean custom = scalePct < 100 || fps > 0;
        if (custom && sdk >= 33) {
            StringBuilder set = new StringBuilder("cmd game set");
            if (scalePct < 100) set.append(" --downscale ").append(ratio(scalePct));
            if (fps > 0) set.append(" --fps ").append(fps);
            cmds.add(set.append(' ').append(pkg).toString());
            if (sdk >= 34) cmds.add("cmd game mode custom " + pkg);
            else if (performance) cmds.add("cmd game mode performance " + pkg);
        } else {
            if (scalePct < 100) cmds.add("cmd game downscale " + ratio(scalePct) + " " + pkg);
            if (performance) cmds.add("cmd game mode performance " + pkg);
        }
        return cmds;
    }

    public static List<String> gameResetCommands(int sdk, String pkg) {
        List<String> cmds = new ArrayList<>();
        if (sdk < 31) return cmds;
        cmds.add(sdk >= 33 ? "cmd game reset " + pkg : "cmd game downscale disable " + pkg);
        cmds.add("cmd game mode standard " + pkg);
        return cmds;
    }

    /** Aplica los gráficos a un juego. Cierra el juego antes (ANGLE solo se lee al arrancar). */
    public static String apply(Context c, String pkg, Options o) {
        if (!validPackage(pkg)) return "⚠ Paquete no válido.";
        if (!ShizukuBridge.isReady()) return "⚠ Se necesita Shizuku o root para cambiar los gráficos.";
        StringBuilder log = new StringBuilder();
        PrivilegeEngine.run("am force-stop " + pkg);
        log.append("✓ Juego cerrado para recargar gráficos\n");

        List<String> feats = featuresFor(o.level, o.sharp);
        if (!feats.isEmpty()) {
            if (!angleAvailable(c)) {
                log.append("⚠ Este teléfono no trae ANGLE: la calidad de texturas no cambiará.\n");
            } else {
                Lists before = readLists();
                String[] prev = entryOf(before.pkgs, before.values, before.features, pkg);
                String data = prev == null ? pkg : pkg + "\t" + prev[0] + "\t" + prev[1];
                Journal.record(c, "angle:" + pkg, "Gráficos ANGLE de " + shortName(pkg), "angle", data, new ArrayList<>());
                writeLists(upsert(before.pkgs, before.values, before.features, pkg, "angle", String.join(":", feats)));
                Lists after = readLists();
                String[] now = entryOf(after.pkgs, after.values, after.features, pkg);
                log.append(now != null && "angle".equals(now[0])
                        ? "✓ Texturas: " + LEVELS[o.level] + (o.sharp ? " + píxeles nítidos" : "") + " (verificado)\n"
                        : "⚠ El sistema no guardó el ajuste ANGLE\n");
            }
        } else {
            Lists l = readLists();
            if (entryOf(l.pkgs, l.values, l.features, pkg) != null) {
                restoreAngle(pkg);
                Journal.forget(c, "angle:" + pkg);
                log.append("✓ Texturas originales\n");
            }
        }

        List<String> cmds = gameCommands(Build.VERSION.SDK_INT, pkg, o.scalePct, o.fps, o.performance);
        if (cmds.isEmpty() && Build.VERSION.SDK_INT < 31) log.append("⚠ Resolución/modo del juego requiere Android 12+\n");
        if (!cmds.isEmpty()) {
            Journal.record(c, "game:" + pkg, "Modo de juego de " + shortName(pkg), "shell", "", gameResetCommands(Build.VERSION.SDK_INT, pkg));
        }
        for (String cmd : cmds) {
            PrivilegeEngine.Result r = PrivilegeEngine.run(cmd);
            String txt = r.text();
            boolean bad = !r.ok() || txt.contains("Invalid") || txt.contains("Failed") || txt.contains("Exception");
            log.append(bad ? "⚠ " : "✓ ").append(describe(cmd)).append(bad ? ": " + firstLine(txt) : "").append('\n');
        }
        save(c, pkg, o);
        ArgentumSystemLog.add(c, "Gráficos " + shortName(pkg), log.toString().trim());
        return log.toString().trim();
    }

    public static String disable(Context c, String pkg) {
        if (!ShizukuBridge.isReady()) return "⚠ Se necesita Shizuku o root.";
        PrivilegeEngine.run("am force-stop " + pkg);
        StringBuilder log = new StringBuilder();
        boolean any = false;
        for (Journal.Entry e : Journal.entries(c)) {
            if (e.id.equals("angle:" + pkg) || e.id.equals("game:" + pkg)) {
                log.append(Journal.revert(c, e.id)).append('\n');
                any = true;
            }
        }
        if (!any) {
            Lists l = readLists();
            if (entryOf(l.pkgs, l.values, l.features, pkg) != null) restoreAngle(pkg);
            for (String cmd : gameResetCommands(Build.VERSION.SDK_INT, pkg)) PrivilegeEngine.run(cmd);
            log.append("✓ Ajustes de ").append(shortName(pkg)).append(" en estándar");
        }
        return log.toString().trim();
    }

    public static boolean active(Context c, String pkg) {
        for (Journal.Entry e : Journal.entries(c)) if (e.id.equals("angle:" + pkg) || e.id.equals("game:" + pkg)) return true;
        return false;
    }

    public static String describe(String cmd) {
        if (cmd.contains("--downscale") || cmd.contains(" downscale ")) return "Resolución interna del juego";
        if (cmd.contains("mode custom")) return "Perfil personalizado activado";
        if (cmd.contains("mode performance")) return "Modo rendimiento";
        if (cmd.contains("--fps")) return "Límite de FPS";
        return cmd;
    }

    private static String firstLine(String s) { int i = s.indexOf('\n'); return i < 0 ? s : s.substring(0, i); }

    public static String shortName(String pkg) {
        if (FF.equals(pkg)) return "Free Fire";
        if (FF_MAX.equals(pkg)) return "Free Fire MAX";
        return pkg;
    }

    public static Options load(Context c, String pkg) {
        SharedPreferences p = c.getSharedPreferences("argentum_gfx", Context.MODE_PRIVATE);
        Options o = new Options();
        o.level = p.getInt(pkg + ".level", 2);
        o.sharp = p.getBoolean(pkg + ".sharp", false);
        o.scalePct = p.getInt(pkg + ".scale", 80);
        o.fps = p.getInt(pkg + ".fps", 0);
        o.performance = p.getBoolean(pkg + ".perf", true);
        return o;
    }

    public static void save(Context c, String pkg, Options o) {
        c.getSharedPreferences("argentum_gfx", Context.MODE_PRIVATE).edit()
                .putInt(pkg + ".level", o.level).putBoolean(pkg + ".sharp", o.sharp)
                .putInt(pkg + ".scale", o.scalePct).putInt(pkg + ".fps", o.fps)
                .putBoolean(pkg + ".perf", o.performance).apply();
    }
}
