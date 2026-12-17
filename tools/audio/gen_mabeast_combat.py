"""Combat/movement rework of the mabeast sounds (feedback: attacks, hits and runs sounded cheap). Rewrites ONLY these files, same names and events:
wolgarm_attack_1..3 (growl + claw rake + flesh impact), wolgarm_step_run_1..3 (weight + claw scrape, less hiss), wagpig_step_run_1..3, wagpig_impact_1..2.
Run from the project root:  python3 tools/audio/gen_mabeast_combat.py   (needs numpy, scipy, ffmpeg). Not validated by ear: only by spectrum/level."""
import os, subprocess, sys, wave
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import mabeast_synth as S
from mabeast_synth import SR, T, env, bandpass, lowpass, highpass, noise, place, thud, finish, curve

OUT = "src/main/resources/assets/mzcheckpoint/sounds/mabeast"


def flesh_hit(rng, d=0.32, weight=1.0):
    """Heavy wet impact: low body thump + mid slap + a short crack of cloth/leather."""
    body = thud(d, 130, 48, 0.07, rng, 0.0) * 1.0 * weight
    slap = bandpass(noise(len(T(d)), rng), 250, 1600) * np.exp(-T(d) / 0.022) * 0.9
    crack = bandpass(noise(len(T(d)), rng), 1800, 6500) * np.exp(-T(d) / 0.006) * 0.35
    return body + slap + crack


def claw_rake(rng, d=0.26):
    """Three quick claw drags: filtered noise whose centre falls, each with its own attack."""
    x = np.zeros(len(T(d)))
    for k, at in enumerate((0.0, 0.045, 0.09)):
        n = int(0.14 * SR); t = np.arange(n) / SR
        seg = highpass(noise(n, rng), 1800 + 500 * k) * np.exp(-t / 0.05) * (1 - np.exp(-t / 0.003))
        i = int(at * SR); x[i:i + n] += seg[:max(0, len(x) - i)][:n] * (0.55 - 0.1 * k) if i + n <= len(x) else 0
    return x


def wolgarm_attack(seed):
    rng = np.random.default_rng(seed)
    d = 0.55
    g = S.wolgarm_attack(seed)                                  # the original growl/bark
    base = np.zeros(len(T(d)))
    base = place(base, g * 0.8, 0.0)
    base = place(base, claw_rake(rng), 0.055)
    base = place(base, flesh_hit(rng, weight=1.1), 0.07)
    return finish(base, rms_db=-15)


def wolgarm_step_run(seed):
    rng = np.random.default_rng(seed)
    d = 0.22
    body = thud(d, 95, 42, 0.06, rng, 0.0) * 1.0
    scrape = bandpass(noise(len(T(d)), rng), 1200, 4200) * env(d, [(0, 0), (0.004, 1), (0.05, 0.3), (d, 0)], 0.003) * 0.35
    dirt = lowpass(noise(len(T(d)), rng), 600) * env(d, [(0, 0), (0.01, 1), (0.09, 0.2), (d, 0)], 0.005) * 0.5
    return finish(body + scrape + dirt, rms_db=-24)


def wagpig_step_run(seed):
    rng = np.random.default_rng(seed)
    d = 0.3
    body = thud(d, 70, 30, 0.1, rng, 0.6) * 1.1
    crunch = bandpass(noise(len(T(d)), rng), 500, 3000) * env(d, [(0, 0), (0.008, 1), (0.08, 0.25), (d, 0)], 0.004) * 0.4
    return finish(body + crunch, rms_db=-22)


def wagpig_impact(seed):
    rng = np.random.default_rng(seed)
    d = 0.7
    hit = flesh_hit(rng, 0.45, 1.4)
    x = np.zeros(len(T(d))); x = place(x, hit, 0.0)
    x = place(x, S.pig_impact(seed) * 0.8, 0.02)
    return finish(x, rms_db=-14)


def save(name, x):
    assert np.isfinite(x).all(), name
    wav = f"/tmp/_mbc.wav"
    with wave.open(wav, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", wav, "-c:a", "libvorbis", "-q:a", "6", "-ar", "44100", "-ac", "1", f"{OUT}/{name}.ogg"], check=True)
    print(name, round(len(x) / SR, 2), "s peak", round(float(20 * np.log10(np.abs(x).max())), 1), "dB")


for i in (1, 2, 3):
    save(f"wolgarm_attack_{i}", wolgarm_attack(700 + i))
    save(f"wolgarm_step_run_{i}", wolgarm_step_run(710 + i))
    save(f"wagpig_step_run_{i}", wagpig_step_run(720 + i))
for i in (1, 2):
    save(f"wagpig_impact_{i}", wagpig_impact(730 + i))
