#!/usr/bin/env python3
"""
Generates app/src/main/res/drawable-nodpi/agent_parts.png: the layered, tintable pieces that
`AgentLooks.kt` composites into a custom agent sprite.

Format matches office_sprites.png: every sheet is 96 x 128 px = 3 columns (left step, stand,
right step) x 4 rows (down, left, right, up) of 32 px cells. Feet end on row 27 (the renderer puts
the ground line at 28/32), so a custom agent stands exactly where a classic one stands.

Tinted layers are stored as gray (shading) and multiplied by the chosen colour at runtime.
Fixed layers (face, shirt under a jacket, glasses) store real RGBA.

Sheet order (must match AgentLooks.kt):
  0 skin   1 face   2 shoes   3 glasses   4-6 pants (trousers, skirt, shorts)   7-8 facial hair
  9..26   tops: style s -> 9+3s top, 10+3s under, 11+3s trim   (6 styles)
  27..42  hair: style h -> 27+2h back, 28+2h front              (8 styles)

Run:  python3 tools/sprite_gen/gen_agent_parts.py        (needs Pillow)
Then copy agent_parts.png (printed path) into app/src/main/res/drawable-nodpi/ if you ran it elsewhere.
"""
import os
import sys
from PIL import Image

SW, SH = 96, 128
ATLAS_COLS = 8
HI, MID, LO, DK, OL = 255, 222, 184, 140, 78  # gray shading values
DOWN, LEFT, RIGHT, UP = 0, 1, 2, 3


