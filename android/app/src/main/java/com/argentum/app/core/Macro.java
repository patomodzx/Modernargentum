package com.argentum.app.core;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Macro: secuencia de pasos táctiles. Coordenadas 0..1 de la pantalla en la orientación del juego. */
public final class Macro {
    public static final int ONCE = 0, TOGGLE = 1, HOLD = 2;
    public static final int TAP = 0, SWIPE = 1, WAIT = 2, MULTI = 3, TRACK = 4;
    public static final String[] MODES = {"Una vez", "Activar/Parar", "Mantener"};
    public static final String[] TYPES = {"Toque", "Deslizar", "Esperar", "Multi-toque", "Grabación"};
    private static final int SWIPE_FRAME_MS = 8;

    public static final class Step {
        public int type = TAP;
        public float u = 0.5f, v = 0.5f, u2 = 0.5f, v2 = 0.3f;
        public int ms = 40;   // duración (toque/deslizar/esperar) o pausa entre multi-toques
        public int count = 3; // multi-toque
        /** Combo grabado: {ms, 0 baja / 1 mueve / 2 sube, dedo 0..2, u, v}. */
        public final List<float[]> track = new ArrayList<>();

        public String describe() {
            switch (type) {
                case SWIPE: return "Deslizar " + pct(u, v) + " → " + pct(u2, v2) + " · " + ms + " ms";
                case TRACK: {
                    int touches = 0;
                    for (float[] e : track) if (e[1] == 0) touches++;
                    return "Combo grabado · " + touches + (touches == 1 ? " toque · " : " toques · ") + (track.isEmpty() ? 0 : Math.round(track.get(track.size() - 1)[0] / 100f) / 10f) + " s";
                }
                case WAIT: return "Esperar " + ms + " ms";
                case MULTI: return "Multi-toque ×" + count + " en " + pct(u, v) + " · cada " + ms + " ms";
                default: return "Toque en " + pct(u, v) + " · " + ms + " ms";
            }
        }

        private static String pct(float a, float b) { return "(" + Math.round(a * 100) + "%, " + Math.round(b * 100) + "%)"; }
    }

    public String id = "m" + System.currentTimeMillis();
    public String name = "Macro";
    public int mode = ONCE;
    public int repeat = 1;
    public boolean button = true;
    public float bx = 0.82f, by = 0.3f;
    public final List<Step> steps = new ArrayList<>();

    public interface Sink {
        void down(int slot, float u, float v);
        void move(int slot, float u, float v);
        void up(int slot);
        void sleep(long ms) throws InterruptedException;
    }

    /** Ejecuta la macro en un slot. TOGGLE/HOLD repiten mientras running sea verdadero. */
    public void play(Sink sink, int slot, BooleanSupplier running) throws InterruptedException {
        if (steps.isEmpty()) return;
        boolean looping = mode != ONCE;
        int times = looping ? Integer.MAX_VALUE : Math.max(1, Math.min(repeat, 100));
        for (int r = 0; r < times && running.getAsBoolean(); r++) {
            for (Step s : steps) {
                if (!running.getAsBoolean()) return;
                run(s, sink, slot);
            }
            if (looping) sink.sleep(16); // nunca un bucle sin pausa
        }
    }

    private void run(Step s, Sink sink, int slot) throws InterruptedException {
        if (s.type == TRACK) { runTrack(s, sink, slot); return; }
        int ms = Math.max(10, Math.min(s.ms, 60_000));
        boolean pressed = false;
        try {
            switch (s.type) {
                case WAIT:
                    sink.sleep(ms);
                    break;
                case SWIPE: {
                    int frames = Math.max(2, ms / SWIPE_FRAME_MS);
                    sink.down(slot, s.u, s.v);
                    pressed = true;
                    for (int i = 1; i <= frames; i++) {
                        sink.sleep(SWIPE_FRAME_MS);
                        float t = (float) i / frames;
                        sink.move(slot, s.u + (s.u2 - s.u) * t, s.v + (s.v2 - s.v) * t);
                    }
                    sink.up(slot);
                    pressed = false;
                    break;
                }
                case MULTI: {
                    int n = Math.max(1, Math.min(s.count, 50));
                    for (int i = 0; i < n; i++) {
                        sink.down(slot, s.u, s.v);
                        pressed = true;
                        sink.sleep(20);
                        sink.up(slot);
                        pressed = false;
                        sink.sleep(Math.max(30, ms));
                    }
                    break;
                }
                default:
                    sink.down(slot, s.u, s.v);
                    pressed = true;
                    sink.sleep(ms);
                    sink.up(slot);
                    pressed = false;
            }
        } finally {
            if (pressed) sink.up(slot); // cancelar nunca deja un toque pegado
        }
    }

