"""Bronze statues: the aurochs, small and large.

Run from the repo root:  python tools/statues/gen_statues.py

It writes each statue's model, texture and item icon into the mod, and draws preview
pictures into tools/statues/preview/.

In the game a statue is one block. With facing=south the head is at the north end of the
placed block and the body runs south over the blocks beyond, so it faces whoever placed it.

The figure is built in "animal units": X = across the animal, Y = up, L = along it with the
nose near L=0. The aurochs is 1 unit high at the withers. A size is that design times a
scale in blocks, with its own texture painted at the same texels per block, so the large
statue is the same design with more texels rather than a stretched small one.

Geometry helpers come from tools/lamassu/gen_lamassu.py.
"""
import json
import math
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'lamassu'))
from gen_lamassu import (add, bary, box, centroid, cross, dot, ellipsoid, frac, h2,  # noqa: E402
                         layout, length, loft, mul, newell, norm, ring_l, ring_y, sub,
                         superellipse, tube)

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
BLOCK_TEX = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod', 'textures', 'block')
PREVIEW_DIR = os.path.join(HERE, 'preview')
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod')
MODEL_DIR = os.path.join(ASSETS, 'models', 'block', 'decoration')
TEX_DIR = os.path.join(BLOCK_TEX, 'statues')

PX = 64          # texels per block on the body
FINE_K = 2       # the head, horns and ears get this many times more
FINE_PARTS = {'head', 'horn', 'ear', 'eye'}
ATLAS_W = 512
PLATE = 0.05     # thickness of the bronze plate under the feet
PLATE_L0 = 0.02   # where the plate starts

# ---------------------------------------------------------------- geometry


def ring_dir(l, y, ang, hh, hw, n=10, e=2.4):
    """Ring across a limb that runs in the L-Y plane. ang is the direction of the limb
    (degrees, 0 = along +L); the ring's own up is at right angles to it."""
    a = math.radians(ang)
    nl, ny = -math.sin(a), math.cos(a)
    return [(hw * u, y + hh * v * ny, l + hh * v * nl) for u, v in superellipse(n, e, math.pi / n)]


def top_of(l, y, ang, hh):
    a = math.radians(ang)
    return (0.0, y + hh * math.cos(a), l - hh * math.sin(a))


def refine(spec):
    """Doubles the rings of a table of numbers with a smooth curve through them."""
    out = []
    for i in range(len(spec) - 1):
        p0, p1, p2, p3 = spec[max(i - 1, 0)], spec[i], spec[i + 1], spec[min(i + 2, len(spec) - 1)]
        out.append(p1)
        out.append(tuple((-p0[k] + 9 * p1[k] + 9 * p2[k] - p3[k]) / 16 for k in range(len(p1))))
    return out + [spec[-1]]


LEG_K = 1.35
FRONT_LEG = [(0.00, -0.012, .050, .062), (0.06, -0.006, .047, .056), (0.10, 0.0, .036, .040),
             (0.24, 0.0, .031, .035), (0.31, -0.012, .050, .058), (0.38, 0.0, .043, .050),
             (0.53, 0.012, .062, .085), (0.68, 0.03, .078, .125)]
HIND_LEG = [(0.00, -0.012, .050, .062), (0.06, -0.006, .047, .056), (0.10, 0.0, .036, .040),
            (0.26, 0.03, .031, .038), (0.345, 0.080, .044, .066), (0.42, 0.05, .050, .074),
            (0.55, -0.01, .070, .110), (0.72, -0.06, .088, .165)]


def leg(cx, cl, spec, stride):
    """stride: how far along L the hoof stands from under the joint with the body."""
    top = spec[-1][0]
    rings = [ring_y(PLATE + y, cl + dl + stride * (1 - y / top), hl * LEG_K, hw * LEG_K, n=8, cx=cx)
             for y, dl, hw, hl in spec]
    return loft('leg', rings, cap1=False, tag=cx)


