#!/usr/bin/env python3
"""
Vibecode UI font atlas generator.

Rasterises Inter (regular + semibold) and a hand-drawn icon set into small
alpha atlases that the mod draws with simple textured quads. Output:

    src/main/resources/assets/vibecode/font/ui_<size>_<weight>.png
    src/main/resources/assets/vibecode/font/ui_font.txt

The text format is deliberately trivial to parse on the Java side:

    atlas <path> <size> <ascent> <descent> <lineHeight> <texW> <texH>
    g <codepoint> <u0> <v0> <u1> <v1> <advance> <top>   # uv normalised, advance/top in px

Glyphs are rasterised at 2x the logical size (game GUI scale is usually 2),
then drawn at half size, which keeps text crisp in game and in previews.
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
OUT_DIR = os.path.join(ROOT, "src/main/resources/assets/vibecode/font")
FONT_PATH = os.path.expanduser("~/.tools/fonts/Inter.ttf")
SS = 4  # supersampling factor for icon drawing

SIZES = [6, 7, 8, 9, 10, 11, 12, 14, 16, 20, 26]
WEIGHTS = {"r": 450, "sb": 640}

# Icon glyphs live in the private use area and are drawn by hand below.
ICONS = {
    0xE000: "chevron_down",
    0xE001: "chevron_right",
    0xE002: "check",
    0xE003: "close",
    0xE004: "search",
    0xE005: "gear",
    0xE006: "bolt",
    0xE007: "sun",
    0xE008: "clock",
    0xE009: "target",
    0xE00A: "user",
    0xE00B: "shield",
    0xE00C: "eye",
    0xE00D: "plus",
    0xE00E: "minus",
    0xE00F: "palette",
    0xE010: "wifi",
    0xE011: "heart",
    0xE012: "cube",
    0xE013: "sliders",
    0xE014: "keyboard",
    0xE015: "mouse",
    0xE016: "monitor",
    0xE017: "compass",
    0xE018: "star",
    0xE019: "arrow_up_right",
    0xE01A: "reset",
    0xE01B: "layers",
    0xE01C: "map_pin",
    0xE01D: "sword",
    0xE01E: "crown",
    0xE01F: "sparkle",
    0xE020: "drag",
    0xE021: "power",
    0xE022: "chevron_left",
    0xE023: "chevron_up",
    0xE024: "flask",
}

EXTRA_CODEPOINTS = [
    0x2013, 0x2014, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2026,
    0x2190, 0x2191, 0x2192, 0x2193, 0x2713, 0x2715, 0x00B0, 0x00D7,
]


def codepoints():
    cps = list(range(0x20, 0x7F))
    cps += list(range(0xA0, 0x100))
    cps += EXTRA_CODEPOINTS
    cps += list(ICONS.keys())
    return sorted(set(cps))


def load_font(pixel_size, weight):
    font = ImageFont.truetype(FONT_PATH, pixel_size)
    try:
        font.set_variation_by_axes([14, weight])
    except Exception:
        pass
    return font


# ---------------------------------------------------------------- icon drawing

def _stroke(d, pts, w, color, joint="curve"):
    d.line(pts, fill=color, width=int(round(w)), joint=joint)
    r = w / 2.0
    for p in (pts[0], pts[-1]):
        d.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=color)


def draw_icon(name, size, color=(255, 255, 255, 255)):
    """Draw one icon into a fresh `size`x`size` image (already downsampled)."""
    big = size * SS
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    u = big / 24.0          # 24 unit design grid
    w = 2.8 * u             # stroke width (bold enough to survive small sizes)
    c = color

    def P(x, y):
        return (x * u, y * u)

    if name == "chevron_down":
        _stroke(d, [P(6, 9.5), P(12, 15.5), P(18, 9.5)], w, c)
    elif name == "chevron_right":
        _stroke(d, [P(9.5, 6), P(15.5, 12), P(9.5, 18)], w, c)
    elif name == "chevron_left":
        _stroke(d, [P(14.5, 6), P(8.5, 12), P(14.5, 18)], w, c)
    elif name == "chevron_up":
        _stroke(d, [P(6, 15), P(12, 9), P(18, 15)], w, c)
    elif name == "check":
        _stroke(d, [P(5, 12.8), P(10, 17.5), P(19, 6.5)], w, c)
    elif name == "close":
        _stroke(d, [P(6.5, 6.5), P(17.5, 17.5)], w, c)
        _stroke(d, [P(17.5, 6.5), P(6.5, 17.5)], w, c)
    elif name == "search":
        d.ellipse([2.8 * u, 2.8 * u, 16.2 * u, 16.2 * u], outline=c, width=int(round(w)))
        _stroke(d, [P(15.0, 15.0), P(20.6, 20.6)], w * 1.15, c)
    elif name == "gear":
        cx, cy, r = 12 * u, 12 * u, 6.4 * u
        for i in range(4):
            a = i * math.pi / 2 + math.pi / 4
            d.line([(cx + math.cos(a) * r, cy + math.sin(a) * r),
                    (cx + math.cos(a) * (r + 3.2 * u), cy + math.sin(a) * (r + 3.2 * u))],
                   fill=c, width=int(round(w * 1.2)))
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=c, width=int(round(w)))
        d.ellipse([cx - 2.0 * u, cy - 2.0 * u, cx + 2.0 * u, cy + 2.0 * u], fill=c)
    elif name == "bolt":
        d.polygon([P(15.0, 2.2), P(5.4, 13.6), P(10.8, 13.6), P(9.4, 21.8), P(18.6, 10.2), P(13.2, 10.2)], fill=c)
    elif name == "sun":
        # brightness glyph: circle with a filled half, stays readable at 10px
        d.ellipse([3.8 * u, 3.8 * u, 20.2 * u, 20.2 * u], outline=c, width=int(round(w)))
        d.pieslice([3.8 * u, 3.8 * u, 20.2 * u, 20.2 * u], 270, 90, fill=c)
    elif name == "clock":
        d.ellipse([3 * u, 3 * u, 21 * u, 21 * u], outline=c, width=int(round(w)))
        _stroke(d, [P(12, 7.5), P(12, 12.6), P(16.2, 14.6)], w, c)
    elif name == "target":
        d.ellipse([3.2 * u, 3.2 * u, 20.8 * u, 20.8 * u], outline=c, width=int(round(w * 0.95)))
        d.ellipse([9.2 * u, 9.2 * u, 14.8 * u, 14.8 * u], fill=c)
    elif name == "user":
        d.ellipse([8.4 * u, 3.4 * u, 15.6 * u, 10.6 * u], outline=c, width=int(round(w)))
        d.arc([3.6 * u, 12.6 * u, 20.4 * u, 26 * u], 180, 360, fill=c, width=int(round(w)))
    elif name == "shield":
        d.polygon([P(12, 3.2), P(20, 6.4), P(20, 12.4), P(12, 21), P(4, 12.4), P(4, 6.4)], outline=c, width=int(round(w)))
        _stroke(d, [P(8.4, 12), P(11, 14.6), P(15.8, 9.2)], w * 0.8, c)
    elif name == "eye":
        # lens outline + pupil: reads clearly from 10px upwards
        d.arc([2.4 * u, 2.4 * u, 21.6 * u, 21.6 * u], 200, 340, fill=c, width=int(round(w * 0.9)))
        d.arc([2.4 * u, 2.4 * u, 21.6 * u, 21.6 * u], 20, 160, fill=c, width=int(round(w * 0.9)))
        d.ellipse([9.6 * u, 9.6 * u, 14.4 * u, 14.4 * u], fill=c)
    elif name == "plus":
        _stroke(d, [P(12, 5.5), P(12, 18.5)], w, c)
        _stroke(d, [P(5.5, 12), P(18.5, 12)], w, c)
    elif name == "minus":
        _stroke(d, [P(5.5, 12), P(18.5, 12)], w, c)
    elif name == "palette":
        d.ellipse([3 * u, 3 * u, 21 * u, 21 * u], outline=c, width=int(round(w)))
        for (x, y), col in zip([(8.4, 8.6), (15.6, 8.6), (15.4, 15.4)], [c, c, c]):
            d.ellipse([x * u - 1.5 * u, y * u - 1.5 * u, x * u + 1.5 * u, y * u + 1.5 * u], fill=col)
    elif name == "wifi":
        for r in (4.6, 9.4):
            d.arc([12 * u - r * u, 15.2 * u - r * u, 12 * u + r * u, 15.2 * u + r * u],
                  212, 328, fill=c, width=int(round(w * 1.1)))
        d.ellipse([10.4 * u, 15.8 * u, 13.6 * u, 19.0 * u], fill=c)
    elif name == "heart":
        d.pieslice([3.0 * u, 3.6 * u, 12.6 * u, 13.4 * u], 140, 360, fill=c)
        d.pieslice([11.4 * u, 3.6 * u, 21.0 * u, 13.4 * u], 180, 40, fill=c)
        d.polygon([P(3.2, 9.6), P(12, 21.4), P(20.8, 9.6)], fill=c)
    elif name == "cube":
        top = [P(12, 2.6), P(20.6, 7.4), P(12, 12.2), P(3.4, 7.4)]
        d.polygon(top, outline=c, width=max(2, int(round(w * 0.85))))
        _stroke(d, [P(3.4, 7.4), P(3.4, 16.6), P(12, 21.4), P(20.6, 16.6), P(20.6, 7.4)], w * 0.85, c)
        _stroke(d, [P(12, 12.2), P(12, 21.4)], w * 0.85, c)
    elif name == "sliders":
        for y, x in ((7.4, 15.6), (16.6, 8.4)):
            d.line([(3.4 * u, y * u), (20.6 * u, y * u)], fill=c, width=int(round(w * 0.85)))
            d.rounded_rectangle([x * u - 2.4 * u, y * u - 2.4 * u, x * u + 2.4 * u, y * u + 2.4 * u],
                                radius=0.9 * u, fill=c)
    elif name == "keyboard":
        d.rounded_rectangle([2.6 * u, 6 * u, 21.4 * u, 18 * u], radius=2.6 * u, outline=c, width=int(round(w * 0.8)))
        for row in range(2):
            for col in range(5):
                x = (5.4 + col * 3.4) * u
                y = (9.2 + row * 3.0) * u
                d.ellipse([x - 0.85 * u, y - 0.85 * u, x + 0.85 * u, y + 0.85 * u], fill=c)
    elif name == "mouse":
        d.rounded_rectangle([7 * u, 2.6 * u, 17 * u, 21.4 * u], radius=5 * u, outline=c, width=int(round(w)))
        _stroke(d, [P(12, 7.4), P(12, 10.4)], w * 0.8, c)
    elif name == "monitor":
        d.rounded_rectangle([2.6 * u, 4.2 * u, 21.4 * u, 16.4 * u], radius=2.4 * u, outline=c, width=int(round(w)))
        _stroke(d, [P(12, 16.6), P(12, 20)], w * 0.8, c)
        _stroke(d, [P(8, 20.4), P(16, 20.4)], w * 0.8, c)
    elif name == "compass":
        d.ellipse([3 * u, 3 * u, 21 * u, 21 * u], outline=c, width=int(round(w * 0.9)))
        d.polygon([P(15.6, 8.4), P(12.8, 12.8), P(8.4, 15.6), P(11.2, 11.2)], fill=c)
    elif name == "star":
        pts = []
        for i in range(10):
            a = -math.pi / 2 + i * math.pi / 5
            r = 9.4 if i % 2 == 0 else 4.1
            pts.append(P(12 + math.cos(a) * r, 12 + math.sin(a) * r))
        d.polygon(pts, fill=c)
    elif name == "arrow_up_right":
        _stroke(d, [P(7, 17), P(17, 7)], w, c)
        _stroke(d, [P(9.6, 7), P(17, 7), P(17, 14.4)], w, c)
    elif name == "reset":
        d.arc([4 * u, 4 * u, 20 * u, 20 * u], 40, 330, fill=c, width=int(round(w)))
        d.polygon([P(15.4, 2.6), P(19.8, 7.4), P(14.2, 8.4)], fill=c)
    elif name == "layers":
        for i, y in enumerate([8.4, 13.0, 17.4]):
            d.polygon([P(12, y - 4.6), P(20.2, y), P(12, y + 4.6), P(3.8, y)],
                      outline=c, width=max(2, int(round(w * 0.7))))
    elif name == "map_pin":
        d.ellipse([5.0 * u, 2.4 * u, 19.0 * u, 16.4 * u], fill=c)
        d.polygon([P(7.0, 11.6), P(17.0, 11.6), P(12, 21.4)], fill=c)
        d.ellipse([9.4 * u, 6.8 * u, 14.6 * u, 12.0 * u], fill=(0, 0, 0, 0))
    elif name == "sword":
        _stroke(d, [P(18.6, 4.2), P(9.6, 13.2)], w, c)
        _stroke(d, [P(12.4, 16.4), P(7.6, 11.6)], w * 0.9, c)
        _stroke(d, [P(6.6, 14.6), P(9.4, 17.4)], w * 0.9, c)
        _stroke(d, [P(9.4, 17.4), P(5.6, 21.0)], w, c)
    elif name == "crown":
        d.polygon([P(3.6, 18.4), P(3.6, 7.4), P(8.4, 11.6), P(12, 5.6), P(15.6, 11.6), P(20.4, 7.4), P(20.4, 18.4)], fill=c)
    elif name == "sparkle":
        d.polygon([P(12, 2.4), P(14.2, 9.8), P(21.6, 12), P(14.2, 14.2), P(12, 21.6), P(9.8, 14.2), P(2.4, 12), P(9.8, 9.8)], fill=c)
    elif name == "drag":
        for y in (8.0, 12.0, 16.0):
            for x in (9.2, 14.8):
                d.ellipse([x * u - 1.1 * u, y * u - 1.1 * u, x * u + 1.1 * u, y * u + 1.1 * u], fill=c)
    elif name == "power":
        d.arc([4 * u, 5 * u, 20 * u, 21 * u], 300, 240, fill=c, width=int(round(w)))
        _stroke(d, [P(12, 2.6), P(12, 11.4)], w, c)
    elif name == "flask":
        # round-bottom potion: cap, neck, bulb and the brew inside it
        _stroke(d, [P(7.8, 3.4), P(16.2, 3.4)], w, c)
        _stroke(d, [P(9.7, 3.4), P(9.7, 9.0)], w, c)
        _stroke(d, [P(14.3, 3.4), P(14.3, 9.0)], w, c)
        d.ellipse([5.2 * u, 8.2 * u, 18.8 * u, 21.8 * u], outline=c, width=int(round(w)))
        d.chord([6.6 * u, 9.6 * u, 17.4 * u, 20.4 * u], 25, 155, fill=c)
    else:
        raise ValueError(name)

    return img.resize((size, size), Image.LANCZOS)


# ---------------------------------------------------------------- atlas packing

def build_atlas(size, weight_key, weight_axis):
    """Rasterise every glyph at 2x the logical size and pack into one atlas."""
    dev = int(round(size * 2))
    font = load_font(dev, weight_axis)
    ascent, descent = font.getmetrics()

    glyph_imgs = {}
    metrics = {}

    for cp in codepoints():
        ch = chr(cp)
        if cp in ICONS:
            img = draw_icon(ICONS[cp], dev)
            bbox = img.getbbox()
            advance = dev * 1.0
            if bbox is None:
                continue
            glyph_imgs[cp] = (img.crop(bbox), bbox[2] - bbox[0], bbox[3] - bbox[1], 0)
            continue

        try:
            if not font.getmask(ch).getbbox():
                advance = font.getlength(ch)
                metrics[cp] = (0, 0, 0, 0, advance, 0)
                continue
        except Exception:
            continue

        advance = float(font.getlength(ch))
        bbox = font.getbbox(ch)  # (x0, y0, x1, y1) relative to origin at ascender top
        if bbox is None or bbox[2] <= bbox[0]:
            metrics[cp] = (0, 0, 0, 0, advance, 0)
            continue
        pad = 1
        x0, y0, x1, y1 = bbox[0] - pad, bbox[1] - pad, bbox[2] + pad, bbox[3] + pad
        img = Image.new("L", (x1 - x0, y1 - y0), 0)
        ImageDraw.Draw(img).text((-x0, -y0), ch, font=font, fill=255)
        top = ascent - y0  # pixels above baseline
        glyph_imgs[cp] = (img, advance, top, ascent)

    # shelf packing
    width = 512
    pad = 2
    x = pad
    y = pad
    row_h = 0
    placed = {}
    for cp, (img, advance, top, _) in glyph_imgs.items():
        w, h = img.size
        if x + w + pad > width:
            x = pad
            y += row_h + pad
            row_h = 0
        placed[cp] = (x, y, w, h, advance, top, img)
        x += w + pad
        row_h = max(row_h, h)
    height = 1
    while height < y + row_h + pad:
        height *= 2

    atlas = Image.new("L", (width, height), 0)
    entries = {}
    for cp, (px, py, w, h, advance, top, img) in placed.items():
        atlas.paste(img, (px, py))
        entries[cp] = (px, py, w, h, advance, top)

    for cp, entry in metrics.items():
        if cp not in entries:
            entries[cp] = entry

    name = f"ui_{size}_{weight_key}.png"
    rgba = Image.new("RGBA", atlas.size, (255, 255, 255, 0))
    rgba.putalpha(atlas)
    rgba.save(os.path.join(OUT_DIR, name))
    width_px, height_px = atlas.size
    return name, size, ascent, descent, ascent + descent, entries, width_px, height_px


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    lines = ["# Vibecode UI font atlas -- generated by tools/gen_font.py"]
    for size in SIZES:
        for key, axis in WEIGHTS.items():
            name, sz, ascent, descent, line, entries, tw, th = build_atlas(size, key, axis)
            lines.append(f"atlas {name} {sz} {ascent} {descent} {line} {tw} {th}")
            for cp, (x, y, w, h, adv, top) in sorted(entries.items()):
                u0, v0 = x / tw, y / th
                u1, v1 = (x + w) / tw, (y + h) / th
                lines.append(f"g {cp} {u0:.6f} {v0:.6f} {u1:.6f} {v1:.6f} {adv:.2f} {top:.2f}")
            print(f"{name}: {len(entries)} glyphs, {sz}")
    out = os.path.join(OUT_DIR, "ui_font.txt")
    with open(out, "w") as f:
        f.write("\n".join(lines) + "\n")
    print("wrote", out)


if __name__ == "__main__":
    main()
