"""Textura del cuervo (64x32). La disposición debe coincidir con CrowModel.createLayer."""
import random
from PIL import Image

OUT = 'src/main/resources/assets/voley/textures/entity/crow.png'

BLACK = (26, 26, 34)
DARK = (17, 17, 23)
SHEEN = (40, 45, 74)      # brillo azulado
PURPLE = (52, 40, 72)
LIGHT = (68, 76, 116)
BEAK = (58, 58, 66)
RIDGE = (98, 98, 110)
LEG = (82, 74, 76)
CLAW = (44, 38, 42)

random.seed(4)
img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))


def put(x, y, c, noise=3):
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
                if face == 'west':                      # el lado izquierdo de la textura va al revés
                    name, col = 'side', fw - 1 - i
                elif face == 'east':
                    name = 'side'
                c = paint(name, col, j, fw, fh)
                if c:
                    put(x0 + i, y0 + j, c)


def scales(x, y):
    """Dibujo de plumas pequeñas en filas alternas."""
    k = (x + 2 * (y // 2)) % 4
    if y % 2 == 1:
        return DARK if k == 0 else BLACK
    return SHEEN if k == 2 else BLACK


def body(face, x, y, w, h):
    if face == 'bottom':
        return DARK
    if face == 'top':
        return PURPLE if (x == 2 and y % 3 == 1) else (SHEEN if (x + y) % 3 == 0 else BLACK)
    if y == 0:
        return SHEEN
    if y >= h - 1:
        return DARK
    return scales(x, y)


def head(face, x, y, w, h):
    if face == 'side':
        if y == 1 and x == 1:
            return (232, 238, 255)                      # ojo
        if (y == 1 and x in (0, 2)) or (y == 2 and x == 1):
            return DARK
    if face == 'front' and y == 1 and x in (0, 3):
        return (170, 180, 215)
    if face == 'top':
        return SHEEN if x in (1, 2) and y in (1, 2) else BLACK
    if y == h - 1:
        return DARK
    return SHEEN if (x + y) % 5 == 0 else BLACK


def beak_up(face, x, y, w, h):
    if face == 'top':
        return RIDGE if y > 0 else BEAK
    return BEAK


def beak_down(face, x, y, w, h):
    return (40, 40, 47)


def tail(face, x, y, w, d):
    if face in ('top', 'bottom'):
        if y == 0 and x in (0, 3):
            return None                                 # punta redondeada
        if y <= 1:
            return PURPLE if x in (1, 2) else DARK
        return SHEEN if x % 2 == 0 else BLACK
    return None if face in ('side', 'back') else BLACK


def folded(face, x, y, w, h):
    if face == 'side':                                  # 8 de largo (0 = delante) x 4 de alto
        if (y == 3 and x >= 5) or (y == 2 and x >= 7) or (y == 0 and x >= 7):
            return None                                 # las remeras acaban en punta
        if y == 0:
            return LIGHT if x < 3 else SHEEN
        if y == 1:
            return PURPLE if x % 2 else SHEEN
        return SHEEN if (x >= 3 and (x + y) % 3 == 0) else (DARK if y == 3 else BLACK)
    if face == 'top':                                   # canto superior: 1 de ancho x 8 (fila 0 = atrás)
        return None if y == 0 else SHEEN
    if face == 'bottom':
        return None if y <= 2 else DARK
    return BLACK if face == 'front' else None


def leg(face, x, y, w, h):
    return LEG


def foot(face, x, y, w, d):
    if face in ('top', 'bottom'):                       # fila d-1 = delante: tres dedos y uno atrás
        toes = [(1,), (0, 1, 2), (0, 2)]
        if x not in toes[y]:
            return None
        return CLAW if (y == 2 or y == 0) else LEG
    return None


# Siluetas de las alas abiertas (fila 0 = borde trasero, última = borde delantero; columna final = punta).
INNER = ['X.XX',
         'XXXX',
         'XXXX',
         'XXXX',
         'XXXX']
OUTER = ['X.X...',
         'XXX...',
         'XXXXXX',
         'XXXX..',
         'XXXXX.']


def wing(shape, outer):
    def paint(face, x, y, w, h):
        if face in ('top', 'bottom'):
            if shape[y][x] == '.':
                return None
            if y == 4:
                c = LIGHT if (x + outer) % 2 == 0 else SHEEN      # borde delantero con brillo
            elif y == 3:
                c = SHEEN if x % 2 == 0 else PURPLE
            else:
                c = DARK if (x % 2 == 1 or (outer and y in (1, 3))) else BLACK
                if y == 2 and x % 2 == 0:
                    c = SHEEN
            return c if face == 'top' else tuple(int(v * 0.75) for v in c)
        if face == 'front':
            return SHEEN if shape[4][x] == 'X' else None
        return None
    return paint


box(0, 0, 5, 5, 7, body)
box(24, 0, 4, 4, 4, head)
box(40, 0, 2, 1, 3, beak_up)
box(40, 4, 2, 1, 2, beak_down)
box(52, 0, 1, 3, 1, leg)
box(48, 8, 3, 1, 3, foot)
box(0, 12, 4, 1, 6, tail)
box(20, 12, 1, 4, 8, folded)
box(0, 24, 4, 1, 5, wing(INNER, 0))
box(20, 24, 6, 1, 5, wing(OUTER, 1))
img.save(OUT)
