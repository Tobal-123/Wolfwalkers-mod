#!/usr/bin/env python3
"""Plazas subterráneas con identidad propia, pozo de escaleras rediseñado, puntos de aparición seguros y
cama de la taberna. Ejecutar DESPUÉS de todos los demás generadores de estructuras. Determinista y repetible.
  plaza        -> plaza de adobe: pórtico de madera, calzadas, puestos y jardineras
  plaza_grotto -> gruta natural: puente sobre el estanque, roquedos, dripstone y azaleas
  plaza_ruin   -> santuario caído: columnas rotas, arco hundido, estatua de lobo y escombro
"""
import pathlib, random, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from nbtio import *

ST = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/data/wolfwalkers/structures"
CAVE = ST / "cave_village"
FACINGS = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
NOT_FULL = ("air", "water", "stairs", "slab", "wall", "fence", "carpet", "lantern", "candle", "banner", "chain", "jigsaw",
            "campfire", "dripstone", "vines", "roots", "cobweb", "bell", "chest", "totem", "azalea", "fern", "pot", "skull")


class Piece:
    def __init__(self, path):
        self.path = path
        r = load_file(path).v
        self.size = tuple(i.v for i in r["size"].v)
        pal = [(s.v["Name"].v, {k: v.v for k, v in s.v["Properties"].v.items()} if "Properties" in s.v else {})
               for s in r["palette"].v]
        self.b = {}
        for e in r["blocks"].v:
            n, p = pal[e.v["state"].v]
            self.b[tuple(i.v for i in e.v["pos"].v)] = (n, dict(p), e.v.get("nbt"))
        self.entities = [e.v["nbt"] for e in r["entities"].v]
        self.spots = []
        self.clear = set()
        self.mine = set()

    def name(self, x, y, z):
        return self.b.get((x, y, z), ("minecraft:air",))[0].split(":")[1]

    def inside(self, x, y, z):
        return all(0 <= c < m for c, m in zip((x, y, z), self.size))

    def set(self, x, y, z, block, force=False):
        """Coloca el bloque; sin force solo rellena aire. Nunca toca jigsaws ni los pasillos de las puertas."""
        if not self.inside(x, y, z) or self.name(x, y, z) == "jigsaw":
            return False
        if block != "air" and (x, y, z) in self.clear:
            return False
        if not force and self.name(x, y, z) != "air":
            return False
        n, p = parse(block)
        self.b[(x, y, z)] = (n, p, None)
        self.mine.add((x, y, z))
        return True

    def door_corridors(self, depth=4):
        sx, _, sz = self.size
        for (x, y, z), (n, p, _) in self.b.items():
            if not n.endswith("jigsaw"):
                continue
            dx, dz = FACINGS[p["orientation"].split("_")[0]]
            for d in range(1, depth + 1):
                for side in (-1, 0, 1):
                    for h in (0, 1, 2):
                        self.clear.add((x - dx * d + abs(dz) * side, y + h, z - dz * d + abs(dx) * side))

    def open_corridors(self):
        for c in self.clear:
            if self.inside(*c) and self.name(*c) != "jigsaw":
                self.b[c] = ("minecraft:air", {}, None)

    def connect(self):
        for (x, y, z) in self.mine:
            n, p, nbt = self.b[(x, y, z)]
            fence, wall = n.endswith("_fence"), n.endswith("_wall")
            if not (fence or wall):
                continue
            for side, (dx, dz) in FACINGS.items():
                o = self.name(x + dx, y, z + dz)
                join = o.endswith("_fence" if fence else "_wall") or not any(k in o for k in NOT_FULL)
                p[side] = ("true" if join else "false") if fence else ("low" if join else "none")
            if wall:
                p["up"] = "true"

    def standable(self, x, y, z):
        below = self.name(x, y - 1, z)
        return (self.inside(x, y + 1, z) and self.name(x, y, z) == "air" and self.name(x, y + 1, z) == "air"
                and not any(k in below for k in NOT_FULL))

    def save(self):
        t = Template(*self.size)
        t.blocks = {k: v for k, v in self.b.items()}
        ents = self.entities
        t.entities = []
        root = t.to_root().v
        root["entities"] = lst([compound({
            "pos": lst([double(x + 0.5), double(y), double(z + 0.5)], DOUBLE),
            "blockPos": lst([integer(x), integer(y), integer(z)], INT), "nbt": nbt})
            for (x, y, z), nbt in zip(self.spots, ents)], COMPOUND)
        save_file(self.path, compound(root))


