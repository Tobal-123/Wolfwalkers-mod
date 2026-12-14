"""Generates the Wild Village structure templates (.nbt) for the Wolfwalkers mod.
Run: python3 generate_structures.py   (no extra libraries needed)
Houses are deliberately a bit irregular: mixed wall blocks, holes in the roofs, uneven corner posts."""
import gzip, os, random, struct, math

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                   "src/main/resources/data/wolfwalkers/structures/wild_village")
os.makedirs(OUT, exist_ok=True)

# ---------------- minimal NBT writer ----------------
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
        et, items = v
        out = struct.pack('>bi', TYPE[et], len(items))
        for it in items: out += _p(et, it)
        return out
    if t == 'compound':
        out = b''
        for k, (tt, vv) in v.items(): out += bytes([TYPE[tt]]) + _s(k) + _p(tt, vv)
        return out + b'\x00'
    raise ValueError(t)

class Tpl:
    def __init__(self, w, h, d):
        self.size = (w, h, d); self.b = {}; self.nbt = {}; self.ents = []
    def set(self, x, y, z, name, nbt=None, **props):
        w, h, d = self.size
        assert 0 <= x < w and 0 <= y < h and 0 <= z < d, (name, x, y, z, self.size)
        self.b[(x, y, z)] = (name, tuple(sorted((k, str(v).lower() if isinstance(v, bool) else str(v)) for k, v in props.items())))
        if nbt: self.nbt[(x, y, z)] = nbt
    def entity(self, x, y, z, nbt):
        self.ents.append(((x + 0.5, float(y), z + 0.5), (x, y, z), nbt))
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
        ents = [{'pos': ('list', ('double', list(p))), 'blockPos': ('list', ('int', list(b))), 'nbt': ('compound', n)}
                for p, b, n in self.ents]
        root = {'DataVersion': ('int', 3465), 'size': ('list', ('int', list(self.size))),
                'palette': ('list', ('compound', pal)), 'blocks': ('list', ('compound', blocks)),
                'entities': ('list', ('compound', ents))}
        data = bytes([10]) + _s('') + _p('compound', root)
        with open(os.path.join(OUT, name + '.nbt'), 'wb') as raw, gzip.GzipFile('', 'wb', 9, raw, mtime=0) as f: f.write(data)

def pick(rnd, items):
    total = sum(w for w, _ in items); r = rnd.random() * total
    for w, v in items:
        r -= w
        if r <= 0: return v
    return items[-1][1]

def jig(name, target, pool, final, orient):
    return ({'id': ('string', 'minecraft:jigsaw'), 'name': ('string', name), 'target': ('string', target),
             'pool': ('string', pool), 'final_state': ('string', final), 'joint': ('string', 'aligned')}, orient)

M = lambda n: 'minecraft:' + n
CARPETS = [M('orange_carpet'), M('red_carpet'), M('brown_carpet'), M('orange_carpet')]

