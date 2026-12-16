"""Generates the lamassu block models and their textures.

Run from the repo root:  python tools/lamassu/gen_lamassu.py

Writes, for each of the four blocks (standalone / relief x painted / sandstone):
  models/block/decoration/<name>.obj + .mtl + .json
  textures/block/lamassu/<name>.png

The figure is built in a design space:
  X = across the animal (+X is one side), Y = up, L = along the animal (head at L=0).
1 unit = 1 block. Shapes are lofts (rings of points joined into quads), wedges and boxes.
Textures are painted per texel from the texel's position in design space, so patterns
line up across faces. Each texel gets a "role" (ivory, gold, hair...) and a shade; a
palette turns roles into colours, which is how the painted and sandstone versions share
one layout. Head, beard and crown get twice the texel density so the face can be drawn.
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "babylonmod")
MODEL_DIR = os.path.join(ASSETS, "models", "block", "decoration")
TEX_DIR = os.path.join(ASSETS, "textures", "block", "lamassu")
BLOCK_TEX = os.path.join(ASSETS, "textures", "block")

PX = 32  # texels per block, matches the mod's 32x32 block textures
FINE = 64  # texels per block on the head, beard and crown
FINE_PARTS = {'head', 'nose', 'brow', 'moustache', 'beard', 'hair', 'curl', 'ear',
              'earring', 'crown', 'horn', 'rim'}
ATLAS_W = 1024

# ---------------------------------------------------------------- vector maths


def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def add(a, b): return (a[0] + b[0], a[1] + b[1], a[2] + b[2])
def mul(a, s): return (a[0] * s, a[1] * s, a[2] * s)
def dot(a, b): return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
def length(a): return math.sqrt(dot(a, a))


def norm(a):
    n = length(a)
    return mul(a, 1.0 / n) if n > 1e-12 else a


def centroid(pts):
    return mul(tuple(map(sum, zip(*pts))), 1.0 / len(pts))


def newell(pts):
    n = [0.0, 0.0, 0.0]
    for i, p in enumerate(pts):
        q = pts[(i + 1) % len(pts)]
        n[0] += (p[1] - q[1]) * (p[2] + q[2])
        n[1] += (p[2] - q[2]) * (p[0] + q[0])
        n[2] += (p[0] - q[0]) * (p[1] + q[1])
    return norm(tuple(n))


# ---------------------------------------------------------------- geometry


class Mesh:
    """A bag of polygons (3 or 4 points) for one part. Each polygon carries a point
    that is inside the solid, used to turn it to face outwards."""

    def __init__(self, part, tag=None):
        self.part = part
        self.tag = tag
        self.polys = []  # (points, inside point)
        # optional move applied to the geometry only, after painting; the texture is
        # always painted from the original design position
        self.pre = None

    def add(self, pts, inside):
        # drop repeated points (collapsed loft ends)
        clean = []
        for p in pts:
            if not clean or length(sub(p, clean[-1])) > 1e-7:
                clean.append(p)
        if len(clean) > 1 and length(sub(clean[0], clean[-1])) < 1e-7:
            clean.pop()
        if len(clean) < 3:
            return
        nrm = newell(clean)
        if length(nrm) < 0.5:
            return
        if dot(nrm, sub(centroid(clean), inside)) < 0:
            clean.reverse()
        self.polys.append((clean, inside))

    def centre(self):
        return centroid([p for poly, _ in self.polys for p in poly])


def box(part, x0, x1, y0, y1, l0, l1, skip=(), top=(0, 0, 0, 0), tag=None):
    """Box; top = (dx0, dx1, dl0, dl1) pulls the top face corners inwards."""
    sx0, sx1, sl0, sl1 = top
    c = [(x0, y0, l0), (x1, y0, l0), (x1, y0, l1), (x0, y0, l1),
         (x0 + sx0, y1, l0 + sl0), (x1 - sx1, y1, l0 + sl0), (x1 - sx1, y1, l1 - sl1), (x0 + sx0, y1, l1 - sl1)]
    return hexa(part, c, skip, tag)


HEX_FACES = {'-y': (0, 1, 2, 3), '+y': (4, 5, 6, 7), '-l': (0, 1, 5, 4),
             '+x': (1, 2, 6, 5), '+l': (2, 3, 7, 6), '-x': (3, 0, 4, 7)}


def hexa(part, c, skip=(), tag=None):
    m = Mesh(part, tag)
    inside = centroid(c)
    for key, idx in HEX_FACES.items():
        if key not in skip:
            m.add([c[i] for i in idx], inside)
    return m


def loft(part, rings, cap0=True, cap1=True, tag=None, centres=None):
    """Join rings (lists of points, same count, same winding) into a tube."""
    m = Mesh(part, tag)
    cs = centres or [centroid(r) for r in rings]
    n = len(rings[0])
    for i in range(len(rings) - 1):
        a, b = rings[i], rings[i + 1]
        inside = mul(add(cs[i], cs[i + 1]), 0.5)
        for k in range(n):
            k2 = (k + 1) % n
            m.add([a[k], a[k2], b[k2], b[k]], inside)
    for ring, ci, nxt in ((rings[0], cs[0], cs[1]) if cap0 else (None, None, None),
                          (rings[-1], cs[-1], cs[-2]) if cap1 else (None, None, None)):
        if ring is None:
            continue
        inside = add(ci, mul(sub(nxt, ci), 0.3))
        # cap as quads fanning from the first point, keeps the face count low
        for k in range(1, n - 1, 2):
            pts = [ring[0], ring[k], ring[k + 1], ring[(k + 2) % n]] if k + 2 < n else [ring[0], ring[k], ring[k + 1]]
            m.add(pts, inside)
    return m


def superellipse(n, e=2.6, start=0.0):
    """Unit ring points (cos, sin) of a rounded rectangle."""
    out = []
    for i in range(n):
        t = start + 2 * math.pi * i / n
        c, s = math.cos(t), math.sin(t)
        out.append((math.copysign(abs(c) ** (2 / e), c), math.copysign(abs(s) ** (2 / e), s)))
    return out


def ring_l(l, cy, hh, hw, n=12, e=2.6, cx=0.0):
    """Ring across the animal at position l (for lofts running along L)."""
    return [(cx + hw * u, cy + hh * v, l) for u, v in superellipse(n, e, math.pi / n)]


def ring_y(y, cl, hl, hw, n=8, e=2.4, cx=0.0):
    """Horizontal ring at height y (for lofts running up, like legs)."""
    return [(cx + hw * u, y, cl + hl * v) for u, v in superellipse(n, e, math.pi / n)]


def ellipsoid(part, c, r, seg=8, rings=5, tag=None):
    rs = []
    cs = []
    for j in range(rings + 1):
        phi = -math.pi / 2 + math.pi * j / rings
        y = c[1] + r[1] * math.sin(phi)
        k = math.cos(phi)
        rs.append([(c[0] + r[0] * k * math.cos(2 * math.pi * i / seg + 0.3),
                    y, c[2] + r[2] * k * math.sin(2 * math.pi * i / seg + 0.3)) for i in range(seg)])
        cs.append(c)
    return loft(part, rs, cap0=False, cap1=False, tag=tag, centres=cs)


def tube(part, path, radius, n=6, tag=None):
    """Tube along a polyline; radius may be a list."""
    rings = []
    for i, p in enumerate(path):
        t = norm(sub(path[min(i + 1, len(path) - 1)], path[max(i - 1, 0)]))
        a = norm(cross(t, (1, 0, 0))) if abs(t[0]) < 0.9 else norm(cross(t, (0, 1, 0)))
        b = cross(t, a)
        r = radius[i] if isinstance(radius, (list, tuple)) else radius
        rings.append([add(p, add(mul(a, r * math.cos(2 * math.pi * k / n)), mul(b, r * math.sin(2 * math.pi * k / n))))
                      for k in range(n)])
    return loft(part, rings, tag=tag, centres=list(path))


def wedge(part, pts, inside, tag=None):
    """Closed solid from explicit faces sharing an inside point."""
    m = Mesh(part, tag)
    for f in pts:
        m.add(f, inside)
    return m


# ---------------------------------------------------------------- the figure

CROWN_C = (0.0, 0.56)   # crown centre (x, l)
CROWN_R = (0.41, 0.43)  # radii (x, l) at the bottom, it flares a little to the top
CROWN_Y = (4.98, 5.62)


def wing_row(r):
    """Front and back end (L) of wing feather row r, counted from the bottom.
    Both ends move back as the rows go up, so the wing sweeps up and back."""
    return 1.15 + r * 0.2, 3.3 + r * 0.205


WING_ROWS = 11
ROW_H = 0.22


def cells(part, grid, tag=None):
    """Solid made of hexahedral cells. grid[i][j] = 8 corners laid out like hexa();
    i runs bottom to top (-y/+y), j runs front to back (-l/+l). Only outside faces kept."""
    m = Mesh(part, tag)
    ni, nj = len(grid), len(grid[0])
    for i in range(ni):
        for j in range(nj):
            c = grid[i][j]
            inside = centroid(c)
            for key, idx in HEX_FACES.items():
                if key == '-y' and i > 0 or key == '+y' and i < ni - 1:
                    continue
                if key == '-l' and j > 0 or key == '+l' and j < nj - 1:
                    continue
                m.add([c[k] for k in idx], inside)
    return m


FEATHER_T = [0.0, 0.14, 0.28, 0.42, 0.56, 0.68, 0.78, 0.86, 0.92, 0.965, 1.0]


def feather_point(r, t, s, inset=0.0, thick=0.055, inner=None):
    """Cross-section of wing feather row r at t (0 front, 1 tip): returns
    (bottom inner, bottom outer, top inner, top outer) as design points."""
    lf, lb = wing_row(r)
    l = lf + t * (lb - lf)
    hgt = ROW_H + 0.05
    y0r = 2.62 + r * ROW_H
    lift = 0.07 * t * t                    # tips curl up
    if t > 0.74:
        h = hgt * max(0.06, math.sqrt(max(0.0, 1 - ((t - 0.74) / 0.26) ** 2)))
    else:
        h = hgt
    ybot = y0r + lift + (hgt - h) * 0.6    # rounded tip sits a little above centre
    ytop = ybot + h
    out = 0.775 - inset + r * 0.012 + 0.05 * math.sin(math.pi * min(t * 1.2, 1.0)) + 0.07 * t * t
    th = thick * (1 - 0.45 * t) if inner is None else out - inner
    tilt = 0.045                           # bottom edge laps over the row below
    pts = [(out - th + tilt, ybot, l), (out + tilt, ybot, l), (out - th, ytop, l), (out, ytop, l)]
    return [(s * p[0], p[1], p[2]) for p in pts]


def feather_row(r, s, inset=0.0, thick=0.055, inner=None):
    grid = [[]]
    for a, b in zip(FEATHER_T, FEATHER_T[1:]):
        bi0, bo0, ti0, to0 = feather_point(r, a, s, inset, thick, inner)
        bi1, bo1, ti1, to1 = feather_point(r, b, s, inset, thick, inner)
        grid[0].append([bi0, bo0, bo1, bi1, ti0, to0, to1, ti1])
    return cells('wing', grid, tag=r)


def covert_shell(s, inset=0.0, thick=0.045, inner=None):
    """Curved shell of small feathers over the front of the wing, following its sweep."""
    ys = [2.52, 2.95, 3.38, 3.81, 4.24, 4.45]
    nl = 5
    pts = []
    for y in ys:
        f = (y - ys[0]) / (ys[-1] - ys[0])
        lf = 1.0 + f * 1.75
        lb = 2.05 + f * 1.3
        r = (y - 2.62) / ROW_H
        base = 0.775 - inset + r * 0.012 + 0.05
        row = []
        for j in range(nl + 1):
            u = j / nl
            l = lf + u * (lb - lf)
            out = base + 0.045 + 0.035 * math.sin(math.pi * u)
            if j == nl:
                out -= 0.02  # back edge tucks under onto the feathers
            row.append(((s * (out - thick if inner is None else inner), y, l), (s * out, y, l)))
        pts.append(row)
    grid = []
    for i in range(len(ys) - 1):
        line = []
        for j in range(nl):
            (i00, o00), (i01, o01) = pts[i][j], pts[i][j + 1]
            (i10, o10), (i11, o11) = pts[i + 1][j], pts[i + 1][j + 1]
            line.append([i00, o00, o01, i01, i10, o10, o11, i11])
        grid.append(line)
    return cells('covert', grid)


def leg(cx, cl, hind, lean=0.0):
    """lean: how far (in L) the hoof sits from where the leg meets the body; negative leans forward."""
    if not hind:
        spec = [(0.5, 0.0, 0.25, 0.29), (0.78, 0.0, 0.22, 0.24), (0.88, 0.01, 0.17, 0.19),
                (1.25, 0.0, 0.16, 0.18), (1.45, 0.0, 0.2, 0.22), (1.6, 0.0, 0.21, 0.24),
                (1.95, -0.02, 0.25, 0.31), (2.5, -0.05, 0.31, 0.4)]
    else:
        spec = [(0.5, 0.0, 0.25, 0.29), (0.78, 0.0, 0.22, 0.24), (0.88, 0.03, 0.17, 0.19),
                (1.25, 0.07, 0.16, 0.18), (1.48, 0.13, 0.17, 0.24), (1.64, 0.14, 0.18, 0.25),
                (1.9, 0.03, 0.25, 0.33), (2.3, -0.08, 0.33, 0.5), (2.9, -0.12, 0.37, 0.58)]
    rings = [ring_y(y, cl + dl + lean * (2.5 - y) / 2.0, hl, hw, n=8, cx=cx) for y, dl, hw, hl in spec]
    return loft('leg', rings, cap1=False, tag='hind' if hind else 'front')


def figure(wing_sides=(-1, 1), plinth=True, front_together=False, front_lean=0.0,
           wing_inset=0.0, wing_thick=0.055, wing_inner=None):
    """wing_inner: if set, every feather is solid from its outer face back to this design x
    (towards the body's centre line), so the wing reads as one thick mass."""
    """The lamassu, head at L=0, walking towards -L. Returns a list of Mesh."""
    m = []
    if plinth:
        m.append(box('plinth', -0.95, 0.95, 0.0, 0.38, -0.15, 6.15))
        m.append(box('plinth', -0.95, 0.95, 0.38, 0.5, -0.15, 6.15, skip=('-y',), top=(0.08, 0.08, 0.08, 0.08)))

    # legs, striding
    if front_together:
        # standing square on, as the gateway lamassu are seen from the front
        m.append(leg(-0.32, 1.3, False, front_lean))
        m.append(leg(0.32, 1.3, False, front_lean))
    else:
        m.append(leg(-0.34, 1.1, False))
        m.append(leg(0.34, 1.6, False))
    m.append(leg(-0.32, 4.55, True))
    m.append(leg(0.32, 5.0, True))

    # body barrel: deep chest, waist, haunch
    spec = [(0.5, 3.15, 0.55, 0.36), (0.75, 3.0, 0.95, 0.54), (1.3, 2.92, 1.0, 0.65),
            (2.2, 2.82, 0.88, 0.67), (3.2, 2.78, 0.8, 0.65), (4.2, 2.84, 0.84, 0.65),
            (4.9, 2.9, 0.85, 0.64), (5.35, 2.96, 0.7, 0.53), (5.56, 3.0, 0.42, 0.3)]
    m.append(loft('body', [ring_l(l, cy, hh, hw, n=12) for l, cy, hh, hw in spec]))

    # chest rising into the neck
    spec = [(2.6, 0.95, 0.46, 0.5), (3.4, 0.85, 0.44, 0.5), (4.0, 0.8, 0.36, 0.42), (4.45, 0.72, 0.3, 0.34)]
    m.append(loft('chest', [ring_y(y, cl, hl, hw, n=10) for y, cl, hl, hw in spec], cap0=False))

    # head: rounded all round, narrowing to the face at the front
    spec = [(0.09, 4.77, 0.24, 0.17), (0.13, 4.75, 0.33, 0.25), (0.2, 4.75, 0.39, 0.31),
            (0.32, 4.76, 0.42, 0.36), (0.55, 4.77, 0.43, 0.38), (0.8, 4.77, 0.42, 0.37),
            (0.95, 4.77, 0.37, 0.31), (1.03, 4.77, 0.28, 0.22)]
    m.append(loft('head', [ring_l(l, cy, hh, hw, n=16, e=2.3) for l, cy, hh, hw in spec]))

    # straight Assyrian nose
    B, T = (0.0, 4.95, 0.095), (0.0, 4.6, -0.02)
    lb, rb = (-0.075, 4.57, 0.1), (0.075, 4.57, 0.1)
    m.append(wedge('nose', [[B, T, lb], [B, rb, T], [lb, T, rb]], (0.0, 4.75, 0.2)))

    # brow ridge, a shallow arch over each eye
    for s in (-1, 1):
        # the two halves meet in the middle: one continuous brow
        pts = [(0.0, 4.905, 0.08), (s * 0.145, 4.94, 0.1), (s * 0.255, 4.89, 0.175)]
        m.append(tube('brow', pts, 0.022, n=5))

    # curled moustache
    m.append(box('moustache', -0.17, 0.17, 4.5, 4.575, 0.03, 0.13, top=(0.03, 0.03, 0.02, 0)))
    for s in (-1, 1):
        m.append(ellipsoid('moustache', (s * 0.2, 4.53, 0.1), (0.05, 0.045, 0.045), seg=6, rings=3, tag='end'))

    # beard: stepped tiers of curls, squared off at the bottom
    tiers = [(4.56, 4.3, 0.3, 0.07, 0.55), (4.3, 4.0, 0.32, 0.03, 0.5), (4.0, 3.7, 0.32, 0.01, 0.48),
             (3.7, 3.4, 0.31, 0.0, 0.46), (3.4, 3.12, 0.3, 0.01, 0.44)]
    for i, (yt, yb, hw, lf, lb2) in enumerate(tiers):
        m.append(box('beard', -hw, hw, yb, yt, lf, lb2, top=(0.02, 0.02, 0.035, 0), tag=i, skip=('+l',)))
    # cheek beard climbing up to the ears
    for s in (-1, 1):
        x0, x1 = sorted((s * 0.24, s * 0.38))
        m.append(box('beard', x0, x1, 4.35, 4.72, 0.16, 0.62, top=(0.02, 0.02, 0.08, 0.02), tag='cheek'))

    # ears and earrings
    for s in (-1, 1):
        x0, x1 = sorted((s * 0.36, s * 0.42))
        m.append(box('ear', x0, x1, 4.6, 4.88, 0.56, 0.7, top=(0, 0, 0.02, 0.02)))
        m.append(ellipsoid('earring', (s * 0.4, 4.52, 0.63), (0.035, 0.05, 0.035), seg=6, rings=3))

    # hair falling behind the ears, ending in big curls at the shoulders
    m.append(box('hair', -0.4, 0.4, 4.05, 5.05, 0.7, 1.12, top=(0.02, 0.02, 0.0, 0.04), skip=('-y',)))
    for s in (-1, 1):
        m.append(ellipsoid('curl', (s * 0.3, 3.98, 0.92), (0.16, 0.2, 0.2), seg=8, rings=4))
    m.append(ellipsoid('curl', (0.0, 3.98, 1.0), (0.2, 0.18, 0.16), seg=8, rings=4))

    # crown: an oval drum sitting low on the head, with two raised horn bands
    cx, cl = CROWN_C
    rx, rl = CROWN_R
    y0, y1 = CROWN_Y
    n = 16

    def oval(y, grow=0.0):
        return [(cx + (rx + grow) * math.cos(2 * math.pi * i / n), y, cl + (rl + grow) * math.sin(2 * math.pi * i / n))
                for i in range(n)]

    m.append(loft('crown', [oval(y0), oval(y1, 0.04)], cap0=False))
    # bands: gold base band, two pairs of horns rising towards the back, top rim
    def band(part, yc, h, rise, grow=0.03):
        bot, top, ibot, itop = [], [], [], []
        for i in range(n):
            a = 2 * math.pi * i / n
            yy = yc + rise * math.sin(a)  # sin(a) > 0 is the back of the crown (+L)
            for lst, y, g in ((bot, yy - h / 2, grow), (top, yy + h / 2, grow),
                              (itop, yy + h / 2, -0.005), (ibot, yy - h / 2, -0.005)):
                gg = g + (yy - y0) / (y1 - y0) * 0.04
                lst.append((cx + (rx + gg) * math.cos(a), y, cl + (rl + gg) * math.sin(a)))
        return loft(part, [ibot, bot, top, itop], cap0=False, cap1=False,
                    centres=[(cx, yc, cl)] * 4)

    m.append(band('rim', y0 + 0.04, 0.08, 0.0))
    for k in range(2):
        m.append(band('horn', 5.13 + k * 0.15, 0.055, 0.11))
    m.append(band('rim', y1 - 0.03, 0.07, 0.0, grow=0.035))

    # wings: overlapping curved feathers, each bowing out and lifting to a rounded tip,
    # with a curved shell of small covert feathers over the front
    for s in wing_sides:
        for r in range(WING_ROWS):
            m.append(feather_row(r, s, wing_inset, wing_thick, wing_inner))
        m.append(covert_shell(s, wing_inset, 0.045 + (wing_thick - 0.055) * 0.8, wing_inner))
        # shoulder, where the wing grows out of the body
        x0, x1 = sorted((s * 0.5, s * 0.76))
        m.append(box('covert', x0, x1, 2.5, 3.5, 0.75, 1.6, top=(0.05, 0.05, 0.15, 0.25), tag='shoulder'))

    # tail hanging from the rump, braided tuft at the end
    path = [(0.0, 3.3, 5.4), (0.0, 3.25, 5.58), (0.0, 2.95, 5.7), (0.0, 2.45, 5.74), (0.0, 1.95, 5.7), (0.0, 1.62, 5.65)]
    m.append(tube('tail', path, [0.08, 0.075, 0.07, 0.065, 0.065, 0.07], n=6))
    m.append(ellipsoid('tuft', (0.0, 1.38, 5.65), (0.11, 0.27, 0.11), seg=6, rings=4))

    # saddle cloth and fringe, raised slightly off the flank
    for s in (-1, 1):
        x0, x1 = sorted((s * 0.62, s * 0.69))
        m.append(box('saddle', x0, x1, 2.95, 3.58, 3.65, 4.3, top=(0, 0, 0, 0)))
    return m


# ---------------------------------------------------------------- painting

def h2(a, b, c=0):
    """Deterministic hash noise in [0,1)."""
    n = (a * 374761393 + b * 668265263 + c * 2147483647) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65536.0


def frac(v): return v - math.floor(v)


def beads(u, v, sp=0.1, r=0.38):
    fu = frac(u / sp) - 0.5
    fv = v / sp - 0.5
    return fu * fu + fv * fv < r * r


def curls(u, v, sp=0.085):
    """Tight spiral curls in offset rows. Returns (role, shade) for hair."""
    row = math.floor(v / sp)
    uu = u / sp + (0.5 if row % 2 else 0.0)
    fu = frac(uu) - 0.5
    fv = frac(v / sp) - 0.5
    d = math.hypot(fu, fv)
    if d < 0.12:
        return 'hair', 0.2
    if d < 0.44:
        a = math.atan2(fv, fu)
        sp_ = frac(a / (2 * math.pi) + d * 2.2)
        return 'hair', 0.9 if sp_ < 0.45 else 0.1
    return 'hair', -0.7


def strands(u, v):
    """Wavy strands of hair running downwards."""
    w = frac(u * 22 + math.sin(v * 18) * 0.25)
    return 'hair', 0.5 if w < 0.4 else (-0.4 if w > 0.8 else 0.1)


def scales(l, y):
    """Small rounded covert feathers near the shoulder, like overlapping scales."""
    row = math.floor(y / 0.15)
    uu = l / 0.17 + (0.5 if row % 2 else 0)
    fu = frac(uu) - 0.5
    fv = frac(y / 0.15)
    # each scale has a rounded lower edge overlapping the row below
    edge = 0.1 + 1.2 * fu * fu
    if fv < edge:
        return 'deepblue', -0.5 if fv < edge - 0.08 else -0.1
    col = ('sky', 'teal', 'sky')[(math.floor(uu) + row) % 3]
    return col, 0.5 if fv > 0.75 else (0.2 if fv > 0.45 else 0)


def paint(part, tag, p, n):
    """Returns (role, shade) for a texel at design position p with face normal n."""
    x, y, l = p
    ax = abs(x)
    side = abs(n[0]) > 0.55
    front = n[2] < -0.55
    up = n[1] > 0.6
    down = n[1] < -0.6

    if part == 'plinth':
        if up:
            return 'plinth', 0.3
        if 0.36 < y < 0.39:
            return 'plinth', -1
        return 'plinth', 0.5 if y > 0.4 else 0

    if part == 'leg':
        if y < 0.8:
            sh = 0.3 if y > 0.62 else 0
            if y > 0.75:
                sh = -1
            return 'hoof', sh
        if y < 0.95 and n[2] > 0.3:
            return curls(x * 1.3, y, 0.07)  # fetlock tuft
        if tag == 'hind' and 2.0 < y and side:
            # thigh muscle line
            if abs((l - 4.7 - (0.4 if x > 0 else 0)) + (y - 2.0) * 0.5) < 0.025:
                return 'ivory', -0.8
        sh = 0
        if 1.42 < y < 1.48:
            sh = -0.6
        if side and 1.0 < y < 1.4 and frac(l * 11) < 0.15:
            sh = -0.4
        return 'ivory', sh

    if part == 'body':
        if down:
            return 'ivory', -0.3
        # beaded fringe along the belly line
        if y < 2.2 and 0.9 < l < 4.4:
            return ('bead', 0) if beads(l, y - 2.06, 0.1) else ('ivory', -0.8)
        # beaded haunch arc
        dh = math.hypot(l - 4.75, (y - 2.6) * 1.2)
        if side and 0.5 < dh < 0.62 and l < 5.3 and y > 2.15:
            return ('bead', 0) if frac(math.atan2(y - 2.6, l - 4.75) * 6) < 0.6 else ('ivory', -0.8)
        # beaded cord round the chest, behind the front legs
        if 1.42 < l < 1.54 and y < 3.6:
            return ('bead', 0) if beads(y, l - 1.42, 0.1) else ('ivory', -0.8)
        # ribs and flank folds
        if side and 2.35 < y < 3.35 and 2.0 < l < 3.6:
            if frac(l * 4.2 + (y - 2.8) * 0.3) < 0.14:
                return 'ivory', -0.7
        if up:
            return 'ivory', 0.35
        return 'ivory', 0.1 if y > 3.3 else 0

    if part == 'chest':
        if front or n[2] < -0.3:
            # long beaded necklace
            if abs(y - 3.0 - ax * 0.6) < 0.05:
                return ('bead', 0) if beads(x, y - 2.95 - ax * 0.6, 0.09) else ('gold', 0)
        return 'ivory', 0.2 if front else 0

    if part == 'saddle':
        if y < 3.06:
            return ('bead', 0) if beads(l, y - 2.95, 0.1) else ('ivory', -0.8)
        if frac(l * 16) < 0.5:
            return 'gold', 0.2
        return 'bead', -0.2

    if part == 'nose':
        if n[1] < -0.5:
            return 'skin', -0.9
        return 'skin', 0.35 if n[2] < -0.6 else -0.15

    if part == 'brow':
        # herringbone hatching
        return ('hair', 0.4) if frac((ax * 40) + (y * 40)) < 0.5 else ('hair', -0.2)

    if part == 'moustache':
        if tag == 'end':
            return curls(x + l, y, 0.06)
        return 'hair', 0.4 if frac(y * 70 + ax * 8) < 0.5 else -0.3

    if part == 'head':
        if n[2] < -0.3 and y < 5.0 and abs(n[0]) < 0.8:
            return face(x, y, l)
        if side and l < 0.55 and 4.55 < y < 5.0:
            # temple and cheek, shading towards the hairline
            return 'skin', -0.1 - max(0.0, l - 0.4) * 2
        if y > 4.98:
            return curls(x + l, y, 0.06)
        return strands(x if not side else l, y)

    if part == 'beard':
        if tag == 'cheek':
            return curls(l if side else x, y, 0.075)
        u = x if (front or up) else l
        if up:
            return 'hair', -0.5
        # gold rings at two of the tier joins
        if tag in (1, 3) and y > [4.56, 4.3, 4.0, 3.7, 3.4][tag] - 0.045:
            return 'gold', 0.3 if frac(u * 25) < 0.5 else -0.2
        return curls(u, y, 0.08)

    if part == 'hair':
        if y < 4.4:
            return curls(x if not side else l, y, 0.08)
        return strands(x if not side else l, y)

    if part == 'curl':
        u = math.atan2(l - 0.95, x) * 0.2
        return curls(u + x * 0.5, y, 0.07)

    if part == 'ear':
        if side and abs(y - 4.74) < 0.06 and abs(l - 0.63) < 0.025:
            return 'skin', -0.9
        return 'skin', -0.2

    if part == 'earring':
        return 'gold', 0.4 if y > 4.52 else -0.1

    if part == 'crown':
        if up:
            return 'crownblue', -0.3
        # rosettes between the horn bands
        a = math.atan2((l - CROWN_C[1]) / CROWN_R[1], x / CROWN_R[0])
        u = a * 0.45
        ru = frac(u / 0.13) - 0.5
        rv = (y - 5.47 - 0.03 * math.sin(a)) / 0.13
        d = math.hypot(ru, rv)
        if d < 0.13:
            return 'gold', 0.3
        if d < 0.36:
            aa = math.atan2(rv, ru)
            return ('white', 0) if math.cos(aa * 8) > -0.2 else ('crownblue', 0.3)
        return 'crownblue', 0

    if part in ('horn', 'rim'):
        if up:
            return 'gold', 0.6
        if down:
            return 'gold', -0.6
        if part == 'horn':
            return 'gold', 0.3 if frac(y * 60) < 0.5 else 0
        return ('gold', 0.2) if frac(math.atan2(l - CROWN_C[1], x) * 6) < 0.85 else ('gold', -0.6)

    if part == 'covert':
        if tag == 'shoulder':
            return scales(l * 0.9, y)
        if not side:
            # thin edges of the shell: same colours as the scales so they don't draw a line
            role, _ = scales(l, y)
            return ('sky' if role == 'deepblue' else role), -0.15
        return scales(l, y)

    if part == 'wing':
        r = tag
        y0 = 2.62 + r * ROW_H
        ty = (y - y0) / (ROW_H + 0.03)
        lf, lb = wing_row(r)
        role = 'slate' if l < lf + 1.25 else 'gold'
        if l < lf + 0.85:
            return scales(l, y)
        if not side:
            return role, -0.6
        if ty < 0.08 or ty > 0.93:
            return role, -1  # gap between feathers
        if abs(ty - 0.55) < 0.05:
            return role, -0.45  # quill
        # barbs angled back from the quill
        if frac((l - lf) * 18 + (ty - 0.55) * 2.0 * (1 if ty > 0.55 else -1)) < 0.18:
            return role, -0.25
        return role, 0.3 if ty > 0.55 else 0.05

    if part == 'tail':
        return 'ivory', 0.1 if side else -0.15

    if part == 'tuft':
        # braided
        b = frac(y * 9 + (0.5 if frac(math.atan2(l - 5.65, x) / math.pi * 2) < 0.5 else 0))
        return 'hair', 0.5 if b < 0.4 else -0.4

    return 'ivory', 0


EYE_C = (0.14, 4.805)


def almond_eye(dx, dy, w=0.075, h=0.03):
    """Role for an almond shaped eye, dx/dy from its centre. None if outside."""
    u = dx / w
    if abs(u) >= 1:
        return None
    lid = h * (1 - u * u) ** 0.8
    # crease of the upper eyelid, a little above the eye
    if 0 < dy and abs(dy - (lid + 0.018)) < 0.004 and abs(u) < 0.85:
        return 'crease', 0
    if abs(dy) > lid + 0.008:
        return None
    if abs(dy) > lid - 0.004 or abs(u) > 0.9:
        # lid: a soft line, heavier on the upper lid, like a carved groove
        return 'eye', 0 if dy > 0 else 0.5
    # the eye itself: one plain shade, a little lighter than its outline (painted)
    # or the stone colour (sandstone)
    return 'eyeball', 0


def face(x, y, l):
    ax = abs(x)
    if y > 4.99:
        return curls(x, y, 0.055)  # curls of hair under the crown
    # eyebrows: thick arched, hatched, not joined in the middle
    # monobrow: arched over each eye, joined across the bridge of the nose
    yb = 4.915 - 3.2 * (ax - EYE_C[0]) ** 2
    if ax < 0.255 and abs(y - yb) < 0.022:
        return ('hair', 0.3) if frac(ax * 45 + y * 30) < 0.5 else ('hair', -0.2)
    e = almond_eye(ax - EYE_C[0], y - EYE_C[1])
    if e:
        return e
    # under-eye fold and cheek shading
    if abs(y - (EYE_C[1] - 0.05 - 2 * (ax - EYE_C[0]) ** 2)) < 0.006 and EYE_C[0] - 0.055 < ax < EYE_C[0] + 0.065:
        return 'skin', -0.6
    if y < 4.6:
        return curls(x, y, 0.07)
    return 'skin', -0.25 if ax > 0.2 else 0


# ---------------------------------------------------------------- palettes

PAINTED = {
    'ivory': (226, 219, 201), 'skin': (226, 208, 180), 'bead': (52, 86, 148),
    'gold': (219, 166, 66), 'slate': (104, 100, 124), 'sky': (126, 178, 204),
    'teal': (138, 206, 200), 'deepblue': (46, 72, 120), 'hair': (36, 40, 58),
    'eye': (88, 80, 76), 'white': (236, 232, 220), 'eyeball': (116, 106, 100),
    'eyelid': (214, 194, 166), 'crease': (196, 172, 144),
    'crownblue': (38, 58, 108), 'hoof': (112, 98, 88), 'plinth': (48, 46, 50),
}
# sandstone: everything is the same stone, details carved in light and shadow
SAND_BASE = (220, 195, 158)
SANDSTONE = {
    'ivory': SAND_BASE, 'skin': (226, 202, 166), 'bead': (206, 178, 138),
    'gold': (228, 204, 168), 'slate': (214, 188, 150), 'sky': (222, 197, 161),
    'teal': (210, 184, 146), 'deepblue': (176, 146, 106), 'hair': (200, 170, 130),
    'eye': (184, 154, 114), 'white': (230, 208, 174), 'eyeball': (226, 202, 166),
    'eyelid': (226, 202, 166), 'crease': (226, 202, 166),
    'crownblue': (206, 179, 140), 'hoof': (196, 168, 128), 'plinth': (212, 186, 148),
}


def load_tex(name):
    return Image.open(os.path.join(BLOCK_TEX, name)).convert('RGB')


BASE_TEX = load_tex('polished_sandstone.png')  # every plinth and ledge, painted or not


def inner_tex(img, u, v):
    """Sample a 32px block texture at a design position, using only its inner 28x28
    texels mirrored back and forth, so its darker edge rows don't draw a grid of lines."""
    def fold(t):
        i = int(math.floor(t * PX)) % 56
        return 2 + (i if i < 28 else 55 - i)
    return img.getpixel((fold(u), fold(-v)))


class Painter:
    def __init__(self, palette, shade_k, grain_k, tex=None):
        """tex: a block texture to use as the surface, tinted per role (palette colour
        relative to SAND_BASE), instead of flat palette colours with noise."""
        self.pal = palette
        self.shade_k = shade_k
        self.grain_k = grain_k
        self.tex = tex

    def colour(self, part, tag, p, n, dens):
        axis = max(range(3), key=lambda i: abs(n[i]))
        u, v = [(p[2], p[1]), (p[0], p[2]), (p[0], p[1])][axis]
        if part == 'plinth':
            tx = int(math.floor(u * PX)) % 32
            ty = (-int(math.floor(v * PX)) - 1) % 32
            c = BASE_TEX.getpixel((tx, ty))
            _, shade = paint(part, tag, p, n)
            k = 1 + 0.17 * shade
            return tuple(max(0, min(255, int(ch * k))) for ch in c)
        role, shade = paint(part, tag, p, n)
        c = self.pal[role]
        if self.tex is not None:
            t = inner_tex(self.tex, u, v)
            k = 1 + self.shade_k * shade
            return tuple(max(0, min(255, int(t[i] * c[i] / SAND_BASE[i] * k))) for i in range(3))
        g = h2(int(math.floor(u * dens)) & 0xFFFF, int(math.floor(v * dens)) & 0xFFFF, axis)
        g2 = h2(int(math.floor(u * PX / 3)) & 0xFFFF, int(math.floor(v * PX / 3)) & 0xFFFF, axis + 7)
        k = (1 + self.shade_k * shade) * (1 + ((g - 0.5) * 0.10 + (g2 - 0.5) * 0.06) * self.grain_k)
        return tuple(max(0, min(255, int(ch * k))) for ch in c)


# ---------------------------------------------------------------- build

def layout(poly, nrm, dens):
    """2D coordinates (in texels) of a polygon's points on its own plane."""
    e1 = norm(sub(poly[1], poly[0]))
    e2 = cross(nrm, e1)
    pts2 = [(dot(sub(p, poly[0]), e1) * dens, dot(sub(p, poly[0]), e2) * dens) for p in poly]
    return pts2


def bary(p, a, b, c):
    v0 = (b[0] - a[0], b[1] - a[1])
    v1 = (c[0] - a[0], c[1] - a[1])
    v2 = (p[0] - a[0], p[1] - a[1])
    d = v0[0] * v1[1] - v1[0] * v0[1]
    if abs(d) < 1e-12:
        return None
    w1 = (v2[0] * v1[1] - v1[0] * v2[1]) / d
    w2 = (v0[0] * v2[1] - v2[0] * v0[1]) / d
    return (1 - w1 - w2, w1, w2)


def build(name, meshes, painter, transform, keep=None):
    faces = []  # (part, tag, poly, normal, density, geometry transform)
    for m in meshes:
        dens = FINE if m.part in FINE_PARTS else PX
        tf = (lambda c, pre=m.pre: transform(pre(c))) if m.pre else transform
        for poly, _ in m.polys:
            if keep and not keep([tf(c) for c in poly]):
                continue
            faces.append((m.part, m.tag, poly, newell(poly), dens, tf))

    # lay out and pack
    pad = 2
    rects = []
    for i, (part, tag, poly, nrm, dens, _) in enumerate(faces):
        p2 = layout(poly, nrm, dens)
        minx = min(p[0] for p in p2)
        maxy = max(p[1] for p in p2)
        w = max(1, math.ceil(max(p[0] for p in p2) - minx - 1e-6))
        h = max(1, math.ceil(maxy - min(p[1] for p in p2) - 1e-6))
        # local texel coords: x right from minx, y down from maxy
        loc = [(p[0] - minx, maxy - p[1]) for p in p2]
        rects.append((i, w, h, loc))
    order = sorted(rects, key=lambda r: (-r[2], -r[1]))
    x = y = shelf = 0
    pos = {}
    for i, w, h, loc in order:
        if x + w + 2 * pad > ATLAS_W:
            x = 0
            y += shelf
            shelf = 0
        pos[i] = (x + pad, y + pad)
        x += w + 2 * pad
        shelf = max(shelf, h + 2 * pad)
    total_h = y + shelf
    H = 64
    while H < total_h:
        H *= 2
    img = Image.new('RGBA', (ATLAS_W, H), (0, 0, 0, 0))
    px = img.load()

    obj_v, obj_vt, obj_vn, obj_f = [], [], [], []
    for i, w, h, loc in rects:
        part, tag, poly, nrm, dens, tf = faces[i]
        x0, y0 = pos[i]
        tris = [(0, 1, 2)] + ([(0, 2, 3)] if len(poly) == 4 else [])
        for j in range(-pad, h + pad):
            for k in range(-pad, w + pad):
                q = (k + 0.5, j + 0.5)
                best = None
                for t in tris:
                    b = bary(q, loc[t[0]], loc[t[1]], loc[t[2]])
                    if b is None:
                        continue
                    score = min(b)
                    if best is None or score > best[0]:
                        best = (score, t, b)
                if best is None:
                    continue
                _, t, b = best
                if best[0] < -0.5:
                    # far outside a sliver: clamp so we paint something sensible
                    b = tuple(max(0.0, c) for c in b)
                    s = sum(b) or 1
                    b = tuple(c / s for c in b)
                p = add(add(mul(poly[t[0]], b[0]), mul(poly[t[1]], b[1])), mul(poly[t[2]], b[2]))
                c = painter.colour(part, tag, p, nrm, dens)
                xx, yy = x0 + k, y0 + j
                if 0 <= xx < ATLAS_W and 0 <= yy < H:
                    px[xx, yy] = c + (255,)
        tq = [tf(c) for c in poly]
        # which way is out after the transform (a squash keeps the side, not the angle)
        tn = norm(sub(tf(add(poly[0], nrm)), tf(poly[0])))
        idx = list(range(len(poly)))
        # winding: keep the transformed polygon facing along the transformed normal
        tn_true = newell(tq)
        if dot(tn_true, tn) < 0:
            tn_true = mul(tn_true, -1)
        if dot(newell(tq), tn) < 0:
            idx.reverse()
        if len(idx) == 3:
            idx.append(idx[2])  # Minecraft wants quads; repeat the last point
        vi = []
        for o in idx:
            obj_v.append(tq[o])
            obj_vt.append(((x0 + loc[o][0]) / ATLAS_W, 1 - (y0 + loc[o][1]) / H))
            vi.append(len(obj_v))
        obj_vn.append(tn_true if length(tn_true) > 0.5 else tn)
        obj_f.append((vi, len(obj_vn)))

    os.makedirs(TEX_DIR, exist_ok=True)
    img.save(os.path.join(TEX_DIR, name + '.png'))
    with open(os.path.join(MODEL_DIR, name + '.mtl'), 'w', newline='\n') as f:
        f.write('# generated by tools/lamassu/gen_lamassu.py\n\n')
        f.write(f'newmtl {name}\nmap_Kd babylonmod:block/lamassu/{name}\n')
    with open(os.path.join(MODEL_DIR, name + '.obj'), 'w', newline='\n') as f:
        f.write('# generated by tools/lamassu/gen_lamassu.py\n')
        f.write(f'mtllib {name}.mtl\no {name}\n')
        for v in obj_v:
            f.write('v %.4f %.4f %.4f\n' % v)
        for vt in obj_vt:
            f.write('vt %.6f %.6f\n' % vt)
        for vn in obj_vn:
            f.write('vn %.4f %.4f %.4f\n' % vn)
        f.write(f'usemtl {name}\ns off\n')
        for vi, ni in obj_f:
            f.write('f ' + ' '.join(f'{a}/{a}/{ni}' for a in vi) + '\n')
    # Special Model Loader reads only a top-level "particle"; textures.particle is ignored
    particle = 'babylonmod:block/lamassu/' + name
    model = {"parent": "special-model-loader:builtin/obj", "particle": particle, "loader": "forge:obj",
             "flip_v": True, "ambientocclusion": True,
             "model": f"babylonmod:models/block/decoration/{name}.obj", "textures": {"particle": particle}}
    with open(os.path.join(MODEL_DIR, name + '.json'), 'w', newline='\n') as f:
        f.write(json.dumps(model, indent=2) + '\n')
    print(f'{name}: {len(faces)} faces, atlas {ATLAS_W}x{H}')


def standalone_transform(p):
    # head points north (-z) when facing=south, so the statue faces the player who placed it
    x, y, l = p
    return (0.5 - x, y, 0.5 + (l - 3.0))


# The relief is the standalone statue set into a wall, for lining a doorway or passage like
# the Assyrian gateway lamassu. The block replaces a wall block at the doorway corner: the head
# is at the block and the body runs back along the wall. The statue's centre line sits on the
# wall face (the far face of the block), so from the side its far half is inside the wall and
# it reads as a relief, while from the front, past the end of the wall, it is the full statue.
RELIEF_CENTRE_Z = 1.0


def relief_transform(p):
    # head at the placed block, body running west when facing=south
    x, y, l = p
    return (0.5 + (0.55 - l), y, RELIEF_CENTRE_Z - x)


def wing_into_wall(q):
    """Gateway version: the wing sinks back towards the wall (design x = 0) as it rises,
    so its upper feathers lie almost flat on the wall like a carved relief."""
    x, y, l = q
    t = min(1.0, max(0.0, (y - 3.5) / 1.7))
    t = t * t * (3 - 2 * t)
    return (x * (1 - 0.8 * t), y, l)


def relief_meshes():
    # front legs lean forward so the hooves stand clear of the wall's corner; the wing is
    # solid back to just in front of the wall, so it blends into the body and the wall
    ms = figure(front_together=True, front_lean=-0.45, wing_inset=0.1, wing_inner=0.06)
    for m in ms:
        if m.part == 'wing' or (m.part == 'covert' and m.tag != 'shoulder'):
            m.pre = wing_into_wall
    return ms


def main():
    variants = [
        ('lamassu_painted', Painter(PAINTED, 0.16, 0.35)),
        ('lamassu', Painter(SANDSTONE, 0.19, 1.0, tex=BASE_TEX)),
    ]
    for base, painter in variants:
        build(base, figure(), painter, standalone_transform)
        build(base.replace('lamassu', 'lamassu_relief'), relief_meshes(), painter, relief_transform)


if __name__ == '__main__':
    main()
