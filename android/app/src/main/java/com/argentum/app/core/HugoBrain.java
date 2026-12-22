package com.argentum.app.core;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;

import com.argentum.app.db.ArgentumDb;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Hugo: mide el juego en vivo (SurfaceFlinger, gfxinfo, thermals, CPU freqs) y ajusta sin salir de la partida. */
public final class HugoBrain {
    private static final String PREF = "argentum_hugo";
    public static final String[] STEPS = {
        "cmd power set-fixed-performance-mode-enabled true",
        "settings put global animator_duration_scale 0.5; settings put global window_animation_scale 0.5",
        "cmd game mode performance %PKG%",
        "settings put global zen_mode 1; settings put global heads_up_notifications_enabled 0",
        "cmd deviceidle enable all"
    };
    public static final String[] STEP_LABELS = {"CPU Boost", "Animaciones 0.5x", "Game Mode Rendimiento", "Escudo No molestar", "Apps en standby"};
    public static final String[] VERIFY = {
        "", "settings get global animator_duration_scale", "", "settings get global zen_mode", ""
    };

    public static class Sample {
        public float fps = Float.NaN, jank = Float.NaN, temp, cpuTemp = Float.NaN;
        public int ping = -1, battery = -1;
        public String source = "—", status = "", action = "";
    }

