#!/usr/bin/env python3
"""Rehace TODO el sonido de la Ballena Blanca y su musica (sintesis propia con numpy/scipy, sin muestras ni melodias de otras obras).
Voces: fundamental grave + armonicos moldeados por formantes que se mueven, gruñido (AM), saturacion y reverb de sala enorme.
Musica: tema orquestal sintetizado (taiko, cuerdas graves en ostinato, metales, coro, melodia de cuerno, risers), estereo, bucle perfecto (reverb circular).
Mismos nombres de archivo que antes: no hace falta tocar sounds.json ni WhaleSounds. Uso: python3 tools/generar_sonidos_epico.py"""
import os, subprocess, tempfile, wave, sys
import numpy as np
from scipy.signal import fftconvolve
SR = 44100
BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/mzcheckpoint/sounds/whale')
rng = np.random.default_rng(20261221)
def t(d): return np.arange(int(SR * d)) / SR
def noise(d): return rng.standard_normal(int(SR * d))
def lp(x, fc, o=4):
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); X *= 1 / (1 + (f / fc) ** o); return np.fft.irfft(X, len(x))
def hp(x, fc): return x - lp(x, fc)
def bp(x, lo, hi): return lp(hp(x, lo), hi)
def env(n, a, r, c=2.0):
    e = np.ones(n); na, nr = int(SR * a), int(SR * r)
    if na: e[:na] = (np.arange(na) / na) ** c
    if nr: e[-nr:] *= (np.arange(nr, 0, -1) / nr) ** c
    return e
def mix(*p):
    n = max(len(a) for a in p); o = np.zeros(n)
    for a in p: o[:len(a)] += a
    return o
def at(x, when, n):
    o = np.zeros(n); i = int(SR * when)
    if i < n: o[i:i + len(x)] += x[:max(0, n - i)]
    return o
def atw(x, when, n):                      # same but wraps what overflows to the start (seamless loops)
    o = np.zeros(n); i = int(SR * when) % n; m = min(len(x), n - i); o[i:i + m] += x[:m]
    rest = len(x) - m
    if rest > 0: o[:min(rest, n)] += x[m:m + n][:min(rest, n)]
    return o
def sat(x, d): return np.tanh(x * d) / np.tanh(d)

def ir(rt, seed, dark=3500):
    r = np.random.default_rng(seed); n = int(SR * rt); x = r.standard_normal(n) * np.exp(-np.arange(n) / SR * 6.9 / rt)
    x = lp(x, dark, 2); x[:int(SR * .012)] *= np.linspace(0, 1, int(SR * .012)); return x / np.sqrt(np.sum(x * x))
def verb(x, rt=2.5, wet=.3, seed=1, dark=3500):
    h = ir(rt, seed, dark); w = fftconvolve(x, h); o = np.zeros(len(w)); o[:len(x)] = x
    ex = np.sqrt(np.mean(x * x) + 1e-12); ew = np.sqrt(np.mean(w[:len(x)] ** 2) + 1e-12)
    return o + wet * w * ex / ew
def cverb(x, rt=2.5, wet=.3, seed=1, dark=3500):     # circular: the tail wraps to the start of the loop
    n = len(x); h = np.zeros(n); k = ir(rt, seed, dark)[:n]; h[:len(k)] = k
    w = np.fft.irfft(np.fft.rfft(x) * np.fft.rfft(h), n); ex = np.sqrt(np.mean(x * x) + 1e-12); ew = np.sqrt(np.mean(w * w) + 1e-12)
    return x + wet * w * ex / ew

def save(name, x, sub='', peak=.92, stereo=False, q=4):
    x = np.asarray(x, dtype=np.float64)
    if not stereo: x = x - x.mean()
    m = np.max(np.abs(x)); x = x / (m if m else 1) * peak
    x[:48] *= np.linspace(0, 1, 48)[:, None] if stereo else np.linspace(0, 1, 48)
    if not sub.startswith('music'): x[-int(SR * .02):] *= (np.linspace(1, 0, int(SR * .02))[:, None] if stereo else np.linspace(1, 0, int(SR * .02)))
    pcm = (np.clip(x, -1, 1) * 32767).astype('<i2'); out = os.path.join(BASE, sub); os.makedirs(out, exist_ok=True)
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, 'a.wav')
        with wave.open(w, 'wb') as f: f.setnchannels(2 if stereo else 1); f.setsampwidth(2); f.setframerate(SR); f.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', str(q), os.path.join(out, name + '.ogg')], check=True)
    print('%-16s %.2fs' % (name, len(x) / SR)); sys.stdout.flush()
