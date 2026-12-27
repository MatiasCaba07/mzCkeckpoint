"""Sonidos originales (sintetizados) para los efectos cuyo audio en hahueuh es de terceros. Requiere numpy y ffmpeg."""
import os, subprocess, zlib
import numpy as np

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/mzcheckpoint/sounds/port')
# nombre: (duración, frecuencia inicial, frecuencia final, parte de ruido, trémolo en Hz)
SOUNDS = {
    'al_shamak_release': (1.2, 90, 420, 0.3, 9), 'al_shamak_use': (1.6, 420, 60, 0.3, 7),
    'blackhole_explode': (1.8, 120, 30, 0.7, 0), 'blackhole_summon': (2.0, 40, 160, 0.4, 5),
    'door_crossing_exit': (0.9, 660, 330, 0.05, 0), 'door_crossing_open': (0.9, 330, 660, 0.05, 0),
    'el_shamak_use': (1.4, 180, 55, 0.6, 4), 'shamak_use': (1.0, 220, 80, 0.7, 0),
    'emm_activate': (1.2, 523, 1046, 0.02, 12), 'minya_summon': (0.8, 880, 1320, 0.05, 18),
    'minya_shoot': (0.4, 1500, 500, 0.15, 0), 'minya_explode': (0.7, 1900, 700, 0.5, 30),
    'sekhmet_summon': (1.3, 55, 75, 0.35, 6), 'sekhmet_use': (0.8, 110, 40, 0.5, 0),
}

def synth(name, seconds, start, end, noise, tremolo):
    rng = np.random.default_rng(zlib.crc32(name.encode()))
    t = np.linspace(0, seconds, int(SR * seconds), endpoint=False)
    phase = 2 * np.pi * np.cumsum(np.linspace(start, end, t.size)) / SR
    tone = np.sin(phase) + 0.4 * np.sin(2.01 * phase) + 0.2 * np.sin(3.02 * phase)
    hiss = np.convolve(rng.standard_normal(t.size), np.ones(24) / 24, mode='same') * 4
    wave = (1 - noise) * tone + noise * hiss
    if tremolo:
        wave *= 0.7 + 0.3 * np.sin(2 * np.pi * tremolo * t)
    wave *= np.minimum(1, t / 0.03) * np.linspace(1, 0, t.size) ** 1.5
    return (wave / np.abs(wave).max() * 0.7 * 32767).astype(np.int16)

os.makedirs(OUT, exist_ok=True)
for name, params in SOUNDS.items():
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', '3', os.path.join(OUT, name + '.ogg')],
                   input=synth(name, *params).tobytes(), check=True)
print(len(SOUNDS), 'sonidos')
