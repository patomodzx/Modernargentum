package com.argentum.app.core;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.ArgentumApp;
import com.argentum.app.R;
import com.argentum.app.db.ArgentumDb;
import com.argentum.app.ui.AlbumActivity;
import com.argentum.app.ui.AxManagerActivity;
import com.argentum.app.ui.PersonalizeActivity;
import com.argentum.app.ui.Ui;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Panel Flotante Gamer X-Neo Glass + Hugo en vivo:
 * - Barra de borde deslizable con tema Liquid Glass / Cryo / Diablo
 * - Pildora FPS flotante arrastrable (verde/amarillo/rojo) con cronometro de partida
 * - Filtro visual Hunt Mode no bloqueante (Night Vision / Eagle Eye / Cyberpunk / Dimmer)
 * - 4 Modos (Eco / Balance / Cryo / Diablo)
 * - Mira flotante personalizable (Crosshair)
 * - Controles de musica multimedia (Prev / Play-Pause / Next)
 * - Captura screencap, Limpieza RAM/Cache, Ping, Plantillas, AX Manager e Idioma
 */
public class HugoService extends Service {
    private static final int NOTIF_ID = 43;
    private static final String PREF = "argentum_edge";
    private static final String HPREF = "argentum_hugo_on";

    private WindowManager wm;
    private View handle;
    private View crosshairView;
    private View lensView;
    private TextView fpsPill;
    private LinearLayout panel;
    private WindowManager.LayoutParams handleLp, panelLp, pillLp;
    private TextView status, logView, timerView;
    private boolean expanded = false, right = true, crosshairOn = false;
    private String activeMode = "balance";
    private float downX = 0, downY = 0, downParamY = 0;
    private float pillDownX = 0, pillDownY = 0;
    private int pillStartX = 0, pillStartY = 0;
    private long sessionStartMs = SystemClock.elapsedRealtime();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ExecutorService worker;
    private int ticks = 0;
    private String actionLog = "";

    public static boolean enabled(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("on", false); }
    public static void setEnabled(Context c, boolean on) { c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply(); }
    public static boolean pillEnabled(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("pill", true); }
    public static void setPillEnabled(Context c, boolean on) { c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("pill", on).apply(); }
    public static boolean rightSide(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("right", true); }
    public static void setSide(Context c, boolean right) { c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("right", right).apply(); }
    public static boolean monitoring(Context c) { return c.getSharedPreferences(HPREF, Context.MODE_PRIVATE).getBoolean("on", true); }
    public static void setMonitoring(Context c, boolean on) { c.getSharedPreferences(HPREF, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply(); }
    public static void start(Context c) { c.startForegroundService(new Intent(c, HugoService.class)); }
    public static void stop(Context c) { c.stopService(new Intent(c, HugoService.class)); }
    public static boolean canDraw(Context c) { return Settings.canDrawOverlays(c); }

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            android.os.PowerManager power = getSystemService(android.os.PowerManager.class);
            if (worker != null && !worker.isShutdown() && (power == null || power.isInteractive())) worker.execute(HugoService.this::tick);
            ui.postDelayed(this, 4000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        worker = Executors.newSingleThreadExecutor();
        right = rightSide(this);
        sessionStartMs = SystemClock.elapsedRealtime();
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(NOTIF_ID, notification());
        if (canDraw(this) && enabled(this)) {
            ui.post(() -> {
                addHandle();
                if (pillEnabled(this)) addFpsPill();
                else removeFpsPill();
                updateLensOverlay();
            });
        } else {
            removeAllOverlays();
        }
        ui.removeCallbacks(poll);
        ui.post(poll);
        return START_STICKY;
    }

    private Notification notification() {
        return new Notification.Builder(this, ArgentumApp.CH_MONITOR)
                .setSmallIcon(R.drawable.ic_argentum)
                .setContentTitle("Hugo · " + Lang.t(this, "Hugo está vigilando"))
                .setContentText(Lang.t(this, "Desliza desde el borde") + " · ARGENTUM")
                .setOngoing(true)
                .build();
    }

    // ---------------- Barra fina en el borde ----------------
    private void addHandle() {
        if (handle != null) return;
        right = rightSide(this);
        ThemeEngine.Theme th = ThemeEngine.current(this);
        handle = new View(this);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{th.accent, th.accent2, th.soft, th.accent2, th.accent});
        d.setCornerRadius(Ui.dp(this, 6));
        handle.setBackground(d);
        handle.setAlpha(0.90f);
        handleLp = baseLp(Ui.dp(this, 7), Ui.dp(this, 130));
        handleLp.y = getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("y", Ui.dp(this, 180));
        handleLp.x = 0;
        handle.setOnTouchListener(this::onHandleTouch);
        try { wm.addView(handle, handleLp); } catch (Throwable ignored) {}
        android.animation.ObjectAnimator glow = android.animation.ObjectAnimator.ofFloat(handle, "alpha", 0.50f, 1f);
        glow.setDuration(1650);
        glow.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        glow.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        glow.start();
    }

