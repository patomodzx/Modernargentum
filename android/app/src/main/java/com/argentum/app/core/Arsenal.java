package com.argentum.app.core;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.view.Display;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Catálogo de funciones del sistema. Cada una usa claves o comandos que existen en AOSP,
 * apunta el valor original en Journal, se comprueba leyendo de vuelta y se puede deshacer.
 * Capas: "" = fija hasta que el usuario la apague; SESSION = solo mientras dura la partida.
 */
public final class Arsenal {
    public static final String SESSION = "s/";
    public static final int GAME = 0, SCREEN = 1, TOUCH = 2, SYSTEM = 3, NET = 4;
    public static final String[] TABS = {"Juego", "Pantalla", "Táctil", "Sistema", "Red"};
    private static final String PREF = "argentum_arsenal";

    public enum Status { OK, ALREADY, NO_EFFECT, UNSUPPORTED, NO_ACCESS }

    public static final class Fn {
        public final String id, title, desc;
        public final int tab;
        public int minSdk = 30;
        /** {ns, clave, valor}; ns con "?" delante = opcional, solo si la clave ya existe en el teléfono. */
        final List<String[]> settings = new ArrayList<>();
        String on, probe, expect;
        Function<String, String> off;
        /** Sugerida para las partidas. */
        public boolean session = false;

        Fn(String id, int tab, String title, String desc) { this.id = id; this.tab = tab; this.title = title; this.desc = desc; }
        Fn set(String ns, String key, String value) { settings.add(new String[]{ns, key, value}); return this; }
        Fn cmd(String on, String probe, String expect, Function<String, String> off) {
            this.on = on; this.probe = probe; this.expect = expect; this.off = off; return this;
        }
        Fn sdk(int v) { minSdk = v; return this; }
        Fn inGame() { session = true; return this; }
    }

    private static final List<Fn> ALL = new ArrayList<>();

