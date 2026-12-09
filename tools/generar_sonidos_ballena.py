#!/usr/bin/env python3
"""Sintetiza (desde cero, con numpy; sin muestras de otras obras) los sonidos de las cinematicas de la Ballena Blanca.
Salida: src/main/resources/assets/mzcheckpoint/sounds/whale/*.ogg (mono, 44.1 kHz, libvorbis). Semillas fijas = resultado reproducible.
Uso: python3 tools/generar_sonidos_ballena.py"""
import os, subprocess, sys, tempfile, wave
import numpy as np
SR = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/mzcheckpoint/sounds/whale')
rng = np.random.default_rng(20261208)
def t(d): return np.arange(int(SR * d)) / SR
def noise(d): return rng.standard_normal(int(SR * d))
def lp(x, fc):                                        # FFT low-pass (brick wall softened)
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); X *= 1 / (1 + (f / fc) ** 4); return np.fft.irfft(X, len(x))
def hp(x, fc): return x - lp(x, fc)
def bp(x, lo, hi): return lp(hp(x, lo), hi)
def env(n, a, r, curve=2.0):
    e = np.ones(n); na, nr = int(SR * a), int(SR * r)
    if na: e[:na] = (np.arange(na) / na) ** curve
    if nr: e[-nr:] *= (np.arange(nr, 0, -1) / nr) ** curve
    return e
def sweep(f0, f1, d, curve=1.0):
    x = t(d); u = (x / d) ** curve; f = f0 + (f1 - f0) * u; return np.sin(2 * np.pi * np.cumsum(f) / SR)
def saw_f(freqs):
    ph = np.cumsum(freqs) / SR; return 2 * (ph - np.floor(ph + 0.5))
def roar(d, f0, f1, wob, cut, grit, seed_shift=0):
    n = int(SR * d); x = t(d); u = x / d
    f = (f0 + (f1 - f0) * np.sin(np.pi * u) ** 0.7) * (1 + wob * np.sin(2 * np.pi * (5.5 + 2 * u) * x))
    s = saw_f(f) * 0.7 + saw_f(f * 2.01) * 0.3 + saw_f(f * 0.5) * 0.5
    s = s * (1 + grit * noise(d) * 0.6)                     # growl: amplitude noise
    form = lp(s, cut) + 0.5 * bp(s, 300, 900) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.7 * x))      # moving formant
    return form * env(n, 0.35 * d, 0.45 * d, 1.6)
def thump(d, f, decay):
    x = t(d); return np.sin(2 * np.pi * (f + 40 * np.exp(-x * 25)) * x) * np.exp(-x * decay)
def mix(*parts):
    n = max(len(p) for p in parts); o = np.zeros(n)
    for p in parts: o[:len(p)] += p
    return o
def at(x, when, n): o = np.zeros(n); i = int(SR * when); o[i:i + len(x)] += x[:max(0, n - i)]; return o
def save(name, x, peak=0.89):
    x = np.asarray(x, dtype=np.float64); x = x - x.mean(); m = np.max(np.abs(x)); x = x / (m if m else 1) * peak
    x[:64] *= np.linspace(0, 1, 64)                                     # avoid clicks on starts (the hard cut of the warning is deliberate: see below)
    pcm = (np.clip(x, -1, 1) * 32767).astype('<i2')
    os.makedirs(OUT, exist_ok=True)
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, 'a.wav')
        with wave.open(w, 'wb') as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(OUT, name + '.ogg')], check=True)
    print('%-20s %.2fs' % (name, len(x) / SR))

