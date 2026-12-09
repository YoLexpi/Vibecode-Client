package dev.vibecode.ui.hud;

import dev.vibecode.core.Icons;
import dev.vibecode.ui.Appearance;
import dev.vibecode.ui.Canvas;
import dev.vibecode.ui.ScaledCanvas;
import dev.vibecode.ui.Theme;

import java.util.Map;

/**
 * HUD layout editor: dashed frames around every element, drag to move with
 * edge snapping, and a small toolbar with a reset action.
 * Draws from the bounds the HUD recorded on its last frame.
 */
public final class HudEditor {
    private static final float SNAP = 5f;

    private static boolean active;
    private static String dragging;
    private static float grabX;
    private static float grabY;
    private static float[] resetHit;
    private static float[] doneHit;

    public static void setActive(boolean value) {
        if (active == value) {
            return;
        }
        active = value;
        dragging = null;
        resetHit = null;
        doneHit = null;
    }

    /** Screen rect of the toolbar done button. */
    public static float[] doneHit() {
        return doneHit;
    }

    public static boolean isDragging() {
        return dragging != null;
    }

    /** True while the layout editor is open, so elements can draw samples. */
    public static boolean isActive() {
        return active;
    }

    /** Screen rect of the toolbar reset button, so the GUI can make it clickable. */
    public static float[] resetHit() {
        return resetHit;
    }

    // ---- input ------------------------------------------------------------

    public static boolean mouseClicked(double mouseX, double mouseY) {
        if (!active) {
            return false;
        }
        // recorded bounds are unscaled, so mouse positions are converted to match
        float scale = Appearance.hudScale();
        mouseX /= scale;
        mouseY /= scale;
        String hit = elementAt(mouseX, mouseY);
        if (hit == null) {
            return false;
        }
        float[] bounds = Hud.bounds().get(hit);
        dragging = hit;
        grabX = (float) mouseX - bounds[0];
        grabY = (float) mouseY - bounds[1];
        return true;
    }

    public static boolean mouseDragged(double mouseX, double mouseY, int screenW, int screenH) {
        if (dragging == null) {
            return false;
        }
        float scale = Appearance.hudScale();
        mouseX /= scale;
        mouseY /= scale;
        screenW = Math.max(1, Math.round(screenW / scale));
        screenH = Math.max(1, Math.round(screenH / scale));
        float[] bounds = Hud.bounds().get(dragging);
        if (bounds == null) {
            dragging = null;
            return false;
        }
        float w = bounds[2];
        float h = bounds[3];
        float x = (float) mouseX - grabX;
        float y = (float) mouseY - grabY;

        x = snap(x, dragging, w, true, screenW);
        y = snap(y, dragging, h, false, screenH);
        x = Math.max(2f, Math.min(Math.max(2f, screenW - w - 2f), x));
        y = Math.max(2f, Math.min(Math.max(2f, screenH - h - 2f), y));

        HudLayout.put(dragging, x / Math.max(1f, screenW), y / Math.max(1f, screenH));
        return true;
    }

    public static boolean mouseReleased() {
        if (dragging == null) {
            return false;
        }
        dragging = null;
        return true;
    }

    /** Pulls a dragged edge to the screen border or another element's edge. */
    private static float snap(float value, String id, float size, boolean horizontal, int screenSize) {
        float best = value;
        float bestDelta = SNAP + 0.01f;
        float[] targets = {2f, (screenSize - size) / 2f, screenSize - size - 2f};
        for (float target : targets) {
            float delta = Math.abs(value - target);
            if (delta < bestDelta) {
                bestDelta = delta;
                best = target;
            }
        }
        for (Map.Entry<String, float[]> entry : Hud.bounds().entrySet()) {
            if (entry.getKey().equals(id)) {
                continue;
            }
            float[] other = entry.getValue();
            float start = horizontal ? other[0] : other[1];
            float end = start + (horizontal ? other[2] : other[3]);
            for (float target : new float[]{start, end, start - size, end - size}) {
                float delta = Math.abs(value - target);
                if (delta < bestDelta) {
                    bestDelta = delta;
                    best = target;
                }
            }
        }
        return best;
    }

    private static String elementAt(double mouseX, double mouseY) {
        String found = null;
        for (Map.Entry<String, float[]> entry : Hud.bounds().entrySet()) {
            float[] b = entry.getValue();
            if (mouseX >= b[0] && mouseX <= b[0] + b[2] && mouseY >= b[1] && mouseY <= b[1] + b[3]) {
                found = entry.getKey();
            }
        }
        return found;
    }

    // ---- render -----------------------------------------------------------