def fit(x, d):                                       # exact length (the game relies on these durations)
    n = int(round(SR * d)); return np.pad(x, (0, max(0, n - len(x))))[:n]

# ------------------------------------------------------------------ the whale's voice
def voice(d, pts, nh=26, tilt=1.1, vib=4.2, vd=.018, growl=0.0, gf=36, f1=(520, 700), f2=(1000, 1300), drive=1.8, breath=.10, sub=.9, a=.12, r=.45):
    x = t(d); u = x / d; f = np.interp(u, [p[0] for p in pts], [p[1] for p in pts]) * (1 + vd * np.sin(2 * np.pi * vib * x) * np.minimum(1, x * 2))
    ph = np.cumsum(f) / SR * 2 * np.pi; F1 = np.interp(u, [0, 1], f1); F2 = np.interp(u, [0, 1], f2); s = np.zeros(len(x))
    for k in range(1, nh + 1):
        fk = k * f; amp = k ** -tilt * (np.exp(-((fk - F1) / (.5 * F1)) ** 2) + .6 * np.exp(-((fk - F2) / (.45 * F2)) ** 2) + .12)
        s += amp * np.sin(k * ph + .37 * k) * (fk < 16000)
    s = s / (np.max(np.abs(s)) + 1e-9) + sub * np.sin(ph) + .45 * sub * np.sin(ph * .5)
    if growl: s *= (1 - growl) + growl * np.abs(np.sin(np.pi * gf * x + 1.5 * np.sin(2 * np.pi * 2.3 * x)))
    s += breath * bp(noise(d), 180, 2400) * (.6 + .4 * np.sin(2 * np.pi * 1.1 * x)) * 2.0
    s = sat(s / (np.max(np.abs(s)) + 1e-9), drive)
    return s * env(len(x), a, r, 1.5)

def boom(d=2.0, f0=95, f1=28, dec=2.6, grit=1.0):
    x = t(d); body = np.sin(2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-x * 11)) / SR) * np.exp(-x * dec)
    return body * 1.3 + lp(noise(d), 700) * np.exp(-x * 5) * grit + hp(noise(d), 3000) * np.exp(-x * 35) * .5

def whoosh(d, lo, hi, peak=.5, c=1.6):
    x = t(d); n = noise(d); y = np.zeros(len(x)); u = np.linspace(0, 1, 6)
    for i in range(5):
        seg = bp(n, lo + (hi - lo) * u[i] * .6, lo + (hi - lo) * (u[i + 1] + .2)); w = np.exp(-((x / d - (u[i] + u[i + 1]) / 2) / .22) ** 2); y += seg * w
    return y * env(len(x), d * peak, d * (1 - peak), c)

