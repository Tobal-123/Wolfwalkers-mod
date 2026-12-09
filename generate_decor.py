"""Generates the Christmas decoration blocks of the Wolfwalkers mod (v1.6): models, blockstates, item models,
loot tables, recipes, the colour palette texture and the EN/ES language entries.
Run: python3 generate_decor.py   (needs Pillow)

All the models share ONE tiny texture (block/decor_palette.png: 16 flat colours in a 4x4 grid), so there is nothing
to paint by hand: every face of every box just points to a swatch. Edit a model below, run the script again.
Every recipe carries the `wolfwalkers:december` condition, so crafting exists only in December."""
import json, os
from PIL import Image

ROOT = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/wolfwalkers')
DATA = os.path.join(RES, 'data/wolfwalkers')
MOD = 'wolfwalkers'

# ---------------- palette ----------------
PALETTE = ['red', 'dark_red', 'gold', 'blue', 'light_blue', 'green', 'dark_green', 'white',
           'wood', 'dark_wood', 'brown', 'black', 'cream', 'flame', 'orange', 'skin']
RGB = {'red': (200, 40, 45), 'dark_red': (140, 25, 32), 'gold': (236, 190, 60), 'blue': (50, 90, 200),
       'light_blue': (120, 170, 232), 'green': (46, 140, 66), 'dark_green': (24, 92, 48), 'white': (244, 244, 240),
       'wood': (205, 152, 92), 'dark_wood': (122, 80, 46), 'brown': (150, 94, 56), 'black': (36, 36, 42),
       'cream': (246, 232, 192), 'flame': (255, 214, 84), 'orange': (232, 132, 52), 'skin': (238, 192, 152)}

