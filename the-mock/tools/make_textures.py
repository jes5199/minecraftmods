#!/usr/bin/env python3
"""Draws The Mock's textures.

Every pixel is made here, from numbers. Nothing is copied from the game's files. The Mockerman
uses the Enderman's body shape, so its texture follows that shape's layout: which part of the
picture wraps which box of the model.

    python3 tools/make_textures.py                 writes the textures into src/main/resources
    python3 tools/make_textures.py --preview DIR   also writes enlarged pictures into DIR, to look at

Running it again writes the same files, byte for byte: the noise comes from a fixed seed.
Needs Pillow (pip install pillow).
"""

import random
import sys
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/themock/textures"
MOCKERMAN = ASSETS / "entity/mockerman/mockerman.png"
EYES = ASSETS / "entity/mockerman/mockerman_eyes.png"
PEARL = ASSETS / "item/mocker_pearl.png"
EGG = ASSETS / "item/mockerman_spawn_egg.png"
EYE_OF_MOCKER = ASSETS / "item/eye_of_mocker.png"
MOCK_STONE = ASSETS / "block/mock_stone.png"


def portal_piece_path(column, row):
    return ASSETS / f"block/mock_portal_{column}_{row}.png"


PORTAL_PIECES = [(column, row) for row in range(3) for column in range(2)]
FRAME_TOP = ASSETS / "block/mocker_portal_frame_top.png"
FRAME_SIDE = ASSETS / "block/mocker_portal_frame_side.png"
FRAME_EYE = ASSETS / "block/mocker_portal_frame_eye.png"
DRAGON = ASSETS / "entity/mocker_dragon/mocker_dragon.png"
DRAGON_EYES = ASSETS / "entity/mocker_dragon/mocker_dragon_eyes.png"

SEED = 21742
CLEAR = (0, 0, 0, 0)

# The Mockerman's blue, from shadow to highlight.
BODY = (24, 48, 150)
EYE_EDGE = (150, 235, 255, 255)
EYE_MIDDLE = (235, 252, 255, 255)

# The model's boxes: (u, v, width, height, depth) in the 64x32 picture.
HEAD = (0, 0, 8, 8, 8)
BODY_BOX = (32, 16, 8, 12, 4)
LIMB = (56, 0, 2, 30, 2)


def faces(box):
    """Where each side of a box sits in the picture, as name -> (x, y, width, height)."""
    u, v, w, h, d = box
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + d + w + d, v + d, w, h),
    }


# How much lighter or darker each side is, so the boxes read as solid.
SHADE = {"top": 1.18, "front": 1.0, "left": 0.9, "right": 0.9, "back": 0.8, "bottom": 0.65}


def shade(colour, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in colour)


def mockerman():
    rng = random.Random(SEED)
    image = Image.new("RGBA", (64, 32), CLEAR)
    for box in (HEAD, BODY_BOX, LIMB):
        for side, (x, y, w, h) in faces(box).items():
            for py in range(y, y + h):
                for px in range(x, x + w):
                    # Small noise, and a slow darkening toward the bottom of each side.
                    noise = rng.uniform(-0.12, 0.12)
                    fall = 1.0 - 0.18 * (py - y) / max(1, h - 1)
                    r, g, b = shade(BODY, SHADE[side] * fall * (1.0 + noise))
                    image.putpixel((px, py), (r, g, b, 255))
    # Dark sockets on the face, behind where the eyes glow.
    fx, fy, _, _ = faces(HEAD)["front"]
    for px in list(range(fx, fx + 3)) + list(range(fx + 5, fx + 8)):
        image.putpixel((px, fy + 4), (8, 14, 60, 255))
    return image


def eyes():
    image = Image.new("RGBA", (64, 32), CLEAR)
    fx, fy, _, _ = faces(HEAD)["front"]
    for start in (fx, fx + 5):
        image.putpixel((start, fy + 4), EYE_EDGE)
        image.putpixel((start + 1, fy + 4), EYE_MIDDLE)
        image.putpixel((start + 2, fy + 4), EYE_EDGE)
    return image


def from_rows(rows, colours):
    image = Image.new("RGBA", (16, 16), CLEAR)
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row)
        for x, key in enumerate(row):
            image.putpixel((x, y), colours[key])
    assert len(rows) == 16
    return image


