#!/usr/bin/env python3
"""Genera el datapack v3.1 (v3 + diagnostico por condicion) (funciones, tags, estructuras por altura). No toca NBT originales."""
import os, math, random, shutil, json
R = os.path.dirname(os.path.abspath(__file__)); D = R + "/datapack/data/mzcheckpoint"
for sub in ("function", "predicate", "tags/block"):
    shutil.rmtree(f"{D}/{sub}", ignore_errors=True); os.makedirs(f"{D}/{sub}")
for f in os.listdir(D + "/worldgen/structure"): os.remove(f"{D}/worldgen/structure/{f}")
def w(p, s): open(f"{D}/{p}", "w", newline="\n").write(s)
GX = [-42, -36, -30, -24, -18, -12, -6, 0, 6, 12, 18, 23, 29, 35, 41]   # rejilla de evaluacion (huella -24..23)
INNER = lambda v: -24 <= v <= 23
MAXH = 6
# ---- estructuras: una por altura H (start_height = H-5; la losa de la pieza tiene el suelo en y=4 local)
for h in range(MAXH + 1):
    w(f"worldgen/structure/terrain_test_h{h}.json", json.dumps({
        "type": "minecraft:jigsaw", "biomes": ["minecraft:plains"], "step": "surface_structures", "spawn_overrides": {},
        "terrain_adaptation": "none", "start_pool": "mzcheckpoint:terrain_test", "size": 1,
        "start_height": {"absolute": h - 5}, "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 80, "use_expansion_hack": False}, indent=1))
# ---- tags de bloques (lista blanca: solo se toca lo que esta aqui)
def tag(n, v): w(f"tags/block/{n}.json", json.dumps({"values": v}, indent=1))
tag("superficie_natural", [f"minecraft:{b}" for b in "grass_block dirt coarse_dirt podzol mycelium rooted_dirt mud clay sand red_sand gravel stone andesite diorite granite tuff snow_block snow terracotta red_terracotta orange_terracotta yellow_terracotta white_terracotta brown_terracotta light_gray_terracotta sandstone red_sandstone moss_block packed_ice".split()])
tag("subsuelo_natural", ["#minecraft:base_stone_overworld", "#minecraft:dirt", "#minecraft:sand", "minecraft:gravel", "minecraft:clay", "minecraft:sandstone", "minecraft:red_sandstone", "minecraft:terracotta", "minecraft:snow_block", "minecraft:air", "minecraft:water", "minecraft:lava", "minecraft:cave_air", "minecraft:mud", "minecraft:tuff", "minecraft:calcite", "minecraft:dripstone_block", "minecraft:amethyst_block", "#minecraft:coal_ores", "#minecraft:iron_ores", "#minecraft:copper_ores", "#minecraft:gold_ores", "#minecraft:redstone_ores", "#minecraft:lapis_ores", "#minecraft:diamond_ores", "#minecraft:emerald_ores"])
tag("reemplazable", ["minecraft:air", {"id": "#minecraft:replaceable", "required": False}, {"id": "#minecraft:flowers", "required": False}])
w("predicate/estructura_vanilla.json", json.dumps({"condition": "minecraft:any_of", "terms": [
    {"condition": "minecraft:location_check", "predicate": {"structures": "#minecraft:village"}},
    {"condition": "minecraft:location_check", "predicate": {"structures": ["minecraft:pillager_outpost", "minecraft:woodland_mansion", "minecraft:ancient_city", "minecraft:trail_ruins", "minecraft:desert_pyramid", "minecraft:jungle_pyramid", "minecraft:igloo", "minecraft:swamp_hut", "minecraft:stronghold", "minecraft:trial_chambers", "minecraft:ocean_monument", "minecraft:ocean_ruin_cold", "minecraft:ocean_ruin_warm", "minecraft:shipwreck", "minecraft:buried_treasure"] + [f"mzcheckpoint:terrain_test_h{h}" for h in range(MAXH + 1)]}}]}, indent=1))
w("predicate/propia.json", json.dumps({"condition": "minecraft:location_check", "predicate": {"structures": [f"mzcheckpoint:terrain_test_h{h}" for h in range(MAXH + 1)]}}))
# ===== V3.1: entrada, evaluador con contadores independientes, informe y diagnosticos aislados =====
OTRAS = ["minecraft:pillager_outpost", "minecraft:woodland_mansion", "minecraft:ancient_city", "minecraft:trail_ruins", "minecraft:desert_pyramid", "minecraft:jungle_pyramid", "minecraft:igloo",
         "minecraft:swamp_hut", "minecraft:stronghold", "minecraft:trial_chambers", "minecraft:ocean_monument", "minecraft:ocean_ruin_cold", "minecraft:ocean_ruin_warm", "minecraft:shipwreck",
         "minecraft:buried_treasure"] + [f"mzcheckpoint:terrain_test_h{h}" for h in range(MAXH + 1)]
w("predicate/estructura_aldea.json", json.dumps({"condition": "minecraft:location_check", "predicate": {"structures": "#minecraft:village"}}))
w("predicate/estructura_otra.json", json.dumps({"condition": "minecraft:location_check", "predicate": {"structures": OTRAS}}))
TX = lambda s, c="gray": '{"text":"' + s + '","color":"' + c + '"}'
SC = lambda n: '{"score":{"name":"#' + n + '","objective":"mz"}}'
TR = lambda *p: "tellraw @s [" + ",".join(p) + "]"
P = 'summon marker ~ ~ ~ {Tags:["mzp"]}'
READ = "execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]"
def entry(target, modo=None):
    o = ["scoreboard objectives add mz dummy", "scoreboard players set #16 mz 16", "scoreboard players set #m1 mz -1", "scoreboard players set #2 mz 2"]
    if modo is not None: o.append(f"scoreboard players set #modo mz {modo}")
    o += ["kill @e[type=marker,tag=mza]", 'execute at @s align xz run summon marker ~ ~ ~ {Tags:["mza"]}',
          "execute store result score #x mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[0]",
          "execute store result score #z mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[2]", "kill @e[type=marker,tag=mza]",
          "scoreboard players operation #px mz = #x mz", "scoreboard players operation #pz mz = #z mz",
          "scoreboard players operation #x mz /= #16 mz", "scoreboard players operation #z mz /= #16 mz",
          "scoreboard players operation #cx mz = #x mz", "scoreboard players operation #cz mz = #z mz",
          "scoreboard players operation #var mz = #x mz", "scoreboard players operation #var mz += #z mz", "scoreboard players operation #var mz %= #2 mz",
          "scoreboard players operation #x mz *= #16 mz", "scoreboard players operation #z mz *= #16 mz", "scoreboard players add #x mz 8", "scoreboard players add #z mz 8",
          "execute store result storage mzcheckpoint:t a.x int 1 run scoreboard players get #x mz", "execute store result storage mzcheckpoint:t a.z int 1 run scoreboard players get #z mz",
          f"function mzcheckpoint:{target} with storage mzcheckpoint:t a"]
    return "\n".join(o) + "\n"
w("function/probar.mcfunction", entry("medir", 0)); w("function/colocar.mcfunction", entry("medir", 1))
CNT = "agua malo estr copa_i copa_r sub nocarga n_sum n_load coord cat H r_Hmax e_aldea e_otra e_propia p_aldea p_otra p_propia".split()
def init(): return [f"scoreboard players set #{k} mz 0" for k in CNT] + ["scoreboard players set #lo mz 10000", "scoreboard players set #hi mz -10000", "scoreboard players set #flo mz 10000", "scoreboard players set #fhi mz -10000"]
def sample(i, j, dx, dz, parts):
    inner = INNER(dx) and INNER(dz); pos = f"positioned ~{dx} ~ ~{dz}"; mbx = f"{pos} positioned over motion_blocking_no_leaves"; o = []
    def first(name, cond, dy=None):   # desplazamiento (respecto al ancla) del primer punto que incumple
        o.extend([f"execute if score #{name} mz matches 0 {cond} run scoreboard players set #{name}_dx mz {dx}", f"execute if score #{name} mz matches 0 {cond} run scoreboard players set #{name}_dz mz {dz}"])
        if dy: o.append(f"execute if score #{name} mz matches 0 {cond} run scoreboard players set #{name}_dy mz {dy}")
    def count(name, cond): o.append(f"execute {cond} run scoreboard players add #{name} mz 1")
    if parts & {"h", "copa", "carga"}:
        o += ["scoreboard players set #g mz -9999", f"execute {mbx} run {P}"]
        if "carga" in parts: o.append(f"execute {pos} unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1")
        o += ["execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1", READ, "kill @e[type=marker,tag=mzp]",
              "execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1",
              "execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1",
              f"scoreboard players operation #h_{i}_{j} mz = #g mz", "scoreboard players operation #lo mz < #g mz", "scoreboard players operation #hi mz > #g mz"]
        if inner: o += ["scoreboard players operation #flo mz < #g mz", "scoreboard players operation #fhi mz > #g mz"]
        if dx == 0 and dz == 0: o.append(f"scoreboard players operation #c mz = #h_{i}_{j} mz")
    if "copa" in parts:
        n = "copa_i" if inner else "copa_r"
        o += ["scoreboard players set #g mz -9999", f"execute {pos} positioned over ocean_floor run {P}", READ, "kill @e[type=marker,tag=mzp]"]
        first(n, f"if score #g mz > #h_{i}_{j} mz"); o.append(f"execute if score #g mz > #h_{i}_{j} mz run scoreboard players add #{n} mz 1")
    if "agua" in parts:
        c = f"{mbx} if block ~ ~-1 ~ minecraft:water"; first("agua", c); count("agua", c)
    if "malo" in parts:
        c = f"{mbx} unless block ~ ~-1 ~ #mzcheckpoint:superficie_natural unless block ~ ~-1 ~ minecraft:water"; first("malo", c); count("malo", c)
    if "estr" in parts:
        c = f"{mbx} positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_vanilla"; first("estr", c); count("estr", c)
    if "estr3" in parts:
        for nm, pr in (("e_aldea", "estructura_aldea"), ("e_otra", "estructura_otra"), ("e_propia", "propia")):
            c = f"{mbx} positioned ~ ~-2 ~ if predicate mzcheckpoint:{pr}"; first(nm, c); count(nm, c)
    if "sub" in parts and inner:
        for dy in (3, 5):
            c = f"{mbx} positioned ~ ~-{dy} ~ unless block ~ ~ ~ #mzcheckpoint:subsuelo_natural"; first("sub", c, dy); count("sub", c)
    return o
def perim(parts):
    o = []
    for m in (54, 66):
        for t in range(-m, m + 1, 12):
            for (dx, dz) in ((t, -m), (t, m), (-m, t), (m, t)):
                b = f"execute positioned ~{dx} ~ ~{dz} positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:"
                if "estr" in parts: o.append(f"{b}estructura_vanilla run scoreboard players add #estr mz 1")
                if "estr3" in parts: o += [f"{b}{pr} run scoreboard players add #p_{nm} mz 1" for nm, pr in (("aldea", "estructura_aldea"), ("otra", "estructura_otra"), ("propia", "propia"))]
    return o
def grid(parts):
    o = []
    for i, dx in enumerate(GX):
        for j, dz in enumerate(GX): o += sample(i, j, dx, dz, parts)
    return o
def stats():
    o = ["scoreboard players set #sl mz 0"]
    for i in range(len(GX)):
        for j in range(len(GX)):
            for (a, b) in ((i + 1, j), (i, j + 1)):
                if a < len(GX) and b < len(GX):
                    o += [f"scoreboard players operation #t mz = #h_{i}_{j} mz", f"scoreboard players operation #t mz -= #h_{a}_{b} mz",
                          "execute if score #t mz matches ..-1 run scoreboard players operation #t mz *= #m1 mz", "scoreboard players operation #sl mz > #t mz"]
    return o + ["scoreboard players operation #hc mz = #fhi mz", "scoreboard players operation #hc mz -= #c mz", "scoreboard players operation #cl mz = #c mz", "scoreboard players operation #cl mz -= #flo mz",
                "scoreboard players operation #rg mz = #fhi mz", "scoreboard players operation #rg mz -= #flo mz", "scoreboard players operation #cla mz = #c mz", "scoreboard players operation #cla mz -= #lo mz",
                "scoreboard players set #Hmax mz 5", "scoreboard players operation #Hmax mz -= #cl mz", "execute if score #Hmax mz matches 7.. run scoreboard players set #Hmax mz 6",
                "scoreboard players operation #n_read mz = #nocarga mz", "scoreboard players operation #n_read mz -= #n_sum mz"]
ALL = {"h", "copa", "agua", "malo", "estr", "sub"}
RECH = ["scoreboard players set #rech mz 0",
        "execute if score #nocarga mz matches 1.. run scoreboard players set #rech mz 1", "execute if score #coord mz matches 1.. run scoreboard players set #rech mz 1",
        "execute if score #agua mz matches 1.. run scoreboard players set #rech mz 1", "execute if score #malo mz matches 1.. run scoreboard players set #rech mz 1",
        "execute if score #estr mz matches 1.. run scoreboard players set #rech mz 1", "execute if score #sub mz matches 1.. run scoreboard players set #rech mz 1",
        "execute if score #copa_i mz matches 1.. run scoreboard players set #rech mz 1", "execute if score #copa_r mz matches 9.. run scoreboard players set #rech mz 1",
        "execute if score #sl mz matches 4.. run scoreboard players set #rech mz 1", "execute if score #cla mz matches 7.. run scoreboard players set #rech mz 1",
        "execute if score #hc mz matches 9.. run scoreboard players set #rech mz 1"]
CATL = ["execute if score #rech mz matches 0 if score #rg mz matches ..1 run scoreboard players set #cat mz 1",
        "execute if score #rech mz matches 0 unless score #cat mz matches 1 run scoreboard players set #cat mz 2", "scoreboard players set #H mz 0",
        "execute if score #cat mz matches 1 if score #hc mz matches 1.. run scoreboard players operation #H mz = #hc mz", "execute if score #cat mz matches 2 run scoreboard players set #H mz 2",
        "scoreboard players operation #hh mz = #hc mz", "scoreboard players remove #hh mz 2",
        "execute if score #cat mz matches 2 if score #hh mz > #H mz run scoreboard players operation #H mz = #hh mz",
        # rechazo antes SILENCIOSO (H > Hmax): ahora deja la marca #r_Hmax (misma logica, solo se registra el motivo)
        "execute if score #cat mz matches 2 if score #H mz > #Hmax mz run scoreboard players set #r_Hmax mz 1",
        "execute if score #cat mz matches 1 if score #H mz > #Hmax mz run scoreboard players set #r_Hmax mz 1",
        "execute if score #r_Hmax mz matches 1 run scoreboard players set #cat mz 0",
        "scoreboard players operation #top mz = #c mz", "scoreboard players operation #top mz += #H mz", "scoreboard players set #mat mz 1",
        "execute positioned over world_surface if biome ~ ~ ~ minecraft:desert run scoreboard players set #mat mz 2",
        "execute positioned over world_surface if biome ~ ~ ~ #minecraft:is_beach run scoreboard players set #mat mz 2",
        "execute positioned over world_surface if biome ~ ~ ~ #minecraft:is_badlands run scoreboard players set #mat mz 3",
        *[f"execute positioned over world_surface if biome ~ ~ ~ minecraft:{b} run scoreboard players set #mat mz 4" for b in ("snowy_plains", "snowy_taiga", "snowy_beach", "ice_spikes", "snowy_slopes")],
        "execute positioned over world_surface if biome ~ ~ ~ #minecraft:is_mountain run scoreboard players set #mat mz 5"]
w("function/evaluar.mcfunction", "\n".join(["# evaluador: posicion = ancla (centro del chunk)", *init(), *grid(ALL), *perim({"estr"}), *stats(), *RECH, *CATL]) + "\n")
# ---- informe: cada condicion en su linea, con valor, limite y primer punto que incumple
def chk(name, fail, label, limit, extra=()):
    return [f"execute if score #{name} mz matches {fail} run " + TR(TX(f"  [FALLA] {label}: ", "red"), SC(name), TX(f" (limite: {limit})", "red"), *extra),
            f"execute unless score #{name} mz matches {fail} run " + TR(TX(f"  [ok] {label}: ", "green"), SC(name), *extra)]
def firstline(name, label, dy=False):
    return [f"execute if score #{name} mz matches 1.. run " + TR(TX(f"      primer caso ({label}) en ancla+(dx,dz)=(", "gold"), SC(name + "_dx"), TX(","), SC(name + "_dz"), TX(")" + (" a profundidad -" if dy else ""), "gold"), *([SC(name + "_dy")] if dy else []))]
w("function/informe_altura.mcfunction", "\n".join([
    TR(TX("  alturas: centro y=", "aqua"), SC("c"), TX(" | min total=", "aqua"), SC("lo"), TX(" max total=", "aqua"), SC("hi"), TX(" | huella: min=", "aqua"), SC("flo"), TX(" max=", "aqua"), SC("fhi")),
    *chk("sl", "4..", "pendiente max entre puntos vecinos (6 bloques)", "<=3"), *chk("cla", "7..", "centro menos minimo (huella+anillo)", "<=6"),
    *chk("hc", "9..", "terreno sube sobre el centro dentro de la huella", "<=8"),
    TR(TX("  info: baja en huella=", "gray"), SC("cl"), TX(" | rango huella=", "gray"), SC("rg"), TX(" (<=1 => categoria 1) | H=", "gray"), SC("H"), TX(" Hmax=", "gray"), SC("Hmax"))]) + "\n")
w("function/informe.mcfunction", "\n".join([TR(TX("[v3.1] INFORME POR CONDICION (cada linea es independiente):", "white")),
    *chk("nocarga", "1..", "puntos sin altura (chunk sin cargar o lectura fallida)", "0", [TX(" | marcador-no-creado=", "gray"), SC("n_sum"), TX(" lectura-fallida=", "gray"), SC("n_read")]),
    *chk("coord", "1..", "alturas fuera de -64..320 (coordenadas absurdas)", "0"),
    *chk("agua", "1..", "puntos con agua", "0"), *firstline("agua", "agua"),
    *chk("malo", "1..", "puntos con suelo no permitido", "0"), *firstline("malo", "bloque no permitido"),
    *chk("estr", "1..", "puntos en aldea/otra estructura (rejilla+margen)", "0"), *firstline("estr", "estructura"),
    *chk("sub", "1..", "subsuelo no permitido (-3/-5)", "0"), *firstline("sub", "subsuelo", True),
    *chk("copa_i", "1..", "hojas/copas dentro de la huella", "0"), *firstline("copa_i", "copa"),
    *chk("copa_r", "9..", "hojas/copas en el anillo", "<=8"),
    "function mzcheckpoint:informe_altura",
    f"execute if score #r_Hmax mz matches 1 run " + TR(TX("  [FALLA] H necesaria=", "red"), SC("H"), TX(" supera la maxima admitida Hmax=", "red"), SC("Hmax"), TX(" (la huella baja demasiado bajo el centro: baja=", "red"), SC("cl"), TX(")", "red")),
    f"execute if score #cat mz matches 0 if score #rech mz matches 0 unless score #r_Hmax mz matches 1 run " + TR(TX("  [!!] rechazo SIN condicion identificada: bug del evaluador", "dark_red"))]) + "\n")
w("function/medir.mcfunction", "\n".join(["# macro: $(x) $(z) = centro del chunk. Evalua y, si #modo=1 y hay categoria, coloca.",
    "$execute positioned $(x) 64 $(z) run function mzcheckpoint:evaluar",
    "scoreboard players operation #fx0 mz = #x mz", "scoreboard players remove #fx0 mz 24", "scoreboard players operation #fx1 mz = #x mz", "scoreboard players add #fx1 mz 23",
    "scoreboard players operation #fz0 mz = #z mz", "scoreboard players remove #fz0 mz 24", "scoreboard players operation #fz1 mz = #z mz", "scoreboard players add #fz1 mz 23",
    TR(TX("[v3.1] jugador x,z=", "gray"), SC("px"), TX(","), SC("pz"), TX(" | chunk "), SC("cx"), TX(","), SC("cz"), TX(" | ancla (centro del chunk) x,z="), SC("x"), TX(","), SC("z")),
    TR(TX("[v3.1] huella EVALUADA (hipotesis centrada): x "), SC("fx0"), TX(".."), SC("fx1"), TX(" z "), SC("fz0"), TX(".."), SC("fz1"), TX(" (48x48)")),
    "function mzcheckpoint:informe",
    f"execute if score #cat mz matches 1 run " + TR(TX("[v3.1] CATEGORIA 1: apto SIN terraformacion. H=", "green"), SC("H")),
    f"execute if score #cat mz matches 2 run " + TR(TX("[v3.1] CATEGORIA 2: apto CON terraformacion limitada. H=", "yellow"), SC("H"), TX(" (max admitida "), SC("Hmax"), TX(")")),
    f"execute if score #cat mz matches 0 run " + TR(TX("[v3.1] RECHAZADO: mira las lineas [FALLA] de arriba", "red")),
    'execute unless score #cat mz matches 1..2 if score #modo mz matches 1 run tellraw @s {"text":"[v3.1] no se coloco nada.","color":"red"}',
    "execute if score #cat mz matches 1..2 if score #modo mz matches 1 run function mzcheckpoint:colocar_todo with storage mzcheckpoint:t a"]) + "\n")
# ---- diagnosticos aislados (cada uno mide UNA familia de condiciones, sin categorias)
def diag(name, parts, extra_init=(), report=(), perim_parts=()):
    w(f"function/diag_{name}.mcfunction", entry(f"diag_{name}_m")); w(f"function/diag_{name}_m.mcfunction", f"$execute positioned $(x) 64 $(z) run function mzcheckpoint:diag_{name}_p\n")
    w(f"function/diag_{name}_p.mcfunction", "\n".join([*init(), *extra_init, *grid(parts), *perim(perim_parts), "scoreboard players operation #n_read mz = #nocarga mz", "scoreboard players operation #n_read mz -= #n_sum mz",
        *(stats() if "h" in parts else []), *report]) + "\n")
HDR = lambda s: TR(TX(f"[diag] {s}", "white"))
diag("carga", {"carga"}, report=[HDR("CARGA: 225 puntos de la rejilla 15x15 (+-42)"), TR(TX("  chunks no cargados (execute unless loaded): ", "gray"), SC("n_load")),
    TR(TX("  marcador no creado tras summon: ", "gray"), SC("n_sum"), TX(" | lectura Pos[1] fallida con marcador creado: ", "gray"), SC("n_read"), TX(" | alturas absurdas: "), SC("coord")),
    f"execute if score #nocarga mz matches 0 run " + TR(TX("  [ok] los 225 puntos dieron altura", "green")), f"execute if score #nocarga mz matches 1.. run " + TR(TX("  [FALLA] puntos sin altura: ", "red"), SC("nocarga"))])
diag("altura", {"h"}, report=[HDR("ALTURA/PENDIENTE (sin agua, bloques ni estructuras)"), "function mzcheckpoint:informe_altura"])
diag("agua", {"agua"}, report=[HDR("AGUA"), *chk("agua", "1..", "puntos con agua", "0"), *firstline("agua", "agua")])
diag("natural", {"malo", "sub"}, report=[HDR("BLOQUES NO PERMITIDOS"), *chk("malo", "1..", "superficie no permitida", "0"), *firstline("malo", "bloque"), *chk("sub", "1..", "subsuelo no permitido", "0"), *firstline("sub", "subsuelo", True)])
diag("copa", {"copa"}, report=[HDR("HOJAS/COPAS"), *chk("copa_i", "1..", "en la huella", "0"), *firstline("copa_i", "copa"), *chk("copa_r", "9..", "en el anillo", "<=8")])
diag("estructuras", {"estr3"}, perim_parts={"estr3"}, report=[HDR("ESTRUCTURAS (rejilla de 225 puntos y perimetro +-54/66)"),
    TR(TX("  rejilla: aldea=", "gray"), SC("e_aldea"), TX(" otras-vanilla+terrain_test=", "gray"), SC("e_otra"), TX(" terrain_test propia=", "gray"), SC("e_propia")),
    TR(TX("  perimetro: aldea=", "gray"), SC("p_aldea"), TX(" otras=", "gray"), SC("p_otra"), TX(" propia=", "gray"), SC("p_propia")), *firstline("e_aldea", "aldea"), *firstline("e_otra", "otra estructura"), *firstline("e_propia", "terrain_test previa")])
# coordenadas: jugador -> chunk -> ancla -> posicion real tras 'positioned' con macro
w("function/diag_coord.mcfunction", entry("diag_coord_m"))
w("function/diag_coord_m.mcfunction", "$execute positioned $(x) 64 $(z) run function mzcheckpoint:diag_coord_p\n")
w("function/diag_coord_p.mcfunction", "\n".join(["kill @e[type=marker,tag=mzq]", 'summon marker ~ ~ ~ {Tags:["mzq"]}',
    "execute store result score #qx mz run data get entity @e[type=marker,tag=mzq,limit=1] Pos[0]", "execute store result score #qz mz run data get entity @e[type=marker,tag=mzq,limit=1] Pos[2]", "kill @e[type=marker,tag=mzq]",
    "scoreboard players operation #ex mz = #qx mz", "scoreboard players operation #ex mz -= #x mz", "scoreboard players operation #ez mz = #qz mz", "scoreboard players operation #ez mz -= #z mz",
    "scoreboard players operation #dpx mz = #px mz", "scoreboard players operation #dpx mz -= #x mz", "scoreboard players operation #dpz mz = #pz mz", "scoreboard players operation #dpz mz -= #z mz",
    HDR("COORDENADAS"), TR(TX("  jugador (bloque) x,z=", "gray"), SC("px"), TX(","), SC("pz"), TX(" | chunk "), SC("cx"), TX(","), SC("cz"), TX(" | esquina del chunk "), SC("cx"), TX("*16, "), SC("cz"), TX("*16 | ancla x,z="), SC("x"), TX(","), SC("z")),
    TR(TX("  posicion real tras positioned (suelo): x,z=", "gray"), SC("qx"), TX(","), SC("qz"), TX(" | error vs ancla: "), SC("ex"), TX(","), SC("ez")),
    "execute if score #ex mz matches 0 if score #ez mz matches 0 run " + TR(TX("  [ok] la macro posiciona exactamente en el ancla", "green")),
    "execute unless score #ex mz matches 0 run " + TR(TX("  [FALLA] error de coordenadas X en la macro", "red")), "execute unless score #ez mz matches 0 run " + TR(TX("  [FALLA] error de coordenadas Z en la macro", "red")),
    "execute if score #dpx mz matches -8..7 if score #dpz mz matches -8..7 run " + TR(TX("  [ok] el jugador esta dentro del chunk del ancla (diferencias -8..7)", "green")),
    "execute unless score #dpx mz matches -8..7 run " + TR(TX("  [FALLA] el ancla no corresponde al chunk del jugador en X", "red")), "execute unless score #dpz mz matches -8..7 run " + TR(TX("  [FALLA] el ancla no corresponde al chunk del jugador en Z", "red"))]) + "\n")
# tags, predicados y bioma en el ancla (una linea SI/NO cada uno)
def yn(label, head, kw_line):
    return [f"execute {head} if {kw_line} run " + TR(TX(f"  {label}: SI", "green")), f"execute {head} unless {kw_line} run " + TR(TX(f"  {label}: NO", "yellow"))]
S = "positioned over motion_blocking_no_leaves"
w("function/diag_tags.mcfunction", entry("diag_tags_m")); w("function/diag_tags_m.mcfunction", "$execute positioned $(x) 64 $(z) run function mzcheckpoint:diag_tags_p\n")
w("function/diag_tags_p.mcfunction", "\n".join([HDR("TAGS Y PREDICADOS en el ancla (superficie = bloque bajo la altura motion_blocking_no_leaves)"),
    *yn("superficie en #mzcheckpoint:superficie_natural", S, "block ~ ~-1 ~ #mzcheckpoint:superficie_natural"), *yn("superficie en #minecraft:dirt", S, "block ~ ~-1 ~ #minecraft:dirt"),
    *yn("superficie es agua", S, "block ~ ~-1 ~ minecraft:water"),
    *yn("-2 bajo superficie en #mzcheckpoint:subsuelo_natural", S, "block ~ ~-3 ~ #mzcheckpoint:subsuelo_natural"), *yn("-4 bajo superficie en #mzcheckpoint:subsuelo_natural", S, "block ~ ~-5 ~ #mzcheckpoint:subsuelo_natural"),
    *yn("aire sobre suelo en #mzcheckpoint:reemplazable", S, "block ~ ~ ~ #mzcheckpoint:reemplazable"), *yn("aire sobre suelo en #minecraft:replaceable", S, "block ~ ~ ~ #minecraft:replaceable"),
    *yn("predicado estructura_vanilla", S + " positioned ~ ~-2 ~", "predicate mzcheckpoint:estructura_vanilla"), *yn("predicado propia (terrain_test)", S + " positioned ~ ~-2 ~", "predicate mzcheckpoint:propia")]) + "\n")
BIO = ["minecraft:desert", "#minecraft:is_beach", "#minecraft:is_badlands", "minecraft:snowy_plains", "minecraft:snowy_taiga", "minecraft:snowy_beach", "minecraft:ice_spikes", "minecraft:snowy_slopes", "#minecraft:is_mountain"]
w("function/diag_bioma.mcfunction", entry("diag_bioma_m")); w("function/diag_bioma_m.mcfunction", "$execute positioned $(x) 64 $(z) run function mzcheckpoint:diag_bioma_p\n")
w("function/diag_bioma_p.mcfunction", "\n".join([HDR("BIOMA en el ancla (sintaxis execute if biome; si esta funcion carga, la sintaxis fue aceptada)"), *[l for b in BIO for l in yn(b, "positioned over world_surface", f"biome ~ ~ ~ {b}")]]) + "\n")
w("function/diag_todo.mcfunction", "\n".join(f"function mzcheckpoint:diag_{n}" for n in ("coord", "carga", "altura", "agua", "natural", "copa", "estructuras", "tags", "bioma")) + "\n")
# ---- forma del terraplen (ruido de valor suave determinista, 2 variantes). s = descenso del terraplen respecto a la cima de la losa
def vnoise(seed, cell):
    rnd = {}
    def g(ix, iz):
        if (ix, iz) not in rnd: rnd[(ix, iz)] = random.Random(seed * 1000003 + ix * 7919 + iz * 104729).random()
        return rnd[(ix, iz)]
    def f(x, z):
        ix, iz = math.floor(x / cell), math.floor(z / cell); fx, fz = x / cell - ix, z / cell - iz
        sx, sz = fx * fx * (3 - 2 * fx), fz * fz * (3 - 2 * fz)
        a = g(ix, iz) * (1 - sx) + g(ix + 1, iz) * sx; b = g(ix, iz + 1) * (1 - sx) + g(ix + 1, iz + 1) * sx
        return a * (1 - sz) + b * sz
    return f
def shape(variant):
    n, k = vnoise(11 + variant, 5.0), vnoise(97 + variant, 14.0); cols = []
    for dx in range(-44, 44):
        for dz in range(-44, 44):
            ex, ez = max(-24 - dx, 0, dx - 23), max(-24 - dz, 0, dz - 23); dist = math.hypot(ex, ez)
            if dist <= 0: continue
            s = int(math.floor(dist * (0.38 + 0.45 * k(dx, dz)) + 1.6 * (n(dx, dz) - 0.5) + 0.5)); s = max(s, 0)
            if s <= 5: cols.append((dx, dz, s))
    return cols
SHAPES = [shape(0), shape(1)]
# ---- colocacion: ahora informa si 'place structure' tuvo exito y solo terraforma si se coloco
w("function/colocar_todo.mcfunction", "\n".join(["scoreboard players set #pl mz 0", "$execute positioned $(x) 64 $(z) run function mzcheckpoint:colocar_est",
    "execute if score #pl mz matches 1 run " + TR(TX("[colocar] place structure: OK (orden aceptada). Ahora de pie sobre la losa ejecuta /function mzcheckpoint:huella", "green")),
    "execute unless score #pl mz matches 1 run " + TR(TX("[colocar] ERROR DE COLOCACION: place structure fallo (lee el mensaje rojo de Minecraft justo arriba). No se terraformo.", "red")),
    "execute if score #cat mz matches 2 if score #pl mz matches 1 run function mzcheckpoint:etapa_1"]) + "\n")
w("function/colocar_est.mcfunction", "\n".join(f"execute if score #H mz matches {h} store success score #pl mz run place structure mzcheckpoint:terrain_test_h{h}" for h in range(MAXH + 1)) + "\n")
STAGES = 3
for v, cols in enumerate(SHAPES):
    cols.sort(key=lambda c: (c[0] * 3 + c[1]) % STAGES * 100000 + c[0] * 100 + c[1])
    per = [[] for _ in range(STAGES)]
    for idx, c in enumerate(cols): per[idx * STAGES // len(cols)].append(c)
    for st in range(STAGES):
        w(f"function/terra_{'ab'[v]}_{st+1}.mcfunction", "\n".join(
            f"scoreboard players set #s mz {s}\nexecute positioned ~{dx} ~ ~{dz} positioned over motion_blocking_no_leaves run function mzcheckpoint:col" for dx, dz, s in per[st]) + "\n")
for st in range(1, STAGES + 1):
    nxt = f"schedule function mzcheckpoint:etapa_{st+1} 1t" if st < STAGES else 'tellraw @a {"text":"[v3] terraformacion terminada.","color":"green"}'
    w(f"function/etapa_{st}.mcfunction", f"function mzcheckpoint:etapa_{st}_m with storage mzcheckpoint:t a\n{nxt}\n")
    w(f"function/etapa_{st}_m.mcfunction", f"$execute if score #var mz matches 0 positioned $(x) 64 $(z) run function mzcheckpoint:terra_a_{st}\n$execute if score #var mz matches 1 positioned $(x) 64 $(z) run function mzcheckpoint:terra_b_{st}\n")
# col: se ejecuta en (x, g, z) con g = primer bloque libre sobre el suelo. d = (c+H) - g - s = altura a rellenar.
w("function/col.mcfunction", "\n".join(["scoreboard players set #g mz -9999", P, READ, "kill @e[type=marker,tag=mzp]",
    "scoreboard players operation #d mz = #top mz", "scoreboard players operation #d mz -= #g mz", "scoreboard players operation #d mz -= #s mz",
    "execute if score #g mz matches -9999 run scoreboard players set #d mz 0",
    "execute if score #d mz matches 1.. run function mzcheckpoint:col_fill"]) + "\n")
MAT = {1: ("grass_block", "dirt", "stone"), 2: ("sand", "sand", "sandstone"), 3: ("red_sand", "terracotta", "terracotta"), 4: ("snow_block", "dirt", "stone"), 5: ("stone", "stone", "stone")}
w("function/col_fill.mcfunction", "\n".join(f"execute if score #mat mz matches {m} run function mzcheckpoint:fill_{m}" for m in MAT) + "\n")
for m, (top, fil, deep) in MAT.items():
    out = []
    for k in range(1, 13):                       # capa k (y = g+k-1); cima si d==k, relleno 3 capas bajo la cima, el resto profundo
        ok = f"if block ~ ~{k-1} ~ #mzcheckpoint:reemplazable"
        out += [f"execute if score #d mz matches {k} {ok} run setblock ~ ~{k-1} ~ minecraft:{top}",
                f"execute if score #d mz matches {k+1}..{k+3} {ok} run setblock ~ ~{k-1} ~ minecraft:{fil}",
                f"execute if score #d mz matches {k+4}.. {ok} run setblock ~ ~{k-1} ~ minecraft:{deep}"]
    w(f"function/fill_{m}.mcfunction", "\n".join(out) + "\n")
# ---- huella: mide la pieza REAL con el predicado 'structures' (de pie DENTRO de la pieza) y la compara con lo evaluado
HP = [(a, b) for a in (-24, -12, 0, 12, 23) for b in (-24, -12, 0, 12, 23)]; OP = [(a, b) for a in (-26, 26, -40, 40) for b in (-12, 0, 12)]
w("function/huella_m.mcfunction", "\n".join(["# 25 puntos dentro y 12 fuera, alrededor del ANCLA (hipotesis centrada)",
    *[f"$execute positioned $(x) ~ $(z) positioned ~{a} ~ ~{b} if predicate mzcheckpoint:propia run scoreboard players add #in mz 1" for a, b in HP],
    *[f"$execute positioned $(x) ~ $(z) positioned ~{a} ~ ~{b} if predicate mzcheckpoint:propia run scoreboard players add #out mz 1" for a, b in OP]]) + "\n")
def scan(name, axis, rng):
    o = []
    for d in rng:
        p = {"x": f"~{d} ~ ~", "z": f"~ ~ ~{d}", "y": f"~ ~{d} ~"}[axis]
        o += [f"execute if score #{name}min mz matches 9999 positioned {p} if predicate mzcheckpoint:propia run scoreboard players set #{name}min mz {d}",
              f"execute positioned {p} if predicate mzcheckpoint:propia run scoreboard players set #{name}max mz {d}"]
    return o
HD = lambda s: TR(TX(f"[huella] {s}", "white"))
w("function/huella.mcfunction", "\n".join([
    "scoreboard objectives add mz dummy", "scoreboard players set #16 mz 16", "scoreboard players set #2 mz 2", "scoreboard players set #in mz 0", "scoreboard players set #out mz 0", "kill @e[type=marker,tag=mza]",
    'execute at @s align xyz run summon marker ~ ~ ~ {Tags:["mza"]}',
    *[f"execute store result score #p{c} mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[{k}]" for c, k in (("x", 0), ("y", 1), ("z", 2))], "kill @e[type=marker,tag=mza]",
    "scoreboard players operation #X0 mz = #px mz", "scoreboard players operation #X0 mz /= #16 mz", "scoreboard players operation #X0 mz *= #16 mz",
    "scoreboard players operation #Z0 mz = #pz mz", "scoreboard players operation #Z0 mz /= #16 mz", "scoreboard players operation #Z0 mz *= #16 mz",
    "scoreboard players operation #ax mz = #X0 mz", "scoreboard players add #ax mz 8", "scoreboard players operation #az mz = #Z0 mz", "scoreboard players add #az mz 8",
    *[f"execute store result storage mzcheckpoint:t a.{c} int 1 run scoreboard players get #a{c} mz" for c in "xz"],
    "function mzcheckpoint:huella_m with storage mzcheckpoint:t a",
    *[f"scoreboard players set #{n}min mz 9999\nscoreboard players set #{n}max mz -9999" for n in "xyz"],
    "scoreboard players set #dentro mz 0", "execute if predicate mzcheckpoint:propia run scoreboard players set #dentro mz 1",
    *scan("x", "x", range(-120, 121)), *scan("z", "z", range(-120, 121)), *scan("y", "y", range(-30, 41)),
    *[f"scoreboard players operation #{n}min mz += #p{n} mz\nscoreboard players operation #{n}max mz += #p{n} mz" for n in "xyz"],
    "scoreboard players operation #wx mz = #xmax mz", "scoreboard players operation #wx mz -= #xmin mz", "scoreboard players add #wx mz 1",
    "scoreboard players operation #wz mz = #zmax mz", "scoreboard players operation #wz mz -= #zmin mz", "scoreboard players add #wz mz 1",
    "scoreboard players operation #wy mz = #ymax mz", "scoreboard players operation #wy mz -= #ymin mz", "scoreboard players add #wy mz 1",
    "scoreboard players operation #mx mz = #xmin mz", "scoreboard players operation #mx mz += #xmax mz", "scoreboard players operation #mx mz /= #2 mz",
    "scoreboard players operation #mz2 mz = #zmin mz", "scoreboard players operation #mz2 mz += #zmax mz", "scoreboard players operation #mz2 mz /= #2 mz",
    # diferencias medido - evaluado (huella evaluada = ancla-24..ancla+23)
    "scoreboard players operation #e1 mz = #xmin mz", "scoreboard players operation #e1 mz -= #ax mz", "scoreboard players add #e1 mz 24",
    "scoreboard players operation #e2 mz = #xmax mz", "scoreboard players operation #e2 mz -= #ax mz", "scoreboard players remove #e2 mz 23",
    "scoreboard players operation #e3 mz = #zmin mz", "scoreboard players operation #e3 mz -= #az mz", "scoreboard players add #e3 mz 24",
    "scoreboard players operation #e4 mz = #zmax mz", "scoreboard players operation #e4 mz -= #az mz", "scoreboard players remove #e4 mz 23",
    "scoreboard players operation #o1 mz = #xmin mz", "scoreboard players operation #o1 mz -= #X0 mz", "scoreboard players operation #o2 mz = #xmax mz", "scoreboard players operation #o2 mz -= #X0 mz",
    "scoreboard players operation #o3 mz = #zmin mz", "scoreboard players operation #o3 mz -= #Z0 mz", "scoreboard players operation #o4 mz = #zmax mz", "scoreboard players operation #o4 mz -= #Z0 mz",
    "scoreboard players operation #yd mz = #ymin mz", "scoreboard players operation #yd mz -= #c mz", "scoreboard players operation #yd mz -= #H mz", "scoreboard players add #yd mz 5",
    "execute if score #dentro mz matches 0 run " + TR(TX("[huella] ERROR: el predicado structures NO te detecta en tu posicion. Ponte de pie SOBRE la losa, dentro de la pieza (y entre suelo y techo), y repite. Los numeros de abajo no son fiables.", "red")),
    HD("referencia"), TR(TX("  jugador x,y,z=", "gray"), SC("px"), TX(","), SC("py"), TX(","), SC("pz"), TX(" | esquina del chunk X0,Z0="), SC("X0"), TX(","), SC("Z0"), TX(" | ancla evaluada (centro) ="), SC("ax"), TX(","), SC("az")),
    TR(TX("  altura de referencia de la ultima evaluacion: centro y=", "gray"), SC("c"), TX(" H="), SC("H"), TX(" (0 si no hubo evaluacion; pie del mismo chunk)")),
    HD("huella EVALUADA (hipotesis centrada)"), TR(TX("  x ", "gray"), SC("fx0"), TX(".."), SC("fx1"), TX(" z "), SC("fz0"), TX(".."), SC("fz1"), TX(" | dimensiones esperadas 48 x 13 x 48 (x,y,z)")),
    HD("huella MEDIDA (predicado structures, escaneo +-120 en x,z y -30..+40 en y)"),
    TR(TX("  x ", "gray"), SC("xmin"), TX(".."), SC("xmax"), TX(" (ancho "), SC("wx"), TX(") | z "), SC("zmin"), TX(".."), SC("zmax"), TX(" (ancho "), SC("wz"), TX(") | y "), SC("ymin"), TX(".."), SC("ymax"), TX(" (alto "), SC("wy"), TX(")")),
    TR(TX("  centro medido x,z=", "gray"), SC("mx"), TX(","), SC("mz2"), TX(" | centro evaluado (ancla) x,z="), SC("ax"), TX(","), SC("az")),
    TR(TX("  medido relativo a la esquina del chunk: x ", "gray"), SC("o1"), TX(".."), SC("o2"), TX(" z "), SC("o3"), TX(".."), SC("o4"), TX("  (centrado esperaria -16..31; esquina sin rotar 0..47; esquina rotada -47..0 en algun eje)")),
    TR(TX("  error medido-evaluado: xmin ", "gray"), SC("e1"), TX(" xmax "), SC("e2"), TX(" zmin "), SC("e3"), TX(" zmax "), SC("e4"), TX(" | desvio y informativo = ymin-(c+H-5), depende de la altura base del generador en el centro REAL de la pieza: "), SC("yd")),
    "execute if score #e1 mz matches 0 if score #e2 mz matches 0 if score #e3 mz matches 0 if score #e4 mz matches 0 run " + TR(TX("  [ok] la pieza colocada COINCIDE con la huella evaluada (en ESTA colocacion)", "green")),
    "execute unless score #e1 mz matches 0 run " + TR(TX("  [FALLA] huella desalineada: la pieza NO ocupa la zona evaluada (ver error arriba)", "red")),
    "execute unless score #e2 mz matches 0 run " + TR(TX("  [FALLA] huella desalineada en el borde maximo X", "red")), "execute unless score #e3 mz matches 0 run " + TR(TX("  [FALLA] huella desalineada en el borde minimo Z", "red")), "execute unless score #e4 mz matches 0 run " + TR(TX("  [FALLA] huella desalineada en el borde maximo Z", "red")),
    "execute if score #wx mz matches 48 if score #wy mz matches 13 if score #wz mz matches 48 run " + TR(TX("  [ok] dimensiones 48x13x48", "green")),
    "execute unless score #wx mz matches 48 run " + TR(TX("  [FALLA] ancho X distinto de 48 (el escaneo llega a +-120; o no estabas dentro)", "red")), "execute unless score #wz mz matches 48 run " + TR(TX("  [FALLA] ancho Z distinto de 48", "red")), "execute unless score #wy mz matches 13 run " + TR(TX("  [FALLA] alto distinto de 13", "red")),
    TR(TX("  puntos de control (25 dentro / 12 fuera, alrededor del ancla): dentro=", "gray"), SC("in"), TX(" fuera="), SC("out"), TX(" (esperado 25 y 0 solo si la hipotesis centrada es cierta)"))]) + "\n")
w("function/reiniciar.mcfunction", "\n".join(["kill @e[type=marker,tag=mzp]", "kill @e[type=marker,tag=mza]", "kill @e[type=marker,tag=mzq]", *[f"schedule clear mzcheckpoint:etapa_{s}" for s in range(1, STAGES + 1)],
    "scoreboard objectives remove mz", "data remove storage mzcheckpoint:t a",
    'tellraw @s {"text":"[v3.1] estado reiniciado (marcadores, tareas programadas y puntuaciones). Los bloques ya colocados NO se deshacen: prueba en una copia del mundo.","color":"yellow"}']) + "\n")
print("columnas por variante:", [len(s) for s in SHAPES], "| lineas evaluar:", sum(1 for _ in open(f"{D}/function/evaluar.mcfunction")))
