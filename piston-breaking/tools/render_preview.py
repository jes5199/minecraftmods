#!/usr/bin/env python3
"""Draws Piston Breaking's halves next to the game's own pistons, and checks their pictures.

    python3 tools/render_preview.py ASSETS OLD_REF OUT

ASSETS is the assets folder unzipped from the game's client jar (holding minecraft/textures,
minecraft/models and minecraft/blockstates). OLD_REF is a git ref (such as piston-breaking-v0.2.0)
whose models and pictures are drawn as "old"; they are read with `git show`. OUT gets
preview.png, one picture with a row each for old, new and the game's own, and every tile of it on
its own, enlarged; and telescoping.png, a telescoping piston unfolded round a bend.

It fails (exits 1) if a picture named by this mod's models is neither in the game nor in the mod,
or if a model can't be drawn. No picture of the game's is kept in this repository; they are read
from ASSETS while this runs.
"""

import io
import json
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw

MOD = Path(__file__).resolve().parent.parent
MOD_ASSETS = MOD / "src/main/resources/assets"
REPO_PATH = "piston-breaking/src/main/resources/assets"  # where git show finds the mod's assets
HALVES = ["piston_back", "piston_front", "sticky_piston_front"]
# The unfolded telescoping piston's blocks (EXPANDERS.md D16, D18): checked by the same gate, and
# drawn as a short assembly in telescoping.png.
PARTS = ["telescoping_head_plate", "sticky_telescoping_head_plate", "expander_rod_half", "expander_shaft", "expander_hub", "expander_base_rod"]
ASSEMBLY = [
    ("pistonbreaking:telescoping_piston", {"facing": "up", "extended": "true"}, (0, 0, 0)),
    ("pistonbreaking:expander_shaft", {"axis": "y"}, (0, 16, 0)),
    ("pistonbreaking:expander_elbow", {"back": "down", "front": "east"}, (0, 32, 0)),
    ("pistonbreaking:expander_shaft", {"axis": "x"}, (16, 32, 0)),
    ("pistonbreaking:telescoping_head", {"facing": "east", "back": "west"}, (32, 32, 0)),
    ("pistonbreaking:sticky_telescoping_piston", {"facing": "east", "extended": "true"}, (0, 0, 32)),
    ("pistonbreaking:sticky_telescoping_head", {"facing": "up", "back": "west"}, (16, 0, 32)),
]
UNIT = 4          # screen pixels per model pixel in preview.png
TILE_SCALE = 4    # the separate tiles are enlarged this much more, nearest neighbour
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}
NORMALS = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}
VIEW = (1, 1, 1)  # we look from up, south and east


class Problem(Exception):
    pass


def split_id(ident):
    ns, _, path = ident.partition(":") if ":" in ident else ("minecraft", "", ident)
    return ns, path


class Source:
    """Finds the JSON and pictures of one look: the working tree's or a git ref's mod files, then the game's."""

    def __init__(self, vanilla, ref=None):
        self.vanilla = Path(vanilla)
        self.ref = ref

    def mod_file(self, rel):
        if self.ref is None:
            p = MOD_ASSETS / rel
            return p.read_bytes() if p.is_file() else None
        r = subprocess.run(["git", "show", f"{self.ref}:{REPO_PATH}/{rel}"], cwd=MOD, capture_output=True)
        return r.stdout if r.returncode == 0 else None

    def read(self, kind, ident, ext):
        ns, path = split_id(ident)
        rel = f"{ns}/{kind}/{path}.{ext}"
        data = self.mod_file(rel) if ns != "minecraft" else None
        if data is None:
            p = self.vanilla / rel
            data = p.read_bytes() if p.is_file() else None
        if data is None:
            raise Problem(f"missing {kind} {ident} (looked for {rel}" + (f" at {self.ref}" if self.ref else "") + ")")
        return data

    def json(self, kind, ident):
        return json.loads(self.read(kind, ident, "json"))

    def texture(self, ident):
        img = Image.open(io.BytesIO(self.read("textures", ident, "png"))).convert("RGBA")
        return img.crop((0, 0, img.width, img.width))  # animated pictures: first frame


