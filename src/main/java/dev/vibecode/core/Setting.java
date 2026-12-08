package dev.vibecode.core;

/** Base class for module settings. */
public abstract class Setting {
    private final String name;
    private final String id;

    protected Setting(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    /** Human readable current value, e.g. "2.5x" or "On". */
    public abstract String displayValue();

    public abstract boolean isDefault();

    public abstract void reset();

    // ---- persistence: plain text values so configs stay readable ----------

    public abstract String serialize();

    public abstract void deserialize(String value);
}
