"""Paints the 16x16 Pan de Pascua item texture (dark loaf with glaze and candied fruit). Run: python3 generate_pan_de_pascua.py"""
import struct, zlib, os, random
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src/main/resources/assets/wolfwalkers/textures/item/pan_de_pascua.png")

def write_png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(c for p in row for c in p) for row in px)
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) \
         + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    open(path, "wb").write(data)

rnd = random.Random(1612)
img = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
CRUST, CRUST_D, CRUST_L = (120, 70, 34), (84, 46, 22), (156, 98, 48)
CRUMB, GLAZE = (168, 108, 58), (250, 246, 236)
FRUIT = [(196, 40, 52), (60, 150, 70), (236, 150, 40), (250, 214, 90)]

def put(x, y, c): img[y][x] = (*c, 255)

# loaf silhouette: x 1..14, domed top between y 4..5, base at y 13
for y in range(4, 14):
    inset = {4: 4, 5: 2, 6: 1}.get(y, 0)
    for x in range(1 + inset, 15 - inset):
        edge = x in (1 + inset, 14 - inset) or y == 13
        c = CRUST_D if edge else CRUST
        if y == 13: c = CRUST_D
        elif y >= 11: c = CRUST
        n = rnd.randint(-6, 6)
        put(x, y, tuple(max(0, min(255, v + n)) for v in c))
# lighter shoulder along the top-left
for x in range(5, 11): put(x, 4, CRUST_L)
# white sugar glaze drizzled over the top
for x in range(4, 12):
    put(x, 5 if x % 2 else 6, GLAZE)
for x in (3, 7, 12): put(x, 7, GLAZE)
# candied fruit and nuts scattered on the sides
for x, y, i in [(3, 9, 0), (6, 8, 1), (9, 10, 2), (12, 8, 3), (5, 11, 3), (10, 7, 0), (8, 12, 1), (13, 11, 2), (2, 11, 1)]:
    put(x, y, FRUIT[i])
# a cut slice showing the crumb on the right end
for y in range(8, 13): put(14, y, CRUMB)
write_png(OUT, 16, 16, img)
print("pan_de_pascua.png written")
