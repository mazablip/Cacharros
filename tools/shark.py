"""Modelo y textura del tiburón peregrino, al estilo del delfín de Minecraft.

Genera a partir de una sola descripción:
  - src/main/java/com/voley/SharkMesh.java (la geometría, la anima SharkModel),
  - textures/entity/basking_shark.png (un píxel de textura por píxel de modelo),
  - textures/gui/shark_mouth.png.

Coordenadas de modelo (píxeles): y hacia abajo, suelo en y=24, frente hacia -z.
La boca se abre sin huecos por construcción: la tapa de arriba sube y la de abajo baja en línea recta,
y las paredes de los lados se estiran justo lo mismo (ver pose() y SharkModel).

Vista previa sin compilar Minecraft:  PYTHONPATH=tools python3 tools/shark.py --preview salida.png
"""
import math
import sys
import numpy as np
from PIL import Image, ImageDraw

import phoenix as ph
import phoenix_preview as pv

ph.TEX_W, ph.TEX_H = 256, 256
ROOT = 'src/main/resources/assets/voley/textures/'
MID_Y = 12          # altura del eje de la boca
DROP = 5            # píxeles que sube cada tapa al abrir

# ---------------------------------------------------------------- color

SHADES = [(54, 62, 72), (65, 73, 83), (79, 86, 93), (95, 100, 103), (136, 138, 134), (180, 179, 170), (194, 193, 184)]
FIN, FIN_EDGE, FIN_TIP = (62, 70, 81), (84, 92, 101), (48, 55, 65)
EYE, GLINT, LINE = (14, 14, 18), (236, 240, 236), (38, 40, 48)
PINK, PINK_DARK, ARCH, THROAT = (140, 84, 90), (106, 58, 70), (208, 188, 176), (50, 20, 30)


