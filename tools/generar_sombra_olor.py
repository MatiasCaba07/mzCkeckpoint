#!/usr/bin/env python3
"""Genera las capas de la sombra de la Bruja (M1, rediseno visual). Recursos originales y procedurales, deterministas.

Adaptacion (ver OLOR_DE_LA_BRUJA.md seccion 4): sombra NEGRA, mate, que avanza desde los bordes como tinta;
sin violetas, sin humo, sin formas reconocibles. El centro de cada capa es SIEMPRE transparente.

Salida en src/main/resources/assets/mzcheckpoint/textures/gui/:
  witch_shadow_rim.png    256 x (144*17)  franja densa pegada al borde, 17 fotogramas en bucle sin costura
  witch_shadow_front.png  256 x (144*23)  frente irregular de zarcillos, 23 fotogramas en bucle sin costura
  witch_shadow_haze.png   256 x 144       bruma muy tenue y amplia (estatica)
Las longitudes 17 y 23 son primas entre si: la combinacion no repite un estado reconocible en minutos.
Cada fotograma es una mezcla periodica de 3 campos de ruido 3D en coordenadas (angulo en circulo, radio), asi la forma
se transforma (no se desliza) y el bucle no tiene salto.

Uso: python3 tools/generar_sombra_olor.py   (imprime comprobaciones: centro transparente, tamano, alfa)
"""
import os
import numpy as np
from PIL import Image

W, H = 256, 144
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/mzcheckpoint/textures/gui")
CLEAR_R = 0.62     # every layer is fully transparent inside this rounded rectangle (contains the central 60%x60%)

ys, xs = np.mgrid[0:H, 0:W]
nx = (xs + 0.5) / W * 2 - 1
ny = (ys + 0.5) / H * 2 - 1
R = (np.abs(nx) ** 3 + np.abs(ny) ** 3) ** (1 / 3)   # rounded rectangle: 0 centre, 1 middle of each edge, ~1.26 corners
ANG = np.arctan2(ny, nx)


def smoothstep(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


# hard guarantee: nothing inside the central 60% x 60% (box metric), whatever the noise does
CLEAR_MASK = smoothstep(0.62, 0.70, np.maximum(np.abs(nx), np.abs(ny)))


class Noise3:
    """Trilinear value noise with smoothstep, random lattice (seeded)."""
    def __init__(self, seed, n=64):
        self.g = np.random.default_rng(seed).random((n, n, n)); self.n = n

    def __call__(self, x, y, z):
        n = self.n
        x0 = np.floor(x).astype(int); y0 = np.floor(y).astype(int); z0 = np.floor(z).astype(int)
        fx = x - x0; fy = y - y0; fz = z - z0
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy); fz = fz * fz * (3 - 2 * fz)
        def g(i, j, k): return self.g[(x0 + i) % n, (y0 + j) % n, (z0 + k) % n]
        c00 = g(0, 0, 0) + (g(1, 0, 0) - g(0, 0, 0)) * fx
        c10 = g(0, 1, 0) + (g(1, 1, 0) - g(0, 1, 0)) * fx
        c01 = g(0, 0, 1) + (g(1, 0, 1) - g(0, 0, 1)) * fx
        c11 = g(0, 1, 1) + (g(1, 1, 1) - g(0, 1, 1)) * fx
        c0 = c00 + (c10 - c00) * fy; c1 = c01 + (c11 - c01) * fy
        return c0 + (c1 - c0) * fz


def fbm(noise, x, y, z, octaves):
    out = 0.0; amp = 1.0; tot = 0.0; f = 1.0
    for _ in range(octaves):
        out = out + amp * noise(x * f + 17.3 * f, y * f, z * f); tot += amp; amp *= 0.5; f *= 2.0
    return out / tot


def polar_field(noise, ang_freq, rad_freq, octaves, shift):
    """Noise on (angle on a circle, radius): no seam where the angle wraps."""
    cx = np.cos(ANG) * ang_freq + 32 + shift
    cy = np.sin(ANG) * ang_freq + 32
    cz = R * rad_freq + 7 + shift * 0.5
    return fbm(noise, cx, cy, cz, octaves)


