"""Texturas de las alas de murciélago, mariposa y libélula.

Cada ala se dibuja como una sola lámina (s = distancia al cuerpo, z = hacia atrás, en píxeles de modelo) y se
reparte entre las columnas del modelo. La disposición debe coincidir con PegasusWingsModel/WingStyle:
celda de 32x16 por columna (las traseras en las filas 2 y 3), caja de 3 texeles de ancho.
La prueba de diseño (vista cenital) se guarda con: python3 tools/wings_thin.py vista.png
"""
import math
import sys
from PIL import Image

R = 'src/main/resources/assets/voley/textures/entity/'

#                  x0   paso ancho  delanteras: largos y comienzo        traseras: largos y comienzo
STYLES = {
    'bat':       (1.0, 2.0, 2.4, [12, 9, 13, 9, 13, 8, 12, 5], [-1] * 8,
                  [0] * 8, [0] * 8),
    'butterfly': (1.0, 2.0, 2.4, [5, 6, 8, 9, 9, 8, 7, 4],     [0, -1, -2, -3, -4, -4, -4, -2],
                  [5, 7, 7, 5, 2, 0, 0, 0],                     [5, 5, 6, 6, 5, 0, 0, 0]),
    'dragonfly': (1.2, 2.4, 2.8, [4, 5, 5, 5, 4, 3],           [0, 0, -1, -1, 0, 1],
                  [4, 5, 5, 5, 4, 3],                           [6, 6, 7, 7, 8, 8]),
}


def clamp(g):
    return max(0, min(255, int(g)))


def carve(name, part, i, tx, length):
    """Largo visible de cada tira de texeles: da la silueta (festones, puntas redondeadas)."""
    side = tx != 1
    if name == 'bat':
        if i % 2 == 0:                       # dedo: punta afilada
            return length - (2 if side else 0)
        return length - (0 if side else 1)   # membrana: festón
    last = len([v for v in STYLES[name][3 if part == 0 else 5] if v]) - 1
    cut = 0
    if i == last:
        cut = [0, 1, 2][tx]
    elif i == 0 and part == 1:
        cut = [1, 0, 0][tx]
    elif i == last - 1:
        cut = [0, 0, 1][tx]
    return length - cut


def strips(name, part):
    """(columna, texel, s del centro, comienzo, final visible)"""
    x0, step, width, len1, z1s, len2, z2s = STYLES[name]
    for i, length in enumerate(len1 if part == 0 else len2):
        if not length:
            continue
        z0 = (z1s if part == 0 else z2s)[i]
        for tx in range(3):
            s = x0 + step * i - width / 2 + (tx + 0.5) * width / 3
            yield i, tx, s, z0, z0 + carve(name, part, i, tx, length)


def mask(name, parts):
    x0, step, width = STYLES[name][:3]
    boxes = [(s - width / 6, s + width / 6, z0, z1) for p in parts for _, _, s, z0, z1 in strips(name, p)]

    def inside(s, z):
        if s < 0:
            return inside(0.3, z)
        return any(a - 1e-6 <= s < b + 1e-6 and c <= z < d for a, b, c, d in boxes)

    def edge(s, z, r=1.0):
        return any(not inside(s + dx, z + dz) for dx, dz in ((r, 0), (-r, 0), (0, r), (0, -r)) if s + dx >= 0)
    return inside, edge