class Cell:
    def __init__(self):
        self.p = {}

    def put(self, x, y, v):
        if 0 <= x < 32 and 0 <= y < 32:
            self.p[(x, y)] = v

    def erase(self, x, y):
        self.p.pop((x, y), None)

    def get(self, x, y):
        return self.p.get((x, y))

    def rect(self, x0, y0, x1, y1, v):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.put(x, y, v)

    def fill(self, x0, y0, x1, y1, base=HI, right=MID, bottom=None):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                v = base
                if right is not None and x == x1:
                    v = right
                if bottom is not None and y == y1:
                    v = min(v, bottom)
                self.put(x, y, v)

    def erase_rect(self, x0, y0, x1, y1):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.erase(x, y)

    def mirrored(self):
        c = Cell()
        c.p = {(31 - x, y): v for (x, y), v in self.p.items()}
        return c

    def outline(self, v=OL):
        edge = [
            k for k in self.p
            if any((k[0] + dx, k[1] + dy) not in self.p for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        ]
        for k in edge:
            self.p[k] = v


# ---------------------------------------------------------------- poses

def leg_lift_front(f):
    return (1 if f == 0 else 0, 1 if f == 2 else 0)


def arm_up_front(f):
    return (1 if f == 2 else 0, 1 if f == 0 else 0)


def side_legs(f):
    """(near_x0, near_lift, far_x0 or None, far_lift). Legs are 4 px wide."""
    if f == 0:
        return (11, 0, 16, 1)
    if f == 1:
        return (13, 0, None, 0)
    return (15, 1, 12, 0)


def side_arm_x(f):
    return 14 + (1, 0, -1)[f]


# ---------------------------------------------------------------- skin, face, shoes

def skin_cell(d, f):
    c = Cell()
    if d in (DOWN, UP):
        c.fill(11, 3, 20, 12, HI, MID, LO)
        for p in ((11, 3), (20, 3), (11, 12), (20, 12)):
            c.erase(*p)
        for y in (7, 8):
            c.put(10, y, MID)
            c.put(21, y, MID)
        c.fill(14, 13, 17, 14, LO, LO)
        ul, ur = arm_up_front(f)
        c.fill(9, 14, 10, 22 - ul, HI, MID)
        c.fill(21, 14, 22, 22 - ur, MID, LO)
        ll, lr = leg_lift_front(f)
        c.fill(11, 22, 14, 25 - ll, HI, MID)
        c.fill(17, 22, 20, 25 - lr, MID, LO)
    else:
        c.fill(11, 3, 19, 12, HI, MID, LO)
        for p in ((11, 3), (19, 3), (11, 12), (19, 12)):
            c.erase(*p)
        c.put(10, 9, MID)
        c.fill(16, 8, 17, 9, LO, LO)
        c.fill(14, 13, 16, 14, LO, LO)
        ax = side_arm_x(f)
        c.fill(ax, 14, ax + 2, 22, HI, MID)
        nx, nl, fx, fl = side_legs(f)
        if fx is not None:
            c.fill(fx, 22, fx + 3, 25 - fl, LO, LO)
        c.fill(nx, 22, nx + 3, 25 - nl, HI, MID)
    c.outline()
    return c


EYE = (38, 30, 46, 255)
MOUTH = (120, 58, 58, 215)


def face_cell(d, f):
    c = Cell()
    if d == DOWN:
        for x in (13, 18):
            c.put(x, 8, EYE)
            c.put(x, 9, EYE)
        c.put(15, 11, MOUTH)
        c.put(16, 11, MOUTH)
    elif d == LEFT:
        c.put(12, 8, EYE)
        c.put(12, 9, EYE)
        c.put(11, 11, MOUTH)
    return c


def shoes_cell(d, f):
    c = Cell()
    if d in (DOWN, UP):
        ll, lr = leg_lift_front(f)
        for (x0, x1, lift) in ((10, 14, ll), (17, 21, lr)):
            c.rect(x0, 26 - lift, x1, 26 - lift, HI)
            c.rect(x0, 27 - lift, x1, 27 - lift, LO)
    else:
        nx, nl, fx, fl = side_legs(f)
        if fx is not None:
            c.rect(fx - 1, 26 - fl, fx + 3, 26 - fl, LO)
            c.rect(fx - 1, 27 - fl, fx + 3, 27 - fl, DK)
        c.rect(nx - 1, 26 - nl, nx + 3, 26 - nl, HI)
        c.rect(nx - 1, 27 - nl, nx + 3, 27 - nl, LO)
    c.outline()
    return c


# ---------------------------------------------------------------- bottoms

def pants_cell(kind, d, f):
    c = Cell()
    long_end = {0: 25, 2: 24}.get(kind, 25)
    if d in (DOWN, UP):
        ll, lr = leg_lift_front(f)
        if kind == 1:
            c.fill(11, 21, 20, 21, HI, MID)
            c.fill(10, 22, 21, 24, HI, MID, LO)
        else:
            c.fill(11, 21, 20, 22, HI, MID)
            c.fill(11, 23, 14, long_end - ll, HI, MID)
            c.fill(17, 23, 20, long_end - lr, MID, LO)
    else:
        nx, nl, fx, fl = side_legs(f)
        if kind == 1:
            c.fill(12, 21, 19, 21, HI, MID)
            c.fill(11, 22, 20, 24, HI, MID, LO)
        else:
            c.fill(12, 21, 19, 22, HI, MID)
            if fx is not None:
                c.fill(fx, 23, fx + 3, long_end - fl, LO, LO)
            c.fill(nx, 23, nx + 3, long_end - nl, HI, MID)
    c.outline()
    return c


# ---------------------------------------------------------------- tops

T, S, S2 = 240, 205, 170
UNDER = (236, 232, 222, 255)


def torso(c, d):
    if d in (DOWN, UP):
        c.fill(11, 14, 20, 21, T, S, S2)
        c.fill(12, 13, 19, 13, T, S)
    else:
        c.fill(12, 14, 19, 21, T, S, S2)
        c.fill(13, 13, 18, 13, T, S)


def arms(c, d, f, end=20, cuff=False):
    """Sleeves. end = last sleeve row (20 = long)."""
    if d in (DOWN, UP):
        ul, ur = arm_up_front(f)
        e1 = min(end, 20 - ul)
        e2 = min(end, 20 - ur)
        c.fill(9, 14, 10, e1, 225, 205)
        c.fill(21, 14, 22, e2, 200, 170)
    else:
        ax = side_arm_x(f)
        c.fill(ax, 14, ax + 2, end, 225, 195)


def top_cells(style, d, f):
    top, under, trim = Cell(), Cell(), Cell()
    front = d == DOWN
    side = d == LEFT
    back = d == UP
    cx0, cx1 = (15, 16) if not side else (12, 13)

    if style == 0:  # dress shirt, long sleeves, collar, tie
        torso(top, d)
        arms(top, d, f)
        if front:
            top.erase(15, 13)
            top.erase(16, 13)
            for p in ((13, 13), (14, 14), (17, 14), (18, 13)):
                top.put(*p, DK)
            top.rect(16, 15, 16, 21, LO)
            trim.rect(15, 14, 16, 15, T)
            trim.rect(15, 16, 16, 19, T)
            trim.rect(15, 20, 16, 20, S)
        elif side:
            top.erase(13, 13)
            trim.rect(12, 15, 12, 19, T)
        else:
            top.rect(13, 13, 18, 13, DK)
    elif style == 1:  # t-shirt, short sleeves, stripe
        torso(top, d)
        arms(top, d, f, end=16)
        if front or back:
            top.erase(15, 13)
            top.erase(16, 13)
            trim.rect(11, 17, 20, 18, T)
        else:
            top.erase(13, 13)
            trim.rect(12, 17, 19, 18, T)
    elif style == 2:  # suit jacket, shirt V, tie
        torso(top, d)
        arms(top, d, f)
        if front:
            for (x0, x1, y) in ((14, 17, 13), (14, 17, 14), (15, 16, 15), (15, 16, 16), (15, 16, 17), (15, 16, 18)):
                for x in range(x0, x1 + 1):
                    top.erase(x, y)
                    under.put(x, y, UNDER)
            trim.rect(15, 14, 16, 17, T)
            trim.rect(15, 18, 16, 18, S)
            top.rect(12, 19, 13, 19, DK)
            top.rect(11, 21, 20, 21, S2)
        elif side:
            top.erase(12, 14)
            top.erase(12, 15)
            under.rect(12, 14, 12, 15, UNDER)
            top.rect(12, 21, 19, 21, S2)
        else:
            top.rect(15, 17, 16, 21, LO)
    elif style == 3:  # hoodie, pocket, strings
        torso(top, d)
        arms(top, d, f)
        if front:
            top.erase(15, 13)
            top.erase(16, 13)
            top.fill(13, 18, 18, 20, S, S, S2)
            top.rect(13, 18, 18, 18, DK)
            trim.rect(14, 14, 14, 16, T)
            trim.rect(17, 14, 17, 16, T)
        elif back:
            top.fill(12, 11, 19, 12, S, S)
        else:
            top.fill(16, 11, 19, 13, S, S)
            top.fill(13, 18, 17, 20, S, S)
    elif style == 4:  # open cardigan with rib trim
        torso(top, d)
        arms(top, d, f)
        if front:
            for (x0, x1, y) in ((14, 17, 13), (14, 17, 14)):
                for x in range(x0, x1 + 1):
                    top.erase(x, y)
                    under.put(x, y, UNDER)
            for y in range(15, 22):
                for x in (15, 16):
                    top.erase(x, y)
                    under.put(x, y, UNDER)
            trim.rect(11, 21, 14, 21, T)
            trim.rect(17, 21, 20, 21, S)
            trim.rect(9, 20, 10, 20, T)
            trim.rect(21, 20, 22, 20, S)
        elif side:
            top.erase(12, 14)
            top.erase(12, 15)
            under.rect(12, 14, 12, 21, UNDER)
            top.erase(12, 16)
            top.erase(12, 17)
            top.erase(12, 18)
            top.erase(12, 19)
            top.erase(12, 20)
            top.erase(12, 21)
            trim.rect(13, 21, 19, 21, T)
        else:
            trim.rect(11, 21, 20, 21, T)
    else:  # style 5: dress
        torso(top, d)
        arms(top, d, f, end=16)
        if d in (DOWN, UP):
            top.fill(10, 22, 21, 24, T, S, S2)
            trim.rect(11, 19, 20, 19, T)
            if front:
                top.erase(15, 13)
                top.erase(16, 13)
                top.erase(14, 13)
                top.erase(17, 13)
        else:
            top.fill(11, 22, 20, 24, T, S, S2)
            trim.rect(12, 19, 19, 19, T)
            top.erase(13, 13)
            top.erase(14, 13)
    top.outline()
    trim.outline()
    return top, under, trim


# ---------------------------------------------------------------- hair

H = 236
HS = 204


def hair_shade(c, top_y, textured=False):
    for (x, y) in list(c.p):
        v = H
        if x >= 18:
            v = HS
        if y == top_y + 1 and 13 <= x <= 15:
            v = 255
        if textured:
            v = H if ((x // 2 + y // 2) % 2 == 0) else HS
        c.p[(x, y)] = v


HAIR = {
    # style: (top, vol, fringe_end, sides_to, back_to, notch)
    'short': (2, 0, 5, 7, 10, [(16, 5), (17, 5), (18, 5)]),
    'buzz': (3, 0, 4, 6, 9, []),
    'messy': (1, 1, 5, 7, 10, [(15, 5), (16, 5)]),
    'long': (2, 0, 5, 7, 11, [(16, 5), (17, 5)]),
    'bob': (2, 1, 5, 11, 11, [(16, 5), (17, 5)]),
    'pony': (2, 0, 5, 7, 10, [(15, 5), (16, 5)]),
}


def ellipse(c, cx, cy, rx, ry):
    for y in range(0, 32):
        for x in range(0, 32):
            if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0:
                c.put(x, y, H)


def hair_cells(style, d, f):
    """Returns (back, front) cells for hair style index 0..7."""
    names = ['short', 'buzz', 'messy', 'long', 'bob', 'pony', 'afro', 'bald']
    name = names[style]
    back, front = Cell(), Cell()
    if name == 'bald':
        return back, front

    if name == 'afro':
        if d == DOWN:
            ellipse(front, 15.5, 5.8, 8.6, 6.6)
            front.erase_rect(12, 6, 19, 13)
            front.erase_rect(0, 12, 31, 31)
            # keep side puffs beside the face down to y 10
            for y in range(7, 11):
                for x in (9, 10, 11, 20, 21, 22):
                    front.put(x, y, H)
        elif d == UP:
            ellipse(front, 15.5, 6.5, 8.6, 7.4)
            front.erase_rect(0, 14, 31, 31)
        else:
            ellipse(front, 15.5, 5.8, 8.6, 6.6)
            front.erase_rect(0, 7, 15, 13)
            front.erase_rect(0, 12, 31, 31)
            for y in range(7, 11):
                for x in (16, 17, 18, 19, 20, 21):
                    front.put(x, y, H)
        hair_shade(front, 0, textured=True)
        front.outline()
        return back, front

    top, vol, fe, sides, back_to, notch = HAIR[name]
    long_len = {'long': 20, 'bob': 12}.get(name)

    if d == DOWN:
        for y in range(top, fe + 1):
            if y == top:
                x0, x1 = 12, 19
            else:
                x0, x1 = 11 - vol, 20 + vol
            front.rect(x0, y, x1, y, H)
        for y in range(fe + 1, sides + 1):
            front.rect(11 - vol, y, 11, y, H)
            front.rect(20, y, 20 + vol, y, H)
        if long_len:
            for y in range(sides + 1, long_len + 1):
                front.rect(10, y, 12, y, H)
                front.rect(19, y, 21, y, H)
        for p in notch:
            front.erase(*p)
        if name == 'messy':
            for x in (12, 14, 17, 19):
                front.put(x, 0, H)
                front.put(x, 1, H)
    elif d == UP:
        for y in range(top, back_to + 1):
            if y == top:
                x0, x1 = 12, 19
            else:
                x0, x1 = 11 - vol, 20 + vol
            front.rect(x0, y, x1, y, H)
        if name == 'buzz':
            front.erase_rect(11, 9, 20, 9)
        if name == 'messy':
            for x in (12, 14, 17, 19):
                front.put(x, 0, H)
                front.put(x, 1, H)
        if long_len:
            for y in range(back_to + 1, long_len + 1):
                wid = 10 if y < long_len else 12
                front.rect(wid, y, 31 - wid, y, H)
        if name == 'pony':
            front.rect(14, 8, 17, 8, H)
            front.rect(14, 9, 17, 16, H)
            front.rect(15, 17, 16, 18, H)
    else:  # LEFT
        for y in range(top, fe + 1):
            if y == top:
                x0, x1 = 12, 18
            else:
                x0, x1 = 11, 19 + vol
            front.rect(x0, y, x1, y, H)
        if name != 'buzz':
            front.put(10, top + 1, H)
            front.put(10, top + 2, H)
        front.rect(15, fe + 1, 16, 7, H)
        front.rect(18, fe + 1, 19 + vol, back_to, H)
        if name == 'messy':
            for x in (12, 14, 16, 18):
                front.put(x, 0, H)
                front.put(x, 1, H)
        if long_len:
            for y in range(back_to + 1, long_len + 1):
                front.rect(17, y, 21, y, H)
        if name == 'pony':
            for (x0, x1, y) in ((20, 21, 6), (20, 22, 7), (21, 22, 8), (21, 22, 9), (21, 22, 10),
                                (21, 22, 11), (20, 21, 12), (20, 21, 13), (20, 21, 14), (20, 21, 15), (20, 20, 16)):
                front.rect(x0, y, x1, y, H)
    hair_shade(front, top, textured=(name == 'buzz'))
    front.outline()
    return back, front


# ---------------------------------------------------------------- facial hair + glasses

def facial_cell(kind, d, f):
    c = Cell()
    if d == DOWN:
        if kind == 1:
            c.rect(13, 10, 18, 10, H)
        else:
            c.rect(12, 10, 19, 10, H)
            c.rect(12, 11, 14, 11, H)
            c.rect(17, 11, 19, 11, H)
            c.rect(12, 12, 19, 12, H)
            c.rect(13, 13, 18, 13, HS)
    elif d == LEFT:
        if kind == 1:
            c.rect(10, 10, 12, 10, H)
        else:
            c.rect(11, 10, 14, 10, H)
            c.rect(11, 11, 15, 11, H)
            c.rect(11, 12, 15, 12, H)
            c.rect(12, 13, 15, 13, HS)
    if c.p:
        c.outline(HS)
    return c


FRAME = (98, 86, 106, 255)


def glasses_cell(d, f):
    c = Cell()
    if d == DOWN:
        for x0 in (12, 17):
            c.rect(x0, 7, x0 + 2, 7, FRAME)
            c.rect(x0, 10, x0 + 2, 10, FRAME)
            c.rect(x0, 8, x0, 9, FRAME)
            c.rect(x0 + 2, 8, x0 + 2, 9, FRAME)
        c.rect(15, 8, 16, 8, FRAME)
        c.put(11, 8, FRAME)
        c.put(20, 8, FRAME)
    elif d == LEFT:
        c.rect(11, 7, 13, 7, FRAME)
        c.rect(11, 10, 13, 10, FRAME)
        c.rect(11, 8, 11, 9, FRAME)
        c.rect(13, 8, 13, 9, FRAME)
        c.rect(14, 8, 16, 8, FRAME)
    return c


# ---------------------------------------------------------------- assemble

def build():
    sheets = []  # (name, tinted?, fn(d, f) -> Cell)
    sheets.append(('skin', True, skin_cell))
    sheets.append(('face', False, face_cell))
    sheets.append(('shoes', True, shoes_cell))
    sheets.append(('glasses', False, glasses_cell))
    for k in range(3):
        sheets.append(('pants%d' % k, True, lambda d, f, k=k: pants_cell(k, d, f)))
    for k in (1, 2):
        sheets.append(('facial%d' % k, True, lambda d, f, k=k: facial_cell(k, d, f)))
    for s in range(6):
        sheets.append(('top%d' % s, True, lambda d, f, s=s: top_cells(s, d, f)[0]))
        sheets.append(('under%d' % s, False, lambda d, f, s=s: top_cells(s, d, f)[1]))
        sheets.append(('trim%d' % s, True, lambda d, f, s=s: top_cells(s, d, f)[2]))
    for h in range(8):
        sheets.append(('hairback%d' % h, True, lambda d, f, h=h: hair_cells(h, d, f)[0]))
        sheets.append(('hair%d' % h, True, lambda d, f, h=h: hair_cells(h, d, f)[1]))
    return sheets


def render_sheet(fn, tinted):
    img = Image.new('RGBA', (SW, SH), (0, 0, 0, 0))
    px = img.load()
    for d in (DOWN, LEFT, RIGHT, UP):
        for f in range(3):
            cell = fn(LEFT, f).mirrored() if d == RIGHT else fn(d, f)
            for (x, y), v in cell.p.items():
                col = (v, v, v, 255) if tinted else v
                px[f * 32 + x, d * 32 + y] = col
    return img


def main():
    out_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out')
    os.makedirs(out_dir, exist_ok=True)
    sheets = build()
    assert len(sheets) == 43, len(sheets)
    rows = (len(sheets) + ATLAS_COLS - 1) // ATLAS_COLS
    atlas = Image.new('RGBA', (ATLAS_COLS * SW, rows * SH), (0, 0, 0, 0))
    for i, (name, tinted, fn) in enumerate(sheets):
        atlas.paste(render_sheet(fn, tinted), ((i % ATLAS_COLS) * SW, (i // ATLAS_COLS) * SH))
    path = os.path.join(out_dir, 'agent_parts.png')
    atlas.save(path, optimize=True)
    print('wrote', path, atlas.size)


if __name__ == '__main__':
    main()
