#!/usr/bin/env python3
"""A partir de modelos_amigo.json (extraer_modelos.py) genera un .bbmodel por modelo (box UV de Blockbench, jerarquia de grupos, animacion 'caminar' igual a la del mod),
copia texturas/sonidos/items y dibuja una vista previa por software para comprobar la extraccion.
Uso: python3 exportar_bbmodels.py <modelos.json> <dir_jar_extraido> <salida_dir>"""
import json, sys, os, uuid, base64, io, math, shutil, glob
import numpy as np
from PIL import Image
js, jar, out = sys.argv[1:4]; D = json.load(open(js)); H = 24.0
TEX = {"rem": "rem", "ram": "ram", "emilia": "emilia", "emilia_outfit": "emiliaoutfit", "maid_outfit": "maidoutfit", "reinhard": "reinhard", "reinhard_armor": "reinhard",
       "satella": "satella", "subaru": "subaru", "subaru_armor": "subaru"}
os.makedirs(out + "/modelos", exist_ok=True); os.makedirs(out + "/texturas", exist_ok=True); os.makedirs(out + "/vistas", exist_ok=True)
def deg(r): return r * 180 / math.pi
def absolute(parts):
    piv = {"root": (0, 0, 0)}
    for p in parts: pp = piv[p["parent"]]; piv[p["name"]] = (pp[0] + p["pos"][0], pp[1] + p["pos"][1], pp[2] + p["pos"][2])
    return piv
