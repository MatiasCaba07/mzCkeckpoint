#!/usr/bin/env python3
"""Sonidos y texturas ORIGINALES (sintetizados, semillas fijas) de Return by Death y el Jardin.
Requiere numpy, pillow y ffmpeg (libvorbis). Uso: python3 tools/generar_cinematicas_assets.py"""
import json, os, subprocess
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "mzcheckpoint")
SR = 44100
rng = np.random.default_rng(1307)

def t(d): return np.arange(int(d * SR)) / SR
def noise(d): return rng.uniform(-1, 1, int(d * SR))
def lp(x, hz):
    f = np.fft.rfft(x); w = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(f / (1 + (w / hz) ** 4), len(x))
def hp(x, hz): return x - lp(x, hz)
def env(x, a, r):
    n = len(x); e = np.ones(n); na = max(1, int(a * SR)); nr = max(1, int(r * SR))
    e[:na] *= np.linspace(0, 1, na); e[-nr:] *= np.linspace(1, 0, nr) ** 2
    return x * e
def sine(f, d, phase=0.0): return np.sin(2 * np.pi * f * t(d) + phase)
def reverb(x, tail=1.2, mix=0.35):
    n = int(tail * SR); ir = rng.uniform(-1, 1, n) * np.exp(-np.arange(n) / (n / 5.5)); ir = lp(ir, 3500)
    L = len(x) + n; y = np.fft.irfft(np.fft.rfft(x, L) * np.fft.rfft(ir, L), L)
    y /= max(1e-9, np.max(np.abs(y)))
    dry = np.pad(x, (0, n)); dry /= max(1e-9, np.max(np.abs(dry)))
    return dry * (1 - mix) + y * mix

def thump(f, d=0.30):
    k = t(d); return np.sin(2 * np.pi * (f * k - f * 0.9 * k * k)) * np.exp(-k * 17)

def heartbeat():
    x = np.zeros(int(0.9 * SR))
    for at, f, g in ((0.0, 78, 1.0), (0.24, 64, 0.75)):          # armonicos: que se oiga tambien en parlantes chicos
        k = t(0.30); ph = 2 * np.pi * (f * k - f * 0.9 * k * k)
        body = np.sin(ph) + 0.7 * np.sin(2 * ph) + 0.45 * np.sin(3 * ph)
        s = np.tanh(2.2 * body) * np.exp(-k * 14) + 0.6 * lp(noise(0.30), 700) * np.exp(-k * 38)
        i = int(at * SR); x[i:i + len(s)] += g * s
    return x

def gasp():            # bocanada de aire
    d = 0.75; k = t(d)
    s = hp(lp(noise(d), 3200), 700) * (np.clip(k / 0.42, 0, 1) ** 2) * np.exp(-np.clip(k - 0.45, 0, None) * 14)
    return env(s + 0.25 * lp(hp(noise(d), 300), 900) * np.sin(np.pi * k / d) ** 2, 0.02, 0.2)

def invite():          # campanas lentas de cristal
    x = np.zeros(int(3.0 * SR))
    for i, f in enumerate((587.3, 880.0, 1174.7, 1318.5)):
        d = 1.8; k = t(d); s = (sine(f, d) + 0.3 * sine(f * 2.76, d)) * np.exp(-k * 2.2)
        a = int(i * 0.36 * SR); x[a:a + len(s)] += s * (0.9 - i * 0.12)
    return reverb(env(x, 0.005, 0.4), 1.8, 0.45)

def clink():           # una taza apoyada en su plato
    d = 0.6; k = t(d)
    s = sum(a * np.sin(2 * np.pi * f * k) * np.exp(-k * dec) for f, a, dec in ((2093, 1, 16), (3322, .6, 22), (5120, .35, 34)))
    s += hp(noise(d), 3000) * np.exp(-k * 160) * 0.6
    return reverb(s, 1.6, 0.4)

def wind():
    d = 4.0; k = t(d)
    s = lp(noise(d), 700) * (0.65 + 0.35 * np.sin(2 * np.pi * 0.31 * k)) + 0.25 * hp(lp(noise(d), 2400), 1200) * np.sin(np.pi * k / d) ** 2
    return env(s, 1.0, 1.4)

def bloom():           # la luz del sueno
    d = 2.6; k = t(d)
    s = sum(sine(f, d, i) for i, f in enumerate((293.7, 440.0, 554.4, 659.3, 880.0))) * 0.2
    return env(reverb(s * np.sin(np.pi * np.clip(k / d, 0, 1)) ** 2, 1.6, 0.5), 0.3, 0.8)

