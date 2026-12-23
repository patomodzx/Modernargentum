package com.argentum.app.core;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import rikka.shizuku.Shizuku;

/**
 * Motor unificado de privilegios: Shizuku/Sui → Root (su) → ADB local.
 *
 * v20: el backend se cachea. Shizuku se consulta por binder (barato); "su" y "adb" solo se
 * prueban si el binario existe, y el resultado se recuerda para no lanzar procesos ni avisos
 * de root en cada consulta. Se corrige además que con root se intentara usar Shizuku.
 */
public final class PrivilegeEngine {
    public enum Backend { NONE, SHIZUKU, ROOT, ADB_LOCAL }

    /** Resultado completo de un comando (para verificar de verdad). */
    public static final class Result {
        public final int code;
        public final String out, err;
        public Result(int code, String out, String err) { this.code = code; this.out = out; this.err = err; }
        public boolean ok() { return code == 0; }
        /** Salida legible, compatible con la API antigua de exec(). */
        public String text() {
            String res = out;
            if (!err.isEmpty()) res += (res.isEmpty() ? "" : "\n") + "stderr: " + err;
            if (res.isEmpty()) res = ok() ? "OK (sin salida)" : "ERROR: código " + code;
            return res;
        }
    }

    private static final String TAG = "ArgentumPrivilege";
    private static final long CACHE_NS = TimeUnit.SECONDS.toNanos(60);
    private static final long ROOT_RETRY_NS = TimeUnit.MINUTES.toNanos(10);
    private static final long COMMAND_TIMEOUT_MS = 20_000;

    private static volatile Backend cached;
    private static volatile long cachedAt;
    private static volatile Boolean rootResult;
    private static volatile long rootAt;
    private static volatile boolean rootProbing;
    private static volatile Runnable onRootResolved;

    private static volatile String discoveredPairPort = "";
    private static volatile String discoveredConnectPort = "";
    private static NsdManager nsdManager;
    private static NsdManager.DiscoveryListener pairListener;
    private static NsdManager.DiscoveryListener connectListener;

    private PrivilegeEngine() {}

    /** Solo para pruebas: fuerza un backend sin sondear el sistema. */
    static volatile Backend forced;
    /** Solo para pruebas: sustituye al shell del teléfono. */
    static volatile java.util.function.Function<String, Result> fakeShell;

    public static Backend activeBackend() {
        if (forced != null) return forced;
        if (ShizukuBridge.isShizukuOnlyReady()) return Backend.SHIZUKU;
        Backend c = cached;
        if (c != null && System.nanoTime() - cachedAt < CACHE_NS) return c;
        Backend b = hasRoot() ? Backend.ROOT : hasLocalAdbShell() ? Backend.ADB_LOCAL : Backend.NONE;
        cached = b;
        cachedAt = System.nanoTime();
        return b;
    }

    /** Olvida el backend cacheado (cambios del binder, emparejamiento, etc.). No repite "su". */
    public static void invalidate() { cached = null; }

    public static void refresh() { invalidate(); }

    public static void setOnRootResolved(Runnable r) { onRootResolved = r; }

    public static String backendLabel(Context c) {
        switch (activeBackend()) {
            case SHIZUKU: return "Shizuku / Sui (UID " + ShizukuBridge.uid() + ")";
            case ROOT: return "Root directo su (UID 0)";
            case ADB_LOCAL: return "ARGENTUM ADB Shell (UID 2000)";
            default: return Lang.t(c, "Sin privilegios (modo lectura)");
        }
    }

    public static boolean isPrivileged() { return activeBackend() != Backend.NONE; }

    private static boolean onPath(String bin) {
        String path = System.getenv("PATH");
        if (path == null) path = "/system/bin:/system/xbin";
        for (String dir : (path + ":/sbin:/su/bin:/debug_ramdisk").split(":")) {
            if (!dir.isEmpty() && new File(dir, bin).exists()) return true;
        }
        return false;
    }

