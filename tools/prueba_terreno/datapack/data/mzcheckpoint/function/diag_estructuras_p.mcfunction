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
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~-42 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~-42 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~-42 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~-42 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~-42 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~-42 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~-42 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~-42 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~-42 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~-42 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~-42 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~-42 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~-42 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~-42 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -42
execute if score #e_aldea mz matches 0 positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -42
execute if score #e_otra mz matches 0 positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -42
execute if score #e_propia mz matches 0 positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~-42 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~-36 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~-36 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~-36 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~-36 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~-36 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~-36 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~-36 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~-36 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~-36 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~-36 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~-36 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~-36 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~-36 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~-36 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -36
execute if score #e_aldea mz matches 0 positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -36
execute if score #e_otra mz matches 0 positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -36
execute if score #e_propia mz matches 0 positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~-36 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~-30 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~-30 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~-30 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~-30 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~-30 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~-30 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~-30 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~-30 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~-30 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~-30 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~-30 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~-30 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~-30 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~-30 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -30
execute if score #e_aldea mz matches 0 positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -30
execute if score #e_otra mz matches 0 positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -30
execute if score #e_propia mz matches 0 positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~-30 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~-24 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~-24 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~-24 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~-24 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~-24 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~-24 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~-24 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~-24 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~-24 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~-24 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~-24 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~-24 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~-24 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~-24 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -24
execute if score #e_aldea mz matches 0 positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -24
execute if score #e_otra mz matches 0 positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -24
execute if score #e_propia mz matches 0 positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~-24 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~-18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~-18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~-18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~-18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~-18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~-18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~-18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~-18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~-18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~-18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~-18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~-18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~-18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~-18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -18
execute if score #e_aldea mz matches 0 positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -18
execute if score #e_otra mz matches 0 positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -18
execute if score #e_propia mz matches 0 positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~-18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~-12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~-12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~-12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~-12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~-12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~-12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~-12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~-12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~-12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~-12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~-12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~-12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~-12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~-12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -12
execute if score #e_aldea mz matches 0 positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -12
execute if score #e_otra mz matches 0 positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -12
execute if score #e_propia mz matches 0 positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~-12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~-6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~-6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~-6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~-6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~-6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~-6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~-6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~-6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~-6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~-6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~-6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~-6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~-6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~-6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz -6
execute if score #e_aldea mz matches 0 positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz -6
execute if score #e_otra mz matches 0 positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz -6
execute if score #e_propia mz matches 0 positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~-6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~0 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~0 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~0 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~0 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~0 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~0 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~0 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~0 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~0 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~0 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~0 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~0 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~0 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~0 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 0
execute if score #e_aldea mz matches 0 positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 0
execute if score #e_otra mz matches 0 positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 0
execute if score #e_propia mz matches 0 positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~0 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~6 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~6 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~6 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~6 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~6 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~6 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~6 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~6 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~6 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~6 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~6 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~6 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~6 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~6 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 6
execute if score #e_aldea mz matches 0 positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 6
execute if score #e_otra mz matches 0 positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 6
execute if score #e_propia mz matches 0 positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~6 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~12 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~12 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~12 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~12 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~12 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~12 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~12 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~12 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~12 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~12 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~12 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~12 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~12 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~12 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 12
execute if score #e_aldea mz matches 0 positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 12
execute if score #e_otra mz matches 0 positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 12
execute if score #e_propia mz matches 0 positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~12 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~18 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~18 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~18 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~18 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~18 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~18 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~18 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~18 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~18 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~18 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~18 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~18 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~18 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~18 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 18
execute if score #e_aldea mz matches 0 positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 18
execute if score #e_otra mz matches 0 positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 18
execute if score #e_propia mz matches 0 positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~18 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~23 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~23 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~23 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~23 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~23 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~23 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~23 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~23 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~23 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~23 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~23 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~23 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~23 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~23 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 23
execute if score #e_aldea mz matches 0 positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 23
execute if score #e_otra mz matches 0 positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 23
execute if score #e_propia mz matches 0 positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~23 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~29 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~29 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~29 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~29 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~29 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~29 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~29 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~29 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~29 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~29 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~29 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~29 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~29 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~29 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 29
execute if score #e_aldea mz matches 0 positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 29
execute if score #e_otra mz matches 0 positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 29
execute if score #e_propia mz matches 0 positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~29 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~35 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~35 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~35 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~35 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~35 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~35 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~35 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~35 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~35 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~35 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~35 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~35 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~35 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~35 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 35
execute if score #e_aldea mz matches 0 positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 35
execute if score #e_otra mz matches 0 positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 35
execute if score #e_propia mz matches 0 positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~35 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -42
execute positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -42
execute positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -42
execute positioned ~41 ~ ~-42 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -36
execute positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -36
execute positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -36
execute positioned ~41 ~ ~-36 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -30
execute positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -30
execute positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -30
execute positioned ~41 ~ ~-30 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -24
execute positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -24
execute positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -24
execute positioned ~41 ~ ~-24 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -18
execute positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -18
execute positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -18
execute positioned ~41 ~ ~-18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -12
execute positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -12
execute positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -12
execute positioned ~41 ~ ~-12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz -6
execute positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz -6
execute positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz -6
execute positioned ~41 ~ ~-6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 0
execute positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 0
execute positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 0
execute positioned ~41 ~ ~0 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 6
execute positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 6
execute positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 6
execute positioned ~41 ~ ~6 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 12
execute positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 12
execute positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 12
execute positioned ~41 ~ ~12 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 18
execute positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 18
execute positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 18
execute positioned ~41 ~ ~18 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 23
execute positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 23
execute positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 23
execute positioned ~41 ~ ~23 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 29
execute positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 29
execute positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 29
execute positioned ~41 ~ ~29 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 35
execute positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 35
execute positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 35
execute positioned ~41 ~ ~35 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dx mz 41
execute if score #e_aldea mz matches 0 positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players set #e_aldea_dz mz 41
execute positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #e_aldea mz 1
execute if score #e_otra mz matches 0 positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dx mz 41
execute if score #e_otra mz matches 0 positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players set #e_otra_dz mz 41
execute positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #e_otra mz 1
execute if score #e_propia mz matches 0 positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dx mz 41
execute if score #e_propia mz matches 0 positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #e_propia_dz mz 41
execute positioned ~41 ~ ~41 positioned over motion_blocking_no_leaves positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #e_propia mz 1
execute positioned ~-54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-42 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-42 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-42 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-42 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-42 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-42 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-30 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-30 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-30 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-30 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-30 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-30 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-18 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-18 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-18 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-18 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-18 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-18 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-6 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-6 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-6 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-6 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-6 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-6 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~6 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~6 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~6 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~6 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~6 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~6 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~18 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~18 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~18 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~18 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~18 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~18 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~30 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~30 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~30 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~30 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~30 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~30 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~42 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~42 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~42 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~42 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~42 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~42 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-54 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-54 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-54 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~-54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-42 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-42 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-42 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-42 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-42 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-42 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~-42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-30 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-30 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-30 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-30 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-30 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-30 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~-30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-18 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-18 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-18 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-18 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-18 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-18 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~-18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-6 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-6 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-6 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-6 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-6 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-6 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~-6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~6 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~6 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~6 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~6 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~6 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~6 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~6 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~18 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~18 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~18 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~18 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~18 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~18 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~18 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~30 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~30 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~30 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~30 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~30 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~30 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~30 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~42 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~42 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~42 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~42 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~42 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~42 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~42 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~54 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~54 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~54 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~54 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~-66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~-66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~-66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~-66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
execute positioned ~66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_aldea run scoreboard players add #p_aldea mz 1
execute positioned ~66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:estructura_otra run scoreboard players add #p_otra mz 1
execute positioned ~66 ~ ~66 positioned over world_surface positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players add #p_propia mz 1
scoreboard players operation #n_read mz = #nocarga mz
scoreboard players operation #n_read mz -= #n_sum mz
tellraw @s [{"text":"[diag] ESTRUCTURAS (rejilla de 225 puntos y perimetro +-54/66)","color":"white"}]
tellraw @s [{"text":"  rejilla: aldea=","color":"gray"},{"score":{"name":"#e_aldea","objective":"mz"}},{"text":" otras-vanilla+terrain_test=","color":"gray"},{"score":{"name":"#e_otra","objective":"mz"}},{"text":" terrain_test propia=","color":"gray"},{"score":{"name":"#e_propia","objective":"mz"}}]
tellraw @s [{"text":"  perimetro: aldea=","color":"gray"},{"score":{"name":"#p_aldea","objective":"mz"}},{"text":" otras=","color":"gray"},{"score":{"name":"#p_otra","objective":"mz"}},{"text":" propia=","color":"gray"},{"score":{"name":"#p_propia","objective":"mz"}}]
execute if score #e_aldea mz matches 1.. run tellraw @s [{"text":"      primer caso (aldea) en ancla+(dx,dz)=(","color":"gold"},{"score":{"name":"#e_aldea_dx","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#e_aldea_dz","objective":"mz"}},{"text":")","color":"gold"}]
execute if score #e_otra mz matches 1.. run tellraw @s [{"text":"      primer caso (otra estructura) en ancla+(dx,dz)=(","color":"gold"},{"score":{"name":"#e_otra_dx","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#e_otra_dz","objective":"mz"}},{"text":")","color":"gold"}]
execute if score #e_propia mz matches 1.. run tellraw @s [{"text":"      primer caso (terrain_test previa) en ancla+(dx,dz)=(","color":"gold"},{"score":{"name":"#e_propia_dx","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#e_propia_dz","objective":"mz"}},{"text":")","color":"gold"}]
