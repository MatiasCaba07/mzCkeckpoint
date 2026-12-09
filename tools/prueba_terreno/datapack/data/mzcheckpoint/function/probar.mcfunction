scoreboard objectives add mz dummy
scoreboard players set #16 mz 16
scoreboard players set #m1 mz -1
scoreboard players set #2 mz 2
scoreboard players set #modo mz 0
kill @e[type=marker,tag=mza]
execute at @s align xz run summon marker ~ ~ ~ {Tags:["mza"]}
execute store result score #x mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[0]
execute store result score #z mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[2]
kill @e[type=marker,tag=mza]
scoreboard players operation #px mz = #x mz
scoreboard players operation #pz mz = #z mz
scoreboard players operation #x mz /= #16 mz
scoreboard players operation #z mz /= #16 mz
scoreboard players operation #cx mz = #x mz
scoreboard players operation #cz mz = #z mz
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