    public static boolean hasRoot() {
        Boolean r = rootResult;
        if (r != null && (r || System.nanoTime() - rootAt < ROOT_RETRY_NS)) return r;
        if (!onPath("su")) {
            rootResult = false;
            rootAt = System.nanoTime();
            return false;
        }
        if (isMainThread()) {
            // "su" puede mostrar un diálogo y tardar: nunca bloquear la interfaz.
            if (!rootProbing) {
                rootProbing = true;
                new Thread(() -> {
                    probeRoot();
                    invalidate();
                    Runnable cb = onRootResolved;
                    if (cb != null) cb.run();
                }, "argentum-su").start();
            }
            return r != null && r;
        }
        return probeRoot();
    }

    private static boolean isMainThread() {
        try { return Looper.myLooper() != null && Looper.myLooper() == Looper.getMainLooper(); }
        catch (Throwable t) { return false; }
    }

    private static synchronized boolean probeRoot() {
        boolean ok = runLocal(new String[]{"su", "-c", "id"}).out.contains("uid=0");
        rootResult = ok;
        rootAt = System.nanoTime();
        rootProbing = false;
        return ok;
    }

    public static boolean hasLocalAdbShell() {
        if (!onPath("adb")) return false;
        String devs = runLocal(new String[]{"sh", "-c", "adb devices 2>/dev/null"}).out;
        return devs.contains("\tdevice");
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

    /** Ejecuta con el mejor backend disponible y devuelve texto (API histórica). */
    public static String exec(String command) { return run(command).text(); }

    /** Ejecuta con el mejor backend disponible. Sin privilegios usa el shell normal de la app. */
    public static Result run(String command) {
        if (fakeShell != null) return fakeShell.apply(command);
        Backend b = activeBackend();
        try {
            if (b == Backend.NONE) return runLocal(new String[]{"sh", "-c", command});
            return collect(spawn(b, command));
        } catch (Throwable t) {
            return new Result(-1, "", "ERROR: " + t.getMessage());
        }
    }

    /** Proceso de larga duración con stdin/stdout (motor táctil). */
    public static Process spawn(String command) throws Exception {
        Backend b = activeBackend();
        if (b == Backend.NONE) throw new IOException("Sin Shizuku, root ni ADB");
        return spawn(b, command);
    }

    private static Process spawn(Backend b, String command) throws Exception {
        switch (b) {
            case SHIZUKU: {
                Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
                m.setAccessible(true);
                return (Process) m.invoke(null, new String[]{"sh", "-c", command}, null, null);
            }
            case ROOT:
                return new ProcessBuilder("su", "-c", command).start();
            case ADB_LOCAL:
                return new ProcessBuilder("adb", "shell", command).start();
            default:
                throw new IOException("Sin privilegios");
        }
    }

    private static Result runLocal(String[] cmd) {
        try {
            return collect(Runtime.getRuntime().exec(cmd));
        } catch (Throwable t) {
            return new Result(-1, "", "ERROR: " + t.getMessage());
        }
    }

    private static Result collect(final Process p) throws Exception {
        final StringBuilder err = new StringBuilder();
        final StringBuilder out = new StringBuilder();
        try { p.getOutputStream().close(); } catch (Throwable ignored) {} // nada que espere entrada
        Thread te = new Thread(() -> read(p.getErrorStream(), err));
        te.start();
        // Vigilante: un comando colgado no puede dejar bloqueada la app.
        Thread killer = new Thread(() -> {
            try { Thread.sleep(COMMAND_TIMEOUT_MS); p.destroy(); } catch (InterruptedException ignored) {}
        });
        killer.setDaemon(true);
        killer.start();
        try {
            read(p.getInputStream(), out);
            int code = p.waitFor();
            te.join(1000);
            return new Result(code, out.toString().trim(), err.toString().trim());
        } finally {
            killer.interrupt();
            p.destroy();
        }
    }

    private static void read(InputStream is, StringBuilder sb) {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        } catch (Throwable ignored) {
        }
    }
}
