package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;

/** Hides the whole overlay, handy for screenshots and recordings. */
public final class CleanHud extends Module {
    private boolean previous;

    public CleanHud() {
        super("cleanhud", "Clean HUD", "Hides the overlay", Category.MISC, Icons.EYE);
        onEnableAction(() -> {
            MinecraftClient client = MinecraftClient.getInstance();
            previous = client.options.hudHidden;
            client.options.hudHidden = true;
        });
        onDisableAction(() -> MinecraftClient.getInstance().options.hudHidden = previous);
    }
}
