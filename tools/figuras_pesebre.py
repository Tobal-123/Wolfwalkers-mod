#!/usr/bin/env python3
"""María y José: cabeza de 6x6 (1 píxel de cara = 1 unidad) y todo dentro del bloque,
sin sombreado ambiental, para que la cara no se deforme ni se oscurezca.
Ejecutar después de generate_christmas_assets.py y arreglar_figuras.py."""
import json, pathlib
from PIL import Image

A = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/assets/wolfwalkers"
T, M = A / "textures/block", A / "models/block"
PAL = {"s": (222, 174, 134), "S": (204, 152, 114), "h": (92, 58, 36), "b": (104, 70, 46),
       "e": (52, 36, 32), "w": (240, 236, 228), "r": (220, 140, 120), "l": (164, 88, 80)}
FACES = {   # 6x6, igual que la cara del modelo
    "mary": ["hhhhhh", "hssssh", "sesses", "srSSrs", "ssllss", "ssssss"],
    "joseph": ["hhhhhh", "hssssh", "sesses", "ssSSss", "bbllbb", "bbbbbb"],
}

def save_face(name, rows):
    img = Image.new("RGBA", (16, 16), PAL["s"] + (255,))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            img.putpixel((x, y), PAL[c] + (255,))
    img.save(T / f"fx_{name}_face.png")

def box(f, t, tex, face=None):
    (x1, y1, z1), (x2, y2, z2) = f, t
    uvs = {"north": [16 - x2, 16 - y2, 16 - x1, 16 - y1], "south": [x1, 16 - y2, x2, 16 - y1],
           "west": [z1, 16 - y2, z2, 16 - y1], "east": [16 - z2, 16 - y2, 16 - z1, 16 - y1],
           "up": [x1, z1, x2, z2], "down": [x1, 16 - z2, x2, 16 - z1]}
    faces = {s: {"texture": tex, "uv": uv} for s, uv in uvs.items()}
    if face:
        faces["north"] = {"texture": face, "uv": [0, 0, 6, 6]}
    return {"from": f, "to": t, "faces": faces}

def person(name, cover, extra):
    els = [box([3.5, 0, 4.5], [12.5, 4, 11.5], "#robe"),
           box([5, 4, 6], [11, 9.5, 10], "#robe"),
           box([3.5, 4.5, 6], [5, 9.5, 9], "#robe"),
           box([11, 4.5, 6], [12.5, 9.5, 9], "#robe"),
           box([6.5, 5.5, 4.5], [9.5, 7, 6], "#fx_skin"),
           box([5, 9.5, 5], [11, 15.5, 11], "#fx_skin", "#face"),
           box([4.5, 15.5, 5], [11.5, 16, 11.5], cover)] + extra
    tex = {"fx_skin": "wolfwalkers:block/fx_skin", "robe": f"wolfwalkers:block/fx_{name}_robe",
           "face": f"wolfwalkers:block/fx_{name}_face", "particle": f"wolfwalkers:block/fx_{name}_robe"}
    for t in {f["texture"][1:] for e in els for f in e["faces"].values()} - set(tex):
        tex[t] = f"wolfwalkers:block/{t}"
    model = {"parent": "minecraft:block/block", "ambientocclusion": False,
             "render_type": "minecraft:cutout", "textures": tex, "elements": els}
    (M / f"nativity_{name}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")

for n, rows in FACES.items():
    save_face(n, rows)

V = "#fx_linen"   # velo: detrás y a los lados, sin tapar la cara
person("mary", V, [box([4.5, 7.5, 11], [11.5, 15.5, 12], V),
                   box([4.5, 9.5, 6], [5, 15.5, 11], V), box([11, 9.5, 6], [11.5, 15.5, 11], V)])
H = "#fx_wood_dark"   # pelo, barba bajo el mentón y cayado
person("joseph", H, [box([4.5, 11, 11], [11.5, 15.5, 11.5], H),
                     box([4.5, 12, 7], [5, 15.5, 11], H), box([11, 12, 7], [11.5, 15.5, 11], H),
                     box([6, 8.5, 4.7], [10, 9.5, 6], H),
                     box([13, 0, 6.5], [14, 16, 7.5], "#fx_wood")])
