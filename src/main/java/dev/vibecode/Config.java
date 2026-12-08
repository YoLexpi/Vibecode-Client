package dev.vibecode;

import dev.vibecode.core.Module;
import dev.vibecode.core.ModuleManager;
import dev.vibecode.core.Setting;
import dev.vibecode.ui.Appearance;
import dev.vibecode.ui.Theme;
import dev.vibecode.ui.hud.HudLayout;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Plain properties file so users can edit their config by hand. */
public final class Config {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("vibecode.properties");
    private static boolean pending;

    public static void markDirty() {
        pending = true;
    }

    public static void saveIfPending() {
        if (pending) {
            pending = false;
            save();
        }
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("version", Vibecode.VERSION);
        for (Module module : ModuleManager.all()) {
            properties.setProperty("module." + module.id() + ".enabled", Boolean.toString(module.isEnabled()));
            properties.setProperty("module." + module.id() + ".key", Integer.toString(module.key()));
            properties.setProperty("module." + module.id() + ".favorite", Boolean.toString(module.isFavorite()));
            for (Setting setting : module.settings()) {
                properties.setProperty("module." + module.id() + ".setting." + setting.id(), setting.serialize());
            }
        }
        properties.setProperty("ui.category", Vibecode.gui().categoryName());
        properties.setProperty("ui.accent", Integer.toString(Theme.paletteIndex()));
        Appearance.save(properties);
        HudLayout.save(properties);
        try {
            Files.createDirectories(PATH.getParent());
            try (OutputStream out = Files.newOutputStream(PATH)) {
                properties.store(out, "Vibecode config");
            }
        } catch (IOException e) {
            Vibecode.LOGGER.warn("Could not save Vibecode config", e);
        }
    }

    public static void load() {
        if (!Files.exists(PATH)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(PATH)) {
            properties.load(in);
        } catch (IOException e) {
            Vibecode.LOGGER.warn("Could not read Vibecode config", e);
            return;
        }
        for (Module module : ModuleManager.all()) {
            String enabled = properties.getProperty("module." + module.id() + ".enabled");
            if (enabled != null) {
                module.setEnabledSilently(Boolean.parseBoolean(enabled));
            }
            String favorite = properties.getProperty("module." + module.id() + ".favorite");
            if (favorite != null) {
                module.setFavorite(Boolean.parseBoolean(favorite));
            }
            String key = properties.getProperty("module." + module.id() + ".key");
            if (key != null) {
                try {
                    module.setKey(Integer.parseInt(key.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
            for (Setting setting : module.settings()) {
                String value = properties.getProperty("module." + module.id() + ".setting." + setting.id());
                if (value != null) {
                    setting.deserialize(value);
                }
            }
        }
        HudLayout.load(properties);
        Appearance.load(properties);
        try {
            Theme.setPalette(Integer.parseInt(properties.getProperty("ui.accent", "0").trim()));
        } catch (NumberFormatException ignored) {
        }
        Vibecode.gui().restoreCategory(properties.getProperty("ui.category", "VISUAL"));
    }

    public static boolean exists() {
        return Files.exists(PATH);
    }

    public static Path path() {
        return PATH;
    }

    private Config() {
    }
}
