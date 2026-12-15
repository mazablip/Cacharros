#!/usr/bin/env python3
"""Fuente única del modelo del dragón: genera DragonModelData.java y sus texturas."""
import math, os, random
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
JAVA = os.path.join(ROOT, 'src/main/java/com/cacharros/DragonModelData.java')
TEX = os.path.join(ROOT, 'src/main/resources/assets/cacharros/textures/entity')
SIZE = 256
random.seed(3)

parts = []                     # (nombre, padre, pivote, rotación, cajas)
def part(name, parent, pivot, boxes=(), rot=(0, 0, 0)):
    parts.append((name, parent, pivot, rot, list(boxes)))
def box(mat, x, y, z, w, h, d, mirror=False):
    return (mat, (x, y, z), (w, h, d), mirror)

# ---------- torso ----------
body = [box('scale', -7, -6, -12, 14, 12, 24), box('scale', -8, -6.5, -13, 16, 13, 10),
        box('belly', -5, 6, -11, 10, 1, 22)]
part('body', None, (0, 6, 0), body)
for i, z in enumerate((-9, -4, 7)):
    part(f'back_spike{i}', 'body', (0, -6, z), [box('horn', -0.5, -4, -1, 1, 4, 3)], (-0.25, 0, 0))
part('saddle', 'body', (0, -6, -1), [box('leather', -5, -1.5, -4, 10, 2, 8), box('leather', -4, -3, 2, 8, 2, 2),
     box('leather', -1, -3, -4.5, 2, 2, 2), box('leather', -8.4, 0, -1, 1, 11, 2), box('leather', 7.4, 0, -1, 1, 11, 2),
     box('gold', -8.8, 7, -1.5, 1, 3, 3), box('gold', 7.8, 7, -1.5, 1, 3, 3)])

# ---------- cuello y cabeza ----------
prev, pz = 'body', (0, -3, -12)
for i, w in enumerate((8, 7, 6), 1):
    h = w / 2
    part(f'neck{i}', prev, pz, [box('scale', -h, -h, -8, w, w, 9), box('belly', -h + 1, h, -8, w - 2, 1, 9),
         box('horn', -0.5, -h - 3, -6, 1, 3, 3)])
    prev, pz = f'neck{i}', (0, 0, -7.5)
part('head', 'neck3', pz, [
    box('head', -5, -5, -8, 10, 8, 9), box('head', -4, -2.5, -17, 8, 4, 9),
    box('head', -3.5, -3.5, -17, 2, 1, 3), box('head', 1.5, -3.5, -17, 2, 1, 3),      # ollares
    box('dark', -5.5, -4, -8, 3, 1, 5), box('dark', 2.5, -4, -8, 3, 1, 5),            # cejas
    box('tooth', -3.8, 1.5, -16.5, 1, 2, 8), box('tooth', 2.8, 1.5, -16.5, 1, 2, 8),
    box('tooth', -2.5, 1.5, -16.8, 5, 1, 1),
    box('eye', -5.3, -3, -7, 1, 2, 3), box('eye', 4.3, -3, -7, 1, 2, 3)])
part('lids', 'head', (0, 0, 0), [box('head', -5.5, -3.2, -7.2, 1, 3, 4), box('head', 4.5, -3.2, -7.2, 1, 3, 4)])
part('jaw', 'head', (0, 1.5, -3), [box('head', -4, 0, -13, 8, 2, 13), box('tooth', -3.4, -1, -12.5, 1, 1, 7),
     box('tooth', 2.4, -1, -12.5, 1, 1, 7), box('mouth', -3, -0.2, -12, 6, 1, 11), box('horn', -1, 2, -11, 2, 2, 2)])
for side, s in (('left', 1), ('right', -1)):
    part(f'{side}_horn', 'head', (3.2 * s, -4.5, -2), [box('horn', -1.5, -1.5, 0, 3, 3, 8)], (0.45, 0.28 * s, 0))
    part(f'{side}_horn_tip', f'{side}_horn', (0, 0, 7.5), [box('horn', -1, -1, 0, 2, 2, 7)], (0.35, 0, 0))
    part(f'{side}_frill', 'head', (4.8 * s, 0, -1), [box('membrane', 0, -3, 0, 0, 7, 7)], (0, 0.55 * s, 0))

# ---------- detalles ----------
for i, z in enumerate((-12, -1, 10)):
    part(f'side_scute{i}', 'body', (0, -5, z), [box('horn', -7.5, -1.5, 0, 2, 2, 3), box('horn', 5.5, -1.5, 0, 2, 2, 3)],
         (-0.2, 0, 0))
