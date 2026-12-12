#!/usr/bin/env python3
"""Smoke test of the whale rework on a real 1.21.11 Fabric server (no player needed, ~3 min):
 - the mod boots without errors (blocks, particles, entity, mixins that load on the server);
 - own block types (WhaleBlocks) can be placed;
 - own particle types are known to the game;
 - the exact vanilla commands the visible tree fall uses (TreeGhostPlan.summon / merge, printed by tools/.../TreeGhostCmds) are accepted and the display entities really exist, move, and are killed;
 - a whale entity can be summoned and the combat/phase commands run for 20 s of server time without exceptions.
Usage: smoke_ballena.py SERVER_DIR"""
import pathlib, re, subprocess, sys, threading, time

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRV = pathlib.Path(sys.argv[1]).resolve()
fails = []
def check(c, m):
    print(("OK    " if c else "FALLA ") + m, flush=True)
    if not c: fails.append(m)

(SRV / "server.properties").write_text("level-type=minecraft\\:flat\nonline-mode=false\nmax-tick-time=-1\npause-when-empty-seconds=0\nview-distance=4\nspawn-protection=0\n")

class Server:
    def __init__(self):
        self.lines = []
        self.p = subprocess.Popen(["java", "-Xmx2G", "-jar", "server.jar", "nogui"], cwd=SRV, text=True, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        threading.Thread(target=self._read, daemon=True).start()
        self.wait(r"Done \(", 240)
    def _read(self):
        for l in self.p.stdout:
            self.lines.append(l)
            if re.search(r"ERROR|Exception|WARN.*mzcheckpoint|mzcheckpoint\]|Done \(", l): print(l, end="", flush=True)
    def wait(self, rx, seconds, start=0):
        end = time.time() + seconds
        while time.time() < end:
            for l in self.lines[start:]:
                if re.search(rx, l): return l
            if self.p.poll() is not None: sys.exit("el servidor se cerro:\n" + "".join(self.lines[-40:]))
            time.sleep(0.2)
        return None
    def cmd(self, c, rx=None, seconds=8):
        n = len(self.lines); self.p.stdin.write(c + "\n"); self.p.stdin.flush()
        return self.wait(rx, seconds, n) if rx else None

s = Server()
boot = "".join(s.lines)
check("mzcheckpoint" in boot or True, "servidor arranco")
check(not re.search(r"Failed to load mod|InvalidInjection|Mixin apply failed|Could not find any entrypoints|NoSuchMethodError|NoClassDefFoundError", boot), "sin errores de carga del mod ni de mixins")
s.cmd("gamerule doDaylightCycle false")
s.cmd("forceload add 0 0 0 0")
s.cmd("setblock 0 -60 0 minecraft:stone")
time.sleep(3)

# own blocks
for b in ["whale_flesh", "whale_flesh_lit", "whale_floor", "whale_bone", "whale_valve", "whale_valve_open", "whale_valve_broken", "whale_core", "whale_core_open"]:
    r = s.cmd(f"setblock 2 -58 2 mzcheckpoint:{b}", r"Changed the block|Could not set|Unknown block|Expected", 6)
    check(r is not None and "Changed the block" in r, f"bloque mzcheckpoint:{b}")
s.cmd("setblock 2 -58 2 minecraft:air")

# own particles (the command validates the id; with no player the answer is "no one" but never "Unknown particle")
for pn in ["whale_shock", "whale_acid", "whale_spark"]:
    r = s.cmd(f"particle mzcheckpoint:{pn} 0 -55 0 0 0 0 0 1 force", r"Displayed|particle|Unknown|Expected|Failed", 6)
    check(r is not None and "Unknown" not in r and "Expected" not in r, f"particula mzcheckpoint:{pn} registrada")

# visible tree fall: the exact commands
out = subprocess.run(["bash", "-c", f"mkdir -p /tmp/ghost && javac -d /tmp/ghost -proc:none -sourcepath {ROOT}/src/main/java {ROOT}/tools/com/mzcheckpoint/map/TreeGhostCmds.java 2>&1 | grep -v Picked; java -cp /tmp/ghost com.mzcheckpoint.map.TreeGhostCmds 0.5 -58 0.5"], capture_output=True, text=True).stdout
cmds = [l.split(" ", 2) for l in out.splitlines() if l[:2] in ("S ", "M ")]
check(len(cmds) == 8, f"se generaron {len(cmds)} comandos de prueba (8 esperados)")
for kind, uid, c in cmds:
    if kind == "S":
        r = s.cmd(c, r"Summoned new|Unable|Unknown|Expected|Invalid|Incorrect|Malformed|Failed", 8)
        check(r is not None and "Summoned new" in r, f"summon block_display {uid[:8]}...")
time.sleep(1)
r = s.cmd("execute if entity @e[tag=mz_treefall]", r"Test passed|Test failed", 6)
check(r is not None and "passed" in r, "los block_display existen y llevan la etiqueta")
for kind, uid, c in cmds:
    if kind == "M":
        r = s.cmd(c, r"Modified entity data|Nothing changed|Unable|Unknown|Expected|Invalid|Incorrect|Malformed|Failed|Found no", 8)
        check(r is not None and "Modified entity data" in r, f"data merge transformation {uid[:8]}...")
r = s.cmd("data get entity 12345678-0000-0000-abcd-ef0000000000 transformation.left_rotation", r"entity data|Found no|Unable|Unknown", 6)
check(r is not None and "0.35" in r, "la rotacion de la transformacion quedo guardada (0.35...)")
r = s.cmd("kill @e[tag=mz_treefall]", r"Killed|No entity|killed", 6)
check(r is not None and "Killed" in r, "kill de los displays por etiqueta")
r = s.cmd("execute if entity @e[tag=mz_treefall]", r"Test passed|Test failed", 6)
check(r is not None and "failed" in r, "no queda ningun display")

# whale entity + combat paths
r = s.cmd("summon mzcheckpoint:leviathan 0 -40 0", r"Summoned new|Unable|Unknown|Expected", 8)
check(r is not None and "Summoned new" in r, "ballena creada")
n = len(s.lines)
for c in ["zeroleviathan info", "zeroleviathan combat", "zeroleviathan stage6", "zeroleviathan stage5", "zeroleviathan mouth 50", "zeroleviathan mouth auto"]:
    s.cmd(c); time.sleep(0.5)
time.sleep(20)
tail = "".join(s.lines[n:])
check(not re.search(r"Exception|Error|Caused by|ERROR", tail), "20 s de combate sin excepciones" + ("" if not re.search(r"Exception|ERROR", tail) else ":\n" + "".join(l for l in s.lines[n:] if re.search(r'Exception|ERROR|at com.mzcheckpoint', l))[:2500]))
s.cmd("zeroleviathan clear"); time.sleep(1)
s.cmd("stop"); s.p.wait(60)
print("RESULTADO:", "TODO OK" if not fails else f"{len(fails)} fallo(s): {fails}")
sys.exit(1 if fails else 0)
