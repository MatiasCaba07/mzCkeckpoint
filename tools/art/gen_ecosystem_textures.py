#!/usr/bin/env python3
"""Genera las texturas 32x32 del ecosistema de las Mabeasts (cuenta 5). Mismo metodo que gen_sanctuary_textures.py.
Uso: python3 tools/art/gen_ecosystem_textures.py <carpeta_textures_block> [<carpeta_preview>]
Todo es ORIGINAL y determinista (semillas fijas), sin red. Requiere Pillow y numpy.
Direccion artistica: tierra oscura del bosque, barro frio, roca parda con liquen, ramas secas, plumas negro-azuladas.
Ninguna textura copia recursos del juego ni de terceros.
"""
import sys, os, math
import numpy as np
from PIL import Image

N = 32
EARTH = [(30, 23, 18), (44, 34, 26), (60, 47, 34), (78, 62, 44), (98, 80, 56)]
MUD   = [(26, 21, 18), (38, 31, 26), (52, 43, 35), (68, 57, 46)]
ROCK  = [(36, 35, 34), (54, 52, 48), (74, 71, 65), (96, 92, 84), (118, 113, 102)]
MOSS  = [(40, 66, 32), (62, 96, 40), (90, 124, 50)]
BARK  = [(34, 26, 21), (52, 40, 31), (72, 56, 42), (96, 76, 54)]
WOOD  = [(120, 92, 60), (160, 128, 86), (196, 166, 118), (216, 190, 142)]
TWIG  = [(40, 30, 22), (62, 46, 32), (86, 66, 44), (112, 88, 58)]
FEATH = [(12, 12, 18), (26, 28, 42), (46, 52, 76), (78, 88, 116)]


def tile_noise(rng, cells, octaves=3):
    out = np.zeros((N, N)); amp, tot = 1.0, 0.0
    for o in range(octaves):
        c = cells * (2 ** o)
        g = rng.random((c, c))
        ys = np.linspace(0, c, N, endpoint=False); xs = np.linspace(0, c, N, endpoint=False)
        y0 = ys.astype(int); x0 = xs.astype(int); fy = ys - y0; fx = xs - x0
        fy = fy * fy * (3 - 2 * fy); fx = fx * fx * (3 - 2 * fx)
        y1 = (y0 + 1) % c; x1 = (x0 + 1) % c
        a = g[y0][:, x0]; b = g[y0][:, x1]; cc = g[y1][:, x0]; d = g[y1][:, x1]
        top = a * (1 - fx)[None, :] + b * fx[None, :]
        bot = cc * (1 - fx)[None, :] + d * fx[None, :]
        out += amp * (top * (1 - fy)[:, None] + bot * fy[:, None]); tot += amp; amp *= 0.5
    return out / tot


def ramp(colors, v):
    idx = np.clip((v * len(colors)).astype(int), 0, len(colors) - 1)
    return np.array(colors, dtype=np.uint8)[idx]


def img(a): return Image.fromarray(a.astype(np.uint8), "RGB")


def put(a, x, y, c): a[y % N, x % N] = c


def line(a, x0, y0, x1, y1, c):
    n = max(abs(x1 - x0), abs(y1 - y0), 1)
    for i in range(n + 1):
        put(a, round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), c)


def earth_base(rng, ramp_colors, lo=0.05, hi=0.8):
    v = 0.6 * tile_noise(rng, 4) + 0.4 * tile_noise(rng, 8)
    v = lo + (hi - lo) * (v - v.min()) / (v.max() - v.min() + 1e-9)
    a = ramp(ramp_colors, v).copy()
    return a, v


def pebbles(a, rng, n, colors):
    for _ in range(n):
        x, y = rng.integers(0, N, 2)
        c = colors[rng.integers(0, len(colors))]
        put(a, x, y, c)
        if rng.random() < 0.5: put(a, x + 1, y, colors[0])


def den_earth(rng):
    a, _ = earth_base(rng, EARTH, 0.0, 0.75)
    pebbles(a, rng, 26, [ROCK[1], ROCK[2], EARTH[0]])
    for _ in range(14):    # dry blades pressed flat
        x, y = rng.integers(0, N, 2); L = rng.integers(2, 5); d = rng.choice([-1, 1])
        line(a, x, y, x + d * L, y + rng.integers(-1, 2), (112, 96, 60))
    return a


def den_trampled(rng):
    a, _ = earth_base(rng, EARTH, 0.1, 0.9)
    for _ in range(10):    # scuffs: short parallel streaks of scraped earth
        x, y = rng.integers(0, N, 2); dx = rng.integers(3, 7)
        for k in range(3): line(a, x, y + k * 2, x + dx, y + k * 2 + 1, EARTH[4] if k != 1 else EARTH[1])
    pebbles(a, rng, 18, [ROCK[2], ROCK[3]])
    return a


