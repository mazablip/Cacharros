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


# Cada madera: tablones en paredes, tejado y base; su tronco en las esquinas y el poste.
WOODS = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'bamboo', 'crimson', 'warped']
LOGS = {'bamboo': 'bamboo_block', 'crimson': 'crimson_stem', 'warped': 'warped_stem'}


def textures_of(wood):
    if wood == 'natural':
        return TEXTURES
    planks = 'minecraft:block/%s_planks' % wood
    log = 'minecraft:block/' + LOGS.get(wood, wood + '_log')
    return {'wall': planks, 'base': planks, 'roof': planks, 'particle': planks, 'beam': log, 'beam_end': log + '_top'}


def write(path, data):
    with open(os.path.join(ASSETS, path), 'w') as out:
        json.dump(data, out, indent=1)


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
    shapes = (('', 0, False), ('_wall', 3, True))
    states = (('', 'birdhouse_hole'), ('_occupied', 'birdhouse_hole_occupied'))
    for suffix, z, wall in shapes:
        for state, texture in states:
            write('models/block/birdhouse%s%s.json' % (suffix, state), {
                'parent': 'minecraft:block/block', 'textures': dict(TEXTURES, hole='voley:block/' + texture),
                'elements': house(z, wall)})
    variants = {}
    overrides = []
    for index, wood in enumerate(['natural'] + WOODS):
        tail = '' if wood == 'natural' else '_' + wood
        for suffix, _, wall in shapes:
            for state, _ in states:
                name = 'birdhouse%s%s%s' % (tail, suffix, state)
                if tail:
                    write('models/block/%s.json' % name, {'parent': 'voley:block/birdhouse%s%s' % (suffix, state),
                                                          'textures': textures_of(wood)})
                for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
                    key = 'facing=%s,occupied=%s,wall=%s,wood=%s' % (facing, str(bool(state)).lower(), str(wall).lower(), wood)
                    variants[key] = {'model': 'voley:block/' + name, 'y': y}
        for eyes, state in enumerate(('', '_occupied')):
            if index * 2 + eyes:
                overrides.append({'predicate': {'custom_model_data': index * 2 + eyes},
                                  'model': 'voley:block/birdhouse%s%s' % (tail, state)})
    write('blockstates/birdhouse.json', {'variants': variants})
    write('models/item/birdhouse.json', {'parent': 'voley:block/birdhouse', 'overrides': overrides})


if __name__ == '__main__':
    main()
