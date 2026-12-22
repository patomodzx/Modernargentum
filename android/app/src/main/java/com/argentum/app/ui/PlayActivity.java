package com.argentum.app.ui;

import com.argentum.app.core.Lang;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.core.AiCopilot;
import com.argentum.app.core.Launcher;
import com.argentum.app.core.Notify;
import com.argentum.app.core.SessionMeter;
import com.argentum.app.db.ArgentumDb;

import java.util.ArrayList;
import java.util.List;

/** Arena de practica nativa (Canvas). Mide FPS reales; Jugar abre el juego instalado. */
public class PlayActivity extends Activity implements ArenaView.Listener {
    private static final int ROUND_MS = 60000;
    private String gameId = "";
    private ArgentumDb.Config cfg;
    private String trial = null;
    private boolean undone = false;
    private SessionMeter meter;
    private ArenaView arena;
    private TextView hud;
    private boolean paused = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        gameId = getIntent().getStringExtra("game");
        if (gameId == null) gameId = "";
        ArgentumDb db = ArgentumDb.get(this);
        if (db.game(gameId) == null) { finish(); return; }
        cfg = AiCopilot.runtime(this, gameId);
        if ("learn".equals(cfg.aiMode)) trial = AiCopilot.nextTrial(this, gameId);

        FrameLayout root = new FrameLayout(this); root.setBackgroundColor(Ui.BG);
        arena = new ArenaView(this, this, trial != null);
        root.addView(arena, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        LinearLayout overlay = Ui.column(this, 16);
        hud = Ui.text(this, "FPS: midiendo…", 14, Ui.SOFT, true);
        overlay.addView(hud);
        LinearLayout buttons = Ui.row(this);
        buttons.addView(Ui.button(this, Lang.t(this,"Pausa"), false, v -> {
            paused = !paused; if (paused) arena.pause(); else arena.resume();
        }));
        buttons.addView(Ui.button(this, Lang.t(this,"Salir"), false, v -> finish()));
        buttons.addView(Ui.button(this, Lang.t(this,"Abrir juego real"), true, v -> { arena.stop(); Launcher.launch(this, gameId); finish(); }));
        overlay.addView(buttons);
        FrameLayout.LayoutParams op = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        root.addView(overlay, op);
        setContentView(root);
        meter = new SessionMeter(this);
    }

    @Override protected void onDestroy() {
        if (meter != null) meter.stop();
        if (arena != null) arena.stop();
        super.onDestroy();
    }

    @Override public void onFrame(String text) { if (hud != null) hud.setText(text); }

    @Override public void onUndo(String label) {
        undone = true;
        Ui.toast(this, label);
    }

    @Override public void onEnd(int score) {
        meter.stop();
        ArgentumDb.Session s = meter.result(gameId, cfg.fluidity, cfg.aiMode, undone ? null : trial, score);
        ArgentumDb.get(this).addSession(s);
        String learned = AiCopilot.learn(this, s);
        ArgentumDb.Game g = ArgentumDb.get(this).game(gameId);
        Notify.session(this, (g == null ? gameId : g.name) + ": " + Math.round(s.avgFps) + " FPS · 1% low " + Math.round(s.low1) + " · " + s.jank + " tirones");
        String msg = "Puntos: " + score + "\nFPS promedio: " + Math.round(s.avgFps) + "\n1% low: " + Math.round(s.low1)
                + "\nTirones: " + s.jank + "\nDuracion: " + s.duration + "s\nTemperatura: " + s.heat + " °C\n"
                + (learned == null ? (undone ? "La IA deshizo el cambio que bajo los FPS." : "Partida guardada.") : "Aprendido: " + learned);
        new android.app.AlertDialog.Builder(this).setTitle("Partida medida").setMessage(msg)
            .setPositiveButton("Otra partida", (d, w) -> { recreate(); })
            .setNegativeButton("Volver", (d, w) -> finish()).setCancelable(false).show();
    }
}

