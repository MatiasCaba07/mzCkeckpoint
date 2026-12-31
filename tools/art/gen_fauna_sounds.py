#!/usr/bin/env python3
"""Original fauna sounds, synthesised from scratch (additive voice + formant filters + filtered noise); nothing is sampled from vanilla or any other work.
Writes assets/mzcheckpoint/sounds/fauna/<species>_<event>_<n>.ogg and the fauna.* block of sounds.json (between the BEGIN/END FAUNA markers).
Events per species: ambient hurt death alert step eat rest (+ attack for ash_fox and land_dragon). Run from the project root; needs numpy, scipy and ffmpeg (libvorbis)."""
import sys, json, os, subprocess, tempfile
import numpy as np
from scipy.signal import butter, lfilter, sosfilt
from scipy.io import wavfile

SR = 32000
OUT = "src/main/resources/assets/mzcheckpoint/sounds/fauna"
SJ = "src/main/resources/assets/mzcheckpoint/sounds.json"
rng = np.random.default_rng(20261229)

def t_(d): return np.arange(int(d * SR)) / SR
def env(n, a=0.01, r=0.08, curve=1.0):
    e = np.ones(n); na, nr = max(1, int(a * SR)), max(1, int(r * SR))
    e[:na] = np.linspace(0, 1, na) ** curve; e[-nr:] *= np.linspace(1, 0, nr) ** curve
    return e
def glide(d, pts):
    """Pitch contour from (time fraction, Hz) points."""
    n = int(d * SR); xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
    return np.interp(np.linspace(0, 1, n), xs, ys)
def voice(f0, harm=24, tilt=1.2, jitter=0.012, vib=(0, 0), subharm=0.0):
    """Glottal-like additive source following the contour f0 (Hz array)."""
    n = len(f0); ph = np.cumsum(2 * np.pi * (f0 * (1 + jitter * rng.standard_normal(n).cumsum() / np.sqrt(np.arange(1, n + 1)) * 0.2 + (vib[1] * np.sin(2 * np.pi * vib[0] * np.arange(n) / SR) if vib[0] else 0))) / SR)
    s = np.zeros(n)
    for k in range(1, harm + 1):
        s += np.sin(k * ph + rng.uniform(0, 6.28)) / k ** tilt * (f0 * k < SR / 2 - 1000)
    if subharm: s += subharm * np.sin(0.5 * ph)
    return s / max(1e-9, np.abs(s).max())
def noise(n): return rng.standard_normal(n)
def band(x, lo, hi, order=3):
    hi = min(hi, SR / 2 - 200); sos = butter(order, [lo, hi], btype="band", fs=SR, output="sos"); return sosfilt(sos, x)
def low(x, fc, order=3): return sosfilt(butter(order, fc, btype="low", fs=SR, output="sos"), x)
def high(x, fc, order=3): return sosfilt(butter(order, fc, btype="high", fs=SR, output="sos"), x)
def formant(x, f, bw):
    """Two-pole resonator (vocal tract formant)."""
    r = np.exp(-np.pi * bw / SR); th = 2 * np.pi * f / SR
    return lfilter([1 - r], [1, -2 * r * np.cos(th), r * r], x)
def tract(x, fs, amount=1.0):
    y = sum(formant(x, f, bw) * g for f, bw, g in fs); return y / max(1e-9, np.abs(y).max()) * amount
def thump(f, d, k=18.0, click=0.3):
    t = t_(d); s = np.sin(2 * np.pi * f * (1 + 0.5 * np.exp(-t * 40)) * t) * np.exp(-t * k)
    return s + click * high(noise(len(t)), 1500) * np.exp(-t * 120)
def clicks(times, d, f=(2500, 6000), k=260):
    y = np.zeros(int(d * SR))
    for t0 in times:
        n = int(0.03 * SR); i = int(t0 * SR)
        if i + n > len(y): continue
        y[i:i + n] += band(noise(n), *f) * np.exp(-np.arange(n) / SR * k)
    return y
def breath(d, f=(300, 1800), cycles=1.0, depth=0.8):
    n = int(d * SR); e = np.sin(np.linspace(0, np.pi * cycles * 2, n) - np.pi / 2) * 0.5 + 0.5
    return band(noise(n), *f) * (1 - depth + depth * e)
