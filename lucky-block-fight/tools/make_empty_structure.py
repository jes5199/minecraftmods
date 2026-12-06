#!/usr/bin/env python3
"""Writes the empty structure that the game tests run in.

A game test needs a structure to mark out its space. This one is a cube of air, so every test
starts from nothing and places its own blocks.

    python3 tools/make_empty_structure.py            writes the 5x5x5 structure
    python3 tools/make_empty_structure.py --check F  checks this script against a known 3x3x3 file

The file is gzipped NBT, written by hand here so that no Minecraft tools are needed.
"""

import gzip
import struct
import sys
from pathlib import Path

SIZE = 5
OUTPUT = Path(__file__).resolve().parent.parent / "src/main/resources/data/luckyblockfight/structure/gametest_empty.nbt"

# Old enough that the game upgrades it on load, which does nothing to air.
DATA_VERSION = 2865

TAG_END, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 0, 3, 8, 9, 10


def name(text):
    raw = text.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


def named(tag, key):
    return bytes([tag]) + name(key)


def int_list(values):
    return bytes([TAG_INT]) + struct.pack(">i", len(values)) + b"".join(struct.pack(">i", v) for v in values)


def structure(size):
    blocks = b""
    count = 0
    for y in range(size):
        for x in range(size):
            for z in range(size):
                blocks += named(TAG_LIST, "pos") + int_list([x, y, z])
                blocks += named(TAG_INT, "state") + struct.pack(">i", 0)
                blocks += bytes([TAG_END])
                count += 1

    out = named(TAG_COMPOUND, "")
    out += named(TAG_LIST, "size") + int_list([size, size, size])
    out += named(TAG_LIST, "entities") + bytes([TAG_END]) + struct.pack(">i", 0)
    out += named(TAG_LIST, "blocks") + bytes([TAG_COMPOUND]) + struct.pack(">i", count) + blocks
    out += named(TAG_LIST, "palette") + bytes([TAG_COMPOUND]) + struct.pack(">i", 1)
    out += named(TAG_STRING, "Name") + name("minecraft:air") + bytes([TAG_END])
    out += named(TAG_INT, "DataVersion") + struct.pack(">i", DATA_VERSION)
    out += bytes([TAG_END])
    return out


def main():
    if len(sys.argv) == 3 and sys.argv[1] == "--check":
        known = gzip.open(sys.argv[2]).read()
        ours = structure(3)
        if known != ours:
            sys.exit("This script's 3x3x3 structure differs from " + sys.argv[2])
        print("Matches", sys.argv[2], "byte for byte:", len(ours), "bytes")
        return
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    # mtime=0 keeps the file the same from one run to the next.
    with gzip.GzipFile(OUTPUT, "wb", mtime=0) as file:
        file.write(structure(SIZE))
    print("Wrote", OUTPUT)


if __name__ == "__main__":
    main()
