"""Genera las barras de sección de la pestaña creativa (162x18)."""
import os
import random
from PIL import Image, ImageDraw

OUT = 'src/main/resources/assets/voley/textures/gui/section/'
W, H = 162, 18
PLATE = (44, 117)      # el texto va centrado en x=81


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(rgb(a), rgb(b)))


def sprite(img, x, y, rows, palette):
    for j, row in enumerate(rows):
        for i, c in enumerate(row):
            if c != '.':
                img.putpixel((x + i, y + j), rgb(palette[c]))


def frame(img, edge, hi, mid, lo):
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, W - 1, H - 1), outline=edge)
    d.line((1, 1, W - 2, 1), fill=hi)
    d.line((1, 1, 1, H - 2), fill=hi)
    d.line((1, H - 2, W - 2, H - 2), fill=lo)
    d.line((W - 2, 2, W - 2, H - 2), fill=lo)
    d.rectangle((2, 2, W - 3, H - 3), outline=mid)
    for p in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):   # esquinas redondeadas
        img.putpixel(p, (0, 0, 0, 0))


def plate(img, edge, hi, lo, top, bottom, rivet):
    d = ImageDraw.Draw(img)
    x0, x1 = PLATE
    cut = [(x0 + 3, 1), (x1 - 3, 1), (x1, 4), (x1, 13), (x1 - 3, 16), (x0 + 3, 16), (x0, 13), (x0, 4)]
    d.polygon(cut, fill=edge)
    d.rectangle((x0 + 2, 3, x1 - 2, 14), fill=hi)
    d.line((x0 + 2, 14, x1 - 2, 14), fill=lo)
    d.line((x1 - 2, 4, x1 - 2, 14), fill=lo)
    for y in range(4, 14):
        d.line((x0 + 3, y, x1 - 3, y), fill=mix(top, bottom, (y - 4) / 9))
    for x in (x0 + 4, x1 - 5):
        for y in (5, 11):
            sprite(img, x, y, ['ab', 'bc'], {'a': rivet, 'b': hi, 'c': edge})


BALL = ['...kkkkk...',
        '..kwwyybk..',
        '.kwwwyybbk.',
        'kbbwwwyybwk',
        'kybbwwwywwk',
        'kyybbwwwwwk',
        'kwyybbbwwyk',
        'kwwyyybbbyk',
        '.kwwwyyybk.',
        '..kwwwwyk..',
        '...kkkkk...']


def voley():
    img = Image.new('RGBA', (W, H))
    d = ImageDraw.Draw(img)
    # Cielo sobre arena, con la red tendida de lado a lado.
    for y in range(3, 11):
        d.line((3, y, W - 4, y), fill=mix('#4f9fd8', '#a9dcf2', (y - 3) / 7))
    random.seed(3)
    for y in range(11, 15):
        for x in range(3, W - 3):
            img.putpixel((x, y), rgb(random.choice(['#e6c67f', '#e6c67f', '#dbb76c', '#f1d694'])))
    for x in range(3, W - 3):
        for y in range(5, 11):
            if x % 3 == 0 or y == 8:
                img.putpixel((x, y), mix('#eef6fa', '#8fbfdc', 0.25))
    d.line((3, 4, W - 4, 4), fill='#ffffff')
    d.line((3, 11, W - 4, 11), fill='#c6d9e6')
    for x in (23, 137):                                     # postes
        d.rectangle((x, 3, x + 1, 14), fill='#8a5a2b')
        d.line((x, 3, x, 14), fill='#c48a4a')
        for y in (3, 6, 9):
            d.line((x, y, x + 1, y), fill='#d8453a')
    frame(img, '#3a230f', '#ffe39a', '#c98f38', '#8f5d22')
    colors = {'k': '#2a1a0c', 'w': '#fbf8ee', 'y': '#f2b824', 'b': '#2b62b4'}
    sprite(img, 7, 3, BALL, colors)
    sprite(img, W - 18, 3, [r[::-1] for r in BALL], colors)
    plate(img, '#2e1b0a', '#f3c662', '#96631f', '#6d4522', '#47290f', '#fff1bd')
    img.save(OUT + 'voley.png')


WING = ['ooooo...............',       # ala de plumas que sale de la placa hacia la izquierda
        'oaaaaoooooo.........',
        '.obaaaaaaaaooooooo..',
        '..oobbbaaaaaaaaaaaoo',
        '..oaaaooooaaaaaaaaaa',
        '...obbbaaaooooaaaaaa',
        '....ooobbbaaaaoooaaa',
        '.....oaaaoooaaaaaaaa',
        '......oobbbaooobbbbb',
        '........oooobbbooooo']

MOON = ['...mmmm..',
        '..mmmn...',
        '.mmmn....',
        '.mmm.....',
        'mmmm.....',
        '.mmm.....',
        '.mmmn....',
        '..mmmnn..',
        '...mmmm..']

STAR = ['..s..',
        '..s..',
        'ssSss',
        '..s..',
        '..s..']


def fantasia():
    img = Image.new('RGBA', (W, H))
    d = ImageDraw.Draw(img)
    for y in range(3, 15):                                   # cielo nocturno
        d.line((3, y, W - 4, y), fill=mix('#1c1448', '#6a3f9c', (y - 3) / 11))
    random.seed(8)
    for _ in range(55):
        img.putpixel((random.randrange(3, W - 3), random.randrange(3, 12)),
                     rgb(random.choice(['#ffffff', '#b9a8ee', '#8d7ad0', '#ffe9a0'])))
    for x in range(3, W - 3):                                # nubes al ras
        h = [1, 2, 3, 3, 2, 1, 1, 2, 2, 1, 0][(x * 1) % 11]
        for y in range(15 - h, 15):
            img.putpixel((x, y), rgb('#e9ddfa' if y == 15 - h else '#b79ce0'))
    frame(img, '#160d33', '#e4d6ff', '#9a7fd6', '#57419a')
    plume = {'a': '#ffffff', 'b': '#d9d2f4', 'o': '#3b2a78'}
    sprite(img, PLATE[0] - 20, 3, WING, plume)
    sprite(img, PLATE[1] + 1, 3, [r[::-1] for r in WING], plume)
    sprite(img, 7, 4, MOON, {'m': '#fff0a8', 'n': '#e0bd5c'})
    sprite(img, W - 15, 6, STAR, {'s': '#ffe27a', 'S': '#ffffff'})
    sprite(img, W - 9, 3, ['.s.', 'sSs', '.s.'], {'s': '#cbb8ff', 'S': '#ffffff'})
    sprite(img, 17, 9, ['.s.', 'sSs', '.s.'], {'s': '#cbb8ff', 'S': '#ffffff'})
    plate(img, '#120a2b', '#d5bfff', '#7357b8', '#3f2d7c', '#241650', '#ffffff')
    img.save(OUT + 'fantasia.png')


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    voley()
    fantasia()
