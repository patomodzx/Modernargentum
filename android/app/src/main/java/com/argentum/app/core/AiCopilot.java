package com.argentum.app.core;

import android.content.Context;

import com.argentum.app.db.ArgentumDb;

/** Copiloto IA local: prueba un cambio seguro por partida, mide y se queda con el mejor. */
public final class AiCopilot {
    public static final String[] TRIALS = {
        "fluidity:balanced", "dpi:200", "fluidity:smooth", "mode:performance",
        "dpi:300", "renderer:angle", "fluidity:max", "fpsCap:90"
    };
    public static final String[] LABELS = {
        "Fluidez Equilibrado", "Mira 200 DPI", "Fluidez Fluido", "Modo Rendimiento",
        "Mira 300 DPI", "Renderizador ANGLE", "Fluidez Maximo", "Limite 90 FPS"
    };

    private AiCopilot() {}

    public static int score(ArgentumDb.Session s) {
        return Math.round(s.avgFps * 0.6f + s.low1 * 0.4f - s.jank * 0.15f);
    }

    public static String nextTrial(Context c, String gameId) {
        ArgentumDb.Memory m = ArgentumDb.get(c).memory(gameId);
        return TRIALS[Math.abs(m.attempts) % TRIALS.length];
    }

    public static String label(String trial) {
        for (int i = 0; i < TRIALS.length; i++) if (TRIALS[i].equals(trial)) return LABELS[i];
        return trial;
    }

    /** Devuelve la configuracion de la partida segun el modo de IA, sin tocar la BD. */
    public static ArgentumDb.Config runtime(Context c, String gameId) {
        ArgentumDb db = ArgentumDb.get(c);
        ArgentumDb.Config cfg = db.config(gameId);
        if ("learn".equals(cfg.aiMode)) applyTrial(cfg, nextTrial(c, gameId));
        else if ("best".equals(cfg.aiMode)) {
            String best = db.memory(gameId).best;
            if (!best.isEmpty()) applyTrial(cfg, best);
        }
        return cfg;
    }

    public static void applyTrial(ArgentumDb.Config c, String trial) {
        if (trial == null) return;
        String[] p = trial.split(":");
        if (p.length != 2) return;
        switch (p[0]) {
            case "fluidity": c.fluidity = p[1]; break;
            case "dpi": c.dpi = Integer.parseInt(p[1]); break;
            case "mode": c.mode = p[1]; break;
            case "renderer": c.renderer = p[1]; break;
            case "fpsCap": c.fpsCap = Integer.parseInt(p[1]); break;
            default: break;
        }
    }

    /** Aprende de una partida medida. Devuelve el texto de lo aprendido o null. */
    public static String learn(Context c, ArgentumDb.Session s) {
        ArgentumDb db = ArgentumDb.get(c);
        ArgentumDb.Memory m = db.memory(s.gameId);
        m.attempts += 1;
        if (s.tweak == null || s.tweak.isEmpty()) { db.saveMemory(m); return null; }
        float sc = score(s);
        if (sc <= m.bestScore) { db.saveMemory(m); return null; }
        m.best = s.tweak; m.bestScore = sc;
        m.note = label(s.tweak) + " → " + Math.round(s.avgFps) + " FPS · 1% low " + Math.round(s.low1);
        db.saveMemory(m);
        ArgentumDb.Game g = db.game(s.gameId);
        Notify.learned(c, (g == null ? s.gameId : g.name) + ": " + m.note);
        return m.note;
    }

    public static String applyBest(Context c, String gameId) {
        ArgentumDb db = ArgentumDb.get(c);
        String best = db.memory(gameId).best;
        if (best.isEmpty()) return "La IA aun no aprendio nada en este juego.";
        ArgentumDb.Config cfg = db.config(gameId);
        applyTrial(cfg, best);
        db.setConfig(cfg);
        return "Aplicado: " + label(best);
    }

    public static String recommend(Context c, String gameId) {
        ArgentumDb.Stats s = ArgentumDb.get(c).stats(gameId);
        if (s.count == 0) return "Sin lectura todavia: juega una partida con Fluidez o Aprender activado.";
        if (s.avgFps >= 85) return Math.round(s.avgFps) + " FPS de media. Puedes subir a Fluidez Maximo.";
        if (s.avgFps >= 55) return Math.round(s.avgFps) + " FPS, 1% low " + Math.round(s.low1) + ". Prueba Fluidez Fluido o deja que la IA aprenda.";
        return Math.round(s.avgFps) + " FPS: prueba Fluidez Equilibrado y Mira 200 DPI; la IA deshara el cambio si baja mas de 8%.";
    }
}
