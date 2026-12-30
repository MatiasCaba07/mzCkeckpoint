#!/usr/bin/env python3
"""Texturas de la barra de Petelgeuse (4x; el cliente las dibuja reducidas): marco sostenido por dos Manos Invisibles,
rellenos violeta / carmesi e iconos de fase (ojo, mano, araña). Arte procedural propio."""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/mzcheckpoint/textures/gui')
S, SS = 4, 2
K = S * SS
INK, BODY, EDGE, GLOW = (7, 3, 12, 255), (24, 9, 38, 255), (132, 52, 196, 255), (150, 60, 230, 255)

def canvas(w, h): return Image.new('RGBA', (w * K, h * K))
def pt(p): return (p[0] * K, p[1] * K)
def poly(d, pts, fill): d.polygon([pt(p) for p in pts], fill=fill)
def limb(d, pts, w0, w1, col):
    n = len(pts) - 1
    for i in range(n):
        a, b = pts[i], pts[i + 1]
        wa, wb = w0 + (w1 - w0) * i / n, w0 + (w1 - w0) * (i + 1) / n
        ang = math.atan2(b[1] - a[1], b[0] - a[0]) + math.pi / 2
        c, s = math.cos(ang), math.sin(ang)
        poly(d, [(a[0] + c * wa / 2, a[1] + s * wa / 2), (b[0] + c * wb / 2, b[1] + s * wb / 2), (b[0] - c * wb / 2, b[1] - s * wb / 2), (a[0] - c * wa / 2, a[1] - s * wa / 2)], col)
        d.ellipse([pt((b[0] - wb / 2, b[1] - wb / 2)), pt((b[0] + wb / 2, b[1] + wb / 2))], fill=col)

