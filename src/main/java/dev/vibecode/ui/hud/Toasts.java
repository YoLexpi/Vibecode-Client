package dev.vibecode.ui.hud;

import dev.vibecode.core.Icons;
import dev.vibecode.ui.Appearance;
import dev.vibecode.ui.Canvas;
import dev.vibecode.ui.Theme;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Short sliding notifications shown when a module changes state. */
public final class Toasts {
    private static final long LIFE_MS = 2100L;
    private static final float H = 24f;
    private static final int MAX = 4;

    private static final List<Toast> LIST = new ArrayList<>();

    private record Toast(String title, boolean on, long start) {
    }

    public static void push(String title, boolean on) {
        LIST.removeIf(toast -> toast.title.equals(title) && System.currentTimeMillis() - toast.start < 400);
        while (LIST.size() >= MAX) {
            LIST.remove(0);
        }
        LIST.add(new Toast(title, on, System.currentTimeMillis()));
    }

    public static void clear() {
        LIST.clear();
    }

    public static int count() {
        return LIST.size();
    }

    public static void render(Canvas c, int screenW, int screenH) {
        if (!Appearance.toasts()) {
            LIST.clear();
            return;
        }
        if (LIST.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        // stack above the keystrokes block when it owns the corner, clear of chat on the left
        float bottom = screenH - 94f;
        float[] keys = Hud.bounds().get("keystrokes");
        if (keys != null && keys[1] + keys[3] > screenH * 0.6f) {
            bottom = Math.min(bottom, keys[1] - 6f);
        }
        float y = bottom - H;
        for (Iterator<Toast> it = LIST.iterator(); it.hasNext(); ) {
            Toast toast = it.next();
            long age = now - toast.start;
            if (age > LIFE_MS) {
                it.remove();
                continue;
            }
            float in = Math.min(1f, age / 130f);
            float out = Math.min(1f, (LIFE_MS - age) / 280f);
            float visible = Math.min(in, out);
            float w = width(c, toast);
            float slide = (1f - ease(in)) * (w + 16f);
            draw(c, toast, screenW - 8f - w + slide, y, visible);
            y -= H + 4f;
        }
    }

    private static float width(Canvas c, Toast toast) {
        float titleW = c.textWidth(toast.title, 7.2f, true);
        float subW = c.textWidth(toast.on ? "Enabled" : "Disabled", 6f, false);
        return 30 + Math.max(titleW, subW) + 10;
    }

    private static void draw(Canvas c, Toast toast, float x, float y, float alpha) {
        String subtitle = toast.on ? "Enabled" : "Disabled";
        float w = width(c, toast);
        int bg = Theme.scaleAlpha(0xF00B0D12, alpha);
        int border = Theme.scaleAlpha(toast.on ? Theme.ACCENT_OUTLINE : 0xFF3A2A30, alpha);
        int accent = Theme.scaleAlpha(toast.on ? Theme.ACCENT : Theme.RED, alpha);
        int text = Theme.scaleAlpha(Theme.TEXT, alpha);
        int muted = Theme.scaleAlpha(Theme.TEXT_MUTED, alpha);

        c.roundRect(x, y, w, H, 7f, bg);
        c.roundRect(x, y, w, H, 7f, border);
        c.roundRect(x + 1, y + 1, w - 2, H - 2, 6.5f, bg);
        c.roundRect(x + 1, y + 6, 2f, H - 12, 1f, accent);

        float iconSize = 9f;
        c.icon(toast.on ? Icons.CHECK : Icons.CLOSE, x + 10, y + (H - iconSize) / 2f, iconSize, accent);
        c.text(toast.title, x + 24, y + 4.5f, 7.2f, true, text);
        c.text(subtitle, x + 24, y + 13.5f, 6f, false, muted);
    }

    private static float ease(float t) {
        float inv = 1f - Math.max(0f, Math.min(1f, t));
        return 1f - inv * inv * inv;
    }

    private Toasts() {
    }
}
