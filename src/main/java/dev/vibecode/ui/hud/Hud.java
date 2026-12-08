package dev.vibecode.ui.hud;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import dev.vibecode.core.ModuleManager;
import dev.vibecode.ui.Canvas;
import dev.vibecode.ui.Draw;
import dev.vibecode.ui.Theme;

import java.util.List;

/** In-game overlay: watermark and information pills plus keystrokes and armour. */
public final class Hud {
    private static final float PAD = 6f;
    private static final float GAP = 3f;
    private static final float PILL_H = 17f;

    public void render(Canvas c, int screenW, int screenH, HudData data) {
        if (!data.hasPlayer()) {
            return;
        }
        float x = PAD;
        float y = PAD;

        if (on("watermark")) {
            y += watermark(c, x, y) + GAP;
        }
        if (on("fps")) {
            y += pill(c, x, y, Icons.BOLT, fpsColor(data.fps()),
                    new Seg(String.valueOf(data.fps()), 7.6f, true, Theme.TEXT),
                    new Seg(" FPS", 6.2f, false, Theme.TEXT_MUTED)) + GAP;
        }
        if (on("ping")) {
            y += pill(c, x, y, Icons.WIFI, pingColor(data.ping()),
                    new Seg(String.valueOf(data.ping()), 7.6f, true, Theme.TEXT),
                    new Seg(" MS", 6.2f, false, Theme.TEXT_MUTED)) + GAP;
        }
        if (on("coordinates")) {
            y += coords(c, x, y, data) + GAP;
        }
        if (on("cps")) {
            y += pill(c, x, y, Icons.MOUSE, Theme.ACCENT,
                    new Seg(String.valueOf(data.cpsLeft()), 7.4f, true, Theme.TEXT),
                    new Seg("  |  ", 6.4f, false, Theme.TEXT_MUTED),
                    new Seg(String.valueOf(data.cpsRight()), 7.4f, true, Theme.TEXT),
                    new Seg(" CPS", 6.2f, false, Theme.TEXT_MUTED)) + GAP;
        }

        if (on("armor")) {
            armor(c, screenW, screenH, data);
        }
        if (on("keystrokes")) {
            keystrokes(c, screenW, screenH, data);
        }
        if (on("crosshair")) {
            crosshair(c, screenW, screenH);
        }
    }

    private record Seg(String text, float size, boolean bold, int color) {
    }

    private static boolean on(String id) {
        Module module = ModuleManager.get(id);
        return module != null && module.isEnabled();
    }

    private static int fpsColor(int fps) {
        if (fps >= 120) {
            return Theme.GREEN;
        }
        if (fps >= 60) {
            return Theme.YELLOW;
        }
        return Theme.RED;
    }

    private static int pingColor(int ping) {
        if (ping <= 60) {
            return Theme.GREEN;
        }
        if (ping <= 140) {
            return Theme.YELLOW;
        }
        return Theme.RED;
    }

    private float watermark(Canvas c, float x, float y) {
        float h = 20f;
        float textW = c.textWidth("VIBECODE", 8.4f, true);
        float versionW = c.textWidth("1.0", 6.2f, false);
        float w = 8 + 14 + 6 + textW + 4 + versionW + 9;
        c.roundRect(x, y, w, h, 6f, 0xC60B0D12);
        c.roundRect(x, y, w, h, 6f, 0x33232936);
        c.roundRect(x + 1, y + 1, w - 2, h - 2, 5.5f, 0xC60B0D12);
        c.roundRectGradient(x + 8, y + 4, 12, 12, 4f, Theme.GRAD_TOP, Theme.GRAD_BOTTOM);
        c.text("V", x + 8 + (12 - c.textWidth("V", 8f, true)) / 2f, y + 4 + (12 - c.textHeight(8f)) / 2f - 0.5f,
                8f, true, 0xFFFFFFFF);
        c.text("VIBECODE", x + 26, y + (h - c.textHeight(8.4f)) / 2f, 8.4f, true, Theme.TEXT);
        c.text("1.0", x + 26 + textW + 4, y + (h - c.textHeight(6.2f)) / 2f + 1, 6.2f, false, Theme.TEXT_MUTED);
        return h;
    }

