"""Bases secundarias del Culto de la Bruja (50x50 a 90x90): el convento del silencio rojo (superficie + criptas) y la cantera hundida (subterránea)."""
from culto_lib import Site

LB = 'minecraft:lectern'
SITIOS = ['convento', 'cantera']


def convento():
    s = Site('culto_convento_silencio', 'Convento del Silencio Rojo', 'minecraft:mossy_stone_bricks', 'minecraft:polished_andesite', 'minecraft:dark_oak_planks',
        dict(who='Las Hermanas del Silencio, una orden de ermitañas, lo levantaron con piedra de río y madera oscura. Hace treinta años el Culto de la Bruja lo tomó sin quemar nada: conservó la fachada y llenó los subsuelos.',
             purpose='Convertido en casa de capítulo del Culto: la capilla sigue abierta a los peregrinos, y bajo el claustro hay una cripta ritual, calabozos, un archivo y un laboratorio.',
             lived='La abadesa Ysolde, una docena de adeptas, una novicia llamada Aldara y, mientras duró, las hermanas originales de la orden.',
             happened='Las crónicas dicen que las hermanas abrazaron la fe por su voluntad. El diario de la novicia y la lista de los calabozos dicen otra cosa.',
             why='Hay que reunir la crónica, el diario, la lista de las hermanas y los registros del calabozo para saber qué pasó con las que no aparecen en el refectorio; el campanario guarda una entrada que no figura en ningún plano.'),
        dict(rarity='secundario', unique=False, max_instances=2, cell=2200, chance=30, min_dist=800, max_slope=4,
             biomes=['#minecraft:is_forest', '#minecraft:is_taiga', 'minecraft:plains', 'minecraft:meadow', '#minecraft:is_hill'],
             palettes=[dict(wall='minecraft:mossy_stone_bricks', floor='minecraft:polished_andesite', ceiling='minecraft:dark_oak_planks'),
                       dict(wall='minecraft:stone_bricks', floor='minecraft:polished_diorite', ceiling='minecraft:spruce_planks')]))
    s.room('capilla', 'Capilla', [22, 0, 2, 47, 7, 14], 'santuario')
    s.room('claustro', 'Claustro', [22, 0, 16, 47, 4, 41], 'patio', ground='minecraft:moss_block', dummies=False)
    s.room('escritorio', 'Escritorio de copistas', [4, 0, 16, 18, 4, 30], 'biblioteca')
    s.room('refectorio', 'Refectorio', [51, 0, 16, 65, 4, 30], 'comedor')
    s.room('cocina', 'Cocina del convento', [4, 0, 34, 18, 4, 42], 'cocina')
    s.room('dormitorio', 'Celdas de las hermanas', [22, 0, 45, 47, 4, 55], 'dormitorio', tier=1)
    s.room('campanario', 'Campanario', [53, 0, 2, 60, 13, 9], 'torre', platform=9)
    s.room('cripta', 'Cripta ritual', [26, -9, 22, 43, -5, 38], 'ritual')
    s.room('archivo_negro', 'Archivo negro', [4, -9, 16, 18, -6, 30], 'biblioteca')
    s.room('laboratorio', 'Laboratorio de ceniza', [51, -9, 16, 65, -6, 26], 'laboratorio')
    s.room('capitulo', 'Sala de capítulo', [51, -9, 34, 65, -6, 44], 'reunion')
    s.room('calabozos', 'Calabozos de las hermanas', [4, -9, 46, 18, -6, 56], 'carcel')
    s.room('tesoro', 'Cámara del tesoro', [26, -9, 44, 43, -6, 52], 'almacen', tier=3)
    s.gap('capilla', 'claustro', 33, 0, 15, 36, 15, 3)
    s.gap('escritorio', 'claustro', 19, 0, 22, 21, 24, 3)
    s.gap('refectorio', 'claustro', 48, 0, 22, 50, 24, 3)
    s.gap('cocina', 'claustro', 19, 0, 36, 21, 38, 3)
    s.gap('dormitorio', 'claustro', 33, 0, 42, 36, 44, 3)
    s.gap('campanario', 'capilla', 48, 0, 5, 52, 7, 3)
    s.stair('claustro', 'cripta', 23, 20, 'z', +1, 10, 0)
    s.corr('claustro', 'cripta', [(23, 30), (28, 30)], -9)
    s.corr('cripta', 'archivo_negro', [(28, 22), (10, 22)], -9)
    s.corr('cripta', 'laboratorio', [(41, 24), (56, 24)], -9)
    s.corr('cripta', 'capitulo', [(41, 36), (56, 36)], -9)
    s.stair('cocina', 'calabozos', 11, 37, 'z', +1, 10, 0)
    s.corr('cripta', 'calabozos', [(27, 36), (15, 36), (15, 50)], -9)
    s.stair('campanario', 'laboratorio', 58, 3, 'z', +1, 10, 0)
    s.corr('campanario', 'laboratorio', [(58, 13), (58, 19)], -9)
    s.door('puerta_campanario', [57, 0, 3, 59, 2, 3], 'minecraft:barrel', requires=['secret:senal_campana'],
           hint='Los barriles están alineados demasiado bien para un depósito. Algo detrás respira aire más frío.', secret=True, a='campanario', b='laboratorio')
    s.door('puerta_tesoro', [34, -9, 39, 36, -7, 43], 'minecraft:chiseled_stone_bricks', requires=['secret:verso_oculto'],
           hint='El muro tiene un relieve que repite el signo del libro de horas. Falta el verso que lo acompaña.', secret=True, a='cripta', b='tesoro')
    s.furnish()

    s.clue('cronica_abadesa', 'escritorio', 'n', 0.5, LB, 'Crónica de la abadesa Ysolde',
        ['\'Las hermanas bajaron a la cripta por su voluntad el día de la Ceniza. Cada una pidió el silencio y se lo concedimos con gratitud. Nadie fue obligada.\'',
         'Al final, dos renglones tachados con tinta fresca: \'a campana. Dos largos, tres cortos. Solo así se abre lo que está bajo la torre.\''])
    s.clue('diario_novicia', 'dormitorio', 'n', 0.3, LB, 'Diario de la novicia Aldara',
        ['\'Nos dijeron que el silencio era un don. Nos dieron un vaso con ceniza y quien lo bebía dejaba de hablar. A las que no lo bebieron las bajaron a otras celdas.\'',
         '\'La abadesa me pidió que escribiera lo contrario. Escribo esto debajo del colchón y la crónica arriba, para que cada papel tenga su dueño.\''])
    s.clue('lista_hermanas', 'refectorio', 'n', 0.5, LB, 'Lista del refectorio',
        ['Veintidós nombres de hermanas de la orden. Nueve tienen una marca de asistencia en la semana; trece, no.',
         'Al pie: \'Las ausentes están en la cripta, en capítulo.\' La cripta no tiene sitio para capítulos: tiene sitio para un círculo.'])
    s.clue('libro_horas', 'capilla', 'w', 0.5, LB, 'Libro de horas con una página añadida',
        ['Los salmos de las hermanas, copiados a mano. Una página es de otra letra: un verso que cierra con un sigilo igual al del muro de la cripta.',
         'El verso dice: \'Lo que se calla se guarda; lo que se guarda tiene puerta\'.'])
    s.clue('receta_ceniza', 'laboratorio', 'n', 0.5, LB, 'Receta de la ceniza callada',
        ['Hierbas amargas, ceniza de pino y una resina que adormece la lengua. \'Una dosis cada tres días mantiene en calma.\'',
         'Una anotación posterior, del adepto que la mezclaba: \'Con la dosis doble no vuelven a hablar. La abadesa pidió la doble.\''])
    s.clue('registro_calabozo', 'calabozos', 'n', 0.8, LB, 'Registro de los calabozos',
        ['Trece nombres de hermanas con fecha y una sola palabra: \'resistió\'. Siete tienen una cruz; seis, una fecha de traslado a la cripta.',
         'Sin firma. Los papeles de la abadesa dicen que no hay calabozos; los de este cuarto dicen que nunca estuvieron vacíos.'])
    s.clue('hermana_calabozo', 'calabozos', 's', 0.4, 'minecraft:skeleton_skull', 'Una hermana en la celda del fondo',
        ['Restos envueltos en el hábito gris de la orden. Entre las manos, un rosario de cuentas de madera con una cuenta roja agregada.',
         'Quienquiera que la dejó allí le cerró las manos con cuidado.'], kind='remains')
    s.clue('notas_campanario', 'campanario', 'e', 0.6, LB, 'Apuntes del campanero',
        ['\'Toque de la aurora: tres largos. Toque de la ceniza: dos largos, tres cortos. Quien conozca este último puede mover los barriles sin que la abadesa se entere.\'',
         'Una flecha apunta hacia abajo. Debajo, un croquis de una escalera.'])
    s.clue('plano_cripta', 'archivo_negro', 'n', 0.5, LB, 'Plano de la cripta',
        ['Dibujo de la cripta con el círculo en el centro y una cámara hacia el sur marcada \'donde se guarda lo que no se debe nombrar\'.',
         'La entrada a la cámara está dibujada como un muro liso con un relieve. Alguien anotó: \'se abre con el verso del libro de horas\'.'])
    s.clue('sermon_capitulo', 'capitulo', 'n', 0.5, LB, 'Sermón de capítulo',
        ['\'Dijimos que el silencio es un don. Lo es: el don de que nadie hable de lo que pasó aquí. Que la Bruja nos perdone por habérselo regalado a quien no lo pidió.\'',
         'Firmado por un Guía cuyo nombre fue raspado. El resto del sermón elogia la obediencia.'])

    s.secret('senal_campana', ['clue:cronica_abadesa', 'clue:notas_campanario'],
        ['La abadesa tachó la señal, pero el campanero la dejó escrita: dos largos y tres cortos. Con ella los barriles del campanario ceden y la escalera baja directo al laboratorio, sin pasar por el claustro.'], at_least=2, opens='puerta_campanario')
    s.secret('verso_oculto', ['clue:libro_horas', 'clue:plano_cripta'],
        ['El verso añadido al libro de horas es la llave del relieve de la cripta: quien lo lee en voz baja ante el muro abre la cámara del tesoro.'], at_least=2, opens='puerta_tesoro')
    s.secret('silencio_impuesto', ['clue:cronica_abadesa', 'clue:diario_novicia', 'clue:lista_hermanas', 'clue:registro_calabozo', 'clue:receta_ceniza'],
        ['Las hermanas no entregaron su silencio: se lo dieron a la fuerza con ceniza en dosis doble. La crónica de la abadesa y el diario de la novicia se contradicen porque cada una escribió para quien iba a leerlo.',
         'Trece hermanas no volvieron al refectorio. Siete murieron en los calabozos y seis fueron al círculo de la cripta. La Bruja no pidió nada de esto: lo pidió la abadesa.'], at_least=4)
    s.reward('secret:silencio_impuesto', ['Una de las hermanas había dejado un evangelio bajo el hábito, apartado de la orden.'],
        dict(id='mzcheckpoint:witch_gospel_2', count=1, name='Evangelio de las Hermanas del Silencio', lore=['Copiado a mano. La letra cambia a la mitad de cada página.']))
    s.reward('secret:verso_oculto', ['En la cámara quedaron papeles del capítulo guardados bajo llave.'],
        dict(id='mzcheckpoint:cult_orders', count=1, name='Órdenes de capítulo', lore=['Selladas con cera roja.']))

    s.event('campana', 'campanario', cooldown=400, effects=[s.sound('minecraft:block.bell.use', 0.7, 0.6), s.say('Una campana suena en alguna parte, aunque está quieta.')])
    s.event('silencio_claustro', 'claustro', cooldown=600, effects=[s.whisper('Ni un pájaro. El claustro guarda un silencio que no es natural.')])
    s.event('capilla_velas', 'capilla', cooldown=400, effects=[s.sound('minecraft:block.candle.ambient', 0.7, 0.8), s.say('Las velas arden todas de un lado, como si el aire se llevara algo.')])
    s.event('cripta_frio', 'cripta', cooldown=300, effects=[dict(type='effect', id='darkness', ticks=80, amplifier=0), s.sound('minecraft:ambient.cave', 0.7, 0.6)])
    s.event('calabozo_susurro', 'calabozos', cooldown=360, effects=[s.whisper('Tras las rejas queda un rumor de personas que ya no hablan.')])
    s.event('tesoro_abierto', 'tesoro', when='secret:verso_oculto', cooldown=0, effects=[s.sound('minecraft:block.amethyst_block.resonate', 0.7, 0.5)])

    s.cult('capilla', 'cultist_adept', 'n', 0.3, 'read', 'Reza el oficio de la tarde ante el altar.', look=(34, 0, 3))
    s.cult('capilla', 'cultist', 'e', 0.5, 'guard', 'Vigila la puerta del campanario.', look=(52, 0, 6))
    s.cult('claustro', 'cultist', 'n', 0.3, 'wander', 'Pasea el claustro sin hablar.')
    s.cult('claustro', 'cultist', 's', 0.7, 'wander', 'Barre las hojas del claustro; es lo único que hace en voz alta.')
    s.cult('escritorio', 'cultist_adept', 's', 0.5, 'read', 'Copia la crónica oficial que la abadesa dicta.')
    s.cult('refectorio', 'cultist', 's', 0.5, 'guard', 'Cuenta a las que se sientan a comer cada día.')
    s.cult('cocina', 'cultist', 'n', 0.5, 'warm', 'Cocina para los de arriba y para los de abajo.')
    s.cult('dormitorio', 'cultist', 'n', 0.3, 'warm', 'Duerme de guardia en la celda de la novicia.')
    s.cult('dormitorio', 'cultist', 's', 0.7, 'guard', 'Vigila a la novicia Aldara en las noches de silencio.', look=(30, 0, 47))
    s.cult('campanario', 'cultist', 's', 0.5, 'guard', 'Toca la campana de la aurora.', look=(56, 10, 12), y=10)
    s.cult('cripta', 'cultist_adept', 'n', 0.3, 'meet', 'Prepara el círculo para el capítulo de la noche.')
    s.cult('cripta', 'cultist_adept', 's', 0.3, 'meet', 'Mantiene las velas del círculo encendidas.')
    s.cult('cripta', 'cultist_leader', 'e', 0.5, 'guard', 'Guía de la cripta: nadie baja sin que él lo sepa.', look=(30, -9, 26))
    s.cult('archivo_negro', 'cultist_adept', 'n', 0.7, 'read', 'Archivera: copia lo que los demás papeles no deben decir.')
    s.cult('laboratorio', 'cultist_adept', 'n', 0.5, 'read', 'Mezcla la ceniza; sabe que la dosis doble es de la abadesa.')
    s.cult('calabozos', 'cultist', 'n', 0.5, 'guard', 'Custodia las celdas de las hermanas.')
    s.cult('calabozos', 'cultist', 's', 0.5, 'guard', 'Cumple el turno de noche sin cruzar palabra.')
    s.cult('capitulo', 'cultist_leader', 'n', 0.5, 'read', 'La abadesa Ysolde, Guía del convento, corrige el sermón que raspó.')
    s.cult('capitulo', 'cultist', 'e', 0.5, 'guard', 'Guardia personal de la abadesa.', look=(55, -9, 38))
    return s


