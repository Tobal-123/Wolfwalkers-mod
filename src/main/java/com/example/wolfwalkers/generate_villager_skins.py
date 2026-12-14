"""Paints the eight wolfwalker villager skins (64x64, vanilla villager UV layout). Edit or replace freely."""
import struct, zlib, os, random, sys
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src/main/resources/assets/wolfwalkers/textures/entity/wolfwalker")

def write_png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(c for p in row for c in p) for row in px)
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) \
         + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "wb").write(data)

def clamp(v): return max(0, min(255, int(v)))
def shade(c, k): return tuple(clamp(v * k) for v in c)

# name, u, v, w, h, d   (vanilla 1.20.1 VillagerModel)
BOXES = [("head", 0, 0, 8, 10, 8), ("nose", 24, 0, 2, 4, 2), ("body", 16, 20, 8, 12, 6),
         ("jacket", 0, 38, 8, 20, 6), ("arm", 44, 22, 4, 8, 4), ("armmid", 40, 38, 8, 4, 4), ("leg", 0, 22, 4, 12, 4),
         ("hat", 32, 0, 8, 10, 8), ("rim", 30, 47, 16, 16, 1)]
def face_rects(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "left": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "right": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
OWNER = {}
for name, u, v, w, h, d in BOXES:
    for face, (fx, fy, fw, fh) in face_rects(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                if fx + x < 64 and fy + y < 64: OWNER[(fx + x, fy + y)] = (name, face, x, y, fw, fh)

C = lambda r, g, b: (r, g, b)
ROLES = {
 "forager": dict(skin=C(224,172,130), hair=C(110,62,34), hat=C(219,190,100), band=C(70,130,70),
                 robe=C(122,112,70), robe2=C(167,140,92), body=C(190,170,130), arm=C(134,100,64), leg=C(92,72,52), kind="hat"),
 "shaman":  dict(skin=C(214,170,130), hair=C(60,40,30), hood=C(150,142,132), paint=C(51,160,96),
                 robe=C(96,56,130), robe2=C(220,180,70), body=C(70,40,100), arm=C(96,56,130), leg=C(60,45,70), kind="hood"),
 "hunter":  dict(skin=C(210,160,120), hair=C(90,54,30), band=C(88,102,62),
                 robe=C(88,102,62), robe2=C(228,218,190), body=C(122,86,52), arm=C(110,84,52), leg=C(70,60,44), kind="band"),
 "woodsman":dict(skin=C(200,150,110), hair=C(92,60,36), beard=C(92,60,36),
                 robe=C(118,82,50), robe2=C(150,108,70), body=C(170,150,130), arm=C(170,150,130), leg=C(72,76,60), kind="beard"),
 "shepherd":dict(skin=C(206,156,114), hair=C(60,42,30), beard=C(60,42,30),
                 robe=C(126,92,60), robe2=C(225,215,195), fox=C(205,110,50), body=C(150,120,86), arm=C(126,92,60), leg=C(84,66,48), kind="shepherd"),
 "baker":   dict(skin=C(226,178,138), hair=C(84,52,32), hat=C(245,241,230), band=C(178,40,48),
                 robe=C(150,104,66), robe2=C(245,241,230), body=C(120,84,56), arm=C(245,241,230), leg=C(70,56,46), kind="cap"),
 "guard":   dict(skin=C(210,164,124), hair=C(70,48,34), helm=C(150,156,164), band=C(96,100,108),
                 robe=C(70,98,72), robe2=C(176,180,188), body=C(112,114,120), arm=C(140,146,154), leg=C(70,62,58), kind="helm"),
 "hermit":  dict(skin=C(205,170,140), hood=C(86,120,70), beard=C(172,172,172),
                 robe=C(90,125,74), robe2=C(120,160,90), body=C(100,80,54), arm=C(90,125,74), leg=C(100,80,54), kind="hermit"),
}

def colour(role, p, box, face, lx, ly, fw, fh, rnd):
    k = p["kind"]; skin = p["skin"]
    if box == "rim":
        if k != "hat" or face not in ("front", "back"): return None
        edge = lx in (0, 15) or ly in (0, 15)
        c = p["hat"]
        if (lx // 2 + ly // 2) % 2 == 0: c = shade(c, 0.93)          # woven straw
        if (lx + ly) % 5 == 0: c = shade(c, 0.95)
        if edge: c = shade(c, 0.78)                                   # darker rolled edge
        elif lx in (1, 14) or ly in (1, 14): c = shade(c, 1.06)
        return c
    if box == "hat":
        if face == "bottom": return None
        if k in ("hood", "hermit"):
            hood = p["hood"]
            if face == "front":
                window = 1 <= lx <= 6 and ly >= 3
                if window: return None
                c = shade(hood, 1.12) if (lx in (0, 7) or ly == 0) else hood
            else:
                c = hood
            if k == "hermit" and rnd.random() < 0.25: c = p["robe2"]
            if k == "hood" and face == "top" and (lx in (1, 6) and ly in (1, 6)): c = shade(hood, 1.25)
            return c
        if k in ("hat", "cap"):
            if face == "top":
                top = p["hat"]
                if k == "hat": top = shade(top, 0.94 if (lx // 2 + ly // 2) % 2 else 1.04)   # woven crown
                if k == "cap" and (lx in (3, 4) or ly in (3, 4)): top = shade(top, 0.96)        # puffy cap, soft folds
                return top
            if ly <= 3:
                if ly == 3: return p["band"]
                if k == "cap" and lx % 2 == 1: return shade(p["hat"], 0.95)                      # pleats of the cap
                if k == "hat" and ly == 0: return shade(p["hat"], 0.9)                           # straw crown shading
                if k == "hat" and (lx // 2 + ly // 2) % 2 == 0: return shade(p["hat"], 0.95)
                if k == "hat" and face == "front" and ly == 2 and lx in (1, 5): return (200, 90, 170)   # flowers in the band
                if k == "hat" and face == "left" and ly == 2 and lx == 6: return (240, 240, 250)
                return p["hat"]
            return None   # hair lives on the head layer; strips on this inflated layer floated away from the head
        if k == "helm":
            if face == "top":
                return p["helm"] if (lx, ly) != (3, 3) and (lx, ly) != (4, 4) else shade(p["helm"], 1.18)
            if ly <= 3:
                if ly == 3: return p["band"]
                if ly == 1 and lx in (1, 6): return shade(p["helm"], 1.3)                     # rivets
                return p["helm"]
            if face == "front" and lx in (3, 4) and ly <= 6: return p["band"]                # nasal guard
            if face in ("left", "right") and 4 <= ly <= 6 and (lx >= 5 if face == "left" else lx <= 2): return p["helm"]   # cheek plates
            return None
        # bare-headed roles: hair gives the head some volume
        hair = p.get("hair", skin)
        if face == "top": return hair
        if face == "back": return hair if ly <= 8 else None
        if face in ("left", "right"):
            if ly <= 4: return hair
            if ly <= 7 and (lx <= 3 if face == "left" else lx >= 4): return hair
            return None
        if face == "front":
            if ly == 0: return hair
            if ly == 1 and lx not in (3, 4): return hair
            return None
    if box == "nose": return skin
    if box == "head":
        c = skin
        front = face == "front"
        hair_c = p.get("hair", skin)
        if k == "hood" or k == "hermit":
            hood = p["hood"]
            if face in ("top", "back", "bottom"): c = hood if face != "bottom" else skin
            elif face in ("left", "right"): c = hood
            elif front and (lx in (0, 7) or ly <= 2): c = shade(hood, 0.85)
            if k == "hermit" and (face in ("left", "right") and ly >= 6) : c = hood
        else:
            if face == "top": c = hair_c
            elif face == "back": c = hair_c if ly <= 7 else skin
            elif face in ("left", "right") and ly <= 4: c = hair_c
            elif front and ly <= 1: c = hair_c
            if k in ("hat", "cap"):
                if face == "top": c = p["hat"]
                elif face != "bottom" and ly <= 2: c = p["band"] if ly == 2 else p["hat"]
            if k == "band" and face != "bottom" and face != "top" and ly == 2: c = p["band"]
        # beards
        if "beard" in p and face != "top" and face != "bottom":
            b = p["beard"]
            if front and ly >= 8:
                if not (k == "shepherd" and lx in (0, 7)): c = b
            if face == "left" and lx >= 5 and ly >= 7: c = b
            if face == "right" and lx <= 2 and ly >= 7: c = b
        if k == "hermit" and front and ly >= 8 and 1 <= lx <= 6: c = p["beard"]
        if front:
            # Face proportions: forehead rows 2-5, brows row 6, eyes row 7 (level with the top of the nose box),
            # cheeks and mouth rows 8-9. The hat brim sits on row 4, so there is room between brim and brows.
            if ly == 7 and lx in (1, 2, 5, 6): c = (240, 240, 240)          # eyes
            if ly == 7 and lx in (2, 5): c = (50, 80, 60)                    # pupils
            if ly == 6 and lx in (1, 2, 5, 6) and k not in ("hood", "hermit"): c = shade(hair_c, 0.9)   # brows
            if ly == 6 and lx in (1, 2, 5, 6) and k in ("hood", "hermit"): c = shade(skin, 0.8)         # soft brow shadow under the hood
            if ly == 8 and k == "hood" and role == "shaman" and lx in (1, 6): c = p["paint"]            # face paint on the cheeks
            if ly == 9 and lx in (2, 3, 4, 5) and "beard" not in p and k != "hermit": c = shade(skin, 0.82) if lx in (2, 5) else shade(skin, 0.7)   # mouth
        return c
    if box == "jacket":
        c = p["robe"]
        if ly >= 17: c = shade(c, 0.8)
        if role == "shaman":
            c = p["robe"]
            if face == "back": c = (150, 142, 132) if ly < 16 else p["robe"]          # wolf-pelt cloak
            if ly <= 3 and face != "back": c = (150, 142, 132)
            if face == "front" and ly in (2, 3) and lx in (2, 3, 4, 5) and (lx + ly) % 2 == 0: c = (240, 235, 220)  # tooth necklace
            if ly <= 1 or ly >= 18: c = p["robe2"] if face != "back" else c
            if face == "front" and lx in (3, 4) and 2 <= ly <= 17: c = shade(p["robe"], 1.25)
        if k == "shepherd":
            if ly <= 3: c = p["robe2"]
            if ly <= 2 and face in ("left", "right"): c = p["fox"]
            if face == "back" and 1 <= ly <= 7 and 1 <= lx <= 6: c = p["fox"]
        if k == "band":
            if ly <= 2: c = p["robe2"]
            if face == "back" and 2 <= lx <= 4 and 2 <= ly <= 11: c = (110, 76, 44)   # quiver
            if face == "back" and lx in (3,) and ly in (1, 2): c = (235, 235, 225)      # arrow feathers
            if face == "front" and lx == min(6, ly // 2 + 1) and ly <= 14: c = (84, 58, 36)
        if k == "beard" and face == "front" and 3 <= lx <= 4 and 0 <= ly <= 6: c = p["robe2"]
        if k == "beard" and face in ("left", "right") and ly <= 3: c = p["robe2"]   # fur trim on the shoulders
        if k == "beard" and face == "front" and 1 <= lx <= 6 and 6 <= ly <= 16: c = p["robe2"]
        if k == "hat" and face == "front" and ly in (9, 10): c = p["robe2"]
        if k == "hat" and face == "front" and lx == min(6, ly // 2 + 1) and ly <= 12: c = (96, 66, 40)   # bag strap
        if k == "hat" and ly <= 2: c = shade(p["robe2"], 1.05)                                          # fur trim
        if k == "hat" and face == "front" and ly == 12 and lx in (1, 5): c = (120, 50, 150)  # berries in the pouch
        if k == "cap":
            if ly <= 2: c = p["band"]                                                     # red scarf
            elif face == "front" and 1 <= lx <= 6 and ly >= 5: c = shade(p["robe2"], 0.97 if ly % 2 else 1.0)   # white apron
            elif face == "front" and lx in (1, 6) and 3 <= ly <= 4: c = p["robe2"]       # apron straps
        if k == "hermit" and rnd.random() < 0.22: c = p["robe2"]
        if k == "helm":
            c = p["body"] if (lx + ly) % 2 else shade(p["body"], 0.86)                       # chain mail
            if face == "front" and 1 <= lx <= 6 and 3 <= ly <= 17: c = p["robe"] if lx not in (1, 6) else shade(p["robe"], 0.8)   # tabard
            if face == "front" and lx in (3, 4) and ly in (5, 6): c = (232, 200, 72)         # wolf-moon badge
            if face == "back" and 1 <= lx <= 6 and 3 <= ly <= 17: c = p["robe"]
            if ly <= 2: c = p["robe2"]                                                       # steel pauldrons
            if ly == 12: c = (96, 66, 40)                                                    # belt
        if ly in (8, 9) and k != "hermit": c = shade(c, 0.78)
        return c
    if box == "body":
        c = p["body"]
        if ly >= 9: c = shade(c, 0.78)
        return c
    if box in ("arm", "armmid"):
        c = p["arm"]
        if k == "beard": c = skin
        if k == "beard" and box == "arm" and ly in (3, 4): c = (225, 215, 195)   # fur cuff
        if box == "arm" and ly >= 6: c = skin
        if box == "armmid" and face in ("front", "back") and (lx <= 1 or lx >= 6): c = skin
        return c
    if box == "leg":
        c = p["leg"]
        if ly >= 9: c = shade(c, 0.65)
        return c
    return skin

for role, p in ROLES.items():
    if len(sys.argv) > 1 and role not in sys.argv[1:]: continue      # e.g. python3 generate_villager_skins.py baker
    rnd = random.Random(zlib.crc32(role.encode()) & 0xffff)
    img = [[(0, 0, 0, 0)] * 64 for _ in range(64)]
    for (x, y), (box, face, lx, ly, fw, fh) in OWNER.items():
        c = colour(role, p, box, face, lx, ly, fw, fh, rnd)
        if c is None: continue
        n = rnd.randint(-7, 7)
        img[y][x] = (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255)
    write_png(OUT + f"/{role}.png", 64, 64, img)
print("villager skins written")
