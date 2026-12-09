import dev.vibecode.core.BoolSetting;
import dev.vibecode.core.Category;
import dev.vibecode.core.HudModule;
import dev.vibecode.core.Icons;
import dev.vibecode.core.ModeSetting;
import dev.vibecode.core.Module;
import dev.vibecode.core.ModuleManager;
import dev.vibecode.core.NumberSetting;
import dev.vibecode.ui.Appearance;
import dev.vibecode.ui.Canvas;
import dev.vibecode.ui.ClickGui;
import dev.vibecode.ui.Profiles;
import dev.vibecode.ui.Theme;
import dev.vibecode.ui.UiFont;
import dev.vibecode.ui.Waypoints;
import dev.vibecode.ui.hud.Hud;
import dev.vibecode.ui.hud.HudData;
import dev.vibecode.ui.hud.Toasts;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders the real ClickGui / HUD classes to PNG with AWT so the layout can be
 * reviewed without launching Minecraft. Run via tools/preview.sh.
 */
public final class Preview {
    static final Map<String, BufferedImage> ATLAS = new HashMap<>();
    static File fontDir;

    public static void main(String[] args) throws Exception {
        File root = new File(args.length > 0 ? args[0] : ".");
        File out = new File(root, "docs/preview");
        out.mkdirs();
        fontDir = new File(root, "src/main/resources/assets/vibecode/font");
        try (FileInputStream in = new FileInputStream(new File(fontDir, "ui_font.txt"))) {
            UiFont.INSTANCE.load(in);
        }

        register();
        seedWaypoints();

        // 1920x1080 screen at GUI scale 2 -> 960x540 logical
        renderClickGui(out, "clickgui-visual.png", 1920, 1080, Category.VISUAL, null, -1, -1);
        renderClickGui(out, "clickgui-hud.png", 1920, 1080, Category.HUD, null, 470, 300);
        renderClickGui(out, "clickgui-settings.png", 1920, 1080, Category.VISUAL, "zoom", 700, 220);
        renderClickGui(out, "clickgui-movement.png", 1920, 1080, Category.MOVEMENT, null, -1, -1);
        renderClickGui(out, "clickgui-starred.png", 1920, 1080, Category.VISUAL, null, 700, 250, true);
        renderSearch(out, "clickgui-search.png");
        renderHud(out, "hud.png", 1f);
        renderHud(out, "hud-large.png", 1.3f);
        renderHudEditor(out, "hud-editor.png", 1.25f);
        renderAppearance(out, "clickgui-appearance.png");
        renderProfiles(out, "clickgui-profiles.png", -1, -1);
        renderKeybinds(out, "clickgui-keybinds.png", -1, -1);
        renderWaypoints(out, "clickgui-waypoints.png", -1, -1);
    }

    /** Three saved places so the manager shows rows, distances and the copy hint. */
    static void seedWaypoints() {
        Waypoints.setPosition(new Waypoints.Pos(128.4, 64, -204.7, "overworld"));
        Waypoints.setClipboard(text -> {
        });
        Waypoints.add("Base", new Waypoints.Pos(212, 64, -180, "overworld"));
        Waypoints.add("Village", new Waypoints.Pos(40, 72, -262, "overworld"));
        Waypoints.add("Stronghold", new Waypoints.Pos(-301, 32, 508, "overworld"));
    }

