"""Renders flat inventory icons for block items whose 3D model spills out of the
inventory slot, and points their item models at the icon.

    python tools/item_icons/check_slots.py            # list the models that spill over
    python tools/item_icons/render_icons.py <name> [<name> ...]

For each name it reads models/item/<name>.json, follows parents to the block model
(JSON elements or a Special Model Loader OBJ), draws it from the same angle Minecraft
uses for blocks in the inventory, with Minecraft's fixed face shading, and writes a 32x32
textures/item/<name>.png with a dark outline. The item model becomes item/generated.
The block model is untouched: to undo, set the item model's parent back to it.

Textures tinted at runtime (leaves) are drawn untinted, because an item colour provider
tints the flat icon too. Vanilla textures are read from the Minecraft client jar in the
Loom cache.
"""
import io
import json
import math
import os
import re
import sys
import zipfile

from PIL import Image, ImageEnhance

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "babylonmod")
G = os.path.join(ROOT, "src", "main", "generated", "assets", "babylonmod")
MC_JAR = os.path.join(os.path.expanduser("~"), ".gradle", "caches", "fabric-loom", "1.20.1", "minecraft-client.jar")
GUI = {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625] * 3}
RENDER = 320  # working resolution before downscaling
ICON = 32

_jar = None


def jar():
    global _jar
    if _jar is None:
        _jar = zipfile.ZipFile(MC_JAR)
    return _jar


def split(ref):
    return ref.split(":", 1) if ":" in ref else ("minecraft", ref)


def read_json(ref):
    ns, p = split(ref)
    if ns == "babylonmod":
        for base in (A, G):
            f = os.path.join(base, "models", p + ".json")
            if os.path.exists(f):
                return json.load(open(f, encoding="utf-8-sig"))
        raise FileNotFoundError(ref)
    return json.loads(jar().read(f"assets/minecraft/models/{p}.json"))


_tex = {}


def texture(ref):
    """RGBA image for a texture id; animated strips give their first frame."""
    if ref in _tex:
        return _tex[ref]
    ns, p = split(ref)
    if ns == "babylonmod":
        img = Image.open(os.path.join(A, "textures", p + ".png"))
    else:
        img = Image.open(io.BytesIO(jar().read(f"assets/minecraft/textures/{p}.png")))
    img = img.convert("RGBA")
    if img.height > img.width:
        img = img.crop((0, 0, img.width, img.width))
    _tex[ref] = img
    return img


def resolve_tex(name, textures):
    seen = 0
    while name.startswith("#") and seen < 10:
        name = textures.get(name[1:], name)
        seen += 1
    return None if name.startswith("#") else name


def rot_axis(v, axis, ang, origin):
    a = math.radians(ang)
    c, s = math.cos(a), math.sin(a)
    x, y, z = (v[i] - origin[i] for i in range(3))
    if axis == "x":
        y, z = y * c - z * s, y * s + z * c
    elif axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + origin[0], y + origin[1], z + origin[2])


# corners of each face, in the order matching uv (u0,v0) (u1,v0) (u1,v1) (u0,v1)
FACE_CORNERS = {
    "north": lambda f, t: [(t[0], t[1], f[2]), (f[0], t[1], f[2]), (f[0], f[1], f[2]), (t[0], f[1], f[2])],
    "south": lambda f, t: [(f[0], t[1], t[2]), (t[0], t[1], t[2]), (t[0], f[1], t[2]), (f[0], f[1], t[2])],
    "west": lambda f, t: [(f[0], t[1], f[2]), (f[0], t[1], t[2]), (f[0], f[1], t[2]), (f[0], f[1], f[2])],
    "east": lambda f, t: [(t[0], t[1], t[2]), (t[0], t[1], f[2]), (t[0], f[1], f[2]), (t[0], f[1], t[2])],
    "up": lambda f, t: [(f[0], t[1], f[2]), (t[0], t[1], f[2]), (t[0], t[1], t[2]), (f[0], t[1], t[2])],
    "down": lambda f, t: [(f[0], f[1], t[2]), (t[0], f[1], t[2]), (t[0], f[1], f[2]), (f[0], f[1], f[2])],
}


def default_uv(face, f, t):
    if face in ("up", "down"):
        return [f[0], f[2], t[0], t[2]] if face == "up" else [f[0], 16 - t[2], t[0], 16 - f[2]]
    if face in ("north", "south"):
        return [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]] if face == "north" else [f[0], 16 - t[1], t[0], 16 - f[1]]
    return [f[2], 16 - t[1], t[2], 16 - f[1]] if face == "west" else [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]]