def den_hollow(rng):
    a, _ = earth_base(rng, EARTH, 0.0, 0.5)
    for _ in range(9):     # fine roots and matted dry grass bedding
        x, y = rng.integers(0, N, 2); ang = rng.random() * 6.28
        px, py = float(x), float(y)
        for s in range(rng.integers(6, 12)):
            ang += (rng.random() - 0.5) * 0.9
            px += math.cos(ang); py += math.sin(ang)
            put(a, round(px), round(py), (112, 86, 56) if s % 3 else (86, 64, 42))
    for _ in range(7): put(a, *rng.integers(0, N, 2), MOSS[0])
    return a


def wallow(rng, top=False):
    a, v = earth_base(rng, MUD, 0.0, 0.9)
    m = tile_noise(rng, 3, 2)
    for y in range(N):
        for x in range(N):
            if m[y, x] > 0.68: a[y, x] = (74, 82, 88) if m[y, x] > 0.74 else (52, 58, 64)   # wet sheen
    pebbles(a, rng, 8, [MUD[3]])
    return a


def paw_top(rng):
    a = wallow(rng)
    rim, hole = (84, 72, 60), (18, 14, 12)
    def blob(cx, cy, rx, ry):
        for y in range(N):
            for x in range(N):
                d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
                if d <= 1.0: a[y, x] = hole
                elif d <= 1.6: a[y, x] = rim
    blob(16, 20, 5.0, 4.2)                       # pad
    for cx, cy in [(9, 12), (14, 8), (20, 8), (25, 12)]: blob(cx, cy, 2.2, 2.8)   # four toes
    for cx, cy in [(9, 12), (14, 8), (20, 8), (25, 12)]: line(a, cx, cy - 4, cx, cy - 5, (30, 24, 20))   # claws
    return a


def pig_furrow(rng):
    a = ramp(EARTH, np.zeros((N, N)) + 0.5).copy()
    base = tile_noise(rng, 4, 2)
    for y in range(N):
        wob = round(math.sin(y * 2 * math.pi / 16) * 1.2)
        for x in range(N):
            ridge = ((x + wob) % 8)
            v = 0.15 if ridge in (0, 1) else (0.55 if ridge in (4, 5) else 0.4)
            a[y, x] = ramp(EARTH, np.array([[min(0.99, v + (base[y, x] - 0.5) * 0.4)]]))[0, 0]
    pebbles(a, rng, 14, [ROCK[2], ROCK[3], ROCK[1]])
    return a


def pig_churned(rng):
    a, v = earth_base(rng, EARTH, 0.05, 0.95)
    cl = tile_noise(rng, 6, 1)
    for y in range(N):
        for x in range(N):
            if cl[y, x] > 0.62: a[y, x] = EARTH[min(4, int(v[y, x] * 5) + 1)]
    for _ in range(16): put(a, *rng.integers(0, N, 2), ROCK[rng.integers(1, 5)])
    for _ in range(3):
        x, y = rng.integers(2, N - 2, 2)
        for dx, dy in [(0, 0), (1, 0), (0, 1), (1, 1)]: put(a, x + dx, y + dy, ROCK[3] if dx + dy < 2 else ROCK[2])
    return a


def boulder(rng, moss):
    v = 0.55 * tile_noise(rng, 3) + 0.45 * tile_noise(rng, 7)
    v = (v - v.min()) / (v.max() - v.min() + 1e-9)
    a = ramp(ROCK, 0.1 + 0.8 * v).copy()
    for y in range(N):                           # faint strata
        if y % 8 == 3: a[y] = (a[y] * 0.78).astype(np.uint8)
    for _ in range(3):                           # cracks
        x, y = rng.integers(0, N, 2); ang = rng.random() * 6.28; px, py = float(x), float(y)
        for s in range(rng.integers(8, 15)):
            ang += (rng.random() - 0.5) * 1.1; px += math.cos(ang); py += math.sin(ang)
            put(a, round(px), round(py), ROCK[0]); put(a, round(px) + 1, round(py) + 1, ROCK[4])
    if moss:
        m = tile_noise(rng, 4, 2)
        for y in range(N):
            for x in range(N):
                w = m[y, x]
                if w > 0.62: a[y, x] = MOSS[min(2, int((w - 0.62) * 14))]
    return a