part('chest_plate', 'body', (0, 3, -13), [box('belly', -5, -5, -1, 10, 8, 1), box('gold', -1, -3, -1.5, 2, 2, 1)])
for i, w in enumerate((8, 7, 6), 1):
    h = w / 2
    part(f'neck{i}_fin', f'neck{i}', (0, -h, -2), [box('membrane', 0, -5, -1, 0, 5, 6)], (-0.35, 0, 0))
part('tongue', 'jaw', (0, -0.3, -4), [box('tongue', -1.5, -0.5, -7, 3, 1, 8), box('tongue', -1.5, -0.5, -9, 1, 1, 2),
     box('tongue', 0.5, -0.5, -9, 1, 1, 2)])
part('fangs', 'head', (0, 1.5, -16), [box('tooth', -3.6, 0, -0.6, 1, 3, 1), box('tooth', 2.6, 0, -0.6, 1, 3, 1)])
part('crest', 'head', (0, -5, -5), [box('horn', -0.5, -3, 0, 1, 3, 2), box('horn', -0.5, -2, 3, 1, 2, 2)], (-0.3, 0, 0))
for side, s in (('left', 1), ('right', -1)):
    part(f'{side}_cheek', 'head', (4.5 * s, 1, -3), [box('horn', -0.5, -0.5, 0, 1, 1, 6)], (-0.1, 0.55 * s, 0))
    part(f'{side}_chin', 'jaw', (3.2 * s, 2, -5), [box('horn', -0.5, -0.5, 0, 1, 1, 5)], (-0.35, 0.3 * s, 0))
    part(f'{side}_small_horn', 'head', (4.2 * s, -3, -1), [box('horn', -1, -1, 0, 2, 2, 6)], (0.15, 0.6 * s, 0))

# ---------- alas (tres tramos con membrana) ----------
for side, s in (('left', 1), ('right', -1)):
    m = s < 0
    def bx(mat, x, y, z, w, h, d):          # reflejo para el ala derecha
        return box(mat, x if s > 0 else -x - w, y, z, w, h, d, m)
    part(f'{side}_wing', 'body', (7 * s, -3, -8), [bx('bone', 0, -2, -2, 17, 4, 4), bx('wing_a', 0, 0, 1, 16, 0, 22)])
    part(f'{side}_forearm', f'{side}_wing', (16 * s, 0, 0),
         [bx('bone', 0, -1.5, -1.5, 18, 3, 3), bx('wing_b', 0, 0.05, 1, 17, 0, 22),
          bx('horn', -1, -2.5, -4, 2, 2, 3)])
    part(f'{side}_hand', f'{side}_forearm', (17 * s, 0, 0),
         [bx('bone', 0, -1, -1, 24, 2, 2), bx('wing_c', 0, 0.1, 0.5, 24, 0, 22), bx('horn', -1, -1.5, -5, 2, 2, 4)])
    part(f'{side}_finger1', f'{side}_hand', (0, 0, 0), [bx('bone', 0, -0.6, -0.5, 21, 1, 1)], (0, -0.42 * s, 0))
    part(f'{side}_finger2', f'{side}_hand', (0, 0, 0), [bx('bone', 0, -0.4, -0.5, 18, 1, 1)], (0, -0.85 * s, 0))

for side, s in (('left', 1), ('right', -1)):
    part(f'{side}_elbow', f'{side}_forearm', (0, -1, 0), [box('horn', -0.5, -1, 1, 1, 1, 5)], (0.35, -0.25 * s, 0))

# ---------- patas ----------
for name, px, pyz, tw, th, td in (('front', 7, (10, -8), 5, 6, 6), ('hind', 7.5, (9, 8), 6, 7, 8)):
    for side, s in (('left', 1), ('right', -1)):
        n = f'{side}_{name}'
        part(f'{n}_leg', None, (px * s, pyz[0], pyz[1]), [box('scale', -tw / 2, -3, -td / 2, tw, th + 4, td)])
        part(f'{n}_shin', f'{n}_leg', (0, th, 0), [box('scale', -2, -1, -2, 4, 8, 4)])
        part(f'{n}_foot', f'{n}_shin', (0, 6, 0), [box('dark', -2.5, 0, -5, 5, 2, 7),
             box('horn', -2.5, 0.5, -7, 1, 1, 2), box('horn', -0.5, 0.5, -7, 1, 1, 2), box('horn', 1.5, 0.5, -7, 1, 1, 2)])

for name in ('left_front', 'right_front', 'left_hind', 'right_hind'):
    part(f'{name}_spur', f'{name}_shin', (0, 0, 2), [box('horn', -0.5, -1, 0, 1, 1, 4)], (0.5, 0, 0))

