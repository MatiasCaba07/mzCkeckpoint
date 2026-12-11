#!/usr/bin/env python3
"""Sintetiza (numpy, sin muestras de otras obras) los 3 sonidos del Rayo del Cuerno de la Ballena Blanca:
  horn_charge (6.7 s = todo el aviso: zumbido grave que sube a un chillido electrico y CORTA en seco al maximo: el silencio previo al disparo),
  horn_beam (2.0 s: crujido inicial + rugido sostenido con sub-grave y rociado electrico), horn_impact (1.8 s: golpe grave + estallido + chisporroteo).
Salida junto a los demas: src/main/resources/assets/mzcheckpoint/sounds/whale/*.ogg (mono 44.1 kHz libvorbis; requiere ffmpeg). Semilla fija.
Uso: python3 tools/generar_sonidos_rayo.py"""
import os, subprocess, tempfile, wave
import numpy as np
SR = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/mzcheckpoint/sounds/whale')
rng = np.random.default_rng(20261210)
def t(d): return np.arange(int(SR * d)) / SR
def noise(d): return rng.standard_normal(int(SR * d))
def lp(x, fc): X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); X *= 1 / (1 + (f / fc) ** 4); return np.fft.irfft(X, len(x))
def hp(x, fc): return x - lp(x, fc)
def bp(x, lo, hi): return lp(hp(x, lo), hi)
def saw_f(freqs): ph = np.cumsum(freqs) / SR; return 2 * (ph - np.floor(ph + 0.5))
def save(name, x, peak=0.9):
    x = np.asarray(x, dtype=np.float64); x = x - x.mean(); m = np.max(np.abs(x)); x = x / (m if m else 1) * peak
    x[:64] *= np.linspace(0, 1, 64)
    pcm = (np.clip(x, -1, 1) * 32767).astype('<i2')
    os.makedirs(OUT, exist_ok=True)
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, 'a.wav')
        with wave.open(w, 'wb') as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(OUT, name + '.ogg')], check=True)
    print('%-14s %.2fs' % (name, len(x) / SR))

# horn_charge: 0-1.2 s grave hum (prep), then an exponential rise 90 -> 2600 Hz with FM shimmer and denser electric crackle; hard cut at the end
d = 6.7; x = t(d); u = x / d; n = len(x)
f = 55 + 35 * np.clip((x - 1.2) / 5.5, 0, 1) ** 1.0 + 2600 * np.clip((x - 1.2) / 5.5, 0, 1) ** 3.2          # hum -> whine
fm = f * (1 + 0.012 * np.sin(2 * np.pi * (6 + 18 * u) * x))
tone = np.sin(2 * np.pi * np.cumsum(fm) / SR) * 0.55 + np.sin(2 * np.pi * np.cumsum(fm * 2.005) / SR) * 0.22 + saw_f(f * 0.5) * 0.25
gate = (rng.random(n) < (0.0004 + 0.012 * np.clip((x - 2.0) / 4.5, 0, 1) ** 2)).astype(float)               # crackle density grows
spark = np.convolve(gate, np.exp(-np.arange(400) / 40.0), 'same') * rng.standard_normal(n)
amp = 0.18 + 0.82 * np.clip((x - 0.2) / 6.3, 0, 1) ** 1.6
y = (lp(tone, 5200) + 0.9 * hp(spark, 1500) + 0.12 * lp(noise(d), 500)) * amp
y[int(SR * 6.62):] = 0                                                                                         # cut at full level: the silence before the shot
save('horn_charge', y)

# horn_beam: crack + sustained roar (sub 70 Hz, saw stack, sizzle band with 60 Hz AM), 30 ms attack, ~1 s sustain, 0.8 s tail
d = 2.0; x = t(d); n = len(x)
body = saw_f(np.full(n, 92.0) * (1 + 0.01 * np.sin(2 * np.pi * 9 * x))) * 0.6 + saw_f(np.full(n, 138.5)) * 0.3 + np.sin(2 * np.pi * 46 * x) * 0.9
sizzle = bp(noise(d), 1800, 7000) * (0.55 + 0.45 * np.sin(2 * np.pi * 60 * x))
crack = hp(noise(0.12), 800) * np.exp(-t(0.12) * 40)
e = np.minimum(1, x / 0.03) * np.where(x < 1.15, 1.0, np.exp(-(x - 1.15) * 3.6))
y = (lp(body, 900) * 0.9 + sizzle * 0.55) * e
y[:len(crack)] += crack * 1.4
save('horn_beam', np.tanh(y * 1.6))

# horn_impact: thump + blast + decaying crackle
d = 1.8; x = t(d); n = len(x)
thump = np.sin(2 * np.pi * (46 + 70 * np.exp(-x * 14)) * x) * np.exp(-x * 3.4)
blast = lp(noise(d), 2200) * np.exp(-x * 7.0)
gate = (rng.random(n) < 0.004 * np.exp(-x * 1.4)).astype(float)
crackle = np.convolve(gate, np.exp(-np.arange(300) / 30.0), 'same') * hp(noise(d), 1200)
save('horn_impact', np.tanh((thump * 1.2 + blast * 0.9 + crackle * 1.2) * 1.4))
