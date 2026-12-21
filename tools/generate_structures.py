#!/usr/bin/env python3
"""Genera las piezas NUEVAS de estructuras de 1.11.0 (aldeas salvajes, subterráneas y ruinas) y escribe los .nbt.
Uso (desde la raíz del repo):  python tools/generate_structures.py
Requiere: pip install nbtlib. Es determinista (semilla fija): volver a ejecutarlo regenera los mismos archivos.
Las piezas antiguas NO se tocan. Roles de residente (WolfwalkerRole): 0 forager 1 shaman 2 hunter 3 woodsman 4 shepherd 5 hermit 6 baker 7 guard."""
import random
import pathlib
from structlib import Piece, item, diary

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/wolfwalkers/structures"
WILD, CAVE = ROOT / "wild_village", ROOT / "cave_village"
rng = random.Random(1110)
HOUSE, PLAZA, HALL = "wolfwalkers:house_door", "wolfwalkers:plaza_slot", "wolfwalkers:hall_exit"
POOL_W = "wolfwalkers:wild_village/houses"
POOL_C = "wolfwalkers:cave_village/houses"
POOL_R = "wolfwalkers:cave_village/ruins"
written = {}


def out(piece, path):
    n = piece.save(path)
    written[path.relative_to(ROOT).as_posix()] = n