# ---------- cola ----------
prev, pz = 'body', (0, -2, 11)
for i, (w, h) in enumerate(((10, 9), (8, 7), (7, 6), (5, 5), (4, 4), (3, 3)), 1):
    part(f'tail{i}', prev, pz, [box('scale', -w / 2, -h / 2, 0, w, h, 10), box('belly', -w / 2 + 1, h / 2, 0, w - 2, 1, 10),
         box('horn', -0.5, -h / 2 - 2.5, 3, 1, 3, 3)])
    prev, pz = f'tail{i}', (0, 0, 9)
part('tail_tip', 'tail6', (0, 0, 9), [box('spade', -7, 0, -1, 14, 0, 14), box('horn', -0.5, -0.5, 0, 1, 1, 12)])

for i in (4, 5):
    part(f'tail{i}_fins', f'tail{i}', (0, 0, 2), [box('spade', -7, 0, 0, 5, 0, 7), box('spade', 2, 0, 0, 5, 0, 7)])

# ---------- empaquetado de UV ----------
def uv_size(dim):
    w, h, d = (int(math.ceil(v)) for v in dim)
    return 2 * (w + d), d + h
cache, order = {}, []
for p in parts:
    for mat, pos, dim, mirror in p[4]:
        key = (mat, dim)
        if key not in cache:
            cache[key] = None
            order.append(key)
order.sort(key=lambda k: (-uv_size(k[1])[1], -uv_size(k[1])[0]))
shelves = []                   # [y, alto, x usado]
top = 0
for key in order:
    w, h = uv_size(key[1])
    for sh in shelves:
        if h <= sh[1] and sh[2] + w <= SIZE:
            cache[key] = (sh[2], sh[0]); sh[2] += w
            break
    else:
        cache[key] = (0, top); shelves.append([top, h, w]); top += h
assert top <= SIZE, top

# ---------- pintura ----------
img = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
eyes = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
glow = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
def cl(v): return max(0, min(255, int(v)))
def col(c, f=1.0, n=0):
    d = random.randint(-n, n) if n else 0
    return (cl(c[0] * f + d), cl(c[1] * f + d), cl(c[2] * f + d), 255)
