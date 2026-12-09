# macro: $(x) $(z) = centro del chunk
$execute positioned $(x) 64 $(z) run function mzcheckpoint:muestrear
execute if score #n mz matches ..0 run tellraw @s {"text":"[prueba] chunks sin cargar: quedate quieto y repite.","color":"red"}
tellraw @s [{"text":"[prueba] puntos="},{"score":{"name":"#n","objective":"mz"}},{"text":"/98 | suelo min="},{"score":{"name":"#min","objective":"mz"}},{"text":" max="},{"score":{"name":"#max","objective":"mz"}},{"text":" desnivel="},{"score":{"name":"#rango","objective":"mz"}},{"text":" (max 2) | puntos con agua="},{"score":{"name":"#agua","objective":"mz"}},{"text":" | puntos en estructura="},{"score":{"name":"#estr","objective":"mz"}}]
execute if score #ok mz matches 1 run tellraw @s {"text":"[prueba] UBICACION VALIDA","color":"green"}
execute unless score #ok mz matches 1 run tellraw @s {"text":"[prueba] UBICACION RECHAZADA","color":"red"}
$execute if score #ok mz matches 1 if score #modo mz matches 1 positioned $(x) 64 $(z) run place structure mzcheckpoint:terrain_test
