"""The plaster frieze bent over an arch, as a facade: thin sheets laid in front of the wall
round a plaster arch, on which the painted band of lime_gypsum_plaster_frieze follows the curve.

Run from the repo root:  python tools/arch/gen_frieze_arch.py

The band runs half a block outside the opening, so at the foot of the arch it comes down in
line with the upright frieze in the block beside the doorway. It is drawn for the four plaster
arches of PlasterArchBlock (5, 3, 2 and 1 wide). Which blocks each arch needs is worked out
here from where the band falls, and has to be the same as in FriezeArchFacadeBlock.java: this
script prints the lines to put there and says if they differ.
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod')
TEX = os.path.join(ASSETS, 'textures', 'block')
JAVA = os.path.join(ROOT, 'src', 'main', 'java', 'com', 'palana', 'babylonmod', 'block', 'custom', 'FriezeArchFacadeBlock.java')
NS = 'babylonmod:block/'
DIR = 'frieze_arch'
BLOCK = 'lime_gypsum_plaster_frieze_arch_facade'
LOOSE = 'glazed_bricks_animal_bottom'   # what a sheet shows until its arch is whole
B = 32
FACINGS = [('north', 0), ('east', 90), ('south', 180), ('west', 270)]
# half the width of each opening and the rise of its curve, as in PlasterArchBlock; biggest first
OPENINGS = [(2.5, 2.55), (1.5, 1.4), (1.0, 0.85), (0.5, 0.6)]
BAND_HALF = 12 / 2 / 32.0
# The crown of the band over each opening, where it is not simply OUT above the opening's. Over
# the 3 wide arch that would put three texels of the band in a third row of blocks, which then
# needed a sheet of its own; a hair lower and the whole band fits in two rows.
CROWN = {1: 2 - BAND_HALF}
# The number of the first part of each arch, less one. Fixed, so that sheets already placed keep
# their look when a shape changes. Has to be the same in FriezeArchFacadeBlock.java.
BASE = [0, 14, 22, 30]
PARTS = 36
OUT = 0.5            # how far outside the opening the middle of the band runs, in blocks
BAND = 12            # texels across the band, as on the frieze block
RED = (150, 66, 44)
OCHRE = (196, 142, 70)
N = 600
MIN_TEXELS = 8       # a block that would hold fewer texels of the band than this is left out


def band(across, along):
    """The frieze block's band: across counts from its upper (here outer) edge."""
    if across in (0, 11):
        return RED
    if across in (2, 9):
        return OCHRE
    if 3 <= across <= 8:
        return RED if abs(along % 8 - 3.5) < (across - 2) * 4 / 6 else None
    return None


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def write(rel, text):
    path = os.path.join(ASSETS, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', newline='\n') as f:
        f.write(text)


def sheet_model(name, texture):
    write(f'models/block/{DIR}/{name}.json', json.dumps({
        'parent': 'minecraft:block/block',
        'textures': {'particle': NS + 'lime_gypsum_plaster', 'face': NS + texture},
        'elements': [{'from': [0, 0, 15.9], 'to': [16, 16, 15.9],
                      'faces': {'north': {'uv': [0, 0, 16, 16], 'texture': '#face'}}}]}, indent=2) + '\n')
    return f'{NS}{DIR}/{name}'


def arch_image(a, b, plaster, crown=None):
    """The band over one arch as a picture of whole blocks, and the blocks it needs, top row first."""
    A, Bc = a + OUT, crown or b + OUT
    pts, lens = [], [0.0]
    for i in range(N + 1):
        t = math.pi / 2 * i / N
        pts.append((A * math.cos(t), Bc * math.sin(t)))
        if i:
            lens.append(lens[-1] + math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]))
    quarter = lens[-1]
    tiles = max(0.25, round(quarter * 4) / 4)      # so the triangles meet evenly at the crown
    wide = 2 * math.ceil(A + 0.2) + (1 if (2 * a) % 2 else 0)
    wide = int(2 * math.ceil(a + OUT + 0.2 - (0.5 if (2 * a) % 2 else 0)) + (1 if (2 * a) % 2 else 0))
    high = int(math.ceil(Bc + BAND_HALF - 1e-6))
    img = Image.new('RGBA', (wide * B, high * B), (0, 0, 0, 0))
    px = img.load()
    count = [[0] * wide for _ in range(high)]
    for py in range(high * B):
        for qx in range(wide * B):
            x, y = abs((qx + 0.5) / B - wide / 2.0), high - (py + 0.5) / B
            best, bi = 1e9, 0
            for i in range(0, N + 1, 2):
                d = (pts[i][0] - x) ** 2 + (pts[i][1] - y) ** 2
                if d < best:
                    best, bi = d, i
            dist = math.sqrt(best) * (1 if x * x / (A * A) + y * y / (Bc * Bc) > 1 else -1)
            across = int(math.floor(BAND / 2 - dist * B))      # 0 at the outer edge
            if not 0 <= across < BAND:
                continue
            c = band(across, lens[bi] / quarter * tiles * B)
            if c:
                under = plaster.getpixel((qx % B, py % B))[:3]
                k = sum(under) / 3 / 205
                px[qx, py] = mix(under, tuple(min(255, int(v * k)) for v in c), 0.74) + (255,)
                count[py // B][qx // B] += 1
    rows = []
    for ri in range(high):
        row = ''
        for ci in range(wide):
            if count[ri][ci] >= MIN_TEXELS:
                row += 'X'
            else:
                cx, cy = abs(ci + 0.5 - wide / 2.0), high - ri - 0.5
                row += 'O' if cx < a and cy < b * math.sqrt(max(0.0, 1 - cx * cx / (a * a))) else '.'
        rows.append(row)
    return img, rows


def main():
    plaster = Image.open(os.path.join(TEX, 'lime_gypsum_plaster.png')).convert('RGBA')
    os.makedirs(os.path.join(TEX, DIR), exist_ok=True)
    loose = sheet_model('loose', LOOSE)
    states = {f'facing={f},part=0': dict({'model': loose}, **({'y': y} if y else {})) for f, y in FACINGS}
    layouts, pictures, used = [], [], set()
    for n, (a, b) in enumerate(OPENINGS):
        img, rows = arch_image(a, b, plaster, CROWN.get(n))
        part = BASE[n]
        layouts.append(rows)
        pictures.append((img, rows, a, b))
        for ri in range(len(rows) - 1, -1, -1):
            for ci, ch in enumerate(rows[ri]):
                if ch != 'X':
                    continue
                part += 1
                used.add(part)
                img.crop((ci * B, ri * B, ci * B + B, ri * B + B)).save(os.path.join(TEX, DIR, f'part_{part}.png'))
                model = sheet_model(f'part_{part}', f'{DIR}/part_{part}')
                for f, y in FACINGS:
                    states[f'facing={f},part={part}'] = dict({'model': model}, **({'y': y} if y else {}))
    for old in range(1, PARTS + 1):              # a number no shape uses any more
        if old not in used:
            for f, y in FACINGS:
                states[f'facing={f},part={old}'] = dict({'model': loose}, **({'y': y} if y else {}))
            for ext in ('textures/block/%s/part_%d.png', 'models/block/%s/part_%d.json'):
                path = os.path.join(ASSETS, ext % (DIR, old))
                if os.path.exists(path):
                    os.remove(path)
    write(f'blockstates/{BLOCK}.json', json.dumps({'variants': states}, indent=2) + '\n')
    # the icon: the smallest arch whole, shrunk to one block
    small = pictures[-1][0]
    side = max(small.size)
    ic = Image.new('RGBA', (side, side), (0, 0, 0, 0))
    ic.paste(small, ((side - small.size[0]) // 2, side - small.size[1]))
    os.makedirs(os.path.join(ASSETS, 'textures', 'item'), exist_ok=True)
    ic.resize((B, B), Image.NEAREST).save(os.path.join(ASSETS, 'textures', 'item', BLOCK + '.png'))
    write(f'models/item/{BLOCK}.json', json.dumps({'parent': 'minecraft:item/generated',
                                                   'textures': {'layer0': 'babylonmod:item/' + BLOCK}}, indent=2) + '\n')

    line = '    private static final String[][] ARCHES = { ' + ', '.join(
        '{ ' + ', '.join(f'"{r}"' for r in rows) + ' }' for rows in layouts) + ' };'
    print(len(used), 'parts in use of', PARTS)
    print(line)
    if os.path.exists(JAVA) and line.strip() not in open(JAVA, encoding='utf-8').read():
        print('WARNING: FriezeArchFacadeBlock.java has different shapes; put the line above in it')

    # preview: each arch on a plaster wall with its opening dark and upright frieze below the feet
    S = B
    total = sum(p[0].size[0] for p in pictures) + S * (len(pictures) + 1)
    hmax = max(p[0].size[1] for p in pictures) + 2 * S
    sheet = Image.new('RGBA', (total, hmax), (40, 40, 40, 255))
    upright = Image.open(os.path.join(TEX, 'throne_room', 'frieze_upright.png')).convert('RGBA')
    x0 = S
    for img, rows, a, b in pictures:
        w, h = img.size
        top = hmax - 2 * S - h
        for qx in range(w):
            for qy in range(h + 2 * S):
                x, y = (qx + 0.5) / B - w / B / 2.0, (h - qy - 0.5) / B
                inside = abs(x) < a and (y < 0 or y < b * math.sqrt(1 - x * x / (a * a)))
                sheet.putpixel((x0 + qx, top + qy), (25, 25, 30, 255) if inside else plaster.getpixel((qx % B, qy % B)))
        sheet.alpha_composite(img, (x0, top))
        for sx in (-1, 1):                       # the upright frieze block beside each foot
            col = int(math.floor(w / B / 2.0 + sx * (a + 0.5)))
            for k in range(2):
                sheet.paste(upright, (x0 + col * B, top + h + k * S))
        x0 += w + S
    sheet.resize((sheet.size[0] * 3, sheet.size[1] * 3), Image.NEAREST).convert('RGB').save(
        os.path.join(ROOT, 'tools', 'arch', 'frieze_arch_preview.png'))


if __name__ == '__main__':
    main()
