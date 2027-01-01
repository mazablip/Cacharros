"""Modelo y textura del tiburón peregrino.

Una sola descripción de las piezas genera:
  - src/main/java/com/voley/SharkMesh.java (la geometría, la anima SharkModel),
  - textures/entity/basking_shark.png.

Coordenadas de modelo (píxeles): y hacia abajo, suelo en y=24, frente hacia -z, +x es la izquierda.
Las piezas se describen en coordenadas del animal entero; el pivote de cada una se resta al construirlas,
y así las manchas de la piel continúan de una pieza a la siguiente.

Vista previa sin compilar Minecraft:  PYTHONPATH=tools python3 tools/shark.py --preview salida.png
"""
import math
import sys
import numpy as np
from PIL import Image, ImageDraw

import phoenix as ph
import phoenix_preview as pv

ph.TEX_W, ph.TEX_H = 512, 256
ROOT = 'src/main/resources/assets/voley/textures/'


# ---------------------------------------------------------------- color

def mix(a, b, k):
    k = max(0.0, min(1.0, k))
    return tuple(int(x + (y - x) * k) for x, y in zip(a, b))


def value(x, y, z):
    """Ruido suave entre 0 y 1."""
    ix, iy, iz = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = (q * q * (3 - 2 * q) for q in (x - ix, y - iy, z - iz))
    total = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (fx if dx else 1 - fx) * (fy if dy else 1 - fy) * (fz if dz else 1 - fz)
                total += w * ph.noise(ix + dx + 64, iy + dy + 64, iz + dz + 64)
    return total


BACK, SIDE, FLANK, BELLY = (40, 47, 55), (78, 82, 82), (116, 112, 102), (188, 182, 168)


def skin(x, y, z):
    """Piel: lomo oscuro, costados pardos con vetas y vientre claro."""
    wave = (value(x / 9, y / 9, z / 9) - 0.5) * 7
    h = y + wave
    if h < 5:
        col = mix(BACK, SIDE, (h + 4) / 9)
    elif h < 15:
        col = mix(SIDE, FLANK, (h - 5) / 10)
    else:
        col = mix(FLANK, BELLY, (h - 15) / 6)
    # Manchas grandes y vetas a lo largo del cuerpo.
    blot = value(x / 5, y / 4, z / 8)
    if h < 19:
        if blot > 0.62:
            col = mix(col, (150, 140, 120), (blot - 0.62) * 2.2)
        elif blot < 0.36:
            col = mix(col, (26, 30, 38), (0.36 - blot) * 2.0)
        streak = value(x / 3, y / 1.6, z / 13)
        if streak > 0.68:
            col = mix(col, (164, 156, 140), (streak - 0.68) * 1.7)
    # Pecas claras y cicatrices.
    if ph.noise(x * 3, y * 3, z * 3) > 0.975 and h < 17:
        col = mix(col, (186, 180, 166), 0.55)
    return col


# ---------------------------------------------------------------- pintores (reciben el desplazamiento de la pieza)

def hide(o):
    def paint(face, i, j, fw, fh, pt):
        return skin(pt[0] + o[0], pt[1] + o[1], pt[2] + o[2])
    return paint


def gills(o):
    """Piel con las cinco branquias enormes, que casi rodean la cabeza."""
    def paint(face, i, j, fw, fh, pt):
        x, y, z = (pt[k] + o[k] for k in range(3))
        col = skin(x, y, z)
        if face in ('west', 'east', 'bottom') or (face == 'top' and abs(x) > 6):
            curve = z - ((y - 10) ** 2) / 60 if face != 'bottom' else z - 2.8
            for slit in (-28, -25, -22, -19, -16):
                d = curve - (slit - 1.5)
                if y > -1 and -0.6 <= d < 0.6:
                    return mix((52, 22, 28), (20, 14, 20), ph.noise(x, y, z))
                if y > -1 and 0.6 <= d < 1.6:
                    return mix(col, (180, 172, 160), 0.3)
        return col
    return paint


def mouth_inside(x, y, z):
    """Dentro de la boca: arcos branquiales claros sobre carne oscura."""
    deep = max(0.0, min(1.0, (z + 54) / 22))  # 0 en los labios, 1 en la garganta
    base = mix((150, 104, 104), (44, 20, 30), deep)
    arch = (z + abs(x) * 0.25 + abs(y - 13) * 0.45) % 4
    if arch < 1:
        base = mix((224, 208, 190), (120, 88, 90), deep)
    elif arch < 2 and ph.noise(x, y, z) > 0.5:
        base = mix(base, (196, 168, 156), 0.5 * (1 - deep))
    return base