    static void register() {
        Module fullbright = new Module("fullbright", "Fullbright", "See in the dark", Category.VISUAL, Icons.SUN);
        fullbright.addSetting(new ModeSetting("mode", "Brightness", new String[]{"Max", "Night Vision"}, 0));
        Module zoom = new Module("zoom", "Zoom", "Smooth hold-to-zoom", Category.VISUAL, Icons.SEARCH);
        zoom.addSetting(new NumberSetting("factor", "Strength", 4.0, 1.5, 12.0, 0.5, "x"));
        ((NumberSetting) zoom.settings().get(0)).set(5.0);
        zoom.addSetting(new BoolSetting("scroll", "Scroll to adjust", true));
        zoom.setKey(67);
        zoom.setEnabledSilently(true);
        Module nobob = new Module("nobobbing", "No View Bobbing", "No camera wobble", Category.VISUAL, Icons.EYE);
        Module nohurt = new Module("nohurtcam", "No Hurt Cam", "No damage shake", Category.VISUAL, Icons.HEART);
        nohurt.setEnabledSilently(true);
        Module fpsBoost = new Module("fpsboost", "FPS Boost", "Trims heavy effects", Category.VISUAL, Icons.BOLT);
        Module customFov = new Module("customfov", "Custom FOV", "Locks a field of view", Category.VISUAL, Icons.EYE);
        customFov.addSetting(new NumberSetting("fov", "FOV", 90.0, 30.0, 120.0, 1.0, "°"));
        customFov.setEnabledSilently(true);
        Module autoTool = new Module("autotool", "Auto Tool", "Best tool on attack", Category.MISC, Icons.SWORD);
        autoTool.addSetting(new BoolSetting("sneak", "Only while sneaking", false));
        Module cleanHud = new Module("cleanhud", "Clean HUD", "Hides the vanilla HUD", Category.MISC, Icons.MONITOR);
        Module sprint = new Module("sprint", "Toggle Sprint", "Always sprint", Category.MOVEMENT, Icons.BOLT);
        sprint.setEnabledSilently(true);
        Module sneak = new Module("sneak", "Toggle Sneak", "Always sneak", Category.MOVEMENT, Icons.SHIELD);
        Module jump = new Module("autojump", "Auto Jump", "Auto step up", Category.MOVEMENT, Icons.ARROW_UP_RIGHT);
        Module copy = new Module("coordscopy", "Copy Coords", "Copy your position", Category.MISC, Icons.MAP_PIN);
        Module smooth = new Module("smoothcamera", "Smooth Camera", "Cinematic damping", Category.MISC, Icons.CLOCK);
        Module respawn = new Module("autorespawn", "Auto Respawn", "Respawns instantly", Category.MISC, Icons.HEART);

        nobob.setEnabledSilently(true);
        smooth.setEnabledSilently(true);
        nobob.setKey(76);
        nohurt.setKey(77);
        sprint.setKey(82);
        sneak.setKey(340);
        jump.setKey(32);
        copy.setKey(74);
        smooth.setKey(75);
        respawn.setKey(32);
        fpsBoost.setKey(72);
        customFov.setKey(79);
        autoTool.setKey(80);
        cleanHud.setKey(71);

        zoom.setFavorite(true);
        sprint.setFavorite(true);

        Module[] modules = {fullbright, zoom, nobob, nohurt, fpsBoost, customFov,
                sprint, sneak, jump, copy, smooth, respawn, autoTool, cleanHud};
        for (Module module : modules) {
            ModuleManager.register(module);
        }
        Module waypoint = hud("waypoint", "Waypoint", "Nearest saved place", Icons.MAP_PIN);
        waypoint.addSetting(new BoolSetting("direction", "Direction", true));
        ModuleManager.register(waypoint);
        Module itemCounter = hud("itemcounter", "Item Counter", "Count a useful item", Icons.CUBE);
        itemCounter.addSetting(new ModeSetting("item", "Count",
                new String[]{"Totems", "Pearls", "Gapples", "Arrows", "Blocks"}, 0));
        ModuleManager.register(itemCounter);
        ModuleManager.register(hud("combo", "Combo Counter", "Hits in a row", Icons.SWORD));
        Module death = hud("deathmarker", "Death Marker", "Where you last died", Icons.HEART);
        death.addSetting(new BoolSetting("distance", "Distance", true));
        ModuleManager.register(death);
        Module session = hud("session", "Session Stats", "Playtime and distance", Icons.CLOCK);
        session.addSetting(new BoolSetting("distance", "Distance", true));
        ModuleManager.register(session);
        ModuleManager.register(hud("nethercoords", "Nether Coords", "Portal-ready coordinates", Icons.COMPASS));
        ModuleManager.register(hud("watermark", "Watermark", "Vibecode badge", Icons.SPARKLE));
        Module fpsDisplay = hud("fps", "FPS Display", "Frames per second", Icons.BOLT);
        fpsDisplay.addSetting(new BoolSetting("graph", "Frame graph", true));
        ModuleManager.register(fpsDisplay);
        ModuleManager.register(hud("memory", "Memory", "Java heap in use", Icons.MONITOR));
        ModuleManager.register(hud("coordinates", "Coordinates", "Your position", Icons.MAP_PIN));
        Module facing = hud("facing", "Facing", "Compass direction", Icons.COMPASS);
        facing.addSetting(new BoolSetting("degrees", "Degree readout", true));
        ModuleManager.register(facing);
        Module compass = hud("compassbar", "Compass Bar", "Heading strip with degrees", Icons.COMPASS);
        compass.addSetting(new BoolSetting("degrees", "Degree readout", true));
        ModuleManager.register(compass);
        ModuleManager.register(hud("targethud", "Target HUD", "Health of what you aim at", Icons.SWORD));
        Module server = hud("serverinfo", "Server Info", "Address and players", Icons.CUBE);
        server.addSetting(new BoolSetting("players", "Player count", true));
        ModuleManager.register(server);
        ModuleManager.register(hud("biome", "Biome", "Biome under your feet", Icons.CUBE));
        ModuleManager.register(hud("reach", "Reach", "Distance to your target", Icons.TARGET));
        Module moduleList = hud("modulelist", "Module List", "Enabled modules on screen", Icons.LAYERS);
        moduleList.addSetting(new ModeSetting("sort", "Sort", new String[]{"Width", "Name"}, 0));
        moduleList.addSetting(new BoolSetting("hud", "Include HUD elements", false));
        ModuleManager.register(moduleList);
        ModuleManager.register(hud("cps", "CPS Display", "Clicks per second", Icons.MOUSE));
        ModuleManager.register(hud("ping", "Ping", "Server latency", Icons.WIFI));
        ModuleManager.register(hud("speed", "Speedometer", "Horizontal blocks per second", Icons.ARROW_UP_RIGHT));
        ModuleManager.register(hud("clock", "World Clock", "In-game time of day", Icons.CLOCK));
        Module keystrokes = hud("keystrokes", "Keystrokes", "Movement keys", Icons.KEYBOARD);
        keystrokes.addSetting(new BoolSetting("mouse", "Mouse buttons", true));
        keystrokes.addSetting(new BoolSetting("shift", "Shift key", true));
        ModuleManager.register(keystrokes);
        Module armor = hud("armor", "Armor Status", "Gear durability", Icons.SHIELD);
        armor.addSetting(new BoolSetting("percent", "Durability %", true));
        ModuleManager.register(armor);
        Module potions = hud("potionstatus", "Potion Status", "Active effects and timers", Icons.FLASK);
        potions.addSetting(new ModeSetting("show", "Show", new String[]{"All", "Buffs", "Debuffs"}, 0));
        potions.addSetting(new BoolSetting("alert", "Expiry alert", true));
        ModuleManager.register(potions);
        Module crosshair = new Module("crosshair", "Custom Crosshair", "Cleaner crosshair", Category.HUD, Icons.TARGET);
        crosshair.addSetting(new ModeSetting("style", "Style", new String[]{"Cross", "Dot", "Both"}, 2));
        crosshair.addSetting(new NumberSetting("size", "Size", 5.0, 3.0, 12.0, 0.5));
        crosshair.addSetting(new NumberSetting("gap", "Gap", 2.0, 0.0, 6.0, 0.5));
        crosshair.addSetting(new NumberSetting("thickness", "Thickness", 1.0, 0.5, 3.0, 0.5));
        crosshair.setEnabledSilently(true);
        crosshair.setFavorite(true);
        ModuleManager.register(crosshair);
    }

