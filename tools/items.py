"""Iconos 16x16 de los objetos: silbatos, campanilla, inflador, editor y analizador genéticos y pluma de fénix.

Cada icono es un mapa de letras (una letra por píxel, '.' transparente). Luz desde arriba a la izquierda.
Uso: python3 tools/items.py [vista.png]
"""
import os
import sys

from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'voley', 'textures', 'item')

STEEL = {'o': (38, 40, 58), 'd': (88, 96, 122), 'm': (134, 146, 172), 'l': (182, 193, 216),
         'h': (222, 230, 246), 'w': (255, 255, 255), 'k': (20, 22, 36)}
RED = {'R': (112, 18, 38), 'r': (200, 40, 48), 'p': (246, 104, 92)}
GOLD = {'D': (92, 52, 12), 'g': (170, 108, 22), 'y': (228, 166, 36), 'Y': (255, 212, 74), 'H': (255, 244, 170)}
WOOD = {'n': (52, 30, 20), 'b': (100, 62, 36), 'B': (142, 94, 52), 'T': (190, 138, 80)}


def pal(*parts, **extra):
    out = {}
    for part in parts:
        out.update(part)
    out.update(extra)
    return out


ICONS = {}

# Silbato de árbitro: cámara redonda con la boquilla a la derecha y cordón rojo.
ICONS['whistle'] = (pal(STEEL, RED), (
    '................',
    '...RRR..........',
    '..Rp..r.........',
    '.Rr....R........',
    '.Rr...Rooooooooo',
    '..Rr.ohwkkkhhhlo',
    '...Roohhkkkllllo',
    '...ohwhlllllmmmo',
    '..ohwhlllmmddddo',
    '..ohhlooomdooooo',
    '..ohlohhlodo....',
    '..ollohlmodo....',
    '..omllommodo....',
    '...ommoooddo....',
    '....odddddo.....',
    '.....ooooo......',
))

# Silbato de tubo: tubo largo de plata, boquilla roja, anillas doradas y agujeros.
ICONS['tube_whistle'] = (pal(STEEL, RED, GOLD), (
    '............ooo.',
    '...........ohkko',
    '..........oYykdo',
    '.........ohygdo.',
    '........ohlmgo..',
    '.......ohkmdo...',
    '......ohlmdo....',
    '.....ohkmdo.....',
    '....ohlmdo......',
    '...oYymdo.......',
    '..opygdo........',
    '.opprgo.........',
    'opprRo..........',
    'ohrRo...........',
    '.oho............',
    '..o.............',
))

# Campanilla de mano: mango de madera, campana dorada con brillo y badajo.
ICONS['hand_bell'] = (pal(GOLD, WOOD, RED), (
    '......nnnn......',
    '.....nTTBbn.....',
    '.....nTBBbn.....',
    '......nBbn......',
    '......nBbn......',
    '.....DYYyyD.....',
    '.....RpprrR.....',
    '....DHYyyyyD....',
    '....DHYyyygD....',
    '...DHHYyyyggD...',
    '...DHYyyyyygD...',
    '..DHYYyyyyyggD..',
    '.DHHHYYYYyyyyyD.',
    '.DgggggggggggggD',
    '..DDDDDgyDDDDD..',
    '......DDDD......',
))

# Inflador de pie: asa de madera, vástago, cuerpo azul con franja, manguera roja con boquilla y peana.
ICONS['inflator'] = (pal(STEEL, RED, WOOD, U=(24, 62, 128), u=(42, 106, 190), v=(72, 150, 232), V=(150, 208, 255)), (
    '.nnnnnnnnnnnn...',
    '.nTTTBBBBBBbn...',
    '.nbbbbbbbbbbn...',
    '.nnnnnhlnnnnn...',
    '......ohmo......',
    '....oooooooo....',
    '....olhhlmdo....',
    '....UVvvuuUo.rr.',
    '....UVvvuuUorRRr',
    '....owwhhlmor..r',
    '....UVvvuuUo...r',
    '....UVvvuuUo..hl',
    '....UvvuuuUo..ld',
    '..oooooooooooo..',
    '..ohllllllmmdo..',
    '..oooo....oooo..',
))

