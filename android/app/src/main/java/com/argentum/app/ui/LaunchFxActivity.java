package com.argentum.app.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

import com.argentum.app.core.Launcher;
import com.argentum.app.core.ThemeEngine;

/**
 * Animacion gamer epica a 60fps antes de lanzar el juego:
 * - Energy Cube (cubo giratorio + ondas)
 * - X-Neo Tunnel (tunel de velocidad hiperespacial)
 * - Cryo Wave (onda de cristal frio desde la esquina)
 * - Diablo Pulse (anillos de pulso extremo)
 */
public class LaunchFxActivity extends Activity {
    private String gameId = "";
    private boolean preview = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        gameId = getIntent().getStringExtra("game");
        preview = getIntent().getBooleanExtra("preview", false);
        if (gameId == null) gameId = "";

        String fx = ThemeEngine.launchFx(this);
        FxView view = new FxView(this, fx, () -> {
            if (!preview && !gameId.isEmpty()) Launcher.launchDirect(this, gameId);
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
        setContentView(view);
    }

    private static final class FxView extends View {
        private final String fx;
        private final ThemeEngine.Theme th;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float progress = 0f;

        FxView(Context c, String fx, Runnable onDone) {
            super(c);
            this.fx = fx;
            this.th = ThemeEngine.current(c);
            android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
            va.setDuration(920);
            va.addUpdateListener(a -> {
                progress = (float) a.getAnimatedValue();
                invalidate();
                if (progress >= 1f) {
                    va.removeAllUpdateListeners();
                    post(onDone);
                }
            });
            va.start();
        }

        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f;
            float fade = progress > 0.78f ? (1f - progress) / 0.22f : 1f;
            cv.drawColor(Color.argb(Math.round(215 * fade), 6, 6, 12));

            if ("tunnel".equals(fx)) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(getContext(), 3));
                for (int i = 0; i < 7; i++) {
                    float t = (progress * 1.4f + i / 7f) % 1f;
                    float rad = t * Math.max(w, h) * 0.65f;
                    p.setColor(i % 2 == 0 ? th.accent : th.accent2);
                    p.setAlpha(Math.round((1f - t) * 230 * fade));
                    cv.drawCircle(cx, cy, rad, p);
                }
            } else if ("cryo".equals(fx)) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.parseColor("#38BDF8"));
                p.setAlpha(Math.round(90 * fade));
                cv.drawCircle(w, h, progress * (float) Math.hypot(w, h) * 1.1f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(getContext(), 4));
                p.setColor(Color.WHITE);
                p.setAlpha(Math.round(200 * fade));
                cv.drawCircle(w, h, progress * (float) Math.hypot(w, h), p);
            } else if ("diablo".equals(fx)) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(getContext(), 5));
                for (int i = 0; i < 4; i++) {
                    p.setColor(i % 2 == 0 ? Color.parseColor("#EF4444") : Color.parseColor("#F97316"));
                    p.setAlpha(Math.round(210 * fade));
                    float r = Ui.dp(getContext(), 40 + i * 32) * (0.4f + progress);
                    cv.drawCircle(cx, cy, r, p);
                }
            } else {
                float size = Ui.dp(getContext(), 54) * (0.6f + 0.5f * (float) Math.sin(progress * Math.PI));
                cv.save();
                cv.rotate(progress * 270f, cx, cy);
                p.setStyle(Paint.Style.FILL);
                p.setColor(th.accent);
                p.setAlpha(Math.round(110 * fade));
                RectF box = new RectF(cx - size, cy - size, cx + size, cy + size);
                cv.drawRoundRect(box, Ui.dp(getContext(), 14), Ui.dp(getContext(), 14), p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(getContext(), 3));
                p.setColor(th.soft);
                p.setAlpha(Math.round(240 * fade));
                cv.drawRoundRect(box, Ui.dp(getContext(), 14), Ui.dp(getContext(), 14), p);
                cv.restore();
            }

            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(Color.WHITE);
            p.setAlpha(Math.round(255 * fade));
            p.setTextSize(Ui.dp(getContext(), 22));
            p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            cv.drawText("ARGENTUM · BOOST", cx, cy + Ui.dp(getContext(), 110), p);
        }
    }
}
