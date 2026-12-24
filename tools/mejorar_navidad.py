#!/usr/bin/env python3
"""Mejora la Navidad de la plaza (wild_village/plaza.nbt): árbol grande, regalos que se abren,
nieve al pie, campana y Pan de Pascua en el puesto. Se puede ejecutar más de una vez."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nbtio import *

PATH = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/data/wolfwalkers/structures/wild_village/plaza.nbt")
CX, CZ, HEIGHT = 12, 19, 12
LEAVES = "minecraft:spruce_leaves[distance=1,persistent=true,waterlogged=false]"
ORNAMENTS = ["minecraft:ochre_froglight[axis=y]", "minecraft:red_nether_wart_block",
             "minecraft:pearlescent_froglight[axis=y]", "minecraft:gold_block", "minecraft:verdant_froglight[axis=y]"]

root = load_file(PATH).v
palette = root["palette"].v
blocks = {tuple(i.v for i in b.v["pos"].v): b for b in root["blocks"].v}

def key(state):
    name, _, rest = state.partition("[")
    return name, dict(kv.split("=") for kv in rest.rstrip("]").split(",") if kv)

def state_id(state):
    name, props = key(state)
    for i, p in enumerate(palette):
        old = p.v.get("Properties")
        if p.v["Name"].v == name and {k: v.v for k, v in (old.v if old else {}).items()} == props:
            return i
    palette.append(block_state(name, props))
    return len(palette) - 1

def name_at(pos):
    return palette[blocks[pos].v["state"].v].v["Name"].v if pos in blocks else None

def put(pos, state, nbt=None):
    d = {"pos": lst([integer(c) for c in pos], INT), "state": integer(state_id(state))}
    if nbt:
        d["nbt"] = nbt
    blocks[pos] = compound(d)

def chest(pos, facing, items):
    slots = [compound({"Slot": byte(s), "id": string(i), "Count": byte(n)}) for s, i, n in items]
    put(pos, f"minecraft:chest[facing={facing},type=single,waterlogged=false]",
        compound({"id": string("minecraft:chest"), "Items": lst(slots, COMPOUND)}))

# 1. quitar el árbol y los regalos antiguos
for x in range(CX - 3, CX + 4):
    for z in range(CZ - 3, CZ + 4):
        for y in range(1, HEIGHT):
            if name_at((x, y, z)) and (y >= 3 or name_at((x, y, z)) in ("minecraft:red_wool", "minecraft:green_wool")):
                put((x, y, z), "minecraft:air")

# 2. árbol en pisos (radio máximo |dx|/|dz| y recorte de esquinas)
layers = {3: (3, 4), 4: (2, 3), 5: (2, 4), 6: (2, 2), 7: (1, 2), 8: (1, 1), 9: (0, 0)}
for y, (r, cut) in layers.items():
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            if abs(dx) + abs(dz) > cut:
                continue
            edge = abs(dx) == r or abs(dz) == r or abs(dx) + abs(dz) == cut
            pick = (dx * 3 + dz * 5 + y * 2) % 4
            state = ORNAMENTS[(dx + 2 * dz + y) % 5] if edge and pick == 0 and r else LEAVES
            put((CX + dx, y, CZ + dz), state)
for y in range(1, 9):
    put((CX, y, CZ), "minecraft:spruce_log[axis=y]")

# 3. estrella
put((CX, 10, CZ), "minecraft:glowstone")
for pos, face in (((CX, 11, CZ), "up"), ((CX - 1, 10, CZ), "west"), ((CX + 1, 10, CZ), "east")):
    put(pos, f"minecraft:end_rod[facing={face}]")

# 4. regalos con premio (en la semana de Navidad el juego dibuja los cofres como regalos)
def free(x, z):
    return name_at((x, 1, z)) in (None, "minecraft:air", "minecraft:chest", "minecraft:bell") or (name_at((x, 1, z)) or "").endswith("_carpet")

gifts = [
    ((-1, -1), "north", [(11, "wolfwalkers:pan_de_pascua", 1), (15, "wolfwalkers:gingerbread_cookie", 8)]),
    ((1, 1), "south", [(13, "wolfwalkers:healing_salve", 3), (22, "minecraft:emerald", 4)]),
    ((-2, 1), "west", [(13, "wolfwalkers:music_disc_tales_by_the_hearth", 1)]),
    ((2, -1), "east", [(12, "minecraft:sweet_berries", 12), (14, "minecraft:cookie", 6)]),
]
for (dx, dz), facing, items in gifts:
    if not free(CX + dx, CZ + dz):
        print("AVISO: sitio ocupado para un regalo", (CX + dx, CZ + dz), name_at((CX + dx, 1, CZ + dz)))
        continue
    chest((CX + dx, 1, CZ + dz), facing, items)

# 5. nieve (alfombra blanca) al pie del árbol
for dx in range(-2, 3):
    for dz in range(-2, 3):
        x, z = CX + dx, CZ + dz
        if abs(dx) + abs(dz) <= 3 and (x, 0, z) in blocks and free(x, z) and name_at((x, 1, z)) != "minecraft:chest":
            put((x, 1, z), "minecraft:white_carpet")

# 6. campana y Pan de Pascua en el puesto
if free(CX - 4, CZ) and (CX - 4, 0, CZ) in blocks:
    put((CX - 4, 1, CZ), "minecraft:bell[attachment=floor,facing=east,powered=false]", compound({"id": string("minecraft:bell")}))
else:
    print("AVISO: sin sitio para la campana")
for pos in list(blocks):
    if name_at(pos) == "minecraft:cake":
        put(pos, "wolfwalkers:pan_de_pascua[bites=0]")

root["size"] = lst([integer(25), integer(HEIGHT), integer(25)], INT)
root["blocks"] = lst([blocks[p] for p in sorted(blocks, key=lambda p: (p[1], p[2], p[0]))], COMPOUND)
save_file(PATH, compound(root))
print("plaza.nbt actualizada:", len(blocks), "bloques")
