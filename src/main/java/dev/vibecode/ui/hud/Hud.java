package dev.vibecode.ui.hud;

import dev.vibecode.core.BoolSetting;
import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.ModeSetting;
import dev.vibecode.core.Module;
import dev.vibecode.core.ModuleManager;
import dev.vibecode.core.NumberSetting;
import dev.vibecode.core.Setting;
import dev.vibecode.ui.Appearance;
import dev.vibecode.ui.Canvas;
import dev.vibecode.ui.ScaledCanvas;
import dev.vibecode.ui.Theme;
import dev.vibecode.ui.Waypoints;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * In-game overlay: watermark and information pills, the compass strip, the
 * module list, target readout, keystrokes and armour.
 */
public final class Hud {
    private static final float PAD = 6f;
    private static final float GAP = 3f;
    private static final float PILL_H = 17f;
    private static final String[] CARDINALS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private static final int FPS_BARS = 24;
    private static final long FPS_SAMPLE_MS = 100L;

    private final int[] fpsBars = new int[FPS_BARS];
    private int fpsNext;
    private long fpsSampledAt;
    private boolean fpsReady;

    /** Bounds of every element drawn on the last frame, for the layout editor. */
    private static final Map<String, float[]> BOUNDS = new LinkedHashMap<>();

    public static Map<String, float[]> bounds() {
        return BOUNDS;
    }

