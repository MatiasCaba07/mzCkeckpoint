"""Bases principales del Culto de la Bruja (100x100 a 180x180): la fortaleza de los Velos (superficie y subsuelo) y las catacumbas del Ojo (subterránea)."""
from culto_lib import Site

LB = 'minecraft:lectern'
SITIOS = ['fortaleza', 'catacumbas']


def fortaleza():
    s = Site('culto_fortaleza_velos', 'Fortaleza de los Velos', 'minecraft:stone_bricks', 'minecraft:polished_deepslate', 'minecraft:dark_oak_planks',
        dict(who='Los Velos son el consejo de Guías mayores del Culto de la Bruja. Levantaron la fortaleza con piedra gris traída de otra región, alrededor de un patio de armas, sobre las criptas de una abadía antigua.',
             purpose='Sede de gobierno de las instalaciones menores: reciben órdenes, informes y presos; guardan el archivo, los laboratorios y la cámara del Campeón. Hacia fuera es una fortaleza cerrada con un solo portal.',
             lived='Un centenar de seguidores en sus mejores años, guardias comunes, adeptos archiveros, Guías mayores y un Campeón de seis brazos, Hodra, al que nadie vio sin armadura.',
             happened='El consejo se partió en una votación sobre qué hacer con los puestos que habían perdido su Guía. Cada facción dejó papeles para probar que tenía razón. Nils Brandt, trasladado desde una atalaya, murió en la cárcel antes de poder declarar.',
             why='Las actas, el archivo, las listas de presos y las cuentas de la armería se contradicen; los tres sellos del consejo, repartidos por el subsuelo, abren la cámara del Campeón. Hay un camino secreto por los establos.'),
        dict(rarity='narrativo', unique=True, min_dist=2000, max_dist=5500, max_slope=5,
             biomes=['#minecraft:is_forest', '#minecraft:is_taiga', '#minecraft:is_hill', 'minecraft:plains']))
    # surface: ring of wings around the courtyard
    s.room('torre_no', 'Torre noroeste', [0, 0, 0, 7, 11, 7], 'torre', platform=7)
    s.room('torre_ne', 'Torre noreste', [112, 0, 0, 119, 11, 7], 'torre', platform=7)
    s.room('torre_so', 'Torre suroeste', [0, 0, 70, 7, 11, 77], 'torre', platform=7)
    s.room('torre_se', 'Torre sureste', [112, 0, 70, 119, 11, 77], 'torre', platform=7)
    s.room('capilla', 'Capilla de los Velos', [12, 0, 2, 31, 7, 22], 'santuario')
    s.room('salon', 'Salón mayor', [36, 0, 2, 83, 9, 22], 'reunion')
    s.room('biblioteca', 'Biblioteca pública', [88, 0, 2, 107, 7, 22], 'biblioteca')
    s.room('patio', 'Patio de armas', [14, 0, 26, 105, 4, 64], 'patio', ground='minecraft:coarse_dirt')
    s.room('barracas', 'Barracas del oeste', [2, 0, 30, 10, 4, 64], 'dormitorio', tier=1)
    s.room('armeria', 'Armería del este', [109, 0, 30, 117, 4, 64], 'arsenal')
    s.room('portal', 'Portal', [44, 0, 68, 75, 5, 80], 'nada')
    s.room('guardia', 'Cuerpo de guardia', [12, 0, 68, 40, 4, 88], 'comedor')
    s.room('establos', 'Establos', [79, 0, 68, 107, 4, 88], 'almacen', tier=1)
    # underground
    s.room('hall_central', 'Galería central', [51, -10, 40, 53, -8, 62], 'nada')
    s.room('archivo', 'Archivo de los Velos', [14, -10, 26, 48, -6, 50], 'biblioteca')
    s.room('deposito', 'Depósito hondo', [14, -10, 56, 36, -6, 64], 'almacen', tier=2)
    s.room('laboratorios', 'Laboratorios', [56, -10, 26, 80, -6, 40], 'laboratorio')
    s.room('consejo', 'Sala del consejo', [56, -10, 46, 80, -6, 60], 'reunion')
    s.room('carceles', 'Cárceles de los Velos', [86, -10, 26, 106, -6, 40], 'carcel')
    s.room('cripta', 'Cripta de la abadía', [86, -10, 46, 106, -5, 64], 'ritual')
    s.room('seis_brazos', 'Cámara de los seis brazos', [44, -10, 70, 75, -4, 92], 'jefe')
    # surface connections (wings open onto the courtyard; towers onto the wings)
    s.gap('capilla', 'patio', 20, 0, 23, 22, 25, 3)
    s.gap('salon', 'patio', 58, 0, 23, 62, 25, 3)
    s.gap('biblioteca', 'patio', 96, 0, 23, 98, 25, 3)
    s.gap('capilla', 'salon', 32, 0, 10, 35, 12, 3)
    s.gap('salon', 'biblioteca', 84, 0, 10, 87, 12, 3)
    s.gap('torre_no', 'capilla', 8, 0, 3, 11, 5, 3)
    s.gap('torre_ne', 'biblioteca', 108, 0, 3, 111, 5, 3)
    s.gap('barracas', 'patio', 11, 0, 44, 13, 46, 3)
    s.gap('armeria', 'patio', 106, 0, 44, 108, 46, 3)
    s.gap('portal', 'patio', 56, 0, 65, 62, 67, 3)
    s.gap('guardia', 'portal', 41, 0, 72, 43, 74, 3)
    s.gap('establos', 'portal', 76, 0, 72, 78, 74, 3)
    s.gap('torre_so', 'guardia', 8, 0, 72, 11, 74, 3)
    s.gap('torre_se', 'establos', 108, 0, 72, 111, 74, 3)
    s.link('portal', 'portal', [54, 0, 81, 64, 3, 81])
    s.feat('carve', [54, 0, 82, 64, 3, 86]); s.feat('fill', [52, -1, 82, 66, -1, 86], 'minecraft:stone_bricks')
    s.outdoors('portal')
    # descents: main stair in the courtyard, the establos' hidden stair
    s.stair('patio', 'hall_central', 52, 28, 'z', +1, 11, 0)
    s.link('patio', 'hall_central', [51, -10, 39, 53, -8, 39])
    s.gap('hall_central', 'archivo', 49, -10, 44, 50, 46, 3)
    s.gap('hall_central', 'laboratorios', 54, -10, 32, 55, 34, 3)
    s.gap('hall_central', 'consejo', 54, -10, 52, 55, 54, 3)
    s.corr('deposito', 'hall_central', [(34, 60), (52, 60)], -10)
    s.corr('laboratorios', 'carceles', [(78, 33), (88, 33)], -10)
    s.corr('consejo', 'cripta', [(78, 53), (88, 53)], -10)
    s.corr('carceles', 'cripta', [(96, 38), (96, 48)], -10)
    s.stair('establos', 'seis_brazos', 84, 78, 'x', +1, 11, 0)
    s.corr('establos', 'seis_brazos', [(95, 78), (72, 78)], -10)
    s.door('puerta_seis_brazos', [51, -10, 63, 53, -8, 69], 'minecraft:chiseled_deepslate', requires=['secret:sello_de_los_velos'],
           hint='Un portón sin cerradura, con tres hendiduras redondas en el centro. Faltan los tres sellos del consejo.', secret=True, a='hall_central', b='seis_brazos')
    s.door('puerta_establos', [84, 0, 77, 84, 2, 79], 'minecraft:barrel', requires=['secret:escalera_establos'],
           hint='Los barriles del fondo están más gastados que los demás. Alguien los movía todas las noches.', secret=True, a='establos', b='seis_brazos')
    s.furnish()
    for x in range(22, 100, 12):                                      # trophy poles in the courtyard
        s.prop(x, 0, 45, 'minecraft:spruce_fence'); s.prop(x, 1, 45, 'minecraft:spruce_fence'); s.prop(x, 2, 45, 'minecraft:red_banner')

    s.clue('registro_portal', 'portal', 'w', 0.5, LB, 'Registro del portal',
        ['Entradas de las últimas semanas: \'traslado desde la atalaya de la Ceniza: Nils Brandt, común\'; \'viajeros con cinta roja, tres\'; \'peregrinos sin cinta, rechazados\'.',
         'La última entrada tiene la letra torcida: \'el establo se cerró de noche por orden del consejo\'.'])
    s.clue('orden_guardia_mayor', 'guardia', 'n', 0.5, LB, 'Orden de la guardia mayor',
        ['\'Nils Brandt, recién llegado, pasa directo a las cárceles. El Guía Hasp pidió su traslado por buena conducta; el consejo anotó otra cosa.\'',
         'En la letra de otro: \'No dejar que hable con nadie de la guardia.\''])
    s.clue('carta_nils', 'barracas', 'n', 0.5, LB, 'Carta de Nils Brandt',
        ['\'Hermana Maren: llegué a los Velos y me metieron abajo. Abrí la reja de la cautiva porque era inocente. Si lees esto, díselo al consejo.\'',
         'La carta nunca salió de la fortaleza: está sellada con cera pero sin dirección.'])
    s.clue('inventario_armeria', 'armeria', 'n', 0.5, LB, 'Inventario de la armería',
        ['Ciento veinte hojas, veinte armaduras ligeras, una armadura mayor \'a medida del Campeón\' con seis brazos de eslabón en los hombros.',
         'Faltan cuarenta hojas rojas. Se anotó \'entregadas al consejo\' sin que ningún acta lo diga.'])
    s.clue('sermon_salon', 'salon', 'n', 0.5, LB, 'Sermón de los Velos',
        ['\'La Bruja no pide: recibe. Quien la sirve no pregunta qué espera, porque quien pregunta ya dudó.\'',
         'Debajo, otra mano: \'Esto lo escribió un Guía que nunca bajó a las cárceles.\''])
    s.clue('acta_consejo', 'consejo', 'n', 0.5, LB, 'Acta del consejo',
        ['\'Votación sobre mandar al Campeón a las atalayas. Cuatro a favor, tres en contra. La mayoría decide. El Campeón no estaba presente.\'',
         'Primera hendidura del sello: un círculo con cuatro rayas. Un papel suelto la repite al margen: \'primer sello: el voto\'.'])
    s.clue('catalogo_archivo', 'archivo', 'n', 0.5, LB, 'Catálogo del archivo',
        ['Mil doscientas entradas. Cuatrocientas con una marca roja: \'libros que no se leen\'. La marca roja también está en las cuentas de las atalayas.',
         'Segunda hendidura del sello: un círculo con ocho puntos. En la nota: \'segundo sello: la memoria\'.'])
    s.clue('memoria_campeon', 'archivo', 's', 0.5, LB, 'Memoria del Campeón',
        ['\'Hodra fue elegida por mérito entre cuarenta aspirantes. Nunca perdió una prueba.\' Es la versión que el archivo imprime para quien lo consulta.',
         'Una copia manuscrita aparte dice: \'Hodra fue designada por el consejo antes de la prueba. Las pruebas se hicieron después, con resultado conocido.\''])
    s.clue('cuaderno_alquimia', 'laboratorios', 'n', 0.5, LB, 'Cuaderno de alquimia',
        ['Mezclas para el pigmento rojo del círculo de la cripta, el que se pinta con sangre de oveja y ceniza. \'No hace falta sangre humana. El Guía mayor lo sabe y sigue pidiéndola.\'',
         'Una página arrancada. En el borde queda: \'tercer sello: lo que se calla\'.'])
    s.clue('lista_carceles', 'carceles', 'n', 0.5, LB, 'Lista de las cárceles',
        ['Veintisiete presos. Quince son seguidores acusados por el consejo, no extraños. Entre ellos, \'N. Brandt, común, por abrir una reja sin permiso\'.',
         'A Brandt le dieron la celda del fondo. Murió de frío en invierno según el registro; el registro de la guardia dice que ese invierno hubo dos braseros prendidos.'])
    s.clue('grito_celda', 'carceles', 's', 0.5, 'minecraft:skeleton_skull', 'Una celda del fondo',
        ['En la pared, rayado con una cuchara: \'La reja estaba abierta cuando llegué. Yo solo la acompañé a salir. Nils.\'',
         'Junto a la pared, una cinta roja desatada de un brazo.'], kind='remains')
    s.clue('grabado_cripta', 'cripta', 'n', 0.5, LB, 'Grabado de la cripta',
        ['Tres círculos concéntricos con una inscripción: \'Aquí se vela lo que ya no está\'. Un hueco redondo en el centro, de la medida de un sello.',
         'La piedra tiene tres huellas distintas del mismo tamaño, una por cada sello.'])
    s.clue('plano_establos', 'establos', 'n', 0.5, LB, 'Nota del caballerizo',
        ['\'Si los de arriba se pelean, yo bajo por el fondo del establo. Los barriles se corren dos veces hacia la izquierda. Nunca lo escribí en el libro.\'',
         'Debajo, un mapa con una escalera que termina cerca de la cámara del Campeón.'])
    s.clue('ultima_orden', 'seis_brazos', 'n', 0.5, LB, 'Última orden del Guía mayor',
        ['\'Si el consejo se parte, que el Campeón no salga de esta cámara. Que nadie le diga que puede irse.\'',
         'Hodra no firmó nada. Su nombre aparece en el sello, no en la tinta.'])
    s.clue('carta_hodra', 'seis_brazos', 's', 0.5, LB, 'Carta que Hodra no envió',
        ['\'Cada vez que me preguntan si elegí esto digo que sí. Después pregunto a quién le sirve el sí.\'',
         'No hay destinatario. La armadura está en el rincón, abierta y vacía.'])
    s.clue('lista_venta', 'deposito', 'n', 0.5, LB, 'Libro de entregas',
        ['Cuentas de grano, hierro, y cuarenta hojas rojas a nombre de \'las atalayas\'. Ninguna atalaya firmó recibos.',
         'La caligrafía es la del Guía que votó en contra del traslado del Campeón.'])

    s.secret('escalera_establos', ['clue:plano_establos', 'clue:registro_portal'],
        ['El caballerizo tenía un camino por el fondo de los establos: barriles dos veces hacia la izquierda y una escalera que baja directo bajo la cámara del Campeón. El portal lo cierra de noche; el establo, no.'], at_least=2, opens='puerta_establos')
    s.secret('sello_de_los_velos', ['clue:acta_consejo', 'clue:catalogo_archivo', 'clue:cuaderno_alquimia', 'clue:grabado_cripta'],
        ['Los tres sellos del consejo: el voto, la memoria, lo que se calla. Con las tres huellas de la cripta completas se abre el portón de la cámara del Campeón.'], at_least=3, opens='puerta_seis_brazos')
    s.secret('verdad_de_nils', ['clue:carta_nils', 'clue:lista_carceles', 'clue:orden_guardia_mayor', 'clue:grito_celda'],
        ['Nils Brandt abrió la reja de la cautiva por su cuenta. El Guía de la atalaya mintió para taparlo; el consejo de los Velos mandó callarlo para no dar la razón a quien lo acusó. Murió preso por decir la verdad dos veces.',
         'La cautiva se salvó. De lo que nadie habla es de quién fue la reja que cerró detrás de ella.'], at_least=3)
    s.secret('hodra_no_eligio', ['clue:memoria_campeon', 'clue:acta_consejo', 'clue:ultima_orden', 'clue:carta_hodra', 'clue:inventario_armeria'],
        ['Hodra no fue elegida por mérito: la designaron antes de la prueba. Su armadura de seis brazos no es un honor, es una jaula. El consejo la dejó en la cámara para que nadie preguntara qué era el Campeón.',
         'Quien llega hasta aquí entiende por qué el Campeón no deja pasar: no sabe que puede irse.'], at_least=4)
    s.reward('secret:verdad_de_nils', ['En la celda del fondo, bajo la reja, había un libro de cuentas con la letra de Maren.'],
        dict(id='mzcheckpoint:cult_ledger', count=1, lore=['Lo trajo a los Velos una adepta que no se atrevió a hablar.']))
    s.reward('secret:sello_de_los_velos', ['Del portón cayó un papel doblado en cuatro.'],
        dict(id='mzcheckpoint:cult_orders', count=1, lore=['Órdenes del consejo, selladas tres veces.']))
    s.reward('secret:hodra_no_eligio', ['Bajo la armadura vacía había un evangelio muy usado, doblado por las páginas que más se leyeron.'],
        dict(id='mzcheckpoint:witch_gospel_3', count=1, lore=['Las notas al margen son de una sola mano.']))

    s.event('portal_viento', 'portal', cooldown=300, effects=[s.sound('minecraft:block.chain.break', 0.4, 0.6), s.say('El portal tiene un solo camino: se hizo para que quien entra no salga por el mismo.')])
    s.event('patio_pasos', 'patio', cooldown=500, effects=[s.sound('minecraft:block.gravel.step', 0.5, 0.6), s.say('Pasos sobre la tierra apisonada. Nadie los ve.')])
    s.event('salon_eco', 'salon', cooldown=400, effects=[s.sound('minecraft:block.candle.ambient', 0.6, 0.6), s.whisper('Una mesa para treinta, siete sillas gastadas.')])
    s.event('archivo_papel', 'archivo', cooldown=360, effects=[s.sound('minecraft:item.book.page_turn', 0.7, 0.6), s.whisper('Alguien pasó una página. Los estantes están quietos.')])
    s.event('carceles_frio', 'carceles', cooldown=360, effects=[dict(type='effect', id='slowness', ticks=60, amplifier=0), s.sound('minecraft:ambient.cave', 0.6, 0.6)])
    s.event('cripta_oscura', 'cripta', cooldown=360, effects=[dict(type='effect', id='darkness', ticks=100, amplifier=0), s.whisper('El círculo del suelo parece mirar hacia arriba.')])
    s.event('camara_respeto', 'seis_brazos', cooldown=0, effects=[s.sound('minecraft:block.beacon.deactivate', 0.8, 0.5), s.say('La cámara guarda un silencio que no es vacío: es espera.')])
    s.event('porton_abierto', 'seis_brazos', when='secret:sello_de_los_velos', cooldown=0, effects=[s.sound('minecraft:block.amethyst_block.resonate', 0.8, 0.5)])

    for room, ent, side, f, act, why in [
        ('torre_no', 'cultist', 's', 0.5, 'guard', 'Vigía noroeste: no deja subir a nadie por la escalera sin contraseña.'),
        ('torre_ne', 'cultist', 's', 0.5, 'guard', 'Vigía noreste: cuenta las carretas que llegan por el camino.'),
        ('torre_so', 'cultist', 's', 0.5, 'guard', 'Vigía suroeste: cuida el costado del portal.'),
        ('torre_se', 'cultist', 's', 0.5, 'guard', 'Vigía sureste: cuida el costado del portal.'),
        ('capilla', 'cultist_adept', 'n', 0.3, 'read', 'Reza el oficio de la mañana ante el altar de los Velos.'),
        ('capilla', 'cultist_adept', 's', 0.7, 'read', 'Reza en voz baja; en los Velos nadie reza en voz alta.'),
        ('salon', 'cultist_leader', 'n', 0.5, 'meet', 'Guía mayor de turno: preside el salón cuando no hay consejo.'),
        ('salon', 'cultist', 'e', 0.3, 'guard', 'Guardia del salón.'),
        ('salon', 'cultist', 'w', 0.7, 'guard', 'Guardia del salón.'),
        ('biblioteca', 'cultist_adept', 'n', 0.5, 'read', 'Bibliotecario público: nunca dejó que nadie bajara al archivo.'),
        ('patio', 'cultist', 'n', 0.2, 'wander', 'Entrena con los muñecos de paja.'),
        ('patio', 'cultist', 's', 0.8, 'wander', 'Entrena con los muñecos de paja.'),
        ('patio', 'cultist', 'e', 0.5, 'guard', 'Hace la ronda del patio de armas.'),
        ('barracas', 'cultist', 'w', 0.3, 'warm', 'Descansa en su litera.'),
        ('barracas', 'cultist', 'e', 0.7, 'warm', 'Descansa en su litera.'),
        ('armeria', 'cultist', 'n', 0.5, 'guard', 'Controla quién retira hojas y quién las deja.'),
        ('portal', 'cultist', 'n', 0.3, 'guard', 'Guardia del portal; revisa el registro de entradas.'),
        ('portal', 'cultist', 'n', 0.7, 'guard', 'Guardia del portal; cierra de noche.'),
        ('guardia', 'cultist', 's', 0.5, 'warm', 'Come en el cuerpo de guardia entre turnos.'),
        ('establos', 'cultist', 'n', 0.5, 'wander', 'Caballerizo: cuida los caballos y los barriles del fondo.'),
        ('archivo', 'cultist_adept', 'n', 0.4, 'read', 'Archivero: guarda los libros que no se leen.'),
        ('archivo', 'cultist_adept', 's', 0.6, 'read', 'Archivero: copia la versión del Campeón que el archivo imprime.'),
        ('deposito', 'cultist', 'n', 0.5, 'guard', 'Cuida el depósito; no sabe leer los libros de entregas.'),
        ('laboratorios', 'cultist_adept', 'n', 0.4, 'read', 'Alquimista: mezcla el pigmento del círculo.'),
        ('laboratorios', 'cultist_adept', 's', 0.6, 'read', 'Alquimista: revisa las recetas de la ceniza.'),
        ('consejo', 'cultist_leader', 'n', 0.5, 'meet', 'Guía mayor del consejo: nunca dejó de defender el voto.'),
        ('consejo', 'cultist', 'e', 0.5, 'guard', 'Guardia del consejo.'),
        ('carceles', 'cultist', 'n', 0.5, 'guard', 'Carcelero: sigue sin saber a quién custodia.'),
        ('carceles', 'cultist', 's', 0.5, 'guard', 'Carcelero: sigue sin saber a quién custodia.'),
        ('cripta', 'cultist_adept', 'n', 0.3, 'meet', 'Mantiene las velas del círculo.'),
        ('cripta', 'cultist_adept', 's', 0.7, 'meet', 'Mantiene las velas del círculo.'),
        ('cripta', 'cultist_leader', 'e', 0.5, 'guard', 'Guía de la cripta: nadie baja sin que él lo sepa.')]:
        s.cult(room, ent, side, f, act, why)
    s.cult('seis_brazos', 'cultist_champion', 'n', 0.5, 'guard', 'Hodra, el Campeón de seis brazos: no sale de la cámara porque nadie le dijo que puede irse.', look=(60, -10, 80))
    s.cult('seis_brazos', 'cultist_adept', 'e', 0.5, 'meet', 'Atiende al Campeón y repite las órdenes que ya nadie firma.')
    return s


