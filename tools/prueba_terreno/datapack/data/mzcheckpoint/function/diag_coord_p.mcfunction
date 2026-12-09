kill @e[type=marker,tag=mzq]
summon marker ~ ~ ~ {Tags:["mzq"]}
execute store result score #qx mz run data get entity @e[type=marker,tag=mzq,limit=1] Pos[0]
execute store result score #qz mz run data get entity @e[type=marker,tag=mzq,limit=1] Pos[2]
kill @e[type=marker,tag=mzq]
scoreboard players operation #ex mz = #qx mz
scoreboard players operation #ex mz -= #x mz
scoreboard players operation #ez mz = #qz mz
scoreboard players operation #ez mz -= #z mz
scoreboard players operation #dpx mz = #px mz
scoreboard players operation #dpx mz -= #x mz
scoreboard players operation #dpz mz = #pz mz
scoreboard players operation #dpz mz -= #z mz
tellraw @s [{"text":"[diag] COORDENADAS","color":"white"}]
tellraw @s [{"text":"  jugador (bloque) x,z=","color":"gray"},{"score":{"name":"#px","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#pz","objective":"mz"}},{"text":" | chunk ","color":"gray"},{"score":{"name":"#cx","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#cz","objective":"mz"}},{"text":" | esquina del chunk ","color":"gray"},{"score":{"name":"#cx","objective":"mz"}},{"text":"*16, ","color":"gray"},{"score":{"name":"#cz","objective":"mz"}},{"text":"*16 | ancla x,z=","color":"gray"},{"score":{"name":"#x","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#z","objective":"mz"}}]
tellraw @s [{"text":"  posicion real tras positioned (suelo): x,z=","color":"gray"},{"score":{"name":"#qx","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#qz","objective":"mz"}},{"text":" | error vs ancla: ","color":"gray"},{"score":{"name":"#ex","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#ez","objective":"mz"}}]
execute if score #ex mz matches 0 if score #ez mz matches 0 run tellraw @s [{"text":"  [ok] la macro posiciona exactamente en el ancla","color":"green"}]
execute unless score #ex mz matches 0 run tellraw @s [{"text":"  [FALLA] error de coordenadas X en la macro","color":"red"}]
execute unless score #ez mz matches 0 run tellraw @s [{"text":"  [FALLA] error de coordenadas Z en la macro","color":"red"}]
execute if score #dpx mz matches -8..7 if score #dpz mz matches -8..7 run tellraw @s [{"text":"  [ok] el jugador esta dentro del chunk del ancla (diferencias -8..7)","color":"green"}]
execute unless score #dpx mz matches -8..7 run tellraw @s [{"text":"  [FALLA] el ancla no corresponde al chunk del jugador en X","color":"red"}]
execute unless score #dpz mz matches -8..7 run tellraw @s [{"text":"  [FALLA] el ancla no corresponde al chunk del jugador en Z","color":"red"}]
