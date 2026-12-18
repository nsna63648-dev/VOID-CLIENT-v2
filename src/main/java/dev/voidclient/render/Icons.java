package dev.voidclient.render;

import dev.voidclient.core.Module;
import dev.voidclient.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

import java.util.HashMap;
import java.util.Map;

/**
 * 9x9 pixel-art icons drawn with plain rectangles (no texture files needed), tinted with any color.
 * '1' = full color, '2' = softer fill, '.' = empty.
 */
public final class Icons {
    private Icons() {}

    public static final int SIZE = 9;

    private static final Map<String, String[]> ICONS = new HashMap<>();
    private static final Map<String, String> BY_MODULE = new HashMap<>();

    private static void icon(String id, String... rows) { ICONS.put(id, rows); }

    static {
        icon("totem",
                ".1111111.",
                ".1.....1.",
                ".1..1..1.",
                ".1.111.1.",
                ".1..1..1.",
                ".1.....1.",
                "..1...1..",
                "...1.1...",
                "....1....");
        icon("anchor",
                "...111...",
                "...1.1...",
                "...111...",
                ".1111111.",
                "....1....",
                "....1....",
                "1...1...1",
                ".1..1..1.",
                "..11111..");
        icon("crystal",
                "....1....",
                "...121...",
                "..12221..",
                ".1222221.",
                "122222221",
                ".1222221.",
                "..12221..",
                "...121...",
                "....1....");
        icon("aim",
                "....1....",
                "..11111..",
                ".1..1..1.",
                ".1.....1.",
                "1111.1111",
                ".1.....1.",
                ".1..1..1.",
                "..11111..",
                "....1....");
        icon("mace",
                "..1.1.1..",
                ".1.111.1.",
                "..11111..",
                ".1.111.1.",
                "..1.1.1..",
                "....1....",
                "....1....",
                "....1....",
                "....1....");
        icon("automace",
                "...111...",
                "..11111..",
                "...111...",
                "....1....",
                "....1....",
                "....1....",
                ".1..1..1.",
                "..11111..",
                "...111...");
        icon("trigger",
                ".....111.",
                "....111..",
                "...111...",
                "..11111..",
                ".....11..",
                "....11...",
                "...11....",
                "..11.....",
                "..1......");
        icon("interface",
                "1111.1111",
                "1..1.1..1",
                "1..1.1..1",
                "1111.1111",
                ".........",
                "1111.1111",
                "1..1.1..1",
                "1..1.1..1",
                "1111.1111");
        icon("hud",
                ".........",
                "11.111111",
                ".........",
                "11.1111..",
                ".........",
                "11.11111.",
                ".........",
                "11.111...",
                ".........");
        icon("sound",
                "....1....",
                "...11.1..",
                ".1111..1.",
                ".1111.1.1",
                ".1111.1.1",
                ".1111.1.1",
                ".1111..1.",
                "...11.1..",
                "....1....");
        icon("mute",
                "....1....",
                "...11....",
                ".1111.1.1",
                ".1111..1.",
                ".1111...1",
                ".1111..1.",
                ".1111.1.1",
                "...11....",
                "....1....");
        icon("combat",
                "1.......1",
                ".1.....1.",
                "..1...1..",
                "...1.1...",
                "....1....",
                "...1.1...",
                "..1...1..",
                ".11...11.",
                "11.....11");
        icon("client",
                "...111...",
                ".1.111.1.",
                "..11.11..",
                "111...111",
                "111...111",
                "111...111",
                "..11.11..",
                ".1.111.1.",
                "...111...");
        icon("default",
                ".........",
                "..11111..",
                ".1.....1.",
                ".1.....1.",
                ".1..1..1.",
                ".1.....1.",
                ".1.....1.",
                "..11111..",
                ".........");

        BY_MODULE.put("Auto Totem", "totem");
        BY_MODULE.put("Anchor Training", "anchor");
        BY_MODULE.put("Auto Crystal", "crystal");
        BY_MODULE.put("Aim Bot", "aim");
        BY_MODULE.put("Mace Kill", "mace");
        BY_MODULE.put("Auto Mace", "automace");
        BY_MODULE.put("Trigger Bot", "trigger");
        BY_MODULE.put("Interface", "interface");
        BY_MODULE.put("HUD", "hud");
        BY_MODULE.put("Sounds", "sound");
    }

    /** Icon id for a module (falls back to a generic icon for modules added later). */
    public static String of(Module m) { return BY_MODULE.getOrDefault(m.getName(), "default"); }

    public static String ofCategory(String categoryName) {
        return categoryName.equalsIgnoreCase("COMBAT") ? "combat" : "client";
    }

    public static void draw(DrawContext c, String id, int x, int y, int color) {
        String[] rows = ICONS.getOrDefault(id, ICONS.get("default"));
        int soft = ColorUtil.withAlpha(color, 0.45f);
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int start = -1;
            char cur = '.';
            for (int col = 0; col <= row.length(); col++) {
                char ch = col < row.length() ? row.charAt(col) : '.';
                if (ch != cur) {
                    if (cur != '.') Gfx.rect(c, x + start, y + r, col - start, 1, cur == '1' ? color : soft);
                    start = col;
                    cur = ch;
                }
            }
        }
    }
}
