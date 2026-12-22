package com.argentum.app.core;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.view.Choreographer;

import com.argentum.app.db.ArgentumDb;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Mide FPS reales, 1% low, tirones y temperatura usando Choreographer + BatteryManager. */
public final class SessionMeter implements Choreographer.FrameCallback {
    private final Choreographer ch = Choreographer.getInstance();
    private final long start;
    private long last = 0;
    private boolean running = true;
    private final List<Long> frames = new ArrayList<>();
    private final Context ctx;

    public SessionMeter(Context c) { ctx = c.getApplicationContext(); start = System.nanoTime(); ch.postFrameCallback(this); }

    @Override public void doFrame(long frameTimeNanos) {
        if (!running) return;
        if (last > 0) frames.add(frameTimeNanos - last);
        last = frameTimeNanos;
        ch.postFrameCallback(this);
    }

    public void stop() { running = false; ch.removeFrameCallback(this); }

    public float currentFps() {
        int n = Math.min(30, frames.size());
        if (n == 0) return 0;
        long sum = 0;
        for (int i = frames.size() - n; i < frames.size(); i++) sum += frames.get(i);
        return (float) (n * 1_000_000_000L / Math.max(1, sum));
    }

    public ArgentumDb.Session result(String gameId, String fluidity, String aiMode, String tweak, int score) {
        ArgentumDb.Session s = new ArgentumDb.Session();
        s.gameId = gameId; s.fluidity = fluidity; s.aiMode = aiMode; s.tweak = tweak; s.score = score;
        s.duration = (int) ((System.nanoTime() - start) / 1_000_000_000L);
        int n = frames.size();
        if (n > 0) {
            long sum = 0; for (long f : frames) sum += f;
            s.avgFps = (float) (n * 1_000_000_000L / Math.max(1, sum));
            List<Long> sorted = new ArrayList<>(frames);
            Collections.sort(sorted, Collections.reverseOrder());
            int k = Math.max(5, (int) Math.ceil(n * 0.01));
            long worst = 0; for (int i = 0; i < Math.min(k, n); i++) worst += sorted.get(i);
            s.low1 = (float) (Math.min(k, n) * 1_000_000_000L / Math.max(1, worst));
            List<Long> asc = new ArrayList<>(frames); Collections.sort(asc);
            long med = asc.get(n / 2);
            for (long f : frames) if (f > med * 1.8) s.jank++;
        }
        Intent battery = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        s.heat = battery == null ? 0 : battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 350) / 10f;
        s.ts = System.currentTimeMillis();
        return s;
    }
}
