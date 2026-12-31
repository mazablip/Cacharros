"""Modelos de la caseta de pájaro (texturas vanilla: casita de aldea) y sus dos texturas propias del agujero."""
import json
import os

from PIL import Image

ASSETS = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'voley')

TEXTURES = {
    'wall': 'minecraft:block/oak_planks',
    'beam': 'minecraft:block/oak_log',
    'beam_end': 'minecraft:block/oak_log_top',
    'base': 'minecraft:block/spruce_planks',
    'roof': 'minecraft:block/dark_oak_planks',
    'particle': 'minecraft:block/oak_planks',
}


def box(start, end, side, cap=None):
    faces = {face: {'texture': '#' + side} for face in ('north', 'south', 'east', 'west')}
    for face in ('up', 'down'):
        faces[face] = {'texture': '#' + (cap or side)}
    return {'from': start, 'to': end, 'faces': faces}


def house(z, wall):
    """Casita con el fondo en z+13; z=3 la pega a la pared."""
    back = lambda v: min(16, v + z)
    parts = [box([2, 3, back(2)], [14, 4, back(14)], 'base')]
    parts.append(box([4, 4, back(4)], [12, 10, back(12)], 'wall'))
    for x in (3, 11):
        for depth in (3, 11):
            parts.append(box([x, 4, back(depth)], [x + 2, 10, back(depth + 2)], 'beam', 'beam_end'))
    # Tejado escalonado, como de escaleras, con el hastial de tablas debajo.
    for y, left, right in ((10, 1, 15), (12, 3, 13)):
        for x0, x1 in ((left, left + 3), (right - 3, right)):
            parts.append(box([x0, y, back(2)], [x1, y + 2, back(14)], 'roof'))
        parts.append(box([left + 3, y, back(4)], [right - 3, y + 2, back(12)], 'wall'))
    parts.append(box([5, 14, back(2)], [11, 16, back(14)], 'roof'))
    # Percha y agujero (una placa apenas saliente).
    parts.append(box([7, 4, back(1)], [9, 5, back(3)], 'base'))
    parts.append({'from': [6, 5, back(4) - 0.05], 'to': [10, 9, back(4)],
                  'faces': {'north': {'texture': '#hole', 'uv': [0, 0, 16, 16]}}})
    if wall:
        parts.append(box([7, 0, 14], [9, 3, 16], 'base'))
        parts.append(box([7, 2, 10], [9, 3, 14], 'base'))
    else:
        parts.append(box([6, 0, 6], [10, 3, 10], 'beam', 'beam_end'))
    return parts


def hole(occupied):
    """Agujero cuadrado de 4x4 píxeles; ocupado, asoman ojos y pico."""
    img = Image.new('RGBA', (4, 4), (28, 18, 10, 255))
    for x in range(4):
        img.putpixel((x, 3), (52, 36, 20, 255))
    if occupied:
        for x, y, colour in ((0, 1, (255, 232, 120)), (3, 1, (255, 232, 120)), (1, 2, (240, 150, 36)), (2, 2, (240, 150, 36))):
            img.putpixel((x, y), colour + (255,))
    return img.resize((16, 16), Image.NEAREST)


def main():
    textures = os.path.join(ASSETS, 'textures', 'block')
    hole(False).save(os.path.join(textures, 'birdhouse_hole.png'))
    hole(True).save(os.path.join(textures, 'birdhouse_hole_occupied.png'))
    for suffix, z, wall in (('', 0, False), ('_wall', 3, True)):
        for state, texture in (('', 'birdhouse_hole'), ('_occupied', 'birdhouse_hole_occupied')):
            model = {'parent': 'minecraft:block/block',
                     'textures': dict(TEXTURES, hole='voley:block/' + texture),
                     'elements': house(z, wall)}
            with open(os.path.join(ASSETS, 'models', 'block', 'birdhouse%s%s.json' % (suffix, state)), 'w') as out:
                json.dump(model, out, indent=1)


if __name__ == '__main__':
    main()
