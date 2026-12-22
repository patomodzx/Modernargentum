package com.argentum.app.ui;

import com.argentum.app.core.Lang;
import com.argentum.app.core.Bench;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.argentum.app.core.AdbWifi;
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
    private static final String[] PLUGINS = {"gpu_boost", "cpu_boost", "touch_boost", "thermal_guard", "net_neutral", "anim_half", "standby_clear", "dnd"};
    private static final String[] PACK = {"GPU Boost", "CPU Boost", "Touch Boost", "Red neutra", "Termal Guard", "Audio adrenalina", "Ping estable", "Animaciones 0.5x", "Sin cambios de tasa", "Apps en standby", "Brillo adaptativo", "Estabilizador de pantalla", "Hz fijo del juego", "Sonido sin latencia", "Vibracion reducida", "Fondo limpio", "Memoria comprimida", "Sin calentamiento", "Prioridad de red", "Deshizo restricciones"};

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

        content.addView(Ui.section(this, "Perfil por genero"));
        LinearLayout g = Ui.card(this);
        g.addView(Ui.kv(this, "Genero", game.genre));
        g.addView(Ui.kv(this, "Paquete", PACK.length + " de " + PACK.length + " activos"));
        g.addView(Ui.button(this, "Cambiar genero", false, v -> choose("Genero", new String[]{"fps", "battle", "sandbox", "moba", "racing"}, id -> {
            db.setGenre(game.id, id);
            game = db.game(gameId);
            Ui.toast(this, "Genero: " + id);
            build();
        })));
        g.addView(Ui.button(this, "Ver paquete", false, v -> show("Paquete de ajustes", String.join("\n• ", PACK))));
        content.addView(g);

        content.addView(Ui.section(this, Lang.t(this,"Fluidez")));
        LinearLayout f = Ui.card(this);
        f.addView(Ui.text(this, "Apagada en este juego: " + cfg.fluidity, 15, Ui.INK, true));
        f.addView(chips(new String[]{Lang.t(this,"Apagado"), "Equilibrado", "Fluido", "Maximo"}, new String[]{"off", "balanced", "smooth", "max"}, cfg.fluidity, id -> save("fluidity", id)));
        ArgentumDb.Stats st = db.stats(gameId);
        f.addView(Ui.body(this, st.count == 0 ? "Ninguna partida medida aun." : st.count + " partidas: " + Math.round(st.avgFps) + " FPS · 1% low " + Math.round(st.low1) + " · " + st.jank + " tirones"));
        content.addView(f);

        content.addView(Ui.section(this, Lang.t(this,"Plugins de la partida")));
        LinearLayout pl = Ui.card(this);
        pl.addView(Ui.body(this, "Se activan al empezar la partida y se apagan al terminar."));
        List<String> chosen = cfg.plugins.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(cfg.plugins.split(",")));
        pl.addView(Ui.text(this, chosen.isEmpty() ? "Ningun plugin elegido" : String.join(" · ", chosen), 14, Ui.INK2, true));
        pl.addView(Ui.button(this, "Elegir plugins", true, v -> {
            boolean[] checked = new boolean[PLUGINS.length];
            for (int i = 0; i < PLUGINS.length; i++) checked[i] = chosen.contains(PLUGINS[i]);
            new android.app.AlertDialog.Builder(this).setTitle(Lang.t(this,"Plugins de la partida"))
                .setMultiChoiceItems(PLUGINS, checked, (d, which, on) -> checked[which] = on)
                .setPositiveButton("Guardar", (d, w) -> {
                    List<String> sel = new ArrayList<>();
                    for (int i = 0; i < PLUGINS.length; i++) if (checked[i]) sel.add(PLUGINS[i]);
                    save("plugins", String.join(",", sel));
                }).setNegativeButton(Lang.t(this,"Cancelar"), null).show();
        }));
        content.addView(pl);

        content.addView(Ui.section(this, "Hugo en este juego"));
        LinearLayout ai = Ui.card(this);
        ai.addView(Ui.text(this, "Copiloto IA", 16, Ui.SOFT, true));
        ai.addView(chips(new String[]{Lang.t(this,"Apagado"), "Aprender", Lang.t(this,"Usar lo mejor")}, new String[]{"off", "learn", "best"}, cfg.aiMode, id -> save("ai_mode", id)));
        ArgentumDb.Memory m = db.memory(gameId);
        ai.addView(Ui.body(this, m.best.isEmpty() ? "Aun no aprendio nada: elige Aprender y juega unas partidas." : "Aprendido: " + m.note + " (" + m.attempts + " intentos)"));
        ai.addView(Ui.body(this, AiCopilot.recommend(this, gameId)));
        ai.addView(Ui.button(this, "Hablar con la IA", false, v -> show("Hugo", AiCopilot.recommend(this, gameId) + "\n\nSiguiente prueba: " + AiCopilot.label(AiCopilot.nextTrial(this, gameId)))));
        ai.addView(Ui.button(this, "Corregir (autorreparacion)", false, v -> thread(() -> {
            Optimizer.restore(this);
            return "Verificaciones: Hz fijos, animaciones, standby, canal de notificaciones recreado.";
        }, Lang.t(this,"Corregir"))));
        ai.addView(Ui.button(this, "Usar lo mejor ahora", false, v -> show("Hugo", AiCopilot.applyBest(this, gameId))));
        content.addView(ai);

        content.addView(Ui.section(this, Lang.t(this,"Mira adaptativa")));
        LinearLayout dpi = Ui.card(this);
        dpi.addView(Ui.body(this, "DPI pequeno solo mientras el juego esta en pantalla; vuelve al salir."));
        dpi.addView(chips(new String[]{"Apagada", "100", "200", "300"}, new String[]{"0", "100", "200", "300"}, String.valueOf(cfg.dpi > 300 ? 300 : cfg.dpi >= 200 ? 200 : cfg.dpi >= 100 ? 100 : 0), id -> save("dpi", Integer.parseInt(id))));
        LinearLayout fine = Ui.row(this);
        fine.addView(Ui.button(this, "-10", false, v -> save("dpi", Math.max(0, cfg.dpi - 10))));
        fine.addView(Ui.text(this, "Ajuste fino " + cfg.dpi + " DPI", 14, Ui.INK, true));
        fine.addView(Ui.button(this, "+10", false, v -> save("dpi", Math.min(400, cfg.dpi == 0 ? 100 : cfg.dpi + 10))));
        dpi.addView(fine);
        content.addView(dpi);

        content.addView(Ui.section(this, Lang.t(this,"Renderizador del juego")));
        LinearLayout ren = Ui.card(this);
        ren.addView(Ui.body(this, "Driver grafico que carga Android para este juego."));
        ren.addView(chips(new String[]{Lang.t(this,"Predet."), "ANGLE", "Actualizado"}, new String[]{"default", "angle", "upToDate"}, cfg.renderer, id -> save("renderer", id)));
        content.addView(ren);

        content.addView(Ui.section(this, Lang.t(this,"Resolucion y FPS")));
        LinearLayout res = Ui.card(this);
        res.addView(Ui.switchLine(this, "Fijar resolucion", cfg.fixedRes == 1 ? "Nada automatico cambia la resolucion" : "El calor y la bateria pueden cambiarla", cfg.fixedRes == 1, (b, on) -> save("fixed_res", on ? 1 : 0)));
        res.addView(Ui.text(this, "Render al " + cfg.resScale + " % de los pixeles por lado", 14, Ui.INK2, false));
        android.widget.SeekBar sb = new android.widget.SeekBar(this); sb.setMax(10); sb.setProgress((cfg.resScale - 50) / 5);
        sb.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar s, int p, boolean fromUser) {}
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) { save("res_scale", 50 + s.getProgress() * 5); }
        });
        res.addView(sb);
        res.addView(Ui.text(this, "Modo de juego", 15, Ui.SOFT, true));
        res.addView(chips(new String[]{"Auto", Lang.t(this,"Rendimiento"), "Estandar", Lang.t(this,"Bateria")}, new String[]{"auto", "performance", "standard", "battery"}, cfg.mode, id -> save("mode", id)));
        res.addView(Ui.text(this, "FPS de este juego", 15, Ui.SOFT, true));
        res.addView(chips(new String[]{Lang.t(this,"Predet."), "30", "45", "60", "90"}, new String[]{"0", "30", "45", "60", "90"}, String.valueOf(cfg.fpsCap), id -> save("fps_cap", Integer.parseInt(id))));
        res.addView(Ui.button(this, "Verificar ahora (adb devices)", false, v -> thread(() -> AdbWifi.verify(this), Lang.t(this,"Verificacion"))));
        res.addView(Ui.button(this, "Comparar A/B (benchmark real)", false, v -> thread(() -> Bench.run(this, gameId), "Comparativa A/B")));
        res.addView(Ui.button(this, "Compilar juego (ART/DEX speed-profile)", false, v -> thread(() -> Optimizer.compileGameDex(this, game.pkg, false), "ART/DEX Compile")));
        res.addView(Ui.button(this, "Termales y frecuencias CPU", false, v -> thread(com.argentum.app.core.HugoBrain::thermalsReport, "Diagnostico termico")));
        res.addView(Ui.button(this, "Reporte de sesion", false, v -> show("Reporte", db.report(gameId))));
        res.addView(Ui.button(this, "Aplicar perfil sin abrir el juego", false, v -> thread(() -> Optimizer.applyProfile(this, AiCopilot.runtime(this, gameId)), Lang.t(this,"Perfil aplicado"))));
        res.addView(Ui.button(this, "Reiniciar juego para aplicar", true, v -> thread(() -> {
            String r = ShizukuBridge.exec("am force-stop " + game.pkg);
            return "am force-stop " + game.pkg + ": " + r;
        }, "Juego reiniciado")));
        content.addView(res);

        content.addView(Ui.section(this, Lang.t(this,"Acciones rapidas")));
        LinearLayout act = Ui.row(this);
        act.addView(Ui.button(this, Lang.t(this,"Optimizar ya"), true, v -> thread(() -> {
            ArgentumDb.Config c = db.config(gameId);
            c.fluidity = "smooth"; c.mode = "performance"; c.dpi = game.genre.equals("fps") || game.genre.equals("battle") ? 200 : 0;
            c.plugins = game.genre.equals("fps") ? "gpu_boost,touch_boost,thermal_guard" : "cpu_boost,standby_clear,thermal_guard";
            db.setConfig(c);
            return Optimizer.optimize(this);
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
            content.addView(Ui.section(this, Lang.t(this,"Ultimas partidas")));
            LinearLayout r = Ui.card(this);
            for (ArgentumDb.Session s : recent) r.addView(Ui.text(this, Math.round(s.avgFps) + " FPS · 1% low " + Math.round(s.low1) + " · " + s.jank + " tirones · " + s.duration + "s", 13, Ui.INK2, false));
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
