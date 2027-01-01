"""Modelo y textura del tiburón peregrino.

No son cubos: el cuerpo y las aletas son una malla lisa y continua (rejillas de vértices), así no quedan huecos
al nadar ni al abrir la boca. Genera:
  - assets/voley/shark_mesh.bin (la malla; la deforma SharkModel),
  - textures/entity/basking_shark.png,
  - textures/gui/shark_mouth.png.

Coordenadas de modelo (píxeles): y hacia abajo, suelo en y=24, frente hacia -z, +x es la izquierda.
Cada vértice tiene dos posiciones, boca cerrada y boca abierta.

Vista previa sin compilar Minecraft:  python3 tools/shark.py --preview salida.png
"""
import math
import struct
import sys
import numpy as np
from PIL import Image, ImageDraw

ROOT = 'src/main/resources/assets/voley/'
TEX = 512
COLS = 48


# ---------------------------------------------------------------- color y ruido

def noise(x, y=0, z=0):
    n = (int(x) * 374761393 + int(y) * 668265263 + int(z) * 2147483647) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return ((n ^ (n >> 16)) & 0xffff) / 65535


def value(x, y, z):
    """Ruido suave entre 0 y 1."""
    ix, iy, iz = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = (q * q * (3 - 2 * q) for q in (x - ix, y - iy, z - iz))
    total = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (fx if dx else 1 - fx) * (fy if dy else 1 - fy) * (fz if dz else 1 - fz)
                total += w * noise(ix + dx + 64, iy + dy + 64, iz + dz + 64)
    return total


def mix(a, b, k):
    k = max(0.0, min(1.0, k))
    return tuple(x + (y - x) * k for x, y in zip(a, b))


def smooth(k):
    k = max(0.0, min(1.0, k))
    return k * k * (3 - 2 * k)


def spline(points, t):
    """Catmull-Rom por los puntos dados, t entre 0 y 1."""
    n = len(points) - 1
    i = min(int(t * n), n - 1)
    u = t * n - i
    p0, p1, p2, p3 = (np.array(points[max(0, min(n, i + k))], float) for k in (-1, 0, 1, 2))
    return 0.5 * (2 * p1 + (p2 - p0) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u * u
                  + (3 * p1 - p0 - 3 * p2 + p3) * u ** 3)


# ---------------------------------------------------------------- cuerpo

#           z,   lomo, vientre, medio ancho
STATIONS = [(-30, -4.0, 23.5, 11.0), (-18, -5.0, 24.5, 11.8), (-6, -4.8, 24.0, 11.6), (6, -2.8, 22.0, 10.4),
            (18, 0.4, 19.4, 8.2), (30, 3.6, 16.6, 5.6), (42, 6.4, 13.8, 3.2), (50, 7.2, 12.8, 2.4),
            (58, 6.6, 12.6, 1.6), (63, 8.0, 11.0, 0.3)]
JOIN = STATIONS[0][0]


def station(z):
    for a, b in zip(STATIONS, STATIONS[1:]):
        if a[0] <= z <= b[0]:
            i = STATIONS.index(a)
            k = (z - a[0]) / (b[0] - a[0])
            p0, p3 = STATIONS[max(0, i - 1)], STATIONS[min(len(STATIONS) - 1, i + 2)]
            return [0.5 * (2 * a[j] + (b[j] - p0[j]) * k + (2 * p0[j] - 5 * a[j] + 4 * b[j] - p3[j]) * k * k
                           + (3 * a[j] - p0[j] - 3 * b[j] + p3[j]) * k ** 3) for j in (1, 2, 3)]
    return list(STATIONS[-1][1:])


