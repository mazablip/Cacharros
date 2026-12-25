"""Texturas de la tiza: el objeto y el trazo del suelo."""
import random
from PIL import Image

ROOT = 'src/main/resources/assets/voley/textures/'
random.seed(4)

# Trazo: blanco roto con grano y algunos huecos, como tiza sobre el suelo.
line = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        v = random.choice([246, 240, 232, 222])
        gap = random.random() < (0.28 if x in (7, 8) and y % 5 == 0 else 0.07)
        line.putpixel((x, y), (v, v, v - 4, 0 if gap else 255))
line.save(ROOT + 'block/chalk_line.png')

# Objeto: una barra de tiza en diagonal, con la punta gastada abajo a la izquierda.
item = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
for i in range(10):
    x, y = 3 + i, 12 - i
    for dx, dy, c in ((-1, 0, (150, 150, 158)), (0, -1, (214, 214, 218)), (0, 0, (250, 250, 248)),
                      (1, 0, (226, 226, 226)), (1, 1, (132, 132, 142))):
        if i == 0 and dx == -1:
            continue
        item.putpixel((x + dx, y + dy), c + (255,))
for x, y in ((12, 2), (13, 2), (13, 3)):
    item.putpixel((x, y), (255, 255, 255, 255))
for x, y in ((2, 14), (4, 15), (1, 13)):
    item.putpixel((x, y), (236, 236, 232, 255))                  # polvillo
item.save(ROOT + 'item/chalk.png')

# Runas de la tiza rúnica: cuatro signos en violeta claro, con algún grano más blanco.
GLYPHS = [
    ['....##....', '...#..#...', '..#....#..', '.#..##..#.', '#..#..#..#', '....##....', '....##....', '...#..#...', '..#....#..', '.#......#.'],
    ['.########.', '....##....', '..#.##.#..', '.#..##..#.', '#...##...#', '.#..##..#.', '..#.##.#..', '....##....', '....##....', '...####...'],
    ['#...##...#', '.#.#..#.#.', '..#....#..', '.#.#..#.#.', '#...##...#', '#...##...#', '.#.#..#.#.', '..#....#..', '.#.#..#.#.', '#...##...#'],
    ['....##....', '..##..##..', '.#......#.', '.#..##..#.', '#..#..#..#', '#..#.....#', '.#..###.#.', '.#......#.', '..##..##..', '....##....'],
]
random.seed(11)
for index, rows in enumerate(GLYPHS):
    rune = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, mark in enumerate(row):
            if mark == '#':
                colour = random.choice([(196, 172, 255), (176, 150, 248), (214, 196, 255), (240, 234, 255)])
                rune.putpixel((x + 3, y + 3), colour + (255,))
    rune.save(ROOT + f'block/chalk_rune_{index}.png')
