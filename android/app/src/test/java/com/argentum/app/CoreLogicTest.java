package com.argentum.app;

import com.argentum.app.core.AiCopilot;
import com.argentum.app.core.Lang;
import com.argentum.app.core.ThemeEngine;
import com.argentum.app.db.ArgentumDb;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CoreLogicTest {

    @Test
    public void aiCopilotAppliesTrialCorrectly() {
        ArgentumDb.Config c = new ArgentumDb.Config();
        AiCopilot.applyTrial(c, "fluidity:smooth");
        assertEquals("smooth", c.fluidity);
        AiCopilot.applyTrial(c, "dpi:200");
        assertEquals(200, c.dpi);
        AiCopilot.applyTrial(c, "mode:performance");
        assertEquals("performance", c.mode);
        AiCopilot.applyTrial(c, "fpsCap:90");
        assertEquals(90, c.fpsCap);
    }

    @Test
    public void aiCopilotScoresSmoothHigherThanJanky() {
        ArgentumDb.Session smooth = new ArgentumDb.Session();
        smooth.avgFps = 90f; smooth.low1 = 80f; smooth.jank = 1;
        ArgentumDb.Session janky = new ArgentumDb.Session();
        janky.avgFps = 55f; janky.low1 = 30f; janky.jank = 25;
        assertTrue(AiCopilot.score(smooth) > AiCopilot.score(janky));
    }

    @Test
    public void copilotFirstMatchIsTheReference() {
        assertEquals(AiCopilot.TRIALS.length, AiCopilot.LABELS.length);
        assertEquals("base:base", AiCopilot.TRIALS[0]);
        ArgentumDb.Config c = new ArgentumDb.Config();
        AiCopilot.applyTrial(c, "resScale:80");
        AiCopilot.applyTrial(c, "fn:net_bg");
        assertEquals(80, c.resScale);
        assertEquals("net_bg", c.plugins);
    }

    @Test
    public void langSupportsFifteenLanguagesPlusAuto() {
        assertEquals(16, Lang.LOCALES.length);
        assertEquals("auto", Lang.LOCALES[0][0]);
    }

    @Test
    public void themeEngineHasGlassThemesIconsAndFilters() {
        assertTrue(ThemeEngine.THEMES.length >= 6);
        assertTrue(ThemeEngine.ICON_STYLES.length >= 5);
        assertTrue(ThemeEngine.LAUNCH_FX.length >= 5);
        assertTrue(ThemeEngine.LENS_FILTERS.length >= 5);
        assertTrue(ThemeEngine.CROSSHAIR_COLORS.length >= 5);
    }
}
