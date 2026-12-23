package com.argentum.app.ui;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.argentum.app.core.Journal;
import com.argentum.app.core.Optimizer;
import com.argentum.app.core.TouchEngine;
import com.argentum.app.core.TouchEngineService;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** "Me arrepiento": lista de todo lo que ARGENTUM cambió, con su valor original. */
public class RevertActivity extends Activity {
    private LinearLayout content;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        content = Ui.screen(this, "Combat");
    }

    @Override protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        content.removeAllViews();
        content.addView(Gamer.header(this, "SEGURO ANTI-ARREPENTIMIENTO", "REVERTIR",
                "Antes de cambiar algo, ARGENTUM guarda cómo estaba. Aquí lo devuelves todo.", Gamer.STEEL));
        List<Journal.Entry> list = Journal.entries(this);
        content.addView(Ui.button(this, "REVERTIR TODO", true, v -> Ui.confirm(this, "Revertir todo",
                "Se restaurará cada ajuste a su valor original y se apagará el motor táctil.", () -> Gamer.bg(this, () -> {
                    TouchEngineService.stop(this);
                    String out = Journal.revertAll(this);
                    String legacy = Optimizer.restore(this);
                    return out + "\n\nOptimizador: " + legacy;
                }, out -> { Gamer.report(this, "Revertido", out); build(); }))));

        LinearLayout engine = Gamer.card(this, Gamer.CRIMSON);
        engine.addView(Ui.text(this, "Motor táctil", 15, Ui.INK, true));
        engine.addView(Ui.text(this, TouchEngine.message(), 12.5f, TouchEngine.running() ? Gamer.LIME : Ui.INK3, false));
        if (TouchEngine.running()) engine.addView(Ui.button(this, "Apagar", false, v -> { TouchEngineService.stop(this); build(); }));
        content.addView(engine);

        content.addView(Gamer.label(this, list.isEmpty() ? "SIN CAMBIOS PENDIENTES" : "CAMBIOS ACTIVOS (" + list.size() + ")", Gamer.STEEL));
        SimpleDateFormat fmt = new SimpleDateFormat("d MMM · HH:mm", Locale.getDefault());
        for (int i = list.size() - 1; i >= 0; i--) {
            Journal.Entry e = list.get(i);
            LinearLayout card = Gamer.card(this, Gamer.STEEL);
            card.addView(Ui.text(this, e.label, 15, Ui.INK, true));
            card.addView(Ui.text(this, "Desde " + fmt.format(new Date(e.ts)), 12, Ui.INK3, false));
            card.addView(Ui.button(this, "Revertir esto", false, v ->
                    Gamer.bg(this, () -> Journal.revert(this, e.id), out -> { Ui.toast(this, out); build(); })));
            content.addView(card);
        }
    }
}
