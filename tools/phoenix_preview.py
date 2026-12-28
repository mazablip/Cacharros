"""Vista previa del modelo del fénix sin Minecraft: la llama tools/phoenix.py --preview.

Repite las posturas principales de PhoenixModel para poder ajustar la forma a ojo.
"""
import copy
import math
import numpy as np
from PIL import Image, ImageDraw


def rot_matrix(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    mx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    my = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    mz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return mz @ my @ mx


def faces(c, tex_w, tex_h):
    """Los seis polígonos de un cubo, con los mismos vértices y UV que ModelPart.Cube."""
    x, y, z = c.o
    w, h, d = c.s
    x0, x1 = x, x + w
    if c.mirror:
        x0, x1 = x1, x0
    y0, y1, z0, z1 = y, y + h, z, z + d
    v7, v, v1, v2 = (x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)
    v3, v4, v5, v6 = (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)
    iw, ih, idp = (int(math.ceil(q)) for q in c.s)
    u, t = c.uv
    f4, f5, f6, f7 = u, u + idp, u + idp + iw, u + idp + iw + iw
    f8, f9 = u + idp + iw + idp, u + idp + iw + idp + iw
    f10, f11, f12 = t, t + idp, t + idp + ih
    out = [([v4, v3, v7, v], (f5, f10, f6, f11)), ([v1, v2, v6, v5], (f6, f11, f7, f10)),
           ([v7, v3, v6, v2], (f4, f11, f5, f12)), ([v, v7, v2, v1], (f5, f11, f6, f12)),
           ([v4, v, v1, v5], (f6, f11, f8, f12)), ([v3, v4, v5, v6], (f8, f11, f9, f12))]
    for verts, (a, b, cc, dd) in out:
        uvs = [(cc, b), (a, b), (a, dd), (cc, dd)]
        yield np.array(verts, float), np.array(uvs, float)


def gather(part, matrix, offset, pose, out, tex):
    p = pose.get(part.path, {})
    if p.get('hide'):
        return
    pivot = np.array([p.get('x', part.pivot[0]), p.get('y', part.pivot[1]), p.get('z', part.pivot[2])], float)
    rot = [p.get('xr', part.rot[0]), p.get('yr', part.rot[1]), p.get('zr', part.rot[2])]
    offset = offset + matrix @ pivot
    matrix = matrix @ rot_matrix(*rot)
    for c in part.cubes:
        for verts, uvs in faces(c, *tex):
            out.append(((matrix @ verts.T).T + offset, uvs))
    for child in part.children:
        gather(child, matrix, offset, pose, out, tex)


def paths(part, prefix=''):
    part.path = prefix
    for c in part.children:
        paths(c, (prefix + '/' if prefix else '') + c.name)


def render(root, tex, pose, yaw, pitch, size=(620, 460), zoom=4.0, center=(0, 30, 0), body_pitch=0.0):
    paths(root)
    polys = []
    gather(root, np.eye(3), np.zeros(3), pose, polys, tex.size)
    w, h = size
    color = np.zeros((h, w, 3), np.uint8)
    color[:] = (150, 184, 220)
    zbuf = np.full((h, w), 1e18)
    texture = np.array(tex)
    cy, sy = math.cos(yaw), math.sin(yaw)
    cp, sp = math.cos(-pitch), math.sin(-pitch)
    bp = rot_matrix(body_pitch, 0, 0)
    light = np.array([0.35, 0.85, 0.4])
    light /= np.linalg.norm(light)
    for verts, uvs in polys:
        if body_pitch:
            verts = (bp @ (verts - np.array([0, 0, 0])).T).T
        # modelo -> mundo (píxeles): x, altura, adelante
        world = np.stack([verts[:, 0], 24 - verts[:, 1], -verts[:, 2]], 1) - np.array(center)
        x = world[:, 0] * cy - world[:, 2] * sy
        z = world[:, 0] * sy + world[:, 2] * cy
        y = world[:, 1] * cp - z * sp
        z = world[:, 1] * sp + z * cp
        n = np.cross(world[1] - world[0], world[3] - world[0])
        ln = np.linalg.norm(n)
        if ln < 1e-9:
            continue
        shade = 0.62 + 0.38 * abs(float(np.dot(n / ln, light)))
        dist = 420.0
        persp = dist / (dist + z)          # z grande = lejos
        sx = w / 2 + x * persp * zoom
        sy_ = h / 2 - y * persp * zoom
        for tri in ((0, 1, 2), (0, 2, 3)):
            px, py, pz = sx[list(tri)], sy_[list(tri)], z[list(tri)]
            minx, maxx = max(int(px.min()), 0), min(int(px.max()) + 1, w - 1)
            miny, maxy = max(int(py.min()), 0), min(int(py.max()) + 1, h - 1)
            if minx > maxx or miny > maxy:
                continue
            den = (py[1] - py[2]) * (px[0] - px[2]) + (px[2] - px[1]) * (py[0] - py[2])
            if abs(den) < 1e-9:
                continue
            gx, gy = np.meshgrid(np.arange(minx, maxx + 1) + 0.5, np.arange(miny, maxy + 1) + 0.5)
            l0 = ((py[1] - py[2]) * (gx - px[2]) + (px[2] - px[1]) * (gy - py[2])) / den
            l1 = ((py[2] - py[0]) * (gx - px[2]) + (px[0] - px[2]) * (gy - py[2])) / den
            l2 = 1 - l0 - l1
            inside = (l0 >= -1e-6) & (l1 >= -1e-6) & (l2 >= -1e-6)
            if not inside.any():
                continue
            depth = l0 * pz[0] + l1 * pz[1] + l2 * pz[2]
            tu = l0 * uvs[tri[0], 0] + l1 * uvs[tri[1], 0] + l2 * uvs[tri[2], 0]
            tv = l0 * uvs[tri[0], 1] + l1 * uvs[tri[1], 1] + l2 * uvs[tri[2], 1]
            tu = np.clip(tu.astype(int), 0, tex.size[0] - 1)
            tv = np.clip(tv.astype(int), 0, tex.size[1] - 1)
            sample = texture[tv, tu]
            gyi, gxi = (gy - 0.5).astype(int), (gx - 0.5).astype(int)
            ok = inside & (sample[..., 3] > 20) & (depth < zbuf[gyi, gxi])
            zbuf[gyi[ok], gxi[ok]] = depth[ok]
            color[gyi[ok], gxi[ok]] = np.clip(sample[..., :3][ok] * shade, 0, 255)
    return Image.fromarray(color)


# ---------------------------------------------------------------- posturas (las de PhoenixModel)

def ground_pose():
    p = {'ashes': {'hide': True}, 'body/wingL': {'hide': True}, 'body/wingR': {'hide': True}}
    p['body'] = {'xr': -0.32}
    p['body/neck1'] = {'xr': 0.75}
    p['body/neck1/neck2'] = {'xr': -0.3}
    p['body/neck1/neck2/neck3'] = {'xr': -0.35}
    p['body/neck1/neck2/neck3/head'] = {'xr': 0.22}
    for i, (ry, rz, a, b, c) in enumerate(TAIL_GROUND):
        p['body/tail%d' % i] = {'xr': a, 'yr': ry, 'zr': rz}
        p['body/tail%d/t1' % i] = {'xr': b}
        p['body/tail%d/t1/t2' % i] = {'xr': c}
    return p


def sit_pose(drop=15.0):
    """Echado (PhoenixModel.sit)."""
    p = ground_pose()
    p['legL'] = {'hide': True}
    p['legR'] = {'hide': True}
    p['body'] = {'xr': -0.1, 'y': -2 + drop}
    p['body/neck1'] = {'xr': 0.3}
    p['body/neck1/neck2'] = {'xr': -0.35}
    p['body/neck1/neck2/neck3'] = {'xr': -0.1}
    p['body/neck1/neck2/neck3/head'] = {'xr': 0.3}
    for i, (ry, rz, a, b, c) in enumerate(TAIL_GROUND):
        p['body/tail%d' % i] = {'xr': 0.12, 'yr': ry, 'zr': rz * 0.5}
        p['body/tail%d/t1' % i] = {'xr': 0.03}
        p['body/tail%d/t1/t2' % i] = {'xr': 0.04}
    return p


# cola: (giro, ladeo, caída de cada tramo)
TAIL_GROUND = [(0, 0, -0.13, 0.1, 0.22), (0.2, -0.75, -0.03, 0.08, 0.16), (-0.2, 0.75, -0.03, 0.08, 0.16),
               (0.36, -1.05, 0.11, 0.04, 0.1), (-0.36, 1.05, 0.11, 0.04, 0.1)]
TAIL_AIR = [(0, 0), (0.17, -0.1), (-0.17, 0.1), (0.34, -0.2), (-0.34, 0.2)]


def fly_pose(phase, spread=1.0, sweep=0.0):
    p = {'ashes': {'hide': True}, 'body/foldL': {'hide': True}, 'body/foldR': {'hide': True}}
    flap = math.sin(phase) * 0.62 + 0.08
    mid = math.sin(phase - 0.8) * 0.45 + 0.05
    tip = math.sin(phase - 1.5) * 0.5 + 0.06
    for s, n in ((1, 'wingL'), (-1, 'wingR')):
        p['body/' + n] = {'zr': -s * flap, 'yr': -s * (0.05 + 0.5 * sweep)}
        p['body/%s/fore' % n] = {'zr': -s * mid, 'yr': s * (0.16 - 0.55 * sweep)}
        p['body/%s/fore/hand' % n] = {'zr': -s * tip, 'yr': -s * (0.05 + 0.45 * sweep)}
        for i in range(8):
            base = -1.45 + i * 0.2
            spreadk = 1 - 0.35 * sweep
            p['body/%s/fore/hand/p%d' % (n, i)] = {
                'yr': s * (base * spreadk - 0.1 * sweep), 'zr': -s * (math.sin(phase - 2.2) * 0.02 * i)}
    p['body/neck1'] = {'xr': 1.25}
    p['body/neck1/neck2'] = {'xr': 0.22}
    p['body/neck1/neck2/neck3'] = {'xr': -0.12}
    p['body/neck1/neck2/neck3/head'] = {'xr': -1.28}
    for n in ('legL', 'legR'):
        p[n] = {'xr': 1.35, 'y': 4}
        p[n + '/shank'] = {'xr': 0.25}
        p[n + '/shank/foot'] = {'xr': 0.5}
    for i, (ry, rz) in enumerate(TAIL_AIR):
        lag = phase * 0.7 - i * 0.6
        p['body/tail%d' % i] = {'xr': 0.04 + math.sin(lag) * 0.07, 'yr': ry, 'zr': rz}
        p['body/tail%d/t1' % i] = {'xr': math.sin(lag - 1.1) * 0.13}
        p['body/tail%d/t1/t2' % i] = {'xr': math.sin(lag - 2.2) * 0.18}
    return p


def sheet(root, tex, path):
    ground = ground_pose()
    sit = sit_pose()
    pile = {n: {'hide': True} for n in ('body', 'legL', 'legR')}
    views = [
        ('posado 3/4', render(root, tex, ground, math.radians(140), math.radians(12), zoom=3.0, center=(0, 30, -14))),
        ('perfil', render(root, tex, ground, math.radians(90), math.radians(4), zoom=2.5, center=(0, 30, -34))),
        ('frente', render(root, tex, ground, math.radians(185), math.radians(8), zoom=3.6, center=(0, 34, 0))),
        ('vuelo desde arriba', render(root, tex, fly_pose(0.0), math.radians(0), math.radians(80), zoom=1.75, center=(0, 26, -26))),
        ('vuelo 3/4', render(root, tex, fly_pose(1.4), math.radians(145), math.radians(20), zoom=1.9, center=(0, 28, -14))),
        ('picado', render(root, tex, fly_pose(4.2, sweep=1.0), math.radians(40), math.radians(35), zoom=2.0, center=(0, 26, -26))),
    ]
    views += [
        ('echado 3/4', render(root, tex, sit, math.radians(140), math.radians(12), zoom=3.0, center=(0, 30, -14))),
        ('echado perfil', render(root, tex, sit, math.radians(90), math.radians(4), zoom=2.5, center=(0, 30, -34))),
        ('cenizas', render(root, tex, pile, math.radians(140), math.radians(25), zoom=9.0, center=(0, 21, 0))),
    ]
    w, h = views[0][1].size
    out = Image.new('RGB', (w * 3, h * 3))
    for k, (name, im) in enumerate(views):
        ImageDraw.Draw(im).text((8, 8), name, fill=(0, 0, 0))
        out.paste(im, ((k % 3) * w, (k // 3) * h))
    out.save(path)