print('-- voces')
V = {}
V['call'] = fit(verb(voice(3.4, [(0, 62), (.22, 118), (.55, 98), (1, 52)], vib=3.6, vd=.03, f1=(420, 760), f2=(850, 1250), drive=1.5, a=.35, r=1.0), 3.2, .38, 11), 3.4)
V['howl'] = fit(verb(voice(2.6, [(0, 78), (.3, 230), (.62, 170), (1, 66)], vib=5.5, vd=.04, growl=.25, f1=(650, 520), f2=(1300, 1000), drive=2.2, a=.2, r=.8), 2.6, .35, 12), 2.6)
V['charge_roar'] = fit(verb(voice(1.5, [(0, 52), (.3, 96), (1, 44)], vib=7, vd=.05, growl=.7, gf=44, drive=3.2, breath=.35, a=.04, r=.5) + .6 * bp(noise(1.5), 200, 1800) * np.exp(-t(1.5) * 2.2), 2.2, .3, 13), 1.5)
V['hurt'] = fit(verb(voice(1.3, [(0, 130), (.15, 215), (.5, 150), (1, 64)], vib=8, vd=.06, growl=.45, gf=30, f1=(780, 560), f2=(1500, 1100), drive=2.6, a=.03, r=.55), 1.8, .3, 14), 1.3)
V['roar'] = fit(verb(voice(3.6, [(0, 48), (.2, 92), (.55, 78), (1, 40)], vib=5, vd=.04, growl=.65, gf=40, drive=3.0, breath=.30, a=.1, r=1.3) + .5 * bp(noise(3.6), 150, 2200) * np.sin(np.pi * t(3.6) / 3.6) ** 2, 3.2, .36, 15), 3.6)
V['roar_pain'] = fit(verb(voice(3.4, [(0, 120), (.18, 210), (.5, 160), (.8, 95), (1, 56)], vib=9, vd=.07, growl=.5, gf=26, f1=(820, 560), f2=(1550, 1050), drive=2.8, a=.05, r=1.2), 3.0, .34, 16), 3.4)
V['roar_far'] = fit(lp(verb(voice(4.2, [(0, 46), (.2, 88), (.6, 70), (1, 38)], vib=4.5, vd=.035, growl=.5, drive=2.4, a=.5, r=1.6), 4.5, .55, 17), 900, 2) * .8, 4.2)
V['roar_inner'] = fit(lp(verb(voice(3.8, [(0, 44), (.25, 80), (.7, 62), (1, 36)], vib=4, vd=.04, growl=.6, drive=2.6, a=.3, r=1.4), 2.0, .3, 18), 1100, 2), 3.8) + .35 * sat(np.sin(2 * np.pi * 31 * t(3.8)) * env(len(t(3.8)), .8, 1.2), 2)
for k, v in V.items(): save(k, v)

print('-- cuerpo y ataques')
x = t(1.5); save('wing', fit(verb(mix(whoosh(1.5, 90, 1400, .38) * 1.2, boom(.6, 62, 30, 7, .4) * .9, at(whoosh(.9, 60, 600, .3) * .7, .55, int(SR * 1.5))), 1.6, .25, 21), 1.5))
x = t(1.2); crack = hp(noise(.12), 1500) * np.exp(-t(.12) * 45) * 2.2
save('tail_whip', fit(verb(mix(whoosh(1.2, 300, 6000, .3, 1.3) * 1.3, at(crack, .37, int(SR * 1.2)), at(boom(.8, 70, 34, 6, .5), .38, int(SR * 1.2))), 1.4, .22, 22), 1.2))
save('impact', fit(verb(boom(2.0, 100, 27, 2.4, 1.1), 2.4, .35, 23), 2.0))
save('impact_final', fit(verb(mix(boom(5.0, 85, 22, 1.2, 1.2), at(boom(3.0, 60, 20, 1.4, .8), .35, int(SR * 5)), lp(noise(5.0), 160) * np.exp(-t(5.0) * .8) * 1.1, hp(noise(5.0), 2500) * np.exp(-t(5.0) * 9) * .35), 4.0, .45, 24), 5.0))
x = t(2.4); b = np.zeros(len(x))
for k in range(34):
    c = rng.uniform(0, 2.2); f0 = rng.uniform(90, 420); d = rng.uniform(.06, .22); tt = t(d)
    b = mix(b, at(np.sin(2 * np.pi * (f0 + f0 * 1.8 * tt / d) * tt) * np.exp(-tt * 9 / d) * rng.uniform(.3, 1), c, len(x)))