NECK = [(0.62, 0.74, -30, 0.29, 0.200), (0.48, 0.86, -42, 0.24, 0.170),
        (0.37, 0.97, -46, 0.19, 0.140), (0.29, 1.045, -48, 0.15, 0.120)]
# The head is a loft down its own axis, from the poll to the nose. Each ring: distance down
# the axis, height above it (the forehead side), depth below it (the jaw side), half width,
# how much wider the forehead side is than the jaw side, and how square the ring is.
HEAD_O = (0.335, 1.100)
HEAD_A = (-math.cos(math.radians(55)), -math.sin(math.radians(55)))   # towards the muzzle
HEAD_N = (HEAD_A[1], -HEAD_A[0])                                      # up the face
HEAD = [(0.000, .070, .100, .100, .10, 2.5), (0.040, .115, .135, .128, .12, 2.5),
        (0.100, .120, .140, .130, .15, 2.5), (0.170, .105, .130, .108, .10, 2.5),
        (0.235, .086, .100, .086, .00, 2.6), (0.290, .078, .086, .081, -.03, 2.7),
        (0.335, .071, .075, .078, -.05, 2.8), (0.368, .062, .064, .071, -.05, 2.8),
        (0.386, .038, .038, .046, .00, 2.6)]
MUZZLE_D = 0.30    # where the golden muzzle begins


def hp(d, s, x):
    """A point given in the head's own terms: down the axis, up the face, across."""
    return (x, HEAD_O[1] + HEAD_A[1] * d + HEAD_N[1] * s, HEAD_O[0] + HEAD_A[0] * d + HEAD_N[0] * s)


def ring_head(d, hu, hd, hw, tw, e, n=16):
    return [hp(d, (hu if v > 0 else hd) * v, hw * (1 + tw * v) * u) for u, v in superellipse(n, e, math.pi / n)]


# The lock of curls from below the ear down the cheek to the throat, painted on: points down
# the axis and up the face, with the half width of the lock at each.
JAW = [(0.030, -0.015, .028), (0.070, -0.055, .036), (0.115, -0.085, .036),
       (0.165, -0.095, .032), (0.210, -0.088, .024), (0.250, -0.072, .008)]


def jaw_lock(d, s):
    """Where (d, s) lies on the lock: distance along it, signed offset, half width there."""
    best, t0 = None, 0.0
    for (d0, s0, r0), (d1, s1, r1) in zip(JAW, JAW[1:]):
        ex, ey = d1 - d0, s1 - s0
        ln = math.hypot(ex, ey)
        f = max(0.0, min(1.0, ((d - d0) * ex + (s - s0) * ey) / (ln * ln)))
        off = math.hypot(d - d0 - ex * f, s - s0 - ey * f)
        if best is None or off < abs(best[1]):
            sign = 1 if (d - d0) * ey - (s - s0) * ex > 0 else -1
            best = (t0 + f * ln, sign * off, r0 + (r1 - r0) * f)
        t0 += ln
    return best


EYE = (0.110, 0.035, 0.108)       # down the axis, up the face, out to the side
NOSTRIL = (0.376, 0.020, 0.064)   # painted on the front corners of the muzzle
NECK_O = (NECK[-1][0], NECK[-1][1])
_nl = math.hypot(NECK[0][0] - NECK[-1][0], NECK[0][1] - NECK[-1][1])
NECK_A = ((NECK[0][0] - NECK[-1][0]) / _nl, (NECK[0][1] - NECK[-1][1]) / _nl)             # towards the shoulder
BODY = [(0.40, 0.66, .17, .13), (0.47, 0.67, .28, .215), (0.58, 0.685, .345, .262),
        (0.72, 0.695, .33, .265), (0.90, 0.705, .265, .232), (1.06, 0.725, .228, .212),
        (1.22, 0.725, .25, .245), (1.36, 0.715, .255, .250), (1.48, 0.69, .215, .185),
        (1.55, 0.68, .13, .10)]
