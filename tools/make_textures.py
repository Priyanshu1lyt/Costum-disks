"""Generates the five 16x16 disc textures (hand-designed glyphs on a shaded disc). Needs Pillow."""
import math, os
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/abilitydiscs/textures/item")

def hx(s): s = s.lstrip("#"); return tuple(int(s[i:i+2], 16) for i in (0, 2, 4)) + (255,)

GLYPHS = {
 "thunder_disc": ["...###.","..##...",".##....",".#####.","...##..","..##...",".#....."],
 "effect_disc":  ["...#...","...#...","..###..","#######","..###..","...#...","...#..."],
 "cage_disc":    ["#######","#.#.#.#","#.#.#.#","#######","#.#.#.#","#.#.#.#","#######"],
 "healing_disc": ["..###..","..###..","#######","#######","#######","..###..","..###.."],
 "wind_disc":    ["..####.",".#....#",".....#.","#####..","..#....",".#.....","......."],
}
# rim, body_light, body_dark, label, glyph
PAL = {
 "thunder_disc": ("#10205f", "#4d9bff", "#1f4fd0", "#0c1640", "#ffe840"),
 "effect_disc":  ("#2e0f55", "#a35cff", "#5e22b8", "#1c0b3a", "#3df2ff"),
 "cage_disc":    ("#08080a", "#4a4a54", "#26262b", "#160c24", "#a05cff"),
 "healing_disc": ("#6b4a00", "#ffe27a", "#e0a800", "#0a4426", "#3dff8a"),
 "wind_disc":    ("#6f9bbd", "#ffffff", "#cfe6f5", "#8fc8ee", "#ffffff"),
}

def lerp(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(4))

def make(name):
    rim, lo, hi, label, glyph = [hx(c) for c in PAL[name]]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7.7: continue
            if d > 6.6: px[x, y] = rim; continue
            t = (x + y) / 30.0
            c = lerp(lo, hi, t)
            if d > 5.4 and x + y < 12:                 # top-left rim highlight
                c = lerp(c, (255, 255, 255, 255), 0.35)
            if d <= 5.2: c = label                      # label disc
            px[x, y] = c
    for gy, row in enumerate(GLYPHS[name]):
        for gx, ch in enumerate(row):
            if ch == "#": px[4 + gx, 4 + gy] = glyph
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + ".png"))

for n in GLYPHS: make(n)
print("textures written to", os.path.abspath(OUT))
