"""Generate the drying line assets: rope and cloth textures, the hook model and blockstate.

The line itself and its sheets are drawn in game by client/DryingLineRenderer.java,
which tints the pale cloth textures to each sheet's colour.

Writes:
  textures/block/drying_line/rope.png, cloth.png, cloth_band.png
  models/block/drying_line_hook.json, blockstates/drying_line_hook.json
  models/item/drying_line_hook.json, models/item/drying_line.json (+ textures/item/drying_line.png)

Run from the repo root: python tools/drying_lines/gen_drying_lines.py
"""
import json
import math
import os
import zlib

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', '..')
A = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'babylonmod')
TEX = os.path.join(A, 'textures', 'block', 'drying_line')
WOOD = 'minecraft:block/stripped_oak_log'
WOOD_END = 'minecraft:block/stripped_oak_log_top'


def noise(key, x, y):
    return (zlib.crc32(f'{key}{x},{y}'.encode()) & 0xff) / 255 - 0.5


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def rope_tex():
    img = Image.new('RGB', (16, 16))
    for y in range(16):
        for x in range(16):
            # twisted strands: diagonal light and dark
            k = 1.0 + (0.12 if (x + y) % 4 < 2 else -0.1) + noise('rope', x, y) * 0.08
            img.putpixel((x, y), shade((186, 164, 126), k))
    return img


def cloth_tex(key, band):
    """Pale linen, tinted per sheet in game: soft folds, thread weave, a darker top edge."""
    img = Image.new('RGB', (32, 32))
    for y in range(32):
        for x in range(32):
            k = 0.93 + 0.06 * math.sin(x / 32 * math.pi * 6 + math.sin(y / 9) * 0.6)
            k += (0.02 if (x + y) % 2 else -0.02) + noise(key, x, y) * 0.035
            if y < 2:
                k -= 0.08
            if band and (24 <= y <= 25 or y == 28):
                k -= 0.24
            v = min(255, int(255 * k))
            img.putpixel((x, y), (v, v, v))
    return img


def dump(path, obj):
    with open(path, 'w', newline='\n') as f:
        f.write(json.dumps(obj, indent=2) + '\n')


def box(frm, to, tex, uv):
    return {"from": frm, "to": to,
            "faces": {d: {"texture": tex, "uv": uv} for d in ("north", "south", "east", "west", "up", "down")}}


def main():
    os.makedirs(TEX, exist_ok=True)
    rope_tex().save(os.path.join(TEX, 'rope.png'))
    cloth_tex('cloth', False).save(os.path.join(TEX, 'cloth.png'))
    cloth_tex('band', True).save(os.path.join(TEX, 'cloth_band.png'))

    # the peg faces north out of a wall to the south; its tip is the block's centre,
    # where the renderer ties the rope (0.5, 0.625, 0.5)
    hook = {"parent": "minecraft:block/block",
            "textures": {"wood": WOOD, "end": WOOD_END, "rope": "babylonmod:block/drying_line/rope",
                         "particle": WOOD},
            "elements": [
                box([7, 9, 8], [9, 11, 16], "#wood", [0, 0, 2, 8]),            # peg
                box([6.5, 8.5, 6.5], [9.5, 11.5, 8], "#end", [0, 0, 3, 3]),    # knob on the end
                box([6, 8, 15], [10, 12, 16], "#wood", [0, 0, 4, 4]),          # plate on the wall
                box([6.75, 8.75, 8.5], [9.25, 11.25, 9.5], "#rope", [0, 0, 2, 2]),  # rope tied round
            ]}
    dump(os.path.join(A, 'models', 'block', 'drying_line_hook.json'), hook)
    dump(os.path.join(A, 'blockstates', 'drying_line_hook.json'), {"variants": {
        f"facing={f}": ({"model": "babylonmod:block/drying_line_hook", "y": y} if y else
                        {"model": "babylonmod:block/drying_line_hook"})
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    dump(os.path.join(A, 'models', 'item', 'drying_line_hook.json'), {"parent": "babylonmod:block/drying_line_hook"})

    # the line item: a coil of rope with a sheet over it, as a flat icon
    icon = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 8.5)
            if 3.2 <= d <= 6.2 and not (x > 8 and y < 7):
                k = 1.0 + (0.14 if (x + y) % 3 == 0 else -0.08)
                icon.putpixel((x, y), shade((186, 164, 126), k) + (255,))
            elif 9 <= x <= 14 and 1 <= y <= 9 and y <= 9 - max(0, x - 13):
                v = 236 if (x + y) % 2 else 226
                icon.putpixel((x, y), (v, v - 4, v - 12, 255))
    o = icon.load()
    edge = [(x, y) for y in range(16) for x in range(16) if o[x, y][3] == 0 and any(
        0 <= x + dx < 16 and 0 <= y + dy < 16 and o[x + dx, y + dy][3] == 255
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    for x, y in edge:
        o[x, y] = (60, 46, 32, 255)
    icon.save(os.path.join(A, 'textures', 'item', 'drying_line.png'))
    dump(os.path.join(A, 'models', 'item', 'drying_line.json'),
         {"parent": "minecraft:item/generated", "textures": {"layer0": "babylonmod:item/drying_line"}})
    print('drying line assets written')


if __name__ == '__main__':
    main()
