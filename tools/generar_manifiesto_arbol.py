#!/usr/bin/env python3
"""Genera src/main/resources/data/mzcheckpoint/great_tree.bin: la lista de bloques que pertenecen al Gran Arbol, leida del mapa ORIGINAL (paquete del mundo base).
Pertenece al arbol = oak_wood / oak_leaves / dark_oak_leaves dentro de la caja (map/MapTree) Y conectado (26 vecinos) con el tronco (semilla 152,80,-1288).
Lo que no se puede demostrar conectado (37 hojas sueltas en el mapa original) NO entra: se conserva.
Uso: python3 -I tools/generar_manifiesto_arbol.py "<carpeta region del mapa>" [salida]"""
import hashlib, os, struct, sys, zlib
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import mca_lector as mca
X0, X1, Y0, Y1, Z0, Z1 = 80, 211, 69, 207, -1350, -1230
SEED = (152, 80, -1288)
DX, DY, DZ = X1 - X0 + 1, Y1 - Y0 + 1, Z1 - Z0 + 1
def idx(x, y, z): return ((y - Y0) * DZ + (z - Z0)) * DX + (x - X0)
def main():
    base = sys.argv[1].rstrip('/') + '/'
    out = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/data/mzcheckpoint/great_tree.bin')
    wood, leaf = set(), set()
    for cx in range(X0 >> 4, (X1 >> 4) + 1):
        for cz in range(Z0 >> 4, (Z1 >> 4) + 1):
            c = mca.chunk(base + 'r.%d.%d.mca' % (cx >> 5, cz >> 5), cx, cz)
            if not c: continue
            for (x, y, z), n in mca.blocks(c).items():
                if X0 <= x <= X1 and Z0 <= z <= Z1 and Y0 <= y <= Y1:
                    if n == 'minecraft:oak_wood': wood.add((x, y, z))
                    elif n in ('minecraft:oak_leaves', 'minecraft:dark_oak_leaves'): leaf.add((x, y, z))
    allb = wood | leaf
    assert SEED in wood, 'semilla del tronco no es oak_wood'
    comp, st = {SEED}, [SEED]
    nb = [(a, b, c) for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1) if (a, b, c) != (0, 0, 0)]
    while st:
        x, y, z = st.pop()
        for a, b, c in nb:
            p = (x + a, y + b, z + c)
            if p in allb and p not in comp: comp.add(p); st.append(p)
    cw, cl = comp & wood, comp & leaf
    n = DX * DY * DZ
    bw, bl = bytearray((n + 7) // 8), bytearray((n + 7) // 8)
    for (x, y, z) in cw: i = idx(x, y, z); bw[i >> 3] |= 1 << (i & 7)
    for (x, y, z) in cl: i = idx(x, y, z); bl[i >> 3] |= 1 << (i & 7)
    body = bytes(bw) + bytes(bl)
    head = b'ZCT1' + struct.pack('>8i', X0, Y0, Z0, DX, DY, DZ, len(cw), len(cl)) + hashlib.sha256(body).digest()
    os.makedirs(os.path.dirname(out), exist_ok=True)
    open(out, 'wb').write(zlib.compress(head + body, 9))
    print('manifiesto: madera=%d hojas=%d (excluidas sueltas: madera=%d hojas=%d) -> %s (%d bytes)' % (len(cw), len(cl), len(wood - comp), len(leaf - comp), out, os.path.getsize(out)))
main()
