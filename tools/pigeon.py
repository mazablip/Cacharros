"""Modelo y texturas del pichoncito (cría de paloma).

Genera PigeonChickMesh.java y textures/entity/pigeon_chick.png. Reutiliza las piezas y el
empaquetado de tools/phoenix.py. El modelo va al doble de resolución y el juego lo dibuja reducido, para que la cara
tenga detalle.

Vista previa sin Minecraft:  PYTHONPATH=tools python3 tools/pigeon.py --preview salida.png
"""
import math
import sys
from PIL import Image, ImageDraw
import phoenix
from phoenix import Cube, Part, mirrored, noise

phoenix.TEX_W = phoenix.TEX_H = 128
TEX = 128
ROOT = phoenix.ROOT

BACK = (124, 136, 166)
GREY = (152, 164, 190)
BELLY = (218, 220, 232)
HEAD = (132, 144, 174)
GREEN = (82, 170, 142)
PURPLE = (154, 102, 178)
BAR = (62, 66, 88)
DOWN = (252, 228, 128)
EYE = (32, 18, 34)
WHITE = (255, 255, 255)
PINK = (244, 138, 152)
BEAK = (84, 74, 94)
CERE = (240, 236, 242)
FOOT = (226, 100, 112)


def mix(a, b, k):
    k = max(0.0, min(1.0, k))
    return tuple(int(x + (y - x) * k) for x, y in zip(a, b))


