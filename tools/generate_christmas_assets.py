#!/usr/bin/env python3
"""Genera texturas, modelos, recetas, botines, idiomas y música de la Navidad irlandesa. Uso: python tools/generate_christmas_assets.py"""
import json, pathlib, random, subprocess, tempfile, wave
import numpy as np
from PIL import Image, ImageDraw

RES = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources"
A, D = RES / "assets/wolfwalkers", RES / "data/wolfwalkers"
rng = random.Random(1651)

# paleta: verde musgo, rojo acebo, madera, lino, piedra, fuego
MOSS, DARK, RED, WOOD, WOOD2, LINEN, STONE, STONE2, FLAME, IRON, STRAW = [
    (86, 112, 56), (48, 72, 40), (160, 32, 36), (112, 78, 48), (80, 54, 32), (220, 204, 168),
    (128, 128, 122), (92, 96, 90), (255, 180, 60), (62, 60, 62), (188, 156, 78)]

def jitter(c, a=12):
    d = rng.randint(-a, a)
    return tuple(max(0, min(255, v + d)) for v in c) + (255,)

def noise(base):
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), jitter(base))
    return img

def blank():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))

def leaves(color, berries=None, vine=False):
    img = blank(); d = ImageDraw.Draw(img)
    d.line([(0, 5), (5, 8), (10, 6), (15, 9)], fill=WOOD2 + (255,))
    for i in range(22):
        x = rng.randint(0, 13); y = rng.randint(3, 11 if not vine else 13)
        d.polygon([(x, y), (x + 2, y - 1), (x + 3, y + 1), (x + 1, y + 2)], fill=jitter(color, 18))
    if berries:
        for x, y in [(4, 7), (5, 8), (10, 6), (11, 8), (7, 9)]:
            img.putpixel((x, y), berries + (255,))
    return img

def icon(draw):
    img = blank(); draw(ImageDraw.Draw(img)); return img

def loaf(c):
    return icon(lambda d: (d.ellipse([1, 4, 14, 13], fill=c, outline=WOOD2), d.line([5, 6, 7, 9], fill=LINEN), d.line([9, 6, 11, 9], fill=LINEN)))

def save(img, kind, name):
    p = A / "textures" / kind / f"{name}.png"; p.parent.mkdir(parents=True, exist_ok=True); img.save(p)

def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

# ------------------------------------------------------------ texturas
wreath = blank()
for i in range(90):
    a = rng.random() * 6.283; r = 5 + rng.random() * 1.8
    wreath.putpixel((int(8 + np.cos(a) * r), int(8 + np.sin(a) * r)), jitter(rng.choice([MOSS, DARK]), 16))
for q in [(8, 2), (3, 9), (12, 10), (7, 13)]:
    wreath.putpixel(q, RED + (255,))
cross = icon(lambda d: (d.rectangle([7, 2, 8, 13], fill=STRAW), d.rectangle([2, 7, 13, 8], fill=STRAW), d.rectangle([6, 6, 9, 9], fill=WOOD)))
wall = {"holly_bough": leaves(DARK, RED), "ivy_garland": leaves(MOSS, vine=True), "laurel_bough": leaves((104, 124, 72)),
        "door_wreath": wreath, "straw_cross": cross}
for n, img in wall.items():
    save(img, "block", n)
for n, c in {"fx_wood": WOOD, "fx_wood_dark": WOOD2, "fx_linen": LINEN, "fx_stone": STONE, "fx_iron": IRON,
             "fx_flame": FLAME, "fx_straw": STRAW, "fx_red": RED, "fx_moss": MOSS}.items():
    save(noise(c), "block", n)
th = noise(STRAW); d = ImageDraw.Draw(th)
for x in range(0, 16, 2):
    d.line([x, 0, x + rng.randint(-1, 1), 15], fill=(150, 120, 56, 255))