def place_entities(p, wanted):
    """Cada habitante en la casilla firme más cercana a la deseada, fuera de las cuatro esquinas donde puede
    levantarse la torre de la escalera (7x7 a un bloque del muro)."""
    n = p.size[0]
    def in_tower_corner(x, z):
        return (x <= 7 or x >= n - 8) and (z <= 7 or z >= n - 8)
    used = []
    for wx, wz in wanted:
        options = sorted(((x, z) for x in range(1, n - 1) for z in range(1, n - 1)
                          if p.standable(x, 1, z) and not in_tower_corner(x, z)
                          and all(max(abs(x - a), abs(z - b)) >= 2 for a, b in used)),
                         key=lambda c: ((c[0] - wx) ** 2 + (c[1] - wz) ** 2, c))
        used.append(options[0])
    p.spots = [(x, 1, z) for x, z in used]


def lantern(hanging):
    return f"lantern[hanging={'true' if hanging else 'false'},waterlogged=false]"


def stair(facing, wood="spruce", half="bottom"):
    return f"{wood}_stairs[facing={facing},half={half},shape=straight,waterlogged=false]"


def slab(kind, type_="bottom"):
    return f"{kind}_slab[type={type_},waterlogged=false]"


LEAVES = "azalea_leaves[distance=1,persistent=true,waterlogged=false]"
FLOWERING = "flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]"


def drip(x_dir, thickness):
    return f"pointed_dripstone[thickness={thickness},vertical_direction={x_dir},waterlogged=false]"


