#!/usr/bin/env python3
"""Genera las texturas 32x32 de la coleccion de muestra del Santuario (Etapa 9.8).
Uso: python3 tools/art/gen_sanctuary_textures.py <carpeta_textures_block> [<carpeta_preview>]
Todo es determinista (semillas fijas) y sin dependencias de red. Requiere Pillow y numpy.
Direccion artistica: piedra caliza marfil, tallada y muy antigua; sombras frias azul-grisaceas; ceniza fina;
musgo SOLO en juntas y bordes inferiores (no cubre superficies); relieves con luz arriba-izquierda.
"""
import sys, os
import numpy as np
from PIL import Image

N = 32

# Rampa de piedra (oscuro -> claro). Calida en luces, fria en sombras.
STONE = [(70, 78, 84), (98, 106, 109), (126, 133, 132), (152, 157, 152), (178, 181, 170), (200, 201, 188), (219, 217, 202)]
ASH   = [(70, 70, 76), (96, 96, 102)]
MOSS  = [(38, 64, 30), (56, 90, 36), (80, 116, 44), (108, 142, 54), (134, 160, 72)]
GOLD  = [(120, 96, 52), (168, 140, 78), (206, 180, 110)]


def tile_noise(rng, cells, octaves=3):
    """Ruido de valor tileable (envolvente) en [0,1], NxN."""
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


def ramp(ramp_colors, v):
    """v en [0,1] -> color de la rampa (cuantizado, pixel art)."""
    idx = np.clip((v * len(ramp_colors)).astype(int), 0, len(ramp_colors) - 1)
    return np.array(ramp_colors, dtype=np.uint8)[idx]


def blocks_layout(rows):
    """Devuelve (id_de_bloque[N,N], borde_izq, borde_sup, borde_der, borde_inf) para un aparejo dado.
    rows = lista de (altura, ancho_de_sillar, desplazamiento). Las juntas son de 1 px."""
    ident = np.zeros((N, N), int); joint = np.zeros((N, N), bool)
    y = 0; bid = 0
    for h, w, off in rows:
        x = off
        while x < N + off:
            for yy in range(y, y + h):
                for xx in range(x, x + w):
                    ident[yy % N, xx % N] = bid
            for yy in range(y, y + h):
                joint[yy % N, x % N] = True
            bid += 1; x += w
        for xx in range(N):
            joint[y % N, xx] = True
        y += h
    return ident, joint


def shade_blocks(rng, ident, joint, base=3.4, spread=0.55, wear=0.0):
    """Capa base de sillares: cada uno con tono propio, bisel arriba-izq claro y abajo-der oscuro, junta en sombra."""
    n1 = tile_noise(rng, 4); n2 = tile_noise(rng, 8, 2)
    per = rng.random(ident.max() + 1) - 0.5
    v = base + per[ident] * spread * 2 + (n1 - 0.5) * 0.8 + (n2 - 0.5) * 0.6
    # biseles
    up = np.roll(joint, 1, 0); left = np.roll(joint, 1, 1)
    dn = np.roll(joint, -1, 0); rt = np.roll(joint, -1, 1)
    v = np.where(up & ~joint, v + 0.9, v)        # borde superior, recibe luz
    v = np.where(left & ~joint, v + 0.6, v)
    v = np.where(dn & ~joint, v - 0.8, v)        # borde inferior, sombra
    v = np.where(rt & ~joint, v - 0.5, v)
    v = np.where(joint, 0.15 + n1 * 0.6, v)
    # grano fino
    v += (rng.random((N, N)) - 0.5) * 0.45
    return v


def to_img(v, extra=None):
    px = ramp(STONE, np.clip(v / (len(STONE)), 0, 0.999))
    img = px.copy()
    if extra is not None:
        img = extra(img)
    return Image.fromarray(img, "RGB")


def crack(rng, v, start, steps, depth=1.7):
    x, y = start
    for _ in range(steps):
        v[y % N, x % N] -= depth
        for ox, oy in ((1, 0), (0, 1)):
            if rng.random() < 0.15: v[(y + oy) % N, (x + ox) % N] -= depth * 0.4
        x += rng.choice([-1, 0, 0, 1]); y += rng.choice([0, 1, 1, 1])
    return v