FRONT_L, HIND_L = 0.60, 1.36
HORN_BASE = (0.09, 1.135, 0.275)


def aurochs(plate_len, l0=PLATE_L0):
    ms = [box('plate', -0.36, 0.36, 0.0, PLATE, l0, l0 + plate_len)]
    ms.append(loft('body', [ring_l(l, cy, hh, hw, n=12, e=2.3) for l, cy, hh, hw in refine(BODY)]))
    ms.append(loft('neck', [ring_dir(l, y, a, hh, hw) for l, y, a, hh, hw in refine(NECK)], cap0=False, cap1=False))
    ms.append(loft('head', [ring_head(*r) for r in refine(HEAD)]))
    for side in (-1, 1):
        ms.append(ellipsoid('eye', hp(EYE[0], EYE[1], side * EYE[2]), (0.026, 0.032, 0.032), seg=10, rings=6))
    ms.append(ellipsoid('head', hp(0.300, -0.074, 0.0), (0.052, 0.024, 0.042), seg=8, rings=3, tag='chin'))
    # the ridge of curls down the crest of the neck and along the back, half sunk in
    ridge = [hp(0.0, 0.06, 0.0)]
    ridge += [top_of(l, y, a, hh * 0.87) for l, y, a, hh, hw in reversed(refine(NECK)[2:])]
    back = [(0.0, cy + hh * 0.87, l) for l, cy, hh, hw in refine(BODY)[6:14]]
    rad = [0.036] + [0.052] * (len(ridge) - 1) + [0.050 - 0.043 * i / (len(back) - 1) for i in range(len(back))]
    ridge += back
    ms.append(tube('mane', ridge, rad, n=6))
    for side in (-1, 1):
        bx, by, bl = HORN_BASE
        # out to the side, then forward, turning up only near the tip
        horn = [(0, 0, 0), (0.08, 0.02, -0.02), (0.15, 0.04, -0.08), (0.185, 0.07, -0.17),
                (0.185, 0.14, -0.25), (0.16, 0.24, -0.29), (0.135, 0.32, -0.30)]
        m = tube('horn', [(side * (bx + x), by + y, bl + l) for x, y, l in horn],
                 [.046, .044, .038, .031, .023, .014, .005], n=6)
        m.tag = (side * bx, by, bl)
        ms.append(m)
        ms.append(ellipsoid('ear', (side * 0.168, 1.10, 0.335), (0.062, 0.030, 0.042), seg=6, rings=3))
    # walking: the left front and right hind are forward
    ms.append(leg(-0.13, FRONT_L, FRONT_LEG, -0.20))
    ms.append(leg(0.13, FRONT_L, FRONT_LEG, 0.10))
    ms.append(leg(-0.13, HIND_L, HIND_LEG, 0.16))
    ms.append(leg(0.13, HIND_L, HIND_LEG, -0.18))
    e = BODY[-1][0]
    tail = [(0, 0.88, e - 0.02), (0, 0.84, e + 0.04), (0, 0.66, e + 0.075), (0, 0.42, e + 0.07),
            (0, 0.27, e + 0.06), (0, 0.17, e + 0.055), (0, 0.10, e + 0.05)]
    ms.append(tube('tail', tail, [.030, .026, .022, .020, .038, .040, .012], n=5))
    return ms


# ---------------------------------------------------------------- painting

COPPER = (186, 120, 74)
GOLDEN = (200, 144, 78)     # the muzzle and horns: a little golder, not gold
EYE_BLUE = (130, 128, 144)   # a faint wash of blue over the bronze
PLATE_C = (120, 82, 54)
HOOF = (148, 98, 60)


def vnoise(x, y, z):
    """Smooth noise in 0..1."""
    xi, yi, zi = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = x - xi, y - yi, z - zi
    fx, fy, fz = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy), fz * fz * (3 - 2 * fz)
    out = 0.0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (fx if dx else 1 - fx) * (fy if dy else 1 - fy) * (fz if dz else 1 - fz)
                out += w * h2((xi + dx) & 0xFFFF, (yi + dy) & 0xFFFF, (zi + dz) & 0xFFFF)
    return out