def write_palette():
    img = Image.new('RGB', (16, 16))
    for i, name in enumerate(PALETTE):
        cx, cy = i % 4, i // 4
        for x in range(4):
            for y in range(4):
                img.putpixel((cx * 4 + x, cy * 4 + y), RGB[name])
    path = os.path.join(ASSETS, 'textures/block/decor_palette.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)

def uv(c):
    i = PALETTE.index(c); cx, cy = i % 4, i // 4
    return [cx * 4 + 1, cy * 4 + 1, cx * 4 + 3, cy * 4 + 3]       # the 2x2 centre of the swatch (no mipmap bleeding)

FACES = ['down', 'up', 'north', 'south', 'west', 'east']

def box(a, b, color, **over):
    faces = {}
    for f in FACES:
        c = over.get(f, color)
        if c is not None: faces[f] = {'uv': uv(c), 'texture': '#p'}
    return {'from': [float(v) for v in a], 'to': [float(v) for v in b], 'faces': faces}

def ball(x, y, z, s, c):
    """A rounded cube made of three overlapping boxes."""
    return [box((x + 1, y, z + 1), (x + s - 1, y + s, z + s - 1), c),
            box((x, y + 1, z + 1), (x + s, y + s - 1, z + s - 1), c),
            box((x + 1, y + 1, z), (x + s - 1, y + s - 1, z + s), c)]

def cap(x, y, z, s, c='gold'):
    return box((x + s / 2 - 1, y + s, z + s / 2 - 1), (x + s / 2 + 1, y + s + 1, z + s / 2 + 1), c)

# ---------------- models (16-unit coordinates; every model looks NORTH, the blockstate turns it) ----------------
def bauble_standing(c):
    accent = 'red' if c == 'gold' else 'gold'
    els = ball(2, 0, 2, 6, c) + [cap(2, 0, 2, 6)] + ball(8, 0, 4, 5, c) + [cap(8, 0, 4, 5)] \
        + ball(5, 0, 9, 4, accent) + [cap(5, 0, 9, 4, 'dark_wood' if accent == 'gold' else 'gold')]
    els.append(box((3.5, 3, 1.9), (4.5, 4, 2.0), 'white'))
    return els

def bauble_hanging(c):
    els = ball(4, 1, 4, 8, c) + [cap(4, 1, 4, 8), box((7.75, 10, 7.75), (8.25, 16, 8.25), 'gold')]
    els.append(box((5.5, 5.5, 3.9), (6.5, 6.5, 4.0), 'white'))
    return els

def candles():
    els = [box((2, 0, 2), (14, 1, 14), 'dark_green'),
           box((1, 0, 1), (15, 2, 4), 'green'), box((1, 0, 12), (15, 2, 15), 'green'),
           box((1, 0, 4), (4, 2, 12), 'dark_green'), box((12, 0, 4), (15, 2, 12), 'dark_green')]
    for (x, z) in [(2, 2), (13, 3), (3, 13), (12, 12), (8, 1.5)]:
        els.append(box((x, 2, z), (x + 1, 2.8, z + 1), 'red'))
    els.append(box((6, 0, 0.5), (10, 3, 1), 'red'))                                     # ribbon
    for (x, z, h) in [(7, 7, 8), (4.5, 5, 6), (9.5, 9.5, 5)]:                           # three candles + flames
        w = 2
        els.append(box((x, 1, z), (x + w, h, z + w), 'cream'))
        els.append(box((x + 0.5, h, z + 0.5), (x + 1.5, h + 1.5, z + 1.5), 'flame', down=None))
    return els

def horse():
    wood, dark = 'wood', 'dark_wood'
    els = [box((3, 0, 2), (6, 1, 14), dark), box((10, 0, 2), (13, 1, 14), dark),        # rockers
           box((3, 1, 2), (6, 2, 4), dark), box((3, 1, 12), (6, 2, 14), dark),
           box((10, 1, 2), (13, 2, 4), dark), box((10, 1, 12), (13, 2, 14), dark)]
    for (x, z) in [(4, 4.5), (10.5, 4.5), (4, 10.5), (10.5, 10.5)]:                     # legs
        els.append(box((x, 2, z), (x + 1.5, 5, z + 1.5), dark))
    els += [box((4, 5, 4), (12, 9, 13), wood),                                           # body
            box((6, 9, 6.5), (10, 9.8, 10.5), 'red'),                                    # saddle
            box((6, 9, 3.5), (10, 13, 5.5), wood),                                       # neck
            box((6, 12, 1), (10, 15, 4.5), wood),                                        # head
            box((6.5, 11, 0), (9.5, 13, 1), 'white'),                                    # snout
            box((6, 15, 3), (7, 16, 4), dark), box((9, 15, 3), (10, 16, 4), dark),       # ears
            box((7.5, 13, 4.5), (8.5, 15.5, 5.5), dark),                                 # mane
            box((7.5, 6, 13), (8.5, 9, 14.5), dark),                                     # tail
            box((5.9, 13, 1.8), (6.0, 14, 2.8), 'black'), box((10.0, 13, 1.8), (10.1, 14, 2.8), 'black')]
    return els

def train():
    els = [box((4, 1, 1), (12, 3, 15), 'red')]
    for x0 in (3, 12):                                                                   # wheels
        for z in (2.5, 6.5, 10.5):
            els.append(box((x0, 0, z), (x0 + 1, 2.5, z + 3), 'black'))
    els += [box((5, 3, 1), (11, 8, 8), 'blue'),                                          # boiler
            box((7, 5, 0.5), (9, 7, 1), 'gold'),                                         # lamp
            box((7, 8, 2.5), (9, 11, 4.5), 'black'), box((6.5, 11, 2), (9.5, 12, 5), 'gold'),   # chimney
            box((4.5, 3, 8), (11.5, 11, 11), 'blue'), box((4, 11, 7.5), (12, 12, 11.5), 'red'),   # cabin
            box((5, 3, 11.5), (11, 6, 15), 'dark_wood'), box((6, 6, 12), (10, 7, 14.5), 'black')]  # coal car
    return els

def toy_blocks():
    els = [box((2, 0, 3), (8, 6, 9), 'red'), box((8, 0, 8), (14, 6, 14), 'blue'), box((3, 6, 4), (7, 10, 8), 'gold')]
    for (x, y, z) in [(4, 2, 2.9), (10, 2, 7.9), (4, 7, 3.9)]:
        els.append(box((x, y, z), (x + 2, y + 2, z + 0.1), 'white'))
    return els

def nutcracker():
    els = [box((4, 0, 4), (12, 1, 12), 'dark_wood')]
    for (x0, x1) in [(5, 7.5), (8.5, 11)]:
        els.append(box((x0, 1, 5.5), (x1, 2.5, 9), 'black'))                             # boots
        els.append(box((x0 + 0.2, 2.5, 6), (x1 - 0.2, 5.5, 8.5), 'white'))               # legs
    els += [box((4.5, 5.5, 5), (11.5, 10, 9.5), 'red'),                                  # coat
            box((4.4, 5.5, 4.9), (11.6, 6.5, 9.6), 'black'),                             # belt
            box((7.5, 7.5, 4.9), (8.5, 8.5, 5.0), 'gold'), box((7.5, 9, 4.9), (8.5, 10, 5.0), 'gold'),
            box((3, 6, 6), (4.5, 10, 8.5), 'red'), box((11.5, 6, 6), (13, 10, 8.5), 'red'),
            box((3, 5, 6), (4.5, 6, 8.5), 'white'), box((11.5, 5, 6), (13, 6, 8.5), 'white'),
            box((5.5, 10, 5.5), (10.5, 13, 9), 'skin'),                                  # head
            box((6.3, 11.5, 5.4), (7.3, 12.3, 5.5), 'black'), box((8.7, 11.5, 5.4), (9.7, 12.3, 5.5), 'black'),
            box((6, 10.2, 5.4), (10, 10.9, 5.5), 'white'),                               # the teeth
            box((5, 13, 5), (11, 15.5, 9.5), 'black'),                                   # tall hat
            box((4.9, 13, 4.9), (11.1, 13.8, 9.6), 'gold'),
            box((7.5, 15.5, 6.5), (8.5, 16, 7.5), 'red')]
    return els

def stocking(body, trim):
    return [box((5.5, 11, 13.5), (10.5, 13, 15.5), 'white'),                             # cuff
            box((6, 7, 14), (10, 11, 15.2), body),                                       # leg
            box((6, 3, 14), (12, 7, 15.2), body),                                        # foot
            box((10.5, 3, 13.9), (12, 5, 15.3), trim), box((6, 3, 13.9), (7.5, 5, 15.3), trim),
            box((7.5, 13, 15), (8.5, 14.5, 16), 'gold')]                                 # hook

def garland():
    segs = [(0, 3, 12, 'green'), (3, 6, 10, 'dark_green'), (6, 10, 8.5, 'green'), (10, 13, 10, 'dark_green'), (13, 16, 12, 'green')]
    els = [box((a, y, 13), (b, y + 4, 16), c) for (a, b, y, c) in segs]
    lights = [(1, 13.5, 'gold'), (4, 11.5, 'red'), (7.5, 10, 'blue'), (11, 11.5, 'gold'), (14, 13.5, 'red')]
    for (x, y, c) in lights:
        els.append(box((x, y, 12.7), (x + 1, y + 1, 13), c))
    for (x, y) in [(2.2, 12.2), (5.6, 10.4), (9.4, 9.0), (12.4, 10.6)]:
        els.append(box((x, y, 12.8), (x + 0.8, y + 0.8, 13), 'red'))
    return els

def loaf(slices):
    x1 = 2 + 3 * slices
    els = [box((1, 0, 2), (15, 1, 14), 'white'),                                          # plate
           box((2, 1, 4), (x1, 5.5, 12), 'brown'),                                        # crumb
           box((2, 5.5, 4.5), (x1, 6.3, 11.5), 'dark_wood')]                              # crust
    fruit = [(3, 5, 'red'), (4.5, 8, 'green'), (6, 10, 'gold'), (7.5, 6, 'orange'), (9, 9, 'red'),
             (10.5, 5.5, 'green'), (12, 8.5, 'gold'), (13, 10.5, 'red'), (5.5, 7, 'orange'), (11.5, 7, 'orange')]
    for (x, z, c) in fruit:
        if x + 1 <= x1: els.append(box((x, 6.3, z), (x + 1, 6.9, z + 1), c))               # candied fruit on top
    if slices < 4:                                                                        # the cut face shows the fruit
        for (y, z, c) in [(2, 5, 'red'), (3.5, 7.5, 'green'), (2, 9.5, 'gold'), (4, 10.5, 'orange'), (2.5, 6.5, 'dark_red')]:
            els.append(box((x1, y, z), (x1 + 0.1, y + 1, z + 1), c))
    return els

# ---------------- block table ----------------
# kind: floor (facing) | wall (facing, wall behind) | bauble (hanging) | loaf (slices)
BLOCKS = [
    dict(id='christmas_bauble_red', kind='bauble', color='red', en='Red Christmas Bauble', es='Esfera Navideña Roja'),
    dict(id='christmas_bauble_gold', kind='bauble', color='gold', en='Gold Christmas Bauble', es='Esfera Navideña Dorada'),
    dict(id='christmas_bauble_blue', kind='bauble', color='blue', en='Blue Christmas Bauble', es='Esfera Navideña Azul'),
    dict(id='christmas_candles', kind='floor', model=candles, en='Christmas Candles', es='Velas Navideñas'),
    dict(id='wooden_horse', kind='floor', model=horse, en='Wooden Rocking Horse', es='Caballito de Madera'),
    dict(id='wooden_train', kind='floor', model=train, en='Wooden Toy Train', es='Tren de Madera'),
    dict(id='wooden_blocks', kind='floor', model=toy_blocks, en='Wooden Toy Blocks', es='Cubos de Madera'),
    dict(id='nutcracker', kind='floor', model=nutcracker, en='Nutcracker', es='Cascanueces'),
    dict(id='stocking_red', kind='wall', model=lambda: stocking('red', 'dark_green'), en='Red Christmas Stocking', es='Calcetín Navideño Rojo'),
    dict(id='stocking_green', kind='wall', model=lambda: stocking('green', 'red'), en='Green Christmas Stocking', es='Calcetín Navideño Verde'),
    dict(id='christmas_garland', kind='wall', model=garland, en='Christmas Garland', es='Guirnalda Navideña'),
    dict(id='pan_de_pascua', kind='loaf', en='Pan de Pascua (Christmas Fruitcake)', es='Pan de Pascua'),
]

def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False); f.write('\n')

