package dev.vibecode.ui.hud;

import java.util.List;

/** Game values the HUD needs, supplied by the Minecraft layer. */
public interface HudData {
    int fps();

    int ping();

    double x();

    double y();

    double z();

    int cpsLeft();

    int cpsRight();

    /** Horizontal movement in blocks per second. */
    double speed();

    /** World time of day in ticks (0..24000, dawn at 0). */
    long worldTime();

    /** Horizontal look direction in degrees (0 = south, 90 = west). */
    float yaw();

    boolean keyDown(int glfwKey);

    /** GLFW mouse button (0 left, 1 right) held right now. */
    default boolean mouseDown(int button) {
        return false;
    }

    /** Zoom strength while the zoom key is held, 1 when not zooming. */
    default float zoomFactor() {
        return 1f;
    }

    /** Four armour slots (helmet first) followed by the held item; nulls allowed. */
    List<Object> gear();

    /** Remaining durability of an item stack as 0..1, or -1 when it has none. */
    float durability(Object stack);

    boolean hasPlayer();

    /** Active status effects; the HUD decides the row order. */
    List<Effect> effects();

    /** The entity the player is aiming at, or null when nothing is targeted. */
    default Target target() {
        return null;
    }

    /** Where the player is connected and how many players are online. */
    default Server server() {
        return new Server("", 0);
    }

    /**
     * One aimed-at entity. Health and absorption are in health points (hearts
     * times two), so the HUD can show both the bar and the exact number.
     */
    record Target(String name, float health, float maxHealth, float absorption, float distance, boolean player) {
    }

    record Server(String address, int players) {
    }

    /**
     * One active status effect. The amplifier is 0-based (so 1 renders as II)
     * and seconds is negative when the effect never runs out.
     */
    record Effect(String name, int amplifier, int seconds, Kind kind) {
        public enum Kind {
            BENEFICIAL, NEUTRAL, HARMFUL
        }
    }
}
