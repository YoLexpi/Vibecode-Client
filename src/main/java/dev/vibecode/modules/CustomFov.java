package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import dev.vibecode.core.NumberSetting;
import net.minecraft.client.MinecraftClient;

/** Locks the field of view while enabled, restoring the old value afterwards. */
public final class CustomFov extends Module {
    private final NumberSetting fov = add(new NumberSetting("fov", "Field of view", 90, 30, 120, 1, "\u00b0"));
    private int previous = 90;

    public CustomFov() {
        super("fov", "Custom FOV", "Locks your field of view", Category.VISUAL, Icons.EYE);
        onEnableAction(() -> {
            MinecraftClient client = MinecraftClient.getInstance();
            previous = client.options.getFov().getValue();
            client.options.getFov().setValue(fov.getInt());
        });
        onDisableAction(() -> MinecraftClient.getInstance().options.getFov().setValue(previous));
    }

    @Override
    public void onTick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.getFov().getValue() != fov.getInt()) {
            client.options.getFov().setValue(fov.getInt());
        }
    }
}
