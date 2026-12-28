"""Bronze furnishings: standing torches and braziers, turned on a lathe from a side profile.

Run from the repo root:  python tools/statues/gen_furnishings.py [name ...]

Uses the atlas painter and the preview renderer of gen_statues.py. Everything here is drawn
in blocks, standing on y = 0 with its axis on x = 0, l = 0. Previews go to tools/statues/preview/.
"""
import json
import math
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from gen_statues import PREVIEW_DIR, box, build, finish, frac, h2, loft, render, vnoise   # noqa: E402

BRONZE = (140, 108, 62)      # aged brass-bronze, browner and duller than the aurochs
SOOT = (58, 46, 34)
SIDES = 8


def lathe(part, profile, n=SIDES, cap0=False, cap1=False, inner=False):
    """Spins a profile of (height, radius) round the axis. inner turns the faces towards the
    axis and upwards, for the hollow of a dish."""
    rings = [[(r * math.cos(2 * math.pi * k / n), y, r * math.sin(2 * math.pi * k / n)) for k in range(n)]
             for y, r in profile]
    centres = [(0.0, y - 5.0, 0.0) if inner else (0.0, y, 0.0) for y, r in profile]
    m = loft(part, rings, cap0, cap1, centres=centres)
    if inner:                    # loft turned them away from a point far below: that is up and inwards
        pass
    return m


# ---------------------------------------------------------------- the standing oil torch

TORCH_OUT = [
    (0.000, 0.270), (0.045, 0.265),                                    # the edge of the foot
    (0.100, 0.135), (0.300, 0.052),                                    # the bell
    (0.335, 0.082), (0.370, 0.045),                                    # collar
    (1.055, 0.042),                                                    # lower stem
    (1.090, 0.070), (1.125, 0.040),                                    # collar
    (1.505, 0.036),                                                    # upper stem
    (1.540, 0.061), (1.575, 0.038),                                    # collar
    (1.820, 0.125), (1.895, 0.248), (1.925, 0.262),                    # under the dish
]
TORCH_IN = [(1.925, 0.262), (1.915, 0.225), (1.875, 0.0)]
TORCH_WICK = [(1.880, 0.026), (2.000, 0.0)]
COLLARS = (0.335, 1.090, 1.540)


def oil_torch():
    return [lathe('torch', TORCH_OUT, cap0=True),
            lathe('rim', TORCH_IN[:2], inner=True),
            lathe('dish', TORCH_IN[1:], inner=True),
            lathe('wick', TORCH_WICK, n=4)]


def paint_torch(part, tag, p, n, dens):
    x, y, l = p
    r = math.hypot(x, l)
    base, k = BRONZE, 0.0
    if part == 'wick':
        base, k = SOOT, 0.25 * (y - 1.9) / 0.1
    elif part == 'rim':
        k += 0.16                             # worn bright
    elif part == 'dish':
        if True:                     # by height, not radius: a facet is flat, so its radius varies
            base = SOOT                       # burnt oil in the hollow
            k += 0.5 * (r / 0.21) ** 2
        else:
            k += 0.16                         # the rim, worn bright
    else:
        for c in COLLARS:                     # each collar: bright on its ridge, dark in the groove either side
            d = y - c
            if abs(d) < 0.012:
                k += 0.20
            elif 0.022 < abs(d) < 0.036:
                k -= 0.22
        if y < 0.055:
            k += 0.12 if y > 0.018 else -0.10          # the foot's edge
        elif y < 0.30:
            for ring, half in ((0.068, 0.005), (0.102, 0.006), (0.150, 0.007)):   # rings cut round the bell
                if abs(y - ring) < half:
                    k -= 0.24
        elif 0.40 < y < 1.04 or 1.16 < y < 1.49:
            for f in (0.42, 0.47, 1.00, 1.18, 1.45):   # pairs of fine lines at the ends of each length
                if abs(y - f) < 0.008:
                    k -= 0.18
        elif y > 1.80:
            if abs(y - 1.840) < 0.006 or abs(y - 1.905) < 0.006:
                k -= 0.2                               # a line round the underside and one under the rim
    return finish(base, k, p, n, dens)


