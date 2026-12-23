package com.argentum.app.db;

import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Persistencia real de ARGENTUM: juegos, perfiles, partidas, memoria de IA, tweaks y eventos. */
public final class ArgentumDb {
    static final int DB_VERSION = 2;
    private static ArgentumDb INSTANCE;
    private final Helper helper;

    public static class Game {
        public String id, name, pkg, genre, color; public int custom;
    }
    public static class Config {
        public String gameId, fluidity = "off", aiMode = "off", mode = "auto", renderer = "default", plugins = "";
        public int dpi, fpsCap, resScale = 100, fixedRes = 1;
    }
    public static class Session {
        public String gameId, fluidity, aiMode, tweak; public float avgFps, low1, heat;
        public int jank, duration, score; public long ts;
    }
    public static class Stats { public float avgFps, low1; public int jank, count; }
    public static class Memory { public String gameId, best = "", note = ""; public float bestScore; public int attempts; }
    public static class Event { public String title, body; public long ts; }

    private static final String[] SEED = {
        "freefire|Free Fire|com.dts.freefireth|fps|#FF7A18",
        "freefiremax|Free Fire MAX|com.dts.freefiremax|fps|#FFB020",
        "codm|Call of Duty: Mobile|com.activision.callofduty.shooter|fps|#4ADE80",
        "pubg|PUBG Mobile|com.tencent.ig|battle|#F2C14E",
        "minecraft|Minecraft|com.mojang.minecraftpe|sandbox|#84CC16",
        "roblox|Roblox|com.roblox.client|sandbox|#F87171",
        "genshin|Genshin Impact|com.miHoYo.GenshinImpact|sandbox|#A78BFA",
        "brawl|Brawl Stars|com.supercell.brawlstars|moba|#22D3EE",
        "asphalt|Asphalt 9|com.gameloft.android.ANMP.GloftA9HM|racing|#06B6D4"
    };

    public static synchronized ArgentumDb get(Context c) {
        if (INSTANCE == null) INSTANCE = new ArgentumDb(c.getApplicationContext());
        return INSTANCE;
    }

    private ArgentumDb(Context c) {
        helper = new Helper(c);
        for (String s : SEED) {
            String[] p = s.split("\\|");
            addGame(p[0], p[1], p[2], p[3], p[4], 0);
        }
    }

    private SQLiteDatabase r() { return helper.getReadableDatabase(); }
    private SQLiteDatabase w() { return helper.getWritableDatabase(); }

    private static class Helper extends SQLiteOpenHelper {
        Helper(Context c) { super(c, "argentum.db", null, DB_VERSION); }
        @Override public void onCreate(SQLiteDatabase d) {
            d.execSQL("CREATE TABLE IF NOT EXISTS games (id TEXT PRIMARY KEY, name TEXT, pkg TEXT, genre TEXT, color TEXT, custom INTEGER DEFAULT 0)");
            d.execSQL("CREATE TABLE IF NOT EXISTS configs (game_id TEXT PRIMARY KEY, fluidity TEXT, ai_mode TEXT, mode TEXT, renderer TEXT, plugins TEXT, dpi INTEGER, fps_cap INTEGER, res_scale INTEGER, fixed_res INTEGER)");
            d.execSQL("CREATE TABLE IF NOT EXISTS sessions (id INTEGER PRIMARY KEY AUTOINCREMENT, game_id TEXT, fluidity TEXT, ai_mode TEXT, tweak TEXT, avg_fps REAL, low1 REAL, jank INTEGER, duration INTEGER, score INTEGER, heat REAL, ts INTEGER)");
            d.execSQL("CREATE TABLE IF NOT EXISTS memory (game_id TEXT PRIMARY KEY, best TEXT, best_score REAL, attempts INTEGER, note TEXT)");
            d.execSQL("CREATE TABLE IF NOT EXISTS tweaks (key TEXT PRIMARY KEY, enabled INTEGER)");
            d.execSQL("CREATE TABLE IF NOT EXISTS events (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, body TEXT, ts INTEGER)");
            d.execSQL("CREATE TABLE IF NOT EXISTS hugo (id INTEGER PRIMARY KEY AUTOINCREMENT, action TEXT, detail TEXT, ts INTEGER)");
        }
        @Override public void onUpgrade(SQLiteDatabase d, int o, int n) {
            onCreate(d); // crea lo que falte (p. ej. "hugo" en instalaciones antiguas)
            if (o < 2) {
                // El valor por defecto antiguo (80%) reducía la resolución al abrir cualquier juego.
                d.execSQL("UPDATE configs SET res_scale=100 WHERE res_scale=80 AND fixed_res=1");
            }
        }
    }

