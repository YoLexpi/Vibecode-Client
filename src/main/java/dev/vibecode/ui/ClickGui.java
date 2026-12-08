package dev.vibecode.ui;

import dev.vibecode.core.BoolSetting;
import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.ModeSetting;
import dev.vibecode.core.Module;
import dev.vibecode.core.ModuleManager;
import dev.vibecode.core.NumberSetting;
import dev.vibecode.core.Setting;
import dev.vibecode.ui.hud.HudEditor;
import dev.vibecode.ui.hud.HudLayout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

/**
 * The whole click GUI: rail, module grid and per-module settings.
 * Engine agnostic (see Canvas) so it can be rendered headlessly for previews.
 */
public final class ClickGui {
    public static final float PANEL_W = 520f;
    private static final float MIN_H = 212f;
    private static final float MAX_H = 336f;
    private static final float RAIL_W = 124f;
    private static final float RAIL_PAD = 5f;
    private static final float CONTENT_X = 140f;
    private static final float CONTENT_W = PANEL_W - CONTENT_X - 16f;
    private static final float CARD_H = 44f;
    private static final float CARD_GAP = 8f;
    private static final float GRID_TOP = 52f;
    private static final float FOOTER_H = 36f;

    private boolean open;
    private float openAnim;
    private float panelH = 240f;
    private Category category = Category.VISUAL;
    private Module settingsModule;
    private String search = "";
    private boolean searchFocused;
    private float scroll;
    private boolean hudEditor;
    private boolean starredOnly;
    private boolean appearance;
    private boolean profiles;
    private boolean keybinds;
    private boolean waypointsPage;
    private String waypointName = "";
    private boolean waypointFocused;
    private String profileName = "";
    private boolean profileFocused;
    private String profileFlash;
    private long profileFlashAt;

    private String tipTitle;
    private String tipBody;
    private String tipFoot;
    private float viewW;
    private float viewH;

    private final Map<String, Float> hover = new HashMap<>();
    private NumberSetting dragging;
    private float dragX;
    private float dragW;
    private DoubleConsumer sliderSetter;
    private float sliderX;
    private float sliderW;
    private Module listeningModule;
    private Setting listeningSetting;

    private final List<Hit> hits = new ArrayList<>();
    private float panelX;
    private float panelY;
    private float searchX;
    private float searchY;
    private float searchW;
    private float searchH;

    private record Hit(float x, float y, float w, float h, Consumer<Float> onPress, Runnable onClick, int button) {
        Hit(float x, float y, float w, float h, Consumer<Float> onPress, Runnable onClick) {
            this(x, y, w, h, onPress, onClick, 0);
        }
    }

    // ---- state ------------------------------------------------------------

    public boolean isOpen() {
        return open;
    }

    public void open() {
        open = true;
        settingsModule = null;
        search = "";
        searchFocused = false;
        scroll = 0;
        appearance = false;
        profiles = false;
        keybinds = false;
        waypointsPage = false;
        waypointName = "";
        waypointFocused = false;
        profileFocused = false;
        profileName = "";
        setHudEditor(false);
    }

    public void close() {
        open = false;
        searchFocused = false;
        profileFocused = false;
        profiles = false;
        keybinds = false;
        waypointsPage = false;
        waypointFocused = false;
        listeningModule = null;
        listeningSetting = null;
        dragging = null;
        setHudEditor(false);
    }

    public boolean isHudEditor() {
        return hudEditor;
    }

    public void setHudEditor(boolean value) {
        hudEditor = value;
        HudEditor.setActive(value);
        if (value) {
            settingsModule = null;
            searchFocused = false;
            appearance = false;
            profiles = false;
            keybinds = false;
            waypointsPage = false;
            waypointFocused = false;
            profileFocused = false;
        }
    }

    public void cancelListening() {
        listeningModule = null;
        listeningSetting = null;
    }

    public boolean handleKey(int keyCode) {
        if (listeningModule != null) {
            if (keyCode == 256) {
                listeningModule.setKey(Module.UNBOUND);
            } else if (keyCode != 261 && keyCode != 340 && keyCode != 344) {
                listeningModule.setKey(keyCode);
            }
            cancelListening();
            return true;
        }
        if (keyCode == 256 && hudEditor) {
            setHudEditor(false);
            return true;
        }
        if (keyCode == 256 && keybinds) {
            keybinds = false;
            listeningModule = null;
            return true;
        }
        if (keyCode == 257 && waypointsPage && waypointFocused) {
            addWaypoint();
            return true;
        }
        if (keyCode == 256 && waypointsPage) {
            if (waypointFocused) {
                waypointFocused = false;
            } else {
                waypointsPage = false;
            }
            return true;
        }
        if (keyCode == 257 && profiles && profileFocused) {
            saveProfile();
            return true;
        }
        if (keyCode == 256) {
            if (profiles) {
                if (profileFocused) {
                    profileFocused = false;
                } else {
                    profiles = false;
                }
            } else if (appearance) {
                appearance = false;
            } else if (settingsModule != null) {
                settingsModule = null;
            } else if (searchFocused) {
                searchFocused = false;
            } else if (!search.isEmpty()) {
                search = "";
            } else {
                close();
            }
            return true;
        }
        return false;
    }

    public boolean charTyped(char chr) {
        if (waypointFocused) {
            boolean allowed = Character.isLetterOrDigit(chr) || chr == ' ' || chr == '-' || chr == '_';
            if (allowed && waypointName.length() < 18) {
                waypointName += chr;
            }
            return true;
        }
        if (profileFocused) {
            boolean allowed = Character.isLetterOrDigit(chr) || chr == ' ' || chr == '-' || chr == '_';
            if (allowed && profileName.length() < 18) {
                profileName += chr;
            }
            return true;
        }
        if (!searchFocused) {
            return false;
        }
        if (chr >= 32 && chr < 127 && search.length() < 24) {
            search += chr;
            scroll = 0;
        }
        return true;
    }

    public boolean backspace() {
        if (waypointFocused) {
            if (!waypointName.isEmpty()) {
                waypointName = waypointName.substring(0, waypointName.length() - 1);
            }
            return true;
        }
        if (profileFocused) {
            if (profileName.isEmpty()) {
                return true;
            }
            profileName = profileName.substring(0, profileName.length() - 1);
            return true;
        }
        if (!searchFocused || search.isEmpty()) {
            return false;
        }
        search = search.substring(0, search.length() - 1);
        return true;
    }

    public void selectCategory(Category next) {
        this.category = next;
        this.settingsModule = null;
        this.starredOnly = false;
        this.appearance = false;
        this.profiles = false;
        this.keybinds = false;
        this.waypointsPage = false;
        this.waypointFocused = false;
        if (next != Category.HUD) {
            setHudEditor(false);
        }
    }

    public boolean isStarredOnly() {
        return starredOnly;
    }

    public void setStarredOnly(boolean value) {
        starredOnly = value;
        settingsModule = null;
        scroll = 0;
    }

    public String categoryName() {
        return category.name();
    }

