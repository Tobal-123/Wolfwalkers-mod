#!/usr/bin/env python3
"""Añade decoración navideña a las plantillas .nbt. Solo rellena huecos (aire), nunca reemplaza bloques.
Ejecutar DESPUÉS de los generadores de estructuras. La plaza salvaje la trata mejorar_navidad.py."""
import os, sys, glob, collections
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nbtio import *

BASE = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/data/wolfwalkers/structures")
SKIP = {"wild_village/plaza.nbt"}
FULL = ("_planks", "_log", "_wood", "cobblestone", "stone_bricks", "mud_bricks", "packed_mud", "deepslate_bricks",
        "bricks", "_wool", "hay_block", "barrel", "stone", "deepslate", "tuff", "dirt", "podzol", "moss_block", "terracotta")
NOT_FULL = ("stairs", "slab", "wall", "fence", "button", "pressure", "carpet", "door", "stonecutter", "grindstone", "redstone", "glowstone_dust", "dirt_path", "mushroom")
SIDES = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}

def decorate(path, rel):
    root = load_file(path).v
    palette = root["palette"].v
    size = [i.v for i in root["size"].v]
    blocks = {tuple(i.v for i in b.v["pos"].v): b for b in root["blocks"].v}

    def name(p):
        return palette[blocks[p].v["state"].v].v["Name"].v.split(":")[1] if p in blocks else None

    def empty(p):   # en la superficie los huecos sin definir también valen (dentro de la plantilla); bajo tierra, solo aire
        if rel.startswith("wild_village/") and p not in blocks:
            return all(0 <= c < m for c, m in zip(p, size))
        return name(p) == "air"

    def full(p):
        n = name(p)
        return bool(n) and any(k in n for k in FULL) and not any(k in n for k in NOT_FULL)

    def near_entrance(p):
        x, y, z = p
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    n = name((x + dx, y + dy, z + dz)) or ""
                    if "door" in n or n in ("jigsaw", "ladder"):
                        return True
        return False

    def put(p, state_name, props, nbt=None):
        for i, s in enumerate(palette):
            old = s.v.get("Properties")
            if s.v["Name"].v == state_name and {k: v.v for k, v in (old.v if old else {}).items()} == props:
                break
        else:
            palette.append(block_state(state_name, props)); i = len(palette) - 1
        d = {"pos": lst([integer(c) for c in p], INT), "state": integer(i)}
        if nbt:
            d["nbt"] = nbt
        blocks[p] = compound(d)

    everywhere = [(x, y, z) for x in range(size[0]) for y in range(size[1]) for z in range(size[2])]
    cells = sorted(everywhere, key=lambda p: ((p[0] * 31 + p[2] * 17 + p[1] * 7) % 101, p))   # reparto fijo
    count = collections.Counter()
    used = []

    def spaced(p, d=3):
        return all(abs(p[0] - q[0]) + abs(p[1] - q[1]) + abs(p[2] - q[2]) >= d for q in used)

    for p in cells:
        x, y, z = p
        if not empty(p) or y < 1 or near_entrance(p) or not spaced(p):
            continue
        below, above = (x, y - 1, z), (x, y + 1, z)
        walls = [f for f, (dx, dz) in SIDES.items() if full((x + dx, y, z + dz))]
        floor = full(below) and empty(above) and (y <= 2 or not rel.startswith("wild_village/"))   # nada en los tejados
        # regalo: en el suelo, contra una pared o un mueble
        if floor and walls and count["regalo"] < 1 and name(below) not in ("barrel",):
            facing = next((f for f, (dx, dz) in SIDES.items() if empty((x + dx, y, z + dz))), None)
            if facing:
                items = [(12, "wolfwalkers:gingerbread_cookie", 4), (14, "minecraft:sweet_berries", 6)]
                slots = [compound({"Slot": byte(s), "id": string(i), "Count": byte(n)}) for s, i, n in items]
                put(p, "minecraft:chest", {"facing": facing, "type": "single", "waterlogged": "false"},
                    compound({"id": string("minecraft:chest"), "Items": lst(slots, COMPOUND)}))
                count["regalo"] += 1; used.append(p); continue
        # guirnalda: estandartes rojos y verdes en la pared, a la altura de los ojos o más
        if walls and empty(below) and y >= 2 and count["estandarte"] < 4:
            wall = walls[0]
            facing = {"north": "south", "south": "north", "west": "east", "east": "west"}[wall]
            color = ("red", "green")[count["estandarte"] % 2]
            put(p, f"minecraft:{color}_wall_banner", {"facing": facing},
                compound({"id": string("minecraft:banner")}))
            count["estandarte"] += 1; used.append(p); continue
        # luz colgante bajo techo macizo
        if full(above) and empty(below) and empty((x, y - 2, z)) and count["farol"] < 3:
            put(p, "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})
            count["farol"] += 1; used.append(p); continue
        # velas sobre muebles, mesas o junto a la pared
        if floor and walls and count["vela"] < 4:
            color = ("red", "green", "white", "red")[count["vela"]]
            put(p, f"minecraft:{color}_candle", {"candles": str(2 + count["vela"] % 2), "lit": "true", "waterlogged": "false"})
            count["vela"] += 1; used.append(p)

    root["WwNavidad"] = byte(1)   # marca para no decorar dos veces (el juego la ignora)
    root["blocks"] = lst([blocks[p] for p in sorted(blocks, key=lambda p: (p[1], p[2], p[0]))], COMPOUND)
    save_file(path, compound(root))
    return count

def main():
    for path in sorted(glob.glob(os.path.join(BASE, "**", "*.nbt"), recursive=True)):
        rel = os.path.relpath(path, BASE).replace(os.sep, "/")
        if rel in SKIP:
            continue
        if "WwNavidad" in load_file(path).v:
            print(f"{rel}: ya decorada"); continue
        print(f"{rel}: {dict(decorate(path, rel))}")

if __name__ == "__main__":
    main()
