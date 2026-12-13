"""Generates the procedural textures (wolf coats, eyes, soup, effect icons).
The brooch, the Spirit Bloom and the title-screen panorama come from your own art and are NOT touched here.
Replace any PNG with your own art whenever you like (wolves use the vanilla 64x32 wolf UV layout)."""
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
def clamp(v): return max(0, min(255, int(v)))
def mix(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))
def mul(c, k): return tuple(v * k for v in c)

# ---------------- wolf UV layout (vanilla 1.20.1 WolfModel) ----------------
BOXES = [  # name, u, v, w, h, d
    ("body", 18, 14, 6, 9, 6), ("mane", 21, 0, 8, 6, 7), ("head", 0, 0, 6, 6, 4),
    ("ear", 16, 14, 2, 2, 1), ("nose", 0, 10, 3, 3, 4), ("leg", 0, 18, 2, 8, 2), ("tail", 9, 18, 2, 8, 2)]

def face_rects(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "left": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "right": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

OWNER = {}
for name, u, v, w, h, d in BOXES:
    for face, (fx, fy, fw, fh) in face_rects(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                OWNER[(fx + x, fy + y)] = (name, face, x, y, fw, fh)

COATS = {
    #            base            belly            dark            eye             tip
    "ash":     ((150,150,158), (208,208,214), (92, 92,104), (225,165, 45), (70, 70, 80)),
    "timber":  ((142,116, 84), (218,198,160), (92, 72, 52), (225,165, 45), (80, 60, 44)),
    "snowy":   ((236,239,244), (255,255,255), (196,206,222), (110,190,235), (170,185,205)),
    "black":   (( 58, 58, 66), (128,122,128), (30, 30, 36), (150,215,245), (20, 20, 24)),
    "russet":  ((186,102, 52), (242,208,162), (128, 64, 30), (230,200, 60), (60, 36, 24)),
    "spotted": ((236,230,220), (255,252,244), (38, 34, 36), (225,165, 45), (38, 34, 36)),
    "striped": ((216,190,140), (246,236,206), (108, 84, 54), (200,140, 40), (90, 70, 46)),
    "golden":  ((232,182, 52), (255,238,165), (190,136, 26), (90,190,255), (255,246,200)),
}

def paint(name, seed):
    base, belly, dark, eye, tip = COATS[name]
    rnd = random.Random(seed)
    img = blank(64, 32)
    for (x, y), (box, face, lx, ly, fw, fh) in OWNER.items():
        t = ly / max(1, fh - 1)
        c = base
        if face == "bottom": c = belly
        elif face == "top": c = mul(base, 0.92)
        else:
            lower = 0.62 if box in ("body", "leg", "tail") else 0.70
            if t > lower: c = mix(base, belly, min(1, (t - lower) / (1 - lower) * 1.4))
            if box == "head" and face == "front" and t > 0.55: c = mix(base, belly, 0.8)
        if box == "mane": c = mix(c, belly, 0.35 if name != "black" else 0.25)
        if box == "tail" and t > 0.78: c = tip
        if box == "leg" and t > 0.88 and name in ("ash", "timber", "russet", "striped"): c = mix(c, dark, 0.45)
        if box == "ear" and face == "front": c = dark
        # patterns
        if name == "striped" and box in ("body", "mane", "leg", "tail") and face in ("left", "right", "top", "back") and t < 0.82:
            if (lx + (ly // 3)) % 3 == 0 and rnd.random() < 0.85: c = dark
        if name == "spotted" and face != "bottom":
            h = ((x // 2) * 73856093 ^ (y // 2) * 19349663 ^ seed) % 9
            if h == 0: c = dark
            elif h == 1: c = (206, 128, 58)
        if name == "golden" and rnd.random() < 0.07: c = (255, 248, 205)
        n = rnd.randint(-9, 9)
        img[y][x] = (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255)
    # unowned pixels stay opaque base so no gaps ever show
    for y in range(32):
        for x in range(64):
            if img[y][x] == T: img[y][x] = (base[0], base[1], base[2], 255)
    # eyes, in the 2-pixel-tall design: [dark frame][white][iris] on each side of the face
    # (head front face starts at x=4,y=4; the frame sits on the side faces at x=3 and x=10)
    brow_k = 0.5 if name == "snowy" else 0.8
    brow = (clamp(dark[0] * brow_k), clamp(dark[1] * brow_k), clamp(dark[2] * brow_k), 255)
    for (iris_x, white_x, frame_x) in ((5, 4, 3), (8, 9, 10)):
        for ey in (6, 7):
            img[ey][frame_x] = brow
            img[ey][white_x] = (255, 255, 255, 255)
            img[ey][iris_x] = (eye[0], eye[1], eye[2], 255)
        img[5][white_x] = brow
        img[5][iris_x] = brow
    # nose (front face at x=4..6, y=14..16)
    for (nx, ny) in [(4, 14), (5, 14), (6, 14), (5, 15)]:
        img[ny][nx] = (28, 24, 24, 255)
    return img

for i, name in enumerate(COATS):
    if name == "golden": continue  # gold is exclusive to the Spirit Wolf
    write_png(OUT + f"/entity/wolf/{name}.png", 64, 32, paint(name, 11 + i * 7))
write_png(OUT + "/entity/spirit_wolf.png", 64, 32, paint("golden", 11 + 7 * 7))

# eye glow overlay (tinted in code)
eyes = blank(64, 32)
for ex in (5, 8):
    eyes[6][ex] = (255, 255, 255, 255)
    eyes[7][ex] = (255, 255, 255, 255)
write_png(OUT + "/entity/wolf/eyes.png", 64, 32, eyes)

# ---------------- items / icons ----------------
s = blank(16, 16)
for y in range(5, 15):
    for x in range(4, 12): s[y][x] = (110, 190, 120, 255) if y > 7 else (170, 140, 90, 255)
for x in range(5, 11): s[3][x] = s[4][x] = (140, 100, 60, 255)
for y in range(8, 14):
    for x in range(5, 11): s[y][x] = (90, 170, 110, 255) if (x + y) % 3 else (150, 225, 160, 255)
write_png(OUT + "/item/healing_salve.png", 16, 16, s)

# peace soup: wooden bowl, creamy broth with purple petals
p = blank(16, 16)
for y in range(7, 13):
    for x in range(2, 14):
        dx, dy = (x - 7.5) / 6.2, (y - 7.0) / 5.5
        if dx * dx + dy * dy <= 1.0:
            p[y][x] = (110, 74, 44, 255) if y >= 10 else (236, 214, 150, 255)
for x in range(3, 13): p[8][x] = (240, 222, 164, 255)
for (x, y) in [(5, 8), (7, 9), (9, 8), (10, 9), (6, 8)]: p[y][x] = (150, 80, 200, 255)
for (x, y) in [(8, 8), (4, 9)]: p[y][x] = (255, 230, 110, 255)
for x in range(4, 12): p[13][x] = (90, 60, 36, 255)
for (x, y) in [(6, 4), (7, 3), (9, 5), (8, 2)]: p[y][x] = (235, 235, 245, 150)
write_png(OUT + "/item/peace_soup.png", 16, 16, p)

e = blank(18, 18)
def disc(cx, cy, r, col):
    for y in range(18):
        for x in range(18):
            if math.hypot(x - cx, y - cy) <= r: e[y][x] = col
c = (150, 205, 255, 255)
disc(9, 11.5, 4, c); disc(4.5, 7, 2, c); disc(8, 4, 2, c); disc(12.5, 4.5, 2, c); disc(14, 8.5, 2, c)
write_png(OUT + "/mob_effect/wolf_form.png", 18, 18, e)

h = blank(18, 18)  # peace icon: heart
for y in range(18):
    for x in range(18):
        u, v = (x - 8.5) / 6.5, -(y - 8.0) / 6.5
        if (u * u + v * v - 1) ** 3 - u * u * v ** 3 <= 0: h[y][x] = (255, 170, 205, 255)
write_png(OUT + "/mob_effect/peace.png", 18, 18, h)
ev = blank(18, 18)  # evil eye icon: a dark almond with a red slit pupil
for y in range(18):
    for x in range(18):
        u, v = (x - 8.5) / 7.5, (y - 8.5) / 4.2
        if u * u + v * v <= 1.0 and abs(v) <= 1.0 - u * u * 0.9:
            ev[y][x] = (236, 226, 214, 255)
for y in range(5, 13):
    for x in range(7, 11):
        if math.hypot(x - 8.5, (y - 8.5) * 0.55) <= 2.0: ev[y][x] = (150, 24, 40, 255)
for y in range(6, 12): ev[y][8] = (20, 6, 10, 255); ev[y][9] = (20, 6, 10, 255)
for x in range(2, 16):
    for y in (4, 13):
        if ev[y][x] == T and x in range(4, 14): ev[y][x] = (90, 26, 58, 255)
write_png(OUT + "/mob_effect/evil_eye.png", 18, 18, ev)
print("textures written")
