"""Textura del ave fénix (128x64). La disposición debe coincidir con PhoenixModel.createLayer."""
import random
from PIL import Image

OUT = 'src/main/resources/assets/voley/textures/entity/phoenix.png'

# Rampas: (junta, sombra, base, canto).
CRIMSON = ((92, 10, 14), (136, 18, 18), (184, 34, 22), (228, 70, 28))
FLAME = ((168, 40, 16), (214, 74, 18), (244, 118, 24), (255, 170, 40))
GOLD = ((190, 104, 16), (232, 148, 24), (255, 194, 44), (255, 232, 110))
GLOW = ((240, 170, 40), (255, 210, 70), (255, 236, 130), (255, 252, 214))
ASH = ((34, 31, 30), (58, 54, 52), (84, 80, 77), (128, 122, 116))
EYE = (255, 252, 220)
PUPIL = (40, 6, 6)

random.seed(17)
img = Image.new('RGBA', (128, 64), (0, 0, 0, 0))


def put(x, y, c, noise=3):
    n = random.randint(-noise, noise)
    img.putpixel((x, y), tuple(max(0, min(255, v + n)) for v in c) + (255,))


def box(u, v, w, h, d, paint):
    """Pinta las seis caras. paint(cara, columna, fila, ancho, alto) -> color o None (transparente).

    top/bottom: columna crece hacia +x, fila 0 = atrás. side: columna 0 = delante, fila 0 = arriba."""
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


