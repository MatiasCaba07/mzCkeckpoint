#!/usr/bin/env python3
"""Synthesised sounds of the large Mabeasts: sounds/beast/<species>_<event>_<n>.ogg and the beast.* entries of sounds.json.
Run from the project root; needs numpy, scipy and ffmpeg (libvorbis)."""
import json, os, subprocess, tempfile
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt

SR = 44100
OUT = "src/main/resources/assets/mzcheckpoint/sounds/beast"
SJ = "src/main/resources/assets/mzcheckpoint/sounds.json"
rng = np.random.default_rng(7)

def filt(x, fc, kind):
    return sosfilt(butter(3, fc, btype=kind, fs=SR, output="sos"), x)

def voice(d, pts, rough, lo, hi, breath=0.2):
    """Harmonic source following the pitch points, amplitude-roughened (growl) and band limited."""
    n = int(d * SR); t = np.linspace(0, 1, n)
    f = np.interp(t, np.linspace(0, 1, len(pts)), pts) * (1 + 0.015 * filt(rng.standard_normal(n), 30, "low") * 8)
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = sum(np.sin(k * ph) / k ** 0.9 for k in range(1, 22))
    x *= 1 - 0.55 * (0.5 + 0.5 * np.sin(2 * np.pi * rough * t * d))
    x = x + breath * 4 * filt(rng.standard_normal(n), 1800, "low")
    return filt(x, [lo, hi], "bandpass")

def env(x, a, r):
    n = len(x); e = np.ones(n); na = max(1, int(a * SR)); nr = max(1, int(r * SR))
    e[:na] = np.linspace(0, 1, na); e[-nr:] *= np.linspace(1, 0, nr)
    return x * e

def thud(d, f):
    t = np.arange(int(d * SR)) / SR
    return np.sin(2 * np.pi * f * t) * np.exp(-t * 22) + 0.4 * filt(rng.standard_normal(len(t)), 700, "low") * np.exp(-t * 35)

def mix(*parts):
    n = max(len(p) + int(o * SR) for o, p in parts); out = np.zeros(n)
    for o, p in parts:
        i = int(o * SR); out[i:i + len(p)] += p / (np.abs(p).max() + 1e-9)
    return out

def j(v):
    return v * (1 + rng.uniform(-0.08, 0.08))

def v(d, pts, rough, lo, hi, breath=0.2, a=0.04, r=0.15):
    return env(voice(j(d), [j(p) for p in pts], j(rough), lo, hi, breath), a, r)

def guiltylowe(ev):
    hiss = lambda d: env(filt(rng.standard_normal(int(d * SR)), [3500, 9000], "bandpass"), 0.08, d * 0.6)
    if ev == "ambient": return mix((0, v(1.1, [70, 82, 62], 24, 60, 1400)), (0.9, hiss(0.5) * 0.3))
    if ev == "alert": return mix((0, hiss(0.7)), (0.35, v(0.9, [90, 150, 110], 31, 80, 2400)))
    if ev == "attack": return mix((0, v(0.6, [180, 240, 90], 38, 90, 3200, 0.4)), (0.05, hiss(0.3) * 0.4))
    if ev == "hurt": return v(0.45, [260, 190, 120], 28, 120, 2800, a=0.01)
    if ev == "death": return mix((0, v(1.8, [210, 110, 55], 19, 60, 2000, r=0.9)), (1.2, hiss(0.9) * 0.4))
    return thud(0.18, j(95))

def orthrus(ev):
    two = lambda d, a, b, rough, hi, off: mix((0, v(d, a, rough, 50, hi)), (off, v(d, b, rough * 1.3, 70, hi)))
    if ev == "ambient": return two(1.3, [58, 66, 50], [83, 76, 90], 22, 1200, 0.25)
    if ev == "alert": return two(2.2, [190, 390, 370, 240], [260, 520, 480, 300], 9, 2600, 0.35)          # double howl
    if ev == "attack": return two(0.45, [150, 230, 80], [210, 300, 110], 42, 3000, 0.09)
    if ev == "hurt": return two(0.4, [330, 210], [450, 280], 30, 3000, 0.04)
    if ev == "death": return two(1.9, [240, 120, 55], [330, 160, 70], 16, 2000, 0.45)
    return mix((0, thud(0.22, j(70))), (0.02, filt(rng.standard_normal(int(0.06 * SR)), 3000, "high") * 0.15))

