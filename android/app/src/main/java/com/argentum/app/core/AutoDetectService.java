package com.argentum.app.core;

import android.app.Notification;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import com.argentum.app.ArgentumApp;
import com.argentum.app.R;
import com.argentum.app.db.ArgentumDb;

/** Detecta juegos abiertos desde cualquier lugar y aplica su perfil con Shizuku. */
public class AutoDetectService extends Service {
    private static final int ID = 42;
    private static final String PREF = "argentum_autodetect";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastQuery;
    private String active = "";
    private final Runnable poll = new Runnable() {
        @Override public void run() {
            check();
            handler.postDelayed(this, 1500);
        }
    };

    public static boolean enabled(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("on", false); }
    public static void setEnabled(Context c, boolean on) { c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply(); }
    public static void start(Context c) { if (enabled(c)) c.startForegroundService(new Intent(c, AutoDetectService.class)); }
    public static void stop(Context c) { c.stopService(new Intent(c, AutoDetectService.class)); }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(ID, notification());
        lastQuery = System.currentTimeMillis() - 2000;
        handler.removeCallbacks(poll); handler.post(poll);
        return START_STICKY;
    }

    private Notification notification() {
        return new Notification.Builder(this, ArgentumApp.CH_MONITOR)
                .setSmallIcon(R.drawable.ic_argentum)
                .setContentTitle("ARGENTUM · Deteccion automatica")
                .setContentText("Vigilando juegos abiertos para aplicar su perfil")
                .setOngoing(true)
                .build();
    }

    private void check() {
        if (!Optimizer.usageAccess(this)) return;
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        if (usm == null) return;
        long now = System.currentTimeMillis();
        UsageEvents events = usm.queryEvents(lastQuery, now);
        lastQuery = now;
        UsageEvents.Event e = new UsageEvents.Event();
        ArgentumDb db = ArgentumDb.get(this);
        while (events.hasNextEvent()) {
            events.getNextEvent(e);
            String pkg = e.getPackageName();
            if (pkg == null) continue;
            ArgentumDb.Game g = findGame(db, pkg);
            if (g == null) continue;
            if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND && !active.equals(pkg)) {
                active = pkg;
                getSharedPreferences("argentum_detect", Context.MODE_PRIVATE).edit().putString("game", g.id).apply();
                String log = Optimizer.applyProfile(this, AiCopilot.runtime(this, g.id));
                Notify.monitor(this, g.name + ": perfil aplicado. " + log.replace('\n', ' '));
            } else if (e.getEventType() == UsageEvents.Event.MOVE_TO_BACKGROUND && active.equals(pkg)) {
                active = "";
                getSharedPreferences("argentum_detect", Context.MODE_PRIVATE).edit().remove("game").apply();
                Optimizer.restore(this);
                Notify.monitor(this, g.name + ": ajustes restaurados al salir.");
            }
        }
    }

    private ArgentumDb.Game findGame(ArgentumDb db, String pkg) {
        for (ArgentumDb.Game g : db.games()) if (g.pkg.equals(pkg)) return g;
        return null;
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(poll);
        if (!active.isEmpty()) Optimizer.restore(this);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
