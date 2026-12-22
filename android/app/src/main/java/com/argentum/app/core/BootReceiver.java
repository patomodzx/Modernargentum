package com.argentum.app.core;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restaura servicios de vigilancia y depuración inalámbrica al reiniciar el teléfono si el usuario lo activó. */
public class BootReceiver extends BroadcastReceiver {
    private static final String PREF = "argentum_boot";

    public static boolean enabled(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("on", false); }
    public static void setEnabled(Context c, boolean on) { c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply(); }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        if (!enabled(context)) return;
        try {
            if (AutoDetectService.enabled(context)) AutoDetectService.start(context);
            if (HugoService.enabled(context) && HugoService.canDraw(context)) HugoService.start(context);
            if (PrivilegeEngine.isPrivileged()) {
                new Thread(() -> AdbWifi.enable(context)).start();
            }
        } catch (Throwable ignored) {}
    }
}