def snow_blight(ev):
    hoot = lambda d, pts: v(d, pts, 11, 90, 1100, 0.3)
    if ev == "ambient": return mix((0, hoot(0.4, [120, 165, 130])), (0.5, hoot(0.35, [135, 180, 120])))
    if ev == "alert": return mix((0, hoot(1.3, [130, 260, 330, 200])), *[(1.3 + 0.13 * i, thud(0.2, j(85))) for i in range(7)])     # roar + chest beats
    if ev == "attack": return mix((0, v(0.7, [200, 280, 100], 34, 80, 2600, 0.4)), (0.45, thud(0.4, 48)))
    if ev == "hurt": return v(0.5, [380, 260, 190], 25, 150, 2800, a=0.01)
    if ev == "death": return mix((0, hoot(1.9, [300, 190, 110, 60])), (1.7, thud(0.6, 40)))
    if ev == "throw": return env(filt(rng.standard_normal(int(0.6 * SR)), [300, 1800], "bandpass"), 0.3, 0.25)
    return mix((0, thud(0.25, j(58))), (0.02, filt(rng.standard_normal(int(0.12 * SR)), [1500, 5000], "bandpass") * 0.3))   # step on snow

def small(base, rough, hi, step=110.0, breathy=0.25, long=1.0):
    """Voice family of a smaller creature: base pitch (Hz), roughness, brightness."""
    def f(ev):
        if ev == "ambient": return v(0.35 * long, [base, base * 1.25, base * 0.9], rough, base * 0.6, hi, breathy)
        if ev == "alert": return mix((0, v(0.3 * long, [base * 1.4, base * 2], rough, base, hi, breathy)), (0.34 * long, v(0.35 * long, [base * 1.6, base * 2.2, base * 1.3], rough, base, hi, breathy)))
        if ev == "attack": return mix((0, v(0.3 * long, [base * 1.8, base * 2.4, base], rough * 1.4, base, hi, 0.5)), (0.04, thud(0.2, base * 0.4)))
        if ev == "hurt": return v(0.25 * long, [base * 2.2, base * 1.5], rough, base, hi, breathy, a=0.01, r=0.08)
        if ev == "death": return v(1.0 * long, [base * 1.8, base, base * 0.5], rough * 0.7, base * 0.4, hi, breathy, r=0.5)
        return thud(0.12, j(step))
    return f

SPECIES = {"guiltylowe": guiltylowe, "orthrus": orthrus, "snow_blight": snow_blight,
           "horned_mouse": small(900, 30, 7000, 220, 0.3, 0.6), "possum": small(420, 45, 4500, 170, 0.6), "benescy": small(190, 55, 2400, 120, 0.8),
           "courtesan_bear": small(95, 20, 1600, 70, 0.3, 1.8), "abonsconda": small(330, 70, 8000, 140, 1.6, 1.3), "misfortune_bird": small(620, 18, 6500, 200, 0.2, 1.1),
           "horned_wolf": small(150, 30, 2600, 90, 0.35, 1.7), "thorn_deer": small(210, 12, 2200, 100, 0.3, 1.9), "frost_fox": small(760, 22, 7500, 200, 0.2, 0.8),
           "swamp_toad": small(110, 60, 1400, 80, 0.2, 1.2), "borer_mole": small(260, 50, 2000, 60, 0.6), "river_biter": small(80, 45, 1300, 75, 0.5, 1.9),
           "lake_turtle": small(70, 8, 900, 55, 0.6, 2.2), "plains_runner": small(480, 35, 5500, 150, 0.4, 1.1), "cliff_stalker": small(340, 55, 6000, 130, 0.7, 1.4),
           "ruin_lizard": small(230, 80, 3500, 110, 1.2), "root_beetle": small(55, 90, 3000, 65, 1.0, 1.5), "cave_spider": small(520, 110, 8000, 300, 1.8),
           "ember_salamander": small(170, 65, 4200, 120, 1.4, 1.3), "ash_crow": small(390, 40, 5000, 190, 0.5, 1.2),
           "great_rabbit": small(1100, 40, 8000, 240, 0.4, 0.8), "crimson_scorpion": small(70, 120, 5000, 90, 1.2, 1.9), "coffin_centipede": small(130, 100, 3500, 160, 1.5, 1.3), "black_serpent": small(40, 90, 1200, 45, 2.4, 3.0),
           "sandworm": small(48, 70, 1800, 45, 1.4, 2.4), "feathered_mole": small(180, 45, 3000, 70, 0.6, 1.6), "hungry_horse_king": small(62, 35, 2000, 40, 0.5, 2.6)}
