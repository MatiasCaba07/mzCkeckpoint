#!/usr/bin/env python3
"""Software preview of the generated beasts (real geo + texture, orthographic). Not the game. usage: preview_beasts.py a,b,c out.png"""
import json, math, sys
import numpy as np
from PIL import Image

A = "src/main/resources/assets/mzcheckpoint"

def R(r):
    a, b, c = [math.radians(v) for v in r]
    X = np.array([[1, 0, 0], [0, math.cos(a), math.sin(a)], [0, -math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Z = np.array([[math.cos(c), math.sin(c), 0], [-math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X

def around(rot, piv):
    T = np.eye(4); T[:3, :3] = R(rot); T[:3, 3] = np.array(piv) - T[:3, :3] @ np.array(piv); return T

def quads(name):
    geo = json.load(open(f"{A}/geckolib/models/entity/{name}.geo.json"))["minecraft:geometry"][0]
    M = {}; out = []
    for b in geo["bones"]:
        M[b["name"]] = M.get(b.get("parent"), np.eye(4)) @ around(b.get("rotation", (0, 0, 0)), b["pivot"])
        for c in b.get("cubes", []):
            m = M[b["name"]] @ (around(c["rotation"], c["pivot"]) if "rotation" in c else np.eye(4))
            (x, y, z), (w, h, d) = c["origin"], c["size"]
            P = lambda a, b_, c_: (m @ np.array([x + a * w, y + b_ * h, z + c_ * d, 1]))[:3]
            # origin corner, u edge, v edge
            F = {"north": (P(1, 1, 0), P(0, 1, 0), P(1, 0, 0)), "south": (P(0, 1, 1), P(1, 1, 1), P(0, 0, 1)), "east": (P(1, 1, 1), P(1, 1, 0), P(1, 0, 1)),
                 "west": (P(0, 1, 0), P(0, 1, 1), P(0, 0, 0)), "up": (P(0, 1, 0), P(1, 1, 0), P(0, 1, 1)), "down": (P(0, 0, 1), P(1, 0, 1), P(0, 0, 0))}
            uv = c["uv"]
            if isinstance(uv, list):     # box UV
                (u0, v0), (bw, bh, bd) = uv, [math.floor(v) for v in c["size"]]
                uv = {k: {"uv": [a, b_], "uv_size": [s, t]} for k, a, b_, s, t in (("north", u0 + bd, v0 + bd, bw, bh), ("south", u0 + 2 * bd + bw, v0 + bd, bw, bh),
                      ("east", u0, v0 + bd, bd, bh), ("west", u0 + bd + bw, v0 + bd, bd, bh), ("up", u0 + bd, v0 + bd - .01, bw, -bd), ("down", u0 + bd + bw, v0, bw, bd))}
            k_ = Image.open(f"{A}/textures/entity/{name}.png").width / geo["description"]["texture_width"]
            out += [(F[k], {"uv": [v * k_ for v in uv[k]["uv"]], "uv_size": [v * k_ for v in uv[k]["uv_size"]]}) for k in F if k in uv]
    return out

def render(name, yaw, size):
    tex = np.array(Image.open(f"{A}/textures/entity/{name}.png").convert("RGBA")).astype(float)
    V = R((0, yaw, 0)); e = math.radians(14); V = np.array([[1, 0, 0], [0, math.cos(e), -math.sin(e)], [0, math.sin(e), math.cos(e)]]) @ V
    qs = [([V @ p for p in q], uv) for q, uv in quads(name)]
    pts = np.array([p for q, _ in qs for p in (q[0], q[1], q[2], q[1] + q[2] - q[0])])
    lo, hi = pts.min(0), pts.max(0); s = size * 0.92 / max(hi[0] - lo[0], hi[1] - lo[1])
    ox, oy = size / 2 - s * (lo[0] + hi[0]) / 2, size / 2 + s * (lo[1] + hi[1]) / 2
    img = np.zeros((size, size, 3)) + (150, 170, 185); zb = np.full((size, size), -1e18)
    for (o, u, v), uv in qs:
        a = np.array([ox + s * o[0], oy - s * o[1]]); eu = np.array([ox + s * u[0], oy - s * u[1]]) - a; ev = np.array([ox + s * v[0], oy - s * v[1]]) - a
        det = eu[0] * ev[1] - eu[1] * ev[0]
        if abs(det) < 1e-6:
            continue
        cs = np.array([a, a + eu, a + ev, a + eu + ev])
        x0, y0 = np.maximum(np.floor(cs.min(0)).astype(int), 0); x1, y1 = np.minimum(np.ceil(cs.max(0)).astype(int), size - 1)
        if x1 < x0 or y1 < y0:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5); dx, dy = gx - a[0], gy - a[1]
        tu = (dx * ev[1] - dy * ev[0]) / det; tv = (dy * eu[0] - dx * eu[1]) / det
        z = o[2] + tu * (u[2] - o[2]) + tv * (v[2] - o[2])
        alpha = tex[np.clip((uv["uv"][1] + tv * uv["uv_size"][1]).astype(int), 0, tex.shape[0] - 1), np.clip((uv["uv"][0] + tu * uv["uv_size"][0]).astype(int), 0, tex.shape[1] - 1), 3]
        ok = (tu >= 0) & (tu <= 1) & (tv >= 0) & (tv <= 1) & (z > zb[y0:y1 + 1, x0:x1 + 1]) & (alpha > 127)
        if not ok.any():
            continue
        n = np.cross(u - o, v - o); n = n / (np.linalg.norm(n) + 1e-9); light = 0.72 + 0.28 * abs(n @ np.array([.35, .8, .48]))
        U = np.clip((uv["uv"][0] + tu * uv["uv_size"][0]).astype(int), 0, tex.shape[1] - 1); W = np.clip((uv["uv"][1] + tv * uv["uv_size"][1]).astype(int), 0, tex.shape[0] - 1)
        col = tex[W, U][..., :3] * light
        sub = img[y0:y1 + 1, x0:x1 + 1]; sub[ok] = col[ok]; zb[y0:y1 + 1, x0:x1 + 1][ok] = z[ok]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))

if __name__ == "__main__":
    names = sys.argv[1].split(","); C = 420; cols = 3 if len(names) > 2 else 1
    sheet = Image.new("RGB", (C * 2 * cols if cols == 1 else C * cols, C * (1 if cols == 1 else (len(names) + cols - 1) // cols) * 1))
    for k, n in enumerate(names):
        if cols == 1:
            sheet = sheet if k else Image.new("RGB", (C * 2, C * len(names)))
            sheet.paste(render(n, 90, C), (0, k * C)); sheet.paste(render(n, 145, C), (C, k * C))
        else:
            sheet.paste(render(n, 132, C), ((k % cols) * C, (k // cols) * C))
    sheet.save(sys.argv[2])
