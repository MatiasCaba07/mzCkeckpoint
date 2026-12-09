"""Original sound synthesis for the Mabeasts (no samples, no vanilla audio): a small vocal-tract / creature voice engine.
source (glottal harmonics + jitter + vocal fry + sub-harmonics) -> time-varying formant filters -> breath/noise layers -> envelope."""
import numpy as np
from scipy import signal

SR = 44100


def T(d): return np.arange(int(round(d * SR))) / SR


def curve(d, pts, smooth=0.012):
    """Piecewise-linear (time_s, value) -> per-sample array, lightly smoothed."""
    t = T(d)
    xs, ys = zip(*pts)
    y = np.interp(t, xs, ys)
    k = max(1, int(smooth * SR))
    if k > 1:
        w = np.hanning(k * 2 + 1); w /= w.sum()
        y = np.convolve(np.pad(y, (k, k), mode="edge"), w, mode="valid")
    return y


def wander(n, rate, rng):
    """Slow random walk, ~zero mean, unit-ish scale (used for jitter, drift)."""
    m = max(4, int(n / SR * rate) + 3)
    pts = rng.standard_normal(m)
    x = np.interp(np.linspace(0, m - 1, n), np.arange(m), pts)
    return x / (np.abs(x).max() + 1e-9)


def noise(n, rng): return rng.standard_normal(n)


def bandpass(x, lo, hi, order=2):
    sos = signal.butter(order, [lo, min(hi, SR * 0.45)], btype="band", fs=SR, output="sos")
    return signal.sosfilt(sos, x)


def lowpass(x, fc, order=2): return signal.sosfilt(signal.butter(order, fc, btype="low", fs=SR, output="sos"), x)
def highpass(x, fc, order=2): return signal.sosfilt(signal.butter(order, fc, btype="high", fs=SR, output="sos"), x)


def voice(f0, rng, tilt=1.2, jitter=0.01, vib_rate=5.5, vib_depth=0.0, fry=0.0, fry_rate=30.0, sub=0.0, drive=0.0):
    """Harmonic source. f0: per-sample Hz. fry: 0..1 irregular amplitude gating (vocal fry / growl roughness).
    sub: level of a half-frequency component (period doubling, 'dark' growl). drive: harmonic saturation."""
    n = len(f0); t = np.arange(n) / SR
    f = f0 * (1 + wander(n, 14, rng) * jitter + np.sin(2 * np.pi * vib_rate * t + rng.uniform(0, 6.28)) * vib_depth)
    ph = 2 * np.pi * np.cumsum(f) / SR
    K = int(max(3, min(70, SR * 0.45 / max(f.max(), 1.0))))
    x = np.zeros(n)
    for k in range(1, K + 1):
        a = k ** -tilt * (1.0 + 0.25 * np.sin(k * 1.7 + 0.3))          # slight irregularity so it is not a perfect saw
        x += a * np.sin(k * ph) * (k * f < SR * 0.45)
    if sub > 0:
        x += sub * (np.sin(ph / 2) + 0.5 * np.sin(1.5 * ph) * 0.6)
    x /= np.abs(x).max() + 1e-9
    if drive > 0: x = np.tanh(x * (1 + 4 * drive)) / np.tanh(1 + 4 * drive)
    if fry > 0:
        rate = fry_rate * (1 + wander(n, 9, rng) * 0.35)
        g = 0.5 + 0.5 * np.cos(2 * np.pi * np.cumsum(rate) / SR)
        x *= 1 - fry * (1 - g ** 0.6)
    return x


def formant(x, F, B, G, block=256):
    """Parallel 2-pole resonators with per-block (time-varying) centre frequencies. F: list of per-sample Hz arrays."""
    n = len(x); y = np.zeros(n)
    zis = [np.zeros(2) for _ in F]
    for s in range(0, n, block):
        e = min(n, s + block); m = (s + e) // 2
        for i in range(len(F)):
            fc = float(np.clip(F[i][m], 60, SR * 0.45)); bw = float(B[i] if np.isscalar(B[i]) else B[i][m])
            r = np.exp(-np.pi * bw / SR)
            a = [1, -2 * r * np.cos(2 * np.pi * fc / SR), r * r]
            b = [1 - r]
            seg, zis[i] = signal.lfilter(b, a, x[s:e], zi=zis[i])
            y[s:e] += G[i] * seg
    return y