def close():           # el sueno se cierra: asciende y se corta
    d = 3.4; k = t(d)
    s = sum(np.sin(2 * np.pi * f * (k + 0.05 * k * k)) for f in (220.0, 277.2, 329.6, 440.0)) * 0.22
    s += hp(lp(noise(d), 6000), 1500) * (k / d) ** 3 * 0.5
    return env(s * (k / d) ** 0.8, 0.5, 0.08)

def drip():            # gota en la sala de piedra
    d = 0.35; k = t(d)
    s = np.sin(2 * np.pi * (900 * k + 2600 * k * k)) * np.exp(-k * 22)
    return reverb(np.pad(s, (0, int(0.1 * SR))), 2.4, 0.55)

SOUNDS = {"heartbeat": heartbeat, "gasp": gasp,
          "invite": invite, "clink": clink, "wind": wind, "bloom": bloom, "close": close, "drip": drip}

def write_ogg(name, x):
    x = x / max(1e-9, np.max(np.abs(x))) * 0.85
    out = os.path.join(ROOT, "sounds", "cine", name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", "-bitexact", out], input=x.astype("<f4").tobytes(), check=True)

def tile_noise(w, h, cells):
    """Ruido de valores que se repite sin costura en ambos ejes."""
    cx, cy = cells
    g = rng.uniform(0, 1, (cy, cx))
    x = np.arange(w) * cx / w; y = np.arange(h) * cy / h
    x0 = x.astype(int); y0 = y.astype(int); fx = x - x0; fy = y - y0
    fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy)
    a = g[y0 % cy][:, x0 % cx]; b = g[y0 % cy][:, (x0 + 1) % cx]; c = g[(y0 + 1) % cy][:, x0 % cx]; d = g[(y0 + 1) % cy][:, (x0 + 1) % cx]
    return (a + (b - a) * fx) * (1 - fy[:, None]) + (c + (d - c) * fx) * fy[:, None]

def fbm(w, h, cells):
    cx, cy = cells
    return sum(tile_noise(w, h, (cx << i, cy << i)) * 0.5 ** i for i in range(4)) / 1.875

def sample(a, x, y):
    h, w = a.shape
    x = np.clip(x, 0, w - 1.001); y = np.clip(y, 0, h - 1.001)
    x0 = x.astype(int); y0 = y.astype(int); fx = x - x0; fy = y - y0
    return (a[y0, x0] * (1 - fx) + a[y0, x0 + 1] * fx) * (1 - fy) + (a[y0 + 1, x0] * (1 - fx) + a[y0 + 1, x0 + 1] * fx) * fy

def save(name, rgb, alpha):
    Image.fromarray(np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8), "RGBA").save(
        os.path.join(ROOT, "textures", "cinematic", name), optimize=True)

HAND_FW, HAND_FH, HAND_COLS, HAND_ROWS = 256, 640, 6, 4

