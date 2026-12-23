package com.argentum.app.core;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Centro "Revertir": cada cambio al sistema se apunta ANTES de aplicarse, con los comandos
 * exactos para volver al valor original. Si la app muere a mitad, el apunte ya está guardado.
 * Gana siempre el primer apunte (el estado original del teléfono), no el último.
 */
public final class Journal {
    private static final String PREF = "argentum_journal";
    private static final String KEY = "entries";

    public static final class Entry {
        public String id, label, kind, data;
        public final List<String> revert = new ArrayList<>();
        public long ts;
    }

    private Journal() {}

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    public static synchronized List<Entry> entries(Context c) { return decode(prefs(c).getString(KEY, "[]")); }

    public static synchronized void record(Context c, String id, String label, String kind, String data, List<String> revert) {
        List<Entry> list = entries(c);
        for (Entry e : list) {
            if (e.id.equals(id)) return; // ya tenemos el original
        }
        Entry e = new Entry();
        e.id = id;
        e.label = label;
        e.kind = kind;
        e.data = data == null ? "" : data;
        e.revert.addAll(revert);
        e.ts = System.currentTimeMillis();
        list.add(e);
        prefs(c).edit().putString(KEY, encode(list)).commit();
    }

    public static synchronized void forget(Context c, String id) {
        List<Entry> list = entries(c);
        list.removeIf(e -> e.id.equals(id));
        prefs(c).edit().putString(KEY, encode(list)).commit();
    }

    public static String encode(List<Entry> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Entry e : list) {
                JSONObject o = new JSONObject();
                o.put("id", e.id).put("label", e.label).put("kind", e.kind).put("data", e.data).put("ts", e.ts);
                o.put("revert", new JSONArray(e.revert));
                arr.put(o);
            }
        } catch (JSONException ex) {
            throw new IllegalStateException(ex);
        }
        return arr.toString();
    }

    public static List<Entry> decode(String json) {
        List<Entry> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Entry e = new Entry();
                e.id = o.getString("id");
                e.label = o.optString("label", e.id);
                e.kind = o.optString("kind", "shell");
                e.data = o.optString("data", "");
                e.ts = o.optLong("ts");
                JSONArray r = o.optJSONArray("revert");
                if (r != null) for (int j = 0; j < r.length(); j++) e.revert.add(r.getString(j));
                out.add(e);
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public static String shellQuote(String s) { return "'" + s.replace("'", "'\\''") + "'"; }

    /** Lee un ajuste del sistema; null si no existe. */
    public static String getSetting(String ns, String key) {
        PrivilegeEngine.Result r = PrivilegeEngine.run("settings get " + ns + " " + key);
        String v = r.out.trim();
        return !r.ok() || v.isEmpty() || "null".equals(v) ? null : v;
    }

    public static String putCommand(String ns, String key, String value) {
        return value == null ? "settings delete " + ns + " " + key : "settings put " + ns + " " + key + " " + shellQuote(value);
    }

    /**
     * Cambia un ajuste con apunte previo y verificación por lectura.
     * @return true si al leer de vuelta coincide con lo pedido.
     */
    public static boolean setting(Context c, String ns, String key, String value, String label) {
        return setting(c, "", ns, key, value, label);
    }

    public static boolean setting(Context c, String layer, String ns, String key, String value, String label) {
        String prev = getSetting(ns, key);
        List<String> revert = new ArrayList<>();
        revert.add(putCommand(ns, key, prev));
        record(c, layer + "set:" + ns + ":" + key, label, "shell", "", revert);
        PrivilegeEngine.run(putCommand(ns, key, value));
        String now = getSetting(ns, key);
        return value == null ? now == null : value.equals(now);
    }

    /** Deshace un apunte; solo lo borra si todos sus comandos terminan bien. */
    public static String revert(Context c, String id) {
        if (!ShizukuBridge.isReady()) return "⚠ Sin Shizuku/root: conéctalo para poder revertir.";
        for (Entry e : entries(c)) {
            if (!e.id.equals(id)) continue;
            boolean ok = true;
            StringBuilder log = new StringBuilder();
            if ("angle".equals(e.kind)) {
                ok = GraphicsEngine.restoreAngle(e.data);
            }
            for (String cmd : e.revert) {
                PrivilegeEngine.Result r = PrivilegeEngine.run(cmd);
                if (!r.ok()) { ok = false; log.append(r.text()).append('\n'); }
            }
            if (ok) {
                forget(c, id);
                return "✓ Revertido: " + e.label;
            }
            return "⚠ No se pudo revertir " + e.label + "\n" + log.toString().trim();
        }
        return "Nada que revertir";
    }

    public static boolean hasLayer(Context c, String layer) {
        for (Entry e : entries(c)) if (e.id.startsWith(layer)) return true;
        return false;
    }

    /** Deshace solo una capa (la partida), de lo más reciente a lo más antiguo. */
    public static void revertLayer(Context c, String layer) {
        List<Entry> list = entries(c);
        for (int i = list.size() - 1; i >= 0; i--) if (list.get(i).id.startsWith(layer)) revert(c, list.get(i).id);
    }

    /** Deshace todo, del cambio más reciente al más antiguo. */
    public static String revertAll(Context c) {
        TouchEngine.stop();
        List<Entry> list = entries(c);
        if (list.isEmpty()) return "No hay cambios pendientes. El teléfono está como lo dejaste.";
        StringBuilder sb = new StringBuilder();
        for (int i = list.size() - 1; i >= 0; i--) sb.append(revert(c, list.get(i).id)).append('\n');
        Arsenal.clearMarks(c);
        return sb.toString().trim();
    }
}
