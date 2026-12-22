package com.argentum.app.core;

import android.content.Context;
import com.argentum.app.db.ArgentumDb;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Comparativa A/B honesta: mide jank y percentil 50 antes y despues de aplicar el perfil. */
public final class Bench {
    private Bench() {}

    private static String metrics(Context c, String pkg) {
        String g = ShizukuBridge.exec("dumpsys gfxinfo " + pkg);
        Matcher j = Pattern.compile("Janky frames:\\s*\\d+\\s*\\((\\d+(?:\\.\\d+)?)%\\)").matcher(g);
        Matcher p = Pattern.compile("50th percentile:\\s*(\\d+(?:\\.\\d+)?)ms").matcher(g);
        String jank = j.find() ? j.group(1) + "%" : "N/A";
        String ms = p.find() ? p.group(1) + "ms" : "N/A";
        return "jank=" + jank + " · p50=" + ms;
    }

    public static String run(Context c, String gameId) {
        ArgentumDb.Game g = ArgentumDb.get(c).game(gameId);
        if (g == null) return "Juego no encontrado";
        if (!ShizukuBridge.isReady()) return Lang.t(c, "Sin Shizuku") + ": no se puede medir con dumpsys.";
        String before = metrics(c, g.pkg);
        String log = Optimizer.applyProfile(c, AiCopilot.runtime(c, gameId));
        try { Thread.sleep(2500); } catch (InterruptedException ignored) {}
        ShizukuBridge.exec("dumpsys gfxinfo " + g.pkg + " reset");
        try { Thread.sleep(2500); } catch (InterruptedException ignored) {}
        String after = metrics(c, g.pkg);
        String verdict = before.equals(after) ? "Sin diferencia medible en esta ventana (puede no haber datos de framestats)." : "Datos capturados: compara jank y p50.";
        return "Perfil A (stock): " + before + "\nPerfil B (optimizado): " + after + "\n" + verdict + "\n\nAplicado:\n" + log;
    }
}
