"""Texturas de la Caja de Pandora: los tres fondos de la guía y el icono del objeto.

Uso: python3 tools/guide.py
"""
import os
import random
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/voley/textures')
W, H = 300, 180


def grain(img, seed, amount):
    """Moteado de 1 px para que los fondos no queden planos."""
    rnd = random.Random(seed)
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if a:
                n = rnd.randint(-amount, amount)
                px[x, y] = (max(0, min(255, r + n)), max(0, min(255, g + n)), max(0, min(255, b + n)), a)


def window(d, fill, edge):
    """El hueco donde se dibuja el bicho o el objeto."""
    d.rectangle((13, 85, 102, 168), fill=fill, outline=edge)


def divider(d, color):
    for y in range(12, 169, 3):
        d.point((107, y), fill=color)


def voley():
    """Pizarra de entrenador: marco de madera, tiza y una pista dibujada."""
    img = Image.new('RGBA', (W, H), (38, 72, 58, 255))
    d = ImageDraw.Draw(img)
    chalk = (62, 96, 82, 255)
    d.rectangle((150, 40, 270, 140), outline=chalk)
    d.line((210, 40, 210, 140), fill=chalk)
    for y in range(40, 141, 8):
        d.line((208, y, 212, y), fill=chalk)
    for cx, cy in ((168, 62), (182, 116), (236, 84)):
        d.line((cx - 4, cy - 4, cx + 4, cy + 4), fill=chalk)
        d.line((cx - 4, cy + 4, cx + 4, cy - 4), fill=chalk)
    for cx, cy in ((250, 112), (232, 56)):
        d.ellipse((cx - 5, cy - 5, cx + 5, cy + 5), outline=chalk)
    d.arc((170, 52, 250, 120), 200, 340, fill=chalk)
    window(d, (30, 58, 47, 255), (200, 214, 202, 255))
    divider(d, (110, 146, 130, 255))
    grain(img, 1, 5)
    d = ImageDraw.Draw(img)
    for i, color in enumerate([(70, 44, 24), (168, 116, 66), (150, 101, 55), (130, 86, 46), (108, 70, 38), (70, 44, 24)]):
        d.rectangle((i, i, W - 1 - i, H - 1 - i), outline=color + (255,))
    # repisa con dos tizas
    d.rectangle((220, H - 9, 240, H - 7), fill=(240, 238, 228, 255))
    d.rectangle((246, H - 9, 262, H - 7), fill=(240, 205, 90, 255))
    for x, y in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):
        img.putpixel((x, y), (0, 0, 0, 0))
    return img


def nature():
    """Cuaderno de campo: papel rayado, costura, cinta adhesiva y una pluma."""
    img = Image.new('RGBA', (W, H), (233, 219, 182, 255))
    d = ImageDraw.Draw(img)
    for y in range(39, H - 10, 10):
        d.line((112, y, W - 12, y), fill=(214, 198, 160, 255))
    # pluma calcada en la esquina
    ink = (205, 186, 146, 255)
    d.line((244, 164, 282, 132), fill=ink)
    for i in range(9):
        x, y = 250 + i * 3.4, 159 - i * 2.9
        d.line((x, y, x - 1, y - 10 + i * 0.4), fill=ink)
        d.line((x, y, x + 10 - i * 0.4, y + 1), fill=ink)
    window(d, (222, 205, 165, 255), (122, 92, 56, 255))
    divider(d, (150, 122, 82, 255))
    grain(img, 2, 6)
    d = ImageDraw.Draw(img)
    for i, color in enumerate([(62, 74, 40), (98, 116, 60), (112, 132, 68), (78, 94, 48)]):
        d.rectangle((i, i, W - 1 - i, H - 1 - i), outline=color + (255,))
    for x in range(8, W - 8, 7):
        for y in (6, H - 7):
            d.line((x, y, x + 3, y), fill=(160, 134, 92, 255))
    for cx, cy in ((14, 86), (101, 86)):  # cinta que sujeta la lámina
        d.polygon([(cx - 8, cy + 2), (cx + 2, cy - 8), (cx + 8, cy - 2), (cx - 2, cy + 8)], fill=(196, 178, 120, 255))
    for x, y in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):
        img.putpixel((x, y), (0, 0, 0, 0))
    return img


