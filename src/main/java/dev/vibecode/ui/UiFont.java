package dev.vibecode.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the generated Vibecode font atlases (see tools/gen_font.py).
 * Pure data + metrics: no Minecraft types, so the GUI can also render offline.
 */
public final class UiFont {
    public static final UiFont INSTANCE = new UiFont();

    /** u0/v0/u1/v1 are normalised atlas coordinates; advance and top are atlas pixels. */
    public record Glyph(float u0, float v0, float u1, float v1, float advance, float top) {
        public boolean empty() {
            return u1 <= u0 || v1 <= v0;
        }
    }

    public static final class Face {
        public final String texture;
        public final float size;
        public final float ascent;
        public final float descent;
        public final float lineHeight;
        public final float texWidth;
        public final float texHeight;
        public final Map<Integer, Glyph> glyphs = new HashMap<>();
        public final float ascentRatio;
        public final float spaceAdvance;

        Face(String texture, float size, float ascent, float descent, float lineHeight,
             float texWidth, float texHeight) {
            this.texture = texture;
            this.size = size;
            this.ascent = ascent;
            this.descent = descent;
            this.lineHeight = lineHeight;
            this.texWidth = texWidth;
            this.texHeight = texHeight;
            // metrics are stored in device pixels (2x the logical size)
            this.ascentRatio = ascent / (size * 2f);
            this.spaceAdvance = size * 0.28f;
        }

        public float widthOf(Glyph glyph) {
            return glyph == null ? spaceAdvance : glyph.advance() / 2f;
        }
    }

    private final List<Face> faces = new ArrayList<>();
    private boolean loaded;

    private UiFont() {
    }

    public boolean loaded() {
        return loaded;
    }

    public void load(InputStream in) {
        faces.clear();
        Face current = null;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                if (parts[0].equals("atlas")) {
                    // atlas <path> <size> <ascent> <descent> <lineHeight> <texW> <texH>
                    current = new Face(parts[1],
                            Float.parseFloat(parts[2]),
                            Float.parseFloat(parts[3]),
                            Float.parseFloat(parts[4]),
                            Float.parseFloat(parts[5]),
                            Float.parseFloat(parts[6]),
                            Float.parseFloat(parts[7]));
                    faces.add(current);
                } else if (parts[0].equals("g") && current != null) {
                    if (parts.length < 8) {
                        continue;
                    }
                    Glyph glyph = new Glyph(
                            Float.parseFloat(parts[2]),
                            Float.parseFloat(parts[3]),
                            Float.parseFloat(parts[4]),
                            Float.parseFloat(parts[5]),
                            Float.parseFloat(parts[6]),
                            Float.parseFloat(parts[7]));
                    current.glyphs.put(Integer.parseInt(parts[1]), glyph);
                }
            }
            loaded = !faces.isEmpty();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read Vibecode font atlas", e);
        }
    }

    public List<Face> faces() {
        return faces;
    }

    /** Picks the atlas that best matches the requested logical size. */
    public Face face(float size, boolean semibold) {
        if (faces.isEmpty()) {
            return null;
        }
        Face best = faces.get(0);
        float bestScore = Float.MAX_VALUE;
        for (Face face : faces) {
            boolean faceBold = face.texture.contains("_sb");
            if (faceBold != semibold) {
                continue;
            }
            float score = Math.abs(face.size - size);
            if (score < bestScore) {
                bestScore = score;
                best = face;
            }
        }
        return best;
    }

    public float width(String text, float size, boolean semibold) {
        Face face = face(size, semibold);
        if (face == null || text == null) {
            return 0;
        }
        float scale = size / face.size;
        float total = 0;
        for (int i = 0; i < text.length(); i++) {
            int cp = text.codePointAt(i);
            if (Character.isHighSurrogate(text.charAt(i))) {
                i++;
            }
            Glyph glyph = face.glyphs.get(cp);
            if (glyph == null) {
                total += (cp == ' ' ? face.spaceAdvance * 2f : face.spaceAdvance) * scale;
            } else {
                total += glyph.advance() * scale / 2f;
            }
        }
        return total;
    }

    public Glyph glyph(float size, boolean semibold, int cp) {
        Face face = face(size, semibold);
        return face == null ? null : face.glyphs.get(cp);
    }

    public float ascent(float size) {
        Face face = face(size, false);
        return face == null ? size * 0.78f : face.ascentRatio * size;
    }
}
