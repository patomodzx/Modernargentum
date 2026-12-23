package com.argentum.app.core;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.util.Log;

import rikka.shizuku.Shizuku;

/** Puente con Shizuku/Sui + delegacion al motor unificado PrivilegeEngine (Shizuku, Root o ADB propio). */
public final class ShizukuBridge {
    public static final int REQ_PERMISSION = 1001;
    private static final String TAG = "ArgentumShizuku";
    private static boolean binderAlive = false;
    private static Runnable onChange = null;

    private ShizukuBridge() {}

    private static boolean listening = false;

    public static void init(Runnable callback) {
        onChange = callback;
        PrivilegeEngine.setOnRootResolved(ShizukuBridge::fireOnMain);
        if (listening) { binderAlive = ping(); return; }
        try {
            Shizuku.addBinderReceivedListenerSticky(() -> { binderAlive = true; PrivilegeEngine.invalidate(); fire(); });
            Shizuku.addBinderDeadListener(() -> { binderAlive = false; PrivilegeEngine.invalidate(); fire(); });
            Shizuku.addRequestPermissionResultListener((code, result) -> { PrivilegeEngine.invalidate(); fire(); });
            binderAlive = Shizuku.pingBinder();
            listening = true;
        } catch (Throwable t) {
            Log.w(TAG, "Shizuku no disponible", t);
        }
    }

    private static boolean ping() {
        try { return Shizuku.pingBinder(); } catch (Throwable t) { return false; }
    }

    private static void fireOnMain() { new android.os.Handler(android.os.Looper.getMainLooper()).post(ShizukuBridge::fire); }

    private static void fire() { if (onChange != null) onChange.run(); }

    public static boolean isShizukuOnlyReady() {
        try { return Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED; }
        catch (Throwable t) { return false; }
    }

    /** Verdadero si Shizuku, Root o ADB propio estan listos para ejecutar comandos privilegiados. */
    public static boolean isReady() {
        return PrivilegeEngine.activeBackend() != PrivilegeEngine.Backend.NONE;
    }

    public static boolean isDenied() {
        try { return Shizuku.shouldShowRequestPermissionRationale(); } catch (Throwable t) { return false; }
    }

    public static String status() {
        PrivilegeEngine.Backend b = PrivilegeEngine.activeBackend();
        if (b == PrivilegeEngine.Backend.ROOT) return "LISTO_ROOT";
        if (b == PrivilegeEngine.Backend.ADB_LOCAL) return "LISTO_ADB";
        if (b == PrivilegeEngine.Backend.SHIZUKU) return "LISTO";
        try {
            if (!Shizuku.pingBinder()) return binderAlive ? "CONECTANDO" : "SHIZUKU_APAGADO";
            if (Shizuku.isPreV11()) return "VERSION_ANTIGUA";
            return isDenied() ? "PERMISO_DENEGADO" : "FALTA_PERMISO";
        } catch (Throwable t) { return "SHIZUKU_APAGADO"; }
    }

    public static String uid() {
        try {
            switch (PrivilegeEngine.activeBackend()) {
                case SHIZUKU: return String.valueOf(Shizuku.getUid());
                case ROOT: return "0";
                case ADB_LOCAL: return "2000";
                default: return "-";
            }
        } catch (Throwable t) { return "-"; }
    }

    public static String version() {
        try { return Shizuku.pingBinder() ? String.valueOf(Shizuku.getVersion()) : "-"; } catch (Throwable t) { return "-"; }
    }

    public static void request(Activity a) {
        try {
            if (!Shizuku.pingBinder()) {
                android.widget.Toast.makeText(a, "Shizuku apagado: puedes usar el puente ADB propio de ARGENTUM o Root.", android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            if (Shizuku.isPreV11()) {
                android.widget.Toast.makeText(a, "Actualiza Shizuku a v11+", android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            Shizuku.requestPermission(REQ_PERMISSION);
        } catch (Throwable t) {
            android.widget.Toast.makeText(a, "Error: " + t.getMessage(), android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /** Ejecuta usando el mejor motor privilegiado (Shizuku -> Root -> ADB propio). */
    public static String exec(String command) {
        return PrivilegeEngine.exec(command);
    }
}
