#!/usr/bin/env python3
"""Packs the mod jar into a CurseForge profile that players can import.

    python3 tools/package_curseforge.py build/libs/luckyblockfight-1.1.0.jar dist

Writes LuckyBlockFight-<version>-curseforge.zip into the output folder. The Minecraft, NeoForge and
mod versions come from gradle.properties, and the jar's name must carry the same mod version.
"""
import json
import pathlib
import sys
import zipfile

AUTHOR = "Jes and Isaac Dolan-Wolfe"


def properties(path):
    values = {}
    for line in path.read_text().splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip()
    return values


def manifest(props):
    return {
        "minecraft": {
            "version": props["minecraft_version"],
            "modLoaders": [{"id": "neoforge-" + props["neo_version"], "primary": True}],
        },
        "manifestType": "minecraftModpack",
        "manifestVersion": 1,
        "name": props["mod_name"],
        "version": props["mod_version"],
        "author": AUTHOR,
        "files": [],
        "overrides": "overrides",
    }


def main(jar, out_dir, props_path=None):
    jar = pathlib.Path(jar)
    props = properties(pathlib.Path(props_path) if props_path else pathlib.Path(__file__).resolve().parent.parent / "gradle.properties")
    expected = f"{props['mod_id']}-{props['mod_version']}.jar"
    if jar.name != expected:
        sys.exit(f"{jar.name} is not the jar for this version, which would be {expected}")
    if jar.stat().st_size < 100_000:
        sys.exit(f"{jar} is only {jar.stat().st_size} bytes, which is too small to be the mod")
    out = pathlib.Path(out_dir) / f"{props['mod_name'].replace(' ', '')}-{props['mod_version']}-curseforge.zip"
    out.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as pack:
        pack.writestr("manifest.json", json.dumps(manifest(props), indent=2) + "\n")
        pack.write(jar, f"overrides/mods/{jar.name}")
    print(f"Wrote {out} ({out.stat().st_size} bytes)")


if __name__ == "__main__":
    main(*sys.argv[1:])
