package dev.vibecode.ui;

/**
 * Draws everything enlarged by a fixed factor while the layout code keeps
 * working in unscaled units, so the HUD can grow or shrink without a single
 * call site changing.
 */
public final class ScaledCanvas implements Canvas {
    private final Canvas delegate;
    private final float scale;

    public ScaledCanvas(Canvas delegate, float scale) {
        this.delegate = delegate;
        this.scale = scale <= 0f ? 1f : scale;
    }

    @Override
    public void rect(float x, float y, float w, float h, int argb) {
        delegate.rect(x * scale, y * scale, w * scale, h * scale, argb);
    }

    @Override
    public void rectGradient(float x, float y, float w, float h, int topArgb, int bottomArgb) {
        delegate.rectGradient(x * scale, y * scale, w * scale, h * scale, topArgb, bottomArgb);
    }

    @Override
    public void roundRect(float x, float y, float w, float h, float radius, int argb) {
        delegate.roundRect(x * scale, y * scale, w * scale, h * scale, radius * scale, argb);
    }

    @Override
    public void roundRectGradient(float x, float y, float w, float h, float radius, int topArgb, int bottomArgb) {
        delegate.roundRectGradient(x * scale, y * scale, w * scale, h * scale, radius * scale, topArgb, bottomArgb);
    }

    @Override
    public void shadow(float x, float y, float w, float h, float radius, int argb, float spread) {
        delegate.shadow(x * scale, y * scale, w * scale, h * scale, radius * scale, argb, spread * scale);
    }

    @Override
    public void text(String text, float x, float y, float size, boolean semibold, int argb) {
        delegate.text(text, x * scale, y * scale, size * scale, semibold, argb);
    }

    @Override
    public void icon(char icon, float x, float y, float size, int argb) {
        delegate.icon(icon, x * scale, y * scale, size * scale, argb);
    }

    /** Width in unscaled units, matching the scaled glyphs that get drawn. */
    @Override
    public float textWidth(String text, float size, boolean semibold) {
        return delegate.textWidth(text, size * scale, semibold) / scale;
    }

    @Override
    public float textHeight(float size) {
        return delegate.textHeight(size * scale) / scale;
    }

    @Override
    public float ascent(float size) {
        return delegate.ascent(size * scale) / scale;
    }

    @Override
    public void item(Object stack, float x, float y, float size) {
        delegate.item(stack, x * scale, y * scale, size * scale);
    }

    @Override
    public void pushClip(float x, float y, float w, float h) {
        delegate.pushClip(x * scale, y * scale, w * scale, h * scale);
    }

    @Override
    public void popClip() {
        delegate.popClip();
    }
}
