#!/usr/bin/env python3
"""Sonidos ORIGINALES de la presencia de la Bruja (M6): sintetizados desde cero (sin muestras ni audio de terceros).
 - witch/presence_low.ogg  : zumbido grave en bucle perfecto (24 s): batido de sub-graves + respiracion de ruido filtrado
 - witch/presence_high.ogg : coro fantasmal en bucle perfecto (24 s): voces desafinadas con formantes, intervalo menor
 - witch/heartbeat.ogg     : cuatro latidos que se espacian (la mano de la Envidia), sin bucle
Los bucles son periodicos (frecuencias multiplos de 1/24 Hz, ruido filtrado en el dominio de la frecuencia) para que no haya corte.
Uso: python3 tools/audio/gen_witch_audio.py  (escribe en src/main/resources/assets/mzcheckpoint/sounds/witch/)"""
import os, subprocess, numpy as np
from scipy import signal

SR = 44100
L = 24.0
N = int(SR * L)
OUT = "src/main/resources/assets/mzcheckpoint/sounds/witch/"
rng = np.random.default_rng(1203)
t = np.arange(N) / SR


def f_ok(f):            # nearest frequency with an integer number of cycles in the loop
    return round(f * L) / L


def periodic_noise(lo, hi, slope=0.0):
    """Noise made in the frequency domain so it is exactly periodic over L."""
    spec = np.zeros(N // 2 + 1, complex)
    fr = np.fft.rfftfreq(N, 1 / SR)
    band = ((fr >= lo) & (fr <= hi)).astype(float)
    band = np.convolve(band, np.hanning(401) / np.hanning(401).sum(), mode="same")
    amp = band * (np.maximum(fr, 1) ** slope)
    spec = amp * np.exp(1j * rng.uniform(0, 2 * np.pi, len(fr)))
    x = np.fft.irfft(spec, N)
    return x / (np.abs(x).max() + 1e-9)


def lfo(cycles, phase=0.0):  # integer number of cycles per loop -> seamless
    return 0.5 + 0.5 * np.sin(2 * np.pi * cycles * t / L + phase)


def norm(x, peak):
    return x / (np.abs(x).max() + 1e-9) * peak


def fade_loop_safe(x):
    return x  # already periodic


def low():
    a = np.sin(2 * np.pi * f_ok(40.0) * t) + np.sin(2 * np.pi * f_ok(40.25) * t)          # 0.25 Hz beating
    b = 0.5 * np.sin(2 * np.pi * f_ok(60.5) * t + 1.0) * (0.6 + 0.4 * lfo(3))
    c = 0.35 * np.sin(2 * np.pi * f_ok(80.4) * t) * lfo(2, 1.3) + 0.2 * np.sin(2 * np.pi * f_ok(121.0) * t) * lfo(5)
    breath = periodic_noise(180, 700, -0.8) * (lfo(3, 0.4) ** 2) * 0.5               # a slow breath every 8 s
    rumble = periodic_noise(25, 110, 0.0) * 0.5 * (0.5 + 0.5 * lfo(7))
    return norm(a * 0.6 + b + c + breath + rumble, 0.55)


def choir():
    out = np.zeros(N)
    # A2 + C3 (minor third), a few detuned voices each; vowel "o/a" formants
    formants = [(480, 1.0, 90), (850, 0.6, 110), (2500, 0.15, 200)]
    for base, gain in ((110.0, 1.0), (130.8, 0.7), (82.4, 0.6)):
        for cents in (-9, -3, 4, 10):
            f0 = f_ok(base * 2 ** (cents / 1200))
            vib = 1 + 0.0035 * np.sin(2 * np.pi * (f_ok(0.25 * (1 + 0.2 * rng.random())) ) * t + rng.uniform(0, 6))
            ph = np.cumsum(2 * np.pi * f0 * vib / SR)
            # keep it periodic: vibrato averages to zero over the loop (integer cycles)
            v = np.zeros(N)
            for h in range(1, 28):
                fh = f0 * h
                env = sum(g * np.exp(-0.5 * ((fh - fc) / bw) ** 2) for fc, g, bw in formants) + 0.02
                v += env / h ** 0.4 * np.sin(h * ph + rng.uniform(0, 6.28))
            out += gain * v * (0.55 + 0.45 * lfo(rng.integers(1, 4), rng.uniform(0, 6)))
    air = periodic_noise(2500, 6500, -1.0) * 0.06 * lfo(6, 0.7)
    return norm(out, 0.5) + air


def heartbeat():
    d = 5.6
    n = int(SR * d); tt = np.arange(n) / SR
    y = np.zeros(n)
    def thump(t0, amp, f):
        dt = np.maximum(tt - t0, 0)
        env = np.where(tt >= t0, np.exp(-dt / 0.06), 0.0) * (1 - np.exp(-dt / 0.004))
        sweep = f * (1 + 0.5 * np.exp(-dt / 0.05))
        return amp * env * np.sin(2 * np.pi * np.cumsum(sweep) / SR)
    gaps = [1.0, 1.15, 1.35, 1.6]
    t0 = 0.25
    for i, g in enumerate(gaps):
        k = 1 - 0.12 * i                                # each beat a little weaker
        y += thump(t0, 1.0 * k, 52) + thump(t0 + 0.30, 0.65 * k, 44)
        t0 += g
    y = signal.sosfilt(signal.butter(2, 170, "low", fs=SR, output="sos"), y) + 0.08 * signal.sosfilt(signal.butter(2, [200, 400], "band", fs=SR, output="sos"), y)
    y *= np.minimum(1, np.minimum(tt / 0.2, (d - tt) / 0.8))
    return norm(y, 0.8)


def one_shot(d):
    n = int(SR * d)
    return n, np.arange(n) / SR


def lp(x, fc, order=2): return signal.sosfilt(signal.butter(order, fc, "low", fs=SR, output="sos"), x)
def bp(x, lo, hi, order=2): return signal.sosfilt(signal.butter(order, [lo, hi], "band", fs=SR, output="sos"), x)


def shadow_step():
    """Soft muffled footfall of the silhouette (played along its path so the direction follows it): thud + dry cloth/air."""
    n, tt = one_shot(0.38)
    thud = np.sin(2 * np.pi * np.cumsum(70 * (1 + 0.8 * np.exp(-tt / 0.03))) / SR) * np.exp(-tt / 0.07)
    air = bp(rng.standard_normal(n), 300, 1400) * np.exp(-tt / 0.11) * 0.35
    y = lp(thud + air, 900)
    y *= np.minimum(1, tt / 0.004) * np.minimum(1, (0.38 - tt) / 0.05)
    return norm(y, 0.7)


def shadow_gone():
    """The presence ceases: a low swallowed boom with a short sub-bass tail (no melody)."""
    n, tt = one_shot(1.6)
    boom = np.sin(2 * np.pi * np.cumsum(46 * (1 + 1.4 * np.exp(-tt / 0.18))) / SR) * np.exp(-tt / 0.45)
    hiss = lp(rng.standard_normal(n), 500) * np.exp(-tt / 0.25) * 0.3
    y = (boom + hiss) * np.minimum(1, tt / 0.006) * np.minimum(1, (1.6 - tt) / 0.3)
    return norm(lp(y, 400), 0.8)


def shadow_hush():
    """Air drawn in (an exhaled breath reversed and darkened): the world 'holds its breath' before a presence."""
    n, tt = one_shot(2.4)
    sweep = np.linspace(2200, 260, n)
    ph = np.cumsum(2 * np.pi * sweep / SR)
    x = bp(rng.standard_normal(n), 250, 2600) * (0.55 + 0.45 * np.sin(ph * 0.002))
    env = np.sin(np.pi * np.clip(tt / 2.4, 0, 1)) ** 2.2
    return norm(lp(x * env, 1800), 0.55)


def save(name, x, q=4):
    os.makedirs(OUT, exist_ok=True)
    raw = (np.clip(x, -1, 1) * 32767).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", str(q), OUT + name], input=raw, check=True)
    print(name, round(len(x) / SR, 2), "s, pico", round(float(np.abs(x).max()), 2))


if __name__ == "__main__":
    save("presence_low.ogg", low())
    save("presence_high.ogg", choir())
    save("heartbeat.ogg", heartbeat())
    save("shadow_step.ogg", shadow_step())
    save("shadow_gone.ogg", shadow_gone())
    save("shadow_hush.ogg", shadow_hush())