def catacumbas():
    s = Site('culto_catacumbas_ojo', 'Catacumbas del Ojo', 'minecraft:deepslate_bricks', 'minecraft:polished_deepslate', 'minecraft:deepslate_tiles',
        dict(who='Galerías funerarias de un pueblo que desapareció por una peste hace ochenta años. El Culto de la Bruja las ocupó y las amplió hasta convertirlas en el mayor complejo subterráneo de la región.',
             purpose='Un archivo, celdas de penitencia y, en el fondo, la nave del Ojo: un círculo inmenso donde el Culto dice vigilar algo. Una sola escalera baja desde una capilla enterrada.',
             lived='Penitentes, adeptos archiveros, Guías de celdas y la Campeona Hodra, trasladada aquí cuando los Velos dejaron de necesitarla.',
             happened='Dos facciones se acusaron de lo mismo: unos dicen que el Ojo vigila, otros que es el Culto el que debe vigilarlo. Ninguna probó nada y las catacumbas quedaron con los papeles de las dos.',
             why='El tratado, el sermón, el grabado de la nave y la última acta muestran que el Ojo no vigila nada; el cuaderno del carcelero abre un camino que no pasa por la nave.'),
        dict(rarity='narrativo', unique=True, min_dist=1600, max_dist=5200, max_slope=5, sink=22, entrance=[74, 2],
             biomes=['#minecraft:is_hill', '#minecraft:is_mountain', '#minecraft:is_forest', '#minecraft:is_taiga']))
    s.room('vestibulo', 'Vestíbulo del osario', [66, 0, 2, 82, 4, 12], 'almacen', tier=1)
    s.room('galeria_norte', 'Galería de los nichos', [20, 0, 18, 129, 4, 30], 'nada')
    s.room('osario_oeste', 'Osario oeste', [8, 0, 40, 48, 4, 70], 'almacen', tier=1)
    s.room('scriptorium', 'Scriptorium del Ojo', [52, 0, 40, 96, 4, 60], 'biblioteca')
    s.room('osario_este', 'Osario este', [100, 0, 40, 140, 4, 70], 'almacen', tier=1)
    s.room('capilla', 'Capilla de las cenizas', [52, 0, 66, 96, 8, 100], 'santuario')
    s.room('penitencia', 'Celdas de penitencia', [8, 0, 76, 48, 4, 100], 'carcel')
    s.room('refectorio', 'Refectorio ciego', [100, 0, 76, 140, 4, 100], 'comedor')
    s.room('nave', 'Nave del Ojo', [40, -10, 40, 110, -4, 100], 'ritual')
    s.room('laboratorio', 'Laboratorio hondo', [4, -10, 40, 24, -5, 70], 'laboratorio')
    s.room('carceles', 'Cárceles hondas', [4, -10, 80, 34, -5, 110], 'carcel')
    s.room('armeria', 'Armería de la Campeona', [116, -10, 40, 146, -5, 70], 'arsenal')
    s.room('tesoro', 'Tesoro del Ojo', [116, -10, 80, 146, -5, 110], 'almacen', tier=3)
    s.room('sala_ojo', 'Sala del Ojo', [50, -10, 108, 100, -4, 127], 'jefe')
    s.corr('vestibulo', 'galeria_norte', [(70, 10), (70, 20)], 0)
    s.corr('galeria_norte', 'osario_oeste', [(30, 24), (30, 44)], 0)
    s.corr('galeria_norte', 'scriptorium', [(74, 24), (74, 44)], 0)
    s.corr('galeria_norte', 'osario_este', [(120, 24), (120, 44)], 0)
    s.gap('scriptorium', 'capilla', 72, 0, 61, 76, 65, 3)
    s.corr('osario_oeste', 'penitencia', [(28, 68), (28, 78)], 0)
    s.corr('osario_este', 'refectorio', [(120, 68), (120, 78)], 0)
    s.gap('penitencia', 'capilla', 49, 0, 86, 51, 88, 3)
    s.gap('refectorio', 'capilla', 97, 0, 86, 99, 88, 3)
    s.stair('vestibulo', 'nave', 74, 4, 'z', +1, 11, 0)
    s.corr('vestibulo', 'nave', [(74, 16), (74, 42)], -10)
    s.stair('osario_oeste', 'nave', 30, 44, 'z', +1, 11, 0)
    s.corr('osario_oeste', 'nave', [(30, 56), (44, 56)], -10)
    s.corr('osario_oeste', 'laboratorio', [(30, 56), (14, 56)], -10)
    s.corr('nave', 'armeria', [(108, 55), (120, 55)], -10)
    s.corr('nave', 'carceles', [(44, 90), (30, 90)], -10)
    s.corr('carceles', 'sala_ojo', [(30, 109), (54, 109)], -10)
    s.door('puerta_ojo', [73, -10, 101, 77, -7, 107], 'minecraft:chiseled_deepslate', requires=['secret:sello_del_ojo'],
           hint='Un portón con un círculo grabado y tres hendiduras. Nada lo abre desde este lado salvo que se conozca el orden de los sellos.', secret=True, a='nave', b='sala_ojo')
    s.door('puerta_presos', [38, -10, 108, 40, -7, 110], 'minecraft:cracked_deepslate_bricks', requires=['secret:via_de_los_presos'],
           hint='Las junturas de este tramo están rejuntadas con mezcla nueva. Un carcelero conocía la vía.', secret=True, a='carceles', b='sala_ojo')
    s.door('puerta_tesoro', [128, -10, 71, 132, -7, 79], 'minecraft:chiseled_deepslate', requires=['secret:tesoro_del_ojo'],
           hint='Al fondo de la armería hay un muro sin armas colgadas: es el único lugar donde alguien limpió el polvo.', secret=True, a='armeria', b='tesoro')
    s.furnish()
    for x in range(28, 124, 8):                                      # niches of the long gallery: pillars with skulls and hanging lamps
        s.feat('fill', [x, 0, 24, x, 4, 24], 'minecraft:deepslate_bricks'); s.prop(x + 1, 4, 24, 'minecraft:soul_lantern@hanging')
        s.prop(x, 1, 19, 'minecraft:skeleton_skull'); s.prop(x, 1, 29, 'minecraft:skeleton_skull')
    for bx, bz0, bz1 in ((12, 44, 66), (104, 44, 66)):               # bone heaps in the ossuaries (low, never blocking the aisles)
        for z in range(bz0, bz1, 7):
            for x in range(bx, bx + 32, 9): s.feat('fill', [x, 0, z, x + 1, 1, z + 1], 'minecraft:bone_block')
    s.chest('galeria_norte', 'n', 0.2, 1); s.chest('galeria_norte', 's', 0.8, 2)

    s.clue('grabado_entrada', 'vestibulo', 'e', 0.5, LB, 'Inscripción de la entrada',
        ['Sobre el arco, tallado con otra mano que el resto: \'Aquí se vela, no se reza\'. Debajo, una cuenta de unos treinta nombres rayados con una punta.',
         'Los nombres coinciden con los de la peste de hace ochenta años. No pertenecen al Culto.'])
    s.clue('diario_enterrador', 'osario_oeste', 'n', 0.5, LB, 'Diario del enterrador',
        ['\'Ochenta años desde que enterré al último. Los huesos no están donde los dejé: alguien los movió para llenar los nichos del otro lado.\'',
         'El enterrador no era del Culto. Los que vinieron después lo dejaron seguir hasta que murió.'])
    s.clue('registro_osario', 'osario_este', 'n', 0.5, LB, 'Registro del osario',
        ['Cuatro mil trescientos cuerpos en el registro viejo; seis mil en el recuento nuevo. Los dos millares de más son huesos traídos de otras partes para que la nave parezca más antigua.',
         'Al pie, el sello de la armería de la Campeona: \'las cuentas deben cuadrar con el tesoro\'.'])
    s.clue('catalogo_scriptorium', 'scriptorium', 'n', 0.5, LB, 'Catálogo del scriptorium',
        ['Ochocientos volúmenes. Ninguno está catalogado con título: solo con la fecha en que se copió y el nombre del copista.',
         'Los copistas son dieciséis. Doce murieron antes de que se terminara el catálogo.'])
    s.clue('tratado_ojo', 'scriptorium', 's', 0.5, LB, 'Tratado del Ojo',
        ['\'El Ojo se construyó para vigilar. Los que velan se turnan: cada uno cuenta lo que ve, y cada relato queda anotado.\'',
         'Nunca dice qué se vigila. Las páginas de las observaciones están en blanco.'])
    s.clue('sermon_capilla', 'capilla', 'n', 0.5, LB, 'Sermón de la capilla de las cenizas',
        ['\'El Ojo no nos vigila a nosotros: nos observa a todos, porque somos lo que la Bruja dejó cuando se fue.\'',
         'Este sermón contradice al tratado: allí los fieles vigilan; aquí, son vigilados.'])
    s.clue('reglas_penitencia', 'penitencia', 'n', 0.5, LB, 'Reglas de la penitencia',
        ['\'Quien dude, tres días de ayuno. Quien dude en voz alta, siete. Quien dude por escrito, a las cárceles hondas hasta que olvide qué escribió.\'',
         'Las reglas no dicen cómo se prueba que alguien olvidó.'])
    s.clue('menu_ciego', 'refectorio', 'n', 0.5, LB, 'Normas del refectorio ciego',
        ['\'Se come sin luz para que nadie vea a quien falta. Dos lugares siempre vacíos: el de quien murió y el de quien se fue.\'',
         'Hay cuarenta lugares. Veinte tienen cubiertos gastados; los otros están nuevos.'])
    s.clue('notas_pigmento', 'laboratorio', 'n', 0.5, LB, 'Notas del pigmento del Ojo',
        ['La pintura del círculo se renueva cada diez años con ceniza roja y sal. \'No brilla ni responde. El Ojo no hace nada si nadie lo mira.\'',
         'Una anotación posterior, de otra mano: \'Nunca lo hizo.\''])
    s.clue('cuaderno_carcelero', 'carceles', 'n', 0.4, LB, 'Cuaderno del carcelero',
        ['\'Si la nave se llena de guardias, voy por el corredor de la cocina de abajo. Una pared del pasillo de las cárceles al fondo suena a hueco. La abrí una vez con la punta de la bota en el lugar del rejunte nuevo.\'',
         'No firmó con nombre: firmó con un número de celda.'])
    s.clue('testamento_presos', 'carceles', 's', 0.5, 'minecraft:skeleton_skull', 'Un preso del fondo',
        ['Una nota doblada bajo la cabeza: \'Vi la cara de la Campeona una vez. Lloraba sin ruido. Dígale a quien baje que la armadura no es un honor.\'',
         'El resto del texto está ilegible, borrado por la humedad.'], kind='remains')
    s.clue('lista_armadura', 'armeria', 'n', 0.5, LB, 'Lista de la armadura de la Campeona',
        ['\'Armadura mayor, seis brazos de eslabón, peso excesivo para un cuerpo de talla común. Se ajusta con correas que solo cierran desde afuera.\'',
         'Debajo, otra letra: \'El tesoro está detrás del muro limpio; las cuentas del osario dicen cuánto.\''])
    s.clue('grabado_nave', 'nave', 'n', 0.5, LB, 'Grabado de la nave',
        ['Una inscripción circular alrededor del círculo central: \'Aquí se vela lo que no está. Que nadie diga que vio.\' En el centro, un hueco de la medida de un sello.',
         'Tres sellos distintos pueden cerrarlo: cada uno con una de las tres frases del tratado, el sermón y el grabado.'])
    s.clue('acta_ultima', 'sala_ojo', 'n', 0.5, LB, 'Acta de la última noche',
        ['\'El consejo de las catacumbas vota cerrar la nave. Dos a favor, uno en contra. La Campeona no vota porque no se le permite. Si la nave cierra, la Campeona queda dentro con los papeles.\'',
         'Debajo, una sola línea con otra letra: \'No volvieron a abrirla. Nadie quiso saber qué hacía el Ojo cuando nadie miraba.\''])
    s.clue('carta_campeona', 'sala_ojo', 's', 0.5, LB, 'Carta de la Campeona',
        ['\'Me trasladaron aquí cuando los Velos se partieron. Me dijeron que era un honor. No me dijeron cuánto dura.\'',
         'Ni destinatario ni firma. La armadura está abierta en un rincón de la sala, con las correas colgando.'])
    s.secret('sello_del_ojo', ['clue:tratado_ojo', 'clue:sermon_capilla', 'clue:grabado_nave'],
        ['Tres frases, tres sellos: \'vigila\', \'es vigilado\', \'se vela lo que no está\'. Con las tres huellas en el hueco del portón se abre la sala del Ojo.'], at_least=3, opens='puerta_ojo')
    s.secret('via_de_los_presos', ['clue:cuaderno_carcelero', 'clue:testamento_presos'],
        ['El corredor de las cárceles hondas tiene una pared rejuntada. El carcelero la abría con la bota y la usaba para llegar a la sala sin pasar por la nave.'], at_least=2, opens='puerta_presos')
    s.secret('tesoro_del_ojo', ['clue:lista_armadura', 'clue:registro_osario'],
        ['El muro limpio de la armería esconde el tesoro. Los huesos de más del osario pagaron lo que allí se guarda.'], at_least=2, opens='puerta_tesoro')
    s.secret('el_ojo_no_mira', ['clue:tratado_ojo', 'clue:sermon_capilla', 'clue:notas_pigmento', 'clue:grabado_nave', 'clue:acta_ultima'],
        ['El Ojo no vigila ni es vigilado: es pintura renovada cada diez años. Cada facción necesitaba que significara algo distinto, así que ninguna probó nada.',
         'El Culto lleva ochenta años cuidando un círculo vacío. Cerrar la nave fue el único acto que nadie discutió.'], at_least=4)
    s.secret('campeona_no_eligio', ['clue:lista_armadura', 'clue:carta_campeona', 'clue:testamento_presos', 'clue:acta_ultima'],
        ['Hodra no fue trasladada con honores: la dejaron con las correas por fuera de la armadura y la llave del lado de los que cerraron la nave. Nadie le dijo que podía irse.'], at_least=3)
    s.reward('secret:el_ojo_no_mira', ['En el atril de la nave quedó un evangelio con anotaciones de las dos facciones.'],
        dict(id='mzcheckpoint:witch_gospel_3', count=1, lore=['Dos letras distintas discuten en los márgenes.']))
    s.reward('secret:campeona_no_eligio', ['Bajo la armadura quedó un registro de depósito con las cuentas de los años en que sirvió.'],
        dict(id='mzcheckpoint:cult_ledger', count=1, lore=['Termina sin firma.']))
    s.reward('secret:tesoro_del_ojo', ['Entre las alhajas había un plano de otra instalación.'],
        dict(id='mzcheckpoint:cult_map', count=1, lore=['Marca una cantera y un convento.']))
    s.event('entrada_aire', 'vestibulo', cooldown=400, effects=[s.sound('minecraft:block.stone.step', 0.5, 0.5), s.whisper('Bajo tus pies, algo antiguo respira despacio.')])
    s.event('galeria_susurro', 'galeria_norte', cooldown=400, effects=[s.sound('minecraft:ambient.cave', 0.6, 0.5), s.whisper('Cada nicho tiene un nombre; ninguno es de quien duerme dentro.')])
    s.event('osario_silencio', 'osario_oeste', cooldown=400, effects=[dict(type='effect', id='slowness', ticks=40, amplifier=0), s.whisper('Los huesos están en orden. Alguien vino a ordenarlos hace poco.')])
    s.event('capilla_cenizas', 'capilla', cooldown=400, effects=[s.sound('minecraft:block.candle.ambient', 0.6, 0.6), s.say('Las velas arden hacia la nave, como si el aire bajara.')])
    s.event('nave_peso', 'nave', cooldown=360, effects=[dict(type='effect', id='darkness', ticks=100, amplifier=0), s.whisper('El círculo del suelo parece mirar hacia arriba.')])
    s.event('sala_ojo_peso', 'sala_ojo', cooldown=0, effects=[s.sound('minecraft:block.beacon.deactivate', 0.8, 0.5), s.say('Una armadura vacía y un círculo pintado, nada más.')])
    s.event('porton_ojo', 'sala_ojo', when='secret:sello_del_ojo', cooldown=0, effects=[s.sound('minecraft:block.amethyst_block.resonate', 0.8, 0.5)])
    for room, ent, side, f, act, why in [
        ('vestibulo', 'cultist', 'n', 0.3, 'guard', 'Cuida la escalera de la capilla enterrada.'),
        ('galeria_norte', 'cultist', 'n', 0.2, 'wander', 'Hace la ronda de los nichos.'),
        ('galeria_norte', 'cultist', 's', 0.5, 'wander', 'Hace la ronda de los nichos.'),
        ('galeria_norte', 'cultist', 'n', 0.8, 'guard', 'Cuida el cruce de corredores.'),
        ('osario_oeste', 'cultist', 'n', 0.5, 'guard', 'Ordena los huesos que alguien movió.'),
        ('osario_este', 'cultist', 'n', 0.5, 'guard', 'Cuenta los cuerpos del recuento nuevo.'),
        ('scriptorium', 'cultist_adept', 'n', 0.3, 'read', 'Copia el tratado una vez más.'),
        ('scriptorium', 'cultist_adept', 's', 0.7, 'read', 'Copia el tratado con una versión distinta.'),
        ('capilla', 'cultist_adept', 'n', 0.5, 'read', 'Reza el oficio ante el altar de las cenizas.'),
        ('capilla', 'cultist', 'e', 0.5, 'guard', 'Cuida la entrada a la capilla.'),
        ('penitencia', 'cultist', 'n', 0.5, 'guard', 'Vigila a los penitentes.'),
        ('refectorio', 'cultist', 'n', 0.5, 'warm', 'Come a oscuras como manda la regla.'),
        ('nave', 'cultist_adept', 'n', 0.3, 'meet', 'Mantiene el círculo encendido sin saber para qué.'),
        ('nave', 'cultist_adept', 's', 0.7, 'meet', 'Mantiene el círculo encendido sin saber para qué.'),
        ('nave', 'cultist_leader', 'e', 0.5, 'guard', 'Guía de la nave: nadie baja sin que él lo sepa.'),
        ('laboratorio', 'cultist_adept', 'n', 0.5, 'read', 'Renueva el pigmento del Ojo.'),
        ('carceles', 'cultist', 'n', 0.5, 'guard', 'Carcelero de los que olvidaron qué escribieron.'),
        ('carceles', 'cultist', 's', 0.5, 'guard', 'Carcelero de los que olvidaron qué escribieron.'),
        ('armeria', 'cultist', 'n', 0.5, 'guard', 'Cuida la armadura de la Campeona.'),
        ('tesoro', 'cultist', 'n', 0.5, 'guard', 'Cuida un tesoro que ya nadie reclama.')]:
        s.cult(room, ent, side, f, act, why)
    s.cult('sala_ojo', 'cultist_champion', 'n', 0.5, 'guard', 'Hodra, la Campeona: no deja pasar porque nadie le dijo que puede irse.', look=(75, -10, 118))
    s.cult('sala_ojo', 'cultist_leader', 'e', 0.5, 'meet', 'Guía que cerró la nave: se queda para que nadie pregunte qué hay dentro.')
    return s
