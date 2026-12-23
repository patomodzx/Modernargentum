package com.argentum.app.core;

import android.app.Notification;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;

import com.argentum.app.ArgentumApp;
import com.argentum.app.R;
import com.argentum.app.db.ArgentumDb;

/** Detecta cuándo entras y sales de un juego. Trabaja fuera del hilo principal. */
public class AutoDetectService extends Service {
    private static final int ID = 42;
    private static final String PREF = "argentum_autodetect";
    /** Margen para responder un mensaje sin que se desmonte el perfil. */
    private static final long GRACE_MS = 12_000;
    private HandlerThread thread;
    private Handler handler;
    private long lastQuery;
    private String foreground = "";
    private long leftAt = 0;

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            boolean on = true;
            try {
                PowerManager pm = getSystemService(PowerManager.class);
                on = pm == null || pm.isInteractive();
                if (on) check();
            } catch (Throwable t) {
                android.util.Log.w("Argentum", "detección", t);
            }
            handler.postDelayed(this, on ? 1500 : 5000);
        }
    };

    public static boolean enabled(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("on", false); }
    public static void setEnabled(Context c, boolean on) { c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply(); }
    public static void start(Context c) { if (enabled(c)) c.startForegroundService(new Intent(c, AutoDetectService.class)); }
    public static void stop(Context c) { c.stopService(new Intent(c, AutoDetectService.class)); }

    @Override public void onCreate() {
        super.onCreate();
        thread = new HandlerThread("argentum-detect");
        thread.start();
        handler = new Handler(thread.getLooper());
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(ID, notification("Esperando a que abras un juego"));
        lastQuery = System.currentTimeMillis() - 3000;
        handler.removeCallbacks(poll);
        handler.post(poll);
        return START_STICKY;
    }

    private Notification notification(String text) {
        return new Notification.Builder(this, ArgentumApp.CH_MONITOR)
                .setSmallIcon(R.drawable.ic_argentum)
                .setContentTitle("ARGENTUM")
                .setContentText(text)
                .setOngoing(true)
                .build();
    }

    private void check() {
        if (!Optimizer.usageAccess(this)) return;
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        UsageEvents events = usm.queryEvents(lastQuery, now);
        lastQuery = now;
        UsageEvents.Event e = new UsageEvents.Event();
        while (events.hasNextEvent()) {
            events.getNextEvent(e);
            if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED && e.getPackageName() != null) foreground = e.getPackageName();
        }
        if (foreground.isEmpty()) return;

        ArgentumDb db = ArgentumDb.get(this);
        String activeId = GameSession.activeGame(this);
        ArgentumDb.Game active = activeId.isEmpty() ? null : db.game(activeId);
        ArgentumDb.Game now_ = null;
        for (ArgentumDb.Game g : db.games()) if (g.pkg.equals(foreground)) { now_ = g; break; }

        if (now_ != null) {
            leftAt = 0;
            if (active == null || !active.id.equals(now_.id)) {
                String log = GameSession.start(this, now_.id);
                notifyText(now_.name + " · " + log.split("\n")[0]);
                if (HugoService.enabled(this) && HugoService.canDraw(this)) HugoService.start(this);
            }
        } else if (active != null) {
            if (leftAt == 0) leftAt = SystemClock.elapsedRealtime();
            else if (SystemClock.elapsedRealtime() - leftAt > GRACE_MS) {
                leftAt = 0;
                notifyText(active.name + " · " + GameSession.end(this).split("\n")[0]);
            }
        }
    }

    private void notifyText(String t) { getSystemService(android.app.NotificationManager.class).notify(ID, notification(t)); }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        handler.post(() -> { if (!GameSession.activeGame(this).isEmpty()) GameSession.end(this); });
        thread.quitSafely();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
