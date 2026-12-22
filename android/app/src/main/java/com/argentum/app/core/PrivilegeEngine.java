package com.argentum.app.core;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

import rikka.shizuku.Shizuku;

/**
 * Motor unificado de privilegios de ARGENTUM (alternativa completa a Shizuku + AX Manager):
 * 1. Shizuku / Sui (UID 2000 o 0)
 * 2. Root directo via su (UID 0)
 * 3. Puente ADB inalámbrico propio con descubrimiento mDNS NsdManager (UID 2000)
 */
public final class PrivilegeEngine {
    public enum Backend { NONE, SHIZUKU, ROOT, ADB_LOCAL }

    private static final String TAG = "ArgentumPrivilege";
    private static volatile Backend cachedBackend = null;
    private static volatile String discoveredPairPort = "";
    private static volatile String discoveredConnectPort = "";
    private static NsdManager nsdManager;
    private static NsdManager.DiscoveryListener pairListener;
    private static NsdManager.DiscoveryListener connectListener;

    private PrivilegeEngine() {}

    public static Backend activeBackend() {
        if (ShizukuBridge.isReady()) return Backend.SHIZUKU;
        if (hasRoot()) return Backend.ROOT;
        if (hasLocalAdbShell()) return Backend.ADB_LOCAL;
        return Backend.NONE;
    }

    public static String backendLabel(Context c) {
        switch (activeBackend()) {
            case SHIZUKU: return "Shizuku / Sui (UID " + ShizukuBridge.uid() + ")";
            case ROOT: return "Root directo su (UID 0)";
            case ADB_LOCAL: return "ARGENTUM ADB Shell (UID 2000)";
            default: return Lang.t(c, "Sin privilegios (modo lectura)");
        }
    }

    public static boolean isPrivileged() {
        return activeBackend() != Backend.NONE;
    }

    public static boolean hasRoot() {
        if (cachedBackend == Backend.ROOT) return true;
        String res = runRaw(new String[]{"su", "-c", "id"});
        boolean ok = res.contains("uid=0");
        if (ok) cachedBackend = Backend.ROOT;
        return ok;
    }

    public static boolean hasLocalAdbShell() {
        String devs = runRaw(new String[]{"sh", "-c", "adb devices 2>/dev/null"});
        return devs.contains("\tdevice") || devs.contains("127.0.0.1:");
    }

    public static void refresh() {
        cachedBackend = null;
        activeBackend();
    }

    /** Inicia descubrimiento mDNS nativo de Android (_adb-tls-pairing._tcp y _adb-tls-connect._tcp). */
    public static void startMdnsDiscovery(Context ctx) {
        try {
            if (nsdManager == null) nsdManager = (NsdManager) ctx.getApplicationContext().getSystemService(Context.NSD_SERVICE);
            if (nsdManager == null) return;
            stopMdnsDiscovery();
            pairListener = makeListener(true);
            connectListener = makeListener(false);
            nsdManager.discoverServices("_adb-tls-pairing._tcp.", NsdManager.PROTOCOL_DNS_SD, pairListener);
            nsdManager.discoverServices("_adb-tls-connect._tcp.", NsdManager.PROTOCOL_DNS_SD, connectListener);
        } catch (Throwable t) {
            Log.w(TAG, "mDNS no disponible", t);
        }
    }

    public static void stopMdnsDiscovery() {
        if (nsdManager == null) return;
        try { if (pairListener != null) nsdManager.stopServiceDiscovery(pairListener); } catch (Throwable ignored) {}
        try { if (connectListener != null) nsdManager.stopServiceDiscovery(connectListener); } catch (Throwable ignored) {}
        pairListener = null;
        connectListener = null;
    }

    private static NsdManager.DiscoveryListener makeListener(final boolean isPairing) {
        return new NsdManager.DiscoveryListener() {
            @Override public void onDiscoveryStarted(String regType) {}
            @Override public void onServiceFound(NsdServiceInfo service) {
                try {
                    nsdManager.resolveService(service, new NsdManager.ResolveListener() {
                        @Override public void onResolveFailed(NsdServiceInfo s, int err) {}
                        @Override public void onServiceResolved(NsdServiceInfo s) {
                            int port = s.getPort();
                            if (port > 0) {
                                if (isPairing) discoveredPairPort = String.valueOf(port);
                                else discoveredConnectPort = String.valueOf(port);
                            }
                        }
                    });
                } catch (Throwable ignored) {}
            }
            @Override public void onServiceLost(NsdServiceInfo service) {}
            @Override public void onDiscoveryStopped(String serviceType) {}
            @Override public void onStartDiscoveryFailed(String serviceType, int errorCode) {}
            @Override public void onStopDiscoveryFailed(String serviceType, int errorCode) {}
        };
    }

    public static String getDiscoveredPairPort() { return discoveredPairPort; }
    public static String getDiscoveredConnectPort() { return discoveredConnectPort; }

    /** Ejecuta comandos con el mejor backend privilegiado disponible. */
    public static String exec(String command) {
        Backend b = activeBackend();
        if (b == Backend.SHIZUKU) {
            Process p = null;
            try {
                Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
                m.setAccessible(true);
                p = (Process) m.invoke(null, new String[]{"sh", "-c", command}, null, null);
                return drain(p);
            } catch (Throwable t) {
                return "ERROR Shizuku: " + t.getMessage();
            } finally {
                if (p != null) p.destroy();
            }
        }
        if (b == Backend.ROOT) {
            return runRaw(new String[]{"su", "-c", command});
        }
        if (b == Backend.ADB_LOCAL) {
            String escaped = command.replace("\"", "\\\"");
            return runRaw(new String[]{"sh", "-c", "adb shell \"" + escaped + "\""});
        }
        return runRaw(new String[]{"sh", "-c", command});
    }

    private static String runRaw(String[] cmd) {
        Process p = null;
        try {
            p = Runtime.getRuntime().exec(cmd);
            return drain(p);
        } catch (Throwable t) {
            return "ERROR: " + t.getMessage();
        } finally {
            if (p != null) p.destroy();
        }
    }

    private static String drain(Process p) throws Exception {
        if (p == null) return "ERROR: proceso nulo";
        final StringBuilder err = new StringBuilder();
        final InputStream es = p.getErrorStream();
        Thread te = new Thread(() -> read(es, err));
        te.start();
        StringBuilder out = new StringBuilder();
        read(p.getInputStream(), out);
        try { p.waitFor(6, TimeUnit.SECONDS); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        te.join(1000);
        String res = out.toString().trim();
        if (err.length() > 0) res += (res.isEmpty() ? "" : "\n") + "stderr: " + err.toString().trim();
        return res.isEmpty() ? "OK (sin salida)" : res;
    }

    private static void read(InputStream is, StringBuilder sb) {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new InputStreamReader(is));
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        } catch (Throwable ignored) {
        } finally {
            if (br != null) try { br.close(); } catch (Throwable ignored) {}
        }
    }
}