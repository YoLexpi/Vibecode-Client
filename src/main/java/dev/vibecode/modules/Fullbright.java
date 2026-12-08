package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.ModeSetting;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;

/** Pushes the gamma slider past its normal limit. */
public final class Fullbright extends Module {
    private final ModeSetting mode = add(new ModeSetting("mode", "Brightness",
            new String[]{"Max", "Night Vision"}, 0));

    private double savedGamma = 0.5;
    private boolean changed;

    public Fullbright() {
        super("fullbright", "Fullbright", "See in the dark", Category.VISUAL, Icons.SUN);
        setDefaultKey(0);
        onEnableAction(this::apply);
        onDisableAction(this::restore);
    }

    private void apply() {
        MinecraftClient client = MinecraftClient.getInstance();
        savedGamma = client.options.getGamma().getValue();
        changed = true;
        setGamma(mode.is("Max") ? 10.0 : 1.0);
    }

    private static void setGamma(double value) {
        try {
            MinecraftClient.getInstance().options.getGamma().setValue(value);
        } catch (RuntimeException first) {
            try {
                MinecraftClient.getInstance().options.getGamma().setValue(1.0);
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void restore() {
        if (!changed) {
            return;
        }
        MinecraftClient.getInstance().options.getGamma().setValue(savedGamma);
        changed = false;
    }

    @Override
    public void onTick() {
        if (!changed) {
            return;
        }
        double wanted = mode.is("Max") ? 10.0 : 1.0;
        if (MinecraftClient.getInstance().options.getGamma().getValue() != wanted) {
            setGamma(wanted);
        }
    }
}
