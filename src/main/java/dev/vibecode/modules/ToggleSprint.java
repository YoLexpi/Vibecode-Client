package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Keeps you sprinting whenever you move forward. */
public final class ToggleSprint extends Module {
    public ToggleSprint() {
        super("sprint", "Toggle Sprint", "Always sprint", Category.MOVEMENT, Icons.BOLT);
    }

    @Override
    public void onTick() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }
        if (player.forwardSpeed > 0 && !player.isSneaking()) {
            player.setSprinting(true);
        }
    }
}
