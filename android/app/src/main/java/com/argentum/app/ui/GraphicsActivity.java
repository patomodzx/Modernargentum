package com.argentum.app.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import com.argentum.app.core.GraphicsEngine;
import com.argentum.app.core.Launcher;
import com.argentum.app.core.ShizukuBridge;
import com.argentum.app.db.ArgentumDb;

import java.util.ArrayList;
import java.util.List;

/** "Gráficos patata" para Free Fire / Free Fire MAX (y cualquier otro juego). */
public class GraphicsActivity extends Activity {
    private static final int[] SCALES = {100, 90, 80, 70, 60, 50, 40};
    private static final int[] FPS = {0, 60, 90, 120};

    private LinearLayout content;
    private String pkg = GraphicsEngine.FF;
    private GraphicsEngine.Options o;
    private boolean busy = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String wanted = getIntent().getStringExtra("pkg");
        if (wanted != null) pkg = wanted;
        else if (!GraphicsEngine.installed(this, GraphicsEngine.FF) && GraphicsEngine.installed(this, GraphicsEngine.FF_MAX)) pkg = GraphicsEngine.FF_MAX;
        o = GraphicsEngine.load(this, pkg);
        content = Ui.screen(this, "Combat");
        build();
    }

    private void select(String p) {
        pkg = p;
        o = GraphicsEngine.load(this, pkg);
        build();
    }

    private void build() {
        content.removeAllViews();
        content.addView(Gamer.header(this, "CALIDAD DE IMAGEN", "GRÁFICOS PATATA",
                "Texturas en baja, menos píxeles y modo rendimiento: menos carga para la GPU, más FPS estables.", Gamer.LIME));

        boolean angle = GraphicsEngine.angleAvailable(this);
        LinearLayout g = Gamer.card(this, Gamer.LIME);
        g.addView(Ui.text(this, angle ? "Tu teléfono admite texturas ligeras" : "Tu teléfono no trae ANGLE", 14,
                angle ? Gamer.LIME : Ui.WARN, true));
        if (!angle) g.addView(Ui.text(this, "Las texturas no cambiarán; resolución y modo de juego sí (Android 12+).", 12, Ui.INK3, false));
        if (Build.VERSION.SDK_INT < 31) g.addView(Ui.text(this, "Android 11: el modo de juego no existe.", 12, Ui.WARN, false));
        g.addView(Gamer.label(this, "JUEGO", Gamer.LIME));
        String[] names = {"Free Fire", "Free Fire MAX", "Otro…"};
        int sel = GraphicsEngine.FF.equals(pkg) ? 0 : GraphicsEngine.FF_MAX.equals(pkg) ? 1 : 2;
        g.addView(Gamer.chips(this, names, sel, Gamer.LIME, 3, i -> {
            if (i == 0) select(GraphicsEngine.FF);
            else if (i == 1) select(GraphicsEngine.FF_MAX);
            else chooseGame();
        }));
        boolean inst = GraphicsEngine.installed(this, pkg);
        g.addView(Ui.text(this, pkg + (inst ? "  ·  instalado" : "  ·  no instalado"), 12, inst ? Ui.INK2 : Ui.WARN, false));
        if (GraphicsEngine.active(this, pkg)) g.addView(Ui.text(this, "✓ Con ajustes de ARGENTUM activos", 12.5f, Gamer.LIME, true));
        content.addView(g);

        LinearLayout q = Gamer.card(this, Gamer.LIME);
        q.addView(Gamer.label(this, "TEXTURAS (ANGLE)", Gamer.LIME));
        q.addView(Gamer.chips(this, GraphicsEngine.LEVELS, o.level, Gamer.LIME, 2, i -> { o.level = i; build(); }));
        q.addView(new Preview(this, o.level, o.sharp, o.scalePct), new LinearLayout.LayoutParams(-1, Ui.dp(this, 150)));
        q.addView(Ui.text(this, "Vista ilustrativa. El efecto real depende del juego y la GPU.", 11.5f, Ui.INK3, false));
        q.addView(Ui.switchLine(this, "Píxeles nítidos", "Texturas sin suavizado (aspecto retro, bordes marcados)", o.sharp,
                (s, v) -> { o.sharp = v; build(); }));
        content.addView(q);

        LinearLayout r = Gamer.card(this, Gamer.CYAN);
        r.addView(Gamer.label(this, "RESOLUCIÓN INTERNA DEL JUEGO", Gamer.CYAN));
        String[] sl = new String[SCALES.length];
        int ss = 0;
        for (int i = 0; i < SCALES.length; i++) {
            sl[i] = SCALES[i] + "%";
            if (SCALES[i] == o.scalePct) ss = i;
        }
        r.addView(Gamer.chips(this, sl, ss, Gamer.CYAN, 4, i -> { o.scalePct = SCALES[i]; build(); }));
        r.addView(Ui.text(this, "Solo afecta al juego, no a tu pantalla (Android 12+).", 11.5f, Ui.INK3, false));
        r.addView(Gamer.label(this, "FPS DEL JUEGO", Gamer.CYAN));
        String[] fl = {"Sin cambios", "60", "90", "120"};
        int fs = 0;
        for (int i = 0; i < FPS.length; i++) if (FPS[i] == o.fps) fs = i;
        r.addView(Gamer.chips(this, fl, fs, Gamer.CYAN, 4, i -> { o.fps = FPS[i]; build(); }));
        if (o.fps > 0 && Build.VERSION.SDK_INT < 33) r.addView(Ui.text(this, "El límite de FPS requiere Android 13+.", 11.5f, Ui.WARN, false));
        r.addView(Ui.switchLine(this, "Modo rendimiento", "Android prioriza este juego", o.performance, (s, v) -> o.performance = v));
        content.addView(r);

        content.addView(Ui.button(this, busy ? "Aplicando…" : "Aplicar y jugar", true, v -> run(true)));
        content.addView(Gamer.pair(this,
                Ui.button(this, "Solo aplicar", false, v -> run(false)),
                Ui.button(this, "Desactivar", false, v -> {
                    if (busy) return;
                    busy = true;
                    Gamer.bg(this, () -> GraphicsEngine.disable(this, pkg), out -> { busy = false; Gamer.report(this, "Gráficos originales", out); build(); });
                })));
        content.addView(Ui.body(this, "El juego se cierra al aplicar (los gráficos se cargan al abrirlo). "
                + "ANGLE solo actúa si el juego renderiza con OpenGL ES; con Vulkan no hay cambio."));
    }

    private void run(boolean play) {
        if (busy) return;
        if (!ShizukuBridge.isReady()) { Ui.open(this, PairingActivity.class); return; }
        busy = true;
        build();
        Gamer.bg(this, () -> GraphicsEngine.apply(this, pkg, o), out -> {
            busy = false;
            build();
            if (play && GraphicsEngine.installed(this, pkg)) {
                Ui.toast(this, out.split("\n")[0]);
                Launcher.launch(this, gameId());
            } else {
                Gamer.report(this, "Resultado", out + (GraphicsEngine.installed(this, pkg) ? "" : "\n\n(El juego no está instalado.)"));
            }
        });
    }

    private String gameId() {
        ArgentumDb db = ArgentumDb.get(this);
        for (ArgentumDb.Game g : db.games()) if (g.pkg.equals(pkg)) return g.id;
        String id = "sys-" + pkg;
        db.addGame(id, pkg, pkg, "fps", "#7CFF6B", 1);
        return id;
    }

    private void chooseGame() {
        List<ArgentumDb.Game> games = new ArrayList<>();
        for (ArgentumDb.Game g : ArgentumDb.get(this).games()) if (GraphicsEngine.installed(this, g.pkg)) games.add(g);
        if (games.isEmpty()) { Ui.toast(this, "No hay juegos instalados en la biblioteca"); return; }
        String[] names = new String[games.size()];
        for (int i = 0; i < names.length; i++) names[i] = games.get(i).name;
        new android.app.AlertDialog.Builder(this).setTitle("Elige juego").setItems(names, (d, w) -> select(games.get(w).pkg)).show();
    }

    /** Escena procedural renderizada a distinta resolución de textura para explicar el efecto. */
    static final class Preview extends View {
        private final Bitmap before, after;
        private final boolean sharp;
        private final Paint p = new Paint();

        Preview(Context c, int level, boolean sharp, int scalePct) {
            super(c);
            this.sharp = sharp || level >= 3;
            int size = new int[]{192, 96, 48, 24}[Math.max(0, Math.min(3, level))];
            before = scene(192);
            after = Bitmap.createScaledBitmap(scene(size), Math.max(16, size * scalePct / 100), Math.max(8, size * scalePct / 200), true);
            setContentDescription("Vista previa: original a la izquierda, patata a la derecha");
        }

        private static Bitmap scene(int w) {
            int h = w / 2;
            Bitmap b = Bitmap.createBitmap(192, 96, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(b);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            cv.drawColor(0xFF6BA7D6);
            p.setColor(0xFFC9A36B);
            cv.drawRect(0, 62, 192, 96, p);
            p.setColor(0xFF8A6A44);
            for (int i = 0; i < 260; i++) cv.drawCircle((i * 37) % 192, 64 + (i * 53) % 32, 0.8f, p);
            p.setColor(0xFF9B5A2E);
            cv.drawRect(20, 36, 66, 82, p);
            p.setColor(0xFF5E3318);
            p.setStrokeWidth(2);
            for (int y = 36; y <= 82; y += 9) cv.drawLine(20, y, 66, y, p);
            cv.drawLine(20, 36, 66, 82, p);
            cv.drawLine(66, 36, 20, 82, p);
            p.setColor(0xFF44505C);
            cv.drawRect(100, 24, 172, 78, p);
            p.setColor(0xFFB8C4CF);
            for (int y = 30; y < 74; y += 12) for (int x = 106; x < 166; x += 14) cv.drawRect(x, y, x + 8, y + 7, p);
            p.setColor(0xFF2F6B35);
            for (int i = 0; i < 40; i++) cv.drawCircle(78 + (i * 13) % 18, 40 + (i * 7) % 22, 4, p);
            return w >= 192 ? b : Bitmap.createScaledBitmap(b, w, h, true);
        }

        private static Rect center(Bitmap b) { return new Rect(b.getWidth() / 4, 0, b.getWidth() * 3 / 4, b.getHeight()); }

        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            p.setFilterBitmap(true);
            cv.drawBitmap(before, center(before), new Rect(0, 0, w / 2 - 3, h), p);
            p.setFilterBitmap(!sharp);
            cv.drawBitmap(after, center(after), new Rect(w / 2 + 3, 0, w, h), p); // misma zona en ambos lados
            p.setColor(0xFFFFFFFF);
            p.setTextSize(Ui.dp(getContext(), 12));
            p.setShadowLayer(4, 0, 0, 0xFF000000);
            cv.drawText("ORIGINAL", Ui.dp(getContext(), 8), Ui.dp(getContext(), 18), p);
            cv.drawText("PATATA", w / 2f + Ui.dp(getContext(), 11), Ui.dp(getContext(), 18), p);
            p.clearShadowLayer();
        }
    }
}
