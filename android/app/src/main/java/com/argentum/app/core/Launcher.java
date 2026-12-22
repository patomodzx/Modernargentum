package com.argentum.app.core;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Toast;

import com.argentum.app.db.ArgentumDb;
import com.argentum.app.ui.PlayActivity;

/** Abre el juego real instalado despues de aplicar su perfil. Nunca abre un HTML. */
public final class Launcher {
    private static final String PREF = "argentum_active";

    private Launcher() {}

    public static String activeGame(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("game", ""); }
    public static void clearActive(Context c) { c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove("game").apply(); }

    public static void launch(Activity a, String gameId) {
        ArgentumDb db = ArgentumDb.get(a);
        ArgentumDb.Game g = db.game(gameId);
        if (g == null) { Toast.makeText(a, "Juego no encontrado", Toast.LENGTH_SHORT).show(); return; }
        Intent i = a.getPackageManager().getLaunchIntentForPackage(g.pkg);
        if (i == null) {
            Toast.makeText(a, g.name + " no esta instalado: abriendo la arena de practica", Toast.LENGTH_LONG).show();
            Intent arena = new Intent(a, PlayActivity.class); arena.putExtra("game", gameId); a.startActivity(arena);
            return;
        }
        final ArgentumDb.Config cfg = AiCopilot.runtime(a, gameId);
        a.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("game", gameId).apply();
        new Thread(() -> {
            String log = Optimizer.applyProfile(a, cfg);
            a.runOnUiThread(() -> {
                Toast.makeText(a, g.name + ": " + log.split("\n")[0], Toast.LENGTH_SHORT).show();
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                try { a.startActivity(i); } catch (Throwable t) {
                    Toast.makeText(a, "No se pudo abrir: " + t.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    public static void restoreIfNeeded(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        if (!p.getString("game", "").isEmpty()) {
            Optimizer.restore(c);
            p.edit().remove("game").apply();
        }
    }
}
