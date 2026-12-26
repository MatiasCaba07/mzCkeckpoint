#!/usr/bin/env python3
"""Recursos originales de Morningstar: sonidos sintetizados desde cero (numpy, sin muestras) y la textura de hierro.
Uso: python3 tools/generar_morningstar.py"""
import os, subprocess, tempfile, wave
import numpy as np
from PIL import Image

SR = 44100
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/mzcheckpoint')
rng = np.random.default_rng(20261227)

def t(d): return np.arange(int(SR * d)) / SR

def band(x, lo, hi):
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR)
    X *= (1 / (1 + (lo / np.maximum(f, 1)) ** 4)) * (1 / (1 + (f / hi) ** 4))
    return np.fft.irfft(X, len(x))

def save(name, x, peak=0.85):
    x = x - x.mean(); x = x / np.max(np.abs(x)) * peak; x[:32] *= np.linspace(0, 1, 32); x[-256:] *= np.linspace(1, 0, 256)
    out = os.path.join(ASSETS, 'sounds/weapon'); os.makedirs(out, exist_ok=True)
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, 'a.wav')
        with wave.open(w, 'wb') as f:
            f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes((x * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(out, name + '.ogg')], check=True)

def clink(x, when, base, decay, amp):
    """Golpe metalico: parciales no armonicos que se apagan."""
    u = np.maximum(x - when, 0)
    s = sum(a * np.sin(2 * np.pi * base * r * u) * np.exp(-u * decay * r ** 0.5) for r, a in ((1, 1), (2.76, .6), (5.4, .35), (8.9, .2)))
    return amp * s * (x >= when)

def swish(x, center, width, lo, hi):
    return band(rng.standard_normal(len(x)), lo, hi) * np.exp(-((x - center) / width) ** 2)

x = t(0.5); save('flail_swoosh', swish(x, 0.2, 0.09, 150, 1500) + clink(x, 0.04, 900, 30, 0.03))
x = t(0.9); save('flail_spin', swish(x, 0.22, 0.1, 120, 900) + swish(x, 0.66, 0.11, 140, 1100))
x = t(0.45); save('flail_throw', swish(x, 0.12, 0.08, 200, 2200) + sum(clink(x, 0.05 + k * 0.035, 1100 + 90 * k, 45, 0.09) for k in range(6)))
x = t(0.9)
thud = np.sin(2 * np.pi * (55 + 90 * np.exp(-x * 30)) * x) * np.exp(-x * 9)
save('flail_hit', thud * 1.4 + band(rng.standard_normal(len(x)), 100, 2500) * np.exp(-x * 22) * 0.8 + clink(x, 0.005, 430, 9, 0.35))
x = t(0.35); save('flail_head_rattle', clink(x, 0.01, 520, 22, 1) + clink(x, 0.09, 610, 28, 0.6) + clink(x, 0.16, 480, 30, 0.35), 0.7)
x = t(0.4); save('flail_chain_rattle', sum(clink(x, 0.01 + k * 0.045 + rng.uniform(0, .012), rng.uniform(1300, 2600), 60, 1 - k * .1) for k in range(7)), 0.6)

# hierro: mitad izquierda oscura (bola), mitad derecha clara (puas y cadena)
tex = Image.new('RGBA', (16, 16))
for px in range(16):
    for py in range(16):
        base = 74 if px < 8 else 138
        d = int(rng.integers(-12, 13)) + (28 if py < 2 or px % 8 == 0 else 0) - (22 if py > 13 or px % 8 == 7 else 0)
        v = max(0, min(255, base + d))
        tex.putpixel((px, py), (v, v + 2, min(255, v + 8), 255))
os.makedirs(os.path.join(ASSETS, 'textures/entity'), exist_ok=True)
tex.save(os.path.join(ASSETS, 'textures/entity/morningstar_iron.png'))
