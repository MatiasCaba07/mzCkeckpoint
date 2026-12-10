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
    for at, f, g in ((0.0, 66, 1.0), (0.24, 54, 0.7)):
        s = thump(f) + 0.25 * lp(noise(0.30), 180) * np.exp(-t(0.30) * 28)
        i = int(at * SR); x[i:i + len(s)] += g * s
    return x

def hand():            # masa de sombra que se acerca: graves que baten + susurro sin palabras
    d = 3.4; k = t(d)
    drone = sine(41, d) + sine(43.4, d) + 0.5 * sine(61.7, d) + 0.35 * sine(87.9, d)
    breath = hp(lp(noise(d), 2600), 900) * (0.5 + 0.5 * np.sin(2 * np.pi * (3.1 * k + 0.7 * k * k))) ** 3
    return env(reverb(env((drone * 0.28 + breath * 0.55) * (k / d) ** 1.4, 0.4, 0.12), 1.0), 0.05, 0.5)

def memory():          # un recuerdo que pasa
    d = 0.55; k = t(d)
    s = hp(lp(noise(d), 4200), 500) * np.sin(np.pi * k / d) ** 3 + 0.2 * sine(523.3, d) * np.exp(-k * 7)
    return reverb(s, 0.7, 0.5)

def gasp():            # bocanada de aire
    d = 0.75; k = t(d)
    s = hp(lp(noise(d), 3200), 700) * (np.clip(k / 0.42, 0, 1) ** 2) * np.exp(-np.clip(k - 0.45, 0, None) * 14)
    return env(s + 0.25 * lp(hp(noise(d), 300), 900) * np.sin(np.pi * k / d) ** 2, 0.02, 0.2)

def comeback():        # el mundo vuelve de golpe
    d = 1.8; k = t(d)
    air = hp(lp(noise(d), 5000), 250) * np.exp(-k * 2.4)
    return env(air + thump(48, d) * 0.9, 0.004, 0.6)

def loop():            # el punto de regreso retrocede
    d = 3.8; k = t(d)
    s = sum(np.sin(2 * np.pi * f * k * (1 - 0.045 * k)) for f in (110, 116.5, 164.8, 233.1)) * 0.25
    return env(reverb(s + 0.2 * lp(noise(d), 700) * (k / d), 1.4, 0.45), 0.9, 1.4)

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

SOUNDS = {"heartbeat": heartbeat, "hand": hand, "memory": memory, "gasp": gasp, "comeback": comeback, "loop": loop,
          "invite": invite, "clink": clink, "wind": wind, "bloom": bloom, "close": close, "drip": drip}

def write_ogg(name, x):
    x = x / max(1e-9, np.max(np.abs(x))) * 0.85
    out = os.path.join(ROOT, "sounds", "cine", name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", "-bitexact", out], input=x.astype("<f4").tobytes(), check=True)

def smoke(w, h, cell):
    a = rng.uniform(0, 1, (h // cell + 2, w // cell + 2))
    return np.asarray(Image.fromarray((a * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255

def hand_png():        # brazo de sombra apuntando hacia arriba; nace en el borde inferior
    w, h = 256, 512
    m = Image.new("L", (w, h), 0); d = ImageDraw.Draw(m)
    def taper(p0, p1, r0, r1, bend):
        for i in range(90):
            u = i / 89; x = p0[0] + (p1[0] - p0[0]) * u + np.sin(np.pi * u) * bend; y = p0[1] + (p1[1] - p0[1]) * u
            r = r0 + (r1 - r0) * u; d.ellipse([x - r, y - r, x + r, y + r], fill=255)
    taper((128, 540), (124, 250), 46, 27, -22)
    d.ellipse([92, 196, 160, 282], fill=255)
    for base, tip, bend in (((100, 220), (52, 92), -16), ((112, 205), (98, 34), -8), ((130, 202), (140, 20), 7),
                            ((147, 210), (186, 58), 15), ((152, 256), (222, 188), 6)):
        taper(base, tip, 12.5, 2.2, bend)
    solid = np.asarray(m.filter(ImageFilter.GaussianBlur(1.6)), float) / 255
    halo = np.asarray(m.filter(ImageFilter.GaussianBlur(15)), float) / 255
    n = smoke(w, h, 14) * 0.65 + smoke(w, h, 5) * 0.35
    alpha = np.clip(solid * (0.86 + 0.14 * n) + halo * n * 0.9, 0, 1)
    rgb = np.zeros((h, w, 3)); edge = np.clip(halo - solid, 0, 1)
    rgb[..., 0] = 6 + edge * 90; rgb[..., 1] = 2 + edge * 8; rgb[..., 2] = 12 + edge * 150
    Image.fromarray(np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8), "RGBA").save(os.path.join(ROOT, "textures", "cinematic", "shadow_hand.png"))

def miasma_png():
    w, h = 512, 288
    yy, xx = np.mgrid[0:h, 0:w]
    r = np.hypot((xx - w / 2) / (w / 2), (yy - h / 2) / (h / 2))
    n = smoke(w, h, 48) * 0.55 + smoke(w, h, 18) * 0.3 + smoke(w, h, 7) * 0.15
    alpha = np.clip((r - 0.35 + (n - 0.5) * 1.1) * 1.5, 0, 1)
    glow = np.clip(1 - np.abs(alpha - 0.45) * 2.4, 0, 1) * n
    rgb = np.dstack([8 + glow * 80, 2 + glow * 6, 14 + glow * 128])
    Image.fromarray(np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8), "RGBA").save(os.path.join(ROOT, "textures", "cinematic", "miasma.png"))

if __name__ == "__main__":
    for n, f in SOUNDS.items(): write_ogg(n, f())
    hand_png(); miasma_png()
    p = os.path.join(ROOT, "sounds.json")
    with open(p, encoding="utf-8") as fh: text = fh.read().rstrip()
    have = json.loads(text)
    add = [n for n in SOUNDS if "cine." + n not in have]
    if add:            # solo agrega al final: no reordena ni reformatea lo existente
        extra = ",\n".join('  "cine.%s": {"sounds": ["mzcheckpoint:cine/%s"]}' % (n, n) for n in add)
        text = text[:-1].rstrip() + ",\n" + extra + "\n}\n"
        json.loads(text)
        with open(p, "w", encoding="utf-8") as fh: fh.write(text)
    print("ok", len(SOUNDS), "sonidos")
