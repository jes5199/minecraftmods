"""Draws the clouds as the game would, before and after Scarier Skies carves them.

Usage: python -I render_sky_preview.py ASSETS_DIR CARVED_DIR OUT_DIR [CLOUD_HEIGHT]

ASSETS_DIR is the client jar's assets/ folder (for the game's own clouds.png). CARVED_DIR is what
tools/CarvePreview.java wrote: clouds-carved.png (the cells the mod's own code left standing) and
placements.json (where it put each face). The carving is not redone here: this only draws.
Writes PNGs into OUT_DIR. The pictures are made from Mojang's textures: upload them, never commit them.

This is our own renderer, modelled on what 26.3's CloudRenderer and clouds.vsh do:
  * texture pixel (u, v) is the cloud cell at world x = 12u, z = 12v (u east, v south); cells are
    12 x 4 x 12 blocks; a cell exists when the pixel's alpha >= 10;
  * Fancy clouds: an extruded box per cell; underside shaded 0.7, north/south sides 0.8, west/east
    0.9, all times one cloud colour (white by day). The pixel's colour is not used by the game.
A viewer facing north and looking up sees south at the top of the view, so a face written with its
top row at the south edge (README D7) reads upright to them.
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

CELL = 12.0
THICK = 4.0
SKY = (120, 167, 255)          # the overworld's daytime sky colour, 0x78A7FF
CLOUD_ALPHA = 0.8              # approximate daytime cloud opacity
SHADE = {"down": 0.7, "ns": 0.8, "we": 0.9}
WHITE = (255, 255, 255)

assets = Path(sys.argv[1])
carved_dir = Path(sys.argv[2])
out = Path(sys.argv[3])
CLOUD_Y = float(sys.argv[4]) if len(sys.argv) > 4 else 192.33
GROUND_Y = 64.0
out.mkdir(parents=True, exist_ok=True)


def read_mask(path):
    im = Image.open(path).convert("RGBA")
    px = im.load()
    return im.size, [[px[x, y][3] >= 10 for x in range(im.size[0])] for y in range(im.size[1])]


(W, H), BEFORE = read_mask(assets / "minecraft/textures/environment/clouds.png")
size_after, AFTER = read_mask(carved_dir / "clouds-carved.png")
assert size_after == (W, H), f"carved map is {size_after}, the game's is {(W, H)}"
PLACED = json.loads((carved_dir / "placements.json").read_text())
cut = sum(BEFORE[v][u] and not AFTER[v][u] for v in range(H) for u in range(W))
added = sum(AFTER[v][u] and not BEFORE[v][u] for v in range(H) for u in range(W))
print(f"clouds.png {W}x{H}; {len(PLACED)} faces; {cut} cells cut, {added} added; cloud y {CLOUD_Y}")
assert added == 0, "carving only ever removes cells"


def shade(c, s):
    return tuple(c[i] * s for i in range(3))


def over_sky(c, a):
    return tuple(int(SKY[i] * (1 - a) + c[i] * a + 0.5) for i in range(3))


def cast(ox, oy, oz, dx, dy, dz, mask, fog_end):
    """A ray from below against the cloud layer (Fancy)."""
    if dy <= 1e-6:
        return SKY
    t0 = (CLOUD_Y - oy) / dy
    x, z = ox + dx * t0, oz + dz * t0
    dist = t0
    u, v = math.floor(x / CELL), math.floor(z / CELL)
    if mask[v % H][u % W]:
        c = shade(WHITE, SHADE["down"])
    else:
        # 2D DDA through the 4-block slab, looking for a side face
        t1 = (CLOUD_Y + THICK - oy) / dy
        su = 1 if dx > 0 else -1
        sv = 1 if dz > 0 else -1
        tdu = abs(CELL / dx) if abs(dx) > 1e-9 else math.inf
        tdv = abs(CELL / dz) if abs(dz) > 1e-9 else math.inf
        nu = ((u + (su > 0)) * CELL - ox) / dx if abs(dx) > 1e-9 else math.inf
        nv = ((v + (sv > 0)) * CELL - oz) / dz if abs(dz) > 1e-9 else math.inf
        c = None
        for _ in range(64):
            if nu < nv:
                if nu > t1:
                    break
                u += su
                tt, face = nu, "we"
                nu += tdu
            else:
                if nv > t1:
                    break
                v += sv
                tt, face = nv, "ns"
                nv += tdv
            if mask[v % H][u % W]:
                c = shade(WHITE, SHADE[face])
                dist = tt
                break
        if c is None:
            return SKY
    a = CLOUD_ALPHA * (1.0 - min(1.0, dist / fog_end))
    return over_sky(c, a)


def perspective(mask, cam, yaw_deg, pitch_deg, fov_deg, size, fog_end=2048.0, ss=1):
    """yaw 0 = facing north (-z). pitch up positive."""
    Wd, Hd = size
    img = Image.new("RGB", (Wd, Hd))
    p = img.load()
    yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
    fx, fy, fz = math.sin(yaw) * math.cos(pitch), math.sin(pitch), -math.cos(yaw) * math.cos(pitch)
    rx, ry, rz = math.cos(yaw), 0.0, math.sin(yaw)                # right (east when facing north)
    ux, uy, uz = ry * fz - rz * fy, rz * fx - rx * fz, rx * fy - ry * fx  # up = right x forward
    tanh = math.tan(math.radians(fov_deg) / 2)
    aspect = Wd / Hd
    ox, oy, oz = cam
    for j in range(Hd):
        for i in range(Wd):
            acc = [0, 0, 0]
            for sj in range(ss):
                for si in range(ss):
                    sx = (2 * (i + (si + 0.5) / ss) / Wd - 1) * tanh * aspect
                    sy = (1 - 2 * (j + (sj + 0.5) / ss) / Hd) * tanh
                    dx, dy, dz = fx + sx * rx + sy * ux, fy + sx * ry + sy * uy, fz + sx * rz + sy * uz
                    n = math.sqrt(dx * dx + dy * dy + dz * dz)
                    c = cast(ox, oy, oz, dx / n, dy / n, dz / n, mask, fog_end)
                    acc[0] += c[0]; acc[1] += c[1]; acc[2] += c[2]
            q = ss * ss
            p[i, j] = (acc[0] // q, acc[1] // q, acc[2] // q)
    return img


def from_below(mask, px):
    """The whole map from below, by a viewer facing north: east right, south up."""
    img = Image.new("RGB", (W * px, H * px), SKY)
    d = ImageDraw.Draw(img)
    c = over_sky(shade(WHITE, SHADE["down"]), CLOUD_ALPHA)
    for v in range(H):
        for u in range(W):
            if mask[v][u]:
                y = (H - 1 - v) * px
                d.rectangle([u * px, y, u * px + px - 1, y + px - 1], fill=c)
    return img


def sides(a, b, caption, labels=("the game's clouds", "with Scarier Skies")):
    gap, top = 12, 44
    img = Image.new("RGB", (a.width + b.width + gap, max(a.height, b.height) + top), (24, 24, 28))
    img.paste(a, (0, top))
    img.paste(b, (a.width + gap, top))
    d = ImageDraw.Draw(img)
    d.text((6, 4), caption, fill=(235, 235, 235))
    d.text((6, 24), labels[0], fill=(255, 220, 120))
    d.text((a.width + gap + 6, 24), labels[1], fill=(255, 220, 120))
    return img


def stack(imgs):
    w = max(i.width for i in imgs)
    img = Image.new("RGB", (w, sum(i.height for i in imgs)), (24, 24, 28))
    y = 0
    for i in imgs:
        img.paste(i, (0, y))
        y += i.height
    return img


def closeup(placed, fname, note):
    rows = []
    for p in placed:
        k = p["size"]
        span = k * CELL
        # face centre in world coords; camera on the ground, south of it, looking north and up 60 deg
        cx, cz = (p["u"] + k / 2) * CELL, (p["v"] + k / 2) * CELL
        rise = CLOUD_Y - GROUND_Y
        cam = (cx, GROUND_Y, cz + rise / math.tan(math.radians(60)))
        fov = 2 * math.degrees(math.atan(span * 1.25 / math.hypot(rise, rise / math.tan(math.radians(60)))))
        a = perspective(BEFORE, cam, 0, 60, max(fov, 30), (360, 270), ss=2)
        b = perspective(AFTER, cam, 0, 60, max(fov, 30), (360, 270), ss=2)
        cap = (f"{p['mob']}  blob {p['blob']}  {k}x{k} face at map ({p['u']},{p['v']})"
               + (", dark face: bright eyes cut" if p["dark"] else ""))
        rows.append(sides(a, b, cap))
        print(f"  {fname}: {cap}")
    head = Image.new("RGB", (rows[0].width, 40), (24, 24, 28))
    ImageDraw.Draw(head).text((6, 6), note, fill=(235, 235, 235))
    stack([head] + rows).save(out / fname)


def ground(fname, cam, label, fov=70):
    a = perspective(BEFORE, cam, 0, 45, fov, (640, 360))
    b = perspective(AFTER, cam, 0, 45, fov, (640, 360))
    cap = (f"{label}: ground-level view from x={cam[0]:.0f} y={GROUND_Y:.0f} z={cam[2]:.0f}, facing north, "
           f"pitch 45, FOV {fov}, clouds at y={CLOUD_Y}, Fancy")
    sides(a, b, cap).save(out / fname)
    print(f"  {fname}: {cap}")


def wide(fname):
    counts = {}
    for p in PLACED:
        key = f"{p['mob']} {p['size']}"
        counts[key] = counts.get(key, 0) + 1
    cap = (f"whole {W}x{H} clouds.png from below (facing north: east right, south up), 3 px/cell. "
           f"{len(PLACED)} faces: " + ", ".join(f"{n} {m}" for m, n in sorted(counts.items())))
    sides(from_below(BEFORE, 3), from_below(AFTER, 3), cap).save(out / fname)
    print(f"  {fname}: {cap}")


# One closeup per mob, 8x8 faces first; then every 8x8 face not already shown.
shown, seen = [], set()
for p in sorted(PLACED, key=lambda p: (-p["size"], p["v"], p["u"])):
    if p["mob"] not in seen:
        shown.append(p)
        seen.add(p["mob"])
for p in PLACED:
    if p["size"] == 8 and p not in shown:
        shown.append(p)
closeup(shown, "closeup.png",
        f"faces seen from the ground (y={GROUND_Y:.0f}) looking north and up 60 deg at clouds y={CLOUD_Y}; "
        f"one per mob that came up, and every 8x8 face ({len(PLACED)} faces in all)")

rise = CLOUD_Y - GROUND_Y
for i, p in enumerate([q for q in shown if q["size"] == 8][:2] + [q for q in shown if q["size"] == 6][:1]):
    k = p["size"]
    cam = ((p["u"] + k / 2) * CELL, GROUND_Y, (p["v"] + k / 2) * CELL + rise / math.tan(math.radians(38)))
    ground(f"ground-aimed-{i + 1}-{p['mob']}.png", cam, f"aimed at the {p['mob']} {k}x{k} face")
rng = random.Random(26_3)
for i in range(2):
    cam = (rng.uniform(0, W * CELL), GROUND_Y, rng.uniform(0, H * CELL))
    ground(f"ground-random-{i + 1}.png", cam, f"a random spot (seed 263, #{i + 1})")
wide("sky-wide.png")
print("done")
