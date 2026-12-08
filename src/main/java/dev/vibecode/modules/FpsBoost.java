package dev.vibecode.modules;

import dev.vibecode.core.BoolSetting;
import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.particle.ParticlesMode;

/** Trims clouds, particles, entity shadows and biome blending in one toggle. */
public final class FpsBoost extends Module {
    private final BoolSetting clouds = add(new BoolSetting("clouds", "Clouds off", true));
    private final BoolSetting particles = add(new BoolSetting("particles", "Fewer particles", true));
    private final BoolSetting shadows = add(new BoolSetting("shadows", "Entity shadows off", true));
    private final BoolSetting blend = add(new BoolSetting("blend", "Biome blend off", true));

    private CloudRenderMode oldClouds = CloudRenderMode.FANCY;
    private ParticlesMode oldParticles = ParticlesMode.ALL;
    private boolean oldShadows = true;
    private int oldBlend = 2;
    private boolean saved;

    public FpsBoost() {
        super("fpsboost", "FPS Boost", "Trim heavy visuals", Category.VISUAL, Icons.BOLT);
        onEnableAction(this::apply);
        onDisableAction(this::restore);
    }

    private void apply() {
        GameOptions options = MinecraftClient.getInstance().options;
        oldClouds = options.getCloudRenderMode().getValue();
        oldParticles = options.getParticles().getValue();
        oldShadows = options.getEntityShadows().getValue();
        oldBlend = options.getBiomeBlendRadius().getValue();
        saved = true;
        if (clouds.get()) {
            options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
        }
        if (particles.get()) {
            options.getParticles().setValue(ParticlesMode.MINIMAL);
        }
        if (shadows.get()) {
            options.getEntityShadows().setValue(false);
        }
        if (blend.get()) {
            options.getBiomeBlendRadius().setValue(0);
        }
    }

    private void restore() {
        if (!saved) {
            return;
        }
        GameOptions options = MinecraftClient.getInstance().options;
        options.getCloudRenderMode().setValue(oldClouds);
        options.getParticles().setValue(oldParticles);
        options.getEntityShadows().setValue(oldShadows);
        options.getBiomeBlendRadius().setValue(oldBlend);
        saved = false;
    }
}
