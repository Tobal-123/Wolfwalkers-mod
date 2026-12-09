"""Christmas edition art for Wolfwalkers. Needs Pillow:  pip install pillow

Run it AFTER generate_textures.py / generate_villager_skins.py. It never edits the plain art: it copies each plain
coat / skin into a festive/ folder and paints the Christmas parts there (the mod shows them only in December):
  * candy cane, gingerbread wolf and gift box icons / textures
  * a red-and-white scarf painted around the neck of every wolf coat (and the Spirit Wolf)
  * Santa hats on the Huntress, the Woodsman and the Shepherd
Your own art (brooch, Spirit Bloom, panorama) is never touched."""
import os
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src/main/resources/assets/wolfwalkers/textures")
T = (0, 0, 0, 0)
RED, DRED = (200, 32, 44, 255), (150, 20, 32, 255)
WHITE, CREAM = (246, 246, 250, 255), (226, 226, 234, 255)
GOLD, DGOLD = (244, 204, 70, 255), (196, 150, 40, 255)
GREEN, DGREEN = (52, 140, 70, 255), (34, 98, 50, 255)

def new(w, h): return Image.new("RGBA", (w, h), T)
def save(img, rel): img.save(os.path.join(ROOT, rel))

# ---------------- candy cane ----------------
def candy_cane():
    img = new(16, 16)
    path = [(11, 4), (10, 3), (9, 3), (8, 3), (7, 3), (6, 4), (6, 5), (6, 6), (6, 7), (6, 8), (6, 9), (6, 10), (6, 11), (6, 12), (6, 13)]
    for i, (x, y) in enumerate(path):
        c = RED if (i // 2) % 2 == 0 else WHITE
        img.putpixel((x, y), c)
        # thickness: a second column on the shaft, a second row on the hook
        if x == 6 and y >= 5: img.putpixel((7, y), DRED if c == RED else CREAM)
        elif y == 3 and 7 <= x <= 10: img.putpixel((x, 2), DRED if c == RED else CREAM)
    img.putpixel((11, 4), RED); img.putpixel((12, 4), DRED); img.putpixel((11, 5), DRED)
    save(img, "item/candy_cane.png")

# ---------------- gingerbread wolf ----------------
def gingerbread_wolf():
    img = new(16, 16)
    B, D, L = (176, 104, 52, 255), (116, 64, 30, 255), (206, 136, 78, 255)
    rows = {2: [(3, 4), (11, 12)], 3: [(3, 5), (10, 12)], 4: [(3, 12)], 5: [(3, 12)], 6: [(3, 12)], 7: [(3, 12)],
            8: [(3, 12)], 9: [(4, 11)], 10: [(5, 10)], 11: [(6, 9)]}
    for y, spans in rows.items():
        for (a, b) in spans:
            for x in range(a, b + 1): img.putpixel((x, y), B)
    # darker outline: any filled pixel touching empty space
    fill = {(x, y) for y in range(16) for x in range(16) if img.getpixel((x, y))[3]}
    for (x, y) in fill:
        if any((x + dx, y + dy) not in fill for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))): img.putpixel((x, y), D)
    for x in range(5, 11): img.putpixel((x, 5), L)                     # light top
    for (x, y) in [(5, 7), (10, 7)]: img.putpixel((x, y), WHITE)      # icing eyes
    for (x, y) in [(5, 8), (10, 8)]: img.putpixel((x, y), (40, 24, 16, 255))
    for (x, y) in [(7, 10), (8, 10)]: img.putpixel((x, y), (40, 24, 16, 255))   # nose
    for (x, y) in [(4, 3), (11, 3)]: img.putpixel((x, y), WHITE)       # icing in the ears
    for (x, y) in [(5, 12), (6, 12), (9, 12), (10, 12), (5, 13), (6, 13), (9, 13), (10, 13)]: img.putpixel((x, y), RED)  # bow tie
    for (x, y) in [(7, 12), (8, 12), (7, 13), (8, 13)]: img.putpixel((x, y), DRED)
    save(img, "item/gingerbread_wolf.png")

