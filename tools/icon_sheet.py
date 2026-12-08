#!/usr/bin/env python3
"""Renders an icon contact sheet to eyeball legibility at UI sizes."""
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_font as gf  # noqa: E402

SIZES = [9, 11, 13, 16, 24]
SCALE = 3
COLS = len(gf.ICONS)
CELL = 40


def main():
    rows = len(SIZES)
    w = COLS * CELL
    h = rows * CELL
    sheet = Image.new("RGBA", (w * SCALE, h * SCALE), (13, 15, 20, 255))
    d = ImageDraw.Draw(sheet)
    for r, size in enumerate(SIZES):
        for c, (cp, name) in enumerate(gf.ICONS.items()):
            icon = gf.draw_icon(name, size)
            x = c * CELL + (CELL - size) / 2
            y = r * CELL + (CELL - size) / 2
            sheet.alpha_composite(icon, (int(x * SCALE), int(y * SCALE)))
            d.rectangle([c * CELL * SCALE, r * CELL * SCALE,
                         c * CELL * SCALE + CELL * SCALE - 1, r * CELL * SCALE + CELL * SCALE - 1],
                        outline=(30, 34, 44, 255))
    sheet.save(os.path.join(os.path.dirname(gf.HERE), "docs/preview/icons.png"))
    print("wrote docs/preview/icons.png")


if __name__ == "__main__":
    main()
