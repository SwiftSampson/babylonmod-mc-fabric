"""
A picture of a proposed date palm crown next to the one the mod has now. Preview only: it writes
palm_preview.png beside itself and touches nothing in the mod.

The proposal keeps the blocks as they are (one palm_leaves block on a column of palm_trunk), so
it would apply to every tree already standing.
"""
import math
import os
import random

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.abspath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'babylonmod'))
TEX = os.path.join(ASSETS, 'textures', 'block')
SKY = (196, 214, 232)


# ---------------------------------------------------------------- little vector helpers

def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def add(a, b): return (a[0] + b[0], a[1] + b[1], a[2] + b[2])
def mul(a, k): return (a[0] * k, a[1] * k, a[2] * k)
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def norm(a):
    l = math.sqrt(a[0] ** 2 + a[1] ** 2 + a[2] ** 2) or 1.0
    return (a[0] / l, a[1] / l, a[2] / l)


# ---------------------------------------------------------------- textures

def noise(x, y, s=0):
    return random.Random(x * 7919 + y * 104729 + s * 31337).random()


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


FROND_L, FROND_W = 64, 8          # half a frond: the midrib along row 0, leaflets out to row 7


def frond_half(dark, mid, rib, seed):
    """Half of a feather frond. Leaflets run the whole length, slanting towards the tip."""
    img = Image.new('RGBA', (FROND_L, FROND_W), (0, 0, 0, 0))
    px = img.load()
    for x in range(FROND_L):
        t = x / (FROND_L - 1)
        # short spines by the trunk, full width by a third of the way, a long taper to the tip
        reach = FROND_W * (0.30 + 0.70 * min(1, t / 0.30)) if t < 0.30 else FROND_W * (1.0 - 0.80 * ((t - 0.30) / 0.70) ** 1.75)    # a narrow tip, not quite a point
        for v in range(FROND_W):
            if v >= reach:
                continue
            leaflet = int(x - v * 0.9)
            if v >= max(3, reach * 0.6) and leaflet % 3 == 0:
                continue                                    # the gaps between leaflets
            if t < 0.12 and v >= 1 and x % 3 != 0:
                continue                                    # bare stalk with spines
            c = mix(mid, dark, min(1, v / FROND_W + 0.25 * noise(leaflet, 0, seed)))
            if v == 0:
                c = rib
            elif v == 1:
                c = mix(rib, mid, 0.6)
            k = 0.9 + 0.2 * noise(x, v, seed)
            px[x, v] = tuple(min(255, int(ch * k)) for ch in c) + (255,)
    return img


