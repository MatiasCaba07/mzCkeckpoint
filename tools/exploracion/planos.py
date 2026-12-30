#!/usr/bin/env python3
"""Dibuja el plano visto desde arriba (norte arriba) de cada sitio de exploración a partir de su JSON.
Uso: python3 tools/exploracion/planos.py [carpeta_sitios] [carpeta_salida]
Lee solo los datos del sitio (coordenadas locales); no toca el mundo ni el juego."""
import json, sys, glob, os
from PIL import Image, ImageDraw, ImageFont

SRC = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/data/mzcheckpoint/explore/sites"
OUT = sys.argv[2] if len(sys.argv) > 2 else "docs/exploracion/planos"
S = 16  # px por bloque
F = lambda n: ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", n)
FB = lambda n: ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", n)
BG, GRID = (24, 26, 30), (40, 43, 50)
ROOM, LINK, STAIR = (86, 92, 104), (62, 68, 78), (96, 84, 60)
KIND = {"document": ((230, 200, 90), "D"), "object": ((110, 190, 230), "O"), "remains": ((210, 110, 110), "R")}

def level(y1):  # piso según la altura de suelo
    return 0 if y1 >= -1 else 1

def draw_site(d):
    global S
    boxes = [r["box"] for r in d["rooms"]] + [b for r in d["rooms"] for b in r.get("extra", [])] + [l["box"] for l in d["links"]] + [x["box"] for x in d["doors"]]
    xs = [b[0] for b in boxes] + [b[3] for b in boxes]; zs = [b[2] for b in boxes] + [b[5] for b in boxes]
    x0, x1, z0, z1 = min(xs) - 2, max(xs) + 2, min(zs) - 2, max(zs) + 2
    levels_n = len({level(b[1]) for b in boxes})
    S = max(5, min(16, 1500 // ((x1 - x0 + 1) * levels_n)))                        # large complexes: smaller blocks so the image stays usable
    R = max(3, min(9, S // 2 + 1))
    low = min(b[1] for b in boxes)
    W, H = (x1 - x0 + 1) * S, (z1 - z0 + 1) * S
    levels = sorted({level(b[1]) for b in boxes})
    pw, ph = W + 40, H + 70
    legend_lines = []
    clue_no = {c["id"]: i + 1 for i, c in enumerate(d["clues"])}
    for c in d["clues"]: legend_lines.append(f'{clue_no[c["id"]]:>2}  {KIND.get(c["kind"], KIND["document"])[1]}  {c["title"]}  ({c.get("room", "")})')
    LW = 520
    img = Image.new("RGB", (len(levels) * pw + LW + 30, max(ph, 120 + 22 * (len(legend_lines) + len(d["secrets"]) * 2 + 14))), BG)
    dr = ImageDraw.Draw(img)
    dr.text((20, 10), d["name"], font=FB(24), fill=(235, 235, 240))
    dr.text((20, 42), f"Plano visto desde arriba (norte arriba). Cada cuadro de la cuadrícula es 1 bloque ({S} px). Coordenadas locales al ancla.", font=F(13), fill=(150, 155, 165))
    for li, lv in enumerate(levels):
        ox, oy = 20 + li * pw, 80
        name = "Piso superior (Y local 0)" if lv == 0 else f"Piso inferior (Y local {low})"
        if lv == 1 and min(b[1] for b in boxes) >= -1: name = "Piso"
        dr.text((ox, oy - 22), name, font=FB(15), fill=(200, 205, 215))
        px = lambda x: ox + (x - x0) * S
        pz = lambda z: oy + (z - z0) * S
        for gx in range(x0, x1 + 2): dr.line([(px(gx), oy), (px(gx), oy + H)], fill=GRID)
        for gz in range(z0, z1 + 2): dr.line([(ox, pz(gz)), (ox + W, pz(gz))], fill=GRID)
        def fill(b, col, outline=None):
            dr.rectangle([px(b[0]), pz(b[2]), px(b[3] + 1) - 1, pz(b[5] + 1) - 1], fill=col, outline=outline)
        for l in d["links"]:
            if l.get("step"): continue
            b = l["box"]
            if level(b[1]) != lv: continue
            fill(b, LINK)
        run = [l for l in d["links"] if l.get("step")]
        if run and lv == 0:
            for st_ in run: fill(st_["box"], STAIR, (150, 130, 90))
            a, z = run[0]["box"], run[-1]["box"]
            ax, az, zx, zz = (a[0] + a[3] + 1) / 2, (a[2] + a[5] + 1) / 2, (z[0] + z[3] + 1) / 2, (z[2] + z[5] + 1) / 2
            dr.line([(px(ax), pz(az)), (px(zx), pz(zz))], fill=(240, 210, 150), width=2)
            import math
            ang = math.atan2(zz - az, zx - ax); hx, hy = px(zx), pz(zz)
            dr.polygon([(hx + math.cos(ang) * 9, hy + math.sin(ang) * 9), (hx + math.cos(ang + 2.5) * 9, hy + math.sin(ang + 2.5) * 9), (hx + math.cos(ang - 2.5) * 9, hy + math.sin(ang - 2.5) * 9)], fill=(240, 210, 150))
            dr.text((px(a[0]), pz(a[2]) - 20), f"escalera ↓ ({len(run)} pasos)" if z[1] < a[1] else "escalera ↑", font=F(12), fill=(240, 210, 150))
        for r in d["rooms"]:
            b = r["box"]
            if level(b[1]) != lv: continue
            for ex in r.get("extra", []): fill(ex, ROOM)
            fill(b, ROOM, (170, 176, 190))
            for ex in r.get("extra", []):                                  # contorno de la sala irregular
                dr.rectangle([px(ex[0]), pz(ex[2]), px(ex[3] + 1) - 1, pz(ex[5] + 1) - 1], outline=(170, 176, 190))
            nm = r["name"]; wmax = px(b[3] + 1) - px(b[0]) - 8; fnt = FB(12)
            while len(nm) > 3 and dr.textlength(nm, font=fnt) > wmax: nm = nm[:-2].rstrip() + "…" if not nm.endswith("…") else nm[:-2] + "…"
            dr.text((px(b[0]) + 5, pz(b[2]) + 4), nm, font=fnt, fill=(240, 240, 245), stroke_width=1, stroke_fill=(20, 22, 28))
        for x in d["doors"]:
            b = x["box"]
            if level(b[1]) != lv: continue
            col = (220, 80, 80) if not x.get("secret") else (200, 120, 230)
            fill(b, (col[0] // 3, col[1] // 3, col[2] // 3), col)
            dr.line([(px(b[0]), pz(b[2])), (px(b[3] + 1), pz(b[5] + 1))], fill=col, width=2)
            dr.line([(px(b[0]), pz(b[5] + 1)), (px(b[3] + 1), pz(b[2]))], fill=col, width=2)
        FCOL = {"water": (60, 110, 200), "bookshelf": (120, 84, 50), "gravel": (110, 108, 104), "cobweb": (200, 200, 205), "moss": (70, 120, 70), "amethyst": (160, 110, 210), "log": (100, 78, 50), "planks": (130, 100, 62), "slab": (130, 100, 62), "fence": (120, 90, 55), "sandstone": (190, 170, 120), "stone": (140, 142, 148)}
        for ft in d.get("features", []):
            b = ft["box"]
            if ft["op"] == "carve":
                continue
            lvf = level(b[1]) if b[1] < -1 else 0
            if lvf != lv: continue
            col = next((c for k, c in FCOL.items() if k in ft["block"]), (150, 150, 155))
            if ft["block"] == "minecraft:air": col = ROOM
            fill([b[0], b[1], b[2], b[3], b[4], b[5]], col)
        for c in d["clues"]:
            if level(c["pos"][1]) != lv: continue
            col, ch = KIND.get(c["kind"], KIND["document"])
            cx, cz = px(c["pos"][0]) + S // 2, pz(c["pos"][2]) + S // 2
            dr.ellipse([cx - R, cz - R, cx + R, cz + R], fill=col, outline=(20, 20, 20))
            n = str(clue_no[c["id"]]); w = dr.textlength(n, font=FB(max(7, R + 2)))
            dr.text((cx - w / 2, cz - R // 2 - 2), n, font=FB(max(7, R + 2)), fill=(20, 20, 20))
        RCOL = {"cultist": (200, 70, 70), "cultist_adept": (225, 130, 60), "cultist_leader": (225, 60, 160), "cultist_champion": (150, 40, 220), "wagpig": (200, 160, 110), "black_winged_rat": (120, 120, 130)}
        for c in d.get("chests", []):
            if level(c["pos"][1]) != lv: continue
            cx, cz = px(c["pos"][0]) + S // 2, pz(c["pos"][2]) + S // 2
            dr.rectangle([cx - R + 1, cz - R + 2, cx + R - 1, cz + R - 2], fill=(150, 100, 45), outline=(30, 20, 10))
        for c in d.get("creatures", []):
            if level(c["pos"][1]) != lv: continue
            cx, cz = px(c["pos"][0]) + S // 2, pz(c["pos"][2]) + S // 2
            dr.polygon([(cx, cz - R - 1), (cx + R + 1, cz), (cx, cz + R + 1), (cx - R - 1, cz)], fill=RCOL.get(c["entity"], (200, 70, 70)), outline=(20, 20, 20))
        for w in d.get("switches", []):
            if level(w["pos"][1]) != lv: continue
            cx, cz = px(w["pos"][0]) + S // 2, pz(w["pos"][2]) + S // 2
            dr.polygon([(cx, cz - 10), (cx + 9, cz + 8), (cx - 9, cz + 8)], fill=(120, 230, 140), outline=(20, 20, 20))
            dr.text((cx - 4, cz - 3), "S", font=FB(10), fill=(20, 20, 20))
        for p in d.get("plates", []):
            if level(p["pos"][1]) != lv: continue
            cx, cz = px(p["pos"][0]) + S // 2, pz(p["pos"][2]) + S // 2
            dr.rectangle([cx - 8, cz - 8, cx + 8, cz + 8], fill=(240, 160, 70), outline=(20, 20, 20))
            dr.text((cx - 4, cz - 7), "P", font=FB(12), fill=(20, 20, 20))
        # norte
        dr.text((ox + W - 28, oy - 20), "N ↑", font=FB(14), fill=(220, 220, 230))
        # escala de 10 bloques
        dr.line([(ox, oy + H + 14), (ox + 10 * S, oy + H + 14)], fill=(200, 200, 210), width=3)
        dr.text((ox, oy + H + 20), "10 bloques", font=F(12), fill=(190, 190, 200))
    # leyenda
    lx, ly = len(levels) * pw + 10, 80
    dr.text((lx, ly - 22), "Leyenda", font=FB(15), fill=(200, 205, 215)); ly += 4
    for col, ch, t in [((230, 200, 90), "D", "Documento (pista)"), ((110, 190, 230), "O", "Objeto con historia"), ((210, 110, 110), "R", "Restos")]:
        dr.ellipse([lx, ly, lx + 16, ly + 16], fill=col); dr.text((lx + 5, ly), ch, font=FB(11), fill=(20, 20, 20)); dr.text((lx + 24, ly), t, font=F(13), fill=(210, 210, 215)); ly += 22
    for col, t_ in [((200, 70, 70), "Seguidor común"), ((225, 130, 60), "Adepto"), ((225, 60, 160), "Guía"), ((150, 40, 220), "Campeón")]:
        dr.polygon([(lx + 8, ly - 1), (lx + 17, ly + 8), (lx + 8, ly + 17), (lx - 1, ly + 8)], fill=col); dr.text((lx + 24, ly), t_ + " (puesto de partida)", font=F(13), fill=(210, 210, 215)); ly += 22
    dr.rectangle([lx, ly + 2, lx + 16, ly + 14], fill=(150, 100, 45), outline=(30, 20, 10)); dr.text((lx + 24, ly), "Cofre con botín del Culto", font=F(13), fill=(210, 210, 215)); ly += 22
    dr.polygon([(lx + 8, ly), (lx + 17, ly + 16), (lx - 1, ly + 16)], fill=(120, 230, 140)); dr.text((lx + 24, ly), "Interruptor / marcador", font=F(13), fill=(210, 210, 215)); ly += 22
    dr.rectangle([lx, ly, lx + 16, ly + 16], fill=(240, 160, 70)); dr.text((lx + 24, ly), "Placa de presión", font=F(13), fill=(210, 210, 215)); ly += 22
    dr.rectangle([lx, ly, lx + 16, ly + 16], fill=(73, 27, 27), outline=(220, 80, 80)); dr.text((lx + 24, ly), "Puerta con mecanismo", font=F(13), fill=(210, 210, 215)); ly += 22
    dr.rectangle([lx, ly, lx + 16, ly + 16], fill=(66, 40, 76), outline=(200, 120, 230)); dr.text((lx + 24, ly), "Puerta secreta (se abre por conocimiento)", font=F(13), fill=(210, 210, 215)); ly += 22
    dr.rectangle([lx, ly, lx + 16, ly + 16], fill=STAIR); dr.text((lx + 24, ly), "Escalera (pasos de 1 bloque)", font=F(13), fill=(210, 210, 215)); ly += 22
    dr.rectangle([lx, ly, lx + 16, ly + 16], fill=(60, 110, 200)); dr.text((lx + 24, ly), "Agua / estanque", font=F(13), fill=(210, 210, 215)); ly += 22
    dr.rectangle([lx, ly, lx + 16, ly + 16], fill=(140, 142, 148)); dr.text((lx + 24, ly), "Pilares, estantes, escombros y muebles", font=F(13), fill=(210, 210, 215)); ly += 30
    dr.text((lx, ly), "Pistas", font=FB(15), fill=(200, 205, 215)); ly += 24
    for t in legend_lines: dr.text((lx, ly), t, font=F(12), fill=(205, 205, 212)); ly += 20
    ly += 10; dr.text((lx, ly), "Secretos (se revelan al reunir pistas)", font=FB(15), fill=(200, 205, 215)); ly += 24
    for s in d["secrets"]:
        req = ", ".join(clue_no.get(r.split(":", 1)[1], "?") .__str__() for r in s["requires"] if r.startswith("clue:"))
        dr.text((lx, ly), f'• {s["id"]}: pistas {req} (mín. {s["at_least"]})', font=F(12), fill=(205, 205, 212)); ly += 20
    return img

os.makedirs(OUT, exist_ok=True)
for f in sorted(glob.glob(os.path.join(SRC, "*.json"))):
    d = json.load(open(f))
    img = draw_site(d); path = os.path.join(OUT, d["id"] + ".png"); img.save(path); print(path, img.size)
