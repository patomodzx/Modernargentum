package com.argentum.app;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

public class ArgentumApp extends Application {
    public static final String CH_PAIRING = "argentum_pairing";
    public static final String CH_SESSION = "argentum_session";
    public static final String CH_MONITOR = "argentum_monitor";

    @Override
    public void onCreate() {
        super.onCreate();
        createChannels();
    }

    private void createChannels() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        channel(nm, CH_PAIRING, getString(R.string.channel_pairing_name), NotificationManager.IMPORTANCE_HIGH, "Emparejamiento ADB y conexión Shizuku");
        channel(nm, CH_SESSION, getString(R.string.channel_session_name), NotificationManager.IMPORTANCE_DEFAULT, "Resultado de partidas y aprendizaje de IA");
        channel(nm, CH_MONITOR, getString(R.string.channel_monitor_name), NotificationManager.IMPORTANCE_LOW, "Detección automática de juegos");
    }

    private void channel(NotificationManager nm, String id, String name, int importance, String desc) {
        NotificationChannel c = new NotificationChannel(id, name, importance);
        c.setDescription(desc);
        c.enableVibration(true);
        c.setShowBadge(true);
        nm.createNotificationChannel(c);
    }
}