def scales(light, mid, dark, seed, size=32, cell=8):
    """Rows of old leaf bases, each row half a step along from the one below."""
    img = Image.new('RGBA', (size, size))
    px = img.load()
    for y in range(size):
        row = y // cell
        for x in range(size):
            lx = (x + (cell // 2 if row % 2 else 0)) % cell
            ly = y % cell
            d = abs(lx - (cell - 1) / 2) / (cell / 2)
            edge = cell * (1 - 0.75 * d)                    # the pointed lower rim of this leaf base
            if ly >= edge:
                c = dark
            elif ly >= edge - 1.2:
                c = mix(mid, dark, 0.55)
            else:
                c = mix(light, mid, ly / cell)
            k = 0.88 + 0.24 * noise(x, y, seed)
            px[x, y] = tuple(min(255, int(ch * k)) for ch in c) + (255,)
    return img


def dates(seed):
    """A hanging bunch: orange strands from the stalk, thick with fruit lower down."""
    w, h = 16, 26
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(seed)
    for s in range(7):
        x = 8.0
        drift = (s - 3) * 0.33
        for y in range(h - rnd.randint(0, 4)):
            x += drift * (1.0 if y < 9 else 0.25)
            xi = int(round(x))
            if 0 <= xi < w:
                px[xi, y] = (214, 150, 52, 255)
                if y > 7:
                    for dx in (-1, 0, 1):
                        if 0 <= xi + dx < w and rnd.random() < 0.72:
                            px[xi + dx, y] = rnd.choice([(176, 92, 34), (198, 118, 40), (150, 70, 30), (214, 140, 48)]) + (255,)
    return img


def new_textures():
    green = frond_half((54, 78, 52), (92, 120, 78), (158, 168, 104), 1)
    young = frond_half((70, 98, 58), (116, 142, 86), (176, 184, 112), 2)
    old = frond_half((48, 68, 48), (78, 104, 70), (138, 150, 96), 3)
    dead = frond_half((112, 86, 52), (158, 128, 80), (186, 160, 108), 4)
    boot = scales((172, 138, 96), (140, 106, 70), (92, 68, 46), 5)
    trunk = scales((146, 124, 98), (122, 100, 78), (88, 70, 54), 6)
    return {'green': green, 'young': young, 'old': old, 'dead': dead, 'boot': boot, 'trunk': trunk,
            'dates': dates(7), 'stalk': Image.new('RGBA', (4, 4), (214, 150, 52, 255))}


# ---------------------------------------------------------------- geometry

def quad(faces, tex, pts, uvs):
    faces.append((pts, uvs, tex))


def box(faces, tex, x0, y0, z0, x1, y1, z1, u=16, v=32):
    """A column: four sides, with the texture repeating once every block of height."""
    for (ax, az), (bx, bz) in (((x0, z0), (x1, z0)), ((x1, z0), (x1, z1)), ((x1, z1), (x0, z1)), ((x0, z1), (x0, z0))):
        y = y0
        while y < y1 - 1e-6:
            top = min(y1, math.floor(y + 1 + 1e-6))
            va, vb = (1 - (top - math.floor(y))) * v, (1 - (y - math.floor(y))) * v
            quad(faces, tex, [(ax, y, az), (bx, y, bz), (bx, top, bz), (ax, top, az)], [(0, vb), (u, vb), (u, va), (0, va)])
            y = top
    quad(faces, tex, [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], [(0, 0), (u, 0), (u, u), (0, u)])


def frond(faces, tex, origin, azimuth, rise, droop, length, half=0.43, tilt=28, segments=5):
    """One feather frond: a spine that leaves the crown at `rise` degrees and bends down by `droop`, with a leaf blade either side set in a shallow V."""
    ca, sa = math.cos(math.radians(azimuth)), math.sin(math.radians(azimuth))
    side = (-sa, 0, ca)
    spine = [origin]
    frames = []
    for i in range(segments + 1):
        pitch = math.radians(rise - droop * (i / segments) ** 1.3)
        t = (ca * math.cos(pitch), math.sin(pitch), sa * math.cos(pitch))
        frames.append(norm(cross(t, side)))
        if i < segments:
            spine.append(add(spine[-1], mul(t, length / segments)))
    ct, st = math.cos(math.radians(tilt)), math.sin(math.radians(tilt))
    for i in range(segments):
        u0, u1 = FROND_L * i / segments, FROND_L * (i + 1) / segments
        for sign in (1, -1):
            e0 = add(spine[i], add(mul(side, sign * half * ct), mul(frames[i], half * st)))
            e1 = add(spine[i + 1], add(mul(side, sign * half * ct), mul(frames[i + 1], half * st)))
            quad(faces, tex, [spine[i], spine[i + 1], e1, e0], [(u0, 0), (u1, 0), (u1, FROND_W), (u0, FROND_W)])


def date_palm(tx, seed, fruit, scale=1.0):
    """The proposed crown, for the block above the last trunk block (its corner at the origin)."""
    rnd = random.Random(seed)
    faces = []
    c = 0.5
    # the thick collar of cut leaf bases, down over the top of the trunk
    box(faces, tx['boot'], c - 0.31, -0.55, c - 0.31, c + 0.31, 0.62, c + 0.31, u=20)
    tiers = [  # texture, fronds, height in the block, rise, droop, length
        ('young', 6, 0.70, 68, 30, 2.35),
        ('green', 8, 0.62, 42, 42, 3.0),
        ('green', 8, 0.52, 18, 46, 3.2),
        ('old', 7, 0.42, -8, 44, 3.0),
    ]
    if fruit:
        tiers.append(('dead', 5, 0.20, -52, 30, 1.9))
    for n, (tex, count, y, rise, droop, length) in enumerate(tiers):
        turn = rnd.uniform(0, 360)
        for i in range(count):
            az = turn + 360 * i / count + rnd.uniform(-9, 9)
            ca, sa = math.cos(math.radians(az)), math.sin(math.radians(az))
            start = (c + 0.16 * ca, y + rnd.uniform(-0.04, 0.04), c + 0.16 * sa)
            frond(faces, tx[tex], start, az, rise + rnd.uniform(-7, 7), droop + rnd.uniform(-6, 6),
                  length * scale * rnd.uniform(0.92, 1.06))
    if fruit:
        turn = rnd.uniform(0, 360)
        for i in range(4):
            az = turn + 90 * i + rnd.uniform(-20, 20)
            ca, sa = math.cos(math.radians(az)), math.sin(math.radians(az))
            r, top = 0.80, 0.42
            a, b = (c + 0.3 * ca, 0.50, c + 0.3 * sa), (c + r * ca, top, c + r * sa)
            quad(faces, tx['stalk'], [a, b, add(b, (0, 0.07, 0)), add(a, (0, 0.07, 0))], [(0, 0), (4, 0), (4, 4), (0, 4)])
            for dx, dz in ((ca, sa), (-sa, ca)):
                w = 0.36
                quad(faces, tx['dates'],
                     [(b[0] - dx * w, top - 1.15, b[2] - dz * w), (b[0] + dx * w, top - 1.15, b[2] + dz * w),
                      (b[0] + dx * w, top + 0.05, b[2] + dz * w), (b[0] - dx * w, top + 0.05, b[2] - dz * w)],
                     [(0, 26), (16, 26), (16, 0), (0, 0)])
    return faces


def current_crown(name='palm_leaves'):
    """
    The crown the mod has now, read from its model. A tree has four palm_leaves blocks, one on each
    side of the empty block above the trunk, and each draws a quarter of the crown.
    """
    tex = Image.open(os.path.join(TEX, 'palm_frond.png')).convert('RGBA')
    w, h = tex.size
    v, vt, faces = [], [], []
    for line in open(os.path.join(ASSETS, 'models', 'block', 'nature', 'palmleaves', name + '.obj')):
        t = line.split()
        if not t:
            continue
        if t[0] == 'v':
            v.append(tuple(map(float, t[1:4])))
        elif t[0] == 'vt':
            vt.append((float(t[1]) * w, (1 - float(t[2])) * h))      # flip_v
        elif t[0] == 'f':
            idx = [p.split('/') for p in t[1:]]
            pts, uvs = [v[int(i[0]) - 1] for i in idx], [vt[int(i[1]) - 1] for i in idx]
            for k in range(1, len(pts) - 1):
                for turn in range(4):
                    faces.append(([quarter(p, turn) for p in (pts[0], pts[k], pts[k + 1])], [uvs[0], uvs[k], uvs[k + 1]], tex))
    return faces


def quarter(p, turn):
    """The model sits in the block south of the trunk; turn it about the trunk for the other three."""
    x, z = p[0] - 0.5, p[2] + 0.5
    for _ in range(turn):
        x, z = -z, x
    return (x + 0.5, p[1], z + 0.5)


def trunk(faces, tex, blocks, half, u):
    box(faces, tex, 0.5 - half, -blocks, 0.5 - half, 0.5 + half, 0.0, 0.5 + half, u=u)


# ---------------------------------------------------------------- picture

def render(faces, yaw, pitch, ppb, size, centre):
    """Flat picture with no perspective. Leaves are cut out by their texture and lit on both sides."""
    W, H = size
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def proj(p):
        x, y, z = sub(p, centre)
        xr, zr = x * cy - z * sy, x * sy + z * cy
        return (W / 2 + xr * ppb, H / 2 - (y * cp - zr * sp) * ppb, y * sp + zr * cp)

    out = Image.new('RGB', size, SKY)
    opx = out.load()
    zbuf = [[-1e9] * W for _ in range(H)]
    for pts, uvs, tex in faces:
        n = norm(cross(sub(pts[1], pts[0]), sub(pts[2], pts[0])))
        shade = 0.62 * n[0] ** 2 + 0.80 * n[2] ** 2 + 0.95 * n[1] ** 2
        tpx, (tw, th) = tex.load(), tex.size
        s = [proj(p) for p in pts]
        for a, b, c in [(0, 1, 2)] + ([(0, 2, 3)] if len(pts) == 4 else []):
            A, B, C = s[a], s[b], s[c]
            det = (B[1] - C[1]) * (A[0] - C[0]) + (C[0] - B[0]) * (A[1] - C[1])
            if abs(det) < 1e-9:
                continue
            for yy in range(max(0, int(min(A[1], B[1], C[1]))), min(H - 1, int(max(A[1], B[1], C[1])) + 1) + 1):
                row = zbuf[yy]
                for xx in range(max(0, int(min(A[0], B[0], C[0]))), min(W - 1, int(max(A[0], B[0], C[0])) + 1) + 1):
                    w0 = ((B[1] - C[1]) * (xx + 0.5 - C[0]) + (C[0] - B[0]) * (yy + 0.5 - C[1])) / det
                    w1 = ((C[1] - A[1]) * (xx + 0.5 - C[0]) + (A[0] - C[0]) * (yy + 0.5 - C[1])) / det
                    w2 = 1 - w0 - w1
                    if w0 < -1e-6 or w1 < -1e-6 or w2 < -1e-6:
                        continue
                    z = w0 * A[2] + w1 * B[2] + w2 * C[2]
                    if z <= row[xx]:
                        continue
                    u = w0 * uvs[a][0] + w1 * uvs[b][0] + w2 * uvs[c][0]
                    v = w0 * uvs[a][1] + w1 * uvs[b][1] + w2 * uvs[c][1]
                    t = tpx[min(tw - 1, max(0, int(u))) % tw, min(th - 1, max(0, int(v))) % th]
                    if t[3] < 128:
                        continue
                    row[xx] = z
                    opx[xx, yy] = tuple(int(ch * shade) for ch in t[:3])
    return out


def main():
    tx = new_textures()
    old_trunk = Image.open(os.path.join(TEX, 'palm_trunk.png')).convert('RGBA')
    now = current_crown()
    trunk(now, old_trunk, 5, 3 / 16, 16)
    plain = date_palm(tx, 11, False)
    trunk(plain, tx['trunk'], 5, 3.5 / 16, 16)
    fruiting = date_palm(tx, 23, True)
    trunk(fruiting, tx['trunk'], 5, 3.5 / 16, 16)

    cell = (640, 620)
    titles = ['Now', 'Proposed', 'Proposed, a variant with dates and dead fronds']
    sheet = Image.new('RGB', (cell[0] * 3, cell[1] * 2 + 40), (245, 245, 245))
    draw = ImageDraw.Draw(sheet)
    for col, faces in enumerate((now, plain, fruiting)):
        draw.text((col * cell[0] + 12, 12), titles[col], fill=(20, 20, 20))
        for row, (yaw, pitch, cy) in enumerate(((28, 10, -0.9), (28, 52, -0.4))):
            sheet.paste(render(faces, yaw, pitch, 80, (cell[0] - 4, cell[1] - 4), (0.5, cy, 0.5)), (col * cell[0] + 2, 40 + row * cell[1] + 2))
    sheet.save(os.path.join(HERE, 'palm_preview.png'))
    strip = Image.new('RGBA', (FROND_L * 6 + 8 + 32 * 6 + 8 + 16 * 6, 32 * 6), (255, 255, 255, 255))
    for i, k in enumerate(('young', 'green', 'old', 'dead')):
        strip.alpha_composite(tx[k].resize((FROND_L * 6, FROND_W * 6), Image.NEAREST), (0, i * FROND_W * 6))
    strip.alpha_composite(tx['trunk'].resize((192, 192), Image.NEAREST), (FROND_L * 6 + 8, 0))
    strip.alpha_composite(tx['dates'].resize((96, 156), Image.NEAREST), (FROND_L * 6 + 16 + 192, 0))
    strip.save(os.path.join(HERE, 'palm_preview_textures.png'))
    print('faces', len(now), len(plain), len(fruiting))


if __name__ == '__main__':
    main()
