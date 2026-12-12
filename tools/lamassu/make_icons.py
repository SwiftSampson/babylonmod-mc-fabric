"""Turns 256px renders of the lamassu models (made in Blender, transparent background)
into 32x32 inventory icons: box-filter downscale, hard alpha, 1px dark outline.

python tools/lamassu/make_icons.py <render dir>
reads icon_<name>.png, writes textures/item/<name>.png"""
import os
import sys

from PIL import Image, ImageEnhance

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ITEM_TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "babylonmod", "textures", "item")
NAMES = ["lamassu", "lamassu_painted", "lamassu_relief", "lamassu_relief_painted"]
S = 32


def main(src):
    for name in NAMES:
        im = Image.open(os.path.join(src, "icon_" + name + ".png")).convert("RGBA")
        bbox = im.getbbox()
        im = im.crop(bbox)
        w, h = im.size
        side = max(w, h)
        sq = Image.new("RGBA", (side, side), (0, 0, 0, 0))
        sq.paste(im, ((side - w) // 2, (side - h) // 2))
        inner = S - 2
        small = sq.resize((inner, inner), Image.BOX)
        # stone versions are all one colour: push the light and shadow apart
        k = 1.9 if "painted" not in name else 1.25
        alpha = small.getchannel("A")
        rgb = small.convert("RGB")
        if "relief" in name:
            # the relief is seen face on, so its render comes out flat and bright
            rgb = ImageEnhance.Brightness(rgb).enhance(0.8)
            k = 1.6 if "painted" not in name else 1.3
        small = ImageEnhance.Contrast(rgb).enhance(k).convert("RGBA")
        small.putalpha(alpha)
        out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        px = small.load()
        for y in range(inner):
            for x in range(inner):
                r, g, b, a = px[x, y]
                if a >= 110:
                    k = 255 / a  # un-premultiply the edge blend
                    out.putpixel((x + 1, y + 1), (min(255, int(r * k)), min(255, int(g * k)), min(255, int(b * k)), 255))
        o = out.load()
        edge = []
        for y in range(S):
            for x in range(S):
                if o[x, y][3] == 0 and any(
                        0 <= x + dx < S and 0 <= y + dy < S and o[x + dx, y + dy][3] == 255
                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    edge.append((x, y))
        for x, y in edge:
            o[x, y] = (40, 32, 28, 255) if "painted" not in name else (24, 22, 30, 255)
        out.save(os.path.join(ITEM_TEX, name + ".png"))
        print("wrote", name)


if __name__ == "__main__":
    main(sys.argv[1])
