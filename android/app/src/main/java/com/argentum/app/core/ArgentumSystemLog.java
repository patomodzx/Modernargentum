package com.argentum.app.core;

import android.content.Context;

import com.argentum.app.db.ArgentumDb;

/** Registro de eventos en la base de datos, sin romper nada si falla. */
final class ArgentumSystemLog {
    private ArgentumSystemLog() {}

    static void add(Context c, String title, String body) {
        try { ArgentumDb.get(c).addEvent(title, body); } catch (Throwable ignored) {}
    }
}