save('acid_bubbles', fit(verb(mix(b, lp(noise(2.4), 500) * .3 * env(len(x), .4, .8), bp(noise(2.4), 2000, 6000) * .05), 1.6, .3, 25), 2.4))
save('contract', fit(verb(mix(voice(2.6, [(0, 52), (.7, 38), (1, 34)], vib=2.5, vd=.05, growl=.6, gf=15, drive=2.4, breath=.3, a=1.0, r=.8), .9 * bp(noise(2.6), 70, 420) * env(int(SR * 2.6), 1.4, .4), .25 * hp(noise(2.6), 2200) * env(int(SR * 2.6), 1.7, .05, 3)), 2.6, .3, 26), 2.6))
save('core_pulse', fit(verb(mix(boom(.5, 66, 36, 9, .3), at(boom(.5, 56, 34, 9, .3), .26, int(SR * 1.4)) * .8), 1.2, .25, 27), 1.4))
x = t(4.6); fall = np.sin(2 * np.pi * np.cumsum(220 * np.exp(-x * .55) + 30) / SR)
save('core_down', fit(verb(mix(boom(4.6, 90, 24, 1.1, 1.0), .5 * sat(fall, 2) * env(len(x), .05, 2.0, 1.4), voice(4.6, [(0, 130), (1, 40)], growl=.4, a=.05, r=2.0, drive=2.2) * .7, at(hp(noise(1.2), 2200) * np.exp(-t(1.2) * 4) * .4, .05, len(x))), 4.0, .5, 28), 4.6))
save('eye_hit', fit(verb(mix(boom(1.8, 150, 40, 4, 1.4), lp(noise(1.8), 2600) * np.exp(-t(1.8) * 9) * .9, voice(1.8, [(0, 180), (.2, 240), (1, 70)], growl=.5, a=.02, r=.9, drive=2.4) * .6), 1.8, .3, 29), 1.8))
save('valve_break', fit(verb(mix(boom(1.8, 120, 36, 3.5, 1.5), hp(noise(1.8), 1200) * np.exp(-t(1.8) * 6) * .7, lp(noise(1.8), 900) * np.exp(-t(1.8) * 3) * .8), 1.8, .3, 30), 1.8))
x = t(3.2); ring = sum(np.sin(2 * np.pi * f * x) * np.exp(-x * d) * a for f, d, a in [(310, 3.5, .5), (487, 4.5, .35), (733, 6, .25)])
save('wedge_place', fit(verb(mix(boom(.9, 110, 40, 6, 1.4), at(ring, .02, len(x)) * .5, hp(noise(.1), 1800) * np.exp(-t(.1) * 60) * 1.4 * np.pad(np.ones(1), (0, 0))[0] if False else at(hp(noise(.1), 1800) * np.exp(-t(.1) * 60) * 1.4, 0, len(x))), 2.4, .3, 31), 3.2))

print('-- rayo del cuerno')
x = t(6.7); u = x / 6.7; f = 55 * 2 ** (u * 4.1); ph = np.cumsum(f) / SR * 2 * np.pi
ch = sum(np.sin(k * ph) / k for k in range(1, 14)) * env(len(x), 6.0, .6, 2.4) + .7 * bp(noise(6.7), 100 + 1500 * 0, 6000) * u ** 3 * .7
pulses = np.zeros(len(x)); tp = 0.0; gap = .9
while tp < 6.2: pulses = mix(pulses, at(boom(.35, 70, 36, 12, .2) * (.5 + u[int(tp * SR)]), tp, len(x))); tp += gap; gap = max(.18, gap * .88)
save('horn_charge', fit(verb(sat(ch / np.max(np.abs(ch)), 1.4) * .8 + pulses * .7, 2.4, .3, 32), 6.7))
x = t(2.0); f = 90 + 8 * np.sin(2 * np.pi * 7 * x); ph = np.cumsum(f) / SR * 2 * np.pi; ph2 = np.cumsum(f * 1.007) / SR * 2 * np.pi
beam = sum(np.sin(k * ph) / k ** .8 + np.sin(k * ph2) / k ** .8 for k in range(1, 22)) * .25
save('horn_beam', fit(verb(mix(sat(beam, 2.2) * env(len(x), .12, .5, 1.3) + .5 * bp(noise(2.0), 600, 7000) * env(len(x), .05, .6), boom(.7, 80, 32, 5, .6) * .8), 1.8, .3, 33), 2.0))
save('horn_impact', fit(verb(mix(boom(1.8, 130, 30, 3.0, 1.2), hp(noise(1.8), 2500) * np.exp(-t(1.8) * 5) * .6, lp(noise(1.8), 1200) * np.exp(-t(1.8) * 4) * .9, bp(noise(1.8), 5000, 12000) * np.exp(-t(1.8) * 3) * .25), 2.2, .35, 34), 1.8))