    static Module hud(String id, String name, String desc, char icon) {
        Module module = new HudModule(id, name, desc, icon);
        module.setEnabledSilently(true);
        return module;
    }

    static void renderClickGui(File out, String name, int w, int h, Category category, String settingsFor,
                               double mouseX, double mouseY) throws Exception {
        renderClickGui(out, name, w, h, category, settingsFor, mouseX, mouseY, false);
    }

    static void renderClickGui(File out, String name, int w, int h, Category category, String settingsFor,
                               double mouseX, double mouseY, boolean starred) throws Exception {
        // settle every animation on a scratch buffer first, then paint one clean frame
        BufferedImage scratch = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scratch.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AwtCanvas warmup = new AwtCanvas(sg, 2f);
        ClickGui gui = new ClickGui();
        gui.open();
        for (int i = 0; i < 20; i++) {
            gui.render(warmup, w / 2, h / 2, mouseX, mouseY, 0.05f);
        }
        gui.selectCategory(category);
        if (settingsFor != null) {
            gui.openSettings(settingsFor);
        }
        if (starred) {
            gui.setStarredOnly(true);
        }
        for (int i = 0; i < 14; i++) {
            gui.render(warmup, w / 2, h / 2, mouseX, mouseY, 0.05f);
        }
        sg.dispose();

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        paintGameBackdrop(g, w, h);
        gui.render(new AwtCanvas(g, 2f), w / 2, h / 2, mouseX, mouseY, 0f);
        g.dispose();
        ImageIO.write(image, "png", new File(out, name));
        System.out.println("wrote " + name);
    }

