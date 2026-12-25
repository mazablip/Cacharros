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

img = None

# Cada letra es un color de la paleta; '.' es transparente.
PAL = {'k': DARK, 'b': BLACK, 's': SHEEN, 'p': PURPLE, 'l': LIGHT, 'B': BEAK, 'r': RIDGE, 'd': (40, 40, 47),
       'g': LEG, 'c': CLAW, 'e': (232, 238, 255)}


def put(x, y, c, noise=2):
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


def art(shade=1.0, **faces):
    """Pintor a partir de dibujos: top/bottom (fila 0 = atrás), side (columna 0 = delante), front y back."""
    def paint(face, x, y, w, h):
        rows = faces.get(face)
        if rows is None and face == 'bottom' and 'top' in faces:
            rows = faces['top']
        if rows is None or rows[y][x] == '.':
            return None
        c = PAL[rows[y][x]]
        return tuple(int(v * shade) for v in c) if face == 'bottom' and shade != 1.0 else c
    return paint


def paint_crow(palette, out):
    global img
    PAL.update(palette)
    random.seed(4)
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    # Cuerpo: plumas en escamas sobre el lomo y el pecho, vientre oscuro.
    box(0, 0, 5, 5, 7, art(
        top=['kbbbk', 'bsbsb', 'pbpbp', 'bsbsb', 'sbsbs', 'bpspb', 'bbsbb'],
        bottom=['kkkkk', 'kbkbk', 'kkbkk', 'kbkbk', 'kkbkk', 'kbkbk', 'bkbkb'],
        side=['ssslsbk', 'pbspbsb', 'bsbbsbk', 'kbkbkbk', 'kkkkkkk'],
        front=['bsssb', 'sbsbs', 'bsbsb', 'kbpbk', 'kkbkk'],
        back=['bpppb', 'bbbbb', 'bkbkb', 'kbkbk', 'kkkkk']))
    # Cabeza: brillo en la coronilla y la nuca; el ojo es el de siempre.
    box(24, 0, 4, 4, 4, art(
        top=['bppb', 'bssb', 'slsb', 'bbbb'],
        bottom=['kkkk', 'kbbk', 'kbbk', 'kkkk'],
        side=['bssp', 'kekb', 'bkps', 'kkkk'],
        front=['bssb', 'kbbk', 'kbbk', 'kkkk'],
        back=['bssb', 'pbbp', 'bsbb', 'kkkk']))
    # Pico: caballete claro, base con cerdas oscuras y mandíbula inferior más apagada.
    box(40, 12, 2, 1, 3, art(top=['BB', 'rr', 'dB'], bottom=['dd', 'dd', 'dd'], side=['BBd'], front=['BB'], back=['kk']))
    box(40, 18, 2, 1, 2, art(top=['dd', 'kk'], side=['dk'], front=['dd'], back=['kk']))
    # Patas escamosas y tres dedos delante, uno detrás.
    box(52, 0, 1, 3, 1, art(top=['g'], bottom=['c'], side=['g', 'c', 'g'], front=['g', 'c', 'g'], back=['g', 'c', 'g']))
    box(48, 8, 3, 1, 3, art(top=['.c.', 'ggg', 'c.c']))
    # Cola: plumas largas con su raquis y las coberteras montadas en la base.
    box(0, 12, 4, 1, 6, art(top=['.pp.', 'psbp', 'bsks', 'bsks', 'kpsk', 'sbsb'], shade=0.8, front=['bbbb']))
    # Ala plegada: hombro, fila de coberteras y remeras largas que acaban en punta.
    box(20, 12, 1, 4, 8, art(
        side=['sllsssp.', 'bsbsbsss', 'kpkplll.', 'kkbkk...'],
        top=['.', 's', 'l', 's', 's', 'l', 's', 'p'],
        bottom=['.', '.', '.', 'k', 'k', 'k', 'k', 'k'],
        front=['s', 'b', 'k', 'k']))
    # Alas abiertas (fila 0 = borde trasero, última = borde delantero; columna final = punta).
    box(0, 24, 4, 1, 5, art(top=['p.pk', 'bkbk', 'lbls', 'ssps', 'lsls'], shade=0.75, front=['ssss']))
    box(20, 24, 6, 1, 5, art(top=['p.s...', 'kbk...', 'bksksp', 'pssp..', 'slsls.'], shade=0.75, front=['sssss.']))
    img.save(out)


paint_crow({}, OUT)
# El cuervo blanco: plumas claras, pico y patas rosados y el ojo azul.
paint_crow({'k': (188, 190, 204), 'b': (226, 226, 234), 's': (242, 243, 250), 'p': (214, 208, 228), 'l': (255, 255, 255),
            'B': (214, 176, 164), 'r': (236, 204, 190), 'd': (176, 140, 132), 'g': (204, 156, 150), 'c': (150, 112, 112),
            'e': (40, 124, 255)}, OUT.replace('crow.png', 'crow_white.png'))
