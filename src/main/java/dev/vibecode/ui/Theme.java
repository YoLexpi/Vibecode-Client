package dev.vibecode.ui;

/** Colour palette. Everything is ARGB so both renderers can use it directly. */
public final class Theme {
    public static int a(int rgb, int alpha) {
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }

    public static int rgb(int r, int g, int b) {
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static final int BACKDROP = a(0x05060A, 150);
    public static final int PANEL = a(0x0D0F14, 250);
    public static final int PANEL_RAIL = a(0x090B0F, 250);
    public static final int CARD = 0xFF14171F;
    public static final int CARD_HOVER = 0xFF1A1E28;
    public static final int CARD_ACTIVE = a(0x8B5CF6, 26);
    public static final int CARD_ACTIVE_BG = 0xFF16121F;
    public static final int ACCENT_OUTLINE = a(0x8B5CF6, 120);
    public static final int INPUT = 0xFF101319;
    public static final int INPUT_HOVER = 0xFF151922;
    public static final int STROKE = 0xFF22262F;
    public static final int STROKE_SOFT = 0xFF191D25;
    public static final int ACCENT = 0xFF8B5CF6;
    public static final int ACCENT2 = 0xFF22D3EE;
    public static final int ACCENT_SOFT = a(0x8B5CF6, 45);
    public static final int ACCENT_GLOW = a(0x8B5CF6, 70);
    public static final int TEXT = 0xFFF3F5FA;
    public static final int TEXT_DIM = 0xFF98A2B6;
    public static final int TEXT_MUTED = 0xFF5F6777;
    public static final int GREEN = 0xFF3DDC97;
    public static final int RED = 0xFFFF5F6E;
    public static final int YELLOW = 0xFFFFC861;
    public static final int SHADOW = a(0x000000, 90);

    /** Accent gradient endpoints. */
    public static final int GRAD_TOP = 0xFF8B5CF6;
    public static final int GRAD_BOTTOM = 0xFF22D3EE;

    public static int lerp(int from, int to, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
        int r = (int) (((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
        int g = (int) (((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
        int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int scaleAlpha(int argb, float factor) {
        int a = (int) (((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, factor)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private Theme() {
    }
}
