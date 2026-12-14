"""Illustrations of the new Book of the Moon pages (1.8.0): guard, wolf armor, trims, underground ruins, conversations,
villager opinions, preachers and raids.

Run `python3 generate_book_art.py` from the project root. It writes 64x64 PNGs into
src/main/resources/assets/wolfwalkers/textures/gui/book/ (the same folder and size as the older pages) in the same
night-time pixel-art style: starry blue sky, cream moon, dark green ground and dark silhouettes.
Needs Pillow. Safe to run again: it only rewrites the files listed in ART.
"""
import os
import random

from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "resources", "assets", "wolfwalkers",
                   "textures", "gui", "book")

SIL = (20, 22, 34, 255)          # silhouettes
MOON = (239, 227, 184, 255)
GROUND = (30, 52, 40, 255)
WOOD = (110, 80, 56, 255)
WOOD_DARK = (80, 56, 40, 255)
GLOW = (255, 200, 100, 255)
STAR = (230, 230, 255, 255)
IRON = (176, 184, 196, 255)
IRON_DARK = (110, 118, 134, 255)
GOLD = (232, 190, 70, 255)
RED = (200, 60, 54, 255)
PINK = (236, 130, 170, 255)
WHITE = (240, 240, 240, 255)


def sky(top=(22, 28, 58), bottom=(43, 52, 87), horizon=50, ground=GROUND, stars=14, seed=1):
    img = Image.new("RGBA", (64, 64), ground)
    px = img.load()
    for y in range(horizon):
        t = y / max(1, horizon - 1)
        c = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,)
        for x in range(64):
            px[x, y] = c
    rnd = random.Random(seed)
    for _ in range(stars):
        px[rnd.randrange(64), rnd.randrange(0, 30)] = STAR
    return img, ImageDraw.Draw(img)


def moon(d, cx, cy, r=7):
    d.ellipse([cx - r - 3, cy - r - 3, cx + r + 3, cy + r + 3], fill=(60, 66, 110, 255))
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=MOON)


def wolf(d, x, y, flip=False, color=SIL, scale=1):
    """Side-view wolf silhouette in a 32x20 box with its top-left at (x, y)."""
    def p(px, py):
        px = 31 - px if flip else px
        return (x + px * scale, y + py * scale)

    def poly(points):
        d.polygon([p(*q) for q in points], fill=color)

    poly([(6, 6), (22, 6), (22, 13), (6, 13)])                 # body
    poly([(20, 7), (25, 3), (28, 6), (23, 13)])                # neck and chest
    poly([(24, 2), (30, 3), (32, 6), (30, 7), (24, 7)])        # head and snout
    poly([(24, 2), (25, -1), (27, 2)])                         # ears
    poly([(27, 2), (28, -1), (29, 3)])
    poly([(6, 7), (0, 11), (1, 14), (7, 11)])                  # tail
    for lx in (7, 11, 17, 20):                                 # legs
        poly([(lx, 13), (lx + 2, 13), (lx + 2, 19), (lx, 19)])


def person(d, x, y, color=SIL, robe=None, hood=False):
    """A standing person, 8 wide and 20 tall, top-left at (x, y)."""
    d.rectangle([x + 2, y, x + 5, y + 3], fill=color)                       # head
    if hood:
        d.rectangle([x + 1, y - 1, x + 6, y + 1], fill=robe or color)
    d.polygon([(x + 1, y + 4), (x + 6, y + 4), (x + 7, y + 14), (x, y + 14)], fill=robe or color)   # body
    d.rectangle([x + 1, y + 14, x + 3, y + 19], fill=color)                 # legs
    d.rectangle([x + 4, y + 14, x + 6, y + 19], fill=color)