# ---------------- house styles ----------------
STYLES = {
 'forager':  dict(role=0, width=7, depth=7, door=M('spruce_door'), corner=M('spruce_log'), ridge=M('spruce_planks'),
                  roof=[(8, M('spruce_stairs')), (2, M('mossy_cobblestone_stairs'))],
                  base=[(5, M('cobblestone')), (3, M('mossy_cobblestone')), (2, M('stone'))],
                  upper=[(6, M('spruce_planks')), (3, M('oak_planks')), (2, M('mossy_cobblestone'))],
                  floor=[(5, M('spruce_planks')), (3, M('oak_planks')), (2, M('cobblestone'))], bed=M('brown_bed')),
 'shaman':   dict(role=1, width=7, depth=7, door=M('dark_oak_door'), corner=M('stripped_dark_oak_log'), ridge=M('dark_oak_planks'),
                  roof=[(7, M('dark_oak_stairs')), (3, M('stone_brick_stairs'))],
                  base=[(4, M('stone_bricks')), (4, M('mossy_stone_bricks')), (2, M('cobblestone'))],
                  upper=[(5, M('mossy_cobblestone')), (4, M('stone_bricks')), (2, M('dark_oak_planks'))],
                  floor=[(5, M('stone_bricks')), (3, M('mossy_stone_bricks')), (2, M('cobblestone'))], bed=M('purple_bed')),
 'hunter':   dict(role=2, width=7, depth=8, door=M('spruce_door'), corner=M('stripped_spruce_log'), ridge=M('spruce_planks'),
                  roof=[(9, M('spruce_stairs')), (1, M('cobblestone_stairs'))],
                  base=[(6, M('cobblestone')), (2, M('stone'))],
                  upper=[(7, M('spruce_log')), (2, M('stripped_spruce_log')), (1, M('cobblestone'))],
                  floor=[(6, M('spruce_planks')), (2, M('cobblestone'))], bed=M('green_bed')),
 'woodsman': dict(role=3, width=7, depth=7, door=M('oak_door'), corner=M('oak_log'), ridge=M('oak_planks'),
                  roof=[(8, M('oak_stairs')), (2, M('cobblestone_stairs'))],
                  base=[(5, M('cobblestone')), (3, M('stone')), (1, M('mossy_cobblestone'))],
                  upper=[(5, M('oak_planks')), (4, M('oak_log')), (2, M('stripped_oak_log'))],
                  floor=[(6, M('oak_planks')), (2, M('cobblestone'))], bed=M('red_bed')),
 'shepherd': dict(role=4, width=7, depth=8, door=M('birch_door'), corner=M('birch_log'), ridge=M('birch_planks'),
                  roof=[(8, M('birch_stairs')), (2, M('spruce_stairs'))],
                  base=[(5, M('cobblestone')), (2, M('mossy_cobblestone')), (2, M('stone'))],
                  upper=[(6, M('birch_planks')), (3, M('oak_planks')), (1, M('white_wool'))],
                  floor=[(6, M('birch_planks')), (2, M('oak_planks'))], bed=M('white_bed')),
 'hermit':   dict(role=5, width=5, depth=6, door=M('spruce_door'), corner=M('mossy_cobblestone'), ridge=M('mossy_cobblestone'),
                  roof=[(6, M('mossy_cobblestone_stairs')), (4, M('cobblestone_stairs'))],
                  base=[(5, M('mossy_cobblestone')), (4, M('cobblestone')), (1, M('stone'))],
                  upper=[(5, M('mossy_cobblestone')), (4, M('cobblestone')), (1, M('spruce_planks'))],
                  floor=[(5, M('mossy_cobblestone')), (3, M('cobblestone')), (2, M('moss_block'))], bed=M('green_bed')),
}

def furnish(t, role, x0, x1, D, st, rnd):
    xi0, xi1 = x0 + 1, x1 - 1
    # every house: a bed at the back-left and a hearth at the back-right
    t.set(xi0, 1, D - 2, st['bed'], part='foot', facing='south', occupied=False)
    t.set(xi0, 1, D - 1, st['bed'], part='head', facing='south', occupied=False)
    t.set(xi1, 1, D - 1, M('campfire'), lit=True, facing='north', signal_fire=False, waterlogged=False)
    if role == 'forager':
        t.set(xi1, 1, 2, M('composter'), level=3)
        t.set(xi1, 1, 3, M('barrel'), facing='up', open=False)
        t.set(xi1, 2, 3, M('potted_red_mushroom'))
        t.set(xi0, 1, 2, M('hay_block'), axis='y')
        t.set(xi0, 2, 2, M('lantern'), hanging=False)
    elif role == 'shaman':
        t.set(xi1, 1, 2, M('brewing_stand'))
        t.set(xi1, 1, 3, M('cauldron'))
        t.set(xi0, 1, 2, M('bookshelf')); t.set(xi0, 2, 2, M('bookshelf'))
        t.set(xi0, 3, 2, M('purple_candle'), candles=3, lit=True, waterlogged=False)
        for dx in (-1, 0, 1): t.set(3 + dx, 1, 3, M('purple_carpet'))
        t.set(xi0, 1, 3, M('amethyst_block'))
    elif role == 'hunter':
        t.set(xi1, 1, 2, M('fletching_table'))
        t.set(xi1, 1, 3, M('target'))
        t.set(xi0, 1, 2, M('hay_block'), axis='y')
        t.set(xi0, 2, 2, M('lantern'), hanging=False)
        t.set(xi0, 1, 3, M('barrel'), facing='up', open=False)
        t.set(3, 1, D - 1, M('brown_carpet'))
    elif role == 'woodsman':
        t.set(xi1, 1, 2, M('crafting_table'))
        t.set(xi1, 1, 3, M('furnace'), facing='west', lit=False)
        t.set(xi0, 1, 2, M('grindstone'), face='floor', facing='north')
        t.set(xi0, 1, 3, M('stripped_oak_log'), axis='x'); t.set(xi0, 2, 3, M('stripped_oak_log'), axis='x')
        t.set(xi0, 1, 4, M('lantern'), hanging=False) if D > 7 else None
    elif role == 'shepherd':
        t.set(xi1, 1, 2, M('loom'), facing='west')
        t.set(xi1, 1, 3, M('white_wool')); t.set(xi1, 2, 3, M('white_wool'))
        t.set(xi0, 1, 2, M('hay_block'), axis='y'); t.set(xi0, 1, 3, M('hay_block'), axis='y')
        t.set(xi0, 2, 2, M('lantern'), hanging=False)
        t.set(3, 1, D - 1, M('white_carpet'))
    elif role == 'hermit':
        t.set(xi1, 1, 2, M('cauldron'))
        t.set(xi0, 1, 2, M('bookshelf')); t.set(xi0, 2, 2, M('bookshelf'))
        t.set(xi0, 3, 2, M('lantern'), hanging=False)
        t.set(xi1, 1, 3, M('potted_brown_mushroom'))
        for (x, z) in [(3, 2), (3, 4), (xi1, D - 2)]:
            if x != 3 or z != 3: t.set(x, 1, z, M('moss_carpet'))

