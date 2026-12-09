scoreboard players set #agua mz 0
scoreboard players set #malo mz 0
scoreboard players set #estr mz 0
scoreboard players set #copa_i mz 0
scoreboard players set #copa_r mz 0
scoreboard players set #sub mz 0
scoreboard players set #nocarga mz 0
scoreboard players set #n_sum mz 0
scoreboard players set #n_load mz 0
scoreboard players set #coord mz 0
scoreboard players set #cat mz 0
scoreboard players set #H mz 0
scoreboard players set #r_Hmax mz 0
scoreboard players set #e_aldea mz 0
scoreboard players set #e_otra mz 0
scoreboard players set #e_propia mz 0
scoreboard players set #p_aldea mz 0
scoreboard players set #p_otra mz 0
scoreboard players set #p_propia mz 0
scoreboard players set #lo mz 10000
scoreboard players set #hi mz -10000
scoreboard players set #flo mz 10000
scoreboard players set #fhi mz -10000
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-42 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_0_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-36 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_1_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-30 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_2_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-24 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_3_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-18 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_4_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-12 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_5_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~-6 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_6_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players operation #c mz = #h_7_7 mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~0 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_7_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~6 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_8_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~12 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_9_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~18 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_10_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #flo mz < #g mz
scoreboard players operation #fhi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~23 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_11_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~29 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_12_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~35 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_13_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~-42 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_0 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~-36 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_1 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~-30 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_2 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~-24 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_3 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~-18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_4 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~-12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_5 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~-6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_6 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~0 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_7 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~6 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_8 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~12 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_9 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~18 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_10 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~23 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_11 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~29 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_12 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~35 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_13 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players set #g mz -9999
execute positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves run summon marker ~ ~ ~ {Tags:["mzp"]}
execute positioned ~41 ~ ~41 unless loaded ~ ~ ~ run scoreboard players add #n_load mz 1
execute unless entity @e[type=marker,tag=mzp,limit=1] run scoreboard players add #n_sum mz 1
execute store result score #g mz run data get entity @e[type=marker,tag=mzp,limit=1] Pos[1]
kill @e[type=marker,tag=mzp]
execute if score #g mz matches -9999 run scoreboard players add #nocarga mz 1
execute unless score #g mz matches -9999 unless score #g mz matches -64..320 run scoreboard players add #coord mz 1
scoreboard players operation #h_14_14 mz = #g mz
scoreboard players operation #lo mz < #g mz
scoreboard players operation #hi mz > #g mz
scoreboard players operation #n_read mz = #nocarga mz
scoreboard players operation #n_read mz -= #n_sum mz
tellraw @s [{"text":"[diag] CARGA: 225 puntos de la rejilla 15x15 (+-42)","color":"white"}]
tellraw @s [{"text":"  chunks no cargados (execute unless loaded): ","color":"gray"},{"score":{"name":"#n_load","objective":"mz"}}]
tellraw @s [{"text":"  marcador no creado tras summon: ","color":"gray"},{"score":{"name":"#n_sum","objective":"mz"}},{"text":" | lectura Pos[1] fallida con marcador creado: ","color":"gray"},{"score":{"name":"#n_read","objective":"mz"}},{"text":" | alturas absurdas: ","color":"gray"},{"score":{"name":"#coord","objective":"mz"}}]
execute if score #nocarga mz matches 0 run tellraw @s [{"text":"  [ok] los 225 puntos dieron altura","color":"green"}]
execute if score #nocarga mz matches 1.. run tellraw @s [{"text":"  [FALLA] puntos sin altura: ","color":"red"},{"score":{"name":"#nocarga","objective":"mz"}}]