def ring(z, th, gape):
    top, bottom, half = station(z)
    s, c = math.sin(th), math.cos(th)
    x = half * math.copysign(abs(s) ** 0.9, s)
    y = (top + bottom) / 2 - (bottom - top) / 2 * math.copysign(abs(c) ** 0.9, c)
    # Quillas del pedúnculo.
    x += math.copysign(abs(s) ** 10, s) * 2.6 * math.exp(-((z - 49) / 7) ** 2)
    # Las branquias se hinchan al filtrar.
    flare = 1 + gape * 0.1 * math.exp(-((z + 26) / 9) ** 2)
    return np.array((x * flare, 11 + (y - 11) * flare, z))


def rim(th, gape):
    """Borde de la boca. Cerrada es una U por debajo del morro; abierta, un aro enorme."""
    s, c = math.sin(th), math.cos(th)
    if not gape:
        a = abs(s)
        return np.array((8.8 * s, 11 + 2.2 * a * a + (0.3 if c < 0 else 0), -51.5 + 12 * a ** 2.2))
    return np.array((14.0 * math.copysign(abs(s) ** 0.85, s),
                     13.5 - 16.0 * math.copysign(abs(c) ** 0.85, c), -51.5 + 3.5 * c))


# Perfiles de la cabeza, del borde de la boca a la unión con el cuerpo: por arriba (el morro), de lado y por debajo.
HEAD = {
    False: {
        'top': [(0, 11, -51.5), (0, 9.6, -56), (0, 8.0, -61), (0, 6.0, -65.5), (0, 3.4, -62.5), (0, 1.0, -54),
                (0, -1.6, -44), (0, -4.0, -30)],
        'side': [(8.8, 13.2, -39.5), (9.6, 12.8, -38), (10.2, 12.2, -36.5), (10.6, 11.6, -35),
                 (10.9, 11.0, -34), (11.0, 10.4, -32.5), (11.0, 10.0, -31), (11.0, 9.75, -30)],
        'bottom': [(0, 11.3, -51.5), (0, 13.4, -50.8), (0, 16.0, -48.5), (0, 18.5, -45.5), (0, 20.4, -42),
                   (0, 22.0, -38), (0, 23.1, -34), (0, 23.5, -30)],
    },
    True: {
        'top': [(0, -2.5, -48), (0, -3.2, -53), (0, -4.4, -58), (0, -6.6, -61.5), (0, -9.0, -58),
                (0, -9.4, -50), (0, -7.4, -41), (0, -4.0, -30)],
        'side': [(14.0, 13.5, -51.5), (14.2, 13.2, -48), (13.8, 12.6, -44), (13.2, 12.0, -41),
                 (12.4, 11.4, -38), (11.8, 10.6, -35), (11.3, 10.0, -32), (11.0, 9.75, -30)],
        'bottom': [(0, 29.5, -55), (0, 31.0, -53), (0, 31.2, -49), (0, 30.2, -45), (0, 28.6, -41),
                   (0, 26.6, -37), (0, 24.6, -33), (0, 23.5, -30)],
    },
}


def head(th, t, gape):
    """Superficie de la cabeza: interpola rim(th) con el anillo de unión, con la forma de los tres perfiles."""
    a, b = rim(th, gape), ring(JOIN, th, gape)
    c = math.cos(th)
    wt, wb = max(c, 0) ** 2, max(-c, 0) ** 2
    ws = 1 - wt - wb
    p = a + (b - a) * t
    for name, w in (('top', wt), ('side', ws), ('bottom', wb)):
        pts = HEAD[gape][name]
        off = spline(pts, t) - (np.array(pts[0], float) + (np.array(pts[-1], float) - np.array(pts[0], float)) * t)
        if name == 'side':
            off[0] *= math.sin(th)
        p = p + off * w
    return p


def angles():
    return [math.pi + 2 * math.pi * j / COLS for j in range(COLS + 1)]  # la costura, en el vientre


def body_grid():
    head_t = [(k / 20) for k in range(20)]
    body_z = list(np.linspace(JOIN, 63, 45))
    grids = []
    for gape in (False, True):
        rows = [[head(th, t, gape) for th in angles()] for t in head_t]
        rows += [[ring(z, th, gape) for th in angles()] for z in body_z]
        grids.append(np.array(rows))
    return grids


