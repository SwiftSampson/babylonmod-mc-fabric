"""Plaster facades: thin sheets that put a plaster face on a wall that is already built.

Run from the repo root:  python tools/arch/gen_plaster_facades.py

Four flat sheets, one for each plaster block (plain, dark, bottom fade and the side of the roof
block), and an arch facade: plaster everywhere except the opening, laid out and formed the same
way as the lapis flower arch facade. Every sheet picks at random among the four textures of its
plaster, and the plain one is also turned four ways as the plain block is.

The two arch shapes and the order of their parts repeat FlowerArchBlock.java and
tools/arch/GenFlowerArch.java and have to stay the same in all three.
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod')
NS = 'babylonmod:block/'
DIR = 'plaster_facade'
SUFFIX = ['', '1', '2', '3']
FACINGS = [('north', 0), ('east', 90), ('south', 180), ('west', 270)]

# facade block -> the texture its sheet shows
FLAT = {'lime_gypsum_plaster_facade': 'lime_gypsum_plaster',
        'lime_gypsum_plaster_dark_facade': 'lime_gypsum_plaster_bottom_dark',
        'lime_gypsum_plaster_bottom_fade_facade': 'lime_gypsum_plaster_bottom_fade',
        'lime_gypsum_plaster_roof_facade': 'lime_gypsum_plaster_top_fade'}
ARCH = 'lime_gypsum_plaster_arch_facade'
PLAIN = 'lime_gypsum_plaster'
BRICK = 'sandstone'                     # the texture of the side of the baked_brick block
BRICK_SUFFIX = ['', '1', '2', '3', '4', '5']
BRICK_WEIGHT = [30, 15, 15, 15, 15, 10]
# the other baked brick facades: block -> (the texture of the side of its block, how many, weights)
BRICK_FLAT = {'baked_bricks_bottom_dark_facade': ('baked_bricks_bottom_dark', [10, 15, 15, 15, 15, 10, 10, 10]),
              'baked_bricks_bottom_fade_facade': ('baked_bricks_bottom_fade', [15, 15, 15, 15, 15, 10, 15]),
              'baked_bricks_top_fade_mud_top_facade': ('sandstone_mid_dark', [1, 1, 1, 1])}
# Baked brick over the arch blocks themselves: one sheet in front of every block of a sandstone
# or plaster arch, with the opening cut out. The shapes, curves and part numbers are those of
# PlasterArchBlock and have to be the same in BrickArchFacadeBlock.java.
BRICK_ARCH = 'baked_brick_arch_facade'
BRICK_DIR = 'brick_facade'
BRICK_ARCHES = [(['XXXXX', 'XOOOX', 'XOOOX'], 2.5, 2.55), (['XXX', 'XOX'], 1.5, 1.4), (['XX'], 1.0, 0.85), (['X'], 0.5, 0.6)]
LOOSE = 'glazed_bricks_animal_bottom'   # what an arch facade shows until its arch is whole

# Top row first. X is a part of the arch, O is the opening, a dot is ordinary wall.
FIVE = ['.XXXXX.', 'XXXXXXX', 'XXOOOXX', 'XXOOOXX', 'XOOOOOX']
TRIPLE = ['.XXX.', 'XXXXX', 'XXOXX', 'XOOOX']
ARCHES = [(FIVE, 2.5, 2.5), (TRIPLE, 1.5, 1.33)]   # rows, half the opening's width, its rise


def write(rel, text):
    path = os.path.join(ASSETS, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', newline='\n') as f:
        f.write(text)


def dump(rel, obj):
    write(rel, json.dumps(obj, indent=2) + '\n')


def sheet_model(name, texture, turn=0):
    face = {'uv': [0, 0, 16, 16], 'texture': '#face'}
    if turn:
        face['rotation'] = turn
    dump(f'models/block/{DIR}/{name}.json', {
        'parent': 'minecraft:block/block',
        'textures': {'particle': NS + PLAIN, 'face': NS + texture},
        'elements': [{'from': [0, 0, 15.9], 'to': [16, 16, 15.9], 'faces': {'north': face}}]})
    return f'{NS}{DIR}/{name}'


def brick_arch():
    bricks = [Image.open(os.path.join(ASSETS, 'textures', 'block', BRICK + t + '.png')).convert('RGBA') for t in BRICK_SUFFIX]
    B = bricks[0].size[0]
    os.makedirs(os.path.join(ASSETS, 'textures', 'block', BRICK_DIR), exist_ok=True)
    loose = sheet_model('arch_loose', LOOSE)
    states = {f'facing={f},part=0': dict({'model': loose}, **({'y': y} if y else {})) for f, y in FACINGS}
    part, boards = 0, []
    for rows, a, b in BRICK_ARCHES:
        wide, high = len(rows[0]), len(rows)
        board = Image.new('RGBA', (wide * B, high * B), (25, 25, 30, 255))
        for ri in range(high - 1, -1, -1):
            for ci in range(wide):
                if rows[ri][ci] != 'X':
                    continue
                part += 1
                models = []
                for k, t in enumerate(BRICK_SUFFIX):
                    img = bricks[k].copy()
                    px_ = img.load()
                    for py in range(B):
                        for px in range(B):
                            x = ci - wide / 2.0 + (px + 0.5) / B
                            y = high - ri - (py + 0.5) / B
                            if abs(x) < a and y < b * math.sqrt(1 - x * x / (a * a)):
                                px_[px, py] = (0, 0, 0, 0)
                    name = f'arch_{part}{("_" + t) if t else ""}'
                    img.save(os.path.join(ASSETS, 'textures', 'block', BRICK_DIR, name + '.png'))
                    dump(f'models/block/{BRICK_DIR}/{name}.json', {
                        'parent': 'minecraft:block/block',
                        'textures': {'particle': NS + BRICK, 'face': f'{NS}{BRICK_DIR}/{name}'},
                        'elements': [{'from': [0, 0, 15.9], 'to': [16, 16, 15.9],
                                      'faces': {'north': {'uv': [0, 0, 16, 16], 'texture': '#face'}}}]})
                    models.append(f'{NS}{BRICK_DIR}/{name}')
                    if k == part % len(bricks):
                        board.paste(img, (ci * B, ri * B), img)
                for f, y in FACINGS:
                    states[f'facing={f},part={part}'] = [dict({'model': m, 'weight': w}, **({'y': y} if y else {}))
                                                         for m, w in zip(models, BRICK_WEIGHT)]
        boards.append(board)
    dump(f'blockstates/{BRICK_ARCH}.json', {'variants': states})
    dump(f'models/item/{BRICK_ARCH}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}{BRICK_DIR}/arch_{part}'}})
    sheet = Image.new('RGBA', (sum(p.size[0] for p in boards) + B * (len(boards) - 1), max(p.size[1] for p in boards)), (40, 40, 40, 255))
    x = 0
    for p in boards:
        sheet.paste(p, (x, sheet.size[1] - p.size[1]))
        x += p.size[0] + B
    sheet.resize((sheet.size[0] * 3, sheet.size[1] * 3), Image.NEAREST).save(os.path.join(ROOT, 'tools', 'arch', 'brick_arch_preview.png'))
    print(f'brick arch: {part} parts')


def variants(models):
    out = {}
    for facing, y in FACINGS:
        out['facing=' + facing] = [dict({'model': m}, **({'y': y} if y else {})) for m in models]
    return out


def main():
    # the flat sheets
    plain_models = []
    for block, texture in FLAT.items():
        models = []
        for s in SUFFIX:
            for turn in ((0, 90, 180, 270) if texture == PLAIN else (0,)):
                models.append(sheet_model(f'{texture}{s}' + (f'_r{turn}' if turn else ''), texture + s, turn))
        if texture == PLAIN:
            plain_models = models
        dump(f'blockstates/{block}.json', {'variants': variants(models)})
        dump(f'models/item/{block}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': NS + texture}})

    # baked brick: the six faces of the baked_brick block, weighted as it weights them, never turned
    models = [sheet_model(BRICK + s, BRICK + s) for s in BRICK_SUFFIX]
    dump('blockstates/baked_brick_facade.json', {'variants': {
        'facing=' + f: [dict({'model': m, 'weight': w}, **({'y': y} if y else {})) for m, w in zip(models, BRICK_WEIGHT)]
        for f, y in FACINGS}})
    dump('models/item/baked_brick_facade.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': NS + BRICK}})

    for block, (texture, weights) in BRICK_FLAT.items():
        models = [sheet_model(texture + (str(k) if k else ''), texture + (str(k) if k else '')) for k in range(len(weights))]
        dump(f'blockstates/{block}.json', {'variants': {
            'facing=' + f: [dict({'model': m, 'weight': w}, **({'y': y} if y else {})) for m, w in zip(models, weights)]
            for f, y in FACINGS}})
        dump(f'models/item/{block}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': NS + texture}})
    brick_arch()

    # the arch: each part is the plaster with the opening cut out of it
    plaster = [Image.open(os.path.join(ASSETS, 'textures', 'block', PLAIN + s + '.png')).convert('RGBA') for s in SUFFIX]
    B = plaster[0].size[0]
    states = {}
    # until its arch is whole a sheet shows a texture that stands out, so it is easy to see
    loose = sheet_model('arch_loose', LOOSE)
    for facing, y in FACINGS:
        states[f'facing={facing},part=0'] = dict({'model': loose}, **({'y': y} if y else {}))
    part, icon, cut_parts = 0, None, 0
    preview = []
    for rows, a, b in ARCHES:
        wide, high = len(rows[0]), len(rows)
        above = high - 1
        board = Image.new('RGBA', (wide * B, high * B), (40, 40, 40, 255))
        for ri in range(high - 1, -1, -1):
            for ci in range(wide):
                if rows[ri][ci] != 'X':
                    continue
                part += 1
                col, row = ci - wide // 2, above - 1 - ri

                def open_at(px, py):
                    x = col - 0.5 + (px + 0.5) / B
                    yy = row + 1 - (py + 0.5) / B
                    return yy >= 0 and x * x / (a * a) + yy * yy / (b * b) < 1

                holes = sum(open_at(px, py) for py in range(B) for px in range(B))
                if holes == 0:
                    models = plain_models
                    board.paste(plaster[part % 4], (ci * B, ri * B))
                else:
                    cut_parts += 1
                    models = []
                    for k, s in enumerate(SUFFIX):
                        img = plaster[k].copy()
                        px_ = img.load()
                        for py in range(B):
                            for px in range(B):
                                if open_at(px, py):
                                    px_[px, py] = (0, 0, 0, 0)
                        name = f'arch_{part}{("_" + s) if s else ""}'
                        os.makedirs(os.path.join(ASSETS, 'textures', 'block', DIR), exist_ok=True)
                        img.save(os.path.join(ASSETS, 'textures', 'block', DIR, name + '.png'))
                        models.append(sheet_model(name, f'{DIR}/{name}'))
                        if k == part % 4:
                            board.paste(img, (ci * B, ri * B), img)
                    if icon is None and 0.3 < holes / (B * B) < 0.6:
                        icon = f'{NS}{DIR}/arch_{part}'
                for facing, y in FACINGS:
                    states[f'facing={facing},part={part}'] = [dict({'model': m}, **({'y': y} if y else {})) for m in models]
        preview.append(board)
    dump(f'blockstates/{ARCH}.json', {'variants': states})
    dump(f'models/item/{ARCH}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': icon}})

    sheet = Image.new('RGBA', (sum(p.size[0] for p in preview) + B, max(p.size[1] for p in preview)), (40, 40, 40, 255))
    x = 0
    for p in preview:
        sheet.paste(p, (x, sheet.size[1] - p.size[1]))
        x += p.size[0] + B
    sheet = sheet.resize((sheet.size[0] * 3, sheet.size[1] * 3), Image.NEAREST)
    sheet.save(os.path.join(ROOT, 'tools', 'arch', 'plaster_arch_preview.png'))
    print(f'{part} parts, {cut_parts} cut by the opening, icon {icon}')


if __name__ == '__main__':
    main()
