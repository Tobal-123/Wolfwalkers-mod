"""Generates the Cave Village (underground adobe village): templates (.nbt) and worldgen JSON.
Everything is made of ADOBE: adobe bricks (mud_bricks) and compacted adobe (packed_mud).
Run: python3 generate_cave_village.py   (no extra libraries needed)
Every piece carves its own room (air inside) and wraps it in an adobe shell, so it works inside solid rock."""
import gzip, os, random, struct, json

ROOT = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(ROOT, "src/main/resources/data/wolfwalkers/structures/cave_village")
DATA = os.path.join(ROOT, "src/main/resources/data/wolfwalkers")
os.makedirs(OUT, exist_ok=True)

TYPE = {'byte': 1, 'short': 2, 'int': 3, 'long': 4, 'float': 5, 'double': 6, 'string': 8, 'list': 9, 'compound': 10}
def _s(s): b = s.encode('utf-8'); return struct.pack('>H', len(b)) + b
def _p(t, v):
    if t == 'byte': return struct.pack('>b', v)
    if t == 'short': return struct.pack('>h', v)
    if t == 'float': return struct.pack('>f', v)
    if t == 'int': return struct.pack('>i', v)
    if t == 'double': return struct.pack('>d', v)
    if t == 'string': return _s(v)
    if t == 'list':
        et, items = v; out = struct.pack('>bi', TYPE[et], len(items))
        for it in items: out += _p(et, it)
        return out
    if t == 'compound':
        out = b''
        for k, (tt, vv) in v.items(): out += bytes([TYPE[tt]]) + _s(k) + _p(tt, vv)
        return out + b'\x00'
    raise ValueError(t)

class Tpl:
    def __init__(self, w, h, d): self.size = (w, h, d); self.b = {}; self.nbt = {}; self.ents = []
    def set(self, x, y, z, name, nbt=None, **props):
        w, h, d = self.size
        assert 0 <= x < w and 0 <= y < h and 0 <= z < d, (name, x, y, z, self.size)
        self.b[(x, y, z)] = (name, tuple(sorted((k, str(v).lower() if isinstance(v, bool) else str(v)) for k, v in props.items())))
        if nbt: self.nbt[(x, y, z)] = nbt
    def entity(self, x, y, z, nbt): self.ents.append(((x + 0.5, float(y), z + 0.5), (x, y, z), nbt))
    def save(self, name):
        palette, index, blocks = [], {}, []
        for pos, key in sorted(self.b.items()):
            if key not in index: index[key] = len(palette); palette.append(key)
            e = {'pos': ('list', ('int', list(pos))), 'state': ('int', index[key])}
            if pos in self.nbt: e['nbt'] = ('compound', self.nbt[pos])
            blocks.append(e)
        pal = []
        for n, props in palette:
            c = {'Name': ('string', n)}
            if props: c['Properties'] = ('compound', {k: ('string', v) for k, v in props})
            pal.append(c)
        ents = [{'pos': ('list', ('double', list(p))), 'blockPos': ('list', ('int', list(b))), 'nbt': ('compound', n)} for p, b, n in self.ents]
        root = {'DataVersion': ('int', 3465), 'size': ('list', ('int', list(self.size))), 'palette': ('list', ('compound', pal)),
                'blocks': ('list', ('compound', blocks)), 'entities': ('list', ('compound', ents))}
        data = bytes([10]) + _s('') + _p('compound', root)
        with open(os.path.join(OUT, name + '.nbt'), 'wb') as raw, gzip.GzipFile('', 'wb', 9, raw, mtime=0) as f: f.write(data)

def pick(rnd, items):
    total = sum(w for w, _ in items); r = rnd.random() * total
    for w, v in items:
        r -= w
        if r <= 0: return v
    return items[-1][1]

def jig(name, target, pool, orient):
    return ({'id': ('string', 'minecraft:jigsaw'), 'name': ('string', name), 'target': ('string', target), 'pool': ('string', pool),
             'final_state': ('string', 'minecraft:air'), 'joint': ('string', 'aligned')}, orient)

M = lambda n: 'minecraft:' + n
W = lambda n: 'wolfwalkers:' + n
# ---- ADOBE: adobe bricks and compacted adobe
WALL = [(5, M('mud_bricks')), (4, M('packed_mud'))]
FLOOR = [(5, M('packed_mud')), (3, M('mud_bricks'))]
AIR = M('air')

