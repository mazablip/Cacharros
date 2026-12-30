"""Texturas 16x16 de la caseta de pájaro: madera, frente con agujero (vacío u ocupado) y tejas."""
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'voley', 'textures', 'block')
PLANKS = [(150, 106, 62), (164, 118, 70), (176, 130, 78), (158, 112, 66)]
SEAM = (96, 64, 36)


def wood():
    rng = random.Random(7)
    img = Image.new('RGBA', (16, 16))
    for x in range(16):
        base = PLANKS[x // 4 % len(PLANKS)]
        for y in range(16):
            grain = rng.randint(-7, 7) - (12 if rng.random() < 0.07 else 0)
            colour = SEAM if x % 4 == 3 else tuple(max(0, min(255, c + grain)) for c in base)
            img.putpixel((x, y), colour + (255,))
    for x, y in ((1, 2), (9, 2), (5, 13), (13, 13)):
        img.putpixel((x, y), (70, 70, 82, 255))
    return img


def front(occupied):
    img = wood()
    hole = ('.rrr.', 'rkkkr', 'rkkkr', 'rkkkr', '.rrr.')
    for dy, row in enumerate(hole):
        for dx, ch in enumerate(row):
            if ch != '.':
                colour = (104, 66, 34) if ch == 'r' else (28, 18, 14)
                img.putpixel((6 + dx, 5 + dy), colour + (255,))
    if occupied:
        for x, y, colour in ((7, 7, (255, 236, 150)), (9, 7, (255, 236, 150)), (8, 8, (232, 150, 40))):
            img.putpixel((x, y), colour + (255,))
    return img


def roof():
    img = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            shift = 2 if (y // 4) % 2 else 0
            u, v = (x + shift) % 4, y % 4
            colour = (104, 30, 30) if v == 3 or u == 3 else (206, 78, 60) if v == 0 else (176, 54, 46)
            img.putpixel((x, y), colour + (255,))
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, img in (('wood', wood()), ('front', front(False)), ('occupied', front(True)), ('roof', roof())):
        img.save(os.path.join(OUT, 'birdhouse_%s.png' % name))


if __name__ == '__main__':
    main()
