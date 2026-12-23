#!/usr/bin/env python3
"""Draws the README's callouts: screenshots/<name>.png with frames and labels, to screenshots/annotated/<name>.png.

Run it again after a screenshot is retaken, moving the coordinates (pixels of the 1400 x 820 screenshot) with what they
frame. Needs Pillow and the Noto Sans font: python3 scripts/annotate-screenshots.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

SCREENSHOTS = Path(__file__).resolve().parent.parent / "screenshots"
FONT = "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf"
COLOUR = "#08783A"  # a green: the program marks nothing with it
HALO = "white"  # around the lines on a dark screenshot, where the green alone is hard to see
SCALE = 3  # drawn larger, then reduced, for smooth edges

# name: [(label, its centre, the frames, the lines from the label's centre to a point)]
CALLOUTS = {
    "document-view": [
        ("The document view", (375, 114), [(96, 26, 186, 49)], [(186, 40)]),
        ("Changed words", (1130, 398), [(960, 458, 1094, 480)], [(1070, 454)]),
        ("A replaced picture", (697, 660), [(216, 570, 479, 726), (916, 570, 1179, 726)], [(479, 660), (916, 660)]),
    ],
    "excel": [
        ("A cost changed", (1217, 298), [(281, 431, 323, 454), (981, 431, 1023, 454)], [(1018, 428)]),
        ("A row added", (350, 481), [(726, 464, 1369, 498)], [(726, 481)]),
        ("The total that follows", (1180, 604), [(266, 545, 323, 570), (962, 545, 1023, 570)], [(1022, 572)]),
    ],
    "diff-view": [
        ("The compact view", (375, 114), [(96, 4, 145, 27)], [(145, 20)]),
        ("A paragraph added", (350, 443), [(702, 429, 1372, 458)], [(702, 443)]),
        ("One letter changed", (460, 628), [(191, 587, 239, 609), (891, 587, 931, 609)], [(243, 605), (887, 605)]),
        ("A section moved", (1000, 748), [(5, 731, 668, 766)], [(672, 748)]),
    ],
    "find": [
        ("Type a word here", (740, 796), [(5, 772, 526, 796)], [(527, 786)]),
        ("Found in both documents", (1060, 340),
         [(x + side, y + 2, x + 34 + side, y + 24) for side in (0, 700) for x, y in ((205, 447), (113, 509), (134, 540))],
         [(930, 447)]),
    ],
    "diff-view-dark": [
        ("One click for the dark look", (400, 114), [(96, 48, 150, 71)], [(150, 62)]),
    ],
}


def scaled(points):
    return [p * SCALE for p in points]


def annotate(name, callouts):
    image = Image.open(SCREENSHOTS / f"{name}.png").convert("RGB")
    size = image.size
    image = image.resize((size[0] * SCALE, size[1] * SCALE), Image.LANCZOS)
    draw = ImageDraw.Draw(image)
    font = ImageFont.truetype(FONT, 25 * SCALE)
    # The halo first, under every line, so that no halo cuts another callout's line.
    strokes = [(HALO, 2), (COLOUR, 0)] if name.endswith("-dark") else [(COLOUR, 0)]
    for colour, extra in strokes:
        for _, centre, frames, targets in callouts:
            for target in targets:
                draw.line(scaled(centre + target), fill=colour, width=(4 + 2 * extra) * SCALE)
            for x0, y0, x1, y1 in frames:
                # Drawn outside the frame's coordinates, not to cover what it shows.
                margin = 3 + extra
                draw.rounded_rectangle(scaled((x0 - margin, y0 - margin, x1 + margin, y1 + margin)), radius=6 * SCALE,
                                       outline=colour, width=margin * SCALE)
    for label, (x, y), _, _ in callouts:
        half = draw.textlength(label, font=font) / SCALE / 2 + 12
        draw.rounded_rectangle(scaled((x - half, y - 19, x + half, y + 19)), radius=8 * SCALE, fill=COLOUR,
                               outline=HALO, width=2 * SCALE)
        draw.text(scaled((x, y)), label, font=font, fill="white", anchor="mm")
    out = SCREENSHOTS / "annotated" / f"{name}.png"
    out.parent.mkdir(exist_ok=True)
    image.resize(size, Image.LANCZOS).save(out, optimize=True)


if __name__ == "__main__":
    for name, callouts in CALLOUTS.items():
        annotate(name, callouts)
