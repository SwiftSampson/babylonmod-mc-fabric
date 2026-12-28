"""
Date palm crowns and trunk for the mod's palm trees.

A palm is a column of palm_trunk with four palm_leaves blocks around the empty block above it,
one on each side (PalmFoliagePlacer). Each of those draws a quarter of the crown. The blockstate
uses the unturned model for the block west of the trunk, so here the trunk's axis is at x 1.5,
z 0.5 and the fronds lean out towards -x.

Writes, over the old files so that trees already standing change with them:
  models/block/nature/palmleaves/palm_leaves{,_small,_large}{,_1.._6}.obj and palm_crown.mtl
  textures/block/palm_crown.png and palm_trunk.png
  models/block/nature/palm_trunk.json
and a check picture of whole trees put together from those files, date_palm_check.png.
"""
import math
import os
import random
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from palm_preview import ASSETS, FROND_L, FROND_W, TEX, add, cross, dates, frond, frond_half, mix, noise, norm, render, sub  # noqa: E402

MODELS = os.path.join(ASSETS, 'models', 'block', 'nature')
ATLAS = (128, 64)
REGION = {'young': (0, 0), 'green': (0, 10), 'old': (0, 20), 'dead': (0, 30), 'boot': (66, 0), 'dates': (92, 0), 'stalk': (112, 0)}
BOOT = (20, 38)                       # the collar's side: 0.62 of a block wide, 1.17 high
AXIS = (1.5, 0.5)
SIZES = {'_small': 0.62, '': 1.0, '_large': 1.22}
FRUIT = {1, 3, 5}                     # variants with a bunch of dates
DEAD = {2, 3, 6}                      # variants with dead fronds hanging under the crown
TRUNK_PX = 7


