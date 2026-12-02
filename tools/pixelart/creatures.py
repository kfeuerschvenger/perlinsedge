"""Draws the creature sheets of the monsters and the animals: skeleton, mimic, boar, rabbit, duck and frog.

Every sheet has two columns, the creature seen from the front (facing down and to the right on screen) and from
behind (facing up and to the right). The game mirrors both for the two left facing directions, so each sheet holds
every facing of the creature. The rows are the poses, listed in POSES. Figures are drawn from ellipses and rectangles
with colours of palette.hex: a flat base, a light edge on the upper left, a dark edge underneath, and the dark outline
shared by every sprite, so no raw input is needed.

Usage: python -I tools/pixelart/creatures.py <out dir> [preview dir]
"""

from __future__ import annotations

import sys
from collections.abc import Callable
from dataclasses import dataclass
from pathlib import Path

from PIL import Image

PREVIEW_BACKGROUND = (0x45, 0x9b, 0x4c, 255)
PREVIEW_SCALE = 8
PALETTE_FILE = Path(__file__).resolve().parent / "palette.hex"

Rgba = tuple[int, int, int, int]


def rgb(code: str) -> Rgba:
    """Reads a six digit hex code as an opaque colour."""
    return int(code[0:2], 16), int(code[2:4], 16), int(code[4:6], 16), 255


OUTLINE = rgb("1d1830")


@dataclass(frozen=True)
class Ramp:
    """A material: the colour of its lit edge, of its face and of its shaded underside."""

    light: Rgba
    base: Rgba
    dark: Rgba


BONE = Ramp(rgb("fcf4e4"), rgb("dcecf8"), rgb("aeadb8"))
WOOD = Ramp(rgb("c4925a"), rgb("a0643f"), rgb("7a4a3a"))
DARK_WOOD = Ramp(rgb("a0643f"), rgb("7a4a3a"), rgb("4e2f36"))
IRON = Ramp(rgb("dcecf8"), rgb("aeadb8"), rgb("7d7a8c"))
BOAR_HIDE = Ramp(rgb("a0643f"), rgb("7a4a3a"), rgb("4e2f36"))
SNOUT = Ramp(rgb("f4bf9a"), rgb("d4705c"), rgb("9c4247"))
RABBIT_FUR = Ramp(rgb("f4d890"), rgb("dba867"), rgb("c4925a"))
FEATHER = Ramp(rgb("fcf4e4"), rgb("fcf4e4"), rgb("bcd0e6"))
MALLARD = Ramp(rgb("76b04c"), rgb("459b4c"), rgb("337a47"))
FROG_SKIN = Ramp(rgb("b3d05e"), rgb("76b04c"), rgb("459b4c"))
ORANGE = Ramp(rgb("ffa02a"), rgb("ffa02a"), rgb("d4705c"))
MOUTH = Ramp(rgb("d4705c"), rgb("9c4247"), rgb("4e2f36"))
WATER = Ramp(rgb("dcecf8"), rgb("8ad6e6"), rgb("3fa0cc"))
STRING = Ramp(rgb("fcf4e4"), rgb("fcf4e4"), rgb("fcf4e4"))
EYE = OUTLINE
WHITE = rgb("fcf4e4")
PINK = rgb("f4bf9a")
GOLD = rgb("f4d890")

Cell = Ramp | tuple[Rgba] | None


