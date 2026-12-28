"""Plaster lined baked brick: wall blocks that are baked brick on every side but one, which is
lime gypsum plaster. For a wall that is brick outside and plaster inside without a facade.

Run from the repo root:  python tools/arch/gen_plaster_lined.py

Each block copies the models of its brick block, with their weights, and puts the plaster of
its counterpart on the south face. ModDirectionalBlock turns that face towards whoever places
it. The arch that goes with them is made by tools/arch/gen_plaster_arches.py.
"""
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod')
NS = 'babylonmod:block/'
DIR = 'plaster_lined'
# block -> (the brick block it copies, the plaster texture on its inside)
BLOCKS = {'plaster_lined_baked_brick': ('baked_brick', 'lime_gypsum_plaster'),
          'plaster_lined_baked_bricks_bottom_dark': ('baked_bricks_bottom_dark', 'lime_gypsum_plaster_bottom_dark'),
          'plaster_lined_baked_bricks_bottom_fade': ('baked_bricks_bottom_fade', 'lime_gypsum_plaster_bottom_fade'),
          'plaster_lined_baked_bricks_top_fade_mud_top': ('baked_bricks_top_fade_mud_top', 'lime_gypsum_plaster_top_fade')}
FACINGS = [('north', 0), ('east', 90), ('south', 180), ('west', 270)]


def load(rel):
    with open(os.path.join(ASSETS, rel), encoding='utf-8-sig') as f:
        return json.load(f)


def dump(rel, obj):
    path = os.path.join(ASSETS, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', newline='\n') as f:
        f.write(json.dumps(obj, indent=2) + '\n')


def main():
    for block, (brick, plaster) in BLOCKS.items():
        entries = load(f'blockstates/{brick}.json')['variants']['']
        seen, models = [], []
        for e in entries:                       # the brick block may list a model once for each way it is turned
            if e['model'] not in seen:
                seen.append(e['model'])
                models.append((e['model'], e.get('weight', 1)))
        out = []
        for n, (model, weight) in enumerate(models):
            m = load('models/' + model.split(':')[1] + '.json')
            t = m['textures']
            if m['parent'].endswith('cube_all'):
                top = bottom = side = t['all']
            else:
                top, bottom, side = t['top'], t['bottom'], t['side']
            inside = NS + plaster + (str(n % 4) if n % 4 else '')
            assert os.path.exists(os.path.join(ASSETS, 'textures', 'block', inside.split('/')[-1] + '.png')), inside
            name = f'{DIR}/{block}{n if n else ""}'
            dump(f'models/block/{name}.json', {
                'parent': 'minecraft:block/cube',
                'textures': {'particle': side, 'up': top, 'down': bottom, 'north': side, 'east': side, 'west': side, 'south': inside}})
            out.append((NS + name, weight))
        dump(f'blockstates/{block}.json', {'variants': {
            'facing=' + f: [dict({'model': m, 'weight': w}, **({'y': y} if y else {})) for m, w in out] for f, y in FACINGS}})
        dump(f'models/item/{block}.json', {'parent': out[0][0], 'display': {'gui': {
            'rotation': [30, 45, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]}}})
        print(block, len(out), 'models')


if __name__ == '__main__':
    main()