def pearl():
    rows = [
        "................",
        "................",
        ".....######.....",
        "...##llllmm##...",
        "..#llwwlmmmmd#..",
        "..#lwwlmmmmmd#..",
        ".#llwlmmmmmmdd#.",
        ".#lmmmmmccmmdd#.",
        ".#mmmmmccccmdd#.",
        ".#mmmmmccccddd#.",
        ".#mmmmmmccdddd#.",
        "..#mmmmmddddd#..",
        "..#dmmdddddds#..",
        "...##ddddss##...",
        ".....######.....",
        "................",
    ]
    return from_rows(rows, {
        ".": CLEAR,
        "#": (8, 14, 60, 255),
        "w": (225, 245, 255, 255),
        "l": (96, 150, 240, 255),
        "m": (40, 84, 200, 255),
        "c": (20, 44, 130, 255),
        "d": (26, 54, 150, 255),
        "s": (16, 30, 100, 255),
    })


def eye_of_mocker():
    """The pearl's blue with a pale iris and a slit pupil, so it reads as an eye and not a pearl."""
    rows = [
        "................",
        "................",
        ".....######.....",
        "...##llllmm##...",
        "..#llwwmmmmmd#..",
        "..#lwmiiiimmd#..",
        ".#llmiippiimdd#.",
        ".#lmiiippiiimd#.",
        ".#mmiiippiiimd#.",
        ".#mmiiippiiidd#.",
        ".#mmmiippiiddd#.",
        "..#mmmiiiiddd#..",
        "..#dmmmddddds#..",
        "...##ddddss##...",
        ".....######.....",
        "................",
    ]
    return from_rows(rows, {
        ".": CLEAR,
        "#": (8, 14, 60, 255),
        "w": (225, 245, 255, 255),
        "l": (96, 150, 240, 255),
        "m": (40, 84, 200, 255),
        "i": (150, 235, 255, 255),
        "p": (6, 10, 40, 255),
        "d": (26, 54, 150, 255),
        "s": (16, 30, 100, 255),
    })


def egg():
    rows = [
        "................",
        "......####......",
        ".....#lllm#.....",
        "....#llmmmm#....",
        "...#llmmoomm#...",
        "...#lmmmoomm#...",
        "..#lmmmmmmmmd#..",
        "..#lmoommmmmd#..",
        "..#mmoommmmmd#..",
        "..#mmmmmmoomd#..",
        "..#mmmmmmoodd#..",
        "..#mmommmmmdd#..",
        "...#mmmmmddd#...",
        "...#dmmmdddd#...",
        "....########....",
        "................",
    ]
    return from_rows(rows, {
        ".": CLEAR,
        "#": (8, 14, 60, 255),
        "l": (80, 130, 230, 255),
        "m": (36, 76, 190, 255),
        "d": (24, 50, 140, 255),
        "o": (150, 235, 255, 255),
    })


def mock_stone():
    """The Mock's ground: purple stone, with darker cracks and a few pale flecks."""
    rng = random.Random(SEED + 1)
    base = (74, 42, 120)
    image = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), shade(base, rng.uniform(0.86, 1.14)) + (255,))
    # Cracks wander across the block. They wrap at the edges, so blocks side by side join up.
    for start_x, start_y, length in ((2, 3, 7), (9, 10, 8), (12, 1, 5)):
        x, y = start_x, start_y
        for _ in range(length):
            image.putpixel((x % 16, y % 16), shade(base, 0.6) + (255,))
            image.putpixel((x % 16, (y + 1) % 16), shade(base, 1.22) + (255,))
            x += 1
            y += rng.choice((0, 0, 1, -1))
    for _ in range(6):
        image.putpixel((rng.randrange(16), rng.randrange(16)), (142, 92, 201, 255))
    return image


PORTAL_FRAMES = 32
PORTAL_FRAME_TIME = 2
# The pattern is one picture 2 blocks wide and 3 blocks tall: the size of the portal's opening.
PORTAL_ACROSS, PORTAL_DOWN = 2, 3


