"""Texturas 16x16 de la caseta de pájaro: tablas solapadas, frente con agujero (vacío u ocupado), tejas y listón.

Los modelos toman de cada textura el trozo que coincide con la posición de la cara; el frente usa x 3..12, y 4..10.
"""
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'voley', 'textures', 'block')


def shade(colour, delta):
    return tuple(max(0, min(255, c + delta)) for c in colour) + (255,)


def wood():
    """Tablas horizontales de 3 px: canto claro arriba, sombra del solape abajo, veta, nudos y clavos."""
    rng = random.Random(11)
    img = Image.new('RGBA', (16, 16))
    tones = [(186, 134, 78), (172, 121, 68), (194, 143, 86)]
    for y in range(16):
        board, row = (y + 2) // 3, (y + 2) % 3
        base = tones[board % len(tones)]
        streak = 0
        for x in range(16):
            if rng.random() < 0.3:
                streak = rng.choice((-12, -5, 0, 6))
            img.putpixel((x, y), shade(base, streak + (16, 0, -38)[row]))
        if row == 1:
            img.putpixel(((board * 7 + 3) % 16, y), shade(base, -52))
    for x in (3, 12):
        for y in range(2, 16, 3):
            img.putpixel((x, y), (78, 74, 80, 255))
    return img


def front(occupied):
    img = wood()
    hole = {'o': (228, 182, 116), 'r': (146, 98, 52), 'd': (66, 40, 22), 'k': (22, 14, 12), 'K': (44, 28, 20)}
    rows = ('.oooo.', 'odkkdr', 'okkkkr', 'okkkkr', 'oKkkKr', '.rrrr.')
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch != '.':
                img.putpixel((5 + dx, 4 + dy), hole[ch] + (255,))
    if occupied:
        for x, y, colour in ((6, 6, (255, 232, 120)), (9, 6, (255, 232, 120)), (7, 7, (240, 150, 36)), (8, 7, (240, 150, 36))):
            img.putpixel((x, y), colour + (255,))
    return img


def roof():
    """Tejas redondeadas al tresbolillo."""
    img = Image.new('RGBA', (16, 16))
    reds = [(178, 58, 46), (192, 68, 50), (164, 48, 44)]
    for x in range(16):
        for y in range(16):
            course = y // 3
            u = (x + 2 * (course % 2)) % 4
            tile = (x + 2 * (course % 2)) // 4
            base = reds[(tile * 2 + course) % len(reds)]
            delta = (30, 4, -16)[y % 3]
            if u == 3:
                delta = -55
            elif y % 3 == 2 and u in (0, 2):
                delta = -55
            elif u == 0:
                delta += 14
            img.putpixel((x, y), shade(base, delta))
    return img


def trim():
    rng = random.Random(5)
    img = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            delta = rng.randint(-6, 6) + (18 if y % 4 == 0 else -14 if y % 4 == 3 else 0)
            img.putpixel((x, y), shade((104, 66, 40), delta))
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, img in (('wood', wood()), ('front', front(False)), ('occupied', front(True)), ('roof', roof()), ('trim', trim())):
        img.save(os.path.join(OUT, 'birdhouse_%s.png' % name))


if __name__ == '__main__':
    main()