def scale(x, y, ramp):
    """Plumas imbricadas al tresbolillo, con el canto claro abajo."""
    seam, shade, base, tip = ramp
    cx = (x + (y // 3 % 2) * 2) % 3
    if y % 3 == 2:
        return tip if cx == 1 else (base if cx == 2 else shade)
    if cx == 0:
        return shade
    return base


def body(face, x, y, w, h):
    if face == 'top':
        return scale(x, h - 1 - y, CRIMSON)
    if face == 'bottom':
        return scale(x, y, GOLD)
    if face == 'front':
        return scale(x, y, FLAME)
    return scale(x, y, CRIMSON if y < h // 2 else FLAME)


def ruff(face, x, y, w, h):
    if face in ('front', 'side') and y == h - 1:
        return None if x % 2 else GOLD[2]
    if face == 'top':
        return GOLD[2] if (x + y) % 3 else GOLD[3]
    return (GOLD[3], GOLD[2], GOLD[2], GOLD[1], GOLD[1])[min(y, 4)]


def neck(face, x, y, w, h):
    ramp = CRIMSON if face in ('top', 'back') else FLAME
    return ramp[3] if (x + y) % 3 == 0 else ramp[2]


def head(face, x, y, w, h):
    if face == 'side':                                   # columna 0 = delante
        if y == 1 and x == 1:
            return PUPIL
        if y == 1 and x == 0:
            return EYE
        if y == 0 and x < 3 or y == 2 and x < 2:
            return GOLD[2]                               # antifaz dorado
        return CRIMSON[2]
    if face == 'top':
        return GOLD[2] if x in (1, 2) and y >= 2 else CRIMSON[2]
    if face == 'front':
        return GOLD[2] if y == 0 else CRIMSON[2]
    return CRIMSON[1] if face == 'bottom' else CRIMSON[2]


def beak(face, x, y, w, h):
    if face == 'top':
        return GOLD[3]
    if face == 'side':
        return GOLD[2] if y == 0 else GOLD[0]
    return GOLD[1]


def hook(face, x, y, w, h):
    return GOLD[0]


def crest(face, x, y, w, h):
    """Penacho: tres lenguas de fuego de distinto largo (columna 0 = delante)."""
    if face == 'side':
        length = {0: 7, 1: 4, 2: 6}[y]
        if x >= length:
            return None
        return (GLOW if x >= length - 2 else GOLD if x >= 2 else FLAME)[2]
    if face == 'top':
        return FLAME[2] if y >= 4 else GOLD[2]
    return FLAME[2] if face == 'front' else None


def leg(face, x, y, w, h):
    return GOLD[1] if y % 2 else GOLD[0]


def foot(face, x, y, w, d):
    if face in ('top', 'bottom'):                        # fila d-1 = delante
        if y == d - 1:
            return None if x == 1 else GOLD[0]
        return GOLD[1]
    return GOLD[0]


def folded(face, x, y, w, h):
    if face == 'side':                                   # 12 de largo (0 = delante) x 6 de alto
        if (y == 5 and x >= 6) or (y == 4 and x >= 9) or (y == 3 and x >= 11) or (y == 0 and x >= 10):
            return None
        if y <= 1:
            return scale(x, y + 1, CRIMSON)
        if y == 2:
            return GOLD[2] if x % 3 else GOLD[1]
        if (y == 3 and x >= 9) or (y == 4 and x >= 7) or (y == 5 and x >= 4):
            return GLOW[1]                               # puntas encendidas
        return FLAME[2] if x % 2 else FLAME[1]
    if face == 'top':
        return None if y < 3 else CRIMSON[2]
    if face == 'bottom':
        return None if y < 6 else FLAME[1]
    return CRIMSON[1] if face == 'front' else None


# Alas abiertas: fila 0 = borde trasero, última = borde delantero; la columna crece hacia la punta.
def inner(face, x, y, w, d):
    if face in ('top', 'bottom'):
        if y == 0 and x % 3 == 2:
            return None
        if y >= 7:
            return scale(x, d - 1 - y, CRIMSON)
        if y >= 5:
            return scale(x, 7 - y, FLAME if face == 'top' else CRIMSON)
        if y == 4:
            return GOLD[2] if x % 3 else GOLD[1]
        if y == 0:
            return GLOW[2]
        return (FLAME[1], FLAME[3], FLAME[2])[(x + 1) % 3] if y > 1 else GOLD[2]
    return CRIMSON[2] if face == 'front' else None


def finger_gap(x, y):
    """Dedos de la punta: las filas impares se abren y los dedos acaban a distinta altura, como llamas."""
    length = {9: 11, 7: 12, 5: 12, 3: 11, 1: 9}
    if y not in length:
        return x >= 6
    return x >= length[y]


def outer(face, x, y, w, d):
    if face in ('top', 'bottom'):
        if finger_gap(x, y) or (y == 0 and x % 3 == 2):
            return None
        if x >= 9:
            return GLOW[3] if x >= 10 else GLOW[1]
        if x >= 7:
            return GOLD[2]
        if y >= 8:
            return scale(x, d - 1 - y, CRIMSON)
        if y >= 6:
            return scale(x, 8 - y, FLAME if face == 'top' else CRIMSON)
        if y <= 1:
            return GOLD[3] if x % 2 else GOLD[2]
        return (FLAME[1], FLAME[3], FLAME[2])[(x + 1) % 3]
    return CRIMSON[1] if face == 'front' and x < 8 else None


def tail_base(face, x, y, w, d):
    if face in ('top', 'bottom'):                        # fila 0 = atrás
        if x == 1:
            return GOLD[2]                               # raquis
        return FLAME[2] if y < 4 else CRIMSON[2 + (y % 2)]
    return CRIMSON[1]


def tail_tip(face, x, y, w, d):
    """Remate en lágrima con un ojo de luz, como la cola de un pavo real en llamas."""
    if face not in ('top', 'bottom'):
        return None
    half = {0: 0, 1: 1, 2: 2, 3: 2, 4: 2, 5: 2, 6: 1, 7: 1, 8: 0, 9: 0}[y]
    dx = abs(x - 2)
    if dx > half:
        return None
    if 2 <= y <= 4 and dx <= 1:
        return GLOW[3] if dx == 0 and y == 3 else (120, 214, 232)
    if dx == 0:
        return GOLD[3]
    return GOLD[2] if y < 6 else FLAME[2]


def ashes(face, x, y, w, h):
    if face == 'bottom':
        return ASH[0]
    r = random.random()
    if r < 0.07:
        return FLAME[2]                                  # rescoldos
    if r < 0.10:
        return GOLD[2]
    return ASH[1] if r < 0.5 else ASH[2] if r < 0.85 else ASH[3] if r < 0.93 else ASH[0]


def ember(face, x, y, w, h):
    return GLOW[1] if (x + y) % 2 else FLAME[3]


box(0, 0, 6, 6, 9, body)
box(30, 0, 5, 5, 3, ruff)
box(46, 0, 2, 6, 2, neck)
box(54, 0, 4, 4, 4, head)
box(70, 0, 2, 2, 3, beak)
box(80, 0, 1, 1, 1, hook)
box(84, 0, 1, 3, 7, crest)
box(100, 0, 1, 5, 1, leg)
box(104, 0, 3, 1, 4, foot)
box(0, 16, 1, 6, 12, folded)
box(0, 34, 10, 1, 9, inner)
box(0, 44, 12, 1, 10, outer)
box(40, 16, 3, 1, 9, tail_base)
box(64, 16, 5, 1, 10, tail_tip)
box(48, 34, 10, 2, 10, ashes)
box(88, 34, 6, 2, 6, ashes)
box(88, 44, 2, 1, 2, ember)
img.save(OUT)
