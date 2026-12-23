package com.argentum.app.ui;

import android.app.Activity;
import android.os.Bundle;
import android.view.Display;
import android.widget.LinearLayout;

import com.argentum.app.core.DisplayTuner;
import com.argentum.app.core.Journal;
import com.argentum.app.core.ShizukuBridge;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** Resolución de pantalla, DPI y Hz, siempre con confirmación y reversión automática. */
public class ScreenActivity extends Activity {
    private static final int[] PERCENT = {100, 90, 83, 75, 66, 50};

    private LinearLayout content;
    private DisplayTuner.State state;
    private int percent = 100, dpi = 0;
    private boolean keepSize = true;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        content = Ui.screen(this, "Combat");
        build();
        reload();
    }

    private void reload() {
        if (!ShizukuBridge.isReady()) return;
        Gamer.bg(this, DisplayTuner::read, s -> {
            state = s;
            if (s.valid()) {
                percent = Math.round(100f * s.w() / s.physW);
                dpi = s.dpi();
            }
            build();
        });
    }

    private void build() {
        content.removeAllViews();
        content.addView(Gamer.header(this, "PANTALLA", "RESOLUCIÓN Y DPI",
                "Cambia la resolución de todo el teléfono y los DPI (la clásica «sensi por DPI»). "
                        + "Si algo se ve mal, espera " + DisplayTuner.CONFIRM_SECONDS + " s y vuelve solo.", Gamer.CYAN));
        if (!ShizukuBridge.isReady()) {
            LinearLayout n = Gamer.card(this, Gamer.CYAN);
            n.addView(Ui.text(this, "Conecta Shizuku o root para cambiar la pantalla.", 14, Ui.WARN, true));
            n.addView(Ui.button(this, "Conectar", true, v -> Ui.open(this, PairingActivity.class)));
            content.addView(n);
        }
        if (state == null || !state.valid()) {
            content.addView(Ui.body(this, ShizukuBridge.isReady() ? "Leyendo pantalla…" : "Sin datos de la pantalla."));
        } else {
            LinearLayout now = Gamer.card(this, Gamer.CYAN);
            now.addView(Ui.kv(this, "Actual", state.w() + "×" + state.h() + " · " + state.dpi() + " DPI"));
            now.addView(Ui.kv(this, "Original", state.physW + "×" + state.physH + " · " + state.physDpi + " DPI"));
            content.addView(now);

            LinearLayout res = Gamer.card(this, Gamer.CYAN);
            res.addView(Gamer.label(this, "RESOLUCIÓN", Gamer.CYAN));
            String[] labels = new String[PERCENT.length];
            int sel = -1;
            for (int i = 0; i < PERCENT.length; i++) {
                int[] wh = DisplayTuner.scaled(state, PERCENT[i]);
                labels[i] = PERCENT[i] + "%\n" + wh[0] + "×" + wh[1];
                if (Math.abs(PERCENT[i] - percent) <= 1) sel = i;
            }
            res.addView(Gamer.chips(this, labels, sel, Gamer.CYAN, 3, i -> {
                percent = PERCENT[i];
                if (keepSize) dpi = DisplayTuner.matchingDpi(state, DisplayTuner.scaled(state, percent)[0]);
                build();
            }));
            res.addView(Ui.switchLine(this, "Mantener tamaño de la interfaz", "Ajusta los DPI junto con la resolución", keepSize,
                    (s, v) -> keepSize = v));
            res.addView(Gamer.slider(this, "DPI", 200, Math.max(640, state.physDpi + 160), 1, Math.max(200, dpi), Gamer.CYAN,
                    v -> Math.round(v) + " DPI", v -> dpi = Math.round(v)));
            res.addView(Ui.text(this, "Más DPI = todo más grande y la mira se mueve distinto. Rango seguro 200–800.", 11.5f, Ui.INK3, false));
            res.addView(Ui.button(this, "Aplicar con prueba de " + DisplayTuner.CONFIRM_SECONDS + " s", true, v -> applyDisplay()));
            content.addView(res);
        }

        LinearLayout hz = Gamer.card(this, Gamer.VIOLET);
        hz.addView(Gamer.label(this, "TASA DE REFRESCO", Gamer.VIOLET));
        List<Integer> rates = rates();
        String[] labels = new String[rates.size() + 1];
        labels[0] = "Auto";
        for (int i = 0; i < rates.size(); i++) labels[i + 1] = rates.get(i) + " Hz";
        hz.addView(Gamer.chips(this, labels, -1, Gamer.VIOLET, 4, i -> {
            if (!ShizukuBridge.isReady()) { Ui.toast(this, "Conecta Shizuku primero"); return; }
            String value = i == 0 ? null : String.valueOf(rates.get(i - 1));
            Gamer.bg(this, () -> {
                boolean a = Journal.setting(this, "system", "peak_refresh_rate", value, "Tasa de refresco máxima");
                boolean b = Journal.setting(this, "system", "min_refresh_rate", value, "Tasa de refresco mínima");
                return a && b;
            }, ok -> Ui.toast(this, ok ? "✓ Verificado" : "⚠ Esta ROM no permite cambiar los Hz así"));
        }));
        content.addView(hz);

        content.addView(Ui.button(this, "Restaurar pantalla original", false, v -> Gamer.bg(this, () -> {
            StringBuilder sb = new StringBuilder();
            sb.append(Journal.revert(this, "display")).append('\n');
            sb.append(Journal.revert(this, "set:system:peak_refresh_rate")).append('\n');
            sb.append(Journal.revert(this, "set:system:min_refresh_rate"));
            return sb.toString();
        }, out -> { Gamer.report(this, "Restaurar", out); reload(); })));
    }

    private List<Integer> rates() {
        TreeSet<Integer> set = new TreeSet<>();
        Display d = getSystemService(android.hardware.display.DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY);
        if (d != null) for (Display.Mode m : d.getSupportedModes()) set.add(Math.round(m.getRefreshRate()));
        return new ArrayList<>(set);
    }

    private void applyDisplay() {
        if (state == null) return;
        int[] wh = DisplayTuner.scaled(state, percent);
        int w = wh[0] == state.w() ? 0 : wh[0], h = w == 0 ? 0 : wh[1];
        int d = dpi == state.dpi() ? 0 : dpi;
        if (w == 0 && d == 0) { Ui.toast(this, "No hay cambios"); return; }
        Gamer.bg(this, () -> DisplayTuner.apply(this, w, h, d), out -> {
            if (!out.startsWith("✓")) { Gamer.report(this, "Pantalla", out); reload(); return; }
            Gamer.countdown(this, "¿Mantener esta pantalla?", out, DisplayTuner.CONFIRM_SECONDS - 3,
                    () -> Gamer.bg(this, () -> { DisplayTuner.keep(this); return true; }, x -> { Ui.toast(this, "✓ Cambios guardados"); reload(); }),
                    () -> Gamer.bg(this, () -> DisplayTuner.revertPending(this), r -> { Ui.toast(this, r); reload(); }));
        });
    }
}
