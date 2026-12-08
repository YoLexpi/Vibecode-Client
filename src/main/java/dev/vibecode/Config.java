package dev.vibecode;

import dev.vibecode.core.Module;
import dev.vibecode.core.ModuleManager;
import dev.vibecode.core.Setting;
import dev.vibecode.render.DeathTracker;
import dev.vibecode.ui.Appearance;
import dev.vibecode.ui.Profiles;
import dev.vibecode.ui.Theme;
import dev.vibecode.ui.Waypoints;
import dev.vibecode.ui.hud.HudLayout;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

/** Plain properties files so users can edit their config and profiles by hand. */
public final class Config {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("vibecode.properties");
    private static final Path PROFILE_DIR = FabricLoader.getInstance().getConfigDir()
            .resolve("vibecode").resolve("profiles");
    private static boolean pending;

    /** Saved setups on disk; the click GUI only ever sees this interface. */
    public static final Profiles.Store PROFILE_STORE = new Profiles.Store() {
        @Override
        public List<String> names() {
            List<String> names = new ArrayList<>();
            if (!Files.isDirectory(PROFILE_DIR)) {
                return names;
            }
            try (Stream<Path> files = Files.list(PROFILE_DIR)) {
                files.filter(file -> file.getFileName().toString().endsWith(".properties"))
                        .forEach(file -> {
                            String name = file.getFileName().toString();
                            names.add(name.substring(0, name.length() - ".properties".length()));
                        });
            } catch (IOException e) {
                Vibecode.LOGGER.warn("Could not list Vibecode profiles", e);
            }
            return names;
        }

        @Override
        public boolean save(String name) {
            Path path = profilePath(name);
            // profiles only carry the setup, never the saved places of this world
            return path != null && write(path, capture(false));
        }

        @Override
        public boolean load(String name) {
            Path path = profilePath(name);
            Properties properties = path == null ? null : read(path);
            if (properties == null) {
                return false;
            }
            apply(properties, true, false);
            markDirty();
            return true;
        }

        @Override
        public boolean delete(String name) {
            Path path = profilePath(name);
            if (path == null) {
                return false;
            }
            try {
                return Files.deleteIfExists(path);
            } catch (IOException e) {
                Vibecode.LOGGER.warn("Could not delete Vibecode profile {}", name, e);
                return false;
            }
        }
    };

    public static void markDirty() {
        pending = true;
    }

    public static void saveIfPending() {
        if (pending) {
            pending = false;
            save();
        }
    }

    /** Every persisted value, ready to be written or stored as a profile. */
    public static Properties capture() {
        return capture(true);
    }

    private static Properties capture(boolean worldData) {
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
        if (worldData) {
            Waypoints.save(properties);
            DeathTracker.save(properties);
        }
        return properties;
    }

    /**
     * Applies a snapshot. Side effects only run when switching at runtime, so
     * the startup load still waits for the first tick like it always has.
     */
    public static void apply(Properties properties, boolean runSideEffects) {
        apply(properties, runSideEffects, true);
    }

    private static void apply(Properties properties, boolean runSideEffects, boolean worldData) {
        for (Module module : ModuleManager.all()) {
            String favorite = properties.getProperty("module." + module.id() + ".favorite");
            if (favorite != null) {
                module.setFavorite(Boolean.parseBoolean(favorite.trim()));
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
            String enabled = properties.getProperty("module." + module.id() + ".enabled");
            if (enabled != null) {
                applyEnabled(module, Boolean.parseBoolean(enabled.trim()), runSideEffects);
            }
        }
        HudLayout.load(properties);
        Appearance.load(properties);
        try {
            Theme.setPalette(Integer.parseInt(properties.getProperty("ui.accent", "0").trim()));
        } catch (NumberFormatException ignored) {
        }
        Vibecode.gui().restoreCategory(properties.getProperty("ui.category", "VISUAL"));
        if (worldData) {
            Waypoints.load(properties);
            DeathTracker.load(properties);
        }
    }

    /**
     * Settings are already applied by the time this runs, so a freshly enabled
     * module picks up its profile values. Modules that change state on a real
     * toggle get their enable/disable action so nothing is left switched on.
     */
    private static void applyEnabled(Module module, boolean want, boolean runSideEffects) {
        if (!runSideEffects || want == module.isEnabled()) {
            module.setEnabledSilently(want);
            return;
        }
        if (want) {
            module.onEnable();
        } else {
            module.onDisable();
        }
        module.setEnabledSilently(want);
    }

    public static void save() {
        write(PATH, capture());
    }

    public static void load() {
        Properties properties = read(PATH);
        if (properties != null) {
            apply(properties, false, true);
        }
    }

    /** Resolves a profile file, refusing anything that is not a clean name. */
    private static Path profilePath(String name) {
        String clean = Profiles.clean(name);
        if (clean.isEmpty() || !clean.equals(name.trim())) {
            return null;
        }
        return PROFILE_DIR.resolve(clean + ".properties");
    }

    private static boolean write(Path path, Properties properties) {
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                properties.store(out, "Vibecode config");
            }
            return true;
        } catch (IOException e) {
            Vibecode.LOGGER.warn("Could not write Vibecode config {}", path, e);
            return false;
        }
    }

    private static Properties read(Path path) {
        if (path == null || !Files.exists(path)) {
            return null;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            properties.load(in);
            return properties;
        } catch (IOException e) {
            Vibecode.LOGGER.warn("Could not read Vibecode config {}", path, e);
            return null;
        }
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