# ---------------- gift box ----------------
def gift_box():
    side, top = new(16, 16), new(16, 16)
    for y in range(16):
        for x in range(16):
            n = 8 if (x * 7 + y * 13) % 11 == 0 else 0
            c = (RED[0] - n, RED[1], RED[2], 255)
            side.putpixel((x, y), c); top.putpixel((x, y), c)
    for (x, y) in [(2, 3), (12, 2), (4, 11), (13, 10), (9, 13), (1, 7), (10, 6)]:   # little snowflake dots
        side.putpixel((x, y), WHITE)
    for y in range(16):
        for x in (7, 8): side.putpixel((x, y), GOLD)
        side.putpixel((6, y), DGOLD); side.putpixel((9, y), DGOLD)
    for x in range(16):                                                              # lid band
        side.putpixel((x, 4), DRED) if x not in (6, 7, 8, 9) else None
    for i in range(16):
        for k in (7, 8):
            top.putpixel((k, i), GOLD); top.putpixel((i, k), GOLD)
    for (x, y) in [(5, 5), (6, 5), (9, 5), (10, 5), (5, 6), (10, 6), (5, 9), (10, 9), (5, 10), (6, 10), (9, 10), (10, 10)]:
        top.putpixel((x, y), GOLD)                                                   # bow loops
    for (x, y) in [(7, 7), (8, 7), (7, 8), (8, 8)]: top.putpixel((x, y), DGOLD)
    save(side, "block/gift_box_side.png"); save(top, "block/gift_box_top.png")

# ---------------- scarf on every wolf coat ----------------
# the mane box (texOffs 21,0; 8x6x7) wraps the neck: rows 2-3 of its four side faces form a ring around it
MANE_FACES = [(21, 7, 7), (28, 7, 8), (36, 7, 7), (43, 7, 8)]   # u, v, width
def scarf(path, out):
    img = Image.open(path).convert("RGBA")
    for (u, v, w) in MANE_FACES:
        for x in range(w):
            for row in (2, 3):
                stripe = ((x + row) // 2) % 2 == 0
                c = RED if stripe else WHITE
                if row == 3: c = DRED if stripe else CREAM       # slightly darker lower edge
                img.putpixel((u + x, v + row), c)
    os.makedirs(os.path.dirname(out), exist_ok=True); img.save(out)

# ---------------- Santa hats on the villagers ----------------
HAT_TOP, HAT_LEFT, HAT_FRONT, HAT_RIGHT, HAT_BACK = (40, 0), (32, 8), (40, 8), (48, 8), (56, 8)
def santa(path, out):
    img = Image.open(path).convert("RGBA")
    for (u, v) in (HAT_TOP,):
        for x in range(8):
            for y in range(8): img.putpixel((u + x, v + y), RED if (x + y) % 5 else DRED)
        for (x, y) in [(3, 3), (4, 3), (3, 4), (4, 4)]: img.putpixel((u + x, v + y), WHITE)   # pom-pom
    for (u, v) in (HAT_LEFT, HAT_FRONT, HAT_RIGHT, HAT_BACK):
        for x in range(8):
            img.putpixel((u + x, v + 0), RED); img.putpixel((u + x, v + 1), RED if x % 3 else DRED)
            img.putpixel((u + x, v + 2), WHITE if x % 2 else CREAM)                          # fur trim
    for y in range(3, 6):                                                                    # hanging tail with a pom
        for x in (3, 4): img.putpixel((HAT_BACK[0] + x, HAT_BACK[1] + y), RED)
    for x in (3, 4): img.putpixel((HAT_BACK[0] + x, HAT_BACK[1] + 6), WHITE)
    os.makedirs(os.path.dirname(out), exist_ok=True); img.save(out)

if __name__ == "__main__":
    candy_cane(); gingerbread_wolf(); gift_box()
    for coat in ("ash", "timber", "snowy", "black", "russet", "spotted", "striped"):
        scarf(os.path.join(ROOT, f"entity/wolf/{coat}.png"), os.path.join(ROOT, f"entity/wolf/festive/{coat}.png"))
    scarf(os.path.join(ROOT, "entity/spirit_wolf.png"), os.path.join(ROOT, "entity/festive/spirit_wolf.png"))
    for role in ("hunter", "woodsman", "shepherd"):
        santa(os.path.join(ROOT, f"entity/wolfwalker/{role}.png"), os.path.join(ROOT, f"entity/wolfwalker/festive/{role}.png"))
    # roles without a hat of their own wear the plain skin all year
    for role in ("forager", "shaman", "hermit"):
        Image.open(os.path.join(ROOT, f"entity/wolfwalker/{role}.png")).save(os.path.join(ROOT, f"entity/wolfwalker/festive/{role}.png"))
    print("christmas assets written")
