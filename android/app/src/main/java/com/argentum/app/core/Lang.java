package com.argentum.app.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.LocaleList;

import org.json.JSONObject;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Idioma del dispositivo detectado al entrar, con override manual y fallback en cadena. */
public final class Lang {
    public static final String[][] LOCALES = {
        {"auto", "Automatico (dispositivo)"}, {"es", "Español"}, {"en", "English"}, {"in", "Bahasa Indonesia"},
        {"hi", "हिन्दी"}, {"pt", "Português"}, {"fr", "Français"}, {"de", "Deutsch"}, {"ja", "日本語"},
        {"ko", "한국어"}, {"zh", "中文"}, {"ru", "Русский"}, {"ar", "العربية"}, {"tr", "Türkçe"},
        {"vi", "Tiếng Việt"}, {"th", "ไทย"}
    };
    private static final String PREF = "argentum_lang";
    private static final Map<String, JSONObject> CACHE = new HashMap<>();

    private Lang() {}

    /** Locale real del telefono (lista de idiomas del sistema, no la region del desarrollador). */
    public static String detect(Context c) {
        String lang = Locale.getDefault().getLanguage();
        try {
            Configuration cfg = c.getResources().getConfiguration();
            LocaleList list = cfg.getLocales();
            if (list != null && !list.isEmpty()) lang = list.get(0).getLanguage();
        } catch (Throwable ignored) {}
        String code = lang.toLowerCase(Locale.ROOT);
        for (String[] l : LOCALES) if (l[0].equals(code)) return code;
        // variantes regionales: pt-BR, zh-CN/TW, in-ID...
        if (code.startsWith("pt")) return "pt";
        if (code.startsWith("zh")) return "zh";
        if (code.startsWith("in") || code.startsWith("id")) return "in";
        return "en";
    }

    public static String current(Context c) {
        String s = c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("lang", "auto");
        return "auto".equals(s) ? detect(c) : s;
    }

    public static void set(Context c, String code) {
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("lang", code).apply();
        synchronized (CACHE) { CACHE.clear(); }
    }

    public static String label(Context c) {
        String cur = current(c);
        for (String[] l : LOCALES) if (l[0].equals(cur)) return l[1];
        return cur;
    }

    private static JSONObject load(Context c, String code) {
        synchronized (CACHE) {
            JSONObject cached = CACHE.get(code);
            if (cached != null) return cached;
            try {
                InputStream is = c.getAssets().open("i18n/" + code + ".json");
                byte[] buf = new byte[is.available()];
                int n = is.read(buf); is.close();
                JSONObject j = new JSONObject(new String(buf, 0, Math.max(0, n), "UTF-8"));
                CACHE.put(code, j);
                return j;
            } catch (Throwable t) {
                CACHE.put(code, new JSONObject());
                return CACHE.get(code);
            }
        }
    }

    /** Traduce una frase canonica: idioma actual → ingles → original. */
    public static String t(Context c, String key) {
        try {
            String v = load(c, current(c)).optString(key, null);
            if (v != null && !v.isEmpty()) return v;
            String e = load(c, "en").optString(key, null);
            return e != null && !e.isEmpty() ? e : key;
        } catch (Throwable t) { return key; }
    }
}
