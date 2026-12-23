package com.argentum.app.core;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Calidad de la conexión medida con ping, y DNS privado con comprobación. */
public final class NetProbe {
    public static final String[][] DNS = {
        {"", "El de tu red"}, {"one.one.one.one", "Cloudflare"}, {"dns.google", "Google"},
        {"dns.quad9.net", "Quad9"}, {"dns.adguard-dns.com", "AdGuard"}
    };

    public static final class Result {
        public int avg = -1, jitter = -1, loss = 100;
        public String verdict() {
            if (avg < 0) return "Sin respuesta";
            if (loss > 5) return "Pierdes paquetes: acércate al router o usa datos";
            if (jitter > 25) return "Ping inestable: notarás tirones de red";
            return avg < 50 ? "Muy buena para jugar" : avg < 100 ? "Buena" : "Alta: elige un servidor más cercano";
        }
    }

    private NetProbe() {}

    static Result parse(String out) {
        Result r = new Result();
        List<Float> times = new ArrayList<>();
        Matcher m = Pattern.compile("time=([0-9.]+)").matcher(out);
        while (m.find()) times.add(Float.parseFloat(m.group(1)));
        Matcher l = Pattern.compile("([0-9.]+)% packet loss").matcher(out);
        if (l.find()) r.loss = Math.round(Float.parseFloat(l.group(1)));
        if (times.isEmpty()) return r;
        float sum = 0, diff = 0;
        for (float t : times) sum += t;
        for (int i = 1; i < times.size(); i++) diff += Math.abs(times.get(i) - times.get(i - 1));
        r.avg = Math.round(sum / times.size());
        r.jitter = times.size() < 2 ? 0 : Math.round(diff / (times.size() - 1));
        return r;
    }

    /** No necesita permisos especiales. */
    public static Result ping(String host, int count) {
        Process p = null;
        try {
            p = new ProcessBuilder("ping", "-c", String.valueOf(count), "-i", "0.3", "-W", "2", host).redirectErrorStream(true).start();
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
            return parse(sb.toString());
        } catch (Throwable t) {
            return new Result();
        } finally {
            if (p != null) p.destroy();
        }
    }

    public static String currentDns() {
        if (!"hostname".equals(Journal.getSetting("global", "private_dns_mode"))) return "";
        String h = Journal.getSetting("global", "private_dns_specifier");
        return h == null ? "" : h;
    }

    /** Cambia el DNS y lo prueba; si no resuelve nombres, vuelve al anterior para no dejarte sin internet. */
    public static String setDns(Context c, String host) {
        if (!ShizukuBridge.isReady()) return "Conecta Shizuku o ADB";
        if (host.isEmpty()) {
            Journal.revert(c, "set:global:private_dns_mode");
            Journal.revert(c, "set:global:private_dns_specifier");
            return "DNS de tu red restaurado";
        }
        Journal.setting(c, "global", "private_dns_specifier", host, "DNS privado");
        Journal.setting(c, "global", "private_dns_mode", "hostname", "DNS privado (modo)");
        for (int i = 0; i < 4; i++) {
            try {
                Thread.sleep(1500);
                java.net.InetAddress.getByName("t" + System.nanoTime() + ".example.com");
                return "DNS activo";
            } catch (java.net.UnknownHostException e) {
                // El dominio inventado no existe: hay que preguntar por uno real.
                try { java.net.InetAddress.getByName("www.android.com"); return "DNS activo y comprobado"; } catch (Exception ignored) {}
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
        Journal.revert(c, "set:global:private_dns_mode");
        Journal.revert(c, "set:global:private_dns_specifier");
        return "Ese DNS no funciona en esta red: dejé el que tenías";
    }
}