    /** Search page with results from more than one category. */
    static void renderSearch(File out, String name) throws Exception {
        int w = 1920;
        int h = 1080;
        BufferedImage scratch = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scratch.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AwtCanvas warmup = new AwtCanvas(sg, 2f);
        ClickGui gui = new ClickGui();
        gui.open();
        gui.setSearch("coords");
        for (int i = 0; i < 24; i++) {
            gui.render(warmup, w / 2, h / 2, -1, -1, 0.05f);
        }
        sg.dispose();

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        paintGameBackdrop(g, w, h);
        gui.render(new AwtCanvas(g, 2f), w / 2, h / 2, -1, -1, 0f);
        g.dispose();
        ImageIO.write(image, "png", new File(out, name));
        System.out.println("wrote " + name);
    }

    static void paintGameBackdrop(Graphics2D g, int w, int h) {
        g.setPaint(new GradientPaint(0, 0, new java.awt.Color(96, 150, 214), 0, h, new java.awt.Color(48, 82, 52)));
        g.fillRect(0, 0, w, h);
        g.setColor(new java.awt.Color(40, 70, 40));
        g.fillRect(0, h / 2, w, h / 2);
        g.setColor(new java.awt.Color(255, 235, 180, 60));
        g.fillOval(w - 300, -120, 400, 400);
    }

    static void renderHud(File out, String name, float scale) throws Exception {
        Toasts.clear();
        Appearance.setHudScale(scale);
        int w = 1920;
        int h = 1080;
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        paintGameBackdrop(g, w, h);

        Hud hud = new Hud();
        FakeData data = new FakeData();
        // warm the FPS graph so the screenshot shows a moving line
        BufferedImage scratch = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scratch.createGraphics();
        AwtCanvas warm = new AwtCanvas(sg, 2f);
        for (int i = 0; i < 26; i++) {
            data.fps = 208 + Math.round((float) Math.sin(i * 0.62) * 22f) + (i % 4);
            hud.render(warm, w / 2, h / 2, data);
            Thread.sleep(105L);
        }
        sg.dispose();
        data.fps = 241;

        Toasts.push("Toggle Sprint", true);
        Toasts.push("Fullbright", false);
        // let the slide-in finish so the screenshot shows the settled cards
        Thread.sleep(220L);
        hud.render(new AwtCanvas(g, 2f), w / 2, h / 2, data);
        g.dispose();
        ImageIO.write(image, "png", new File(out, name));
        System.out.println("wrote " + name);
        Appearance.setHudScale(1f);
    }

