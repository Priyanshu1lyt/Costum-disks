#!/usr/bin/env python3
"""Generates the five ability disc item textures from the Netherite Throwing Disc pixel art.
Same shape and shading as Netherite, only tinted per ability. Needs Pillow.
Usage: python3 tools/make_netherite_textures.py
Writes to src/main/resources/assets/abilitydiscs/textures/item/
"""
import colorsys
import os
from PIL import Image

PALETTE = {
    'a': (74, 41, 64),
    'b': (35, 16, 18),
    'c': (112, 103, 112),
    'd': (134, 123, 134),
    'e': (79, 60, 62),
    'f': (93, 86, 93)
}
ROWS = [
    '................',
    '.....aaaaaa.....',
    '...bbccddddaa...',
    '..bcdeefcccdda..',
    '..bdceeefffcda..',
    '.bcfccebbeffcda.',
    '.bfefca..befcda.',
    '.bfefa....bfcda.',
    '.bfeea....befda.',
    '.bfeeda..aeeeca.',
    '.bceefdaacceeca.',
    '..bceeeeffccda..',
    '..bcceeeeefdca..',
    '...bbccfffcbb...',
    '.....bbbbbb.....',
    '................'
]
ACCENTS = {
    'thunder': (255, 225, 60),
    'effect': (235, 70, 215),
    'cage': (110, 60, 170),
    'healing': (80, 225, 110),
    'wind': (170, 225, 255),
}
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources',
                   'assets', 'abilitydiscs', 'textures', 'item')


def build(accent):
    th, ts, tv = colorsys.rgb_to_hsv(*[c / 255 for c in accent])
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y, row in enumerate(ROWS):
        for x, ch in enumerate(row):
            if ch == '.':
                continue
            r, g, b = PALETTE[ch]
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            ns = min(1, s * 0.3 + ts * 0.6)
            nr, ng, nb = colorsys.hsv_to_rgb(th, ns, min(1, v * (0.85 + 0.3 * tv)))
            px[x, y] = (int(nr * 255), int(ng * 255), int(nb * 255), 255)
    return im


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for name, accent in ACCENTS.items():
        build(accent).save(os.path.join(OUT, name + '_disc.png'))
        print('wrote', name + '_disc.png')
