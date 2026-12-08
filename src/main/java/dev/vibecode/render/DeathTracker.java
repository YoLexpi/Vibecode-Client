package dev.vibecode.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;

import java.util.Properties;

/** Captures the death position once per death screen, before auto-respawn closes it. */
public final class DeathTracker {
    private static double x;
    private static double y;
    private static double z;
    private static String dimension = "overworld";
    private static boolean has;
    private static boolean recorded;

    public static void tick(MinecraftClient client) {
        boolean dead = client.player != null && client.world != null
                && client.currentScreen instanceof DeathScreen;
        if (!dead) {
            recorded = false;
            return;
        }
        if (recorded) {
            return;
        }
        recorded = true;
        x = client.player.getX();
        y = client.player.getY();
        z = client.player.getZ();
        dimension = client.world.getRegistryKey().getValue().getPath();
        has = true;
    }

    public static boolean has() {
        return has;
    }

    public static double x() {
        return x;
    }

    public static double y() {
        return y;
    }

    public static double z() {
        return z;
    }

    public static String dimension() {
        return dimension;
    }

    public static void save(Properties properties) {
        properties.setProperty("death.has", Boolean.toString(has));
        if (!has) {
            return;
        }
        properties.setProperty("death.x", Double.toString(x));
        properties.setProperty("death.y", Double.toString(y));
        properties.setProperty("death.z", Double.toString(z));
        properties.setProperty("death.dimension", dimension);
    }

    public static void load(Properties properties) {
        has = Boolean.parseBoolean(properties.getProperty("death.has", "false").trim());
        if (!has) {
            return;
        }
        try {
            x = Double.parseDouble(properties.getProperty("death.x", "0").trim());
            y = Double.parseDouble(properties.getProperty("death.y", "0").trim());
            z = Double.parseDouble(properties.getProperty("death.z", "0").trim());
            dimension = properties.getProperty("death.dimension", "overworld").trim();
        } catch (NumberFormatException ignored) {
            has = false;
        }
    }

    private DeathTracker() {
    }
}
