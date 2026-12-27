#!/usr/bin/env python3
"""Vista previa por software de Satella_voxel + comparacion con la imagen de referencia. Uso: python3 tools/satella_voxel/vista_voxel.py <salida_dir>"""
import json, numpy as np, math, sys
from PIL import Image
out = sys.argv[1]; P = json.load(open("/tmp/voxel_prev.json")); T = np.asarray(Image.open(P["tex"]).convert("RGBA")); REF = Image.open("tools/satella_referencia_2.png").convert("RGB")
UPX, BOT, CX = 24.45, 1095, 431.0
def render(rot, W=864, H=1152, cx=431.0, persp=0.0):
    img = np.zeros((H, W, 3), np.uint8); img[:] = (224, 224, 224); zb = np.full((H, W), -1e9); r = math.radians(rot); cs, sn = math.cos(r), math.sin(r)
    def proj(p):
        x, y, z = p; xr = x * cs + z * sn; zr = -x * sn + z * cs; return (cx - xr * UPX, BOT - y * UPX, -zr)
    for c in P["cubes"]:
        (x0, y0, z0), (x1, y1, z1) = c["from"], c["to"]; V = {}
        for ix, X in enumerate((x0, x1)):
            for iy, Y in enumerate((y0, y1)):
                for iz, Z in enumerate((z0, z1)): V[(ix, iy, iz)] = proj((X, Y, Z))
        faces = {"north": ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)),
                 "west": ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)), "up": ((1, 1, 1), (0, 1, 1), (0, 1, 0), (1, 1, 0)), "down": ((1, 0, 0), (0, 0, 0), (0, 0, 1), (1, 0, 1))}
        for fn, quad in faces.items():
            u0, v0, u1, v1 = c["faces"][fn]["uv"]; uvq = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
            if fn in ("up", "down"): uvq = [((u0 + u1) / 2, (v0 + v1) / 2)] * 4
            pts = [V[q] for q in quad]
            for tri in ((0, 1, 2), (0, 2, 3)):
                (ax, ay, az), (bx, by, bz), (cx_, cy, cz) = [pts[i] for i in tri]; d = (by - cy) * (ax - cx_) + (cx_ - bx) * (ay - cy)
                if abs(d) < 1e-9: continue
                xs = [ax, bx, cx_]; ys = [ay, by, cy]; xa, xb = int(max(0, min(xs))), int(min(W - 1, max(xs))) + 1; ya, yb = int(max(0, min(ys))), int(min(H - 1, max(ys))) + 1
                if xb <= xa or yb <= ya: continue
                gx, gy = np.meshgrid(np.arange(xa, xb) + .5, np.arange(ya, yb) + .5)
                l1 = ((by - cy) * (gx - cx_) + (cx_ - bx) * (gy - cy)) / d; l2 = ((cy - ay) * (gx - cx_) + (ax - cx_) * (gy - cy)) / d; l3 = 1 - l1 - l2
                ins = (l1 >= 0) & (l2 >= 0) & (l3 >= 0)
                if not ins.any(): continue
                uu = [uvq[i] for i in tri]; u = l1 * uu[0][0] + l2 * uu[1][0] + l3 * uu[2][0]; v = l1 * uu[0][1] + l2 * uu[1][1] + l3 * uu[2][1]
                z = l1 * az + l2 * bz + l3 * cz; ui = np.clip(u.astype(int), 0, 1023); vi = np.clip(v.astype(int), 0, 1023); px = T[vi, ui]
                sub = zb[ya:yb, xa:xb]; ok = ins & (z > sub) & (px[..., 3] > 128); sub[ok] = z[ok]; img[ya:yb, xa:xb][ok] = px[..., :3][ok]
    return Image.fromarray(img)
views = {"frente": 0, "lateral": -90, "trasera": 180, "tres_cuartos": 35}
for n, r in views.items(): render(r).save(f"{out}/Satella_voxel_{n}.png")
f = Image.open(f"{out}/Satella_voxel_frente.png"); s = Image.new("RGB", (864 * 2 + 20, 1152), (255, 255, 255)); s.paste(REF, (0, 0)); s.paste(f, (884, 0)); s.save(f"{out}/Comparacion_voxel.png")