save(th, "block", "thatch_side"); save(noise((168, 138, 66)), "block", "thatch_top")
rune = noise(STONE2); d = ImageDraw.Draw(rune)
d.ellipse([4, 2, 11, 9], outline=(62, 66, 60, 255)); d.line([8, 0, 8, 15], fill=(62, 66, 60, 255)); d.line([2, 5, 13, 5], fill=(62, 66, 60, 255))
for i in range(25):
    rune.putpixel((rng.randrange(16), rng.randrange(11, 16)), jitter(MOSS))
save(rune, "block", "celtic_stone")

nut = lambda c: icon(lambda d: (d.ellipse([4, 4, 11, 12], fill=c, outline=WOOD2), d.line([8, 4, 8, 12], fill=WOOD2)))
foods = {
    "oat_bread": loaf((196, 160, 102)), "barley_bread": loaf((156, 112, 66)),
    "roast_goose": icon(lambda d: (d.ellipse([2, 5, 12, 13], fill=(170, 96, 40), outline=WOOD2), d.line([11, 8, 14, 3], fill=LINEN, width=2))),
    "meat_pie": icon(lambda d: (d.pieslice([1, 3, 14, 15], 180, 360, fill=(204, 160, 90), outline=WOOD2), d.rectangle([1, 9, 14, 12], fill=WOOD))),
    "walnut": nut((150, 110, 70)), "hazelnut": nut((172, 104, 52)),
    "dried_fruit": icon(lambda d: [d.ellipse([x, y, x + 5, y + 4], fill=c) for x, y, c in [(2, 8, RED), (8, 9, (130, 70, 30)), (5, 4, (176, 120, 40))]]),
    "cabbage": icon(lambda d: (d.ellipse([2, 3, 13, 13], fill=(120, 164, 90), outline=DARK), d.arc([4, 5, 11, 12], 90, 300, fill=(184, 210, 140)))),
    "turnip": icon(lambda d: (d.ellipse([4, 6, 11, 13], fill=LINEN, outline=(130, 70, 110)), d.line([8, 6, 6, 1], fill=MOSS, width=2), d.line([8, 6, 11, 2], fill=MOSS, width=2))),
}
for n, img in foods.items():
    save(img, "item", n)

# ------------------------------------------------------------ modelos
def box(f, t, tex):
    face = {"texture": "#" + tex}
    return {"from": f, "to": t, "faces": {s: face for s in ["north", "south", "east", "west", "up", "down"]}}

def model(name, parts):
    textures = {tex: f"wolfwalkers:block/{tex}" for _, _, tex in parts}
    textures["particle"] = f"wolfwalkers:block/{parts[0][2]}"
    dump(A / f"models/block/{name}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
         "textures": textures, "elements": [box(*p) for p in parts]})

W, WD, LN, ST, IR, FL, SW, RD, MS = ["fx_wood", "fx_wood_dark", "fx_linen", "fx_stone", "fx_iron", "fx_flame", "fx_straw", "fx_red", "fx_moss"]
solid = {
    "christmas_candle": [([7, 0, 7], [9, 10, 9], LN), ([6, 0, 6], [10, 1, 10], IR), ([7.5, 10, 7.5], [8.5, 12, 8.5], FL)],
    "iron_candelabrum": [([5, 0, 5], [11, 1, 11], IR), ([7.5, 1, 7.5], [8.5, 11, 8.5], IR), ([2, 8, 7.5], [14, 9, 8.5], IR)]
        + [p for x in (2, 7.25, 12.5) for p in (([x, 9, 7.25], [x + 1.5, 13, 8.75], LN), ([x + .25, 13, 7.5], [x + 1.25, 15, 8.5], FL))],
    "crib": [([1, 0, 3], [15, 2, 13], SW), ([1, 2, 11], [15, 10, 13], WD), ([1, 2, 3], [2, 8, 11], WD), ([14, 2, 3], [15, 8, 11], WD),
             ([6, 2, 6], [10, 4, 9], LN), ([3, 2, 8], [5, 7, 10], RD), ([11, 2, 8], [13, 8, 10], MS)],
    "wooden_wren": [([7, 0, 7], [9, 5, 9], WD), ([5, 5, 6], [11, 9, 10], W), ([6, 8, 4], [10, 11, 7], W), ([7, 9, 2], [9, 10, 4], SW), ([7, 7, 10], [9, 12, 11], WD)],
    "rustic_table": [([0, 13, 0], [16, 16, 16], W)] + [([x, 0, z], [x + 2, 13, z + 2], WD) for x in (1, 13) for z in (1, 13)],
    "rustic_bench": [([0, 6, 4], [16, 8, 12], W), ([1, 0, 5], [3, 6, 11], WD), ([13, 0, 5], [15, 6, 11], WD)],
    "yule_log": [([0, 0, 5], [16, 6, 11], WD), ([3, 6, 7], [5, 8, 9], W), ([7, 6, 7], [9, 9, 9], FL), ([11, 6, 7], [12, 8, 9], FL), ([1, 6, 6], [3, 7, 10], MS)],
    "celtic_stone": [([3, 0, 6], [13, 16, 10], "celtic_stone")],
}
for n, parts in solid.items():
    model(n, parts)
