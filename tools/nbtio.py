"""Lector y escritor mínimo de NBT (sin dependencias) para plantillas de estructura. Conserva los tipos exactos:
cada valor es un T(tipo, valor) para poder releer, modificar y volver a escribir un .nbt sin cambiar nada más."""
import gzip, struct

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTE_ARRAY, STRING, LIST, COMPOUND, INT_ARRAY, LONG_ARRAY = range(13)


class T:
    __slots__ = ("t", "v", "lt")

    def __init__(self, t, v, lt=None):
        self.t, self.v, self.lt = t, v, lt      # lt = tipo de los elementos si es una lista

    def __repr__(self):
        return f"T({self.t},{self.v!r})"


def byte(v): return T(BYTE, v)
def short(v): return T(SHORT, v)
def integer(v): return T(INT, v)
def long_(v): return T(LONG, v)
def double(v): return T(DOUBLE, v)
def string(v): return T(STRING, v)
def compound(d=None): return T(COMPOUND, d if d is not None else {})
def lst(items, item_type): return T(LIST, items, item_type)
def int_array(v): return T(INT_ARRAY, list(v))


def loads(buf):
    pos = [0]

    def u(fmt):
        n = struct.calcsize(fmt)
        v = struct.unpack_from(fmt, buf, pos[0])[0]
        pos[0] += n
        return v

    def text():
        n = u(">H")
        s = buf[pos[0]:pos[0] + n].decode("utf-8")
        pos[0] += n
        return s

    def payload(t):
        if t == BYTE: return T(t, u(">b"))
        if t == SHORT: return T(t, u(">h"))
        if t == INT: return T(t, u(">i"))
        if t == LONG: return T(t, u(">q"))
        if t == FLOAT: return T(t, u(">f"))
        if t == DOUBLE: return T(t, u(">d"))
        if t == BYTE_ARRAY:
            n = u(">i"); v = buf[pos[0]:pos[0] + n]; pos[0] += n; return T(t, v)
        if t == STRING: return T(t, text())
        if t == LIST:
            it = u(">b"); n = u(">i")
            return T(t, [payload(it) for _ in range(n)], it)
        if t == COMPOUND:
            d = {}
            while True:
                tt = u(">b")
                if tt == END: return T(t, d)
                k = text(); d[k] = payload(tt)
        if t == INT_ARRAY:
            n = u(">i"); return T(t, [u(">i") for _ in range(n)])
        if t == LONG_ARRAY:
            n = u(">i"); return T(t, [u(">q") for _ in range(n)])
        raise ValueError(t)

    t = u(">b"); text()
    return payload(t)


def dumps(root):
    out = bytearray()

    def text(s):
        b = s.encode("utf-8"); out.extend(struct.pack(">H", len(b))); out.extend(b)

    def payload(x):
        t = x.t
        if t == BYTE: out.extend(struct.pack(">b", x.v))
        elif t == SHORT: out.extend(struct.pack(">h", x.v))
        elif t == INT: out.extend(struct.pack(">i", x.v))
        elif t == LONG: out.extend(struct.pack(">q", x.v))
        elif t == FLOAT: out.extend(struct.pack(">f", x.v))
        elif t == DOUBLE: out.extend(struct.pack(">d", x.v))
        elif t == BYTE_ARRAY: out.extend(struct.pack(">i", len(x.v))); out.extend(x.v)
        elif t == STRING: text(x.v)
        elif t == LIST:
            out.extend(struct.pack(">b", x.lt if x.v else END if x.lt is None else x.lt)); out.extend(struct.pack(">i", len(x.v)))
            for i in x.v: payload(i)
        elif t == COMPOUND:
            for k, v in x.v.items():
                out.extend(struct.pack(">b", v.t)); text(k); payload(v)
            out.append(0)
        elif t == INT_ARRAY:
            out.extend(struct.pack(">i", len(x.v)))
            for i in x.v: out.extend(struct.pack(">i", i))
        elif t == LONG_ARRAY:
            out.extend(struct.pack(">i", len(x.v)))
            for i in x.v: out.extend(struct.pack(">q", i))
        else: raise ValueError(t)

    out.extend(struct.pack(">b", root.t)); text("")
    payload(root)
    return bytes(out)


def load_file(path):
    return loads(gzip.open(path).read())


def save_file(path, root):
    with gzip.GzipFile(path, "wb", mtime=0) as f:
        f.write(dumps(root))


# ------------------------------------------------------------------ plantillas de estructura
def block_state(name, props=None):
    d = {"Name": string(name)}
    if props:
        d["Properties"] = compound({k: string(str(v)) for k, v in props.items()})
    return compound(d)


class Template:
    """Una plantilla .nbt de estructura (DataVersion 3465 = 1.20.1)."""
    DATA_VERSION = 3465

    def __init__(self, sx, sy, sz):
        self.size = (sx, sy, sz)
        self.blocks = {}       # (x,y,z) -> (nombre, props dict, nbt T compound | None)
        self.entities = []     # (x, y, z, nbt dict)

    def set(self, x, y, z, block, nbt=None):
        if not (0 <= x < self.size[0] and 0 <= y < self.size[1] and 0 <= z < self.size[2]):
            raise ValueError(f"fuera de la plantilla: {(x, y, z)} en {self.size}")
        name, props = parse(block)
        self.blocks[(x, y, z)] = (name, props, nbt)

    def fill(self, x1, y1, z1, x2, y2, z2, block):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.set(x, y, z, block)

    def shell(self, x1, y1, z1, x2, y2, z2, block):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    if x in (x1, x2) or y in (y1, y2) or z in (z1, z2):
                        self.set(x, y, z, block)

    def add_entity(self, x, y, z, nbt):
        self.entities.append((x, y, z, nbt))

    def to_root(self):
        palette, index, blocks = [], {}, []
        for (x, y, z), (name, props, nbt) in sorted(self.blocks.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
            key = (name, tuple(sorted(props.items())))
            if key not in index:
                index[key] = len(palette)
                palette.append(block_state(name, props))
            entry = {"pos": lst([integer(x), integer(y), integer(z)], INT), "state": integer(index[key])}
            if nbt is not None:
                entry["nbt"] = nbt
            blocks.append(compound(entry))
        ents = []
        for x, y, z, nbt in self.entities:
            ents.append(compound({
                "pos": lst([double(x + 0.5), double(y), double(z + 0.5)], DOUBLE),
                "blockPos": lst([integer(int(x)), integer(int(y)), integer(int(z))], INT),
                "nbt": nbt}))
        return compound({
            "size": lst([integer(s) for s in self.size], INT),
            "palette": lst(palette, COMPOUND),
            "blocks": lst(blocks, COMPOUND),
            "entities": lst(ents, COMPOUND),
            "DataVersion": integer(self.DATA_VERSION)})

    def save(self, path):
        save_file(path, self.to_root())


def parse(block):
    import re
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