def head_part(o, inner, lip_y):
    """Cabeza: piel por fuera, boca en las caras de dentro, labio, ojo y orificio nasal."""
    def paint(face, i, j, fw, fh, pt):
        x, y, z = (pt[k] + o[k] for k in range(3))
        if face in inner:
            return mouth_inside(x, y, z)
        if face == 'front' and z > -52.5 and z < -51.5 and lip_y is None:
            return mouth_inside(x, y, z)
        if face in ('west', 'east'):
            ey, ez = y - 2.5, z + 49
            if abs(ey) < 1.2 and abs(ez) < 1.2:
                return (236, 240, 232) if (ey < 0 and ez < 0) else (10, 12, 16)
            if abs(ey) < 2.4 and abs(ez) < 2.4:
                return (168, 158, 136)
            if abs(y - 2) < 0.7 and abs(z + 55) < 0.7:
                return (20, 20, 26)
        col = skin(x, y, z)
        if lip_y is not None and face not in ('top', 'bottom') and abs(y - lip_y) < 1.1:
            return mix(col, (206, 196, 182), 0.65)
        return col
    return paint


def throat(o):
    """Fondo de la garganta: anillos de branquias que se pierden en lo oscuro."""
    def paint(face, i, j, fw, fh, pt):
        x, y = pt[0] + o[0], pt[1] + o[1]
        if face != 'front':
            return skin(x, y, pt[2] + o[2])
        if y < 6 or y > 21 or abs(x) > 11:
            return skin(x, y, pt[2] + o[2])
        r = math.hypot(x / 1.1, (y - 13.5) * 1.35)
        col = mix((22, 8, 16), (120, 70, 78), (r - 2) / 10)
        if int(r) % 3 == 0 and r > 3:
            col = mix(col, (222, 204, 188), 0.35 + r / 22)
        if abs(x) < 0.8:
            col = mix(col, (40, 16, 24), 0.6)
        return col
    return paint


def cheek(o):
    """Membrana lateral de la boca: un triángulo que se estira al abrirla."""
    def paint(face, i, j, fw, fh, pt):
        z = pt[2] + o[2]
        k = (-32 - z) / 20  # 0 atrás, 1 delante
        if (j + 0.5) / fh > k + 0.2:
            return None
        # Por fuera es piel, con pliegues.
        return mix(skin(11, 13, z), (40, 36, 42), 0.35 if j % 4 == 0 else 0.0)
    return paint


def fin(o, axis):
    """Aleta: más oscura hacia la punta y con radios; el borde de ataque, claro."""
    def paint(face, i, j, fw, fh, pt):
        x, y, z = (pt[k] + o[k] for k in range(3))
        col = skin(x, min(y, 9) if axis != 'x' else 6, z)
        if axis == 'x':
            far = (abs(x) - 13) / 22
            if face == 'bottom':
                col = mix((170, 164, 152), (60, 62, 68), far)
        elif axis == 'up':
            far = (-5 - y) / 22
        else:
            far = abs(y - 9) / 30
        col = mix(col, (24, 28, 36), far * 0.75)
        if axis != 'x' and int(z - abs(y) * 0.5) % 4 == 0:
            col = mix(col, (130, 126, 116), 0.18)
        if face == 'front':
            col = mix(col, (150, 148, 140), 0.35)
        return col
    return paint


# ---------------------------------------------------------------- modelo

def box(pivot, x0, y0, z0, x1, y1, z1, factory, *args):
    """Cubo dado en coordenadas del animal, relativo al pivote de su pieza."""
    o = (x0 - pivot[0], y0 - pivot[1], z0 - pivot[2])
    return ph.Cube(o[0], o[1], o[2], x1 - x0, y1 - y0, z1 - z0, factory(pivot, *args))


def part(parent, parent_pivot, name, pivot, rot=(0, 0, 0)):
    p = ph.Part(name, tuple(pivot[k] - parent_pivot[k] for k in range(3)), rot)
    parent.add(p)
    return p