print('-- ambiente')
x = t(2.4); f = np.interp(x / 2.4, [0, .5, 1], [110, 116.54, 110]); ph = np.cumsum(f) / SR * 2 * np.pi
warn = (sum(np.sin(k * ph) / k for k in range(1, 12)) + sum(np.sin(k * ph * 1.4142) / k for k in range(1, 8)) * .8) * (.55 + .45 * np.sin(2 * np.pi * 5.5 * x))
save('warning', fit(verb(mix(sat(warn / np.max(np.abs(warn)), 1.8) * env(len(x), .3, .9, 1.4), boom(.6, 60, 30, 6, .3) * .5), 2.0, .3, 35), 2.4))
save('sky_rumble', fit(verb(mix(lp(noise(3.4), 140) * 3.0 * env(int(SR * 3.4), 1.4, 1.2), np.sin(2 * np.pi * 36 * t(3.4)) * env(int(SR * 3.4), 1.2, 1.6, 1.5) * .9, bp(noise(3.4), 400, 2500) * .25 * env(int(SR * 3.4), 2.2, .4) * (rng.random(int(SR * 3.4)) > .985)), 3.0, .4, 36), 3.4))
x = t(3.6); mv = whoosh(3.6, 80, 1200, .5) * .8 + lp(noise(3.6), 260) * .6 * env(len(x), 1.2, 1.4) + np.sin(2 * np.pi * 47 * x) * .35 * env(len(x), 1.5, 1.5)
save('mist_move', fit(verb(mv, 3.0, .35, 37), 3.6))
x = t(4.8); res = sum(np.sin(2 * np.pi * (55 * h) * (1 + .002 * np.sin(2 * np.pi * (.3 + .1 * h) * x)) * x) / h ** .9 * (1 if h != 3 else .5) for h in (1, 2, 3, 4, 6, 8)) + sum(np.sin(2 * np.pi * (55.6 * h) * x) / h for h in (1, 2, 3))
save('resonance', fit(verb(sat(res, 1.2) * env(len(x), 1.8, 2.0, 1.5), 3.5, .45, 38), 4.8))
save('swallow', fit(verb(mix(whoosh(3.0, 100, 2200, .35, 1.4) * 1.1, at(boom(1.4, 70, 26, 2.5, 1.0), 1.5, int(SR * 3)), at(voice(1.2, [(0, 140), (1, 50)], growl=.6, a=.1, r=.7, drive=2.4) * .7, 1.45, int(SR * 3))), 2.6, .35, 39), 3.0))
x = t(1.8); crk = sum(at(hp(noise(.05), 900) * np.exp(-t(.05) * 80), c, len(x)) * rng.uniform(.5, 1) for c in (0, .05, .13, .21, .34))
save('tree_crack', fit(verb(mix(crk * 2.2, boom(1.8, 90, 34, 3.2, .8), bp(noise(1.8), 250, 1400) * np.exp(-x * 5) * .8), 2.4, .35, 40), 1.8))
x = t(2.8); f = 85 + 40 * np.sin(2 * np.pi * .45 * x) + 20 * np.sin(2 * np.pi * 1.7 * x); ph = np.cumsum(f) / SR * 2 * np.pi
grn = sum(np.sin(k * ph) / k for k in range(1, 18)) * (.5 + .5 * np.abs(np.sin(2 * np.pi * 9 * x)))
save('tree_creak', fit(verb(sat(bp(grn, 120, 1500), 1.6) * env(len(x), .5, 1.2) + .3 * bp(noise(2.8), 200, 900) * env(len(x), .8, .8), 2.4, .3, 41), 2.8))

print('-- ambiente interior (bucle)')
n = int(SR * 8.0); x = np.arange(n) / SR
beat = lambda w: at(boom(.7, 64, 32, 8, .2), w, n) + at(boom(.7, 56, 30, 8, .2), w + .32, n) * .8
heart = sum(beat(w) for w in (.3, 2.3, 4.3, 6.3))
drone = np.sin(2 * np.pi * 41 * x) * .8 + np.sin(2 * np.pi * 61.5 * x + np.sin(2 * np.pi * .25 * x)) * .5 + sum(np.sin(2 * np.pi * (123 * h) * x) / h for h in (1, 2, 3)) * .15 * (.6 + .4 * np.sin(2 * np.pi * .125 * x))
gur = lp(noise(8.0), 380) * (.5 + .5 * np.sin(2 * np.pi * (.5) * x + 1.3) ** 2) * .5 + bp(noise(8.0), 1500, 4500) * .03 * (rng.random(n) > .995)
save('inside_ambience', cverb(sat(drone * .8 + heart * .9 + gur, 1.2), 3.2, .5, 42), 'sounds_tmp') if False else save('inside_ambience', cverb(sat(drone * .8 + heart * .9 + gur, 1.2), 3.2, .5, 42))