def fantasia():
    """Códice: pergamino violeta oscuro, filigrana dorada y estrellas."""
    img = Image.new('RGBA', (W, H), (42, 27, 62, 255))
    d = ImageDraw.Draw(img)
    rnd = random.Random(7)
    for _ in range(90):
        x, y = rnd.randrange(8, W - 8), rnd.randrange(8, H - 8)
        d.point((x, y), fill=(96, 74, 134, 255))
    for x, y in ((276, 156), (262, 22), (130, 160), (286, 96)):
        d.line((x - 2, y, x + 2, y), fill=(128, 100, 170, 255))
        d.line((x, y - 2, x, y + 2), fill=(128, 100, 170, 255))
    circle = (60, 40, 88, 255)
    for r in (52, 44):
        d.ellipse((206 - r, 100 - r, 206 + r, 100 + r), outline=circle)
    d.polygon([(206, 56), (244, 122), (168, 122)], outline=circle)
    d.polygon([(206, 144), (244, 78), (168, 78)], outline=circle)
    window(d, (28, 17, 44, 255), (196, 156, 72, 255))
    divider(d, (150, 116, 60, 255))
    grain(img, 3, 5)
    d = ImageDraw.Draw(img)
    gold, dark = (222, 182, 86, 255), (120, 84, 36, 255)
    for i, color in enumerate([(20, 12, 32, 255), dark, gold, dark]):
        d.rectangle((i, i, W - 1 - i, H - 1 - i), outline=color)
    d.rectangle((7, 7, W - 8, H - 8), outline=dark)
    for x, y in ((7, 7), (W - 8, 7), (7, H - 8), (W - 8, H - 8)):
        d.polygon([(x - 5, y), (x, y - 5), (x + 5, y), (x, y + 5)], fill=gold, outline=dark)
        d.point((x, y), fill=(196, 90, 220, 255))
    for x, y in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):
        img.putpixel((x, y), (0, 0, 0, 0))
    return img


ICON = [
    "................",
    "................",
    "....oooooooo....",
    "..ooLLLLLLLLoo..",
    ".oLLwwwwwwwwLLo.",
    ".oGggggggggggGo.",
    ".oooooooooooooo.",
    ".oGggggyyggggGo.",
    ".owddddyyddddwo.",
    ".owvvwwkkwwppwo.",
    ".owvVwwwwwwpPwo.",
    ".owwwwwnnwwwwwo.",
    ".owwwwwNnwwwwwo.",
    ".oGggggggggggGo.",
    ".oooooooooooooo.",
    "................",
]
COLORS = {'o': (38, 22, 14), 'L': (122, 72, 40), 'w': (100, 56, 32), 'd': (66, 36, 22), 'G': (255, 224, 122),
          'g': (206, 158, 62), 'y': (255, 236, 150), 'k': (60, 40, 16), 'v': (84, 190, 96), 'V': (40, 124, 60),
          'p': (188, 110, 232), 'P': (118, 60, 168), 'n': (236, 232, 220), 'N': (180, 172, 160)}


def icon():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(ICON):
        assert len(row) == 16, row
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((x, y), COLORS[c] + (255,))
    return img


def main():
    os.makedirs(os.path.join(ROOT, 'gui/guide'), exist_ok=True)
    for name, make in (('voley', voley), ('nature', nature), ('fantasia', fantasia)):
        make().save(os.path.join(ROOT, 'gui/guide', name + '.png'))
    icon().save(os.path.join(ROOT, 'item/pandora_box.png'))


if __name__ == '__main__':
    main()
