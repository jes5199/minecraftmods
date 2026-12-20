#!/usr/bin/env python3
"""Draws the pictures the telescoping pistons need that the game has no picture for (EXPANDERS.md
D18): the two expander items, and the small mark on a telescoping piston's sides. Every pixel is
set here by hand-written rules; none is copied or traced from the game's pictures. The pistons
themselves use the game's piston pictures, named by id in their models.

    python3 tools/make_expander_textures.py            writes the pictures into src/main/resources
    python3 tools/make_expander_textures.py --check    fails unless the pictures there are exactly what this draws
    python3 tools/make_expander_textures.py --preview DIR   also writes them enlarged into DIR
"""

import sys
from pathlib import Path

from PIL import Image

TEXTURES = Path(__file__).resolve().parent.parent / "src/main/resources/assets/pistonbreaking/textures"

# A palette in the game's manner: a dark outline, two or three shades per material.
OUTLINE = (40, 30, 22, 255)
WOOD_LIGHT = (196, 160, 102, 255)
WOOD = (160, 124, 74, 255)
WOOD_DARK = (110, 82, 46, 255)
STONE_LIGHT = (150, 150, 152, 255)
STONE = (118, 118, 122, 255)
STONE_DARK = (82, 82, 88, 255)
RED_LIGHT = (255, 70, 50, 255)
RED = (200, 10, 0, 255)
RED_DARK = (110, 0, 0, 255)
IRON = (210, 210, 218, 255)
CLEAR = (0, 0, 0, 0)


def blank():
    return Image.new("RGBA", (16, 16), CLEAR)


def rod(image, x0, y0, x1, y1, vertical):
    """A wooden rod 4 pixels thick with an outline, the grain running along it."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            across = (x - x0) if vertical else (y - y0)
            width = (x1 - x0) if vertical else (y1 - y0)
            if across in (0, width):
                colour = OUTLINE
            elif across == 1:
                colour = WOOD_LIGHT
            elif across == width - 1:
                colour = WOOD_DARK
            else:
                along = y if vertical else x
                colour = WOOD if along % 3 else WOOD_DARK
            image.putpixel((x, y), colour)


def collar(image, x0, y0, x1, y1):
    """A stone collar with redstone set into it: the part that pushes the next block of shaft."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if x in (x0, x1) or y in (y0, y1):
                colour = OUTLINE
            elif y == y0 + 1 or x == x0 + 1:
                colour = STONE_LIGHT
            elif y == y1 - 1 or x == x1 - 1:
                colour = STONE_DARK
            else:
                colour = STONE
            image.putpixel((x, y), colour)


def redstone_dot(image, x, y):
    image.putpixel((x, y), RED_LIGHT)
    image.putpixel((x + 1, y), RED)
    image.putpixel((x, y + 1), RED)
    image.putpixel((x + 1, y + 1), RED_DARK)


def piston_expander():
    """A short length of shaft, straight up and down, through a collar with two specks of redstone."""
    image = blank()
    rod(image, 6, 0, 9, 15, vertical=True)
    collar(image, 3, 5, 12, 10)
    redstone_dot(image, 5, 7)
    redstone_dot(image, 9, 7)
    # Iron caps at the ends, where it joins the next part.
    for x in (7, 8):
        image.putpixel((x, 0), IRON)
        image.putpixel((x, 15), IRON)
    return image


def bent_piston_expander():
    """The shaft comes in from the top, turns at a collar, and goes out to the right."""
    image = blank()
    rod(image, 3, 0, 6, 8, vertical=True)
    rod(image, 6, 9, 15, 12, vertical=False)
    collar(image, 1, 7, 8, 14)
    redstone_dot(image, 3, 9)
    redstone_dot(image, 5, 11)
    # Iron caps at the ends, where it joins the next parts.
    for x in (4, 5):
        image.putpixel((x, 0), IRON)
    for y in (10, 11):
        image.putpixel((15, y), IRON)
    return image


def telescoping_mark():
    """A small plate, 6 by 4 in the top left corner, put on the sides of a telescoping piston: two
    bars of redstone, the second shorter, like a shaft that slides out of another."""
    image = blank()
    for y in range(4):
        for x in range(6):
            if x in (0, 5) or y in (0, 3):
                colour = OUTLINE
            else:
                colour = IRON
            image.putpixel((x, y), colour)
    for x in (1, 2, 3, 4):
        image.putpixel((x, 1), RED if x < 4 else RED_DARK)
    for x in (2, 3):
        image.putpixel((x, 2), RED_LIGHT if x == 2 else RED)
    return image


PICTURES = {
    "item/piston_expander.png": piston_expander,
    "item/bent_piston_expander.png": bent_piston_expander,
    "block/telescoping_mark.png": telescoping_mark,
}


def main(args):
    check = "--check" in args
    preview = None
    if "--preview" in args:
        preview = Path(args[args.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    wrong = []
    for rel, draw in PICTURES.items():
        image = draw()
        path = TEXTURES / rel
        if check:
            if not path.is_file():
                wrong.append(f"{rel}: missing")
                continue
            with Image.open(path) as saved:
                if saved.convert("RGBA").tobytes() != image.tobytes() or saved.size != image.size:
                    wrong.append(f"{rel}: differs from what tools/make_expander_textures.py draws")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            image.save(path)
        if preview is not None:
            image.resize((256, 256), Image.NEAREST).save(preview / rel.replace("/", "_"))
    # Nothing else may be in the textures folder: every picture of the mod's is drawn here.
    for path in sorted(TEXTURES.rglob("*")):
        if path.is_file() and path.relative_to(TEXTURES).as_posix() not in PICTURES:
            wrong.append(f"{path.relative_to(TEXTURES).as_posix()}: not drawn by this script")
    for line in wrong:
        print("FAIL: " + line)
    if wrong:
        return 1
    print(("Checked " if check else "Wrote ") + ", ".join(PICTURES))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