    public static void render(Canvas raw, int screenW, int screenH, double mouseX, double mouseY) {
        resetHit = null;
        doneHit = null;
        if (!active) {
            return;
        }
        float scale = Appearance.hudScale();
        Canvas c = scale == 1f ? raw : new ScaledCanvas(raw, scale);
        mouseX /= scale;
        mouseY /= scale;
        grid(c, screenW / scale, screenH / scale);
        String hovered = elementAt(mouseX, mouseY);
        for (Map.Entry<String, float[]> entry : Hud.bounds().entrySet()) {
            String id = entry.getKey();
            float[] b = entry.getValue();
            boolean live = id.equals(dragging) || (dragging == null && id.equals(hovered));
            int line = live ? Theme.ACCENT : Theme.ACCENT_OUTLINE;
            if (live) {
                c.roundRect(b[0] - 2, b[1] - 2, b[2] + 4, b[3] + 4, 6f, Theme.ACCENT_SOFT);
            }
            dashedRect(c, b[0] - 1, b[1] - 1, b[2] + 2, b[3] + 2, line);
            for (float[] corner : new float[][]{{b[0] - 1, b[1] - 1}, {b[0] + b[2] - 2, b[1] - 1},
                    {b[0] - 1, b[1] + b[3] - 2}, {b[0] + b[2] - 2, b[1] + b[3] - 2}}) {
                c.rect(corner[0], corner[1], 3f, 3f, line);
            }
            if (live) {
                label(c, id, b[0], b[1]);
            }
        }
        // the toolbar is menu chrome, so it keeps the real pixel size
        toolbar(raw, screenW);
    }

    /** Faint alignment dots plus a centre cross, so dragged frames line up. */
    private static void grid(Canvas c, float w, float h) {
        int step = 40;
        for (float x = step; x < w; x += step) {
            for (float y = step; y < h; y += step) {
                c.rect(x, y, 1f, 1f, 0x12FFFFFF);
            }
        }
        c.rect(w / 2f, 0f, 1f, h, 0x1AFFFFFF);
        c.rect(0f, h / 2f, w, 1f, 0x1AFFFFFF);
    }

    private static void label(Canvas c, String id, float x, float y) {
        String text = id.toUpperCase(java.util.Locale.ROOT);
        float w = c.textWidth(text, 5.8f, true) + 10;
        float ty = y - 13f;
        boolean above = ty > 2f;
        c.roundRect(x, above ? ty : y + 2, w, 11, 3.5f, 0xF08B5CF6);
        c.text(text, x + 5, (above ? ty : y + 2) + (11 - c.textHeight(5.8f)) / 2f, 5.8f, true, 0xFFFFFFFF);
    }

    private static void toolbar(Canvas c, int screenW) {
        String title = "HUD Editor";
        String hint = "Drag to move";
        float pad = 9f;
        float iconW = 10f;
        float titleW = c.textWidth(title, 7.4f, true);
        float hintW = c.textWidth(hint, 6.6f, false);
        float barW = pad + iconW + 6 + titleW + 7 + hintW + pad + 6;
        float barH = 24f;
        float chips = 64f + 6f + 58f + 6f;
        float x = (screenW - barW - chips) / 2f;
        float y = 8f;

        c.roundRect(x, y + 3, barW, barH, 8f, 0x66000000);
        c.roundRect(x, y, barW, barH, 8f, 0xF00B0D12);
        c.roundRect(x, y, barW, barH, 8f, 0xFF2B3040);
        c.roundRect(x + 1, y + 1, barW - 2, barH - 2, 7.5f, 0xF00B0D12);
        c.icon(Icons.DRAG, x + pad, y + (barH - iconW) / 2f, iconW, Theme.ACCENT);
        c.text(title, x + pad + iconW + 6, y + (barH - c.textHeight(7.4f)) / 2f, 7.4f, true, Theme.TEXT);
        c.text(hint, x + pad + iconW + 6 + titleW + 7, y + (barH - c.textHeight(6.6f)) / 2f + 0.4f,
                6.6f, false, Theme.TEXT_MUTED);

        float rx = x + barW + 6f;
        float rw = 64f;
        c.roundRect(rx, y, rw, barH, 8f, 0xFF1A1626);
        c.roundRect(rx, y, rw, barH, 8f, Theme.ACCENT_OUTLINE);
        c.roundRect(rx + 1, y + 1, rw - 2, barH - 2, 7.5f, 0xFF1A1626);
        c.icon(Icons.RESET, rx + 9, y + (barH - 8f) / 2f, 8f, Theme.ACCENT);
        c.text("Reset", rx + 21, y + (barH - c.textHeight(6.6f)) / 2f, 6.6f, true, Theme.TEXT);
        resetHit = new float[]{rx, y, rw, barH};

        float dx = rx + rw + 6f;
        float dw = 58f;
        c.roundRect(dx, y, dw, barH, 8f, Theme.GRAD_TOP);
        c.roundRect(dx, y, dw, barH, 8f, Theme.ACCENT_GLOW);
        c.roundRect(dx + 1, y + 1, dw - 2, barH - 2, 7.5f, Theme.GRAD_TOP);
        c.icon(Icons.CHECK, dx + 9, y + (barH - 8.5f) / 2f, 8.5f, 0xFFFFFFFF);
        c.text("Done", dx + 21, y + (barH - c.textHeight(6.6f)) / 2f, 6.6f, true, 0xFFFFFFFF);
        doneHit = new float[]{dx, y, dw, barH};
    }

    private static void dashedRect(Canvas c, float x, float y, float w, float h, int color) {
        float dash = 4f;
        float step = dash + 3f;
        for (float px = x; px < x + w; px += step) {
            float len = Math.min(dash, x + w - px);
            c.rect(px, y, len, 1f, color);
            c.rect(px, y + h - 1f, len, 1f, color);
        }
        for (float py = y; py < y + h; py += step) {
            float len = Math.min(dash, y + h - py);
            c.rect(x, py, 1f, len, color);
            c.rect(x + w - 1f, py, 1f, len, color);
        }
    }

    private HudEditor() {
    }
}
