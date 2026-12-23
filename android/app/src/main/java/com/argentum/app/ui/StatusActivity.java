package com.argentum.app.ui;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.core.AppTemplates;
import com.argentum.app.core.GraphicsEngine;
import com.argentum.app.core.HugoBrain;
import com.argentum.app.core.NetProbe;
import com.argentum.app.core.PrivilegeEngine;
import com.argentum.app.core.ShizukuBridge;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Temperatura, carga, red y apps que más memoria ocupan, en directo. */
public class StatusActivity extends Activity {
    private static final String[] THERMAL = {"Normal", "Templado", "Caliente", "Frenando por calor", "Muy caliente", "Crítico", "Apagado inminente"};
    private final Handler h = new Handler(Looper.getMainLooper());
    private TextView temp, power, detail, net;
    private Fx.Graph tempGraph, powerGraph;
    private LinearLayout apps;
    private int dns = -1;

    private final Runnable tick = new Runnable() {
        @Override public void run() { read(); h.postDelayed(this, 2000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout content = Ui.screen(this, "Combat");
        content.addView(Gamer.header(this, "EN DIRECTO", "ESTADO", "Lecturas de los sensores del teléfono, cada 2 segundos.", Gamer.LIME));

        LinearLayout heat = Gamer.card(this, Gamer.AMBER);
        heat.addView(Gamer.label(this, "TEMPERATURA DE LA BATERÍA", Gamer.AMBER));
        temp = Ui.text(this, "—", 24, Ui.INK, true);
        heat.addView(temp);
        tempGraph = new Fx.Graph(this, Gamer.AMBER, 2f);
        heat.addView(tempGraph, new LinearLayout.LayoutParams(-1, Ui.dp(this, 84)));
        heat.addView(Ui.button(this, "Ver sensores y núcleos", false, v -> Gamer.bg(this, HugoBrain::thermalsReport, r -> Gamer.report(this, "Sensores", r))));
        content.addView(heat);

        LinearLayout pw = Gamer.card(this, Gamer.LIME);
        pw.addView(Gamer.label(this, "CONSUMO Y CARGA", Gamer.LIME));
        power = Ui.text(this, "—", 24, Ui.INK, true);
        pw.addView(power);
        powerGraph = new Fx.Graph(this, Gamer.LIME, 200f);
        pw.addView(powerGraph, new LinearLayout.LayoutParams(-1, Ui.dp(this, 84)));
        detail = Ui.text(this, "", 12.5f, Ui.INK2, false);
        pw.addView(detail);
        content.addView(pw);

        LinearLayout n = Gamer.card(this, Gamer.CYAN);
        n.addView(Gamer.label(this, "RED", Gamer.CYAN));
        net = Ui.text(this, "Mide 20 paquetes: latencia, variación y pérdidas.", 14, Ui.INK2, false);
        n.addView(net);
        n.addView(Ui.button(this, "Medir conexión", true, v -> {
            net.setText("Midiendo…");
            Gamer.bg(this, () -> NetProbe.ping("1.1.1.1", 20), r -> net.setText(r.avg < 0 ? r.verdict()
                    : r.avg + " ms · varía ±" + r.jitter + " ms · pierde " + r.loss + " %\n" + r.verdict()));
        }));
        n.addView(Gamer.label(this, "DNS PRIVADO", Gamer.CYAN));
        LinearLayout holder = Ui.column(this, 0);
        n.addView(holder);
        n.addView(Ui.text(this, "Abre conexiones más rápido; no baja el ping de la partida. Si no funciona en tu red, vuelve solo.", 11.5f, Ui.INK3, false));
        content.addView(n);
        dnsChips(holder);
        Gamer.bg(this, () -> ShizukuBridge.isReady() ? NetProbe.currentDns() : "", cur -> {
            for (int i = 0; i < NetProbe.DNS.length; i++) if (NetProbe.DNS[i][0].equals(cur)) dns = i;
            dnsChips(holder);
        });

        LinearLayout a = Gamer.card(this, Gamer.VIOLET);
        a.addView(Gamer.label(this, "APPS QUE MÁS MEMORIA USAN", Gamer.VIOLET));
        apps = Ui.column(this, 0);
        a.addView(apps);
        content.addView(a);
        loadApps();
    }

    private void dnsChips(LinearLayout holder) {
        holder.removeAllViews();
        String[] names = new String[NetProbe.DNS.length];
        for (int i = 0; i < names.length; i++) names[i] = NetProbe.DNS[i][1];
        holder.addView(Gamer.chips(this, names, dns, Gamer.CYAN, 3, i -> {
            Ui.toast(this, "Probando " + names[i] + "…");
            Gamer.bg(this, () -> NetProbe.setDns(this, NetProbe.DNS[i][0]), r -> {
                Ui.toast(this, r);
                if (r.startsWith("DNS")) dns = i;
                dnsChips(holder);
            });
        }));
    }

    private void read() {
        Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b == null) return;
        float t = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
        int mv = b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
        boolean charging = b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        PowerManager pm = getSystemService(PowerManager.class);
        int st = Math.max(0, Math.min(THERMAL.length - 1, pm.getCurrentThermalStatus()));
        temp.setText(t <= 0 ? "Sin sensor" : String.format(java.util.Locale.getDefault(), "%.1f °C · %s", t, THERMAL[st]));
        temp.setTextColor(st >= 3 || t >= 43 ? Ui.BAD : t >= 39 ? Ui.WARN : Ui.INK);
        if (t > 0) tempGraph.add(t);

        BatteryManager bm = getSystemService(BatteryManager.class);
        long raw = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        if (raw == Long.MIN_VALUE || raw == 0) power.setText("Tu teléfono no informa del consumo");
        else {
            // Unos fabricantes dan µA y otros mA.
            float ma = Math.abs(raw) > 20_000 ? raw / 1000f : raw;
            ma = Math.abs(ma) * (charging ? 1 : -1);
            power.setText(Math.round(ma) + " mA · " + String.format(java.util.Locale.getDefault(), "%.1f W", Math.abs(ma) * mv / 1_000_000f));
            powerGraph.add(ma);
        }
        long left = bm.computeChargeTimeRemaining();
        detail.setText(level + " % · " + mv + " mV · " + (charging ? left > 0 ? "llena en " + left / 60000 + " min" : "cargando" : "usando batería"));
    }

    private void loadApps() {
        if (!ShizukuBridge.isReady()) { apps.addView(Ui.text(this, "Conecta Shizuku o ADB para verlas.", 13, Ui.INK3, false)); return; }
        Gamer.bg(this, () -> {
            List<String[]> out = new ArrayList<>();
            for (String line : PrivilegeEngine.run("ps -A -o RSS,NAME -k -RSS | head -n 60").out.split("\n")) {
                String[] f = line.trim().split("\\s+");
                if (f.length < 2 || !GraphicsEngine.validPackage(f[1]) || f[1].equals(getPackageName()) || out.size() >= 6) continue;
                try {
                    ApplicationInfo ai = getPackageManager().getApplicationInfo(f[1], 0);
                    if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                    out.add(new String[]{f[1], ai.loadLabel(getPackageManager()).toString(), String.valueOf(Long.parseLong(f[0]) / 1024)});
                } catch (Exception ignored) {}
            }
            return out;
        }, list -> {
            apps.removeAllViews();
            if (list.isEmpty()) apps.addView(Ui.text(this, "Ninguna app tuya está ocupando memoria.", 13, Ui.INK2, false));
            for (String[] x : list) {
                Set<String> black = AppTemplates.blacklist(this);
                boolean paused = black.contains(x[0]);
                apps.addView(Ui.kv(this, x[1], x[2] + " MB"));
                apps.addView(Gamer.pair(this,
                        Ui.button(this, "Cerrar", false, v -> Gamer.bg(this, () -> PrivilegeEngine.run("am force-stop " + x[0]).ok(), ok -> loadApps())),
                        Ui.button(this, paused ? "En pausa al jugar" : "Pausar al jugar", paused, v -> { AppTemplates.toggleBlacklist(this, x[0]); loadApps(); })));
            }
        });
    }

    @Override protected void onResume() { super.onResume(); h.post(tick); }
    @Override protected void onPause() { h.removeCallbacks(tick); super.onPause(); }
}
