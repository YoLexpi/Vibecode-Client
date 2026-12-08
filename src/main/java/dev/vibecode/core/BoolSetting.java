package dev.vibecode.core;

public final class BoolSetting extends Setting {
    private final boolean defaultValue;
    private boolean value;

    public BoolSetting(String id, String name, boolean defaultValue) {
        super(id, name);
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public boolean get() {
        return value;
    }

    public void toggle() {
        value = !value;
    }

    public void set(boolean v) {
        value = v;
    }

    @Override
    public String displayValue() {
        return value ? "On" : "Off";
    }

    @Override
    public boolean isDefault() {
        return value == defaultValue;
    }

    @Override
    public void reset() {
        value = defaultValue;
    }

    @Override
    public String serialize() {
        return Boolean.toString(value);
    }

    @Override
    public void deserialize(String raw) {
        value = Boolean.parseBoolean(raw.trim());
    }
}
