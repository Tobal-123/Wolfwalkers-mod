"""Generates the placeholder textures. Replace the PNGs with your own art any time."""
import struct, zlib, math, os, random
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src/main/resources/assets/wolfwalkers/textures")

def write_png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(c for p in row for c in p) for row in px)
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) \
         + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "wb").write(data)

T = (0, 0, 0, 0)
def blank(w, h): return [[T] * w for _ in range(h)]

# brooch: gold ring, pale-blue centre, wolf-ear points
g = blank(16, 16)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 8.5)
        if 4.5 <= d <= 6.5: g[y][x] = (222, 170, 40, 255) if (x + y) % 5 else (255, 215, 90, 255)
        elif d < 4.5: g[y][x] = (150, 205, 245, 255)
for (x, y) in [(3,2),(4,2),(3,3),(4,3),(5,3),(4,4),(12,2),(11,2),(12,3),(11,3),(10,3),(11,4)]:
    g[y][x] = (200, 150, 30, 255)
for (x, y) in [(6,8),(9,8)]: g[y][x] = (40, 80, 140, 255)
g[10][7] = g[10][8] = (40, 80, 140, 255)
write_png(OUT + "/item/wolfwalker_brooch.png", 16, 16, g)

# healing salve: little jar
s = blank(16, 16)
for y in range(5, 15):
    for x in range(4, 12):
        s[y][x] = (110, 190, 120, 255) if y > 7 else (170, 140, 90, 255)
for x in range(5, 11): s[3][x] = s[4][x] = (140, 100, 60, 255)
for y in range(8, 14):
    for x in range(5, 11): s[y][x] = (90, 170, 110, 255) if (x + y) % 3 else (150, 225, 160, 255)
write_png(OUT + "/item/healing_salve.png", 16, 16, s)

# spirit bloom
b = blank(16, 16)
for y in range(8, 16): b[y][8] = (60, 150, 70, 255)
for (x, y) in [(6,11),(7,10),(9,12),(10,11)]: b[y][x] = (70, 170, 80, 255)
for (x, y) in [(8,3),(8,4),(8,5),(6,5),(7,5),(9,5),(10,5),(7,4),(9,4),(7,6),(9,6),(8,6),(6,6),(10,6)]:
    b[y][x] = (170, 225, 255, 255)
for (x, y) in [(8,4),(8,5)]: b[y][x] = (255, 245, 150, 255)
for (x, y) in [(5,5),(11,5),(8,2),(8,7)]: b[y][x] = (120, 190, 250, 255)
write_png(OUT + "/block/spirit_bloom.png", 16, 16, b)

# effect icon 18x18: paw print
e = blank(18, 18)
def disc(cx, cy, r, col):
    for y in range(18):
        for x in range(18):
            if math.hypot(x - cx, y - cy) <= r: e[y][x] = col
c = (150, 205, 255, 255)
disc(9, 11.5, 4, c); disc(4.5, 7, 2, c); disc(8, 4, 2, c); disc(12.5, 4.5, 2, c); disc(14, 8.5, 2, c)
write_png(OUT + "/mob_effect/wolf_form.png", 18, 18, e)

# spirit wolf (64x32 vanilla wolf layout): pale blue-white fur with a soft glow gradient
random.seed(7)
w = blank(64, 32)
for y in range(32):
    for x in range(64):
        n = random.randint(-10, 10)
        base = (205 + n, 228 + n, 248, 255) if (x // 2 + y // 2) % 7 else (175 + n, 205 + n, 240, 255)
        w[y][x] = tuple(max(0, min(255, v)) for v in base[:3]) + (255,)
write_png(OUT + "/entity/spirit_wolf.png", 64, 32, w)
print("textures written")