def hand_flipbook():
    """24 cuadros en bucle: brazo de sombra que ondula, dedos largos que se cierran y humo que se desprende."""
    w, h, n = HAND_FW, HAND_FH, HAND_COLS * HAND_ROWS
    warp_x, warp_y = fbm(w, h, (4, 8)), fbm(w, h, (4, 8))
    wisp, veins = fbm(w, h, (5, 9)), fbm(w, h, (9, 14))
    yy, xx = np.mgrid[0:h, 0:w].astype(float)
    sheet_rgb = np.zeros((h * HAND_ROWS, w * HAND_COLS, 3)); sheet_a = np.zeros((h * HAND_ROWS, w * HAND_COLS))
    for f in range(n):
        ph = f / n; a = 2 * np.pi * ph
        m = Image.new("L", (w * 2, h * 2), 0); d = ImageDraw.Draw(m)
        def chain(pts, r0, r1):
            for i in range(len(pts) - 1):
                for k in range(8):
                    u = (i + k / 8) / (len(pts) - 1)
                    p = pts[i] + (pts[i + 1] - pts[i]) * (k / 8); r = (r0 + (r1 - r0) * u ** 0.8) * 2
                    d.ellipse([p[0] * 2 - r, p[1] * 2 - r, p[0] * 2 + r, p[1] * 2 + r], fill=255)
        def spine(u):          # brazo: de abajo (u=0) a la muneca (u=1)
            return np.array([128 + 26 * np.sin(a + u * 5.2) * (1 - u * 0.5), 690 - 420 * u])
        arm = [spine(i / 30) for i in range(31)]
        chain(arm, 34, 15)
        wrist = arm[-1]; palm = wrist + np.array([0, -30.0])
        chain([wrist, palm], 16, 25)
        for k, (off, ang, length) in enumerate(((-18, -34, 128), (-8, -13, 168), (5, 3, 180), (17, 19, 160), (24, 66, 98))):
            curl = 0.5 - 0.5 * np.cos(a + k * 0.7)                       # los dedos se cierran en ola
            heading = np.radians(ang - 90); p = palm + np.array([off, -6.0 if k < 4 else 14.0]); pts = [p]
            for j in range(1, 13):
                bend = (-1 if off < 0 else 1 if off > 8 else -0.4) * (curl * 1.5) * (j / 12) ** 1.5
                bend *= -1 if k < 4 else 1
                th = heading + bend + 0.12 * np.sin(a * 2 + k + j * 0.5)
                p = p + np.array([np.cos(th), np.sin(th)]) * (length / 12); pts.append(p)
            chain(pts, 9.5, 1.4)
        mask = np.asarray(m.resize((w, h), Image.LANCZOS), float) / 255
        soft = np.asarray(Image.fromarray((mask * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(11)), float) / 255
        drift = ph * h                                                   # el ruido baja una vuelta completa por bucle
        iy = ((np.arange(h) - int(round(drift))) % h)
        nx, ny, nw = warp_x[iy], warp_y[iy], wisp[iy]
        body = sample(mask, xx + (nx - 0.5) * 17, yy + (ny - 0.5) * 17)
        glow = sample(soft, xx + (ny - 0.5) * 52, yy + (nx - 0.5) * 70 - 14)
        smoke = np.clip(glow * 3.2 * np.clip((nw - 0.36) * 3.2, 0, 1), 0, 0.95)
        alpha = np.clip(body * 1.25 + smoke * (1 - body), 0, 1)
        fade = np.clip((h - yy) / 110, 0, 1); alpha *= fade
        rim = np.clip(glow * 2.3 - body * 1.5, 0, 1)
        alpha = np.clip(alpha + rim * 0.55 * (1 - body), 0, 1) * fade ** 0.3
        vein = np.clip(1 - np.abs(veins[iy] - 0.5) * 16, 0, 1) * body
        lit = rim * (1 - np.clip(body * 1.3, 0, 1))
        rgb = np.dstack([2 + lit * 118 + vein * 20, 0 + lit * 14, 4 + lit * 196 + vein * 34])
        r, c = divmod(f, HAND_COLS)
        sheet_rgb[r * h:(r + 1) * h, c * w:(c + 1) * w] = rgb; sheet_a[r * h:(r + 1) * h, c * w:(c + 1) * w] = alpha
    save("shadow_hand.png", sheet_rgb, sheet_a)

def puffs():
    """Cuatro volutas de miasma (se rotan, mueven y superponen en tiempo real)."""
    s = 256
    sheet_rgb = np.zeros((s, s * 4, 3)); sheet_a = np.zeros((s, s * 4))
    yy, xx = np.mgrid[0:s, 0:s].astype(float)
    for v in range(4):
        n1, n2, n3 = fbm(s, s, (4, 4)), fbm(s, s, (4, 4)), fbm(s, s, (7, 7))
        wx = xx + (n1 - 0.5) * 150; wy = yy + (n2 - 0.5) * 150
        r = np.hypot(wx - s / 2, wy - s / 2) / (s * 0.42)
        edge = np.clip((np.hypot(xx - s / 2, yy - s / 2) / (s / 2) - 0.72) / 0.28, 0, 1)
        detail = np.clip((sample(n3, wx % s, wy % s) - 0.28) * 2.1, 0, 1)
        alpha = np.clip(1 - r, 0, 1) ** 0.8 * (0.25 + 0.75 * detail) * (1 - edge) * 1.25
        light = np.clip(1 - np.abs(alpha - 0.28) * 4, 0, 1) * detail
        sheet_rgb[:, v * s:(v + 1) * s] = np.dstack([6 + light * 74, 1 + light * 8, 11 + light * 122])
        sheet_a[:, v * s:(v + 1) * s] = np.clip(alpha, 0, 1)
    save("miasma.png", sheet_rgb, sheet_a)

def blood():
    """Salpicaduras de impacto (viajan hacia +x: cola atras, cabeza adelante) y una gota que chorrea."""
    s = 512
    sheet_rgb = np.zeros((s, s * 4, 3)); sheet_a = np.zeros((s, s * 4))
    yy, xx = np.mgrid[0:s, 0:s].astype(float)
    for v in range(4):
        m = Image.new("L", (s, s), 0); d = ImageDraw.Draw(m)
        def dot(x, y, r): d.ellipse([x - r, y - r, x + r, y + r], fill=255)
        def streak(x0, y0, x1, y1, r0, r1):
            for k in range(60):
                u = k / 59; dot(x0 + (x1 - x0) * u, y0 + (y1 - y0) * u, r0 + (r1 - r0) * u ** 1.6)
        if v < 2:                      # gota grande que llega estirada, con la cabeza gorda y gotitas por delante
            hx = 340; streak(70, 256, hx, 256, 3, 40 - v * 8)
            for _ in range(9): dot(hx + rng.uniform(-28, 18), 256 + rng.uniform(-30, 30), rng.uniform(12, 30 - v * 6))
            for _ in range(11):
                ang = rng.uniform(-1.0, 1.0); reach = rng.uniform(55, 150); r = rng.uniform(4, 9)
                streak(hx, 256 + rng.uniform(-18, 18), hx + np.cos(ang) * reach, 256 + np.sin(ang) * reach, r, 1.5)
                dot(hx + np.cos(ang) * reach * 1.08, 256 + np.sin(ang) * reach * 1.08, r * 0.7)
            for _ in range(60): dot(rng.uniform(250, 500), 256 + rng.normal(0, 70), rng.uniform(1, 5))
        elif v == 2:                   # impacto casi redondo con picos cortos
            for _ in range(14): dot(256 + rng.normal(0, 26), 256 + rng.normal(0, 26), rng.uniform(24, 52))
            for _ in range(22):
                ang = rng.uniform(-3.14, 3.14); reach = rng.uniform(75, 150 + 70 * max(0, np.cos(ang)))
                streak(256, 256, 256 + np.cos(ang) * reach, 256 + np.sin(ang) * reach, rng.uniform(5, 11), 1.5)
                dot(256 + np.cos(ang) * reach * 1.1, 256 + np.sin(ang) * reach * 1.1, rng.uniform(3, 7))
        else:                          # rocio: muchas gotas finas alargadas
            for _ in range(85):
                x = rng.uniform(40, 440); y = 256 + rng.normal(0, 80); ln = rng.uniform(4, 40); r = rng.uniform(1.8, 8)
                streak(x, y, x + ln, y + (y - 256) * ln / 420, r * 0.3, r)
        raw = np.asarray(m.filter(ImageFilter.GaussianBlur(1.6)), float) / 255
        n1, n2, n3 = fbm(s, s, (10, 10)), fbm(s, s, (10, 10)), fbm(s, s, (6, 6))
        body = np.clip((sample(raw, xx + (n1 - 0.5) * 18, yy + (n2 - 0.5) * 18) - 0.30) * 4, 0, 1)
        thick = np.asarray(Image.fromarray((body * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(7)), float) / 255
        shine = np.clip(thick - np.roll(thick, 6, axis=0), 0, 1) * body
        red = 158 - thick * 80 + (n3 - 0.5) * 50 + shine * 190
        sheet_rgb[:, v * s:(v + 1) * s] = np.dstack([red, 2 + shine * 60, 5 + shine * 55])
        sheet_a[:, v * s:(v + 1) * s] = body * (0.82 + 0.16 * thick)
    save("blood.png", sheet_rgb, sheet_a)
    w, h = 64, 512
    m = Image.new("L", (w, h), 0); d = ImageDraw.Draw(m)
    for y in range(0, h - 40, 2):
        u = y / (h - 40); r = 7 + 6 * (1 - u) ** 3 + 2.2 * np.sin(u * 19) * (1 - u) + (4 if u < 0.04 else 0)
        d.ellipse([32 - r, y - r, 32 + r, y + r], fill=255)
    d.ellipse([18, h - 58, 46, h - 22], fill=255)
    a = np.asarray(m.filter(ImageFilter.GaussianBlur(1.4)), float) / 255
    shine = np.clip(a - np.roll(a, 5, axis=1), 0, 1) * a
    save("drip.png", np.dstack([96 + shine * 150, shine * 40, 4 + shine * 35]), a * 0.93)

if __name__ == "__main__":
    for n, f in SOUNDS.items(): write_ogg(n, f())
    hand_flipbook(); puffs(); blood()
    p = os.path.join(ROOT, "sounds.json")
    with open(p, encoding="utf-8") as fh: text = fh.read().rstrip()
    have = json.loads(text)
    stale = [k for k in have if k.startswith("cine.") and k[5:] not in SOUNDS]
    if stale:
        text = "\n".join(l for l in text.split("\n") if not any('"%s"' % k in l for k in stale))
        text = text.replace(",\n}", "\n}"); have = json.loads(text)
    add = [n for n in SOUNDS if "cine." + n not in have]
    if add:            # solo agrega al final: no reordena ni reformatea lo existente
        extra = ",\n".join('  "cine.%s": {"sounds": ["mzcheckpoint:cine/%s"]}' % (n, n) for n in add)
        text = text[:-1].rstrip() + ",\n" + extra + "\n}\n"
    if add or stale:
        json.loads(text)
        with open(p, "w", encoding="utf-8") as fh: fh.write(text)
    print("ok", len(SOUNDS), "sonidos")
