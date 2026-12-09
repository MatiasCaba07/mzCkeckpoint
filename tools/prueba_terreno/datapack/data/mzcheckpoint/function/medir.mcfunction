# macro: $(x) $(z) = centro del chunk. Evalua y, si #modo=1 y hay categoria, coloca.
$execute positioned $(x) 64 $(z) run function mzcheckpoint:evaluar
scoreboard players operation #fx0 mz = #x mz
scoreboard players remove #fx0 mz 24
scoreboard players operation #fx1 mz = #x mz
scoreboard players add #fx1 mz 23
scoreboard players operation #fz0 mz = #z mz
scoreboard players remove #fz0 mz 24
scoreboard players operation #fz1 mz = #z mz
scoreboard players add #fz1 mz 23
tellraw @s [{"text":"[v3.1] jugador x,z=","color":"gray"},{"score":{"name":"#px","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#pz","objective":"mz"}},{"text":" | chunk ","color":"gray"},{"score":{"name":"#cx","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#cz","objective":"mz"}},{"text":" | ancla (centro del chunk) x,z=","color":"gray"},{"score":{"name":"#x","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#z","objective":"mz"}}]
tellraw @s [{"text":"[v3.1] huella EVALUADA (hipotesis centrada): x ","color":"gray"},{"score":{"name":"#fx0","objective":"mz"}},{"text":"..","color":"gray"},{"score":{"name":"#fx1","objective":"mz"}},{"text":" z ","color":"gray"},{"score":{"name":"#fz0","objective":"mz"}},{"text":"..","color":"gray"},{"score":{"name":"#fz1","objective":"mz"}},{"text":" (48x48)","color":"gray"}]
function mzcheckpoint:informe
execute if score #cat mz matches 1 run tellraw @s [{"text":"[v3.1] CATEGORIA 1: apto SIN terraformacion. H=","color":"green"},{"score":{"name":"#H","objective":"mz"}}]
execute if score #cat mz matches 2 run tellraw @s [{"text":"[v3.1] CATEGORIA 2: apto CON terraformacion limitada. H=","color":"yellow"},{"score":{"name":"#H","objective":"mz"}},{"text":" (max admitida ","color":"gray"},{"score":{"name":"#Hmax","objective":"mz"}},{"text":")","color":"gray"}]
execute if score #cat mz matches 0 run tellraw @s [{"text":"[v3.1] RECHAZADO: mira las lineas [FALLA] de arriba","color":"red"}]
execute unless score #cat mz matches 1..2 if score #modo mz matches 1 run tellraw @s {"text":"[v3.1] no se coloco nada.","color":"red"}
execute if score #cat mz matches 1..2 if score #modo mz matches 1 run function mzcheckpoint:colocar_todo with storage mzcheckpoint:t a