def build_house(role, seed):
    st = STYLES[role]; rnd = random.Random(seed)
    W, D = st['width'], st['depth']; x0 = (7 - W) // 2; x1 = x0 + W - 1; cx = 3
    t = Tpl(7, 9, D + 1)
    for x in range(x0, x1 + 1):
        for z in range(1, D + 1): t.set(x, 0, z, pick(rnd, st['floor']))
    for x in (cx - 1, cx + 1): t.set(x, 0, 0, M('dirt_path'))
    nbt, orient = jig('wolfwalkers:house_door', 'minecraft:empty', 'minecraft:empty', M('dirt_path'), 'north_up')
    t.set(cx, 0, 0, M('jigsaw'), nbt=nbt, orientation=orient)

    def wall(x, y, z, axis):
        if y == 1: name = pick(rnd, st['base'])
        elif y == 2: name = pick(rnd, st['base'] if rnd.random() < 0.3 else st['upper'])
        else:
            if rnd.random() < 0.06: return                      # a missing block: imprecise on purpose
            name = pick(rnd, st['upper'] if rnd.random() < 0.88 else st['base'])
        if name.endswith('_log'): t.set(x, y, z, name, axis=axis)
        else: t.set(x, y, z, name)
    for y in (1, 2, 3):
        for x in range(x0, x1 + 1): wall(x, y, 1, 'x'); wall(x, y, D, 'x')
        for z in range(2, D): wall(x0, y, z, 'z'); wall(x1, y, z, 'z')
    for (x, z) in [(x0, 1), (x1, 1), (x0, D), (x1, D)]:        # uneven corner posts
        for y in range(1, rnd.choice([3, 3, 4]) + 1):
            if st['corner'].endswith('_log'): t.set(x, y, z, st['corner'], axis='y')
            else: t.set(x, y, z, st['corner'])
    t.set(cx, 1, 1, st['door'], facing='north', half='lower', hinge='left', open=False, powered=False)
    t.set(cx, 2, 1, st['door'], facing='north', half='upper', hinge='left', open=False, powered=False)
    wx = 2 if W >= 7 else 1
    for x in (cx - wx, cx + wx): t.set(x, 2, 1, M('glass'))
    mid = (D + 1) // 2
    t.set(x0, 2, mid, M('glass')); t.set(x1, 2, mid, M('glass'))
    # lantern post by the door
    t.set(cx + 2, 1, 0, M('spruce_fence')); t.set(cx + 2, 2, 0, M('lantern'), hanging=False)
    for x in (cx - 1, cx + 1):
        if rnd.random() < 0.6: t.set(x, 1, 0, rnd.choice(CARPETS))
    # roof (gable ridge along z)
    left, right, y = x0, x1, 4
    while left < right:
        for z in range(1, D + 1):
            if rnd.random() > 0.06: t.set(left, y, z, pick(rnd, st['roof']), facing='east', half='bottom', shape='straight')
            if rnd.random() > 0.06: t.set(right, y, z, pick(rnd, st['roof']), facing='west', half='bottom', shape='straight')
        for x in range(left + 1, right):
            for z in (1, D): t.set(x, y, z, pick(rnd, st['upper']) if not pick(rnd, st['upper']).endswith('_log') else st['ridge'])
        left += 1; right -= 1; y += 1
    if left == right:
        for z in range(1, D + 1): t.set(left, y, z, st['ridge'])
    furnish(t, role, x0, x1, D, st, rnd)
    t.entity(cx, 1, 3, {'id': ('string', 'wolfwalkers:wolfwalker'), 'Role': ('int', st['role']),
                        'PersistenceRequired': ('byte', 1)})
    t.save('house_' + role)
    return t


