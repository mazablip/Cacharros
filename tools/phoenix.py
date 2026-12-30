"""Modelo y texturas del ave fénix.

Una sola descripción de las piezas genera:
  - src/main/java/com/voley/PhoenixMesh.java (la geometría, la anima PhoenixModel),
  - textures/entity/phoenix.png y phoenix_glow.png (lo que brilla),
  - textures/item/phoenix_feather.png,
  - phoenix_fire*.png y phoenix_soul*.png: los aspectos de fuego azul y alma condenada (mismo modelo).

Coordenadas de modelo (píxeles): y hacia abajo, suelo en y=24, frente hacia -z, +x es la izquierda del ave.

Vista previa sin compilar Minecraft:  python3 tools/phoenix.py --preview salida.png
"""
import math
import os
import sys
from PIL import Image

ROOT = 'src/main/resources/assets/voley/textures/'
JAVA = 'src/main/java/com/voley/PhoenixMesh.java'
TEX_W, TEX_H = 256, 256

# ---------------------------------------------------------------- color

STOPS = [(0.00, (48, 2, 18)), (0.14, (96, 6, 22)), (0.28, (158, 16, 20)), (0.42, (208, 38, 14)),
         (0.56, (242, 88, 10)), (0.70, (255, 140, 14)), (0.82, (255, 190, 36)), (0.92, (255, 228, 96)),
         (1.00, (255, 252, 214))]
TEAL = [(10, 38, 74), (20, 92, 150), (36, 170, 200), (176, 250, 236)]


# Aspectos: 0 el de siempre, 1 fuego azul, 2 alma condenada, 3 escarcha, 4 vacío. Cambian la paleta y algunos detalles.
FIRE, SOUL, FROST, ABYSS = 1, 2, 3, 4
SKIN_NAMES = ('', '_fire', '_soul', '_frost', '_void')
SKIN = 0
PALETTES = (
    (STOPS, TEAL),
    ([(0.00, (4, 6, 34)), (0.14, (10, 16, 76)), (0.28, (14, 36, 134)), (0.42, (18, 72, 200)),
      (0.56, (22, 124, 240)), (0.70, (40, 178, 255)), (0.82, (104, 224, 255)), (0.92, (186, 248, 255)),
      (1.00, (246, 255, 255))],
     [(30, 8, 76), (88, 36, 196), (186, 116, 255), (244, 228, 255)]),
    ([(0.00, (3, 9, 7)), (0.14, (6, 22, 16)), (0.28, (12, 42, 29)), (0.42, (21, 70, 46)),
      (0.56, (36, 106, 66)), (0.70, (58, 148, 88)), (0.82, (98, 198, 118)), (0.92, (156, 240, 152)),
      (1.00, (224, 255, 210))],
     [(2, 8, 5), (12, 44, 28), (96, 222, 118), (214, 255, 196)]),
    ([(0.00, (14, 28, 60)), (0.14, (28, 54, 98)), (0.28, (46, 86, 136)), (0.42, (74, 124, 172)),
      (0.56, (110, 166, 204)), (0.70, (150, 204, 230)), (0.82, (190, 230, 244)), (0.92, (224, 246, 253)),
      (1.00, (255, 255, 255))],
     [(16, 44, 88), (48, 110, 170), (120, 220, 255), (240, 254, 255)]),
    ([(0.00, (4, 1, 10)), (0.14, (12, 4, 28)), (0.28, (26, 9, 52)), (0.42, (46, 14, 84)),
      (0.56, (76, 24, 124)), (0.70, (118, 36, 168)), (0.82, (172, 62, 210)), (0.92, (224, 128, 244)),
      (1.00, (252, 222, 255))],
     [(2, 0, 6), (92, 24, 140), (214, 84, 240), (255, 214, 255)]),
)


def use_skin(n):
    global SKIN, STOPS, TEAL
    SKIN = n
    STOPS, TEAL = PALETTES[n]


def heat(t):
    t = max(0.0, min(1.0, t))
    for (a, ca), (b, cb) in zip(STOPS, STOPS[1:]):
        if t <= b:
            k = (t - a) / (b - a)
            return tuple(int(x + (y - x) * k) for x, y in zip(ca, cb))
    return STOPS[-1][1]


def noise(*n):
    """Ruido fijo entre 0 y 1 (la textura sale siempre igual)."""
    h = 2166136261
    for v in n:
        h = ((h ^ (int(v) & 0xffffffff)) * 16777619) & 0xffffffff
    return (h % 1000) / 999


# ---------------------------------------------------------------- piezas

class Cube:
    def __init__(self, x, y, z, w, h, d, paint, key=None, mirror=False):
        self.o = (x, y, z)
        self.s = (w, h, d)
        self.paint = paint
        self.key = key
        self.mirror = mirror
        self.uv = None


class Part:
    def __init__(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), cubes=None):
        self.name = name
        self.pivot = pivot
        self.rot = rot
        self.cubes = cubes or []
        self.children = []

    def add(self, *parts):
        self.children.extend(parts)
        return parts[0]

    def walk(self):
        yield self
        for c in self.children:
            yield from c.walk()


def mirrored(part, rename):
    """Copia especular (lado derecho) de una pieza del lado izquierdo; comparte textura con ella."""
    p = Part(rename(part.name), (-part.pivot[0], part.pivot[1], part.pivot[2]),
             (part.rot[0], -part.rot[1], -part.rot[2]))
    for c in part.cubes:
        m = Cube(-(c.o[0] + c.s[0]), c.o[1], c.o[2], *c.s, c.paint, c.key, True)
        m.source = c
        p.cubes.append(m)
    p.children = [mirrored(ch, rename) for ch in part.children]
    return p


# ---------------------------------------------------------------- pintura
# Cada pintor recibe (cara, i, j, fw, fh, punto) y devuelve color o None. «punto» es la posición del texel en la pieza.
# cara: top (visualmente arriba), bottom, west (-x), east (+x), front (-z), back (+z).

def scales(u, v, t, w=5, h=5):
    """Plumas imbricadas: u cruza la fila, v crece hacia la punta de la pluma."""
    row = int(math.floor(v / h))
    cu = (u + (w / 2 if row % 2 else 0))
    col = int(math.floor(cu / w))
    fu = cu - col * w          # 0..w
    fv = v - row * h           # 0..h (h = punta)
    tip = h - 1.2 - abs(fu - w / 2) * 0.55
    if fv > tip + 0.6:         # asoma la pluma de la fila siguiente, en sombra
        t -= 0.15
    elif fv > tip - 0.6:
        t += 0.17              # filo encendido
    elif abs(fu - w / 2) < 0.6:
        t += 0.07              # raquis
    else:
        t -= 0.02 + 0.025 * fv / h
    t += (noise(row, col) - 0.5) * 0.07
    return heat(t)


def surface_uv(face, pt):
    x, y, z = pt
    if face in ('top', 'bottom'):
        return x + 40, z + 80
    if face in ('west', 'east'):
        return y + 40, z + 80
    return x + 40, y + 80


def body_paint(base_top=0.26, base_bottom=0.72, scale=5, tufts=False):
    def paint(face, i, j, fw, fh, pt):
        u, v = surface_uv(face, pt)
        if tufts and face in ('west', 'east', 'front', 'back') and j >= fh - 3:
            if (i * 7 + 3) % 5 < j - (fh - 3):
                return None
        if face == 'top':
            t = base_top + (0.14 if abs(pt[0]) < 1.6 else 0)
        elif face == 'bottom':
            t = base_bottom
        else:
            k = j / max(1, fh - 1)
            t = base_top + (base_bottom - base_top) * k ** 1.25
        return scales(u, v, t, scale, scale)
    paint.kind = 'body'
    return paint


def chest_paint(face, i, j, fw, fh, pt):
    u, v = surface_uv(face, pt)
    if face in ('front', 'west', 'east') and j >= fh - 3 and (i * 5 + 1) % 4 < j - (fh - 3):
        return None
    k = j / max(1, fh - 1)
    centre = 1 - abs(pt[0]) / 9
    if face == 'front':
        return scales(u, v, 0.52 + 0.2 * centre + 0.14 * k, 6, 6)
    if face == 'bottom':
        return scales(u, v, 0.76, 6, 6)
    if face == 'top':
        return scales(u, v, 0.34, 5, 5)
    return scales(u, v, 0.32 + 0.36 * k, 5, 5)


def neck_paint(low, high):
    def paint(face, i, j, fw, fh, pt):
        u, v = surface_uv(face, pt)
        k = j / max(1, fh - 1)
        if face == 'front':
            t = high - 0.06 * k + (0.08 if abs(pt[0]) < 2 else 0)
        elif face == 'back':
            t = low - 0.05 * k
        else:
            a = i / max(1, fw - 1)
            front = a if face == 'west' else 1 - a
            t = low + (high - low) * front
        return scales(u, -v if face in ('top', 'bottom') else v, t, 4, 4)
    paint.kind = 'neck'
    return paint