def vowel(d, a, b, mid=None):
    """Formant paths between vowel targets (F1,F2,F3). mid optional third target at the middle."""
    pts = [[(0, a[i]), (d, b[i])] for i in range(3)] if mid is None else [[(0, a[i]), (d * 0.5, mid[i]), (d, b[i])] for i in range(3)]
    return [curve(d, p, 0.03) for p in pts]


def env(d, pts, smooth=0.006): return np.clip(curve(d, pts, smooth), 0, None)


def finish(x, peak=0.85, rms_db=None, hp=40, fade=0.004):
    x = highpass(x, hp, 2)
    n = len(x); f = int(fade * SR)
    x[:f] *= np.linspace(0, 1, f); x[-f:] *= np.linspace(1, 0, f)
    x = np.tanh(1.3 * x / (np.abs(x).max() + 1e-9)) / np.tanh(1.3)
    if rms_db is not None:
        r = np.sqrt(np.mean(x ** 2)) + 1e-9
        x = x * (10 ** (rms_db / 20) / r)
    pk = np.abs(x).max()
    if pk > peak: x = x * (peak / pk)
    return x.astype(np.float32)


# ----------------------------------------------------------------------------------------------- shared pieces

def breath(d, rng, lo, hi, inhale=0.3, exhale_peak=0.4, level=1.0, rattle=0.0, rattle_rate=16.0):
    n = len(T(d)); x = bandpass(noise(n, rng), lo, hi)
    exhale_peak = min(max(exhale_peak, inhale + 0.09), d * 0.6)          # keep the breakpoints in order (no hard onset)
    e = env(d, [(0, 0), (inhale * 0.6, 0.45), (inhale, 0.0), (inhale + 0.04, 0.0), (exhale_peak, 1.0), (d * 0.85, 0.35), (d, 0)], 0.02)
    if rattle > 0:
        g = 0.5 + 0.5 * np.cos(2 * np.pi * np.cumsum(rattle_rate * (1 + wander(n, 8, rng) * 0.4)) / SR)
        x *= 1 - rattle * (1 - g)
    return x * e * level


def thud(d, f_hi, f_lo, decay, rng, click=0.5):
    t = T(d)
    f = f_lo + (f_hi - f_lo) * np.exp(-t / (decay * 0.35))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / decay)
    c = lowpass(noise(len(t), rng), 900) * np.exp(-t / 0.012) * click
    return x + c


def place(base, part, at):
    s = int(at * SR); e = min(len(base), s + len(part))
    if s < len(base): base[s:e] += part[: e - s]
    return base


# ----------------------------------------------------------------------------------------------- WOLGARM (large dark predator)

def wolgarm_growl(seed, d=1.5, f0=(78, 66), fry=0.55, level_noise=0.25):
    rng = np.random.default_rng(seed)
    f = curve(d, [(0, f0[0] * 0.9), (0.15, f0[0]), (d * 0.6, f0[0] * 0.95 + (f0[1] - f0[0]) * 0.4), (d, f0[1])]) * (1 + 0.03 * wander(len(T(d)), 5, rng))
    src = voice(f, rng, tilt=1.05, jitter=0.03, fry=fry, fry_rate=rng.uniform(26, 38), sub=0.35, drive=0.5)
    F = vowel(d, (480, 1050, 2350), (680, 1000, 2500), mid=(560, 900, 2300))
    y = formant(src, F, [90, 120, 180], [1.0, 0.7, 0.35])
    asp = formant(noise(len(y), rng), F, [160, 220, 300], [1, 0.8, 0.5]) * level_noise
    e = env(d, [(0, 0), (0.12, 0.8), (0.4, 1.0), (d * 0.75, 0.85), (d, 0)], 0.03)
    dread = np.sin(2 * np.pi * np.cumsum(np.full(len(y), 47.0) * (1 + 0.01 * wander(len(y), 3, rng))) / SR) * 0.12 * (0.7 + 0.3 * np.sin(2 * np.pi * 5.5 * T(d)))
    return finish((y + asp) * e + dread * e, rms_db=-19)


