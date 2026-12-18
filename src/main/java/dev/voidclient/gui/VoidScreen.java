package dev.voidclient.gui;

import dev.voidclient.config.ConfigManager;
import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.core.ModuleManager;
import dev.voidclient.hud.HudManager;
import dev.voidclient.render.Gfx;
import dev.voidclient.render.Icons;
import dev.voidclient.render.Theme;
import dev.voidclient.setting.*;
import dev.voidclient.sound.UiSounds;
import dev.voidclient.util.ColorUtil;
import dev.voidclient.util.Keys;
import dev.voidclient.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The VOID ClickGUI. Immediate-mode: input is polled from GLFW every frame so it does not depend on the
 * Screen input method signatures that changed between Minecraft versions.
 *
 * Left click = toggle module, right click = open its settings (or click the little arrow), right click a
 * window header = collapse it, drag a header to move a window, mouse wheel = scroll, drag the HUD list to
 * move it. The bar at the bottom changes the color theme, language and sound on/off in one click.
 */
public final class VoidScreen extends Screen {
    /** True while the GUI is capturing the keyboard (search box focused or waiting for a keybind). */
    public static volatile boolean capturing = false;

    private static final int WIN_W = 150;
    private static final int HEAD_H = 22;
    private static final int ROW_H = 19;
    private static final int SET_H = 16;
    private static final int SLIDER_H = 25;

    private record AnimKey(Object owner, int kind) {}

    private final MinecraftClient mc = MinecraftClient.getInstance();

    private float anim;
    private boolean closing;
    private long lastNs;
    private float frameDt = 0.016f;

    private final boolean[] prevKeys = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private final boolean[] prevMouse = new boolean[2];

    private String search = "";
    private boolean searchFocused;
    private KeybindSetting listening;

    private final Set<Module> expanded = new HashSet<>();
    private final Set<Category> collapsed = new HashSet<>();
    private final Map<Object, Float> anims = new HashMap<>();

    // scrolling (mouse wheel moves every window together)
    private float scroll, scrollTarget;
    private int contentBottom;

    // drag state
    private Category dragWindow;
    private int dragDX, dragDY;
    private NumberSetting dragNumber;
    private ColorSetting dragColor;
    private int dragBarX, dragBarW;
    private boolean dragHud;
    private int hudDX, hudDY;

    // per-frame state
    private boolean consumed;
    private boolean blocked;       // mouse is over the search box / bottom bar: windows below ignore it
    private String tooltip;
    private Object hoverNow, hoverLast;

    // layout of the top search box and the bottom quick bar (computed every frame)
    private int sx, sy = 6, sw = 190, sh = 17;
    private int dockX, dockY, dockW, dockH = 24;
    private int swX0, langX, soundX;
    private static final int SWATCH = 10, SWATCH_GAP = 3, LANG_W = 38, SOUND_W = 20;

    public VoidScreen() {
        super(Text.literal("VOID"));
    }

    public void requestClose() { beginClose(); }

    private void beginClose() {
        if (closing) return;
        closing = true;
        UiSounds.play(UiSounds.Kind.CLOSE);
    }

