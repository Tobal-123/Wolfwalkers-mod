#!/usr/bin/env python3
"""Aldeas subterráneas que crecen como las salvajes, con trazados propios. Ejecutar DESPUÉS de los demás generadores.
1) Plazas de adobe y de ruinas: los jigsaw estaban un bloque dentro de la pieza y ninguna recámara podía unirse.
2) Túneles (el equivalente subterráneo de los caminos): recto, codo, zigzag, bifurcación y cruce, también en ruinas."""
import json, pathlib, random
from nbtio import Template, load_file, save_file, compound, string, lst, integer, block_state, INT, COMPOUND

DATA = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/wolfwalkers"
CAVE, POOLS = DATA / "structures/cave_village", DATA / "worldgen/template_pool/cave_village"
DOOR, EXIT, NS = "wolfwalkers:house_door", "wolfwalkers:hall_exit", "wolfwalkers:cave_village/"


def area(x1, z1, x2, z2):
    return {(x, z) for x in range(x1, x2 + 1) for z in range(z1, z2 + 1)}


# nombre: (ancho, largo, suelo transitable, salidas (x, z, orientación), peso)
SHAPES = {
    "tunnel_straight": (5, 11, area(1, 0, 3, 10), [(2, 10, "south")], 5),
    "tunnel_bend_left": (9, 9, area(3, 0, 5, 5) | area(3, 3, 8, 5), [(8, 4, "east")], 3),
    "tunnel_bend_right": (9, 9, area(3, 0, 5, 5) | area(0, 3, 5, 5), [(0, 4, "west")], 3),
    "tunnel_zigzag": (11, 13, area(1, 0, 3, 7) | area(1, 5, 9, 7) | area(7, 5, 9, 12), [(8, 12, "south")], 3),
    "tunnel_fork": (15, 7, area(6, 0, 8, 4) | area(0, 2, 14, 4), [(0, 3, "west"), (14, 3, "east")], 5),
    "tunnel_cross": (11, 11, area(2, 2, 8, 8) | area(4, 0, 6, 10) | area(0, 4, 10, 6),
                     [(0, 5, "west"), (10, 5, "east"), (5, 10, "south")], 4),
}


def jig(t, x, z, orient, name, target, pool):
    t.set(x, 1, z, f"jigsaw[orientation={orient}_up]", compound({
        "id": string("minecraft:jigsaw"), "name": string(name), "target": string(target), "pool": string(pool),
        "final_state": string("minecraft:air"), "joint": string("aligned")}))


def tunnel(name, ruined):
    w, l, floor, exits, _ = SHAPES[name]
    rng = random.Random(name + str(ruined))
    t = Template(w, 5, l)
    entry = (w // 2, 0) if name != "tunnel_zigzag" else (2, 0)
    for x, z in floor:
        t.set(x, 0, z, rng.choice(["packed_mud", "coarse_dirt", "mud_bricks"] + (["mossy_cobblestone"] * 2 if ruined else [])))
        for y in (1, 2, 3):
            t.set(x, y, z, "air")
        t.set(x, 4, z, "packed_mud")
    for x in range(w):
        for z in range(l):
            if (x, z) in floor or not any((x + a, z + b) in floor for a in (-1, 0, 1) for b in (-1, 0, 1)):
                continue
            for y in range(5):
                t.set(x, y, z, rng.choice(["packed_mud", "packed_mud", "mud_bricks", "tuff"]))
    # entibado y luz: un farol cada pocos bloques, pegado a la pared (no estorba el paso)
    sides = sorted((x, z) for x, z in floor if 0 < x < w - 1 and 0 < z < l - 1
                   and any(c not in floor for c in ((x - 1, z), (x + 1, z), (x, z - 1), (x, z + 1))))
    lit = []
    for x, z in sides:
        if all(abs(x - a) + abs(z - b) >= 5 for a, b in lit):
            lit.append((x, z))
            t.set(x, 3, z, "cobweb" if ruined and rng.random() < 0.6 else "lantern[hanging=true]")
    if ruined:
        for x, z in rng.sample(sides, min(3, len(sides))):
            t.set(x, 1, z, rng.choice(["gravel", "cobweb", "cobblestone"]))
    if name == "tunnel_cross":
        for x, z in ((2, 2), (8, 2), (2, 8), (8, 8)):
            for y in (1, 2, 3):
                t.set(x, y, z, "stripped_spruce_log[axis=y]")
    jig(t, *entry, "north", DOOR, "minecraft:empty", "minecraft:empty")
    for x, z, o in exits:
        jig(t, x, z, o, EXIT, DOOR, NS + ("ruins" if ruined else "houses"))
    t.save(CAVE / f"{'ruin_' if ruined else ''}{name}.nbt")


def fix_plaza(name):
    path = CAVE / f"{name}.nbt"
    root = load_file(path)
    r = root.v
    sx, _, sz = (i.v for i in r["size"].v)
    at = {tuple(i.v for i in b.v["pos"].v): b for b in r["blocks"].v}
    pal = r["palette"].v

    def state(block, props=None):
        s = block_state("minecraft:" + block, props)
        for i, p in enumerate(pal):
            if p.v["Name"].v == s.v["Name"].v and "Properties" not in p.v and not props:
                return i
        pal.append(s)
        return len(pal) - 1

    def put(x, y, z, block):
        b = compound({"pos": lst([integer(x), integer(y), integer(z)], INT), "state": integer(state(block))})
        at[(x, y, z)] = b

    jigsaws = [(p, b) for p, b in at.items() if pal[b.v["state"].v].v["Name"].v == "minecraft:jigsaw"]
    for (x, y, z), b in jigsaws:
        dx, dz = (-1 if x == 1 else 1 if x == sx - 2 else 0), (-1 if z == 1 else 1 if z == sz - 2 else 0)
        if not (dx or dz):
            continue                                   # ya está en el borde
        ex, ez, ax, az = x + dx, z + dz, abs(dz), abs(dx)
        for k in (-1, 0, 1):                            # zaguán de un bloque hasta el borde
            put(ex + k * ax, 0, ez + k * az, "mud_bricks")
            put(ex + k * ax, 3, ez + k * az, "mud_bricks")
            for h in (1, 2):
                put(ex + k * ax, h, ez + k * az, "air" if k == 0 else "packed_mud")
        put(x, y, z, "air")
        b.v["pos"] = lst([integer(ex), integer(y), integer(ez)], INT)
        at[(ex, y, ez)] = b
    r["blocks"] = lst(list(at.values()), COMPOUND)
    save_file(path, root)


def pools():
    for pool, ruined in (("houses", False), ("ruins", True)):
        path = POOLS / f"{pool}.json"
        data = json.loads(path.read_text())
        data["elements"] = [e for e in data["elements"] if "tunnel_" not in e["element"]["location"]]
        for name, shape in SHAPES.items():
            data["elements"].append({"weight": shape[4], "element": {
                "element_type": "minecraft:single_pool_element",
                "location": NS + ("ruin_" if ruined else "") + name,
                "processors": "wolfwalkers:ruin_light" if ruined else "minecraft:empty", "projection": "rigid"}})
        path.write_text(json.dumps(data, indent=2) + "\n")
    for name in ("cave_village", "cave_ruin"):
        path = DATA / f"worldgen/structure/{name}.json"
        data = json.loads(path.read_text())
        data["size"] = 7                                # los túneles gastan un nivel de profundidad
        path.write_text(json.dumps(data, indent=2) + "\n")


if __name__ == "__main__":
    for n in SHAPES:
        tunnel(n, False); tunnel(n, True)
    fix_plaza("plaza"); fix_plaza("plaza_ruin")
    pools()