def sequence(seed, frames, ang_freq, rad_freq, shape):
    """frames morph between 3 fields with periodic weights -> seamless loop."""
    fields = [polar_field(Noise3(seed + j), ang_freq, rad_freq, 4, 0.0) for j in range(3)]
    out = []
    for k in range(frames):
        th = 2 * np.pi * k / frames
        w = [(1 + np.cos(th - 2 * np.pi * j / 3)) / 3 for j in range(3)]
        n = sum(wj * fj for wj, fj in zip(w, fields))
        out.append(shape(n))
    return out


UNEVEN = None   # set below: low-frequency angular field, the shadow does not advance evenly from every side


def rim_shape(n):
    edge = smoothstep(CLEAR_R + 0.10 - UNEVEN * 0.10, 1.2, R)
    reach = edge * 1.3 + (n - 0.5) * 1.1 * edge ** 0.6
    a = smoothstep(0.55, 0.85, reach)
    return a * smoothstep(CLEAR_R, CLEAR_R + 0.06, R) * CLEAR_MASK


def front_shape(n):
    edge = smoothstep(CLEAR_R + 0.02 - UNEVEN * 0.06, 1.2, R)
    reach = edge * 1.05 + (n - 0.5) * 2.0 * edge ** 0.4
    a = smoothstep(0.42, 0.62, reach)                   # defined, ink-like front
    return a * smoothstep(CLEAR_R, CLEAR_R + 0.06, R) * CLEAR_MASK


def haze_shape():
    return smoothstep(CLEAR_R + 0.04, 1.25, R) ** 1.5 * smoothstep(0.62, 0.95, np.maximum(np.abs(nx), np.abs(ny)))


def save_strip(name, frames):
    strip = np.concatenate(frames, axis=0)
    rgba = np.zeros((strip.shape[0], W, 4), np.uint8)
    rgba[..., 3] = np.clip(strip * 255 + 0.5, 0, 255).astype(np.uint8)   # pure black, colour only in alpha
    path = os.path.join(OUT, name)
    Image.fromarray(rgba, "RGBA").save(path, optimize=True)
    return path, strip


def check(frames, label):
    c = [f[int(H * 0.2):int(H * 0.8), int(W * 0.2):int(W * 0.8)].max() for f in frames]
    diffs = [np.abs(frames[i] - frames[(i + 1) % len(frames)]).mean() for i in range(len(frames))]
    print(f"  {label}: {len(frames)} fotogramas; alfa max centro 60%x60% = {max(c):.3f}; "
          f"cobertura media {np.mean([(f > 0.02).mean() for f in frames]) * 100:.1f}%; "
          f"cambio medio entre fotogramas {np.mean(diffs):.4f} (max {max(diffs):.4f}, el ultimo->primero {diffs[-1]:.4f})")
    return max(c)


os.makedirs(OUT, exist_ok=True)
UNEVEN = np.clip((polar_field(Noise3(7), 1.3, 0.01, 2, 0.0) - 0.5) * 2.5, -1, 1)
rim = sequence(101, 17, 3.5, 2.0, rim_shape)
front = sequence(202, 23, 7.0, 1.6, front_shape)
haze = [haze_shape()]
worst = 0.0
for name, frames, label in (("witch_shadow_rim.png", rim, "borde"), ("witch_shadow_front.png", front, "frente"),
                            ("witch_shadow_haze.png", haze, "bruma")):
    p, _ = save_strip(name, frames)
    print("escrito", os.path.relpath(p, ROOT), os.path.getsize(p), "bytes")
    worst = max(worst, check(frames, label))
old = os.path.join(OUT, "witch_shadow.png")
if os.path.exists(old):
    os.remove(old)
    print("eliminado el PNG fijo anterior witch_shadow.png")
assert worst == 0.0, "el centro debe ser transparente"
