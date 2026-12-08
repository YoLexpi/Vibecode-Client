package dev.vibecode.core;

public final class NumberSetting extends Setting {
    private final double min;
    private final double max;
    private final double step;
    private final double defaultValue;
    private final String suffix;
    private double value;

    public NumberSetting(String id, String name, double defaultValue, double min, double max, double step, String suffix) {
        super(id, name);
        this.min = min;
        this.max = max;
        this.step = step;
        this.defaultValue = defaultValue;
        this.suffix = suffix == null ? "" : suffix;
        this.value = defaultValue;
    }

    public NumberSetting(String id, String name, double defaultValue, double min, double max, double step) {
        this(id, name, defaultValue, min, max, step, "");
    }

    public double get() {
        return value;
    }

    public float getFloat() {
        return (float) value;
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    public void set(double v) {
        double snapped = Math.round(v / step) * step;
        value = Math.max(min, Math.min(max, snapped));
    }

    /** Sets from a 0..1 slider position. */
    public void setFraction(double fraction) {
        set(min + (max - min) * Math.max(0, Math.min(1, fraction)));
    }

    public double fraction() {
        return max == min ? 0 : (value - min) / (max - min);
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    public boolean isInteger() {
        return step >= 1.0 && Math.abs(step - Math.round(step)) < 1e-6 && Math.abs(max - Math.round(max)) < 1e-6;
    }

    @Override
    public String displayValue() {
        if (isInteger()) {
            return getInt() + suffix;
        }
        return String.format(java.util.Locale.ROOT, "%.1f%s", value, suffix);
    }

    @Override
    public boolean isDefault() {
        return Math.abs(value - defaultValue) < 1e-9;
    }

    @Override
    public void reset() {
        value = defaultValue;
    }

    @Override
    public String serialize() {
        return Double.toString(value);
    }

    @Override
    public void deserialize(String raw) {
        try {
            set(Double.parseDouble(raw.trim()));
        } catch (NumberFormatException ignored) {
        }
    }
}