def load_model(src, ident):
    """Follows parents; returns (textures, elements)."""
    textures, elements, seen = {}, None, []
    while ident:
        if ident in seen:
            raise Problem(f"parent loop at {ident}")
        seen.append(ident)
        m = src.json("models", ident)
        for k, v in m.get("textures", {}).items():
            textures.setdefault(k, v)
        if elements is None and "elements" in m:
            elements = m["elements"]
        ident = m.get("parent")
        if ident and split_id(ident)[1].startswith("builtin/"):
            break
    if not elements:
        raise Problem(f"model {seen[0]} has no elements")
    return textures, elements


def resolve(textures, ref, model):
    for _ in range(10):
        if not ref.startswith("#"):
            return ref
        name = ref[1:]
        if name not in textures:
            raise Problem(f"model {model} uses #{name}, which it never names")
        ref = textures[name]
    raise Problem(f"model {model}: texture variables loop")


def texture_ids(src, ident):
    """Every picture a model really uses, plus its particle."""
    textures, elements = load_model(src, ident)
    used = {resolve(textures, f["texture"], ident) for e in elements for f in e["faces"].values()}
    if "particle" in textures:
        used.add(resolve(textures, textures["particle"], ident))
    return used


def match(cond, state):
    if "OR" in cond:
        return any(match(c, state) for c in cond["OR"])
    if "AND" in cond:
        return all(match(c, state) for c in cond["AND"])
    return all(state.get(k) in str(v).split("|") for k, v in cond.items())


def blockstate_models(src, block, state):
    bs = src.json("blockstates", block)
    picked = []
    if "variants" in bs:
        for key, v in bs["variants"].items():
            props = dict(p.split("=") for p in key.split(",") if p)
            if all(state.get(k) == val for k, val in props.items()):
                picked.append(v[0] if isinstance(v, list) else v)
                break
    for part in bs.get("multipart", []):
        if "when" not in part or match(part["when"], state):
            a = part["apply"]
            picked.append(a[0] if isinstance(a, list) else a)
    if not picked:
        raise Problem(f"no model for {block} {state}")
    return picked


def rot_x(p, deg):  # the game's x rotation: x=90 turns up into north
    x, y, z = p
    for _ in range(deg // 90 % 4):
        y, z = (z - 8) + 8, -(y - 8) + 8
    return x, y, z


def rot_y(p, deg):  # the game's y rotation: y=90 turns north into east
    x, y, z = p
    for _ in range(deg // 90 % 4):
        x, z = -(z - 8) + 8, (x - 8) + 8
    return x, y, z


def face_corners(name, f, t):
    """The 3D points at the picture's top left, top right and bottom left, before any uv rotation."""
    x1, y1, z1 = f
    x2, y2, z2 = t
    return {
        "north": ((x2, y2, z1), (x1, y2, z1), (x2, y1, z1)),
        "south": ((x1, y2, z2), (x2, y2, z2), (x1, y1, z2)),
        "east": ((x2, y2, z2), (x2, y2, z1), (x2, y1, z2)),
        "west": ((x1, y2, z1), (x1, y2, z2), (x1, y1, z1)),
        "up": ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2)),
        "down": ((x1, y1, z2), (x2, y1, z2), (x1, y1, z1)),
    }[name]


def default_uv(name, f, t):
    x1, y1, z1 = f
    x2, y2, z2 = t
    return {
        "north": [16 - x2, 16 - y2, 16 - x1, 16 - y1],
        "south": [x1, 16 - y2, x2, 16 - y1],
        "east": [16 - z2, 16 - y2, 16 - z1, 16 - y1],
        "west": [z1, 16 - y2, z2, 16 - y1],
        "up": [x1, z1, x2, z2],
        "down": [x1, 16 - z2, x2, 16 - z1],
    }[name]


