package dev.vibecode.ui.hud;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Where each HUD element sits. Positions are stored as a fraction of the screen
 * so a dragged layout survives changing the GUI scale or window size.
 * An element without an entry keeps its automatic anchored position.
 */
public final class HudLayout {
    private static final Map<String, float[]> POSITIONS = new LinkedHashMap<>();
    private static Runnable changeHook = () -> {
    };

    public static void setChangeHook(Runnable hook) {
        changeHook = hook;
    }

    /** Fractional position of the element's top-left corner, or null when auto. */
    public static float[] get(String id) {
        float[] value = POSITIONS.get(id);
        return value == null ? null : new float[]{value[0], value[1]};
    }

    public static boolean isCustom(String id) {
        return POSITIONS.containsKey(id);
    }

    public static int customCount() {
        return POSITIONS.size();
    }

    public static void put(String id, float fractionX, float fractionY) {
        POSITIONS.put(id, new float[]{clamp01(fractionX), clamp01(fractionY)});
        changeHook.run();
    }

    public static void clear(String id) {
        if (POSITIONS.remove(id) != null) {
            changeHook.run();
        }
    }

    public static void resetAll() {
        if (POSITIONS.isEmpty()) {
            return;
        }
        POSITIONS.clear();
        changeHook.run();
    }

    public static void load(Properties properties) {
        POSITIONS.clear();
        for (String name : properties.stringPropertyNames()) {
            if (!name.startsWith("hud.") || !name.endsWith(".x")) {
                continue;
            }
            String id = name.substring(4, name.length() - 2);
            try {
                float x = Float.parseFloat(properties.getProperty(name).trim());
                float y = Float.parseFloat(properties.getProperty("hud." + id + ".y", "").trim());
                POSITIONS.put(id, new float[]{clamp01(x), clamp01(y)});
            } catch (NumberFormatException ignored) {
            }
        }
    }

    public static void save(Properties properties) {
        for (Map.Entry<String, float[]> entry : POSITIONS.entrySet()) {
            properties.setProperty("hud." + entry.getKey() + ".x", Float.toString(entry.getValue()[0]));
            properties.setProperty("hud." + entry.getKey() + ".y", Float.toString(entry.getValue()[1]));
        }
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private HudLayout() {
    }
}
