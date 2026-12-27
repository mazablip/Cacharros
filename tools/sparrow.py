"""Modelo y texturas del gorrión, al estilo de los mobs vanilla: un píxel de textura por píxel de modelo.

Genera SparrowMesh.java y textures/entity/sparrow.png (macho) y sparrow_female.png. Cada cara se dibuja a mano con un
mapa de letras; la paleta de cada sexo está abajo. Reutiliza las piezas y el empaquetado de tools/phoenix.py.

Coordenadas de modelo: y hacia abajo, suelo en y=24, frente hacia -z, +x es la izquierda del ave.
En los mapas de las caras laterales la primera columna es la de delante; en la de arriba, la primera fila es la de atrás.

Vista previa sin Minecraft:  PYTHONPATH=tools python3 tools/sparrow.py --preview salida.png
"""
import math
import sys
from PIL import Image, ImageDraw
import phoenix
from phoenix import Cube, Part, mirrored, noise

phoenix.TEX_W = phoenix.TEX_H = 64
TEX = 64
ROOT = phoenix.ROOT

MALE = {
    'g': (132, 128, 126), 'G': (108, 104, 104),                       # píleo gris
    'c': (150, 74, 38), 'C': (116, 54, 28),                           # castaño
    'b': (158, 108, 66), 'B': (188, 142, 90), 's': (68, 46, 34),      # pardo del dorso y sus rayas
    'w': (232, 228, 216), 'v': (206, 200, 188),                       # mejilla
    'W': (240, 234, 216),                                             # franja del ala
    'K': (38, 30, 30), 'E': (10, 8, 10), 'e': (255, 255, 255),        # babero y ojo
    'l': (214, 204, 186), 'L': (188, 176, 160),                       # vientre
    'p': (136, 100, 68), 'P': (202, 160, 104),                           # pico
    'f': (190, 130, 108), 'F': (140, 90, 78),                         # patas
    'z': (112, 82, 70),                                                # ojo cerrado
    'r': (236, 146, 138),                                             # colorete
    'd': (178, 98, 50),                                               # castaño claro
    'h': (158, 154, 150),                                             # brillo del píleo
    'i': (250, 248, 240),                                             # blanco de la mejilla
}
# La hembra es parda entera, con una ceja clara y sin babero.
FEMALE = dict(MALE, **{
    'g': (140, 114, 86), 'G': (122, 96, 72),
    'c': (152, 116, 80), 'C': (128, 96, 68),
    'w': (214, 200, 174), 'v': (192, 176, 150),
    'K': (176, 160, 138),
    'p': (184, 140, 86), 'P': (226, 188, 124),
    'l': (210, 198, 176), 'L': (186, 170, 148),
    'S': (232, 214, 170),                                             # ceja
    'd': (182, 146, 104), 'h': (168, 142, 110), 'i': (234, 224, 200),
})
MALE['S'] = MALE['c']


def mapped(**faces):
    """Pintor de un cubo a partir de un mapa de letras por cara. «side» vale para los dos costados."""
    def paint(face, i, j, fw, fh, pt):
        rows = faces.get(face)
        if rows is None and face in ('west', 'east'):
            rows = faces.get('side')
        if rows is None:
            return None
        if face == 'west':
            i = fw - 1 - i                  # en esta cara la primera columna del texel es la de atrás
        assert len(rows) == fh and len(rows[j]) == fw, (face, fw, fh, rows)
        return None if rows[j][i] == '.' else rows[j][i]
    return paint


# Cabeza grande con ojos de 2 x 2 con brillo y colorete: es lo que lo hace mono.
HEAD = mapped(
    front=['cghhgc',
           'eEiieE',
           'EEwwEE',
           'riKKir',
           'wiKKiw'],
    side=['ggdcc',
          'ESScC',
          'EwwcC',
          'riiwv',
          'iwwvv'],
    top=['cccccc',
         'cdccdc',
         'cghhgc',
         'cghhgc',
         'cgggGc'],
    back=['cddddc',
          'cccccc',
          'CcCcCc',
          'vCbbCv',
          'vvbbvv'],
    bottom=['wwwwww',
            'wwwwww',
            'wwwwww',
            'wwKKww',
            'wwKKww'])
TUFT = mapped(front=['dc'])