def build():
    root = ph.Part('root')
    zero = (0, 0, 0)

    # ---- cuerpo central
    mid = (0, 10, -6)
    body = part(root, zero, 'body', mid)
    body.cubes += [box(mid, -14, -2, -18, 14, 21, 8, hide), box(mid, -11, -5, -18, 11, 24, 8, hide)]

    # ---- branquias y garganta (delante del cuerpo)
    gp = (0, 10, -18)
    neck = part(body, mid, 'gills', gp)
    neck.cubes += [box(gp, -13, -3, -32, 13, 22, -18, gills), box(gp, -10, -5, -32, 10, 25, -18, gills),
                   box(gp, -11, 6, -32.2, 11, 21, -31.2, throat)]

    # ---- mandíbula de arriba: hocico cónico
    hp = (0, 6, -31)
    head = part(neck, gp, 'head', hp)
    head.cubes += [
        box(hp, -12, -2, -52, 12, 7, -31, head_part, ('bottom',), 6),
        box(hp, -9, -4, -46, 9, -2, -31, head_part, (), None),
        box(hp, -9, -1, -58, 9, 6, -52, head_part, ('bottom',), 5),
        box(hp, -6, 0, -63, 6, 5, -58, head_part, (), 4),
        box(hp, -3, 1, -67, 3, 4, -63, head_part, (), None),
    ]
    # ---- mandíbula de abajo: una pala con su suelo y sus paredes
    jp = (0, 17, -31)
    jaw = part(neck, gp, 'jaw', jp)
    jaw.cubes += [
        box(jp, -12, 18, -52, 12, 23, -31, head_part, ('top',), 19),
        box(jp, -9, 23, -48, 9, 25, -31, hide),
        box(jp, 10, 7, -52, 12, 18, -31, head_part, ('west',), 8),
        box(jp, -12, 7, -52, -10, 18, -31, head_part, ('east',), 8),
        box(jp, -10, 19, -54, 10, 22, -52, head_part, ('top',), 19),
    ]
    for side, name in ((1, 'cheekL'), (-1, 'cheekR')):
        cp = (side * 11, 7, -31)
        c = part(neck, gp, name, cp)
        c.cubes.append(box(cp, side * 11, 7, -51, side * 11, 20, -31, cheek))

    # ---- aleta dorsal, alta y triangular (rodajas de 2 px para que el filo salga suave)
    dp = (0, -5, -2)
    dorsal = part(body, mid, 'dorsal', dp)
    for k in range(10):
        half = 1.5 if k < 5 else 1
        dorsal.cubes.append(box(dp, -half, -7 - 2 * k, round(-1 + 1.9 * k), half, -5 - 2 * k,
                                round(21 + 0.45 * k - (k == 9) * 3), fin, 'up'))
    # ---- pectorales largas, caídas hacia los lados
    for side, name in ((1, 'finL'), (-1, 'finR')):
        fp = (side * 13, 18, -14)
        f = part(body, mid, name, fp, (0, -side * 0.12, side * 0.42))
        for k in range(12):
            a, b = side * (13 + 2 * k), side * (15 + 2 * k)
            f.cubes.append(box(fp, min(a, b), 17 if k < 6 else 17.5, round(-16 + 1.6 * k), max(a, b),
                               20 if k < 6 else 19.5, round(1 + 0.75 * k), fin, 'x'))

    # ---- parte trasera
    rp = (0, 10, 8)
    rear = part(body, mid, 'rear', rp)
    rear.cubes += [box(rp, -11, 0, 8, 11, 19, 28, hide), box(rp, -8, -3, 8, 8, 22, 28, hide)]
    for side, name in ((1, 'pelvicL'), (-1, 'pelvicR')):
        pp = (side * 7, 21, 16)
        f = part(rear, rp, name, pp, (0, 0, side * 0.6))
        for k in range(3):
            a, b = side * (7 + 3 * k), side * (10 + 3 * k)
            f.cubes.append(box(pp, min(a, b), 20, 13 + 2 * k, max(a, b), 22, 23 + k, fin, 'x'))

    t1 = (0, 10, 28)
    tail1 = part(rear, rp, 'tail1', t1)
    tail1.cubes += [box(t1, -7, 3, 28, 7, 16, 44, hide), box(t1, -5, 1, 28, 5, 18, 44, hide)]
    for k in range(3):
        tail1.cubes.append(box(t1, -1, -2 - 2 * k, 32 + 3 * k, 1, 1 - 2 * k if k else 1, 41 + k, fin, 'up'))
        tail1.cubes.append(box(t1, -1, 18 + 2 * k, 33 + 3 * k, 1, 20 + 2 * k, 41 + k, fin, 'tail'))

    t2 = (0, 10, 44)
    tail2 = part(tail1, t1, 'tail2', t2)
    tail2.cubes += [box(t2, -4, 5, 44, 4, 14, 58, hide), box(t2, -7, 8.5, 46, 7, 10.5, 60, hide)]

    # ---- cola en media luna, con el lóbulo de arriba más largo
    tp = (0, 9, 56)
    tail = part(tail2, t2, 'caudal', tp)
    tail.cubes.append(box(tp, -2, 4, 54, 2, 15, 64, fin, 'tail'))
    for k in range(15):
        half = 1.5 if k < 8 else 1
        tail.cubes.append(box(tp, -half, 3 - 2 * k, 55 + round(1.75 * k), half, 5 - 2 * k,
                              68 + round(1.25 * k), fin, 'tail'))
    for k in range(10):
        half = 1.5 if k < 5 else 1
        tail.cubes.append(box(tp, -half, 14 + 2 * k, 55 + round(1.6 * k), half, 16 + 2 * k,
                              66 + round(0.9 * k), fin, 'tail'))
    return root