def fluff(col, pt, amount=1.0):
    """Plumón: mechones claros y oscuros."""
    x, y, z = pt
    u = int(math.floor(x + z * 1.7)) + 40
    v = int(math.floor(y * 1.3 + z * 0.6)) + 40
    n = noise(u // 2, (v + (u % 2)) // 2, 7)
    d = (n - 0.5) * 22 * amount
    return tuple(max(0, min(255, int(q + d))) for q in col)


def collar(x, z):
    """Cuello tornasolado: verde y morado."""
    return mix(GREEN, PURPLE, 0.5 + 0.5 * math.sin(x * 0.9 + z * 0.7))


def body_paint(face, i, j, fw, fh, pt):
    x, y, z = pt
    col = mix(BACK, GREY, (y + 5) / 5)
    if z < -2.5 and face != 'top':
        col = mix(col, BELLY, (-2.5 - z) / 2 + (y + 1) / 5)
    if face == 'bottom':
        col = BELLY
    if y < -2.2 and z < 0:
        col = mix(collar(x, z), col, (y + 3.4) / 2)
    # Borde de abajo deshilachado.
    if face in ('front', 'back', 'west', 'east') and j == fh - 1 and (i * 5 + 2) % 3 == 0:
        return None
    return fluff(col, pt)


def head_base(y, z):
    col = mix(HEAD, GREY, (y + 8) / 7)
    if y > -1:
        col = mix(col, collar(y * 2, z), 0.55)
    return col


def head_paint(face, i, j, fw, fh, pt):
    col = head_base(pt[1], pt[2])
    if face == 'bottom':
        col = collar(pt[0], pt[2])
    return fluff(col, pt, 0.8)


def face_paint(face, i, j, fw, fh, pt):
    """Cubo principal de la cabeza: por delante, la cara."""
    if face != 'front':
        return head_paint(face, i, j, fw, fh, pt)
    # Ojos grandes con dos brillos y las esquinas suavizadas.
    for left in (1, 8):
        a, b = i - left, j - 2
        if 0 <= a < 3 and 0 <= b < 3:
            if (a, b) in ((0, 0), (1, 0), (0, 1)):
                return WHITE
            if (a, b) == (2, 2):
                return (168, 130, 170)
            if (a, b) in ((2, 0), (0, 2)):
                return mix(EYE, HEAD, 0.4)
            return EYE
    if j == 5 and i in (1, 2, 9, 10):
        return PINK
    col = head_base(pt[1], pt[2])
    if j in (3, 4, 5, 6) and 4 <= i <= 7:
        col = mix(col, BELLY, 0.45)              # plumón claro alrededor del pico
    return fluff(col, pt, 0.5)


def lid_paint(face, i, j, fw, fh, pt):
    """Ojo cerrado de gusto: un arco."""
    if face != 'front':
        return None
    if (i, j) in ((1, 1), (0, 2), (2, 2)):
        return EYE
    return fluff(head_base(pt[1], pt[2]), pt, 0.3)


def beak_paint(face, i, j, fw, fh, pt):
    if face == 'top':
        return mix(BEAK, WHITE, 0.18)
    return mix(BEAK, EYE, 0.4) if face == 'bottom' else BEAK


def cere_paint(face, i, j, fw, fh, pt):
    return CERE if face in ('top', 'front') else mix(CERE, BEAK, 0.25)


def jaw_paint(face, i, j, fw, fh, pt):
    return (196, 74, 96) if face == 'top' else mix(BEAK, PINK, 0.3)


def leg_paint(face, i, j, fw, fh, pt):
    return mix(FOOT, EYE, 0.3) if face == 'bottom' else (mix(FOOT, WHITE, 0.15) if face == 'top' else FOOT)


def foot_paint(face, i, j, fw, fh, pt):
    if face == 'front' and i == 1:
        return mix(FOOT, EYE, 0.45)              # separación de los dedos
    if face == 'top' and i == 1 and j >= fh - 2:
        return mix(FOOT, EYE, 0.35)
    return leg_paint(face, i, j, fw, fh, pt)


def wing_paint(face, i, j, fw, fh, pt):
    y, z = pt[1], pt[2]
    col = mix(GREY, BELLY, 0.25)
    if face in ('west', 'east'):
        # Las dos franjas oscuras de las palomas.
        if y > 1.5 and (0 < z < 1 or 2 < z < 3):
            col = BAR
        elif z > 4 or (z > 3 and y > 4):
            col = mix(BACK, BAR, 0.6)
        if j == fh - 1 and i % 2 == 1:
            return None
    elif z > 4:
        col = BAR
    return fluff(col, pt, 0.5)


def down_paint(face, i, j, fw, fh, pt, box):
    (ox, oy, oz), (w, h, d) = box
    return mix(mix(HEAD, DOWN, 0.55), DOWN, 2 * (1 - (pt[1] - oy) / h))


down_paint.wants_box = True


def tail_paint(face, i, j, fw, fh, pt, box):
    (ox, oy, oz), (w, h, d) = box
    k = (pt[2] - oz) / d
    if k > 0.85:
        return BELLY
    if k > 0.55:
        return BAR
    return fluff(BACK, pt)


tail_paint.wants_box = True


def build():
    root = Part('root')

    body = root.add(Part('body', (0, 17, 0.5), cubes=[
        Cube(-5, -4, -4.5, 10, 8, 9, body_paint),
        Cube(-4, -5, -3.5, 8, 10, 7, body_paint),
        Cube(-4, -3, -5.5, 8, 7, 11, body_paint)]))

    head = body.add(Part('head', (0, -4, -1.5), cubes=[
        Cube(-6, -8, -5, 12, 8, 10, face_paint),
        Cube(-5, -9, -4, 10, 1, 8, head_paint),
        Cube(-3, -10, -3, 6, 1, 6, head_paint),
        Cube(-5, -7, 5, 10, 6, 1, head_paint),
        Cube(-1, -3, -6.5, 2, 1, 2, beak_paint),
        Cube(-1, -4, -5.6, 2, 1, 1, cere_paint)]))
    head.add(Part('jaw', (0, -2, -5), cubes=[Cube(-1, 0, -1, 2, 1, 1, jaw_paint)]))
    head.add(Part('lids', (0, 0, 0), cubes=[
        Cube(-5, -6, -5.1, 3, 3, 0, lid_paint, 'lid'),
        Cube(2, -6, -5.1, 3, 3, 0, lid_paint, 'lid')]))
    # Dos pelillos de plumón amarillo, los últimos del nido.
    tuft = head.add(Part('tuft', (0, -10, -1), (-0.15, 0, 0.12), [Cube(-0.5, -3, -0.5, 1, 3, 1, down_paint, 'down')]))
    tuft.add(Part('curl', (0, -3, 0), (0, 0, 0.9), [Cube(-0.5, -2, -0.5, 1, 2, 1, down_paint)]))
    head.add(Part('wisp', (1.5, -10, 0.5), (-0.3, 0, 0.7), [Cube(-0.5, -2, -0.5, 1, 2, 1, down_paint)]))

    wing = Part('wingL', (5, -2.5, -0.5), (0, 0, -0.12), [
        Cube(0, 0, -3, 1, 6, 7, wing_paint),
        Cube(0, 1, 4, 1, 3, 2, wing_paint)])
    body.add(wing)
    body.add(mirrored(wing, lambda n: 'wingR'))

    body.add(Part('tail', (0, 0.5, 4.5), (0.4, 0, 0), [Cube(-3, -1, 0, 6, 1, 5, tail_paint)]))

    leg = Part('legL', (2.5, 21, 0), cubes=[Cube(-1, 0, -1, 2, 2, 2, leg_paint)])
    leg.add(Part('footL', (0, 2, 0), cubes=[Cube(-1.5, 0, -3, 3, 1, 4, foot_paint)]))
    root.add(leg)
    root.add(mirrored(leg, lambda n: n.replace('L', 'R')))
    return root


def paint_all(unique):
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    for c in unique:
        w, h, d = c.s
        for face, (x0, y0, fw, fh) in phoenix.regions(c).items():
            if d == 0 and face != 'front':
                continue
            for j in range(fh):
                for i in range(fw):
                    pt = phoenix.point(c, face, i, j, fw, fh)
                    if getattr(c.paint, 'wants_box', False):
                        col = c.paint(face, i, j, fw, fh, pt, box=(c.o, c.s))
                    else:
                        col = c.paint(face, i, j, fw, fh, pt)
                    if col:
                        img.putpixel((x0 + i, y0 + j), col + (255,))
    return img


# ---------------------------------------------------------------- vista previa (posturas de PhoenixChickModel)

def pose(resting=False, flying=False, blink=False):
    p = {}
    if not resting and not blink:
        p['body/head/lids'] = {'hide': True}
    if resting:
        p['legL'] = {'hide': True}
        p['legR'] = {'hide': True}
        p['body'] = {'y': 19}
        p['body/head'] = {'y': -3, 'xr': 0.12, 'zr': 0.18}
    if flying:
        p['body/wingL'] = {'zr': -1.6}
        p['body/wingR'] = {'zr': 1.6}
        p['body/head/jaw'] = {'xr': 0.5}
    return p


def sheet(root, tex, path):
    import phoenix_preview as pv
    views = [('3/4', pv.render(root, tex, pose(), math.radians(150), math.radians(14), zoom=15, center=(0, 11, 0))),
             ('frente', pv.render(root, tex, pose(), math.radians(180), math.radians(6), zoom=15, center=(0, 11, 0))),
             ('perfil', pv.render(root, tex, pose(), math.radians(90), math.radians(6), zoom=15, center=(0, 11, 0))),
             ('atras', pv.render(root, tex, pose(), math.radians(35), math.radians(25), zoom=15, center=(0, 11, 0))),
             ('dormido', pv.render(root, tex, pose(resting=True), math.radians(160), math.radians(14), zoom=15,
                                   center=(0, 11, 0))),
             ('aleteo', pv.render(root, tex, pose(flying=True), math.radians(165), math.radians(10), zoom=15,
                                  center=(0, 11, 0)))]
    w, h = views[0][1].size
    out = Image.new('RGB', (w * 3, h * 2))
    for k, (name, im) in enumerate(views):
        ImageDraw.Draw(im).text((8, 8), name, fill=(0, 0, 0))
        out.paste(im, ((k % 3) * w, (k // 3) * h))
    out.save(path)


def main():
    root = build()
    unique = phoenix.pack(root)
    img = paint_all(unique)
    img.save(ROOT + 'entity/pigeon_chick.png')
    phoenix.java(root, 'src/main/java/com/voley/PigeonChickMesh.java', 'PigeonChickMesh', 'del pichoncito',
                 'tools/pigeon.py')
    if len(sys.argv) > 2 and sys.argv[1] == '--preview':
        sheet(root, img, sys.argv[2])


if __name__ == '__main__':
    main()
