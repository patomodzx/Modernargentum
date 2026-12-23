package com.argentum.app.ui;

import com.argentum.app.core.Lang;
import com.argentum.app.core.Bench;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.argentum.app.core.AiCopilot;
import com.argentum.app.core.Launcher;
import com.argentum.app.core.Notify;
import com.argentum.app.core.Optimizer;
import com.argentum.app.core.ShizukuBridge;
import com.argentum.app.db.ArgentumDb;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GameConfigActivity extends Activity {
    private String gameId = "";
    private LinearLayout content;
    private ArgentumDb db;
    private ArgentumDb.Game game;
    private ArgentumDb.Config cfg;

    interface Picker { void pick(String id); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        gameId = getIntent().getStringExtra("game");
        if (gameId == null) gameId = "";
        db = ArgentumDb.get(this);
        game = db.game(gameId);
        if (game == null) { finish(); return; }
        cfg = db.config(gameId);
        content = Ui.screen(this, "Game");
        build();
    }

    @Override protected void onResume() { super.onResume(); if (content != null) { cfg = db.config(gameId); build(); } }

    private void save(String field, Object value) {
        db.set(gameId, field, value);
        cfg = db.config(gameId);
        build();
    }

    private LinearLayout chips(String[] labels, String[] ids, String current, Picker p) {
        LinearLayout row = Ui.row(this);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            android.widget.TextView t = Ui.text(this, labels[i], 13, ids[i].equals(current) ? Ui.INK : Ui.INK2, ids[i].equals(current));
            t.setBackground(Ui.round(ids[i].equals(current) ? Ui.ACCENT : Ui.SURFACE3, 7));
            t.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            t.setOnClickListener(v -> p.pick(ids[idx]));
            row.addView(t);
        }
        return row;
    }

    private void build() {
        content.removeAllViews();
        content.addView(Ui.text(this, "ARGENTUM", 28, Ui.INK3, true));
        content.addView(Ui.text(this, game.name, 24, Ui.SOFT, true));
        content.addView(Ui.text(this, game.pkg + " · " + game.genre, 12, Ui.INK3, false));

        content.addView(Ui.section(this, Lang.t(this,"Fluidez")));
        LinearLayout f = Ui.card(this);
        f.addView(Ui.body(this, "Hz de la pantalla durante la partida. Tu panel llega a " + com.argentum.app.core.Arsenal.maxHz(this) + " Hz."));
        f.addView(chips(new String[]{Lang.t(this,"Predet."), "60 Hz", "90 Hz", "Máximo"}, new String[]{"off", "balanced", "smooth", "max"}, cfg.fluidity, id -> save("fluidity", id)));
        ArgentumDb.Stats st = db.stats(gameId);
        f.addView(Ui.body(this, st.count == 0 ? "Aún no hay partidas medidas." : st.count + " partidas: " + Math.round(st.avgFps) + " FPS · mínimos " + Math.round(st.low1) + " · " + st.jank / Math.max(1, st.count) + " % de tirones"));
        content.addView(f);

        content.addView(Ui.section(this, "Funciones de esta partida"));
        LinearLayout pl = Ui.card(this);
        java.util.Set<String> common = com.argentum.app.core.Arsenal.sessionSet(this);
        List<String> chosen = cfg.plugins.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(cfg.plugins.split(",")));
        pl.addView(Ui.body(this, "Se encienden al abrir el juego y vuelven atrás al salir. " + common.size() + " ya vienen del Arsenal para todos los juegos."));
        List<com.argentum.app.core.Arsenal.Fn> options = new ArrayList<>();
        for (com.argentum.app.core.Arsenal.Fn x : com.argentum.app.core.Arsenal.all()) if (!common.contains(x.id) && android.os.Build.VERSION.SDK_INT >= x.minSdk) options.add(x);
        List<String> names = new ArrayList<>();
        for (com.argentum.app.core.Arsenal.Fn x : options) if (chosen.contains(x.id)) names.add(x.title);
        pl.addView(Ui.text(this, names.isEmpty() ? "Sin extras para este juego" : String.join(" · ", names), 14, Ui.INK, true));
        pl.addView(Ui.button(this, "Elegir extras", true, v -> {
            String[] titles = new String[options.size()];
            boolean[] checked = new boolean[titles.length];
            for (int i = 0; i < titles.length; i++) { titles[i] = options.get(i).title; checked[i] = chosen.contains(options.get(i).id); }
            new android.app.AlertDialog.Builder(this).setTitle(game.name)
                .setMultiChoiceItems(titles, checked, (d, which, on) -> checked[which] = on)
                .setPositiveButton("Guardar", (d, w) -> {
                    List<String> sel = new ArrayList<>();
                    for (int i = 0; i < titles.length; i++) if (checked[i]) sel.add(options.get(i).id);
                    save("plugins", String.join(",", sel));
                }).setNegativeButton(Lang.t(this,"Cancelar"), null).show();
        }));
        pl.addView(Ui.button(this, "Abrir Arsenal", false, v -> Ui.open(this, ArsenalActivity.class)));
        content.addView(pl);

        content.addView(Ui.section(this, "Hugo en este juego"));
        LinearLayout ai = Ui.card(this);
        ai.addView(Ui.text(this, "Aprende de tus partidas", 16, Ui.SOFT, true));
        ai.addView(chips(new String[]{Lang.t(this,"Apagado"), "Aprender", Lang.t(this,"Usar lo mejor")}, new String[]{"off", "learn", "best"}, cfg.aiMode, id -> save("ai_mode", id)));
        ArgentumDb.Memory m = db.memory(gameId);
        ai.addView(Ui.body(this, m.best.isEmpty() ? "En Aprender, cada partida prueba un solo cambio y lo compara con jugar sin tocar nada." : "Aprendido: " + m.note + " (" + m.attempts + " intentos)"));
        ai.addView(Ui.body(this, AiCopilot.recommend(this, gameId)));
        ai.addView(Ui.text(this, "Próxima prueba: " + AiCopilot.label(AiCopilot.nextTrial(this, gameId)), 12.5f, Ui.INK2, false));
        ai.addView(Ui.button(this, "Comparar partidas", false, v -> show("Antes y después", Bench.run(this, gameId))));
        ai.addView(Ui.button(this, "Usar lo mejor ahora", false, v -> show("Hugo", AiCopilot.applyBest(this, gameId))));
        content.addView(ai);

        content.addView(Ui.section(this, Lang.t(this,"Mira adaptativa")));
        LinearLayout dpi = Ui.card(this);
        int own = getResources().getConfiguration().densityDpi;
        int[] values = {0, Math.round(own * 0.85f), Math.round(own * 0.92f), Math.round(own * 1.1f), Math.round(own * 1.2f)};
        dpi.addView(Ui.body(this, "Cambia el tamaño de la interfaz y cómo recorre la mira. Solo en la partida. El tuyo es " + own + "."));
        int sel = 0;
        for (int i = 1; i < values.length; i++) if (cfg.dpi >= 200 && Math.abs(cfg.dpi - values[i]) < Math.abs(cfg.dpi - (sel == 0 ? 10_000 : values[sel]))) sel = i;
        dpi.addView(Gamer.chips(this, new String[]{"Original", String.valueOf(values[1]), String.valueOf(values[2]), String.valueOf(values[3]), String.valueOf(values[4])}, sel, Gamer.VIOLET, 5, i -> save("dpi", values[i])));
        content.addView(dpi);

        content.addView(Ui.section(this, Lang.t(this,"Renderizador del juego")));
        LinearLayout ren = Ui.card(this);
        ren.addView(Ui.body(this, "Driver gráfico que carga Android para este juego."));
        ren.addView(chips(new String[]{Lang.t(this,"Predet."), "ANGLE", "Actualizado"}, new String[]{"default", "angle", "upToDate"}, cfg.renderer, id -> thread(() -> {
            String r = com.argentum.app.core.GraphicsEngine.setDriver(this, game.pkg, id);
            if (r.startsWith("Listo")) db.set(gameId, "renderer", id);
            runOnUiThread(() -> { cfg = db.config(gameId); build(); });
            return r;
        }, "Driver gráfico")));
        content.addView(ren);

        content.addView(Ui.section(this, Lang.t(this,"Resolución y FPS")));
        LinearLayout res = Ui.card(this);
        res.addView(Ui.text(this, "Resolución interna: " + cfg.resScale + " %", 14, Ui.INK2, false));
        android.widget.SeekBar sb = new android.widget.SeekBar(this); sb.setMax(10); sb.setProgress((cfg.resScale - 50) / 5); sb.setContentDescription("Resolución interna del juego");
        sb.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar s, int p, boolean fromUser) {}
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) { db.set(gameId, "fixed_res", 1); save("res_scale", 50 + s.getProgress() * 5); }
        });
        res.addView(sb);
        res.addView(Ui.text(this, "Modo de juego", 15, Ui.SOFT, true));
        res.addView(chips(new String[]{"Auto", Lang.t(this,"Rendimiento"), "Estándar", Lang.t(this,"Batería")}, new String[]{"auto", "performance", "standard", "battery"}, cfg.mode, id -> save("mode", id)));
        res.addView(Ui.text(this, "FPS de este juego", 15, Ui.SOFT, true));
        res.addView(chips(new String[]{Lang.t(this,"Predet."), "30", "60", "90", "120"}, new String[]{"0", "30", "60", "90", "120"}, String.valueOf(cfg.fpsCap), id -> save("fps_cap", Integer.parseInt(id))));
        res.addView(Ui.button(this, "Compilar el juego por adelantado", false, v -> thread(() -> Optimizer.compileGameDex(this, game.pkg, false), "Compilación")));
        res.addView(Ui.button(this, "Informe de partidas", false, v -> show("Reporte", db.report(gameId))));
        res.addView(Ui.button(this, "Aplicar perfil sin abrir el juego", false, v -> thread(() -> Optimizer.applyProfile(this, AiCopilot.runtime(this, gameId)), Lang.t(this,"Perfil aplicado"))));
        res.addView(Ui.button(this, "Reiniciar juego para aplicar", true, v -> thread(() -> {
            String r = ShizukuBridge.exec("am force-stop " + game.pkg);
            return r.startsWith("ERROR") ? r : game.name + " cerrado. Ábrelo para cargar los cambios.";
        }, "Juego reiniciado")));
        content.addView(res);

        content.addView(Ui.section(this, Lang.t(this,"Acciones rápidas")));
        LinearLayout act = Ui.row(this);
        act.addView(Ui.button(this, Lang.t(this,"Optimizar ya"), true, v -> thread(() -> {
            ArgentumDb.Config c = db.config(gameId);
            c.fluidity = "max"; c.mode = "performance"; c.dpi = 0;
            c.plugins = "cpu_boost";
            db.setConfig(c);
            return "Perfil guardado: Hz al máximo y modo rendimiento. Se aplica al abrir " + game.name + ".";
        }, "Juego optimizado")));
        act.addView(Ui.button(this, Lang.t(this,"Reiniciar aprendizaje"), false, v -> Ui.confirm(this, Lang.t(this,"Reiniciar aprendizaje"), "Se borraran las partidas medidas y lo aprendido.", () -> {
            db.resetLearning(gameId); Notify.session(this, game.name + ": aprendizaje reiniciado"); build();
        })));
        act.addView(Ui.button(this, Lang.t(this,"Quitar ajustes"), false, v -> Ui.confirm(this, Lang.t(this,"Quitar ajustes"), "El juego vuelve a sus valores predeterminados.", () -> {
            db.set(gameId, "fluidity", "off"); db.set(gameId, "ai_mode", "off"); db.set(gameId, "dpi", 0);
            db.set(gameId, "fps_cap", 0); db.set(gameId, "plugins", ""); db.set(gameId, "mode", "auto");
            db.set(gameId, "renderer", "default"); cfg = db.config(gameId); build();
        })));
        content.addView(act);

        List<ArgentumDb.Session> recent = db.sessions(gameId, 5);
        if (!recent.isEmpty()) {
            content.addView(Ui.section(this, Lang.t(this,"Últimas partidas")));
            LinearLayout r = Ui.card(this);
            for (ArgentumDb.Session s : recent) r.addView(Ui.text(this, Math.round(s.avgFps) + " FPS · mínimos " + Math.round(s.low1) + " · " + s.jank + " tirones · " + s.duration + "s", 13, Ui.INK2, false));
            content.addView(r);
        }

        LinearLayout footer = Ui.row(this);
        footer.addView(Ui.button(this, Lang.t(this,"Cancelar"), false, v -> finish()));
        footer.addView(Ui.button(this, Lang.t(this,"Jugar"), true, v -> Launcher.launch(this, gameId)));
        footer.addView(Ui.button(this, Lang.t(this,"Arena"), false, v -> { android.content.Intent i = new android.content.Intent(this, PlayActivity.class); i.putExtra("game", gameId); startActivity(i); }));
        content.addView(footer);
    }

    private void choose(String title, String[] opts, Picker p) {
        new android.app.AlertDialog.Builder(this).setTitle(title).setItems(opts, (d, w) -> p.pick(opts[w])).show();
    }

    private void show(String title, String msg) {
        new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show();
    }

    private interface Work { String run(); }

    private void thread(Work work, String title) {
        Ui.toast(this, title + ": ejecutando…");
        new Thread(() -> {
            String res;
            try { res = work.run(); } catch (Throwable t) { res = "ERROR: " + t; }
            final String out = res;
            runOnUiThread(() -> show(title, out));
        }).start();
    }
}