# ---------------- Christmas (1600s: nativity scene, a tree dressed with apples and lights, a baker's stall) ----------------
def name_tag(key): return '{"translate":"%s"}' % key

def figure(kind, x, y, z, yaw, **extra):
    """A motionless, invulnerable figure for the nativity scene."""
    nbt = {'id': ('string', kind), 'NoAI': ('byte', 1), 'Invulnerable': ('byte', 1), 'Silent': ('byte', 1),
           'PersistenceRequired': ('byte', 1), 'Rotation': ('list', ('float', [float(yaw), 0.0]))}
    nbt.update(extra)
    return nbt

def banner(t, x, y, z, facing, colour, cuff):
    """A hanging stocking: a coloured wall banner with a contrasting cuff on top."""
    t.set(x, y, z, M(colour + '_wall_banner'), facing=facing,
          nbt={'id': ('string', 'minecraft:banner'),
               'Patterns': ('list', ('compound', [{'Color': ('int', cuff), 'Pattern': ('string', 'ts')}]))})

def add_nativity(t):
    """Open wooden stable with hay: Mary, Joseph, the baby, an ox and a donkey. Star on the roof."""
    for x in range(6, 11):
        for z in range(2, 6):
            t.set(x, 0, z, M('hay_block') if 7 <= x <= 9 and 3 <= z <= 4 else M('spruce_planks'), **({'axis': 'y'} if 7 <= x <= 9 and 3 <= z <= 4 else {}))
    for (x, z) in [(6, 2), (10, 2), (6, 5), (10, 5)]:
        for y in (1, 2, 3): t.set(x, y, z, M('stripped_spruce_log'), axis='y')
    for x in range(7, 10):
        t.set(x, 1, 2, M('spruce_planks')); t.set(x, 2, 2, M('spruce_planks')); t.set(x, 3, 2, M('spruce_planks'))
    for x in range(5, 12):                              # gable roof, ridge along x
        t.set(x, 4, 2, M('spruce_stairs'), facing='south', half='bottom', shape='straight')
        t.set(x, 4, 5, M('spruce_stairs'), facing='north', half='bottom', shape='straight')
        t.set(x, 5, 3, M('spruce_stairs'), facing='south', half='bottom', shape='straight')
        t.set(x, 5, 4, M('spruce_stairs'), facing='north', half='bottom', shape='straight')
    for x in range(6, 11):
        t.set(x, 4, 3, M('hay_block'), axis='y'); t.set(x, 4, 4, M('hay_block'), axis='y')
    t.set(8, 6, 3, M('glowstone'))                      # star of Bethlehem
    t.set(8, 7, 3, M('end_rod'), facing='up')
    for x in (7, 9): t.set(x, 3, 5, M('lantern'), hanging=True)
    t.set(8, 3, 3, M('lantern'), hanging=True)
    t.set(8, 1, 3, M('hay_block'), axis='y')            # the manger
    banner(t, 6, 2, 6, 'south', 'red', 0); banner(t, 10, 2, 6, 'south', 'green', 14)
    village = {'profession': ('string', 'minecraft:nitwit'), 'level': ('int', 1), 'type': ('string', 'minecraft:snow')}
    def person(x, y, z, yaw, key, age=0):
        t.entity(x, y, z, figure('minecraft:villager', x, y, z, yaw, VillagerData=('compound', dict(village)),
                                 CustomName=('string', name_tag(key)), Age=('int', age)))
    person(7, 1, 4, 225, 'nativity.wolfwalkers.mary')
    person(9, 1, 4, 135, 'nativity.wolfwalkers.joseph')
    person(8, 2, 3, 0, 'nativity.wolfwalkers.child', age=-2147483648)   # a baby that never grows up
    t.entity(6, 1, 3, figure('minecraft:cow', 6, 1, 3, 270))
    t.entity(10, 1, 3, figure('minecraft:donkey', 10, 1, 3, 90))

