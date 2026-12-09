#!/usr/bin/env python3
"""Genera las funciones de medicion del datapack v2 (49 puntos de muestreo sobre la huella 48x48)."""
import os
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), "datapack", "data", "mzcheckpoint")
OFF = [-24, -16, -8, 0, 8, 16, 23]          # huella supuesta: ancla-24 .. ancla+23 (ancla = centro del chunk)
MAXR, MAXAGUA, MAXEST = 2, 0, 0
os.makedirs(D + "/function", exist_ok=True); os.makedirs(D + "/predicate", exist_ok=True)
def w(p, s): open(os.path.join(D, p), "w", newline="\n").write(s)
pts = [(i, dx, dz) for i, (dx, dz) in enumerate((a, b) for a in OFF for b in OFF)]
L = ["# Genera 2 marcadores por punto (o=ocean_floor, m=motion_blocking_no_leaves); aqui la posicion ya es el ancla"]
for i, dx, dz in pts:
    L.append(f'execute positioned ~{dx} ~ ~{dz} positioned over ocean_floor run summon marker ~ ~ ~ {{Tags:["mzs","o{i}"]}}')
    L.append(f'execute positioned ~{dx} ~ ~{dz} positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {{Tags:["mzs","m{i}"]}}')
L += ["execute store result score #n mz if entity @e[type=marker,tag=mzs]",
      "scoreboard players set #min mz 10000", "scoreboard players set #max mz -10000",
      "scoreboard players set #agua mz 0", "scoreboard players set #estr mz 0", "scoreboard players set #ok mz 0"]
for i, dx, dz in pts:
    L += [f"execute store result score #o{i} mz run data get entity @e[type=marker,tag=o{i},limit=1] Pos[1]",
          f"execute store result score #m{i} mz run data get entity @e[type=marker,tag=m{i},limit=1] Pos[1]",
          f"scoreboard players operation #min mz < #o{i} mz", f"scoreboard players operation #max mz > #o{i} mz",
          f"execute if score #m{i} mz > #o{i} mz run scoreboard players add #agua mz 1",
          f"execute positioned ~{dx} ~ ~{dz} positioned over world_surface if predicate mzcheckpoint:estructura_vanilla run scoreboard players add #estr mz 1"]
L += ["scoreboard players operation #rango mz = #max mz", "scoreboard players operation #rango mz -= #min mz",
      f"execute if score #n mz matches {2*len(pts)} if score #rango mz matches ..{MAXR} if score #agua mz matches ..{MAXAGUA} if score #estr mz matches ..{MAXEST} run scoreboard players set #ok mz 1",
      "kill @e[type=marker,tag=mzs]"]
w("function/muestrear.mcfunction", "\n".join(L) + "\n")
w("function/medir.mcfunction", "# macro: $(x) $(z) = centro del chunk\n$execute positioned $(x) 64 $(z) run function mzcheckpoint:muestrear\n"
  "execute if score #n mz matches ..0 run tellraw @s {\"text\":\"[prueba] chunks sin cargar: quedate quieto y repite.\",\"color\":\"red\"}\n"
  "tellraw @s [{\"text\":\"[prueba] puntos=\"},{\"score\":{\"name\":\"#n\",\"objective\":\"mz\"}},{\"text\":\"/98 | suelo min=\"},{\"score\":{\"name\":\"#min\",\"objective\":\"mz\"}},{\"text\":\" max=\"},{\"score\":{\"name\":\"#max\",\"objective\":\"mz\"}},{\"text\":\" desnivel=\"},{\"score\":{\"name\":\"#rango\",\"objective\":\"mz\"}},{\"text\":\" (max "+str(MAXR)+") | puntos con agua=\"},{\"score\":{\"name\":\"#agua\",\"objective\":\"mz\"}},{\"text\":\" | puntos en estructura=\"},{\"score\":{\"name\":\"#estr\",\"objective\":\"mz\"}}]\n"
  "execute if score #ok mz matches 1 run tellraw @s {\"text\":\"[prueba] UBICACION VALIDA\",\"color\":\"green\"}\n"
  "execute unless score #ok mz matches 1 run tellraw @s {\"text\":\"[prueba] UBICACION RECHAZADA\",\"color\":\"red\"}\n"
  "$execute if score #ok mz matches 1 if score #modo mz matches 1 positioned $(x) 64 $(z) run place structure mzcheckpoint:terrain_test\n")
pre = ["scoreboard objectives add mz dummy", "scoreboard players set #16 mz 16", "kill @e[type=marker,tag=mza]",
       'execute at @s align xz run summon marker ~ ~ ~ {Tags:["mza"]}',
       "execute store result score #x mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[0]",
       "execute store result score #z mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[2]",
       "kill @e[type=marker,tag=mza]"]
for c in "xz":
    pre += [f"scoreboard players operation #{c} mz /= #16 mz", f"scoreboard players operation #{c} mz *= #16 mz", f"scoreboard players add #{c} mz 8",
            f"execute store result storage mzcheckpoint:t a.{c} int 1 run scoreboard players get #{c} mz"]
for name, modo in (("probar", 0), ("colocar", 1)):
    w(f"function/{name}.mcfunction", "\n".join(pre[:2] + [f"scoreboard players set #modo mz {modo}"] + pre[2:]) + "\nfunction mzcheckpoint:medir with storage mzcheckpoint:t a\n")
w("predicate/estructura_vanilla.json", '''{"condition":"minecraft:any_of","terms":[
 {"condition":"minecraft:location_check","predicate":{"structures":"#minecraft:village"}},
 {"condition":"minecraft:location_check","predicate":{"structures":["minecraft:pillager_outpost","minecraft:woodland_mansion","minecraft:ancient_city","minecraft:trail_ruins","minecraft:desert_pyramid","minecraft:jungle_pyramid","minecraft:igloo","minecraft:swamp_hut","minecraft:stronghold","minecraft:trial_chambers","mzcheckpoint:terrain_test"]}}
]}''')