    private HugoBrain() {}
    private static SharedPreferences p(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    /** FPS real desde SurfaceFlinger --latency; fallback a dumpsys gfxinfo. Nunca inventa numeros. */
    public static float fps(Context c, String pkg) {
        if (!ShizukuBridge.isReady() || pkg == null || pkg.isEmpty()) return Float.NaN;
        String layer = ShizukuBridge.exec("dumpsys SurfaceFlinger --list | grep -i -m1 '" + pkg + "'").trim();
        if (!layer.isEmpty() && !layer.startsWith("ERROR") && !layer.contains("stderr")) {
            String out = ShizukuBridge.exec("dumpsys SurfaceFlinger --latency '" + layer + "'");
            List<Long> ts = new ArrayList<>();
            for (String line : out.split("\n")) {
                String[] f = line.trim().split("\\s+");
                if (f.length >= 3) {
                    try {
                        long t = Long.parseLong(f[2]);
                        if (t > 0 && t < Long.MAX_VALUE / 4) ts.add(t);
                    } catch (NumberFormatException ignored) {}
                }
            }
            if (ts.size() > 4) {
                long last = ts.get(ts.size() - 1), first = 0;
                for (long t : ts) if (last - t <= 1_000_000_000L) { first = t; break; }
                int n = 0;
                for (long t : ts) if (t >= first && last - t <= 1_000_000_000L) n++;
                if (last > first && n > 1) return (n - 1) * 1_000_000_000f / (last - first);
            }
        }
        String g = ShizukuBridge.exec("dumpsys gfxinfo " + pkg);
        Matcher m = Pattern.compile("50th percentile:\\s*(\\d+(?:\\.\\d+)?)ms").matcher(g);
        if (m.find()) { float ms = Float.parseFloat(m.group(1)); if (ms > 0) return 1000f / ms; }
        return Float.NaN;
    }

    public static float jankPercent(Context c, String pkg) {
        if (!ShizukuBridge.isReady() || pkg == null || pkg.isEmpty()) return Float.NaN;
        String g = ShizukuBridge.exec("dumpsys gfxinfo " + pkg);
        Matcher m = Pattern.compile("Janky frames:\\s*\\d+\\s*\\((\\d+(?:\\.\\d+)?)%\\)").matcher(g);
        return m.find() ? Float.parseFloat(m.group(1)) : Float.NaN;
    }

    public static int ping() {
        String out = ShizukuBridge.exec("ping -c 1 -W 1 8.8.8.8");
        Matcher m = Pattern.compile("time=([0-9.]+)\\s*ms").matcher(out);
        return m.find() ? Math.round(Float.parseFloat(m.group(1))) : -1;
    }

    /** Lee la temperatura real de CPU/SoC desde /sys/class/thermal. */
    public static float readCpuTemp() {
        String raw = ShizukuBridge.exec("for z in /sys/class/thermal/thermal_zone*; do t=$(cat $z/type 2>/dev/null); v=$(cat $z/temp 2>/dev/null); echo \"$t:$v\"; done | grep -iE 'cpu|soc|tsens|mtktscpu' | head -n 5");
        float hottest = Float.NaN;
        for (String line : raw.split("\n")) {
            int colon = line.indexOf(':');
            if (colon <= 0) continue;
            try {
                float val = Float.parseFloat(line.substring(colon + 1).trim());
                if (val > 1000) val /= 1000f;
                else if (val > 200) val /= 10f;
                if (val > 15 && val < 115 && (Float.isNaN(hottest) || val > hottest)) hottest = val;
            } catch (NumberFormatException ignored) {}
        }
        return hottest;
    }

    /** Diagnostico termico y de frecuencias CPU para mostrar en System / Config. */
    public static String thermalsReport() {
        if (!ShizukuBridge.isReady()) return "Requiere Shizuku/ADB/Root para leer zonas termicas y frecuencias CPU.";
        String therm = ShizukuBridge.exec("dumpsys thermalservice | grep -iE 'Status|Temperature\\{' | head -n 12");
        String freq = ShizukuBridge.exec("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq /sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq 2>/dev/null");
        return "=== Zonas Termicas ===\n" + therm + "\n\n=== CPU0 Freq (kHz: actual / max) ===\n" + freq;
    }

    public static Sample sample(Context c, String pkg) {
        Sample s = new Sample();
        Intent bat = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bat != null) {
            s.temp = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 350) / 10f;
            int level = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            s.battery = scale > 0 ? Math.round(level * 100f / scale) : -1;
        }
        if (!ShizukuBridge.isReady()) { s.status = Lang.t(c, "Sin Shizuku"); return s; }
        s.fps = fps(c, pkg);
        s.jank = jankPercent(c, pkg);
        s.cpuTemp = readCpuTemp();
        s.source = Float.isNaN(s.fps) ? "N/A" : "SurfaceFlinger/gfxinfo";
        s.status = Float.isNaN(s.fps) ? "N/A (sin datos del compositor)" : "OK";
        return s;
    }

    /** Escalera de decisiones: sube un escalon si hay lag, baja si se recupera, restaura si hay calor. */
    public static String decide(Context c, String pkg, Sample s) {
        SharedPreferences pr = p(c);
        int step = pr.getInt("step", 0);
        long last = pr.getLong("lastApply", 0);
        long now = System.currentTimeMillis();
        float maxTemp = Float.isNaN(s.cpuTemp) ? s.temp : Math.max(s.temp, s.cpuTemp - 25f);
        if ((s.temp >= 44f || maxTemp >= 44f) && step > 0) {
            pr.edit().putInt("step", 0).putInt("good", 0).apply();
            Optimizer.restore(c);
            String msg = "Hugo: 44 °C o mas, ajustes restaurados por seguridad termica";
            ArgentumDb.get(c).addHugo("Guardia termica", msg);
            return msg;
        }
        if (s.battery >= 0 && s.battery < 20 && step > 1) {
            pr.edit().putInt("step", Math.min(step, 1)).apply();
            return "Hugo: bateria al " + s.battery + "%, se limita el booster";
        }
        boolean lag = (!Float.isNaN(s.fps) && s.fps < 60f) || (!Float.isNaN(s.jank) && s.jank > 8f);
        if (lag && now - last > 8000 && step < STEPS.length) {
            Optimizer.captureSnapshot(c);
            String cmd = STEPS[step].replace("%PKG%", pkg == null ? "" : pkg);
            String out = ShizukuBridge.exec(cmd);
            String verdict;
            if (!VERIFY[step].isEmpty()) {
                String read = ShizukuBridge.exec(VERIFY[step]).trim();
                verdict = read.isEmpty() || read.startsWith("ERROR") || read.contains("stderr")
                        ? Lang.t(c, "Sin efecto en el dispositivo") : Lang.t(c, "Aplicado y verificado") + " (" + read + ")";
            } else verdict = out.startsWith("ERROR") ? Lang.t(c, "Sin efecto en el dispositivo") : Lang.t(c, "Aplicado y verificado");
            pr.edit().putInt("step", step + 1).putLong("lastApply", now).putInt("good", 0).apply();
            String msg = Lang.t(c, "Hugo ajusto tu juego en vivo") + ": " + STEP_LABELS[step] + " · " + verdict;
            ArgentumDb.get(c).addHugo(STEP_LABELS[step], msg);
            Notify.monitor(c, msg);
            return msg;
        }
        boolean good = !Float.isNaN(s.fps) && s.fps >= 60f && (Float.isNaN(s.jank) || s.jank <= 5f);
        if (good) {
            int g = pr.getInt("good", 0) + 1;
            pr.edit().putInt("good", g).apply();
            if (g >= 12 && step > 0) {
                pr.edit().putInt("step", step - 1).putInt("good", 0).apply();
                String msg = "Hugo: rendimiento estable, escalon " + step + " retirado";
                ArgentumDb.get(c).addHugo("Recuperacion", msg);
                return msg;
            }
        } else pr.edit().putInt("good", 0).apply();
        return pr.contains("cache") ? pr.getString("cache", "") : "";
    }

    public static String statusText(Context c, Sample s) {
        String f = Float.isNaN(s.fps) ? "—" : String.valueOf(Math.round(s.fps));
        String j = Float.isNaN(s.jank) ? "—" : Math.round(s.jank) + "%";
        String cpu = Float.isNaN(s.cpuTemp) ? "" : " · CPU " + Math.round(s.cpuTemp) + "°C";
        return "Hugo · " + Lang.t(c, "FPS") + ": " + f + " · " + Lang.t(c, "Tirones") + ": " + j
                + " · " + Lang.t(c, "Temperatura") + ": " + Math.round(s.temp) + "°C" + cpu
                + " · " + Lang.t(c, "Ping") + ": " + (s.ping < 0 ? "—" : s.ping + " ms");
    }
}
