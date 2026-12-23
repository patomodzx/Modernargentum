package com.argentum.app.core;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.PowerManager;

import com.argentum.app.db.ArgentumDb;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Los ojos y las manos de Hugo: mide el juego real (SurfaceFlinger) y ejecuta lo que decide HugoPolicy. */
public final class HugoBrain {
    private static final String PREF = "argentum_hugo";

    public static class Sample {
        public float fps = Float.NaN, jank = Float.NaN, low1 = Float.NaN, temp = Float.NaN, cpuTemp = Float.NaN;
        public int ping = -1, battery = -1, thermal = 0;
        public String source = "—", status = "", action = "";
    }

    /** Fluidez calculada con los tiempos reales de presentación de cada cuadro. */
    public static final class Frames {
        public float fps = Float.NaN, jank = Float.NaN, low1 = Float.NaN;
    }

    private static HugoPolicy policy;
    private static String pkgNow = "", layer = "";
    private static final List<Float> sessionFps = new ArrayList<>();
    private static float sessionLow = 0, sessionJank = 0, sessionHeat = 0;
    private static long sessionStart = 0;
    private static float cpuTempCached = Float.NaN;
    private static int tick = 0;

    private HugoBrain() {}
    private static SharedPreferences p(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    /* ---------- lectura ---------- */

    /** Elige la superficie donde dibuja el juego. Android 14+ las envuelve en RequestedLayerState{…}. */
    static String pickLayer(String list, String pkg) {
        String best = "";
        int top = -1;
        for (String raw : list.split("\n")) {
            String l = raw.trim();
            Matcher m = Pattern.compile("^RequestedLayerState\\{(.*?)(?: parentId=.*)?\\}?$").matcher(l);
            if (m.matches()) l = m.group(1);
            if (!l.contains(pkg + "/") || l.startsWith("Background for") || l.startsWith("Bounds for") || l.startsWith("ActivityRecord")
                    || l.startsWith("Task") || l.contains("Input") || l.contains("Splash")) continue;
            int score = (l.contains("SurfaceView") ? 4 : 0) + (l.contains("BLAST") ? 2 : 0) + 1;
            if (score >= top) { top = score; best = l; } // a igualdad, la más reciente
        }
        return best;
    }

    /** Salida de "dumpsys SurfaceFlinger --latency": la 2.ª columna es cuándo se vio cada cuadro (ns). */
    static Frames parseLatency(String out) {
        List<Long> t = new ArrayList<>();
        for (String line : out.split("\n")) {
            String[] f = line.trim().split("\\s+");
            if (f.length < 3) continue;
            try {
                long v = Long.parseLong(f[1]);
                if (v > 0 && v < Long.MAX_VALUE / 2) t.add(v);
            } catch (NumberFormatException ignored) {}
        }
        Frames r = new Frames();
        if (t.size() < 12) return r;
        Collections.sort(t);
        List<Float> gaps = new ArrayList<>();
        for (int i = 1; i < t.size(); i++) {
            float ms = (t.get(i) - t.get(i - 1)) / 1e6f;
            if (ms > 0.5f && ms < 1000f) gaps.add(ms);
        }
        if (gaps.size() < 10) return r;
        float sum = 0;
        for (float g : gaps) sum += g;
        r.fps = gaps.size() * 1000f / sum;
        List<Float> sorted = new ArrayList<>(gaps);
        Collections.sort(sorted);
        float median = sorted.get(sorted.size() / 2);
        int late = 0;
        for (float g : gaps) if (g > median * 1.7f) late++;
        r.jank = late * 100f / gaps.size();
        r.low1 = 1000f / sorted.get(Math.max(0, (int) Math.ceil(sorted.size() * 0.99f) - 1));
        return r;
    }

    static Frames frames(String pkg) {
        if (pkg == null || !GraphicsEngine.validPackage(pkg) || !ShizukuBridge.isReady()) return new Frames();
        if (!pkg.equals(pkgNow)) { pkgNow = pkg; layer = ""; }
        for (int attempt = 0; attempt < 2; attempt++) {
            if (layer.isEmpty()) {
                layer = pickLayer(PrivilegeEngine.run("dumpsys SurfaceFlinger --list | grep -F " + Journal.shellQuote(pkg)).out, pkg);
                if (layer.isEmpty()) return new Frames();
            }
            Frames f = parseLatency(PrivilegeEngine.run("dumpsys SurfaceFlinger --latency " + Journal.shellQuote(layer)).out);
            if (!Float.isNaN(f.fps)) return f;
            layer = ""; // el juego recreó su superficie: se busca otra vez
        }
        return new Frames();
    }

    /** FPS real o NaN. Nunca una estimación. */
    public static float fps(Context c, String pkg) { return frames(pkg).fps; }
    public static float jankPercent(Context c, String pkg) { return frames(pkg).jank; }

    public static int ping() { return NetProbe.ping("1.1.1.1", 1).avg; }

    public static float readCpuTemp() {
        String raw = PrivilegeEngine.run("for z in /sys/class/thermal/thermal_zone*; do echo \"$(cat $z/type 2>/dev/null):$(cat $z/temp 2>/dev/null)\"; done").out;
        return parseCpuTemp(raw);
    }

    static float parseCpuTemp(String raw) {
        float hottest = Float.NaN;
        for (String line : raw.split("\n")) {
            int colon = line.lastIndexOf(':');
            if (colon <= 0 || !line.substring(0, colon).toLowerCase(java.util.Locale.ROOT).matches(".*(cpu|soc|tsens|big|little).*")) continue;
            try {
                float v = Float.parseFloat(line.substring(colon + 1).trim());
                if (v > 1000) v /= 1000f; else if (v > 200) v /= 10f;
                if (v > 15 && v < 115 && (Float.isNaN(hottest) || v > hottest)) hottest = v;
            } catch (NumberFormatException ignored) {}
        }
        return hottest;
    }

    public static String thermalsReport() {
        if (!ShizukuBridge.isReady()) return "Conecta Shizuku, ADB o root para leer los sensores.";
        String therm = ShizukuBridge.exec("dumpsys thermalservice | grep -iE 'Status|Temperature\\{' | head -n 16");
        String freq = ShizukuBridge.exec("for f in /sys/devices/system/cpu/cpu[0-9]*/cpufreq; do echo \"$(basename $(dirname $f)): $(($(cat $f/scaling_cur_freq)/1000)) / $(($(cat $f/cpuinfo_max_freq)/1000)) MHz\"; done 2>/dev/null");
        return "SENSORES\n" + therm + "\n\nNÚCLEOS (actual / máximo)\n" + freq;
    }

    public static Sample sample(Context c, String pkg) {
        Sample s = new Sample();
        Intent bat = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bat != null) {
            int t = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
            if (t > 0) s.temp = t / 10f;
            int level = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            s.battery = scale > 0 ? Math.round(level * 100f / scale) : -1;
        }
        PowerManager pm = c.getSystemService(PowerManager.class);
        if (pm != null) s.thermal = pm.getCurrentThermalStatus();
        if (!ShizukuBridge.isReady()) { s.status = Lang.t(c, "Sin Shizuku"); return s; }
        if (pkg != null && !pkg.isEmpty()) {
            Frames f = frames(pkg);
            s.fps = f.fps; s.jank = f.jank; s.low1 = f.low1;
        }
        if (tick++ % 5 == 0) cpuTempCached = readCpuTemp();
        s.cpuTemp = cpuTempCached;
        s.source = Float.isNaN(s.fps) ? "N/A" : "SurfaceFlinger";
        s.status = Float.isNaN(s.fps) ? "N/A" : "OK";
        return s;
    }

