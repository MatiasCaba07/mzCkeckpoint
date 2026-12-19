#!/usr/bin/env python3
"""Sintetiza desde cero (numpy, sin muestras ni melodias de otras obras) el sonido de combate de la Ballena Blanca:
voces de ballena (canto/aullido/herida), aleteo, latigazo de cola, impacto, acido, contraccion y 4 temas de batalla (bucle).
Salida: sounds/whale/*.ogg y sounds/whale/music/*.ogg (mono 44.1 kHz libvorbis). Uso: python3 tools/generar_sonidos_combate.py"""
import os, subprocess, tempfile, wave
import numpy as np
SR = 44100
BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/mzcheckpoint/sounds/whale')
rng = np.random.default_rng(20261218)
def t(d): return np.arange(int(SR * d)) / SR
def noise(d): return rng.standard_normal(int(SR * d))
def lp(x, fc):
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); X *= 1 / (1 + (f / fc) ** 4); return np.fft.irfft(X, len(x))
def hp(x, fc): return x - lp(x, fc)
def bp(x, lo, hi): return lp(hp(x, lo), hi)
def adsr(n, a, r, curve=2.0):
    e = np.ones(n); na, nr = int(SR * a), int(SR * r)
    if na: e[:na] = (np.arange(na) / na) ** curve
    if nr: e[-nr:] *= (np.arange(nr, 0, -1) / nr) ** curve
    return e
def mix(*p):
    n = max(len(a) for a in p); o = np.zeros(n)
    for a in p: o[:len(a)] += a
    return o
def at(x, when, n):
    o = np.zeros(n); i = int(SR * when)
    if i < n: o[i:i + len(x)] += x[:max(0, n - i)]
    return o
def save(name, x, sub='', peak=0.89):
    x = np.asarray(x, dtype=np.float64); x = x - x.mean(); m = np.max(np.abs(x)); x = x / (m if m else 1) * peak
    x[:64] *= np.linspace(0, 1, 64)
    pcm = (np.clip(x, -1, 1) * 32767).astype('<i2'); out = os.path.join(BASE, sub); os.makedirs(out, exist_ok=True)
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, 'a.wav')
        with wave.open(w, 'wb') as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(out, name + '.ogg')], check=True)
    print('%-18s %.2fs' % (name, len(x) / SR))

def voice(d, pts, vib=5.5, vdepth=0.025, harm=(1, .55, .35, .2, .1), breath=0.05):
    """Whale-like cry: a smooth pitch contour (list of (time_fraction, Hz)) with vibrato, a few harmonics and a little breath."""
    x = t(d); u = x / d; f = np.interp(u, [p[0] for p in pts], [p[1] for p in pts])
    f = f * (1 + vdepth * np.sin(2 * np.pi * vib * x) * np.minimum(1, x * 2))
    ph = np.cumsum(f) / SR; s = sum(h * np.sin(2 * np.pi * ph * (i + 1) + 0.3 * i) for i, h in enumerate(harm))
    s = s * (1 + 0.15 * np.sin(2 * np.pi * 0.9 * x))
    s += breath * lp(noise(d), 1200) * 4
    return s * adsr(len(x), min(0.25, d * 0.15), min(0.8, d * 0.4), 1.6)

# ---------------------------------------------------------------- voices (nothing like the dragon: tonal, sliding, deep)
save('call', voice(3.4, [(0, 90), (.25, 150), (.6, 120), (1, 70)], harm=(1, .7, .4, .2, .12, .06)))
save('howl', voice(2.6, [(0, 180), (.35, 420), (.7, 300), (1, 110)], vib=6.5, vdepth=0.04, harm=(1, .5, .45, .3, .2, .1)))
save('charge_roar', mix(voice(1.5, [(0, 70), (.3, 110), (1, 55)], vib=8, vdepth=.05, harm=(1, .8, .6, .4, .3), breath=.2), 0.5 * at(bp(noise(1.2), 200, 1200) * adsr(int(SR * 1.2), .3, .5), 0.2, int(SR * 1.5))))
save('hurt', voice(1.3, [(0, 260), (.2, 330), (1, 90)], vib=7, vdepth=.05, harm=(1, .6, .5, .3, .2), breath=.1))
save('wing', mix(lp(noise(1.5), 600) * adsr(int(SR * 1.5), .55, .7, 1.4) * 1.0, 0.5 * lp(noise(1.5), 180) * adsr(int(SR * 1.5), .5, .7, 1.2)))
x = t(1.2); save('tail_whip', mix(bp(noise(1.2), 400, 5000) * np.exp(-((x - .35) / .12) ** 2) * 0.9, at(np.sin(2 * np.pi * (70 + 90 * np.exp(-t(.7) * 18)) * t(.7)) * np.exp(-t(.7) * 7), .4, int(SR * 1.2)) * 1.3, at(bp(noise(.5), 1500, 9000) * np.exp(-t(.5) * 30), .4, int(SR * 1.2)) * .8))
x = t(2.0); save('impact', mix(np.sin(2 * np.pi * (48 + 70 * np.exp(-x * 14)) * x) * np.exp(-x * 2.6) * 1.2, lp(noise(2.0), 900) * np.exp(-x * 4) * .9, hp(noise(2.0), 2500) * np.exp(-x * 20) * .5))
x = t(2.4); b = np.zeros(len(x))
for k in range(26):
    c = rng.uniform(0, 2.2); f0 = rng.uniform(250, 900); d = rng.uniform(.04, .12); tt = t(d)
    b = mix(b, at(np.sin(2 * np.pi * (f0 + f0 * 1.5 * tt / d) * tt) * np.exp(-tt * 35 / d * .4) * rng.uniform(.3, 1), c, len(x)))
