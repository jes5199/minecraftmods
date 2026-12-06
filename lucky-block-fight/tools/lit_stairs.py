#!/usr/bin/env python3
"""Gives redstone lamp stairs and copper bulb stairs their lit looks.

Run after tools/GenerateStairs.java, which writes every stair as if it had one look:

    python3 tools/lit_stairs.py src/main/resources

For each of those stairs this writes a model per look, by putting the look's texture into copies of
the plain models, and rewrites the blockstate file so each shape picks its model by "lit" (and
"powered", for bulbs). Running it twice changes nothing.
"""
import json
import pathlib
import re
import sys

# Look name -> (blockstate condition, texture suffix). The plain look comes first and keeps the
# models GenerateStairs wrote.
LAMP = [("", "lit=false", ""), ("_lit", "lit=true", "_on")]
BULB = [
    ("", "lit=false,powered=false", ""),
    ("_powered", "lit=false,powered=true", "_powered"),
    ("_lit", "lit=true,powered=false", "_lit"),
    ("_lit_powered", "lit=true,powered=true", "_lit_powered"),
]
SHAPES = ["", "_inner", "_outer"]
NS = "luckyblockfight"


def main(resources):
    assets = pathlib.Path(resources) / "assets" / NS
    bases = [line.strip().split(":")[1] for line in (pathlib.Path(resources) / NS / "extra_stair_bases.txt").read_text().split()]
    done = 0
    for base in bases:
        if base == "redstone_lamp":
            looks = LAMP
        elif base == "copper_bulb" or base.endswith("_copper_bulb"):
            looks = BULB
        else:
            continue
        name = base + "_stairs"
        for shape in SHAPES:
            plain = json.loads((assets / "models" / "block" / f"{name}{shape}.json").read_text())
            for look, _, suffix in looks[1:]:
                model = json.loads(json.dumps(plain))
                model["textures"] = {key: value + suffix for key, value in plain["textures"].items()}
                (assets / "models" / "block" / f"{name}{look}{shape}.json").write_text(json.dumps(model, indent=2) + "\n")
        path = assets / "blockstates" / f"{name}.json"
        variants = json.loads(path.read_text())["variants"]
        out = {}
        for key, variant in variants.items():
            # Drop conditions from an earlier run, and keep only that run's plain look.
            parts = [part for part in key.split(",") if not part.startswith(("lit=", "powered="))]
            if parts != key.split(",") and ("lit=true" in key or "powered=true" in key):
                continue
            shape_model = re.sub(r"_(lit_powered|lit|powered)(?=(_inner|_outer)?$)", "", variant["model"])
            for look, condition, _ in looks:
                changed = dict(variant)
                changed["model"] = re.sub(rf"{name}(?=(_inner|_outer)?$)", name + look, shape_model)
                out[",".join(parts + [condition])] = changed
        path.write_text(json.dumps({"variants": out}, indent=2) + "\n")
        done += 1
    print(f"Gave {done} stairs their lit looks")


if __name__ == "__main__":
    main(sys.argv[1])
