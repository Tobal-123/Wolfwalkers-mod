"""Generates the Wild Village structure templates (.nbt) for the Wolfwalkers mod.
Run: python3 generate_structures.py   (no extra libraries needed)
Houses are deliberately a bit irregular: mixed wall blocks, holes in the roofs, uneven corner posts."""
import gzip, os, random, struct, math

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                   "src/main/resources/data/wolfwalkers/structures/wild_village")
os.makedirs(OUT, exist_ok=True)
XMAS = os.path.join(os.path.dirname(OUT), 'christmas')   # templates the mod places only in December
MARKER = 'wolfwalkers:festive_marker'

# ---------------- minimal NBT writer ----------------
TYPE = {'byte': 1, 'short': 2, 'int': 3, 'long': 4, 'float': 5, 'double': 6, 'string': 8, 'list': 9, 'compound': 10}
def _s(s): b = s.encode('utf-8'); return struct.pack('>H', len(b)) + b
def _p(t, v):
    if t == 'byte': return struct.pack('>b', v)
    if t == 'int': return struct.pack('>i', v)
    if t == 'float': return struct.pack('>f', v)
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
    def save(self, name, folder=None):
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
        target = os.path.join(folder or OUT, name + '.nbt'); os.makedirs(os.path.dirname(target), exist_ok=True)
        with gzip.open(target, 'wb') as f: f.write(data)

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

XM = lambda n: 'wolfwalkers:' + n
SOLID_TOPS = {M('hay_block'), M('barrel'), M('bookshelf'), M('crafting_table'), M('fletching_table'), M('target'),
              M('loom'), M('furnace'), M('white_wool'), M('amethyst_block'), M('stripped_oak_log')}

