package com.argentum.app.core;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import com.argentum.app.R;
import com.argentum.app.db.ArgentumDb;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Servicio en primer plano del motor táctil: pastilla flotante, botones de macro y pausa fuera de juegos. */
public class TouchEngineService extends Service implements TouchEngine.Listener {
    public static final String ACTION_START = "com.argentum.app.TOUCH_START";
    public static final String ACTION_STOP = "com.argentum.app.TOUCH_STOP";
    public static final String ACTION_KEEP = "com.argentum.app.TOUCH_KEEP";
    public static final String ACTION_RELOAD = "com.argentum.app.TOUCH_RELOAD";
    public static final String ACTION_RECORD = "com.argentum.app.TOUCH_RECORD";
    private static final String CHANNEL = "argentum_engine";
    private static final int ID = 77;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<View> overlays = new ArrayList<>();
    private final Map<String, AtomicBoolean> running = new HashMap<>();
    /** 0-2: macros por pasos. 3-5: un combo grabado (hasta 3 dedos). */
    private final boolean[] slotBusy = new boolean[4];
    private WindowManager wm;
    private boolean started = false, paused = false;
    private String foreground = "";
    private long lastQuery;

    public static void start(Context c, int testSeconds) {
        c.startForegroundService(new Intent(c, TouchEngineService.class).setAction(ACTION_START).putExtra("test", testSeconds));
    }

    public static void send(Context c, String action) {
        if (TouchEngine.running()) c.startService(new Intent(c, TouchEngineService.class).setAction(action));
    }

