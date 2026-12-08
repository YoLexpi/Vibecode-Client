#!/usr/bin/env python3
"""
Vibecode UI asset generator.

Produces:
  src/main/resources/assets/vibecode/ui/corner_<r>.png   antialiased corner sprites
  src/main/resources/assets/vibecode/icon.png           mod list icon
  docs/icon.png                                         marketing icon
  docs/banner.png                                       repository banner

Corners are drawn as a 2x2 grid of quarter discs (top-left, top-right,
bottom-left, bottom-right) so the renderer only ever needs un-rotated quads.
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
RES = os.path.join(ROOT, "src/main/resources/assets/vibecode")
UI = os.path.join(RES, "ui")
DOCS = os.path.join(ROOT, "docs")
FONT = os.path.expanduser("~/.tools/fonts/Inter.ttf")

RADII = [3, 4, 5, 6, 7, 8, 10, 12, 14, 16, 20, 24, 28]
SUPER = 8  # supersampling per logical pixel


def corner_sprite(radius):
    """2x2 grid of quarter discs, each cell SUPPLYx SUPPLY px of alpha."""
    r = radius * SUPER
    size = r * 2
    img = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(img)
    # top-left disc
    d.pieslice([0, 0, 2 * r, 2 * r], 180, 270, fill=255)
    # top-right disc
    d.pieslice([size - 2 * r, 0, size, 2 * r], 270, 360, fill=255)
    # bottom-left disc
    d.pieslice([0, size - 2 * r, 2 * r, size], 90, 180, fill=255)
    # bottom-right disc
    d.pieslice([size - 2 * r, size - 2 * r, size, size], 0, 90, fill=255)
    small = img.resize((radius * 4, radius * 4), Image.LANCZOS)
    rgba = Image.new("RGBA", small.size, (255, 255, 255, 0))
    rgba.putalpha(small)
    return rgba


def rounded(size, radius, color):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, size - 1, size - 1], radius=radius, fill=color)
    return img


def gradient_square(size, c1, c2, radius):
    base = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    grad = Image.new("RGBA", (size, size))
    px = grad.load()
    for y in range(size):
        for x in range(size):
            t = (x + y) / (2 * size)
            px[x, y] = (
                int(c1[0] + (c2[0] - c1[0]) * t),
                int(c1[1] + (c2[1] - c1[1]) * t),
                int(c1[2] + (c2[2] - c1[2]) * t),
                255,
            )
    mask = rounded(size, radius, (255, 255, 255, 255)).split()[3]
    base.paste(grad, (0, 0), mask)
    return base


def make_icon(size, radius_ratio=0.24):
    c1, c2 = (0x8B, 0x5C, 0xF6), (0x22, 0xD3, 0xEE)
    img = gradient_square(size, c1, c2, int(size * radius_ratio))

    # inner sheen
    sheen = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ds = ImageDraw.Draw(sheen)
    ds.ellipse([-size * 0.3, -size * 0.75, size * 1.3, size * 0.35], fill=(255, 255, 255, 34))
    mask = rounded(size, int(size * radius_ratio), (255, 255, 255, 255)).split()[3]
    img = Image.alpha_composite(img, Image.composite(sheen, Image.new("RGBA", (size, size), (0, 0, 0, 0)), mask))

    # bold V mark
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(FONT, int(size * 0.70))
    try:
        f.set_variation_by_axes([14, 700])
    except Exception:
        pass
    text = "V"
    bbox = d.textbbox((0, 0), text, font=f)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    d.text(((size - tw) / 2 - bbox[0], (size - th) / 2 - bbox[1] - size * 0.02), text, font=f,
           fill=(255, 255, 255, 245))
    return img


def load_font(size, weight):
    f = ImageFont.truetype(FONT, size)
    try:
        f.set_variation_by_axes([14, weight])
    except Exception:
        pass
    return f


def make_banner():
    W, H = 1280, 400
    img = Image.new("RGBA", (W, H), (0x08, 0x0A, 0x0F, 255))
    d = ImageDraw.Draw(img)

    # soft accent glows
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([-260, -320, 520, 380], fill=(0x8B, 0x5C, 0xF6, 90))
    gd.ellipse([W - 420, 120, W + 220, H + 320], fill=(0x22, 0xD3, 0xEE, 70))
    glow = glow.filter(ImageFilter.GaussianBlur(150))
    img = Image.alpha_composite(img, glow)

    icon = make_icon(168)
    img.alpha_composite(icon, (86, 116))

    d = ImageDraw.Draw(img)
    title = load_font(96, 700)
    sub = load_font(34, 450)
    tag = load_font(24, 640)

    d.text((288, 128), "VIBECODE", font=title, fill=(243, 245, 250, 255))
    d.text((292, 238), "A modern client for Minecraft 1.21.11", font=sub, fill=(0x98, 0xA2, 0xB6, 255))

    chip_text = "ROUNDED UI   /   CUSTOM FONT   /   30+ MODULES"
    bbox = d.textbbox((0, 0), chip_text, font=tag)
    cw, ch = bbox[2] - bbox[0], bbox[3] - bbox[1]
    chip = Image.new("RGBA", (cw + 56, ch + 34), (0, 0, 0, 0))
    cd = ImageDraw.Draw(chip)
    cd.rounded_rectangle([0, 0, cw + 55, ch + 33], radius=17, fill=(0x8B, 0x5C, 0xF6, 46),
                         outline=(0x8B, 0x5C, 0xF6, 150), width=2)
    img.alpha_composite(chip, (292, 302))
    d.text((320, 314), chip_text, font=tag, fill=(0xDD, 0xD3, 0xFF, 255))
    return img


def main():
    os.makedirs(UI, exist_ok=True)
    os.makedirs(DOCS, exist_ok=True)
    for r in RADII:
        corner_sprite(r).save(os.path.join(UI, f"corner_{r}.png"))
    icon = make_icon(512)
    icon.save(os.path.join(RES, "icon.png"))
    icon.resize((256, 256), Image.LANCZOS).save(os.path.join(DOCS, "icon.png"))
    make_banner().save(os.path.join(DOCS, "banner.png"))
    print("generated corners, icon and banner")


if __name__ == "__main__":
    main()
