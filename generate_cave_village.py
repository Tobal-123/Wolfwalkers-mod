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

def door_at(t, x, z, face, F=0, entry=True, pool='minecraft:empty'):
    """A doorway on any wall of a piece. face = the side the door looks at (north/south/east/west), F = floor level.
    entry: the door the piece is attached by. Otherwise an EXIT: another piece from `pool` is attached beyond it."""
    if entry: nbt, o = jig('wolfwalkers:house_door', 'minecraft:empty', 'minecraft:empty', face + '_up')
    else: nbt, o = jig('wolfwalkers:hall_exit', 'wolfwalkers:house_door', pool, face + '_up')
    t.set(x, F + 1, z, M('jigsaw'), nbt=nbt, orientation=o)
    t.set(x, F + 2, z, AIR)
    for dx, dz in (((1, 0), (-1, 0)) if face in ('north', 'south') else ((0, 1), (0, -1))):   # a frame of adobe bricks
        t.set(x + dx, F + 1, z + dz, M('mud_bricks')); t.set(x + dx, F + 2, z + dz, M('mud_bricks'))
    t.set(x, F + 3, z, M('mud_bricks'))

def is_air(t, x, y, z): return t.b.get((x, y, z), ('', ()))[0] == AIR

def ruin(t, rnd, dark=(), webs=7):
    """Turns a furnished piece into an abandoned one: the listed lanterns go out and cobwebs hang in the corners."""
    for (x, y, z) in dark: t.set(x, y, z, AIR)
    w, h, d = t.size
    for _ in range(webs * 4):
        if webs <= 0: break
        x, y, z = rnd.randint(1, w - 2), rnd.randint(h - 4, h - 2), rnd.randint(1, d - 2)
        if is_air(t, x, y, z): t.set(x, y, z, M('cobweb')); webs -= 1

class Shift:
    """Lets a builder written around the origin be dropped anywhere in a bigger piece."""
    def __init__(self, t, ox, oy, oz): self.t, self.ox, self.oy, self.oz = t, ox, oy, oz
    def set(self, x, y, z, name, nbt=None, **props): self.t.set(x + self.ox, y + self.oy, z + self.oz, name, nbt, **props)
    def entity(self, x, y, z, nbt): self.t.entity(x + self.ox, y + self.oy, z + self.oz, nbt)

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

def build_house(role, seed, alive=True):
    rnd = random.Random(seed); t = Tpl(9, 6, 9)
    room(t, 9, 6, 9, rnd)
    door(t, 4)
    furnish(t, role, rnd)
    if alive:
        t.entity(4, 1, 4, {'id': ('string', 'wolfwalkers:wolfwalker'), 'Role': ('int', ROLES[role]), 'PersistenceRequired': ('byte', 1)})
    else:
        ruin(t, rnd, dark=[(4, 4, 4)])
    t.save(('house_' if alive else 'ruin_house_') + role)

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

