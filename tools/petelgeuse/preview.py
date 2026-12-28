#!/usr/bin/env python3
"""Previsualizador sin Minecraft: aplica huesos y claves a los cubos y dibuja cada texel. Aproxima (interpola lineal); no sustituye la prueba en el juego."""
import math, sys, os
from PIL import Image, ImageDraw
import numpy as np
import gen

def rot(rx, ry, rz):
    a, b, c = map(math.radians, (rx, ry, rz))
    X = np.array([[1,0,0],[0,math.cos(a),-math.sin(a)],[0,math.sin(a),math.cos(a)]]); Y = np.array([[math.cos(b),0,math.sin(b)],[0,1,0],[-math.sin(b),0,math.cos(b)]]); Z = np.array([[math.cos(c),-math.sin(c),0],[math.sin(c),math.cos(c),0],[0,0,1]])
    return Z @ Y @ X

def sample(ks, t):
    if t <= ks[0][0]: return np.array(ks[0][1], float)
    for (t0, v0), (t1, v1) in zip(ks, ks[1:]):
        if t <= t1:
            u = (t - t0) / (t1 - t0 or 1); return np.array(v0, float) * (1 - u) + np.array(v1, float) * u
    return np.array(ks[-1][1], float)

def quads(m, tex, bones, t, extra=None):
    """Espacio Blockbench (X invertida). Devuelve [(puntos, color)]."""
    mats = {}; out = []; px = tex.load()
    for b in m.bones:
        piv = np.array([-b["pivot"][0], b["pivot"][1], b["pivot"][2]], float)
        r = b["rot"] or [0, 0, 0]; an = bones.get(b["name"], {})
        ar = sample(an["rotation"], t) if "rotation" in an else np.zeros(3); ap = sample(an["position"], t) if "position" in an else np.zeros(3)
        R = rot(-(r[0] + ar[0]), -(r[1] + ar[1]), r[2] + ar[2])
        M = np.eye(4); M[:3,:3] = R; M[:3,3] = piv - R @ piv + np.array([-ap[0], ap[1], ap[2]])
        mats[b["name"]] = (mats[b["parent"]] if b["parent"] else np.eye(4)) @ M
        W = mats[b["name"]]
        for c in b["cubes"]:
            (x, y, z), (w, h, d), inf = c["origin"], c["size"], c["inflate"]
            x0, x1, y0, y1, z0, z1 = -(x + w) - inf, -x + inf, y - inf, y + h + inf, z - inf, z + d + inf
            F = {"north": ((x1,y1,z0),(x0,y1,z0),(x0,y0,z0),.92), "south": ((x0,y1,z1),(x1,y1,z1),(x1,y0,z1),.7), "east": ((x1,y1,z1),(x1,y1,z0),(x1,y0,z0),.8),
                 "west": ((x0,y1,z0),(x0,y1,z1),(x0,y0,z1),.8), "up": ((x0,y1,z0),(x1,y1,z0),(x1,y1,z1),1.0), "down": ((x0,y0,z1),(x1,y0,z1),(x1,y0,z0),.55)}
            for f, (p00, p10, p11, lum) in F.items():
                (u, v), (uw, vh) = c["uv"][f]; nu, nv = max(1, min(8, int(uw))), max(1, min(8, int(vh)))
                o = np.array(p00, float); du = (np.array(p10) - o) / nu; dv = (np.array(p11) - np.array(p10)) / nv
                for i in range(nu):
                    for j in range(nv):
                        col = px[int(u + uw * (i + .5) / nu) % tex.width, int(v + vh * (j + .5) / nv) % tex.height]
                        if col[3] == 0: continue
                        P = [o + du * a + dv * bb for a, bb in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
                        out.append(([(W @ np.append(q, 1))[:3] for q in P], tuple(int(k * lum) for k in col[:3])))
    return out

def render(qs, size=(300, 300), yaw=28, pitch=12, scale=5.0, cy=18):
    V = rot(pitch, 0, 0) @ rot(0, 180 + yaw, 0)
    im = Image.new("RGB", size, (150, 160, 176)); d = ImageDraw.Draw(im); items = []
    for pts, col in qs:
        p = [V @ (q - np.array([0, cy, 0])) for q in pts]
        items.append((sum(q[2] for q in p) / 4, [(size[0] / 2 + q[0] * scale, size[1] / 2 - q[1] * scale) for q in p], col))
    for _, poly, col in sorted(items, key=lambda e: e[0]): d.polygon(poly, fill=col)
    return im

VIEW = {"petelgeuse": dict(scale=6, cy=18), "petelgeuse_spider": dict(scale=2.4, cy=24, yaw=18), "invisible_hand": dict(scale=4.2, cy=8, yaw=50, pitch=34)}

def sheet(name, picks, path, cols=6):
    m, an, tex = next(x for x in gen.build() if x[0].name == name)
    cells = []
    for n, t in picks:
        im = render(quads(m, tex, an[n][2], t), **VIEW[name]); ImageDraw.Draw(im).text((6, 4), f"{n} {t}s", fill=(0, 0, 0)); cells.append(im)
    W, H = cells[0].size; S = Image.new("RGB", (W * cols, H * ((len(cells) + cols - 1) // cols)), (90, 96, 110))
    for i, c in enumerate(cells): S.paste(c, ((i % cols) * W, (i // cols) * H))
    S.save(path)

def gif(name, seq, path, fps=12):
    m, an, tex = next(x for x in gen.build() if x[0].name == name); fr = []
    for n in seq:
        L = an[n][0]
        for i in range(int(L * fps)):
            im = render(quads(m, tex, an[n][2], i / fps), **VIEW[name]); ImageDraw.Draw(im).text((6, 4), n, fill=(0, 0, 0)); fr.append(im)
    fr[0].save(path, save_all=True, append_images=fr[1:], duration=int(1000 / fps), loop=0)

if __name__ == "__main__":
    out = sys.argv[1]; os.makedirs(out, exist_ok=True)
    sheet("petelgeuse", [("intro", t) for t in (0, 2, 3.6, 5.2, 8, 10)] + [("talk", .6), ("laugh_mad", .4), ("p3_idle", .5), ("madness_dance", .5), ("transform", 4), ("transform", 9)], out + "/humano.png")
    sheet("petelgeuse_spider", [("idle", 0), ("reveal", 0), ("reveal", 2.8), ("walk", .25), ("leap", .8), ("down", 3)], out + "/arana.png", 3)
    sheet("invisible_hand", [("idle", 0), ("grab", .5), ("point", .6), ("windup_down", 1), ("slam", .3), ("interrupted", 1.5)], out + "/mano.png", 3)
    gif("petelgeuse", ["intro"], out + "/entrada.gif"); gif("petelgeuse_spider", ["reveal", "walk"], out + "/arana_revelacion.gif")
