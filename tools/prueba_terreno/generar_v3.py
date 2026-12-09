#!/usr/bin/env python3
"""Genera el datapack v3 (funciones, tags, estructuras por altura). No toca NBT originales."""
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
# ---- punto de entrada: calcula el ancla = centro del chunk del jugador
def entry(name, modo):
    return f"""scoreboard objectives add mz dummy
scoreboard players set #16 mz 16
scoreboard players set #m1 mz -1
scoreboard players set #2 mz 2
scoreboard players set #modo mz {modo}
kill @e[type=marker,tag=mza]
execute at @s align xz run summon marker ~ ~ ~ {{Tags:["mza"]}}
execute store result score #x mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[0]
execute store result score #z mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[2]
kill @e[type=marker,tag=mza]
scoreboard players operation #x mz /= #16 mz
scoreboard players operation #z mz /= #16 mz
scoreboard players operation #var mz = #x mz
scoreboard players operation #var mz += #z mz
scoreboard players operation #var mz %= #2 mz
scoreboard players operation #x mz *= #16 mz
scoreboard players operation #z mz *= #16 mz
scoreboard players add #x mz 8
scoreboard players add #z mz 8
execute store result storage mzcheckpoint:t a.x int 1 run scoreboard players get #x mz
execute store result storage mzcheckpoint:t a.z int 1 run scoreboard players get #z mz
function mzcheckpoint:medir with storage mzcheckpoint:t a
"""
w("function/probar.mcfunction", entry("probar", 0)); w("function/colocar.mcfunction", entry("colocar", 1))
# ---- evaluador
P = 'summon marker ~ ~ ~ {Tags:["mzp"]}'
READ = "execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]"
L = ["# evaluador: se ejecuta con la posicion = ancla. Contadores: #agua #malo #estr #copa_i #copa_r #sub #nocarga #pend #lo #hi #c",
     *[f"scoreboard players set #{k} mz 0" for k in "agua malo estr copa_i copa_r sub nocarga pend cat H".split()],
     "scoreboard players set #lo mz 10000", "scoreboard players set #hi mz -10000", "scoreboard players set #flo mz 10000", "scoreboard players set #fhi mz -10000"]
for i, dx in enumerate(GX):
    for j, dz in enumerate(GX):
        at = f"execute positioned ~{dx} ~ ~{dz}"
        mb = f"{at} positioned over motion_blocking_no_leaves"
        inner = INNER(dx) and INNER(dz)
        L += ["scoreboard players set #g mz -9999", f"{mb} run {P}", READ, "kill @e[type=marker,tag=mzp]",
              "execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1",
              f"scoreboard players operation #h_{i}_{j} mz = #g mz",
              "scoreboard players operation #lo mz < #g mz", "scoreboard players operation #hi mz > #g mz",
              *(["scoreboard players operation #flo mz < #g mz", "scoreboard players operation #fhi mz > #g mz"] if inner else []),
              "scoreboard players set #g mz -9999", f"{at} positioned over ocean_floor run {P}", READ, "kill @e[type=marker,tag=mzp]",
              f"execute if score #g mz > #h_{i}_{j} mz run scoreboard players add #copa_{'i' if inner else 'r'} mz 1",
              f"{mb} if block ~ ~-1 ~ minecraft:water run scoreboard players add #agua mz 1",
              f"{mb} unless block ~ ~-1 ~ #mzcheckpoint:superficie_natural unless block ~ ~-1 ~ minecraft:water run scoreboard players add #malo mz 1",
              f"{mb} positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_vanilla run scoreboard players add #estr mz 1"]
        if inner: L += [f"{mb} positioned ~ ~-3 ~ unless block ~ ~ ~ #mzcheckpoint:subsuelo_natural run scoreboard players add #sub mz 1",
                        f"{mb} positioned ~ ~-5 ~ unless block ~ ~ ~ #mzcheckpoint:subsuelo_natural run scoreboard players add #sub mz 1"]
        if dx == 0 and dz == 0: L.append(f"scoreboard players operation #c mz = #h_{i}_{j} mz")
# margen para aldeas/estructuras: perimetro a +-54 y +-66 cada 12 bloques (solo estructuras)
for m in (54, 66):
    for t in range(-m, m + 1, 12):
        for (dx, dz) in ((t, -m), (t, m), (-m, t), (m, t)):
            L.append(f"execute positioned ~{dx} ~ ~{dz} positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_vanilla run scoreboard players add #estr mz 1")
# pendiente maxima entre puntos vecinos
L += ["scoreboard players set #sl mz 0"]
for i in range(len(GX)):
    for j in range(len(GX)):
        for (a, b) in ((i + 1, j), (i, j + 1)):
            if a < len(GX) and b < len(GX):
                L += [f"scoreboard players operation #t mz = #h_{i}_{j} mz", f"scoreboard players operation #t mz -= #h_{a}_{b} mz",
                      "execute if score #t mz matches ..-1 run scoreboard players operation #t mz *= #m1 mz", "scoreboard players operation #sl mz > #t mz"]