# ---------------------------------------------------------------- the canal hall: a water channel with bridges and rooms off it
def build_hall(alive=True):
    """15 x 13 hall. A canal (2 blocks of water) runs across it, crossed by three bridges. Entrance in the north wall,
    exits west, south and east that lead to more rooms. Floor level is 2: the canal bed and the water sit below it."""
    rnd = random.Random(1212 if alive else 1213); W, H, D, F = 15, 8, 13, 2; CZ = 6; BRIDGES = (3, 7, 11)
    t = Tpl(W, H, D)
    for x in range(W):
        for z in range(D):
            edge = x in (0, W - 1) or z in (0, D - 1)
            for y in range(H):
                if edge or y == H - 1: t.set(x, y, z, pick(rnd, WALL)); continue
                canal = (z == CZ)
                if y == 0: t.set(x, y, z, M('clay') if canal else M('packed_mud'))
                elif y == 1: t.set(x, y, z, M('water') if canal else M('packed_mud'), **({'level': 0} if canal else {}))
                elif y == F:
                    if canal and x not in BRIDGES: t.set(x, y, z, M('water'), level=0)
                    elif canal: t.set(x, y, z, M('mud_bricks'))                      # the bridge deck, water flows under it
                    else: t.set(x, y, z, pick(rnd, FLOOR))
                else: t.set(x, y, z, AIR)
    door_at(t, 7, 0, 'north', F)                                                       # the way in
    exit_pool = 'wolfwalkers:cave_village/houses' if alive else 'wolfwalkers:cave_village/ruins'
    door_at(t, 7, D - 1, 'south', F, entry=False, pool=exit_pool)
    door_at(t, 0, 3, 'west', F, entry=False, pool=exit_pool)
    door_at(t, W - 1, 9, 'east', F, entry=False, pool=exit_pool)
    fy = F + 1                                                                         # the level people walk at
    for (x, z) in ((4, 2), (10, 2), (4, 10), (10, 10)): t.set(x, fy, z, M('mud_brick_slab'), type='bottom')        # benches
    for x in (2, 5, 9, 12): t.set(x, fy, CZ, M('lily_pad'))
    for (x, z) in ((3, 3), (11, 3), (3, 9), (11, 9), (7, 3), (7, 9)):
        if alive: lantern_ceiling(t, x, H - 2, z)
    for (x, z) in ((5, 9), (9, 9), (5, 3), (9, 3)): t.set(x, H - 2, z, M('spore_blossom') if alive else M('hanging_roots'))
    for _ in range(16):
        x, z = rnd.randint(1, W - 2), rnd.randint(1, D - 2)
        if z != CZ and is_air(t, x, fy, z) and (x, z) not in ((4, 2), (10, 2), (4, 10), (10, 10)) and abs(x - 7) > 0:
            t.set(x, fy, z, M('moss_carpet'))
    if alive:
        for (x, z, role) in ((5, 3, 'shaman'), (9, 9, 'forager')):
            t.entity(x, fy, z, {'id': ('string', 'wolfwalkers:wolfwalker'), 'Role': ('int', ROLES[role]), 'PersistenceRequired': ('byte', 1)})
    else:
        ruin(t, rnd, webs=10)
    t.save('canal_hall' if alive else 'ruin_hall')

# ---------------------------------------------------------------- the nativity room: a room of its own for the manger
def name_tag(key): return '{"translate":"%s"}' % key

def figure(kind, yaw, **extra):
    """A motionless, invulnerable figure (VillagerOpinions.isDecoration treats it as scenery)."""
    nbt = {'id': ('string', kind), 'NoAI': ('byte', 1), 'Invulnerable': ('byte', 1), 'Silent': ('byte', 1),
           'PersistenceRequired': ('byte', 1), 'Rotation': ('list', ('float', [float(yaw), 0.0]))}
    nbt.update(extra)
    return nbt

def banner(t, x, y, z, facing, colour, cuff):
    t.set(x, y, z, M(colour + '_wall_banner'), facing=facing,
          nbt={'id': ('string', 'minecraft:banner'), 'Patterns': ('list', ('compound', [{'Color': ('int', cuff), 'Pattern': ('string', 'ts')}]))})

def add_nativity(t):
    """Open wooden stable with hay: Mary, Joseph, the baby, an ox and a donkey. Star under the ceiling.
    (Same scene as the wild village's, written around x=6..10, z=2..5.)"""
    for x in range(6, 11):
        for z in range(2, 6):
            hay = 7 <= x <= 9 and 3 <= z <= 4
            t.set(x, 0, z, M('hay_block') if hay else M('spruce_planks'), **({'axis': 'y'} if hay else {}))
    for (x, z) in [(6, 2), (10, 2), (6, 5), (10, 5)]:
        for y in (1, 2, 3): t.set(x, y, z, M('stripped_spruce_log'), axis='y')
    for x in range(7, 10):
        for y in (1, 2, 3): t.set(x, y, 2, M('spruce_planks'))
    for x in range(5, 12):                                       # gable roof, ridge along x
        t.set(x, 4, 2, M('spruce_stairs'), facing='south', half='bottom', shape='straight')
        t.set(x, 4, 5, M('spruce_stairs'), facing='north', half='bottom', shape='straight')
        t.set(x, 5, 3, M('spruce_stairs'), facing='south', half='bottom', shape='straight')
        t.set(x, 5, 4, M('spruce_stairs'), facing='north', half='bottom', shape='straight')
    for x in range(6, 11):
        t.set(x, 4, 3, M('hay_block'), axis='y'); t.set(x, 4, 4, M('hay_block'), axis='y')
    t.set(8, 6, 3, M('glowstone'))                               # star of Bethlehem
    t.set(8, 7, 3, M('end_rod'), facing='up')
    for x in (7, 9): t.set(x, 3, 5, M('lantern'), hanging=True)
    t.set(8, 3, 3, M('lantern'), hanging=True)
    t.set(8, 1, 3, M('hay_block'), axis='y')                     # the manger
    banner(t, 6, 2, 6, 'south', 'red', 0); banner(t, 10, 2, 6, 'south', 'green', 14)
    village = {'profession': ('string', 'minecraft:nitwit'), 'level': ('int', 1), 'type': ('string', 'minecraft:snow')}
    def person(x, y, z, yaw, key, age=0):
        t.entity(x, y, z, figure('minecraft:villager', yaw, VillagerData=('compound', dict(village)),
                                 CustomName=('string', name_tag(key)), Age=('int', age)))
    person(7, 1, 4, 225, 'nativity.wolfwalkers.mary')
    person(9, 1, 4, 135, 'nativity.wolfwalkers.joseph')
    person(8, 2, 3, 0, 'nativity.wolfwalkers.child', age=-2147483648)      # a baby that never grows up
    t.entity(6, 1, 3, figure('minecraft:cow', 270))
    t.entity(10, 1, 3, figure('minecraft:donkey', 90))