def moss_overlay(rng, img, v_mask_bias, amount):
    """Musgo en juntas y parte baja: umbral sobre ruido + sesgo vertical. Nunca cubre mas de ~`amount`."""
    n = tile_noise(rng, 6, 3)
    ys = np.linspace(0, 1, N)[:, None]
    m = n + v_mask_bias * (ys ** 2)
    thr = np.quantile(m, 1 - amount)
    mask = m >= thr
    t = tile_noise(rng, 8, 2)
    mp = ramp(MOSS, np.clip(t * 0.9 + 0.05, 0, 0.99))
    out = img.copy(); out[mask] = mp[mask]
    return out


def make_stone(rng):
    ident, joint = blocks_layout([(8, 16, 0), (8, 16, 8), (8, 16, 0), (8, 16, 8)])
    return to_img(shade_blocks(rng, ident, joint))


def make_bricks(rng):
    # ladrillos ornamentados: hiladas alternas, con una hilada de tono mas claro (friso)
    ident, joint = blocks_layout([(5, 10, 0), (5, 10, 5), (6, 10, 0), (5, 10, 5), (5, 10, 0), (6, 10, 5)])
    v = shade_blocks(rng, ident, joint, base=3.3, spread=0.5)
    # friso: la hilada de 6 px (y 10..15) se aclara un poco con una linea de puntos grabados
    v[11, ::2] -= 0.0
    v[12, 1::4] -= 0.9; v[13, 3::4] -= 0.9
    return to_img(v)


def make_cracked(rng):
    ident, joint = blocks_layout([(8, 16, 0), (8, 16, 8), (8, 16, 0), (8, 16, 8)])
    v = shade_blocks(rng, ident, joint, base=3.2, spread=0.6)
    v = crack(rng, v, (6, 1), 14); v = crack(rng, v, (22, 14), 12); v = crack(rng, v, (10, 20), 9)
    # erosion en una esquina de sillar: pixeles faltantes
    for (x, y) in ((17, 9), (18, 9), (17, 10), (3, 24), (4, 24), (29, 28)):
        v[y, x] = 0.7
    img = to_img(v)
    arr = np.array(img)
    # ceniza: motas gris oscuro dispersas en las grietas (v bajo)
    mask = v < 1.2
    arr[mask & (rng.random((N, N)) < 0.5)] = np.array(ASH[0], np.uint8)
    return Image.fromarray(arr, "RGB")


def make_mossy(rng):
    ident, joint = blocks_layout([(8, 16, 0), (8, 16, 8), (8, 16, 0), (8, 16, 8)])
    v = shade_blocks(rng, ident, joint, base=3.2)
    img = np.array(to_img(v))
    # musgo: SOLO en juntas y borde inferior; ~16% de la cara
    n = tile_noise(rng, 6, 3)
    ys = np.linspace(0, 1, N)[:, None]
    near_joint = joint | np.roll(joint, 1, 0) | np.roll(joint, -1, 0) | np.roll(joint, 1, 1)
    m = n * 0.8 + near_joint * 0.45 + (ys ** 3) * 0.25
    mask = m >= np.quantile(m, 0.80)
    t = tile_noise(rng, 8, 2)
    mp = ramp(MOSS, np.clip(t, 0, 0.99))
    img[mask] = mp[mask]
    return Image.fromarray(img, "RGB")


def make_carved(rng):
    """Sillar cuadrado con relieve: anillo y marcas radiales (las 'marcas grabadas' del libro)."""
    ident = np.zeros((N, N), int); joint = np.zeros((N, N), bool)
    joint[0, :] = True; joint[:, 0] = True
    v = shade_blocks(rng, ident, joint, base=3.4, spread=0.2)
    c = (N - 1) / 2.0
    yy, xx = np.mgrid[0:N, 0:N]
    r = np.hypot(xx - c, yy - c); ang = np.arctan2(yy - c, xx - c)
    ring = (np.abs(r - 11) < 1.2) | (np.abs(r - 7) < 0.8)
    ticks = (r > 8.2) & (r < 10) & (np.cos(ang * 8) > 0.9)
    core = r < 2.4
    inc = ring | ticks | core
    # surco (grabado): sombra interior arriba-izq, luz abajo-der
    v = np.where(inc, v - 1.4, v)
    shadow = np.roll(inc, 1, 0) | np.roll(inc, 1, 1)
    light = np.roll(inc, -1, 0) | np.roll(inc, -1, 1)
    v = np.where(light & ~inc, v + 0.7, v)
    v = np.where(shadow & ~inc, v - 0.3, v)
    img = np.array(to_img(v))
    # vestigio de dorado desgastado dentro del surco central (muy escaso)
    gm = core & (rng.random((N, N)) < 0.55)
    img[gm] = np.array(GOLD[0], np.uint8)
    return Image.fromarray(img, "RGB")