def scales(light, mid, dark, seed, w, h, cell=8):
    """Rows of old leaf bases, each row half a step along from the one below."""
    img = Image.new('RGBA', (w, h))
    px = img.load()
    for y in range(h):
        row = y // cell
        for x in range(w):
            lx = (x + (cell // 2 if row % 2 else 0)) % cell
            ly = y % cell
            d = abs(lx - (cell - 1) / 2) / (cell / 2)
            edge = cell * (1 - 0.75 * d)
            c = dark if ly >= edge else mix(mid, dark, 0.55) if ly >= edge - 1.2 else mix(light, mid, ly / cell)
            k = 0.88 + 0.24 * noise(x, y, seed)
            px[x, y] = tuple(min(255, int(ch * k)) for ch in c) + (255,)
    return img


DARKEN, DULL, RIB = 0.88, 0.18, 0.45


def leaf(dark, mid, rib):
    """
    The live fronds' colours, taken down to sit with the mod's other foliage: sunlight through
    leaves under a shader brightens them a good deal, and the first colours came out neon.
    """
    def tone(c):
        grey = sum(c) / 3
        return tuple(int((ch + (grey - ch) * DULL) * DARKEN) for ch in c)
    return tone(dark), tone(mid), tone(mix(rib, mid, RIB))     # the pale midrib was the brightest part


def textures():
    atlas = Image.new('RGBA', ATLAS, (0, 0, 0, 0))
    parts = {
        'young': frond_half(*leaf((70, 98, 58), (116, 142, 86), (176, 184, 112)), 2),
        'green': frond_half(*leaf((54, 78, 52), (92, 120, 78), (158, 168, 104)), 1),
        'old': frond_half(*leaf((48, 68, 48), (78, 104, 70), (138, 150, 96)), 3),
        'dead': frond_half((112, 86, 52), (158, 128, 80), (186, 160, 108), 4),
        'boot': scales((172, 138, 96), (140, 106, 70), (92, 68, 46), 5, *BOOT),
        'dates': dates(7),
        'stalk': Image.new('RGBA', (4, 4), (214, 150, 52, 255)),
    }
    for key, img in parts.items():
        atlas.paste(img, REGION[key])
    atlas.save(os.path.join(TEX, 'palm_crown.png'))
    scales((146, 124, 98), (122, 100, 78), (88, 70, 54), 6, 32, 32).convert('RGB').save(os.path.join(TEX, 'palm_trunk.png'))
    return atlas


def quarter(scale, variant, seed):
    """A quarter of a crown: the fronds that lean out to the west of the trunk, and that side of the collar."""
    rnd = random.Random(seed)
    faces = []                                      # (points, texture pixels, part of the picture)
    cx, cz = AXIS
    k = min(1.0, 0.55 + 0.45 * scale)               # the collar shrinks less than the fronds do
    hw, y0, y1 = 0.31 * k, -0.55 * k, 0.62 * k
    bw, bh = BOOT
    faces.append(([(cx - hw, y0, cz + hw), (cx - hw, y0, cz - hw), (cx - hw, y1, cz - hw), (cx - hw, y1, cz + hw)],
                  [(0, bh), (bw, bh), (bw, 0), (0, 0)], 'boot'))
    for y in (y0, y1):
        faces.append(([(cx, y, cz), (cx - hw, y, cz - hw), (cx - hw, y, cz + hw)], [(bw / 2, 10), (0, 0), (bw, 0)], 'boot'))
    tiers = [  # texture, fronds in this quarter, height, rise, droop, length
        ('young', 2 if variant % 2 == 0 else 1, 0.70, 68, 30, 2.35),
        ('green', 2, 0.62, 42, 42, 3.0),
        ('green', 2, 0.52, 18, 46, 3.2),
        ('old', 2, 0.42, -8, 44, 3.0),
    ]
    if variant in DEAD:
        tiers.append(('dead', 2, 0.20, -52, 30, 1.9))
    for n, (tex, count, y, rise, droop, length) in enumerate(tiers):
        shift = rnd.uniform(-0.2, 0.2)
        for i in range(count):
            az = 135 + 90 * (i + 0.5 + shift) / count + rnd.uniform(-8, 8)
            ca, sa = math.cos(math.radians(az)), math.sin(math.radians(az))
            start = (cx + 0.16 * k * ca, (y + rnd.uniform(-0.04, 0.04)) * k, cz + 0.16 * k * sa)
            part = []
            frond(part, tex, start, az, rise + rnd.uniform(-7, 7), droop + rnd.uniform(-6, 6),
                  length * scale * rnd.uniform(0.92, 1.06), half=0.43 * (0.4 + 0.6 * scale))
            faces += part
    if variant in FRUIT:
        az = 180 + rnd.uniform(-28, 28)
        ca, sa = math.cos(math.radians(az)), math.sin(math.radians(az))
        r, top, w, drop = 0.80 * k, 0.42 * k, 0.36 * k, 1.15 * k
        a, b = (cx + 0.3 * k * ca, 0.50 * k, cz + 0.3 * k * sa), (cx + r * ca, top, cz + r * sa)
        faces.append(([a, b, add(b, (0, 0.07, 0)), add(a, (0, 0.07, 0))], [(0.5, 0.5), (3.5, 0.5), (3.5, 3.5), (0.5, 3.5)], 'stalk'))
        for dx, dz in ((ca, sa), (-sa, ca)):
            faces.append(([(b[0] - dx * w, top - drop, b[2] - dz * w), (b[0] + dx * w, top - drop, b[2] + dz * w),
                           (b[0] + dx * w, top + 0.05, b[2] + dz * w), (b[0] - dx * w, top + 0.05, b[2] - dz * w)],
                          [(0, 26), (16, 26), (16, 0), (0, 0)], 'dates'))
    return faces


def write_obj(name, faces):
    """Every face twice, once each way round, so it shows from both sides."""
    out = ['# Written by tools/tree/gen_date_palm.py', 'mtllib palm_crown.mtl', 'o crown', 'usemtl crown']
    nv = 0
    body = []
    for pts, uvs, key in faces:
        ox, oy = REGION[key]
        n = norm(cross(sub(pts[1], pts[0]), sub(pts[2], pts[0])))
        for p in pts:
            out.append('v %.5f %.5f %.5f' % p)
        for u, v in uvs:
            out.append('vt %.6f %.6f' % ((ox + u) / ATLAS[0], 1 - (oy + v) / ATLAS[1]))
        idx = list(range(nv + 1, nv + len(pts) + 1))
        body.append(('vn %.5f %.5f %.5f' % n, idx))
        body.append(('vn %.5f %.5f %.5f' % (-n[0], -n[1], -n[2]), idx[::-1]))
        nv += len(pts)
    for i, (vn, idx) in enumerate(body):
        out.append(vn)
        out.append('f ' + ' '.join('%d/%d/%d' % (j, j, i + 1) for j in idx))
    with open(os.path.join(MODELS, 'palmleaves', name + '.obj'), 'w', newline='\n') as f:
        f.write('\n'.join(out) + '\n')


def trunk_model():
    a, b = 8 - TRUNK_PX / 2, 8 + TRUNK_PX / 2
    side = '{ "uv": [0, 0, 8, 16], "texture": "#0" }'
    end = '{ "uv": [0, 0, 8, 8], "texture": "#0" }'
    text = ('{\n  "textures": {\n    "0": "babylonmod:block/palm_trunk",\n    "particle": "babylonmod:block/palm_trunk"\n  },\n'
            '  "render_type": "translucent",\n  "elements": [\n    {\n'
            '      "from": [%s, 0, %s],\n      "to": [%s, 16, %s],\n      "faces": {\n' % (a, a, b, b)
            + ''.join('        "%s": %s,\n' % (d, side) for d in ('north', 'east', 'south', 'west'))
            + '        "up": %s,\n        "down": %s\n      }\n    }\n  ]\n}\n' % (end, end))
    with open(os.path.join(MODELS, 'palm_trunk.json'), 'w', newline='\n') as f:
        f.write(text)


# ---------------------------------------------------------------- check picture, from the written files

def read_obj(name, atlas):
    v, vt, faces = [], [], []
    for line in open(os.path.join(MODELS, 'palmleaves', name + '.obj')):
        t = line.split()
        if not t:
            continue
        if t[0] == 'v':
            v.append(tuple(map(float, t[1:4])))
        elif t[0] == 'vt':
            vt.append((float(t[1]) * ATLAS[0], (1 - float(t[2])) * ATLAS[1]))
        elif t[0] == 'f':
            idx = [p.split('/') for p in t[1:]]
            faces.append(([v[int(i[0]) - 1] for i in idx], [vt[int(i[1]) - 1] for i in idx], atlas))
    return faces


def turned(p, quarter_turns, block):
    """As the blockstate turns a model: clockwise seen from above, about the middle of its block."""
    x, z = p[0] - 0.5, p[2] - 0.5
    for _ in range(quarter_turns):
        x, z = -z, x
    return (x + 0.5 + block[0], p[1], z + 0.5 + block[1])


def tree(atlas, trunk_tex, size, seed, height=5):
    rnd = random.Random(seed)
    faces = []
    for block, turns in (((-1, 0), 0), ((0, -1), 1), ((1, 0), 2), ((0, 1), 3)):      # west, north, east, south
        v = rnd.randrange(7)
        for pts, uvs, tex in read_obj('palm_leaves' + size + ('_%d' % v if v else ''), atlas):
            faces.append(([turned(p, turns, block) for p in pts], uvs, tex))
    h = TRUNK_PX / 32
    for (ax, az), (bx, bz) in (((-h, -h), (h, -h)), ((h, -h), (h, h)), ((h, h), (-h, h)), ((-h, h), (-h, -h))):
        for y in range(-height, 0):
            faces.append(([(0.5 + ax, y, 0.5 + az), (0.5 + bx, y, 0.5 + bz), (0.5 + bx, y + 1, 0.5 + bz), (0.5 + ax, y + 1, 0.5 + az)],
                          [(0, 32), (16, 32), (16, 0), (0, 0)], trunk_tex))
    return faces


def main():
    atlas = textures()
    with open(os.path.join(MODELS, 'palmleaves', 'palm_crown.mtl'), 'w', newline='\n') as f:
        f.write('# Written by tools/tree/gen_date_palm.py\nnewmtl crown\nmap_Kd babylonmod:block/palm_crown\n')
    count = 0
    for s, (suffix, scale) in enumerate(SIZES.items()):
        for variant in range(7):
            faces = quarter(scale, variant, 1000 * s + 17 * variant + 5)
            write_obj('palm_leaves' + suffix + ('_%d' % variant if variant else ''), faces)
            count = max(count, len(faces))
    trunk_model()
    trunk_tex = Image.open(os.path.join(TEX, 'palm_trunk.png')).convert('RGBA')
    cell = (560, 560)
    sheet = Image.new('RGB', (cell[0] * 3, cell[1] * 2), (245, 245, 245))
    for col, (size, seed) in enumerate((('_small', 3), ('', 8), ('_large', 21))):
        faces = tree(atlas, trunk_tex, size, seed)
        for row, (yaw, pitch, cy) in enumerate(((28, 10, -0.9), (28, 52, -0.4))):
            sheet.paste(render(faces, yaw, pitch, 62, (cell[0] - 4, cell[1] - 4), (0.5, cy, 0.5)), (col * cell[0] + 2, row * cell[1] + 2))
    sheet.save(os.path.join(HERE, 'date_palm_check.png'))
    print('21 crown quarters, at most', count, 'faces each')


if __name__ == '__main__':
    main()
