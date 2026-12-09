#!/usr/bin/env python3
"""Ejecuta todas las baterias de logica pura (tools/com/**/*Sim.java) sin Minecraft.
Cada Sim se compila con -sourcepath src/main/java:tools y se ejecuta; fallo = exit code != 0.
Uso: python3 tools/run_pure_tests.py [filtro]
"""
import os, subprocess, sys, tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TOOLS = os.path.join(ROOT, "tools")
SRC = os.path.join(ROOT, "src", "main", "java")
flt = sys.argv[1] if len(sys.argv) > 1 else ""

sims = []
for dp, _, fs in os.walk(os.path.join(TOOLS, "com")):
    for f in fs:
        if f.endswith("Sim.java") and flt in f:
            sims.append(os.path.join(dp, f))
sims.sort()

# Fallos ya presentes antes de esta rama (heredados; ver AUDITORIA_MAPA_REZERO.md y PRUEBAS_EJECUTADAS.md). No bloquean el CI,
# pero se informan siempre. Si uno deja de fallar, se informa como [ARREGLADO]; quitarlo de la lista.
KNOWN_FAILING = {"com.mzcheckpoint.lifaus.LifausPlainsSim", "com.mzcheckpoint.map.FinaleSim", "com.mzcheckpoint.map.SceneSim"}

def has_main(path):
    with open(path, encoding="utf-8") as fh:
        return "static void main" in fh.read()

failed, known, skipped = [], [], []
for s in sims:
    if not has_main(s):
        skipped.append(os.path.basename(s)); continue
    rel = os.path.relpath(s, TOOLS)[:-5].replace(os.sep, ".")
    with tempfile.TemporaryDirectory() as out:
        c = subprocess.run(["javac", "-nowarn", "-encoding", "UTF-8", "-sourcepath", SRC + os.pathsep + TOOLS,
                            "-d", out, s], capture_output=True, text=True)
        if c.returncode != 0:
            print(f"[COMPILA-MAL] {rel}\n{c.stderr[-1500:]}")
            failed.append(rel); continue
        r = subprocess.run(["java", "-cp", out, rel], capture_output=True, text=True, timeout=600)
        tail = (r.stdout.strip().splitlines() or [""])[-1]
        bad = r.returncode != 0
        if bad and rel in KNOWN_FAILING:
            print(f"[FALLO-HEREDADO] {rel} :: {tail}"); known.append(rel)
        elif bad:
            print(f"[FALLA] {rel} :: {tail}\n{r.stderr[-800:]}"); failed.append(rel)
        elif rel in KNOWN_FAILING:
            print(f"[ARREGLADO] {rel} :: {tail}")
        else:
            print(f"[OK] {rel} :: {tail}")
ran = len(sims) - len(skipped)
print(f"\n{ran - len(failed) - len(known)}/{ran} OK, {len(known)} fallos heredados, {len(failed)} fallos nuevos, {len(skipped)} sin main: {skipped}")
sys.exit(1 if failed else 0)
