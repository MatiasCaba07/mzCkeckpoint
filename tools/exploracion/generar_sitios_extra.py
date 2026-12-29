# ======= mejoras de arquitectura a los sitios 1-3 =======
def W(block): return block
# --- Refugio de los Cartógrafos: salas irregulares, pilares, estanterías, túnel sin cartografiar
r1["rooms"][0]["extra"]=[[-3,0,1,-1,2,4]]                      # armería lateral del cuartel
r1["rooms"][2]["extra"]=[[14,0,-3,20,2,-1]]                    # nicho de los mapas (norte)
r1["rooms"][3]["extra"]=[[12,0,19,15,3,21]]                    # ala sur del dormitorio
r1["rooms"][5]["extra"]=[[43,-6,9,45,-4,16]]                   # túnel que no figura en los planos
r1["features"]=[
 {"op":"fill","box":[15,0,5,15,3,5],"block":"minecraft:stone_bricks"},{"op":"fill","box":[19,0,5,19,3,5],"block":"minecraft:stone_bricks"},
 {"op":"fill","box":[27,0,0,29,2,0],"block":"minecraft:bookshelf"},{"op":"fill","box":[31,0,0,33,2,0],"block":"minecraft:bookshelf"},
 {"op":"carve","box":[28,1,0,28,1,0],"block":""},{"op":"fill","box":[30,0,0,30,2,0],"block":"minecraft:air"},
 {"op":"fill","box":[32,0,6,34,0,8],"block":"minecraft:gravel"},{"op":"fill","box":[33,1,7,34,1,8],"block":"minecraft:cracked_stone_bricks"},
 {"op":"fill","box":[43,-6,14,45,-5,16],"block":"minecraft:gravel"}]
r1["clues"].append({"id":"marcas_tunel","pos":[44,-6,13],"block":"minecraft:cobweb","kind":"object","room":"refugio_bajo","title":"Marcas en la roca","text":["Rasguños largos y paralelos, a la altura de un hombre, que terminan en el derrumbe del fondo. No son recientes.","Quien cavó este túnel lo hizo con herramientas del gremio. Quien lo recorrió después, no."],"encyclopedia":""})
r1["secrets"][1]["requires"].append("clue:marcas_tunel"); r1["secrets"][1]["at_least"]=2
r1["clues"][0]["encyclopedia"]="history/gremio_cartografos"
r1["events"].append({"id":"se_abre_sola","room":"","when":"secret:ruta_oculta","cooldown_s":0,"requires":[],"effects":[{"type":"actionbar","text":"Algo se desplaza lejos, entre las paredes."},{"type":"sound","id":"minecraft:block.piston.extend","volume":0.5,"pitch":0.5}]})
r1["events"].append({"id":"el_puesto_te_conoce","room":"mapas","when":"enter","cooldown_s":900,"requires":["deaths>=2"],"effects":[{"type":"whisper","text":"Los marcadores de la mesa están donde los dejaste... o donde recuerdas haberlos dejado."}]})

# --- Casa de postas: techo caído, vigas, pasaje de servicio
r2["rooms"][0]["extra"]=[[13,0,6,13,2,8]]                      # recodo de la barra
r2["rooms"][2]["extra"]=[[13,0,15,13,2,17]]                    # puerta ancha del establo al patio
r2["rooms"][4]["extra"]=[[39,-6,2,41,-4,6]]                    # nicho de la bodega
r2["features"]=[
 {"op":"fill","box":[3,3,3,9,3,3],"block":"minecraft:dark_oak_planks"},{"op":"fill","box":[3,0,3,3,2,3],"block":"minecraft:oak_log"},{"op":"fill","box":[9,0,3,9,2,3],"block":"minecraft:oak_log"},
 {"op":"fill","box":[1,0,1,2,0,2],"block":"minecraft:spruce_slab"},
 {"op":"fill","box":[8,0,15,11,2,19],"block":"minecraft:gravel"},{"op":"fill","box":[8,0,15,9,1,16],"block":"minecraft:oak_planks"},
 {"op":"fill","box":[29,-6,6,31,-6,7],"block":"minecraft:oak_planks"}]
