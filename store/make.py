"""Icon, banner and screenshots for the Play Store. Usage: make.py <folder of screenshots from a build>"""
import csv
import sys
from pathlib import Path

from PIL import Image, ImageChops

ROOT = Path(__file__).parent.parent
MAIN = ROOT / 'app/src/main'
OUT = ROOT / 'store/graphics'
OUT.mkdir(exist_ok=True)

# Like the app's icon, but from the full-size picture. The store rounds the corners itself.
sun = Image.open(MAIN / 'assets/centred/3390.jpg').convert('RGB').crop((60, 60, 1020, 1020))
icon = ImageChops.screen(sun, Image.new('RGB', sun.size, '#17151F'))
icon.resize((512, 512), Image.LANCZOS).convert('RGBA').save(OUT / 'icon.png')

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