# ================================================================= plaza de adobe
def adobe_plaza():
    p = Piece(CAVE / "plaza.nbt")
    p.door_corridors()
    c, rng = 10, random.Random(2101)
    # suelo: calzadas en cruz, anillo de cerámica alrededor del Tótem y damero suave en el resto
    for (x, y, z), (n, _, _) in list(p.b.items()):
        if y != 0 or n.endswith("water") or n.endswith("air"):
            continue
        d = max(abs(x - c), abs(z - c))
        if d in (3, 4) and (abs(x - c) + abs(z - c)) <= 6:
            block = "orange_terracotta" if d == 3 else "brown_terracotta"
        elif abs(x - c) <= 1 or abs(z - c) <= 1:
            block = "packed_mud"
        elif abs(x - c) == 2 or abs(z - c) == 2:
            block = "stripped_spruce_wood[axis=y]"
        else:
            block = "mud_bricks" if (x // 2 + z // 2) % 2 == 0 else "packed_mud"
        p.set(x, 0, z, block, force=True)
    # las hileras de losas sueltas hacían el suelo irregular: fuera, salvo el estrado y los brocales
    for (x, y, z), (n, _, _) in list(p.b.items()):
        if y == 1 and n.endswith("mud_brick_slab") and max(abs(x - c), abs(z - c)) > 2 and 5 <= z <= 15:
            p.set(x, y, z, "air", force=True)
        elif y == 1 and n.endswith("moss_carpet"):
            p.set(x, y, z, "air", force=True)
    # pórtico: ocho pilares con basa y capitel, y vigas que los unen
    posts = [(7, 4), (13, 4), (16, 7), (16, 13), (13, 16), (7, 16), (4, 13), (4, 7)]
    for x, z in posts:
        p.set(x, 1, z, "mud_bricks", force=True)
        for y in range(2, 5):
            p.set(x, y, z, "stripped_spruce_log[axis=y]", force=True)
        p.set(x, 5, z, "spruce_log[axis=y]", force=True)
    for (ax, az), (bx, bz) in zip(posts, posts[1:] + posts[:1]):
        steps = max(abs(bx - ax), abs(bz - az))
        for i in range(steps + 1):
            x, z = round(ax + (bx - ax) * i / steps), round(az + (bz - az) * i / steps)
            p.set(x, 5, z, f"spruce_log[axis={'x' if abs(bx - ax) >= abs(bz - az) else 'z'}]")
            if i == steps // 2:
                p.set(x, 4, z, lantern(True))
    # ménsulas bajo las vigas
    for x, z in posts:
        for f, (dx, dz) in FACINGS.items():
            if p.name(x + dx, 5, z + dz).endswith("log"):
                back = {"north": "south", "south": "north", "west": "east", "east": "west"}[f]
                p.set(x + dx, 4, z + dz, stair(back, half="top"))
    # dos puestos con toldo a rayas y dos jardineras con árbol, en las cuatro esquinas
    for ox, oz, colour in ((3, 3, "red"), (14, 14, "orange")):
        for x, z in ((ox, oz), (ox + 3, oz), (ox, oz + 3), (ox + 3, oz + 3)):
            for y in (1, 2):
                p.set(x, y, z, "spruce_fence")
        for x in range(ox, ox + 4):
            for z in range(oz, oz + 4):
                p.set(x, 3, z, f"{colour if (x - ox) % 2 == 0 else 'white'}_wool")
        for i, goods in enumerate(("barrel[facing=up,open=false]", "melon", "hay_block[axis=y]", "pumpkin")):
            p.set(ox + i, 1, oz + 1, goods)
        p.set(ox + 1, 2, oz + 1, lantern(False))
    for ox, oz in ((14, 3), (3, 14)):
        for x in range(ox, ox + 4):
            for z in range(oz, oz + 4):
                edge = x in (ox, ox + 3) or z in (oz, oz + 3)
                if edge:
                    face = "south" if z == oz else "north" if z == oz + 3 else "east" if x == ox else "west"
                    p.set(x, 1, z, stair(face, "mud_brick"))
                else:
                    p.set(x, 1, z, "rooted_dirt")
        for y in (2, 3):
            p.set(ox + 1, y, oz + 1, "oak_log[axis=y]")
        for x in range(ox, ox + 4):
            for z in range(oz, oz + 4):
                if (x, z) not in ((ox, oz), (ox + 3, oz + 3), (ox, oz + 3), (ox + 3, oz)):
                    p.set(x, 4, z, FLOWERING if rng.random() < 0.35 else LEAVES)
        for x, z in ((ox + 1, oz + 1), (ox + 2, oz + 1), (ox + 1, oz + 2)):
            p.set(x, 5, z, LEAVES)
        p.set(ox + 2, 2, oz + 2, "flowering_azalea")
    # bancos mirando al Tótem y faroles de calzada
    for x in (8, 12):
        p.set(x, 1, 6, stair("north")); p.set(x, 1, 14, stair("south"))
    for x, z in ((8, 8), (12, 8), (8, 12), (12, 12)):
        p.set(x, 1, z, "mud_brick_wall"); p.set(x, 2, z, lantern(False))
    p.open_corridors()
    p.connect()
    if len(p.entities) == 6:
        for _ in range(2):
            p.entities.append(compound({"id": string("minecraft:cat"), "PersistenceRequired": byte(1)}))
    place_entities(p, [(10, 7), (13, 10), (7, 10), (10, 13), (15, 9), (5, 11), (9, 6), (11, 14)])
    p.save()
    return p


# ================================================================= gruta natural
def grotto_plaza():
    p = Piece(CAVE / "plaza_grotto.nbt")
    p.door_corridors()
    c, rng = 9, random.Random(2102)
    # paredes vivas: roquedo irregular que rompe la caja, más alto en las esquinas
    for x in range(1, 18):
        for z in range(1, 18):
            border = min(x - 1, 17 - x, z - 1, 17 - z)
            corner = abs(x - c) + abs(z - c)
            if border > 1 and corner < 13:
                continue
            h = rng.choice((0, 1, 1, 2, 3)) - border + max(0, corner - 12)
            for y in range(1, min(h, 6) + 1):
                p.set(x, y, z, rng.choice(("tuff", "tuff", "stone", "moss_block", "mossy_cobblestone")))
            # la bóveda también se redondea
            drop = max(0, corner - 11) + (1 if border == 0 and rng.random() < 0.5 else 0)
            for y in range(7, 7 - min(drop, 3), -1):
                p.set(x, y, z, rng.choice(("tuff", "stone", "moss_block")))
    # puente de madera sobre el estanque (se sube andando) con barandilla
    for x in range(6, 13):
        for z in (8, 9, 10):
            p.set(x, 1, z, slab("spruce"), force=p.name(x, 1, z) == "stripped_spruce_log")
    for x in range(7, 12):
        for z in (7, 11):
            p.set(x, 0, z, "stripped_spruce_log[axis=x]", force=True)
            p.set(x, 1, z, "spruce_fence")
    for x in (7, 11):
        for z in (7, 11):
            p.set(x, 2, z, lantern(False))
    # estalactitas y estalagmitas
    for x, z in ((3, 6), (6, 3), (13, 4), (15, 7), (3, 12), (7, 15), (12, 14), (15, 11), (11, 2), (8, 6), (12, 8)):
        if p.name(x, 7, z) == "air":
            p.set(x, 7, z, drip("down", "frustum")); p.set(x, 6, z, drip("down", "tip"))
    for x, z in ((3, 3), (15, 3), (3, 15), (15, 15), (2, 7), (16, 12), (7, 2), (11, 16)):
        y = 1
        while p.name(x, y, z) != "air" and y < 5:
            y += 1
        if p.name(x, y - 1, z) in ("tuff", "stone", "moss_block", "mossy_cobblestone"):
            p.set(x, y, z, drip("up", "frustum")); p.set(x, y + 1, z, drip("up", "tip"))
    # dos azaleas grandes en diagonal y luz escondida entre las rocas
    for tx, tz in ((4, 14), (14, 4)):
        for y in range(1, 4):
            p.set(tx, y, tz, "oak_log[axis=y]", force=True)
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if abs(dx) + abs(dz) <= 3:
                    p.set(tx + dx, 4, tz + dz, FLOWERING if rng.random() < 0.3 else LEAVES)
                if abs(dx) + abs(dz) <= 1:
                    p.set(tx + dx, 5, tz + dz, LEAVES)
    for x, z in ((2, 2), (16, 2), (2, 16), (16, 16), (1, 6), (17, 7), (6, 1), (12, 17)):
        p.set(x, 1, z, "shroomlight", force=p.name(x, 1, z) not in ("chest", "jigsaw"))
    p.open_corridors()
    p.connect()
    place_entities(p, [(9, 5), (13, 9), (5, 9), (9, 13), (9, 15), (4, 10), (14, 8)])
    p.save()
    return p


# ================================================================= santuario en ruinas
def ruin_plaza():
    p = Piece(CAVE / "plaza_ruin.nbt")
    p.door_corridors(3)
    c, rng = 10, random.Random(2103)
    old = ("stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks")
    for (x, y, z), (n, _, _) in list(p.b.items()):
        if y == 0 and not n.endswith("water") and not n.endswith("air"):
            d = max(abs(x - c), abs(z - c))
            if d <= 4:
                p.set(x, 0, z, rng.choice(old + ("cobblestone", "coarse_dirt")), force=True)
            elif rng.random() < 0.18:
                p.set(x, 0, z, rng.choice(("moss_block", "coarse_dirt", "gravel")), force=True)
        elif y == 1 and n.endswith("mud_brick_slab") and 5 <= z <= 15 and max(abs(x - c), abs(z - c)) > 2:
            p.set(x, y, z, "air", force=True)
    # columnata rota: cada columna perdió una altura distinta
    for (x, z), h in zip([(7, 5), (13, 5), (15, 8), (15, 12), (13, 15), (7, 15), (5, 12), (5, 8)], (6, 2, 4, 1, 3, 6, 2, 5)):
        for y in range(1, h + 1):
            p.set(x, y, z, rng.choice(old), force=True)
        if h < 6:
            p.set(x, h + 1, z, rng.choice((slab("stone_brick"), "stone_brick_wall", "moss_carpet")))
    # la columna caída, tumbada en el suelo
    for i, x in enumerate(range(12, 17)):
        p.set(x, 1, 17 - (i // 3), rng.choice(old))
    # arco norte hundido: solo aguanta medio
    for y in range(1, 6):
        p.set(8, y, 7, rng.choice(old)); 
        if y <= 3:
            p.set(12, y, 7, rng.choice(old))
    for x, y, b in ((9, 5, stair("west", "stone_brick", "top")), (9, 6, "mossy_stone_bricks"), (10, 6, slab("mossy_stone_brick", "top"))):
        p.set(x, y, 7, b)
    for x, z in ((11, 6), (11, 8), (12, 6)):
        p.set(x, 1, z, rng.choice((slab("stone_brick"), stair("east", "stone_brick"), "cracked_stone_bricks")))
    # la estatua del lobo, sobre su pedestal (mira al sur, hacia el Tótem)
    for x in (9, 10, 11):
        for z in (4, 5):
            p.set(x, 1, z, "chiseled_stone_bricks" if x == 10 else "mossy_stone_bricks", force=True)
    p.set(10, 2, 4, "andesite", force=True)                         # cuartos traseros
    p.set(10, 2, 5, "andesite_wall", force=True)                    # patas delanteras
    p.set(10, 3, 4, "andesite"); p.set(10, 3, 5, "polished_andesite")          # lomo y pecho
    p.set(10, 4, 5, "polished_andesite")                            # cabeza
    p.set(10, 4, 6, stair("north", "andesite", "top"))              # hocico
    p.set(10, 5, 5, "andesite_wall")                                # la oreja que le queda
    p.set(10, 3, 3, "andesite_wall")                                # cola
    # derrumbes, telarañas, restos y una luz fría
    for mx, mz in ((4, 4), (16, 5), (4, 16), (15, 16), (3, 12)):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                h = 2 - max(abs(dx), abs(dz)) + rng.choice((-1, 0, 0, 1))
                for y in range(1, h + 1):
                    p.set(mx + dx, y, mz + dz, rng.choice(("cobblestone", "mossy_cobblestone", "gravel", "mud_bricks")))
                if h == 0 and rng.random() < 0.5:
                    p.set(mx + dx, 1, mz + dz, rng.choice((slab("cobblestone"), slab("mud_brick"), "moss_carpet")))
    for x, y, z in ((8, 4, 8), (13, 3, 5), (3, 5, 6), (17, 5, 12), (6, 6, 16), (15, 6, 3)):
        p.set(x, y, z, "cobweb")
    p.set(7, 1, 12, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]")
    p.set(8, 1, 13, "skeleton_skull[rotation=6]"); p.set(6, 1, 12, "bone_block[axis=x]")
    for x, z in ((6, 7), (14, 13)):
        p.set(x, 1, z, "mossy_stone_brick_wall"); p.set(x, 2, z, "soul_lantern[hanging=false,waterlogged=false]")
    for x, z in ((8, 5), (9, 7), (6, 10), (14, 9), (12, 13)):
        p.set(x, 6, z, "hanging_roots[waterlogged=false]") if p.name(x, 7, z) != "air" else None
    p.open_corridors()
    p.connect()
    p.spots = []
    p.save()
    return p


# ================================================================= pozo de escaleras entre niveles
def shaft():
    path = CAVE / "shaft.nbt"
    p = Piece(path)
    pools = {pos: v for pos, v in p.b.items() if v[0].endswith("jigsaw")}
    rng = random.Random(2104)
    p.b, p.mine = {}, set()
    wall = lambda: rng.choice(("packed_mud", "packed_mud", "mud_bricks", "mud_bricks", "tuff"))
    for x in range(9):
        for y in range(16):
            for z in range(9):
                dx, dz = x - 4, z - 4
                # sección octogonal que se va cerrando en bóveda por arriba
                limit = 5 if y < 11 else 4 if y < 13 else 3 if y < 14 else 2
                inside = abs(dx) <= 3 and abs(dz) <= 3 and abs(dx) + abs(dz) <= limit and 0 < y < 15
                p.b[(x, y, z)] = ("minecraft:air" if inside else "minecraft:" + wall(), {}, None)
                if y == 0:
                    p.b[(x, y, z)] = ("minecraft:" + ("mud_bricks" if (x + z) % 3 else "mossy_cobblestone"), {}, None)
    put = lambda x, y, z, b: p.set(x, y, z, b, force=True)
    # pilastras de tronco en las cuatro caras y dos cinturones de viga
    for y in range(1, 13):
        for x, z in ((0, 2), (0, 6), (8, 2), (8, 6), (2, 0), (6, 0), (2, 8), (6, 8)):
            put(x, y, z, "stripped_spruce_log[axis=y]")
    for y in (6, 11):
        for k in range(3, 6):
            put(0, y, k, "spruce_log[axis=z]"); put(8, y, k, "spruce_log[axis=z]")
            put(k, y, 0, "spruce_log[axis=x]"); put(k, y, 8, "spruce_log[axis=x]")
    # escalera: (dx, dz, capa, tipo). Tramos de peldaños con rellanos en cada quiebro
    path_cells = [(-1, -3, 1, "west"), (-2, -3, 1, None), (-2, -2, 2, "south"), (-3, -2, 2, None), (-3, -1, 3, "south"),
                  (-3, 0, 4, "south"), (-3, 1, 5, "south"), (-3, 2, 5, None), (-2, 2, 6, "east"), (-2, 3, 6, None),
                  (-1, 3, 7, "east"), (0, 3, 7, None), (1, 3, 7, None)]
    for dx, dz, y, facing in path_cells:
        x, z = 4 + dx, 4 + dz
        for below in range(1, y):
            put(x, below, z, wall())
        put(x, y, z, stair(facing, "mud_brick") if facing else "mud_bricks")
        for head in range(y + 1, y + 4):
            put(x, head, z, "air")
    # arcos huecos bajo el último tramo, con un farol dentro
    for x, z in ((3, 7), (2, 6)):
        for y in (1, 2, 3):
            put(x, y, z, "air")
    put(2, 1, 6, lantern(False))
    # balcón superior: galería sur y brazo este, sobre dos pilares
    balcony = [(x, z) for x in (3, 4, 5) for z in (6, 7)] + [(6, 6), (6, 5), (7, 3), (7, 4), (7, 5)]
    for x, z in balcony:
        if p.name(x, 7, z) == "air":
            put(x, 7, z, "spruce_planks" if z < 7 else "mud_bricks")
    for x, z in ((5, 6), (7, 3)):
        for y in range(1, 7):
            put(x, y, z, "stripped_spruce_log[axis=y]")
    for x, z in ((3, 6), (4, 6), (5, 6), (6, 5), (7, 3), (7, 4)):
        put(x, 8, z, "spruce_fence")
    put(5, 9, 6, lantern(False)); put(7, 9, 3, lantern(False))
    put(6, 8, 6, "barrel[facing=up,open=false]"); put(6, 9, 6, "potted_fern")
    # fuente central, cadena con faroles y raíces colgando de la bóveda
    for x, z in ((3, 3), (4, 3), (5, 3), (3, 4), (5, 4), (3, 5), (4, 5), (5, 5)):
        put(x, 1, z, slab("stone_brick"))
    put(4, 0, 4, "water[level=0]")
    for y in range(9, 15):
        put(4, y, 4, "chain[axis=y,waterlogged=false]")
    put(4, 8, 4, lantern(True))
    for x, z in ((3, 4), (5, 4), (4, 3), (4, 5)):
        put(x, 11, z, "chain[axis=" + ("x" if z == 4 else "z") + ",waterlogged=false]")
    for x, z in ((2, 4), (6, 4), (4, 2), (4, 6)):
        put(x, 11, z, "spruce_fence"); put(x, 10, z, lantern(True))
    for x, y, z in ((3, 14, 3), (5, 14, 5), (2, 12, 6), (6, 13, 2)):
        if p.name(x, y, z) == "air" and p.name(x, y + 1, z) != "air":
            put(x, y, z, "hanging_roots[waterlogged=false]")
    # puertas enmarcadas y jigsaws originales (mismas posiciones: las galerías siguen encajando)
    for x, z, base in ((4, 0, 1), (4, 8, 8)):
        inner = 1 if z == 0 else 7
        for y in (base, base + 1):
            put(x, y, z, "air"); put(x, y, inner, "air")
        put(x, base + 2, z, "chiseled_stone_bricks")
        for dx in (-1, 1):
            for y in (base, base + 1, base + 2):
                put(x + dx, y, z, "stripped_spruce_log[axis=y]")
    p.b.update(pools)
    p.connect()
    p.spots, p.entities = [], []
    p.save()
    return p


def fix_tavern_bed():
    """La alfombra de la habitación superior se escribía encima del pie de la cama."""
    p = Piece(ST / "taverns/village_tavern.nbt")
    p.set(18, 1, 8, "red_bed[facing=east,occupied=false,part=foot]", force=True)
    n = p.size
    root = load_file(p.path).v
    keep = root["entities"]
    t = Template(*n)
    t.blocks = p.b
    new = t.to_root().v
    new["entities"] = keep
    save_file(p.path, compound(new))


def main():
    adobe_plaza(); grotto_plaza(); ruin_plaza(); shaft(); fix_tavern_bed()


if __name__ == "__main__":
    main()