r2["clues"][0]["encyclopedia"]="history/maestros_de_postas"
r2["events"].append({"id":"cerrado_desde_dentro","room":"establo","when":"enter","cooldown_s":900,"requires":["clue:registro_correos"],"effects":[{"type":"whisper","text":"La barra de la puerta trasera está puesta desde dentro. Quien la puso no salió por ahí."}]})

# --- Taller del herbolario: invernadero de dos alturas, balcón, estanque
r3["rooms"][1]["extra"]=[[10,0,11,13,2,13]]                    # antecámara hacia el laboratorio
r3["rooms"][4]["extra"]=[[35,0,16,37,3,20]]                    # claro de la enredadera
r3["features"]=[
 {"op":"fill","box":[10,3,6,24,3,7],"block":"minecraft:spruce_planks"},               # balcón elevado del invernadero
 {"op":"fill","box":[11,0,6,11,2,6],"block":"minecraft:oak_log"},{"op":"fill","box":[23,0,6,23,2,6],"block":"minecraft:oak_log"},
 {"op":"fill","box":[16,-1,4,20,-1,8],"block":"minecraft:water"},                      # estanque
 {"op":"fill","box":[15,0,3,21,0,3],"block":"minecraft:moss_block"},{"op":"fill","box":[15,0,9,21,0,9],"block":"minecraft:moss_block"},
 {"op":"fill","box":[26,0,15,33,0,21],"block":"minecraft:moss_block"}]
r3["props"]+= [{"pos":[10,0,6],"block":"minecraft:ladder@east"},{"pos":[10,1,6],"block":"minecraft:ladder@east"},{"pos":[10,2,6],"block":"minecraft:ladder@east"},{"pos":[10,3,6],"block":"minecraft:ladder@east"}]
r3["clues"][1]["encyclopedia"]="history/enredadera_de_mana"
r3["events"].append({"id":"las_hojas_te_siguen","room":"laboratorio","when":"enter","cooldown_s":600,"requires":["clue:cuaderno_siembra"],"effects":[{"type":"actionbar","text":"Una hoja se desliza por el suelo detrás de ti."}]})

