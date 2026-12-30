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

def quads(m, tex, bones, t, over=None):
    """Espacio Blockbench (X invertida). Devuelve [(puntos, color)]."""
    mats = {}; out = []; px = tex.load()
    for b in m.bones:
        piv = np.array([-b["pivot"][0], b["pivot"][1], b["pivot"][2]], float)
        r = b["rot"] or [0, 0, 0]; an = bones.get(b["name"], {})
        ar = sample(an["rotation"], t) if "rotation" in an else np.zeros(3); ap = sample(an["position"], t) if "position" in an else np.zeros(3)
        R = rot(-(r[0] + ar[0]), -(r[1] + ar[1]), r[2] + ar[2])
        if "scale" in an: R = R @ np.diag(sample(an["scale"], t))
        M = np.eye(4); M[:3,:3] = R; M[:3,3] = piv - R @ piv + np.array([-ap[0], ap[1], ap[2]])
        if over and b["name"] in over: M = over[b["name"]]
        mats[b["name"]] = (mats[b["parent"]] if b["parent"] else np.eye(4)) @ M
        W = mats[b["name"]]
        for c in (e for k in b["cubes"] for e in gen.expand(k)):
            (x, y, z), (w, h, d), inf = c["origin"], c["size"], c["inflate"]
            x0, x1, y0, y1, z0, z1 = -(x + w) - inf, -x + inf, y - inf, y + h + inf, z - inf, z + d + inf
            F = {"north": ((x1,y1,z0),(x0,y1,z0),(x0,y0,z0),.92), "south": ((x0,y1,z1),(x1,y1,z1),(x1,y0,z1),.7), "east": ((x1,y1,z1),(x1,y1,z0),(x1,y0,z0),.8),
                 "west": ((x0,y1,z0),(x0,y1,z1),(x0,y0,z1),.8), "up": ((x0,y1,z0),(x1,y1,z0),(x1,y1,z1),1.0), "down": ((x0,y0,z1),(x1,y0,z1),(x1,y0,z0),.55)}
            for f, (p00, p10, p11, lum) in F.items():
                if f not in c["uv"]: continue
                (u, v), (uw, vh) = c["uv"][f]; nu, nv = max(1, min(48, int(uw))), max(1, min(48, int(vh)))
                o = np.array(p00, float); du = (np.array(p10) - o) / nu; dv = (np.array(p11) - np.array(p10)) / nv
                for i in range(nu):
                    for j in range(nv):
                        col = px[int(u + uw * (i + .5) / nu) % tex.width, int(v + vh * (j + .5) / nv) % tex.height]
                        if col[3] == 0: continue
                        P = [o + du * a + dv * bb for a, bb in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
                        out.append(([(W @ np.append(q, 1))[:3] for q in P], tuple(int(k * lum) for k in col[:3])))
    return out

def raster(tris, size, bg=(128, 128, 128)):
    """Z-buffer con descarte de caras traseras (como entitySolid); tris = [(3 puntos de pantalla con z, color)]."""
    W, H = size; img = np.empty((H, W, 3), np.uint8); img[:] = bg; depth = np.full((H, W), -1e18)
    for p, col in tris:
        (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = p
        area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
        if abs(area) < 1e-9: continue
        ax, bx, ay, by = max(0, int(min(x0, x1, x2))), min(W, int(max(x0, x1, x2)) + 2), max(0, int(min(y0, y1, y2))), min(H, int(max(y0, y1, y2)) + 2)
        if ax >= bx or ay >= by: continue
        X, Y = np.meshgrid(np.arange(ax, bx) + .5, np.arange(ay, by) + .5)
        w0 = ((x1 - X) * (y2 - Y) - (x2 - X) * (y1 - Y)) / area; w1 = ((x2 - X) * (y0 - Y) - (x0 - X) * (y2 - Y)) / area; w2 = 1 - w0 - w1
        z = w0 * z0 + w1 * z1 + w2 * z2
        ok = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6) & (z > depth[ay:by, ax:bx])
        depth[ay:by, ax:bx][ok] = z[ok]; img[ay:by, ax:bx][ok] = col
    return Image.fromarray(img)

def screen(qs, V, size, scale, cy):
    out = []
    for pts, col in qs:
        p = [V @ (q - np.array([0, cy, 0])) for q in pts]
        n = np.cross(p[1] - p[0], p[2] - p[0])      # en estos quads el producto apunta hacia DENTRO del cubo
        if n[2] > 0: continue
        s = [(size[0] / 2 + q[0] * scale, size[1] / 2 - q[1] * scale, q[2]) for q in p]
        out.append(([s[0], s[1], s[2]], col)); out.append(([s[0], s[2], s[3]], col))
    return out

def render(qs, size=(300, 300), yaw=28, pitch=12, scale=5.0, cy=18):
    V = rot(pitch, 0, 0) @ rot(0, 180 + yaw, 0)
    return raster(screen(qs, V, size, scale, cy), size, (150, 160, 176))

# ---------------------------------------------------------------- composicion: misma matematica que HandEntity/HandRenderer
# (vx, vy) = posicion en bloques vista de frente desde el ancla; sag = arco del brazo
FAN = [(-2.57, -.89, .5, 14), (-2.05, 1.44, 0, 45), (-1.39, 2.22, -.1, 2), (.37, 2.74, 0, -3), (.66, 2.45, 0, -5), (1.83, 1.81, -.75, -43), (2.54, -.56, .2, -4)]

def T(v): M = np.eye(4); M[:3, 3] = v; return M
def around(piv, R, sc=(1, 1, 1), disp=(0, 0, 0)):
    Rm = np.eye(4); Rm[:3, :3] = R
    return T(np.array(disp, float)) @ T(piv) @ Rm @ np.diag([*sc, 1]) @ T(-np.array(piv, float))

def hand_world(models, i, anim="idle", t=0.0):
    vx, vy, sag, bend = FAN[i]
    m, an, tex = models["invisible_hand_izq" if i >= 3 else "invisible_hand"]
    anchor = np.array([0, 1.1, -.2]); center = anchor + np.array([vx, vy, -.3]); d = center - anchor
    yaw = math.atan2(d[2], d[0]) - math.pi / 2; e = math.atan2(d[1], math.hypot(d[0], d[2])); reach = np.linalg.norm(d)
    X = np.array([-math.cos(yaw), 0, -math.sin(yaw)]); Y = np.array([math.sin(yaw) * math.sin(e), math.cos(e), -math.cos(yaw) * math.sin(e)])
    n = np.array([0, 0, 1.0]); roll = math.atan2(n @ X, -(n @ Y))
    D = math.degrees
    over = {"aim": around((0, 8, 0), rot(D(e), 0, 0)), "roll": around((0, 8, 0), rot(0, 0, D(roll))), "wrist": around((0, 8, 3), rot(0, bend if anim == "idle" else 0, 0))}
    L = reach * 16 - 3
    ch = an[anim][2].get("root", {}); tx, ry, rz = sample(ch["position"], t) if "position" in ch else (0, 0, 0)
    oy, oz = math.cos(e) * ry + math.sin(e) * rz, -math.sin(e) * ry + math.cos(e) * rz
    front, right, aim = np.array([0, 0, 1.0]), np.array([-1.0, 0, 0]), np.array([-math.sin(yaw), 0, math.cos(yaw)])
    side = max(-1, min(1, float(right @ aim) * 3 + (.3 if i < 3 else -.3)))
    size_ = 16 * min(1, reach / 2)
    w = right * side * (.5 + 1.3 * max(0, float(front @ aim))) * size_ - front * 1.3 * size_ + np.array([0, .35 * size_, 0])
    c = np.array([w @ X, w @ Y, w @ (-d / reach)])
    def P(s): return np.array([tx * s, 8 + 16 * sag * math.sin(math.pi * s) - oy * s, 3 + (L - oz) * s]) + c * 6.75 * s * s * (1 - s)
    N = gen.ARM_SEGMENTS
    for k in range(N):
        a, b = P(k / N), P((k + 1) / N); v = b - a; ln = np.linalg.norm(v); piv = np.array([0, 8, 3 + 4 * k], float)
        over[f"arm_{k+1}"] = around(piv, rot(0, D(math.atan2(v[0], v[2])), 0) @ rot(D(-math.asin(v[1] / ln)), 0, 0), (1, 1, ln * 1.06 / 4), a - piv)
    qs = quads(m, tex, an[anim][2], t, over)
    Ry = rot(0, 180 - D(yaw), 0); pos = center - np.array([0, .5, 0])
    return [([(Ry @ q) / 16 + pos for q in pts], col) for pts, col in qs]

def composicion(path, anim="idle", t=0.0, ref=None, view=0):
    models = {x[0].name: x for x in gen.build()}
    m, an, tex = models["petelgeuse"]
    qs = [([(rot(0, 180, 0) @ q) / 16 for q in pts], col) for pts, col in quads(m, tex, an["idle"][2], 0)]
    for i in range(7): qs += hand_world(models, i, anim, t)
    size = (1620, 1200); V = rot(8 if view else 0, 0, 0) @ rot(0, view, 0)
    ppb = 265                                        # pixeles por bloque de la referencia
    cy = 1.1 + (850 - size[1] / 2) / ppb
    img = raster(screen(qs, V, size, ppb, cy) if view == 0 else screen(qs, V, size, 200, 1.9), size, (120, 120, 120))
    if view == 0: img = img.transform(size, Image.AFFINE, (1, 0, -5, 0, 1, 0))
    if ref:
        r = Image.open(ref).convert("RGB").resize(size); both = Image.new("RGB", (size[0] * 2, size[1])); both.paste(r, (0, 0)); both.paste(img, (size[0], 0)); img = both.resize((size[0], size[1] // 2))
    img.save(path)

VIEW = {"petelgeuse": dict(scale=6, cy=18), "petelgeuse_spider": dict(scale=1.45, cy=42, yaw=22, pitch=16), "invisible_hand": dict(scale=11, cy=8, yaw=0, pitch=90)}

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
    sheet("invisible_hand", [("idle", 0), ("grab", .7), ("point", .6), ("release", .25), ("windup_down", 1), ("interrupted", 1.5)], out + "/mano.png", 3)
    gif("petelgeuse", ["intro"], out + "/entrada.gif"); gif("petelgeuse_spider", ["reveal", "walk"], out + "/arana_revelacion.gif")