def skin(x, y, z):
    """Lomo oscuro, costado gris y vientre claro, en franjas de borde escalonado."""
    xi, yi, zi = int(math.floor(x)) + 64, int(math.floor(y)), int(math.floor(z)) + 128
    h = yi + (0, 0, 1, 1, 0, -1)[(zi // 4) % 6]
    k = 0 if h < 5 else 1 if h < 8 else 2 if h < 11 else 3 if h < 16 else 4 if h < 18 else 5
    r = ph.noise(xi, yi + 64, zi)
    if r > 0.955:
        k = min(6, k + 1)
    elif ph.noise(xi // 2, (yi + 64) // 2, zi // 3, 5) > 0.87:
        k = max(0, k - 1)
    return SHADES[k]


def world(o, pt):
    return pt[0] + o[0], pt[1] + o[1], pt[2] + o[2]


def hide(o):
    return lambda face, i, j, fw, fh, pt: skin(*world(o, pt))


def front_body(o):
    """Delantera del cuerpo: cinco branquias largas y, en la cara de delante, la garganta."""
    def paint(face, i, j, fw, fh, pt):
        x, y, z = world(o, pt)
        if face == 'front':
            if abs(x) > 9 or y < 3 or y > 21:
                return skin(x, y, z)
            if abs(x) < 4 and 6 < y < 18:
                return THROAT
            return ARCH if int(abs(x)) % 3 == 1 else PINK_DARK
        if face in ('west', 'east') and 4 <= y < 20:
            for slit in (-18, -15, -12, -9, -6):
                s = slit + (1 if y > 14 else 0) - (1 if y < 7 else 0)
                if s <= z < s + 1:
                    return LINE
                if s + 1 <= z < s + 2:
                    return SHADES[4] if y > 12 else SHADES[3]
        return skin(x, y, z)
    return paint


def jaw(o, inner=(), eye=False, line=None, nose=False):
    """Mandíbula: piel por fuera, carne en las caras que dan a la boca."""
    def paint(face, i, j, fw, fh, pt):
        x, y, z = world(o, pt)
        if face in inner:
            if face in ('west', 'east'):
                return ARCH if int(math.floor(z)) % 4 == 0 else PINK_DARK
            return PINK if int(math.floor(x)) % 4 else PINK_DARK
        if face in ('west', 'east'):
            if eye:
                a, b = int(math.floor(z)), int(math.floor(y))
                if -32 <= a < -30 and 3 <= b < 5:
                    return GLINT if (a, b) == (-32, 3) else EYE
                if -33 <= a < -29 and 2 <= b < 6:
                    return SHADES[3]
            if line is not None and line <= y < line + 1:
                return LINE
        if nose and face == 'top' and 3 <= abs(x) < 4 and -40 <= z < -39:
            return LINE
        return skin(x, y, z)
    return paint


def box(pivot, x0, y0, z0, x1, y1, z1, factory=hide, *args):
    """Cubo dado en coordenadas del animal, relativo al pivote de su pieza."""
    o = (x0 - pivot[0], y0 - pivot[1], z0 - pivot[2])
    return ph.Cube(o[0], o[1], o[2], x1 - x0, y1 - y0, z1 - z0, factory(pivot, *args))


def part(parent, parent_pivot, name, pivot, rot=(0, 0, 0)):
    p = ph.Part(name, tuple(pivot[k] - parent_pivot[k] for k in range(3)), rot)
    parent.add(p)
    return p


# ---------------------------------------------------------------- aletas: silueta de píxeles con 2 de grosor

def inside(u, v, poly):
    hit = False
    for i in range(len(poly)):
        (u1, v1), (u2, v2) = poly[i], poly[i - 1]
        if (v1 > v) != (v2 > v) and u < (u2 - u1) * (v - v1) / (v2 - v1) + u1:
            hit = not hit
    return hit


def fin(parent, parent_pivot, name, pivot, poly, flat=False, rot=(0, 0, 0)):
    """poly: (z, y) en una aleta vertical; (x, z) en una plana. Relativo al pivote."""
    p = part(parent, parent_pivot, name, pivot, rot)
    us, vs = [q[0] for q in poly], [q[1] for q in poly]
    cells = {(u, v) for u in range(min(us), max(us)) for v in range(min(vs), max(vs))
             if inside(u + 0.5, v + 0.5, poly)}
    far = max(math.hypot(u, v) for u, v in cells)
    ahead = (0, -1) if flat else (-1, 0)          # hacia el morro

    def color(u, v):
        if (u + ahead[0], v + ahead[1]) not in cells:
            return FIN_EDGE
        return FIN_TIP if math.hypot(u, v) > far * 0.72 else FIN

    # Se corta en tiras: por la x en las planas (la punta va hacia fuera), por la y en las verticales.
    across = 0 if flat else 1
    runs = []
    for line in sorted({c[across] for c in cells}):
        along = sorted(c[1 - across] for c in cells if c[across] == line)
        start = prev = along[0]
        for a in along[1:] + [None]:
            if a is None or a != prev + 1:
                runs.append((line, start, prev + 1))
                if a is not None:
                    start = a
            prev = a if a is not None else prev
    merged = []
    for line, a, b in runs:
        for m in merged:
            if m[1] == line and m[2] == a and m[3] == b:
                m[1] = line + 1
                break
        else:
            merged.append([line, line + 1, a, b])

    for l0, l1, a, b in merged:
        def paint(face, i, j, fw, fh, pt):
            x, y, z = pt
            u, v = (x, z) if flat else (z, y)
            cu, cv = int(math.floor(min(max(u, -99), 99))), int(math.floor(v))
            if (cu, cv) not in cells:       # cantos: se toma la celda de al lado
                cu, cv = min(cells, key=lambda c: (c[0] + 0.5 - u) ** 2 + (c[1] + 0.5 - v) ** 2)
            return color(cu, cv)
        if flat:
            p.cubes.append(ph.Cube(l0, -1, a, l1 - l0, 2, b - a, paint))
        else:
            p.cubes.append(ph.Cube(-1, l0, a, 2, l1 - l0, b - a, paint))
    return p


# ---------------------------------------------------------------- modelo

def build():
    root = ph.Part('root')
    zero = (0, 0, 0)
    mid = (0, MID_Y, -4)
    body = part(root, zero, 'body', mid)
    body.cubes += [box(mid, -10, 2, -20, 10, 22, 14, front_body), box(mid, -7, 0, -14, 7, 2, 10)]

    # ---- boca
    hp = (0, MID_Y, -20)
    head = part(body, mid, 'head', hp)
    head.cubes += [box(hp, -10, 2, -36, 10, 7, -20, jaw, ('bottom',), True, 6),
                   box(hp, -7, 3, -42, 7, 7, -36, jaw, ('bottom',), False, 6, True),
                   box(hp, -4, 3, -47, 4, 6, -42, jaw)]
    lower = part(body, mid, 'jaw', hp)
    lower.cubes.append(box(hp, -10, 17, -34, 10, 22, -20, jaw, ('top',)))
    lp = (0, 17, -34)
    lip = part(lower, hp, 'lip', lp)
    lip.cubes.append(box(lp, -8, 7, -34, 8, 17, -32, jaw, ('back',)))
    for side, name, face in ((1, 'wallL', 'west'), (-1, 'wallR', 'east')):
        wp = (side * 9, MID_Y, -20)
        wall = part(body, mid, name, wp)
        a, b = sorted((side * 8, side * 10))
        wall.cubes.append(box(wp, a, 7, -34, b, 17, -20, jaw, (face,)))

    # ---- aletas del cuerpo
    fin(body, mid, 'dorsal', (0, 0, 6),
        [(-10, 1), (-6, -9), (-1, -18), (3, -23), (7, -23), (6, -16), (6, -7), (11, 1)])
    for side, name in ((1, 'finL'), (-1, 'finR')):
        shape = [(0, -6), (8, -4), (17, 2), (24, 10), (26, 16), (19, 13), (11, 9), (5, 8), (0, 9)]
        fin(body, mid, name, (side * 10, 19, -10), [(side * u, v) for u, v in shape], True, (0, 0, side * 0.45))

    # ---- parte trasera
    rp = (0, MID_Y, 14)
    rear = part(body, mid, 'rear', rp)
    rear.cubes.append(box(rp, -8, 4, 14, 8, 20, 32))
    fin(rear, rp, 'dorsal2', (0, 4, 24), [(-5, 1), (0, -6), (4, -6), (3, -1), (6, 1)])
    for side, name in ((1, 'pelvicL'), (-1, 'pelvicR')):
        shape = [(0, -3), (7, 2), (9, 7), (4, 5), (0, 6)]
        fin(rear, rp, name, (side * 7, 19, 22), [(side * u, v) for u, v in shape], True, (0, 0, side * 0.6))

    t1 = (0, MID_Y, 32)
    tail1 = part(rear, rp, 'tail1', t1)
    tail1.cubes.append(box(t1, -5, 7, 32, 5, 18, 50))
    fin(tail1, t1, 'anal', (0, 18, 38), [(-4, -1), (1, 6), (5, 6), (3, 1), (6, -1)])

    t2 = (0, MID_Y, 50)
    tail2 = part(tail1, t1, 'tail2', t2)
    tail2.cubes += [box(t2, -3, 9, 50, 3, 15, 64), box(t2, -6, 11, 50, 6, 13, 62)]

    fin(tail2, t2, 'caudal', (0, MID_Y, 64),
        [(-3, -2), (3, -11), (11, -20), (19, -27), (21, -27), (19, -20), (14, -12), (8, -3), (7, 1),
         (10, 7), (14, 18), (10, 16), (3, 8), (-3, 3)])
    return root


# ---------------------------------------------------------------- textura

def paint_all(unique):
    img = Image.new('RGBA', (ph.TEX_W, ph.TEX_H), (0, 0, 0, 0))
    for c in unique:
        for face, (x0, y0, fw, fh) in ph.regions(c).items():
            for j in range(fh):
                for i in range(fw):
                    col = c.paint(face, i, j, fw, fh, ph.point(c, face, i, j, fw, fh))
                    img.putpixel((x0 + i, y0 + j), tuple(col) + (255,))
    return img


# ---------------------------------------------------------------- vista previa (las posturas de SharkModel)

def pose(gape, phase=1.0):
    """Igual que SharkModel.setupAnim. dy se suma al pivote; ys estira en vertical."""
    wave = lambda lag, k: math.sin(phase - lag) * k * 0.7
    return {
        'body/head': {'dy': -DROP * gape}, 'body/jaw': {'dy': DROP * gape},
        'body/jaw/lip': {'ys': 1 - 0.9 * gape},
        'body/wallL': {'ys': 1 + gape}, 'body/wallR': {'ys': 1 + gape},
        'body/rear': {'yr': wave(1.0, 0.12)}, 'body/rear/tail1': {'yr': wave(1.9, 0.18)},
        'body/rear/tail1/tail2': {'yr': wave(2.7, 0.2)}, 'body/rear/tail1/tail2/caudal': {'yr': wave(3.5, 0.28)},
    }


def gather(p, matrix, offset, posed, out, tex):
    q = posed.get(p.path, {})
    offset = offset + matrix @ (np.array(p.pivot, float) + np.array([0, q.get('dy', 0), 0]))
    matrix = matrix @ pv.rot_matrix(p.rot[0], q.get('yr', p.rot[1]), p.rot[2]) @ np.diag([1.0, q.get('ys', 1.0), 1.0])
    for c in p.cubes:
        for verts, uvs in pv.faces(c, ph.TEX_W, ph.TEX_H):
            out.append(((matrix @ verts.T).T + offset, uvs))
    for child in p.children:
        gather(child, matrix, offset, posed, out, tex)


def sheet(root, tex, path):
    pv.gather = gather

    def view(gape, yaw, pitch, zoom, center=(0, 12, -8)):
        return pv.render(root, tex, pose(gape), math.radians(yaw), math.radians(pitch), size=(1000, 520),
                         zoom=zoom, center=center)

    views = [('perfil', view(0, 90, 3, 5.4)), ('perfil, boca abierta', view(1, 90, 3, 5.4)),
             ('3/4, boca abierta', view(1, 145, 10, 5.2)), ('frente, boca abierta', view(1, 180, 3, 8, (0, 12, 30))),
             ('3/4, boca cerrada', view(0, 135, 14, 5.2)), ('3/4 trasera', view(0, 40, 22, 5.0))]
    out = Image.new('RGB', (2000, 1560))
    for k, (name, im) in enumerate(views):
        ImageDraw.Draw(im).text((10, 10), name, fill=(0, 0, 0))
        out.paste(im, ((k % 2) * 1000, (k // 2) * 520))
    out.save(path)


# ---------------------------------------------------------------- fondo de la boca (la UI)

def gui():
    img = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    for y in range(166):
        for x in range(176):
            # Arcos branquiales rectos a los lados de la garganta.
            deep = max(0.0, 1 - abs(x - 87.5) / 88)
            base = tuple(int(a + (b - a) * deep) for a, b in zip(PINK, THROAT))
            if x % 12 < 3:
                base = tuple(int(a + (b - a) * deep * 0.8) for a, b in zip(ARCH, THROAT))
            n = int((ph.noise(x // 2, y // 2) - 0.5) * 12)
            img.putpixel((x, y), tuple(max(0, min(255, q + n)) for q in base) + (255,))
    draw.rectangle((0, 0, 175, 165), outline=(34, 38, 46), width=1)
    draw.rectangle((1, 1, 174, 164), outline=(108, 112, 112), width=2)
    slots = [(8 + c * 18, 18 + r * 18) for r in range(3) for c in range(9)]
    slots += [(8 + c * 18, y) for y in (84, 102, 120, 142) for c in range(9)]
    for x, y in slots:
        draw.rectangle((x - 1, y - 1, x + 16, y + 16), fill=(214, 196, 184))
        draw.rectangle((x - 1, y - 1, x + 15, y + 15), fill=(40, 18, 26))
        draw.rectangle((x, y, x + 15, y + 15), fill=(146, 112, 112))
    img.save(ROOT + 'gui/shark_mouth.png')


def main():
    gui()
    root = build()
    unique = ph.pack(root)
    img = paint_all(unique)
    img.save(ROOT + 'entity/basking_shark.png')
    ph.java(root, 'src/main/java/com/voley/SharkMesh.java', 'SharkMesh', 'del tiburón peregrino', 'tools/shark.py')
    print('cubos', len(unique), 'alto usado', max(c.uv[1] + int(c.s[1] + c.s[2]) for c in unique))
    if len(sys.argv) > 2 and sys.argv[1] == '--preview':
        sheet(root, img, sys.argv[2])


if __name__ == '__main__':
    main()
