package dev.vibecode;

import dev.vibecode.core.BoolSetting;
import dev.vibecode.core.Category;
import dev.vibecode.core.HudModule;
import dev.vibecode.core.Icons;
import dev.vibecode.core.ModeSetting;
import dev.vibecode.core.Module;
import dev.vibecode.core.ModuleManager;
import dev.vibecode.gui.VibecodeScreen;
import dev.vibecode.modules.AutoJump;
import dev.vibecode.modules.AutoRespawn;
import dev.vibecode.modules.AutoTool;
import dev.vibecode.modules.CleanHud;
import dev.vibecode.modules.CoordsCopy;
import dev.vibecode.modules.Crosshair;
import dev.vibecode.modules.CustomFov;
import dev.vibecode.modules.FpsBoost;
import dev.vibecode.modules.Fullbright;
import dev.vibecode.modules.NoBobbing;
import dev.vibecode.modules.NoHurtCam;
import dev.vibecode.modules.SmoothCamera;
import dev.vibecode.modules.ToggleSneak;
import dev.vibecode.modules.ToggleSprint;
import dev.vibecode.modules.Zoom;
import dev.vibecode.render.DeathTracker;
import dev.vibecode.render.GameHudData;
import dev.vibecode.render.SessionTracker;
import dev.vibecode.render.McCanvas;
import dev.vibecode.ui.Appearance;
import dev.vibecode.ui.ClickGui;
import dev.vibecode.ui.Profiles;
import dev.vibecode.ui.UiFont;
import dev.vibecode.ui.Waypoints;
import dev.vibecode.ui.hud.Hud;
import dev.vibecode.ui.hud.HudLayout;
import dev.vibecode.ui.hud.Toasts;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public final class Vibecode implements ClientModInitializer {
    public static final String NAME = "Vibecode";
    public static final String VERSION = "2.0.0";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    private static final ClickGui GUI = new ClickGui();
    private static final Hud HUD = new Hud();
    private static final GameHudData HUD_DATA = new GameHudData();
    private static final Map<String, KeyBinding> MODULE_KEYS = new HashMap<>();
    private static final Map<String, Integer> BOUND_CODES = new HashMap<>();

    private static KeyBinding menuKey;
    private static KeyBinding.Category keyCategory;
    private static boolean pendingStateApply;

    public static ClickGui gui() {
        return GUI;
    }

    @Override
    public void onInitializeClient() {
        loadFont();
        keyCategory = KeyBinding.Category.create(Identifier.of("vibecode", "main"));
        registerModules();
        ModuleManager.setSaveHook(Config::markDirty);
        ModuleManager.setToggleHook(Toasts::push);
        HudLayout.setChangeHook(Config::markDirty);
        Appearance.setChangeHook(Config::markDirty);
        Waypoints.setChangeHook(Config::markDirty);
        Waypoints.setClipboard(text -> MinecraftClient.getInstance().keyboard.setClipboard(text));
        Profiles.setStore(Config.PROFILE_STORE);
        boolean firstRun = !Config.exists();
        Config.load();
        if (firstRun) {
            Zoom.INSTANCE.setEnabledSilently(true);
            Crosshair.INSTANCE.setEnabledSilently(true);
        }
        for (Module module : ModuleManager.all()) {
            registerKeybind(module);
        }
        pendingStateApply = true;

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.vibecode.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, keyCategory));

        ClientTickEvents.END_CLIENT_TICK.register(Vibecode::tick);
        HudElementRegistry.addLast(Identifier.of("vibecode", "hud"), (context, tickCounter) -> {
            if (MinecraftClient.getInstance().options.hudHidden) {
                return;
            }
            HUD.render(new McCanvas(context), context.getScaledWindowWidth(), context.getScaledWindowHeight(), HUD_DATA);
        });

        LOGGER.info("{} {} ready", NAME, VERSION);
    }

    private static void registerModules() {
        ModuleManager.register(new Fullbright());
        ModuleManager.register(Zoom.INSTANCE);
        ModuleManager.register(NoBobbing.INSTANCE);
        ModuleManager.register(NoHurtCam.INSTANCE);
        ModuleManager.register(new FpsBoost());
        ModuleManager.register(new CustomFov());

        // HUD elements, on by default so the overlay looks right on first launch
        register(new HudModule("watermark", "Watermark", "Vibecode badge", Icons.SPARKLE), true);
        HudModule fps = new HudModule("fps", "FPS Display", "Frames per second", Icons.BOLT);
        fps.addSetting(new BoolSetting("graph", "Frame graph", true));
        register(fps, true);
        register(new HudModule("memory", "Memory", "Java heap in use", Icons.MONITOR), false);
        register(new HudModule("coordinates", "Coordinates", "Your position", Icons.MAP_PIN), true);
        HudModule facing = new HudModule("facing", "Facing", "Compass direction", Icons.COMPASS);
        facing.addSetting(new BoolSetting("degrees", "Degree readout", true));
        register(facing, true);
        HudModule compass = new HudModule("compassbar", "Compass Bar", "Heading strip with degrees", Icons.COMPASS);
        compass.addSetting(new BoolSetting("degrees", "Degree readout", true));
        register(compass, true);
        register(new HudModule("targethud", "Target HUD", "Health of what you aim at", Icons.SWORD), true);
        HudModule server = new HudModule("serverinfo", "Server Info", "Address and players", Icons.CUBE);
        server.addSetting(new BoolSetting("players", "Player count", true));
        register(server, true);
        register(new HudModule("biome", "Biome", "Biome under your feet", Icons.CUBE), false);
        register(new HudModule("reach", "Reach", "Distance to your target", Icons.TARGET), false);

        HudModule waypoint = new HudModule("waypoint", "Waypoint", "Nearest saved place", Icons.MAP_PIN);
        waypoint.addSetting(new BoolSetting("direction", "Direction", true));
        register(waypoint, true);

        HudModule itemCounter = new HudModule("itemcounter", "Item Counter", "Count a useful item", Icons.CUBE);
        itemCounter.addSetting(new ModeSetting("item", "Count",
                new String[]{"Totems", "Pearls", "Gapples", "Arrows", "Blocks"}, 0));
        register(itemCounter, true);

        register(new HudModule("combo", "Combo Counter", "Hits in a row", Icons.SWORD), true);

        HudModule death = new HudModule("deathmarker", "Death Marker", "Where you last died", Icons.HEART);
        death.addSetting(new BoolSetting("distance", "Distance", true));
        register(death, true);

        HudModule session = new HudModule("session", "Session Stats", "Playtime and distance", Icons.CLOCK);
        session.addSetting(new BoolSetting("distance", "Distance", true));
        register(session, false);

        register(new HudModule("nethercoords", "Nether Coords", "Portal-ready coordinates", Icons.COMPASS), true);
        HudModule moduleList = new HudModule("modulelist", "Module List", "Enabled modules on screen", Icons.LAYERS);
        moduleList.addSetting(new ModeSetting("sort", "Sort", new String[]{"Width", "Name"}, 0));
        moduleList.addSetting(new BoolSetting("hud", "Include HUD elements", false));
        register(moduleList, true);
        register(new HudModule("cps", "CPS Display", "Clicks per second", Icons.MOUSE), true);
        register(new HudModule("ping", "Ping", "Server latency", Icons.WIFI), true);
        register(new HudModule("speed", "Speedometer", "Horizontal blocks per second", Icons.ARROW_UP_RIGHT), true);
        register(new HudModule("clock", "World Clock", "In-game time of day", Icons.CLOCK), false);
        HudModule keystrokes = new HudModule("keystrokes", "Keystrokes", "Movement keys", Icons.KEYBOARD);
        keystrokes.addSetting(new BoolSetting("mouse", "Mouse buttons", true));
        keystrokes.addSetting(new BoolSetting("shift", "Shift key", true));
        register(keystrokes, true);

        HudModule armor = new HudModule("armor", "Armor Status", "Gear durability", Icons.SHIELD);
        armor.addSetting(new BoolSetting("percent", "Durability %", true));
        register(armor, true);

        HudModule potions = new HudModule("potionstatus", "Potion Status", "Active effects and timers", Icons.FLASK);
        potions.addSetting(new ModeSetting("show", "Show", new String[]{"All", "Buffs", "Debuffs"}, 0));
        potions.addSetting(new BoolSetting("alert", "Expiry alert", true));
        register(potions, true);

        ModuleManager.register(Crosshair.INSTANCE);

        ModuleManager.register(new ToggleSprint());
        ModuleManager.register(new ToggleSneak());
        ModuleManager.register(new AutoJump());

        ModuleManager.register(new CoordsCopy());
        ModuleManager.register(new SmoothCamera());
        ModuleManager.register(new AutoRespawn());
        ModuleManager.register(new AutoTool());
        ModuleManager.register(new CleanHud());
    }

    private static void register(Module module, boolean enabled) {
        module.setEnabledSilently(enabled);
        ModuleManager.register(module);
    }

    private static void registerKeybind(Module module) {
        int code = module.key() == Module.UNBOUND ? GLFW.GLFW_KEY_UNKNOWN : module.key();
        KeyBinding binding = new KeyBinding("key.vibecode." + module.id(), InputUtil.Type.KEYSYM, code, keyCategory);
        KeyBindingHelper.registerKeyBinding(binding);
        MODULE_KEYS.put(module.id(), binding);
        BOUND_CODES.put(module.id(), module.key());
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            Waypoints.setPosition(null);
            return;
        }
        Waypoints.setPosition(new Waypoints.Pos(client.player.getX(), client.player.getY(), client.player.getZ(),
                client.world.getRegistryKey().getValue().getPath()));
        SessionTracker.tick(client);
        DeathTracker.tick(client);
        if (pendingStateApply) {
            pendingStateApply = false;
            for (Module module : ModuleManager.all()) {
                module.applyLoadedState();
            }
        }
        if (menuKey.wasPressed()) {
            if (client.currentScreen == null) {
                GUI.open();
                client.setScreen(new VibecodeScreen());
            } else if (client.currentScreen instanceof VibecodeScreen) {
                client.currentScreen.close();
            }
        }

        for (Module module : ModuleManager.all()) {
            if (module.key() == Module.UNBOUND) {
                continue;
            }
            KeyBinding binding = binding(module);
            boolean pressed = binding.wasPressed();
            if (pressed && module instanceof CoordsCopy copy) {
                copy.trigger();
            }
            if (pressed && !module.isHoldMode()) {
                module.toggle();
            }
        }

        Zoom.INSTANCE.setHeld(isKeyDown(client, Zoom.INSTANCE.key()));

        for (Module module : ModuleManager.all()) {
            if (module.isEnabled()) {
                module.onTick();
            }
        }
        Config.saveIfPending();
    }

    private static boolean isKeyDown(MinecraftClient client, int key) {
        if (key == Module.UNBOUND || client.getWindow() == null) {
            return false;
        }
        return InputUtil.isKeyPressed(client.getWindow(), key);
    }

    private static KeyBinding binding(Module module) {
        KeyBinding binding = MODULE_KEYS.get(module.id());
        if (binding == null) {
            int code = module.key() == Module.UNBOUND ? GLFW.GLFW_KEY_UNKNOWN : module.key();
            binding = new KeyBinding("key.vibecode." + module.id(), InputUtil.Type.KEYSYM, code, keyCategory);
            KeyBindingHelper.registerKeyBinding(binding);
            MODULE_KEYS.put(module.id(), binding);
            BOUND_CODES.put(module.id(), module.key());
            return binding;
        }
        int bound = BOUND_CODES.getOrDefault(module.id(), module.key());
        if (bound != module.key()) {
            binding.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(
                    module.key() == Module.UNBOUND ? GLFW.GLFW_KEY_UNKNOWN : module.key()));
            BOUND_CODES.put(module.id(), module.key());
        }
        return binding;
    }

    private static void loadFont() {
        try (InputStream in = Vibecode.class.getResourceAsStream("/assets/vibecode/font/ui_font.txt")) {
            if (in != null) {
                UiFont.INSTANCE.load(in);
            } else {
                LOGGER.error("Vibecode font atlas metadata missing from the jar");
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load Vibecode font", e);
        }
    }

    /** Exposed for the category rail ordering. */
    public static Category defaultCategory() {
        return Category.VISUAL;
    }
}
