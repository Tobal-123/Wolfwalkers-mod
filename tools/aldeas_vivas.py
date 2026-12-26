#!/usr/bin/env python3
"""1.17.0: recámaras nuevas en la aldea subterránea y en las ruinas, galerías que las unen y más vida en la gruta.
Uso (desde la raíz): python tools/aldeas_vivas.py  (sin dependencias; determinista).
Si se regeneran las plantillas con generate_structures.py, ejecutar este script después."""
import json, random, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from nbtio import *

DATA = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/wolfwalkers"
CAVE = DATA / "structures/cave_village"
POOLS = DATA / "worldgen/template_pool/cave_village"
rng = random.Random(1170)
NS = "wolfwalkers:"
DOOR = NS + "house_door"


def npc(t, x, y, z, role):
    t.add_entity(x, y, z, compound({"id": string(NS + "wolfwalker"), "Role": integer(role), "PersistenceRequired": integer(1)}))


def animal(t, x, y, z, kind):
    t.add_entity(x, y, z, compound({"id": string("minecraft:" + kind), "PersistenceRequired": byte(1)}))


def chest(t, x, y, z, facing, items):
    slots = [compound({"Slot": byte(i), "id": string("minecraft:" + n), "Count": byte(c)}) for i, (n, c) in enumerate(items)]
    t.set(x, y, z, f"chest[facing={facing}]", compound({"id": string("minecraft:chest"), "Items": lst(slots, COMPOUND)}))


def jigsaw(t, x, y, z, orient, name, target, pool):
    t.set(x, y, z, f"jigsaw[orientation={orient}]", compound({
        "id": string("minecraft:jigsaw"), "name": string(name), "target": string(target), "pool": string(pool),
        "final_state": string("minecraft:air"), "joint": string("aligned")}))


