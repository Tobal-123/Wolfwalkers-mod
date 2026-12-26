#!/usr/bin/env python3
"""Caras y túnicas de María y José, y UV dentro del sprite en los modelos que miden más de un bloque.
Sin UV explícitas, Minecraft las calcula desde las coordenadas y, fuera de 0..16, toma píxeles de otras texturas."""
import json, random, pathlib
from PIL import Image

A = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/assets/wolfwalkers"
T, M = A / "textures/block", A / "models/block"
SKIN, DARK, LIP = (214, 164, 124), (46, 32, 28), (166, 96, 84)

def face(name, hair, beard=None):
    img = Image.new("RGBA", (8, 8), SKIN + (255,))
    put = lambda c, *ps: [img.putpixel(p, c + (255,)) for p in ps]
    put(hair, *[(x, 0) for x in range(8)], (0, 1), (7, 1), (0, 2), (7, 2))
    put(DARK, (2, 3), (5, 3))
    put((196, 140, 104), (3, 4), (4, 4))
    if beard:
        put(beard, *[(x, y) for y in (5, 6, 7) for x in range(8)], (0, 3), (0, 4), (7, 3), (7, 4))
        put(LIP, (3, 5), (4, 5))
    else:
        put((222, 142, 120), (1, 4), (6, 4))
        put(LIP, (3, 6), (4, 6))
    img.resize((16, 16), Image.NEAREST).save(T / f"{name}.png")

def robe(name, base):
    rng = random.Random(name)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        fold = (-18, -6, 6, 10, 4, -4)[x % 6]        # pliegues verticales suaves
        for y in range(16):
            j = fold + rng.randint(-3, 3)
            img.putpixel((x, y), tuple(max(0, min(255, c + j)) for c in base) + (255,))
    img.save(T / f"{name}.png")

def span(a, b):
    size = min(b - a, 16)
    start = max(0, min(a, 16 - size))
    return start, start + size

def uv(side, f, t):
    (x1, y1, z1), (x2, y2, z2) = f, t
    u, v = {"north": ((16 - x2, 16 - x1), (16 - y2, 16 - y1)), "south": ((x1, x2), (16 - y2, 16 - y1)),
            "west": ((z1, z2), (16 - y2, 16 - y1)), "east": ((16 - z2, 16 - z1), (16 - y2, 16 - y1)),
            "up": ((x1, x2), (z1, z2)), "down": ((x1, x2), (16 - z2, 16 - z1))}[side]
    (u1, u2), (v1, v2) = span(*u), span(*v)
    return [u1, v1, u2, v2]

face("fx_mary_face", (92, 56, 34))
face("fx_joseph_face", (74, 48, 32), beard=(96, 66, 44))
robe("fx_mary_robe", (66, 92, 156))
robe("fx_joseph_robe", (128, 86, 54))

for name in ("mary", "joseph"):
    path = M / f"nativity_{name}.json"
    m = json.loads(path.read_text(encoding="utf-8"))
    # los ojos ahora van pintados en la cara
    m["elements"] = [e for e in m["elements"] if not (e["from"][1] == 17 and e["faces"]["north"]["texture"] == "#fx_black")]
    old = "#fx_blue" if name == "mary" else "#fx_brown"
    for e in m["elements"]:
        for f in e["faces"].values():
            if f["texture"] == old:
                f["texture"] = "#robe"
        if e["from"] == [5.5, 15, 5.5]:
            e["faces"]["north"] = {"texture": "#face", "uv": [0, 0, 16, 16]}
    m["textures"].pop("fx_black", None)
    m["textures"].pop(old[1:], None)
    m["textures"].update(robe=f"wolfwalkers:block/fx_{name}_robe", face=f"wolfwalkers:block/fx_{name}_face",
                         particle=f"wolfwalkers:block/fx_{name}_robe")
    path.write_text(json.dumps(m, indent=2) + "\n", encoding="utf-8")

for path in M.glob("*.json"):
    m = json.loads(path.read_text(encoding="utf-8"))
    els = m.get("elements", [])
    if not any(v < 0 or v > 16 for e in els for v in e["from"] + e["to"]):
        continue
    for e in els:
        for side, f in list(e["faces"].items()):
            if "uv" not in f:
                e["faces"][side] = {**f, "uv": uv(side, e["from"], e["to"])}
    path.write_text(json.dumps(m, indent=2) + "\n", encoding="utf-8")
    print("UV corregidas:", path.name)