def bbmodel(key):
    m = D[key]; parts = m["parts"]; piv = absolute(parts); tex = TEX[key]; png = open(f"{jar}/assets/hah_ueuh/textures/entities/{tex}.png", "rb").read()
    gid = {p["name"]: str(uuid.uuid4()) for p in parts}; els = {}; children = {p["name"]: [] for p in parts}
    for p in parts:
        X, Y, Z = piv[p["name"]]
        for i, c in enumerate(p["cubes"]):
            x, y, z, w, h, d = c["box"]; g = c["g"]; uid = str(uuid.uuid4())
            e = {"name": f"{p['name']}_{i}", "type": "cube", "uuid": uid, "box_uv": True, "rescale": False, "locked": False, "export": True, "color": 0, "inflate": g,
                 "from": [round(-(X + x + w), 4), round(H - (Y + y + h), 4), round(Z + z, 4)], "to": [round(-(X + x), 4), round(H - (Y + y), 4), round(Z + z + d, 4)],
                 "origin": [round(-X, 4), round(H - Y, 4), round(Z, 4)], "rotation": [0, 0, 0], "uv_offset": [c["u"], c["v"]], "mirror_uv": bool(c["mirror"]),
                 "faces": {f: {"uv": [0, 0, 0, 0], "texture": 0} for f in ("north", "east", "south", "west", "up", "down")}}
            els[uid] = e; children[p["name"]].append(uid)
    def grp(p):
        X, Y, Z = piv[p["name"]]; rx, ry, rz = p["rot"]
        return {"name": p["name"], "origin": [round(-X, 4), round(H - Y, 4), round(Z, 4)], "rotation": [round(-deg(rx), 3), round(-deg(ry), 3), round(deg(rz), 3)], "color": 0,
                "uuid": gid[p["name"]], "export": True, "isOpen": True, "locked": False, "visibility": True, "autouv": 0,
                "children": [grp(q) for q in parts if q["parent"] == p["name"]] + children[p["name"]]}
    outl = [grp(p) for p in parts if p["parent"] == "root"]
    # animacion 'caminar' = misma formula que setupAnim del mod (brazos/piernas oscilan en x; aqui con un solo periodo y amplitud 0.8 rad)
    names = {p["name"] for p in parts}; ph = lambda t, off=0: math.cos(2 * math.pi * t + off) * 0.8; anims = []
    def kf(n, f):
        return {"name": n, "type": "bone", "keyframes": [{"channel": "rotation", "data_points": [{"x": str(round(-deg(f(t)), 3)), "y": "0", "z": "0"}], "uuid": str(uuid.uuid4()), "time": t, "color": -1, "interpolation": "catmullrom"} for t in (0, .25, .5, .75, 1.0)]}
    an = {}
    for nm, f in (("right_arm", lambda t: ph(t, math.pi)), ("left_arm", lambda t: ph(t)), ("left_leg", lambda t: -ph(t)), ("right_leg", lambda t: ph(t))):
        if nm in names: an[gid[nm]] = kf(nm, f)
    if an: anims.append({"uuid": str(uuid.uuid4()), "name": "caminar", "loop": "loop", "override": False, "length": 1.0, "snapping": 24, "selected": False, "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "", "animators": an})
    return {"meta": {"format_version": "4.10", "model_format": "free", "box_uv": True}, "name": key, "model_identifier": key, "visible_box": [1, 1, 0], "variable_placeholders": "",
            "resolution": {"width": 128, "height": 128}, "elements": list(els.values()), "outliner": outl, "animations": anims,
            "textures": [{"path": "", "name": tex + ".png", "folder": "", "namespace": "", "id": "0", "width": 128, "height": 128, "uv_width": 128, "uv_height": 128, "particle": False, "render_mode": "default",
                          "render_sides": "auto", "frame_time": 1, "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False, "visible": True, "internal": True, "saved": True,
                          "uuid": str(uuid.uuid4()), "source": "data:image/png;base64," + base64.b64encode(png).decode()}]}
# ---- vista previa por software (ortografica; cajas con UV de Minecraft, espejo, inflado, jerarquia con rotaciones Z-Y-X)
def rotm(rx, ry, rz):
    X = np.array([[1, 0, 0], [0, math.cos(rx), -math.sin(rx)], [0, math.sin(rx), math.cos(rx)]]); Y = np.array([[math.cos(ry), 0, math.sin(ry)], [0, 1, 0], [-math.sin(ry), 0, math.cos(ry)]])
    Z = np.array([[math.cos(rz), -math.sin(rz), 0], [math.sin(rz), math.cos(rz), 0], [0, 0, 1]]); return Z @ Y @ X
def preview(key, yaw, S=14, W=420, Hh=760):
    m = D[key]; parts = {p["name"]: p for p in m["parts"]}; T = np.asarray(Image.open(f"{jar}/assets/hah_ueuh/textures/entities/{TEX[key]}.png").convert("RGBA"))
    img = np.full((Hh, W, 3), 200, np.uint8); zb = np.full((Hh, W), -1e9); mats = {}
    def M(n):
        if n == "root": return np.eye(4)
        if n in mats: return mats[n]
        p = parts[n]; A = np.eye(4); A[:3, :3] = rotm(*p["rot"]); A[:3, 3] = p["pos"]; mats[n] = M(p["parent"]) @ A; return mats[n]
    a = math.radians(yaw); cs, sn = math.cos(a), math.sin(a)
    def proj(v): x, y, z = v; xr = x * cs + z * sn; zr = -x * sn + z * cs; return (W / 2 + xr * S, Hh - 40 - (24 - y) * S, -zr)
    for p in m["parts"]:
        Mp = M(p["name"])
        for c in p["cubes"]:
            x, y, z, w, h, d = c["box"]; g = c["g"]; u, v = c["u"], c["v"]; wi, hi, di = int(w), int(h), int(d); mir = c["mirror"]
            x0, x1, y0, y1, z0, z1 = x - g, x + w + g, y - g, y + h + g, z - g, z + d + g
            def P(ix, iy, iz): return proj((Mp @ np.array([(x0, x1)[ix], (y0, y1)[iy], (z0, z1)[iz], 1.0]))[:3])
            # cara: (esquinas, origen u/v en la textura, ancho, alto, eje u, eje v) ; esquinas en orden: (u0,v0),(u1,v0),(u1,v1),(u0,v1)
            F = {"north": ((0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0), (u + di, v + di, wi, hi)), "south": ((1, 0, 1), (0, 0, 1), (0, 1, 1), (1, 1, 1), (u + 2 * di + wi, v + di, wi, hi)),
                 "west": ((0, 0, 1), (0, 0, 0), (0, 1, 0), (0, 1, 1), (u, v + di, di, hi)), "east": ((1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 1, 0), (u + di + wi, v + di, di, hi)),
                 "up": ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0), (u + di, v, wi, di)), "down": ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1), (u + di + wi, v, wi, di))}
            for fn, (c0, c1, c2, c3, (fu, fv, fw, fh)) in F.items():
                fn2 = fn
                if mir and fn in ("west", "east"):
                    fn2 = "east" if fn == "west" else "west"; fu, fv, fw, fh = F[fn2][4]
                quad = [P(*c0), P(*c1), P(*c2), P(*c3)]; uvq = [(fu, fv), (fu + fw, fv), (fu + fw, fv + fh), (fu, fv + fh)]
                if mir: uvq = [uvq[1], uvq[0], uvq[3], uvq[2]]
                for tri in ((0, 1, 2), (0, 2, 3)):
                    (ax, ay, az), (bx, by, bz), (cx, cy, cz) = [quad[i] for i in tri]; dd = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
                    if abs(dd) < 1e-9: continue
                    xs = [ax, bx, cx]; ys = [ay, by, cy]; xa, xb = int(max(0, min(xs))), int(min(W - 1, max(xs))) + 1; ya, yb = int(max(0, min(ys))), int(min(Hh - 1, max(ys))) + 1
                    if xb <= xa or yb <= ya: continue
                    gx, gy = np.meshgrid(np.arange(xa, xb) + .5, np.arange(ya, yb) + .5)
                    l1 = ((by - cy) * (gx - cx) + (cx - bx) * (gy - cy)) / dd; l2 = ((cy - ay) * (gx - cx) + (ax - cx) * (gy - cy)) / dd; l3 = 1 - l1 - l2; ins = (l1 >= 0) & (l2 >= 0) & (l3 >= 0)
                    if not ins.any(): continue
                    uu = [uvq[i] for i in tri]; uc = l1 * uu[0][0] + l2 * uu[1][0] + l3 * uu[2][0]; vc = l1 * uu[0][1] + l2 * uu[1][1] + l3 * uu[2][1]
                    zc = l1 * az + l2 * bz + l3 * cz; px = T[np.clip(vc.astype(int), 0, 127), np.clip(uc.astype(int), 0, 127)]
                    sub = zb[ya:yb, xa:xb]; ok = ins & (zc > sub) & (px[..., 3] > 128); sub[ok] = zc[ok]; img[ya:yb, xa:xb][ok] = px[..., :3][ok]
    return Image.fromarray(img)
for key in D:
    json.dump(bbmodel(key), open(f"{out}/modelos/{key}.bbmodel", "w"))
    vs = [preview(key, a) for a in (0, 35, 90, 180)]; s = Image.new("RGB", (420 * 4, 760)); [s.paste(v, (i * 420, 0)) for i, v in enumerate(vs)]; s.save(f"{out}/vistas/{key}.png")
for f in glob.glob(f"{jar}/assets/hah_ueuh/textures/entities/*.png"): shutil.copy(f, f"{out}/texturas/")
for sub, dst in (("sounds", "sonidos"), ("textures/item", "items/texturas"), ("models/item", "items/modelos"), ("models/custom", "items/modelos_personalizados"), ("textures/models/armor", "armaduras_capa_vacia"), ("textures/block", "bloques")):
    os.makedirs(f"{out}/{dst}", exist_ok=True)
    for f in glob.glob(f"{jar}/assets/hah_ueuh/{sub}/*"): shutil.copy(f, f"{out}/{dst}/")
shutil.copy(f"{jar}/assets/hah_ueuh/sounds.json", f"{out}/sonidos/sounds.json"); shutil.copy(f"{jar}/assets/hah_ueuh/lang/en_us.json", f"{out}/en_us.json")
print("listo", out)
