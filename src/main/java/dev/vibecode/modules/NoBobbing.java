package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;

/** Removes the view bobbing wobble for a steadier aim. */
public final class NoBobbing extends Module {
    public static final NoBobbing INSTANCE = new NoBobbing();

    private boolean previous;

    private NoBobbing() {
        super("nobobbing", "No View Bobbing", "No camera wobble", Category.VISUAL, Icons.EYE);
        onEnableAction(() -> {
            MinecraftClient client = MinecraftClient.getInstance();
            previous = client.options.getBobView().getValue();
            client.options.getBobView().setValue(false);
        });
        onDisableAction(() -> MinecraftClient.getInstance().options.getBobView().setValue(previous));
    }
}
