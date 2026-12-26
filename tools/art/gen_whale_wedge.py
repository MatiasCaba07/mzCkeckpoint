#!/usr/bin/env python3
"""Textura 16x16 de la Cuna de Resonancia de Flugel (llave ritual): cuna alargada de cristal azul hielo con marco de plata vieja, runas celestes, ojo central dorado palido.
Genera whale_wedge.png (normal) y whale_wedge_active.png (runas encendidas y halo, para cuando resuena con el arbol)."""
import math, os
from PIL import Image
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/mzcheckpoint/textures/item')
def C(h, a=255): return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)
N = 16
tip = (0.4, 15.6); back = (15.4, 0.6)
ax = (back[0] - tip[0], back[1] - tip[1]); L = math.hypot(*ax); ax = (ax[0] / L, ax[1] / L); nx = (-ax[1], ax[0])
def build(active):
    im = Image.new('RGBA', (N, N), (0, 0, 0, 0)); px = im.load(); info = {}
    for y in range(N):
        for x in range(N):
            dx, dy = x + .5 - tip[0], y + .5 - tip[1]; u = (dx * ax[0] + dy * ax[1]) / L; v = dx * nx[0] + dy * nx[1]
            hw = 4.1 * math.sin(math.pi * min(1, u / 1.02) ** 0.9) if 0 <= u <= 1.0 else -1       # widest near the middle-back, sharp tip, squared back
            if u > .9: hw = min(hw, 2.2)
            if hw > 0 and abs(v) <= hw: info[(x, y)] = (u, v, hw)
    OUTL = C(0x1b2540); SIL = [C(0xf0f4ff), C(0xc3cadb), C(0x8f98b0), C(0x5c6580)]; GOLD = [C(0xfff0b8), C(0xe0c470)]
    ICE = [C(0xffffff), C(0xdff6ff), C(0xa8e4ff), C(0x6cb8f0), C(0x3a76d0)]
    RUNE = C(0x9ff4ff) if not active else C(0xe6ffff); RUNE_D = C(0x38b8e8) if not active else C(0x7aeaff)
    for (x, y), (u, v, hw) in info.items():
        edge = abs(v) > hw - 1.05 or u < .04 or u > .93
        if edge:                                                    # aged silver frame: light on the upper-left, dark on the lower-right
            side = (v < 0) if (u > .1) else True
            c = SIL[0] if (v < -hw + 1.3 and u > .12 and (x + y) % 3) else SIL[1] if v < 0 else SIL[2] if (x + y) % 4 else SIL[3]
            if u > .9: c = SIL[2]
        else:                                                       # crystal body: white-ice near the middle, deeper blue toward the shadow edge
            t = (v / hw + 1) / 2                                    # 0 light side .. 1 shadow side
            k = min(4, int(1.0 + t * 3.0 + (0.7 if u < .3 else 0) - (abs(v) < .7) * 1.2))
            c = ICE[max(0, k)]
        px[x, y] = c
    # runes along both sides (alternating pixels so they read as glyphs)
    for (x, y), (u, v, hw) in info.items():
        if .22 < u < .86 and abs(abs(v) - hw * .5) < .5 and (int(u * 22) % 3 != 1): px[x, y] = RUNE if int(u * 22) % 2 else RUNE_D
    # central eye / star: pale-gold diamond with a luminous pupil
    cu = .6; ex, ey = tip[0] + ax[0] * L * cu, tip[1] + ax[1] * L * cu; cx, cy = int(ex), int(ey)
    for ddx, ddy, col in [(0, -1, GOLD[0]), (-1, 0, GOLD[1]), (1, 0, GOLD[0]), (0, 1, GOLD[1]), (-1, -1, GOLD[1] if not active else GOLD[0]), (1, 1, GOLD[1])]:
        if 0 <= cx + ddx < N and 0 <= cy + ddy < N: px[cx + ddx, cy + ddy] = col
    px[cx, cy] = C(0xffffff) if active else C(0x6fe9ff)
    if active:                                                      # halo + sparks: the wedge resonates
        for ddx, ddy in [(-2, 0), (2, 0), (0, -2), (0, 2)]:
            X, Y = cx + ddx, cy + ddy
            if 0 <= X < N and 0 <= Y < N and px[X, Y][3]: px[X, Y] = C(0xcfffff)
        for (sx, sy) in [(2, 3), (13, 6), (4, 10), (11, 13), (14, 2)]:
            if px[sx, sy][3] == 0: px[sx, sy] = C(0x9ff4ff, 200)
    # dark outline
    out = Image.new('RGBA', (N, N), (0, 0, 0, 0)); o = out.load()
    for y in range(N):
        for x in range(N):
            if px[x, y][3]: o[x, y] = px[x, y]
            else:
                for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    X, Y = x + ddx, y + ddy
                    if 0 <= X < N and 0 <= Y < N and px[X, Y][3] > 220 and (X, Y) in info: o[x, y] = OUTL; break
    return out
build(False).save(os.path.join(OUT, 'whale_wedge.png')); build(True).save(os.path.join(OUT, 'whale_wedge_active.png'))
a = build(False).resize((256, 256), Image.NEAREST); b = build(True).resize((256, 256), Image.NEAREST)
bg = Image.new('RGBA', (532, 276), (50, 48, 64, 255)); bg.alpha_composite(a, (10, 10)); bg.alpha_composite(b, (266, 10)); bg.save('/tmp/claude-0/tex/wedge_prev.png')