# ---------------------------------------------------------------- the cauldron brazier

BOWL_OUT = [(0.250, 0.0), (0.270, 0.220), (0.350, 0.370), (0.500, 0.440), (0.660, 0.420),
            (0.780, 0.355), (0.840, 0.375), (0.880, 0.410)]
BOWL_RIM = [(0.880, 0.410), (0.880, 0.365), (0.770, 0.330)]
BOWL_BED = [(0.770, 0.330), (0.795, 0.170), (0.805, 0.0)]            # the heap of charcoal
# each leg from where it leaves the bowl down to its paw: out from the axis, height, half
# thickness along the radius, half width across it
LEG = [(0.270, 0.420, 0.045, 0.055), (0.375, 0.270, 0.050, 0.065), (0.340, 0.110, 0.034, 0.040),
       (0.355, 0.050, 0.048, 0.058), (0.372, 0.000, 0.056, 0.066)]
LEG_ANGLES = (90, 210, 330)
HANDLE_Y, HANDLE_R = 0.555, 0.085


def cauldron_leg(deg, stations=None, part='leg'):
    a = math.radians(deg)
    u, w = (math.cos(a), 0.0, math.sin(a)), (-math.sin(a), 0.0, math.cos(a))
    rings, centres = [], []
    for out, y, hr, hw in stations or LEG:
        c = (u[0] * out, y, u[2] * out)
        centres.append(c)
        rings.append([(c[0] + u[0] * i * hr + w[0] * j * hw, y, c[2] + u[2] * i * hr + w[2] * j * hw)
                      for i, j in ((1, 1), (1, -1), (-1, -1), (-1, 1))])
    # the rings run from the top down here, or from the foot up: close whichever end is the foot
    foot_first = (stations or LEG)[0][1] < (stations or LEG)[-1][1]
    return loft(part, rings, cap0=foot_first, cap1=not foot_first, tag=deg, centres=centres)


def ring_handle(side, seg=6, t=0.017):
    """A ring hanging flat against the side of the bowl from a small lug."""
    x = side * 0.468
    rings, centres = [], []
    for k in range(seg + 1):
        a = 2 * math.pi * k / seg
        e = (0.0, math.cos(a), math.sin(a))
        c = (x, HANDLE_Y + HANDLE_R * e[1], HANDLE_R * e[2])
        centres.append(c)
        rings.append([(c[0] + dx * t, c[1] + e[1] * de * t, c[2] + e[2] * de * t)
                      for dx, de in ((0, 1), (1, 0), (0, -1), (-1, 0))])
    return loft('handle', rings, cap0=False, cap1=False, centres=centres)


def cauldron():
    out = [lathe('bowl', BOWL_OUT), lathe('rim', BOWL_RIM, inner=True), lathe('bed', BOWL_BED, inner=True)]
    out += [cauldron_leg(a) for a in LEG_ANGLES]
    for side in (-1, 1):
        out.append(ring_handle(side))
        x0, x1 = sorted((side * 0.40, side * 0.495))
        out.append(box('lug', x0, x1, 0.625, 0.685, -0.032, 0.032, skip=('-x',) if side > 0 else ('+x',)))
    return out


def paint_cauldron(part, tag, p, n, dens):
    x, y, l = p
    base, k = BRONZE, 0.0
    if part == 'bed':
        base = SOOT
        k += 0.35 * (vnoise(x * 40, y * 40, l * 40) - 0.5) + (0.25 if h2(int(x * dens) & 0xFFFF, int(l * dens) & 0xFFFF) > 0.8 else 0.0)
    elif part == 'rim':
        k += 0.16 if n[1] > 0.6 else -0.25              # the lip worn bright, the inside wall blackened
    elif part == 'bowl':
        if y > 0.845:
            k += 0.10                                  # the roll of the rim
        for line in (0.800, 0.705, 0.675, 0.430):      # under the rim, a pair on the shoulder, one low
            if abs(y - line) < 0.007:
                k -= 0.22
        if 0.47 < y < 0.64:                            # a row of bosses round the belly
            a = math.atan2(l, x) / (2 * math.pi) * 16
            d = math.hypot((frac(a) - 0.5) * 0.17, y - 0.555)
            if d < 0.022:
                k += 0.20
            elif d < 0.034:
                k -= 0.20
        if y < 0.30:
            k -= 0.12                                  # the underside, darkened by the fire
    elif part == 'leg':
        if y < 0.055:                                  # the paw: three slits for the toes
            a = math.radians(tag)
            across = -x * math.sin(a) + l * math.cos(a)
            if abs(abs(across) - 0.022) < 0.006 and y < 0.045:
                k -= 0.30
        elif abs(y - 0.078) < 0.008:
            k -= 0.2                                   # the ankle
        elif 0.20 < y < 0.34:
            k += 0.08                                  # the knee, rubbed
    elif part in ('handle', 'lug'):
        k += 0.10
    return finish(base, k, p, n, dens)


