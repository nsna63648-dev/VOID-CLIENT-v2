package dev.voidclient.sound;

import dev.voidclient.core.ModuleManager;
import dev.voidclient.gui.VoidScreen;
import dev.voidclient.module.client.SoundsModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Menu / toggle sounds built from vanilla sound events (no extra audio files needed).
 * Each {@link Kind} is a short melody of semitone steps, so ON sounds rise and OFF sounds fall - pleasant
 * instead of one flat click. The base instrument is chosen with the "Style" setting of the Sounds module.
 */
public final class UiSounds {
    private UiSounds() {}

    public enum Kind { CLICK, SELECT, ON, OFF, HOVER, OPEN, CLOSE }

    /** name, vanilla sound id, base semitone shift, base volume multiplier */
    private record Style(String name, String id, int shift, float vol) {}

    private static final Style[] STYLE_LIST = {
            new Style("Soft Chime",    "block.note_block.chime",       0,  0.9f),
            new Style("Crystal",       "block.amethyst_block.chime",   0,  0.8f),
            new Style("Bell",          "block.note_block.bell",       -5,  0.8f),
            new Style("Harp",          "block.note_block.harp",        0,  1.0f),
            new Style("Pling",         "block.note_block.pling",      -2,  0.8f),
            new Style("Xylophone",     "block.note_block.xylophone",  -4,  0.8f),
            new Style("8-Bit",         "block.note_block.bit",        -2,  0.7f),
            new Style("Flute",         "block.note_block.flute",       0,  1.0f),
            new Style("Pop",           "entity.item.pickup",           0,  0.7f),
            new Style("Classic Click", "ui.button.click",              0,  0.9f),
    };

    /** Names for the ModeSetting in the Sounds module (same order as STYLE_LIST). */
    public static final String[] STYLES = new String[STYLE_LIST.length];
    static { for (int i = 0; i < STYLE_LIST.length; i++) STYLES[i] = STYLE_LIST[i].name(); }

    private static final Map<String, SoundEvent> EVENTS = new HashMap<>();

    private record Pending(long at, SoundEvent event, float pitch, float volume) {}
    private static final List<Pending> QUEUE = new ArrayList<>();

    private static long lastHoverMs;

    // ------------------------------------------------------------------ public API
    /** Plays a menu sound of the given kind (respects the Sounds module settings). */
    public static void play(Kind kind) {
        SoundsModule cfg = ModuleManager.SOUNDS;
        if (cfg == null || !cfg.isEnabled()) return;
        switch (kind) {
            case CLICK, SELECT -> { if (!cfg.click.isOn()) return; }
            case ON, OFF -> { if (!cfg.toggle.isOn()) return; }
            case HOVER -> { if (!cfg.hover.isOn()) return; }
            case OPEN, CLOSE -> { if (!cfg.openClose.isOn()) return; }
        }
        if (kind == Kind.HOVER) {
            long now = System.currentTimeMillis();
            if (now - lastHoverMs < 70) return;
            lastHoverMs = now;
        }
        schedule(kind, cfg);
    }

    /** Called when a module is toggled (from the GUI or from its keybind). */
    public static void playToggle(boolean on) {
        SoundsModule cfg = ModuleManager.SOUNDS;
        if (cfg == null) return;
        boolean inGui = MinecraftClient.getInstance().currentScreen instanceof VoidScreen;
        if (!inGui && !cfg.keybind.isOn()) return;
        play(on ? Kind.ON : Kind.OFF);
    }

    /** Plays the ON and OFF melodies of the current style (used when the style is changed in the menu). */
    public static void preview() {
        SoundsModule cfg = ModuleManager.SOUNDS;
        if (cfg == null) return;
        schedule(Kind.ON, cfg);
        QUEUE_OFFSET_MS = 380;
        schedule(Kind.OFF, cfg);
        QUEUE_OFFSET_MS = 0;
    }

    /** Runs delayed notes. Called every frame by the GUI and every tick by the mod. */
    public static void update() {
        if (QUEUE.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (int i = 0; i < QUEUE.size(); i++) {
            Pending p = QUEUE.get(i);
            if (p.at() <= now) {
                QUEUE.remove(i--);
                playNow(p.event(), p.pitch(), p.volume());
            }
        }
    }

    // ------------------------------------------------------------------ internals
    private static long QUEUE_OFFSET_MS = 0;

    private static Style current(SoundsModule cfg) {
        String n = cfg.style.get();
        for (Style s : STYLE_LIST) if (s.name().equals(n)) return s;
        return STYLE_LIST[0];
    }

    private static SoundEvent event(String id) {
        return EVENTS.computeIfAbsent(id, k -> SoundEvent.of(Identifier.ofVanilla(k)));
    }

    private static void schedule(Kind kind, SoundsModule cfg) {
        Style st = current(cfg);
        float master = cfg.volume.getFloat() / 100f * 1.2f * st.vol();
        if (master <= 0.001f) return;

        int[] notes;
        float gain;
        int gap = 55;
        switch (kind) {
            case ON -> { notes = new int[]{0, 4, 7}; gain = 0.95f; gap = 50; }
            case OFF -> { notes = new int[]{7, 3, 0}; gain = 0.85f; gap = 50; }
            case OPEN -> { notes = new int[]{0, 7, 12}; gain = 0.85f; gap = 60; }
            case CLOSE -> { notes = new int[]{12, 7, 0}; gain = 0.75f; gap = 60; }
            case HOVER -> { notes = new int[]{14}; gain = 0.28f; }
            case SELECT -> { notes = new int[]{2, 9}; gain = 0.8f; gap = 45; }
            default -> { notes = new int[]{5}; gain = 0.8f; } // CLICK
        }

        SoundEvent ev = event(st.id());
        long t = System.currentTimeMillis() + QUEUE_OFFSET_MS;
        for (int i = 0; i < notes.length; i++) {
            float pitch = (float) Math.pow(2.0, (st.shift() + notes[i]) / 12.0);
            pitch = Math.max(0.5f, Math.min(2.0f, pitch));
            float vol = master * gain * (i == 0 ? 1f : 0.85f);
            long at = t + (long) i * gap;
            if (i == 0 && QUEUE_OFFSET_MS == 0) playNow(ev, pitch, vol);
            else QUEUE.add(new Pending(at, ev, pitch, vol));
        }
    }

    private static void playNow(SoundEvent ev, float pitch, float vol) {
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc == null || mc.getSoundManager() == null) return;
            mc.getSoundManager().play(PositionedSoundInstance.ui(ev, pitch, vol));
        } catch (Throwable ignored) {
            // a sound problem must never crash the game
        }
    }
}