def room(t, w, h, d, rnd, floor=FLOOR, wall=WALL):
    """Air inside, adobe shell around (floor, walls, ceiling)."""
    for x in range(w):
        for z in range(d):
            for y in range(h):
                edge = x in (0, w - 1) or z in (0, d - 1)
                if y == 0: t.set(x, y, z, pick(rnd, floor))
                elif y == h - 1 or edge: t.set(x, y, z, pick(rnd, wall))
                else: t.set(x, y, z, AIR)

def door(t, cx, orient='north_up'):
    nbt, o = jig('wolfwalkers:house_door', 'minecraft:empty', 'minecraft:empty', orient)
    t.set(cx, 1, 0, M('jigsaw'), nbt=nbt, orientation=o)
    t.set(cx, 2, 0, AIR)
    for dx in (-1, 1):                                       # a frame of adobe bricks around the doorway
        t.set(cx + dx, 1, 0, M('mud_bricks')); t.set(cx + dx, 2, 0, M('mud_bricks'))
    t.set(cx, 3, 0, M('mud_bricks'))

def lantern_ceiling(t, x, y, z): t.set(x, y, z, M('lantern'), hanging=True)

# ---------------------------------------------------------------- houses (role = the villager that lives there)
ROLES = {'forager': 0, 'shaman': 1, 'hunter': 2, 'shepherd': 4, 'hermit': 5}
def furnish(t, role, rnd):
    t.set(1, 1, 6, M('brown_bed'), part='foot', facing='south', occupied=False)
    t.set(1, 1, 7, M('brown_bed'), part='head', facing='south', occupied=False)
    t.set(7, 1, 6, W('straw_bed'))                                       # a bed of straw for the pet wolf
    lantern_ceiling(t, 4, 4, 4)
    for (x, z) in ((2, 1), (6, 7)):
        if rnd.random() < 0.7: t.set(x, 1, z, M('moss_carpet'))
    t.set(rnd.choice([2, 6]), 4, rnd.choice([2, 6]), M('hanging_roots'))
    if role == 'forager':
        t.set(7, 1, 1, M('composter'), level=3); t.set(7, 1, 2, M('barrel'), facing='up', open=False)
        t.set(7, 2, 2, M('potted_red_mushroom')); t.set(1, 1, 1, M('moss_block')); t.set(1, 2, 1, M('azalea'))
    elif role == 'shaman':
        t.set(7, 1, 1, M('brewing_stand')); t.set(7, 1, 2, M('cauldron'))
        t.set(1, 1, 1, M('bookshelf')); t.set(1, 2, 1, M('bookshelf'))
        t.set(1, 3, 1, M('purple_candle'), candles=3, lit=True, waterlogged=False); t.set(3, 1, 3, M('amethyst_block'))
    elif role == 'hunter':
        t.set(7, 1, 1, M('fletching_table')); t.set(7, 1, 2, M('target'))
        t.set(1, 1, 1, M('barrel'), facing='up', open=False); t.set(1, 2, 1, M('lantern'), hanging=False)
    elif role == 'shepherd':
        t.set(7, 1, 1, M('loom'), facing='west'); t.set(7, 1, 2, M('white_wool')); t.set(7, 2, 2, M('white_wool'))
        t.set(1, 1, 1, M('white_carpet')); t.set(2, 1, 1, M('white_carpet'))
    elif role == 'hermit':
        t.set(7, 1, 1, M('cauldron')); t.set(1, 1, 1, M('bookshelf')); t.set(1, 2, 1, M('bookshelf'))
        t.set(1, 3, 1, M('lantern'), hanging=False); t.set(7, 1, 2, M('potted_brown_mushroom'))

def build_house(role, seed):
    rnd = random.Random(seed); t = Tpl(9, 6, 9)
    room(t, 9, 6, 9, rnd)
    door(t, 4)
    furnish(t, role, rnd)
    t.entity(4, 1, 4, {'id': ('string', 'wolfwalkers:wolfwalker'), 'Role': ('int', ROLES[role]), 'PersistenceRequired': ('byte', 1)})
    t.save('house_' + role)

