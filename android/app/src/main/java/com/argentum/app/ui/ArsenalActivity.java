package com.argentum.app.ui;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import com.argentum.app.core.Arsenal;
import com.argentum.app.core.ShizukuBridge;

import java.util.HashSet;
import java.util.Set;

/** Todas las funciones del sistema, con su estado comprobado. */
public class ArsenalActivity extends Activity {
    private static final int[] COLORS = {Gamer.CRIMSON, Gamer.CYAN, Gamer.AMBER, Gamer.VIOLET, Gamer.LIME};
    private LinearLayout content;
    private int tab = 0;
    private final Set<String> busy = new HashSet<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        content = Ui.screen(this, "Combat");
        build();
    }

    @Override protected void onResume() { super.onResume(); build(); }

    private void build() {
        content.removeAllViews();
        int color = COLORS[tab];
        content.addView(Gamer.header(this, "CONTROL DEL TELÉFONO", "ARSENAL",
                "Cada interruptor cambia Android de verdad y lee el valor para confirmarlo. Al apagarlo vuelve el que tenías.", color));
        if (!ShizukuBridge.isReady()) {
            LinearLayout n = Gamer.card(this, Gamer.AMBER);
            n.addView(Ui.text(this, "Falta conectar Shizuku, ADB o root", 14.5f, Ui.WARN, true));
            n.addView(Ui.button(this, "Conectar", true, v -> Ui.open(this, PairingActivity.class)));
            content.addView(n);
        }
        content.addView(Gamer.chips(this, Arsenal.TABS, tab, color, 5, i -> { tab = i; build(); }));

        Set<String> active = Arsenal.active(this), session = Arsenal.sessionSet(this);
        int idx = 0;
        for (Arsenal.Fn f : Arsenal.all()) {
            if (f.tab != tab) continue;
            LinearLayout card = Gamer.card(this, active.contains(f.id) ? color : 0xFF3A3748);
            LinearLayout top = Ui.row(this);
            TextView title = Ui.text(this, f.title, 15.5f, Ui.INK, true);
            top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
            Switch sw = new Switch(this);
            sw.setChecked(active.contains(f.id));
            boolean old = Build.VERSION.SDK_INT < f.minSdk;
            sw.setEnabled(!old && !busy.contains(f.id));
            sw.setContentDescription(f.title);
            sw.setOnCheckedChangeListener((v, on) -> toggle(f, on));
            top.addView(sw);
            card.addView(top);
            card.addView(Ui.text(this, f.desc, 12.5f, Ui.INK2, false));

            LinearLayout foot = Ui.row(this);
            String res = old ? "Necesita Android " + (f.minSdk - 19 + (f.minSdk >= 33 ? -1 : 0)) + " o superior" : busy.contains(f.id) ? "Aplicando…" : Arsenal.lastResult(this, f.id);
            boolean good = active.contains(f.id);
            foot.addView(Ui.text(this, res, 11.5f, good ? Gamer.LIME : Ui.WARN, true), new LinearLayout.LayoutParams(0, -2, 1));
            boolean inGame = session.contains(f.id);
            TextView chip = Ui.text(this, inGame ? "En cada partida" : "Añadir a partidas", 11.5f, inGame ? 0xFFFFFFFF : Ui.INK3, true);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Ui.cardDrawable(this, inGame ? Fx.alpha(color, 0.3f) : 0xFF1A1823, inGame ? color : 0xFF2C2938));
            chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
            chip.setOnClickListener(v -> { Ui.pulse(v); Arsenal.setSession(this, f.id, !inGame); v.postDelayed(this::build, 160); });
            foot.addView(chip);
            card.addView(foot);
            content.addView(card);
            Ui.animateIn(card, idx++);
        }
        content.addView(Ui.button(this, "Liberar RAM ahora", false, v ->
                Gamer.bg(this, () -> Arsenal.freeRam(this), r -> Ui.toast(this, r))));
    }

    private void toggle(Arsenal.Fn f, boolean on) {
        if (!ShizukuBridge.isReady()) { Ui.toast(this, Arsenal.describe(Arsenal.Status.NO_ACCESS)); content.post(this::build); return; }
        busy.add(f.id);
        Gamer.bg(this, () -> {
            if (on) return Arsenal.describe(Arsenal.enable(this, f.id, ""));
            Arsenal.disable(this, f.id, "");
            return "Restaurada";
        }, r -> { busy.remove(f.id); Ui.toast(this, f.title + ": " + r.toLowerCase(java.util.Locale.ROOT)); build(); });
    }
}