def seg_dist(p, a, b):
    ax, ay = a
    bx, by = b
    px, py = p
    dx, dy = bx - ax, by - ay
    t = max(0, min(1, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(px - ax - t * dx, py - ay - t * dy)


def bat(part, i, tx, s, z, z0, z1, edge):
    z, z1, z0 = z - z0, z1 - z0, 0          # medido desde el hueso
    if i % 2 == 0 and tx == 1:               # hueso del dedo, con nudillos y garra
        if z > z1 - 1.6:
            return 252, 255
        joint = int(z) in (int((z1 - z0) * 0.35), int((z1 - z0) * 0.68))
        return (232 if joint else 196 - z * 2), 255
    if z > z1 - 1:                           # borde de la membrana
        return 100, 255
    near_bone = i % 2 == 0 or (i % 2 == 1 and tx != 1)
    g = 118 + z * 6.5                        # más clara (fina) hacia atrás
    wave = (z + abs((s % 4) - 2) * 1.6) % 4.5
    if wave < 1:                             # pliegues en arco entre dedo y dedo
        g -= 24
    elif wave < 2:
        g += 12
    if near_bone and i % 2 == 0:
        g -= 22                              # sombra junto al hueso
    if z < 1:
        g = 112
    return g, 255


def butterfly(part, i, tx, s, z, z0, z1, edge):
    root = (0.0, 3.0)
    if edge(s, z, 1.0) and s > 0.6:          # orla oscura con lunares blancos
        dot = tx == 1 and (i + int(z + 8)) % 2 == 0 and not edge(s, z, 0.45)
        return (255 if dot else 82), 255
    for (cs, cz, r) in ((4.4, 9.4, 2.2), (11.4, -0.6, 2.0)):   # ocelos
        d = math.hypot(s - cs, z - cz)
        if d < r * 0.35:
            return 255, 255
        if d < r * 0.7:
            return 80, 255
        if d < r * 1.05:
            return 232, 255
    ends = [(14, -4), (15, 0), (11, 4.5), (7, 11), (2.5, 10)]
    if any(seg_dist((s, z), root, e) < 0.36 for e in ends):   # venas desde la raíz
        return 112, 255
    d = math.hypot(s - root[0], z - root[1])
    g = 138 + min(d, 8) * 9 - max(0, d - 10) * 7
    if part == 1:
        g -= 12
    return g, 255


def dragonfly(part, i, tx, s, z, z0, z1, edge):
    zz = z - z0
    mid = (z1 - z0) / 2
    if zz < 2 and 10.4 < s < 12.6:           # pterostigma
        return 62, 255
    if zz < 1:                               # borde delantero, grueso
        return 128, 255
    if edge(s, z, 0.7):                      # resto del contorno
        return 160, 240
    if abs(zz - mid) < 0.5:                  # nervio central
        return 150, 230
    if tx == 0 and (i + (zz > mid)) % 2 == 0:  # nervios cruzados alternos
        return 180, 190
    glint = (s + zz * 1.3) % 7 < 1.5
    return (255, 150) if glint else (226, 92)


PAINT = {'bat': bat, 'butterfly': butterfly, 'dragonfly': dragonfly}


def build(name):
    x0, step, width, len1, z1s, len2, z2s = STYLES[name]
    im = Image.new('RGBA', (128, 80 if name == 'bat' else 64), (0, 0, 0, 0))
    px = im.load()
    # La mariposa es una sola lámina; la libélula son dos pares de alas, cada uno con su contorno.
    whole = mask(name, (0, 1))[1]
    for part in (0, 1):
        edge = mask(name, (part,))[1] if name == 'dragonfly' else whole
        for i, tx, s, z0, z1 in strips(name, part):
            d = (len1 if part == 0 else len2)[i]
            k = i + part * 8
            u, v = (k % 4) * 32, (k // 4) * 16
            for j in range(d):
                z = z0 + d - j - 0.5         # la fila 0 es la punta
                if z >= z1:
                    continue
                g, a = PAINT[name](part, i, tx, s, z, z0, z1, edge)
                px[u + d + tx, v + j] = (clamp(g),) * 3 + (a,)                       # cara de arriba
                px[u + d + 3 + tx, v + j] = (clamp(g * 0.9 if g < 250 else g),) * 3 + (a,)   # cara de abajo
            if part == 0 or name == 'dragonfly':                                     # canto delantero
                px[u + d + tx, v + d] = (110, 110, 110, 255)
    if name == 'bat':                        # huesos del brazo (8x1x1) en la fila 64
        for u in (0, 20):
            for y in range(64, 66):
                for x in range(u, u + 18):
                    n = (x - u) % 8
                    px[x, y] = (clamp(232 if n == 7 else 188 - (y - 64) * 22 + (10 if n in (2, 3) else 0)),) * 3 + (255,)
    return im


def preview(path, rgb=(178, 160, 214)):
    """Vista cenital del ala izquierda, con el mismo teñido que el juego."""
    scale = 16
    out = Image.new('RGBA', (3 * 19 * scale, 20 * scale), (120, 170, 220, 255))
    for n, (name, (x0, step, width, len1, z1s, len2, z2s)) in enumerate(STYLES.items()):
        tex = build(name)
        for part in (1, 0):
            for i, d in enumerate(len1 if part == 0 else len2):
                if not d:
                    continue
                k = i + part * 8
                u, v = (k % 4) * 32, (k // 4) * 16
                z0 = (z1s if part == 0 else z2s)[i]
                tile = Image.new('RGBA', (3, d))
                for tx in range(3):
                    for j in range(d):
                        r, _, _, a = tex.getpixel((u + d + tx, v + j))
                        g = max(40.0, 170 + (r - 170) * 1.35)
                        tile.putpixel((tx, d - 1 - j), tuple(min(255, int(c * g / 170)) for c in rgb) + (a,))
                tile = tile.resize((round(width * scale), d * scale), Image.NEAREST)
                pos = (n * 19 * scale + round((x0 + step * i - width / 2 + 1) * scale), (5 + z0) * scale)
                out.alpha_composite(tile, pos)
    out.save(path)


if __name__ == '__main__':
    for name in STYLES:
        build(name).save(R + 'pegasus_wing_' + name + '.png')
    if len(sys.argv) > 1:
        preview(sys.argv[1])