def fin(x, gain=0.8):
    x = np.asarray(x, float); x = x - x.mean()
    x = x * env(len(x), 0.004, 0.03); return x / max(1e-9, np.abs(x).max()) * gain
def jit(v, p=0.08): return v * (1 + p * rng.uniform(-1, 1))

DEER_T = [(560, 120, 1.0), (1500, 220, 0.6), (2600, 300, 0.25)]
HARE_T = [(900, 150, 1.0), (2400, 300, 0.5)]
BIRD_T = [(2200, 400, 1.0), (3800, 600, 0.5)]
FOX_T = [(700, 120, 1.0), (1700, 220, 0.7), (3000, 350, 0.3)]
DRAG_T = [(280, 70, 1.0), (700, 110, 0.8), (1300, 200, 0.3)]
FROG_T = [(650, 120, 1.0), (1700, 260, 0.45)]

# ---------------------------------------------------------------- species: each function returns one variant of the event
def deer(ev):
    if ev == "ambient":
        d = jit(0.55); x = tract(voice(glide(d, [(0, 190), (0.3, 235), (1, 170)]), tilt=1.0, vib=(22, 0.03)) * env(int(d * SR), 0.06, 0.2), DEER_T)
        return x + 0.25 * band(noise(len(x)), 500, 2500) * env(len(x), 0.05, 0.2)
    if ev == "alert":          # snort: a hard exhale through the nose + a short foot stamp
        d = 0.5; n = int(d * SR); sn = band(noise(n), 700, 4200) * np.exp(-t_(d) * 14) * env(n, 0.002, 0.1)
        y = sn.copy(); st = thump(110, 0.2); y[int(0.22 * SR):int(0.22 * SR) + len(st)] += 0.9 * st; return y
    if ev == "hurt":
        d = jit(0.38); return tract(voice(glide(d, [(0, 520), (0.2, 640), (1, 330)]), tilt=0.9) * env(int(d * SR), 0.01, 0.12), DEER_T)
    if ev == "death":
        d = 1.2; return tract(voice(glide(d, [(0, 420), (0.15, 460), (1, 120)]), tilt=0.9, vib=(14, 0.04)) * env(int(d * SR), 0.02, 0.5), DEER_T) + 0.2 * breath(d, (400, 2200), 1, 0.9)
    if ev == "step":           # soft split-hoof tap on soil/leaves
        return 0.8 * thump(jit(170, 0.2), 0.16, 30) + 0.25 * band(noise(int(0.16 * SR)), 600, 3000) * np.exp(-t_(0.16) * 45)
    if ev == "eat":            # tearing grass, two pulls
        d = 0.6; y = np.zeros(int(d * SR))
        for t0 in (0.03, 0.3):
            n = int(0.22 * SR); y[int(t0 * SR):int(t0 * SR) + n] += band(noise(n), 1500, 6500) * np.exp(-np.arange(n) / SR * 12) * (1 + 0.6 * np.sin(np.arange(n) / SR * 90))
        return y
    if ev == "rest": return breath(2.0, (200, 1400), 1.3, 0.85) * 0.6 + 0.15 * tract(voice(glide(2.0, [(0, 90), (1, 80)])) , [(350, 90, 1.0)]) * env(int(2.0 * SR), 0.5, 0.6)
def hare(ev):
    if ev == "ambient":        # tiny squeak + nose sniffs
        d = 0.22; y = tract(voice(glide(d, [(0, 1250), (0.5, 1650), (1, 1400)]), tilt=0.7) * env(int(d * SR), 0.02, 0.08), HARE_T)
        return y * 0.7
    if ev == "alert":          # hind-foot drum: two sharp thumps
        y = np.zeros(int(0.45 * SR))
        for t0, g in ((0.02, 1.0), (0.16, 0.85)): s = thump(85, 0.2, 22, 0.5); y[int(t0 * SR):int(t0 * SR) + len(s)] += g * s
        return y
    if ev == "hurt":
        d = 0.45; return tract(voice(glide(d, [(0, 1500), (0.3, 1900), (1, 800)]), tilt=0.6, vib=(40, 0.05)) * env(int(d * SR), 0.01, 0.1), HARE_T)
    if ev == "death":
        d = 0.8; return tract(voice(glide(d, [(0, 1700), (1, 400)]), tilt=0.7, vib=(36, 0.06)) * env(int(d * SR), 0.01, 0.35), HARE_T)
    if ev == "step": return 0.5 * thump(jit(240, 0.2), 0.09, 55, 0.4) + 0.3 * band(noise(int(0.09 * SR)), 1500, 5000) * np.exp(-t_(0.09) * 90)
    if ev == "eat": return clicks(np.arange(0.02, 0.5, 0.075) + rng.uniform(0, 0.015, 7), 0.6, (1800, 5500), 340)
    if ev == "rest": return breath(1.2, (800, 3200), 2.5, 0.8) * 0.4
