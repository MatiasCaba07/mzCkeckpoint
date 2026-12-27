#!/usr/bin/env python3
"""Vista previa por software (ortografica, sin iluminacion) de la malla + comparacion con la hoja de referencia.
Uso (desde la raiz): python3 tools/satella_malla/vista_previa.py <textura.png> <salida_dir>. Orientacion identica a Blockbench (frente al norte, +x a la izquierda de la pantalla vista de frente)."""
import json, numpy as np, math, sys
from PIL import Image, ImageDraw
tex = np.asarray(Image.open(sys.argv[1]).convert("RGB")); out = sys.argv[2]
M = json.load(open("/tmp/malla_prev.json"))["meshes"]; REF = Image.open("tools/satella_referencia.png").convert("RGB")
U, Y0 = 13.28, 148.3
def render(rot, box, cx, sc=U, bg=(28, 22, 40), ytop_px=None):
    W, H = box; img = np.zeros((H, W, 3), np.uint8); img[:] = bg; zb = np.full((H, W), -1e9); r = math.radians(rot); cs, sn = math.cos(r), math.sin(r)
    def proj(p):
        x, y, z = p; xr = x * cs + z * sn; zr = -x * sn + z * cs; return (cx - xr * sc, ytop_px + (35 - y) * sc, -zr)
    for m in M:
        V = {k: proj(v) for k, v in m["v"].items()}
        for vs, uvs in m["f"]:
            P = [V[v] for v in vs]; xs = [p[0] for p in P]; ys = [p[1] for p in P]
            x0, x1 = int(max(0, min(xs))), int(min(W - 1, max(xs))) + 1; y0, y1 = int(max(0, min(ys))), int(min(H - 1, max(ys))) + 1
            if x1 <= x0 or y1 <= y0: continue
            (ax, ay, az), (bx, by, bz), (cx_, cy, cz) = P; d = (by - cy) * (ax - cx_) + (cx_ - bx) * (ay - cy)
            if abs(d) < 1e-9: continue
            gx, gy = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5)
            l1 = ((by - cy) * (gx - cx_) + (cx_ - bx) * (gy - cy)) / d; l2 = ((cy - ay) * (gx - cx_) + (ax - cx_) * (gy - cy)) / d; l3 = 1 - l1 - l2
            ins = (l1 >= 0) & (l2 >= 0) & (l3 >= 0)
            if not ins.any(): continue
            z = l1 * az + l2 * bz + l3 * cz; u = l1 * uvs[0][0] + l2 * uvs[1][0] + l3 * uvs[2][0]; v = l1 * uvs[0][1] + l2 * uvs[1][1] + l3 * uvs[2][1]
            ui = np.clip(u.astype(int), 0, 511); vi = np.clip(v.astype(int), 0, 511); sub = zb[y0:y1, x0:x1]; ok = ins & (z > sub)
            sub[ok] = z[ok]; img[y0:y1, x0:x1][ok] = tex[vi[ok], ui[ok]]
    return Image.fromarray(img)
views = {"frente": (0, (190, 490), 95, (370, 140, 560, 630)), "lateral": (-90, (160, 490), 97, (540, 140, 700, 630)), "trasera": (180, (190, 490), 95, (700, 140, 890, 630))}
sheet = Image.new("RGB", (190 * 3 * 2 + 80, 2 * 490 * 1 + 60), (14, 10, 22)); d = ImageDraw.Draw(sheet); x = 10
for name, (rot, box, cx, crop) in views.items():
    mine = render(rot, box, cx, ytop_px=Y0 - 140); ref = REF.crop(crop)
    mine.save(f"{out}/Satella_{name}.png")
    sheet.paste(ref.resize((box[0] * 2, box[1] * 1)) if False else ref, (x, 30)); sheet.paste(mine, (x, 30 + 490 + 10))
    d.text((x, 8), f"{name}: referencia (arriba) / modelo (abajo)", fill=(220, 210, 240)); x += box[0] + 20
sheet.crop((0, 0, x, 1040)).save(f"{out}/Comparacion_cuerpo.png")
# rostro: primer plano de la hoja vs modelo (cabeza)
ref = REF.crop((895, 20, 1135, 340)).resize((480, 640), Image.NEAREST)
sc = 26.9 * 2; head = render(0, (480, 640), 240 + 0, sc=sc, ytop_px=(31.7 - 20) * 2)
face = Image.new("RGB", (990, 640)); face.paste(ref, (0, 0)); face.paste(head, (510, 0)); face.save(f"{out}/Comparacion_rostro.png"); head.save(f"{out}/Satella_rostro.png")
