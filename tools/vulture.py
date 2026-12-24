"""Textura del buitre (128x64). La disposición debe coincidir con VultureModel.createLayer."""
import random
from PIL import Image

OUT = 'src/main/resources/assets/voley/textures/entity/vulture.png'

DARK = (38, 28, 24)
BROWN = (60, 44, 35)
MID = (84, 62, 46)
TAN = (124, 98, 70)
SILVER = (138, 126, 116)
WHITE = (232, 226, 212)
CREAM = (198, 188, 170)
SKIN = (198, 112, 100)
WRINKLE = (158, 80, 76)
BONE = (218, 200, 154)
HORN = (86, 72, 56)
LEG = (156, 144, 130)
SCALE_ = (112, 102, 92)
EYE = (244, 198, 56)
PUPIL = (16, 10, 8)

random.seed(9)
img = Image.new('RGBA', (128, 64), (0, 0, 0, 0))


def put(x, y, c, noise=4):
    n = random.randint(-noise, noise)
    img.putpixel((x, y), tuple(max(0, min(255, v + n)) for v in c) + (255,))


def box(u, v, w, h, d, paint):
    """Pinta las seis caras. paint(cara, columna, fila, ancho, alto) -> color o None (transparente).

    top/bottom: columna crece hacia +x, fila 0 = atrás. side: columna 0 = delante, fila 0 = arriba.
    front/back: columna crece en x, fila 0 = arriba."""
    faces = [('top', u + d, v, w, d), ('bottom', u + d + w, v, w, d), ('west', u, v + d, d, h),
             ('front', u + d, v + d, w, h), ('east', u + d + w, v + d, d, h), ('back', u + 2 * d + w, v + d, w, h)]
    for face, x0, y0, fw, fh in faces:
        for j in range(fh):
            for i in range(fw):
                name, col = face, i
                if face == 'west':
                    name, col = 'side', fw - 1 - i
                elif face == 'east':
                    name = 'side'
                c = paint(name, col, j, fw, fh)
                if c:
                    put(x0 + i, y0 + j, c)