def mouth_grid():
    """Interior: del borde de la boca a la garganta."""
    grids = []
    for gape in (False, True):
        rows = []
        for k in range(13):
            s = k / 12
            row = []
            for th in angles():
                if k == 12:
                    row.append(np.array((0, 13.0, -27.0)))
                    continue
                a = rim(th, gape)
                rx, ry = (6.5, 7.0) if gape else (4.0, 0.3)
                b = np.array((rx * math.sin(th), 13.0 - ry * math.cos(th), -30.0))
                p = a + (b - a) * s
                if gape:
                    p[0] += math.sin(th) * math.sin(math.pi * s) * 0.6
                row.append(p)
            rows.append(row)
        grids.append(np.array(rows))
    return grids


# ---------------------------------------------------------------- aletas

def fin_grid(le, te, thick, normal, side=1):
    """Aleta: borde de ataque y de salida (de la raíz a la punta) y una sección en forma de ala."""
    n = np.array(normal, float)
    n /= np.linalg.norm(n)
    rows = []
    for k in range(15):
        u = k / 14
        a, b = spline(le, u), spline(te, u)
        t = thick * (1 - u) ** 0.8 + 0.15
        row = []
        for j in range(17):
            phi = 2 * math.pi * j / 16
            c = (1 - math.cos(phi)) / 2
            p = a + (b - a) * c + n * math.sin(phi) * t * (1 - 0.55 * c)
            p[0] *= side
            row.append(p)
        rows.append(row)
    # La punta se cierra.
    mid = (spline(le, 1) + spline(te, 1)) / 2 + (spline(le, 1) - spline(le, 0.93)) * 0.3
    mid[0] *= side
    rows.append([mid] * 17)
    return np.array(rows)


FINS = [
    # nombre, borde de ataque, borde de salida, grosor, normal, lados, aleteo
    ('dorsal', [(0, -1.5, -6), (0, -12, 2), (0, -21, 8), (0, -28, 14.5)],
     [(0, 2.5, 18), (0, -10, 15), (0, -19, 15.5), (0, -27, 17)], 2.0, (1, 0, 0), (1,), 0),
    ('pectoral', [(8, 17, -23), (17, 22, -18), (25, 25.5, -10), (31, 28, 1)],
     [(8, 20, -7), (13, 22.5, -6), (21, 25.5, -2), (30, 28, 3.5)], 1.7, (-0.5, 0.87, 0), (1, -1), 1),
    ('pelvica', [(4, 16, 15), (8, 21, 19), (11, 23, 24), (13, 24, 29)],
     [(3, 14.5, 27), (6, 20.5, 26), (9, 22.5, 27), (12.5, 24, 30)], 0.8, (-0.6, 0.8, 0), (1, -1), 0),
    ('dorsal2', [(0, 6.5, 29), (0, 0.5, 33), (0, -2.5, 36), (0, -3, 39)],
     [(0, 9, 40), (0, 2.5, 39), (0, -1, 40), (0, -3, 41)], 0.8, (1, 0, 0), (1,), 0),
    ('anal', [(0, 13.5, 33), (0, 17.5, 36.5), (0, 19.5, 39), (0, 20.5, 42)],
     [(0, 11, 43), (0, 16, 42), (0, 18.5, 43), (0, 20.5, 44)], 0.7, (1, 0, 0), (1,), 0),
    ('cola_arriba', [(0, 7.0, 51), (0, -3, 61), (0, -14, 69), (0, -23, 80)],
     [(0, 10.5, 65), (0, 3, 67), (0, -10, 72), (0, -22, 82)], 1.6, (1, 0, 0), (1,), 0),
    ('cola_abajo', [(0, 12.0, 51), (0, 18, 59), (0, 24, 65), (0, 30, 73)],
     [(0, 9.0, 65), (0, 15, 66), (0, 22, 69), (0, 30, 75)], 1.4, (1, 0, 0), (1,), 0),
]


