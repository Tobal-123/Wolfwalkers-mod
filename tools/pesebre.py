#!/usr/bin/env python3
"""Levanta el portal de Belén en la aldea salvaje y en la subterránea, sobre las plantillas ya generadas.
Ejecutar después de los demás generadores. Se puede repetir sin duplicar nada."""
import pathlib
import nbtlib
from nbtlib import tag
from structlib import Piece

S = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/data/wolfwalkers/structures"
BACK = {"north": "south", "south": "north", "east": "west", "west": "east"}

def stable():
    """Portal de 7x6x4 mirando al norte: muro de piedra, pilares, tejado de paja y las figuras."""
    p = Piece(7, 6, 4)
    p.fill(0, 1, 0, 6, 5, 3, "air")
    p.fill(0, 0, 0, 6, 0, 3, "hay_block[axis=x]")
    p.fill(0, 0, 0, 6, 0, 0, "cobblestone")
    p.fill(1, 1, 3, 5, 2, 3, "mossy_cobblestone")
    p.fill(1, 3, 3, 5, 3, 3, "spruce_planks")
    for x in (0, 6):
        for z in (0, 3):
            p.fill(x, 1, z, x, 3, z, "stripped_spruce_log[axis=y]")
    p.fill(0, 4, 0, 6, 4, 3, "wolfwalkers:thatch[axis=x]")
    p.fill(1, 5, 1, 5, 5, 2, "wolfwalkers:thatch[axis=x]")
    p.fill(1, 4, 1, 5, 4, 2, "air")
    def fig(x, y, z, name):
        p.set(x, y, z, f"wolfwalkers:{name}[facing=north]")
    fig(3, 1, 1, "nativity_child")
    fig(2, 1, 2, "nativity_mary"); fig(4, 1, 2, "nativity_joseph")
    fig(1, 1, 2, "nativity_ox"); fig(5, 1, 2, "nativity_donkey")
    fig(1, 1, 0, "nativity_sheep")
    fig(3, 3, 2, "nativity_star")           # colgada del muro, sobre el Niño
    fig(0, 1, 1, "christmas_candle"); fig(6, 1, 1, "christmas_candle")
    fig(1, 3, 2, "holly_bough"); fig(5, 3, 2, "ivy_garland")
    return p

def stamp(path, ox, oz, south=False):
    """Coloca el portal con su esquina en (ox, 0, oz); south=True lo gira para que mire al sur."""
    root = nbtlib.load(path)
    r = root if "size" in root else root[""]
    s = stable()
    sx, sy, sz = map(int, r["size"])
    sy = max(sy, 6)
    r["size"] = tag.List[tag.Int]([sx, sy, sz])
    blocks = {tuple(map(int, b["pos"])): b for b in r["blocks"]}
    palette = list(r["palette"])
    for (x, y, z), (name, props, _) in s.blocks.items():
        props = dict(props)
        if south:
            x, z = 6 - x, 3 - z
            if "facing" in props:
                props["facing"] = BACK[props["facing"]]
        entry = tag.Compound({"Name": tag.String(name)})
        if props:
            entry["Properties"] = tag.Compound({k: tag.String(v) for k, v in props.items()})
        if entry not in palette:
            palette.append(entry)
        pos = (ox + x, y, oz + z)
        assert 0 <= pos[0] < sx and 0 <= pos[2] < sz, pos
        old = blocks.get(pos)
        assert old is None or str(r["palette"][int(old["state"])]["Name"]) != "minecraft:jigsaw", "pisaría un jigsaw"
        blocks[pos] = tag.Compound({"pos": tag.List[tag.Int](list(pos)), "state": tag.Int(palette.index(entry))})
    r["palette"] = tag.List[tag.Compound](palette)
    r["blocks"] = tag.List[tag.Compound](list(blocks.values()))
    # fuera el nacimiento anterior (aldeanos de decorado y animales sueltos)
    def old_scene(e):
        x, _, z = map(float, e["pos"])
        inside = ox - 1 <= x < ox + 8 and oz - 1 <= z < oz + 5
        kind = str(e["nbt"]["id"])
        return "nativity." in str(e["nbt"].get("CustomName", "")) or (inside and kind in ("minecraft:cow", "minecraft:donkey"))
    kept = [e for e in r["entities"] if not old_scene(e)]
    r["entities"] = tag.List[tag.Compound](kept)
    root.save(path)
    print("portal en", path.name)

stamp(S / "wild_village/plaza.nbt", 9, 2, south=True)
stamp(S / "wild_village/clearing.nbt", 11, 11)
stamp(S / "cave_village/nativity_room.nbt", 3, 3)
(S / "nativity").mkdir(exist_ok=True)
stable().save(str(S / "nativity/stable.nbt"))     # para /place template en aldeas ya generadas
