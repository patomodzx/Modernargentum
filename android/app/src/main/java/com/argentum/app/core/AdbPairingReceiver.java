package com.argentum.app.core;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/** Recibe el código de 6 dígitos directamente desde la notificación RemoteInput y ejecuta adb pair + connect. */
public class AdbPairingReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Notify.ACTION_PAIR_REPLY.equals(intent.getAction())) return;
        Bundle results = RemoteInput.getResultsFromIntent(intent);
        if (results == null) return;
        CharSequence raw = results.getCharSequence(Notify.KEY_PAIR_CODE);
        final String code = raw == null ? "" : raw.toString().replaceAll("\\D", "");
        final PendingResult pr = goAsync();
        new Thread(() -> {
            try {
                if (code.length() != 6) {
                    Notify.updatePairingPromptResult(context, "Código inválido", "Debe tener exactamente 6 dígitos. Vuelve a intentar.", false);
                    return;
                }
                String pairRes = AdbWifi.pair(context, code);
                if (pairRes.startsWith("OK")) {
                    String connRes = AdbWifi.connect(context);
                    Notify.updatePairingPromptResult(context, "ARGENTUM ADB conectado", pairRes + "\n" + connRes, false);
                } else {
                    Notify.updatePairingPromptResult(context, "Error de emparejamiento", pairRes, false);
                }
            } finally {
                pr.finish();
            }
        }).start();
    }
}
