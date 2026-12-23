package com.argentum.app.core;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolución de pantalla (wm size) y DPI (wm density) con "interruptor de hombre muerto":
 * antes de cambiar nada se lanza en el shell un temporizador que restaura solo si no se
 * confirma a tiempo, aunque la app se cierre o la pantalla quede inutilizable.
 */
public final class DisplayTuner {
    public static final int CONFIRM_SECONDS = 15;
    private static final String FLAG = "/data/local/tmp/argentum_display.pending";
    private static final String PREF = "argentum_display";
    private static final Pattern SIZE = Pattern.compile("(Physical|Override) size:\\s*(\\d+)x(\\d+)");
    private static final Pattern DENSITY = Pattern.compile("(Physical|Override) density:\\s*(\\d+)");

    public static final class State {
        public int physW, physH, overW, overH, physDpi, overDpi;
        public int w() { return overW > 0 ? overW : physW; }
        public int h() { return overH > 0 ? overH : physH; }
        public int dpi() { return overDpi > 0 ? overDpi : physDpi; }
        public boolean valid() { return physW > 0 && physDpi > 0; }
    }

    private DisplayTuner() {}

    public static State parse(String out) {
        State s = new State();
        Matcher m = SIZE.matcher(out);
        while (m.find()) {
            int w = Integer.parseInt(m.group(2)), h = Integer.parseInt(m.group(3));
            if ("Physical".equals(m.group(1))) { s.physW = w; s.physH = h; } else { s.overW = w; s.overH = h; }
        }
        m = DENSITY.matcher(out);
        while (m.find()) {
            int d = Integer.parseInt(m.group(2));
            if ("Physical".equals(m.group(1))) s.physDpi = d; else s.overDpi = d;
        }
        return s;
    }

    public static State read() { return parse(PrivilegeEngine.run("wm size; wm density").out); }

    /** Comandos para volver exactamente al estado dado. */
    public static List<String> restoreCommands(State s) {
        List<String> cmds = new ArrayList<>();
        cmds.add(s.overW > 0 ? "wm size " + s.overW + "x" + s.overH : "wm size reset");
        cmds.add(s.overDpi > 0 ? "wm density " + s.overDpi : "wm density reset");
        return cmds;
    }

    /** Ancho para un porcentaje de la resolución física, redondeado a múltiplos de 8. */
    public static int[] scaled(State s, int percent) {
        int w = Math.round(s.physW * percent / 100f / 8f) * 8;
        int h = Math.round((float) s.physH * w / s.physW / 8f) * 8;
        return new int[]{w, h};
    }

    /** DPI que mantiene el mismo tamaño aparente de la interfaz con otra resolución. */
    public static int matchingDpi(State s, int newW) { return Math.round((float) s.physDpi * newW / s.physW); }

    public static String armCommand(String token, List<String> restore, int seconds) {
        String body = "sleep " + seconds + "; if [ \"$(cat " + FLAG + " 2>/dev/null)\" = " + token + " ]; then "
                + String.join("; ", restore) + "; rm -f " + FLAG + "; fi";
        return "echo " + token + " > " + FLAG + " && { setsid sh -c '" + body + "' </dev/null >/dev/null 2>&1 & }";
    }

    /** Aplica resolución/DPI. w=0 o dpi=0 significa "no tocar". Hay que llamar keep() antes de CONFIRM_SECONDS. */
    public static String apply(Context c, int w, int h, int dpi) {
        if (!ShizukuBridge.isReady()) return "⚠ Se necesita Shizuku o root.";
        State before = read();
        if (!before.valid()) return "⚠ No se pudo leer la pantalla (wm size/density).";
        if (w > 0 && (w < 360 || h < 640 || w > before.physW * 1.2f)) return "⚠ Resolución fuera de rango seguro.";
        if (dpi > 0 && (dpi < 200 || dpi > 800)) return "⚠ DPI fuera de rango seguro (200–800).";

        Journal.record(c, "display", "Resolución / DPI de pantalla", "shell", "", restoreCommands(before));
        List<String> restore = restoreCommands(before);
        String token = String.valueOf(System.nanoTime() & 0x7fffffffL);
        PrivilegeEngine.Result armed = PrivilegeEngine.run(armCommand(token, restore, CONFIRM_SECONDS));
        if (!armed.ok()) return "⚠ No se pudo preparar la restauración automática; no se cambió nada.\n" + armed.text();
        prefs(c).edit().putString("pending", String.join("\n", restore)).commit();

        StringBuilder log = new StringBuilder();
        if (w > 0) log.append(PrivilegeEngine.run("wm size " + w + "x" + h).text()).append('\n');
        if (dpi > 0) log.append(PrivilegeEngine.run("wm density " + dpi).text()).append('\n');
        State after = read();
        return (w > 0 && after.w() != w) || (dpi > 0 && after.dpi() != dpi)
                ? "⚠ El sistema no aceptó el cambio:\n" + log.toString().trim()
                : "✓ Ahora: " + after.w() + "×" + after.h() + " · " + after.dpi() + " DPI";
    }

    public static boolean isPending(Context c) { return prefs(c).contains("pending"); }

    public static void keep(Context c) {
        PrivilegeEngine.run("rm -f " + FLAG);
        prefs(c).edit().remove("pending").apply();
    }

    /** Vuelve al estado anterior al último cambio pendiente. */
    public static String revertPending(Context c) {
        String cmds = prefs(c).getString("pending", "");
        PrivilegeEngine.run("rm -f " + FLAG);
        for (String cmd : cmds.split("\n")) if (!cmd.isEmpty()) PrivilegeEngine.run(cmd);
        prefs(c).edit().remove("pending").apply();
        State now = read();
        return "↩ Restaurado: " + now.w() + "×" + now.h() + " · " + now.dpi() + " DPI";
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }
}