def portal_pixel(x, y, frame):
    """
    One pixel of the lit portal's surface at one moment. The whole pattern is 32 pixels wide and
    48 tall, the size of the opening, so no block of the portal looks like the one beside it. It
    is made only of waves that fit a whole number of times into that size and into the 32 frames,
    so it carries on unbroken past every edge, and from the last frame back into the first. It
    has no middle: wide bands of blue and purple drift across at a slant and bend as they go.
    """
    import math
    u = math.tau * x / (16 * PORTAL_ACROSS)
    v = math.tau * y / (16 * PORTAL_DOWN)
    t = math.tau * frame / PORTAL_FRAMES
    first = math.sin(u + v - t + 1.5 * math.sin(v - u + t))
    second = math.sin(u - 2 * v + t + 1.2 * math.sin(u + v + 2 * t))
    third = math.sin(2 * u + v + 2 * t + 0.9 * math.sin(2 * v - u - t))
    mix = min(1.0, max(0.0, 0.5 + 0.3 * first + 0.2 * second))
    blue, purple, spark = (50, 100, 235), (150, 64, 215), (150, 235, 255)
    colour = [b + (p - b) * mix for b, p in zip(blue, purple)]
    glint = max(0.0, first * third) ** 3
    colour = [c + (s - c) * 0.7 * glint for c, s in zip(colour, spark)]
    alpha = 150 + 45 * mix + 30 * glint
    return tuple(round(c) for c in colour) + (round(alpha),)


def portal_whole_frame(frame):
    """The whole pattern at one moment, 32 by 48."""
    image = Image.new("RGBA", (16 * PORTAL_ACROSS, 16 * PORTAL_DOWN), CLEAR)
    for y in range(image.height):
        for x in range(image.width):
            image.putpixel((x, y), portal_pixel(x, y, frame))
    return image


def mock_portal_piece(column, row):
    """One block's piece of the pattern: 32 frames of 16 by 16, one under another."""
    image = Image.new("RGBA", (16, 16 * PORTAL_FRAMES), CLEAR)
    for frame in range(PORTAL_FRAMES):
        image.paste(portal_whole_frame(frame).crop((16 * column, 16 * row, 16 * column + 16, 16 * row + 16)), (0, 16 * frame))
    return image


def mock_portal_turned_piece(column, row):
    """
    The same piece for a portal lying flat with its long side running east to west: every frame
    flipped corner to corner, so that the pattern's rows run along the long side there too.
    """
    piece = mock_portal_piece(column, row)
    image = Image.new("RGBA", piece.size, CLEAR)
    for frame in range(PORTAL_FRAMES):
        image.paste(piece.crop((0, 16 * frame, 16, 16 * frame + 16)).transpose(Image.TRANSPOSE), (0, 16 * frame))
    return image


def flat_portal(pieces, frame, ground=(96, 150, 84)):
    """
    A frame lying flat, seen from above with north at the top, its long side running east to
    west. Put together block by block from the turned pictures, each chosen as the game chooses.
    """
    crying = stand_in_block((34, 14, 58), [(3, 2, 5), (8, 6, 6), (12, 1, 4), (6, 11, 3)])
    plain = stand_in_block((20, 14, 32), [])
    rows = ["CCCo", "C..o", "C..o", "C..C", "Cooo"]
    scene = Image.new("RGBA", (16 * 7, 16 * 6), ground + (255,))
    for up in range(5):
        for across in range(4):
            cell = rows[4 - up][across]
            x, z = 1 + up, 1 + across
            if cell == ".":
                piece = pieces[(z % PORTAL_ACROSS, x % PORTAL_DOWN)]
                scene.alpha_composite(piece.crop((0, 16 * frame, 16, 16 * frame + 16)), (16 * x, 16 * z))
            else:
                scene.paste(crying if cell == "C" else plain, (16 * x, 16 * z))
    return scene


def tiled(tile, across, down):
    sheet = Image.new("RGBA", (tile.width * across, tile.height * down), CLEAR)
    for row in range(down):
        for column in range(across):
            sheet.paste(tile, (tile.width * column, tile.height * row))
    return sheet


