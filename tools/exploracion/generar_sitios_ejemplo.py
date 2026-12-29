import json
def steps(x0,y0,z1,z2,dx,dy,n):
    out=[]
    for k in range(n):
        out.append({"a":"","b":"","box":[x0+dx*k, y0+dy*k, z1, x0+dx*k, y0+dy*k+2, z2], "_step":True})
    return out

S={}
# ---------------- 1. Refugio de los cartógrafos ----------------
st1=[{"a":"archivo","b":"refugio_bajo","step":True,"box":[35+k,-k,3,35+k,-k+2,5]} for k in range(6)]
r1={"id":"refugio_cartografos","name":"Refugio de los Cartógrafos","origin":"original",
"story":{"who":"El Gremio de Cartógrafos del Reino lo excavó hace cuarenta años como puesto de observación de las rutas de migración de las mabestias.",
"purpose":"Resguardar a cinco cartógrafos durante las temporadas de migración y guardar bajo un contrato de resguardo el mapa maestro de las rutas.",
"lived":"Cinco miembros del gremio: la cartógrafa Ilse Varner, el intendente Dorn Kess y tres ayudantes sin nombre en los registros.",
"happened":"La expedición dejó de reportar. Los dos diarios que quedan se acusan entre sí de haber sellado el archivo. Nadie volvió a ver a los cinco.",
"why":"Reunir ambos diarios y el contrato de resguardo cambia lo que se cree de la desaparición y revela por qué el puesto fue abandonado."},
"palette":{"wall":"minecraft:stone_bricks","floor":"minecraft:polished_andesite","ceiling":"minecraft:stone_bricks"},
"rooms":[
 {"id":"cuartel","name":"Cuartel de guardia","floor":0,"box":[0,0,0,8,3,6]},
 {"id":"almacen","name":"Almacén","floor":0,"box":[0,0,10,8,3,16]},
 {"id":"mapas","name":"Sala de mapas","floor":0,"box":[12,0,0,22,4,8]},
 {"id":"dormitorio","name":"Dormitorio","floor":0,"box":[12,0,12,20,3,18]},
 {"id":"archivo","name":"Archivo sellado","floor":0,"box":[26,0,0,34,4,8]},
 {"id":"refugio_bajo","name":"Refugio inferior","floor":-1,"box":[41,-6,0,49,-3,8]}],
"links":[
 {"a":"cuartel","b":"almacen","box":[3,0,7,5,2,9]},
 {"a":"cuartel","b":"mapas","box":[9,0,2,11,2,4]},
 {"a":"mapas","b":"dormitorio","box":[16,0,9,18,2,11]},
 {"a":"mapas","b":"archivo","box":[23,0,3,25,2,5]},
 {"a":"dormitorio","b":"archivo","box":[21,0,15,28,2,15]},
 {"a":"dormitorio","b":"archivo","box":[28,0,9,28,2,14]}]+st1,
"doors":[
 {"id":"puerta_archivo","box":[23,0,3,25,2,5],"block":"minecraft:iron_bars","requires":[],"hint":"Un resguardo mágico mantiene sellada la puerta. Los marcadores de la sala de mapas parecen formar parte del cierre.","secret":False},
 {"id":"atajo_dormitorio","box":[28,0,10,28,2,10],"block":"minecraft:cracked_stone_bricks","requires":["secret:ruta_oculta"],"hint":"","secret":True}],
"props":[
 {"pos":[2,3,3],"block":"minecraft:lantern@hanging"},{"pos":[17,4,4],"block":"minecraft:soul_lantern@hanging"},{"pos":[30,4,4],"block":"minecraft:soul_lantern@hanging"},
 {"pos":[2,0,5],"block":"minecraft:barrel"},{"pos":[16,0,13],"block":"minecraft:red_carpet"},{"pos":[43,-3,1],"block":"minecraft:soul_lantern@hanging"},
 {"pos":[14,0,1],"block":"minecraft:chiseled_stone_bricks"},{"pos":[17,0,1],"block":"minecraft:chiseled_stone_bricks"},{"pos":[20,0,1],"block":"minecraft:chiseled_stone_bricks"}],
"clues":[
 {"id":"bitacora","pos":[1,0,1],"block":"minecraft:lectern@east","kind":"document","room":"cuartel","title":"Bitácora de guardia","text":["Último asiento legible: 'Día 41 de la migración. El ruido en las paredes empezó antes del amanecer. La cartógrafa dice que son las mabestias pasando bajo el puesto.'","Debajo, con otra letra: 'Dorn manda reforzar la puerta del archivo. No dice por qué.'"],"encyclopedia":""},
 {"id":"inventario","pos":[7,0,15],"block":"minecraft:barrel","kind":"object","room":"almacen","title":"Inventario del almacén","text":["Raciones para cinco, tachadas hasta la semana novena. Quedan cuerdas, aceite y lámparas de sobra.","Una nota clavada en la tapa: 'Nadie debería necesitar el refugio de abajo antes de la temporada seca.'"],"encyclopedia":""},
 {"id":"mapa_rutas","pos":[13,0,7],"block":"minecraft:cartography_table","kind":"object","room":"mapas","title":"Mapa de rutas marcado","text":["Tres rutas dibujadas con tinta roja. Todas convergen justo debajo del puesto, no a su lado.","Al margen, tres marcadores con un orden numerado: el paso del Norte, las Tres Colinas y por último el Lago."],"encyclopedia":""},
 {"id":"diario_cartografa","pos":[13,0,13],"block":"minecraft:lectern@south","kind":"document","room":"dormitorio","title":"Diario de Ilse Varner","text":["'Dorn selló el archivo con mi contrato de resguardo sin avisarme. Dice que fue por seguridad. No le creo.'","'Para abrirlo hay que tocar los marcadores en el orden del recorrido: norte, colinas, lago. Eso es lo único que me dejó anotado.'"],"encyclopedia":""},
 {"id":"diario_intendente","pos":[19,0,17],"block":"minecraft:lectern@west","kind":"document","room":"dormitorio","title":"Diario de Dorn Kess","text":["'Fue Ilse. Sacó el mapa maestro de la mesa y el resguardo se cerró solo. Ahora me culpa a mí delante de los demás.'","'Escribo esto por si alguien revisa los hechos. Yo no toqué el contrato.'"],"encyclopedia":""},
 {"id":"contrato","pos":[30,0,1],"block":"minecraft:lectern@south","kind":"document","room":"archivo","title":"Contrato de resguardo","text":["Escrito con tinta de maná. Cláusula única: 'Si el mapa maestro abandona la mesa sin la mano de su autora, el archivo se cierra y no se abre sin el orden del recorrido.'","La firma es de Ilse Varner. El sello de ejecución tiene el cuño del gremio, no el de Dorn."],"encyclopedia":""},
 {"id":"restos","pos":[33,0,7],"block":"minecraft:skeleton_skull","kind":"remains","room":"archivo","title":"Restos junto a la puerta","text":["Un solo cuerpo, sentado de espaldas al muro del fondo. Lleva el anillo del gremio. En la mano, un rollo de papel que no es el mapa maestro.","Alguien lo dejó descansar con cuidado."],"encyclopedia":""},
 {"id":"ultimo_registro","pos":[48,-6,4],"block":"minecraft:lectern@west","kind":"document","room":"refugio_bajo","title":"Último registro","text":["'Tres de nosotros bajamos cuando la manada se instaló encima. Dos se quedaron arriba con el mapa. Esperamos hasta que dejaron de oírse las garras.'","'No sé quién cerró el archivo. Ya no importa. Hay un túnel al sur que no figura en ningún plano.'"],"encyclopedia":""}],
"switches":[
 {"id":"marcador_norte","pos":[14,0,1],"block":"","requires":[],"opens":"","hidden":False,"hint":""},
 {"id":"marcador_colinas","pos":[17,0,1],"block":"","requires":[],"opens":"","hidden":False,"hint":""},
 {"id":"marcador_lago","pos":[20,0,1],"block":"","requires":[],"opens":"","hidden":False,"hint":""}],
"sequences":[{"id":"orden_recorrido","order":["marcador_norte","marcador_colinas","marcador_lago"],"opens":"puerta_archivo","hint":"Los marcadores ceden un instante y vuelven a su lugar. Algo falta en el orden."}],
"secrets":[
 {"id":"nadie_traiciono","requires":["clue:diario_cartografa","clue:diario_intendente","clue:contrato"],"at_least":3,"text":["Los dos diarios acusan al otro de lo mismo, pero el contrato cierra el archivo solo cuando el mapa sale de la mesa. Nadie traicionó a nadie: cada uno defendió su versión sin saber que el resguardo actuó por su cuenta."],"encyclopedia":"history/refugio_cartografos","opens":""},
 {"id":"ruta_oculta","requires":["clue:mapa_rutas","clue:inventario","clue:ultimo_registro"],"at_least":2,"text":["Las rutas de migración pasan por debajo del puesto. Por eso lo abandonaron: no hacía falta vigilar el camino, el camino atravesaba la casa. Y hay un túnel que no figura en los planos."],"encyclopedia":"","opens":"atajo_dormitorio"}],
"events":[
 {"id":"golpes_en_muros","room":"mapas","when":"enter","requires":[],"cooldown_s":240,"effects":[{"type":"sound","id":"minecraft:block.deepslate.step","volume":0.8,"pitch":0.5},{"type":"actionbar","text":"Algo se mueve del otro lado de los muros."}]},
 {"id":"puerta_sellada","room":"archivo","when":"enter","requires":[],"cooldown_s":600,"effects":[{"type":"whisper","text":"El aire está quieto y huele a tinta vieja y a maná gastado."}]},
 {"id":"refugio_silencio","room":"refugio_bajo","when":"enter","requires":[],"cooldown_s":300,"effects":[{"type":"effect","id":"darkness","ticks":80,"amplifier":0},{"type":"sound","id":"minecraft:ambient.cave","volume":0.6,"pitch":0.7}]},
 {"id":"verdad_revelada","room":"","when":"secret:nadie_traiciono","requires":[],"cooldown_s":0,"effects":[{"type":"sound","id":"minecraft:block.amethyst_block.resonate","volume":0.7,"pitch":0.6}]}],
"rewards":[
 {"on":"secret:nadie_traiciono","encyclopedia":"history/refugio_cartografos","item":{"id":"minecraft:paper","count":1,"name":"Copia del contrato de resguardo","lore":["Escrito con tinta de maná.","Prueba de que el archivo se selló solo."]},"text":["Guardas una copia del contrato. Ahora entiendes lo que ocurrió."]},
 {"on":"secret:ruta_oculta","encyclopedia":"","item":{"id":"minecraft:map","count":1,"name":"Ruta bajo el puesto","lore":["Copia de la ruta de migración marcada en rojo."]},"text":["Copias la ruta marcada."]}]}
