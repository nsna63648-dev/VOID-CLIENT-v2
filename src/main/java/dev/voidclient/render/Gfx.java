package dev.voidclient.render;

import dev.voidclient.core.ModuleManager;
import dev.voidclient.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Tiny 2D render layer used by the GUI and HUD. {@link #alpha} fades everything (open/close animation).
 * All text goes through here so the selected font (Thai + English TTF) applies to the whole mod.
 */
public final class Gfx {
    private Gfx() {}

    /** Global alpha multiplier, 0..1. */
    public static float alpha = 1f;

    // ------------------------------------------------------------------ font
    private static String fontName = null;          // null = vanilla Minecraft font
    private static int fontYOffset = 0;
    private static final Map<String, Text> TEXT_CACHE = new HashMap<>();
    private static final Map<String, Integer> WIDTH_CACHE = new HashMap<>();

    private static TextRenderer tr() { return MinecraftClient.getInstance().textRenderer; }

    /** Called once per frame by {@link Theme#refresh()} with the font chosen in Interface settings. */
    public static void setFont(String name, int yOffset) {
        fontYOffset = yOffset;
        if (java.util.Objects.equals(name, fontName)) return;
        fontName = name;
        TEXT_CACHE.clear();
        WIDTH_CACHE.clear();
    }

    private static Text styled(String s) {
        Text t = TEXT_CACHE.get(s);
        if (t == null) {
            if (TEXT_CACHE.size() > 2048) TEXT_CACHE.clear();
            if (fontName == null) {
                t = Text.literal(s);
            } else {
                Style style = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("void_client", fontName)));
                t = Text.literal(s).setStyle(style);
            }
            TEXT_CACHE.put(s, t);
        }
        return t;
    }

    // ------------------------------------------------------------------ shapes
    public static void rect(DrawContext c, int x, int y, int w, int h, int argb) {
        if (w <= 0 || h <= 0) return;
        int col = ColorUtil.withAlpha(argb, alpha);
        if ((col >>> 24) == 0) return;
        c.fill(x, y, x + w, y + h, col);
    }

    /** Rectangle with 1px cut corners (cheap rounded look). */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int argb) {
        if (w < 3 || h < 3) { rect(c, x, y, w, h, argb); return; }
        rect(c, x + 1, y, w - 2, 1, argb);
        rect(c, x, y + 1, w, h - 2, argb);
        rect(c, x + 1, y + h - 1, w - 2, 1, argb);
    }

    /** Vertical gradient (top color -> bottom color). */
    public static void gradV(DrawContext c, int x, int y, int w, int h, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        int a = ColorUtil.withAlpha(top, alpha);
        int b = ColorUtil.withAlpha(bottom, alpha);
        if ((a >>> 24) == 0 && (b >>> 24) == 0) return;
        c.fillGradient(x, y, x + w, y + h, a, b);
    }

    public static void outline(DrawContext c, int x, int y, int w, int h, int argb) {
        rect(c, x, y, w, 1, argb);
        rect(c, x, y + h - 1, w, 1, argb);
        rect(c, x, y + 1, 1, h - 2, argb);
        rect(c, x + w - 1, y + 1, 1, h - 2, argb);
    }

    /** Soft neon glow around a rectangle (3 fading outlines). */
    public static void glow(DrawContext c, int x, int y, int w, int h, int argb, float strength) {
        outline(c, x - 1, y - 1, w + 2, h + 2, ColorUtil.withAlpha(argb, 0.50f * strength));
        outline(c, x - 2, y - 2, w + 4, h + 4, ColorUtil.withAlpha(argb, 0.22f * strength));
        outline(c, x - 3, y - 3, w + 6, h + 6, ColorUtil.withAlpha(argb, 0.09f * strength));
    }

    // ------------------------------------------------------------------ text
    public static void text(DrawContext c, String s, int x, int y, int argb) {
        if (s == null || s.isEmpty()) return;
        int col = ColorUtil.withAlpha(argb, alpha);
        if ((col >>> 24) < 8) return; // near-invisible text would be drawn opaque by the vanilla renderer
        c.drawText(tr(), styled(s), x, y + fontYOffset, col, false);
    }

    public static void textRight(DrawContext c, String s, int rightX, int y, int argb) {
        text(c, s, rightX - width(s), y, argb);
    }

    public static void textCentered(DrawContext c, String s, int centerX, int y, int argb) {
        text(c, s, centerX - width(s) / 2, y, argb);
    }

    public static int width(String s) {
        if (s == null || s.isEmpty()) return 0;
        Integer w = WIDTH_CACHE.get(s);
        if (w == null) {
            if (WIDTH_CACHE.size() > 2048) WIDTH_CACHE.clear();
            w = tr().getWidth(styled(s));
            WIDTH_CACHE.put(s, w);
        }
        return w;
    }
}