# 1 warning: distant two-tone alarm that STOPS ABRUPTLY at full level (no release)
d = 2.4; x = t(d); tone = np.where((x % 0.6) < 0.3, 440.0, 330.0); a = np.sin(2 * np.pi * np.cumsum(tone) / SR) * 0.6 + np.sin(2 * np.pi * np.cumsum(tone * 2.5) / SR) * 0.15
a = lp(a, 1800) * (0.6 + 0.4 * np.sin(2 * np.pi * 7 * x)); a = a + 0.08 * lp(noise(d), 600)
w = a.copy(); y = w.copy(); y[int(SR * 2.1):] = 0                      # cut at 2.1 s: silence follows
save('warning', y[:int(SR * 2.4)])
# 2 far roar / 3 close roar / 4 pain roar / 5 inner roar
save('roar_far', lp(roar(4.2, 48, 82, 0.03, 420, 0.5), 700) * 1.0)
save('roar', roar(3.6, 58, 120, 0.04, 1200, 0.7))
p = roar(3.4, 85, 190, 0.07, 1800, 0.9); save('roar_pain', np.tanh(p * 2.2) * env(len(p), 0.02, 0.2))
save('roar_inner', lp(roar(3.8, 40, 70, 0.03, 300, 0.6), 380))
# 6 mist movement: swell of filtered noise + deep rumble
d = 3.6; n = int(SR * d); u = t(d) / d
save('mist_move', mix(bp(noise(d), 120, 900) * np.sin(np.pi * u) ** 2 * 1.0, lp(noise(d), 90) * np.sin(np.pi * u) * 1.5, 0.3 * np.sin(2 * np.pi * 38 * t(d)) * np.sin(np.pi * u)))
# 7 eye hit: sharp wet impact + sustained pained squeal
d = 1.8; n = int(SR * d); x = t(d)
save('eye_hit', mix(thump(d, 110, 9) * 1.2, hp(noise(d), 1500) * np.exp(-x * 30) * 0.7, bp(noise(d), 200, 800) * np.exp(-x * 7) * 0.5, sweep(900, 260, d, 0.5) * np.exp(-x * 3) * 0.25))
# 8 interior ambience: drone + slow organic gurgles + heartbeat
d = 8.0; n = int(SR * d); x = t(d)
dr = lp(noise(d), 160) * 2 + 0.4 * np.sin(2 * np.pi * 46 * x + 2 * np.sin(2 * np.pi * 0.2 * x)) + 0.25 * np.sin(2 * np.pi * 69.3 * x)
gur = bp(noise(d), 180, 520) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.37 * x)) ** 3 * 0.6
hb = sum(at(thump(0.5, 52, 12) * 0.9, k * 1.1, n) + at(thump(0.4, 46, 14) * 0.6, k * 1.1 + 0.28, n) for k in range(int(d / 1.1)))
amb = dr + gur + hb; amb *= env(n, 0.8, 0.8, 1.0); save('inside_ambience', amb)
# 9 valve break: crack + wet burst + hiss
d = 1.8; x = t(d)
save('valve_break', mix(hp(noise(d), 2500) * np.exp(-x * 45) * 1.0, bp(noise(d), 150, 900) * np.exp(-x * 5) * 0.8, thump(d, 70, 7) * 0.9, hp(noise(d), 4000) * np.exp(-x * 3) * 0.2 * (x > 0.1)))
# 10 core pulse: double heartbeat
d = 1.4; n = int(SR * d); save('core_pulse', mix(at(thump(0.6, 58, 9), 0.0, n), at(thump(0.5, 50, 11) * 0.7, 0.32, n), 0.25 * at(lp(noise(0.5), 200) * np.exp(-t(0.5) * 10), 0.0, n)))
# 11 core down: long descending shutdown + last beat
d = 4.6; n = int(SR * d); x = t(d); u = x / d
f = 120 * (1 - u) ** 2 + 22; dn = np.sin(2 * np.pi * np.cumsum(f) / SR) * (1 - u) ** 0.6 + 0.4 * lp(noise(d), 120) * (1 - u)
save('core_down', mix(dn, at(thump(1.0, 40, 5) * 0.8, 3.5, n)))
# 12 wedge placement: inharmonic resonant bell + shimmer
d = 3.2; x = t(d); b = sum(a * np.sin(2 * np.pi * f0 * x + ph) * np.exp(-x * dk) for a, f0, ph, dk in [(1, 523.3, 0, 1.6), (0.7, 1347.0, 0.7, 2.2), (0.5, 2204.0, 1.3, 3.0), (0.35, 3141.0, 2.1, 3.6), (0.5, 261.6, 0.2, 1.0)])
save('wedge_place', b + 0.2 * hp(noise(d), 5000) * np.exp(-x * 25))
# 13 resonance: rising hum with beating partials (intensity builds)
d = 4.8; n = int(SR * d); x = t(d); u = x / d
r = sum(np.sin(2 * np.pi * (f0 * (1 + 0.5 * u)) * x) * a for f0, a in [(110, 1), (110.7, 0.9), (220.4, 0.5), (331.0, 0.35), (442.5, 0.25)]) * (0.2 + 0.8 * u ** 1.3)
save('resonance', (r + 0.15 * bp(noise(d), 800, 3000) * u ** 2) * env(n, 0.4, 0.5, 1.0))
# 14 tree creak: stick-slip wooden groan
d = 2.8; x = t(d); u = x / d
fr = 70 + 40 * np.sin(2 * np.pi * 0.9 * x) + 25 * u; cr = saw_f(fr) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 13 * x * (1 + u)))) ; cr = bp(cr + 0.5 * noise(d), 90, 700)
save('tree_creak', cr * np.sin(np.pi * u) ** 0.8)
# 15 tree crack: splintering
d = 1.8; x = t(d); sp = sum(at(hp(noise(0.12), 800) * np.exp(-t(0.12) * 40), 0.02 + rng.random() * 0.5, int(SR * d)) * (0.4 + rng.random()) for _ in range(14))
save('tree_crack', mix(hp(noise(d), 1200) * np.exp(-x * 18), sp, thump(d, 95, 8) * 0.6))
# 16 final impact: huge boom + debris + long tail
d = 5.0; n = int(SR * d); x = t(d)
save('impact_final', mix(thump(d, 38, 2.2) * 1.4, lp(noise(d), 250) * np.exp(-x * 2.5) * 1.2, bp(noise(d), 300, 3000) * np.exp(-x * 6) * 0.7, hp(noise(d), 2000) * np.exp(-x * 12) * 0.4))
# 17 swallow: suction + gulp
d = 3.0; n = int(SR * d); x = t(d); u = x / d
suc = (bp(noise(d), 150, 1200) * (1 - u) + bp(noise(d), 150, 3700) * u) * u ** 1.5; gulp = at(sweep(220, 60, 0.5, 0.6) * np.exp(-t(0.5) * 5) * 1.2, 2.3, n)
save('swallow', mix(suc, gulp, lp(noise(d), 100) * u * 1.2))
# 18 distant thunder-like rumble used as lightning cue of the clones phase (original synthesis)
d = 3.4; x = t(d); save('sky_rumble', lp(noise(d), 200) * np.exp(-((x - 0.6) / 0.9) ** 2) * 2 + hp(noise(d), 3000) * np.exp(-x * 20) * 0.35)