def wolgarm_breath(seed, kind=0):
    rng = np.random.default_rng(seed)
    if kind == 0:   # exhale with a soft growl underneath
        d = 1.25
        b = breath(d, rng, 250, 2200, 0.28, 0.45, 0.9, rattle=0.35, rattle_rate=22)
        f = curve(d, [(0, 70), (d * 0.5, 74), (d, 62)])
        g = formant(voice(f, rng, 1.0, 0.03, fry=0.7, fry_rate=24, sub=0.3), vowel(d, (500, 1000, 2400), (620, 950, 2400)), [90, 120, 180], [1, .6, .3])
        g *= env(d, [(0, 0), (0.4, 0.0), (0.6, 0.6), (d * 0.8, 0.4), (d, 0)], 0.05)
        x = b * 0.9 + g * 0.55
    elif kind == 1:  # two short snuffs and a rumble
        d = 1.05
        x = np.zeros(len(T(d)))
        for at, ln, lv in ((0.0, 0.3, 0.8), (0.38, 0.4, 1.0)):
            x = place(x, breath(ln, rng, 400, 3000, 0.1, 0.12, lv, rattle=0.3, rattle_rate=30), at)
        rum = lowpass(noise(len(x), rng), 160) * env(d, [(0, 0), (0.35, .5), (d, 0)], 0.1)
        x += rum * 1.2
    else:            # throaty whimper-growl, short
        d = 0.85
        f = curve(d, [(0, 150), (0.25, 210), (0.6, 140), (d, 95)])
        v = voice(f, rng, 1.3, 0.025, fry=0.35, fry_rate=34, sub=0.2)
        y = formant(v, vowel(d, (520, 1500, 2600), (600, 1000, 2500)), [100, 130, 200], [1, .6, .3])
        x = y * env(d, [(0, 0), (0.1, 0.7), (0.45, 1), (d, 0)], 0.04) + breath(d, rng, 500, 3500, 0.05, 0.1, 0.35)
    return finish(x, rms_db=-24)


def wolgarm_howl(seed, d=2.4, base=210, peak=1.55):
    rng = np.random.default_rng(seed)
    wob = rng.uniform(-0.02, 0.02)
    f = curve(d, [(0, base * 0.8), (0.32, base * 1.0), (d * 0.42, base * peak), (d * 0.62, base * peak * (0.96 + wob)),
                  (d * 0.85, base * 1.1), (d * 0.93, base * 1.04), (d, base * 0.82)], 0.05)
    vib = 0.006 + 0.014 * np.clip((T(d) - 0.7) / 0.9, 0, 1)
    src = np.zeros(len(f))
    for det, lv, sub in ((1.0, 1.0, 0.0), (2 ** (9 / 1200), 0.55, 0.0), (0.5, 0.14, 0.0)):
        src += lv * voice(f * det, rng, tilt=1.55, jitter=0.006, vib_rate=5.3 + rng.uniform(-.3, .3), vib_depth=vib, sub=sub)
    F = vowel(d, (330, 800, 2400), (360, 820, 2450), mid=(680, 1100, 2600))
    y = formant(src, F, [70, 90, 140], [1.0, 0.55, 0.22])
    e = env(d, [(0, 0), (0.35, 0.75), (d * 0.45, 1.0), (d * 0.8, 0.9), (d * 0.95, 0.35), (d, 0)], 0.06)
    asp = formant(noise(len(y), rng), F, [200, 260, 320], [1, .7, .4]) * 0.09 * e
    end_break = (T(d) > d * 0.9) * lowpass(noise(len(y), rng), 900) * 0.15
    tail = lowpass(noise(len(y), rng), 700) * env(d, [(0, 0), (d * 0.9, 0), (d, 0.35)], 0.05) * 0.0
    return finish(y * e + asp + end_break * e, rms_db=-20)


