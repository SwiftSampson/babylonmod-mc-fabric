"""Generate the hanging rug and woven carpet blocks: connected textures, models, blockstates.

Hanging rugs join with the same rug above, below and to either side, so a wall of
them reads as one big rug. Each rug gets 16 textures, one per combination of open
sides; a side with no rug next to it gets the border. The woven field tiles every
block, so joins don't show.

The woven carpets use the same textures laid on the floor: north is the texture's
top (u), south its bottom (d), west its left (l) and east its right (r).

Writes:
  textures/block/hanging_rug/<colour>_<sides>.png   (sides = letters of the bordered sides, udlr)
  models/block/hanging_rug/*.json
  blockstates/hanging_<colour>_rug.json
  blockstates/<colour>_woven_carpet.json

Item icons are made afterwards with tools/item_icons/render_icons.py from the
hanging_<colour>_rug_inventory model.

Run from the repo root: python tools/hanging_rugs/gen_hanging_rugs.py
"""
import json
import os
import zlib

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', '..')
A = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod')
TEX = os.path.join(A, 'textures', 'block', 'hanging_rug')
MOD = os.path.join(A, 'models', 'block', 'hanging_rug')
N = 32  # texels per block, like the floor rugs

# colours taken from the floor rugs (small_<colour>_rug_*.png), with a contrasting border
COLOURS = {
    'blue': dict(base=(92, 120, 126), dark=(50, 68, 76), light=(146, 168, 168), accent=(196, 166, 96)),
    'red': dict(base=(170, 112, 104), dark=(98, 56, 54), light=(212, 178, 160), accent=(62, 66, 98)),
    'white': dict(base=(220, 217, 210), dark=(150, 140, 130), light=(238, 236, 230), accent=(160, 84, 72)),
    'tan': dict(base=(203, 190, 170), dark=(132, 112, 92), light=(226, 214, 196), accent=(122, 86, 60)),
}
SIDES = 'udlr'
BORDER = 6


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def grain(colour, x, y):
    """Small fixed variation per texel, the same in every block so joins match."""
    h = zlib.crc32(f'{colour}{x % N},{y % N}'.encode())
    return ((h & 0xff) / 255 - 0.5)


def field(p, colour, x, y):
    c = p['base']
    # diamond lattice every 16 texels, with a dot of the border colour in each diamond
    dx, dy = abs(x % 16 - 7.5), abs(y % 16 - 7.5)
    d = dx + dy
    if 6.5 <= d < 8:
        c = mix(c, p['dark'], 0.4)
    elif d < 1.5:
        c = mix(c, p['accent'], 0.75)
    elif 3 <= d < 4:
        c = mix(c, p['light'], 0.35)
    # weave: alternate threads a touch lighter and darker
    c = shade(c, 1.0 + (0.035 if (x + y) % 2 else -0.035) + grain(colour, x, y) * 0.07)
    return c


def border(p, colour, o, t):
    """o: texels in from the edge; t: position along the edge (continuous across blocks)."""
    if o == 0:
        c = p['dark']
    elif o == 5:
        c = mix(p['dark'], p['base'], 0.3)
    elif 1 <= o <= 4:
        c = p['accent']
        # stepped pattern: little light blocks alternating up and down the band
        k = t % 8
        if (k in (1, 2) and o in (1, 2)) or (k in (5, 6) and o in (3, 4)):
            c = mix(p['light'], p['accent'], 0.2)
    else:
        c = p['base']
    return shade(c, 1.0 + grain(colour, t, o + 40) * 0.08)


def texture(colour, sides):
    p = COLOURS[colour]
    img = Image.new('RGB', (N, N))
    px = img.load()
    for y in range(N):
        for x in range(N):
            # distance in from each bordered edge, and where we are along it
            best = None
            for s in sides:
                o, t = {'u': (y, x), 'd': (N - 1 - y, x), 'l': (x, y), 'r': (N - 1 - x, y)}[s]
                if best is None or o < best[0]:
                    best = (o, t)
            if best is not None and best[0] < BORDER:
                px[x, y] = border(p, colour, *best)
            else:
                px[x, y] = field(p, colour, x, y)
    return img


def dump(path, obj):
    with open(path, 'w', newline='\n') as f:
        f.write(json.dumps(obj, indent=2) + '\n')


def panel(tex):
    return {"textures": {"rug": tex, "particle": tex}, "elements": [{
        "from": [0, 0, 15], "to": [16, 16, 16],
        "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#rug"},
                  "south": {"uv": [16, 0, 0, 16], "texture": "#rug"},
                  "east": {"uv": [0, 0, 1, 16], "texture": "#rug"},
                  "west": {"uv": [15, 0, 16, 16], "texture": "#rug"},
                  "up": {"uv": [0, 0, 16, 1], "texture": "#rug"},
                  "down": {"uv": [0, 15, 16, 16], "texture": "#rug"}}}]}


def cube(frm, to, tex, uv=None):
    faces = {}
    for d in ("north", "south", "east", "west", "up", "down"):
        faces[d] = {"texture": tex}
        if uv:
            faces[d]["uv"] = uv
    return {"from": frm, "to": to, "faces": faces}


ROD_TEX = {"rod": "minecraft:block/stripped_dark_oak_log", "end": "minecraft:block/stripped_dark_oak_log_top",
           "particle": "minecraft:block/stripped_dark_oak_log"}