S["refugio_cartografos"]=r1

# ---------------- 2. Casa de postas ----------------
stepsd=[]
for k in range(7): stepsd.append({"a":"cocina","b":"bodega","step":True,"box":[21+k,-k,3,21+k,-k+2,5]})
r2={"id":"casa_de_postas","name":"Casa de Postas del Paso Seco","origin":"original",
"story":{"who":"Una familia de posaderos con licencia del reino para cambiar caballos y recibir correo en el camino del Paso Seco.",
"purpose":"Relevo de mensajeros y depósito de correspondencia entre las aldeas del paso, con una bodega firme para las cartas selladas.",
"lived":"El posadero Aldric Moth, su esposa y el maestro de postas, Bram Hollis, que llevaba el libro de correos.",
"happened":"Los mensajeros dejaron de llegar. La posada se vació en una noche sin dejar cuerpos. El libro de correos tiene páginas arrancadas y el establo quedó cerrado desde dentro.",
"why":"Las cartas sin entregar de la bodega explican por qué cesó el correo y qué escondió el maestro de postas para conservar su licencia."},
"palette":{"wall":"minecraft:stone_bricks","floor":"minecraft:spruce_planks","ceiling":"minecraft:stone_bricks"},
"rooms":[
 {"id":"sala_comun","name":"Sala común","floor":0,"box":[0,0,0,12,3,8]},
 {"id":"cocina","name":"Cocina","floor":0,"box":[14,0,0,20,3,8]},
 {"id":"establo","name":"Establo","floor":0,"box":[0,0,12,12,3,20]},
 {"id":"oficina","name":"Oficina de correos","floor":0,"box":[14,0,12,20,3,18]},
 {"id":"bodega","name":"Bodega","floor":-1,"box":[28,-6,0,38,-3,8]},
 {"id":"camara","name":"Cámara de las cartas","floor":-1,"box":[28,-6,12,38,-3,18]}],
"links":[
 {"a":"sala_comun","b":"cocina","box":[13,0,3,13,2,5]},
 {"a":"sala_comun","b":"establo","box":[5,0,9,7,2,11]},
 {"a":"cocina","b":"oficina","box":[16,0,9,18,2,11]},
 {"a":"bodega","b":"camara","box":[32,-6,9,34,-4,11]}]+stepsd,
"doors":[
 {"id":"puerta_bodega","box":[28,-6,3,28,-4,5],"block":"minecraft:spruce_planks","requires":[],"hint":"Las tablas de la bodega no ceden. Algo en el establo, del lado del camino, debe soltarlas.","secret":False},
 {"id":"puerta_camara","box":[32,-6,9,34,-4,11],"block":"minecraft:iron_bars","requires":["secret:licencia_ocultada"],"hint":"Un cerrojo de bronce con el sello del correo real. Necesitas saber qué se oculta aquí abajo.","secret":True}],
"props":[
 {"pos":[2,3,3],"block":"minecraft:lantern@hanging"},{"pos":[17,3,4],"block":"minecraft:lantern@hanging"},{"pos":[4,0,13],"block":"minecraft:hay_block"},{"pos":[9,0,13],"block":"minecraft:hay_block"},
 {"pos":[19,0,1],"block":"minecraft:furnace@west"},{"pos":[33,-3,3],"block":"minecraft:soul_lantern@hanging"},{"pos":[33,-3,15],"block":"minecraft:soul_lantern@hanging"},{"pos":[30,-6,15],"block":"minecraft:barrel"}],
"clues":[
 {"id":"libro_de_cuentas","pos":[1,0,6],"block":"minecraft:lectern@east","kind":"document","room":"sala_comun","title":"Libro de cuentas","text":["Las últimas anotaciones son de aldric: 'Sin mensajeros no hay cobre. Bram dice que el camino está cerrado por las mabestias. Yo vi el camino abierto esta mañana.'"],"encyclopedia":""},
 {"id":"registro_correos","pos":[15,0,13],"block":"minecraft:lectern@south","kind":"document","room":"oficina","title":"Registro de correos","text":["Seis mensajeros salieron hacia el vado en una semana. Ninguno figura de regreso. Las tres últimas páginas fueron arrancadas.","El sello de licencia al pie exige 'un mínimo de dos entregas completas por temporada'."],"encyclopedia":""},
 {"id":"herraduras","pos":[3,0,18],"block":"minecraft:anvil@north","kind":"object","room":"establo","title":"Herraduras en el suelo","text":["Seis juegos de herraduras apilados, sin usar, y marcas de cascos que se detienen en la puerta trasera.","Los caballos no querían pasar. Alguien los dejó dentro por la noche."],"encyclopedia":""},
 {"id":"nota_cocina","pos":[15,0,1],"block":"minecraft:barrel","kind":"object","room":"cocina","title":"Nota para la cocina","text":["'No pongan más cubiertos para los de la mañana. Bram dice que ya no vienen.' Debajo, con otra letra: 'No vuelvan al vado.'"],"encyclopedia":""},
 {"id":"carta_sin_entregar","pos":[36,-6,1],"block":"minecraft:lectern@west","kind":"document","room":"bodega","title":"Carta sin entregar","text":["Una carta de un mensajero a su madre: 'El agua del vado ya no se mueve. Los caballos se echan atrás. Voy igualmente, no hay otra paga.'","Sin fecha de salida. Sin sello de entrega."],"encyclopedia":""},
 {"id":"correo_retenido","pos":[30,-6,16],"block":"minecraft:lectern@north","kind":"document","room":"camara","title":"Correo retenido","text":["Cuarenta y dos cartas ordenadas por destino, ninguna abierta. Una nota del maestro de postas: 'No las mando. Mientras estén aquí, cuentan como pendientes y no como perdidas.'"],"encyclopedia":""},
 {"id":"cinta_de_vado","pos":[36,-6,13],"block":"minecraft:cobweb","kind":"remains","room":"camara","title":"Cinta del mensajero","text":["Una cinta azul de mensajero, húmeda aunque el aire está seco. Apesta a agua estancada."],"encyclopedia":""}],
"switches":[],
"plates":[{"id":"placa_establo","pos":[6,0,19],"opens":"puerta_bodega"}],
"sequences":[],
"secrets":[
 {"id":"licencia_ocultada","requires":["clue:libro_de_cuentas","clue:registro_correos","clue:nota_cocina"],"at_least":3,"text":["El maestro de postas dejó de enviar mensajeros al vado después de que seis no volvieron y retuvo el correo para conservar la licencia. La posada no se vació por las bestias: se vació por una mentira que ya no podía sostenerse."],"encyclopedia":"history/casa_de_postas","opens":"puerta_camara"},
 {"id":"el_vado","requires":["clue:herraduras","clue:carta_sin_entregar","clue:cinta_de_vado"],"at_least":2,"text":["El vado es el verdadero peligro: algo en el agua detiene a los caballos y se lleva a los jinetes. El maestro de postas lo supo antes que nadie y lo calló."],"encyclopedia":"","opens":""}],
"events":[
 {"id":"establo_inquieto","room":"establo","when":"enter","requires":[],"cooldown_s":180,"effects":[{"type":"sound","id":"minecraft:entity.horse.breathe","volume":0.6,"pitch":0.6},{"type":"actionbar","text":"Se oye resoplar a un caballo que no está."}]},
 {"id":"agua_en_la_camara","room":"camara","when":"enter","requires":[],"cooldown_s":300,"effects":[{"type":"particles","id":"minecraft:falling_water","count":14},{"type":"sound","id":"minecraft:block.water.ambient","volume":0.7,"pitch":0.6}]},
 {"id":"vado_descubierto","room":"","when":"secret:el_vado","requires":[],"cooldown_s":0,"effects":[{"type":"whisper","text":"Un frío húmedo te sube por los tobillos, como si el vado estuviera más cerca de lo que debería."}]}],
"rewards":[
 {"on":"secret:licencia_ocultada","encyclopedia":"history/casa_de_postas","item":{"id":"minecraft:paper","count":1,"name":"Registro de correos retenidos","lore":["Cuarenta y dos cartas que nunca salieron."]},"text":["Tomas el registro de las cartas retenidas."]},
 {"on":"secret:el_vado","encyclopedia":"","item":{"id":"","count":0,"name":"","lore":[]},"text":["Anotas mentalmente el nombre del vado: lo evitarás hasta saber qué hay en el agua."]}]}
