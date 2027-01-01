#!/usr/bin/env python3
"""Puts the pictures of all trees together for the README: docs/trees.png with one of each kind, and docs/gallery.png with all.

    python3 tools/gallery.py <folder with pictures from "TreePictures icons", drawn with -Dsize=192>
"""
import json
import pathlib
import sys

from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / 'branding'))
from make_art import SMALL, written  # noqa: E402

LETTERS = {**SMALL, 'J': '..#|..#|..#|#.#|###', 'Z': '###|..#|.#.|#..|###', 'X': '#.#|#.#|.#.|#.#|#.#', 'Q': '###|#.#|#.#|###|..#'}
NIGHT, EDGE, SKY, GRASS, CREAM, GOLD = '#0d1b33', '#1b3a5c', '#7fb7c9', '#9ccb8b', '#fffbe0', '#f8cd45'
BEST = ('willow weeping', 'maple scarlet', 'cherry blossom', 'spruce fir', 'oak great', 'poplar golden_column',
        'birch weeping', 'jungle palm', 'acacia umbrella', 'dark_oak haunted', 'pale_oak ghostly', 'mangrove stilted',
        'azalea hanging', 'flowering_azalea bonsai', 'red_mushroom family', 'brown_mushroom parasol', 'crimson_fungus weeping', 'warped_fungus branching')


def write(draw, text, x, y, color, size):
    cells, width = written(text.upper(), LETTERS, 1)
    for cx, cy in cells:
        draw.rectangle((x + cx * size, y + cy * size, x + cx * size + size - 1, y + cy * size + size - 1), fill=color)
    return width * size


def card(image, picture, x, y, size):
    draw = ImageDraw.Draw(image)
    draw.rectangle((x, y, x + size + 3, y + size + 3), fill=EDGE)
    draw.rectangle((x + 2, y + 2, x + size + 1, y + size + 1), fill=SKY)
    draw.rectangle((x + 2, y + 2 + size * 3 // 4, x + size + 1, y + size + 1), fill=GRASS)
    image.paste(picture, (x + 2, y + 2), picture)


def main():
    folder = pathlib.Path(sys.argv[1])
    names = json.loads((ROOT / 'common/src/main/resources/assets/arborwright/lang/en_us.json').read_text())
    kinds = {}
    for key in names:
        parts = key.split('.')
        if parts[0] == 'tree' and len(parts) == 4 and parts[2] != 'other':
            kinds.setdefault(parts[2], []).append(parts[3])

    def picture(kind, shape, size):
        return Image.open(folder / f'{kind}_{shape}.png').convert('RGBA').resize((size, size), Image.LANCZOS)

    size, gap, line = 192, 12, 26
    image = Image.new('RGB', (6 * (size + 4 + gap) + gap, 3 * (size + 4 + gap + line) + gap), NIGHT)
    for i, pick in enumerate(BEST):
        kind, shape = pick.split()
        x, y = gap + i % 6 * (size + 4 + gap), gap + i // 6 * (size + 4 + gap + line)
        card(image, picture(kind, shape, size), x, y, size)
        name = names[f'tree.arborwright.{kind}']
        width = written(name.upper(), LETTERS, 1)[1] * 2
        write(ImageDraw.Draw(image), name, x + (size + 4 - width) // 2, y + size + 12, CREAM, 2)
    image.quantize(255, dither=Image.Dither.NONE).save(ROOT / 'docs' / 'trees.png', optimize=True)

    size, gap, line = 150, 10, 30
    image = Image.new('RGB', (7 * (size + 4 + gap) + gap, len(kinds) * (size + 4 + gap + line) + gap), NIGHT)
    for row, (kind, shapes) in enumerate(kinds.items()):
        y = gap + row * (size + 4 + gap + line)
        write(ImageDraw.Draw(image), names[f'tree.arborwright.{kind}'], gap, y + 6, GOLD, 3)
        for i, shape in enumerate(shapes):
            card(image, picture(kind, shape, size), gap + i * (size + 4 + gap), y + line, size)
    image.quantize(255, dither=Image.Dither.NONE).save(ROOT / 'docs' / 'gallery.png', optimize=True)
    print(len(kinds), 'kinds,', sum(map(len, kinds.values())), 'shapes')


if __name__ == '__main__':
    main()