BODY = mapped(
    front=['bliilb',
           'liKKil',
           'liiiil',
           'LlllLL'],
    side=['bBbbb',
          'vbsBs',
          'llLbb',
          'LlllL'],
    top=['bsBbsb',
         'BsbbsB',
         'bsBbsb',
         'bbsbbb',
         'cbddbc'],
    back=['bsBbsb',
          'bbsbsb',
          'LbbbbL',
          'LLllLL'],
    bottom=['LLllLL',
            'LliilL',
            'liiiil',
            'liiiil',
            'liiiil'])

# Ala plegada: hombro castaño, franja clara y plumas de vuelo oscuras.
WING = mapped(
    side=['dccb',
          'WWWs',
          'bsbs'],
    top=['s', 'b', 'c', 'd'],
    front=['d', 'W', 'b'],
    back=['s', 's', 'b'],
    bottom=['s', 's', 'b', 'b'])
WING_TIP = mapped(side=['s'], top=['s'], front=['s'], back=['s'], bottom=['s'])

# Ala extendida (volando): la primera columna es la del cuerpo y la primera fila la de atrás. Es una lámina: basta la
# cara de arriba, que se ve por los dos lados (dos caras superpuestas parpadearían).
SPREAD = mapped(top=['s.s.s.',
                     'sbsbss',
                     'WWWWbs',
                     'ccccbb'])

TAIL = mapped(
    top=['s.s',
         'sbs',
         'bbb'],
    bottom=['L.L',
            'LlL',
            'lll'],
    side=['bbs'],
    front=['bbb'],
    back=['s.s'])

BEAK = mapped(front=['pp'], side=['p'], top=['pp'], back=['pp'], bottom=['pp'])
JAW = mapped(front=['P'], side=['P'], top=['K'], back=['P'], bottom=['P'])
LEG = mapped(front=['f', 'f'], side=['f', 'f'], back=['F', 'F'], top=['f'], bottom=['F'])
FOOT = mapped(top=['ff',
                   'f.'])
# Ojos cerrados de gusto.
LID = mapped(front=['ww', 'zz'])
SIDE_LID = mapped(side=['w', 'z'])


def build():
    root = Part('root')

    body = root.add(Part('body', (0, 20, 0), cubes=[Cube(-3, -2, -2.5, 6, 4, 5, BODY)]))

    head = body.add(Part('head', (0, -1.5, -2), cubes=[Cube(-3, -4, -3, 6, 5, 5, HEAD)]))
    head.add(Part('beak', (0, -2, -3), cubes=[Cube(-1, 0, -1, 2, 1, 1, BEAK)]))
    head.add(Part('jaw', (0, -1, -3), cubes=[Cube(-0.5, 0, -1, 1, 1, 1, JAW)]))
    # Dos plumillas tiesas en la coronilla.
    head.add(Part('tuft', (0, -4, -0.5), (-0.2, 0.3, 0), [Cube(-1, -1, 0, 2, 1, 0, TUFT)]))
    # Párpados: láminas un pelo por delante de los ojos (frente y costados).
    head.add(Part('lids', cubes=[
        Cube(-3, -3, -3.12, 2, 2, 0, LID, 'lid'),
        Cube(1, -3, -3.12, 2, 2, 0, LID, 'lid', True),
        Cube(-3.12, -3, -3, 0, 2, 1, SIDE_LID, 'sidelid'),
        Cube(3.12, -3, -3, 0, 2, 1, SIDE_LID, 'sidelid', True)]))

    wing = Part('wingL', (3, -1.5, -1.5), cubes=[
        Cube(0, 0, 0, 1, 3, 4, WING),
        Cube(0, 0.5, 4, 1, 1, 1, WING_TIP)])
    body.add(wing)
    body.add(mirrored(wing, lambda n: 'wingR'))
    spread = Part('spreadL', (3, -1, -1.5), cubes=[Cube(0, 0, 0, 6, 0, 4, SPREAD)])
    body.add(spread)
    body.add(mirrored(spread, lambda n: 'spreadR'))

    body.add(Part('tail', (0, -1, 2.5), (0.45, 0, 0), [Cube(-1.5, 0, 0, 3, 1, 3, TAIL)]))

    leg = Part('legL', (1.5, 22, 0.5), cubes=[Cube(-0.5, 0, -0.5, 1, 2, 1, LEG)])
    leg.add(Part('footL', (0, 1.98, 0), cubes=[Cube(-0.5, 0, -2, 2, 0, 2, FOOT)]))
    root.add(leg)
    root.add(mirrored(leg, lambda n: n.replace('L', 'R')))
    return root