# ---------------------------------------------------------------- the tripod brazier

TRI_LEG = [(0.340, 0.000, 0.032, 0.032), (0.300, 0.050, 0.021, 0.021), (0.075, 1.660, 0.021, 0.021)]
TRI_BRACES = (0.420, 1.150)
TRI_BOWL = [(1.620, 0.0), (1.620, 0.100), (1.665, 0.105), (1.705, 0.070),       # the drum the legs meet in
            (1.730, 0.110), (1.790, 0.225), (1.870, 0.278), (1.930, 0.288)]
TRI_RIM = [(1.930, 0.288), (1.930, 0.250), (1.865, 0.220)]
TRI_BED = [(1.865, 0.220), (1.885, 0.110), (1.890, 0.0)]
TRI_DROP = [(1.490, 0.0), (1.560, 0.030), (1.620, 0.030)]                       # the point hanging under the drum


def leg_out(y):
    """How far from the axis a tripod leg is at a height."""
    (r0, y0, _, _), (r1, y1, _, _) = TRI_LEG[1], TRI_LEG[2]
    return r0 + (r1 - r0) * (y - y0) / (y1 - y0)


def bar(part, a, b, t=0.014):
    """A square bar from a to b."""
    d = (b[0] - a[0], 0.0, b[2] - a[2])
    ln = math.hypot(d[0], d[2])
    s = (-d[2] / ln * t, 0.0, d[0] / ln * t)
    rings = [[(c[0] + s[0] * i, c[1] + j * t, c[2] + s[2] * i) for i, j in ((1, 1), (1, -1), (-1, -1), (-1, 1))]
             for c in (a, b)]
    return loft(part, rings, cap0=False, cap1=False, centres=[a, b])


def tripod():
    out = [lathe('tbowl', TRI_BOWL), lathe('rim', TRI_RIM, inner=True), lathe('bed', TRI_BED, inner=True),
           lathe('tbowl', TRI_DROP, n=4)]
    out += [cauldron_leg(a, TRI_LEG, 'tleg') for a in LEG_ANGLES]
    for y in TRI_BRACES:
        pts = [(leg_out(y) * math.cos(math.radians(a)), y, leg_out(y) * math.sin(math.radians(a))) for a in LEG_ANGLES]
        out += [bar('bar', pts[i], pts[(i + 1) % 3]) for i in range(3)]
    return out


def paint_tripod(part, tag, p, n, dens):
    x, y, l = p
    k = 0.0
    if part in ('rim', 'bed'):
        return paint_cauldron(part, tag, p, n, dens)
    if part == 'tleg':
        if y < 0.05:
            k += 0.08                                  # the foot
        for c in TRI_BRACES + (0.085, 1.560):          # a dark band where each brace joins, and at the ends
            if abs(y - c) < 0.012:
                k += 0.16
            elif abs(y - c) < 0.030:
                k -= 0.22
    elif part == 'bar':
        k += 0.05
    elif part == 'tbowl':
        if y > 1.90:
            k += 0.10
        for line in (1.885, 1.790, 1.665):
            if abs(y - line) < 0.007:
                k -= 0.22
        if y < 1.72:
            k -= 0.08
    return finish(BRONZE, k, p, n, dens)