def wolgarm_attack(seed):
    rng = np.random.default_rng(seed)
    d = 0.42
    f = curve(d, [(0, 175 * rng.uniform(.9, 1.1)), (0.08, 135), (d, 78)])
    v = voice(f, rng, 0.95, 0.04, fry=0.35, fry_rate=45, sub=0.25, drive=0.8)
    y = formant(v, vowel(d, (780, 1200, 2700), (620, 1050, 2500)), [140, 170, 230], [1, .8, .45])
    e = env(d, [(0, 0), (0.008, 1.0), (0.12, 0.7), (d, 0)], 0.004)
    burst = bandpass(noise(len(y), rng), 1200, 6000) * env(d, [(0, 0), (0.004, 1), (0.05, 0.25), (d * 0.8, 0.08), (d, 0)], 0.003)
    click = highpass(noise(len(y), rng), 3500) * np.exp(-T(d) / 0.006) * 0.5
    return finish(y * e + burst * 0.55 + click, rms_db=-17)


def wolgarm_hurt(seed):
    rng = np.random.default_rng(seed)
    d = 0.4; k = rng.uniform(0.92, 1.15)
    f = curve(d, [(0, 420 * k), (0.07, 880 * k), (0.2, 700 * k), (d, 330 * k)], 0.015)
    v = voice(f, rng, 1.2, 0.02, vib_rate=14, vib_depth=0.015, fry=0.25, fry_rate=60)
    y = formant(v, vowel(d, (520, 1900, 3000), (700, 1650, 2800)), [90, 140, 220], [1, .8, .4])
    e = env(d, [(0, 0), (0.01, 1), (0.2, 0.75), (d, 0)], 0.01)
    return finish(y * e + bandpass(noise(len(y), rng), 900, 5000) * e * 0.08, rms_db=-19)


def wolgarm_death(seed, d=1.7):
    rng = np.random.default_rng(seed)
    f = curve(d, [(0, 300), (0.18, 340), (0.6, 190), (1.1, 105), (d, 58)], 0.03)
    v = voice(f, rng, 1.2, 0.01 + 0.0, fry=0.15, fry_rate=34, sub=0.1)
    # voice breaks up as it fades
    brk = np.clip((T(d) - 0.6) / 0.9, 0, 1)
    v = v * (1 - 0.6 * brk * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 21 * T(d) + 3 * wander(len(f), 7, rng)))))
    y = formant(v, vowel(d, (700, 1300, 2600), (380, 900, 2300)), [90, 130, 200], [1, .7, .35])
    e = env(d, [(0, 0), (0.05, 1), (0.5, 0.85), (1.15, 0.45), (d, 0)], 0.04)
    last = breath(0.7, rng, 250, 1800, 0.05, 0.1, 0.7, rattle=0.5, rattle_rate=17)
    x = y * e; x = place(np.concatenate([x, np.zeros(int(0.45 * SR))]), last, 1.15)
    return finish(x, rms_db=-20)


# ----------------------------------------------------------------------------------------------- BLACK-WINGED RAT (small, flying, odd)

def _fm(d, fpts, rng, fm_rate=0.0, fm_depth=0.0, h2=0.35, h3=0.08, rough=0.0, noiseamt=0.02):
    f = curve(d, fpts, 0.006)
    t = T(d)
    ph = 2 * np.pi * np.cumsum(f) / SR + (fm_depth * np.sin(2 * np.pi * fm_rate * t) if fm_rate else 0)
    x = np.sin(ph) + h2 * np.sin(2 * ph + 0.7) + h3 * np.sin(3 * ph)
    if rough: x *= 1 + rough * np.sin(2 * np.pi * rng.uniform(70, 110) * t)
    return x + noise(len(x), rng) * noiseamt


def rat_squeak(seed, d=0.14, f0=3300):
    rng = np.random.default_rng(seed)
    x = _fm(d, [(0, f0 * .8), (d * .3, f0 * 1.25), (d, f0 * .95)], rng, fm_rate=48, fm_depth=1.6, rough=0.25)
    return finish(x * env(d, [(0, 0), (0.01, 1), (d * .6, .7), (d, 0)], 0.004), rms_db=-23)