def add_tree(t, cx=8, cz=13):
    """Spruce tree dressed the 1600s way: red 'apples', a few lights and a star on top."""
    rnd = random.Random(1611)
    for y in range(1, 8): t.set(cx, y, cz, M('spruce_log'), axis='y')
    layers = {3: 3, 4: 3, 5: 2, 6: 1}
    for y, reach in layers.items():
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                d = abs(dx) + abs(dz)
                if d > reach or (dx == 0 and dz == 0): continue
                name = M('spruce_leaves'); extra = dict(distance=1, persistent=True, waterlogged=False)
                if d == reach:
                    r = rnd.random()
                    if r < 0.16: name, extra = M('red_nether_wart_block'), {}
                    elif r < 0.22: name, extra = M('shroomlight'), {}
                    elif r < 0.27: name, extra = M('gold_block'), {}
                t.set(cx + dx, y, cz + dz, name, **extra)
    t.set(cx, 7, cz, M('spruce_leaves'), distance=1, persistent=True, waterlogged=False)
    t.set(cx, 8, cz, M('glowstone'))                    # the star
    for (dx, dz, w) in [(-2, 1, 'red_wool'), (2, 1, 'green_wool'), (1, 2, 'red_wool')]:   # gifts
        t.set(cx + dx, 1, cz + dz, M(w))
    t.set(cx + 2, 2, cz + 1, M('white_candle'), candles=1, lit=True, waterlogged=False)

def add_baker_stall(t):
    """Open stall with a candy-striped awning, a counter with cakes and cookies, an oven, and the baker."""
    for x in range(12, 15):
        for z in range(6, 11): t.set(x, 0, z, M('spruce_planks'))
    for (x, z) in [(12, 6), (12, 10), (14, 6), (14, 10)]:
        for y in (1, 2): t.set(x, y, z, M('stripped_spruce_log'), axis='y')
    for z in range(6, 11):                              # awning: red and white stripes
        for x in range(12, 15): t.set(x, 3, z, M('red_wool') if z % 2 == 0 else M('white_wool'))
    for z in (6, 10): t.set(12, 3, z, M('red_wool') if z % 2 == 0 else M('white_wool'))
    for z in (7, 8, 9): t.set(12, 1, z, M('spruce_planks'))                    # counter
    t.set(12, 2, 7, M('red_candle_cake'), lit=True)
    t.set(12, 2, 9, M('cake'), bites=0)
    t.set(14, 1, 7, M('furnace'), facing='west', lit=True)                     # oven
    t.set(14, 1, 8, M('barrel'), facing='up', open=False)
    t.set(14, 1, 9, M('hay_block'), axis='y')
    t.set(14, 2, 8, M('lantern'), hanging=False)
    banner(t, 11, 2, 6, 'west', 'red', 0); banner(t, 11, 2, 10, 'west', 'green', 14)
    t.entity(12, 2, 8, {                                # a gingerbread cookie on display (cannot be picked up)
        'id': ('string', 'minecraft:item'),
        'Item': ('compound', {'id': ('string', 'wolfwalkers:gingerbread_cookie'), 'Count': ('byte', 1)}),
        'Age': ('short', -32768), 'PickupDelay': ('short', 32767),
        'NoGravity': ('byte', 1), 'Invulnerable': ('byte', 1)})
    t.entity(13, 1, 8, {'id': ('string', 'wolfwalkers:wolfwalker'), 'Role': ('int', 6),
                        'PersistenceRequired': ('byte', 1), 'Rotation': ('list', ('float', [90.0, 0.0]))})