# ---------------------------------------------------------------- the throne and its footstool
# The front is towards +l. Boxes only: the turning of the legs and all the carving is paint.

WOOD = (96, 68, 48)
GILT = (158, 128, 78)       # dull and worn, not bright gold
CLOTH = (104, 50, 42)
SEAT0, SEAT1 = 0.44, 0.56          # the seat frame
BACK1 = 1.62                       # the top of the back panel


def throne():
    b = []
    for sx in (-1, 1):
        x0, x1 = sorted((sx * 0.35, sx * 0.44))
        b.append(box('leg', x0, x1, 0.0, 0.80, 0.27, 0.36, skip=('+y',)))                     # front leg, up to the arm
        b.append(box('leg', x0, x1, 0.0, 1.76, -0.36, -0.27))                                  # back leg and post
        b.append(box('finial', x0 + 0.005, x1 - 0.005, 1.76, 1.87, -0.355, -0.275, top=(0.03, 0.03, 0.03, 0.03)))
        b.append(box('arm', x0 - 0.01, x1 + 0.01, 0.80, 0.87, -0.27, 0.41))
        s0, s1 = sorted((sx * 0.37, sx * 0.42))
        b.append(box('side', s0, s1, SEAT1, 0.80, -0.27, 0.27, skip=('-y', '+y', '-l', '+l')))
    b.append(box('stretcher', -0.35, 0.35, 0.14, 0.20, 0.29, 0.34, skip=('-x', '+x')))
    b.append(box('stretcher', -0.35, 0.35, 0.14, 0.20, -0.34, -0.29, skip=('-x', '+x')))
    b.append(box('seat', -0.447, 0.447, SEAT0, SEAT1, -0.367, 0.377))    # a hair proud of the legs, so the faces do not fight
    b.append(box('cushion', -0.34, 0.34, SEAT1, 0.625, -0.29, 0.34, skip=('-y',), top=(0.015, 0.015, 0.0, 0.015)))
    b.append(box('back', -0.35, 0.35, SEAT1, BACK1, -0.345, -0.295, skip=('-y', '+y', '-x', '+x')))
    b.append(box('rail', -0.35, 0.35, BACK1, 1.71, -0.355, -0.275, skip=('-x', '+x')))
    b.append(box('crest', -0.31, 0.31, 1.71, 1.93, -0.345, -0.285, skip=('-y',), top=(0.25, 0.25, 0.0, 0.0)))
    return b


def footstool(off=0.0):
    """off moves it along l, for a picture of it standing before the throne."""
    b = []
    for sx in (-1, 1):
        for sl in (-1, 1):
            x0, x1 = sorted((sx * 0.22, sx * 0.29))
            l0, l1 = sorted((sl * 0.12, sl * 0.19))
            b.append(box('sleg', x0, x1, 0.0, 0.14, off + l0, off + l1, skip=('+y',), tag=off))
    b.append(box('sframe', -0.31, 0.31, 0.14, 0.22, off - 0.21, off + 0.21, tag=off))
    b.append(box('scushion', -0.27, 0.27, 0.22, 0.275, off - 0.17, off + 0.17, skip=('-y',), top=(0.015, 0.015, 0.015, 0.015), tag=off))
    return b


def carved_band(u, v):
    """A gilt band: a line along each edge and a row of studs between. v runs 0..1 across it."""
    if v < 0.16 or v > 0.84:
        return True
    return abs(frac(u / 0.11) - 0.5) < 0.16 and abs(v - 0.5) < 0.17


