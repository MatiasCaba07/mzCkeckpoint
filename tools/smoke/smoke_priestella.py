#!/usr/bin/env python3
"""Priestella P8: arranca un servidor con el preset priestella_proto, genera cuatro zonas de la ciudad y mide tiempo, peso y block entities.
Tambien comprueba algunos bloques en los archivos guardados. Uso: smoke_priestella.py SERVER_DIR (el workflow escribe eula.txt)."""
import pathlib, re, sys, time

# ayudas (servidor, lectura de regiones) de la prueba de regiones
exec((pathlib.Path(__file__).parent / "smoke_regions.py").read_text().split("\nTPL = ")[0])

(SRV / "server.properties").write_text("level-type=mzcheckpoint\\:priestella_proto\nlevel-name=world\n"
    f"level-seed={SEED}\nonline-mode=false\nmax-tick-time=-1\npause-when-empty-seconds=0\nview-distance=4\n")

# zonas de 6x6 chunks (x, z del bloque de la esquina)
AREAS = {"centro": (-48, -48), "puerta_este": (752, -48), "casas_noroeste": (-304, -304), "lago_norte": (-48, -1200)}
SIDE = 96

s = Server()
start = time.time()
for name, (x, z) in AREAS.items():
    t = time.time()
    s.cmd(f"forceload add {x} {z} {x + SIDE - 1} {z + SIDE - 1}")
    for cx in range(x, x + SIDE, 16):
        for cz in range(z, z + SIDE, 16):
            while True:
                n = len(s.lines); s.cmd(f"execute if loaded {cx} 0 {cz}")
                if "passed" in s.wait(r"Test (passed|failed)", 120, n): break
                time.sleep(0.2)
    print(f"ZONA {name}: {time.time() - t:.1f} s", flush=True)
print(f"TOTAL {len(AREAS) * 36} chunks visibles en {time.time() - start:.1f} s", flush=True)
s.stop()

timing = [l for l in s.lines if "priestella chunk" in l]
print(timing[-1].strip() if timing else "sin datos de tiempo", flush=True)

region = Region(SRV / "world/region")
sizes, entities = [], []
for x, z in AREAS.values():
    for cx in range(x >> 4, (x + SIDE) >> 4):
        for cz in range(z >> 4, (z + SIDE) >> 4):
            data = (SRV / f"world/region/r.{cx >> 5}.{cz >> 5}.mca").read_bytes()
            i = 4 * ((cx & 31) + 32 * (cz & 31))
            off = int.from_bytes(data[i:i + 3], "big") * 4096
            sizes.append(int.from_bytes(data[off:off + 4], "big") / 1024)
            chunk = region.chunk(cx, cz)
            entities.append(len(chunk.get("block_entities", [])))
sizes.sort(); entities.sort()
print(f"PESO por chunk (KB comprimidos): media {sum(sizes) / len(sizes):.1f}, p95 {sizes[int(len(sizes) * .95)]:.1f}, max {sizes[-1]:.1f}")
print(f"BLOCK ENTITIES por chunk: media {sum(entities) / len(entities):.1f}, p95 {entities[int(len(entities) * .95)]}, max {entities[-1]}")

bad = []
def check(x, y, z, expected):
    got = region.block(x, y, z)
    print(("OK    " if got == "minecraft:" + expected else "FALLA ") + f"{x} {y} {z}: {got} (esperado {expected})")
    if got != "minecraft:" + expected: bad.append((x, y, z))

check(0, 46, 0 + 90, "water")          # foso o via junto al jardin
check(-1, 100, -1, "amethyst_block")     # antena del Ayuntamiento
check(807, 143, -1, "amethyst_block")  # cristal de la torre de la puerta este
check(-20, 62, -1180, "water")         # lago norte
errors = [l for l in s.lines if re.search(r"ERROR|Exception", l) and re.search(r"priestella|mzcheckpoint|Feature|biome", l, re.I)]
for l in errors[:10]: print(l.strip())
if bad or errors or not timing: sys.exit("FALLA")
print("OK")
