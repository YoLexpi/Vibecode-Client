package dev.vibecode.ui;

import java.util.Properties;

/**
 * Client-wide appearance preferences that do not belong to a single module:
 * how solid the HUD chips are and whether module toggles slide in a card.
 */
public final class Appearance {
    public static final float MIN_OPACITY = 0.35f;

    private static float hudOpacity = 1f;
    private static boolean toasts = true;
    private static Runnable changeHook = () -> {
    };

    public static void setChangeHook(Runnable hook) {
        changeHook = hook;
    }

    /** Applies the configured HUD opacity to an ARGB colour. */
    public static int tint(int argb) {
        return Theme.scaleAlpha(argb, hudOpacity);
    }

    public static float hudOpacity() {
        return hudOpacity;
    }

    public static void setHudOpacity(float value) {
        float next = Math.max(MIN_OPACITY, Math.min(1f, value));
        if (Float.compare(next, hudOpacity) == 0) {
            return;
        }
        hudOpacity = next;
        changeHook.run();
    }

    public static boolean toasts() {
        return toasts;
    }

    public static void setToasts(boolean value) {
        if (toasts == value) {
            return;
        }
        toasts = value;
        changeHook.run();
    }

    public static void load(Properties properties) {
        try {
            hudOpacity = Math.max(MIN_OPACITY, Math.min(1f,
                    Float.parseFloat(properties.getProperty("ui.hudOpacity", "1").trim())));
        } catch (NumberFormatException ignored) {
        }
        toasts = !"false".equalsIgnoreCase(properties.getProperty("ui.toasts", "true").trim());
    }

    public static void save(Properties properties) {
        properties.setProperty("ui.hudOpacity", Float.toString(hudOpacity));
        properties.setProperty("ui.toasts", Boolean.toString(toasts));
    }

    private Appearance() {
    }
}
