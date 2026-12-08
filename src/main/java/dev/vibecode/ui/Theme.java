package dev.vibecode.ui;

/** Colour palette. Everything is ARGB so both renderers can use it directly. */
public final class Theme {

    /** An accent pair: the primary colour and its gradient partner. */
    public record Palette(String name, int top, int bottom) {
    }

    /** Accent themes offered on the Appearance page. */
    private static final Palette[] PALETTES = {
            new Palette("Violet", 0xFF8B5CF6, 0xFF22D3EE),
            new Palette("Ocean", 0xFF3B82F6, 0xFF38BDF8),
            new Palette("Mint", 0xFF34D399, 0xFF2DD4BF),
            new Palette("Sunset", 0xFFF97316, 0xFFF43F5E),
            new Palette("Rose", 0xFFF43F5E, 0xFFA855F7),
            new Palette("Gold", 0xFFFBBF24, 0xFFF97316),
    };

    private static int paletteIndex;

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
    public static final int INPUT = 0xFF101319;
    public static final int INPUT_HOVER = 0xFF151922;
    public static final int STROKE = 0xFF22262F;
    public static final int STROKE_SOFT = 0xFF191D25;
    public static final int TEXT = 0xFFF3F5FA;
    public static final int TEXT_DIM = 0xFF98A2B6;
    public static final int TEXT_MUTED = 0xFF5F6777;
    public static final int GREEN = 0xFF3DDC97;
    public static final int RED = 0xFFFF5F6E;
    public static final int YELLOW = 0xFFFFC861;
    public static final int SHADOW = a(0x000000, 90);

    /** Filled in by {@link #setPalette(int)}. */
    public static int ACCENT;
    public static int ACCENT2;
    public static int ACCENT_SOFT;
    public static int ACCENT_GLOW;
    public static int ACCENT_OUTLINE;
    public static int CARD_ACTIVE;
    public static int CARD_ACTIVE_BG;

    /** Accent gradient endpoints. */
    public static int GRAD_TOP;
    public static int GRAD_BOTTOM;

    static {
        setPalette(0);
    }

    public static int paletteCount() {
        return PALETTES.length;
    }

    public static int paletteIndex() {
        return paletteIndex;
    }

    public static String paletteName(int index) {
        return PALETTES[clamp(index)].name();
    }

    public static int paletteTop(int index) {
        return PALETTES[clamp(index)].top();
    }

    public static int paletteBottom(int index) {
        return PALETTES[clamp(index)].bottom();
    }

    /** Recolours every accent-derived value. Safe to call at runtime. */
    public static void setPalette(int index) {
        paletteIndex = clamp(index);
        Palette palette = PALETTES[paletteIndex];
        GRAD_TOP = palette.top();
        GRAD_BOTTOM = palette.bottom();
        ACCENT = palette.top();
        ACCENT2 = palette.bottom();
        ACCENT_SOFT = a(palette.top(), 45);
        ACCENT_GLOW = a(palette.top(), 70);
        ACCENT_OUTLINE = a(palette.top(), 120);
        CARD_ACTIVE = a(palette.top(), 26);
        CARD_ACTIVE_BG = lerp(0xFF15171E, palette.top(), 0.12f);
    }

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

    private static int clamp(int index) {
        return Math.max(0, Math.min(PALETTES.length - 1, index));
    }

    private Theme() {
    }
}
