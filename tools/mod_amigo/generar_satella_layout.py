#!/usr/bin/env python3
"""Genera SatellaLayout.java, satella.png y satella_glow.png del mod a partir del modelo de Satella del mod "Hah! Ueuh~" (NoiiLive), ya extraido a JSON por extraer_modelos.py.
Uso (desde la raiz del repo): python3 tools/mod_amigo/generar_satella_layout.py /tmp/modelos_amigo.json <dir_jar_extraido>"""
import json, sys, shutil
import numpy as np
from PIL import Image
D = json.load(open(sys.argv[1]))["satella"]; jar = sys.argv[2]
def f(v): return f"{v:.4f}F"
L = ["package com.mzcheckpoint.client.witch;", "",
     "/** GENERADO por tools/mod_amigo/generar_satella_layout.py (no editar a mano): modelo de Satella tomado del mod \"Hah! Ueuh~\" de NoiiLive (ver CREDITOS_MOD_AMIGO.md). Unidades de 1/16 de bloque. */",
     "final class SatellaLayout {", "    private SatellaLayout() {}",
     "    record Cube(int u, int v, float x, float y, float z, float w, float h, float d, float g, boolean mirror) {}",
     "    record Part(String name, String parent, float px, float py, float pz, float rx, float ry, float rz, Cube[] cubes) {}",
     f"    static final int TEX = {D['tex'][0]};", "    static final int K = 1;", "    static final float FEET_Y = 24.0F;", "    static final Part[] PARTS = {"]
for p in D["parts"]:
    par = "" if p["parent"] == "root" else p["parent"]
    cubes = ", ".join(f"new Cube({c['u']}, {c['v']}, {f(c['box'][0])}, {f(c['box'][1])}, {f(c['box'][2])}, {f(c['box'][3])}, {f(c['box'][4])}, {f(c['box'][5])}, {f(c['g'])}, {str(bool(c['mirror'])).lower()})" for c in p["cubes"])
    L.append(f'        new Part("{p["name"]}", "{par}", {f(p["pos"][0])}, {f(p["pos"][1])}, {f(p["pos"][2])}, {f(p["rot"][0])}, {f(p["rot"][1])}, {f(p["rot"][2])}, new Cube[] {{{cubes}}}),')
L += ["    };", "}", ""]
open("src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java", "w").write("\n".join(L))
src = f"{jar}/assets/hah_ueuh/textures/entities/satella.png"; dst = "src/main/resources/assets/mzcheckpoint/textures/entity/"
shutil.copy(src, dst + "satella.png")
im = np.asarray(Image.open(src).convert("RGBA")).copy(); r, g, b, a = [im[..., i].astype(int) for i in range(4)]
gem = (a > 200) & (r > 200) & (g > 90) & (g < 200) & (b < 90)               # joyas anaranjadas del pecho: unico brillo
out = np.zeros_like(im); out[gem] = im[gem]; Image.fromarray(out, "RGBA").save(dst + "satella_glow.png"); print("pixeles de brillo:", int(gem.sum()), "partes:", len(D["parts"]))