    private float pill(Canvas c, float x, float y, char icon, int iconColor, Seg... segments) {
        float contentW = 0;
        for (Seg seg : segments) {
            contentW += c.textWidth(seg.text, seg.size, seg.bold);
        }
        float w = 8 + 9 + 5 + contentW + 9;
        c.roundRect(x, y, w, PILL_H, 5f, 0xC60B0D12);
        c.roundRect(x, y, w, PILL_H, 5f, 0x2A232936);
        c.roundRect(x + 1, y + 1, w - 2, PILL_H - 2, 4.5f, 0xC60B0D12);
        c.icon(icon, x + 8, y + (PILL_H - 8.5f) / 2f, 8.5f, iconColor);
        float pen = x + 22;
        for (Seg seg : segments) {
            c.text(seg.text, pen, y + (PILL_H - c.textHeight(seg.size)) / 2f, seg.size, seg.bold, seg.color);
            pen += c.textWidth(seg.text, seg.size, seg.bold);
        }
        return PILL_H;
    }

    private float coords(Canvas c, float x, float y, HudData data) {
        String sx = String.valueOf((int) Math.floor(data.x()));
        String sy = String.valueOf((int) Math.floor(data.y()));
        String sz = String.valueOf((int) Math.floor(data.z()));
        float w = 8 + 9 + 5;
        w += c.textWidth(sx, 7.2f, true) + c.textWidth(sy, 7.2f, true) + c.textWidth(sz, 7.2f, true);
        w += c.textWidth("X  Y  Z", 6.2f, false) + 14;
        c.roundRect(x, y, w, PILL_H, 5f, 0xC60B0D12);
        c.roundRect(x, y, w, PILL_H, 5f, 0x2A232936);
        c.roundRect(x + 1, y + 1, w - 2, PILL_H - 2, 4.5f, 0xC60B0D12);
        c.icon(Icons.MAP_PIN, x + 8, y + (PILL_H - 8.5f) / 2f, 8.5f, Theme.ACCENT2);

        float pen = x + 22;
        float baseY = y + (PILL_H - c.textHeight(7.2f)) / 2f;
        pen = coordPart(c, pen, baseY, "X", sx);
        pen = coordPart(c, pen, baseY, "Y", sy);
        coordPart(c, pen, baseY, "Z", sz);
        return PILL_H;
    }

    private float coordPart(Canvas c, float pen, float y, String label, String value) {
        c.text(label, pen, y + 0.8f, 6.2f, false, Theme.TEXT_MUTED);
        pen += c.textWidth(label, 6.2f, false) + 2;
        c.text(value, pen, y, 7.2f, true, Theme.TEXT);
        return pen + c.textWidth(value, 7.2f, true) + 7;
    }

    private void keystrokes(Canvas c, int screenW, int screenH, HudData data) {
        float keySize = 17f;
        float gap = 3f;
        float blockW = keySize * 3 + gap * 2;
        float blockH = keySize * 3 + gap * 2;
        float x = screenW - PAD - blockW;
        float y = screenH - PAD - blockH;

        key(c, x + keySize + gap, y, keySize, "W", data.keyDown(87));
        key(c, x, y + keySize + gap, keySize, "A", data.keyDown(65));
        key(c, x + keySize + gap, y + keySize + gap, keySize, "S", data.keyDown(83));
        key(c, x + (keySize + gap) * 2, y + keySize + gap, keySize, "D", data.keyDown(68));
        key(c, x, y + (keySize + gap) * 2, blockW, "SPACE", data.keyDown(32));
    }

    private void key(Canvas c, float x, float y, float w, String label, boolean down) {
        float h = 17f;
        if (down) {
            c.roundRectGradient(x, y, w, h, 4.5f, Theme.GRAD_TOP, Theme.GRAD_BOTTOM);
            c.textCentered(label, x + w / 2f, y + (h - c.textHeight(6.8f)) / 2f, 6.8f, true, 0xFFFFFFFF);
        } else {
            c.roundRect(x, y, w, h, 4.5f, 0xB80B0D12);
            c.roundRect(x, y, w, h, 4.5f, 0x2A232936);
            c.roundRect(x + 1, y + 1, w - 2, h - 2, 4f, 0xB80B0D12);
            c.textCentered(label, x + w / 2f, y + (h - c.textHeight(6.8f)) / 2f, 6.8f, true, Theme.TEXT_DIM);
        }
    }

