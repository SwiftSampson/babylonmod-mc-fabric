"""Projects every block item's model the way Minecraft draws it in an inventory slot and
reports how far it spills outside the 16x16 item area, worst first.

    python tools/item_icons/check_slots.py [min_spill_px]

Columns: spill in pixels, block, model kind, x range, y range, has its own gui display.
A full block spans about 1-15px. Anything spilling more than ~1px overlaps the slot border;
give those a flat icon with render_icons.py."""
import json, os, re, sys, math
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
MIN = float(sys.argv[1]) if len(sys.argv) > 1 else 1.0
A = os.path.join(ROOT, "src", "main", "resources", "assets", "babylonmod")
G = os.path.join(ROOT, "src", "main", "generated", "assets", "babylonmod")
src = open(os.path.join(ROOT, "src/main/java/com/palana/babylonmod/block/ModBlocks.java")).read()
blocks = re.findall(r'registerBlock\(\s*"([a-z0-9_]+)"', src)
DEFAULT_GUI = {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625] * 3}

def path_of(ref, kind, ext):
    ns, p = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
    if ns != "babylonmod":
        return None
    if not p.endswith(ext):
        p += ext
    for base in (A, G):
        f = os.path.join(base, kind, p)
        if os.path.exists(f):
            return f
    return None

def rot(v, axis, ang, origin):
    a = math.radians(ang); c, s = math.cos(a), math.sin(a)
    x, y, z = (v[i] - origin[i] for i in range(3))
    if axis == "x": y, z = y * c - z * s, y * s + z * c
    elif axis == "y": x, z = x * c + z * s, -x * s + z * c
    else: x, y = x * c - y * s, x * s + y * c
    return [x + origin[0], y + origin[1], z + origin[2]]

def geometry(ref):
    """Vertices (block units) and gui display of a model, following parents."""
    f = path_of(ref, "models", ".json")
    if not f:
        return None, None, "missing " + ref
    m = json.load(open(f, encoding="utf-8-sig"))
    gui = (m.get("display") or {}).get("gui")
    if str(m.get("model", "")).endswith(".obj"):
        of = path_of(m["model"].replace("models/", "", 1), "models", ".obj")
        vs = [[float(t) for t in l.split()[1:4]] for l in open(of) if l.startswith("v ")]
        return vs, gui, "obj"
    if "elements" in m:
        vs = []
        for e in m["elements"]:
            fr, to = e["from"], e["to"]
            r = e.get("rotation")
            for i in range(8):
                v = [(to if i >> k & 1 else fr)[k] / 16 for k in range(3)]
                if r:
                    v = rot(v, r["axis"], r["angle"], [o / 16 for o in r["origin"]])
                vs.append(v)
        return vs, gui, "elements"
    par = m.get("parent", "")
    if par.endswith("item/generated") or par.endswith("item/handheld"):
        return None, gui, "2d"
    if not par.startswith("babylonmod:"):
        return None, gui, "vanilla"
    vs, g2, k = geometry(par)
    return vs, gui or g2, k

def project(vs, gui):
    d = dict(DEFAULT_GUI); d.update(gui or {})
    rx, ry, rz = (math.radians(a) for a in d.get("rotation", [0, 0, 0]))
    sc = d.get("scale", [1, 1, 1]); tr = d.get("translation", [0, 0, 0])
    xs, ys = [], []
    for v in vs:
        x, y, z = (v[i] - 0.5 for i in range(3))
        x, y, z = x * sc[0], y * sc[1], z * sc[2]
        # rotationXYZ: z first, then y, then x
        c, s = math.cos(rz), math.sin(rz); x, y = x * c - y * s, x * s + y * c
        c, s = math.cos(ry), math.sin(ry); x, z = x * c + z * s, -x * s + z * c
        c, s = math.cos(rx), math.sin(rx); y, z = y * c - z * s, y * s + z * c
        xs.append(8 + x * 16 + tr[0]); ys.append(8 - y * 16 - tr[1])
    return min(xs), max(xs), min(ys), max(ys)

rows = []
for b in blocks:
    vs, gui, kind = geometry(f"babylonmod:item/{b}")
    if not vs:
        continue
    x0, x1, y0, y1 = project(vs, gui)
    spill = max(-x0, x1 - 16, -y0, y1 - 16)
    rows.append((round(spill, 1), b, kind, round(x0, 1), round(x1, 1), round(y0, 1), round(y1, 1), bool(gui)))
rows.sort(reverse=True)
for r in rows:
    if r[0] >= MIN:
        print(*r)
