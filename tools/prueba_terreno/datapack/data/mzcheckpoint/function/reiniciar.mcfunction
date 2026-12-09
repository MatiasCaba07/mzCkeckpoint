kill @e[type=marker,tag=mzp]
kill @e[type=marker,tag=mza]
kill @e[type=marker,tag=mzq]
schedule clear mzcheckpoint:etapa_1
schedule clear mzcheckpoint:etapa_2
schedule clear mzcheckpoint:etapa_3
scoreboard objectives remove mz
data remove storage mzcheckpoint:t a
tellraw @s {"text":"[v3.1] estado reiniciado (marcadores, tareas programadas y puntuaciones). Los bloques ya colocados NO se deshacen: prueba en una copia del mundo.","color":"yellow"}
