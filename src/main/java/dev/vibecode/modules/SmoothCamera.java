package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;

/** Turns on the vanilla smooth camera for cinematic movement. */
public final class SmoothCamera extends Module {
    private boolean previous;

    public SmoothCamera() {
        super("smoothcamera", "Smooth Camera", "Cinematic damping", Category.MISC, Icons.CLOCK);
        onEnableAction(() -> {
            previous = MinecraftClient.getInstance().options.smoothCameraEnabled;
            MinecraftClient.getInstance().options.smoothCameraEnabled = true;
        });
        onDisableAction(() -> MinecraftClient.getInstance().options.smoothCameraEnabled = previous);
    }
}
