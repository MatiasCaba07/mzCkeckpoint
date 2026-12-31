"""Puestos avanzados del Culto de la Bruja (25x25 a 40x40): la atalaya de la ceniza y la casa de peaje."""
from culto_lib import Site

LB = 'minecraft:lectern'


def atalaya():
    s = Site('culto_atalaya_ceniza', 'Atalaya de la Ceniza', 'minecraft:stone_bricks', 'minecraft:cobbled_deepslate', 'minecraft:spruce_planks',
        dict(who='El Culto de la Bruja la levantó sobre un cruce de caminos, con piedra de una cantera cercana y madera de abeto.',
             purpose='Vigilar el cruce, anotar quién pasa y retener a quien el Guía considere útil o peligroso. La torre es la parte visible; el cuartel y el calabozo están bajo el patio.',
             lived='Una guardia de seguidores comunes, una adepta que llevaba las cuentas y un Guía, Teodor Hasp, que firmaba las órdenes.',
             happened='Una cautiva desapareció del calabozo y el puesto se llenó de acusaciones. Cada papel cuenta una versión distinta de quién abrió la reja.',
             why='Reunir el libro de guardias, el registro del calabozo y la carta de la adepta muestra quién fue y a dónde lo mandaron; el hilo lleva a una instalación mayor.'),
        dict(rarity='menor', unique=False, max_instances=3, cell=1000, chance=40, min_dist=500, max_slope=3,
             biomes=['#minecraft:is_forest', '#minecraft:is_taiga', 'minecraft:plains', 'minecraft:meadow'],
             palettes=[dict(wall='minecraft:stone_bricks', floor='minecraft:cobbled_deepslate', ceiling='minecraft:spruce_planks'),
                       dict(wall='minecraft:mossy_stone_bricks', floor='minecraft:stone', ceiling='minecraft:dark_oak_planks')]))
    s.room('patio', 'Patio de armas', [6, 0, 10, 27, 3, 26], 'patio')
    s.room('torre', 'Atalaya', [13, 0, 1, 20, 11, 8], 'torre', platform=7)
    s.room('guardia', 'Cuerpo de guardia', [0, 0, 12, 3, 3, 20], 'cocina')
    s.room('deposito', 'Depósito del camino', [30, 0, 12, 33, 3, 22], 'almacen')
    s.room('cuartel', 'Cuartel subterráneo', [12, -8, 12, 23, -5, 23], 'dormitorio')
    s.room('arsenal', 'Armería', [26, -8, 14, 32, -5, 22], 'arsenal')
    s.room('calabozo', 'Calabozo', [10, -8, 1, 23, -5, 8], 'carcel')
    s.room('ordenes', 'Sala de órdenes', [26, -8, 1, 32, -5, 8], 'reunion')
    s.gap('torre', 'patio', 15, 0, 9, 17, 9)
    s.gap('guardia', 'patio', 4, 0, 15, 5, 17)
    s.gap('deposito', 'patio', 28, 0, 15, 29, 17)
    s.stair('patio', 'cuartel', 8, 12, 'z', +1, 8, 0)
    s.corr('patio', 'cuartel', [(8, 21), (14, 21)], -8, allow=())
    s.corr('cuartel', 'arsenal', [(22, 18), (28, 18)], -8)
    s.corr('calabozo', 'cuartel', [(16, 6), (16, 14)], -8)
    s.door('puerta_ordenes', [24, -8, 4, 25, -6, 6], 'minecraft:cracked_stone_bricks', requires=['secret:relevo_nocturno'],
           hint='Entre los ladrillos hay una juntura demasiado recta. Alguien conocía el relevo para abrirla.', secret=True, a='calabozo', b='ordenes')
    s.furnish()

    s.clue('libro_guardias', 'guardia', 'n', 0.9, LB, 'Libro de guardias',
        ['Última página legible: \'Noche sin novedad. La cautiva intentó forzar la reja y lo consiguió mientras hacíamos la ronda. Se fue por el camino del este. Firmo: Guía T. Hasp.\'',
         'La letra de la firma es firme; la de la anotación, apurada. Alguien la escribió después de los hechos.'])
    s.clue('orden_fuego', 'cuartel', 'n', 0.5, LB, 'Orden de la noche',
        ['\'Ningún fuego al descubierto después del ocaso. Los que vigilan el cruce no deben ver humo. Quien encienda uno responde ante mí.\'',
         'Debajo, otra mano: \'Relevo de la tercera vela: tres golpes lentos, uno rápido. Sin eso nadie baja a órdenes.\''])
    s.clue('carta_maren', 'cuartel', 's', 0.2, LB, 'Carta que no se envió',
        ['\'Hermano Nils: la reja no estaba forzada, tú tenías la llave. El Guía dice que ella escapó; yo anoté en las cuentas que se la llevó alguien con permiso.\'',
         '\'Pedí que te trasladaran a Velos antes de que el Guía lo supiera. Quema esto.\' La carta está sin quemar.'])
    s.clue('registro_huespedes', 'calabozo', 'n', 0.8, LB, 'Registro de huéspedes',
        ['Tres entradas con fecha. La última: \'Mujer, edad media, sin sigilo. Ingresó con las manos atadas. Reja cerrada con llave. Llave: colgador de la guardia.\'',
         'Al margen, sin fecha: \'Llave no aparece en el colgador desde la tercera vela.\''])
    s.clue('marcas_pared', 'calabozo', 's', 0.5, 'minecraft:skeleton_skull', 'Marcas en la pared de la celda',
        ['Rayas contadas de a cinco: cuarenta y una. La última raya está sin cerrar. En el suelo, un trozo de pan sin tocar.',
         'Nadie quebró la reja desde adentro: los barrotes están enteros y el cerrojo, intacto.'], kind='remains')
    s.clue('recuento_armas', 'arsenal', 'n', 0.5, LB, 'Recuento de hojas',
        ['Veinte dagas, seis espadas de empuñadura dorada, un cajón con ropa de guardia. Falta una llave de calabozo anotada dos veces con distinta letra.',
         'El inventario está firmado por la adepta Maren. Quien contó primero dejó la hoja sin firma.'])
    s.clue('orden_traslado', 'ordenes', 'n', 0.5, LB, 'Orden de traslado',
        ['\'Nils Brandt, común: traslado inmediato a la fortaleza de los Velos. Motivo: ninguno que deba anotarse. El Guía lo recomienda por su buena conducta.\'',
         'La firma de Hasp está dos veces sobre el sello, como si hubiera dudado.'])

    s.secret('relevo_nocturno', ['clue:orden_fuego', 'clue:libro_guardias'],
        ['Los tres golpes lentos y uno rápido eran el relevo de la tercera vela. Con él se abre la sala de órdenes, que el Guía mantenía fuera del libro de guardias.'], at_least=2, opens='puerta_ordenes')
    s.secret('quien_abrio', ['clue:libro_guardias', 'clue:registro_huespedes', 'clue:carta_maren', 'clue:marcas_pared'],
        ['La cautiva no escapó: la reja estaba entera y alguien con la llave la abrió. El Guía anotó una fuga para tapar a su guardia y mandó a Nils Brandt a los Velos para que no hablara.',
         'La adepta Maren lo sabía y no se atrevió a decirlo. En los Velos todavía hay alguien que conoce la verdad.'], at_least=3)
    s.reward('secret:quien_abrio', ['Entre los papeles hay un libro de cuentas con la letra de Maren, el único sin firma del Guía.'],
        dict(id='mzcheckpoint:cult_ledger', count=1, name='Libro de cuentas de la atalaya', lore=['Anotado a escondidas por una adepta.', 'Menciona la fortaleza de los Velos.']))
    s.reward('secret:relevo_nocturno', ['Detrás de la pared quedó una orden sin quemar.'],
        dict(id='mzcheckpoint:cult_orders', count=1, name='Órdenes del Guía Hasp', lore=['Mantenidas fuera del libro de guardias.']))

    s.event('viento_torre', 'torre', effects=[s.sound('minecraft:entity.phantom.ambient', 0.4, 0.6), s.say('Desde arriba se ve todo el cruce. Desde el cruce se te ve a ti.')])
    s.event('humo_viejo', 'cuartel', cooldown=300, effects=[s.whisper('Huele a cera derretida y a humo viejo. Aquí nadie encendía fuego, pero alguien lo hacía igual.')])
    s.event('celda_fria', 'calabozo', cooldown=300, effects=[s.sound('minecraft:ambient.cave', 0.6, 0.7), dict(type='effect', id='darkness', ticks=60, amplifier=0)])
    s.event('pared_falsa', 'ordenes', when='secret:relevo_nocturno', cooldown=0, effects=[s.sound('minecraft:block.amethyst_block.resonate', 0.6, 0.6)])

    s.cult('torre', 'cultist', 's', 0.5, 'guard', 'Vigía del cruce: anota a cada viajero en el libro de guardias.', look=(16, 8, 30), y=8)
    s.cult('patio', 'cultist', 'n', 0.3, 'guard', 'Hace la ronda del patio y vigila el pozo de la escalera.', look=(8, 0, 14))
    s.cult('patio', 'cultist', 's', 0.7, 'wander', 'Libre de guardia: practica con los muñecos de paja.')
    s.cult('cuartel', 'cultist', 'w', 0.5, 'warm', 'Descansa en su litera; en el cuartel no hay fuego, solo cera.')
    s.cult('cuartel', 'cultist', 'e', 0.3, 'guard', 'Custodia la escalera hacia el patio.', look=(8, -8, 21))
    s.cult('cuartel', 'cultist_adept', 'n', 0.8, 'read', 'La adepta Maren lleva las cuentas del puesto y relee su propia carta.')
    s.cult('arsenal', 'cultist', 'n', 0.4, 'guard', 'Custodia la armería porque la llave falta y nadie quiere responder por ella.')
    s.cult('calabozo', 'cultist_adept', 'n', 0.5, 'guard', 'Vigila una celda vacía desde la noche de la fuga.')
    s.cult('ordenes', 'cultist_leader', 'n', 0.5, 'read', 'El Guía Hasp pasa las noches aquí reescribiendo el libro de guardias.')
    return s


