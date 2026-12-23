#!/usr/bin/env python3
"""Draws screenshots/social-preview.png, the picture a shared link to the project shows.

It is uploaded by hand on GitHub (Settings, Social preview), which asks for 1280 x 640 and less than 1 MB. Run it
again after screenshots/document-view.png is retaken. Needs Pillow and the Noto Sans font:
python3 scripts/social-preview.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

SCREENSHOTS = Path(__file__).resolve().parent.parent / "screenshots"
FONTS = "/usr/share/fonts/truetype/noto/NotoSans-{}.ttf"
SCALE = 2  # drawn larger, then reduced, for smooth edges
SIZE = (1280, 640)
LEFT = 56  # the texts' and the icon's left edge
# The icon's colours (AppIcon).
TILE_TOP, TILE_BOTTOM = (0x17, 0x9A, 0x8E), (0x0D, 0x6B, 0x63)
PAGE, TEXT, REMOVED, ADDED = "#F7FAFA", "#9AA8AD", "#E0533D", "#2E9E4F"
# What is shown of each side of the screenshot: the same lines, the left document's above the right one's.
EXTRACTS = [((6, 434, 670, 736), 44), ((706, 434, 1370, 736), 332)]


def scaled(values):
    return tuple(round(v * SCALE) for v in values)


def gradient(size, top, bottom):
    column = Image.new("RGB", (1, size[1]))
    for y in range(size[1]):
        column.putpixel((0, y), tuple(round(a + (b - a) * y / (size[1] - 1)) for a, b in zip(top, bottom)))
    return column.resize(size)


def icon(draw, x, y, size):
    """The program's two pages, as AppIcon draws them on its 256 x 256 square."""
    unit = size / 256
    for page_x, page_y, colour, changed in ((36, 56, REMOVED, 1), (134, 40, ADDED, 2)):
        box = (page_x, page_y, page_x + 86, page_y + 160)
        draw.rounded_rectangle(scaled((x + box[0] * unit, y + box[1] * unit, x + box[2] * unit, y + box[3] * unit)),
                               radius=14 * unit * SCALE, fill=PAGE)
        for line in range(5):
            half = (8 if line == changed else 6) * unit
            middle = y + (page_y + 28 + line * 26) * unit
            end = page_x + (46 if line == 4 else 68)
            draw.rounded_rectangle(scaled((x + (page_x + 18) * unit - half, middle - half, x + end * unit + half,
                                           middle + half)),
                                   radius=half * SCALE, fill=colour if line == changed else TEXT)


def main():
    image = gradient(scaled(SIZE), TILE_TOP, TILE_BOTTOM)
    screenshot = Image.open(SCREENSHOTS / "document-view.png").convert("RGB")
    for box, y in EXTRACTS:
        extract = screenshot.crop(box)
        extract = extract.resize(scaled((580, 580 * extract.height / extract.width)), Image.LANCZOS)
        mask = Image.new("L", extract.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, extract.width - 1, extract.height - 1), 12 * SCALE, fill=255)
        shadow = Image.new("L", image.size, 0)
        shadow.paste(mask.point(lambda v: v // 3), scaled((660, y + 6)))
        image.paste("black", mask=shadow.filter(ImageFilter.GaussianBlur(8 * SCALE)))
        image.paste(extract, scaled((660, y)), mask)
    draw = ImageDraw.Draw(image)
    icon(draw, LEFT - 20, 62, 150)
    for text, y, size, weight in (("DocComparator", 262, 70, "Bold"), ("See exactly what changed", 338, 38, "Regular"),
                                  ("between two documents", 386, 38, "Regular"),
                                  ("Word · Excel · PDF · text", 474, 32, "Bold"),
                                  ("Free, open source, offline", 526, 32, "Regular"),
                                  ("Windows and Linux", 570, 32, "Regular")):
        draw.text(scaled((LEFT, y)), text, font=ImageFont.truetype(FONTS.format(weight), size * SCALE), fill="white",
                  anchor="lm")
    image.resize(SIZE, Image.LANCZOS).save(SCREENSHOTS / "social-preview.png", optimize=True)


if __name__ == "__main__":
    main()