class Frame:
    """One cell: ramps painted in order, then shaded by what touches empty space, then outlined."""

    def __init__(self, width: int, height: int):
        self.width = width
        self.height = height
        self.grid: list[list[Cell]] = [[None] * width for _ in range(height)]

    def put(self, x: int, y: int, material: Ramp | Rgba) -> None:
        """Paints one pixel with a material, or with a fixed colour that shading leaves alone."""
        if 0 <= x < self.width and 0 <= y < self.height:
            self.grid[y][x] = material if isinstance(material, Ramp) else (material,)

    def rect(self, x0: int, y0: int, x1: int, y1: int, material: Ramp | Rgba) -> None:
        """Fills the pixels from (x0, y0) to (x1, y1), both included."""
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.put(x, y, material)

    def ellipse(self, cx: float, cy: float, rx: float, ry: float, material: Ramp | Rgba) -> None:
        """Fills the pixels whose centre lies inside the ellipse."""
        for y in range(self.height):
            for x in range(self.width):
                if ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2 <= 1.0:
                    self.put(x, y, material)

    def line(self, x0: int, y0: int, x1: int, y1: int, material: Ramp | Rgba) -> None:
        """Paints a straight line of single pixels."""
        steps = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(steps + 1):
            self.put(round(x0 + (x1 - x0) * i / steps), round(y0 + (y1 - y0) * i / steps), material)

    def _empty(self, x: int, y: int) -> bool:
        return not (0 <= x < self.width and 0 <= y < self.height) or self.grid[y][x] is None

    def render(self) -> list[list[Rgba | None]]:
        """Shades the ramps, then adds the outline, and returns the finished pixels."""
        out: list[list[Rgba | None]] = [[None] * self.width for _ in range(self.height)]
        for y in range(self.height):
            for x in range(self.width):
                cell = self.grid[y][x]
                if isinstance(cell, Ramp):
                    out[y][x] = self._shade(cell, x, y)
                elif cell is not None:
                    out[y][x] = cell[0]
        for y in range(self.height):
            for x in range(self.width):
                if self.grid[y][x] is None and not all(
                        self._empty(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    out[y][x] = OUTLINE
        return out

    def _shade(self, ramp: Ramp, x: int, y: int) -> Rgba:
        """The underside and the right edge are dark, the top and left edges light."""
        if self._empty(x, y + 1) or self._empty(x + 1, y):
            return ramp.dark
        if self._empty(x, y - 1) or self._empty(x - 1, y):
            return ramp.light
        return ramp.base


# ----------------------------------------------------------------------------------------------------------------
# Skeleton, 16x24: the player's size, a skull on a thin ribcage, with a bow in the attack pose
# ----------------------------------------------------------------------------------------------------------------

def skeleton(front: bool, pose: int) -> Frame:
    """Poses: 0 idle, 1 walk a, 2 walk b, 3 attack with the bow drawn."""
    f = Frame(16, 24)
    bob = -1 if pose in (1, 2) else 0
    f.ellipse(8, 6.5 + bob, 4.4, 3.7, BONE)
    f.rect(6, 10 + bob, 9, 10 + bob, BONE.dark)
    f.rect(5, 11 + bob, 10, 16 + bob, BONE)
    f.rect(5, 17 + bob, 10, 17 + bob, IRON)
    if front:
        f.rect(5, 5 + bob, 6, 7 + bob, OUTLINE)
        f.rect(9, 5 + bob, 10, 7 + bob, OUTLINE)
        f.put(8, 8 + bob, OUTLINE)
        for x in (6, 8, 10):
            f.put(x, 10 + bob, OUTLINE)
        for y in (12, 14, 16):
            f.rect(6, y + bob, 9, y + bob, OUTLINE)
    else:
        f.rect(7, 11 + bob, 8, 16 + bob, IRON)
        for y in (12, 14, 16):
            f.rect(5, y + bob, 10, y + bob, IRON)
    lift = {0: (0, 0), 1: (2, 0), 2: (0, 2), 3: (0, 0)}[pose]
    for x0, up in ((6, lift[0]), (9, lift[1])):
        f.rect(x0, 18 + bob, x0, 22 - up, BONE)
        f.rect(x0 - 1 if x0 == 6 else x0, 22 - up, x0 if x0 == 6 else x0 + 1, 22 - up, BONE)
    arm = {0: (0, 0), 1: (-1, 1), 2: (1, -1), 3: (0, 0)}[pose]
    if pose == 3:
        draw_bow(f, front)
    else:
        for x, swing in ((3, arm[0]), (12, arm[1])):
            f.rect(x, 12 + bob + swing, x, 17 + bob + swing, BONE)
    return f


def draw_bow(f: Frame, front: bool) -> None:
    """The attack pose: one arm out holding the bow, the other pulled back to the string."""
    f.rect(10, 12, 13, 12, BONE)
    f.line(14, 7, 14, 17, WOOD)
    f.line(14, 7, 12, 9, WOOD)
    f.line(14, 17, 12, 15, WOOD)
    f.line(12, 9, 12, 15, STRING)
    f.rect(2, 12, 5, 12, BONE)
    if not front:
        f.put(13, 12, DARK_WOOD)


# ----------------------------------------------------------------------------------------------------------------
# Mimic, 20x16: a chest on stubby legs, with the lid up and a mouth full of teeth when it bites
# ----------------------------------------------------------------------------------------------------------------

def mimic(front: bool, pose: int) -> Frame:
    """Poses: 0 closed idle, 1 hop, 2 open bite."""
    f = Frame(20, 16)
    lift = 3 if pose == 1 else 0
    f.rect(3, 8 - lift, 16, 13 - lift, DARK_WOOD)
    if pose == 2:
        f.rect(3, 1, 16, 4, WOOD)
        f.rect(4, 5, 15, 7, MOUTH)
        for x in range(4, 16, 2):
            f.put(x, 5, WHITE)
            f.put(x, 8, WHITE)
        f.rect(8, 6, 11, 7, PINK)
        f.rect(3, 8, 16, 13, DARK_WOOD)
    else:
        f.rect(3, 4 - lift, 16, 8 - lift, WOOD)
        f.rect(8, 8 - lift, 11, 9 - lift, IRON)
        f.put(9, 9 - lift, GOLD)
    for x in (4, 14):
        f.rect(x, 14 - lift, x + 1, 14, DARK_WOOD)
    if front and pose != 2:
        f.put(6, 6 - lift, EYE)
        f.put(13, 6 - lift, EYE)
    return f


# ----------------------------------------------------------------------------------------------------------------
# Boar, 24x16: a heavy body on four short legs, a low head with a snout and a tusk, a bristled back
# ----------------------------------------------------------------------------------------------------------------

def boar(front: bool, pose: int) -> Frame:
    """Poses: 0 idle, 1 walk a, 2 walk b, 3 charge with the head low and the legs stretched."""
    f = Frame(24, 16)
    dy = 1 if pose == 3 else 0
    reach = {0: (0, 0, 0, 0), 1: (1, -1, -1, 1), 2: (-1, 1, 1, -1), 3: (2, -2, -2, 2)}[pose]
    for x, shift in ((5, reach[0]), (8, reach[1]), (14, reach[2]), (17, reach[3])):
        f.rect(x + shift, 11 + dy, x + shift + 1, 14, BOAR_HIDE)
        f.rect(x + shift, 14, x + shift + 1, 14, DARK_WOOD)
    f.ellipse(10.5, 7.2 + dy, 8.0, 4.0, BOAR_HIDE)
    f.ellipse(17.5, 8.0 + dy, 3.6, 3.2, BOAR_HIDE)
    f.rect(19, 8 + dy, 22, 10 + dy, SNOUT)
    f.rect(16, 4 + dy, 17, 5 + dy, BOAR_HIDE.dark)
    f.rect(5, 3 + dy, 15, 3 + dy, BOAR_HIDE.dark)
    f.rect(3, 4 + dy, 4, 4 + dy, BOAR_HIDE.dark)
    f.rect(2, 6 + dy, 3, 8 + dy, BOAR_HIDE.light)
    if front:
        f.put(18, 7 + dy, EYE)
        f.put(20, 7 + dy, WHITE)
        f.put(21, 9 + dy, EYE)
    return f


# ----------------------------------------------------------------------------------------------------------------
# Small animals are drawn from character maps: each letter is a material, '.' is empty
# ----------------------------------------------------------------------------------------------------------------

LEGEND: dict[str, Ramp | Rgba] = {
    "R": RABBIT_FUR, "W": WHITE, "P": PINK, "D": RABBIT_FUR.dark, "e": EYE,
    "F": FEATHER, "G": MALLARD, "O": ORANGE, "w": WATER,
    "f": FROG_SKIN, "h": FROG_SKIN.dark, "m": MOUTH.base, "x": WHITE,
}


def paint(f: Frame, rows: tuple[str, ...], dx: int = 0, dy: int = 0) -> None:
    """Paints a character map onto the frame, its top left corner at (dx, dy)."""
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != ".":
                f.put(x + dx, y + dy, LEGEND[letter])


def hide_face(f: Frame, replacement: Ramp, face: tuple[Rgba, ...]) -> None:
    """Paints over the face details of a creature seen from behind with the colour of its body."""
    for y in range(f.height):
        for x in range(f.width):
            if f.grid[y][x] in [(colour,) for colour in face]:
                f.grid[y][x] = replacement


RABBIT_SIT = (
    "......R.R...",
    "......R.R...",
    "......R.R...",
    ".....RRRRR..",
    ".....RRReRP.",
    "...RRRRRRRR.",
    "..RRRRRRRRR.",
    ".WRRRRRRRR..",
)


def rabbit(front: bool, pose: int) -> Frame:
    """Poses: 0 idle, 1 hop a (the launch, the hind legs stretched out), 2 hop b (in the air, legs tucked)."""
    f = Frame(12, 10)
    if pose == 0:
        paint(f, RABBIT_SIT, 0, 1)
        f.rect(2, 8, 4, 8, RABBIT_FUR.dark)
        f.rect(7, 8, 8, 8, RABBIT_FUR.dark)
    elif pose == 1:
        paint(f, RABBIT_SIT[1:], 0, 2)
        f.rect(0, 8, 3, 8, RABBIT_FUR.dark)
        f.rect(8, 8, 9, 8, RABBIT_FUR.dark)
    else:
        paint(f, RABBIT_SIT[2:], 0, 1)
        f.rect(2, 7, 4, 7, RABBIT_FUR.dark)
        f.rect(8, 7, 9, 7, RABBIT_FUR.dark)
    if not front:
        hide_face(f, RABBIT_FUR, (EYE, PINK))
    return f


DUCK_BODY = (
    "......GGG...",
    "......GGeOO.",
    "......GGGO..",
    "..F..FFFF...",
    ".FFFFFFFFF..",
    ".FFFFFFFFF..",
    "..FFFFFFF...",
)
DUCK_WING = (
    ".FF.........",
    ".FFF........",
)


def duck(front: bool, pose: int) -> Frame:
    """Poses: 0 idle on land, 1 swim (the body low on the water), 2 flap."""
    f = Frame(12, 10)
    if pose == 1:
        paint(f, DUCK_BODY, 0, 1)
        f.rect(0, 9, 11, 9, WATER.base)
        f.rect(2, 8, 4, 8, WATER.light)
        f.rect(7, 8, 9, 8, WATER.light)
    elif pose == 2:
        paint(f, DUCK_BODY, 0, 0)
        paint(f, DUCK_WING, 2, 0)
        f.put(4, 7, ORANGE)
        f.put(7, 7, ORANGE)
    else:
        paint(f, DUCK_BODY, 0, 1)
        f.put(4, 8, ORANGE)
        f.put(7, 8, ORANGE)
    if not front:
        hide_face(f, MALLARD, (EYE,))
    return f


FROG_IDLE = (
    ".....x.x..",
    "....fefef.",
    "..fffffff.",
    ".ffffffff.",
    ".ffffffmf.",
)
FROG_HOP = (
    ".....x.x..",
    "....fefef.",
    "...ffffff.",
    ".fffffffff",
    "hffffffmf.",
)


def frog(front: bool, pose: int) -> Frame:
    """Poses: 0 idle, 1 hop (stretched out and in the air)."""
    f = Frame(10, 8)
    if pose == 0:
        paint(f, FROG_IDLE, 0, 1)
        f.rect(1, 6, 2, 6, FROG_SKIN.dark)
        f.rect(7, 6, 8, 6, FROG_SKIN.dark)
    else:
        paint(f, FROG_HOP, 0, 0)
        f.rect(0, 5, 1, 6, FROG_SKIN.dark)
        f.rect(8, 6, 9, 6, FROG_SKIN.dark)
    if not front:
        hide_face(f, FROG_SKIN, (EYE, WHITE, MOUTH.base))
    return f


@dataclass(frozen=True)
class Sheet:
    """A creature sheet: its file, the size of a cell, the poses (rows) and the function that draws one cell."""

    name: str
    cell: tuple[int, int]
    poses: tuple[str, ...]
    draw: Callable[[bool, int], Frame]


SHEETS = (
    Sheet("skeleton", (16, 24), ("idle", "walk a", "walk b", "attack"), skeleton),
    Sheet("mimic", (20, 16), ("closed", "hop", "bite"), mimic),
    Sheet("boar", (24, 16), ("idle", "walk a", "walk b", "charge"), boar),
    Sheet("rabbit", (12, 10), ("idle", "hop a", "hop b"), rabbit),
    Sheet("duck", (12, 10), ("land", "swim", "flap"), duck),
    Sheet("frog", (10, 8), ("idle", "hop"), frog),
)


def build_sheet(sheet: Sheet) -> Image.Image:
    """Builds the sheet: two columns (front, back) by one row for each pose."""
    width, height = sheet.cell
    image = Image.new("RGBA", (width * 2, height * len(sheet.poses)), (0, 0, 0, 0))
    for row in range(len(sheet.poses)):
        for column, front in enumerate((True, False)):
            pixels = sheet.draw(front, row).render()
            for y in range(height):
                for x in range(width):
                    if pixels[y][x] is not None:
                        image.putpixel((column * width + x, row * height + y), pixels[y][x])
    return image


def build_creature_sheets() -> dict[str, Image.Image]:
    """Builds every sheet by file name, without the extension."""
    return {sheet.name: build_sheet(sheet) for sheet in SHEETS}


def build_preview(image: Image.Image) -> Image.Image:
    """Returns a sheet over a grass colour, enlarged without smoothing."""
    background = Image.new("RGBA", image.size, PREVIEW_BACKGROUND)
    background.alpha_composite(image)
    return background.resize((image.width * PREVIEW_SCALE, image.height * PREVIEW_SCALE), Image.Resampling.NEAREST)


def check_palette(sheets: dict[str, Image.Image]) -> None:
    """Fails when a sheet uses a colour that is not in palette.hex."""
    allowed = {rgb(line.strip().lstrip("#")) for line in PALETTE_FILE.read_text(encoding="utf-8").splitlines()
               if line.strip()}
    for name, image in sheets.items():
        for pixel in image.getdata():
            if pixel[3] and pixel not in allowed:
                raise ValueError(f"{name} uses {pixel[:3]}, which is not in palette.hex")


def main(argv: list[str]) -> int:
    if not argv:
        print("usage: creatures.py <out dir> [preview dir]", file=sys.stderr)
        return 1
    sheets = build_creature_sheets()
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