def model_triangles(ref):
    """Triangles as (3 points in block units, 3 uvs in 0-1 image space, texture image)."""
    textures = {}
    m = read_json(ref)
    chain = [m]
    while "parent" in m and "elements" not in m and not str(m.get("model", "")).endswith(".obj"):
        par = m["parent"]
        if par.endswith("item/generated"):
            break
        m = read_json(par)
        chain.append(m)
    for c in reversed(chain):
        textures.update(c.get("textures", {}))
    tris = []
    if str(m.get("model", "")).endswith(".obj"):
        ns, p = split(m["model"])
        p = p.replace("models/", "", 1)
        obj = os.path.join(A, "models", p)
        mtl = {}
        cur = None
        mtl_path = os.path.join(os.path.dirname(obj), "")
        vs, vts = [], []
        mat = None
        flip = m.get("flip_v", False)
        for line in open(obj):
            t = line.split()
            if not t:
                continue
            if t[0] == "mtllib":
                for ml in open(os.path.join(mtl_path, t[1])):
                    mt = ml.split()
                    if mt and mt[0] == "newmtl":
                        cur = mt[1]
                    elif mt and mt[0] == "map_Kd":
                        mtl[cur] = mt[1]
            elif t[0] == "v":
                vs.append(tuple(float(x) for x in t[1:4]))
            elif t[0] == "vt":
                u, v = float(t[1]), float(t[2])
                vts.append((u, 1 - v) if flip else (u, v))
            elif t[0] == "usemtl":
                tref = mtl.get(t[1], "minecraft:missingno")
                tref = resolve_tex(tref, textures) if tref.startswith("#") else tref
                mat = texture(tref if ":" in tref else "minecraft:" + tref)
            elif t[0] == "f":
                idx = [tuple(int(x) if x else 0 for x in c.split("/")) + (0, 0) for c in t[1:]]
                pts = [vs[i[0] - 1] for i in idx]
                uvs = [vts[i[1] - 1] if i[1] else (0, 0) for i in idx]
                for k in range(1, len(pts) - 1):
                    tris.append(([pts[0], pts[k], pts[k + 1]], [uvs[0], uvs[k], uvs[k + 1]], mat))
        return tris
    for e in m.get("elements", []):
        f, t = e["from"], e["to"]
        r = e.get("rotation")
        for face, spec in e.get("faces", {}).items():
            tref = resolve_tex(spec.get("texture", ""), textures)
            if not tref:
                continue
            img = texture(tref)
            uv = spec.get("uv") or default_uv(face, f, t)
            corners = FACE_CORNERS[face](f, t)
            if r:
                corners = [rot_axis(c, r["axis"], r["angle"], r["origin"]) for c in corners]
            pts = [tuple(c[i] / 16 for i in range(3)) for c in corners]
            u0, v0, u1, v1 = (x / 16 for x in uv)
            uvs = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
            rr = (spec.get("rotation", 0) // 90) % 4
            uvs = uvs[rr:] + uvs[:rr]
            tris.append(([pts[0], pts[1], pts[2]], [uvs[0], uvs[1], uvs[2]], img))
            tris.append(([pts[0], pts[2], pts[3]], [uvs[0], uvs[2], uvs[3]], img))
    return tris


def to_view(p):
    """Inventory view: returns screen x, y (y down) and depth (bigger is nearer)."""
    rx, ry = math.radians(GUI["rotation"][0]), math.radians(GUI["rotation"][1])
    x, y, z = p[0] - 0.5, p[1] - 0.5, p[2] - 0.5
    c, s = math.cos(ry), math.sin(ry)
    x, z = x * c + z * s, -x * s + z * c
    c, s = math.cos(rx), math.sin(rx)
    y, z = y * c - z * s, y * s + z * c
    return x, -y, z


def shade(n):
    """Minecraft's fixed face shading: up 1.0, down 0.5, north/south 0.8, east/west 0.6."""
    x, y, z = n
    return x * x * 0.6 + z * z * 0.8 + y * y * (1.0 if y > 0 else 0.5)


def render(name):
    tris = model_triangles(f"babylonmod:item/{name}")
    view = []
    for pts, uvs, img in tris:
        a, b, c = pts
        n = (
            (b[1] - a[1]) * (c[2] - a[2]) - (b[2] - a[2]) * (c[1] - a[1]),
            (b[2] - a[2]) * (c[0] - a[0]) - (b[0] - a[0]) * (c[2] - a[2]),
            (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]),
        )
        ln = math.sqrt(sum(v * v for v in n)) or 1
        n = tuple(v / ln for v in n)
        view.append(([to_view(p) for p in pts], uvs, img, shade(n)))
    xs = [p[0] for v in view for p in v[0]]
    ys = [p[1] for v in view for p in v[0]]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    span = max(x1 - x0, y1 - y0)
    sc = (RENDER - 4) / span
    ox = (RENDER - (x1 - x0) * sc) / 2 - x0 * sc
    oy = (RENDER - (y1 - y0) * sc) / 2 - y0 * sc
    zbuf = [[-1e9] * RENDER for _ in range(RENDER)]
    out = Image.new("RGBA", (RENDER, RENDER), (0, 0, 0, 0))
    px = out.load()
    for pts, uvs, img, br in view:
        P = [(p[0] * sc + ox, p[1] * sc + oy, p[2]) for p in pts]
        minx = max(0, int(min(p[0] for p in P)))
        maxx = min(RENDER - 1, int(max(p[0] for p in P)) + 1)
        miny = max(0, int(min(p[1] for p in P)))
        maxy = min(RENDER - 1, int(max(p[1] for p in P)) + 1)
        (ax, ay, az), (bx, by, bz), (cx, cy, cz) = P
        d = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
        if abs(d) < 1e-9:
            continue
        W, H = img.size
        ip = img.load()
        for yy in range(miny, maxy + 1):
            for xx in range(minx, maxx + 1):
                qx, qy = xx + 0.5, yy + 0.5
                w0 = ((by - cy) * (qx - cx) + (cx - bx) * (qy - cy)) / d
                w1 = ((cy - ay) * (qx - cx) + (ax - cx) * (qy - cy)) / d
                w2 = 1 - w0 - w1
                if w0 < -1e-6 or w1 < -1e-6 or w2 < -1e-6:
                    continue
                z = w0 * az + w1 * bz + w2 * cz
                if z <= zbuf[yy][xx]:
                    continue
                u = w0 * uvs[0][0] + w1 * uvs[1][0] + w2 * uvs[2][0]
                v = w0 * uvs[0][1] + w1 * uvs[1][1] + w2 * uvs[2][1]
                tx = min(W - 1, max(0, int(u * W)))
                ty = min(H - 1, max(0, int(v * H)))
                r, g, b, a = ip[tx, ty]
                if a < 128:
                    continue
                zbuf[yy][xx] = z
                px[xx, yy] = (int(r * br), int(g * br), int(b * br), 255)
    return out


