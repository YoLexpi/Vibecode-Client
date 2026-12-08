package dev.vibecode.core;

/** A HUD element that only gates part of the overlay. */
public final class HudModule extends Module {
    public HudModule(String id, String name, String description, char icon) {
        super(id, name, description, Category.HUD, icon);
    }
}