    /** Appearance page shown with the Rose accent so the recolour is obvious. */
    static void renderAppearance(File out, String name) throws Exception {
        int w = 1920;
        int h = 1080;
        Theme.setPalette(4);
        BufferedImage scratch = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scratch.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AwtCanvas warmup = new AwtCanvas(sg, 2f);
        ClickGui gui = new ClickGui();
        gui.open();
        gui.openAppearance();
        for (int i = 0; i < 24; i++) {
            gui.render(warmup, w / 2, h / 2, 700, 215, 0.05f);
        }
        sg.dispose();

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        paintGameBackdrop(g, w, h);
        gui.render(new AwtCanvas(g, 2f), w / 2, h / 2, 700, 215, 0f);
        g.dispose();
        ImageIO.write(image, "png", new File(out, name));
        System.out.println("wrote " + name);
        Theme.setPalette(0);
    }

    /** Keybind manager with a few live binds so every row state is visible. */
    static void renderKeybinds(File out, String name, double mouseX, double mouseY) throws Exception {
        int w = 1920;
        int h = 1080;
        BufferedImage scratch = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scratch.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AwtCanvas warmup = new AwtCanvas(sg, 2f);
        ClickGui gui = new ClickGui();
        gui.open();
        gui.openKeybinds();
        for (int i = 0; i < 24; i++) {
            gui.render(warmup, w / 2, h / 2, mouseX, mouseY, 0.05f);
        }
        sg.dispose();

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        paintGameBackdrop(g, w, h);
        gui.render(new AwtCanvas(g, 2f), w / 2, h / 2, mouseX, mouseY, 0f);
        g.dispose();
        ImageIO.write(image, "png", new File(out, name));
        System.out.println("wrote " + name);
    }

    /** Waypoint manager with three saved places and no hover, so rows read cleanly. */
    static void renderWaypoints(File out, String name, double mouseX, double mouseY) throws Exception {
        int w = 1920;
        int h = 1080;
        BufferedImage scratch = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scratch.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AwtCanvas warmup = new AwtCanvas(sg, 2f);
        ClickGui gui = new ClickGui();
        gui.open();
        gui.openWaypoints();
        for (int i = 0; i < 24; i++) {
            gui.render(warmup, w / 2, h / 2, mouseX, mouseY, 0.05f);
        }
        sg.dispose();

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        paintGameBackdrop(g, w, h);
        gui.render(new AwtCanvas(g, 2f), w / 2, h / 2, mouseX, mouseY, 0f);
        g.dispose();
        ImageIO.write(image, "png", new File(out, name));
        System.out.println("wrote " + name);
    }

    /** Profiles page with a fake store so the list, hover and input all render. */
    static void renderProfiles(File out, String name, double mouseX, double mouseY) throws Exception {
        final List<String> saved = new ArrayList<>(List.of("Default", "PvP", "Building", "Anarchy"));
        Profiles.setStore(new Profiles.Store() {
            @Override
            public List<String> names() {
                return new ArrayList<>(saved);
            }

            @Override
            public boolean save(String profile) {
                if (!saved.contains(profile)) {
                    saved.add(profile);
                }
                return true;
            }

            @Override
            public boolean load(String profile) {
                return saved.contains(profile);
            }

            @Override
            public boolean delete(String profile) {
                return saved.remove(profile);
            }
        });
        int w = 1920;
        int h = 1080;
        BufferedImage scratch = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scratch.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AwtCanvas warmup = new AwtCanvas(sg, 2f);
        ClickGui gui = new ClickGui();
        gui.open();
        gui.openProfiles();
        for (int i = 0; i < 24; i++) {
            gui.render(warmup, w / 2, h / 2, mouseX, mouseY, 0.05f);
        }
        sg.dispose();

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        paintGameBackdrop(g, w, h);
        gui.render(new AwtCanvas(g, 2f), w / 2, h / 2, mouseX, mouseY, 0f);
        g.dispose();
        ImageIO.write(image, "png", new File(out, name));
        System.out.println("wrote " + name);
        Profiles.setStore(null);
    }