def one_curl(cu, cv, r, dens):
    """One curl of radius r around its centre; returns a shade from about -0.3 to 0.2."""
    d = math.hypot(cu, cv) / r
    if d > 0.88:
        return -0.30
    if 2 * r * dens < 9:          # too few texels for a spiral: a ring with a dark eye
        return -0.16 if d < 0.30 else 0.15
    if d < 0.22:
        return 0.20
    arm = math.sin(d * 9.0 - math.atan2(cv, cu))
    return 0.16 if arm > 0.15 else (-0.22 if arm < -0.45 else 0.0)


def curl(u, v, sp, dens):
    """Rows of curls, every other row shifted half a curl."""
    row = math.floor(v / sp)
    uu = u / sp + (0.5 if row % 2 else 0.0)
    return one_curl((frac(uu) - 0.5) * sp, (frac(v / sp) - 0.5) * sp, sp / 2, dens)


def paint(part, tag, p, n, dens):
    x, y, l = p
    base, k = COPPER, 0.0
    side = abs(n[0]) > 0.35
    if part == 'plate':
        base = PLATE_C
        if n[1] > 0.5 and abs(x) > 0.335:
            k += 0.14
    elif part == 'horn':
        base = GOLDEN
        d = length(sub(p, tag))
        if d < 0.11 and frac(d / 0.028) < 0.3:
            k -= 0.22
    elif part == 'mane':
        k += curl(l - y * 0.7, x + 0.045, 0.09, dens)
    elif part == 'tail':
        if y < 0.30:
            k += -0.2 if math.sin(math.atan2(x, l - BODY[-1][0] - 0.06) * 5) > 0.45 else 0.06
    elif part == 'leg':
        if y < PLATE + 0.06:
            base = HOOF
            if abs(x - tag) < 0.007 and n[2] < -0.2:
                k -= 0.3
        elif abs(y - PLATE - 0.065) < 0.008:
            k -= 0.2
    elif part in ('head', 'eye'):
        rl, ry = l - HEAD_O[0], y - HEAD_O[1]
        d = rl * HEAD_A[0] + ry * HEAD_A[1]                # down the face from the poll
        s = rl * HEAD_N[0] + ry * HEAD_N[1]                # up the face
        g = max(0.0, min(1.0, (d - MUZZLE_D) / 0.04))
        base = tuple(int(a + (b - a) * g) for a, b in zip(COPPER, GOLDEN))
        if part == 'eye':
            base = EYE_BLUE                                # a plain bead, no pupil
        else:
            facing = n[2] * HEAD_N[0] + n[1] * HEAD_N[1]
            if tag is None and facing > 0.55 and d < 0.15:
                # the forelock: rows of three, two and one curl, narrowing to a point
                sp = 0.05
                row = math.floor(d / sp)
                uu = x / sp + (0.0 if row % 2 else 0.5)
                cx = (math.floor(uu) + 0.5) * sp - (0.0 if row % 2 else 0.5 * sp)
                if abs(cx) <= 0.085 * (1 - (row + 0.5) * sp / 0.15):
                    k += one_curl((frac(uu) - 0.5) * sp, (frac(d / sp) - 0.5) * sp, sp / 2, dens)
            if tag is None and abs(x) > 0.04 and facing < 0.55:
                t, off, r = jaw_lock(d, s)
                if abs(off) < r:
                    k += -0.28 if abs(off) > r - 0.005 else curl(t, off + 0.024, 0.048, dens)
            if side and math.hypot(d - EYE[0], s - EYE[1]) < 0.040:
                k -= 0.10                                  # a soft socket round the eye
            if d > 0.31 and abs(s + 0.042) < 0.0045:
                k -= 0.26                                  # mouth, round the muzzle only
            if tag is None and d > 0.35:
                nd = min(length(sub(p, hp(NOSTRIL[0], NOSTRIL[1], sx * NOSTRIL[2]))) for sx in (-1, 1))
                if nd < 0.021:
                    k -= 0.45                              # nostrils
                elif nd < 0.029:
                    k += 0.08
                elif abs(x) < 0.006 and s < NOSTRIL[1] and s > -0.040:
                    k -= 0.2                               # the split of the lip
    elif part in ('neck', 'body'):
        q = (l - NECK_O[0]) * NECK_A[0] + (y - NECK_O[1]) * NECK_A[1]   # along the neck, 0 at the head
        if part == 'neck' and side:
            # the jaw lock runs on over the neck where the neck covers the cheek
            rl, ry = l - HEAD_O[0], y - HEAD_O[1]
            t, off, r = jaw_lock(rl * HEAD_A[0] + ry * HEAD_A[1], rl * HEAD_N[0] + ry * HEAD_N[1])
            if abs(off) < r:
                k += -0.28 if abs(off) > r - 0.005 else curl(t, off + 0.024, 0.048, dens)
            elif q >= 0.035:
                f = frac(q / 0.07)
                k += -0.20 if f < 0.17 else (0.10 if f < 0.34 else 0.0)
        if n[2] < -0.25 and abs(x) < 0.08 and y < 1.0:
            k += -0.26 if abs(x) > 0.065 else one_curl(frac(x / 0.065) * 0.065 - 0.0325, frac(y / 0.065) * 0.065 - 0.0325, 0.0325, dens)   # strip down the chest
        if part == 'body' and side:
            for cl, cy, r, lo, hi in ((0.52, 0.62, 0.30, 0.64, 9), (1.40, 0.66, 0.28, -9, 1.30)):
                d = math.hypot(l - cl, y - cy)
                if lo < l < hi and abs(d - r) < 0.011:
                    a = math.atan2(y - cy, l - cl)
                    k += 0.26 if frac(a * r / 0.06) < 0.3 else -0.24   # seam and rivets
        if part == 'body' and side and 0.84 < l < 1.14 and 0.52 < y < 0.86 and frac(l / 0.05) < 0.25:
            k -= 0.07                                  # ribs
    return finish(base, k, p, n, dens)


