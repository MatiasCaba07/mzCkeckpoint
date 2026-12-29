#!/usr/bin/env python3
"""Genera client/outfit/OutfitLayouts.java (modelos 3D de las armaduras de doncella, Emilia y Reinhard del mod "Hah! Ueuh~", ver CREDITOS_MOD_AMIGO.md),
copia texturas de modelo e iconos y escribe los recursos de los items. Uso (raiz del repo): python3 tools/mod_amigo/generar_outfits.py /tmp/modelos_amigo.json <dir_jar_extraido>"""
import json, sys, shutil, os
D = json.load(open(sys.argv[1])); jar = sys.argv[2]
R = "src/main/resources/assets/mzcheckpoint/"
SETS = [("maid", "maid_outfit", "maidoutfit"), ("emilia", "emilia_outfit", "emiliaoutfit"), ("reinhard", "reinhard_armor", "reinhard")]
VAN = {"head": (0, 0, 0), "torso": (0, 0, 0), "left_arm": (5, 2, 0), "right_arm": (-5, 2, 0), "left_leg": (1.9, 12, 0), "right_leg": (-1.9, 12, 0), "left_shoe": (1.9, 12, 0), "right_shoe": (-1.9, 12, 0)}
def f(v): return f"{v:.4f}F"
L = ["package com.mzcheckpoint.client.outfit;", "",
     "/** GENERADO por tools/mod_amigo/generar_outfits.py (no editar a mano): modelos 3D de las armaduras tomadas del mod \"Hah! Ueuh~\" de NoiiLive (CREDITOS_MOD_AMIGO.md). Pivotes de las partes raiz = los de HumanoidModel; las cajas son las originales. */",
     "final class OutfitLayouts {", "    private OutfitLayouts() {}",
     "    record Cube(int u, int v, float x, float y, float z, float w, float h, float d, float g, boolean mirror) {}",
     "    record Part(String name, String parent, float px, float py, float pz, float rx, float ry, float rz, Cube[] cubes) {}", "    static final int TEX = 128;", ""]
for k, key, _ in SETS:
    L.append(f"    static final Part[] {k.upper()} = {{")
    for p in D[key]["parts"]:
        top = p["parent"] == "root"; name = "body" if p["name"] == "torso" else p["name"]
        par = "" if top else ("body" if p["parent"] == "torso" else p["parent"])
        pos = VAN[p["name"]] if top else p["pos"]
        cubes = ", ".join(f"new Cube({c['u']}, {c['v']}, {f(c['box'][0])}, {f(c['box'][1])}, {f(c['box'][2])}, {f(c['box'][3])}, {f(c['box'][4])}, {f(c['box'][5])}, {f(c['g'])}, {str(bool(c['mirror'])).lower()})" for c in p["cubes"])
        L.append(f'        new Part("{name}", "{par}", {f(pos[0])}, {f(pos[1])}, {f(pos[2])}, {f(p["rot"][0])}, {f(p["rot"][1])}, {f(p["rot"][2])}, new Cube[] {{{cubes}}}),')
    L.append("    };")
L += ["}", ""]
os.makedirs("src/main/java/com/mzcheckpoint/client/outfit", exist_ok=True)
open("src/main/java/com/mzcheckpoint/client/outfit/OutfitLayouts.java", "w").write("\n".join(L))
os.makedirs(R + "textures/entity/outfit", exist_ok=True)
for k, _, tex in SETS: shutil.copy(f"{jar}/assets/hah_ueuh/textures/entities/{tex}.png", R + f"textures/entity/outfit/{k}.png")
ICONS = {"maid_headband": "maid_headband", "maid_dress": "maid_dress", "maid_leggings": "maid_leggings", "maid_shoes": "maid_shoe", "emilia_rose": "emilia_rose", "emilia_top": "emilia_top",
         "emilia_boots": "emilia_boots", "reinhard_coat": "reinhard_coat", "reinhard_pants": "reinhard_pants", "reinhard_shoes": "reinhard_shoes"}
os.makedirs(R + "textures/item", exist_ok=True); os.makedirs(R + "items", exist_ok=True); os.makedirs(R + "models/item", exist_ok=True)
for iid, ic in ICONS.items():
    shutil.copy(f"{jar}/assets/hah_ueuh/textures/item/{ic}.png", R + f"textures/item/{iid}.png")
    json.dump({"model": {"type": "minecraft:model", "model": f"mzcheckpoint:item/{iid}"}}, open(R + f"items/{iid}.json", "w"), indent=2)
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"mzcheckpoint:item/{iid}"}}, open(R + f"models/item/{iid}.json", "w"), indent=2)
# capa de equipo vacia: el render vanilla de la armadura no dibuja nada; el modelo 3D lo dibuja OutfitLayer
from PIL import Image
for sub in ("humanoid", "humanoid_leggings"):
    os.makedirs(R + f"textures/entity/equipment/{sub}", exist_ok=True); Image.new("RGBA", (64, 32), (0, 0, 0, 0)).save(R + f"textures/entity/equipment/{sub}/outfit_invisible.png")
os.makedirs(R + "equipment", exist_ok=True)
json.dump({"layers": {"humanoid": [{"texture": "mzcheckpoint:outfit_invisible"}], "humanoid_leggings": [{"texture": "mzcheckpoint:outfit_invisible"}]}}, open(R + "equipment/outfit_invisible.json", "w"), indent=2)
print("ok")