# ---------------------------------------------------------------- superficies

class Surface:
    def __init__(self, name, closed, opened, rect, flap=False):
        self.name, self.closed, self.opened, self.rect = name, closed, opened, rect
        rows, cols = closed.shape[:2]
        x, y, w, h = rect
        # Filas a lo largo de u, columnas a lo largo de v.
        self.uv = np.array([[((x + 0.5 + (w - 1) * i / (rows - 1)) / TEX, (y + 0.5 + (h - 1) * j / (cols - 1)) / TEX)
                             for j in range(cols)] for i in range(rows)])
        u = np.linspace(0, 1, rows)[:, None]
        self.flap = (u ** 1.5 if flap else 0 * u) * np.ones((1, cols))
        self.flip = False


def normals(grid, flip):
    di, dj = np.gradient(grid, axis=0), np.gradient(grid, axis=1)
    n = np.cross(di, dj)
    n /= np.maximum(np.linalg.norm(n, axis=2), 1e-6)[..., None]
    return -n if flip else n


def orient(s, inward=False):
    """Decide el sentido de las normales: hacia fuera del eje de la superficie (o hacia dentro)."""
    g = s.opened
    centre = g.mean(axis=1, keepdims=True)
    score = (normals(g, False) * (g - centre)).sum()
    s.flip = bool(score < 0) != inward


def build():
    out = []
    closed, opened = body_grid()
    out.append(Surface('cuerpo', closed, opened, (0, 0, 512, 256)))
    closed, opened = mouth_grid()
    out.append(Surface('boca', closed, opened, (0, 256, 128, 160)))
    orient(out[0])
    orient(out[1], inward=True)
    x, y = 128, 256
    for name, le, te, thick, normal, sides, flap in FINS:
        for side in sides:
            g = fin_grid(le, te, thick, normal, side)
            w, h = (96, 80) if name.startswith(('dorsal', 'pectoral', 'cola')) and name != 'dorsal2' else (48, 40)
            if x + w > TEX:
                x, y = 128, y + 80
            s = Surface(name, g, g, (x, y, w, h), flap)
            orient(s)
            out.append(s)
            x += w
    return out


# ---------------------------------------------------------------- textura

BACK, SIDE, BELLY = (52, 56, 60), (88, 86, 80), (132, 126, 114)
GILL_Z = (-29.0, -25.0, -21.0, -17.0, -13.5)


class Marks:
    """Puntos de la cara, tomados de la propia superficie."""
    def __init__(self):
        self.eye = head(math.radians(62), 0.36, False)
        self.nostril = head(math.radians(38), 0.14, False)


def skin(p, up):
    """Piel gris parda moteada, algo más clara por debajo. up: cuánto mira hacia arriba (1) o abajo (-1)."""
    x, y, z = p
    col = mix(SIDE, BACK, smooth(up * 1.4)) if up > 0 else mix(SIDE, BELLY, smooth(-up * 1.25))
    blot = value(x / 5.5, y / 5.5, z / 7.5)
    if blot > 0.58:
        col = mix(col, (150, 140, 118), (blot - 0.58) * 2.0 * (0.4 + 0.6 * (up > -0.5)))
    elif blot < 0.4:
        col = mix(col, (34, 36, 42), (0.4 - blot) * 1.7)
    streak = value(x / 2.6, y / 1.5, z / 11)
    if streak > 0.66 and abs(up) < 0.75:
        col = mix(col, (176, 168, 148), (streak - 0.66) * 1.8)
    fine = value(x * 1.3, y * 1.3, z * 1.3)
    return mix(col, (20, 22, 26) if fine < 0.5 else (190, 184, 168), abs(fine - 0.5) * 0.22)


