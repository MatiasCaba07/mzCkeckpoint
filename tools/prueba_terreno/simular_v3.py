#!/usr/bin/env python3
"""SIMULACION (no es Minecraft): interprete minimo de los comandos generados + terreno sintetico.
Verifica la logica de las funciones (contadores, categorias, H, terraplen). No valida APIs reales de Minecraft."""
import re, os, math, random, sys
R = os.path.dirname(os.path.abspath(__file__)); F = R + "/datapack/data/mzcheckpoint/function/"
FN = {f[:-11]: open(F + f).read().splitlines() for f in os.listdir(F)}
NAT = {"grass_block", "dirt", "sand", "stone", "snow_block"}; REPL = {"air"}
class W:   # mundo sintetico
    def __init__(s, g, canopy=lambda x, z: 0, surf=lambda x, z: "grass_block", struct=lambda x, z: False, under=lambda x, z, d: "stone", unloaded=lambda x, z: False):
        s.g, s.canopy, s.surf, s.struct, s.under, s.unl, s.set = g, canopy, surf, struct, under, unloaded, {}
    def block(s, x, y, z):
        if (x, y, z) in s.set: return s.set[(x, y, z)]
        g = s.g(x, z)
        if y >= g: return "air"
        return s.surf(x, z) if y == g - 1 else s.under(x, z, g - y)
    def height(s, hm, x, z):
        if s.unl(x, z): return None
        return {"motion_blocking_no_leaves": s.g(x, z), "ocean_floor": s.g(x, z) + s.canopy(x, z), "world_surface": s.g(x, z) + s.canopy(x, z)}[hm]