L += ["scoreboard players operation #hc mz = #fhi mz", "scoreboard players operation #hc mz -= #c mz",     # HUELLA: cuanto sube el terreno sobre el centro (corte)
      "scoreboard players operation #cl mz = #c mz", "scoreboard players operation #cl mz -= #flo mz",     # HUELLA: cuanto baja
      "scoreboard players operation #rg mz = #fhi mz", "scoreboard players operation #rg mz -= #flo mz",
      "scoreboard players operation #cla mz = #c mz", "scoreboard players operation #cla mz -= #lo mz",    # TODO (huella+anillo): cuanto baja como maximo
      # H maxima admitida: 5-(c-lo)  (si no, queda hueco bajo el borde de la losa)
      "scoreboard players set #Hmax mz 5", "scoreboard players operation #Hmax mz -= #cl mz",
      "execute if score #Hmax mz matches 7.. run scoreboard players set #Hmax mz 6",
      # rechazos
      "scoreboard players set #rech mz 0",
      "execute if score #nocarga mz matches 1.. run scoreboard players set #rech mz 1",
      "execute if score #agua mz matches 1.. run scoreboard players set #rech mz 1",
      "execute if score #malo mz matches 1.. run scoreboard players set #rech mz 1",
      "execute if score #estr mz matches 1.. run scoreboard players set #rech mz 1",
      "execute if score #sub mz matches 1.. run scoreboard players set #rech mz 1",
      "execute if score #copa_i mz matches 1.. run scoreboard players set #rech mz 1",
      "execute if score #copa_r mz matches 9.. run scoreboard players set #rech mz 1",
      "execute if score #sl mz matches 4.. run scoreboard players set #rech mz 1",
      "execute if score #cla mz matches 7.. run scoreboard players set #rech mz 1",   # anillo muy por debajo: terraplen demasiado alto
      "execute if score #hc mz matches 9.. run scoreboard players set #rech mz 1",    # corte demasiado grande dentro de la huella
      # categoria 1: terreno casi plano, sin terraformacion (H = max(0, hi-c))
      "execute if score #rech mz matches 0 if score #rg mz matches ..1 run scoreboard players set #cat mz 1",
      # categoria 2: terraformacion limitada, H = max(2, hi-c) y H <= 5-(c-lo)
      "execute if score #rech mz matches 0 unless score #cat mz matches 1 run scoreboard players set #cat mz 2",
      "scoreboard players set #H mz 0",
      "execute if score #cat mz matches 1 if score #hc mz matches 1.. run scoreboard players operation #H mz = #hc mz",
      "execute if score #cat mz matches 2 run scoreboard players set #H mz 2",
      "scoreboard players operation #hh mz = #hc mz", "scoreboard players remove #hh mz 2",   # se admite cortar hasta 2 bloques de terreno en el lado alto
      "execute if score #cat mz matches 2 if score #hh mz > #H mz run scoreboard players operation #H mz = #hh mz",
      "execute if score #cat mz matches 2 if score #H mz > #Hmax mz run scoreboard players set #cat mz 0",
      "execute if score #cat mz matches 1 if score #H mz > #Hmax mz run scoreboard players set #cat mz 0",
      "scoreboard players operation #top mz = #c mz", "scoreboard players operation #top mz += #H mz",
      # material segun bioma (solo en el ancla)
      "scoreboard players set #mat mz 1",
      "execute positioned over world_surface if biome ~ ~ ~ minecraft:desert run scoreboard players set #mat mz 2",
      "execute positioned over world_surface if biome ~ ~ ~ #minecraft:is_beach run scoreboard players set #mat mz 2",
      "execute positioned over world_surface if biome ~ ~ ~ #minecraft:is_badlands run scoreboard players set #mat mz 3",
      *[f"execute positioned over world_surface if biome ~ ~ ~ minecraft:{b} run scoreboard players set #mat mz 4" for b in ("snowy_plains", "snowy_taiga", "snowy_beach", "ice_spikes", "snowy_slopes")],
      "execute positioned over world_surface if biome ~ ~ ~ #minecraft:is_mountain run scoreboard players set #mat mz 5"]