def portal_area(frame, across, down):
    """The surface as it shows on a wall of portal blocks this many across and down."""
    return tiled(portal_whole_frame(frame), across // PORTAL_ACROSS + 1, down // PORTAL_DOWN + 1).crop((0, 0, 16 * across, 16 * down))


def stand_in_block(colour, drips):
    """A plain dark block to stand for obsidian in the previews. Not a picture from the game."""
    rng = random.Random(SEED + 9 + len(drips))
    block = Image.new("RGBA", (16, 16), colour + (255,))
    for y in range(16):
        for x in range(16):
            edge = 0.8 if x in (0, 15) or y in (0, 15) else 1.0
            block.putpixel((x, y), shade(colour, edge * rng.uniform(0.85, 1.15)) + (255,))
    for x, top, length in drips:
        for y in range(top, top + length):
            block.putpixel((x, y), (130, 60, 220, 255))
    return block


def whole_portal(frame, sky=(118, 160, 214)):
    """The 4 by 5 frame from jes's drawing with the lit opening inside, over a plain sky."""
    crying = stand_in_block((34, 14, 58), [(3, 2, 5), (8, 6, 6), (12, 1, 4), (6, 11, 3)])
    plain = stand_in_block((20, 14, 32), [])
    rows = ["CCCo", "C..o", "C..o", "C..C", "Cooo"]
    scene = Image.new("RGBA", (16 * 6, 16 * 7), sky + (255,))
    for r, row in enumerate(rows):
        for c, cell in enumerate(row):
            if cell != ".":
                scene.paste(crying if cell == "C" else plain, (16 * (c + 1), 16 * (r + 1)))
    scene.alpha_composite(portal_whole_frame(frame), (32, 32))
    return scene


def save_gif(pictures, path):
    pictures[0].save(path, save_all=True, append_images=pictures[1:], loop=0,
                     duration=50 * PORTAL_FRAME_TIME, disposal=1)


# The Ender Dragon's boxes, which the Mocker Dragon shares: name -> (u, v, width, height, depth)
# in the 256x256 picture, and which of the dragon's colours the box is painted in.
DRAGON_HIDE = (30, 52, 160)
DRAGON_BELLY = (92, 58, 170)
DRAGON_WING = (120, 70, 200)
DRAGON_SPINE = (150, 235, 255)
DRAGON_HEAD_BOX = (112, 30, 16, 16, 16)
DRAGON_BOXES = [
    ((0, 0, 24, 24, 64), DRAGON_HIDE),        # body
    ((0, 0, 16, 32, 16), DRAGON_HIDE),        # hind leg, painted over the body's corner as in the model
    ((196, 0, 12, 32, 12), DRAGON_HIDE),      # hind leg, lower part
    ((112, 0, 18, 6, 24), DRAGON_BELLY),      # hind foot
    ((112, 104, 8, 24, 8), DRAGON_HIDE),      # front leg
    ((226, 138, 6, 24, 6), DRAGON_HIDE),      # front leg, lower part
    ((144, 104, 8, 4, 16), DRAGON_BELLY),     # front foot
    ((192, 104, 10, 10, 10), DRAGON_HIDE),    # each piece of the neck and tail
    (DRAGON_HEAD_BOX, DRAGON_HIDE),           # head
    ((176, 44, 12, 5, 16), DRAGON_HIDE),      # upper lip
    ((176, 65, 12, 4, 16), DRAGON_BELLY),     # jaw
    ((112, 88, 56, 8, 8), DRAGON_HIDE),       # wing bone
    ((112, 136, 56, 4, 4), DRAGON_HIDE),      # wing tip bone
    ((-56, 88, 56, 0, 56), DRAGON_WING),      # wing skin
    ((-56, 144, 56, 0, 56), DRAGON_WING),     # wing tip skin
    ((220, 53, 2, 6, 12), DRAGON_SPINE),      # spines on the back
    ((48, 0, 2, 4, 6), DRAGON_SPINE),         # spines on the neck and tail
    ((0, 0, 2, 4, 6), DRAGON_SPINE),          # the two on the head
    ((112, 0, 2, 2, 4), (8, 14, 60)),         # nostrils
]


def mocker_dragon():
    """The Mocker Dragon's skin: blue hide, purple wings and belly, pale spines."""
    rng = random.Random(SEED + 3)
    image = Image.new("RGBA", (256, 256), CLEAR)
    # Under everything, plain hide, so no part of the model can show a hole.
    for y in range(256):
        for x in range(256):
            image.putpixel((x, y), shade(DRAGON_HIDE, 0.8 * rng.uniform(0.9, 1.1)) + (255,))
    for box, colour in DRAGON_BOXES:
        for side, (x, y, w, h) in faces(box).items():
            for py in range(max(0, y), min(256, y + h)):
                for px in range(max(0, x), min(256, x + w)):
                    # Scales: every fourth row and column a little darker.
                    scale = 0.86 if (px % 4 == 0 or py % 4 == 0) else 1.0
                    image.putpixel((px, py), shade(colour, SHADE[side] * scale * rng.uniform(0.9, 1.1)) + (255,))
    # Dark sockets on the front of the head, behind where the eyes glow.
    for px, py in dragon_eye_pixels():
        image.putpixel((px, py), (8, 14, 60, 255))
    return image


def dragon_eye_pixels():
    fx, fy, _, _ = faces(DRAGON_HEAD_BOX)["front"]
    return [(fx + dx, fy + dy) for dy in (4, 5) for dx in (1, 2, 3, 4, 11, 12, 13, 14)]


def mocker_dragon_eyes():
    image = Image.new("RGBA", (256, 256), CLEAR)
    for px, py in dragon_eye_pixels():
        image.putpixel((px, py), EYE_MIDDLE if py % 2 == 0 else EYE_EDGE)
    return image


FRAME_PURPLE = (112, 66, 168)


def frame_top():
    """The top of a purple frame: a pale rim, and a dark socket in the middle where the eye goes."""
    rng = random.Random(SEED + 4)
    image = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            factor = 1.25 if edge == 0 else 0.8 if edge == 1 else 1.0
            if 4 <= x <= 11 and 4 <= y <= 11:
                factor = 0.45 if 5 <= x <= 10 and 5 <= y <= 10 else 0.7
            image.putpixel((x, y), shade(FRAME_PURPLE, factor * rng.uniform(0.93, 1.07)) + (255,))
    return image


def frame_side():
    """The side of a purple frame. The block is 13 high, so the game shows rows 3 to 15."""
    rng = random.Random(SEED + 5)
    image = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(16):
        for x in range(16):
            factor = 1.25 if y in (3, 4) else 0.8 if y == 5 or y == 15 else 1.0
            if y > 5 and (x + (y // 4) * 3) % 8 == 0:
                factor = 0.75      # joints between the stones
            image.putpixel((x, y), shade(FRAME_PURPLE, factor * rng.uniform(0.93, 1.07)) + (255,))
    return image


def frame_eye():
    """The eye of mocker sitting in a frame. The game shows the middle square from above, and the strip at the top from the sides."""
    image = Image.new("RGBA", (16, 16), CLEAR)
    dark, blue, pale, pupil = (8, 14, 60, 255), (40, 84, 200, 255), (150, 235, 255, 255), (6, 10, 40, 255)
    for y in range(4, 12):
        for x in range(4, 12):
            ring = max(abs(x - 7.5), abs(y - 7.5))
            image.putpixel((x, y), dark if ring > 3 else blue if ring > 2 else pale if ring > 1 else pupil)
    for y in range(0, 3):
        for x in range(4, 12):
            image.putpixel((x, y), dark if x in (4, 11) or y == 2 else blue if y == 1 else pale)
    return image


def enlarge(image, times):
    return image.resize((image.width * times, image.height * times), Image.NEAREST)


def front_view(skin, glow):
    """The Mockerman seen from the front, put together from the front side of each box.

    This is a flat picture for the design notes. It is not how the game draws the model.
    """
    lit = Image.alpha_composite(skin, glow)

    def front(box):
        x, y, w, h = faces(box)["front"]
        return lit.crop((x, y, x + w, y + h))

    head, body, limb = front(HEAD), front(BODY_BOX), front(LIMB)
    margin = 2
    view = Image.new("RGBA", (12 + 2 * margin, 8 + 12 + 30 + 2 * margin), CLEAR)
    left = margin
    view.paste(head, (left + 2, margin))
    view.paste(body, (left + 2, margin + 8))
    view.paste(limb, (left, margin + 8))        # arms
    view.paste(limb, (left + 10, margin + 8))
    view.paste(limb, (left + 3, margin + 20))   # legs
    view.paste(limb, (left + 7, margin + 20))
    return view


def main(arguments):
    textures = {MOCKERMAN: mockerman(), EYES: eyes(), PEARL: pearl(), EGG: egg(), EYE_OF_MOCKER: eye_of_mocker(),
                MOCK_STONE: mock_stone(),
                FRAME_TOP: frame_top(), FRAME_SIDE: frame_side(), FRAME_EYE: frame_eye(),
                DRAGON: mocker_dragon(), DRAGON_EYES: mocker_dragon_eyes()}
    for column, row in PORTAL_PIECES:
        textures[portal_piece_path(column, row)] = mock_portal_piece(column, row)
        textures[ASSETS / f"block/mock_portal_turned_{column}_{row}.png"] = mock_portal_turned_piece(column, row)
    for path, image in textures.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path, optimize=False)
        if path.name.startswith("mock_portal_"):
            Path(str(path) + ".mcmeta").write_text('{\n  "animation": {\n    "frametime": %d,\n    "interpolate": true\n  }\n}\n' % PORTAL_FRAME_TIME)
        print(f"Wrote {path.relative_to(ASSETS.parents[4])} ({image.width}x{image.height})")

    if "--preview" in arguments:
        folder = Path(arguments[arguments.index("--preview") + 1])
        folder.mkdir(parents=True, exist_ok=True)
        previews = {
            "mockerman_front.png": enlarge(front_view(textures[MOCKERMAN], textures[EYES]), 8),
            "mockerman_texture.png": enlarge(Image.alpha_composite(textures[MOCKERMAN], textures[EYES]), 16),
            "mocker_pearl.png": enlarge(textures[PEARL], 16),
            "mockerman_spawn_egg.png": enlarge(textures[EGG], 16),
            "eye_of_mocker.png": enlarge(textures[EYE_OF_MOCKER], 16),
            "mock_stone.png": enlarge(textures[MOCK_STONE], 16),
            "mock_portal.png": enlarge(portal_whole_frame(0), 8),
            "mock_portal_whole.png": enlarge(whole_portal(0), 8),
            "mock_portal_tiled_4x5.png": enlarge(Image.alpha_composite(Image.new("RGBA", (64, 80), (16, 10, 28, 255)), portal_area(0, 4, 5)), 8),
            "mocker_portal_frame_top.png": enlarge(Image.alpha_composite(textures[FRAME_TOP], textures[FRAME_EYE]), 16),
            "mocker_portal_frame_side.png": enlarge(textures[FRAME_SIDE], 16),
            "mocker_dragon_texture.png": enlarge(Image.alpha_composite(textures[DRAGON], textures[DRAGON_EYES]), 3),
        }
        for name, image in previews.items():
            image.save(folder / name)
            print(f"Wrote {folder / name} ({image.width}x{image.height})")
        dark = Image.new("RGBA", (64, 80), (16, 10, 28, 255))
        turned = {piece: textures[ASSETS / f"block/mock_portal_turned_{piece[0]}_{piece[1]}.png"] for piece in PORTAL_PIECES}
        enlarge(flat_portal(turned, 0), 8).save(folder / "mock_portal_flat.png")
        films = {
            "mock_portal_tiled_4x5.gif": [enlarge(Image.alpha_composite(dark, portal_area(f, 4, 5)), 6).convert("RGB") for f in range(PORTAL_FRAMES)],
            "mock_portal_whole.gif": [enlarge(whole_portal(f), 6).convert("RGB") for f in range(PORTAL_FRAMES)],
            "mock_portal_flat.gif": [enlarge(flat_portal(turned, f), 6).convert("RGB") for f in range(PORTAL_FRAMES)],
        }
        for name, pictures in films.items():
            save_gif(pictures, folder / name)
            print(f"Wrote {folder / name} ({pictures[0].width}x{pictures[0].height}, {len(pictures)} frames)")


if __name__ == "__main__":
    main(sys.argv[1:])
