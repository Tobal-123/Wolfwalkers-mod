"""Convierte las dos láminas de piezas (art/chess_pieces_sheet1.png y sheet2.png, 144x48 píxeles de arte a 12x ampliación)
en el atlas del mod: textures/gui/chess_pieces.png, 6 columnas (peón, caballo, alfil, torre, dama, rey) por 4 filas de 24x24:
  fila 0 Wolfwalkers claros · fila 1 Wolfwalkers oscuros · fila 2 aldeanos claros · fila 3 aldeanos oscuros.
La lámina 1 trae Wolfwalkers claros (arriba) y aldeanos oscuros (abajo); la 2, aldeanos claros (arriba) y Wolfwalkers oscuros (abajo)."""
from PIL import Image
import numpy as np, os
from collections import deque

HERE = os.path.dirname(os.path.abspath(__file__))
SCALE, CELL = 12, 24


def art_pixels(path):
    a = np.array(Image.open(path).convert("RGBA")).astype(int)
    h, w = a.shape[0] // SCALE, a.shape[1] // SCALE
    out = np.zeros((h, w, 4), dtype=np.uint8)
    for y in range(h):
        for x in range(w):
            block = a[y * SCALE + 3:y * SCALE + 9, x * SCALE + 3:x * SCALE + 9].reshape(-1, 4)   # centro del bloque: ignora bordes borrosos
            out[y, x] = np.median(block, axis=0)
    return out


def clear_background(cell):
    """Quita el fondo (blanco o gris claro) conectado con el borde de la casilla; lo de dentro del contorno no se toca."""
    h, w = cell.shape[:2]
    seen = np.zeros((h, w), dtype=bool)
    q = deque((x, y) for x in range(w) for y in (0, h - 1)) if True else deque()
    q.extend((x, y) for y in range(h) for x in (0, w - 1))
    def is_bg(p):
        return p[3] < 30 or (p[:3].min() > 205 and int(p[:3].max()) - int(p[:3].min()) < 14)
    while q:
        x, y = q.popleft()
        if not (0 <= x < w and 0 <= y < h) or seen[y, x] or not is_bg(cell[y, x]):
            continue
        seen[y, x] = True
        cell[y, x] = (0, 0, 0, 0)
        q.extend(((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))
    return cell


def main():
    sheets = [art_pixels(os.path.join(HERE, "art", f"chess_pieces_sheet{i}.png")) for i in (1, 2)]
    atlas = Image.new("RGBA", (6 * CELL, 4 * CELL), (0, 0, 0, 0))
    # (lámina, fila en la lámina) -> fila del atlas
    layout = {(0, 0): 0, (1, 1): 1, (1, 0): 2, (0, 1): 3}
    for (sheet, row), dest in layout.items():
        for col in range(6):
            cell = sheets[sheet][row * CELL:(row + 1) * CELL, col * CELL:(col + 1) * CELL].copy()
            cell = clear_background(cell)
            atlas.paste(Image.fromarray(cell, "RGBA"), (col * CELL, dest * CELL))
    target = os.path.join(HERE, "..", "src", "main", "resources", "assets", "wolfwalkers", "textures", "gui", "chess_pieces.png")
    atlas.save(target)
    print("atlas", atlas.size, "->", os.path.normpath(target))


if __name__ == "__main__":
    main()
