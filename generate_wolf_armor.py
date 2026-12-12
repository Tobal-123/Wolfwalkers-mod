"""Paints the wolf armor: 6 worn textures (64x32, vanilla wolf UV layout), the leather overlay and 7 item icons (16x16).

Run from the repo root: python3 generate_wolf_armor.py   (needs Pillow). Edit the palettes or the plate() rules freely.
The worn texture is drawn by the renderer over the wolf model (slightly inflated), so only the armoured parts are opaque.
"""
import os
import random
import zlib
from PIL import Image

ROOT = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/wolfwalkers/textures")
WORN = os.path.join(ASSETS, "entity/wolf_armor")
ICONS = os.path.join(ASSETS, "item")

# name: (u, v, w, h, d)   vanilla 1.20.1 WolfModel
BOXES = {
    "head": (0, 0, 6, 6, 4), "snout": (0, 10, 3, 3, 4), "body": (18, 14, 6, 9, 6),
    "mane": (21, 0, 8, 6, 7), "leg": (0, 18, 2, 8, 2),
}


def face_rects(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "left": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "right": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, k):
    return tuple(clamp(x * k) for x in c)


def mix(a, b, t):
    return tuple(clamp(a[i] * (1 - t) + b[i] * t) for i in range(3))


PAL = {
    "leather":   dict(base=(205, 205, 205), light=(235, 235, 235), dark=(150, 150, 150)),
    "copper":    dict(base=(196, 106, 70), light=(228, 138, 96), dark=(148, 76, 50), rust=(66, 160, 140), rivet=(104, 52, 36)),
    "iron":      dict(base=(196, 200, 205), light=(228, 231, 235), dark=(134, 138, 146), mail=(150, 154, 162), strap=(96, 70, 48)),
    "gold":      dict(base=(246, 204, 56), light=(255, 234, 118), dark=(184, 134, 28), gem=(158, 96, 214), gem_l=(204, 160, 248), gem_d=(98, 58, 156)),
    "diamond":   dict(base=(84, 224, 214), light=(172, 255, 250), dark=(36, 150, 164), strap=(30, 34, 74)),
    "netherite": dict(base=(72, 64, 68), light=(98, 88, 92), dark=(44, 38, 42), gold=(238, 188, 58), red=(150, 30, 40)),
}


def hv(*a):
    return zlib.crc32(repr(a).encode()) & 0xffff