    private static void runTrack(Step s, Sink sink, int slot) throws InterruptedException {
        boolean[] down = new boolean[3];
        float at = 0;
        try {
            for (float[] e : s.track) {
                if (e[0] > at) { sink.sleep((long) (e[0] - at)); at = e[0]; }
                int f = (int) e[2];
                if (e[1] == 0) { sink.down(slot + f, e[3], e[4]); down[f] = true; }
                else if (e[1] == 1) sink.move(slot + f, e[3], e[4]);
                else { sink.up(slot + f); down[f] = false; }
            }
        } finally {
            for (int f = 0; f < 3; f++) if (down[f]) sink.up(slot + f);
        }
    }

    public boolean recorded() {
        for (Step s : steps) if (s.type == TRACK) return true;
        return false;
    }

    /** "T ms D|M|U dedo u v" → evento, o null si la línea está cortada. */
    static float[] parseTrack(String line) {
        String[] f = line.split(" ");
        if (f.length != 6) return null;
        try {
            int kind = "DMU".indexOf(f[2]);
            return kind < 0 ? null : new float[]{Float.parseFloat(f[1]), kind, Float.parseFloat(f[3]), Float.parseFloat(f[4]), Float.parseFloat(f[5])};
        } catch (NumberFormatException e) { return null; }
    }

    /** Quita el último toque (el que pulsó "parar"), reparte hasta 3 dedos y empieza en 0 ms. */
    static List<float[]> cleanTrack(List<float[]> raw) {
        int lastDown = -1;
        for (int i = 0; i < raw.size(); i++) if (raw.get(i)[1] == 0) lastDown = i;
        List<float[]> out = new ArrayList<>();
        java.util.Map<Integer, Integer> map = new java.util.HashMap<>();
        float t0 = -1, end = 0;
        for (int i = 0; i < raw.size(); i++) {
            float[] e = raw.get(i);
            int real = (int) e[2];
            if (lastDown >= 0 && i >= lastDown && real == (int) raw.get(lastDown)[2]) continue;
            if (e[1] == 0) {
                int free = -1;
                for (int k = 2; k >= 0; k--) if (!map.containsValue(k)) free = k;
                if (free < 0) continue;
                map.put(real, free);
            }
            Integer f = map.get(real);
            if (f == null) continue;
            if (t0 < 0) t0 = e[0];
            end = e[0] - t0;
            out.add(new float[]{end, e[1], f, e[3], e[4]});
            if (e[1] == 2) map.remove(real);
        }
        for (int f : map.values()) out.add(new float[]{end, 2, f, 0, 0}); // nunca un dedo pegado
        return out;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id).put("name", name).put("mode", mode).put("repeat", repeat)
                .put("button", button).put("bx", bx).put("by", by);
        JSONArray a = new JSONArray();
        for (Step s : steps) {
            JSONArray tr = new JSONArray();
            for (float[] e : s.track) for (float x : e) tr.put(Math.round(x * 10000f) / 10000.0);
            a.put(new JSONObject().put("tr", tr).put("t", s.type).put("u", s.u).put("v", s.v).put("u2", s.u2).put("v2", s.v2)
                    .put("ms", s.ms).put("n", s.count));
        }
        return o.put("steps", a);
    }

    public static Macro fromJson(JSONObject o) throws JSONException {
        Macro m = new Macro();
        m.id = o.getString("id");
        m.name = o.optString("name", "Macro");
        m.mode = o.optInt("mode");
        m.repeat = o.optInt("repeat", 1);
        m.button = o.optBoolean("button", true);
        m.bx = (float) o.optDouble("bx", 0.82);
        m.by = (float) o.optDouble("by", 0.3);
        JSONArray a = o.optJSONArray("steps");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject j = a.getJSONObject(i);
            Step s = new Step();
            s.type = j.optInt("t");
            s.u = (float) j.optDouble("u", 0.5);
            s.v = (float) j.optDouble("v", 0.5);
            s.u2 = (float) j.optDouble("u2", 0.5);
            s.v2 = (float) j.optDouble("v2", 0.3);
            s.ms = j.optInt("ms", 40);
            s.count = j.optInt("n", 3);
            JSONArray tr = j.optJSONArray("tr");
            for (int k = 0; tr != null && k + 4 < tr.length(); k += 5) {
                s.track.add(new float[]{(float) tr.getDouble(k), (float) tr.getDouble(k + 1), (float) tr.getDouble(k + 2), (float) tr.getDouble(k + 3), (float) tr.getDouble(k + 4)});
            }
            m.steps.add(s);
        }
        return m;
    }

    public static List<Macro> loadAll(Context c) {
        return decode(c.getSharedPreferences("argentum_macros", Context.MODE_PRIVATE).getString("list", "[]"));
    }

    public static List<Macro> decode(String json) {
        List<Macro> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) out.add(fromJson(a.getJSONObject(i)));
        } catch (JSONException ignored) {
        }
        return out;
    }

    public static String encode(List<Macro> list) {
        JSONArray a = new JSONArray();
        try {
            for (Macro m : list) a.put(m.toJson());
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return a.toString();
    }

    public static void saveAll(Context c, List<Macro> list) {
        c.getSharedPreferences("argentum_macros", Context.MODE_PRIVATE).edit().putString("list", encode(list)).apply();
    }
}