def paint_body(p, up, marks, side_k):
    x, y, z = p
    col = skin(p, up)
    # Cinco hendiduras branquiales enormes, que casi rodean la cabeza.
    if up < 0.82:
        bend = 4.0 * (1 - up * up) - 3.0
        for i, g in enumerate(GILL_Z):
            d = z - (g - bend * (1 - i * 0.08))
            fade = smooth((0.82 - up) * 5)
            if -0.75 <= d < 0.55:
                col = mix(col, (34, 16, 20), fade * (0.95 if abs(d) < 0.45 else 0.7))
            elif 0.55 <= d < 1.5:
                col = mix(col, (168, 160, 146), fade * 0.45)
    ex = np.array((abs(x), y, z))
    d = np.linalg.norm(ex - marks.eye)
    if d < 1.25:
        col = (12, 13, 16)
        if np.linalg.norm(ex - marks.eye - (0.3, -0.5, -0.5)) < 0.55:
            col = (225, 232, 232)
    elif d < 2.1:
        col = mix(col, (170, 160, 136), 0.75)
    if np.linalg.norm(ex - marks.nostril) < 0.75:
        col = (24, 22, 26)
    return col


def paint_mouth(p, s, th):
    """Boca pálida con los arcos branquiales claros y la garganta oscura."""
    x, y, z = p
    col = mix((168, 128, 126), (56, 30, 40), smooth((s - 0.15) * 1.25))
    arch = (s * 6.5 + 0.22 * math.cos(th * 2)) % 1
    if 0.16 < s < 0.7:
        if arch < 0.22:
            col = mix((232, 220, 204), (120, 96, 98), s * 0.9)
        elif arch < 0.5 and int(th * 26) % 2 == 0:
            col = mix(col, (214, 192, 180), 0.55 * (1 - s))
        elif arch > 0.82:
            col = mix(col, (44, 18, 28), 0.55)
    if s < 0.09:
        col = mix((196, 180, 166), col, s / 0.09)
    return mix(col, (90, 60, 66), (value(x, y, z) - 0.5) * 0.5)


def paint_fin(p, u, c, name, under):
    base = skin(p, 0.15 if not under else -0.2)
    col = mix(base, (36, 38, 44), 0.25 + u * 0.55)
    if name == 'pectoral' and under:
        col = mix((140, 134, 122), (60, 60, 64), u)
    if c < 0.12:
        col = mix(col, (150, 146, 136), 0.35)
    ray = (c * 9 + u * 1.5) % 1
    if c > 0.5 and ray < 0.22:
        col = mix(col, (130, 124, 110), 0.22)
    return col


def sample(grid, fi, fj):
    i, j = min(int(fi), grid.shape[0] - 2), min(int(fj), grid.shape[1] - 2)
    a, b = fi - i, fj - j
    return (grid[i, j] * (1 - a) * (1 - b) + grid[i + 1, j] * a * (1 - b)
            + grid[i, j + 1] * (1 - a) * b + grid[i + 1, j + 1] * a * b)


def paint_all(surfaces):
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    marks = Marks()
    for s in surfaces:
        x0, y0, w, h = s.rect
        rows, cols = s.closed.shape[:2]
        for i in range(w):
            for j in range(h):
                fi, fj = i / (w - 1) * (rows - 1), j / (h - 1) * (cols - 1)
                p = sample(s.closed, fi, fj)
                if s.name == 'cuerpo':
                    th = math.pi + 2 * math.pi * j / (h - 1)
                    col = paint_body(p, math.cos(th), marks, math.sin(th))
                    if fi < 0.7:  # labio
                        col = mix(col, (188, 172, 156), 0.7)
                    elif fi < 1.5:
                        col = mix(col, (44, 32, 36), 0.5)
                elif s.name == 'boca':
                    col = paint_mouth(p, i / (w - 1), math.pi + 2 * math.pi * j / (h - 1))
                else:
                    phi = j / (h - 1) * 2 * math.pi
                    col = paint_fin(p, i / (w - 1), (1 - math.cos(phi)) / 2, s.name, math.sin(phi) > 0)
                n = (noise(x0 + i, y0 + j) - 0.5) * 8
                img.putpixel((x0 + i, y0 + j), tuple(max(0, min(255, int(q + n))) for q in col) + (255,))
    return img