def rat_trill(seed, d=0.42):
    """Curiosity: a rising, rolling trill ('prrr-eep')."""
    rng = np.random.default_rng(seed)
    x = _fm(d, [(0, 1500), (d * 0.7, 2900), (d, 3500)], rng, fm_rate=27, fm_depth=3.4, rough=0.2, noiseamt=0.015)
    return finish(x * env(d, [(0, 0), (0.03, 0.8), (d * .75, 1), (d, 0)], 0.01), rms_db=-23)


def rat_croak(seed, d=0.34):
    """Graznido: a dry, nasal 'kraa' with pulsed throat."""
    rng = np.random.default_rng(seed)
    f = curve(d, [(0, 520 * rng.uniform(.9, 1.1)), (0.08, 560), (d, 330)])
    v = voice(f, rng, 0.85, 0.04, fry=0.8, fry_rate=rng.uniform(52, 66), drive=0.6)
    y = formant(v, vowel(d, (900, 1900, 3300), (700, 1700, 3000)), [120, 180, 260], [1, .9, .5])
    e = env(d, [(0, 0), (0.015, 1), (0.2, .7), (d, 0)], 0.006)
    return finish(y * e + bandpass(noise(len(y), rng), 1500, 6000) * e * 0.12, rms_db=-21)


def rat_alert(seed, d=0.5):
    rng = np.random.default_rng(seed)
    x = np.zeros(len(T(d)))
    for i, at in enumerate((0.0, 0.14, 0.28)):
        x = place(x, _fm(0.1, [(0, 3000 + i * 450), (0.04, 4300 + i * 450), (0.1, 3700)], rng, fm_rate=60, fm_depth=1.2, rough=0.3) *
                  env(0.1, [(0, 0), (0.006, 1), (0.1, 0)], 0.003), at)
    return finish(x, rms_db=-21)


def rat_flap(seed, n=2, gap=0.11, d=None):
    rng = np.random.default_rng(seed)
    d = d or (gap * n + 0.12)
    x = np.zeros(len(T(d)))
    for i in range(n):
        ln = 0.075
        memb = bandpass(noise(len(T(ln)), rng), 180, 1700) * env(ln, [(0, 0), (0.02, 1), (ln, 0)], 0.006)
        flut = highpass(noise(len(T(ln)), rng), 2500) * env(ln, [(0, 0), (0.012, 1), (ln, 0)], 0.004) * 0.18
        thump = thud(ln, 120, 70, 0.03, rng, 0.0) * 0.55
        x = place(x, (memb + flut + thump) * (0.85 + 0.15 * rng.random()), i * gap * rng.uniform(.93, 1.07))
    return finish(x, rms_db=-27)


def rat_takeoff(seed):
    rng = np.random.default_rng(seed)
    d = 0.7; x = np.zeros(len(T(d)))
    at = 0.0
    for i, gap in enumerate((0.13, 0.115, 0.1, 0.085, 0.07, 0.07)):
        ln = 0.085
        memb = bandpass(noise(len(T(ln)), rng), 160, 2000) * env(ln, [(0, 0), (0.02, 1), (ln, 0)], 0.006)
        flut = highpass(noise(len(T(ln)), rng), 2200) * env(ln, [(0, 0), (0.01, 1), (ln, 0)], 0.004) * 0.22
        x = place(x, (memb + flut + thud(ln, 130, 70, 0.035, rng, 0.0) * 0.6) * (0.6 + 0.08 * i), at)
        at += gap
    x = place(x, _fm(0.12, [(0, 2400), (0.12, 3900)], rng, fm_rate=55, fm_depth=1.4, rough=0.25) * env(0.12, [(0, 0), (0.01, 1), (0.12, 0)], 0.004) * 0.7, 0.08)
    return finish(x, rms_db=-24)


def rat_hurt(seed):
    rng = np.random.default_rng(seed)
    d = 0.2
    x = _fm(d, [(0, 4600), (0.03, 5200), (d, 2600)], rng, fm_rate=75, fm_depth=2.0, rough=0.4, noiseamt=0.04)
    return finish(x * env(d, [(0, 0), (0.004, 1), (d * 0.6, .7), (d, 0)], 0.004), rms_db=-20)