# ---------------------------------------------------------------- the garden: a patch of green inside the adobe
def build_garden():
    rnd = random.Random(404); t = Tpl(11, 7, 11)
    room(t, 11, 7, 11, rnd, floor=[(6, M('moss_block')), (3, M('packed_mud')), (1, M('mud_bricks'))])
    door(t, 5)
    for (x, z) in ((7, 7), (8, 7), (9, 7), (7, 8), (9, 8), (7, 9), (8, 9), (9, 9)):       # a rim of adobe bricks around the pool
        t.set(x, 1, z, M('mud_bricks'))
    t.set(8, 0, 8, M('water'), level=0)                       # the pond
    for (x, z) in ((2, 2), (3, 3), (2, 5), (4, 7), (6, 2), (7, 4), (3, 8)):
        name = rnd.choice(['azalea', 'flowering_azalea', 'azalea', 'flowering_azalea', 'moss_carpet'])
        t.set(x, 1, z, M(name))
    for (x, z) in ((4, 2), (5, 5), (2, 7), (8, 3)): t.set(x, 5, z, M('spore_blossom'))
    for (x, z) in ((3, 5), (6, 6), (8, 2)): t.set(x, 5, z, M('hanging_roots'))
    for (x, z) in ((2, 2), (8, 8), (2, 8), (8, 2)): lantern_ceiling(t, x, 5, z)
    t.set(2, 1, 8, M('mud_brick_slab'), type='bottom'); t.set(3, 1, 8, M('mud_brick_slab'), type='bottom')       # a bench
    t.save('garden')

# ---------------------------------------------------------------- the rest den: straw beds for the wolves
def build_den():
    rnd = random.Random(505); t = Tpl(11, 6, 9)
    room(t, 11, 6, 9, rnd)
    door(t, 5)
    for (x, z) in ((1, 2), (1, 4), (1, 6), (9, 2), (9, 4), (9, 6), (3, 7), (7, 7)): t.set(x, 1, z, W('straw_bed'))
    t.set(5, 1, 4, M('campfire'), lit=True, facing='north', signal_fire=False, waterlogged=False)
    lantern_ceiling(t, 3, 4, 3); lantern_ceiling(t, 7, 4, 3)
    for (x, z) in ((3, 4), (7, 4), (5, 6), (4, 2), (6, 2)): t.set(x, 1, z, M('moss_carpet'))
    t.set(5, 4, 4, M('hanging_roots'))
    for (x, z) in ((2, 3), (8, 5)):
        t.entity(x, 1, z, {'id': ('string', 'minecraft:wolf'), 'PersistenceRequired': ('byte', 1)})
    t.save('den')