# ---------------------------------------------------------------- deformación (igual que SharkModel)

def deform(s, phase, sway, gape, flap_phase):
    p = s.closed + (s.opened - s.closed) * gape
    p = p.copy()
    z = p[..., 2]
    k = np.clip((z + 40) / 115, 0, 1)
    p[..., 0] += sway * (0.8 - 3 * k + 13 * k * k) * np.sin(phase - z * 0.045)
    p[..., 1] += s.flap * math.sin(flap_phase) * 2.5
    return p


# ---------------------------------------------------------------- vista previa

def render(surfaces, tex, pose, yaw, pitch, size=(700, 440), zoom=4.0, centre=(0, 9, 6)):
    tex = np.array(tex.convert('RGB'), float)
    w, h = size
    img = np.zeros((h, w, 3)) + (150, 186, 214)
    depth = np.full((h, w), 1e9)
    cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
    m = np.array(((1, 0, 0), (0, cp, -sp), (0, sp, cp))) @ np.array(((cy, 0, sy), (0, 1, 0), (-sy, 0, cy)))
    light = np.array((-0.35, -0.75, -0.55))
    light /= np.linalg.norm(light)
    for s in surfaces:
        grid = deform(s, *pose)
        n = normals(grid, s.flip) @ m.T
        v = (grid - centre) @ m.T
        scr = np.stack((v[..., 0] * zoom + w / 2, v[..., 1] * zoom + h / 2), -1)
        shade = 0.55 + 0.55 * np.maximum(n @ light, 0)
        rows, cols = grid.shape[:2]
        for i in range(rows - 1):
            for j in range(cols - 1):
                q = ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))
                for tri in ((q[0], q[1], q[2]), (q[0], q[2], q[3])):
                    a, b, c = (scr[t] for t in tri)
                    den = (b[1] - c[1]) * (a[0] - c[0]) + (c[0] - b[0]) * (a[1] - c[1])
                    if abs(den) < 1e-9:
                        continue
                    x0, x1 = int(max(0, min(a[0], b[0], c[0]))), int(min(w - 1, max(a[0], b[0], c[0]) + 1))
                    y0, y1 = int(max(0, min(a[1], b[1], c[1]))), int(min(h - 1, max(a[1], b[1], c[1]) + 1))
                    if x1 < x0 or y1 < y0:
                        continue
                    gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
                    l0 = ((b[1] - c[1]) * (gx - c[0]) + (c[0] - b[0]) * (gy - c[1])) / den
                    l1 = ((c[1] - a[1]) * (gx - c[0]) + (a[0] - c[0]) * (gy - c[1])) / den
                    l2 = 1 - l0 - l1
                    inside = (l0 >= -1e-4) & (l1 >= -1e-4) & (l2 >= -1e-4)
                    z = l0 * v[tri[0]][2] + l1 * v[tri[1]][2] + l2 * v[tri[2]][2]
                    sel = inside & (z < depth[y0:y1 + 1, x0:x1 + 1])
                    if not sel.any():
                        continue
                    uv = (l0[..., None] * s.uv[tri[0]] + l1[..., None] * s.uv[tri[1]] + l2[..., None] * s.uv[tri[2]])
                    tx = np.clip((uv * TEX).astype(int), 0, TEX - 1)
                    sh = l0 * shade[tri[0]] + l1 * shade[tri[1]] + l2 * shade[tri[2]]
                    col = tex[tx[..., 1], tx[..., 0]] * sh[..., None]
                    depth[y0:y1 + 1, x0:x1 + 1][sel] = z[sel]
                    img[y0:y1 + 1, x0:x1 + 1][sel] = col[sel]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))


