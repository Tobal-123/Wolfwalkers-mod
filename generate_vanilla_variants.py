#!/usr/bin/env python3
"""Draws the textures of the vanilla wolf variants from the mod's own "timber" coat (original art). Needs Pillow."""
import os
import random
from PIL import Image

SRC = "src/main/resources/assets/wolfwalkers/textures/entity/wolf/"
OUT = SRC + "vanilla/"

# name: (fur, belly/muzzle, iris, pattern, pattern colour)
VARIANTS = {
    "woods":    ((112, 90, 68),   (188, 167, 135), (196, 140, 40),  None, None),
    "ashen":    ((150, 156, 170), (224, 228, 234), (176, 132, 52),  None, None),
    "black":    ((34, 32, 36),    (78, 72, 76),    (214, 160, 50),  None, None),
    "chestnut": ((138, 82, 50),   (232, 216, 196), (120, 78, 30),   None, None),
    "rusty":    ((172, 76, 34),   (226, 150, 92),  (214, 170, 40),  None, None),
    "spotted":  ((196, 156, 98),  (236, 222, 188), (150, 100, 30),  "spots", (70, 48, 34)),
    "striped":  ((202, 140, 80),  (238, 208, 160), (170, 112, 36),  "stripes", (96, 56, 36)),
    "snowy":    ((236, 238, 242), (255, 255, 255), (80, 160, 210),  None, None),
}


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def main():
    base = Image.open(SRC + "timber.png").convert("RGBA")
    closed = Image.open(SRC + "timber_sleep.png").convert("RGBA")
    pixels = [(x, y) for y in range(32) for x in range(64)]
    eyes = {p for p in pixels if base.getpixel(p) != closed.getpixel(p)}
    low, high = lum((141, 115, 85)), lum((222, 201, 160))   # timber fur and belly
    os.makedirs(OUT, exist_ok=True)

    for name, (fur, belly, iris, pattern, mark) in VARIANTS.items():
        rng = random.Random(name)
        marks = set()
        if pattern:
            for _ in range(90 if pattern == "spots" else 70):
                x, y = rng.randrange(64), rng.randrange(32)
                size = (2, rng.choice((1, 2))) if pattern == "spots" else (1, rng.choice((2, 3)))
                marks.update((x + i, y + j) for i in range(size[0]) for j in range(size[1]))
            marks = {(x, y) for x, y in marks if not (x < 16 and y < 12)}   # keep the face clean

        def paint(source, p):
            r, g, b, a = source.getpixel(p)
            l = lum((r, g, b))
            if l < 45:                       # nose and claws
                return (r, g, b, a)
            t = (l - low) / (high - low)
            colour = [fur[i] + (belly[i] - fur[i]) * t for i in range(3)]
            if p in marks and t < 0.6:
                colour = mark
            return tuple(max(0, min(255, round(v))) for v in colour) + (a,)

        def draw(source, keep_eyes):
            img = Image.new("RGBA", source.size)
            for p in pixels:
                img.putpixel(p, paint(source, p))
            if keep_eyes:                    # white of the eye stays; only the iris takes the variant colour
                for p in eyes:
                    r, g, b, a = source.getpixel(p)
                    if max(r, g, b) - min(r, g, b) > 100:
                        img.putpixel(p, iris + (a,))
                    else:
                        img.putpixel(p, (r, g, b, a))
            return img

        awake = draw(base, True)
        awake.save(OUT + name + ".png")
        draw(closed, False).save(OUT + name + "_sleep.png")
        angry = awake.copy()
        for x in (3, 4, 5, 8, 9, 10):        # dark brow
            angry.putpixel((x, 5), (30, 20, 18, 255))
        for p in eyes:
            r, g, b, a = angry.getpixel(p)
            if (r, g, b) == iris:
                angry.putpixel(p, (200, 30, 24, 255))
        angry.save(OUT + name + "_angry.png")


if __name__ == "__main__":
    main()