def paint_all(unique, palette):
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    for c in unique:
        w, h, d = c.s
        for face, (x0, y0, fw, fh) in phoenix.regions(c).items():
            # Las láminas solo tienen las caras de su plano.
            if (h == 0 and face not in ('top', 'bottom')) or (w == 0 and face not in ('west', 'east')) \
                    or (d == 0 and face not in ('front', 'back')):
                continue
            for j in range(fh):
                for i in range(fw):
                    key = c.paint(face, i, j, fw, fh, None)
                    if not key:
                        continue
                    col = palette[key]
                    if key not in 'Eeziwr':
                        n = int((noise(x0 + i, y0 + j, 11) - 0.5) * 14)
                        col = tuple(max(0, min(255, q + n)) for q in col)
                    img.putpixel((x0 + i, y0 + j), col + (255,))
    return img


# ---------------------------------------------------------------- vista previa (posturas de SparrowModel)

def pose(kind='ground'):
    p = {'body/head/lids': {'hide': True}, 'body/spreadL': {'hide': True}, 'body/spreadR': {'hide': True}}
    if kind == 'sleep':
        del p['body/head/lids']
        p['legL'] = {'hide': True}
        p['legR'] = {'hide': True}
        p['body'] = {'y': 22}
        p['body/head'] = {'y': -1, 'xr': 0.15, 'yr': 0.45}
    if kind == 'peck':
        p['body'] = {'xr': 0.55, 'y': 20.3}
        p['body/head'] = {'xr': 0.5}
        p['body/tail'] = {'xr': 0.5}
    if kind == 'fly':
        del p['body/spreadL']
        del p['body/spreadR']
        p['body/wingL'] = {'hide': True}
        p['body/wingR'] = {'hide': True}
        p['body/spreadL'] = {'zr': -0.55}
        p['body/spreadR'] = {'zr': 0.55}
        p['legL'] = {'xr': 1.1}
        p['legR'] = {'xr': 1.1}
        p['body/head/jaw'] = {'xr': 0.5}
    return p


def sheet(root, textures, path):
    import phoenix_preview as pv
    male, female = textures
    args = dict(zoom=26, center=(0, 4.5, 0))
    views = [('3/4', pv.render(root, male, pose(), math.radians(145), math.radians(18), **args)),
             ('frente', pv.render(root, male, pose(), math.radians(180), math.radians(6), **args)),
             ('perfil', pv.render(root, male, pose(), math.radians(90), math.radians(4), **args)),
             ('atras', pv.render(root, male, pose(), math.radians(35), math.radians(30), **args)),
             ('hembra', pv.render(root, female, pose(), math.radians(145), math.radians(18), **args)),
             ('picotea', pv.render(root, male, pose('peck'), math.radians(115), math.radians(14), **args)),
             ('duerme', pv.render(root, male, pose('sleep'), math.radians(155), math.radians(18), **args)),
             ('vuela', pv.render(root, male, pose('fly'), math.radians(155), math.radians(30), **args)),
             ('vuela arriba', pv.render(root, male, pose('fly'), math.radians(0), math.radians(75), **args))]
    w, h = views[0][1].size
    out = Image.new('RGB', (w * 3, h * 3))
    for k, (name, im) in enumerate(views):
        ImageDraw.Draw(im).text((8, 8), name, fill=(0, 0, 0))
        out.paste(im, ((k % 3) * w, (k // 3) * h))
    out.save(path)


def main():
    root = build()
    unique = phoenix.pack(root)
    male, female = paint_all(unique, MALE), paint_all(unique, FEMALE)
    male.save(ROOT + 'entity/sparrow.png')
    female.save(ROOT + 'entity/sparrow_female.png')
    phoenix.java(root, 'src/main/java/com/voley/SparrowMesh.java', 'SparrowMesh', 'del gorrión', 'tools/sparrow.py')
    if len(sys.argv) > 2 and sys.argv[1] == '--preview':
        sheet(root, (male, female), sys.argv[2])


if __name__ == '__main__':
    main()
