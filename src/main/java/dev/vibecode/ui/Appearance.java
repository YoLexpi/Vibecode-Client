package dev.vibecode.ui;

import java.util.Properties;

/**
 * Client-wide appearance preferences that do not belong to a single module:
 * how solid the HUD chips are, how big the overlay is drawn and whether module
 * toggles slide in a card.
 */
public final class Appearance {
    public static final float MIN_OPACITY = 0.35f;
    public static final float MIN_SCALE = 0.8f;
    public static final float MAX_SCALE = 1.45f;

    private static float hudOpacity = 1f;
    private static float hudScale = 1f;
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

    /**
     * Size multiplier for the whole overlay, snapped to 5% so the percentage
     * shown in the menu always reads cleanly. One means the designed size.
     */
    public static float hudScale() {
        return hudScale;
    }

    public static void setHudScale(float value) {
        float clamped = Math.max(MIN_SCALE, Math.min(MAX_SCALE, value));
        float next = Math.round(clamped * 20f) / 20f;
        if (Float.compare(next, hudScale) == 0) {
            return;
        }
        hudScale = next;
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
        try {
            hudScale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, Math.round(
                    Float.parseFloat(properties.getProperty("ui.hudScale", "1").trim()) * 20f) / 20f));
        } catch (NumberFormatException ignored) {
        }
        toasts = !"false".equalsIgnoreCase(properties.getProperty("ui.toasts", "true").trim());
    }

    public static void save(Properties properties) {
        properties.setProperty("ui.hudOpacity", Float.toString(hudOpacity));
        properties.setProperty("ui.hudScale", Float.toString(hudScale));
        properties.setProperty("ui.toasts", Boolean.toString(toasts));
    }

    private Appearance() {
    }
}