# model space faces north; the viewer's left is +x
ROD = [
    {"from": [0, 14, 13.5], "to": [16, 15.5, 15], "faces": {
        "north": {"uv": [0, 0, 16, 1.5], "texture": "#rod"}, "south": {"uv": [0, 0, 16, 1.5], "texture": "#rod"},
        "up": {"uv": [0, 0, 16, 1.5], "texture": "#rod"}, "down": {"uv": [0, 0, 16, 1.5], "texture": "#rod"}}},
    # one cord in the middle of each block, up to the wall
    cube([7.5, 15.5, 14.25], [8.5, 16.5, 16], "#rod", [0, 0, 1, 1]),
]
CAP_LEFT = [cube([16, 13.5, 13], [17.5, 16, 15.5], "#end", [0, 0, 1.5, 2.5])]
CAP_RIGHT = [cube([-1.5, 13.5, 13], [0, 16, 15.5], "#end", [0, 0, 1.5, 2.5])]


def fringe(tex):
    els = []
    for x in range(1, 16, 2):
        els.append({"from": [x, -2, 15.25], "to": [x + 1, 0, 15.75], "faces": {
            "north": {"uv": [x, 14, x + 1, 16], "texture": "#rug"},
            "south": {"uv": [x, 14, x + 1, 16], "texture": "#rug"},
            "east": {"uv": [x, 14, x + 0.5, 16], "texture": "#rug"},
            "west": {"uv": [x, 14, x + 0.5, 16], "texture": "#rug"},
            "down": {"uv": [x, 15, x + 1, 15.5], "texture": "#rug"}}})
    return {"textures": {"rug": tex, "particle": tex}, "elements": els}


def carpet(tex):
    return {"parent": "minecraft:block/thin_block", "textures": {"rug": tex, "particle": tex}, "elements": [{
        "from": [0, 0, 0], "to": [16, 0.5, 16],
        "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#rug"},
                  "down": {"uv": [0, 0, 16, 16], "texture": "#rug", "cullface": "down"},
                  "north": {"uv": [0, 0, 16, 0.5], "texture": "#rug", "cullface": "north"},
                  "south": {"uv": [0, 15.5, 16, 16], "texture": "#rug", "cullface": "south"},
                  "west": {"uv": [0, 0, 0.5, 16], "texture": "#rug", "cullface": "west"},
                  "east": {"uv": [15.5, 0, 16, 16], "texture": "#rug", "cullface": "east"}}}]}


def combos():
    for m in range(16):
        yield {s: bool(m & (1 << i)) for i, s in enumerate(SIDES)}  # True = joined that way


def main():
    os.makedirs(TEX, exist_ok=True)
    if os.path.isdir(MOD):
        for f in os.listdir(MOD):
            if f.endswith('.json'):
                os.remove(os.path.join(MOD, f))
    os.makedirs(MOD, exist_ok=True)

    dump(os.path.join(MOD, 'rod.json'), {"textures": ROD_TEX, "elements": ROD})
    dump(os.path.join(MOD, 'rod_end_left.json'), {"textures": ROD_TEX, "elements": CAP_LEFT})
    dump(os.path.join(MOD, 'rod_end_right.json'), {"textures": ROD_TEX, "elements": CAP_RIGHT})

    for colour in COLOURS:
        name = f'hanging_{colour}_rug'
        parts = []
        for j in combos():
            bordered = ''.join(s for s in SIDES if not j[s]) or 'none'
            texture(colour, bordered.replace('none', '')).save(os.path.join(TEX, f'{colour}_{bordered}.png'))
            tex = f'babylonmod:block/hanging_rug/{colour}_{bordered}'
            dump(os.path.join(MOD, f'{name}_{bordered}.json'), panel(tex))
            for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
                when = {"facing": facing, "up": str(j['u']).lower(), "down": str(j['d']).lower(),
                        "left": str(j['l']).lower(), "right": str(j['r']).lower()}
                apply = {"model": f"babylonmod:block/hanging_rug/{name}_{bordered}"}
                if y:
                    apply["y"] = y
                parts.append({"when": when, "apply": apply})
        dump(os.path.join(MOD, f'{name}_fringe.json'), fringe(f'babylonmod:block/hanging_rug/{colour}_udlr'))
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            def part(model, **cond):
                apply = {"model": f"babylonmod:block/hanging_rug/{model}"}
                if y:
                    apply["y"] = y
                return {"when": dict(facing=facing, **cond), "apply": apply}
            parts += [part('rod', up='false'),
                      part('rod_end_left', up='false', left='false'),
                      part('rod_end_right', up='false', right='false'),
                      part(f'{name}_fringe', down='false')]
        dump(os.path.join(A, 'blockstates', f'{name}.json'), {"multipart": parts})

        # the floor carpet: same textures, joined north/south/west/east
        variants = {}
        for j in combos():
            bordered = ''.join(s for s in SIDES if not j[s]) or 'none'
            model = f'{colour}_woven_carpet_{bordered}'
            dump(os.path.join(MOD, model + '.json'), carpet(f'babylonmod:block/hanging_rug/{colour}_{bordered}'))
            key = (f"east={str(j['r']).lower()},north={str(j['u']).lower()},"
                   f"south={str(j['d']).lower()},west={str(j['l']).lower()}")
            variants[key] = {"model": f"babylonmod:block/hanging_rug/{model}"}
        dump(os.path.join(A, 'blockstates', f'{colour}_woven_carpet.json'), {"variants": variants})
        dump(os.path.join(A, 'models', 'item', f'{colour}_woven_carpet.json'),
             {"parent": f"babylonmod:block/hanging_rug/{colour}_woven_carpet_udlr"})

        inv = panel(f'babylonmod:block/hanging_rug/{colour}_udlr')
        inv["textures"].update({k: v for k, v in ROD_TEX.items() if k != 'particle'})
        inv["elements"] += ROD + CAP_LEFT + CAP_RIGHT + fringe('')["elements"]
        dump(os.path.join(MOD, f'{name}_inventory.json'), inv)
        print(name, 'done')


if __name__ == '__main__':
    main()
