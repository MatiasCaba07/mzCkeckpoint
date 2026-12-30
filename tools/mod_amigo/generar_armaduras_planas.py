#!/usr/bin/env python3
"""Convierte los modelos 3D de doncella, Emilia y Reinhard (OutfitLayouts.java) a texturas de armadura normal 64x32,
como la ropa de Subaru, para que se muevan con el personaje. Las cajas que sobresalen (falda, adornos) se pintan
sobre el torso o las piernas. Uso: python3 tools/mod_amigo/generar_armaduras_planas.py"""
import json, pathlib, re
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/mzcheckpoint"
LAYOUTS = (ROOT / "src/main/java/com/mzcheckpoint/client/outfit/OutfitLayouts.java").read_text(encoding="utf-8")

# destino en la textura 64x32: (u, v, ancho, alto, fondo, y superior de la caja en el modelo)
HEAD, BODY, ARM, LEG = (0, 0, 8, 8, 8, -8), (16, 16, 8, 12, 4, 0), (40, 16, 4, 12, 4, -2), (0, 16, 4, 12, 4, 0)


def parts(name):
    block = re.search(r"static final Part\[\] %s = \{(.*?)\n    \};" % name, LAYOUTS, re.S).group(1)
    out = {}
    for line in block.split("\n"):
        m = re.search(r'new Part\("(\w+)", "(\w*)", [^,]+F, ([^,]+)F,', line)
        if not m:
            continue
        cubes = [dict(u=int(c[0]), v=int(c[1]), y=float(c[3]), w=round(float(c[5])), h=round(float(c[6])),
                      d=round(float(c[7])), g=float(c[8]), mirror=c[9] == "true")
                 for c in re.findall(r"new Cube\((\d+), (\d+), (\S+?)F, (\S+?)F, (\S+?)F, (\S+?)F, (\S+?)F, (\S+?)F, (\S+?)F, (\w+)\)", line)]
        out[m.group(1)] = dict(parent=m.group(2), py=float(m.group(3)), cubes=cubes)
    return out


def cubes_of(model, name):
    """Cajas de una parte y de sus hijas (las hijas con su pivote sumado; se ignora su rotacion)."""
    found = list(model.get(name, {}).get("cubes", []))
    for p in model.values():
        if p["parent"] == name:
            found += [dict(c, y=c["y"] + p["py"]) for c in p["cubes"]]
    return sorted(found, key=lambda c: c["g"])


def faces(c):
    u, v, w, h, d = c["u"], c["v"], c["w"], c["h"], c["d"]
    f = {"front": (u + d, v + d, w, h), "back": (u + 2 * d + w, v + d, w, h),
         "right": (u, v + d, d, h), "left": (u + d + w, v + d, d, h),
         "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d)}
    if c["mirror"]:
        f["right"], f["left"] = f["left"], f["right"]
    return f


def crop(src, box, mirror):
    u, v, w, h = box
    if w <= 0 or h <= 0:
        return None
    img = src.crop((u, v, u + w, v + h))
    return img.transpose(Image.FLIP_LEFT_RIGHT) if mirror else img


def paint(tex, src, cubes, dest, half=False):
    """Pinta las cajas sobre una caja de destino. half: de una pieza de torso (falda) solo la mitad derecha, sobre una pierna."""
    du, dv, dw, dh, dd, top = dest
    where = {"front": (du + dd, dv + dd, dw), "back": (du + 2 * dd + dw, dv + dd, dw),
             "right": (du, dv + dd, dd), "left": (du + dd + dw, dv + dd, dd)}
    for c in cubes:
        offset = round(c["y"] - top)
        if dest == HEAD and offset < 0:     # diadema y adornos que sobresalen por arriba: se bajan para que se vean
            offset = 0
        first, last = max(0, offset), min(dh, offset + c["h"])
        for side, box in faces(c).items():
            if side in ("top", "bottom"):
                edge = offset if side == "top" else offset + c["h"] - dh
                if edge == 0 and c["w"] == dw and c["d"] == dd and not half:
                    img = crop(src, box, c["mirror"])
                    if img:
                        tex.alpha_composite(img, (du + dd + (0 if side == "top" else dw), dv))
                continue
            img = crop(src, box, c["mirror"])
            if img is None or last <= first:
                continue
            tu, tv, tw = where[side]
            if half and side in ("front", "back"):
                img = img.resize((tw * 2, img.height), Image.NEAREST)
                img = img.crop((0, 0, tw, img.height) if side == "front" else (tw, 0, tw * 2, img.height))
            else:
                img = img.resize((tw, img.height), Image.NEAREST)
            tex.alpha_composite(img.crop((0, first - offset, tw, last - offset)), (tu, tv + first))


for name in ("maid", "emilia", "reinhard"):
    model = parts(name.upper())
    src = Image.open(ASSETS / f"textures/entity/outfit/{name}.png").convert("RGBA")
    outer, legs = Image.new("RGBA", (64, 32)), Image.new("RGBA", (64, 32))
    body = cubes_of(model, "body")
    # lo que cuelga por debajo de la cintura, visto desde la pierna (la cintura es y = 12)
    skirt = [dict(c, y=c["y"] - 12) for c in body if c["y"] + c["h"] > 12]
    paint(outer, src, cubes_of(model, "head"), HEAD)
    paint(outer, src, body, BODY)
    paint(outer, src, cubes_of(model, "right_arm"), ARM)
    if "right_shoe" in model:
        paint(outer, src, cubes_of(model, "right_shoe"), LEG)
        paint(legs, src, cubes_of(model, "right_leg"), LEG)
        paint(legs, src, skirt, LEG, half=True)
    else:                                   # Emilia: sin pantalon; sus botas son las piernas
        paint(outer, src, cubes_of(model, "right_leg"), LEG)
        paint(outer, src, skirt, LEG, half=True)
    for layer, img in (("humanoid", outer), ("humanoid_leggings", legs)):
        img.save(ASSETS / f"textures/entity/equipment/{layer}/outfit_{name}.png")
    asset = {"layers": {l: [{"texture": f"mzcheckpoint:outfit_{name}"}] for l in ("humanoid", "humanoid_leggings")}}
    (ASSETS / f"equipment/outfit_{name}.json").write_text(json.dumps(asset, indent=2) + "\n", encoding="utf-8")
    print(name, "listo")