def hut(d, x, y, w=14, h=10, lit=True):
    d.polygon([(x - 2, y), (x + w // 2, y - 7), (x + w + 2, y)], fill=WOOD_DARK)
    d.rectangle([x, y, x + w, y + h], fill=WOOD)
    if lit:
        d.rectangle([x + w // 2 - 2, y + 3, x + w // 2 + 1, y + h], fill=GLOW)


def bubble(d, x, y, w, h, text=None, tail_left=True):
    d.rectangle([x, y, x + w, y + h], fill=(245, 240, 225, 255))
    ty = y + h + 1
    tx = x + 3 if tail_left else x + w - 5
    d.polygon([(tx, y + h), (tx + 3, y + h), (tx + (0 if tail_left else 3), ty + 2)], fill=(245, 240, 225, 255))
    if text == "dots":
        for i in range(3):
            d.rectangle([x + 3 + i * 4, y + h // 2, x + 4 + i * 4, y + h // 2 + 1], fill=SIL)
    elif text == "?":
        cx, cy = x + w // 2, y + 2
        for dx, dy in ((-1, 0), (0, 0), (1, 1), (0, 2), (0, 4)):
            d.point((cx + dx, cy + dy), fill=SIL)


# ---------------------------------------------------------------------------------------------------- the pictures
def art_guard():
    img, d = sky(seed=11)
    moon(d, 48, 14)
    hut(d, 1, 40, 9, 10)
    # the guard: spear, round shield and helmet, wolf at his side
    gx, gy = 14, 26
    d.line([(gx + 12, gy - 6), (gx + 12, gy + 24)], fill=WOOD, width=1)                      # spear shaft
    d.polygon([(gx + 11, gy - 6), (gx + 13, gy - 6), (gx + 12, gy - 11)], fill=IRON)          # spear tip
    person(d, gx, gy, color=SIL, robe=(48, 60, 92, 255))
    d.rectangle([gx + 1, gy - 1, gx + 6, gy + 1], fill=IRON_DARK)                             # helmet
    d.rectangle([gx + 1, gy + 1, gx + 6, gy + 1], fill=IRON)
    d.ellipse([gx + 7, gy + 5, gx + 15, gy + 13], fill=WOOD_DARK)                              # shield
    d.ellipse([gx + 9, gy + 7, gx + 13, gy + 11], fill=IRON)
    wolf(d, 32, 32, flip=True, scale=1)
    img.save(os.path.join(OUT, "guard.png"))


def art_armor():
    img, d = sky(seed=21)
    moon(d, 14, 14, 6)
    # a wolf in plate armor (iron plates with a highlight), drawn big
    wolf(d, 8, 22, scale=1, color=SIL)
    wolf(d, 8, 22, scale=1, color=SIL)
    d.rectangle([8 + 6, 22 + 6, 8 + 22, 22 + 12], fill=IRON_DARK)                             # back plate
    d.rectangle([8 + 6, 22 + 6, 8 + 22, 22 + 7], fill=IRON)
    d.rectangle([8 + 9, 22 + 6, 8 + 10, 22 + 12], fill=IRON)                                  # plate seams
    d.rectangle([8 + 15, 22 + 6, 8 + 16, 22 + 12], fill=IRON)
    d.polygon([(8 + 20, 22 + 7), (8 + 25, 22 + 3), (8 + 26, 22 + 5), (8 + 22, 22 + 12)], fill=IRON_DARK)   # neck guard
    d.rectangle([8 + 24, 22 + 2, 8 + 27, 22 + 3], fill=IRON)                                  # head plate
    # the six materials as little ingots along the bottom
    cols = [(150, 100, 60), (190, 112, 80), (200, 200, 205), (232, 190, 70), (90, 220, 220), (70, 56, 60)]
    for i, c in enumerate(cols):
        x = 6 + i * 9
        d.rectangle([x, 52, x + 6, 57], fill=tuple(c) + (255,))
        d.rectangle([x, 52, x + 6, 53], fill=tuple(min(255, v + 45) for v in c) + (255,))
    img.save(os.path.join(OUT, "armor.png"))


def art_trims():
    img, d = sky(top=(26, 24, 52), bottom=(52, 46, 84), horizon=64, ground=(52, 46, 84, 255), seed=31)
    # a smithing template (tan card with a pattern) -> an armor plate that now has a pattern
    d.rectangle([5, 20, 25, 42], fill=(60, 44, 30, 255))
    d.rectangle([6, 21, 24, 41], fill=(196, 168, 118, 255))
    d.rectangle([9, 24, 21, 38], fill=(150, 124, 84, 255))
    for i in range(4):                                         # the pattern: a wolf-ish zigzag
        d.rectangle([11 + i * 2, 28 + (i % 2) * 4, 12 + i * 2, 30 + (i % 2) * 4], fill=(70, 50, 30, 255))
    # arrow
    d.rectangle([28, 30, 36, 32], fill=MOON)
    d.polygon([(36, 27), (36, 35), (41, 31)], fill=MOON)
    # plate with a trim in gold and lapis
    d.rectangle([42, 18, 60, 44], fill=IRON_DARK)
    d.rectangle([43, 19, 59, 43], fill=IRON)
    for y in (24, 30, 36):
        d.rectangle([43, y, 59, y + 1], fill=GOLD)
    d.rectangle([43, 19, 44, 43], fill=(60, 90, 200, 255))
    d.rectangle([58, 19, 59, 43], fill=(60, 90, 200, 255))
    for x, y in ((12, 8), (50, 8), (30, 50), (8, 52), (56, 54)):                                 # sparkles
        d.point((x, y), fill=WHITE)
        d.point((x - 1, y), fill=(200, 200, 255, 255))
        d.point((x + 1, y), fill=(200, 200, 255, 255))
        d.point((x, y - 1), fill=(200, 200, 255, 255))
        d.point((x, y + 1), fill=(200, 200, 255, 255))
    img.save(os.path.join(OUT, "trims.png"))


def art_ruins():
    img = Image.new("RGBA", (64, 64), (24, 19, 19, 255))
    d = ImageDraw.Draw(img)
    rnd = random.Random(41)
    for _ in range(70):                                        # dark speckled cave stone
        d.point((rnd.randrange(64), rnd.randrange(64)), fill=(40, 32, 30, 255))
    d.rectangle([6, 10, 57, 56], outline=(60, 44, 36, 255))     # the cave mouth
    # crumbled houses, no lights
    for x, w, h in ((10, 12, 14), (26, 14, 20), (44, 10, 11)):
        d.rectangle([x, 52 - h, x + w, 52], fill=(104, 76, 62, 255))
        d.rectangle([x, 52 - h, x + w, 52 - h + 1], fill=(130, 94, 74, 255))
        for k in range(0, w, 4):                               # broken top edge
            d.rectangle([x + k, 52 - h - (k % 3 == 0), x + k + 1, 52 - h], fill=(24, 19, 19, 255))
        d.rectangle([x + w // 2 - 1, 52 - 6, x + w // 2 + 1, 52], fill=(30, 24, 22, 255))
    # the lonely, unlit totem cube in the middle
    d.rectangle([29, 26, 35, 32], fill=(120, 120, 124, 255))
    d.rectangle([29, 26, 35, 27], fill=(160, 160, 164, 255))
    # cobwebs in the corners
    for ox, oy, sx, sy in ((7, 11, 1, 1), (56, 11, -1, 1)):
        for k in range(1, 9):
            d.point((ox + sx * k, oy + sy * (k // 2)), fill=WHITE)
            d.point((ox + sx * (k // 2), oy + sy * k), fill=WHITE)
            d.point((ox + sx * k, oy + sy * k), fill=(200, 200, 200, 255))
    d.rectangle([0, 52, 63, 63], fill=(60, 44, 36, 255))
    img.save(os.path.join(OUT, "ruins.png"))


def art_talk():
    img, d = sky(seed=51)
    moon(d, 50, 12, 5)
    hut(d, 40, 40, 16, 10)
    # a villager (brown robe, long nose) and a person who talks to him
    person(d, 12, 30, color=SIL, robe=(96, 70, 50, 255))
    d.rectangle([15, 33, 16, 35], fill=(150, 120, 90, 255))                                   # the nose
    person(d, 28, 30, color=SIL, robe=(48, 70, 100, 255), hood=True)
    bubble(d, 5, 12, 18, 10, "dots", tail_left=False)
    bubble(d, 24, 4, 16, 10, "?", tail_left=True)
    img.save(os.path.join(OUT, "talk.png"))


def art_opinions():
    img, d = sky(seed=61)
    moods = [(RED, "angry"), ((235, 140, 60, 255), "wary"), ((170, 170, 180, 255), "doubt"),
             ((130, 210, 120, 255), "friendly"), (PINK, "devout")]
    for i, (col, kind) in enumerate(moods):
        x = 3 + i * 12
        person(d, x, 30, color=SIL, robe=(70, 56, 46, 255))
        d.rectangle([x + 2, 24, x + 5, 27], fill=col)                                         # the mood square above
        d.rectangle([x + 2, 24, x + 5, 24], fill=tuple(min(255, v + 40) for v in col[:3]) + (255,))
    # the scale of opinion, from hostile to devoted, as a bar
    for x in range(4, 60):
        t = (x - 4) / 55.0
        c = (int(200 + (236 - 200) * t), int(60 + (130 - 60) * t), int(54 + (170 - 54) * t), 255)
        d.rectangle([x, 8, x, 12], fill=c)
    d.rectangle([3, 7, 60, 13], outline=(240, 235, 215, 255))
    img.save(os.path.join(OUT, "opinions.png"))


def art_preachers():
    img, d = sky(seed=71)
    # a podium with a preacher in the middle, hate banner (red) on the left, compassion banner (pink) on the right
    d.rectangle([14, 46, 50, 52], fill=WOOD)
    d.rectangle([14, 46, 50, 47], fill=(140, 104, 74, 255))
    d.rectangle([4, 14, 8, 36], fill=(150, 40, 40, 255))
    d.polygon([(4, 36), (8, 36), (6, 40)], fill=(150, 40, 40, 255))
    d.rectangle([55, 14, 59, 36], fill=(220, 120, 160, 255))
    d.polygon([(55, 36), (59, 36), (57, 40)], fill=(220, 120, 160, 255))
    person(d, 28, 26, color=SIL, robe=(150, 110, 40, 255), hood=True)
    d.line([(27, 31), (22, 24)], fill=SIL)                                                    # raised arm
    d.line([(36, 31), (41, 24)], fill=SIL)
    for hx, hy in ((19, 22), (43, 22)):                                                       # a spark of each voice
        d.rectangle([hx, hy, hx + 1, hy + 1], fill=RED if hx < 30 else PINK)
    # the opinion bar of the village at the top: half red, half pink
    d.rectangle([10, 4, 53, 8], fill=(60, 30, 36, 255))
    d.rectangle([10, 4, 30, 8], fill=RED)
    d.rectangle([31, 4, 53, 8], fill=PINK)
    d.rectangle([9, 3, 54, 9], outline=(240, 235, 215, 255))
    img.save(os.path.join(OUT, "preachers.png"))


def art_raid():
    img, d = sky(top=(46, 18, 24), bottom=(110, 44, 40), ground=(30, 40, 34, 255), seed=81)
    moon(d, 50, 12, 5)
    hut(d, 2, 40, 10, 10)
    wolf(d, 5, 33, scale=1)                                                              # the defender wolf
    # furious villagers with torches and pitchforks marching in from the right
    for i, x in enumerate((39, 48, 56)):
        person(d, x, 30 + (i % 2) * 2, color=SIL, robe=(70, 40, 40, 255))
        d.line([(x - 1, 28 + (i % 2) * 2), (x - 1, 40 + (i % 2) * 2)], fill=WOOD, width=1)
        if i % 2 == 0:                                                                        # torch
            d.rectangle([x - 2, 24, x, 27], fill=(255, 150, 40, 255))
            d.point((x - 1, 23), fill=(255, 220, 90, 255))
        else:                                                                                 # pitchfork
            d.rectangle([x - 3, 26, x + 1, 26], fill=IRON)
            d.point((x - 3, 25), fill=IRON)
            d.point((x - 1, 25), fill=IRON)
            d.point((x + 1, 25), fill=IRON)
    img.save(os.path.join(OUT, "raid.png"))


ART = {"guard": art_guard, "armor": art_armor, "trims": art_trims, "ruins": art_ruins, "talk": art_talk,
       "opinions": art_opinions, "preachers": art_preachers, "raid": art_raid}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, fn in ART.items():
        fn()
        print("wrote", name + ".png")