def feather(x, y, base, tip, edge=DARK, rows=3):
    """Plumas en escamas: filas de tres píxeles con la punta clara y la separación oscura."""
    k = (x + 2 * (y // rows)) % 4
    if k == 0:
        return edge
    if y % rows == 0 and k in (1, 2, 3):
        return tip if k == 2 else base
    return base


def body(face, x, y, w, h):
    if face == 'bottom':
        return feather(x, y, DARK, BROWN, DARK)
    if face == 'top':
        return feather(x, y, BROWN, TAN)
    if y >= h - 2:
        return DARK if (x + y) % 3 else BROWN
    return feather(x, h - 1 - y, BROWN, MID)


def ruff(face, x, y, w, h):
    if face in ('side', 'front', 'back') and y == h - 1 and x % 2 == 1:
        return None                                      # borde inferior en mechones
    c = WHITE if (x + 2 * y) % 3 else CREAM
    if face == 'bottom':
        return CREAM
    return c


def neck(face, x, y, w, h):
    if face == 'bottom':
        return WRINKLE
    if face == 'side' and x % 2 == 1 and y > 0:
        return WRINKLE                                   # pliegues de la piel
    if face == 'top' and y % 2 == 0:
        return WRINKLE
    return SKIN


def head(face, x, y, w, h):
    if face == 'side':
        if (x, y) == (1, 1):
            return EYE
        if (x, y) in ((0, 1), (1, 2)):
            return PUPIL
        if y == 0:
            return WRINKLE
    if face == 'top' and (x + y) % 3 == 0:
        return WRINKLE
    if face == 'bottom':
        return WRINKLE
    return SKIN


def beak_up(face, x, y, w, h):
    if face == 'top':
        return HORN if y == 0 else BONE                  # fila 0 = punta
    if face == 'front':
        return HORN
    if face == 'side':
        return HORN if x == 0 else (WRINKLE if (x, y) == (2, 0) else BONE)
    return BONE


def hook(face, x, y, w, h):
    return HORN


def beak_down(face, x, y, w, h):
    return CREAM if face != 'bottom' else BONE


def tail(face, x, y, w, d):
    if face in ('top', 'bottom'):
        if y == 0 and x % 2 == 1:
            return None
        if x % 2 == 0:
            return DARK if face == 'top' else SILVER
        return BROWN if y < d - 2 else MID
    return DARK


def folded(face, x, y, w, h):
    if face == 'side':                                   # 14 de largo (0 = delante) x 7 de alto
        if (y == 6 and x >= 7) or (y == 5 and x >= 10) or (y == 4 and x >= 12) or (y == 0 and x >= 11):
            return None
        if y <= 1:
            return feather(x, y + 1, MID, TAN)           # hombro
        if y == 2:
            return TAN if x % 2 == 0 else MID            # barra de las coberteras
        if y in (3, 5):
            return DARK
        return BROWN if x % 5 else DARK                  # remeras largas
    if face == 'top':
        return None if y < 3 else MID
    if face == 'bottom':
        return None if y < 7 else DARK
    return BROWN if face == 'front' else None


def leg(face, x, y, w, h):
    return SCALE_ if y % 2 else LEG


def foot(face, x, y, w, d):
    if face in ('top', 'bottom'):                        # fila d-1 = delante
        if y >= 2 and x not in (0, 3) and y == d - 1:
            return None
        if y == 0 and x in (0, 3):
            return None
        if y == d - 1:
            return HORN                                  # garras
        return LEG if (x + y) % 2 else SCALE_
    return SCALE_


# Alas abiertas: fila 0 = borde trasero, última = borde delantero; la columna crece hacia la punta.
def inner(face, x, y, w, d):
    if face in ('top', 'bottom'):
        if y == 0 and x % 3 == 2:
            return None
        if face == 'bottom':
            if y >= 6:
                return DARK if (x + y) % 3 else BROWN     # coberteras oscuras
            return SILVER if x % 2 else CREAM if y == 5 else SILVER if y else HORN
        if y >= 7:
            return feather(x, y, MID, TAN)
        if y >= 5:
            return TAN if (x % 2 == 0 and y == 5) else MID
        return DARK if x % 2 == 0 else BROWN
    return MID if face == 'front' else None


def finger_gap(x, y):
    """Dedos de la punta: las filas impares se abren a partir de la columna 8; los dedos acaban a distinta altura."""
    length = {8: 12, 6: 13, 4: 13, 2: 12, 0: 10}
    if y % 2:
        return x >= 8
    return x >= length[y]


def outer(face, x, y, w, d):
    if face in ('top', 'bottom'):
        if finger_gap(x, y) or (y == 0 and x % 3 == 2):
            return None
        if face == 'bottom':
            if x >= 9:
                return DARK
            return (DARK if y >= 7 else SILVER) if (y or x % 2) else HORN
        if y >= 7 and x < 7:
            return feather(x, y, BROWN, MID)
        if x >= 9:
            return DARK
        return DARK if (x + y // 2) % 2 == 0 else BROWN
    if face == 'front':
        return BROWN if x < 12 else None
    return None


box(0, 0, 8, 8, 11, body)
box(38, 0, 1, 7, 14, folded)
box(68, 0, 4, 4, 4, head)
box(84, 0, 3, 3, 6, neck)
box(102, 0, 7, 5, 4, ruff)
box(68, 9, 2, 2, 3, beak_up)
box(80, 9, 2, 1, 1, hook)
box(88, 9, 2, 1, 2, beak_down)
box(98, 10, 2, 6, 2, leg)
box(106, 10, 4, 1, 5, foot)
box(68, 16, 6, 1, 7, tail)
box(0, 24, 11, 1, 9, inner)
box(0, 36, 13, 1, 9, outer)
img.save(OUT)
