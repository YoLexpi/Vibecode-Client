package dev.vibecode.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads Vibecode's bundled PNGs straight out of the mod jar and registers them
 * with linear filtering, which keeps the font atlases and corner sprites smooth.
 */
public final class UiTextures {
    private static final Map<String, Identifier> CACHE = new HashMap<>();

    public static Identifier get(String path) {
        Identifier existing = CACHE.get(path);
        if (existing != null) {
            return existing;
        }
        Identifier id = Identifier.of("vibecode", path);
        try (InputStream in = UiTextures.class.getResourceAsStream("/assets/vibecode/" + path)) {
            if (in == null) {
                return Identifier.of("minecraft", "missingno");
            }
            NativeImage image = NativeImage.read(in);
            SmoothTexture texture = new SmoothTexture(path, image);
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
        } catch (Exception e) {
            return Identifier.of("minecraft", "missingno");
        }
        CACHE.put(path, id);
        return id;
    }

    private static final class SmoothTexture extends NativeImageBackedTexture {
        SmoothTexture(String name, NativeImage image) {
            super(() -> "vibecode:" + name, image);
            this.sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
        }
    }

    private UiTextures() {
    }
}
