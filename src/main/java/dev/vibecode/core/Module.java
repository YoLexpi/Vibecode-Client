package dev.vibecode.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A toggle-able client feature. Game-specific behaviour lives in subclasses. */
public class Module {
    public static final int UNBOUND = -1;

    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final char icon;

    private final List<Setting> settings = new ArrayList<>();
    private boolean enabled;
    private int key = UNBOUND;
    private int defaultKey = UNBOUND;
    private boolean favorite;
    /** Hold modules react to the key being held instead of toggling on press. */
    protected boolean holdMode;

    private Runnable enableAction = () -> {
    };
    private Runnable disableAction = () -> {
    };

    public Module(String id, String name, String description, Category category, char icon) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.icon = icon;
    }

    protected <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public <T extends Setting> T addSetting(T setting) {
        return add(setting);
    }

    protected void onEnableAction(Runnable action) {
        this.enableAction = action;
    }

    protected void onDisableAction(Runnable action) {
        this.disableAction = action;
    }

    /** Called once per client tick while enabled. */
    public void onTick() {
    }

    public void onEnable() {
        enableAction.run();
    }

    public void onDisable() {
        disableAction.run();
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean value) {
        if (this.enabled == value) {
            return;
        }
        this.enabled = value;
        if (value) {
            onEnable();
        } else {
            onDisable();
        }
        ModuleManager.notifyToggle(this);
        ModuleManager.saveSoon();
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Used when loading a config without running side effects. */
    public void setEnabledSilently(boolean value) {
        this.enabled = value;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public Category category() {
        return category;
    }

    public char icon() {
        return icon;
    }

    public List<Setting> settings() {
        return Collections.unmodifiableList(settings);
    }

    public boolean hasSettings() {
        return !settings.isEmpty();
    }

    public int key() {
        return key;
    }

    public int defaultKey() {
        return defaultKey;
    }

    protected void setDefaultKey(int key) {
        this.defaultKey = key;
        this.key = key;
    }

    public void setKey(int key) {
        this.key = key;
        ModuleManager.saveSoon();
    }

    public boolean isHoldMode() {
        return holdMode;
    }

    /** Re-runs enable side effects after a config load. */
    public void applyLoadedState() {
        if (enabled) {
            onEnable();
        }
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean favorite) {
        if (this.favorite == favorite) {
            return;
        }
        this.favorite = favorite;
        ModuleManager.saveSoon();
    }

    public void resetSettings() {
        for (Setting setting : settings) {
            setting.reset();
        }
        ModuleManager.saveSoon();
    }
}
