package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;

/** Copies your current coordinates to the clipboard on a keypress. */
public final class CoordsCopy extends Module {
    public CoordsCopy() {
        super("coordscopy", "Copy Coords", "Copy your position", Category.MISC, Icons.MAP_PIN);
        setDefaultKey(74);
        holdMode = true;
    }

    public void trigger() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }
        String text = String.format("%.1f %.1f %.1f",
                client.player.getX(), client.player.getY(), client.player.getZ());
        client.keyboard.setClipboard(text);
        client.inGameHud.setOverlayMessage(
                net.minecraft.text.Text.literal("Copied " + text), false);
    }
}
