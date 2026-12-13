"""Illustrations (64x64) of the village pages of the Book of the Moon (pages 24-33), in the style of the older pages:
a night sky with stars and a moon, a dark green ground, pixel art. Standard library only.

    python3 generate_book_village.py

writes textures/gui/book/village_{talk,opinion,kids,favor,standing,trust,raid,bar,extremes,angry}.png. The page list is in
client/MoonBookScreen.java and the texts in lang_villagefavors.py (book.wolfwalkers.moon.24 ... 30 in lang_villagefavors.py, 31 ... 33 in lang_reputation.py).
"""
import os
import random
import struct
import zlib

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "resources", "assets", "wolfwalkers",
                   "textures", "gui", "book")
N = 64
GROUND = 50                      # first row of the ground
CLEAR = (0, 0, 0, 0)

SKIN = (214, 166, 126)
SKIN_DARK = (180, 132, 96)
BROW = (62, 42, 30)
EYE = (46, 110, 70)
WALL = (140, 100, 60)
ROOF = (92, 60, 34)
WINDOW = (250, 200, 90)
MOON = (240, 232, 190)
HEART = (232, 84, 120)
PURPLE = (176, 102, 217)
RED = (176, 48, 48)
GOLD = (232, 199, 102)
EMERALD = (58, 200, 110)


def write_png(path, px):
    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)
    raw = b"".join(b"\x00" + b"".join(bytes(p if len(p) == 4 else p + (255,)) for p in row) for row in px)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", N, N, 8, 6, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(data)


class Canvas:
    def __init__(self, seed):
        self.px = [[CLEAR] * N for _ in range(N)]
        rnd = random.Random(seed)
        for y in range(N):                                   # sky: deep blue at the top, a little lighter at the horizon
            t = y / GROUND
            colour = (int(14 + 26 * t), int(16 + 22 * t), int(42 + 34 * t), 255)
            for x in range(N):
                self.px[y][x] = colour
        for _ in range(14):
            self.put(rnd.randrange(N), rnd.randrange(0, 34), (240, 235, 200))
        for y in range(GROUND, N):                           # ground
            for x in range(N):
                self.px[y][x] = (44, 74, 52, 255) if y == GROUND else (30, 52, 40, 255)

    def put(self, x, y, colour):
        if 0 <= x < N and 0 <= y < N:
            self.px[y][x] = tuple(colour) + ((255,) if len(colour) == 3 else ())

    def rect(self, x, y, w, h, colour):
        for j in range(h):
            for i in range(w):
                self.put(x + i, y + j, colour)

    def disc(self, cx, cy, r, colour):
        for j in range(-r, r + 1):
            for i in range(-r, r + 1):
                if i * i + j * j <= r * r + r // 2:
                    self.put(cx + i, cy + j, colour)

    def sprite(self, x, y, rows, palette):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in palette:
                    self.put(x + i, y + j, palette[ch])

    def save(self, name):
        write_png(os.path.join(OUT, name + ".png"), self.px)


# ------------------------------------------------------------------------------------------------ props
def moon(c, x=50, y=9, r=5):
    c.disc(x, y, r, MOON)
    c.disc(x - 2, y - 1, 1, (214, 206, 164))


