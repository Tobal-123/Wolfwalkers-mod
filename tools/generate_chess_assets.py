"""Genera el atlas de piezas del tablero (textures/gui/chess_pieces.png, 96x32) y la textura del tablero (block/chess_board.png).
Fila 0 = blancas (Wolfwalkers: crema y verde azulado). Fila 1 = negras (aldeanos: marrón y esmeralda).
Cada pieza es una silueta de 16x16; las estatuillas 3D con rasgos de cada cultura son otra fase."""
from PIL import Image
import os

SHAPES = {
 "pawn": [
  "................",
  "................",
  "................",
  "......####......",
  ".....#oooo#.....",
  ".....#oaao#.....",
  "......####......",
  ".....#oooo#.....",
  "......#oo#......",
  "......#oo#......",
  ".....#oooo#.....",
  "....#oooooo#....",
  "....#aaaaaa#....",
  "...#oooooooo#...",
  "...##########...",
  "................"],
 "knight": [
  "................",
  "......##........",
  ".....#oo##......",
  "....#oooooo#....",
  "...#ooaooooo#...",
  "...#oooooooo#...",
  "..##ooo#oooo#...",
  ".#oo#oo##ooo#...",
  ".#oo#oooooo#....",
  "..##.#oooooo#...",
  ".....#oooooo#...",
  "....#oooooooo#..",
  "....#aaaaaaaa#..",
  "...#oooooooooo#.",
  "...############.",
  "................"],
 "bishop": [
  "................",
  ".......##.......",
  "......#oo#......",
  ".....#oaao#.....",
  "....#ooaaoo#....",
  "....#oooooo#....",
  "....#oo##oo#....",
  ".....#oooo#.....",
  "......#oo#......",
  ".....#oooo#.....",
  "......#oo#......",
  "....#oooooo#....",
  "....#aaaaaa#....",
  "...#oooooooo#...",
  "...##########...",
  "................"],
 "rook": [
  "................",
  "..##.##..##.##..",
  "..#o##o##o##o#..",
  "..#oooooooooo#..",
  "...#oooooooo#...",
  "....#oaaaao#....",
  "....#oooooo#....",
  "....#oooooo#....",
  "....#oooooo#....",
  "....#oooooo#....",
  "...#oooooooo#...",
  "..#oooooooooo#..",
  "..#aaaaaaaaaa#..",
  "..############..",
  "................",
  "................"],
 "queen": [
  "......#..#......",
  "..#..#a##a#..#..",
  ".#a#.#oaao#.#a#.",
  ".#o#.#oooo#.#o#.",
  "..#o#oooooo#o#..",
  "..#oooooooooo#..",
  "...#oooooooo#...",
  "....#oaaaao#....",
  ".....#oooo#.....",
  "....#oooooo#....",
  ".....#oooo#.....",
  "...#oooooooo#...",
  "...#aaaaaaaa#...",
  "..#oooooooooo#..",
  "..############..",
  "................"],
 "king": [
  ".......##.......",
  "......#aa#......",
  ".....##aa##.....",
  ".......##.......",
  "....#oooooo#....",
  "...#oooooooo#...",
  "...#ooaooaoo#...",
  "...#oooooooo#...",
  "....#oooooo#....",
  ".....#oaao#.....",
  "....#oooooo#....",
  "...#oooooooo#...",
  "...#aaaaaaaa#...",
  "..#oooooooooo#..",
  "..############..",
  "................"],
}
ORDER = ["pawn", "knight", "bishop", "rook", "queen", "king"]
PALETTES = [  # outline, body, accent
  ((58, 46, 34, 255), (242, 235, 211, 255), (79, 163, 165, 255)),   # blancas
  ((26, 18, 12, 255), (110, 82, 58, 255), (63, 166, 107, 255)),     # negras
]
here = os.path.dirname(os.path.abspath(__file__))
res = os.path.join(here, "..", "src", "main", "resources", "assets", "wolfwalkers", "textures")
os.makedirs(os.path.join(res, "gui"), exist_ok=True)
os.makedirs(os.path.join(res, "block"), exist_ok=True)

atlas = Image.new("RGBA", (96, 32), (0, 0, 0, 0))
for row, (out, body, acc) in enumerate(PALETTES):
    for col, name in enumerate(ORDER):
        for y, line in enumerate(SHAPES[name]):
            assert len(line) == 16, (name, y, len(line))
            for x, ch in enumerate(line):
                c = {"#": out, "o": body, "a": acc}.get(ch)
                if c:
                    atlas.putpixel((col * 16 + x, row * 16 + y), c)
# (el atlas de piezas ahora sale de process_chess_pieces.py con el arte definitivo; ya no se escribe aquí)

# tablero: 16x16, 8x8 casillas de 2x2 px, marco de madera de 1px alrededor no cabe: casillas a pantalla completa
board = Image.new("RGBA", (16, 16))
for sq in range(64):
    r, f = divmod(sq, 8)
    col = (232, 211, 168, 255) if (r + f) % 2 == 0 else (156, 114, 72, 255)   # fila 7 (abajo) = primera fila: a1 oscura
    for dy in range(2):
        for dx in range(2):
            board.putpixel((f * 2 + dx, r * 2 + dy), col)
board.save(os.path.join(res, "block", "chess_board_top.png"))
side = Image.new("RGBA", (16, 16), (92, 62, 36, 255))
for x in range(16):
    side.putpixel((x, 0), (120, 84, 50, 255))
    side.putpixel((x, 15), (62, 40, 22, 255))
side.save(os.path.join(res, "block", "chess_board_side.png"))
# icono del ítem: el tablero visto desde arriba con una pieza
icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for y in range(3, 14):
    for x in range(1, 15):
        icon.putpixel((x, y), (232, 211, 168, 255) if ((x // 2) + (y // 2)) % 2 else (156, 114, 72, 255))
for x in range(0, 16):
    for y in (2, 14):
        icon.putpixel((x, y), (62, 40, 22, 255))
for y in range(2, 15):
    for x in (0, 15):
        icon.putpixel((x, y), (62, 40, 22, 255))
for y in range(4, 12):
    for x, ch in enumerate(SHAPES["knight"][y + 1][3:13]):
        pass
icon.save(os.path.join(res, "item", "chess_board.png"))
print("ok")
