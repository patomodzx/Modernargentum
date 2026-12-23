package com.argentum.app.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Display;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Controla el proceso nativo argtouch (sensibilidad X/Y y macros) a través de Shizuku/root. */
public final class TouchEngine {
    public enum State { OFF, STARTING, TESTING, ACTIVE }

    public interface Listener { void onEngine(State state, String message); }

    public static final int TEST_SECONDS = 15;
    public static final String[] ZONES = {"Mitad derecha (cámara)", "Pantalla completa", "Tercio derecho (disparo)"};

    public static final class Sensi {
        public float x = 1.3f, y = 1.3f, ultra = 0f, steady = 0f;
        public int zone = 0;
        public boolean onlyInGame = true;
    }

    private static final String PREF = "argentum_sensi";
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static Process process;
    private static OutputStream stdin;
    private static ScheduledExecutorService heartbeat;
    private static volatile State state = State.OFF;
    private static volatile String message = "Apagado";

    private TouchEngine() {}

    public static State state() { return state; }
    public static String message() { return message; }
    public static boolean running() { return state != State.OFF; }
    public static void addListener(Listener l) { if (!LISTENERS.contains(l)) LISTENERS.add(l); }
    public static void removeListener(Listener l) { LISTENERS.remove(l); }

    private static void set(State s, String msg) {
        state = s;
        message = msg;
        new Handler(Looper.getMainLooper()).post(() -> {
            for (Listener l : LISTENERS) l.onEngine(s, msg);
        });
    }

    public static Sensi load(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        Sensi s = new Sensi();
        s.x = p.getFloat("x", 1.3f);
        s.y = p.getFloat("y", 1.3f);
        s.ultra = p.getFloat("ultra", 0f);
        s.steady = p.getFloat("steady", 0f);
        s.zone = p.getInt("zone", 0);
        s.onlyInGame = p.getBoolean("onlyInGame", true);
        return s;
    }

    public static void save(Context c, Sensi s) {
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putFloat("x", s.x).putFloat("y", s.y)
                .putFloat("ultra", s.ultra).putFloat("steady", s.steady).putInt("zone", s.zone).putBoolean("onlyInGame", s.onlyInGame).apply();
    }

    public static float[] zoneRect(int zone) {
        if (zone == 1) return new float[]{0f, 0f, 1f, 1f};
        if (zone == 2) return new float[]{0.66f, 0f, 1f, 1f};
        return new float[]{0.5f, 0f, 1f, 1f};
    }

    /** Línea CFG para el motor. Siempre con punto decimal (en español sería coma y fallaría). */
    public static String cfgLine(Sensi s, int rotation, float aspect) {
        float[] r = zoneRect(s.zone);
        return String.format(Locale.US, "CFG %.3f %.3f %.3f %.3f %.3f %.3f %.3f %d %.4f %.3f",
                s.x, s.y, s.ultra, r[0], r[1], r[2], r[3], rotation, aspect, s.steady);
    }

    /** Procesadores con motor incluido, por orden de preferencia del teléfono. */
    private static String asset(Context c) {
        for (String abi : android.os.Build.SUPPORTED_ABIS) {
            try (InputStream is = c.getAssets().open("engine/" + abi + ".txt")) { return "engine/" + abi + ".txt"; }
            catch (IOException ignored) {}
        }
        return null;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
        return o.toByteArray();
    }

    /** Copia el motor a /data/local/tmp (donde el shell puede ejecutarlo) y devuelve su ruta. */
    private static String install(Context c) throws Exception {
        String asset = asset(c);
        if (asset == null) throw new IOException("tu procesador no es compatible");
        byte[] b64;
        try (InputStream is = c.getAssets().open(asset)) { b64 = readAll(is); }
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(b64);
        String path = "/data/local/tmp/argentum-touch-" + Long.toHexString(crc.getValue());
        if (PrivilegeEngine.run("[ -x " + path + " ] && " + path + " --versión").out.contains("argtouch")) return path;
        Process p = PrivilegeEngine.spawn("rm -f /data/local/tmp/argentum-touch-*; base64 -d > " + path + ".tmp && chmod 755 " + path + ".tmp && mv " + path + ".tmp " + path);
        try (OutputStream o = p.getOutputStream()) { o.write(b64); }
        p.waitFor();
        p.destroy();
        PrivilegeEngine.Result r = PrivilegeEngine.run(path + " --versión");
        if (!r.out.contains("argtouch")) throw new IOException("el teléfono no deja ejecutar el motor (" + r.text() + ")");
        return path;
    }

    /** testSeconds > 0: se apaga solo si no se confirma con keep(). */
    public static void start(Context ctx, int testSeconds) {
        stop();
        Context c = ctx.getApplicationContext();
        set(State.STARTING, "Preparando el motor…");
        new Thread(() -> {
            if (!ShizukuBridge.isReady()) { set(State.OFF, "Conecta Shizuku, ADB o root para activarlo"); return; }
            try {
                String path = install(c);
                synchronized (TouchEngine.class) {
                    if (state != State.STARTING) return; // se canceló mientras se preparaba
                    final Process p = PrivilegeEngine.spawn("exec " + path + " --watchdog-ms 8000" + (testSeconds > 0 ? " --test-seconds " + testSeconds : ""));
                    process = p;
                    stdin = p.getOutputStream();
                    set(State.STARTING, "Levanta los dedos de la pantalla");
                    new Thread(() -> readOutput(c, p, testSeconds), "argtouch-out").start();
                    new Thread(() -> drainErrors(p.getErrorStream()), "argtouch-err").start();
                    heartbeat = Executors.newSingleThreadScheduledExecutor();
                    heartbeat.scheduleWithFixedDelay(() -> send("PING"), 1, 2, TimeUnit.SECONDS);
                }
            } catch (Throwable t) {
                set(State.OFF, "No se pudo iniciar: " + t.getMessage());
            }
        }, "argtouch-start").start();
    }

