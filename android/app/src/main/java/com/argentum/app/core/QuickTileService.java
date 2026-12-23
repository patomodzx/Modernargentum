package com.argentum.app.core;

import android.annotation.TargetApi;
import android.content.Context;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import com.argentum.app.db.ArgentumDb;

/** Tile de Ajustes rápidos: optimiza o restaura con un toque. */
@TargetApi(24)
public class QuickTileService extends TileService {
    private static final String PREF = "argentum_tile";

    @Override public void onStartListening() { update(); }

    private boolean optimized(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("on", false); }

    private void update() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean on = optimized(this);
        tile.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(on ? "ARGENTUM: activo" : "Optimizar ya");
        tile.setContentDescription(on ? "Toca para restaurar el sistema" : "Toca para optimizar con Shizuku");
        tile.updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        boolean on = !optimized(this);
        if (on) Optimizer.optimize(this);
        else Optimizer.restore(this);
        getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply();
        Notify.session(this, on ? "Optimización rápida desde Ajustes rapidos" : "Ajustes restaurados desde Ajustes rapidos");
        ArgentumDb.get(this).addEvent("Tile de ajustes rapidos", on ? "Optimizado" : "Restaurado");
        update();
    }
}
