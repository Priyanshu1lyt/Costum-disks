"""Writes the five 16x16 disc textures (the user's own pixel art, embedded as palette + rows). Needs Pillow."""
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/abilitydiscs/textures/item")

# "." = transparent; every other char is looked up in that texture's palette (hex RRGGBBAA)
TEXTURES = {
 "thunder_disc": {
  "palette": {"a": "554d22ff", "b": "28240fff", "c": "807742ff", "d": "9a8e4fff", "e": "5a532aff", "f": "6a6337ff"},
  "rows": [
   "................",
   ".....aaaaaa.....",
   "...bbccddddaa...",
   "..bcdeefcccdda..",
   "..bdceeefffcda..",
   ".bcfccebbeffcda.",
   ".bfefca..befcda.",
   ".bfefa....bfcda.",
   ".bfeea....befda.",
   ".bfeeda..aeeeca.",
   ".bceefdaacceeca.",
   "..bceeeeffccda..",
   "..bcceeeeefdca..",
   "...bbccfffcbb...",
   ".....bbbbbb.....",
   "................",
  ],
 },
 "effect_disc": {
  "palette": {"a": "53254dff", "b": "271024ff", "c": "7e4577ff", "d": "96538eff", "e": "582d53ff", "f": "683a63ff"},
  "rows": [
   "................",
   ".....aaaaaa.....",
   "...bbccddddaa...",
   "..bcdeefcccdda..",
   "..bdceeefffcda..",
   ".bcfccebbeffcda.",
   ".bfefca..befcda.",
   ".bfefa....bfcda.",
   ".bfeea....befda.",
   ".bfeeda..aeeeca.",
   ".bceefdaacceeca.",
   "..bceeeeffccda..",
   "..bcceeeeefdca..",
   "...bbccfffcbb...",
   ".....bbbbbb.....",
   "................",
  ],
 },
 "cage_disc": {
  "palette": {"a": "37254dff", "b": "191024ff", "c": "5b4575ff", "d": "6d528cff", "e": "3e2c52ff", "f": "4b3961ff"},
  "rows": [
   "................",
   ".....aaaaaa.....",
   "...bbccddddaa...",
   "..bcdeefcccdda..",
   "..bdceeefffcda..",
   ".bcfccebbeffcda.",
   ".bfefca..befcda.",
   ".bfefa....bfcda.",
   ".bfeea....befda.",
   ".bfeeda..aeeeca.",
   ".bceefdaacceeca.",
   "..bceeeeffccda..",
   "..bcceeeeefdca..",
   "...bbccfffcbb...",
   ".....bbbbbb.....",
   "................",
  ],
 },
 "healing_disc": {
  "palette": {"a": "275230ff", "b": "112716ff", "c": "497c54ff", "d": "579564ff", "e": "2f5838ff", "f": "3d6746ff"},
  "rows": [
   "................",
   ".....aaaaaa.....",
   "...bbccddddaa...",
   "..bcdeefcccdda..",
   "..bdceeefffcda..",
   ".bcfccebbeffcda.",
   ".bfefca..befcda.",
   ".bfefa....bfcda.",
   ".bfeea....befda.",
   ".bfeeda..aeeeca.",
   ".bceefdaacceeca.",
   "..bceeeeffccda..",
   "..bcceeeeefdca..",
   "...bbccfffcbb...",
   ".....bbbbbb.....",
   "................",
  ],
 },
 "wind_disc": {
  "palette": {"a": "384b55ff", "b": "192328ff", "c": "637680ff", "d": "778d9aff", "e": "42525aff", "f": "53626aff"},
  "rows": [
   "................",
   ".....aaaaaa.....",
   "...bbccddddaa...",
   "..bcdeefcccdda..",
   "..bdceeefffcda..",
   ".bcfccebbeffcda.",
   ".bfefca..befcda.",
   ".bfefa....bfcda.",
   ".bfeea....befda.",
   ".bfeeda..aeeeca.",
   ".bceefdaacceeca.",
   "..bceeeeffccda..",
   "..bcceeeeefdca..",
   "...bbccfffcbb...",
   ".....bbbbbb.....",
   "................",
  ],
 },
}

def make(name, data):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    pal = {k: tuple(int(v[i:i+2], 16) for i in (0, 2, 4, 6)) for k, v in data["palette"].items()}
    for y, row in enumerate(data["rows"]):
        for x, ch in enumerate(row):
            if ch != ".": px[x, y] = pal[ch]
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + ".png"))

for n, d in TEXTURES.items(): make(n, d)
print("textures written to", os.path.abspath(OUT))