def outlined(layer, r=0.7, col=EDGE):
    a = layer.getchannel('A')
    grown = a.filter(ImageFilter.MaxFilter(int(r * K) // 2 * 2 + 1))
    base = Image.new('RGBA', layer.size, col); base.putalpha(grown)
    base.alpha_composite(layer)
    return base

def aura(layer, r, k):
    g = Image.new('RGBA', layer.size, GLOW)
    g.putalpha(layer.getchannel('A').filter(ImageFilter.GaussianBlur(r * K)).point(lambda v: min(255, int(v * k))))
    g.alpha_composite(layer)
    return g

def finish(im): return im.resize((im.width // SS, im.height // SS), Image.LANCZOS)

def frame():
    W, H = 320, 44
    im = canvas(W, H); d = ImageDraw.Draw(im)
    # carril negro del relleno (area 240x10 en 40,24) con bordes rotos
    rnd = random.Random(7)
    top = [(34, 22)] + [(x, 22 - rnd.uniform(0, 1.6)) for x in range(44, 280, 9)] + [(286, 22)]
    bot = [(286, 36)] + [(x, 36 + rnd.uniform(0, 2.2)) for x in range(276, 40, -11)] + [(34, 36)]
    poly(d, top + bot, INK)
    poly(d, [(39, 23), (281, 23), (281, 35), (39, 35)], (0, 0, 0, 0))
    hands = canvas(W, H); h = ImageDraw.Draw(hands)
    for side in (1, -1):
        X = lambda x: x if side == 1 else W - x
        limb(h, [(X(2), 6), (X(8), 18), (X(20), 27), (X(30), 29)], 4, 9, BODY)                 # brazo
        poly(h, [(X(24), 20), (X(36), 22), (X(37), 37), (X(25), 38)], BODY)                     # palma
        limb(h, [(X(31), 22), (X(43), 17), (X(56), 18), (X(66), 22)], 4.6, 1.6, BODY)           # dedos que abrazan el carril
        limb(h, [(X(33), 26), (X(40), 24.5), (X(46), 23.6)], 3.2, 1.2, BODY)
        limb(h, [(X(31), 36), (X(45), 41), (X(60), 40), (X(72), 37)], 4.6, 1.4, BODY)
        limb(h, [(X(27), 22), (X(29), 11), (X(37), 8)], 4, 1.4, BODY)                           # pulgar
    im.alpha_composite(outlined(hands, 1.1))
    return finish(aura(im, 2.2, 0.9))

def fill(a, b, c):
    W, H = 240, 10
    im = canvas(W, H); p = im.load(); rnd = random.Random(3)
    for y in range(H * K):
        t = y / (H * K - 1)
        col = tuple(int(a[i] + (b[i] - a[i]) * min(1, t * 2)) if t < .5 else int(b[i] + (c[i] - b[i]) * (t - .5) * 2) for i in range(3))
        for x in range(W * K): p[x, y] = col + (255,)
    d = ImageDraw.Draw(im)
    for _ in range(42):                       # venas
        x, y = rnd.uniform(0, W), rnd.uniform(1, H - 1)
        path = [(x, y)]
        for _ in range(4):
            x += rnd.uniform(1.5, 5); y += rnd.uniform(-2.2, 2.2); path.append((x, y))
        d.line([pt(q) for q in path], fill=(12, 2, 18, 190), width=max(1, int(rnd.uniform(.4, 1) * K)))
    d.line([pt((0, 1.4)), pt((W, 1.4))], fill=(255, 225, 255, 80), width=K)
    return finish(im)

def icon(kind):
    W, H = 40, 32
    im = canvas(W, H); d = ImageDraw.Draw(im)
    if kind == 1:                             # el ojo desorbitado
        poly(d, [(6, 16), (13, 8), (20, 6), (27, 8), (34, 16), (27, 24), (20, 26), (13, 24)], BODY)
        d.ellipse([pt((13, 9)), pt((27, 23))], fill=(226, 214, 222, 255))
        d.ellipse([pt((17, 13)), pt((23, 19))], fill=(84, 120, 62, 255))
        d.ellipse([pt((19, 15)), pt((21, 17))], fill=INK)
        for q in ((9, 6), (31, 6), (20, 2)): limb(d, [q, ((q[0] + 20) / 2, (q[1] + 16) / 2 - 2)], 1, 2, BODY)
    elif kind == 2:                           # la mano
        poly(d, [(13, 16), (27, 16), (26, 27), (15, 27)], BODY)
        for x0, x1, y1 in ((14, 8, 7), (18, 15, 2), (22, 24, 2), (26, 32, 7)): limb(d, [(x0, 18), ((x0 + x1) / 2, (18 + y1) / 2 - 1), (x1, y1)], 4.2, 2, BODY)
        limb(d, [(15, 23), (7, 21), (4, 16)], 4, 2, BODY)
        limb(d, [(20, 27), (20, 31)], 8, 6, BODY)
    else:                                     # la araña
        d.ellipse([pt((14, 11)), pt((26, 25))], fill=BODY)
        d.ellipse([pt((16.5, 6)), pt((23.5, 13))], fill=BODY)
        for dy, far, tip in ((0, 8, 4), (3, 4, 14), (6, 5, 26), (8, 11, 31)):
            for side in (1, -1):
                X = lambda x: x if side == 1 else W - x
                limb(d, [(X(15), 15 + dy / 2), (X(far + 3), 10 + dy), (X(3), tip)], 2.6, 1.3, BODY)
        for x in (18.3, 21.7): d.ellipse([pt((x - .9, 8.4)), pt((x + .9, 10.2))], fill=(255, 70, 90, 255))
    return finish(aura(outlined(im, 0.9), 1.6, 1.1))

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    frame().save(f'{OUT}/petel_bar_frame.png')
    fill((150, 82, 210), (104, 38, 162), (52, 14, 92)).save(f'{OUT}/petel_bar_fill.png')
    fill((214, 62, 120), (150, 20, 72), (74, 4, 40)).save(f'{OUT}/petel_bar_fill_mad.png')
    for i in (1, 2, 3): icon(i).save(f'{OUT}/petel_bar_icon_{i}.png')
