"""Throne room ceiling and wall pieces: cedar beams and rafters, reed matting, and painted
border friezes on the lime gypsum plaster.

Run from the repo root:  python tools/ceiling/gen_throne_room.py

Paints every texture and writes every model, blockstate and item model for:
  cedar_beam, cedar_beam_banded     a beam one block thick, laid like a log
  cedar_beam_end                    the end of a beam at a wall, with a scrolled bracket under it
  cedar_rafter                      two thin rafters under a ceiling
  cedar_rafter_matting              the same with a sheet of reed matting above them
  reed_matting, reed_matting_slab   woven reed, as a block and a slab
  reed_matting_ceiling              a thin sheet of matting under a roof that is already built
  lime_gypsum_plaster_frieze, _upright, _corner            plaster with a painted band
  lime_gypsum_plaster_frieze_facade, _upright_facade, _corner_facade   the same as thin sheets
  lime_gypsum_plaster_palmette      a frieze of palmettes filling the block, blue and pale by turns
  lime_gypsum_plaster_palmette_band the same frieze at half size, as a band across the plaster
"""
import json
import math
import os
import random

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod')
TEX = os.path.join(ASSETS, 'textures', 'block')
NS = 'babylonmod:block/'
B = 32
SUFFIX = ['', '1', '2', '3']
FACINGS = [('north', 0), ('east', 90), ('south', 180), ('west', 270)]
PLASTER = 'lime_gypsum_plaster'