# ------------------------------------------------------------------ music (stereo, seamless loops)
print('-- musica')
def hz(m): return 440 * 2 ** ((m - 69) / 12)
def saw(f, d, nh=18, vib=0.0, det=0.0):
    tt = t(d); ph = 2 * np.pi * f * tt + (vib * np.sin(2 * np.pi * 5.2 * tt) if vib else 0)
    s = sum(np.sin(k * ph) / k for k in range(1, nh + 1) if f * k < 14000)
    if det: s = s + sum(np.sin(k * (ph * (1 + det))) / k for k in range(1, nh + 1) if f * k < 14000)
    return s
def taiko(f=62, d=1.4): tt = t(d); return (np.sin(2 * np.pi * np.cumsum(f + 70 * np.exp(-tt * 28)) / SR) * np.exp(-tt * 3.2) * 1.2 + lp(noise(d), 1500) * np.exp(-tt * 38) * .7 + .35 * np.sin(2 * np.pi * f * 2.02 * tt) * np.exp(-tt * 9))
def hit(chord, d=2.2): tt = t(d); s = sum(saw(hz(m), d, 22, det=.004) for m in chord); return lp(s, 3200, 2) * np.exp(-tt * 1.6) * env(len(tt), .004, .3) + hp(noise(d), 5000) * np.exp(-tt * 3) * .12
def vowel(f, d, F=((700, 1.0), (1100, .7), (2500, .25))):
    s = saw(f, d, 30, vib=.8, det=.003); ax = np.fft.rfftfreq(len(s), 1 / SR); S = np.fft.rfft(s); g = sum(a * np.exp(-((ax - ff) / (.28 * ff)) ** 2) for ff, a in F) + .03; return np.fft.irfft(S * g, len(s))

