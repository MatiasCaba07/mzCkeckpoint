#!/usr/bin/env python3
"""Genera las texturas de la barra de vida de la Ballena Blanca (marco en forma de espada, relleno blanco/rojo, 4 iconos de fase). Pixel art procedural, 100 % propio."""
import math, os, random
from PIL import Image, ImageDraw
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/mzcheckpoint/textures/gui')
random.seed(7)
def C(h, a=255): return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)

# ---------------------------------------------------------------- frame 320x44 (bar area 240x10 at 40,24 stays free)
W, H = 320, 44
fr = Image.new('RGBA', (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(fr)
STEEL = [C(0x8f86c9), C(0x514a78), C(0x353052), C(0x24203a), C(0x181526)]
def plate(x0, x1, y0, y1, up):
    for i, y in enumerate(range(y0, y1 + 1)):
        k = i if up else (y1 - y0 - i)
        d.line([(x0, y), (x1, y)], fill=STEEL[min(k, 4)])
# glow under the plates (violet haze)
for i in range(4): d.line([(40, 18 - i), (280, 18 - i)], fill=C(0x7a5cff, 70 - i * 16)); d.line([(40, 39 + i), (280, 39 + i)], fill=C(0x7a5cff, 70 - i * 16))
plate(36, 280, 19, 23, True)                    # upper plate
plate(36, 280, 34, 38, False)                   # lower plate
d.line([(36, 19), (280, 19)], fill=C(0xc9bfff)); d.line([(36, 38), (280, 38)], fill=C(0x6a5cc0))
d.rectangle([40, 24, 279, 33], fill=C(0x14101f))  # bar well (dark); the fill is drawn on top
d.line([(40, 24), (279, 24)], fill=C(0x07050d)); d.line([(40, 33), (279, 33)], fill=C(0x2c2548))
# arrow tip (right)
d.polygon([(278, 15), (300, 21), (319, 28), (300, 35), (278, 42), (278, 38), (292, 33), (300, 29), (292, 25), (278, 23)], fill=C(0x4a4472), outline=C(0x1c1830))
d.polygon([(280, 18), (297, 23), (310, 28), (297, 33), (280, 38)], fill=C(0x24203a))
d.polygon([(284, 25), (296, 28), (284, 31)], fill=C(0xb9a8ff))        # inner glow
for (sx, sy, ex, ey) in [(296, 21, 301, 12), (304, 24, 313, 17), (296, 35, 301, 43), (304, 32, 313, 40)]: d.line([(sx, sy), (ex, ey)], fill=C(0xa48cff), width=1)
# left cap + ornaments
d.polygon([(30, 20), (40, 18), (40, 39), (30, 37)], fill=C(0x3d3760), outline=C(0x181526))
for (x0, x1) in [(56, 112), (208, 264)]:                                  # fine lines either side of the title
    d.line([(x0, 12), (x1, 12)], fill=C(0x8b7be0, 150)); d.line([(x0, 13), (x1, 13)], fill=C(0x3a2f6e, 120))
    d.rectangle([x0 - 2 if x0 < 100 else x1 + 1, 11, x0 - 1 if x0 < 100 else x1 + 2, 14], fill=C(0xb9a8ff))
# small runes on the plates
for x in range(60, 270, 26): d.rectangle([x, 21, x + 2, 21], fill=C(0xd9d0ff, 160)); d.rectangle([x + 9, 36, x + 11, 36], fill=C(0x9c8cf0, 130))
fr.save(os.path.join(OUT, 'leviathan_bar_frame.png'))

# ---------------------------------------------------------------- fills 240x10
def fill(top, mid, bot, name, seed):
    r = random.Random(seed); im = Image.new('RGBA', (240, 10)); p = im.load()
    for y in range(10):
        t = y / 9.0; c = [int(top[i] * (1 - t * 2) + mid[i] * t * 2) if t < .5 else int(mid[i] * (2 - t * 2) + bot[i] * (t * 2 - 1)) for i in range(3)]
        for x in range(240):
            n = r.randint(-9, 9); sh = 0.88 + 0.12 * math.sin(x * 0.045 + y * .3)
            p[x, y] = tuple(max(0, min(255, int(v * sh) + n)) for v in c) + (255,)
    for x in range(240): p[x, 0] = tuple(min(255, v + 40) for v in p[x, 0][:3]) + (255,)
    for x in range(0, 240, 24):                                         # soft pixel segments like the mockup
        for y in range(10): p[x, y] = tuple(int(v * .8) for v in p[x, y][:3]) + (255,)
    im.save(os.path.join(OUT, name))
fill((0xfb, 0xf9, 0xff), (0xdc, 0xd4, 0xf6), (0x9a, 0x8c, 0xd4), 'leviathan_bar_fill.png', 1)
fill((0xff, 0x7a, 0x86), (0xd6, 0x2c, 0x42), (0x72, 0x0e, 0x22), 'leviathan_bar_fill_red.png', 2)

# ---------------------------------------------------------------- icons 40x32
def whale(body, shade, rim, eye, name, wound=False, tree=False, dark=False):
    s = 4; im = Image.new('RGBA', (40 * s, 32 * s), (0, 0, 0, 0)); g = ImageDraw.Draw(im)
    cx, cy = 20 * s, 17 * s
    g.ellipse([cx - 16 * s, cy - 15 * s, cx + 16 * s, cy + 15 * s], outline=C(rim, 90), width=s)           # aura ring
    g.ellipse([cx - 11 * s, cy - 8 * s, cx + 16 * s, cy + 8 * s], fill=C(body))                                # body
    g.polygon([(cx - 12 * s, cy - 2 * s), (cx - 17 * s, cy - 9 * s), (cx - 19 * s, cy - 3 * s), (cx - 19 * s, cy + 4 * s), (cx - 16 * s, cy + 10 * s), (cx - 11 * s, cy + 3 * s)], fill=C(body))   # tail
    g.polygon([(cx + 0 * s, cy + 5 * s), (cx - 5 * s, cy + 12 * s), (cx + 6 * s, cy + 7 * s)], fill=C(shade))  # fin
    g.ellipse([cx - 6 * s, cy + 1 * s, cx + 14 * s, cy + 8 * s], fill=C(shade))                                # belly shade
    g.line([(cx + 8 * s, cy + 3 * s), (cx + 15 * s, cy + 2 * s)], fill=C(0x2a2440), width=s)                   # mouth
    ex, ey = cx + 9 * s, cy - 2 * s; g.rectangle([ex - s, ey - s, ex + s, ey + s], fill=C(eye))
    if wound:
        g.line([(ex - 3 * s, ey - 3 * s), (ex + 3 * s, ey + 3 * s)], fill=C(0xff2a3a), width=s); g.line([(ex - 3 * s, ey + 3 * s), (ex + 3 * s, ey - 3 * s)], fill=C(0xff2a3a), width=s)
        g.line([(cx - 2 * s, cy - 8 * s), (cx + 3 * s, cy - 2 * s)], fill=C(0xaa1428), width=s)
    if tree:
        g.rectangle([cx - 14 * s, cy - 14 * s, cx - 12 * s, cy - 4 * s], fill=C(0xb9a8ff))
        g.ellipse([cx - 19 * s, cy - 18 * s, cx - 7 * s, cy - 8 * s], outline=C(0xb9a8ff), width=s)
    im = im.resize((40, 32), Image.NEAREST)
    # 1px dark outline
    o = Image.new('RGBA', (40, 32), (0, 0, 0, 0)); a = im.load(); b = o.load()
    for y in range(32):
        for x in range(40):
            if a[x, y][3] > 200: b[x, y] = a[x, y]
            elif a[x, y][3] > 0: b[x, y] = a[x, y]
    for y in range(32):
        for x in range(40):
            if a[x, y][3] > 200 and not dark: continue
    out = Image.new('RGBA', (40, 32), (0, 0, 0, 0)); q = out.load()
    for y in range(32):
        for x in range(40):
            if b[x, y][3] > 200: q[x, y] = b[x, y]
            else:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    X, Y = x + dx, y + dy
                    if 0 <= X < 40 and 0 <= Y < 32 and b[X, Y][3] > 200: q[x, y] = C(rim if dark else 0x2a2440, 255 if dark else 230); break
                else:
                    if b[x, y][3] > 0: q[x, y] = b[x, y]
    out.save(os.path.join(OUT, name))
whale(0xf1eefb, 0xb9b2dc, 0x9b8cff, 0x15121f, 'leviathan_bar_icon_1.png')
whale(0xf1eefb, 0xb9b2dc, 0xc8b8ff, 0x15121f, 'leviathan_bar_icon_2.png')
whale(0xe6e0f4, 0xa9a0cc, 0xff5a6a, 0xff2a3a, 'leviathan_bar_icon_3.png', wound=True)
whale(0x3b3552, 0x28233a, 0xb9a8ff, 0xff4a5a, 'leviathan_bar_icon_4.png', wound=True, dark=True)
whale(0x2c2740, 0x1d1a2c, 0xc084ff, 0xff4a5a, 'leviathan_bar_icon_5.png', wound=True, tree=True, dark=True)
print('ok')