    static void renderHudEditor(File out, String name, float scale) throws Exception {
        Toasts.clear();
        Appearance.setHudScale(scale);
        int w = 1920;
        int h = 1080;
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        paintGameBackdrop(g, w, h);

        AwtCanvas canvas = new AwtCanvas(g, 2f);
        ClickGui gui = new ClickGui();
        gui.open();
        gui.setHudEditor(true);
        new Hud().render(canvas, w / 2, h / 2, new FakeData());
        gui.render(canvas, w / 2, h / 2, 300, 260, 0.05f);
        g.dispose();
        ImageIO.write(image, "png", new File(out, name));
        System.out.println("wrote " + name);
        Appearance.setHudScale(1f);
    }

    static final class FakeData implements HudData {
        int fps = 241;

        @Override
        public int fps() {
            return fps;
        }

        @Override
        public int ping() {
            return 38;
        }

        @Override
        public double x() {
            return 128.4;
        }

        @Override
        public double y() {
            return 64;
        }

        @Override
        public double z() {
            return -204.7;
        }

        @Override
        public int cpsLeft() {
            return 9;
        }

        @Override
        public int cpsRight() {
            return 4;
        }

        @Override
        public double speed() {
            return 5.4;
        }

        @Override
        public long worldTime() {
            return 6200L;
        }

        @Override
        public float yaw() {
            return 180f;
        }

        @Override
        public boolean keyDown(int glfwKey) {
            return glfwKey == 87 || glfwKey == 68 || glfwKey == 340;
        }

        private final List<Object> gear = new ArrayList<>(List.of(
                new Object(), new Object(), new Object(), new Object(), new Object()));
        private final float[] durability = {0.82f, 0.45f, 0.08f, -1f, 0.66f};

        @Override
        public List<Object> gear() {
            return gear;
        }

        @Override
        public float durability(Object stack) {
            int index = gear.indexOf(stack);
            return index < 0 ? -1f : durability[index];
        }

        @Override
        public boolean mouseDown(int button) {
            return button == 0;
        }

        @Override
        public float zoomFactor() {
            return 4f;
        }

        @Override
        public HudData.Target target() {
            return new HudData.Target("Vexed", 13.5f, 20f, 4f, 3.2f, true);
        }

        @Override
        public HudData.Server server() {
            return new HudData.Server("play.vibecode.gg", 128);
        }

        @Override
        public String biome() {
            return "cherry_grove";
        }

        @Override
        public int memoryUsed() {
            return 512;
        }

        @Override
        public int memoryMax() {
            return 2048;
        }

        @Override
        public int itemCount(String mode) {
            return switch (mode) {
                case "Totems" -> 3;
                case "Pearls" -> 16;
                case "Gapples" -> 9;
                case "Arrows" -> 64;
                case "Blocks" -> 384;
                default -> 0;
            };
        }

        @Override
        public int combo() {
            return 4;
        }

        @Override
        public HudData.Death death() {
            return new HudData.Death(96, 64, -242, "overworld");
        }

        @Override
        public int sessionSeconds() {
            return 5040;
        }

        @Override
        public double sessionMeters() {
            return 2412;
        }

        @Override
        public String dimension() {
            return "overworld";
        }

