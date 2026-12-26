#!/usr/bin/env python3
"""Texturas navideñas a 32x32 (bloques fx_*, paja, piedra celta e iconos de comida).
Ejecutar después de generate_christmas_assets.py y arreglar_figuras.py. Determinista. Requiere Pillow."""
import math, pathlib, random
from PIL import Image, ImageDraw

A = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/assets/wolfwalkers/textures"
N = 32


def mix(c, k):
    """k>0 aclara hacia un tono cálido; k<0 oscurece hacia un tono frío (sombras con color, no grises)."""
    target = (255, 244, 214) if k > 0 else (28, 16, 36)
    k = abs(k)
    return tuple(round(v + (t - v) * k) for v, t in zip(c, target))


class Tex:
    def __init__(self, base=None, seed=""):
        self.img = Image.new("RGBA", (N, N), (base + (255,)) if base else (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def p(self, x, y, c):
        self.img.putpixel((x % N, y % N), tuple(c[:3]) + (255,))

    def get(self, x, y):
        return self.img.getpixel((x % N, y % N))

    def grain(self, amount):
        """Variación suave por manchas de 2x2: textura sin ruido de televisor."""
        for x in range(0, N, 2):
            for y in range(0, N, 2):
                k = self.rng.choice((-amount, 0, 0, amount))
                for dx in (0, 1):
                    for dy in (0, 1):
                        self.p(x + dx, y + dy, mix(self.get(x + dx, y + dy)[:3], k))

    def save(self, kind, name):
        self.img.save(A / kind / f"{name}.png")


# ------------------------------------------------------------------ materiales
def wood(name, base):
    t = Tex(base, name)
    for row in range(4):
        y0, offset = row * 8, t.rng.randrange(N)
        tone = t.rng.choice((-0.07, 0, 0.05))
        for x in range(N):
            for y in range(8):
                t.p(x, y0 + y, mix(base, tone))
            t.p(x, y0, mix(base, tone + 0.14))          # canto iluminado
            t.p(x, y0 + 7, mix(base, -0.45))            # junta
        for _ in range(7):                              # vetas
            x, y, length = t.rng.randrange(N), y0 + t.rng.randrange(2, 6), t.rng.randrange(5, 13)
            for i in range(length):
                t.p(x + i, y + (1 if i > length * 0.6 else 0), mix(base, tone - 0.18))
        for y in range(1, 7):
            t.p(offset, y0 + y, mix(base, -0.38))
        t.p(offset + 2, y0 + 3, mix(base, -0.55)); t.p(offset - 3, y0 + 3, mix(base, -0.55))  # clavos
    t.save("block", name)


def cloth(name, base, folds=True):
    t = Tex(base, name)
    for x in range(N):
        fold = 0.13 * math.sin(x * math.tau / 11 + 0.8) if folds else 0
        for y in range(N):
            weave = 0.05 if (x + y) % 2 == 0 else -0.04
            t.p(x, y, mix(base, fold + weave))
    t.save("block", name)


def foliage(name, base, berries=None):
    t = Tex(mix(base, -0.5), name)
    for i in range(70):
        cx, cy = t.rng.randrange(N), t.rng.randrange(N)
        tone = t.rng.choice((-0.15, 0, 0.1, 0.18))
        dx = t.rng.choice((-1, 1))
        for k in range(-3, 4):                          # hoja en diagonal con nervio
            half = 2 - abs(k) // 2
            for w in range(-half, half + 1):
                t.p(cx + k * dx + w, cy + k - w * dx, mix(base, tone + (0.06 if w < 0 else -0.08)))
            t.p(cx + k * dx, cy + k, mix(base, tone + 0.22))
    if berries:
        for _ in range(6):
            x, y = t.rng.randrange(2, N - 3), t.rng.randrange(2, N - 3)
            for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                t.p(x + dx, y + dy, berries)
            t.p(x, y, mix(berries, 0.5)); t.p(x + 1, y + 2, mix(base, -0.55))
    t.save("block", name)


def straw(name, base, vertical=True, bands=False):
    t = Tex(mix(base, -0.28), name)
    for i in range(190):
        x, y, length = t.rng.randrange(N), t.rng.randrange(N), t.rng.randrange(5, 12)
        tone = t.rng.choice((-0.12, 0, 0.12, 0.25))
        lean = t.rng.choice((-1, 0, 0, 1))
        for k in range(length):
            a, b = x + (lean if k > length // 2 else 0), y + k
            t.p(*((a, b) if vertical else (b, a)), mix(base, tone - (0.2 if k == length - 1 else 0)))
    if bands:
        for y in (6, 22):
            for x in range(N):
                t.p(x, y, mix((124, 82, 40), 0.15 if x % 4 < 2 else 0)); t.p(x, y + 1, mix((124, 82, 40), -0.2))
                t.p(x, y + 2, mix(base, -0.45))
    t.save("block", name)


def stones(name, base, moss=False):
    t = Tex(mix(base, -0.4), name)
    for row in range(4):
        x = -t.rng.randrange(8)
        while x < N - 8 + 8:
            w = t.rng.randrange(8, 13)
            tone = t.rng.choice((-0.08, 0, 0.08))
            for i in range(1, min(w, N)):
                for j in range(1, 8):
                    edge = 0.18 if j == 1 or i == 1 else (-0.18 if j == 7 or i == w - 1 else 0)
                    t.p(x + i, row * 8 + j, mix(base, tone + edge))
            x += w
    t.grain(0.05)
    if moss:
        for _ in range(60):
            t.p(t.rng.randrange(N), t.rng.randrange(22, N), mix((86, 112, 56), t.rng.choice((-0.2, 0, 0.15))))
    t.save("block", name)


def metal(name, base, shine):
    t = Tex(base, name)
    for x in range(N):
        band = 0.22 * math.exp(-((x - 9) / 3.0) ** 2) * shine + 0.10 * math.exp(-((x - 23) / 2.0) ** 2) * shine
        for y in range(N):
            t.p(x, y, mix(base, band - 0.12 * (y / N)))
    t.grain(0.045)
    for x, y in ((3, 3), (27, 3), (3, 27), (27, 27), (15, 15)):
        t.p(x, y, mix(base, 0.45)); t.p(x + 1, y, mix(base, 0.1)); t.p(x, y + 1, mix(base, 0.1)); t.p(x + 1, y + 1, mix(base, -0.45))
    t.save("block", name)


def soft(name, base, amount):
    t = Tex(base, name)
    for y in range(N):
        for x in range(N):
            t.p(x, y, mix(base, amount * (0.5 - y / N)))
    t.grain(amount / 3)
    t.save("block", name)


def flame():
    t = Tex((255, 140, 30), "flame")
    for x in range(N):
        for y in range(N):
            core = max(0.0, 1 - math.hypot((x - 15.5) / 13, (y - 19) / 17))
            c = (214, 66, 20) if core < 0.12 else (255, 140, 30) if core < 0.34 else (255, 196, 60) if core < 0.62 else (255, 244, 190)
            t.p(x, y, c)
    t.save("block", "fx_flame")


def wool(name, base):
    t = Tex(base, name)
    for gy in range(0, N, 4):
        for gx in range(0, N, 4):
            ox = gx + (2 if (gy // 4) % 2 else 0)
            for dx, dy, k in ((1, 0, .2), (2, 0, .2), (0, 1, .12), (1, 1, .05), (2, 1, .05), (3, 1, -.08),
                              (0, 2, 0), (1, 2, -.05), (2, 2, -.1), (3, 2, -.14), (1, 3, -.18), (2, 3, -.2)):
                t.p(ox + dx, gy + dy, mix(base, k))
    t.save("block", name)


def celtic():
    base = (118, 122, 112)
    t = Tex(base, "celtic")
    t.grain(0.08)
    dark, light = mix(base, -0.45), mix(base, 0.3)
    def carve(x, y):
        t.p(x, y, dark); t.p(x + 1, y + 1, light if t.get(x + 1, y + 1)[:3] != dark else dark)
    for a in range(0, 360, 3):                          # aro de la cruz
        for r in (8, 9):
            carve(round(15.5 + r * math.cos(math.radians(a))), round(11.5 + r * math.sin(math.radians(a))))
    for i in range(1, 30):
        for x in (13, 18):
            if not 10 <= i <= 13: carve(x, i)
    for i in range(4, 28):
        for y in (9, 14):
            if not 14 <= i <= 17: carve(i, y)
    for i in range(12):                                 # nudo trenzado en el fuste
        carve(14 + round(1.5 + 1.5 * math.sin(i * math.pi / 3)), 18 + i)
        carve(14 + round(1.5 - 1.5 * math.sin(i * math.pi / 3)), 18 + i)
    for _ in range(90):
        x, y = t.rng.randrange(N), int(N - 1 - abs(t.rng.gauss(0, 4)))
        t.p(x, max(0, y), mix((86, 112, 56), t.rng.choice((-0.2, 0, 0.18))))
    t.save("block", "celtic_stone")


def face(name, hair, beard=None):
    """La cara ocupa el cuarto superior izquierdo (UV 0..8), igual que la versión 16x16."""
    skin = (222, 170, 130)
    t = Tex(skin, name)
    d = ImageDraw.Draw(t.img)
    f = lambda c: c + (255,)
    d.rectangle([0, 0, 15, 2], fill=f(hair)); d.rectangle([0, 3, 1, 11], fill=f(hair)); d.rectangle([14, 3, 15, 11], fill=f(hair))
    d.line([2, 3, 6, 3], fill=f(mix(hair, 0.18))); d.line([9, 3, 13, 3], fill=f(mix(hair, 0.18)))
    for x in (3, 10):
        d.line([x, 5, x + 2, 5], fill=f(mix(hair, -0.1)))                     # cejas
        d.rectangle([x, 6, x + 2, 7], fill=f((246, 240, 232)))
        d.rectangle([x + 1, 6, x + 1, 7], fill=f((54, 40, 36)))
    d.line([7, 7, 7, 9], fill=f(mix(skin, -0.14))); d.point((8, 9), fill=f(mix(skin, -0.22)))
    for x in (3, 4, 11, 12):
        d.point((x, 9), fill=f((226, 142, 120)))
    if beard:
        d.rectangle([2, 10, 13, 15], fill=f(beard)); d.rectangle([4, 15, 11, 15], fill=f(mix(beard, -0.2)))
        d.line([5, 10, 10, 10], fill=f(mix(beard, -0.25)))
        d.line([6, 11, 9, 11], fill=f((150, 84, 76)))
        for x, y in ((3, 12), (6, 13), (10, 12), (12, 13), (8, 14)):
            d.point((x, y), fill=f(mix(beard, 0.2)))
    else:
        d.line([6, 11, 9, 11], fill=f((176, 96, 88))); d.line([7, 12, 8, 12], fill=f((206, 128, 112)))
    t.save("block", name)


# ------------------------------------------------------------------ iconos (luz arriba a la izquierda, contorno de color)
def shade(mask_fn, base, seed, texture=None):
    t = Tex(None, seed)
    cells = {(x, y) for x in range(N) for y in range(N) if mask_fn(x + .5, y + .5)}
    xs, ys = [c[0] for c in cells], [c[1] for c in cells]
    w, h = max(xs) - min(xs) + 1, max(ys) - min(ys) + 1
    for x, y in cells:
        u, v = (x - min(xs)) / w, (y - min(ys)) / h
        light = 0.34 - math.hypot(u - 0.3, v - 0.25) * 0.75
        light = round(light * 7) / 7                    # pocos tonos: aspecto de pixel art
        c = mix(base, max(-0.45, min(0.4, light)))
        if texture:
            c = texture(x, y, c)
        if any((x + dx, y + dy) not in cells for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            c = mix(base, -0.62)
        t.p(x, y, c)
    return t


def ell(cx, cy, rx, ry, angle=0.0):
    ca, sa = math.cos(angle), math.sin(angle)
    return lambda x, y: (((x - cx) * ca + (y - cy) * sa) / rx) ** 2 + ((-(x - cx) * sa + (y - cy) * ca) / ry) ** 2 <= 1


def over(t, other):
    t.img.alpha_composite(other.img)
    return t


def bread(name, base, oats):
    t = shade(ell(16, 18, 14, 9, -0.12), base, name)
    d = ImageDraw.Draw(t.img)
    for x in (9, 15, 21):
        d.line([x, 12, x + 4, 19], fill=mix(base, 0.55) + (255,), width=2); d.line([x + 2, 12, x + 5, 17], fill=mix(base, -0.3) + (255,))
    for _ in range(26):
        x, y = t.rng.randrange(5, 28), t.rng.randrange(12, 25)
        if t.get(x, y)[3]: t.p(x, y, (238, 214, 160) if oats else mix(base, -0.35))
    t.save("item", name)


def poultry(name, skin, raw):
    t = shade(ell(14, 19, 11, 9, -0.35), skin, name)
    over(t, shade(ell(18, 21, 7, 5.5, -0.6), mix(skin, -0.08), name + "leg"))
    d = ImageDraw.Draw(t.img)
    bone, edge = (240, 228, 204, 255), (112, 90, 70, 255)
    d.line([21, 17, 27, 9], fill=edge, width=5); d.line([21, 17, 27, 9], fill=bone, width=3)
    for cx, cy in ((26, 7), (29, 10)):
        d.ellipse([cx - 2, cy - 2, cx + 2, cy + 2], fill=bone, outline=edge)
    if raw:
        for x, y in ((8, 16), (11, 14), (9, 20), (13, 22), (15, 16)):
            t.p(x, y, mix(skin, 0.45))
    else:
        for x, y in ((7, 16), (8, 15), (9, 14), (10, 14), (11, 13), (16, 19), (17, 18)):
            t.p(x, y, (255, 214, 140))
        for x, y in ((5, 27), (7, 28), (9, 28), (24, 27), (26, 26)):
            d.ellipse([x - 2, y - 1, x + 1, y + 1], fill=(92, 130, 60, 255))
    t.save("item", name)


def roast_goose(name="roast_goose", skin=(170, 90, 32), gloss=(255, 206, 128)):
    t = shade(ell(16, 25, 15.5, 5), (156, 160, 166), "platter")
    d = ImageDraw.Draw(t.img)
    over(t, shade(ell(16, 17, 11, 9), skin, "goose_body"))
    d = ImageDraw.Draw(t.img)
    bone, edge = (240, 228, 204, 255), (112, 90, 70, 255)
    for side in (-1, 1):
        over(t, shade(ell(16 + side * 8, 20, 5, 4, side * 0.6), mix(skin, -0.1), f"drum{side}"))
        d = ImageDraw.Draw(t.img)
        d.line([16 + side * 10, 17, 16 + side * 13, 12], fill=edge, width=4)
        d.line([16 + side * 10, 17, 16 + side * 13, 12], fill=bone, width=2)
        d.ellipse([16 + side * 13 - 2, 9, 16 + side * 13 + 2, 13], fill=bone, outline=edge)
    for x, y in ((11, 13), (12, 12), (13, 11), (14, 11), (15, 10), (19, 13)):
        t.p(x, y, gloss)
    for x, c in ((6, (170, 40, 40)), (9, (92, 130, 60)), (23, (92, 130, 60)), (26, (170, 40, 40))):
        d.ellipse([x - 1, 24, x + 2, 27], fill=c + (255,))
    t.save("item", name)


def pie():
    crust = (206, 152, 78)
    t = shade(lambda x, y: ell(16, 17, 14, 10)(x, y) and y <= 19 or (19 < y <= 26 and 4 + (y - 19) * 0.5 <= x <= 28 - (y - 19) * 0.5),
              crust, "pie", lambda x, y, c: mix((146, 96, 52), 0.1 if x % 4 < 2 else -0.15) if y > 19 else c)
    d = ImageDraw.Draw(t.img)
    for x in range(3, 29, 4):
        d.ellipse([x - 1, 17, x + 3, 21], fill=mix(crust, 0.12) + (255,), outline=mix(crust, -0.45) + (255,))
    for x in (11, 16, 21):
        d.line([x, 11, x - 1, 14], fill=(110, 54, 30, 255), width=2)
    d.line([13, 8, 19, 8], fill=(255, 226, 160, 255))
    t.save("item", "meat_pie")


def nuts():
    w = shade(ell(16, 16, 10, 11), (156, 112, 70), "walnut")
    for y in range(6, 27):
        w.p(16, y, (92, 62, 40)); w.p(15, y, (206, 164, 112))
    for x0, y0 in ((10, 10), (9, 15), (11, 20), (21, 10), (22, 16), (20, 21)):
        for i, (dx, dy) in enumerate(((0, 0), (1, 1), (2, 1), (3, 0), (2, -1))):
            w.p(x0 + dx - 1, y0 + dy, (98, 66, 40)); w.p(x0 + dx - 1, y0 + dy + 1, (188, 144, 96))
    w.save("item", "walnut")
    h = shade(lambda x, y: ell(16, 19, 10, 9)(x, y) or (6 < y < 15 and abs(x - 16) < (y - 5) * 0.9), (174, 100, 48), "hazel",
              lambda x, y, c: mix((214, 176, 122), -0.12 if (x + y) % 3 == 0 else 0.05) if y >= 23 else c)
    for y in range(9, 22):
        h.p(11 + (y - 9) // 7, y, (232, 170, 102))
    h.p(16, 6, (90, 60, 34)); h.p(16, 5, (90, 60, 34))
    h.save("item", "hazelnut")


def dried():
    t = shade(ell(11, 21, 8, 7, 0.4), (150, 38, 44), "d1")
    over(t, shade(ell(22, 21, 8, 6.5, -0.5), (122, 66, 30), "d2"))
    over(t, shade(ell(16, 11, 8, 7, 0.2), (206, 140, 40), "d3"))
    for x, y in ((9, 19), (12, 22), (8, 23), (21, 20), (24, 22), (14, 10), (17, 13), (19, 9)):
        t.p(x, y, mix(t.get(x, y)[:3], -0.3)); t.p(x - 1, y - 1, mix(t.get(x - 1, y - 1)[:3], 0.3))
    t.save("item", "dried_fruit")


def turnip():
    t = shade(lambda x, y: ell(16, 19, 9, 8.5)(x, y) or (26 < y < 31 and abs(x - 16) < (31 - y) * 0.45),
              (228, 218, 196), "turnip", lambda x, y, c: mix((142, 68, 122), 0.12 if x < 14 else -0.1) if y < 17 + (x % 3 == 0) else c)
    for cx, cy, a in ((10, 7, 0.8), (22, 7, -0.8), (16, 6, 1.57)):
        leaf = shade(ell(cx, cy, 6, 3, a), (92, 134, 62), f"leaf{cx}")
        ImageDraw.Draw(leaf.img).line([16, 12, cx, cy], fill=(176, 204, 120, 255))
        over(t, leaf)
    t.save("item", "turnip")


def main():
    wood("fx_wood", (132, 90, 52)); wood("fx_wood_dark", (84, 54, 34)); wood("fx_brown", (124, 82, 52))
    cloth("fx_linen", (222, 206, 170)); cloth("fx_blue", (58, 82, 146)); cloth("fx_red", (164, 36, 42))
    cloth("fx_mary_robe", (58, 82, 146)); cloth("fx_joseph_robe", (128, 82, 50))
    foliage("fx_leaf", (44, 92, 46), berries=(176, 30, 36)); foliage("fx_ivy", (82, 122, 52))
    foliage("fx_laurel", (110, 134, 74)); foliage("fx_moss", (88, 116, 54))
    straw("fx_straw", (196, 160, 78), vertical=False); straw("thatch_side", (194, 156, 74), bands=True)
    straw("thatch_top", (170, 136, 68))
    stones("fx_stone", (132, 130, 122)); stones("fx_grey", (138, 130, 124))
    metal("fx_iron", (70, 68, 74), 1.0); metal("fx_gold", (220, 172, 58), 1.5)
    wool("fx_wool", (230, 224, 210)); soft("fx_black", (44, 36, 36), 0.22); soft("fx_skin", (218, 166, 126), 0.14)
    soft("fx_bread", (196, 146, 84), 0.3)
    flame(); celtic()
    face("fx_mary_face", (92, 60, 40)); face("fx_joseph_face", (78, 52, 34), beard=(94, 64, 42))
    bread("oat_bread", (204, 164, 100), True); bread("barley_bread", (152, 102, 58), False)
    roast_goose()
    roast_goose("raw_roast_goose", (226, 164, 140), (250, 214, 196))
    poultry("raw_goose", (226, 160, 148), True)
    pie(); nuts(); dried(); turnip()


if __name__ == "__main__":
    main()
