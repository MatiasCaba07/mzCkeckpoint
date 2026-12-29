#!/usr/bin/env python3
"""Vista previa por software del rig (jerarquia de huesos y poses) + comparacion con la referencia + IoU de silueta.
Uso: python3 tools/satella_rig/vista_rig.py <salida_dir> [textura]"""
import json, numpy as np, math, sys
from PIL import Image
import scipy.ndimage as nd
out = sys.argv[1]; P = json.load(open("/tmp/rig_prev.json")); T = np.asarray(Image.open(sys.argv[2] if len(sys.argv) > 2 else "Satella.png").convert("RGBA"))
REF = Image.open("tools/satella_referencia_2.png").convert("RGB"); UPX, BOT, CX = 24.45, 1095, 431.0
def rotm(rx, ry, rz):
    a, b, c = map(math.radians, (rx, ry, rz)); X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]]); Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]]); return Z @ Y @ X
def chain(bone, pose):
    ops = []
    while bone: ops.append(bone); bone = P["bones"][bone]["parent"]
    return list(reversed(ops))
def xf(bone, pose):
    ch = chain(bone, pose); M = np.eye(4)
    for n in ch:
        r = pose.get(n)
        if r:
            p = np.array(P["bones"][n]["pivot"]); R = np.eye(4); R[:3, :3] = rotm(*r); Tm = np.eye(4); Tm[:3, 3] = p; Ti = np.eye(4); Ti[:3, 3] = -p; M = M @ Tm @ R @ Ti
    return M
def render(rot, pose=None, W=864, H=1152, cx=431.0, bg=(224, 224, 224)):
    pose = pose or {}; img = np.zeros((H, W, 3), np.uint8); img[:] = bg; zb = np.full((H, W), -1e9); r = math.radians(rot); cs, sn = math.cos(r), math.sin(r)
    def proj(p):
        x, y, z = p; xr = x * cs + z * sn; zr = -x * sn + z * cs; return (cx - xr * UPX, BOT - y * UPX, -zr)
    cache = {}
    for c in P["cubes"]:
        M = cache.setdefault(c["bone"], xf(c["bone"], pose)); (x0, y0, z0), (x1, y1, z1) = c["from"], c["to"]; V = {}
        for ix, X in enumerate((x0, x1)):
            for iy, Y in enumerate((y0, y1)):
                for iz, Z in enumerate((z0, z1)): V[(ix, iy, iz)] = proj((M @ np.array([X, Y, Z, 1.0]))[:3])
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
                z = l1 * az + l2 * bz + l3 * cz; ui = np.clip(u.astype(int), 0, T.shape[1] - 1); vi = np.clip(v.astype(int), 0, T.shape[0] - 1); px = T[vi, ui]
                sub = zb[ya:yb, xa:xb]; ok = ins & (z > sub) & (px[..., 3] > 128); sub[ok] = z[ok]; img[ya:yb, xa:xb][ok] = px[..., :3][ok]
    return Image.fromarray(img), zb > -1e8
def refmask():
    A = np.asarray(REF).astype(float); bg = np.array([A[5, 5], A[5, 858], A[1140, 5], A[1140, 858]]).mean(0); m = np.abs(A - bg).max(-1) > 40
    m = nd.binary_closing(m, iterations=3); lab, n = nd.label(m); s = nd.sum(m, lab, range(1, n + 1)); return nd.binary_fill_holes(lab == 1 + int(np.argmax(s)))
POSES = {"reposo": {}, "caminar": {"brazo_der": (35, 0, 0), "brazo_izq": (-35, 0, 0), "antebrazo_der": (-15, 0, 0), "antebrazo_izq": (-5, 0, 0), "pierna_der": (-28, 0, 0), "pierna_izq": (28, 0, 0), "pie_izq": (8, 0, 0),
                    "cabeza": (0, 20, 0), "mechon_1_der": (8, 0, 0), "mechon_1_izq": (-8, 0, 0), "capa": (6, 0, 0)}}
if __name__ == "__main__":
    f, m = render(0); f.save(f"{out}/Satella_frente.png"); rm = refmask()
    inter = (m & rm).sum(); union = (m | rm).sum(); print("IoU silueta frente:", round(inter / union, 3))
    s = Image.new("RGB", (864 * 2 + 20, 1152), (255, 255, 255)); s.paste(REF, (0, 0)); s.paste(f, (884, 0)); s.save(f"{out}/Comparacion_frente.png")
    for n, r in (("trasera", 180), ("perfil_derecho", -90), ("perfil_izquierdo", 90), ("tres_cuartos", 35)): render(r)[0].save(f"{out}/Satella_{n}.png")
    render(35, POSES["caminar"])[0].save(f"{out}/Satella_pose_caminar.png"); render(0, {"cabeza": (0, 30, 0), "brazo_der": (-60, 0, 25), "antebrazo_der": (-70, 0, 0)})[0].save(f"{out}/Satella_pose_gesto.png")
