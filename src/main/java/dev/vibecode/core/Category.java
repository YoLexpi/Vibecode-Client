package dev.vibecode.core;

/** Module categories shown in the click GUI rail. */
public enum Category {
    VISUAL("Visual", Icons.SUN),
    HUD("HUD", Icons.MONITOR),
    MOVEMENT("Movement", Icons.BOLT),
    MISC("Misc", Icons.SLIDERS);

    public final String label;
    public final char icon;

    Category(String label, char icon) {
        this.label = label;
        this.icon = icon;
    }
}
