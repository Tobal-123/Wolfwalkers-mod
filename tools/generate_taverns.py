#!/usr/bin/env python3
"""Genera las dos tabernas errantes (plantillas .nbt de 1.20.1) sin dependencias: usa nbtio.py.
  - taverns/village_tavern.nbt : taberna aldeana, de madera y piedra, con chimenea, barra, cocina, mesas y dos tableros.
  - taverns/wolf_tavern.nbt    : taberna Wolfwalker, de troncos y musgo, con fogata central, mesas comunales y dos tableros.
Los aldeanos de la taberna están quietos (NoAI) para que se queden en su sitio; uno de los tableros tiene una partida de la IA contra sí misma."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nbtio import *

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "data", "wolfwalkers", "structures", "taverns")

SOLID = ("planks", "log", "stone", "bricks", "cobblestone", "wool", "bone_block", "terracotta", "hay_block", "wood")


class Tavern(Template):
    def ring(self, x1, y, z1, x2, z2, block):
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                if x in (x1, x2) or z in (z1, z2):
                    self.set(x, y, z, block)

    def gable_roof(self, sx, sz, base_y, stair, ridge):
        """Tejado a dos aguas con la cumbrera a lo largo de x. Las escaleras suben HACIA la cumbrera: la vertiente norte
        (z pequeña) sube hacia el sur, así que su 'facing' es south, y la sur, north."""
        half = (sz - 1) // 2
        for k in range(half):
            y = base_y + k
            for x in range(0, sx):
                self.set(x, y, k, f"{stair}[facing=south,half=bottom,shape=straight]")
                self.set(x, y, sz - 1 - k, f"{stair}[facing=north,half=bottom,shape=straight]")
        for x in range(0, sx):
            self.set(x, base_y + half - 1, half, ridge)

    def gable_ends(self, x_west, x_east, sz, base_y, block, z_from=1):
        half = (sz - 1) // 2
        for z in range(z_from, sz - z_from):
            top = base_y + min(z, sz - 1 - z)            # la escalera de esa fila está en y = top
            for y in range(base_y, top):
                self.set(x_west, y, z, block)
                self.set(x_east, y, z, block)

    def clear_interior(self, x1, x2, sz, base_y, z_from=2):
        for z in range(z_from, sz - z_from):
            top = base_y + min(z, sz - 1 - z)
            self.fill(x1, 1, z, x2, top - 1, z, "air")

    def stool(self, x, z, facing, wood="spruce"):
        self.set(x, 1, z, f"{wood}_stairs[facing={facing},half=bottom,shape=straight]")

    def round_table(self, x, z, wood="spruce"):
        self.set(x, 1, z, f"{wood}_fence")
        self.set(x, 2, z, f"{wood}_pressure_plate")
        self.stool(x - 1, z, "west", wood); self.stool(x + 1, z, "east", wood)
        self.stool(x, z - 1, "north", wood); self.stool(x, z + 1, "south", wood)

    def chess_table(self, x, z, mode, axis="x", wood="spruce"):
        self.set(x, 1, z, f"{wood}_planks")
        nbt = compound({"id": string("wolfwalkers:chess_board"), "Mode": integer(mode), "AiLevel": integer(1)})
        self.set(x, 2, z, "wolfwalkers:chess_board[facing=north]", nbt)
        if axis == "x":
            self.stool(x - 1, z, "west", wood); self.stool(x + 1, z, "east", wood)
        else:
            self.stool(x, z - 1, "north", wood); self.stool(x, z + 1, "south", wood)

    def bed(self, foot_x, z, color, fine=False):
        """Cama con la cabecera al este, sobre el suelo que la marca como cama de alquiler."""
        for x, part in ((foot_x, "foot"), (foot_x + 1, "head")):
            self.set(x, 0, z, room_floor("east", fine))
            self.set(x, 1, z, f"{color}_bed[facing=east,part={part},occupied=false]")

    def room_door(self, x, z, wood, fine=False):
        """Puerta de habitación: se entra hacia el este."""
        self.set(x, 0, z, room_floor("east", fine))
        for y, half in ((1, "lower"), (2, "upper")):
            self.set(x, y, z, f"{wood}_door[facing=east,half={half},hinge=left,open=false,powered=false]")

    def passage(self, x, z, wood):
        for y, half in ((1, "lower"), (2, "upper")):
            self.set(x, y, z, f"{wood}_door[facing=east,half={half},hinge=left,open=false,powered=false]")

    def wing(self, x1, x2, z1, z2, floor, wall, beam, roof):
        """El ala de las habitaciones, pegada a la pared este de la sala (x1)."""
        self.fill(x1 + 1, 0, z1, x2, 0, z2, floor)
        for y in (1, 2, 3, 4):
            self.ring(x1 + 1, y, z1, x2, z2, beam if y == 4 else wall)
            for z in range(z1, z2 + 1):
                if self.blocks.get((x1, y, z), ("air",))[0].endswith("air"):
                    self.set(x1, y, z, wall)
        self.fill(x1 + 1, 1, z1 + 1, x2 - 1, 4, z2 - 1, "air")
        self.fill(x1 + 1, 5, z1, x2, 5, z2, roof)

    def connect(self):
        """Vallas y cristales: la plantilla no recalcula las conexiones, así que se ponen aquí."""
        for (x, y, z), (name, props, nbt) in list(self.blocks.items()):
            fence = name.endswith("_fence")
            pane = name.endswith("glass_pane")
            if not (fence or pane):
                continue
            for key, (dx, dz) in {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}.items():
                other = self.blocks.get((x + dx, y, z + dz))
                ok = False
                if other:
                    n = other[0]
                    ok = (n.endswith("_fence") and fence) or n.endswith("glass_pane") or any(s in n for s in SOLID)
                props[key] = "true" if ok else "false"


def room_floor(facing, fine):
    return f"wolfwalkers:tavern_room_floor[facing={facing},fine={'true' if fine else 'false'}]"


def resident():
    return compound({"WwTavern": byte(1)})


def villager(x, y, z, profession, offers=None, level=2):
    d = {"id": string("minecraft:villager"), "NoAI": byte(1), "PersistenceRequired": byte(1), "ForgeData": resident(),
         "VillagerData": compound({"type": string("minecraft:plains"), "profession": string("minecraft:" + profession), "level": integer(level)}),
         "Xp": integer(20)}
    if offers:
        recipes = []
        for buy, bn, sell, sn, uses in offers:
            recipes.append(compound({
                "buy": compound({"id": string(buy), "Count": byte(bn)}),
                "sell": compound({"id": string(sell), "Count": byte(sn)}),
                "maxUses": integer(uses), "uses": integer(0), "xp": integer(3),
                "priceMultiplier": T(FLOAT, 0.05), "rewardExp": byte(1), "demand": integer(0), "specialPrice": integer(0)}))
        d["Offers"] = compound({"Recipes": lst(recipes, COMPOUND)})
    return (x, y, z, compound(d))


def wolfwalker(x, y, z, role):
    return (x, y, z, compound({"id": string("wolfwalkers:wolfwalker"), "Role": integer(role), "NoAI": byte(1), "PersistenceRequired": byte(1), "ForgeData": resident()}))


# ------------------------------------------------------------------------- taberna aldeana
def village_tavern():
    t = Tavern(21, 10, 11)
    t.fill(0, 0, 0, 14, 0, 10, "dirt_path")
    t.fill(1, 0, 1, 13, 0, 9, "spruce_planks")
    t.ring(1, 1, 1, 13, 9, "cobblestone")
    for y in (2, 3):
        t.ring(1, y, 1, 13, 9, "oak_planks")
    t.ring(1, 4, 1, 13, 9, "dark_oak_planks")
    for (x, z) in [(1, 1), (13, 1), (1, 9), (13, 9), (4, 1), (10, 1), (4, 9), (10, 9), (1, 5), (13, 5)]:
        t.fill(x, 2, z, x, 3, z, "stripped_oak_log[axis=y]")
    # ventanas
    for (x, z) in [(3, 1), (5, 1), (3, 9), (11, 9), (1, 2), (1, 8), (13, 3), (13, 7)]:
        t.set(x, 3, z, "glass_pane")
    t.set(7, 1, 9, "oak_door[facing=south,half=lower,hinge=left,open=false,powered=false]")
    t.set(7, 2, 9, "oak_door[facing=south,half=upper,hinge=left,open=false,powered=false]")
    t.fill(6, 0, 9, 8, 0, 10, "dirt_path")
    t.clear_interior(2, 12, 11, 5)
    t.fill(2, 1, 2, 12, 4, 8, "air")
    t.gable_roof(15, 11, 5, "dark_oak_stairs", "dark_oak_planks")
    t.gable_ends(1, 13, 11, 5, "oak_planks")
    t.set(13, 6, 5, "glass_pane"); t.set(13, 7, 5, "glass_pane")
    # chimenea: en el hastial oeste, con el hogar a ras de suelo y el cañón abierto por arriba
    for y in range(1, 10):
        for x in range(1, 4):
            for z in range(4, 7):
                t.set(x, y, z, "cobblestone")
    for y in range(2, 10):
        t.set(2, y, 5, "air")
    t.set(2, 1, 5, "campfire[facing=east,lit=true,signal_fire=false,waterlogged=false]")
    t.set(3, 1, 5, "air"); t.set(3, 2, 5, "air")
    t.set(1, 1, 5, "cobblestone")
    # barra
    t.fill(6, 1, 3, 11, 1, 3, "dark_oak_planks")
    for x in (8, 11):
        t.set(x, 2, 3, "lantern[hanging=false]")
    for x in (6, 7, 8, 10, 11):
        t.set(x, 1, 2, "barrel[facing=up,open=false]" if x % 2 == 0 else "barrel[facing=south,open=false]")
    t.set(10, 2, 2, "brewing_stand[has_bottle_0=false,has_bottle_1=false,has_bottle_2=false]")
    for x in (7, 8, 9, 10, 11):
        t.stool(x, 4, "south", "oak")
    # cocina (rincón sureste)
    t.set(12, 1, 7, "smoker[facing=west,lit=false]")
    t.set(12, 1, 8, "furnace[facing=west,lit=false]")
    t.set(11, 1, 8, "cauldron")
    t.set(12, 1, 6, "barrel[facing=up,open=false]")
    # mesas y tableros
    t.round_table(4, 3)
    t.round_table(9, 6)
    t.chess_table(5, 6, 2)                    # la partida de los clientes (IA contra IA)
    t.chess_table(4, 8, 0)                    # el tablero libre
    # luces colgadas de la cumbrera
    for x in (5, 9):
        t.set(x, 8, 5, "chain[axis=y,waterlogged=false]"); t.set(x, 7, 5, "chain[axis=y,waterlogged=false]")
        t.set(x, 6, 5, "lantern[hanging=true]")
    # el porche
    for x in (5, 9):
        t.set(x, 1, 10, "oak_fence"); t.set(x, 2, 10, "lantern[hanging=false]")
    t.set(12, 1, 10, "barrel[facing=up,open=false]"); t.set(2, 1, 10, "hay_block[axis=y]")
    # el ala de alojamiento: pasillo y tres habitaciones (dos sencillas y una superior)
    t.wing(13, 20, 0, 10, "spruce_planks", "oak_planks", "dark_oak_planks", "dark_oak_planks")
    t.passage(13, 4, "oak")
    for z in (3, 6):
        t.fill(16, 1, z, 19, 4, z, "oak_planks")
    t.fill(15, 1, 1, 15, 4, 9, "oak_planks")
    t.room_door(15, 2, "spruce"); t.room_door(15, 5, "spruce"); t.room_door(15, 8, "dark_oak", fine=True)
    t.bed(18, 1, "white"); t.bed(18, 4, "white"); t.bed(18, 8, "red", fine=True)
    for z in (2, 5, 8):
        t.set(20, 3, z, "glass_pane")
    for z in (1, 4):
        t.set(16, 1, z, "barrel[facing=up,open=false]"); t.set(16, 2, z, "lantern[hanging=false]")
    for x in (16, 17):                        # la alfombra no llega a la columna de la cama
        for z in (7, 8):
            t.set(x, 1, z, "red_carpet")
    t.set(16, 1, 9, "bookshelf"); t.set(17, 1, 9, "bookshelf"); t.set(17, 2, 9, "potted_poppy")
    t.set(19, 1, 9, "barrel[facing=up,open=false]"); t.set(19, 2, 9, "lantern[hanging=false]")
    for (x, z) in [(14, 2), (14, 7), (17, 8)]:
        t.set(x, 4, z, "lantern[hanging=true]")
    t.connect()
    # los clientes
    for (x, y, z, nbt) in [villager(9, 1.0, 2, "butcher", [
            ("minecraft:emerald", 1, "minecraft:bread", 6, 16), ("minecraft:emerald", 1, "minecraft:mushroom_stew", 1, 8),
            ("minecraft:emerald", 2, "minecraft:honey_bottle", 1, 6), ("minecraft:emerald", 3, "minecraft:cake", 1, 4),
            ("minecraft:emerald", 2, "minecraft:cooked_porkchop", 2, 8), ("minecraft:wheat", 20, "minecraft:emerald", 1, 12)], 3),
            villager(4, 1.5, 6, "farmer"), villager(6, 1.5, 6, "librarian"),
            villager(5, 1.5, 3, "shepherd"), villager(10, 1.5, 4, "cleric")]:
        t.add_entity(x, y, z, nbt)
    return t


# ------------------------------------------------------------------------- taberna Wolfwalker
def wolf_tavern():
    t = Tavern(20, 11, 13)
    t.fill(0, 0, 0, 14, 0, 12, "podzol")
    t.fill(1, 0, 1, 13, 0, 11, "spruce_planks")
    t.ring(1, 1, 1, 13, 11, "mossy_cobblestone")
    for y in (2, 3):
        t.ring(1, y, 1, 13, 11, "spruce_planks")
    for x in range(1, 14):                     # la viga superior: los troncos van a lo largo de cada pared
        for z in (1, 11):
            t.set(x, 4, z, "stripped_spruce_log[axis=x]")
    for z in range(2, 11):
        for x in (1, 13):
            t.set(x, 4, z, "stripped_spruce_log[axis=z]")
    for (x, z) in [(1, 1), (13, 1), (1, 11), (13, 11), (5, 1), (9, 1), (5, 11), (9, 11), (1, 6), (13, 6)]:
        t.fill(x, 2, z, x, 3, z, "spruce_log[axis=y]")
    for (x, z) in [(3, 1), (7, 1), (11, 1), (3, 11), (11, 11), (1, 3), (1, 9), (13, 3), (13, 9)]:
        t.set(x, 3, z, "glass_pane")
    t.set(7, 1, 11, "spruce_door[facing=south,half=lower,hinge=left,open=false,powered=false]")
    t.set(7, 2, 11, "spruce_door[facing=south,half=upper,hinge=left,open=false,powered=false]")
    t.fill(6, 0, 11, 8, 0, 12, "dirt_path")
    t.clear_interior(2, 12, 13, 5)
    t.fill(2, 1, 2, 12, 4, 10, "air")
    t.gable_roof(15, 13, 5, "spruce_stairs", "moss_block")
    t.gable_ends(1, 13, 13, 5, "spruce_planks")
    # el humero: un hueco sobre la fogata, de 3 x 3 en la cumbrera
    for x in (6, 7, 8):
        for z in (5, 6, 7):
            t.set(x, 10 if z == 6 else 9, z, "air")
    # el emblema del lobo, en los dos hastiales (blanco sobre madera oscura)
    wolf = ["W...W",
            "WWWWW",
            "WBWBW",
            ".WBW."]
    for gx in (13, 1):
        for r, row in enumerate(wolf):
            for c, ch in enumerate(row):
                if ch == "W": t.set(gx, 8 - r, 4 + c, "white_wool")
                elif ch == "B": t.set(gx, 8 - r, 4 + c, "black_wool")
    # fogata central con su anillo de piedra
    for x in range(5, 8):
        for z in range(5, 8):
            t.set(x, 1, z, "stone_brick_slab[type=bottom,waterlogged=false]")
    t.set(6, 1, 6, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    # mesas comunales: patas de valla y tablero de losas
    for z in (3, 9):
        for x in (3, 5, 8):
            t.set(x, 1, z, "spruce_fence")
        for x in range(3, 9):
            t.set(x, 2, z, "spruce_slab[type=bottom,waterlogged=false]")
    for x in range(3, 9):
        t.stool(x, 2, "north"); t.stool(x, 10, "south")         # bancos junto a la pared
    for x in range(3, 9):
        t.set(x, 1, 4, "spruce_stairs[facing=south,half=bottom,shape=straight]")
        t.set(x, 1, 8, "spruce_stairs[facing=north,half=bottom,shape=straight]")
    # mostrador de la panadera (oeste)
    t.set(2, 1, 5, "barrel[facing=up,open=false]"); t.set(2, 1, 6, "smoker[facing=east,lit=false]"); t.set(2, 1, 7, "barrel[facing=up,open=false]")
    t.set(2, 2, 6, "lantern[hanging=false]")
    # tableros (este)
    t.chess_table(11, 4, 2)
    t.chess_table(11, 8, 0)
    # rincón de descanso: paja y musgo
    t.set(2, 1, 10, "hay_block[axis=y]"); t.set(3, 1, 10, "hay_block[axis=y]"); t.set(2, 1, 2, "hay_block[axis=y]")
    for (x, z) in [(2, 3), (3, 6), (9, 6), (12, 6), (6, 10)]:
        t.set(x, 1, z, "moss_carpet")
    # luces colgadas de la cumbrera
    for x in (3, 11):
        t.set(x, 9, 6, "chain[axis=y,waterlogged=false]"); t.set(x, 8, 6, "chain[axis=y,waterlogged=false]")
        t.set(x, 7, 6, "lantern[hanging=true]")
    # el porche: dos postes de hueso a cada lado de la puerta
    for x in (5, 9):
        t.fill(x, 1, 12, x, 3, 12, "bone_block[axis=y]"); t.set(x, 4, 12, "lantern[hanging=false]")
    t.set(12, 1, 12, "barrel[facing=up,open=false]"); t.set(2, 1, 12, "stripped_spruce_log[axis=y]")
    # el ala de alojamiento: un dormitorio compartido de tres camas
    t.wing(13, 19, 2, 10, "spruce_planks", "spruce_planks", "spruce_planks", "moss_block")
    for z in (3, 9):
        t.fill(13, 3, z, 13, 3, z, "spruce_planks")
    t.room_door(13, 6, "spruce")
    for z in (4, 6, 8):
        t.bed(17, z, "green")
    for z in (4, 8):
        t.set(19, 3, z, "glass_pane")
    for z in (3, 5, 7, 9):
        t.set(18, 1, z, "barrel[facing=up,open=false]")
    for (x, z) in [(15, 4), (15, 8)]:
        t.set(x, 4, z, "lantern[hanging=true]")
    t.set(15, 1, 6, "moss_carpet")
    t.connect()
    for (x, y, z, nbt) in [wolfwalker(3, 1.0, 6, 6),                  # panadera tras el mostrador
                           wolfwalker(10, 1.5, 4, 5), wolfwalker(12, 1.5, 4, 2),   # ermitaño y cazador, jugando
                           wolfwalker(5, 1.5, 2, 1), wolfwalker(5, 1.5, 10, 0)]:
        t.add_entity(x, y, z, nbt)
    return t


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, build in (("village_tavern", village_tavern), ("wolf_tavern", wolf_tavern)):
        t = build()
        t.save(os.path.join(OUT, name + ".nbt"))
        print(f"{name}: {t.size}, {len(t.blocks)} bloques, {len(t.entities)} habitantes")


if __name__ == "__main__":
    main()
