#!/usr/bin/env python3
"""Texturas de la barra de la Ballena Blanca en ALTA resolucion (4x; el cliente las dibuja reducidas): marco en forma de espada con aura violeta,
relleno blanco / rojo y 5 iconos de fase. Arte procedural propio con supersampling."""
import math, os
from PIL import Image, ImageDraw, ImageFilter, ImageChops
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/mzcheckpoint/textures/gui')
S = 4; SS = 2           # texture scale vs logical px, supersampling
def C(h, a=255): return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)
def vgrad(w, h, stops):
    im = Image.new('RGBA', (w, h)); p = im.load()
    for y in range(h):
        t = y / max(1, h - 1)
        for i in range(len(stops) - 1):
            if stops[i][0] <= t <= stops[i + 1][0]:
                u = (t - stops[i][0]) / max(1e-6, stops[i + 1][0] - stops[i][0]); a, b = stops[i][1], stops[i + 1][1]
                c = tuple(int(a[k] + (b[k] - a[k]) * u) for k in range(4)); break
        for x in range(w): p[x, y] = c
    return im
def glow(layer, r, k=1.0):
    g = layer.filter(ImageFilter.GaussianBlur(r)); 
    if k != 1.0: g.putalpha(g.getchannel('A').point(lambda v: min(255, int(v * k))))
    return g
def paste_poly(canvas, pts, grad):
    m = Image.new('L', canvas.size, 0); ImageDraw.Draw(m).polygon(pts, fill=255)
    canvas.paste(grad, (0, 0), m)
def smooth(pts, n=10):                      # Catmull-Rom closed curve
    out = []; L = len(pts)
    for i in range(L):
        p0, p1, p2, p3 = pts[(i - 1) % L], pts[i], pts[(i + 1) % L], pts[(i + 2) % L]
        for k in range(n):
            t = k / n; t2, t3 = t * t, t * t * t
            out.append(tuple(0.5 * ((2 * p1[j]) + (-p0[j] + p2[j]) * t + (2 * p0[j] - 5 * p1[j] + 4 * p2[j] - p3[j]) * t2 + (-p0[j] + 3 * p1[j] - 3 * p2[j] + p3[j]) * t3) for j in (0, 1)))
    return out

# ======================================================================== FRAME 320x44 logical -> 1280x176
W, H = 320 * S, 44 * S; K = SS; w, h = W * K, H * K
fr = Image.new('RGBA', (w, h), (0, 0, 0, 0))
def X(v): return int(v * S * K)
metal = [(0, C(0xc8c0f4)), (.12, C(0x8c82cc)), (.5, C(0x3e3860)), (1, C(0x1c1830))]
# aura
aura = Image.new('RGBA', (w, h), (0, 0, 0, 0)); ad = ImageDraw.Draw(aura)
ad.polygon([(X(34), X(18)), (X(282), X(18)), (X(318), X(29)), (X(282), X(40)), (X(34), X(40))], fill=C(0x7a4cff, 150))
fr.alpha_composite(glow(aura, X(2.2), 1.3))
# blade body (upper + lower plates)
body = Image.new('RGBA', (w, h), (0, 0, 0, 0))
up = [(X(34), X(19.5)), (X(36), X(18.5)), (X(281), X(18.5)), (X(281), X(24)), (X(40), X(24)), (X(34), X(22.5))]
lo = [(X(34), X(37)), (X(40), X(33.5)), (X(281), X(33.5)), (X(281), X(39)), (X(36), X(39)), (X(34), X(38))]
paste_poly(body, up, vgrad(w, h, [(0, C(0xf2eeff)), (.07, C(0xa79ce6)), (.22, C(0x4d4680)), (.6, C(0x241f40)), (1, C(0x120f22))]))
paste_poly(body, lo, vgrad(w, h, [(0, C(0x120f22)), (.55, C(0x241f40)), (.82, C(0x4d4680)), (.93, C(0xa79ce6)), (1, C(0xf2eeff))]))
fr.alpha_composite(body)
d = ImageDraw.Draw(fr)
# bar well
d.rectangle([X(40), X(24), X(280), X(34)], fill=C(0x120e1e))
d.rectangle([X(40), X(24), X(280), X(24.5)], fill=C(0x05030a)); d.rectangle([X(40), X(33.5), X(280), X(34)], fill=C(0x3a3160))
# engraved runes on the plates
for x in range(52, 272, 14):
    d.rectangle([X(x), X(21), X(x + 4), X(21.4)], fill=C(0xe8e2ff, 150)); d.rectangle([X(x), X(21), X(x + .4), X(22.4)], fill=C(0xe8e2ff, 120))
    d.rectangle([X(x + 6), X(36.2), X(x + 9), X(36.6)], fill=C(0xb2a6f5, 120))