exec((pathlib.Path(__file__).parent / "christmas_models.py").read_text(encoding="utf-8"))
rot = {"north": 0, "east": 90, "south": 180, "west": 270}
for n in list(wall) + list(solid):
    dump(A / f"blockstates/{n}.json", {"variants": {f"facing={f}": {"model": f"wolfwalkers:block/{n}", **({"y": y} if y else {})} for f, y in rot.items()}})
for n in solid:
    dump(A / f"models/item/{n}.json", {"parent": f"wolfwalkers:block/{n}"})
table = [{"when": {"facing": f}, "apply": {"model": "wolfwalkers:block/rustic_table", **({"y": y} if y else {})}} for f, y in rot.items()]
table += [{"when": {"dish": str(i)}, "apply": {"model": f"wolfwalkers:block/dish_{i}"}} for i in range(1, 9)]
dump(A / "blockstates/rustic_table.json", {"multipart": table})
dump(A / "models/block/thatch.json", {"parent": "minecraft:block/cube_column", "textures": {"end": "wolfwalkers:block/thatch_top", "side": "wolfwalkers:block/thatch_side"}})
dump(A / "models/item/thatch.json", {"parent": "wolfwalkers:block/thatch"})
m = "wolfwalkers:block/thatch"
dump(A / "blockstates/thatch.json", {"variants": {"axis=y": {"model": m}, "axis=x": {"model": m, "x": 90, "y": 90}, "axis=z": {"model": m, "x": 90}}})
for n in foods:
    dump(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"wolfwalkers:item/{n}"}})
