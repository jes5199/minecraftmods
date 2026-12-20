#!/usr/bin/env python3
"""Draws Piston Breaking's halves next to the game's own pistons, and checks their pictures.

    python3 tools/render_preview.py ASSETS OLD_REF OUT EXAMPLES

ASSETS is the assets folder unzipped from the game's client jar (holding minecraft/textures,
minecraft/models and minecraft/blockstates). OLD_REF is a git ref (such as piston-breaking-v0.2.0)
whose models and pictures are drawn as "old"; they are read with `git show`. OUT gets
preview.png, one picture with a row each for old, new and the game's own, and every tile of it on
its own, enlarged; and telescoping.png, a telescoping piston unfolded round a bend.

EXAMPLES is the JSON that tools/ExpanderExamples.java prints: telescoping pistons laid out along
the mod's own ExpanderPath.unfold. Each is drawn large, as expanders-<name>.png, with the
expander items (expanders-items.png) and the folded telescoping pistons (expanders-folded.png).

It fails (exits 1) if a picture named by this mod's models is neither in the game nor in the mod,
if a model can't be drawn, or if the models of an example don't join up along its path: each
block's rods must reach just the faces the path goes through, and a head's plate must face the
way it travels (check_joins). That check is first run on a copy of an example with an elbow
turned the wrong way, and fails if it doesn't catch it. No picture of the game's is kept in this
repository; they are read from ASSETS while this runs.
"""

import io
import json
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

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


def from_behind(p):
    """A half turn about the vertical, so that a scene drawn after it is seen from up, north and west."""
    return (-p[0], p[1], -p[2])


def draw_model(canvas, src, ident, rx=0, ry=0, offset=(0, 0, 0), turn=None):
    textures, elements = load_model(src, ident)
    turn = turn or (lambda p: p)
    place = lambda p: turn(tuple(a + o for a, o in zip(rot_y(rot_x(p, rx), ry), offset)))
    for e in elements:
        for name, f in e["faces"].items():
            n = rot_y(rot_x(tuple(8 + c for c in NORMALS[name]), rx), ry)
            n = tuple(round(c - 8) for c in n)
            if sum(a * b for a, b in zip(turn(n), VIEW)) <= 0:
                continue
            final = next(k for k, v in NORMALS.items() if v == n)
            tex = src.texture(resolve(textures, f["texture"], ident))
            pic = face_picture(tex, f.get("uv") or default_uv(name, e["from"], e["to"]), f.get("rotation", 0))
            if pic is None:
                continue
            canvas.face([place(p) for p in face_corners(name, e["from"], e["to"])], pic, SHADE[final])


def draw_block(canvas, src, block, state, offset=(0, 0, 0), turn=None):
    for entry in blockstate_models(src, block, state):
        draw_model(canvas, src, entry["model"], entry.get("x", 0), entry.get("y", 0), offset, turn)