def partridge(ev):
    if ev == "ambient":        # "chi-chi-chirrr": two chirps and a trill
        y = np.zeros(int(0.7 * SR))
        for t0, f in ((0.0, 2700), (0.16, 3000)):
            d = 0.11; c = tract(voice(glide(d, [(0, f), (0.5, f * 1.25), (1, f * 0.9)]), harm=5, tilt=1.0) * env(int(d * SR), 0.01, 0.04), BIRD_T)
            y[int(t0 * SR):int(t0 * SR) + len(c)] += c
        d = 0.3; tr = voice(glide(d, [(0, 2500), (1, 2200)]), harm=4) * (0.55 + 0.45 * np.sin(2 * np.pi * 34 * t_(d))); tr = tract(tr * env(int(d * SR), 0.02, 0.1), BIRD_T)
        y[int(0.34 * SR):int(0.34 * SR) + len(tr)] += tr; return y
    if ev == "alert":          # fast, rasping cackle
        y = np.zeros(int(0.8 * SR))
        for i in range(7):
            d = 0.07; c = tract(voice(glide(d, [(0, 1900), (1, 1500)]), harm=8, tilt=0.8) * env(int(d * SR), 0.005, 0.03), [(1800, 500, 1.0), (3400, 700, 0.6)]) + 0.2 * band(noise(int(d * SR)), 2500, 6000)
            y[int((0.02 + i * 0.095) * SR):int((0.02 + i * 0.095) * SR) + len(c)] += c * (1 - i * 0.07)
        return y
    if ev == "hurt": d = 0.3; return tract(voice(glide(d, [(0, 2400), (1, 1500)]), harm=6, vib=(45, 0.05)) * env(int(d * SR), 0.005, 0.1), BIRD_T)
    if ev == "death": d = 0.7; return tract(voice(glide(d, [(0, 2300), (1, 700)]), harm=6, vib=(30, 0.05)) * env(int(d * SR), 0.01, 0.3), BIRD_T)
    if ev == "step": return 0.35 * band(noise(int(0.05 * SR)), 2000, 6500) * np.exp(-t_(0.05) * 160) + 0.2 * thump(300, 0.05, 90, 0)
    if ev == "eat": return clicks([0.02, 0.17, 0.26, 0.42], 0.6, (2500, 7000), 420)
    if ev == "rest": d = 1.2; return tract(voice(glide(d, [(0, 420), (1, 380)]), harm=6, tilt=1.4, vib=(9, 0.02)) * env(int(d * SR), 0.3, 0.5), [(500, 120, 1.0), (1300, 250, 0.3)]) * 0.5
