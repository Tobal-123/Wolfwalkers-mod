"""Generates the art of the Pack Totem and the Moon Book (needs Pillow: pip install pillow).
 - block texture of the totem, icon sheet of the totem menu, and the 14 illustrations of the Moon Book.
Replace any PNG with your own art whenever you like (same name and size)."""
import os, random
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(ROOT, "src/main/resources/assets/wolfwalkers/textures")
def save(img, rel):
    path = os.path.join(TEX, rel); os.makedirs(os.path.dirname(path), exist_ok=True); img.save(path)

# ------------------------------------------------------------------ totem block texture (16x16)
def totem_texture():
    r = random.Random(7)
    img = Image.new("RGBA", (16, 16)); px = img.load()
    for y in range(16):
        for x in range(16):
            v = r.randint(-9, 9); px[x, y] = (118 + v, 126 + v, 112 + v, 255)
    mortar = (78, 84, 74, 255)
    for x in range(16):
        px[x, 0] = mortar; px[x, 8] = mortar
    for y in range(0, 8): px[0, y] = mortar; px[8, y] = mortar
    for y in range(8, 16): px[4, y] = mortar; px[12, y] = mortar
    for _ in range(22):                                    # moss
        x, y = r.randint(0, 15), r.randint(0, 15)
        px[x, y] = (62 + r.randint(0, 20), 112 + r.randint(0, 25), 48, 255)
    rune = [(7, 3), (8, 3), (6, 5), (9, 5), (5, 6), (10, 6), (7, 7), (8, 7), (7, 9), (8, 9), (7, 10), (8, 10), (6, 11), (9, 11)]
    for x, y in rune: px[x, y] = (150, 214, 255, 255)      # glowing paw-like rune
    save(img, "block/pack_totem.png")

# ------------------------------------------------------------------ icon sheet (8 icons of 16x16)
ICONS = {
 "heart": ["................", "..XXXX....XXXX..", ".XXXXXX..XXXXXX.", "XXXXXXXXXXXXXXXX", "XXXXXXXXXXXXXXXX", "XXXXXXXXXXXXXXXX",
           ".XXXXXXXXXXXXXX.", "..XXXXXXXXXXXX..", "...XXXXXXXXXX...", "....XXXXXXXX....", ".....XXXXXX.....", "......XXXX......", ".......XX.......", "................"],
 "plus":  ["................", "......XXXX......", "......XXXX......", "......XXXX......", "..XXXXXXXXXXXX..", "..XXXXXXXXXXXX..", "..XXXXXXXXXXXX..",
           "..XXXXXXXXXXXX..", "......XXXX......", "......XXXX......", "......XXXX......", "................"],
 "shield": ["................", "..XXXXXXXXXXXX..", "..XXXXXXXXXXXX..", "..XXXXXXXXXXXX..", "..XXXXXXXXXXXX..", "..XXXXXXXXXXXX..", "...XXXXXXXXXX...",
            "...XXXXXXXXXX...", "....XXXXXXXX....", ".....XXXXXX.....", "......XXXX......", ".......XX.......", "................"],
 "paw":   ["................", "...XX......XX...", "..XXXX....XXXX..", "..XXXX....XXXX..", "...XX..XX..XX...", ".......XXXX.....", "......XXXXXX....", ".....XXXXXXXX...",
           "....XXXXXXXXXX..", "....XXXXXXXXXX..", "....XXX....XXX..", ".....XX....XX...", "................"],
 "moon":  ["................", ".....XXXXX......", "...XXXXX........", "..XXXXX.........", ".XXXXX..........", ".XXXXX..........", "XXXXXX..........", "XXXXXX..........",
           "XXXXXX......XX..", ".XXXXX.....XXX..", ".XXXXXX..XXXX...", "..XXXXXXXXXXX...", "...XXXXXXXXX....", ".....XXXXX......", "................"],
 "lock":  ["................", ".....XXXXXX.....", "....XX....XX....", "....XX....XX....", "....XX....XX....", "...XXXXXXXXXX...", "...XXXXXXXXXX...", "...XXXXXXXXXX...",
           "...XXXXX.XXXX...", "...XXXXX.XXXX...", "...XXXXXXXXXX...", "...XXXXXXXXXX...", "................"],
 "check": ["................", "..............XX", ".............XXX", "............XXX.", "...........XXX..", "XX........XXX...", "XXX......XXX....",
           ".XXX....XXX.....", "..XXX..XXX......", "...XXXXXX.......", "....XXXX........", ".....XX.........", "................"],
 "wolf":  ["................", "..X..........X..", "..XX........XX..", "..XXX......XXX..", "..XXXXXXXXXXXX..", "..XXXXXXXXXXXX..", "..XX.XXXXXX.XX..", "..XXXXXXXXXXXX..",
           "...XXXXXXXXXX...", "....XXXXXXXX....", ".....XXXXXX.....", "......XXXX......", ".......XX.......", "................"],
}
ORDER = [("heart", (231, 90, 90)), ("plus", (120, 220, 140)), ("shield", (120, 170, 230)), ("wolf", (225, 215, 190)),
         ("moon", (250, 235, 160)), ("lock", (120, 110, 100)), ("check", (120, 220, 120)), ("paw", (200, 180, 140))]