def paint_throne(part, tag, p, n, dens):
    x, y, l = p
    if part in ('sleg', 'sframe', 'scushion'):
        l -= tag
    front, rear, side, up = n[2] > 0.5, n[2] < -0.5, abs(n[0]) > 0.5, n[1] > 0.5
    base, k = WOOD, 0.0
    u = l if side else x
    gilt = False
    if part in ('leg', 'sleg'):
        for c in ((0.035, 0.105) if part == 'sleg' else (0.05, 0.38, 0.70, 1.70)):
            if abs(y - c) < 0.013:
                gilt = True                                 # the turned rings
            elif abs(y - c) < 0.028:
                k -= 0.22
    elif part == 'finial':
        gilt = True
    elif part == 'stretcher':
        gilt = abs(u) < 0.035 and not up                    # a bead at the middle
        if 0.035 <= abs(u) < 0.05:
            k -= 0.2
    elif part in ('seat', 'sframe', 'rail'):
        lo, hi = {'seat': (SEAT0, SEAT1), 'sframe': (0.14, 0.22), 'rail': (BACK1, 1.71)}[part]
        if not up and n[1] > -0.5:
            gilt = carved_band(u, (y - lo) / (hi - lo))
            if not gilt:
                k -= 0.18
    elif part in ('cushion', 'scushion'):
        base = CLOTH
        k += 0.10 * (h2(int(x * dens) & 0xFFFF, int(l * dens) & 0xFFFF, int(y * dens) & 0xFFFF) - 0.5)
        edge = 0.31 if part == 'cushion' else 0.245
        if up and (abs(x) > edge or (part == 'scushion' and abs(l) > 0.145) or (part == 'cushion' and l > 0.31)):
            gilt = True                                     # piping
        elif not up:
            k -= 0.12
    elif part == 'arm':
        if front:
            d = math.hypot(abs(x) - 0.395, y - 0.835)
            gilt = 0.011 < d < 0.021 or d < 0.005           # the scroll at the end
        elif up:
            gilt = abs(abs(x) - 0.395) < 0.008 or l > 0.385
        elif side and abs(y - 0.835) < 0.008:
            gilt = True
    elif part == 'side':
        v = (y - SEAT1) / (0.80 - SEAT1)
        if abs(l) > 0.235 or v < 0.10 or v > 0.90:
            gilt = abs(l) > 0.25 or v < 0.05 or v > 0.95
        else:
            k -= 0.10                                       # a plain sunk panel
    elif part == 'back':
        if front:
            a, v = abs(x) / 0.35, (y - 0.625) / (BACK1 - 0.625)
            e = min(1 - a, v * 2.85, (1 - v) * 2.85)        # how far in from the edge, the same on all sides
            if e < 0.07:
                gilt = True
            elif e < 0.17:
                k -= 0.05
            elif e < 0.22:
                gilt = True
            else:
                base = CLOTH
                d = math.hypot(x, y - 1.12)
                if d < 0.035 or 0.125 < d < 0.143:
                    gilt = True                              # the boss and ring of the rosette
                elif d < 0.125:
                    gilt = d > 0.05 and math.cos(8 * math.atan2(y - 1.12, x)) > 0.1
        elif rear:
            if frac((x + 0.35) / 0.14) < 0.07:
                k -= 0.28                                    # the joints between the boards
            if abs(y - 0.72) < 0.03 or abs(y - 1.50) < 0.03:
                k += 0.08                                    # two battens across the back
    elif part == 'crest':
        if front or rear:
            d = math.hypot(x, y - 1.79)
            gilt = y < 1.735 or d < 0.022 or 0.04 < d < 0.055
        else:
            gilt = True                                      # the sloping edges and the cap
    # grit: blotches of grime, a coarse grain, and gilding worn through to the wood in patches
    wear = vnoise(x * 11 + 3, y * 11, l * 11 + 7)
    k += 0.26 * (wear - 0.55) + 0.12 * (h2(int(x * dens) & 0xFFFF, int(y * dens) & 0xFFFF, int(l * dens) & 0xFFFF) - 0.5)
    if gilt and wear < 0.27 and h2(int(x * dens) & 0xFFFF, int(l * dens + y * dens) & 0xFFFF, 5) < 0.75:
        gilt = False
        k -= 0.08
    if gilt:
        base = GILT
    else:
        k += 0.16 * (vnoise(x * 70, y * 9, l * 70) - 0.5) + (0.0 if base != WOOD else -0.06 * (frac(u * 23) < 0.2))   # grain
    return finish(base, k * (1.0 if not gilt else 0.5), p, n, dens)


# ---------------------------------------------------------------- the blocks

ASSETS = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'babylonmod')
MODELS = os.path.join(ASSETS, 'models', 'block', 'decoration')
NOTE = '# generated by tools/statues/gen_furnishings.py\n'
TURNS = (('south', 0), ('west', 90), ('north', 180), ('east', 270))     # the model's front is to the south