def fox(ev):
    if ev == "ambient":        # high yip, rising then breaking
        d = 0.28; return tract(voice(glide(d, [(0, 650), (0.25, 980), (1, 560)]), tilt=0.9) * env(int(d * SR), 0.01, 0.1), FOX_T) + 0.12 * band(noise(int(d * SR)), 1200, 5000) * env(int(d * SR), 0.01, 0.1)
    if ev == "alert":          # two sharp barks
        y = np.zeros(int(0.6 * SR))
        for t0 in (0.0, 0.26):
            d = 0.16; c = tract(voice(glide(d, [(0, 820), (0.2, 980), (1, 600)]), tilt=0.7) * env(int(d * SR), 0.004, 0.05), FOX_T) + 0.35 * band(noise(int(d * SR)), 900, 4500) * np.exp(-t_(d) * 14)
            y[int(t0 * SR):int(t0 * SR) + len(c)] += c
        return y
    if ev == "hurt":
        d = 0.4; return tract(voice(glide(d, [(0, 900), (0.3, 1500), (1, 650)]), tilt=0.8, vib=(30, 0.05)) * env(int(d * SR), 0.01, 0.12), FOX_T)
    if ev == "death":
        d = 1.0; return tract(voice(glide(d, [(0, 1100), (0.4, 800), (1, 260)]), tilt=0.9, vib=(18, 0.05)) * env(int(d * SR), 0.02, 0.4), FOX_T)
    if ev == "step": return 0.35 * band(noise(int(0.11 * SR)), 400, 2200) * np.exp(-t_(0.11) * 55) + 0.5 * thump(jit(200, 0.2), 0.11, 45, 0.1)
    if ev == "eat":            # tearing + crunch
        d = 0.7; y = np.zeros(int(d * SR))
        for t0 in (0.02, 0.22, 0.4):
            n = int(0.15 * SR); y[int(t0 * SR):int(t0 * SR) + n] += band(noise(n), 800, 5000) * np.exp(-np.arange(n) / SR * 20) * (0.6 + 0.4 * np.sin(np.arange(n) / SR * 140))
        return y + 0.6 * clicks([0.12, 0.34, 0.5], d, (300, 1800), 180)
    if ev == "rest": return breath(1.6, (250, 1600), 1.6, 0.9) * 0.5 + 0.12 * tract(voice(glide(1.6, [(0, 110), (1, 95)])), [(300, 80, 1.0)]) * env(int(1.6 * SR), 0.4, 0.5)
    if ev == "attack":         # rough snarl with a snap
        d = 0.55; v = voice(glide(d, [(0, 190), (1, 150)]), harm=30, tilt=0.8, jitter=0.03) * (0.6 + 0.4 * np.sign(np.sin(2 * np.pi * 52 * t_(d))))
        y = tract(v * env(int(d * SR), 0.03, 0.15), [(500, 120, 1.0), (1400, 250, 0.7)]) + 0.2 * band(noise(int(d * SR)), 1500, 5500)
        y[int(0.4 * SR):int(0.4 * SR) + 600] += 0.8 * band(noise(600), 1000, 6000) * np.exp(-np.arange(600) / 120.0); return y
def dragon(ev):
    sub = 0.5
    if ev == "ambient":        # deep, slow rumble like a purr that wanders
        d = 1.6; f0 = glide(d, [(0, 62), (0.5, 74), (1, 58)]); return tract(voice(f0, harm=40, tilt=0.9, jitter=0.02, vib=(6, 0.05), subharm=sub) * (0.7 + 0.3 * np.sin(2 * np.pi * 7 * t_(d))) * env(int(d * SR), 0.2, 0.5), DRAG_T)
    if ev == "alert":          # warning roar
        d = 1.3; f0 = glide(d, [(0, 70), (0.25, 130), (1, 55)]); v = voice(f0, harm=40, tilt=0.7, jitter=0.03, subharm=sub)
        return tract(v * env(int(d * SR), 0.05, 0.4), DRAG_T) + 0.35 * band(noise(int(d * SR)), 300, 2800) * env(int(d * SR), 0.05, 0.4)
    if ev == "hurt": d = 0.7; return tract(voice(glide(d, [(0, 140), (0.2, 200), (1, 80)]), harm=35, tilt=0.7, jitter=0.03, subharm=sub) * env(int(d * SR), 0.01, 0.25), DRAG_T)
    if ev == "death": d = 2.4; return tract(voice(glide(d, [(0, 110), (0.2, 125), (1, 38)]), harm=40, tilt=0.8, jitter=0.03, vib=(5, 0.06), subharm=sub) * env(int(d * SR), 0.05, 1.0), DRAG_T) + 0.2 * breath(d, (100, 900), 2, 0.9)
    if ev == "step": return 1.0 * thump(jit(52, 0.1), 0.45, 9, 0.15) + 0.4 * band(noise(int(0.45 * SR)), 80, 700) * np.exp(-t_(0.45) * 11) + 0.25 * clicks([0.0], 0.45, (500, 2500), 70)
    if ev == "eat":            # heavy chewing
        d = 1.0; y = np.zeros(int(d * SR))
        for t0 in (0.05, 0.4, 0.72):
            n = int(0.26 * SR); y[int(t0 * SR):int(t0 * SR) + n] += band(noise(n), 150, 2200) * np.exp(-np.arange(n) / SR * 9) * (0.7 + 0.3 * np.sin(np.arange(n) / SR * 60))
        return y + low(clicks([0.05, 0.4, 0.72], d, (200, 900), 60), 1200)
    if ev == "rest": d = 2.6; return breath(d, (60, 500), 1.0, 0.9) * 0.9 + 0.25 * tract(voice(glide(d, [(0, 46), (0.5, 52), (1, 44)]), harm=20, subharm=0.6), DRAG_T) * env(int(d * SR), 0.6, 0.8)
    if ev == "attack":         # roar + bite impact
        d = 1.0; v = voice(glide(d, [(0, 90), (0.2, 150), (1, 70)]), harm=40, tilt=0.65, jitter=0.03, subharm=sub)
        y = tract(v * env(int(d * SR), 0.02, 0.3), DRAG_T) + 0.4 * band(noise(int(d * SR)), 250, 3200) * env(int(d * SR), 0.02, 0.3)
        i = int(0.25 * SR); s = thump(60, 0.3, 14, 0.5); y[i:i + len(s)] += 1.2 * s; return y
