"""Generate the vase blocks: smooth lathe models in three shapes and three finishes.

Writes, for every shape x finish:
  models/block/items/<name>.obj + .mtl + .json
  textures/block/vases/<name>.png

Shapes are profiles (height, radius) in block units, turned round the block's centre.
The texture is laid out with u running round the vase and v running along the profile
(outside from the foot up over the lip, then down the inside of the neck), so every
texel is painted from where it sits on the vase.

Run from the repo root: python tools/vases/gen_vases.py
"""
import json
import math
import os
import random
import zlib

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), '..', '..')
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod')
MODEL_DIR = os.path.join(ASSETS, 'models', 'block', 'items')
TEX_DIR = os.path.join(ASSETS, 'textures', 'block', 'vases')
TERRACOTTA = os.path.join(ASSETS, 'textures', 'block', 'teracotta.png')

SIDES = 24
DENS = 64            # texels per block along the profile
PATTERN_DENS = 48    # the patterned finishes: chunky pixels, motifs still readable
LIP_DEPTH = 0.07     # how far the dark inside shows below the rim

# ---------------------------------------------------------------- shapes
# Outer profile control points (y, r) from foot to the top of the neck, then the lip.
# The body is smoothed with a Catmull-Rom spline; the lip is kept as drawn.
SHAPES = {
    # the original tall vase: widest high up, short neck, rolled lip
    'tall': dict(
        body=[(0.0, 0.235), (0.03, 0.25), (0.237, 0.296), (0.467, 0.338), (0.64, 0.36),
              (0.76, 0.33), (0.85, 0.235), (0.905, 0.185)],
        lip=[(0.925, 0.19), (0.94, 0.212), (0.955, 0.222), (0.972, 0.218), (0.98, 0.2), (0.976, 0.178)],
        inner_r=0.168,
        bands=dict(petal=(0.03, 0.40), frieze=(0.44, 0.68), zig=(0.71, 0.86)),
        rosette=dict(foot=0.08, chev=(0.22, 0.34), ros=(0.4, 0.62), sh=(0.66, 0.8)),
        repeats=3),
    # the original wide vase: squat round body, narrow neck
    'wide': dict(
        body=[(0.0, 0.28), (0.03, 0.305), (0.16, 0.42), (0.3, 0.475), (0.45, 0.47),
              (0.6, 0.39), (0.72, 0.25), (0.8, 0.15), (0.87, 0.14), (0.915, 0.16)],
        lip=[(0.93, 0.18), (0.945, 0.205), (0.96, 0.214), (0.975, 0.208), (0.982, 0.19), (0.978, 0.165)],
        inner_r=0.148,
        bands=dict(petal=(0.03, 0.24), frieze=(0.27, 0.55), zig=(0.58, 0.76)),
        rosette=dict(foot=0.07, chev=(0.13, 0.23), ros=(0.26, 0.52), sh=(0.56, 0.7)),
        repeats=4),
    # new: ovoid jar on a small foot with a flared neck (after an unglazed clay jar)
    'round': dict(
        body=[(0.0, 0.16), (0.04, 0.17), (0.06, 0.2), (0.18, 0.33), (0.36, 0.4), (0.5, 0.39),
              (0.62, 0.33), (0.7, 0.24), (0.74, 0.18), (0.8, 0.165), (0.88, 0.18), (0.925, 0.205)],
        lip=[(0.935, 0.235), (0.948, 0.25), (0.965, 0.252), (0.978, 0.24), (0.98, 0.215), (0.972, 0.195)],
        inner_r=0.18,
        bands=dict(petal=(0.06, 0.33), frieze=(0.35, 0.58), zig=(0.6, 0.73)),
        rosette=dict(foot=0.07, chev=(0.18, 0.28), ros=(0.31, 0.56), sh=(0.59, 0.71)),
        repeats=3),
    # new: egg-shaped bottle with a narrow neck (after a glazed Elamite bottle)
    'bottle': dict(
        body=[(0.0, 0.2), (0.035, 0.215), (0.07, 0.25), (0.2, 0.33), (0.38, 0.375), (0.52, 0.37),
              (0.66, 0.33), (0.77, 0.25), (0.84, 0.15), (0.87, 0.1), (0.9, 0.088), (0.94, 0.09)],
        lip=[(0.95, 0.102), (0.962, 0.11), (0.975, 0.108), (0.983, 0.098), (0.98, 0.08)],
        inner_r=0.068,
        bands=dict(petal=(0.03, 0.3), frieze=(0.33, 0.6), zig=(0.63, 0.78)),
        rosette=dict(foot=0.1, chev=(0.28, 0.39), ros=(0.41, 0.69), sh=(0.71, 0.83)),
        repeats=2),
}


