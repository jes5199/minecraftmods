#!/usr/bin/env python3
"""Draws every picture Piston Breaking uses. All of them are drawn here, pixel by pixel; none is
copied or traced from the game's own pictures.

    python3 tools/make_textures.py                  writes the textures into src/main/resources
    python3 tools/make_textures.py --preview DIR    also writes enlarged previews into DIR
"""

import random
import sys
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/pistonbreaking/textures/block"
SEED = 23204

STONE = (122, 122, 126)
DARK_STONE = (70, 70, 76)
WOOD = (168, 128, 78)
DARK_WOOD = (112, 80, 46)
IRON = (196, 196, 204)
SLIME = (110, 190, 90)
HOLE = (28, 26, 30)


def shade(colour, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in colour)


def speckled(colour, rng, low=0.88, high=1.1):
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), shade(colour, rng.uniform(low, high)) + (255,))
    return image


def planks(rng):
    """Four boards running left to right, with dark gaps and a few knots."""
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        board = y // 4
        for x in range(16):
            colour = shade(WOOD, rng.uniform(0.92, 1.06) * (1.0 - 0.05 * (board % 2)))
            if y % 4 == 3:
                colour = shade(DARK_WOOD, 0.9)
            elif (x + 5 * board) % 11 == 0 and y % 4 == 1:
                colour = DARK_WOOD
            image.putpixel((x, y), colour + (255,))
    return image


def framed(image, colour):
    for i in range(16):
        for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
            image.putpixel((x, y), colour + (255,))
    return image


def back_side(rng):
    """The body's side. Only the lower 12 rows show: the top 4 are where the front's plate sits."""
    image = speckled(STONE, rng)
    for x in range(16):
        image.putpixel((x, 4), shade(DARK_STONE, 0.9) + (255,))
        image.putpixel((x, 15), shade(DARK_STONE, 0.9) + (255,))
    for y in range(4, 16):
        image.putpixel((0, y), shade(DARK_STONE, 0.9) + (255,))
        image.putpixel((15, y), shade(DARK_STONE, 0.9) + (255,))
    # A band of iron across the middle of the body.
    for y in (9, 10):
        for x in range(1, 15):
            image.putpixel((x, y), shade(IRON, rng.uniform(0.85, 1.0)) + (255,))
    return image


def back_bottom(rng):
    image = framed(speckled(STONE, rng), DARK_STONE)
    for y in range(5, 11):
        for x in range(5, 11):
            image.putpixel((x, y), shade(DARK_STONE, rng.uniform(0.9, 1.1)) + (255,))
    return image


def back_open(rng):
    """The face the front goes on: stone round a dark square hole where the rod goes in."""
    image = framed(speckled(STONE, rng, 0.8, 0.95), DARK_STONE)
    for y in range(4, 12):
        for x in range(4, 12):
            edge = x in (4, 11) or y in (4, 11)
            image.putpixel((x, y), (shade(IRON, 0.7) if edge else shade(HOLE, rng.uniform(0.9, 1.2))) + (255,))
    return image


def front_face(rng, sticky):
    image = framed(planks(rng), DARK_WOOD)
    if sticky:
        for y in range(3, 13):
            for x in range(3, 13):
                if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 22:
                    image.putpixel((x, y), shade(SLIME, rng.uniform(0.85, 1.12)) + (255,))
    return image


def front_back_of_plate(rng):
    """The plate's inner side, which faces the rod."""
    image = framed(planks(rng), DARK_WOOD)
    for y in range(6, 10):
        for x in range(6, 10):
            image.putpixel((x, y), shade(IRON, 0.8) + (255,))
    return image


def front_plate_side(rng):
    """The edge of the plate. Only the top 4 rows show."""
    image = speckled(WOOD, rng, 0.9, 1.05)
    for x in range(16):
        image.putpixel((x, 3), DARK_WOOD + (255,))
    return image


def front_rod(rng):
    """The rod. Only a strip 4 wide shows."""
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            light = 1.0 - abs(x - 7.5) * 0.04
            image.putpixel((x, y), shade(IRON, light * rng.uniform(0.92, 1.04)) + (255,))
    return image


def enlarge(image, times):
    return image.resize((image.width * times, image.height * times), Image.NEAREST)


def side_view(textures, snapped, scale=16):
    """A flat picture from the side: the back, and the front either apart from it or on it."""
    width, height = 16, 16 * 2 + 6
    scene = Image.new("RGBA", (width, height), (150, 190, 230, 255))
    side = textures["piston_back_side"]
    scene.paste(side.crop((0, 4, 16, 16)), (0, height - 12))
    gap = 0 if snapped else 6
    base_top = height - 12
    rod_bottom = base_top - gap
    rod = textures["piston_front_rod"].crop((6, 4, 10, 16))
    scene.paste(rod, (6, rod_bottom - 12))
    plate = textures["piston_front_plate_side"].crop((0, 0, 16, 4))
    scene.paste(plate, (0, rod_bottom - 16))
    return enlarge(scene, scale // 2)


def main(arguments):
    rng = random.Random(SEED)
    textures = {
        "piston_back_side": back_side(rng),
        "piston_back_bottom": back_bottom(rng),
        "piston_back_open": back_open(rng),
        "piston_front_face": front_face(rng, False),
        "sticky_piston_front_face": front_face(rng, True),
        "piston_front_inner": front_back_of_plate(rng),
        "piston_front_plate_side": front_plate_side(rng),
        "piston_front_rod": front_rod(rng),
    }
    ASSETS.mkdir(parents=True, exist_ok=True)
    for name, image in textures.items():
        image.save(ASSETS / f"{name}.png", optimize=False)
        print(f"Wrote {name}.png")
    if "--preview" in arguments:
        folder = Path(arguments[arguments.index("--preview") + 1])
        folder.mkdir(parents=True, exist_ok=True)
        for name, image in textures.items():
            enlarge(image, 16).save(folder / f"{name}.png")
        side_view(textures, False).save(folder / "apart.png")
        side_view(textures, True).save(folder / "together.png")
        print(f"Wrote previews into {folder}")


if __name__ == "__main__":
    main(sys.argv[1:])