def build_nativity_room():
    rnd = random.Random(1611); W, H, D = 13, 9, 11; t = Tpl(W, H, D)
    room(t, W, H, D, rnd)
    door(t, 6)
    add_nativity(Shift(t, -2, 0, 1))                                              # the stable, a little way in from the door
    for (x, z) in ((3, 9), (4, 9), (8, 9), (9, 9)): t.set(x, 1, z, M('mud_brick_slab'), type='bottom')    # benches for visitors
    for (x, z) in ((1, 1), (11, 1), (1, 9), (11, 9)): lantern_ceiling(t, x, H - 2, z)
    for (x, z) in ((2, 2), (10, 2), (2, 6), (10, 6), (6, 8), (2, 8), (10, 8)): t.set(x, 1, z, M('moss_carpet'))
    for (x, z) in ((3, 4), (9, 8), (1, 5)): t.set(x, H - 2, z, M('hanging_roots'))
    t.save('nativity_room')

# ---------------------------------------------------------------- the plaza: the meeting place with the Mother Wolf
def build_plaza(alive=True):
    """alive: the plaza of a living village (lit, with a hall, the nativity room and houses with people).
    Not alive: the plaza of an abandoned one (dark, cobwebs, empty houses) that the player may claim with the totem."""
    rnd = random.Random(9090 if alive else 9091); S, H, c = 21, 8, 10; t = Tpl(S, H, S)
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
        if alive: t.set(px, 6, pz, M('lantern'), hanging=False)
        for (ox, oz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if interior(px + ox - c, pz + oz - c) and (px + ox, 1, pz + oz) not in t.b or t.b.get((px + ox, 1, pz + oz), ('', ()))[0] == AIR:
                t.set(px + ox, 1, pz + oz, M('mud_brick_slab'), type='bottom')
    # light and a little life
    if alive:
        for (x, z) in ((c - 3, c - 3), (c + 3, c - 3), (c - 3, c + 3), (c + 3, c + 3), (c, c - 3), (c, c + 3), (c - 3, c), (c + 3, c)):
            lantern_ceiling(t, x, H - 2, z)
    for _ in range(26 if alive else 10):
        x, z = c + rnd.randint(-8, 8), c + rnd.randint(-8, 8)
        if interior(x - c, z - c) and t.b.get((x, 1, z), (AIR, ()))[0] == AIR and t.b.get((x, 0, z), ('', ()))[0] != M('water'):
            t.set(x, 1, z, M('moss_carpet'))
    for _ in range(14):
        x, z = c + rnd.randint(-8, 8), c + rnd.randint(-8, 8)
        if interior(x - c, z - c) and t.b.get((x, H - 2, z), (AIR, ()))[0] == AIR: t.set(x, H - 2, z, M('hanging_roots'))
    # the doorways. Living plaza: the canal hall north, the nativity room west, houses south and east.
    # Abandoned plaza: only ruined houses, all round.
    houses = 'wolfwalkers:cave_village/houses' if alive else 'wolfwalkers:cave_village/ruins'
    if alive:
        slots = [(c, 1, 'north_up', 'wolfwalkers:cave_village/halls'), (1, c, 'west_up', 'wolfwalkers:cave_village/chapel'),
                 (c - 4, S - 2, 'south_up', houses), (c + 4, S - 2, 'south_up', houses),
                 (S - 2, c - 4, 'east_up', houses), (S - 2, c + 4, 'east_up', houses)]
    else:
        slots = [(c - 4, 1, 'north_up', houses), (c + 4, 1, 'north_up', houses), (c - 4, S - 2, 'south_up', houses), (c + 4, S - 2, 'south_up', houses),
                 (1, c - 4, 'west_up', houses), (1, c + 4, 'west_up', houses), (S - 2, c - 4, 'east_up', houses), (S - 2, c + 4, 'east_up', houses)]
    for (x, z, o, pool) in slots:
        nbt, orient = jig('wolfwalkers:plaza_slot', 'wolfwalkers:house_door', pool, o)
        t.set(x, 1, z, M('jigsaw'), nbt=nbt, orientation=orient); t.set(x, 2, z, AIR)
    if alive:                                    # two neighbours chatting by the dais
        for (x, z, role) in ((c - 3, c + 1, 'hunter'), (c + 3, c - 1, 'shepherd')):
            t.entity(x, 1, z, {'id': ('string', 'wolfwalkers:wolfwalker'), 'Role': ('int', ROLES[role]), 'PersistenceRequired': ('byte', 1)})
    t.save('plaza' if alive else 'plaza_ruin')

for i, role in enumerate(ROLES):
    build_house(role, 7000 + i * 17)
    build_house(role, 7000 + i * 17, alive=False)
build_garden(); build_den(); build_nativity_room()
build_hall(); build_hall(alive=False)
build_plaza(); build_plaza(alive=False)

# ---------------------------------------------------------------- worldgen JSON
def write(rel, obj):
    p = os.path.join(DATA, rel); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(obj, open(p, 'w'), indent=2)
def element(name, weight):
    return {"weight": weight, "element": {"element_type": "minecraft:single_pool_element", "location": "wolfwalkers:cave_village/" + name,
            "processors": "minecraft:empty", "projection": "rigid"}}
def pool(name, elements, fallback="minecraft:empty"):
    write("worldgen/template_pool/cave_village/%s.json" % name, {"fallback": fallback, "elements": elements})
pool("plaza", [element("plaza", 1)])
pool("plaza_ruin", [element("plaza_ruin", 1)])
pool("houses", [
    element("house_forager", 3), element("house_shaman", 2), element("house_hunter", 3), element("house_shepherd", 3),
    element("house_hermit", 2), element("garden", 3), element("den", 3)])
pool("halls", [element("canal_hall", 1)])
pool("chapel", [element("nativity_room", 1)])
pool("ruins", [element("ruin_house_" + r, 2) for r in ROLES] + [element("ruin_hall", 2)])

def structure(name, start, size, salt, spacing, separation, frequency, exclusion=None):
    write("worldgen/structure/%s.json" % name, {
        "type": "minecraft:jigsaw", "biomes": "#wolfwalkers:has_structure/%s" % name, "step": "underground_structures",
        "spawn_overrides": {}, "terrain_adaptation": "none", "start_pool": "wolfwalkers:cave_village/" + start, "size": size,
        "start_height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": -24}, "max_inclusive": {"absolute": 16}},
        "max_distance_from_center": 64, "use_expansion_hack": False})
    placement = {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt, "frequency": frequency}
    if exclusion: placement["exclusion_zone"] = {"other_set": exclusion, "chunk_count": 6}
    write("worldgen/structure_set/%s.json" % name, {"structures": [{"structure": "wolfwalkers:" + name, "weight": 1}], "placement": placement})
    write("tags/worldgen/biome/has_structure/%s.json" % name, {"replace": False, "values": [
        "minecraft:lush_caves", "minecraft:dripstone_caves", "minecraft:swamp", "minecraft:mangrove_swamp"]})

structure("cave_village", "plaza", 4, 719283645, 24, 9, 0.8)                     # living villages: halls, canals, the nativity room
structure("cave_ruin", "plaza_ruin", 4, 719283646, 28, 10, 0.5, "wolfwalkers:cave_village")   # abandoned ones, free to claim
print("cave village written to", OUT)
