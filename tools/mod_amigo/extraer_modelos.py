#!/usr/bin/env python3
"""Extrae la geometria (partes, poses y cajas con UV) de los modelos compilados del mod "Hah! Ueuh~" (NoiiLive, Forge 1.20.1) leyendo el bytecode de
createBodyLayer() con javap (sin decompilador). Interpreta solo las llamadas del builder de ModelPart. Uso: python3 extraer_modelos.py <dir_jar_extraido> <salida.json>"""
import re, subprocess, json, sys, os
root, outp = sys.argv[1], sys.argv[2]
MODELS = {"Modelrem": "rem", "Modelram": "ram", "ModelEmilia": "emilia", "ModelEmiliaOutfit": "emilia_outfit", "ModelMaidOutfit": "maid_outfit", "ModelReinhard": "reinhard",
          "ModelReinhardArmor": "reinhard_armor", "ModelSatella": "satella", "ModelSubaru": "subaru", "ModelSubaruArmor": "subaru_armor"}
def nargs(desc):
    a = re.match(r"\((.*?)\)", desc).group(1); n = 0; i = 0
    while i < len(a):
        if a[i] == "L": i = a.index(";", i) + 1
        elif a[i] == "[":
            i += 1
            if a[i] == "L": i = a.index(";", i) + 1
            else: i += 1
        else: i += 1
        n += 1
    return n
def run(cls):
    txt = subprocess.run(["javap", "-c", "-p", "-constants", "-cp", root, "net.noiilive.hahueuh.client.model." + cls], capture_output=True, text=True).stdout
    m = re.search(r"createBodyLayer\(\);\n\s+Code:\n(.*?)\n\n", txt, re.S); body = m.group(1)
    st = []; loc = {}; parts = []; tex = [128, 128]
    class P: pass
    for line in body.split("\n"):
        mm = re.match(r"\s*\d+: (\w+)\s*(.*)", line)
        if not mm: continue
        op, rest = mm.group(1), mm.group(2); com = rest.split("//")[1].strip() if "//" in rest else ""
        if op.startswith("fconst_"): st.append(float(op[-1]))
        elif op.startswith("iconst_"): st.append(-1 if op.endswith("m1") else int(op[-1]))
        elif op in ("bipush", "sipush"): st.append(int(rest.split()[0]))
        elif op in ("ldc", "ldc_w"):
            if com.startswith("float"): st.append(float(com.split()[1].rstrip("f")))
            elif com.startswith("String"): st.append(com[7:])
            elif com.startswith("int"): st.append(int(com.split()[1]))
            else: st.append(com)
        elif op == "new": o = P(); o.k = com.split("/")[-1]; st.append(o)
        elif op == "dup": st.append(st[-1])
        elif re.match(r"[afi]store", op):
            n = int(op.split("_")[1]) if "_" in op else int(rest.split()[0]); loc[n] = st.pop()
        elif re.match(r"[afi]load", op):
            n = int(op.split("_")[1]) if "_" in op else int(rest.split()[0]); st.append(loc[n])
        elif op.startswith("invoke"):
            sig = re.search(r"Method (\S+)\.(\"?[\w<>]+\"?):(\S+)", com); cl, name, desc = sig.group(1), sig.group(2).strip('"'), sig.group(3)
            a = [st.pop() for _ in range(nargs(desc))][::-1]; ret = not desc.endswith(")V")
            if op != "invokestatic": recv = st.pop()
            r = None
            if name == "<init>":
                if cl.endswith("CubeDeformation"): recv.v = a[0]
            elif name == "m_171558_": r = P(); r.k = "b"; r.cubes = []; r.u = r.v = 0; r.mir = False
            elif name == "m_171514_": recv.u, recv.v = a; r = recv
            elif name == "m_171488_": recv.cubes.append(dict(u=recv.u, v=recv.v, box=[round(x, 4) for x in a[:6]], g=a[6].v, mirror=recv.mir)); r = recv
            elif name == "m_171480_": recv.mir = True; r = recv
            elif name == "m_171555_": recv.mir = bool(a[0]); r = recv
            elif name == "m_171419_": r = P(); r.k = "pose"; r.pos = list(a); r.rot = [0, 0, 0]
            elif name == "m_171423_": r = P(); r.k = "pose"; r.pos = list(a[:3]); r.rot = list(a[3:])
            elif name == "m_171576_": r = P(); r.k = "part"; r.name = "root"; r.parent = None
            elif name == "m_171599_":
                r = P(); r.k = "part"; r.name = a[0]; r.parent = recv.name; parts.append(dict(name=a[0], parent=recv.name, pos=a[2].pos, rot=a[2].rot, cubes=a[1].cubes))
            elif name == "m_171565_": tex = [a[1], a[2]]
            if ret: st.append(r)
    return dict(tex=tex, parts=parts)
out = {}
for cls, key in MODELS.items():
    try: out[key] = run(cls)
    except Exception as e: print("fallo", cls, e)
json.dump(out, open(outp, "w"), indent=1)
for k, v in out.items(): print(k, v["tex"], len(v["parts"]), "partes", sum(len(p["cubes"]) for p in v["parts"]), "cajas")
