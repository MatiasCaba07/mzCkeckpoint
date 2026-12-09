#!/usr/bin/env python3
"""LINT ESTATICO PROPIO (no es el parser de Minecraft): JSON validos, tellraw validos, referencias internas resueltas,
palabras clave de execute conocidas, tamano de la cadena de comandos. NO valida que 1.21.11 acepte la sintaxis."""
import os, re, json, sys
R = os.path.dirname(os.path.abspath(__file__)); D = R + "/datapack/data/mzcheckpoint"; err = []
FN = {f[:-11]: open(f"{D}/function/{f}").read().splitlines() for f in os.listdir(D + "/function")}
for root, _, fs in os.walk(R + "/datapack"):
    for f in fs:
        if f.endswith((".json", ".mcmeta")):
            try: json.load(open(f"{root}/{f}"))
            except Exception as e: err.append(f"JSON invalido {root}/{f}: {e}")
tags = {f[:-5] for f in os.listdir(D + "/tags/block")}; preds = {f[:-5] for f in os.listdir(D + "/predicate")}; structs = {f[:-5] for f in os.listdir(D + "/worldgen/structure")}
EXEC = {"positioned", "over", "if", "unless", "store", "run", "at", "align", "score", "block", "predicate", "biome", "entity", "loaded", "result", "success", "matches", "xz", "xyz", "storage", "int"}
for n, ls in FN.items():
    for k, l in enumerate(ls, 1):
        c = l.strip()
        if not c or c.startswith("#"): continue
        m = c.startswith("$"); c0 = c[1:] if m else c
        if not m and "$(" in c0: err.append(f"{n}:{k} macro sin '$'")
        for ref in re.findall(r"function mzcheckpoint:(\w+)", c0):
            if ref not in FN: err.append(f"{n}:{k} funcion inexistente {ref}")
        for ref in re.findall(r"#mzcheckpoint:(\w+)", c0):
            if ref not in tags: err.append(f"{n}:{k} tag inexistente {ref}")
        for ref in re.findall(r"predicate mzcheckpoint:(\w+)", c0):
            if ref not in preds: err.append(f"{n}:{k} predicado inexistente {ref}")
        for ref in re.findall(r"place structure mzcheckpoint:(\w+)", c0):
            if ref not in structs: err.append(f"{n}:{k} estructura inexistente {ref}")
        if c0.startswith("tellraw"):
            try: json.loads(c0.split(" ", 2)[2])
            except Exception as e: err.append(f"{n}:{k} tellraw JSON invalido: {e}")
        if c0.startswith("execute") and c0.count("{") == c0.count("}"):
            body = re.sub(r"\{.*\}", "", c0.split(" run ")[0]); 
            for tok in body.split()[1:]:
                if re.fullmatch(r"[a-z_]+", tok) and tok not in EXEC and tok not in {"motion_blocking_no_leaves", "ocean_floor", "world_surface", "water"} and not tok.startswith(("minecraft", "mz")):
                    err.append(f"{n}:{k} palabra de execute no reconocida: {tok}")
        if not c0.split()[0] in {"scoreboard", "execute", "summon", "kill", "tellraw", "data", "schedule", "place", "setblock", "function"}: err.append(f"{n}:{k} comando desconocido {c0.split()[0]}")
MODO = [None]
def cost(name, seen=()):   # ramas excluyentes (col_fill por material, etapa_N_m por variante): se cuenta solo la peor, no la suma
    t, alt = 0, []
    for l in FN[name]:
        c = l.strip().lstrip("$"); t += 1
        if c.startswith("schedule"): continue   # tarea programada = otra cadena
        if MODO[0] == 0 and "#modo mz matches 1" in c: continue
        m = re.search(r"function mzcheckpoint:(\w+)", c)
        if m and m.group(1) not in seen:
            v = cost(m.group(1), seen + (name,))
            if name == "col_fill" or re.fullmatch(r"etapa_\d+_m", name): alt.append(v)
            else: t += v
    return t + (max(alt) if alt else 0)
for n in ("probar", "colocar", "huella", "diag_todo", "etapa_1", "etapa_2", "etapa_3"):
    MODO[0] = 0 if n == "probar" else None; c = cost(n); print(f"cadena de comandos {n}: {c} (limite por defecto de Minecraft 65536, hipotesis documentada)")
    if c > 60000: err.append(f"{n} cerca del limite de cadena")
print("LINT:", "OK (solo estatico)" if not err else "\n".join(err)); sys.exit(1 if err else 0)