    // ---------- juegos ----------
    public void addGame(String id, String name, String pkg, String genre, String color, int custom) {
        ContentValues v = new ContentValues();
        v.put("id", id); v.put("name", name); v.put("pkg", pkg); v.put("genre", genre); v.put("color", color); v.put("custom", custom);
        w().insertWithOnConflict("games", null, v, SQLiteDatabase.CONFLICT_IGNORE);
        ContentValues c = new ContentValues();
        c.put("game_id", id); c.put("fluidity", "off"); c.put("ai_mode", "off"); c.put("mode", "auto");
        c.put("renderer", "default"); c.put("plugins", ""); c.put("dpi", 0); c.put("fps_cap", 0);
        c.put("res_scale", 100); c.put("fixed_res", 1);
        w().insertWithOnConflict("configs", null, c, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public void removeGame(String id) {
        w().delete("games", "id=? AND custom>0", new String[]{id});
        w().delete("configs", "game_id=?", new String[]{id});
        w().delete("sessions", "game_id=?", new String[]{id});
        w().delete("memory", "game_id=?", new String[]{id});
    }

    public List<Game> games() {
        List<Game> out = new ArrayList<>();
        Cursor c = r().rawQuery("SELECT id,name,pkg,genre,color,custom FROM games ORDER BY custom DESC, name", null);
        while (c.moveToNext()) {
            Game g = new Game();
            g.id = c.getString(0); g.name = c.getString(1); g.pkg = c.getString(2);
            g.genre = c.getString(3); g.color = c.getString(4); g.custom = c.getInt(5);
            out.add(g);
        }
        c.close();
        return out;
    }

    public Game game(String id) {
        for (Game g : games()) if (g.id.equals(id)) return g;
        return null;
    }

    public boolean launchable(Context ctx, String pkg) {
        try { return ctx.getPackageManager().getLaunchIntentForPackage(pkg) != null; } catch (Throwable t) { return false; }
    }

    /** Descubre juegos realmente instalados (ApplicationInfo.CATEGORY_GAME). */
    public int scanInstalledGames(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        int added = 0;
        for (ApplicationInfo a : apps) {
            if (a.category == ApplicationInfo.CATEGORY_GAME && pm.getLaunchIntentForPackage(a.packageName) != null) {
                String id = "sys-" + a.packageName;
                boolean exists = false;
                for (Game g : games()) if (g.id.equals(id)) { exists = true; break; }
                if (!exists) {
                    CharSequence label = a.loadLabel(pm);
                    addGame(id, label == null ? a.packageName : label.toString(), a.packageName, "fps", "#A855F7", 1);
                    added++;
                }
            }
        }
        return added;
    }

    public void setGenre(String id, String genre) {
        ContentValues v = new ContentValues(); v.put("genre", genre);
        w().update("games", v, "id=?", new String[]{id});
    }

    // ---------- configuracion ----------
    public Config config(String id) {
        Config c = new Config(); c.gameId = id;
        Cursor q = r().rawQuery("SELECT fluidity,ai_mode,mode,renderer,plugins,dpi,fps_cap,res_scale,fixed_res FROM configs WHERE game_id=?", new String[]{id});
        if (q.moveToFirst()) {
            c.fluidity = q.getString(0); c.aiMode = q.getString(1); c.mode = q.getString(2);
            c.renderer = q.getString(3); c.plugins = q.getString(4) == null ? "" : q.getString(4);
            c.dpi = q.getInt(5); c.fpsCap = q.getInt(6); c.resScale = q.getInt(7); c.fixedRes = q.getInt(8);
        }
        q.close();
        return c;
    }

    public void set(String gameId, String field, Object value) {
        ContentValues v = new ContentValues();
        if (value instanceof Integer) v.put(field, (Integer) value);
        else if (value instanceof Float) v.put(field, (Float) value);
        else v.put(field, String.valueOf(value));
        w().update("configs", v, "game_id=?", new String[]{gameId});
    }

    public void setConfig(Config c) {
        ContentValues v = new ContentValues();
        v.put("fluidity", c.fluidity); v.put("ai_mode", c.aiMode); v.put("mode", c.mode);
        v.put("renderer", c.renderer); v.put("plugins", c.plugins); v.put("dpi", c.dpi);
        v.put("fps_cap", c.fpsCap); v.put("res_scale", c.resScale); v.put("fixed_res", c.fixedRes);
        w().update("configs", v, "game_id=?", new String[]{c.gameId});
    }

    // ---------- partidas e IA ----------
    public void addSession(Session s) {
        ContentValues v = new ContentValues();
        v.put("game_id", s.gameId); v.put("fluidity", s.fluidity); v.put("ai_mode", s.aiMode); v.put("tweak", s.tweak);
        v.put("avg_fps", s.avgFps); v.put("low1", s.low1); v.put("jank", s.jank); v.put("duration", s.duration);
        v.put("score", s.score); v.put("heat", s.heat); v.put("ts", System.currentTimeMillis());
        w().insert("sessions", null, v);
    }

    public Stats stats(String gameId) {
        Stats s = new Stats();
        Cursor c = r().rawQuery("SELECT AVG(avg_fps),AVG(low1),SUM(jank),COUNT(*) FROM sessions WHERE game_id=?", new String[]{gameId});
        if (c.moveToFirst() && c.getInt(3) > 0) {
            s.avgFps = c.getFloat(0); s.low1 = c.getFloat(1); s.jank = c.getInt(2); s.count = c.getInt(3);
        }
        c.close();
        return s;
    }

    public List<Session> sessions(String gameId, int limit) {
        List<Session> out = new ArrayList<>();
        Cursor c = r().rawQuery("SELECT game_id,fluidity,ai_mode,tweak,avg_fps,low1,jank,duration,score,heat,ts FROM sessions WHERE game_id=? ORDER BY id DESC LIMIT " + limit, new String[]{gameId});
        while (c.moveToNext()) {
            Session s = new Session();
            s.gameId = c.getString(0); s.fluidity = c.getString(1); s.aiMode = c.getString(2); s.tweak = c.getString(3);
            s.avgFps = c.getFloat(4); s.low1 = c.getFloat(5); s.jank = c.getInt(6); s.duration = c.getInt(7);
            s.score = c.getInt(8); s.heat = c.getFloat(9); s.ts = c.getLong(10);
            out.add(s);
        }
        c.close();
        return out;
    }

    public Memory memory(String gameId) {
        Memory m = new Memory(); m.gameId = gameId;
        Cursor c = r().rawQuery("SELECT best,best_score,attempts,note FROM memory WHERE game_id=?", new String[]{gameId});
        if (c.moveToFirst()) {
            m.best = c.getString(0) == null ? "" : c.getString(0); m.bestScore = c.getFloat(1);
            m.attempts = c.getInt(2); m.note = c.getString(3) == null ? "" : c.getString(3);
        }
        c.close();
        return m;
    }

    public void saveMemory(Memory m) {
        ContentValues v = new ContentValues();
        v.put("game_id", m.gameId); v.put("best", m.best); v.put("best_score", m.bestScore);
        v.put("attempts", m.attempts); v.put("note", m.note);
        w().insertWithOnConflict("memory", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void resetLearning(String gameId) {
        w().delete("memory", "game_id=?", new String[]{gameId});
        w().delete("sessions", "game_id=?", new String[]{gameId});
    }

    // ---------- tweaks y eventos ----------
    public boolean tweak(String key) {
        Cursor c = r().rawQuery("SELECT enabled FROM tweaks WHERE key=?", new String[]{key});
        boolean on = false;
        if (c.moveToFirst()) on = c.getInt(0) == 1;
        c.close();
        return on;
    }

    public void setTweak(String key, boolean on) {
        ContentValues v = new ContentValues(); v.put("key", key); v.put("enabled", on ? 1 : 0);
        w().insertWithOnConflict("tweaks", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void addEvent(String title, String body) {
        ContentValues v = new ContentValues(); v.put("title", title); v.put("body", body); v.put("ts", System.currentTimeMillis());
        w().insert("events", null, v);
        w().execSQL("DELETE FROM events WHERE id NOT IN (SELECT id FROM events ORDER BY id DESC LIMIT 40)");
    }

    public List<Event> events() {
        List<Event> out = new ArrayList<>();
        Cursor c = r().rawQuery("SELECT title,body,ts FROM events ORDER BY id DESC LIMIT 12", null);
        while (c.moveToNext()) { Event e = new Event(); e.title = c.getString(0); e.body = c.getString(1); e.ts = c.getLong(2); out.add(e); }
        c.close();
        return out;
    }

    public void addHugo(String action, String detail) {
        ContentValues v = new ContentValues(); v.put("action", action); v.put("detail", detail); v.put("ts", System.currentTimeMillis());
        w().insert("hugo", null, v);
        w().execSQL("DELETE FROM hugo WHERE id NOT IN (SELECT id FROM hugo ORDER BY id DESC LIMIT 60)");
    }

    public List<String> hugoLog(int limit) {
        List<String> out = new ArrayList<>();
        Cursor c = r().rawQuery("SELECT action,detail,ts FROM hugo ORDER BY id DESC LIMIT " + limit, null);
        while (c.moveToNext()) out.add(c.getString(0) + ": " + c.getString(1));
        c.close();
        return out;
    }

    /** Reporte de sesion real: tiempo jugado, temperatura maxima y numero de partidas. */
    public String report(String gameId) {
        Cursor c = r().rawQuery("SELECT SUM(duration),MAX(heat),COUNT(*),AVG(avg_fps) FROM sessions WHERE game_id=?", new String[]{gameId});
        String out = "Sin partidas registradas";
        if (c.moveToFirst() && c.getInt(2) > 0) {
            int sec = c.getInt(0);
            out = sec / 60 + " min jugados · " + c.getInt(2) + " partidas · " + Math.round(c.getFloat(1)) + " °C max · " + Math.round(c.getFloat(3)) + " FPS medios";
        }
        c.close();
        return out;
    }

    // ---------- copia de seguridad ----------
    public String exportJson() {
        try {
            JSONObject root = new JSONObject();
            JSONArray g = new JSONArray();
            for (Game x : games()) {
                JSONObject o = new JSONObject();
                o.put("id", x.id); o.put("name", x.name); o.put("pkg", x.pkg); o.put("genre", x.genre);
                o.put("color", x.color); o.put("custom", x.custom);
                Config c = config(x.id);
                o.put("fluidity", c.fluidity); o.put("aiMode", c.aiMode); o.put("dpi", c.dpi);
                o.put("fpsCap", c.fpsCap); o.put("mode", c.mode); o.put("renderer", c.renderer);
                o.put("plugins", c.plugins); o.put("fixedRes", c.fixedRes); o.put("resScale", c.resScale);
                Memory m = memory(x.id);
                o.put("best", m.best); o.put("attempts", m.attempts); o.put("note", m.note);
                g.put(o);
            }
            root.put("app", "ARGENTUM"); root.put("version", 1642); root.put("games", g);
            return root.toString(2);
        } catch (Exception e) { return "{}"; }
    }

    public int importJson(String json) {
        int n = 0;
        try {
            JSONArray a = new JSONObject(json).getJSONArray("games");
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                String id = o.getString("id");
                addGame(id, o.getString("name"), o.getString("pkg"), o.optString("genre", "fps"), o.optString("color", "#A855F7"), o.optInt("custom", 1));
                Config c = config(id);
                c.fluidity = o.optString("fluidity", "off"); c.aiMode = o.optString("aiMode", "off");
                c.dpi = o.optInt("dpi", 0); c.fpsCap = o.optInt("fpsCap", 0); c.mode = o.optString("mode", "auto");
                c.renderer = o.optString("renderer", "default"); c.plugins = o.optString("plugins", "");
                c.fixedRes = o.optInt("fixedRes", 1); c.resScale = o.optInt("resScale", 80);
                setConfig(c);
                String best = o.optString("best", "");
                if (!best.isEmpty()) {
                    Memory m = memory(id); m.best = best; m.note = o.optString("note", ""); m.attempts = o.optInt("attempts", 1);
                    m.bestScore = 60; saveMemory(m);
                }
                n++;
            }
        } catch (Exception ignored) {}
        return n;
    }
}