    public void render(Canvas raw, int screenW, int screenH, HudData data) {
        BOUNDS.clear();
        if (!data.hasPlayer()) {
            return;
        }
        // read once so the combo tracker sees every frame exactly once
        HudData.Target target = data.target();
        // everything below lays out in unscaled units; the canvas applies the size
        float scale = Appearance.hudScale();
        Canvas c = scale == 1f ? raw : new ScaledCanvas(raw, scale);
        int realW = screenW;
        int realH = screenH;
        screenW = Math.max(1, Math.round(screenW / scale));
        screenH = Math.max(1, Math.round(screenH / scale));
        float colX = PAD;
        float colY = PAD;

        if (on("watermark")) {
            float w = watermarkWidth(c);
            float h = 20f;
            float[] at = place("watermark", colX, colY, w, h, screenW, screenH);
            watermark(c, at[0], at[1]);
            record("watermark", at[0], at[1], w, h);
            if (at[2] == 0f) {
                colY = at[1] + h + GAP;
            }
        }
        if (on("compassbar")) {
            compassBar(c, screenW, screenH, data);
        }
        if (on("targethud")) {
            targetHud(c, screenW, screenH, target);
        }
        if (on("combo")) {
            int hits = data.combo();
            if (hits >= 2 || HudEditor.isActive()) {
                combo(c, screenW, screenH, Math.max(2, hits));
            }
        }
        if (on("fps")) {
            Seg[] segs = {new Seg(String.valueOf(data.fps()), 7.6f, true, Theme.TEXT),
                    new Seg(" FPS", 6.2f, false, Theme.TEXT_MUTED)};
            if (bool("fps", "graph", true)) {
                colY = fpsStack(c, colX, colY, screenW, screenH, data.fps(), segs);
            } else {
                colY = stack(c, "fps", colX, colY, screenW, screenH, Icons.BOLT, fpsColor(data.fps()), segs);
            }
        }
        if (on("ping")) {
            Seg[] segs = {new Seg(String.valueOf(data.ping()), 7.6f, true, Theme.TEXT),
                    new Seg(" MS", 6.2f, false, Theme.TEXT_MUTED)};
            colY = stack(c, "ping", colX, colY, screenW, screenH, Icons.WIFI, pingColor(data.ping()), segs);
        }
        if (on("memory")) {
            int used = data.memoryUsed();
            int max = data.memoryMax();
            if (max > 0) {
                Seg[] segs = {new Seg(String.valueOf(used), 7.4f, true, Theme.TEXT),
                        new Seg(" / " + max + " MB", 6.2f, false, Theme.TEXT_MUTED)};
                colY = stack(c, "memory", colX, colY, screenW, screenH, Icons.MONITOR, Theme.ACCENT2, segs);
            }
        }
        if (on("coordinates")) {
            colY = stack(c, "coordinates", colX, colY, screenW, screenH, data);
        }
        if (on("nethercoords")) {
            String dimension = data.dimension();
            if (dimension.equals("overworld") || dimension.equals("the_nether")) {
                boolean overworld = dimension.equals("overworld");
                long nx = Math.round(overworld ? data.x() / 8.0 : data.x() * 8.0);
                long nz = Math.round(overworld ? data.z() / 8.0 : data.z() * 8.0);
                Seg[] segs = {new Seg(nx + ", " + nz, 7.4f, true, Theme.TEXT),
                        new Seg(overworld ? "  NETHER" : "  OVERWORLD", 6.2f, false, Theme.TEXT_MUTED)};
                colY = stack(c, "nethercoords", colX, colY, screenW, screenH, Icons.MAP_PIN, Theme.ACCENT2, segs);
            }
        }
        if (on("facing")) {
            Seg[] segs = bool("facing", "degrees", true)
                    ? new Seg[]{new Seg(facing(data.yaw()), 7.4f, true, Theme.TEXT),
                            new Seg(" " + Math.round(heading(data.yaw())) + "\u00b0", 6.2f, false, Theme.TEXT_MUTED),
                            new Seg("  FACING", 6.2f, false, Theme.TEXT_MUTED)}
                    : new Seg[]{new Seg(facing(data.yaw()), 7.4f, true, Theme.TEXT),
                            new Seg("  FACING", 6.2f, false, Theme.TEXT_MUTED)};
            colY = stack(c, "facing", colX, colY, screenW, screenH, Icons.COMPASS, Theme.GREEN, segs);
        }
        if (on("cps")) {
            Seg[] segs = {new Seg(String.valueOf(data.cpsLeft()), 7.4f, true, Theme.TEXT),
                    new Seg("  |  ", 6.4f, false, Theme.TEXT_MUTED),
                    new Seg(String.valueOf(data.cpsRight()), 7.4f, true, Theme.TEXT),
                    new Seg(" CPS", 6.2f, false, Theme.TEXT_MUTED)};
            colY = stack(c, "cps", colX, colY, screenW, screenH, Icons.MOUSE, Theme.ACCENT, segs);
        }
        if (on("speed")) {
            Seg[] segs = {new Seg(String.format(Locale.ROOT, "%.1f", data.speed()), 7.4f, true, Theme.TEXT),
                    new Seg(" B/S", 6.2f, false, Theme.TEXT_MUTED)};
            colY = stack(c, "speed", colX, colY, screenW, screenH, Icons.ARROW_UP_RIGHT, Theme.ACCENT2, segs);
        }
        if (on("reach")) {
            float distance = target == null ? -1f : target.distance();
            if (distance < 0f && HudEditor.isActive()) {
                distance = 3.2f;
            }
            if (distance >= 0f) {
                Seg[] segs = {new Seg(String.format(Locale.ROOT, "%.2f", distance), 7.4f, true, Theme.TEXT),
                        new Seg("  REACH", 6.2f, false, Theme.TEXT_MUTED)};
                colY = stack(c, "reach", colX, colY, screenW, screenH, Icons.TARGET, Theme.ACCENT2, segs);
            }
        }
        if (on("clock")) {
            Seg[] segs = {new Seg(worldClock(data.worldTime()), 7.4f, true, Theme.TEXT),
                    new Seg(" TIME", 6.2f, false, Theme.TEXT_MUTED)};
            colY = stack(c, "clock", colX, colY, screenW, screenH, Icons.CLOCK, Theme.YELLOW, segs);
        }
        if (on("serverinfo")) {
            HudData.Server server = data.server();
            String address = c.fit(server.address().isBlank() ? "Multiplayer" : server.address(),
                    118f, 7.2f, true);
            Seg[] segs = bool("serverinfo", "players", true)
                    ? new Seg[]{new Seg(address, 7.2f, true, Theme.TEXT),
                            new Seg("  " + server.players() + " ONLINE", 6.2f, false, Theme.TEXT_MUTED)}
                    : new Seg[]{new Seg(address, 7.2f, true, Theme.TEXT)};
            colY = stack(c, "serverinfo", colX, colY, screenW, screenH, Icons.CUBE, Theme.ACCENT2, segs);
        }
        if (on("biome")) {
            Seg[] segs = {new Seg(titleCase(data.biome()), 7.2f, true, Theme.TEXT),
                    new Seg("  BIOME", 6.2f, false, Theme.TEXT_MUTED)};
            colY = stack(c, "biome", colX, colY, screenW, screenH, Icons.CUBE, Theme.GREEN, segs);
        }
        if (on("waypoint")) {
            Waypoints.Pos here = new Waypoints.Pos(data.x(), data.y(), data.z(), data.dimension());
            Waypoints.Point point = Waypoints.nearest(here);
            if (point == null && HudEditor.isActive()) {
                point = new Waypoints.Point("Base", data.x() + 84, data.y(), data.z() + 26, data.dimension());
            }
            if (point != null) {
                double dx = point.x() - data.x();
                double dz = point.z() - data.z();
                String tail = "  " + Waypoints.distanceText(point.distanceTo(here));
                if (bool("waypoint", "direction", true)) {
                    double bearing = Math.toDegrees(Math.atan2(dx, -dz));
                    if (bearing < 0) {
                        bearing += 360;
                    }
                    tail += "  " + bearing(bearing);
                }
                Seg[] segs = {new Seg(c.fit(point.name(), 92f, 7.2f, true), 7.2f, true, Theme.TEXT),
                        new Seg(tail, 6.2f, false, Theme.TEXT_MUTED)};
                colY = stack(c, "waypoint", colX, colY, screenW, screenH, Icons.MAP_PIN, Theme.ACCENT, segs);
            }
        }
        if (on("itemcounter")) {
            String kind = mode("itemcounter", "item", "Totems");
            int count = data.itemCount(kind);
            if (count > 0 || HudEditor.isActive()) {
                Seg[] segs = {new Seg(countText(count), 7.5f, true, Theme.TEXT),
                        new Seg("  " + kind.toUpperCase(Locale.ROOT), 6.2f, false, Theme.TEXT_MUTED)};
                colY = stack(c, "itemcounter", colX, colY, screenW, screenH, itemIcon(kind), itemColor(kind), segs);
            }
        }
        if (on("session")) {
            Seg[] segs = bool("session", "distance", true)
                    ? new Seg[]{new Seg(duration(data.sessionSeconds()), 7.4f, true, Theme.TEXT),
                            new Seg("  " + Waypoints.distanceText(data.sessionMeters()), 6.2f, false, Theme.TEXT_MUTED)}
                    : new Seg[]{new Seg(duration(data.sessionSeconds()), 7.4f, true, Theme.TEXT),
                            new Seg("  SESSION", 6.2f, false, Theme.TEXT_MUTED)};
            colY = stack(c, "session", colX, colY, screenW, screenH, Icons.CLOCK, Theme.ACCENT, segs);
        }
        if (on("deathmarker")) {
            HudData.Death death = data.death();
            if (death == null && HudEditor.isActive()) {
                death = new HudData.Death(data.x() - 26, data.y(), data.z() - 38, data.dimension());
            }
            if (death != null) {
                String coords = Math.round(death.x()) + " " + Math.round(death.y()) + " " + Math.round(death.z());
                String tail;
                if (!death.dimension().equals(data.dimension())) {
                    tail = "  OTHER WORLD";
                } else if (bool("deathmarker", "distance", true)) {
                    double dx = death.x() - data.x();
                    double dy = death.y() - data.y();
                    double dz = death.z() - data.z();
                    tail = "  " + Waypoints.distanceText(Math.sqrt(dx * dx + dy * dy + dz * dz));
                } else {
                    tail = "  DEATH";
                }
                Seg[] segs = {new Seg(coords, 7.2f, true, Theme.TEXT),
                        new Seg(tail, 6.2f, false, Theme.TEXT_MUTED)};
                colY = stack(c, "deathmarker", colX, colY, screenW, screenH, Icons.HEART, Theme.RED, segs);
            }
        }
        if (on("potionstatus")) {
            // a touch more air under the last pill so the card never touches it
            potions(c, colX, colY + 4f, screenW, screenH, data);
        }

        if (on("armor")) {
            armor(c, screenW, screenH, data);
        }
        if (on("modulelist")) {
            moduleList(c, screenW, screenH);
        }
        if (on("keystrokes")) {
            keystrokes(c, screenW, screenH, data);
        }
        if (on("crosshair")) {
            // the crosshair has its own size setting, so it never follows HUD scale
            crosshair(raw, realW, realH);
        }
        zoomIndicator(c, screenW, screenH, data.zoomFactor());
        Toasts.render(c, screenW, screenH);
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

    /** Yaw to a compass point: 0 degrees looks south, 90 west. */
    /** Compass label for a bearing in degrees, 0 = north, 90 = east. */
    private static String bearing(double degrees) {
        String[] names = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int index = (int) Math.round(degrees / 45.0) % 8;
        if (index < 0) {
            index += 8;
        }
        return names[index];
    }

    private static String facing(float yaw) {
        String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        int index = Math.round(yaw / 45f) % 8;
        if (index < 0) {
            index += 8;
        }
        return names[index];
    }

    /** Compass heading in degrees, 0..359, from a Minecraft yaw. */
    private static float heading(float yaw) {
        float degrees = yaw % 360f;
        return degrees < 0f ? degrees + 360f : degrees;
    }

    /** 0 = dawn, so the day starts at 06:00 like vanilla. */
    private static String worldClock(long time) {
        long ticks = ((time % 24000L) + 24000L) % 24000L;
        long minutes = (ticks * 24L * 60L) / 24000L;
        long hours = ((minutes / 60L) + 6L) % 24L;
        return String.format(Locale.ROOT, "%02d:%02d", hours, minutes % 60L);
    }

    // ---- layout -----------------------------------------------------------

    /**
     * Resolves an element's position: either its dragged fraction of the screen
     * or the automatic anchor it was handed. Returns x, y and 0 for "auto".
     */
    private static float[] place(String id, float defaultX, float defaultY, float w, float h,
                                 int screenW, int screenH) {
        float[] fraction = HudLayout.get(id);
        float x = fraction == null ? defaultX : fraction[0] * screenW;
        float y = fraction == null ? defaultY : fraction[1] * screenH;
        x = Math.max(2f, Math.min(Math.max(2f, screenW - w - 2f), x));
        y = Math.max(2f, Math.min(Math.max(2f, screenH - h - 2f), y));
        return new float[]{x, y, fraction == null ? 0f : 1f};
    }

    private static void record(String id, float x, float y, float w, float h) {
        BOUNDS.put(id, new float[]{x, y, w, h});
    }

    /** Draws a pill in the left column and returns the next column Y. */
    private float stack(Canvas c, String id, float colX, float colY, int screenW, int screenH,
                        char icon, int iconColor, Seg... segs) {
        float w = pillWidth(c, segs);
        float[] at = place(id, colX, colY, w, PILL_H, screenW, screenH);
        pill(c, at[0], at[1], icon, iconColor, segs);
        record(id, at[0], at[1], w, PILL_H);
        return at[2] == 0f ? at[1] + PILL_H + GAP : colY;
    }

    private float stack(Canvas c, String id, float colX, float colY, int screenW, int screenH, HudData data) {
        float w = coordsWidth(c, data);
        float[] at = place(id, colX, colY, w, PILL_H, screenW, screenH);
        coords(c, at[0], at[1], data);
        record(id, at[0], at[1], w, PILL_H);
        return at[2] == 0f ? at[1] + PILL_H + GAP : colY;
    }

    // ---- elements ---------------------------------------------------------

    private float watermarkWidth(Canvas c) {
        return 8 + 14 + 6 + c.textWidth("VIBECODE", 8.4f, true) + 4 + c.textWidth("2.0", 6.2f, false) + 9;
    }

    private float watermark(Canvas c, float x, float y) {
        float h = 20f;
        float textW = c.textWidth("VIBECODE", 8.4f, true);
        float w = watermarkWidth(c);
        c.roundRect(x, y, w, h, 6f, Appearance.tint(0xC60B0D12));
        c.roundRect(x, y, w, h, 6f, Appearance.tint(0x33232936));
        c.roundRect(x + 1, y + 1, w - 2, h - 2, 5.5f, Appearance.tint(0xC60B0D12));
        c.roundRectGradient(x + 8, y + 4, 12, 12, 4f, Theme.GRAD_TOP, Theme.GRAD_BOTTOM);
        c.text("V", x + 8 + (12 - c.textWidth("V", 8f, true)) / 2f, y + 4 + (12 - c.textHeight(8f)) / 2f - 0.5f,
                8f, true, 0xFFFFFFFF);
        c.text("VIBECODE", x + 26, y + (h - c.textHeight(8.4f)) / 2f, 8.4f, true, Theme.TEXT);
        c.text("2.0", x + 26 + textW + 4, y + (h - c.textHeight(6.2f)) / 2f + 1, 6.2f, false, Theme.TEXT_MUTED);
        return h;
    }

    private float pillWidth(Canvas c, Seg... segments) {
        float contentW = 0;
        for (Seg seg : segments) {
            contentW += c.textWidth(seg.text, seg.size, seg.bold);
        }
        return 8 + 9 + 5 + contentW + 13;
    }

    private float pill(Canvas c, float x, float y, char icon, int iconColor, Seg... segments) {
        float w = pillWidth(c, segments);
        c.roundRect(x, y, w, PILL_H, 5f, Appearance.tint(0xC60B0D12));
        c.roundRect(x, y, w, PILL_H, 5f, Appearance.tint(0x2A232936));
        c.roundRect(x + 1, y + 1, w - 2, PILL_H - 2, 4.5f, Appearance.tint(0xC60B0D12));
        c.icon(icon, x + 8, y + (PILL_H - 8.5f) / 2f, 8.5f, iconColor);
        float pen = x + 22;
        for (Seg seg : segments) {
            c.text(seg.text, pen, y + (PILL_H - c.textHeight(seg.size)) / 2f, seg.size, seg.bold, seg.color);
            pen += c.textWidth(seg.text, seg.size, seg.bold);
        }
        return PILL_H;
    }

    /** FPS pill with a rolling bar graph of the last few seconds. */
    private float fpsStack(Canvas c, float colX, float colY, int screenW, int screenH,
                           int fps, Seg... segments) {
        sampleFps(fps);
        float textW = 0f;
        for (Seg seg : segments) {
            textW += c.textWidth(seg.text, seg.size, seg.bold);
        }
        float graphW = 30f;
        float w = 8 + 9 + 5 + textW + 9 + graphW + 9;
        float[] at = place("fps", colX, colY, w, PILL_H, screenW, screenH);
        float x = at[0];
        float y = at[1];
        c.roundRect(x, y, w, PILL_H, 5f, Appearance.tint(0xC60B0D12));
        c.roundRect(x, y, w, PILL_H, 5f, Appearance.tint(0x2A232936));
        c.roundRect(x + 1, y + 1, w - 2, PILL_H - 2, 4.5f, Appearance.tint(0xC60B0D12));
        c.icon(Icons.BOLT, x + 8, y + (PILL_H - 8.5f) / 2f, 8.5f, fpsColor(fps));
        float pen = x + 22;
        for (Seg seg : segments) {
            c.text(seg.text, pen, y + (PILL_H - c.textHeight(seg.size)) / 2f, seg.size, seg.bold, seg.color);
            pen += c.textWidth(seg.text, seg.size, seg.bold);
        }
        fpsGraph(c, pen + 9f, y + 4f, graphW, PILL_H - 8f);
        record("fps", x, y, w, PILL_H);
        return at[2] == 0f ? at[1] + PILL_H + GAP : colY;
    }

    /** Samples once per 100 ms so the graph shows the last 2.4 seconds. */
    private void sampleFps(int fps) {
        if (!fpsReady) {
            for (int i = 0; i < fpsBars.length; i++) {
                fpsBars[i] = fps;
            }
            fpsReady = true;
            fpsSampledAt = System.currentTimeMillis();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - fpsSampledAt < FPS_SAMPLE_MS) {
            return;
        }
        fpsSampledAt = now;
        fpsBars[fpsNext] = fps;
        fpsNext = (fpsNext + 1) % FPS_BARS;
    }

    /** Sparkline of the sample history; neighbouring samples are blended. */
    private void fpsGraph(Canvas c, float x, float y, float w, float h) {
        int top = 120;
        for (int value : fpsBars) {
            top = Math.max(top, value);
        }
        top = Math.max(120, Math.round(top * 1.12f));
        c.rect(x, y + h - 1f, w, 1f, Theme.scaleAlpha(Theme.TEXT_MUTED, 0.25f));
        int columns = Math.max(1, Math.round(w));
        for (int i = 0; i < columns; i++) {
            float at = i * (FPS_BARS - 1) / (float) Math.max(1, columns - 1);
            int lo = Math.min(FPS_BARS - 1, (int) at);
            int hi = Math.min(FPS_BARS - 1, lo + 1);
            float mix = at - lo;
            int a = fpsBars[(fpsNext + lo) % FPS_BARS];
            int b = fpsBars[(fpsNext + hi) % FPS_BARS];
            int value = Math.round(a + (b - a) * mix);
            float bar = h * Math.min(1f, value / (float) top);
            c.rect(x + i, y + h - bar, 1f, 1.8f, Theme.scaleAlpha(fpsColor(value), 0.9f));
        }
    }

    /** "cherry_grove" -> "Cherry Grove". */
    private static String titleCase(String text) {
        if (text == null || text.isEmpty()) {
            return "Unknown";
        }
        StringBuilder out = new StringBuilder();
        for (String word : text.replace('_', ' ').split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.length() == 0 ? "Unknown" : out.toString();
    }

    private float coordsWidth(Canvas c, HudData data) {
        String sx = String.valueOf((int) Math.floor(data.x()));
        String sy = String.valueOf((int) Math.floor(data.y()));
        String sz = String.valueOf((int) Math.floor(data.z()));
        float w = 8 + 9 + 5;
        w += c.textWidth(sx, 7.2f, true) + c.textWidth(sy, 7.2f, true) + c.textWidth(sz, 7.2f, true);
        w += c.textWidth("X  Y  Z", 6.2f, false) + 14;
        return w;
    }

    private float coords(Canvas c, float x, float y, HudData data) {
        String sx = String.valueOf((int) Math.floor(data.x()));
        String sy = String.valueOf((int) Math.floor(data.y()));
        String sz = String.valueOf((int) Math.floor(data.z()));
        float w = coordsWidth(c, data);
        c.roundRect(x, y, w, PILL_H, 5f, Appearance.tint(0xC60B0D12));
        c.roundRect(x, y, w, PILL_H, 5f, Appearance.tint(0x2A232936));
        c.roundRect(x + 1, y + 1, w - 2, PILL_H - 2, 4.5f, Appearance.tint(0xC60B0D12));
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

    /**
     * A strip of tick marks and cardinal letters that scrolls with the player's
     * heading, with the exact degree number in a chip on the left.
     */
    private void compassBar(Canvas c, int screenW, int screenH, HudData data) {
        boolean readout = bool("compassbar", "degrees", true);
        float w = readout ? 238f : 210f;
        float h = 26f;
        // inset from the top so the HUD editor toolbar never covers the strip
        float[] at = place("compassbar", Math.round(screenW / 2f - w / 2f), PAD + 30f, w, h, screenW, screenH);
        float x = at[0];
        float y = at[1];
        c.roundRect(x, y, w, h, 6f, Appearance.tint(0xC60B0D12));
        c.roundRect(x, y, w, h, 6f, Appearance.tint(0x2A232936));
        c.roundRect(x + 1, y + 1, w - 2, h - 2, 5.5f, Appearance.tint(0xC60B0D12));

        float stripX = x + 8f;
        float stripW = w - 16f;
        if (readout) {
            String value = Math.round(heading(data.yaw())) + "\u00b0";
            float valueW = c.textWidth(value, 7f, true);
            float chipW = valueW + 12f;
            c.roundRect(x + 6f, y + 5f, chipW, h - 10f, 4.5f, Appearance.tint(Theme.ACCENT_SOFT));
            c.text(value, x + 6f + (chipW - valueW) / 2f,
                    y + 5f + (h - 10f - c.textHeight(7f)) / 2f, 7f, true, Theme.ACCENT);
            stripX = x + 6f + chipW + 7f;
            stripW = x + w - 7f - stripX;
        }
        float center = stripX + stripW / 2f;
        float pxPerDegree = stripW / 180f;
        c.pushClip(stripX, y + 2f, stripW, h - 4f);
        for (int bearing = 0; bearing < 360; bearing += 15) {
            float delta = angleDelta(bearing, data.yaw());
            float px = center + delta * pxPerDegree;
            if (px < stripX + 1.5f || px > stripX + stripW - 2.5f) {
                continue;
            }
            boolean major = bearing % 45 == 0;
            c.rect(px, y + (major ? 13f : 16f), 1f, major ? 5f : 2.5f,
                    Appearance.tint(major ? 0x66FFFFFF : 0x2EFFFFFF));
            if (major) {
                boolean main = bearing % 90 == 0;
                c.textCentered(CARDINALS[bearing / 45], px, y + 4.5f, main ? 6.4f : 5.8f, main,
                        Appearance.tint(main ? Theme.TEXT : Theme.TEXT_MUTED));
            }
        }
        // centre marker plus a needle through the tick band, so the label above
        // stays readable while the heading still reads at a glance
        c.roundRect(center - 3.2f, y + 1.8f, 6.4f, 2.2f, 1.1f, Appearance.tint(Theme.ACCENT));
        c.roundRect(center - 0.75f, y + 11f, 1.5f, h - 14f, 0.75f, Appearance.tint(Theme.ACCENT));
        c.popClip();
        record("compassbar", x, y, w, h);
    }

    /** Health card for the entity under the crosshair. */
    private void targetHud(Canvas c, int screenW, int screenH, HudData.Target target) {
        if (target == null) {
            if (!HudEditor.isActive()) {
                return;
            }
            // the editor needs a sample, otherwise the element could not be placed
            target = new HudData.Target("Target Dummy", 13.5f, 20f, 4f, 3.2f, true);
        }
        float w = 174f;
        float h = 38f;
        float[] at = place("targethud", Math.round(screenW / 2f - w / 2f), 68f, w, h, screenW, screenH);
        float x = at[0];
        float y = at[1];
        c.roundRect(x, y, w, h, 7f, Appearance.tint(0xC60B0D12));
        c.roundRect(x, y, w, h, 7f, Appearance.tint(0x2A232936));
        c.roundRect(x + 1, y + 1, w - 2, h - 2, 6.5f, Appearance.tint(0xC60B0D12));
        c.roundRect(x + 5f, y + 6f, 2.6f, h - 12f, 1.3f, Appearance.tint(Theme.ACCENT));

        float fraction = Math.max(0f, Math.min(1f, target.health() / target.maxHealth()));
        int healthColor = fraction > 0.6f ? Theme.GREEN : fraction > 0.3f ? Theme.YELLOW : Theme.RED;
        String hp = String.format(Locale.ROOT, "%.1f HP", target.health());
        float hpW = c.textWidth(hp, 7f, true);
        c.text(c.fit(target.name(), w - 24f - hpW - 8f, 8f, true), x + 12f, y + 6f, 8f, true,
                target.player() ? Theme.ACCENT : Theme.TEXT);
        c.textRight(hp, x + w - 10f, y + 6.5f, 7f, true, healthColor);

        float barX = x + 12f;
        float barY = y + 24f;
        float barH = 5f;
        String distance = String.format(Locale.ROOT, "%.1f m", target.distance());
        float barW = w - 22f - c.textWidth(distance, 6.2f, false) - 6f;
        c.roundRect(barX, barY, barW, barH, barH / 2f, Appearance.tint(0xFF272C36));
        float fill = barW * fraction;
        if (fill > 0.5f) {
            c.roundRectGradient(barX, barY, fill, barH, barH / 2f, healthColor,
                    Theme.lerp(healthColor, 0xFFFFFFFF, 0.28f));
        }
        if (target.absorption() > 0.01f) {
            float extra = Math.min(1f - fraction, target.absorption() / Math.max(1f, target.maxHealth()));
            float extraW = barW * extra;
            if (extraW > 1f) {
                c.roundRect(barX + fill, barY, extraW, barH, barH / 2f, Appearance.tint(Theme.YELLOW));
            }
        }
        c.textRight(distance, x + w - 10f, y + 21f, 6.2f, false, Theme.TEXT_MUTED);
        record("targethud", x, y, w, h);
    }

    /** Array-style list of the enabled modules, right aligned. */
    private void moduleList(Canvas c, int screenW, int screenH) {
        boolean includeHud = bool("modulelist", "hud", false);
        boolean byWidth = mode("modulelist", "sort", "Width").equals("Width");
        List<ListRow> rows = new ArrayList<>();
        for (Module module : ModuleManager.all()) {
            if (!module.isEnabled() || module.id().equals("modulelist")) {
                continue;
            }
            if (module.category() == Category.HUD && !includeHud) {
                continue;
            }
            rows.add(new ListRow(module.name(), c.textWidth(module.name(), 7f, true) + 18f,
                    module.category() == Category.HUD));
        }
        if (rows.isEmpty()) {
            return;
        }
        if (byWidth) {
            rows.sort(Comparator.comparingDouble(ListRow::width).reversed().thenComparing(ListRow::name));
        } else {
            rows.sort(Comparator.comparing(ListRow::name));
        }
        float width = 0f;
        for (ListRow row : rows) {
            width = Math.max(width, row.width());
        }
        float rowH = 13f;
        float gap = 1.5f;
        float height = rows.size() * (rowH + gap) - gap;
        float[] at = place("modulelist", screenW - PAD - width, PAD, width, height, screenW, screenH);
        float right = at[0] + width;
        float y = at[1];
        for (ListRow row : rows) {
            float x = right - row.width();
            c.roundRect(x, y, row.width(), rowH, 3.5f, Appearance.tint(0x9E0B0D12));
            c.roundRect(x, y, row.width(), rowH, 3.5f, Appearance.tint(0x1EFFFFFF));
            c.roundRect(right - 3f, y + 2.2f, 1.6f, rowH - 4.4f, 0.8f,
                    Appearance.tint(row.hud() ? Theme.ACCENT2 : Theme.ACCENT));
            c.textRight(row.name(), right - 7f, y + (rowH - c.textHeight(6.8f)) / 2f, 6.8f, true,
                    Appearance.tint(Theme.TEXT));
            y += rowH + gap;
        }
        record("modulelist", at[0], at[1], width, height);
    }

    private record ListRow(String name, float width, boolean hud) {
    }

    /** Shortest signed angle from one bearing to another, in -180..180. */
    private static float angleDelta(float bearing, float yaw) {
        float delta = (bearing - yaw) % 360f;
        if (delta > 180f) {
            delta -= 360f;
        }
        if (delta < -180f) {
            delta += 360f;
        }
        return delta;
    }

    /** Streak chip above the crosshair, only while a combo is alive. */
    private void combo(Canvas c, int screenW, int screenH, int hits) {
        String label = hits + " HIT COMBO";
        float textW = c.textWidth(label, 7.6f, true);
        float w = 8 + 9 + 5 + textW + 9;
        float h = 18f;
        float[] at = place("combo", Math.round(screenW / 2f - w / 2f),
                Math.round(screenH / 2f + 50f - h / 2f), w, h, screenW, screenH);
        c.roundRect(at[0], at[1], w, h, 6f, Appearance.tint(Theme.GRAD_TOP));
        c.roundRect(at[0], at[1], w, h, 6f, Appearance.tint(Theme.ACCENT_GLOW));
        c.roundRectGradient(at[0] + 1, at[1] + 1, w - 2, h - 2, 5.5f,
                Appearance.tint(Theme.GRAD_TOP), Appearance.tint(Theme.GRAD_BOTTOM));
        c.icon(Icons.SWORD, at[0] + 8, at[1] + (h - 8.5f) / 2f, 8.5f, 0xFFFFFFFF);
        c.text(label, at[0] + 22, at[1] + (h - c.textHeight(7.6f)) / 2f, 7.6f, true, 0xFFFFFFFF);
        record("combo", at[0], at[1], w, h);
    }

    private static String countText(int count) {
        if (count >= 10000) {
            return Math.round(count / 1000f) + "k";
        }
        if (count >= 1000) {
            return String.format(Locale.ROOT, "%.1fk", count / 1000f);
        }
        return String.valueOf(count);
    }

    private static String duration(int seconds) {
        int minutes = seconds / 60;
        if (minutes >= 60) {
            return (minutes / 60) + "h " + (minutes % 60) + "m";
        }
        if (minutes >= 1) {
            return minutes + "m";
        }
        return seconds + "s";
    }

    private static char itemIcon(String kind) {
        return switch (kind) {
            case "Totems" -> Icons.SHIELD;
            case "Pearls" -> Icons.SPARKLE;
            case "Arrows" -> Icons.ARROW_UP_RIGHT;
            case "Blocks" -> Icons.CUBE;
            default -> Icons.HEART;
        };
    }

    private static int itemColor(String kind) {
        return switch (kind) {
            case "Pearls" -> Theme.ACCENT2;
            case "Gapples" -> Theme.YELLOW;
            case "Arrows" -> Theme.TEXT_DIM;
            case "Blocks" -> Theme.YELLOW;
            default -> Theme.RED;
        };
    }

    private void keystrokes(Canvas c, int screenW, int screenH, HudData data) {
        float keySize = 17f;
        float gap = 3f;
        float blockW = keySize * 3 + gap * 2;
        boolean mouse = bool("keystrokes", "mouse", true);
        boolean shift = bool("keystrokes", "shift", true);
        float blockH = keySize * 3 + gap * 2 + (shift ? keySize + gap : 0f) + (mouse ? keySize + gap : 0f);
        float[] at = place("keystrokes", screenW - PAD - blockW, screenH - PAD - blockH,
                blockW, blockH, screenW, screenH);
        float x = at[0];
        float y = at[1];

        key(c, x + keySize + gap, y, keySize, "W", data.keyDown(87));
        key(c, x, y + keySize + gap, keySize, "A", data.keyDown(65));
        key(c, x + keySize + gap, y + keySize + gap, keySize, "S", data.keyDown(83));
        key(c, x + (keySize + gap) * 2, y + keySize + gap, keySize, "D", data.keyDown(68));
        key(c, x, y + (keySize + gap) * 2, blockW, "SPACE", data.keyDown(32));
        if (shift) {
            key(c, x, y + (keySize + gap) * 3, blockW, "SHIFT", data.keyDown(340) || data.keyDown(344));
        }
        if (mouse) {
            float half = (blockW - gap) / 2f;
            float mouseY = y + (keySize + gap) * (shift ? 4f : 3f);
            cpsKey(c, x, mouseY, half, keySize, "LMB", data.cpsLeft(), data.mouseDown(0));
            cpsKey(c, x + half + gap, mouseY, half, keySize, "RMB", data.cpsRight(), data.mouseDown(1));
        }
        record("keystrokes", x, y, blockW, blockH);
    }

    /** Mouse button with its click count, lit while the button is held. */
    private void cpsKey(Canvas c, float x, float y, float w, float h, String label, int cps, boolean down) {
        if (down) {
            c.roundRectGradient(x, y, w, h, 4.5f, Appearance.tint(Theme.GRAD_TOP),
                    Appearance.tint(Theme.GRAD_BOTTOM));
            c.textCentered(label + " " + cps, x + w / 2f, y + (h - c.textHeight(6.2f)) / 2f, 6.2f, true,
                    0xFFFFFFFF);
            return;
        }
        c.roundRect(x, y, w, h, 4.5f, Appearance.tint(0xB80B0D12));
        c.roundRect(x, y, w, h, 4.5f, Appearance.tint(0x2A232936));
        c.roundRect(x + 1, y + 1, w - 2, h - 2, 4f, Appearance.tint(0xB80B0D12));
        c.textCentered(label + " " + cps, x + w / 2f, y + (h - c.textHeight(6.2f)) / 2f, 6.2f, true,
                cps > 0 ? Theme.TEXT : Theme.TEXT_DIM);
    }

    private void key(Canvas c, float x, float y, float w, String label, boolean down) {
        float h = 17f;
        if (down) {
            c.roundRectGradient(x, y, w, h, 4.5f, Appearance.tint(Theme.GRAD_TOP), Appearance.tint(Theme.GRAD_BOTTOM));
            c.textCentered(label, x + w / 2f, y + (h - c.textHeight(6.8f)) / 2f, 6.8f, true, 0xFFFFFFFF);
        } else {
            c.roundRect(x, y, w, h, 4.5f, Appearance.tint(0xB80B0D12));
            c.roundRect(x, y, w, h, 4.5f, Appearance.tint(0x2A232936));
            c.roundRect(x + 1, y + 1, w - 2, h - 2, 4f, Appearance.tint(0xB80B0D12));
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
        boolean percent = bool("armor", "percent", true);
        // room under each slot for the percentage, so the bar stays readable
        float labelH = percent ? 7.5f : 0f;
        float panelH = slot + 6 + labelH;
        float w = gear.size() * slot + (gear.size() - 1) * gap;
        // default: centred just above the hotbar, clear of the chat box
        float[] at = place("armor", Math.round(screenW / 2f - w / 2f), screenH - 62f - labelH, w + 6, panelH,
                screenW, screenH);
        float x = at[0] + 3f;
        float y = at[1] + 3f;
        c.roundRect(x - 3, y - 3, w + 6, panelH, 6f, Appearance.tint(0xC60B0D12));
        c.roundRect(x - 3, y - 3, w + 6, panelH, 6f, Appearance.tint(0x2A232936));
        c.roundRect(x - 2, y - 2, w + 4, panelH - 2, 5.5f, Appearance.tint(0xC60B0D12));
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
                boolean breaking = dur < 0.1f;
                if (breaking) {
                    // about to break: a red edge and a filled badge, readable at a glance
                    c.rect(sx, y - 1.6f, slot, 1.4f, 0xFFE5484D);
                }
                if (percent) {
                    String pct = Math.round(dur * 100f) + "%";
                    if (breaking) {
                        float tw = c.textWidth(pct, 6f, true) + 6f;
                        c.roundRect(sx + slot / 2f - tw / 2f, y + slot + 0.5f, tw, 9f, 4.5f, 0xFFE5484D);
                        c.textCentered(pct, sx + slot / 2f, y + slot + 1.4f, 6f, true, 0xFF14161A);
                    } else {
                        c.textCentered(pct, sx + slot / 2f, y + slot + 1.5f, 6f, false, color);
                    }
                }
            }
        }
        record("armor", at[0], at[1], w + 6, panelH);
    }

    /** Small chip under the crosshair while the zoom key is held. */
    private void zoomIndicator(Canvas c, int screenW, int screenH, float factor) {
        if (factor <= 1.01f) {
            return;
        }
        String value = String.format(Locale.ROOT, "%.1fx", factor);
        float labelW = c.textWidth("ZOOM", 6.4f, true);
        float valueW = c.textWidth(value, 6.4f, false);
        float w = labelW + valueW + 36f;
        float h = 17f;
        float x = screenW / 2f - w / 2f;
        float y = screenH / 2f + 17f;
        c.roundRect(x, y, w, h, 5f, Appearance.tint(0xC60B0D12));
        c.roundRect(x, y, w, h, 5f, Appearance.tint(0x2A232936));
        c.roundRect(x + 1, y + 1, w - 2, h - 2, 4.5f, Appearance.tint(0xC60B0D12));
        c.icon(Icons.SEARCH, x + 8, y + (h - 8.5f) / 2f, 8.5f, Theme.ACCENT);
        float baseline = y + (h - c.textHeight(6.4f)) / 2f;
        c.text("ZOOM", x + 22, baseline, 6.4f, true, Theme.TEXT);
        c.text(value, x + 22 + labelW + 4, baseline, 6.4f, false, Theme.TEXT_MUTED);
    }

    /**
     * Active effects as one compact card: a coloured dot, the effect with its
     * level and the time left. Beneficial first, soonest to run out on top.
     */
    private void potions(Canvas c, float colX, float colY, int screenW, int screenH, HudData data) {
        String show = mode("potionstatus", "show", "All");
        List<HudData.Effect> effects = new ArrayList<>();
        for (HudData.Effect effect : data.effects()) {
            boolean harmful = effect.kind() == HudData.Effect.Kind.HARMFUL;
            if (show.equals("Buffs") && harmful) {
                continue;
            }
            if (show.equals("Debuffs") && !harmful) {
                continue;
            }
            effects.add(effect);
        }
        if (effects.isEmpty()) {
            return;
        }
        effects.sort(Comparator.comparingInt((HudData.Effect effect) -> effect.kind().ordinal())
                .thenComparingInt(effect -> effect.seconds() < 0 ? Integer.MAX_VALUE : effect.seconds())
                .thenComparing(HudData.Effect::name));
        int shown = Math.min(6, effects.size());
        float rowH = 12.5f;
        // at a large HUD scale the column can run out of room: drop the least
        // urgent rows instead of letting the card collide with the pills above
        float available = screenH - colY - 4f;
        while (shown > 2 && 5f + shown * rowH + (effects.size() > shown ? 10f : 0f) + 3f > available) {
            shown--;
        }
        long now = System.currentTimeMillis();
        boolean alert = bool("potionstatus", "alert", true);
        boolean urgent = false;
        for (int i = 0; i < shown; i++) {
            int seconds = effects.get(i).seconds();
            if (seconds >= 0 && seconds <= 5) {
                urgent = true;
                break;
            }
        }
        float needed = 0;
        for (int i = 0; i < shown; i++) {
            HudData.Effect effect = effects.get(i);
            boolean expiring = effect.seconds() >= 0 && effect.seconds() <= 10;
            needed = Math.max(needed, c.textWidth(effectLabel(effect), 7f, true)
                    + c.textWidth(effectTime(effect), 6.2f, expiring) + 30f);
        }
        float w = Math.max(108f, needed);
        float overflow = effects.size() > shown ? 10f : 0f;
        float h = 5f + shown * rowH + overflow + 3f;
        float[] at = place("potionstatus", colX, colY, w, h, screenW, screenH);
        if (alert && urgent) {
            // a soft red halo around the whole card, pulsing with the timer
            float pulse = (float) (0.5 + 0.5 * Math.sin(now / 130.0));
            c.roundRect(at[0] - 1.5f, at[1] - 1.5f, w + 3f, h + 3f, 6f,
                    Appearance.tint(Theme.scaleAlpha(0xFFE5484D, 0.18f + 0.5f * pulse)));
        }
        c.roundRect(at[0], at[1], w, h, 5f, Appearance.tint(0xC60B0D12));
        c.roundRect(at[0], at[1], w, h, 5f, Appearance.tint(0x2A232936));
        c.roundRect(at[0] + 1, at[1] + 1, w - 2, h - 2, 4.5f, Appearance.tint(0xC60B0D12));

        float y = at[1] + 5f;
        for (int i = 0; i < shown; i++) {
            HudData.Effect effect = effects.get(i);
            String time = effectTime(effect);
            boolean expiring = effect.seconds() >= 0 && effect.seconds() <= 10;
            boolean hot = effect.seconds() >= 0 && effect.seconds() <= 5;
            if (expiring) {
                // a soft wash behind the row makes a nearly-gone effect stand out
                c.roundRect(at[0] + 4, y - 1.2f, w - 8, rowH - 1.6f, 4f,
                        Appearance.tint(hot ? 0x26E5484D : 0x14E5484D));
            }
            float labelSpace = w - 16f - 8f - c.textWidth(time, 6.2f, expiring) - 8f;
            float dot = 3.6f;
            if (hot) {
                float pulse = (float) (0.5 + 0.5 * Math.sin(now / 110.0));
                dot = 3.2f + pulse * 1.6f;
            }
            c.roundRect(at[0] + 8 + (3.6f - dot) / 2f, y + 3.2f + (3.6f - dot) / 2f, dot, dot, dot / 2f,
                    effectColor(effect.kind()));
            c.text(c.fit(effectLabel(effect), labelSpace, 7f, true), at[0] + 16, y, 7f, true, Theme.TEXT);
            c.textRight(time, at[0] + w - 8, y + 0.6f, 6.2f, expiring, effectTimeColor(effect, now));
            y += rowH;
        }
        if (overflow > 0) {
            c.text("+" + (effects.size() - shown) + " more", at[0] + 16, y, 6f, false, Theme.TEXT_MUTED);
        }
        record("potionstatus", at[0], at[1], w, h);
    }

    private static String effectLabel(HudData.Effect effect) {
        int level = effect.amplifier() + 1;
        if (level <= 1) {
            return effect.name();
        }
        return effect.name() + " " + switch (level) {
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(level);
        };
    }

    /** Minutes and seconds left, or "inf" for effects without a timer. */
    private static String effectTime(HudData.Effect effect) {
        int seconds = effect.seconds();
        if (seconds < 0) {
            return "inf";
        }
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** Muted normally, amber near the end, a red pulse in the last seconds. */
    private static int effectTimeColor(HudData.Effect effect, long now) {
        int seconds = effect.seconds();
        if (seconds < 0) {
            return Theme.TEXT_MUTED;
        }
        if (seconds <= 5) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(now / 110.0));
            return Theme.lerp(0xFFE5484D, 0xFFFF9BA0, pulse);
        }
        if (seconds <= 10) {
            return Theme.RED;
        }
        return seconds <= 30 ? Theme.YELLOW : Theme.TEXT_MUTED;
    }

    private static int effectColor(HudData.Effect.Kind kind) {
        return switch (kind) {
            case BENEFICIAL -> Theme.GREEN;
            case HARMFUL -> Theme.RED;
            case NEUTRAL -> Theme.ACCENT2;
        };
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

    private static boolean bool(String moduleId, String settingId, boolean fallback) {
        Module module = ModuleManager.get(moduleId);
        if (module == null) {
            return fallback;
        }
        for (Setting setting : module.settings()) {
            if (setting.id().equals(settingId) && setting instanceof BoolSetting flag) {
                return flag.get();
            }
        }
        return fallback;
    }

    private static float number(String moduleId, String settingId, float fallback) {
        Module module = ModuleManager.get(moduleId);
        if (module == null) {
            return fallback;
        }
        for (Setting setting : module.settings()) {
            if (setting.id().equals(settingId) && setting instanceof NumberSetting n) {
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
        for (Setting setting : module.settings()) {
            if (setting.id().equals(settingId) && setting instanceof ModeSetting m) {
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