    /* ---------- decisiones ---------- */

    static synchronized void begin(Context c, String pkg) {
        policy = new HugoPolicy();
        try {
            JSONObject o = new JSONObject(p(c).getString("learn:" + pkg, "{}"));
            for (Iterator<String> it = o.keys(); it.hasNext(); ) { String k = it.next(); policy.learned().put(k, (float) o.getDouble(k)); }
        } catch (Exception ignored) {}
        pkgNow = pkg;
        layer = "";
        sessionFps.clear();
        sessionLow = sessionJank = sessionHeat = 0;
        sessionStart = System.currentTimeMillis();
    }

    /** Cierra la partida y devuelve lo medido, o null si no hubo datos reales suficientes. */
    static synchronized ArgentumDb.Session finish(Context c, String pkg) {
        if (policy != null) {
            JSONObject o = new JSONObject();
            try { for (Map.Entry<String, Float> e : policy.learned().entrySet()) o.put(e.getKey(), e.getValue()); } catch (Exception ignored) {}
            p(c).edit().putString("learn:" + pkg, o.toString()).apply();
        }
        policy = null;
        int n = sessionFps.size();
        if (n < 10) return null;
        float sum = 0;
        for (float f : sessionFps) sum += f;
        ArgentumDb.Session s = new ArgentumDb.Session();
        s.avgFps = sum / n;
        s.low1 = sessionLow / n;
        s.jank = Math.round(sessionJank / n);
        s.heat = sessionHeat;
        s.duration = (int) ((System.currentTimeMillis() - sessionStart) / 1000);
        return s;
    }

