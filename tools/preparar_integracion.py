#!/usr/bin/env python3
"""Prepara las copias de INTEGRACION de los NBT (reproducible, idempotente).

Los NBT de data/mzcheckpoint/structure son las copias de integracion. Los ORIGINALES (tal como salieron del extractor) estan
en git: commit 99dcb09 (tag backup-pre-worldgen). Aqui se guardan sus SHA-256 en tools/nbt_originales_sha256.json, asi que
cualquier original se puede recuperar y verificar con:  git show 99dcb09:<ruta> | sha256sum

Transformaciones (solo estas, todas registradas en tools/integracion_nbt_log.json y en ESTRUCTURAS_MANIFEST.json):
  1. minecraft:end_portal y minecraft:nether_portal  -> aire (son mecanismos de teletransporte antiguos y FUNCIONALES: el portal
     del End llevaria al jugador al End desde un edificio; el marco/obsidiana queda como decoracion). Se borra su bloque-entidad.
  2. minecraft:filled_map (en cofres y marcos): se quita el objeto. Apunta a un id de mapa del mundo original que no existe en
     un mundo nuevo (saldria en blanco y chocaria con los mapas que cree el jugador). Los marcos quedan vacios.
No se tocan: decoracion, muebles, luces, redstone, cofres con botin, libros, barreras, spawners, carteles de la construccion.

Uso:  python3 tools/preparar_integracion.py --init-hashes   (una vez, sobre los originales)
      python3 tools/preparar_integracion.py --apply
      python3 tools/preparar_integracion.py --verify
"""
import collections, gzip, hashlib, json, os, sys
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools", "extractor_rezero")); sys.path.insert(0, os.path.join(ROOT, "tools"))
import typed as T  # noqa: E402
import auditar_nbt as A  # noqa: E402

STRUCT = A.STRUCT
H_ORIG = os.path.join(ROOT, "tools", "nbt_originales_sha256.json")
LOG = os.path.join(ROOT, "tools", "integracion_nbt_log.json")
PORTALS = {"minecraft:end_portal", "minecraft:nether_portal"}


def sha(path):
    return hashlib.sha256(open(path, "rb").read()).hexdigest()


def all_files():
    return sorted(os.path.join(dp, f) for dp, _, fs in os.walk(STRUCT) for f in fs if f.endswith(".nbt"))


def rel(p):
    return os.path.relpath(p, STRUCT).replace(os.sep, "/")


def needs(path):
    """True si la pieza contiene portales funcionales o mapas rellenos (lectura rapida)."""
    o = A.read(path)
    pal = [q["Name"] for q in o["palette"]]
    idx = [i for i, n in enumerate(pal) if n in PORTALS]
    if idx and np.isin(o["blocks"][1], idx).any():
        return True
    for e in o["blocks"][2]:
        for it in ((e.get("nbt") or {}).get("Items") or []):
            if it.get("id") == "minecraft:filled_map":
                return True
    for e in o.get("entities", []):
        if (e.get("nbt", {}).get("Item") or {}).get("id") == "minecraft:filled_map":
            return True
    return False


def transform(path):
    raw = gzip.decompress(open(path, "rb").read())
    assert raw[0] == 10 and raw[1:3] == b"\0\0", "raiz inesperada"
    root = T.load(raw)
    stats = collections.Counter()
    pal = root["palette"][1][1]
    names = [q["Name"][1] for q in pal]
    portal_idx = {i for i, n in enumerate(names) if n in PORTALS}
    if portal_idx:
        if "minecraft:air" in names:
            air = names.index("minecraft:air")
        else:
            pal.append({"Name": (8, "minecraft:air")}); air = len(pal) - 1
        for b in root["blocks"][1][1]:
            s = b["state"][1]
            if s in portal_idx:
                stats[names[s]] += 1
                b["state"] = (3, air)
                b.pop("nbt", None)
    for b in root["blocks"][1][1]:
        nb = b.get("nbt")
        if nb and "Items" in nb[1]:
            items = nb[1]["Items"][1][1]
            keep = [i for i in items if i["id"][1] != "minecraft:filled_map"]
            stats["filled_map_cofre"] += len(items) - len(keep)
            nb[1]["Items"] = (9, (nb[1]["Items"][1][0], keep))
    for e in root.get("entities", (9, (10, [])))[1][1]:
        nb = e.get("nbt")
        if nb and "Item" in nb[1] and nb[1]["Item"][1].get("id", (8, ""))[1] == "minecraft:filled_map":
            del nb[1]["Item"]; stats["filled_map_marco"] += 1
    out = [b"\x0a\x00\x00"]
    T.wv(10, root, out)
    open(path, "wb").write(gzip.compress(b"".join(out), 9, mtime=0))
    return dict(stats)


def main():
    arg = sys.argv[1] if len(sys.argv) > 1 else ""
    files = all_files()
    if arg == "--init-hashes":
        json.dump({rel(p): sha(p) for p in files}, open(H_ORIG, "w"), indent=0, sort_keys=True)
        print("hashes originales:", len(files)); return 0
    orig = json.load(open(H_ORIG))
    if arg == "--apply":
        log = {}
        for p in files:
            r = rel(p)
            if sha(p) != orig[r]:   # ya transformado (o modificado): no se reaplica
                continue
            if not needs(p):
                continue
            st = transform(p)
            log[r] = {"original_sha256": orig[r], "integracion_sha256": sha(p), "cambios": st}
        prev = json.load(open(LOG)) if os.path.isfile(LOG) else {}
        prev.update(log); json.dump(prev, open(LOG, "w"), indent=1, sort_keys=True)
        tot = collections.Counter()
        for v in prev.values(): tot.update(v["cambios"])
        print("piezas transformadas:", len(prev), dict(tot)); return 0
    if arg == "--verify":
        log = json.load(open(LOG)) if os.path.isfile(LOG) else {}
        bad = []
        for p in files:
            r = rel(p); h = sha(p)
            if r in log:
                if h != log[r]["integracion_sha256"]: bad.append(f"{r}: integracion modificada tras el registro")
                if needs(p): bad.append(f"{r}: aun contiene portales/mapas")
            elif h != orig[r]:
                bad.append(f"{r}: difiere del original sin registro de transformacion")
        print("verificado:", len(files), "archivos;", len(log), "transformados;", len(bad), "problemas")
        for b in bad[:30]: print("  ", b)
        return 1 if bad else 0
    print(__doc__); return 2


if __name__ == "__main__":
    sys.exit(main())
