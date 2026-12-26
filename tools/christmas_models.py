# Modelos 3D (lo ejecuta generate_christmas_assets.py; comparte sus funciones).
for n, c in {"fx_leaf": DARK, "fx_ivy": MOSS, "fx_laurel": (104, 124, 72), "fx_blue": (62, 84, 140), "fx_skin": (214, 164, 124),
             "fx_brown": (118, 80, 52), "fx_grey": (132, 126, 122), "fx_wool": (228, 222, 208), "fx_black": (40, 34, 32),
             "fx_bread": (196, 150, 90), "fx_gold": (222, 180, 70)}.items():
    save(noise(c), "block", n)

def clusters(leaf, spots, berries=False):
    parts = [([0, 8, 15], [16, 9, 16], "fx_wood_dark")]
    for i, (x, y) in enumerate(spots):
        z = 12 + (i * 7) % 3                       # profundidades distintas: se ve volumen
        parts.append(([x, y, z], [x + 4, y + 2.5, z + 2], leaf))
        parts.append(([x + 1, y - 1, z + 1], [x + 3, y + 3.5, z + 2.5], leaf))
        if berries and i % 2 == 0:
            parts.append(([x + 1.5, y, z - 1], [x + 3, y + 1.5, z + .5], "fx_red"))
    return parts

ring = [(int(round(6 + np.cos(a) * 4.5)), round(6.5 + np.sin(a) * 4.5, 1)) for a in np.linspace(0, 6.283, 10)[:-1]]
hanging = {
    "holly_bough": clusters("fx_leaf", [(0, 7), (3, 10), (5, 6), (8, 9), (11, 7), (12, 10)], True),
    "ivy_garland": clusters("fx_ivy", [(0, 11), (2, 8), (4, 5), (6, 2), (9, 6), (12, 9)]),
    "laurel_bough": clusters("fx_laurel", [(0, 7), (3, 9), (6, 7), (9, 9), (12, 7)]),
    "door_wreath": clusters("fx_leaf", ring, True)[1:],
    "straw_cross": [([7, 2, 14.5], [9, 14, 16], "fx_straw"), ([2, 7, 14], [14, 9, 15.5], "fx_straw"), ([6, 6, 13], [10, 10, 14.5], "fx_wood")],
    "nativity_star": [([7, 1, 14], [9, 15, 15.5], "fx_gold"), ([1, 7, 14], [15, 9, 15.5], "fx_gold"), ([5, 5, 13], [11, 11, 14.5], "fx_gold")],
}

def person(robe, veil, extra):
    return [([4, 0, 5], [12, 7, 11], robe), ([5, 7, 6], [11, 15, 10], robe), ([5.5, 15, 5.5], [10.5, 20, 10.5], "fx_skin"),
            ([5, 19, 6], [11, 21.5, 11], veil), ([5, 14, 9.5], [11, 20, 11.5], veil),
            ([3.5, 9, 5], [5, 14, 8], robe), ([11, 9, 5], [12.5, 14, 8], robe), ([6.5, 9, 4], [9.5, 11, 6], "fx_skin"),
            ([6.5, 17, 5.2], [7.3, 17.8, 5.6], "fx_black"), ([8.7, 17, 5.2], [9.5, 17.8, 5.6], "fx_black")] + extra

def beast(body, muzzle, extra, height=5):
    return ([([x, 0, z], [x + 2, height, z + 2], body) for x in (4, 10) for z in (4, 11)]
            + [([3.5, height, 3], [12.5, height + 6, 14], body), ([5, height + 3, -0.5], [11, height + 8, 4], body),
               ([6, height + 3, -2], [10, height + 5.5, 0], muzzle),
               ([5.5, height + 6, -0.8], [6.5, height + 7, -0.4], "fx_black"), ([9.5, height + 6, -0.8], [10.5, height + 7, -0.4], "fx_black"),
               ([7.5, height, 14], [8.5, height + 5, 15], body)] + extra)

