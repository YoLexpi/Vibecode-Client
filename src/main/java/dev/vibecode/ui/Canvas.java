package dev.vibecode.ui;

/**
 * Minimal immediate-mode drawing surface. Coordinates are logical GUI pixels.
 * Implemented twice: once on top of Minecraft's DrawContext, once on top of
 * AWT so the whole interface can be rendered to a PNG outside the game.
 */
public interface Canvas {

    void rect(float x, float y, float w, float h, int argb);

    void rectGradient(float x, float y, float w, float h, int topArgb, int bottomArgb);

    void roundRect(float x, float y, float w, float h, float radius, int argb);

    void roundRectGradient(float x, float y, float w, float h, float radius, int topArgb, int bottomArgb);

    /** Soft drop shadow beneath a rounded rect. */
    void shadow(float x, float y, float w, float h, float radius, int argb, float spread);

    void text(String text, float x, float y, float size, boolean semibold, int argb);

    void icon(char icon, float x, float y, float size, int argb);

    float textWidth(String text, float size, boolean semibold);

    float textHeight(float size);

    float ascent(float size);

    /** Draws an item stack centred in the given box. No-op without a game context. */
    default void item(Object stack, float x, float y, float size) {
    }

    void pushClip(float x, float y, float w, float h);

    void popClip();

    default void textCentered(String text, float cx, float y, float size, boolean semibold, int argb) {
        text(text, cx - textWidth(text, size, semibold) / 2f, y, size, semibold, argb);
    }

    default void textRight(String text, float right, float y, float size, boolean semibold, int argb) {
        text(text, right - textWidth(text, size, semibold), y, size, semibold, argb);
    }

    /** Truncates with an ellipsis so text always fits its box. */
    default String fit(String text, float maxWidth, float size, boolean semibold) {
        if (textWidth(text, size, semibold) <= maxWidth) {
            return text;
        }
        String ellipsis = "\u2026";
        float ellipsisWidth = textWidth(ellipsis, size, semibold);
        StringBuilder sb = new StringBuilder();
        float used = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            float w = textWidth(String.valueOf(c), size, semibold);
            if (used + w + ellipsisWidth > maxWidth) {
                break;
            }
            sb.append(c);
            used += w;
        }
        return sb.append(ellipsis).toString();
    }
}
