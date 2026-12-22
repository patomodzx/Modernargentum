package com.argentum.app.core;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

import rikka.shizuku.Shizuku;

/** Puente real con Shizuku/Sui: binder, permiso y ejecucion de comandos con identidad shell/root. */
public final class ShizukuBridge {
    public static final int REQ_PERMISSION = 1001;
    private static final String TAG = "ArgentumShizuku";
    private static boolean binderAlive = false;
    private static Runnable onChange = null;

    private ShizukuBridge() {}

    public static void init(Runnable callback) {
        onChange = callback;
        try {
            Shizuku.addBinderReceivedListenerSticky(() -> { binderAlive = true; fire(); });
            Shizuku.addBinderDeadListener(() -> { binderAlive = false; fire(); });
            Shizuku.addRequestPermissionResultListener((code, result) -> fire());
            binderAlive = Shizuku.pingBinder();
        } catch (Throwable t) {
            Log.w(TAG, "Shizuku no disponible", t);
        }
    }

    private static void fire() { if (onChange != null) onChange.run(); }

    public static boolean isReady() {
        try { return Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED; }
        catch (Throwable t) { return false; }
    }

    public static boolean isDenied() {
        try { return Shizuku.shouldShowRequestPermissionRationale(); } catch (Throwable t) { return false; }
    }

    public static String status() {
        try {
            if (!Shizuku.pingBinder()) return binderAlive ? "CONECTANDO" : "SHIZUKU_APAGADO";
            if (Shizuku.isPreV11()) return "VERSION_ANTIGUA";
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return "LISTO";
            return isDenied() ? "PERMISO_DENEGADO" : "FALTA_PERMISO";
        } catch (Throwable t) { return "SHIZUKU_APAGADO"; }
    }

    public static String uid() {
        try { return isReady() ? String.valueOf(Shizuku.getUid()) : "-"; } catch (Throwable t) { return "-"; }
    }

    public static String version() {
        try { return Shizuku.pingBinder() ? String.valueOf(Shizuku.getVersion()) : "-"; } catch (Throwable t) { return "-"; }
    }

    public static void request(Activity a) {
        try {
            if (!Shizuku.pingBinder()) { android.widget.Toast.makeText(a, "Inicia Shizuku en el telefono", android.widget.Toast.LENGTH_LONG).show(); return; }
            if (Shizuku.isPreV11()) { android.widget.Toast.makeText(a, "Actualiza Shizuku a v11+", android.widget.Toast.LENGTH_LONG).show(); return; }
            Shizuku.requestPermission(REQ_PERMISSION);
        } catch (Throwable t) {
            android.widget.Toast.makeText(a, "Error: " + t.getMessage(), android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /** Ejecuta un comando y devuelve stdout+stderr real. Usa el proceso privilegiado de Shizuku si esta listo. */
    public static String exec(String command) {
        Process p = null;
        final StringBuilder err = new StringBuilder();
        try {
            if (isReady()) {
                Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
                m.setAccessible(true);
                p = (Process) m.invoke(null, new String[]{"sh", "-c", command}, null, null);
            } else {
                p = Runtime.getRuntime().exec(new String[]{"sh", "-c", command});
            }
            if (p == null) return "ERROR: proceso nulo";
            final InputStream es = p.getErrorStream();
            Thread te = new Thread(() -> read(es, err));
            te.start();
            StringBuilder out = new StringBuilder();
            read(p.getInputStream(), out);
            try { p.waitFor(5, TimeUnit.SECONDS); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            te.join(1000);
            String res = out.toString().trim();
            if (err.length() > 0) res += (res.isEmpty() ? "" : "\n") + "stderr: " + err.toString().trim();
            return res.isEmpty() ? "OK (sin salida)" : res;
        } catch (Throwable t) {
            return "ERROR: " + t;
        } finally {
            if (p != null) p.destroy();
        }
    }

    private static void read(InputStream is, StringBuilder sb) {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new InputStreamReader(is));
            String line;
            while ((line = br.readLine()) != null) { sb.append(line).append('\n'); }
        } catch (Throwable ignored) {
        } finally {
            if (br != null) try { br.close(); } catch (Throwable ignored) {}
        }
    }
}
