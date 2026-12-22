package com.argentum.app.core;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import com.argentum.app.db.ArgentumDb;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Motor estilo AX Manager + Hail + aShell (Alternativa completa a Shizuku):
 * - Auto-desbloqueo de permisos avanzados de ARGENTUM
 * - Desbloqueo real de /Android/data y /Android/obb via Shell/Root
 * - Hibernacion estilo Hail (pm suspend --user 0) + congelador (pm disable-user)
 * - Compilacion ART/DEX y exportacion de logs a /sdcard/ARGENTUM/logs
 */
public final class AxManager {

    public static class Entry {
        public String name, path, size;
        public boolean isDir;
    }

    public static class AppItem {
        public String name, pkg;
        public boolean enabled;
    }

    private AxManager() {}

    public static String selfUnlockAll(Context c) {
        if (!PrivilegeEngine.isPrivileged()) {
            return "Necesitas Shizuku, Root o ADB conectado para desbloquear permisos automaticamente.";
        }
        String pkg = c.getPackageName();
        StringBuilder sb = new StringBuilder();
        String[] cmds = {
            "appops set " + pkg + " GET_USAGE_STATS allow",
            "appops set " + pkg + " SYSTEM_ALERT_WINDOW allow",
            "appops set " + pkg + " WRITE_SETTINGS allow",
            "pm grant " + pkg + " android.permission.WRITE_SECURE_SETTINGS",
            "pm grant " + pkg + " android.permission.PACKAGE_USAGE_STATS",
            "pm grant " + pkg + " android.permission.POST_NOTIFICATIONS",
            "pm grant " + pkg + " android.permission.DUMP"
        };
        for (String cmd : cmds) {
            String out = ShizukuBridge.exec(cmd);
            String[] tokens = cmd.split(" ");
            sb.append("• ").append(tokens[0]).append(" ").append(tokens[tokens.length - 1])
              .append(" → ").append(out.contains("Exception") || out.contains("SecurityException") ? "no soportado en este Android" : "OK").append('\n');
        }
        Notify.session(c, "AX Manager: permisos de ARGENTUM desbloqueados");
        ArgentumDb.get(c).addEvent("AX Self-Unlock", "Permisos especiales concedidos via " + PrivilegeEngine.backendLabel(c));
        return sb.toString().trim();
    }

