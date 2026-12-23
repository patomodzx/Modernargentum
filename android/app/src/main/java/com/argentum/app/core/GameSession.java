package com.argentum.app.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import com.argentum.app.db.ArgentumDb;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Una partida: aplica el perfil al abrir el juego y lo devuelve todo al salir.
 * Todos los cambios van en la capa SESSION del Journal, así que lo que el usuario
 * dejó fijo en el Arsenal no se pierde.
 */
public final class GameSession {
    private static final String PREF = "argentum_active";

    private GameSession() {}

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }
    public static String activeGame(Context c) { return prefs(c).getString("game", ""); }

    /** Los "plugins" de versiones anteriores apuntan ahora a funciones reales. */
    static Set<String> functions(String plugins) {
        Set<String> out = new LinkedHashSet<>();
        for (String p : plugins.split(",")) {
            switch (p.trim()) {
                case "": case "touch_boost": case "thermal_guard": break;
                case "gpu_boost": case "cpu_boost": out.add("cpu_boost"); break;
                case "net_neutral": out.add("net_bg"); break;
                case "anim_half": out.add("anim"); break;
                case "standby_clear": out.add("ram"); break;
                default: out.add(p.trim());
            }
        }
        return out;
    }

    public static synchronized String start(Context c, String gameId) {
        if (!ShizukuBridge.isReady()) return "Sin Shizuku ni ADB: el juego se abre sin ajustes";
        if (gameId.equals(activeGame(c))) return "Perfil ya activo";
        if (!activeGame(c).isEmpty() || Journal.hasLayer(c, Arsenal.SESSION)) end(c);
        ArgentumDb.Game g = ArgentumDb.get(c).game(gameId);
        if (g == null) return "Juego no encontrado";
        prefs(c).edit().putString("game", gameId).putLong("since", System.currentTimeMillis()).commit();

        ArgentumDb.Config cfg = AiCopilot.runtime(c, gameId);
        int ok = 0, no = 0;
        StringBuilder log = new StringBuilder();
        Set<String> fns = new LinkedHashSet<>(Arsenal.sessionSet(c));
        fns.addAll(functions(cfg.plugins));
        if ("performance".equals(cfg.mode)) fns.add("cpu_boost");
        int hz = hzFor(cfg.fluidity, Arsenal.maxHz(c));
        if (hz > 0) {
            fns.remove("hz_lock");
            boolean a = Journal.setting(c, Arsenal.SESSION, "system", "peak_refresh_rate", String.valueOf(hz), "Hz de la partida");
            boolean b = Journal.setting(c, Arsenal.SESSION, "system", "min_refresh_rate", String.valueOf(hz), "Hz mínimos de la partida");
            if (a && b) { ok++; log.append(hz).append(" Hz\n"); } else no++;
        }
        for (String id : fns) {
            if ("ram".equals(id)) { log.append(Arsenal.freeRam(c)).append('\n'); ok++; continue; }
            Arsenal.Status st = Arsenal.enable(c, id, Arsenal.SESSION);
            Arsenal.Fn f = Arsenal.find(id);
            if (st == Arsenal.Status.OK || st == Arsenal.Status.ALREADY) { ok++; if (f != null) log.append(f.title).append('\n'); }
            else { no++; if (f != null) log.append(f.title).append(": ").append(Arsenal.describe(st)).append('\n'); }
        }
        if (cfg.dpi >= 200 && cfg.dpi <= 800) {
            DisplayTuner.State s = DisplayTuner.read();
            if (s.valid() && s.dpi() != cfg.dpi) {
                Journal.record(c, Arsenal.SESSION + "density", "DPI de la partida", "shell", "",
                        Collections.singletonList(s.overDpi > 0 ? "wm density " + s.overDpi : "wm density reset"));
                PrivilegeEngine.run("wm density " + cfg.dpi);
                if (DisplayTuner.read().dpi() == cfg.dpi) { ok++; log.append(cfg.dpi).append(" DPI\n"); } else no++;
            }
        }
        if (!GraphicsEngine.active(c, g.pkg)) {
            int scale = cfg.fixedRes == 1 ? cfg.resScale : 100;
            List<String> cmds = "battery".equals(cfg.mode)
                    ? (Build.VERSION.SDK_INT >= 31 ? Collections.singletonList("cmd game mode battery " + g.pkg) : Collections.emptyList())
                    : GraphicsEngine.gameCommands(Build.VERSION.SDK_INT, g.pkg, scale, cfg.fpsCap, "performance".equals(cfg.mode));
            if (!cmds.isEmpty()) {
                Journal.record(c, Arsenal.SESSION + "game", "Modo de juego de " + g.name, "shell", "", GraphicsEngine.gameResetCommands(Build.VERSION.SDK_INT, g.pkg));
                for (String cmd : cmds) {
                    PrivilegeEngine.Result r = PrivilegeEngine.run(cmd);
                    if (r.ok()) { ok++; log.append(GraphicsEngine.describe(cmd)).append('\n'); } else no++;
                }
            }
        }
        int frozen = AppTemplates.restrict(c, g.pkg);
        if (frozen > 0) log.append(frozen).append(" apps en pausa\n");
        HugoBrain.begin(c, g.pkg);
        ArgentumSystemLog.add(c, g.name, log.toString().trim());
        return ok + " ajustes activos" + (no > 0 ? " · " + no + " que tu teléfono no admite" : "") + "\n" + log.toString().trim();
    }

    static int hzFor(String fluidity, int max) {
        if ("max".equals(fluidity)) return max;
        if ("smooth".equals(fluidity)) return Math.min(90, max);
        if ("balanced".equals(fluidity)) return 60;
        return 0;
    }

    public static synchronized String end(Context c) {
        String id = activeGame(c);
        ArgentumDb db = ArgentumDb.get(c);
        ArgentumDb.Game g = id.isEmpty() ? null : db.game(id);
        StringBuilder sb = new StringBuilder();
        if (g != null) {
            ArgentumDb.Session s = HugoBrain.finish(c, g.pkg);
            if (s != null) {
                ArgentumDb.Config cfg = db.config(id);
                s.gameId = id;
                s.fluidity = cfg.fluidity;
                s.aiMode = cfg.aiMode;
                s.tweak = "learn".equals(cfg.aiMode) ? AiCopilot.nextTrial(c, id) : "";
                s.score = AiCopilot.score(s);
                db.addSession(s);
                String learned = "learn".equals(cfg.aiMode) ? AiCopilot.learn(c, s) : "";
                sb.append(Math.round(s.avgFps)).append(" FPS de media · ").append(Math.round(s.low1)).append(" en los peores momentos · ")
                        .append(Math.round(s.heat)).append(" °C máx.");
                if (learned != null && !learned.isEmpty()) sb.append('\n').append(learned);
                Notify.session(c, g.name + ": " + sb);
            }
        }
        if (!ShizukuBridge.isReady() && Journal.hasLayer(c, Arsenal.SESSION)) {
            return "Quedan ajustes por devolver. Conecta Shizuku y se restaurarán solos.";
        }
        Journal.revertLayer(c, Arsenal.SESSION);
        prefs(c).edit().remove("game").apply();
        return sb.length() > 0 ? sb.toString() : "Teléfono restaurado";
    }

    /** Si la app se cerró en mitad de una partida, devuelve los ajustes en cuanto hay acceso. */
    public static void recover(Context c) {
        if (Journal.hasLayer(c, Arsenal.SESSION) && ShizukuBridge.isReady()) end(c);
    }

    static Set<String> split(String csv) { return new HashSet<>(Arrays.asList(csv.split(","))); }
}