def flame_feather(t, s, base, tip, seed=0, round_tip=False, ragged=True):
    """Silueta de pluma: t de la raíz (0) a la punta (1), s de borde a borde (-1..1)."""
    if round_tip:
        half = 1.0 if t < 0.82 else math.sqrt(max(0, 1 - ((t - 0.82) / 0.18) ** 2))
    else:
        half = 1.0 if t < 0.66 else max(0.0, 1 - (t - 0.66) / 0.34) ** 0.75
    half *= min(1.0, 0.55 + t * 2.2)
    a = abs(s)
    if a > half + 0.02:
        return None
    if ragged and a > half - 0.28 and noise(seed, int(t * 17), 1 if s > 0 else 0) < 0.28 and t > 0.3:
        return None
    k = base + (tip - base) * t ** 1.5
    if a < 0.13 and t < 0.9:
        k += 0.2                                   # raquis
    elif (int(t * 22 + a * 3) % 3) == 0:
        k += 0.08                                  # barbas
    else:
        k -= 0.03
    if a > half - 0.3:
        k -= 0.1
    return heat(k)


def vane(axis, base, tip, seed=0, round_tip=False, eye=False, ragged=True, sign=1):
    """Pintor de una pluma plana. axis: eje largo ('z' hacia atrás, 'x' hacia la punta del ala)."""
    def paint(face, i, j, fw, fh, pt, box=None):
        if face not in ('top', 'west'):
            return None
        o, s = box
        if axis == 'z':
            t = (pt[2] - o[2]) / s[2]
            cross = ((pt[0] - o[0]) / s[0] if s[0] else (pt[1] - o[1]) / s[1]) * 2 - 1
        else:
            t = (pt[0] - o[0]) / s[0]
            if sign < 0:
                t = 1 - t
            cross = (pt[2] - o[2]) / s[2] * 2 - 1
        c = flame_feather(t, cross, base, tip, seed, round_tip, ragged)
        if c and eye and SKIN in TAIL_MARKS:
            return TAIL_MARKS[SKIN](t, cross) or c
        if c and eye:
            # Ojo de pavo real: oro, azul profundo y corazón turquesa.
            r = math.hypot(cross * 1.05, (t - 0.66) * 3.6)
            if r < 0.22:
                return TEAL[3]
            if r < 0.42:
                return TEAL[2]
            if r < 0.60:
                return TEAL[1]
            if r < 0.72:
                return TEAL[0]
            if r < 0.86:
                return heat(0.95)
        return c
    def along(pt, o, s):
        if axis == 'z':
            return (pt[2] - o[2]) / s[2]
        t = (pt[0] - o[0]) / s[0]
        return 1 - t if sign < 0 else t
    paint.wants_box = True
    paint.along = along
    paint.kind = 'feather'
    return paint


