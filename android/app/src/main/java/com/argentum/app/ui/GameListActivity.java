package com.argentum.app.ui;

import com.argentum.app.core.Lang;

import android.app.Activity;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.argentum.app.core.AiCopilot;
import com.argentum.app.core.Launcher;
import com.argentum.app.db.ArgentumDb;

import java.util.List;

public class GameListActivity extends Activity {
    private LinearLayout content;
    private String query = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        content = Ui.screen(this, "Game");
        build();
    }

    private void build() {
        content.removeAllViews();
        content.addView(Ui.text(this, Lang.t(this,"Biblioteca"), 30, Ui.INK, true));
        content.addView(Ui.text(this, "Toca para configurar · Jugar abre el juego real", 14, Ui.INK2, false));
        EditText search = new EditText(this); search.setHint("Buscar: nombre o paquete"); search.setTextColor(Ui.INK); search.setHintTextColor(Ui.INK3);
        search.setBackground(Ui.round(Ui.SURFACE2, 8)); search.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        content.addView(search);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { query = s.toString().toLowerCase(); list(); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        LinearLayout buttons = Ui.row(this);
        buttons.addView(Ui.button(this, Lang.t(this,"Escanear instalados"), true, v -> {
            int n = ArgentumDb.get(this).scanInstalledGames(this);
            Ui.toast(this, n + " juegos nuevos encontrados"); build();
        }));
        buttons.addView(Ui.button(this, Lang.t(this,"Anadir paquete"), false, v -> addDialog()));
        content.addView(buttons);
        listHolder = Ui.column(this, 0);
        content.addView(listHolder);
        list();
    }

    private LinearLayout listHolder;

    private void addDialog() {
        LinearLayout l = Ui.column(this, 12);
        final EditText name = new EditText(this); name.setHint("Nombre"); name.setTextColor(Ui.INK); l.addView(name);
        final EditText pkg = new EditText(this); pkg.setHint("com.ejemplo.juego"); pkg.setTextColor(Ui.INK); l.addView(pkg);
        new android.app.AlertDialog.Builder(this).setTitle("Anadir juego").setView(l)
            .setPositiveButton("Anadir", (d, w) -> {
                String n = name.getText().toString().trim(), p = pkg.getText().toString().trim();
                if (n.length() < 2 || p.length() < 3) { Ui.toast(this, "Completa nombre y paquete"); return; }
                ArgentumDb.get(this).addGame("usr-" + System.currentTimeMillis(), n, p, "fps", "#A855F7", 2);
                Ui.toast(this, n + " anadido"); build();
            }).setNegativeButton(Lang.t(this,"Cancelar"), null).show();
    }

    private void list() {
        if (listHolder == null) return;
        listHolder.removeAllViews();
        ArgentumDb db = ArgentumDb.get(this);
        List<ArgentumDb.Game> games = db.games();
        int shown = 0;
        for (ArgentumDb.Game g : games) {
            if (!query.isEmpty() && !(g.name.toLowerCase().contains(query) || g.pkg.toLowerCase().contains(query))) continue;
            LinearLayout c = Ui.card(this);
            c.addView(Ui.text(this, g.name, 17, Ui.INK, true));
            c.addView(Ui.text(this, g.pkg, 12, Ui.INK3, false));
            ArgentumDb.Config cfg = db.config(g.id);
            ArgentumDb.Memory m = db.memory(g.id);
            c.addView(Ui.text(this, "Genero " + g.genre + " · Fluidez " + cfg.fluidity + " · IA " + cfg.aiMode
                    + (m.best.isEmpty() ? "" : " · aprendio " + AiCopilot.label(m.best.split(":")[0] + ":" + m.best.split(":")[Math.min(1, m.best.split(":").length - 1)])), 12, Ui.INK2, false));
            LinearLayout r = Ui.row(this);
            r.addView(Ui.button(this, Lang.t(this,"Jugar"), true, v -> Launcher.launch(this, g.id)));
            r.addView(Ui.button(this, Lang.t(this,"Configurar"), false, v -> Ui.openGame(this, g.id)));
            if (g.custom > 0) r.addView(Ui.button(this, Lang.t(this,"Quitar"), false, v -> Ui.confirm(this, "Quitar " + g.name, "Se borraran su perfil y sus partidas.", () -> { db.removeGame(g.id); build(); })));
            c.addView(r);
            listHolder.addView(c);
            shown++;
        }
        if (shown == 0) listHolder.addView(Ui.body(this, "Sin resultados. Prueba otro nombre o escanea los juegos instalados."));
    }
}
