#!/usr/bin/env python3
"""Más luz y detalles en las seis recámaras de la aldea subterránea. Ejecutar después de aldeas_vivas.py.
Solo rellena huecos de aire, así que se puede repetir sin duplicar nada."""
import pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from nbtio import *

CAVE = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/data/wolfwalkers/structures/cave_village"
CORNERS = {"tavern": ["barrel[facing=up,open=false]", "potted_fern"], "market": ["hay_block[axis=y]", "barrel[facing=up,open=false]"],
           "school": ["potted_oxeye_daisy", "potted_fern"], "baths": ["potted_azalea_bush", "potted_blue_orchid"],
           "pasture": ["hay_block[axis=y]", "composter[level=3]"], "weaving": ["potted_poppy", "barrel[facing=up,open=false]"]}

for name, deco in CORNERS.items():
    path = CAVE / f"{name}.nbt"
    root = load_file(path).v
    sx, sy, sz = (i.v for i in root["size"].v)
    palette = root["palette"].v
    at = {tuple(i.v for i in b.v["pos"].v): b for b in root["blocks"].v}
    busy = {tuple(i.v for i in e.v["blockPos"].v) for e in root["entities"].v}
    kind = lambda p: palette[at[p].v["state"].v].v["Name"].v

    def put(pos, block):
        if pos in busy or kind(pos) != "minecraft:air":
            return 0
        n, props = parse(block)
        state = block_state(n, props)
        key = dumps(state)
        keys = [dumps(s) for s in palette]
        if key not in keys:
            palette.append(state); keys.append(key)
        at[pos].v["state"] = integer(keys.index(key))
        return 1

    corners = [(1, 1), (sx - 2, 1), (1, sz - 2), (sx - 2, sz - 2)]
    lights = sum(put((x, sy - 2, z), "lantern[hanging=true,waterlogged=false]") for x, z in corners)
    extra = sum(put((x, 1, z), deco[i % 2]) for i, (x, z) in enumerate(corners) if kind((x, 0, z)) != "minecraft:water")
    save_file(path, compound(root))
    print(f"{name}: +{lights} faroles, +{extra} detalles")