def cantera():
    s = Site('culto_cantera_hundida', 'Cantera Hundida de Orvane', 'minecraft:deepslate_bricks', 'minecraft:polished_deepslate', 'minecraft:deepslate_bricks',
        dict(who='Una cantera de pizarra que se hundió hace veinte años sepultando una galería entera. El Culto de la Bruja la reabrió y la excavó hasta ampliarla.',
             purpose='Ocultar bajo la roca una forja, barracas, calabozos y una cámara de culto, con el pretexto de buscar una cámara sellada que según sus escritos estaba bajo las galerías.',
             lived='Un capataz que llevaba el cuaderno, canteros forzados, guardias comunes y un Guía llamado Corvin.',
             happened='Los canteros excavaron meses sin encontrar nada. El Guía dio la orden de seguir. Entre papeles hay tres versiones de qué buscaban.',
             why='Reunir el cuaderno del capataz, las órdenes de la obra y los sermones revela qué había realmente bajo la cantera, y por qué el Guía dejó la sala sin custodia al final.'),
        dict(rarity='secundario', unique=False, max_instances=2, cell=2500, chance=28, min_dist=900, max_slope=5, sink=14, entrance=[39, 2],
             biomes=['#minecraft:is_hill', '#minecraft:is_mountain', '#minecraft:is_taiga', '#minecraft:is_forest'],
             palettes=[dict(wall='minecraft:deepslate_bricks', floor='minecraft:polished_deepslate', ceiling='minecraft:deepslate_bricks'),
                       dict(wall='minecraft:stone_bricks', floor='minecraft:polished_andesite', ceiling='minecraft:stone_bricks')]))
    s.room('boca_mina', 'Boca de la mina', [34, 0, 2, 44, 4, 10], 'almacen', tier=1)
    s.room('galeria', 'Gran galería', [20, 0, 16, 60, 6, 44], 'nada')
    s.room('forja', 'Forja', [4, 0, 18, 16, 4, 30], 'arsenal')
    s.room('barracas', 'Barracas de los canteros', [64, 0, 18, 76, 4, 30], 'dormitorio', tier=1)
    s.room('cocina', 'Cocina de mina', [64, 0, 34, 76, 4, 42], 'cocina')
    s.room('capataz', 'Oficina del capataz', [4, 0, 34, 16, 4, 42], 'biblioteca')
    s.room('vestibulo', 'Vestíbulo hondo', [34, -9, 52, 46, -5, 58], 'reunion')
    s.room('calabozo', 'Calabozos de los canteros', [6, -9, 52, 22, -5, 64], 'carcel')
    s.room('arsenal', 'Arsenal hundido', [58, -9, 52, 74, -5, 64], 'arsenal')
    s.room('santuario', 'Santuario profundo', [28, -9, 62, 52, -4, 76], 'ritual')
    s.room('sala_guia', 'Sala del Guía', [58, -9, 68, 74, -4, 78], 'jefe')
    s.corr('boca_mina', 'galeria', [(39, 8), (39, 18)], 0)
    s.corr('galeria', 'forja', [(18, 24), (10, 24)], 0)
    s.corr('galeria', 'barracas', [(62, 24), (70, 24)], 0)
    s.corr('galeria', 'cocina', [(62, 38), (70, 38)], 0)
    s.corr('galeria', 'capataz', [(18, 38), (10, 38)], 0)
    s.stair('galeria', 'vestibulo', 40, 34, 'z', +1, 10, 0)
    s.corr('galeria', 'vestibulo', [(40, 44), (40, 53)], -9)
    s.corr('vestibulo', 'calabozo', [(36, 55), (18, 55)], -9)
    s.corr('vestibulo', 'arsenal', [(44, 55), (66, 55)], -9)
    s.corr('vestibulo', 'santuario', [(40, 57), (40, 64)], -9)
    s.stair('forja', 'calabozo', 10, 27, 'z', +1, 10, 0)
    s.corr('forja', 'calabozo', [(10, 37), (10, 55)], -9)
    s.door('puerta_viejo_pozo', [9, 0, 27, 11, 2, 27], 'minecraft:barrel', requires=['secret:ruta_de_mineros'],
           hint='Cajones de herramientas apilados contra un hueco del suelo. Los usaban para tapar algo que no figura en el plano de la mina.', secret=True, a='forja', b='calabozo')
    s.door('puerta_guia', [64, -9, 65, 66, -7, 67], 'minecraft:deepslate_bricks', requires=['secret:contrasena_cantera'],
           hint='Una pared sin remaches. En la roca alguien rayó dos palabras, pero faltan las que las acompañan.', secret=True, a='arsenal', b='sala_guia')
    s.furnish()
    # galleries: pillars and hanging lamps (the hall is a quarry floor, not a furnished room)
    for x in range(26, 56, 8):
        for z in (22, 30, 38):
            s.feat('fill', [x, 0, z, x, 6, z], 'minecraft:deepslate_bricks'); s.prop(x + 1, 6, z, 'minecraft:soul_lantern@hanging')
    s.feat('fill', [22, 0, 18, 24, 0, 20], 'minecraft:cobblestone')
    s.chest('galeria', 'n', 0.8, 1); s.chest('galeria', 's', 0.2, 2)
    s.put('galeria', 'w', 0.5, 'minecraft:barrel'); s.put('galeria', 'e', 0.5, 'minecraft:barrel'); s.put('galeria', 'e', 0.3, 'minecraft:anvil')

    s.clue('cuaderno_capataz', 'capataz', 'n', 0.5, LB, 'Cuaderno del capataz',
        ['\'Mil doscientas losas sacadas, cero cámaras encontradas. Faltan cuarenta picos y once hombres. Los de rojo dicen que los hombres se fueron. Los picos no se van solos.\'',
         'Una nota al pie: \'La frase para el relevo de la sala del Guía: piedra primero. El Guía dijo el resto, pero no me lo dejó escrito.\''])
    s.clue('orden_obra', 'galeria', 'n', 0.5, LB, 'Orden de la gran obra',
        ['\'Excavar hasta dar con la cámara sellada bajo la tercera galería. Quien encuentre un muro que suena a hueco avisa al Guía antes que a nadie.\'',
         'La firma es de Corvin y, debajo, otra mano agrega: \'ceniza después\'. Las dos palabras completan una frase que el capataz dejó en el aire.'])
    s.clue('diario_picapedrero', 'barracas', 'n', 0.5, LB, 'Diario de un picapedrero',
        ['\'No nos pagan: los de rojo dicen que la obra es un deber. Ya nadie baja al pozo viejo; dicen que quien baja no sube. Yo bajé una vez y subí por el viejo pozo del forjador.\'',
         'Una flecha tosca indica los cajones de la forja.'])
    s.clue('inventario_forja', 'forja', 'n', 0.5, LB, 'Inventario de la forja',
        ['\'Sesenta pares de grilletes, sesenta. Cuatro de ellos con inscripción de pizarra: pertenecían a los canteros de antes del hundimiento.\'',
         'Quien pidió esa cifra sabía que la cantera no necesitaba tanto hierro: necesitaba tantos presos.'])
    s.clue('lista_presos', 'calabozo', 'n', 0.5, LB, 'Lista de presos de la cantera',
        ['Treinta y ocho nombres de canteros de la zona. Catorce marcados \'devueltos a la superficie\'; veinticuatro, \'asignados a la excavación\'.',
         'Al margen, en la letra del capataz: \'Ninguno volvió a la superficie. Anoté lo que me pidieron anotar.\''])
    s.clue('plano_galerias', 'capataz', 's', 0.5, LB, 'Plano de las galerías',
        ['Un mapa de las tres galerías y un pozo viejo marcado con una cruz bajo la forja. Debajo: \'solo conocido por quienes trabajaron antes del hundimiento\'.',
         'El mapa no marca ninguna cámara sellada. Marca, con tinta distinta, el santuario profundo, ya excavado cuando el Culto llegó.'])
    s.clue('sermon_pozo', 'santuario', 'n', 0.5, LB, 'Sermón del santuario profundo',
        ['\'No excavamos: recuperamos lo que se nos quitó. La Bruja guardó aquí su primera reliquia y nos pidió que la hallemos.\'',
         'En el margen, la letra del capataz: \'Si la reliquia ya estaba, ¿por qué nos hicieron cavar siete meses?\''])
    s.clue('nota_corvin', 'sala_guia', 'n', 0.5, LB, 'Nota del Guía Corvin',
        ['\'No hay reliquia. No hubo cámara. El santuario existía y yo necesitaba una razón para que los canteros siguieran cavando mientras llegaba el resto del grupo.\'',
         '\'Si alguien lee esto, que sepa que la obra fue un pretexto. Los hombres lo sabían: yo también.\''])
    s.clue('cadena_pared', 'calabozo', 's', 0.4, 'minecraft:skeleton_skull', 'Un cantero encadenado',
        ['Una cadena corta, un cuenco de pizarra, y un cantero que no pudo volver a la superficie.',
         'En el suelo hay un nombre rayado con una punta: el del capataz de los canteros de antes del hundimiento.'], kind='remains')
    s.secret('ruta_de_mineros', ['clue:diario_picapedrero', 'clue:plano_galerias'],
        ['Hay un pozo viejo bajo la forja que los canteros usaban antes del hundimiento. Los cajones lo tapan; si se saben mover, el pozo baja directo a los calabozos sin pasar por la galería.'], at_least=2, opens='puerta_viejo_pozo')
    s.secret('contrasena_cantera', ['clue:cuaderno_capataz', 'clue:orden_obra'],
        ['\'Piedra primero, ceniza después\': el relevo de la sala del Guía. El capataz recordaba la primera mitad y la orden de la obra tenía la segunda.'], at_least=2, opens='puerta_guia')
    s.secret('camara_vacia', ['clue:orden_obra', 'clue:sermon_pozo', 'clue:nota_corvin', 'clue:lista_presos', 'clue:inventario_forja'],
        ['No había cámara sellada. El santuario ya estaba excavado antes de que el Culto llegara, y los canteros cavaron durante meses para cubrir esa verdad con una obra que no necesitaba terminar.',
         'Los presos que no volvieron fueron los que cavaron. El Guía lo escribió y lo dejó donde solo llegaría quien conociera la contraseña.'], at_least=4)
    s.reward('secret:camara_vacia', ['Entre los grilletes de la forja había un medallón de cantero con una inscripción que ya nadie sabía leer.'],
        dict(id='mzcheckpoint:cult_map', count=1, name='Plano de las galerías de Orvane', lore=['Marca todo salvo la cámara que nunca existió.']))
    s.reward('secret:contrasena_cantera', ['El Guía dejó una copia del sermón en su atril.'],
        dict(id='mzcheckpoint:witch_gospel_1', count=1, name='Sermón de Corvin', lore=['Dos copias distintas del mismo texto.']))

    s.event('boca_aire', 'boca_mina', cooldown=300, effects=[s.sound('minecraft:block.deepslate.step', 0.6, 0.5), s.say('El aire de la mina sube frío por la escalera.')])
    s.event('galeria_eco', 'galeria', cooldown=400, effects=[s.sound('minecraft:ambient.cave', 0.7, 0.5), s.whisper('Cada paso suena una vez y otra vez, un poco después.')])
    s.event('forja_calor', 'forja', cooldown=300, effects=[s.whisper('La forja está fría, pero el aire guarda el olor del hierro quemado.')])
    s.event('calabozo_eco', 'calabozo', cooldown=360, effects=[dict(type='effect', id='slowness', ticks=60, amplifier=0), s.sound('minecraft:ambient.cave', 0.6, 0.6)])
    s.event('santuario_peso', 'santuario', cooldown=300, effects=[dict(type='effect', id='darkness', ticks=80, amplifier=0), s.whisper('El santuario es más antiguo que la cantera. Lo sientes en la roca.')])
    s.event('guia_abierta', 'sala_guia', when='secret:contrasena_cantera', cooldown=0, effects=[s.sound('minecraft:block.amethyst_block.resonate', 0.7, 0.5)])

    s.cult('boca_mina', 'cultist', 's', 0.5, 'guard', 'Controla quién baja y quién sube por la escalera.', look=(39, 0, 8))
    s.cult('galeria', 'cultist', 'n', 0.3, 'guard', 'Supervisa a los canteros desde el borde de la galería.', look=(40, 0, 30))
    s.cult('galeria', 'cultist', 's', 0.7, 'guard', 'Cuida el pozo que baja al vestíbulo.', look=(40, 0, 40))
    s.cult('galeria', 'cultist', 'w', 0.5, 'wander', 'Hace la ronda; nadie le dijo que los picos ya no están.')
    s.cult('forja', 'cultist', 'n', 0.5, 'guard', 'Herrero del Culto: fabrica grilletes sin preguntar para quién.')
    s.cult('barracas', 'cultist', 'n', 0.3, 'warm', 'Duerme el turno que le toca.')
    s.cult('barracas', 'cultist', 's', 0.7, 'warm', 'Descansa sin quitarse la capucha.')
    s.cult('cocina', 'cultist', 'n', 0.5, 'warm', 'Guisa para los de arriba, con lo que sobra para los de abajo.')
    s.cult('capataz', 'cultist_adept', 's', 0.5, 'read', 'Adepto contable: revisa y corrige el cuaderno del capataz.')
    s.cult('vestibulo', 'cultist', 'n', 0.3, 'meet', 'Espera órdenes del Guía en el vestíbulo.')
    s.cult('vestibulo', 'cultist', 's', 0.7, 'meet', 'Espera órdenes del Guía en el vestíbulo.')
    s.cult('calabozo', 'cultist', 'n', 0.5, 'guard', 'Custodia a los canteros que quedan.')
    s.cult('arsenal', 'cultist', 'n', 0.5, 'guard', 'Cuida la armería; la llave de la sala del Guía no está a su cargo.')
    s.cult('santuario', 'cultist_adept', 'n', 0.3, 'meet', 'Mantiene el santuario encendido sin saber qué honra.')
    s.cult('santuario', 'cultist_adept', 's', 0.7, 'meet', 'Mantiene el santuario encendido sin saber qué honra.')
    s.cult('sala_guia', 'cultist_leader', 'n', 0.5, 'read', 'El Guía Corvin pasa los días releyendo la nota que dejó escrita.')
    s.cult('sala_guia', 'cultist', 'e', 0.5, 'guard', 'Guardia de la sala; nadie le explicó qué se guarda dentro.')
    return s
