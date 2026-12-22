package com.argentum.app.core;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import com.argentum.app.db.ArgentumDb;

/**
 * Motor de personalizacion total de ARGENTUM:
 * - 6 temas Glass / Cristal / Neon (Liquid Glass, Crystal Aurora, Neon Cyber, AMOLED, Cryo Ice, Diablo)
 * - 5 estilos de iconos (Crystal Glass, Neon Ring, Cyber Hex, Minimal Pill, Original)
 * - 4 animaciones de arranque de juego (Energy Cube, X-Neo Tunnel, Cryo Wave, Diablo Pulse)
 * - 5 filtros visuales Hunt Mode para el juego
 * - Generador de fondos de pantalla cristalizados (WallpaperManager) + acento del sistema via Shizuku
 */
public final class ThemeEngine {
    private static final String PREF = "argentum_theme";

    private static int argb(String hex) {
        String h = hex.startsWith("#") ? hex.substring(1) : hex;
        long v = Long.parseLong(h, 16);
        if (h.length() == 6) v |= 0xFF000000L;
        return (int) v;
    }

    public static final class Theme {
        public final String id, name;
        public final int bgTop, bgBottom, surface, surfaceGlass, accent, accent2, soft, stroke;
        Theme(String id, String name, String bgTop, String bgBottom, String surface, String surfaceGlass,
              String accent, String accent2, String soft, String stroke) {
            this.id = id; this.name = name;
            this.bgTop = argb(bgTop);
            this.bgBottom = argb(bgBottom);
            this.surface = argb(surface);
            this.surfaceGlass = argb(surfaceGlass);
            this.accent = argb(accent);
            this.accent2 = argb(accent2);
            this.soft = argb(soft);
            this.stroke = argb(stroke);
        }
    }

    public static final Theme[] THEMES = {
        new Theme("liquid_glass", "Liquid Glass", "#141028", "#07070D", "#CC191A2B", "#662A2648", "#7C3AED", "#38BDF8", "#E0D4FF", "#66A855F7"),
        new Theme("crystal_aurora", "Crystal Aurora", "#0B1D2C", "#060810", "#CC111D2B", "#591A3448", "#06B6D4", "#8B5CF6", "#A5F3FC", "#6622D3EE"),
        new Theme("neon_cyber", "Neon Cyber", "#1A0826", "#07050C", "#D9151224", "#662B1642", "#EC4899", "#8B5CF6", "#FBCFE8", "#80F472B6"),
        new Theme("cryo_ice", "Cryo Ice", "#081C2E", "#040A12", "#CC0F1F2E", "#591B3A54", "#0EA5E9", "#2DD4BF", "#BAE6FD", "#6638BDF8"),
        new Theme("diablo_crimson", "Diablo Crimson", "#280912", "#090507", "#D91D1014", "#663B1420", "#EF4444", "#F97316", "#FECACA", "#80FB7185"),
        new Theme("obsidian", "AMOLED Obsidian", "#000000", "#050508", "#E6111116", "#661E1E28", "#7C3AED", "#A855F7", "#D8B4FE", "#44FFFFFF")
    };

    public static final String[][] ICON_STYLES = {
        {"crystal", "Crystal Glass"},
        {"neon_ring", "Neon Ring"},
        {"cyber_hex", "Cyber Hex"},
        {"minimal", "Minimal Pill"},
        {"original", "Original APK"}
    };

    public static final String[][] LAUNCH_FX = {
        {"cube", "Energy Cube"},
        {"tunnel", "X-Neo Tunnel"},
        {"cryo", "Cryo Wave"},
        {"diablo", "Diablo Pulse"},
        {"none", "Instantaneo"}
    };

    public static final String[][] LENS_FILTERS = {
        {"off", "Apagado", "#00000000"},
        {"eagle", "Eagle Eye (Contraste)", "#18FFD54F"},
        {"night", "Night Vision (Tactico)", "#1F00E676"},
        {"cyber", "Cyberpunk (Neon)", "#1CE040FB"},
        {"dimmer", "AMOLED Dimmer (-brillo)", "#4D000000"}
    };

    public static final int[] CROSSHAIR_COLORS = {
        0xFFD8B4FE,
        0xFF22D3EE,
        0xFF34D399,
        0xFFFB7185,
        0xFFF5B63C
    };

    private ThemeEngine() {}