def finish(base, k, p, n, dens):
    x, y, l = p
    # hammered metal: a texel grain and a slower mottle
    g = h2(int(math.floor(x * dens)) & 0xFFFF, int(math.floor(y * dens)) & 0xFFFF, int(math.floor(l * dens)) & 0xFFFF)
    k += (g - 0.5) * 0.08 + (vnoise(x * 14, y * 14, l * 14) - 0.5) * 0.24
    # form baked in: lit from above, with a soft sheen on the upper flanks
    k += 0.11 * n[1] - (0.10 if n[1] < -0.4 else 0.0) + 0.10 * math.exp(-((n[1] - 0.6) / 0.22) ** 2)
    return tuple(max(0, min(255, int(c * (1 + k)))) for c in base)


PEDESTAL = Image.open(os.path.join(BLOCK_TEX, 'limestone_bricks.png')).convert('RGB')


def paint_pedestal(p, n, scale):
    axis = max(range(3), key=lambda i: abs(n[i]))
    u, v = [(p[2], p[1]), (p[0], p[2]), (p[0], p[1])][axis]
    w = PEDESTAL.size[0]
    return PEDESTAL.getpixel((int(math.floor(u * scale * w)) % w, (-int(math.floor(v * scale * w)) - 1) % w))


# ---------------------------------------------------------------- atlas


