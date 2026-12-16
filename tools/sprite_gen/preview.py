#!/usr/bin/env python3
"""Composites sample looks from out/agent_parts.png the same way AgentLooks.kt does and writes
out/preview.png (4x). Look = (skin, hairStyle, hairColor, top, topColor, accent, bottom, bottomColor, shoes, facial, glasses)."""
import os
import sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
SW, SH, COLS = 96, 128, 8

SKIN = [(255, 224, 196), (245, 205, 170), (224, 172, 125), (198, 134, 90), (150, 98, 64), (100, 64, 44)]
HAIRC = [(44, 34, 30), (92, 58, 36), (168, 106, 52), (226, 190, 110), (150, 40, 30), (210, 210, 214), (30, 30, 34), (70, 110, 210)]
TOPC = [(66, 86, 150), (170, 50, 50), (60, 130, 90), (230, 230, 235), (60, 60, 70), (200, 150, 60), (150, 80, 160), (90, 150, 190)]
ACC = [(180, 40, 40), (240, 200, 70), (50, 90, 170), (235, 235, 235)]
BOT = [(50, 50, 62), (110, 90, 70), (70, 100, 150), (190, 170, 140)]
SHO = [(60, 50, 52), (110, 70, 45), (235, 235, 235), (170, 50, 50)]


def tint(img, color):
    r, g, b = color
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            pr, pg, pb, pa = px[x, y]
            if pa:
                px[x, y] = (pr * r // 255, pg * g // 255, pb * b // 255, pa)
    return out


def compose(atlas, look):
    skin, hs, hc, top, tc, ac, bot, bc, sh, fac, gl = look

    def sheet(i):
        return atlas.crop(((i % COLS) * SW, (i // COLS) * SH, (i % COLS) * SW + SW, (i // COLS) * SH + SH))

    out = Image.new('RGBA', (SW, SH), (0, 0, 0, 0))

    def put(i, color=None):
        s = sheet(i)
        if color is not None:
            s = tint(s, color)
        out.alpha_composite(s)

    put(27 + hs * 2, HAIRC[hc])
    put(0, SKIN[skin])
    put(1)
    put(2, SHO[sh])
    if top != 5:
        put(4 + bot, BOT[bc])
    put(10 + top * 3)
    put(9 + top * 3, TOPC[tc])
    put(11 + top * 3, ACC[ac])
    if fac:
        put(6 + fac, HAIRC[hc])
    put(28 + hs * 2, HAIRC[hc])
    if gl:
        put(3)
    return out


def main():
    atlas = Image.open(os.path.join(HERE, 'out', 'agent_parts.png')).convert('RGBA')
    looks = [
        (0, 0, 0, 2, 4, 0, 0, 0, 0, 0, 0),
        (1, 1, 1, 0, 3, 0, 0, 2, 0, 1, 1),
        (2, 2, 2, 1, 1, 3, 2, 0, 1, 0, 0),
        (3, 3, 3, 3, 0, 1, 0, 1, 2, 2, 0),
        (4, 4, 4, 4, 5, 2, 1, 3, 0, 0, 1),
        (0, 5, 3, 5, 6, 1, 0, 0, 3, 0, 0),
        (5, 6, 0, 2, 2, 0, 0, 0, 0, 0, 0),
        (2, 7, 5, 0, 7, 0, 2, 2, 1, 2, 1),
    ]
    if len(sys.argv) > 1:
        looks = looks[: int(sys.argv[1])]
    sheet = Image.new('RGBA', (SW * 4, SH * 2), (44, 50, 84, 255))
    for i, lk in enumerate(looks):
        sheet.alpha_composite(compose(atlas, lk), ((i % 4) * SW, (i // 4) * SH))
    sheet = sheet.resize((sheet.width * 3, sheet.height * 3), Image.NEAREST)
    path = os.path.join(HERE, 'out', 'preview.png')
    sheet.save(path)
    print('wrote', path, sheet.size)


if __name__ == '__main__':
    main()