S["casa_de_postas"]=r2

# ---------------- 3. Taller del herbolario ----------------
r3={"id":"taller_herbolario","name":"Taller del Herbolario","origin":"original",
"story":{"who":"Un herbolario retirado de una casa noble, financiado por su señor para estudiar plantas que crecen sobre maná.",
"purpose":"Cultivar y registrar una enredadera que se alimenta del maná del suelo, bajo un invernadero oculto, lejos de las miradas del señor.",
"lived":"El herbolario Osric Fenn y su aprendiz Lena, que llevaba los cuadernos de siembra.",
"happened":"La enredadera superó los muros. Osric selló la cámara de cultivo y desapareció; Lena dejó anotado que las plantas respondían a quien las tocaba.",
"why":"Los cuadernos muestran cómo la planta aprendió a reaccionar a la gente y por qué el herbolario eligió cerrarla en lugar de destruirla."},
"palette":{"wall":"minecraft:mossy_stone_bricks","floor":"minecraft:moss_block","ceiling":"minecraft:mossy_stone_bricks"},
"rooms":[
 {"id":"vestibulo","name":"Vestíbulo","floor":0,"box":[0,0,0,8,3,6]},
 {"id":"invernadero","name":"Invernadero","floor":0,"box":[10,0,0,24,5,10]},
 {"id":"laboratorio","name":"Laboratorio","floor":0,"box":[10,0,14,20,3,20]},
 {"id":"semillero","name":"Semillero","floor":0,"box":[26,0,0,32,3,6]},
 {"id":"camara_cultivo","name":"Cámara de cultivo","floor":0,"box":[26,0,14,34,4,22]}],
"links":[
 {"a":"vestibulo","b":"invernadero","box":[9,0,2,9,2,4]},
 {"a":"invernadero","b":"laboratorio","box":[14,0,11,16,2,13]},
 {"a":"invernadero","b":"semillero","box":[25,0,2,25,2,4]},
 {"a":"laboratorio","b":"camara_cultivo","box":[21,0,16,25,2,18]}],
"doors":[
 {"id":"puerta_camara","box":[22,0,16,24,2,18],"block":"minecraft:oak_leaves","requires":[],"hint":"Una cortina de hojas cierra el paso. Brota de una grieta junto a los estantes del laboratorio.","secret":True}],
"props":[
 {"pos":[12,5,5],"block":"minecraft:lantern@hanging"},{"pos":[22,5,5],"block":"minecraft:lantern@hanging"},{"pos":[15,3,17],"block":"minecraft:lantern@hanging"},{"pos":[30,4,18],"block":"minecraft:soul_lantern@hanging"},
 {"pos":[14,0,3],"block":"minecraft:azalea"},{"pos":[18,0,7],"block":"minecraft:flowering_azalea"},{"pos":[21,0,3],"block":"minecraft:fern"},{"pos":[11,0,8],"block":"minecraft:moss_carpet"},
 {"pos":[32,0,18],"block":"minecraft:moss_carpet"}],
"clues":[
 {"id":"cuaderno_siembra","pos":[1,0,1],"block":"minecraft:lectern@east","kind":"document","room":"vestibulo","title":"Cuaderno de siembra de Lena","text":["'Día 12. La enredadera abre sus hojas cuando alguien se acerca y las cierra si se va. El maestro dice que es casualidad.'","'Día 19. Esta mañana la regué y las hojas me siguieron.'"],"encyclopedia":""},
 {"id":"herbario","pos":[16,0,1],"block":"minecraft:cartography_table","kind":"object","room":"invernadero","title":"Herbario pegado","text":["Hojas prensadas con anotaciones: la nervadura de la enredadera forma el mismo dibujo que las líneas de maná del suelo de esta sala."],"encyclopedia":""},
 {"id":"semillas_marcadas","pos":[31,0,1],"block":"minecraft:barrel","kind":"object","room":"semillero","title":"Semillas marcadas","text":["Tres lotes de semillas con una etiqueta cada uno: 'cerca de la gente', 'lejos de la gente', 'sin gente'. Solo el último lote creció sin raíces tocando la roca."],"encyclopedia":""},
 {"id":"notas_osric","pos":[11,0,15],"block":"minecraft:lectern@south","kind":"document","room":"laboratorio","title":"Notas de Osric Fenn","text":["'No es peligrosa. Es atenta. Si la destruyo, alguien tendrá que cargar con lo que aprendió de nosotros.'","'La cámara se cierra desde la grieta de los estantes. Quien conozca la planta sabrá dónde.'"],"encyclopedia":""},
 {"id":"muestra_sellada","pos":[19,0,19],"block":"minecraft:brewing_stand","kind":"object","room":"laboratorio","title":"Muestra sellada","text":["Una savia ámbar en un frasco sellado con cera. La etiqueta, con letra de Lena: 'No la derrames cerca de las hojas'."],"encyclopedia":""},
 {"id":"ultima_pagina","pos":[27,0,15],"block":"minecraft:lectern@east","kind":"document","room":"camara_cultivo","title":"Última página","text":["'Osric cerró la puerta por fuera. Las hojas me siguen hasta aquí, pero ya no me hacen daño. Dejé el cuaderno donde ella pueda leerlo cuando quiera.'"],"encyclopedia":""}],
"switches":[{"id":"grieta_estantes","pos":[10,1,17],"block":"minecraft:bookshelf","requires":["clue:notas_osric"],"opens":"puerta_camara","hidden":True,"hint":"Un estante suena distinto al golpearlo, pero no sabes qué buscar."}],
"plates":[],
"sequences":[],
"secrets":[
 {"id":"planta_atenta","requires":["clue:cuaderno_siembra","clue:herbario","clue:semillas_marcadas","clue:ultima_pagina"],"at_least":3,"text":["La enredadera no creció por maná sino por compañía: aprendió a seguir a la gente. Osric no la selló por miedo a lo que hacía, sino a lo que podía hacerle a quien la entendiera."],"encyclopedia":"history/taller_herbolario","opens":""}],
"events":[
 {"id":"hojas_se_abren","room":"invernadero","when":"enter","requires":[],"cooldown_s":150,"effects":[{"type":"particles","id":"minecraft:spore_blossom_air","count":20},{"type":"actionbar","text":"Las hojas se inclinan hacia ti."}]},
 {"id":"aire_pesado","room":"camara_cultivo","when":"enter","requires":[],"cooldown_s":300,"effects":[{"type":"effect","id":"slowness","ticks":60,"amplifier":0},{"type":"sound","id":"minecraft:block.moss.step","volume":0.8,"pitch":0.5}]}],
"rewards":[
 {"on":"secret:planta_atenta","encyclopedia":"history/taller_herbolario","item":{"id":"minecraft:glow_berries","count":3,"name":"Frutos de la enredadera","lore":["Crecen donde alguien los cuida."]},"text":["Recoges unos frutos: la planta te los ofrece sin resistencia."]}]}
S["taller_herbolario"]=r3

exec(open('tools/exploracion/generar_sitios_extra.py').read())
for k,v in S.items():
    json.dump(v,open(f"sites/{k}.json","w"),ensure_ascii=False,indent=1)
json.dump({"sites":list(S)},open("index.json","w"),indent=1)
print("ok")
