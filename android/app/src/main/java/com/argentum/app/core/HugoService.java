package com.argentum.app.core;

import android.view.animation.OvershootInterpolator;
import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.ArgentumApp;
import com.argentum.app.R;
import com.argentum.app.db.ArgentumDb;
import com.argentum.app.ui.MainActivity;
import com.argentum.app.ui.Ui;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Hugo en vivo + panel de borde deslizable (barra fina en el extremo, se abre al deslizar hacia adentro). */
public class HugoService extends Service {
    private static final int NOTIF_ID = 43;
    private static final String PREF = "argentum_edge";
    private static final String HPREF = "argentum_hugo_on";

    private WindowManager wm;
    private View handle;
    private LinearLayout panel;
    private WindowManager.LayoutParams handleLp, panelLp;
    private TextView status, logView;
    private boolean expanded = false, right = true;
    private float downX = 0, downY = 0, downParamY = 0;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ExecutorService worker;
    private int ticks = 0;
    private String actionLog = "";

    public static boolean enabled(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("on", false); }
    public static void setEnabled(Context c, boolean on) { c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply(); }
    public static boolean rightSide(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("right", true); }
    public static void setSide(Context c, boolean right) { c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("right", right).apply(); }
    public static boolean monitoring(Context c) { return c.getSharedPreferences(HPREF, Context.MODE_PRIVATE).getBoolean("on", true); }
    public static void setMonitoring(Context c, boolean on) { c.getSharedPreferences(HPREF, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply(); }
    public static void start(Context c) { c.startForegroundService(new Intent(c, HugoService.class)); }
    public static void stop(Context c) { c.stopService(new Intent(c, HugoService.class)); }
    public static boolean canDraw(Context c) { return Settings.canDrawOverlays(c); }

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (worker != null && !worker.isShutdown()) worker.execute(HugoService.this::tick);
            ui.postDelayed(this, 2000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        worker = Executors.newSingleThreadExecutor();
        right = rightSide(this);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(NOTIF_ID, notification());
        if (canDraw(this) && enabled(this)) ui.post(this::addHandle);
        else removeHandle();
        ui.removeCallbacks(poll); ui.post(poll);
        return START_STICKY;
    }

    private Notification notification() {
        return new Notification.Builder(this, ArgentumApp.CH_MONITOR)
                .setSmallIcon(R.drawable.ic_argentum)
                .setContentTitle("Hugo · " + Lang.t(this, "Hugo esta vigilando"))
                .setContentText(Lang.t(this, "Desliza desde el borde") + " · ARGENTUM")
                .setOngoing(true).build();
    }

    // ---------------- overlay ----------------
    private void addHandle() {
        if (handle != null) return;
        right = rightSide(this);
        handle = new View(this);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Ui.ACCENT, Ui.ACCENT2, Ui.SOFT, Ui.ACCENT2, Ui.ACCENT});
        d.setCornerRadius(Ui.dp(this, 6));
        handle.setBackground(d);
        handle.setAlpha(0.85f);
        handleLp = baseLp(Ui.dp(this, 7), Ui.dp(this, 120));
        handleLp.y = getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("y", Ui.dp(this, 180));
        handleLp.x = 0;
        handle.setOnTouchListener(this::onHandleTouch);
        try { wm.addView(handle, handleLp); } catch (Throwable ignored) {}
        android.animation.ObjectAnimator glow = android.animation.ObjectAnimator.ofFloat(handle, "alpha", 0.55f, 1f);
        glow.setDuration(1800); glow.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        glow.setRepeatMode(android.animation.ValueAnimator.REVERSE); glow.start();
    }

    private WindowManager.LayoutParams baseLp(int w, int h) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT);
        lp.gravity = (right ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP;
        return lp;
    }

    private boolean onHandleTouch(View v, MotionEvent e) {
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX(); downY = e.getRawY(); downParamY = handleLp.y; return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getRawX() - downX;
                boolean inward = right ? dx < -Ui.dp(this, 36) : dx > Ui.dp(this, 36);
                if (inward && !expanded) { expand(); return true; }
                handleLp.y = (int) Math.max(0, Math.min(getResources().getDisplayMetrics().heightPixels - Ui.dp(this, 130), downParamY + e.getRawY() - downY));
                try { wm.updateViewLayout(handle, handleLp); } catch (Throwable ignored) {}
                return true;
            case MotionEvent.ACTION_UP:
                getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("y", handleLp.y).apply();
                v.animate().scaleX(1.12f).scaleY(1.12f).setDuration(90).withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(160).start()).start();
                return true;
            default: return false;
        }
    }

    private void expand() {
        if (panel != null) return;
        expanded = true;
        if (handle != null) handle.animate().alpha(0.25f).setDuration(200).start();
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        GradientDrawable bg = Ui.round(Color.parseColor("#E6141419"), 10);
        bg.setStroke(Ui.dp(this, 1), Ui.ACCENT2);
        panel.setBackground(bg);
        panelLp = baseLp(Ui.dp(this, 300), WindowManager.LayoutParams.WRAP_CONTENT);
        panelLp.y = Math.max(Ui.dp(this, 20), handleLp.y - Ui.dp(this, 40));

        panel.addView(Ui.text(this, "Hugo · ARGENTUM", 20, Ui.SOFT, true));
        panel.addView(Ui.text(this, Lang.t(this, "Desliza desde el borde"), 12, Ui.INK3, false));
        status = Ui.text(this, Lang.t(this, "Hugo esta vigilando"), 14, Ui.INK, true);
        status.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
        panel.addView(status);
        logView = Ui.text(this, "", 12, Ui.OK, false);
        logView.setMaxLines(4);
        panel.addView(logView);

        panel.addView(Ui.text(this, Lang.t(this, "Juegos"), 14, Ui.SOFT, true));
        LinearLayout shortcuts = Ui.row(this);
        ArgentumDb db = ArgentumDb.get(this);
        List<ArgentumDb.Game> games = db.games();
        for (int i = 0; i < Math.min(3, games.size()); i++) {
            final ArgentumDb.Game g = games.get(i);
            TextView t = Ui.text(this, g.name, 12, Ui.INK, true);
            t.setBackground(Ui.round(Ui.FAINT, 6));
            t.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
            t.setMaxLines(1); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            t.setOnClickListener(v -> openGame(g));
            shortcuts.addView(t);
        }
        panel.addView(shortcuts);

        String[] labels = {Lang.t(this, "Optimizar ya"), Lang.t(this, "Captura"), Lang.t(this, "Ping"),
                Lang.t(this, "No molestar"), Lang.t(this, "Restaurar sistema"), Lang.t(this, "Idioma"),
                "ARGENTUM", Lang.t(this, "Cerrar")};
        View.OnClickListener[] acts = {
            v -> work(() -> Optimizer.optimize(this)), v -> work(() -> Capture.take(this)),
            v -> work(() -> "Ping: " + HugoBrain.ping() + " ms"),
            v -> work(() -> Optimizer.applyTweak(this, "dnd", true)),
            v -> work(() -> Optimizer.restore(this)),
            v -> cycleLanguage(),
            v -> { Intent i = new Intent(this, MainActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); collapse(); },
            v -> collapse()
        };
        for (int i = 0; i < labels.length; i += 2) {
            LinearLayout row = Ui.row(this);
            for (int j = 0; j < 2 && i + j < labels.length; j++) {
                android.widget.Button b = Ui.button(this, labels[i + j], i + j == 0, acts[i + j]);
                b.setTextSize(12f);
                b.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(b);
            }
            panel.addView(row);
        }
        panel.addView(Ui.switchLine(this, Lang.t(this, "Vigilancia en vivo"), "Hugo", monitoring(this), (b, on) -> {
            setMonitoring(this, on); pushLog(on ? "Hugo: monitorización activada" : "Hugo: monitorización en pausa");
        }));

        panel.setAlpha(0f);
        panel.setTranslationX(right ? Ui.dp(this, 300) : -Ui.dp(this, 300));
        try { wm.addView(panel, panelLp); } catch (Throwable ignored) { panel = null; return; }
        panel.animate().alpha(1f).translationX(0f).setDuration(380).setInterpolator(new OvershootInterpolator(1.1f)).start();
        for (int i = 0; i < panel.getChildCount(); i++) {
            View child = panel.getChildAt(i);
            child.setAlpha(0f); child.setTranslationY(Ui.dp(this, 12));
            child.animate().alpha(1f).translationY(0f).setStartDelay(30L * i).setDuration(280).start();
        }
    }

    private void collapse() {
        if (panel == null) return;
        final LinearLayout p = panel;
        panel = null; expanded = false;
        p.animate().alpha(0f).translationX(right ? Ui.dp(this, 300) : -Ui.dp(this, 300)).setDuration(260)
                .withEndAction(() -> { try { wm.removeView(p); } catch (Throwable ignored) {} }).start();
        if (handle != null) handle.animate().alpha(0.85f).setDuration(220).start();
    }

    private void cycleLanguage() {
        String[][] l = Lang.LOCALES;
        int idx = 0;
        String cur = getSharedPreferences("argentum_lang", Context.MODE_PRIVATE).getString("lang", "auto");
        for (int i = 0; i < l.length; i++) if (l[i][0].equals(cur)) idx = i;
        Lang.set(this, l[(idx + 1) % l.length][0]);
        final String msg = Lang.t(this, "Idioma") + ": " + Lang.label(this);
        collapse();
        ui.postDelayed(() -> { expand(); pushLog(msg); }, 280);
    }

    private void openGame(ArgentumDb.Game g) {
        Intent i = getPackageManager().getLaunchIntentForPackage(g.pkg);
        if (i == null) { pushLog(g.name + ": no instalado"); return; }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(i); collapse(); } catch (Throwable t) { pushLog("No se pudo abrir: " + t.getMessage()); }
    }

    private void removeHandle() {
        if (handle != null) { try { wm.removeView(handle); } catch (Throwable ignored) {} handle = null; }
        collapse();
    }

    // ---------------- Hugo en vivo ----------------
    private void tick() {
        if (!monitoring(this)) return;
        ticks++;
        String gamePkg = currentGamePkg();
        HugoBrain.Sample s = HugoBrain.sample(this, gamePkg);
        if (ticks % 5 == 0) s.ping = HugoBrain.ping();
        String decision = HugoBrain.decide(this, gamePkg, s);
        final String text = HugoBrain.statusText(this, s);
        final String act = decision == null ? "" : decision;
        ui.post(() -> {
            if (status != null) status.setText(text);
            if (!act.isEmpty()) pushLog(act);
        });
    }

    /** Paquete del juego en primer plano guardado por AutoDetectService / Launcher. */
    private String currentGamePkg() {
        String id = Launcher.activeGame(this);
        if (id.isEmpty()) id = getSharedPreferences("argentum_detect", Context.MODE_PRIVATE).getString("game", "");
        if (id.isEmpty()) return "";
        ArgentumDb.Game g = ArgentumDb.get(this).game(id);
        return g == null ? "" : g.pkg;
    }

    private void pushLog(String s) {
        actionLog = s + (actionLog.isEmpty() ? "" : "\n" + actionLog);
        if (actionLog.split("\n").length > 4) actionLog = String.join("\n", java.util.Arrays.copyOf(actionLog.split("\n"), 4));
        if (logView != null) logView.setText(actionLog);
    }

    private interface Job { String run(); }
    private void work(Job j) {
        worker.execute(() -> {
            String r;
            try { r = j.run(); } catch (Throwable t) { r = "ERROR: " + t; }
            final String out = r;
            ui.post(() -> pushLog(out.split("\n")[0]));
        });
    }

    @Override public void onDestroy() {
        ui.removeCallbacks(poll);
        removeHandle();
        if (worker != null) worker.shutdownNow();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