def plate(tier, box, face, lx, ly, fw, fh, rnd):
    """Colour (r, g, b) of the worn armor at that texel, or None where the wolf shows through."""
    p = PAL[tier]
    # ---- coverage: which parts carry armor
    if box in ("snout",):
        return None
    if box == "head":
        if face == "bottom":
            return None
        if face == "front" and ly > 1:
            return None
        if face in ("left", "right") and ly > 2:
            return None
        if face == "back" and ly > 3:
            return None
    if box == "leg":
        if face == "top":
            return None
        if face != "bottom" and 2 <= ly <= 4:
            return None            # the fur shows between the thigh guard and the boot
    c = p["base"]
    edge = lx in (0, fw - 1) or ly in (0, fh - 1)
    # soft light from the top-left, dark on the bottom-right
    if lx + ly < (fw + fh) / 4:
        c = p["light"] if tier != "leather" else p["light"]
    elif lx + ly > (fw + fh) * 0.8:
        c = shade(c, 0.9)
    if edge:
        c = p["dark"] if tier not in ("netherite",) else shade(p["base"], 0.72)
    # ---- tier details
    if tier == "leather":
        if (lx % 3 == 2) and not edge:
            c = shade(c, 0.86)                       # stitching
        if box == "mane" and face == "back" and lx in (2, 5):
            c = shade(c, 0.78)
    elif tier == "copper":
        if not edge and hv(box, face, lx // 2, ly // 2) % 100 < 34:
            c = mix(c, p["rust"], 0.8 if hv(lx, ly, box) % 3 else 0.45)       # verdigris patches
        if (lx, ly) in ((1, 1), (fw - 2, 1), (1, fh - 2), (fw - 2, fh - 2)) and fw > 3 and fh > 3:
            c = p["rivet"]
        if box in ("body", "mane") and face in ("left", "right") and ly == fh // 2:
            c = p["dark"]                                                     # plate seam
    elif tier == "iron":
        if box in ("body",) and face in ("left", "right", "front"):
            c = p["mail"] if (lx + ly) % 2 == 0 else shade(p["mail"], 1.22)    # chain mail flank
            if edge:
                c = p["dark"]
        if box == "mane" and face in ("left", "right") and ly >= fh - 2:
            c = p["mail"] if (lx + ly) % 2 == 0 else shade(p["mail"], 1.2)
        if (lx, ly) in ((1, 1), (fw - 2, 1)) and fw > 3 and fh > 3:
            c = p["dark"]                                                      # rivets
        if box == "body" and face == "front" and lx in (fw // 2 - 1, fw // 2):
            c = p["strap"]                                                     # belly strap
    elif tier == "gold":
        cx, cy = (fw - 1) / 2, (fh - 1) / 2
        if box in ("mane", "body") and face in ("left", "right", "back") and fw >= 5 and fh >= 5:
            d = abs(lx - cx) / (fw / 2.4) + abs(ly - cy) / (fh / 2.4)
            if d <= 0.55:
                c = p["gem_l"] if lx <= cx and ly <= cy else p["gem"]
            elif d <= 0.95:
                c = p["gem_d"]
        if box in ("body",) and face in ("front",) and lx in (fw // 2 - 1, fw // 2):
            c = p["gem"]
        if box == "leg" and ly in (6, 7) and face != "bottom":
            c = p["gem"] if (lx + ly) % 2 else p["gem_d"]
    elif tier == "diamond":
        if not edge and (lx * 3 + ly * 5) % 7 == 0:
            c = p["light"]                                                     # facets
        if box == "body" and face in ("front", "left", "right") and ly >= fh - 3:
            c = p["strap"] if not edge else shade(p["strap"], 0.7)             # dark underside, like the concept
        if box == "mane" and face in ("left", "right") and ly == fh - 1:
            c = p["strap"]
        if box == "mane" and face == "back" and lx in (fw // 2 - 1, fw // 2):
            c = p["dark"]
    elif tier == "netherite":
        if edge:
            c = p["gold"] if box in ("mane", "body") and face in ("left", "right", "back") else shade(p["base"], 0.7)
        elif (box in ("body", "mane") and face in ("left", "right") and ly == fh // 2):
            c = p["red"]
        elif box == "mane" and face == "back" and lx in (fw // 2 - 1, fw // 2):
            c = p["red"]
        elif box == "leg" and ly in (0, 7):
            c = p["gold"]
        if not edge and hv(box, face, lx, ly) % 9 == 0:
            c = shade(c, 1.15)
    n = rnd.randint(-5, 5)
    return tuple(clamp(x + n) for x in c)


def overlay(box, face, lx, ly, fw, fh, rnd):
    """Leather only: the parts that are NOT dyed (fur trim, belts, buckles)."""
    fur = (236, 226, 202)
    fur_d = (205, 190, 160)
    belt = (104, 70, 44)
    buckle = (232, 190, 70)
    if box == "mane" and face in ("left", "right", "back", "front") and ly == 0:
        return fur if rnd.random() < 0.8 else fur_d                     # fur collar
    if box == "mane" and face == "back" and lx in (1, fw - 2) and ly > 0:
        return belt
    if box == "body" and face in ("left", "right", "back") and ly in (3, 4):
        if face == "back" and lx == fw // 2 and ly == 3:
            return buckle
        return belt
    if box == "leg" and face not in ("top", "bottom") and ly >= 5:
        return fur if (lx + ly) % 3 else fur_d                          # fur boots
    if box == "head" and face in ("top",) and (lx in (0, fw - 1) or ly in (0, fh - 1)):
        return fur
    return None


def build_worn():
    os.makedirs(WORN, exist_ok=True)
    for tier in PAL:
        rnd = random.Random(zlib.crc32(tier.encode()))
        img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        ov = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        for box, (u, v, w, h, d) in BOXES.items():
            for face, (fx, fy, fw, fh) in face_rects(u, v, w, h, d).items():
                for y in range(fh):
                    for x in range(fw):
                        c = plate(tier, box, face, x, y, fw, fh, rnd)
                        if c is not None:
                            img.putpixel((fx + x, fy + y), c + (255,))
                        if tier == "leather":
                            o = overlay(box, face, x, y, fw, fh, rnd)
                            if o is not None:
                                ov.putpixel((fx + x, fy + y), o + (255,))
        img.save(os.path.join(WORN, tier + ".png"))
        if tier == "leather":
            ov.save(os.path.join(WORN, "leather_overlay.png"))


# ---------------------------------------------------------------------------------------------- item icons
MASK = [
    "................",
    "..XXXX....XXXX..",
    ".XXXXXX..XXXXXX.",
    ".XXXXXXXXXXXXXX.",
    ".XXXXXXXXXXXXXX.",
    "..XXXXXXXXXXXX..",
    "...XXXXXXXXXX...",
    "...XXXXXXXXXX...",
    "...XXXXXXXXXX...",
    "...XXXXXXXXXX...",
    "...XXXXXXXXXX...",
    "...XXX.XX.XXX...",
    "...XXX....XXX...",
    "....XX....XX....",
    "................",
    "................",
]


def icon(tier):
    p = PAL[tier]
    rnd = random.Random(zlib.crc32(("icon" + tier).encode()))
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    ov = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    filled = {(x, y) for y, row in enumerate(MASK) for x, ch in enumerate(row) if ch == "X"}
    for (x, y) in filled:
        outline = any((x + dx, y + dy) not in filled for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        c = p["base"]
        if x + y < 9:
            c = p["light"]
        if x + y > 18:
            c = shade(c, 0.88)
        if outline:
            c = shade(p["dark"], 0.8)
        elif tier == "copper" and hv(x // 2, y // 2) % 100 < 30:
            c = mix(c, p["rust"], 0.7)
        elif tier == "iron" and y >= 8:
            c = p["mail"] if (x + y) % 2 == 0 else shade(p["mail"], 1.2)
        elif tier == "gold" and abs(x - 7.5) + abs(y - 7.5) < 2.6:
            c = p["gem_l"] if x <= 7 and y <= 7 else p["gem"]
        elif tier == "diamond" and y >= 9:
            c = p["strap"]
        elif tier == "diamond" and (x * 3 + y * 5) % 7 == 0:
            c = p["light"]
        elif tier == "netherite":
            if y == 4 and 3 <= x <= 12:
                c = p["gold"]
            if y in (8,) and 4 <= x <= 11:
                c = p["red"]
        n = rnd.randint(-5, 5)
        im.putpixel((x, y), tuple(clamp(v + n) for v in c) + (255,))
    if tier == "leather":
        for x in range(2, 14):
            if (x, 4) in filled:
                ov.putpixel((x, 3), (236, 226, 202, 255))
        for y in range(7, 9):
            for x in range(4, 12):
                ov.putpixel((x, y), (104, 70, 44, 255))
        ov.putpixel((7, 7), (232, 190, 70, 255))
        ov.putpixel((8, 7), (232, 190, 70, 255))
        for x in (4, 5, 10, 11):
            ov.putpixel((x, 12), (236, 226, 202, 255))
    return im, ov


def build_icons():
    os.makedirs(ICONS, exist_ok=True)
    names = {"leather": "leather", "copper": "copper", "iron": "iron", "gold": "gold", "diamond": "diamond",
             "netherite": "netherite"}
    for tier, nm in names.items():
        im, ov = icon(tier)
        im.save(os.path.join(ICONS, f"{nm}_wolf_armor.png"))
        if tier == "leather":
            ov.save(os.path.join(ICONS, "leather_wolf_armor_overlay.png"))


if __name__ == "__main__":
    build_worn()
    build_icons()
    print("wolf armor textures written")
