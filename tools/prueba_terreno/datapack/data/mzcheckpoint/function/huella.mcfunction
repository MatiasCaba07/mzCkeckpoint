scoreboard objectives add mz dummy
scoreboard players set #16 mz 16
scoreboard players set #in mz 0
scoreboard players set #out mz 0
execute at @s align xz run summon marker ~ ~ ~ {Tags:["mza"]}
execute store result score #x mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[0]
execute store result score #z mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[2]
kill @e[type=marker,tag=mza]
scoreboard players operation #x mz /= #16 mz
scoreboard players operation #x mz *= #16 mz
scoreboard players add #x mz 8
execute store result storage mzcheckpoint:t a.x int 1 run scoreboard players get #x mz
scoreboard players operation #z mz /= #16 mz
scoreboard players operation #z mz *= #16 mz
scoreboard players add #z mz 8
execute store result storage mzcheckpoint:t a.z int 1 run scoreboard players get #z mz
function mzcheckpoint:huella_m with storage mzcheckpoint:t a
