package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.ModeSetting;
import dev.vibecode.core.Module;
import dev.vibecode.core.NumberSetting;

/** Replaces the vanilla crosshair with a crisp custom one. */
public final class Crosshair extends Module {
    public static final Crosshair INSTANCE = new Crosshair();

    public final ModeSetting style = add(new ModeSetting("style", "Style",
            new String[]{"Cross", "Dot", "Both"}, 2));
    public final NumberSetting size = add(new NumberSetting("size", "Size", 5.0, 3.0, 12.0, 0.5));
    public final NumberSetting gap = add(new NumberSetting("gap", "Gap", 2.0, 0.0, 6.0, 0.5));
    public final NumberSetting thickness = add(new NumberSetting("thickness", "Thickness", 1.0, 0.5, 3.0, 0.5));

    private Crosshair() {
        super("crosshair", "Custom Crosshair", "Cleaner crosshair", Category.HUD, Icons.TARGET);
    }
}
