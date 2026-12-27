#!/usr/bin/env python3
"""Satella (v. voxel): modelo de CUBOS para Blockbench reproducido de la imagen tools/satella_referencia_2.png (render Minecraft frontal).
Proceso: (1) silueta por umbral contra el fondo; (2) cajas por partes (cabeza, capucha por tramos, mechones, capelo, brazos, torso, vestido, capa, botas)
con los limites medidos en la imagen; (3) la cara frontal de cada caja se muestrea de la imagen (promedio por texel); las demas caras usan el color medio.
LIMITE: la imagen solo muestra el frente: espalda y costados son una extrapolacion (color medio), no una reproduccion.
Salida: Satella_voxel.bbmodel + Satella_voxel_textura.png (+ /tmp/voxel_prev.json para la vista previa)."""
import numpy as np, json, uuid, base64, io, sys
from PIL import Image
import scipy.ndimage as nd

IM = Image.open("tools/satella_referencia_2.png").convert("RGB"); A = np.asarray(IM).astype(float)
bg = np.array([A[5, 5], A[5, 858], A[1140, 5], A[1140, 858]]).mean(0)
mask = np.abs(A - bg).max(-1) > 40
mask = nd.binary_closing(mask, iterations=3); lab, n = nd.label(mask); sizes = nd.sum(mask, lab, range(1, n + 1)); mask = lab == (1 + int(np.argmax(sizes)))
mask = nd.binary_fill_holes(mask)
ys = np.where(mask.any(1))[0]; TOP, BOT = int(ys.min()), int(ys.max())
UPX = (BOT - TOP) / 42.0              # 42 unidades (1/16 de bloque) de alto = 2,6 bloques; proporciones tal cual la imagen
CX = 431.0; K = 6                     # K texels por unidad
TEXPX = UPX / K
def ext(y0, y1):
    rows = mask[int(y0):int(y1)]; L = [np.where(r)[0].min() for r in rows if r.any()]; R = [np.where(r)[0].max() for r in rows if r.any()]
    return float(np.median(L)), float(np.median(R))
def ux(px): return -(px - CX) / UPX            # +x = izquierda de la imagen (Blockbench mirando al norte)
def uy(py): return (BOT - py) / UPX
LAV_MASK = None

boxes = []        # dict(name, grp, px=(x0,x1,y0,y1), z=(z0,z1), kind, side_color)
def add(name, grp, px, z, kind="dark", alpha=False, side=None): boxes.append(dict(name=name, grp=grp, px=px, z=z, kind=kind, alpha=alpha, side=side))
zu = lambda a, b: (a, b)
# CABEZA (cubo de 176 px de ancho = 8 unidades de cabeza)
HX0, HX1, HY0, HY1 = 332, 512, 170, 345
add("cabeza", "Cabeza", (HX0, HX1, HY0, HY1), zu(-3.6, 3.6), "head", side="hair")
# CAPUCHA / PELO por tramos (siluetas medidas); parte alta cubre toda la anchura, parte baja solo los costados de la cabeza
y = TOP
while y < HY0:
    y1 = min(HY0, y + 25); l, r = ext(y, y1); add(f"capucha_{int(y)}", "Capucha", (l, r + 1, y, y1), zu(-4.4, 4.4)); y = y1
y = HY0
while y < 350:
    y1 = min(350, y + 30); l, r = ext(y, y1)
    add(f"capucha_izq_{int(y)}", "Capucha", (l, HX0, y, y1), zu(-4.4, 4.4)); add(f"capucha_der_{int(y)}", "Capucha", (HX1, r + 1, y, y1), zu(-4.4, 4.4)); y = y1