    // ---------------- Pildora flotante FPS ----------------
    private void addFpsPill() {
        if (fpsPill != null || !canDraw(this)) return;
        ThemeEngine.Theme th = ThemeEngine.current(this);
        fpsPill = Ui.text(this, "ARG · — FPS", 11.5f, Ui.INK, true);
        GradientDrawable bg = Ui.round(Color.argb(210, Color.red(th.surface), Color.green(th.surface), Color.blue(th.surface)), 16);
        bg.setStroke(Ui.dp(this, 1), th.accent2);
        fpsPill.setBackground(bg);
        fpsPill.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        pillLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT);
        pillLp.gravity = Gravity.LEFT | Gravity.TOP;
        pillLp.x = getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("px", Ui.dp(this, 14));
        pillLp.y = getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("py", Ui.dp(this, 42));
        fpsPill.setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    pillDownX = e.getRawX(); pillDownY = e.getRawY();
                    pillStartX = pillLp.x; pillStartY = pillLp.y;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    pillLp.x = Math.round(pillStartX + e.getRawX() - pillDownX);
                    pillLp.y = Math.round(pillStartY + e.getRawY() - pillDownY);
                    try { wm.updateViewLayout(fpsPill, pillLp); } catch (Throwable ignored) {}
                    return true;
                case MotionEvent.ACTION_UP:
                    getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("px", pillLp.x).putInt("py", pillLp.y).apply();
                    if (Math.hypot(e.getRawX() - pillDownX, e.getRawY() - pillDownY) < Ui.dp(this, 8)) {
                        if (panel == null) expand();
                        else collapse();
                    }
                    return true;
                default: return false;
            }
        });
        try { wm.addView(fpsPill, pillLp); } catch (Throwable ignored) {}
    }

    private void removeFpsPill() {
        if (fpsPill != null) {
            try { wm.removeView(fpsPill); } catch (Throwable ignored) {}
            fpsPill = null;
        }
    }

    // ---------------- Hunt Mode Lens Overlay ----------------
    private void updateLensOverlay() {
        int col = ThemeEngine.lensColor(this);
        if (col == 0 || !canDraw(this)) {
            if (lensView != null) { try { wm.removeView(lensView); } catch (Throwable ignored) {} lensView = null; }
            return;
        }
        if (lensView == null) {
            lensView = new View(this);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    android.graphics.PixelFormat.TRANSLUCENT);
            lensView.setBackgroundColor(col);
            try { wm.addView(lensView, lp); } catch (Throwable ignored) {}
        } else {
            lensView.setBackgroundColor(col);
        }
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
                boolean inward = right ? dx < -Ui.dp(this, 30) : dx > Ui.dp(this, 30);
                if (inward && !expanded) { expand(); return true; }
                handleLp.y = (int) Math.max(0, Math.min(getResources().getDisplayMetrics().heightPixels - Ui.dp(this, 140), downParamY + e.getRawY() - downY));
                try { wm.updateViewLayout(handle, handleLp); } catch (Throwable ignored) {}
                return true;
            case MotionEvent.ACTION_UP:
                getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("y", handleLp.y).apply();
                v.animate().scaleX(1.22f).scaleY(1.08f).setDuration(90)
                        .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(160).start()).start();
                return true;
            default: return false;
        }
    }

    private void expand() {
        if (panel != null) return;
        expanded = true;
        ThemeEngine.Theme th = ThemeEngine.current(this);
        if (handle != null) handle.animate().alpha(0.22f).setDuration(200).start();
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(Ui.dp(this, 15), Ui.dp(this, 15), Ui.dp(this, 15), Ui.dp(this, 15));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.argb(236, Color.red(th.surface), Color.green(th.surface), Color.blue(th.surface)),
                          Color.argb(242, Color.red(th.bgBottom), Color.green(th.bgBottom), Color.blue(th.bgBottom))});
        bg.setCornerRadius(Ui.dp(this, 22));
        bg.setStroke(Ui.dp(this, 1), th.accent2);
        panel.setBackground(bg);
        panelLp = baseLp(Ui.dp(this, 326), WindowManager.LayoutParams.WRAP_CONTENT);
        panelLp.y = Math.max(Ui.dp(this, 16), handleLp.y - Ui.dp(this, 60));

        // Encabezado con cronometro y cambio de lado
        LinearLayout header = Ui.row(this);
        TextView title = Ui.text(this, "HUGO", 18, th.soft, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        timerView = Ui.badge(this, elapsedLabel(), Ui.OK);
        TextView sideBtn = Ui.badge(this, right ? "A la izq." : "A la der.", Ui.INK2);
        sideBtn.setOnClickListener(v -> {
            right = !right;
            setSide(this, right);
            removeAllOverlays();
            addHandle();
            if (pillEnabled(this)) addFpsPill();
            updateLensOverlay();
            expand();
        });
        header.addView(title);
        header.addView(timerView);
        header.addView(sideBtn);
        panel.addView(header);

        panel.addView(Ui.text(this, th.name + " · " + PrivilegeEngine.backendLabel(this), 11, Ui.INK3, false));
        status = Ui.text(this, Lang.t(this, "Hugo está vigilando"), 13, Ui.INK, true);
        status.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        panel.addView(status);
        logView = Ui.text(this, actionLog, 11.5f, Ui.OK, false);
        logView.setMaxLines(3);
        panel.addView(logView);

        // Modos rápidos: Eco / Balance / Cryo / Diablo
        LinearLayout modes = Ui.row(this);
        String[][] modeDefs = {{"eco", "Eco"}, {"balance", "Balance"}, {"cryo", "Cryo"}, {"diablo", "Diablo"}};
        for (String[] md : modeDefs) {
            final String mId = md[0], mLbl = md[1];
            boolean on = mId.equals(activeMode);
            TextView chip = Ui.text(this, mLbl, 12, on ? Ui.INK : Ui.INK2, true);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Ui.round(on ? ("diablo".equals(mId) ? Ui.BAD : "cryo".equals(mId) ? Color.parseColor("#0EA5E9") : th.accent) : Ui.SURFACE3, 7));
            chip.setPadding(Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 7));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            mp.setMargins(Ui.dp(this, 2), Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 4));
            chip.setLayoutParams(mp);
            chip.setOnClickListener(v -> applyQuickMode(mId, mLbl));
            modes.addView(chip);
        }
        panel.addView(modes);

        // Controles de Musica multimedia en vivo (sin salir del juego)
        LinearLayout media = Ui.row(this);
        String[] mKeys = {"Anterior", "Pausa", "Siguiente"};
        int[] kCodes = {KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_NEXT};
        for (int i = 0; i < 3; i++) {
            final int kc = kCodes[i];
            TextView mb = Ui.text(this, mKeys[i], 11.5f, Ui.INK, true);
            mb.setGravity(Gravity.CENTER);
            mb.setBackground(Ui.round(th.surfaceGlass, 6));
            mb.setPadding(Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 7));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            mp.setMargins(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 4));
            mb.setLayoutParams(mp);
            mb.setOnClickListener(v -> sendMediaKey(kc));
            media.addView(mb);
        }
        panel.addView(media);

        // Accesos directos a juegos
        LinearLayout shortcuts = Ui.row(this);
        ArgentumDb db = ArgentumDb.get(this);
        List<ArgentumDb.Game> games = db.games();
        for (int i = 0; i < Math.min(3, games.size()); i++) {
            final ArgentumDb.Game g = games.get(i);
            TextView t = Ui.text(this, g.name, 11.5f, Ui.INK, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.round(th.surfaceGlass, 6));
            t.setPadding(Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 7));
            t.setMaxLines(1); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            gp.setMargins(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
            t.setLayoutParams(gp);
            t.setOnClickListener(v -> openGame(g));
            shortcuts.addView(t);
        }
        panel.addView(shortcuts);

        String[] labels = {
            "Liberar RAM", Lang.t(this, "Captura"),
            crosshairOn ? "Mira: ON" : "Mira: OFF", "Hunt: " + ThemeEngine.lensFilter(this),
            Lang.t(this, "No molestar"), TouchEngine.running() ? (TouchEngine.recording() ? "Guardar combo" : "Grabar combo") : "Sensi X/Y",
            Lang.t(this, "Ping"), "Ver toques",
            "Arsenal", "Álbum",
            Lang.t(this, "Restaurar sistema"), Lang.t(this, "Cerrar")
        };
        View.OnClickListener[] acts = {
            v -> work(() -> Arsenal.freeRam(this)),
            v -> work(() -> Capture.take(this)),
            v -> toggleCrosshair(),
            v -> cycleLens(),
            v -> work(() -> toggleFn("dnd")),
            v -> {
                if (TouchEngine.running()) { collapse(); TouchEngineService.send(this, TouchEngineService.ACTION_RECORD); }
                else openActivity(com.argentum.app.ui.SensiActivity.class);
            },
            v -> work(() -> { NetProbe.Result r = NetProbe.ping("1.1.1.1", 6); return r.avg < 0 ? "Sin respuesta de la red" : r.avg + " ms ±" + r.jitter + " · " + r.verdict(); }),
            v -> work(() -> toggleFn("show_touches")),
            v -> openActivity(com.argentum.app.ui.ArsenalActivity.class),
            v -> openActivity(AlbumActivity.class),
            v -> work(() -> Optimizer.restore(this)),
            v -> collapse()
        };
        for (int i = 0; i < labels.length; i += 2) {
            LinearLayout row = Ui.row(this);
            for (int j = 0; j < 2 && i + j < labels.length; j++) {
                android.widget.Button b = Ui.button(this, labels[i + j], i + j == 0, acts[i + j]);
                b.setTextSize(11f);
                LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                bp.setMargins(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
                b.setLayoutParams(bp);
                row.addView(b);
            }
            panel.addView(row);
        }

        panel.addView(Ui.switchLine(this, Lang.t(this, "Vigilancia en vivo"), "Hugo", monitoring(this), (b, on) -> {
            setMonitoring(this, on);
            pushLog(on ? "Hugo vigila la partida" : "Hugo en pausa");
        }));

        panel.setAlpha(0f);
        panel.setTranslationX(right ? Ui.dp(this, 326) : -Ui.dp(this, 326));
        try { wm.addView(panel, panelLp); } catch (Throwable ignored) { panel = null; return; }
        panel.animate().alpha(1f).translationX(0f).setDuration(360).setInterpolator(new OvershootInterpolator(1.06f)).start();
        for (int i = 0; i < panel.getChildCount(); i++) {
            View child = panel.getChildAt(i);
            child.setAlpha(0f);
            child.setTranslationY(Ui.dp(this, 10));
            child.animate().alpha(1f).translationY(0f).setStartDelay(22L * i).setDuration(250).start();
        }
    }

    private void openActivity(Class<?> cls) {
        Intent i = new Intent(this, cls);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        collapse();
    }

    private void sendMediaKey(int keyCode) {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
            pushLog("Música: comando enviado");
        } catch (Throwable ignored) {}
    }

    private void cycleLens() {
        String[][] l = ThemeEngine.LENS_FILTERS;
        String cur = ThemeEngine.lensFilter(this);
        int idx = 0;
        for (int i = 0; i < l.length; i++) if (l[i][0].equals(cur)) idx = i;
        String[] next = l[(idx + 1) % l.length];
        ThemeEngine.setLensFilter(this, next[0]);
        updateLensOverlay();
        pushLog("Hunt Mode: " + next[1]);
        collapse();
        ui.postDelayed(this::expand, 220);
    }

    private void applyQuickMode(String mode, String label) {
        activeMode = mode;
        work(() -> {
            // En partida el modo dura lo que dure la partida; fuera de ella queda fijo.
            String layer = GameSession.activeGame(this).isEmpty() ? "" : Arsenal.SESSION;
            String[] on, off;
            switch (mode) {
                case "eco": on = new String[]{"hz_60", "standby"}; off = new String[]{"cpu_boost", "hz_lock"}; break;
                case "balance": on = new String[]{"anim", "wifi_scan"}; off = new String[]{"hz_60", "dim", "cpu_boost"}; break;
                case "cryo": on = new String[]{"hz_60", "dim", "net_bg"}; off = new String[]{"cpu_boost", "hz_lock"}; break;
                default: on = new String[]{"cpu_boost", "hz_lock", "anim", "net_bg", "wifi_scan"}; off = new String[]{"hz_60", "dim"};
            }
            for (String id : off) Arsenal.disable(this, id, layer);
            int ok = 0;
            for (String id : on) { Arsenal.Status st = Arsenal.enable(this, id, layer); if (st == Arsenal.Status.OK || st == Arsenal.Status.ALREADY) ok++; }
            return label + ": " + ok + " de " + on.length + " ajustes activos";
        });
        collapse();
        ui.postDelayed(this::expand, 220);
    }

    private String toggleFn(String id) {
        String layer = GameSession.activeGame(this).isEmpty() ? "" : Arsenal.SESSION;
        Arsenal.Fn f = Arsenal.find(id);
        boolean on = getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("fn:" + layer + id, false);
        getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("fn:" + layer + id, !on).apply();
        if (on) { Arsenal.disable(this, id, layer); return f.title + ": apagado"; }
        return f.title + ": " + Arsenal.describe(Arsenal.enable(this, id, layer)).toLowerCase(java.util.Locale.ROOT);
    }

    private void toggleCrosshair() {
        crosshairOn = !crosshairOn;
        if (crosshairOn && canDraw(this)) {
            if (crosshairView == null) {
                crosshairView = new CrosshairView(this);
                int box = Ui.dp(this, Math.max(48, ThemeEngine.crosshairSizeDp(this) * 4));
                WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                        box, box,
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                        android.graphics.PixelFormat.TRANSLUCENT);
                lp.gravity = Gravity.CENTER;
                try { wm.addView(crosshairView, lp); } catch (Throwable ignored) {}
            }
            pushLog("Mira personalizada activada");
        } else {
            if (crosshairView != null) {
                try { wm.removeView(crosshairView); } catch (Throwable ignored) {}
                crosshairView = null;
            }
            pushLog("Mira apagada");
        }
        collapse();
        ui.postDelayed(this::expand, 220);
    }

    private void collapse() {
        if (panel == null) return;
        final LinearLayout p = panel;
        panel = null;
        expanded = false;
        p.animate().alpha(0f).translationX(right ? Ui.dp(this, 326) : -Ui.dp(this, 326)).setDuration(240)
                .withEndAction(() -> { try { wm.removeView(p); } catch (Throwable ignored) {} }).start();
        if (handle != null) handle.animate().alpha(0.90f).setDuration(200).start();
    }

    private void openGame(ArgentumDb.Game g) {
        Intent i = getPackageManager().getLaunchIntentForPackage(g.pkg);
        if (i == null) { pushLog(g.name + ": no instalado"); return; }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(i); collapse(); } catch (Throwable t) { pushLog("No se pudo abrir: " + t.getMessage()); }
    }

    private void removeAllOverlays() {
        ui.removeCallbacks(hideNotice);
        if (notice != null) { try { wm.removeView(notice); } catch (Throwable ignored) {} notice = null; }
        if (handle != null) { try { wm.removeView(handle); } catch (Throwable ignored) {} handle = null; }
        if (crosshairView != null) { try { wm.removeView(crosshairView); } catch (Throwable ignored) {} crosshairView = null; crosshairOn = false; }
        if (lensView != null) { try { wm.removeView(lensView); } catch (Throwable ignored) {} lensView = null; }
        removeFpsPill();
        collapse();
    }

    private String elapsedLabel() {
        long sec = Math.max(0, (SystemClock.elapsedRealtime() - sessionStartMs) / 1000L);
        return String.format("%02d:%02d", sec / 60, sec % 60);
    }

    private void tick() {
        ticks++;
        String gamePkg = currentGamePkg();
        HugoBrain.Sample s = monitoring(this) ? HugoBrain.sample(this, gamePkg) : new HugoBrain.Sample();
        if (monitoring(this) && ticks % 5 == 0) s.ping = HugoBrain.ping();
        String decision = monitoring(this) ? HugoBrain.decide(this, gamePkg, s) : "";
        final String text = HugoBrain.statusText(this, s);
        final String act = decision == null ? "" : decision;
        final String fpsStr = Float.isNaN(s.fps) ? "—" : String.valueOf(Math.round(s.fps));
        final int goal = Math.max(30, HugoBrain.target());
        final int pillColor = Float.isNaN(s.fps) ? Ui.SOFT : s.fps >= goal * 0.92f ? Ui.OK : s.fps >= goal * 0.75f ? Ui.WARN : Ui.BAD;
        final String pillTxt = fpsStr + " FPS · " + (Float.isNaN(s.temp) ? "—" : Math.round(s.temp) + "°C") + " · " + elapsedLabel();
        ui.post(() -> {
            if (status != null) status.setText(text);
            if (timerView != null) timerView.setText(elapsedLabel());
            if (!act.isEmpty()) { pushLog(act); showNotice(act); }
            if (fpsPill != null) {
                fpsPill.setText(pillTxt);
                fpsPill.setTextColor(pillColor);
            }
        });
    }

    private TextView notice;
    private final Runnable hideNotice = () -> {
        if (notice == null) return;
        final TextView n = notice;
        notice = null;
        n.animate().alpha(0f).translationY(-Ui.dp(this, 16)).setDuration(220).withEndAction(() -> { try { wm.removeView(n); } catch (Throwable ignored) {} }).start();
    };

    /** Aviso breve sobre el juego: qué hizo Hugo, sin robar toques ni pausar la partida. */
    private void showNotice(String msg) {
        if (!canDraw(this) || !enabled(this)) return;
        ui.removeCallbacks(hideNotice);
        if (notice == null) {
            ThemeEngine.Theme th = ThemeEngine.current(this);
            notice = Ui.text(this, "", 12.5f, Ui.INK, true);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xE60B0A12);
            bg.setCornerRadii(new float[]{Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 14), Ui.dp(this, 14)});
            bg.setStroke(Ui.dp(this, 1), th.accent2);
            notice.setBackground(bg);
            notice.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    android.graphics.PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.y = Ui.dp(this, 26);
            try { wm.addView(notice, lp); } catch (Throwable t) { notice = null; return; }
            notice.setAlpha(0f);
            notice.setTranslationY(-Ui.dp(this, 16));
            notice.animate().alpha(1f).translationY(0f).setDuration(260).setInterpolator(new OvershootInterpolator(1.4f)).start();
        }
        notice.setText(msg);
        ui.postDelayed(hideNotice, 4200);
    }

    private String currentGamePkg() {
        String id = GameSession.activeGame(this);
        if (id.isEmpty()) return "";
        ArgentumDb.Game g = ArgentumDb.get(this).game(id);
        return g == null ? "" : g.pkg;
    }

    private void pushLog(String s) {
        actionLog = s + (actionLog.isEmpty() ? "" : "\n" + actionLog);
        if (actionLog.split("\n").length > 3) actionLog = String.join("\n", java.util.Arrays.copyOf(actionLog.split("\n"), 3));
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
        removeAllOverlays();
        if (worker != null) worker.shutdownNow();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    /** Mira flotante personalizable (Cruz+Circulo / Punto / Cruz / Chevron). */
    private static final class CrosshairView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int style, color, sizeDp;
        CrosshairView(Context c) {
            super(c);
            style = ThemeEngine.crosshairStyle(c);
            color = ThemeEngine.crosshairColor(c);
            sizeDp = ThemeEngine.crosshairSizeDp(c);
        }
        @Override protected void onDraw(Canvas cv) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Ui.dp(getContext(), sizeDp);
            float g = Ui.dp(getContext(), 4);
            p.setColor(color);
            p.setStrokeWidth(Ui.dp(getContext(), 2));
            if (style == 1) {
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy, Ui.dp(getContext(), Math.max(3, sizeDp / 3)), p);
                return;
            }
            if (style == 3) {
                p.setStyle(Paint.Style.STROKE);
                Path chevron = new Path();
                chevron.moveTo(cx - r, cy + r * 0.5f);
                chevron.lineTo(cx, cy - r * 0.5f);
                chevron.lineTo(cx + r, cy + r * 0.5f);
                cv.drawPath(chevron, p);
                return;
            }
            p.setStyle(Paint.Style.STROKE);
            if (style == 0) cv.drawCircle(cx, cy, r, p);
            cv.drawLine(cx - r - g, cy, cx - g, cy, p);
            cv.drawLine(cx + g, cy, cx + r + g, cy, p);
            cv.drawLine(cx, cy - r - g, cx, cy - g, p);
            cv.drawLine(cx, cy + g, cx, cy + r + g, p);
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(cx, cy, Ui.dp(getContext(), 2), p);
        }
    }
}