        @Override
        public List<HudData.Effect> effects() {
            return List.of(
                    new HudData.Effect("Strength", 1, 92, HudData.Effect.Kind.BENEFICIAL),
                    new HudData.Effect("Speed", 0, 48, HudData.Effect.Kind.BENEFICIAL),
                    new HudData.Effect("Regeneration", 1, 7, HudData.Effect.Kind.BENEFICIAL),
                    new HudData.Effect("Haste", 1, 3, HudData.Effect.Kind.BENEFICIAL),
                    new HudData.Effect("Night Vision", 0, -1, HudData.Effect.Kind.NEUTRAL),
                    new HudData.Effect("Slowness", 0, 35, HudData.Effect.Kind.HARMFUL));
        }

        @Override
        public boolean hasPlayer() {
            return true;
        }
    }

    /** Canvas implementation drawing with AWT at a fixed GUI scale. */
    static final class AwtCanvas implements Canvas {
        private final Graphics2D g;
        private final float scale;
        private final java.util.ArrayDeque<java.awt.Shape> clipStack = new java.util.ArrayDeque<>();
        private final Map<String, BufferedImage> tintCache = new HashMap<>();

        AwtCanvas(Graphics2D g, float scale) {
            this.g = g;
            this.scale = scale;
        }

        private java.awt.Color color(int argb) {
            return new java.awt.Color((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF);
        }

        @Override
        public void rect(float x, float y, float w, float h, int argb) {
            g.setColor(color(argb));
            g.fill(new java.awt.geom.Rectangle2D.Float(x * scale, y * scale, w * scale, h * scale));
        }

        @Override
        public void rectGradient(float x, float y, float w, float h, int topArgb, int bottomArgb) {
            g.setPaint(new GradientPaint(0, y * scale, color(topArgb), 0, (y + h) * scale, color(bottomArgb)));
            g.fill(new java.awt.geom.Rectangle2D.Float(x * scale, y * scale, w * scale, h * scale));
        }

        @Override
        public void roundRect(float x, float y, float w, float h, float radius, int argb) {
            g.setColor(color(argb));
            float r = Math.min(radius, Math.min(w, h) / 2f) * 2f;
            g.fill(new RoundRectangle2D.Float(x * scale, y * scale, w * scale, h * scale, r * scale, r * scale));
        }

        @Override
        public void roundRectGradient(float x, float y, float w, float h, float radius, int topArgb, int bottomArgb) {
            g.setPaint(new GradientPaint(0, y * scale, color(topArgb), 0, (y + h) * scale, color(bottomArgb)));
            float r = Math.min(radius, Math.min(w, h) / 2f) * 2f;
            g.fill(new RoundRectangle2D.Float(x * scale, y * scale, w * scale, h * scale, r * scale, r * scale));
        }

        @Override
        public void shadow(float x, float y, float w, float h, float radius, int argb, float spread) {
            int layers = 7;
            int baseAlpha = (argb >>> 24) & 0xFF;
            for (int i = layers; i >= 1; i--) {
                float grow = spread * i / layers;
                int alpha = (int) (baseAlpha * (1f - (float) i / (layers + 1.2f)) * 0.42f);
                if (alpha <= 0) {
                    continue;
                }
                roundRect(x - grow, y - grow * 0.35f + grow * 0.5f, w + grow * 2, h + grow * 1.2f, radius + grow,
                        (alpha << 24) | (argb & 0xFFFFFF));
            }
        }

        @Override
        public void text(String text, float x, float y, float size, boolean semibold, int argb) {
            UiFont.Face face = UiFont.INSTANCE.face(size, semibold);
            if (face == null || text == null) {
                return;
            }
            BufferedImage atlas = atlas(face.texture);
            float faceScale = size / face.size;
            float baseline = y + face.ascentRatio * size;
            float pen = x;
            for (int i = 0; i < text.length(); i++) {
                int cp = text.codePointAt(i);
                if (Character.isSupplementaryCodePoint(cp)) {
                    i++;
                }
                UiFont.Glyph glyph = face.glyphs.get(cp);
                if (glyph == null || glyph.empty()) {
                    pen += (cp == ' ' ? face.spaceAdvance * 2f : face.spaceAdvance) * faceScale;
                    continue;
                }
                int sx = Math.round(glyph.u0() * face.texWidth);
                int sy = Math.round(glyph.v0() * face.texHeight);
                int sw = Math.max(1, Math.round((glyph.u1() - glyph.u0()) * face.texWidth));
                int sh = Math.max(1, Math.round((glyph.v1() - glyph.v0()) * face.texHeight));
                if (sx + sw > atlas.getWidth() || sy + sh > atlas.getHeight()) {
                    continue;
                }
                BufferedImage glyphImage = tinted(atlas.getSubimage(sx, sy, sw, sh), argb);
                float gw = sw * faceScale / 2f * scale;
                float gh = sh * faceScale / 2f * scale;
                float gy = (baseline - glyph.top() * faceScale / 2f) * scale;
                g.drawImage(glyphImage, Math.round(pen * scale), Math.round(gy),
                        Math.round(gw), Math.round(gh), null);
                pen += glyph.advance() * faceScale / 2f;
            }
        }

        @Override
        public void icon(char icon, float x, float y, float size, int argb) {
            text(String.valueOf(icon), x, y, size, false, argb);
        }

        @Override
        public float textWidth(String text, float size, boolean semibold) {
            return UiFont.INSTANCE.width(text, size, semibold);
        }

        @Override
        public float textHeight(float size) {
            UiFont.Face face = UiFont.INSTANCE.face(size, false);
            return face == null ? size * 1.2f : face.lineHeight * (size / face.size) / 2f;
        }

        @Override
        public float ascent(float size) {
            return UiFont.INSTANCE.ascent(size);
        }

        /** Armour previews have no item renderer, so draw a neutral slot instead. */
        @Override
        public void item(Object stack, float x, float y, float size) {
            g.setColor(new java.awt.Color(255, 255, 255, 18));
            g.fill(new RoundRectangle2D.Float(x * scale, y * scale, size * scale, size * scale,
                    4 * scale, 4 * scale));
            g.setColor(new java.awt.Color(255, 255, 255, 48));
            g.draw(new RoundRectangle2D.Float(x * scale + 0.5f, y * scale + 0.5f,
                    size * scale - 1, size * scale - 1, 4 * scale, 4 * scale));
        }

        @Override
        public void pushClip(float x, float y, float w, float h) {
            java.awt.Shape shape = new java.awt.geom.Rectangle2D.Float(x * scale, y * scale, w * scale, h * scale);
            g.clip(shape);
            clipStack.push(shape);
        }

        @Override
        public void popClip() {
            if (!clipStack.isEmpty()) {
                clipStack.pop();
                g.setClip(null);
                for (java.awt.Shape shape : clipStack) {
                    g.clip(shape);
                }
            }
        }

        private BufferedImage atlas(String name) {
            return ATLAS.computeIfAbsent(name, key -> {
                try {
                    return ImageIO.read(new File(fontDir, key));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }

        private BufferedImage tinted(BufferedImage source, int argb) {
            String key = System.identityHashCode(source) + ":" + argb;
            return tintCache.computeIfAbsent(key, k -> {
                BufferedImage tinted = new BufferedImage(source.getWidth(), source.getHeight(),
                        BufferedImage.TYPE_INT_ARGB);
                Graphics2D tg = tinted.createGraphics();
                tg.drawImage(source, 0, 0, null);
                tg.setComposite(AlphaComposite.SrcIn);
                tg.setColor(color(argb));
                tg.fillRect(0, 0, source.getWidth(), source.getHeight());
                tg.dispose();
                return tinted;
            });
        }
    }

    private Preview() {
    }
}