    static {
        // ---- Juego
        add(new Fn("cpu_boost", GAME, "Rendimiento sostenido", "Fija las frecuencias a un nivel estable para evitar bajones. Necesita que el fabricante lo soporte.")
                .cmd("cmd power set-fixed-performance-mode-enabled true", null, null, b -> "cmd power set-fixed-performance-mode-enabled false").inGame());
        add(new Fn("dnd", GAME, "No molestar", "Silencia llamadas y avisos. Las alarmas siguen sonando.")
                .cmd("cmd notification set_dnd alarms", "settings get global zen_mode", "[123]", Arsenal::restoreDnd).inGame());
        add(new Fn("heads_up", GAME, "Sin avisos emergentes", "Los avisos no tapan la parte alta de la pantalla.")
                .set("global", "heads_up_notifications_enabled", "0").inGame());
        add(new Fn("no_saver", GAME, "Quitar ahorro de batería", "El ahorro recorta CPU y Hz: se apaga mientras juegas.")
                .set("global", "low_power", "0").inGame());
        add(new Fn("rotation_lock", GAME, "Bloquear rotación", "La pantalla no gira si inclinas el teléfono.")
                .set("system", "accelerometer_rotation", "0"));
        // ---- Pantalla
        add(new Fn("hz_lock", SCREEN, "Hz al máximo", "Mantiene la tasa de refresco más alta que soporta tu panel.")
                .set("system", "peak_refresh_rate", "@max").set("system", "min_refresh_rate", "@max")
                .set("?system", "user_refresh_rate", "@max").set("?secure", "user_refresh_rate", "@max").set("?secure", "miui_refresh_rate", "@max").inGame());
        add(new Fn("hz_60", SCREEN, "Hz a 60 (menos calor)", "Reduce consumo y temperatura en teléfonos de 90/120/144 Hz.")
                .set("system", "peak_refresh_rate", "60").set("system", "min_refresh_rate", "60")
                .set("?system", "user_refresh_rate", "60").set("?secure", "user_refresh_rate", "60").set("?secure", "miui_refresh_rate", "60"));
        add(new Fn("brightness", SCREEN, "Brillo fijo", "Apaga el brillo automático para que no cambie en plena partida.")
                .set("system", "screen_brightness_mode", "0"));
        add(new Fn("night_off", SCREEN, "Sin luz nocturna", "Quita el filtro cálido para ver los colores reales.")
                .set("secure", "night_display_activated", "0"));
        add(new Fn("dim", SCREEN, "Atenuación extra", "Baja el brillo por debajo del mínimo. Menos calor y menos fatiga de noche.")
                .set("secure", "reduce_bright_colors_activated", "1").sdk(31));
        add(new Fn("stay_on", SCREEN, "Pantalla encendida al cargar", "No se apaga mientras el cable esté conectado.")
                .set("global", "stay_on_while_plugged_in", "7"));
        // ---- Táctil
        add(new Fn("long_press", TOUCH, "Pulsación larga rápida", "Baja la espera de la pulsación larga a 250 ms.")
                .set("secure", "long_press_timeout", "250"));
        add(new Fn("multi_press", TOUCH, "Doble toque rápido", "Reduce el tiempo de espera entre dos toques.")
                .set("secure", "multi_press_timeout", "200"));
        add(new Fn("touch", TOUCH, "Alta sensibilidad del fabricante", "Modo guantes/protector de Samsung. Solo aparece activo si tu teléfono lo trae.")
                .set("system", "auto_adjust_touch", "1"));
        add(new Fn("haptic_off", TOUCH, "Sin vibración al tocar", "Quita el retardo que añade la vibración del sistema.")
                .set("system", "haptic_feedback_enabled", "0"));
        add(new Fn("sound_off", TOUCH, "Sin sonido al tocar", "Silencia los clics de la interfaz.")
                .set("system", "sound_effects_enabled", "0"));
        add(new Fn("show_touches", TOUCH, "Mostrar toques", "Un punto bajo cada dedo. Útil para grabar o ajustar el HUD.")
                .set("system", "show_touches", "1"));
        // ---- Sistema
        add(new Fn("anim", SYSTEM, "Animaciones a la mitad", "El sistema abre y cierra ventanas el doble de rápido.")
                .set("global", "window_animation_scale", "0.5").set("global", "transition_animation_scale", "0.5").set("global", "animator_duration_scale", "0.5"));
        add(new Fn("anim_off", SYSTEM, "Sin animaciones", "Cambios instantáneos. Lo más ligero en gama baja.")
                .set("global", "window_animation_scale", "0").set("global", "transition_animation_scale", "0").set("global", "animator_duration_scale", "0"));
        add(new Fn("freezer", SYSTEM, "Congelar apps en caché", "Android detiene la CPU de las apps que no usas. Se nota tras reiniciar.")
                .set("global", "cached_apps_freezer", "enabled"));
        add(new Fn("standby", SYSTEM, "Batería adaptativa", "Limita las apps que casi no abres.")
                .set("global", "adaptive_battery_management_enabled", "1").set("global", "app_standby_enabled", "1"));
        add(new Fn("cached_limit", SYSTEM, "Menos apps en memoria", "Reduce los procesos en caché a 16. Deja más RAM libre; las apps tardan algo más en volver.")
                .cmd("device_config put activity_manager max_cached_processes 16", "device_config get activity_manager max_cached_processes", "16",
                        b -> b.matches("\\d+") ? "device_config put activity_manager max_cached_processes " + b : "device_config delete activity_manager max_cached_processes"));
        add(new Fn("blur_off", SYSTEM, "Sin desenfoque de ventanas", "Quita el blur del sistema y descarga la GPU.")
                .set("global", "disable_window_blurs", "1").sdk(31));
        // ---- Red
        add(new Fn("net_bg", NET, "Red solo para el juego", "Las demás apps no gastan datos en segundo plano.")
                .cmd("cmd netpolicy set restrict-background true", "cmd netpolicy get restrict-background", "enabled",
                        b -> "cmd netpolicy set restrict-background " + b.contains("enabled")).inGame());
        add(new Fn("wifi_scan", NET, "Sin escaneo Wi-Fi de fondo", "Evita búsquedas de redes que provocan picos de ping.")
                .set("global", "wifi_scan_always_enabled", "0").inGame());
        add(new Fn("ble_scan", NET, "Sin escaneo Bluetooth de fondo", "Tus auriculares siguen conectados; solo se paran las búsquedas.")
                .set("global", "ble_scan_always_enabled", "0").inGame());
        add(new Fn("mobile_idle", NET, "Datos móviles en reposo con Wi-Fi", "Android los mantiene activos por defecto. Apagarlos ahorra batería.")
                .set("global", "mobile_data_always_on", "0"));
    }

    private Arsenal() {}

    private static void add(Fn f) { ALL.add(f); }
    public static List<Fn> all() { return Collections.unmodifiableList(ALL); }

    public static Fn find(String id) {
        for (Fn f : ALL) if (f.id.equals(id)) return f;
        return null;
    }

    static String restoreDnd(String before) {
        switch (before.trim()) {
            case "1": return "cmd notification set_dnd priority";
            case "2": return "cmd notification set_dnd none";
            case "3": return "cmd notification set_dnd alarms";
            default: return "cmd notification set_dnd off";
        }
    }

    public static int maxHz(Context c) {
        float best = 60f;
        try {
            Display d = c.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY);
            for (Display.Mode m : d.getSupportedModes()) best = Math.max(best, m.getRefreshRate());
        } catch (Throwable ignored) {}
        return Math.round(best);
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    /** Activas de forma fija. */
    public static Set<String> active(Context c) { return new HashSet<>(prefs(c).getStringSet("on", Collections.emptySet())); }

