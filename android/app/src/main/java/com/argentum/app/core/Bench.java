package com.argentum.app.core;

import android.content.Context;

import com.argentum.app.db.ArgentumDb;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Antes y después con partidas reales: compara lo medido con cada ajuste frente a jugar sin cambios. */
public final class Bench {
    private Bench() {}

    public static String run(Context c, String gameId) {
        List<ArgentumDb.Session> all = ArgentumDb.get(c).sessions(gameId, 60);
        Map<String, float[]> by = new LinkedHashMap<>();
        for (ArgentumDb.Session s : all) {
            String k = s.tweak == null || s.tweak.isEmpty() ? "Tu perfil" : AiCopilot.label(s.tweak);
            float[] a = by.computeIfAbsent(k, x -> new float[5]);
            a[0]++; a[1] += s.avgFps; a[2] += s.low1; a[3] += s.jank; a[4] = Math.max(a[4], s.heat);
        }
        if (by.isEmpty()) return "Aún no hay partidas medidas. Abre el juego desde ARGENTUM y juega al menos un minuto.";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, float[]> e : by.entrySet()) {
            float[] a = e.getValue();
            sb.append(e.getKey()).append(" (").append(Math.round(a[0])).append(a[0] == 1 ? " partida)\n" : " partidas)\n")
                    .append("  ").append(Math.round(a[1] / a[0])).append(" FPS · mínimos ").append(Math.round(a[2] / a[0]))
                    .append(" · tirones ").append(Math.round(a[3] / a[0])).append(" % · ").append(Math.round(a[4])).append(" °C\n\n");
        }
        return sb.toString().trim();
    }
}