def tile(src, blocks):
    """One picture of up to two blocks stacked; blocks is [(block id, state, (dx, dy, dz))]."""
    w, h = round(32 * 0.8660254 * UNIT) + 4, round(48 * UNIT) + 4
    c = Canvas(w, h, w // 2, round(32 * UNIT) + 2)
    for block, state, off in blocks:
        draw_block(c, src, block, state, off)
    return c.img


# The expanders (EXPANDERS.md D16): examples drawn large, and the check that their models join up.

OPPOSITE = {"up": "down", "down": "up", "north": "south", "south": "north", "east": "west", "west": "east"}
AXES = {"x": 0, "y": 1, "z": 2}
FACE = {"down": (1, 0), "up": (1, 16), "north": (2, 0), "south": (2, 16), "west": (0, 0), "east": (0, 16)}


def placed_boxes(src, block, state):
    """Every element of the block's models, as (from, to) after the block state's turns."""
    boxes = []
    for entry in blockstate_models(src, block, state):
        _, elements = load_model(src, entry["model"])
        rx, ry = entry.get("x", 0), entry.get("y", 0)
        for e in elements:
            a = rot_y(rot_x(tuple(e["from"]), rx), ry)
            b = rot_y(rot_x(tuple(e["to"]), rx), ry)
            boxes.append((tuple(min(p, q) for p, q in zip(a, b)), tuple(max(p, q) for p, q in zip(a, b))))
    return boxes


def openings(boxes):
    """(rods, plates): the faces a rod at most 6 pixels across reaches at its middle, and the faces a whole-face plate at most 4 thick lies on."""
    rods, plates = set(), set()
    for f, t in boxes:
        for face, (axis, edge) in FACE.items():
            if not (t[axis] >= 16 if edge == 16 else f[axis] <= 0):
                continue
            b, c = [i for i in range(3) if i != axis]
            across = (t[b] - f[b], t[c] - f[c])
            if f[b] < 8 < t[b] and f[c] < 8 < t[c] and max(across) <= 6:
                rods.add(face)
            if min(across) >= 16 and t[axis] - f[axis] <= 4:
                plates.add(face)
    return rods, plates


def check_joins(src, example):
    """What is wrong with how the example's models join up along its path; empty if nothing."""
    bad = []
    blocks = example["blocks"]
    if len(blocks) < 2:
        return [f"{example['name']}: only {len(blocks)} blocks, nothing to join"]
    for i, b in enumerate(blocks):
        rods, plates = openings(placed_boxes(src, b["block"], b["state"]))
        role, came, goes = b["role"], b["in"], b["out"]
        want_rods = {"base": {goes}, "straight": {OPPOSITE[came], goes}, "elbow": {OPPOSITE[came], goes}, "head": {OPPOSITE[came]}}[role]
        want_plates = {goes} if role == "head" else set()
        where = f"{example['name']} block {i} ({role}, {b['block']} {b['state']} at {b['pos']})"
        if rods != want_rods:
            bad.append(f"{where}: rods reach {sorted(rods)}, the path goes through {sorted(want_rods)}")
        if plates != want_plates:
            bad.append(f"{where}: plates on {sorted(plates) or 'no face'}, should be on {sorted(want_plates) or 'no face'}")
        if i > 0:
            prev = blocks[i - 1]
            step = tuple(p - q for p, q in zip(b["pos"], prev["pos"]))
            if step != NORMALS[prev["out"]]:
                bad.append(f"{where}: is not one block {prev['out']} of the block before")
    return bad


def self_test_joins(src, examples):
    """The check must catch an elbow turned the wrong way; if it doesn't, it is blind."""
    for ex in examples:
        for i, b in enumerate(ex["blocks"]):
            if b["block"] == "pistonbreaking:expander_elbow":
                wrong = json.loads(json.dumps(ex))
                st = wrong["blocks"][i]["state"]
                st["front"] = OPPOSITE[st["front"]] if OPPOSITE[st["front"]] != st["back"] else next(d for d in OPPOSITE if d not in (st["front"], st["back"]))
                caught = check_joins(src, wrong)
                print(f"self-test: {ex['name']} with block {i}'s elbow turned to {st['front']}: " + (f"caught ({caught[0]})" if caught else "NOT caught"))
                return bool(caught)
    print("self-test: no example has an elbow to turn")
    return False


# On a face, which model axis the picture's u (left to right) and v run along, before any rotation.
UV_AXES = {"up": (0, 2), "down": (0, 2), "north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1)}


def check_mark(src):
    """The mark (6 by 4 pixels) must lie the same way on every side: its long side across the
    piston, which in the unturned model faces north (z), and its picture's long side along that."""
    bad = []
    for name in ("telescoping_mark", "telescoping_mark_inventory"):
        ident = f"pistonbreaking:block/{name}"
        _, elements = load_model(src, ident)
        axis = 2 if name == "telescoping_mark" else 1  # the inventory piston faces up
        faces = 0
        for e in elements:
            for face, f in e["faces"].items():
                if f["texture"] != "#mark":
                    continue
                faces += 1
                plane = FACE[face][0]
                others = [i for i in range(3) if i != plane]
                size = {i: round(e["to"][i] - e["from"][i]) for i in others}
                along = [i for i in others if i == axis]
                across = [i for i in others if i != axis]
                u_axis = UV_AXES[face][0] if f.get("rotation", 0) % 180 == 0 else UV_AXES[face][1]
                where = f"{name} {face} face"
                if along and size[along[0]] != 4:
                    bad.append(f"{where}: {size[along[0]]} pixels along the piston, not 4")
                if size[across[0]] != 6:
                    bad.append(f"{where}: {size[across[0]]} pixels across the piston, not 6")
                if u_axis != across[0]:
                    bad.append(f"{where}: the picture's long side runs along the piston, not across it")
        if faces < 4:
            bad.append(f"{name}: only {faces} faces show the mark, not 4")
    return bad


def font(size):
    try:
        return ImageFont.load_default(size=size)
    except TypeError:  # Pillow before 10.1
        return ImageFont.load_default()


def view(src, blocks, turn=None):
    """The blocks drawn on one picture sized to fit them."""
    t = turn or (lambda p: p)
    corners = [project(t(tuple(16 * c + d for c, d in zip(pos, (dx, dy, dz)))))
               for _, _, pos in blocks for dx in (0, 16) for dy in (0, 16) for dz in (0, 16)]
    xs, ys = [c[0] for c in corners], [c[1] for c in corners]
    pad = 12
    w, h = int(max(xs) - min(xs)) + 2 * pad, int(max(ys) - min(ys)) + 2 * pad
    canvas = Canvas(w, h, pad - min(xs), pad - min(ys))
    for block, state, pos in blocks:
        draw_block(canvas, src, block, state, tuple(16 * c for c in pos), turn)
    return canvas.img


def scene(src, blocks, title, unit_scale=2):
    """The blocks seen from the south-east and, beside that, from the north-west, enlarged unit_scale times, with a title."""
    views = [("from up, south and east", view(src, blocks)), ("from up, north and west", view(src, blocks, from_behind))]
    views = [(label, img.resize((img.width * unit_scale, img.height * unit_scale), Image.NEAREST)) for label, img in views]
    top, gap = 80, 40
    sheet = Image.new("RGBA", (max(sum(img.width for _, img in views) + gap * 3, 900), max(img.height for _, img in views) + top + 10), (40, 44, 52, 255))
    draw = ImageDraw.Draw(sheet)
    draw.text((12, 10), title, fill=(235, 235, 235), font=font(22))
    x = gap
    for label, img in views:
        draw.text((x, 46), label, fill=(190, 190, 190), font=font(18))
        sheet.alpha_composite(img, (x, top))
        x += img.width + gap
    return sheet


def draw_expanders(src, examples, out):
    """The expander items, the folded pistons and the examples, each its own large picture. Returns False on a problem."""
    # The items: flat pictures, as the game draws them in a hand or the inventory.
    names = [("piston_expander", "Piston Expander"), ("bent_piston_expander", "Bent Piston Expander")]
    size = 16 * 24
    sheet = Image.new("RGBA", (len(names) * (size + 40) + 40, size + 90), (40, 44, 52, 255))
    draw = ImageDraw.Draw(sheet)
    for i, (item, label) in enumerate(names):
        model = src.json("models", f"pistonbreaking:item/{item}")
        pic = src.texture(model["textures"]["layer0"]).resize((size, size), Image.NEAREST)
        x = 40 + i * (size + 40)
        sheet.alpha_composite(pic, (x, 60))
        draw.text((x, 18), label, fill=(235, 235, 235), font=font(22))
    sheet.save(out / "expanders-items.png")

    # Folded, as placed (facing up and facing north) and as the item (the game's inventory piston with the mark).
    folded = []
    for sticky in ("", "sticky_"):
        for facing in ("up", "north"):
            c = Canvas(160, 200, 80, 136)
            draw_block(c, src, f"pistonbreaking:{sticky}telescoping_piston", {"facing": facing, "extended": "false"})
            folded.append((f"{sticky.replace('_', ' ')}placed facing {facing}", c.img))
        c = Canvas(160, 200, 80, 136)
        draw_model(c, src, f"minecraft:block/{sticky}piston_inventory")
        draw_model(c, src, "pistonbreaking:block/telescoping_mark_inventory")
        folded.append((f"{sticky.replace('_', ' ')}item", c.img))
    k = 3
    sheet = Image.new("RGBA", (3 * 160 * k, 2 * (200 * k + 40) + 50), (40, 44, 52, 255))
    draw = ImageDraw.Draw(sheet)
    draw.text((12, 10), "Folded telescoping pistons (top row plain, bottom row sticky)", fill=(235, 235, 235), font=font(22))
    for i, (label, img) in enumerate(folded):
        x, y = (i % 3) * 160 * k, 50 + (i // 3) * (200 * k + 40)
        sheet.alpha_composite(img.resize((160 * k, 200 * k), Image.NEAREST), (x, y + 30))
        draw.text((x + 12, y), label, fill=(210, 210, 210), font=font(20))
    sheet.save(out / "expanders-folded.png")

    for ex in examples:
        blocks = [(b["block"], b["state"], tuple(b["pos"])) for b in ex["blocks"]]
        scene(src, blocks, ex["title"]).save(out / f"expanders-{ex['name']}.png")
    print(f"Wrote expanders-items.png, expanders-folded.png and {len(examples)} examples")


def main(argv):
    if len(argv) != 5:
        print(__doc__)
        return 2
    vanilla, old_ref, out, examples_file = Path(argv[1]), argv[2], Path(argv[3]), Path(argv[4])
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

    # The expanders: the examples' models must join up along their paths, and the check must be able to fail.
    examples = json.loads(examples_file.read_text())
    if not examples:
        print(f"FAIL: {examples_file} holds no examples")
        return 1
    if not self_test_joins(new, examples):
        print("FAIL: the join check didn't catch an elbow turned the wrong way, so it can't be trusted")
        return 1
    bad = []
    for ex in examples:
        problems = check_joins(new, ex)
        print(f"{'ok' if not problems else 'FAIL'}: {ex['name']}: {len(ex['blocks'])} blocks" + ("" if not problems else ", " + str(len(problems)) + " problems"))
        bad += problems
    if bad:
        for b in bad:
            print(f"FAIL: {b}")
        return 1
    bad = check_mark(new)
    for b in bad:
        print(f"FAIL: {b}")
    if bad:
        return 1
    print("ok: the mark lies across the piston on every side")
    try:
        draw_expanders(new, examples, out)
    except Problem as p:
        print(f"FAIL: the expanders: {p}")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