def write(rel, text):
    path = os.path.join(ASSETS, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', newline='\n') as f:
        f.write(text)


def dump(rel, obj):
    write(rel, json.dumps(obj, indent=2) + '\n')


def save(img, name):
    path = os.path.join(TEX, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def rot(model, y=0, x=0):
    out = {'model': model}
    if x:
        out['x'] = x
    if y:
        out['y'] = y
    return out


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


# ---------------------------------------------------------------- cedar

CEDAR = (118, 72, 46)
BRONZE = (168, 122, 62)


def cedar_side(seed):
    """Rough reddish-brown grain running up the texture; tiles both ways."""
    r = random.Random(seed)
    img = Image.new('RGB', (B, B))
    px = img.load()
    col = [1.0 + r.uniform(-0.16, 0.14) for _ in range(B)]
    for i in range(B):       # soften across the grain, wrapping
        col[i] = (col[i - 1] + 2 * col[i] + col[(i + 1) % B]) / 4 + r.uniform(-0.05, 0.05)
    cracks = {r.randrange(B): (r.randrange(B), r.randrange(8, 20)) for _ in range(4)}
    for x in range(B):
        for y in range(B):
            k = col[x] + r.uniform(-0.035, 0.035) + 0.04 * math.sin((y + x * 0.5) * 2 * math.pi / B)
            if x in cracks and (y - cracks[x][0]) % B < cracks[x][1]:
                k -= 0.28                                  # a split along the grain
            px[x, y] = shade(CEDAR, k)
    return img


def cedar_end(seed):
    r = random.Random(seed)
    img = Image.new('RGB', (B, B))
    px = img.load()
    cx, cy = B / 2 + r.uniform(-2, 2), B / 2 + r.uniform(-2, 2)
    for x in range(B):
        for y in range(B):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy) + 0.6 * math.sin(math.atan2(y - cy, x - cx) * 3)
            k = 0.95 + (0.12 if int(d / 2.2) % 2 else -0.06) + r.uniform(-0.04, 0.04)
            if min(x, y, B - 1 - x, B - 1 - y) < 2:
                k -= 0.18                                  # the adzed edge
            px[x, y] = shade(mix(CEDAR, (138, 94, 62), 0.5), k)
    return img


def banded(side):
    """A hammered bronze strap round the beam."""
    img = side.copy()
    px = img.load()
    r = random.Random(7)
    for y in range(12, 20):
        for x in range(B):
            k = 1.0 + r.uniform(-0.07, 0.07) + (0.12 if y == 13 else 0) - (0.2 if y in (12, 19) else 0)
            if (x % 8 == 3 or x % 8 == 4) and y in (15, 16):
                k -= 0.28                                  # rivets
            px[x, y] = shade(BRONZE, k)
    for x in range(B):
        px[x, 20] = shade(px[x, 20], 0.72)                 # its shadow on the wood
    return img


def scroll():
    """The side of the bracket: a volute cut into the wood. 16 x 16 pixels of block, 2 texels each."""
    img = cedar_end(5)
    px = img.load()
    cx, cy = 23.0, 11.0
    for x in range(B):
        for y in range(B):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            a = math.atan2(y + 0.5 - cy, x + 0.5 - cx)
            t = (d - a / (2 * math.pi) * 5.0) % 5.0
            k = 1.0 + (-0.30 if t < 1.3 else (0.10 if t < 2.6 else 0.0))
            if d < 1.8:
                k = 1.18
            px[x, y] = shade(mix(CEDAR, (138, 94, 62), 0.35), k * (0.96 + 0.04 * ((x * 7 + y * 13) % 3)))
    return img


# ---------------------------------------------------------------- reed

REED = (178, 142, 86)


def reed(seed, dark_strip=False, lashing=False):
    """Bundles of reed running across, bound with cords running down."""
    r = random.Random(seed)
    img = Image.new('RGB', (B, B))
    px = img.load()
    for row in range(B // 2):
        tone = 1.0 + r.uniform(-0.12, 0.10)
        if dark_strip and 6 <= row <= 8:
            tone -= 0.30
        for x in range(B):
            for sub in range(2):
                y = row * 2 + sub
                k = tone + (0.07 if sub == 0 else -0.13) + r.uniform(-0.04, 0.04)
                over = (x // 8 + row) % 2 == 0
                if x % 8 == 3 and over:
                    k -= 0.30                              # the cord passing over
                elif x % 8 == 4 and over:
                    k -= 0.12
                px[x, y] = shade(REED, k)
    if lashing:
        for i in range(B):
            for x, y in ((i, i), (B - 1 - i, i)):
                if 4 <= i < B - 4:
                    px[x, y] = shade(REED, 0.55)
                    px[(x + 1) % B, y] = shade(px[(x + 1) % B, y], 0.8)
    return img


# ---------------------------------------------------------------- frieze

RED = (150, 66, 44)
OCHRE = (196, 142, 70)
BAND = 12                      # texels across the band
BAND0 = (B - BAND) // 2        # where it starts, so it lies along the middle of the block


def band(across, along):
    """Colour of the painted band at a place across it and along it, or None for bare plaster."""
    if across in (0, 11):
        return RED
    if across in (2, 9):
        return OCHRE
    if 3 <= across <= 8:
        half = (across - 2) * 4 / 6
        return RED if abs(along % 8 - 3.5) < half else None
    return None


def painted(plaster, at):
    """Plaster with the band painted on it; at(x, y) gives (across, along) or None."""
    img = plaster.copy()
    px = img.load()
    for y in range(B):
        for x in range(B):
            w = at(x, y)
            c = band(*w) if w else None
            if c:
                under = px[x, y]
                px[x, y] = mix(under, shade(c, sum(under) / 3 / 205), 0.74)
    return img


def horizontal(x, y):
    return (y - BAND0, x) if BAND0 <= y < BAND0 + BAND else None


def upright(x, y):
    return (BAND0 + BAND - 1 - x, y) if BAND0 <= x < BAND0 + BAND else None


def corner(x, y):
    """The band coming in from the left and turning down, mitred."""
    dx, dy = x - (B - 1) / 2, y - (B - 1) / 2
    if dx + dy < 0:
        return (int(dy + BAND / 2), x) if abs(dy) < BAND / 2 else None
    return (int(BAND / 2 - dx), y) if abs(dx) < BAND / 2 else None


# ---------------------------------------------------------------- palmette frieze

P_RED = (158, 58, 44)
P_BLUE = (52, 96, 140)
P_CREAM = (234, 222, 198)


def fan(dx, dy, R, n, blue):
    """A palmette: petals fanning up from a heart. dx across from its middle, dy up from its base."""
    r = math.hypot(dx, dy)
    if r <= R * 0.24:
        return (P_RED if blue else P_BLUE) if r <= R * 0.11 else P_CREAM
    if dy < -0.5 or r > R + 0.5:
        return None
    a = math.degrees(math.atan2(dy, dx))
    step = 156.0 / (n - 1)
    ca = 12 + max(0, min(n - 1, round((a - 12) / step))) * step
    off = r * abs(math.sin(math.radians(a - ca)))
    half = 0.35 + 0.09 * r
    if off > half:
        return None
    # a blue petal keeps a pale tip, as the painted ones are outlined in the pale colour
    return P_BLUE if blue and r < R - 1.2 else P_CREAM


def palmette_full(blue):
    """One palmette filling a block, between two borders of crosses. Returns colours by [y][x]."""
    g = [[P_RED] * B for _ in range(B)]
    for x in range(B):
        for top, d in ((0, 1), (B - 1, -1)):
            g[top][x] = P_BLUE
            g[top + 4 * d][x] = P_CREAM
            g[top + 5 * d][x] = P_BLUE
            if x % 4 == 1:
                for y in (1, 2, 3):
                    g[top + y * d][x] = P_CREAM
            elif x % 4 in (0, 2):
                g[top + 2 * d][x] = P_CREAM
        g[24][x] = g[25][x] = P_BLUE
        if x < 5 or x > 26:
            g[23][x] = P_CREAM                  # the stalk running on into the next block
    for y in range(6, 24):
        for x in range(B):
            dx, dy = x - 15.5, 21 - y
            c = fan(dx, dy, 12, 7, blue)
            if c:
                g[y][x] = c
            elif not blue and dy < 0 and abs(dx) <= -dy * 1.6 + 0.5:
                g[y][x] = P_BLUE                # the mound the pale palmette stands on
            for sx in (-8.5, 8.5):              # the scrolls at its foot
                rr = math.hypot(dx - sx, y - 22)
                if 1.2 < rr <= 2.4:
                    g[y][x] = P_CREAM
                elif rr <= 1.2:
                    g[y][x] = P_RED
    return g


def palmette_band():
    """The same frieze at half size across the middle of the block: a blue palmette, then a pale one."""
    g = [[None] * B for _ in range(B)]
    for x in range(B):
        for y in (8, 10, 21, 23):
            g[y][x] = P_BLUE
        for y in (9, 22):
            g[y][x] = P_CREAM if x % 2 else P_RED
        for y in range(11, 21):
            g[y][x] = P_RED
        g[20][x] = P_BLUE
        for cx, blue in ((7.5, True), (23.5, False)):
            for y in range(11, 21):
                c = fan(x - cx, 19 - y, 6.5, 5, blue)
                if c:
                    g[y][x] = c
            if abs(abs(x - cx) - 5.5) < 0.6:
                g[19][x] = P_CREAM              # a dot for each scroll
    return g


def paint_grid(plaster, g):
    img = plaster.copy()
    px = img.load()
    for y in range(B):
        for x in range(B):
            if g[y][x]:
                under = px[x, y]
                px[x, y] = mix(under, shade(g[y][x], sum(under) / 3 / 205), 0.8)
    return img


def palmettes():
    plaster = [Image.open(os.path.join(TEX, PLASTER + s + '.png')).convert('RGB') for s in SUFFIX]
    base = 'lime_gypsum_plaster_palmette'
    states = {}
    for blue in (True, False):
        name = 'palmette_' + ('blue' if blue else 'white')
        save(paint_grid(plaster[0], palmette_full(blue)), 'throne_room/' + name)
        dump(f'models/block/throne_room/{name}.json', {
            'parent': 'minecraft:block/cube_column',
            'textures': {'end': NS + PLASTER, 'side': NS + 'throne_room/' + name}})
        states['blue=' + ('true' if blue else 'false')] = rot(f'{NS}throne_room/{name}')
    dump(f'blockstates/{base}.json', {'variants': states})
    block_item(base, f'{NS}throne_room/palmette_blue')
    models = []
    for k, s in enumerate(SUFFIX):
        save(paint_grid(plaster[k], palmette_band()), 'throne_room/palmette_band' + s)
        dump(f'models/block/throne_room/palmette_band{s}.json', {
            'parent': 'minecraft:block/cube_column',
            'textures': {'end': NS + PLASTER + s, 'side': NS + 'throne_room/palmette_band' + s}})
        models.append(f'{NS}throne_room/palmette_band{s}')
    dump(f'blockstates/{base}_band.json', {'variants': {'': [rot(m) for m in models]}})
    block_item(base + '_band', models[0])
    # a picture of both in a run
    def load(n):
        return Image.open(os.path.join(TEX, 'throne_room', n + '.png')).convert('RGB')
    sheet = Image.new('RGB', (4 * B, 3 * B + 4), (40, 40, 40))
    for i in range(4):
        sheet.paste(plaster[i], (i * B, 0))
        sheet.paste(load('palmette_blue' if i % 2 == 0 else 'palmette_white'), (i * B, B))
        sheet.paste(load('palmette_band' + SUFFIX[i]), (i * B, 2 * B + 4))
    sheet.resize((sheet.size[0] * 6, sheet.size[1] * 6), Image.NEAREST).save(os.path.join(ROOT, 'tools', 'ceiling', 'palmette_preview.png'))


# ---------------------------------------------------------------- models


def sheet_model(name, texture):
    dump(f'models/block/throne_room/{name}.json', {
        'parent': 'minecraft:block/block',
        'textures': {'particle': NS + PLASTER, 'face': NS + texture},
        'elements': [{'from': [0, 0, 15.9], 'to': [16, 16, 15.9],
                      'faces': {'north': {'uv': [0, 0, 16, 16], 'texture': '#face'}}}]})
    return f'{NS}throne_room/{name}'


def block_item(name, model):
    dump(f'models/item/{name}.json', {'parent': model})


def flat_item(name, texture):
    dump(f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': NS + texture}})


def friezes():
    plaster = [Image.open(os.path.join(TEX, PLASTER + s + '.png')).convert('RGB') for s in SUFFIX]
    base = 'lime_gypsum_plaster_frieze'
    for kind, at in (('', horizontal), ('_upright', upright)):
        cubes, sheets = [], []
        for k, s in enumerate(SUFFIX):
            tex = f'throne_room/frieze{kind}{s}'
            save(painted(plaster[k], at), tex)
            dump(f'models/block/throne_room/frieze{kind}{s}.json', {
                'parent': 'minecraft:block/cube_column',
                'textures': {'end': NS + PLASTER + s, 'side': NS + tex}})
            cubes.append(f'{NS}throne_room/frieze{kind}{s}')
            sheets.append(sheet_model(f'frieze{kind}_sheet{s}', tex))
        dump(f'blockstates/{base}{kind}.json', {'variants': {'': [rot(m) for m in cubes]}})
        block_item(base + kind, cubes[0])
        dump(f'blockstates/{base}{kind}_facade.json',
             {'variants': {f'facing={f}': [rot(m, y) for m in sheets] for f, y in FACINGS}})
        flat_item(f'{base}{kind}_facade', f'throne_room/frieze{kind}')
    # corners: 0 left and down, 1 right and down, 2 left and up, 3 right and up
    cube_states, sheet_states = {}, {}
    for c in range(4):
        cubes, sheets = [], []
        for k, s in enumerate(SUFFIX):
            img = painted(plaster[k], corner)
            if c & 1:
                img = img.transpose(Image.FLIP_LEFT_RIGHT)
            if c & 2:
                img = img.transpose(Image.FLIP_TOP_BOTTOM)
            tex = f'throne_room/frieze_corner_{c}{s}'
            save(img, tex)
            p = NS + PLASTER + s
            dump(f'models/block/throne_room/frieze_corner_{c}{s}.json', {
                'parent': 'minecraft:block/cube',
                'textures': {'particle': p, 'north': NS + tex, 'south': p, 'east': p, 'west': p, 'up': p, 'down': p}})
            cubes.append(f'{NS}throne_room/frieze_corner_{c}{s}')
            sheets.append(sheet_model(f'frieze_corner_{c}_sheet{s}', tex))
        for f, y in FACINGS:
            cube_states[f'corner={c},facing={f}'] = [rot(m, y) for m in cubes]
            sheet_states[f'corner={c},facing={f}'] = [rot(m, y) for m in sheets]
    dump(f'blockstates/{base}_corner.json', {'variants': cube_states})
    dump(f'blockstates/{base}_corner_facade.json', {'variants': sheet_states})
    block_item(base + '_corner', f'{NS}throne_room/frieze_corner_0')
    flat_item(base + '_corner_facade', 'throne_room/frieze_corner_0')


def matting():
    names = []
    for k, s in enumerate(SUFFIX):
        save(reed(40 + k, dark_strip=(k == 2), lashing=(k == 3)), 'throne_room/reed_matting' + s)
        names.append('throne_room/reed_matting' + s)
    full, bottom, top, sheets = [], [], [], []
    for s, tex in zip(SUFFIX, names):
        t = {'bottom': NS + tex, 'top': NS + tex, 'side': NS + tex}
        dump(f'models/block/throne_room/reed_matting{s}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': NS + tex}})
        dump(f'models/block/throne_room/reed_matting_slab{s}.json', {'parent': 'minecraft:block/slab', 'textures': t})
        dump(f'models/block/throne_room/reed_matting_slab_top{s}.json', {'parent': 'minecraft:block/slab_top', 'textures': t})
        # the ceiling sheet: seen from below, with the reeds running across the rafters
        dump(f'models/block/throne_room/reed_matting_ceiling{s}.json', {
            'parent': 'minecraft:block/block',
            'textures': {'particle': NS + tex, 'face': NS + tex},
            'elements': [{'from': [0, 15.5, 0], 'to': [16, 15.5, 16],
                          'faces': {'down': {'uv': [0, 0, 16, 16], 'texture': '#face'},
                                    'up': {'uv': [0, 0, 16, 16], 'texture': '#face'}}}]})
        full.append(f'{NS}throne_room/reed_matting{s}')
        bottom.append(f'{NS}throne_room/reed_matting_slab{s}')
        top.append(f'{NS}throne_room/reed_matting_slab_top{s}')
        sheets.append(f'{NS}throne_room/reed_matting_ceiling{s}')
    dump('blockstates/reed_matting.json', {'variants': {'': [rot(m) for m in full]}})
    dump('blockstates/reed_matting_slab.json', {'variants': {
        'type=bottom': [rot(m) for m in bottom], 'type=top': [rot(m) for m in top], 'type=double': [rot(m) for m in full]}})
    dump('blockstates/reed_matting_ceiling.json', {'variants': {
        'axis=z': [rot(m) for m in sheets], 'axis=x': [rot(m, 90) for m in sheets]}})
    block_item('reed_matting', full[0])
    block_item('reed_matting_slab', bottom[0])
    flat_item('reed_matting_ceiling', names[0])
    return names


def cedar(reeds):
    save(cedar_side(1), 'throne_room/cedar_beam_side')
    save(cedar_end(2), 'throne_room/cedar_beam_end')
    save(banded(cedar_side(1)), 'throne_room/cedar_beam_banded')
    save(scroll(), 'throne_room/cedar_scroll')
    side, end, band_, scr = (NS + 'throne_room/' + n for n in ('cedar_beam_side', 'cedar_beam_end', 'cedar_beam_banded', 'cedar_scroll'))
    for name, tex in (('cedar_beam', side), ('cedar_beam_banded', band_)):
        dump(f'models/block/throne_room/{name}.json', {'parent': 'minecraft:block/cube_column', 'textures': {'end': end, 'side': tex}})
        dump(f'models/block/throne_room/{name}_horizontal.json',
             {'parent': 'minecraft:block/cube_column_horizontal', 'textures': {'end': end, 'side': tex}})
        m = f'{NS}throne_room/{name}'
        dump(f'blockstates/{name}.json', {'variants': {
            'axis=y': rot(m), 'axis=z': rot(m + '_horizontal', 0, 90), 'axis=x': rot(m + '_horizontal', 90, 90)}})
        block_item(name, m)

    # rafters: two to a block, running north-south, hung from the top of the block
    def rafters(top):
        els = []
        for x0 in (2, 10):
            els.append({'from': [x0, 11, 0], 'to': [x0 + 4, top, 16], 'faces': {
                'down': {'uv': [x0, 0, x0 + 4, 16], 'texture': '#wood'},
                'east': {'uv': [x0, 0, x0 + 5, 16], 'rotation': 90, 'texture': '#wood'},
                'west': {'uv': [x0 + 5, 0, x0 + 10, 16], 'rotation': 90, 'texture': '#wood'},
                'north': {'uv': [x0, 11, x0 + 4, 16], 'texture': '#end', 'cullface': 'north'},
                'south': {'uv': [x0, 11, x0 + 4, 16], 'texture': '#end', 'cullface': 'south'}}})
        return els

    dump('models/block/throne_room/cedar_rafter.json', {
        'parent': 'minecraft:block/block', 'textures': {'particle': side, 'wood': side, 'end': end},
        'elements': rafters(16)})
    dump('blockstates/cedar_rafter.json', {'variants': {
        'axis=z': rot(f'{NS}throne_room/cedar_rafter'), 'axis=x': rot(f'{NS}throne_room/cedar_rafter', 90)}})
    block_item('cedar_rafter', f'{NS}throne_room/cedar_rafter')
    models = []
    for s, tex in zip(SUFFIX, reeds):
        dump(f'models/block/throne_room/cedar_rafter_matting{s}.json', {
            'parent': 'minecraft:block/block',
            'textures': {'particle': side, 'wood': side, 'end': end, 'reed': NS + tex},
            'elements': rafters(15.75) + [{'from': [0, 15.75, 0], 'to': [16, 15.75, 16],
                                           'faces': {'down': {'uv': [0, 0, 16, 16], 'texture': '#reed'}}}]})
        models.append(f'{NS}throne_room/cedar_rafter_matting{s}')
    dump('blockstates/cedar_rafter_matting.json', {'variants': {
        'axis=z': [rot(m) for m in models], 'axis=x': [rot(m, 90) for m in models]}})
    block_item('cedar_rafter_matting', models[0])

    # the beam end: the wall is to the south, the bracket hangs below against it
    def step(z0, y0, y1):
        f = {'north': {'uv': [0, 0, 14, y1 - y0], 'texture': '#wood', 'rotation': 0},
             'down': {'uv': [1, 0, 15, 16 - z0], 'texture': '#wood'},
             'east': {'uv': [16, -y1, z0, -y0], 'texture': '#scroll'},
             'west': {'uv': [z0, -y1, 16, -y0], 'texture': '#scroll'}}
        return {'from': [1, y0, z0], 'to': [15, y1, 16], 'faces': f}

    beam = {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {
        'north': {'texture': '#end', 'cullface': 'north'}, 'south': {'texture': '#end', 'cullface': 'south'},
        'up': {'texture': '#band', 'rotation': 90, 'cullface': 'up'}, 'down': {'texture': '#band', 'rotation': 90},
        'east': {'texture': '#band', 'cullface': 'east'},
        'west': {'texture': '#band', 'cullface': 'west'}}}
    dump('models/block/throne_room/cedar_beam_end.json', {
        'parent': 'minecraft:block/block',
        'textures': {'particle': side, 'wood': side, 'end': end, 'band': band_, 'scroll': scr},
        'elements': [beam, step(2, -3, 0), step(4, -6, -3), step(7, -9, -6), step(11, -12, -9)]})
    m = f'{NS}throne_room/cedar_beam_end'
    dump('blockstates/cedar_beam_end.json', {'variants': {
        'facing=south': rot(m), 'facing=west': rot(m, 90), 'facing=north': rot(m, 180), 'facing=east': rot(m, 270)}})
    block_item('cedar_beam_end', m)


def preview():
    def load(n):
        return Image.open(os.path.join(TEX, 'throne_room', n + '.png')).convert('RGB')
    rows = [['frieze_corner_3', 'frieze', 'frieze1', 'frieze_corner_2', 'reed_matting', 'reed_matting1', 'cedar_beam_side', 'cedar_beam_end'],
            ['frieze_upright', None, None, 'frieze_upright2', 'reed_matting2', 'reed_matting3', 'cedar_beam_banded', 'cedar_scroll'],
            ['frieze_corner_1', 'frieze2', 'frieze3', 'frieze_corner_0', 'reed_matting', 'reed_matting1', 'cedar_beam_side', None]]
    plain = Image.open(os.path.join(TEX, PLASTER + '.png')).convert('RGB')
    sheet = Image.new('RGB', (8 * B + 8, 3 * B), (40, 40, 40))
    for j, row in enumerate(rows):
        for i, n in enumerate(row):
            sheet.paste(load(n) if n else (plain if i < 4 else Image.new('RGB', (B, B), (40, 40, 40))),
                        (i * B + (4 if i >= 4 else 0) + (4 if i >= 6 else 0), j * B))
    sheet.resize((sheet.size[0] * 5, sheet.size[1] * 5), Image.NEAREST).save(os.path.join(ROOT, 'tools', 'ceiling', 'throne_room_preview.png'))


def main():
    friezes()
    cedar(matting())
    palmettes()
    preview()
    print('done')


if __name__ == '__main__':
    main()
