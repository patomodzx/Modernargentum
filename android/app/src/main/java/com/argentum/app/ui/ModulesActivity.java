package com.argentum.app.ui;

import com.argentum.app.core.Lang;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.argentum.app.core.AiCopilot;
import com.argentum.app.core.AutoDetectService;
import com.argentum.app.db.ArgentumDb;

public class ModulesActivity extends Activity {
    private static final String[][] PLUGINS = {
        {"gpu_boost", "GPU Boost", "Sube la frecuencia grafica mientras el juego esta en pantalla."},
        {"cpu_boost", "CPU Boost", "Afinidad a nucleos grandes y gobernador de rendimiento."},
        {"touch_boost", "Touch Boost", "Muestreo tactil alto mientras juegas."},
        {"net_neutral", "Red neutra", "Ruta de red limpia para el juego."},
        {"thermal_guard", "Termal Guard", "Baja efectos antes de que el telefono se caliente."},
        {"anim_half", "Animaciones 0.5x", "Interfaz del doble de rapida."},
        {"standby_clear", "Apps en standby", "Restringe apps en segundo plano al empezar la partida."},
        {"dnd", Lang.t(this,"No molestar"), "Silencia avisos durante la partida."}
    };
    private LinearLayout content;

    @Override protected void onCreate(Bundle b) { super.onCreate(b); content = Ui.screen(this, "Modules"); build(); }
    @Override protected void onResume() { super.onResume(); build(); }

    private void build() {
        content.removeAllViews();
        content.addView(Ui.text(this, "Modules", 30, Ui.INK, true));
        content.addView(Ui.text(this, "Plugins y motor inteligente", 15, Ui.INK2, false));
        ArgentumDb db = ArgentumDb.get(this);

        content.addView(Ui.section(this, "Hugo"));
        LinearLayout ai = Ui.card(this);
        ai.addView(Ui.body(this, "Aprende de tus partidas: prueba un cambio seguro a la vez, mide FPS, 1% low, tirones y calor, y se queda con el mejor."));
        int learned = 0;
        for (ArgentumDb.Game g : db.games()) {
            ArgentumDb.Memory m = db.memory(g.id);
            if (m.best.isEmpty()) continue;
            learned++;
            ai.addView(Ui.text(this, g.name + " · " + AiCopilot.label(m.best.split(":")[0] + ":" + (m.best.contains(":") ? m.best.split(":")[1] : "")), 13, Ui.OK, true));
        }
        if (learned == 0) ai.addView(Ui.body(this, "Ningun juego ha aprendido todavia. Abre un juego, elige Aprender y juega unas partidas."));
        ai.addView(Ui.text(this, learned + " juegos con perfil aprendido", 13, Ui.SOFT, true));
        content.addView(ai);

        content.addView(Ui.section(this, Lang.t(this,"Plugins de la partida")));
        content.addView(Ui.body(this, "Se activan al empezar la partida y se apagan al terminar. Cada juego elige los suyos en su configuracion."));
        for (String[] p : PLUGINS) {
            final String id = p[0];
            LinearLayout c = Ui.card(this);
            c.addView(Ui.switchLine(this, p[1], p[2], db.tweak("plugin_" + id), (b, on) -> {
                db.setTweak("plugin_" + id, on);
                Ui.toast(this, p[1] + (on ? " activado" : " apagado"));
            }));
            content.addView(c);
        }

        content.addView(Ui.section(this, "Motor"));
        LinearLayout m = Ui.card(this);
        m.addView(Ui.switchLine(this, "Deteccion automatica", "Perfil por juego desde cualquier lugar", AutoDetectService.enabled(this), (b, on) -> {
            AutoDetectService.setEnabled(this, on);
            if (on) AutoDetectService.start(this); else AutoDetectService.stop(this);
        }));
        m.addView(Ui.button(this, "Conexion Shizuku + ADB", false, v -> Ui.open(this, PairingActivity.class)));
        m.addView(Ui.button(this, "Ver biblioteca", false, v -> Ui.open(this, GameListActivity.class)));
        content.addView(m);
    }
}