def build(meshes, scale, atlas_w=ATLAS_W, painter=None):
    painter = painter or paint
    """Paints the atlas. Returns (image, faces) with faces = (points in blocks, uvs, normal)."""
    faces = []
    for m in meshes:
        dens = 32 * scale if m.part == 'pedestal' else PX * scale * (FINE_K if m.part in FINE_PARTS else 1)
        for poly, _ in m.polys:
            faces.append((m.part, m.tag, poly, newell(poly), dens))
    pad = 2
    rects = []
    for i, (part, tag, poly, nrm, dens) in enumerate(faces):
        p2 = layout(poly, nrm, dens)
        minx, maxy = min(p[0] for p in p2), max(p[1] for p in p2)
        w = max(1, math.ceil(max(p[0] for p in p2) - minx - 1e-6))
        h = max(1, math.ceil(maxy - min(p[1] for p in p2) - 1e-6))
        rects.append((i, w, h, [(p[0] - minx, maxy - p[1]) for p in p2]))
    x = y = shelf = 0
    pos = {}
    for i, w, h, loc in sorted(rects, key=lambda r: (-r[2], -r[1])):
        if x + w + 2 * pad > atlas_w:
            x, y, shelf = 0, y + shelf, 0
        pos[i] = (x + pad, y + pad)
        x += w + 2 * pad
        shelf = max(shelf, h + 2 * pad)
    H = 64
    while H < y + shelf:
        H *= 2
    img = Image.new('RGBA', (atlas_w, H), (0, 0, 0, 0))
    px = img.load()
    out = []
    for i, w, h, loc in rects:
        part, tag, poly, nrm, dens = faces[i]
        x0, y0 = pos[i]
        tris = [(0, 1, 2)] + ([(0, 2, 3)] if len(poly) == 4 else [])
        for j in range(-pad, h + pad):
            for k in range(-pad, w + pad):
                best = None
                for t in tris:
                    b = bary((k + 0.5, j + 0.5), loc[t[0]], loc[t[1]], loc[t[2]])
                    if b is not None and (best is None or min(b) > best[0]):
                        best = (min(b), t, b)
                if best is None:
                    continue
                _, t, b = best
                if best[0] < -0.5:
                    b = tuple(max(0.0, c) for c in b)
                    b = tuple(c / (sum(b) or 1) for c in b)
                p = add(add(mul(poly[t[0]], b[0]), mul(poly[t[1]], b[1])), mul(poly[t[2]], b[2]))
                c = paint_pedestal(p, nrm, scale) if part == 'pedestal' else painter(part, tag, p, nrm, dens / scale)
                if 0 <= x0 + k < atlas_w and 0 <= y0 + j < H:
                    px[x0 + k, y0 + j] = c + (255,)
        out.append(([mul(c, scale) for c in poly], [(x0 + u, y0 + v) for u, v in loc], nrm))
    return img, out


# ---------------------------------------------------------------- preview


def render(img, faces, yaw, pitch, ppb, size, centre, bg=(214, 214, 214)):
    """Flat picture with no perspective, shaded the way the game shades block faces."""
    W, Hh = size
    tex = img.load()
    cy_, sy_ = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def proj(p):
        x, y, l = sub(p, centre)
        xr, zr = x * cy_ - l * sy_, x * sy_ + l * cy_
        return (W / 2 + xr * ppb, Hh / 2 - (y * cp - zr * sp) * ppb, y * sp + zr * cp)

    out = Image.new('RGB', size, bg)
    opx = out.load()
    zbuf = [[-1e9] * W for _ in range(Hh)]
    for pts, uvs, n in faces:
        shade = 0.6 * n[0] ** 2 + 0.8 * n[2] ** 2 + (1.0 if n[1] > 0 else 0.5) * n[1] ** 2
        s = [proj(p) for p in pts]
        for a, b, c in [(0, 1, 2)] + ([(0, 2, 3)] if len(pts) == 4 else []):
            A, B, C = s[a], s[b], s[c]
            for yy in range(max(0, int(min(A[1], B[1], C[1]))), min(Hh - 1, int(max(A[1], B[1], C[1])) + 1) + 1):
                for xx in range(max(0, int(min(A[0], B[0], C[0]))), min(W - 1, int(max(A[0], B[0], C[0])) + 1) + 1):
                    w = bary((xx + 0.5, yy + 0.5), A, B, C)
                    if w is None or min(w) < -1e-6:
                        continue
                    z = w[0] * A[2] + w[1] * B[2] + w[2] * C[2]
                    if z <= zbuf[yy][xx]:
                        continue
                    zbuf[yy][xx] = z
                    u = w[0] * uvs[a][0] + w[1] * uvs[b][0] + w[2] * uvs[c][0]
                    v = w[0] * uvs[a][1] + w[1] * uvs[b][1] + w[2] * uvs[c][1]
                    t = tex[min(img.size[0] - 1, max(0, int(u))), min(img.size[1] - 1, max(0, int(v)))]
                    opx[xx, yy] = tuple(int(ch * shade) for ch in t[:3])
    return out