# arrow head with crystal fins
tip = Image.new('RGBA', (w, h), (0, 0, 0, 0))
paste_poly(tip, [(X(278), X(14)), (X(304), X(21)), (X(319), X(29)), (X(304), X(37)), (X(278), X(44)), (X(281), X(36)), (X(281), X(22))], vgrad(w, h, [(0, C(0xd9d2ff)), (.3, C(0x8c82cc)), (.65, C(0x3a3460)), (1, C(0x1c1830))]))
fr.alpha_composite(tip)
d = ImageDraw.Draw(fr)
d.polygon([(X(282), X(21)), (X(304), X(26)), (X(312), X(29)), (X(304), X(32)), (X(282), X(37))], fill=C(0x1a1530))
d.polygon([(X(288), X(26.5)), (X(302), X(29)), (X(288), X(31.5))], fill=C(0xcfc2ff))
crystals = Image.new('RGBA', (w, h), (0, 0, 0, 0)); cd = ImageDraw.Draw(crystals)
for pts in [[(284, 20), (314, 5), (300, 24)], [(298, 24), (319, 15), (309, 28)], [(284, 38), (314, 53), (300, 34)], [(298, 34), (319, 43), (309, 30)]]:
    cd.polygon([(X(a), X(b)) for a, b in pts], fill=C(0xb08cff, 230), outline=C(0xeee6ff))
fr.alpha_composite(glow(crystals, X(1.5), 1.2)); fr.alpha_composite(crystals)
# title lines with diamonds
d = ImageDraw.Draw(fr)
for (x0, x1, dx) in [(52, 113, 52), (207, 268, 268)]:
    for i in range(int(X(x1) - X(x0))):
        t = i / (X(x1) - X(x0)); a = int(200 * (t if x0 > 100 else 1 - t) ** .6)
        d.line([(X(x0) + i, X(12)), (X(x0) + i, X(12.3))], fill=C(0xc9bcff, a))
    cx = X(dx); cy = X(12.15); r = X(1.8); d.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], fill=C(0xe8e2ff))
# medallion ring behind the icon (compass rose)
ring = Image.new('RGBA', (w, h), (0, 0, 0, 0)); rd = ImageDraw.Draw(ring); cx, cy, R = X(20), X(22), X(17.5)
rd.ellipse([cx - R, cy - R, cx + R, cy + R], outline=C(0xa88cff, 200), width=X(.6)); rd.ellipse([cx - R * .84, cy - R * .84, cx + R * .84, cy + R * .84], outline=C(0x6a52c8, 160), width=X(.35))
for ang in (-90, 0, 90, 180):
    a = math.radians(ang); px, py = math.cos(a), math.sin(a)
    rd.polygon([(cx + px * R * 1.22, cy + py * R * 1.22), (cx + (px * .9 - py * .13) * R, cy + (py * .9 + px * .13) * R), (cx + (px * .9 + py * .13) * R, cy + (py * .9 - px * .13) * R)], fill=C(0xd2c4ff))
fr.alpha_composite(glow(ring, X(1.2), 1.4)); fr.alpha_composite(ring)
fr = fr.resize((W, H), Image.LANCZOS); fr.save(os.path.join(OUT, 'leviathan_bar_frame.png'))

