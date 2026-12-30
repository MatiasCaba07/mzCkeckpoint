#!/usr/bin/env python3
"""Sonidos propios de las cinematicas de muerte y de la perdida de miembros (sintesis con numpy/scipy, sin muestras de otras obras).
Genera assets/mzcheckpoint/sounds/cine/{death_combat,death_creature,death_accident,death_narrative,death_cinematic,death_boss,limb_loss}.ogg
Uso: python3 tools/generar_sonidos_muerte.py   (necesita ffmpeg con libvorbis). Los nombres ya estan en sounds.json (cine.<nombre>)."""
import os, subprocess, tempfile, wave
import numpy as np
from scipy.signal import fftconvolve
SR = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/mzcheckpoint/sounds/cine')
rng = np.random.default_rng(20261228)
def t(d): return np.arange(int(SR * d)) / SR
def noise(d): return rng.standard_normal(int(SR * d))
def lp(x, fc, o=4):
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); X *= 1 / (1 + (f / fc) ** o); return np.fft.irfft(X, len(x))
def hp(x, fc): return x - lp(x, fc)
def bp(x, lo, hi): return lp(hp(x, lo), hi)
def decay(n, tau): return np.exp(-np.arange(n) / SR / tau)
def swell(n, a): e = np.ones(n); k = int(SR * a); e[:k] = (np.arange(k) / k) ** 2; e[-int(SR * .05):] *= np.linspace(1, 0, int(SR * .05)); return e
def mix(*p):
    n = max(len(a) for a in p); o = np.zeros(n)
    for a in p: o[:len(a)] += a
    return o
def at(x, when, n):
    o = np.zeros(n); i = int(SR * when)
    if i < n: o[i:i + len(x)] += x[:max(0, n - i)]
    return o
def thud(f0=70, d=.6, tau=.18): tt = t(d); return np.sin(2 * np.pi * (f0 * (1 + 1.5 * np.exp(-tt * 30))) * tt) * decay(len(tt), tau)
def hit(d=.35, lo=300, hi=5000, tau=.07): n = noise(d); return bp(n, lo, hi) * decay(len(n), tau)
def sat(x, d): return np.tanh(x * d) / np.tanh(d)
def verb(x, rt=2.0, wet=.3, seed=1):
    r = np.random.default_rng(seed); n = int(SR * rt); h = r.standard_normal(n) * np.exp(-np.arange(n) / SR * 6.9 / rt); h = lp(h, 3000, 2); h /= np.sqrt(np.sum(h * h))
    w = fftconvolve(x, h); o = np.zeros(len(w)); o[:len(x)] = x
    return o + wet * w * np.sqrt(np.mean(x * x) + 1e-12) / np.sqrt(np.mean(w[:len(x)] ** 2) + 1e-12)
def pad(freqs, d, a=1.0, det=.004):
    tt = t(d); o = np.zeros(len(tt))
    for f in freqs:
        for k in (-1, 0, 1): o += np.sin(2 * np.pi * f * (1 + det * k) * tt + rng.uniform(0, 6.28))
    return o * swell(len(tt), a)
def save(name, x, peak=.9, q=4):
    x = np.asarray(x, dtype=np.float64); x = x - x.mean(); m = np.max(np.abs(x)); x = x / (m if m else 1) * peak
    # loudness: the seven sounds should sit at a similar level (mean ~ -20 dBFS). Never raise more than 12 dB (quiet tails would swell) and keep the peak under .9
    rms = np.sqrt(np.mean(x * x)); g = min(10 ** (-20 / 20) / rms if rms else 1, 4.0)
    x = x * g; m = np.max(np.abs(x)); x = x / m * peak if m > peak else x
    x[:48] *= np.linspace(0, 1, 48); x[-int(SR * .03):] *= np.linspace(1, 0, int(SR * .03))
    pcm = (np.clip(x, -1, 1) * 32767).astype('<i2'); os.makedirs(OUT, exist_ok=True)
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, 'a.wav')
        with wave.open(w, 'wb') as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', str(q), os.path.join(OUT, name + '.ogg')], check=True)