def put(rel, text):
    path = os.path.join(ASSETS, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', newline='\n') as f:
        f.write(text)


def obj_model(name, tex, quads):
    """quads: (points in blocks about the block's middle, uvs 0..1 with v up, normal)."""
    lines = [NOTE + f'mtllib {name}.mtl\no {name}\n']
    vs, vts, vns, fs = [], [], [], []
    for pts, uvs, n in quads:
        idx = list(range(len(pts))) + ([2] if len(pts) == 3 else [])     # the loader wants quads
        vi = []
        for o in idx:
            vs.append('v %.4f %.4f %.4f\n' % (pts[o][0] + 0.5, pts[o][1], pts[o][2] + 0.5))
            vts.append('vt %.6f %.6f\n' % uvs[o])
            vi.append(len(vs))
        vns.append('vn %.4f %.4f %.4f\n' % tuple(n))
        fs.append('f ' + ' '.join(f'{a}/{a}/{len(vns)}' for a in vi) + '\n')
    put(f'models/block/decoration/{name}.obj', ''.join(lines + vs + vts + vns + [f'usemtl {name}\ns off\n'] + fs))
    put(f'models/block/decoration/{name}.mtl', NOTE + f'\nnewmtl {name}\nmap_Kd {tex}\n')
    # Special Model Loader reads only a top-level "particle"
    put(f'models/block/decoration/{name}.json', json.dumps({
        'parent': 'special-model-loader:builtin/obj', 'particle': tex, 'loader': 'forge:obj', 'flip_v': True,
        'ambientocclusion': False, 'model': f'babylonmod:models/block/decoration/{name}.obj',
        'textures': {'particle': tex}}, indent=2) + '\n')
    return f'babylonmod:block/decoration/{name}'


def flame_model(name, y, wide, high):
    """Two crossed sheets of the game's own campfire flame, standing at a height."""
    quads = []
    h = wide / 2 * math.sqrt(0.5)
    for dx, dl in ((h, h), (h, -h)):
        pts = [(-dx, y, -dl), (dx, y, dl), (dx, y + high, dl), (-dx, y + high, -dl)]
        uvs = [(0.0, 0.0), (1.0, 0.0), (1.0, 1.0), (0.0, 1.0)]
        n = (-dl * math.sqrt(2) / wide * 2, 0.0, dx * math.sqrt(2) / wide * 2)
        quads.append((pts, uvs, n))
        quads.append((pts[::-1], uvs[::-1], (-n[0], 0.0, -n[2])))         # and its back
    return obj_model(name + '_flame', 'minecraft:block/campfire_fire', quads)


# The fire is a block of its own in the space above (BrazierFlameBlock), so each flame is drawn
# one block lower than it stands. Its kind there: name, height of its foot, width, height.
FLAMES = [('bronze_standing_torch', 1.86, 0.34, 0.40), ('bronze_tripod_brazier', 1.86, 0.46, 0.50),
          ('bronze_cauldron_brazier', 0.76, 0.70, 0.66)]


def flames():
    put('blockstates/brazier_flame.json', json.dumps({'variants': {
        f'kind={k}': {'model': flame_model(n, y - 1.0, w, h)} for k, (n, y, w, h) in enumerate(FLAMES)}}, indent=2) + '\n')


def export(name, meshes, painter, tall, facing=False, icon_view=(140, 18), mid=0.0):
    img, faces = build(meshes, 1.0, 512, painter)
    W, H = img.size
    os.makedirs(os.path.join(ASSETS, 'textures', 'block', 'statues'), exist_ok=True)
    img.save(os.path.join(ASSETS, 'textures', 'block', 'statues', name + '.png'))
    quads = [([(q[0], q[1], q[2] - mid) for q in pts], [(u / W, 1 - v / H) for u, v in uvs], n) for pts, uvs, n in faces]
    model = obj_model(name, 'babylonmod:block/statues/' + name, quads)
    turns = TURNS if facing else (('', 0),)
    if True:
        state = {'variants': {(f'facing={f}' if f else ''): dict({'model': model}, **({'y': y} if y else {}))
                              for f, y in turns}}
    put(f'blockstates/{name}.json', json.dumps(state, indent=2) + '\n')
    put(f'models/item/{name}.json', json.dumps({'parent': 'minecraft:item/generated',
                                                'textures': {'layer0': 'babylonmod:item/' + name}}, indent=2) + '\n')
    # the icon: a three-quarter view, drawn large and shrunk
    key, k = (255, 0, 255), 8
    span = max(tall, 0.95)
    big = render(img, faces, icon_view[0], icon_view[1], 26 / span * k, (32 * k, 32 * k), (0.0, tall / 2, mid), bg=key).convert('RGBA')
    bp = big.load()
    for yy in range(32 * k):
        for xx in range(32 * k):
            if bp[xx, yy][:3] == key:
                bp[xx, yy] = (0, 0, 0, 0)
    icon = big.resize((32, 32), Image.BOX)
    ip = icon.load()
    for yy in range(32):
        for xx in range(32):
            c = ip[xx, yy]
            if c[3] >= 110:
                ip[xx, yy] = c[:3] + (255,)
            else:
                ip[xx, yy] = (0, 0, 0, 0)
    icon.save(os.path.join(ASSETS, 'textures', 'item', name + '.png'))
    print(f'{name}: wrote model, {W}x{H} texture and icon')


# ---------------------------------------------------------------- previews


def sheet(name, meshes, painter, tall, ppb=300, closeups=(), views=((90, 4), (120, 22), (60, 40)), wide=1.1, mid=0.0):
    img, faces = build(meshes, 1.0, 512, painter)
    w, h = int(wide * ppb), int((tall + 0.3) * ppb)
    out = Image.new('RGB', (w * len(views) + 520 * (1 if closeups else 0), h), (214, 214, 214))
    for i, (yaw, pitch) in enumerate(views):
        out.paste(render(img, faces, yaw, pitch, ppb, (w, h), (0.0, tall / 2, mid)), (i * w, 0))
    ch = h // max(1, len(closeups))
    for i, (centre, pitch, zoom) in enumerate(closeups):
        out.paste(render(img, faces, 110, pitch, zoom, (520, ch), centre), (w * len(views), i * ch))
    os.makedirs(PREVIEW_DIR, exist_ok=True)
    out.save(os.path.join(PREVIEW_DIR, name + '.png'))
    img.save(os.path.join(PREVIEW_DIR, name + '_texture.png'))
    print(f'{name}: {sum(len(m.polys) for m in meshes)} faces, texture {img.size[0]}x{img.size[1]}')


def main():
    only = sys.argv[1:]
    flames()
    if not only or 'oil_torch' in only:
        export('bronze_standing_torch', oil_torch(), paint_torch, 2.0)
        sheet('oil_torch', oil_torch(), paint_torch, 2.0,
              closeups=(((0.0, 1.86, 0.0), 30, 760), ((0.0, 0.2, 0.0), 14, 760)))


    if not only or 'cauldron' in only:
        export('bronze_cauldron_brazier', cauldron(), paint_cauldron, 0.9)
        sheet('cauldron', cauldron(), paint_cauldron, 0.9, ppb=420, views=((180, 4), (90, 4), (150, 24), (130, 48)))

    if not only or 'tripod' in only:
        export('bronze_tripod_brazier', tripod(), paint_tripod, 2.0)
        sheet('tripod', tripod(), paint_tripod, 2.0, views=((180, 4), (120, 20), (150, 40)),
              closeups=(((0.0, 1.78, 0.0), 30, 700),))

    if not only or 'throne' in only:
        export('throne', throne(), paint_throne, 1.93, facing=True, icon_view=(40, 18))
        export('throne_footstool', footstool(), paint_throne, 0.3, facing=True, icon_view=(40, 30))
        sheet('throne', throne() + footstool(0.80), paint_throne, 2.0, ppb=260, wide=1.75, mid=0.3,
              views=((0, 4), (90, 4), (180, 4), (40, 20)))


if __name__ == '__main__':
    main()
