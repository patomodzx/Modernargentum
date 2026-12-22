package com.argentum.app.core;

import android.content.Context;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Depuracion inalámbrica real: habilita, empareja, conecta y verifica con el binario adb del equipo. */
public final class AdbWifi {
    private AdbWifi() {}

    public static String enable(Context c) {
        String a = ShizukuBridge.exec("settings put global adb_wifi_enabled 1");
        String b = ShizukuBridge.exec("getprop service.adb.tls.port");
        return "adb_wifi_enabled=1 (" + a + ")\nPuerto de conexion: " + b.trim();
    }

    public static String status(Context c) {
        return "adb_wifi_enabled=" + ShizukuBridge.exec("settings get global adb_wifi_enabled").trim()
                + "\nservice.adb.tls.port=" + ShizukuBridge.exec("getprop service.adb.tls.port").trim()
                + "\nadb=" + ShizukuBridge.exec("which adb").trim()
                + "\n" + ShizukuBridge.exec("adb devices").trim();
    }

    /** Busca el puerto publicado por mDNS para el servicio _adb-tls-pairing._tcp. */
    public static String pairingPort() {
        String out = ShizukuBridge.exec("adb mdns services");
        Matcher m = Pattern.compile("_adb-tls-pairing\\._tcp[^0-9]*(\\d{4,5})").matcher(out);
        if (m.find()) return m.group(1);
        Matcher m2 = Pattern.compile(":(\\d{4,5})").matcher(out);
        return m2.find() ? m2.group(1) : "";
    }

    public static String pair(Context c, String code) {
        if (code == null || !code.matches("\\d{6}")) return "ERROR: el codigo debe tener 6 digitos.";
        if (ShizukuBridge.exec("which adb").contains("ERROR") || ShizukuBridge.exec("which adb").trim().isEmpty()) {
            return "ERROR: este telefono no trae el binario adb. Usa 'Emparejar dispositivo con codigo' en Opciones de desarrollador y escribe el codigo alli.";
        }
        String port = pairingPort();
        if (port.isEmpty()) return "ERROR: no encontre el puerto de emparejamiento. Abre 'Emparejar dispositivo con codigo' y vuelve a intentar.";
        String res = ShizukuBridge.exec("adb pair 127.0.0.1:" + port + " " + code);
        if (!res.toLowerCase().contains("success")) return "adb pair: " + res;
        Notify.pairing(c, "Clave inalámbrica guardada en el puerto " + port + ". Ya puedes conectar el dispositivo.");
        return "OK: " + res;
    }

    public static String connect(Context c) {
        String port = ShizukuBridge.exec("getprop service.adb.tls.port").trim();
        if (!port.matches("\\d{4,5}")) return "ERROR: activa primero la Depuracion por Wi-Fi (puerto no disponible).";
        String res = ShizukuBridge.exec("adb connect 127.0.0.1:" + port);
        if (!res.toLowerCase().contains("connected")) return "adb connect: " + res;
        Notify.connected(c, "adb connect 127.0.0.1:" + port + " → device. Puente Shizuku + ADB listo.");
        return "OK: " + res;
    }

    public static String verify(Context c) {
        return "shizuku uid=" + ShizukuBridge.uid() + " api=" + ShizukuBridge.version() + "\n" + ShizukuBridge.exec("adb devices").trim();
    }
}
