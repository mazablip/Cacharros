"""Genera las barras de sección de la pestaña creativa (162x18)."""
from PIL import Image, ImageDraw

OUT = 'src/main/resources/assets/voley/textures/gui/section/'


def bar(name, edge, light, mid, dark, plate, icon):
    img = Image.new('RGBA', (162, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, 161, 17), fill=edge)          # contorno
    d.rectangle((1, 1, 160, 16), fill=mid)
    d.line((1, 1, 160, 1), fill=light)               # bisel
    d.line((1, 16, 160, 16), fill=dark)
    for x in range(20, 144, 6):                      # vetas diagonales
        d.line((x, 14, x + 4, 3), fill=dark)
    for x0 in (1, 145):                              # remates con remaches
        d.rectangle((x0, 1, x0 + 15, 16), fill=light)
        d.rectangle((x0 + 1, 2, x0 + 14, 15), fill=mid)
        for px in (x0 + 2, x0 + 12):
            for py in (3, 13):
                d.rectangle((px, py, px + 1, py + 1), fill=light)
                d.point((px + 1, py + 1), fill=edge)
        icon(d, x0 + 4, 5)
    d.rectangle((36, 2, 125, 15), fill=edge)         # placa del título
    d.rectangle((37, 3, 124, 14), fill=light)
    d.rectangle((38, 4, 123, 13), fill=plate)
    img.save(OUT + name + '.png')


def ball(d, x, y):
    d.ellipse((x, y, x + 7, y + 7), fill='#f4f1e6', outline='#3b2413')
    d.arc((x - 4, y, x + 4, y + 9), 270, 360, fill='#2f6fb5')
    d.arc((x + 3, y - 2, x + 11, y + 6), 90, 180, fill='#e0a526')


def star(d, x, y):
    d.line((x + 3, y, x + 3, y + 7), fill='#ffe58a')
    d.line((x, y + 3, x + 7, y + 3), fill='#ffe58a')
    d.rectangle((x + 2, y + 2, x + 4, y + 4), fill='#fff8d6')


if __name__ == '__main__':
    import os
    os.makedirs(OUT, exist_ok=True)
    bar('voley', '#3b2413', '#f0c46a', '#b9823a', '#8a5a26', '#5a3a1e', ball)
    bar('fantasia', '#1f1638', '#b9a6f0', '#6a55b0', '#4b3a86', '#32265e', star)