def plate_start(figure, scale, length_blocks):
    """Where the plate starts, so the animal stands in the middle of a plate of that length.
    A figure may say how long a plate it was drawn for (span) and where that begins (first)."""
    return getattr(figure, 'first', PLATE_L0) - (length_blocks / scale - getattr(figure, 'span', 2 / 1.15)) / 2


def preview(name, figure, scale, length_blocks, pedestal_h, ppb, atlas_w=ATLAS_W, painter=None, look=None):
    l0 = plate_start(figure, scale, length_blocks)
    lo, hi = l0 - 0.03, l0 - 0.03 + length_blocks / scale
    half = math.ceil(0.72 * scale) / 2 / scale
    meshes = figure(length_blocks / scale - 0.06, l0)
    ped = box('pedestal', -half, half, -pedestal_h / scale, 0.0, lo, hi, skip=('-y',))
    img, faces = build(meshes + [ped], scale, atlas_w, painter)
    statue = sum(len(m.polys) for m in meshes)
    centre = (0.0, 0.35 * scale, (lo + hi) / 2 * scale)
    w, h = int((length_blocks + 0.7) * ppb), int((1.75 * scale + pedestal_h * 0.75) * ppb)
    tall = getattr(figure, 'tall', None)
    if tall:
        centre = (0.0, (tall * scale - pedestal_h * 0.6) / 2, (lo + hi) / 2 * scale)
        h = int((tall * scale + pedestal_h * 0.9 + 0.5) * ppb)
    views = [(90, 10), (135, 14), (180, 8), (40, 14), (-90, 10), (115, 55)]
    sheet = Image.new('RGB', (w * 3, h * 2), (214, 214, 214))
    for i, (yaw, pitch) in enumerate(views):
        sheet.paste(render(img, faces, yaw, pitch, ppb, (w, h), centre), ((i % 3) * w, (i // 3) * h))
    os.makedirs(PREVIEW_DIR, exist_ok=True)
    sheet.save(os.path.join(PREVIEW_DIR, name + '.png'))
    img.save(os.path.join(PREVIEW_DIR, name + '_texture.png'))
    fw = 520
    face = Image.new('RGB', (fw * 3, fw), (214, 214, 214))
    head = mul(look or hp(0.19, 0.0, 0.0), scale)
    for i, (yaw, pitch) in enumerate([(90, 6), (140, 10), (180, 6)]):
        face.paste(render(img, faces, yaw, pitch, 900 * 1.15 / scale, (fw, fw), head), (i * fw, 0))
    face.save(os.path.join(PREVIEW_DIR, name + '_face.png'))
    print(f'{name}: {statue} faces, texture {img.size[0]}x{img.size[1]}')


# ---------------------------------------------------------------- the block


def export(name, figure, scale, length_blocks, atlas_w=ATLAS_W, cx=0.5, painter=None):
    """Writes the OBJ model, its texture and a 32 px item icon into the mod. cx is where the
    statue's centre line lies across the placed block: 0.5 for a statue one block wide, 0.0
    for one two blocks wide, which then stands on the placed block and its western neighbour
    (to the right of whoever placed it)."""
    l0 = plate_start(figure, scale, length_blocks)
    lo = (l0 - 0.03) * scale
    img, faces = build(figure(length_blocks / scale - 0.06, l0), scale, atlas_w, painter)
    W, H = img.size
    os.makedirs(TEX_DIR, exist_ok=True)
    img.save(os.path.join(TEX_DIR, name + '.png'))
    tex = 'babylonmod:block/statues/' + name
    note = '# generated by tools/statues/gen_statues.py\n'
    with open(os.path.join(MODEL_DIR, name + '.mtl'), 'w', newline='\n') as f:
        f.write(note + f'\nnewmtl {name}\nmap_Kd {tex}\n')
    with open(os.path.join(MODEL_DIR, name + '.obj'), 'w', newline='\n') as f:
        f.write(note + f'mtllib {name}.mtl\no {name}\n')
        vs, vts, vns, fs = [], [], [], []
        for pts, uvs, n in faces:
            idx = list(range(len(pts)))
            if len(idx) == 3:
                idx.append(2)             # Minecraft wants quads; repeat the last point
            vi = []
            for o in idx:
                x, y, l = pts[o]
                vs.append((cx + x, y, l - lo))
                vts.append((uvs[o][0] / W, 1 - uvs[o][1] / H))
                vi.append(len(vs))
            vns.append(n)
            fs.append((vi, len(vns)))
        for v in vs:
            f.write('v %.4f %.4f %.4f\n' % v)
        for vt in vts:
            f.write('vt %.6f %.6f\n' % vt)
        for vn in vns:
            f.write('vn %.4f %.4f %.4f\n' % vn)
        f.write(f'usemtl {name}\ns off\n')
        for vi, ni in fs:
            f.write('f ' + ' '.join(f'{a}/{a}/{ni}' for a in vi) + '\n')
    # Special Model Loader reads only a top-level "particle"; textures.particle is ignored
    model = {"parent": "special-model-loader:builtin/obj", "particle": tex, "loader": "forge:obj",
             "flip_v": True, "ambientocclusion": True,
             "model": f"babylonmod:models/block/decoration/{name}.obj", "textures": {"particle": tex}}
    with open(os.path.join(MODEL_DIR, name + '.json'), 'w', newline='\n') as f:
        f.write(json.dumps(model, indent=2) + '\n')
    # item icon: a three-quarter view, drawn large and shrunk
    key, k = (255, 0, 255), 8
    centre = (0.0, 0.74 * scale, lo + length_blocks / 2)
    big = render(img, faces, 135, 14, 30 / (length_blocks * 0.92) * k, (32 * k, 32 * k), centre, bg=key).convert('RGBA')
    bp = big.load()
    for yy in range(32 * k):
        for xx in range(32 * k):
            if bp[xx, yy][:3] == key:
                bp[xx, yy] = COPPER + (0,)
    icon = big.resize((32, 32), Image.BOX)
    ip = icon.load()
    for yy in range(32):
        for xx in range(32):
            c = ip[xx, yy]
            ip[xx, yy] = c[:3] + (255 if c[3] >= 110 else 0,)
    icon.save(os.path.join(ASSETS, 'textures', 'item', name + '.png'))
    print(f'{name}: wrote model, {W}x{H} texture and icon')


def main():
    only = sys.argv[1:]
    if not only or 'aurochs' in only:
        preview('aurochs_small', aurochs, 1.15, 2, 1, 250)
        export('bronze_aurochs_small', aurochs, 1.15, 2)
        # the large one: 4 long, 2 wide and about 3 high to the horn tips
        preview('aurochs_large', aurochs, 2.0, 4, 1, 140, 1024)
        export('bronze_aurochs_large', aurochs, 2.0, 4, 1024, 0.0)



if __name__ == '__main__':
    main()