    // ------------------------------------------------------------------ lifecycle
    @Override
    protected void init() {
        anim = 0f;
        closing = false;
        lastNs = System.nanoTime();
        long h = mc.getWindow().getHandle();
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            prevKeys[k] = GLFW.glfwGetKey(h, k) == GLFW.GLFW_PRESS;
        }
        prevMouse[0] = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        prevMouse[1] = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        UiSounds.play(UiSounds.Kind.OPEN);
    }

    @Override public boolean shouldPause() { return false; }

    /** ESC closes the GUI, except while it is used to cancel a keybind capture or the search box. */
    @Override public boolean shouldCloseOnEsc() { return listening == null && !searchFocused; }

    @Override public void close() { beginClose(); }

    @Override
    public void removed() {
        capturing = false;
        ConfigManager.save();
        super.removed();
    }

    /** No vanilla blur / dim: we draw our own background. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scrollTarget += (float) (verticalAmount * 28.0);
        return true;
    }

    // ------------------------------------------------------------------ helpers
    private float ease(Object owner, int kind, boolean on, float dt) {
        AnimKey key = new AnimKey(owner, kind);
        float target = on ? 1f : 0f;
        float cur = anims.getOrDefault(key, target);
        cur += (target - cur) * Math.min(1f, dt * 16f);
        if (Math.abs(target - cur) < 0.01f) cur = target;
        anims.put(key, cur);
        return cur;
    }

    private static boolean hit(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean over(int mx, int my, int x, int y, int w, int h) {
        return !blocked && hit(mx, my, x, y, w, h);
    }

    private boolean idle() { return dragWindow == null && dragNumber == null && dragColor == null && !dragHud; }

    private void click() { UiSounds.play(UiSounds.Kind.CLICK); }

    private void markHover(Object key) { hoverNow = key; }

    private static void chevron(DrawContext ctx, int x, int y, boolean open, int color) {
        if (open) {
            Gfx.rect(ctx, x, y, 5, 1, color);
            Gfx.rect(ctx, x + 1, y + 1, 3, 1, color);
            Gfx.rect(ctx, x + 2, y + 2, 1, 1, color);
        } else {
            Gfx.rect(ctx, x, y, 1, 5, color);
            Gfx.rect(ctx, x + 1, y + 1, 1, 3, color);
            Gfx.rect(ctx, x + 2, y + 2, 1, 1, color);
        }
    }

    private static void drawSwitch(DrawContext ctx, int x, int y, int w, int h, float t) {
        Gfx.rrect(ctx, x, y, w, h, ColorUtil.lerp(Theme.OFF_PILL, Theme.accent(), t));
        int knob = h - 4;
        int kx = x + 2 + Math.round((w - knob - 4) * t);
        Gfx.rrect(ctx, kx, y + 2, knob, knob, 0xFFFFFFFF);
    }

    private static String title(String s) { return Lang.thai() ? s : s.toUpperCase(Locale.ROOT); }

    private void toggleExpand(Module m) {
        if (expanded.remove(m)) {
            anims.remove(new AnimKey(m, 2));
        } else {
            expanded.add(m);
            anims.put(new AnimKey(m, 2), 0f); // fade the settings in
        }
        click();
    }

    // ------------------------------------------------------------------ render
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNs) / 1e9f);
        lastNs = now;
        frameDt = dt;
        Theme.refresh();
        UiSounds.update();

        float speed = ModuleManager.INTERFACE.animSpeed.getFloat();
        anim += (closing ? -1f : 1f) * dt * speed / 0.20f;
        anim = Math.max(0f, Math.min(1f, anim));
        if (closing && anim <= 0f) {
            capturing = false;
            mc.setScreen(null);
            return;
        }

        float eased = 1f - (float) Math.pow(1f - anim, 3);
        int slide = (int) ((1f - eased) * -16f);
        Gfx.alpha = eased;

        // ---- input polling
        long handle = mc.getWindow().getHandle();
        boolean left = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean interactive = !closing && anim > 0.85f;
        boolean clickL = interactive && left && !prevMouse[0];
        boolean clickR = interactive && right && !prevMouse[1];
        prevMouse[0] = left;
        prevMouse[1] = right;
        if (!left) {
            if (dragWindow != null || dragNumber != null || dragColor != null || dragHud) ConfigManager.markDirty();
            dragWindow = null;
            dragNumber = null;
            dragColor = null;
            dragHud = false;
        }
        pollKeys(handle);

        consumed = false;
        tooltip = null;
        hoverNow = null;

        layout();
        blocked = hit(mx, my, sx, sy, sw, sh) || hit(mx, my, dockX, dockY, dockW, dockH);

        // ---- scrolling (smooth)
        int maxScroll = Math.max(0, contentBottom + 24 - height);
        scrollTarget = Math.max(-maxScroll, Math.min(0, scrollTarget));
        scroll += (scrollTarget - scroll) * Math.min(1f, dt * 14f);
        int scrollI = Math.round(scroll);
        contentBottom = 0;

        // ---- background
        if (ModuleManager.INTERFACE.dim.isOn()) Gfx.rect(ctx, 0, 0, width, height, Theme.DIM);

        // ---- bars handle input first (they are drawn on top), windows get what is left
        handleTopInput(mx, my, clickL);
        handleDockInput(mx, my, clickL);

        // ---- continuous drags
        if (dragNumber != null && left) {
            double frac = (mx - dragBarX) / (double) dragBarW;
            frac = Math.max(0, Math.min(1, frac));
            dragNumber.set(dragNumber.getMin() + frac * (dragNumber.getMax() - dragNumber.getMin()));
        }
        if (dragColor != null && left) {
            double frac = Math.max(0, Math.min(1, (mx - dragBarX) / (double) dragBarW));
            dragColor.set(ColorUtil.hsvToRgb((float) (frac * 359.0), 0.62f, 1f));
        }

        // ---- windows
        int ci = 0;
        for (Category cat : Category.values()) {
            List<Module> mods = ModuleManager.search(cat, search);
            if (!search.isEmpty() && mods.isEmpty()) { ci++; continue; }
            drawWindow(ctx, cat, ci, mods, mx, my, clickL, clickR, left, slide, scrollI);
            ci++;
        }

        // ---- HUD list dragging
        handleHudDrag(mx, my, clickL, left);

        drawTopBar(ctx, mx, my);
        drawDock(ctx, mx, my);

        if (tooltip != null) drawTooltip(ctx, mx, my);

        // footer hint
        String hint = Lang.thai() ? Lang.t("HINT")
                : "Left click: toggle   Right click: settings   Scroll: move   Drag headers/HUD: move   Esc / Right Shift: close";
        Gfx.text(ctx, hint, (width - Gfx.width(hint)) / 2, height - 12, Theme.MUTED);

        // hover sound (only when the hovered element changes)
        if (interactive && hoverNow != null && !Objects.equals(hoverNow, hoverLast)) UiSounds.play(UiSounds.Kind.HOVER);
        hoverLast = hoverNow;

        capturing = listening != null || searchFocused;
        Gfx.alpha = 1f;
    }

    private void layout() {
        // bottom quick bar: theme swatches | language | sound
        int n = Theme.PRESET_COLORS.length + 1;
        int swW = n * (SWATCH + SWATCH_GAP) - SWATCH_GAP;
        dockW = 10 + swW + 10 + LANG_W + 8 + SOUND_W + 10;
        dockX = (width - dockW) / 2;
        dockY = height - 40;
        swX0 = dockX + 10;
        langX = swX0 + swW + 10;
        soundX = langX + LANG_W + 8;

        // search box: between the logo and the right edge, max 190 wide, centered
        int logoEnd = 10 + Gfx.width("VOID ") + Gfx.width("CLIENT") + 12;
        int avail = Math.max(60, width - logoEnd - 12);
        sw = Math.min(190, avail);
        sx = Math.max(logoEnd, (width - sw) / 2);
    }

    // ------------------------------------------------------------------ top bar (logo + search)
    private void handleTopInput(int mx, int my, boolean clickL) {
        if (!clickL) return;
        boolean over = hit(mx, my, sx, sy, sw, sh);
        boolean overClear = !search.isEmpty() && hit(mx, my, sx + sw - 14, sy, 14, sh);
        if (overClear) { search = ""; consumed = true; click(); }
        else if (over) { searchFocused = true; listening = null; consumed = true; click(); }
        else searchFocused = false;
    }

    private void drawTopBar(DrawContext ctx, int mx, int my) {
        Gfx.text(ctx, "VOID", 10, sy + 4, Theme.accent());
        Gfx.text(ctx, "CLIENT", 10 + Gfx.width("VOID "), sy + 4, Theme.MUTED);

        boolean over = hit(mx, my, sx, sy, sw, sh);
        boolean overClear = !search.isEmpty() && hit(mx, my, sx + sw - 14, sy, 14, sh);
        if (over) markHover("search");

        Gfx.rrect(ctx, sx, sy, sw, sh, Theme.HEADER);
        Gfx.outline(ctx, sx, sy, sw, sh, searchFocused ? Theme.accent() : Theme.BORDER);
        String shown = search.isEmpty() ? (searchFocused ? "" : Lang.t("Search modules...")) : search;
        int tc = search.isEmpty() ? Theme.MUTED : Theme.TEXT;
        Gfx.text(ctx, shown, sx + 6, sy + 5, tc);
        if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cx = sx + 6 + (search.isEmpty() ? 0 : Gfx.width(search));
            Gfx.rect(ctx, cx, sy + 3, 1, sh - 6, Theme.accent());
        }
        if (!search.isEmpty()) Gfx.text(ctx, "x", sx + sw - 10, sy + 5, overClear ? Theme.accent() : Theme.MUTED);
    }

    // ------------------------------------------------------------------ bottom quick bar
    private void handleDockInput(int mx, int my, boolean clickL) {
        if (!clickL || !hit(mx, my, dockX, dockY, dockW, dockH)) return;
        consumed = true;
        InterfaceModuleRef ui = new InterfaceModuleRef();

        int n = Theme.PRESET_COLORS.length + 1;
        for (int i = 0; i < n; i++) {
            int x = swX0 + i * (SWATCH + SWATCH_GAP);
            if (hit(mx, my, x - 1, dockY + 5, SWATCH + 2, dockH - 10)) {
                ui.theme(i < Theme.PRESET_NAMES.length ? Theme.PRESET_NAMES[i] : "Rainbow");
                UiSounds.play(UiSounds.Kind.SELECT);
                return;
            }
        }
        if (hit(mx, my, langX, dockY + 4, LANG_W, dockH - 8)) {
            ui.toggleLanguage();
            click();
            return;
        }
        if (hit(mx, my, soundX, dockY + 4, SOUND_W, dockH - 8)) {
            ModuleManager.SOUNDS.toggle(); // plays its own ON melody when it turns on
        }
    }

    /** Small helper so the dock code reads clearly. */
    private static final class InterfaceModuleRef {
        void theme(String name) { ModuleManager.INTERFACE.theme.set(name); }
        void toggleLanguage() {
            var lang = ModuleManager.INTERFACE.language;
            lang.set(lang.is("ไทย") ? "English" : "ไทย");
        }
    }

    private void drawDock(DrawContext ctx, int mx, int my) {
        boolean glow = ModuleManager.INTERFACE.glow.isOn();
        Gfx.rrect(ctx, dockX, dockY, dockW, dockH, Theme.BG);
        if (glow) Gfx.glow(ctx, dockX, dockY, dockW, dockH, Theme.accent(), 0.7f);
        Gfx.outline(ctx, dockX, dockY, dockW, dockH, Theme.BORDER);

        String theme = ModuleManager.INTERFACE.theme.get();
        int n = Theme.PRESET_COLORS.length + 1;
        for (int i = 0; i < n; i++) {
            int x = swX0 + i * (SWATCH + SWATCH_GAP);
            int y = dockY + (dockH - SWATCH) / 2;
            boolean rainbow = i >= Theme.PRESET_NAMES.length;
            String name = rainbow ? "Rainbow" : Theme.PRESET_NAMES[i];
            boolean hovered = hit(mx, my, x - 1, dockY + 5, SWATCH + 2, dockH - 10);
            boolean selected = theme.equals(name);
            if (rainbow) {
                for (int k = 0; k < SWATCH; k++) {
                    Gfx.rect(ctx, x + k, y, 1, SWATCH, 0xFF000000 | ColorUtil.hsvToRgb(k * 36f, 0.65f, 1f));
                }
            } else {
                Gfx.rect(ctx, x, y, SWATCH, SWATCH, 0xFF000000 | Theme.PRESET_COLORS[i]);
            }
            if (selected) Gfx.outline(ctx, x - 2, y - 2, SWATCH + 4, SWATCH + 4, 0xFFFFFFFF);
            else if (hovered) Gfx.outline(ctx, x - 1, y - 1, SWATCH + 2, SWATCH + 2, ColorUtil.withAlpha(0xFFFFFFFF, 0.6f));
            if (hovered) { markHover("sw" + i); tooltip = Lang.t("Theme: ") + Lang.t(name); }
        }

        boolean overLang = hit(mx, my, langX, dockY + 4, LANG_W, dockH - 8);
        Gfx.rrect(ctx, langX, dockY + 4, LANG_W, dockH - 8, overLang ? Theme.ROW_HOVER : Theme.HEADER);
        Gfx.outline(ctx, langX, dockY + 4, LANG_W, dockH - 8, overLang ? Theme.accent() : Theme.BORDER);
        Gfx.textCentered(ctx, Lang.thai() ? "ไทย" : "EN", langX + LANG_W / 2, dockY + 7, Theme.accent());
        if (overLang) { markHover("lang"); tooltip = "Language / ภาษา"; }

        boolean soundOn = ModuleManager.SOUNDS.isEnabled();
        boolean overSnd = hit(mx, my, soundX, dockY + 4, SOUND_W, dockH - 8);
        Gfx.rrect(ctx, soundX, dockY + 4, SOUND_W, dockH - 8, overSnd ? Theme.ROW_HOVER : Theme.HEADER);
        Gfx.outline(ctx, soundX, dockY + 4, SOUND_W, dockH - 8, overSnd ? Theme.accent() : Theme.BORDER);
        Icons.draw(ctx, soundOn ? "sound" : "mute", soundX + (SOUND_W - Icons.SIZE) / 2, dockY + (dockH - Icons.SIZE) / 2,
                soundOn ? Theme.accent() : Theme.MUTED);
        if (overSnd) { markHover("snd"); tooltip = Lang.t(soundOn ? "Sounds on" : "Sounds off"); }
    }

    // ------------------------------------------------------------------ windows
    private void drawWindow(DrawContext ctx, Category cat, int index, List<Module> mods,
                            int mx, int my, boolean clickL, boolean clickR, boolean left, int slide, int scrollI) {
        int[] pos = ConfigManager.WINDOWS.computeIfAbsent(cat.name(),
                k -> new int[]{24 + index * (WIN_W + 14), 40});

        boolean isCollapsed = collapsed.contains(cat) && search.isEmpty();

        // header drag / collapse
        int headY = pos[1] + slide + scrollI;
        if (!consumed && !blocked && hit(mx, my, pos[0], headY, WIN_W, HEAD_H)) {
            markHover(cat);
            if (clickL) {
                dragWindow = cat;
                dragDX = mx - pos[0];
                dragDY = my - (pos[1] + scrollI);
                consumed = true;
            } else if (clickR) {
                if (!collapsed.remove(cat)) collapsed.add(cat);
                consumed = true;
                click();
            }
        }
        if (dragWindow == cat && left) {
            pos[0] = Math.max(0, Math.min(width - WIN_W, mx - dragDX));
            pos[1] = Math.max(0 - scrollI, Math.min(height - HEAD_H - scrollI, my - dragDY - scrollI));
        }

        int x = pos[0];
        int y = pos[1] + slide + scrollI;

        int total = HEAD_H;
        if (!isCollapsed) {
            for (Module m : mods) {
                total += ROW_H;
                if (expanded.contains(m)) total += settingsHeight(m);
            }
        }
        contentBottom = Math.max(contentBottom, y + total - scrollI - slide);

        boolean icons = ModuleManager.INTERFACE.icons.isOn();

        // body + border / glow
        Gfx.rrect(ctx, x, y, WIN_W, total, Theme.BG);
        if (ModuleManager.INTERFACE.glow.isOn()) Gfx.glow(ctx, x, y, WIN_W, total, Theme.accent(), 1f);
        else Gfx.outline(ctx, x - 1, y - 1, WIN_W + 2, total + 2, Theme.accentAlpha(0.45f));

        // header: soft gradient + two-tone accent line
        Gfx.gradV(ctx, x, y, WIN_W, HEAD_H, ColorUtil.lerp(Theme.HEADER, Theme.accent(), 0.20f), Theme.HEADER);
        int segW = WIN_W / 5;
        for (int i = 0; i < 5; i++) {
            int segX = x + i * segW;
            int w = (i == 4) ? WIN_W - 4 * segW : segW;
            Gfx.rect(ctx, segX, y + HEAD_H - 1, w, 1, ColorUtil.lerp(Theme.accent(), Theme.accent2(), i / 4f));
        }
        int tx = x + 8;
        if (icons) {
            Icons.draw(ctx, Icons.ofCategory(cat.name()), x + 8, y + (HEAD_H - Icons.SIZE) / 2, Theme.accent());
            tx = x + 8 + Icons.SIZE + 5;
        }
        Gfx.text(ctx, title(Lang.t(cat.getDisplayName())), tx, y + 7, Theme.TEXT);
        int on = 0;
        for (Module m : ModuleManager.inCategory(cat)) if (m.isEnabled() && m.isToggleable()) on++;
        chevron(ctx, x + WIN_W - 12, y + 9, !isCollapsed, Theme.MUTED);
        Gfx.textRight(ctx, on + " " + Lang.t("on"), x + WIN_W - 20, y + 7, on > 0 ? Theme.accent() : Theme.MUTED);

        if (isCollapsed) return;

        int cy = y + HEAD_H;
        for (Module m : mods) {
            boolean hovered = over(mx, my, x, cy, WIN_W, ROW_H) && idle();
            boolean enabled = m.isEnabled() && m.isToggleable();
            int chevX = x + WIN_W - (m.isToggleable() ? 42 : 56);

            if (hovered) {
                markHover(m);
                tooltip = Lang.t(m.getDescription()) + (m.isSingleplayerOnly() ? "  [" + Lang.t("Singleplayer only") + "]" : "");
                if (!consumed) {
                    if (clickL) {
                        consumed = true;
                        if (hit(mx, my, chevX - 2, cy, 18, ROW_H)) toggleExpand(m);
                        else if (m.isToggleable()) m.toggle();
                        else { click(); m.onKeyPressed(); }
                    } else if (clickR) {
                        consumed = true;
                        toggleExpand(m);
                    }
                }
            }

            float h = ease(m, 0, hovered, frameDt);
            float onT = ease(m, 1, enabled, frameDt);

            if (onT > 0.01f) Gfx.rect(ctx, x + 1, cy, WIN_W - 2, ROW_H, Theme.accentAlpha(0.15f * onT));
            if (h > 0.01f) Gfx.rect(ctx, x + 1, cy, WIN_W - 2, ROW_H, ColorUtil.withAlpha(Theme.ROW_HOVER, h));
            if (onT > 0.01f) Gfx.rect(ctx, x + 1, cy + 2, 2, ROW_H - 4, ColorUtil.withAlpha(Theme.accent(), onT));

            int nameX = x + 9;
            int stateColor = ColorUtil.lerp(0xFFA8A8B4, Theme.TEXT, onT);
            if (icons) {
                Icons.draw(ctx, Icons.of(m), x + 8, cy + (ROW_H - Icons.SIZE) / 2, ColorUtil.lerp(Theme.MUTED, Theme.accent(), onT));
                nameX = x + 8 + Icons.SIZE + 5;
            }
            Gfx.text(ctx, Lang.t(m.getName()), nameX, cy + 5, stateColor);

            // little arrow = "has settings" (click it or right click the row)
            chevron(ctx, chevX + 4, cy + 7, expanded.contains(m), expanded.contains(m) ? Theme.accent() : Theme.MUTED);

            if (m.isToggleable()) {
                drawSwitch(ctx, x + WIN_W - 30, cy + 5, 22, 10, onT);
            } else {
                Gfx.textRight(ctx, Lang.t("CLOSE"), x + WIN_W - 8, cy + 5, hovered ? Theme.accent() : Theme.MUTED);
            }
            cy += ROW_H;

            if (expanded.contains(m)) cy = drawSettings(ctx, m, x, cy, mx, my, clickL, clickR);
        }
    }

    private int settingsHeight(Module m) {
        int h = 4 + SET_H + SET_H; // padding + keybind row + reset row
        for (Setting<?> s : m.getSettings()) {
            h += (s instanceof NumberSetting || s instanceof ColorSetting) ? SLIDER_H : SET_H;
        }
        return h;
    }

    private int drawSettings(DrawContext ctx, Module m, int x, int cy, int mx, int my, boolean clickL, boolean clickR) {
        int top = cy;
        int h = settingsHeight(m);

        // fade-in
        float fade = ease(m, 2, true, frameDt);
        float prevAlpha = Gfx.alpha;
        Gfx.alpha = prevAlpha * fade;

        Gfx.rect(ctx, x + 1, top, WIN_W - 2, h, Theme.SETTINGS);
        Gfx.rect(ctx, x + 1, top, 1, h, Theme.accentAlpha(0.6f));
        cy += 2;
        int lx = x + 10;
        int rx = x + WIN_W - 8;
        boolean can = idle();

        for (Setting<?> s : m.getSettings()) {
            if (s instanceof BooleanSetting b) {
                boolean hov = over(mx, my, x, cy, WIN_W, SET_H) && can;
                if (hov) markHover(b);
                if (hov && clickL && !consumed) {
                    consumed = true;
                    b.toggle();
                    UiSounds.play(b.isOn() ? UiSounds.Kind.ON : UiSounds.Kind.OFF);
                }
                float t = ease(b, 0, b.isOn(), frameDt);
                if (hov) Gfx.rect(ctx, x + 2, cy, WIN_W - 3, SET_H, ColorUtil.withAlpha(Theme.ROW_HOVER, 0.6f));
                Gfx.text(ctx, Lang.t(b.getName()), lx, cy + 4, Theme.TEXT);
                drawSwitch(ctx, rx - 18, cy + 4, 18, 8, t);
                cy += SET_H;
            } else if (s instanceof NumberSetting n) {
                int barX = lx, barW = WIN_W - 20, barY = cy + 16;
                boolean hov = over(mx, my, x, cy, WIN_W, SLIDER_H) && can;
                if (hov) markHover(n);
                if (hov && !consumed) {
                    if (clickL) {
                        consumed = true;
                        dragNumber = n;
                        dragBarX = barX;
                        dragBarW = barW;
                        click();
                    } else if (clickR) {
                        consumed = true;
                        n.reset();
                        click();
                    }
                }
                Gfx.text(ctx, Lang.t(n.getName()), lx, cy + 3, Theme.TEXT);
                String val = n.getStep() >= 1 ? String.valueOf(n.getInt())
                        : String.format(Locale.ROOT, n.getStep() >= 0.1 ? "%.1f" : "%.2f", n.getDouble());
                Gfx.textRight(ctx, val, rx, cy + 3, Theme.accent());
                double frac = (n.getDouble() - n.getMin()) / (n.getMax() - n.getMin());
                int fw = Math.max(0, Math.min(barW, (int) (barW * frac)));
                Gfx.rrect(ctx, barX, barY, barW, 5, Theme.OFF_PILL);
                if (fw > 0) Gfx.rrect(ctx, barX, barY, fw, 5, Theme.accent());
                Gfx.rrect(ctx, Math.max(barX, Math.min(barX + barW - 6, barX + fw - 3)), barY - 2, 6, 9, 0xFFFFFFFF);
                cy += SLIDER_H;
            } else if (s instanceof ModeSetting ms) {
                boolean hov = over(mx, my, x, cy, WIN_W, SET_H) && can;
                if (hov) markHover(ms);
                if (hov && !consumed && (clickL || clickR)) {
                    consumed = true;
                    ms.cycle(clickL ? 1 : -1);
                    if (ms == ModuleManager.SOUNDS.style) UiSounds.preview();
                    else UiSounds.play(UiSounds.Kind.SELECT);
                }
                if (hov) Gfx.rect(ctx, x + 2, cy, WIN_W - 3, SET_H, ColorUtil.withAlpha(Theme.ROW_HOVER, 0.6f));
                Gfx.text(ctx, Lang.t(ms.getName()), lx, cy + 4, Theme.TEXT);
                String shown = "< " + Lang.t(ms.get()) + " >";
                Gfx.textRight(ctx, shown, rx, cy + 4, Theme.accent());
                cy += SET_H;
            } else if (s instanceof ColorSetting cs) {
                int barX = lx, barW = WIN_W - 20, barY = cy + 16;
                boolean hov = over(mx, my, x, cy, WIN_W, SLIDER_H) && can;
                if (hov) markHover(cs);
                if (hov && clickL && !consumed) {
                    consumed = true;
                    dragColor = cs;
                    dragBarX = barX;
                    dragBarW = barW;
                    cs.set(ColorUtil.hsvToRgb((float) (Math.max(0, Math.min(1, (mx - barX) / (double) barW)) * 359.0), 0.62f, 1f));
                    click();
                }
                // moving the custom hue slider switches the theme to Custom so the change is visible
                if ((dragColor == cs) && cs == ModuleManager.INTERFACE.accent && !ModuleManager.INTERFACE.theme.is("Custom")) {
                    ModuleManager.INTERFACE.theme.set("Custom");
                }
                Gfx.text(ctx, Lang.t(cs.getName()), lx, cy + 3, Theme.TEXT);
                int shownRgb = cs == ModuleManager.INTERFACE.accent ? (Theme.accent() & 0xFFFFFF) : cs.get();
                Gfx.rrect(ctx, rx - 14, cy + 2, 14, 9, 0xFF000000 | shownRgb);
                for (int i = 0; i < barW; i += 2) {
                    int c = 0xFF000000 | ColorUtil.hsvToRgb(i / (float) barW * 359f, 0.62f, 1f);
                    Gfx.rect(ctx, barX + i, barY, Math.min(2, barW - i), 6, c);
                }
                int mxp = barX + (int) (ColorUtil.hue(cs.get()) / 359f * barW);
                Gfx.rect(ctx, mxp - 1, barY - 2, 2, 10, 0xFFFFFFFF);
                cy += SLIDER_H;
            }
        }

        // keybind row
        boolean hov = over(mx, my, x, cy, WIN_W, SET_H) && can;
        if (hov) markHover(m.keybind);
        if (hov && !consumed) {
            if (clickL) { consumed = true; listening = (listening == m.keybind) ? null : m.keybind; searchFocused = false; click(); }
            else if (clickR) { consumed = true; m.keybind.set(-1); listening = null; click(); }
        }
        if (hov) Gfx.rect(ctx, x + 2, cy, WIN_W - 3, SET_H, ColorUtil.withAlpha(Theme.ROW_HOVER, 0.6f));
        Gfx.text(ctx, Lang.t("Keybind"), lx, cy + 4, Theme.TEXT);
        if (listening == m.keybind) Gfx.textRight(ctx, Lang.t("press a key..."), rx, cy + 4, Theme.accent());
        else Gfx.textRight(ctx, "[" + (m.keybind.isBound() ? Keys.name(m.keybind.get()) : Lang.t("None")) + "]", rx, cy + 4,
                m.keybind.isBound() ? Theme.accent() : Theme.MUTED);
        cy += SET_H;

        // reset row
        boolean hovReset = over(mx, my, x, cy, WIN_W, SET_H) && can;
        if (hovReset) markHover("reset" + m.getName());
        if (hovReset && clickL && !consumed) {
            consumed = true;
            for (Setting<?> s : m.getSettings()) s.reset();
            UiSounds.play(UiSounds.Kind.SELECT);
        }
        Gfx.textCentered(ctx, Lang.t("Reset to default"), x + WIN_W / 2, cy + 4, hovReset ? Theme.accent() : Theme.MUTED);
        cy += SET_H;

        Gfx.alpha = prevAlpha;
        return cy + 2;
    }

    // ------------------------------------------------------------------ HUD drag
    private void handleHudDrag(int mx, int my, boolean clickL, boolean left) {
        int[] b = HudManager.BOUNDS;
        if (clickL && !consumed && !blocked && hit(mx, my, b[0], b[1], b[2], Math.max(b[3], 11))) {
            consumed = true;
            dragHud = true;
            hudDX = (b[0] + b[2] - 4) - mx; // distance from mouse to the list's right edge
            hudDY = my - b[1];
            click();
        }
        if (dragHud && left) {
            HudManager.rightX = Math.max(b[2], Math.min(width, mx + hudDX));
            HudManager.y = Math.max(0, Math.min(height - 12, my - hudDY));
        }
    }

    // ------------------------------------------------------------------ tooltip
    private void drawTooltip(DrawContext ctx, int mx, int my) {
        int w = Gfx.width(tooltip) + 14;
        int x = Math.max(2, Math.min(mx + 10, width - w - 2));
        int y = Math.min(my + 12, height - 20);
        Gfx.rrect(ctx, x, y, w, 17, Theme.BG);
        Gfx.outline(ctx, x, y, w, 17, Theme.accentAlpha(0.6f));
        Gfx.text(ctx, tooltip, x + 7, y + 4, Theme.TEXT);
    }

    // ------------------------------------------------------------------ keyboard
    private void pollKeys(long handle) {
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            boolean down = GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
            if (down && !prevKeys[k]) onKeyEdge(k);
            prevKeys[k] = down;
        }
    }

    private void onKeyEdge(int key) {
        if (closing) return;
        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) listening = null;
            else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) { listening.set(-1); listening = null; }
            else { listening.set(key); listening = null; }
            UiSounds.play(UiSounds.Kind.SELECT);
            return;
        }
        if (searchFocused) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) searchFocused = false;
            else if (key == GLFW.GLFW_KEY_BACKSPACE) { if (!search.isEmpty()) search = search.substring(0, search.length() - 1); }
            else {
                char c = Keys.typedChar(key);
                if (c != 0 && search.length() < 24) search += c;
            }
        }
    }
}