# ---------------------------------------------------------------- textura

def paint_all(unique):
    img = Image.new('RGBA', (ph.TEX_W, ph.TEX_H), (0, 0, 0, 0))
    for c in unique:
        w, h, d = c.s
        for face, (x0, y0, fw, fh) in ph.regions(c).items():
            if (h == 0 and face != 'top') or (w == 0 and face != 'west'):
                continue
            for j in range(fh):
                for i in range(fw):
                    col = c.paint(face, i, j, fw, fh, ph.point(c, face, i, j, fw, fh))
                    if not col:
                        continue
                    n = int((ph.noise(x0 + i, y0 + j) - 0.5) * 11)
                    img.putpixel((x0 + i, y0 + j), tuple(max(0, min(255, q + n)) for q in col) + (255,))
    return img


# ---------------------------------------------------------------- vista previa (las posturas de SharkModel)

def gather(p, matrix, offset, pose, out, tex):
    q = pose.get(p.path, {})
    pivot = np.array(p.pivot, float)
    rot = [q.get('xr', p.rot[0]), q.get('yr', p.rot[1]), q.get('zr', p.rot[2])]
    offset = offset + matrix @ pivot
    matrix = matrix @ pv.rot_matrix(*rot) @ np.diag([1.0, q.get('ys', 1.0), 1.0])
    for c in p.cubes:
        for verts, uvs in pv.faces(c, *tex):
            out.append(((matrix @ verts.T).T + offset, uvs))
    for child in p.children:
        gather(child, matrix, offset, pose, out, tex)


def swim_pose(phase, amount, mouth):
    """Igual que SharkModel.setupAnim."""
    wave = lambda lag, k: math.sin(phase - lag) * k * amount
    jaw = mouth * 0.55
    pose = {
        'body': {'yr': wave(0.0, 0.05)},
        'body/gills': {'yr': -wave(-0.6, 0.06)},
        'body/gills/head': {'xr': -mouth * 0.13},
        'body/gills/jaw': {'xr': jaw},
        'body/rear': {'yr': wave(1.0, 0.14)},
        'body/rear/tail1': {'yr': wave(1.9, 0.22)},
        'body/rear/tail1/tail2': {'yr': wave(2.7, 0.26)},
        'body/rear/tail1/tail2/caudal': {'yr': wave(3.5, 0.36)},
        'body/dorsal': {'zr': wave(1.2, 0.04)},
    }
    gap = max(0.02, math.sin(jaw) * 20 / 13)
    pose['body/gills/cheekL'] = {'ys': gap}
    pose['body/gills/cheekR'] = {'ys': gap}
    return pose


def sheet(root, tex, path):
    pv.gather = gather
    closed, open_ = swim_pose(1.0, 0.8, 0.0), swim_pose(1.0, 0.8, 1.0)
    view = lambda pose, yaw, pitch, zoom, center=(0, 14, -2): pv.render(
        root, tex, pose, math.radians(yaw), math.radians(pitch), size=(700, 440), zoom=zoom, center=center)
    views = [
        ('perfil', view(closed, 90, 2, 4.0)),
        ('3/4 boca abierta', view(open_, 142, 10, 3.8)),
        ('frente boca abierta', view(open_, 180, 6, 5.5, (0, 10, 30))),
        ('desde arriba', view(swim_pose(2.4, 1.0, 0.0), 90, 85, 3.8)),
        ('3/4 trasera', view(closed, 38, 18, 3.6)),
        ('perfil boca abierta', view(open_, 90, 2, 4.0)),
    ]
    w, h = views[0][1].size
    out = Image.new('RGB', (w * 2, h * 3))
    for k, (name, im) in enumerate(views):
        ImageDraw.Draw(im).text((8, 8), name, fill=(0, 0, 0))
        out.paste(im, ((k % 2) * w, (k // 2) * h))
    out.save(path)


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
            n = int((ph.noise(x // 2, y // 2) - 0.5) * 12)
            img.putpixel((x, y), tuple(max(0, min(255, q + n)) for q in col) + (255,))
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
    print('cubos', len(unique), 'alto usado', max(c.uv[1] + int(math.ceil(c.s[1])) + int(math.ceil(c.s[2])) for c in unique))
    if len(sys.argv) > 2 and sys.argv[1] == '--preview':
        sheet(root, img, sys.argv[2])


if __name__ == '__main__':
    main()
