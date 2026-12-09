scoreboard players set #pl mz 0
$execute positioned $(x) 64 $(z) run function mzcheckpoint:colocar_est
execute if score #pl mz matches 1 run tellraw @s [{"text":"[colocar] place structure: OK (orden aceptada). Ahora de pie sobre la losa ejecuta /function mzcheckpoint:huella","color":"green"}]
execute unless score #pl mz matches 1 run tellraw @s [{"text":"[colocar] ERROR DE COLOCACION: place structure fallo (lee el mensaje rojo de Minecraft justo arriba). No se terraformo.","color":"red"}]
execute if score #cat mz matches 2 if score #pl mz matches 1 run function mzcheckpoint:etapa_1