def icon_sheet():
    img = Image.new("RGBA", (128, 16))
    for i, (name, color) in enumerate(ORDER):
        for y, row in enumerate(ICONS[name]):
            for x, ch in enumerate(row):
                if ch == "X":
                    img.putpixel((i * 16 + x, y), color + (255,))
    save(img, "gui/totem_icons.png")

# ------------------------------------------------------------------ book illustrations (64x64)
NIGHT_TOP, NIGHT_BOT = (22, 28, 58), (52, 62, 98)
def background(day=False):
    img = Image.new("RGBA", (64, 64)); d = ImageDraw.Draw(img)
    for y in range(64):
        t = y / 63
        d.line([(0, y), (63, y)], fill=tuple(int(NIGHT_TOP[i] + (NIGHT_BOT[i] - NIGHT_TOP[i]) * t) for i in range(3)) + (255,))
    r = random.Random(3)
    for _ in range(14):
        x, y = r.randint(1, 62), r.randint(1, 30); d.point((x, y), fill=(230, 230, 255, 255))
    return img, d
def moon(d, cx, cy, rad, color=(244, 238, 205)):
    d.ellipse([cx - rad, cy - rad, cx + rad, cy + rad], fill=color + (255,))
    d.ellipse([cx - rad + 3, cy - rad + 4, cx - rad + 6, cy - rad + 7], fill=(222, 216, 184, 255))
def ground(d, y=52, color=(30, 52, 40)):
    d.rectangle([0, y, 63, 63], fill=color + (255,)); d.line([(0, y), (63, y)], fill=(48, 84, 56, 255))
def wolf_howl(d, ox, oy, s=1.0, col=(20, 22, 34)):
    P = lambda pts: [(ox + x * s, oy + y * s) for x, y in pts]
    d.polygon(P([(8, 40), (12, 24), (22, 18), (30, 22), (32, 40)]), fill=col + (255,))            # body
    d.polygon(P([(22, 18), (28, 8), (34, 4), (36, 9), (31, 22)]), fill=col + (255,))              # neck
    d.polygon(P([(32, 6), (36, -4), (46, -9), (48, -5), (40, 0), (36, 9)]), fill=col + (255,))    # head, muzzle up
    d.polygon(P([(31, 4), (31, -4), (36, 1)]), fill=col + (255,)); d.polygon(P([(35, 2), (38, -5), (41, 0)]), fill=col + (255,))
    d.polygon(P([(8, 40), (1, 30), (3, 24), (10, 34)]), fill=col + (255,))                         # tail
def wolf_stand(d, ox, oy, s=1.0, col=(20, 22, 34)):
    P = lambda pts: [(ox + x * s, oy + y * s) for x, y in pts]
    d.polygon(P([(6, 10), (22, 8), (26, 14), (24, 20), (8, 20)]), fill=col + (255,))               # body
    d.polygon(P([(22, 8), (26, 2), (32, 3), (36, 8), (32, 11), (26, 14)]), fill=col + (255,))      # head
    d.polygon(P([(24, 3), (25, -2), (28, 2)]), fill=col + (255,)); d.polygon(P([(29, 2), (31, -2), (32, 3)]), fill=col + (255,))
    for lx in (8, 12, 19, 23): d.rectangle([ox + lx * s, oy + 19 * s, ox + (lx + 2) * s, oy + 28 * s], fill=col + (255,))
    d.polygon(P([(6, 10), (0, 6), (-1, 10), (6, 14)]), fill=col + (255,))                           # tail
