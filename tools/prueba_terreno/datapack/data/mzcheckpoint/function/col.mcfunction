scoreboard players set #g mz -9999
summon marker ~ ~ ~ {Tags:["mzp"]}
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
scoreboard players operation #d mz = #top mz
scoreboard players operation #d mz -= #g mz
scoreboard players operation #d mz -= #s mz
execute if score #g mz matches -9999 run scoreboard players set #d mz 0
execute if score #d mz matches 1.. run function mzcheckpoint:col_fill