NAMES = {"guiltylowe": "Guiltylowe", "orthrus": "Orthrus", "snow_blight": "Snow Blight", "horned_mouse": "Ratón de un cuerno", "possum": "Possum",
         "benescy": "Benescy", "courtesan_bear": "Oso cortesano", "abonsconda": "Abonsconda", "misfortune_bird": "Ave del infortunio",
         "horned_wolf": "Lobo cornudo", "thorn_deer": "Ciervo de espinas", "frost_fox": "Zorro de escarcha", "swamp_toad": "Sapo de pantano", "borer_mole": "Topo perforador", "river_biter": "Mordedor de río", "lake_turtle": "Tortuga de lago", "plains_runner": "Corredor de las llanuras", "cliff_stalker": "Acechador de riscos", "ruin_lizard": "Lagarto de las ruinas", "root_beetle": "Escarabajo de raíz", "cave_spider": "Araña de las cavernas", "ember_salamander": "Salamandra de brasas", "ash_crow": "Cuervo de ceniza", "sandworm": "Gusano de arena", "great_rabbit": "Gran Conejo", "crimson_scorpion": "Escorpión Carmesí", "coffin_centipede": "Ciempiés Ataúd", "black_serpent": "Serpiente Negra", "feathered_mole": "Topo emplumado", "hungry_horse_king": "Rey Caballo Hambriento"}
SUB = {"ambient": "gruñe", "alert": "amenaza", "attack": "ataca", "hurt": "se queja", "death": "muere", "step": "camina", "throw": "arroja nieve"}
VARIANTS = {"ambient": 3, "alert": 2, "attack": 2, "hurt": 2, "death": 1, "step": 3, "throw": 2}

def main():
    os.makedirs(OUT, exist_ok=True); data = json.load(open(SJ, encoding="utf-8"))
    for sp, fn in SPECIES.items():
        for ev, count in VARIANTS.items():
            if ev == "throw" and sp != "snow_blight": continue
            names = []
            for i in range(1, count + 1):
                x = fn(ev); x = 0.85 * x / (np.abs(x).max() + 1e-9)
                with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f: tmp = f.name
                wavfile.write(tmp, SR, (x * 32767).astype(np.int16))
                subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp, "-c:a", "libvorbis", "-q:a", "4", f"{OUT}/{sp}_{ev}_{i}.ogg"], check=True)
                os.remove(tmp)
                names.append({"name": f"mzcheckpoint:beast/{sp}_{ev}_{i}", "attenuation_distance": 48 if ev in ("alert", "death") else 20})
            data[f"beast.{sp}.{ev}"] = {"subtitle": f"subtitles.mzcheckpoint.beast.{sp}.{ev}", "sounds": names}
    with open(SJ, "w", encoding="utf-8") as f: json.dump(data, f, ensure_ascii=False, indent=2); f.write("\n")
    subs = {f"subtitles.mzcheckpoint.beast.{sp}.{ev}": f"{NAMES[sp]} {SUB[ev]}" for sp in SPECIES for ev in VARIANTS if ev != "throw" or sp == "snow_blight"}
    json.dump(subs, open("/tmp/beast_subs.json", "w"), ensure_ascii=False)

if __name__ == "__main__":
    main()
