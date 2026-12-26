#!/usr/bin/env python3
"""Textura del ganso (64x64) y ojos del lobo PALE. Las cajas coinciden con client/GooseModel.java. Requiere Pillow."""
import math, pathlib, random
from PIL import Image

A = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/assets/wolfwalkers/textures/entity"
rng = random.Random(1621)
img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

WHITE, SHADE, GREY, DARK = (236, 234, 228), (210, 208, 204), (176, 176, 178), (92, 90, 94)
ORANGE, TIP = (232, 134, 40), (245, 216, 180)


def tone(c, k):
    return tuple(max(0, min(255, round(v + k))) for v in c) + (255,)


def box(u, v, w, h, d, paint):
    """paint(cara, x, y, ancho, alto) -> color. Disposición estándar de UV de una caja."""
    faces = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
             "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
    for face, (fx, fy, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                img.putpixel((fx + x, fy + y), tone(paint(face, x, y, fw, fh), rng.randint(-5, 5)))


def plumage(base):
    def paint(face, x, y, w, h):
        c = SHADE if y % 3 == 2 and (x + y // 3) % 3 == 0 else base
        if face == "bottom":
            return tuple(v * 0.88 for v in c)
        if face == "top":
            return tuple(min(255, v * 1.03) for v in c)
        return c
    return paint


box(0, 0, 7, 7, 11, plumage(WHITE))
box(36, 0, 3, 9, 3, plumage(WHITE))


def head(face, x, y, w, h):
    if face in ("left", "right"):
        front = x if face == "left" else w - 1 - x          # el ojo, hacia delante
        if (front, y) == (1, 1):
            return (20, 16, 18)
        if (front, y) == (0, 1):
            return ORANGE
    return WHITE


box(48, 0, 4, 4, 4, head)
box(48, 8, 2, 2, 3, lambda f, x, y, w, h: TIP if (f == "front" and y == 0) else
    tone(ORANGE, -45 if (f in ("left", "right") and y == 1) else 0)[:3])
box(0, 18, 5, 3, 3, lambda f, x, y, w, h: WHITE if y == 0 or f == "top" else SHADE)


def wing(face, x, y, w, h):
    if face in ("left", "right"):
        rear = x > w // 2 if face == "right" else x < w // 2
        if y >= 3 and rear:
            return DARK if y == 4 else GREY                 # plumas de vuelo
        return SHADE if (y == 2 and x % 2 == 0) or y == 4 else WHITE
    return SHADE


box(34, 18, 1, 5, 9, wing)
box(0, 32, 1, 4, 1, lambda f, x, y, w, h: tone(ORANGE, -25 if y % 2 else 0)[:3])
box(4, 32, 3, 1, 3, lambda f, x, y, w, h: tone(ORANGE, -30 if (x == 1 and f == "top") else -5)[:3])
img.save(A / "goose.png")

eyes = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
for x in (5, 8):
    eyes.putpixel((x, 6), (255, 255, 255, 255))
eyes.save(A / "wolf/eyes_pale.png")
