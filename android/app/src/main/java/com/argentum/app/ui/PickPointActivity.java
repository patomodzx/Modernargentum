package com.argentum.app.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.io.InputStream;

/** Elegir coordenadas a pantalla completa, sobre una captura del juego si quieres. */
public class PickPointActivity extends Activity {
    private static final int REQ_IMAGE = 5;
    private float u, v, u2, v2;
    private int points = 1;
    private Picker picker;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        Intent in = getIntent();
        points = in.getIntExtra("points", 1);
        u = in.getFloatExtra("u", 0.5f);
        v = in.getFloatExtra("v", 0.5f);
        u2 = in.getFloatExtra("u2", 0.5f);
        v2 = in.getFloatExtra("v2", 0.3f);

        FrameLayout root = new FrameLayout(this);
        picker = new Picker(this, in.getStringExtra("title"));
        root.addView(picker);
        LinearLayout bar = Ui.row(this);
        bar.addView(Ui.button(this, "Usar captura del juego", false, x -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(pick, REQ_IMAGE);
        }), new LinearLayout.LayoutParams(Ui.dp(this, 210), -2));
        bar.addView(Ui.button(this, "Listo", true, x -> {
            setResult(RESULT_OK, new Intent().putExtra("u", u).putExtra("v", v).putExtra("u2", u2).putExtra("v2", v2));
            finish();
        }), new LinearLayout.LayoutParams(Ui.dp(this, 120), -2));
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bp.bottomMargin = Ui.dp(this, 16);
        root.addView(bar, bp);
        setContentView(root);
        WindowInsetsController ic = getWindow().getDecorView().getWindowInsetsController();
        if (ic != null) {
            ic.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            ic.hide(WindowInsets.Type.systemBars());
        }
        String saved = getSharedPreferences("argentum_picker", MODE_PRIVATE).getString("bg", null);
        if (saved != null) load(Uri.parse(saved));
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_IMAGE || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Throwable ignored) {}
        getSharedPreferences("argentum_picker", MODE_PRIVATE).edit().putString("bg", uri.toString()).apply();
        load(uri);
    }

    private void load(Uri uri) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream is = getContentResolver().openInputStream(uri)) { BitmapFactory.decodeStream(is, null, o); }
            o.inSampleSize = Math.max(1, Math.max(o.outWidth, o.outHeight) / 2000);
            o.inJustDecodeBounds = false;
            try (InputStream is = getContentResolver().openInputStream(uri)) { picker.background = BitmapFactory.decodeStream(is, null, o); }
            picker.invalidate();
        } catch (Throwable ignored) {
        }
    }

    private final class Picker extends View {
        Bitmap background;
        private final String title;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF dst = new RectF();

        Picker(Context c, String title) {
            super(c);
            this.title = title == null ? "Toca el punto" : title;
            setContentDescription(this.title);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = Math.max(0, Math.min(1, e.getX() / getWidth()));
            float y = Math.max(0, Math.min(1, e.getY() / getHeight()));
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { u = x; v = y; if (points == 2) { u2 = x; v2 = y; } }
            else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) { if (points == 2) { u2 = x; v2 = y; } else { u = x; v = y; } }
            invalidate();
            return true;
        }

        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            cv.drawColor(0xFF07060B);
            if (background != null) {
                dst.set(0, 0, w, h);
                cv.drawBitmap(background, null, dst, p);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0x22FFFFFF);
                for (int i = 1; i < 10; i++) cv.drawLine(w * i / 10f, 0, w * i / 10f, h, p);
                for (int i = 1; i < 6; i++) cv.drawLine(0, h * i / 6f, w, h * i / 6f, p);
            }
            float r = Ui.dp(getContext(), 22);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Ui.dp(getContext(), 3));
            p.setColor(Gamer.AMBER);
            cv.drawCircle(u * w, v * h, r, p);
            cv.drawLine(u * w - r * 1.6f, v * h, u * w + r * 1.6f, v * h, p);
            cv.drawLine(u * w, v * h - r * 1.6f, u * w, v * h + r * 1.6f, p);
            if (points == 2) {
                p.setColor(Gamer.CYAN);
                cv.drawLine(u * w, v * h, u2 * w, v2 * h, p);
                cv.drawCircle(u2 * w, v2 * h, r * 0.7f, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setTextSize(Ui.dp(getContext(), 16));
            p.setColor(0xFFFFFFFF);
            p.setShadowLayer(6, 0, 0, 0xFF000000);
            cv.drawText(title + "  ·  (" + Math.round(u * 100) + "%, " + Math.round(v * 100) + "%)", Ui.dp(getContext(), 24), Ui.dp(getContext(), 34), p);
            p.clearShadowLayer();
        }
    }
}
