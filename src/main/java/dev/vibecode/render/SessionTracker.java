package dev.vibecode.render;

import net.minecraft.client.MinecraftClient;

/** Playtime and walked distance since the client started. */
public final class SessionTracker {
    private static final long START = System.currentTimeMillis();
    private static double lastX = Double.NaN;
    private static double lastZ;
    private static double meters;

    public static void tick(MinecraftClient client) {
        if (client.player == null) {
            lastX = Double.NaN;
            return;
        }
        double x = client.player.getX();
        double z = client.player.getZ();
        if (!Double.isNaN(lastX)) {
            double dx = x - lastX;
            double dz = z - lastZ;
            double step = Math.sqrt(dx * dx + dz * dz);
            // a huge step is a teleport, not walking
            if (step > 0.0 && step < 8.0) {
                meters += step;
            }
        }
        lastX = x;
        lastZ = z;
    }

    public static int seconds() {
        return (int) Math.max(0, (System.currentTimeMillis() - START) / 1000L);
    }

    public static double meters() {
        return meters;
    }

    private SessionTracker() {
    }
}