def nest_weave(rng):
    a = ramp(TWIG, np.full((N, N), 0.0)).copy()
    y = 0
    while y < N:
        h = int(rng.integers(2, 4)); off = int(rng.integers(0, N)); x = off
        while x < off + N:
            L = int(rng.integers(6, 14)); c = TWIG[int(rng.integers(1, 4))]
            for k in range(L):
                for r in range(h):
                    put(a, x + k, y + r, c if r < h - 1 else TWIG[0])
                if rng.random() < 0.25: put(a, x + k, y, TWIG[3])
            x += L + int(rng.integers(0, 2))
        y += h
    for _ in range(10): put(a, *rng.integers(0, N, 2), MOSS[0])
    for _ in range(4):                           # a few black feather barbs caught in the weave
        x, y = rng.integers(0, N, 2); line(a, x, y, x + 3, y - 1, FEATH[2])
    return a


def black_feather(rng):
    a, _ = earth_base(rng, [(20, 18, 17), (28, 25, 22), (38, 33, 28)], 0.0, 0.95)
    for _ in range(7):
        x, y = rng.integers(2, N - 2, 2); ang = rng.random() * 3.14 - 1.57; L = int(rng.integers(8, 13))
        dx, dy = math.cos(ang), math.sin(ang)
        for s in range(L):                       # rachis + barbs, tapering to the tip
            px, py = x + dx * s, y + dy * s
            put(a, round(px), round(py), FEATH[3] if s % 5 == 1 else FEATH[2])
            w = max(0, int((1 - s / L) * 3 + 0.5))
            for k in range(1, w + 1):
                put(a, round(px - dy * k), round(py + dx * k), FEATH[1]); put(a, round(px + dy * k), round(py - dx * k), FEATH[0])
    return a


def clawed_side(rng):
    v = tile_noise(rng, 2, 2)
    a = np.zeros((N, N, 3), np.uint8)
    for x in range(N):
        col = 0.5 * tile_noise(np.random.default_rng(7), 4, 1)[0, x] + 0.5 * rng.random() * 0.4
        for y in range(N):
            a[y, x] = ramp(BARK, np.array([[min(0.99, max(0.0, col + (v[y, x] - 0.5) * 0.5))]]))[0, 0]
    for x in range(0, N, 5):                     # vertical fissures
        for y in range(N):
            if rng.random() < 0.8: put(a, x + int(math.sin(y * 2 * math.pi / 16 + x) * 1.2), y, BARK[0])
    for g in range(3):                           # three parallel claw gashes exposing pale wood
        bx = 6 + g * 7
        for s in range(22):
            x = bx + s // 6; y = 5 + s
            put(a, x - 1, y, BARK[0]); put(a, x, y, WOOD[2] if s % 7 else WOOD[3]); put(a, x + 1, y, WOOD[1]); put(a, x + 2, y, BARK[0])
    return a


def clawed_top(rng):
    a = np.zeros((N, N, 3), np.uint8)
    for y in range(N):
        for x in range(N):
            d = math.hypot(x - 15.5, y - 15.5)
            if d > 14.5: a[y, x] = BARK[1] if d < 15.8 else BARK[0]
            else: a[y, x] = WOOD[int((math.sin(d * 1.7) + 1) * 1.99 * 0.5 + (0.6 if d < 3 else 0))] if d >= 0 else WOOD[0]
    return a


TEX = {
    "den_earth": den_earth, "den_trampled": den_trampled, "den_hollow": den_hollow, "wallow_mud": wallow, "paw_mud_top": paw_top,
    "pig_furrow": pig_furrow, "pig_churned": pig_churned,
    "boulder_rock": lambda r: boulder(r, False), "boulder_rock_mossy": lambda r: boulder(r, True),
    "nest_weave": nest_weave, "black_feather": black_feather, "clawed_log": clawed_side, "clawed_log_top": clawed_top,
}


def main():
    out = sys.argv[1]; prev = sys.argv[2] if len(sys.argv) > 2 else None
    os.makedirs(out, exist_ok=True)
    imgs = []
    for i, (name, fn) in enumerate(TEX.items()):
        rng = np.random.default_rng(9000 + i * 17)
        im = img(fn(rng)); im.save(os.path.join(out, name + ".png")); imgs.append((name, im))
    # paw_mud side = plain wallow mud variant (separate file so the top can differ)
    img(wallow(np.random.default_rng(9777))).save(os.path.join(out, "paw_mud.png"))
    if prev:
        os.makedirs(prev, exist_ok=True)
        sheet = Image.new("RGB", (len(imgs) * 100, 100), (20, 20, 20))
        for i, (_, im) in enumerate(imgs): sheet.paste(im.resize((96, 96), Image.NEAREST), (i * 100 + 2, 2))
        sheet.save(os.path.join(prev, "ecosystem_sheet.png"))
    print("texturas:", len(imgs) + 1)


if __name__ == "__main__":
    main()
