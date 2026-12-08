package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Keeps you sneaking. Useful for bridging and edge work. */
public final class ToggleSneak extends Module {
    public ToggleSneak() {
        super("sneak", "Toggle Sneak", "Always sneak", Category.MOVEMENT, Icons.SHIELD);
    }

    @Override
    public void onTick() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null) {
            player.setSneaking(true);
        }
    }
}