    private void armor(Canvas c, int screenW, int screenH, HudData data) {
        List<Object> gear = data.gear();
        int shown = 0;
        for (Object stack : gear) {
            if (stack != null) {
                shown++;
            }
        }
        if (shown == 0) {
            return;
        }
        float slot = 19f;
        float gap = 3f;
        float w = gear.size() * slot + (gear.size() - 1) * gap;
        // centred just above the hotbar, clear of the chat box
        float x = Math.round(screenW / 2f - w / 2f);
        float y = screenH - 62f;
        c.roundRect(x - 3, y - 3, w + 6, slot + 6, 6f, 0xC60B0D12);
        c.roundRect(x - 3, y - 3, w + 6, slot + 6, 6f, 0x2A232936);
        c.roundRect(x - 2, y - 2, w + 4, slot + 4, 5.5f, 0xC60B0D12);
        for (int i = 0; i < gear.size(); i++) {
            float sx = x + i * (slot + gap);
            Object stack = gear.get(i);
            if (stack == null) {
                continue;
            }
            c.item(stack, sx, y - 2, slot);
            float dur = data.durability(stack);
            if (dur >= 0) {
                int color = dur > 0.5f ? Theme.GREEN : dur > 0.2f ? Theme.YELLOW : Theme.RED;
                c.roundRect(sx, y + slot - 2, slot, 2.2f, 1.1f, 0xFF14171F);
                c.roundRect(sx, y + slot - 2, Math.max(2f, slot * dur), 2.2f, 1.1f, color);
            }
        }
    }

    private void crosshair(Canvas c, int screenW, int screenH) {
        float cx = Math.round(screenW / 2f);
        float cy = Math.round(screenH / 2f);
        float size = number("crosshair", "size", 5f);
        float gap = number("crosshair", "gap", 2f);
        float thickness = number("crosshair", "thickness", 1f);
        String style = mode("crosshair", "style", "Both");
        boolean cross = style.equals("Cross") || style.equals("Both");
        boolean dot = style.equals("Dot") || style.equals("Both");
        int color = 0xF0F3F5FA;
        if (cross) {
            c.roundRect(cx - gap - size, cy - thickness / 2f, size, thickness, thickness / 2f, color);
            c.roundRect(cx + gap, cy - thickness / 2f, size, thickness, thickness / 2f, color);
            c.roundRect(cx - thickness / 2f, cy - gap - size, thickness, size, thickness / 2f, color);
            c.roundRect(cx - thickness / 2f, cy + gap, thickness, size, thickness / 2f, color);
        }
        if (dot) {
            float d = Math.max(1.6f, thickness * 1.6f);
            c.roundRect(cx - d / 2f, cy - d / 2f, d, d, d / 2f, 0xFFFFFFFF);
        }
    }

    private static float number(String moduleId, String settingId, float fallback) {
        Module module = ModuleManager.get(moduleId);
        if (module == null) {
            return fallback;
        }
        for (dev.vibecode.core.Setting setting : module.settings()) {
            if (setting.id().equals(settingId) && setting instanceof dev.vibecode.core.NumberSetting n) {
                return n.getFloat();
            }
        }
        return fallback;
    }

    private static String mode(String moduleId, String settingId, String fallback) {
        Module module = ModuleManager.get(moduleId);
        if (module == null) {
            return fallback;
        }
        for (dev.vibecode.core.Setting setting : module.settings()) {
            if (setting.id().equals(settingId) && setting instanceof dev.vibecode.core.ModeSetting m) {
                return m.get();
            }
        }
        return fallback;
    }

    public static boolean anyHudElement() {
        for (Module module : ModuleManager.byCategory(Category.HUD)) {
            if (module.isEnabled()) {
                return true;
            }
        }
        return false;
    }
}