# CAPELO (hombros) y CAPA
l, r = ext(350, 385); add("capelo", "Capa", (l, r + 1, 350, 385), zu(-2.9, 2.9))
ARM_L, ARM_R = (218, 308), (556, 646)
y = 385
while y < 705:
    y1 = min(705, y + 40); l, r = ext(y, y1)
    if ARM_L[0] - l > 4: add(f"capa_izq_{int(y)}", "Capa", (l, ARM_L[0], y, y1), zu(0.0, 1.8))
    if r - ARM_R[1] > 4: add(f"capa_der_{int(y)}", "Capa", (ARM_R[1], r + 1, y, y1), zu(0.0, 1.8))
    y = y1
DRESS = [(612, 705, 318, 546), (705, 800, 305, 560), (800, 900, 295, 568), (900, 985, 285, 578), (985, 1012, 232, 632)]
for (ya, yb, dl, dr) in DRESS:
    l, r = ext(ya, yb)
    if dl - l > 4: add(f"capa_izq_{ya}", "Capa", (l, dl, ya, yb), zu(0.0, 1.8))
    if r - dr > 4: add(f"capa_der_{ya}", "Capa", (dr, r + 1, ya, yb), zu(0.0, 1.8))
# BRAZOS (mismo ancho de 88 px; la mano pálida sale del mismo cubo)
add("brazo_izq", "Brazos", (ARM_L[0], ARM_L[1], 385, 712), zu(-2.2, 2.2), "arm", side="dark"); add("brazo_der", "Brazos", (ARM_R[0], ARM_R[1], 385, 712), zu(-2.2, 2.2), "arm", side="dark")
# TORSO y VESTIDO
add("torso", "Vestido", (308, 556, 345, 612), zu(-2.4, 2.4), "dark")
for (ya, yb, dl, dr) in DRESS:
    z = 2.4 + 1.3 * (ya - 612) / 400.0
    add(f"vestido_{ya}", "Vestido", (dl, dr, ya, yb), zu(-z, z))
# BOTAS
add("bota_izq", "Botas", (298, 416, 1012, BOT + 1), zu(-2.8, 2.4)); add("bota_der", "Botas", (445, 556, 1012, BOT + 1), zu(-2.8, 2.4))
# MECHONES lavanda (planos finos con alfa por color)
for nm, rect in (("mechon_izq", (312, 348, 250, 525)), ("mechon_der", (516, 552, 250, 525)), ("mechon_izq_b", (300, 332, 520, 722)), ("mechon_der_b", (532, 566, 520, 722)),
                 ("mechon_izq_c", (228, 296, 700, 815)), ("mechon_der_c", (566, 604, 700, 815))):
    add(nm, "Cabello", (rect[0], rect[1], rect[2], rect[3]), zu(-4.9, -4.5), "hair", alpha=True)

# ---- atlas ----
ATL = 1024; atlas = np.zeros((ATL, ATL, 4), np.uint8)
def lav_alpha(rgb):
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    return ((b - r >= 7) & (rgb.mean(-1) > 128) & (r < 236) & (b > g)).astype(float) * 255
SW = 0                                 # swatches: fila superior 16 px de alto
x = y = rowh = 0; sw_x = 0
placed = []
for b in boxes:
    x0, x1, y0, y1 = b["px"]; w = max(1, round((x1 - x0) / TEXPX)); h = max(1, round((y1 - y0) / TEXPX))
    sub = np.asarray(IM.resize((w, h), Image.BOX, box=(x0, y0, x1, y1))).astype(float)
    if b["alpha"]:
        a = lav_alpha(np.asarray(IM.resize((w * 3, h * 3), Image.BOX, box=(x0, y0, x1, y1))).astype(float)); a = a.reshape(h, 3, w, 3).mean((1, 3)); a = np.where(a > 110, 255, 0)
    else: a = np.full((h, w), 255.)
    b["tex"] = (sub, a, w, h)
    if b["alpha"] and (a > 0).any(): m = a > 0; b["mean"] = sub[m].mean(0)
    else: b["mean"] = sub.reshape(-1, 3).mean(0)