def face_picture(tex, uv, rotation):
    """The part of the picture a face shows, flipped as its uv says and turned clockwise."""
    k = tex.width / 16
    u1, v1, u2, v2 = uv
    box = (round(min(u1, u2) * k), round(min(v1, v2) * k), round(max(u1, u2) * k), round(max(v1, v2) * k))
    if box[2] <= box[0] or box[3] <= box[1]:
        return None
    img = tex.crop(box)
    if u1 > u2:
        img = img.transpose(Image.FLIP_LEFT_RIGHT)
    if v1 > v2:
        img = img.transpose(Image.FLIP_TOP_BOTTOM)
    if rotation:
        img = img.rotate(-rotation, expand=True)  # PIL turns anticlockwise
    return img


def project(p):
    x, y, z = p
    return ((x - z) * 0.8660254 * UNIT, ((x + z) * 0.5 - y) * UNIT)


class Canvas:
    def __init__(self, w, h, ox, oy):
        self.w, self.h, self.ox, self.oy = w, h, ox, oy
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.px = self.img.load()
        self.depth = [[-1e9] * w for _ in range(h)]

    def face(self, corners, pic, shade):
        tl, tr, bl = corners
        (ax, ay), (bx, by), (cx, cy) = (project(p) for p in corners)
        ax, ay, bx, by, cx, cy = ax + self.ox, ay + self.oy, bx + self.ox, by + self.oy, cx + self.ox, cy + self.oy
        ex, ey, fx, fy = bx - ax, by - ay, cx - ax, cy - ay
        det = ex * fy - ey * fx
        if abs(det) < 1e-6:
            return
        d0 = sum(tl)
        de, df = sum(tr) - d0, sum(bl) - d0
        w, h = pic.size
        src = pic.load()
        xs, ys = [ax, bx, cx, bx + fx], [ay, by, cy, by + fy]
        for py in range(max(0, int(min(ys))), min(self.h, int(max(ys)) + 1)):
            row = self.depth[py]
            for qx in range(max(0, int(min(xs))), min(self.w, int(max(xs)) + 1)):
                dx, dy = qx + 0.5 - ax, py + 0.5 - ay
                s = (dx * fy - dy * fx) / det
                t = (ex * dy - ey * dx) / det
                if not (0 <= s < 1 and 0 <= t < 1):
                    continue
                d = d0 + s * de + t * df
                if d <= row[qx]:
                    continue
                r, g, b, a = src[int(s * w), int(t * h)]
                if a < 128:
                    continue
                row[qx] = d
                self.px[qx, py] = (round(r * shade), round(g * shade), round(b * shade), 255)


def draw_block(canvas, src, block, state, offset=(0, 0, 0)):
    for entry in blockstate_models(src, block, state):
        ident = entry["model"]
        textures, elements = load_model(src, ident)
        rx, ry = entry.get("x", 0), entry.get("y", 0)
        place = lambda p: tuple(a + o for a, o in zip(rot_y(rot_x(p, rx), ry), offset))
        for e in elements:
            for name, f in e["faces"].items():
                n = rot_y(rot_x(tuple(8 + c for c in NORMALS[name]), rx), ry)
                n = tuple(round(c - 8) for c in n)
                if sum(a * b for a, b in zip(n, VIEW)) <= 0:
                    continue
                final = next(k for k, v in NORMALS.items() if v == n)
                tex = src.texture(resolve(textures, f["texture"], ident))
                pic = face_picture(tex, f.get("uv") or default_uv(name, e["from"], e["to"]), f.get("rotation", 0))
                if pic is None:
                    continue
                canvas.face([place(p) for p in face_corners(name, e["from"], e["to"])], pic, SHADE[final])


