#!/usr/bin/env python3
"""Genera client/npc/NpcLayouts.java (cajas de Emilia y Reinhard del mod "Hah! Ueuh~", ver CREDITOS_MOD_AMIGO.md) y copia sus texturas.
Uso (raiz del repo): python3 tools/mod_amigo/generar_npc_layouts.py /tmp/modelos_amigo.json <dir_jar_extraido>"""
import json, sys, shutil, os
D = json.load(open(sys.argv[1])); jar = sys.argv[2]
NPCS = {"emilia": "emilia", "reinhard": "reinhard"}   # Ram y Rem usan skins propias (tools/npc/skins_3d.py)
def f(v): return f"{v:.4f}F"
L = ["package com.mzcheckpoint.client.npc;", "", "import java.util.Map;", "",
     "/** GENERADO por tools/mod_amigo/generar_npc_layouts.py (no editar a mano): cajas de Emilia y Reinhard tomadas del mod \"Hah! Ueuh~\" de NoiiLive (CREDITOS_MOD_AMIGO.md). */",
     "final class NpcLayouts {", "    private NpcLayouts() {}",
     "    record Cube(int u, int v, float x, float y, float z, float w, float h, float d, float g, boolean mirror) {}",
     "    record Part(String name, String parent, float px, float py, float pz, float rx, float ry, float rz, Cube[] cubes) {}", "    static final int TEX = 128;", ""]
names = []
for k in NPCS:
    names.append(k); L.append(f"    static final Part[] {k.upper()} = {{")
    for p in D[k]["parts"]:
        par = "" if p["parent"] == "root" else p["parent"]
        cubes = ", ".join(f"new Cube({c['u']}, {c['v']}, {f(c['box'][0])}, {f(c['box'][1])}, {f(c['box'][2])}, {f(c['box'][3])}, {f(c['box'][4])}, {f(c['box'][5])}, {f(c['g'])}, {str(bool(c['mirror'])).lower()})" for c in p["cubes"])
        L.append(f'        new Part("{p["name"]}", "{par}", {f(p["pos"][0])}, {f(p["pos"][1])}, {f(p["pos"][2])}, {f(p["rot"][0])}, {f(p["rot"][1])}, {f(p["rot"][2])}, new Cube[] {{{cubes}}}),')
    L.append("    };")
L += ["", "    static final Map<String, Part[]> ALL = Map.of(" + ", ".join(f'"{k}", {k.upper()}' for k in names) + ");", "}", ""]
os.makedirs("src/main/java/com/mzcheckpoint/client/npc", exist_ok=True)
open("src/main/java/com/mzcheckpoint/client/npc/NpcLayouts.java", "w").write("\n".join(L))
for k in NPCS: shutil.copy(f"{jar}/assets/hah_ueuh/textures/entities/{NPCS[k]}.png", f"src/main/resources/assets/mzcheckpoint/textures/entity/npc_{k}.png")
print("ok")