def house(c, x, w=14, h=10, lit=True):
    ground = GROUND
    c.rect(x, ground - h, w, h, WALL)
    for i in range(w // 2 + 2):                              # a pitched roof
        c.rect(x - 1 + i, ground - h - 1 - i // 1 if False else ground - h - 1 - min(i, w // 2 - i + 1), 1, 1, ROOF)
    c.rect(x - 1, ground - h - 1, w + 2, 2, ROOF)
    c.rect(x + 1, ground - h - 3, w - 2, 2, ROOF)
    c.rect(x + 3, ground - h - 5, w - 6, 2, ROOF)
    if lit:
        c.rect(x + w // 2 - 1, ground - 6, 3, 4, WINDOW)


def person(c, x, g=GROUND, robe=(120, 84, 150), big=True, mood="calm"):
    """A villager (big) or a child (small) standing on row g; x is its left edge."""
    hw, hh, bw, bh = (8, 9, 10, 13) if big else (6, 7, 7, 8)
    bx = x + (hw - bw) // 2 if False else x
    hx = x + (bw - hw) // 2
    dark = tuple(int(v * 0.72) for v in robe)
    c.rect(bx, g - bh, bw, bh - 1, robe)                       # robe
    c.rect(bx, g - 3 if big else g - 2, bw, 2 if big else 1, dark)
    c.rect(bx + 1, g - 1, 3 if big else 2, 1, (60, 42, 30))     # feet
    c.rect(bx + bw - 4 if big else bx + bw - 3, g - 1, 3 if big else 2, 1, (60, 42, 30))
    arms_y = g - bh + (4 if big else 3)
    c.rect(bx, arms_y, bw, 3 if big else 2, dark)               # crossed arms
    c.rect(bx + 2, arms_y + 1, bw - 4, 1, SKIN_DARK)
    top = g - bh - hh + 1
    c.rect(hx, top, hw, hh, SKIN)                               # head
    nose_h = hh // 2
    c.rect(hx + hw // 2 - 1, top + hh // 2 - 1, 2, nose_h, SKIN_DARK)
    eye_y = top + hh // 3 + 1
    eye = (200, 40, 40) if mood == "angry" else EYE
    c.put(hx + 1 if big else hx + 1, eye_y, eye)
    c.put(hx + hw - 2, eye_y, eye)
    if mood == "angry":                                          # brows slanted down towards the nose
        c.rect(hx + 1, eye_y - 1, 2, 1, BROW)
        c.rect(hx + hw - 3, eye_y - 1, 2, 1, BROW)
        c.put(hx + 3 if big else hx + 2, eye_y, BROW)
        c.put(hx + hw - 4 if big else hx + hw - 3, eye_y, BROW)
    else:
        c.rect(hx + 1, eye_y - 1, hw - 2, 1, BROW)               # the villager's unibrow
    if mood == "happy":
        c.put(hx + 2, top + hh - 2, BROW)
        c.put(hx + hw - 3, top + hh - 2, BROW)
        c.rect(hx + 3, top + hh - 1, max(1, hw - 6), 1, BROW)
    return top


HEART_ROWS = [".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."]
SMALL_HEART = [".#.#.", "#####", "#####", ".###.", "..#.."]
EMERALD_ROWS = ["..##..", ".####.", "######", "######", ".####.", "..##.."]
FLAME = ["..#..", ".###.", "#####", "#####", ".###."]


def heart(c, x, y, big=True, colour=HEART):
    c.sprite(x, y, HEART_ROWS if big else SMALL_HEART, {"#": colour})


def bubble(c, x, y, w=18, h=10, dots=True):
    c.rect(x + 1, y, w - 2, h, (250, 246, 232))
    c.rect(x, y + 1, w, h - 2, (250, 246, 232))
    c.rect(x + 3, y + h, 3, 1, (250, 246, 232))
    c.rect(x + 2, y + h + 1, 2, 1, (250, 246, 232))
    if dots:
        for i in range(3):
            c.rect(x + w // 2 - 5 + i * 4, y + h // 2 - 1, 2, 2, (70, 60, 52))


def wolf(c, x, g=GROUND, colour=(20, 20, 32)):
    rows = [
        "..............##.#.",
        ".............######",
        "#...........#######",
        ".##......##########",
        "..##############...",
        "..#############....",
        "...###########.....",
        "...##.##...##.##...",
        "...##.##...##.##...",
        "...##.##...##.##...",
    ]
    c.sprite(x, g - len(rows) + 1, rows, {"#": colour})


def torch(c, x, g=GROUND):
    c.rect(x + 2, g - 14, 1, 14, (96, 64, 36))
    c.sprite(x, g - 20, FLAME, {"#": (255, 170, 40)})
    c.rect(x + 1, g - 19, 3, 2, (255, 226, 120))


def glow(c, cx, cy, r, colour):
    for j in range(-r, r + 1):
        for i in range(-r, r + 1):
            d = i * i + j * j
            if d <= r * r and 0 <= cx + i < N and 0 <= cy + j < N:
                bg = c.px[cy + j][cx + i]
                t = (1 - d / (r * r)) * 0.28
                c.px[cy + j][cx + i] = tuple(int(bg[k] + (colour[k] - bg[k]) * t) for k in range(3)) + (255,)


# ------------------------------------------------------------------------------------------------ the pages
def talk():
    c = Canvas(24)
    moon(c)
    house(c, 3)
    house(c, 40, 16, 12)
    person(c, 18, robe=(130, 90, 60))
    person(c, 33, robe=(80, 120, 150))
    bubble(c, 12, 12)
    c.save("village_talk")


def opinion():
    c = Canvas(25)
    moon(c, 54, 8, 4)
    house(c, 4)
    house(c, 22, 16, 12)
    house(c, 46, 13, 9)
    # the village mood bar: compassion (purple) against hatred (red)
    c.rect(7, 56, 50, 5, (0, 0, 0))
    c.rect(8, 57, 31, 3, PURPLE)
    c.rect(39, 57, 18, 3, RED)
    for x in range(14, 57, 5):
        c.rect(x, 57, 1, 3, (0, 0, 0))
    person(c, 14, g=GROUND, robe=(150, 40, 40), mood="angry")        # the preacher of hate
    person(c, 40, g=GROUND, robe=(190, 110, 170), mood="happy")      # the preacher of love
    heart(c, 43, 13, big=False)
    c.save("village_opinion")


def kids():
    c = Canvas(26)
    moon(c)
    house(c, 40, 16, 11)
    person(c, 8, robe=(100, 130, 80))
    person(c, 24, g=GROUND, robe=(210, 150, 60), big=False, mood="happy")
    person(c, 34, g=GROUND, robe=(110, 150, 200), big=False)
    bubble(c, 22, 16, 16, 9)
    # a butterfly
    c.sprite(14, 22, ["#.#", ".#.", "#.#"], {"#": (240, 140, 80)})
    c.save("village_kids")


def favor():
    c = Canvas(27)
    moon(c, 12, 9, 4)
    person(c, 12, robe=(150, 110, 50), mood="happy")
    # wheat sheaf
    for i, x in enumerate(range(32, 42, 2)):
        c.rect(x, 36 + (i % 2), 1, 14 - (i % 2), (210, 170, 60))
        c.rect(x - 1, 33 + (i % 2), 3, 4, (232, 199, 102))
    c.rect(31, 44, 11, 2, (150, 70, 40))
    # emerald payment
    c.sprite(48, 38, EMERALD_ROWS, {"#": EMERALD})
    c.rect(50, 40, 1, 2, (170, 240, 200))
    c.sprite(53, 44, EMERALD_ROWS, {"#": (40, 160, 90)})
    # check mark
    for i in range(5):
        c.put(36 + i, 20 + i, (130, 230, 150))
    for i in range(9):
        c.put(40 + i, 24 - i, (130, 230, 150))
    c.save("village_favor")


def standing():
    c = Canvas(28)
    moon(c, 52, 9, 4)
    house(c, 3, 13, 9)
    house(c, 44, 16, 11)
    colours = [(110, 28, 28), (176, 48, 48), (140, 130, 120), (200, 185, 140), (232, 199, 102), (255, 225, 140)]
    for i, col in enumerate(colours):                                   # six steps, from outcast to beloved
        h = 5 + i * 4
        c.rect(8 + i * 8, GROUND - h, 7, h, col)
        c.rect(8 + i * 8, GROUND - h, 7, 1, tuple(min(255, v + 40) for v in col))
    c.sprite(39, 24, ["#####", ".###.", "..#.."], {"#": (250, 246, 232)})   # the marker, pointing at your step
    heart(c, 48, 4, big=False)
    c.save("village_standing")


def trust():
    c = Canvas(29)
    moon(c)
    person(c, 8, robe=(150, 40, 40), mood="angry")
    c.sprite(28, 30, ["..#....", "..##...", "..###..", "#######", "..###..", "..##...", "..#...."], {"#": (250, 246, 232)})
    person(c, 40, robe=(120, 84, 150), mood="happy")
    heart(c, 42, 14)
    heart(c, 52, 20, big=False)
    c.save("village_trust")


def raid():
    c = Canvas(30)
    moon(c, 14, 9, 5)
    glow(c, 34, 36, 22, (255, 120, 40))
    person(c, 3, robe=(150, 40, 40), mood="angry")
    torch(c, 14)
    person(c, 18, robe=(130, 60, 40), mood="angry")
    torch(c, 30)
    c.rect(1, 20, 1, 30, (140, 140, 150))                                # a pitchfork
    for x in (0, 2):
        c.rect(x, 17, 1, 4, (140, 140, 150))
    wolf(c, 40)
    c.put(55, 43, (250, 220, 120))                                       # the wolf's eye
    c.save("village_raid")


def bar():
    """Page 31: the reputation side bar (green up, red down, neutral line in the middle)."""
    c = Canvas(31)
    moon(c, 12, 9, 4)
    house(c, 3, 13, 9)
    c.rect(33, 6, 11, 44, (10, 10, 14))                                  # the bar's frame
    c.rect(34, 7, 9, 21, (44, 110, 50))
    c.rect(34, 28, 9, 21, (112, 34, 30))
    c.rect(34, 17, 9, 11, (76, 194, 79))                                 # green fill, going up from the middle
    c.rect(32, 28, 13, 1, (250, 246, 232))                               # neutral line
    for y in (13, 20, 35, 42):
        c.rect(34, y, 2, 1, (10, 10, 14))
    c.sprite(47, 8, ["..#..", "..#..", "#####", "..#..", "..#.."], {"#": (130, 230, 150)})   # +
    c.sprite(47, 42, ["#####"], {"#": (232, 100, 90)})                                     # -
    person(c, 50, robe=(120, 84, 150), big=False, mood="happy")
    c.save("village_bar")


def extremes():
    """Page 32: the two ends of the bar: a gift and discounts on one side, the evil eye on the other."""
    c = Canvas(32)
    moon(c, 32, 8, 4)
    person(c, 4, robe=(120, 84, 150), mood="happy")                      # a villager who adores you...
    heart(c, 6, 14)
    c.sprite(17, 40, ["#####", "#GGG#", "#####"], {"#": (58, 200, 110), "G": (232, 199, 102)})   # ...and hands over a gift
    person(c, 44, robe=(150, 40, 40), mood="angry")                      # ...and one who does not
    c.sprite(40, 6, [".#######.", "##RRRRR##", "#RRBBBRR#", "##RRRRR##", ".#######."],
             {"#": (90, 26, 58), "R": (236, 226, 214), "B": (150, 24, 40)})   # the evil eye
    c.save("village_extremes")


def angry():
    """Page 33: villagers with torches marching on the wolfwalkers because of the player's bad name."""
    c = Canvas(33)
    moon(c, 52, 9, 4)
    glow(c, 20, 38, 20, (255, 120, 40))
    person(c, 2, robe=(150, 40, 40), mood="angry")
    torch(c, 14)
    person(c, 20, robe=(130, 60, 40), mood="angry")
    c.sprite(36, 4, [".#######.", "##RRRRR##", "#RRBBBRR#", "##RRRRR##", ".#######."],
             {"#": (90, 26, 58), "R": (236, 226, 214), "B": (150, 24, 40)})   # their hatred follows you
    wolf(c, 44)
    c.put(59, 43, (250, 220, 120))
    c.save("village_angry")


def main():
    os.makedirs(OUT, exist_ok=True)
    for build in (talk, opinion, kids, favor, standing, trust, raid, bar, extremes, angry):
        build()
    print("10 illustrations written to", OUT)


if __name__ == "__main__":
    main()