    /** Funciones que se encienden al empezar cualquier partida. */
    public static Set<String> sessionSet(Context c) {
        Set<String> def = new HashSet<>();
        for (Fn f : ALL) if (f.session && !"cpu_boost".equals(f.id)) def.add(f.id);
        return new HashSet<>(prefs(c).getStringSet("session", def));
    }

    public static void setSession(Context c, String id, boolean on) {
        Set<String> s = sessionSet(c);
        if (on) s.add(id); else s.remove(id);
        prefs(c).edit().putStringSet("session", s).apply();
    }

    public static String lastResult(Context c, String id) { return prefs(c).getString("res:" + id, ""); }

    private static void mark(Context c, Fn f, boolean on, String result) {
        Set<String> s = active(c);
        if (on) {
            for (Fn other : ALL) if (other != f && shareKey(other, f)) s.remove(other.id);
            s.add(f.id);
        } else s.remove(f.id);
        prefs(c).edit().putStringSet("on", s).putString("res:" + f.id, result).apply();
    }

    private static boolean shareKey(Fn a, Fn b) {
        for (String[] x : a.settings) for (String[] y : b.settings) if (x[0].equals(y[0]) && x[1].equals(y[1])) return true;
        return false;
    }

    public static Status enable(Context c, String id, String layer) {
        Fn f = find(id);
        if (f == null) return Status.UNSUPPORTED;
        Status st = apply(c, f, layer);
        if (layer.isEmpty()) {
            boolean ok = st == Status.OK || st == Status.ALREADY;
            mark(c, f, ok, describe(st));
            ArgentumSystemLog.add(c, f.title, describe(st));
        }
        return st;
    }

    private static Status apply(Context c, Fn f, String layer) {
        if (!ShizukuBridge.isReady()) return Status.NO_ACCESS;
        if (Build.VERSION.SDK_INT < f.minSdk) return Status.UNSUPPORTED;
        if (f.on != null) {
            String before = f.probe == null ? "" : PrivilegeEngine.run(f.probe).out;
            if (f.expect != null && matches(before, f.expect)) return Status.ALREADY;
            Journal.record(c, layer + "fn:" + f.id, f.title, "shell", "", Collections.singletonList(f.off.apply(before)));
            PrivilegeEngine.Result r = PrivilegeEngine.run(f.on);
            boolean ok = r.ok() && (f.probe == null || matches(PrivilegeEngine.run(f.probe).out, f.expect));
            if (!ok) {
                Journal.revert(c, layer + "fn:" + f.id);
                Journal.forget(c, layer + "fn:" + f.id);
                return Status.NO_EFFECT;
            }
            return Status.OK;
        }
        String max = String.valueOf(maxHz(c));
        boolean ok = true;
        for (String[] s : f.settings) {
            boolean optional = s[0].startsWith("?");
            String ns = optional ? s[0].substring(1) : s[0];
            // Claves de marca: si el teléfono no las tiene, no se inventan.
            if ((optional || "auto_adjust_touch".equals(s[1])) && Journal.getSetting(ns, s[1]) == null) {
                if (optional) continue;
                return Status.UNSUPPORTED;
            }
            boolean set = Journal.setting(c, layer, ns, s[1], "@max".equals(s[2]) ? max : s[2], f.title);
            if (!optional) ok &= set;
        }
        if (!ok) { disable(c, f.id, layer); return Status.NO_EFFECT; }
        return Status.OK;
    }

    static boolean matches(String out, String expect) {
        String t = out.trim();
        return t.matches(expect) || (expect.matches("[a-z]+") && t.endsWith(" " + expect));
    }

    public static void disable(Context c, String id, String layer) {
        Fn f = find(id);
        if (f == null) return;
        if (f.on != null) Journal.revert(c, layer + "fn:" + f.id);
        for (String[] s : f.settings) Journal.revert(c, layer + "set:" + s[0].replace("?", "") + ":" + s[1]);
        if (layer.isEmpty()) mark(c, f, false, "");
    }

    /** Se llama cuando el usuario revierte todo. */
    public static void clearMarks(Context c) { prefs(c).edit().remove("on").apply(); }

    public static String describe(Status s) {
        switch (s) {
            case OK: return "Activa y comprobada";
            case ALREADY: return "Tu teléfono ya estaba así";
            case NO_EFFECT: return "Tu teléfono no aceptó el cambio";
            case UNSUPPORTED: return "Tu teléfono no la incluye";
            default: return "Conecta Shizuku o ADB";
        }
    }

    /** Cierra procesos en segundo plano y devuelve los MB que se liberaron de verdad. */
    public static String freeRam(Context c) {
        if (!ShizukuBridge.isReady()) return "Conecta Shizuku o ADB para liberar memoria";
        long before = available(c);
        PrivilegeEngine.run("am kill-all");
        try { Thread.sleep(700); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        long mb = (available(c) - before) / 1048576L;
        return mb > 20 ? "RAM: " + mb + " MB más libres" : "La memoria ya estaba bien";
    }

    private static long available(Context c) {
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
        return mi.availMem;
    }
}