    private static SharedPreferences p(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    public static String themeId(Context c) { return p(c).getString("theme", "liquid_glass"); }
    public static void setTheme(Context c, String id) { p(c).edit().putString("theme", id).apply(); }

    public static Theme current(Context c) {
        String id = themeId(c);
        for (Theme t : THEMES) if (t.id.equals(id)) return t;
        return THEMES[0];
    }

    public static String iconStyle(Context c) { return p(c).getString("icon_style", "crystal"); }
    public static void setIconStyle(Context c, String s) { p(c).edit().putString("icon_style", s).apply(); }

    public static String launchFx(Context c) { return p(c).getString("launch_fx", "cube"); }
    public static void setLaunchFx(Context c, String s) { p(c).edit().putString("launch_fx", s).apply(); }

    public static String lensFilter(Context c) { return p(c).getString("lens", "off"); }
    public static void setLensFilter(Context c, String s) { p(c).edit().putString("lens", s).apply(); }

    public static int lensColor(Context c) {
        String id = lensFilter(c);
        for (String[] f : LENS_FILTERS) if (f[0].equals(id)) return Color.parseColor(f[2]);
        return 0;
    }

    public static int crosshairStyle(Context c) { return p(c).getInt("ch_style", 0); } // 0=Cross+Circle, 1=Dot, 2=Cross, 3=Chevron
    public static void setCrosshairStyle(Context c, int s) { p(c).edit().putInt("ch_style", s).apply(); }

    public static int crosshairColorIdx(Context c) { return p(c).getInt("ch_color", 0); }
    public static void setCrosshairColorIdx(Context c, int i) { p(c).edit().putInt("ch_color", i % CROSSHAIR_COLORS.length).apply(); }
    public static int crosshairColor(Context c) { return CROSSHAIR_COLORS[Math.abs(crosshairColorIdx(c)) % CROSSHAIR_COLORS.length]; }

    public static int crosshairSizeDp(Context c) { return p(c).getInt("ch_size", 12); }
    public static void setCrosshairSizeDp(Context c, int dp) { p(c).edit().putInt("ch_size", Math.max(6, Math.min(28, dp))).apply(); }

    public static int glassAlpha(Context c) { return p(c).getInt("glass_alpha", 82); } // 40..100%
    public static void setGlassAlpha(Context c, int a) { p(c).edit().putInt("glass_alpha", Math.max(40, Math.min(100, a))).apply(); }

    /** Genera un fondo de pantalla cristalizado / Liquid Glass de alta calidad en memoria. */
    public static Bitmap generateCrystalWallpaper(Context c, int w, int h) {
        Theme th = current(c);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 1. Degradado base profundo
        p.setShader(new LinearGradient(0, 0, w, h, th.bgTop, th.bgBottom, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // 2. Orbes luminosos difusos (Liquid Aurora)
        float[][] orbs = {{0.2f, 0.25f, 0.55f}, {0.82f, 0.38f, 0.48f}, {0.35f, 0.78f, 0.60f}};
        int[] orbColors = {th.accent, th.accent2, th.soft};
        for (int i = 0; i < orbs.length; i++) {
            float cx = w * orbs[i][0], cy = h * orbs[i][1], r = Math.min(w, h) * orbs[i][2];
            int col = Color.argb(115, Color.red(orbColors[i]), Color.green(orbColors[i]), Color.blue(orbColors[i]));
            p.setShader(new RadialGradient(cx, cy, r, col, Color.TRANSPARENT, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, r, p);
        }
        p.setShader(null);

        // 3. Facetas de cristal / vidrio esmerilado geometrico
        for (int i = 0; i < 14; i++) {
            float x1 = ((i * 173) % 100) / 100f * w;
            float y1 = ((i * 251) % 100) / 100f * h;
            float size = Math.min(w, h) * (0.22f + (i % 4) * 0.11f);
            Path shard = new Path();
            shard.moveTo(x1, y1 - size * 0.6f);
            shard.lineTo(x1 + size * 0.7f, y1 + size * 0.1f);
            shard.lineTo(x1 - size * 0.1f, y1 + size * 0.75f);
            shard.lineTo(x1 - size * 0.65f, y1);
            shard.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(18 + (i % 3) * 8, 255, 255, 255));
            cv.drawPath(shard, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.2f);
            p.setColor(Color.argb(46, Color.red(th.soft), Color.green(th.soft), Color.blue(th.soft)));
            cv.drawPath(shard, p);
        }

        // 4. Paneles flotantes tipo Liquid Glass con reflejo especular
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(Color.argb(65, 255, 255, 255));
        cv.drawRoundRect(w * 0.10f, h * 0.18f, w * 0.90f, h * 0.44f, 48f, 48f, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(20, 255, 255, 255));
        cv.drawRoundRect(w * 0.10f, h * 0.18f, w * 0.90f, h * 0.44f, 48f, 48f, p);
        return bmp;
    }

    /** Aplica el fondo de pantalla cristalizado generado al telefono real. */
    public static String applyCrystalWallpaper(Context c, int whichFlags) {
        try {
            WallpaperManager wm = WallpaperManager.getInstance(c);
            android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
            int w = Math.max(720, dm.widthPixels);
            int h = Math.max(1280, dm.heightPixels);
            Bitmap bmp = generateCrystalWallpaper(c, w, h);
            wm.setBitmap(bmp, null, true, whichFlags);
            bmp.recycle();
            ArgentumDb.get(c).addEvent("Fondo Cristal aplicado", current(c).name);
            return "Fondo cristalizado '" + current(c).name + "' aplicado correctamente.";
        } catch (Throwable t) {
            return "No se pudo aplicar el fondo: " + t.getMessage();
        }
    }

    /** Personaliza acento y forma de iconos del sistema Android (Material You / AOSP) via Shizuku/ADB. */
    public static String applySystemThemeAccent(Context c, String hexColor, String iconShapePkg) {
        if (!PrivilegeEngine.isPrivileged()) {
            return "Requiere Shizuku, Root o ADB conectado para cambiar el acento/iconos del sistema.";
        }
        String json = "{\\\"android.theme.customization.accent_color\\\":\\\"" + hexColor.replace("#", "") + "\\\""
                + (iconShapePkg == null || iconShapePkg.isEmpty() ? "" : ",\\\"android.theme.customization.adaptive_icon_shape\\\":\\\"" + iconShapePkg + "\\\"")
                + "}";
        String res = ShizukuBridge.exec("settings put secure theme_customization_overlay_packages '" + json + "'");
        ArgentumDb.get(c).addEvent("Sistema Personalizado", "Acento " + hexColor + " aplicado");
        return "Acento Material You enviado (" + hexColor + "): " + res;
    }

    public static String listSystemOverlays() {
        if (!PrivilegeEngine.isPrivileged()) return "Requiere Shizuku/ADB/Root para listar overlays del sistema.";
        return ShizukuBridge.exec("cmd overlay list | grep -iE 'theme|icon|font|accent' | head -n 30");
    }
}