    static String name(String action) {
        if ("ram".equals(action)) return "liberar RAM";
        Arsenal.Fn f = Arsenal.find(action);
        return f == null ? action : f.title.toLowerCase(java.util.Locale.ROOT);
    }

    /** Devuelve una frase si Hugo hizo algo; "" si todo va bien. */
    public static synchronized String decide(Context c, String pkg, Sample s) {
        if (pkg == null || pkg.isEmpty() || !ShizukuBridge.isReady()) return "";
        if (policy == null || !pkg.equals(pkgNow)) begin(c, pkg);
        if (!Float.isNaN(s.fps) && s.fps >= 8f) {
            sessionFps.add(s.fps);
            sessionLow += Float.isNaN(s.low1) ? s.fps : s.low1;
            sessionJank += Float.isNaN(s.jank) ? 0 : s.jank;
            if (!Float.isNaN(s.temp)) sessionHeat = Math.max(sessionHeat, s.temp);
        }
        HugoPolicy.Decision d = policy.update(s.fps, s.jank, Float.isNaN(s.temp) ? 30f : s.temp, s.thermal, System.currentTimeMillis());
        String msg;
        switch (d.kind) {
            case TRY:
                if ("ram".equals(d.action)) msg = "Bajón a " + d.why + ". " + Arsenal.freeRam(c);
                else {
                    Arsenal.Status st = Arsenal.enable(c, d.action, Arsenal.SESSION);
                    msg = "Bajón a " + d.why + ". Pruebo " + name(d.action) + (st == Arsenal.Status.OK ? "" : ": " + Arsenal.describe(st).toLowerCase(java.util.Locale.ROOT));
                }
                break;
            case KEEP: msg = "Se queda " + name(d.action) + ": " + d.why; break;
            case UNDO:
                if (!"ram".equals(d.action)) Arsenal.disable(c, d.action, Arsenal.SESSION);
                msg = "Quito " + name(d.action) + ": no mejoró";
                break;
            case COOL:
                Arsenal.enable(c, d.action, Arsenal.SESSION);
                msg = d.why + ". Activo " + name(d.action);
                break;
            case COOL_END:
                Arsenal.disable(c, d.action, Arsenal.SESSION);
                msg = d.why + ". Quito " + name(d.action);
                break;
            case GIVE_UP: msg = d.why; break;
            default: return "";
        }
        ArgentumDb.get(c).addHugo(d.kind.name(), msg);
        return msg;
    }

    public static synchronized int target() { return policy == null ? 0 : policy.target(); }

    public static String statusText(Context c, Sample s) {
        int target = target();
        String f = Float.isNaN(s.fps) ? "—" : Math.round(s.fps) + (target > 0 ? "/" + target : "");
        String j = Float.isNaN(s.jank) ? "—" : Math.round(s.jank) + "%";
        String cpu = Float.isNaN(s.cpuTemp) ? "" : " · CPU " + Math.round(s.cpuTemp) + "°C";
        return Lang.t(c, "FPS") + ": " + f + " · " + Lang.t(c, "Tirones") + ": " + j
                + " · " + Lang.t(c, "Temperatura") + ": " + (Float.isNaN(s.temp) ? "—" : Math.round(s.temp) + "°C") + cpu
                + " · " + Lang.t(c, "Ping") + ": " + (s.ping < 0 ? "—" : s.ping + " ms");
    }
}
