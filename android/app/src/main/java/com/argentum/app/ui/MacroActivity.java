package com.argentum.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.argentum.app.core.Macro;
import com.argentum.app.core.TouchEngine;
import com.argentum.app.core.TouchEngineService;

import java.util.List;

/** Editor y lista de macros. Se ejecutan con el motor táctil (mismo dispositivo que tus dedos). */
public class MacroActivity extends Activity {
    private static final int REQ_STEP = 10, REQ_BUTTON = 11;
    private static final int[] DURATIONS = {20, 40, 80, 150, 300, 500, 1000, 2000, 5000};

    private LinearLayout content;
    private List<Macro> macros;
    private Macro editing;
    private int editingStep = -1;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        macros = Macro.loadAll(this);
        content = Ui.screen(this, "Combat");
        build();
    }

    @Override protected void onResume() { super.onResume(); if (editing == null) { macros = Macro.loadAll(this); build(); } }

    @Override public void onBackPressed() {
        if (editing != null) { editing = null; build(); } else super.onBackPressed();
    }

    private void persist() {
        Macro.saveAll(this, macros);
        TouchEngineService.send(this, TouchEngineService.ACTION_RELOAD);
    }

    private void build() {
        content.removeAllViews();
        if (editing == null) buildList(); else buildEditor();
    }

    private void buildList() {
        content.addView(Gamer.header(this, "MOTOR TÁCTIL", "MACROS Y COMBOS",
                "Grábalos jugando o móntalos paso a paso. Salen como botones flotantes sobre el juego.", Gamer.AMBER));
        LinearLayout info = Gamer.card(this, Gamer.STEEL);
        info.addView(Ui.text(this, TouchEngine.running() ? "Motor activo" : "Motor apagado: actívalo para usarlas",
                14, TouchEngine.running() ? Gamer.LIME : Ui.WARN, true));
        if (!TouchEngine.running()) info.addView(Ui.button(this, "Ir a Sensibilidad / activar motor", false, v -> Ui.open(this, SensiActivity.class)));
        info.addView(Ui.body(this, "En partidas online las macros pueden considerarse trampa y provocar sanciones. Úsalas solo donde estén permitidas."));
        if (TouchEngine.running()) info.addView(Ui.button(this, TouchEngine.recording() ? "Parar y guardar" : "Grabar combo", true, v -> {
            TouchEngineService.send(this, TouchEngineService.ACTION_RECORD);
            v.postDelayed(() -> { macros = Macro.loadAll(this); build(); }, 400);
        }));
        if (TouchEngine.running()) info.addView(Ui.text(this, "También desde el panel de borde, sin salir del juego. Guarda hasta 3 dedos con sus tiempos.", 12, Ui.INK3, false));
        content.addView(info);

        content.addView(Ui.button(this, "Nueva macro por pasos", true, v -> {
            editing = new Macro();
            editing.name = "Macro " + (macros.size() + 1);
            build();
        }));

        if (macros.isEmpty()) content.addView(Ui.body(this, "Todavía no hay macros."));
        for (Macro m : macros) {
            LinearLayout card = Gamer.card(this, Gamer.AMBER);
            card.addView(Ui.text(this, m.name, 18, Ui.INK, true));
            card.addView(Ui.text(this, Macro.MODES[m.mode] + " · " + m.steps.size() + " pasos" + (m.button ? " · botón flotante" : ""), 12.5f, Ui.INK2, false));
            card.addView(Gamer.pair(this,
                    Ui.button(this, "Editar", false, v -> { editing = m; build(); }),
                    Ui.button(this, "Borrar", false, v -> Ui.confirm(this, "Borrar " + m.name, "No se puede deshacer.", () -> {
                        macros.remove(m);
                        persist();
                        build();
                    }))));
            content.addView(card);
        }
    }

    private void buildEditor() {
        Macro m = editing;
        content.addView(Gamer.header(this, "EDITOR", "MACRO", null, Gamer.AMBER));

        LinearLayout base = Gamer.card(this, Gamer.AMBER);
        EditText name = new EditText(this);
        name.setText(m.name);
        name.setTextColor(Ui.INK);
        name.setSingleLine(true);
        name.setContentDescription("Nombre de la macro");
        name.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { m.name = s.toString(); }
            @Override public void afterTextChanged(Editable e) {}
        });
        base.addView(name);
        base.addView(Gamer.label(this, "MODO", Gamer.AMBER));
        base.addView(Gamer.chips(this, Macro.MODES, m.mode, Gamer.AMBER, 3, i -> { m.mode = i; build(); }));
        if (m.mode == Macro.ONCE) {
            final int[] reps = {1, 2, 3, 5, 10};
            int sel = 0;
            for (int i = 0; i < reps.length; i++) if (reps[i] == m.repeat) sel = i;
            base.addView(Gamer.label(this, "REPETICIONES", Gamer.AMBER));
            base.addView(Gamer.chips(this, new String[]{"×1", "×2", "×3", "×5", "×10"}, sel, Gamer.AMBER, 5, i -> { m.repeat = reps[i]; build(); }));
        }
        base.addView(Ui.switchLine(this, "Botón flotante", "Mostrar sobre el juego", m.button, (s, v) -> m.button = v));
        base.addView(Ui.button(this, "Posición del botón (" + Math.round(m.bx * 100) + "%, " + Math.round(m.by * 100) + "%)", false, v -> {
            Intent i = new Intent(this, PickPointActivity.class).putExtra("points", 1).putExtra("u", m.bx).putExtra("v", m.by)
                    .putExtra("title", "Toca dónde quieres el botón");
            startActivityForResult(i, REQ_BUTTON);
        }));
        content.addView(base);

        LinearLayout steps = Gamer.card(this, Gamer.AMBER);
        steps.addView(Gamer.label(this, "PASOS", Gamer.AMBER));
        for (int i = 0; i < m.steps.size(); i++) {
            final int idx = i;
            Macro.Step st = m.steps.get(i);
            steps.addView(Ui.text(this, (i + 1) + ". " + st.describe(), 14, Ui.INK, false));
            LinearLayout row = Ui.row(this);
            if (st.type != Macro.TRACK) row.addView(small("Editar", () -> editStep(idx)), new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(small("Subir", () -> {
                if (idx > 0) { m.steps.add(idx - 1, m.steps.remove(idx)); build(); }
            }), new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(small("Quitar", () -> { m.steps.remove(idx); build(); }), new LinearLayout.LayoutParams(0, -2, 1));
            steps.addView(row);
        }
        if (m.steps.isEmpty()) steps.addView(Ui.body(this, "Añade el primer paso:"));
        steps.addView(Gamer.chips(this, new String[]{"+ Toque", "+ Deslizar", "+ Esperar", "+ Multi"}, -1, Gamer.AMBER, 4, i -> {
            Macro.Step st = new Macro.Step();
            st.type = new int[]{Macro.TAP, Macro.SWIPE, Macro.WAIT, Macro.MULTI}[i];
            if (st.type == Macro.SWIPE) { st.ms = 150; st.u = 0.75f; st.v = 0.6f; st.u2 = 0.75f; st.v2 = 0.4f; }
            if (st.type == Macro.WAIT) st.ms = 80;
            if (st.type == Macro.MULTI) st.ms = 80;
            m.steps.add(st);
            editStep(m.steps.size() - 1);
            build();
        }));
        content.addView(steps);

        content.addView(Ui.button(this, "Guardar macro", true, v -> {
            if (m.steps.isEmpty()) { Ui.toast(this, "Añade al menos un paso"); return; }
            if (m.name.trim().isEmpty()) m.name = "Macro";
            if (!macros.contains(m)) macros.add(m);
            persist();
            editing = null;
            build();
        }));
        content.addView(Ui.button(this, "Cancelar", false, v -> { macros = Macro.loadAll(this); editing = null; build(); }));
    }

    private android.view.View small(String label, Runnable r) {
        return Ui.button(this, label, false, v -> r.run());
    }

    private void editStep(int index) {
        editingStep = index;
        Macro.Step s = editing.steps.get(index);
        if (s.type == Macro.WAIT) { pickDuration(s, "Esperar cuánto"); return; }
        Intent i = new Intent(this, PickPointActivity.class)
                .putExtra("points", s.type == Macro.SWIPE ? 2 : 1)
                .putExtra("u", s.u).putExtra("v", s.v).putExtra("u2", s.u2).putExtra("v2", s.v2)
                .putExtra("title", s.type == Macro.SWIPE ? "Arrastra desde el inicio hasta el final" : "Toca el punto exacto");
        startActivityForResult(i, REQ_STEP);
    }

    private void pickDuration(Macro.Step s, String title) {
        String[] labels = new String[DURATIONS.length];
        for (int i = 0; i < DURATIONS.length; i++) labels[i] = DURATIONS[i] + " ms";
        new AlertDialog.Builder(this).setTitle(title).setItems(labels, (d, w) -> {
            s.ms = DURATIONS[w];
            if (s.type == Macro.MULTI) pickCount(s);
            build();
        }).show();
    }

    private void pickCount(Macro.Step s) {
        final int[] counts = {2, 3, 4, 5, 8, 10, 15, 20};
        String[] labels = new String[counts.length];
        for (int i = 0; i < counts.length; i++) labels[i] = "×" + counts[i];
        new AlertDialog.Builder(this).setTitle("Cuántos toques").setItems(labels, (d, w) -> { s.count = counts[w]; build(); }).show();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || editing == null) return;
        if (req == REQ_BUTTON) {
            editing.bx = data.getFloatExtra("u", editing.bx);
            editing.by = data.getFloatExtra("v", editing.by);
        } else if (req == REQ_STEP && editingStep >= 0 && editingStep < editing.steps.size()) {
            Macro.Step s = editing.steps.get(editingStep);
            s.u = data.getFloatExtra("u", s.u);
            s.v = data.getFloatExtra("v", s.v);
            s.u2 = data.getFloatExtra("u2", s.u2);
            s.v2 = data.getFloatExtra("v2", s.v2);
            pickDuration(s, s.type == Macro.SWIPE ? "Duración del deslizamiento" : s.type == Macro.MULTI ? "Pausa entre toques" : "Cuánto mantener");
        }
        build();
    }
}
