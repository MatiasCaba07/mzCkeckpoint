"""Second batch (movement, communication, distance): built on the same engine as mabeast_synth.py. Does not touch the first batch."""
import numpy as np
import mabeast_synth as S
from mabeast_synth import SR, T, env, bandpass, lowpass, highpass, noise, place, thud, finish, voice, formant, vowel, curve, wander


# ------------------------------------------------------------------------------------------ Wolgarm movement
def wolgarm_step(seed, run=False):
    rng = np.random.default_rng(seed)
    d = 0.2 if run else 0.16
    pad = lowpass(noise(len(T(d)), rng), 700 if run else 450) * env(d, [(0, 0), (0.006, 1), (0.07 if run else 0.06, 0.25), (d, 0)], 0.004)
    claw = highpass(noise(len(T(d)), rng), 2800) * np.exp(-T(d) / (0.012 if run else 0.007)) * (0.55 if run else 0.25)
    body = thud(d, 105 if run else 85, 55, 0.045, rng, 0.0) * (0.8 if run else 0.5)
    return finish(pad * 0.9 + claw + body, rms_db=-26 if run else -30)


def wolgarm_brush(seed):
    rng = np.random.default_rng(seed)
    d = 0.32 + 0.08 * rng.random()
    x = bandpass(noise(len(T(d)), rng), 1800, 7500)
    bumps = np.abs(wander(len(x), 26, rng)) ** 1.5
    return finish(x * bumps * env(d, [(0, 0), (0.05, 1), (d * 0.6, 0.7), (d, 0)], 0.03), rms_db=-30)


def wolgarm_alert(seed):
    rng = np.random.default_rng(seed)
    d = 0.62 + 0.1 * rng.random()
    f = curve(d, [(0, 82), (0.1, 118 * rng.uniform(.95, 1.1)), (0.3, 100), (d, 72)], 0.02)
    v = voice(f, rng, 0.95, 0.04, fry=0.6, fry_rate=rng.uniform(32, 44), sub=0.3, drive=0.8)
    y = formant(v, vowel(d, (650, 1150, 2500), (520, 1000, 2400)), [120, 160, 220], [1, .8, .4])
    e = env(d, [(0, 0), (0.03, 1), (0.25, 0.85), (d, 0)], 0.015)
    bite = bandpass(noise(len(y), rng), 900, 5000) * env(d, [(0, 0), (0.01, 1), (0.1, 0.1), (d, 0)], 0.005) * 0.35
    return finish(y * e + bite, rms_db=-18)


def far(x, rng, level_db=-9.0):
    """Distance colouring for a howl heard from far away: dark, softened, with a long thin echo (not a quieter copy)."""
    y = lowpass(x.astype(float), 1100, 2)
    out = np.zeros(len(y) + int(1.6 * SR))
    for dl, g in ((0.0, 1.0), (0.42, 0.42), (0.9, 0.2), (1.45, 0.08)):
        s = int(dl * SR); out[s:s + len(y)] += lowpass(y, 900 - 150 * dl) * g
    out *= 10 ** (level_db / 20)
    return finish(out, rms_db=-27 + level_db / 3)


# ------------------------------------------------------------------------------------------ Rat movement / calls
def rat_flap_fast(seed):
    rng = np.random.default_rng(seed)
    n, gap = 5, 0.055
    d = gap * n + 0.1
    x = np.zeros(len(T(d)))
    for i in range(n):
        ln = 0.05
        memb = bandpass(noise(len(T(ln)), rng), 220, 2400) * env(ln, [(0, 0), (0.012, 1), (ln, 0)], 0.004)
        flut = highpass(noise(len(T(ln)), rng), 2800) * env(ln, [(0, 0), (0.008, 1), (ln, 0)], 0.003) * 0.3
        x = place(x, (memb + flut) * (0.8 + 0.2 * rng.random()), i * gap * rng.uniform(.92, 1.08))
    return finish(x, rms_db=-25)


def _note(rng, d, f0, f1, depth=1.0):
    return S._fm(d, [(0, f0), (d * 0.5, (f0 + f1) / 2 * 1.04), (d, f1)], rng, fm_rate=38, fm_depth=depth, h2=0.25, h3=0.05, rough=0.12, noiseamt=0.01) * \
        env(d, [(0, 0), (0.012, 1), (d * 0.7, 0.8), (d, 0)], 0.005)


def rat_call(seed, kind="call"):
    """call: 'pi-pip' going up; reply: 'pip-pi' coming down and a little lower in pitch."""
    rng = np.random.default_rng(seed)
    base = rng.uniform(2500, 3000) if kind == "call" else rng.uniform(2100, 2600)
    notes = [(0.1, base, base * 1.28), (0.08, base * 1.35, base * 1.5)] if kind == "call" else [(0.08, base * 1.45, base * 1.3), (0.11, base * 1.2, base * 0.95)]
    x = np.zeros(len(T(0.36)))
    at = 0.0
    for dur, a, b in notes:
        x = place(x, _note(rng, dur, a, b), at); at += dur + 0.05
    return finish(x, rms_db=-24)


# ------------------------------------------------------------------------------------------ Wagpig movement / alert
def pig_step(seed, run=False):
    rng = np.random.default_rng(seed)
    d = 0.34 if run else 0.3
    t = thud(d, 82 if run else 70, 36, 0.085 if run else 0.07, rng, 0.0) * (1.0 if run else 0.85)
    crunch = bandpass(noise(len(t), rng), 250, 1800) * env(d, [(0, 0), (0.004, 1), (0.07, 0.2), (d, 0)], 0.003) * (0.55 if run else 0.4)
    crack = bandpass(noise(len(t), rng), 900, 4200) * np.exp(-T(d) / 0.016) * (0.35 if run else 0.18)
    return finish(t + crunch + crack, rms_db=-21 if run else -24)


def pig_alert(seed):
    rng = np.random.default_rng(seed)
    d = 0.8
    x = np.zeros(len(T(d)))
    x = place(x, S.pig_snort(seed + 4, 0.3), 0.0)
    f = curve(0.45, [(0, 66), (0.15, 82), (0.45, 54)])
    g = formant(voice(f, rng, 1.1, 0.05, fry=0.55, fry_rate=24, sub=0.4, drive=0.5), vowel(0.45, (380, 800, 2050), (330, 700, 1950)), [100, 140, 200], [1, .7, .3])
    g = g * env(0.45, [(0, 0), (0.05, 1), (0.25, .8), (0.45, 0)], 0.02)
    x = place(x, g * 0.9, 0.28)
    return finish(x, rms_db=-19)