def item(img, name, x, y, size):
    it = Image.open(os.path.join(TEX, "item", name + ".png")).convert("RGBA")
    it = it.resize((size, size), Image.NEAREST); img.alpha_composite(it, (x, y))
def glow(img, cx, cy, rad, color):
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0)); d = ImageDraw.Draw(layer)
    for i in range(rad, 0, -3): d.ellipse([cx - i, cy - i, cx + i, cy + i], fill=color + (int(120 * (1 - i / rad)) + 10,))
    img.alpha_composite(layer)

def book_art():
    pages = {}
    # 1 cover
    img, d = background(); moon(d, 40, 22, 14); ground(d); wolf_howl(d, 8, 12, 0.9); pages[1] = img
    # 2 brooch
    img, d = background(); glow(img, 32, 32, 28, (255, 220, 120)); d = ImageDraw.Draw(img); ground(d, 58); item(img, "wolfwalker_brooch", 12, 12, 40); pages[2] = img
    # 3 wolf form: person -> wolf
    img, d = background(); ground(d, 50)
    d.ellipse([8, 14, 16, 22], fill=(210, 170, 140, 255)); d.rectangle([7, 23, 17, 40], fill=(70, 90, 140, 255))
    d.rectangle([8, 40, 11, 50], fill=(50, 50, 70, 255)); d.rectangle([13, 40, 16, 50], fill=(50, 50, 70, 255))
    d.polygon([(22, 30), (32, 30), (32, 26), (40, 32), (32, 38), (32, 34), (22, 34)], fill=(255, 240, 170, 255))
    wolf_stand(d, 36, 22, 0.8, (30, 30, 44)); pages[3] = img
    # 4 weakness: iron
    img, d = background(); ground(d, 56)
    d.polygon([(14, 50), (40, 8), (46, 10), (20, 54)], fill=(190, 196, 204, 255)); d.polygon([(14, 50), (40, 8), (42, 9), (17, 52)], fill=(230, 234, 240, 255))
    d.rectangle([10, 46, 24, 50], fill=(110, 80, 50, 255)); d.rectangle([6, 52, 12, 58], fill=(90, 60, 40, 255))
    d.line([(44, 40), (58, 54)], fill=(220, 70, 60, 255), width=3); d.line([(58, 40), (44, 54)], fill=(220, 70, 60, 255), width=3); pages[4] = img
    # 5 pack
    img, d = background(); moon(d, 50, 14, 8); ground(d, 50)
    glow(img, 32, 40, 30, (150, 110, 230))
    d = ImageDraw.Draw(img); wolf_stand(d, 4, 22, 0.7); wolf_stand(d, 22, 26, 0.8, (16, 18, 28)); wolf_stand(d, 38, 20, 0.7); pages[5] = img
    # 6 howl
    img, d = background(); moon(d, 22, 20, 15); ground(d, 54); wolf_howl(d, 22, 18, 0.95)
    for r in (8, 13, 18): d.arc([46 - r, 8 - r, 46 + r, 8 + r], 300, 360, fill=(255, 255, 255, 255))
    pages[6] = img
    # 7 talk
    img, d = background(); ground(d, 56); wolf_stand(d, 4, 28, 0.9); wolf_stand(d, 36, 28, 0.9, (40, 36, 52))
    d.rounded_rectangle([6, 6, 28, 18], 3, fill=(240, 236, 220, 255)); d.rounded_rectangle([34, 12, 58, 24], 3, fill=(200, 230, 255, 255))
    for x in (10, 15, 20): d.rectangle([x, 11, x + 3, 12], fill=(60, 60, 60, 255))
    for x in (38, 44, 50): d.rectangle([x, 17, x + 3, 18], fill=(60, 60, 60, 255))
    pages[7] = img
    # 8 personalities: sun + moon
    img, d = background(); ground(d, 58)
    d.ellipse([6, 14, 28, 36], fill=(250, 206, 90, 255))
    for a in range(0, 360, 45):
        import math; x, y = 17 + 16 * math.cos(math.radians(a)), 25 + 16 * math.sin(math.radians(a)); d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=(250, 206, 90, 255))
    moon(d, 46, 25, 11); d.arc([34, 14, 58, 36], 100, 260, fill=(120, 130, 170, 255))
    pages[8] = img
    # 9 village
    img, d = background(); moon(d, 50, 12, 8); ground(d, 48)
    for x, w, h in ((4, 16, 12), (24, 18, 16), (46, 14, 10)):
        d.rectangle([x, 48 - h, x + w, 48], fill=(110, 80, 56, 255)); d.polygon([(x - 2, 48 - h), (x + w // 2, 48 - h - 9), (x + w + 2, 48 - h)], fill=(80, 56, 40, 255))
        d.rectangle([x + w // 2 - 2, 48 - 7, x + w // 2 + 2, 48], fill=(250, 210, 120, 255))
    pages[9] = img
    # 10 baker
    img, d = background(); glow(img, 32, 34, 28, (255, 200, 120)); ground(d, 58)
    item(img, "pan_de_pascua", 4, 14, 40); item(img, "gingerbread_cookie", 42, 28, 16); item(img, "gingerbread_cookie", 46, 42, 16); pages[10] = img
    # 11 recipes
    img, d = background(); ground(d, 63)
    for i, name in enumerate(("healing_salve", "peace_soup", "pan_de_pascua", "moon_book")):
        item(img, name, 0 + (i % 2) * 32, (i // 2) * 32, 32)
    pages[11] = img
    # 12 packs and needs
    img, d = background(); ground(d, 36, (30, 52, 40)); wolf_stand(d, 6, 10, 0.6); wolf_stand(d, 24, 12, 0.7, (16, 18, 28)); wolf_stand(d, 42, 10, 0.6)
    for i, c in enumerate(((220, 80, 80), (220, 160, 60), (80, 160, 230), (230, 120, 190))):
        y = 42 + i * 5; d.rectangle([8, y, 56, y + 3], fill=(40, 34, 28, 255)); d.rectangle([8, y, 8 + int(48 * (0.9 - i * 0.18)), y + 3], fill=c + (255,))
    pages[12] = img
    # 13 orders menu
    img, d = background(); d.rectangle([4, 4, 59, 59], fill=(48, 36, 24, 255), outline=(0, 0, 0, 255))
    for i in range(6):
        x = 8 + (i % 2) * 26; y = 22 + (i // 2) * 12
        d.rectangle([x, y, x + 23, y + 9], fill=(120, 120, 120, 255) if i < 5 else (90, 90, 90, 255), outline=(30, 30, 30, 255))
        d.line([(x + 1, y + 1), (x + 22, y + 1)], fill=(190, 190, 190, 255))
    for i, c in enumerate(((220, 80, 80), (220, 160, 60), (80, 160, 230))):
        d.rectangle([8, 8 + i * 4, 56, 10 + i * 4], fill=(30, 24, 18, 255)); d.rectangle([8, 8 + i * 4, 8 + 40 - i * 8, 10 + i * 4], fill=c + (255,))
    pages[13] = img
    # 14 totem
    img, d = background(); moon(d, 32, 12, 9); ground(d, 54); glow(img, 32, 36, 26, (130, 210, 150)); d = ImageDraw.Draw(img)
    d.rectangle([20, 50, 44, 56], fill=(110, 118, 104, 255)); d.rectangle([24, 44, 40, 50], fill=(124, 132, 118, 255))
    d.rectangle([26, 22, 38, 44], fill=(118, 126, 112, 255)); d.polygon([(24, 22), (28, 12), (36, 12), (40, 22)], fill=(126, 134, 120, 255))
    d.polygon([(28, 12), (28, 6), (31, 11)], fill=(126, 134, 120, 255)); d.polygon([(33, 11), (36, 6), (36, 12)], fill=(126, 134, 120, 255))
    for x, y in ((29, 18), (35, 18)): d.point((x, y), fill=(150, 214, 255, 255))
    for x, y in ((26, 30), (28, 36), (34, 40), (30, 26)): d.rectangle([x, y, x + 2, y + 1], fill=(70, 120, 56, 255))
    wolf_stand(d, 2, 34, 0.55, (16, 18, 28)); wolf_stand(d, 46, 34, 0.55, (16, 18, 28))
    pages[14] = img
    for n, im in pages.items(): save(im, "gui/book/page_%d.png" % n)

totem_texture(); icon_sheet(); book_art(); print("art generated")
