#!/usr/bin/env python3
"""Procedural textures + JSON resources for the whale's interior blocks (own art, no vanilla textures). Run from the repo root: python3 tools/art/gen_whale_blocks.py"""
import json, math, os, random
import numpy as np
from PIL import Image

RES = 'src/main/resources/assets/mzcheckpoint'
N = 16
NAMES = {
    'whale_flesh': ('Whale Flesh', 'Carne de Ballena'), 'whale_flesh_lit': ('Glowing Whale Flesh', 'Carne de Ballena luminosa'),
    'whale_floor': ('Whale Stomach Floor', 'Suelo del Estomago'), 'whale_bone': ('Whale Bone', 'Hueso de Ballena'),
    'whale_valve': ('Whale Valve', 'Valvula de Ballena'), 'whale_valve_open': ('Exhausted Whale Valve', 'Valvula agotada'),
    'whale_valve_broken': ('Broken Whale Valve', 'Valvula rota'), 'whale_core': ('Whale Core', 'Nucleo de Ballena'),
    'whale_core_open': ('Beating Whale Core', 'Nucleo latiendo'),
}

def noise(seed, scale=4):
    r = np.random.RandomState(seed); g = r.rand(N // scale + 2, N // scale + 2)
    out = np.zeros((N, N))
    for y in range(N):
        for x in range(N):
            fx, fy = x / scale, y / scale; x0, y0 = int(fx), int(fy); tx, ty = fx - x0, fy - y0
            a = g[y0][x0] * (1 - tx) + g[y0][(x0 + 1)] * tx; b = g[y0 + 1][x0] * (1 - tx) + g[y0 + 1][(x0 + 1)] * tx
            out[y, x] = a * (1 - ty) + b * ty
    return out

def mix(c0, c1, t): return tuple(int(c0[i] + (c1[i] - c0[i]) * t) for i in range(3))
def tex(fn):
    img = np.zeros((N, N, 4), np.uint8)
    for y in range(N):
        for x in range(N): img[y, x] = (*fn(x, y), 255)
    return Image.fromarray(img)

def seamless(f):
    """Makes f(x,y) tile: blends with its wrapped copy."""
    return lambda x, y: f(x, y)

def flesh(lit):
    n1, n2 = noise(1, 4), noise(2, 2)
    def f(x, y):
        t = 0.55 * n1[y, x] + 0.45 * n2[y, x]
        c = mix((92, 22, 36), (178, 64, 74), t)
        vein = abs(math.sin((x * 0.9 + n1[y, x] * 6) * 1.3 + y * 0.35)) < 0.10
        if vein: c = mix(c, (60, 8, 26), 0.8)
        if lit and n2[y, x] > 0.70: c = mix(c, (255, 190, 90), min(1, (n2[y, x] - 0.70) * 5))
        return c
    return tex(f)

def floor():
    n1, n2 = noise(3, 4), noise(4, 2)
    def f(x, y):
        ridge = 0.5 + 0.5 * math.sin(y * 1.6 + n1[y, x] * 5)
        c = mix((70, 30, 40), (132, 70, 66), 0.5 * ridge + 0.5 * n2[y, x])
        if n2[y, x] > 0.78: c = mix(c, (140, 190, 70), 0.35)            # acid sheen
        return c
    return tex(f)

def bone():
    n1 = noise(5, 3)
    def f(x, y):
        c = mix((196, 186, 160), (232, 224, 200), n1[y, x])
        if (x * 7 + y * 3 + int(n1[y, x] * 9)) % 23 == 0: c = mix(c, (110, 98, 80), 0.7)    # cracks
        if y % 8 == 0 or x % 8 == 0: c = mix(c, (150, 138, 112), 0.35)
        return c
    return tex(f)

def valve(state):
    n1 = noise(6, 3)
    def f(x, y):
        dx, dy = x - 7.5, y - 7.5; r = math.hypot(dx, dy)
        base = mix((70, 18, 30), (120, 40, 50), n1[y, x])
        if state == 'closed':                                           # sealed sphincter: glowing amber ring + lobes
            if 4.0 < r < 6.8: base = mix((255, 150, 40), (255, 220, 120), 0.5 + 0.5 * math.sin(math.atan2(dy, dx) * 6))
            elif r <= 4.0: base = mix((150, 60, 30), (210, 110, 40), r / 4)
        elif state == 'open':                                           # exhausted: dark mouth, green gas, dim violet rim
            if r < 3.8: base = mix((10, 30, 18), (60, 140, 70), n1[y, x])
            elif r < 6.8: base = mix((90, 40, 120), (60, 24, 90), (r - 3.8) / 3)
        else:                                                           # broken: charred with cracks
            base = mix((24, 14, 16), (52, 34, 38), n1[y, x])
            if abs(dx - dy * 0.6) < 0.7 or abs(dx + dy * 1.4) < 0.6: base = (14, 8, 10)
            if r < 2.2: base = (120, 40, 20)
        return base
    return tex(f)

def core(open_):
    n1 = noise(7, 3)
    def f(x, y):
        dx, dy = x - 7.5, y - 7.5; r = math.hypot(dx, dy)
        shell = mix((28, 14, 52), (70, 30, 110), n1[y, x])
        if (x + y) % 5 == 0: shell = mix(shell, (120, 80, 190), 0.4)       # crystal facets
        if r < 5.6:
            heart = (255, 60, 60) if open_ else (110, 20, 50)
            glow = (255, 210, 190) if open_ else (170, 50, 90)
            shell = mix(heart, glow, max(0.0, 1 - r / 3.4))
        return shell
    return tex(f)

TEX = {'whale_flesh': flesh(False), 'whale_flesh_lit': flesh(True), 'whale_floor': floor(), 'whale_bone': bone(), 'whale_valve': valve('closed'),
       'whale_valve_open': valve('open'), 'whale_valve_broken': valve('broken'), 'whale_core': core(False), 'whale_core_open': core(True)}

os.makedirs(f'{RES}/textures/block', exist_ok=True)
for name, img in TEX.items():
    img.save(f'{RES}/textures/block/{name}.png')
    json.dump({'variants': {'': {'model': f'mzcheckpoint:block/{name}'}}}, open(f'{RES}/blockstates/{name}.json', 'w'), indent=2)
    json.dump({'parent': 'minecraft:block/cube_all', 'textures': {'all': f'mzcheckpoint:block/{name}'}}, open(f'{RES}/models/block/{name}.json', 'w'), indent=2)
    json.dump({'model': {'type': 'minecraft:model', 'model': f'mzcheckpoint:block/{name}'}}, open(f'{RES}/items/{name}.json', 'w'), indent=2)

def add_lang(path, idx):
    txt = open(path, encoding='utf-8').read().rstrip()
    assert txt.endswith('}')
    body = txt[:-1].rstrip()
    lines = ''.join(f',\n  "block.mzcheckpoint.{k}": "{v[idx]}"' for k, v in NAMES.items() if f'"block.mzcheckpoint.{k}"' not in txt)
    if lines: open(path, 'w', encoding='utf-8').write(body + lines + '\n}\n')
add_lang(f'{RES}/lang/en_us.json', 0); add_lang(f'{RES}/lang/es_es.json', 1)
print('ok', len(TEX), 'bloques')
