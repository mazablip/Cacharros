"""Iconos de los huevos de las aves (16x16). Uso: python3 tools/eggs.py"""
import pathlib
from PIL import Image

OUT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources/assets/voley/textures/item'

# Siluetas: fila inicial y, por fila, primera y última columna.
SMALL = (4, [(7, 8), (6, 9), (6, 9), (5, 10), (5, 10), (5, 10), (5, 10), (6, 9)])
MEDIUM = (3, [(7, 8), (6, 9), (5, 10), (5, 10), (4, 11), (4, 11), (4, 11), (4, 11), (5, 10), (6, 9)])
BIG = (2, [(7, 8), (6, 9), (5, 10), (4, 11), (4, 11), (3, 12), (3, 12), (3, 12), (3, 12), (4, 11), (5, 10), (6, 9)])

EGGS = {
    # nombre: (silueta, borde, sombra, base, luz, brillo, mancha, mancha oscura, manchas)
    'crow_egg': (MEDIUM, (29, 56, 56), (60, 112, 106), (88, 150, 138), (122, 184, 166), (178, 222, 204),
                 (62, 70, 48), (34, 38, 28),
                 [(8, 4), (6, 6), (7, 6), (9, 7), (10, 8), (5, 9), (8, 10), (9, 10), (7, 11), (6, 8)]),
    'vulture_egg': (BIG, (92, 76, 54), (188, 168, 128), (224, 210, 172), (240, 230, 198), (252, 247, 226),
                    (158, 84, 50), (104, 48, 32),
                    [(8, 3), (9, 4), (5, 6), (6, 6), (5, 7), (10, 7), (11, 8), (10, 8), (7, 9), (8, 10), (7, 10), (4, 10), (9, 12)]),
    'sparrow_egg': (SMALL, (90, 80, 68), (178, 170, 154), (214, 208, 194), (232, 228, 216), (248, 246, 238),
                    (138, 104, 74), (94, 68, 48),
                    [(8, 5), (6, 7), (9, 7), (7, 8), (10, 8), (8, 9), (6, 10), (9, 10)]),
}


def draw(shape, edge, shade, base, light, shine, spot, deep, spots):
    top, rows = shape
    inside = {(x, top + j) for j, (a, b) in enumerate(rows) for x in range(a, b + 1)}
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    cx = 7.5
    cy = top + (len(rows) - 1) / 2
    w = max(b - a + 1 for a, b in rows) / 2
    h = len(rows) / 2
    for x, y in inside:
        # La luz viene de arriba a la izquierda.
        d = (x - cx) / w * 0.7 + (y - cy) / h * 0.7
        colour = light if d < -0.35 else shade if d > 0.38 else base
        if (x, y) in spots:
            colour = deep if d > 0.2 else spot
        if any(n not in inside for n in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))):
            colour = edge
        img.putpixel((x, y), colour + (255,))
    for x, y in ((round(cx - w * 0.45), round(cy - h * 0.45)), (round(cx - w * 0.45), round(cy - h * 0.45) + 1)):
        img.putpixel((x, y), shine + (255,))
    return img


if __name__ == '__main__':
    for name, spec in EGGS.items():
        draw(*spec).save(OUT / f'{name}.png')