def rat_death(seed):
    rng = np.random.default_rng(seed)
    d = 0.7
    x = _fm(d, [(0, 4200), (0.1, 4600), (0.45, 1700), (d, 650)], rng, fm_rate=34, fm_depth=3.2, rough=0.35, noiseamt=0.03)
    x *= 1 + 0.45 * np.sin(2 * np.pi * 21 * T(d))
    x = x * env(d, [(0, 0), (0.01, 1), (0.4, .7), (d, 0)], 0.01)
    x = place(np.concatenate([x, np.zeros(int(.25 * SR))]), rat_flap(seed + 3, 2, 0.12) * 0.7, 0.45)
    return finish(x, rms_db=-21)


# ----------------------------------------------------------------------------------------------- WAGPIG (heavy, territorial)

def pig_snort(seed, d=0.36, double=False):
    rng = np.random.default_rng(seed)
    x = np.zeros(len(T(d + (0.3 if double else 0))))
    for at in ((0.0, 0.3) if double else (0.0,)):
        ln = d if not double else 0.28
        n = len(T(ln))
        F = [np.full(n, 620.0), np.full(n, 1450.0), np.full(n, 2300.0)]
        z = formant(noise(n, rng), F, [220, 320, 450], [1, 0.8, 0.35])
        z += bandpass(noise(n, rng), 250, 1100) * 0.6
        tur = 1 - 0.4 * (0.5 + 0.5 * np.cos(2 * np.pi * np.cumsum(rng.uniform(40, 58) * (1 + wander(n, 8, rng) * 0.3)) / SR))
        e = env(ln, [(0, 0), (0.02, 1), (0.1, 0.55), (ln, 0)], 0.008)
        nas = formant(voice(np.full(n, 82.0), rng, 1.2, 0.04, fry=.5, fry_rate=30), F, [120, 160, 240], [1, .5, .2]) * 0.35
        x = place(x, (z * tur + nas) * e, at)
    return finish(x, rms_db=-20)


def pig_breath(seed, d=1.7):
    rng = np.random.default_rng(seed)
    inh = bandpass(noise(len(T(0.6)), rng), 80, 650) * env(0.6, [(0, 0), (0.3, .7), (0.6, 0)], 0.05)
    exh = breath(1.0, rng, 70, 900, 0.01, 0.15, 1.0, rattle=0.5, rattle_rate=15)
    v = formant(voice(curve(1.0, [(0, 60), (1.0, 48)]), rng, 1.1, 0.04, fry=0.8, fry_rate=15, sub=0.4),
                vowel(1.0, (330, 720, 2000), (300, 650, 1900)), [100, 130, 200], [1, .6, .25]) * env(1.0, [(0, 0), (0.2, .8), (0.8, .6), (1.0, 0)], 0.05)
    x = np.zeros(len(T(d)))
    x = place(x, inh * 0.7, 0.0); x = place(x, exh * 0.9 + v * 0.6, 0.6)
    return finish(x, rms_db=-23)


def pig_grunt(seed, d=0.55):
    rng = np.random.default_rng(seed)
    f = curve(d, [(0, 72 * rng.uniform(.92, 1.1)), (0.12, 78), (d, 46)])
    v = voice(f, rng, 1.15, 0.045, fry=0.5, fry_rate=26, sub=0.4, drive=0.5)
    y = formant(v, vowel(d, (350, 760, 2050), (310, 680, 1950)), [100, 130, 190], [1, .7, .3])
    e = env(d, [(0, 0), (0.05, 1), (0.3, .8), (d, 0)], 0.02)
    return finish((y + bandpass(noise(len(y), rng), 100, 1200) * 0.18) * e, rms_db=-19)


