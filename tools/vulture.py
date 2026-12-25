"""Textura del buitre (128x64). La disposición debe coincidir con VultureModel.createLayer."""
import random
from PIL import Image

OUT = 'src/main/resources/assets/voley/textures/entity/vulture.png'

# Rampas de plumaje: (junta, sombra, base, canto).
BODY = ((24, 16, 14), (40, 28, 22), (58, 40, 29), (100, 70, 42))
COVERT = ((30, 20, 16), (52, 36, 26), (78, 53, 33), (150, 108, 62))
FLIGHT = ((12, 9, 10), (24, 18, 18), (36, 27, 25), (58, 44, 38))
SILVER = ((78, 70, 68), (112, 103, 98), (146, 137, 128), (176, 167, 154))
DOWN = ((164, 150, 134), (200, 188, 168), (230, 222, 204), (248, 244, 232))
SKIN = ((112, 40, 44), (150, 60, 58), (188, 84, 74), (220, 122, 104))
BONE = ((128, 104, 70), (178, 150, 102), (222, 198, 142), (244, 228, 186))
HORN = ((28, 22, 20), (52, 42, 34), (78, 64, 48), (108, 92, 70))
LEG = ((92, 80, 74), (128, 114, 102), (164, 150, 134), (192, 180, 162))
EYE = (255, 196, 40)
PUPIL = (14, 8, 6)

random.seed(9)
img = Image.new('RGBA', (128, 64), (0, 0, 0, 0))


def put(x, y, c, noise=2):
    n = random.randint(-noise, noise)
    img.putpixel((x, y), tuple(max(0, min(255, v + n)) for v in c) + (255,))


