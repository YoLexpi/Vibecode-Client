package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;

/** Enables the vanilla auto-jump option. */
public final class AutoJump extends Module {
    private boolean previous;

    public AutoJump() {
        super("autojump", "Auto Jump", "Auto step up", Category.MOVEMENT, Icons.ARROW_UP_RIGHT);
        onEnableAction(() -> {
            previous = MinecraftClient.getInstance().options.getAutoJump().getValue();
            MinecraftClient.getInstance().options.getAutoJump().setValue(true);
        });
        onDisableAction(() -> MinecraftClient.getInstance().options.getAutoJump().setValue(previous));
    }
}