def pig_warn(seed, d=1.45):
    rng = np.random.default_rng(seed)
    f = curve(d, [(0, 58), (0.35, 70), (0.8, 98 * rng.uniform(.95, 1.1)), (d, 62)], 0.04)
    v = voice(f, rng, 1.0, 0.05, fry=0.7, fry_rate=19, sub=0.5, drive=0.7)
    y = formant(v, vowel(d, (400, 850, 2100), (580, 1050, 2300), mid=(460, 920, 2150)), [110, 150, 220], [1, .8, .35])
    e = env(d, [(0, 0), (0.1, 0.8), (0.5, 1), (d * 0.8, 0.9), (d, 0)], 0.04)
    x = y * e + bandpass(noise(len(y), rng), 150, 1800) * e * 0.3
    x = place(x, pig_snort(seed + 7, 0.3) * 0.9, 0.0)
    return finish(x, rms_db=-17)


def pig_charge(seed):
    rng = np.random.default_rng(seed)
    d = 0.9; x = np.zeros(len(T(d)))
    f = curve(0.55, [(0, 78), (0.2, 125), (0.55, 150)])
    v = formant(voice(f, rng, 0.95, 0.05, fry=0.5, fry_rate=24, sub=0.4, drive=0.9), vowel(0.55, (480, 950, 2200), (620, 1100, 2400)), [120, 160, 230], [1, .8, .4])
    v = v * env(0.55, [(0, 0), (0.03, 1), (0.35, .9), (0.55, 0)], 0.02) + bandpass(noise(len(v), rng), 200, 2200) * env(0.55, [(0, 0), (0.03, .8), (0.55, 0)], 0.02) * 0.3
    x = place(x, v * 0.8, 0.0)
    for i in range(5):
        x = place(x, thud(0.22, 78, 42, 0.07, rng, 0.9) * (0.75 + 0.05 * i), 0.06 + i * 0.14)
    return finish(x, rms_db=-17)


def pig_impact(seed):
    rng = np.random.default_rng(seed)
    d = 0.6
    x = thud(d, 88, 34, 0.12, rng, 1.0) * 1.0
    crack = bandpass(noise(len(x), rng), 700, 3800) * np.exp(-T(d) / 0.03) * 0.55
    gf = curve(0.35, [(0, 95), (0.35, 55)])
    g = formant(voice(gf, rng, 1.1, 0.05, fry=.5, fry_rate=26, sub=.3), vowel(0.35, (360, 780, 2050), (320, 700, 1950)), [100, 130, 190], [1, .7, .3]) * env(0.35, [(0, 0), (0.02, 1), (0.35, 0)], 0.01)
    x = place(x + crack, g * 0.55, 0.03)
    return finish(x, rms_db=-16)


def pig_hurt(seed):
    rng = np.random.default_rng(seed)
    d = 0.5; k = rng.uniform(.92, 1.1)
    f = curve(d, [(0, 150 * k), (0.07, 280 * k), (0.2, 230 * k), (d, 120 * k)], 0.02)
    v = voice(f, rng, 0.95, 0.04, fry=0.35, fry_rate=38, sub=0.2, drive=0.6)
    y = formant(v, vowel(d, (520, 1250, 2350), (440, 1050, 2200)), [130, 170, 240], [1, .85, .4])
    e = env(d, [(0, 0), (0.01, 1), (0.25, .75), (d, 0)], 0.015)
    return finish(y * e + bandpass(noise(len(y), rng), 400, 3000) * e * 0.2, rms_db=-17)


def pig_death(seed, d=2.0):
    rng = np.random.default_rng(seed)
    f = curve(d, [(0, 135), (0.3, 150), (1.0, 80), (d, 38)], 0.05)
    v = voice(f, rng, 1.05, 0.05, fry=0.6, fry_rate=19, sub=0.4, drive=0.5)
    y = formant(v, vowel(d, (520, 1100, 2300), (300, 640, 1900)), [110, 150, 220], [1, .8, .3])
    e = env(d, [(0, 0), (0.04, 1), (0.6, .8), (1.3, .5), (d, 0)], 0.04)
    wheeze = breath(1.0, rng, 300, 3200, 0.02, 0.1, 0.5, rattle=0.6, rattle_rate=14)
    x = np.concatenate([y * e, np.zeros(int(0.3 * SR))])
    x = place(x, wheeze, 1.0)
    x = place(x, thud(0.4, 70, 34, 0.1, rng, 0.8) * 0.8, 2.0)
    return finish(x, rms_db=-18)
