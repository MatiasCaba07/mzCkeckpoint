#!/usr/bin/env python3
"""Recursos originales de Guiltywhip: sonidos sintetizados desde cero (numpy, sin muestras) y la textura de la cuerda.
Uso: python3 tools/generar_latigo.py"""
import os, subprocess, tempfile, wave
import numpy as np
from PIL import Image

SR = 44100
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/mzcheckpoint')
rng = np.random.default_rng(20261226)

def t(d): return np.arange(int(SR * d)) / SR

def band(x, lo, hi):
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR)
    X *= (1 / (1 + (lo / np.maximum(f, 1)) ** 4)) * (1 / (1 + (f / hi) ** 4))
    return np.fft.irfft(X, len(x))

def save(name, x):
    x = x - x.mean(); x = x / np.max(np.abs(x)) * 0.85; x[:32] *= np.linspace(0, 1, 32); x[-256:] *= np.linspace(1, 0, 256)
    out = os.path.join(ASSETS, 'sounds/weapon'); os.makedirs(out, exist_ok=True)
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, 'a.wav')
        with wave.open(w, 'wb') as f:
            f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes((x * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(out, name + '.ogg')], check=True)

# chasquido: silbido corto que sube y un golpe seco
x = t(0.45); n = rng.standard_normal(len(x))
whoosh = band(n, 500, 3500) * np.exp(-((x - 0.09) / 0.045) ** 2) * 0.45
snap = band(rng.standard_normal(len(x)), 1800, 11000) * np.where(x > 0.14, np.exp(-(x - 0.14) * 70), 0) * 2.2
body = np.sin(2 * np.pi * 180 * x) * np.where(x > 0.14, np.exp(-(x - 0.14) * 45), 0) * 0.5
save('whip_crack', whoosh + snap + body)

# enganche: silbido y cuero que se tensa (crujidos)
x = t(0.6)
y = band(rng.standard_normal(len(x)), 300, 2500) * np.exp(-((x - 0.11) / 0.06) ** 2) * 0.5
for k in range(11):
    when = 0.2 + k * 0.028 + rng.uniform(-0.006, 0.006)
    y += band(rng.standard_normal(len(x)), 250, 1600) * np.where(x > when, np.exp(-(x - when) * 160), 0) * (1.2 - k * 0.07)
save('whip_grab', y)

# cuerda: dos tonos de cuero trenzado (mitad izquierda y derecha)
tex = Image.new('RGBA', (16, 16))
for px in range(16):
    for py in range(16):
        base = (120, 58, 30) if px < 8 else (152, 79, 38)
        d = 26 if (px + py) % 4 == 0 else (-24 if (px - py) % 4 == 0 else 0)
        tex.putpixel((px, py), tuple(max(0, min(255, c + d)) for c in base) + (255,))
os.makedirs(os.path.join(ASSETS, 'textures/entity'), exist_ok=True)
tex.save(os.path.join(ASSETS, 'textures/entity/whip_leather.png'))