def peaje():
    s = Site('culto_peaje_camino', 'Casa de Peaje del Camino Largo', 'minecraft:spruce_planks', 'minecraft:coarse_dirt', 'minecraft:dark_oak_planks',
        dict(who='Una cofradía de la Bruja que se hacía pasar por cobradores de la corona. Levantó la casa de peaje con vigas de abeto sobre una ruta de carretas.',
             purpose='Cobrar el diezmo a los viajeros, mirar quién trae libros o medallones y apartar a quien llevara cosas que el Culto buscaba.',
             lived='Cuatro cobradores falsos, un adepto contador y un Guía que se hacía llamar Alguacil.',
             happened='Un día dejaron de cobrar y la barrera quedó abierta. En el sótano quedan celdas, tarifas y un libro de quienes no siguieron camino.',
             why='La tarifa pública, el libro secreto y las órdenes del Alguacil se contradicen: leerlos juntos dice qué buscaban y por qué se fueron sin llevarse los libros.'),
        dict(rarity='menor', unique=False, max_instances=3, cell=1100, chance=35, min_dist=500, max_slope=3,
             biomes=['minecraft:plains', 'minecraft:meadow', 'minecraft:savanna', '#minecraft:is_forest', '#minecraft:is_taiga'],
             palettes=[dict(wall='minecraft:spruce_planks', floor='minecraft:coarse_dirt', ceiling='minecraft:dark_oak_planks'),
                       dict(wall='minecraft:oak_planks', floor='minecraft:gravel', ceiling='minecraft:spruce_planks')]))
    s.room('camino', 'Cobertizo del camino', [10, 0, 1, 22, 3, 7], 'comedor')
    s.room('casa', 'Casa del cobrador', [10, 0, 11, 22, 4, 21], 'cocina')
    s.room('establo', 'Establo de relevo', [0, 0, 12, 6, 3, 20], 'almacen')
    s.room('porche', 'Porche de la barrera', [26, 0, 12, 33, 3, 20], 'patio', dummies=False)
    s.room('sotano', 'Sótano de cuentas', [14, -6, 11, 30, -3, 21], 'almacen', tier=2)
    s.room('celdas', 'Celdas de retención', [32, -6, 4, 42, -3, 9], 'carcel')
    s.room('contaduria', 'Contaduría oculta', [16, -6, 25, 26, -3, 31], 'biblioteca')
    s.gap('camino', 'casa', 15, 0, 8, 17, 10, 3)
    s.gap('establo', 'casa', 7, 0, 15, 9, 17, 3)
    s.gap('casa', 'porche', 23, 0, 15, 25, 17, 3)
    s.stair('casa', 'sotano', 12, 13, 'z', +1, 6, 0)
    s.corr('sotano', 'celdas', [(28, 16), (36, 16), (36, 7)], -6)
    s.corr('casa', 'sotano', [(11, 20), (17, 20)], -6)
    s.door('puerta_contaduria', [20, -6, 22, 22, -4, 24], 'minecraft:bookshelf', requires=['secret:cinta_roja'],
           hint='Una estantería sin libros dignos de ese nombre; los lomos están pintados. Quien sabe el signo del camino la abre.', secret=True, a='sotano', b='contaduria')
    s.furnish()
    s.clue('tarifa_publica', 'camino', 'n', 0.5, LB, 'Tarifa del camino',
        ['\'Carreta con carga: dos monedas. Jinete: una. Peregrino con cinta roja en el brazo: nada, y que pase sin preguntas.\'',
         'La tinta es reciente y la tabla está clavada a la vista de todos. Es la única regla que el Culto quería que los viajeros leyeran.'])
    s.clue('orden_alguacil', 'casa', 'n', 0.5, LB, 'Orden del Alguacil',
        ['\'Quien lleve libros encuadernados en cuero rojo, retenerlo. Quien lleve la cinta roja, dejarlo pasar aunque cargue lo que cargue.\'',
         'Está firmada con un sello de cera sin símbolo: el Alguacil no quería que lo rastrearan hasta el Culto.'])
    s.clue('libro_secreto', 'contaduria', 'n', 0.5, LB, 'Libro de los que no siguieron',
        ['Veintisiete nombres, un día y un destino: \'a los Velos\' o \'a la tierra\'. Siete de los destinos están tachados con la misma tinta que la tarifa pública.',
         'Al final: \'Cobramos para que nadie notara quién faltaba. Funcionó hasta que alguien notó que faltaban los cobradores.\''])
    s.clue('queja_adepto', 'sotano', 'n', 0.5, LB, 'Queja del adepto contador',
        ['\'Si la cinta roja pasa gratis, ¿quién paga la casa? El Alguacil dice que la Bruja. Yo digo que la Bruja no firma recibos.\'',
         'En el margen alguien dibujó un nudo de cinta con tres vueltas.'])
    s.clue('cinta_celda', 'celdas', 'n', 0.5, 'minecraft:red_carpet', 'Cinta roja en una celda',
        ['Una cinta roja anudada con tres vueltas, tirada junto a una celda abierta. No es una prisionera del Culto: es una peregrina que la llevaba y fue retenida igual.',
         'El Alguacil dio la orden de dejarla pasar. Alguien en la casa no la acató.'], kind='object')
    s.clue('contador_viajeros', 'establo', 'n', 0.5, LB, 'Cuenta del establo',
        ['Veintisiete caballos anotados, ninguno devuelto. Los dueños pasaron la barrera y no volvieron a verse.',
         'Es la misma cifra del libro secreto. El establo y la contaduría llevan cuentas que coinciden en lo que el camino calla.'])
    s.secret('cinta_roja', ['clue:tarifa_publica', 'clue:orden_alguacil'],
        ['La cinta roja de tres vueltas era la contraseña del camino. Quien la conocía pasaba, y la estantería de los lomos pintados se abre ante el que sabe leer el signo.'], at_least=2, opens='puerta_contaduria')
    s.secret('retenidos_a_proposito', ['clue:libro_secreto', 'clue:cinta_celda', 'clue:contador_viajeros', 'clue:queja_adepto'],
        ['La tarifa decía que la cinta roja pasaba libre y una peregrina con cinta acabó en la celda: alguien de la casa retenía a viajeros por su cuenta y lo anotaba como si fueran del Culto.',
         'El Alguacil no mandó a retener a nadie con cinta. El adepto contador sí, para quedarse con lo que llevaban, y lo escondió en el mismo libro que debía probarlo.'], at_least=3)
    s.reward('secret:retenidos_a_proposito', ['Entre las cuentas del adepto quedó una página de ruta hacia otra instalación.'],
        dict(id='mzcheckpoint:cult_map', count=1, name='Ruta de los que pasaron', lore=['Nombres, fechas y un destino repetido.', 'Todas las rutas terminan lejos del camino.']))
    s.event('viento_cobertizo', 'camino', cooldown=300, effects=[s.sound('minecraft:block.wood.step', 0.5, 0.6), s.say('Una cadena de carreta se mueve sola en el tejado.')])
    s.event('sotano_olor', 'sotano', cooldown=300, effects=[s.whisper('Huele a cuero húmedo, aceite de lámpara y algo más.')])
    s.event('celda_silencio', 'celdas', cooldown=300, effects=[dict(type='effect', id='slowness', ticks=60, amplifier=0), s.sound('minecraft:ambient.cave', 0.6, 0.7)])
    s.event('estanteria', 'contaduria', when='secret:cinta_roja', cooldown=0, effects=[s.sound('minecraft:block.amethyst_block.resonate', 0.6, 0.6)])
    s.cult('camino', 'cultist', 'n', 0.3, 'guard', 'Cobrador falso: cuida la tarifa y mira a quién lleva cinta roja.', look=(16, 0, 14))
    s.cult('porche', 'cultist', 'n', 0.5, 'guard', 'Cobra en la barrera y no deja pasar a quien no pague.', look=(30, 0, 30))
    s.cult('casa', 'cultist', 's', 0.5, 'warm', 'Descansa junto a la cocina entre turno y turno.')
    s.cult('establo', 'cultist', 'n', 0.5, 'wander', 'Cuida los caballos que nadie vino a buscar.')
    s.cult('sotano', 'cultist_adept', 'n', 0.8, 'read', 'El adepto contador relee sus cuentas y sospecha del Alguacil.')
    s.cult('celdas', 'cultist', 'n', 0.5, 'guard', 'Vigila a quienes retuvieron aunque la orden dijera lo contrario.')
    s.cult('contaduria', 'cultist_leader', 's', 0.5, 'read', 'El Alguacil se encierra aquí a corregir el libro que lo acusa.')
    return s