    public static void stop(Context c) {
        TouchEngine.stop();
        c.stopService(new Intent(c, TouchEngineService.class));
    }

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Motor táctil (sensibilidad y macros)", NotificationManager.IMPORTANCE_LOW));
    }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        startForeground(ID, notification());
        String action = i == null ? ACTION_STOP : i.getAction();
        if (ACTION_STOP.equals(action)) {
            stopSelf();
        } else if (ACTION_KEEP.equals(action)) {
            TouchEngine.keep();
        } else if (ACTION_RECORD.equals(action)) {
            if (TouchEngine.recording()) finishRecording(); else TouchEngine.startRecording();
            showOverlays();
        } else if (ACTION_RELOAD.equals(action)) {
            TouchEngine.configure(this);
            showOverlays();
        } else {
            TouchEngine.addListener(this);
            started = false;
            TouchEngine.start(this, i.getIntExtra("test", 0));
            ui.removeCallbacks(gameWatch);
            ui.postDelayed(gameWatch, 1500);
        }
        return START_NOT_STICKY; // nunca volver a capturar la pantalla sin que lo pida el usuario
    }

    private Notification notification() {
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, TouchEngineService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_argentum)
                .setContentTitle("ARGENTUM · motor táctil")
                .setContentText(TouchEngine.summary(TouchEngine.load(this)) + " · toca con 5 dedos para apagarlo")
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Detener", stop).build())
                .build();
    }

    @Override public void onEngine(TouchEngine.State state, String message) {
        if (state == TouchEngine.State.ACTIVE || state == TouchEngine.State.TESTING) {
            started = true;
            getSystemService(NotificationManager.class).notify(ID, notification());
            showOverlays();
        } else if (state == TouchEngine.State.OFF) {
            Toast.makeText(this, "ARGENTUM: " + message, Toast.LENGTH_LONG).show();
            stopSelf();
        }
    }

    private final Runnable gameWatch = new Runnable() {
        @Override public void run() {
            if (started && TouchEngine.load(TouchEngineService.this).onlyInGame) {
                String fg = currentForeground();
                boolean shouldPause = !fg.isEmpty() && !fg.equals(getPackageName()) && !gamePackages().contains(fg);
                if (shouldPause != paused) {
                    paused = shouldPause;
                    TouchEngine.send(paused ? "PAUSE" : "RESUME");
                }
            }
            ui.postDelayed(this, 1500);
        }
    };

    private String currentForeground() {
        try {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            long now = System.currentTimeMillis();
            UsageEvents ev = usm.queryEvents(lastQuery == 0 ? now - 60_000 : lastQuery, now);
            lastQuery = now;
            UsageEvents.Event e = new UsageEvents.Event();
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e);
                if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) foreground = e.getPackageName();
            }
        } catch (Throwable ignored) {
        }
        return foreground;
    }

    private Set<String> gamePackages() {
        Set<String> s = new HashSet<>();
        s.add(GraphicsEngine.FF);
        s.add(GraphicsEngine.FF_MAX);
        for (ArgentumDb.Game g : ArgentumDb.get(this).games()) s.add(g.pkg);
        return s;
    }

    /* ---------- superposiciones ---------- */

    private void removeOverlays() {
        for (View v : overlays) {
            try { wm.removeView(v); } catch (Throwable ignored) {}
        }
        overlays.clear();
    }

    private void showOverlays() {
        removeOverlays();
        if (!Settings.canDrawOverlays(this)) return;
        DisplayMetrics dm = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);

        boolean rec = TouchEngine.recording();
        TextView chip = pill(rec ? "GRABANDO · toca para guardar" : TouchEngine.summary(TouchEngine.load(this)) + "   ×", rec ? 0xF0B3122F : 0xE60B0A12, 0xFFFF3B5C);
        WindowManager.LayoutParams cp = params(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT);
        cp.x = dm.widthPixels / 2 - dp(80);
        cp.y = dp(6);
        draggable(chip, cp, () -> { if (TouchEngine.recording()) { finishRecording(); showOverlays(); } else stopSelf(); });
        add(chip, cp);

        for (Macro m : Macro.loadAll(this)) {
            if (!m.button || m.steps.isEmpty()) continue;
            TextView b = pill(m.name.length() > 2 ? m.name.substring(0, 2).toUpperCase() : m.name, 0x99140F24, 0xFFA855F7);
            b.setGravity(Gravity.CENTER);
            int size = dp(46);
            WindowManager.LayoutParams p = params(size, size);
            p.x = Math.round(m.bx * dm.widthPixels) - size / 2;
            p.y = Math.round(m.by * dm.heightPixels) - size / 2;
            bindMacroButton(b, m);
            add(b, p);
        }
    }

    private void finishRecording() {
        List<float[]> track = TouchEngine.stopRecording();
        if (track.isEmpty()) { Toast.makeText(this, "No se grabó ningún toque", Toast.LENGTH_SHORT).show(); return; }
        List<Macro> all = Macro.loadAll(this);
        Macro m = new Macro();
        m.name = "C" + (all.size() + 1);
        Macro.Step st = new Macro.Step();
        st.type = Macro.TRACK;
        st.track.addAll(track);
        m.steps.add(st);
        m.by = Math.min(0.85f, 0.25f + 0.14f * (all.size() % 5));
        all.add(m);
        Macro.saveAll(this, all);
        Toast.makeText(this, "Combo guardado: " + st.describe(), Toast.LENGTH_SHORT).show();
    }

    private void bindMacroButton(TextView b, Macro m) {
        if (m.mode == Macro.HOLD) {
            b.setOnTouchListener((v, e) -> {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { v.setPressed(true); v.setAlpha(1f); startMacro(m); }
                else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    v.setPressed(false);
                    stopMacro(m);
                }
                return true;
            });
        } else {
            b.setOnClickListener(v -> {
                AtomicBoolean r = running.get(m.id);
                if (r != null && r.get()) stopMacro(m);
                else startMacro(m);
            });
        }
    }

    private synchronized int takeSlot(boolean recorded) {
        if (recorded) { if (slotBusy[3]) return -1; slotBusy[3] = true; return 3; }
        for (int i = 0; i < 3; i++) if (!slotBusy[i]) { slotBusy[i] = true; return i; }
        return -1;
    }

    private synchronized void freeSlot(int i) { slotBusy[i] = false; }

    private void startMacro(Macro m) {
        AtomicBoolean current = running.get(m.id);
        if (current != null && current.get()) return;
        int slot = takeSlot(m.recorded());
        if (slot < 0) return;
        AtomicBoolean flag = new AtomicBoolean(true);
        running.put(m.id, flag);
        new Thread(() -> {
            try {
                m.play(TouchEngine.sink(), slot, () -> flag.get() && TouchEngine.running());
            } catch (InterruptedException ignored) {
            } finally {
                flag.set(false);
                freeSlot(slot);
            }
        }, "macro-" + m.id).start();
    }

    private void stopMacro(Macro m) {
        AtomicBoolean r = running.get(m.id);
        if (r != null) r.set(false);
    }

    private TextView pill(String text, int bg, int stroke) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(0xFFF4F2F8);
        t.setTextSize(12);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(30));
        d.setStroke(dp(1), stroke);
        t.setBackground(d);
        t.setPadding(dp(12), dp(6), dp(12), dp(6));
        return t;
    }

    private WindowManager.LayoutParams params(int w, int h) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        return p;
    }

    private void draggable(View v, WindowManager.LayoutParams p, Runnable onTap) {
        final float[] start = new float[4];
        v.setOnTouchListener((view, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                start[0] = e.getRawX(); start[1] = e.getRawY(); start[2] = p.x; start[3] = p.y;
            } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                p.x = Math.round(start[2] + e.getRawX() - start[0]);
                p.y = Math.round(start[3] + e.getRawY() - start[1]);
                try { wm.updateViewLayout(view, p); } catch (Throwable ignored) {}
            } else if (e.getActionMasked() == MotionEvent.ACTION_UP
                    && Math.hypot(e.getRawX() - start[0], e.getRawY() - start[1]) < dp(10)) {
                onTap.run();
            }
            return true;
        });
    }

    private void add(View v, WindowManager.LayoutParams p) {
        try {
            wm.addView(v, p);
            overlays.add(v);
        } catch (Throwable ignored) {
        }
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (started) {
            TouchEngine.configure(this);
            showOverlays();
        }
    }

    @Override public void onDestroy() {
        TouchEngine.removeListener(this);
        ui.removeCallbacksAndMessages(null);
        for (AtomicBoolean b : running.values()) b.set(false);
        removeOverlays();
        TouchEngine.stop();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
