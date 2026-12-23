package com.argentum.app.core;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import com.argentum.app.db.ArgentumDb;
import com.argentum.app.ui.LaunchFxActivity;
import com.argentum.app.ui.PlayActivity;

/** Abre el juego real instalado despues de aplicar su perfil, plantillas y animacion gamer. Nunca abre un HTML. */
public final class Launcher {
    private Launcher() {}

    public static String activeGame(Context c) { return GameSession.activeGame(c); }

    public static void launch(Activity a, String gameId) {
        ArgentumDb db = ArgentumDb.get(a);
        ArgentumDb.Game g = db.game(gameId);
        if (g == null) { Toast.makeText(a, "Juego no encontrado", Toast.LENGTH_SHORT).show(); return; }
        Intent launchIntent = a.getPackageManager().getLaunchIntentForPackage(g.pkg);
        if (launchIntent == null) {
            Toast.makeText(a, g.name + " no esta instalado: abriendo la arena de práctica", Toast.LENGTH_LONG).show();
            Intent arena = new Intent(a, PlayActivity.class);
            arena.putExtra("game", gameId);
            a.startActivity(arena);
            return;
        }
        String fx = ThemeEngine.launchFx(a);
        if (!"none".equals(fx)) {
            Intent fxIntent = new Intent(a, LaunchFxActivity.class);
            fxIntent.putExtra("game", gameId);
            a.startActivity(fxIntent);
            a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            return;
        }
        launchDirect(a, gameId);
    }

    public static void launchDirect(Activity a, String gameId) {
        ArgentumDb db = ArgentumDb.get(a);
        ArgentumDb.Game g = db.game(gameId);
        if (g == null) return;
        Intent i = a.getPackageManager().getLaunchIntentForPackage(g.pkg);
        if (i == null) return;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        Context app = a.getApplicationContext();
        if (Optimizer.usageAccess(app)) { AutoDetectService.setEnabled(app, true); AutoDetectService.start(app); }
        new Thread(() -> {
            // Resolución, driver y modo solo se leen al arrancar: hay que aplicarlos antes.
            String log = GameSession.start(app, gameId);
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                Toast.makeText(app, log.split("\n")[0], Toast.LENGTH_SHORT).show();
                try { app.startActivity(i); } catch (Throwable t) {
                    Toast.makeText(app, "No se pudo abrir " + g.name, Toast.LENGTH_LONG).show();
                }
            });
        }, "argentum-launch").start();
    }

    /** Al volver a ARGENTUM sin detección automática, la partida se da por terminada. */
    public static void restoreIfNeeded(Context c) {
        if (Optimizer.usageAccess(c) && AutoDetectService.enabled(c)) return;
        GameSession.recover(c.getApplicationContext());
    }
}
