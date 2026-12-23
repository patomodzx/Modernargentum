package com.argentum.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.core.AxManager;
import com.argentum.app.core.ShizukuBridge;
import com.argentum.app.core.TouchEngine;
import com.argentum.app.core.TouchEngineService;

import java.util.Locale;

/** Sensibilidad X/Y y "ultra" reales: el motor nativo amplifica el arrastre antes de que llegue al juego. */
public class SensiActivity extends Activity implements TouchEngine.Listener {
    private static final float[][] PRESETS = {{1f, 1f, 0f, 0f}, {1.15f, 1.6f, 0f, 0f}, {1.7f, 1.2f, 0.2f, 0f}, {1.4f, 1.4f, 1.2f, 0f}, {1f, 1f, 0f, 0.7f}, {1.35f, 1.5f, 0.5f, 0.5f}};
    private static final String[] PRESET_NAMES = {"1:1", "Subir mira", "Giro rápido", "Ultra", "Francotirador", "Mixta"};

    private LinearLayout content;
    private TouchEngine.Sensi s;
    private TextView status;
    private AlertDialog confirm;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = TouchEngine.load(this);
        content = Ui.screen(this, "Combat");
        build();
    }

    @Override protected void onResume() {
        super.onResume();
        TouchEngine.addListener(this);
        build();
    }

    @Override protected void onPause() {
        TouchEngine.removeListener(this);
        super.onPause();
    }

    private void apply() {
        TouchEngine.save(this, s);
        TouchEngineService.send(this, TouchEngineService.ACTION_RELOAD);
    }

    private void build() {
        content.removeAllViews();
        content.addView(Gamer.header(this, "MOTOR TÁCTIL", "SENSIBILIDAD X/Y",
                "El motor captura la pantalla y amplifica tu arrastre antes de que el juego lo reciba. "
                        + "Los toques nacen donde pones el dedo; solo cambia cuánto se mueven.", Gamer.CRIMSON));

        LinearLayout st = Gamer.card(this, Gamer.CRIMSON);
        boolean on = TouchEngine.running();
        status = Ui.text(this, TouchEngine.message(), 15, on ? Gamer.LIME : Ui.INK2, true);
        st.addView(status);
        if (!ShizukuBridge.isReady()) st.addView(Ui.text(this, "Necesitas Shizuku (o root) conectado.", 12.5f, Ui.WARN, false));
        if (on) {
            st.addView(Ui.button(this, "Detener motor", false, v -> { TouchEngineService.stop(this); build(); }));
        } else {
            st.addView(Ui.button(this, "Activar · prueba de " + TouchEngine.TEST_SECONDS + " s", true, v -> {
                if (!ShizukuBridge.isReady()) { Ui.open(this, PairingActivity.class); return; }
                TouchEngineService.start(this, TouchEngine.TEST_SECONDS);
            }));
        }
        content.addView(st);

        LinearLayout sl = Gamer.card(this, Gamer.CRIMSON);
        sl.addView(Gamer.label(this, "PRESETS", Gamer.CRIMSON));
        int selected = -1;
        for (int i = 0; i < PRESETS.length; i++) {
            if (Math.abs(PRESETS[i][0] - s.x) < 0.01 && Math.abs(PRESETS[i][1] - s.y) < 0.01 && Math.abs(PRESETS[i][2] - s.ultra) < 0.01 && Math.abs(PRESETS[i][3] - s.steady) < 0.01) selected = i;
        }
        sl.addView(Gamer.chips(this, PRESET_NAMES, selected, Gamer.CRIMSON, 3, i -> {
            s.x = PRESETS[i][0]; s.y = PRESETS[i][1]; s.ultra = PRESETS[i][2]; s.steady = PRESETS[i][3];
            apply();
            build();
        }));
        sl.addView(Gamer.slider(this, "Sensibilidad X (horizontal)", 0.5f, 3f, 0.05f, s.x, Gamer.CRIMSON,
                v -> String.format(Locale.US, "×%.2f", v), v -> { s.x = v; apply(); }));
        sl.addView(Gamer.slider(this, "Sensibilidad Y (vertical)", 0.5f, 3f, 0.05f, s.y, Gamer.CRIMSON,
                v -> String.format(Locale.US, "×%.2f", v), v -> { s.y = v; apply(); }));
        sl.addView(Gamer.slider(this, "Ultra sensibilidad (aceleración en giros rápidos)", 0f, 2f, 0.05f, s.ultra, Gamer.AMBER,
                v -> v < 0.01f ? "OFF" : "+" + Math.round(v * 100) + "%", v -> { s.ultra = v; apply(); }));
        sl.addView(Gamer.slider(this, "Puntería estable (frena el pulso al apuntar)", 0f, 1f, 0.05f, s.steady, Gamer.CYAN,
                v -> v < 0.01f ? "OFF" : Math.round(v * 100) + "%", v -> { s.steady = v; apply(); }));
        content.addView(sl);

        LinearLayout zone = Gamer.card(this, Gamer.CYAN);
        zone.addView(Gamer.label(this, "ZONA AFECTADA (EN HORIZONTAL)", Gamer.CYAN));
        zone.addView(Gamer.chips(this, TouchEngine.ZONES, s.zone, Gamer.CYAN, 1, i -> { s.zone = i; apply(); build(); }));
        zone.addView(Ui.text(this, "El joystick de la izquierda queda 1:1 salvo que elijas pantalla completa.", 12, Ui.INK3, false));
        zone.addView(Ui.switchLine(this, "Solo dentro de juegos", "Fuera del juego el táctil vuelve a ser normal (requiere acceso de uso)", s.onlyInGame,
                (btn, v) -> { s.onlyInGame = v; apply(); }));
        content.addView(zone);

        LinearLayout pad = Gamer.card(this, Gamer.VIOLET);
        pad.addView(Gamer.label(this, "PANEL DE PRUEBA · DESLIZA AQUÍ", Gamer.VIOLET));
        pad.addView(new SensiPad(this), new LinearLayout.LayoutParams(-1, Ui.dp(this, 190)));
        pad.addView(Ui.text(this, on ? "Motor activo: la línea es exactamente lo que recibe el juego."
                : "Motor apagado: gris = tu dedo, color = lo que recibiría el juego.", 12, Ui.INK3, false));
        content.addView(pad);

        LinearLayout perm = Gamer.card(this, Gamer.STEEL);
        perm.addView(Gamer.label(this, "SEGURIDAD", Gamer.STEEL));
        perm.addView(Ui.body(this, "• Toca con 5 dedos para apagarlo al instante.\n• Si la app se cierra o deja de responder, se apaga solo.\n"
                + "• La primera activación se revierte sola si no la confirmas.\n• Modificar el táctil puede ir contra las reglas de algunos juegos online: úsalo bajo tu responsabilidad."));
        if (!Settings.canDrawOverlays(this)) {
            perm.addView(Ui.button(this, "Permitir ventana flotante (pastilla y macros)", false, v ->
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))));
        }
        perm.addView(Ui.button(this, "Dar permisos automáticamente (Shizuku)", false, v ->
                Gamer.bg(this, () -> AxManager.selfUnlockAll(this), r -> Gamer.report(this, "Permisos", r))));
        perm.addView(Ui.button(this, "Macros y combos", false, v -> Ui.open(this, MacroActivity.class)));
        perm.addView(Ui.button(this, "Probar la pantalla", false, v -> Ui.open(this, TouchLabActivity.class)));
        content.addView(perm);
    }

    @Override public void onEngine(TouchEngine.State state, String message) {
        if (state == TouchEngine.State.TESTING && (confirm == null || !confirm.isShowing())) {
            confirm = Gamer.countdown(this, "¿La sensibilidad va bien?",
                    "Prueba en el panel. Si no confirmas, vuelve a la normalidad.", TouchEngine.TEST_SECONDS - 1,
                    TouchEngine::keep, () -> TouchEngineService.stop(this));
        }
        if (state == TouchEngine.State.OFF && confirm != null && confirm.isShowing()) confirm.dismiss();
        build();
    }

    /** Dibuja el trazo del dedo y el amplificado que recibiría la cámara. */
    private final class SensiPad extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path raw = new Path(), out = new Path();
        private float lx, ly, ox, oy;
        private long lastT;

        SensiPad(Context c) {
            super(c);
            setBackground(Ui.round(0xFF08070D, 5));
            setContentDescription("Panel para probar la sensibilidad");
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                getParent().requestDisallowInterceptTouchEvent(true);
                raw.reset(); out.reset();
                raw.moveTo(x, y); out.moveTo(x, y);
                lx = x; ly = y; ox = x; oy = y; lastT = e.getEventTime();
            } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                float dx = x - lx, dy = y - ly;
                if (TouchEngine.running()) {
                    ox = x; oy = y;
                } else {
                    float dt = Math.max(2, e.getEventTime() - lastT) / 1000f;
                    float speed = (float) Math.hypot(dx, dy) / getResources().getDisplayMetrics().widthPixels / dt;
                    float t = Math.max(0, Math.min(1, (speed - 0.15f) / 1.45f));
                    float gain = 1 + s.ultra * t * t * (3 - 2 * t);
                    float q = Math.max(0, Math.min(1, (speed - 0.04f) / 0.36f));
                    gain *= 1 - 0.65f * s.steady * (1 - q * q * (3 - 2 * q));
                    ox += dx * s.x * gain;
                    oy += dy * s.y * gain;
                }
                raw.lineTo(x, y);
                out.lineTo(ox, oy);
                lx = x; ly = y; lastT = e.getEventTime();
            }
            invalidate();
            return true;
        }

        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1);
            p.setColor(0x22FFFFFF);
            for (int i = 1; i < 6; i++) cv.drawLine(w * i / 6f, 0, w * i / 6f, h, p);
            for (int i = 1; i < 4; i++) cv.drawLine(0, h * i / 4f, w, h * i / 4f, p);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            if (!TouchEngine.running()) {
                p.setStrokeWidth(Ui.dp(getContext(), 3));
                p.setColor(0x88FFFFFF);
                cv.drawPath(raw, p);
            }
            p.setStrokeWidth(Ui.dp(getContext(), 4));
            p.setColor(Gamer.CRIMSON);
            cv.drawPath(out, p);
        }
    }
}
