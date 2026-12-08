package dev.vibecode.render;

import dev.vibecode.ui.Canvas;
import dev.vibecode.ui.UiFont;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Canvas implementation on top of Minecraft's DrawContext. */
public final class McCanvas implements Canvas {
    private static final int[] RADII = {3, 4, 5, 6, 7, 8, 10, 12, 14, 16, 20, 24, 28};

    private final DrawContext ctx;
    private final UiFont font = UiFont.INSTANCE;
    private final List<float[]> clips = new ArrayList<>();

    public McCanvas(DrawContext ctx) {
        this.ctx = ctx;
    }

    private static int color(int argb) {
        return argb;
    }

    @Override
    public void rect(float x, float y, float w, float h, int argb) {
        if (w <= 0 || h <= 0) {
            return;
        }
        ctx.fill(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), color(argb));
    }

    @Override
    public void rectGradient(float x, float y, float w, float h, int topArgb, int bottomArgb) {
        if (w <= 0 || h <= 0) {
            return;
        }
        ctx.fillGradient(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), topArgb, bottomArgb);
    }

    @Override
    public void roundRect(float x, float y, float w, float h, float radius, int argb) {
        if (w <= 0 || h <= 0) {
            return;
        }
        if (radius < 1f) {
            rect(x, y, w, h, argb);
            return;
        }
        float r = Math.min(radius, Math.min(w, h) / 2f);
        int sprite = spriteFor(r);
        float drawRadius = r;
        // body
        rect(x + drawRadius - 0.5f, y, Math.max(1f, w - drawRadius * 2 + 1f), h, argb);
        rect(x, y + drawRadius - 0.5f, drawRadius, Math.max(1f, h - drawRadius * 2 + 1f), argb);
        rect(x + w - drawRadius, y + drawRadius - 0.5f, drawRadius, Math.max(1f, h - drawRadius * 2 + 1f), argb);
        // corners
        Identifier id = UiTextures.get("ui/corner_" + sprite + ".png");
        float d = drawRadius;
        drawCorner(id, x, y, d, 0f, 0f, argb);
        drawCorner(id, x + w - d, y, d, 0.5f, 0f, argb);
        drawCorner(id, x, y + h - d, d, 0f, 0.5f, argb);
        drawCorner(id, x + w - d, y + h - d, d, 0.5f, 0.5f, argb);
    }

    private void drawCorner(Identifier id, float x, float y, float size, float uOffset, float vOffset, int argb) {
        float texSize = size * 2f;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id,
                Math.round(x), Math.round(y),
                uOffset * texSize, vOffset * texSize,
                Math.round(size), Math.round(size),
                Math.round(texSize), Math.round(texSize), argb);
    }

    @Override
    public void roundRectGradient(float x, float y, float w, float h, float radius, int topArgb, int bottomArgb) {
        if (w <= 0 || h <= 0) {
            return;
        }
        if (radius < 1f) {
            rectGradient(x, y, w, h, topArgb, bottomArgb);
            return;
        }
        float r = Math.min(radius, Math.min(w, h) / 2f);
        int sprite = spriteFor(r);
        Identifier id = UiTextures.get("ui/corner_" + sprite + ".png");
        rectGradient(x + r - 0.5f, y, w - r * 2 + 1f, h, topArgb, bottomArgb);
        rectGradient(x, y + r - 0.5f, r, h - r * 2 + 1f, topArgb, bottomArgb);
        rectGradient(x + w - r, y + r - 0.5f, r, h - r * 2 + 1f, topArgb, bottomArgb);
        drawCorner(id, x, y, r, 0f, 0f, topArgb);
        drawCorner(id, x + w - r, y, r, 0.5f, 0f, topArgb);
        drawCorner(id, x, y + h - r, r, 0f, 0.5f, bottomArgb);
        drawCorner(id, x + w - r, y + h - r, r, 0.5f, 0.5f, bottomArgb);
    }

    @Override
    public void shadow(float x, float y, float w, float h, float radius, int argb, float spread) {
        int layers = 7;
        int baseAlpha = (argb >>> 24) & 0xFF;
        for (int i = layers; i >= 1; i--) {
            float grow = spread * i / layers;
            int alpha = (int) (baseAlpha * (1f - (float) i / (layers + 1.2f)) * 0.42f);
            if (alpha <= 0) {
                continue;
            }
            int c = (alpha << 24) | (argb & 0xFFFFFF);
            roundRect(x - grow, y - grow * 0.35f + grow * 0.5f, w + grow * 2, h + grow * 1.2f,
                    radius + grow, c);
        }
    }

    @Override
    public void text(String text, float x, float y, float size, boolean semibold, int argb) {
        if (text == null || text.isEmpty()) {
            return;
        }
        UiFont.Face face = font.face(size, semibold);
        if (face == null) {
            return;
        }
        Identifier id = UiTextures.get("font/" + face.texture);
        float scale = size / face.size;
        float baseline = y + face.ascentRatio * size;
        float pen = x;
        for (int i = 0; i < text.length(); i++) {
            int cp = text.codePointAt(i);
            if (Character.isSupplementaryCodePoint(cp)) {
                i++;
            }
            UiFont.Glyph glyph = face.glyphs.get(cp);
            if (glyph == null || glyph.empty()) {
                pen += (cp == ' ' ? face.spaceAdvance * 2f : face.spaceAdvance) * scale;
                continue;
            }
            float gw = (glyph.u1() - glyph.u0()) * face.texWidth * scale / 2f;
            float gh = (glyph.v1() - glyph.v0()) * face.texHeight * scale / 2f;
            float gy = baseline - glyph.top() * scale / 2f;
            if (gw >= 1f && gh >= 1f) {
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id,
                        Math.round(pen), Math.round(gy),
                        glyph.u0() * face.texWidth, glyph.v0() * face.texHeight,
                        Math.max(1, Math.round(gw)), Math.max(1, Math.round(gh)),
                        Math.round(face.texWidth), Math.round(face.texHeight), argb);
            }
            pen += glyph.advance() * scale / 2f;
        }
    }

    @Override
    public void icon(char icon, float x, float y, float size, int argb) {
        text(String.valueOf(icon), x, y, size, false, argb);
    }

    @Override
    public float textWidth(String text, float size, boolean semibold) {
        return font.width(text, size, semibold);
    }

    @Override
    public float textHeight(float size) {
        UiFont.Face face = font.face(size, false);
        if (face == null) {
            return size * 1.2f;
        }
        return face.lineHeight * (size / face.size) / 2f;
    }

    @Override
    public float ascent(float size) {
        UiFont.Face face = font.face(size, false);
        if (face == null) {
            return size * 0.78f;
        }
        return face.ascent * (size / face.size) / 2f;
    }

    @Override
    public void item(Object stack, float x, float y, float size) {
        if (!(stack instanceof net.minecraft.item.ItemStack itemStack) || itemStack.isEmpty()) {
            return;
        }
        float scale = size / 16f;
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(scale, scale);
        ctx.drawItem(itemStack, 0, 0);
        matrices.popMatrix();
    }

    @Override
    public void pushClip(float x, float y, float w, float h) {
        float x1 = x;
        float y1 = y;
        float x2 = x + w;
        float y2 = y + h;
        if (!clips.isEmpty()) {
            float[] parent = clips.get(clips.size() - 1);
            x1 = Math.max(x1, parent[0]);
            y1 = Math.max(y1, parent[1]);
            x2 = Math.min(x2, parent[2]);
            y2 = Math.min(y2, parent[3]);
        }
        clips.add(new float[]{x1, y1, x2, y2});
        ctx.enableScissor(Math.round(x1), Math.round(y1), Math.round(x2), Math.round(y2));
    }

    @Override
    public void popClip() {
        if (clips.isEmpty()) {
            return;
        }
        clips.remove(clips.size() - 1);
        ctx.disableScissor();
        if (!clips.isEmpty()) {
            float[] parent = clips.get(clips.size() - 1);
            ctx.enableScissor(Math.round(parent[0]), Math.round(parent[1]), Math.round(parent[2]), Math.round(parent[3]));
        }
    }

    private static int spriteFor(float radius) {
        int best = RADII[0];
        float bestDiff = Float.MAX_VALUE;
        for (int candidate : RADII) {
            float diff = Math.abs(candidate - radius);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = candidate;
            }
        }
        return best;
    }
}