w("function/evaluar.mcfunction", "\n".join(L) + "\n")
TX = lambda s, c="gray": '{"text":"' + s + '","color":"' + c + '"}'
SC = lambda n: '{"score":{"name":"#' + n + '","objective":"mz"}}'
w("function/medir.mcfunction", "\n".join([
    "# macro: $(x) $(z) = centro del chunk. Evalua y, si #modo=1 y hay categoria, coloca.",
    "$execute positioned $(x) 64 $(z) run function mzcheckpoint:evaluar",
    f"tellraw @s [{TX('[v3] ancla ')},{SC('x')},{TX(',')},{SC('z')},{TX(' | centro y=')},{SC('c')},{TX(' min=')},{SC('lo')},{TX(' max=')},{SC('hi')},{TX(' pendiente max=')},{SC('sl')},{TX(' sube sobre centro=')},{SC('hc')},{TX(' baja=')},{SC('cl')}]",
    f"tellraw @s [{TX('[v3] contadores: agua=')},{SC('agua')},{TX(' no-natural=')},{SC('malo')},{TX(' estructuras=')},{SC('estr')},{TX(' copa-huella=')},{SC('copa_i')},{TX(' copa-anillo=')},{SC('copa_r')},{TX(' subsuelo-raro=')},{SC('sub')},{TX(' sin-cargar=')},{SC('nocarga')}]",
    f"execute if score #cat mz matches 1 run tellraw @s [{TX('[v3] CATEGORIA 1: apto SIN terraformacion. H=','green')},{SC('H')}]",
    f"execute if score #cat mz matches 2 run tellraw @s [{TX('[v3] CATEGORIA 2: apto CON terraformacion limitada. H=','yellow')},{SC('H')},{TX(' (max admitida ')},{SC('Hmax')},{TX(')')}]",
    f"execute if score #cat mz matches 0 run tellraw @s [{TX('[v3] CATEGORIA 3: RECHAZADO (revisa los contadores)','red')}]",
    "execute unless score #cat mz matches 1..2 if score #modo mz matches 1 run tellraw @s {\"text\":\"[v3] no se coloco nada.\",\"color\":\"red\"}",
    "execute if score #cat mz matches 1..2 if score #modo mz matches 1 run function mzcheckpoint:colocar_todo with storage mzcheckpoint:t a"]) + "\n")
# colocar: estructura A segun H + terraformacion programada por etapas
w("function/colocar_todo.mcfunction", "\n".join([
    "$execute positioned $(x) 64 $(z) run function mzcheckpoint:colocar_est",
    "execute if score #cat mz matches 2 run function mzcheckpoint:etapa_1"]) + "\n")
w("function/colocar_est.mcfunction", "\n".join(f"execute if score #H mz matches {h} run place structure mzcheckpoint:terrain_test_h{h}" for h in range(MAXH + 1)) + "\n")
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
# verificar huella tras colocar (de pie dentro de la estructura): cuantos puntos caen dentro de la pieza
V = ["scoreboard objectives add mz dummy", "scoreboard players set #in mz 0", "scoreboard players set #out mz 0", "kill @e[type=marker,tag=mza]",
     'execute at @s align xz run summon marker ~ ~ ~ {Tags:["mza"]}']
w("function/huella.mcfunction", "\n".join(["scoreboard objectives add mz dummy", "scoreboard players set #16 mz 16", "scoreboard players set #in mz 0", "scoreboard players set #out mz 0",
    "execute at @s align xz run summon marker ~ ~ ~ {Tags:[\"mza\"]}",
    "execute store result score #x mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[0]", "execute store result score #z mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[2]", "kill @e[type=marker,tag=mza]",
    *[f"scoreboard players operation #{c} mz /= #16 mz\nscoreboard players operation #{c} mz *= #16 mz\nscoreboard players add #{c} mz 8\nexecute store result storage mzcheckpoint:t a.{c} int 1 run scoreboard players get #{c} mz" for c in "xz"],
    "function mzcheckpoint:huella_m with storage mzcheckpoint:t a"]) + "\n")
HP = [(a, b) for a in (-24, -12, 0, 12, 23) for b in (-24, -12, 0, 12, 23)]; OP = [(a, b) for a in (-26, 26, -40, 40) for b in (-12, 0, 12)]
w("function/huella_m.mcfunction", "\n".join(["# de pie sobre el suelo DENTRO de la estructura (la y del jugador debe quedar dentro de la pieza)",
    *[f"$execute positioned $(x) ~ $(z) positioned ~{a} ~ ~{b} if predicate mzcheckpoint:propia run scoreboard players add #in mz 1" for a, b in HP],
    *[f"$execute positioned $(x) ~ $(z) positioned ~{a} ~ ~{b} if predicate mzcheckpoint:propia run scoreboard players add #out mz 1" for a, b in OP],
    f"tellraw @s [{TX('[v3] huella: dentro=')},{SC('in')},{TX('/25 (esperado 25) | fuera-anillo=')},{SC('out')},{TX('/12 (esperado 0)')}]"]) + "\n")
w("function/reiniciar.mcfunction", "\n".join(["kill @e[type=marker,tag=mzp]", "kill @e[type=marker,tag=mza]", *[f"schedule clear mzcheckpoint:etapa_{s}" for s in range(1, STAGES + 1)],
    "scoreboard objectives remove mz", "data remove storage mzcheckpoint:t a",
    'tellraw @s {"text":"[v3] estado reiniciado (marcadores, tareas programadas y puntuaciones). Los bloques ya colocados NO se deshacen: prueba en una copia del mundo.","color":"yellow"}']) + "\n")
print("columnas por variante:", [len(s) for s in SHAPES], "| lineas evaluar:", len(L))