def chord(width, base, tip, count_w=4, seed=0, fringe=0.45):
    """Fila de plumas de un tramo de ala: cuelgan hacia atrás (+z) desde el borde de ataque."""
    def paint(face, i, j, fw, fh, pt, box=None):
        if face != 'top':
            return None
        o, s = box
        t = (pt[2] - o[2]) / s[2]
        x = pt[0] - o[0]
        n = int(x // count_w)
        cross = (x - n * count_w) / count_w * 2 - 1
        length = 1 - fringe * 0.35 * noise(seed, n)
        if t > length:
            return None
        lt = t / length
        if lt > 1 - fringe and abs(cross) > 1 - (lt - (1 - fringe)) / fringe * 0.85:
            return None
        k = base + (tip - base) * lt ** 1.6 + (0.05 if n % 2 else -0.03)
        if abs(cross) < 0.3 and lt > 0.2:
            k += 0.14
        elif abs(cross) > 0.7 and lt > 0.2:
            k -= 0.13
        return heat(k)
    paint.wants_box = True
    paint.along = lambda pt, o, s: (pt[2] - o[2]) / s[2]
    paint.kind = 'feather'
    return paint


def bone_paint(base):
    def paint(face, i, j, fw, fh, pt):
        u, v = surface_uv(face, pt)
        return scales(u, v, base + (0.1 if face == 'front' else 0), 4, 4)
    paint.kind = 'bone'
    return paint


def beak_paint(face, i, j, fw, fh, pt):
    if face == 'top':
        return (255, 226, 112) if abs(pt[0]) < 1 else (240, 186, 58)
    if face in ('west', 'east'):
        k = j / max(1, fh - 1)
        if j == 0:
            return (255, 214, 84)
        if j == 2 and pt[2] < -9 and pt[2] > -12:
            return (96, 40, 20)                    # narina
        return (int(238 - 90 * k), int(166 - 100 * k), int(48 - 26 * k))
    if face == 'bottom':
        return (104, 40, 20)
    return (214, 148, 40)


def hook_paint(face, i, j, fw, fh, pt):
    return (92, 44, 20) if j > 1 or face == 'bottom' else (170, 104, 34)


def jaw_paint(face, i, j, fw, fh, pt):
    if face == 'top':
        return (176, 30, 24)
    return (200, 128, 36) if j == 0 else (150, 88, 30)


def head_paint(face, i, j, fw, fh, pt):
    x, y, z = pt
    if face in ('west', 'east'):
        # Antifaz oscuro, ojo blanco-oro rasgado y ceja de llama.
        ex, ey = z + 3.0, y + 3.5
        if abs(ey) < 1.1 and -1.6 < ex < 1.6:
            if -0.6 <= ex < 0.6:
                return (20, 2, 6)
            return (255, 250, 210)
        if abs(ey - 0.2 * ex) < 2.3 and -3.5 < ex < 5.5:
            return heat(0.06)
        if y < -5.2:
            return heat(0.86 - (z + 7) * 0.035)
        if y > -1.2 and z < 0:
            return heat(0.78)
    if face == 'top':
        return heat(0.9 - (z + 7) * 0.06 if abs(x) < 1.6 else 0.34)
    return scales(*surface_uv(face, pt), 0.34 if face != 'bottom' else 0.6, 4, 4)


def brow_paint(face, i, j, fw, fh, pt):
    return heat(0.9 if face == 'top' and i % 2 == 0 else 0.76 if face == 'top' else 0.62)


def shade(col, k):
    return tuple(max(0, min(255, int(q * k))) for q in col)


def leg_paint(face, i, j, fw, fh, pt):
    """Tarso de ave: placas anchas por delante, escamas pequeñas a los lados y sombra hacia el pie."""
    if face == 'top':
        return (196, 112, 30)
    if face == 'bottom':
        return (120, 62, 20)
    if face == 'front':
        col = ((255, 214, 92), (236, 166, 44), (146, 78, 24))[j % 3]
        if i in (0, fw - 1):
            col = shade(col, 0.82)
    else:
        row = j // 2
        col = (232, 160, 42) if j % 2 == 0 else (196, 122, 32)
        if (i + row) % 2 == 0 and j % 2 == 1:
            col = (132, 70, 22)                    # juntas entre escamas
        elif (i + row) % 2 == 1 and j % 2 == 0:
            col = (250, 188, 60)
        if face == 'back':
            col = shade(col, 0.8)
    # Arriba se tiñe del rojo del plumaje; abajo se oscurece.
    if j < 3:
        k = (3 - j) / 4
        col = tuple(int(q * (1 - k) + r * k) for q, r in zip(col, (214, 62, 16)))
    return shade(col, 1.04 - 0.2 * max(0, j - 6) / 5)


def foot_paint(face, i, j, fw, fh, pt):
    if face == 'bottom':
        return (132, 70, 24)
    if face == 'top':
        return (250, 190, 62) if (i + j) % 2 else (218, 146, 40)
    return (226, 156, 42) if j == 0 else (158, 90, 28)


def toe_paint(face, i, j, fw, fh, pt):
    """Dedo en tres falanges: placas claras arriba, arrugas en las articulaciones y yemas oscuras debajo."""
    joint = int(math.floor(pt[2])) % 3 == 0
    if face == 'bottom':
        return (108, 56, 22) if joint else (160, 92, 34)
    if face == 'top':
        if joint:
            return (150, 80, 24)
        return (255, 208, 82) if int(math.floor(pt[2])) % 3 == 2 else (232, 164, 44)
    col = (224, 154, 40) if j == 0 else (172, 102, 30)
    return shade(col, 0.75) if joint else col


def claw_paint(face, i, j, fw, fh, pt):
    """Garra negra con un brillo en el lomo y la raíz rojiza."""
    if face == 'top':
        return (132, 92, 74) if int(math.floor(pt[2])) % 2 == 0 else (58, 30, 24)
    return (86, 44, 28) if j == 0 else (30, 14, 12)


def fringe_paint(face, i, j, fw, fh, pt, box=None):
    """Plumas que cuelgan del muslo sobre el tarso, en puntas desiguales."""
    if face != 'west':
        return None
    length = 1 + (i * 7 + 3) % fh                  # largo distinto en cada columna
    length = max(2, min(fh, length if i % 2 else fh - (i % 3)))
    if j >= length:
        return None
    return heat(0.34 + 0.5 * j / max(1, fh - 1) + (0.06 if i % 2 else -0.04))


fringe_paint.wants_box = True


# ---------------------------------------------------------------- aspectos


def kind(paint, name):
    paint.kind = name
    return paint


chest_paint.kind = 'chest'
head_paint.kind = 'head'
beak_paint.kind = hook_paint.kind = 'beak'
jaw_paint.kind = 'jaw'
leg_paint.kind = foot_paint.kind = toe_paint.kind = claw_paint.kind = fringe_paint.kind = 'leg'
brow_paint.kind = 'brow'

BONE = (146, 176, 130)
VOID = (3, 10, 7)


def mix(a, b, k):
    k = max(0.0, min(1.0, k))
    return tuple(int(x + (y - x) * k) for x, y in zip(a, b))


def ramp(stops, t):
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        if t <= b:
            return mix(ca, cb, (t - a) / (b - a))
    return stops[-1][1]


def lum(col):
    return (0.3 * col[0] + 0.59 * col[1] + 0.11 * col[2]) / 255


def smooth(x, y, z):
    """Ruido suave en tres dimensiones, entre 0 y 1."""
    ix, iy, iz = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = x - ix, y - iy, z - iz
    total = 0.0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (fx if dx else 1 - fx) * (fy if dy else 1 - fy) * (fz if dz else 1 - fz)
                total += w * noise(ix + dx + 101, iy + dy + 101, iz + dz + 101)
    return total


def ghost_face(t, cross):
    """En los «ojos» de la cola del alma condenada: una cara que grita."""
    u, v = cross, (t - 0.65) * 4.2
    d = (u / 0.66) ** 2 + (v / 0.86) ** 2
    if d > 1.55:
        return None
    if d > 1.0:
        return TEAL[0]
    if ((abs(u) - 0.27) / 0.18) ** 2 + ((v + 0.22) / 0.2) ** 2 < 1:
        return TEAL[0]
    if (u / 0.17) ** 2 + ((v - 0.37) / 0.3) ** 2 < 1:
        return TEAL[0]
    return TEAL[3] if d < 0.45 else TEAL[2]


# Del azul noche de la base al blanco de las puntas.
BLAZE = [(0.0, (6, 8, 48)), (0.3, (12, 34, 140)), (0.52, (18, 92, 232)), (0.7, (34, 172, 255)),
         (0.85, (122, 232, 255)), (1.0, (240, 255, 255))]


def tongue(a, seed=0):
    """Lenguas de fuego: dientes afilados de alto variable (0 en el valle, 1 en la punta)."""
    cell = math.floor(a)
    tall = 0.55 + 0.45 * noise(cell, seed, 41)
    return tall * (1 - abs((a - cell) - 0.5) * 2) ** 1.6


def fire_pixel(c, face, i, j, fw, fh, pt, col, part):
    """Fuego azul: llamas dibujadas, que suben por el cuerpo y salen por la punta de cada pluma."""
    x, y, z = pt
    if part == 'leg':
        return ramp([(0, (4, 6, 26)), (0.4, (14, 26, 82)), (0.65, (30, 76, 170)), (1, (150, 224, 255))], lum(col)), 0
    if part in ('beak', 'jaw'):
        return ramp([(0, (6, 8, 30)), (0.4, (30, 46, 110)), (0.68, (96, 150, 224)), (1, (226, 248, 255))], lum(col)), 0
    if part == 'head' and col == (255, 250, 210):
        return (255, 255, 255), 1.0
    if part == 'head' and col == (20, 2, 6):
        return (48, 22, 150), 0
    if col in TEAL:
        return col, 1.0 if col in TEAL[2:] else 0
    detail = (lum(col) - 0.45) * 0.2            # conserva raquis, barbas y filos
    if part == 'feather':
        t = c.paint.along(pt, c.o, c.s)
        across = (x + y if c.s[2] >= c.s[0] else z)
        v = t * 0.82 + tongue(across * 0.42 + smooth(x * 0.3, y * 0.3, z * 0.3), int(c.o[0] + c.s[2])) * 0.42 * t
        v += (smooth(x * 0.7, y * 0.7, z * 0.14) - 0.5) * 0.35 + detail
    elif face == 'top':
        v = 0.2 + tongue(x * 0.3 + smooth(x * 0.2, 3, z * 0.2) * 1.5, 7) * 0.3 + detail
        v += (smooth(x * 0.6, y, z * 0.12) - 0.5) * 0.4
    else:
        # Las llamas nacen en la panza, brillantes, y suben hacia el lomo oscuro.
        k = 1.0 if face == 'bottom' else (j + 0.5) / fh
        lick = tongue((z if face in ('west', 'east') else x) * 0.34 + smooth(x * 0.2, y * 0.2, z * 0.2), 3)
        v = 0.22 + k * 0.42 + max(0.0, lick - (1 - k)) * 0.75 + detail
        if part == 'chest' and face == 'front':
            heart = math.hypot(x / 4.5, (y - 1.5) / 6.0)
            v = max(v, 1.12 - heart * 0.55 + lick * 0.12)
    col = ramp(BLAZE, max(0.0, min(1.0, v)))
    return col, (0.5 if v > 0.86 else 0.3 if v > 0.7 else 0)


def bone(k):
    return mix((58, 88, 62), (182, 206, 158), k)


def soul_pixel(c, face, i, j, fw, fh, pt, col, part):
    """Alma condenada: calavera, huesos a la vista, plumas rotas y patas negras."""
    x, y, z = pt
    if part in ('leg', 'thigh'):
        dark = ramp([(0, (1, 2, 2)), (0.45, (8, 11, 9)), (0.7, (17, 23, 20)), (1, (52, 70, 58))], lum(col))
        # El muslo se funde con el verde del cuerpo.
        if part == 'thigh' and y < 0:
            dark = mix(dark, col, -y / 4)
        return dark, 0
    if part == 'beak':
        return ramp([(0, (6, 9, 6)), (0.4, (44, 54, 38)), (0.68, (118, 138, 96)), (1, (204, 220, 168))], lum(col)), 0
    if part == 'jaw':
        if face in ('west', 'east') and j == 0:
            return ((214, 232, 184) if i % 2 == 0 else VOID), 0
        return ramp([(0, VOID), (1, (104, 126, 90))], lum(col)), 0
    if part == 'brow':
        return bone(0.9 if face == 'top' else 0.62 - (i % 3 == 0) * 0.35), 0
    if part == 'head':
        # Calavera con la cuenca hueca y una pupila encendida.
        if face in ('west', 'east'):
            ez, ey = z + 3.0, y + 3.2
            d = (ez / 3.0) ** 2 + (ey / 2.7) ** 2
            if d < 1:
                if abs(ez) < 1.0 and abs(ey) < 1.0:
                    return (210, 255, 130), 1.0
                if abs(ez) < 1.9 and abs(ey) < 1.9:
                    return (20, 70, 30), 0.3
                return (0, 2, 1), 0
            if abs(ez + 0.5) < 0.6 and 0 < ey < 4.2:
                return (96, 232, 112), 0.7          # lágrima
            if d < 1.45:
                return (24, 42, 28), 0
        if face == 'top' and y < -7 and z > -2:
            return mix(col, VOID, 0.4), 0
        if face == 'front' and y < -5.5 and 1 < abs(x) < 4.5 and y > -7:
            return (90, 220, 100), 0.8               # ojos vistos de frente
        if face == 'front' and y < -4.5 and 0.6 < abs(x) < 4.6:
            return VOID, 0
        k = 0.82 - max(0.0, z + 1) * 0.09 + (noise(i, j, 7) - 0.5) * 0.22
        if abs(smooth(x * 0.5 + 9, y * 0.5, z * 0.5) - 0.5) < 0.03:
            return (26, 48, 32), 0                   # fisuras
        return bone(k), 0
    if part == 'bone':
        # El esqueleto del ala: huesos pálidos con sus coyunturas.
        if int(math.floor(x)) % 7 in (0, 6):
            return bone(1.0), 0
        return bone(0.62 + (noise(i, j, 13) - 0.5) * 0.3), 0
    if part == 'feather':
        if col in TEAL:
            return col, 1.0 if col in TEAL[2:] else 0
        t = c.paint.along(pt, c.o, c.s)
        h = smooth(x * 0.5 + c.o[0], y * 0.5, z * 0.3)
        hole = 0.75 - 0.2 * t
        if t > 0.28 and h > hole:
            return None, 0                          # jirón
        if t > 0.45 and h > hole - 0.018:
            return (84, 190, 104), 0.45             # borde que aún arde
        dark = mix(col, VOID, 0.62 - 0.5 * smooth(x * 0.25, y * 0.25, z * 0.1))
        if t > 0.86:
            dark = mix(dark, (110, 214, 130), (t - 0.86) * 4)
        return dark, 0.3 if t > 0.93 else 0
    if face == 'front' and (part == 'chest' or (part == 'neck' and c.s[0] == 11)):
        # La caja torácica abierta, con el alma ardiendo dentro. El arranque del cuello tapa parte del pecho,
        # así que se pinta en los dos.
        h = y - (0.5 if part == 'chest' else -2.5)
        core = (x / 2.0) ** 2 + (h / 2.4) ** 2
        if core < 1:
            return ramp([(0, (240, 255, 214)), (0.45, (150, 255, 140)), (1, (34, 150, 70))], core), 1.0
        if abs(x) < 5.2 and -5.5 < h < 5.5:
            if abs(x) < 0.6:
                return bone(0.95), 0                 # esternón
            if (h - abs(x) * 0.45) % 3.0 < 1.0:
                return bone(1.05 - abs(x) / 8), 0    # costillas
            return mix((22, 96, 46), (0, 3, 2), core / 3), 0.35 if core < 2.4 else 0
        if abs(x) >= 5.2:
            return mix(col, VOID, 0.6), 0
    if part == 'body' and face in ('west', 'east') and -12 < z < 1 and -5.5 < y < 5:
        # Costillar: costillas curvas y, entre ellas, el resplandor de dentro.
        if (z + (y * y) * 0.09) % 3.6 < 1.3:
            return bone(0.75 - (y + 5) / 22), 0
        deep = math.hypot((z + 6) / 6, y / 5)
        return mix((30, 128, 62), VOID, deep), 0.35 if deep < 0.7 else 0
    if part in ('body', 'neck') and face in ('top', 'back') and abs(x) < 1.6 and (z if face == 'top' else y) % 3 < 1.8:
        return bone(0.8 - abs(x) / 4), 0             # vértebras
    crack = smooth(x * 0.22 + 17, y * 0.22, z * 0.22)
    if abs(crack - 0.5) < 0.011:
        return (156, 250, 156), 0.8
    return mix(col, VOID, 0.62 - 0.55 * smooth(x * 0.25, y * 0.25, z * 0.18)), 0


def flake_mark(t, cross):
    """En los «ojos» de la cola de escarcha: un copo de nieve sobre hielo oscuro."""
    u, v = cross, (t - 0.65) * 3.6
    r = math.hypot(u, v)
    if r > 1.22:
        return None
    if r > 1.04:
        return TEAL[1]
    turn = (math.atan2(v, u) - math.pi / 2 + math.pi / 6) % (math.pi / 3) - math.pi / 6
    if r < 0.24:
        return TEAL[2]
    if r < 0.96 and r * abs(math.sin(turn)) < 0.13:
        return TEAL[3]
    if 0.55 < r < 0.74 and r * abs(math.sin(turn)) < 0.32:
        return TEAL[2]                               # ramitas
    return TEAL[0]


def eclipse_mark(t, cross):
    """En los «ojos» de la cola del vacío: un agujero negro con su corona y su disco."""
    u, v = cross, (t - 0.65) * 4.0
    r = math.hypot(u * 1.05, v)
    if r < 0.56:
        return TEAL[0]
    if r < 0.74:
        return TEAL[3]
    if abs(v - u * 0.35) < 0.16 and r < 1.35:
        return TEAL[2]
    if r < 0.9:
        return TEAL[2]
    if r < 1.1:
        return TEAL[1]
    return None


TAIL_MARKS = {SOUL: ghost_face, FROST: flake_mark, ABYSS: eclipse_mark}


def facets(x, y, z, size):
    """Cristales: tono de la cara del cristal más cercano (0 a 1) y distancia a su arista."""
    x, y, z = x / size, y / size, z / size
    ix, iy, iz = math.floor(x), math.floor(y), math.floor(z)
    best, second, tone = 9.0, 9.0, 0.0
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            for dz in (-1, 0, 1):
                a, b, c = ix + dx, iy + dy, iz + dz
                d = math.dist((x, y, z), (a + noise(a, b, c, 1), b + noise(a, b, c, 2), c + noise(a, b, c, 3)))
                if d < best:
                    best, second, tone = d, best, noise(a, b, c, 4)
                elif d < second:
                    second = d
    return tone, second - best


FROSTY = [(0.0, (14, 28, 60)), (0.25, (36, 72, 122)), (0.45, (76, 130, 180)), (0.62, (128, 186, 220)),
          (0.78, (180, 224, 242)), (0.9, (220, 244, 253)), (1.0, (255, 255, 255))]
SNOWFLAKE = (
    '....#....',
    '..#.#.#..',
    '.#.###.#.',
    '..#.#.#..',
    '###.o.###',
    '..#.#.#..',
    '.#.###.#.',
    '..#.#.#..',
    '....#....',
)


def emblem(c, face, part, x, y):
    """El pecho (y el arranque del cuello, que lo tapa en parte): coordenadas centradas para un dibujo, o None."""
    if face != 'front' or not (part == 'chest' or (part == 'neck' and c.s[0] == 11)):
        return None
    return x, y - (0.5 if part == 'chest' else -2.5)


def frost_pixel(c, face, i, j, fw, fh, pt, col, part):
    """Escarcha: cristales de hielo, nieve en el lomo, carámbanos y un copo en el pecho."""
    x, y, z = pt
    if col in TEAL:
        return col, 0.9 if col in TEAL[2:] else 0
    seed = int(c.o[0] * 3 + c.o[2] * 5 + c.s[2])
    tone, edge = facets(x + c.o[0], y, z * 0.55, 3.2)
    detail = (lum(col) - 0.5) * 0.3
    if part in ('leg', 'thigh'):
        v = 0.04 + lum(col) * 0.75 + (tone - 0.5) * 0.14
        out = ramp(FROSTY, max(0.0, min(1.0, v)))
        if part == 'thigh' and y < 0:
            out = mix(out, ramp(FROSTY, 0.55), -y / 4)
        return out, 0
    if part in ('beak', 'jaw'):
        if part == 'jaw' and face in ('west', 'east') and j == 0:
            return ((255, 255, 255) if i % 2 == 0 else (30, 64, 108)), 0
        return ramp(FROSTY, max(0.0, min(1.0, 0.05 + lum(col) * 0.95 + (0.12 if face == 'top' else 0)))), 0
    if part == 'brow':
        return ((255, 255, 255) if face == 'top' else ramp(FROSTY, 0.78 - (i % 3 == 0) * 0.2)), 0
    if part == 'head':
        if face in ('west', 'east'):
            ez, ey = z + 3.0, y + 3.4
            if abs(ey) < 1.1 and abs(ez) < 1.6:
                return ((255, 255, 255) if abs(ez) < 0.6 else (64, 208, 255)), 1.0
            if (ez / 2.9) ** 2 + (ey / 2.3) ** 2 < 1:
                return (20, 46, 92), 0
        if face == 'front' and -5.5 < y < -3.2 and 1 < abs(x) < 4.5:
            return (96, 220, 255), 0.9
        v = 0.86 - max(0.0, z + 1) * 0.05 + (tone - 0.5) * 0.2 + (0.1 if edge < 0.13 else 0)
    elif part == 'feather':
        t = c.paint.along(pt, c.o, c.s)
        across = x + y if c.s[2] >= c.s[0] else z
        if t > 0.7 and (t - 0.7) / 0.3 > 0.3 + tongue(across * 0.5, seed):
            return None, 0                          # punta en carámbano
        v = 0.24 + t * 0.56 + (tone - 0.5) * 0.32 + detail
        v += 0.22 if edge < 0.1 else 0
    else:
        spot = emblem(c, face, part, x, y)
        if spot:
            u, h = math.floor(spot[0] + 0.5), math.floor(spot[1] + 0.5)
            if abs(u) <= 4 and abs(h) <= 4:
                k = SNOWFLAKE[h + 4][u + 4]
                if k == '#':
                    return (236, 255, 255), 0.8
                if k == 'o':
                    return (64, 208, 255), 1.0
            if abs(u) <= 5 and abs(h) <= 5:
                return ramp(FROSTY, 0.2 + tone * 0.14), 0
        if face == 'top':
            v = 0.9 + (tone - 0.5) * 0.16 + (noise(i, j, 33) - 0.5) * 0.1
        else:
            k = 1.0 if face == 'bottom' else (j + 0.5) / fh
            v = 0.66 - k * 0.3 + (tone - 0.5) * 0.36 + detail + (0.2 if edge < 0.13 else 0)
            # Nieve acumulada arriba, que cuelga en carámbanos.
            along = z if face in ('west', 'east') else x
            drip = tongue(along * 0.5 + noise(seed, 8), 9)
            if face != 'bottom' and j < 1 + drip * fh * 0.55:
                v = 0.95 + (noise(i, j, 3) - 0.5) * 0.1
    if noise(int(x * 2), int(y * 2), int(z * 2), seed, 71) > 0.978:
        return (255, 255, 255), 0.8                  # destello
    return ramp(FROSTY, max(0.0, min(1.0, v))), (0.15 if v > 0.93 else 0)


NEBULA = [(0.0, (6, 2, 14)), (0.3, (18, 6, 40)), (0.5, (50, 14, 92)), (0.68, (108, 30, 158)),
          (0.84, (196, 70, 222)), (1.0, (252, 208, 255))]
ENDSTONE = (222, 224, 160)


def void_pixel(c, face, i, j, fw, fh, pt, col, part):
    """Vacío del End: noche casi negra con nebulosas y estrellas, ojos de enderman y un remolino en el pecho."""
    x, y, z = pt
    if col in TEAL:
        return col, 0.9 if col in TEAL[2:] else 0
    seed = int(c.o[0] * 3 + c.o[2] * 5 + c.s[2])
    cloud = smooth(x * 0.2 + 31 + c.o[0] * 0.1, y * 0.2, z * 0.11)
    blue = smooth(x * 0.16, y * 0.16 + 50, z * 0.14)
    if part in ('leg', 'thigh'):
        if lum(col) > 0.72:
            return ENDSTONE, 0                       # garras
        if abs(smooth(x * 0.9 + 5, y * 0.5, z * 0.9) - 0.5) < 0.035:
            return (176, 64, 226), 0.8               # grietas
        return ramp([(0, (2, 0, 4)), (0.6, (18, 10, 28)), (1, (58, 38, 82))], lum(col)), 0
    if part in ('beak', 'jaw'):
        if part == 'jaw' and face in ('west', 'east') and j == 0:
            return (ENDSTONE if i % 2 == 0 else (2, 0, 4)), 0
        return ramp([(0, (4, 1, 8)), (0.5, (30, 14, 52)), (0.78, (86, 46, 130)), (1, (188, 140, 236))], lum(col)), 0
    if part == 'brow':
        return ((188, 90, 232), 0.6) if face == 'top' else ((26, 10, 44), 0)
    if part == 'head':
        if face in ('west', 'east'):
            ez, ey = z + 3.0, y + 3.4
            if abs(ey) < 0.8 and abs(ez) < 2.6:
                return ((252, 214, 255) if abs(ez) < 0.9 else (224, 110, 250)), 1.0
            if abs(ey) < 1.9 and abs(ez) < 3.6:
                return (2, 0, 4), 0
        if face == 'front' and -5.2 < y < -3.6 and 0.8 < abs(x) < 4.6:
            return (224, 110, 250), 1.0
        v = 0.14 + max(0.0, cloud - 0.5) * 0.8 + (noise(i, j, 7) - 0.5) * 0.08
        return ramp(NEBULA, max(0.0, min(1.0, v))), 0
    if part == 'bone':
        if int(math.floor(x)) % 7 == 0:
            return (206, 108, 240), 0.8
        return ramp(NEBULA, 0.14 + noise(i, j, 13) * 0.14), 0
    spot = emblem(c, face, part, x, y)
    if spot:
        r = math.hypot(*spot) / 5.4
        if r < 1:
            if r < 0.2:
                return (0, 0, 0), 0
            if r < 0.37:
                return (255, 220, 255), 1.0
            arm = math.sin(math.atan2(spot[1], spot[0]) * 3 + r * 8)
            if arm > 0.2:
                return ramp(NEBULA, 0.98 - r * 0.32), 0.7
            return ramp(NEBULA, 0.3 - r * 0.2), 0
    detail = max(0.0, lum(col) - 0.55) * 0.35
    if part == 'feather':
        t = c.paint.along(pt, c.o, c.s)
        v = 0.1 + t * 0.36 + (cloud - 0.4) * 0.95 + detail
        if t > 0.86:
            v += (t - 0.86) * 4.6                    # filo encendido
        glow = 0.6 if t > 0.92 else 0
    else:
        v = 0.13 + max(0.0, cloud - 0.34) * 1.7 + detail
        glow = 0
    out = ramp(NEBULA, max(0.0, min(1.0, v)))
    if blue > 0.5 and glow == 0:
        out = mix(out, (24, 74, 172), (blue - 0.5) * 3.2)
    star = noise(int(x * 2), int(y * 2), int(z * 2), seed, 97)
    if star > 0.992:
        return (255, 255, 255), 1.0
    if star > 0.977:
        return ((150, 214, 255) if star > 0.984 else (236, 160, 255)), 0.7
    return out, glow


HOT = {FIRE: [(30, 70, 210), (50, 160, 255), (200, 250, 255)],
       SOUL: [(30, 130, 60), (90, 220, 110), (214, 255, 180)],
       FROST: [(70, 130, 184), (150, 212, 242), (242, 255, 255)],
       ABYSS: [(74, 22, 132), (182, 62, 232), (250, 204, 255)]}
PAINTERS = {FIRE: fire_pixel, SOUL: soul_pixel, FROST: frost_pixel, ABYSS: void_pixel}


def skin_pixel(c, face, i, j, fw, fh, pt, col):
    part = getattr(c.paint, 'kind', 'ash')
    ember = col in EMBER
    hot = HOT[SKIN]
    if ember:
        return hot[EMBER.index(col)], 0.6
    if part == 'ash':
        return col, 0
    if part == 'lost':
        return ramp([(0, VOID), (0.3, hot[0]), (0.65, hot[1]), (1, hot[2])], lum(col)), 0.4
    return PAINTERS[SKIN](c, face, i, j, fw, fh, pt, col, part)


# ---------------------------------------------------------------- modelo

def plane(x, y, z, w, d, paint, key=None):
    return Cube(x, y, z, w, 0, d, paint, key)


def vplane(x, y, z, h, d, paint, key=None):
    return Cube(x, y, z, 0, h, d, paint, key)


def build():
    root = Part('root')
    # ---- cuerpo
    body = root.add(Part('body', (0, -2, 0), cubes=[
        Cube(-8, -8, -13, 16, 15, 14, body_paint(0.24, 0.68)),
        Cube(-7, -7, 1, 14, 13, 9, body_paint(0.22, 0.6)),
        Cube(-5, -6.5, 10, 10, 10, 9, body_paint(0.2, 0.54, 4, True)),
        Cube(-6, 5, -12, 12, 6, 13, body_paint(0.55, 0.8, 5, True)),
        Cube(-7, -7, -16, 14, 13, 4, chest_paint),
        # Crines a lo largo del lomo.
        vplane(0, -14, -11, 7, 14, vane('z', 0.3, 0.92, 3), 'mane_a'),
        vplane(0, -12.5, 0, 6, 13, vane('z', 0.26, 0.88, 4), 'mane_b'),
    ]))
    for s, n in ((1, 'shoulderL'), (-1, 'shoulderR')):
        body.add(Part(n, (s * 7.5, -7.5, -10), (-0.18, s * 0.28, s * 0.35), [
            plane(-3.5, 0, 0, 7, 17, vane('z', 0.3, 0.86, 160, round_tip=True), 'sh0'),
            plane(-2.5, -0.6, -1, 5, 11, vane('z', 0.22, 0.66, 161, round_tip=True), 'sh1'),
        ]))
    # ---- cuello y cabeza
    mane = vane('z', 0.42, 0.95, 7)
    neck1 = body.add(Part('neck1', (0, -3, -13), cubes=[
        Cube(-5.5, -10, -5, 11, 13, 10, neck_paint(0.26, 0.7)),
        vplane(0, -11, 3.5, 8, 12, mane, 'n1m'),
    ]))
    neck2 = neck1.add(Part('neck2', (0, -9, 0), cubes=[
        Cube(-4.5, -9, -4, 9, 11, 8, neck_paint(0.28, 0.73)),
        vplane(0, -10, 2.5, 8, 12, mane, 'n2m'),
    ]))
    neck3 = neck2.add(Part('neck3', (0, -8, 0), cubes=[
        Cube(-3.5, -8, -3.5, 7, 10, 7, neck_paint(0.3, 0.76)),
        vplane(0, -9, 2, 7, 11, mane, 'n3m'),
    ]))
    head = neck3.add(Part('head', (0, -7, 0), cubes=[
        Cube(-5, -8, -7, 10, 9, 11, head_paint),
        Cube(-5.5, -9, -7.5, 11, 2, 5, brow_paint),
        Cube(-2.5, -5, -15, 5, 4, 8, beak_paint),
        Cube(-1.5, -3.5, -17.5, 3, 5, 3, hook_paint),
    ]))
    head.add(Part('jaw', (0, -0.5, -6), cubes=[Cube(-2, 0, -7, 4, 2, 7, jaw_paint)]))
    for i, (px, py, rx, ry, length, h) in enumerate([
            (0, -9, 0.52, 0.0, 30, 7), (2.5, -8, 0.28, 0.22, 26, 6), (-2.5, -8, 0.28, -0.22, 26, 6),
            (4.5, -5.5, 0.02, 0.40, 20, 5), (-4.5, -5.5, 0.02, -0.40, 20, 5)]):
        head.add(Part('crest%d' % i, (px, py, -2), (rx, ry, 0), [
            vplane(0, -h / 2, 0, h, length, vane('z', 0.45, 1.0, 11 + i, ragged=False), 'crest%d' % min(i, 3)),
        ]))
    head.add(Part('cheekL', (5.1, -1, 0), (-0.1, 0.35, 0), [vplane(0, -2.5, 0, 5, 9, vane('z', 0.5, 0.95, 20), 'cheek')]))
    head.add(Part('cheekR', (-5.1, -1, 0), (-0.1, -0.35, 0), [vplane(0, -2.5, 0, 5, 9, vane('z', 0.5, 0.95, 20), 'cheek')]))

    # ---- ala abierta (izquierda): brazo, antebrazo y mano con primarias sueltas
    wing = Part('wingL', (7, -5, -7), cubes=[
        Cube(-1, -2, -4, 18, 4, 6, bone_paint(0.3)),
        plane(0, -0.2, -1, 18, 26, chord(26, 0.22, 0.88, 4, 31)),
        plane(0, -1.3, -3, 18, 16, chord(16, 0.18, 0.64, 4, 32)),
        plane(0, -2.2, -4.4, 18, 9, chord(9, 0.34, 0.55, 3, 33)),
    ])
    fore = wing.add(Part('fore', (16, 0, 0), cubes=[
        Cube(0, -1.5, -3.5, 22, 3, 5, bone_paint(0.34)),
        plane(0, -0.1, -1, 22, 29, chord(29, 0.24, 0.94, 4, 41)),
        plane(0, -1.0, -2.6, 22, 17, chord(17, 0.2, 0.7, 4, 42)),
        plane(0, -1.8, -3.8, 22, 9, chord(9, 0.36, 0.6, 3, 43)),
    ]))
    hand = fore.add(Part('hand', (21, 0, 0), cubes=[
        Cube(0, -1, -3, 14, 2, 4, bone_paint(0.38)),
        plane(0, -1.4, -3.4, 16, 12, chord(12, 0.24, 0.74, 3, 51)),
    ]))
    # Primarias: p0 apunta hacia atrás, p7 es la del borde de ataque, hacia fuera.
    for i in range(8):
        length = [27, 31, 35, 39, 42, 41, 36, 28][i]
        hand.add(Part('p%d' % i, (1.8 * i, 0.12 * (i - 4), -1.0), (0, -1.45 + i * 0.2, 0), [
            plane(0, 0, -3.5, length, 7, vane('x', 0.3, 1.02, 60 + i), 'prim%d' % i),
        ]))
    body.add(wing)
    body.add(mirrored(wing, lambda n: 'wingR' if n == 'wingL' else n))

    # ---- ala plegada contra el costado
    def side(x, y, z, h, d, p, key):
        return vplane(x, y, z, h, d, p, key)

    fold = Part('foldL', (0, 0, 0), cubes=[
        Cube(7, -8, -11, 3, 10, 13, bone_paint(0.28)),
        side(10.1, -7.5, -9, 13, 24, vane('z', 0.2, 0.7, 71, round_tip=True), 'f1'),
        side(10.5, -7, -10, 6, 17, vane('z', 0.56, 0.9, 76, round_tip=True), 'f0'),
        side(9.5, -5, -5, 11, 32, vane('z', 0.26, 0.9, 72), 'f2'),
    ])
    fold.add(Part('f_tip1', (8.9, -4, 12), (-0.1, 0.06, 0), [side(0, -3, 0, 6, 28, vane('z', 0.36, 1.0, 73), 'f3')]))
    fold.add(Part('f_tip2', (8.5, -1, 8), (-0.22, 0.07, 0), [side(0, -3, 0, 6, 28, vane('z', 0.4, 1.0, 74), 'f4')]))
    fold.add(Part('f_tip3', (8.2, 1, 3), (-0.3, 0.07, 0), [side(0, -2.5, 0, 5, 24, vane('z', 0.44, 0.98, 75), 'f5')]))
    body.add(fold)
    body.add(mirrored(fold, lambda n: 'foldR' if n == 'foldL' else n))

    # ---- cola: siete cintas de tres tramos; la central, la más larga, con ojo
    def ribbon(name, pivot, rot, lengths, widths, eye_w, seed):
        base = None
        parent = None
        for k, (length, width) in enumerate(zip(lengths, widths)):
            last = k == len(lengths) - 1
            w = eye_w if last else width
            paint = (vane('z', 0.55, 1.0, seed + k, eye=True) if last
                     else vane('z', 0.22 + 0.16 * k, 0.5 + 0.16 * k, seed + k, round_tip=True, ragged=k > 0))
            cubes = [plane(-w / 2, 0, -1.5, w, length + 1.5, paint, '%s%d' % (seed, k))]
            if name == 'tail0' and not last:
                cubes.append(vplane(0, -2, 0, 5, length, vane('z', 0.4 + 0.15 * k, 0.8, seed + 9 + k), 'fin%d' % k))
            part = Part(name if k == 0 else 't%d' % k, pivot if k == 0 else (0, -0.05, parent_len),
                        rot if k == 0 else (0, 0, 0), cubes)
            parent_len = length
            if base is None:
                base = part
            else:
                parent.add(part)
            parent = part
        return base

    body.add(ribbon('tail0', (0, -4.5, 17), (0, 0, 0), (26, 28, 28), (10, 9, 9), 16, 100))
    body.add(ribbon('tail1', (3.5, -3.5, 16), (0, 0, 0), (23, 24, 26), (9, 8, 8), 14, 110))
    body.add(ribbon('tail2', (-3.5, -3.5, 16), (0, 0, 0), (23, 24, 26), (9, 8, 8), 14, 110))
    body.add(ribbon('tail3', (4.5, -1, 15), (0, 0, 0), (18, 19, 22), (8, 7, 7), 12, 130))
    body.add(ribbon('tail4', (-4.5, -1, 15), (0, 0, 0), (18, 19, 22), (8, 7, 7), 12, 130))
    for i, (x, ry) in enumerate(((3, 0.3), (-3, -0.3), (0, 0.0))):
        body.add(Part('covert%d' % i, (x, -6.8 - (i == 2) * 0.4, 12), (0.02, ry, 0), [
            plane(-4.5, 0, 0, 9, 17, vane('z', 0.2, 0.72, 150 + (i == 2)), 'cov%d' % (i == 2))]))

    # ---- patas
    leg = Part('legL', (5.5, 7, 2), cubes=[
        Cube(-3.5, -4, -4, 7, 10, 8, kind(body_paint(0.4, 0.74, 4, True), 'thigh')),
        vplane(3.55, 3, -4, 6, 8, fringe_paint), vplane(-3.55, 3, -4, 6, 8, fringe_paint)])
    shank = leg.add(Part('shank', (0, 5, 1), cubes=[Cube(-2, 0, -2, 4, 11, 4, leg_paint)]))
    foot = shank.add(Part('foot', (0, 10, 0), cubes=[Cube(-2.5, -0.5, -2.5, 5, 2, 5, foot_paint)]))
    for i, (tx, ry) in enumerate(((1.6, -0.42), (0, 0.0), (-1.6, 0.42))):
        foot.add(Part('toe%d' % i, (tx, 0, -1), (0, ry, 0), [
            Cube(-1, -0.4, -7, 2, 2, 7, toe_paint, 'toe'), Cube(-0.5, 0.1, -9, 1, 1, 2, claw_paint, 'claw'),
            Cube(-0.5, 0.6, -9.8, 1, 1, 1, claw_paint, 'hook')]))
    foot.add(Part('toe3', (0, 0, 1), cubes=[
        Cube(-1, -0.4, 0, 2, 2, 5, toe_paint), Cube(-0.5, 0.1, 5, 1, 1, 2, claw_paint, 'claw'),
        Cube(-0.5, 0.6, 6.8, 1, 1, 1, claw_paint, 'hook')]))
    root.add(leg)
    root.add(mirrored(leg, lambda n: 'legR' if n == 'legL' else n))

    # ---- cenizas: un montón irregular, con dos ramitas carbonizadas y una pluma medio enterrada
    pile = root.add(Part('ashes', (0, 24, 0), cubes=ash_pile()))
    pile.add(Part('twigA', (-5, -2.5, 3), (0.0, 0.55, -0.22), cubes=[Cube(-4, -0.5, -0.5, 8, 1, 1, twig, 'twig')]))
    pile.add(Part('twigB', (4, -2, -3), (0.0, -0.75, 0.3), cubes=[Cube(-3, -0.5, -0.5, 6, 1, 1, twig, 'twigb')]))
    pile.add(Part('lost', (2, -4.7, 0), (-0.22, 0.7, 0.1), cubes=[Cube(-1.5, 0, -2, 3, 0, 10, lost_feather)]))
    return root


# ---------------------------------------------------------------- textura

def regions(c):
    """Caras del cubo en la textura: nombre -> (x, y, ancho, alto), como las reparte Minecraft."""
    w, h, d = (int(math.ceil(v)) for v in c.s)
    u, v = c.uv
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'west': (u, v + d, d, h),
            'front': (u + d, v + d, w, h), 'east': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


def point(c, face, i, j, fw, fh):
    """Posición en la pieza del centro de un texel (sin espejo)."""
    x, y, z = c.o
    w, h, d = c.s
    a = (i + 0.5) / fw
    b = (j + 0.5) / fh
    if face == 'top':
        return (x + w * a, y, z + d * (1 - b))
    if face == 'bottom':
        return (x + w * a, y + h, z + d * (1 - b))
    if face == 'west':
        return (x, y + h * b, z + d * (1 - a))
    if face == 'east':
        return (x + w, y + h * b, z + d * a)
    if face == 'front':
        return (x + w * a, y + h * b, z)
    return (x + w * (1 - a), y + h * b, z + d)


def pack(root):
    cubes = [c for p in root.walk() for c in p.cubes]
    unique, seen = [], {}
    for c in cubes:
        if getattr(c, 'source', None):
            continue
        key = (c.key, c.s) if c.key else None
        if key and key in seen:
            c.share = seen[key]
            continue
        if key:
            seen[key] = c
        unique.append(c)

    def size(c):
        w, h, d = (int(math.ceil(v)) for v in c.s)
        return 2 * d + 2 * w, d + h

    # Primer hueco libre, de las piezas más altas a las más bajas.
    taken = [[False] * TEX_W for _ in range(TEX_H)]
    order = sorted(unique, key=lambda c: (-size(c)[1], -size(c)[0]))
    for c in order:
        cw, ch = size(c)
        rects = [r for r in regions_at(c, 0, 0) if r[2] and r[3]]
        found = False
        for y in range(0, TEX_H - ch + 1, 1):
            x = 0
            while x <= TEX_W - cw and not found:
                clash = None
                for rx, ry, rw, rh in rects:
                    for yy in range(y + ry, y + ry + rh):
                        row = taken[yy]
                        for xx in range(x + rx + rw - 1, x + rx - 1, -1):
                            if row[xx]:
                                clash = xx - rx + 1
                                break
                        if clash is not None:
                            break
                    if clash is not None:
                        break
                if clash is None:
                    c.uv = (x, y)
                    found = True
                else:
                    x = max(clash, x + 1)
            if found:
                break
        if not found:
            raise SystemExit('no cabe en la textura: %s' % (c.s,))
        for rx, ry, rw, rh in rects:
            for yy in range(c.uv[1] + ry, c.uv[1] + ry + rh):
                for xx in range(c.uv[0] + rx, c.uv[0] + rx + rw):
                    taken[yy][xx] = True
    for c in cubes:
        if getattr(c, 'share', None):
            c.uv = c.share.uv
    for c in cubes:
        if getattr(c, 'source', None):
            s = c.source
            c.uv = s.uv
    return unique


def regions_at(c, u, v):
    """Zonas de la textura que la pieza usa de verdad (las láminas solo dos caras)."""
    w, h, d = (int(math.ceil(q)) for q in c.s)
    if h == 0:
        return [(u + d, v, 2 * w, d)]
    if w == 0:
        return [(u, v + d, 2 * d, h)]
    return [(u, v + d, 2 * d + 2 * w, h), (u + d, v, 2 * w, d)]


# ---------------------------------------------------------------- cenizas

ASH = [(52, 47, 46), (68, 63, 61), (84, 79, 76), (101, 96, 92), (122, 117, 112), (150, 145, 138)]
CHAR = (31, 26, 27)
EMBER = [(176, 52, 16), (232, 104, 22), (255, 208, 80)]


def ash(seed, height, ember=0.0):
    """Ceniza granulada: gris suave, más clara arriba, con motas de carbón, copos claros y alguna brasa."""
    def paint(face, i, j, fw, fh, pt):
        r = noise(seed, i, j, len(face), ord(face[0]), 3)
        q = noise(seed, j, i, len(face), 11)
        if ember and q < ember:
            return EMBER[0 if r < 0.45 else 1 if r < 0.88 else 2]
        if r < 0.08:
            return CHAR
        if face == 'top':
            return ASH[min(5, int(r * 3.2) + 1 + min(2, height // 2))]
        # En los costados, más oscura cuanto más abajo.
        return ASH[max(0, min(4, int(r * 2.5) + (2 if j == 0 else 1 if j == 1 else 0)))]

    paint.kind = 'ash'
    return paint


def twig(face, i, j, fw, fh, pt):
    """Ramita carbonizada con la punta aún en brasa."""
    if face in ('west', 'east') or (face in ('top', 'front', 'back') and i in (0,) and fw > 1):
        return EMBER[1] if face in ('west', 'east') else EMBER[0]
    return CHAR if noise(i, j, 29) < 0.7 else ASH[1]


def lost_feather(face, i, j, fw, fh, pt):
    """Una pluma medio enterrada: raquis claro, barbas rojas y naranjas y el borde chamuscado."""
    shape = ['.r.', 'ryr', 'rqr', 'oqy', 'yqr', 'rqo', 'rqr', '.q.', '.q.', '.q.']
    colors = {'o': (150, 24, 18), 'r': (226, 52, 14), 'y': (255, 150, 20), 'q': (255, 224, 130)}
    return colors.get(shape[min(j, len(shape) - 1)][min(i, 2)])


lost_feather.kind = 'lost'
twig.kind = 'ash'


def ash_pile():
    """Montón bajo e irregular: columnitas de 2x2 con la altura de dos lomas descentradas, el borde deshecho y
    migas sueltas alrededor."""
    cubes = []
    for gx in range(-5, 5):
        for gz in range(-5, 5):
            x, z = gx * 2, gz * 2
            cx, cz = x + 1, z + 1
            lomas = max(4.6 * (1 - math.hypot(cx + 1.5, (cz + 0.5) * 1.15) / 7.2),
                        3.4 * (1 - math.hypot((cx - 3.5) * 1.2, cz - 2.5) / 5.5))
            jitter = noise(gx + 20, gz + 20, 5) - 0.5
            h = lomas + jitter * 1.7
            if h < 0.35:
                continue
            h = max(1, min(4, int(round(h))))
            v = int(noise(gx + 20, gz + 20, 9) * 3.99)
            hot = 0.16 if v == 0 else 0.0
            cubes.append(Cube(x, -h, z, 2, h, 2, ash(100 + h * 10 + v, h, hot), 'ash%d_%d' % (h, v)))
    # migas sueltas, fuera del montón
    for k, (x, z) in enumerate([(-10, -3), (-8, 6), (-2, -10), (8, -6), (10, 3), (3, 9), (-6, -9), (9, 8), (-11, 2)]):
        cubes.append(Cube(x, -1, z, 1, 1, 1, ash(300 + k % 3, 1, 0.25 if k % 4 == 1 else 0.0), 'crumb%d' % (k % 3)))
    return cubes


def paint_all(unique):
    img = Image.new('RGBA', (TEX_W, TEX_H), (0, 0, 0, 0))
    glow = Image.new('RGBA', (TEX_W, TEX_H), (0, 0, 0, 0))
    for c in unique:
        w, h, d = c.s
        for face, (x0, y0, fw, fh) in regions(c).items():
            if (h == 0 and face != 'top') or (w == 0 and face != 'west'):
                continue
            for j in range(fh):
                for i in range(fw):
                    pt = point(c, face, i, j, fw, fh)
                    if getattr(c.paint, 'wants_box', False):
                        col = c.paint(face, i, j, fw, fh, pt, box=(c.o, c.s))
                    else:
                        col = c.paint(face, i, j, fw, fh, pt)
                    shine = 0
                    if col and SKIN:
                        col, shine = skin_pixel(c, face, i, j, fw, fh, pt, col)
                    if not col:
                        continue
                    n = 0 if getattr(c.paint, 'exact', False) else int((noise(x0 + i, y0 + j) - 0.5) * 12)
                    rgb = tuple(max(0, min(255, q + n)) for q in col)
                    img.putpixel((x0 + i, y0 + j), rgb + (255,))
                    r, g, b = rgb
                    eye = col in (TEAL[2], TEAL[3], (255, 250, 210))
                    ember = r > 244 and g > 196
                    if SKIN:
                        if shine:
                            glow.putpixel((x0 + i, y0 + j), tuple(int(q * shine) for q in rgb) + (255,))
                    elif eye:
                        glow.putpixel((x0 + i, y0 + j), rgb + (255,))
                    elif ember:
                        glow.putpixel((x0 + i, y0 + j), (r * 2 // 5, g * 2 // 5, b * 2 // 5, 255))
    return img, glow


def feather_item():
    item = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    rows = [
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
    colors = {'o': heat(0.16), 'r': heat(0.45), 'y': heat(0.78), 'q': heat(0.95), 'c': TEAL[2], 'b': TEAL[3]}
    for j, row in enumerate(rows):
        for i, k in enumerate(row):
            if k in colors:
                item.putpixel((i, j), colors[k] + (255,))
    item.save(ROOT + 'item/phoenix_feather.png')


# ---------------------------------------------------------------- Java

def num(v):
    s = ('%.3f' % v).rstrip('0').rstrip('.')
    return ('0' if s == '-0' else s) + 'f'


def world_faces(root):
    """Todas las caras con área, en la postura de reposo."""
    import numpy as np
    from phoenix_preview import rot_matrix
    out = []

    def walk(part, m, off):
        off = off + m @ np.array(part.pivot, float)
        m = m @ rot_matrix(*part.rot)
        for c in part.cubes:
            o, s = np.array(c.o, float), np.array(c.s, float)
            for ax in range(3):
                u, v = [a for a in range(3) if a != ax]
                if s[u] == 0 or s[v] == 0:
                    continue
                for side in (0, 1):
                    p = o.copy()
                    p[ax] += s[ax] * side
                    eu, ev, n = np.zeros(3), np.zeros(3), np.zeros(3)
                    eu[u], ev[v], n[ax] = s[u], s[v], 1 if side else -1
                    out.append((c, off + m @ p, m @ eu, m @ ev, m @ n))
        for child in part.children:
            walk(child, m, off)

    for top in root.children:
        walk(top, np.eye(3), np.zeros(3))
    return out


def levels(root):
    """Dos caras en el mismo plano, mirando al mismo lado y solapadas, parpadean en el juego. Devuelve a cada cubo un
    nivel distinto del de aquellos con los que se pisa (coloreado voraz)."""
    import numpy as np
    faces = world_faces(root)
    g = (np.arange(10) + 0.5) / 10
    clashes = {}
    for k, (c, p, eu, ev, n) in enumerate(faces):
        pts = None
        for c2, p2, eu2, ev2, n2 in faces[k + 1:]:
            if c2 is c or n @ n2 < 0.9999 or abs((p2 - p) @ n) > 0.02:
                continue
            if pts is None:
                pts = np.array([p + eu * a + ev * b for a in g for b in g])
            d = pts - p2
            a, b = d @ eu2 / (eu2 @ eu2), d @ ev2 / (ev2 @ ev2)
            if np.any((a > 0.001) & (a < 0.999) & (b > 0.001) & (b < 0.999)):
                clashes.setdefault(id(c), set()).add(id(c2))
                clashes.setdefault(id(c2), set()).add(id(c))
    out = {}
    for part in root.walk():
        for c in part.cubes:
            used = {out.get(other) for other in clashes.get(id(c), ())}
            level = 0
            while level in used:
                level += 1
            out[id(c)] = level
    return out


def java(root, path=JAVA, name='PhoenixMesh', what='del ave fénix', tool='tools/phoenix.py'):
    out = ['package com.voley;', '',
           'import net.minecraft.client.model.geom.PartPose;',
           'import net.minecraft.client.model.geom.builders.CubeDeformation;',
           'import net.minecraft.client.model.geom.builders.CubeListBuilder;',
           'import net.minecraft.client.model.geom.builders.LayerDefinition;',
           'import net.minecraft.client.model.geom.builders.MeshDefinition;',
           'import net.minecraft.client.model.geom.builders.PartDefinition;', '',
           '/** Geometría %s. GENERADO por %s: no editar a mano. */' % (what, tool),
           'public final class %s {' % name,
           '    private %s() {' % name, '    }', '']
    methods = []
    count = [0]
    level = levels(root)

    def emit(part, parent, lines):
        count[0] += 1
        var = 'p%d' % count[0]
        builder = 'CubeListBuilder.create()'
        for c in part.cubes:
            w, h, d = (int(math.ceil(v)) for v in c.s)
            # Los cubos se inflan; las láminas se corren por su eje fino (inflarlas les daría cantos sin textura).
            grow = 0.015 * level[id(c)]
            origin, extra = list(c.o), ''
            if grow and 0 in c.s:
                origin[c.s.index(0)] += grow
            elif grow:
                extra = ', new CubeDeformation(%s)' % num(grow)
            builder += '\n                .mirror(%s).texOffs(%d, %d).addBox(%s, %s, %s, %d, %d, %d%s)' % (
                'true' if c.mirror else 'false', c.uv[0], c.uv[1], num(origin[0]), num(origin[1]), num(origin[2]),
                w, h, d, extra)
        pose = 'PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s)' % (tuple(num(v) for v in part.pivot) + tuple(num(v) for v in part.rot))
        lines.append('        PartDefinition %s = %s.addOrReplaceChild("%s", %s,\n                %s);' % (var, parent, part.name, builder, pose))
        for child in part.children:
            emit(child, var, lines)

    for top in root.children:
        lines = []
        emit(top, 'root', lines)
        methods.append('    private static void %s(PartDefinition root) {\n%s\n    }' % (top.name, '\n'.join(lines)))
    out.append('    public static LayerDefinition createLayer() {')
    out.append('        MeshDefinition mesh = new MeshDefinition();')
    out.append('        PartDefinition root = mesh.getRoot();')
    for top in root.children:
        out.append('        %s(root);' % top.name)
    out.append('        return LayerDefinition.create(mesh, %d, %d);' % (TEX_W, TEX_H))
    out.append('    }')
    out.append('')
    out.append('\n\n'.join(methods))
    out.append('}')
    open(path, 'w').write('\n'.join(out) + '\n')


def main():
    root = build()
    unique = pack(root)
    img, glow = paint_all(unique)
    img.save(ROOT + 'entity/phoenix.png')
    glow.save(ROOT + 'entity/phoenix_glow.png')
    feather_item()
    skins = []
    for n in PAINTERS:
        use_skin(n)
        skin, shine = paint_all(unique)
        skin.save(ROOT + 'entity/phoenix%s.png' % SKIN_NAMES[n])
        shine.save(ROOT + 'entity/phoenix%s_glow.png' % SKIN_NAMES[n])
        skins.append((n, skin, shine))
    use_skin(0)
    java(root)
    used = max(c.uv[1] + int(c.s[1]) + int(c.s[2]) for c in unique)
    print('piezas', len(list(root.walk())), 'cubos únicos', len(unique), 'alto usado', used)
    if len(sys.argv) > 2 and sys.argv[1] == '--preview':
        import phoenix_preview
        phoenix_preview.sheet(root, img, sys.argv[2])
        from PIL import ImageChops
        for n, skin, shine in skins:
            # Como en el juego: lo que brilla se suma encima.
            lit = ImageChops.add(skin.convert('RGB'), shine.convert('RGB')).convert('RGBA')
            lit.putalpha(skin.getchannel('A'))
            phoenix_preview.sheet(root, lit, sys.argv[2].replace('.png', SKIN_NAMES[n] + '.png'))


if __name__ == '__main__':
    main()