def mix(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

def pixel(mat, face, i, j, fw, fh):
    """color de un píxel según el material y la cara"""
    v = j / max(1, fh - 1)
    if mat in ('scale', 'head', 'dark'):
        base = {'scale': (150, 34, 38), 'head': (158, 38, 40), 'dark': (74, 22, 30)}[mat]
        row = j // 3
        sx, sy = (i + (row % 2) * 2) % 4, j % 3
        f = 1.0
        if sy == 2: f = 0.68 if sx in (1, 2) else 0.82      # borde de la escama
        elif sx == 0: f = 0.8
        elif sy == 0 and sx in (1, 2): f = 1.2
        if face in ('left', 'right', 'front', 'back'): f *= 1.08 - 0.3 * v
        if face == 'top':
            base = mix(base, (86, 18, 30), 0.55 if abs(i - fw / 2) < fw / 5 else 0.15)
        return col(base, f, 5)
    if mat == 'belly':
        base = (226, 170, 78)
        f = 0.7 if j % 4 == 3 else (1.14 if j % 4 == 0 else 1.0)
        return col(base, f * (0.9 if i in (0, fw - 1) else 1), 4)
    if mat == 'horn':
        t = i / max(1, fw - 1) if face in ('left', 'right') else v
        return col(mix((236, 224, 192), (132, 108, 84), min(1, t * 0.9)), 0.82 if (i + j) % 5 == 0 else 1, 4)
    if mat == 'bone':
        return col((96, 26, 32), 1.15 if j % 3 == 0 else (0.8 if i % 6 == 5 else 1), 6)
    if mat == 'tooth':
        if face in ('left', 'right') and j == fh - 1 and i % 2: return (0, 0, 0, 0)
        return col((244, 240, 220), 0.85 if i % 2 else 1, 3)
    if mat == 'tongue':
        return col((196, 60, 92), 0.8 if i == fw // 2 else 1, 6)
    if mat == 'mouth':
        return col((110, 26, 44), 1, 8)
    if mat == 'leather':
        edge = i in (0, fw - 1) or j in (0, fh - 1)
        return col((108, 68, 36), 0.62 if edge else (1.2 if (i + j) % 7 == 0 else 1), 6)
    if mat == 'gold':
        return col((238, 190, 66), 1.2 if j == 0 else 0.9, 8)
    if mat == 'eye':
        if face in ('left', 'right'):
            return col((30, 8, 0)) if i == fw // 2 else col((255, 196, 32), 1.1 if j == 0 else 0.92)
        return col((40, 8, 8))
    return col((200, 40, 200))

def membrane(mat, x, y, w, d):
    """membrana con gradiente, venas y borde trasero festoneado; y=0 es el borde delantero"""
    for i in range(w):
        t = i / max(1, w - 1)
        if mat == 'wing_c':                      # la punta se afila y cuelga entre los dedos
            limit = d * (1 - t ** 1.6 * 0.82) - abs(math.sin(t * math.pi * 3)) * 4
        elif mat == 'spade':
            limit = d * (1 - abs(t - 0.5) * 1.7)
        elif mat == 'membrane':
            limit = d - abs(math.sin(t * math.pi * 2)) * 2
        else:
            limit = d - abs(math.sin(t * math.pi * 2)) * 3.5
        for j in range(d):
            if j >= limit: continue
            u = j / max(1, d - 1)
            c = mix((150, 34, 34), (244, 132, 48), u ** 0.8)
            if mat == 'spade': c = mix((96, 20, 30), (200, 56, 40), u)
            # tres nervios que se abren desde el borde delantero
            vein = any(abs(i - (w * k + j * 0.45 * (k + 0.4))) < 0.6 for k in (0.08, 0.38, 0.68)) and j > 1
            f = 0.72 if vein else 1.0 + 0.08 * math.sin(i * 0.7) * u
            if j >= limit - 1: f = 0.62
            if j <= 1: f = 0.66
            img.putpixel((x + i, y + j), col(c, f, 3))

for (mat, dim), (u, v) in cache.items():
    w, h, d = (int(math.ceil(q)) for q in dim)
    if mat.startswith('wing') or mat in ('membrane', 'spade'):
        if w == 0:                               # plano vertical (collar)
            tmp = [(u, v + d), (u + d, v + d)]
            for ox, oy in tmp:
                for i in range(d):
                    for j in range(h):
                        lim = h * (0.45 + 0.55 * abs(math.cos(i / max(1, d - 1) * math.pi * 1.5)))
                        if j < lim:
                            img.putpixel((ox + i, oy + j), col(mix((124, 30, 34), (236, 120, 44), i / max(1, d - 1)),
                                                             0.65 if i % 3 == 0 else 1, 5))
        else:
            membrane(mat, u + d, v, w, d)
            membrane(mat, u + d + w, v, w, d)
        continue
    faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
             'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
    for face, (x, y, fw, fh) in faces.items():
        light = {'top': 1.12, 'bottom': 0.66, 'front': 1.0, 'back': 0.8, 'left': 0.92, 'right': 0.92}[face]
        for i in range(fw):
            for j in range(fh):
                p = pixel(mat, face, i, j, fw, fh)
                if p[3] == 0: continue
                if mat != 'eye': p = (cl(p[0] * light), cl(p[1] * light), cl(p[2] * light), 255)
                img.putpixel((x + i, y + j), p)
                if mat == 'eye' and face in ('left', 'right', 'front'):
                    eyes.putpixel((x + i, y + j), p)
                if mat == 'mouth':
                    glow.putpixel((x + i, y + j), (255, 140, 30, 255))
                if mat == 'belly' and j % 4 in (2, 3):
                    glow.putpixel((x + i, y + j), (170, 62, 10, 255))

os.makedirs(TEX, exist_ok=True)
img.save(f'{TEX}/dragon.png'); eyes.save(f'{TEX}/dragon_eyes.png'); glow.save(f'{TEX}/dragon_glow.png')

# ---------- Java ----------
def f(v): return f'{v:g}F' if v != int(v) else f'{int(v)}'
def var(n): return 'p_' + n
out = ['package com.cacharros;', '',
       '// GENERADO por tools/dragon_model.py. No editar a mano.',
       'import net.minecraft.client.model.geom.PartPose;',
       'import net.minecraft.client.model.geom.builders.CubeListBuilder;',
       'import net.minecraft.client.model.geom.builders.LayerDefinition;',
       'import net.minecraft.client.model.geom.builders.MeshDefinition;',
       'import net.minecraft.client.model.geom.builders.PartDefinition;', '',
       'final class DragonModelData {', '    static LayerDefinition create() {',
       '        MeshDefinition mesh = new MeshDefinition();', '        PartDefinition root = mesh.getRoot();']
for name, parent, pivot, rot, boxes in parts:
    code = 'CubeListBuilder.create()'
    for mat, pos, dim, mirror in boxes:
        u, v = cache[(mat, dim)]
        code += (f'\n                        .texOffs({u}, {v}).mirror({"true" if mirror else "false"})'
                 f'.addBox({", ".join(f(q) for q in pos + dim)})')
    pose = f'PartPose.offsetAndRotation({", ".join(f(q) for q in tuple(pivot) + tuple(rot))})'
    out.append(f'        PartDefinition {var(name)} = {var(parent) if parent else "root"}.addOrReplaceChild("{name}",\n'
               f'                {code},\n                {pose});')
out += [f'        return LayerDefinition.create(mesh, {SIZE}, {SIZE});', '    }', '}', '']
open(JAVA, 'w').write('\n'.join(out))
print('partes', len(parts), 'uv usada', top)