solid.update({
    "christmas_candle": [([5, 0, 5], [11, 1, 11], IR), ([10.5, 1, 7], [12.5, 3, 9], IR), ([6.5, 1, 6.5], [9.5, 10, 9.5], LN),
                         ([9.5, 6, 7], [10.2, 9, 8], LN), ([7.5, 10, 7.5], [8.5, 13, 8.5], FL)],
    "rustic_chair": [([x, 0, z], [x + 2, 7, z + 2], WD) for x in (3, 11) for z in (3, 11)]
        + [([3, 7, 3], [13, 9, 13], W), ([3, 9, 11], [5, 18, 13], WD), ([11, 9, 11], [13, 18, 13], WD),
           ([5, 15, 11.5], [11, 18, 12.5], W), ([5, 11, 11.5], [11, 13, 12.5], W)],
    "nativity_mary": person("fx_blue", "fx_linen", []),
    "nativity_joseph": person("fx_brown", "fx_wood_dark", [([6, 13.5, 4.8], [10, 16, 6], "fx_wood_dark"), ([13, 0, 5], [14, 23, 6], "fx_wood")]),
    "nativity_child": [([3, 0, 4], [5, 3, 12], WD), ([11, 0, 4], [13, 3, 12], WD), ([2, 3, 4], [14, 5, 12], W),
                       ([2, 5, 3], [14, 7, 5], W), ([2, 5, 11], [14, 7, 13], W), ([2.5, 5, 5], [13.5, 6.5, 11], SW),
                       ([4, 6.5, 6], [10, 9, 10], LN), ([10, 6.5, 6], [13, 9.5, 10], "fx_skin")],
    "nativity_ox": beast("fx_brown", "fx_linen", [([3, 13, 1], [5, 14.5, 2], LN), ([11, 13, 1], [13, 14.5, 2], LN)]),
    "nativity_donkey": beast("fx_grey", "fx_wool", [([5, 14, 1], [6.5, 19, 2.5], "fx_grey"), ([9.5, 14, 1], [11, 19, 2.5], "fx_grey"),
                                                    ([7, 11, 3], [9, 14, 9], "fx_black")], 6),
    "nativity_sheep": beast("fx_wool", "fx_black", [([4.5, 9, 4], [11.5, 10.5, 12], "fx_wool")], 3),
})
for n, parts in {**solid, **hanging}.items():
    model(n, parts)
for n in wall:
    dump(A / f"models/item/{n}.json", {"parent": f"wolfwalkers:block/{n}"})
for n in hanging:
    if n not in wall:
        dump(A / f"models/item/{n}.json", {"parent": f"wolfwalkers:block/{n}"})
    wall.setdefault(n, None)

# platos sobre la mesa (la mesa es facing + dish)
plate = ([3, 16, 3], [13, 16.6, 13], WD)
dishes = [
    [([4.5, 16.6, 5.5], [11.5, 20, 10.5], "fx_bread")],
    [([4, 16.6, 4], [8, 19.5, 11], W), ([8.5, 16.6, 6], [12, 19, 12], W)],
    [([4.5, 16.6, 5], [11.5, 20.5, 11], W), ([11.5, 18, 7], [13, 19, 9], LN), ([3, 18, 7], [4.5, 19, 9], LN)],
    [([4, 16.6, 4], [12, 19, 12], "fx_bread"), ([5, 19, 5], [11, 20, 11], W)],
    [([x, 16.6, z], [x + 3, 18.6, z + 3], c) for x, z, c in [(4, 4, RD), (8, 5, WD), (5, 8, "fx_gold"), (9, 9, RD)]],
    [([x, 16.6, z], [x + 2.5, 18.8, z + 2.5], W) for x, z in [(4, 5), (7, 4), (9, 7), (5, 9), (8, 10)]],
    [([x, 16.6, z], [x + 2, 18.5, z + 2], "fx_brown") for x, z in [(5, 4), (8, 5), (4, 8), (10, 8), (7, 10)]],
    [([x, 16.6, z], [x + 3.5, 20, z + 3.5], RD) for x, z in [(4, 4), (8.5, 6), (5, 9)]],
]
for i, d in enumerate(dishes, 1):
    model(f"dish_{i}", [plate] + d)