def sheet(surfaces, tex, path):
    closed, opened = (1.0, 0.25, 0.0, 0.0), (1.0, 0.25, 1.0, 0.0)
    view = lambda pose, yaw, pitch, zoom, **kw: render(surfaces, tex, pose, math.radians(yaw), math.radians(pitch),
                                                       zoom=zoom, **kw)
    views = [
        ('perfil', view(closed, 90, 0, 4.4)),
        ('perfil boca abierta', view(opened, 90, 0, 4.4)),
        ('3/4 delante abierta', view(opened, 35, 8, 4.4)),
        ('frente abierta', view(opened, 0, 0, 7.0, centre=(0, 9, 0))),
        ('desde arriba, nadando', view((2.0, 1.0, 0.0, 0.0), 90, -89, 4.4)),
        ('3/4 trasera', view(closed, 140, 18, 4.0)),
    ]
    w, h = views[0][1].size
    out = Image.new('RGB', (w * 2, h * 3))
    for k, (name, im) in enumerate(views):
        ImageDraw.Draw(im).text((8, 8), name, fill=(0, 0, 0))
        out.paste(im, ((k % 2) * w, (k // 2) * h))
    out.save(path)


# ---------------------------------------------------------------- salida

def export(surfaces, path):
    """Por superficie: filas, columnas, sentido; por vértice: cerrada (3), abierta (3), u, v, aleteo."""
    with open(path, 'wb') as f:
        f.write(struct.pack('>i', len(surfaces)))
        for s in surfaces:
            rows, cols = s.closed.shape[:2]
            f.write(struct.pack('>iib', rows, cols, -1 if s.flip else 1))
            data = np.concatenate((s.closed, s.opened, s.uv, s.flap[..., None]), axis=2)
            f.write(data.astype('>f4').tobytes())


# ---------------------------------------------------------------- fondo de la boca (la UI)

def gui():
    img = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    for y in range(166):
        for x in range(176):
            # Arcos branquiales que se abren desde la garganta.
            r = math.hypot((x - 87.5) / 1.35, (y - 44) * 1.1)
            col = mix((36, 12, 22), (126, 68, 78), r / 90)
            if int(r) % 13 < 3 and r > 12:
                col = mix(col, (214, 190, 174), 0.4 if int(r) % 13 == 1 else 0.22)
            n = int((noise(x // 2, y // 2) - 0.5) * 12)
            img.putpixel((x, y), tuple(max(0, min(255, int(q) + n)) for q in col) + (255,))
    draw.rectangle((0, 0, 175, 165), outline=(34, 38, 46), width=1)
    draw.rectangle((1, 1, 174, 164), outline=(108, 112, 112), width=2)
    slots = [(8 + c * 18, 18 + r * 18) for r in range(3) for c in range(9)]
    slots += [(8 + c * 18, y) for y in (84, 102, 120, 142) for c in range(9)]
    for x, y in slots:
        draw.rectangle((x - 1, y - 1, x + 16, y + 16), fill=(214, 196, 184))
        draw.rectangle((x - 1, y - 1, x + 15, y + 15), fill=(40, 18, 26))
        draw.rectangle((x, y, x + 15, y + 15), fill=(146, 112, 112))
    img.save(ROOT + 'textures/gui/shark_mouth.png')


def main():
    gui()
    surfaces = build()
    tex = paint_all(surfaces)
    tex.save(ROOT + 'textures/entity/basking_shark.png')
    export(surfaces, ROOT + 'shark_mesh.bin')
    if len(sys.argv) > 2 and sys.argv[1] == '--preview':
        sheet(surfaces, tex, sys.argv[2])


if __name__ == '__main__':
    main()