def tile(src, blocks):
    """One picture of up to two blocks stacked; blocks is [(block id, state, (dx, dy, dz))]."""
    w, h = round(32 * 0.8660254 * UNIT) + 4, round(48 * UNIT) + 4
    c = Canvas(w, h, w // 2, round(32 * UNIT) + 2)
    for block, state, off in blocks:
        draw_block(c, src, block, state, off)
    return c.img


def main(argv):
    if len(argv) != 4:
        print(__doc__)
        return 2
    vanilla, old_ref, out = Path(argv[1]), argv[2], Path(argv[3])
    if not (vanilla / "minecraft/textures/block").is_dir():
        print(f"FAIL: {vanilla} has no minecraft/textures/block: not the game's assets folder")
        return 1
    out.mkdir(parents=True, exist_ok=True)
    new, old = Source(vanilla), Source(vanilla, old_ref)

    # The gate: every picture the mod's models use must be the game's or the mod's.
    bad = []
    for half in HALVES + PARTS:
        try:
            ids = texture_ids(new, f"pistonbreaking:block/{half}")
        except Problem as p:
            bad.append(f"{half}: {p}")
            continue
        for ident in sorted(ids):
            try:
                new.texture(ident)
                print(f"ok: {half} uses {ident}")
            except Problem as p:
                bad.append(f"{half}: {p}")
    if bad:
        for b in bad:
            print(f"FAIL: {b}")
        return 1

    up = {"facing": "up"}
    rows = [
        (f"old ({old_ref.rsplit('-v', 1)[-1]})", old, [[(f"pistonbreaking:{h}", up, (0, 0, 0))] for h in HALVES]),
        ("new", new, [[(f"pistonbreaking:{h}", up, (0, 0, 0))] for h in HALVES]),
        ("vanilla", new, [
            [("minecraft:piston", {"facing": "up", "extended": "false"}, (0, 0, 0))],
            [("minecraft:sticky_piston", {"facing": "up", "extended": "false"}, (0, 0, 0))],
            [("minecraft:piston", {"facing": "up", "extended": "true"}, (0, 0, 0)),
             ("minecraft:piston_head", {"facing": "up", "extended": "true", "short": "false", "type": "normal"}, (0, 16, 0))],
        ]),
    ]
    cols = ["Back", "Front", "Sticky Front"]
    vanilla_cols = ["piston", "sticky piston", "extended piston"]
    tiles = []
    failed = False
    for label, src, specs in rows:
        line = []
        for i, spec in enumerate(specs):
            try:
                img = tile(src, spec)
            except Problem as p:
                print(f"FAIL: {label} {cols[i]}: {p}")
                failed = True
                img = None
            line.append(img)
        tiles.append((label, line))
    if failed:
        return 1

    tw, th = tiles[0][1][0].size
    left, top, scale = 110, 24, 2
    sheet = Image.new("RGBA", (left + 3 * tw * scale, top + 3 * (th * scale + 16)), (40, 44, 52, 255))
    draw = ImageDraw.Draw(sheet)
    for j, name in enumerate(cols):
        draw.text((left + j * tw * scale + 8, 6), name, fill=(230, 230, 230))
    for r, (label, line) in enumerate(tiles):
        y = top + r * (th * scale + 16)
        draw.text((8, y + th * scale // 2), label, fill=(230, 230, 230))
        for j, img in enumerate(line):
            big = img.resize((tw * scale, th * scale), Image.NEAREST)
            sheet.alpha_composite(big, (left + j * tw * scale, y))
            if label == "vanilla":
                draw.text((left + j * tw * scale + 8, y + th * scale - 2), vanilla_cols[j], fill=(200, 200, 200))
            slug = label.split(" ")[0] + "-" + (vanilla_cols[j] if label == "vanilla" else cols[j]).lower().replace(" ", "_")
            img.resize((tw * TILE_SCALE, th * TILE_SCALE), Image.NEAREST).save(out / f"tile-{slug}.png")
    sheet.save(out / "preview.png")
    print(f"Wrote {out / 'preview.png'} and {3 * len(tiles)} tiles")

    # A telescoping piston, part way out round a bend, and a sticky one with a bent head.
    canvas = Canvas(420, 400, 190, 240)
    try:
        for block, state, off in ASSEMBLY:
            draw_block(canvas, new, block, state, off)
    except Problem as p:
        print(f"FAIL: the telescoping piston: {p}")
        return 1
    canvas.img.resize((840, 800), Image.NEAREST).save(out / "telescoping.png")
    print(f"Wrote {out / 'telescoping.png'}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