def make_pillar_side(rng):
    """Fuste: tambores horizontales + estrias verticales suaves."""
    ident, joint = blocks_layout([(16, 32, 0), (16, 32, 0)])
    v = shade_blocks(rng, ident, joint, base=3.5, spread=0.2)
    flute = np.sin(np.arange(N) / N * 2 * np.pi * 4)[None, :]
    v = v + flute * 0.4
    # sombreado cilindrico: mas claro al centro-izq
    xs = np.arange(N)[None, :]
    v = v + (0.6 - np.abs(xs - 12) / 16.0) * 0.8
    return to_img(v)


def make_pillar_top(rng):
    c = (N - 1) / 2.0
    yy, xx = np.mgrid[0:N, 0:N]
    r = np.hypot(xx - c, yy - c)
    n = tile_noise(rng, 4)
    v = 3.6 + (n - 0.5) * 1.1 + (rng.random((N, N)) - 0.5) * 0.4
    v = np.where(np.abs(r - 13) < 0.9, v - 1.3, v)        # anillo de borde
    v = np.where(np.abs(r - 5) < 0.7, v - 1.0, v)
    v = np.where(r < 1.8, v - 1.2, v)
    edge = (np.minimum(np.minimum(xx, yy), np.minimum(N - 1 - xx, N - 1 - yy)) == 0)
    v = np.where(edge, 1.0 + n * 0.5, v)                   # solo el borde es junta; esquinas = piedra
    return to_img(v)


def make_tiles(rng):
    """Baldosas en patron de damero de losas 16x16 desplazadas, con una cenefa de rombos."""
    ident, joint = blocks_layout([(16, 16, 0), (16, 16, 8)])
    v = shade_blocks(rng, ident, joint, base=3.5, spread=0.45)
    # rombo grabado en el centro de cada losa
    for (cx, cy) in ((8, 8), (24 % N, 8), (0, 24), (16, 24)):
        for dy in range(-4, 5):
            for dx in range(-4, 5):
                if abs(dx) + abs(dy) in (4,):
                    v[(cy + dy) % N, (cx + dx) % N] -= 1.0
    # desgaste de paso: zona mas lisa/clara en el centro
    return to_img(v)


def make_overgrown(rng):
    """Sillares con musgo denso (~55%): mas en la parte alta de cada sillar y en las juntas. Como la pared de la imagen."""
    ident, joint = blocks_layout([(8, 16, 0), (8, 16, 8), (8, 16, 0), (8, 16, 8)])
    v = shade_blocks(rng, ident, joint, base=3.2)
    img = np.array(to_img(v))
    n = tile_noise(rng, 5, 3)
    ys = (np.arange(N) % 8)[:, None] / 7.0             # 0 arriba del sillar, 1 abajo
    near_joint = joint | np.roll(joint, 1, 0) | np.roll(joint, 1, 1)
    m = n * 0.9 + near_joint * 0.35 + (1 - ys) * 0.25
    mask = m >= np.quantile(m, 0.50)
    t = tile_noise(rng, 7, 3)
    mp = ramp(MOSS, np.clip(t * 0.9, 0, 0.99))
    img[mask] = mp[mask]
    # motas de piedra asomando
    spots = (rng.random((N, N)) < 0.04) & mask
    img[spots] = np.array(STONE[4], np.uint8)
    return Image.fromarray(img, "RGB")


