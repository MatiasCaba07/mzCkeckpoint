scoreboard objectives add mz dummy
scoreboard players set #16 mz 16
scoreboard players set #2 mz 2
scoreboard players set #in mz 0
scoreboard players set #out mz 0
kill @e[type=marker,tag=mza]
execute at @s align xyz run summon marker ~ ~ ~ {Tags:["mza"]}
execute store result score #px mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[0]
execute store result score #py mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[1]
execute store result score #pz mz run data get entity @e[type=marker,tag=mza,limit=1] Pos[2]
kill @e[type=marker,tag=mza]
scoreboard players operation #X0 mz = #px mz
scoreboard players operation #X0 mz /= #16 mz
scoreboard players operation #X0 mz *= #16 mz
scoreboard players operation #Z0 mz = #pz mz
scoreboard players operation #Z0 mz /= #16 mz
scoreboard players operation #Z0 mz *= #16 mz
scoreboard players operation #ax mz = #X0 mz
scoreboard players add #ax mz 8
scoreboard players operation #az mz = #Z0 mz
scoreboard players add #az mz 8
execute store result storage mzcheckpoint:t a.x int 1 run scoreboard players get #ax mz
execute store result storage mzcheckpoint:t a.z int 1 run scoreboard players get #az mz
function mzcheckpoint:huella_m with storage mzcheckpoint:t a
scoreboard players set #xmin mz 9999
scoreboard players set #xmax mz -9999
scoreboard players set #ymin mz 9999
scoreboard players set #ymax mz -9999
scoreboard players set #zmin mz 9999
scoreboard players set #zmax mz -9999
scoreboard players set #dentro mz 0
execute if predicate mzcheckpoint:propia run scoreboard players set #dentro mz 1
execute if score #xmin mz matches 9999 positioned ~-120 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -120
execute positioned ~-120 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -120
execute if score #xmin mz matches 9999 positioned ~-119 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -119
execute positioned ~-119 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -119
execute if score #xmin mz matches 9999 positioned ~-118 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -118
execute positioned ~-118 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -118
execute if score #xmin mz matches 9999 positioned ~-117 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -117
execute positioned ~-117 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -117
execute if score #xmin mz matches 9999 positioned ~-116 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -116
execute positioned ~-116 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -116
execute if score #xmin mz matches 9999 positioned ~-115 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -115
execute positioned ~-115 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -115
execute if score #xmin mz matches 9999 positioned ~-114 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -114
execute positioned ~-114 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -114
execute if score #xmin mz matches 9999 positioned ~-113 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -113
execute positioned ~-113 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -113
execute if score #xmin mz matches 9999 positioned ~-112 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -112
execute positioned ~-112 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -112
execute if score #xmin mz matches 9999 positioned ~-111 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -111
execute positioned ~-111 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -111
execute if score #xmin mz matches 9999 positioned ~-110 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -110
execute positioned ~-110 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -110
execute if score #xmin mz matches 9999 positioned ~-109 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -109
execute positioned ~-109 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -109
execute if score #xmin mz matches 9999 positioned ~-108 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -108
execute positioned ~-108 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -108
execute if score #xmin mz matches 9999 positioned ~-107 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -107
execute positioned ~-107 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -107
execute if score #xmin mz matches 9999 positioned ~-106 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -106
execute positioned ~-106 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -106
execute if score #xmin mz matches 9999 positioned ~-105 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -105
execute positioned ~-105 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -105
execute if score #xmin mz matches 9999 positioned ~-104 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -104
execute positioned ~-104 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -104
execute if score #xmin mz matches 9999 positioned ~-103 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -103
execute positioned ~-103 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -103
execute if score #xmin mz matches 9999 positioned ~-102 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -102
execute positioned ~-102 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -102
execute if score #xmin mz matches 9999 positioned ~-101 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -101
execute positioned ~-101 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -101
execute if score #xmin mz matches 9999 positioned ~-100 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -100
execute positioned ~-100 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -100
execute if score #xmin mz matches 9999 positioned ~-99 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -99
execute positioned ~-99 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -99
execute if score #xmin mz matches 9999 positioned ~-98 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -98
execute positioned ~-98 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -98
execute if score #xmin mz matches 9999 positioned ~-97 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -97
execute positioned ~-97 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -97
execute if score #xmin mz matches 9999 positioned ~-96 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -96
execute positioned ~-96 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -96
execute if score #xmin mz matches 9999 positioned ~-95 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -95
execute positioned ~-95 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -95
execute if score #xmin mz matches 9999 positioned ~-94 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -94
execute positioned ~-94 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -94
execute if score #xmin mz matches 9999 positioned ~-93 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -93
execute positioned ~-93 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -93
execute if score #xmin mz matches 9999 positioned ~-92 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -92
execute positioned ~-92 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -92
execute if score #xmin mz matches 9999 positioned ~-91 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -91
execute positioned ~-91 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -91
execute if score #xmin mz matches 9999 positioned ~-90 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -90
execute positioned ~-90 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -90
execute if score #xmin mz matches 9999 positioned ~-89 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -89
execute positioned ~-89 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -89
execute if score #xmin mz matches 9999 positioned ~-88 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -88
execute positioned ~-88 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -88
execute if score #xmin mz matches 9999 positioned ~-87 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -87
execute positioned ~-87 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -87
execute if score #xmin mz matches 9999 positioned ~-86 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -86
execute positioned ~-86 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -86
execute if score #xmin mz matches 9999 positioned ~-85 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -85
execute positioned ~-85 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -85
execute if score #xmin mz matches 9999 positioned ~-84 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -84
execute positioned ~-84 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -84
execute if score #xmin mz matches 9999 positioned ~-83 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -83
execute positioned ~-83 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -83
execute if score #xmin mz matches 9999 positioned ~-82 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -82
execute positioned ~-82 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -82
execute if score #xmin mz matches 9999 positioned ~-81 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -81
execute positioned ~-81 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -81
execute if score #xmin mz matches 9999 positioned ~-80 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -80
execute positioned ~-80 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -80
execute if score #xmin mz matches 9999 positioned ~-79 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -79
execute positioned ~-79 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -79
execute if score #xmin mz matches 9999 positioned ~-78 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -78
execute positioned ~-78 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -78
execute if score #xmin mz matches 9999 positioned ~-77 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -77
execute positioned ~-77 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -77
execute if score #xmin mz matches 9999 positioned ~-76 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -76
execute positioned ~-76 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -76
execute if score #xmin mz matches 9999 positioned ~-75 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -75
execute positioned ~-75 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -75
execute if score #xmin mz matches 9999 positioned ~-74 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -74
execute positioned ~-74 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -74
execute if score #xmin mz matches 9999 positioned ~-73 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -73
execute positioned ~-73 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -73
execute if score #xmin mz matches 9999 positioned ~-72 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -72
execute positioned ~-72 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -72
execute if score #xmin mz matches 9999 positioned ~-71 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -71
execute positioned ~-71 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -71
execute if score #xmin mz matches 9999 positioned ~-70 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -70
execute positioned ~-70 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -70
execute if score #xmin mz matches 9999 positioned ~-69 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -69
execute positioned ~-69 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -69
execute if score #xmin mz matches 9999 positioned ~-68 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -68
execute positioned ~-68 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -68
execute if score #xmin mz matches 9999 positioned ~-67 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -67
execute positioned ~-67 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -67
execute if score #xmin mz matches 9999 positioned ~-66 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -66
execute positioned ~-66 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -66
execute if score #xmin mz matches 9999 positioned ~-65 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -65
execute positioned ~-65 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -65
execute if score #xmin mz matches 9999 positioned ~-64 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -64
execute positioned ~-64 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -64
execute if score #xmin mz matches 9999 positioned ~-63 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -63
execute positioned ~-63 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -63
execute if score #xmin mz matches 9999 positioned ~-62 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -62
execute positioned ~-62 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -62
execute if score #xmin mz matches 9999 positioned ~-61 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -61
execute positioned ~-61 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -61
execute if score #xmin mz matches 9999 positioned ~-60 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -60
execute positioned ~-60 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -60
execute if score #xmin mz matches 9999 positioned ~-59 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -59
execute positioned ~-59 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -59
execute if score #xmin mz matches 9999 positioned ~-58 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -58
execute positioned ~-58 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -58
execute if score #xmin mz matches 9999 positioned ~-57 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -57
execute positioned ~-57 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -57
execute if score #xmin mz matches 9999 positioned ~-56 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -56
execute positioned ~-56 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -56
execute if score #xmin mz matches 9999 positioned ~-55 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -55
execute positioned ~-55 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -55
execute if score #xmin mz matches 9999 positioned ~-54 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -54
execute positioned ~-54 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -54
execute if score #xmin mz matches 9999 positioned ~-53 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -53
execute positioned ~-53 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -53
execute if score #xmin mz matches 9999 positioned ~-52 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -52
execute positioned ~-52 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -52
execute if score #xmin mz matches 9999 positioned ~-51 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -51
execute positioned ~-51 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -51
execute if score #xmin mz matches 9999 positioned ~-50 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -50
execute positioned ~-50 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -50
execute if score #xmin mz matches 9999 positioned ~-49 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -49
execute positioned ~-49 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -49
execute if score #xmin mz matches 9999 positioned ~-48 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -48
execute positioned ~-48 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -48
execute if score #xmin mz matches 9999 positioned ~-47 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -47
execute positioned ~-47 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -47
execute if score #xmin mz matches 9999 positioned ~-46 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -46
execute positioned ~-46 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -46
execute if score #xmin mz matches 9999 positioned ~-45 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -45
execute positioned ~-45 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -45
execute if score #xmin mz matches 9999 positioned ~-44 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -44
execute positioned ~-44 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -44
execute if score #xmin mz matches 9999 positioned ~-43 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -43
execute positioned ~-43 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -43
execute if score #xmin mz matches 9999 positioned ~-42 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -42
execute positioned ~-42 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -42
execute if score #xmin mz matches 9999 positioned ~-41 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -41
execute positioned ~-41 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -41
execute if score #xmin mz matches 9999 positioned ~-40 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -40
execute positioned ~-40 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -40
execute if score #xmin mz matches 9999 positioned ~-39 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -39
execute positioned ~-39 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -39
execute if score #xmin mz matches 9999 positioned ~-38 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -38
execute positioned ~-38 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -38
execute if score #xmin mz matches 9999 positioned ~-37 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -37
execute positioned ~-37 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -37
execute if score #xmin mz matches 9999 positioned ~-36 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -36
execute positioned ~-36 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -36
execute if score #xmin mz matches 9999 positioned ~-35 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -35
execute positioned ~-35 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -35
execute if score #xmin mz matches 9999 positioned ~-34 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -34
execute positioned ~-34 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -34
execute if score #xmin mz matches 9999 positioned ~-33 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -33
execute positioned ~-33 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -33
execute if score #xmin mz matches 9999 positioned ~-32 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -32
execute positioned ~-32 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -32
execute if score #xmin mz matches 9999 positioned ~-31 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -31
execute positioned ~-31 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -31
execute if score #xmin mz matches 9999 positioned ~-30 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -30
execute positioned ~-30 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -30
execute if score #xmin mz matches 9999 positioned ~-29 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -29
execute positioned ~-29 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -29
execute if score #xmin mz matches 9999 positioned ~-28 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -28
execute positioned ~-28 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -28
execute if score #xmin mz matches 9999 positioned ~-27 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -27
execute positioned ~-27 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -27
execute if score #xmin mz matches 9999 positioned ~-26 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -26
execute positioned ~-26 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -26
execute if score #xmin mz matches 9999 positioned ~-25 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -25
execute positioned ~-25 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -25
execute if score #xmin mz matches 9999 positioned ~-24 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -24
execute positioned ~-24 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -24
execute if score #xmin mz matches 9999 positioned ~-23 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -23
execute positioned ~-23 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -23
execute if score #xmin mz matches 9999 positioned ~-22 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -22
execute positioned ~-22 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -22
execute if score #xmin mz matches 9999 positioned ~-21 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -21
execute positioned ~-21 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -21
execute if score #xmin mz matches 9999 positioned ~-20 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -20
execute positioned ~-20 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -20
execute if score #xmin mz matches 9999 positioned ~-19 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -19
execute positioned ~-19 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -19
execute if score #xmin mz matches 9999 positioned ~-18 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -18
execute positioned ~-18 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -18
execute if score #xmin mz matches 9999 positioned ~-17 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -17
execute positioned ~-17 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -17
execute if score #xmin mz matches 9999 positioned ~-16 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -16
execute positioned ~-16 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -16
execute if score #xmin mz matches 9999 positioned ~-15 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -15
execute positioned ~-15 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -15
execute if score #xmin mz matches 9999 positioned ~-14 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -14
execute positioned ~-14 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -14
execute if score #xmin mz matches 9999 positioned ~-13 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -13
execute positioned ~-13 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -13
execute if score #xmin mz matches 9999 positioned ~-12 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -12
execute positioned ~-12 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -12
execute if score #xmin mz matches 9999 positioned ~-11 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -11
execute positioned ~-11 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -11
execute if score #xmin mz matches 9999 positioned ~-10 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -10
execute positioned ~-10 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -10
execute if score #xmin mz matches 9999 positioned ~-9 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -9
execute positioned ~-9 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -9
execute if score #xmin mz matches 9999 positioned ~-8 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -8
execute positioned ~-8 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -8
execute if score #xmin mz matches 9999 positioned ~-7 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -7
execute positioned ~-7 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -7
execute if score #xmin mz matches 9999 positioned ~-6 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -6
execute positioned ~-6 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -6
execute if score #xmin mz matches 9999 positioned ~-5 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -5
execute positioned ~-5 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -5
execute if score #xmin mz matches 9999 positioned ~-4 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -4
execute positioned ~-4 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -4
execute if score #xmin mz matches 9999 positioned ~-3 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -3
execute positioned ~-3 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -3
execute if score #xmin mz matches 9999 positioned ~-2 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -2
execute positioned ~-2 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -2
execute if score #xmin mz matches 9999 positioned ~-1 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz -1
execute positioned ~-1 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz -1
execute if score #xmin mz matches 9999 positioned ~0 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 0
execute positioned ~0 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 0
execute if score #xmin mz matches 9999 positioned ~1 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 1
execute positioned ~1 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 1
execute if score #xmin mz matches 9999 positioned ~2 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 2
execute positioned ~2 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 2
execute if score #xmin mz matches 9999 positioned ~3 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 3
execute positioned ~3 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 3
execute if score #xmin mz matches 9999 positioned ~4 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 4
execute positioned ~4 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 4
execute if score #xmin mz matches 9999 positioned ~5 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 5
execute positioned ~5 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 5
execute if score #xmin mz matches 9999 positioned ~6 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 6
execute positioned ~6 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 6
execute if score #xmin mz matches 9999 positioned ~7 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 7
execute positioned ~7 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 7
execute if score #xmin mz matches 9999 positioned ~8 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 8
execute positioned ~8 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 8
execute if score #xmin mz matches 9999 positioned ~9 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 9
execute positioned ~9 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 9
execute if score #xmin mz matches 9999 positioned ~10 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 10
execute positioned ~10 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 10
execute if score #xmin mz matches 9999 positioned ~11 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 11
execute positioned ~11 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 11
execute if score #xmin mz matches 9999 positioned ~12 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 12
execute positioned ~12 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 12
execute if score #xmin mz matches 9999 positioned ~13 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 13
execute positioned ~13 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 13
execute if score #xmin mz matches 9999 positioned ~14 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 14
execute positioned ~14 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 14
execute if score #xmin mz matches 9999 positioned ~15 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 15
execute positioned ~15 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 15
execute if score #xmin mz matches 9999 positioned ~16 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 16
execute positioned ~16 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 16
execute if score #xmin mz matches 9999 positioned ~17 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 17
execute positioned ~17 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 17
execute if score #xmin mz matches 9999 positioned ~18 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 18
execute positioned ~18 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 18
execute if score #xmin mz matches 9999 positioned ~19 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 19
execute positioned ~19 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 19
execute if score #xmin mz matches 9999 positioned ~20 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 20
execute positioned ~20 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 20
execute if score #xmin mz matches 9999 positioned ~21 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 21
execute positioned ~21 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 21
execute if score #xmin mz matches 9999 positioned ~22 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 22
execute positioned ~22 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 22
execute if score #xmin mz matches 9999 positioned ~23 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 23
execute positioned ~23 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 23
execute if score #xmin mz matches 9999 positioned ~24 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 24
execute positioned ~24 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 24
execute if score #xmin mz matches 9999 positioned ~25 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 25
execute positioned ~25 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 25
execute if score #xmin mz matches 9999 positioned ~26 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 26
execute positioned ~26 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 26
execute if score #xmin mz matches 9999 positioned ~27 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 27
execute positioned ~27 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 27
execute if score #xmin mz matches 9999 positioned ~28 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 28
execute positioned ~28 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 28
execute if score #xmin mz matches 9999 positioned ~29 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 29
execute positioned ~29 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 29
execute if score #xmin mz matches 9999 positioned ~30 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 30
execute positioned ~30 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 30
execute if score #xmin mz matches 9999 positioned ~31 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 31
execute positioned ~31 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 31
execute if score #xmin mz matches 9999 positioned ~32 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 32
execute positioned ~32 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 32
execute if score #xmin mz matches 9999 positioned ~33 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 33
execute positioned ~33 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 33
execute if score #xmin mz matches 9999 positioned ~34 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 34
execute positioned ~34 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 34
execute if score #xmin mz matches 9999 positioned ~35 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 35
execute positioned ~35 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 35
execute if score #xmin mz matches 9999 positioned ~36 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 36
execute positioned ~36 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 36
execute if score #xmin mz matches 9999 positioned ~37 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 37
execute positioned ~37 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 37
execute if score #xmin mz matches 9999 positioned ~38 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 38
execute positioned ~38 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 38
execute if score #xmin mz matches 9999 positioned ~39 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 39
execute positioned ~39 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 39
execute if score #xmin mz matches 9999 positioned ~40 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 40
execute positioned ~40 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 40
execute if score #xmin mz matches 9999 positioned ~41 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 41
execute positioned ~41 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 41
execute if score #xmin mz matches 9999 positioned ~42 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 42
execute positioned ~42 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 42
execute if score #xmin mz matches 9999 positioned ~43 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 43
execute positioned ~43 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 43
execute if score #xmin mz matches 9999 positioned ~44 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 44
execute positioned ~44 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 44
execute if score #xmin mz matches 9999 positioned ~45 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 45
execute positioned ~45 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 45
execute if score #xmin mz matches 9999 positioned ~46 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 46
execute positioned ~46 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 46
execute if score #xmin mz matches 9999 positioned ~47 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 47
execute positioned ~47 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 47
execute if score #xmin mz matches 9999 positioned ~48 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 48
execute positioned ~48 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 48
execute if score #xmin mz matches 9999 positioned ~49 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 49
execute positioned ~49 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 49
execute if score #xmin mz matches 9999 positioned ~50 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 50
execute positioned ~50 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 50
execute if score #xmin mz matches 9999 positioned ~51 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 51
execute positioned ~51 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 51
execute if score #xmin mz matches 9999 positioned ~52 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 52
execute positioned ~52 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 52
execute if score #xmin mz matches 9999 positioned ~53 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 53
execute positioned ~53 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 53
execute if score #xmin mz matches 9999 positioned ~54 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 54
execute positioned ~54 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 54
execute if score #xmin mz matches 9999 positioned ~55 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 55
execute positioned ~55 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 55
execute if score #xmin mz matches 9999 positioned ~56 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 56
execute positioned ~56 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 56
execute if score #xmin mz matches 9999 positioned ~57 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 57
execute positioned ~57 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 57
execute if score #xmin mz matches 9999 positioned ~58 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 58
execute positioned ~58 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 58
execute if score #xmin mz matches 9999 positioned ~59 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 59
execute positioned ~59 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 59
execute if score #xmin mz matches 9999 positioned ~60 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 60
execute positioned ~60 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 60
execute if score #xmin mz matches 9999 positioned ~61 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 61
execute positioned ~61 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 61
execute if score #xmin mz matches 9999 positioned ~62 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 62
execute positioned ~62 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 62
execute if score #xmin mz matches 9999 positioned ~63 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 63
execute positioned ~63 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 63
execute if score #xmin mz matches 9999 positioned ~64 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 64
execute positioned ~64 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 64
execute if score #xmin mz matches 9999 positioned ~65 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 65
execute positioned ~65 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 65
execute if score #xmin mz matches 9999 positioned ~66 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 66
execute positioned ~66 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 66
execute if score #xmin mz matches 9999 positioned ~67 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 67
execute positioned ~67 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 67
execute if score #xmin mz matches 9999 positioned ~68 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 68
execute positioned ~68 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 68
execute if score #xmin mz matches 9999 positioned ~69 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 69
execute positioned ~69 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 69
execute if score #xmin mz matches 9999 positioned ~70 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 70
execute positioned ~70 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 70
execute if score #xmin mz matches 9999 positioned ~71 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 71
execute positioned ~71 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 71
execute if score #xmin mz matches 9999 positioned ~72 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 72
execute positioned ~72 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 72
execute if score #xmin mz matches 9999 positioned ~73 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 73
execute positioned ~73 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 73
execute if score #xmin mz matches 9999 positioned ~74 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 74
execute positioned ~74 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 74
execute if score #xmin mz matches 9999 positioned ~75 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 75
execute positioned ~75 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 75
execute if score #xmin mz matches 9999 positioned ~76 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 76
execute positioned ~76 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 76
execute if score #xmin mz matches 9999 positioned ~77 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 77
execute positioned ~77 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 77
execute if score #xmin mz matches 9999 positioned ~78 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 78
execute positioned ~78 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 78
execute if score #xmin mz matches 9999 positioned ~79 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 79
execute positioned ~79 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 79
execute if score #xmin mz matches 9999 positioned ~80 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 80
execute positioned ~80 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 80
execute if score #xmin mz matches 9999 positioned ~81 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 81
execute positioned ~81 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 81
execute if score #xmin mz matches 9999 positioned ~82 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 82
execute positioned ~82 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 82
execute if score #xmin mz matches 9999 positioned ~83 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 83
execute positioned ~83 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 83
execute if score #xmin mz matches 9999 positioned ~84 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 84
execute positioned ~84 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 84
execute if score #xmin mz matches 9999 positioned ~85 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 85
execute positioned ~85 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 85
execute if score #xmin mz matches 9999 positioned ~86 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 86
execute positioned ~86 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 86
execute if score #xmin mz matches 9999 positioned ~87 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 87
execute positioned ~87 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 87
execute if score #xmin mz matches 9999 positioned ~88 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 88
execute positioned ~88 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 88
execute if score #xmin mz matches 9999 positioned ~89 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 89
execute positioned ~89 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 89
execute if score #xmin mz matches 9999 positioned ~90 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 90
execute positioned ~90 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 90
execute if score #xmin mz matches 9999 positioned ~91 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 91
execute positioned ~91 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 91
execute if score #xmin mz matches 9999 positioned ~92 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 92
execute positioned ~92 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 92
execute if score #xmin mz matches 9999 positioned ~93 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 93
execute positioned ~93 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 93
execute if score #xmin mz matches 9999 positioned ~94 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 94
execute positioned ~94 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 94
execute if score #xmin mz matches 9999 positioned ~95 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 95
execute positioned ~95 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 95
execute if score #xmin mz matches 9999 positioned ~96 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 96
execute positioned ~96 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 96
execute if score #xmin mz matches 9999 positioned ~97 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 97
execute positioned ~97 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 97
execute if score #xmin mz matches 9999 positioned ~98 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 98
execute positioned ~98 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 98
execute if score #xmin mz matches 9999 positioned ~99 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 99
execute positioned ~99 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 99
execute if score #xmin mz matches 9999 positioned ~100 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 100
execute positioned ~100 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 100
execute if score #xmin mz matches 9999 positioned ~101 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 101
execute positioned ~101 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 101
execute if score #xmin mz matches 9999 positioned ~102 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 102
execute positioned ~102 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 102
execute if score #xmin mz matches 9999 positioned ~103 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 103
execute positioned ~103 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 103
execute if score #xmin mz matches 9999 positioned ~104 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 104
execute positioned ~104 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 104
execute if score #xmin mz matches 9999 positioned ~105 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 105
execute positioned ~105 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 105
execute if score #xmin mz matches 9999 positioned ~106 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 106
execute positioned ~106 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 106
execute if score #xmin mz matches 9999 positioned ~107 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 107
execute positioned ~107 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 107
execute if score #xmin mz matches 9999 positioned ~108 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 108
execute positioned ~108 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 108
execute if score #xmin mz matches 9999 positioned ~109 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 109
execute positioned ~109 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 109
execute if score #xmin mz matches 9999 positioned ~110 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 110
execute positioned ~110 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 110
execute if score #xmin mz matches 9999 positioned ~111 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 111
execute positioned ~111 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 111
execute if score #xmin mz matches 9999 positioned ~112 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 112
execute positioned ~112 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 112
execute if score #xmin mz matches 9999 positioned ~113 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 113
execute positioned ~113 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 113
execute if score #xmin mz matches 9999 positioned ~114 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 114
execute positioned ~114 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 114
execute if score #xmin mz matches 9999 positioned ~115 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 115
execute positioned ~115 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 115
execute if score #xmin mz matches 9999 positioned ~116 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 116
execute positioned ~116 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 116
execute if score #xmin mz matches 9999 positioned ~117 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 117
execute positioned ~117 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 117
execute if score #xmin mz matches 9999 positioned ~118 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 118
execute positioned ~118 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 118
execute if score #xmin mz matches 9999 positioned ~119 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 119
execute positioned ~119 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 119
execute if score #xmin mz matches 9999 positioned ~120 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmin mz 120
execute positioned ~120 ~ ~ if predicate mzcheckpoint:propia run scoreboard players set #xmax mz 120
execute if score #zmin mz matches 9999 positioned ~ ~ ~-120 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -120
execute positioned ~ ~ ~-120 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -120
execute if score #zmin mz matches 9999 positioned ~ ~ ~-119 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -119
execute positioned ~ ~ ~-119 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -119
execute if score #zmin mz matches 9999 positioned ~ ~ ~-118 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -118
execute positioned ~ ~ ~-118 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -118
execute if score #zmin mz matches 9999 positioned ~ ~ ~-117 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -117
execute positioned ~ ~ ~-117 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -117
execute if score #zmin mz matches 9999 positioned ~ ~ ~-116 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -116
execute positioned ~ ~ ~-116 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -116
execute if score #zmin mz matches 9999 positioned ~ ~ ~-115 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -115
execute positioned ~ ~ ~-115 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -115
execute if score #zmin mz matches 9999 positioned ~ ~ ~-114 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -114
execute positioned ~ ~ ~-114 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -114
execute if score #zmin mz matches 9999 positioned ~ ~ ~-113 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -113
execute positioned ~ ~ ~-113 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -113
execute if score #zmin mz matches 9999 positioned ~ ~ ~-112 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -112
execute positioned ~ ~ ~-112 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -112
execute if score #zmin mz matches 9999 positioned ~ ~ ~-111 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -111
execute positioned ~ ~ ~-111 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -111
execute if score #zmin mz matches 9999 positioned ~ ~ ~-110 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -110
execute positioned ~ ~ ~-110 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -110
execute if score #zmin mz matches 9999 positioned ~ ~ ~-109 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -109
execute positioned ~ ~ ~-109 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -109
execute if score #zmin mz matches 9999 positioned ~ ~ ~-108 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -108
execute positioned ~ ~ ~-108 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -108
execute if score #zmin mz matches 9999 positioned ~ ~ ~-107 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -107
execute positioned ~ ~ ~-107 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -107
execute if score #zmin mz matches 9999 positioned ~ ~ ~-106 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -106
execute positioned ~ ~ ~-106 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -106
execute if score #zmin mz matches 9999 positioned ~ ~ ~-105 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -105
execute positioned ~ ~ ~-105 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -105
execute if score #zmin mz matches 9999 positioned ~ ~ ~-104 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -104
execute positioned ~ ~ ~-104 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -104
execute if score #zmin mz matches 9999 positioned ~ ~ ~-103 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -103
execute positioned ~ ~ ~-103 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -103
execute if score #zmin mz matches 9999 positioned ~ ~ ~-102 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -102
execute positioned ~ ~ ~-102 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -102
execute if score #zmin mz matches 9999 positioned ~ ~ ~-101 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -101
execute positioned ~ ~ ~-101 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -101
execute if score #zmin mz matches 9999 positioned ~ ~ ~-100 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -100
execute positioned ~ ~ ~-100 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -100
execute if score #zmin mz matches 9999 positioned ~ ~ ~-99 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -99
execute positioned ~ ~ ~-99 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -99
execute if score #zmin mz matches 9999 positioned ~ ~ ~-98 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -98
execute positioned ~ ~ ~-98 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -98
execute if score #zmin mz matches 9999 positioned ~ ~ ~-97 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -97
execute positioned ~ ~ ~-97 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -97
execute if score #zmin mz matches 9999 positioned ~ ~ ~-96 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -96
execute positioned ~ ~ ~-96 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -96
execute if score #zmin mz matches 9999 positioned ~ ~ ~-95 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -95
execute positioned ~ ~ ~-95 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -95
execute if score #zmin mz matches 9999 positioned ~ ~ ~-94 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -94
execute positioned ~ ~ ~-94 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -94
execute if score #zmin mz matches 9999 positioned ~ ~ ~-93 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -93
execute positioned ~ ~ ~-93 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -93
execute if score #zmin mz matches 9999 positioned ~ ~ ~-92 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -92
execute positioned ~ ~ ~-92 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -92
execute if score #zmin mz matches 9999 positioned ~ ~ ~-91 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -91
execute positioned ~ ~ ~-91 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -91
execute if score #zmin mz matches 9999 positioned ~ ~ ~-90 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -90
execute positioned ~ ~ ~-90 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -90
execute if score #zmin mz matches 9999 positioned ~ ~ ~-89 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -89
execute positioned ~ ~ ~-89 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -89
execute if score #zmin mz matches 9999 positioned ~ ~ ~-88 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -88
execute positioned ~ ~ ~-88 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -88
execute if score #zmin mz matches 9999 positioned ~ ~ ~-87 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -87
execute positioned ~ ~ ~-87 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -87
execute if score #zmin mz matches 9999 positioned ~ ~ ~-86 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -86
execute positioned ~ ~ ~-86 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -86
execute if score #zmin mz matches 9999 positioned ~ ~ ~-85 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -85
execute positioned ~ ~ ~-85 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -85
execute if score #zmin mz matches 9999 positioned ~ ~ ~-84 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -84
execute positioned ~ ~ ~-84 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -84
execute if score #zmin mz matches 9999 positioned ~ ~ ~-83 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -83
execute positioned ~ ~ ~-83 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -83
execute if score #zmin mz matches 9999 positioned ~ ~ ~-82 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -82
execute positioned ~ ~ ~-82 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -82
execute if score #zmin mz matches 9999 positioned ~ ~ ~-81 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -81
execute positioned ~ ~ ~-81 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -81
execute if score #zmin mz matches 9999 positioned ~ ~ ~-80 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -80
execute positioned ~ ~ ~-80 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -80
execute if score #zmin mz matches 9999 positioned ~ ~ ~-79 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -79
execute positioned ~ ~ ~-79 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -79
execute if score #zmin mz matches 9999 positioned ~ ~ ~-78 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -78
execute positioned ~ ~ ~-78 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -78
execute if score #zmin mz matches 9999 positioned ~ ~ ~-77 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -77
execute positioned ~ ~ ~-77 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -77
execute if score #zmin mz matches 9999 positioned ~ ~ ~-76 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -76
execute positioned ~ ~ ~-76 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -76
execute if score #zmin mz matches 9999 positioned ~ ~ ~-75 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -75
execute positioned ~ ~ ~-75 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -75
execute if score #zmin mz matches 9999 positioned ~ ~ ~-74 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -74
execute positioned ~ ~ ~-74 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -74
execute if score #zmin mz matches 9999 positioned ~ ~ ~-73 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -73
execute positioned ~ ~ ~-73 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -73
execute if score #zmin mz matches 9999 positioned ~ ~ ~-72 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -72
execute positioned ~ ~ ~-72 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -72
execute if score #zmin mz matches 9999 positioned ~ ~ ~-71 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -71
execute positioned ~ ~ ~-71 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -71
execute if score #zmin mz matches 9999 positioned ~ ~ ~-70 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -70
execute positioned ~ ~ ~-70 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -70
execute if score #zmin mz matches 9999 positioned ~ ~ ~-69 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -69
execute positioned ~ ~ ~-69 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -69
execute if score #zmin mz matches 9999 positioned ~ ~ ~-68 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -68
execute positioned ~ ~ ~-68 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -68
execute if score #zmin mz matches 9999 positioned ~ ~ ~-67 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -67
execute positioned ~ ~ ~-67 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -67
execute if score #zmin mz matches 9999 positioned ~ ~ ~-66 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -66
execute positioned ~ ~ ~-66 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -66
execute if score #zmin mz matches 9999 positioned ~ ~ ~-65 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -65
execute positioned ~ ~ ~-65 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -65
execute if score #zmin mz matches 9999 positioned ~ ~ ~-64 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -64
execute positioned ~ ~ ~-64 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -64
execute if score #zmin mz matches 9999 positioned ~ ~ ~-63 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -63
execute positioned ~ ~ ~-63 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -63
execute if score #zmin mz matches 9999 positioned ~ ~ ~-62 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -62
execute positioned ~ ~ ~-62 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -62
execute if score #zmin mz matches 9999 positioned ~ ~ ~-61 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -61
execute positioned ~ ~ ~-61 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -61
execute if score #zmin mz matches 9999 positioned ~ ~ ~-60 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -60
execute positioned ~ ~ ~-60 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -60
execute if score #zmin mz matches 9999 positioned ~ ~ ~-59 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -59
execute positioned ~ ~ ~-59 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -59
execute if score #zmin mz matches 9999 positioned ~ ~ ~-58 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -58
execute positioned ~ ~ ~-58 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -58
execute if score #zmin mz matches 9999 positioned ~ ~ ~-57 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -57
execute positioned ~ ~ ~-57 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -57
execute if score #zmin mz matches 9999 positioned ~ ~ ~-56 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -56
execute positioned ~ ~ ~-56 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -56
execute if score #zmin mz matches 9999 positioned ~ ~ ~-55 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -55
execute positioned ~ ~ ~-55 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -55
execute if score #zmin mz matches 9999 positioned ~ ~ ~-54 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -54
execute positioned ~ ~ ~-54 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -54
execute if score #zmin mz matches 9999 positioned ~ ~ ~-53 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -53
execute positioned ~ ~ ~-53 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -53
execute if score #zmin mz matches 9999 positioned ~ ~ ~-52 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -52
execute positioned ~ ~ ~-52 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -52
execute if score #zmin mz matches 9999 positioned ~ ~ ~-51 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -51
execute positioned ~ ~ ~-51 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -51
execute if score #zmin mz matches 9999 positioned ~ ~ ~-50 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -50
execute positioned ~ ~ ~-50 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -50
execute if score #zmin mz matches 9999 positioned ~ ~ ~-49 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -49
execute positioned ~ ~ ~-49 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -49
execute if score #zmin mz matches 9999 positioned ~ ~ ~-48 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -48
execute positioned ~ ~ ~-48 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -48
execute if score #zmin mz matches 9999 positioned ~ ~ ~-47 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -47
execute positioned ~ ~ ~-47 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -47
execute if score #zmin mz matches 9999 positioned ~ ~ ~-46 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -46
execute positioned ~ ~ ~-46 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -46
execute if score #zmin mz matches 9999 positioned ~ ~ ~-45 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -45
execute positioned ~ ~ ~-45 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -45
execute if score #zmin mz matches 9999 positioned ~ ~ ~-44 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -44
execute positioned ~ ~ ~-44 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -44
execute if score #zmin mz matches 9999 positioned ~ ~ ~-43 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -43
execute positioned ~ ~ ~-43 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -43
execute if score #zmin mz matches 9999 positioned ~ ~ ~-42 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -42
execute positioned ~ ~ ~-42 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -42
execute if score #zmin mz matches 9999 positioned ~ ~ ~-41 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -41
execute positioned ~ ~ ~-41 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -41
execute if score #zmin mz matches 9999 positioned ~ ~ ~-40 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -40
execute positioned ~ ~ ~-40 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -40
execute if score #zmin mz matches 9999 positioned ~ ~ ~-39 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -39
execute positioned ~ ~ ~-39 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -39
execute if score #zmin mz matches 9999 positioned ~ ~ ~-38 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -38
execute positioned ~ ~ ~-38 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -38
execute if score #zmin mz matches 9999 positioned ~ ~ ~-37 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -37
execute positioned ~ ~ ~-37 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -37
execute if score #zmin mz matches 9999 positioned ~ ~ ~-36 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -36
execute positioned ~ ~ ~-36 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -36
execute if score #zmin mz matches 9999 positioned ~ ~ ~-35 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -35
execute positioned ~ ~ ~-35 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -35
execute if score #zmin mz matches 9999 positioned ~ ~ ~-34 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -34
execute positioned ~ ~ ~-34 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -34
execute if score #zmin mz matches 9999 positioned ~ ~ ~-33 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -33
execute positioned ~ ~ ~-33 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -33
execute if score #zmin mz matches 9999 positioned ~ ~ ~-32 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -32
execute positioned ~ ~ ~-32 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -32
execute if score #zmin mz matches 9999 positioned ~ ~ ~-31 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -31
execute positioned ~ ~ ~-31 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -31
execute if score #zmin mz matches 9999 positioned ~ ~ ~-30 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -30
execute positioned ~ ~ ~-30 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -30
execute if score #zmin mz matches 9999 positioned ~ ~ ~-29 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -29
execute positioned ~ ~ ~-29 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -29
execute if score #zmin mz matches 9999 positioned ~ ~ ~-28 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -28
execute positioned ~ ~ ~-28 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -28
execute if score #zmin mz matches 9999 positioned ~ ~ ~-27 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -27
execute positioned ~ ~ ~-27 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -27
execute if score #zmin mz matches 9999 positioned ~ ~ ~-26 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -26
execute positioned ~ ~ ~-26 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -26
execute if score #zmin mz matches 9999 positioned ~ ~ ~-25 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -25
execute positioned ~ ~ ~-25 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -25
execute if score #zmin mz matches 9999 positioned ~ ~ ~-24 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -24
execute positioned ~ ~ ~-24 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -24
execute if score #zmin mz matches 9999 positioned ~ ~ ~-23 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -23
execute positioned ~ ~ ~-23 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -23
execute if score #zmin mz matches 9999 positioned ~ ~ ~-22 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -22
execute positioned ~ ~ ~-22 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -22
execute if score #zmin mz matches 9999 positioned ~ ~ ~-21 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -21
execute positioned ~ ~ ~-21 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -21
execute if score #zmin mz matches 9999 positioned ~ ~ ~-20 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -20
execute positioned ~ ~ ~-20 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -20
execute if score #zmin mz matches 9999 positioned ~ ~ ~-19 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -19
execute positioned ~ ~ ~-19 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -19
execute if score #zmin mz matches 9999 positioned ~ ~ ~-18 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -18
execute positioned ~ ~ ~-18 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -18
execute if score #zmin mz matches 9999 positioned ~ ~ ~-17 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -17
execute positioned ~ ~ ~-17 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -17
execute if score #zmin mz matches 9999 positioned ~ ~ ~-16 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -16
execute positioned ~ ~ ~-16 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -16
execute if score #zmin mz matches 9999 positioned ~ ~ ~-15 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -15
execute positioned ~ ~ ~-15 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -15
execute if score #zmin mz matches 9999 positioned ~ ~ ~-14 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -14
execute positioned ~ ~ ~-14 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -14
execute if score #zmin mz matches 9999 positioned ~ ~ ~-13 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -13
execute positioned ~ ~ ~-13 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -13
execute if score #zmin mz matches 9999 positioned ~ ~ ~-12 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -12
execute positioned ~ ~ ~-12 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -12
execute if score #zmin mz matches 9999 positioned ~ ~ ~-11 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -11
execute positioned ~ ~ ~-11 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -11
execute if score #zmin mz matches 9999 positioned ~ ~ ~-10 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -10
execute positioned ~ ~ ~-10 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -10
execute if score #zmin mz matches 9999 positioned ~ ~ ~-9 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -9
execute positioned ~ ~ ~-9 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -9
execute if score #zmin mz matches 9999 positioned ~ ~ ~-8 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -8
execute positioned ~ ~ ~-8 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -8
execute if score #zmin mz matches 9999 positioned ~ ~ ~-7 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -7
execute positioned ~ ~ ~-7 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -7
execute if score #zmin mz matches 9999 positioned ~ ~ ~-6 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -6
execute positioned ~ ~ ~-6 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -6
execute if score #zmin mz matches 9999 positioned ~ ~ ~-5 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -5
execute positioned ~ ~ ~-5 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -5
execute if score #zmin mz matches 9999 positioned ~ ~ ~-4 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -4
execute positioned ~ ~ ~-4 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -4
execute if score #zmin mz matches 9999 positioned ~ ~ ~-3 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -3
execute positioned ~ ~ ~-3 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -3
execute if score #zmin mz matches 9999 positioned ~ ~ ~-2 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -2
execute positioned ~ ~ ~-2 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -2
execute if score #zmin mz matches 9999 positioned ~ ~ ~-1 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz -1
execute positioned ~ ~ ~-1 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz -1
execute if score #zmin mz matches 9999 positioned ~ ~ ~0 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 0
execute positioned ~ ~ ~0 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 0
execute if score #zmin mz matches 9999 positioned ~ ~ ~1 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 1
execute positioned ~ ~ ~1 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 1
execute if score #zmin mz matches 9999 positioned ~ ~ ~2 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 2
execute positioned ~ ~ ~2 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 2
execute if score #zmin mz matches 9999 positioned ~ ~ ~3 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 3
execute positioned ~ ~ ~3 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 3
execute if score #zmin mz matches 9999 positioned ~ ~ ~4 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 4
execute positioned ~ ~ ~4 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 4
execute if score #zmin mz matches 9999 positioned ~ ~ ~5 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 5
execute positioned ~ ~ ~5 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 5
execute if score #zmin mz matches 9999 positioned ~ ~ ~6 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 6
execute positioned ~ ~ ~6 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 6
execute if score #zmin mz matches 9999 positioned ~ ~ ~7 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 7
execute positioned ~ ~ ~7 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 7
execute if score #zmin mz matches 9999 positioned ~ ~ ~8 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 8
execute positioned ~ ~ ~8 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 8
execute if score #zmin mz matches 9999 positioned ~ ~ ~9 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 9
execute positioned ~ ~ ~9 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 9
execute if score #zmin mz matches 9999 positioned ~ ~ ~10 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 10
execute positioned ~ ~ ~10 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 10
execute if score #zmin mz matches 9999 positioned ~ ~ ~11 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 11
execute positioned ~ ~ ~11 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 11
execute if score #zmin mz matches 9999 positioned ~ ~ ~12 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 12
execute positioned ~ ~ ~12 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 12
execute if score #zmin mz matches 9999 positioned ~ ~ ~13 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 13
execute positioned ~ ~ ~13 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 13
execute if score #zmin mz matches 9999 positioned ~ ~ ~14 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 14
execute positioned ~ ~ ~14 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 14
execute if score #zmin mz matches 9999 positioned ~ ~ ~15 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 15
execute positioned ~ ~ ~15 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 15
execute if score #zmin mz matches 9999 positioned ~ ~ ~16 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 16
execute positioned ~ ~ ~16 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 16
execute if score #zmin mz matches 9999 positioned ~ ~ ~17 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 17
execute positioned ~ ~ ~17 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 17
execute if score #zmin mz matches 9999 positioned ~ ~ ~18 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 18
execute positioned ~ ~ ~18 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 18
execute if score #zmin mz matches 9999 positioned ~ ~ ~19 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 19
execute positioned ~ ~ ~19 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 19
execute if score #zmin mz matches 9999 positioned ~ ~ ~20 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 20
execute positioned ~ ~ ~20 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 20
execute if score #zmin mz matches 9999 positioned ~ ~ ~21 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 21
execute positioned ~ ~ ~21 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 21
execute if score #zmin mz matches 9999 positioned ~ ~ ~22 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 22
execute positioned ~ ~ ~22 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 22
execute if score #zmin mz matches 9999 positioned ~ ~ ~23 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 23
execute positioned ~ ~ ~23 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 23
execute if score #zmin mz matches 9999 positioned ~ ~ ~24 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 24
execute positioned ~ ~ ~24 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 24
execute if score #zmin mz matches 9999 positioned ~ ~ ~25 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 25
execute positioned ~ ~ ~25 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 25
execute if score #zmin mz matches 9999 positioned ~ ~ ~26 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 26
execute positioned ~ ~ ~26 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 26
execute if score #zmin mz matches 9999 positioned ~ ~ ~27 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 27
execute positioned ~ ~ ~27 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 27
execute if score #zmin mz matches 9999 positioned ~ ~ ~28 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 28
execute positioned ~ ~ ~28 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 28
execute if score #zmin mz matches 9999 positioned ~ ~ ~29 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 29
execute positioned ~ ~ ~29 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 29
execute if score #zmin mz matches 9999 positioned ~ ~ ~30 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 30
execute positioned ~ ~ ~30 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 30
execute if score #zmin mz matches 9999 positioned ~ ~ ~31 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 31
execute positioned ~ ~ ~31 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 31
execute if score #zmin mz matches 9999 positioned ~ ~ ~32 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 32
execute positioned ~ ~ ~32 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 32
execute if score #zmin mz matches 9999 positioned ~ ~ ~33 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 33
execute positioned ~ ~ ~33 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 33
execute if score #zmin mz matches 9999 positioned ~ ~ ~34 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 34
execute positioned ~ ~ ~34 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 34
execute if score #zmin mz matches 9999 positioned ~ ~ ~35 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 35
execute positioned ~ ~ ~35 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 35
execute if score #zmin mz matches 9999 positioned ~ ~ ~36 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 36
execute positioned ~ ~ ~36 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 36
execute if score #zmin mz matches 9999 positioned ~ ~ ~37 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 37
execute positioned ~ ~ ~37 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 37
execute if score #zmin mz matches 9999 positioned ~ ~ ~38 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 38
execute positioned ~ ~ ~38 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 38
execute if score #zmin mz matches 9999 positioned ~ ~ ~39 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 39
execute positioned ~ ~ ~39 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 39
execute if score #zmin mz matches 9999 positioned ~ ~ ~40 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 40
execute positioned ~ ~ ~40 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 40
execute if score #zmin mz matches 9999 positioned ~ ~ ~41 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 41
execute positioned ~ ~ ~41 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 41
execute if score #zmin mz matches 9999 positioned ~ ~ ~42 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 42
execute positioned ~ ~ ~42 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 42
execute if score #zmin mz matches 9999 positioned ~ ~ ~43 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 43
execute positioned ~ ~ ~43 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 43
execute if score #zmin mz matches 9999 positioned ~ ~ ~44 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 44
execute positioned ~ ~ ~44 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 44
execute if score #zmin mz matches 9999 positioned ~ ~ ~45 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 45
execute positioned ~ ~ ~45 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 45
execute if score #zmin mz matches 9999 positioned ~ ~ ~46 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 46
execute positioned ~ ~ ~46 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 46
execute if score #zmin mz matches 9999 positioned ~ ~ ~47 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 47
execute positioned ~ ~ ~47 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 47
execute if score #zmin mz matches 9999 positioned ~ ~ ~48 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 48
execute positioned ~ ~ ~48 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 48
execute if score #zmin mz matches 9999 positioned ~ ~ ~49 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 49
execute positioned ~ ~ ~49 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 49
execute if score #zmin mz matches 9999 positioned ~ ~ ~50 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 50
execute positioned ~ ~ ~50 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 50
execute if score #zmin mz matches 9999 positioned ~ ~ ~51 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 51
execute positioned ~ ~ ~51 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 51
execute if score #zmin mz matches 9999 positioned ~ ~ ~52 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 52
execute positioned ~ ~ ~52 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 52
execute if score #zmin mz matches 9999 positioned ~ ~ ~53 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 53
execute positioned ~ ~ ~53 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 53
execute if score #zmin mz matches 9999 positioned ~ ~ ~54 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 54
execute positioned ~ ~ ~54 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 54
execute if score #zmin mz matches 9999 positioned ~ ~ ~55 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 55
execute positioned ~ ~ ~55 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 55
execute if score #zmin mz matches 9999 positioned ~ ~ ~56 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 56
execute positioned ~ ~ ~56 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 56
execute if score #zmin mz matches 9999 positioned ~ ~ ~57 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 57
execute positioned ~ ~ ~57 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 57
execute if score #zmin mz matches 9999 positioned ~ ~ ~58 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 58
execute positioned ~ ~ ~58 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 58
execute if score #zmin mz matches 9999 positioned ~ ~ ~59 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 59
execute positioned ~ ~ ~59 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 59
execute if score #zmin mz matches 9999 positioned ~ ~ ~60 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 60
execute positioned ~ ~ ~60 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 60
execute if score #zmin mz matches 9999 positioned ~ ~ ~61 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 61
execute positioned ~ ~ ~61 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 61
execute if score #zmin mz matches 9999 positioned ~ ~ ~62 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 62
execute positioned ~ ~ ~62 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 62
execute if score #zmin mz matches 9999 positioned ~ ~ ~63 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 63
execute positioned ~ ~ ~63 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 63
execute if score #zmin mz matches 9999 positioned ~ ~ ~64 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 64
execute positioned ~ ~ ~64 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 64
execute if score #zmin mz matches 9999 positioned ~ ~ ~65 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 65
execute positioned ~ ~ ~65 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 65
execute if score #zmin mz matches 9999 positioned ~ ~ ~66 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 66
execute positioned ~ ~ ~66 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 66
execute if score #zmin mz matches 9999 positioned ~ ~ ~67 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 67
execute positioned ~ ~ ~67 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 67
execute if score #zmin mz matches 9999 positioned ~ ~ ~68 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 68
execute positioned ~ ~ ~68 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 68
execute if score #zmin mz matches 9999 positioned ~ ~ ~69 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 69
execute positioned ~ ~ ~69 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 69
execute if score #zmin mz matches 9999 positioned ~ ~ ~70 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 70
execute positioned ~ ~ ~70 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 70
execute if score #zmin mz matches 9999 positioned ~ ~ ~71 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 71
execute positioned ~ ~ ~71 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 71
execute if score #zmin mz matches 9999 positioned ~ ~ ~72 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 72
execute positioned ~ ~ ~72 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 72
execute if score #zmin mz matches 9999 positioned ~ ~ ~73 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 73
execute positioned ~ ~ ~73 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 73
execute if score #zmin mz matches 9999 positioned ~ ~ ~74 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 74
execute positioned ~ ~ ~74 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 74
execute if score #zmin mz matches 9999 positioned ~ ~ ~75 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 75
execute positioned ~ ~ ~75 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 75
execute if score #zmin mz matches 9999 positioned ~ ~ ~76 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 76
execute positioned ~ ~ ~76 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 76
execute if score #zmin mz matches 9999 positioned ~ ~ ~77 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 77
execute positioned ~ ~ ~77 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 77
execute if score #zmin mz matches 9999 positioned ~ ~ ~78 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 78
execute positioned ~ ~ ~78 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 78
execute if score #zmin mz matches 9999 positioned ~ ~ ~79 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 79
execute positioned ~ ~ ~79 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 79
execute if score #zmin mz matches 9999 positioned ~ ~ ~80 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 80
execute positioned ~ ~ ~80 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 80
execute if score #zmin mz matches 9999 positioned ~ ~ ~81 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 81
execute positioned ~ ~ ~81 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 81
execute if score #zmin mz matches 9999 positioned ~ ~ ~82 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 82
execute positioned ~ ~ ~82 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 82
execute if score #zmin mz matches 9999 positioned ~ ~ ~83 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 83
execute positioned ~ ~ ~83 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 83
execute if score #zmin mz matches 9999 positioned ~ ~ ~84 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 84
execute positioned ~ ~ ~84 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 84
execute if score #zmin mz matches 9999 positioned ~ ~ ~85 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 85
execute positioned ~ ~ ~85 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 85
execute if score #zmin mz matches 9999 positioned ~ ~ ~86 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 86
execute positioned ~ ~ ~86 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 86
execute if score #zmin mz matches 9999 positioned ~ ~ ~87 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 87
execute positioned ~ ~ ~87 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 87
execute if score #zmin mz matches 9999 positioned ~ ~ ~88 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 88
execute positioned ~ ~ ~88 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 88
execute if score #zmin mz matches 9999 positioned ~ ~ ~89 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 89
execute positioned ~ ~ ~89 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 89
execute if score #zmin mz matches 9999 positioned ~ ~ ~90 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 90
execute positioned ~ ~ ~90 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 90
execute if score #zmin mz matches 9999 positioned ~ ~ ~91 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 91
execute positioned ~ ~ ~91 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 91
execute if score #zmin mz matches 9999 positioned ~ ~ ~92 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 92
execute positioned ~ ~ ~92 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 92
execute if score #zmin mz matches 9999 positioned ~ ~ ~93 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 93
execute positioned ~ ~ ~93 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 93
execute if score #zmin mz matches 9999 positioned ~ ~ ~94 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 94
execute positioned ~ ~ ~94 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 94
execute if score #zmin mz matches 9999 positioned ~ ~ ~95 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 95
execute positioned ~ ~ ~95 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 95
execute if score #zmin mz matches 9999 positioned ~ ~ ~96 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 96
execute positioned ~ ~ ~96 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 96
execute if score #zmin mz matches 9999 positioned ~ ~ ~97 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 97
execute positioned ~ ~ ~97 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 97
execute if score #zmin mz matches 9999 positioned ~ ~ ~98 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 98
execute positioned ~ ~ ~98 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 98
execute if score #zmin mz matches 9999 positioned ~ ~ ~99 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 99
execute positioned ~ ~ ~99 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 99
execute if score #zmin mz matches 9999 positioned ~ ~ ~100 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 100
execute positioned ~ ~ ~100 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 100
execute if score #zmin mz matches 9999 positioned ~ ~ ~101 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 101
execute positioned ~ ~ ~101 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 101
execute if score #zmin mz matches 9999 positioned ~ ~ ~102 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 102
execute positioned ~ ~ ~102 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 102
execute if score #zmin mz matches 9999 positioned ~ ~ ~103 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 103
execute positioned ~ ~ ~103 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 103
execute if score #zmin mz matches 9999 positioned ~ ~ ~104 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 104
execute positioned ~ ~ ~104 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 104
execute if score #zmin mz matches 9999 positioned ~ ~ ~105 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 105
execute positioned ~ ~ ~105 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 105
execute if score #zmin mz matches 9999 positioned ~ ~ ~106 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 106
execute positioned ~ ~ ~106 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 106
execute if score #zmin mz matches 9999 positioned ~ ~ ~107 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 107
execute positioned ~ ~ ~107 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 107
execute if score #zmin mz matches 9999 positioned ~ ~ ~108 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 108
execute positioned ~ ~ ~108 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 108
execute if score #zmin mz matches 9999 positioned ~ ~ ~109 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 109
execute positioned ~ ~ ~109 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 109
execute if score #zmin mz matches 9999 positioned ~ ~ ~110 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 110
execute positioned ~ ~ ~110 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 110
execute if score #zmin mz matches 9999 positioned ~ ~ ~111 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 111
execute positioned ~ ~ ~111 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 111
execute if score #zmin mz matches 9999 positioned ~ ~ ~112 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 112
execute positioned ~ ~ ~112 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 112
execute if score #zmin mz matches 9999 positioned ~ ~ ~113 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 113
execute positioned ~ ~ ~113 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 113
execute if score #zmin mz matches 9999 positioned ~ ~ ~114 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 114
execute positioned ~ ~ ~114 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 114
execute if score #zmin mz matches 9999 positioned ~ ~ ~115 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 115
execute positioned ~ ~ ~115 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 115
execute if score #zmin mz matches 9999 positioned ~ ~ ~116 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 116
execute positioned ~ ~ ~116 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 116
execute if score #zmin mz matches 9999 positioned ~ ~ ~117 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 117
execute positioned ~ ~ ~117 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 117
execute if score #zmin mz matches 9999 positioned ~ ~ ~118 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 118
execute positioned ~ ~ ~118 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 118
execute if score #zmin mz matches 9999 positioned ~ ~ ~119 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 119
execute positioned ~ ~ ~119 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 119
execute if score #zmin mz matches 9999 positioned ~ ~ ~120 if predicate mzcheckpoint:propia run scoreboard players set #zmin mz 120
execute positioned ~ ~ ~120 if predicate mzcheckpoint:propia run scoreboard players set #zmax mz 120
execute if score #ymin mz matches 9999 positioned ~ ~-30 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -30
execute positioned ~ ~-30 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -30
execute if score #ymin mz matches 9999 positioned ~ ~-29 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -29
execute positioned ~ ~-29 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -29
execute if score #ymin mz matches 9999 positioned ~ ~-28 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -28
execute positioned ~ ~-28 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -28
execute if score #ymin mz matches 9999 positioned ~ ~-27 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -27
execute positioned ~ ~-27 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -27
execute if score #ymin mz matches 9999 positioned ~ ~-26 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -26
execute positioned ~ ~-26 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -26
execute if score #ymin mz matches 9999 positioned ~ ~-25 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -25
execute positioned ~ ~-25 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -25
execute if score #ymin mz matches 9999 positioned ~ ~-24 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -24
execute positioned ~ ~-24 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -24
execute if score #ymin mz matches 9999 positioned ~ ~-23 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -23
execute positioned ~ ~-23 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -23
execute if score #ymin mz matches 9999 positioned ~ ~-22 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -22
execute positioned ~ ~-22 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -22
execute if score #ymin mz matches 9999 positioned ~ ~-21 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -21
execute positioned ~ ~-21 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -21
execute if score #ymin mz matches 9999 positioned ~ ~-20 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -20
execute positioned ~ ~-20 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -20
execute if score #ymin mz matches 9999 positioned ~ ~-19 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -19
execute positioned ~ ~-19 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -19
execute if score #ymin mz matches 9999 positioned ~ ~-18 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -18
execute positioned ~ ~-18 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -18
execute if score #ymin mz matches 9999 positioned ~ ~-17 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -17
execute positioned ~ ~-17 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -17
execute if score #ymin mz matches 9999 positioned ~ ~-16 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -16
execute positioned ~ ~-16 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -16
execute if score #ymin mz matches 9999 positioned ~ ~-15 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -15
execute positioned ~ ~-15 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -15
execute if score #ymin mz matches 9999 positioned ~ ~-14 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -14
execute positioned ~ ~-14 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -14
execute if score #ymin mz matches 9999 positioned ~ ~-13 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -13
execute positioned ~ ~-13 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -13
execute if score #ymin mz matches 9999 positioned ~ ~-12 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -12
execute positioned ~ ~-12 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -12
execute if score #ymin mz matches 9999 positioned ~ ~-11 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -11
execute positioned ~ ~-11 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -11
execute if score #ymin mz matches 9999 positioned ~ ~-10 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -10
execute positioned ~ ~-10 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -10
execute if score #ymin mz matches 9999 positioned ~ ~-9 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -9
execute positioned ~ ~-9 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -9
execute if score #ymin mz matches 9999 positioned ~ ~-8 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -8
execute positioned ~ ~-8 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -8
execute if score #ymin mz matches 9999 positioned ~ ~-7 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -7
execute positioned ~ ~-7 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -7
execute if score #ymin mz matches 9999 positioned ~ ~-6 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -6
execute positioned ~ ~-6 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -6
execute if score #ymin mz matches 9999 positioned ~ ~-5 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -5
execute positioned ~ ~-5 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -5
execute if score #ymin mz matches 9999 positioned ~ ~-4 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -4
execute positioned ~ ~-4 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -4
execute if score #ymin mz matches 9999 positioned ~ ~-3 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -3
execute positioned ~ ~-3 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -3
execute if score #ymin mz matches 9999 positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -2
execute positioned ~ ~-2 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -2
execute if score #ymin mz matches 9999 positioned ~ ~-1 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz -1
execute positioned ~ ~-1 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz -1
execute if score #ymin mz matches 9999 positioned ~ ~0 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 0
execute positioned ~ ~0 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 0
execute if score #ymin mz matches 9999 positioned ~ ~1 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 1
execute positioned ~ ~1 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 1
execute if score #ymin mz matches 9999 positioned ~ ~2 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 2
execute positioned ~ ~2 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 2
execute if score #ymin mz matches 9999 positioned ~ ~3 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 3
execute positioned ~ ~3 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 3
execute if score #ymin mz matches 9999 positioned ~ ~4 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 4
execute positioned ~ ~4 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 4
execute if score #ymin mz matches 9999 positioned ~ ~5 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 5
execute positioned ~ ~5 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 5
execute if score #ymin mz matches 9999 positioned ~ ~6 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 6
execute positioned ~ ~6 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 6
execute if score #ymin mz matches 9999 positioned ~ ~7 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 7
execute positioned ~ ~7 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 7
execute if score #ymin mz matches 9999 positioned ~ ~8 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 8
execute positioned ~ ~8 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 8
execute if score #ymin mz matches 9999 positioned ~ ~9 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 9
execute positioned ~ ~9 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 9
execute if score #ymin mz matches 9999 positioned ~ ~10 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 10
execute positioned ~ ~10 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 10
execute if score #ymin mz matches 9999 positioned ~ ~11 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 11
execute positioned ~ ~11 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 11
execute if score #ymin mz matches 9999 positioned ~ ~12 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 12
execute positioned ~ ~12 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 12
execute if score #ymin mz matches 9999 positioned ~ ~13 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 13
execute positioned ~ ~13 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 13
execute if score #ymin mz matches 9999 positioned ~ ~14 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 14
execute positioned ~ ~14 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 14
execute if score #ymin mz matches 9999 positioned ~ ~15 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 15
execute positioned ~ ~15 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 15
execute if score #ymin mz matches 9999 positioned ~ ~16 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 16
execute positioned ~ ~16 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 16
execute if score #ymin mz matches 9999 positioned ~ ~17 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 17
execute positioned ~ ~17 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 17
execute if score #ymin mz matches 9999 positioned ~ ~18 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 18
execute positioned ~ ~18 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 18
execute if score #ymin mz matches 9999 positioned ~ ~19 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 19
execute positioned ~ ~19 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 19
execute if score #ymin mz matches 9999 positioned ~ ~20 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 20
execute positioned ~ ~20 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 20
execute if score #ymin mz matches 9999 positioned ~ ~21 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 21
execute positioned ~ ~21 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 21
execute if score #ymin mz matches 9999 positioned ~ ~22 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 22
execute positioned ~ ~22 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 22
execute if score #ymin mz matches 9999 positioned ~ ~23 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 23
execute positioned ~ ~23 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 23
execute if score #ymin mz matches 9999 positioned ~ ~24 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 24
execute positioned ~ ~24 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 24
execute if score #ymin mz matches 9999 positioned ~ ~25 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 25
execute positioned ~ ~25 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 25
execute if score #ymin mz matches 9999 positioned ~ ~26 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 26
execute positioned ~ ~26 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 26
execute if score #ymin mz matches 9999 positioned ~ ~27 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 27
execute positioned ~ ~27 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 27
execute if score #ymin mz matches 9999 positioned ~ ~28 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 28
execute positioned ~ ~28 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 28
execute if score #ymin mz matches 9999 positioned ~ ~29 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 29
execute positioned ~ ~29 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 29
execute if score #ymin mz matches 9999 positioned ~ ~30 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 30
execute positioned ~ ~30 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 30
execute if score #ymin mz matches 9999 positioned ~ ~31 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 31
execute positioned ~ ~31 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 31
execute if score #ymin mz matches 9999 positioned ~ ~32 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 32
execute positioned ~ ~32 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 32
execute if score #ymin mz matches 9999 positioned ~ ~33 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 33
execute positioned ~ ~33 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 33
execute if score #ymin mz matches 9999 positioned ~ ~34 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 34
execute positioned ~ ~34 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 34
execute if score #ymin mz matches 9999 positioned ~ ~35 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 35
execute positioned ~ ~35 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 35
execute if score #ymin mz matches 9999 positioned ~ ~36 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 36
execute positioned ~ ~36 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 36
execute if score #ymin mz matches 9999 positioned ~ ~37 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 37
execute positioned ~ ~37 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 37
execute if score #ymin mz matches 9999 positioned ~ ~38 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 38
execute positioned ~ ~38 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 38
execute if score #ymin mz matches 9999 positioned ~ ~39 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 39
execute positioned ~ ~39 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 39
execute if score #ymin mz matches 9999 positioned ~ ~40 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymin mz 40
execute positioned ~ ~40 ~ if predicate mzcheckpoint:propia run scoreboard players set #ymax mz 40
scoreboard players operation #xmin mz += #px mz
scoreboard players operation #xmax mz += #px mz
scoreboard players operation #ymin mz += #py mz
scoreboard players operation #ymax mz += #py mz
scoreboard players operation #zmin mz += #pz mz
scoreboard players operation #zmax mz += #pz mz
scoreboard players operation #wx mz = #xmax mz
scoreboard players operation #wx mz -= #xmin mz
scoreboard players add #wx mz 1
scoreboard players operation #wz mz = #zmax mz
scoreboard players operation #wz mz -= #zmin mz
scoreboard players add #wz mz 1
scoreboard players operation #wy mz = #ymax mz
scoreboard players operation #wy mz -= #ymin mz
scoreboard players add #wy mz 1
scoreboard players operation #mx mz = #xmin mz
scoreboard players operation #mx mz += #xmax mz
scoreboard players operation #mx mz /= #2 mz
scoreboard players operation #mz2 mz = #zmin mz
scoreboard players operation #mz2 mz += #zmax mz
scoreboard players operation #mz2 mz /= #2 mz
scoreboard players operation #e1 mz = #xmin mz
scoreboard players operation #e1 mz -= #ax mz
scoreboard players add #e1 mz 24
scoreboard players operation #e2 mz = #xmax mz
scoreboard players operation #e2 mz -= #ax mz
scoreboard players remove #e2 mz 23
scoreboard players operation #e3 mz = #zmin mz
scoreboard players operation #e3 mz -= #az mz
scoreboard players add #e3 mz 24
scoreboard players operation #e4 mz = #zmax mz
scoreboard players operation #e4 mz -= #az mz
scoreboard players remove #e4 mz 23
scoreboard players operation #o1 mz = #xmin mz
scoreboard players operation #o1 mz -= #X0 mz
scoreboard players operation #o2 mz = #xmax mz
scoreboard players operation #o2 mz -= #X0 mz
scoreboard players operation #o3 mz = #zmin mz
scoreboard players operation #o3 mz -= #Z0 mz
scoreboard players operation #o4 mz = #zmax mz
scoreboard players operation #o4 mz -= #Z0 mz
scoreboard players operation #yd mz = #ymin mz
scoreboard players operation #yd mz -= #c mz
scoreboard players operation #yd mz -= #H mz
scoreboard players add #yd mz 5
execute if score #dentro mz matches 0 run tellraw @s [{"text":"[huella] ERROR: el predicado structures NO te detecta en tu posicion. Ponte de pie SOBRE la losa, dentro de la pieza (y entre suelo y techo), y repite. Los numeros de abajo no son fiables.","color":"red"}]
tellraw @s [{"text":"[huella] referencia","color":"white"}]
tellraw @s [{"text":"  jugador x,y,z=","color":"gray"},{"score":{"name":"#px","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#py","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#pz","objective":"mz"}},{"text":" | esquina del chunk X0,Z0=","color":"gray"},{"score":{"name":"#X0","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#Z0","objective":"mz"}},{"text":" | ancla evaluada (centro) =","color":"gray"},{"score":{"name":"#ax","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#az","objective":"mz"}}]
tellraw @s [{"text":"  altura de referencia de la ultima evaluacion: centro y=","color":"gray"},{"score":{"name":"#c","objective":"mz"}},{"text":" H=","color":"gray"},{"score":{"name":"#H","objective":"mz"}},{"text":" (0 si no hubo evaluacion; pie del mismo chunk)","color":"gray"}]
tellraw @s [{"text":"[huella] huella EVALUADA (hipotesis centrada)","color":"white"}]
tellraw @s [{"text":"  x ","color":"gray"},{"score":{"name":"#fx0","objective":"mz"}},{"text":"..","color":"gray"},{"score":{"name":"#fx1","objective":"mz"}},{"text":" z ","color":"gray"},{"score":{"name":"#fz0","objective":"mz"}},{"text":"..","color":"gray"},{"score":{"name":"#fz1","objective":"mz"}},{"text":" | dimensiones esperadas 48 x 13 x 48 (x,y,z)","color":"gray"}]
tellraw @s [{"text":"[huella] huella MEDIDA (predicado structures, escaneo +-120 en x,z y -30..+40 en y)","color":"white"}]
tellraw @s [{"text":"  x ","color":"gray"},{"score":{"name":"#xmin","objective":"mz"}},{"text":"..","color":"gray"},{"score":{"name":"#xmax","objective":"mz"}},{"text":" (ancho ","color":"gray"},{"score":{"name":"#wx","objective":"mz"}},{"text":") | z ","color":"gray"},{"score":{"name":"#zmin","objective":"mz"}},{"text":"..","color":"gray"},{"score":{"name":"#zmax","objective":"mz"}},{"text":" (ancho ","color":"gray"},{"score":{"name":"#wz","objective":"mz"}},{"text":") | y ","color":"gray"},{"score":{"name":"#ymin","objective":"mz"}},{"text":"..","color":"gray"},{"score":{"name":"#ymax","objective":"mz"}},{"text":" (alto ","color":"gray"},{"score":{"name":"#wy","objective":"mz"}},{"text":")","color":"gray"}]
tellraw @s [{"text":"  centro medido x,z=","color":"gray"},{"score":{"name":"#mx","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#mz2","objective":"mz"}},{"text":" | centro evaluado (ancla) x,z=","color":"gray"},{"score":{"name":"#ax","objective":"mz"}},{"text":",","color":"gray"},{"score":{"name":"#az","objective":"mz"}}]
tellraw @s [{"text":"  medido relativo a la esquina del chunk: x ","color":"gray"},{"score":{"name":"#o1","objective":"mz"}},{"text":"..","color":"gray"},{"score":{"name":"#o2","objective":"mz"}},{"text":" z ","color":"gray"},{"score":{"name":"#o3","objective":"mz"}},{"text":"..","color":"gray"},{"score":{"name":"#o4","objective":"mz"}},{"text":"  (centrado esperaria -16..31; esquina sin rotar 0..47; esquina rotada -47..0 en algun eje)","color":"gray"}]
tellraw @s [{"text":"  error medido-evaluado: xmin ","color":"gray"},{"score":{"name":"#e1","objective":"mz"}},{"text":" xmax ","color":"gray"},{"score":{"name":"#e2","objective":"mz"}},{"text":" zmin ","color":"gray"},{"score":{"name":"#e3","objective":"mz"}},{"text":" zmax ","color":"gray"},{"score":{"name":"#e4","objective":"mz"}},{"text":" | desvio y informativo = ymin-(c+H-5), depende de la altura base del generador en el centro REAL de la pieza: ","color":"gray"},{"score":{"name":"#yd","objective":"mz"}}]
execute if score #e1 mz matches 0 if score #e2 mz matches 0 if score #e3 mz matches 0 if score #e4 mz matches 0 run tellraw @s [{"text":"  [ok] la pieza colocada COINCIDE con la huella evaluada (en ESTA colocacion)","color":"green"}]
execute unless score #e1 mz matches 0 run tellraw @s [{"text":"  [FALLA] huella desalineada: la pieza NO ocupa la zona evaluada (ver error arriba)","color":"red"}]
execute unless score #e2 mz matches 0 run tellraw @s [{"text":"  [FALLA] huella desalineada en el borde maximo X","color":"red"}]
execute unless score #e3 mz matches 0 run tellraw @s [{"text":"  [FALLA] huella desalineada en el borde minimo Z","color":"red"}]
execute unless score #e4 mz matches 0 run tellraw @s [{"text":"  [FALLA] huella desalineada en el borde maximo Z","color":"red"}]
execute if score #wx mz matches 48 if score #wy mz matches 13 if score #wz mz matches 48 run tellraw @s [{"text":"  [ok] dimensiones 48x13x48","color":"green"}]
execute unless score #wx mz matches 48 run tellraw @s [{"text":"  [FALLA] ancho X distinto de 48 (el escaneo llega a +-120; o no estabas dentro)","color":"red"}]
execute unless score #wz mz matches 48 run tellraw @s [{"text":"  [FALLA] ancho Z distinto de 48","color":"red"}]
execute unless score #wy mz matches 13 run tellraw @s [{"text":"  [FALLA] alto distinto de 13","color":"red"}]
tellraw @s [{"text":"  puntos de control (25 dentro / 12 fuera, alrededor del ancla): dentro=","color":"gray"},{"score":{"name":"#in","objective":"mz"}},{"text":" fuera=","color":"gray"},{"score":{"name":"#out","objective":"mz"}},{"text":" (esperado 25 y 0 solo si la hipotesis centrada es cierta)","color":"gray"}]