# ---------------------------------------------------------------- the plaza: the meeting place with the Mother Wolf
def build_plaza():
    rnd = random.Random(9090); S, H, c = 21, 8, 10; t = Tpl(S, H, S)
    def interior(dx, dz): return max(abs(dx), abs(dz)) <= 8 and abs(dx) + abs(dz) <= 12
    def shell(dx, dz): return max(abs(dx), abs(dz)) <= 9 and abs(dx) + abs(dz) <= 13
    for x in range(S):
        for z in range(S):
            dx, dz = x - c, z - c
            if not shell(dx, dz): continue
            t.set(x, 0, z, pick(rnd, FLOOR))
            if interior(dx, dz):
                for y in range(1, H - 1): t.set(x, y, z, AIR)
                t.set(x, H - 1, z, pick(rnd, WALL))
            else:
                for y in range(1, H): t.set(x, y, z, pick(rnd, WALL))
    # the dais and the Mother Wolf
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if max(abs(dx), abs(dz)) == 2: t.set(c + dx, 1, c + dz, M('mud_brick_slab'), type='bottom')
            else: t.set(c + dx, 1, c + dz, M('mud_bricks'))
    t.set(c, 2, c, W('pack_totem'), facing='south')
    # two ponds, north and south
    for zc in (c - 6, c + 6):
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1): t.set(c + dx, 0, zc + dz, M('water'), level=0)
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if max(abs(dx), abs(dz)) == 2: t.set(c + dx, 1, zc + dz, M('mud_brick_slab'), type='bottom')
    # ceremonial pillars
    for (px, pz) in ((c - 6, c - 2), (c - 6, c + 2), (c + 6, c - 2), (c + 6, c + 2)):
        for y in range(1, 6): t.set(px, y, pz, M('mud_bricks') if y % 2 else M('packed_mud'))
        t.set(px, 6, pz, M('lantern'), hanging=False)
        for (ox, oz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if interior(px + ox - c, pz + oz - c) and (px + ox, 1, pz + oz) not in t.b or t.b.get((px + ox, 1, pz + oz), ('', ()))[0] == AIR:
                t.set(px + ox, 1, pz + oz, M('mud_brick_slab'), type='bottom')
    # light and a little life
    for (x, z) in ((c - 3, c - 3), (c + 3, c - 3), (c - 3, c + 3), (c + 3, c + 3), (c, c - 3), (c, c + 3), (c - 3, c), (c + 3, c)):
        lantern_ceiling(t, x, H - 2, z)
    for _ in range(26):
        x, z = c + rnd.randint(-8, 8), c + rnd.randint(-8, 8)
        if interior(x - c, z - c) and t.b.get((x, 1, z), (AIR, ()))[0] == AIR and t.b.get((x, 0, z), ('', ()))[0] != M('water'):
            t.set(x, 1, z, M('moss_carpet'))
    for _ in range(14):
        x, z = c + rnd.randint(-8, 8), c + rnd.randint(-8, 8)
        if interior(x - c, z - c) and t.b.get((x, H - 2, z), (AIR, ()))[0] == AIR: t.set(x, H - 2, z, M('hanging_roots'))
    # the eight doorways to houses, gardens and dens
    slots = [(c - 4, 1, 'north_up'), (c + 4, 1, 'north_up'), (c - 4, S - 2, 'south_up'), (c + 4, S - 2, 'south_up')]
    for (x, z, o) in slots:
        nbt, orient = jig('wolfwalkers:plaza_slot', 'wolfwalkers:house_door', 'wolfwalkers:cave_village/houses', o)
        t.set(x, 1, z, M('jigsaw'), nbt=nbt, orientation=orient); t.set(x, 2, z, AIR)
    for (z, x, o) in [(c - 4, 1, 'west_up'), (c + 4, 1, 'west_up'), (c - 4, S - 2, 'east_up'), (c + 4, S - 2, 'east_up')]:
        nbt, orient = jig('wolfwalkers:plaza_slot', 'wolfwalkers:house_door', 'wolfwalkers:cave_village/houses', o)
        t.set(x, 1, z, M('jigsaw'), nbt=nbt, orientation=orient); t.set(x, 2, z, AIR)
    t.save('plaza')

for i, role in enumerate(ROLES): build_house(role, 7000 + i * 17)
build_garden(); build_den(); build_plaza()

# ---------------------------------------------------------------- worldgen JSON
def write(rel, obj):
    p = os.path.join(DATA, rel); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(obj, open(p, 'w'), indent=2)
def element(name, weight):
    return {"weight": weight, "element": {"element_type": "minecraft:single_pool_element", "location": "wolfwalkers:cave_village/" + name,
            "processors": "minecraft:empty", "projection": "rigid"}}
write("worldgen/template_pool/cave_village/plaza.json", {"fallback": "minecraft:empty", "elements": [element("plaza", 1)]})
write("worldgen/template_pool/cave_village/houses.json", {"fallback": "minecraft:empty", "elements": [
    element("house_forager", 3), element("house_shaman", 2), element("house_hunter", 3), element("house_shepherd", 3),
    element("house_hermit", 2), element("garden", 3), element("den", 3)]})
write("worldgen/structure/cave_village.json", {
    "type": "minecraft:jigsaw", "biomes": "#wolfwalkers:has_structure/cave_village", "step": "underground_structures",
    "spawn_overrides": {}, "terrain_adaptation": "none", "start_pool": "wolfwalkers:cave_village/plaza", "size": 3,
    "start_height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": -24}, "max_inclusive": {"absolute": 16}},
    "max_distance_from_center": 48, "use_expansion_hack": False})
write("worldgen/structure_set/cave_village.json", {
    "structures": [{"structure": "wolfwalkers:cave_village", "weight": 1}],
    "placement": {"type": "minecraft:random_spread", "spacing": 24, "separation": 9, "salt": 719283645, "frequency": 0.8}})
write("tags/worldgen/biome/has_structure/cave_village.json", {"replace": False, "values": [
    "minecraft:lush_caves", "minecraft:dripstone_caves", "minecraft:swamp", "minecraft:mangrove_swamp"]})
print("cave village written to", OUT)
