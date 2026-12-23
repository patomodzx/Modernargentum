package com.argentum.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.argentum.app.core.AdbWifi;
import com.argentum.app.core.AxManager;
import com.argentum.app.core.Lang;
import com.argentum.app.core.PrivilegeEngine;
import com.argentum.app.core.ShizukuBridge;

import java.util.List;

/**
 * Pantalla AX Manager / Alternativa a Shizuku:
 * - Motor triple de privilegios (Shizuku, ADB propio mDNS, Root su)
 * - Auto-desbloqueo de permisos para ARGENTUM
 * - Explorador real de /Android/data y /Android/obb
 * - Gestor de Permisos, AppOps y Congelador de apps
 * - Terminal Shell interactiva
 */
public class AxManagerActivity extends Activity {
    private LinearLayout content;
    private String currentPath = "/sdcard/Android/data";
    private String termOut = "Listo. Escribe un comando shell (uid " + ShizukuBridge.uid() + ").";
    private int tab = 0; // 0=Panel AX, 1=Carpetas, 2=Apps/AppOps, 3=Terminal
    private String appFilter = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ShizukuBridge.init(() -> runOnUiThread(this::build));
        PrivilegeEngine.startMdnsDiscovery(this);
        content = Ui.screen(this, "AX");
        build();
    }

    @Override protected void onResume() {
        super.onResume();
        PrivilegeEngine.refresh();
        build();
    }

    @Override protected void onDestroy() {
        PrivilegeEngine.stopMdnsDiscovery();
        super.onDestroy();
    }

    private void build() {
        if (content == null) return;
        content.removeAllViews();
        int idx = 0;

        TextView title = Ui.text(this, "AX Manager · ARGENTUM", 28, Ui.INK, true);
        content.addView(title);
        Ui.animateIn(title, idx++);

        TextView sub = Ui.text(this, "Alternativa a Shizuku · Permisos · /Android/data · Shell", 14, Ui.SOFT, true);
        content.addView(sub);
        Ui.animateIn(sub, idx++);

        // Tarjeta de motor de privilegios
        LinearLayout hero = Ui.glowCard(this);
        boolean priv = PrivilegeEngine.isPrivileged();
        hero.addView(Ui.kv(this, "Motor activo", PrivilegeEngine.backendLabel(this)));
        hero.addView(Ui.kv(this, "UID Shell", ShizukuBridge.uid()));
        hero.addView(Ui.kv(this, "mDNS ADB Wi-Fi",
                PrivilegeEngine.getDiscoveredConnectPort().isEmpty() ? "escaneando…" : "puerto " + PrivilegeEngine.getDiscoveredConnectPort()));
        LinearLayout heroBtns = Ui.row(this);
        heroBtns.addView(wrap(Ui.button(this, priv ? "Auto-desbloquear permisos" : "Conectar Shizuku / ADB", true, v -> {
            if (priv) runWork("AX Self-Unlock", () -> AxManager.selfUnlockAll(this));
            else Ui.open(this, PairingActivity.class);
        })));
        heroBtns.addView(wrap(Ui.button(this, "Refrescar", false, v -> {
            PrivilegeEngine.refresh();
            build();
        })));
        hero.addView(heroBtns);
        content.addView(hero);
        Ui.animateIn(hero, idx++);

        // Tabs internas de AX Manager
        LinearLayout tabs = Ui.row(this);
        String[] tabNames = {"AX Tools", "/Android/data", "Apps/AppOps", "Terminal"};
        for (int i = 0; i < tabNames.length; i++) {
            final int ti = i;
            boolean on = tab == i;
            TextView t = Ui.text(this, tabNames[i], 12.5f, on ? Ui.INK : Ui.INK2, true);
            t.setGravity(android.view.Gravity.CENTER);
            t.setBackground(Ui.round(on ? Ui.ACCENT : Ui.SURFACE2, 7));
            t.setPadding(Ui.dp(this, 6), Ui.dp(this, 9), Ui.dp(this, 6), Ui.dp(this, 9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 2), Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 6));
            t.setLayoutParams(lp);
            t.setOnClickListener(v -> { tab = ti; build(); });
            tabs.addView(t);
        }
        content.addView(tabs);

        if (tab == 0) buildOverview(idx);
        else if (tab == 1) buildExplorer(idx);
        else if (tab == 2) buildApps(idx);
        else buildTerminal(idx);
    }

    private void buildOverview(int idx) {
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this, "Desbloqueo y herramientas rápidas", 16, Ui.SOFT, true));
        card.addView(Ui.body(this, "Usa privilegios Shell/Root para tareas que Android normalmente bloquea (sin depender solo de Shizuku)."));
        card.addView(Ui.button(this, "1 · Auto-conceder permisos a ARGENTUM", true, v -> runWork("Permisos ARGENTUM", () -> AxManager.selfUnlockAll(this))));
        card.addView(Ui.button(this, "2 · Desbloquear /Android/data y /obb", false, v -> runWork("Data Unlocker", () -> AxManager.unlockDataBridge(this))));
        card.addView(Ui.button(this, "3 · Limpieza profunda de caches (trim)", false, v -> runWork("Trim Caches", () -> AxManager.deepTrimCaches(this))));
        card.addView(Ui.button(this, "4 · Emparejar / Conectar ADB propio", false, v -> Ui.open(this, PairingActivity.class)));
        card.addView(Ui.button(this, "5 · Verificar estado ADB y mDNS", false, v -> runWork("Estado ADB", () -> AdbWifi.status(this))));
        content.addView(card);
        Ui.animateIn(card, idx);
    }

    private void buildExplorer(int idx) {
        LinearLayout bar = Ui.card(this);
        bar.addView(Ui.text(this, "Ruta: " + currentPath, 13.5f, Ui.SOFT, true));
        LinearLayout quick = Ui.row(this);
        quick.addView(wrap(Ui.button(this, "Android/data", false, v -> { currentPath = "/sdcard/Android/data"; build(); })));
        quick.addView(wrap(Ui.button(this, "Android/obb", false, v -> { currentPath = "/sdcard/Android/obb"; build(); })));
        quick.addView(wrap(Ui.button(this, "Subir ↑", false, v -> {
            int last = currentPath.lastIndexOf('/');
            if (last > 7) currentPath = currentPath.substring(0, last);
            build();
        })));
        bar.addView(quick);
        content.addView(bar);
        Ui.animateIn(bar, idx++);

        LinearLayout listCard = Ui.card(this);
        listCard.addView(Ui.text(this, "Cargando archivos con privilegios…", 13, Ui.INK2, false));
        content.addView(listCard);

        new Thread(() -> {
            List<AxManager.Entry> entries = AxManager.listDir(currentPath);
            runOnUiThread(() -> {
                listCard.removeAllViews();
                if (entries.isEmpty()) {
                    listCard.addView(Ui.body(this, "Carpeta vacia o sin acceso."));
                    return;
                }
                int shown = 0;
                for (AxManager.Entry e : entries) {
                    if (shown >= 50) break;
                    shown++;
                    LinearLayout row = Ui.row(this);
                    TextView name = Ui.text(this, (e.isDir ? "📁 " : "📄 ") + e.name, 14, e.isDir ? Ui.INK : Ui.INK2, e.isDir);
                    name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    TextView sz = Ui.badge(this, e.size, e.isDir ? Ui.SOFT : Ui.INK3);
                    row.addView(name);
                    row.addView(sz);
                    row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
                    row.setOnClickListener(v -> {
                        if (e.isDir) {
                            currentPath = e.path;
                            build();
                        } else {
                            runWork(e.name, () -> AxManager.readTextPreview(e.path));
                        }
                    });
                    row.setOnLongClickListener(v -> {
                        if (e.isDir && currentPath.equals("/sdcard/Android/data")) {
                            new AlertDialog.Builder(this).setTitle(e.name)
                                    .setItems(new String[]{"Ver tamano", "Limpiar caché", "Respaldar files/ a /sdcard/ARGENTUM"}, (d, w) -> {
                                        if (w == 0) runWork("Tamano", () -> AxManager.folderSummary(e.path));
                                        else if (w == 1) runWork("Cache limpia", () -> AxManager.cleanAppCache(this, e.path));
                                        else runWork("Backup", () -> AxManager.backupFolder(this, e.name));
                                    }).show();
                        }
                        return true;
                    });
                    listCard.addView(row);
                }
            });
        }).start();
    }

    private void buildApps(int idx) {
        EditText search = new EditText(this);
        search.setHint("Filtrar app o paquete…");
        search.setText(appFilter);
        search.setTextColor(Ui.INK);
        search.setHintTextColor(Ui.INK3);
        search.setBackground(Ui.round(Ui.SURFACE2, 8));
        search.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        content.addView(search);

        LinearLayout holder = Ui.column(this, 0);
        content.addView(holder);

        Runnable render = () -> {
            holder.removeAllViews();
            List<AxManager.AppItem> apps = AxManager.userApps(this);
            String q = appFilter.toLowerCase();
            int n = 0;
            for (AxManager.AppItem a : apps) {
                if (!q.isEmpty() && !a.name.toLowerCase().contains(q) && !a.pkg.toLowerCase().contains(q)) continue;
                if (n++ >= 35) break;
                LinearLayout c = Ui.card(this);
                c.addView(Ui.text(this, a.name + (a.enabled ? "" : " (Congelada)"), 15, a.enabled ? Ui.INK : Ui.WARN, true));
                c.addView(Ui.text(this, a.pkg, 12, Ui.INK3, false));
                LinearLayout r = Ui.row(this);
                r.addView(wrap(Ui.button(this, "AppOps / Permisos", false, v -> appOpsDialog(a))));
                r.addView(wrap(Ui.button(this, a.enabled ? "Congelar" : "Activar", !a.enabled, v -> runWork(a.name, () -> AxManager.freezeApp(this, a.pkg, a.enabled)))));
                c.addView(r);
                holder.addView(c);
            }
        };
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { appFilter = s.toString(); render.run(); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        render.run();
    }

    private void appOpsDialog(AxManager.AppItem a) {
        String[] opts = {
            "Ver AppOps actuales",
            "Restringir segundo plano (RUN_IN_BACKGROUND ignore)",
            "Permitir segundo plano (RUN_IN_BACKGROUND allow)",
            "Bloquear WakeLock (WAKE_LOCK ignore)",
            "Suspender estilo Hail (pm suspend)",
            "Reanudar app suspendida (pm unsuspend)",
            "Compilar ART/DEX (speed-profile)",
            "Conceder WRITE_SECURE_SETTINGS",
            "Conceder SYSTEM_ALERT_WINDOW",
            "Forzar detencion (am force-stop)"
        };
        new AlertDialog.Builder(this).setTitle(a.name).setItems(opts, (d, w) -> {
            if (w == 0) runWork("AppOps · " + a.name, () -> AxManager.getAppOpsSummary(a.pkg));
            else if (w == 1) runWork("AppOps", () -> AxManager.setAppOp(a.pkg, "RUN_IN_BACKGROUND", "ignore") + "\n" + AxManager.setAppOp(a.pkg, "RUN_ANY_IN_BACKGROUND", "ignore"));
            else if (w == 2) runWork("AppOps", () -> AxManager.setAppOp(a.pkg, "RUN_IN_BACKGROUND", "allow") + "\n" + AxManager.setAppOp(a.pkg, "RUN_ANY_IN_BACKGROUND", "allow"));
            else if (w == 3) runWork("AppOps", () -> AxManager.setAppOp(a.pkg, "WAKE_LOCK", "ignore"));
            else if (w == 4) runWork("Hail Suspend", () -> AxManager.suspendApp(this, a.pkg, true));
            else if (w == 5) runWork("Hail Unsuspend", () -> AxManager.suspendApp(this, a.pkg, false));
            else if (w == 6) runWork("ART/DEX Compile", () -> com.argentum.app.core.Optimizer.compileGameDex(this, a.pkg, false));
            else if (w == 7) runWork("Permiso", () -> AxManager.grantPerm(a.pkg, "android.permission.WRITE_SECURE_SETTINGS", true));
            else if (w == 8) runWork("AppOps", () -> AxManager.setAppOp(a.pkg, "SYSTEM_ALERT_WINDOW", "allow"));
            else runWork("Force Stop", () -> ShizukuBridge.exec("am force-stop " + a.pkg));
        }).show();
    }

    private void buildTerminal(int idx) {
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this, "Terminal Privilegiada (" + PrivilegeEngine.backendLabel(this) + ")", 14, Ui.SOFT, true));
        final EditText input = new EditText(this);
        input.setHint("Ej. id && ls /sdcard/Android/data");
        input.setTextColor(Ui.INK);
        input.setHintTextColor(Ui.INK3);
        input.setBackground(Ui.round(Ui.SURFACE2, 8));
        input.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        card.addView(input);

        LinearLayout presets = Ui.row(this);
        presets.addView(wrap(Ui.button(this, "id", false, v -> execCmd("id"))));
        presets.addView(wrap(Ui.button(this, "Termales", false, v -> execCmd("dumpsys thermalservice | grep -iE 'Status|Temperature\\{' | head -n 15"))));
        presets.addView(wrap(Ui.button(this, "SurfaceFlinger", false, v -> execCmd("dumpsys SurfaceFlinger --list | head -n 20"))));
        card.addView(presets);

        LinearLayout termActions = Ui.row(this);
        termActions.addView(wrap(Ui.button(this, "Ejecutar comando", true, v -> execCmd(input.getText().toString().trim()))));
        termActions.addView(wrap(Ui.button(this, "Guardar log", false, v -> runWork("Log guardado", () -> AxManager.saveLogToFile(termOut)))));
        card.addView(termActions);
        TextView out = Ui.text(this, termOut, 12, Ui.OK, false);
        out.setTypeface(android.graphics.Typeface.MONOSPACE);
        out.setPadding(0, Ui.dp(this, 8), 0, 0);
        card.addView(out);
        content.addView(card);
        Ui.animateIn(card, idx);
    }

    private void execCmd(String cmd) {
        if (cmd.isEmpty()) return;
        Ui.toast(this, "Ejecutando…");
        new Thread(() -> {
            String res = ShizukuBridge.exec(cmd);
            termOut = "$ " + cmd + "\n" + res;
            runOnUiThread(this::build);
        }).start();
    }

    private LinearLayout.LayoutParams rowLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
        return p;
    }

    private android.view.View wrap(android.view.View v) {
        v.setLayoutParams(rowLp());
        return v;
    }

    private interface Job { String run(); }
    private void runWork(String title, Job j) {
        Ui.toast(this, title + "…");
        new Thread(() -> {
            String r;
            try { r = j.run(); } catch (Throwable t) { r = "ERROR: " + t.getMessage(); }
            final String out = r;
            runOnUiThread(() -> {
                new AlertDialog.Builder(this).setTitle(title).setMessage(out).setPositiveButton("OK", null).show();
                build();
            });
        }).start();
    }
}
