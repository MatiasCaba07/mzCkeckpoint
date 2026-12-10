#!/usr/bin/env python3
"""Genera data/mzcheckpoint/regions/regions.json desde ESTRUCTURAS_MANIFEST.json.
Posiciones relativas al ancla de cada grupo (esquina minima X/Z de sus construcciones); no se guardan coordenadas absolutas."""
import json, pathlib
R = pathlib.Path(__file__).resolve().parents[2]
M = {e["id"]: e for e in json.load(open(R / "ESTRUCTURAS_MANIFEST.json"))["estructuras"]}
GROUPS = [  # nombre, dimension, ids, ordenes de colocacion (caminos debajo, construcciones encima)
    ("royal_capital", "overworld", ["royal_capital"]),
    ("augria", "overworld", ["augria_roads", "augria_tower_ice", "augria_capital"]),
    ("port_bloodsand", "overworld", ["port_bloodsand"]),      # en el mapa original son "independent_regions"
    ("elven_lake_city", "overworld", ["elven_lake_city"]),
    ("mathers_group", "overworld", ["mathers", "petelgeuse_temple"]),
    ("sanctuary", "overworld", ["sanctuary_village_tomb"]),
    ("great_tree", "overworld", ["great_tree"]),
    ("snow_forest", "nether_roof", ["sanctuary_snow_forest"]),
]
ST = json.load(open(R / "tools/regiones/terrain_stats.json")) if (R / "tools/regiones/terrain_stats.json").exists() else {}
out = {"version": 1, "reserved": ["augria_room_meadow", "augria_room_tunnel"], "groups": []}
for name, dim, ids in GROUPS:
    ax = min(M[i]["punto_origen_en_mapa_original"][0] for i in ids)
    ay = min(M[i]["punto_origen_en_mapa_original"][1] for i in ids)
    az = min(M[i]["punto_origen_en_mapa_original"][2] for i in ids)
    structs = []
    for i in ids:
        e = M[i]; o = e["punto_origen_en_mapa_original"]
        structs.append({"id": i, "folder": e["id"] if False else e["piezas"][0]["id"].rsplit("/", 1)[0].split(":")[1],
            "rel": [o[0] - ax, o[1] - ay, o[2] - az], "size": e["dimensiones_xyz"], "ground": ST.get(i, {}).get("bottom_moda", 0) + 3 if i in ST else 0,
            "pieces": [{"name": p["id"].rsplit("/", 1)[1], "offset": p["offset"], "size": p["size"], "blocks": p["blocks"]} for p in e["piezas"]]})
    sx = max(s["rel"][0] + s["size"][0] for s in structs); sz = max(s["rel"][2] + s["size"][2] for s in structs)
    out["groups"].append({"name": name, "dimension": dim, "footprint": [sx, sz], "structures": structs})
p = R / "src/main/resources/data/mzcheckpoint/regions/regions.json"
p.parent.mkdir(parents=True, exist_ok=True)
p.write_text(json.dumps(out, separators=(",", ":")))
print(p, [(g["name"], g["footprint"]) for g in out["groups"]])

t = ["# G name dim w d | S id folder rx ry rz sx sy sz | P name ox oy oz sx sy sz"]
for g in out["groups"]:
    t.append("\t".join(["G", g["name"], g["dimension"], str(g["footprint"][0]), str(g["footprint"][1])]))
    for s in g["structures"]:
        t.append("\t".join(["S", s["id"], s["folder"], *map(str, s["rel"]), *map(str, s["size"]), str(s["ground"])]))
        for q in s["pieces"]:
            t.append("\t".join(["P", q["name"], *map(str, q["offset"]), *map(str, q["size"])]))
(p.parent / "regions.tsv").write_text("\n".join(t) + "\n")