def water_dragon(ev):
    """Same family as the land dragon, a fifth higher (resampled: shorter and shriller), with a wet, bubbling layer on the calm sounds and a splash for the step."""
    if ev == "step":
        d = 0.5; sp_ = band(noise(int(d * SR)), 300, 3500) * np.exp(-t_(d) * 9) * 0.8
        return sp_ + 0.5 * thump(jit(70, 0.1), d, 14, 0.2)
    x = dragon(ev); n = int(len(x) / 1.33); y = np.interp(np.linspace(0, len(x) - 1, n), np.arange(len(x)), x)
    if ev in ("ambient", "rest", "eat"):
        b = band(noise(n), 400, 2500) * (0.5 + 0.5 * np.sin(2 * np.pi * 9 * np.arange(n) / SR + 1.0)) ** 3 * 0.35
        y = y + b * env(n, 0.1, 0.4)
    return y
def _resample(x, f):
    n = max(8, int(len(x) / f)); return np.interp(np.linspace(0, len(x) - 1, n), np.arange(len(x)), x)
def diana_black(ev):
    """Deep, slow and proud: the land dragon voice a fourth lower."""
    return _resample(dragon(ev), 0.84)
def diana_scarlet(ev):
    """Sharper and shorter than the black one: temperamental."""
    x = _resample(dragon(ev), 1.12); return x * 1.0
def diana_desert(ev):
    """Dry and raspy: the land dragon voice with a layer of hissing air."""
    x = _resample(dragon(ev), 0.98); return x + band(noise(len(x)), 2500, 7000) * 0.12 * env(len(x), 0.05, 0.3)
def frog(ev):
    def croak(d, f=95, car=720, bursts=1):
        n = int(d * SR); p = np.zeros(n)
        for b in range(bursts):
            s0 = int(b * d / bursts * SR); m = int(d / bursts * 0.8 * SR)
            pulse = (np.sin(2 * np.pi * f * np.arange(m) / SR) > 0.35).astype(float) * np.sin(np.pi * np.arange(m) / m)
            p[s0:s0 + m] += pulse
        return tract(low(p, 3500) * env(n, 0.01, 0.05), [(car, 110, 1.0), (car * 2.2, 250, 0.4)])
    if ev == "ambient":        # croak plus a faint glassy twinkle (the glint)
        y = croak(0.5, 85, 650, 2); t = t_(0.5)
        tw = sum(np.sin(2 * np.pi * f * t) * np.exp(-(t - t0) * 9) * (t >= t0) for f, t0 in ((3520, 0.05), (4698, 0.17), (5274, 0.31))) * 0.07
        return y + tw
    if ev == "alert": return croak(0.3, 140, 900, 4)
    if ev == "hurt": d = 0.25; return tract(voice(glide(d, [(0, 1100), (1, 1600)]), harm=8, tilt=0.8) * env(int(d * SR), 0.005, 0.08), FROG_T) * 0.7
    if ev == "death": d = 0.6; return tract(voice(glide(d, [(0, 1000), (1, 300)]), harm=8, tilt=0.8, vib=(30, 0.05)) * env(int(d * SR), 0.01, 0.25), FROG_T) * 0.7
    if ev == "step": n = int(0.07 * SR); return 0.5 * band(noise(n), 300, 1600) * np.exp(-t_(0.07) * 70) * (1 + np.sin(np.arange(n) / SR * 600) * 0.4)
    if ev == "eat":            # tongue snap + gulp
        y = np.zeros(int(0.45 * SR)); n = int(0.025 * SR); y[:n] += high(noise(n), 1500) * np.exp(-np.arange(n) / SR * 200)
        g = thump(260, 0.12, 30, 0) * (1 + 0.5 * np.sin(2 * np.pi * 14 * t_(0.12))); y[int(0.2 * SR):int(0.2 * SR) + len(g)] += g; return y
    if ev == "rest": return croak(0.9, 55, 520, 1) * 0.35

