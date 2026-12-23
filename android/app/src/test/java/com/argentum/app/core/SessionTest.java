package com.argentum.app.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import com.argentum.app.db.ArgentumDb;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Una partida completa contra un Android simulado: todo cambia al entrar y vuelve exacto al salir. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SessionTest {
    /** Shell con memoria: ajustes, wm, netpolicy, no molestar, device_config, appops y modo de juego. */
    static final class FakePhone {
        final Map<String, String> state = new TreeMap<>();
        final List<String> log = new ArrayList<>();
        boolean fixedPerformance = true;
        String frames = "";

        PrivilegeEngine.Result run(String all) {
            StringBuilder out = new StringBuilder();
            int code = 0;
            for (String cmd : all.split("; ")) {
                log.add(cmd);
                Matcher m = Pattern.compile("settings (get|put|delete) (\\w+) (\\S+)(?: '(.*)')?").matcher(cmd);
                if (m.matches()) {
                    String k = m.group(2) + ":" + m.group(3);
                    if (m.group(1).equals("get")) out.append(state.getOrDefault(k, "null")).append('\n');
                    else if (m.group(1).equals("put")) state.put(k, m.group(4));
                    else state.remove(k);
                } else if (cmd.startsWith("cmd power set-fixed")) {
                    if (!fixedPerformance) code = 255; else if (cmd.endsWith("true")) state.put("power", "fixed"); else state.remove("power");
                } else if (cmd.startsWith("cmd notification set_dnd")) {
                    String v = cmd.substring(cmd.lastIndexOf(' ') + 1);
                    state.put("global:zen_mode", v.equals("priority") ? "1" : v.equals("none") ? "2" : v.equals("alarms") ? "3" : "0");
                } else if (cmd.startsWith("cmd netpolicy get")) out.append("Restrict background status: ").append(state.containsKey("net") ? "enabled" : "disabled");
                else if (cmd.startsWith("cmd netpolicy set")) { if (cmd.endsWith("true")) state.put("net", "1"); else state.remove("net"); }
                else if (cmd.startsWith("device_config get")) out.append(state.getOrDefault("dc", "null"));
                else if (cmd.startsWith("device_config put")) state.put("dc", cmd.substring(cmd.lastIndexOf(' ') + 1));
                else if (cmd.startsWith("device_config delete")) state.remove("dc");
                else if (cmd.equals("wm size")) out.append("Physical size: 1080x2400\n");
                else if (cmd.equals("wm density")) out.append("Physical density: 420\n").append(state.containsKey("dpi") ? "Override density: " + state.get("dpi") + "\n" : "");
                else if (cmd.equals("wm density reset")) state.remove("dpi");
                else if (cmd.startsWith("wm density ")) state.put("dpi", cmd.substring(11));
                else if (cmd.startsWith("cmd game reset")) state.remove("game");
                else if (cmd.startsWith("cmd game set")) state.put("game", cmd);
                else if (cmd.startsWith("cmd appops get")) out.append("RUN_ANY_IN_BACKGROUND: ").append(state.getOrDefault("bg", "allow"));
                else if (cmd.startsWith("cmd appops set")) { if (cmd.endsWith("ignore")) state.put("bg", "ignore"); else state.remove("bg"); }
                else if (cmd.startsWith("dumpsys SurfaceFlinger --list")) out.append("SurfaceView[com.dts.freefireth/com.dts.freefireth.FFMainActivity](BLAST)#55\n");
                else if (cmd.startsWith("dumpsys SurfaceFlinger --latency")) out.append(frames);
            }
            return new PrivilegeEngine.Result(code, out.toString().trim(), "");
        }
    }

    private Context c;
    private FakePhone phone;

    @Before public void setUp() {
        c = RuntimeEnvironment.getApplication();
        phone = new FakePhone();
        phone.state.put("global:zen_mode", "0");
        phone.state.put("global:heads_up_notifications_enabled", "1");
        phone.state.put("global:low_power", "0");
        phone.state.put("global:window_animation_scale", "0.7");
        phone.state.put("global:wifi_scan_always_enabled", "1");
        phone.state.put("system:peak_refresh_rate", "90.0");
        PrivilegeEngine.forced = PrivilegeEngine.Backend.SHIZUKU;
        PrivilegeEngine.fakeShell = phone::run;
    }

    @After public void tearDown() { PrivilegeEngine.fakeShell = null; PrivilegeEngine.forced = null; }

    @Test public void laPartidaCambiaElTelefonoYLoDevuelveExacto() {
        ArgentumDb db = ArgentumDb.get(c);
        ArgentumDb.Config cfg = db.config("freefire");
        cfg.fluidity = "max"; cfg.mode = "performance"; cfg.resScale = 80; cfg.dpi = 460; cfg.plugins = "anim_half,cached_limit";
        db.setConfig(cfg);
        AppTemplates.toggleBlacklist(c, "com.red.social");
        Map<String, String> before = new TreeMap<>(phone.state);

        String r = GameSession.start(c, "freefire");
        assertTrue(r, r.contains("ajustes activos"));
        assertEquals("3", phone.state.get("global:zen_mode"));
        assertEquals("0", phone.state.get("global:heads_up_notifications_enabled"));
        assertEquals("0.5", phone.state.get("global:window_animation_scale"));
        assertEquals("fixed", phone.state.get("power"));
        assertEquals("1", phone.state.get("net"));
        assertEquals("16", phone.state.get("dc"));
        assertEquals("460", phone.state.get("dpi"));
        assertEquals("ignore", phone.state.get("bg"));
        assertTrue(phone.state.get("game").contains("--downscale 0.8 com.dts.freefireth"));
        assertEquals("Perfil ya activo", GameSession.start(c, "freefire"));

        GameSession.end(c);
        assertEquals("el teléfono debe quedar idéntico", before, phone.state);
        assertTrue(Journal.entries(c).isEmpty());
        assertEquals("", GameSession.activeGame(c));
    }

    @Test public void loQueElUsuarioDejoFijoSobreviveALaPartida() {
        assertEquals(Arsenal.Status.OK, Arsenal.enable(c, "anim_off", ""));
        ArgentumDb db = ArgentumDb.get(c);
        ArgentumDb.Config cfg = db.config("codm");
        cfg.plugins = "anim";
        db.setConfig(cfg);
        GameSession.start(c, "codm");
        assertEquals("0.5", phone.state.get("global:window_animation_scale"));
        GameSession.end(c);
        assertEquals("0", phone.state.get("global:window_animation_scale"));
        Arsenal.disable(c, "anim_off", "");
        assertEquals("0.7", phone.state.get("global:window_animation_scale"));
        assertNull(phone.state.get("global:animator_duration_scale"));
    }

    @Test public void noDiceQueFuncionaSiElTelefonoLoRechaza() {
        phone.fixedPerformance = false;
        assertEquals(Arsenal.Status.NO_EFFECT, Arsenal.enable(c, "cpu_boost", ""));
        assertFalse(Arsenal.active(c).contains("cpu_boost"));
        assertEquals("clave de Samsung en otro teléfono", Arsenal.Status.UNSUPPORTED, Arsenal.enable(c, "touch", ""));
        assertFalse(phone.state.containsKey("system:auto_adjust_touch"));
    }

    @Test public void todasLasFuncionesDelArsenalSonReversibles() {
        Map<String, String> before = new TreeMap<>(phone.state);
        for (Arsenal.Fn f : Arsenal.all()) {
            Arsenal.Status st = Arsenal.enable(c, f.id, "");
            assertTrue(f.id + " " + st, st == Arsenal.Status.OK || "touch".equals(f.id));
            Arsenal.disable(c, f.id, "");
            assertEquals(f.id, before, phone.state);
        }
    }

    private static String latency(int fps, int count) {
        StringBuilder sb = new StringBuilder("16666666\n");
        long t = 1_000_000_000L;
        for (int i = 0; i < count; i++) { t += 1_000_000_000L / fps; sb.append(t - 5).append('\t').append(t).append('\t').append(t + 9).append('\n'); }
        return sb.toString();
    }

    @Test public void midePorSurfaceFlinger() {
        HugoBrain.Frames f = HugoBrain.parseLatency(latency(60, 127));
        assertEquals(60f, f.fps, 0.5f);
        assertEquals(0f, f.jank, 0.01f);
        assertTrue(Float.isNaN(HugoBrain.parseLatency("16666666\n0 0 0\n0 0 0").fps));
        assertEquals("SurfaceView[com.dts.freefireth/a.B](BLAST)#9", HugoBrain.pickLayer(
                "RequestedLayerState{Background for SurfaceView[com.dts.freefireth/a.B]#8 parentId=1}\n"
                + "RequestedLayerState{SurfaceView[com.dts.freefireth/a.B](BLAST)#9 parentId=8 relativeParentId=4294967295}\n"
                + "RequestedLayerState{com.dts.freefireth/a.B#7 parentId=2}", "com.dts.freefireth"));
        assertEquals(58f, HugoBrain.parseCpuTemp("battery:33000\ncpu-0-0:58000\nmtktscpu:51000"), 0.1f);
    }

    @Test public void laPartidaSeGuardaConFpsReales() {
        ArgentumDb.get(c).set("freefire", "ai_mode", "learn");
        GameSession.start(c, "freefire");
        phone.frames = latency(60, 127);
        for (int i = 0; i < 15; i++) HugoBrain.decide(c, "com.dts.freefireth", HugoBrain.sample(c, "com.dts.freefireth"));
        String end = GameSession.end(c);
        assertTrue(end, end.startsWith("60 FPS de media"));
        ArgentumDb.Session s = ArgentumDb.get(c).sessions("freefire", 1).get(0);
        assertEquals(60f, s.avgFps, 1f);
        assertEquals("base:base", s.tweak);
        assertTrue(Bench.run(c, "freefire").contains("Sin cambios (1 partida)"));
    }

    /* ---------- Hugo ---------- */

    private static HugoPolicy.Decision feed(HugoPolicy h, float fps, float temp, int n, long[] t) {
        HugoPolicy.Decision last = null;
        for (int i = 0; i < n; i++) {
            t[0] += 4000;
            HugoPolicy.Decision d = h.update(fps, 2f, temp, 0, t[0]);
            if (d.kind != HugoPolicy.Kind.NONE) last = d;
        }
        return last;
    }

    @Test public void hugoNoMolestaSiElJuegoVaA30Estables() {
        HugoPolicy h = new HugoPolicy();
        assertNull(feed(h, 30f, 33f, 40, new long[]{0}));
        assertEquals(30, h.target());
    }

    @Test public void hugoPruebaMideYSeQuedaLoQueSirve() {
        HugoPolicy h = new HugoPolicy();
        long[] t = {0};
        feed(h, 60f, 33f, 10, t);
        HugoPolicy.Decision d = feed(h, 42f, 33f, 3, t);
        assertNotNull(d);
        assertEquals(HugoPolicy.Kind.TRY, d.kind);
        assertEquals("ram", d.action);
        d = feed(h, 42f, 33f, 6, t); // no mejora
        assertEquals(HugoPolicy.Kind.UNDO, d.kind);
        d = feed(h, 42f, 33f, 3, t);
        assertEquals("prueba otra cosa", "net_bg", d.action);
        d = feed(h, 58f, 33f, 6, t); // mejora
        assertEquals(HugoPolicy.Kind.KEEP, d.kind);
        assertTrue(h.applied().contains("net_bg"));
        assertTrue(h.learned().get("net_bg") > 20f);
        assertNull(feed(h, 58f, 33f, 20, t));
    }

    @Test public void hugoRecuerdaLoQueEmpeora() {
        HugoPolicy h = new HugoPolicy();
        h.learned().put("ram", -10f);
        h.learned().put("cpu_boost", 15f);
        long[] t = {0};
        feed(h, 60f, 33f, 10, t);
        assertEquals("cpu_boost", feed(h, 40f, 33f, 3, t).action);
    }

    @Test public void hugoEnfriaAntesDeQueElTelefonoFrene() {
        HugoPolicy h = new HugoPolicy();
        long t = 0;
        HugoPolicy.Decision cool = null;
        float temp = 38f;
        while (cool == null && temp < 45f) {
            t += 4000; temp += 0.2f;
            HugoPolicy.Decision d = h.update(60f, 0f, temp, 0, t);
            if (d.kind == HugoPolicy.Kind.COOL) cool = d;
        }
        assertNotNull(cool);
        assertEquals("hz_60", cool.action);
        assertTrue("actúa antes de 43 °C: " + temp, temp < 43f);
        assertEquals(HugoPolicy.Kind.COOL_END, h.update(60f, 0f, 39f, 0, t + 60_000).kind);
    }

    @Test public void hugoNoDecideNadaSinDatos() {
        HugoPolicy h = new HugoPolicy();
        assertNull(feed(h, Float.NaN, 33f, 30, new long[]{0}));
        assertEquals(0, h.target());
    }

    /* ---------- Combos y red ---------- */

    @Test public void comboGrabadoSeLimpiaYSeReproduce() throws Exception {
        List<float[]> raw = new ArrayList<>();
        for (String l : Arrays.asList("T 0 D 4 0.8000 0.5000", "T 50 M 4 0.8000 0.4000", "T 60 D 7 0.2000 0.7000", "T 90 U 7 0.2000 0.7000",
                "T 120 U 4 0.8000 0.4000", "T 900 D 0 0.5000 0.0200", "T 950 U 0 0.5000 0.0200")) raw.add(Macro.parseTrack(l));
        List<float[]> t = Macro.cleanTrack(raw);
        assertEquals("sin el toque de parar", 5, t.size());
        Macro m = new Macro();
        Macro.Step st = new Macro.Step();
        st.type = Macro.TRACK;
        st.track.addAll(t);
        m.steps.add(st);
        Macro back = Macro.decode(Macro.encode(Arrays.asList(m))).get(0);
        assertTrue(back.recorded());
        List<String> log = new ArrayList<>();
        back.play(new Macro.Sink() {
            @Override public void down(int k, float u, float v) { log.add("D" + k); }
            @Override public void move(int k, float u, float v) { log.add("M" + k); }
            @Override public void up(int k) { log.add("U" + k); }
            @Override public void sleep(long ms) { log.add("+" + ms); }
        }, 3, () -> true);
        assertEquals("[D3, +50, M3, +10, D4, +30, U4, +30, U3]", log.toString());
        assertNull(Macro.parseTrack("T 12 D"));
    }

    @Test public void pingConVariacionYPerdida() {
        NetProbe.Result r = NetProbe.parse("64 bytes: time=40.0 ms\n64 bytes: time=60.0 ms\n64 bytes: time=50.0 ms\n4 packets transmitted, 3 received, 25% packet loss");
        assertEquals(50, r.avg);
        assertEquals(15, r.jitter);
        assertEquals(25, r.loss);
        assertEquals(-1, NetProbe.parse("100% packet loss").avg);
    }
}