def light(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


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


def scale(x, y, ramp, wide=3, tall=3):
    """Plumas imbricadas: cada una con su canto claro en la punta (abajo) y la junta oscura, al tresbolillo."""
    seam, shade, base, tip = ramp
    row = y // tall
    cx = (x + (row % 2) * (wide // 2 + 1)) % wide
    cy = y % tall
    if cy == tall - 1:
        return tip if cx == 1 else (base if cx == 2 else seam)
    if cx == 0:
        return shade if cy else seam
    return base if cy else shade


def body(face, x, y, w, h):
    if face == 'bottom':
        return scale(x, y, FLIGHT)
    if face == 'top':                                    # las puntas miran hacia atrás (fila 0)
        c = scale(x, h - 1 - y, BODY)
        return light(c, 1.12) if x in (w // 2 - 1, w // 2) else c
    ramp = FLIGHT if y >= h - 2 else BODY
    return light(scale(x, y, ramp), 1.14 - 0.3 * y / h)


def ruff(face, x, y, w, h):
    seam, shade, base, tip = DOWN
    if face == 'bottom':
        return shade if (x + y) % 2 else seam
    if face == 'top':
        return tip if (x + 2 * y) % 5 < 2 else base
    if y == h - 1:
        return None if x % 2 else shade                  # mechones
    if y == h - 2:
        return seam if x % 2 else base
    if y == 0:
        return tip
    return base if (x + y) % 3 else shade


def neck(face, x, y, w, h):
    seam, shade, base, tip = SKIN
    if face == 'bottom':
        return seam if y % 2 else shade
    if face == 'top':
        return shade if y % 2 == 0 else (tip if x == 1 else base)
    if face == 'side':
        if y == 0:
            return tip if x % 2 == 0 else base
        if y == h - 1:
            return seam if x % 2 else shade
        return shade if x % 2 else base                  # pliegues de la piel
    return base


# Cara (columna 0 = delante): ceja oscura, ojo amarillo con pupila y piel clara junto al pico.
HEAD_SIDE = ['sssS', 'pebs', 'tbbS', 'SssS']


def head(face, x, y, w, h):
    seam, shade, base, tip = SKIN
    if face == 'side':
        return {'s': shade, 'S': seam, 'p': PUPIL, 'e': EYE, 'b': base, 't': tip}[HEAD_SIDE[y][x]]
    if face == 'top':
        return tip if (y in (1, 2) and x in (1, 2)) else (shade if y == 0 else base)
    if face == 'front':
        return [base, tip, base, shade][y]
    if face == 'bottom':
        return seam if x in (0, w - 1) else shade
    return shade if y > 1 else base


def beak_up(face, x, y, w, h):
    seam, shade, base, tip = BONE
    if face == 'top':                                    # fila 0 = punta, última = cera
        return [HORN[2], tip, SKIN[3]][y]
    if face == 'front':
        return HORN[1] if y else HORN[2]
    if face == 'side':
        if y == 0:
            return [HORN[2], tip, SKIN[3]][x]
        return [HORN[0], base, SKIN[0]][x]               # filo y fosa nasal
    return shade


def hook(face, x, y, w, h):
    return HORN[0] if face in ('front', 'bottom') else HORN[1]


def beak_down(face, x, y, w, h):
    return BONE[0] if face == 'bottom' else BONE[1]


def tail(face, x, y, w, d):
    if face not in ('top', 'bottom'):
        return FLIGHT[1]
    if y == 0 and x % 2 == 1:
        return None
    ramp = FLIGHT if face == 'top' else SILVER
    if y == 1:
        return light(ramp[3], 1.15)                      # banda clara cerca de la punta
    if y >= d - 2:
        return scale(x, d - 1 - y, BODY if face == 'top' else FLIGHT, 2, 2)
    return ramp[2] if x % 2 else ramp[1]


def folded(face, x, y, w, h):
    if face == 'side':                                   # 14 de largo (0 = delante) x 7 de alto
        if (y == 6 and x >= 7) or (y == 5 and x >= 10) or (y == 4 and x >= 12) or (y == 0 and x >= 11):
            return None
        if y <= 1:
            return light(scale(x, y + 1, COVERT), 1.08)  # hombro
        if y == 2:
            return COVERT[3] if x % 3 else COVERT[1]     # barra de las coberteras
        if y == 3:
            return SILVER[1] if 3 <= x <= 9 and x % 2 else FLIGHT[0]
        # Remeras largas: rayas finas y la punta de cada una algo más clara.
        if (y == 4 and x == 11) or (y == 5 and x == 9) or (y == 6 and x == 6):
            return FLIGHT[3]
        return FLIGHT[2] if y == 5 else FLIGHT[0] if y == 4 else FLIGHT[1]
    if face == 'top':
        return None if y < 3 else COVERT[2]
    if face == 'bottom':
        return None if y < 7 else FLIGHT[1]
    return COVERT[1] if face == 'front' else None


def leg(face, x, y, w, h):
    seam, shade, base, tip = LEG
    if y == 0:
        return FLIGHT[2]                                 # plumón de la pata
    return shade if y % 2 else (tip if x == 0 else base)


def foot(face, x, y, w, d):
    seam, shade, base, tip = LEG
    if face in ('top', 'bottom'):                        # fila d-1 = delante
        if y == d - 1:
            return None if x % 2 else HORN[0]            # tres garras
        if y == 0 and x in (0, 3):
            return None
        if y == d - 2:
            return tip if x % 2 == 0 else seam           # dedos
        return base if y % 2 else shade
    return shade


# Alas abiertas: fila 0 = borde trasero, última = borde delantero; la columna crece hacia la punta.
def inner(face, x, y, w, d):
    if face in ('top', 'bottom'):
        if y == 0 and x % 3 == 2:
            return None
        if face == 'bottom':
            if y >= 6:
                return scale(x, d - 1 - y, BODY, 3, 2)    # coberteras oscuras
            if y == 0:
                return SILVER[0]
            return SILVER[0] if x % 3 == 2 else SILVER[2 + (y > 3)]
        if y == d - 1:
            return COVERT[3] if x % 2 else COVERT[2]     # borde de ataque
        if y >= 6:
            return scale(x, d - 2 - y, BODY, 3, 2)
        if y >= 4:
            return scale(x, 5 - y, COVERT, 3, 2)          # franja de coberteras claras
        if y == 0:
            return FLIGHT[3]
        return (FLIGHT[0], FLIGHT[2], FLIGHT[1])[(x + 1) % 3]
    return COVERT[2] if face == 'front' else None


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
                return FLIGHT[0]
            if y >= 7:
                return scale(x, d - 1 - y, BODY, 3, 2)
            if y == 0:
                return SILVER[0]
            return SILVER[0] if x % 3 == 2 else SILVER[2 + (y > 3)]
        if x >= 9:                                       # dedos casi negros
            return FLIGHT[2] if y == 8 else FLIGHT[0]
        if y == d - 1:
            return COVERT[2] if x % 2 else COVERT[1]
        if y >= 6 and x < 7:
            return scale(x, d - 2 - y, BODY, 3, 2)
        if y == 5 and x < 6:
            return COVERT[3] if x % 3 else COVERT[1]
        if y == 0:
            return FLIGHT[3]
        return (FLIGHT[0], FLIGHT[2], FLIGHT[1])[(x + 1) % 3]
    if face == 'front':
        return COVERT[1] if x < 12 else None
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