def combat():                       # golpe seco, metal y un ultimo latido grave
    n = int(SR * 3.2)
    return verb(mix(at(hit(.2, 1500, 9000, .03) * 1.2, 0, n), at(thud(60, .9, .25), 0.02, n), at(bp(noise(.9), 800, 3000) * decay(int(SR * .9), .3) * .3, 0.05, n),
                    at(thud(50, 1.2, .35) * .8, 0.9, n)), 2.2, .25, 11)
def creature():                     # gruñido grave que se rompe, garras
    n = int(SR * 3.4); tt = t(1.8); f = 70 + 25 * np.sin(2 * np.pi * 3.1 * tt) + 40 * np.exp(-tt * 1.2)
    g = sat(np.sin(2 * np.pi * np.cumsum(f) / SR) * (1 + .6 * np.sin(2 * np.pi * 27 * tt)), 4) * swell(len(tt), .25) * decay(len(tt), 1.0)
    claw = mix(*[at(hit(.18, 1800, 8000, .04), .15 + .11 * k, int(SR * .8)) for k in range(3)])
    return verb(mix(at(g, 0, n), at(claw, 0.1, n), at(thud(45, 1.4, .5), 1.1, n)), 2.4, .3, 12)
def accident():                     # caida y silencio: golpe sordo, respiracion que se apaga
    n = int(SR * 3.0); br = lp(noise(2.0), 900, 2) * (np.sin(2 * np.pi * .6 * t(2.0)) ** 2) * decay(int(SR * 2.0), 1.1) * .35
    return verb(mix(at(thud(55, 1.0, .3) * 1.1, 0, n), at(hit(.5, 100, 700, .12) * .5, 0.01, n), at(br, 0.7, n)), 2.6, .3, 13)
def narrative():                    # acorde sostenido, triste, que se disuelve
    n = int(SR * 5.0); p = pad([110, 130.8, 165, 220], 5.0, 1.4) * decay(n, 3.0)
    return verb(mix(p * .6, at(pad([55], 4.0, 1.0) * .5, 0.0, n), at(thud(48, 1.6, .5) * .4, 0, n)), 3.4, .45, 14)
def cinematic():                    # ascenso inverso y golpe de corte
    n = int(SR * 3.0); r = bp(noise(2.0), 400, 6000) * swell(int(SR * 2.0), 1.9) * .6
    return verb(mix(at(r, 0, n), at(thud(42, 1.2, .4) * 1.2, 2.0, n), at(hit(.2, 2000, 10000, .04), 2.0, n)), 2.4, .3, 15)
def boss():                         # bordon, latido doble y campana grave
    n = int(SR * 6.0); d = pad([41.2, 55, 82.4], 6.0, 2.0) * .8
    bell = sum(np.sin(2 * np.pi * f * t(3.5)) * decay(int(SR * 3.5), 1.6) * a for f, a in ((98, 1), (147.8, .5), (196.5, .35), (311, .2)))
    beat = mix(at(thud(52, .5, .15), 1.0, n), at(thud(46, .5, .15) * .8, 1.28, n), at(thud(52, .5, .15), 2.6, n), at(thud(46, .5, .15) * .8, 2.88, n))
    return verb(mix(d * .5, beat, at(bell, 0.6, n) * .6, at(thud(38, 2.0, .7) * 1.2, 0, n)), 3.8, .5, 16)
def limb():                         # crujido de hueso, desgarro humedo y golpe sordo
    n = int(SR * 1.6); crack = mix(*[at(hit(.05, 1200, 9000, .01) * (1 - .15 * k), .02 * k, int(SR * .3)) for k in range(5)])
    tear = bp(noise(.5), 200, 2500) * swell(int(SR * .5), .15) * decay(int(SR * .5), .25) * .6
    return verb(mix(at(crack, 0, n), at(tear, .05, n), at(thud(70, .6, .15) * .9, .3, n)), 1.2, .2, 17)

for name, fn in (('death_combat', combat), ('death_creature', creature), ('death_accident', accident), ('death_narrative', narrative),
                 ('death_cinematic', cinematic), ('death_boss', boss), ('limb_loss', limb)):
    save(name, fn())
    print('ok', name)
