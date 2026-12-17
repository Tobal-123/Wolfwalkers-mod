"""Pequeña librería para escribir plantillas de estructura (.nbt) de Minecraft 1.20.1 (DataVersion 3465) desde Python."""
import re
import nbtlib
from nbtlib import tag

DATA_VERSION = 3465
CONNECTS = ("_fence", "iron_bars")
SOLID = ("planks", "log", "stone", "bricks", "cobblestone", "mud", "wool", "deepslate", "tuff", "hay_block", "bone_block", "terracotta")


def parse(block):
    m = re.match(r"([a-z0-9_:]+)(?:\[(.*)\])?$", block)
    name = m.group(1)
    if ":" not in name:
        name = "minecraft:" + name
    props = {}
    if m.group(2):
        for kv in m.group(2).split(","):
            k, v = kv.split("=")
            props[k] = v
    return name, props


class Piece:
    def __init__(self, sx, sy, sz):
        self.size = (sx, sy, sz)
        self.blocks = {}      # (x,y,z) -> (name, props, nbt|None)
        self.entities = []
        self.jigsaws = []

    # --- drawing -------------------------------------------------------
    def set(self, x, y, z, block, nbt=None):
        if not (0 <= x < self.size[0] and 0 <= y < self.size[1] and 0 <= z < self.size[2]):
            raise ValueError(f"fuera de la pieza: {(x, y, z)} en {self.size}")
        name, props = parse(block)
        self.blocks[(x, y, z)] = (name, props, nbt)

    def fill(self, x1, y1, z1, x2, y2, z2, block):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.set(x, y, z, block)

    def shell(self, x1, y1, z1, x2, y2, z2, block):
        """Solo las caras exteriores de la caja."""
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    if x in (x1, x2) or y in (y1, y2) or z in (z1, z2):
                        self.set(x, y, z, block)

    def ring(self, x1, y, z1, x2, z2, block):
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                if x in (x1, x2) or z in (z1, z2):
                    self.set(x, y, z, block)

    def scatter(self, rng, cells, block, chance):
        for c in cells:
            if rng.random() < chance:
                self.set(*c, block)

    def resident(self, x, y, z, role):
        self.entities.append((x + 0.5, y, z + 0.5, {"id": "wolfwalkers:wolfwalker", "Role": role}))

    def jigsaw(self, x, y, z, orient, name, target, pool, final="minecraft:air"):
        self.set(x, y, z, f"jigsaw[orientation={orient}]", nbt={"name": name, "target": target, "pool": pool, "final_state": final, "joint": "aligned"})

    def chest_with(self, x, y, z, facing, items):
        self.set(x, y, z, f"chest[facing={facing}]", nbt={"Items": items})

    # --- saving --------------------------------------------------------
    def _connect(self):
        """Valla / barrotes: conectan con vecinos del mismo tipo o bloques sólidos (la plantilla no recalcula las conexiones)."""
        for (x, y, z), (name, props, nbt) in list(self.blocks.items()):
            if not (name.endswith(CONNECTS[0]) or name.endswith(CONNECTS[1])):
                continue
            for key, (dx, dz) in {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}.items():
                other = self.blocks.get((x + dx, y, z + dz))
                ok = False
                if other:
                    n = other[0]
                    ok = n.endswith(CONNECTS[0]) or n.endswith(CONNECTS[1]) or any(s in n for s in SOLID)
                props[key] = "true" if ok else "false"

    def save(self, path):
        self._connect()
        palette, index, blocks = [], {}, []
        for (x, y, z), (name, props, nbt) in sorted(self.blocks.items()):
            key = (name, tuple(sorted(props.items())))
            if key not in index:
                index[key] = len(palette)
                entry = tag.Compound({"Name": tag.String(name)})
                if props:
                    entry["Properties"] = tag.Compound({k: tag.String(v) for k, v in props.items()})
                palette.append(entry)
            b = tag.Compound({"pos": tag.List[tag.Int]([x, y, z]), "state": tag.Int(index[key])})
            if nbt is not None:
                b["nbt"] = to_nbt(dict(nbt, id=nbt.get("id", "minecraft:jigsaw" if name == "minecraft:jigsaw" else name)))
            blocks.append(b)
        ents = []
        for (x, y, z, data) in self.entities:
            ents.append(tag.Compound({
                "pos": tag.List[tag.Double]([x, float(y), z]),
                "blockPos": tag.List[tag.Int]([int(x), int(y), int(z)]),
                "nbt": to_nbt(dict(data, PersistenceRequired=1)),
            }))
        root = tag.Compound({
            "DataVersion": tag.Int(DATA_VERSION),
            "size": tag.List[tag.Int](list(self.size)),
            "palette": tag.List[tag.Compound](palette),
            "blocks": tag.List[tag.Compound](blocks),
            "entities": tag.List[tag.Compound](ents),
        })
        nbtlib.File(root, gzipped=True).save(path)
        return len(blocks)


def to_nbt(value):
    if isinstance(value, tag.Base):
        return value
    if isinstance(value, bool):
        return tag.Byte(int(value))
    if isinstance(value, int):
        return tag.Int(value)
    if isinstance(value, float):
        return tag.Double(value)
    if isinstance(value, str):
        return tag.String(value)
    if isinstance(value, dict):
        return tag.Compound({k: to_nbt(v) for k, v in value.items()})
    if isinstance(value, (list, tuple)):
        items = [to_nbt(v) for v in value]
        return tag.List[type(items[0])](items) if items else tag.List[tag.Compound]([])
    raise TypeError(type(value))


def item(slot, item_id, count, extra=None):
    d = {"Slot": tag.Byte(slot), "id": item_id, "Count": tag.Byte(count)}
    if extra:
        d["tag"] = extra
    return d


def diary(slot, title, key):
    """Libro firmado cuyo texto se traduce en el cliente (claves book.wolfwalkers.diary.N)."""
    page = '{"translate":"%s"}' % key
    return item(slot, "minecraft:written_book", 1, {"title": title, "author": "?", "pages": [page]})