    public static List<Entry> listDir(String path) {
        List<Entry> out = new ArrayList<>();
        String safe = path.replace("'", "");
        String raw = ShizukuBridge.exec("ls -la '" + safe + "' 2>&1");
        if (raw.startsWith("ERROR") || raw.contains("Permission denied") || raw.contains("No such file")) {
            Entry e = new Entry();
            e.name = raw; e.path = path; e.isDir = false; e.size = "!";
            out.add(e);
            return out;
        }
        for (String line : raw.split("\n")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("total ")) continue;
            String[] parts = line.split("\\s+", 8);
            if (parts.length < 8) continue;
            String name = parts[parts.length - 1];
            if (".".equals(name) || "..".equals(name)) continue;
            int arrow = name.indexOf(" -> ");
            if (arrow > 0) name = name.substring(0, arrow);
            Entry e = new Entry();
            e.isDir = line.startsWith("d") || line.startsWith("l");
            e.name = name;
            e.path = path.endsWith("/") ? path + name : path + "/" + name;
            e.size = e.isDir ? "DIR" : parts[4] + " B";
            out.add(e);
        }
        Collections.sort(out, (a, b) -> {
            if (a.isDir != b.isDir) return a.isDir ? -1 : 1;
            return a.name.compareToIgnoreCase(b.name);
        });
        return out;
    }

    public static String folderSummary(String path) {
        return ShizukuBridge.exec("du -sh '" + path.replace("'", "") + "' 2>&1");
    }

    public static String cleanAppCache(Context c, String pkgPath) {
        String safe = pkgPath.replace("'", "");
        String res = ShizukuBridge.exec("rm -rf '" + safe + "/cache/'* '" + safe + "/code_cache/'* 2>&1 && du -sh '" + safe + "'");
        ArgentumDb.get(c).addEvent("AX Limpieza", safe + " → " + res);
        return res;
    }

    public static String backupFolder(Context c, String pkgName) {
        String dst = "/sdcard/ARGENTUM/backups/" + pkgName;
        String src = "/sdcard/Android/data/" + pkgName + "/files";
        String res = ShizukuBridge.exec("mkdir -p '" + dst + "' && cp -r '" + src + "' '" + dst + "/' 2>&1 && du -sh '" + dst + "'");
        Notify.session(c, "Backup guardado en " + dst);
        return res;
    }

    public static String readTextPreview(String filePath) {
        return ShizukuBridge.exec("head -n 60 '" + filePath.replace("'", "") + "' 2>&1");
    }

    public static String unlockDataBridge(Context c) {
        String res = ShizukuBridge.exec("mkdir -p /sdcard/ARGENTUM/backups /sdcard/ARGENTUM/logs /sdcard/ARGENTUM/scripts && chmod 777 /sdcard/ARGENTUM && ls -d /sdcard/Android/data /sdcard/Android/obb");
        ArgentumDb.get(c).addEvent("AX Data Unlocker", "Carpeta /Android/data inspeccionada");
        return res;
    }

    public static List<AppItem> userApps(Context c) {
        PackageManager pm = c.getPackageManager();
        List<ApplicationInfo> all = pm.getInstalledApplications(0);
        List<AppItem> list = new ArrayList<>();
        String self = c.getPackageName();
        for (ApplicationInfo a : all) {
            if ((a.flags & ApplicationInfo.FLAG_SYSTEM) != 0 && a.category != ApplicationInfo.CATEGORY_GAME) continue;
            if (self.equals(a.packageName)) continue;
            AppItem item = new AppItem();
            item.pkg = a.packageName;
            CharSequence lbl = a.loadLabel(pm);
            item.name = lbl == null ? a.packageName : lbl.toString();
            item.enabled = a.enabled;
            list.add(item);
        }
        Collections.sort(list, (x, y) -> x.name.compareToIgnoreCase(y.name));
        return list;
    }

    public static String grantPerm(String pkg, String perm, boolean grant) {
        return ShizukuBridge.exec((grant ? "pm grant " : "pm revoke ") + pkg + " " + perm);
    }

    public static String setAppOp(String pkg, String op, String mode) {
        return ShizukuBridge.exec("appops set " + pkg + " " + op + " " + mode);
    }

    public static String getAppOpsSummary(String pkg) {
        return ShizukuBridge.exec("appops get " + pkg + " | head -n 30");
    }

    public static String suspendApp(Context c, String pkg, boolean suspend) {
        String res = ShizukuBridge.exec((suspend ? "pm suspend --user 0 " : "pm unsuspend --user 0 ") + pkg);
        ArgentumDb.get(c).addEvent(suspend ? "App suspendida (Hail)" : "App reanudada", pkg + " → " + res);
        return res;
    }

    public static String freezeApp(Context c, String pkg, boolean freeze) {
        String cmd = freeze ? "am force-stop " + pkg + "; pm disable-user --user 0 " + pkg : "pm enable " + pkg;
        String res = ShizukuBridge.exec(cmd);
        ArgentumDb.get(c).addEvent(freeze ? "App congelada" : "App activada", pkg + " → " + res);
        return res;
    }

    public static String deepTrimCaches(Context c) {
        String res = ShizukuBridge.exec("pm trim-caches 999999999999 && dumpsys meminfo | head -n 12");
        Notify.session(c, "AX Manager: caches del sistema optimizadas");
        return res;
    }

    public static String saveLogToFile(String content) {
        String name = "shell_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".log";
        String path = "/sdcard/ARGENTUM/logs/" + name;
        String safe = content.replace("'", "'\\''");
        ShizukuBridge.exec("mkdir -p /sdcard/ARGENTUM/logs && printf '%s\\n' '" + safe + "' > '" + path + "'");
        return "Guardado en " + path;
    }
}