# Editor genético: varita con un orbe que guarda una doble hélice de dos colores.
ICONS['gene_editor'] = (pal(GOLD, WOOD, o=(46, 16, 82), q=(84, 36, 140), Q=(122, 58, 184), e=(176, 112, 232), E=(226, 190, 255),
                            m=(255, 96, 214), c=(96, 244, 255), w=(255, 255, 255)), (
    '......oooooo....',
    '.....oEEeeQQo...',
    '....oEmqqqqcQo..',
    '....oEqmwwcqQo..',
    '....oeqqcmqqQo..',
    '....oeqcqqmqQo..',
    '....oeqcwwmqQo..',
    '....oeqqcmqqqo..',
    '....oQqmwwcqqo..',
    '.....oQqqqqqo...',
    '....DYDooooo....',
    '...nTyDD........',
    '..nTBn..........',
    '.nTBn......E....',
    'DYBn......EwE...',
    'DDn........E....',
))

# Analizador genético: aparato de mano con pantalla, antena y botones.
ICONS['dna_scanner'] = (pal(STEEL, RED, w=(255, 255, 255), a=(8, 34, 44), s=(16, 62, 70), c=(80, 255, 220), m=(255, 110, 214),
                            t=(40, 150, 156), T=(96, 214, 208), G=(120, 232, 90)), (
    '.............oo.',
    '............opro',
    '...........oRrRo',
    '..oooooooooomoo.',
    '..ohhhhhhhhlmo..',
    '..ohaaaaaaaado..',
    '..ohacsttsmado..',
    '..ohascttmsado..',
    '..ohasswwssado..',
    '..ohasmttcsado..',
    '..ohamsttscado..',
    '..olaaaaaaaado..',
    '..olTToooprodo..',
    '..olttmmmrRodo..',
    '..omddddddddo...',
    '...oooooooooo...',
))

# Pluma de fénix: cálamo claro, barbas de rojo a oro y un ojo azul rodeado de oro.
ICONS['phoenix_feather'] = (pal(x=(96, 8, 24), r=(196, 30, 20), f=(240, 84, 14), a=(255, 146, 22), y=(255, 206, 52),
                                H=(255, 244, 168), B=(14, 74, 150), b=(30, 160, 220), c=(170, 255, 236)), (
    '.........xxxxx..',
    '.......xxyyyyHx.',
    '......xayyBBByHx',
    '.....xaayBbbbByx',
    '....xfaayBbcbByx',
    '....xfaayBbbBayx',
    '...xrfaaayBByax.',
    '...xrffaHyyyax..',
    '..xrrffHaaaaxx..',
    '..xrrfHfffax....',
    '..xrrHrfffxx....',
    '..xxHrrrrx......',
    '...Hxxrxx.......',
    '..H...x.........',
    '.H..............',
    'y...............',
))


def build(name):
    colors, rows = ICONS[name]
    assert len(rows) == 16, (name, len(rows))
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (name, y, row)
        for x, ch in enumerate(row):
            if ch != '.':
                img.putpixel((x, y), colors[ch] + (255,))
    return img


def main():
    icons = {name: build(name) for name in ICONS}
    for name, img in icons.items():
        img.save(os.path.join(OUT, name + '.png'))
    if len(sys.argv) > 1:
        sheet = Image.new('RGBA', (4 * 330, 2 * 350), (139, 139, 139, 255))
        draw = ImageDraw.Draw(sheet)
        for k, (name, img) in enumerate(icons.items()):
            x, y = (k % 4) * 330 + 5, (k // 4) * 350 + 5
            sheet.alpha_composite(img.resize((320, 320), Image.NEAREST), (x, y))
            sheet.alpha_composite(img.resize((32, 32), Image.NEAREST), (4 * 330 - 330 + 10 + (k % 4) * 40, 380 + (k // 4) * 40))
            draw.text((x, y + 326), name, fill=(0, 0, 0, 255))
        sheet.save(sys.argv[1])


if __name__ == '__main__':
    main()
