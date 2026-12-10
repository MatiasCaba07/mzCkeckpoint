#!/usr/bin/env python3
"""Comprobaciones de datos (sin Minecraft): integridad de piezas, posiciones relativas, solapes y espacio disponible."""
import gzip, io, json, pathlib, re, struct, sys
R = pathlib.Path(__file__).resolve().parents[2]
D = json.load(open(R / "src/main/resources/data/mzcheckpoint/regions/regions.json"))
M = {e["id"]: e for e in json.load(open(R / "ESTRUCTURAS_MANIFEST.json"))["estructuras"]}
err = []
def size(path):
    s = io.BytesIO(gzip.open(path).read()); u = lambda f: struct.unpack(">" + f, s.read(struct.calcsize(f)))[0]
    def text(): return s.read(u("H")).decode()
    def val(t):
        if t in (1,2,3,4,5,6): return u("bhiqfd"[t-1])
        if t == 7: return s.read(u("i"))
        if t == 8: return text()
        if t == 9:
            e, n = u("b"), u("i"); return [val(e) for _ in range(n)]
        if t == 10:
            d = {}
            while (e := u("b")): k = text(); d[k] = val(e)
            return d
        n = u("i"); s.read(n * (4 if t == 11 else 8)); return None
    t = u("b"); text(); return val(t)
pieces = 0
for g in D["groups"]:
    for s in g["structures"]:
        seen = set(); mp = {p["id"].rsplit("/", 1)[1]: p for p in M[s["id"]]["piezas"]}
        for p in s["pieces"]:
            pieces += 1
            f = R / "src/main/resources/data/mzcheckpoint/structure" / s["folder"].split("/")[0] / "/".join(s["folder"].split("/")[1:]) / (p["name"] + ".nbt")
            if p["name"] in seen: err.append(f"duplicada {s['id']}/{p['name']}")
            seen.add(p["name"])
            if not f.exists(): err.append(f"falta {f}"); continue
            n = size(f)
            if n["size"] != p["size"]: err.append(f"tamano {f.name}: nbt {n['size']} != manifiesto {p['size']}")
            if any(p["offset"][i] < 0 or p["offset"][i] + p["size"][i] > s["size"][i] for i in range(3)): err.append(f"fuera de caja {s['id']}/{p['name']}")
        # piezas contiguas sin solape entre si (XZ + Y)
        ps = s["pieces"]
        for i in range(len(ps)):
            for j in range(i + 1, len(ps)):
                a, b = ps[i], ps[j]
                if all(a["offset"][k] < b["offset"][k] + b["size"][k] and b["offset"][k] < a["offset"][k] + a["size"][k] for k in range(3)):
                    err.append(f"piezas solapadas {s['id']} {a['name']} {b['name']}")
    # construcciones del mismo grupo: solapes solo permitidos con los caminos
    ss = g["structures"]
    for i in range(len(ss)):
        for j in range(i + 1, len(ss)):
            a, b = ss[i], ss[j]
            if "roads" in a["id"] + b["id"]: continue
            if all(a["rel"][k] < b["rel"][k] + b["size"][k] and b["rel"][k] < a["rel"][k] + a["size"][k] for k in (0, 2)):
                err.append(f"solape {g['name']}: {a['id']} {b['id']}")
print("grupos", len(D["groups"]), "piezas", pieces, "reservadas", D["reserved"])
for g in D["groups"]: print(" ", g["name"], g["dimension"], g["footprint"], len(g["structures"]), "construcciones")
# la consola de funciones evalua los permisos sin servidor: getServer() siempre con comprobacion de null (causo "Datos del jugador no validos")
for j in (R / "src/main/java").rglob("*.java"):
    for m in re.finditer(r"boolean \w+\(CommandSourceStack \w+\)\s*\{[^}]*\}", j.read_text()):
        if "getServer().isSingleplayer()" in m[0] and "!= null" not in m[0]: err.append(f"permiso sin comprobar servidor null: {j.name}")
for e in err: print("ERROR", e)
sys.exit(1 if err else 0)
