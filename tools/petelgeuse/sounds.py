#!/usr/bin/env python3
"""Sonidos originales de Petelgeuse, sintetizados desde cero (sin muestras de terceros). Requiere numpy y ffmpeg.
Las "voces" son sintesis de formantes: provisionales hasta tener actuacion de voz real; para reemplazarlas basta cambiar los .ogg."""
import os, subprocess, wave, tempfile
import numpy as np
SR = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../src/main/resources/assets/mzcheckpoint/sounds/petelgeuse")
rng = np.random.default_rng(7)

def T(s): return np.arange(int(SR * s)) / SR
def env(n, a=.01, r=.1):
    e = np.ones(n); na, nr = max(1, int(SR * a)), max(1, int(SR * r)); e[:na] *= np.linspace(0, 1, na); e[-nr:] *= np.linspace(1, 0, nr); return e
def band(x, lo, hi):
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); g = 1 / (1 + (lo / np.maximum(f, 1)) ** 6) / (1 + (f / hi) ** 6); return np.fft.irfft(X * g, len(x))
def noise(s, lo, hi): return band(rng.standard_normal(int(SR * s)), lo, hi)
VOCAL = {"a": (800, 1200, 2700), "e": (450, 2000, 2800), "i": (300, 2300, 3000), "o": (500, 900, 2600), "u": (320, 800, 2400)}
def voz(s, f0, f1, vocal="a", vib=0.03, aire=.12):
    t = T(s); f = np.linspace(f0, f1, len(t)) * (1 + vib * np.sin(2 * np.pi * 6.5 * t) + .012 * band(rng.standard_normal(len(t)), 5, 40) * 20)
    ph = np.cumsum(f) / SR; src = 2 * (ph % 1) - 1 + aire * rng.standard_normal(len(t))
    X = np.fft.rfft(src); fr = np.fft.rfftfreq(len(src), 1 / SR)
    g = sum(a / (1 + ((fr - F) / bw) ** 2) for F, bw, a in zip(VOCAL[vocal], (90, 120, 160), (1, .6, .3)))
    return np.fft.irfft(X * g, len(src)) * env(len(t), .02, min(.09, s / 3))
def mix(*parts, total=None):
    n = max(int(SR * d) + len(x) for d, x in parts) if total is None else int(SR * total); y = np.zeros(n)
    for d, x in parts:
        i = int(SR * d); x = x[:n - i]; y[i:i + len(x)] += x
    return y
def eco(x, d=.11, k=.35, n=4):
    return mix(*[(i * d, x * k ** i) for i in range(n)])
def norm(x, peak=.8): return x / (np.abs(x).max() or 1) * peak

def laugh(): return eco(mix(*[(i * .17, voz(.14, 250 + 22 * i + 90 * (i % 2), 190 + 15 * i, "a" if i % 3 else "e")) for i in range(9)], (1.6, voz(.8, 420, 150, "a", .09))))
def murmur():
    y, d = [], 0.0
    for i in range(9):
        L = .09 + .08 * rng.random(); f = 130 + 80 * rng.random(); y.append((d, voz(L, f, f * (.8 + .5 * rng.random()), "aeiou"[int(rng.integers(5))], .02, .2))); d += L * .9
    return eco(mix(*y), .09, .22, 3)
def scream(): return eco(mix((0, voz(1.5, 330, 720, "a", .08, .3)), (.05, .7 * voz(1.4, 347, 680, "e", .11, .3))), .13, .4)
def roar():
    t = T(2.2); g = np.tanh(3 * (voz(2.2, 95, 48, "o", .05, .5) * (1 + .5 * np.sin(2 * np.pi * 27 * t)))) ; return eco(norm(g) + .5 * norm(noise(2.2, 60, 900)) * env(len(t), .2, .8), .15, .3)
def crack(): return mix(*[(d, noise(.05, 900 + 500 * rng.random(), 6000) * np.exp(-T(.05) * 90) * (.5 + rng.random())) for d in (0, .03, .11, .14, .31, .36, .52)], (0, norm(noise(.6, 40, 250)) * np.exp(-T(.6) * 6) * .3))
def whoosh(): t = T(.55); return noise(.55, 150, 1800) * np.sin(np.pi * t / .55) ** 3 + .4 * np.sin(2 * np.pi * np.cumsum(np.linspace(140, 55, len(t))) / SR) * np.sin(np.pi * t / .55) ** 2
def slam(): t = T(1.0); return np.sin(2 * np.pi * np.cumsum(70 * np.exp(-t * 3) + 30) / SR) * np.exp(-t * 4) + 1.2 * noise(1.0, 80, 2000) * np.exp(-t * 14)
def appear(): t = T(1.3); return (np.sin(2 * np.pi * np.cumsum(np.linspace(45, 130, len(t))) / SR) + .7 * np.sin(2 * np.pi * np.cumsum(np.linspace(47, 139, len(t))) / SR) + 3 * noise(1.3, 1500, 5000) * np.linspace(0, 1, len(t)) ** 2) * env(len(t), .5, .25)
def shatter(): return mix(*[(.02 * i * rng.random(), np.sin(2 * np.pi * (1400 + 3000 * rng.random()) * T(.5)) * np.exp(-T(.5) * (9 + 9 * rng.random())) * .3) for i in range(14)], (0, noise(.12, 2000, 9000) * np.exp(-T(.12) * 40)))

SOUNDS = {"laugh": laugh, "murmur": murmur, "scream": scream, "roar": roar, "crack": crack, "hand_whoosh": whoosh, "hand_slam": slam, "hand_appear": appear, "hand_break": shatter}
os.makedirs(OUT, exist_ok=True)
for name, fn in SOUNDS.items():
    y = (norm(fn()) * 32767).astype(np.int16)     # mono: Minecraft solo atenua por distancia el audio mono
    with tempfile.NamedTemporaryFile(suffix=".wav") as tmp:
        with wave.open(tmp.name, "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(y.tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp.name, "-c:a", "libvorbis", "-q:a", "3", f"{OUT}/{name}.ogg"], check=True)
    print(name, round(len(y) / SR, 2), "s")
