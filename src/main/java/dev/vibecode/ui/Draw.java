package dev.vibecode.ui;

import dev.vibecode.core.Icons;

/** Reusable interface pieces built from Canvas primitives. */
public final class Draw {

    /** Small rounded icon chip with an optional gradient background. */
    public static void iconChip(Canvas c, float x, float y, float size, float radius, char icon,
                                float iconSize, int bg, int iconColor) {
        c.roundRect(x, y, size, size, radius, bg);
        float ix = x + (size - iconSize) / 2f;
        float iy = y + (size - iconSize) / 2f;
        c.icon(icon, ix, iy, iconSize, iconColor);
    }

    public static void gradientChip(Canvas c, float x, float y, float size, float radius) {
        c.roundRectGradient(x, y, size, size, radius, Theme.GRAD_TOP, Theme.GRAD_BOTTOM);
    }

    /** iOS-style switch. */
    public static void toggle(Canvas c, float x, float y, float width, float height, float progress) {
        float radius = height / 2f;
        int offColor = 0xFF262B37;
        if (progress > 0.01f) {
            c.roundRectGradient(x, y, width, height, radius,
                    Theme.lerp(offColor, Theme.GRAD_TOP, progress),
                    Theme.lerp(offColor, Theme.GRAD_BOTTOM, progress));
        } else {
            c.roundRect(x, y, width, height, radius, offColor);
        }
        float knob = height - 4f;
        float travel = width - knob - 4f;
        float kx = x + 2f + travel * progress;
        c.roundRect(kx, y + 2f, knob, knob, knob / 2f, 0xFFFFFFFF);
    }

    /** Text button used for pills and small actions. */
    public static void pill(Canvas c, float x, float y, float w, float h, String label,
                            float textSize, boolean semibold, boolean active) {
        float radius = h / 2f;
        int bg = active ? Theme.ACCENT_SOFT : 0xFF181C24;
        int border = active ? Theme.ACCENT_GLOW : Theme.STROKE;
        c.roundRect(x, y, w, h, radius, border);
        c.roundRect(x + 1, y + 1, w - 2, h - 2, radius - 1f, bg);
        c.textCentered(label, x + w / 2f, y + (h - c.textHeight(textSize)) / 2f, textSize, semibold,
                active ? Theme.TEXT : Theme.TEXT_DIM);
    }

    /** Slider track + filled portion + knob. */
    public static void slider(Canvas c, float x, float y, float w, float h, float fraction, boolean hovered) {
        c.roundRect(x, y, w, h, h / 2f, 0xFF232833);
        float fill = Math.max(h, w * Math.max(0f, Math.min(1f, fraction)));
        c.roundRectGradient(x, y, fill, h, h / 2f, Theme.GRAD_TOP, Theme.GRAD_BOTTOM);
        float knobR = hovered ? 4.2f : 3.6f;
        float kx = x + w * Math.max(0f, Math.min(1f, fraction));
        kx = Math.max(x + knobR, Math.min(x + w - knobR, kx));
        c.roundRect(kx - knobR, y + h / 2f - knobR, knobR * 2, knobR * 2, knobR, 0xFFFFFFFF);
    }

    /** Thin separator. */
    public static void divider(Canvas c, float x, float y, float w, int color) {
        c.rect(x, y, w, 1f, color);
    }

    public static void searchIcon(Canvas c, float x, float y, float size, int color) {
        c.icon(Icons.SEARCH, x, y, size, color);
    }

    private Draw() {
    }
}
