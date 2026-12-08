package dev.vibecode.modules;

import dev.vibecode.core.BoolSetting;
import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import dev.vibecode.core.NumberSetting;

/**
 * Hold-to-zoom. The actual FOV change happens in GameRendererMixin so it
 * interpolates per frame instead of stepping at the tick rate.
 */
public final class Zoom extends Module {
    public static final Zoom INSTANCE = new Zoom();

    private final NumberSetting factor = add(new NumberSetting("factor", "Strength", 4.0, 1.5, 12.0, 0.5, "x"));
    private final BoolSetting scroll = add(new BoolSetting("scroll", "Scroll to adjust", true));

    private float current = 1f;
    private float target = 1f;
    private boolean held;

    private Zoom() {
        super("zoom", "Zoom", "Smooth hold-to-zoom", Category.VISUAL, Icons.SEARCH);
        setDefaultKey(67);
        holdMode = true;
        onDisableAction(() -> {
            held = false;
            current = 1f;
            target = 1f;
        });
    }

    public void setHeld(boolean held) {
        this.held = held && isEnabled();
        this.target = this.held ? factor.getFloat() : 1f;
    }

    public void scroll(double amount) {
        if (!held || !scroll.get()) {
            return;
        }
        factor.set(factor.get() + amount * 0.5);
    }

    /** Strength while the key is held, 1 when the view is not zoomed. */
    public float activeFactor() {
        return held ? factor.getFloat() : 1f;
    }

    /** Multiplier applied to the vanilla FOV. */
    public float fovMultiplier(float delta) {
        float speed = scroll.get() ? 0.45f : 0.6f;
        current += (target - current) * Math.min(1f, delta * speed * 4f);
        return Math.max(0.05f, current);
    }
}