save('acid_bubbles', mix(b, lp(noise(2.4), 700) * .25 * adsr(len(x), .3, .5)))
x = t(2.6); save('contract', mix(voice(2.6, [(0, 55), (.8, 42), (1, 38)], vib=3, vdepth=.04, harm=(1, .9, .6, .4), breath=.15), lp(noise(2.6), 300) * adsr(len(x), 1.2, .4) * .8, hp(noise(2.6), 1500) * adsr(len(x), 1.5, .1, 3) * .12))

# ---------------------------------------------------------------- music (original themes; short ostinatos, drums, pads), seamless loops
def pluck(f, d, cut=1800):
    tt = t(d); s = sum(np.sin(2 * np.pi * f * (k + 1) * tt) / (k + 1) for k in range(1, 9) if f * (k + 1) < 9000) * np.exp(-tt * 9)
    return lp(s, cut) * adsr(len(tt), .004, .05)
def pad(freqs, d, wob=.004):
    tt = t(d); s = sum(np.sin(2 * np.pi * f * (1 + wob * np.sin(2 * np.pi * (.3 + .07 * i) * tt)) * tt) + .4 * np.sin(2 * np.pi * 2 * f * tt) for i, f in enumerate(freqs))
    return s * adsr(len(tt), d * .35, d * .35, 1.5)
def drum(f, d=.5, dec=9): tt = t(d); return np.sin(2 * np.pi * (f + 60 * np.exp(-tt * 30)) * tt) * np.exp(-tt * dec) + .25 * lp(noise(d), 700) * np.exp(-tt * 20)
def snare(): tt = t(.25); return bp(noise(.25), 800, 6000) * np.exp(-tt * 22)
def hz(m): return 440 * 2 ** ((m - 69) / 12)
def theme(name, bpm, bars, chords, motif, drums, pads=True, density=1.0, heart=False):
    beat = 60 / bpm; n = int(SR * beat * 4 * bars); o = np.zeros(n)
    for bi in range(bars):
        root = chords[bi % len(chords)]; t0 = bi * 4 * beat
        if pads: o += at(pad([hz(root - 12), hz(root), hz(root + 7), hz(root + 15)], beat * 4.0), t0, n) * .18
        for k, step in enumerate(motif):
            if step is None or rng.random() > density: continue
            o += at(pluck(hz(root + step), beat * .45), t0 + k * beat / 2, n) * .22
        for k, ev in enumerate(drums):
            tm = t0 + k * beat / 2
            if ev == 'K': o += at(drum(52), tm, n) * .9
            elif ev == 'S': o += at(snare(), tm, n) * .5
            elif ev == 'T': o += at(drum(90, .4, 11), tm, n) * .6
        if heart: o += at(drum(46, .6, 6), t0, n) * .9 + at(drum(46, .6, 6), t0 + beat * .6, n) * .7
    o += at(hp(noise(beat * 4), 3000) * adsr(int(SR * beat * 4), beat * 3.9, .01, 3), (bars - 1) * 4 * beat, n) * 0.0    # reserved for risers
    save(name, o, 'music')
save_dir = 'music'
theme('battle_1', 96, 8, [50, 46, 53, 48], [0, None, 7, None, 3, 7, None, 12], ['K', None, None, 'T', 'S', None, 'T', None], density=.8)
theme('battle_2', 116, 8, [50, 46, 53, 45], [0, 0, 7, 3, 0, 12, 7, 3], ['K', 'T', 'S', None, 'K', 'K', 'S', 'T'])
theme('battle_inside', 72, 8, [43, 44, 43, 41], [0, None, None, 1, None, None, 6, None], [None] * 8, density=.7, heart=True)
theme('battle_final', 132, 8, [50, 46, 41, 48], [0, 7, 12, 7, 3, 10, 12, 15], ['K', 'K', 'S', 'T', 'K', 'T', 'S', 'S'])