def make_vine_relief(rng):
    """Panel tallado de enredaderas entrelazadas (los paneles a ambos lados de la puerta): surcos oscuros curvos,
    luz en el borde del surco, musgo relleno en el fondo."""
    v = np.full((N, N), 3.4) + (tile_noise(rng, 4) - 0.5) * 0.8
    groove = np.zeros((N, N), bool)
    ys = np.arange(N)
    def curve(x0, amp, ph, k=1):
        return (x0 + amp * np.sin(ys / N * 2 * np.pi * k + ph)).round().astype(int) % N
    for x0, amp, ph, k in ((8, 5, 0.0, 1), (8, 5, np.pi, 1), (24, 5, 0.0, 1), (24, 5, np.pi, 1), (16, 3, np.pi / 2, 2)):
        xs = curve(x0, amp, ph, k)
        for y in range(N):
            groove[y, xs[y]] = True
            if (y // 4) % 2 == 0: groove[y, (xs[y] + 1) % N] = True      # surco mas ancho por tramos
    # zarcillos: pequenos bucles
    for (cx, cy) in ((16, 6), (4, 20), (28, 26)):
        for a in np.linspace(0, 2 * np.pi * 1.2, 22):
            groove[int(cy + 3 * np.sin(a)) % N, int(cx + 3 * np.cos(a)) % N] = True
    up = np.roll(groove, 1, 0) | np.roll(groove, 1, 1)
    dn = np.roll(groove, -1, 0) | np.roll(groove, -1, 1)
    v = np.where(groove, v - 1.9, v)
    v = np.where(dn & ~groove, v + 0.8, v); v = np.where(up & ~groove, v - 0.35, v)
    img = np.array(to_img(v))
    # musgo en el fondo: parches, y dentro de los surcos oscuro verdoso
    n = tile_noise(rng, 6, 3)
    mask = n >= np.quantile(n, 0.68)
    mp = ramp(MOSS, np.clip(tile_noise(rng, 8, 2) * 0.8, 0, 0.99))
    img[mask & ~groove] = mp[mask & ~groove]
    gm = groove & (rng.random((N, N)) < 0.7)
    img[gm] = np.array(MOSS[0], np.uint8)
    return Image.fromarray(img, "RGB")


def make_cornice(rng):
    """Moldura: banda con dentellones (cara lateral); la tapa usa sanctuary_stone."""
    ident = np.zeros((N, N), int); joint = np.zeros((N, N), bool); joint[0, :] = True
    v = shade_blocks(rng, ident, joint, base=3.5, spread=0.1)
    v[4:8, :] += 0.9                                    # listel claro arriba
    v[8, :] -= 1.4                                      # sombra bajo el listel
    for x in range(0, N, 6):                            # dentellones
        v[10:18, x:x + 3] += 0.8; v[18, x:x + 3] -= 1.2; v[10:18, x + 3:x + 5] -= 0.7
    v[22:25, :] -= 0.9; v[25, :] += 0.5                 # canal inferior
    return to_img(v)


def make_grille(rng):
    """Reja de ventana: marco de piedra y celosia con huecos transparentes (RGBA)."""
    ident = np.zeros((N, N), int); joint = np.zeros((N, N), bool)
    v = shade_blocks(rng, ident, joint, base=3.4, spread=0.1)
    rgb = np.array(to_img(v)); a = np.full((N, N), 255, np.uint8)
    hole = np.zeros((N, N), bool)
    for cy in (9, 22):
        for cx in (9, 22):
            hole[cy - 4:cy + 4, cx - 4:cx + 4] = True
    hole[:3, :] = hole[-3:, :] = False; hole[:, :3] = hole[:, -3:] = False
    a[hole] = 0
    edge = np.roll(hole, 1, 0) | np.roll(hole, 1, 1)
    rgb[edge & ~hole] = np.minimum(255, rgb[edge & ~hole].astype(int) + 22).astype(np.uint8)
    moss = (rng.random((N, N)) < 0.10) & ~hole
    rgb[moss] = np.array(MOSS[1], np.uint8)
    return Image.fromarray(np.dstack([rgb, a]), "RGBA")


def make_inscription(rng):
    """Piedra con filas de marcas grabadas (la escritura de los ciclos)."""
    ident, joint = blocks_layout([(32, 32, 0)])
    v = shade_blocks(rng, ident, joint, base=3.4, spread=0.1)
    for row in (6, 12, 18, 24):
        x = 4
        while x < 28:
            w = int(rng.integers(2, 5)); h = int(rng.integers(1, 3))
            v[row:row + h + 1, x:x + w] -= 1.5; v[row + h + 1, x:x + w] += 0.5
            x += w + int(rng.integers(2, 4))
    return to_img(v)


GLOW = [(70, 90, 110), (110, 170, 190), (170, 225, 235), (235, 250, 250)]


def make_gate(level):
    def f(rng):
        """Hoja de la Puerta al Jardin: piedra oscura con un sello de anillos que se enciende en 4 etapas."""
        v = np.full((N, N), 1.6) + (tile_noise(rng, 4) - 0.5) * 0.8 + (rng.random((N, N)) - 0.5) * 0.3
        img = np.array(to_img(v))
        c = (N - 1) / 2.0; yy, xx = np.mgrid[0:N, 0:N]; r = np.hypot(xx - c, yy - c); ang = np.arctan2(yy - c, xx - c)
        sigil = (np.abs(r - 13) < 0.9) | (np.abs(r - 8) < 0.8) | ((r > 8.5) & (r < 12.5) & (np.cos(ang * 6) > 0.93)) | (r < 2.2) | (np.abs(xx - c) < 0.6) & (r < 8)
        col = np.array(GLOW[level], np.uint8)
        img[sigil] = col
        if level >= 2:                                    # halo
            halo = np.clip(1.0 - np.abs(r - 11) / 7.0, 0, 1) * (0.25 * (level - 1))
            for k in range(3): img[..., k] = np.clip(img[..., k] * (1 - halo) + col[k] * halo, 0, 255).astype(np.uint8)
        return Image.fromarray(img, "RGB")
    return f


TEXTURES = {
    "sanctuary_stone": make_stone,
    "sanctuary_bricks": make_bricks,
    "sanctuary_cracked_stone": make_cracked,
    "sanctuary_mossy_stone": make_mossy,
    "sanctuary_carved_stone": make_carved,
    "sanctuary_pillar": make_pillar_side,
    "sanctuary_pillar_top": make_pillar_top,
    "sanctuary_tiles": make_tiles,
    "sanctuary_overgrown_stone": make_overgrown,
    "sanctuary_vine_relief": make_vine_relief,
    "sanctuary_cornice": make_cornice,
    "sanctuary_garden_gate_0": make_gate(0),
    "sanctuary_garden_gate_1": make_gate(1),
    "sanctuary_garden_gate_2": make_gate(2),
    "sanctuary_garden_gate_3": make_gate(3),
    "sanctuary_window_grille": make_grille,
    "sanctuary_inscription": make_inscription,
}


def main():
    out = sys.argv[1]; prev = sys.argv[2] if len(sys.argv) > 2 else None
    os.makedirs(out, exist_ok=True)
    imgs = {}
    for i, (name, fn) in enumerate(TEXTURES.items()):
        rng = np.random.default_rng(1000 + i * 7919)
        im = fn(rng); assert im.size == (N, N)
        im.save(os.path.join(out, name + ".png")); imgs[name] = im.convert("RGB") if im.mode == "RGBA" and False else im
    if prev:
        os.makedirs(prev, exist_ok=True)
        # 1) hoja de texturas x6 ; 2) mosaico 4x4 de cada una (comprobar que encajan) ; 3) pared de muestra
        names = list(imgs)
        S = 6
        sheet = Image.new("RGB", (len(names) * (N * S + 8) + 8, N * S + 16), (20, 20, 24))
        for i, nme in enumerate(names):
            sheet.paste(imgs[nme].convert('RGB').resize((N * S, N * S), Image.NEAREST), (8 + i * (N * S + 8), 8))
        sheet.save(os.path.join(prev, "hoja_texturas.png"))
        tiled = Image.new("RGB", (len(names) * N * 3, N * 3))
        for i, nme in enumerate(names):
            for ty in range(3):
                for tx in range(3):
                    tiled.paste(imgs[nme].convert('RGB') if imgs[nme].mode == 'RGBA' else imgs[nme], (i * N * 3 + tx * N, ty * N))
        tiled.resize((tiled.width * 2, tiled.height * 2), Image.NEAREST).save(os.path.join(prev, "mosaico_3x3.png"))


if __name__ == "__main__":
    main()
