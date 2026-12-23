package com.argentum.app.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cerebro de Hugo, sin dependencias de Android para poder probarlo.
 * 1. Deduce a cuántos FPS corre el juego cuando va bien (no supone 60).
 * 2. Si hay un bajón sostenido, prueba UN ajuste y compara antes/después.
 * 3. Si no mejora, lo deshace y recuerda que en este juego no sirve.
 * 4. Vigila la tendencia de temperatura y enfría antes de que el sistema frene.
 */
public final class HugoPolicy {
    public enum Kind { NONE, TRY, KEEP, UNDO, COOL, COOL_END, GIVE_UP }

    public static final class Decision {
        public final Kind kind;
        public final String action, why;
        Decision(Kind kind, String action, String why) { this.kind = kind; this.action = action; this.why = why; }
    }

    /** Orden inicial, de menos a más invasivo. Lo aprendido lo reordena. */
    public static final String[] ACTIONS = {"ram", "net_bg", "cpu_boost", "anim_off", "cached_limit"};
    public static final String[] COOLING = {"hz_60", "dim"};
    private static final int[] STANDARD = {30, 40, 45, 60, 90, 120, 144, 165};
    private static final int BAD_NEEDED = 3, SETTLE = 2, MEASURE = 4;
    private static final long RETRY_MS = 90_000, COOL_GAP_MS = 30_000;
    static final float HOT = 43f, COOL_ENOUGH = 39.5f;

    private final Map<String, Float> learned = new HashMap<>();
    private final Set<String> applied = new LinkedHashSet<>();
    private final Set<String> cooling = new LinkedHashSet<>();
    private final Set<String> failed = new LinkedHashSet<>();
    private final Deque<Float> recent = new ArrayDeque<>();
    private final Deque<float[]> temps = new ArrayDeque<>();
    private final List<Float> after = new ArrayList<>();
    private float best = 0, baseline = 0;
    private int bad = 0, settle = 0;
    private String trial = null;
    private long blockedUntil = 0, lastCool = -COOL_GAP_MS;

    public Map<String, Float> learned() { return learned; }
    public Set<String> applied() { return applied; }

    static int snap(float fps) {
        int out = Math.round(fps);
        for (int s : STANDARD) if (Math.abs(fps - s) <= s * 0.07f) out = s;
        return out;
    }

    /** FPS a los que este juego corre cuando va fluido. 0 = todavía no se sabe. */
    public int target() { return best <= 0 ? 0 : snap(best); }

    /** Grados que tendrá la batería dentro de un minuto si sigue la tendencia. */
    public float forecast() {
        if (temps.size() < 6) return temps.isEmpty() ? Float.NaN : temps.peekLast()[1];
        float n = 0, sx = 0, sy = 0, sxx = 0, sxy = 0;
        for (float[] t : temps) { n++; sx += t[0]; sy += t[1]; sxx += t[0] * t[0]; sxy += t[0] * t[1]; }
        float den = n * sxx - sx * sx;
        float slope = den == 0 ? 0 : (n * sxy - sx * sy) / den;
        return temps.peekLast()[1] + Math.max(-0.1f, Math.min(0.1f, slope)) * 60f;
    }

    private static float quality(float fps, float jank) { return fps * (1 - Math.min(50f, Float.isNaN(jank) ? 0 : jank) / 200f); }

    private static float mean(Iterable<Float> v) {
        float s = 0; int n = 0;
        for (float f : v) { s += f; n++; }
        return n == 0 ? 0 : s / n;
    }

    /** thermal = PowerManager.getCurrentThermalStatus(): 3 (SEVERE) o más es freno por calor. */
    public Decision update(float fps, float jank, float temp, int thermal, long now) {
        temps.addLast(new float[]{now / 1000f, temp});
        while (temps.size() > 40) temps.removeFirst();

        float soon = forecast();
        boolean hot = thermal >= 3 || temp >= HOT || (temp >= 40f && soon >= HOT);
        if (hot && now - lastCool >= COOL_GAP_MS) {
            for (String a : COOLING) if (!cooling.contains(a)) {
                cooling.add(a);
                lastCool = now;
                String why = temp >= HOT || thermal >= 3 ? "Batería a " + Math.round(temp) + " °C" : "En un minuto llegaría a " + Math.round(soon) + " °C";
                // Con el teléfono frenado por calor, cualquier comparación de FPS sería falsa.
                if (trial != null) { failedTrialReset(); }
                return new Decision(Kind.COOL, a, why);
            }
        }
        if (!cooling.isEmpty() && temp <= COOL_ENOUGH && thermal < 2) {
            String a = null;
            for (String x : cooling) a = x;
            cooling.remove(a);
            return new Decision(Kind.COOL_END, a, "Ya está a " + Math.round(temp) + " °C");
        }

        if (Float.isNaN(fps) || fps < 8f) return none(); // sin datos, cargando o en pausa: no se decide nada
        float q = quality(fps, jank);
        recent.addLast(fps);
        while (recent.size() > 5) recent.removeFirst();
        if (recent.size() == 5) best = Math.max(best * 0.9995f, mean(recent));

        if (trial != null) {
            if (settle-- > 0) return none();
            after.add(q);
            if (after.size() < MEASURE) return none();
            float gain = baseline <= 0 ? 0 : (mean(after) - baseline) / baseline * 100f;
            String t = trial;
            learned.merge(t, gain, (o, n) -> o * 0.6f + n * 0.4f);
            trial = null;
            bad = 0;
            if (gain >= 3f) {
                applied.add(t);
                return new Decision(Kind.KEEP, t, "+" + Math.round(gain) + " % de fluidez");
            }
            failed.add(t);
            return new Decision(Kind.UNDO, t, "No mejoró");
        }

        int target = cooling.contains("hz_60") ? Math.min(60, target()) : target();
        boolean drop = target > 0 && (fps < target * 0.88f || (!Float.isNaN(jank) && jank > 12f));
        bad = drop ? bad + 1 : Math.max(0, bad - 1);
        if (bad >= BAD_NEEDED && now >= blockedUntil) {
            String next = nextAction();
            if (next == null) {
                blockedUntil = now + RETRY_MS;
                failed.clear();
                bad = 0;
                return new Decision(Kind.GIVE_UP, "", "Lo que falta depende de los gráficos: baja la resolución del juego");
            }
            trial = next;
            settle = SETTLE;
            after.clear();
            baseline = 0;
            int n = 0;
            for (Float f : recent) if (++n > recent.size() - BAD_NEEDED) baseline += f;
            baseline = quality(baseline / BAD_NEEDED, jank);
            return new Decision(Kind.TRY, next, Math.round(fps) + " FPS de " + target);
        }
        return none();
    }

    private void failedTrialReset() { applied.add(trial); trial = null; after.clear(); bad = 0; }

    private String nextAction() {
        String pick = null;
        float top = -Float.MAX_VALUE;
        for (int i = 0; i < ACTIONS.length; i++) {
            String a = ACTIONS[i];
            if (applied.contains(a) || failed.contains(a)) continue;
            Float g = learned.get(a);
            if (g != null && g < -4f) continue; // en este juego empeora
            float score = g == null ? 2f - i * 0.1f : g;
            if (score > top) { top = score; pick = a; }
        }
        return pick;
    }

    private static Decision none() { return new Decision(Kind.NONE, "", ""); }
}
