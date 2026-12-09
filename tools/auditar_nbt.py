#!/usr/bin/env python3
"""Auditoria de las estructuras NBT de data/mzcheckpoint/structure (solo lectura).
Lee los NBT reales (no solo el manifiesto) y comprueba: integridad, tamano declarado, posiciones, DataVersion,
bloques de comandos / tecnicos, bloques-entidad, entidades, textos con comandos o coordenadas absolutas y exclusiones.
Salida: AUDITORIA_NBT.json (maquina) y un resumen por consola. Uso: python3 tools/auditar_nbt.py [--json ruta]
Requiere numpy. Codigo de salida != 0 si hay errores de integridad o bloques prohibidos.
"""
import gzip, json, os, re, struct, sys, collections
from multiprocessing import Pool
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools", "extractor_rezero"))
import nbt as N  # noqa: E402

STRUCT = os.path.join(ROOT, "src", "main", "resources", "data", "mzcheckpoint", "structure")
MANIFEST = os.path.join(ROOT, "ESTRUCTURAS_MANIFEST.json")

FORBIDDEN = {  # no deben existir en las copias de integracion
    "minecraft:command_block", "minecraft:chain_command_block", "minecraft:repeating_command_block",
    "minecraft:structure_block", "minecraft:jigsaw", "minecraft:test_block", "minecraft:test_instance_block",
}
TECH_WATCH = {"minecraft:barrier", "minecraft:light", "minecraft:spawner", "minecraft:end_portal", "minecraft:nether_portal",
              "minecraft:end_gateway", "minecraft:dragon_egg", "minecraft:structure_void", "minecraft:tnt", "minecraft:lava"}
ABS_COORD = re.compile(r"-?\d{3,6}[ ,]+-?\d{1,3}[ ,]+-?\d{3,6}")
CMD_WORDS = re.compile(r"/?(tp|teleport|execute|setblock|fill|summon|scoreboard|give|kill|clone|data|title|tellraw)\b", re.I)


