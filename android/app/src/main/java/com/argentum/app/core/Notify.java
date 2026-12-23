package com.argentum.app.core;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;

import com.argentum.app.ArgentumApp;
import com.argentum.app.R;
import com.argentum.app.db.ArgentumDb;
import com.argentum.app.ui.PairingActivity;

/** Notificaciones reales + notificacion interactiva con RemoteInput para emparejamiento ADB sin salir del dialogo. */
public final class Notify {
    public static final String ACTION_PAIR_REPLY = "com.argentum.app.ACTION_ADB_PAIR_REPLY";
    public static final String KEY_PAIR_CODE = "key_pair_code";
    public static final int ID_PAIR_PROMPT = 9001;
    private static int seq = 100;

    private Notify() {}

    public static void send(Context ctx, String channel, String title, String body) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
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

    /**
     * Notificacion interactiva estilo Shizuku: permite escribir el codigo de 6 digitos
     * directamente en la barra de notificaciones sin cerrar "Emparejar dispositivo con código".
     */
    public static void startPairingReplyPrompt(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        PrivilegeEngine.startMdnsDiscovery(ctx);

        RemoteInput remoteInput = new RemoteInput.Builder(KEY_PAIR_CODE)
                .setLabel("Código de 6 dígitos")
                .build();

        Intent replyIntent = new Intent(ctx, AdbPairingReceiver.class);
        replyIntent.setAction(ACTION_PAIR_REPLY);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE;
        PendingIntent replyPending = PendingIntent.getBroadcast(ctx, 77, replyIntent, flags);

        Notification.Action action = new Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(ctx, R.drawable.ic_argentum),
                "Introducir código",
                replyPending
        ).addRemoteInput(remoteInput).build();

        Intent openIntent = new Intent(ctx, PairingActivity.class);
        PendingIntent openPending = PendingIntent.getActivity(ctx, 78, openIntent, PendingIntent.FLAG_IMMUTABLE);

        Notification n = new Notification.Builder(ctx, ArgentumApp.CH_PAIRING)
                .setSmallIcon(R.drawable.ic_argentum)
                .setContentTitle("ARGENTUM · Emparejamiento ADB listo")
                .setContentText("Abre 'Emparejar dispositivo con código' y responde aquí con los 6 dígitos.")
                .setOngoing(true)
                .setContentIntent(openPending)
                .addAction(action)
                .build();
        nm.notify(ID_PAIR_PROMPT, n);
        ArgentumDb.get(ctx).addEvent("Notificación interactiva ADB", "Esperando código de 6 dígitos desde la barra.");
    }

    public static void updatePairingPromptResult(Context ctx, String title, String body, boolean ongoing) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Intent openIntent = new Intent(ctx, PairingActivity.class);
        PendingIntent openPending = PendingIntent.getActivity(ctx, 78, openIntent, PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(ctx, ArgentumApp.CH_PAIRING)
                .setSmallIcon(R.drawable.ic_argentum)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setOngoing(ongoing)
                .setAutoCancel(!ongoing)
                .setContentIntent(openPending)
                .build();
        nm.notify(ID_PAIR_PROMPT, n);
        ArgentumDb.get(ctx).addEvent(title, body);
    }

    public static void pairing(Context ctx, String body) { send(ctx, ArgentumApp.CH_PAIRING, "Emparejamiento ADB completado", body); }
    public static void connected(Context ctx, String body) { send(ctx, ArgentumApp.CH_PAIRING, "Dispositivo ADB conectado", body); }
    public static void learned(Context ctx, String body) { send(ctx, ArgentumApp.CH_SESSION, "Hugo aprendió algo nuevo", body); }
    public static void session(Context ctx, String body) { send(ctx, ArgentumApp.CH_SESSION, "Partida medida", body); }
    public static void monitor(Context ctx, String body) { send(ctx, ArgentumApp.CH_MONITOR, "Detección automática", body); }
    public static void test(Context ctx) { send(ctx, ArgentumApp.CH_PAIRING, "Notificación de prueba", "Canal argentum_pairing activo: así se ve el aviso de emparejamiento."); }
}