class ArenaView extends View {
    private static final int ROUND_MS = 60000;
    interface Listener { void onFrame(String text); void onUndo(String label); void onEnd(int score); }

    private static class Enemy { float x, y, r, vy, phase; }
    private static class Bullet { float x, y, vx, vy; }
    private static class Particle { float x, y, vx, vy, life; int color; }

    private final Listener listener;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Bullet> bullets = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final boolean learnTrial;
    private final long start = System.currentTimeMillis();
    private long last = 0, lastEmit = 0, fire = 0, spawn = 0;
    private float playerX = 0.5f, spawnRate = 1f, baseline = 0, badFor = 0;
    private int score = 0, lives = 3, combo = 0, level = 0;
    private boolean running = true, undone = false, finished = false;
    private int accent;

    ArenaView(Context c, Listener l, boolean learnTrial) {
        super(c); listener = l; this.learnTrial = learnTrial;
        accent = Color.parseColor("#A855F7");
    }

    void stop() { running = false; finished = true; }
    void pause() { running = false; }
    void resume() { if (finished) return; running = true; last = 0; postInvalidateOnAnimation(); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        playerX = Math.max(0.03f, Math.min(0.97f, e.getX() / Math.max(1, getWidth())));
        return true;
    }

    @Override protected void onDraw(Canvas cv) {
        if (!running) return;
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1_000_000_000f);
        last = now;
        update(dt, cv.getWidth(), cv.getHeight());
        draw(cv, cv.getWidth(), cv.getHeight());
        if (now - lastEmit > 250_000_000L) {
            lastEmit = now;
            listener.onFrame("FPS: " + Math.round(1f / Math.max(0.001f, dt)) + "  ·  Puntos: " + score + "  ·  Vidas: " + lives
                    + "  ·  " + Math.max(0, Math.round((ROUND_MS - (System.currentTimeMillis() - start)) / 1000f)) + "s"
                    + (undone ? "  ·  IA deshizo el cambio" : ""));
        }
        postInvalidateOnAnimation();
    }

    private void update(float dt, int w, int h) {
        float py = h - Ui.dp(getContext(), 70);
        float px = playerX * w;
        fire += dt; spawn += dt;
        if (fire >= 0.16f) {
            fire = 0;
            float vx = 0, best = Float.MAX_VALUE;
            for (Enemy e : enemies) {
                float dx = e.x - px;
                if (e.y < py && Math.abs(dx) < Ui.dp(getContext(), 80) && Math.abs(dx) < best) { best = Math.abs(dx); vx = dx; }
            }
            Bullet b = new Bullet(); b.x = px; b.y = py - 18; b.vx = Math.max(-260, Math.min(260, vx * 2.4f)); b.vy = -900; bullets.add(b);
        }
        float interval = 0.78f / spawnRate;
        if (spawn >= interval) {
            spawn = 0;
            Enemy e = new Enemy();
            e.x = Ui.dp(getContext(), 24) + (float) Math.random() * Math.max(1, w - Ui.dp(getContext(), 48));
            e.y = -20; e.r = Ui.dp(getContext(), 11) + (float) Math.random() * Ui.dp(getContext(), 8);
            e.vy = Ui.dp(getContext(), 70) + (float) Math.random() * Ui.dp(getContext(), 60);
            e.phase = (float) (Math.random() * 6);
            enemies.add(e);
        }
        for (Bullet b : bullets) { b.x += b.vx * dt; b.y += b.vy * dt; }
        for (Enemy e : enemies) { e.y += e.vy * dt; e.x += (float) Math.sin(System.currentTimeMillis() / 400f + e.phase) * 30 * dt; }
        int missed = 0;
        List<Enemy> keepE = new ArrayList<>();
        for (Enemy e : enemies) { if (e.y > py) missed++; else keepE.add(e); }
        enemies.clear(); enemies.addAll(keepE);
        if (missed > 0) { lives -= missed; if (lives <= 0) { finish(); return; } }
        List<Bullet> keepB = new ArrayList<>();
        for (Bullet b : bullets) {
            boolean hit = false;
            for (Enemy e : enemies) {
                float dx = b.x - e.x, dy = b.y - e.y;
                if (dx * dx + dy * dy < (e.r + 6) * (e.r + 6)) {
                    enemies.remove(e); hit = true; explode(e); score += Math.round(10 * (1 + combo * 0.1f)); combo++;
                    break;
                }
            }
            if (!hit && b.y > -50 && b.y < h + 20 && b.x > -20 && b.x < w + 20) keepB.add(b);
        }
        bullets.clear(); bullets.addAll(keepB);
        List<Particle> keepP = new ArrayList<>();
        for (Particle p : particles) { p.life -= dt; p.x += p.vx * dt; p.y += p.vy * dt; p.vy += 200 * dt; if (p.life > 0) keepP.add(p); }
        particles.clear(); particles.addAll(keepP);

        float fps = 1f / Math.max(0.001f, dt);
        if (baseline == 0 && System.currentTimeMillis() - start > 2500) baseline = fps;
        if (learnTrial && !undone && baseline > 0) {
            if (fps < baseline * 0.92f) badFor += dt; else badFor = Math.max(0, badFor - dt * 2);
            if (badFor > 1.5f) { undone = true; spawnRate = 1f; listener.onUndo("FPS cayeron mas de 8%: cambio deshecho"); }
        }
        if (baseline > 0 && fps < baseline * 0.85f && level < 3 && !undone) {
            level++; spawnRate = Math.max(0.5f, spawnRate * 0.8f);
        }
        if (System.currentTimeMillis() - start >= ROUND_MS) finish();
    }

    private void finish() {
        if (finished) return;
        finished = true; running = false;
        listener.onEnd(score);
    }

    private void explode(Enemy e) {
        for (int i = 0; i < 12; i++) {
            Particle p = new Particle();
            double a = Math.random() * Math.PI * 2; float sp = 80 + (float) Math.random() * 220;
            p.x = e.x; p.y = e.y; p.vx = (float) Math.cos(a) * sp; p.vy = (float) Math.sin(a) * sp;
            p.life = 0.4f + (float) Math.random() * 0.4f; p.color = accent;
            particles.add(p);
        }
    }

    private void draw(Canvas cv, int w, int h) {
        cv.drawColor(Color.parseColor("#08080B"));
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#241530"));
        cv.drawRect(0, h * 0.6f, w, h, paint);
        paint.setColor(Color.parseColor("#FFFFFF"));
        for (int i = 0; i < 50; i++) {
            float x = ((i * 73) % Math.max(1, w)); float y = ((i * 137 + (System.currentTimeMillis() / 60)) % Math.max(1, h));
            cv.drawRect(x, y, x + 2, y + 2, paint);
        }
        for (Particle p : particles) {
            paint.setColor(p.color); paint.setAlpha((int) (p.life * 255));
            cv.drawCircle(p.x, p.y, 3, paint);
        }
        paint.setAlpha(255);
        for (Enemy e : enemies) {
            paint.setColor(Color.parseColor("#D8B4FE")); paint.setAlpha(210);
            cv.drawCircle(e.x, e.y, e.r, paint);
            paint.setColor(Color.parseColor("#FB7185")); paint.setAlpha(90);
            cv.drawCircle(e.x, e.y, e.r * 1.6f, paint);
        }
        paint.setAlpha(255); paint.setColor(Color.WHITE);
        for (Bullet b : bullets) cv.drawRect(b.x - 2, b.y - 10, b.x + 2, b.y + 6, paint);
        float px = playerX * w, py = h - Ui.dp(getContext(), 70);
        paint.setColor(accent);
        cv.drawCircle(px, py, Ui.dp(getContext(), 14), paint);
        paint.setColor(Color.WHITE);
        cv.drawCircle(px, py, Ui.dp(getContext(), 6), paint);
    }
}