    /** Restores the tab from the config without clearing anything else. */
    public void restoreCategory(String name) {
        try {
            category = Category.valueOf(name.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (RuntimeException ignored) {
        }
    }

    public void openSettings(String moduleId) {
        Module module = ModuleManager.get(moduleId);
        if (module != null) {
            this.settingsModule = module;
            this.appearance = false;
            this.profiles = false;
            this.waypointsPage = false;
        }
    }

    /** Opens the accent / HUD appearance page. */
    public void openAppearance() {
        this.appearance = true;
        this.profiles = false;
        this.keybinds = false;
        this.waypointsPage = false;
        this.settingsModule = null;
        this.searchFocused = false;
        this.profileFocused = false;
        this.scroll = 0;
    }

    /** Opens the saved-profiles page and re-reads the names on disk. */
    public void openProfiles() {
        this.profiles = true;
        this.appearance = false;
        this.keybinds = false;
        this.waypointsPage = false;
        this.settingsModule = null;
        this.searchFocused = false;
        this.profileFocused = false;
        this.profileName = "";
        this.scroll = 0;
        Profiles.refresh();
    }

    public boolean isProfiles() {
        return profiles;
    }

    /** Opens the keybind manager, reachable from the footer of every page. */
    public void openKeybinds() {
        this.keybinds = true;
        this.appearance = false;
        this.profiles = false;
        this.waypointsPage = false;
        this.settingsModule = null;
        this.searchFocused = false;
        this.profileFocused = false;
        this.scroll = 0;
    }

    public boolean isKeybinds() {
        return keybinds;
    }

    /** Opens the waypoint manager, reachable from the footer of every page. */
    public void openWaypoints() {
        this.waypointsPage = true;
        this.appearance = false;
        this.profiles = false;
        this.keybinds = false;
        this.settingsModule = null;
        this.searchFocused = false;
        this.waypointFocused = false;
        this.profileFocused = false;
        this.waypointName = "";
        this.scroll = 0;
    }

    public boolean isWaypoints() {
        return waypointsPage;
    }

    public void mouseScrolled(double amount) {
        scroll = Math.max(0, scroll - (float) amount * 20f);
    }

    public void mouseDragged(double mouseX, double mouseY) {
        if (HudEditor.isDragging()) {
            HudEditor.mouseDragged(mouseX, mouseY, Math.round(viewW), Math.round(viewH));
            return;
        }
        if (sliderSetter != null) {
            sliderSetter.accept(clamp01((float) ((mouseX - sliderX) / sliderW)));
            return;
        }
        if (dragging != null) {
            dragging.setFraction((float) ((mouseX - dragX) / dragW));
        }
    }

    public void mouseReleased() {
        dragging = null;
        sliderSetter = null;
        HudEditor.mouseReleased();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!open) {
            return false;
        }
        for (Hit hit : hits) {
            if (hit.button != -1 && hit.button != button) {
                continue;
            }
            if (mouseX >= hit.x && mouseX <= hit.x + hit.w && mouseY >= hit.y && mouseY <= hit.y + hit.h) {
                if (hit.onClick != null) {
                    hit.onClick.run();
                }
                if (hit.onPress != null) {
                    hit.onPress.accept((float) mouseX);
                }
                return true;
            }
        }
        if (hudEditor && button == 0 && HudEditor.mouseClicked(mouseX, mouseY)) {
            return true;
        }
        if (hudEditor) {
            searchFocused = false;
            return true;
        }
        if (mouseX < panelX || mouseX > panelX + PANEL_W || mouseY < panelY || mouseY > panelY + panelH) {
            close();
            return true;
        }
        searchFocused = false;
        return true;
    }

    // ---- layout -----------------------------------------------------------

    private List<Module> visibleModules() {
        boolean searching = !search.isEmpty() || searchFocused;
        List<Module> modules = searching ? ModuleManager.search(search)
                : starredOnly ? ModuleManager.all()
                : ModuleManager.byCategory(category);
        if (starredOnly) {
            modules.removeIf(module -> !module.isFavorite());
        } else {
            // starred modules float to the top, everything else keeps its order
            modules.sort((a, b) -> Boolean.compare(b.isFavorite(), a.isFavorite()));
        }
        return modules;
    }

    private float desiredHeight() {
        if (keybinds) {
            return 300f;
        }
        if (waypointsPage) {
            return 300f;
        }
        if (profiles) {
            return 300f;
        }
        if (appearance) {
            return 264f;
        }
        if (settingsModule != null) {
            float h = 56f;
            List<Setting> settings = settingsModule.settings();
            if (settings.isEmpty()) {
                h += 76f;
            } else {
                for (Setting setting : settings) {
                    h += setting instanceof NumberSetting ? 34f : 27f;
                }
                h += 8f;
            }
            h += FOOTER_H;
            return Math.max(MIN_H, Math.min(MAX_H, h));
        }
        int rows = Math.max(1, (visibleModules().size() + 1) / 2);
        // the extra few pixels keep the last card's rounded border off the footer divider
        float h = GRID_TOP + rows * (CARD_H + CARD_GAP) - CARD_GAP + FOOTER_H + 4f;
        return Math.max(MIN_H, Math.min(MAX_H, h));
    }

    // ---- render -----------------------------------------------------------

    public void render(Canvas c, int screenW, int screenH, double mouseX, double mouseY, float dt) {
        float target = open ? 1f : 0f;
        openAnim += (target - openAnim) * Math.min(1f, dt * 16f);
        if (!open && openAnim < 0.01f && !hudEditor) {
            openAnim = 0;
            return;
        }
        hits.clear();
        tipTitle = null;
        tipBody = null;
        tipFoot = null;
        viewW = screenW;
        viewH = screenH;
        float anim = ease(openAnim);

        if (hudEditor) {
            // the editor owns the screen so the overlay stays readable
            c.rect(0, 0, screenW, screenH, Theme.scaleAlpha(0xFF05060A, 0.3f * anim));
            HudEditor.render(c, screenW, screenH, mouseX, mouseY);
            addEditorHits();
            panelX = -2000f;
            panelY = -2000f;
            panelH = 0f;
            renderTooltip(c, screenW, screenH, mouseX, mouseY);
            return;
        }

        float wanted = desiredHeight();
        panelH += (wanted - panelH) * Math.min(1f, dt * 14f);

        c.rect(0, 0, screenW, screenH, Theme.scaleAlpha(Theme.BACKDROP, anim));

        panelX = Math.round((screenW - PANEL_W) / 2f);
        panelY = Math.round((screenH - panelH) / 2f);
        float slide = (1f - anim) * 10f;
        float px = panelX;
        float py = panelY + slide;

        c.roundRect(px, py + 4, PANEL_W, panelH, 14f, Theme.scaleAlpha(Theme.SHADOW, 1.4f * anim));
        c.roundRect(px - 6, py + 8, PANEL_W + 12, panelH, 22f, Theme.scaleAlpha(Theme.SHADOW, 0.5f * anim));
        c.roundRect(px, py, PANEL_W, panelH, 14f, Theme.scaleAlpha(Theme.PANEL, anim));

        renderRail(c, px, py, mouseX, mouseY, anim, dt);
        renderContent(c, px, py, mouseX, mouseY, anim, dt);
        renderTooltip(c, screenW, screenH, mouseX, mouseY);
    }

    private void addEditorHits() {
        float[] reset = HudEditor.resetHit();
        if (reset != null) {
            hits.add(new Hit(reset[0], reset[1], reset[2], reset[3], null, HudLayout::resetAll));
        }
        float[] done = HudEditor.doneHit();
        if (done != null) {
            hits.add(new Hit(done[0], done[1], done[2], done[3], null, () -> setHudEditor(false)));
        }
    }

    private void tooltip(String title, String body, String foot) {
        tipTitle = title;
        tipBody = body;
        tipFoot = foot;
    }

    private void renderTooltip(Canvas c, int screenW, int screenH, double mx, double my) {
        if (tipTitle == null) {
            return;
        }
        float pad = 7f;
        float maxW = 196f;
        float w = c.textWidth(tipTitle, 7.2f, true);
        if (tipBody != null) {
            w = Math.max(w, c.textWidth(tipBody, 6.2f, false));
        }
        if (tipFoot != null) {
            w = Math.max(w, c.textWidth(tipFoot, 6f, false));
        }
        w = Math.min(maxW, w + pad * 2);
        float h = pad * 2 + c.textHeight(7.2f);
        if (tipBody != null) {
            h += 2f + c.textHeight(6.2f);
        }
        if (tipFoot != null) {
            h += 4f + c.textHeight(6f);
        }
        float x = (float) mx + 13f;
        float y = (float) my + 15f;
        if (x + w > screenW - 4f) {
            x = (float) mx - w - 11f;
        }
        if (y + h > screenH - 4f) {
            y = (float) my - h - 11f;
        }
        x = Math.max(4f, x);
        y = Math.max(4f, y);
        c.roundRect(x, y + 2, w, h, 7f, 0x66000000);
        c.roundRect(x, y, w, h, 7f, 0xFF2B3040);
        c.roundRect(x + 1, y + 1, w - 2, h - 2, 6.5f, 0xF60B0D12);
        float textY = y + pad - 1f;
        c.text(c.fit(tipTitle, w - pad * 2, 7.2f, true), x + pad, textY, 7.2f, true, Theme.TEXT);
        if (tipBody != null) {
            textY += c.textHeight(7.2f) + 2f;
            c.text(c.fit(tipBody, w - pad * 2, 6.2f, false), x + pad, textY, 6.2f, false, Theme.TEXT_DIM);
        }
        if (tipFoot != null) {
            textY += c.textHeight(6.2f) + 4f;
            c.text(c.fit(tipFoot, w - pad * 2, 6f, false), x + pad, textY, 6f, false, Theme.ACCENT);
        }
    }

    private void renderRail(Canvas c, float px, float py, double mx, double my, float anim, float dt) {
        float rx = px + RAIL_PAD;
        float ry = py + RAIL_PAD;
        float rw = RAIL_W;
        float rh = panelH - RAIL_PAD * 2;
        c.roundRect(rx, ry, rw, rh, 11f, Theme.scaleAlpha(Theme.PANEL_RAIL, anim));

        Draw.gradientChip(c, rx + 10, ry + 12, 22, 7);
        c.text("V", rx + 10 + (22 - c.textWidth("V", 12.5f, true)) / 2f,
                ry + 12 + (22 - c.textHeight(12.5f)) / 2f - 0.5f, 12.5f, true, 0xFFFFFFFF);
        c.text("VIBECODE", rx + 38, ry + 11, 9f, true, Theme.scaleAlpha(Theme.TEXT, anim));
        c.text("1.21.11", rx + 38, ry + 23.5f, 6.2f, false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

        Draw.divider(c, rx + 10, ry + 43, rw - 20, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));

        float navY = ry + 51;
        for (Category cat : Category.values()) {
            float nx = rx + 7;
            float nw = rw - 14;
            float nh = 27;
            boolean active = category == cat && settingsModule == null
                    && !appearance && !profiles && !keybinds && !waypointsPage && !hudEditor;
            float hov = animate("nav:" + cat.name(), inside(mx, my, nx, navY, nw, nh), dt);
            if (active) {
                c.roundRect(nx, navY, nw, nh, 8f, Theme.scaleAlpha(Theme.ACCENT_SOFT, anim));
                c.roundRect(nx + 1, navY + 8, 2.2f, nh - 16, 1.1f, Theme.scaleAlpha(Theme.ACCENT, anim));
            } else if (hov > 0.01f) {
                c.roundRect(nx, navY, nw, nh, 8f, Theme.scaleAlpha(Theme.CARD_HOVER, anim * hov));
            }
            int iconColor = active ? Theme.ACCENT : Theme.lerp(Theme.TEXT_MUTED, Theme.TEXT_DIM, hov);
            int textColor = active ? Theme.TEXT : Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, hov);
            c.icon(cat.icon, nx + 11, navY + (nh - 10.5f) / 2f, 10.5f, Theme.scaleAlpha(iconColor, anim));
            c.text(cat.label, nx + 28, navY + (nh - c.textHeight(8f)) / 2f, 8f, active,
                    Theme.scaleAlpha(textColor, anim));
            if (!active) {
                c.textRight(String.valueOf(ModuleManager.byCategory(cat).size()), nx + nw - 9,
                        navY + (nh - c.textHeight(6.5f)) / 2f, 6.5f, false,
                        Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
            }
            hits.add(new Hit(nx, navY, nw, nh, null, () -> {
                category = cat;
                settingsModule = null;
                starredOnly = false;
                waypointsPage = false;
                searchFocused = false;
                search = "";
                scroll = 0;
            }));
            navY += nh + 3;
        }

        float cardY = ry + rh - 32;
        c.roundRect(rx + 8, cardY, rw - 16, 25, 8f, Theme.scaleAlpha(0xFF12151C, anim));
        c.icon(Icons.SPARKLE, rx + 16, cardY + 7.5f, 10f, Theme.scaleAlpha(Theme.ACCENT, anim));
        c.text("Active", rx + 30, cardY + (25 - c.textHeight(6.4f)) / 2f, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        c.textRight(String.valueOf(ModuleManager.enabledCount()), rx + rw - 16,
                cardY + (25 - c.textHeight(7.6f)) / 2f, 7.6f, true, Theme.scaleAlpha(Theme.TEXT, anim));
    }

    private void renderContent(Canvas c, float px, float py, double mx, double my, float anim, float dt) {
        float cx = px + CONTENT_X;
        if (keybinds) {
            renderKeybinds(c, cx, py, mx, my, anim, dt);
            return;
        }
        if (waypointsPage) {
            renderWaypoints(c, cx, py, mx, my, anim, dt);
            return;
        }
        if (profiles) {
            renderProfiles(c, cx, py, mx, my, anim, dt);
            return;
        }
        if (appearance) {
            renderAppearance(c, cx, py, mx, my, anim, dt);
            return;
        }
        if (settingsModule != null) {
            renderSettings(c, cx, py, mx, my, anim, dt);
            return;
        }

        List<Module> modules = visibleModules();
        boolean searching = !search.isEmpty() || searchFocused;
        String title = searching ? "Search" : starredOnly ? "Starred" : category.label;
        // keep the heading clear of the header buttons, however long the label is
        float headW = CONTENT_W - 250f;
        c.text(c.fit(title, headW, 12f, true), cx, py + 15, 12f, true, Theme.scaleAlpha(Theme.TEXT, anim));
        String subtitle = modules.size() + (modules.size() == 1 ? " module" : " modules");
        if (!searching) {
            long on = modules.stream().filter(Module::isEnabled).count();
            subtitle += "   \u00b7   " + on + " enabled";
        }
        c.text(c.fit(subtitle, headW, 6.4f, false), cx, py + 30, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

        searchX = px + PANEL_W - 16 - 132 - 26;
        searchY = py + 13;
        searchW = 132;
        searchH = 22;
        c.roundRect(searchX, searchY, searchW, searchH, 8f,
                Theme.scaleAlpha(searchFocused ? Theme.INPUT_HOVER : Theme.INPUT, anim));
        c.icon(Icons.SEARCH, searchX + 8, searchY + (searchH - 9f) / 2f, 9f,
                Theme.scaleAlpha(searchFocused ? Theme.ACCENT : Theme.TEXT_MUTED, anim));
        float textY = searchY + (searchH - c.textHeight(7.4f)) / 2f;
        c.text(search.isEmpty() ? "Search" : c.fit(search, searchW - 34, 7.4f, false), searchX + 22, textY, 7.4f,
                false, Theme.scaleAlpha(search.isEmpty() ? Theme.TEXT_MUTED : Theme.TEXT, anim));
        if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
            c.rect(searchX + 22 + c.textWidth(search, 7.4f, false) + 1, searchY + 6, 1f, searchH - 12,
                    Theme.scaleAlpha(Theme.ACCENT, anim));
        }
        hits.add(new Hit(searchX, searchY, searchW - 26, searchH, null, () -> searchFocused = true));

        float closeSize = 22;
        float closeX = px + PANEL_W - 16 - closeSize;
        float ch = animate("close", inside(mx, my, closeX, searchY, closeSize, closeSize), dt);
        c.roundRect(closeX, searchY, closeSize, closeSize, 8f,
                Theme.scaleAlpha(Theme.lerp(Theme.INPUT, 0xFF2A1B22, ch), anim));
        c.icon(Icons.CLOSE, closeX + 6.5f, searchY + 6.5f, 9f,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.RED, ch), anim));
        hits.add(new Hit(closeX, searchY, closeSize, closeSize, null, this::close));

        float iconBtn = 22f;
        float starX = searchX - 6f - iconBtn;
        headerButton(c, starX, searchY, iconBtn, Icons.STAR, starredOnly, "starred", mx, my, anim, dt,
                () -> starredOnly = !starredOnly);
        if (inside(mx, my, starX, searchY, iconBtn, iconBtn)) {
            tooltip(starredOnly ? "Showing starred" : "Show starred only",
                    "Star a module from its settings page", "Right-click any card to open settings");
        }
        float paletteX = starX - 6f - iconBtn;
        headerButton(c, paletteX, searchY, iconBtn, Icons.LAYERS, false, "appearance", mx, my, anim, dt,
                () -> appearance = true);
        if (inside(mx, my, paletteX, searchY, iconBtn, iconBtn)) {
            tooltip("Appearance", "Accent theme, HUD opacity, notifications", "Saved automatically");
        }
        if (category == Category.HUD) {
            float dragX = paletteX - 6f - iconBtn;
            headerButton(c, dragX, searchY, iconBtn, Icons.DRAG, hudEditor, "hudedit", mx, my, anim, dt,
                    () -> setHudEditor(!hudEditor));
            if (inside(mx, my, dragX, searchY, iconBtn, iconBtn)) {
                tooltip("HUD Editor", "Drag any element where you want it", "Positions save automatically");
            }
        }

        float gridTop = py + GRID_TOP;
        float gridHeight = panelH - GRID_TOP - FOOTER_H - 3;
        c.pushClip(cx - 2, gridTop, CONTENT_W + 4, gridHeight);
        float cardW = (CONTENT_W - CARD_GAP) / 2f;
        float contentHeight = (float) Math.ceil(modules.size() / 2f) * (CARD_H + CARD_GAP) - CARD_GAP;
        float maxScroll = Math.max(0, contentHeight - gridHeight);
        scroll = Math.min(scroll, maxScroll);
        if (modules.isEmpty()) {
            c.icon(starredOnly ? Icons.STAR : Icons.SEARCH, cx + CONTENT_W / 2f - 9, gridTop + 30, 18,
                    Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
            c.textCentered(starredOnly ? "Nothing starred yet" : "No modules found",
                    cx + CONTENT_W / 2f, gridTop + 54, 8f, true, Theme.scaleAlpha(Theme.TEXT_DIM, anim));
            c.textCentered(starredOnly ? "Right-click a card, then tap the star" : "Try a different search",
                    cx + CONTENT_W / 2f, gridTop + 66, 6.5f, false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        }
        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            float cardX = cx + (i % 2) * (cardW + CARD_GAP);
            float cardY = gridTop + (i / 2) * (CARD_H + CARD_GAP) - scroll;
            if (cardY + CARD_H < gridTop - 2 || cardY > gridTop + gridHeight + 2) {
                continue;
            }
            renderCard(c, module, cardX, cardY, cardW, mx, my, anim, dt);
        }
        c.popClip();

        if (maxScroll > 0.5f) {
            float trackX = cx + CONTENT_W + 2f;
            float trackH = gridHeight;
            float thumbH = Math.max(18f, trackH * (trackH / (trackH + maxScroll)));
            float thumbY = gridTop + (trackH - thumbH) * (scroll / maxScroll);
            c.roundRect(trackX, gridTop, 2f, trackH, 1f, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
            c.roundRect(trackX, thumbY, 2f, thumbH, 1f, Theme.scaleAlpha(Theme.STROKE, anim));
        }

        float footerY = py + panelH - 26;
        Draw.divider(c, cx, footerY - 7, CONTENT_W, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
        c.icon(Icons.KEYBOARD, cx, footerY, 7.5f, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        c.text("RightShift", cx + 11, footerY + 0.3f, 6.4f, false, Theme.scaleAlpha(Theme.TEXT_DIM, anim));
        c.text("to toggle menu", cx + 11 + c.textWidth("RightShift", 6.4f, false) + 4, footerY + 0.3f, 6.4f,
                false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        float keysW = 52f;
        float keysX = cx + CONTENT_W - keysW;
        float keysY = footerY - 3f;
        boolean keysHover = inside(mx, my, keysX, keysY, keysW, 20);
        float keysGlow = animate("footerkeys", keysHover, dt);
        c.roundRect(keysX, keysY, keysW, 20, 7f,
                Theme.scaleAlpha(Theme.lerp(Theme.STROKE_SOFT, Theme.STROKE, keysGlow), anim));
        c.roundRect(keysX, keysY, keysW, 20, 7f,
                Theme.scaleAlpha(Theme.lerp(Theme.INPUT, Theme.CARD_HOVER, keysGlow), anim));
        c.icon(Icons.KEYBOARD, keysX + 7, keysY + 6, 8f,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_MUTED, Theme.ACCENT, keysGlow), anim));
        c.text("Keys", keysX + 19, keysY + (20 - c.textHeight(6.4f)) / 2f, 6.4f, true,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, keysGlow), anim));
        hits.add(new Hit(keysX, keysY, keysW, 20, null, this::openKeybinds));
        if (keysHover) {
            tooltip("Keybinds", "Rebind any module from one list", "Click the module, then press a key");
        }
        float fieldsW = 48f;
        float fieldsX = keysX - 4 - fieldsW;
        boolean fieldsHover = inside(mx, my, fieldsX, keysY, fieldsW, 20);
        float fieldsGlow = animate("footerways", fieldsHover, dt);
        c.roundRect(fieldsX, keysY, fieldsW, 20, 7f,
                Theme.scaleAlpha(Theme.lerp(Theme.STROKE_SOFT, Theme.STROKE, fieldsGlow), anim));
        c.roundRect(fieldsX, keysY, fieldsW, 20, 7f,
                Theme.scaleAlpha(Theme.lerp(Theme.INPUT, Theme.CARD_HOVER, fieldsGlow), anim));
        c.icon(Icons.MAP_PIN, fieldsX + 7, keysY + 6, 8f,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_MUTED, Theme.ACCENT, fieldsGlow), anim));
        c.text("Places", fieldsX + 19, keysY + (20 - c.textHeight(6.4f)) / 2f, 6.4f, true,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, fieldsGlow), anim));
        hits.add(new Hit(fieldsX, keysY, fieldsW, 20, null, this::openWaypoints));
        if (fieldsHover) {
            tooltip("Waypoints", "Saved places, shared in chat", "Add one, click a row to copy");
        }
        c.textRight("Right-click for settings", fieldsX - 8, footerY + 0.3f, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
    }

    /** One list for every keybind: click a row, press a key, saved instantly. */
    private void renderKeybinds(Canvas c, float cx, float cy, double mx, double my, float anim, float dt) {
        float backX = cx;
        float backY = cy + 13;
        float bh = animate("kbback", inside(mx, my, backX, backY, 22, 22), dt);
        c.roundRect(backX, backY, 22, 22, 8f,
                Theme.scaleAlpha(Theme.lerp(Theme.INPUT, Theme.CARD_HOVER, bh), anim));
        c.icon(Icons.CHEVRON_LEFT, backX + 6f, backY + 5.5f, 11f,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, bh), anim));
        hits.add(new Hit(backX, backY, 22, 22, null, () -> {
            keybinds = false;
            listeningModule = null;
        }));

        c.icon(Icons.KEYBOARD, backX + 32, cy + 9.5f, 15f, Theme.scaleAlpha(Theme.ACCENT, anim));
        c.text("Keybinds", backX + 53, cy + 10, 11.5f, true, Theme.scaleAlpha(Theme.TEXT, anim));
        c.text(c.fit("Click a module, then press its new key", CONTENT_W - 60, 6.4f, false),
                backX + 53, cy + 25, 6.4f, false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

        List<Module> modules = new ArrayList<>(ModuleManager.all());
        modules.sort(Comparator.comparing(Module::name, String.CASE_INSENSITIVE_ORDER));

        float listTop = cy + 58f;
        float listH = panelH - 58f - 32f;
        float rowH = 29f;
        float rowGap = 4f;
        float contentH = Math.max(0f, modules.size() * (rowH + rowGap) - rowGap);
        float maxScroll = Math.max(0f, contentH - listH);
        scroll = Math.min(scroll, maxScroll);
        c.pushClip(cx - 2, listTop, CONTENT_W + 4, listH);
        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            float rowY = listTop + i * (rowH + rowGap) - scroll;
            if (rowY + rowH < listTop - 2 || rowY > listTop + listH + 2) {
                continue;
            }
            boolean hovered = inside(mx, my, cx, rowY, CONTENT_W, rowH);
            boolean listening = listeningModule == module;
            float hov = animate("kb:" + module.id(), hovered || listening, dt);
            c.roundRect(cx, rowY, CONTENT_W, rowH, 9f, Theme.scaleAlpha(
                    listening ? Theme.ACCENT_OUTLINE : Theme.lerp(Theme.STROKE_SOFT, Theme.STROKE, hov), anim));
            c.roundRect(cx + 1, rowY + 1, CONTENT_W - 2, rowH - 2, 8.5f,
                    Theme.scaleAlpha(Theme.lerp(Theme.CARD, Theme.CARD_HOVER, hov), anim));
            if (listening) {
                c.roundRect(cx + 1, rowY + 1, CONTENT_W - 2, rowH - 2, 8.5f,
                        Theme.scaleAlpha(Theme.ACCENT_SOFT, anim));
            }
            c.roundRect(cx + 9, rowY + (rowH - 19) / 2f, 19, 19, 6f,
                    Theme.scaleAlpha(Theme.lerp(0xFF1B1F28, Theme.ACCENT_SOFT, hov * 0.8f), anim));
            c.icon(module.icon(), cx + 12.5f, rowY + (rowH - 12f) / 2f, 12f,
                    Theme.scaleAlpha(Theme.lerp(Theme.TEXT_MUTED, Theme.ACCENT, hov), anim));
            c.text(c.fit(module.name(), CONTENT_W - 150, 7.6f, true), cx + 36f, rowY + 4.5f, 7.6f, true,
                    Theme.scaleAlpha(Theme.TEXT, anim));
            c.text(module.category().label.toUpperCase(java.util.Locale.ROOT), cx + 36f, rowY + 15.5f, 5.6f,
                    false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

            boolean bound = module.key() != Module.UNBOUND;
            float keyW = 76f;
            float keyX = cx + CONTENT_W - keyW - 8f;
            float keyY = rowY + (rowH - 19) / 2f;
            boolean keyHover = inside(mx, my, keyX, keyY, keyW, 19);
            c.roundRect(keyX, keyY, keyW, 19, 8f, Theme.scaleAlpha(listening ? Theme.ACCENT_OUTLINE
                    : Theme.lerp(Theme.STROKE_SOFT, Theme.STROKE, keyHover ? 1f : 0f), anim));
            c.roundRect(keyX, keyY, keyW, 19, 8f, Theme.scaleAlpha(listening ? Theme.ACCENT_SOFT
                    : Theme.lerp(Theme.INPUT, Theme.INPUT_HOVER, keyHover ? 1f : 0f), anim));
            c.icon(Icons.KEYBOARD, keyX + 8, keyY + 5.5f, 8f, Theme.scaleAlpha(listening ? Theme.ACCENT
                    : bound ? Theme.TEXT_DIM : Theme.TEXT_MUTED, anim));
            String label = listening ? "Press a key" : Keys.name(module.key());
            c.text(c.fit(label, keyW - 24, 6.6f, true), keyX + 20, keyY + (19 - c.textHeight(6.6f)) / 2f,
                    6.6f, true, Theme.scaleAlpha(listening ? Theme.TEXT : bound ? Theme.TEXT : Theme.TEXT_MUTED,
                            anim));

            if (bound && !listening) {
                float clearX = keyX - 20f;
                float clearY = rowY + (rowH - 16f) / 2f;
                boolean clearHover = inside(mx, my, clearX, clearY, 16, 16);
                float clearGlow = animate("kbx:" + module.id(), clearHover, dt);
                c.icon(Icons.CLOSE, clearX + 4f, clearY + 4f, 8f,
                        Theme.scaleAlpha(Theme.lerp(Theme.TEXT_MUTED, Theme.RED, clearGlow), anim));
                hits.add(new Hit(clearX, clearY, 16, 16, null, () -> {
                    module.setKey(Module.UNBOUND);
                    listeningModule = null;
                }));
                if (clearHover) {
                    tooltip("Clear " + module.name(), "Removes this keybind",
                            "Click the key pill to set a new one");
                }
            }
            hits.add(new Hit(keyX, keyY, keyW, 19, null, () -> {
                listeningModule = module;
                listeningSetting = null;
            }));
            hits.add(new Hit(cx, rowY, CONTENT_W - keyW - 34f, rowH, null, () -> {
                listeningModule = module;
                listeningSetting = null;
            }));
            if (hovered && listeningModule != module) {
                tooltip(module.name(), module.description(), "Click, then press its new key");
            }
        }
        c.popClip();
        if (maxScroll > 0.5f) {
            float trackX = cx + CONTENT_W + 2f;
            float thumbH = Math.max(18f, listH * (listH / (listH + maxScroll)));
            float thumbY = listTop + (listH - thumbH) * (scroll / maxScroll);
            c.roundRect(trackX, listTop, 2f, listH, 1f, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
            c.roundRect(trackX, thumbY, 2f, thumbH, 1f, Theme.scaleAlpha(Theme.STROKE, anim));
        }

        int bound = 0;
        for (Module module : ModuleManager.all()) {
            if (module.key() != Module.UNBOUND) {
                bound++;
            }
        }
        float footerY = cy + panelH - 26f;
        Draw.divider(c, cx, footerY - 7, CONTENT_W, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
        c.icon(Icons.KEYBOARD, cx, footerY, 7.5f, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        c.text(bound + " of " + ModuleManager.all().size() + " modules bound", cx + 11, footerY + 0.3f, 6.4f,
                false, Theme.scaleAlpha(Theme.TEXT_DIM, anim));
        c.textRight("Esc clears a bind", cx + CONTENT_W, footerY + 0.3f, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
    }

    private void renderWaypoints(Canvas c, float cx, float cy, double mx, double my, float anim, float dt) {
        c.text("WAYPOINTS", cx, cy + 17, 9.5f, true, Theme.scaleAlpha(Theme.TEXT, anim));
        c.text("Saved places, copies on click", cx, cy + 31, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        Waypoints.Pos here = Waypoints.position();
        String coords = here == null
                ? "--"
                : Math.round(here.x()) + ", " + Math.round(here.y()) + ", " + Math.round(here.z());
        c.textRight(coords, cx + CONTENT_W, cy + 18, 7f, true, Theme.scaleAlpha(Theme.TEXT_DIM, anim));

        float inputY = cy + 45f;
        float addW = 64f;
        float inputW = CONTENT_W - addW - 6f;
        boolean inputHover = inside(mx, my, cx, inputY, inputW, 24);
        float glow = animate("wpinput", inputHover, dt);
        c.roundRect(cx, inputY, inputW, 24, 7f, Theme.scaleAlpha(waypointFocused
                ? Theme.ACCENT
                : Theme.lerp(Theme.STROKE_SOFT, Theme.STROKE, glow), anim));
        c.roundRect(cx + 1, inputY + 1, inputW - 2, 22, 6f, Theme.scaleAlpha(Theme.INPUT, anim));
        c.icon(Icons.PLUS, cx + 8, inputY + 8, 8f, Theme.scaleAlpha(Theme.ACCENT, anim));
        String shown = waypointName.isEmpty() ? "Name this spot" : waypointName;
        int nameColor = waypointFocused ? Theme.TEXT : (waypointName.isEmpty() ? Theme.TEXT_MUTED : Theme.TEXT_DIM);
        c.text(c.fit(shown, inputW - 40f, 7f, false), cx + 21, inputY + (24 - c.textHeight(7f)) / 2f, 7f,
                false, Theme.scaleAlpha(nameColor, anim));
        if (waypointFocused && (System.currentTimeMillis() / 500L) % 2 == 0) {
            float caretX = Math.min(cx + inputW - 10f, cx + 21 + c.textWidth(waypointName, 7f, false) + 1.5f);
            c.roundRect(caretX, inputY + 7, 1.2f, 10, 0.6f, Theme.scaleAlpha(Theme.ACCENT, anim));
        }
        hits.add(new Hit(cx, inputY, inputW, 24, null, () -> waypointFocused = true));

        float addX = cx + inputW + 6f;
        boolean addHover = inside(mx, my, addX, inputY, addW, 24);
        float addGlow = animate("wpadd", addHover, dt);
        c.roundRect(addX, inputY, addW, 24, 7f, Theme.scaleAlpha(Theme.lerp(Theme.ACCENT,
                Theme.TEXT, addGlow * 0.16f), anim));
        c.icon(Icons.PLUS, addX + 8, inputY + 8, 8f, Theme.scaleAlpha(0xFFFFFFFF, anim));
        c.text("Add here", addX + 20, inputY + (24 - c.textHeight(6.6f)) / 2f, 6.6f, true,
                Theme.scaleAlpha(0xFFFFFFFF, anim));
        hits.add(new Hit(addX, inputY, addW, 24, null, this::addWaypoint));
        if (addHover) {
            tooltip("Add waypoint", "Stores your current position", "A name is optional; Enter submits");
        }

        float listTop = cy + 78f;
        float footerY = cy + panelH - 26f;
        float listH = Math.max(24f, footerY - 9f - listTop);
        List<Waypoints.Point> points = Waypoints.sorted();
        float total = points.size() * 29f - 4f;
        float maxScroll = Math.max(0f, total - listH);
        if (scroll > maxScroll) {
            scroll = maxScroll;
        }
        if (points.isEmpty()) {
            c.text("No saved places yet", cx, listTop + listH / 2f - 12f, 8f, true,
                    Theme.scaleAlpha(Theme.TEXT_DIM, anim));
            c.text(here != null ? "Type a name, then press Add here" : "Join a world to start saving places", cx,
                    listTop + listH / 2f + 2f, 6.6f, false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        } else {
            c.pushClip(cx - 2, listTop, CONTENT_W + 6, listH);
            float rowY = listTop - scroll;
            for (Waypoints.Point point : points) {
                if (rowY + 25 > listTop - 1 && rowY < listTop + listH + 1) {
                    renderWaypointRow(c, cx, rowY, point, mx, my, anim, dt, here, here != null);
                }
                rowY += 29f;
            }
            c.popClip();
            if (maxScroll > 0.5f) {
                float thumbH = Math.max(18f, listH * (listH / total));
                float thumbY = listTop + (listH - thumbH) * (scroll / maxScroll);
                c.roundRect(cx + CONTENT_W + 2f, listTop, 2f, listH, 1f,
                        Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
                c.roundRect(cx + CONTENT_W + 2f, thumbY, 2f, thumbH, 1f,
                        Theme.scaleAlpha(Theme.STROKE, anim));
            }
        }

        Draw.divider(c, cx, footerY - 7, CONTENT_W, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
        c.icon(Icons.MAP_PIN, cx, footerY, 7.5f, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        c.text(points.size() + " saved  ·  " + flashText("click a row to copy"), cx + 11, footerY + 0.3f, 6.4f,
                false, Theme.scaleAlpha(Theme.TEXT_DIM, anim));
        c.textRight("Stored in the config", cx + CONTENT_W, footerY + 0.3f, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
    }

    private void renderWaypointRow(Canvas c, float cx, float rowY, Waypoints.Point point, double mx, double my,
                                   float anim, float dt, Waypoints.Pos here, boolean editable) {
        float rowW = CONTENT_W;
        float rowH = 25f;
        boolean hovered = inside(mx, my, cx, rowY, rowW, rowH);
        float hov = animate("wprow:" + point.name(), hovered, dt);
        c.roundRect(cx, rowY, rowW, rowH, 7f,
                Theme.scaleAlpha(hovered ? Theme.CARD_HOVER : Theme.CARD, anim));
        c.icon(Icons.MAP_PIN, cx + 8, rowY + (rowH - 8.5f) / 2f, 8.5f,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_MUTED, Theme.ACCENT, hov), anim));
        float nameW = Math.min(128f, c.textWidth(point.name(), 7.4f, true));
        c.text(c.fit(point.name(), 128f, 7.4f, true), cx + 21, rowY + (rowH - c.textHeight(7.4f)) / 2f, 7.4f, true,
                Theme.scaleAlpha(Theme.TEXT, anim));
        String coords = Math.round(point.x()) + " " + Math.round(point.y()) + " " + Math.round(point.z());
        c.text(coords, cx + 31f + nameW, rowY + (rowH - c.textHeight(6.2f)) / 2f, 6.2f, false,
                Theme.scaleAlpha(Theme.TEXT_DIM, anim));
        String tail;
        if (here == null) {
            tail = "--";
        } else if (!point.dimension().equals(here.dimension())) {
            tail = "other world";
        } else {
            tail = Waypoints.distanceText(point.distanceTo(here));
        }
        float removeW = editable ? 20f : 0f;
        c.textRight(tail, cx + rowW - 10f - removeW,
                rowY + (rowH - c.textHeight(6.2f)) / 2f, 6.2f, false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        hits.add(new Hit(cx, rowY, rowW - (editable ? removeW + 4f : 0f), rowH, null,
                () -> copyWaypoint(point)));
        if (editable) {
            float bx = cx + rowW - removeW - 2f;
            boolean removeHover = inside(mx, my, bx, rowY + 4f, 16f, 17f);
            c.roundRect(bx, rowY + 4f, 16f, 17f, 5f,
                    Theme.scaleAlpha(removeHover ? 0xFF2A1A1E : Theme.INPUT, anim));
            c.icon(Icons.CLOSE, bx + 4.5f, rowY + (rowH - 7f) / 2f, 7f,
                    Theme.scaleAlpha(removeHover ? Theme.RED : Theme.TEXT_MUTED, anim));
            hits.add(new Hit(bx, rowY + 4f, 16f, 17f, null, () -> Waypoints.remove(point.name())));
        }
        if (hovered) {
            tooltip(point.name(), coords + " · " + point.dimension(), "Click to copy a shareable line");
        }
    }

    private void addWaypoint() {
        Waypoints.Pos here = Waypoints.position();
        if (here == null) {
            flash("Join a world to save places");
            return;
        }
        String name = waypointName.trim().isEmpty() ? "Place " + (Waypoints.count() + 1) : waypointName.trim();
        if (Waypoints.add(name, here)) {
            flash("Saved " + Waypoints.clean(name));
            waypointName = "";
            waypointFocused = false;
        } else {
            flash("Name needs a letter or number");
        }
    }

    private void copyWaypoint(Waypoints.Point point) {
        Waypoints.copy(Waypoints.share(point));
        flash("Copied " + point.name());
    }

    private void renderCard(Canvas c, Module module, float x, float y, float w, double mx, double my,
                            float anim, float dt) {
        boolean hovered = inside(mx, my, x, y, w, CARD_H);
        float hov = animate("card:" + module.id(), hovered, dt);
        boolean on = module.isEnabled();

        int bg = Theme.lerp(Theme.CARD, Theme.CARD_HOVER, hov);
        if (on) {
            bg = Theme.lerp(Theme.CARD_ACTIVE_BG, Theme.lerp(Theme.CARD_ACTIVE_BG, Theme.CARD_HOVER, hov), 1f);
        }
        c.roundRect(x, y, w, CARD_H, 10f, Theme.scaleAlpha(bg, anim));
        int border = on ? Theme.ACCENT_OUTLINE : Theme.lerp(Theme.STROKE_SOFT, Theme.STROKE, hov);
        c.roundRect(x, y, w, CARD_H, 10f, Theme.scaleAlpha(border, anim));
        c.roundRect(x + 1, y + 1, w - 2, CARD_H - 2, 9.5f, Theme.scaleAlpha(bg, anim));

        if (on) {
            c.roundRectGradient(x + 9, y + 9, 26, 26, 8f, Theme.scaleAlpha(Theme.GRAD_TOP, anim),
                    Theme.scaleAlpha(Theme.GRAD_BOTTOM, anim));
        } else {
            c.roundRect(x + 9, y + 9, 26, 26, 8f, Theme.scaleAlpha(0xFF1B1F28, anim));
        }
        c.icon(module.icon(), x + 9 + (26 - 16f) / 2f, y + 9 + (26 - 16f) / 2f, 16f,
                Theme.scaleAlpha(on ? 0xFFFFFFFF : Theme.lerp(Theme.TEXT_MUTED, Theme.TEXT_DIM, hov), anim));

        float textX = x + 42;
        float toggleW = 24;
        float toggleX = x + w - toggleW - 10;
        float textW = toggleX - textX - 8;
        String fittedName = c.fit(module.name(), textW, 8.2f, true);
        String fittedDesc = c.fit(module.description(), textW, 6.4f, false);
        boolean clipped = !fittedName.equals(module.name()) || !fittedDesc.equals(module.description());
        c.text(fittedName, textX, y + 9.5f, 8.2f, true,
                Theme.scaleAlpha(on ? Theme.TEXT : Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, hov), anim));
        c.text(fittedDesc, textX, y + 22.5f, 6.4f, false,
                Theme.scaleAlpha(on ? 0xFFA99BC9 : Theme.TEXT_MUTED, anim));

        Draw.toggle(c, toggleX, y + (CARD_H - 13) / 2f, toggleW, 13, animate("toggle:" + module.id(), on, dt));

        if (module.hasSettings() && hov > 0.02f) {
            c.icon(Icons.GEAR, toggleX - 12, y + (CARD_H - 9f) / 2f, 9f,
                    Theme.scaleAlpha(Theme.TEXT_DIM, anim * hov));
        }

        // gear hit first so it wins over the card-wide toggle hit
        if (module.hasSettings()) {
            hits.add(new Hit(toggleX - 16, y + 11, 14, 14, null, () -> {
                settingsModule = module;
                scroll = 0;
            }));
        }
        hits.add(new Hit(x, y, w, CARD_H, null, module::toggle, 0));
        if (module.hasSettings()) {
            hits.add(new Hit(x, y, w, CARD_H, null, () -> {
                settingsModule = module;
                scroll = 0;
            }, 2));
        }

        if (hovered && clipped) {
            tooltip(module.name(), module.description(),
                    module.hasSettings() ? "Left-click toggles | right-click settings" : "Left-click toggles");
        } else if (module.hasSettings() && inside(mx, my, toggleX - 16, y + 11, 14, 14)) {
            tooltip("Settings", module.name() + " options", "Opens the settings page");
        }
    }

    /** Accent picker plus the few client-wide look-and-feel options. */
    private void renderAppearance(Canvas c, float cx, float cy, double mx, double my, float anim, float dt) {
        float backX = cx;
        float backY = cy + 13;
        float bh = animate("appback", inside(mx, my, backX, backY, 22, 22), dt);
        c.roundRect(backX, backY, 22, 22, 8f,
                Theme.scaleAlpha(Theme.lerp(Theme.INPUT, Theme.CARD_HOVER, bh), anim));
        c.icon(Icons.CHEVRON_LEFT, backX + 6f, backY + 5.5f, 11f,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, bh), anim));
        hits.add(new Hit(backX, backY, 22, 22, null, () -> appearance = false));

        c.icon(Icons.LAYERS, backX + 32, cy + 9.5f, 15f, Theme.scaleAlpha(Theme.ACCENT, anim));
        c.text("Appearance", backX + 53, cy + 10, 11.5f, true, Theme.scaleAlpha(Theme.TEXT, anim));
        c.text("Theme, HUD opacity, HUD scale and notifications", backX + 53, cy + 25, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

        float labelY = cy + 50;
        c.text("Accent theme", cx, labelY, 7.2f, true, Theme.scaleAlpha(Theme.TEXT_DIM, anim));
        c.textRight(Theme.paletteName(Theme.paletteIndex()), cx + CONTENT_W, labelY + 0.8f, 6.6f, false,
                Theme.scaleAlpha(Theme.ACCENT, anim));

        float gap = 7f;
        float sw = (CONTENT_W - gap * 5f) / 6f;
        float sh = 30f;
        float sy = labelY + 12f;
        for (int i = 0; i < Theme.paletteCount(); i++) {
            float sx = cx + i * (sw + gap);
            boolean selected = Theme.paletteIndex() == i;
            float hov = animate("pal:" + i, inside(mx, my, sx, sy, sw, sh), dt);
            if (selected) {
                c.roundRect(sx - 1.6f, sy - 1.6f, sw + 3.2f, sh + 3.2f, 10.5f,
                        Theme.scaleAlpha(Theme.ACCENT, anim));
            }
            c.roundRectGradient(sx, sy, sw, sh, 9f, Theme.scaleAlpha(Theme.paletteTop(i), anim),
                    Theme.scaleAlpha(Theme.paletteBottom(i), anim));
            if (hov > 0.02f) {
                c.roundRect(sx, sy, sw, sh, 9f, Theme.scaleAlpha(0xFFFFFFFF, 0.10f * hov * anim));
            }
            if (selected) {
                c.icon(Icons.CHECK, sx + sw / 2f - 5f, sy + sh / 2f - 5f, 10f,
                        Theme.scaleAlpha(0xFFFFFFFF, anim));
            }
            int index = i;
            hits.add(new Hit(sx, sy, sw, sh, null, () -> {
                Theme.setPalette(index);
                ModuleManager.saveSoon();
            }));
            if (hov > 0.4f) {
                tooltip(Theme.paletteName(i), selected ? "Current accent theme" : "Click to apply this theme",
                        "Recolours the menu, HUD and toasts");
            }
        }

        float rowY = sy + sh + 14f;
        Draw.divider(c, cx, rowY, CONTENT_W, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
        rowY += 7f;

        boolean opacityHover = inside(mx, my, cx, rowY, CONTENT_W, 28);
        rowY = sliderRow(c, cx, rowY, "HUD background",
                Math.round(Appearance.hudOpacity() * 100f) + "%",
                (Appearance.hudOpacity() - Appearance.MIN_OPACITY) / (1f - Appearance.MIN_OPACITY),
                opacityHover, anim,
                f -> Appearance.setHudOpacity(Appearance.MIN_OPACITY + (1f - Appearance.MIN_OPACITY) * (float) f));
        if (opacityHover) {
            tooltip("HUD background", "How solid every HUD chip looks", "Lower it to keep the world visible");
        }

        Draw.divider(c, cx, rowY - 2, CONTENT_W, Theme.scaleAlpha(0xFF14181F, anim));
        boolean scaleHover = inside(mx, my, cx, rowY + 3, CONTENT_W, 28);
        rowY = sliderRow(c, cx, rowY + 3, "HUD scale",
                Math.round(Appearance.hudScale() * 100f) + "%",
                (Appearance.hudScale() - Appearance.MIN_SCALE) / (Appearance.MAX_SCALE - Appearance.MIN_SCALE),
                scaleHover, anim,
                f -> Appearance.setHudScale(Appearance.MIN_SCALE
                        + (Appearance.MAX_SCALE - Appearance.MIN_SCALE) * (float) f));
        if (scaleHover) {
            tooltip("HUD scale", "Shrinks or grows the whole overlay", "Chips, text and spacing scale together");
        }

        rowY += 3f;
        Draw.divider(c, cx, rowY, CONTENT_W, Theme.scaleAlpha(0xFF14181F, anim));
        rowY += 4f;
        c.text("Toggle notifications", cx + 1, rowY + (27 - c.textHeight(7.6f)) / 2f, 7.6f, false,
                Theme.scaleAlpha(Theme.TEXT_DIM, anim));
        Draw.toggle(c, cx + CONTENT_W - 24, rowY + (27 - 13) / 2f, 24, 13,
                animate("apptoasts", Appearance.toasts(), dt));
        hits.add(new Hit(cx, rowY, CONTENT_W, 27, null, () -> Appearance.setToasts(!Appearance.toasts())));
        if (inside(mx, my, cx, rowY, CONTENT_W, 27)) {
            tooltip("Toggle notifications", "Slide-in cards when a module changes", null);
        }

        float footerY = cy + panelH - 28;
        Draw.divider(c, cx, footerY - 5, CONTENT_W, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
        c.text("Themes apply instantly", cx, footerY + (20 - c.textHeight(6.4f)) / 2f, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

        float pillW = 70f;
        float pillX = cx + CONTENT_W - pillW;
        boolean profilesHover = inside(mx, my, pillX, footerY, pillW, 20);
        float profilesGlow = animate("topprofiles", profilesHover, dt);
        Draw.pill(c, pillX, footerY, pillW, 20, "", 6.8f, true, profilesGlow > 0.4f);
        c.text("Profiles", pillX + 11, footerY + (20 - c.textHeight(6.8f)) / 2f, 6.8f, true,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, profilesGlow), anim));
        c.icon(Icons.CHEVRON_RIGHT, pillX + pillW - 13, footerY + 7f, 6.5f, Theme.scaleAlpha(Theme.ACCENT, anim));
        hits.add(new Hit(pillX, footerY, pillW, 20, null, this::openProfiles));
        if (profilesHover) {
            tooltip("Profiles", "Save and switch whole setups", "Modules, settings, keys, HUD and theme");
        }
    }

    /** Saved setups: load a row, delete it, or store the current setup. */
    private void renderProfiles(Canvas c, float cx, float cy, double mx, double my, float anim, float dt) {
        float backX = cx;
        float backY = cy + 13;
        float bh = animate("profback", inside(mx, my, backX, backY, 22, 22), dt);
        c.roundRect(backX, backY, 22, 22, 8f,
                Theme.scaleAlpha(Theme.lerp(Theme.INPUT, Theme.CARD_HOVER, bh), anim));
        c.icon(Icons.CHEVRON_LEFT, backX + 6f, backY + 5.5f, 11f,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, bh), anim));
        hits.add(new Hit(backX, backY, 22, 22, null, () -> {
            profiles = false;
            profileFocused = false;
        }));

        c.icon(Icons.SLIDERS, backX + 32, cy + 9.5f, 15f, Theme.scaleAlpha(Theme.ACCENT, anim));
        c.text("Profiles", backX + 53, cy + 10, 11.5f, true, Theme.scaleAlpha(Theme.TEXT, anim));
        c.text(c.fit("Whole setups: modules, settings, keys, HUD and theme", CONTENT_W - 60, 6.4f, false),
                backX + 53, cy + 25, 6.4f, false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

        List<String> names = Profiles.names();
        c.text("Saved profiles", cx, cy + 50, 7.2f, true, Theme.scaleAlpha(Theme.TEXT_DIM, anim));
        c.textRight(names.size() + (names.size() == 1 ? " profile" : " profiles"),
                cx + CONTENT_W, cy + 50.8f, 6.6f, false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

        float listTop = cy + 62f;
        float listH = panelH - 62f - 80f;
        float rowH = 30f;
        float rowGap = 5f;
        float contentH = Math.max(0f, names.size() * (rowH + rowGap) - rowGap);
        float maxScroll = Math.max(0f, contentH - listH);
        scroll = Math.min(scroll, maxScroll);
        c.pushClip(cx - 2, listTop, CONTENT_W + 4, listH);
        if (names.isEmpty()) {
            c.icon(Icons.SLIDERS, cx + CONTENT_W / 2f - 9, listTop + 22, 18f,
                    Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
            c.textCentered("No saved profiles yet", cx + CONTENT_W / 2f, listTop + 46, 8f, true,
                    Theme.scaleAlpha(Theme.TEXT_DIM, anim));
            c.textCentered("Name this setup below and press Save", cx + CONTENT_W / 2f, listTop + 58, 6.5f,
                    false, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        }
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            float rowY = listTop + i * (rowH + rowGap) - scroll;
            if (rowY + rowH < listTop - 2 || rowY > listTop + listH + 2) {
                continue;
            }
            boolean hovered = inside(mx, my, cx, rowY, CONTENT_W, rowH);
            float hov = animate("profile:" + name, hovered, dt);
            int card = Theme.lerp(Theme.CARD, Theme.CARD_HOVER, hov);
            c.roundRect(cx, rowY, CONTENT_W, rowH, 9f,
                    Theme.scaleAlpha(Theme.lerp(Theme.STROKE_SOFT, Theme.STROKE, hov), anim));
            c.roundRect(cx + 1, rowY + 1, CONTENT_W - 2, rowH - 2, 8.5f, Theme.scaleAlpha(card, anim));
            c.roundRect(cx + 9, rowY + (rowH - 20) / 2f, 20, 20, 6f,
                    Theme.scaleAlpha(Theme.lerp(0xFF1B1F28, Theme.ACCENT_SOFT, hov), anim));
            c.icon(Icons.LAYERS, cx + 13, rowY + (rowH - 12) / 2f, 12f,
                    Theme.scaleAlpha(Theme.lerp(Theme.TEXT_MUTED, Theme.ACCENT, hov), anim));

            float delSize = 18f;
            float delY = rowY + (rowH - delSize) / 2f;
            float delX = cx + CONTENT_W - delSize - 8f;
            boolean delHover = inside(mx, my, delX, delY, delSize, delSize);
            float delGlow = animate("del:" + name, delHover, dt);
            c.roundRect(delX, delY, delSize, delSize, 6f, Theme.scaleAlpha(0xFF1B1F28, delGlow));
            c.icon(Icons.CLOSE, delX + 4.5f, delY + 4.5f, 9f,
                    Theme.scaleAlpha(Theme.lerp(Theme.TEXT_MUTED, Theme.RED, delGlow), anim));

            String load = "Load";
            float loadX = delX - 8f - c.textWidth(load, 6.6f, true);
            c.text(load, loadX, rowY + (rowH - c.textHeight(6.6f)) / 2f, 6.6f, true,
                    Theme.scaleAlpha(Theme.lerp(Theme.TEXT_MUTED, Theme.ACCENT, hov), anim));
            c.text(c.fit(name, loadX - (cx + 38) - 8f, 7.8f, true), cx + 38,
                    rowY + (rowH - c.textHeight(7.8f)) / 2f, 7.8f, true,
                    Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, hov), anim));

            hits.add(new Hit(delX, delY, delSize, delSize, null, () -> {
                if (Profiles.delete(name)) {
                    flash("Deleted " + name);
                } else {
                    flash("Could not delete " + name);
                }
            }));
            hits.add(new Hit(cx, rowY, CONTENT_W, rowH, null, () -> loadProfile(name)));
            if (delHover) {
                tooltip("Delete " + name, "Removes the saved file", null);
            } else if (hovered) {
                tooltip(name, "Click to load this setup", "Replaces your current modules and look");
            }
        }
        c.popClip();
        if (maxScroll > 0.5f) {
            float trackX = cx + CONTENT_W + 2f;
            float thumbH = Math.max(18f, listH * (listH / (listH + maxScroll)));
            float thumbY = listTop + (listH - thumbH) * (scroll / maxScroll);
            c.roundRect(trackX, listTop, 2f, listH, 1f, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
            c.roundRect(trackX, thumbY, 2f, thumbH, 1f, Theme.scaleAlpha(Theme.STROKE, anim));
        }

        float inputH = 24f;
        float inputY = cy + panelH - 68f;
        Draw.divider(c, cx, inputY - 9, CONTENT_W, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
        float saveW = 58f;
        float inputW = CONTENT_W - saveW - 7f;
        c.roundRect(cx, inputY, inputW, inputH, 8f,
                Theme.scaleAlpha(profileFocused ? Theme.INPUT_HOVER : Theme.INPUT, anim));
        c.icon(Icons.PLUS, cx + 8, inputY + (inputH - 9f) / 2f, 9f,
                Theme.scaleAlpha(profileFocused ? Theme.ACCENT : Theme.TEXT_MUTED, anim));
        c.text(profileName.isEmpty() ? "Name this setup" : c.fit(profileName, inputW - 34, 7.4f, false),
                cx + 22, inputY + (inputH - c.textHeight(7.4f)) / 2f, 7.4f, false,
                Theme.scaleAlpha(profileName.isEmpty() ? Theme.TEXT_MUTED : Theme.TEXT, anim));
        if (profileFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
            c.rect(cx + 22 + c.textWidth(profileName, 7.4f, false) + 1, inputY + 6, 1f, inputH - 12,
                    Theme.scaleAlpha(Theme.ACCENT, anim));
        }
        hits.add(new Hit(cx, inputY, inputW, inputH, null, () -> {
            profileFocused = true;
            searchFocused = false;
        }));

        String clean = Profiles.clean(profileName);
        boolean canSave = !clean.isEmpty();
        float saveX = cx + inputW + 7f;
        boolean saveHover = canSave && inside(mx, my, saveX, inputY, saveW, inputH);
        float saveGlow = animate("profilesave", saveHover, dt);
        if (canSave) {
            c.roundRectGradient(saveX, inputY, saveW, inputH, 8f, Theme.GRAD_TOP, Theme.GRAD_BOTTOM);
            c.roundRect(saveX, inputY, saveW, inputH, 8f,
                    Theme.scaleAlpha(Theme.lerp(Theme.ACCENT_GLOW, Theme.ACCENT, saveGlow), anim));
            c.textCentered("Save", saveX + saveW / 2f, inputY + (inputH - c.textHeight(7f)) / 2f, 7f, true,
                    0xFFFFFFFF);
            hits.add(new Hit(saveX, inputY, saveW, inputH, null, this::saveProfile));
        } else {
            c.roundRect(saveX, inputY, saveW, inputH, 8f, Theme.scaleAlpha(0xFF1B1F28, anim));
            c.textCentered("Save", saveX + saveW / 2f, inputY + (inputH - c.textHeight(7f)) / 2f, 7f, true,
                    Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
        }
        if (saveHover) {
            boolean exists = Profiles.exists(clean);
            tooltip(exists ? "Overwrite " + clean : "Save profile",
                    "Stores modules, settings, keys, HUD and theme",
                    exists ? "A profile with this name already exists" : null);
        }

        float footerY = cy + panelH - 26f;
        c.text(flashText("Stored as plain text, easy to share"), cx, footerY, 6.4f, false,
                Theme.scaleAlpha(Theme.ACCENT, anim));
        c.textRight("config/vibecode/profiles", cx + CONTENT_W, footerY, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
    }

    private void saveProfile() {
        String name = Profiles.clean(profileName);
        if (name.isEmpty()) {
            return;
        }
        if (Profiles.save(name)) {
            flash("Saved " + name);
            profileName = "";
            profileFocused = false;
        } else {
            flash("Could not save " + name);
        }
    }

    private void loadProfile(String name) {
        if (Profiles.load(name)) {
            flash("Loaded " + name);
            scroll = 0;
        } else {
            flash("Could not load " + name);
        }
    }

    private void flash(String text) {
        profileFlash = text;
        profileFlashAt = System.currentTimeMillis();
    }

    private String flashText(String fallback) {
        if (profileFlash == null || System.currentTimeMillis() - profileFlashAt > 2600L) {
            profileFlash = null;
            return fallback;
        }
        return profileFlash;
    }

    /**
     * Labelled slider row for the appearance page. The setter receives a 0..1
     * fraction and remembers itself so dragging needs no per-slider state.
     */
    private float sliderRow(Canvas c, float cx, float rowY, String label, String value, float fraction,
                            boolean hovered, float anim, DoubleConsumer setter) {
        c.text(label, cx, rowY + 2, 7.6f, true, Theme.scaleAlpha(Theme.TEXT, anim));
        c.textRight(value, cx + CONTENT_W, rowY + 2.6f, 7f, false, Theme.scaleAlpha(Theme.TEXT_DIM, anim));
        float trackX = cx + 3f;
        float trackW = CONTENT_W - 6f;
        Draw.slider(c, trackX, rowY + 18f, trackW, 3f, fraction, hovered);
        hits.add(new Hit(trackX - 4, rowY + 5, CONTENT_W + 8, 26, mx0 -> {
            sliderSetter = setter;
            sliderX = trackX;
            sliderW = trackW;
            setter.accept(clamp01((mx0 - trackX) / trackW));
        }, null));
        return rowY + 30f;
    }

    private void renderSettings(Canvas c, float cx, float cy, double mx, double my, float anim, float dt) {
        Module module = settingsModule;
        float backX = cx;
        float backY = cy + 13;
        float bh = animate("back", inside(mx, my, backX, backY, 22, 22), dt);
        c.roundRect(backX, backY, 22, 22, 8f,
                Theme.scaleAlpha(Theme.lerp(Theme.INPUT, Theme.CARD_HOVER, bh), anim));
        c.icon(Icons.CHEVRON_LEFT, backX + 6f, backY + 5.5f, 11f,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, bh), anim));
        hits.add(new Hit(backX, backY, 22, 22, null, () -> settingsModule = null));

        c.icon(module.icon(), backX + 32, cy + 9.5f, 15f, Theme.scaleAlpha(Theme.ACCENT, anim));
        c.text(c.fit(module.name(), CONTENT_W - 130, 11.5f, true), backX + 53, cy + 10, 11.5f, true,
                Theme.scaleAlpha(Theme.TEXT, anim));
        c.text(c.fit(module.description(), CONTENT_W - 130, 6.4f, false), backX + 53, cy + 25, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

        float pillW = 48;
        float pillX = cx + CONTENT_W - pillW;
        float pillY = cy + 13;
        float favSize = 19f;
        float favX = pillX - 6f - favSize;
        boolean fav = module.isFavorite();
        float favHov = animate("fav:" + module.id(), inside(mx, my, favX, pillY, favSize, favSize), dt);
        c.roundRect(favX, pillY, favSize, favSize, 7f, Theme.scaleAlpha(fav ? Theme.ACCENT_OUTLINE
                : Theme.lerp(Theme.INPUT, Theme.STROKE, favHov), anim));
        c.roundRect(favX + 1, pillY + 1, favSize - 2, favSize - 2, 6.5f,
                Theme.scaleAlpha(fav ? Theme.ACCENT_SOFT : Theme.lerp(Theme.INPUT, Theme.INPUT_HOVER, favHov), anim));
        c.icon(Icons.STAR, favX + 4.75f, pillY + 4.75f, 9.5f,
                Theme.scaleAlpha(fav ? Theme.ACCENT : Theme.lerp(Theme.TEXT_MUTED, Theme.TEXT, favHov), anim));
        hits.add(new Hit(favX, pillY, favSize, favSize, null, () -> module.setFavorite(!module.isFavorite())));
        if (favHov > 0.4f) {
            tooltip(fav ? "Starred" : "Star this module", "Pins it to the top and to the Starred view", null);
        }
        Draw.pill(c, pillX, pillY, pillW, 19, module.isEnabled() ? "On" : "Off", 7f, true, module.isEnabled());
        hits.add(new Hit(pillX, pillY, pillW, 19, null, module::toggle));

        Draw.divider(c, cx, cy + 44, CONTENT_W, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));

        List<Setting> settings = module.settings();
        if (settings.isEmpty()) {
            c.icon(Icons.SLIDERS, cx + CONTENT_W / 2f - 9, cy + 62, 18, Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
            c.textCentered("No settings for this module", cx + CONTENT_W / 2f, cy + 88, 7.6f, true,
                    Theme.scaleAlpha(Theme.TEXT_DIM, anim));
            c.textCentered("Toggle it from the module list", cx + CONTENT_W / 2f, cy + 100, 6.4f, false,
                    Theme.scaleAlpha(Theme.TEXT_MUTED, anim));
            renderSettingsFooter(c, cx, cy, mx, my, anim, dt);
            return;
        }

        // faint module glyph sits in the empty space below short setting lists
        if (settings.size() <= 2) {
            c.icon(module.icon(), cx + CONTENT_W / 2f - 22, cy + panelH - FOOTER_H - 52, 44f, 0x0BFFFFFF);
        }

        float rowY = cy + 52;
        c.pushClip(cx, cy + 46, CONTENT_W, panelH - 46 - FOOTER_H);
        renderKeybindRow(c, module, cx, rowY, 27f, mx, my, anim, dt);
        Draw.divider(c, cx, rowY + 26, CONTENT_W, Theme.scaleAlpha(0xFF14181F, anim));
        rowY += 27f;
        for (Setting setting : settings) {
            float rowH = setting instanceof NumberSetting ? 34f : 27f;
            boolean hovered = inside(mx, my, cx, rowY, CONTENT_W, rowH);
            if (setting instanceof NumberSetting number) {
                c.text(setting.name(), cx, rowY + 2, 7.6f, true, Theme.scaleAlpha(Theme.TEXT, anim));
                c.textRight(number.displayValue(), cx + CONTENT_W, rowY + 2, 7f, false,
                        Theme.scaleAlpha(Theme.TEXT_DIM, anim));
                float trackX = cx + 3;
                float trackW = CONTENT_W - 6;
                Draw.slider(c, trackX, rowY + 19, trackW, 3f, (float) number.fraction(), hovered);
                hits.add(new Hit(trackX - 4, rowY + 6, CONTENT_W + 8, 26, mx0 -> {
                    dragging = number;
                    dragX = trackX;
                    dragW = trackW;
                    number.setFraction((mx0 - trackX) / trackW);
                }, null));
            } else if (setting instanceof BoolSetting bool) {
                c.text(setting.name(), cx + 1, rowY + (rowH - c.textHeight(7.6f)) / 2f, 7.6f, false,
                        Theme.scaleAlpha(Theme.TEXT_DIM, anim));
                float tw = 24;
                Draw.toggle(c, cx + CONTENT_W - tw, rowY + (rowH - 13) / 2f, tw, 13,
                        animate("set:" + module.id() + setting.id(), bool.get(), dt));
                hits.add(new Hit(cx, rowY, CONTENT_W, rowH, null, bool::toggle));
            } else if (setting instanceof ModeSetting mode) {
                c.text(setting.name(), cx + 1, rowY + (rowH - c.textHeight(7.6f)) / 2f, 7.6f, false,
                        Theme.scaleAlpha(Theme.TEXT_DIM, anim));
                float pw = 78;
                float px2 = cx + CONTENT_W - pw;
                float py2 = rowY + (rowH - 19) / 2f;
                Draw.pill(c, px2, py2, pw, 19, mode.get(), 6.8f, true, false);
                hits.add(new Hit(px2, py2, pw, 19, null, mode::cycle));
                if (inside(mx, my, px2, py2, pw, 19)) {
                    tooltip(setting.name(), "Click to cycle through the options",
                            String.join(" | ", mode.options()));
                }
            }
            if (rowY < cy + panelH - FOOTER_H) {
                Draw.divider(c, cx, rowY - 1, CONTENT_W, Theme.scaleAlpha(0xFF14181F, anim));
            }
            rowY += rowH;
        }
        c.popClip();

        renderSettingsFooter(c, cx, cy, mx, my, anim, dt);
    }

    private void renderSettingsFooter(Canvas c, float cx, float cy, double mx, double my, float anim, float dt) {
        Module module = settingsModule;
        float y = cy + panelH - 28;
        Draw.divider(c, cx, y - 5, CONTENT_W, Theme.scaleAlpha(Theme.STROKE_SOFT, anim));
        c.text("Changes save automatically", cx, y + (20 - c.textHeight(6.4f)) / 2f, 6.4f, false,
                Theme.scaleAlpha(Theme.TEXT_MUTED, anim));

        float resetW = 68;
        float resetX = cx + CONTENT_W - resetW;
        boolean hovered = inside(mx, my, resetX, y, resetW, 20);
        float glow = animate("reset:" + module.id(), hovered, dt);
        Draw.pill(c, resetX, y, resetW, 20, "", 6.8f, true, glow > 0.4f);
        c.icon(Icons.RESET, resetX + 9, y + 6, 8f,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_MUTED, Theme.ACCENT, glow), anim));
        c.text("Reset", resetX + 22, y + (20 - c.textHeight(6.8f)) / 2f, 6.8f, true,
                Theme.scaleAlpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, glow), anim));
        hits.add(new Hit(resetX, y, resetW, 20, null, () -> {
            module.resetSettings();
            if (module.category() == Category.HUD) {
                HudLayout.clear(module.id());
            }
        }));
        if (hovered) {
            tooltip("Reset " + module.name(),
                    module.hasSettings() ? "Restore every setting to its default" : "Tidy this module back up",
                    module.category() == Category.HUD && HudLayout.isCustom(module.id())
                            ? "Also restores the default HUD position" : null);
        }
    }

    /** Keybind row rendered as the first entry of the settings list. */
    private void renderKeybindRow(Canvas c, Module module, float cx, float rowY, float rowH,
                                  double mx, double my, float anim, float dt) {
        c.text("Keybind", cx + 1, rowY + (rowH - c.textHeight(7.6f)) / 2f, 7.6f, false,
                Theme.scaleAlpha(Theme.TEXT_DIM, anim));
        String label = listeningModule == module ? "Press a key" : Keys.name(module.key());
        float pw = 88;
        float px = cx + CONTENT_W - pw;
        float py = rowY + (rowH - 19) / 2f;
        Draw.pill(c, px, py, pw, 19, "", 6.8f, true, listeningModule == module);
        c.icon(Icons.KEYBOARD, px + 8, py + 5.5f, 8f,
                Theme.scaleAlpha(listeningModule == module ? Theme.ACCENT : Theme.TEXT_MUTED, anim));
        c.text(label, px + 21, py + (19 - c.textHeight(6.8f)) / 2f, 6.8f, true,
                Theme.scaleAlpha(listeningModule == module ? Theme.TEXT : Theme.TEXT_DIM, anim));
        boolean hovered = inside(mx, my, px, py, pw, 19);
        float glow = animate("bind:" + module.id(), hovered, dt);
        if (glow > 0.4f && listeningModule != module) {
            c.roundRect(px, py, pw, 19, 9.5f, Theme.scaleAlpha(Theme.ACCENT_OUTLINE, glow));
        }
        hits.add(new Hit(px, py, pw, 19, null, () -> {
            listeningModule = module;
            listeningSetting = null;
        }));
        if (hovered && listeningModule != module) {
            tooltip("Keybind", "Click, then press the key you want", "Esc clears the bind");
        }
    }

    // ---- helpers ----------------------------------------------------------

    private float animate(String key, boolean target, float dt) {
        float current = hover.getOrDefault(key, target ? 0f : 0.12f);
        float value = current + ((target ? 1f : 0f) - current) * Math.min(1f, dt * 18f);
        hover.put(key, value);
        return value;
    }

    /** Compact square icon button used in the content header. */
    private void headerButton(Canvas c, float x, float y, float size, char icon, boolean active, String key,
                              double mx, double my, float anim, float dt, Runnable action) {
        float hov = animate(key, inside(mx, my, x, y, size, size), dt);
        c.roundRect(x, y, size, size, 8f, Theme.scaleAlpha(active ? Theme.ACCENT_OUTLINE
                : Theme.lerp(Theme.INPUT, Theme.STROKE, hov), anim));
        c.roundRect(x + 1, y + 1, size - 2, size - 2, 7.5f, Theme.scaleAlpha(active ? Theme.ACCENT_SOFT
                : Theme.lerp(Theme.INPUT, Theme.INPUT_HOVER, hov), anim));
        c.icon(icon, x + (size - 12.5f) / 2f, y + (size - 12.5f) / 2f, 12.5f,
                Theme.scaleAlpha(active ? Theme.ACCENT : Theme.lerp(Theme.TEXT_MUTED, Theme.TEXT, hov), anim));
        hits.add(new Hit(x, y, size, size, null, action));
    }

    private static boolean inside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static float ease(float t) {
        float inv = 1f - Math.max(0f, Math.min(1f, t));
        return 1f - inv * inv * inv;
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