def theme(name, bpm, bars, prog, motif, pattern, tension=1.0, final=False, heart=False, q=3):
    beat = 60 / bpm; bl = 4 * beat; n = int(SR * bl * bars); L = np.zeros(n); R = np.zeros(n)
    lay = {k: np.zeros(n) for k in ('taiko', 'low', 'brass', 'choir', 'lead', 'fx')}
    for bi in range(bars):
        root = prog[bi % len(prog)]; t0 = bi * bl; sec = bi // 4
        # taiko: pattern of 8th-note steps ('K' big, 'k' soft, 'F' fill)
        for st, ev in enumerate(pattern):
            tm = t0 + st * beat / 2
            if ev == 'K': lay['taiko'] += atw(taiko(58, 1.5), tm, n)
            elif ev == 'k': lay['taiko'] += atw(taiko(74, .9), tm, n) * .55
            elif ev == 'F': lay['taiko'] += atw(taiko(96, .5), tm, n) * .5
        # low strings: driving 8ths on the root (accents on beats), thickness grows with the section
        for st in range(8):
            f = hz(root - 12 + (7 if st % 8 == 5 else 0)); lay['low'] += atw(saw(f, beat * .5 * .92, 14, det=.003) * env(int(SR * beat * .5 * .92), .01, .1), t0 + st * beat / 2, n) * (1.0 if st % 2 == 0 else .6)
        # brass: sustained power chord (root+5th+octave), swell over the bar, +third in the final
        ch = [root - 12, root, root + 7, root + 12] + ([root + 15] if final else [])
        d = bl * 1.02; brass = sum(saw(hz(m), d, 20, vib=.5, det=.002) for m in ch); lay['brass'] += atw(brass * env(int(SR * d), bl * .45, bl * .25, 1.3), t0, n) * (.5 + .2 * sec)
        # choir pad: octave up, slow
        if bi % 2 == 0 and sec >= 1: dc = bl * 2.05; ch_ = vowel(hz(root + 12), dc); lay['choir'] += atw(ch_ * env(len(ch_), bl * .8, bl * .8, 1.4), t0, n)
        # lead (horn): the motif, [semitone offset, start (beats), length (beats)]
        if sec >= (0 if final else 1):
            for off, b0, ln in motif[bi % len(motif)]:
                dd = beat * ln; lay['lead'] += atw(saw(hz(root + 12 + off), dd, 22, vib=1.0, det=.003) * env(int(SR * dd), .03, min(.25, dd * .5), 1.3), t0 + b0 * beat, n)
        if bi % 4 == 0 and bi > 0: lay['fx'] += atw(hit([root - 12, root, root + 7, root + 12, root + 16]), t0, n) * 1.3        # ensemble hit at each section
        if bi % 4 == 3: rs = hp(noise(bl), 400) * env(int(SR * bl), bl * .95, .02, 3.0); lay['fx'] += atw(rs, t0, n) * .35 * tension        # riser into the next section
        if heart: lay['fx'] += atw(taiko(46, 1.0), t0, n) * .9 + atw(taiko(46, .8), t0 + beat * .62, n) * .6
    lay['taiko'] *= 1.3; lay['low'] = lp(lay['low'], 1100, 2) * .5; lay['brass'] = lp(lay['brass'], 2400, 2) * .45; lay['choir'] = lay['choir'] * .5; lay['lead'] = lp(lay['lead'], 3600, 2) * .5
    dry = sum(lay.values()); dry = sat(dry / (np.max(np.abs(dry)) + 1e-9), 1.5)
    wetL = cverb(dry, 3.0, .45, 51); wetR = cverb(dry, 3.0, .45, 52)
    sp = lambda k, p: (lay[k] * (1 - p), lay[k] * p)
    pan = {'taiko': .5, 'low': .38, 'brass': .62, 'choir': .5, 'lead': .55, 'fx': .5}
    L = wetL; R = wetR
    L = L * .9 + sum(lay[k] * (1 - pan[k]) for k in lay) * .35; R = R * .9 + sum(lay[k] * pan[k] for k in lay) * .35
    st = np.stack([L, R], 1); st = sat(st / (np.max(np.abs(st)) + 1e-9), 1.25); save(name, st, 'music', peak=.9, stereo=True, q=q)

# D minor: Dm - Bb - F/C - C   |  motifs: (semitones above the chord root, start beat, length beats)
PROG = [50, 46, 53, 48]
M1 = [[(0, 0, 2), (3, 2, 1), (7, 3, 1)], [(7, 0, 3), (5, 3, 1)], [(12, 0, 2), (10, 2, 1), (7, 3, 1)], [(7, 0, 4)]]
M2 = [[(0, 0, 1), (0, 1, 1), (7, 2, 1), (5, 3, 1)], [(3, 0, 2), (7, 2, 2)], [(12, 0, 1), (10, 1, 1), (7, 2, 2)], [(5, 0, 2), (3, 2, 2)]]
MF = [[(12, 0, 1.5), (10, 1.5, .5), (7, 2, 1), (10, 3, 1)], [(14, 0, 2), (12, 2, 1), (10, 3, 1)], [(15, 0, 1.5), (14, 1.5, .5), (12, 2, 2)], [(7, 0, 1), (12, 1, 1), (14, 2, 2)]]
P1 = ['K', None, None, 'k', 'K', None, 'k', None]
P2 = ['K', 'k', 'k', None, 'K', 'k', 'F', 'k']
PF = ['K', 'k', 'K', 'k', 'K', 'F', 'K', 'F']
theme('battle_1', 100, 16, PROG, M1, P1)
theme('battle_2', 124, 16, PROG, M2, P2, tension=1.3)
theme('battle_final', 140, 16, [50, 46, 53, 45], MF, PF, tension=1.6, final=True)
theme('battle_inside', 64, 8, [43, 41, 46, 44], [[(0, 0, 4)], [(3, 0, 2), (1, 2, 2)]], ['K', None, None, None, 'k', None, None, None], tension=.8, heart=True)