def model_json(elements):
    for e in elements:
        for v in e['from'] + e['to']: assert -16 <= v <= 32, e
        assert all(a < b for a, b in zip(e['from'], e['to'])), e
    return {'parent': 'minecraft:block/block',
            'textures': {'p': MOD + ':block/decor_palette', 'particle': MOD + ':block/decor_palette'},
            'elements': elements}

def facing_variants(model):
    return {'facing=' + d: ({'model': model, 'y': y} if y else {'model': model})
            for d, y in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]}

def write_blocks():
    for b in BLOCKS:
        n = b['id']; item_parent = MOD + ':block/' + n
        if b['kind'] == 'bauble':
            wj(f'{ASSETS}/models/block/{n}.json', model_json(bauble_standing(b['color'])))
            wj(f'{ASSETS}/models/block/{n}_hanging.json', model_json(bauble_hanging(b['color'])))
            wj(f'{ASSETS}/blockstates/{n}.json', {'variants': {
                'hanging=false': {'model': f'{MOD}:block/{n}'}, 'hanging=true': {'model': f'{MOD}:block/{n}_hanging'}}})
        elif b['kind'] == 'loaf':
            variants = {}
            for s in (1, 2, 3, 4):
                wj(f'{ASSETS}/models/block/{n}_{s}.json', model_json(loaf(s)))
                variants[f'slices={s}'] = {'model': f'{MOD}:block/{n}_{s}'}
            wj(f'{ASSETS}/blockstates/{n}.json', {'variants': variants})
            item_parent = f'{MOD}:block/{n}_4'
        else:
            wj(f'{ASSETS}/models/block/{n}.json', model_json(b['model']()))
            wj(f'{ASSETS}/blockstates/{n}.json', {'variants': facing_variants(f'{MOD}:block/{n}')})
        wj(f'{ASSETS}/models/item/{n}.json', {'parent': item_parent})
        conds = [{'condition': 'minecraft:survives_explosion'}]
        if b['kind'] == 'loaf':   # a nibbled loaf is not worth a whole loaf
            conds.append({'condition': 'minecraft:block_state_property', 'block': f'{MOD}:{n}', 'properties': {'slices': '4'}})
        wj(f'{DATA}/loot_tables/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{
            'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{n}'}], 'conditions': conds}]})

