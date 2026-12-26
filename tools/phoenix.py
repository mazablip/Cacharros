"""Texturas del ave fénix (128x128, la disposición debe coincidir con PhoenixModel.createLayer) y de su pluma."""
import math
from PIL import Image

OUT = 'src/main/resources/assets/voley/textures/entity/phoenix.png'
FEATHER = 'src/main/resources/assets/voley/textures/item/phoenix_feather.png'

# Degradado del fuego, de la brasa (0) a la llama casi blanca (1).
STOPS = [(0.00, (74, 4, 20)), (0.18, (128, 10, 22)), (0.34, (188, 28, 18)), (0.50, (232, 74, 14)),
         (0.64, (252, 128, 16)), (0.78, (255, 184, 32)), (0.90, (255, 224, 80)), (1.00, (255, 250, 196))]
EYE = (255, 252, 224)
PUPIL = (30, 4, 8)
AZURE = ((26, 70, 150), (40, 150, 208), (150, 236, 244))          # ojo de las plumas de la cola
ASH = ((32, 29, 29), (56, 52, 50), (86, 81, 78), (126, 120, 114), (170, 164, 156))

img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))


def heat(t):
    t = max(0.0, min(1.0, t))
    for (a, ca), (b, cb) in zip(STOPS, STOPS[1:]):
        if t <= b:
            k = (t - a) / (b - a)
            return tuple(int(x + (y - x) * k) for x, y in zip(ca, cb))
    return STOPS[-1][1]


def grain(x, y, k=0.03):
    """Grano fijo por posición (siempre sale la misma textura)."""
    return (((x * 73856093) ^ (y * 19349663)) % 101 / 100 - 0.5) * 2 * k