class VM:
    def __init__(s, world, player=(24, 70, 40)): s.w, s.sc, s.st, s.probe, s.log, s.placed, s.sched, s.player = world, {}, {}, None, [], [], [], player
    def sv(s, n): return s.sc.get(n, 0)
    def rng(s, spec, v):
        if ".." not in spec: return v == int(spec)
        a, b = spec.split(".."); return (a == "" or v >= int(a)) and (b == "" or v <= int(b))
    def rel(s, pos, t): return [p + (int(c[1:] or 0) if c.startswith("~") else 0) if c.startswith("~") else int(c) for p, c in zip(pos, t)]
    def tagmatch(s, name, tag):
        if tag == "#mzcheckpoint:superficie_natural": return name in NAT
        if tag == "#mzcheckpoint:subsuelo_natural": return name in NAT or name in ("air", "water")
        if tag == "#mzcheckpoint:reemplazable": return name in REPL
        return name == tag.replace("minecraft:", "")
    def run(s, cmd, pos, depth=0):
        if depth > 40: raise RuntimeError("recursion")
        cmd = cmd.strip()
        if not cmd or cmd.startswith("#"): return
        t = cmd.split(" ")
        if t[0] == "scoreboard":
            if t[1] == "objectives": return
            a = t[3]
            if t[2] == "set": s.sc[a] = int(t[5])
            elif t[2] == "add": s.sc[a] = s.sv(a) + int(t[5])
            elif t[2] == "remove": s.sc[a] = s.sv(a) - int(t[5])
            elif t[2] == "operation":
                op, b = t[5], s.sv(t[6]); x = s.sv(a)
                s.sc[a] = {"=": b, "+=": x + b, "-=": x - b, "*=": x * b, "/=": x // b if b else x, "%=": x % b if b else x, "<": min(x, b), ">": max(x, b)}[op]
            return
        if t[0] == "summon":
            if "mzp" in cmd: s.probe = tuple(pos)
            return
        if t[0] == "kill": s.probe = None; return
        if t[0] in ("tellraw", "data"): s.log.append(cmd[:60]); return
        if t[0] == "schedule": s.sched.append(t[2]); return
        if t[0] == "place": s.placed.append(t[2]); return
        if t[0] == "setblock": x, y, z = s.rel(pos, t[1:4]); s.w.set[(x, y, z)] = t[4].replace("minecraft:", ""); return
        if t[0] == "function":
            for l in FN[t[1].split(":")[1]]: s.run(s.macro(l) if l.startswith("$") else l, pos, depth + 1)
            return
        if t[0] != "execute": raise ValueError("comando no soportado: " + cmd)
        i, pos, store = 1, list(pos), None
        while i < len(t):
            k = t[i]
            if k == "run": return s.run(" ".join(t[i + 1:]), pos, depth + 1) if store is None else s.runstore(" ".join(t[i + 1:]), store)
            if k == "positioned":
                if t[i + 1] == "over":
                    h = s.w.height(t[i + 2], pos[0], pos[2])
                    if h is None: return
                    pos[1] = h; i += 3
                else: pos = s.rel(pos, t[i + 1:i + 4]); i += 4
            elif k in ("if", "unless"):
                neg = k == "unless"; kind = t[i + 1]
                if kind == "score":
                    if t[i + 4] == "matches": ok = s.rng(t[i + 5], s.sv(t[i + 2])); i += 6
                    else: a, b = s.sv(t[i + 2]), s.sv(t[i + 5]); ok = {">": a > b, "<": a < b, "=": a == b}[t[i + 4]]; i += 7
                elif kind == "block": x, y, z = s.rel(pos, t[i + 2:i + 5]); ok = s.tagmatch(s.w.block(x, y, z), t[i + 5]); i += 6
                elif kind == "predicate": ok = s.w.struct(pos[0], pos[2]) and t[i + 2].endswith(("estructura_vanilla", "estructura_aldea")); i += 3
                elif kind == "entity": ok = s.probe is not None; i += 3
                elif kind == "loaded": ok = not s.w.unl(pos[0], pos[2]); i += 5
                elif kind == "biome": ok = False; i += 6
                else: raise ValueError(cmd)
                if ok == neg: return
            elif k == "store": store = t[i + 3]; i += 5   # store result score #x mz
            else: raise ValueError("token " + k + " en " + cmd)
    def macro(s, l): return l.replace("$(x)", str(s.st["x"])).replace("$(z)", str(s.st["z"])).replace("$execute", "execute", 1)
    def runstore(s, cmd, name):
        if cmd.startswith("place structure"): s.placed.append(cmd.split()[2]); s.sc[name] = 1
        elif "Pos[1]" in cmd and s.probe is not None: s.sc[name] = s.probe[1]
        elif "Pos[0]" in cmd: s.sc[name] = s.player[0]
        elif "Pos[2]" in cmd: s.sc[name] = s.player[2]
        elif "scoreboard players get" in cmd: s.st["x" if name.startswith("#x") else "z"] = s.sv(cmd.split()[-2])
        elif "if entity" in cmd: pass
def entry(world, player=(24, 70, 40), modo=0):
    vm = VM(world, player); vm.sc["#modo"] = modo
    # el ancla se calcula igual que en probar.mcfunction, pero aqui el jugador viene dado
    cx, cz = (player[0] // 16) * 16 + 8, (player[2] // 16) * 16 + 8
    vm.st = {"x": cx, "z": cz}; vm.sc.update({"#16": 16, "#m1": -1, "#2": 2, "#var": ((cx // 16) + (cz // 16)) % 2, "#x": cx, "#z": cz})
    vm.run("function mzcheckpoint:medir", [cx, 64, cz])   # medir = evaluar + informe + (modo 1) colocar_todo
    return vm, cx, cz
def terraform(vm, cx, cz):   # etapa_1 ya la lanzo colocar_todo; aqui se ejecutan las tareas programadas (schedule) en orden
    while vm.sched: vm.run("function " + vm.sched.pop(0), [cx, 64, cz])
if __name__ == "__main__":
    flat = lambda x, z: 64
    rnd = lambda x, z: 64 + (1 if (x // 9 + z // 7) % 3 == 0 else 0)
    bumpy = lambda x, z: 64 + round(1.6 * math.sin(x / 7.0) + 1.4 * math.cos(z / 9.0))
    slope_m = lambda x, z: 64 + (x - 24) // 9           # ladera moderada
    steep = lambda x, z: 64 + (x - 24) // 2             # montana pronunciada
    cases = [("1 llanura plana", W(flat), 1), ("2 desniveles pequenos", W(rnd), None), ("2b ondulado suave", W(bumpy), None), ("3 ladera moderada", W(slope_m), None),
             ("4 montana pronunciada", W(steep), 0), ("5 aldea cerca (a 40 bloques)", W(flat, struct=lambda x, z: x > 24 + 40), 0),
             ("agua en el anillo", W(flat, surf=lambda x, z: "water" if x > 40 else "grass_block"), 0), ("casa de jugador (suelo no natural)", W(flat, surf=lambda x, z: "oak_planks" if (x, z) == (24, 40) else "grass_block"), 0),
             ("arbol dentro de la huella", W(flat, canopy=lambda x, z: 6 if abs(x - 30) < 3 and abs(z - 40) < 3 else 0), 0), ("bunker subterraneo", W(flat, under=lambda x, z, d: "chest" if (d == 3 and x == 24) else "stone"), 0),
             ("chunk sin cargar", W(flat, unloaded=lambda x, z: x > 55), 0)]
    bad = 0
    for name, w, want in cases:
        vm, cx, cz = entry(w, modo=1); c = vm.sv("#cat"); keys = {k: vm.sv("#" + k) for k in ("c", "lo", "hi", "sl", "hc", "cl", "H", "agua", "malo", "estr", "copa_i", "sub", "nocarga")}
        print(f"{name:38s} cat={c} H={keys['H']} {keys}")
        if want is not None and c != want: print("   !! ESPERADO cat", want); bad += 1
        if c == 2:
            g0 = {(x, z): w.g(x, z) for x in range(cx - 60, cx + 60) for z in range(cz - 60, cz + 60)}
            terraform(vm, cx, cz); top = vm.sv("#top")
            def hh(x, z):
                y = g0[(x, z)]
                while (x, y, z) in w.set: y += 1
                return y
            filled = {(x, z) for (x, y, z) in w.set}; inside = [p for p in filled if cx - 24 <= p[0] <= cx + 23 and cz - 24 <= p[1] <= cz + 23]
            inf = lambda x, z: cx - 24 <= x <= cx + 23 and cz - 24 <= z <= cz + 23   # huella: la losa no esta en w.set
            maxstep = max([abs(hh(x, z) - hh(x + dx, z + dz)) for x in range(cx - 50, cx + 50) for z in range(cz - 50, cz + 50) for dx, dz in ((1, 0), (0, 1))
                           if ((x, z) in filled or (x + dx, z + dz) in filled) and not inf(x, z) and not inf(x + dx, z + dz)] or [0])
            gaps = sum(1 for (x, y, z) in w.set if y > g0[(x, z)] and (x, y - 1, z) not in w.set and y - 1 >= g0[(x, z)] and y != g0[(x, z)])
            above = sum(1 for (x, y, z) in w.set if y > top - 1)
            edge = [hh(cx + 24 + 0, z) for z in range(cz - 20, cz + 20)]
            print(f"   terraplen: columnas={len(filled)} en-huella={len(inside)} salto-max-entre-columnas={maxstep} huecos={gaps} bloques-sobre-losa={above} borde-este(top)={min(edge)}..{max(edge)} losa-top-y={top}")
            if inside or above or gaps: bad += 1; print("   !! FALLO")
    print("RESULTADO:", "OK" if not bad else f"{bad} fallos")
