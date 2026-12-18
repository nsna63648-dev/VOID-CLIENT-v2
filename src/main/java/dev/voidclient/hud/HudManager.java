package dev.voidclient.hud;

import dev.voidclient.core.Module;
import dev.voidclient.core.ModuleManager;
import dev.voidclient.gui.VoidScreen;
import dev.voidclient.module.client.HudModule;
import dev.voidclient.render.Gfx;
import dev.voidclient.render.Icons;
import dev.voidclient.render.Panel;
import dev.voidclient.render.Theme;
import dev.voidclient.util.ColorUtil;
import dev.voidclient.util.Keys;
import dev.voidclient.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Draws the enabled-module list, training panels and notification toasts. */
public final class HudManager {
    private HudManager() {}

    /** Right edge and top of the module list (saved in config). rightX < 0 = default (screen right). */
    public static int rightX = -1;
    public static int y = 6;

    /** Bounds of the module list from the last frame: x, y, w, h (used for dragging in the GUI). */
    public static final int[] BOUNDS = new int[4];

    private static final int LINE_H = 13;

    private record Toast(String text, long until) {}
    private static final List<Toast> TOASTS = new ArrayList<>();

    /** One HUD list line: module, text, suffix. */
    private record Entry(Module module, String main, String suffix) {
        String full() { return suffix.isEmpty() ? main : main + " " + suffix; }
    }

    public static void notify(String text) {
        TOASTS.add(new Toast(text, System.currentTimeMillis() + 3000));
        if (TOASTS.size() > 5) TOASTS.remove(0);
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        Theme.refresh();

        // per-frame work of modules (Aim Bot smoothing)
        if (mc.currentScreen == null) ModuleManager.frame();

        Gfx.alpha = 1f;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();

        drawPanels(ctx, sh);
        drawList(ctx, mc, sw);
        drawToasts(ctx, sw);
    }

    private static void drawPanels(DrawContext ctx, int sh) {
        int py = 40;
        for (Module m : ModuleManager.all()) {
            List<String> lines = m.safePanelLines();
            if (lines == null || lines.isEmpty()) continue;
            py += Panel.draw(ctx, 6, py, Lang.t(m.getName()), lines) + 4;
        }
    }

    private static void drawList(DrawContext ctx, MinecraftClient mc, int sw) {
        HudModule cfg = ModuleManager.HUD;
        boolean guiOpen = mc.currentScreen instanceof VoidScreen;
        if (!cfg.isEnabled() && !guiOpen) return;
        boolean icons = ModuleManager.INTERFACE.icons.isOn();
        int iconW = icons ? Icons.SIZE + 3 : 0;

        List<Entry> entries = new ArrayList<>();
        if (cfg.isEnabled()) {
            for (Module m : ModuleManager.all()) {
                if (!(m.isEnabled() && m.isToggleable() && m != cfg)) continue;
                String main = Lang.t(m.getName());
                if (cfg.showKeybind.isOn() && m.keybind.isBound()) main += " [" + Keys.name(m.keybind.get()) + "]";
                String suffix = "";
                if (cfg.showInfo.isOn()) {
                    if (!m.isActive()) suffix = Lang.t("inactive (singleplayer only)");
                    else if (m.getHudInfo() != null) suffix = m.getHudInfo();
                }
                entries.add(new Entry(m, main, suffix));
            }
            Comparator<Entry> byName = Comparator.comparing(Entry::main);
            Comparator<Entry> byWidth = Comparator.comparingInt((Entry e) -> Gfx.width(e.full())).reversed();
            entries.sort(cfg.sort.is("Alphabetical") ? byName : byWidth);
        }

        int rx = rightX >= 0 ? rightX : sw - 4;
        int maxW = 0;
        for (Entry e : entries) maxW = Math.max(maxW, Gfx.width(e.full()) + iconW);
        boolean placeholder = entries.isEmpty();
        if (placeholder) maxW = Gfx.width("HUD");

        int totalH = Math.max(1, entries.size()) * LINE_H;
        BOUNDS[0] = rx - maxW - 8;
        BOUNDS[1] = y;
        BOUNDS[2] = maxW + 8;
        BOUNDS[3] = totalH;

        if (placeholder) {
            if (guiOpen) {
                Gfx.rect(ctx, BOUNDS[0], y, BOUNDS[2], LINE_H, Theme.BG);
                Gfx.text(ctx, "HUD", rx - 4 - Gfx.width("HUD"), y + 3, Theme.MUTED);
            }
        } else {
            int accent = Theme.accent();
            int dark = ColorUtil.lerp(accent, Theme.accent2(), 1f);
            int i = 0;
            for (Entry e : entries) {
                int ly = y + i * LINE_H;
                int w = Gfx.width(e.full()) + iconW;
                if (cfg.background.isOn()) Gfx.rect(ctx, rx - w - 8, ly, w + 8, LINE_H, ColorUtil.withAlpha(Theme.BG, 0.80f));
                int col = ColorUtil.lerp(accent, dark, entries.size() > 1 ? i / (float) (entries.size() - 1) : 0f);
                Gfx.rect(ctx, rx - 2, ly, 2, LINE_H, col);
                int tx = rx - 6 - w + iconW;
                if (icons) Icons.draw(ctx, Icons.of(e.module()), tx - iconW, ly + 2, col);
                Gfx.text(ctx, e.main(), tx, ly + 3, col);
                if (!e.suffix().isEmpty()) Gfx.text(ctx, " " + e.suffix(), tx + Gfx.width(e.main()), ly + 3, Theme.MUTED);
                i++;
            }
        }
        if (guiOpen) Gfx.outline(ctx, BOUNDS[0] - 1, BOUNDS[1] - 1, BOUNDS[2] + 2, BOUNDS[3] + 2, Theme.accentAlpha(0.7f));
    }

    private static void drawToasts(DrawContext ctx, int sw) {
        long now = System.currentTimeMillis();
        TOASTS.removeIf(t -> t.until < now);
        int ty = 24;
        for (Toast t : TOASTS) {
            int w = Gfx.width(t.text) + 14;
            int x = (sw - w) / 2;
            Gfx.rrect(ctx, x, ty, w, 16, Theme.BG);
            Gfx.rect(ctx, x, ty + 1, 2, 14, Theme.accent());
            Gfx.text(ctx, t.text, x + 8, ty + 4, Theme.TEXT);
            ty += 19;
        }
    }
}