def catmull(pts, steps):
    out = []
    n = len(pts)
    for i in range(n - 1):
        p0 = pts[max(i - 1, 0)]
        p1, p2 = pts[i], pts[i + 1]
        p3 = pts[min(i + 2, n - 1)]
        for s in range(steps):
            t = s / steps
            t2, t3 = t * t, t * t * t
            out.append(tuple(0.5 * ((2 * p1[k]) + (-p0[k] + p2[k]) * t +
                                    (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * t2 +
                                    (-p0[k] + 3 * p1[k] - 3 * p2[k] + p3[k]) * t3) for k in range(2)))
    out.append(pts[-1])
    return out


def profile(shape):
    """Rings from the foot, over the lip and down inside the neck, plus where the outside ends."""
    s = SHAPES[shape]
    rings = catmull(s['body'], 3)
    rings += catmull([s['body'][-1]] + s['lip'], 2)[1:]
    outer_end = len(rings) - 1
    top = s['lip'][-1]
    rings.append((top[0] - LIP_DEPTH, s['inner_r']))
    return rings, outer_end


def arc_lengths(rings):
    acc = [0.0]
    for a, b in zip(rings, rings[1:]):
        acc.append(acc[-1] + math.hypot(b[0] - a[0], b[1] - a[1]))
    return acc


# ---------------------------------------------------------------- painting
def rgb(c, k=1.0, add=0):
    return tuple(max(0, min(255, int(v * k + add))) for v in c)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def value_noise(seed, w, h, cell):
    rnd = random.Random(seed)
    gw, gh = w // cell + 2, h // cell + 2
    g = [[rnd.random() for _ in range(gw)] for _ in range(gh)]

    def at(x, y):
        fx, fy = x / cell, y / cell
        ix, iy = int(fx), int(fy)
        tx, ty = fx - ix, fy - iy
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        ix2 = (ix + 1) % (gw - 1)
        ix %= gw - 1
        iy = min(iy, gh - 2)
        a = g[iy][ix] + (g[iy][ix2] - g[iy][ix]) * tx
        b = g[iy + 1][ix] + (g[iy + 1][ix2] - g[iy + 1][ix]) * tx
        return a + (b - a) * ty
    return at


def lion_mask(size_w, size_h):
    """A walking lion with a striped headdress, facing right. Returns (body, stripes) masks."""
    S = 6
    W, H = size_w * S, size_h * S
    body = Image.new('L', (W, H), 0)
    stripe = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(body)
    ds = ImageDraw.Draw(stripe)

    def P(x, y):
        return (x * W, y * H)

    def ell(cx, cy, rx, ry, dr=d):
        dr.ellipse([P(cx - rx, cy - ry), P(cx + rx, cy + ry)], fill=255)

    def poly(pts, dr=d):
        dr.polygon([P(x, y) for x, y in pts], fill=255)

    # torso, haunch and chest
    poly([(0.2, 0.4), (0.36, 0.33), (0.66, 0.35), (0.78, 0.38), (0.78, 0.7), (0.62, 0.7),
          (0.4, 0.67), (0.22, 0.68)])
    ell(0.25, 0.53, 0.1, 0.15)
    ell(0.72, 0.52, 0.09, 0.16)
    # legs: hind pair and front pair, slight stride
    for x0, x1, xf in ((0.15, 0.27, 0.15), (0.26, 0.35, 0.31), (0.65, 0.74, 0.64), (0.72, 0.82, 0.84)):
        poly([(x0, 0.58), (x1, 0.58), (x1 - 0.01 + (xf - x0) * 0.3, 0.88), (xf + 0.06, 0.9),
              (xf + 0.06, 0.97), (xf - 0.02, 0.97), (x0 + (xf - x0) * 0.6, 0.88)])
    # tail: a rising curve ending in a curl
    tail = []
    for i in range(16):
        t = i / 15
        tail.append(P(0.17 - 0.08 * math.sin(t * 2.4), 0.47 - 0.37 * t))
    d.line(tail, fill=255, width=max(2, int(0.035 * H)))
    ell(0.15, 0.1, 0.025, 0.045)
    # head and headdress
    ell(0.86, 0.3, 0.07, 0.13)
    poly([(0.86, 0.22), (0.97, 0.26), (0.98, 0.36), (0.88, 0.4)])
    poly([(0.76, 0.14), (0.88, 0.1), (0.9, 0.2), (0.85, 0.55), (0.74, 0.62), (0.72, 0.36)])
    for i in range(5):
        y = 0.18 + i * 0.085
        ds.line([P(0.73, y + 0.05), P(0.89, y - 0.02)], fill=255, width=max(1, int(0.025 * H)))
    shrink = lambda im: im.resize((size_w, size_h), Image.LANCZOS)
    return shrink(body), shrink(stripe)


def palmette_mask(size):
    S = 6
    W = size * S
    im = Image.new('L', (W, W), 0)
    d = ImageDraw.Draw(im)
    c = W / 2
    d.ellipse([W * 0.06, W * 0.06, W * 0.94, W * 0.94], outline=255, width=max(2, int(W * 0.07)))
    base = (c, W * 0.74)
    for i in range(7):
        a = math.radians(-150 + i * 20)
        tip = (c + math.cos(a) * W * 0.36, base[1] + math.sin(a) * W * 0.5)
        mid = ((base[0] + tip[0]) / 2, (base[1] + tip[1]) / 2)
        nx, ny = -(tip[1] - base[1]), tip[0] - base[0]
        ln = math.hypot(nx, ny) or 1
        wv = W * 0.05
        d.polygon([base, (mid[0] + nx / ln * wv, mid[1] + ny / ln * wv), tip,
                   (mid[0] - nx / ln * wv, mid[1] - ny / ln * wv)], fill=255)
    d.ellipse([c - W * 0.09, W * 0.68, c + W * 0.09, W * 0.84], fill=255)
    return im.resize((size, size), Image.LANCZOS)


class Finish:
    """Paints one texel from (u 0-1 round, y height, outside?, height fraction of the body)."""

    def __init__(self, kind, shape, W, H):
        self.kind, self.shape = kind, shape
        self.W, self.H = W, H
        seed = zlib.crc32(f'{kind}/{shape}'.encode())
        self.n1 = value_noise(seed + 1, W, H, 6)
        self.n2 = value_noise(seed + 2, W, H, 2)
        self.n3 = value_noise(seed + 3, W, H, 14)
        self.rnd = random.Random(seed)
        if kind == 'terracotta':
            self.tc = Image.open(TERRACOTTA).convert('RGB')
        if kind in ('glazed', 'faded', 'rosette'):
            self.cell_w = W // SHAPES[shape]['repeats']
        if kind == 'rosette':
            belt = SHAPES[shape]['rosette']['ros']
            r_belt = max(r for y, r in SHAPES[shape]['body'] if belt[0] <= y <= belt[1])
            self.n_ros = max(6, round(2 * math.pi * r_belt / 0.3))
            # the shoulder roundels sit on the texture's own repeat


    # base colours used for caps and inside
    def base(self):
        return {'terracotta': (176, 96, 66), 'glazed': (30, 40, 104), 'faded': (62, 78, 126),
                'clay': (150, 146, 138), 'sandstone': (190, 160, 120), 'rosette': (92, 128, 128)}[self.kind]

    def colour(self, x, y, h, frac, inside):
        if inside:
            # rim colour fading to near black down the neck
            return mix(self.surface(x, y, h, 1.0), (16, 12, 10), min(1.0, 0.35 + inside * 1.4))
        return self.surface(x, y, h, frac)

    def surface(self, x, y, h, frac):
        n = self.n1(x, y) - 0.5
        f = self.n2(x, y) - 0.5
        if self.kind == 'terracotta':
            tw, th = self.tc.size
            c = self.tc.getpixel(((x // 2) % tw, (y // 2) % th))
            return rgb(c, 1.0 + n * 0.12)
        if self.kind in ('clay', 'sandstone'):
            sand = self.kind == 'sandstone'
            if sand:
                # the sandstone's own colours: light (223,200,162) to dark (151,113,76)
                c = mix((218, 194, 154), (184, 152, 110), max(0.0, min(1.0, 0.5 + n * 1.6)))
            else:
                c = mix((168, 163, 152), (138, 134, 126), max(0.0, min(1.0, 0.5 + n * 1.6)))
            # throwing lines round the neck and a pair of incised grooves on the shoulder
            if frac > 0.8:
                if int(h * 260) % 5 == 0:
                    c = rgb(c, 0.93)
            g0 = SHAPES[self.shape]['bands']['zig'][0] + 0.02
            for g in (g0, g0 + 0.035):
                dy = (h - g) * DENS * 1.2
                if -0.9 < dy < 0.1:
                    c = mix(c, (140, 104, 70), 0.6) if sand else rgb(c, 0.72)
                elif 0.1 <= dy < 1.0:
                    c = rgb(c, 1.08)
            if frac < 0.08:
                c = rgb(c, 0.9)
            # dark weathering blotches
            if self.n1(x * 0.5 + 40, y * 0.5) > 0.78:
                c = mix(c, (160, 124, 86), 0.3) if sand else rgb(c, 0.86)
            return rgb(c, 1.0 + f * 0.08)
        if self.kind == 'rosette':
            return self.rosette(x, y, h, frac, n, f)
        if self.kind == 'glazed':
            return self.glazed(x, y, h, frac, n, f, faded=False)
        return self.fade(self.glazed(x, y, h, frac, n, f, faded=True), x, y, n, f)

    def fade(self, c, x, y, n, f):
        """Old, worn glaze: blue rubbed back towards the body in patches, flecks and dirt."""
        wear = self.n3(x, y)
        if c[2] > c[0] + 20:                       # blue areas
            c = mix(c, (196, 186, 152), max(0.0, (wear - 0.45) * 1.3))
            if self.n2(x * 1.7, y * 1.7) > 0.9:
                c = mix(c, (206, 196, 160), 0.55)
        if self.n2(x * 2.3 + 11, y * 2.3) > 0.86:
            c = mix(c, (96, 86, 70), 0.35)
        return rgb(c, 0.97 + n * 0.1)

    def glazed(self, x, y, h, frac, n, f, faded):
        if faded:
            cream = rgb((214, 202, 160), 1.0 + n * 0.08 + f * 0.05)
            navy = rgb((64, 82, 132), 1.0 + n * 0.25 + f * 0.08)
            line = rgb((50, 60, 102), 1.0 + f * 0.1)
        else:
            cream = rgb((222, 208, 152), 1.0 + n * 0.08 + f * 0.05)
            navy = rgb((30, 42, 108), 1.0 + n * 0.35 + f * 0.08)
            line = rgb((20, 26, 70), 1.0 + f * 0.1)
        b = SHAPES[self.shape]['bands']
        line_h = 0.018
        if frac < b['petal'][0]:
            return navy
        if b['petal'][1] <= h < b['petal'][1] + line_h or b['frieze'][1] <= h < b['frieze'][1] + line_h:
            return line
        cw = self.cell_w
        if b['petal'][0] <= h < b['petal'][1]:
            n_pet = SHAPES[self.shape]['repeats'] * 4
            u = (x / self.W * n_pet) % 1.0 - 0.5
            t = (b['petal'][1] - h) / (b['petal'][1] - b['petal'][0])
            # wide rounded tongues that only narrow to a point near the foot
            half = 0.44 * max(0.0, 1 - t ** 1.7) ** 0.8
            if t < 0.1:
                k = (0.1 - t) / 0.1
                half *= math.sqrt(max(0.0, 1 - k * k))
            return navy if abs(u) < half else cream
        if b['frieze'][0] <= h < b['frieze'][1]:
            fh = int((b['frieze'][1] - b['frieze'][0]) * DENS)
            row = int((b['frieze'][1] - h) * DENS)
            col = x % cw
            if not hasattr(self, 'lion'):
                lw = int(cw * 0.68)
                self.lion = lion_mask(lw, int(fh * 0.86))
                self.palm = palmette_mask(int(min(cw - lw, fh) * 0.82))
                self.lion_off = (int(cw * 0.04), int(fh * 0.07))
                ps = self.palm.size[0]
                self.palm_off = (lw + (cw - lw - ps) // 2 + int(cw * 0.02), (fh - ps) // 2)
            lx, ly = col - self.lion_off[0], row - self.lion_off[1]
            if 0 <= lx < self.lion[0].size[0] and 0 <= ly < self.lion[0].size[1]:
                if self.lion[1].getpixel((lx, ly)) > 110:
                    return mix(cream, line, 0.25)
                if self.lion[0].getpixel((lx, ly)) > 110:
                    return line
            px, py = col - self.palm_off[0], row - self.palm_off[1]
            ps = self.palm.size[0]
            if 0 <= px < ps and 0 <= py < ps and self.palm.getpixel((px, py)) > 110:
                return line
            return cream
        if b['zig'][0] <= h < b['zig'][1]:
            n_tri = SHAPES[self.shape]['repeats'] * 2
            u = (x / self.W * n_tri + 0.5) % 1.0 - 0.5
            t = (h - b['zig'][0]) / (b['zig'][1] - b['zig'][0])
            # cream points rising into the blue, sides slightly hollow
            edge = (1 - 2 * abs(u)) ** 1.15
            return cream if t < edge * 0.8 else navy
        return navy


    def rosette(self, x, y, h, frac, n, f):
        """Worn ochre and blue-green glaze: daisy rosettes, a chevron band and roundels."""
        b = SHAPES[self.shape]['rosette']
        ochre = mix((204, 190, 124), (170, 156, 98), max(0.0, min(1.0, 0.5 + n * 1.8)))
        teal = mix((110, 144, 142), (80, 108, 110), max(0.0, min(1.0, 0.5 + n * 1.8)))
        pale = (150, 178, 182)
        dark = (52, 64, 62)
        ln = 0.6 / DENS                                 # outline thickness in blocks
        cw = self.cell_w
        u = (x % cw) / cw                               # 0-1 across one repeat
        c = ochre
        if h < b['foot']:
            c = teal
        elif b['chev'][0] <= h < b['chev'][1]:
            # teal band with ochre arrows pointing round the vase
            t = (h - b['chev'][0]) / (b['chev'][1] - b['chev'][0])
            v = abs(t - 0.5) * 2                        # 0 in the middle, 1 at the edges
            k = (u * 3) % 1.0
            c = ochre if (k - 0.3 * (1 - v)) % 1.0 < 0.26 and v < 0.8 else teal
            if abs(h - b['chev'][0]) < ln or abs(h - b['chev'][1]) < ln:
                c = dark
        elif b['ros'][0] <= h < b['ros'][1]:
            rh = b['ros'][1] - b['ros'][0]
            cy = (b['ros'][0] + b['ros'][1]) / 2
            # rosettes about 0.3 blocks apart, measured in blocks round the circumference
            per = self.W / DENS / self.n_ros
            dx = (((x / DENS) % per) - per / 2) * self.k
            dy = h - cy
            r = math.hypot(dx, dy)
            R = min(rh * 0.48, per * 0.47)
            a = math.atan2(dy, dx)
            # pixel-art daisy: a flat pale flower with a scalloped rim, dark eye and dark outline
            petals = 8
            pa = (a / (2 * math.pi) * petals) % 1.0 - 0.5          # -0.5..0.5 across a petal
            core = R * 0.28
            edge = R * (0.72 + 0.28 * math.cos(pa * math.pi))
            px1 = 1.0 / DENS
            if r < core:
                c = dark
            elif r < edge - px1:
                c = pale if r < R * 0.7 else mix(pale, teal, 0.45)
            elif r < edge:
                c = dark
        elif b['sh'][0] <= h:
            c = teal
            if h < b['sh'][1]:
                # roundels on the shoulder, with ochre triangles hanging between them
                cy = (b['sh'][0] + b['sh'][1]) / 2
                rr = (b['sh'][1] - b['sh'][0]) * 0.38
                per = cw / DENS / 2
                px_ = ((x % cw) / DENS) % per
                dx, dy = (px_ - per / 2) * self.k, h - cy
                r = math.hypot(dx, dy)
                if r < rr:
                    c = pale if (r < rr * 0.45 or r > rr * 0.75) else teal
                    if abs(r - rr) < ln or abs(r - rr * 0.45) < ln:
                        c = dark
                else:
                    t = (b['sh'][1] - h) / (b['sh'][1] - b['sh'][0])
                    du = min(px_ / per, 1 - px_ / per) * 2
                    if du < (1 - t) * 0.3:
                        c = ochre
            if abs(h - b['sh'][0]) < ln * 1.5:
                c = dark
        # crazing, rubbed patches and grime
        wear = self.n3(x, y)
        if c != ochre and wear > 0.7:
            c = mix(c, ochre, (wear - 0.7) * 1.4)
        if self.n2(x * 2.1 + 5, y * 2.1) > 0.9:
            c = mix(c, (70, 62, 40), 0.4)
        if self.n1(x * 0.7 + 90, y * 0.7) > 0.74:
            c = mix(c, (120, 116, 70), 0.25)
        return rgb(c, 1.0 + f * 0.1)


# ---------------------------------------------------------------- build
def build(shape, kind):
    global DENS
    DENS = PATTERN_DENS if kind in ('glazed', 'faded', 'rosette') else 64
    name = {'terracotta': f'{shape}_vase', 'glazed': f'glazed_{shape}_vase',
            'faded': f'faded_glazed_{shape}_vase', 'clay': f'clay_{shape}_vase',
            'sandstone': f'sandstone_{shape}_vase', 'rosette': f'rosette_{shape}_vase'}[kind]
    rings, outer_end = profile(shape)
    s = arc_lengths(rings)
    rmax = max(r for _, r in rings)
    W = max(64, int(math.ceil(2 * math.pi * rmax * DENS / 16)) * 16)
    rows = int(math.ceil(s[-1] * DENS)) + 2
    H = int(math.ceil((rows + 4) / 16)) * 16
    cap_row = H - 2              # flat rows for the foot and the dark inside
    fin = Finish(kind, shape, W, H)
    neck_y = SHAPES[shape]['body'][-1][0]

    img = Image.new('RGBA', (W, H), (0, 0, 0, 255))
    px = img.load()
    for row in range(rows):
        sv = (row + 0.5) / DENS
        # find the profile point at this arc length
        i = max(0, min(len(s) - 2, next((k for k in range(len(s) - 1) if s[k + 1] >= sv), len(s) - 2)))
        t = (sv - s[i]) / ((s[i + 1] - s[i]) or 1)
        t = max(0.0, min(1.0, t))
        h = rings[i][0] + (rings[i + 1][0] - rings[i][0]) * t
        inside = 0.0
        if i >= outer_end:
            inside = (sv - s[outer_end]) / ((s[-1] - s[outer_end]) or 1)
        frac = h / neck_y
        # how much one texel round the vase really spans here, against the texture's average
        fin.k = 2 * math.pi * (rings[i][1] + (rings[i + 1][1] - rings[i][1]) * t) * DENS / W
        for x in range(W):
            px[x, row] = fin.colour(x, row, h, frac, inside) + (255,)
    for x in range(W):
        px[x, cap_row] = rgb(fin.base(), 0.8) + (255,)
        px[x, cap_row + 1] = (14, 10, 8, 255)

    obj_v, obj_vt, obj_vn, faces = [], [], [], []

    def vert(p, uv):
        obj_v.append(p)
        obj_vt.append((uv[0], 1 - uv[1]))
        return len(obj_v)

    def normal(n):
        obj_vn.append(n)
        return len(obj_vn)

    for i in range(len(rings) - 1):
        (y0, r0), (y1, r1) = rings[i], rings[i + 1]
        v0, v1 = (s[i] * DENS) / H, (s[i + 1] * DENS) / H
        for j in range(SIDES):
            a0, a1 = 2 * math.pi * j / SIDES, 2 * math.pi * (j + 1) / SIDES
            u0, u1 = j / SIDES, (j + 1) / SIDES
            p00 = (0.5 + r0 * math.cos(a0), y0, 0.5 + r0 * math.sin(a0))
            p01 = (0.5 + r0 * math.cos(a1), y0, 0.5 + r0 * math.sin(a1))
            p11 = (0.5 + r1 * math.cos(a1), y1, 0.5 + r1 * math.sin(a1))
            p10 = (0.5 + r1 * math.cos(a0), y1, 0.5 + r1 * math.sin(a0))
            am = (a0 + a1) / 2
            dy, dr = y1 - y0, r1 - r0
            ln = math.hypot(dy, dr) or 1
            # outward normal of the band; inside the neck it faces the axis
            nr, ny = dy / ln, -dr / ln
            n = (nr * math.cos(am), ny, nr * math.sin(am))
            # wind so the face points along n (counter-clockwise seen from outside)
            quad = [(p00, (u0, v0)), (p10, (u0, v1)), (p11, (u1, v1)), (p01, (u1, v0))]
            e1 = [quad[1][0][k] - quad[0][0][k] for k in range(3)]
            e2 = [quad[3][0][k] - quad[0][0][k] for k in range(3)]
            cr = (e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0])
            if sum(cr[k] * n[k] for k in range(3)) < 0:
                quad.reverse()
            ni = normal(n)
            faces.append(([vert(p, uv) for p, uv in quad], ni))

    # foot and the dark disc down the neck, as fans of quads
    def cap(y, r, row, up):
        vv = (row + 0.5) / H
        ni = normal((0, 1 if up else -1, 0))
        for j in range(0, SIDES, 2):
            pts = [(0.5, y, 0.5)]
            for k in range(3):
                a = 2 * math.pi * (j + k) / SIDES
                pts.append((0.5 + r * math.cos(a), y, 0.5 + r * math.sin(a)))
            if not up:
                pts = [pts[0]] + pts[1:][::-1]
            # counter-clockwise seen from above is clockwise in x/z with y up; check
            e1 = [pts[1][k] - pts[0][k] for k in range(3)]
            e2 = [pts[2][k] - pts[0][k] for k in range(3)]
            cy = e1[2] * e2[0] - e1[0] * e2[2]
            if (cy > 0) != up:
                pts = [pts[0]] + pts[1:][::-1]
            faces.append(([vert(p, ((j + 0.5) / SIDES, vv)) for p in pts], ni))

    cap(rings[0][0], rings[0][1], cap_row, False)
    cap(rings[-1][0], rings[-1][1], cap_row + 1, True)

    os.makedirs(TEX_DIR, exist_ok=True)
    img.save(os.path.join(TEX_DIR, name + '.png'))
    with open(os.path.join(MODEL_DIR, name + '.mtl'), 'w', newline='\n') as f:
        f.write('# generated by tools/vases/gen_vases.py\n\n')
        f.write(f'newmtl {name}\nmap_Kd babylonmod:block/vases/{name}\n')
    with open(os.path.join(MODEL_DIR, name + '.obj'), 'w', newline='\n') as f:
        f.write('# generated by tools/vases/gen_vases.py\n')
        f.write(f'mtllib {name}.mtl\no {name}\n')
        for v in obj_v:
            f.write('v %.5f %.5f %.5f\n' % v)
        for vt in obj_vt:
            f.write('vt %.6f %.6f\n' % vt)
        for vn in obj_vn:
            f.write('vn %.4f %.4f %.4f\n' % vn)
        f.write(f'usemtl {name}\ns off\n')
        for vi, ni in faces:
            f.write('f ' + ' '.join(f'{a}/{a}/{ni}' for a in vi) + '\n')
    # Special Model Loader reads only a top-level "particle"; textures.particle is ignored
    particle = 'babylonmod:block/vases/' + name
    model = {"parent": "special-model-loader:builtin/obj", "particle": particle, "loader": "forge:obj",
             "flip_v": True, "ambientocclusion": True,
             "model": f"babylonmod:models/block/items/{name}.obj", "textures": {"particle": particle}}
    with open(os.path.join(MODEL_DIR, name + '.json'), 'w', newline='\n') as f:
        f.write(json.dumps(model, indent=2) + '\n')
    print(f'{name}: {len(faces)} faces, texture {W}x{H}')
    return name


if __name__ == '__main__':
    # 'glazed' (the bright, unworn blue) is still paintable but not built: too bright in game
    for kind in ('terracotta', 'faded', 'clay', 'sandstone'):
        for shape in ('tall', 'wide', 'round'):
            build(shape, kind)
    for shape in ('tall', 'wide', 'round', 'bottle'):
        build(shape, 'rosette')
