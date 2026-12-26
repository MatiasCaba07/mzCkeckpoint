#!/usr/bin/env python3
"""Exporta Satella a Blockbench (.bbmodel) desde SatellaLayout.java + satella.png (mismo modelo y UV que el mod).
Orientacion: frente al norte (-z), alto en y (pies en 0). Uso: python3 tools/exportar_bbmodel.py [salida.bbmodel]"""
import re, json, uuid, base64, sys
src = open("src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java").read()
K = int(re.search(r"K = (\d+);", src).group(1)); TEX = int(re.search(r"TEX = (\d+);", src).group(1))
H = float(re.search(r"FEET_Y = ([\d.]+)F", src).group(1)) / K
P = re.findall(r'new Part\("(\w+)", "(\w*)", (\d+), (\d+), ' + ", ".join([r"([-\d.]+)F"] * 9), src)
piv = {}; els = []; groups = []
b64 = base64.b64encode(open("src/main/resources/assets/mzcheckpoint/textures/entity/satella.png", "rb").read()).decode()
for n, par, u, v, ox, oy, oz, w, h, d, px, py, pz in P:
    u, v = int(u), int(v); ox, oy, oz, w, h, d, px, py, pz = [float(t) / K for t in (ox, oy, oz, w, h, d, px, py, pz)]
    pp = piv[par] if par else (0, 0, 0); piv[n] = (pp[0] + px, pp[1] + py, pp[2] + pz); X, Y, Z = piv[n]
    x0, x1, y0, y1, z0, z1 = X + ox, X + ox + w, Y + oy, Y + oy + h, Z + oz, Z + oz + d
    wt, ht, dt = round(w * K), round(h * K), round(d * K)
    reg = {"up": (u + dt, v, wt, dt), "down": (u + dt + wt, v, wt, dt), "east": (u, v + dt, dt, ht), "north": (u + dt, v + dt, wt, ht),
           "west": (u + dt + wt, v + dt, dt, ht), "south": (u + 2 * dt + wt, v + dt, wt, ht)}
    faces = {k: {"uv": [a, b, a + c, b + e], "texture": 0} for k, (a, b, c, e) in reg.items()}
    uid = str(uuid.uuid4())
    els.append({"name": n, "type": "cube", "uuid": uid, "box_uv": False, "rescale": False, "locked": False, "export": True, "color": 0,
                "from": [-x1, H - y1, z0], "to": [-x0, H - y0, z1], "origin": [-X, H - Y, Z], "rotation": [0, 0, 0], "faces": faces})
out = {"meta": {"format_version": "4.10", "model_format": "free", "box_uv": False}, "name": "Satella", "model_identifier": "satella",
       "visible_box": [1, 1, 0], "variable_placeholders": "", "resolution": {"width": TEX, "height": TEX}, "elements": els,
       "outliner": [e["uuid"] for e in els],
       "textures": [{"path": "", "name": "satella.png", "folder": "", "namespace": "", "id": "0", "width": TEX, "height": TEX, "uv_width": TEX, "uv_height": TEX,
                     "particle": False, "render_mode": "default", "render_sides": "auto", "frame_time": 1, "frame_order_type": "loop", "frame_order": "",
                     "frame_interpolate": False, "visible": True, "internal": True, "saved": True, "uuid": str(uuid.uuid4()), "source": "data:image/png;base64," + b64}]}
o = sys.argv[1] if len(sys.argv) > 1 else "Satella.bbmodel"
json.dump(out, open(o, "w")); print(o, len(els), "cubos")
