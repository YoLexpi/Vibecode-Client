package dev.vibecode.core;

public final class ModeSetting extends Setting {
    private final String[] options;
    private int index;
    private final int defaultIndex;

    public ModeSetting(String id, String name, String[] options, int defaultIndex) {
        super(id, name);
        this.options = options;
        this.defaultIndex = Math.max(0, Math.min(options.length - 1, defaultIndex));
        this.index = this.defaultIndex;
    }

    public ModeSetting(String id, String name, String[] options) {
        this(id, name, options, 0);
    }

    public String get() {
        return options[index];
    }

    public int index() {
        return index;
    }

    public String[] options() {
        return options;
    }

    public void cycle() {
        index = (index + 1) % options.length;
    }

    public void setIndex(int i) {
        index = Math.max(0, Math.min(options.length - 1, i));
    }

    public boolean is(String value) {
        return options[index].equals(value);
    }

    @Override
    public String displayValue() {
        return options[index];
    }

    @Override
    public boolean isDefault() {
        return index == defaultIndex;
    }

    @Override
    public void reset() {
        index = defaultIndex;
    }

    @Override
    public String serialize() {
        return options[index];
    }

    @Override
    public void deserialize(String raw) {
        String trimmed = raw.trim();
        for (int i = 0; i < options.length; i++) {
            if (options[i].equalsIgnoreCase(trimmed)) {
                index = i;
                return;
            }
        }
    }
}
