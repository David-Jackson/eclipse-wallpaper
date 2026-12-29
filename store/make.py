"""Icon, banner and screenshots for the Play Store. Usage: make.py <folder of screenshots from a build>"""
import csv
import sys
from pathlib import Path

from PIL import Image, ImageChops

ROOT = Path(__file__).parent.parent
MAIN = ROOT / 'app/src/main'
OUT = ROOT / 'store/graphics'
OUT.mkdir(exist_ok=True)

# The middle 72/108 of an adaptive icon is what shows; the store rounds the corners itself.
front = Image.open(MAIN / 'res/drawable-nodpi/icon_foreground.png').convert('RGBA')
icon = Image.new('RGBA', front.size, '#17151F')
icon.alpha_composite(front)
m = front.width // 6
icon.crop((m, m, front.width - m, front.width - m)).resize((512, 512), Image.LANCZOS).save(OUT / 'icon.png')

# Totality over the landscape
rows = list(csv.reader(open(MAIN / 'assets/sun.csv')))
row = min(rows, key=lambda r: abs(float(r[0]) - 3390))
photo = Image.open(MAIN / 'assets/background.jpg').convert('RGB')
sun = Image.open(MAIN / f'assets/sun/{row[3]}.jpg').convert('RGB')
light = Image.new('RGB', photo.size)
light.paste(sun, (round(float(row[1]) - sun.width / 2), round(float(row[2]) - sun.height / 2)))
w, h = 2048, 1000
left, top = round(float(row[1]) - w / 2), round(float(row[2]) - 230)
ImageChops.screen(photo, light).crop((left, top, left + w, top + h)).resize((1024, 500), Image.LANCZOS).save(OUT / 'banner.png')

# Screenshots may be at most twice as tall as wide, so leave out the status bar and the bottom edge.
shots = ['centred-2-203035', 'landscape-2-203035', 'centred-2-195000', 'landscape-2-195000', 'centred-0-app']
for i, name in enumerate(shots, 1):
    shot = Image.open(Path(sys.argv[1]) / f'{name}.png').convert('RGB')
    shot.crop((0, 130, shot.width, 130 + 2 * shot.width)).save(OUT / f'screenshot-{i}.png')