class Shift:
    """Lets the Christmas builders (written around x=8) be dropped anywhere in the plaza."""
    def __init__(self, t, ox, oz): self.t, self.ox, self.oz = t, ox, oz
    def set(self, x, y, z, name, nbt=None, **props): self.t.set(x + self.ox, y, z + self.oz, name, nbt, **props)
    def entity(self, x, y, z, nbt): self.t.entity(x + self.ox, y, z + self.oz, nbt)

def build_plaza():
    rnd = random.Random(77); S = 25; c = 12            # 25 x 25 (was 17 x 17): room for the nativity, tree and stall
    t = Tpl(S, 10, S)
    floor = [(45, M('dirt_path')), (25, M('coarse_dirt')), (15, M('podzol')), (10, M('cobblestone')), (5, M('mossy_cobblestone'))]
    for x in range(S):
        for z in range(S):
            if math.hypot(x - c, z - c) <= 12.6: t.set(x, 0, z, pick(rnd, floor))
    # fire pit
    t.set(c, 0, c, M('cobblestone'))
    t.set(c, 1, c, M('campfire'), lit=True, facing='north', signal_fire=False, waterlogged=False)
    for dx in (-2, -1, 0, 1, 2):
        for dz in (-2, -1, 0, 1, 2):
            if max(abs(dx), abs(dz)) == 2 and rnd.random() < 0.85:
                t.set(c + dx, 1, c + dz, pick(rnd, [(3, M('mossy_cobblestone_slab')), (2, M('cobblestone_slab'))]), type='bottom')
    for (x, z, ax) in [(c - 4, c + 1, 'z'), (c + 4, c - 1, 'z'), (c + 1, c - 4, 'x'), (c - 1, c + 4, 'x')]:
        t.set(x, 1, z, M('spruce_log'), axis=ax)
    # standing stones
    for (x, z) in [(4, 4), (20, 4), (4, 20), (20, 20)]:
        for y in range(1, rnd.choice([3, 4]) + 1): t.set(x, y, z, M('mossy_cobblestone_wall'))
        t.set(x + 1, 1, z, M('moss_carpet'))
    # lantern posts around the fire
    for (x, z) in [(c - 3, c - 3), (c + 3, c - 3), (c - 3, c + 3), (c + 3, c + 3)]:
        t.set(x, 1, z, M('spruce_fence')); t.set(x, 2, z, M('lantern'), hanging=False)
    # Christmas: nativity scene (north), tree (south), baker's stall (east)
    add_nativity(Shift(t, 4, 0)); add_tree(Shift(t, 4, 6)); add_baker_stall(Shift(t, 6, 4))
    reserved = lambda x, z: (9 <= x <= 15 and 1 <= z <= 6) or (9 <= x <= 15 and 16 <= z <= 22) or (17 <= x <= 21 and 9 <= z <= 15)
    # fallen autumn leaves
    for x in range(S):
        for z in range(S):
            if (x, z) in [(c, c)] or not t.b.get((x, 0, z)): continue
            if (x, 1, z) in t.b: continue
            roll = rnd.random() < 0.22; leaf = rnd.choice(CARPETS)
            if roll and not reserved(x, z) and math.hypot(x - c, z - c) <= 11.2: t.set(x, 1, z, leaf)
    # jigsaw slots: 9 houses (2 north, 2 south, 2 east, 3 west)
    slots = [(4, 0, 'north_up'), (20, 0, 'north_up'), (4, S - 1, 'south_up'), (20, S - 1, 'south_up'),
             (S - 1, 4, 'east_up'), (S - 1, 20, 'east_up'), (0, 4, 'west_up'), (0, 12, 'west_up'), (0, 20, 'west_up')]
    for (x, z, o) in slots:
        nbt, orient = jig('wolfwalkers:plaza_slot', 'wolfwalkers:house_door', 'wolfwalkers:wild_village/houses', M('dirt_path'), o)
        t.set(x, 0, z, M('jigsaw'), nbt=nbt, orientation=orient)
        t.b.pop((x, 1, z), None)
    t.save('plaza')

for i, role in enumerate(STYLES): build_house(role, 1000 + i * 31)
build_plaza()
print("structures written to", OUT)