blocks = list(wall) + list(solid) + ["thatch"]
for n in blocks:
    dump(D / f"loot_tables/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"wolfwalkers:{n}"}],
         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# ------------------------------------------------------------ recetas (sin nada fermentado)
def ing(i):
    return {"item": i if ":" in i else "minecraft:" + i}

def shapeless(name, items, count=1):
    dump(D / f"recipes/{name}.json", {"type": "minecraft:crafting_shapeless", "ingredients": [ing(i) for i in items], "result": {"item": "wolfwalkers:" + name, "count": count}})

def shaped(name, pattern, key, count=1):
    dump(D / f"recipes/{name}.json", {"type": "minecraft:crafting_shaped", "pattern": pattern, "key": {k: ing(v) for k, v in key.items()}, "result": {"item": "wolfwalkers:" + name, "count": count}})

ww = "wolfwalkers:"
shaped("rustic_chair", ["S ", "SS", "TT"], {"S": "spruce_slab", "T": "stick"}, 2)
for figure, extra in [("mary", "blue_wool"), ("joseph", "brown_wool"), ("child", "wheat"), ("ox", "leather"),
                      ("donkey", "gray_wool"), ("sheep", "white_wool")]:
    shapeless("nativity_" + figure, ["spruce_planks", "stick", extra])
shaped("nativity_star", [" S ", "SSS", " S "], {"S": "stick"})
shapeless("holly_bough", ["oak_leaves", "sweet_berries"], 3)
shapeless("ivy_garland", ["vine", "vine"], 3)
shapeless("laurel_bough", ["birch_leaves", "stick"], 3)
shapeless("door_wreath", [ww + "holly_bough", ww + "ivy_garland", ww + "laurel_bough"])
shaped("straw_cross", [" W ", "WWW", " W "], {"W": "wheat"}, 2)
shapeless("christmas_candle", ["honeycomb", "string"], 2)
shaped("iron_candelabrum", ["CCC", "III", " I "], {"C": ww + "christmas_candle", "I": "iron_ingot"})
shaped("crib", ["PWP", "PPP"], {"P": "spruce_planks", "W": "wheat"})
shapeless("wooden_wren", ["stick", "oak_planks", "feather"])
shaped("rustic_table", ["SSS", "T T", "T T"], {"S": "spruce_slab", "T": "stick"})
shaped("rustic_bench", ["SSS", "T T"], {"S": "spruce_slab", "T": "stick"}, 2)
shapeless("yule_log", ["oak_log", ww + "holly_bough", "coal"])
shaped("celtic_stone", ["M", "M", "M"], {"M": "mossy_cobblestone"})
shaped("thatch", ["WW", "WW"], {"W": "wheat"}, 2)
shapeless("oat_bread", ["wheat", "wheat", "wheat_seeds"])
shapeless("barley_bread", ["wheat", "wheat", "beetroot_seeds"])
shapeless("roast_goose", ["cooked_chicken", "cooked_chicken", "apple"])
shapeless("meat_pie", ["wheat", "wheat", "cooked_beef", "egg"])
shapeless("dried_fruit", ["apple", "sweet_berries", "sweet_berries"], 3)

# ------------------------------------------------------------ idiomas
names = {  # id: (en, es)
    "holly_bough": ("Holly Bough", "Rama de acebo"), "ivy_garland": ("Ivy Garland", "Guirnalda de hiedra"),
    "laurel_bough": ("Laurel Bough", "Rama de laurel"), "door_wreath": ("Door Wreath", "Corona de puerta"),
    "straw_cross": ("Straw Cross", "Cruz de paja"), "christmas_candle": ("Window Candle", "Vela de ventana"),
    "iron_candelabrum": ("Iron Candelabrum", "Candelabro de hierro"), "crib": ("Wooden Crib", "Pesebre artesanal"),
    "wooden_wren": ("Carved Wren", "Reyezuelo de madera"), "rustic_table": ("Rustic Table", "Mesa rústica"),
    "rustic_bench": ("Rustic Bench", "Banco rústico"), "yule_log": ("Hearth Log", "Leño de Navidad"),
    "celtic_stone": ("Ancient Carved Stone", "Antigua piedra celta"), "thatch": ("Thatch", "Paja de techar"),
    "oat_bread": ("Oat Bread", "Pan de avena"), "barley_bread": ("Barley Bread", "Pan de cebada"),
    "roast_goose": ("Roast Goose", "Ganso asado"), "meat_pie": ("Meat Pie", "Pastel de carne"),
    "walnut": ("Walnut", "Nuez"), "hazelnut": ("Hazelnut", "Avellana"), "dried_fruit": ("Dried Fruit", "Frutas secas"),
    "cabbage": ("Cabbage", "Col"), "turnip": ("Turnip", "Nabo"), "rustic_chair": ("Rustic Chair", "Silla rústica"),
    "nativity_mary": ("Nativity: Mary", "Pesebre: María"), "nativity_joseph": ("Nativity: Joseph", "Pesebre: José"),
    "nativity_child": ("Nativity: Child in the Manger", "Pesebre: Niño en el pesebre"), "nativity_ox": ("Nativity: Ox", "Pesebre: buey"),
    "nativity_donkey": ("Nativity: Donkey", "Pesebre: burro"), "nativity_sheep": ("Nativity: Sheep", "Pesebre: oveja"),
    "nativity_star": ("Nativity Star", "Estrella del pesebre")}
text = {
    "christmas.wolfwalkers.gift": ("A gift for a gift. Happy Christmas!", "Un regalo por otro. ¡Feliz Navidad!"),
    "christmas.wolfwalkers.tale.0": ("Leave the latch up tonight. No one should be turned from the door at Christmas.", "Deja la aldaba sin echar esta noche. En Navidad no se le cierra la puerta a nadie."),
    "christmas.wolfwalkers.tale.1": ("The Sídhe move house in winter. If a wind crosses your path, step aside and wish it well.", "Los Sídhe mudan de casa en invierno. Si un viento cruza tu camino, hazte a un lado y deséale bien."),
    "christmas.wolfwalkers.tale.2": ("My grandmother said the old stones remember every name spoken beside them.", "Mi abuela decía que las piedras antiguas recuerdan cada nombre dicho junto a ellas."),
    "christmas.wolfwalkers.tale.3": ("The Aos Sí live under the green mounds. We do not cut the thorn that grows there.", "Los Aos Sí viven bajo los montículos verdes. No cortamos el espino que crece allí."),
    "christmas.wolfwalkers.tale.4": ("Some say a wolf in the winter wood is a neighbour asleep in her own bed.", "Dicen que un lobo en el bosque de invierno puede ser una vecina dormida en su cama."),
    "christmas.wolfwalkers.mumming.0": ("Room, room, good people! Give us room to play!", "¡Sitio, sitio, buena gente! ¡Dejad sitio para la función!"),
    "christmas.wolfwalkers.mumming.1": ("Here come I, Saint Patrick, with my staff in hand.", "Aquí llego yo, San Patricio, con el báculo en la mano."),
    "christmas.wolfwalkers.mumming.2": ("And here the bold Black Knight! Stand and fight!", "¡Y aquí el fiero Caballero Negro! ¡En guardia!"),
    "christmas.wolfwalkers.mumming.3": ("Alas, he falls! Is there a doctor in the house?", "¡Ay, ha caído! ¿Hay un médico en la casa?"),
    "christmas.wolfwalkers.mumming.4": ("I am the doctor. A spoon of porridge and up he gets!", "Yo soy el médico. ¡Una cucharada de gachas y en pie!"),
    "christmas.wolfwalkers.mumming.5": ("Our play is done. God bless this house and all in it!", "Se acabó la función. ¡Dios bendiga esta casa y a quien está en ella!"),
    "christmas.wolfwalkers.wren.0": ("The wren, the wren, the king of all birds!", "¡El reyezuelo, el reyezuelo, rey de todas las aves!"),
    "christmas.wolfwalkers.wren.1": ("We carry him on the holly, as on Saint Stephen's Day.", "Lo llevamos sobre el acebo, como en San Esteban."),
    "christmas.wolfwalkers.wren.2": ("Ours is carved of wood, so the living one may sing.", "El nuestro es de madera, para que el vivo siga cantando.")}
subs = {"carol_harp": ("Harp carol", "Villancico al arpa"), "carol_fiddle": ("Fiddle carol", "Villancico al violín"),
        "carol_flute": ("Flute carol", "Villancico a la flauta"), "church_bells": ("Church bells", "Campanas de iglesia"),
        "hearth_chatter": ("Talk by the fire", "Charla junto al fuego")}
for f in sorted((A / "lang").glob("*.json")):
    raw = f.read_text(encoding="utf-8"); i = 0 if f.stem.startswith("en_") else 1
    new = {("block" if n in blocks else "item") + ".wolfwalkers." + n: v[i] for n, v in names.items()}
    new.update({k: v[i] for k, v in text.items()})
    new.update({"subtitles.wolfwalkers.christmas." + k: v[i] for k, v in subs.items()})
    old = json.loads(raw)
    new = {k: v for k, v in new.items() if k not in old}          # idempotente: no toca lo que ya existe
    if new:
        extra = json.dumps(new, ensure_ascii=False, separators=(",", ":"))[1:-1]
        f.write_text(raw.rstrip()[:-1].rstrip() + ",\n" + extra + "}\n", encoding="utf-8")

# ------------------------------------------------------------ música original sintetizada (mono)
SR = 32000
def tone(kind, midi, dur):
    f = 440 * 2 ** ((midi - 69) / 12); n = int(SR * dur); t = np.arange(n) / SR
    env = np.minimum(1, t * 25) * np.minimum(1, (dur - t) * 12)
    if kind == "harp":
        x = sum(np.sin(2 * np.pi * f * k * t) * np.exp(-t * (2 + k)) / k ** 1.5 for k in range(1, 7))
        return x * np.minimum(1, t * 200)
    if kind == "fiddle":
        ph = 2 * np.pi * f * t + 0.6 * np.sin(2 * np.pi * 5.5 * t) * np.minimum(1, t * 3)
        return sum(np.sin(k * ph) / k for k in range(1, 9)) * env * 0.6
    if kind == "flute":
        breath = np.random.default_rng(midi).normal(0, 0.02, n)
        return (np.sin(2 * np.pi * f * t) + 0.2 * np.sin(4 * np.pi * f * t) + breath) * env
    return sum(a * np.sin(2 * np.pi * f * r * t) * np.exp(-t * d) for r, a, d in [(0.5, .4, .6), (1, 1, 1), (2.4, .5, 2), (3.9, .3, 3.5)])

def write(name, x):
    x = (x / np.abs(x).max() * 0.6 * 32767).astype(np.int16)
    out = A / f"sounds/christmas/{name}.ogg"; out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav") as tmp:
        with wave.open(tmp.name, "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(x.tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp.name, "-c:a", "libvorbis", "-q:a", "3", str(out)], check=True)

def tune(kind, notes, beat):
    total = int(SR * (sum(d for _, d in notes) * beat + 2)); mix = np.zeros(total); pos = 0
    for midi, d in notes:
        x = tone(kind, midi, d * beat + (1.2 if kind == "harp" else 0))
        mix[pos:pos + len(x)] += x[:total - pos]; pos += int(SR * d * beat)
    return mix

# melodías propias en compás de 6/8, modo dórico / mixolidio
a = [(62,2),(65,1),(69,2),(67,1),(65,2),(64,1),(62,3),(65,2),(67,1),(69,2),(72,1),(71,2),(67,1),(69,3)]
b = [(74,2),(72,1),(69,2),(71,1),(72,2),(69,1),(67,3),(65,2),(64,1),(62,2),(65,1),(64,2),(60,1),(62,3)]
write("carol_harp", tune("harp", a + b, 0.28))
write("carol_fiddle", tune("fiddle", b + a + [(62,3)], 0.2))
write("carol_flute", tune("flute", [(n + 12, d) for n, d in a] + [(74,6)], 0.26))
bells = np.zeros(SR * 9)
for i, midi in enumerate([72, 67, 69, 64] * 2):
    x = tone("bell", midi, 3.0); s = int(SR * i * 0.75); bells[s:s + len(x)] += x[:len(bells) - s]
write("church_bells", bells)

sj = json.loads((A / "sounds.json").read_text(encoding="utf-8"))
for n in subs:
    if n == "hearth_chatter":
        sounds = [{"name": "minecraft:entity.villager.ambient", "type": "event"}, {"name": "minecraft:block.campfire.crackle", "type": "event"}]
    else:
        sounds = [f"wolfwalkers:christmas/{n}"]
    sj["christmas." + n] = {"subtitle": f"subtitles.wolfwalkers.christmas.{n}", "sounds": sounds}
dump(A / "sounds.json", sj)
dump(D / "tags/worldgen/biome/has_structure/irish_cottage.json", {"replace": False, "values": ["minecraft:plains", "minecraft:meadow", "minecraft:snowy_plains"]})
dump(D / "worldgen/structure/irish_cottage.json", {"type": "minecraft:jigsaw", "biomes": "#wolfwalkers:has_structure/irish_cottage",
     "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "beard_thin", "start_pool": "wolfwalkers:cottage/irish_cottage",
     "size": 1, "start_height": {"absolute": 0}, "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 16, "use_expansion_hack": False})
dump(D / "worldgen/structure_set/irish_cottage.json", {"structures": [{"structure": "wolfwalkers:irish_cottage", "weight": 1}],
     "placement": {"type": "minecraft:random_spread", "spacing": 30, "separation": 10, "salt": 165112250, "frequency": 0.35,
                   "exclusion_zone": {"other_set": "minecraft:villages", "chunk_count": 3}}})
dump(D / "worldgen/template_pool/cottage/irish_cottage.json", {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
     "element_type": "minecraft:single_pool_element", "location": "wolfwalkers:cottage/irish_cottage", "processors": "minecraft:empty", "projection": "rigid"}}]})

# ------------------------------------------------------------ casa rural con techo de paja
import structlib
p = structlib.Piece(11, 9, 9)
p.fill(0, 0, 0, 10, 8, 8, "air")
p.fill(1, 0, 1, 9, 0, 7, "cobblestone")
p.fill(2, 0, 2, 8, 0, 6, "packed_mud")
p.shell(1, 1, 1, 9, 3, 7, "white_terracotta")
p.fill(2, 1, 2, 8, 3, 6, "air")
for x in (1, 9):
    for z in (1, 7):
        p.fill(x, 1, z, x, 3, z, "stripped_spruce_log")
for step in range(5):                                   # tejado a dos aguas, escalonado
    y = 4 + step
    for z in (step, 8 - step):
        p.fill(0, y, z, 10, y, z, "wolfwalkers:thatch[axis=x]")
    if step < 4:
        for x in (1, 9):
            p.fill(x, y, step + 1, x, y, 7 - step, "white_terracotta")
p.set(5, 1, 1, "spruce_door[facing=south,half=lower,hinge=left,open=false]")
p.set(5, 2, 1, "spruce_door[facing=south,half=upper,hinge=left,open=false]")
for x, z, side in [(3, 1, "x"), (7, 1, "x"), (3, 7, "x"), (7, 7, "x")]:
    p.set(x, 2, z, "glass_pane[east=true,west=true]")
p.fill(9, 1, 3, 9, 8, 5, "cobblestone")                  # chimenea de piedra
p.fill(10, 1, 3, 10, 3, 5, "cobblestone")
p.set(9, 1, 4, "campfire[facing=west,lit=true]")
p.set(9, 2, 4, "air")
p.set(2, 1, 6, "red_bed[facing=west,part=head]"); p.set(3, 1, 6, "red_bed[facing=west,part=foot]")
p.set(4, 1, 4, "wolfwalkers:rustic_table[facing=north]")
p.set(4, 2, 4, "wolfwalkers:christmas_candle[facing=north]")
p.set(4, 1, 5, "wolfwalkers:rustic_bench[facing=north]")
p.set(4, 1, 3, "wolfwalkers:rustic_bench[facing=south]")
p.set(3, 1, 2, "wolfwalkers:rustic_table[facing=north]")
p.set(3, 2, 2, "wolfwalkers:christmas_candle[facing=north]")
(D / "structures/cottage").mkdir(parents=True, exist_ok=True)
p.save(str(D / "structures/cottage/irish_cottage.nbt"))
print("Listo")

exec((pathlib.Path(__file__).parent / "arreglar_figuras.py").read_text(encoding="utf-8"), {"__file__": __file__})
