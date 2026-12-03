"""Draws the sheets of the projectiles that fly over the map: the arrow.

The arrow sheet is a strip of 8 cells of 16x16, one for each way an arrow can point on screen, clockwise from the right:
right, down right, down, down left, left, up left, up and up right. Every cell is drawn on its own with nothing rotated or
mirrored, so each direction keeps clean pixels. An arrow is a wooden shaft with an iron head and two light feathers, with
the dark outline shared by every sprite, in colours of palette.hex, so no raw input is needed. The tip of the arrow is
the leading end of the cell and the middle of the shaft is the centre of the cell, which the game puts on the point the
arrow is at, raised to the height it flies at.

Usage: python -I tools/pixelart/projectiles.py <out dir> [preview dir]
"""

from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image

# Isolated mode leaves the script folder off the import path, and creatures.py lives next to this file.
sys.path.insert(0, str(Path(__file__).resolve().parent))

from creatures import Frame, build_preview, check_palette, rgb  # noqa: E402

CELL = 16
DIRECTIONS = 8
CENTRE = 8.0
SHAFT = rgb("c4925a")
SHAFT_SHADE = rgb("7a4a3a")
HEAD = rgb("dcecf8")
HEAD_SHADE = rgb("aeadb8")
FEATHER = rgb("fcf4e4")
FEATHER_SHADE = rgb("bcd0e6")
TAIL_REACH = 5.0
HEAD_START = 3.0
TIP_REACH = 5.5


def point(direction: int, along: float, across: float = 0.0) -> tuple[int, int]:
    """Gives the pixel at a distance along the arrow from its centre, and a distance to the side of it."""
    angle = math.radians(45 * direction)
    ux, uy = math.cos(angle), math.sin(angle)
    return round(CENTRE + ux * along - uy * across), round(CENTRE + uy * along + ux * across)


def arrow(direction: int) -> Frame:
    """One cell of the arrow sheet: the shaft, the iron head at the leading end and the feathers at the tail."""
    frame = Frame(CELL, CELL)
    frame.line(*point(direction, -TAIL_REACH), *point(direction, HEAD_START), SHAFT)
    frame.put(*point(direction, -TAIL_REACH + 2.0), SHAFT_SHADE)
    frame.put(*point(direction, 0.0), SHAFT_SHADE)
    # The head is a small iron diamond: two barbs at its widest, then a bright tip
    frame.line(*point(direction, HEAD_START), *point(direction, TIP_REACH - 1.0), HEAD_SHADE)
    frame.put(*point(direction, HEAD_START, 1.0), HEAD_SHADE)
    frame.put(*point(direction, HEAD_START, -1.0), HEAD_SHADE)
    frame.put(*point(direction, TIP_REACH), HEAD)
    # The feathers are two light vanes either side of the tail
    for side, colour in ((1.0, FEATHER), (-1.0, FEATHER_SHADE)):
        frame.put(*point(direction, -TAIL_REACH, side), colour)
        frame.put(*point(direction, -TAIL_REACH + 1.0, side), colour)
    return frame


def build_projectile_sheets() -> dict[str, Image.Image]:
    """Builds every projectile sheet by file name, without the extension."""
    sheet = Image.new("RGBA", (CELL * DIRECTIONS, CELL), (0, 0, 0, 0))
    for direction in range(DIRECTIONS):
        pixels = arrow(direction).render()
        for y in range(CELL):
            for x in range(CELL):
                if pixels[y][x] is not None:
                    sheet.putpixel((direction * CELL + x, y), pixels[y][x])
    return {"arrow": sheet}


def main(argv: list[str]) -> int:
    if not argv:
        print("usage: projectiles.py <out dir> [preview dir]", file=sys.stderr)
        return 1
    sheets = build_projectile_sheets()
    check_palette(sheets)
    out = Path(argv[0])
    out.mkdir(parents=True, exist_ok=True)
    for name, image in sheets.items():
        image.save(out / f"{name}.png")
    if len(argv) > 1:
        preview = Path(argv[1])
        preview.mkdir(parents=True, exist_ok=True)
        for name, image in sheets.items():
            build_preview(image).save(preview / f"{name}.png")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
