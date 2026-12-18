package dev.voidclient.render;

import dev.voidclient.core.ModuleManager;
import dev.voidclient.module.client.InterfaceModule;
import dev.voidclient.util.ColorUtil;

/**
 * Color system of the whole mod. Everything reads its colors from here, so changing Theme / Background
 * in the menu recolors the GUI, HUD and panels instantly.
 *
 * Call {@link #refresh()} once per frame before drawing.
 */
public final class Theme {
    private Theme() {}

    public static final int TEXT  = 0xFFE8E8EE;
    public static final int MUTED = 0xFF8A8A98;
    public static final int DIM   = 0x88000000;

    /** Preset accent colors shown as swatches in the menu top bar. */
    public static final String[] PRESET_NAMES = {"Purple", "Blue", "Cyan", "Green", "Lime", "Yellow", "Orange", "Red", "Pink"};
    public static final int[] PRESET_COLORS = {0x9D5CFF, 0x4D8DFF, 0x2FD8F0, 0x3DDC84, 0xB6F23A, 0xFFD23F, 0xFF8A3D, 0xFF4D5E, 0xFF6FD8};

    // Updated by refresh() every frame. Non-final on purpose: they follow the chosen background style.
    public static int BG        = 0xF00E0E12;
    public static int HEADER    = 0xFF15151B;
    public static int ROW_HOVER = 0xFF1F1F27;
    public static int SETTINGS  = 0xFF121217;
    public static int OFF_PILL  = 0xFF34343E;
    public static int BORDER    = 0xFF2A2A33;

    private static int accent = 0xFF9D5CFF;
    private static int accent2 = 0xFFD05CFF;

    public static int presetColor(String name) {
        for (int i = 0; i < PRESET_NAMES.length; i++) if (PRESET_NAMES[i].equals(name)) return PRESET_COLORS[i];
        return -1;
    }

    /** Recomputes accent + background colors and selects the font. Cheap; call at the start of every frame. */
    public static void refresh() {
        InterfaceModule ui = ModuleManager.INTERFACE;
        if (ui == null) return;

        // ---- accent
        String theme = ui.theme.get();
        int rgb;
        if (theme.equals("Rainbow")) {
            float hue = (System.currentTimeMillis() % 6000L) / 6000f * 360f;
            rgb = ColorUtil.hsvToRgb(hue, 0.60f, 1f);
        } else if (theme.equals("Custom")) {
            rgb = ui.accent.get();
        } else {
            int p = presetColor(theme);
            rgb = p >= 0 ? p : ui.accent.get();
        }
        accent = 0xFF000000 | rgb;
        accent2 = 0xFF000000 | ColorUtil.hsvToRgb(ColorUtil.hue(rgb) + 38f, 0.62f, 1f);

        // ---- background style
        switch (ui.background.get()) {
            case "AMOLED" -> set(0xF2000000, 0xFF090909, 0xFF161616, 0xFF050505, 0xFF2C2C2C, 0xFF1E1E1E);
            case "Midnight" -> set(0xF00B1020, 0xFF111832, 0xFF1A2444, 0xFF0D142A, 0xFF2B3558, 0xFF26305A);
            case "Graphite" -> set(0xF01B1C20, 0xFF25262C, 0xFF30323A, 0xFF202127, 0xFF474A55, 0xFF3A3C46);
            case "Tinted" -> set(
                    ColorUtil.withAlpha(ColorUtil.lerp(0xFF0A0A0E, accent, 0.10f), 0.94f),
                    ColorUtil.lerp(0xFF0E0E13, accent, 0.16f),
                    ColorUtil.lerp(0xFF14141A, accent, 0.24f),
                    ColorUtil.lerp(0xFF0C0C10, accent, 0.12f),
                    ColorUtil.lerp(0xFF2A2A34, accent, 0.30f),
                    ColorUtil.lerp(0xFF1C1C24, accent, 0.30f));
            default -> set(0xF00E0E12, 0xFF15151B, 0xFF1F1F27, 0xFF121217, 0xFF34343E, 0xFF2A2A33);
        }

        // ---- font
        String f = ui.font.get();
        String id = switch (f) {
            case "Sarabun" -> "sarabun";
            case "Prompt" -> "prompt";
            case "IBM Plex Thai" -> "plex";
            default -> null; // "Minecraft"
        };
        Gfx.setFont(id, ui.fontOffset.getInt());
    }

    private static void set(int bg, int header, int hover, int settings, int pill, int border) {
        BG = bg; HEADER = header; ROW_HOVER = hover; SETTINGS = settings; OFF_PILL = pill; BORDER = border;
    }

    public static int accent() { return accent; }
    public static int accent2() { return accent2; }

    public static int accentDim() { return ColorUtil.lerp(0xFF0E0E12, accent, 0.35f); }

    public static int accentAlpha(float a) { return ColorUtil.withAlpha(accent, a); }
}