# ============================================================ WILD VILLAGE (surface, floor at y=0, door at y=0)
def wild_path():
    p = Piece(5, 1, 9)
    for z in range(9):
        for x in range(5):
            edge = x in (0, 4)
            p.set(x, 0, z, rng.choice(["coarse_dirt", "podzol", "grass_block"]) if edge else "dirt_path")
    p.jigsaw(2, 0, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty", "minecraft:dirt_path")
    p.jigsaw(2, 0, 8, "south_up", "wolfwalkers:path_end", HOUSE, POOL_W, "minecraft:dirt_path")
    return p


def wild_garden():
    p = Piece(9, 3, 9)
    p.fill(0, 0, 0, 8, 0, 8, "podzol")
    p.fill(1, 0, 2, 7, 0, 7, "farmland[moisture=7]")
    p.fill(4, 0, 2, 4, 0, 7, "water")
    for x in (1, 2, 3, 5, 6, 7):
        for z in range(2, 8):
            crop = rng.choice(["carrots[age=7]", "potatoes[age=7]", "wheat[age=7]", "beetroots[age=3]"])
            p.set(x, 1, z, crop)
    for x in range(0, 9):                 # low fence with a gap at the entrance
        if x != 4:
            p.set(x, 1, 1, "spruce_fence")
    for z in range(1, 9):
        p.set(0, 1, z, "spruce_fence")
        p.set(8, 1, z, "spruce_fence")
    p.fill(1, 1, 8, 7, 1, 8, "spruce_fence")
    p.set(4, 1, 8, "spruce_fence_gate[facing=north]")
    p.set(1, 1, 1, "lantern[hanging=false]")
    for c in [(2, 1, 0), (6, 1, 0), (0, 1, 0), (8, 1, 0)]:
        p.set(*c, rng.choice(["sweet_berry_bush[age=3]", "fern", "azure_bluet", "poppy", "cornflower"]))
    p.set(4, 0, 0, "dirt_path"); p.set(4, 0, 1, "dirt_path")
    p.jigsaw(4, 0, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty", "minecraft:dirt_path")
    p.resident(3, 1, 0, 0)
    return p


def wild_yard():
    """Patio compartido entre lobos y personas: camas de paja, abrevadero, huesos y un banco junto a la hoguera."""
    p = Piece(11, 4, 11)
    p.fill(0, 0, 0, 10, 0, 10, "podzol")
    for z in range(11):
        p.set(5, 0, z, "dirt_path")
    p.fill(2, 0, 2, 8, 0, 8, "coarse_dirt")
    p.ring(1, 1, 1, 9, 9, "spruce_fence")
    p.fill(4, 1, 1, 6, 1, 1, "air"); p.fill(4, 1, 9, 6, 1, 9, "air")
    for (x, z, color) in [(2, 3, "white"), (2, 6, "brown"), (8, 3, "gray"), (8, 6, "white")]:
        p.set(x, 1, z, "hay_block"); p.set(x + (1 if x < 5 else -1), 1, z, "hay_block")
        p.set(x, 2, z, f"{color}_carpet"); p.set(x + (1 if x < 5 else -1), 2, z, f"{color}_carpet")
    p.set(5, 1, 5, "campfire[lit=true,facing=north,signal_fire=false,waterlogged=false]")
    for (x, z, f) in [(4, 4, "south"), (6, 4, "south"), (4, 6, "north"), (6, 6, "north")]:
        p.set(x, 1, z, f"spruce_stairs[facing={f},half=bottom,shape=straight]")
    p.set(3, 1, 8, "water_cauldron[level=3]"); p.set(4, 1, 8, "water_cauldron[level=3]")
    p.chest_with(7, 1, 8, "north", [item(0, "minecraft:bone", 12), item(1, "minecraft:cooked_mutton", 6), item(2, "minecraft:cooked_beef", 6)])
    p.set(1, 2, 1, "lantern[hanging=false]"); p.set(9, 2, 9, "lantern[hanging=false]")
    for c in [(0, 1, 0), (10, 1, 0), (0, 1, 10), (10, 1, 10), (0, 1, 5), (10, 1, 5)]:
        p.set(*c, rng.choice(["fern", "large_fern[half=lower]", "azure_bluet", "dandelion"]))
    p.jigsaw(5, 0, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty", "minecraft:dirt_path")
    p.resident(5, 1, 4, 4)
    return p


def wild_well():
    p = Piece(7, 6, 7)
    p.fill(0, 0, 0, 6, 0, 6, "podzol")
    for x in range(1, 6):
        p.set(x, 0, 3, "dirt_path")
    p.set(3, 0, 0, "dirt_path"); p.set(3, 0, 1, "dirt_path"); p.set(3, 0, 2, "dirt_path")
    p.fill(2, 1, 2, 4, 1, 4, "cobblestone"); p.set(3, 1, 3, "water"); p.set(3, 0, 3, "water")
    for (x, z) in [(2, 2), (4, 2), (2, 4), (4, 4)]:
        p.fill(x, 2, z, x, 4, z, "spruce_log[axis=y]")
    p.fill(1, 5, 1, 5, 5, 5, "spruce_slab[type=bottom]")
    p.fill(2, 5, 2, 4, 5, 4, "spruce_planks"); p.fill(3, 4, 3, 3, 4, 3, "air")
    p.set(1, 0, 1, "moss_block"); p.set(5, 0, 5, "moss_block"); p.set(1, 1, 5, "fern"); p.set(5, 1, 1, "azure_bluet")
    p.jigsaw(3, 0, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty", "minecraft:dirt_path")
    return p


def wild_watchtower():
    p = Piece(7, 12, 7)
    p.fill(0, 0, 0, 6, 0, 6, "coarse_dirt")
    for z in range(0, 3):
        p.set(3, 0, z, "dirt_path")
    for (x, z) in [(1, 2), (5, 2), (1, 6), (5, 6)]:
        p.fill(x, 1, z, x, 8, z, "spruce_log[axis=y]")
    p.fill(2, 3, 3, 4, 3, 5, "spruce_planks")            # cross braces
    for y in range(1, 8):                                 # ladder up the back: a plank column behind it holds it (it used to hang on thin air)
        p.set(3, y, 6, "spruce_planks")
        p.set(3, y, 5, "ladder[facing=north]")
    p.fill(1, 8, 2, 5, 8, 6, "spruce_planks"); p.set(3, 8, 5, "air")
    p.ring(1, 9, 2, 5, 6, "spruce_fence")
    p.fill(1, 10, 2, 5, 10, 6, "air")
    for (x, z) in [(1, 2), (5, 2), (1, 6), (5, 6)]:
        p.set(x, 10, z, "spruce_log[axis=y]")
    p.fill(0, 11, 0, 6, 11, 6, "spruce_slab[type=bottom]")
    p.set(4, 9, 5, "lantern[hanging=false]"); p.set(2, 9, 3, "barrel[facing=up,open=false]")
    p.set(1, 1, 3, "fern"); p.set(5, 1, 3, "large_fern[half=lower]")
    p.jigsaw(3, 0, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty", "minecraft:dirt_path")
    p.resident(3, 9, 4, 2)
    return p


def wild_woodshed():
    p = Piece(7, 5, 6)
    p.fill(0, 0, 0, 6, 0, 5, "podzol")
    p.set(3, 0, 0, "dirt_path"); p.set(3, 0, 1, "dirt_path")
    for (x, z) in [(0, 2), (6, 2), (0, 5), (6, 5)]:
        p.fill(x, 1, z, x, 3, z, "spruce_log[axis=y]")
    p.fill(0, 4, 2, 6, 4, 5, "spruce_slab[type=bottom]")
    p.fill(1, 1, 5, 5, 3, 5, "stripped_spruce_log[axis=x]")            # the stacked wood
    p.fill(1, 1, 4, 2, 2, 4, "stripped_spruce_log[axis=x]")
    p.set(5, 1, 3, "stonecutter[facing=west]"); p.set(4, 1, 3, "chest[facing=west]", nbt={"Items": [item(0, "minecraft:iron_axe", 1), item(1, "minecraft:stick", 16)]})
    p.set(3, 3, 3, "lantern[hanging=true]")
    p.jigsaw(3, 0, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty", "minecraft:dirt_path")
    p.resident(3, 1, 2, 3)
    return p


def wild_longhouse():
    """Casa larga de dos habitaciones, con tejado de abeto y un porche; vive una familia."""
    p = Piece(13, 8, 9)
    p.fill(0, 0, 0, 12, 0, 8, "spruce_planks")
    p.fill(0, 0, 0, 12, 0, 1, "podzol")
    p.shell(1, 0, 2, 11, 5, 8, "spruce_planks")
    p.fill(2, 1, 3, 10, 4, 7, "air")
    for x in (1, 11):
        for z in (2, 8):
            p.fill(x, 1, z, x, 4, z, "stripped_spruce_log[axis=y]")
    p.fill(6, 1, 3, 6, 4, 7, "spruce_planks"); p.set(6, 1, 5, "air"); p.set(6, 2, 5, "air")     # the dividing wall, with a doorway
    for z in (4, 6):
        p.set(1, 2, z, "glass_pane"); p.set(11, 2, z, "glass_pane")
    p.set(3, 2, 8, "glass_pane"); p.set(9, 2, 8, "glass_pane")
    p.fill(5, 1, 2, 7, 3, 2, "air")                       # front doorway at the middle
    # gable roof along x: stairs rising to a ridge
    for y in range(5, 8):
        i = y - 5
        for x in range(0, 13):
            p.set(x, y, 1 + i, "spruce_stairs[facing=south,half=bottom,shape=straight]")
            p.set(x, y, 9 - 1 - i, "spruce_stairs[facing=north,half=bottom,shape=straight]")
    p.fill(0, 7, 4, 12, 7, 4, "spruce_planks")
    p.set(3, 1, 4, "red_bed[facing=west,part=foot]"); p.set(2, 1, 4, "red_bed[facing=west,part=head]")
    p.set(3, 1, 6, "brown_bed[facing=west,part=foot]"); p.set(2, 1, 6, "brown_bed[facing=west,part=head]")
    p.set(9, 1, 3, "furnace[facing=south,lit=false]"); p.set(10, 1, 3, "smoker[facing=south,lit=false]")
    p.set(9, 1, 7, "crafting_table"); p.set(10, 1, 7, "barrel[facing=up,open=false]")
    p.set(8, 3, 5, "lantern[hanging=true]"); p.set(4, 3, 5, "lantern[hanging=true]")
    p.set(5, 1, 1, "spruce_fence"); p.set(7, 1, 1, "spruce_fence")      # porch posts
    p.set(6, 0, 0, "dirt_path"); p.set(6, 0, 1, "dirt_path")
    p.jigsaw(6, 0, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty", "minecraft:dirt_path")
    p.resident(4, 1, 5, 0); p.resident(9, 1, 5, 6)
    return p


def wild_clearing():
    """Segunda plaza: un claro con hoguera central, piedras en círculo y un tótem pequeño. Seis salidas."""
    n = 19
    p = Piece(n, 6, n)
    c = 9
    for x in range(n):
        for z in range(n):
            d = ((x - c) ** 2 + (z - c) ** 2) ** 0.5
            if d <= 9.2:
                p.set(x, 0, z, "podzol" if d > 5 else ("coarse_dirt" if d > 2.5 else "dirt_path"))
    for k in range(n):                                    # paths towards the six exits
        for (x, z) in [(k, c), (c, k)]:
            p.set(x, 0, z, "dirt_path")
    p.set(c, 1, c, "campfire[lit=true,facing=north,signal_fire=true,waterlogged=false]")
    for a in range(16):
        import math
        x = c + round(math.cos(a * math.pi / 8) * 3); z = c + round(math.sin(a * math.pi / 8) * 3)
        p.set(x, 1, z, rng.choice(["mossy_cobblestone", "cobblestone", "mossy_cobblestone_slab[type=bottom]"]))
    for (x, z) in [(c - 5, c - 5), (c + 5, c - 5), (c - 5, c + 5), (c + 5, c + 5)]:
        p.fill(x, 1, z, x, 3, z, "spruce_fence"); p.set(x, 4, z, "lantern[hanging=false]")
    p.fill(c - 1, 1, c - 7, c + 1, 1, c - 7, "stone_brick_slab[type=bottom]")
    p.fill(c, 2, c - 7, c, 4, c - 7, "polished_andesite"); p.set(c, 5, c - 7, "white_wool")
    for i in range(30):
        x, z = rng.randrange(1, n - 1), rng.randrange(1, n - 1)
        if (p.blocks.get((x, 0, z)) or ("",))[0] == "minecraft:podzol" and (x, 1, z) not in p.blocks:
            p.set(x, 1, z, rng.choice(["fern", "azure_bluet", "oxeye_daisy", "sweet_berry_bush[age=2]"]))
    slots = [(0, 4, "west_up"), (0, 14, "west_up"), (n - 1, 4, "east_up"), (n - 1, 14, "east_up"), (4, 0, "north_up"), (14, n - 1, "south_up")]
    for (x, z, o) in slots:
        p.jigsaw(x, 0, z, o, PLAZA, HOUSE, POOL_W, "minecraft:dirt_path")
    p.resident(c + 2, 1, c + 2, 1); p.resident(c - 2, 1, c + 2, 4)
    return p


# ============================================================ CAVE VILLAGE (carved rooms, floor y=0, door at y=1)
def cave_room(sx, sy, sz, floor="mud_bricks", wall="packed_mud", ceiling="packed_mud"):
    p = Piece(sx, sy, sz)
    p.fill(0, 0, 0, sx - 1, sy - 1, sz - 1, "air")
    p.shell(0, 0, 0, sx - 1, sy - 1, sz - 1, wall)
    p.fill(0, 0, 0, sx - 1, 0, sz - 1, floor)
    p.fill(0, sy - 1, 0, sx - 1, sy - 1, sz - 1, ceiling)
    p.set(sx // 2, 1, 0, "air"); p.set(sx // 2, 2, 0, "air")
    p.jigsaw(sx // 2, 1, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty")
    return p


def cave_forge():
    p = cave_room(9, 6, 9, floor="deepslate_tiles", wall="tuff")
    p.set(1, 1, 7, "blast_furnace[facing=east,lit=false]"); p.set(1, 1, 5, "smithing_table"); p.set(1, 1, 3, "grindstone[face=floor,facing=east]")
    p.set(3, 1, 7, "anvil[facing=east]"); p.set(7, 1, 7, "cauldron"); p.set(7, 1, 6, "barrel[facing=up,open=false]")
    p.fill(5, 1, 3, 7, 1, 3, "stone_bricks"); p.set(6, 2, 3, "lava_cauldron" )
    p.fill(3, 4, 7, 3, 4, 7, "iron_bars"); p.set(4, 4, 4, "lantern[hanging=true]"); p.set(2, 3, 2, "lantern[hanging=false]")
    p.chest_with(7, 1, 1, "west", [item(0, "minecraft:iron_ingot", 8), item(1, "minecraft:coal", 12), item(2, "minecraft:iron_pickaxe", 1)])
    p.resident(4, 1, 4, 0)
    return p


def cave_storehouse():
    p = cave_room(11, 6, 9, floor="packed_mud")
    for z in range(2, 8):
        p.set(1, 1, z, "barrel[facing=east,open=false]"); p.set(1, 2, z, "barrel[facing=east,open=false]")
    for z in (2, 4, 6):
        p.chest_with(9, 1, z, "west", [item(0, "minecraft:bread", 10), item(1, "minecraft:cooked_porkchop", 8), item(2, "minecraft:sweet_berries", 16), item(3, "minecraft:bone", 8)])
    p.fill(4, 1, 3, 6, 1, 5, "hay_block"); p.fill(4, 2, 4, 6, 2, 4, "hay_block")
    p.fill(3, 4, 1, 7, 4, 1, "spruce_planks"); p.set(5, 3, 4, "lantern[hanging=true]")
    p.set(10, 1, 7, "composter[level=3]")
    p.resident(5, 1, 7, 0)
    return p


def cave_shrine():
    """Santuario del espíritu lobo: tallado en la roca, agua quieta y luz azul."""
    p = cave_room(9, 9, 9, floor="smooth_stone", wall="deepslate_bricks", ceiling="deepslate_bricks")
    p.fill(2, 1, 2, 6, 1, 6, "water")                                # still water around the dais
    p.fill(3, 1, 3, 5, 1, 5, "stone_bricks"); p.fill(4, 2, 4, 4, 3, 4, "quartz_pillar[axis=y]"); p.set(4, 4, 4, "soul_lantern[hanging=false]")
    for (x, z) in [(3, 3), (5, 3), (3, 5), (5, 5)]:
        p.set(x, 2, z, "blue_candle[candles=3,lit=true,waterlogged=false]")
    for y in range(1, 6):
        p.set(1, y, 4, "bone_block[axis=y]"); p.set(7, y, 4, "bone_block[axis=y]")
    p.set(4, 7, 4, "chain[axis=y]"); p.set(4, 6, 4, "soul_lantern[hanging=true]")
    p.chest_with(4, 1, 7, "north", [item(0, "minecraft:glow_berries", 8), item(1, "minecraft:bone", 16), item(2, "minecraft:golden_apple", 1)])
    p.resident(2, 1, 7, 1)
    return p


def cave_mushroom_farm():
    p = cave_room(11, 6, 9, floor="mud", wall="packed_mud")
    p.fill(2, 0, 2, 8, 0, 7, "mycelium"); p.fill(5, 0, 2, 5, 0, 7, "water")
    for x in (2, 3, 4, 6, 7, 8):
        for z in range(2, 8):
            p.set(x, 1, z, rng.choice(["brown_mushroom", "red_mushroom", "air", "brown_mushroom"]))
    p.set(1, 1, 4, "composter[level=4]"); p.set(9, 1, 4, "composter[level=2]")
    p.set(5, 4, 4, "lantern[hanging=true]"); p.set(2, 4, 2, "lantern[hanging=true]"); p.set(8, 4, 7, "lantern[hanging=true]")
    for c in [(1, 4, 6), (9, 4, 2), (3, 4, 7)]:
        p.set(*c, "hanging_roots")
    p.resident(5, 1, 1, 0)
    return p


def cave_shaft():
    """Pozo vertical: se entra por abajo y una escalera de caracol sube a un segundo nivel de habitaciones."""
    p = Piece(9, 16, 9)
    p.fill(0, 0, 0, 8, 15, 8, "air")
    p.shell(0, 0, 0, 8, 15, 8, "packed_mud")
    p.fill(0, 0, 0, 8, 0, 8, "mud_bricks")
    p.fill(0, 7, 0, 8, 7, 8, "mud_bricks")                        # the upper floor
    p.fill(2, 7, 2, 6, 7, 6, "air")                                # the opening in it
    p.fill(0, 0, 0, 0, 15, 8, "mud_bricks"); p.fill(8, 0, 0, 8, 15, 8, "mud_bricks")
    ring = [(2, 2), (3, 2), (4, 2), (5, 2), (6, 2), (6, 3), (6, 4), (6, 5), (6, 6), (5, 6), (4, 6), (3, 6), (2, 6), (2, 5), (2, 4), (2, 3)]
    for i, (x, z) in enumerate(ring[:14]):                         # a ring staircase around the middle, rising one block every step
        p.set(x, 1 + i // 2, z, "mud_brick_slab[type=bottom]" if i % 2 == 0 else "mud_bricks")
    p.set(4, 12, 4, "lantern[hanging=true]"); p.set(4, 5, 4, "lantern[hanging=true]")
    p.set(4, 1, 4, "water"); p.set(4, 0, 4, "water")
    p.fill(3, 1, 8, 5, 3, 8, "air")                                # a second, higher exit to the south
    p.set(4, 8, 0, "air"); p.set(4, 9, 0, "air")
    p.jigsaw(4, 1, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty")
    p.jigsaw(4, 8, 8, "south_up", HALL, HOUSE, POOL_C)
    p.fill(4, 8, 8, 4, 9, 8, "air"); p.jigsaw(4, 8, 8, "south_up", HALL, HOUSE, POOL_C)
    return p


def cave_plaza_grotto():
    """Segunda plaza subterránea: una gruta con estanque central, musgo y luz cálida."""
    n = 19
    p = Piece(n, 9, n)
    c = 9
    p.fill(0, 0, 0, n - 1, 8, n - 1, "air")
    p.shell(0, 0, 0, n - 1, 8, n - 1, "packed_mud")
    for x in range(1, n - 1):
        for z in range(1, n - 1):
            d = ((x - c) ** 2 + (z - c) ** 2) ** 0.5
            p.set(x, 0, z, "water" if d < 3 else ("moss_block" if d > 7 else "mud_bricks"))
    for i, (dx, dz) in enumerate([(5, 0), (-5, 0), (0, 5), (0, -5)]):
        p.fill(c + dx, 1, c + dz, c + dx, 3, c + dz, "stripped_spruce_log[axis=y]"); p.set(c + dx, 4, c + dz, "lantern[hanging=false]")
    for i in range(40):
        x, z = rng.randrange(1, n - 1), rng.randrange(1, n - 1)
        if (x, 1, z) not in p.blocks and p.blocks[(x, 0, z)][0] in ("minecraft:moss_block",):
            p.set(x, 1, z, rng.choice(["moss_carpet", "azalea", "flowering_azalea", "fern"]))
    for i in range(18):
        x, z = rng.randrange(2, n - 2), rng.randrange(2, n - 2)
        p.set(x, 7, z, rng.choice(["hanging_roots", "cave_vines[age=10,berries=true]"]))
    for (x, z, o) in [(0, 9, "west_up"), (18, 5, "east_up"), (18, 13, "east_up"), (5, 18, "south_up"), (13, 18, "south_up"), (9, 0, "north_up")]:
        for dy in (1, 2):
            p.set(x, dy, z, "air")
        pool = {"west_up": "wolfwalkers:cave_village/chapel", "north_up": "wolfwalkers:cave_village/halls"}.get(o, POOL_C)
        p.jigsaw(x, 1, z, o, PLAZA, HOUSE, pool)
    return p


# ============================================================ RUINS (the abandoned village)
LORE = {1: "book.wolfwalkers.diary.1", 2: "book.wolfwalkers.diary.2", 3: "book.wolfwalkers.diary.3"}


def ruin_room(sx, sy, sz, integrity, wall="packed_mud", floor="mud_bricks"):
    """Una habitación a medio derrumbar: faltan trozos de muro y de techo, y queda escombro en el suelo."""
    p = Piece(sx, sy, sz)
    for x in range(sx):
        for y in range(sy):
            for z in range(sz):
                edge = x in (0, sx - 1) or z in (0, sz - 1) or y == sy - 1
                if y == 0:
                    p.set(x, y, z, floor if rng.random() < 0.85 else "mossy_cobblestone")
                elif edge:
                    if rng.random() < integrity - 0.04 * y:
                        p.set(x, y, z, rng.choice([wall, wall, wall, "mud_bricks", "moss_block"]))
                    else:
                        p.set(x, y, z, "air")
                else:
                    p.set(x, y, z, "air")
    p.set(sx // 2, 1, 0, "air"); p.set(sx // 2, 2, 0, "air")
    p.jigsaw(sx // 2, 1, 0, "north_up", HOUSE, "minecraft:empty", "minecraft:empty")
    for i in range(sx * sz // 6):                       # rubble that fell from the ceiling
        p.set(rng.randrange(1, sx - 1), 1, rng.randrange(1, sz - 1), rng.choice(["gravel", "cobblestone", "mud_brick_stairs[facing=north,half=bottom,shape=straight]", "cobweb", "mud_brick_slab[type=bottom]"]))
    return p


def ruin_collapsed():
    p = ruin_room(11, 7, 9, 0.55)
    p.fill(3, 1, 3, 7, 1, 6, "air")
    for c in [(2, 1, 2), (8, 1, 6), (4, 2, 4), (6, 1, 5)]:
        p.set(*c, rng.choice(["gravel", "mud_bricks", "cobweb"]))
    p.set(9, 1, 2, "bookshelf"); p.set(9, 2, 2, "air")
    p.set(5, 1, 1, "skeleton_skull[rotation=4]")           # someone who never left
    return p


def ruin_overgrown():
    p = ruin_room(9, 7, 9, 0.7, wall="moss_block", floor="moss_block")
    for i in range(30):
        x, z = rng.randrange(1, 8), rng.randrange(1, 8)
        p.set(x, 1, z, rng.choice(["moss_carpet", "azalea", "flowering_azalea", "fern", "brown_mushroom"]))
    for i in range(14):
        p.set(rng.randrange(1, 8), 5, rng.randrange(1, 8), rng.choice(["hanging_roots", "cave_vines[age=12,berries=true]", "spore_blossom"]))
    p.set(4, 1, 4, "red_bed[facing=east,part=foot]"); p.set(5, 1, 4, "red_bed[facing=east,part=head]")   # the bed, rotted over
    p.set(7, 1, 7, "crafting_table"); p.set(1, 1, 7, "composter[level=1]")
    return p


def ruin_hunter_camp():
    """Un campamento de cazadores junto a las ruinas: lo que probablemente acabó con el asentamiento."""
    p = ruin_room(11, 6, 11, 0.4)
    p.fill(1, 1, 1, 9, 4, 9, "air")
    p.set(5, 1, 5, "campfire[lit=false,facing=north,signal_fire=false,waterlogged=false]")
    for (x, z, f) in [(4, 4, "south"), (6, 4, "south"), (4, 6, "north"), (6, 6, "north")]:
        p.set(x, 1, z, f"spruce_stairs[facing={f},half=bottom,shape=straight]")
    for i in range(8):                                           # broken fence, cobwebs, old bones
        p.set(rng.randrange(1, 10), 1, rng.randrange(1, 10), rng.choice(["spruce_fence", "cobweb", "bone_block[axis=y]"]))
    p.chest_with(9, 1, 2, "west", [diary(0, "Camp log", LORE[2]), item(1, "minecraft:arrow", 14), item(2, "minecraft:leather", 6)])
    p.set(1, 1, 9, "white_wool"); p.set(2, 1, 9, "white_wool")      # a wolf pelt, left drying
    return p


def ruin_cellar():
    p = ruin_room(9, 6, 9, 0.8, wall="mud_bricks")
    p.fill(1, 1, 1, 7, 4, 7, "air")
    for z in range(1, 8, 2):
        p.set(1, 1, z, "barrel[facing=east,open=false]"); p.set(1, 2, z, "barrel[facing=east,open=false]")
    p.set(7, 1, 1, "lectern[facing=west,has_book=false]")
    p.chest_with(7, 1, 7, "west", [diary(0, "Last page", LORE[1]), diary(1, "The warning", LORE[3]), item(2, "minecraft:emerald", 4), item(3, "minecraft:bread", 3)])
    p.set(4, 1, 4, "cobweb"); p.set(3, 3, 5, "cobweb"); p.set(6, 3, 3, "cobweb")
    return p


def main():
    out(wild_path(), WILD / "path_short.nbt")
    out(wild_garden(), WILD / "garden.nbt")
    out(wild_yard(), WILD / "wolf_yard.nbt")
    out(wild_well(), WILD / "well.nbt")
    out(wild_watchtower(), WILD / "watchtower.nbt")
    out(wild_woodshed(), WILD / "woodshed.nbt")
    out(wild_longhouse(), WILD / "longhouse.nbt")
    out(wild_clearing(), WILD / "clearing.nbt")
    out(cave_forge(), CAVE / "forge.nbt")
    out(cave_storehouse(), CAVE / "storehouse.nbt")
    out(cave_shrine(), CAVE / "shrine.nbt")
    out(cave_mushroom_farm(), CAVE / "mushroom_farm.nbt")
    out(cave_shaft(), CAVE / "shaft.nbt")
    out(cave_plaza_grotto(), CAVE / "plaza_grotto.nbt")
    out(ruin_collapsed(), CAVE / "ruin_collapsed.nbt")
    out(ruin_overgrown(), CAVE / "ruin_overgrown.nbt")
    out(ruin_hunter_camp(), CAVE / "ruin_hunter_camp.nbt")
    out(ruin_cellar(), CAVE / "ruin_cellar.nbt")
    for k, v in sorted(written.items()):
        print(f"{k:34s} {v:5d} bloques")


if __name__ == "__main__":
    main()