SWH = 16
ATLY = SWH + 2
order = sorted(range(len(boxes)), key=lambda i: -boxes[i]["tex"][3])
for i in order:
    b = boxes[i]; sub, a, w, h = b["tex"]
    if x + w + 1 > ATL: x = 0; y += rowh + 1; rowh = 0
    b["uv"] = (x, ATLY + y, w, h); atlas[ATLY + y:ATLY + y + h, x:x + w, :3] = np.clip(sub, 0, 255).astype(np.uint8); atlas[ATLY + y:ATLY + y + h, x:x + w, 3] = a.astype(np.uint8)
    x += w + 1; rowh = max(rowh, h)
assert ATLY + y + rowh < ATL, ATLY + y + rowh
HAIRC = np.array([26, 24, 30.]); DARKC = np.array([30, 28, 36.])
for k, b in enumerate(boxes):                     # un swatch de 4x4 por caja (color de los lados)
    col = {"hair": HAIRC, "dark": DARKC}.get(b["side"], None) if b["side"] else None
    if col is None: col = DARKC          # espalda y costados: negro (la imagen solo muestra el frente)
    sx, sy = (k * 5) % ATL, (k * 5) // ATL * 5
    atlas[sy:sy + 4, sx:sx + 4, :3] = np.clip(col, 0, 255).astype(np.uint8); atlas[sy:sy + 4, sx:sx + 4, 3] = 0 if b["alpha"] else 255; b["sw"] = (sx + 1, sy + 1, sx + 3, sy + 3)
assert (len(boxes) * 5) // ATL * 5 + 4 <= SWH

# ---- bbmodel ----
elements = []; groups = {}; tri_prev = []
for b in boxes:
    x0, x1, y0, y1 = b["px"]; z0, z1 = b["z"]
    xa, xb = sorted((ux(x0), ux(x1))); ya, yb = uy(y1), uy(y0)
    u0, v0, w, h = b["uv"]; sw = list(b["sw"])
    fr = {"north": {"uv": [u0, v0, u0 + w, v0 + h], "texture": 0}}
    for f in ("east", "west", "south", "up", "down"): fr[f] = {"uv": sw, "texture": 0}
    uid = str(uuid.uuid4()); groups.setdefault(b["grp"], []).append(uid)
    elements.append({"name": b["name"], "type": "cube", "uuid": uid, "box_uv": False, "rescale": False, "locked": False, "export": True, "color": 0,
                     "from": [round(xa, 3), round(ya, 3), round(z0, 3)], "to": [round(xb, 3), round(yb, 3), round(z1, 3)], "origin": [0, 0, 0], "rotation": [0, 0, 0], "faces": fr})
outliner = [{"name": g, "origin": [0, 0, 0], "color": 0, "uuid": str(uuid.uuid4()), "export": True, "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "children": ids} for g, ids in groups.items()]
im = Image.fromarray(atlas, "RGBA"); buf = io.BytesIO(); im.save(buf, "PNG"); im.save("Satella_voxel_textura.png")
out = {"meta": {"format_version": "4.10", "model_format": "free", "box_uv": False}, "name": "Satella", "model_identifier": "satella", "visible_box": [1, 1, 0], "variable_placeholders": "",
       "resolution": {"width": ATL, "height": ATL}, "elements": elements, "outliner": outliner,
       "textures": [{"path": "", "name": "satella.png", "folder": "", "namespace": "", "id": "0", "width": ATL, "height": ATL, "uv_width": ATL, "uv_height": ATL, "particle": False, "render_mode": "default",
                     "render_sides": "auto", "frame_time": 1, "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False, "visible": True, "internal": True, "saved": True,
                     "uuid": str(uuid.uuid4()), "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}]}
json.dump(out, open("Satella_voxel.bbmodel", "w"))
json.dump({"cubes": [{"name": e["name"], "from": e["from"], "to": e["to"], "faces": e["faces"]} for e in elements], "tex": "Satella_voxel_textura.png"}, open("/tmp/voxel_prev.json", "w"))
print(len(boxes), "cubos; alto px", BOT - TOP, "px/u", round(UPX, 2))
