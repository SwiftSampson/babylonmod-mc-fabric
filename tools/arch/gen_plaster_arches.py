"""The self-forming lime gypsum plaster arch, in three versions that differ only in the
underside of the arch: plaster, sandstone or lapis brick.

Run from the repo root:  python tools/arch/gen_plaster_arches.py

The shapes, their curves and the order of their parts repeat PlasterArchBlock.java and have to
stay the same in both. The curves follow the older hand-made plaster and sandstone arches, so
the new blocks fit the same doorways.

Each part is a model of upright strips whose bottoms follow the curve. Its texture has the
plaster on the left half and the underside's texture on the right half.
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod')
TEX = os.path.join(ASSETS, 'textures', 'block')
DIR = 'plaster_arch'
PLASTER = 'lime_gypsum_plaster'
# block -> (short name, the texture under the arch)
VERSIONS = {'lime_gypsum_plaster_arch': ('plain', PLASTER),
            'lime_gypsum_plaster_arch_sandstone': ('sandstone', 'sandstone'),
            'lime_gypsum_plaster_arch_lapis': ('lapis', 'lapis_brick_match_sandstone')}

# Top row first. X is a part of the arch, O is the opening. The biggest arch comes first.
ARCHES = [(['XXXXX', 'XOOOX', 'XOOOX'], 2.5, 2.55), (['XXX', 'XOX'], 1.5, 1.4), (['XX'], 1.0, 0.85), (['X'], 0.5, 0.6)]
STRIPS = 16
# The same arch with baked brick on one face and under the arch and plaster on the other face.
# LinedArchBlock.java says which face; here "a" has the plaster to the south and "b" to the north.
LINED = 'plaster_lined_baked_brick_arch'
BRICK = 'sandstone'                     # the texture of the side of the baked_brick block


def write(rel, text):
    path = os.path.join(ASSETS, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', newline='\n') as f:
        f.write(text)


def curve(a, b, x):
    return b * math.sqrt(1 - x * x / (a * a)) if abs(x) < a else 0.0


def face(h, y):
    return (0.002 + h * 0.496, y)


def side(across, up):
    return (0.502 + across * 0.496, up)


class Obj:
    def __init__(self):
        self.v, self.vt, self.vn, self.f = [], [], [], []

    def quad(self, p, uv, n):
        ax, ay, az = (p[1][i] - p[0][i] for i in range(3))
        bx, by, bz = (p[2][i] - p[0][i] for i in range(3))
        c = (ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx)
        if abs(c[0]) + abs(c[1]) + abs(c[2]) < 1e-9:
            bx, by, bz = (p[3][i] - p[0][i] for i in range(3))
            c = (ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx)
        order = [3, 2, 1, 0] if c[0] * n[0] + c[1] * n[1] + c[2] * n[2] < 0 else [0, 1, 2, 3]
        size = math.sqrt(sum(k * k for k in n))
        self.vn.append('vn %.4f %.4f %.4f' % tuple(k / size for k in n))
        ids = []
        for k in order:
            self.v.append('v %.6f %.6f %.6f' % tuple(p[k]))
            self.vt.append('vt %.6f %.6f' % tuple(uv[k]))
            ids.append(f'{len(self.v)}/{len(self.v)}/{len(self.vn)}')
        self.f.append('f ' + ' '.join(ids))


def part_obj(a, b, left, row, north=face, south=face, rest=face, under=side):
    """A part facing north-south: x runs along the wall, z through it. The last four say where
    in the texture the north face, the south face, the other flat faces and the underside are."""
    o = Obj()
    run = 0.0
    ends = {}
    for i in range(STRIPS):
        h0, h1 = i / STRIPS, (i + 1) / STRIPS
        g0 = max(0.0, min(1.0, curve(a, b, left + h0) - row))
        g1 = max(0.0, min(1.0, curve(a, b, left + h1) - row))
        if g0 >= 1 - 1e-9 and g1 >= 1 - 1e-9:
            continue
        ends.setdefault('first', (h0, g0))
        ends['last'] = (h1, g1)
        for z, fz in ((0, north), (1, south)):
            o.quad([(h0, g0, z), (h1, g1, z), (h1, 1, z), (h0, 1, z)],
                   [fz(h0, g0), fz(h1, g1), fz(h1, 1), fz(h0, 1)], (0, 0, -1 if z == 0 else 1))
        o.quad([(h0, 1, 0), (h1, 1, 0), (h1, 1, 1), (h0, 1, 1)], [rest(h0, 0), rest(h1, 0), rest(h1, 1), rest(h0, 1)], (0, 1, 0))
        if g0 < 1e-9 and g1 < 1e-9:
            o.quad([(h0, 0, 0), (h1, 0, 0), (h1, 0, 1), (h0, 0, 1)], [rest(h0, 0), rest(h1, 0), rest(h1, 1), rest(h0, 1)], (0, -1, 0))
            continue
        length = math.hypot(h1 - h0, g1 - g0)
        if run + length > 1:
            run = 0.0
        xm, ym = left + (h0 + h1) / 2, row + (g0 + g1) / 2
        o.quad([(h0, g0, 0), (h1, g1, 0), (h1, g1, 1), (h0, g0, 1)],
               [under(0, run), under(0, run + length), under(1, run + length), under(1, run)],
               (-xm / (a * a), -max(ym, 1e-3) / (b * b), 0))
        run += length
    for key, normal in (('first', -1), ('last', 1)):
        h, g = ends[key]
        if (h < 1e-9 or h > 1 - 1e-9) and g < 1 - 1e-9:
            o.quad([(h, g, 0), (h, 1, 0), (h, 1, 1), (h, g, 1)], [rest(0, g), rest(0, 1), rest(1, 1), rest(1, g)], (normal, 0, 0))
    return o


def main():
    plaster = Image.open(os.path.join(TEX, PLASTER + '.png')).convert('RGBA')
    B = plaster.size[0]
    parts = []
    for rows, a, b in ARCHES:
        for ri in range(len(rows) - 1, -1, -1):
            for ci in range(len(rows[ri])):
                if rows[ri][ci] == 'X':
                    parts.append((a, b, ci - len(rows[ri]) / 2.0, len(rows) - 1 - ri))
    for block, (short, under) in VERSIONS.items():
        both = Image.new('RGBA', (2 * B, B))
        both.paste(plaster, (0, 0))
        both.paste(Image.open(os.path.join(TEX, under + '.png')).convert('RGBA').resize((B, B)), (B, 0))
        os.makedirs(os.path.join(TEX, DIR), exist_ok=True)
        both.save(os.path.join(TEX, DIR, short + '.png'))
        states = {}
        for n, (a, b, left, row) in enumerate(parts, 1):
            name = f'{DIR}/{short}_{n}'
            o = part_obj(a, b, left, row)
            write(f'models/block/{name}.obj', f'# Plaster arch, part {n}. Made by tools/arch/gen_plaster_arches.py\n'
                  f'mtllib {short}_{n}.mtl\no part_{n}\n' + '\n'.join(o.v + o.vt + o.vn) + '\nusemtl Material.001\ns 0\n' + '\n'.join(o.f) + '\n')
            write(f'models/block/{name}.mtl', f'newmtl Material.001\nmap_Kd babylonmod:block/{DIR}/{short}\n')
            particle = 'babylonmod:block/' + PLASTER
            write(f'models/block/{name}.json', json.dumps({
                'loader': 'forge:obj', 'flip_v': True, 'parent': 'special-model-loader:builtin/obj', 'particle': particle,
                'model': f'babylonmod:models/block/{name}.obj', 'textures': {'particle': particle}}, indent=2) + '\n')
            states[f'axis=x,part={n}'] = {'model': f'babylonmod:block/{name}'}
            states[f'axis=z,part={n}'] = {'model': f'babylonmod:block/{name}', 'y': 90}
        write(f'blockstates/{block}.json', json.dumps({'variants': states}, indent=2) + '\n')
        write(f'models/item/{block}.json', json.dumps({'parent': f'babylonmod:block/{DIR}/{short}_{len(parts)}'}, indent=2) + '\n')

    # the lined arch: brick in the left half of its texture, plaster in the right
    both = Image.new('RGBA', (2 * B, B))
    both.paste(Image.open(os.path.join(TEX, BRICK + '.png')).convert('RGBA').resize((B, B)), (0, 0))
    both.paste(plaster, (B, 0))
    both.save(os.path.join(TEX, DIR, 'lined.png'))
    states = {}
    for n, (a, b, left, row) in enumerate(parts, 1):
        for way in 'ab':
            name = f'{DIR}/lined_{way}_{n}'
            o = part_obj(a, b, left, row, north=face if way == 'a' else side, south=side if way == 'a' else face, under=face)
            write(f'models/block/{name}.obj', f'# Plaster lined arch, part {n}. Made by tools/arch/gen_plaster_arches.py\n'
                  f'mtllib lined_{way}_{n}.mtl\no part_{n}\n' + '\n'.join(o.v + o.vt + o.vn) + '\nusemtl Material.001\ns 0\n' + '\n'.join(o.f) + '\n')
            write(f'models/block/{name}.mtl', f'newmtl Material.001\nmap_Kd babylonmod:block/{DIR}/lined\n')
            particle = 'babylonmod:block/' + BRICK
            write(f'models/block/{name}.json', json.dumps({
                'loader': 'forge:obj', 'flip_v': True, 'parent': 'special-model-loader:builtin/obj', 'particle': particle,
                'model': f'babylonmod:models/block/{name}.obj', 'textures': {'particle': particle}}, indent=2) + '\n')
            back = 'false' if way == 'a' else 'true'
            states[f'axis=x,back={back},part={n}'] = {'model': f'babylonmod:block/{name}'}
            states[f'axis=z,back={back},part={n}'] = {'model': f'babylonmod:block/{name}', 'y': 90}
    write(f'blockstates/{LINED}.json', json.dumps({'variants': states}, indent=2) + '\n')
    write(f'models/item/{LINED}.json', json.dumps({'parent': f'babylonmod:block/{DIR}/lined_a_{len(parts)}'}, indent=2) + '\n')

    # a picture of the four arches, front on, with the opening dark and the underside's edge marked
    S = 48
    sheet = Image.new('RGB', (S * 14, S * 4), (40, 40, 40))
    px = sheet.load()
    x0 = 0
    for rows, a, b in ARCHES:
        w, hgt = len(rows[0]), len(rows)
        for ri, r in enumerate(rows):
            for ci, ch in enumerate(r):
                if ch != 'X':
                    continue
                for py in range(S):
                    for qx in range(S):
                        x = ci - w / 2.0 + (qx + 0.5) / S
                        y = hgt - ri - (py + 0.5) / S
                        c = curve(a, b, x)
                        if y >= c:
                            t = plaster.getpixel((qx * B // S, py * B // S))[:3]
                            px[x0 + ci * S + qx, (4 - hgt + ri) * S + py] = (150, 90, 60) if y - c < 0.04 else t
        x0 += (w + 1) * S
    sheet.save(os.path.join(ROOT, 'tools', 'arch', 'plaster_arches_preview.png'))
    print(len(parts), 'parts')


if __name__ == '__main__':
    main()
