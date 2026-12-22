package com.argentum.app.core;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.ArgentumApp;
import com.argentum.app.R;
import com.argentum.app.db.ArgentumDb;
import com.argentum.app.ui.AxManagerActivity;
import com.argentum.app.ui.MainActivity;
import com.argentum.app.ui.Ui;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hugo en vivo + Panel de Borde Turbo deslizable:
 * - Barra fina neón en el extremo (no burbuja); desliza hacia adentro para abrir
 * - Telemetría real (FPS, Jank, Temp, Ping, Batería)
 * - 4 modos rápidos (Ahorro / Balance / Turbo / Extremo)
 * - Mira flotante (crosshair) sobre cualquier juego
 * - Accesos a juegos, captura, DND, limpieza, idioma y AX Manager
 */
public class HugoService extends Service {
    private static final int NOTIF_ID = 43;
    private static final String PREF = "argentum_edge";
    private static final String HPREF = "argentum_hugo_on";

    private WindowManager wm;
    private View handle;
    private View crosshairView;
    private LinearLayout panel;
    private WindowManager.LayoutParams handleLp, panelLp;
    private TextView status, logView;
    private boolean expanded = false, right = true, crosshairOn = false;
    private String activeMode = "balance";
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
        ui.removeCallbacks(poll);
        ui.post(poll);
        return START_STICKY;
    }

    private Notification notification() {
        return new Notification.Builder(this, ArgentumApp.CH_MONITOR)
                .setSmallIcon(R.drawable.ic_argentum)
                .setContentTitle("Hugo · " + Lang.t(this, "Hugo esta vigilando"))
                .setContentText(Lang.t(this, "Desliza desde el borde") + " · ARGENTUM")
                .setOngoing(true)
                .build();
    }

    // ---------------- barra fina en el borde ----------------
    private void addHandle() {
        if (handle != null) return;
        right = rightSide(this);
        handle = new View(this);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Ui.ACCENT, Ui.ACCENT2, Ui.SOFT, Ui.ACCENT2, Ui.ACCENT});
        d.setCornerRadius(Ui.dp(this, 6));
        handle.setBackground(d);
        handle.setAlpha(0.88f);
        handleLp = baseLp(Ui.dp(this, 7), Ui.dp(this, 128));
        handleLp.y = getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("y", Ui.dp(this, 180));
        handleLp.x = 0;
        handle.setOnTouchListener(this::onHandleTouch);
        try { wm.addView(handle, handleLp); } catch (Throwable ignored) {}
        android.animation.ObjectAnimator glow = android.animation.ObjectAnimator.ofFloat(handle, "alpha", 0.50f, 1f);
        glow.setDuration(1700);
        glow.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        glow.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        glow.start();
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
                downX = e.getRawX();
                downY = e.getRawY();
                downParamY = handleLp.y;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getRawX() - downX;
                boolean inward = right ? dx < -Ui.dp(this, 32) : dx > Ui.dp(this, 32);
                if (inward && !expanded) { expand(); return true; }
                handleLp.y = (int) Math.max(0, Math.min(getResources().getDisplayMetrics().heightPixels - Ui.dp(this, 140), downParamY + e.getRawY() - downY));
                try { wm.updateViewLayout(handle, handleLp); } catch (Throwable ignored) {}
                return true;
            case MotionEvent.ACTION_UP:
                getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("y", handleLp.y).apply();
                v.animate().scaleX(1.18f).scaleY(1.08f).setDuration(90)
                        .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(160).start()).start();
                return true;
            default:
                return false;
        }
    }

    private void expand() {
        if (panel != null) return;
        expanded = true;
        if (handle != null) handle.animate().alpha(0.22f).setDuration(200).start();
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(Ui.dp(this, 15), Ui.dp(this, 15), Ui.dp(this, 15), Ui.dp(this, 15));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#F014141E"), Color.parseColor("#F00C0B13")});
        bg.setCornerRadius(Ui.dp(this, 20));
        bg.setStroke(Ui.dp(this, 1), Ui.ACCENT2);
        panel.setBackground(bg);
        panelLp = baseLp(Ui.dp(this, 316), WindowManager.LayoutParams.WRAP_CONTENT);
        panelLp.y = Math.max(Ui.dp(this, 16), handleLp.y - Ui.dp(this, 50));

        LinearLayout header = Ui.row(this);
        TextView title = Ui.text(this, "Hugo · ARGENTUM", 19, Ui.SOFT, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView sideBtn = Ui.badge(this, right ? "⇄ Izq" : "⇄ Der", Ui.INK2);
        sideBtn.setOnClickListener(v -> {
            right = !right;
            setSide(this, right);
            removeHandle();
            addHandle();
            expand();
        });
        header.addView(title);
        header.addView(sideBtn);
        panel.addView(header);

        panel.addView(Ui.text(this, PrivilegeEngine.backendLabel(this), 11.5f, Ui.INK3, false));
        status = Ui.text(this, Lang.t(this, "Hugo esta vigilando"), 13.5f, Ui.INK, true);
        status.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        panel.addView(status);
        logView = Ui.text(this, actionLog, 11.5f, Ui.OK, false);
        logView.setMaxLines(3);
        panel.addView(logView);

        // 4 modos turbo en el panel de borde
        panel.addView(Ui.text(this, Lang.t(this, "Perfil"), 13, Ui.SOFT, true));
        LinearLayout modes = Ui.row(this);
        String[][] modeDefs = {{"eco", "Eco"}, {"balance", "Balance"}, {"turbo", "Turbo"}, {"extreme", "Extremo"}};
        for (String[] md : modeDefs) {
            final String mId = md[0];
            final String mLbl = md[1];
            boolean on = mId.equals(activeMode);
            TextView chip = Ui.text(this, mLbl, 12, on ? Ui.INK : Ui.INK2, true);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Ui.round(on ? Ui.ACCENT : Ui.SURFACE3, 7));
            chip.setPadding(Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 7));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            mp.setMargins(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
            chip.setLayoutParams(mp);
            chip.setOnClickListener(v -> applyQuickMode(mId, mLbl));
            modes.addView(chip);
        }
        panel.addView(modes);

        panel.addView(Ui.text(this, Lang.t(this, "Juegos"), 13, Ui.SOFT, true));
        LinearLayout shortcuts = Ui.row(this);
        ArgentumDb db = ArgentumDb.get(this);
        List<ArgentumDb.Game> games = db.games();
        for (int i = 0; i < Math.min(3, games.size()); i++) {
            final ArgentumDb.Game g = games.get(i);
            TextView t = Ui.text(this, g.name, 11.5f, Ui.INK, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.round(Ui.FAINT, 6));
            t.setPadding(Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 7));
            t.setMaxLines(1);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            gp.setMargins(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
            t.setLayoutParams(gp);
            t.setOnClickListener(v -> openGame(g));
            shortcuts.addView(t);
        }
        panel.addView(shortcuts);

        String[] labels = {
            Lang.t(this, "Optimizar ya"), Lang.t(this, "Captura"),
            Lang.t(this, "Ping"), crosshairOn ? "Mira: ON" : "Mira: OFF",
            Lang.t(this, "No molestar"), "Limpiar cache",
            Lang.t(this, "Restaurar sistema"), Lang.t(this, "Idioma"),
            "AX Manager", Lang.t(this, "Cerrar")
        };
        View.OnClickListener[] acts = {
            v -> work(() -> Optimizer.optimize(this)),
            v -> work(() -> Capture.take(this)),
            v -> work(() -> "Ping: " + HugoBrain.ping() + " ms"),
            v -> toggleCrosshair(),
            v -> work(() -> Optimizer.applyTweak(this, "dnd", true)),
            v -> work(() -> AxManager.deepTrimCaches(this)),
            v -> work(() -> Optimizer.restore(this)),
            v -> cycleLanguage(),
            v -> { Intent i = new Intent(this, AxManagerActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); collapse(); },
            v -> collapse()
        };
        for (int i = 0; i < labels.length; i += 2) {
            LinearLayout row = Ui.row(this);
            for (int j = 0; j < 2 && i + j < labels.length; j++) {
                android.widget.Button b = Ui.button(this, labels[i + j], i + j == 0, acts[i + j]);
                b.setTextSize(11.5f);
                LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                bp.setMargins(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
                b.setLayoutParams(bp);
                row.addView(b);
            }
            panel.addView(row);
        }

        panel.addView(Ui.switchLine(this, Lang.t(this, "Vigilancia en vivo"), "Hugo", monitoring(this), (b, on) -> {
            setMonitoring(this, on);
            pushLog(on ? "Hugo: monitorizacion activada" : "Hugo: monitorizacion en pausa");
        }));

        panel.setAlpha(0f);
        panel.setTranslationX(right ? Ui.dp(this, 316) : -Ui.dp(this, 316));
        try { wm.addView(panel, panelLp); } catch (Throwable ignored) { panel = null; return; }
        panel.animate().alpha(1f).translationX(0f).setDuration(360).setInterpolator(new OvershootInterpolator(1.05f)).start();
        for (int i = 0; i < panel.getChildCount(); i++) {
            View child = panel.getChildAt(i);
            child.setAlpha(0f);
            child.setTranslationY(Ui.dp(this, 10));
            child.animate().alpha(1f).translationY(0f).setStartDelay(25L * i).setDuration(260).start();
        }
    }

    private void applyQuickMode(String mode, String label) {
        activeMode = mode;
        work(() -> {
            if ("eco".equals(mode)) {
                Optimizer.applyTweak(this, "cpu_boost", false);
                ShizukuBridge.exec("settings put system peak_refresh_rate 60");
                return "Modo Eco aplicado (60 Hz)";
            } else if ("balance".equals(mode)) {
                Optimizer.applyTweak(this, "anim", true);
                return "Modo Balance aplicado";
            } else if ("turbo".equals(mode)) {
                Optimizer.applyTweak(this, "cpu_boost", true);
                Optimizer.applyTweak(this, "anim", true);
                return "Modo Turbo aplicado";
            } else {
                return Optimizer.optimize(this);
            }
        });
        pushLog("Modo " + label + " activado");
        collapse();
        ui.postDelayed(this::expand, 240);
    }

    private void toggleCrosshair() {
        crosshairOn = !crosshairOn;
        if (crosshairOn && canDraw(this)) {
            if (crosshairView == null) {
                crosshairView = new CrosshairView(this);
                WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                        Ui.dp(this, 44), Ui.dp(this, 44),
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                        android.graphics.PixelFormat.TRANSLUCENT);
                lp.gravity = Gravity.CENTER;
                try { wm.addView(crosshairView, lp); } catch (Throwable ignored) {}
            }
            pushLog("Mira flotante activada");
        } else {
            if (crosshairView != null) {
                try { wm.removeView(crosshairView); } catch (Throwable ignored) {}
                crosshairView = null;
            }
            pushLog("Mira flotante apagada");
        }
        collapse();
        ui.postDelayed(this::expand, 240);
    }

    private void collapse() {
        if (panel == null) return;
        final LinearLayout p = panel;
        panel = null;
        expanded = false;
        p.animate().alpha(0f).translationX(right ? Ui.dp(this, 316) : -Ui.dp(this, 316)).setDuration(240)
                .withEndAction(() -> { try { wm.removeView(p); } catch (Throwable ignored) {} }).start();
        if (handle != null) handle.animate().alpha(0.88f).setDuration(200).start();
    }

    private void cycleLanguage() {
        String[][] l = Lang.LOCALES;
        int idx = 0;
        String cur = getSharedPreferences("argentum_lang", Context.MODE_PRIVATE).getString("lang", "auto");
        for (int i = 0; i < l.length; i++) if (l[i][0].equals(cur)) idx = i;
        Lang.set(this, l[(idx + 1) % l.length][0]);
        final String msg = Lang.t(this, "Idioma") + ": " + Lang.label(this);
        collapse();
        ui.postDelayed(() -> { expand(); pushLog(msg); }, 260);
    }

    private void openGame(ArgentumDb.Game g) {
        Intent i = getPackageManager().getLaunchIntentForPackage(g.pkg);
        if (i == null) { pushLog(g.name + ": no instalado"); return; }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(i); collapse(); } catch (Throwable t) { pushLog("No se pudo abrir: " + t.getMessage()); }
    }

    private void removeHandle() {
        if (handle != null) { try { wm.removeView(handle); } catch (Throwable ignored) {} handle = null; }
        if (crosshairView != null) { try { wm.removeView(crosshairView); } catch (Throwable ignored) {} crosshairView = null; crosshairOn = false; }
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

    private String currentGamePkg() {
        String id = Launcher.activeGame(this);
        if (id.isEmpty()) id = getSharedPreferences("argentum_detect", Context.MODE_PRIVATE).getString("game", "");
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
        removeHandle();
        if (worker != null) worker.shutdownNow();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    /** Mira flotante centrada sobre shooters (no intercepta toques). */
    private static final class CrosshairView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        CrosshairView(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Ui.dp(getContext(), 11);
            float g = Ui.dp(getContext(), 4);
            p.setColor(Ui.SOFT);
            p.setStrokeWidth(Ui.dp(getContext(), 2));
            p.setStyle(Paint.Style.STROKE);
            cv.drawCircle(cx, cy, r, p);
            cv.drawLine(cx - r - g, cy, cx - g, cy, p);
            cv.drawLine(cx + g, cy, cx + r + g, cy, p);
            cv.drawLine(cx, cy - r - g, cx, cy - g, p);
            cv.drawLine(cx, cy + g, cx, cy + r + g, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Ui.BAD);
            cv.drawCircle(cx, cy, Ui.dp(getContext(), 2), p);
        }
    }
}
