#!/usr/bin/env python3
"""Vista isométrica rápida de una plantilla .nbt (para revisar sin abrir el juego). Uso: preview_structure.py plantilla.nbt salida.png [giro 0-3]"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw
import nbtio

COL = [("campfire", (255, 140, 40)), ("lantern", (255, 210, 90)), ("chess_board", (200, 40, 160)), ("glass", (150, 200, 230)),
       ("white_wool", (240, 240, 240)), ("black_wool", (25, 25, 25)), ("moss", (90, 140, 50)), ("hay", (200, 170, 50)),
       ("bone", (230, 225, 200)), ("dark_oak", (70, 45, 25)), ("spruce", (95, 70, 40)), ("oak", (170, 135, 80)),
       ("mossy_cobble", (95, 125, 90)), ("cobble", (120, 120, 120)), ("stone", (135, 135, 135)), ("podzol", (95, 65, 30)),
       ("dirt_path", (150, 125, 70)), ("barrel", (120, 85, 45)), ("smoker", (90, 90, 90)), ("furnace", (100, 100, 100)),
       ("door", (140, 100, 60)), ("chain", (60, 60, 70)), ("cauldron", (50, 50, 55)), ("brewing", (200, 200, 200)),
       ("carpet", (120, 170, 80)), ("fence", (140, 105, 60)), ("log", (80, 55, 30))]


def color(name):
    n = name.replace("minecraft:", "").replace("wolfwalkers:", "")
    for k, c in COL:
        if k in n:
            return c
    return (180, 100, 180)


def main():
    root = nbtio.load_file(sys.argv[1]).v
    rot = int(sys.argv[3]) if len(sys.argv) > 3 else 0
    maxy = int(sys.argv[4]) if len(sys.argv) > 4 else 999
    sx, sy, sz = [i.v for i in root["size"].v]
    pal = [p.v["Name"].v for p in root["palette"].v]
    blocks = []
    for b in root["blocks"].v:
        x, y, z = [i.v for i in b.v["pos"].v]
        n = pal[b.v["state"].v]
        if n in ("minecraft:air", "minecraft:structure_void") or y >= maxy:
            continue
        for _ in range(rot):
            x, z = sz - 1 - z, x
        blocks.append((x, y, z, n))
    ex = [(int(e.v["blockPos"].v[0].v), int(e.v["blockPos"].v[1].v), int(e.v["blockPos"].v[2].v)) for e in root["entities"].v]
    W = sx if rot % 2 == 0 else sz
    D = sz if rot % 2 == 0 else sx
    s = 12
    img = Image.new("RGB", ((W + D) * s + 20, (W + D) * s // 2 + sy * s + 30), (200, 225, 245))
    d = ImageDraw.Draw(img)
    ox, oy = D * s + 10, sy * s + 10
    def pt(x, y, z): return (ox + (x - z) * s, oy + (x + z) * s // 2 - y * s)
    for x, y, z, n in sorted(blocks, key=lambda b: (b[0] + b[2], b[1])):
        c = color(n)
        top = [pt(x, y + 1, z), pt(x + 1, y + 1, z), pt(x + 1, y + 1, z + 1), pt(x, y + 1, z + 1)]
        left = [pt(x, y + 1, z + 1), pt(x + 1, y + 1, z + 1), pt(x + 1, y, z + 1), pt(x, y, z + 1)]
        right = [pt(x + 1, y + 1, z), pt(x + 1, y + 1, z + 1), pt(x + 1, y, z + 1), pt(x + 1, y, z)]
        d.polygon(left, fill=tuple(int(v * .7) for v in c)); d.polygon(right, fill=tuple(int(v * .55) for v in c)); d.polygon(top, fill=c)
    for (x, y, z) in ex:
        for _ in range(rot):
            x, z = sz - 1 - z, x
        px, py = pt(x + .5, y + 1.0, z + .5)
        d.ellipse([px - 3, py - 8, px + 3, py - 2], fill=(255, 0, 0))
    img.save(sys.argv[2])


main()
