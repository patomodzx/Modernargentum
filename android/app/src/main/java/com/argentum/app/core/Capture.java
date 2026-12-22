package com.argentum.app.core;

import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Captura de pantalla real con screencap (identidad shell de Shizuku). */
public final class Capture {
    private Capture() {}

    public static String take(Context c) {
        if (!ShizukuBridge.isReady()) return Lang.t(c, "Sin Shizuku") + ": screencap requiere permisos elevados.";
        String name = "ARGENTUM_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png";
        String dir = "/sdcard/Pictures/ARGENTUM";
        String path = dir + "/" + name;
        String r = ShizukuBridge.exec("mkdir -p " + dir + "; screencap -p " + path + "; ls -l " + path);
        if (r.contains("ERROR") || r.contains("No such file")) return "Captura fallida: " + r;
        ShizukuBridge.exec("am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://" + path);
        Notify.session(c, "Captura guardada en " + path);
        return "Captura: " + path;
    }
}