def read(path):
    b = gzip.decompress(open(path, "rb").read())
    assert b[0] == 10
    _, p = N._s(b, 1)
    out, ex_blocks = {}, []
    while b[p]:
        t = b[p]; k, p = N._s(b, p + 1)
        if k != "blocks":
            out[k], p = N._v(t, b, p); continue
        assert t == 9 and b[p] == 10
        n = struct.unpack_from(">i", b, p + 1)[0]; p += 5
        head = b"\x09" + struct.pack(">H", 3) + b"pos" + b"\x03" + struct.pack(">i", 3)
        mid = b"\x03" + struct.pack(">H", 5) + b"state"
        dt = np.dtype([("a", f"V{len(head)}"), ("p", ">i4", 3), ("b", f"V{len(mid)}"), ("s", ">i4"), ("e", "u1")])
        cap = min(n, (len(b) - p) // dt.itemsize)
        a = np.frombuffer(b, dt, cap, p)
        good = (a["a"] == np.void(head)) & (a["b"] == np.void(mid)) & (a["e"] == 0)
        m = cap if good.all() else int(np.argmin(good))
        P = a["p"][:m].astype(np.int64); S = a["s"][:m].astype(np.int64); p += m * dt.itemsize
        slow = []
        for _ in range(n - m):
            v, p = N._v(10, b, p); slow.append(v)
        if slow:
            P = np.concatenate([P, np.array([list(e["pos"]) for e in slow], dtype=np.int64)])
            S = np.concatenate([S, np.array([e["state"] for e in slow], dtype=np.int64)])
        out["blocks"] = (P, S, slow)
    if p != len(b) - 1:
        raise ValueError("bytes sobrantes tras el NBT")
    return out


def strings(o):
    if isinstance(o, str): yield o
    elif isinstance(o, dict):
        for v in o.values(): yield from strings(v)
    elif isinstance(o, list):
        for v in o: yield from strings(v)


def audit(path):
    rel = os.path.relpath(path, STRUCT).replace(os.sep, "/")
    r = {"file": rel, "errors": [], "warn": []}
    try:
        o = read(path)
        size = list(o["size"]); P, S, slow = o["blocks"]
        pal = [q["Name"] for q in o["palette"]]
        r.update(size=size, blocks=int(len(P)), data_version=o.get("DataVersion"), entities=len(o.get("entities", [])))
        if len(P) and ((P < 0).any() or (P >= np.array(size)).any()): r["errors"].append("posicion fuera de size")
        if len(P) and len(np.unique(P @ np.array([1, 1000, 1000000]))) != len(P): r["errors"].append("posiciones duplicadas")
        if len(S) and (S.max() >= len(pal) or S.min() < 0): r["errors"].append("estado fuera de paleta")
        if o.get("DataVersion") != 3465: r["warn"].append(f"DataVersion {o.get('DataVersion')}")
        cnt = collections.Counter()
        if len(S):
            ids, c = np.unique(S, return_counts=True)
            for i, n in zip(ids, c): cnt[pal[i]] += int(n)
        r["forbidden"] = {k: v for k, v in cnt.items() if k in FORBIDDEN}
        r["tech"] = {k: v for k, v in cnt.items() if k in TECH_WATCH}
        r["palette_size"] = len(pal)
        r["wool_terracotta_high"] = 0
        bes = collections.Counter(); texts = []
        for e in slow:
            nb = e.get("nbt")
            if not nb: continue
            bes[nb.get("id", "?")] += 1
            for s in strings(nb):
                if CMD_WORDS.search(s) or ABS_COORD.search(s) or "Command" in nb:
                    texts.append(s[:80])
        r["block_entities"] = dict(bes)
        r["suspicious_texts"] = texts[:10]; r["suspicious_texts_n"] = len(texts)
        ents = collections.Counter()
        for e in o.get("entities", []):
            ents[e.get("nbt", {}).get("id", "?")] += 1
            for s in strings(e.get("nbt", {})):
                if CMD_WORDS.search(s) or ABS_COORD.search(s): r["suspicious_texts_n"] += 1
        r["entity_ids"] = dict(ents)
        if r["forbidden"]: r["errors"].append(f"bloques prohibidos {r['forbidden']}")
    except Exception as ex:  # noqa: BLE001
        r["errors"].append(f"ilegible: {ex!r}")
    return r


def main():
    files = sorted(os.path.join(dp, f) for dp, _, fs in os.walk(STRUCT) for f in fs if f.endswith(".nbt"))
    with Pool(2) as pool:
        res = pool.map(audit, files, chunksize=8)
    man = json.load(open(MANIFEST, encoding="utf-8"))
    mf = {}
    for e in man["estructuras"]:
        for pc in e["piezas"]: mf[pc["id"].split(":")[1] + ".nbt"] = (pc["size"], pc["blocks"], pc["offset"], e["id"])
    seen = {x["file"] for x in res}
    problems = []
    for k, (sz, bl, off, sid) in mf.items():
        if k not in seen: problems.append(f"manifiesto lista pieza inexistente: {k}")
    for x in res:
        if x["file"] not in mf: problems.append(f"NBT sin entrada en manifiesto: {x['file']}")
        elif "size" in x:
            sz, bl, off, sid = mf[x["file"]]
            if list(sz) != x["size"]: problems.append(f"tamano distinto manifiesto/NBT: {x['file']} {sz} vs {x['size']}")
            if bl != x["blocks"]: problems.append(f"bloques distintos manifiesto/NBT: {x['file']} {bl} vs {x['blocks']}")
        for er in x["errors"]: problems.append(f"{x['file']}: {er}")
    per = collections.defaultdict(lambda: collections.Counter())
    for x in res:
        g = x["file"].split("/")[1]
        per[g]["piezas"] += 1; per[g]["bloques"] += x.get("blocks", 0); per[g]["entidades"] += x.get("entities", 0)
        per[g]["textos_sospechosos"] += x.get("suspicious_texts_n", 0)
        for k, v in x.get("tech", {}).items(): per[g]["tech:" + k] += v
        for k, v in x.get("block_entities", {}).items(): per[g]["be:" + k] += v
    rep = {"archivos": len(res), "problemas": problems, "por_estructura": {k: dict(v) for k, v in sorted(per.items())},
           "textos_sospechosos": [{"file": x["file"], "texts": x["suspicious_texts"]} for x in res if x.get("suspicious_texts")][:60],
           "detalle": res}
    outp = os.path.join(ROOT, "AUDITORIA_NBT.json")
    if "--json" in sys.argv: outp = sys.argv[sys.argv.index("--json") + 1]
    json.dump(rep, open(outp, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(f"archivos={len(res)} problemas={len(problems)}")
    for p in problems[:40]: print("  PROBLEMA:", p)
    for g, v in rep["por_estructura"].items(): print(g, dict(v))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
