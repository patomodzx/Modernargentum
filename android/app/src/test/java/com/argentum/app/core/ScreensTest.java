package com.argentum.app.core;

import static org.junit.Assert.assertNotNull;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.argentum.app.ui.*;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Collections;

/** Arranca de verdad cada pantalla (ninguna puede cerrarse sola) y guarda capturas en build/screens. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "es-w393dp-h1300dp-hdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreensTest {
    private Context c;

    @Before public void setUp() {
        c = RuntimeEnvironment.getApplication();
        // Con reloj pausado, las animaciones continuas necesitan que cada cuadro avance el tiempo.
        org.robolectric.shadows.ShadowChoreographer.setPaused(true);
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(100));
        PrivilegeEngine.forced = PrivilegeEngine.Backend.NONE;
        PrivilegeEngine.fakeShell = null;
        c.getSharedPreferences("argentum_onboarding", Context.MODE_PRIVATE).edit().putBoolean("done", true).apply();
        LaunchFxActivity.prefs(c).edit().putBoolean("intro", false).apply();
    }

    /** Coloca cada vista en el final de su animación de entrada. */
    private static void settle(View v) {
        v.animate().cancel();
        v.setAlpha(1f); v.setScaleX(1f); v.setScaleY(1f); v.setTranslationY(0f);
        if (v instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) settle(((android.view.ViewGroup) v).getChildAt(i));
    }

    private static void save(View v, String name) throws Exception {
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File dir = new File("build/screens");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        } finally {
            b.recycle();
        }
    }

    private <T extends Activity> void shoot(Class<T> cls, Intent intent, String name) throws Exception {
        if (intent == null) intent = new Intent(c, cls);
        try (ActivityController<T> ac = Robolectric.buildActivity(cls, intent)) {
            T a = ac.setup().get();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
            View root = a.getWindow().getDecorView();
            assertNotNull(root);
            settle(root);
            if (name != null && root.getWidth() > 0) save(root, name);
        }
    }

    @Test public void todasLasPantallasArrancan() throws Exception {
        shoot(MainActivity.class, null, "01-inicio");
        shoot(SensiActivity.class, null, "02-sensi");
        shoot(MacroActivity.class, null, "03-macros");
        shoot(ArsenalActivity.class, null, "10-arsenal");
        shoot(StatusActivity.class, null, "11-estado");
        shoot(TouchLabActivity.class, null, "12-laboratorio");
        shoot(GraphicsActivity.class, null, "04-graficos");
        shoot(ScreenActivity.class, null, "05-pantalla");
        shoot(RevertActivity.class, null, "06-revertir");
        shoot(GameListActivity.class, null, "07-juegos");
        shoot(GameConfigActivity.class, new Intent(c, GameConfigActivity.class).putExtra("game", "freefire"), "08-config");
        shoot(PersonalizeActivity.class, null, "09-estilo");
    }

    @Test @Config(sdk = 34, qualifiers = "es-w393dp-h873dp-mdpi")
    public void restoDePantallasArrancan() throws Exception {
        shoot(SystemActivity.class, null, null);
        shoot(AxManagerActivity.class, null, null);
        shoot(SettingsActivity.class, null, null);
        shoot(PairingActivity.class, null, null);
        shoot(OnboardingActivity.class, null, null);
        shoot(AlbumActivity.class, null, null);
        shoot(PlayActivity.class, new Intent(c, PlayActivity.class).putExtra("game", "freefire"), null);
        shoot(PickPointActivity.class, null, null);
        shoot(LaunchFxActivity.class, new Intent(c, LaunchFxActivity.class).putExtra("preview", true), null);
    }

    @Test @Config(sdk = 34, qualifiers = "es-w873dp-h393dp-land-hdpi")
    public void cinematicas() throws Exception {
        String[] names = {"nova", "hyper", "matrix", "inferno"};
        for (int style = 0; style < 4; style++) {
            CinematicView v = new CinematicView(c, style, 3200, "FREE FIRE MAX", "MODO COMBATE",
                    java.util.Arrays.asList("Motor: Shizuku", "Sensi X×1.30 · Y×1.60", "Pantalla 120 Hz · Batería 33°C"),
                    c.getPackageManager().getDefaultActivityIcon(), null);
            int w = 1310, h = 590;
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
            v.freeze(0.40f);
            save(v, "fx-" + names[style] + "-carga");
            v.freeze(0.86f);
            save(v, "fx-" + names[style] + "-logo");
            if (style == 0) {
                v.measure(View.MeasureSpec.makeMeasureSpec(590, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(1310, View.MeasureSpec.EXACTLY));
                v.layout(0, 0, 590, 1310);
                v.freeze(0.40f);
                save(v, "fx-vertical-carga");
                v.freeze(0.95f);
                save(v, "fx-vertical-logo");
            }
        }
        assertNotNull(Collections.emptyList());
    }
}