# ======================================================================== FILLS 240x10 -> 960x40
def fill(stops, name, rim):
    fw, fh = 240 * S, 10 * S; im = vgrad(fw, fh, stops); p = im.load()
    for x in range(fw):                                              # soft diagonal sheen + pixel grain
        sh = 0.06 * math.sin(x * 0.018) + (0.07 if (x // (24 * S)) % 2 == 0 else 0)
        for y in range(fh):
            r, g, b, a = p[x, y]; n = ((x * 73856093 ^ y * 19349663) % 17 - 8) * 0.4
            p[x, y] = (max(0, min(255, int(r * (1 + sh) + n))), max(0, min(255, int(g * (1 + sh) + n))), max(0, min(255, int(b * (1 + sh) + n))), 255)
    d = ImageDraw.Draw(im); d.rectangle([0, 0, fw, 2], fill=rim); d.rectangle([0, fh - 3, fw, fh], fill=C(0, 70))
    for x in range(0, fw, 24 * S): d.line([(x, 0), (x, fh)], fill=C(0, 50), width=2)
    im.save(os.path.join(OUT, name))
fill([(0, C(0xffffff)), (.45, C(0xe6e0fa)), (1, C(0x9a8cd8))], 'leviathan_bar_fill.png', C(0xffffff, 200))
fill([(0, C(0xff8c96)), (.45, C(0xe0344c)), (1, C(0x6a0c20))], 'leviathan_bar_fill_red.png', C(0xffc0c8, 200))

# ======================================================================== ICONS 40x32 -> 160x128
def icon(body_top, body_bot, rim, eye, name, wound=False, tree=False, dark=False):
    iw, ih = 40 * S, 32 * S; K2 = 3; w2, h2 = iw * K2, ih * K2
    im = Image.new('RGBA', (w2, h2), (0, 0, 0, 0)); sc = S * K2
    def P(pts): return [(x * sc, y * sc) for x, y in pts]
    if tree:                                                      # glowing tree behind
        t = Image.new('RGBA', (w2, h2), (0, 0, 0, 0)); td = ImageDraw.Draw(t)
        td.polygon(P([(8, 29), (9.5, 14), (10.5, 14), (12, 29)]), fill=C(0xc084ff)); td.ellipse([x * sc for x in (2, 1, 18, 14)], fill=C(0xc084ff, 200))
        for bx in (4, 7, 10, 13): td.line([(bx * sc, 12 * sc), ((bx - 1.5) * sc, 6 * sc)], fill=C(0xe9d8ff), width=int(sc * .5))
        im.alpha_composite(glow(t, sc * 1.6, 1.5)); im.alpha_composite(t)
    ringl = Image.new('RGBA', (w2, h2), (0, 0, 0, 0)); rd = ImageDraw.Draw(ringl)
    rd.ellipse([x * sc for x in (4.2, 4.5, 35.8, 36.2)] if False else [x * sc for x in (4.5, 1.5, 35.5, 31.5)], outline=C(rim, 150), width=int(sc * .5))
    im.alpha_composite(glow(ringl, sc * 1.0, 1.2)); im.alpha_composite(ringl)
    # whale (faces right)
    pts0 = [(36.5, 18.5), (35.2, 14.0), (31.5, 10.6), (26.0, 8.6), (19.5, 8.4), (13.5, 10.0), (9.5, 12.6), (7.0, 12.2), (4.2, 8.0), (3.0, 6.8), (3.6, 11.0), (5.0, 14.6), (3.2, 20.8), (4.2, 22.0),
           (7.4, 19.6), (11.0, 21.6), (17.0, 24.0), (23.5, 24.2), (29.5, 22.8), (34.0, 21.4)]
    pts = [(20 + (x - 20) * 1.1, 16.5 + (y - 16.5) * 1.1) for x, y in pts0]
    sm = smooth(pts, 8); sm = [(x * sc, y * sc) for x, y in sm]
    shadow = Image.new('RGBA', (w2, h2), (0, 0, 0, 0)); ImageDraw.Draw(shadow).polygon(sm, fill=C(rim, 255))
    im.alpha_composite(glow(shadow, sc * 1.1, 0.9))
    o = Image.new('RGBA', (w2, h2), (0, 0, 0, 0)); ImageDraw.Draw(o).polygon(sm, fill=C(rim)); im.alpha_composite(o.filter(ImageFilter.MaxFilter(5)) if False else o)
    body = Image.new('RGBA', (w2, h2), (0, 0, 0, 0)); g = vgrad(w2, h2, [(0, C(body_top)), (.15, C(body_top)), (.62, C(body_bot)), (1, C(body_bot))])
    m = Image.new('L', (w2, h2), 0); ImageDraw.Draw(m).polygon(sm, fill=255); m = m.filter(ImageFilter.MinFilter(int(sc * .9) | 1)); body.paste(g, (0, 0), m); im.alpha_composite(body)
    d = ImageDraw.Draw(im)
    belly = smooth([(32, 19.8), (26, 22.6), (18, 22.4), (11, 20.2), (14, 19.6), (22, 20.6), (30, 18.8)], 8)
    d.polygon([(x * sc, y * sc) for x, y in belly], fill=C(0xffffff, 70 if not dark else 40))
    for gx in (20, 23, 26, 29): d.line([(gx * sc, 20.4 * sc), ((gx + 1.2) * sc, 22.3 * sc)], fill=C(0x6a5ca8, 110), width=int(sc * .22))     # throat grooves
    fin = smooth([(16, 19), (13, 24.6), (15.5, 26.4), (21, 22), (21, 19.6)], 6); d.polygon([(x * sc, y * sc) for x, y in fin], fill=C(body_bot)); d.line([(x * sc, y * sc) for x, y in fin[:-3]], fill=C(rim, 200), width=int(sc * .25))
    d.arc([x * sc for x in (27, 15.5, 36, 24)], 5, 55, fill=C(0x2a2440), width=int(sc * .35))                                   # mouth
    ex, ey = (20 + (28.6 - 20) * 1.1) * sc, (16.5 + (15.6 - 16.5) * 1.1) * sc; er = sc * .8
    d.ellipse([ex - er * 1.6, ey - er * 1.6, ex + er * 1.6, ey + er * 1.6], fill=C(0x1a1530, 120)); d.ellipse([ex - er, ey - er, ex + er, ey + er], fill=C(eye))
    d.ellipse([ex - er * .45, ey - er * .6, ex + er * .1, ey - er * .05], fill=C(0xffffff))
    if wound:
        cr = Image.new('RGBA', (w2, h2), (0, 0, 0, 0)); cd = ImageDraw.Draw(cr)
        cd.line([(ex - 3.4 * sc, ey - 3.6 * sc), (ex + 3.0 * sc, ey + 3.2 * sc)], fill=C(0xff2a3a), width=int(sc * .55)); cd.line([(ex - 3 * sc, ey + 3 * sc), (ex + 3.4 * sc, ey - 3.4 * sc)], fill=C(0xff2a3a), width=int(sc * .55))
        cd.line([(19 * sc, 9 * sc), (21 * sc, 12 * sc), (19.5 * sc, 15 * sc), (22 * sc, 18 * sc)], fill=C(0xd01830), width=int(sc * .45))
        im.alpha_composite(glow(cr, sc * .9, 1.6)); im.alpha_composite(cr)
    im = im.resize((iw, ih), Image.LANCZOS); im.save(os.path.join(OUT, name))
icon(0xffffff, 0xd2cbf0, 0x8f7cf0, 0x15121f, 'leviathan_bar_icon_1.png')
icon(0xffffff, 0xd2cbf0, 0xb59cff, 0x15121f, 'leviathan_bar_icon_2.png')
icon(0xf6f2ff, 0xc8bfe6, 0xff5a6a, 0xff2a3a, 'leviathan_bar_icon_3.png', wound=True)
icon(0x4a4466, 0x2a2542, 0xb9a8ff, 0xff4a5a, 'leviathan_bar_icon_4.png', wound=True, dark=True)
icon(0x3a3458, 0x221e38, 0xc084ff, 0xff4a5a, 'leviathan_bar_icon_5.png', wound=True, tree=True, dark=True)
print('ok')