    /* ---------- grabación de combos ---------- */

    private static final List<float[]> TRACK = new java.util.ArrayList<>();
    private static volatile boolean recording = false;

    public static boolean recording() { return recording; }

    public static void startRecording() {
        synchronized (TRACK) { TRACK.clear(); }
        recording = true;
        send("REC 1");
    }

    /** Termina y devuelve los eventos {ms, tipo 0/1/2, dedo, u, v}, sin el toque con el que se paró. */
    public static List<float[]> stopRecording() {
        send("REC 0");
        recording = false;
        synchronized (TRACK) { return Macro.cleanTrack(new java.util.ArrayList<>(TRACK)); }
    }

    private static void readOutput(Context c, Process p, int testSeconds) {
        String end = null;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("READY")) {
                    configure(c);
                    set(testSeconds > 0 ? State.TESTING : State.ACTIVE,
                            testSeconds > 0 ? "Probando: confirma en " + testSeconds + " s o se apaga solo" : "Activo");
                } else if (line.startsWith("T ")) {
                    float[] ev = Macro.parseTrack(line);
                    if (ev != null && recording) synchronized (TRACK) { if (TRACK.size() < 20_000) TRACK.add(ev); }
                } else if (line.startsWith("ERR ")) {
                    end = line.substring(4);
                } else if (line.startsWith("BYE ")) {
                    if (end == null) end = reason(line.substring(4));
                    break;
                }
            }
        } catch (IOException ignored) {
        }
        synchronized (TouchEngine.class) {
            if (process != p) return; // ya lo reemplazamos o paramos a propósito
            cleanup();
        }
        set(State.OFF, end == null ? "El motor se detuvo" : end);
    }

    private static void drainErrors(InputStream in) {
        try (InputStream is = in) {
            byte[] buf = new byte[512];
            while (is.read(buf) >= 0) { /* descartar */ }
        } catch (IOException ignored) {
        }
    }

    static String reason(String code) {
        switch (code) {
            case "emergency": return "Apagado de emergencia (5 dedos)";
            case "test-expired": return "Prueba sin confirmar: sensibilidad revertida";
            case "watchdog": return "Apagado por seguridad (sin señal de la app)";
            case "eof": return "Apagado: la app cerró la conexión";
            case "device-lost": return "La pantalla táctil se desconectó";
            case "quit": return "Apagado";
            default: return "Apagado (" + code + ")";
        }
    }

    public static synchronized void send(String line) {
        if (stdin == null) return;
        try {
            stdin.write((line + "\n").getBytes(StandardCharsets.UTF_8));
            stdin.flush();
        } catch (IOException e) {
            stdin = null;
        }
    }

    /** Envía la configuración actual teniendo en cuenta la orientación de la pantalla. */
    public static void configure(Context c) {
        Display d = ((DisplayManager) c.getSystemService(Context.DISPLAY_SERVICE)).getDisplay(Display.DEFAULT_DISPLAY);
        DisplayMetrics m = new DisplayMetrics();
        d.getRealMetrics(m);
        send(cfgLine(load(c), d.getRotation(), m.widthPixels > 0 ? (float) m.heightPixels / m.widthPixels : 0.45f));
    }

    public static void keep() {
        send("KEEP");
        if (state == State.TESTING) set(State.ACTIVE, "Activo");
    }

    public static synchronized void stop() {
        recording = false;
        if (process == null) { if (state == State.STARTING) set(State.OFF, "Apagado"); return; }
        send("QUIT");
        final Process p = process;
        cleanup();
        new Thread(() -> {
            try { Thread.sleep(400); } catch (InterruptedException ignored) {}
            p.destroy();
        }).start();
        set(State.OFF, "Apagado");
    }

    private static void cleanup() {
        if (heartbeat != null) heartbeat.shutdownNow();
        heartbeat = null;
        try { if (stdin != null) stdin.close(); } catch (IOException ignored) {}
        stdin = null;
        process = null;
    }

    /** Destino de las macros: toques sintéticos dentro del mismo dispositivo virtual. */
    public static Macro.Sink sink() {
        return new Macro.Sink() {
            @Override public void down(int k, float u, float v) { send(String.format(Locale.US, "DOWN %d %.4f %.4f", k, u, v)); }
            @Override public void move(int k, float u, float v) { send(String.format(Locale.US, "MOVE %d %.4f %.4f", k, u, v)); }
            @Override public void up(int k) { send("UP " + k); }
            @Override public void sleep(long ms) throws InterruptedException { Thread.sleep(ms); }
        };
    }

    public static String summary(Sensi s) {
        return String.format(Locale.US, "X×%.2f · Y×%.2f%s", s.x, s.y,
                (s.ultra > 0.01f ? " · Ultra " + Math.round(s.ultra * 100) + "%" : "") + (s.steady > 0.01f ? " · Estable " + Math.round(s.steady * 100) + "%" : ""));
    }

    public static List<Listener> listeners() { return LISTENERS; }
}