def scallop(x, y, t, wide=4, tall=3):
    """Plumas imbricadas: punta clara abajo, junta oscura entre vecinas, al tresbolillo."""
    cx = (x + (y // tall % 2) * (wide // 2)) % wide
    cy = y % tall
    if cy == tall - 1:
        t += 0.17 if 0 < cx < wide - 1 else -0.12
    elif cx == 0:
        t -= 0.13
    elif cy == 0:
        t -= 0.05
    return heat(t)


def box(u, v, w, h, d, paint):
    """Pinta las caras. paint(cara, columna, fila, ancho, alto) -> color o None (transparente).

    top/bottom: columna crece hacia +x, fila 0 = atrás. side: columna 0 = delante, fila 0 = arriba.
    En las láminas (alto o ancho 0) solo se pinta una cara: la otra quedaría encima y parpadearía."""
    faces = [('top', u + d, v, w, d), ('bottom', u + d + w, v, w, d), ('west', u, v + d, d, h),
             ('front', u + d, v + d, w, h), ('east', u + d + w, v + d, d, h), ('back', u + 2 * d + w, v + d, w, h)]
    for face, x0, y0, fw, fh in faces:
        if (h == 0 and face == 'bottom') or (w == 0 and face == 'east'):
            continue
        for j in range(fh):
            for i in range(fw):
                name, col = face, i
                if face == 'west':
                    name, col = 'side', fw - 1 - i
                elif face == 'east':
                    name = 'side'
                c = paint(name, col, j, fw, fh)
                if c:
                    n = int(grain(x0 + i, y0 + j, 0.025) * 255)
                    img.putpixel((x0 + i, y0 + j), tuple(max(0, min(255, q + n)) for q in c) + (255,))


def body(face, x, y, w, h):
    if face == 'top':                                    # lomo: más oscuro, con la espina encendida
        t = 0.24 + 0.14 * (y / h) - (0.04 if x in (0, w - 1) else 0)
        if x == w // 2:
            t += 0.2
        return scallop(x, h - 1 - y, t)
    if face == 'bottom':
        return scallop(x, y, 0.72)
    if face == 'front':
        return scallop(x, y, 0.46 + 0.3 * y / h)
    return scallop(x, y, 0.22 + 0.55 * (y / h) ** 1.3)


def chest(face, x, y, w, h):
    if face == 'bottom':
        return scallop(x, y, 0.74)
    if face == 'top':
        return scallop(x, y, 0.62)
    if face in ('front', 'side') and y == h - 1 and x % 2:
        return None                                      # mechones
    centre = 1 - abs(x - (w - 1) / 2) / w if face == 'front' else 0.6
    return scallop(x, y, 0.55 + 0.22 * centre + 0.12 * y / h)


def neck(face, x, y, w, h):
    base = 0.32 if face in ('top', 'back') else 0.5
    if face == 'side':
        base = 0.5 - 0.1 * x / w
    return scallop(x, y, base + 0.14 * y / h, 3, 2)


def head(face, x, y, w, h):
    if face == 'side':                                   # columna 0 = delante, 5 x 4
        if (x, y) == (1, 1):
            return EYE
        if (x, y) == (2, 1):
            return PUPIL
        if y == 0 and x < 4:
            return heat(0.86 - 0.05 * x)                 # ceja dorada
        if y == 2 and x in (1, 2, 3):
            return heat(0.72)
        return heat(0.34 - 0.03 * (y == 3))
    if face == 'top':
        return heat(0.82 if x in (1, 2) and y >= 2 else 0.38 if y >= 2 else 0.3)
    if face == 'front':
        return heat(0.8 if y == 0 else 0.36)
    return heat(0.26 if face == 'bottom' else 0.3 + 0.1 * (y / h))


def beak(face, x, y, w, h):
    if face == 'top':
        return (255, 222, 96) if y else (240, 180, 56)
    if face == 'side':
        return (248, 190, 54) if y == 0 else (168, 96, 26)
    if face == 'bottom':
        return (120, 50, 20)
    return (226, 160, 44)


def hook(face, x, y, w, h):
    return (120, 66, 24)


def jaw(face, x, y, w, h):
    return (150, 40, 20) if face == 'top' else (190, 118, 30)


def thigh(face, x, y, w, h):
    if face in ('front', 'side', 'back') and y == h - 1 and x % 2 == 0:
        return None
    return scallop(x, y, 0.6 + 0.12 * y / h, 3, 2)


def leg(face, x, y, w, h):
    return (214, 140, 34) if y % 2 else (252, 190, 56)


def foot(face, x, y, w, d):
    if face in ('top', 'bottom'):                        # fila d-1 = delante
        if y == d - 1:
            return None if x == 1 else (70, 30, 14)      # garras
        return (246, 178, 50) if (x + y) % 2 else (214, 140, 34)
    return (186, 112, 30)


def folded(face, x, y, w, h):
    if face == 'side':                                   # 14 de largo (0 = delante) x 7 de alto
        if (y == 6 and x >= 7) or (y == 5 and x >= 10) or (y == 4 and x >= 12) or (y == 0 and x >= 11):
            return None
        if y <= 1:
            return scallop(x, y + 1, 0.3 + 0.008 * x, 3, 2)
        if y == 2:
            return heat(0.84 if x % 3 else 0.68)         # barra dorada
        tip = max(0, x - (13 - y * 1.4)) * 0.09
        return heat(0.42 + tip + (0.12 if x % 2 else 0) + (0.05 if y > 3 else 0))
    if face == 'top':
        return None if y < 4 else heat(0.34)
    if face == 'bottom':
        return None if y < 7 else heat(0.55)
    return heat(0.3) if face == 'front' else None


# Alas abiertas: fila 0 = borde trasero, última = borde delantero; la columna crece hacia la punta.
def inner(face, x, y, w, d):
    if face not in ('top', 'bottom'):
        return heat(0.3) if face == 'front' else None
    if y == 0 and x % 3 == 2:
        return None
    back = 1 - y / (d - 1)                               # 0 delante, 1 detrás
    if back < 0.35:
        return scallop(x, d - 1 - y, 0.24 + back * 0.5)
    t = 0.36 + back * 0.6 + (x % 3 == 1) * 0.08 - (x % 3 == 2) * 0.1
    return heat(t if face == 'top' else t - 0.08)


def outer(face, x, y, w, d):
    if face not in ('top', 'bottom'):
        return heat(0.3) if face == 'front' and x < 9 else None
    # Dedos: en la mitad final las filas impares se abren y cada dedo acaba a distinta altura.
    length = {10: 13, 8: 15, 6: 15, 4: 14, 2: 13, 0: 10}
    if x >= 8 and (y % 2 or x >= length[y]):
        return None
    if y == 0 and x % 3 == 2:
        return None
    back = 1 - y / (d - 1)
    along = x / (w - 1)
    if back < 0.3 and x < 8:
        return scallop(x, d - 1 - y, 0.24 + back * 0.5 + along * 0.15)
    t = 0.34 + back * 0.35 + along ** 1.6 * 0.62 + (x % 3 == 1) * 0.06 - (x % 3 == 2) * 0.08
    return heat(t if face == 'top' else t - 0.08)


def coverts(face, x, y, w, d):
    if face not in ('top', 'bottom'):
        return heat(0.3)
    if y == 0 and x % 2:
        return None
    return scallop(x, d - 1 - y, 0.26 + 0.35 * (1 - y / (d - 1)) + 0.1 * x / w, 3, 2)


def quill(x, y, w, d, t0, t1):
    """Tramo de pluma de la cola: raquis dorado, barbas en espiga y bordes deshilachados (fila 0 = atrás)."""
    mid = (w - 1) / 2
    off = abs(x - mid)
    along = 1 - y / (d - 1)                              # 0 en la raíz, 1 en la punta
    if off > mid - 0.5 and (y + x) % 3 == 0:
        return None
    if off < 0.5:
        return heat(0.9)
    barb = 0.11 if (y + int(off)) % 3 == 0 else -0.04
    return heat(t0 + (t1 - t0) * along + barb - 0.04 * off)


def tail_base(face, x, y, w, d):
    return quill(x, y, w, d, 0.3, 0.5)


def tail_mid(face, x, y, w, d):
    return quill(x, y, w, d, 0.5, 0.7)


def tail_tip(face, x, y, w, d):
    """Remate en lágrima con un ojo azul, como la cola de un pavo real en llamas (fila 0 = punta)."""
    half = [0, 1, 2, 3, 4, 4, 4, 3, 2, 2, 1, 1][y]
    off = abs(x - 4)
    if off > half:
        return None
    ring = math.hypot(off * 1.0, (y - 4.5) * 1.1)
    if ring < 0.8:
        return AZURE[2]
    if ring < 1.9:
        return AZURE[1]
    if ring < 2.6:
        return AZURE[0]
    if off == 0:
        return heat(0.92)
    return heat(0.94 - 0.08 * off + (0.06 if (x + y) % 2 else -0.06))


def fin(face, x, y, w, h):
    """Lámina vertical bajo el raquis para que la cola se vea de perfil (columna 0 = delante)."""
    low = y / (h - 1)                                    # 0 arriba
    if low < 0.2 and x % 3:
        return None
    if low > 0.7 and (x % 3) != 1:
        return None
    return heat(0.86 - abs(low - 0.6) * 0.7 + 0.02 * x - (x % 3 == 0) * 0.14)


def plume(face, x, y, w, h):
    """Penacho: lenguas de fuego de distinto largo (columna 0 = delante)."""
    length = [9, 4, 8, 5, 7][y]
    if x >= length or (y > 2 and x < y - 2):
        return None
    return heat(0.55 + 0.45 * x / length)


def ashes(face, x, y, w, h):
    if face == 'bottom':
        return ASH[0]
    n = grain(x, y, 1)
    r = (((x * 2654435761) ^ (y * 40503)) % 97) / 97
    if r < 0.07:
        return heat(0.6)                                 # rescoldos
    if r < 0.10:
        return heat(0.82)
    return ASH[1 + int(max(0, min(3.0, r * 3 + n)))]


def ember(face, x, y, w, h):
    return heat(0.82 if (x + y) % 2 else 0.6)


box(0, 0, 7, 7, 10, body)
box(34, 0, 6, 6, 4, chest)
box(54, 0, 3, 5, 3, neck)
box(66, 0, 4, 4, 5, head)
box(84, 0, 2, 2, 3, beak)
box(94, 0, 1, 1, 1, hook)
box(98, 0, 2, 1, 2, jaw)
box(106, 0, 3, 3, 3, thigh)
box(120, 0, 1, 5, 1, leg)
box(84, 6, 3, 1, 4, foot)
box(0, 20, 1, 7, 14, folded)
box(0, 42, 11, 1, 10, inner)
box(44, 42, 9, 1, 5, coverts)
box(0, 54, 15, 1, 11, outer)
box(32, 16, 5, 0, 10, tail_base)
box(64, 16, 5, 0, 10, tail_mid)
box(32, 28, 9, 0, 12, tail_tip)
box(96, 10, 0, 5, 10, fin)
box(76, 28, 0, 5, 9, plume)
box(0, 68, 12, 2, 12, ashes)
box(48, 68, 7, 2, 7, ashes)
box(76, 68, 2, 1, 2, ember)
img.save(OUT)

# Pluma suelta (16x16): en diagonal, de la raíz abajo a la izquierda a la punta arriba a la derecha.
item = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
ROWS = [
    '................',
    '...........ooo..',
    '.........ooyyyo.',
    '........oyyyccyo',
    '.......oyyycbcyo',
    '......orryyyccyo',
    '.....orrrqyyyyo.',
    '.....orrqyyyyo..',
    '....orrqyyyoo...',
    '....orqrrroo....',
    '....oqrrro......',
    '...oqrroo.......',
    '..oqooo.........',
    '..q.............',
    '.q..............',
    '................',
]
COLORS = {'o': heat(0.14), 'r': heat(0.46), 'y': heat(0.76), 'q': heat(0.94), 'c': AZURE[1], 'b': AZURE[2]}
for j, row in enumerate(ROWS):
    for i, k in enumerate(row):
        if k in COLORS:
            item.putpixel((i, j), COLORS[k] + (255,))
item.save(FEATHER)