SPECIES = {"forest_deer": deer, "moss_hare": hare, "striped_partridge": partridge, "ash_fox": fox, "land_dragon": dragon, "water_dragon": water_dragon, "diana_black": diana_black, "diana_scarlet": diana_scarlet, "diana_desert": diana_desert, "glint_frog": frog}
EVENTS = ["ambient", "hurt", "death", "alert", "step", "eat", "rest", "attack"]
VARIANTS = {"ambient": 3, "hurt": 2, "death": 1, "alert": 2, "step": 3, "eat": 2, "rest": 2, "attack": 2}
GAIN = {"diana_black": 0.95, "diana_scarlet": 0.95, "diana_desert": 0.95, "water_dragon": 0.9, "land_dragon": 0.95, "forest_deer": 0.8, "ash_fox": 0.8, "moss_hare": 0.6, "striped_partridge": 0.65, "glint_frog": 0.7}
ATTN = {"diana_black": 32, "diana_scarlet": 32, "diana_desert": 32, "water_dragon": 28, "land_dragon": 32, "forest_deer": 16, "ash_fox": 16, "moss_hare": 10, "striped_partridge": 12, "glint_frog": 12}
SUB = {"ambient": "se oye a", "hurt": "se queja", "death": "muere", "alert": "se pone alerta", "step": "camina", "eat": "se alimenta", "rest": "descansa", "attack": "ataca"}

def write_ogg(x, path):
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f: tmp = f.name
    wavfile.write(tmp, SR, (np.clip(x, -1, 1) * 32767).astype(np.int16))
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp, "-c:a", "libvorbis", "-q:a", "4", path], check=True); os.remove(tmp)

ONLY = set(sys.argv[1:])        # e.g. `gen_fauna_sounds.py water_dragon`; no arguments = every species

def main():
    os.makedirs(OUT, exist_ok=True); block = {}
    for sp, fn in SPECIES.items():
        for ev in EVENTS:
            if ev == "attack" and sp not in ("ash_fox", "land_dragon", "water_dragon", "diana_black", "diana_scarlet", "diana_desert"): continue
            names = []
            for v in range(1, VARIANTS[ev] + 1):
                name = f"{sp}_{ev}_{v}"; names.append(name)
                if ONLY and sp not in ONLY: continue                     # keep the existing files byte for byte; only the listed species are synthesised
                write_ogg(fin(fn(ev), GAIN[sp]), f"{OUT}/{name}.ogg")
            vol = 0.5 if ev == "step" else 1.0
            block[f"fauna.{sp}.{ev}"] = {"subtitle": f"subtitles.mzcheckpoint.fauna.{sp}.{ev}",
                "sounds": [{"name": f"mzcheckpoint:fauna/{n}", "stream": False, "attenuation_distance": ATTN[sp], "volume": vol} for n in names]}
    import re
    s = open(SJ, encoding="utf-8").read().rstrip()
    first = s.find('\n  "fauna.')
    fauna = ",\n".join("  " + (json.dumps(k) + ": " + json.dumps(v, indent=2, ensure_ascii=False)).replace("\n", "\n  ") for k, v in block.items())     # same layout as the committed file
    if first < 0:                                                  # first time: append at the end
        body = s[:s.rfind("}")].rstrip() + ",\n" + fauna + "\n}\n"
    else:                                                          # idempotent: replace only the contiguous fauna.* entries, keep whatever follows them
        m = re.search(r'\n  "(?!fauna\.)[^"]+": ', s[first + 1:])
        rest = s[first + 1 + m.start():] if m else "\n}"
        body = s[:first].rstrip() + "\n" + fauna + ("," if m else "") + rest.rstrip() + "\n"
    json.loads(body)
    open(SJ, "w", encoding="utf-8").write(body)
    # Spanish/English subtitles are written by hand in the lang files (see CAMBIOS.md); this prints the keys needed.
    print(len(block), "eventos;", sum(len(v["sounds"]) for v in block.values()), "archivos")

if __name__ == "__main__": main()
