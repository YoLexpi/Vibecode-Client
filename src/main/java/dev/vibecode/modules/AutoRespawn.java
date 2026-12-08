package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;

/** Clicks respawn for you the moment the death screen shows up. */
public final class AutoRespawn extends Module {
    private int cooldown;

    public AutoRespawn() {
        super("autorespawn", "Auto Respawn", "Respawns instantly", Category.MISC, Icons.HEART);
    }

    @Override
    public void onEnable() {
        cooldown = 0;
        super.onEnable();
    }

    @Override
    public void onTick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !(client.currentScreen instanceof DeathScreen)) {
            return;
        }
        if (cooldown-- > 0) {
            return;
        }
        // small gap so a server never sees two respawn packets in one tick
        cooldown = 10;
        client.player.requestRespawn();
        client.setScreen(null);
    }
}