def room(sx, sy, sz, floor="mud_bricks", wall="packed_mud"):
    t = Template(sx, sy, sz)
    t.fill(0, 0, 0, sx - 1, sy - 1, sz - 1, "air")
    t.shell(0, 0, 0, sx - 1, sy - 1, sz - 1, wall)
    t.fill(0, 0, 0, sx - 1, 0, sz - 1, floor)
    t.set(sx // 2, 2, 0, "air")
    jigsaw(t, sx // 2, 1, 0, "north_up", DOOR, "minecraft:empty", "minecraft:empty")
    return t


def lamps(t, *cells):
    for x, z in cells:
        t.set(x, t.size[1] - 2, z, "lantern[hanging=true]")


def stair(t, x, y, z, facing):
    t.set(x, y, z, f"spruce_stairs[facing={facing},half=bottom,shape=straight]")


def fences(t):
    solid = ("_fence", "planks", "log", "stone", "bricks", "mud", "deepslate", "tuff")
    for (x, y, z), (name, props, _) in t.blocks.items():
        if name.endswith("_fence"):
            for side, dx, dz in (("north", 0, -1), ("south", 0, 1), ("west", -1, 0), ("east", 1, 0)):
                other = t.blocks.get((x + dx, y, z + dz))
                props[side] = "true" if other and any(s in other[0] for s in solid) else "false"


# ------------------------------------------------------------- recámaras habitadas
def tavern():
    t = room(13, 7, 11, floor="spruce_planks")
    for x in (3, 9):
        for z in (4, 6):
            t.set(x, 1, z, "spruce_fence"); t.set(x, 2, z, "spruce_pressure_plate")
            stair(t, x - 1, 1, z, "west"); stair(t, x + 1, 1, z, "east")
    t.fill(3, 1, 8, 9, 1, 8, "stripped_spruce_log[axis=x]")
    for x in (3, 5, 7, 9):
        t.set(x, 3, 9, "barrel[facing=north,open=false]")
        t.set(x, 2, 9, "spruce_planks"); t.set(x, 1, 9, "spruce_planks")
    t.set(6, 2, 8, "cake[bites=0]")
    t.set(1, 1, 5, "campfire[lit=true,facing=east,signal_fire=false,waterlogged=false]")
    lamps(t, (3, 3), (9, 3), (6, 6))
    npc(t, 4, 1, 9, 6); npc(t, 4, 1, 3, 2); npc(t, 8, 1, 5, 3); npc(t, 6, 1, 3, 5)
    animal(t, 2, 1, 3, "cat")
    return t


def market():
    t = room(13, 7, 11, floor="packed_mud", wall="mud_bricks")
    for x, z, wool, goods in [(1, 2, "red", "melon"), (9, 2, "yellow", "pumpkin"), (1, 7, "blue", "hay_block[axis=y]"), (9, 7, "green", "composter[level=6]")]:
        for px in (x, x + 2):
            t.fill(px, 1, z + 1, px, 2, z + 1, "spruce_fence")
        t.fill(x, 3, z, x + 2, 3, z + 1, wool + "_wool")
        t.set(x, 1, z, goods); t.set(x + 1, 1, z, "barrel[facing=up,open=false]"); t.set(x + 2, 1, z, goods)
    chest(t, 6, 1, 9, "north", [("bread", 8), ("apple", 6), ("emerald", 2)])
    lamps(t, (6, 3), (6, 7))
    npc(t, 2, 1, 4, 0); npc(t, 10, 1, 4, 6); npc(t, 2, 1, 9, 4); npc(t, 6, 1, 5, 5)
    return t


def school():
    t = room(11, 6, 11, floor="spruce_planks")
    for x in (2, 4, 6, 8):
        for z in (4, 6):
            stair(t, x, 1, z, "north")
    for x in range(2, 9):
        t.set(x, 1, 9, "bookshelf" if x != 5 else "lectern[facing=north,has_book=false]")
        t.set(x, 2, 9, "bookshelf" if x != 5 else "air")
    for z in range(3, 8):
        t.set(1, 1, z, "bookshelf")
    lamps(t, (3, 3), (7, 3), (5, 7))
    npc(t, 5, 1, 8, 1); npc(t, 3, 1, 3, 5); npc(t, 7, 1, 5, 4)
    animal(t, 8, 1, 8, "cat")
    return t


def baths():
    t = room(11, 6, 11, floor="smooth_stone", wall="tuff")
    t.fill(3, 0, 3, 7, 0, 8, "water")
    for x, z in [(2, 2), (8, 2), (2, 9), (8, 9)]:
        t.set(x, 1, z, "flowering_azalea")
    for z in range(3, 9, 2):
        stair(t, 1, 1, z, "west"); t.set(9, 1, z, "white_carpet")
    t.set(5, 1, 9, "water_cauldron[level=3]")
    lamps(t, (2, 5), (8, 5), (5, 9))
    npc(t, 2, 1, 4, 4); npc(t, 8, 1, 7, 0)
    return t


def pasture():
    t = room(13, 6, 11, floor="moss_block")
    t.fill(1, 1, 4, 11, 1, 4, "spruce_fence")
    t.set(6, 1, 4, "spruce_fence_gate[facing=south]")
    for x in (2, 3, 10):
        t.set(x, 1, 9, "hay_block[axis=y]")
    t.set(8, 1, 9, "water_cauldron[level=3]")
    for x, kind in [(3, "sheep"), (5, "sheep"), (7, "chicken"), (8, "chicken"), (9, "rabbit")]:
        animal(t, x, 1, 7, kind)
    for x in (1, 4, 9, 11):
        t.set(x, 1, 6, "fern")
    lamps(t, (3, 6), (9, 6), (6, 2))
    npc(t, 4, 1, 2, 4); npc(t, 8, 1, 2, 3)
    return t


def weaving():
    t = room(11, 6, 9, floor="spruce_planks")
    for z in (2, 4, 6):
        t.set(1, 1, z, "loom[facing=east]")
    for i, c in enumerate(["red", "orange", "yellow", "green", "blue"]):
        t.set(3 + i, 1, 7, c + "_wool"); t.set(3 + i, 2, 7, c + "_carpet")
    for x in (4, 5, 6):
        for z in (3, 4):
            t.set(x, 1, z, "brown_carpet")
    chest(t, 9, 1, 4, "west", [("white_wool", 12), ("string", 9), ("leather", 4)])
    lamps(t, (3, 3), (7, 5))
    npc(t, 3, 1, 4, 4); npc(t, 7, 1, 3, 0)
    return t


# ------------------------------------------------------------- galerías
def gallery(exit_pool, end_pool, ruined=False):
    t = Template(7, 6, 13)
    t.fill(0, 0, 0, 6, 5, 12, "air")
    t.shell(0, 0, 0, 6, 5, 12, "packed_mud")
    t.fill(0, 0, 0, 6, 0, 12, "mud_bricks")
    for z in (3, 9):
        for x in (1, 5):
            t.fill(x, 1, z, x, 4, z, "stripped_spruce_log[axis=y]")
        t.fill(2, 4, z, 4, 4, z, "spruce_planks")
    t.set(3, 2, 0, "air")
    jigsaw(t, 3, 1, 0, "north_up", DOOR, "minecraft:empty", "minecraft:empty")
    for x, y, z, orient, pool in [(0, 1, 6, "west_up", exit_pool), (6, 1, 6, "east_up", exit_pool), (3, 1, 12, "south_up", end_pool)]:
        t.set(x, 2, z, "air")
        jigsaw(t, x, y, z, orient, NS + "hall_exit", DOOR, pool)
    if ruined:
        for x, z in [(2, 2), (4, 5), (2, 8), (4, 10)]:
            t.set(x, 1, z, rng.choice(["gravel", "cobblestone", "cobweb"]))
    else:
        t.set(3, 3, 3, "lantern[hanging=true]"); t.set(3, 3, 9, "lantern[hanging=true]")
        t.set(1, 1, 7, "potted_fern"); t.set(5, 1, 5, "barrel[facing=up,open=false]")
        npc(t, 3, 1, 6, 0)
    return t


# ------------------------------------------------------------- recámaras en ruinas
def ruin(t, holes=0.18, clutter=14):
    """Derrumba una recámara: agujeros en muros y techo, escombro, telarañas; sin habitantes."""
    sx, sy, sz = t.size
    t.entities.clear()
    for (x, y, z), (name, props, nbt) in list(t.blocks.items()):
        if name == "minecraft:jigsaw":
            continue
        if name == "minecraft:lantern":
            t.set(x, y, z, "cobweb")
        elif name.startswith("minecraft:campfire"):
            props["lit"] = "false"
        elif y > 1 and (x in (0, sx - 1) or z in (1, sz - 1) or y == sy - 1) and rng.random() < holes:
            t.set(x, y, z, "air")
        elif name in ("minecraft:mud_bricks", "minecraft:spruce_planks", "minecraft:packed_mud") and rng.random() < 0.2:
            t.set(x, y, z, rng.choice(["moss_block", "mossy_cobblestone"]))
    free = [(x, 1, z) for x in range(1, sx - 1) for z in range(2, sz - 1) if t.blocks[(x, 1, z)][0] == "minecraft:air"]
    for c in rng.sample(free, min(clutter, len(free))):
        t.set(*c, rng.choice(["gravel", "cobblestone", "cobweb", "mossy_cobblestone_slab[type=bottom]", "brown_mushroom"]))
    return t


def crypt():
    t = room(11, 6, 11, floor="deepslate_tiles", wall="deepslate_bricks")
    for x in (2, 8):
        for z in (3, 6):
            t.fill(x, 1, z, x, 1, z + 1, "mossy_stone_bricks")
            t.set(x, 2, z, "skeleton_skull[rotation=0]")
    t.fill(5, 1, 8, 5, 2, 8, "chiseled_deepslate"); t.set(5, 3, 8, "soul_lantern[hanging=false]")
    chest(t, 5, 1, 9, "north", [("bone", 9), ("emerald", 5), ("golden_apple", 1), ("name_tag", 1)])
    for x, z in [(1, 1), (9, 1), (1, 9), (9, 9), (3, 8)]:
        t.set(x, 4, z, "cobweb")
    return t


def add_to_pool(name, entries, processors="minecraft:empty"):
    path = POOLS / (name + ".json")
    pool = json.loads(path.read_text()) if path.exists() else {"fallback": "minecraft:empty", "elements": []}
    have = {(e["element"]["location"], e["element"]["processors"]) for e in pool["elements"]}
    for piece, weight in entries:
        loc = NS + "cave_village/" + piece
        if (loc, processors) not in have:
            pool["elements"].append({"weight": weight, "element": {"element_type": "minecraft:single_pool_element",
                                     "location": loc, "processors": processors, "projection": "rigid"}})
    path.write_text(json.dumps(pool, indent=2) + "\n")


def liven_grotto():
    """La gruta no tenía habitantes: se añaden vecinos, gatos, una campana y bancos (solo sobre huecos con suelo)."""
    path = CAVE / "plaza_grotto.nbt"
    root = load_file(path).v
    names = [p.v["Name"].v for p in root["palette"].v]
    at = {tuple(i.v for i in b.v["pos"].v): names[b.v["state"].v] for b in root["blocks"].v}
    if root["entities"].v:
        return
    def put(pos, block):
        assert at[pos] != "minecraft:jigsaw"
        name, props = parse(block)
        root["palette"].v.append(block_state(name, props))
        for b in root["blocks"].v:
            if tuple(i.v for i in b.v["pos"].v) == pos:
                b.v["state"] = integer(len(root["palette"].v) - 1)
        at[pos] = name
    put((9, 1, 3), "bell[attachment=floor,facing=north,powered=false]")
    for x in (7, 11):
        put((x, 1, 4), "spruce_stairs[facing=north,half=bottom,shape=straight]")
        put((x, 1, 14), "spruce_stairs[facing=south,half=bottom,shape=straight]")
    tmp = Template(19, 9, 19)
    for x, z, role in [(6, 6, 0), (12, 6, 6), (6, 12, 4), (12, 12, 1), (9, 15, 5)]:
        npc(tmp, x, 1, z, role); put((x, 1, z), "air"); put((x, 2, z), "air")
    for x, z in [(4, 9), (14, 9)]:
        animal(tmp, x, 1, z, "cat"); put((x, 1, z), "air")
    root["entities"] = tmp.to_root().v["entities"]
    save_file(path, compound(root))


def main():
    living = {"tavern": tavern, "market": market, "school": school, "baths": baths, "pasture": pasture, "weaving": weaving}
    for name, fn in living.items():
        t = fn(); fences(t); t.save(CAVE / f"{name}.nbt")
    for name, fn in {"tavern": tavern, "market": market, "school": school, "baths": baths}.items():
        t = ruin(fn()); fences(t); t.save(CAVE / f"ruin_{name}.nbt")
    ruin(crypt(), holes=0.08, clutter=6).save(CAVE / "ruin_crypt.nbt")

    P = NS + "cave_village/"
    gallery(P + "houses", P + "quarters").save(CAVE / "gallery.nbt")
    gallery(P + "ruins", P + "ruin_quarters", ruined=True).save(CAVE / "ruin_gallery.nbt")

    add_to_pool("quarters", [(n, 1) for n in living])
    add_to_pool("houses", [(n, 3) for n in living] + [("gallery", 12)])
    ruins = [("ruin_tavern", 2), ("ruin_market", 2), ("ruin_school", 2), ("ruin_baths", 2), ("ruin_crypt", 2)]
    add_to_pool("ruin_quarters", ruins)
    add_to_pool("ruins", ruins + [("ruin_gallery", 9)])
    liven_grotto()

    for s in ("cave_village", "cave_ruin"):
        path = DATA / f"worldgen/structure/{s}.json"
        cfg = json.loads(path.read_text())
        cfg["size"], cfg["max_distance_from_center"] = 6, 96
        path.write_text(json.dumps(cfg, indent=2) + "\n")


if __name__ == "__main__":
    main()
