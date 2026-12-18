package dev.voidclient.module.client;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.setting.BooleanSetting;
import dev.voidclient.setting.ModeSetting;
import dev.voidclient.setting.NumberSetting;
import dev.voidclient.sound.UiSounds;

/** Click / toggle / menu sounds. Several styles to choose from; changing the style plays a preview. */
public final class SoundsModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Style", "Soft Chime", UiSounds.STYLES));
    public final NumberSetting volume = add(new NumberSetting("Volume", 70, 0, 100, 5));
    public final BooleanSetting click = add(new BooleanSetting("Click Sound", true));
    public final BooleanSetting toggle = add(new BooleanSetting("Toggle Sound", true));
    public final BooleanSetting openClose = add(new BooleanSetting("Open/Close Sound", true));
    public final BooleanSetting hover = add(new BooleanSetting("Hover Sound", false));
    public final BooleanSetting keybind = add(new BooleanSetting("Play On Keybind", true));

    public SoundsModule() {
        super("Sounds", "Click, toggle and menu sounds. Pick a style and volume.", Category.CLIENT, false, -1);
    }
}
