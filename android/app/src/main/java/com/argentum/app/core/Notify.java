package com.argentum.app.core;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.argentum.app.ArgentumApp;
import com.argentum.app.R;
import com.argentum.app.db.ArgentumDb;
import com.argentum.app.ui.PairingActivity;

/** Notificaciones reales. El canal de alta importancia se crea en ArgentumApp.onCreate(). */
public final class Notify {
    private static int seq = 100;

    private Notify() {}

    public static void send(Context ctx, String channel, String title, String body) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        Intent i = new Intent(ctx, PairingActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(ctx, channel)
                .setSmallIcon(R.drawable.ic_argentum)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build();
        nm.notify(seq++, n);
        ArgentumDb.get(ctx).addEvent(title, body);
    }

    public static void pairing(Context ctx, String body) { send(ctx, ArgentumApp.CH_PAIRING, "Emparejamiento ADB completado", body); }
    public static void connected(Context ctx, String body) { send(ctx, ArgentumApp.CH_PAIRING, "Dispositivo ADB conectado", body); }
    public static void learned(Context ctx, String body) { send(ctx, ArgentumApp.CH_SESSION, "Hugo aprendio algo nuevo", body); }
    public static void session(Context ctx, String body) { send(ctx, ArgentumApp.CH_SESSION, "Partida medida", body); }
    public static void monitor(Context ctx, String body) { send(ctx, ArgentumApp.CH_MONITOR, "Deteccion automatica", body); }
    public static void test(Context ctx) { send(ctx, ArgentumApp.CH_PAIRING, "Notificacion de prueba", "Canal argentum_pairing activo: asi se ve el aviso de emparejamiento."); }
}