def build_house_decor(role, st, t, x0, x1, D):
    """The December interior of a house, written in the HOUSE frame (door at the north) and saved as
    christmas/house_<role>.nbt. The template is as wide as a house and its y 0 is the house's y 1; the mod puts
    its centre column on the marker at (3, 2, (D+1)//2). Only free cells are used, so furniture is never replaced
    (carpets are the one exception: a toy on a carpet simply replaces that piece)."""
    cx = 3; xi0, xi1 = x0 + 1, x1 - 1
    d = Tpl(7, 4, D + 1)
    rnd = random.Random(500 + st['role'])
    def free(x, y, z):
        b = t.b.get((x, y, z))
        return (b is None or b[0].endswith('_carpet')) and (x, y - 1, z) not in d.b     # not already used by the decoration (template y = house y - 1)
    def inside(x, y, z): return xi0 <= x <= xi1 and 2 <= z <= D - 1 and 1 <= y <= 3
    def put(x, y, z, name, **props):
        if inside(x, y, z) and free(x, y, z):
            d.set(x, y - 1, z, name, **props); return True
        return False
    # a little table (a barrel) with the pan de pascua, toys and candles on the floor around it
    if put(cx, 1, 4, M('barrel'), facing='up', open=False):
        d.set(cx, 1, 4, XM('pan_de_pascua'), slices=4)
    toys = [XM('wooden_horse'), XM('wooden_train'), XM('wooden_blocks')]; rnd.shuffle(toys)
    ring = [(cx - 1, 4), (cx + 1, 4), (cx - 1, 5), (cx + 1, 5), (cx - 1, 3), (cx + 1, 3)]
    things = [XM('christmas_candles')] + toys + [XM('christmas_candles')]
    for (x, z), name in zip(ring, things):
        put(x, 1, z, name, facing=rnd.choice(['north', 'east', 'south', 'west']))
    # two nutcrackers guard the door from the inside
    for x in (cx - 1, cx + 1): put(x, 1, 2, XM('nutcracker'), facing='north')
    # baubles on top of the furniture
    colours = ['red', 'gold', 'blue']; placed = 0
    for z in range(2, D):
        for x in range(xi0, xi1 + 1):
            for y in (2, 3):
                below = t.b.get((x, y - 1, z))
                if placed < 3 and below and below[0] in SOLID_TOPS and put(x, y, z, XM('christmas_bauble_' + colours[placed]), hanging=False):
                    placed += 1
    # stockings along the back wall by the hearth, garlands on the back wall and over the door
    for i, x in enumerate((xi1, xi1 - 1, xi1 - 2)):
        if x >= xi0 and (x, 2, D) in t.b:
            put(x, 2, D - 1, XM('stocking_red' if i % 2 == 0 else 'stocking_green'), facing='north')
    for x in range(xi0, xi1 + 1):
        if (x, 3, D) in t.b: put(x, 3, D - 1, XM('christmas_garland'), facing='north')
    for x in (cx - 1, cx, cx + 1):
        if (x, 3, 1) in t.b: put(x, 3, 2, XM('christmas_garland'), facing='south')
    d.save('house_' + role, XMAS)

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
    t.set(cx - 2, 2, 0, MARKER, kind='door_tree', facing='north')   # invisible; Christmas decoration slot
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
    # invisible Christmas slots (December only): a garland over the door and the decorated interior
    t.set(cx, 4, 0, MARKER, kind='door_garland', facing='north')
    t.set(cx, 2, (D + 1) // 2, MARKER, kind='house_' + role, facing='north')
    build_house_decor(role, st, t, x0, x1, D)
    t.entity(cx, 1, 3, {'id': ('string', 'wolfwalkers:wolfwalker'), 'Role': ('int', st['role']),
                        'PersistenceRequired': ('byte', 1)})
    t.save('house_' + role)
    return t

def build_plaza():
    rnd = random.Random(77); S = 17; c = 8
    t = Tpl(S, 6, S)
    floor = [(45, M('dirt_path')), (25, M('coarse_dirt')), (15, M('podzol')), (10, M('cobblestone')), (5, M('mossy_cobblestone'))]
    for x in range(S):
        for z in range(S):
            if math.hypot(x - c, z - c) <= 8.6: t.set(x, 0, z, pick(rnd, floor))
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
    for (x, z) in [(3, 3), (13, 3), (3, 13), (13, 13)]:
        for y in range(1, rnd.choice([3, 4]) + 1): t.set(x, y, z, M('mossy_cobblestone_wall'))
        t.set(x + 1, 1, z, M('moss_carpet'))
    # lantern posts
    for (x, z) in [(5, 5), (11, 5), (5, 11), (11, 11)]:
        t.set(x, 1, z, M('spruce_fence')); t.set(x, 2, z, M('lantern'), hanging=False)
    # fallen autumn leaves
    for x in range(S):
        for z in range(S):
            if (x, z) in [(c, c)] or not t.b.get((x, 0, z)): continue
            if (x, 1, z) in t.b: continue
            if math.hypot(x - c, z - c) <= 7.2 and rnd.random() < 0.22: t.set(x, 1, z, rnd.choice(CARPETS))
    # invisible Christmas slots: the nativity scene at the centre, a tree on the east side (see FestiveDecorEvents)
    t.set(c, 2, c, MARKER, kind='nativity', facing='south')
    t.set(14, 2, c, MARKER, kind='tree', facing='south')
    # jigsaw slots: 2 per side
    slots = [(16, 4, 'east_up'), (16, 12, 'east_up'), (0, 4, 'west_up'), (0, 12, 'west_up'),
             (4, 0, 'north_up'), (12, 0, 'north_up'), (4, 16, 'south_up'), (12, 16, 'south_up')]
    for (x, z, o) in slots:
        nbt, orient = jig('wolfwalkers:plaza_slot', 'wolfwalkers:house_door', 'wolfwalkers:wild_village/houses', M('dirt_path'), o)
        t.set(x, 0, z, M('jigsaw'), nbt=nbt, orientation=orient)
        # clear carpets that would sit on a slot
        t.b.pop((x, 1, z), None)
    t.save('plaza')

for i, role in enumerate(STYLES): build_house(role, 1000 + i * 31)
build_plaza()

# ---------------- Christmas templates (placed by the mod only in December) ----------------
def build_door_tree():
    t = Tpl(1, 3, 1)
    t.set(0, 0, 0, M('spruce_leaves'), persistent=True); t.set(0, 1, 0, M('spruce_leaves'), persistent=True)
    t.set(0, 2, 0, M('red_candle'), candles=1, lit=True, waterlogged=False)
    t.save('door_tree', XMAS)

def build_tree():
    rnd = random.Random(404); t = Tpl(5, 8, 5)
    for y in range(0, 5): t.set(2, y, 2, M('spruce_log'), axis='y')
    ornaments = [(6, M('shroomlight')), (3, M('red_wool')), (2, M('gold_block'))]
    def leaf(x, y, z):
        if rnd.random() < 0.16: t.set(x, y, z, pick(rnd, ornaments))
        else: t.set(x, y, z, M('spruce_leaves'), persistent=True)
    for y in (1, 2):
        for x in range(5):
            for z in range(5):
                if abs(x - 2) == 2 and abs(z - 2) == 2: continue
                if (x, z) == (2, 2): continue
                leaf(x, y, z)
    for y in (3, 4):
        for x in (1, 2, 3):
            for z in (1, 2, 3):
                if (x, z) != (2, 2): leaf(x, y, z)
    t.set(2, 5, 2, M('spruce_leaves'), persistent=True)
    t.set(2, 6, 2, M('glowstone'))                                  # the star
    for (x, z) in [(1, 2), (3, 2), (2, 1), (3, 3), (1, 3)]: t.set(x, 0, z, 'wolfwalkers:gift_box')
    # wooden toys and two nutcrackers at the foot of the tree, baubles hanging from the lowest branches
    t.set(0, 0, 2, 'wolfwalkers:nutcracker', facing='east'); t.set(4, 0, 2, 'wolfwalkers:nutcracker', facing='west')
    t.set(0, 0, 0, 'wolfwalkers:wooden_horse', facing='south'); t.set(4, 0, 4, 'wolfwalkers:wooden_train', facing='north')
    t.set(4, 0, 0, 'wolfwalkers:wooden_blocks', facing='west'); t.set(0, 0, 4, 'wolfwalkers:christmas_candles', facing='north')
    outer = [(0, 1), (0, 3), (4, 1), (4, 3), (1, 0), (3, 0), (1, 4), (3, 4), (2, 0), (2, 4)]
    for i, (x, z) in enumerate(outer):
        t.set(x, 0, z, 'wolfwalkers:christmas_bauble_' + ['red', 'gold', 'blue'][i % 3], hanging=True)
    t.save('tree', XMAS)

def villager(x, z, yaw, name):
    return dict(x=x, z=z, nbt={'id': ('string', 'minecraft:villager'), 'NoAI': ('byte', 1), 'Silent': ('byte', 1),
        'Invulnerable': ('byte', 1), 'PersistenceRequired': ('byte', 1),
        'CustomName': ('string', '{"text":"%s"}' % name),
        'VillagerData': ('compound', {'type': ('string', 'minecraft:plains'), 'profession': ('string', 'minecraft:none'), 'level': ('int', 1)}),
        'Rotation': ('list', ('float', [float(yaw), 0.0]))})

def animal(kind, yaw):
    return {'id': ('string', 'minecraft:' + kind), 'NoAI': ('byte', 1), 'Silent': ('byte', 1),
            'Invulnerable': ('byte', 1), 'PersistenceRequired': ('byte', 1),
            'Rotation': ('list', ('float', [float(yaw), 0.0]))}

def build_nativity():
    """A small open stable (front = +z / south): straw, a manger with a glowing candle, Mary, Joseph, an ox,
    a donkey, three sheep, a star on the thatch and a campfire."""
    t = Tpl(7, 6, 7)
    for (x, z) in [(1, 1), (5, 1), (1, 4), (5, 4)]:
        for y in range(3): t.set(x, y, z, M('spruce_log'), axis='y')
    for x in (2, 3, 4):
        for y in range(3): t.set(x, y, 1, M('spruce_planks'))
    for z in (2, 3):
        t.set(1, 0, z, M('spruce_fence'), north=False, south=False, east=False, west=False, waterlogged=False)
        t.set(5, 0, z, M('spruce_fence'), north=False, south=False, east=False, west=False, waterlogged=False)
    for x in range(7):
        for z in range(6): t.set(x, 3, z, M('spruce_slab'), type='bottom', waterlogged=False)
    for x in range(1, 6):
        for z in range(1, 5): t.set(x, 4, z, M('hay_block'), axis='y')
    for (x, z) in [(3, 2), (2, 2), (4, 2), (3, 1), (3, 3)]: t.set(x, 5, z, M('glowstone'))       # the star
    for x in (2, 3, 4):                                                                          # straw on the floor
        for z in (3, 4):
            t.set(x, 0, z, M('yellow_carpet'))
    t.set(3, 0, 2, M('hay_block'), axis='y')                                                     # the manger
    t.set(3, 1, 2, M('yellow_candle'), candles=1, lit=True, waterlogged=False)                   # the light of the child
    t.set(3, 2, 3, M('lantern'), hanging=True)
    t.set(1, 1, 2, 'wolfwalkers:christmas_candles', facing='south'); t.set(5, 1, 2, 'wolfwalkers:christmas_candles', facing='south')
    for x in (2, 3, 4): t.set(x, 2, 2, 'wolfwalkers:christmas_garland', facing='south')
    for x, c in [(2, 'red'), (3, 'gold'), (4, 'blue')]: t.set(x, 2, 4, 'wolfwalkers:christmas_bauble_' + c, hanging=True)
    t.set(6, 0, 6, M('campfire'), lit=True, facing='north', signal_fire=False, waterlogged=False)
    v = villager(2, 3, -135, 'María'); t.entity(2, 0, 3, v['nbt'])
    v = villager(4, 3, 135, 'José');  t.entity(4, 0, 3, v['nbt'])
    t.entity(2, 0, 2, animal('cow', -90)); t.entity(4, 0, 2, animal('donkey', 90))
    for (x, z) in [(2, 5), (4, 5), (3, 6)]: t.entity(x, 0, z, animal('sheep', 0))
    t.save('nativity', XMAS)

def build_door_garland():
    """Three garland blocks on the front wall above the door (house frame: the garland looks NORTH, away from the wall)."""
    t = Tpl(3, 1, 1)
    for x in range(3): t.set(x, 0, 0, 'wolfwalkers:christmas_garland', facing='north')
    t.save('door_garland', XMAS)

build_door_tree(); build_tree(); build_nativity(); build_door_garland()
print("structures written to", OUT)