r1["creatures"]=[{"id":"habitante_tunel","entity":"black_winged_rat","pos":[44,-6,12],"room":"refugio_bajo","reason":"Ocupa el túnel sin cartografiar que usan las manadas al migrar; las marcas de la pared son suyas y evita la luz de las linternas."}]
r2["creatures"]=[{"id":"animal_asilvestrado","entity":"wagpig","pos":[6,0,15],"room":"establo","reason":"Un animal de granja que quedó encerrado cuando cerraron la puerta trasera y se asilvestró en el establo vacío."}]
# ======= 4. Capilla del Manantial Olvidado (santuario hermoso, sin combate) =======
steps4=[{"a":"biblioteca","b":"manantial","step":True,"box":[19,-k,23+k,21,-k+2,23+k]} for k in range(7)]
r4={"id":"capilla_manantial","name":"Capilla del Manantial Olvidado","origin":"original",
"story":{"who":"Peregrinos de una aldea de las tierras altas, hace unos trescientos años, sobre un manantial al que llamaban 'el que presta'.",
"purpose":"Honrar y regular el manantial: un sello de piedra y ofrendas estacionales mantenían el caudal estable para los cultivos.",
"lived":"Un sacerdote custodio, Maren Teodel, y las familias de la aldea que traían las ofrendas.",
"happened":"Las ofrendas cesaron. El manantial se secó y luego volvió sin que nadie lo pidiera. La aldea se fue sin decidir de quién era la culpa; el sacerdote selló el nivel inferior.",
"why":"El sello no es una prisión sino un acuerdo con el agua. Entender las ofrendas explica por qué la aldea se fue y qué sigue esperando abajo."},
"palette":{"wall":"minecraft:smooth_sandstone","floor":"minecraft:polished_diorite","ceiling":"minecraft:cut_sandstone"},
"rooms":[
 {"id":"vestibulo","name":"Vestíbulo de peregrinos","floor":0,"box":[0,0,4,6,3,8]},
 {"id":"nave","name":"Nave del manantial","floor":0,"box":[8,0,0,26,9,12],"extra":[[27,0,3,31,6,9]]},
 {"id":"sacristia","name":"Sacristía","floor":0,"box":[8,0,16,16,3,22]},
 {"id":"biblioteca","name":"Biblioteca votiva","floor":0,"box":[18,0,16,26,4,22]},
 {"id":"manantial","name":"Cámara del manantial","floor":-1,"box":[14,-7,30,26,-4,38]}],
"links":[
 {"a":"vestibulo","b":"nave","box":[7,0,5,7,2,7]},
 {"a":"nave","b":"sacristia","box":[11,0,13,13,2,15]},
 {"a":"sacristia","b":"biblioteca","box":[17,0,18,17,2,20]},
 {"a":"biblioteca","b":"manantial","box":[19,0,22,21,2,22]}]+steps4,
"doors":[
 {"id":"puerta_votiva","box":[17,0,18,17,2,20],"block":"minecraft:iron_bars","requires":[],"hint":"La reja votiva está trabada. Tres cuencos en la nave parecen formar parte del cierre.","secret":False},
 {"id":"reja_manantial","box":[19,0,22,21,2,22],"block":"minecraft:iron_bars","requires":["secret:sello_acuerdo"],"hint":"Un sello de piedra tallada cierra el descenso. Ninguna ofrenda lo abre: hay que entender qué sella.","secret":True}],
"props":[
 {"pos":[17,9,6],"block":"minecraft:lantern@hanging"},{"pos":[22,9,6],"block":"minecraft:lantern@hanging"},{"pos":[12,9,6],"block":"minecraft:lantern@hanging"},
 {"pos":[29,0,6],"block":"minecraft:lectern@west"},{"pos":[3,3,6],"block":"minecraft:lantern@hanging"},{"pos":[12,3,19],"block":"minecraft:lantern@hanging"},{"pos":[22,4,19],"block":"minecraft:lantern@hanging"},
 {"pos":[16,-4,34],"block":"minecraft:soul_lantern@hanging"},{"pos":[24,-4,34],"block":"minecraft:soul_lantern@hanging"},
 {"pos":[10,0,2],"block":"minecraft:cauldron"},{"pos":[10,0,6],"block":"minecraft:cauldron"},{"pos":[10,0,10],"block":"minecraft:cauldron"}],
"features":[
 {"op":"fill","box":[12,0,2,12,8,2],"block":"minecraft:cut_sandstone"},{"op":"fill","box":[12,0,10,12,8,10],"block":"minecraft:cut_sandstone"},
 {"op":"fill","box":[22,0,2,22,8,2],"block":"minecraft:cut_sandstone"},{"op":"fill","box":[22,0,10,22,8,10],"block":"minecraft:cut_sandstone"},
 {"op":"fill","box":[12,8,2,22,8,2],"block":"minecraft:cut_sandstone_slab"},{"op":"fill","box":[12,8,10,22,8,10],"block":"minecraft:cut_sandstone_slab"},
 {"op":"fill","box":[14,-1,5,20,-1,7],"block":"minecraft:water"},
 {"op":"fill","box":[27,0,3,31,0,3],"block":"minecraft:chiseled_sandstone"},{"op":"fill","box":[29,0,5,29,0,7],"block":"minecraft:chiseled_sandstone"},
 {"op":"carve","box":[17,9,5,17,9,7],"block":""},
 {"op":"fill","box":[16,-8,32,24,-8,36],"block":"minecraft:water"},
 {"op":"fill","box":[18,-7,33,22,-7,35],"block":"minecraft:amethyst_block"},{"op":"fill","box":[19,-6,34,21,-6,34],"block":"minecraft:amethyst_cluster"}],
"clues":[
 {"id":"liturgia","pos":[29,0,6],"block":"","kind":"document","room":"nave","title":"Libro de liturgia","text":["Las ofrendas siguen el curso del agua: 'Primero el invierno, que guarda. Luego la primavera, que suelta. Al final el verano, que seca y pide'.","Una nota al margen, de otra mano: 'El orden no es de respeto, es de caudal'."],"encyclopedia":""},
 {"id":"carta_aldeana","pos":[1,0,5],"block":"minecraft:lectern@east","kind":"document","room":"vestibulo","title":"Carta de una aldeana","text":["'Padre Maren: dejamos de traer las ofrendas porque cada vez que la hacíamos el manantial bajaba. Usted insiste en que el sello lo cuida. Yo creo que el sello lo ahoga.'","'Mi marido dice que la capilla nos protege. Yo digo que la capilla nos cobra.'"],"encyclopedia":""},
 {"id":"diario_sacerdote","pos":[9,0,17],"block":"minecraft:lectern@east","kind":"document","room":"sacristia","title":"Diario del padre Maren Teodel","text":["'El sello no encierra nada. Regula. Quitarlo sería peor que cualquier descuido de la aldea. Pero nadie me escucha cuando digo que las ofrendas deben ser exactas.'","'Si el nivel baja, dejo la reja cerrada. Si sube, también. El agua decide; yo solo mido.'"],"encyclopedia":""},
 {"id":"registro_ofrendas","pos":[19,0,17],"block":"minecraft:lectern@east","kind":"document","room":"biblioteca","title":"Registro de ofrendas","text":["Tres columnas: invierno, primavera, verano. Las últimas catorce temporadas están marcadas con una cruz: 'ofrenda fuera de orden'. La cruz se repite en todas.","Debajo de la última, escrito con prisa: 'Ya no importa el orden: lo hicimos mal tantas veces que el agua dejó de esperar'."],"encyclopedia":""},
 {"id":"estantes_vacios","pos":[24,0,21],"block":"minecraft:chiseled_bookshelf","kind":"object","room":"biblioteca","title":"Estantes vaciados","text":["Faltan tomos en tres estantes. En los huecos, polvo sin marcar: los retiraron hace muchos años, no cuando huyeron.","Alguien dejó un solo volumen del lado equivocado, con un marcapáginas de tela azul."],"encyclopedia":""},
 {"id":"cuenco_de_monedas","pos":[16,-7,31],"block":"minecraft:decorated_pot","kind":"object","room":"manantial","title":"Cuenco de monedas","text":["Monedas de tres épocas distintas en el fondo de un cuenco seco. La más reciente tiene una fecha anterior a la fuga de la aldea.","Alguien siguió ofreciendo después de que todos se fueron."],"encyclopedia":""}],
"switches":[
 {"id":"cuenco_primavera","pos":[10,0,2],"block":"","requires":[],"opens":"","hidden":False,"hint":""},
 {"id":"cuenco_verano","pos":[10,0,6],"block":"","requires":[],"opens":"","hidden":False,"hint":""},
 {"id":"cuenco_invierno","pos":[10,0,10],"block":"","requires":[],"opens":"","hidden":False,"hint":""}],
"plates":[],
"sequences":[{"id":"orden_ofrendas","order":["cuenco_invierno","cuenco_primavera","cuenco_verano"],"opens":"puerta_votiva","hint":"Los cuencos se vacían con un sonido de agua que se retira. El orden no es el correcto."}],
"secrets":[
 {"id":"sello_acuerdo","requires":["clue:diario_sacerdote","clue:carta_aldeana","clue:registro_ofrendas"],"at_least":3,"text":["El sello no encierra nada: regula el caudal a cambio de ofrendas exactas. La aldea dejó de ofrendar en orden, el manantial dejó de ser estable, y cada bando culpó al otro. Nadie mintió; todos tenían parte de razón."],"encyclopedia":"history/capilla_manantial","opens":"reja_manantial"},
 {"id":"visitantes_tardios","requires":["clue:cuenco_de_monedas","clue:estantes_vacios","clue:liturgia"],"at_least":2,"text":["Alguien siguió ofreciendo en secreto después de la fuga y retiró libros de la biblioteca antes de que el polvo se asentara. Quien fuera, sabía lo que esto era."],"encyclopedia":"","opens":""}],
"events":[
 {"id":"campana_lejana","room":"nave","when":"enter","cooldown_s":300,"requires":[],"effects":[{"type":"sound","id":"minecraft:block.bell.resonate","volume":0.5,"pitch":0.5},{"type":"particles","id":"minecraft:end_rod","count":10}]},
 {"id":"agua_quieta","room":"manantial","when":"enter","cooldown_s":600,"requires":[],"effects":[{"type":"sound","id":"minecraft:block.water.ambient","volume":0.7,"pitch":0.5},{"type":"whisper","text":"El agua no hace ruido. Es lo más extraño del lugar."}]},
 {"id":"agua_reconoce","room":"manantial","when":"enter","cooldown_s":900,"requires":["deaths>=1"],"effects":[{"type":"whisper","text":"La superficie se aquieta cuando te acercas, como si esperara algo que todavía no has dicho."}]},
 {"id":"reja_cede","room":"","when":"secret:sello_acuerdo","cooldown_s":0,"requires":[],"effects":[{"type":"cinematic","id":"reja_manantial","ticks":80},{"type":"sound","id":"minecraft:block.amethyst_block.resonate","volume":0.7,"pitch":0.5}]}],
"rewards":[
 {"on":"secret:sello_acuerdo","encyclopedia":"history/capilla_manantial","item":{"id":"minecraft:bowl","count":1,"name":"Cuenco de las ofrendas","lore":["Tallado en piedra del manantial.","Quien ofrece en orden, no pierde."]},"text":["Bajo el sello encuentras un cuenco igual a los de la nave. Parece esperar tu ofrenda."]}]}
