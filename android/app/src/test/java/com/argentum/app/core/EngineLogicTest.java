package com.argentum.app.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.argentum.app.db.ArgentumDb;
import com.argentum.app.ui.FxSynth;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class EngineLogicTest {
    private Context c;

    @Before public void setUp() {
        c = RuntimeEnvironment.getApplication();
        PrivilegeEngine.forced = PrivilegeEngine.Backend.NONE;
    }

    @Test public void angleNoBorraLoDeOtrasApps() {
        GraphicsEngine.Lists l = GraphicsEngine.upsert("com.otra,com.dts.freefireth", "native,angle",
                "x:y,old", GraphicsEngine.FF, "angle", "forceTextureLodOffset2");
        assertEquals("com.otra,com.dts.freefireth", l.pkgs);
        assertEquals("native,angle", l.values);
        assertEquals("x:y,forceTextureLodOffset2", l.features);
        GraphicsEngine.Lists removed = GraphicsEngine.upsert(l.pkgs, l.values, l.features, GraphicsEngine.FF, null, null);
        assertEquals("com.otra", removed.pkgs);
        assertEquals("x:y", removed.features);
        GraphicsEngine.Lists empty = GraphicsEngine.upsert("com.dts.freefireth", "angle", "a", GraphicsEngine.FF, null, null);
        assertEquals("", empty.pkgs);
        assertEquals("", empty.features);
        assertNull(GraphicsEngine.entryOf(removed.pkgs, removed.values, removed.features, GraphicsEngine.FF));
    }

    @Test public void comandosDeJuegoSegunVersion() {
        String pkg = GraphicsEngine.FF_MAX;
        assertTrue(GraphicsEngine.gameCommands(30, pkg, 70, 90, true).isEmpty());
        assertEquals(Arrays.asList("cmd game downscale 0.7 " + pkg, "cmd game mode performance " + pkg),
                GraphicsEngine.gameCommands(31, pkg, 70, 0, true));
        assertEquals(Arrays.asList("cmd game set --downscale 0.7 --fps 90 " + pkg, "cmd game mode performance " + pkg),
                GraphicsEngine.gameCommands(33, pkg, 70, 90, true));
        assertEquals(Arrays.asList("cmd game set --downscale 0.5 " + pkg, "cmd game mode custom " + pkg),
                GraphicsEngine.gameCommands(34, pkg, 50, 0, true));
        assertEquals(Collections.singletonList("cmd game mode performance " + pkg),
                GraphicsEngine.gameCommands(34, pkg, 100, 0, true));
        for (String cmd : GraphicsEngine.gameCommands(35, pkg, 60, 120, true)) assertFalse(cmd.contains("--package"));
        assertEquals("0.75", GraphicsEngine.ratio(75));
        assertEquals("0.3", GraphicsEngine.ratio(10));
        assertEquals("disable", GraphicsEngine.ratio(100));
    }

    @Test public void nivelesPatata() {
        assertTrue(GraphicsEngine.featuresFor(0, false).isEmpty());
        assertEquals(Arrays.asList("forceTextureLodOffset2", "forceNearestMipFiltering"), GraphicsEngine.featuresFor(2, false));
        assertEquals(3, GraphicsEngine.featuresFor(3, true).size());
        assertTrue(GraphicsEngine.validPackage(GraphicsEngine.FF));
        assertFalse(GraphicsEngine.validPackage("a; rm -rf /"));
    }

    @Test public void pantallaLeeYRestaura() {
        DisplayTuner.State s = DisplayTuner.parse("Physical size: 1080x2400\nOverride size: 720x1600\nPhysical density: 420\n");
        assertEquals(720, s.w());
        assertEquals(420, s.dpi());
        assertEquals(Arrays.asList("wm size 720x1600", "wm density reset"), DisplayTuner.restoreCommands(s));
        int[] half = DisplayTuner.scaled(s, 50);
        assertEquals(544, half[0]);
        assertEquals(0, half[1] % 8);
        assertEquals(280, DisplayTuner.matchingDpi(s, 720));
        String arm = DisplayTuner.armCommand("123", DisplayTuner.restoreCommands(s), 15);
        assertTrue(arm.contains("setsid sh -c 'sleep 15;"));
        assertTrue(arm.contains("= 123 ]; then wm size 720x1600; wm density reset"));
    }

    @Test public void cfgUsaPuntoAunqueElTelefonoEsteEnEspanol() {
        Locale old = Locale.getDefault();
        Locale.setDefault(new Locale("es", "ES"));
        try {
            TouchEngine.Sensi s = new TouchEngine.Sensi();
            s.x = 1.5f; s.y = 2f; s.ultra = 0.25f; s.zone = 0;
            assertEquals("CFG 1.500 2.000 0.250 0.500 0.000 1.000 1.000 1 0.4500 0.000", TouchEngine.cfgLine(s, 1, 0.45f));
        } finally {
            Locale.setDefault(old);
        }
    }

    private static final class FakeSink implements Macro.Sink {
        final List<String> log = new ArrayList<>();
        @Override public void down(int k, float u, float v) { log.add("down" + k); }
        @Override public void move(int k, float u, float v) { log.add("move"); }
        @Override public void up(int k) { log.add("up" + k); }
        @Override public void sleep(long ms) throws InterruptedException {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
        }
    }

    @Test public void macroEjecutaPasosYNuncaDejaToquesPegados() throws Exception {
        Macro m = new Macro();
        Macro.Step swipe = new Macro.Step();
        swipe.type = Macro.SWIPE; swipe.ms = 24;
        Macro.Step multi = new Macro.Step();
        multi.type = Macro.MULTI; multi.count = 2;
        m.steps.add(swipe);
        m.steps.add(multi);
        FakeSink sink = new FakeSink();
        m.play(sink, 1, () -> true);
        assertEquals(Arrays.asList("down1", "move", "move", "move", "up1", "down1", "up1", "down1", "up1"), sink.log);

        // Cancelada a mitad de un toque: el dedo sintético se levanta igualmente.
        Macro hold = new Macro();
        hold.mode = Macro.TOGGLE;
        hold.steps.add(new Macro.Step());
        FakeSink interrupted = new FakeSink() ;
        Macro.Sink boom = new Macro.Sink() {
            @Override public void down(int k, float u, float v) { interrupted.down(k, u, v); }
            @Override public void move(int k, float u, float v) {}
            @Override public void up(int k) { interrupted.up(k); }
            @Override public void sleep(long ms) throws InterruptedException { throw new InterruptedException(); }
        };
        try { hold.play(boom, 0, () -> true); } catch (InterruptedException expected) { /* ok */ }
        assertEquals(Arrays.asList("down0", "up0"), interrupted.log);
    }

    @Test public void macrosYDiarioSobrevivenAlGuardado() {
        Macro m = new Macro();
        m.name = "Doble"; m.mode = Macro.HOLD; m.steps.add(new Macro.Step());
        List<Macro> back = Macro.decode(Macro.encode(Collections.singletonList(m)));
        assertEquals("Doble", back.get(0).name);
        assertEquals(Macro.HOLD, back.get(0).mode);
        assertEquals(1, back.get(0).steps.size());

        Journal.record(c, "set:global:x", "X", "shell", "", Collections.singletonList("settings put global x '1'"));
        Journal.record(c, "set:global:x", "X", "shell", "", Collections.singletonList("settings put global x '2'"));
        assertEquals(1, Journal.entries(c).size());
        assertEquals("settings put global x '1'", Journal.entries(c).get(0).revert.get(0)); // gana el original
        Journal.forget(c, "set:global:x");
        assertTrue(Journal.entries(c).isEmpty());
        assertEquals("'it'\\''s'", Journal.shellQuote("it's"));
        assertEquals("settings delete global y", Journal.putCommand("global", "y", null));
    }

    @Test public void sonidoDeCinematicaAudibleSinSaturar() {
        short[] pcm = FxSynth.synth(0, 1500, 0.56f);
        int peak = 0;
        for (short s : pcm) peak = Math.max(peak, Math.abs(s));
        assertTrue(peak > 8000);
        assertTrue(peak <= 30000);
        assertEquals(FxSynth.RATE * 3 / 2, pcm.length);
    }

    @Test public void migracionDesdeVersionAntigua() {
        SQLiteDatabase old = c.openOrCreateDatabase("argentum.db", Context.MODE_PRIVATE, null);
        old.execSQL("CREATE TABLE games (id TEXT PRIMARY KEY, name TEXT, pkg TEXT, genre TEXT, color TEXT, custom INTEGER DEFAULT 0)");
        old.execSQL("CREATE TABLE configs (game_id TEXT PRIMARY KEY, fluidity TEXT, ai_mode TEXT, mode TEXT, renderer TEXT, plugins TEXT, dpi INTEGER, fps_cap INTEGER, res_scale INTEGER, fixed_res INTEGER)");
        old.execSQL("INSERT INTO configs VALUES ('freefire','off','off','auto','default','',0,0,80,1)");
        old.setVersion(1);
        old.close();

        ArgentumDb db = ArgentumDb.get(c);
        assertEquals(100, db.config("freefire").resScale);
        assertEquals("com.dts.freefiremax", db.game("freefiremax").pkg);
        SQLiteDatabase now = c.openOrCreateDatabase("argentum.db", Context.MODE_PRIVATE, null);
        Cursor q = now.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='hugo'", null);
        assertEquals("la tabla hugo debe existir tras migrar", 1, q.getCount());
        assertEquals(2, now.getVersion());
        q.close();
        now.close();
    }
}