# ---------------- recipes (December only) ----------------
DEC = [{'type': MOD + ':december'}]

def item(i): return {'item': i}
def tag(t): return {'tag': t}
def shapeless(ings, result, count=1):
    return {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ings,
            'result': {'item': f'{MOD}:{result}', 'count': count}}
def shaped(pattern, key, result, count=1):
    return {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern, 'key': key,
            'result': {'item': f'{MOD}:{result}', 'count': count}}

M = lambda n: 'minecraft:' + n
RECIPES = {
    'christmas_bauble_red': shapeless([item(M('glass')), item(M('red_dye')), item(M('gold_nugget'))], 'christmas_bauble_red', 4),
    'christmas_bauble_gold': shapeless([item(M('glass')), item(M('yellow_dye')), item(M('gold_nugget'))], 'christmas_bauble_gold', 4),
    'christmas_bauble_blue': shapeless([item(M('glass')), item(M('blue_dye')), item(M('gold_nugget'))], 'christmas_bauble_blue', 4),
    'christmas_candles': shapeless([item(M('red_candle')), item(M('candle')), item(M('spruce_leaves')), item(M('sweet_berries'))], 'christmas_candles'),
    'wooden_horse': shaped([' P ', 'PPP', 'S S'], {'P': tag('minecraft:planks'), 'S': item(M('stick'))}, 'wooden_horse'),
    'wooden_train': shaped([' C ', 'PPP', 'N N'], {'C': item(M('coal')), 'P': tag('minecraft:planks'), 'N': item(M('iron_nugget'))}, 'wooden_train'),
    'wooden_blocks': shapeless([tag('minecraft:planks'), tag('minecraft:planks'), item(M('red_dye')), item(M('blue_dye')), item(M('yellow_dye'))], 'wooden_blocks', 2),
    'nutcracker': shaped([' K ', 'RPR', ' S '], {'K': item(M('black_wool')), 'R': item(M('red_wool')),
                                                  'P': tag('minecraft:planks'), 'S': item(M('stick'))}, 'nutcracker'),
    'stocking_red': shaped(['W ', 'R ', 'RR'], {'W': item(M('white_wool')), 'R': item(M('red_wool'))}, 'stocking_red', 2),
    'stocking_green': shaped(['W ', 'G ', 'GG'], {'W': item(M('white_wool')), 'G': item(M('green_wool'))}, 'stocking_green', 2),
    'christmas_garland': shaped(['LLL', 'BGB'], {'L': item(M('spruce_leaves')), 'B': item(M('sweet_berries')),
                                                  'G': item(M('glowstone_dust'))}, 'christmas_garland', 2),
    'pan_de_pascua': shapeless([item(M('wheat'))] * 3 + [item(M('sugar')), item(M('honey_bottle')),
                                item(M('sweet_berries')), item(M('cocoa_beans'))], 'pan_de_pascua'),
}

def write_recipes():
    for name, r in RECIPES.items():
        r = dict(r); r['forge:conditions'] = DEC; r['conditions'] = DEC     # the key differs between Forge builds; unknown keys are ignored
        wj(f'{DATA}/recipes/{name}.json', r)
    for name in ('candy_cane', 'gingerbread_wolf'):                         # v1.5 recipes: December only as well
        path = f'{DATA}/recipes/{name}.json'
        with open(path, encoding='utf-8') as f: r = json.load(f)
        r['forge:conditions'] = DEC; r['conditions'] = DEC
        wj(path, r)

# ---------------- language ----------------
def write_lang():
    for code, field in (('en_us', 'en'), ('es_es', 'es')):
        path = f'{ASSETS}/lang/{code}.json'
        with open(path, encoding='utf-8') as f: lang = json.load(f)
        for b in BLOCKS: lang[f'block.{MOD}.{b["id"]}'] = b[field]
        wj(path, lang)

write_palette(); write_blocks(); write_recipes(); write_lang()
print('decoration assets written:', len(BLOCKS), 'blocks,', len(RECIPES), 'recipes')