S["capilla_manantial"]=r4

# ======= 5. Mansión de la Casa Alder (mansión abandonada) =======
r5={"id":"mansion_alder","name":"Mansión de la Casa Alder","origin":"original",
"story":{"who":"La Casa Alder, una familia noble menor de provincia, la levantó hace tres generaciones con piedra de cantera local.",
"purpose":"Residencia de la casa y sede de sus recepciones; sus salones debían mostrar una prosperidad que la casa ya no tenía.",
"lived":"El señor Hector Alder, su hijo Edric, el servicio de cocina y una dama de compañía que figura solo con su inicial.",
"happened":"Una noche se preparó una cena de compromiso con doce lugares. Nadie la sirvió: el servicio salió por la puerta trasera y el señor se encerró en su estudio. A la mañana, la mansión estaba vacía.",
"why":"Cada habitación conserva su versión de esa noche. Ninguna coincide, y la que falta es la del estudio."},
"palette":{"wall":"minecraft:stone_bricks","floor":"minecraft:dark_oak_planks","ceiling":"minecraft:dark_oak_planks"},
"rooms":[
 {"id":"recibidor","name":"Recibidor","floor":0,"box":[0,0,0,8,4,6]},
 {"id":"dormitorio","name":"Dormitorio del heredero","floor":0,"box":[0,0,10,8,3,18]},
 {"id":"comedor","name":"Comedor","floor":0,"box":[10,0,0,22,4,10]},
 {"id":"salon","name":"Salón","floor":0,"box":[10,0,14,20,6,22],"extra":[[21,0,17,22,3,19]]},
 {"id":"cocina","name":"Cocina","floor":0,"box":[24,0,0,32,3,8]},
 {"id":"estudio","name":"Estudio del señor","floor":0,"box":[24,0,14,32,4,22]}],
"links":[
 {"a":"recibidor","b":"dormitorio","box":[3,0,7,5,2,9]},
 {"a":"recibidor","b":"comedor","box":[9,0,2,9,2,4]},
 {"a":"comedor","b":"cocina","box":[23,0,3,23,2,5]},
 {"a":"comedor","b":"salon","box":[14,0,11,16,2,13]},
 {"a":"salon","b":"estudio","box":[21,0,15,23,2,16]},
 {"a":"cocina","b":"estudio","box":[28,0,9,30,2,13]}],
"doors":[
 {"id":"puerta_estudio","box":[21,0,15,23,2,16],"block":"minecraft:dark_oak_planks","requires":[],"hint":"Está atrancada desde adentro. Se oye el crujido de una barra de madera al empujar.","secret":False},
 {"id":"pasaje_servicio","box":[28,0,10,30,2,12],"block":"minecraft:stone_bricks","requires":[],"hint":"","secret":True}],
"props":[
 {"pos":[3,4,3],"block":"minecraft:lantern@hanging"},{"pos":[16,4,5],"block":"minecraft:lantern@hanging"},{"pos":[15,6,18],"block":"minecraft:lantern@hanging"},{"pos":[28,3,4],"block":"minecraft:lantern@hanging"},{"pos":[28,4,18],"block":"minecraft:lantern@hanging"},
 {"pos":[4,0,12],"block":"minecraft:red_carpet"},{"pos":[14,1,5],"block":"minecraft:white_candle"},{"pos":[18,1,5],"block":"minecraft:white_candle"},{"pos":[16,1,6],"block":"minecraft:white_candle"},
 {"pos":[25,0,3],"block":"minecraft:furnace@east"},{"pos":[31,0,1],"block":"minecraft:barrel"},{"pos":[30,0,7],"block":"minecraft:bell"},
 {"pos":[11,0,15],"block":"minecraft:dark_oak_stairs@east"},{"pos":[12,1,15],"block":"minecraft:dark_oak_stairs@east"},{"pos":[13,2,15],"block":"minecraft:dark_oak_stairs@east"}],
"features":[
 {"op":"fill","box":[12,0,1,20,0,1],"block":"minecraft:dark_oak_slab"},{"op":"fill","box":[12,0,9,20,0,9],"block":"minecraft:dark_oak_slab"},   # filas de sillas
 {"op":"fill","box":[13,0,4,19,0,6],"block":"minecraft:dark_oak_planks"},                                                                        # la mesa
 {"op":"fill","box":[12,2,1,12,3,1],"block":"minecraft:stone_bricks"},{"op":"fill","box":[20,2,1,20,3,1],"block":"minecraft:stone_bricks"},
 {"op":"fill","box":[12,0,15,12,0,15],"block":"minecraft:dark_oak_planks"},{"op":"fill","box":[13,0,15,13,1,15],"block":"minecraft:dark_oak_planks"},   # relleno bajo la escalera
 {"op":"fill","box":[14,3,15,19,3,16],"block":"minecraft:dark_oak_planks"},                                                                    # galería elevada
 {"op":"fill","box":[14,4,16,19,4,16],"block":"minecraft:dark_oak_fence"},
 {"op":"fill","box":[10,0,21,12,1,22],"block":"minecraft:cobweb"},                                                                              # ala cerrada del salón
 {"op":"fill","box":[27,0,15,27,3,21],"block":"minecraft:bookshelf"},
 {"op":"fill","box":[26,0,17,26,0,18],"block":"minecraft:dark_oak_slab"},                                                                      # escritorio
 {"op":"carve","box":[4,3,12,4,3,12],"block":""}],
"clues":[
 {"id":"libro_visitas","pos":[1,0,1],"block":"minecraft:lectern@east","kind":"document","room":"recibidor","title":"Libro de visitas","text":["Doce renglones para la noche de la cena. Once firmas legibles. La duodécima fue tachada con tinta tan densa que traspasó el papel.","Debajo, a lápiz: 'No se recibe a nadie más'."],"encyclopedia":""},
 {"id":"invitacion","pos":[10,0,19],"block":"minecraft:lectern@south","kind":"document","room":"salon","title":"Invitación de compromiso","text":["'La casa Alder tiene el honor de convidar a la cena de compromiso de su heredero, la noche del cierre de la cosecha. Se ruega puntualidad: la casa recibirá a un visitante de la oficina del registro.'"],"encyclopedia":""},
 {"id":"mesa_servida","pos":[16,1,5],"block":"minecraft:cake","kind":"object","room":"comedor","title":"Mesa servida","text":["Doce puestos, once platos usados solo por el polvo. El duodécimo puesto tiene la silla caída y el plato apilado en la cocina.","Las velas se consumieron hasta la base: ardieron toda la noche, aunque nadie comió."],"encyclopedia":""},
 {"id":"cuaderno_cocinera","pos":[31,0,6],"block":"minecraft:lectern@west","kind":"document","room":"cocina","title":"Cuaderno de la cocinera","text":["'El señor mandó servir aunque nadie vino. Que las velas ardan, dijo, que se vea desde el camino. Nos fuimos antes del amanecer: la casa no es lugar para quedarse a ver qué pasa.'","'Cuenten lo que quieran. Yo digo que la casa estaba maldita desde esa noche. El señor no salía.'"],"encyclopedia":""},
 {"id":"diario_heredero","pos":[1,0,11],"block":"minecraft:lectern@east","kind":"document","room":"dormitorio","title":"Diario de Edric Alder","text":["'Padre dice que la cena salvará el apellido. Yo digo que nadie se casa para salvar un apellido, y me niego. Hoy se enteró de que le mentí: escribí al registro por mi cuenta.'","'No sé qué contestó. No me dejó salir de la habitación hasta la mañana, y para entonces la casa estaba vacía.'"],"encyclopedia":""},
 {"id":"carta_unica","pos":[25,0,17],"block":"minecraft:lectern@east","kind":"document","room":"estudio","title":"La única carta que queda","text":["Aviso de la oficina del registro: 'Por deuda acumulada, la Casa Alder pierde el título menor a partir del cierre de la cosecha. El visitante no acudirá a la cena.'","Todas las demás cartas fueron retiradas del escritorio. Esta quedó sobre el secante, doblada en cuatro, con los dobleces gastados de tanto abrirla."],"encyclopedia":""},
 {"id":"campana_servicio","pos":[30,0,7],"block":"","kind":"object","room":"cocina","title":"Campana de servicio","text":["Una campana de bronce con un cordón raído. En la pared, una lista de los toques: 'dos, para el comedor; tres, para el estudio; uno solo, para pedir silencio'."],"encyclopedia":""}],
"switches":[{"id":"cordon_estudio","pos":[31,0,7],"block":"minecraft:tripwire_hook@west","requires":["clue:campana_servicio"],"opens":"pasaje_servicio","hidden":True,"hint":"Un cordón cuelga detrás de la campana, pero no sabes en qué orden se tira."}],
"plates":[],
"sequences":[],
"secrets":[
 {"id":"sin_tragedia","requires":["clue:invitacion","clue:diario_heredero","clue:cuaderno_cocinera","clue:carta_unica"],"at_least":4,"text":["No hubo tragedia ni maldición: la casa perdió el título la misma noche de la cena, el señor sirvió una mesa para nadie y los demás huyeron de una casa que ya no era suya. Los testimonios se contradicen porque cada uno vio solo una parte."],"encyclopedia":"history/mansion_alder","opens":"puerta_estudio"},
 {"id":"duodecimo_invitado","requires":["clue:libro_visitas","clue:mesa_servida","clue:invitacion"],"at_least":2,"text":["El duodécimo puesto era para el visitante del registro. Que su nombre se tachara del libro dice que el señor sabía que no vendría y no quiso que nadie lo leyera."],"encyclopedia":"","opens":""}],
"events":[
 {"id":"silla_cae","room":"comedor","when":"enter","cooldown_s":600,"requires":[],"effects":[{"type":"sound","id":"minecraft:block.wood.fall","volume":0.7,"pitch":0.7},{"type":"actionbar","text":"Una silla cae en alguna parte de la casa."}]},
 {"id":"pasos_arriba","room":"salon","when":"enter","cooldown_s":400,"requires":[],"effects":[{"type":"sound","id":"minecraft:block.wood.step","volume":0.7,"pitch":0.6}]},
 {"id":"barra_cae","room":"","when":"secret:sin_tragedia","cooldown_s":0,"requires":[],"effects":[{"type":"open_door","id":"puerta_estudio"},{"type":"cinematic","id":"puerta_estudio","ticks":80},{"type":"sound","id":"minecraft:block.wooden_door.open","volume":0.8,"pitch":0.6},{"type":"actionbar","text":"Del otro lado de la casa, una barra de madera cae al suelo."}]}],
"rewards":[
 {"on":"secret:sin_tragedia","encyclopedia":"history/mansion_alder","item":{"id":"minecraft:paper","count":1,"name":"Aviso del registro","lore":["Doblado en cuatro, gastado en los pliegues.","La última carta de la Casa Alder."]},"text":["Te llevas el aviso. Es lo único que el señor quiso conservar."]}]}
S["mansion_alder"]=r5