def to_icon(img):
    """Same treatment as the lamassu icons: fit, box-filter down, hard alpha, outline."""
    bbox = img.getbbox()
    img = img.crop(bbox)
    w, h = img.size
    side = max(w, h)
    sq = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    sq.paste(img, ((side - w) // 2, (side - h) // 2))
    inner = ICON - 2
    small = sq.resize((inner, inner), Image.BOX)
    alpha = small.getchannel("A")
    rgb = ImageEnhance.Contrast(small.convert("RGB")).enhance(1.15)
    small = rgb.convert("RGBA")
    small.putalpha(alpha)
    out = Image.new("RGBA", (ICON, ICON), (0, 0, 0, 0))
    sp = small.load()
    for y in range(inner):
        for x in range(inner):
            r, g, b, a = sp[x, y]
            if a >= 110:
                k = 255 / a
                out.putpixel((x + 1, y + 1), (min(255, int(r * k)), min(255, int(g * k)), min(255, int(b * k)), 255))
    o = out.load()
    edge = [(x, y) for y in range(ICON) for x in range(ICON)
            if o[x, y][3] == 0 and any(0 <= x + dx < ICON and 0 <= y + dy < ICON and o[x + dx, y + dy][3] == 255
                                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    for x, y in edge:
        o[x, y] = (36, 30, 26, 255)
    return out


def main(names):
    for name in names:
        icon = to_icon(render(name))
        icon.save(os.path.join(A, "textures", "item", name + ".png"))
        with open(os.path.join(A, "models", "item", name + ".json"), "w", newline="\n") as f:
            f.write('{\n  "parent": "minecraft:item/generated",\n  "textures": {\n'
                    f'    "layer0": "babylonmod:item/{name}"\n  }}\n}}\n')
        print("icon", name)


if __name__ == "__main__":
    main(sys.argv[1:])
